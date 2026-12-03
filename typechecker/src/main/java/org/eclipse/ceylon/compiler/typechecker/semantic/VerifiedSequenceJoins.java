package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Checked bodies and captures of the original sequence composition operations. */
public record VerifiedSequenceJoins(Slot append, Slot prepend, Function tupleAppend,
                                   Tree.ClassDefinition joined, Value firstCapture,
                                   Value secondCapture, Tree.SpecifierStatement size, Tree.SpecifierStatement first,
                                   Tree.SpecifierStatement last, Indexed index, Tree.SpecifierStatement iterator, Views views,
                                   VerifiedSequences.Owner sliceOwner, Span span, Split split) {
    public record Slot(Function root, Tree.MethodDeclaration sequence, Tree.MethodDeclaration empty,
                       Tree.NonemptyCondition condition, Tree.InvocationExpression construct, Tree.This unchanged) {
        public boolean matches(Declaration declaration) {
            return declaration == root || declaration == sequence.getDeclarationModel() || declaration == empty.getDeclarationModel();
        }
    }
    public record Indexed(Tree.SpecifierStatement body, Value parameter, Tree.Variable cutover, Tree.SmallerOp compare,
                          Tree.InvocationExpression left, Tree.InvocationExpression right, Tree.DifferenceOp offset) {}

    public record Views(VerifiedSequences.Sublist sublist, Value reversed, Value sequenceReversed, Value emptyReversed) {}

    public record Span(Tree.MethodDefinition method, Tree.InvocationExpression fallback, List<DirectionalSpan> directional) {
        public Span { directional = List.copyOf(directional); }
    }

    public record DirectionalSpan(VerifiedSequences.Slice slot, Tree.Statement body, Tree.InvocationExpression fallback) {}
    public record Split(Tree.SpecifierStatement method, Tree.IfExpression choice, Tree.Tuple pair, Tree.InvocationExpression fallback) {}

    static VerifiedSequenceJoins verify(VerifiedSequences.Owner sequence, VerifiedSequences.Owner sequential,
                                        VerifiedSequences.Owner empty, VerifiedSequences.Owner arraySequence,
                                        VerifiedSequences.Sublist sublist, VerifiedSequences.Reversal reversal, VerifiedSequences.Slice span,
                                        VerifiedSequences.Slice spanTo, VerifiedSequences.Slice spanFrom, VerifiedSequences.Slice measure,
                                        VerifiedSequences.Split split) {
        var unit = sequence.syntax().getUnit();
        var joined = sequence.unit().compilationUnit().getDeclarations().stream()
                .filter(Tree.ClassDefinition.class::isInstance).map(Tree.ClassDefinition.class::cast)
                .filter(type -> type.getDeclarationModel().getName().equals("JoinedSequence")).findFirst().orElseThrow();
        var owner = joined.getDeclarationModel();
        var parameters = owner.getParameterList().getParameters();
        require(!owner.isShared() && owner.getTypeParameters().size() == 1 && parameters.size() == 2
                && owner.getExtendedType().isExactly(unit.getObjectType())
                && owner.getSatisfiedTypes().size() == 1);
        var element = owner.getTypeParameters().getFirst().getType();
        var nonempty = unit.getSequenceType(element);
        require(owner.getSatisfiedTypes().getFirst().isExactly(nonempty));
        var firstCapture = value(parameters.getFirst(), nonempty);
        var secondCapture = value(parameters.getLast(), nonempty);

        var append = slot("append", sequence, sequential, empty, arraySequence, joined);
        var prepend = slot("prepend", sequence, sequential, empty, arraySequence, joined);
        var tupleAppend = (Function) unit.getTupleDeclaration().getDirectMember("append", null, false);
        require(tupleAppend.isNative() && tupleAppend.isActual() && tupleAppend.getRefinedDeclaration() == append.root());
        var size = shortcut(joined, "size");
        var sum = (Tree.SumOp) term(size);
        require(readsMember(sum.getLeftTerm(), firstCapture, "size") && readsMember(sum.getRightTerm(), secondCapture, "size"));
        var first = shortcut(joined, "first");
        var last = shortcut(joined, "last");
        require(readsMember(term(first), firstCapture, "first") && readsMember(term(last), secondCapture, "last"));

        var index = shortcut(joined, "getFromFirst");
        var model = (Function) index.getDeclaration();
        var indices = model.getFirstParameterList().getParameters();
        require(indices.size() == 1);
        var parameter = value(indices.getFirst(), unit.getIntegerType());
        var let = (Tree.LetExpression) term(index);
        var variables = let.getLetClause().getVariables();
        require(variables.size() == 1);
        var cutover = (Tree.Variable) variables.getFirst();
        require(!cutover.getDeclarationModel().isVariable()
                && readsMember(cutover.getSpecifierExpression().getExpression().getTerm(), firstCapture, "size"));
        var branch = (Tree.IfExpression) let.getLetClause().getExpression().getTerm();
        var compare = (Tree.SmallerOp) condition(branch);
        require(reads(compare.getLeftTerm(), parameter) && reads(compare.getRightTerm(), cutover.getDeclarationModel()));
        var left = (Tree.InvocationExpression) branch.getIfClause().getExpression().getTerm();
        var right = (Tree.InvocationExpression) branch.getElseClause().getExpression().getTerm();
        require(readsMember(left.getPrimary(), firstCapture, "getFromFirst")
                && readsMember(right.getPrimary(), secondCapture, "getFromFirst"));
        var offset = (Tree.DifferenceOp) onlyArgument(right);
        require(reads(onlyArgument(left), parameter) && reads(offset.getLeftTerm(), parameter)
                && reads(offset.getRightTerm(), cutover.getDeclarationModel()));

        var iterator = shortcut(joined, "iterator");
        var cursor = (Tree.InvocationExpression) term(iterator);
        var args = arguments(cursor);
        require(cursor.getPrimary() instanceof Tree.BaseTypeExpression constructor
                && constructor.getDeclaration() == unit.getPackage().getDirectMember("ChainedIterator", null, false)
                && args.size() == 2 && reads(args.getFirst(), firstCapture) && reads(args.getLast(), secondCapture));
        var sequenceReversed = (Value) sequence.declaration().getDirectMember("reversed", null, false);
        var emptyReversed = (Value) empty.declaration().getDirectMember("reversed", null, false);
        require(owner.getMember("sublist", null, false) == sublist.sequence());
        require(sublist.sequence().isDefault());
        require(sublist.empty().getType().isExactly(unit.getEmptyType()));
        require(sequenceReversed.getRefinedDeclaration() == reversal.slot().getRefinedDeclaration());
        require(emptyReversed.getRefinedDeclaration() == reversal.slot().getRefinedDeclaration());
        require(owner.getMember("reversed", null, false) == sequenceReversed);
        var views = new Views(sublist, reversal.slot(), sequenceReversed, emptyReversed);
        var directional = List.of(verifyWindow(joined, spanTo, firstCapture, firstCapture, true),
                verifyWindow(joined, spanFrom, firstCapture, secondCapture, false),
                verifyMeasure(joined, measure, firstCapture, secondCapture));
        var joinedSpan = verifySpan(joined, span, firstCapture, secondCapture, directional);
        var joinedSplit = verifySplit(joined, split, firstCapture, secondCapture);
        var slices = new ArrayList<Tree.Statement>();
        slices.add(joinedSpan.method());
        directional.forEach(slice -> slices.add(slice.body()));
        slices.add(joinedSplit.method());
        return new VerifiedSequenceJoins(append, prepend, tupleAppend, joined, firstCapture, secondCapture, size, first, last,
                new Indexed(index, parameter, cutover, compare, left, right, offset), iterator, views,
                new VerifiedSequences.Owner(sequence.unit(), joined, owner, slices), joinedSpan, joinedSplit);
    }

    private static Split verifySplit(Tree.ClassDefinition joined, VerifiedSequences.Split split, Value first, Value second) {
        var method = shortcut(joined, "slice");
        var actual = (Function) method.getDeclaration();
        var owner = joined.getDeclarationModel();
        var unit = owner.getUnit();
        var sequential = unit.getSequentialType(owner.getTypeParameters().getFirst().getType());
        require(actual.isShared() && actual.isActual() && !actual.isDefault() && !actual.isFormal()
                && actual.getRefinedDeclaration() == split.root()
                && actual.getTypeParameters().isEmpty() && actual.getParameterLists().size() == 1
                && actual.getFirstParameterList().getParameters().size() == 1
                && actual.getType().isExactly(unit.getTupleType(List.of(sequential, sequential), null, -1)));
        var index = value(actual.getFirstParameterList().getParameters().getFirst(), unit.getIntegerType());
        var choice = (Tree.IfExpression) term(method);
        var compare = (Tree.EqualOp) condition(choice);
        require(reads(compare.getLeftTerm(), index) && readsMember(compare.getRightTerm(), first, "size"));
        var pair = (Tree.Tuple) choice.getIfClause().getExpression().getTerm();
        var positions = pair.getSequencedArgument().getPositionalArguments();
        require(positions.size() == 2 && positions.getFirst() instanceof Tree.ListedArgument left
                && positions.getLast() instanceof Tree.ListedArgument right
                && reads(left.getExpression().getTerm(), first) && reads(right.getExpression().getTerm(), second)
                && pair.getTypeModel().isExactly(unit.getTupleType(List.of(first.getType(), second.getType()), null, -1)));
        return new Split(method, choice, pair,
                fallback(choice.getElseClause().getExpression().getTerm(), split.sequence().getDeclarationModel(), index));
    }

    private static Span verifySpan(Tree.ClassDefinition joined, VerifiedSequences.Slice span, Value first, Value second,
                                   List<DirectionalSpan> directional) {
        var owner = joined.getDeclarationModel();
        var actual = (Function) owner.getDirectMember("span", null, false);
        var method = joined.getClassBody().getStatements().stream()
                .filter(Tree.MethodDefinition.class::isInstance).map(Tree.MethodDefinition.class::cast)
                .filter(body -> body.getDeclarationModel() == actual).findFirst().orElseThrow();
        requireSlice(actual, span, 2);
        var bounds = actual.getFirstParameterList().getParameters();
        var from = value(bounds.getFirst(), owner.getUnit().getIntegerType());
        var to = value(bounds.getLast(), owner.getUnit().getIntegerType());
        require(method.getBlock().getStatements().size() == 1);
        var left = (Tree.IfStatement) method.getBlock().getStatements().getFirst();
        var right = (Tree.IfStatement) left.getElseClause().getBlock().getStatements().getFirst();
        var leftBranch = (Tree.AndOp) condition(left.getIfClause().getConditionList());
        var rightBranch = (Tree.AndOp) condition(right.getIfClause().getConditionList());
        var fromLow = (Tree.SmallAsOp) leftBranch.getLeftTerm();
        var toSeam = (Tree.EqualOp) leftBranch.getRightTerm();
        var fromSeam = (Tree.EqualOp) rightBranch.getLeftTerm();
        var toHigh = (Tree.LargeAsOp) rightBranch.getRightTerm();
        var leftEnd = (Tree.DifferenceOp) toSeam.getRightTerm();
        var rightEnd = (Tree.DifferenceOp) toHigh.getRightTerm();
        require(reads(fromLow.getLeftTerm(), from) && literal(fromLow.getRightTerm(), "0")
                && reads(toSeam.getLeftTerm(), to) && readsMember(leftEnd.getLeftTerm(), first, "size")
                && literal(leftEnd.getRightTerm(), "1")
                && reads(fromSeam.getLeftTerm(), from) && readsMember(fromSeam.getRightTerm(), first, "size")
                && reads(toHigh.getLeftTerm(), to) && reads(rightEnd.getLeftTerm(), owner.getDirectMember("size", null, false))
                && literal(rightEnd.getRightTerm(), "1"));
        require(reads(returned(left.getIfClause().getBlock()), first) && reads(returned(right.getIfClause().getBlock()), second));
        var fallback = fallback(returned(right.getElseClause().getBlock()), span.sequence(), from, to);
        return new Span(method, fallback, directional);
    }

    private static DirectionalSpan verifyWindow(Tree.ClassDefinition owner, VerifiedSequences.Slice slot,
                                               Value first, Value capture, boolean prefix) {
        var method = shortcut(owner, slot.root().getName());
        var actual = (Function) method.getDeclaration();
        requireSlice(actual, slot, 1);
        var bound = value(actual.getFirstParameterList().getParameters().getFirst(), actual.getUnit().getIntegerType());
        var choice = (Tree.IfExpression) term(method);
        var compare = (Tree.EqualOp) condition(choice);
        require(reads(compare.getLeftTerm(), bound));
        if (prefix) {
            var end = (Tree.DifferenceOp) compare.getRightTerm();
            require(readsMember(end.getLeftTerm(), first, "size") && literal(end.getRightTerm(), "1"));
        } else {
            require(readsMember(compare.getRightTerm(), first, "size"));
        }
        require(reads(choice.getIfClause().getExpression().getTerm(), capture));
        return new DirectionalSpan(slot, method, fallback(choice.getElseClause().getExpression().getTerm(), slot.sequence(), bound));
    }

    private static DirectionalSpan verifyMeasure(Tree.ClassDefinition joined, VerifiedSequences.Slice slot,
                                                 Value first, Value second) {
        var actual = (Function) joined.getDeclarationModel().getDirectMember("measure", null, false);
        var method = joined.getClassBody().getStatements().stream()
                .filter(Tree.MethodDefinition.class::isInstance).map(Tree.MethodDefinition.class::cast)
                .filter(body -> body.getDeclarationModel() == actual).findFirst().orElseThrow();
        requireSlice(actual, slot, 2);
        var bounds = actual.getFirstParameterList().getParameters();
        var from = value(bounds.getFirst(), actual.getUnit().getIntegerType());
        var length = value(bounds.getLast(), actual.getUnit().getIntegerType());
        require(method.getBlock().getStatements().size() == 1);
        var left = (Tree.IfStatement) method.getBlock().getStatements().getFirst();
        var right = (Tree.IfStatement) left.getElseClause().getBlock().getStatements().getFirst();
        var leftBranch = (Tree.AndOp) condition(left.getIfClause().getConditionList());
        var rightBranch = (Tree.AndOp) condition(right.getIfClause().getConditionList());
        var fromStart = (Tree.EqualOp) leftBranch.getLeftTerm();
        var leftLength = (Tree.EqualOp) leftBranch.getRightTerm();
        var fromSeam = (Tree.EqualOp) rightBranch.getLeftTerm();
        var rightLength = (Tree.LargeAsOp) rightBranch.getRightTerm();
        require(reads(fromStart.getLeftTerm(), from) && literal(fromStart.getRightTerm(), "0")
                && reads(leftLength.getLeftTerm(), length) && readsMember(leftLength.getRightTerm(), first, "size")
                && reads(fromSeam.getLeftTerm(), from) && readsMember(fromSeam.getRightTerm(), first, "size")
                && reads(rightLength.getLeftTerm(), length) && readsMember(rightLength.getRightTerm(), second, "size"));
        require(reads(returned(left.getIfClause().getBlock()), first) && reads(returned(right.getIfClause().getBlock()), second));
        return new DirectionalSpan(slot, method, fallback(returned(right.getElseClause().getBlock()), slot.sequence(), from, length));
    }

    private static void requireSlice(Function actual, VerifiedSequences.Slice span, int arity) {
        var owner = (ClassOrInterface) actual.getContainer();
        require(actual.isShared() && actual.isActual() && actual.getRefinedDeclaration() == span.root()
                && actual.getType().isExactly(owner.getUnit().getSequentialType(owner.getTypeParameters().getFirst().getType()))
                && actual.getParameterLists().size() == 1 && actual.getFirstParameterList().getParameters().size() == arity);
    }

    private static Tree.InvocationExpression fallback(Tree.Term term, Function target, Value... parameters) {
        var fallback = (Tree.InvocationExpression) term;
        var inputs = arguments(fallback);
        require(fallback.getPrimary() instanceof Tree.QualifiedMemberExpression member && member.getPrimary() instanceof Tree.Super
                && member.getDeclaration() == target && inputs.size() == parameters.length);
        for (int i = 0; i < parameters.length; i++) require(reads(inputs.get(i), parameters[i]));
        return fallback;
    }

    private static boolean literal(Tree.Term term, String expected) {
        return term instanceof Tree.NaturalLiteral literal && literal.getText().equals(expected);
    }

    private static Tree.Term returned(Tree.Block block) {
        require(block.getStatements().size() == 1);
        return ((Tree.Return) block.getStatements().getFirst()).getExpression().getTerm();
    }

    private static Slot slot(String name, VerifiedSequences.Owner sequence, VerifiedSequences.Owner sequential,
                             VerifiedSequences.Owner empty, VerifiedSequences.Owner arraySequence, Tree.ClassDefinition joined) {
        var root = (Function) sequential.declaration().getDirectMember(name, null, false);
        var method = method(sequence, name);
        var identity = method(empty, name);
        var concrete = method.getDeclarationModel();
        var emptyModel = identity.getDeclarationModel();
        var unit = root.getUnit();
        require(root.isFormal() && !root.isActual() && concrete.isActual() && concrete.isDefault()
                && concrete.getRefinedDeclaration() == root && emptyModel.isActual() && !emptyModel.isDefault()
                && emptyModel.getRefinedDeclaration() == root
                && arraySequence.declaration().getMember(name, null, false) == concrete
                && joined.getDeclarationModel().getMember(name, null, false) == concrete);
        for (var member : List.of(root, concrete, emptyModel)) {
            var other = member.getTypeParameters().getFirst().getType();
            var element = member == emptyModel ? unit.getNothingType()
                    : ((ClassOrInterface) member.getContainer()).getTypeParameters().getFirst().getType();
            var union = ModelUtil.unionType(element, other, unit);
            require(member.getType().isExactly(member == concrete ? unit.getSequenceType(union) : unit.getSequentialType(union)));
        }
        var branch = (Tree.IfExpression) method.getSpecifierExpression().getExpression().getTerm();
        var conditions = branch.getIfClause().getConditionList().getConditions();
        require(conditions.size() == 1);
        var nonempty = (Tree.NonemptyCondition) conditions.getFirst();
        var narrowed = (Tree.Variable) nonempty.getVariable();
        var construction = (Tree.InvocationExpression) branch.getIfClause().getExpression().getTerm();
        var args = arguments(construction);
        boolean append = name.equals("append");
        require(!nonempty.getNot() && reads(narrowed.getSpecifierExpression().getExpression().getTerm(), input(concrete))
                && construction.getPrimary() instanceof Tree.BaseTypeExpression constructor
                && constructor.getDeclaration() == joined.getDeclarationModel()
                && args.size() == 2 && args.get(append ? 0 : 1) instanceof Tree.This
                && reads(args.get(append ? 1 : 0), narrowed.getDeclarationModel())
                && branch.getElseClause().getExpression().getTerm() instanceof Tree.This
                && reads(identity.getSpecifierExpression().getExpression().getTerm(), input(emptyModel)));
        input(root);
        return new Slot(root, method, identity, nonempty, construction, (Tree.This) branch.getElseClause().getExpression().getTerm());
    }

    private static Value input(Function model) {
        var types = model.getTypeParameters();
        require(model.isShared() && !model.isDeclaredVoid() && types.size() == 1 && model.getParameterLists().size() == 1
                && !types.getFirst().isDefaulted() && !types.getFirst().isConstrained());
        var parameters = model.getFirstParameterList().getParameters();
        require(parameters.size() == 1);
        return value(parameters.getFirst(), model.getUnit().getSequentialType(types.getFirst().getType()));
    }

    private static Value value(org.eclipse.ceylon.model.typechecker.model.Parameter parameter, Type type) {
        require(!parameter.isDefaulted() && !parameter.isSequenced() && parameter.getType().isExactly(type)
                && parameter.getModel() instanceof Value value && !value.isVariable());
        return (Value) parameter.getModel();
    }

    private static Tree.MethodDeclaration method(VerifiedSequences.Owner owner, String name) {
        var declaration = owner.declaration().getDirectMember(name, null, false);
        return ((Tree.InterfaceDefinition) owner.syntax()).getInterfaceBody().getStatements().stream()
                .filter(Tree.MethodDeclaration.class::isInstance).map(Tree.MethodDeclaration.class::cast)
                .filter(method -> method.getDeclarationModel() == declaration).findFirst().orElseThrow();
    }

    private static Tree.SpecifierStatement shortcut(Tree.ClassDefinition owner, String name) {
        var model = owner.getDeclarationModel();
        var declaration = model.getDirectMember(name, null, false);
        require(declaration.isActual() && declaration.getRefinedDeclaration() == model.getSatisfiedTypes().getFirst()
                .getDeclaration().getMember(name, null, false).getRefinedDeclaration());
        return owner.getClassBody().getStatements().stream().filter(Tree.SpecifierStatement.class::isInstance)
                .map(Tree.SpecifierStatement.class::cast).filter(member -> member.getDeclaration() == declaration).findFirst().orElseThrow();
    }

    private static Tree.Term term(Tree.SpecifierStatement body) {
        return body.getSpecifierExpression().getExpression().getTerm();
    }

    private static Tree.Term condition(Tree.IfExpression expression) {
        return condition(expression.getIfClause().getConditionList());
    }

    private static Tree.Term condition(Tree.ConditionList list) {
        var conditions = list.getConditions();
        require(conditions.size() == 1);
        return ((Tree.BooleanCondition) conditions.getFirst()).getExpression().getTerm();
    }

    private static List<Tree.Term> arguments(Tree.InvocationExpression invocation) {
        require(invocation.getNamedArgumentList() == null && invocation.getPositionalArgumentList() != null);
        return invocation.getPositionalArgumentList().getPositionalArguments().stream()
                .map(argument -> ((Tree.ListedArgument) argument).getExpression().getTerm()).toList();
    }

    private static Tree.Term onlyArgument(Tree.InvocationExpression invocation) {
        var arguments = arguments(invocation);
        require(arguments.size() == 1);
        return arguments.getFirst();
    }

    private static boolean reads(Tree.Term syntax, Declaration expected) {
        return syntax instanceof Tree.BaseMemberExpression read && read.getDeclaration() == expected;
    }

    private static boolean readsMember(Tree.Term syntax, Value receiver, String name) {
        return syntax instanceof Tree.QualifiedMemberExpression read && reads(read.getPrimary(), receiver)
                && read.getDeclaration() == receiver.getType().getDeclaration().getMember(name, null, false);
    }

    private static void require(boolean condition) {
        if (!condition) throw new IllegalStateException("Unexpected pinned Sequence composition or JoinedSequence body");
    }
}
