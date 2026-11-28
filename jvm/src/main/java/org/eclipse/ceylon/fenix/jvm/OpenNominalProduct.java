package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.util.SourcePositions;
import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedDeclarationGraph;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

import static org.eclipse.ceylon.fenix.jvm.AppliedInterfaceGraph.replace;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** Checked open interfaces and the original registered open producers. */
final class OpenNominalProduct {
    static final String RECORD = "META-INF/ceylon-fenix/registered-open-nominal.tsv";
    private static final String DECL = "ceylon.language.meta.declaration.";
    private static final String PATH = "ceylon/language/meta/declaration/";
    private static final String LANG = "language/src/" + PATH;
    private static final String NATIVE = "language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/decl/";
    private static final String NATIVE_BINARY = "org/eclipse/ceylon/compiler/java/runtime/metamodel/decl/";
    private static final String MODEL_BINARY = "org/eclipse/ceylon/model/typechecker/model/";
    private static final String META_BINARY = "org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel";
    static final String METAMODEL = "language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel.java";
    private static final String COMMON = "OpenClassOrInterfaceType";
    private static final String VARIABLE = "OpenTypeVariable";
    private static final String CLASS = "OpenClassType";
    private static final String INTERFACE = "OpenInterfaceType";
    private static final List<String> FACES = List.of(COMMON, CLASS, INTERFACE, VARIABLE);
    static final Map<String, String> NATIVE_PINS = Map.of(
            NATIVE + "OpenClassTypeImpl.java", "33b3e73e2394bc85bc24788dcfefbb269cca0c6cf4ffd63351659a61b73efa5c",
            NATIVE + "OpenInterfaceTypeImpl.java", "079e054bf8aa6b1d134b1405137244abce31eb31a20eee5535ddbdd9f0d7aa2b",
            NATIVE + "OpenClassOrInterfaceTypeImpl.java", "3fa351577baae6572768f2391d6c05751193743ca1ee53dfce27225c229b5152",
            NATIVE + "OpenTypeVariableImpl.java", "69cb7d5b9a461fee3c20d23cd9063e1078683394eebc7acb15e1274f6f731e6a");

    private record Member(String name, String java, String descriptor) {}
    private static Member direct(String name, String type) { return new Member(name, type, "L" + PATH + type + ";"); }
    private static Member generic(String name, String owner, String type) { return new Member(name,
            "ceylon.language." + owner + "<" + type + ">", "Lceylon/language/" + owner + ";"); }
    private static final String PAIR = "ceylon.language.Sequence<? extends java.lang.Object>";
    private static final Map<String, List<Member>> FORMALS = Map.of(
            COMMON, List.of(direct("declaration", "ClassOrInterfaceDeclaration"), direct("extendedType", CLASS),
                    generic("satisfiedTypes", "Sequential", "? extends " + INTERFACE),
                    generic("typeArguments", "Map", "? extends TypeParameter, ? extends OpenType"),
                    generic("typeArgumentList", "Sequential", "? extends OpenType"),
                    generic("typeArgumentWithVariances", "Map", "? extends TypeParameter, ? extends " + PAIR),
                    generic("typeArgumentWithVarianceList", "Sequential", "? extends " + PAIR)),
            CLASS, List.of(direct("declaration", "ClassDeclaration")),
            INTERFACE, List.of(direct("declaration", "InterfaceDeclaration")),
            VARIABLE, List.of(direct("declaration", "TypeParameter")));

    private final String recipes;
    private final List<String> rows = new ArrayList<>();
    private final Map<String, String> provenance = new TreeMap<>();

    private OpenNominalProduct(String recipes) { this.recipes = recipes; }
    String recipes() { return recipes; }

