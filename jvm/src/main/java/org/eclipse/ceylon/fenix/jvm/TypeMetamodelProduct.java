package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.IfTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.SourcePositions;
import com.sun.source.tree.CompilationUnitTree;
import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

/** The source-backed descriptor runtime's checked protocols and original native Nothing conversion. */
final class TypeMetamodelProduct {
    static final String RECORD = "META-INF/ceylon-fenix/" + CheckedEmissionRuntimeProduct.TYPE_BINDINGS;
    static final String HEADER = "language/src/ceylon/language/meta/typeLiteral.ceylon";
    static final String NATIVE = "language/runtime/ceylon/language/meta/typeLiteral_.java";
    static final String NATIVE_SHA = "9b3dec65a08cee6766ddb8bd62367e65faf84e4b004ce7b3d4b33a880032c81b";
    static final String METAMODEL = "language/runtime/org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel.java";
    static final String METAMODEL_SHA = "6cb9cc5352253c148bec9d68cb9d6c8fc3c8708602f5cedb7142dc55c939a432";
    private static final String OWNER = "org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel";
    private static final String DESCRIPTOR = "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor";
    private static final String NATIVE_OWNER = "ceylon/language/meta/typeLiteral_";
    private static final String TYPES = "ceylon/language/meta/model/";
    private static final String NOTHING = TYPES + "nothingType_";
    private static final String BRIDGE = "org/eclipse/ceylon/fenix/runtime/model/RegisteredLanguageModel";

    private record Span(int first, int last, String digest) {
        String range() { return first + "–" + last; }
        String read(List<String> lines) {
            var text = String.join("\n", lines.subList(first - 1, last)) + "\n";
            if (!NativeNumbers.digest(text.getBytes(StandardCharsets.UTF_8)).equals(digest))
                throw new IllegalStateException("Unexpected pinned source span " + range());
            return text;
        }
    }
    private static final Span DESCRIPTOR_OVERLOAD = new Span(377, 382, "7275c72f6b813183608a8c0fb816f3d59f1c6a987a5b91814af32de34cac12dc");
    private static final Span DISPATCH = new Span(641, 642, "7e71f343ed1d1785d5cb3614d9b635b877f0813f70178d3569c1f54e18ae9fcf");
    private static final Span NOTHING_BRANCH = new Span(708, 710, "e37bb7d661246624f11691e88a20843f7451a87ea617e02158edced3a22f5338");
    private static final Span UNSUPPORTED = new Span(714, 714, "3c78a40e6dce31e5524423291dbea691b831267a248f5974c3b01258223c4c47");
    private static final Span NOTHING_FIELD = new Span(65, 65, "5d7845b91ef73deff673b67cc52735dc45791c914381dffb3e6def5945c78023");
    private static final Span NOTHING_EQUALS_HASH = new Span(835, 845, "5e478c2fd2111e5c2617f4a16875ea947d0204c45aff9e3894c6038756615842");
    private static final Span NOTHING_NULL = new Span(863, 865, "4c5ac9ac04577e02647c4a9fc8b4aef33ad59528665d33933e3f643b844317f1");
    private static final Span NOTHING_TO_TYPE = new Span(848, 850, "31191b14f7e9a5fa86c612ee90a86d0b4ce5edb35e41610ca1e771cf4be54f75");

    private final CheckedEmissionRuntimeProduct.TypeEmission checked;
    private final VerifiedLanguageSourceSet.Result selection;
    private final Map<String, String> sources;

    private TypeMetamodelProduct(CheckedEmissionRuntimeProduct.TypeEmission checked,
            VerifiedLanguageSourceSet.Result selection, Map<String, String> sources) {
        this.checked = checked;
        this.selection = selection;
        this.sources = sources;
    }

