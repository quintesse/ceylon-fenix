package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.util.JavacTask;
import java.io.*;
import java.lang.reflect.Field;
import java.net.URI;
import java.nio.file.Path;
import java.util.*;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.*;
import javax.tools.*;
import org.eclipse.ceylon.fenix.javatree.*;
import org.eclipse.ceylon.fenix.javatree.JCTree.*;

/** Stock Java's invariant generic constraints are stricter than checked Ceylon types. */
final class JavaGenericLowering implements AutoCloseable {
    private final StandardJavaFileManager files;
    private Elements elements;
    private Types types;
    private final Map<String, TypeElement> declarations = new HashMap<>();
    private final Map<String, Boolean> conflicts = new HashMap<>();
    private final Map<String, TypeMirror> localTypes = new LinkedHashMap<>();
    private final java.util.List<? extends TypeParameterElement> placeholders;
    private final Map<JCClassDecl, String> sourceNames = new LinkedHashMap<>();
    private final Map<String, TypeElement> projectedElements = new HashMap<>();
    private final Map<Element, String> projectedNames = new IdentityHashMap<>();
    private final Map<URI, java.util.List<JCClassDecl>> projectionOrder = new HashMap<>();
    private final Map<String, java.util.List<JCMethodDecl>> sourceMethods = new LinkedHashMap<>();
    private final Set<String> rawSources = new HashSet<>();
    private final Set<JCClassDecl> adapted = Collections.newSetFromMap(new IdentityHashMap<>());
    private int rawDepth;
    private JCExpression returnType;
    private final Names syntaxNames = new Names();
    private Map<String, JCExpression> variables = new LinkedHashMap<>();
    private TypeElement currentOwner;
    private Map<String, TypeMirror> typeParameters = new LinkedHashMap<>();

    JavaGenericLowering(java.util.List<Path> classPath, Map<String, byte[]> snapshot,
            Map<String, JCClassDecl> sources) throws IOException {
        this(classPath, snapshot, sources, java.util.List.of());
    }

    JavaGenericLowering(java.util.List<Path> classPath, Map<String, byte[]> snapshot,
            Map<String, JCClassDecl> sources, java.util.List<Path> nativeSources) throws IOException {
        this(classPath, snapshot, sources, nativeSources, java.nio.charset.StandardCharsets.UTF_8);
    }

    JavaGenericLowering(java.util.List<Path> classPath, Map<String, byte[]> snapshot,
            Map<String, JCClassDecl> sources, java.util.List<Path> nativeSources, java.nio.charset.Charset encoding) throws IOException {
        var names = new HashSet<String>();
        for (var declaration : sources.values()) collectNames(declaration, names);
        var compiler = ToolProvider.getSystemJavaCompiler();
        files = compiler.getStandardFileManager(null, Locale.ROOT, encoding);
        files.setLocationFromPaths(StandardLocation.CLASS_PATH, classPath);
        for (var location : java.util.List.of(StandardLocation.SOURCE_PATH, StandardLocation.MODULE_PATH,
                StandardLocation.ANNOTATION_PROCESSOR_PATH)) files.setLocationFromPaths(location, java.util.List.of());
        var anchor = new SimpleJavaFileObject(URI.create("string:///FenixGenericAnchor.java"), JavaFileObject.Kind.SOURCE) {
            @Override public CharSequence getCharContent(boolean ignore) { return "final class FenixGenericAnchor<" + java.util.stream.IntStream.range(0, Math.max(1, names.size()))
                    .mapToObj(i -> "Local" + i).collect(java.util.stream.Collectors.joining(",")) + "> {}"; }
        };
        var binaries = new HashMap<String, SnapshotFile>();
        snapshot.forEach((name, bytes) -> binaries.put(name, new SnapshotFile(name, bytes)));
        var inputs = new ForwardingJavaFileManager<StandardJavaFileManager>(files) {
            @Override public Iterable<JavaFileObject> list(Location location, String pkg, Set<JavaFileObject.Kind> kinds,
                    boolean recurse) throws IOException {
                var result = new ArrayList<JavaFileObject>();
                super.list(location, pkg, kinds, recurse).forEach(result::add);
                if (location == StandardLocation.CLASS_PATH && kinds.contains(JavaFileObject.Kind.CLASS))
                    for (var binary : binaries.values()) {
                        int dot = binary.name.lastIndexOf('.');
                        String ownerPackage = dot < 0 ? "" : binary.name.substring(0, dot);
                        if (ownerPackage.equals(pkg) || recurse && ownerPackage.startsWith(pkg+".")) result.add(binary);
                    }
                return result;
            }
            @Override public String inferBinaryName(Location location, JavaFileObject file) {
                return file instanceof SnapshotFile binary ? binary.name : super.inferBinaryName(location, file);
            }
            @Override public JavaFileObject getJavaFileForInput(Location location, String name, JavaFileObject.Kind kind) throws IOException {
                if (location == StandardLocation.CLASS_PATH && kind == JavaFileObject.Kind.CLASS && binaries.containsKey(name))
                    return binaries.get(name);
                return super.getJavaFileForInput(location, name, kind);
            }
        };
        var headers = projectionSources(sources, nativeSources, anchor);
        var task = (JavacTask) compiler.getTask(new StringWriter(), inputs, null,
                java.util.List.of("--release", "25", "-proc:none", "-implicit:none"), null, headers);
        attribute(task);
        boolean improved = omitConflictingRedundantInterfaces();
        improved |= projectBoundVariance();
        if (improved) {
            // Re-attribute the improved graph before making any raw-type choice.
            // Otherwise a removed duplicate still poisons every descendant and
            // causes the old blanket erasure of useful generic parents.
            task = (JavacTask) compiler.getTask(new StringWriter(), inputs, null,
                    java.util.List.of("--release", "25", "-proc:none", "-implicit:none"), null,
                    projectionSources(sources, nativeSources, anchor));
            attribute(task);
        }
        // A Ceylon bottom-type refinement can erase to Object inside a generic
        // return (or to Empty outside it). Keep the original metadata and erase
        // only a return that stock Java cannot use as the inherited return.
        for (int pass = 0; pass < sourceNames.size() && projectInheritedReturns(); pass++) {
            task = (JavacTask) compiler.getTask(new StringWriter(), inputs, null,
                    java.util.List.of("--release", "25", "-proc:none", "-implicit:none"), null,
                    projectionSources(sources, nativeSources, anchor));
            attribute(task);
        }
        placeholders = typeElement("FenixGenericAnchor").getTypeParameters();
        for (String name : sourceNames.values()) {
            TypeElement owner = typeElement(name);
            if (owner != null && (conflicting(owner) || types.directSupertypes(owner.asType()).stream()
                    .anyMatch(t -> t instanceof DeclaredType declared && invalidBounds(declared)))) {
                rawSources.add(name);
            }
        }
        boolean changed;
        do {
            changed = false;
            // A nongeneric source superclass cannot be made raw at its use site;
            // normalize its own parameterized ancestry as part of the same graph.
            for (String name : java.util.List.copyOf(rawSources)) {
                var owner = typeElement(name);
                if (owner == null) continue;
                for (var parent : types.directSupertypes(owner.asType()))
                    if (parent instanceof DeclaredType declared && declared.asElement() instanceof TypeElement type
                            && type.getTypeParameters().isEmpty() && sourceNames.containsValue(sourceName(type)))
                        changed |= rawSources.add(sourceName(type));
            }
            for (String name : sourceNames.values()) {
                var owner = typeElement(name);
                if (owner != null && !rawSources.contains(name) && types.directSupertypes(owner.asType()).stream()
                        .anyMatch(t -> t instanceof DeclaredType declared && declared.asElement() instanceof TypeElement parent
                                && rawSources.contains(sourceName(parent)))) changed |= rawSources.add(name);
            }
        } while (changed);
        // Adapt the whole batch before any unit is printed: a descendant may need
        // the erased subsignature of an inherited final source method.
        for (var entry : sourceNames.entrySet()) if (rawSources.contains(entry.getValue())) {
            currentOwner = typeElement(entry.getValue());
            typeParameters = new LinkedHashMap<>();
            for (Element scope = currentOwner; scope != null; scope = scope.getEnclosingElement()) {
                var parameters = scope instanceof TypeElement type ? type.getTypeParameters()
                        : scope instanceof ExecutableElement method ? method.getTypeParameters() : java.util.List.<TypeParameterElement>of();
                for (var parameter : parameters) typeParameters.putIfAbsent(parameter.getSimpleName().toString(), parameter.asType());
            }
            adaptSource(entry.getKey(), currentOwner); adapted.add(entry.getKey());
        }
        currentOwner = null; typeParameters = new LinkedHashMap<>();
    }