    static OpenNominalProduct emit(CheckedRuntimeAllocation allocation, Map<String, String> generated, Map<String, String> digests) {
        var graph = allocation.graph();
        var product = new OpenNominalProduct(OpenNominalRecipes.build(graph, digests));
        for (var name : FACES) {
            var model = declaration(graph, name);
            var binary = DECL + name;
            var path = PATH + name + ".java";
            allocation.claimContributionOwner(model, CheckedRuntimeAllocation.Writer.OPEN_NOMINAL, binary, path);
            var parents = model.getSatisfiedTypes().stream().map(type -> type.getDeclaration().getName()).toList();
            var parent = name.equals(CLASS) || name.equals(INTERFACE) ? COMMON : "OpenType";
            if (!parents.equals(List.of(parent))) throw new IllegalStateException("Unexpected open interface parent: " + model);
            var header = new StringBuilder("package ceylon.language.meta.declaration;\n")
                    .append("@org.eclipse.ceylon.compiler.java.metadata.Ceylon(major = 8)\n")
                    .append(CheckedEmissionRuntimeProduct.checkedTypeMetadata(model))
                    .append("public interface ").append(name).append(" extends ").append(parent).append(" {\n")
                    .append("    org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor $TypeDescriptor$ = ")
                    .append("org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor.klass(").append(name).append(".class);\n");
            product.row(graph.root(model), binary, "<type>", "L" + PATH + name + ";", digests);
            for (var formal : FORMALS.get(name)) {
                product.bind(graph, allocation, model, formal, digests);
                header.append("    ").append(method(formal));
            }
            generated.put(path, header.append("}\n").toString());
        }
        var typed = declaration(graph, "TypedDeclaration");
        var open = direct("openType", "OpenType");
        product.bind(graph, allocation, typed, open, digests);
        generated.compute(PATH + "TypedDeclaration.java", (path, source) ->
                source.substring(0, source.lastIndexOf('}')) + "    " + method(open) + "}\n");
        var openType = declaration(graph, "OpenType");
        for (var item : openType.getCaseTypes())
            product.rows.add("checked-case\t" + LANG + "OpenType.ceylon\t" + digests.get(LANG + "OpenType.ceylon")
                    + "\t\t" + item.getDeclaration().getQualifiedNameString() + "\t\t\t");
        var alias = declaration(graph, "OpenTypeArgument");
        var expanded = alias.getType().resolveAliases();
        if (!expanded.isTuple() || expanded.getTypeArgumentList().size() != 3
                || expanded.getTypeArgumentList().get(1).getDeclaration() != openType
                || expanded.getTypeArgumentList().getLast().getTypeArgumentList().get(1).getDeclaration() != declaration(graph, "Variance"))
            throw new IllegalStateException("Unexpected checked OpenTypeArgument tuple");
        product.row(graph.root(alias), DECL + COMMON, "OpenTypeArgument", "Lceylon/language/Sequence;", digests);
        generated.compute("ceylon/language/Array.java", (path, source) -> replace(source,
                "if (element.equals(org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel.TD_ClosedTypeArgument))",
                """
                if (element.equals(ceylon.language.meta.declaration.OpenType.$TypeDescriptor$))
                                return ceylon.language.meta.declaration.OpenType.class;
                            if (element.equals(org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel.TD_OpenTypeArgument))
                                return Tuple.class;
                            if (element.equals(org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel.TD_ClosedTypeArgument))"""));
        product.recipes.lines().skip(1).map(line -> line.split("\t", -1)).filter(fields -> fields[0].equals("type"))
                .forEach(fields -> product.provenance.put(fields[3], fields[4]));
        return product;
    }

    private static TypeDeclaration declaration(CheckedDeclarationGraph graph, String name) {
        var unit = graph.unit(LANG + name + ".ceylon").unit().compilationUnit().getUnit();
        return (TypeDeclaration) unit.getPackage().getDirectMember(name, null, false);
    }

    private static String method(Member formal) {
        return formal.java() + " " + SourceLibrarySymbols.getter(formal.name()) + "();\n";
    }

    private void bind(CheckedDeclarationGraph graph, CheckedRuntimeAllocation allocation, TypeDeclaration owner,
            Member member, Map<String, String> digests) {
        var formal = (TypedDeclaration) owner.getDirectMember(member.name(), null, false);
        if (formal == null || !formal.isShared() || !formal.isFormal())
            throw new IllegalStateException("Missing checked open formal " + owner + "." + member.name());
        var site = graph.sites(formal).stream().filter(CheckedDeclarationGraph.Site::executable).findFirst().orElseThrow();
        var binary = DECL + owner.getName();
        var method = SourceLibrarySymbols.getter(member.name());
        allocation.contribution(site.syntax(), new Slot(binary, method, "()" + member.descriptor()), "open-nominal-formal");
        row(site, binary, method, "()" + member.descriptor(), digests);
    }

    private void row(CheckedDeclarationGraph.Site site, String binary, String member, String descriptor, Map<String, String> digests) {
        var source = LANG + site.declaration().getUnit().getFilename();
        provenance.put(source, digests.get(source));
        rows.add(String.join("\t", "checked", source, digests.get(source), Integer.toString(site.syntax().getToken().getLine()),
                site.declaration().getQualifiedNameString(), binary, member, descriptor));
    }

