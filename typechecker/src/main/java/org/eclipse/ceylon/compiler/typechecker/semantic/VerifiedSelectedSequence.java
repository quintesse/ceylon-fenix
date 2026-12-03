package org.eclipse.ceylon.compiler.typechecker.semantic;

import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSequences.declaration;

import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSequences.SliceShape;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

/** Source shapes used by the selected mixed library's bounded sequence projection. */
public final class VerifiedSelectedSequence {
    public record Traversal(VerifiedStreamSlice take, VerifiedStreamSlice skip) {}

    public record Slice(Function refinement, Function nativeArray) {}

    public record Slicing(List<Slice> methods, Function nativeSpan) {
        public Slicing { methods = List.copyOf(methods); }
    }

    private VerifiedSelectedSequence() {}

    public static Slicing verifySlices(Tree.ClassDefinition syntax, Tree.InterfaceDefinition sequence) {
        var owner = syntax.getDeclarationModel();
        var unit = owner.getUnit();
        var sequenceOwner = sequence.getDeclarationModel();
        var array = unit.getArrayDeclaration();
        var ranged = unit.getRangedDeclaration();
        var body = syntax.getClassBody().getStatements();
        var backing = (Tree.AttributeDeclaration) member(body, owner.getDirectMember("array", null, false));
        var element = owner.getTypeParameters().getFirst().getType();
        var sequenceElement = sequenceOwner.getTypeParameters().getFirst().getType();
        var lastIndex = owner.getMember("lastIndex", null, false);
        var size = owner.getDirectMember("size", null, false);
        require(lastIndex == sequenceOwner.getDirectMember("lastIndex", null, false), "ArraySequence slice lastIndex");
        var methods = new ArrayList<Slice>();
        for (var name : List.of("measure", "spanFrom", "spanTo")) {
            boolean measure = name.equals("measure");
            boolean suffix = name.equals("spanFrom");
            var root = (Function) ranged.getDirectMember(name, null, false);
            var defaultMethod = (Function) sequenceOwner.getDirectMember(name, null, false);
            var refinement = (Function) owner.getDirectMember(name, null, false);
            var nativeArray = (Function) array.getDirectMember(name, null, false);
            for (var method : List.of(defaultMethod, refinement, nativeArray))
                VerifiedSequences.verifySliceSignature(root, method, measure ? 2 : 1);
            require(nativeArray.isNative() && nativeArray.getType().isExactly(array.getType())
                    && defaultMethod.isDefault() && defaultMethod.getType().isExactly(unit.getSequentialType(sequenceElement))
                    && refinement.getType().isExactly(measure ? unit.getSequentialType(element)
                            : ModelUtil.union(List.of(owner.getType(), unit.getEmptyType()), unit)), name + " slice return");
            var declaration = (Tree.MethodDefinition) member(body, refinement);
            var branch = (Tree.IfStatement) only(declaration.getBlock());
            var endpoint = parameter(refinement);
            Tree.Term copied;
            if (measure) {
                var length = refinement.getFirstParameterList().getParameters().getLast().getModel();
                var any = (Tree.OrOp) condition(branch);
                var earlier = (Tree.OrOp) any.getLeftTerm();
                var outside = (Tree.LargerOp) earlier.getLeftTerm();
                var emptyLength = (Tree.SmallAsOp) earlier.getRightTerm();
                var end = (Tree.SmallAsOp) any.getRightTerm();
                var sum = (Tree.SumOp) end.getLeftTerm();
                require(reads(outside.getLeftTerm(), endpoint) && reads(outside.getRightTerm(), lastIndex)
                        && reads(emptyLength.getLeftTerm(), length) && literal(emptyLength.getRightTerm(), "0")
                        && reads(sum.getLeftTerm(), endpoint) && reads(sum.getRightTerm(), length)
                        && literal(end.getRightTerm(), "0") && empty(result(only(branch.getIfClause().getBlock()))),
                        "measure guard order and empty arm");
                copied = result(only(branch.getElseClause().getBlock()));
            } else {
                var inside = (Tree.IfStatement) only(branch.getElseClause().getBlock());
                require(result(only(branch.getIfClause().getBlock())) instanceof Tree.This self
                        && self.getTypeModel().isExactly(owner.getType())
                        && empty(result(only(inside.getElseClause().getBlock()))), name + " self and empty arms");
                if (suffix) {
                    var full = (Tree.SmallAsOp) condition(branch);
                    var clip = (Tree.SmallerOp) condition(inside);
                    require(reads(full.getLeftTerm(), endpoint) && literal(full.getRightTerm(), "0")
                            && reads(clip.getLeftTerm(), endpoint) && reads(clip.getRightTerm(), size), "spanFrom guards");
                } else {
                    var full = (Tree.LargeAsOp) condition(branch);
                    var clip = (Tree.LargeAsOp) condition(inside);
                    require(reads(full.getLeftTerm(), endpoint) && reads(full.getRightTerm(), lastIndex)
                            && reads(clip.getLeftTerm(), endpoint) && literal(clip.getRightTerm(), "0"), "spanTo guards");
                }
                copied = result(only(inside.getIfClause().getBlock()));
            }
            var construction = (Tree.InvocationExpression) copied;
            require(reads(construction.getPrimary(), owner) && construction.getTypeModel().isExactly(owner.getType()),
                    name + " constructor application");
            var copy = VerifiedSequences.verifySliceCopy(construction, refinement, backing,
                    measure ? SliceShape.MEASURE : suffix ? SliceShape.SUFFIX : SliceShape.PREFIX);
            require(copy.backingRange().getTypeModel().isExactly(backing.getDeclarationModel().getType()), name + " copied Array");
            methods.add(new Slice(refinement, nativeArray));
        }
        var span = (Function) array.getDirectMember("span", null, false);
        VerifiedSequences.verifySliceSignature((Function) ranged.getDirectMember("span", null, false), span, 2);
        require(span.isNative() && span.getType().isExactly(array.getType()), "native span signature");
        return new Slicing(methods, span);
    }

