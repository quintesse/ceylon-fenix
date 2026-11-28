package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.SourcePositions;
import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedDeclarationGraph;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** Registered class declarations, native type parameter keys and the two original argument maps. */
final class TypeParameterMapsProduct {
    static final String RECORD = "META-INF/ceylon-fenix/registered-type-parameter-maps.tsv";
    static final String INITIALIZERS = "META-INF/ceylon-fenix/runtime-nominal-initializers.tsv";
    private static final String DECL = "ceylon.language.meta.declaration.";
    private static final String DECL_PATH = "ceylon/language/meta/declaration/";
    private static final String META = "org/eclipse/ceylon/compiler/java/runtime/metamodel/";
    private static final String SOURCE = "language/src/" + DECL_PATH;
    private static final String TD = "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor";
    private static final String MODEL = "org/eclipse/ceylon/model/typechecker/model/";
    static final String ANYTHING_SOURCE = "language/src/ceylon/language/Anything.ceylon";
    private static final String NULLABLE_OPEN = "@org.eclipse.ceylon.compiler.java.metadata.TypeInfo(\"ceylon.language::Null|ceylon.language.meta.declaration::OpenType\")";
    private record Span(int first, int last) {
        String read(List<String> lines) { return String.join("\n", lines.subList(first-1, last)) + "\n"; }
    }
    private record Wrapper(String name, String sha256, Span header, List<Span> members, List<String> imports) {
        String path() { return META + "decl/" + name + ".java"; }
    }
    private static Span at(int first, int last) { return new Span(first, last); }
    private static final List<Wrapper> WRAPPERS = List.of(
            new Wrapper("NestableDeclarationImpl", "75d2925ad48618c0828db999b837510ed3c3f27b0ac5d608516ef859cab9de8c",
                    at(27,30), List.of(at(32,103),at(112,125)),
                    List.of("ceylon.language.meta.declaration.Module", "ceylon.language.meta.declaration.Package")),
            new Wrapper("ClassOrInterfaceDeclarationImpl", "618f4c21b5dcdaca6e898ca2e0e101772a2dee287a6c234d578390fe6b5bd752",
                    at(57,61), List.of(at(63,64),at(76,76),at(83,85),at(364,374),at(376,385),at(478,482),at(540,563)),
                    List.of("ceylon.language.Sequential", "java.lang.reflect.AnnotatedElement",
                            "org.eclipse.ceylon.compiler.java.runtime.metamodel.AnnotationBearing", "org.eclipse.ceylon.compiler.java.metadata.Name", "ceylon.language.meta.declaration.OpenType")),
            new Wrapper("ClassDeclarationImpl", "628ccdf8266b3a8dcfe548486bcbff2a0540ef3fd93413fa1c4552e9f4ced913",
                    at(55,59), List.of(at(61,62),at(66,68),at(114,117),at(135,153),at(439,464)),List.of()),
            new Wrapper("ClassWithInitializerDeclarationImpl", "b96fe8013a4e3d5abcb682e91ca19a23d8dbf3e9a83ae83abef4aaad2648a114",
                    at(38,42),List.of(at(44,49),at(58,62),at(110,125)),List.of()),
            new Wrapper("TypeParameterImpl", "ade67be2bdb4b775fa257f3ea5cec93b212ef4ae311867efd73565b7d48bfa95",
                    at(29,32),List.of(at(34,157)),List.of("ceylon.language.Sequential", "ceylon.language.empty_",
                            "ceylon.language.meta.declaration.AnnotatedDeclaration", "ceylon.language.meta.declaration.OpenType",
                            "org.eclipse.ceylon.compiler.java.Util", "org.eclipse.ceylon.model.typechecker.model.TypeParameter")));

    static Map<String, String> nativePins() {
        var result = new TreeMap<String, String>();
        for (var wrapper : WRAPPERS) result.put("language/runtime/" + wrapper.path(), wrapper.sha256());
        return result;
    }