    void stage(Path sources, List<Path> inputs, Map<String, byte[]> raw, Map<String, String> recorded) throws IOException {
        recorded.putAll(provenance);
        for (var entry : new TreeMap<>(NATIVE_PINS).entrySet()) {
            var original = raw.get(entry.getKey());
            if (original == null || !NativeNumbers.digest(original).equals(entry.getValue()))
                throw new IOException("Open native source fingerprint mismatch: " + entry.getKey());
            var source = new String(original, StandardCharsets.UTF_8);
            var mode = "original whole owner";
            if (entry.getKey().endsWith("OpenClassOrInterfaceTypeImpl.java")) {
                source = replace(source, "(ClassOrInterfaceDeclarationImpl) Metamodel.getOrCreateMetamodel(decl)",
                        "Metamodel.getOrCreateClassOrInterface(decl)");
                source = replace(source, "    protected void init() {",
                        "    protected void init() {\n        Metamodel.checkOpenInitialization(producedType);");
                mode = "registered scope check and existing common declaration cache";
            }
            if (entry.getKey().endsWith("OpenTypeVariableImpl.java")) {
                source = replace(source, "if(container instanceof org.eclipse.ceylon.model.typechecker.model.TypeDeclaration){",
                        "if(container instanceof org.eclipse.ceylon.model.typechecker.model.TypeDeclaration){\n"
                                + "            Metamodel.checkTypeParameter(wrapped);");
                source = replace(source, "Metamodel.getOrCreateMetamodel((org.eclipse.ceylon.model.typechecker.model.TypeDeclaration) container)",
                        "Metamodel.getOrCreateClassOrInterface((org.eclipse.ceylon.model.typechecker.model.TypeDeclaration) container)");
                var start = source.indexOf("            // try to find it in the method");
                var end = source.indexOf("        }else", start);
                if (start < 0 || end < 0) throw new IllegalStateException("Missing pinned open function branch");
                source = source.substring(0, start) + "            throw Metamodel.newModelError(\"Function-owned open parameters are outside the registered scope\");\n"
                        + source.substring(end);
                mode = "registered parameter identity, declaration cache and explicit function-container refusal";
            }
            // Rewrite only the two adapted projections. The other files retain the verified raw bytes.
            var path = sources.resolve(entry.getKey().substring("language/runtime/".length()));
            Files.createDirectories(path.getParent());
            inputs.add(Files.write(path, mode.startsWith("original") ? original : source.getBytes(StandardCharsets.UTF_8),
                    java.nio.file.StandardOpenOption.CREATE_NEW));
            recorded.put(entry.getKey(), entry.getValue());
            rows.add(String.join("\t", "native", entry.getKey(), entry.getValue(), "",
                    path.getFileName().toString(), path.getFileName().toString().replace(".java", ""), "", mode));
        }
    }

    void record(Path classes) throws IOException {
        Files.writeString(classes.resolve(OpenNominalRecipes.PATH), recipes, StandardCharsets.UTF_8);
        for (var face : FACES) {
            var path = PATH + face + ".class";
            var model = ClassFile.of().parse(classes.resolve(path));
            for (var member : FORMALS.get(face))
                if (model.methods().stream().noneMatch(method -> method.methodName().equalsString(SourceLibrarySymbols.getter(member.name()))
                        && method.methodType().equalsString("()" + member.descriptor())))
                    throw new IOException("Missing checked open ABI " + face + "." + member.name());
            output(classes, path);
        }
        for (var source : new java.util.TreeSet<>(NATIVE_PINS.keySet()))
            output(classes, source.substring("language/runtime/".length()).replace(".java", ".class"));
        output(classes, PATH + "TypedDeclaration.class");
        verifyNative(classes);
        Files.writeString(classes.resolve(RECORD), "kind\tsource\tsha256\tline\tdeclaration\towner\tmember\tdescriptor\n"
                + String.join("\n", rows) + "\n", StandardCharsets.UTF_8);
    }

