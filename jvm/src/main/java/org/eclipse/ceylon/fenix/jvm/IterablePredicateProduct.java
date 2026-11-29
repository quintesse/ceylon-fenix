package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.constantpool.MethodHandleEntry;
import java.lang.classfile.instruction.InvokeDynamicInstruction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CheckedPredicateBody.*;

/** Adds checked producer bodies and the pinned concrete routes to the established Iterable companion. */
final class IterablePredicateProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-iterable-predicate-streams.tsv";
    private static final String SOURCE = "language/runtime/ceylon/language/";
    private static final String ACCESSOR = "$ceylon$language$Iterable$impl";
    private static final String ITERABLE_OWNER = LanguageRuntime.ITERABLE;
    private static final String COMPANION = IterableCompanionProduct.OWNER;
    private static final String ARRAY = "ceylon.language.Array";
    private static final String ARRAY_ITERABLE = ARRAY + "$1";
    private static final String ARRAY_CURSOR = ARRAY_ITERABLE + "$1";
    private static final String PREDICATE_BINDING = "ceylon.language.Iterable$PredicateBinding";
    private static final String SCOPE_CALLABLE = "Ljava/lang/ScopedValue$CallableOp;";
    private static final Slot CHECKED_CALL = new Slot(PREDICATE_BINDING, "call", "(" + ITERABLE + TYPE + CALLABLE + SCOPE_CALLABLE + ")" + OBJECT);
    private static final Slot RENDER = new Slot(ITERABLE_OWNER, "$predicateString$", "(" + TYPE + ITERABLE + ")Ljava/lang/String;");

    enum Operation {
        FILTER("filter", ITERABLE), SELECT("select", SEQUENTIAL), SKIP("skipWhile", ITERABLE), TAKE("takeWhile", ITERABLE);

        final String method;
        final String result;
        final String descriptor;

        Operation(String method, String result) {
            this.method = method;
            this.result = result;
            descriptor = "(" + CALLABLE + ")" + result;
        }
        Slot slot(String owner) { return new Slot(owner, method, descriptor); }
        Slot body() { return new Slot(ITERABLE_OWNER, "$" + method + "$body$", "(" + ITERABLE + TYPE + CALLABLE + ")" + result); }
        Slot checked() { return new Slot(ITERABLE_OWNER, "$" + method + "$checked$", body().descriptor()); }
        String javaResult() { return this == SELECT ? "Sequential<? extends Element>" : "Iterable<? extends Element,? extends Null>"; }
    }

    private final EnumMap<Operation, Tree.MethodDeclaration> sites = new EnumMap<>(Operation.class);
    private final ArrayList<String> rows = new ArrayList<>();
    private final StringBuilder companionJava = new StringBuilder();
    private Tree.AttributeDeclaration renderOrigin;
    private String tuple;

    static IterablePredicateProduct emit(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit iterableSource,
            CheckedRuntimeAllocation.SourceUnit companionSource, Map<String, String> generated, NativeSourceInventory inventory,
            List<byte[]> natives, TypeDeclaration iterable) throws IOException {
        var product = new IterablePredicateProduct();
        var root = allocation.graph().root(iterable).syntax();
        allocation.claimAnchoredOwner(root, CheckedRuntimeAllocation.Writer.SHARED, PREDICATE_BINDING, iterableSource.path());
        var defaults = new StringBuilder(REIFICATION);
        defaults.append(product.render(allocation, iterableSource, iterable));
        var objects = new StringBuilder();
        for (var operation : Operation.values()) product.body(allocation, iterableSource, companionSource, defaults, objects, iterable, operation);
        generated.compute(iterableSource.path(), (path, java) -> AppliedInterfaceGraph.replace(java,
                "}\n\nfinal class Iterable$SizePredicate", defaults + "}\n\nfinal class Iterable$SizePredicate") + "\n" + objects + BINDING);
        product.nativeOwners(allocation, generated, inventory, natives);
        return product;
    }

    private void body(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit iterableSource,
            CheckedRuntimeAllocation.SourceUnit companionSource, StringBuilder defaults, StringBuilder objects,
            TypeDeclaration iterable, Operation operation) {
        var declaration = iterable.getDirectMember(operation.method, null, false);
        var syntax = (Tree.MethodDeclaration) allocation.graph().sites(declaration).stream()
                .filter(site -> site.syntax() instanceof Tree.MethodDeclaration && site.executable()).findFirst().orElseThrow().syntax();
        sites.put(operation, syntax);
        var publicSlot = operation.slot(ITERABLE_OWNER);
        var bodySlot = operation.body();
        var companionSlot = operation.slot(COMPANION);
        allocation.contribution(syntax, publicSlot, "checked-predicate-default");
        allocation.requireBody(iterableSource, syntax, publicSlot);
        allocation.contribution(syntax, bodySlot, "derived-receiver-explicit-body");
        allocation.requireDerived(syntax, bodySlot);
        allocation.requireSlot(iterableSource, bodySlot);
        allocation.contribution(syntax, companionSlot, "derived-iterable-companion-method");
        allocation.requireDerived(syntax, companionSlot);
        allocation.requireSlot(companionSource, companionSlot);
        allocation.requireSourceCall(companionSource, companionSlot, bodySlot, iterableSource.path(), Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(publicSlot, bodySlot, Opcode.INVOKESTATIC);
        var checkedSlot = operation.checked();
        allocation.contribution(syntax, checkedSlot, "derived-checked-predicate-boundary");
        allocation.requireDerived(syntax, checkedSlot);
        allocation.requireSlot(iterableSource, checkedSlot);
        allocation.checkDerivedInvocation(checkedSlot, CHECKED_CALL, Opcode.INVOKESTATIC);

        var lowered = CheckedPredicateBody.lower(syntax, bodySlot);
        var reified = operation == Operation.SELECT ? "null" : "$predicateElementType$($predicate)";
        defaults.append("    default ").append(operation.javaResult()).append(' ').append(operation.method)
                .append("(Callable<? extends Boolean> $predicate) { return ").append(bodySlot.member())
                .append("(this, ").append(reified).append(", $predicate); }\n");
        defaults.append(JavaEmitter.emitCheckedDefault(lowered.body(),
                "static <Element> " + operation.javaResult() + " " + bodySlot.member()
                        + "(Iterable<Element,?> $receiver, TypeDescriptor $elementType, Callable<? extends Boolean> $predicate)"));
        defaults.append("    static <Element> ").append(operation.javaResult()).append(' ').append(checkedSlot.member())
                .append("(Iterable<Element,?> receiver, TypeDescriptor element, Callable<? extends Boolean> predicate) {\n")
                .append("        return Iterable$PredicateBinding.call(receiver, element, predicate, () -> receiver.")
                .append(operation.method).append("(predicate));\n    }\n");
        companionJava.append("    public ").append(operation.javaResult()).append(' ').append(operation.method)
                .append("(Callable<? extends Boolean> $predicate) { return Iterable.").append(bodySlot.member())
                .append("($this, $reifiedElement, $predicate); }\n");
        row("body-entry", CheckedPredicateBody.SOURCE, syntax.getToken().getLine() + "", bodySlot, companionSlot.symbol());
        row("checked-boundary", CheckedPredicateBody.SOURCE, syntax.getToken().getLine() + "", checkedSlot, publicSlot.symbol());
        for (var producer : lowered.objects()) {
            var anchor = scopeAnchor(allocation, syntax, producer.methods().getFirst().syntax());
            allocation.claimAnchoredOwner(anchor, CheckedRuntimeAllocation.Writer.SHARED, producer.name(), iterableSource.path());
            row("producer", CheckedPredicateBody.SOURCE, producer.syntax().getToken().getLine() + "",
                    new Slot(producer.name(), "<type>", ""), producer.cursor() ? "checked iterator" : "checked Iterable<Element,Null>");
            for (var method : producer.methods()) {
                var methodAnchor = scopeAnchor(allocation, syntax, method.syntax());
                allocation.contribution(methodAnchor, method.slot(), "derived-checked-producer-method");
                allocation.requireDerived(methodAnchor, method.slot());
                allocation.requireSlot(iterableSource, method.slot());
                row("producer-method", CheckedPredicateBody.SOURCE, method.syntax().getToken().getLine() + "", method.slot(),
                        producer.captures().stream().map(capture -> capture.binding() + " " + capture.type()).toList().toString());
            }
            if (!producer.cursor()) {
                var render = new Slot(producer.name(), "toString", "()Ljava/lang/String;");
                allocation.contribution(renderOrigin, render, "derived-selected-iterable-string");
                allocation.requireDerived(renderOrigin, render);
                allocation.checkDerivedInvocation(render, RENDER, Opcode.INVOKESTATIC);
            }
            objects.append(JavaEmitter.emitCheckedProducer(producer));
        }
        for (var call : lowered.calls()) {
            var indexed = allocation.graph().expressionSite(call.syntax());
            if (indexed != null && allocation.graph().expressions(indexed).stream()
                    .anyMatch(edge -> edge.syntax() == call.syntax() && edge.target() == call.target()))
                allocation.contributionCall(indexed.syntax(), call.syntax(), call.target(), call.caller(), call.callee(), call.opcode());
            else allocation.checkDerivedInvocation(call.caller(), call.callee(), call.opcode());
            row("invoke", CheckedPredicateBody.SOURCE, call.syntax().getToken().getLine() + "", call.callee(),
                    call.caller().symbol() + " " + call.opcode());
        }
    }

    private String render(CheckedRuntimeAllocation allocation, CheckedRuntimeAllocation.SourceUnit source, TypeDeclaration iterable) {
        var declaration = iterable.getDirectMember("string", null, false);
        renderOrigin = (Tree.AttributeDeclaration) allocation.graph().sites(declaration).stream()
                .filter(site -> site.syntax() instanceof Tree.AttributeDeclaration && site.executable()).findFirst().orElseThrow().syntax();
        var take = iterable.getDirectMember("take", null, false);
        var sequence = iterable.getDirectMember("sequence", null, false);
        var elements = new ArrayList<Long>();
        var calls = new ArrayList<org.eclipse.ceylon.model.typechecker.model.Declaration>();
        var text = new ArrayList<String>();
        var expression = renderOrigin.getSpecifierOrInitializerExpression().getExpression().getTerm();
        expression.visit(new Visitor() {
            @Override public void visit(Tree.NaturalLiteral literal) { elements.add(Long.parseLong(literal.getText())); }
            @Override public void visit(Tree.StringLiteral literal) { text.add(literal.getText()); }
            @Override public void visit(Tree.InvocationExpression call) {
                if (call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression callee) calls.add(callee.getDeclaration());
                super.visit(call);
            }
        });
        if (!(expression instanceof Tree.LetExpression) || !elements.equals(List.of(31L, 31L, 30L))
                || calls.stream().filter(call -> call == take).count() != 2 || !calls.contains(sequence)
                || calls.stream().filter(call -> call != null && call.getQualifiedNameString().equals("ceylon.language::commaList")).count() != 2
                || !text.equals(List.of("{}", "{ ", ", ... }", "{ ", " }")))
            throw new IllegalStateException("Unexpected checked Iterable.string projection " + elements + " " + text);
        allocation.contribution(renderOrigin, RENDER, "derived-selected-iterable-string");
        allocation.requireDerived(renderOrigin, RENDER);
        allocation.requireSlot(source, RENDER);
        allocation.checkDerivedInvocation(RENDER, new Slot(ITERABLE_OWNER, "take", "(J)" + ITERABLE), Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(RENDER, IterableCompanionProduct.Operation.SEQUENCE.implementation(), Opcode.INVOKESTATIC);
        row("render", CheckedPredicateBody.SOURCE, renderOrigin.getToken().getLine() + "", RENDER,
                "checked bounded prefix, selected materialization and original separators");
        return RENDERING.formatted(elements.getFirst(), elements.getLast());
    }

    static org.eclipse.ceylon.compiler.typechecker.tree.Node scopeAnchor(CheckedRuntimeAllocation allocation,
            org.eclipse.ceylon.compiler.typechecker.tree.Node root, org.eclipse.ceylon.compiler.typechecker.tree.Node site) {
        if (site instanceof Tree.Declaration declaration)
            return allocation.graph().sites(declaration.getDeclarationModel()).stream().filter(candidate -> candidate.syntax() == site)
                    .findFirst().map(candidate -> candidate.syntax()).orElse(root);
        if (site instanceof Tree.SpecifierStatement specifier)
            return allocation.graph().sites(specifier.getDeclaration()).stream().filter(candidate -> candidate.syntax() == site)
                    .findFirst().map(candidate -> candidate.syntax()).orElse(root);
        return root;
    }

    private void nativeOwners(CheckedRuntimeAllocation allocation, Map<String, String> generated, NativeSourceInventory inventory,
            List<byte[]> inputs) throws IOException {
        var shapes = List.of(
                new NativeShape("Array", "Element", List.of(0, 3037, 3043, 3056)),
                new NativeShape("String", "Character", List.of(3185, 3301, 3316, 3337)),
                new NativeShape("Tuple", "Element", List.of(1157, 1278, 1289, 1308)));
        for (int i = 0; i < shapes.size(); i++) {
            var shape = shapes.get(i);
            var raw = inputs.get(i);
            var provider = inventory.requireEntry(SOURCE + shape.name() + ".java");
            if (!NativeNumbers.digest(raw).equals(provider.sha256())) throw new IOException("Unexpected native predicate source " + provider.source());
            var lines = new String(raw, StandardCharsets.UTF_8).lines().toList();
            var path = "ceylon/language/" + shape.name() + ".java";
            var owner = "ceylon.language." + shape.name();
            var model = (TypeDeclaration) allocation.graph().unit("language/src/" + path.replace(".java", ".ceylon"))
                    .unit().compilationUnit().getDeclarations().getFirst().getDeclarationModel();
            allocation.useContributionOwner(model, owner, path);
            var members = new StringBuilder();
            for (var op : Operation.values()) {
                int line = shape.lines().get(op.ordinal());
                if (line == 0) members.append(arrayFilter(allocation, model, provider, raw, lines));
                else members.append(forward(allocation, model, provider, raw, lines, owner, shape.element(), op, line));
            }
            if (shape.name().equals("Tuple")) tuple = members.toString();
            else generated.compute(path, (key, java) -> append(java, members.toString()));
        }
    }

    private String forward(CheckedRuntimeAllocation allocation, TypeDeclaration model, NativeSourceInventory.Entry provider,
            byte[] raw, List<String> lines, String owner, String element, Operation operation, int line) throws IOException {
        String want = "return " + ACCESSOR + "()." + operation.method + "(";
        if (!lines.get(line - 1).strip().startsWith(want)) throw new IOException("Expected pinned predicate forward at " + provider.source() + ":" + line);
        int first = line - 1;
        while (first >= line - 8 && !lines.get(first).strip().equals("@Override @Ignore")) first--;
        int end = line - 1;
        while (end < line + 8 && !lines.get(end).equals("    }")) end++;
        if (first < line - 8 || end >= line + 8) throw new IOException("Unexpected native forward span " + provider.source() + ":" + line);
        var slot = operation.slot(owner);
        var syntax = sites.get(operation);
        allocation.contribution(syntax, slot, "derived-native-iterable-predicate-forwarder");
        allocation.requireNativeForwarder(syntax, model, slot, provider, raw, first + 1, end + 1);
        allocation.checkDerivedInvocation(slot, new Slot(owner, ACCESSOR, "()Lceylon/language/Iterable$impl;"), Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(slot, operation.slot(COMPANION), Opcode.INVOKEVIRTUAL);
        row("native-forwarder", provider.source(), first + 1 + "-" + (end + 1), slot, provider.sha256());
        return String.join("\n", lines.subList(first, end + 1)).replace(
                "Iterable<? extends " + element + ", ? extends java.lang.Object>", "Iterable<? extends " + element + ", ? extends Null>") + "\n";
    }

    private String arrayFilter(CheckedRuntimeAllocation allocation, TypeDeclaration array, NativeSourceInventory.Entry provider,
            byte[] raw, List<String> lines) throws IOException {
        int start = 2129;
        int end = start;
        while (end < start + 35 && !lines.get(end).equals("    }")) end++;
        if (end >= start + 35 || !lines.get(start - 1).strip().equals("@Override")
                || !lines.get(2130).contains("filter(")) throw new IOException("Unexpected original Array.filter span");
        var original = String.join("\n", lines.subList(start - 1, end + 1));
        if (!original.contains("Element element = unsafeItem(index++);") || !original.contains("while (index<size)"))
            throw new IOException("Missing original Array.filter live storage loop");
        var site = (Tree.Declaration) allocation.graph().sites(array.getDirectMember("filter", null, false)).stream()
                .filter(candidate -> candidate.nativeProviders().contains(provider.source())).findFirst().orElseThrow().syntax();
        var slot = Operation.FILTER.slot(ARRAY);
        allocation.contribution(site, slot, "native-array-predicate-refinement");
        allocation.requireNativeSpan(site, slot, provider, raw, start, end + 1);
        allocation.claimAnonymous(site, ARRAY_ITERABLE);
        allocation.claimAnonymous(site, ARRAY_CURSOR);
        var next = new Slot(ARRAY_CURSOR, "next", "()" + OBJECT);
        var iterator = new Slot(ARRAY_ITERABLE, "iterator", "()" + ITERATOR);
        var ctor = new Slot(ARRAY_ITERABLE, "<init>", "(Lceylon/language/Array;" + TYPE + TYPE + CALLABLE + ")V");
        var cursor = new Slot(ARRAY_CURSOR, "<init>", "(Lceylon/language/Array$1;" + TYPE + CALLABLE + ")V");
        allocation.checkDerivedInvocation(slot, ctor, Opcode.INVOKESPECIAL);
        allocation.checkDerivedInvocation(ctor, new Slot("ceylon.language.impl.BaseIterable", "<init>", "(" + TYPE + TYPE + ")V"), Opcode.INVOKESPECIAL);
        allocation.checkDerivedInvocation(iterator, cursor, Opcode.INVOKESPECIAL);
        allocation.checkDerivedInvocation(cursor, new Slot("ceylon.language.impl.BaseIterator", "<init>", "(" + TYPE + ")V"), Opcode.INVOKESPECIAL);
        allocation.checkDerivedInvocation(next, new Slot(ARRAY, "unsafeItem", "(I)" + OBJECT), Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(next, new Slot(LanguageRuntime.CALLABLE, "$call$", "(" + OBJECT + ")" + OBJECT), Opcode.INVOKEINTERFACE);
        allocation.checkDerivedInvocation(next, new Slot(LanguageRuntime.BOOLEAN, "booleanValue", "()Z"), Opcode.INVOKEVIRTUAL);
        allocation.checkDerivedInvocation(next, new Slot(LanguageRuntime.SINGLETON, "get_", "()Lceylon/language/Finished;"), Opcode.INVOKESTATIC);
        row("native-refinement", provider.source(), start + "-" + (end + 1), slot, provider.sha256() + " exact reference storage read");
        return original.replace("? extends java.lang.Object> filter", "? extends Null> filter")
                .replace("@FunctionalParameter(", "@org.eclipse.ceylon.compiler.java.metadata.FunctionalParameter(")
                .replace("new BaseIterable<Element, java.lang.Object>", "new ceylon.language.impl.BaseIterable<Element, Null>")
                .replace("new BaseIterator<Element>", "new ceylon.language.impl.BaseIterator<Element>") + "\n";
    }

    private record NativeShape(String name, String element, List<Integer> lines) {}

    String companion(String java) { return append(java, companionJava.toString()); }
    String tuple() { return tuple; }

    private static String append(String java, String members) {
        return java.substring(0, java.lastIndexOf('}')) + "\n" + members + "}\n";
    }

    void record(Path classes) throws IOException {
        var models = new HashMap<String, ClassModel>();
        for (var op : Operation.values()) {
            CompanionDispatchProof.verifyBound(classes, models, op.slot(COMPANION), op.method, Set.of(op.descriptor), op.body(), 0, ITERABLE);
            CompanionDispatchProof.verifyRoute(classes, models, op.checked(), List.of("load 0", "load 1", "load 2", "load 0", "load 2",
                    "INVOKEDYNAMIC (" + ITERABLE + CALLABLE + ")" + SCOPE_CALLABLE,
                    "INVOKESTATIC ceylon/language/Iterable$PredicateBinding.call" + CHECKED_CALL.descriptor(),
                    "CHECKCAST " + op.result.substring(1, op.result.length() - 1), "ARETURN"));
            var code = CheckedOrderingRuntimeProduct.verify(classes, models, op.checked()).code().orElseThrow();
            var descriptor = "(" + ITERABLE + CALLABLE + ")" + op.result;
            var handles = code.elementStream().filter(InvokeDynamicInstruction.class::isInstance)
                    .map(InvokeDynamicInstruction.class::cast)
                    .flatMap(site -> site.invokedynamic().bootstrap().arguments().stream())
                    .filter(MethodHandleEntry.class::isInstance).map(MethodHandleEntry.class::cast)
                    .filter(handle -> handle.kind() == java.lang.invoke.MethodHandleInfo.REF_invokeStatic)
                    .map(MethodHandleEntry::reference)
                    .filter(ref -> ref.owner().asInternalName().equals("ceylon/language/Iterable")
                            && ref.type().equalsString(descriptor)).toList();
            if (handles.size() != 1) throw new IOException("Missing checked predicate virtual dispatch " + op.checked().symbol());
            CompanionDispatchProof.verifyRoute(classes, models,
                    new Slot(ITERABLE_OWNER, handles.getFirst().name().stringValue(), descriptor),
                    List.of("load 0", "load 1", "INVOKEINTERFACE ceylon/language/Iterable." + op.method + op.descriptor, "ARETURN"));
        }
        var constructor = new Slot(COMPANION, "<init>", "(" + TYPE + TYPE + ITERABLE + ")V");
        var companion = COMPANION.replace('.', '/');
        CompanionDispatchProof.verifyRoute(classes, models, constructor, List.of("load 0", "INVOKESPECIAL java/lang/Object.<init>()V",
                "load 0", "load 1", field("PUTFIELD", companion, "$reifiedElement", TYPE),
                "load 0", "load 2", field("PUTFIELD", companion, "$reifiedAbsent", TYPE),
                "load 0", "load 3", field("PUTFIELD", companion, "$this", ITERABLE), "RETURN"));
        for (var owner : List.of(ARRAY, "ceylon.language.String", "ceylon.language.Tuple")) {
            var accessor = new Slot(owner, ACCESSOR, "()Lceylon/language/Iterable$impl;");
            var binary = owner.replace('.', '/');
            var operands = new ArrayList<>(List.of("NEW " + companion, "DUP"));
            if (owner.equals(LanguageRuntime.STRING)) operands.add(field("GETSTATIC", "ceylon/language/Character", "$TypeDescriptor$", TYPE));
            else operands.addAll(List.of("load 0", field("GETFIELD", binary, "$reifiedElement", TYPE)));
            operands.add(owner.equals(LanguageRuntime.TUPLE)
                    ? field("GETSTATIC", "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor", "NothingType", TYPE)
                    : field("GETSTATIC", "ceylon/language/Null", "$TypeDescriptor$", TYPE));
            operands.addAll(List.of("load 0", "INVOKESPECIAL " + companion + ".<init>" + constructor.descriptor(), "ARETURN"));
            CompanionDispatchProof.verifyRoute(classes, models, accessor, operands);
            for (var op : Operation.values()) {
                if (owner.equals(ARRAY) && op == Operation.FILTER) continue;
                CompanionDispatchProof.verifyRoute(classes, models, op.slot(owner), List.of("load 0",
                        "INVOKEVIRTUAL " + owner.replace('.', '/') + "." + ACCESSOR + accessor.descriptor(), "load 1",
                        "INVOKEVIRTUAL ceylon/language/Iterable$impl." + op.method + op.descriptor, "ARETURN"));
            }
        }
        CompanionDispatchProof.verifyRoute(classes, models, Operation.SELECT.body(), List.of("load 0", "load 2",
                "INVOKEINTERFACE ceylon/language/Iterable.filter" + Operation.FILTER.descriptor,
                "INVOKEINTERFACE ceylon/language/Iterable.sequence()" + SEQUENTIAL, "ARETURN"));
        verifyField(classes, models, Operation.FILTER.slot(ARRAY), Opcode.GETFIELD, ARRAY, "$reifiedElement", TYPE);
        verifyField(classes, models, Operation.FILTER.slot(ARRAY), Opcode.GETSTATIC, "ceylon.language.Null", "$TypeDescriptor$", TYPE);
        verifyField(classes, models, new Slot(ARRAY_ITERABLE, "iterator", "()" + ITERATOR), Opcode.GETFIELD, ARRAY, "$reifiedElement", TYPE);
        var next = new Slot(ARRAY_CURSOR, "next", "()" + OBJECT);
        verifyField(classes, models, next, Opcode.GETFIELD, ARRAY, "size", "I");
        verifyField(classes, models, next, Opcode.PUTFIELD, ARRAY_CURSOR, "index", "I");
        Files.writeString(classes.resolve(RECORD), "kind\tsource\tposition\towner\tmember\tdescriptor\tevidence\n"
                + String.join("", rows), StandardCharsets.UTF_8);
    }

    private static String field(String opcode, String owner, String name, String descriptor) {
        return CompanionDispatchProof.field(opcode, owner, name, descriptor);
    }

    private static void verifyField(Path classes, Map<String, ClassModel> models, Slot from, Opcode opcode,
            String owner, String name, String type) throws IOException {
        var code = CheckedOrderingRuntimeProduct.verify(classes, models, from).code().orElseThrow();
        if (code.elementStream().noneMatch(item -> item instanceof java.lang.classfile.instruction.FieldInstruction field
                && field.opcode() == opcode && field.owner().asInternalName().equals(owner.replace('.', '/'))
                && field.name().equalsString(name) && field.type().equalsString(type)))
            throw new IOException("Missing original Array.filter operand " + from.symbol() + " " + owner + "." + name);
    }

    private void row(String kind, String path, String position, Slot slot, String evidence) {
        rows.add(String.join("\t", kind, path, position, slot.owner(), slot.member(), slot.descriptor(), evidence) + "\n");
    }

    private static final String REIFICATION = """
                private TypeDescriptor $predicateElementType$(Callable<? extends Boolean> predicate) {
                    if (this instanceof org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType receiver) {
                        var applied = receiver.$getType$();
                        if (applied instanceof TypeDescriptor.Class && (applied.getKlass() == Iterable.class
                                || applied.getKlass() == ceylon.language.impl.BaseIterable.class)
                                && applied.arguments().size() == 2) return applied.arguments().getFirst();
                    }
                    return Iterable$PredicateBinding.element(this, predicate);
                }
            """;

    private static final String BINDING = """

            final class Iterable$PredicateBinding {
                private static final ScopedValue<Iterable$PredicateBinding> ACTIVE = ScopedValue.newInstance();
                private final Iterable<?,?> receiver;
                private final TypeDescriptor element;
                private final Callable<?> predicate;

                private Iterable$PredicateBinding(Iterable<?,?> receiver, TypeDescriptor element, Callable<?> predicate) {
                    this.receiver = receiver;
                    this.element = java.util.Objects.requireNonNull(element);
                    this.predicate = predicate;
                }

                static <Result> Result call(Iterable<?,?> receiver, TypeDescriptor element, Callable<?> predicate,
                        ScopedValue.CallableOp<Result,RuntimeException> body) {
                    return ScopedValue.where(ACTIVE, new Iterable$PredicateBinding(receiver, element, predicate)).call(body);
                }

                static TypeDescriptor element(Iterable<?,?> receiver, Callable<?> predicate) {
                    if (ACTIVE.isBound()) {
                        var active = ACTIVE.get();
                        if (active.receiver == receiver && active.predicate == predicate) return active.element;
                    }
                    throw new IllegalArgumentException("A checked predicate stream requires exact element reification");
                }
            }
            """;

    private static final String RENDERING = """
                @SuppressWarnings("unchecked")
                static <E> java.lang.String $predicateString$(TypeDescriptor element, Iterable<E,?> source) {
                    var prefix = (Iterable<E,Null>) source.take(%d);
                    var elements = $sequence$default(element, prefix);
                    if (elements.getSize() == 0) return "{}";
                    var result = new java.lang.StringBuilder("{ ");
                    var length = Math.min(elements.getSize(), %d);
                    for (long index = 0; index < length; index++) {
                        if (index != 0) result.append(", ");
                        var value = elements.getFromFirst(index);
                        if (value == null) result.append("<null>");
                        else if (value instanceof Integer item) result.append(Integer.toString(item.longValue()));
                        else result.append(value.toString());
                    }
                    if (elements.getSize() > length) result.append(", ...");
                    return result.append(" }").toString();
                }
            """;
}