    static TypeMetamodelProduct stage(Path stage, Path sources, Collection<Path> javaFiles,
            VerifiedLanguageSourceSet.Result selection, byte[] nativeSource,
            Function<String, InputStream> resources, Map<String, String> provenance, boolean mixed) throws IOException {
        var unit = SelectedArrayRuntimeProduct.unit(selection, HEADER);
        if (!unit.javaCounterparts().equals(List.of(NATIVE)) || unit.selectedDeclarations().size() != 1
                || !(unit.selectedDeclarations().getFirst().declaration() instanceof Tree.MethodDeclaration method)
                || !method.getDeclarationModel().isNativeHeader()
                || !method.getDeclarationModel().getQualifiedNameString().equals("ceylon.language.meta::typeLiteral"))
            throw new IOException("Invalid checked Java counterpart for " + HEADER);
        var checked = CheckedEmissionRuntimeProduct.emitTypeMetamodel(selection, javaFiles);
        var all = new TreeMap<>(checked.sources());
        all.put(NATIVE_OWNER + ".java", new String(nativeSource, StandardCharsets.UTF_8));
        all.put(OWNER + ".java", metamodelSource(stage, resources, mixed));
        for (var entry : EntryTupleMetamodelProduct.checked(selection, javaFiles, provenance, mixed).entrySet())
            if (all.putIfAbsent(entry.getKey(), entry.getValue()) != null)
                throw new IOException("Duplicate checked metamodel source " + entry.getKey());
        for (var metadata : Map.of(
                "Sequenced", "1ced03e7552f3bc765269ed08e41b261f0ec35761948e45d661b6f0304bcc5e7",
                "NamedArgument", "cd2de60ef2275ff9c59eb10bc78acd9c1f9b4162ed3d725592050b49ee0e58f6",
                "Annotations", "858b8a280fc2f967790fe2eaaaef9ae7ace969aa25ce7d8e41b6ed7ce353b780",
                "Annotation", "30229cc78011f668df52d55f6de334d8f5261bf77fc45aa0eb374540e58354ba").entrySet()) {
            var path = "org/eclipse/ceylon/compiler/java/metadata/" + metadata.getKey() + ".java";
            if (mixed) {
                if (!metadata.getValue().equals(provenance.get("model/src/" + path)))
                    throw new IOException("Missing pinned catalog metadata " + path);
            } else {
                all.put(path, metadataSource(resources, path, metadata.getValue()));
                provenance.put("model/src/" + path, metadata.getValue());
            }
        }
        for (var entry : all.entrySet()) {
            var path = sources.resolve(entry.getKey());
            Files.createDirectories(path.getParent());
            javaFiles.add(Files.writeString(path, entry.getValue(), java.nio.file.StandardOpenOption.CREATE_NEW));
        }
        // Parse the combined compilation input and reject incidental secondary or member owners too.
        CheckedEmissionRuntimeProduct.stagedOwners(javaFiles);
        for (var input : CheckedEmissionRuntimeProduct.TYPE_SOURCES) provenance.put(input, selection.sourceDigests().get(input));
        provenance.put(HEADER, selection.sourceDigests().get(HEADER));
        provenance.put(NATIVE, NATIVE_SHA);
        provenance.put(METAMODEL, METAMODEL_SHA);
        provenance.put(NominalDescriptorProduct.SOURCE, NominalDescriptorProduct.DIGEST);
        return new TypeMetamodelProduct(checked, selection, all);
    }

