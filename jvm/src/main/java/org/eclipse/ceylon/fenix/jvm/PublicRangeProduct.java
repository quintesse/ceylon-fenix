package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSpan;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.CheckedPredicateBody.TYPE;
import static org.eclipse.ceylon.fenix.jvm.IterableTableProduct.derived;

final class PublicRangeProduct {
    static final String RECORD = "META-INF/ceylon-fenix/checked-public-ranges.tsv";
    static final String RANGE = "ceylon.language.Range";
    static final String SPAN = "ceylon.language.Span";
    static final String MEASURE = "ceylon.language.Measure";
    private static final String ARRAY = "ceylon.language.Array";
    private static final String RANGE_TYPE = "Lceylon/language/Range;";
    private static final String ENUMERABLE = "Lceylon/language/Enumerable;";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final String SEQUENTIAL = "Lceylon/language/Sequential;";
    private static final String EMPTY = "Lceylon/language/Empty;";
    private static final String STRING = "Ljava/lang/String;";
    private static final String SEQUENCE_COMPANION = "ceylon.language.Sequence$impl";
    private static final String ITERABLE_COMPANION = "ceylon.language.Iterable$impl";
    private static final String SEQUENCE_ACCESS = "$ceylon$language$Sequence$impl";
    private static final String ITERABLE_ACCESS = "$ceylon$language$Iterable$impl";

    static final Slot SPAN_FACTORY = new Slot("ceylon.language.span_", "span", "(" + TYPE + ENUMERABLE + ENUMERABLE + ")" + RANGE_TYPE);
    static final Slot MEASURE_FACTORY = new Slot("ceylon.language.measure_", "measure", "(" + TYPE + ENUMERABLE + "J)" + OBJECT);
    static final Slot ITERABLE_INDEXES = new Slot(LanguageRuntime.ITERABLE, "indexes", "()" + OBJECT);
    static final Slot SEQUENCE_INDEXES = new Slot(LanguageRuntime.SEQUENCE, "indexes", "()" + RANGE_TYPE);
    static final Slot SEQUENCE_KEYS = new Slot(LanguageRuntime.SEQUENCE, "getKeys", "()" + RANGE_TYPE);
    static final Slot SEQUENTIAL_KEYS = new Slot(LanguageRuntime.SEQUENTIAL, "getKeys", "()" + SEQUENTIAL);
    static final Slot STRING_INDEXES = new Slot(LanguageRuntime.STRING, "indexes", "(" + STRING + ")" + OBJECT);
    static final Slot STRING_KEYS = new Slot(LanguageRuntime.STRING, "getKeys", "(" + STRING + ")" + SEQUENTIAL);
    static final Slot TEST_RANGE = new Slot(RANGE, "$isRangeOf$", "(" + OBJECT + TYPE + ")Z");
    private static final Slot ITERABLE_BODY = new Slot(LanguageRuntime.ITERABLE, "$indexes$body$", "(Lceylon/language/Iterable;)" + OBJECT);
    private static final Slot SEQUENCE_BODY = new Slot(LanguageRuntime.SEQUENCE, "$indexes$body$", "(Lceylon/language/Sequence;)" + RANGE_TYPE);
    private static final Slot ITERABLE_COMPANION_INDEXES = new Slot(ITERABLE_COMPANION, "indexes", "()" + OBJECT);
    private static final Slot SEQUENCE_COMPANION_INDEXES = new Slot(SEQUENCE_COMPANION, "indexes", "()" + RANGE_TYPE);
    private static final Slot SEQUENCE_COMPANION_KEYS = new Slot(SEQUENCE_COMPANION, "getKeys", "()" + RANGE_TYPE);

    private final CheckedRuntimeAllocation allocation;
    private final List<String> rows = new ArrayList<>();
    private String tuple;