    private ArrayList<JavaFileObject> projectionSources(Map<String, JCClassDecl> sources,
            java.util.List<Path> nativeSources, JavaFileObject anchor) {
        sourceNames.clear(); sourceMethods.clear(); projectionOrder.clear();
        var headers = new ArrayList<JavaFileObject>(); headers.add(anchor);
        files.getJavaFileObjectsFromPaths(nativeSources).forEach(headers::add);
        for (var entry : sources.entrySet()) {
            String name = entry.getKey(); int dot = name.lastIndexOf('.');
            int previous = sourceNames.size();
            String text = (dot < 0 ? "" : "package " + name.substring(0, dot) + ";\n")
                    + new JavaPrinter().print(header(entry.getValue(), name));
            URI uri = URI.create("string:///" + name.replace('.', '/') + ".java");
            projectionOrder.put(uri, sourceNames.keySet().stream().skip(previous).toList());
            headers.add(new SimpleJavaFileObject(uri, JavaFileObject.Kind.SOURCE) {
                @Override public CharSequence getCharContent(boolean ignore) { return text; }
            });
        }
        return headers;
    }

    private void attribute(JavacTask task) throws IOException {
        var units = task.parse();
        task.analyze(); elements = task.getElements(); types = task.getTypes();
        projectedElements.clear(); projectedNames.clear();
        var trees = com.sun.source.util.Trees.instance(task);
        for (var unit : units) {
            var order = projectionOrder.get(unit.getSourceFile().toUri());
            if (order == null) continue;
            new com.sun.source.util.TreePathScanner<Void, Void>() {
                int index;
                @Override public Void visitClass(com.sun.source.tree.ClassTree node, Void ignored) {
                    var source = order.get(index++);
                    if (trees.getElement(getCurrentPath()) instanceof TypeElement type) {
                        String name = sourceNames.get(source);
                        projectedElements.put(name, type); projectedNames.put(type, name);
                    }
                    return super.visitClass(node, ignored);
                }
            }.scan(unit, null);
        }
    }
    private TypeElement typeElement(String name) {
        var projected = projectedElements.get(name);
        return projected != null ? projected : elements.getTypeElement(name);
    }
    private String sourceName(TypeElement type) {
        return projectedNames.getOrDefault(type, type.getQualifiedName().toString());
    }

    private boolean omitConflictingRedundantInterfaces() {
        boolean changed = false;
        for (var entry : sourceNames.entrySet()) {
            var source = entry.getKey(); var owner = typeElement(entry.getValue());
            if (owner == null || owner.getInterfaces().size() != source.implementing.size()
                    || source.mods.annotations.stream().noneMatch(a -> new JavaPrinter().print(a.annotationType)
                        .equals("org.eclipse.ceylon.compiler.java.metadata.SatisfiedTypes"))) continue;
            var keep = new ListBuffer<JCExpression>(); int index = 0;
            for (var syntax : source.implementing) {
                var target = owner.getInterfaces().get(index++);
                boolean redundant = false;
                if (target instanceof DeclaredType declared) {
                    var pending = new ArrayDeque<TypeMirror>();
                    for (var parent : types.directSupertypes(owner.asType())) if (parent != target)
                        pending.addAll(types.directSupertypes(parent));
                    var seen = new HashSet<String>();
                    while (!pending.isEmpty()) {
                        var parent = pending.remove();
                        if (!(parent instanceof DeclaredType inherited) || !seen.add(parent.toString())) continue;
                        if (declared.asElement().equals(inherited.asElement()) && !types.isSameType(target, parent)) {
                            redundant = true; break;
                        }
                        pending.addAll(types.directSupertypes(parent));
                    }
                }
                // Java rejects even a raw plus a parameterized instantiation of
                // the same interface. Keep the more useful composite parent
                // fully generic and inherit its instantiation. The complete
                // Ceylon ancestry is retained by the existing @SatisfiedTypes.
                if (!redundant) keep.append(syntax); else changed = true;
            }
            source.implementing = keep.toList();
        }
        return changed;
    }

    private boolean projectBoundVariance() {
        var required = new HashSet<String>();
        for (String name : sourceNames.values()) {
            var owner = typeElement(name);
            if (owner == null) continue;
            for (var parent : types.directSupertypes(owner.asType()))
                if (parent instanceof DeclaredType declared && invalidBounds(declared))
                    required.add(((TypeElement)declared.asElement()).getQualifiedName().toString());
        }
        boolean changed = false;
        for (var entry : sourceNames.entrySet()) if (required.contains(entry.getValue()))
            for (var parameter : entry.getKey().typarams)
                for (var bound : parameter.bounds) changed |= projectBoundVariance(bound);
        return changed;
    }