    private static String metadataSource(Function<String, InputStream> resources, String path, String expected) throws IOException {
        try (var input = resources.apply(path)) {
            if (input == null) throw new IOException("Missing pinned metadata " + path);
            var bytes = input.readAllBytes();
            if (!NativeNumbers.digest(bytes).equals(expected))
                throw new IOException("Unexpected pinned metadata " + path);
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }

    private static String metamodelSource(Path stage, Function<String, InputStream> resources, boolean mixed) throws IOException {
        byte[] raw;
        try (var stream = resources.apply("model-support/upstream/Metamodel.java")) {
            if (stream == null) throw new IOException("Missing pinned Metamodel source");
            raw = stream.readAllBytes();
        }
        if (!NativeNumbers.digest(raw).equals(METAMODEL_SHA)) throw new IOException("Pinned Metamodel source mismatch");
        if (mixed) MapItemsSources.verifyNativeSpans(raw);
        var source = Files.write(stage.resolve("Metamodel.java"), raw);
        var full = new String(raw, StandardCharsets.UTF_8);
        var lines = full.lines().toList();
        return IsolatedJavac.parse(List.of(source), (unit, positions) -> {
            var owner = nested(unit.getTypeDecls(), "Metamodel");
            var descriptor = method(owner, "getAppliedMetamodel", "TypeDescriptor");
            requirePosition(unit, positions, descriptor, DESCRIPTOR_OVERLOAD, 1);
            var applied = method(owner, "getAppliedMetamodel", "Type");
            if (line(unit, positions, applied, 2) != DISPATCH.first()
                    || !(applied.getBody().getStatements().getFirst() instanceof VariableTree declaration)
                    || !declaration.getName().contentEquals("declaration")
                    || applied.getBody().getStatements().stream().filter(IfTree.class::isInstance)
                            .noneMatch(statement -> line(unit, positions, statement, 0) == NOTHING_BRANCH.first()
                                    && statement.toString().contains("model.NothingType"))
                    || line(unit, positions, applied.getBody().getStatements().getLast(), 0) != UNSUPPORTED.first())
                throw new IllegalStateException("Unexpected pinned semantic Metamodel dispatch");
            var projected = full.substring(0, full.indexOf("package ")) + """
                    package org.eclipse.ceylon.compiler.java.runtime.metamodel;

                    import org.eclipse.ceylon.common.NonNull;
                    import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
                    import org.eclipse.ceylon.fenix.runtime.model.RegisteredLanguageModel;
                    import org.eclipse.ceylon.model.typechecker.model.Type;
                    import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
                    import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
                    import org.eclipse.ceylon.model.typechecker.model.SiteVariance;
                    import ceylon.language.finished_;
                    import java.util.Map;

                    public final class Metamodel {
                        private Metamodel() {}

                        @NonNull
                    """ + DESCRIPTOR_OVERLOAD.read(lines) + """
                        @SuppressWarnings("unchecked")
                    """ + DISPATCH.read(lines).replace("public static", "private static")
                            + NOTHING_BRANCH.read(lines) + UNSUPPORTED.read(lines) + """
                        }

                    """ + EntryTupleMetamodelProduct.metamodel(unit, positions, owner, lines) + """
                        private static Type getProducedType(TypeDescriptor descriptor) {
                            return RegisteredLanguageModel.resolveAppliedType(descriptor);
                        }

                        private static IllegalArgumentException newModelError(String message) {
                            return new IllegalArgumentException(message);
                        }
                    }
                    """;
            if (!mixed) return projected;
            projected = DeclarationContainersProduct.extendMetamodel(projected, owner, unit, positions, lines);
            projected = TypeParameterMapsProduct.extendMetamodel(projected, owner, unit, positions, lines);
            projected = AppliedClassSources.metamodel(AppliedInterfaceSources.metamodel(projected, owner, unit, positions, lines), lines);
            return OpenNominalProduct.metamodel(projected, owner, unit, positions, lines);
        }).getFirst();
    }

    static String extendDescriptor(String base, Path source, List<String> lines) throws IOException {
        return IsolatedJavac.parse(List.of(source), (unit, positions) -> {
            var owner = nested(unit.getTypeDecls(), "TypeDescriptor");
            var nothing = nested(owner.getMembers(), "Nothing");
            requirePosition(unit, positions, method(nothing, "toType", "RuntimeModuleManager"), NOTHING_TO_TYPE, 1);
            var field = owner.getMembers().stream().filter(VariableTree.class::isInstance).map(VariableTree.class::cast)
                    .filter(value -> value.getName().contentEquals("NothingType")).findFirst().orElseThrow();
            requirePosition(unit, positions, field, NOTHING_FIELD, 0);
            requirePosition(unit, positions, method(nothing, "containsNull"), NOTHING_NULL, 1);
            var equality = method(nothing, "equals", "Object");
            var hash = method(nothing, "hashCode");
            var from = line(unit, positions, equality, 0);
            var to = (int) unit.getLineMap().getLineNumber(positions.getEndPosition(unit, hash) - 1);
            var span = new Span(from, to, NOTHING_EQUALS_HASH.digest());
            if (from != NOTHING_EQUALS_HASH.first() || to != NOTHING_EQUALS_HASH.last())
                throw new IllegalStateException("Unexpected pinned Nothing equality/hash desugaring");
            return replace(base, "permits TypeDescriptor.Generic", "permits TypeDescriptor.Generic, TypeDescriptor.Nothing")
                    .replace("    private final java.lang.Class<?> owner;", NOTHING_FIELD.read(lines) + "    private final java.lang.Class<?> owner;")
                    .replace("other instanceof TypeDescriptor type && owner == type.owner",
                            "other instanceof TypeDescriptor type && !(type instanceof Nothing) && owner == type.owner")
                    .replace("if (owner == null) throw", "if (this instanceof Nothing) throw new IllegalStateException(\"Nothing has no nominal owner or arguments\");\n        if (owner == null) throw")
                    .replace("if (owner != null) throw", "if (this instanceof Nothing) throw new IllegalStateException(\"Nothing has no alternatives\");\n        if (owner != null) throw")
                    .replace("    public TypeDescriptor[] getMembers() {", """
                                public boolean containsNull() {
                                    return owner == Null.class || owner == null && components.stream().anyMatch(TypeDescriptor::containsNull);
                                }

                                public TypeDescriptor[] getMembers() {""")
                    .stripTrailing().replaceFirst("}\\z", java.util.regex.Matcher.quoteReplacement("""
                        public static final class Nothing extends TypeDescriptor {
                            private Nothing() { super(null, List.of()); }

                    """ + span.read(lines) + NOTHING_TO_TYPE.read(lines)
                            .replace("RuntimeModuleManager", "Resolver")
                            .replace("new NothingType(moduleManager.getModelLoader().getUnit())",
                                    "new org.eclipse.ceylon.model.typechecker.model.NothingType(moduleManager.languageUnit())")
                    + "        @Override\n" + NOTHING_NULL.read(lines) + "    }\n}\n"))
                    .replace("Type resolve(TypeDescriptor descriptor);",
                            "Type resolve(TypeDescriptor descriptor);\n        org.eclipse.ceylon.model.typechecker.model.Unit languageUnit();");
        }).getFirst();
    }

    static byte[] extendGraph(byte[] original) {
        var source = new String(original, StandardCharsets.UTF_8).replace("\r\n", "\n");
        source = replace(source, "final class RegisteredLanguageModel {", "public final class RegisteredLanguageModel {");
        source = replace(source, "        @Override public synchronized Type resolve(TypeDescriptor descriptor) {", """
                        @Override public Unit languageUnit() { return module.getUnit(); }

                        @Override public synchronized Type resolve(TypeDescriptor descriptor) {
                            if (descriptor == TypeDescriptor.NothingType)
                                return converted.computeIfAbsent(descriptor, key -> ((TypeDescriptor.Nothing) key).toType(this));""");
        source = replace(source, "    private static Type resolveType(TypeDescriptor descriptor) {", """
                    public static Type resolveAppliedType(TypeDescriptor descriptor) {
                        var installed = graph;
                        if (installed == null) throw new IllegalStateException("Language model is not registered");
                        if (!(descriptor == TypeDescriptor.NothingType || descriptor instanceof TypeDescriptor.Class))
                            throw new IllegalArgumentException("Composite applied metamodel conversion is not supported");
                        return installed.resolve(descriptor);
                    }

                    private static Type resolveType(TypeDescriptor descriptor) {""");
        return source.getBytes(StandardCharsets.UTF_8);
    }

    private static String replace(String source, String from, String to) {
        if (source.indexOf(from) < 0 || source.indexOf(from) != source.lastIndexOf(from))
            throw new IllegalStateException("Unexpected projection source near " + from.strip());
        return source.replace(from, to);
    }

    private static ClassTree nested(List<? extends com.sun.source.tree.Tree> trees, String name) {
        var found = trees.stream().filter(ClassTree.class::isInstance).map(ClassTree.class::cast)
                .filter(type -> type.getSimpleName().contentEquals(name)).toList();
        if (found.size() != 1) throw new IllegalStateException("Expected single source owner: " + name);
        return found.getFirst();
    }

    private static MethodTree method(ClassTree owner, String name, String... parameters) {
        var found = owner.getMembers().stream().filter(MethodTree.class::isInstance).map(MethodTree.class::cast)
                .filter(method -> method.getName().contentEquals(name)
                        && method.getParameters().stream().map(parameter -> parameter.getType().toString()).toList().equals(List.of(parameters))).toList();
        if (found.size() != 1) throw new IllegalStateException("Expected single source method: " + name);
        return found.getFirst();
    }

    private static int line(CompilationUnitTree unit, SourcePositions positions, com.sun.source.tree.Tree tree, int offset) {
        return (int) unit.getLineMap().getLineNumber(positions.getStartPosition(unit, tree)) + offset;
    }

    private static void requirePosition(CompilationUnitTree unit, SourcePositions positions, com.sun.source.tree.Tree tree,
            Span span, int annotations) {
        if (line(unit, positions, tree, annotations) != span.first()
                || unit.getLineMap().getLineNumber(positions.getEndPosition(unit, tree) - 1) != span.last())
            throw new IllegalStateException("Unexpected pinned declaration at " + span.range());
    }

    void record(Path classes, byte[] rawTuple) throws IOException {
        requireCall(classes, NATIVE_OWNER, "typeLiteral", OWNER, "getAppliedMetamodel");
        requireCall(classes, OWNER, "getAppliedMetamodel", NOTHING, "get_");
        requireCall(classes, OWNER, "getProducedType", BRIDGE, "resolveAppliedType");
        requireCall(classes, DESCRIPTOR + "$Nothing", "toType", "org/eclipse/ceylon/model/typechecker/model/NothingType", "<init>");
        requireCall(classes, TYPES + "Type", "subtypeOf", TYPES + "Type", "supertypeOf");

        var ledger = new StringBuilder(checked.bindings());
        for (var source : CheckedEmissionRuntimeProduct.TYPE_SOURCES) {
            var unit = SelectedArrayRuntimeProduct.unit(selection, source);
            if (unit.declarations().stream().anyMatch(branch -> !checked.branches().containsKey(branch)))
                throw new IOException("Unreconciled checked metamodel declaration in " + source);
        }
        var headerUnit = SelectedArrayRuntimeProduct.unit(selection, HEADER);
        var header = headerUnit.selectedDeclarations().getFirst().branch();
        ledger.append("native-contract\t").append(HEADER).append('\t').append(header.line())
                .append("\t1\tceylon.language.meta::typeLiteral\tceylon.language.meta::typeLiteral\t")
                .append("leading TypeDescriptor\tceylon.language.meta.typeLiteral_\ttypeLiteral\t(L").append(DESCRIPTOR)
                .append(";)L").append(TYPES).append("Type;\n");
        Files.writeString(classes.resolve(RECORD), ledger);
        var rows = new StringBuilder("source\tsource_sha256\tgenerated_java_sha256\tentry\tclass_sha256\tattribution\n");
        var owners = new TreeMap<String, String>();
        for (String input : CheckedEmissionRuntimeProduct.TYPE_SOURCES) {
            var name = input.substring(input.lastIndexOf('/') + 1, input.length() - 7);
            owners.put(TYPES + (name.equals("nothingType") ? name + "_" : name), input);
        }
        owners.put(NOTHING + "$$holder", CheckedEmissionRuntimeProduct.NOTHING_SOURCE);
        owners.put(NATIVE_OWNER, NATIVE);
        owners.put(OWNER, METAMODEL);
        owners.put(DESCRIPTOR, NominalDescriptorProduct.SOURCE);
        owners.put(DESCRIPTOR + "$Nothing", NominalDescriptorProduct.SOURCE);
        for (var owner : owners.entrySet()) {
            var source = owner.getValue();
            var entry = owner.getKey() + ".class";
            var bytes = Files.readAllBytes(classes.resolve(entry));
            if (!ClassFile.of().parse(bytes).thisClass().asInternalName().equals(owner.getKey()))
                throw new IOException("Wrong metamodel class owner: " + entry);
            var digest = switch (source) {
                case NATIVE -> NATIVE_SHA;
                case METAMODEL -> METAMODEL_SHA;
                case NominalDescriptorProduct.SOURCE -> NominalDescriptorProduct.DIGEST;
                default -> selection.sourceDigests().get(source);
            };
            var detail = switch (source) {
                case NATIVE -> "whole native counterpart";
                case METAMODEL -> "descriptor overload " + DESCRIPTOR_OVERLOAD.range() + "; applied dispatch "
                        + DISPATCH.range() + ", " + NOTHING_BRANCH.range() + ", " + UNSUPPORTED.range()
                        + "; installed graph lookup and standard argument diagnostic";
                case NominalDescriptorProduct.SOURCE -> "bottom singleton, original identity/hash and toType "
                        + NOTHING_TO_TYPE.range() + "; graph Unit and distinct descriptor form";
                default -> "checked source emission";
            };
            var outer = owner.getKey().split("\\$", 2)[0];
            var generated = sources.get(outer + ".java");
            rows.append(String.join("\t", source, digest,
                    generated == null ? "" : NativeNumbers.digest(generated.getBytes(StandardCharsets.UTF_8)),
                    entry, NativeNumbers.digest(bytes), detail)).append('\n');
        }
        Files.writeString(classes.resolve("META-INF/ceylon-fenix/runtime-type-metamodel-sources.tsv"), rows);
        var spans = new StringBuilder("source\tmember\tlines\tspan_sha256\tentry\tadaptation\n");
        spanRow(spans, METAMODEL, "getAppliedMetamodel(TypeDescriptor)", DESCRIPTOR_OVERLOAD, OWNER,
                "original null guard and calls; local graph replaces the global produced-type lookup");
        spanRow(spans, METAMODEL, "getAppliedMetamodel(Type)", DISPATCH, OWNER,
                "original declaration read; private so the applied path requires registration");
        spanRow(spans, METAMODEL, "getAppliedMetamodel(Type) / NothingType branch", NOTHING_BRANCH, OWNER,
                "unchanged complete branch");
        spanRow(spans, METAMODEL, "getAppliedMetamodel(Type) / unsupported form", UNSUPPORTED, OWNER,
                "original diagnostic with the standard IllegalArgumentException carrier");
        spanRow(spans, NominalDescriptorProduct.SOURCE, "NothingType", NOTHING_FIELD, DESCRIPTOR,
                "original singleton field");
        spanRow(spans, NominalDescriptorProduct.SOURCE, "Nothing.equals / hashCode", NOTHING_EQUALS_HASH, DESCRIPTOR + "$Nothing",
                "original identity and hash; base union equality excludes bottom");
        spanRow(spans, NominalDescriptorProduct.SOURCE, "Nothing.toType", NOTHING_TO_TYPE, DESCRIPTOR + "$Nothing",
                "original semantic constructor; synchronized installed graph supplies the language Unit");
        spanRow(spans, NominalDescriptorProduct.SOURCE, "Nothing.containsNull", NOTHING_NULL, DESCRIPTOR + "$Nothing",
                "original body");
        Files.writeString(classes.resolve("META-INF/ceylon-fenix/runtime-type-metamodel-spans.tsv"), spans);
        EntryTupleMetamodelProduct.record(classes, selection, rawTuple);
    }

    private static void spanRow(StringBuilder rows, String source, String member, Span span, String owner, String adaptation) {
        rows.append(String.join("\t", source, member, span.range(), span.digest(), owner + ".class", adaptation)).append('\n');
    }

    private static void requireCall(Path classes, String source, String method, String owner, String name) throws IOException {
        var model = ClassFile.of().parse(classes.resolve(source + ".class"));
        if (model.methods().stream().filter(candidate -> candidate.methodName().equalsString(method)).flatMap(candidate -> candidate.code().stream())
                .flatMap(code -> code.elementStream()).filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                .noneMatch(call -> call.owner().asInternalName().equals(owner) && call.name().equalsString(name)))
            throw new IOException("Missing checked metamodel call: " + source + "." + method + " -> " + owner + "." + name);
    }
}
