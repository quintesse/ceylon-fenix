package org.eclipse.ceylon.compiler.typechecker.semantic;

import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSelectedSequence.*;

import java.util.List;
import java.util.function.Predicate;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

/** The checked bodies of the selected Sequence span protocol. */
public final class VerifiedSelectedSpans {
    public record Bodies(List<Tree.Statement> arraySequence, List<Tree.Statement> sequence, List<Tree.Statement> subsequence,
                         List<Tree.Statement> reverse, Tree.SpecifierStatement next, List<Tree.Statement> clamps,
                         Declaration nativeLast) {}

    private VerifiedSelectedSpans() {}

    public static Bodies verify(Tree.ClassDefinition arraySequence, Tree.InterfaceDefinition sequence, Tree.ClassDefinition integer) {
        var sequenceOwner = sequence.getDeclarationModel();
        var unit = sequenceOwner.getUnit();
        var array = unit.getArrayDeclaration();
        var arrayOwner = arraySequence.getDeclarationModel();
        var element = sequenceOwner.getTypeParameters().getFirst().getType();
        var arrayElement = arrayOwner.getTypeParameters().getFirst().getType();
        var spanRoot = (Function) unit.getRangedDeclaration().getDirectMember("span", null, false);
        var arraySpan = (Tree.MethodDefinition) directBody(arraySequence, "span");
        var sequenceSpan = (Tree.MethodDefinition) body(sequence, "span");
        var span = sequenceSpan.getDeclarationModel();
        var nativeSpan = (Function) array.getDirectMember("span", null, false);
        for (var method : List.of(span, arraySpan.getDeclarationModel(), nativeSpan))
            VerifiedSequences.verifySliceSignature(spanRoot, method, 2);
        require(span.getType().isExactly(unit.getSequentialType(element))
                && arraySpan.getDeclarationModel().getType().isExactly(unit.getSequentialType(arrayElement))
                && nativeSpan.isNative() && nativeSpan.getType().isExactly(array.getType()), "span result contract");

        var sublist = (Tree.MethodDeclaration) body(sequence, "sublist");
        var sublistModel = sublist.getDeclarationModel();
        var reversed = (Tree.AttributeDeclaration) body(sequence, "reversed");
        var reverse = (Tree.ClassDefinition) body(sequence, "Reverse");
        var subsequence = (Tree.ClassDefinition) body(sequence, "Subsequence");
        var getElement = (Tree.MethodDefinition) body(sequence, "getElement");
        var lastIndex = sequenceOwner.getDirectMember("lastIndex", null, false);
        var arrayLast = (Tree.AttributeGetterDefinition) directBody(arraySequence, "last");
        var nativeLast = (TypedDeclaration) array.getDirectMember("last", null, false);
        var viewLast = (Tree.AttributeGetterDefinition) directBody(subsequence, "last");
        var backing = (Tree.AttributeDeclaration) directBody(arraySequence, "array");
        var lastSlot = (TypedDeclaration) sequenceOwner.getDirectMember("last", null, false);
        require(lastSlot.isFormal() && lastSlot.getType().isExactly(element)
                && arrayLast.getDeclarationModel().isActual() && arrayLast.getDeclarationModel().getType().isExactly(arrayElement)
                && arrayLast.getDeclarationModel().getRefinedDeclaration() == lastSlot.getRefinedDeclaration()
                && viewLast.getDeclarationModel().isActual() && viewLast.getDeclarationModel().getType().isExactly(element)
                && viewLast.getDeclarationModel().getRefinedDeclaration() == lastSlot.getRefinedDeclaration(), "checked last refinements");
        require(nativeLast.isNative() && nativeLast.getType().isExactly(unit.getOptionalType(array.getType().getTypeArgumentList().getFirst()))
                && qualified(verifyNullableRead(arrayLast.getBlock(), arrayElement), nativeLast, backing.getDeclarationModel()),
                "ArraySequence native last");
        var range = (Tree.IndexExpression) verifyNullableRead(viewLast.getBlock(), element);
        var viewOwner = subsequence.getDeclarationModel();
        var viewFrom = viewOwner.getDirectMember("from", null, false);
        var viewTo = viewOwner.getDirectMember("to", null, false);
        require(!range.getAssigned() && outer(range.getPrimary(), sequence)
                && reads(((Tree.Element) range.getElementOrRange()).getExpression().getTerm(), viewTo), "Subsequence last endpoint");

        var get = sequenceOwner.getMember("getFromFirst", null, false);
        var read = (Tree.InvocationExpression) verifyNullableRead(getElement.getBlock(), element);
        require(!getElement.getDeclarationModel().isShared() && getElement.getDeclarationModel().getType().isExactly(element)
                && reads(read.getPrimary(), get) && reads(arguments(read, 1).getFirst(), parameter(getElement.getDeclarationModel(), 0)),
                "Sequence checked getElement read");

        var cases = direction(arraySpan);
        for (int index = 0; index < cases.size(); index++) {
            boolean ascending = index == 0;
            var branch = cases.get(index);
            var method = arraySpan.getDeclarationModel();
            verifyOutside(branch, method, lastIndex, ascending);
            require(empty(value(branch.getIfClause().getExpression())), "ArraySequence empty arm");
            var wrap = (Tree.InvocationExpression) value(branch.getElseClause().getExpression());
            var copy = VerifiedSequences.verifySliceCopy(wrap, method, backing, VerifiedSequences.SliceShape.SPAN);
            require(reads(wrap.getPrimary(), arrayOwner) && wrap.getTypeModel().isExactly(arrayOwner.getType())
                    && copy.backingRange().getTypeModel().isExactly(backing.getDeclarationModel().getType()),
                    "ArraySequence span constructor and backing application");
        }

        var sequenceCopies = VerifiedSequences.verifySpanBody(sequenceSpan, arrayOwner, array, sublistModel,
                reversed.getDeclarationModel(), unit.getSequentialDeclaration().getDirectMember("reversed", null, false));
        for (var copy : sequenceCopies.copies())
            require(copy.wrap().getTypeModel().isExactly(arrayOwner.appliedType(null, List.of(element)))
                    && copy.array().getTypeModel().isExactly(array.appliedType(null, List.of(element))), "Sequence copied element application");
        cases = direction(sequenceSpan);
        for (int index = 0; index < cases.size(); index++) {
            boolean ascending = index == 0;
            var branch = cases.get(index);
            verifyOutside(branch, span, lastIndex, ascending);
            var full = (Tree.IfExpression) value(branch.getElseClause().getExpression());
            var both = (Tree.AndOp) condition(full);
            var from = parameter(span, 0);
            var to = parameter(span, 1);
            compare(both.getLeftTerm(), Tree.SmallAsOp.class, read(ascending ? from : to), zero());
            compare(both.getRightTerm(), Tree.LargeAsOp.class, read(ascending ? to : from), read(lastIndex));
        }
        var largest = verifyClamp(integer, "largest", Tree.LargerOp.class);
        var smallest = verifyClamp(integer, "smallest", Tree.SmallerOp.class);
        var sublistChoice = choice(specified(sublist));
        var ordered = (Tree.AndOp) sublistChoice.getLeftTerm();
        var earlier = (Tree.AndOp) ordered.getLeftTerm();
        var from = parameter(sublistModel, 0);
        var to = parameter(sublistModel, 1);
        compare(earlier.getLeftTerm(), Tree.SmallAsOp.class, read(from), read(to));
        compare(earlier.getRightTerm(), Tree.SmallAsOp.class, read(from), read(lastIndex));
        compare(ordered.getRightTerm(), Tree.LargeAsOp.class, read(to), zero());
        require(empty(((Tree.DefaultOp) specified(sublist)).getRightTerm())
                && sublistModel.isDefault() && sublistModel.getType().isExactly(unit.getSequentialType(element))
                && arrayOwner.getMember("sublist", null, false) == sublistModel,
                "Sequence sublist contract");
        var create = (Tree.InvocationExpression) sublistChoice.getRightTerm();
        require(reads(create.getPrimary(), subsequence.getDeclarationModel()), "Sequence Subsequence construction");
        var bounds = named(create, subsequence.getDeclarationModel().getParameterList().getParameters());
        clamp(bounds.getFirst(), largest, zero(), read(from));
        clamp(bounds.getLast(), smallest, read(lastIndex), read(to));

        var viewSublist = (Tree.SpecifierStatement) directBody(subsequence, "sublist");
        var viewSpan = (Tree.SpecifierStatement) directBody(subsequence, "span");
        VerifiedSequences.verifySliceSignature(spanRoot, (Function) viewSpan.getDeclaration(), 2);
        var chosen = choice(specified(viewSpan));
        var ownSpan = (Function) viewSpan.getDeclaration();
        compare(chosen.getLeftTerm(), Tree.SmallAsOp.class, read(parameter(ownSpan, 0)), read(parameter(ownSpan, 1)));
        translate(sequence, (Function) viewSublist.getDeclaration(), (Tree.InvocationExpression) specified(viewSublist),
                sublistModel, viewFrom, viewTo, largest, smallest, false);
        translate(sequence, ownSpan, (Tree.InvocationExpression) chosen.getRightTerm(), span, viewFrom, viewTo, largest, smallest, false);
        translate(sequence, ownSpan, (Tree.InvocationExpression) ((Tree.DefaultOp) specified(viewSpan)).getRightTerm(),
                span, viewFrom, viewTo, largest, smallest, true);

        var reverseOwner = reverse.getDeclarationModel();
        var reverseFactory = (Tree.InvocationExpression) reversed.getSpecifierOrInitializerExpression().getExpression().getTerm();
        require(reads(reverseFactory.getPrimary(), reverseOwner) && arguments(reverseFactory, 0).isEmpty()
                && reversed.getDeclarationModel().isDefault()
                && reverseOwner.getType().getSupertype(sequenceOwner).isExactly(unit.getSequenceType(element)), "Sequence reverse construction");
        var reverseSize = (Tree.SpecifierStatement) directBody(reverse, "size");
        var reverseFirst = (Tree.SpecifierStatement) directBody(reverse, "first");
        var reverseLast = (Tree.SpecifierStatement) directBody(reverse, "last");
        var reverseAgain = (Tree.SpecifierStatement) directBody(reverse, "reversed");
        require(outerMember(specified(reverseSize), sequenceOwner.getMember("size", null, false), sequence)
                && outerMember(specified(reverseFirst), sequenceOwner.getDirectMember("last", null, false), sequence)
                && outerMember(specified(reverseLast), sequenceOwner.getDirectMember("first", null, false), sequence)
                && outer(specified(reverseAgain), sequence), "Reverse delegated properties");

        var outerIndex = (Tree.MethodDeclaration) directBody(reverse, "outerIndex");
        var index = outerIndex.getDeclarationModel();
        var difference = (Tree.DifferenceOp) specified(outerIndex);
        var lastIndexRead = (Tree.DifferenceOp) difference.getLeftTerm();
        require(reads(lastIndexRead.getLeftTerm(), reverseSize.getDeclaration()) && literal(lastIndexRead.getRightTerm(), "1")
                && reads(difference.getRightTerm(), parameter(index, 0)), "Reverse index subtraction");
        var reverseGet = (Tree.SpecifierStatement) directBody(reverse, "getFromFirst");
        var delegate = (Tree.InvocationExpression) specified(reverseGet);
        require(outerMember(delegate.getPrimary(), get, sequence), "Reverse indexed delegate");
        translation(arguments(delegate, 1).getFirst(), index, read(parameter((Function) reverseGet.getDeclaration(), 0)));
        var reverseSpan = (Tree.SpecifierStatement) directBody(reverse, "span");
        var reverseSpanModel = (Function) reverseSpan.getDeclaration();
        VerifiedSequences.verifySliceSignature(spanRoot, reverseSpanModel, 2);
        var reversedRange = (Tree.IndexExpression) specified(reverseSpan);
        var endpoints = (Tree.ElementRange) reversedRange.getElementOrRange();
        require(!reversedRange.getAssigned() && outer(reversedRange.getPrimary(), sequence) && endpoints.getLength() == null,
                "Reverse outer span");
        translation(value(endpoints.getLowerBound()), index, read(parameter(reverseSpanModel, 0)));
        translation(value(endpoints.getUpperBound()), index, read(parameter(reverseSpanModel, 1)));

        var reverseIterator = (Tree.SpecifierStatement) directBody(reverse, "iterator");
        var let = (Tree.LetExpression) specified(reverseIterator);
        var captured = (Tree.Variable) let.getLetClause().getVariables().getFirst();
        var cursor = (Tree.ObjectExpression) value(let.getLetClause().getExpression());
        var cursorBody = cursor.getClassBody().getStatements();
        require(let.getLetClause().getVariables().size() == 1 && outer(value(captured.getSpecifierExpression().getExpression()), sequence)
                && cursorBody.size() == 3, "Reverse iterator captures the outer sequence");
        var position = (Tree.AttributeDeclaration) cursorBody.getFirst();
        translation(value(position.getSpecifierOrInitializerExpression().getExpression()), index, zero());
        var next = (Tree.SpecifierStatement) cursorBody.get(1);
        var nextTerm = (Tree.DefaultOp) specified(next);
        var stop = choice(nextTerm);
        compare(stop.getLeftTerm(), Tree.SmallerOp.class, read(position.getDeclarationModel()), zero());
        var lookup = (Tree.InvocationExpression) nextTerm.getRightTerm();
        var argument = (Tree.PostfixDecrementOp) arguments(lookup, 1).getFirst();
        require(position.getDeclarationModel().isVariable()
                && reads(stop.getRightTerm(), unit.getLanguageModuleDeclaration("finished"))
                && reads(argument.getTerm(), position.getDeclarationModel())
                && qualified(lookup.getPrimary(), getElement.getDeclarationModel(), captured.getDeclarationModel()), "Reverse cursor cutoff and postdecrement");
        return new Bodies(List.of(arraySpan, arrayLast), List.of(sequenceSpan, sublist, reversed, getElement),
                List.of(viewLast, viewSublist, viewSpan),
                List.of(reverse, reverseSize, reverseFirst, reverseLast, reverseAgain, outerIndex, reverseGet, reverseSpan, reverseIterator, position),
                next, List.of(largest, smallest), nativeLast);
    }