    private boolean projectInheritedReturns() {
        boolean changed = false;
        for (var entry : sourceNames.entrySet()) {
            var owner = typeElement(entry.getValue());
            if (owner == null) continue;
            var ordinals = new HashMap<String, Integer>();
            for (var element : owner.getEnclosedElements()) {
                if (!(element instanceof ExecutableElement method) || element.getKind() != ElementKind.METHOD
                        || method.getModifiers().contains(Modifier.STATIC) || method.getModifiers().contains(Modifier.PRIVATE)) continue;
                String key = entry.getValue() + "." + method.getSimpleName();
                var methods = sourceMethods.get(key);
                int ordinal = ordinals.merge(key, 1, Integer::sum) - 1;
                if (methods == null || ordinal >= methods.size()) continue;
                var syntax = methods.get(ordinal);
                var own = (ExecutableType) method.asType();
                var inherited = new ArrayList<ExecutableType>();
                var parents = new ArrayDeque<TypeMirror>(types.directSupertypes(owner.asType()));
                var visited = new HashSet<String>();
                while (!parents.isEmpty()) {
                    var parent = parents.remove();
                    if (!(parent instanceof DeclaredType declared) || !visited.add(parent.toString())) continue;
                    parents.addAll(types.directSupertypes(parent));
                    for (var member : declared.asElement().getEnclosedElements()) {
                        if (!(member instanceof ExecutableElement requirement) || member.getKind() != ElementKind.METHOD
                                || requirement.getModifiers().contains(Modifier.STATIC) || requirement.getModifiers().contains(Modifier.PRIVATE)
                                || !requirement.getSimpleName().equals(method.getSimpleName())) continue;
                        var signature = (ExecutableType) types.asMemberOf(declared, requirement);
                        if (types.isSubsignature(own, signature)) inherited.add(signature);
                    }
                }
                TypeMirror result = own.getReturnType();
                for (var requirement : inherited) {
                    var replacements = new HashMap<Element, TypeMirror>();
                    for (int i = 0; i < Math.min(own.getTypeVariables().size(), requirement.getTypeVariables().size()); i++)
                        replacements.put(requirement.getTypeVariables().get(i).asElement(), own.getTypeVariables().get(i));
                    var expected = substitute(requirement.getReturnType(), replacements);
                    if (result.getKind().isPrimitive() || expected.getKind().isPrimitive()
                            || result.getKind() == TypeKind.VOID || expected.getKind() == TypeKind.VOID
                            || types.isAssignable(result, expected)) continue;
                    var erased = types.erasure(result);
                    // Keep the nominal refining type whenever its raw form is
                    // sufficient; otherwise use the inherited nominal return.
                    if (!types.isAssignable(erased, expected)) erased = types.erasure(expected);
                    if (!(erased instanceof DeclaredType)) continue;
                    var replacement = syntax(erased);
                    if (!new JavaPrinter().print(syntax.restype).equals(new JavaPrinter().print(replacement))) {
                        syntax.restype = replacement; changed = true;
                    }
                }
            }
        }
        return changed;
    }
    private boolean projectBoundVariance(JCExpression bound) {
        if (!(bound instanceof JCTypeApply application)) return false;
        String name = nominalName(application.clazz);
        var owner = name == null ? null : typeElement(name);
        if (owner == null) return false;
        var variance = new ArrayList<String>();
        for (var annotation : owner.getAnnotationMirrors()) {
            if (!annotation.getAnnotationType().toString().equals("org.eclipse.ceylon.compiler.java.metadata.TypeParameters")) continue;
            for (var value : elements.getElementValuesWithDefaults(annotation).entrySet()) if (value.getKey().getSimpleName().contentEquals("value")) {
                if (!(value.getValue().getValue() instanceof java.util.List<?> parameters)) continue;
                for (Object parameter : parameters) {
                    var nested = (javax.lang.model.element.AnnotationMirror)((AnnotationValue)parameter).getValue();
                    String direction = "NONE";
                    for (var item : elements.getElementValuesWithDefaults(nested).entrySet())
                        if (item.getKey().getSimpleName().contentEquals("variance")) direction = item.getValue().getValue().toString();
                    variance.add(direction);
                }
            }
        }
        var args = new ListBuffer<JCExpression>(); boolean changed = false; int index = 0;
        for (var argument : application.arguments) {
            String direction = index < variance.size() ? variance.get(index) : "NONE"; index++;
            if (!(argument instanceof JCWildcard) && (direction.equals("OUT") || direction.equals("IN"))) {
                // Preserve the other arguments instead of making an entire
                // F-bound raw. Ceylon declaration-site variance is represented
                // as a Java wildcard at this upper-bound use site.
                var make = new TreeMaker();
                argument = make.Wildcard(make.TypeBoundKind(direction.equals("OUT") ? BoundKind.EXTENDS : BoundKind.SUPER), argument);
                changed = true;
            }
            args.append(argument);
        }
        if (changed) application.arguments = args.toList();
        return changed;
    }

    // Public javac projects nominal source headers alongside explicit binary inputs.
    // It never sees bodies containing LetExpr, nor contributes diagnostics to Ceylon checking.
    private JCClassDecl header(JCClassDecl source, String name) {
        sourceNames.put(source, name);
        JCClassDecl copy = TreeCopier.copy(source);
        // Nominal bounds need the Ceylon variance, not just Java invariance.
        copy.mods.annotations = org.eclipse.ceylon.fenix.javatree.List.from(copy.mods.annotations.stream()
                .filter(a -> new JavaPrinter().print(a.annotationType).equals("org.eclipse.ceylon.compiler.java.metadata.TypeParameters")).toList());
        copy.mods.flags = (copy.mods.flags & (Flags.PUBLIC | Flags.PRIVATE | Flags.PROTECTED | Flags.STATIC | Flags.INTERFACE)) | Flags.ABSTRACT;
        var members = new ListBuffer<JCTree>();
        for (var member : source.defs) {
            if (member instanceof JCClassDecl nested && !nested.name.toString().isEmpty()) members.append(header(nested, name + "." + nested.name));
            else if (member instanceof JCMethodDecl method) {
                var locals = new ListBuffer<JCStatement>();
                localHeaders(method.body, name, locals);
                if ((method.name.contentEquals("<init>") || (method.mods.flags & Flags.PRIVATE) != 0) && locals.isEmpty()) continue;
                if ((method.mods.flags & Flags.PRIVATE) == 0)
                    sourceMethods.computeIfAbsent(name + "." + method.name, ignored -> new ArrayList<>()).add(method);
                JCMethodDecl signature = TreeCopier.copy(method);
                if (method.name.contentEquals("<init>")) {
                    signature.name = syntaxNames.fromString("$fenix$constructor$" + members.size());
                    signature.restype = new TreeMaker().TypeIdent(TypeTag.VOID);
                }
                signature.mods.annotations = org.eclipse.ceylon.fenix.javatree.List.nil();
                signature.mods.flags = signature.mods.flags & (Flags.PUBLIC | Flags.PRIVATE | Flags.PROTECTED | Flags.STATIC | Flags.FINAL);
                if (method.body == null) {
                    signature.mods.flags |= Flags.ABSTRACT; signature.body = null;
                } else {
                    var make = new TreeMaker();
                    locals.append(make.Throw(make.NewClass(null, org.eclipse.ceylon.fenix.javatree.List.nil(),
                            make.qualified("java.lang.RuntimeException"), org.eclipse.ceylon.fenix.javatree.List.nil(), null)));
                    signature.body = make.Block(0, locals.toList());
                }
                for (var parameter : signature.params) parameter.mods.annotations = org.eclipse.ceylon.fenix.javatree.List.nil();
                members.append(signature);
            }
        }
        copy.defs = members.toList(); return copy;
    }