    private void verifyNative(Path classes) throws IOException {
        var common = NATIVE_BINARY + "OpenClassOrInterfaceTypeImpl";
        requireCall(classes, common, "init", "()V", Opcode.INVOKEVIRTUAL, MODEL_BINARY + "Type", "substitute",
                "(L" + MODEL_BINARY + "Type;)L" + MODEL_BINARY + "Type;");
        requireCall(classes, common, "init", "()V", Opcode.INVOKESTATIC, "org/eclipse/ceylon/compiler/java/Util", "sequentialWrapper",
                "(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;[Ljava/lang/Object;)Lceylon/language/Sequential;");
        requireCall(classes, NATIVE_BINARY + "OpenTypeVariableImpl", "init", "()V", Opcode.INVOKESTATIC,
                META_BINARY, "checkTypeParameter", "(L" + MODEL_BINARY + "TypeParameter;)V");
        requireCall(classes, NATIVE_BINARY + "ClassOrInterfaceDeclarationImpl", "getOpenType", "()L" + PATH + "OpenType;",
                Opcode.INVOKESTATIC, META_BINARY, "getMetamodel", "(L" + MODEL_BINARY + "Type;)L" + PATH + "OpenType;");
        for (var bridge : List.of(CLASS, INTERFACE)) {
            var owner = ClassFile.of().parse(classes.resolve(NATIVE_BINARY + bridge + "Impl.class"));
            if (owner.methods().stream().noneMatch(method -> method.methodName().equalsString("getDeclaration")
                    && method.methodType().equalsString("()L" + PATH + "ClassOrInterfaceDeclaration;")
                    && method.flags().has(java.lang.reflect.AccessFlag.BRIDGE)))
                throw new IOException("Missing open declaration bridge: " + bridge);
        }
        for (var name : List.of("getTypeArgumentList", "getTypeArgumentWithVarianceList")) {
            var descriptor = "(L" + PATH + COMMON + ";)Lceylon/language/Sequential;";
            requireCall(classes, common, name, "()Lceylon/language/Sequential;",
                    Opcode.INVOKESTATIC, META_BINARY, name, descriptor);
            rows.add(String.join("\t", "native-span", METAMODEL, TypeMetamodelProduct.METAMODEL_SHA,
                    name.equals("getTypeArgumentList") ? "1988-1993" : "2002-2007", name, META_BINARY, name, descriptor));
        }
    }