    PublicRangeProduct(CheckedRuntimeAllocation allocation, VerifiedSpan checked) throws IOException {
        this.allocation = allocation;
        var range = checked.range();
        var element = range.getTypeParameters().getFirst();
        var unit = range.getUnit();
        if (range.getCaseTypes().size() != 2 || element.getSatisfiedTypes().size() != 1
                || !element.getSatisfiedTypes().getFirst().isExactly(unit.getEnumerableDeclaration().appliedType(null, List.of(element.getType())))
                || range.getCaseTypes().stream().noneMatch(t -> t.getDeclaration() == checked.span().getDeclarationModel())
                || range.getCaseTypes().stream().noneMatch(t -> t.getDeclaration() == checked.measure().owner().getDeclarationModel())
                || range.getType().getSupertype(unit.getSequenceDeclaration()) == null)
            throw new IOException("Unexpected checked Range cases, bound or Sequence relationship");
        var rangeSource = checkedOwner(range, PublicRangeSources.RANGE);
        useRangeContracts(range, rangeSource);
        var spanSource = checkedOwner(checked.span().getDeclarationModel(), PublicRangeSources.span(shorterThanBoundary(checked)));
        var measureSource = checkedOwner(checked.measure().owner().getDeclarationModel(), PublicRangeSources.MEASURE);
        caseBodies(checked.span().getDeclarationModel(), spanSource, SPAN, checked.pull());
        caseBodies(checked.measure().owner().getDeclarationModel(), measureSource, MEASURE, checked.measure().pull());
        var measure = checked.measure();
        var successor = measure.owner().getUnit().getEnumerableDeclaration().getDirectMember("successor", null, false);
        allocation.contributionCall(measure.pull(), measure.successor().getExpression().getTerm(), successor,
                new Slot(MEASURE + "$Cursor", "next", "()" + OBJECT),
                new Slot("ceylon.language.Enumerable", "getSuccessor", "()" + OBJECT), Opcode.INVOKEINTERFACE);
        factory(checked.factory(), SPAN_FACTORY, PublicRangeSources.SPAN_FACTORY, SPAN,
                "(" + TYPE + ENUMERABLE + ENUMERABLE + ")V", spanSource);
        factory(checked.measure().factory(), MEASURE_FACTORY, PublicRangeSources.MEASURE_FACTORY, MEASURE,
                "(" + TYPE + ENUMERABLE + "J)V", measureSource);
        allocation.unsupportedBody(member(checked.span().getDeclarationModel(), "by"), SPAN,
                "checked Span.By step views and both cursor cases require distinct allocated providers");
    }

    private CheckedRuntimeAllocation.SourceUnit checkedOwner(Declaration declaration, String java) throws IOException {
        var source = allocation.reserveSource(declaration);
        allocation.claimContributionOwner(declaration, CheckedRuntimeAllocation.Writer.SHARED,
                CheckedRuntimeAllocation.canonicalBinary(declaration), source.path());
        allocation.define(source, java);
        return source;
    }

