package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CheckedPredicateBody.*;
import static org.eclipse.ceylon.fenix.jvm.IterableViewProduct.Operation;

final class NativeIterableViews {
    private static final String NATIVE = "language/runtime/ceylon/language/";
    private static final String COMPANION = IterableCompanionProduct.OWNER;
    private static final String ACCESSOR = "$ceylon$language$Iterable$impl";
    private static final String ACCESSOR_TYPE = "()Lceylon/language/Iterable$impl;";
    private static final String ARRAY_VIEW = "ceylon.language.Array$ArrayIterable";
    private static final String ARRAY_BASE = "org.eclipse.ceylon.compiler.java.language.AbstractArrayIterable";
    private static final String ARRAY = "Lceylon/language/Array;";
    private static final String TEXT = "Ljava/lang/String;";
    private static final String BOXED_CHARACTER = "Lceylon/language/Character;";
    private static final String OTHER = "(" + TYPE + OBJECT + ")";
    private final List<String> rows = new ArrayList<>();
    private final List<Forward> forwards = new ArrayList<>();
    private String tuple;
    private record Forward(Slot slot, Slot delegate, List<String> operands) {}
    private record Owner(String name, String element, String absent, TypeDeclaration model,
                         byte[] raw, List<String> lines, NativeSourceInventory.Entry provider) {
        String binary() { return "ceylon.language." + name; }
        String path() { return "ceylon/language/" + name + ".java"; }
        String span(int first, int end) { return String.join("\n", lines.subList(first - 1, end)) + "\n"; }
    }

    static NativeIterableViews emit(CheckedRuntimeAllocation allocation, Map<String, String> generated, NativeSourceInventory inventory,
            List<byte[]> inputs, Map<Operation, Tree.Declaration> sites) throws IOException {
        var product = new NativeIterableViews();
        var array = owner(allocation, inventory, inputs.get(0), "Array", "Element", "Null");
        var text = owner(allocation, inventory, inputs.get(1), "String", "Character", "Null");
        var tuple = owner(allocation, inventory, inputs.get(2), "Tuple", "Element", "java.lang.Void");
        var arrayMembers = product.array(allocation, array, sites);
        var textMembers = product.forwardOwner(allocation, text, sites, 3174, 3226, 3231, 3253, 3258, 3263)
                + product.textGetters(allocation, text, sites);
        generated.compute(array.path(), (path, java) -> IterableViewProduct.append(java, arrayMembers));
        generated.compute(text.path(), (path, java) -> IterableViewProduct.append(textConstructor(java, text), textMembers));
        product.tuple = product.forwardOwner(allocation, tuple, sites, 1129, 1203, 1208, 1213, 1218, 1222)
                + product.tupleLast(allocation, tuple, sites);
        return product;
    }

    private static Owner owner(CheckedRuntimeAllocation allocation, NativeSourceInventory inventory, byte[] raw,
            String name, String element, String absent) throws IOException {
        var input = inventory.requireEntry(NATIVE + name + ".java");
        if (!NativeNumbers.digest(raw).equals(input.sha256())) throw new IOException("Unexpected native view source " + input.source());
        var path = "ceylon/language/" + name;
        var model = (TypeDeclaration) allocation.graph().unit("language/src/" + path + ".ceylon").unit().compilationUnit()
                .getDeclarations().getFirst().getDeclarationModel();
        allocation.useContributionOwner(model, "ceylon.language." + name, path + ".java");
        return new Owner(name, element, absent, model, raw, new String(raw, StandardCharsets.UTF_8).lines().toList(), input);
    }

