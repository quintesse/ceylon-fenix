package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedDeclarationGraph;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Value;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** Checked faces and artifact facts for the single registered interface application. */
final class AppliedInterfaceProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-applied-interface.tsv";
    static final String SHAPES = "META-INF/ceylon-fenix/runtime-applied-interface-bindings.tsv";
    static final String MODEL = "ceylon.language.meta.model.";
    static final String DECLARATION = "ceylon.language.meta.declaration.";
    private static final String NATIVE = "org/eclipse/ceylon/compiler/java/runtime/metamodel/";
    private static final String ITERATOR = "language/src/ceylon/language/Iterator.ceylon";
    private static final String EMPTY = "language/src/ceylon/language/Empty.ceylon";
    private static final String ITERATOR_HASH = "205d8145f4f3cabb171c0a746fbd8555f2a12eb1ecbf5b36c300a9e098890422";
    private static final String EMPTY_HASH = "56e17c397e31331695cac8347a8b844ec56c5194699a1531ce27ea7e7ec420ff";
    private static final String INTERFACE_DECLARATION = NATIVE + "decl/InterfaceDeclarationImpl.java";
    private static final String MODEL_PARENT = NATIVE + "meta/ClassOrInterfaceImpl.java";
    static final String WHOLE_NATIVE = "language/runtime/" + NATIVE + "meta/InterfaceImpl.java";
    private static final String IMPLEMENTATION = NATIVE + "meta/InterfaceImpl.java";

    static final Map<String, String> NATIVE_PINS = Map.of(
            "language/runtime/" + INTERFACE_DECLARATION, "615e9f1cdfb843381d47b4efcd688b436fab3c8d4bc46e5dc6dfc72fceac03fd",
            "language/runtime/" + MODEL_PARENT, "69e872063d1b5d6eedb269784fe7911271dc1809c8ae0e7d22c47369527622e9",
            "language/runtime/" + IMPLEMENTATION, "72b1b60484cc1a7822ba3c34895e7378bb621fb1a26ab065ab80a01914950f2a");

    private record Face(String binary, List<String> parents, String javaParents, String declarationType, String containerType) {}
    private static final List<Face> FACES = List.of(
            new Face(MODEL + "Declared", List.of(), "", DECLARATION + "Declaration", "java.lang.Object"),
            new Face(MODEL + "Model", List.of("Declared"), " extends Declared", DECLARATION + "NestableDeclaration", "Type<?>"),
            new Face(MODEL + "ClassOrInterface", List.of("Model", "Generic", "Type"), " extends Model, Generic, Type<T>",
                    DECLARATION + "ClassOrInterfaceDeclaration", null),
            new Face(MODEL + "InterfaceModel", List.of("ClassOrInterface"), " extends ClassOrInterface<T>",
                    DECLARATION + "InterfaceDeclaration", null),
            new Face(MODEL + "Interface", List.of("InterfaceModel"), " extends InterfaceModel<T>", null, null),
            new Face(DECLARATION + "InterfaceDeclaration", List.of("ClassOrInterfaceDeclaration"), " extends ClassOrInterfaceDeclaration", null, null));

    private record ListOwner(String name, String sourceOwner, String binaryName, boolean alreadyAllocated) {
        String binary() { return "ceylon.language." + binaryName; }
        String source() { return "ceylon/language/" + sourceOwner + ".java"; }
    }
    private static final List<ListOwner> LIST_OWNERS = List.of(
            new ListOwner("Array", "Array", "Array", true),
            new ListOwner("ArraySequence", "ArraySequence", "ArraySequence", true),
            new ListOwner("Sublist", "List$impl", "List$impl$Sublist", false),
            new ListOwner("Reverse", "Sequence", "Sequence$Reverse", false),
            new ListOwner("Subsequence", "Sequence", "Sequence$Subsequence", false),
            new ListOwner("Singleton", "Singleton", "Singleton", false),
            new ListOwner("empty_", "empty_", "empty_", false));

    private final CheckedRuntimeAllocation allocation;
    private final CheckedDeclarationGraph graph;
    private final Map<String, String> digests;
    private final StringBuilder ledger = new StringBuilder("kind\tsource\tsha256\tline\tdeclaration\towner\tmember\tdescriptor\n");

    private AppliedInterfaceProduct(CheckedRuntimeAllocation allocation, Map<String, String> digests) {
        this.allocation = allocation;
        graph = allocation.graph();
        this.digests = digests;
    }

    static AppliedInterfaceProduct emit(CheckedRuntimeAllocation allocation, Map<String, String> generated,
            Map<String, String> digests) {
        var product = new AppliedInterfaceProduct(allocation, digests);
        product.verifyShapes();
        var sources = new TreeMap<String, String>();
        for (var face : FACES) sources.put(path(face.binary()), product.face(face));
        allocation.publish(CheckedRuntimeAllocation.Writer.APPLIED_INTERFACE, sources, generated);
        AppliedInterfaceSources.listMethods(generated);
        LIST_OWNERS.forEach(owner -> AppliedInterfaceSources.listOwner(generated, owner.source(), owner.name()));
        return product;
    }

    private void verifyShapes() {
        if (!ITERATOR_HASH.equals(digests.get(ITERATOR)) || !EMPTY_HASH.equals(digests.get(EMPTY)))
            throw new IllegalStateException("Unexpected checked Iterator or emptyIterator source fingerprint");
        var unit = graph.unit(ITERATOR).unit().compilationUnit().getUnit();
        var iterator = unit.getIteratorDeclaration();
        var element = iterator.getTypeParameters().getFirst();
        var singleton = unit.getLanguageModuleDeclaration("emptyIterator");
        var root = graph.root(singleton);
        var object = (Tree.ObjectDefinition) root.syntax();
        var anonymous = object.getAnonymousClass();
        var application = iterator.appliedType(null, List.of(unit.getNothingType()));
        if (!iterator.isToplevel() || !iterator.isShared() || iterator.getTypeParameters().size() != 1
                || !element.getName().equals("Element") || !element.isCovariant() || element.isDefaulted()
                || !element.getExtendedType().isAnything() || !element.getSatisfiedTypes().isEmpty()
                || element.getCaseTypes() != null && !element.getCaseTypes().isEmpty()
                || element.getDefaultTypeArgument() != null || !anonymous.isAnonymous()
                || graph.sites(anonymous).stream().noneMatch(site -> site == root)
                || iterator.getUnit().getPackage().getDirectMember("emptyIterator", null, false) != singleton
                || ((org.eclipse.ceylon.model.typechecker.model.TypedDeclaration) singleton).getType().getDeclaration() != anonymous
                || !root.unit().sourceName().equals(EMPTY)
                || anonymous.getSatisfiedTypes().size() != 1
                || !anonymous.getSatisfiedTypes().getFirst().isExactly(application)
                || unit.getNullType().isSubtypeOf(application))
            throw new IllegalStateException("Unexpected checked Iterator<Nothing> object recipe");
        mark(graph.root(iterator), new Slot("ceylon.language.Iterator", "<type>", "Lceylon/language/Iterator;"), "registered-interface");
        mark(root, new Slot("ceylon.language.emptyIterator_", "get_", "()Lceylon/language/Iterator;"), "registered-object");
        var list = unit.getListDeclaration();
        allocation.claimContributionOwner(list, CheckedRuntimeAllocation.Writer.SHARED,
                "ceylon.language.List$impl", path("ceylon.language.List$impl"));
        var listEqual = syntax(list.getDirectMember("equals", null, false));
        var listHash = syntax(list.getDirectMember("hash", null, false));
        bind(listEqual, new Slot("ceylon.language.List$impl", "equals", "(Ljava/lang/Object;)Z"), "checked-structural-default");
        bind(listHash, new Slot("ceylon.language.List$impl", "getHash", "()J"), "checked-structural-default");
        for (var owner : LIST_OWNERS) {
            var model = switch (owner.name()) {
                case "Sublist" -> list.getDirectMember(owner.name(), null, false);
                case "Reverse", "Subsequence" -> unit.getSequenceDeclaration().getDirectMember(owner.name(), null, false);
                case "empty_" -> ((Value) unit.getLanguageModuleDeclaration("empty")).getType().getDeclaration();
                default -> unit.getLanguageModuleDeclaration(owner.name());
            };
            if (!(model instanceof org.eclipse.ceylon.model.typechecker.model.TypeDeclaration type)
                    || type.getType().getSupertype(list) == null)
                throw new IllegalStateException("Missing checked List inheritance for " + owner.binary());
            if (!owner.alreadyAllocated()) {
                var anchor = switch (owner.name()) {
                    case "Sublist" -> graph.root(list);
                    case "Reverse", "Subsequence" -> graph.root(unit.getSequenceDeclaration());
                    case "empty_" -> graph.root(unit.getLanguageModuleDeclaration("empty"));
                    default -> graph.root(model);
                };
                allocation.claimAnchoredOwner(anchor.syntax(), CheckedRuntimeAllocation.Writer.SHARED, owner.binary(), owner.source());
            }
            var equal = owner.name().equals("Singleton") ? syntax(type.getDirectMember("equals", null, false)) : listEqual;
            var hash = owner.name().equals("Singleton") ? syntax(type.getDirectMember("hash", null, false)) : listHash;
            bind(equal, new Slot(owner.binary(), "equals", "(Ljava/lang/Object;)Z"), "derived-list-equality");
            bind(hash, new Slot(owner.binary(), "getHash", "()J"), "derived-list-hash");
            bind(hash, new Slot(owner.binary(), "hashCode", "()I"), "derived-java-hash");
        }
    }

    private String face(Face face) {
        String binary = face.binary();
        int dot = binary.lastIndexOf('.');
        var source = "language/src/" + binary.replace('.', '/') + ".ceylon";
        var unit = graph.unit(source).unit().compilationUnit().getUnit();
        var name = binary.substring(dot + 1);
        var model = (ClassOrInterface) unit.getPackage().getDirectMember(name, null, false);
        var root = graph.root(model);
        if (!model.isSealed() || !root.unit().sourceName().equals(source)
                || !model.getSatisfiedTypes().stream().map(parent -> parent.getDeclaration().getName()).toList().equals(face.parents())
                || model.getTypeParameters().stream().anyMatch(parameter -> !parameter.isCovariant()))
            throw new IllegalStateException("Unexpected checked model face " + binary);
        allocation.claimContributionOwner(model, CheckedRuntimeAllocation.Writer.APPLIED_INTERFACE, binary, path(binary));
        switch (name) {
            case "ClassOrInterface" -> claimNative(model, MODEL_PARENT);
            case "Interface" -> claimNative(model, IMPLEMENTATION);
            case "InterfaceDeclaration" -> claimNative(model, INTERFACE_DECLARATION);
            default -> { }
        }
        bind(root, new Slot(binary, "<type>", descriptor(binary)), "checked-owner");
        var text = new StringBuilder("package " + binary.substring(0, dot) + ";\n")
                .append("@org.eclipse.ceylon.compiler.java.metadata.Ceylon(major = 8)\n")
                .append(CheckedEmissionRuntimeProduct.checkedTypeMetadata(model))
                .append("public interface ").append(name).append(model.getTypeParameters().isEmpty() ? "" : "<T>")
                .append(face.javaParents()).append(" {\n");
        addGetter(text, face, model, "declaration", face.declarationType());
        addGetter(text, face, model, "container", face.containerType());
        for (var declaration : model.getMembers())
            if (declaration.isShared() && !((declaration.getName().equals("declaration") && face.declarationType() != null)
                    || (declaration.getName().equals("container") && face.containerType() != null)))
                graph.sites(declaration).stream().filter(CheckedDeclarationGraph.Site::executable).findFirst()
                        .ifPresent(site -> mark(site, new Slot(binary, "", ""), "deferred"));
        return text.append("}\n").toString();
    }

    private void claimNative(ClassOrInterface model, String nativeSource) {
        var binary = nativeSource.substring(0, nativeSource.length() - 5).replace('/', '.');
        allocation.claimContributionOwner(model, CheckedRuntimeAllocation.Writer.SHARED, binary, nativeSource);
    }

    private void addGetter(StringBuilder text, Face face, ClassOrInterface owner, String name, String javaType) {
        if (javaType == null) return;
        var site = syntax(owner.getDirectMember(name, null, false));
        if (!site.declaration().isFormal()) throw new IllegalStateException("Missing checked formal getter " + name);
        var member = SourceLibrarySymbols.getter(name);
        bind(site, new Slot(face.binary(), member, "()" + descriptor(javaType.equals("Type<?>") ? MODEL + "Type" : javaType)),
                "checked-formal");
        text.append("    ").append(javaType).append(' ').append(member).append("();\n");
    }

    private CheckedDeclarationGraph.Site syntax(Declaration declaration) {
        return graph.sites(declaration).stream().filter(CheckedDeclarationGraph.Site::executable).findFirst().orElseThrow();
    }

    private void bind(CheckedDeclarationGraph.Site site, Slot slot, String role) {
        allocation.contribution(site.syntax(), slot, role);
        mark(site, slot, role);
    }

    private void mark(CheckedDeclarationGraph.Site site, Slot slot, String role) {
        var path = site.unit().sourceName();
        ledger.append(String.join("\t", role, path, digests.get(path), Integer.toString(site.syntax().getToken().getLine()),
                site.declaration().getQualifiedNameString(), slot.owner(), slot.member(), slot.descriptor())).append('\n');
    }

    void stage(Path sources, java.util.Collection<Path> files, Map<String, byte[]> inputs, Map<String, String> provenance) throws IOException {
        for (var entry : new TreeMap<>(NATIVE_PINS).entrySet()) {
            var data = inputs.get(entry.getKey());
            if (data == null || !entry.getValue().equals(NativeNumbers.digest(data)))
                throw new IOException("Missing or modified pinned applied interface source: " + entry.getKey());
            var path = entry.getKey().substring("language/runtime/".length());
            String source = path.equals(IMPLEMENTATION) ? new String(data, StandardCharsets.UTF_8)
                    : path.equals(MODEL_PARENT) ? AppliedInterfaceSources.nativeModel(data) : AppliedInterfaceSources.nativeDeclaration(data);
            var output = sources.resolve(path);
            Files.createDirectories(output.getParent());
            files.add(Files.writeString(output, source, StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE_NEW));
            provenance.put(entry.getKey(), entry.getValue());
            ledger.append("native-source\t").append(entry.getKey()).append('\t').append(entry.getValue()).append('\n');
        }
        for (var face : FACES) {
            var input = "language/src/" + face.binary().replace('.', '/') + ".ceylon";
            provenance.put(input, digests.get(input));
        }
        provenance.put(ITERATOR, ITERATOR_HASH);
        provenance.put(EMPTY, EMPTY_HASH);
    }

    void record(Path classes) throws IOException {
        var rows = new StringBuilder("physical\tshape\tsemantic\tsource\tsource_sha256\tclass_sha256\trecipe\n");
        shape(rows, classes, "ceylon.language.Iterator", "interface", "Iterator", ITERATOR, "Element:out:Anything");
        shape(rows, classes, "ceylon.language.emptyIterator_", "object", "emptyIterator", EMPTY, "ceylon.language::Iterator<Nothing>");
        Files.writeString(classes.resolve(SHAPES), rows, StandardCharsets.UTF_8);
        var applied = NATIVE + "meta/InterfaceImpl";
        var metamodel = NATIVE + "Metamodel";
        invocation(classes, metamodel, "getAppliedMetamodel", applied, "<init>", Opcode.INVOKESPECIAL);
        invocation(classes, applied, "equals", "ceylon/language/Map", "equals", Opcode.INVOKEINTERFACE);
        invocation(classes, applied, "hashCode", "ceylon/language/Map", "hashCode", Opcode.INVOKEINTERFACE);
        invocation(classes, NATIVE + "meta/ClassOrInterfaceImpl", "init", metamodel, "getTypeArguments", Opcode.INVOKESTATIC);
        invocation(classes, NATIVE + "meta/ClassOrInterfaceImpl", "init", metamodel, "getTypeArgumentWithVariances", Opcode.INVOKESTATIC);
        invocation(classes, NATIVE + "meta/ClassOrInterfaceImpl", "getTypeArgumentList", metamodel, "getTypeArgumentList", Opcode.INVOKESTATIC);
        invocation(classes, NATIVE + "meta/ClassOrInterfaceImpl", "getTypeArgumentWithVarianceList", metamodel, "getTypeArgumentWithVarianceList", Opcode.INVOKESTATIC);
        invocation(classes, metamodel, "isTypeOf", "org/eclipse/ceylon/model/typechecker/model/Type", "isSubtypeOf", Opcode.INVOKEVIRTUAL);
        invocation(classes, metamodel, "union", "org/eclipse/ceylon/model/typechecker/model/ModelUtil", "unionType", Opcode.INVOKESTATIC);
        invocation(classes, metamodel, "intersection", "org/eclipse/ceylon/model/typechecker/model/ModelUtil", "intersectionType", Opcode.INVOKESTATIC);
        invocation(classes, "ceylon/language/Tuple", "equals", "ceylon/language/List$impl", "equals", Opcode.INVOKEVIRTUAL);
        invocation(classes, "ceylon/language/Tuple", "hashCode", "ceylon/language/List$impl", "hashCode", Opcode.INVOKEVIRTUAL);
        var owners = new java.util.TreeSet<>(List.of(applied, NATIVE + "meta/ClassOrInterfaceImpl", NATIVE + "decl/InterfaceDeclarationImpl",
                metamodel, "org/eclipse/ceylon/fenix/runtime/model/RegisteredLanguageModel",
                "org/eclipse/ceylon/fenix/runtime/model/RegisteredLanguageModel$Graph", "ceylon/language/Tuple", "ceylon/language/List$impl"));
        FACES.forEach(face -> owners.add(face.binary().replace('.', '/')));
        for (var owner : LIST_OWNERS) {
            var output = owner.binary().replace('.', '/');
            if (owner.name().equals("Singleton")) {
                invocation(classes, output, "equals", "ceylon/language/List", "getFromFirst", Opcode.INVOKEINTERFACE);
                invocation(classes, output, "getHash", "ceylon/language/List$impl", "elementHash", Opcode.INVOKESTATIC);
            } else {
                invocation(classes, output, "equals", "ceylon/language/List$impl", "listEquals", Opcode.INVOKESTATIC);
                invocation(classes, output, "getHash", "ceylon/language/List$impl", "listHash", Opcode.INVOKESTATIC);
            }
            invocation(classes, output, "hashCode", output, "getHash", Opcode.INVOKEVIRTUAL);
            owners.add(output);
        }
        ledger.append("native-span\tClassOrInterfaceImpl.java\t65-88,96-111,129-161,1183-1206,1339-1348\n")
                .append("native-span\tInterfaceDeclarationImpl.java\t1-39,89-115\n")
                .append("native-span\tMetamodel.java\t209-216,254-256,357-362,686-689,1072-1083,1583-1644,1682-1718\n")
                .append("native-span\tTuple.java\t1551-1560\n");
        for (var output : owners) {
            var path = output + ".class";
            ledger.append("class\t").append(path).append('\t').append(NativeNumbers.digest(Files.readAllBytes(classes.resolve(path)))).append('\n');
        }
        Files.writeString(classes.resolve(RECORD), ledger, StandardCharsets.UTF_8);
    }

    private void shape(StringBuilder rows, Path classes, String binary, String shape, String name, String source, String recipe) throws IOException {
        var raw = Files.readAllBytes(classes.resolve(binary.replace('.', '/') + ".class"));
        rows.append(String.join("\t", binary, shape, name, source, digests.get(source), NativeNumbers.digest(raw), recipe)).append('\n');
    }

    private void invocation(Path classes, String owner, String member, String target, String method, Opcode opcode) throws IOException {
        var model = ClassFile.of().parse(classes.resolve(owner + ".class"));
        var call = model.methods().stream().filter(slot -> slot.methodName().equalsString(member))
                .flatMap(slot -> slot.code().stream()).flatMap(code -> code.elementStream()).filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast)
                .filter(slot -> slot.opcode() == opcode && slot.owner().asInternalName().equals(target) && slot.name().equalsString(method))
                .findFirst().orElseThrow(() -> new IOException("Missing native applied interface invocation " + owner + "." + member));
        ledger.append(String.join("\t", "invoke", owner, member, opcode.name(), target, method, call.type().stringValue())).append('\n');
    }

    private static String descriptor(String name) { return "L" + name.replace('.', '/') + ";"; }
    private static String path(String binary) { return binary.replace('.', '/') + ".java"; }
}