    private record Member(String name, String javaType, String descriptor, boolean unary) {
        String method() { return unary ? name : SourceLibrarySymbols.getter(name); }
        String parameters() { return unary ? "Ljava/lang/String;" : ""; }
        String signature() { return "(" + parameters() + ")" + descriptor; }
    }
    private static Member value(String name, String type) {
        var binary = type.equals("String") ? "java/lang/String" : type.equals("Object") ? "java/lang/Object" : DECL_PATH + type;
        return new Member(name, type.equals("String") || type.equals("Object") ? "java.lang." + type : type, "L" + binary + ";", false);
    }
    private static Member sequence(String name, String type) {
        return new Member(name, "ceylon.language.Sequential<? extends " + type + ">", "Lceylon/language/Sequential;", false);
    }
    private static Member flag(String name) { return new Member(name, "boolean", "Z", false); }
    private static final Map<String, List<Member>> SLOTS = Map.of(
            "GenericDeclaration", List.of(sequence("typeParameterDeclarations","TypeParameter"),
                    new Member("getTypeParameterDeclaration","TypeParameter","L" + DECL_PATH + "TypeParameter;", true)),
            "TypeParameter", List.of(value("container","NestableDeclaration"), value("variance","Variance"),
                    flag("defaulted"), value("defaultTypeArgument","OpenType"), sequence("caseTypes","OpenType"), sequence("satisfiedTypes","OpenType")),
            "NestableDeclaration", List.of(value("containingPackage","Package"), value("containingModule","Module"),value("container","Object"),
                    flag("toplevel"),flag("actual"),flag("formal"),flag("default"),flag("shared"),flag("static")),
            "ClassOrInterfaceDeclaration",List.of(flag("isAlias")),
            "ClassDeclaration",List.of(flag("anonymous"),flag("annotation"),flag("abstract"),flag("serializable"),flag("final")),
            "ClassWithInitializerDeclaration",List.of(), "TypedDeclaration", List.of(), "OpenType",List.of());
    private static final Map<String,List<String>> PARENTS = Map.of(
            "GenericDeclaration", List.of(), "TypeParameter",List.of("Declaration"),
            "NestableDeclaration",List.of("AnnotatedDeclaration","TypedDeclaration"), "ClassOrInterfaceDeclaration",List.of("NestableDeclaration","GenericDeclaration"),
            "ClassDeclaration",List.of("ClassOrInterfaceDeclaration"),"ClassWithInitializerDeclaration",List.of("ClassDeclaration"),
            "TypedDeclaration",List.of(), "OpenType",List.of());

    private static final String CHARACTER = "ceylon.language.Character";
    private static final String SINGLETON = "ceylon.language.Singleton";
    private record Header(String binary, String checkedSource, String extended, String extendsDigest) {}
    private record CheckedRow(String kind, String input, int line, String declaration, Slot slot) {}
    private final List<CheckedRow> rows = new ArrayList<>();
    private final List<String> sourceRows = new ArrayList<>();
    private final List<Header> headers = new ArrayList<>();
    private final Map<String, String> digests;

    private TypeParameterMapsProduct(Map<String, String> digests) { this.digests = digests; }

    static TypeParameterMapsProduct emit(CheckedRuntimeAllocation allocation, Map<String, String> generated,
            Map<String, String> digests) {
        var result = new TypeParameterMapsProduct(digests);
        var graph = allocation.graph();
        result.header(graph, CHARACTER);
        result.header(graph, SINGLETON);
        var sources = new LinkedHashMap<String, String>();
        for (var name : new java.util.TreeSet<>(SLOTS.keySet())) {
            var path = SOURCE + name + ".ceylon";
            var input = graph.unit(path);
            var model = (ClassOrInterface) input.unit().compilationUnit().getUnit().getPackage().getDirectMember(name,null,false);
            var root = graph.root(model);
            var binary = CheckedRuntimeAllocation.canonicalBinary(model);
            var parents = model.getSatisfiedTypes().stream().map(type -> type.getDeclaration().getName()).toList();
            if (!parents.equals(PARENTS.get(name))) throw new IllegalStateException("Wrong checked declaration parents " + binary + ": " + parents);
            var source = DECL_PATH + name + ".java";
            allocation.claimContributionOwner(model, CheckedRuntimeAllocation.Writer.TYPE_PARAMETERS, binary, source);
            var owner = new Slot(binary,"<type>","L" + DECL_PATH + name + ";");
            result.bind(allocation, root, owner, "checked-owner");
            var text = new StringBuilder("package " + DECL.substring(0, DECL.length()-1) + ";\n")
                    .append("@org.eclipse.ceylon.compiler.java.metadata.Ceylon(major = 8)\n")
                    .append(CheckedEmissionRuntimeProduct.checkedTypeMetadata(model)).append("public interface ").append(name);
            if (!parents.isEmpty()) text.append(" extends ").append(String.join(", ",parents));
            text.append(" {\n    org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor $TypeDescriptor$ = ")
                    .append("org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor.klass(").append(name).append(".class);\n");
            var selected = new java.util.HashSet<Integer>();
            selected.add(root.branch().line());
            for (var member : SLOTS.get(name)) {
                var actual = model.getDirectMember(member.name(),null,false);
                if (actual == null || !actual.isShared() || !actual.isFormal())
                    throw new IllegalStateException("Missing checked formal slot " + binary + "." + member.name());
                var site = graph.sites(actual).stream().filter(CheckedDeclarationGraph.Site::executable).findFirst().orElseThrow();
                selected.add(site.branch().line());
                var slot = new Slot(binary,member.method(),member.signature());
                result.bind(allocation,site,slot,"checked-formal");
                text.append("    ");
                if (member.name().equals("defaultTypeArgument")) text.append(NULLABLE_OPEN).append(' ');
                text.append(member.javaType()).append(' ').append(slot.member())
                        .append(member.unary() ? "(java.lang.String name);\n" : "();\n");
            }
            for (var branch : input.declarations()) if (!selected.contains(branch.line()))
                result.rows.add(new CheckedRow("omitted",path,branch.line(),branch.name(),new Slot("","","")));
            sources.put(source,text.append("}\n").toString());
        }
        allocation.publish(CheckedRuntimeAllocation.Writer.TYPE_PARAMETERS,sources,generated);
        return result;
    }