    // Include local nominal ancestry in the same javac projection as named
    // classes. Bodies stay absent; lexical blocks preserve local-name scopes.
    private void localHeaders(JCTree tree, String owner, ListBuffer<JCStatement> output) {
        if (tree == null) return;
        if (tree instanceof JCClassDecl local) {
            if (!local.name.toString().isEmpty())
                output.append(header(local, owner + ".$local$" + sourceNames.size() + "." + local.name));
            return;
        }
        if (tree instanceof JCBlock block) {
            var statements = new ListBuffer<JCStatement>();
            for (var statement : block.stats) localHeaders(statement, owner, statements);
            if (!statements.isEmpty()) output.append(new TreeMaker().Block(0, statements.toList()));
            return;
        }
        for (Field field : tree.getClass().getFields()) try {
            Object value = field.get(tree);
            if (value instanceof JCTree child) localHeaders(child, owner, output);
            else if (value instanceof org.eclipse.ceylon.fenix.javatree.List<?> list)
                for (Object item : list) if (item instanceof JCTree child) localHeaders(child, owner, output);
        } catch (IllegalAccessException failure) { throw new IllegalStateException(failure); }
    }

    void lower(JCClassDecl declaration) { rewrite(declaration, false); }
    boolean isTypeOwner(String name) { return declaration(new TreeMaker().qualified(name)) != null; }
    Set<String> enclosingTypeOwners(String name) {
        var result = new LinkedHashSet<String>();
        var owner = declaration(new TreeMaker().qualified(name));
        for (Element scope = owner == null ? null : owner.getEnclosingElement(); scope instanceof TypeElement type;
                scope = type.getEnclosingElement()) if (!type.getQualifiedName().toString().isEmpty()) result.add(type.getQualifiedName().toString());
        return result;
    }

    private JCTree rewrite(JCTree tree, boolean bound) {
        if (tree == null) return null;
        int previousDepth = rawDepth;
        JCExpression previousReturn = returnType;
        var previousVariables = variables;
        var previousOwner = currentOwner;
        var previousTypeParameters = typeParameters;
        if (tree instanceof JCClassDecl source) {
            currentOwner = sourceNames.containsKey(source) ? typeElement(sourceNames.get(source)) : null;
            variables = new LinkedHashMap<>(variables);
            typeParameters = new LinkedHashMap<>(typeParameters);
            if (currentOwner != null) for (var parameter : currentOwner.getTypeParameters())
                typeParameters.put(parameter.getSimpleName().toString(), parameter.asType());
            for (var member : source.defs) if (member instanceof JCVariableDecl field) variables.put(field.name.toString(), field.vartype);
        }
        if (tree instanceof JCClassDecl source && rawSources.contains(sourceNames.get(source))) {
            if (adapted.add(source)) adaptSource(source, typeElement(sourceNames.get(source)));
            rawDepth++;
        }
        if (tree instanceof JCMethodDecl method) {
            returnType = method.restype; variables = new LinkedHashMap<>(variables);
            typeParameters = new LinkedHashMap<>(typeParameters);
            if (currentOwner != null) for (var member : currentOwner.getEnclosedElements()) {
                if (member instanceof ExecutableElement signature && signature.getSimpleName().contentEquals(method.name)
                        && signature.getParameters().size() == method.params.size()
                        && signature.getTypeParameters().size() == method.typarams.size()) {
                    for (var parameter : signature.getTypeParameters()) typeParameters.put(parameter.getSimpleName().toString(), parameter.asType());
                    break;
                }
            }
            for (var parameter : method.params) variables.put(parameter.name.toString(), parameter.vartype);
        }
        if (tree instanceof JCBlock) variables = new LinkedHashMap<>(variables);
        if (tree instanceof JCVariableDecl variable) variables.put(variable.name.toString(), variable.vartype);
        if (tree instanceof JCExpression expression && expression.checkedType() != null)
            expression.checkedType((JCExpression)rewrite(expression.checkedType(), false));
        if (tree instanceof LetExpr let && let.resultType() != null)
            let.withResultType((JCExpression)rewrite(let.resultType(), false));
        boolean voidCall = tree instanceof JCMethodInvocation invocation && returnsVoid(invocation);
        JCExpression resultCast = !voidCall && tree instanceof JCMethodInvocation invocation ? erasedReceiverResult(invocation) : null;
        if (resultCast == null && rawDepth > 0 && tree instanceof JCMethodInvocation invocation
                && !voidCall
                && invocation.checkedType() != null && !(invocation.checkedType() instanceof JCPrimitiveTypeTree)
                && !new JavaPrinter().print(invocation.checkedType()).equals("java.lang.Object"))
            resultCast = TreeCopier.copy(invocation.checkedType());
        // A use-site cast may mention source classes or method-local variables that
        // the nominal javac view cannot resolve. Opaque placeholders are used only
        // when neither source nor binary headers supply the scoped type variable.
        if (tree instanceof JCTypeCast cast && cast.clazz instanceof JCTypeApply application) {
            var mirror = mirror(application, true);
            if (mirror instanceof DeclaredType declared && invalidBounds(declared)) cast.clazz = application.clazz;
        }
        if (tree instanceof JCMethodDecl method) {
            boolean unsafe = false;
            for (var parameter : method.typarams)
                for (var upper : parameter.bounds) {
                    var owner = declaration(upper instanceof JCTypeApply a ? a.clazz : upper);
                    unsafe |= owner != null && conflicting(owner);
                }
            if (unsafe) eraseMethod(method);
            returnType = method.restype;
        }
        if (tree instanceof JCTypeApply application) {
            TypeMirror mirror = mirror(application);
            // Upper bounds were variance-projected and re-attributed as a
            // graph. Rechecking a captured recursive wildcard here loses that
            // relation and unnecessarily makes otherwise legal F-bounds raw.
            if (mirror instanceof DeclaredType declared && (!bound && invalidBounds(declared)
                    || bound && conflicting(declared.asElement()))) return application.clazz;
        }
        for (Field field : tree.getClass().getFields()) {
            try {
                Object value = field.get(tree);
                boolean upper = tree instanceof JCTypeParameter && field.getName().equals("bounds");
                if (value instanceof JCTree child) field.set(tree, rewrite(child, upper));
                else if (value instanceof org.eclipse.ceylon.fenix.javatree.List<?> list) {
                    var rewritten = new ListBuffer<JCTree>();
                    boolean trees = true;
                    for (Object item : list) {
                        if (!(item instanceof JCTree child)) { trees = false; break; }
                        rewritten.append(rewrite(child, upper));
                    }
                    if (trees) field.set(tree, rewritten.toList());
                }
            } catch (IllegalAccessException exception) { throw new IllegalStateException(exception); }
        }
        // A checked binding can be narrower than a raw receiver's Object
        // result (including LetExpr temporaries used by membership tests).
        if (tree instanceof JCVariableDecl variable && variable.init != null
                && !(variable.vartype instanceof JCPrimitiveTypeTree)) {
            var actual = expressionType(variable.init);
            var expected = mirror(variable.vartype, true);
            if (actual != null && expected != null
                    && types.isSameType(types.erasure(actual), typeElement("java.lang.Object").asType())
                    && !types.isAssignable(actual, expected))
                variable.init = new TreeMaker().TypeCast(TreeCopier.copy(variable.vartype), variable.init);
        }
        if (rawDepth > 0 && tree instanceof JCReturn returned && returned.expr != null
                && returnType != null && !(returnType instanceof JCPrimitiveTypeTree))
            returned.expr = new TreeMaker().TypeCast(TreeCopier.copy(returnType), returned.expr);
        if (tree instanceof JCMethodInvocation invocation) adaptExplicitArguments(invocation);
        rawDepth = previousDepth; returnType = previousReturn;
        if (tree instanceof JCClassDecl || tree instanceof JCMethodDecl || tree instanceof JCBlock) variables = previousVariables;
        currentOwner = previousOwner;
        typeParameters = previousTypeParameters;
        return resultCast == null ? tree : new TreeMaker().TypeCast(resultCast, (JCExpression)tree);
    }

