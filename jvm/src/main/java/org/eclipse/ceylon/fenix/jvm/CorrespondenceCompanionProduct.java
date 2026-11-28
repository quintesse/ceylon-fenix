package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Instruction;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.LoadInstruction;
import java.lang.classfile.instruction.NewObjectInstruction;
import java.lang.reflect.AccessFlag;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;

/** Shared checked Correspondence bodies and their original concrete native entry points. */
final class CorrespondenceCompanionProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-correspondence-companion.tsv";
    private static final String FACE = InternalMapRuntimeProduct.CORRESPONDENCE_TYPE;
    private static final String RECEIVER = "ceylon.language.CorrespondenceReceiver";
    private static final String COMPANION = FACE + "$impl";
    private static final String LOOKUPS = FACE + "$Lookups";
    private static final String CURSOR = LOOKUPS + "$1";
    private static final String FACE_SOURCE = "language/src/ceylon/language/Correspondence.ceylon";
    private static final String TD = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final String STREAM = "Lceylon/language/Iterable;";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final String INTEGER = "Lceylon/language/Integer;";
    private static final String RECEIVER_TYPE = "Lceylon/language/CorrespondenceReceiver;";
    private static final String ACCESSOR = "$ceylon$language$Correspondence$impl";
    private static final Slot CONSTRUCTOR = new Slot(COMPANION, "<init>", "(" + TD + TD + RECEIVER_TYPE + ")V");
    private static final Slot LOOKUP_CONSTRUCTOR = new Slot(LOOKUPS, "<init>",
            "(" + RECEIVER_TYPE + STREAM + TD + TD + ")V");
    private static final Slot LOOKUP_ITERATOR = new Slot(LOOKUPS, "iterator", "()Lceylon/language/Iterator;");
    private static final Slot LOOKUP_NEXT = new Slot(CURSOR, "next", "()" + OBJECT);

    private record Operation(String name, String descriptor, String bodyDescriptor, int array, int string) {
        Slot wrapper(String owner) { return new Slot(owner, name, descriptor); }
        Slot body() { return new Slot(FACE, "$" + name + "$body$", bodyDescriptor); }
        boolean lookup() { return name.equals("getAll"); }
    }

    private static final List<Operation> OPERATIONS = List.of(
            new Operation("definesAny", "(" + STREAM + ")Z", "(" + RECEIVER_TYPE + STREAM + ")Z", 3085, 3362),
            new Operation("definesEvery", "(" + STREAM + ")Z", "(" + RECEIVER_TYPE + STREAM + ")Z", 3091, 3367),
            new Operation("getAll", "(" + TD + STREAM + ")" + STREAM, "(" + RECEIVER_TYPE + STREAM + TD + TD + ")" + STREAM,
                    3098, 3373));

    private final CheckedRuntimeAllocation allocation;
    private final CheckedRuntimeAllocation.SourceUnit source;
    private final List<String> rows = new ArrayList<>();

    private CorrespondenceCompanionProduct(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source) {
        this.allocation = allocation;
        this.source = source;
    }

    static CheckedRuntimeAllocation.SourceUnit reserve(CheckedRuntimeAllocation allocation) {
        return allocation.reserveSource(face(allocation).getDeclarationModel());
    }

    static CorrespondenceCompanionProduct emit(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            Map<String, String> generated, NativeSourceInventory inventory, byte[] array, byte[] string) throws IOException {
        var product = new CorrespondenceCompanionProduct(allocation, source);
        var face = face(allocation);
        InternalMapRuntimeProduct.verifyCorrespondence(face);
        product.emitChecked(face);
        product.emitNative(face, generated, inventory, "Array", "Element", array, 3079, 1070, 2766);
        product.emitNative(face, generated, inventory, "String", "Character", string, 3357, 370, 3389);
        return product;
    }

    private static Tree.InterfaceDefinition face(CheckedRuntimeAllocation allocation) {
        return (Tree.InterfaceDefinition) allocation.graph().unit(FACE_SOURCE).unit()
                .compilationUnit().getDeclarations().getFirst();
    }

    private void emitChecked(Tree.InterfaceDefinition face) throws IOException {
        var model = face.getDeclarationModel();
        var receiver = allocation.reserveDerivedSource(model, RECEIVER);
        var companion = allocation.reserveDerivedSource(model, COMPANION);
        bind(companion, face, CONSTRUCTOR, "derived-correspondence-companion-constructor");
        for (var name : List.of("get", "defines")) {
            var syntax = method(face, name);
            var descriptor = "(" + OBJECT + ")" + (name.equals("get") ? OBJECT : "Z");
            var signature = "(TKey;)" + (name.equals("get") ? "TItem;" : "Z");
            allocation.requireFormal(receiver, syntax, new Slot(RECEIVER, name, descriptor), signature);
            allocation.requireFormal(source, syntax, new Slot(FACE, name, descriptor), signature);
        }
        var getAll = method(face, "getAll");
        allocation.claimAnchoredOwner(getAll, CheckedRuntimeAllocation.Writer.SHARED, LOOKUPS, source.path());
        allocation.claimAnonymous(getAll, CURSOR);
        allocation.sourceAnonymous(source, CURSOR);
        bind(source, getAll, LOOKUP_CONSTRUCTOR, "derived-lookup-constructor");
        bind(source, getAll, LOOKUP_ITERATOR, "derived-lookup-iterator");
        allocation.contribution(getAll, LOOKUP_NEXT, "derived-lookup-cursor");
        allocation.requireAnonymousBody(source, getAll, LOOKUP_NEXT);
        allocation.checkDerivedInvocation(LOOKUP_ITERATOR, new Slot(CURSOR, "<init>",
                "(Lceylon/language/Correspondence$Lookups;" + TD + "Lceylon/language/Iterator;)V"), Opcode.INVOKESPECIAL);
        for (var op : OPERATIONS) {
            var syntax = method(face, op.name());
            var publicSlot = op.wrapper(FACE);
            var entry = op.wrapper(COMPANION);
            allocation.contribution(syntax, publicSlot, "checked-correspondence-default");
            allocation.requireBody(source, syntax, publicSlot);
            bind(source, syntax, op.body(), "derived-correspondence-body");
            bind(companion, syntax, entry, "derived-correspondence-companion-method");
            allocation.requireSourceCall(source, publicSlot, op.body(), source.path(), Opcode.INVOKESTATIC);
            allocation.requireSourceCall(companion, entry, op.body(), source.path(), Opcode.INVOKESTATIC);
            var formal = model.getDirectMember(op.lookup() ? "get" : "defines", null, false);
            var invocation = invocation(syntax, formal);
            var target = new Slot(RECEIVER, formal.getName(), "(" + OBJECT + ")" + (op.lookup() ? OBJECT : "Z"));
            allocation.contributionCall(syntax, invocation, formal, op.lookup() ? LOOKUP_NEXT : op.body(),
                    target, Opcode.INVOKEINTERFACE);
            if (op.lookup()) allocation.checkDerivedInvocation(op.body(), LOOKUP_CONSTRUCTOR, Opcode.INVOKESPECIAL);
            row("body-entry", allocation.graph().site(syntax).location(), "", entry, op.body().symbol());
        }
        allocation.define(receiver, """
                package ceylon.language;

                interface CorrespondenceReceiver<Key,Item> {
                    Item get(Key key);
                    boolean defines(Key key);
                }
                """);
        allocation.define(companion, """
                package ceylon.language;

                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                public final class Correspondence$impl<Key,Item> {
                    private final TypeDescriptor $reifiedKey;
                    private final TypeDescriptor $reifiedItem;
                    private final CorrespondenceReceiver<Key,Item> $this;

                    Correspondence$impl(TypeDescriptor key, TypeDescriptor item, CorrespondenceReceiver<Key,Item> receiver) {
                        this.$reifiedKey = key;
                        this.$reifiedItem = item;
                        this.$this = receiver;
                    }

                    public boolean definesAny(Iterable<? extends Key,?> keys) {
                        return Correspondence.$definesAny$body$($this, keys);
                    }

                    public boolean definesEvery(Iterable<? extends Key,?> keys) {
                        return Correspondence.$definesEvery$body$($this, keys);
                    }

                    public <Absent> Iterable<Item,Absent> getAll(TypeDescriptor absent, Iterable<? extends Key,? extends Absent> keys) {
                        return Correspondence.$getAll$body$($this, keys, $reifiedItem, absent);
                    }
                }
                """);
    }

    private void bind(CheckedRuntimeAllocation.SourceUnit unit, Tree.Declaration syntax, Slot slot, String role) {
        allocation.contribution(syntax, slot, role);
        allocation.requireDerived(syntax, slot);
        allocation.requireSlot(unit, slot);
    }

    private static Tree.Declaration method(Tree.InterfaceDefinition face, String name) {
        var model = face.getDeclarationModel().getDirectMember(name, null, false);
        return face.getInterfaceBody().getStatements().stream().filter(Tree.Declaration.class::isInstance)
                .map(Tree.Declaration.class::cast).filter(member -> member.getDeclarationModel() == model).findFirst().orElseThrow();
    }

    private static Tree.InvocationExpression invocation(Tree.Declaration syntax, Declaration target) {
        var calls = new ArrayList<Tree.InvocationExpression>();
        syntax.visit(new Visitor() {
            @Override public void visit(Tree.InvocationExpression call) {
                if (call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member && member.getDeclaration() == target)
                    calls.add(call);
                super.visit(call);
            }
        });
        if (calls.size() != 1) throw new IllegalStateException("Expected one checked call to " + target.getQualifiedNameString());
        return calls.getFirst();
    }

    private void emitNative(Tree.InterfaceDefinition face, Map<String, String> generated, NativeSourceInventory inventory,
            String simple, String item, byte[] input, int accessorLine, int definesLine, int getLine) throws IOException {
        var graph = allocation.graph();
        var owner = "ceylon.language." + simple;
        var path = owner.replace('.', '/') + ".java";
        var nativeEntry = inventory.requireEntry("language/runtime/" + path);
        if (!NativeNumbers.digest(input).equals(nativeEntry.sha256())) throw new IOException("Pinned language source mismatch: " + nativeEntry.source());
        var declaration = (TypeDeclaration) graph.unit("language/src/" + path.replace(".java", ".ceylon")).unit()
                .compilationUnit().getDeclarations().getFirst().getDeclarationModel();
        var actual = declaration.getType().getSupertype(face.getDeclarationModel());
        var expectedItem = simple.equals("Array") ? declaration.getTypeParameters().getFirst().getType()
                : declaration.getUnit().getCharacterType();
        if (actual == null || !actual.getTypeArgumentList().getFirst().isExactly(declaration.getUnit().getIntegerType())
                || !actual.getTypeArgumentList().getLast().isExactly(expectedItem))
            throw new IOException("Missing checked Integer correspondence view of " + owner);
        allocation.useContributionOwner(declaration, owner, path);
        var lines = new String(input, StandardCharsets.UTF_8).lines().toList();
        var accessor = new Slot(owner, ACCESSOR, "()Lceylon/language/Correspondence$impl;");
        var members = new StringBuilder();
        nativeSpan(members, graph.root(declaration).syntax(), declaration, accessor, nativeEntry, input, lines,
                accessorLine, "return new Correspondence$impl<Integer,");
        allocation.checkDerivedInvocation(accessor, CONSTRUCTOR, Opcode.INVOKESPECIAL);
        for (var operation : OPERATIONS) {
            var slot = operation.wrapper(owner);
            var line = simple.equals("Array") ? operation.array() : operation.string();
            nativeSpan(members, method(face, operation.name()), declaration, slot, nativeEntry, input, lines, line,
                    "return " + ACCESSOR + "()." + operation.name() + "(");
            allocation.checkDerivedInvocation(slot, accessor, Opcode.INVOKEVIRTUAL);
            allocation.checkDerivedInvocation(slot, operation.wrapper(COMPANION), Opcode.INVOKEVIRTUAL);
        }
        for (var name : List.of("get", "defines")) {
            var refined = declaration.getMember(name, null, false);
            var formal = face.getDeclarationModel().getDirectMember(name, null, false);
            var syntax = graph.sites(refined).stream().findFirst().map(site -> site.syntax()).orElse(method(face, name));
            if (refined.getRefinedDeclaration() != formal)
                throw new IOException("Unexpected checked " + owner + "." + name + " refinement");
            var result = name.equals("defines") ? "Z" : simple.equals("Array") ? OBJECT : "Lceylon/language/Character;";
            var actualSlot = new Slot(owner, name, "(" + INTEGER + ")" + result);
            nativeSpan(members, syntax, declaration, actualSlot, nativeEntry, input, lines,
                    name.equals("defines") ? definesLine : getLine, name.equals("defines") ? "long " : "return getFromFirst(");
            if (name.equals("get")) {
                var arguments = simple.equals("Array") ? "(J)" : "(Ljava/lang/String;J)";
                allocation.checkDerivedInvocation(actualSlot, new Slot(owner, "getFromFirst", arguments + result),
                        simple.equals("Array") ? Opcode.INVOKEVIRTUAL : Opcode.INVOKESTATIC);
            } else {
                allocation.checkDerivedInvocation(actualSlot, new Slot(LanguageRuntime.INTEGER, "longValue", "()J"), Opcode.INVOKEVIRTUAL);
                if (simple.equals("String"))
                    allocation.checkDerivedInvocation(actualSlot, new Slot(owner, "getSize", "()J"), Opcode.INVOKEVIRTUAL);
            }
            var bridge = new Slot(owner, name, "(" + OBJECT + ")" + (name.equals("defines") ? "Z" : OBJECT));
            allocation.contribution(syntax, bridge, "derived-erased-correspondence-bridge");
            allocation.requireDerived(syntax, bridge);
            allocation.checkDerivedInvocation(bridge, actualSlot, Opcode.INVOKEVIRTUAL);
        }
        generated.compute(path, (file, java) -> {
            var updated = AppliedInterfaceGraph.replace(java, "List<" + item + ">, Iterable<",
                    "List<" + item + ">, CorrespondenceReceiver<Integer," + item + ">, Iterable<");
            return updated.substring(0, updated.lastIndexOf('}')) + "\n" + members + "}\n";
        });
    }

    private void nativeSpan(StringBuilder output, Node syntax, TypeDeclaration declaration, Slot slot,
            NativeSourceInventory.Entry nativeEntry, byte[] input, List<String> lines, int line, String expected) throws IOException {
        int start = line - 1, end = start;
        if (!lines.get(start).strip().startsWith(expected))
            throw new IOException("Unexpected native Correspondence statement at " + nativeEntry.source() + ":" + line);
        while (start >= line - 9 && !lines.get(start).strip().startsWith("@Override")) start--;
        while (end < line + 8 && !lines.get(end).equals("    }")) end++;
        if (start < line - 9 || end >= line + 8) throw new IOException("Missing pinned Correspondence span at " + line);
        var java = String.join("\n", lines.subList(start, end + 1));
        if (!slot.member().equals("get") && !slot.member().equals("defines"))
            java = java.replace("@Override @Ignore", "@Ignore");
        output.append(java).append("\n\n");
        allocation.contribution(syntax, slot, "derived-native-correspondence-slot");
        allocation.requireNativeForwarder(syntax, declaration, slot, nativeEntry, input, start + 1, end + 1);
        row("native-span", nativeEntry.source(), nativeEntry.sha256(), slot, (start + 1) + "-" + (end + 1));
    }

    void defineCorrespondence(String java) throws IOException { allocation.define(source, java); }

    void record(Path classes) throws IOException {
        var models = new HashMap<String, ClassModel>();
        verifyCode(classes, models, CONSTRUCTOR, List.of("load 0", "INVOKESPECIAL java/lang/Object.<init>()V",
                "load 0", "load 1", field("PUTFIELD", COMPANION, "$reifiedKey", TD),
                "load 0", "load 2", field("PUTFIELD", COMPANION, "$reifiedItem", TD),
                "load 0", "load 3", field("PUTFIELD", COMPANION, "$this", RECEIVER_TYPE), "RETURN"));
        for (var simple : List.of("Array", "String")) {
            var owner = "ceylon.language." + simple;
            var accessor = new Slot(owner, ACCESSOR, "()Lceylon/language/Correspondence$impl;");
            var code = new ArrayList<>(List.of("NEW ceylon/language/Correspondence$impl", "DUP",
                    field("GETSTATIC", LanguageRuntime.INTEGER, "$TypeDescriptor$", TD)));
            if (simple.equals("Array")) {
                code.add("load 0");
                code.add(field("GETFIELD", owner, "$reifiedElement", TD));
            } else code.add(field("GETSTATIC", LanguageRuntime.CHARACTER, "$TypeDescriptor$", TD));
            code.addAll(List.of("load 0", "INVOKESPECIAL ceylon/language/Correspondence$impl.<init>" + CONSTRUCTOR.descriptor(),
                    "ARETURN"));
            verifyCode(classes, models, accessor, code);
            for (var name : List.of("get", "defines")) {
                var method = CheckedOrderingRuntimeProduct.verify(classes, models,
                        new Slot(owner, name, "(" + OBJECT + ")" + (name.equals("get") ? OBJECT : "Z")));
                if (!method.flags().has(AccessFlag.BRIDGE) || !method.flags().has(AccessFlag.SYNTHETIC))
                    throw new IOException("Expected javac Correspondence bridge " + owner + "." + name);
            }
        }
        for (var operation : OPERATIONS)
            CompanionDispatchProof.verifyBound(classes, models, operation.wrapper(COMPANION), operation.name(),
                    Set.of(operation.descriptor()), operation.body(), 0, RECEIVER_TYPE);
        Files.writeString(classes.resolve(RECORD), "kind\tsource\tsha256\towner\tmember\tdescriptor\tevidence\n"
                + String.join("", rows), StandardCharsets.UTF_8);
    }

    private static String field(String opcode, String owner, String name, String descriptor) {
        return opcode + " " + owner.replace('.', '/') + "." + name + ":" + descriptor;
    }

    private static void verifyCode(Path classes, Map<String, ClassModel> models, Slot slot, List<String> expected) throws IOException {
        var method = CheckedOrderingRuntimeProduct.verify(classes, models, slot);
        var actual = method.code().orElseThrow().elementStream().filter(Instruction.class::isInstance)
                .map(Instruction.class::cast).map(instruction -> switch (instruction) {
                    case FieldInstruction field -> field(field.opcode().name(), field.owner().asInternalName(),
                            field.name().stringValue(), field.type().stringValue());
                    case InvokeInstruction call -> call.opcode() + " " + call.owner().asInternalName() + "."
                            + call.name().stringValue() + call.type().stringValue();
                    case LoadInstruction load -> "load " + load.slot();
                    case NewObjectInstruction created -> "NEW " + created.className().asInternalName();
                    default -> instruction.opcode().name();
                }).toList();
        if (!actual.equals(expected)) throw new IOException("Unexpected native Correspondence route at " + slot.symbol());
    }

    private void row(String kind, String source, String sha, Slot slot, String proof) {
        rows.add(String.join("\t", kind, source, sha, slot.owner(), slot.member(), slot.descriptor(), proof) + "\n");
    }
}
