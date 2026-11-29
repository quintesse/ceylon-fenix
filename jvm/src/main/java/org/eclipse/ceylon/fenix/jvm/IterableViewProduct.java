package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.constantpool.MethodHandleEntry;
import java.lang.classfile.instruction.InvokeDynamicInstruction;
import java.lang.invoke.MethodHandleInfo;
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
import org.eclipse.ceylon.fenix.jvm.ScalarIr.Kind;
import org.eclipse.ceylon.fenix.jvm.ScalarIr.Parameter;
import org.eclipse.ceylon.fenix.jvm.ScalarIr.Reference;

final class IterableViewProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-iterable-views.tsv";
    static final Slot OMITTED = new Slot(LanguageRuntime.ITERABLE, "$interpose$viewDefaultChecked$",
            "(" + ITERABLE + TYPE + TYPE + TYPE + OBJECT + ")" + ITERABLE);
    private static final String OWNER = LanguageRuntime.ITERABLE;
    private static final String COMPANION = IterableCompanionProduct.OWNER;
    private static final String BINDING = "ceylon.language.Iterable$ViewBinding";
    private static final String SCOPE_CALLABLE = "Ljava/lang/ScopedValue$CallableOp;";
    private static final Reference DESCRIPTOR = new Reference(LanguageRuntime.TYPE_DESCRIPTOR);
    static final Parameter OTHER_TYPE = new Parameter(DESCRIPTOR, "$otherType");
    private static final Parameter STEP = new Parameter(Kind.INTEGER, "$step");
    private static final Parameter OTHER = new Parameter(Kind.ERASED, "$other");

    enum Operation {
        FIRST("first", "getFirst", "", OBJECT, "Element", List.of()),
        LAST("last", "getLast", "", OBJECT, "Element", List.of()),
        BY("by", "by", "J", ITERABLE, "Iterable<? extends Element,?>", List.of(STEP)),
        INDEXED("indexed", "getIndexed", "", ITERABLE, "Iterable<? extends Entry<? extends Integer,? extends Element>,? extends Absent>", List.of()),
        PAIRED("paired", "getPaired", "", ITERABLE, "Iterable<? extends Sequence<? extends Element>,? extends Null>", List.of()),
        INTERPOSE("interpose", "interpose", TYPE + OBJECT + "J", ITERABLE, "Iterable<java.lang.Object,? extends Absent>", List.of(OTHER, STEP));

        final String source;
        final String member;
        final String arguments;
        final String result;
        final String javaResult;
        private final List<Parameter> parameters;

        Operation(String source, String member, String arguments, String result, String javaResult, List<Parameter> parameters) {
            this.source = source;
            this.member = member;
            this.arguments = arguments;
            this.result = result;
            this.javaResult = javaResult;
            this.parameters = parameters;
        }
        Slot slot(String owner) { return new Slot(owner, member, "(" + arguments + ")" + result); }
        Slot body() { return new Slot(OWNER, "$" + source + "$view$", "(" + ITERABLE + TYPE + TYPE + arguments + ")" + result); }
        Slot checked() { return new Slot(OWNER, "$" + source + "$viewChecked$", body().descriptor()); }
        List<Parameter> parameters() { return parameters; }
        Kind resultKind() { return result.equals(OBJECT) ? Kind.ERASED : new Reference(OWNER); }
        boolean isView() { return !result.equals(OBJECT); }
    }

    private final EnumMap<Operation, Tree.Declaration> sites = new EnumMap<>(Operation.class);
    private final ArrayList<String> rows = new ArrayList<>();
    private String companion;
    private String interposedOwner;
    private NativeIterableViews natives;

    static IterableViewProduct emit(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            CheckedRuntimeAllocation.SourceUnit companionSource, Map<String, String> generated, NativeSourceInventory inventory,
            List<byte[]> inputs, TypeDeclaration iterable) throws IOException {
        var product = new IterableViewProduct();
        var declarations = new StringBuilder(SUPPORT);
        var companionMembers = new StringBuilder();
        var objects = new StringBuilder(BINDING_SOURCE);
        allocation.claimAnchoredOwner(allocation.graph().root(iterable).syntax(), CheckedRuntimeAllocation.Writer.SHARED, BINDING, source.path());
        allocation.claimAnchoredOwner(allocation.graph().root(iterable).syntax(), CheckedRuntimeAllocation.Writer.SHARED, BINDING + "$Evidence", source.path());
        for (var op : Operation.values())
            product.emitBody(allocation, source, companionSource, iterable, op, declarations, companionMembers, objects);
        product.emitDefault(allocation, source, companionSource, declarations, companionMembers);
        product.companion = companionMembers.toString();
        generated.compute(source.path(), (path, java) -> AppliedInterfaceGraph.replace(
                AppliedInterfaceGraph.replace(java, "throw new IllegalArgumentException(\"The selected reducer requires receiver absence evidence\");",
                        "var absence = Iterable$ViewBinding.absence(this);\n        if (absence != null) return absence;\n        "
                                + "throw new IllegalArgumentException(\"The selected reducer requires receiver absence evidence\");"),
                "}\n\nfinal class Iterable$SizePredicate", declarations + "}\n\nfinal class Iterable$SizePredicate") + "\n" + objects);
        product.natives = NativeIterableViews.emit(allocation, generated, inventory, inputs, product.sites);
        generated.compute("org/eclipse/ceylon/fenix/runtime/SequenceSpans.java", (path, java) ->
                AppliedInterfaceGraph.replace(java, "    Element getLast();", "    Element getFirst();\n    Element getLast();"));
        generated.compute("ceylon/language/impl/BaseIterable.java", (path, java) -> {
            var header = "    public Iterable<Element, ?> by(long step) {";
            int start = java.indexOf(header);
            int end = java.indexOf("    public <Default>", start);
            if (start < 0 || end < 0) throw new IllegalStateException("Missing selected BaseIterable stride");
            return java.substring(0, start) + "    @SuppressWarnings(\"unchecked\")\n" + header + "\n"
                    + "        return (Iterable<Element, ?>) Iterable.super.by(step);\n    }\n\n" + java.substring(end);
        });
        allocation.checkDerivedInvocation(new Slot("ceylon.language.impl.BaseIterable", "by", "(J)" + ITERABLE),
                Operation.BY.slot(OWNER), Opcode.INVOKESPECIAL);
        return product;
    }

    private void emitBody(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            CheckedRuntimeAllocation.SourceUnit companionSource, TypeDeclaration iterable, Operation op, StringBuilder defaults,
            StringBuilder companionOutput, StringBuilder objects) {
        var syntax = (Tree.Declaration) allocation.graph().sites(iterable.getDirectMember(op.source, null, false)).stream()
                .filter(site -> site.executable()).findFirst().orElseThrow().syntax();
        sites.put(op, syntax);
        var publicSlot = op.slot(OWNER);
        var body = op.body();
        var helper = op.checked();
        var companionSlot = op.slot(COMPANION);
        allocation.contribution(syntax, publicSlot, "checked-iterable-view");
        allocation.requireBody(source, syntax, publicSlot);
        derived(allocation, source, syntax, body, "derived-checked-view-body");
        derived(allocation, source, syntax, helper, "derived-verified-view-boundary");
        if (op.isView()) {
            derived(allocation, companionSource, syntax, companionSlot, "derived-view-companion");
            allocation.requireSourceCall(companionSource, companionSlot, body, source.path(), Opcode.INVOKESTATIC);
        }
        allocation.checkDerivedInvocation(publicSlot, body, Opcode.INVOKESTATIC);

        var lowered = CheckedPredicateBody.lowerView(syntax, body, op);
        var declarations = switch (op) {
            case INTERPOSE -> "TypeDescriptor $otherType, Other $other, long $step";
            case BY -> "long $step";
            default -> "";
        };
        var params = declarations.isEmpty() ? "" : ", " + declarations;
        var generic = op == Operation.INTERPOSE ? "<Other> " : "";
        var rest = op == Operation.BY ? ", $step" : op == Operation.INTERPOSE ? ", $otherType, $other, $step" : "";
        var demand = !op.isView() ? "null, null" : "$viewElementType$(), " + (op == Operation.PAIRED ? "null" : "$viewAbsentType$()");
        defaults.append("    @SuppressWarnings(\"unchecked\") default ").append(generic).append(op.javaResult).append(' ')
                .append(op.member).append('(').append(declarations).append(") { ");
        if (op == Operation.BY || op == Operation.INTERPOSE)
            defaults.append("if ($step <= ").append(op == Operation.BY ? "1" : "0").append("L) return (").append(op.javaResult)
                    .append(") ").append(body.member()).append("(this, null, null").append(rest).append("); ");
        defaults.append("return (").append(op.javaResult).append(") ")
                .append(body.member()).append("(this, ").append(demand).append(rest).append("); }\n");
        defaults.append(JavaEmitter.emitCheckedDefault(lowered.body(), "static <Element> " + (op.isView() ? "Iterable" : "java.lang.Object")
                + " " + body.member() + "(Iterable<Element,?> $receiver, TypeDescriptor $elementType, TypeDescriptor $absence"
                + params.replace("Other $other", "java.lang.Object $other") + ")"));
        defaults.append("    static <Element,Absent").append(op == Operation.INTERPOSE ? ",Other" : "").append("> ")
                .append(op.javaResult).append(' ').append(helper.member())
                .append("(Iterable<Element,Absent> receiver, TypeDescriptor element, TypeDescriptor absent").append(params)
                .append(") { return Iterable$ViewBinding.call(receiver, element, absent, () -> receiver.")
                .append(op.member).append('(').append(rest.isEmpty() ? "" : rest.substring(2)).append(")); }\n");
        if (op.isView())
            companionOutput.append("    @SuppressWarnings(\"unchecked\") public ").append(generic).append(op.javaResult).append(' ').append(op.member)
                    .append('(').append(declarations).append(") { return Iterable.").append(body.member())
                    .append("($this, $reifiedElement, $reifiedAbsent").append(rest).append("); }\n");
        row("checked-body", syntax, body, publicSlot.symbol());
        row("checked-boundary", syntax, helper, publicSlot.symbol());
        for (var object : lowered.objects()) {
            if (op == Operation.INTERPOSE && !object.cursor()) interposedOwner = object.name();
            var anchor = anchor(allocation, syntax, object.syntax());
            allocation.claimAnchoredOwner(anchor, CheckedRuntimeAllocation.Writer.SHARED, object.name(), source.path());
            derived(allocation, source, anchor, object.constructor(), "derived-capture-constructor");
            for (var implemented : object.methods())
                derived(allocation, source, anchor(allocation, anchor, implemented.syntax()), implemented.slot(), "derived-checked-view-method");
            row("producer", anchor, new Slot(object.name(), "<type>", ""), object.cursor() ? "cursor" : "view");
            objects.append(JavaEmitter.emitCheckedProducer(object));
        }
        for (var invoke : lowered.calls()) {
            var indexed = allocation.graph().expressionSite(invoke.syntax());
            if (indexed != null && allocation.graph().expressions(indexed).stream()
                    .anyMatch(edge -> edge.syntax() == invoke.syntax() && edge.target() == invoke.target()))
                allocation.contributionCall(indexed.syntax(), invoke.syntax(), invoke.target(), invoke.caller(), invoke.callee(), invoke.opcode());
            else allocation.checkDerivedInvocation(invoke.caller(), invoke.callee(), invoke.opcode());
            row("invoke", invoke.syntax(), invoke.caller(), invoke.opcode() + " " + invoke.callee().symbol() + invoke.callee().descriptor());
        }
    }

    private void emitDefault(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            CheckedRuntimeAllocation.SourceUnit companionSource, StringBuilder defaults, StringBuilder companionOutput) {
        var syntax = (Tree.MethodDefinition) sites.get(Operation.INTERPOSE);
        var parameter = (Tree.ValueParameterDeclaration) syntax.getParameterLists().getFirst().getParameters().getLast();
        var expression = parameter.getTypedDeclaration();
        if (!(expression instanceof Tree.AttributeDeclaration value) || value.getSpecifierOrInitializerExpression() == null
                || !(value.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.NaturalLiteral step))
            throw new IllegalStateException("Expected the checked interpose step default");
        long defaultStep = Long.parseLong(step.getText());
        var memberType = "(" + TYPE + OBJECT + ")";
        var supplier = new Slot(OWNER, "interpose$step", memberType + "J");
        var omitted = new Slot(OWNER, "interpose", memberType + ITERABLE);
        derived(allocation, source, syntax, OMITTED, "derived-verified-omitted-interpose-boundary");
        for (var slot : List.of(supplier, omitted)) {
            derived(allocation, source, syntax, slot, "derived-checked-interpose-default");
            derived(allocation, companionSource, syntax, new Slot(COMPANION, slot.member(), slot.descriptor()), "derived-interpose-companion-default");
        }
        for (var output : List.of(defaults, companionOutput)) {
            var modifier = output == defaults ? "default" : "public";
            output.append("    ").append(modifier).append(" <Other> long interpose$step(TypeDescriptor otherType, Other element) { return ")
                    .append(defaultStep).append("L; }\n");
            output.append("    ").append(modifier).append(" <Other> Iterable<java.lang.Object,? extends Absent> interpose(TypeDescriptor otherType, Other element) ")
                    .append("{ return interpose(otherType, element, interpose$step(otherType, element)); }\n");
        }
        defaults.append("""
                    static <Element,Absent,Other> Iterable<java.lang.Object,? extends Absent> $interpose$viewDefaultChecked$(
                            Iterable<Element,Absent> receiver, TypeDescriptor element, TypeDescriptor absent,
                            TypeDescriptor otherType, Other other) {
                        return Iterable$ViewBinding.call(receiver, element, absent, () -> receiver.interpose(otherType, other));
                    }
                """);
        row("checked-default", step, supplier, step.getText());
        row("checked-boundary", step, OMITTED, omitted.symbol());
    }

    private static void derived(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source, Node syntax, Slot slot, String kind) {
        allocation.contribution(syntax, slot, kind);
        allocation.requireDerived(syntax, slot);
        allocation.requireSlot(source, slot);
    }

    private static Node anchor(CheckedRuntimeAllocation allocation, Node parent, Node syntax) {
        return IterablePredicateProduct.scopeAnchor(allocation, parent, syntax);
    }

    private void row(String kind, Node origin, Slot slot, String evidence) {
        rows.add(String.join("\t", kind, SOURCE, origin.getToken().getLine() + "", slot.owner(), slot.member(), slot.descriptor(), evidence) + "\n");
    }

    String companion(String source) { return append(source, companion); }
    String tuple() { return natives.tuple(); }
    static String append(String java, CharSequence members) {
        return java.substring(0, java.lastIndexOf('}')) + "\n" + members + "}\n";
    }

    void record(Path classes) throws IOException {
        var models = new HashMap<String, ClassModel>();
        for (var op : Operation.values()) {
            var target = op.slot(OWNER);
            if (op.isView()) CompanionDispatchProof.verifyBound(classes, models, op.slot(COMPANION), op.member,
                    Set.of(target.descriptor()), op.body(), 0, ITERABLE);
            verifyBoundary(classes, models, op.checked(), target, op.arguments, op.result,
                    op.parameters().size() + (op == Operation.INTERPOSE ? 1 : 0));
        }
        verifyBoundary(classes, models, OMITTED, new Slot(OWNER, "interpose", "(" + TYPE + OBJECT + ")" + ITERABLE),
                TYPE + OBJECT, ITERABLE, 2);
        for (var endpoint : List.of(Operation.FIRST, Operation.LAST)) {
            var target = endpoint.checked();
            CompanionDispatchProof.verifyRoute(classes, models, endpoint.slot(interposedOwner), List.of(
                    "load 0", CompanionDispatchProof.field("GETFIELD", interposedOwner, "$receiver", ITERABLE),
                    "load 0", CompanionDispatchProof.field("GETFIELD", interposedOwner, "$elementType", TYPE),
                    "load 0", CompanionDispatchProof.field("GETFIELD", interposedOwner, "$absence", TYPE),
                    "INVOKESTATIC ceylon/language/Iterable." + target.member() + target.descriptor(), "ARETURN"));
        }
        rows.addAll(natives.verify(classes, models));
        Files.writeString(classes.resolve(RECORD), "kind\tsource\tposition\towner\tmember\tdescriptor\tevidence\n"
                + String.join("", rows), StandardCharsets.UTF_8);
    }

    static void verifyBoundary(Path classes, Map<String, ClassModel> models, Slot boundary, Slot target,
            String arguments, String result, int arity) throws IOException {
        var capture = "(" + ITERABLE + arguments + ")";
        var route = new ArrayList<>(List.of("load 0", "load 1", "load 2", "load 0"));
        for (int index = 0; index < arity; index++) route.add("load " + (3 + index));
        route.add("INVOKEDYNAMIC " + capture + SCOPE_CALLABLE);
        route.add("INVOKESTATIC ceylon/language/Iterable$ViewBinding.call(" + ITERABLE + TYPE + TYPE + SCOPE_CALLABLE + ")" + OBJECT);
        if (result.startsWith("L") && !result.equals(OBJECT))
            route.add("CHECKCAST " + result.substring(1, result.length() - 1));
        route.add("ARETURN");
        CompanionDispatchProof.verifyRoute(classes, models, boundary, route);
        var handles = CheckedOrderingRuntimeProduct.verify(classes, models, boundary).code().orElseThrow().elementStream()
                .filter(InvokeDynamicInstruction.class::isInstance).map(InvokeDynamicInstruction.class::cast)
                .flatMap(instruction -> instruction.invokedynamic().bootstrap().arguments().stream())
                .filter(MethodHandleEntry.class::isInstance).map(MethodHandleEntry.class::cast)
                .filter(handle -> handle.kind() == MethodHandleInfo.REF_invokeStatic).map(MethodHandleEntry::reference)
                .filter(ref -> ref.owner().asInternalName().equals("ceylon/language/Iterable") && ref.type().equalsString(capture + result))
                .toList();
        if (handles.size() != 1) throw new IOException("Missing checked Iterable view dispatch " + boundary.symbol());
        var virtual = new ArrayList<String>();
        for (int index = 0; index <= arity; index++) virtual.add("load " + index);
        virtual.add("INVOKEINTERFACE ceylon/language/Iterable." + target.member() + target.descriptor());
        virtual.add("ARETURN");
        CompanionDispatchProof.verifyRoute(classes, models, new Slot(OWNER, handles.getFirst().name().stringValue(), capture + result), virtual);
    }

    private static final String SUPPORT = """
                private TypeDescriptor $viewElementType$() {
                    if (this instanceof org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType reified) {
                        var type = reified.$getType$();
                        if (type instanceof TypeDescriptor.Class && type.arguments().size() == 2
                                && (type.getKlass() == Iterable.class || type.getKlass() == ceylon.language.impl.BaseIterable.class))
                            return type.arguments().getFirst();
                    }
                    return Iterable$ViewBinding.element(this);
                }

                default TypeDescriptor $viewAbsentType$() {
                    return $iterableAbsentType$();
                }

                static <E> java.lang.String $sourceViewString$(TypeDescriptor element, Iterable<E,?> source) {
                    try {
                        if (source.getClass().getMethod("toString").getDeclaringClass() != java.lang.Object.class)
                            return source.toString();
                    } catch (NoSuchMethodException impossible) {
                        throw new java.lang.AssertionError(impossible);
                    }
                    return $predicateString$(element, source);
                }
            """;
    private static final String BINDING_SOURCE = """
            final class Iterable$ViewBinding {
                private record Evidence(Iterable<?,?> receiver, TypeDescriptor element, TypeDescriptor absence) {}
                private static final ScopedValue<Evidence> ACTIVE = ScopedValue.newInstance();

                static <Result> Result call(Iterable<?,?> receiver, TypeDescriptor element, TypeDescriptor absence,
                        ScopedValue.CallableOp<Result,RuntimeException> operation) {
                    return ScopedValue.where(ACTIVE, new Evidence(receiver, element, absence)).call(operation);
                }

                static TypeDescriptor element(Iterable<?,?> receiver) {
                    if (ACTIVE.isBound() && ACTIVE.get().receiver() == receiver) return ACTIVE.get().element();
                    throw new IllegalArgumentException("The checked view requires receiver element evidence");
                }

                static TypeDescriptor absence(Iterable<?,?> receiver) {
                    return ACTIVE.isBound() && ACTIVE.get().receiver() == receiver ? ACTIVE.get().absence() : null;
                }
            }
            """;
}