    private boolean returnsVoid(JCMethodInvocation invocation) {
        TypeMirror receiver = null;
        String selector;
        if (invocation.meth instanceof JCFieldAccess access) {
            selector = access.name.toString(); receiver = expressionType(access.selected);
        } else if (invocation.meth instanceof JCIdent id) {
            selector = id.name.toString(); receiver = currentOwner == null ? null : currentOwner.asType();
        } else return false;
        if (!(receiver instanceof DeclaredType declared)) return false;
        boolean found = false;
        for (var member : elements.getAllMembers((TypeElement)declared.asElement())) {
            if (!(member instanceof ExecutableElement method) || !method.getSimpleName().contentEquals(selector)
                    || method.getParameters().size() != invocation.args.size()) continue;
            if (method.getReturnType().getKind() != TypeKind.VOID) return false;
            found = true;
        }
        return found;
    }

    // Checked Ceylon covariance may be wider than a Java utility's invariant
    // parameter. Adapt only a uniquely resolved, explicitly instantiated call
    // whose erased argument already satisfies the nominal parameter.
    private void adaptExplicitArguments(JCMethodInvocation invocation) {
        if (invocation.typeargs == null || invocation.typeargs.isEmpty()
                || !(invocation.meth instanceof JCFieldAccess access)) return;
        if (nominalName(access.selected) == null) return;
        var owner = declaration(access.selected);
        if (owner == null) return;
        var candidates = elements.getAllMembers(owner).stream()
                .filter(member -> member instanceof ExecutableElement method
                        && method.getSimpleName().contentEquals(access.name.toString())
                        && method.getParameters().size() == invocation.args.size()
                        && method.getTypeParameters().size() == invocation.typeargs.size())
                .map(member -> (ExecutableElement)member).toList();
        if (candidates.size() != 1) return;
        var method = candidates.getFirst();
        var substitutions = new HashMap<Element, TypeMirror>();
        int i = 0;
        for (var argument : invocation.typeargs) {
            var actual = mirror(argument, false);
            if (actual == null) return;
            substitutions.put(method.getTypeParameters().get(i++), actual);
        }
        var args = new ListBuffer<JCExpression>();
        i = 0;
        for (var argument : invocation.args) {
            var actual = expressionType(argument);
            var formal = substitute(method.getParameters().get(i++).asType(), substitutions);
            if (actual != null && formal instanceof DeclaredType && !types.isAssignable(actual, formal)
                    && types.isAssignable(types.erasure(actual), types.erasure(formal)))
                argument = new TreeMaker().TypeCast(syntax(formal), argument);
            args.append(argument);
        }
        invocation.args = args.toList();
    }

    private TypeMirror expressionType(JCExpression expression) {
        if (expression instanceof LetExpr let) return let.resultType() != null
                ? mirror(let.resultType(), true) : expressionType((JCExpression)let.expr);
        if (expression instanceof JCIdent id) {
            if (id.name.contentEquals("this")) return currentOwner == null ? null : currentOwner.asType();
            return mirror(variables.get(id.name.toString()), true);
        }
        if (expression instanceof JCParens parens) return expressionType(parens.expr);
        if (expression instanceof JCTypeCast cast) return mirror(cast.clazz, true);
        if (expression instanceof JCNewClass creation) return mirror(creation.clazz, true);
        if (expression != null && expression.checkedType() != null) return mirror(expression.checkedType(), true);
        return null;
    }

    // Keep the instantiated result when Java sees only the erased receiver.
    private JCExpression erasedReceiverResult(JCMethodInvocation invocation) {
        if (!(invocation.meth instanceof JCFieldAccess access)) return null;
        JCExpression receiver = access.selected;
        while (receiver instanceof JCParens parens) receiver = parens.expr;
        var type = receiver instanceof JCTypeCast cast ? mirror(cast.clazz, true) : expressionType(receiver);
        if (!(type instanceof DeclaredType declared)) return null;
        boolean raw = declared.getTypeArguments().isEmpty() && !((TypeElement)declared.asElement()).getTypeParameters().isEmpty();
        if (!raw && !invalidBounds(declared)) return null;
        if (invocation.checkedType() != null && !(invocation.checkedType() instanceof JCPrimitiveTypeTree))
            return TreeCopier.copy(invocation.checkedType());
        if (raw) return null;
        for (var member : elements.getAllMembers((TypeElement)declared.asElement())) {
            if (!(member instanceof ExecutableElement method) || !method.getSimpleName().contentEquals(access.name.toString())
                    || method.getParameters().size() != invocation.args.size()) continue;
            var signature = (ExecutableType)types.asMemberOf(declared, method);
            if (signature.getReturnType().getKind() == TypeKind.VOID || signature.getReturnType().getKind().isPrimitive()) return null;
            // Method variables may not be in scope here. Existing transformer casts handle them.
            if (signature.getReturnType() instanceof TypeVariable variable && method.getTypeParameters().contains(variable.asElement())) return null;
            return syntax(signature.getReturnType());
        }
        return null;
    }

    private JCExpression syntax(TypeMirror type) {
        var make = new TreeMaker();
        if (type.getKind().isPrimitive() || type.getKind() == TypeKind.VOID)
            return make.TypeIdent(TypeTag.valueOf(type.getKind().name()));
        if (type instanceof WildcardType wildcard) return syntax(wildcard.getExtendsBound() == null
                ? typeElement("java.lang.Object").asType() : wildcard.getExtendsBound());
        if (type instanceof TypeVariable variable) return syntax(variable.getUpperBound());
        if (type instanceof ArrayType array) return make.TypeArray(syntax(array.getComponentType()));
        if (type instanceof DeclaredType declared) {
            var base = make.qualified(((TypeElement)declared.asElement()).getQualifiedName().toString());
            // The result cast needs only the nominal JVM type; source metadata keeps its arguments.
            return base;
        }
        return null;
    }

    private record Required(ExecutableType original, ExecutableType raw, String name) {}