    private static Tree.MethodDeclaration verifyClamp(Tree.ClassDefinition integer, String name, Class<? extends Tree.BinaryOperatorExpression> kind) {
        var method = (Tree.MethodDeclaration) directBody(integer, name);
        var model = method.getDeclarationModel();
        var type = integer.getUnit().getIntegerType();
        require(model.isStatic() && model.isShared() && model.getType().isExactly(type)
                && model.getParameterLists().size() == 1 && model.getFirstParameterList().getParameters().size() == 2
                && model.getFirstParameterList().getParameters().stream().allMatch(p -> p.getType().isExactly(type)),
                name + " Integer clamp signature");
        var branch = (Tree.IfExpression) specified(method);
        var first = parameter(model, 0);
        var second = parameter(model, 1);
        compare(condition(branch), kind, read(first), read(second));
        require(reads(value(branch.getIfClause().getExpression()), first)
                && reads(value(branch.getElseClause().getExpression()), second), name + " Integer clamp selection");
        return method;
    }

    private static void translate(Tree.InterfaceDefinition sequence, Function source, Tree.InvocationExpression call,
                                  Function target, Declaration fromField, Declaration toField,
                                  Tree.MethodDeclaration largest, Tree.MethodDeclaration smallest, boolean reverse) {
        require(outerMember(call.getPrimary(), target, sequence), "Subsequence outer slice");
        var bounds = named(call, target.getFirstParameterList().getParameters());
        var from = parameter(source, 0);
        var to = parameter(source, 1);
        var lower = reverse ? toField : fromField;
        var upper = reverse ? fromField : toField;
        clamp(bounds.getFirst(), reverse ? smallest : largest, shifted(from, fromField), term -> selfField(term, lower));
        clamp(bounds.getLast(), reverse ? largest : smallest, shifted(to, fromField), term -> selfField(term, upper));
    }