    private void bind(CheckedRuntimeAllocation allocation, CheckedDeclarationGraph.Site site, Slot slot, String kind) {
        allocation.contribution(site.syntax(),slot,kind);
        rows.add(new CheckedRow(kind,site.unit().sourceName(),site.branch().line(),site.declaration().getQualifiedNameString(),slot));
        for (var edge : allocation.graph().signature(site))
            rows.add(new CheckedRow("checked-" + edge.kind().name().toLowerCase(java.util.Locale.ROOT),site.unit().sourceName(),
                    site.branch().line(),edge.target()==null ? "" : edge.target().getQualifiedNameString(),slot));
    }

    private void header(CheckedDeclarationGraph graph, String binary) {
        var name = binary.substring(binary.lastIndexOf('.')+1);
        var input = "language/src/ceylon/language/" + name + ".ceylon";
        var unit = graph.unit(input).unit().compilationUnit().getUnit();
        var model = (org.eclipse.ceylon.model.typechecker.model.Class) unit.getPackage().getDirectMember(name, null, false);
        if (!model.isToplevel() || model.getUnit() != unit || !graph.root(model).unit().sourceName().equals(input)
                || !unit.getPackage().getNameAsString().equals("ceylon.language")
                || model.hasConstructors() || model.hasEnumerated() || model.isAnonymous() || model.getParameterList() == null
                || model.getParameterList().getParameters().size() != 1 || model.getTypeParameters().size() != (binary.equals(SINGLETON) ? 1 : 0))
            throw new IllegalStateException("Unsupported checked initializer class: " + binary);
        var initializer = model.getParameterList().getParameters().getFirst();
        if (initializer.isDefaulted() || initializer.isSequenced() || initializer.getModel().getContainer() != model)
            throw new IllegalStateException("Unsupported checked primary initializer parameter: " + binary);
        var extended = "none";
        var extendsDigest = "none";
        if (binary.equals(SINGLETON)) {
            var element = model.getTypeParameters().getFirst();
            var constraint = element.getExtendedType();
            if (!element.getName().equals("Element") || element.getDeclaration()!=model || element.getContainer()!=model
                    || element.getUnit()!=unit || !element.isCovariant() || element.isContravariant() || element.isDefaulted()
                    || element.getDefaultTypeArgument()!=null || !element.getSatisfiedTypes().isEmpty()
                    || element.getCaseTypes()!=null && !element.getCaseTypes().isEmpty()
                    || !initializer.getType().isExactly(element.getType())
                    || constraint==null || constraint.getDeclaration()!=unit.getAnythingDeclaration()
                    || !constraint.getDeclaration().isShared()
                    || !(constraint.getDeclaration() instanceof org.eclipse.ceylon.model.typechecker.model.Class top) || !top.isAbstract()
                    || !graph.root(top).unit().sourceName().equals(ANYTHING_SOURCE))
                throw new IllegalStateException("Unsupported checked Singleton Element shape: " + element);
            extended = constraint.getDeclaration().getQualifiedNameString();
            extendsDigest = java.util.Objects.requireNonNull(digests.get(ANYTHING_SOURCE));
        } else if (!initializer.getType().isExactly(model.getType())) {
            throw new IllegalStateException("Unexpected Character primary initializer argument");
        }
        headers.add(new Header(binary,input,extended,extendsDigest));
    }

