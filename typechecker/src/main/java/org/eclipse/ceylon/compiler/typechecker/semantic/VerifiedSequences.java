package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Identities and bodies of the byte-pinned bounded sequence implementation. */
public record VerifiedSequences(Owner arraySequence, Owner sequence, Owner sequential, Owner empty,
        Owner list, Owner emptyObject, Owner emptyIterator, Tree.AttributeDeclaration backing,
        Tree.Assertion nonemptyAssertion, Set<Tree.Assertion> nullAssertions, Function arraySequenceMethod,
        Tree.MethodDeclaration listGet, Tree.MethodDeclaration emptySelect, Tree.AttributeDeclaration emptyPaired,
        Slice spanFrom, Slice spanTo, Slice span, Slice measure,
        LastIndex lastIndex, Window initial, Window terminal, PositionQuery defines, PositionQuery getFromLast,
        IndexSearch firstIndexWhere, IndexSearch lastIndexWhere, IndexesWhere indexesWhere,
        Trim trimLeading, Trim trimTrailing, Trim trim, Sort sort, Tails tails, ViewNavigation viewNavigation, Reversal reversal,
        VerifiedListCollect collect, CollectRefinements collectRefinements, Leading leading, TupleConversion tupleConversion,
        VerifiedSequenceJoins joins, SpanBody spanBody, Split split, VerifiedIndexedOwners indexed,
        Function tupleSpan, Function tupleSpanFrom, Function tupleSpanTo, Function tupleMeasure) {
    public record Split(Function root, Function sequential, Tree.MethodDeclaration sequence, Tree.MethodDeclaration empty,
                        Tree.Tuple sequencePair) {
        public List<Function> declarations() {
            return List.of(root, sequential, sequence.getDeclarationModel(), empty.getDeclarationModel());
        }
    }
    public record TupleConversion(Function inherited, Function sequenceSlot, Function arrayOverride, Function tuple,
                                  Tree.Term sequence, Tree.Term arraySequence) {
        public Set<Declaration> declarations() {
            return Set.of(inherited, sequenceSlot, arrayOverride, tuple);
        }
    }
    public record Leading(Function root, Function tuple, Tree.MethodDeclaration sequence, Tree.MethodDeclaration empty) {
        public Set<Declaration> declarations() {
            return Set.of(root, tuple, sequence.getDeclarationModel(), empty.getDeclarationModel());
        }
    }
    public record CollectRefinements(VerifiedListCollect.SequenceBody sequence, Tree.MethodDefinition arraySequence,
                                      Tree.Assertion nonempty, Tree.Variable result, Tree.InvocationExpression delegate,
                                      Tree.MethodDeclaration empty) {}
    public record PositionQuery(Function root, Function list, Function empty) {}
    public record IndexSearch(Tree.MethodDefinition list, Tree.MethodDeclaration empty) {
        public Function root() { return list.getDeclarationModel(); }
    }
    public record IndexesWhere(Tree.MethodDeclaration list, Tree.MethodDeclaration empty,
                               Tree.SequenceEnumeration comprehension, Tree.Term size) {
        public Function root() { return list.getDeclarationModel(); }
    }
    public record TrimRange(Tree.RangeOp syntax, boolean reverse) {}
    public record Trim(Tree.MethodDefinition list, Tree.MethodDeclaration sequential, Tree.MethodDeclaration empty,
                       Tree.InvocationExpression superCall, List<TrimRange> ranges) {
        public Trim { ranges = List.copyOf(ranges); }
        public Function root() { return list.getDeclarationModel(); }
    }
    public record LastIndex(Value root, Tree.AttributeDeclaration sequence, Tree.AttributeDeclaration empty) {}
    public record Tails(Owner subsequence, Value rest, Value exceptLast,
                        Tree.Assertion bounds, Set<Tree.Assertion> nullAssertions) {
        public boolean isSlot(Declaration declaration) { return declaration == rest || declaration == exceptLast; }
    }
    public record Reversal(Value slot, Value sequenceReverse, Owner reverse, Function span, Tree.MethodDeclaration outerIndex,
                           Tree.MethodDefinition getElement, Tree.Assertion nullAssertion,
                           Tree.SpecifierStatement iterator, Tree.Variable cursorOwner,
                           Tree.ObjectExpression cursor, Tree.AttributeDeclaration cursorIndex,
                           Tree.SpecifierStatement next, Tree.DefaultOp nextChoice) {}
    public record Sublist(Function root, Function sequential, Function sequence, Function empty, Function subsequence) {
        public List<Function> declarations() {
            return subsequence == null ? List.of(root, sequential, sequence, empty)
                    : List.of(root, sequential, sequence, empty, subsequence);
        }
    }
    public record ViewNavigation(List<Sublist> sublists, Owner integerClamps,
                                 Map<Tree.InvocationExpression, List<Tree.SpecifiedArgument>> namedBounds) {
        public ViewNavigation {
            sublists = List.copyOf(sublists);
            namedBounds = Map.copyOf(namedBounds);
        }
        public Function sublist() { return sublists.getFirst().root(); }
        public boolean isSublistSlot(Declaration declaration) {
            return sublists.stream().anyMatch(sublist -> sublist.root() == declaration);
        }
    }
    public record SequenceSort(Tree.MethodDefinition method, Tree.AttributeDeclaration copy,
                               Tree.InvocationExpression constructor, Tree.ExpressionStatement sortInPlace,
                               Tree.Return result) {}
    public record Sort(Function root, SequenceSort sequence, Tree.MethodDefinition arraySequence, Tree.MethodDeclaration empty,
                       Tree.Assertion nonempty) {}
    public record Window(Function root, Tree.MethodDeclaration sequential, Tree.MethodDeclaration empty, Slice delegate) {}
    public record SpanBody(Tree.MethodDefinition method, List<SpanCopy> copies) {
        public SpanBody { copies = List.copyOf(copies); }
    }
    public record SpanCopy(Tree.InvocationExpression wrap, Tree.InvocationExpression array) {}
    public record SliceCopy(Tree.IndexExpression backingRange, Tree.InvocationExpression construction) {}
    public record Slice(Function root, Function list, Function sequence, Function arraySequence, Function empty, Function array,
                        List<SliceCopy> copies) {
        public Slice { copies = List.copyOf(copies); }
    }

    public List<Slice> slices() { return List.of(spanFrom, spanTo, span, measure); }
    public List<Window> windows() { return List.of(initial, terminal); }
    public List<IndexSearch> indexSearches() { return List.of(firstIndexWhere, lastIndexWhere); }
    public List<Trim> trims() { return List.of(trimLeading, trimTrailing, trim); }

    enum SliceShape {
        SUFFIX, PREFIX, SPAN, MEASURE
    }

    public record Pin(String name, int bytes, String sha256) {
        public String source() { return LanguageBootstrap.ROOT + "ceylon/language/" + name + ".ceylon"; }
    }
    public static final List<Pin> PINS = List.of(
        new Pin("ArraySequence",4337,"bd86995868f7a4b0697dee08a5ef9a142a4209b470299a2094a053ea6a474e93"),
        new Pin("Sequence",15465,"fa24314b136af27f6f336f295f95636acef606d32acacb998438b8a6d780e348"),
        new Pin("Sequential",8147,"34c1a9f4aaddd0d12a99b65933bd3962033742b35e9baed436604f8789c443b6"),
        new Pin("Empty",7676,"56e17c397e31331695cac8347a8b844ec56c5194699a1531ce27ea7e7ec420ff"),
        new Pin("List",29399,"05280bc8994f8b6e6b8e5570a574b855c3c8e97a6fcb25080366d343de2be723"),
        new Pin("Ranged",6846,"4723994b2dc4ae87b34ea1464a7bb9780ef2e81a7d964d48d9ae46b9d78366ea"),
        new Pin("Correspondence",6984,"d29dfc1507eb0f66a45acfb903d7cabcfb9f805aecb10f0eaaec53f3b8d68284"),
        new Pin("Integer",17980,"c76d6697c08e19a8844fa13b570808f03e3c82a66529f35b930f5764ba273f4b"),
        new Pin("Tuple",6689,"e5a4d7eb5f893c0626e243531c6770edfb4c5532084f1765c124a1d3315f0735"),
        new Pin("Singleton",8032,"9ad8644ef76c735bcf5d0dbe0263551eeae6508b86d6ce8a2c9d10d4861141b3"));

    public record Owner(CheckedUnit unit, Tree.Declaration syntax, ClassOrInterface declaration,
                        List<Tree.Statement> bodies) {
        public Owner { bodies = List.copyOf(bodies); }
    }
    static VerifiedSequences verified(List<CheckedUnit> units, Module module, VerifiedArray array) {
        var pkg = module.getPackage("ceylon.language");
        var arraySequence = owner(units, pkg, "ArraySequence", "ArraySequence",
                "iterator","size","first","last","getFromFirst","each","count","any","every","find","findLast","reduce",
                "spanFrom","spanTo","span","measure","collect","sort","tuple");
        var sequence = owner(units, pkg, "Sequence", "Sequence", "empty","sequence","shorterThan","longerThan","lastIndex",
                "rest","exceptLast","reversed","getElement","span","spanFrom","spanTo","measure","sublist","sublistFrom","sublistTo","collect","sort","withLeading","tuple","slice");
        var sequential = owner(units, pkg, "Sequential", "Sequential", "initial", "terminal", "trimLeading", "trimTrailing", "trim");
        var empty = owner(units, pkg, "Empty", "Empty", "iterator","size","empty","first","last","getFromFirst",
                "each","count","any","every","find","reduce","fold","filter","map","coalesced","defaultNullElements","sequence",
                "spanFrom","spanTo","span","measure","defines","getFromLast","collect","lastIndex","initial","terminal",
                "firstIndexWhere","lastIndexWhere","indexesWhere","trimLeading","trimTrailing","trim","sort","skip","take",
                "rest","exceptLast","reversed","sublist","sublistFrom","sublistTo","withLeading","select","chain","slice","paired","indexed");
        var singleton = owner(units, pkg, "Singleton", "Singleton", "iterator", "indexed");
        var iterable = (Interface) pkg.getDirectMember("Iterable", null, false);
        VerifiedStreamChain.verifyEmpty((Tree.MethodDeclaration) body(empty, "chain"), iterable);
        var emptySelect = (Tree.MethodDeclaration) body(empty, "select");
        var selection = emptySelect.getDeclarationModel();
        var selectionUnit = selection.getUnit();
        require(selection.isShared() && selection.isActual() && !selection.isFormal() && !selection.isDefault()
                && selection.getTypeParameters().isEmpty() && selection.getParameterLists().size() == 1
                && selection.getRefinedDeclaration() == selectionUnit.getIterableDeclaration().getDirectMember("select",null,false)
                && selection.getType().isExactly(selectionUnit.getEmptyType())
                && emptySelect.getSpecifierExpression().getExpression().getTerm() instanceof Tree.This);
        VerifiedStreamUnit.verifyPredicate(selection, selectionUnit.getNothingType());
        for (var name : List.of("take", "skip")) {
            var root = selectionUnit.getIterableDeclaration().getDirectMember(name, null, false);
            var refinement = (Tree.MethodDeclaration) body(empty, name);
            var method = refinement.getDeclarationModel();
            require(method.isShared() && method.isActual() && !method.isFormal() && !method.isDefault()
                    && method.getRefinedDeclaration() == root && method.getType().isExactly(selectionUnit.getEmptyType())
                    && method.getTypeParameters().isEmpty() && method.getParameterLists().size() == 1
                    && method.getFirstParameterList().getParameters().size() == 1
                    && method.getFirstParameterList().getParameters().getFirst().getType().isExactly(selectionUnit.getIntegerType())
                    && refinement.getSpecifierExpression().getExpression().getTerm() instanceof Tree.This);
            for (var owner : List.of(arraySequence, sequence, sequential))
                require(owner.declaration().getMember(name, null, false) == root);
        }
        var list = owner(units, pkg, "List", "List",
                "longerThan","shorterThan","findLast","defines","getFromLast","firstIndexWhere","lastIndexWhere","indexesWhere",
                "trimLeading","trimTrailing","trim","get");
        require(empty.declaration().getMember("findLast", null, false)
                == list.declaration().getDirectMember("findLast", null, false));
        var get = (Tree.MethodDeclaration) list.bodies().getLast();
        var lookup = get.getDeclarationModel();
        var index = lookup.getFirstParameterList().getParameters().getFirst().getModel();
        var delegate = (Tree.InvocationExpression) get.getSpecifierExpression().getExpression().getTerm();
        var primary = (Tree.BaseMemberExpression) delegate.getPrimary();
        var argument = (Tree.ListedArgument) delegate.getPositionalArgumentList().getPositionalArguments().getFirst();
        var unit = get.getUnit();
        require(lookup.isShared() && lookup.isActual() && !lookup.isDefault() && !lookup.isFormal()
                && lookup.getTypeParameters().isEmpty() && lookup.getParameterLists().size() == 1
                && lookup.getFirstParameterList().getParameters().size() == 1
                && index.getType().isExactly(unit.getIntegerType())
                && lookup.getType().isExactly(unit.getOptionalType(list.declaration().getTypeParameters().getFirst().getType()))
                && primary.getDeclaration() == list.declaration().getDirectMember("getFromFirst", null, false)
                && delegate.getPositionalArgumentList().getPositionalArguments().size() == 1
                && ((Tree.BaseMemberExpression) argument.getExpression().getTerm()).getDeclaration() == index);
        var emptyObject = owner(units, pkg, "Empty", "empty");
        var emptyIterator = owner(units, pkg, "Empty", "emptyIterator", "next");
        var constructor = (Tree.ClassDefinition) arraySequence.syntax();
        var backing = (Tree.AttributeDeclaration) constructor.getClassBody().getStatements().getFirst();
        verifyChainPredicateRefinements(iterable, empty, arraySequence, array, backing);
        var assertion = (Tree.Assertion) constructor.getClassBody().getStatements().get(1);
        var arraySequenceMethod = (Function) array.declaration().getDirectMember("sequence", null, false);
        require(backing.getDeclarationModel().getType().getDeclaration() == array.declaration()
                && arraySequence.declaration().getType().getSupertype(sequence.declaration()) != null
                && emptyObject.declaration().getType().getSupertype(empty.declaration()) != null
                && empty.declaration().getType().getSupertype(sequential.declaration()) != null
                && arraySequenceMethod.getContainer() == array.declaration() && arraySequenceMethod.isNative()
                && arraySequenceMethod.isShared() && arraySequenceMethod.isActual()
                && arraySequenceMethod.getTypeParameters().isEmpty() && arraySequenceMethod.getParameterLists().size() == 1
                && arraySequenceMethod.getFirstParameterList().getParameters().isEmpty()
                && arraySequenceMethod.getType().getSupertype(sequential.declaration()) != null);
        var nullAssertions = new HashSet<Tree.Assertion>();
        for (var body : arraySequence.bodies()) body.visit(new org.eclipse.ceylon.compiler.typechecker.tree.Visitor() {
            @Override public void visit(Tree.Assertion node) {
                if (node.getConditionList().getConditions().getFirst() instanceof Tree.IsCondition) nullAssertions.add(node);
            }
        });
        require(nullAssertions.size() == 3);
        var lastIndex = verifyLastIndex(list, sequence, empty);
        var spanFrom = slice("spanFrom", SliceShape.SUFFIX, list, arraySequence, sequence, empty, array, backing);
        var spanTo = slice("spanTo", SliceShape.PREFIX, list, arraySequence, sequence, empty, array, backing);
        var span = slice("span", SliceShape.SPAN, list, arraySequence, sequence, empty, array, backing);
        var measure = slice("measure", SliceShape.MEASURE, list, arraySequence, sequence, empty, array, backing);
        var initial = verifyWindow("initial", list, sequential, empty, spanTo, true);
        var terminal = verifyWindow("terminal", list, sequential, empty, spanFrom, false);
        var defines = positionQuery("defines", unit.getCorrespondenceDeclaration(), list, empty, unit.getBooleanType(), unit.getBooleanType());
        var getFromLast = positionQuery("getFromLast", list.declaration(), list, empty, lookup.getType(), unit.getNullType());
        var firstIndexWhere = verifyIndexSearch("firstIndexWhere", list, empty, false);
        var lastIndexWhere = verifyIndexSearch("lastIndexWhere", list, empty, true);
        var indexesWhere = verifyIndexesWhere(list, empty);
        var trimLeading = verifyTrim("trimLeading", list, sequential, empty, false);
        var trimTrailing = verifyTrim("trimTrailing", list, sequential, empty, true);
        var trim = verifyTrim("trim", list, sequential, empty, false);
        require(defines.root().isFormal() && defines.list().isActual() && !getFromLast.list().isActual());
        for (var owner : List.of(arraySequence, sequence, sequential)) {
            require(owner.declaration().getDirectMember("defines", null, false) == null
                    && owner.declaration().getDirectMember("getFromLast", null, false) == null
                    && owner.declaration().getDirectMember("firstIndexWhere", null, false) == null
                    && owner.declaration().getDirectMember("lastIndexWhere", null, false) == null
                    && owner.declaration().getDirectMember("indexesWhere", null, false) == null);
        }
        for (var owner : List.of(arraySequence, sequence))
            require(owner.declaration().getDirectMember("initial", null, false) == null
                    && owner.declaration().getDirectMember("terminal", null, false) == null
                    && owner.declaration().getDirectMember("trimLeading", null, false) == null
                    && owner.declaration().getDirectMember("trimTrailing", null, false) == null
                    && owner.declaration().getDirectMember("trim", null, false) == null);
        require(arraySequence.declaration().getDirectMember("lastIndex", null, false) == null
                && sequential.declaration().getDirectMember("lastIndex", null, false) == null);
        var collect = VerifiedListCollect.verify(list, arraySequence, emptyIterator, array);
        var tails = verifyTails(sequence, sequential, empty);
        var viewNavigation = verifyViewNavigation(units, pkg, list, sequential, sequence, arraySequence, empty, tails, span);
        var reversal = verifyReversal(sequence, sequential, empty, List.of(arraySequence, tails.subsequence()));
        var spanBody = verifySpanBody(sequence, arraySequence, array, span, viewNavigation.sublists().getFirst(), reversal);
        verifyDirectionalBodies(sequence, span, spanTo, spanFrom, measure);
        var split = verifySplit(list, sequential, sequence, empty, arraySequence);
        return new VerifiedSequences(arraySequence, sequence, sequential, empty, list, emptyObject, emptyIterator,
                backing, assertion, Set.copyOf(nullAssertions), arraySequenceMethod, get, emptySelect,
                VerifiedAdjacentPairs.verifyEmpty((Tree.AttributeDeclaration) body(empty, "paired"), iterable), spanFrom, spanTo, span, measure,
                lastIndex, initial, terminal, defines, getFromLast, firstIndexWhere, lastIndexWhere, indexesWhere,
                trimLeading, trimTrailing, trim, verifySort(arraySequence, sequence, empty, array, backing),
                tails, viewNavigation, reversal, collect,
                collectRefinements(collect, list, sequence, arraySequence, empty, array, backing),
                verifyLeading(sequential, sequence, empty), verifyTupleConversion(sequential, sequence, arraySequence, array, backing),
                VerifiedSequenceJoins.verify(sequence, sequential, empty, arraySequence, viewNavigation.sublists().getFirst(), reversal, span, spanTo, spanFrom, measure, split),
                spanBody, split, VerifiedIndexedOwners.verify(empty, singleton, iterable),
                verifyTupleSlice(unit, span, 2), verifyTupleSlice(unit, spanFrom, 1), verifyTupleSlice(unit, spanTo, 1),
                verifyTupleSlice(unit, measure, 2));
    }

    private static Function verifyTupleSlice(Unit unit, Slice slice, int arity) {
        var tuple = unit.getTupleDeclaration();
        var member = (Function) tuple.getDirectMember(slice.root().getName(), null, false);
        require(member.isShared() && member.isActual() && member.isNative() && !member.isFormal()
                && member.getRefinedDeclaration() == slice.root() && member.getTypeParameters().isEmpty()
                && member.getParameterLists().size() == 1 && member.getFirstParameterList().getParameters().size() == arity
                && member.getType().isExactly(unit.getSequentialType(tuple.getTypeParameters().getFirst().getType())));
        for (var bound : member.getFirstParameterList().getParameters())
            require(!bound.isDefaulted() && !bound.isSequenced() && bound.getType().isExactly(unit.getIntegerType()));
        return member;
    }

    private static Split verifySplit(Owner list, Owner sequential, Owner sequence, Owner empty, Owner arraySequence) {
        var root = (Function) list.declaration().getDirectMember("slice", null, false);
        var widened = (Function) sequential.declaration().getDirectMember("slice", null, false);
        var full = (Tree.MethodDeclaration) body(sequence, "slice");
        var vacant = (Tree.MethodDeclaration) body(empty, "slice");
        var unit = root.getUnit();
        for (var member : List.of(root, widened, full.getDeclarationModel(), vacant.getDeclarationModel())) {
            require(member.getRefinedDeclaration() == root && member.isShared() && !member.isFormal()
                    && member.isActual() == (member != root) && member.isDefault() == (member != vacant.getDeclarationModel())
                    && member.getTypeParameters().isEmpty() && member.getParameterLists().size() == 1
                    && member.getFirstParameterList().getParameters().size() == 1);
            var index = member.getFirstParameterList().getParameters().getFirst();
            require(index.getType().isExactly(unit.getIntegerType()) && !index.isDefaulted() && !index.isSequenced());
        }
        require(arraySequence.declaration().getDirectMember("slice", null, false) == null
                && arraySequence.declaration().getMember("slice", null, false) == full.getDeclarationModel());
        var tuple = unit.getTupleDeclaration();
        require(tuple.getDirectMember("slice", null, false) == null
                && tuple.getMember("slice", null, false) == full.getDeclarationModel());
        requireSplitType(root, list.declaration().getType());
        requireSplitType(widened, unit.getSequentialType(sequential.declaration().getTypeParameters().getFirst().getType()));
        requireSplitType(full.getDeclarationModel(), unit.getSequentialType(sequence.declaration().getTypeParameters().getFirst().getType()));
        requireSplitType(vacant.getDeclarationModel(), unit.getEmptyType());

        var pair = splitPair(full);
        var prefix = (Tree.IndexExpression) splitPosition(pair, 0);
        var suffix = (Tree.IndexExpression) splitPosition(pair, 1);
        require(!prefix.getAssigned() && !suffix.getAssigned()
                && prefix.getPrimary() instanceof Tree.This && suffix.getPrimary() instanceof Tree.This);
        var to = (Tree.ElementRange) prefix.getElementOrRange();
        var from = (Tree.ElementRange) suffix.getElementOrRange();
        require(to.getLowerBound() == null && to.getLength() == null
                && from.getUpperBound() == null && from.getLength() == null);
        var difference = (Tree.DifferenceOp) to.getUpperBound().getTerm();
        var index = full.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel();
        require(reads(difference.getLeftTerm(), index) && difference.getRightTerm() instanceof Tree.NaturalLiteral one
                && one.getText().equals("1") && matchesEndpoint(from.getLowerBound(), index));
        var emptyPair = splitPair(vacant);
        require(splitPosition(emptyPair, 0) instanceof Tree.This && splitPosition(emptyPair, 1) instanceof Tree.This);
        return new Split(root, widened, full, vacant, pair);
    }

    private static void requireSplitType(Function method, Type position) {
        require(method.getType().isExactly(method.getUnit().getTupleType(List.of(position, position), null, -1)));
    }

    private static Tree.Tuple splitPair(Tree.MethodDeclaration method) {
        var pair = (Tree.Tuple) method.getSpecifierExpression().getExpression().getTerm();
        require(pair.getTypeModel().isExactly(method.getDeclarationModel().getType())
                && pair.getSequencedArgument().getPositionalArguments().size() == 2);
        return pair;
    }

    private static Tree.Term splitPosition(Tree.Tuple pair, int index) {
        return ((Tree.ListedArgument) pair.getSequencedArgument().getPositionalArguments().get(index)).getExpression().getTerm();
    }

    private static void verifyChainPredicateRefinements(Interface iterable, Owner empty, Owner arraySequence,
                                                        VerifiedArray array, Tree.AttributeDeclaration backing) {
        var unit = iterable.getUnit();
        var element = arraySequence.declaration().getTypeParameters().getFirst().getType();
        for (var name : List.of("any", "every", "count", "find", "findLast")) {
            var slot = iterable.getDirectMember(name, null, false);
            var onArray = (Tree.SpecifierStatement) body(arraySequence, name);
            var arrayMethod = (Function) onArray.getDeclaration();
            boolean search = name.equals("find") || name.equals("findLast");
            var result = search ? unit.getOptionalType(element) : name.equals("count") ? unit.getIntegerType() : unit.getBooleanType();
            var input = search ? ModelUtil.intersectionType(element, unit.getObjectType(), unit) : element;
            verifyChainQueryRefinement(arrayMethod, slot, result);
            var callback = VerifiedStreamUnit.verifyPredicate(arrayMethod, input);
            var invocation = (Tree.InvocationExpression) onArray.getSpecifierExpression().getExpression().getTerm();
            var member = (Tree.QualifiedMemberExpression) invocation.getPrimary();
            require(member.getMemberOperator() instanceof Tree.MemberOp
                    && member.getDeclaration() == array.declaration().getDirectMember(name, null, false)
                    && reads(member.getPrimary(), backing.getDeclarationModel()) && onlyReads(invocation, callback));
            if (name.equals("findLast")) continue;
            var onEmpty = (Tree.MethodDeclaration) body(empty, name);
            var emptyMethod = onEmpty.getDeclarationModel();
            verifyChainQueryRefinement(emptyMethod, slot, search ? unit.getNullType() : result);
            VerifiedStreamUnit.verifyPredicate(emptyMethod, unit.getNothingType());
            var constant = onEmpty.getSpecifierExpression().getExpression().getTerm();
            require(switch (name) {
                case "find" -> reads(constant, unit.getNullValueDeclaration());
                case "count" -> isZero(constant);
                case "every" -> reads(constant, unit.getTrueValueDeclaration());
                default -> reads(constant, unit.getFalseValueDeclaration());
            });
        }
    }

    private static void verifyChainQueryRefinement(Function method, Declaration slot, Type result) {
        require(method.isActual() && method.getRefinedDeclaration() == slot
                && method.getType().isExactly(result) && method.getTypeParameters().isEmpty()
                && method.getParameterLists().size() == 1);
    }

    private static TupleConversion verifyTupleConversion(Owner sequential, Owner sequence, Owner arraySequence, VerifiedArray array,
                                                         Tree.AttributeDeclaration backing) {
        var onSequence = (Tree.MethodDeclaration) body(sequence, "tuple");
        var onArray = (Tree.SpecifierStatement) body(arraySequence, "tuple");
        var sequenceSlot = onSequence.getDeclarationModel();
        var inherited = (Function) sequential.declaration().getDirectMember("tuple", null, false);
        var arrayOverride = (Function) onArray.getDeclaration();
        var unit = sequenceSlot.getUnit();
        var tuple = (Function) unit.getTupleDeclaration().getDirectMember("tuple", null, false);
        var nativeConversion = sequence.declaration().getUnit().getPackage().getDirectMember("arrayToTuple", null, false);
        require(inherited.isShared() && inherited.isFormal()
                && sequenceSlot.isDefault() && !sequenceSlot.isFormal()
                && tuple.isNative() && nativeConversion.isNative());
        for (var slot : List.of(inherited, sequenceSlot, arrayOverride, tuple)) {
            var owner = (ClassOrInterface) slot.getContainer();
            var element = owner.getTypeParameters().getFirst().getType();
            var result = slot == inherited ? unit.getSequentialType(element) : unit.getSequenceType(element);
            require(slot.isShared() && (slot == inherited || slot.isActual()) && slot.getRefinedDeclaration() == inherited
                    && slot.getTypeParameters().isEmpty() && slot.getParameterLists().size() == 1
                    && slot.getFirstParameterList().getParameters().isEmpty()
                    && slot.getType().isExactly(result));
        }
        var sequenceConversion = onSequence.getSpecifierExpression().getExpression().getTerm();
        var arrayConversion = onArray.getSpecifierExpression().getExpression().getTerm();
        require(singleArgument(singleArgument(sequenceConversion, nativeConversion), array.declaration()) instanceof Tree.This
                && reads(singleArgument(arrayConversion, nativeConversion), backing.getDeclarationModel()));
        return new TupleConversion(inherited, sequenceSlot, arrayOverride, tuple, sequenceConversion, arrayConversion);
    }

    private static Tree.Term singleArgument(Tree.Term term, Declaration target) {
        require(term instanceof Tree.InvocationExpression);
        var call = (Tree.InvocationExpression) term;
        require(call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member && member.getDeclaration() == target
                && call.getNamedArgumentList() == null && call.getPositionalArgumentList() != null);
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        require(arguments.size() == 1 && arguments.getFirst() instanceof Tree.ListedArgument);
        return ((Tree.ListedArgument) arguments.getFirst()).getExpression().getTerm();
    }

    private static Leading verifyLeading(Owner sequential, Owner sequence, Owner empty) {
        var root = (Function) sequential.declaration().getDirectMember("withLeading", null, false);
        var tuple = (Function) root.getUnit().getTupleDeclaration().getDirectMember("withLeading", null, false);
        var onSequence = (Tree.MethodDeclaration) body(sequence, "withLeading");
        var onEmpty = (Tree.MethodDeclaration) body(empty, "withLeading");
        require(root.isFormal() && tuple.isNative() && tuple.getRefinedDeclaration() == root);
        for (var method : List.of(onSequence, onEmpty)) {
            boolean spread = method == onSequence;
            var member = method.getDeclarationModel();
            require(member.isActual() && member.isDefault() == spread && member.getRefinedDeclaration() == root
                    && member.getTypeParameters().size() == 1 && member.getParameterLists().size() == 1);
            var parameter = member.getFirstParameterList().getParameters().getFirst().getModel();
            var literal = (Tree.Tuple) method.getSpecifierExpression().getExpression().getTerm();
            var arguments = literal.getSequencedArgument().getPositionalArguments();
            require(arguments.size() == (spread ? 2 : 1)
                    && arguments.getFirst() instanceof Tree.ListedArgument head && reads(head.getExpression().getTerm(), parameter)
                    && (!spread || arguments.getLast() instanceof Tree.SpreadArgument tail
                        && tail.getExpression().getTerm() instanceof Tree.This));
        }
        return new Leading(root, tuple, onSequence, onEmpty);
    }

    public static Reversal verifiedExportReversal(VerifiedLanguageSourceSet.Result selection) {
        var units = selection.units().stream().map(VerifiedLanguageSourceSet.UnitResult::unit).toList();
        var pkg = selection.graph().unit("language/src/ceylon/language/Sequence.ceylon").unit().compilationUnit().getUnit().getPackage();
        return verifyReversal(owner(units, pkg, "Sequence", "Sequence", "reversed", "getElement"),
                owner(units, pkg, "Sequential", "Sequential", "reversed"),
                owner(units, pkg, "Empty", "Empty", "reversed"), List.of());
    }

    private static Reversal verifyReversal(Owner sequence, Owner sequential, Owner empty, List<Owner> inherited) {
        var slot = (Value) sequential.declaration().getDirectMember("reversed", null, false);
        var nested = (org.eclipse.ceylon.model.typechecker.model.Class)
                sequence.declaration().getDirectMember("Reverse", null, false);
        var syntax = (Tree.ClassDefinition) ((Tree.InterfaceDefinition) sequence.syntax()).getInterfaceBody().getStatements()
                .stream().filter(statement -> declaration(statement) == nested).findFirst().orElseThrow();
        var statements = syntax.getClassBody().getStatements();
        var bodies = new ArrayList<Tree.Statement>();
        for (var name : List.of("size", "first", "last", "reversed", "getFromFirst", "span", "iterator", "outerIndex")) {
            var member = nested.getDirectMember(name, null, false);
            require(member != null && member.getContainer() == nested && (member.isActual() || name.equals("outerIndex")));
            bodies.add(statements.stream().filter(statement -> declaration(statement) == member).findFirst().orElseThrow());
        }
        var reverse = new Owner(sequence.unit(), syntax, nested, bodies);
        var unit = syntax.getUnit();
        var element = sequence.declaration().getTypeParameters().getFirst().getType();
        var sequenceReverse = (Value) declaration(body(sequence, "reversed"));
        var emptyReverse = (Tree.AttributeDeclaration) body(empty, "reversed");
        var tuple = unit.getTupleDeclaration();
        require(nested.getContainer() == sequence.declaration()
                && nested.getType().getSupertype(sequence.declaration()).isExactly(unit.getSequenceType(element))
                && nested.getParameterList().getParameters().isEmpty()
                && sequenceReverse.isDefault() && sequenceReverse.getType().isExactly(unit.getSequenceType(element))
                && sequenceReverse.getRefinedDeclaration() == slot.getRefinedDeclaration()
                && tuple.getDirectMember("reversed", null, false) == null
                && tuple.getMember("reversed", null, false) == sequenceReverse
                && emptyReverse.getDeclarationModel().getType().isExactly(unit.getEmptyType())
                && emptyReverse.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.This);
        for (var owner : inherited)
            require(owner.declaration().getMember("reversed", null, false) == sequenceReverse);
        var create = (Tree.InvocationExpression) ((Tree.AttributeDeclaration) body(sequence, "reversed"))
                .getSpecifierOrInitializerExpression().getExpression().getTerm();
        require(((Tree.BaseTypeExpression) create.getPrimary()).getDeclaration() == nested);
        var getElement = (Tree.MethodDefinition) body(sequence, "getElement");
        var getElementModel = getElement.getDeclarationModel();
        require(!getElementModel.isShared() && getElementModel.getType().isExactly(element)
                && getElementModel.getFirstParameterList().getParameters().getFirst().getType().isExactly(unit.getIntegerType()));
        var read = (Tree.IfStatement) getElement.getBlock().getStatements().getFirst();
        var exists = (Tree.ExistsCondition) read.getIfClause().getConditionList().getConditions().getFirst();
        var readCall = (Tree.InvocationExpression) ((Tree.Variable) exists.getVariable()).getSpecifierExpression().getExpression().getTerm();
        require(((Tree.BaseMemberExpression) readCall.getPrimary()).getDeclaration()
                == sequence.declaration().getMember("getFromFirst", null, false));
        var assertion = (Tree.Assertion) read.getElseClause().getBlock().getStatements().getFirst();
        var test = (Tree.IsCondition) assertion.getConditionList().getConditions().getFirst();
        require(test.getType().getTypeModel().isExactly(element));
        var iterator = (Tree.SpecifierStatement) body(reverse, "iterator");
        var let = (Tree.LetExpression) iterator.getSpecifierExpression().getExpression().getTerm();
        var cursorOwner = (Tree.Variable) let.getLetClause().getVariables().getFirst();
        require(cursorOwner.getSpecifierExpression().getExpression().getTerm() instanceof Tree.Outer);
        var cursor = (Tree.ObjectExpression) let.getLetClause().getExpression().getTerm();
        var index = (Tree.AttributeDeclaration) cursor.getClassBody().getStatements().getFirst();
        var init = (Tree.InvocationExpression) index.getSpecifierOrInitializerExpression().getExpression().getTerm();
        var outerIndex = (Tree.MethodDeclaration) body(reverse, "outerIndex");
        require(index.getDeclarationModel().isVariable() && !outerIndex.getDeclarationModel().isShared()
                && ((Tree.BaseMemberExpression) init.getPrimary()).getDeclaration() == outerIndex.getDeclarationModel());
        var span = (Tree.SpecifierStatement) body(reverse, "span");
        var spanModel = (Function) span.getDeclaration();
        var spanRead = (Tree.IndexExpression) span.getSpecifierExpression().getExpression().getTerm();
        var bounds = (Tree.ElementRange) spanRead.getElementOrRange();
        require(spanModel.getRefinedDeclaration() == sequence.declaration().getMember("span", null, false).getRefinedDeclaration()
                && requiredIntegers(spanModel, 2, unit.getIntegerType())
                && spanModel.getType().isExactly(unit.getSequentialType(element))
                && spanRead.getPrimary() instanceof Tree.Outer && bounds.getLength() == null);
        var translatedBounds = List.of(bounds.getLowerBound(), bounds.getUpperBound());
        for (int i = 0; i < translatedBounds.size(); i++) {
            var translation = (Tree.InvocationExpression) translatedBounds.get(i).getTerm();
            var bound = (Tree.ListedArgument) translation.getPositionalArgumentList().getPositionalArguments().getFirst();
            require(((Tree.BaseMemberExpression) translation.getPrimary()).getDeclaration() == outerIndex.getDeclarationModel()
                    && translation.getPositionalArgumentList().getPositionalArguments().size() == 1
                    && reads(bound.getExpression().getTerm(), spanModel.getFirstParameterList().getParameters().get(i).getModel()));
        }
        var next = (Tree.SpecifierStatement) cursor.getClassBody().getStatements().get(1);
        var choice = (Tree.DefaultOp) next.getSpecifierExpression().getExpression().getTerm();
        var cutoff = (Tree.ThenOp) choice.getLeftTerm();
        require(((Tree.BaseMemberExpression) cutoff.getRightTerm()).getDeclaration() == unit.getLanguageModuleDeclaration("finished"));
        var pull = (Tree.InvocationExpression) choice.getRightTerm();
        var target = (Tree.QualifiedMemberExpression) pull.getPrimary();
        var position = (Tree.ListedArgument) pull.getPositionalArgumentList().getPositionalArguments().getFirst();
        var decrement = (Tree.PostfixDecrementOp) position.getExpression().getTerm();
        require(target.getDeclaration() == getElementModel
                && ((Tree.BaseMemberExpression) target.getPrimary()).getDeclaration() == cursorOwner.getDeclarationModel()
                && ((Tree.BaseMemberExpression) decrement.getTerm()).getDeclaration() == index.getDeclarationModel());
        return new Reversal(slot, sequenceReverse, reverse, spanModel, outerIndex, getElement, assertion, iterator, cursorOwner, cursor, index, next, choice);
    }

    private static Tails verifyTails(Owner sequence, Owner sequential, Owner empty) {
        var nested = (org.eclipse.ceylon.model.typechecker.model.Class)
                sequence.declaration().getDirectMember("Subsequence", null, false);
        var syntax = (Tree.ClassDefinition) ((Tree.InterfaceDefinition) sequence.syntax()).getInterfaceBody().getStatements()
                .stream().filter(statement -> declaration(statement) == nested).findFirst().orElseThrow();
        var statements = syntax.getClassBody().getStatements();
        var bounds = (Tree.Assertion) statements.getFirst();
        var names = List.of("first", "last", "size", "rest", "exceptLast", "getFromFirst", "iterator", "sublist", "span");
        var bodies = new ArrayList<Tree.Statement>();
        for (var name : names) {
            var member = nested.getDirectMember(name, null, false);
            require(member != null && member.isActual() && member.getContainer() == nested);
            bodies.add(statements.stream().filter(statement -> declaration(statement) == member).findFirst().orElseThrow());
        }
        var unit = syntax.getUnit();
        var element = sequence.declaration().getTypeParameters().getFirst().getType();
        require(nested.getContainer() == sequence.declaration()
                && nested.getType().getSupertype(sequence.declaration()).isExactly(unit.getSequenceType(element))
                && nested.getParameterList().getParameters().size() == 2
                && nested.getParameterList().getParameters().stream().allMatch(p -> p.getType().isExactly(unit.getIntegerType()))
                && bounds.getConditionList().getConditions().size() == 3);
        var rest = (Value) sequential.declaration().getDirectMember("rest", null, false);
        var exceptLast = (Value) sequential.declaration().getDirectMember("exceptLast", null, false);
        for (var root : List.of(rest, exceptLast)) {
            for (var owner : List.of(sequence.declaration(), nested, empty.declaration())) {
                var member = owner.getDirectMember(root.getName(), null, false);
                require(member.isShared() && member.isActual()
                        && (member.getRefinedDeclaration() == root
                            || member.getRefinedDeclaration() == root.getRefinedDeclaration()));
            }
            var onEmpty = (Tree.AttributeDeclaration) body(empty, root.getName());
            require(onEmpty.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.This);
        }
        var nullAssertions = new HashSet<Tree.Assertion>();
        for (var body : bodies.subList(0, 2)) body.visit(new org.eclipse.ceylon.compiler.typechecker.tree.Visitor() {
            @Override public void visit(Tree.Assertion assertion) {
                var conditions = assertion.getConditionList().getConditions();
                require(conditions.size() == 1 && conditions.getFirst() instanceof Tree.IsCondition test
                        && test.getType().getTypeModel().isExactly(element)
                        && reads(((Tree.Variable) test.getVariable()).getSpecifierExpression()
                                .getExpression().getTerm(), unit.getNullValueDeclaration()));
                nullAssertions.add(assertion);
            }
        });
        require(nullAssertions.size() == 2);
        return new Tails(new Owner(sequence.unit(), syntax, nested, bodies), rest, exceptLast, bounds, Set.copyOf(nullAssertions));
    }

    private static ViewNavigation verifyViewNavigation(List<CheckedUnit> units,
            org.eclipse.ceylon.model.typechecker.model.Package pkg, Owner list, Owner sequential, Owner sequence,
            Owner arraySequence, Owner empty, Tails tails, Slice span) {
        var view = tails.subsequence();
        var integer = owner(units, pkg, "Integer", "Integer", "largest", "smallest");
        var integerType = integer.declaration().getType();
        var clampCalls = new HashMap<Declaration, Integer>();
        for (var body : integer.bodies()) {
            var method = ((Tree.MethodDeclaration) body).getDeclarationModel();
            require(method.isShared() && method.isStatic() && !method.isNative()
                    && method.getType().isExactly(integerType) && requiredIntegers(method, 2, integerType));
            clampCalls.put(method, 0);
        }

        var sublists = new ArrayList<Sublist>();
        for (var name : List.of("sublist", "sublistFrom", "sublistTo")) {
            var root = (Function) list.declaration().getDirectMember(name, null, false);
            var onSequential = (Function) sequential.declaration().getDirectMember(name, null, false);
            var onSequence = (Function) declaration(body(sequence, name));
            var onEmpty = (Function) declaration(body(empty, name));
            var onView = (Function) view.declaration().getDirectMember(name, null, false);
            int arity = name.equals("sublist") ? 2 : 1;
            var slot = new Sublist(root, onSequential, onSequence, onEmpty, onView);
            for (var member : slot.declarations())
                require(member.isShared() && member.getRefinedDeclaration() == root && requiredIntegers(member, arity, integerType));
            require((onView != null) == (arity == 2) && onSequential.isFormal()
                    && arraySequence.declaration().getMember(name, null, false) == onSequence
                    && ((Tree.MethodDeclaration) body(empty, name)).getSpecifierExpression().getExpression().getTerm() instanceof Tree.This);
            sublists.add(slot);
        }

        var viewSpan = (Function) declaration(body(view, "span"));
        require(viewSpan.getRefinedDeclaration() == span.root() && requiredIntegers(viewSpan, 2, integerType));
        var namedBounds = new IdentityHashMap<Tree.InvocationExpression, List<Tree.SpecifiedArgument>>();
        var sublist = sublists.getFirst();
        for (var body : List.of(body(sequence, "sublist"), body(view, "sublist"), body(view, "span"))) {
            body.visit(new org.eclipse.ceylon.compiler.typechecker.tree.Visitor() {
                @Override public void visit(Tree.InvocationExpression node) {
                    var primary = (Tree.StaticMemberOrTypeExpression) node.getPrimary();
                    var target = primary.getDeclaration();
                    if (clampCalls.containsKey(target)) {
                        require(primary instanceof Tree.QualifiedMemberExpression member && member.getStaticMethodReference()
                                && member.getPrimary() instanceof Tree.BaseTypeExpression type && type.getDeclaration() == integer.declaration()
                                && node.getPositionalArgumentList().getPositionalArguments().size() == 2);
                        clampCalls.merge(target, 1, Integer::sum);
                    } else {
                        require(target == tails.subsequence().declaration() && primary instanceof Tree.BaseTypeExpression
                                || (target == span.sequence() || target == sublist.sequence())
                                        && primary instanceof Tree.QualifiedMemberExpression member && member.getPrimary() instanceof Tree.Outer);
                        var args = node.getNamedArgumentList();
                        require(node.getPositionalArgumentList() == null && args != null && args.getSequencedArgument() == null
                                && args.getNamedArguments().size() == 2);
                        var formals = target instanceof Function method ? method.getFirstParameterList().getParameters()
                                : ((org.eclipse.ceylon.model.typechecker.model.Class) target).getParameterList().getParameters();
                        var ordered = new ArrayList<Tree.SpecifiedArgument>();
                        for (int i = 0; i < formals.size(); i++) {
                            var arg = (Tree.SpecifiedArgument) args.getNamedArguments().get(i);
                            require(arg.getParameter() == formals.get(i)
                                    && arg.getIdentifier().getText().equals(i == 0 ? "from" : "to")
                                    && arg.getSpecifierExpression().getExpression().getTypeModel().isExactly(integerType));
                            ordered.add(arg);
                        }
                        namedBounds.put(node, List.copyOf(ordered));
                    }
                    super.visit(node);
                }
            });
        }
        require(namedBounds.size() == 4 && clampCalls.values().stream().allMatch(count -> count == 4));
        return new ViewNavigation(sublists, integer, namedBounds);
    }

    private static boolean requiredIntegers(Function method, int arity, Type integer) {
        return method.getTypeParameters().isEmpty() && method.getParameterLists().size() == 1
                && method.getFirstParameterList().getParameters().size() == arity
                && method.getFirstParameterList().getParameters().stream()
                        .allMatch(p -> !p.isDefaulted() && !p.isSequenced() && p.getType().isExactly(integer));
    }

    private static Sort verifySort(Owner arraySequence, Owner sequence, Owner empty, VerifiedArray array,
                                   Tree.AttributeDeclaration backing) {
        var root = (Function) array.sort().getRefinedDeclaration();
        var defaultMethod = (Tree.MethodDefinition) body(sequence, "sort");
        var contract = defaultMethod.getDeclarationModel();
        var implementation = (Tree.MethodDefinition) body(arraySequence, "sort");
        var refinement = (Tree.MethodDeclaration) body(empty, "sort");
        var concrete = implementation.getDeclarationModel();
        var onEmpty = refinement.getDeclarationModel();
        var unit = root.getUnit();
        require(root.isShared() && root.isDefault() && !root.isActual()
                && root.getContainer() == unit.getIterableDeclaration()
                && contract.isDefault() && !concrete.isDefault() && !onEmpty.isDefault());
        VerifiedArray.verifyComparator(root, unit.getIterableDeclaration().getTypeParameters().getFirst().getType());
        for (var method : List.of(contract, concrete, onEmpty)) {
            var element = method == onEmpty ? unit.getNothingType()
                    : ((ClassOrInterface) method.getContainer()).getTypeParameters().getFirst().getType();
            require(method.isShared() && method.isActual() && !method.isFormal() && method.getRefinedDeclaration() == root
                    && method.getType().isExactly(method == onEmpty ? unit.getEmptyType() : unit.getSequenceType(element)));
            VerifiedArray.verifyComparator(method, element);
        }
        var statements = implementation.getBlock().getStatements();
        var assertion = (Tree.Assertion) statements.getFirst();
        var conditions = assertion.getConditionList().getConditions();
        var condition = (Tree.NonemptyCondition) conditions.getFirst();
        var result = (Tree.Variable) condition.getVariable();
        var delegate = (Tree.InvocationExpression) result.getSpecifierExpression().getExpression().getTerm();
        var receiver = (Tree.QualifiedMemberExpression) delegate.getPrimary();
        var arguments = delegate.getPositionalArgumentList().getPositionalArguments();
        var returned = (Tree.Return) statements.getLast();
        require(statements.size() == 2 && conditions.size() == 1 && !condition.getNot()
                && receiver.getDeclaration() == array.sort() && reads(receiver.getPrimary(), backing.getDeclarationModel())
                && arguments.size() == 1 && arguments.getFirst() instanceof Tree.ListedArgument callback
                && reads(callback.getExpression().getTerm(), concrete.getFirstParameterList().getParameters().getFirst().getModel())
                && result.getDeclarationModel().getType().isExactly(concrete.getType())
                && reads(returned.getExpression().getTerm(), result.getDeclarationModel())
                && refinement.getSpecifierExpression() instanceof Tree.LazySpecifierExpression
                && refinement.getSpecifierExpression().getExpression().getTerm() instanceof Tree.This);
        return new Sort(root, verifySequenceSort(sequence, arraySequence, array, defaultMethod),
                implementation, refinement, assertion);
    }

    private static SequenceSort verifySequenceSort(Owner sequence, Owner arraySequence, VerifiedArray array,
                                                    Tree.MethodDefinition method) {
        var defaults = method.getBlock().getStatements();
        require(defaults.size() == 3);
        var copy = (Tree.AttributeDeclaration) defaults.getFirst();
        var constructor = (Tree.InvocationExpression) copy.getSpecifierOrInitializerExpression().getExpression().getTerm();
        var sortInPlace = (Tree.ExpressionStatement) defaults.get(1);
        var sortCall = (Tree.InvocationExpression) sortInPlace.getExpression().getTerm();
        var sortTarget = (Tree.QualifiedMemberExpression) sortCall.getPrimary();
        var result = (Tree.Return) defaults.getLast();
        var wrap = (Tree.InvocationExpression) result.getExpression().getTerm();
        var element = sequence.declaration().getTypeParameters().getFirst().getType();
        var arrayType = array.declaration().appliedType(null, List.of(element));
        var copyModel = copy.getDeclarationModel();
        require(!copyModel.isVariable() && copyModel.getType().isExactly(arrayType)
                && constructor.getPrimary() instanceof Tree.BaseTypeExpression create && create.getDeclaration() == array.declaration()
                && constructor.getTypeModel().isExactly(arrayType)
                && onlyArgument(constructor) instanceof Tree.This self
                && self.getTypeModel().isExactly(sequence.declaration().getType())
                && sortTarget.getDeclaration() == array.sortInPlace() && reads(sortTarget.getPrimary(), copyModel)
                && reads(onlyArgument(sortCall), method.getDeclarationModel().getFirstParameterList().getParameters().getFirst().getModel())
                && wrap.getPrimary() instanceof Tree.BaseTypeExpression createSequence
                && createSequence.getDeclaration() == arraySequence.declaration()
                && wrap.getTypeModel().isExactly(arraySequence.declaration().appliedType(null, List.of(element)))
                && reads(onlyArgument(wrap), copyModel));
        return new SequenceSort(method, copy, constructor, sortInPlace, result);
    }

    private static Tree.Term onlyArgument(Tree.InvocationExpression call) {
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        require(arguments.size() == 1 && arguments.getFirst() instanceof Tree.ListedArgument);
        return ((Tree.ListedArgument) arguments.getFirst()).getExpression().getTerm();
    }

    private static LastIndex verifyLastIndex(Owner list, Owner sequence, Owner empty) {
        var root = (Value) list.declaration().getDirectMember("lastIndex", null, false);
        var onSequence = (Tree.AttributeDeclaration) body(sequence, "lastIndex");
        var onEmpty = (Tree.AttributeDeclaration) body(empty, "lastIndex");
        var unit = root.getUnit();
        require(root.isShared() && root.isFormal() && !root.isVariable()
                && root.getType().isExactly(unit.getOptionalType(unit.getIntegerType())));
        for (var attribute : List.of(onSequence, onEmpty)) {
            var model = attribute.getDeclarationModel();
            require(model.isShared() && model.isActual() && !model.isFormal() && !model.isVariable()
                    && model.getRefinedDeclaration() == root
                    && attribute.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression);
        }
        require(onSequence.getDeclarationModel().isDefault()
                && onSequence.getDeclarationModel().getType().isExactly(unit.getIntegerType())
                && onSequence.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.DifferenceOp subtract
                && readsSize(subtract.getLeftTerm(), unit) && isOne(subtract.getRightTerm())
                && !onEmpty.getDeclarationModel().isDefault()
                && onEmpty.getDeclarationModel().getType().isExactly(unit.getNullType())
                && reads(onEmpty.getSpecifierOrInitializerExpression().getExpression().getTerm(), unit.getNullValueDeclaration()));
        return new LastIndex(root, onSequence, onEmpty);
    }

    private static Window verifyWindow(String name, Owner list, Owner sequential, Owner empty, Slice delegate, boolean prefix) {
        var root = (Function) list.declaration().getDirectMember(name, null, false);
        var onSequence = (Tree.MethodDeclaration) body(sequential, name);
        var onEmpty = (Tree.MethodDeclaration) body(empty, name);
        var sequentialModel = onSequence.getDeclarationModel();
        var emptyModel = onEmpty.getDeclarationModel();
        var unit = root.getUnit();
        for (var method : List.of(root, sequentialModel, emptyModel)) {
            require(method.isShared() && !method.isFormal() && !method.isDeclaredVoid()
                    && method.getRefinedDeclaration() == root && method.getTypeParameters().isEmpty()
                    && method.getParameterLists().size() == 1 && method.getFirstParameterList().getParameters().size() == 1);
            var length = method.getFirstParameterList().getParameters().getFirst();
            require(!length.isDefaulted() && !length.isSequenced() && length.getType().isExactly(unit.getIntegerType()));
        }
        require(root.isDefault() && root.getType().isExactly(list.declaration().getType())
                && sequentialModel.isActual() && sequentialModel.isDefault()
                && sequentialModel.getType().isExactly(sequential.declaration().getType())
                && emptyModel.isActual() && !emptyModel.isDefault()
                && emptyModel.getType().isExactly(unit.getEmptyType())
                && onEmpty.getSpecifierExpression() instanceof Tree.LazySpecifierExpression
                && onEmpty.getSpecifierExpression().getExpression().getTerm() instanceof Tree.This
                && onSequence.getSpecifierExpression() instanceof Tree.LazySpecifierExpression);
        var index = (Tree.IndexExpression) onSequence.getSpecifierExpression().getExpression().getTerm();
        var range = (Tree.ElementRange) index.getElementOrRange();
        var ranged = index.getPrimary().getTypeModel().getSupertype(unit.getRangedDeclaration());
        require(index.getPrimary() instanceof Tree.This && !index.getAssigned() && range.getLength() == null
                && ranged != null && ranged.getTypeArgumentList().getFirst().isExactly(unit.getIntegerType())
                && ranged.getTypeArgumentList().getLast().isExactly(sequentialModel.getType())
                && index.getTypeModel().isExactly(sequentialModel.getType())
                && (prefix ? range.getLowerBound() == null : range.getUpperBound() == null));
        var endpoint = prefix ? range.getUpperBound() : range.getLowerBound();
        var length = sequentialModel.getFirstParameterList().getParameters().getFirst().getModel();
        require(endpoint != null && endpoint.getTerm() instanceof Tree.DifferenceOp subtract
                && (prefix ? reads(subtract.getLeftTerm(), length) && isOne(subtract.getRightTerm())
                           : readsSize(subtract.getLeftTerm(), unit) && reads(subtract.getRightTerm(), length)));
        return new Window(root, onSequence, onEmpty, delegate);
    }

    private static Tree.Statement body(Owner owner, String name) {
        var member = owner.declaration().getDirectMember(name, null, false);
        return owner.bodies().stream().filter(candidate -> declaration(candidate) == member).findFirst().orElseThrow();
    }

    private static boolean reads(Tree.Term term, Declaration expected) {
        return term instanceof Tree.BaseMemberExpression read && read.getDeclaration() == expected;
    }

    private static boolean readsSize(Tree.Term term, Unit unit) {
        return term instanceof Tree.BaseMemberExpression read && read.getDeclaration().getRefinedDeclaration()
                == unit.getIterableDeclaration().getDirectMember("size", null, false);
    }

    private static boolean isOne(Tree.Term term) {
        return term instanceof Tree.NaturalLiteral literal && literal.getText().equals("1");
    }

    private static IndexSearch verifyIndexSearch(String name, Owner list, Owner empty, boolean reverse) {
        var syntax = (Tree.MethodDefinition) body(list, name);
        var refinement = (Tree.MethodDeclaration) body(empty, name);
        var method = syntax.getDeclarationModel();
        var onEmpty = refinement.getDeclarationModel();
        var unit = method.getUnit();
        var element = list.declaration().getTypeParameters().getFirst().getType();
        var present = ModelUtil.intersectionType(element, unit.getObjectType(), unit);
        for (var member : List.of(method, onEmpty))
            require(member.isShared() && !member.isFormal() && member.getRefinedDeclaration() == method
                    && member.getTypeParameters().isEmpty() && member.getParameterLists().size() == 1);
        require(method.isDefault() && !method.isActual() && method.getType().isExactly(unit.getOptionalType(unit.getIntegerType()))
                && onEmpty.isActual() && !onEmpty.isDefault() && onEmpty.getType().isExactly(unit.getNullType())
                && refinement.getSpecifierExpression() instanceof Tree.LazySpecifierExpression
                && reads(refinement.getSpecifierExpression().getExpression().getTerm(), unit.getNullValueDeclaration()));
        var predicate = VerifiedStreamUnit.verifyPredicate(method, present);
        VerifiedStreamUnit.verifyPredicate(onEmpty, unit.getNothingType());

        var statements = syntax.getBlock().getStatements();
        require(statements.size() == 3 && statements.getFirst() instanceof Tree.AttributeDeclaration
                && statements.get(1) instanceof Tree.WhileStatement && statements.getLast() instanceof Tree.Return);
        var local = (Tree.AttributeDeclaration) statements.getFirst();
        var index = local.getDeclarationModel();
        var start = local.getSpecifierOrInitializerExpression().getExpression().getTerm();
        require(index.isVariable() && index.getType().isExactly(unit.getIntegerType())
                && (reverse ? readsSize(start, unit) : isZero(start)));
        var loop = ((Tree.WhileStatement) statements.get(1)).getWhileClause();
        var tests = loop.getConditionList().getConditions();
        require(tests.size() == 1 && tests.getFirst() instanceof Tree.BooleanCondition);
        var test = ((Tree.BooleanCondition) tests.getFirst()).getExpression().getTerm();
        require(reverse ? test instanceof Tree.LargerOp greater && reads(greater.getLeftTerm(), index) && isZero(greater.getRightTerm())
                : test instanceof Tree.SmallerOp less && reads(less.getLeftTerm(), index) && readsSize(less.getRightTerm(), unit));

        var work = loop.getBlock().getStatements();
        require(work.size() == 2 && work.get(reverse ? 0 : 1) instanceof Tree.ExpressionStatement
                && work.get(reverse ? 1 : 0) instanceof Tree.IfStatement);
        var update = ((Tree.ExpressionStatement) work.get(reverse ? 0 : 1)).getExpression().getTerm();
        require(reverse ? update instanceof Tree.PostfixDecrementOp decrement && reads(decrement.getTerm(), index)
                : update instanceof Tree.PostfixIncrementOp increment && reads(increment.getTerm(), index));
        var branch = (Tree.IfStatement) work.get(reverse ? 1 : 0);
        require(branch.getElseClause() == null);
        verifyIndexGuard(branch.getIfClause().getConditionList(), list, index, predicate, present, false);
        var match = branch.getIfClause().getBlock().getStatements();
        require(match.size() == 1 && match.getFirst() instanceof Tree.Return matched
                && reads(matched.getExpression().getTerm(), index)
                && reads(((Tree.Return) statements.getLast()).getExpression().getTerm(), unit.getNullValueDeclaration()));
        return new IndexSearch(syntax, refinement);
    }

    private static IndexesWhere verifyIndexesWhere(Owner list, Owner empty) {
        var syntax = (Tree.MethodDeclaration) body(list, "indexesWhere");
        var refinement = (Tree.MethodDeclaration) body(empty, "indexesWhere");
        var method = syntax.getDeclarationModel();
        var onEmpty = refinement.getDeclarationModel();
        var unit = method.getUnit();
        var integer = unit.getIntegerType();
        var stream = unit.getIterableType(integer);
        var element = list.declaration().getTypeParameters().getFirst().getType();
        var present = ModelUtil.intersectionType(element, unit.getObjectType(), unit);
        for (var member : List.of(method, onEmpty))
            require(member.isShared() && !member.isFormal() && member.getRefinedDeclaration() == method
                    && member.getTypeParameters().isEmpty() && member.getParameterLists().size() == 1);
        require(method.isDefault() && !method.isActual() && method.getType().isExactly(stream)
                && onEmpty.isActual() && !onEmpty.isDefault() && onEmpty.getType().isExactly(unit.getEmptyType())
                && refinement.getSpecifierExpression() instanceof Tree.LazySpecifierExpression
                && refinement.getSpecifierExpression().getExpression().getTerm() instanceof Tree.This
                && syntax.getSpecifierExpression() instanceof Tree.LazySpecifierExpression);
        var predicate = VerifiedStreamUnit.verifyPredicate(method, present);
        VerifiedStreamUnit.verifyPredicate(onEmpty, unit.getNothingType());
        var comprehension = (Tree.SequenceEnumeration) syntax.getSpecifierExpression().getExpression().getTerm();
        var arguments = comprehension.getSequencedArgument().getPositionalArguments();
        require(comprehension.getTypeModel().isExactly(stream) && arguments.size() == 1
                && arguments.getFirst() instanceof Tree.Comprehension);
        var generator = (Tree.ForComprehensionClause) ((Tree.Comprehension) arguments.getFirst()).getInitialComprehensionClause();
        var iterator = (Tree.ValueIterator) generator.getForIterator();
        var index = iterator.getVariable().getDeclarationModel();
        var input = (Tree.SegmentOp) iterator.getSpecifierExpression().getExpression().getTerm();
        require(!index.isVariable() && index.getType().isExactly(integer)
                && input.getTypeModel().getSupertype(unit.getIterableDeclaration()).isExactly(stream)
                && isZero(input.getLeftTerm()) && readsSize(input.getRightTerm(), unit));
        var guard = (Tree.IfComprehensionClause) generator.getComprehensionClause();
        verifyIndexGuard(guard.getConditionList(), list, index, predicate, present, false);
        require(guard.getComprehensionClause() instanceof Tree.ExpressionComprehensionClause yield
                && reads(yield.getExpression().getTerm(), index)
                && yield.getExpression().getTypeModel().isExactly(integer));
        return new IndexesWhere(syntax, refinement, comprehension, input.getRightTerm());
    }

    private static void verifyIndexGuard(Tree.ConditionList conditions, Owner list, Declaration index,
                                         Function predicate, Type present, boolean negated) {
        var guards = conditions.getConditions();
        require(guards.size() == 2
                && guards.getFirst() instanceof Tree.ExistsCondition && guards.getLast() instanceof Tree.BooleanCondition);
        var exists = (Tree.ExistsCondition) guards.getFirst();
        require(!exists.getNot() && exists.getVariable() instanceof Tree.Variable);
        var value = (Tree.Variable) exists.getVariable();
        var lookup = value.getSpecifierExpression().getExpression().getTerm();
        var test = ((Tree.BooleanCondition) guards.getLast()).getExpression().getTerm();
        if (negated) {
            require(test instanceof Tree.NotOp);
            test = ((Tree.NotOp) test).getTerm();
        }
        require(value.getDeclarationModel().getType().isExactly(present)
                && calls(lookup, list.declaration().getDirectMember("getFromFirst", null, false), index)
                && calls(test, predicate, value.getDeclarationModel()));
    }

    private static Trim verifyTrim(String name, Owner list, Owner sequential, Owner empty, boolean reverse) {
        var syntax = (Tree.MethodDefinition) body(list, name);
        var wrapper = (Tree.MethodDeclaration) body(sequential, name);
        var refinement = (Tree.MethodDeclaration) body(empty, name);
        var root = syntax.getDeclarationModel();
        var wrapped = wrapper.getDeclarationModel();
        var onEmpty = refinement.getDeclarationModel();
        var unit = root.getUnit();
        var element = list.declaration().getTypeParameters().getFirst().getType();
        var present = ModelUtil.intersectionType(element, unit.getObjectType(), unit);
        var sequentialElement = sequential.declaration().getTypeParameters().getFirst().getType();
        for (var member : List.of(root, wrapped, onEmpty))
            require(member.isShared() && !member.isFormal() && member.getRefinedDeclaration() == root
                    && member.getTypeParameters().isEmpty() && member.getParameterLists().size() == 1);
        require(root.isDefault() && !root.isActual() && root.getType().isExactly(list.declaration().getType())
                && wrapped.isActual() && wrapped.isDefault() && wrapped.getType().isExactly(sequential.declaration().getType())
                && onEmpty.isActual() && !onEmpty.isDefault() && onEmpty.getType().isExactly(unit.getEmptyType())
                && refinement.getSpecifierExpression() instanceof Tree.LazySpecifierExpression
                && refinement.getSpecifierExpression().getExpression().getTerm() instanceof Tree.This
                && wrapper.getSpecifierExpression() instanceof Tree.LazySpecifierExpression);
        var predicate = VerifiedStreamUnit.verifyPredicate(root, present);
        var forwarded = VerifiedStreamUnit.verifyPredicate(wrapped, ModelUtil.intersectionType(sequentialElement, unit.getObjectType(), unit));
        VerifiedStreamUnit.verifyPredicate(onEmpty, unit.getNothingType());

        var materialize = (Tree.InvocationExpression) wrapper.getSpecifierExpression().getExpression().getTerm();
        var sequence = (Tree.QualifiedMemberExpression) materialize.getPrimary();
        var superCall = (Tree.InvocationExpression) sequence.getPrimary();
        var delegate = (Tree.QualifiedMemberExpression) superCall.getPrimary();
        require(sequence.getDeclaration() == unit.getIterableDeclaration().getDirectMember("sequence", null, false)
                && materialize.getNamedArgumentList() == null && materialize.getPositionalArgumentList().getPositionalArguments().isEmpty()
                && materialize.getTypeModel().isSubtypeOf(wrapped.getType())
                && unit.getSequentialElementType(materialize.getTypeModel()).isExactly(sequentialElement)
                && delegate.getPrimary() instanceof Tree.Super && delegate.getDeclaration() == root
                && superCall.getTypeModel().isExactly(list.declaration().appliedType(null, List.of(sequentialElement)))
                && onlyReads(superCall, forwarded));

        boolean twoSided = name.equals("trim");
        var statements = syntax.getBlock().getStatements();
        require(statements.size() == (twoSided ? 1 : 2) && statements.getFirst() instanceof Tree.IfStatement);
        var outer = (Tree.IfStatement) statements.getFirst();
        if (twoSided) {
            require(outer.getElseClause() != null && returnsEmpty(outer.getElseClause().getBlock().getStatements(), unit));
        } else {
            require(outer.getElseClause() == null && returnsEmpty(statements.subList(1, 2), unit));
        }
        var guards = outer.getIfClause().getConditionList().getConditions();
        var work = outer.getIfClause().getBlock().getStatements();
        require(guards.size() == 1 && guards.getFirst() instanceof Tree.BooleanCondition condition
                && condition.getExpression().getTerm() instanceof Tree.LargerOp larger
                && readsSize(larger.getLeftTerm(), unit) && isZero(larger.getRightTerm())
                && work.size() == (twoSided ? 6 : 2) && work.getFirst() instanceof Tree.AttributeDeclaration);
        var edge = (Tree.AttributeDeclaration) work.getFirst();
        var end = edge.getDeclarationModel();
        require(!end.isVariable() && end.getType().isExactly(unit.getIntegerType())
                && edge.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.DifferenceOp difference
                && readsSize(difference.getLeftTerm(), unit) && isOne(difference.getRightTerm()));
        List<TrimRange> ranges;
        if (twoSided) {
            var from = verifyTrimEndpoint(work.get(1), unit);
            var to = verifyTrimEndpoint(work.get(2), unit);
            ranges = List.of(verifyTrimScan((Tree.ForStatement) work.get(3), list, root, predicate, present, end, false, from),
                    verifyTrimScan((Tree.ForStatement) work.get(4), list, root, predicate, present, end, true, to));
            var span = verifyTrimSpan(work.getLast(), root);
            require(reads(span.getLowerBound().getTerm(), from) && reads(span.getUpperBound().getTerm(), to));
        } else {
            ranges = List.of(verifyTrimScan((Tree.ForStatement) work.getLast(), list, root, predicate, present, end, reverse, null));
        }
        return new Trim(syntax, wrapper, refinement, superCall, ranges);
    }

    private static Value verifyTrimEndpoint(Tree.Statement statement, Unit unit) {
        var local = (Tree.AttributeDeclaration) statement;
        var value = local.getDeclarationModel();
        require(value.isVariable() && value.getType().isExactly(unit.getIntegerType())
                && local.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.NegativeOp negative
                && isOne(negative.getTerm()));
        return value;
    }

    private static TrimRange verifyTrimScan(Tree.ForStatement loop, Owner list, Function root, Function predicate,
                                            Type present, Value end, boolean reverse, Value saved) {
        var unit = root.getUnit();
        var iterator = (Tree.ValueIterator) loop.getForClause().getForIterator();
        var index = iterator.getVariable().getDeclarationModel();
        var range = (Tree.RangeOp) iterator.getSpecifierExpression().getExpression().getTerm();
        var scan = loop.getForClause().getBlock().getStatements();
        require(!index.isVariable() && index.getType().isExactly(unit.getIntegerType())
                && range.getTypeModel().isExactly(unit.getRangeDeclaration().appliedType(null, List.of(unit.getIntegerType())))
                && (reverse ? reads(range.getLeftTerm(), end) && isZero(range.getRightTerm())
                            : isZero(range.getLeftTerm()) && reads(range.getRightTerm(), end))
                && scan.size() == 1 && scan.getFirst() instanceof Tree.IfStatement);
        var branch = (Tree.IfStatement) scan.getFirst();
        verifyIndexGuard(branch.getIfClause().getConditionList(), list, index, predicate, present, true);
        var match = branch.getIfClause().getBlock().getStatements();
        require(branch.getElseClause() == null);
        if (saved == null) {
            require(loop.getElseClause() == null && match.size() == 1);
            var span = verifyTrimSpan(match.getFirst(), root);
            require(reverse ? isZero(span.getLowerBound().getTerm()) && reads(span.getUpperBound().getTerm(), index)
                            : reads(span.getLowerBound().getTerm(), index) && reads(span.getUpperBound().getTerm(), end));
        } else {
            require(loop.getElseClause() != null && returnsEmpty(loop.getElseClause().getBlock().getStatements(), unit)
                    && match.size() == 2 && match.getFirst() instanceof Tree.SpecifierStatement assignment
                    && !assignment.getRefinement() && reads(assignment.getBaseMemberExpression(), saved)
                    && reads(assignment.getSpecifierExpression().getExpression().getTerm(), index)
                    && match.getLast() instanceof Tree.Break);
        }
        return new TrimRange(range, reverse);
    }

    private static Tree.ElementRange verifyTrimSpan(Tree.Statement statement, Function root) {
        var result = (Tree.IndexExpression) ((Tree.Return) statement).getExpression().getTerm();
        var span = (Tree.ElementRange) result.getElementOrRange();
        require(result.getPrimary() instanceof Tree.This && !result.getAssigned()
                && result.getTypeModel().isExactly(root.getType()) && span.getLength() == null
                && span.getLowerBound() != null && span.getUpperBound() != null);
        return span;
    }

    private static boolean returnsEmpty(List<Tree.Statement> statements, Unit unit) {
        return statements.size() == 1 && statements.getFirst() instanceof Tree.Return returned
                && returned.getExpression().getTerm() instanceof Tree.Tuple tuple
                && tuple.getTypeModel().isExactly(unit.getEmptyType());
    }

    private static boolean calls(Tree.Term term, Declaration target, Declaration parameter) {
        return term instanceof Tree.InvocationExpression call && reads(call.getPrimary(), target)
                && onlyReads(call, parameter);
    }

    private static boolean onlyReads(Tree.InvocationExpression call, Declaration parameter) {
        return call.getNamedArgumentList() == null && call.getPositionalArgumentList() != null
                && call.getPositionalArgumentList().getPositionalArguments().size() == 1
                && call.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument argument
                && reads(argument.getExpression().getTerm(), parameter);
    }

    private static boolean isZero(Tree.Term term) {
        return term instanceof Tree.NaturalLiteral literal && literal.getText().equals("0");
    }

    private static CollectRefinements collectRefinements(VerifiedListCollect collect, Owner list, Owner sequence, Owner arraySequence, Owner empty,
                                                         VerifiedArray array, Tree.AttributeDeclaration backing) {
        var sequenceMethod = (Tree.MethodDefinition) body(sequence, "collect");
        var contract = sequenceMethod.getDeclarationModel();
        var implementation = (Tree.MethodDefinition) arraySequence.bodies().stream()
                .filter(body -> declaration(body).getRefinedDeclaration() == collect.root()).findFirst().orElseThrow();
        var emptyBody = (Tree.MethodDeclaration) empty.bodies().stream()
                .filter(body -> declaration(body).getRefinedDeclaration() == collect.root()).findFirst().orElseThrow();
        var concrete = implementation.getDeclarationModel();
        var onEmpty = emptyBody.getDeclarationModel();
        for (var member : List.of(contract, concrete, onEmpty)) {
            var unit = member.getUnit();
            var result = member.getTypeParameters().getFirst();
            var element = member == onEmpty ? unit.getNothingType()
                    : ((ClassOrInterface) member.getContainer()).getTypeParameters().getFirst().getType();
            var callback = collectCallback(member);
            require(member.isShared() && member.isActual() && !member.isFormal() && member.getRefinedDeclaration() == collect.root()
                    && member.getTypeParameters().size() == 1 && callback.getType().isExactly(result.getType())
                    && callback.getFirstParameterList().getParameters().size() == 1
                    && callback.getFirstParameterList().getParameters().getFirst().getType().isExactly(element)
                    && member.getType().isExactly(member == onEmpty ? unit.getEmptyType() : unit.getSequenceType(result.getType())));
        }
        var statements = implementation.getBlock().getStatements();
        var assertion = (Tree.Assertion) statements.getFirst();
        var condition = (Tree.NonemptyCondition) assertion.getConditionList().getConditions().getFirst();
        var result = (Tree.Variable) condition.getVariable();
        var delegate = (Tree.InvocationExpression) result.getSpecifierExpression().getExpression().getTerm();
        var receiver = (Tree.QualifiedMemberExpression) delegate.getPrimary();
        var arguments = delegate.getPositionalArgumentList().getPositionalArguments();
        var returned = (Tree.Return) statements.getLast();
        require(statements.size() == 2 && assertion.getConditionList().getConditions().size() == 1 && !condition.getNot()
                && receiver.getDeclaration() == array.collect() && receiver.getPrimary() instanceof Tree.BaseMemberExpression read
                && read.getDeclaration() == backing.getDeclarationModel()
                && receiver.getTarget().getTypeArgumentList().getFirst().getDeclaration() == concrete.getTypeParameters().getFirst()
                && arguments.size() == 1 && ((Tree.ListedArgument) arguments.getFirst()).getExpression().getTerm() instanceof Tree.BaseMemberExpression callback
                && callback.getDeclaration() == collectCallback(concrete)
                && result.getDeclarationModel().getType().isExactly(concrete.getType())
                && ((Tree.BaseMemberExpression) returned.getExpression().getTerm()).getDeclaration() == result.getDeclarationModel()
                && emptyBody.getSpecifierExpression().getExpression().getTerm() instanceof Tree.This);
        var getElement = (Tree.MethodDefinition) body(sequence, "getElement");
        require(contract.isDefault());
        var sequenceBody = VerifiedListCollect.verifySequence(sequence, list, arraySequence, array,
                sequenceMethod, getElement.getDeclarationModel());
        return new CollectRefinements(sequenceBody, implementation, assertion, result, delegate, emptyBody);
    }
    private static Function collectCallback(Function method) {
        require(method.getParameterLists().size() == 1 && method.getFirstParameterList().getParameters().size() == 1);
        return (Function) method.getFirstParameterList().getParameters().getFirst().getModel();
    }

    private static PositionQuery positionQuery(String name, ClassOrInterface rootOwner, Owner list, Owner empty,
                                               Type listType, Type emptyType) {
        var root = (Function) rootOwner.getDirectMember(name, null, false);
        var listMethod = (Function) list.declaration().getDirectMember(name, null, false);
        var emptyMethod = (Function) empty.declaration().getDirectMember(name, null, false);
        require(root.isShared() && listMethod.isDefault() && !listMethod.isFormal()
                && emptyMethod.isActual() && !emptyMethod.isDefault() && !emptyMethod.isFormal());
        for (var method : List.of(listMethod, emptyMethod)) {
            require(method.isShared() && method.getRefinedDeclaration() == root && method.getTypeParameters().isEmpty()
                    && method.getParameterLists().size() == 1 && method.getFirstParameterList().getParameters().size() == 1
                    && method.getFirstParameterList().getParameters().getFirst().getType().isExactly(method.getUnit().getIntegerType()));
        }
        require(listMethod.getType().isExactly(listType) && emptyMethod.getType().isExactly(emptyType));
        return new PositionQuery(root, listMethod, emptyMethod);
    }
    private static SpanBody verifySpanBody(Owner sequence, Owner arraySequence, VerifiedArray array, Slice span,
                                           Sublist sublist, Reversal reversal) {
        var method = (Tree.MethodDefinition) body(sequence, "span");
        require(method.getDeclarationModel() == span.sequence());
        return verifySpanBody(method, arraySequence.declaration(), array.declaration(), sublist.sequence(),
                sequence.declaration().getDirectMember(reversal.slot().getName(), null, false), reversal.slot());
    }

    static SpanBody verifySpanBody(Tree.MethodDefinition method, Declaration arraySequence, Declaration array,
                                   Function sublist, Declaration reversed, Declaration reversedSlot) {
        require(method.getDeclarationModel().isDefault() && method.getBlock().getStatements().size() == 1);
        var direction = (Tree.IfStatement) method.getBlock().getStatements().getFirst();
        var bounds = method.getDeclarationModel().getFirstParameterList().getParameters();
        var copies = new ArrayList<SpanCopy>();
        for (var branch : List.of(direction.getIfClause().getBlock(), direction.getElseClause().getBlock())) {
            boolean ascending = copies.isEmpty();
            require(branch.getStatements().size() == 1);
            var range = (Tree.IfExpression) ((Tree.Return) branch.getStatements().getFirst()).getExpression().getTerm();
            var full = (Tree.IfExpression) range.getElseClause().getExpression().getTerm();
            require(range.getIfClause().getExpression().getTerm() instanceof Tree.Tuple empty
                    && empty.getTypeModel().isExactly(method.getUnit().getEmptyType()));
            var identity = full.getIfClause().getExpression().getTerm();
            require(ascending ? identity instanceof Tree.This : reads(identity, reversed));
            var wrap = (Tree.InvocationExpression) full.getElseClause().getExpression().getTerm();
            require(wrap.getPrimary() instanceof Tree.BaseTypeExpression type && type.getDeclaration() == arraySequence);
            var copy = (Tree.InvocationExpression) spanArgument(wrap);
            require(copy.getPrimary() instanceof Tree.BaseTypeExpression type && type.getDeclaration() == array);
            var input = spanArgument(copy);
            if (!ascending) {
                var reverse = (Tree.QualifiedMemberExpression) input;
                require(reverse.getDeclaration() == reversedSlot);
                input = reverse.getPrimary();
            }
            var call = (Tree.InvocationExpression) input;
            require(call.getPrimary() instanceof Tree.BaseMemberExpression member && member.getDeclaration() == sublist
                    && call.getNamedArgumentList() == null && call.getPositionalArgumentList().getPositionalArguments().size() == 2);
            var args = call.getPositionalArgumentList().getPositionalArguments();
            for (int i = 0; i < 2; i++)
                require(reads(((Tree.ListedArgument) args.get(i)).getExpression().getTerm(),
                        bounds.get(ascending ? i : 1 - i).getModel()));
            copies.add(new SpanCopy(wrap, copy));
        }
        return new SpanBody(method, copies);
    }

    private static void verifyDirectionalBodies(Owner sequence, Slice span, Slice prefix, Slice suffix, Slice measure) {
        var size = sequence.declaration().getMember("size", null, false);
        for (var slot : List.of(prefix, suffix, measure)) {
            var method = (Tree.MethodDeclaration) body(sequence, slot.root().getName());
            require(method.getDeclarationModel() == slot.sequence() && slot.sequence().isDefault());
            var choice = (Tree.DefaultOp) method.getSpecifierExpression().getExpression().getTerm();
            require(choice.getRightTerm() instanceof Tree.Tuple empty && empty.getTypeModel().isExactly(method.getUnit().getEmptyType()));
            var available = (Tree.ThenOp) choice.getLeftTerm();
            var call = (Tree.InvocationExpression) available.getRightTerm();
            require(call.getPrimary() instanceof Tree.BaseMemberExpression member && member.getDeclaration() == span.sequence()
                    && call.getNamedArgumentList() == null && call.getPositionalArgumentList().getPositionalArguments().size() == 2);
            var args = call.getPositionalArgumentList().getPositionalArguments();
            var start = ((Tree.ListedArgument) args.getFirst()).getExpression().getTerm();
            var end = ((Tree.ListedArgument) args.getLast()).getExpression().getTerm();
            var bounds = slot.sequence().getFirstParameterList().getParameters();
            var bound = bounds.getFirst().getModel();
            if (slot == prefix) {
                var condition = (Tree.LargeAsOp) available.getLeftTerm();
                require(reads(condition.getLeftTerm(), bound) && integer(condition.getRightTerm(), "0")
                        && integer(start, "0") && reads(end, bound));
            } else if (slot == suffix) {
                var condition = (Tree.SmallerOp) available.getLeftTerm();
                var limit = (Tree.DifferenceOp) end;
                require(reads(condition.getLeftTerm(), bound) && reads(condition.getRightTerm(), size)
                        && reads(start, bound) && reads(limit.getLeftTerm(), size) && integer(limit.getRightTerm(), "1"));
            } else {
                var length = bounds.getLast().getModel();
                var condition = (Tree.LargerOp) available.getLeftTerm();
                var limit = (Tree.DifferenceOp) end;
                var sum = (Tree.SumOp) limit.getLeftTerm();
                require(reads(condition.getLeftTerm(), length) && integer(condition.getRightTerm(), "0")
                        && reads(start, bound) && reads(sum.getLeftTerm(), bound) && reads(sum.getRightTerm(), length)
                        && integer(limit.getRightTerm(), "1"));
            }
        }
    }

    private static boolean integer(Tree.Term term, String expected) {
        return term instanceof Tree.NaturalLiteral literal && literal.getText().equals(expected);
    }

    private static Tree.Term spanArgument(Tree.InvocationExpression call) {
        require(call.getNamedArgumentList() == null && call.getPositionalArgumentList().getPositionalArguments().size() == 1);
        return ((Tree.ListedArgument) call.getPositionalArgumentList().getPositionalArguments().getFirst()).getExpression().getTerm();
    }

    private static Slice slice(String name, SliceShape shape, Owner list, Owner arraySequence, Owner sequence, Owner empty,
                               VerifiedArray array, Tree.AttributeDeclaration backing) {
        var unit = arraySequence.declaration().getUnit();
        var root = (Function) unit.getRangedDeclaration().getDirectMember(name, null, false);
        var onList = (Function) list.declaration().getDirectMember(name, null, false);
        var onSequence = (Function) sequence.declaration().getDirectMember(name, null, false);
        var onArraySequence = (Function) arraySequence.declaration().getDirectMember(name, null, false);
        var onEmpty = (Function) empty.declaration().getDirectMember(name, null, false);
        var onArray = (Function) array.declaration().getDirectMember(name, null, false);
        int arity = shape == SliceShape.SPAN || shape == SliceShape.MEASURE ? 2 : 1;
        require(root.isFormal() && root.isShared() && onArray.isNative() && onArray.isShared());
        for (var member : List.of(onList, onSequence, onArraySequence, onEmpty, onArray))
            verifySliceSignature(root, member, arity);
        require(onArray.getType().isExactly(array.declaration().getType()) && onEmpty.getType().isExactly(unit.getEmptyType()));
        var uses = new ArrayList<Tree.InvocationExpression>();
        arraySequence.bodies().stream().filter(body -> declaration(body) == onArraySequence).findFirst().orElseThrow()
                .visit(new org.eclipse.ceylon.compiler.typechecker.tree.Visitor() {
                    @Override public void visit(Tree.InvocationExpression node) {
                        if (node.getPrimary() instanceof Tree.BaseTypeExpression type
                                && type.getDeclaration() == arraySequence.declaration()) uses.add(node);
                        super.visit(node);
                    }
                });
        require(uses.size() == (shape == SliceShape.SPAN ? 2 : 1));
        var copies = uses.stream().map(construction -> verifySliceCopy(construction, onArraySequence, backing, shape)).toList();
        return new Slice(root, onList, onSequence, onArraySequence, onEmpty, onArray, copies);
    }

    static void verifySliceSignature(Function root, Function member, int arity) {
        require(root.isFormal() && root.isShared() && member.isShared() && member.isActual()
                && member.getRefinedDeclaration() == root && member.getTypeParameters().isEmpty()
                && member.getParameterLists().size() == 1 && member.getFirstParameterList().getParameters().size() == arity
                && member.getFirstParameterList().getParameters().stream().allMatch(p -> !p.isDefaulted() && !p.isSequenced()
                        && p.getType().isExactly(member.getUnit().getIntegerType())));
    }

    static SliceCopy verifySliceCopy(Tree.InvocationExpression construction, Function method,
                                     Tree.AttributeDeclaration backing, SliceShape shape) {
        var parameters = method.getFirstParameterList().getParameters();
        var lower = shape == SliceShape.PREFIX ? null : parameters.getFirst().getModel();
        var upper = shape == SliceShape.PREFIX || shape == SliceShape.SPAN ? parameters.getLast().getModel() : null;
        var length = shape == SliceShape.MEASURE ? parameters.getLast().getModel() : null;
        var arguments = construction.getPositionalArgumentList().getPositionalArguments();
        require(construction.getNamedArgumentList() == null && arguments.size() == 1);
        var range = (Tree.IndexExpression) ((Tree.ListedArgument) arguments.getFirst()).getExpression().getTerm();
        var endpoints = (Tree.ElementRange) range.getElementOrRange();
        require(!range.getAssigned()
                && ((Tree.BaseMemberExpression) range.getPrimary()).getDeclaration() == backing.getDeclarationModel()
                && matchesEndpoint(endpoints.getLowerBound(), lower)
                && matchesEndpoint(endpoints.getUpperBound(), upper)
                && matchesEndpoint(endpoints.getLength(), length));
        return new SliceCopy(range, construction);
    }
    private static boolean matchesEndpoint(Tree.Expression endpoint, Declaration parameter) {
        return parameter == null ? endpoint == null : endpoint != null
                && endpoint.getTerm() instanceof Tree.BaseMemberExpression member && member.getDeclaration() == parameter;
    }
    private static Owner owner(List<CheckedUnit> units, org.eclipse.ceylon.model.typechecker.model.Package pkg,
                               String resource, String name, String... names) {
        var source = LanguageBootstrap.ROOT + "ceylon/language/" + resource + ".ceylon";
        var unit = units.stream().filter(u -> VerifiedLanguageSourceSet.matchesSource(u, source)).findFirst().orElseThrow();
        var declaration = pkg.getDirectMember(name, null, false);
        var syntax = unit.compilationUnit().getDeclarations().stream().filter(d -> d.getDeclarationModel() == declaration)
                .findFirst().orElseThrow();
        ClassOrInterface model;
        List<Tree.Statement> body;
        switch (syntax) {
            case Tree.ClassDefinition klass -> { model = klass.getDeclarationModel(); body = klass.getClassBody().getStatements(); }
            case Tree.InterfaceDefinition iface -> { model = iface.getDeclarationModel(); body = iface.getInterfaceBody().getStatements(); }
            case Tree.ObjectDefinition object -> { model = object.getAnonymousClass(); body = object.getClassBody().getStatements(); }
            default -> throw new IllegalStateException("Unexpected pinned sequence owner");
        }
        var selected = new ArrayList<Tree.Statement>();
        for (var member : names) {
            var target = model.getDirectMember(member, null, false);
            require(target != null && target.getContainer() == model);
            selected.add(body.stream().filter(statement -> declaration(statement) == target).findFirst().orElseThrow());
        }
        return new Owner(unit, syntax, model, selected);
    }
    public static Declaration declaration(Node node) {
        return node instanceof Tree.Declaration d ? d.getDeclarationModel()
                : node instanceof Tree.SpecifierStatement spec ? spec.getDeclaration() : null;
    }
    private static void require(boolean condition) {
        if (!condition) throw new IllegalStateException("Pinned sequence declaration mismatch");
    }
}
