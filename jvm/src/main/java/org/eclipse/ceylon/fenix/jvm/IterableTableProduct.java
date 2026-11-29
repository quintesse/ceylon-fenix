package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CheckedPredicateBody.*;

final class IterableTableProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-iterable-tables.tsv";
    static final String OWNER = LanguageRuntime.ITERABLE;
    static final String MAP_OWNER = "ceylon.language.Map";
    static final String MAP = "Lceylon/language/Map;";
    static final String SOURCE = "language/src/ceylon/language/Iterable.ceylon";
    private static final String COMPANION = IterableCompanionProduct.OWNER;
    private static final String ACCESSOR = "$ceylon$language$Iterable$impl";
    private static final String ACCESS = "()Lceylon/language/Iterable$impl;";
    private static final String NATIVE = "language/runtime/ceylon/language/";
    private static final String JAVA_STRING = "Ljava/lang/String;";
    private static final String STRING_FACTORY = "(" + JAVA_STRING + ")Lceylon/language/String;";

    enum Operation {
        DISTINCT("distinct", "getDistinct", "", "Iterable<? extends Element,?>", "", "",
                ITERABLE, 2930, 3211, 1510, 3145),
        TABULATE("tabulate", "tabulate", "<Result> ", "Map<? extends Element,? extends Result>",
                "TypeDescriptor result, Callable<? extends Result> collecting", "result, collecting", MAP,
                3259, 3555, 1516, 3567),
        GROUP("group", "group", "<Group> ", "Map<? extends Group,? extends Sequence<? extends Element>>",
                "TypeDescriptor group, Callable<? extends Group> grouping", "group, grouping", MAP,
                2961, 3237, 1497, 3132);

        final String source;
        final String member;
        final String generic;
        final String javaResult;
        final String parameters;
        final String operands;
        final String result;
        final int array;
        final int string;
        final int tuple;
        final int staticString;

        Operation(String source, String member, String generic, String javaResult, String parameters, String operands,
                String result, int array, int string, int tuple, int staticString) {
            this.source = source;
            this.member = member;
            this.generic = generic;
            this.javaResult = javaResult;
            this.parameters = parameters;
            this.operands = operands;
            this.result = result;
            this.array = array;
            this.string = string;
            this.tuple = tuple;
            this.staticString = staticString;
        }

        String arguments() { return this == DISTINCT ? "" : TYPE + CALLABLE; }
        String rest() { return operands.isEmpty() ? "" : ", " + operands; }
        String declarations() { return parameters.isEmpty() ? "" : ", " + parameters; }
        String signature() { return generic + javaResult + " " + member + "(" + parameters + ")"; }
        Slot slot(String owner) { return new Slot(owner, member, "(" + arguments() + ")" + result); }
        Slot body() { return new Slot(OWNER, "$" + source + "$tableBody$", "(" + ITERABLE + TYPE + TYPE + arguments() + ")" + result); }
        Slot boundary() { return new Slot(OWNER, "$" + source + "$tableChecked$", body().descriptor()); }
        Slot staticSlot() {
            return new Slot(LanguageRuntime.STRING, member, "(" + switch (this) {
                case DISTINCT -> JAVA_STRING;
                case TABULATE -> TYPE + JAVA_STRING + CALLABLE;
                case GROUP -> JAVA_STRING + TYPE + CALLABLE;
            } + ")" + (this == GROUP ? ITERABLE : result));
        }
    }

    private final EnumMap<Operation, Tree.Declaration> sites = new EnumMap<>(Operation.class);
    private final List<String> rows = new ArrayList<>();
    private final List<Slot> nativeForwards = new ArrayList<>();
    private final StringBuilder defaults = new StringBuilder();
    private final StringBuilder companion = new StringBuilder();
    private String tuple;
    private CheckedMappedItemsBody mappedItems;

    static IterableTableProduct emit(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            CheckedRuntimeAllocation.SourceUnit companionSource, Map<String, String> generated, NativeSourceInventory inventory,
            List<byte[]> inputs, TypeDeclaration iterable) throws IOException {
        var product = new IterableTableProduct();
        var recipe = new CheckedIterableTableBody(allocation, source, iterable, product::row);
        product.mappedItems = new CheckedMappedItemsBody(allocation, iterable.getUnit().getMapDeclaration(), product::row);
        for (var op : Operation.values()) {
            var member = iterable.getDirectMember(op.source, null, false);
            var syntax = (Tree.Declaration) allocation.graph().sites(member).stream().filter(site -> site.executable())
                    .findFirst().orElseThrow().syntax();
            product.sites.put(op, syntax);
            product.operation(allocation, source, companionSource, recipe, op, syntax);
        }
        var objects = recipe.objects();
        generated.compute(source.path(), (path, java) -> AppliedInterfaceGraph.replace(java,
                "}\n\nfinal class Iterable$SizePredicate", product.defaults + "}\n\nfinal class Iterable$SizePredicate") + "\n" + objects);
        generated.compute("ceylon/language/Array.java", (path, java) -> AppliedInterfaceGraph.replace(java,
                "if (definite != TypeDescriptor.nothing() && definite.getKlass() == GroupEntry.class)",
                """
                if (definite instanceof TypeDescriptor.Class && definite.getKlass() == ElementEntry.class
                                        && definite.arguments().size() == 1)
                                    return ElementEntry.class;
                                if (!(definite instanceof TypeDescriptor.Class) && definite != TypeDescriptor.nothing()
                                        && java.util.Arrays.stream(definite.getMembers()).allMatch(member ->
                                            member instanceof TypeDescriptor.Class && member.arguments().isEmpty() &&
                                            (member.getKlass() == Integer.class || member.getKlass() == Character.class
                                              || member.getKlass() == String.class)))
                                    return java.lang.Object.class;
                                if (definite instanceof TypeDescriptor.Class && definite.getKlass() == GroupEntry.class)"""));
        generated.compute("ceylon/language/Array.java", (path, java) -> AppliedInterfaceGraph.replace(java,
                "if (owner == null && element.containsNull()) {\n            var definite = element.withoutNull();",
                "if (owner == null) {\n            var definite = element.withoutNull();"));
        generated.compute("ceylon/language/Array.java", (path, java) -> AppliedInterfaceGraph.replace(java,
                "private static ArrayType elementType(TypeDescriptor $reifiedElement) {\n        if ($reifiedElement.containsNull()) {",
                """
                private static ArrayType elementType(TypeDescriptor $reifiedElement) {
                        if (!($reifiedElement instanceof TypeDescriptor.Class)) {
                            arrayElementClass($reifiedElement);
                            return ArrayType.Other;
                        }
                        if ($reifiedElement.containsNull()) {"""));
        var names = List.of("Array", "String", "Tuple");
        for (int i = 0; i < names.size(); i++) {
            var name = names.get(i);
            var nativeMembers = product.nativeMembers(allocation, inventory, inputs.get(i), name);
            if (name.equals("Tuple")) product.tuple = nativeMembers;
            else generated.compute("ceylon/language/" + name + ".java", (path, java) -> IterableViewProduct.append(java, nativeMembers));
        }
        return product;
    }

    private void operation(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            CheckedRuntimeAllocation.SourceUnit companionSource, CheckedIterableTableBody recipe, Operation op, Tree.Declaration syntax) {
        var entry = allocation.contribution(syntax, op.slot(OWNER), "checked-iterable-table-default");
        allocation.requireBody(source, syntax, entry);
        derived(allocation, source, syntax, op.body(), "receiver-explicit-iterable-table");
        derived(allocation, source, syntax, op.boundary(), "checked-iterable-table-boundary");
        var provider = op.slot(COMPANION);
        derived(allocation, companionSource, syntax, provider, "checked-iterable-table-companion");
        allocation.requireSourceCall(companionSource, provider, op.body(), source.path(), Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(entry, op.body(), Opcode.INVOKESTATIC);
        row("checked", SOURCE, syntax, entry, op.body().symbol());
        row("checked-boundary", SOURCE, syntax, op.boundary(), entry.symbol());
        defaults.append("    default ").append(op.signature()).append(" { return ").append(op.body().member())
                .append("(this, $viewElementType$(), $viewAbsentType$()").append(op.rest()).append("); }\n");
        defaults.append("    static ").append(op.generic).append(op.result.equals(MAP) ? "Map" : "Iterable").append(' ')
                .append(op.boundary().member()).append("(Iterable<?,?> receiver, TypeDescriptor element, TypeDescriptor absent")
                .append(op.declarations()).append(") { return Iterable$ViewBinding.call(receiver, element, absent, () -> receiver.")
                .append(op.member).append('(').append(op.operands).append(")); }\n");
        companion.append("    public ").append(op.signature()).append(" { return Iterable.")
                .append(op.body().member()).append("($this, $reifiedElement, $reifiedAbsent").append(op.rest()).append("); }\n");
        defaults.append(recipe.lower(op, syntax));
    }

    private String nativeMembers(CheckedRuntimeAllocation allocation, NativeSourceInventory inventory, byte[] raw, String owner) throws IOException {
        var provider = inventory.requireEntry(NATIVE + owner + ".java");
        var binary = "ceylon.language." + owner;
        var lines = new String(raw, StandardCharsets.UTF_8).lines().toList();
        var model = allocation.graph().unit("language/src/ceylon/language/" + owner + ".ceylon").unit()
                .compilationUnit().getDeclarations().getFirst().getDeclarationModel();
        var java = new StringBuilder();
        for (var op : Operation.values()) {
            int line = switch (owner) { case "Array" -> op.array; case "String" -> op.string; default -> op.tuple; };
            var slot = op.slot(binary);
            java.append(span(allocation, provider, model, raw, lines, op, slot, line, false));
            allocation.checkDerivedInvocation(slot, new Slot(binary, ACCESSOR, ACCESS), Opcode.INVOKEVIRTUAL);
            allocation.checkDerivedInvocation(slot, op.slot(COMPANION), Opcode.INVOKEVIRTUAL);
            nativeForwards.add(slot);
            if (owner.equals("String")) {
                var stat = op.staticSlot();
                java.append(span(allocation, provider, model, raw, lines, op, stat, op.staticString, true));
                allocation.checkDerivedInvocation(stat, new Slot(binary, "instance", STRING_FACTORY), Opcode.INVOKESTATIC);
                allocation.checkDerivedInvocation(stat, slot, Opcode.INVOKEVIRTUAL);
            }
        }
        return java.toString();
    }

    private String span(CheckedRuntimeAllocation allocation, NativeSourceInventory.Entry provider,
            org.eclipse.ceylon.model.typechecker.model.Declaration model, byte[] raw, List<String> lines,
            Operation op, Slot slot, int line, boolean stat) throws IOException {
        var annotation = stat ? "@Ignore" : "@Override @Ignore";
        var receiver = stat ? "instance(value)" : ACCESSOR + "()";
        int first = line - 1;
        while (first > line - 10 && !lines.get(first).strip().equals(annotation)) first--;
        if (!lines.get(first).strip().equals(annotation)
                || !lines.get(line - 1).strip().startsWith("return " + receiver + "." + op.member + "(")
                || !lines.get(line).equals("    }"))
            throw new IOException("Missing pinned Iterable table forwarder " + provider.source() + ":" + line);
        var syntax = sites.get(op);
        allocation.contribution(syntax, slot, "derived-native-iterable-table-forwarder");
        allocation.requireNativeForwarder(syntax, model, slot, provider, raw, first + 1, line + 1);
        rows.add(String.join("\t", stat ? "native-static" : "native", provider.source(), (first + 1) + "-" + (line + 1),
                slot.owner(), slot.member(), slot.descriptor(), provider.sha256()) + "\n");
        return String.join("\n", lines.subList(first, line + 1)) + "\n";
    }

    static void derived(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source, Node syntax,
            Slot slot, String kind) {
        allocation.contribution(syntax, slot, "derived-" + kind);
        allocation.requireDerived(syntax, slot);
        allocation.requireSlot(source, slot);
    }

    interface Trace { void row(String kind, String source, Node syntax, Slot slot, String evidence); }

    private void row(String kind, String source, Node syntax, Slot slot, String evidence) {
        var position = syntax.getToken().getLine() + ":" + (syntax.getToken().getCharPositionInLine() + 1);
        rows.add(String.join("\t", kind, source, position, slot.owner(), slot.member(), slot.descriptor(), evidence) + "\n");
    }

    String tuple() { return tuple; }
    String companion(String java) { return IterableViewProduct.append(java, companion); }
    String map(String java) { return mappedItems.augment(java); }

    void record(Path classes) throws IOException {
        var models = new HashMap<String, ClassModel>();
        for (var op : Operation.values()) {
            CompanionDispatchProof.verifyBound(classes, models, op.slot(COMPANION), op.member,
                    Set.of(op.slot(OWNER).descriptor()), op.body(), 0, ITERABLE);
            IterableViewProduct.verifyBoundary(classes, models, op.boundary(), op.slot(OWNER), op.arguments(), op.result,
                    op == Operation.DISTINCT ? 0 : 2);
            var route = new ArrayList<>(List.of(op == Operation.TABULATE ? "load 1" : "load 0",
                    "INVOKESTATIC ceylon/language/String.instance" + STRING_FACTORY));
            if (op == Operation.TABULATE) route.addAll(List.of("load 0", "load 2"));
            if (op == Operation.GROUP) route.addAll(List.of("load 1", "load 2"));
            route.add("INVOKEVIRTUAL ceylon/language/String." + op.member + op.slot(LanguageRuntime.STRING).descriptor());
            route.add("ARETURN");
            CompanionDispatchProof.verifyRoute(classes, models, op.staticSlot(), route);
        }
        for (var slot : nativeForwards) {
            var route = new ArrayList<>(List.of("load 0", "INVOKEVIRTUAL " + slot.owner().replace('.', '/') + "." + ACCESSOR + ACCESS));
            if (!slot.member().equals(Operation.DISTINCT.member)) route.addAll(List.of("load 1", "load 2"));
            route.add("INVOKEVIRTUAL ceylon/language/Iterable$impl." + slot.member() + slot.descriptor());
            route.add("ARETURN");
            CompanionDispatchProof.verifyRoute(classes, models, slot, route);
        }
        mappedItems.verify(classes);
        Files.writeString(classes.resolve(RECORD), "kind\tsource\tposition\towner\tmember\tdescriptor\tevidence\n"
                + String.join("", rows));
    }
}