    void stage(Path root, Path rawRoot, List<Path> inputs, Map<String, byte[]> raw, Map<String, String> provenance) throws IOException {
        for (var wrapper : WRAPPERS) {
            var upstream = "language/runtime/" + wrapper.path();
            var bytes = raw.get(upstream);
            var path = rawRoot.resolve(wrapper.path());
            Files.createDirectories(path.getParent());
            Files.write(path,bytes);
            var output = root.resolve(wrapper.path());
            Files.createDirectories(output.getParent());
            inputs.add(Files.writeString(output, project(path,bytes,wrapper), java.nio.file.StandardOpenOption.CREATE_NEW));
            provenance.put(upstream,wrapper.sha256());
        }
        for (var row : rows) provenance.put(row.input(),digests.get(row.input()));
    }

    private String project(Path raw, byte[] bytes, Wrapper spec) throws IOException {
        var text = new String(bytes,StandardCharsets.UTF_8);
        var original = text.lines().toList();
        return IsolatedJavac.parse(List.of(raw),(unit,positions) -> {
            var owner = unit.getTypeDecls().stream().filter(ClassTree.class::isInstance).map(ClassTree.class::cast)
                    .filter(tree -> tree.getSimpleName().contentEquals(spec.name())).findFirst().orElseThrow();
            for (var item : owner.getMembers()) {
                int first = line(unit,positions.getStartPosition(unit,item));
                int last = line(unit,positions.getEndPosition(unit,item)-1);
                var selected = spec.members().stream().filter(span -> first<=span.last() && last>=span.first()).toList();
                if (selected.isEmpty()) continue;
                if (selected.size()!=1 || first < selected.getFirst().first() || last > selected.getFirst().last())
                    throw new IllegalStateException("Incomplete pinned declaration in " + spec.name() + " at " + first);
                var name = item instanceof MethodTree method ? method.getName() + "("
                        + String.join(",",method.getParameters().stream().map(p->p.getType().toString()).toList()) + ")"
                        : ((VariableTree)item).getName().toString();
                sourceRows.add(String.join("\t","native-span","language/runtime/" + spec.path(),spec.sha256(),
                        first + "-" + last,name,NativeNumbers.digest(at(first,last).read(original).getBytes(StandardCharsets.UTF_8))));
            }
            var out = new StringBuilder(text.substring(0,text.indexOf("package "))).append("package ").append(unit.getPackageName()).append(";\n");
            var imports = new ArrayList<>(spec.imports());
            imports.addAll(List.of("org.eclipse.ceylon.compiler.java.metadata.Ceylon","org.eclipse.ceylon.compiler.java.metadata.Ignore",
                    "org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor"));
            for (var possible : List.of("org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel", "org.eclipse.ceylon.compiler.java.metadata.TypeInfo",
                    "org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType"))
                if (unit.getImports().stream().anyMatch(input -> input.getQualifiedIdentifier().toString().equals(possible))) imports.add(possible);
            for (var name : imports) {
                if (unit.getImports().stream().noneMatch(input -> input.getQualifiedIdentifier().toString().equals(name)))
                    throw new IllegalStateException("Missing pinned native import " + spec.name() + ": " + name);
                out.append("import ").append(name).append(";\n");
            }
            out.append(spec.header().read(original));
            for (var span : spec.members()) out.append(span.read(original));
            if (spec.name().equals("ClassOrInterfaceDeclarationImpl")) out.append("""
                        private volatile boolean initialised;
                        protected final void checkInit() {
                            if (!initialised) {
                                synchronized (Metamodel.getLock()) {
                                    if (!initialised) {
                                        var model = (org.eclipse.ceylon.model.typechecker.model.ClassOrInterface) declaration;
                                        typeParameters = Metamodel.getTypeParameters(model);
                                        initialised = true;
                                    }
                                }
                            }
                        }
                    """);
            var selected = out.append("}\n").toString();
            if (spec.name().equals("TypeParameterImpl")) {
                selected = replace(selected, "        this.declaration = declaration;",
                        "        Metamodel.checkTypeParameter(declaration);\n        this.declaration = declaration;");
                selected = replace(selected, "    private void init() {",
                        "    private void init() {\n        Metamodel.checkTypeParameter(declaration);");
                selected = replace(selected, "container = Metamodel.getOrCreateMetamodel(declaration.getDeclaration());",
                        "container = Metamodel.getOrCreateClassOrInterface(declaration.getDeclaration());");
            }
            return selected;
        }).getFirst();
    }

