package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.ConstantInstruction;
import java.lang.classfile.instruction.FieldInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** Whole throwable counterparts and the existing registered carriers used by their native trace writer. */
final class NativeThrowableProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-native-throwables.tsv";
    static final String EXCEPTION = "language/runtime/ceylon/language/Exception.java";
    static final String ASSERTION = "language/runtime/ceylon/language/AssertionError.java";
    static final String TRACE = "language/runtime/ceylon/language/printStackTrace_.java";
    static final String MAPPED = "language/runtime/ceylon/language/Throwable.java";
    static final String TRACE_OWNER = "ceylon.language.printStackTrace_";
    static final String SUPPRESSED = "$throwableSnapshot$";
    private static final String JVM_THROWABLE = "java.lang.Throwable";
    private static final String T = "Ljava/lang/Throwable;";
    private static final String CALLABLE = "Lceylon/language/Callable;";
    private static final String TEXT = "Ljava/lang/String;";
    private static final String BOXED = "Lceylon/language/String;";
    private static final String TD = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String ABSTRACT = "org.eclipse.ceylon.compiler.java.language.AbstractCallable";
    private static final Slot KLASS = new Slot(LanguageRuntime.TYPE_DESCRIPTOR, "klass", "(Ljava/lang/Class;[" + TD + ")" + TD);

    static final Map<String, String> PINS = Map.of(
            EXCEPTION, FloatDirectRuntimeProduct.EXCEPTION_UPSTREAM_DIGEST,
            ASSERTION, "d921a8183797f35582530f68f6db15b4ed58a9443a599d7a48c4f0cacf2a7e79",
            TRACE, "57ccdbf45119c0dbc666cf194e3c6665bfc49f14b72b6ec4b3102b7c4c82f95b",
            MAPPED, "4d541afcbebc5e8d6cc6a906636b0c72ee92af05461b2548d05c6fc8eab13264");
    private static final Map<String, String> CHECKED = Map.of(
            "Exception", "ed4a859dc3e4737cc3ccead06928ca7f385ebbbe2747b5378a27f0fb817c4ad1",
            "AssertionError", "3ed6dc32ab5abc908bb92263fb7dc7cb3ca9cc211a156ef0e7a13363a623c4d8",
            "printStackTrace", "b6d182a8f566f987cc904e1a2e8e2f05c2fec97e9637fd26b410de70db505281",
            "Throwable", "5cb7b0e702f3d5c752ecf1e7fc867c2abf4426001a13154e640fc51f62f158fe");

    private final CheckedRuntimeAllocation allocation;
    private final VerifiedLanguageSourceSet.Result checked;
    private final List<Source> sources = new ArrayList<>();
    private final List<String> rows = new ArrayList<>();
    private record Source(NativeSourceInventory.Entry input, String transformed, List<String> outputs) {}

    private NativeThrowableProduct(CheckedRuntimeAllocation allocation, VerifiedLanguageSourceSet.Result checked) {
        this.allocation = allocation;
        this.checked = checked;
    }

    static Map<String, byte[]> readInputs(Path export) throws IOException {
        var inputs = new java.util.TreeMap<String, byte[]>();
        for (var pin : new java.util.TreeMap<>(PINS).entrySet()) {
            var path = export.resolve(pin.getKey());
            if (!Files.isRegularFile(path)) throw new IOException("Missing pinned language source: " + pin.getKey());
            var bytes = Files.readAllBytes(path);
            if (!NativeNumbers.digest(bytes).equals(pin.getValue()))
                throw new IOException("Pinned language source mismatch: " + pin.getKey());
            inputs.put(pin.getKey(), bytes);
        }
        return Map.copyOf(inputs);
    }

    static boolean displaced(String file) {
        return file.equals("AssertionError.java") || file.equals("Exception.java")
                || file.equals(FloatDirectRuntimeProduct.EXCEPTION_SOURCE);
    }

    static NativeThrowableProduct emit(CheckedRuntimeAllocation allocation, VerifiedLanguageSourceSet.Result checked,
            NativeSourceInventory inventory, Map<String, byte[]> inputs, Map<String, String> generated) throws IOException {
        var product = new NativeThrowableProduct(allocation, checked);
        for (var pin : CHECKED.entrySet())
            if (!pin.getValue().equals(checked.sourceDigests().get(path(pin.getKey()))))
                throw new IOException("Pinned language source mismatch: " + path(pin.getKey()));
        product.stage(inventory, inputs, EXCEPTION, "Exception", LanguageRuntime.EXCEPTION);
        product.stage(inventory, inputs, ASSERTION, "AssertionError", LanguageRuntime.ASSERTION_ERROR);
        product.stage(inventory, inputs, TRACE, "printStackTrace", TRACE_OWNER);
        product.descriptor(generated, "Anything");
        product.descriptor(generated, "Empty");
        product.mapped();
        product.suppression(generated);
        return product;
    }

    private static String path(String name) { return "language/src/ceylon/language/" + name + ".ceylon"; }

    private Tree.Declaration root(String member) {
        return checked.graph().unit(path(member)).unit().compilationUnit().getDeclarations().getFirst();
    }

    private void stage(NativeSourceInventory inventory, Map<String, byte[]> inputs, String source, String member,
            String owner) throws IOException {
        var input = inventory.requireEntry(source);
        var raw = inputs.get(source);
        var unit = source.equals(EXCEPTION) ? allocation.reserveAdapted(input) : allocation.reserveWhole(input);
        var transformed = raw;
        if (source.equals(EXCEPTION)) transformed = allocation.adapt(unit, raw, NativeThrowableProduct::exception);
        else allocation.whole(unit, raw);
        var outputs = new ArrayList<>(List.of(input.classPath()));
        if (source.equals(TRACE)) for (int i = 1; i <= 2; i++) {
            var nested = owner + "$" + i;
            allocation.sourceAnonymous(unit, nested);
            outputs.add(nested.replace('.', '/') + ".class");
        }
        sources.add(new Source(input, NativeNumbers.digest(transformed), List.copyOf(outputs)));
        var root = root(member);
        if (source.equals(TRACE)) trace(unit, root, input, raw);
        else constructors(unit, root, input, raw, owner, source.equals(EXCEPTION));
    }

    private static String exception(String raw) {
        if (raw.contains("\r")) {
            var java = raw.replace("\r\n", "\n");
            if (java.contains("\r")) throw new IllegalStateException("Unexpected pinned Exception line format");
            return exception(java).replace("\n", "\r\n");
        }
        var java = AppliedInterfaceGraph.replace(raw, "    private final String description;", """
                    private final String description;
                    private final boolean boxedDescription;

                    @Ignore
                    public Exception(java.lang.String message) {
                        super(message);
                        this.description = null;
                        this.boxedDescription = false;
                    }""");
        java = AppliedInterfaceGraph.replace(java, "        this.description = description;",
                "        this.description = description;\n        this.boxedDescription = true;");
        return AppliedInterfaceGraph.replace(java, "    public java.lang.String getMessage() {",
                "    public java.lang.String getMessage() {\n        if (!boxedDescription) return super.getMessage();");
    }

    private void constructors(CheckedRuntimeAllocation.SourceUnit unit, Tree.Declaration root, NativeSourceInventory.Entry input,
            byte[] raw, String owner, boolean exception) throws IOException {
        var type = (Tree.ClassDefinition) root;
        var parameters = type.getDeclarationModel().getParameterList().getParameters();
        if (parameters.size() != 2 || !parameters.getLast().isDefaulted()
                || parameters.getFirst().isDefaulted() != exception)
            throw new IOException("Unexpected checked native throwable constructors: " + owner);
        var text = exception ? BOXED : TEXT;
        var full = new Slot(owner, "<init>", "(" + text + T + ")V");
        var shortCall = new Slot(owner, "<init>", "(" + text + ")V");
        nativeMethod(unit, root, full, input, raw, exception ? 36 : 57, exception ? 49 : 69);
        nativeMethod(unit, root, shortCall, input, raw, exception ? 51 : 42, exception ? 54 : 50);
        nativeMethod(unit, root, new Slot(owner, "toString", "()" + TEXT), input, raw, exception ? 80 : 83, exception ? 84 : 87);
        if (exception) {
            nativeMethod(unit, root, new Slot(owner, "<init>", "()V"), input, raw, 56, 59);
            bind(unit, root, new Slot(owner, "<init>", "(" + TEXT + ")V"), "derived-registered-throwable-java-string");
        }
        for (var name : List.of("getMessage", "getCause", "printStackTrace", "$getType$")) {
            var descriptor = switch (name) {
                case "getMessage" -> "()" + TEXT;
                case "getCause" -> "()" + T;
                case "$getType$" -> "()" + TD;
                default -> "()V";
            };
            bind(unit, root, new Slot(owner, name, descriptor), "derived-registered-throwable-slot");
        }
        for (var slot : List.of(new Slot(owner, "$default$description", "()" + BOXED),
                new Slot(owner, "$default$cause", "(" + text + ")" + T)))
            bind(unit, root, slot, "derived-registered-throwable-default");
        if (!exception) bind(unit, root, new Slot(owner, "$init$cause", "()" + T), "derived-registered-throwable-default");
        var className = new Slot("ceylon.language.className_", "className", "(Ljava/lang/Object;)" + TEXT);
        var render = new Slot(owner, "toString", "()" + TEXT);
        sourceCall(unit, render, className, "ceylon/language/className_.java", Opcode.INVOKESTATIC);
        var parent = exception ? "java.lang.RuntimeException" : "java.lang.Error";
        jdkCall(full, new Slot(parent, "<init>", "(" + TEXT + T + ")V"), Opcode.INVOKESPECIAL);
        jdkCall(exception ? new Slot(owner, "<init>", "(" + TEXT + ")V") : shortCall,
                new Slot(parent, "<init>", "(" + TEXT + ")V"), Opcode.INVOKESPECIAL);
        inheritedThrowableCall(owner, parent, "getCause", "()" + T);
        inheritedThrowableCall(owner, parent, "printStackTrace", "()V");
        if (exception)
            inheritedThrowableCall(owner, parent, "getMessage", "()" + TEXT);
    }

    private void trace(CheckedRuntimeAllocation.SourceUnit unit, Tree.Declaration root, NativeSourceInventory.Entry input, byte[] raw)
            throws IOException {
        var declaration = ((Tree.MethodDeclaration) root).getDeclarationModel();
        var parameters = declaration.getFirstParameterList().getParameters();
        if (!declaration.isDeclaredVoid() || parameters.size() != 2 || !parameters.getLast().isDefaulted()
                || parameters.getFirst().getType().getDeclaration() != root.getUnit().getLanguageModuleDeclaration("Throwable"))
            throw new IOException("Unexpected checked printStackTrace declaration");
        var full = new Slot(TRACE_OWNER, "printStackTrace", "(" + T + CALLABLE + ")V");
        var shortCall = new Slot(TRACE_OWNER, "printStackTrace", "(" + T + ")V");
        var supplier = new Slot(TRACE_OWNER, "printStackTrace$writeLine", "()" + CALLABLE);
        nativeMethod(unit, root, full, input, raw, 32, 50);
        nativeMethod(unit, root, shortCall, input, raw, 52, 55);
        nativeMethod(unit, root, supplier, input, raw, 57, 68);
        sourceCall(unit, shortCall, supplier, unit.path(), Opcode.INVOKESTATIC);
        sourceCall(unit, shortCall, full, unit.path(), Opcode.INVOKESTATIC);
        sourceCall(unit, supplier, KLASS, LanguageLibraryBuilder.BINARY_CALLABLE_DESCRIPTOR_SOURCE, Opcode.INVOKESTATIC);
        anonymousCall(unit, full, new Slot(TRACE_OWNER + "$1", "<init>", "(" + CALLABLE + ")V"));
        var writerConstructor = new Slot(TRACE_OWNER + "$2", "<init>", "(" + TD + TD + TEXT + "S)V");
        anonymousCall(unit, supplier, writerConstructor);
        jdkCall(full, new Slot("java.io.PrintWriter", "<init>", "(Ljava/io/Writer;)V"), Opcode.INVOKESPECIAL);
        jdkCall(full, new Slot(JVM_THROWABLE, "printStackTrace", "(Ljava/io/PrintWriter;)V"), Opcode.INVOKEVIRTUAL);
        jdkCall(full, new Slot("java.io.PrintWriter", "flush", "()V"), Opcode.INVOKEVIRTUAL);
        var write = new Slot(TRACE_OWNER + "$1", "write", "([CII)V");
        sourceCall(unit, write, new Slot(LanguageRuntime.CALLABLE, "$call$", "(Ljava/lang/Object;)Ljava/lang/Object;"),
                "ceylon/language/Callable.java", Opcode.INVOKEINTERFACE);
        sourceCall(unit, write, new Slot(LanguageRuntime.STRING, "instance", "(" + TEXT + ")" + BOXED),
                "ceylon/language/String.java", Opcode.INVOKESTATIC);
        jdkCall(write, new Slot("java.lang.String", "<init>", "([C)V"), Opcode.INVOKESPECIAL);
        jdkCall(write, new Slot("java.util.Arrays", "copyOfRange", "([CII)[C"), Opcode.INVOKESTATIC);
        sourceCall(unit, writerConstructor, new Slot(ABSTRACT, "<init>", "(" + TD + TD + TEXT + "S)V"),
                ABSTRACT.replace('.', '/') + ".java", Opcode.INVOKESPECIAL);
        jdkCall(new Slot(TRACE_OWNER + "$2", "$call$", "(Ljava/lang/Object;)Ljava/lang/Object;"),
                new Slot("java.io.PrintStream", "print", "(Ljava/lang/Object;)V"), Opcode.INVOKEVIRTUAL);
    }

    private void jdkCall(Slot from, Slot target, Opcode opcode) {
        allocation.checkDerivedInvocation(from, target, opcode);
        row("jdk-invoke", "java.base", "-", target, from.symbol() + " " + opcode);
    }

    private void inheritedThrowableCall(String owner, String parent, String member, String descriptor) {
        var from = new Slot(owner, member, descriptor);
        var target = new Slot(parent, member, descriptor);
        var provider = new Slot(JVM_THROWABLE, member, descriptor);
        allocation.checkInheritedInvocation(from, target, provider, Opcode.INVOKESPECIAL);
        row("jdk-invoke", "java.base", "-", provider, from.symbol() + " " + Opcode.INVOKESPECIAL + " " + target.symbol());
    }

    private void sourceCall(CheckedRuntimeAllocation.SourceUnit unit, Slot from, Slot target, String path, Opcode opcode) {
        allocation.requireSourceCall(unit, from, target, path, opcode);
        row("source-invoke", path, "-", target, from.symbol() + " " + opcode);
    }

    private void anonymousCall(CheckedRuntimeAllocation.SourceUnit unit, Slot from, Slot target) {
        allocation.checkDerivedInvocation(from, target, Opcode.INVOKESPECIAL);
        row("anonymous-invoke", unit.path(), "-", target, from.symbol() + " " + Opcode.INVOKESPECIAL);
    }

    private void nativeMethod(CheckedRuntimeAllocation.SourceUnit unit, Tree.Declaration root, Slot slot,
            NativeSourceInventory.Entry input, byte[] raw, int first, int last) throws IOException {
        allocation.contribution(root, slot, "derived-whole-native-throwable");
        allocation.requireSlot(unit, slot);
        allocation.requireNativeSpan(root, slot, input, raw, first, last);
        row("native-slot", input.source(), input.sha256(), slot, first + "-" + last);
    }

    private void bind(CheckedRuntimeAllocation.SourceUnit unit, Node root, Slot slot, String role) {
        allocation.contribution(root, slot, role);
        allocation.requireSlot(unit, slot);
        allocation.requireDerived(root, slot);
    }

    private void descriptor(Map<String, String> generated, String simple) {
        var descriptor = "org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor";
        generated.compute("ceylon/language/" + simple + ".java", (path, java) ->
                java.substring(0, java.lastIndexOf('}')) + "\n    public static final " + descriptor + " $TypeDescriptor$ = "
                        + descriptor + ".klass(" + simple + ".class);\n}\n");
    }

    private void suppression(Map<String, String> generated) {
        var throwable = (Tree.ClassDefinition) root("Throwable");
        var declared = throwable.getDeclarationModel().getDirectMember("suppressed", null, false);
        var syntax = throwable.getClassBody().getStatements().stream()
                .filter(Tree.Declaration.class::isInstance).map(Tree.Declaration.class::cast)
                .filter(member -> member.getDeclarationModel() == declared).findFirst().orElseThrow();
        var owner = FloatArrayRuntimeProduct.OWNER;
        var path = "ceylon/language/Array.java";
        allocation.useContributionOwner(throwable.getUnit().getArrayDeclaration(), owner, path);
        var slot = new Slot(owner, SUPPRESSED, "(" + T + ")Lceylon/language/Sequential;");
        allocation.contribution(syntax, slot, "derived-registered-jdk-suppression-view");
        allocation.requireDerived(syntax, slot);
        allocation.checkDerivedInvocation(slot, new Slot(JVM_THROWABLE, "getSuppressed", "()[" + T), Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(slot, new Slot("ceylon.language.ArraySequence", "<init>", "(" + TD + "Lceylon/language/Array;)V"),
                Opcode.INVOKESPECIAL);
        generated.compute(path, (ignored, java) -> java.substring(0, java.lastIndexOf('}')) + """
                    @SuppressWarnings("unchecked")
                    public static Sequential<java.lang.Throwable> $throwableSnapshot$(java.lang.Throwable source) {
                        var values = source.getSuppressed();
                        if (values.length == 0) return (Sequential<java.lang.Throwable>) (Sequential<?>) empty_.get_();
                        var element = TypeDescriptor.klass(java.lang.Throwable.class);
                        return new ArraySequence<>(element, new Array<>(element, values, ArrayType.Other));
                    }
                }
                """);
    }

    private void mapped() {
        var source = path("Throwable");
        for (var slot : List.of(new Slot(JVM_THROWABLE, "getCause", "()" + T),
                new Slot(JVM_THROWABLE, "getMessage", "()" + TEXT), new Slot(JVM_THROWABLE, "toString", "()" + TEXT),
                new Slot(JVM_THROWABLE, "addSuppressed", "(" + T + ")V"),
                new Slot(JVM_THROWABLE, "getSuppressed", "()[" + T),
                new Slot(JVM_THROWABLE, "printStackTrace", "()V")))
            row("jdk-mapping", source, CHECKED.get("Throwable"), slot, MAPPED);
    }

    void provenance(Map<String, String> provenance) {
        CHECKED.forEach((name, hash) -> provenance.put(path(name), hash));
        provenance.put(MAPPED, PINS.get(MAPPED));
    }

    void record(Path classes) throws IOException {
        verifyWriterDescriptors(classes);
        for (var source : sources) for (var name : source.outputs())
            row("native-source", source.input().source(), source.input().sha256(),
                    new Slot(name, "", ""), source.transformed() + " " + NativeNumbers.digest(Files.readAllBytes(classes.resolve(name))));
        Files.writeString(classes.resolve(RECORD), "kind\tsource\traw-sha256\towner\tmember\tdescriptor\tevidence\n"
                + String.join("", rows), StandardCharsets.UTF_8);
    }

    private void verifyWriterDescriptors(Path classes) throws IOException {
        var supplier = new Slot(TRACE_OWNER, "printStackTrace$writeLine", "()" + CALLABLE);
        var source = ClassFile.of().parse(classes.resolve(TRACE_OWNER.replace('.', '/') + ".class"));
        var code = source.methods().stream().filter(method -> method.methodName().equalsString(supplier.member())
                && method.methodType().equalsString(supplier.descriptor())).findFirst().orElseThrow().code().orElseThrow();
        var fields = code.elementStream().filter(FieldInstruction.class::isInstance).map(FieldInstruction.class::cast)
                .map(field -> new Slot(field.owner().asInternalName().replace('/', '.'), field.name().stringValue(),
                        field.type().stringValue())).toList();
        var owners = List.of("Anything", "String", "String", "Empty");
        if (!fields.equals(owners.stream().map(owner -> new Slot("ceylon.language." + owner, "$TypeDescriptor$", TD)).toList())
                || code.elementStream().filter(FieldInstruction.class::isInstance).map(FieldInstruction.class::cast)
                        .anyMatch(field -> field.opcode() != Opcode.GETSTATIC)
                || code.elementStream().noneMatch(element -> element instanceof ConstantInstruction literal
                        && literal.constantValue().equals(java.lang.constant.ClassDesc.of("ceylon.language.Tuple"))))
            throw new IOException("Unexpected native default stack writer descriptor arguments");
        for (var field : fields)
            row("writer-field", field.owner().replace('.', '/') + ".java", "-", field, supplier.symbol() + " GETSTATIC");
        row("writer-class", "ceylon/language/Tuple.java", "-", new Slot("ceylon.language.Tuple", "", ""), supplier.symbol() + " LDC");
        var writer = ClassFile.of().parse(classes.resolve(TRACE_OWNER.replace('.', '/') + "$2.class"));
        if (writer.methods().stream().flatMap(method -> method.code().stream()).flatMap(method -> method.elementStream())
                .noneMatch(item -> item instanceof FieldInstruction field && field.opcode() == Opcode.GETSTATIC
                        && field.owner().asInternalName().equals("java/lang/System") && field.name().equalsString("err")
                        && field.type().equalsString("Ljava/io/PrintStream;")))
            throw new IOException("Native default stack writer does not read System.err");
        row("jdk-field", "java.base", "-", new Slot("java.lang.System", "err", "Ljava/io/PrintStream;"), TRACE_OWNER + "$2.$call$ GETSTATIC");
    }

    private void row(String kind, String source, String digest, Slot slot, String evidence) {
        rows.add(String.join("\t", kind, source, digest, slot.owner(), slot.member(), slot.descriptor(), evidence) + "\n");
    }
}