    private void useRangeContracts(TypeDeclaration range, CheckedRuntimeAllocation.SourceUnit source) {
        var root = allocation.graph().root(range).syntax();
        derived(allocation, source, root, new Slot(RANGE, "<init>", "(" + TYPE + ")V"), "checked-range-reified-constructor");
        derived(allocation, source, root, new Slot(RANGE, "$getType$", "()" + TYPE), "checked-range-applied-descriptor");
        derived(allocation, source, root, TEST_RANGE, "checked-invariant-range-application-test");
        row("reified", allocation.graph().site(root).unit().sourceName(), allocation.graph().site(root).location(),
                TEST_RANGE, "actual Range and invariant checked Element descriptor");
        for (var slot : List.of(
                new Slot(RANGE, "containsElement", "(" + ENUMERABLE + ")Z"),
                new Slot(RANGE, "includesRange", "(" + RANGE_TYPE + ")Z"),
                new Slot(RANGE, "shifted", "(J)" + RANGE_TYPE),
                new Slot(RANGE, "getIncreasing", "()Z"),
                new Slot(RANGE, "getDecreasing", "()Z"))) {
            var name = name(slot.member());
            var signature = switch (name) {
                case "containsElement" -> "(TElement;)Z";
                case "includesRange" -> "(Lceylon/language/Range<TElement;>;)Z";
                case "shifted" -> "(J)Lceylon/language/Range<TElement;>;";
                default -> slot.descriptor();
            };
            allocation.requireFormal(source, member(range, name), slot, signature);
        }
        bind(source, member(range, "contains"), new Slot(RANGE, "contains", "(" + OBJECT + ")Z"));
        bind(source, member(range, "coalesced"), new Slot(RANGE, "getCoalesced", "()" + RANGE_TYPE));
        bind(source, member(range, "distinct"), new Slot(RANGE, "getDistinct", "()" + RANGE_TYPE));
        for (var slot : List.of(new Slot(RANGE, "span", "(JJ)" + SEQUENTIAL), new Slot(RANGE, "spanFrom", "(J)" + SEQUENTIAL),
                new Slot(RANGE, "spanTo", "(J)" + SEQUENTIAL), new Slot(RANGE, "measure", "(JJ)" + SEQUENTIAL))) {
            var inherited = range.getMember(slot.member(), null, false);
            var ranged = (TypeDeclaration) range.getUnit().getLanguageModuleDeclaration("Ranged");
            var original = ranged.getDirectMember(slot.member(), null, false);
            if (inherited == null || original == null || !original.isFormal() || !inherited.refines(original))
                throw new IllegalStateException("Missing checked Range slice contract " + slot);
            allocation.claimSlot(allocation.graph().root(range), slot);
            allocation.requireSlot(source, slot);
        }
    }

    private static boolean shorterThanBoundary(VerifiedSpan checked) throws IOException {
        var syntax = (Tree.SpecifierStatement) checked.spanBody("shorterThan");
        var length = ((Function) syntax.getDeclaration()).getFirstParameterList().getParameters().getFirst().getModel();
        var expression = syntax.getSpecifierExpression().getExpression().getTerm();
        if (!(expression instanceof Tree.IfExpression branch)
                || branch.getIfClause().getConditionList().getConditions().size() != 1
                || !(branch.getIfClause().getConditionList().getConditions().getFirst() instanceof Tree.BooleanCondition test)
                || !(test.getExpression().getTerm() instanceof Tree.SmallerOp less)
                || !(less.getLeftTerm() instanceof Tree.BaseMemberExpression amount) || amount.getDeclaration() != length
                || !(less.getRightTerm() instanceof Tree.NaturalLiteral one) || !one.getText().equals("1")
                || !(branch.getIfClause().getExpression().getTerm() instanceof Tree.BaseMemberExpression answer))
            throw new IOException("Unexpected checked Span.shorterThan first branch");
        var unit = syntax.getUnit();
        if (answer.getDeclaration() == unit.getLanguageModuleDeclaration("true")) return true;
        if (answer.getDeclaration() == unit.getLanguageModuleDeclaration("false")) return false;
        throw new IOException("Missing checked Boolean result for Span.shorterThan first branch");
    }

