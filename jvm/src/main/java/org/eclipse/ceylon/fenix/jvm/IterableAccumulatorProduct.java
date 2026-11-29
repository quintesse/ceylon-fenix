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

/** Verified Iterable accumulator bodies and their native callers in the shared Iterable source. */
final class IterableAccumulatorProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-iterable-accumulators.tsv";
    private static final String OWNER = LanguageRuntime.ITERABLE;
    private static final String COMPANION = IterableCompanionProduct.OWNER;
    private static final String NATIVE = "language/runtime/ceylon/language/";
    private static final String ACCESSOR = "$ceylon$language$Iterable$impl";
    private static final String ACCESS = "()Lceylon/language/Iterable$impl;";
    private static final String JAVA_STRING = "Ljava/lang/String;";
    private static final String STRING_FACTORY = "(" + JAVA_STRING + ")Lceylon/language/String;";
    static final Slot MAX_ABSENCE = new Slot(OWNER, "$max$allowsEmpty$", "(" + ITERABLE + TYPE + ")Z");

    enum Operation {
        FOLD("fold", OBJECT, "Result", 2913, 3196, 1178, 2560),
        SCAN("scan", ITERABLE, "Iterable<? extends Result, ? extends java.lang.Object>", 3031, 3296, 1273, 2569),
        MAX("max", OBJECT, "java.lang.Object", 3005, 3274, 0, 2443);

        final String source;
        final String result;
        final String javaResult;
        final int array;
        final int string;
        final int tuple;
        final int stringStatic;

        Operation(String source, String result, String javaResult, int array, int string, int tuple, int stringStatic) {
            this.source = source;
            this.result = result;
            this.javaResult = javaResult;
            this.array = array;
            this.string = string;
            this.tuple = tuple;
            this.stringStatic = stringStatic;
        }

        String arguments() { return this == MAX ? CALLABLE : TYPE + OBJECT + CALLABLE; }
        String parameters() { return this == MAX ? "Callable<? extends Comparison> comparing"
                : "TypeDescriptor resultType, Result initial, Callable<? extends Result> accumulating"; }
        String operandNames() { return this == MAX ? "comparing" : "resultType, initial, accumulating"; }
        Slot slot(String owner) { return new Slot(owner, source, "(" + arguments() + ")" + result); }
        Slot body() { return new Slot(OWNER, "$" + source + "$accumulatorBody$", "(" + ITERABLE + TYPE + arguments() + ")" + result); }
        Slot boundary() { return new Slot(OWNER, "$" + source + "$accumulatorChecked$", "(" + ITERABLE + TYPE + TYPE + arguments() + ")" + result); }
        Slot staticString() { return new Slot(LanguageRuntime.STRING, source, "(" + (this == MAX ? JAVA_STRING + CALLABLE
                : TYPE + JAVA_STRING + OBJECT + CALLABLE) + ")" + result); }
    }

    private final Map<Operation, Tree.AnyMethod> sites = new EnumMap<>(Operation.class);
    private final List<String> rows = new ArrayList<>();
    private final List<Slot> nativeForwards = new ArrayList<>();
    private final StringBuilder bodies = new StringBuilder();
    private final StringBuilder companion = new StringBuilder();
    private final StringBuilder objects = new StringBuilder();
    private String tuple;

    static IterableAccumulatorProduct emit(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            CheckedRuntimeAllocation.SourceUnit companionSource, Map<String, String> generated, NativeSourceInventory inventory,
            List<byte[]> inputs, TypeDeclaration iterable) throws IOException {
        var product = new IterableAccumulatorProduct();
        for (var operation : Operation.values()) {
            var method = iterable.getDirectMember(operation.source, null, false);
            var origin = (Tree.AnyMethod) allocation.graph().sites(method).stream().filter(site -> site.executable())
                    .findFirst().orElseThrow().syntax();
            product.sites.put(operation, origin);
            product.body(allocation, source, companionSource, operation, origin);
        }
        generated.compute(source.path(), (path, java) -> AppliedInterfaceGraph.replace(java,
                "}\n\nfinal class Iterable$SizePredicate", product.bodies + "}\n\nfinal class Iterable$SizePredicate") + "\n" + product.objects);
        var names = List.of("Array", "String", "Tuple");
        for (int index = 0; index < names.size(); index++) {
            var name = names.get(index);
            var members = product.nativeMembers(allocation, inventory, inputs.get(index), name);
            if (name.equals("Tuple")) product.tuple = members;
            else generated.compute("ceylon/language/" + name + ".java", (path, java) -> IterableViewProduct.append(java, members));
        }
        return product;
    }

    private void body(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            CheckedRuntimeAllocation.SourceUnit companionSource, Operation op, Tree.AnyMethod syntax) {
        var slot = allocation.contribution(syntax, op.slot(OWNER), "checked-accumulator-default");
        allocation.requireBody(source, syntax, slot);
        derived(allocation, source, syntax, op.body(), "checked-receiver-explicit-accumulator");
        derived(allocation, source, syntax, op.boundary(), "checked-accumulator-boundary");
        var delegate = op.slot(COMPANION);
        derived(allocation, companionSource, syntax, delegate, "checked-accumulator-companion");
        allocation.requireSourceCall(companionSource, delegate, op.body(), source.path(), Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(slot, op.body(), Opcode.INVOKESTATIC);
        row("checked", SOURCE, position(syntax), slot, op.body().symbol());
        row("checked-boundary", SOURCE, position(syntax), op.boundary(), slot.symbol());
        var signature = (op == Operation.MAX ? "" : "<Result> ") + op.javaResult + " " + op.source + "(" + op.parameters() + ")";
        String prefix = op == Operation.FOLD ? "(Result) " : "";
        String guard = op == Operation.MAX ? "if (this instanceof Tuple) throw new UnsupportedOperationException("
                + "\"The original native Tuple.max tail dispatch is not linked\"); " : "";
        bodies.append("    default ").append(signature).append(" { ").append(guard).append("return ").append(prefix)
                .append(op.body().member()).append("(this, Iterable$ViewBinding.absence(this), ").append(op.operandNames()).append("); }\n");
        // The boundary keeps the actual receiver and callable under virtual dispatch, including compatible overrides.
        bodies.append("    static ").append(op == Operation.MAX ? "" : "<Result> ")
                .append(op == Operation.SCAN ? "Iterable" : "java.lang.Object").append(' ').append(op.boundary().member())
                .append("(Iterable<?,?> receiver, TypeDescriptor element, TypeDescriptor absent, ").append(op.parameters())
                .append(") { return Iterable$ViewBinding.call(receiver, element, absent, () -> receiver.")
                .append(op.source).append('(').append(op.operandNames()).append(")); }\n");
        companion.append("    public ").append(signature).append(" { return ").append(prefix).append("Iterable.")
                .append(op.body().member()).append("($this, $reifiedAbsent, ").append(op.operandNames()).append("); }\n");
        if (op == Operation.SCAN) emitScan(allocation, source, (Tree.MethodDeclaration) syntax, op);
        else emitTerminal(allocation, source, (Tree.MethodDefinition) syntax, op);
    }

    private void emitTerminal(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            Tree.MethodDefinition syntax, Operation op) {
        var lowered = CheckedStreamBody.lowerAccumulator(SOURCE, syntax, op.body().member(), op.body().descriptor());
        var params = lowered.function().parameters();
        var signature = "static java.lang.Object " + op.body().member() + "(Iterable<?,?> $receiver, TypeDescriptor $absent, "
                + (op == Operation.FOLD ? "TypeDescriptor resultType, java.lang.Object " + params.getFirst().binding() + ", " : "")
                + "Callable<?> " + params.getLast().binding() + ")";
        bodies.append(JavaEmitter.emitCheckedDefault(lowered.function(), signature));
        for (var site : lowered.sites()) {
            if (Set.of("read", "local", "loop-binding", "initial-parameter", "callback-parameter").contains(site.kind()))
                allocation.eraseLocal(syntax, op.body(), site);
            row(site.kind(), SOURCE, position(site.syntax()), op.body(), site.declaration());
            if (!site.member().isEmpty()) {
                var target = new Slot(site.jvmOwner(), site.member(), site.descriptor());
                var opcode = switch (site.kind()) {
                    case "finished", "larger", "checked-absence" -> Opcode.INVOKESTATIC;
                    default -> Opcode.INVOKEINTERFACE;
                };
                invoke(allocation, syntax, site.syntax(), site.target(), op.body(), target, opcode);
            }
        }
        if (op == Operation.MAX) {
            derived(allocation, source, syntax, MAX_ABSENCE, "preserve-actual-max-absence");
            allocation.checkDerivedInvocation(MAX_ABSENCE, new Slot("org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType",
                    "$getType$", "()" + TYPE), Opcode.INVOKEINTERFACE);
            allocation.checkDerivedInvocation(MAX_ABSENCE, new Slot(LanguageRuntime.ITERABLE, "$allowsEmptyReduction$", "()Z"), Opcode.INVOKEINTERFACE);
            allocation.checkDerivedInvocation(MAX_ABSENCE, new Slot(LanguageRuntime.TYPE_DESCRIPTOR, "containsNull", "()Z"), Opcode.INVOKEVIRTUAL);
            bodies.append("""
                    private static boolean $max$allowsEmpty$(Iterable<?,?> receiver, TypeDescriptor checked) {
                        if (receiver instanceof org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType reified
                                && reified.$getType$() instanceof TypeDescriptor.Class actual
                                && (actual.getKlass() == Iterable.class || actual.getKlass() == ceylon.language.impl.BaseIterable.class)
                                && actual.arguments().size() == 2) {
                            return actual.arguments().getLast().containsNull();
                        }
                        if (checked == null) return receiver.$allowsEmptyReduction$();
                        try {
                            if (receiver.getClass().getMethod("$iterableAbsentType$").getDeclaringClass() != Iterable.class)
                                return receiver.$allowsEmptyReduction$();
                        } catch (NoSuchMethodException impossible) {
                            throw new java.lang.AssertionError(impossible);
                        }
                        return checked.containsNull();
                    }
                    """);
        }
    }

    private void emitScan(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            Tree.MethodDeclaration syntax, Operation op) {
        var lowered = CheckedPredicateBody.lowerScan(syntax, op.body());
        bodies.append(JavaEmitter.emitCheckedDefault(lowered.body(), "static <Element> Iterable " + op.body().member()
                + "(Iterable<Element,?> $receiver, TypeDescriptor $absence, TypeDescriptor $elementType, "
                + "java.lang.Object $initial, Callable<?> $accumulating)"));
        for (var object : lowered.objects()) {
            var anchor = IterablePredicateProduct.scopeAnchor(allocation, syntax, object.syntax());
            allocation.claimAnchoredOwner(anchor, CheckedRuntimeAllocation.Writer.SHARED, object.name(), source.path());
            derived(allocation, source, anchor, object.constructor(), "checked-scan-capture");
            row("producer", SOURCE, position(object.syntax()), object.constructor(), object.cursor() ? "cursor" : "nonempty result view");
            for (var method : object.methods()) {
                var member = IterablePredicateProduct.scopeAnchor(allocation, anchor, method.syntax());
                derived(allocation, source, member, method.slot(), "checked-scan-refinement");
                row("refinement", SOURCE, position(method.syntax()), method.slot(), "checked object member");
            }
            objects.append(JavaEmitter.emitCheckedProducer(object));
        }
        for (var call : lowered.calls()) {
            invoke(allocation, syntax, call.syntax(), call.target(), call.caller(), call.callee(), call.opcode());
            row("invoke", SOURCE, position(call.syntax()), call.caller(), call.opcode() + " " + call.callee().symbol() + call.callee().descriptor());
        }
    }

    private static void invoke(CheckedRuntimeAllocation allocation, Node root, Node site,
            org.eclipse.ceylon.model.typechecker.model.Declaration checked, Slot from, Slot target, Opcode opcode) {
        var indexed = allocation.graph().expressionSite(site);
        if (indexed != null && allocation.graph().expressions(indexed).stream().anyMatch(edge -> edge.syntax() == site && edge.target() == checked))
            allocation.contributionCall(indexed.syntax(), site, checked, from, target, opcode);
        else if (site instanceof Tree.InvocationExpression && checked != null && allocation.graph().site(root) == indexed)
            allocation.contributionCall(root, site, checked, from, target, opcode);
        else allocation.checkDerivedInvocation(from, target, opcode);
    }

    private String nativeMembers(CheckedRuntimeAllocation allocation, NativeSourceInventory inventory, byte[] raw, String owner) throws IOException {
        var provider = inventory.requireEntry(NATIVE + owner + ".java");
        var name = "ceylon.language." + owner;
        var src = new String(raw, StandardCharsets.UTF_8).lines().toList();
        var model = (TypeDeclaration) allocation.graph().unit("language/src/ceylon/language/" + owner + ".ceylon").unit()
                .compilationUnit().getDeclarations().getFirst().getDeclarationModel();
        var members = new StringBuilder();
        for (var op : Operation.values()) {
            int line = switch (owner) { case "Array" -> op.array; case "String" -> op.string; default -> op.tuple; };
            if (line == 0) continue;
            var from = op.slot(name);
            members.append(nativeSpan(allocation, provider, model, raw, src, op, from, line, false));
            allocation.checkDerivedInvocation(from, new Slot(name, ACCESSOR, ACCESS), Opcode.INVOKEVIRTUAL);
            allocation.checkDerivedInvocation(from, op.slot(COMPANION), Opcode.INVOKEVIRTUAL);
            nativeForwards.add(from);
            if (owner.equals("String")) {
                var stat = op.staticString();
                members.append(nativeSpan(allocation, provider, model, raw, src, op, stat, op.stringStatic, true));
                allocation.checkDerivedInvocation(stat, new Slot(name, "instance", STRING_FACTORY), Opcode.INVOKESTATIC);
                allocation.checkDerivedInvocation(stat, from, Opcode.INVOKEVIRTUAL);
            }
        }
        return members.toString();
    }

    private String nativeSpan(CheckedRuntimeAllocation allocation, NativeSourceInventory.Entry provider, TypeDeclaration model,
            byte[] raw, List<String> src, Operation op, Slot slot, int line, boolean staticString) throws IOException {
        var expected = staticString ? "return instance(value)." : "return " + ACCESSOR + "().";
        var annotation = staticString ? "@Ignore" : "@Override @Ignore";
        int start = line - 1;
        while (start > line - 10 && !src.get(start).strip().equals(annotation)) start--;
        if (!src.get(start).strip().equals(annotation) || !src.get(line - 1).strip().replaceFirst("^return\\s+", "return ").startsWith(expected + op.source + "(")
                || !src.get(line).equals("    }")) throw new IOException("Missing pinned accumulator forwarder " + provider.source() + ":" + line);
        var syntax = sites.get(op);
        allocation.contribution(syntax, slot, "checked-native-accumulator-forwarder");
        allocation.requireNativeForwarder(syntax, model, slot, provider, raw, start + 1, line + 1);
        row(staticString ? "native-static" : "native", provider.source(), (start + 1) + "-" + (line + 1), slot, provider.sha256());
        return String.join("\n", src.subList(start, line + 1)) + "\n";
    }

    private static void derived(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source,
            Node syntax, Slot slot, String kind) {
        allocation.contribution(syntax, slot, kind);
        allocation.requireDerived(syntax, slot);
        allocation.requireSlot(source, slot);
    }

    private static String position(Node site) {
        return site.getToken().getLine() + ":" + (site.getToken().getCharPositionInLine() + 1);
    }

    private void row(String kind, String origin, String position, Slot slot, String evidence) {
        rows.add(String.join("\t", kind, origin, position, slot.owner(), slot.member(), slot.descriptor(), evidence) + "\n");
    }

    String tuple() { return tuple; }
    String companion(String java) { return IterableViewProduct.append(java, companion); }

    void record(Path classes) throws IOException {
        var models = new HashMap<String, ClassModel>();
        for (var op : Operation.values()) {
            CompanionDispatchProof.verifyBound(classes, models, op.slot(COMPANION), op.source,
                    Set.of(op.slot(OWNER).descriptor()), op.body(), 0, ITERABLE);
            IterableViewProduct.verifyBoundary(classes, models, op.boundary(), op.slot(OWNER), op.arguments(), op.result, op == Operation.MAX ? 1 : 3);
            var string = op.slot(LanguageRuntime.STRING);
            var route = new ArrayList<>(List.of(op == Operation.MAX ? "load 0" : "load 1",
                    "INVOKESTATIC ceylon/language/String.instance" + STRING_FACTORY));
            route.addAll(op == Operation.MAX ? List.of("load 1") : List.of("load 0", "load 2", "load 3"));
            route.add("INVOKEVIRTUAL ceylon/language/String." + string.member() + string.descriptor());
            route.add("ARETURN");
            CompanionDispatchProof.verifyRoute(classes, models, op.staticString(), route);
        }
        for (var slot : nativeForwards) {
            var route = new ArrayList<>(List.of("load 0", "INVOKEVIRTUAL " + slot.owner().replace('.', '/') + "." + ACCESSOR + ACCESS,
                    "load 1"));
            if (!slot.member().equals("max")) route.addAll(List.of("load 2", "load 3"));
            route.add("INVOKEVIRTUAL ceylon/language/Iterable$impl." + slot.member() + slot.descriptor());
            route.add("ARETURN");
            CompanionDispatchProof.verifyRoute(classes, models, slot, route);
        }
        Files.writeString(classes.resolve(RECORD), "kind\tsource\tposition\towner\tmember\tdescriptor\tevidence\n" + String.join("", rows));
    }
}