    static byte[] extendGraph(byte[] input) {
        var source = new String(input, StandardCharsets.UTF_8);
        source = replace(source,"import org.eclipse.ceylon.common.Backend;", """
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ClassWithInitializerDeclarationImpl;
                import org.eclipse.ceylon.model.typechecker.model.Declaration;
                import org.eclipse.ceylon.common.Backend;""");
        source = replace(source,"Map<Package, PackageImpl> packages) implements", """
                Map<Package, PackageImpl> packages,
                    Map<Declaration, ClassWithInitializerDeclarationImpl> classWrappers) implements""");
        source = replace(source,"synchronized ModuleImpl moduleWrapper(Module member)", """
                        Class<?> physicalClass(Declaration member) {
                            for (var entry : declarations.entrySet())
                                if (entry.getValue() == member) return entry.getKey();
                            throw new IllegalArgumentException("Unbound semantic declaration: " + member.getName());
                        }

                        synchronized ClassWithInitializerDeclarationImpl classWrapper(Declaration member) {
                            var physical = physicalClass(member);
                            var selected = declarations.get(physical);
                            if (selected.hasConstructors() || selected.hasEnumerated() || selected.isAnonymous())
                                throw new IllegalArgumentException("Unsupported registered constructor declaration: " + member.getName());
                            var pkg = owners.get(physical);
                            if (pkg.getDirectMember(selected.getName(), null, false) != selected || selected.getUnit().getPackage() != pkg)
                                throw new IllegalArgumentException("Unbound registered declaration package: " + member.getName());
                            moduleWrapper(pkg.getModule());
                            return classWrappers.computeIfAbsent(selected, key -> new ClassWithInitializerDeclarationImpl(selected));
                        }

                        synchronized ModuleImpl moduleWrapper(Module member)""");
        source = replace(source,"base, List.of(language, base), new IdentityHashMap<>(), new IdentityHashMap<>());",
                "base, List.of(language, base), new IdentityHashMap<>(), new IdentityHashMap<>(), new IdentityHashMap<>());");
        source = replace(source,"            if (arity != 0 && (!(arguments.getFirst() instanceof TypeDescriptor.Class argument)\n"
                + "                    || argument.getKlass() != ceylon.language.Character.class))\n"
                + "                throw new IllegalArgumentException(\"Expected the registered Character argument\");", """
                            if (arity != 0 && arguments.getFirst() != TypeDescriptor.NothingType
                                    && (!(arguments.getFirst() instanceof TypeDescriptor.Class argument)
                                        || argument.getKlass() != ceylon.language.Character.class))
                                throw new IllegalArgumentException("Expected the registered Character or Nothing argument");""");
        source = replace(source,"        var declarations = new IdentityHashMap<Class<?>, org.eclipse.ceylon.model.typechecker.model.Class>();", """
                        var initializers = language.getDirectPackage(name);
                        var anything = new org.eclipse.ceylon.model.typechecker.model.Class();
                        anything.setName("Anything");
                        anything.setAbstract(true);
                        anything.setShared(true);
                        anything.setContainer(initializers);
                        anything.setScope(initializers);
                        var anythingUnit = unit(initializers, "language/src/ceylon/language/Anything.ceylon");
                        anything.setUnit(anythingUnit);
                        anythingUnit.addDeclaration(anything);
                        initializers.addMember(anything);
                        var declarations = new IdentityHashMap<Class<?>, org.eclipse.ceylon.model.typechecker.model.Class>();""");
        source = replace(source, "        declaration.setName(fields.get(\"name\"));", """
                        if (!"primary".equals(fields.get("initializer"))
                                || !"false".equals(fields.get("hasConstructors"))
                                || !"false".equals(fields.get("hasEnumerated")) || !"false".equals(fields.get("isAnonymous")))
                            throw new IllegalArgumentException("Unsupported checked initializer shape: " + fields.get("name"));
                        declaration.setName(fields.get("name"));""");
        source = replace(source, "            parameter.setUnit(unit);", """
                            parameter.setUnit(unit);
                            if (!"ceylon.language::Anything".equals(fields.get("extended")))
                                throw new IllegalArgumentException("Unsupported checked parameter extension: " + name);
                            parameter.setExtendedType(unit.getAnythingType());""");
        source = replace(source, "public static List<Module> installedModules()", """
                    public static Object getLock() { return requiredGraph(); }

                    public static Class<?> physicalClass(Declaration member) { return requiredGraph().physicalClass(member); }

                    public static ClassWithInitializerDeclarationImpl declarationWrapper(Class<?> owner) {
                        var installed = requiredGraph();
                        var model = installed.declarations().get(owner);
                        if (model == null) throw new IllegalArgumentException("Unbound nominal owner: " + owner.getName());
                        return installed.classWrapper(model);
                    }

                    public static ClassWithInitializerDeclarationImpl declarationWrapper(Declaration model) {
                        return requiredGraph().classWrapper(model);
                    }

                    public static void checkTypeParameter(TypeParameter parameter) {
                        var enclosing = parameter.getDeclaration();
                        if (physicalClass(enclosing) != ceylon.language.Singleton.class
                                || enclosing.getTypeParameters().size() != 1 || enclosing.getTypeParameters().getFirst() != parameter
                                || parameter.getContainer() != enclosing || parameter.getUnit() != enclosing.getUnit()
                                || !parameter.getName().equals("Element") || !parameter.isCovariant() || parameter.isContravariant()
                                || parameter.isDefaulted() || parameter.getDefaultTypeArgument() != null
                                || !parameter.getSatisfiedTypes().isEmpty()
                                || parameter.getCaseTypes() != null && !parameter.getCaseTypes().isEmpty()
                                || parameter.getExtendedType() == null || !parameter.getExtendedType().isAnything())
                            throw new IllegalArgumentException("Unsupported registered type parameter: " + parameter.getName());
                    }

                    public static List<Module> installedModules()""");
        return source.getBytes(StandardCharsets.UTF_8);
    }