    private String forwardOwner(CheckedRuntimeAllocation allocation, Owner owner, Map<Operation, Tree.Declaration> sites,
            int by, int indexed, int paired, int shortInterpose, int interpose, int supplier) throws IOException {
        var out = new StringBuilder();
        if (by != 0) out.append(forward(allocation, owner, sites.get(Operation.BY), Operation.BY.slot(owner.binary()), by, List.of("load 1")));
        out.append(forward(allocation, owner, sites.get(Operation.INDEXED), Operation.INDEXED.slot(owner.binary()), indexed, List.of()));
        out.append(forward(allocation, owner, sites.get(Operation.PAIRED), Operation.PAIRED.slot(owner.binary()), paired, List.of()));
        out.append(forward(allocation, owner, sites.get(Operation.INTERPOSE), new Slot(owner.binary(), "interpose", OTHER + ITERABLE),
                shortInterpose, List.of("load 1", "load 2")));
        out.append(forward(allocation, owner, sites.get(Operation.INTERPOSE), Operation.INTERPOSE.slot(owner.binary()), interpose,
                List.of("load 1", "load 2", "load 3")));
        var supplierSlot = new Slot(owner.binary(), "interpose$step", OTHER + "J");
        if (owner.name().equals("Tuple")) {
            nativeSlot(allocation, owner, sites.get(Operation.INTERPOSE), supplierSlot, 1221, 1224);
            out.append(owner.span(1221, 1224));
        } else out.append(forward(allocation, owner, sites.get(Operation.INTERPOSE), supplierSlot, supplier, List.of("load 1", "load 2")));
        return out.toString();
    }

