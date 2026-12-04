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
    private final Elements elements;
    private final Types types;
    private final Map<String, TypeElement> declarations = new HashMap<>();
    private final Map<String, Boolean> conflicts = new HashMap<>();
    private final Map<String, TypeMirror> localTypes = new LinkedHashMap<>();
    private final java.util.List<? extends TypeParameterElement> placeholders;

    JavaGenericLowering(java.util.List<Path> classPath, Map<String, byte[]> snapshot,
            Map<String, JCClassDecl> sources) throws IOException {
        var names = new HashSet<String>();
        for (var declaration : sources.values()) collectNames(declaration, names);
        var compiler = ToolProvider.getSystemJavaCompiler();
        files = compiler.getStandardFileManager(null, Locale.ROOT, java.nio.charset.StandardCharsets.UTF_8);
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
        var task = (JavacTask) compiler.getTask(new StringWriter(), inputs, null,
                java.util.List.of("--release", "25", "-proc:none", "-implicit:none"), null, java.util.List.of(anchor));
        task.parse();
        task.analyze();
        elements = task.getElements();
        types = task.getTypes();
        placeholders = elements.getTypeElement("FenixGenericAnchor").getTypeParameters();
    }

    void lower(JCClassDecl declaration) { rewrite(declaration, false); }

    private JCTree rewrite(JCTree tree, boolean bound) {
        if (tree == null) return null;
        JCExpression resultCast = tree instanceof JCMethodInvocation invocation ? erasedReceiverResult(invocation) : null;
        // A use-site cast may mention source classes or method-local variables that
        // the binary-only javac model cannot resolve. Test its binary bounds with
        // opaque type variables; never project declaration headers from this view.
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
        }
        if (tree instanceof JCTypeApply application) {
            TypeMirror mirror = mirror(application);
            if (mirror instanceof DeclaredType declared && (invalidBounds(declared)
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
        return resultCast == null ? tree : new TreeMaker().TypeCast(resultCast, (JCExpression)tree);
    }

    // Keep the instantiated result when Java sees only the erased receiver.
    private JCExpression erasedReceiverResult(JCMethodInvocation invocation) {
        if (!(invocation.meth instanceof JCFieldAccess access)) return null;
        JCExpression receiver = access.selected;
        while (receiver instanceof JCParens parens) receiver = parens.expr;
        if (!(receiver instanceof JCTypeCast cast)) return null;
        var type = mirror(cast.clazz, true);
        if (!(type instanceof DeclaredType declared)) return null;
        boolean raw = !(cast.clazz instanceof JCTypeApply) && !((TypeElement)declared.asElement()).getTypeParameters().isEmpty();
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
        if (type instanceof WildcardType wildcard) return syntax(wildcard.getExtendsBound() == null
                ? elements.getTypeElement("java.lang.Object").asType() : wildcard.getExtendsBound());
        if (type instanceof TypeVariable variable) return syntax(variable.getUpperBound());
        if (type instanceof ArrayType array) return make.TypeArray(syntax(array.getComponentType()));
        if (type instanceof DeclaredType declared) {
            var base = make.qualified(((TypeElement)declared.asElement()).getQualifiedName().toString());
            // The result cast needs only the nominal JVM type; source metadata keeps its arguments.
            return base;
        }
        return null;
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
        String name = new JavaPrinter().print(syntax);
        if (!declarations.containsKey(name)) declarations.put(name, elements.getTypeElement(name));
        return declarations.get(name);
    }

    private TypeMirror mirror(JCTree syntax) { return mirror(syntax, false); }

    private TypeMirror mirror(JCTree syntax, boolean locals) {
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
            return types.getDeclaredType(owner, arguments.toArray(TypeMirror[]::new));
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
            var owner = declaration(syntax);
            if (owner != null) return types.erasure(owner.asType());
            String name = new JavaPrinter().print(syntax);
            if (locals)
                return localTypes.computeIfAbsent(name, ignored -> placeholders.get(localTypes.size()).asType());
            return null;
        }
        return null;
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
        if (tree instanceof JCIdent id) return id.name.toString();
        if (tree instanceof JCFieldAccess access) {
            String owner = nominalName(access.selected);
            return owner == null ? null : owner + "." + access.name;
        }
        return null;
    }

    private static void collectNames(JCTree tree, Set<String> names) {
        if (tree == null) return;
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