    static String extendMetamodel(String base, ClassTree owner, CompilationUnitTree unit, SourcePositions positions,
            List<String> source) {
        var projected = replace(base, "import java.util.Map;", """
                import java.util.Map;
                import java.util.List;
                import java.util.LinkedHashMap;
                import java.lang.reflect.Constructor;
                import org.eclipse.ceylon.compiler.java.language.InternalMap;
                import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                import org.eclipse.ceylon.compiler.java.metadata.Name;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.NestableDeclarationImpl;
                import org.eclipse.ceylon.model.typechecker.model.Declaration;
                import org.eclipse.ceylon.model.typechecker.model.Reference;
                import org.eclipse.ceylon.model.typechecker.model.Scope;
                import ceylon.language.Iterator;
                import ceylon.language.empty_;
                import ceylon.language.meta.declaration.AnnotatedDeclaration;""");
        var descriptorFields = at(160,165).read(source).replace("ceylon.language.Anything.$TypeDescriptor$",
                        "TypeDescriptor.klass(ceylon.language.Anything.class)")
                .replace("TypeDescriptor.tuple(false, false, -1, TD_ClosedTypeOfAnything, ceylon.language.meta.declaration.Variance.$TypeDescriptor$)",
                        "fixedTypeArgument(TD_ClosedTypeOfAnything, ceylon.language.meta.declaration.Variance.$TypeDescriptor$)")
                .replace("private static final TypeDescriptor TD_ClosedTypeOfAnything", "public static final TypeDescriptor TD_ClosedTypeOfAnything")
                .replace("private static final TypeDescriptor TD_ClosedTypeArgument", "public static final TypeDescriptor TD_ClosedTypeArgument");
        projected = replace(projected, "import java.util.Map;", """
                import java.util.Map;
                import ceylon.language.Null;
                import ceylon.language.sequence_;
                import ceylon.language.meta.model.Generic;""");
        projected = replace(projected, "    private Metamodel() {}", "    private Metamodel() {}\n\n" + descriptorFields);
        var methods = new StringBuilder();
        var lookup = DeclarationContainersProduct.select(owner,unit,positions,source,"getOrCreateMetamodel",List.of("java.lang.Class<?>"),1373,1388);
        methods.append(lookup.substring(0,lookup.indexOf('{')+1)).append("""

                        return RegisteredLanguageModel.declarationWrapper(klass);
                    }
                """);
        var semantic = owner.getMembers().stream().filter(MethodTree.class::isInstance).map(MethodTree.class::cast)
                .filter(method -> method.getName().contentEquals("getOrCreateMetamodel") && method.getTypeParameters().size()==1
                    && method.getParameters().size()==1 && method.getParameters().getFirst().getType().toString().endsWith(".Declaration"))
                .findFirst().orElseThrow();
        if (line(unit,positions.getStartPosition(unit,semantic))!=384 || !at(391,397).read(source).contains("new org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ClassWithInitializerDeclarationImpl"))
            throw new IllegalStateException("Unexpected original semantic declaration dispatch");
        methods.append("""
                    public static org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ClassWithInitializerDeclarationImpl getOrCreateMetamodel(Declaration declaration) {
                        return RegisteredLanguageModel.declarationWrapper(declaration);
                    }

                    public static Object getLock() { return RegisteredLanguageModel.getLock(); }

                    public static void checkTypeParameter(TypeParameter parameter) {
                        RegisteredLanguageModel.checkTypeParameter(parameter);
                    }

                    private static TypeDescriptor fixedTypeArgument(TypeDescriptor first, TypeDescriptor second) {
                        var tail = TypeDescriptor.klass(ceylon.language.Tuple.class, second, second,
                                TypeDescriptor.klass(ceylon.language.Empty.class));
                        return TypeDescriptor.klass(ceylon.language.Tuple.class,
                                TypeDescriptor.tupleUnion(first, second), first, tail);
                    }

                    private static void requireArgumentMap(ceylon.language.meta.declaration.GenericDeclaration wrapper, Reference reference) {
                        if (!(wrapper instanceof org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ClassWithInitializerDeclarationImpl declared)
                                || !(reference instanceof Type closed) || closed.getDeclaration() != declared.declaration
                                || getOrCreateMetamodel(declared.declaration) != declared)
                            throw new IllegalArgumentException("Argument map needs the matching registered declaration and type");
                        var parameters = closed.getDeclaration().getTypeParameters();
                        if (parameters.isEmpty()) {
                            if (!closed.getTypeArguments().isEmpty()) throw new IllegalArgumentException("Unexpected Character type arguments");
                            return;
                        }
                        var parameter = parameters.getFirst();
                        checkTypeParameter(parameter);
                        var argument = closed.getTypeArguments().get(parameter);
                        if (closed.getTypeArguments().size() != 1 || argument == null || !argument.isNothing()
                                || closed.getVarianceOverrides() == null || !closed.getVarianceOverrides().isEmpty())
                            throw new IllegalArgumentException("Argument map needs the supported registered Singleton<Nothing> type");
                    }
                """);
        var empty = DeclarationContainersProduct.select(owner,unit,positions,source,"getMetamodelSequential",List.of("List<Type>"),611,624);
        if (!empty.contains("if(types.isEmpty())")) throw new IllegalStateException("Invalid original open-type sequence guard");
        methods.append(at(612,614).read(source)).append("""
                        throw new IllegalArgumentException("Registered nonempty open-type sequences are unsupported");
                    }
                """);
        methods.append(DeclarationContainersProduct.select(owner,unit,positions,source,"getJavaConstructor",
                List.of("org.eclipse.ceylon.model.typechecker.model.Class","String"),801,815));
        methods.append(DeclarationContainersProduct.select(owner,unit,positions,source,"getPackage",
                List.of("org.eclipse.ceylon.model.typechecker.model.Declaration"),1085,1092));
        methods.append(DeclarationContainersProduct.select(owner,unit,positions,source,"getTypeParameters",
                List.of("org.eclipse.ceylon.model.typechecker.model.Generic"),1456,1464));
        methods.append(DeclarationContainersProduct.select(owner,unit,positions,source,"findDeclarationByName",
                List.of("Sequential<? extends DeclarationType>","String"),1466,1478));
        methods.append(DeclarationContainersProduct.select(owner,unit,positions,source,"getContainer",
                List.of("Declaration"),1480,1488));
        for (var name : List.of("getTypeArguments","getTypeArgumentWithVariances")) {
            boolean variance = name.endsWith("Variances");
            var original = DeclarationContainersProduct.select(owner,unit,positions,source,name,
                    List.of("ceylon.language.meta.declaration.GenericDeclaration","Reference"),variance?1516:1494,variance?1540:1514);
            methods.append(replace(original, "Reference appliedFunction) {",
                    "Reference appliedFunction) {\n        requireArgumentMap(declaration, appliedFunction);"));
        }
        methods.append(DeclarationContainersProduct.select(owner,unit,positions,source,"hashCode",List.of("NestableDeclarationImpl","String"),1921,1929));
        methods.append(DeclarationContainersProduct.select(owner,unit,positions,source,"equalsForSameType",List.of("NestableDeclarationImpl","NestableDeclarationImpl"),1931,1937));
        methods.append(MapItemsSources.nativeMethods(owner, unit, positions, source));
        projected = replace(projected,"public static Class<?> getJavaClass(Object model) {", """
                    public static Class<?> getJavaClass(Declaration model) {
                        return RegisteredLanguageModel.physicalClass(model);
                    }

                    public static Class<?> getJavaClass(Object model) {""");
        var terminal = projected.stripTrailing();
        return terminal.substring(0,terminal.lastIndexOf('}')) + methods + "}\n";
    }