    private void caseBodies(TypeDeclaration owner, CheckedRuntimeAllocation.SourceUnit source, String binary, Tree.MethodDefinition pull) {
        for (var slot : List.of(
                new Slot(binary, "getFirst", "()" + ENUMERABLE), new Slot(binary, "getLast", "()" + ENUMERABLE),
                new Slot(binary, "getSize", "()J"), new Slot(binary, "getLastIndex", "()J"),
                new Slot(binary, "getIncreasing", "()Z"), new Slot(binary, "getDecreasing", "()Z"),
                new Slot(binary, "longerThan", "(J)Z"), new Slot(binary, "shorterThan", "(J)Z"),
                new Slot(binary, "getRest", "()" + SEQUENTIAL), new Slot(binary, "getString", "()" + STRING),
                new Slot(binary, "getFromFirst", "(J)" + ENUMERABLE), new Slot(binary, "shifted", "(J)" + RANGE_TYPE),
                new Slot(binary, "containsElement", "(" + ENUMERABLE + ")Z"), new Slot(binary, "includesRange", "(" + RANGE_TYPE + ")Z"),
                new Slot(binary, "equals", "(" + OBJECT + ")Z"), new Slot(binary, "iterator", "()Lceylon/language/Iterator;"),
                new Slot(binary, "measure", "(JJ)" + SEQUENTIAL), new Slot(binary, "span", "(JJ)" + SEQUENTIAL),
                new Slot(binary, "spanFrom", "(J)" + SEQUENTIAL), new Slot(binary, "spanTo", "(J)" + SEQUENTIAL))) {
            bind(source, member(owner, name(slot.member())), slot);
        }
        if (binary.equals(SPAN)) {
            bind(source, member(owner, "reversed"), new Slot(SPAN, "getReversed", "()Lorg/eclipse/ceylon/fenix/runtime/SequenceSpans;"));
        }
        var cursorOwner = binary + "$Cursor";
        var iterator = member(owner, "iterator");
        allocation.claimAnchoredOwner(iterator, CheckedRuntimeAllocation.Writer.SHARED, cursorOwner, source.path());
        derived(allocation, source, iterator, new Slot(cursorOwner, "<init>", "(L" + binary.replace('.', '/') + ";)V"), "checked-range-cursor-capture");
        derived(allocation, source, iterator, new Slot(cursorOwner, "$getType$", "()" + TYPE), "checked-range-cursor-application");
        bind(source, pull, new Slot(cursorOwner, "next", "()" + OBJECT));
        if (binary.equals(SPAN)) {
            dispatch(pull, "offset", "(" + OBJECT + ")J", "offset", new Slot(cursorOwner, "next", "()" + OBJECT));
        }
    }

    private void factory(Tree.MethodDeclaration syntax, Slot method, String java, String binary, String descriptor,
            CheckedRuntimeAllocation.SourceUnit caseSource) throws IOException {
        var source = checkedOwner(syntax.getDeclarationModel(), java);
        bind(source, syntax, method);
        var constructor = new Slot(binary, "<init>", descriptor);
        var constructorOrigin = allocation.graph().unit("language/src/ceylon/language/"
                + binary.substring(binary.lastIndexOf('.') + 1) + ".ceylon").unit().compilationUnit().getDeclarations().getFirst();
        derived(allocation, caseSource, constructorOrigin, constructor, "checked-range-case-constructor");
        allocation.requireSourceCall(source, method, constructor, caseSource.path(), Opcode.INVOKESPECIAL);
    }

    void iterable(CheckedRuntimeAllocation.SourceUnit source, CheckedRuntimeAllocation.SourceUnit companion,
            Map<String,String> generated, TypeDeclaration owner) throws IOException {
        var indexes = (Tree.MethodDeclaration) member(owner, "indexes");
        var term = indexes.getSpecifierExpression().getExpression().getTerm();
        if (!(term instanceof Tree.SegmentOp op) || !zero(op.getLeftTerm())
                || !(op.getRightTerm() instanceof Tree.BaseMemberExpression size)
                || size.getDeclaration() != owner.getMember("size", null, false)
                || !op.getTypeModel().isSubtypeOf(indexes.getDeclarationModel().getType()))
            throw new IOException("Unexpected checked Iterable indexes segment");
        body(source, indexes, ITERABLE_INDEXES, ITERABLE_BODY);
        derived(allocation, companion, indexes, ITERABLE_COMPANION_INDEXES, "checked-indexes-companion");
        allocation.requireSourceCall(companion, ITERABLE_COMPANION_INDEXES, ITERABLE_BODY, source.path(), Opcode.INVOKESTATIC);
        allocation.contributionCall(indexes, size, size.getDeclaration(), ITERABLE_BODY,
                new Slot(LanguageRuntime.ITERABLE, "getSize", "()J"), Opcode.INVOKEINTERFACE);
        allocation.requireSourceCall(source, ITERABLE_BODY, MEASURE_FACTORY, "ceylon/language/measure_.java", Opcode.INVOKESTATIC);
        allocation.contributionCall(indexes, op, indexes.getUnit().getLanguageModuleDeclaration("measure"),
                ITERABLE_BODY, MEASURE_FACTORY, Opcode.INVOKESTATIC);
        var members = """

                    default java.lang.Object indexes() { return $indexes$body$(this); }
                    static java.lang.Object $indexes$body$(Iterable<?,?> receiver) {
                        return measure_.measure(Integer.$TypeDescriptor$, Integer.instance(0), receiver.getSize());
                    }
                """;
        generated.compute(source.path(), (path, java) -> AppliedInterfaceGraph.replace(java,
                "}\n\nfinal class Iterable$SizePredicate", members + "}\n\nfinal class Iterable$SizePredicate"));
    }