    private String forward(CheckedRuntimeAllocation allocation, Owner owner, Node syntax, Slot slot, int line, List<String> operands)
            throws IOException {
        var expected = "return " + ACCESSOR + "()." + slot.member() + "(";
        if (!owner.lines().get(line - 1).strip().startsWith(expected)) throw new IOException("Missing original native forward at " + line);
        int start = line - 1;
        while (start >= line - 7 && !owner.lines().get(start).strip().equals("@Override @Ignore")) start--;
        int end = line;
        while (end < line + 6 && !owner.lines().get(end).equals("    }")) end++;
        if (start < line - 7 || end == line + 6) throw new IOException("Missing complete native forward at " + line);
        nativeSlot(allocation, owner, syntax, slot, start + 1, end + 1);
        var delegate = new Slot(COMPANION, slot.member(), slot.descriptor());
        allocation.checkDerivedInvocation(slot, new Slot(owner.binary(), ACCESSOR, ACCESSOR_TYPE), Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(slot, delegate, Opcode.INVOKEVIRTUAL);
        forwards.add(new Forward(slot, delegate, operands));
        var absent = slot.member().equals("getPaired") ? "Null" : owner.absent();
        var viewAbsent = slot.member().equals("by") ? "?" : "? extends " + absent;
        return owner.span(start + 1, end + 1)
                .replace("? extends java.lang.Object> ", viewAbsent + "> ")
                .replace("public <Other> Iterable interpose", "public <Other> Iterable<java.lang.Object,? extends " + absent + "> interpose");
    }

    private String array(CheckedRuntimeAllocation allocation, Owner array, Map<Operation, Tree.Declaration> sites) throws IOException {
        var origin = sites.get(Operation.BY);
        allocation.claimAnchoredOwner(origin, CheckedRuntimeAllocation.Writer.SHARED, ARRAY_VIEW, array.path());
        var constructors = List.of(new Slot(ARRAY_VIEW, "<init>", "(" + ARRAY + ")V"),
                new Slot(ARRAY_VIEW, "<init>", "(" + ARRAY + OBJECT + "III)V"));
        for (var constructor : constructors) nativeSlot(allocation, array, origin, constructor, 1159, 1200);
        var get = new Slot(ARRAY_VIEW, "get", "(" + OBJECT + "I)" + OBJECT);
        var instance = new Slot(ARRAY_VIEW, "newInstance", "(" + OBJECT + "III)Lceylon/language/Array$ArrayIterable;");
        var stringValue = new Slot(ARRAY_VIEW, "stringValue", "()" + TEXT);
        for (var slot : List.of(get, instance, stringValue)) nativeSlot(allocation, array, origin, slot, 1159, 1200);
        allocation.checkDerivedInvocation(get, new Slot(array.binary(), "unsafeItem", "(I)" + OBJECT), Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(stringValue, new Slot("java.lang.String", "<init>", "([III)V"), Opcode.INVOKESPECIAL);
        allocation.checkDerivedInvocation(constructors.getFirst(), new Slot(ARRAY_BASE, "<init>", "(" + TYPE + OBJECT + "I)V"), Opcode.INVOKESPECIAL);
        allocation.checkDerivedInvocation(constructors.getLast(), new Slot(ARRAY_BASE, "<init>", "(" + TYPE + OBJECT + "III)V"), Opcode.INVOKESPECIAL);
        var skip = new Slot(array.binary(), "skip", "(J)" + ITERABLE);
        var take = new Slot(array.binary(), "take", "(J)" + ITERABLE);
        var by = Operation.BY.slot(array.binary());
        for (var slot : List.of(skip, take, by))
            allocation.checkDerivedInvocation(slot, constructors.getLast(), Opcode.INVOKESPECIAL);
        var iterable = origin.getUnit().getIterableDeclaration();
        var skipOrigin = allocation.graph().sites(iterable.getDirectMember("skip", null, false)).getFirst().syntax();
        var takeOrigin = allocation.graph().sites(iterable.getDirectMember("take", null, false)).getFirst().syntax();
        nativeSlot(allocation, array, skipOrigin, skip, 1952, 1965);
        nativeSlot(allocation, array, takeOrigin, take, 1967, 1979);
        nativeSlot(allocation, array, origin, by, 1981, 1995);
        nativeSlot(allocation, array, sites.get(Operation.FIRST), Operation.FIRST.slot(array.binary()), 1907, 1917);
        nativeSlot(allocation, array, sites.get(Operation.LAST), Operation.LAST.slot(array.binary()), 1919, 1924);
        return array.span(1159, 1200).replace("extends AbstractArrayIterable", "extends " + ARRAY_BASE)
                + array.span(1952, 1979).replace("Iterable<? extends Element, ?>", "Iterable<Element, ?>")
                        .replace("@Annotations", "@org.eclipse.ceylon.compiler.java.metadata.Annotations")
                        .replace("@Annotation(", "@org.eclipse.ceylon.compiler.java.metadata.Annotation(")
                + array.span(1981, 1995).replace("Iterable<? extends Element, ?>", "Iterable<? extends Element, ? extends Null>")
                        .replace("@Annotations", "@org.eclipse.ceylon.compiler.java.metadata.Annotations")
                        .replace("@Annotation(", "@org.eclipse.ceylon.compiler.java.metadata.Annotation(")
                + forwardOwner(allocation, array, sites, 0, 2948, 2954, 2980, 2986, 2992);
    }

    private String textGetters(CheckedRuntimeAllocation allocation, Owner text, Map<Operation, Tree.Declaration> sites) throws IOException {
        var constructor = new Slot(text.binary(), "<init>", "(" + ITERABLE + ")V");
        nativeSlot(allocation, text, allocation.graph().root(text.model()).syntax(), constructor, 88, 111);
        allocation.checkDerivedInvocation(constructor, new Slot(ARRAY_VIEW, "stringValue", "()" + TEXT), Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(constructor, new Slot(LanguageRuntime.ITERABLE, "iterator", "()" + ITERATOR), Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(constructor, new Slot("java.lang.StringBuilder", "appendCodePoint", "(I)Ljava/lang/StringBuilder;"), Opcode.INVOKEVIRTUAL);
        for (var endpoint : List.of(Operation.FIRST, Operation.LAST)) {
            var nativeSlot = new Slot(text.binary(), endpoint.member, "()" + BOXED_CHARACTER);
            nativeSlot(allocation, text, sites.get(endpoint), nativeSlot,
                    endpoint == Operation.FIRST ? 2225 : 2241, endpoint == Operation.FIRST ? 2230 : 2246);
            allocation.checkDerivedInvocation(nativeSlot, new Slot(text.binary(), endpoint.member, "(" + TEXT + ")" + BOXED_CHARACTER), Opcode.INVOKESTATIC);
        }
        return text.span(2225, 2230) + text.span(2241, 2255);
    }

    private static String textConstructor(String java, Owner text) {
        int start = java.indexOf("    public String(@Name(\"characters\")");
        int end = java.indexOf("    @Ignore(handWritten = true)", start);
        if (start < 0 || end < 0) throw new IllegalStateException("Missing selected String constructor source");
        return java.substring(0, start) + text.span(88, 111)
                .replace("Iterable<? extends Character, ?> characters", "Iterable<?, ?> characters")
                .replace("Iterator<? extends Character>", "Iterator<?>") + "\n" + java.substring(end);
    }

    private String tupleLast(CheckedRuntimeAllocation allocation, Owner tuple, Map<Operation, Tree.Declaration> sites) throws IOException {
        nativeSlot(allocation, tuple, sites.get(Operation.FIRST), Operation.FIRST.slot(tuple.binary()), 244, 252);
        nativeSlot(allocation, tuple, sites.get(Operation.LAST), Operation.LAST.slot(tuple.binary()), 332, 344);
        return tuple.span(332, 344).replace("@Annotations", "@org.eclipse.ceylon.compiler.java.metadata.Annotations")
                .replace("@Annotation(", "@org.eclipse.ceylon.compiler.java.metadata.Annotation(")
                .replace("@Transient", "@org.eclipse.ceylon.compiler.java.metadata.Transient")
                .replace("        if (!rest.getEmpty()) {\n            return (Element)rest.getLast();\n        }",
                        """
                                if (rest instanceof Iterable<?,?> stream) {
                                    if (!stream.getEmpty()) return (Element) stream.getLast();
                                } else {
                                    long size = rest.getSize();
                                    if (size != 0) return (Element) rest.getFromFirst(size - 1);
                                }""");
    }

    private void nativeSlot(CheckedRuntimeAllocation allocation, Owner owner, Node syntax, Slot slot, int first, int end) throws IOException {
        allocation.contribution(syntax, slot, "native-iterable-view");
        allocation.requireNativeForwarder(syntax, owner.model(), slot, owner.provider(), owner.raw(), first, end);
        rows.add(String.join("\t", "native-view", owner.provider().source(), first + "-" + end,
                slot.owner(), slot.member(), slot.descriptor(), owner.provider().sha256()) + "\n");
    }

    String tuple() { return tuple; }

    List<String> verify(Path classes, Map<String, ClassModel> models) throws IOException {
        for (var forward : forwards) {
            var slot = forward.slot();
            var instructions = new ArrayList<>(List.of("load 0", "INVOKEVIRTUAL " + slot.owner().replace('.', '/')
                    + "." + ACCESSOR + ACCESSOR_TYPE));
            instructions.addAll(forward.operands());
            instructions.add("INVOKEVIRTUAL " + COMPANION.replace('.', '/') + "." + forward.delegate().member() + forward.delegate().descriptor());
            instructions.add(slot.descriptor().endsWith(")J") ? "LRETURN" : "ARETURN");
            CompanionDispatchProof.verifyRoute(classes, models, slot, instructions);
        }
        var constructor = new Slot(LanguageRuntime.STRING, "<init>", "(" + ITERABLE + ")V");
        var code = CheckedOrderingRuntimeProduct.verify(classes, models, constructor).code().orElseThrow();
        if (code.elementStream().noneMatch(instruction ->
                instruction instanceof java.lang.classfile.instruction.TypeCheckInstruction test && test.opcode() == Opcode.INSTANCEOF
                        && test.type().asInternalName().equals(ARRAY_VIEW.replace('.', '/'))))
            throw new IOException("Missing original String character-array constructor branch");
        return List.copyOf(rows);
    }
}