    private void adaptSource(JCClassDecl source, TypeElement owner) {
        var required = new ArrayList<Required>();
        var pending = new ArrayDeque<TypeMirror>(types.directSupertypes(owner.asType()));
        var seen = new HashSet<String>();
        while (!pending.isEmpty()) {
            var next = pending.remove();
            if (!(next instanceof DeclaredType parent) || !seen.add(parent.toString())) continue;
            for (var member : parent.asElement().getEnclosedElements()) {
                if (!(member instanceof ExecutableElement method) || method.getKind() != ElementKind.METHOD
                        || method.getModifiers().contains(Modifier.STATIC) || method.getModifiers().contains(Modifier.PRIVATE)) continue;
                required.add(new Required((ExecutableType)types.asMemberOf(parent, method),
                        (ExecutableType)types.asMemberOf((DeclaredType)types.erasure(parent), method), method.getSimpleName().toString()));
            }
            pending.addAll(types.directSupertypes(parent));
        }
        source.extending = erase(source.extending, Map.of());
        var parents = new ListBuffer<JCExpression>();
        for (var parent : source.implementing) parents.append(erase(parent, Map.of()));
        source.implementing = parents.toList();
        var signatures = new HashSet<String>();
        boolean metadata = source.mods.annotations.stream().anyMatch(a -> new JavaPrinter().print(a.annotationType)
                .equals("org.eclipse.ceylon.compiler.java.metadata.Ceylon"));
        for (var member : source.defs) if (member instanceof JCMethodDecl method) signatures.add(signature(method));
        var bridges = new ListBuffer<JCTree>();
        for (var member : source.defs) {
            if (!(member instanceof JCMethodDecl method) || method.name.contentEquals("<init>")
                    || (method.mods.flags & (Flags.PRIVATE | Flags.STATIC)) != 0) continue;
            boolean override = method.mods.annotations.stream().anyMatch(a -> new JavaPrinter().print(a.annotationType).equals("java.lang.Override"));
            for (var inherited : required) {
                if (!method.name.contentEquals(inherited.name) || method.params.size() != inherited.original.getParameterTypes().size()) continue;
                boolean matches = true;
                for (int i = 0; i < method.params.size(); i++) {
                    var actual = mirror(method.params.get(i).vartype, true);
                    var expected = inherited.original.getParameterTypes().get(i);
                    matches &= actual != null && (sameErasure(actual, expected) || override
                            && types.isSubtype(types.erasure(actual), types.erasure(expected)));
                }
                if (!matches) continue;
                boolean same = true;
                for (int i = 0; i < method.params.size(); i++) {
                    var actual = mirror(method.params.get(i).vartype, true);
                    same &= sameErasure(actual, inherited.raw.getParameterTypes().get(i));
                }
                if (same) adaptParameters(method, inherited.raw);
                else if (method.body != null && (source.mods.flags & Flags.INTERFACE) == 0) {
                    JCMethodDecl bridge = bridge(method, inherited.raw, metadata);
                    if (signatures.add(signature(bridge))) bridges.append(bridge);
                    // The typed Ceylon entry may no longer directly override the raw
                    // Java entry. Its bridge does; retain the semantic actual flag.
                    var annotations = new ListBuffer<JCAnnotation>();
                    for (var annotation : method.mods.annotations)
                        if (!new JavaPrinter().print(annotation.annotationType).equals("java.lang.Override")) annotations.append(annotation);
                    if (metadata && override && !method.mods.annotations.stream().anyMatch(a -> new JavaPrinter().print(a.annotationType)
                            .equals("ceylon.language.ActualAnnotation$annotation$")))
                        annotations.append(new TreeMaker().Annotation(new TreeMaker().qualified("ceylon.language.ActualAnnotation$annotation$"),
                                org.eclipse.ceylon.fenix.javatree.List.nil()));
                    method.mods.annotations = annotations.toList();
                }
            }
        }
        source.defs = source.defs.appendList(bridges.toList());
        // A raw interface can also require the erased subsignature of a generic
        // implementation inherited from a source/binary superclass.
        if ((source.mods.flags & Flags.INTERFACE) == 0) for (var inherited : required) {
            for (var member : elements.getAllMembers(owner)) {
                if (!(member instanceof ExecutableElement method) || !method.getSimpleName().contentEquals(inherited.name)
                        || method.getParameters().size() != inherited.raw.getParameterTypes().size()
                        || !(method.getEnclosingElement() instanceof TypeElement parent) || parent == owner || parent.getKind().isInterface()
                        || method.getModifiers().contains(Modifier.ABSTRACT)
                        || method.getModifiers().contains(Modifier.STATIC) || method.getModifiers().contains(Modifier.PRIVATE)) continue;
                var actual = (ExecutableType)types.asMemberOf((DeclaredType)owner.asType(), method);
                boolean same = true;
                for (int i = 0; i < actual.getParameterTypes().size(); i++)
                    same &= sameErasure(actual.getParameterTypes().get(i), inherited.raw.getParameterTypes().get(i));
                if (!same || types.isSubsignature(actual, inherited.raw)) continue;
                if (method.getModifiers().contains(Modifier.FINAL)) {
                    for (var implementation : sourceMethods.getOrDefault(parent.getQualifiedName() + "." + method.getSimpleName(), java.util.List.of()))
                        if (implementation.params.size() == method.getParameters().size()) adaptParameters(implementation, inherited.raw);
                    continue;
                }
                JCMethodDecl bridge = inheritedBridge(inherited.name, inherited.raw, actual.getReturnType(), metadata);
                if (signatures.add(signature(bridge))) source.defs = source.defs.append(bridge);
            }
        }
    }

    private JCMethodDecl inheritedBridge(String name, ExecutableType raw, TypeMirror actualReturn, boolean metadata) {
        var make = new TreeMaker();
        var parameters = new ListBuffer<JCVariableDecl>(); var arguments = new ListBuffer<JCExpression>();
        for (int i = 0; i < raw.getParameterTypes().size(); i++) {
            var argument = syntaxNames.fromString("$fenix$bridge$" + i);
            parameters.append(make.VarDef(make.Modifiers(Flags.PARAMETER), argument, syntax(types.erasure(raw.getParameterTypes().get(i))), null));
            arguments.append(make.Ident(argument));
        }
        var call = make.Apply(org.eclipse.ceylon.fenix.javatree.List.nil(),
                make.Select(make.Ident(syntaxNames.fromString("super")), syntaxNames.fromString(name)), arguments.toList());
        JCExpression result = syntax(types.erasure(actualReturn));
        JCStatement statement = raw.getReturnType().getKind() == TypeKind.VOID ? make.Exec(call)
                : make.Return(result instanceof JCPrimitiveTypeTree ? call : make.TypeCast(TreeCopier.copy(result), call));
        var annotations = metadata ? org.eclipse.ceylon.fenix.javatree.List.of(make.Annotation(
                make.qualified("org.eclipse.ceylon.compiler.java.metadata.Ignore"), org.eclipse.ceylon.fenix.javatree.List.nil()))
                : org.eclipse.ceylon.fenix.javatree.List.<JCAnnotation>nil();
        return make.MethodDef(make.Modifiers(Flags.PUBLIC, annotations), syntaxNames.fromString(name), result,
                org.eclipse.ceylon.fenix.javatree.List.nil(), parameters.toList(), org.eclipse.ceylon.fenix.javatree.List.nil(),
                make.Block(0, org.eclipse.ceylon.fenix.javatree.List.of(statement)), null);
    }

    private boolean sameErasure(TypeMirror a, TypeMirror b) {
        return types.isSameType(types.erasure(a), types.erasure(b));
    }

    private String signature(JCMethodDecl method) {
        var parameters = new ArrayList<String>();
        for (var parameter : method.params) {
            var type = mirror(parameter.vartype, true);
            parameters.add(type == null ? new JavaPrinter().print(parameter.vartype) : types.erasure(type).toString());
        }
        return method.name + "(" + String.join(",", parameters) + ")";
    }