    String sequence(CheckedRuntimeAllocation.SourceUnit source, CheckedRuntimeAllocation.SourceUnit companion,
            Map<String,String> generated, TypeDeclaration owner) throws IOException {
        var indexes = (Tree.MethodDeclaration) member(owner, "indexes");
        var term = indexes.getSpecifierExpression().getExpression().getTerm();
        if (!(term instanceof Tree.RangeOp op) || !zero(op.getLeftTerm())
                || !(op.getRightTerm() instanceof Tree.BaseMemberExpression last)
                || last.getDeclaration() != owner.getDirectMember("lastIndex", null, false)
                || !op.getTypeModel().isExactly(indexes.getDeclarationModel().getType()))
            throw new IOException("Unexpected checked Sequence indexes range");
        var keys = member(owner, "keys");
        body(source, indexes, SEQUENCE_INDEXES, SEQUENCE_BODY);
        bind(source, keys, SEQUENCE_KEYS);
        derived(allocation, companion, keys, SEQUENCE_COMPANION_KEYS, "checked-covariant-sequence-keys-companion");
        derived(allocation, companion, indexes, SEQUENCE_COMPANION_INDEXES, "checked-sequence-indexes-companion");
        allocation.requireSourceCall(companion, SEQUENCE_COMPANION_INDEXES, SEQUENCE_BODY, source.path(), Opcode.INVOKESTATIC);
        allocation.requireSourceCall(companion, SEQUENCE_COMPANION_KEYS, SEQUENCE_INDEXES, source.path(), Opcode.INVOKEINTERFACE);
        allocation.requireSourceCall(source, SEQUENCE_KEYS, SEQUENCE_INDEXES, source.path(), Opcode.INVOKEINTERFACE);
        allocation.contributionCall(indexes, last, last.getDeclaration(), SEQUENCE_BODY,
                new Slot(LanguageRuntime.SEQUENCE, "getLastIndex", "()J"), Opcode.INVOKEINTERFACE);
        allocation.requireSourceCall(source, SEQUENCE_BODY, SPAN_FACTORY, "ceylon/language/span_.java", Opcode.INVOKESTATIC);
        allocation.contributionCall(indexes, op, indexes.getUnit().getLanguageModuleDeclaration("span"),
                SEQUENCE_BODY, SPAN_FACTORY, Opcode.INVOKESTATIC);
        var explicit = """
                    @Override public Range<Integer> indexes() { return Sequence.super.indexes(); }
                """;
        generated.compute("ceylon/language/Singleton.java", (path, java) -> append(java, explicit));
        generated.compute("org/eclipse/ceylon/fenix/runtime/SequenceSpans.java", (path, java) -> append(java,
                explicit.replace("@Override public Range<Integer>",
                        "@Override default ceylon.language.Range<ceylon.language.Integer>")));
        return """

                    default Range<Integer> indexes() { return $indexes$body$(this); }
                    @Override default Range<Integer> getKeys() { return indexes(); }
                    static Range<Integer> $indexes$body$(Sequence<?> receiver) {
                        return span_.span(Integer.$TypeDescriptor$, Integer.instance(0), Integer.instance(receiver.getLastIndex()));
                    }
                """;
    }