    private static Tree.Term condition(Tree.IfStatement statement) {
        var conditions = statement.getIfClause().getConditionList().getConditions();
        require(conditions.size() == 1, "single slice guard");
        return booleanTerm(conditions.getFirst());
    }

    public static Traversal verify(Tree.ClassDefinition arraySequence, Tree.InterfaceDefinition sequence,
                                   Tree.InterfaceDefinition iterable) {
        var model = arraySequence.getDeclarationModel();
        var unit = model.getUnit();
        var array = unit.getArrayDeclaration();
        var sequenceModel = sequence.getDeclarationModel();
        var iterableModel = iterable.getDeclarationModel();
        var element = model.getTypeParameters().getFirst().getType();
        var sequenceElement = sequenceModel.getTypeParameters().getFirst().getType();
        var rest = sequenceModel.getDirectMember("rest", null, false);
        var body = arraySequence.getClassBody().getStatements();
        var backing = (Tree.AttributeDeclaration) member(body, model.getDirectMember("array", null, false));
        var size = array.getDirectMember("size", null, false);
        var indexed = array.getDirectMember("getFromFirst", null, false);
        var iterator = array.getDirectMember("iterator", null, false);
        require(model.isFinal() && model.getType().getSupertype(sequenceModel).isExactly(unit.getSequenceType(element))
                && model.getMember("rest", null, false) == rest
                && model.getParameterList().getParameters().size() == 1
                && model.getParameterList().getParameters().getFirst().getModel() == backing.getDeclarationModel()
                && backing.getDeclarationModel().getType().isExactly(array.appliedType(null, List.of(element))),
                "ArraySequence initializer and inherited rest");
        var nonempty = (Tree.NotOp) booleanTerm(conditions((Tree.Assertion) body.get(1), 1).getFirst());
        require(qualified(nonempty.getTerm(), array.getDirectMember("empty", null, false),
                backing.getDeclarationModel()), "ArraySequence constructor assertion");
        var boundSize = model.getDirectMember("size", null, false);
        var boundIndexed = (Function) model.getDirectMember("getFromFirst", null, false);
        var boundIterator = model.getDirectMember("iterator", null, false);
        var lookup = (Tree.InvocationExpression) term(member(body, boundIndexed));
        var open = (Tree.InvocationExpression) term(member(body, boundIterator));
        require(qualified(term(member(body, boundSize)), size, backing.getDeclarationModel())
                && qualified(lookup.getPrimary(), indexed, backing.getDeclarationModel())
                && reads(arguments(lookup, 1).getFirst(), parameter(boundIndexed))
                && qualified(open.getPrimary(), iterator, backing.getDeclarationModel())
                && arguments(open, 0).isEmpty(), "ArraySequence backing delegates");
        var first = (Tree.AttributeGetterDefinition) member(body, model.getDirectMember("first", null, false));
        var firstSlot = (TypedDeclaration) sequenceModel.getDirectMember("first", null, false);
        require(firstSlot.isFormal() && firstSlot.getType().isExactly(sequenceElement)
                && first.getDeclarationModel().isActual() && first.getDeclarationModel().getType().isExactly(element)
                && first.getDeclarationModel().getRefinedDeclaration() == firstSlot.getRefinedDeclaration()
                && qualified(verifyFirst(first, element), array.getDirectMember("first", null, false),
                        backing.getDeclarationModel()), "ArraySequence first");

        var sequenceBody = sequence.getInterfaceBody().getStatements();
        var lastIndex = (TypedDeclaration) sequenceModel.getDirectMember("lastIndex", null, false);
        var sequenceSize = sequenceModel.getDirectMember("size", null, false);
        var last = (Tree.DifferenceOp) term(member(sequenceBody, lastIndex));
        var nested = (Tree.ClassDefinition) member(sequenceBody, sequenceModel.getDirectMember("Subsequence", null, false));
        var nestedModel = nested.getDeclarationModel();
        require(lastIndex.isDefault() && lastIndex.getType().isExactly(unit.getIntegerType())
                && reads(last.getLeftTerm(), sequenceSize) && literal(last.getRightTerm(), "1")
                && nestedModel.getContainer() == sequenceModel
                && nestedModel.getType().getSupertype(sequenceModel).isExactly(unit.getSequenceType(sequenceElement)),
                "Sequence lastIndex and nested owner");
        var positive = (Tree.DefaultOp) term(member(sequenceBody, rest));
        var choice = (Tree.ThenOp) positive.getLeftTerm();
        var larger = (Tree.LargerOp) choice.getLeftTerm();
        var construct = (Tree.InvocationExpression) choice.getRightTerm();
        var endpoints = arguments(construct, 2);
        require(reads(larger.getLeftTerm(), sequenceSize) && literal(larger.getRightTerm(), "1")
                && reads(construct.getPrimary(), nestedModel)
                && literal(endpoints.getFirst(), "1") && reads(endpoints.getLast(), lastIndex)
                && empty(positive.getRightTerm()), "Sequence rest branches");

        var take = verifySlice(iterable, "take");
        var skip = verifySlice(iterable, "skip");
        verifyView(nested, sequence, take.root(), skip.root(),
                iterableModel.getDirectMember("iterator", null, false));
        return new Traversal(take, skip);
    }