    void record(Path classes) throws IOException {
        var ledger = new StringBuilder("kind\tsource\tsha256\tline\tdeclaration\towner\tmember\tdescriptor\n");
        for (var row : rows) {
            var slot = row.slot();
            if (row.kind().equals("checked-formal")) {
                var model = ClassFile.of().parse(classes.resolve(slot.owner().replace('.','/') + ".class"));
                if (model.methods().stream().noneMatch(method -> method.methodName().equalsString(slot.member())
                        && method.methodType().equalsString(slot.descriptor())))
                    throw new IOException("Missing registered declaration slot " + slot);
            }
            ledger.append(String.join("\t",row.kind(),row.input(),digests.get(row.input()),Integer.toString(row.line()),
                    row.declaration(),slot.owner(),slot.member(),slot.descriptor())).append('\n');
        }
        for (var line : sourceRows) ledger.append(line).append('\n');
        for (var wrapper : WRAPPERS) {
            var entry = wrapper.path().replace(".java",".class");
            ledger.append("native-class\t").append(entry).append('\t')
                    .append(NativeNumbers.digest(Files.readAllBytes(classes.resolve(entry)))).append('\n');
        }
        var shared = ClassFile.of().parse(classes.resolve(META + "Metamodel.class"));
        for (var name : List.of("getTypeArguments","getTypeArgumentWithVariances")) {
            var instructions = shared.methods().stream().filter(method -> method.methodName().equalsString(name))
                    .flatMap(method -> method.code().stream()).flatMap(code -> code.elementStream())
                    .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast).toList();
            requireCall(instructions, Opcode.INVOKESTATIC, META + "Metamodel", "getAppliedMetamodel",
                    "(L" + MODEL + "Type;)Lceylon/language/meta/model/Type;");
            requireCall(instructions, Opcode.INVOKEINTERFACE, DECL_PATH + "GenericDeclaration", "getTypeParameterDeclarations",
                    "()Lceylon/language/Sequential;");
            requireCall(instructions, Opcode.INVOKEINTERFACE, "ceylon/language/Iterator", "next", "()Ljava/lang/Object;");
            requireCall(instructions, Opcode.INVOKESTATIC, "ceylon/language/finished_", "get_", "()Lceylon/language/Finished;");
            requireCall(instructions, Opcode.INVOKEVIRTUAL, MODEL + "Reference", "getTypeArguments", "()Ljava/util/Map;");
            requireCall(instructions, Opcode.INVOKESPECIAL, "org/eclipse/ceylon/compiler/java/language/InternalMap", "<init>",
                    "(L" + TD + ";L" + TD + ";Ljava/util/Map;)V");
            if (name.endsWith("Variances")) {
                requireCall(instructions, Opcode.INVOKESTATIC, META + "Metamodel", "modelVarianceToMetaModel",
                        "(Ljava/util/Map;L" + MODEL + "TypeParameter;)L" + DECL_PATH + "Variance;");
                requireCall(instructions, Opcode.INVOKESTATIC, "ceylon/language/Tuple", "instance",
                        "(L" + TD + ";[Ljava/lang/Object;)Lceylon/language/Tuple;");
            }
            for (var insn : instructions) ledger.append(String.join("\t","native-invoke",name,insn.opcode().name(),
                    insn.owner().asInternalName(),insn.name().stringValue(),insn.type().stringValue())).append('\n');
        }
        ledger.append("adaptation\tMetamodel\t384,1373-1388\tinstalled class identity and graph lock\n")
                .append("adaptation\tClassOrInterfaceDeclarationImpl\t88-122,173\tinitialize type parameters independently\n")
                .append("adaptation\tTypeParameterImpl\t49-76\tverified unconstrained recipe with original empty and container assignments\n")
                .append("adaptation\tMetamodel\t160-165\tactual Anything and fixed positional Tuple descriptors\n")
                .append("adaptation\tMetamodel\t1494-1540\tgate exact installed recipe before original map bodies\n");
        Files.writeString(classes.resolve(RECORD),ledger);
        var shapes = new StringBuilder("owner\tsource\tsha256\tinitializer\thasConstructors\thasEnumerated\tisAnonymous\textended\textended_sha256\n");
        for (var header : headers) shapes.append(String.join("\t",header.binary(),header.checkedSource(),
                digests.get(header.checkedSource()),"primary","false","false","false",header.extended(),header.extendsDigest())).append('\n');
        Files.writeString(classes.resolve(INITIALIZERS),shapes);
    }

    private static void requireCall(List<InvokeInstruction> instructions, Opcode opcode, String owner,
            String name, String descriptor) throws IOException {
        if (instructions.stream().noneMatch(call -> call.opcode() == opcode && call.owner().asInternalName().equals(owner)
                && call.name().equalsString(name) && call.type().equalsString(descriptor)))
            throw new IOException("Missing registered native argument dispatch: " + owner + "." + name + descriptor);
    }

    private static int line(CompilationUnitTree unit,long pos) {
        return Math.toIntExact(unit.getLineMap().getLineNumber(pos));
    }

    private static String replace(String text, String needle, String value) {
        if (text.indexOf(needle)<0 || text.indexOf(needle)!=text.lastIndexOf(needle))
            throw new IllegalStateException("Missing unique projection seam: " + needle);
        return text.replace(needle,value);
    }
}