    private static void requireCall(Path classes, String owner, String name, String descriptor,
            Opcode opcode, String target, String member, String signature) throws IOException {
        var type = ClassFile.of().parse(classes.resolve(owner + ".class"));
        boolean found = type.methods().stream().filter(method -> method.methodName().equalsString(name)
                && method.methodType().equalsString(descriptor)).flatMap(method -> method.code().stream())
                .flatMap(java.lang.classfile.CodeModel::elementStream).filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).anyMatch(call -> call.opcode() == opcode && call.owner().asInternalName().equals(target)
                        && call.name().equalsString(member) && call.type().equalsString(signature));
        if (!found) throw new IOException("Missing original open dispatch " + owner + "." + name + " -> " + target + "." + member);
    }

    private void output(Path classes, String path) throws IOException {
        rows.add("class\t\t" + NativeNumbers.digest(Files.readAllBytes(classes.resolve(path))) + "\t\t\t" + path + "\t\t");
    }

    static String metamodel(String base, ClassTree owner, CompilationUnitTree unit, SourcePositions positions, List<String> lines) {
        var source = replace(base, "import java.util.Map;", """
                import java.util.Map;
                import ceylon.language.meta.declaration.OpenClassOrInterfaceType;
                import ceylon.language.meta.declaration.OpenType;
                import ceylon.language.meta.declaration.NestableDeclaration;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.OpenTypeVariableImpl;""");
        source = replace(source, "        if (model instanceof org.eclipse.ceylon.model.typechecker.model.Interface face)",
                "        if (RegisteredLanguageModel.isOpenDeclarationOnly(model)) return RegisteredLanguageModel.openDeclaration(model);\n"
                        + "        if (model instanceof org.eclipse.ceylon.model.typechecker.model.Interface face)");
        var omitted = "                } else if (val instanceof ceylon.language.meta.declaration.OpenTypeVariable)";
        var start = span(lines, 1583, 1618).indexOf(omitted);
        var original = span(lines, 1583, 1618);
        var end = original.indexOf("                } else {", start);
        var kept = original.substring(0, start) + original.substring(end);
        source = replace(source, kept.replace("!declaration.getTypeParameterDeclarations().getEmpty()", "declaration.getTypeParameterDeclarations().getSize() != 0")
                .replace("Util.assertExists(", "java.util.Objects.requireNonNull("),
                original.replace("!declaration.getTypeParameterDeclarations().getEmpty()", "declaration.getTypeParameterDeclarations().getSize() != 0")
                        .replace("Util.assertExists(", "java.util.Objects.requireNonNull("));
        var dispatch = span(lines, 581, 595);
        var initial = dispatch.indexOf("        if(declaration instanceof org.eclipse.ceylon.model.typechecker.model.Constructor)");
        var next = dispatch.indexOf("        if(declaration instanceof org.eclipse.ceylon.model.typechecker.model.Interface)");
        if (initial < 0 || next < 0) throw new IllegalStateException("Missing pinned open nominal dispatch");
        dispatch = (dispatch.substring(0, initial) + dispatch.substring(next))
                .replace("        TypeDeclaration declaration", "        RegisteredLanguageModel.checkOpenType(pt, false);\n        TypeDeclaration declaration");
        var methods = """
                    public static final TypeDescriptor TD_OpenTypeArgumentElement = TypeDescriptor.tupleUnion(
                            OpenType.$TypeDescriptor$, ceylon.language.meta.declaration.Variance.$TypeDescriptor$);
                    public static final TypeDescriptor TD_OpenTypeArgument = fixedTypeArgument(
                            OpenType.$TypeDescriptor$, ceylon.language.meta.declaration.Variance.$TypeDescriptor$);

                    public static void checkOpenInitialization(Type type) {
                        RegisteredLanguageModel.checkOpenType(type, true);
                    }

                """ + dispatch + """
                        throw newModelError("Declaration type not supported yet: " + declaration);
                    }

                """ + DeclarationContainersProduct.select(owner, unit, positions, lines, "toTypeString",
                        List.of("ceylon.language.meta.declaration.NestableDeclaration",
                                "ceylon.language.Map<? extends ceylon.language.meta.declaration.TypeParameter, ? extends ceylon.language.Sequence<? extends Object>>"), 1558, 1577)
                        .replace("instanceof Package", "instanceof ceylon.language.meta.declaration.Package")
                        .replace("((Package)", "((ceylon.language.meta.declaration.Package)")
                + DeclarationContainersProduct.select(owner, unit, positions, lines, "getTypeArgumentList",
                        List.of("OpenClassOrInterfaceType"), 1988, 1993)
                + DeclarationContainersProduct.select(owner, unit, positions, lines, "getTypeArgumentWithVarianceList",
                        List.of("OpenClassOrInterfaceType"), 2002, 2007);
        return source.substring(0, source.lastIndexOf('}')) + methods + "}\n";
    }

    static byte[] graph(byte[] base) {
        var source = new String(base, StandardCharsets.UTF_8);
        source = replace(source, "Map<Interface, InterfaceDeclarationImpl> interfaceWrappers) implements",
                "Map<Interface, InterfaceDeclarationImpl> interfaceWrappers, OpenNominalGraph open) implements");
        source = replace(source, "graph = new Graph(Collections.unmodifiableMap(owners)",
                "        var open = OpenNominalGraph.install(initializers, paths.get(\"open-hierarchy\"), RegisteredLanguageModel::unit);\n"
                        + "graph = new Graph(Collections.unmodifiableMap(owners)");
        source = replace(source, "Collections.unmodifiableMap(additionalMembers),\n                new IdentityHashMap<>());",
                "Collections.unmodifiableMap(additionalMembers),\n                new IdentityHashMap<>(), open);");
        var start = source.indexOf("public static void checkTypeParameter(TypeParameter parameter) {");
        var end = source.indexOf("\n}", start);
        if (start < 0 || end < 0) throw new IllegalStateException("Missing registered parameter path");
        source = source.substring(0, start) + """
                    public static void checkTypeParameter(TypeParameter parameter) {
                        requiredGraph().open().verifyParameter(parameter);
                    }

                    public static boolean isOpenDeclarationOnly(Declaration model) {
                        return requiredGraph().open().declarationOnly(model);
                    }

                    public static ClassOrInterfaceDeclarationImpl openDeclaration(Declaration model) {
                        return requiredGraph().open().declaration(model);
                    }

                    public static void checkOpenType(Type type, boolean initialize) {
                        requiredGraph().open().check(type, initialize);
                    }
                """ + source.substring(end + "\n}".length());
        source = replace(source, "import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.InterfaceDeclarationImpl;", """
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.InterfaceDeclarationImpl;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ClassOrInterfaceDeclarationImpl;""");
        return source.getBytes(StandardCharsets.UTF_8);
    }

    private static String span(List<String> lines, int start, int end) {
        return String.join("\n", lines.subList(start - 1, end)) + "\n";
    }
}