    private static void verifyView(Tree.ClassDefinition nested, Tree.InterfaceDefinition sequence,
                                   Function take, Function skip, Declaration iterator) {
        var model = nested.getDeclarationModel();
        var owner = sequence.getDeclarationModel();
        var unit = model.getUnit();
        var statements = nested.getClassBody().getStatements();
        var parameters = model.getParameterList().getParameters();
        require(parameters.size() == 2 && parameters.stream().allMatch(p -> p.getType().isExactly(unit.getIntegerType())),
                "Subsequence parameters");
        var from = parameters.getFirst().getModel();
        var to = parameters.getLast().getModel();
        var guards = conditions((Tree.Assertion) statements.getFirst(), 3);
        var fromBound = (Tree.LargeAsOp) booleanTerm(guards.get(0));
        var toBound = (Tree.LargeAsOp) booleanTerm(guards.get(1));
        var ordered = (Tree.SmallAsOp) booleanTerm(guards.get(2));
        require(reads(fromBound.getLeftTerm(), from) && literal(fromBound.getRightTerm(), "0")
                && reads(toBound.getLeftTerm(), to) && literal(toBound.getRightTerm(), "0")
                && reads(ordered.getLeftTerm(), from) && reads(ordered.getRightTerm(), to), "Subsequence assertion order");
        var first = (Tree.AttributeGetterDefinition) member(statements, model.getDirectMember("first", null, false));
        var index = (Tree.IndexExpression) verifyFirst(first, owner.getTypeParameters().getFirst().getType());
        require(outer(index.getPrimary(), sequence) && !index.getAssigned()
                && reads(((Tree.Element) index.getElementOrRange()).getExpression().getTerm(), from), "Subsequence first lookup");

        var size = model.getDirectMember("size", null, false);
        var count = (Tree.SumOp) term(member(statements, size));
        require(difference(count.getLeftTerm(), to, from) && literal(count.getRightTerm(), "1"), "Subsequence size");
        var rest = (Tree.DefaultOp) term(member(statements, model.getDirectMember("rest", null, false)));
        var choice = (Tree.ThenOp) rest.getLeftTerm();
        var singleton = (Tree.EqualOp) choice.getLeftTerm();
        var construct = (Tree.InvocationExpression) rest.getRightTerm();
        var nestedType = (Tree.QualifiedTypeExpression) construct.getPrimary();
        var endpoints = arguments(construct, 2);
        require(reads(singleton.getLeftTerm(), size) && literal(singleton.getRightTerm(), "1") && empty(choice.getRightTerm())
                && nestedType.getDeclaration() == model && outer(nestedType.getPrimary(), sequence)
                && plusOne(endpoints.getFirst(), from) && reads(endpoints.getLast(), to), "Subsequence rest captures the outer sequence");

        var get = (Function) model.getDirectMember("getFromFirst", null, false);
        var indexed = (Tree.IfExpression) term(member(statements, get));
        var guard = (Tree.WithinOp) booleanTerm(indexed.getIfClause().getConditionList().getConditions().getFirst());
        var call = (Tree.InvocationExpression) indexed.getIfClause().getExpression().getTerm();
        var position = (Tree.SumOp) arguments(call, 1).getFirst();
        var target = (Tree.QualifiedMemberExpression) call.getPrimary();
        require(guard.getLowerBound() instanceof Tree.ClosedBound && guard.getUpperBound() instanceof Tree.ClosedBound
                && literal(guard.getLowerBound().getTerm(), "0") && reads(guard.getTerm(), parameter(get))
                && difference(guard.getUpperBound().getTerm(), to, from)
                && target.getDeclaration() == owner.getMember("getFromFirst", null, false)
                && outer(target.getPrimary(), sequence)
                && reads(position.getLeftTerm(), parameter(get)) && reads(position.getRightTerm(), from)
                && reads(indexed.getElseClause().getExpression().getTerm(), unit.getNullValueDeclaration()),
                "Subsequence bounds and relative lookup");

        var open = (Tree.InvocationExpression) term(member(statements, model.getDirectMember("iterator", null, false)));
        var openSlot = (Tree.QualifiedMemberExpression) open.getPrimary();
        var skipCall = (Tree.InvocationExpression) openSlot.getPrimary();
        var skipSlot = (Tree.QualifiedMemberExpression) skipCall.getPrimary();
        var takeCall = (Tree.InvocationExpression) skipSlot.getPrimary();
        var takeSlot = (Tree.QualifiedMemberExpression) takeCall.getPrimary();
        require(openSlot.getDeclaration() == iterator && arguments(open, 0).isEmpty()
                && skipSlot.getDeclaration() == skip && reads(arguments(skipCall, 1).getFirst(), from)
                && takeSlot.getDeclaration() == take && outer(takeSlot.getPrimary(), sequence)
                && plusOne(arguments(takeCall, 1).getFirst(), to), "Subsequence take, skip and iterator");
    }