    private static Predicate<Tree.Term> shifted(Declaration parameter, Declaration from) {
        return term -> term instanceof Tree.SumOp sum && reads(sum.getLeftTerm(), parameter) && selfField(sum.getRightTerm(), from);
    }

    private static boolean selfField(Tree.Term term, Declaration field) {
        return term instanceof Tree.QualifiedMemberExpression member && member.getDeclaration() == field
                && member.getPrimary() instanceof Tree.This;
    }

    private static void clamp(Tree.Term term, Tree.MethodDeclaration clamp, Predicate<Tree.Term> left, Predicate<Tree.Term> right) {
        var call = (Tree.InvocationExpression) term;
        var target = (Tree.QualifiedMemberExpression) call.getPrimary();
        var values = arguments(call, 2);
        require(target.getDeclaration() == clamp.getDeclarationModel() && target.getStaticMethodReference()
                && reads(target.getPrimary(), clamp.getDeclarationModel().getContainer() instanceof Declaration owner ? owner : null)
                && left.test(values.getFirst()) && right.test(values.getLast()), "checked ordered clamp");
    }

    private static List<Tree.IfExpression> direction(Tree.MethodDefinition method) {
        var branch = (Tree.IfStatement) only(method.getBlock());
        compare(booleanTerm(branch.getIfClause().getConditionList().getConditions().getFirst()), Tree.SmallAsOp.class,
                read(parameter(method.getDeclarationModel(), 0)), read(parameter(method.getDeclarationModel(), 1)));
        require(branch.getIfClause().getConditionList().getConditions().size() == 1, "one span direction guard");
        return List.of((Tree.IfExpression) result(only(branch.getIfClause().getBlock())),
                (Tree.IfExpression) result(only(branch.getElseClause().getBlock())));
    }