    private void adaptParameters(JCMethodDecl method, ExecutableType raw) {
        var make = new TreeMaker();
        var substitutions = new LinkedHashMap<String, JCExpression>();
        for (var parameter : method.typarams) substitutions.put(parameter.name.toString(), parameter.bounds.isEmpty()
                ? make.qualified("java.lang.Object") : erase(TreeCopier.copy(parameter.bounds.head), substitutions));
        method.typarams = org.eclipse.ceylon.fenix.javatree.List.nil();
        method.restype = (JCExpression)substituteSyntax(method.restype, substitutions, true);
        substituteSyntax(method.body, substitutions, false);
        var locals = new ListBuffer<JCStatement>();
        var reserved = new HashSet<String>(); collectNames(method, reserved);
        for (int i = 0; i < method.params.size(); i++) {
            var parameter = method.params.get(i);
            JCExpression original = (JCExpression)substituteSyntax(TreeCopier.copy(parameter.vartype), substitutions, true);
            JCExpression erased = syntax(types.erasure(raw.getParameterTypes().get(i)));
            parameter.vartype = original;
            if (new JavaPrinter().print(original).equals(new JavaPrinter().print(erased))) continue;
            var name = parameter.name;
            parameter.vartype = erased;
            if (method.body != null) {
                String alias = name + "$fenix$erased";
                while (!reserved.add(alias)) alias += "$";
                parameter.name = syntaxNames.fromString(alias);
                locals.append(make.VarDef(make.Modifiers(Flags.FINAL), name, original,
                        make.TypeCast(TreeCopier.copy(original), make.Ident(parameter.name))));
            }
        }
        if (method.body != null) method.body.stats = locals.toList().appendList(method.body.stats);
    }

    private JCMethodDecl bridge(JCMethodDecl target, ExecutableType raw, boolean metadata) {
        var make = new TreeMaker();
        var parameters = new ListBuffer<JCVariableDecl>();
        var arguments = new ListBuffer<JCExpression>();
        for (int i = 0; i < target.params.size(); i++) {
            var name = syntaxNames.fromString("$fenix$bridge$" + i);
            parameters.append(make.VarDef(make.Modifiers(Flags.PARAMETER), name,
                    syntax(types.erasure(raw.getParameterTypes().get(i))), null));
            arguments.append(make.TypeCast(TreeCopier.copy(target.params.get(i).vartype), make.Ident(name)));
        }
        var call = make.Apply(org.eclipse.ceylon.fenix.javatree.List.nil(), make.Select(make.Ident(syntaxNames.fromString("this")), target.name), arguments.toList());
        JCStatement statement = raw.getReturnType().getKind() == TypeKind.VOID ? make.Exec(call) : make.Return(call);
        var annotations = metadata ? org.eclipse.ceylon.fenix.javatree.List.of(
                        make.Annotation(make.qualified("org.eclipse.ceylon.compiler.java.metadata.Ignore"), org.eclipse.ceylon.fenix.javatree.List.nil()))
                : org.eclipse.ceylon.fenix.javatree.List.<JCAnnotation>nil();
        return make.MethodDef(make.Modifiers(Flags.PUBLIC, annotations),
                target.name, syntax(types.erasure(raw.getReturnType())), org.eclipse.ceylon.fenix.javatree.List.nil(), parameters.toList(),
                org.eclipse.ceylon.fenix.javatree.List.nil(), make.Block(0, org.eclipse.ceylon.fenix.javatree.List.of(statement)), null);
    }

    // A changed generic bound would stop overriding an unchanged binary method.
    // Emit its erased Java subsignature (JLS 8.4.2), keeping Ceylon metadata and descriptors.
    private void eraseMethod(JCMethodDecl method) {
        var substitutions = new LinkedHashMap<String, JCExpression>();
        for (var parameter : method.typarams)
            substitutions.put(parameter.name.toString(), parameter.bounds.isEmpty()
                    ? new TreeMaker().qualified("java.lang.Object") : erase(parameter.bounds.head, substitutions));
        method.typarams = org.eclipse.ceylon.fenix.javatree.List.nil();
        method.restype = erase(method.restype, substitutions);
        for (var parameter : method.params) parameter.vartype = erase(parameter.vartype, substitutions);
        substituteSyntax(method.body, substitutions, false);
    }

    private JCExpression erase(JCExpression syntax, Map<String, JCExpression> substitutions) {
        if (syntax instanceof JCTypeApply application) return erase(application.clazz, substitutions);
        if (syntax instanceof JCIdent id && substitutions.containsKey(id.name.toString()))
            return TreeCopier.copy(substitutions.get(id.name.toString()));
        if (syntax instanceof JCArrayTypeTree array) array.elemtype = erase(array.elemtype, substitutions);
        return syntax;
    }

    private JCTree substituteSyntax(JCTree tree, Map<String, JCExpression> substitutions, boolean type) {
        if (tree == null) return null;
        if (tree instanceof JCExpression expression && expression.checkedType() != null)
            expression.checkedType((JCExpression)substituteSyntax(expression.checkedType(), substitutions, true));
        if (tree instanceof LetExpr let && let.resultType() != null)
            let.withResultType((JCExpression)substituteSyntax(let.resultType(), substitutions, true));
        if (type && tree instanceof JCIdent id && substitutions.containsKey(id.name.toString()))
            return TreeCopier.copy(substitutions.get(id.name.toString()));
        if (tree instanceof JCClassDecl nested && nested.typarams.nonEmpty()) {
            substitutions = new LinkedHashMap<>(substitutions);
            for (var parameter : nested.typarams) substitutions.remove(parameter.name.toString());
        }
        for (Field field : tree.getClass().getFields()) {
            try {
                Object value = field.get(tree);
                String slot = field.getName();
                boolean childType = type || slot.equals("vartype") || slot.equals("restype") || slot.equals("typeargs")
                        || slot.equals("bounds") || slot.equals("thrown") || slot.equals("implementing")
                        || slot.equals("extending") || slot.equals("elemtype")
                        || slot.equals("clazz") && (tree instanceof JCTypeCast || tree instanceof JCNewClass || tree instanceof JCTypeApply);
                if (value instanceof JCTree child) field.set(tree, substituteSyntax(child, substitutions, childType));
                else if (value instanceof org.eclipse.ceylon.fenix.javatree.List<?> list) {
                    var rewritten = new ListBuffer<JCTree>();
                    boolean trees = true;
                    for (Object item : list) {
                        if (!(item instanceof JCTree child)) { trees = false; break; }
                        rewritten.append(substituteSyntax(child, substitutions, childType));
                    }
                    if (trees) field.set(tree, rewritten.toList());
                }
            } catch (IllegalAccessException exception) { throw new IllegalStateException(exception); }
        }
        return tree;
    }

    private TypeElement declaration(JCTree syntax) {
        String name = nominalName(syntax);
        if (name == null) name = new JavaPrinter().print(syntax);
        if (!declarations.containsKey(name)) declarations.put(name, typeElement(name));
        return declarations.get(name);
    }

    private TypeMirror mirror(JCTree syntax) { return mirror(syntax, false); }