    private static VerifiedStreamSlice verifySlice(Tree.InterfaceDefinition iterable, String name) {
        var owner = iterable.getDeclarationModel();
        var body = member(iterable.getInterfaceBody().getStatements(), owner.getDirectMember(name, null, false));
        return VerifiedStreamSlice.verify((Tree.MethodDefinition) body, owner);
    }

    private static Tree.Term verifyFirst(Tree.AttributeGetterDefinition first, Type element) {
        return verifyNullableRead(first.getBlock(), element);
    }

    static Tree.Term verifyNullableRead(Tree.Block block, Type element) {
        var unit = block.getUnit();
        var branch = (Tree.IfStatement) only(block);
        var exists = (Tree.ExistsCondition) branch.getIfClause().getConditionList().getConditions().getFirst();
        var present = (Tree.Variable) exists.getVariable();
        var otherwise = branch.getElseClause().getBlock().getStatements();
        require(otherwise.size() == 2, "first assertion and fallback");
        var test = (Tree.IsCondition) conditions((Tree.Assertion) otherwise.getFirst(), 1).getFirst();
        require(!exists.getNot() && !test.getNot() && branch.getIfClause().getConditionList().getConditions().size() == 1
                && reads(result(only(branch.getIfClause().getBlock())), present.getDeclarationModel())
                && test.getType().getTypeModel().isExactly(element)
                && reads(test.getVariable().getSpecifierExpression().getExpression().getTerm(), unit.getNullValueDeclaration())
                && reads(result(otherwise.getLast()), test.getVariable().getDeclarationModel()), "first checked nullable result");
        return present.getSpecifierExpression().getExpression().getTerm();
    }