    void sequential(Map<String,String> generated) throws IOException {
        var sequential = declaration("Sequential");
        var source = allocation.adoptSource(sequential);
        var keys = (Tree.AttributeDeclaration) member(sequential, "keys");
        var expression = keys.getSpecifierOrInitializerExpression().getExpression().getTerm();
        if (!(expression instanceof Tree.SegmentOp op) || !zero(op.getLeftTerm())
                || !(op.getRightTerm() instanceof Tree.BaseMemberExpression size)
                || size.getDeclaration() != sequential.getDirectMember("size", null, false))
            throw new IOException("Unexpected checked Sequential keys segment");
        bind(source, keys, SEQUENTIAL_KEYS);
        allocation.requireSourceCall(source, SEQUENTIAL_KEYS, MEASURE_FACTORY, "ceylon/language/measure_.java", Opcode.INVOKESTATIC);
        allocation.contributionCall(keys, op, keys.getUnit().getLanguageModuleDeclaration("measure"), SEQUENTIAL_KEYS, MEASURE_FACTORY, Opcode.INVOKESTATIC);
        allocation.contributionCall(keys, size, size.getDeclaration(), SEQUENTIAL_KEYS,
                new Slot(LanguageRuntime.SEQUENTIAL, "getSize", "()J"), Opcode.INVOKEINTERFACE);
        VariadicSequenceSlices.bindInterface(allocation, source, sequential);
        allocation.define(source, append(generated.remove(source.path()), """

                    default Sequential<?> getKeys() {
                        return (Sequential<?>) measure_.measure(Integer.$TypeDescriptor$, Integer.instance(0), getSize());
                    }
                """));
        var empty = declaration("Empty");
        var emptySource = allocation.adoptSource(empty);
        bind(emptySource, member(empty, "keys"), new Slot("ceylon.language.Empty", "getKeys", "()" + EMPTY));
        bind(emptySource, member(empty, "indexes"), new Slot("ceylon.language.Empty", "indexes", "()" + EMPTY));
        VariadicSequenceSlices.bindEmpty(allocation, emptySource, empty);
        allocation.define(emptySource, append(generated.remove(emptySource.path()), """

                    @Override default Empty getKeys() { return this; }
                    @Override default Empty indexes() { return this; }
                """));
    }