    private static void verifyOutside(Tree.IfExpression branch, Function method, Declaration lastIndex, boolean ascending) {
        var outside = (Tree.OrOp) condition(branch);
        var from = parameter(method, 0);
        var to = parameter(method, 1);
        compare(outside.getLeftTerm(), Tree.SmallerOp.class, read(ascending ? to : from), zero());
        compare(outside.getRightTerm(), Tree.LargerOp.class, read(ascending ? from : to), read(lastIndex));
    }

    private static void translation(Tree.Term term, Function index, Predicate<Tree.Term> operand) {
        var call = (Tree.InvocationExpression) term;
        require(reads(call.getPrimary(), index) && operand.test(arguments(call, 1).getFirst()), "Reverse translated index");
    }

    private static void compare(Tree.Term term, Class<? extends Tree.BinaryOperatorExpression> kind,
                                Predicate<Tree.Term> left, Predicate<Tree.Term> right) {
        require(kind.isInstance(term), "expected " + kind.getSimpleName());
        var binary = kind.cast(term);
        require(left.test(binary.getLeftTerm()) && right.test(binary.getRightTerm()), "ordered " + kind.getSimpleName() + " operands");
    }

    private static List<Tree.Term> named(Tree.InvocationExpression call, List<org.eclipse.ceylon.model.typechecker.model.Parameter> parameters) {
        var arguments = call.getNamedArgumentList();
        require(call.getPositionalArgumentList() == null && arguments != null && arguments.getSequencedArgument() == null
                && arguments.getNamedArguments().size() == 2, "two written named bounds");
        var from = (Tree.SpecifiedArgument) arguments.getNamedArguments().getFirst();
        var to = (Tree.SpecifiedArgument) arguments.getNamedArguments().getLast();
        require(from.getParameter() == parameters.getFirst() && to.getParameter() == parameters.getLast(), "source order of named bounds");
        return List.of(value(from.getSpecifierExpression().getExpression()), value(to.getSpecifierExpression().getExpression()));
    }

