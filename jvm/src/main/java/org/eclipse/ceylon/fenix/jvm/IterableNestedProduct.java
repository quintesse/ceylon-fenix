package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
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

final class IterableNestedProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-iterable-nested.tsv";
    static final String OWNER = LanguageRuntime.ITERABLE;
    static final String EXPAND = "ceylon.language.expand_";
    static final String CHAINED = "ceylon.language.ChainedIterator";
    private static final String COMPANION = IterableCompanionProduct.OWNER;
    private static final String NATIVE = "language/runtime/ceylon/language/";
    private static final String ACCESSOR = "$ceylon$language$Iterable$impl";
    private static final String DUAL_TYPES = TYPE + TYPE;

    enum Operation {
        CHAIN("chain", "chain", "<Other,OtherAbsent> ", "Iterable",
                "TypeDescriptor otherElement, TypeDescriptor otherAbsent, Iterable<? extends Other,? extends OtherAbsent> other",
                DUAL_TYPES + ITERABLE, "otherElement, otherAbsent, other"),
        PRODUCT("product", "product", "<Other,OtherAbsent> ", "Iterable",
                "TypeDescriptor otherElement, TypeDescriptor otherAbsent, Iterable<? extends Other,? extends OtherAbsent> other",
                DUAL_TYPES + ITERABLE, "otherElement, otherAbsent, other"),
        FLAT_MAP("flatMap", "flatMap", "<Result,OtherAbsent> ", "Iterable",
                "TypeDescriptor result, TypeDescriptor otherAbsent, Callable<? extends Iterable<? extends Result,? extends OtherAbsent>> collecting",
                DUAL_TYPES + CALLABLE, "result, otherAbsent, collecting"),
        CYCLED("cycled", "getCycled", "", "Iterable<? extends Element,?>", "", "", "");

        final String source;
        final String member;
        final String generic;
        final String result;
        final String declarations;
        final String arguments;
        final String values;

        Operation(String source, String member, String generic, String result, String declarations, String arguments, String values) {
            this.source = source;
            this.member = member;
            this.generic = generic;
            this.result = result;
            this.declarations = declarations;
            this.arguments = arguments;
            this.values = values;
        }

        Slot slot(String owner) { return new Slot(owner, member, "(" + arguments + ")" + ITERABLE); }
        Slot body() { return new Slot(OWNER, "$" + source + "$nested$", "(" + ITERABLE + DUAL_TYPES + arguments + ")" + ITERABLE); }
        Slot checked() { return new Slot(OWNER, "$" + source + "$nestedChecked$", body().descriptor()); }
    }

    static final Slot EXPAND_SLOT = new Slot(EXPAND, "expand", "(" + TYPE + DUAL_TYPES + ITERABLE + ")" + ITERABLE);
    static final Slot CONTAINS = new Slot(OWNER, "contains", "(" + OBJECT + ")Z");
    static final Slot CHECKED_CONTAINS = new Slot(OWNER, "$contains$nestedChecked$", "(" + ITERABLE + TYPE + OBJECT + ")Z");
    static final Slot CHAINED_CTOR = new Slot(CHAINED, "<init>", "(" + DUAL_TYPES + ITERABLE + ITERABLE + ")V");
    private static final Slot CONTAINS_BODY = new Slot(OWNER, "$contains$nested$", "(" + ITERABLE + OBJECT + ")Z");
    private static final Slot ACCESS = new Slot(COMPANION, ACCESSOR, "()Lceylon/language/Iterable$impl;");
    private static final List<List<Integer>> NATIVE_LOCATIONS = List.of(List.of(2897, 3024, 2908, 2924),
            List.of(3180, 3290, 3191, 3206), List.of(1136, 1261, 1172, 1193));
    private final List<String> rows = new ArrayList<>();
    private final List<Slot> forwards = new ArrayList<>();
    private final EnumMap<Operation, Tree.Declaration> sites = new EnumMap<>(Operation.class);
    private final StringBuilder companion = new StringBuilder();
    private Tree.Declaration contains;
    private String tuple;

    static IterableNestedProduct emit(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            CheckedRuntimeAllocation.SourceUnit companionSource, Map<String, String> generated, NativeSourceInventory inventory,
            List<byte[]> inputs, TypeDeclaration iterable) throws IOException {
        var product = new IterableNestedProduct();
        var defaults = new StringBuilder();
        var objects = new StringBuilder();
        var expander = declaration(allocation, "expand");
        var chained = declaration(allocation, "ChainedIterator");
        product.emitExpand(allocation, expander);
        product.emitChained(allocation, chained);
        for (var op : Operation.values()) {
            var syntax = (Tree.Declaration) allocation.graph().sites(iterable.getDirectMember(op.source, null, false)).stream()
                    .filter(site -> site.executable()).findFirst().orElseThrow().syntax();
            product.sites.put(op, syntax);
            product.emitOperation(allocation, source, companionSource, op, syntax, defaults, objects);
        }
        product.contains = (Tree.Declaration) allocation.graph()
                .sites(iterable.getDirectMember("contains", null, false)).stream().filter(site -> site.executable())
                .findFirst().orElseThrow().syntax();
        product.emitContains(allocation, source, product.contains, defaults, objects);
        generated.compute(source.path(), (path, java) -> AppliedInterfaceGraph.replace(java,
                "}\n\nfinal class Iterable$SizePredicate", defaults + "}\n\nfinal class Iterable$SizePredicate") + "\n" + objects);
        var names = List.of("Array", "String", "Tuple");
        for (int i = 0; i < names.size(); i++) {
            var name = names.get(i);
            var nativeMembers = product.nativeMembers(allocation, inventory, inputs.get(i), name, NATIVE_LOCATIONS.get(i));
            if (name.equals("Tuple")) product.tuple = nativeMembers;
            else generated.compute("ceylon/language/" + name + ".java", (path, java) -> IterableViewProduct.append(java, nativeMembers));
        }
        return product;
    }

    private static Tree.Declaration declaration(CheckedRuntimeAllocation allocation, String name) {
        return allocation.graph().unit("language/src/ceylon/language/" + name + ".ceylon").unit().compilationUnit()
                .getDeclarations().getFirst();
    }

    private void emitOperation(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            CheckedRuntimeAllocation.SourceUnit companionSource, Operation op, Tree.Declaration syntax,
            StringBuilder defaults, StringBuilder objects) {
        var model = op.slot(OWNER);
        checked(allocation, source, syntax, model);
        derived(allocation, source, syntax, op.body());
        derived(allocation, source, syntax, op.checked());
        var delegate = op.slot(COMPANION);
        derived(allocation, companionSource, syntax, delegate);
        allocation.requireSourceCall(companionSource, delegate, op.body(), source.path(), Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(model, op.body(), Opcode.INVOKESTATIC);
        var values = op.values.isEmpty() ? "" : ", " + op.values;
        var declarations = op.declarations.isEmpty() ? "" : ", " + op.declarations;
        defaults.append("    default ").append(op.generic).append(op.result).append(' ').append(op.member).append('(')
                .append(op.declarations).append(") { return ").append(op.body().member()).append("(this, ")
                .append(op == Operation.FLAT_MAP ? "null" : "$viewElementType$()")
                .append(", $viewAbsentType$()").append(values).append("); }\n");
        defaults.append("    static <Element> ").append(op.result).append(' ').append(op.body().member())
                .append("(Iterable<Element,?> receiver, TypeDescriptor element, TypeDescriptor absent")
                .append(declarations.replace("? extends Other,? extends OtherAbsent", "?,?")
                        .replace("? extends Result,? extends OtherAbsent", "?,?")).append(") {\n");
        defaults.append(switch (op) {
            case PRODUCT -> CheckedNestedIterableBody.nested(allocation, source, syntax, op.body(), false, objects,
                    clause -> clause(allocation, syntax, clause));
            case FLAT_MAP -> CheckedNestedIterableBody.flatMap(allocation, source, syntax, op.body());
            case CHAIN -> CheckedNestedIterableBody.chain(allocation, source, syntax, op.body(), objects);
            case CYCLED -> CheckedNestedIterableBody.cycled(allocation, source, syntax, op.body(), objects);
        });
        defaults.append("    }\n");
        defaults.append("    static <Element,Absent").append(op == Operation.FLAT_MAP ? ",Result,OtherAbsent" :
                op == Operation.CYCLED ? "" : ",Other,OtherAbsent").append("> ").append(op.result).append(' ')
                .append(op.checked().member()).append("(Iterable<Element,Absent> receiver, TypeDescriptor element, TypeDescriptor absent")
                .append(declarations).append(") { return Iterable$ViewBinding.call(receiver, element, absent, () -> receiver.")
                .append(op.member).append('(').append(op.values).append(")); }\n");
        companion.append("    public ").append(op.generic).append(op.result).append(' ').append(op.member).append('(')
                .append(op.declarations).append(") { return Iterable.").append(op.body().member())
                .append("($this, $reifiedElement, $reifiedAbsent").append(values).append("); }\n");
    }

    private void emitExpand(CheckedRuntimeAllocation allocation, Tree.Declaration syntax) throws IOException {
        var source = allocation.reserveDerivedSource(syntax.getDeclarationModel(), EXPAND);
        checked(allocation, source, syntax, EXPAND_SLOT);
        var objects = new StringBuilder();
        var body = CheckedNestedIterableBody.nested(allocation, source, syntax, EXPAND_SLOT, true, objects,
                clause -> clause(allocation, syntax, clause));
        allocation.define(source, """
                package ceylon.language;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
                public final class expand_ {
                    private expand_() {}
                    public static Iterable expand(TypeDescriptor element, TypeDescriptor outerAbsent, TypeDescriptor innerAbsent, Iterable<?,?> receiver) {
                """ + body + "    }\n}\n" + objects);
    }

    private void emitChained(CheckedRuntimeAllocation allocation, Tree.Declaration syntax) throws IOException {
        var source = allocation.reserveDerivedSource(syntax.getDeclarationModel(), CHAINED);
        checked(allocation, source, syntax, CHAINED_CTOR);
        allocation.define(source, CheckedNestedIterableBody.chained(allocation, source, syntax));
    }

    private void emitContains(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            Tree.Declaration syntax, StringBuilder output, StringBuilder objects) {
        checked(allocation, source, syntax, CONTAINS);
        derived(allocation, source, syntax, CONTAINS_BODY);
        derived(allocation, source, syntax, CHECKED_CONTAINS);
        allocation.checkDerivedInvocation(CONTAINS, CONTAINS_BODY, Opcode.INVOKESTATIC);
        output.append(CheckedNestedIterableBody.contains(allocation, source, syntax, CONTAINS_BODY, objects));
    }

    private String nativeMembers(CheckedRuntimeAllocation allocation, NativeSourceInventory inventory, byte[] raw,
            String owner, List<Integer> locations) throws IOException {
        var provider = inventory.requireEntry(NATIVE + owner + ".java");
        var name = "ceylon.language." + owner;
        var source = new String(raw, java.nio.charset.StandardCharsets.UTF_8).lines().toList();
        var model = (TypeDeclaration) declaration(allocation, owner).getDeclarationModel();
        var members = new StringBuilder();
        for (var op : Operation.values()) {
            int found = locations.get(op.ordinal());
            if (!source.get(found - 1).strip().startsWith("return " + ACCESSOR + "()." + op.member + "("))
                throw new IOException("Missing original " + owner + " " + op.member);
            int start = found - 1;
            while (start > found - 9 && !source.get(start).strip().equals("@Override @Ignore")) start--;
            if (!source.get(start).strip().equals("@Override @Ignore") || !source.get(found).equals("    }"))
                throw new IOException("Incomplete native forwarder " + owner + " " + op.member);
            var slot = op.slot(name);
            nativeSlot(allocation, model, sites.get(op), provider, raw, slot, start + 1, found + 1);
            allocation.checkDerivedInvocation(slot, new Slot(name, ACCESS.member(), ACCESS.descriptor()), Opcode.INVOKEVIRTUAL);
            allocation.checkDerivedInvocation(slot, op.slot(COMPANION), Opcode.INVOKEVIRTUAL);
            forwards.add(slot);
            members.append(String.join("\n", source.subList(start, found + 1))).append('\n');
        }
        if (owner.equals("Array")) {
            nativeSlot(allocation, model, contains, provider, raw, new Slot(name, "contains", CONTAINS.descriptor()), 1729, 1741);
            members.append(String.join("\n", source.subList(1728, 1741))).append('\n');
        }
        return members.toString();
    }

    private void nativeSlot(CheckedRuntimeAllocation allocation, TypeDeclaration model, Node syntax,
            NativeSourceInventory.Entry provider, byte[] raw, Slot slot, int from, int to) throws IOException {
        allocation.contribution(syntax, slot, "nested-native-refinement");
        allocation.requireNativeForwarder(syntax, model, slot, provider, raw, from, to);
        row("native", provider.source(), from + "-" + to, slot, provider.sha256());
    }

    private void checked(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source, Node syntax, Slot slot) {
        allocation.contribution(syntax, slot, "checked-nested-body");
        allocation.requireBody(source, syntax, slot);
        row("checked", source.path(), Integer.toString(syntax.getToken().getLine()), slot, "checked declaration and source body");
    }

    static void derived(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source, Node syntax, Slot slot) {
        allocation.contribution(syntax, slot, "checked-nested-helper");
        allocation.requireDerived(syntax, slot);
        allocation.requireSlot(source, slot);
    }

    private void clause(CheckedRuntimeAllocation allocation, Tree.Declaration root, CheckedNestedIterableBody.Clause clause) {
        var owner = allocation.graph().site(root);
        var condition = clause.expression().getTerm();
        var indexed = allocation.graph().expressionSite(condition);
        boolean implicit = indexed == null && (condition instanceof Tree.This || condition instanceof Tree.Tuple tuple
                && tuple.getSequencedArgument().getPositionalArguments().stream()
                        .map(Tree.ListedArgument.class::cast).map(Tree.ListedArgument::getExpression).map(Tree.Expression::getTerm)
                        .allMatch(term -> allocation.graph().expressionSite(term) == owner));
        if (indexed != owner && !implicit) throw new IllegalStateException(owner.location() + ": nested clause is outside the checked producer");
        var token = clause.syntax().getToken();
        var position = token.getLine() + ":" + (token.getCharPositionInLine() + 1);
        var target = clause.target() == null ? "present value" : clause.target().symbol() + clause.target().descriptor();
        row(clause.role(), owner.location().split(":", 2)[0], position, clause.consumer(),
                clause.expression().getTypeModel().asString() + " -> " + target);
    }

    private void row(String kind, String source, String position, Slot slot, String evidence) {
        rows.add(String.join("\t", kind, source, position, slot.owner(), slot.member(), slot.descriptor(), evidence) + "\n");
    }

    String tuple() { return tuple; }
    String companion(String source) { return IterableViewProduct.append(source, companion); }

    void record(Path classes) throws IOException {
        var models = new HashMap<String, ClassModel>();
        for (var op : Operation.values()) {
            var slot = op.slot(COMPANION);
            CompanionDispatchProof.verifyBound(classes, models, slot, op.member, Set.of(op.slot(OWNER).descriptor()), op.body(), 0, ITERABLE);
            IterableViewProduct.verifyBoundary(classes, models, op.checked(), op.slot(OWNER), op.arguments, ITERABLE,
                    op == Operation.CYCLED ? 0 : 3);
            row("checked-boundary", "ceylon/language/Iterable.java", Integer.toString(sites.get(op).getToken().getLine()), op.checked(), op.slot(OWNER).symbol());
        }
        for (var slot : forwards) {
            var route = new ArrayList<>(List.of("load 0", "INVOKEVIRTUAL " + slot.owner().replace('.', '/') + "." + ACCESS.member() + ACCESS.descriptor()));
            if (!slot.member().equals("getCycled")) route.addAll(List.of("load 1", "load 2", "load 3"));
            route.add("INVOKEVIRTUAL ceylon/language/Iterable$impl." + slot.member() + slot.descriptor());
            route.add("ARETURN");
            CompanionDispatchProof.verifyRoute(classes, models, slot, route);
        }
        row("checked-boundary", "ceylon/language/Iterable.java", Integer.toString(contains.getToken().getLine()), CHECKED_CONTAINS, CONTAINS.symbol());
        Files.writeString(classes.resolve(RECORD), "kind\tsource\tposition\towner\tmember\tdescriptor\tevidence\n" + String.join("", rows));
    }
}