    void nativeOwners(Map<String,String> generated, NativeSourceInventory inventory, List<byte[]> raw) throws IOException {
        var iterable = declaration("Iterable");
        var sequence = declaration("Sequence");
        var array = nativeMember(inventory, "Array", raw.getFirst(), member(iterable, "indexes"),
                new Slot(ARRAY, "indexes", "()" + OBJECT), 2971, 2975);
        var string = nativeMember(inventory, "String", raw.get(1), member(iterable, "indexes"),
                new Slot(LanguageRuntime.STRING, "indexes", "()" + OBJECT), 3246, 3249);
        string += nativeMember(inventory, "String", raw.get(1), member(declaration("String"), "keys"),
                new Slot(LanguageRuntime.STRING, "getKeys", "()" + SEQUENTIAL), 395, 400).replace("    @Override\n", "");
        string += nativeMember(inventory, "String", raw.get(1), member(declaration("String"), "keys"),
                STRING_KEYS, 402, 414);
        string += nativeMember(inventory, "String", raw.get(1), member(iterable, "indexes"), STRING_INDEXES, 416, 419);
        tuple = nativeMember(inventory, "Tuple", raw.getLast(), member(sequence, "keys"),
                new Slot(LanguageRuntime.TUPLE, "getKeys", "()" + RANGE_TYPE), 1444, 1447)
                + nativeMember(inventory, "Tuple", raw.getLast(), member(sequence, "indexes"),
                new Slot(LanguageRuntime.TUPLE, "indexes", "()" + RANGE_TYPE), 1449, 1452);
        var stringMembers = string;
        generated.compute("ceylon/language/Array.java", (path, java) -> append(java, array));
        generated.compute("ceylon/language/String.java", (path, java) -> append(java, stringMembers));
        for (var binary : List.of(ARRAY, LanguageRuntime.STRING)) {
            var from = new Slot(binary, "indexes", "()" + OBJECT);
            allocation.checkDerivedInvocation(from, new Slot(binary, ITERABLE_ACCESS, "()Lceylon/language/Iterable$impl;"), Opcode.INVOKEVIRTUAL);
            allocation.checkDerivedInvocation(from, ITERABLE_COMPANION_INDEXES, Opcode.INVOKEVIRTUAL);
        }
        for (var target : List.of(SEQUENCE_COMPANION_INDEXES, SEQUENCE_COMPANION_KEYS)) {
            var from = new Slot(LanguageRuntime.TUPLE, target.member(), target.descriptor());
            allocation.checkDerivedInvocation(from, new Slot(LanguageRuntime.TUPLE, SEQUENCE_ACCESS, "()Lceylon/language/Sequence$impl;"), Opcode.INVOKEVIRTUAL);
            allocation.checkDerivedInvocation(from, target, Opcode.INVOKEVIRTUAL);
        }
        allocation.checkDerivedInvocation(STRING_INDEXES, STRING_KEYS, Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(new Slot(LanguageRuntime.STRING, "getKeys", "()" + SEQUENTIAL), STRING_KEYS, Opcode.INVOKESTATIC);
        allocation.checkDerivedInvocation(STRING_KEYS, new Slot(SPAN, "<init>", "(" + TYPE + ENUMERABLE + ENUMERABLE + ")V"), Opcode.INVOKESPECIAL);
    }

    String tuple() { return tuple; }

    String iterableCompanion(String source) {
        return append(source, "\n    public java.lang.Object indexes() { return Iterable.$indexes$body$($this); }\n");
    }

    String sequenceCompanion(String source) {
        return append(source, """

                    public Range<Integer> indexes() { return Sequence.$indexes$body$($this); }
                    public Range<Integer> getKeys() { return $this.indexes(); }
                """);
    }

    void record(Path classes) throws IOException {
        var models = new java.util.HashMap<String, ClassModel>();
        for (var owner : List.of(ARRAY, LanguageRuntime.STRING)) {
            CompanionDispatchProof.verifyRoute(classes, models, new Slot(owner, "indexes", "()" + OBJECT),
                    List.of("load 0", "INVOKEVIRTUAL " + owner.replace('.', '/') + "." + ITERABLE_ACCESS
                        + "()Lceylon/language/Iterable$impl;", "INVOKEVIRTUAL ceylon/language/Iterable$impl.indexes()" + OBJECT, "ARETURN"));
        }
        for (var target : List.of(SEQUENCE_COMPANION_INDEXES, SEQUENCE_COMPANION_KEYS)) {
            CompanionDispatchProof.verifyRoute(classes, models, new Slot(LanguageRuntime.TUPLE, target.member(), target.descriptor()),
                    List.of("load 0", "INVOKEVIRTUAL ceylon/language/Tuple." + SEQUENCE_ACCESS + "()Lceylon/language/Sequence$impl;",
                        "INVOKEVIRTUAL ceylon/language/Sequence$impl." + target.member() + target.descriptor(), "ARETURN"));
        }
        CompanionDispatchProof.verifyRoute(classes, models, new Slot(LanguageRuntime.TUPLE, "indexes", "()" + OBJECT),
                List.of("load 0", "INVOKEVIRTUAL ceylon/language/Tuple.indexes()" + RANGE_TYPE, "ARETURN"));
        CompanionDispatchProof.verifyRoute(classes, models, new Slot(LanguageRuntime.TUPLE, "getKeys", "()" + SEQUENTIAL),
                List.of("load 0", "INVOKEVIRTUAL ceylon/language/Tuple.getKeys()" + RANGE_TYPE, "ARETURN"));
        var staticKeys = "INVOKESTATIC ceylon/language/String.getKeys" + STRING_KEYS.descriptor();
        CompanionDispatchProof.verifyRoute(classes, models, STRING_INDEXES, List.of("load 0", staticKeys, "ARETURN"));
        CompanionDispatchProof.verifyRoute(classes, models, new Slot(LanguageRuntime.STRING, "getKeys", "()" + SEQUENTIAL),
                List.of("load 0", CompanionDispatchProof.field("GETFIELD", LanguageRuntime.STRING, "value", STRING), staticKeys, "ARETURN"));
        Files.writeString(classes.resolve(RECORD), "kind\tsource\tposition\towner\tmember\tdescriptor\tevidence\n"
                + String.join("", rows));
    }

    private String nativeMember(NativeSourceInventory inventory, String name, byte[] raw, Node syntax, Slot slot,
            int first, int last) throws IOException {
        var original = inventory.requireEntry("language/runtime/ceylon/language/" + name + ".java");
        var lines = new String(raw, StandardCharsets.UTF_8).lines().toList();
        var source = String.join("\n", lines.subList(first - 1, last)) + "\n";
        if (!source.contains(slot.member() + "(") || !source.stripTrailing().endsWith("}"))
            throw new IOException("Missing original native range slot " + slot);
        allocation.contribution(syntax, slot, "checked-native-indexes-forwarder");
        allocation.requireNativeForwarder(syntax, declaration(name), slot, original, raw, first, last);
        row("native", original.source(), first + "-" + last, slot, original.sha256());
        return source;
    }

    private void bind(CheckedRuntimeAllocation.SourceUnit source, Node syntax, Slot slot) {
        allocation.contribution(syntax, slot, "checked-public-range-body");
        allocation.requireBody(source, syntax, slot);
        var site = allocation.graph().site(syntax);
        row("checked", site.unit().sourceName(), site.location(), slot, site.declaration().getQualifiedNameString());
    }

    private void body(CheckedRuntimeAllocation.SourceUnit source, Node syntax, Slot entry, Slot implementation) {
        bind(source, syntax, entry);
        derived(allocation, source, syntax, implementation, "receiver-explicit-indexes-body");
        allocation.requireSourceCall(source, entry, implementation, source.path(), Opcode.INVOKESTATIC);
    }

    private void dispatch(Tree.MethodDefinition caller, String method, String descriptor, String checkedName, Slot from) {
        var syntax = (Tree.StaticMemberOrTypeExpression) VerifiedSpan.collectionSite(caller, checkedName, 0);
        allocation.contributionCall(caller, syntax, syntax.getDeclaration(), from,
                new Slot("ceylon.language.Enumerable", method, descriptor), Opcode.INVOKEINTERFACE);
    }

    private TypeDeclaration declaration(String name) {
        return (TypeDeclaration) allocation.graph().unit("language/src/ceylon/language/" + name + ".ceylon")
                .unit().compilationUnit().getDeclarations().getFirst().getDeclarationModel();
    }

    private Node member(TypeDeclaration owner, String name) {
        var declaration = owner.getDirectMember(name, null, false);
        return allocation.graph().sites(declaration).stream().filter(site -> site.executable() || site.syntax() instanceof Tree.Declaration)
                .findFirst().orElseThrow(() -> new IllegalStateException("Missing original range member " + owner.getName() + "." + name)).syntax();
    }

    private static String name(String member) {
        return member.startsWith("get") && member.length() > 3 && Character.isUpperCase(member.charAt(3))
                && !member.equals("getFromFirst") ? Character.toLowerCase(member.charAt(3)) + member.substring(4) : member;
    }

    private static String append(String java, String members) { return IterableViewProduct.append(java, members); }

    private static boolean zero(Tree.Term term) { return term instanceof Tree.NaturalLiteral literal && literal.getText().equals("0"); }

    private void row(String kind, String source, String position, Slot slot, String evidence) {
        rows.add(String.join("\t", kind, source, position, slot.owner(), slot.member(), slot.descriptor(), evidence) + "\n");
    }
}