    private static Tree.Statement directBody(Tree.ClassDefinition owner, String name) {
        return member(owner.getClassBody().getStatements(), owner.getDeclarationModel().getDirectMember(name, null, false));
    }

    private static Tree.Statement body(Tree.InterfaceDefinition owner, String name) {
        return member(owner.getInterfaceBody().getStatements(), owner.getDeclarationModel().getDirectMember(name, null, false));
    }

    private static Tree.Term specified(Tree.Statement statement) {
        return switch (statement) {
            case Tree.MethodDeclaration method -> value(method.getSpecifierExpression().getExpression());
            case Tree.SpecifierStatement method -> value(method.getSpecifierExpression().getExpression());
            default -> throw new IllegalStateException("Unexpected checked span specifier " + statement.getNodeType());
        };
    }

    private static Tree.Term condition(Tree.IfExpression branch) {
        var conditions = branch.getIfClause().getConditionList().getConditions();
        require(conditions.size() == 1, "single branch condition");
        return booleanTerm(conditions.getFirst());
    }

    private static Tree.ThenOp choice(Tree.Term term) { return (Tree.ThenOp) ((Tree.DefaultOp) term).getLeftTerm(); }
    private static Tree.Term value(Tree.Expression expression) { return expression.getTerm(); }
    private static Predicate<Tree.Term> zero() { return term -> literal(term, "0"); }
    private static Predicate<Tree.Term> read(Declaration declaration) { return term -> reads(term, declaration); }
    private static Declaration parameter(Function method, int index) { return method.getFirstParameterList().getParameters().get(index).getModel(); }

    private static boolean outerMember(Tree.Term term, Declaration declaration, Tree.InterfaceDefinition sequence) {
        return term instanceof Tree.QualifiedMemberExpression member
                && member.getDeclaration() == declaration && outer(member.getPrimary(), sequence);
    }

    private static void require(boolean condition, String part) {
        if (!condition) throw new IllegalStateException("Unexpected checked selected span projection: " + part);
    }
}