    private TypeMirror mirror(JCTree syntax, boolean locals) {
        if (syntax instanceof JCPrimitiveTypeTree primitive) return primitive.typetag == TypeTag.VOID
                ? types.getNoType(TypeKind.VOID) : types.getPrimitiveType(TypeKind.valueOf(primitive.typetag.name()));
        if (syntax instanceof JCTypeApply application) {
            var owner = declaration(application.clazz);
            if (owner == null) return null; // Source types remain governed by their checked Ceylon model.
            var arguments = new ArrayList<TypeMirror>();
            for (var argument : application.arguments) {
                var type = mirror(argument, locals);
                if (type == null) return null;
                arguments.add(type);
            }
            if (owner.getTypeParameters().size() != arguments.size()) return null;
            return declaredType(owner, application.clazz, arguments.toArray(TypeMirror[]::new), locals);
        }
        if (syntax instanceof JCWildcard wildcard) {
            var type = wildcard.inner == null ? null : mirror(wildcard.inner, locals);
            if (wildcard.inner != null && type == null) return null;
            return types.getWildcardType(wildcard.kind.kind == BoundKind.EXTENDS ? type : null,
                    wildcard.kind.kind == BoundKind.SUPER ? type : null);
        }
        if (syntax instanceof JCArrayTypeTree array) {
            var element = mirror(array.elemtype, locals);
            return element == null ? null : types.getArrayType(element);
        }
        if (syntax instanceof JCIdent || syntax instanceof JCFieldAccess) {
            if (syntax instanceof JCIdent id && typeParameters.containsKey(id.name.toString())) return typeParameters.get(id.name.toString());
            var owner = declaration(syntax);
            if (owner != null) return owner.getTypeParameters().isEmpty()
                    ? declaredType(owner, syntax, new TypeMirror[0], locals) : types.erasure(owner.asType());
            String name = new JavaPrinter().print(syntax);
            if (locals)
                return localTypes.computeIfAbsent(name, ignored -> placeholders.get(localTypes.size()).asType());
            return null;
        }
        return null;
    }

    private DeclaredType declaredType(TypeElement owner, JCTree syntax, TypeMirror[] arguments, boolean locals) {
        if (!owner.getModifiers().contains(Modifier.STATIC)
                && owner.asType() instanceof DeclaredType nominal && nominal.getEnclosingType() instanceof DeclaredType enclosing) {
            // A non-generic intermediate member still carries its outer instance's
            // arguments (Outer<T>.Middle.Inner<U>), not just an adjacent TypeApply.
            if (syntax instanceof JCFieldAccess access && mirror(access.selected, locals) instanceof DeclaredType selected
                    && selected.asElement().equals(owner.getEnclosingElement())) enclosing = selected;
            return types.getDeclaredType(enclosing, owner, arguments);
        }
        return types.getDeclaredType(owner, arguments);
    }

    private boolean conflicting(Element element) {
        if (!(element instanceof TypeElement owner)) return false;
        return conflicts.computeIfAbsent(owner.getQualifiedName().toString(), ignored -> {
            var seen = new HashMap<Element, TypeMirror>();
            var pending = new ArrayDeque<TypeMirror>();
            pending.add(owner.asType());
            while (!pending.isEmpty()) {
                var type = pending.remove();
                if (!(type instanceof DeclaredType declared)) continue;
                var earlier = seen.putIfAbsent(declared.asElement(), declared);
                if (earlier != null) {
                    if (!types.isSameType(earlier, declared)) return true;
                    continue;
                }
                pending.addAll(types.directSupertypes(declared));
            }
            return false;
        });
    }

    private boolean invalidBounds(DeclaredType declared) {
        var owner = (TypeElement) declared.asElement();
        var actuals = declared.getTypeArguments();
        var captured = ((DeclaredType) types.capture(declared)).getTypeArguments();
        var substitutions = new HashMap<Element, TypeMirror>();
        for (int i = 0; i < actuals.size(); i++) substitutions.put(owner.getTypeParameters().get(i), captured.get(i));
        for (int i = 0; i < actuals.size(); i++) {
            TypeMirror actual = actuals.get(i);
            boolean wildcard = actual instanceof WildcardType;
            if (actual instanceof WildcardType w) {
                actual = w.getExtendsBound() == null ? w.getSuperBound() : w.getExtendsBound();
                if (actual == null) continue;
            }
            for (var formalBound : owner.getTypeParameters().get(i).getBounds()) {
                var upper = substitute(formalBound, substitutions);
                // A wildcard between unrelated interfaces may be inhabited. Only reject a
                // projected supertype with incompatible arguments; concrete arguments must subtype.
                if (!types.isSubtype(actual, upper) && (!wildcard
                        || types.isSubtype(types.erasure(actual), types.erasure(upper)))) return true;
            }
        }
        return false;
    }

    private TypeMirror substitute(TypeMirror type, Map<Element, TypeMirror> substitutions) {
        return switch (type) {
            case TypeVariable variable -> substitutions.getOrDefault(variable.asElement(), variable);
            case DeclaredType declared -> {
                if (declared.getTypeArguments().isEmpty()) yield declared;
                var args = declared.getTypeArguments().stream().map(t -> substitute(t, substitutions)).toArray(TypeMirror[]::new);
                if (declared.getEnclosingType() instanceof DeclaredType enclosing)
                    yield types.getDeclaredType((DeclaredType) substitute(enclosing, substitutions), (TypeElement)declared.asElement(), args);
                yield types.getDeclaredType((TypeElement)declared.asElement(), args);
            }
            case WildcardType wildcard -> types.getWildcardType(
                    wildcard.getExtendsBound() == null ? null : substitute(wildcard.getExtendsBound(), substitutions),
                    wildcard.getSuperBound() == null ? null : substitute(wildcard.getSuperBound(), substitutions));
            case ArrayType array -> types.getArrayType(substitute(array.getComponentType(), substitutions));
            default -> type;
        };
    }

    private static String nominalName(JCTree tree) {
        if (tree instanceof JCTypeApply application) return nominalName(application.clazz);
        if (tree instanceof JCIdent id) return id.name.toString();
        if (tree instanceof JCFieldAccess access) {
            String owner = nominalName(access.selected);
            return owner == null ? null : owner.isEmpty() ? access.name.toString() : owner + "." + access.name;
        }
        return null;
    }

    private static void collectNames(JCTree tree, Set<String> names) {
        if (tree == null) return;
        if (tree instanceof JCVariableDecl variable) names.add(variable.name.toString());
        String name = nominalName(tree);
        if (name != null) names.add(name);
        for (Field field : tree.getClass().getFields()) try {
            Object value = field.get(tree);
            if (value instanceof JCTree child) collectNames(child, names);
            else if (value instanceof org.eclipse.ceylon.fenix.javatree.List<?> list)
                for (Object item : list) if (item instanceof JCTree child) collectNames(child, names);
        } catch (IllegalAccessException exception) { throw new IllegalStateException(exception); }
    }

    private static final class SnapshotFile extends SimpleJavaFileObject {
        final String name;
        final byte[] bytes;
        SnapshotFile(String name, byte[] bytes) {
            super(URI.create("memory:///"+name.replace('.', '/')+".class"), Kind.CLASS);
            this.name = name;
            this.bytes = bytes;
        }
        @Override public InputStream openInputStream() { return new ByteArrayInputStream(bytes); }
    }

    @Override public void close() throws IOException { files.close(); }
}