    static Tree.Statement member(List<Tree.Statement> body, Declaration model) {
        return body.stream().filter(statement -> declaration(statement) == model).findFirst().orElseThrow();
    }

    private static Tree.Term term(Tree.Statement statement) {
        return switch (statement) {
            case Tree.SpecifierStatement specifier -> specifier.getSpecifierExpression().getExpression().getTerm();
            case Tree.AttributeDeclaration attribute -> attribute.getSpecifierOrInitializerExpression().getExpression().getTerm();
            default -> throw new IllegalStateException("Expected selected sequence specifier: " + statement.getNodeType());
        };
    }

    private static List<Tree.Condition> conditions(Tree.Assertion assertion, int size) {
        var conditions = assertion.getConditionList().getConditions();
        require(conditions.size() == size, "assertion conditions");
        return conditions;
    }

    static Tree.Statement only(Tree.Block block) {
        require(block.getStatements().size() == 1, "single statement");
        return block.getStatements().getFirst();
    }

    static Tree.Term result(Tree.Statement statement) {
        return ((Tree.Return) statement).getExpression().getTerm();
    }

    static Tree.Term booleanTerm(Tree.Condition condition) {
        return ((Tree.BooleanCondition) condition).getExpression().getTerm();
    }

    static List<Tree.Term> arguments(Tree.InvocationExpression call, int size) {
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        require(call.getNamedArgumentList() == null && arguments.size() == size, "positional arguments");
        return arguments.stream().map(arg -> ((Tree.ListedArgument) arg).getExpression().getTerm()).toList();
    }

    private static Declaration parameter(Function method) {
        return method.getFirstParameterList().getParameters().getFirst().getModel();
    }

    static boolean outer(Tree.Term term, Tree.InterfaceDefinition owner) {
        return term instanceof Tree.Outer outer && outer.getTypeModel().isExactly(owner.getDeclarationModel().getType());
    }

    static boolean qualified(Tree.Term term, Declaration target, Declaration receiver) {
        return term instanceof Tree.QualifiedMemberExpression member
                && member.getDeclaration() == target && reads(member.getPrimary(), receiver);
    }

    static boolean reads(Tree.Term term, Declaration model) {
        return term instanceof Tree.BaseMemberOrTypeExpression expression && expression.getDeclaration() == model;
    }

    static boolean literal(Tree.Term term, String text) {
        return term instanceof Tree.NaturalLiteral && term.getText().equals(text);
    }

    static boolean empty(Tree.Term term) {
        return term instanceof Tree.Tuple tuple && tuple.getSequencedArgument() == null && tuple.getTypeModel().isEmpty();
    }

    private static boolean difference(Tree.Term term, Declaration to, Declaration from) {
        return term instanceof Tree.DifferenceOp minus && reads(minus.getLeftTerm(), to) && reads(minus.getRightTerm(), from);
    }

    private static boolean plusOne(Tree.Term term, Declaration value) {
        return term instanceof Tree.SumOp plus && reads(plus.getLeftTerm(), value) && literal(plus.getRightTerm(), "1");
    }

    private static void require(boolean condition, String subject) {
        if (!condition) throw new IllegalStateException("Unexpected checked selected sequence projection: " + subject);
    }
}
