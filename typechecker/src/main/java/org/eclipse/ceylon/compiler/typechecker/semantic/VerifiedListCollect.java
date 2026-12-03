package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;

import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSequences.declaration;

/** Checked owners and captures of the byte-pinned List projection and its traversal. */
public record VerifiedListCollect(Function root, Tree.MethodDefinition method, Tree.IfStatement branch,
        Tree.Return empty, Projection projection, Tree.Return result, Tree.InvocationExpression array,
        ElementRead read, Cursor cursor) {
    public record Projection(Tree.ObjectDefinition object, Tree.SpecifierStatement lastIndex,
            Tree.SpecifierStatement size, Tree.SpecifierStatement get,
            Tree.IfExpression choice, Tree.WithinOp bounds, Tree.InvocationExpression callback,
            Tree.InvocationExpression outerRead) {}

    public record ElementRead(Tree.MethodDefinition method, Tree.IfStatement branch,
            Tree.Variable element, Tree.InvocationExpression lookup, Tree.Assertion assertion) {}

    public record Cursor(Tree.MethodDefinition method, Tree.IfStatement branch, Tree.LargerOp nonempty,
            Tree.ObjectExpression object, Tree.AttributeDeclaration index, Tree.AttributeDeclaration size,
            Tree.SpecifierStatement next, Tree.LargeAsOp exhausted, Tree.Term finished,
            Tree.InvocationExpression read, Tree.PostfixIncrementOp increment, Tree.Return empty) {}

    static VerifiedListCollect verify(VerifiedSequences.Owner list, VerifiedSequences.Owner arraySequence,
                                      VerifiedSequences.Owner emptyIterator, VerifiedArray array) {
        var method = method(list, array.collect());
        var member = method.getDeclarationModel();
        var unit = method.getUnit();
        var element = list.declaration().getTypeParameters().getFirst();
        var resultType = member.getTypeParameters().getFirst();
        var callback = (Function) parameter(member);
        var root = (Function) unit.getIterableDeclaration().getDirectMember("collect", null, false);
        require(member.isShared() && member.isActual() && member.isDefault() && member.getRefinedDeclaration() == root
                && callback.getType().getDeclaration() == resultType
                && callback.getFirstParameterList().getParameters().getFirst().getType().getDeclaration() == element
                && member.getType().isUnion() && member.getType().getCaseTypes().size() == 2
                && member.getType().getCaseTypes().stream().anyMatch(t -> t.isExactly(unit.getEmptyType()))
                && member.getType().getCaseTypes().stream().anyMatch(t -> t.isExactly(unit.getSequenceType(resultType.getType()))));

        var branch = branch(method);
        var empty = returned(branch.getIfClause().getBlock());
        var other = branch.getElseClause().getBlock().getStatements();
        var object = (Tree.ObjectDefinition) other.getFirst();
        var result = (Tree.Return) other.getLast();
        var sequence = (Tree.InvocationExpression) result.getExpression().getTerm();
        var snapshot = (Tree.InvocationExpression) argument(sequence);
        require(reads(test(branch.getIfClause()), list.declaration().getMember("empty", null, false))
                && empty.getExpression().getTerm() instanceof Tree.Tuple
                && empty.getExpression().getTypeModel().isExactly(unit.getEmptyType())
                && object.getAnonymousClass().getType().getSupertype(list.declaration()).getTypeArgumentList()
                        .getFirst().getDeclaration() == resultType
                && constructor(sequence) == arraySequence.declaration()
                && constructor(snapshot) == array.declaration()
                && snapshot.getTypeModel().getTypeArgumentList().getFirst().getDeclaration() == resultType
                && sequence.getTypeModel().getTypeArgumentList().getFirst().getDeclaration() == resultType
                && reads(argument(snapshot), object.getDeclarationModel()));

        var read = verifyElementRead(list);
        var projection = verifyProjection(list, list, object, callback, read.method().getDeclarationModel());
        return new VerifiedListCollect(root, method, branch, empty, projection, result, snapshot, read,
                verifyCursor(list, read.method().getDeclarationModel(), emptyIterator));
    }

    public record SequenceBody(Tree.MethodDefinition method, Projection projection, Tree.Return result,
                               Tree.InvocationExpression array) {}

    static SequenceBody verifySequence(VerifiedSequences.Owner sequence, VerifiedSequences.Owner list,
                                       VerifiedSequences.Owner arraySequence, VerifiedArray array,
                                       Tree.MethodDefinition method, Function getElement) {
        var statements = method.getBlock().getStatements();
        require(statements.size() == 2);
        var object = (Tree.ObjectDefinition) statements.getFirst();
        var result = (Tree.Return) statements.getLast();
        var constructedSequence = (Tree.InvocationExpression) result.getExpression().getTerm();
        var snapshot = (Tree.InvocationExpression) argument(constructedSequence);
        var model = method.getDeclarationModel();
        var resultType = model.getTypeParameters().getFirst();
        require(object.getAnonymousClass().getType().getSupertype(list.declaration()).getTypeArgumentList()
                        .getFirst().getDeclaration() == resultType
                && constructor(constructedSequence) == arraySequence.declaration()
                && constructor(snapshot) == array.declaration()
                && snapshot.getTypeModel().getTypeArgumentList().getFirst().getDeclaration() == resultType
                && constructedSequence.getTypeModel().isExactly(arraySequence.declaration().appliedType(null, List.of(resultType.getType())))
                && reads(argument(snapshot), object.getDeclarationModel()));
        return new SequenceBody(method, verifyProjection(list, sequence, object, (Function) parameter(model), getElement),
                result, snapshot);
    }

    private static Projection verifyProjection(VerifiedSequences.Owner list, VerifiedSequences.Owner outerOwner,
                                                Tree.ObjectDefinition object, Function collecting, Function getElement) {
        var body = object.getClassBody().getStatements();
        require(body.size() == 3);
        var lastIndex = (Tree.SpecifierStatement) body.get(0);
        var size = (Tree.SpecifierStatement) body.get(1);
        var get = (Tree.SpecifierStatement) body.get(2);
        var model = (Function) get.getDeclaration();
        var choice = (Tree.IfExpression) term(get);
        var bounds = (Tree.WithinOp) test(choice.getIfClause());
        var callback = (Tree.InvocationExpression) choice.getIfClause().getExpression().getTerm();
        var outerRead = (Tree.InvocationExpression) argument(callback);
        var index = parameter(model);
        require(lastIndex.getSpecifierExpression() instanceof Tree.LazySpecifierExpression
                && !(size.getSpecifierExpression() instanceof Tree.LazySpecifierExpression)
                && outer(term(lastIndex), outerOwner, outerOwner.declaration().getMember("lastIndex", null, false))
                && outer(term(size), outerOwner, outerOwner.declaration().getMember("size", null, false))
                && model.getRefinedDeclaration() == list.declaration().getDirectMember("getFromFirst", null, false).getRefinedDeclaration()
                && bounds.getLowerBound() instanceof Tree.ClosedBound && bounds.getUpperBound() instanceof Tree.OpenBound
                && zero(bounds.getLowerBound().getTerm()) && reads(bounds.getTerm(), index)
                && reads(bounds.getUpperBound().getTerm(), size.getDeclaration())
                && reads(callback.getPrimary(), collecting) && outer(outerRead.getPrimary(), outerOwner, getElement)
                && reads(argument(outerRead), index)
                && reads(choice.getElseClause().getExpression().getTerm(), model.getUnit().getNullValueDeclaration()));
        return new Projection(object, lastIndex, size, get, choice, bounds, callback, outerRead);
    }

    private static ElementRead verifyElementRead(VerifiedSequences.Owner list) {
        var method = method(list, list.declaration().getDirectMember("getElement", null, false));
        var model = method.getDeclarationModel();
        var unit = model.getUnit();
        var branch = branch(method);
        var exists = (Tree.ExistsCondition) branch.getIfClause().getConditionList().getConditions().getFirst();
        var element = (Tree.Variable) exists.getVariable();
        var lookup = (Tree.InvocationExpression) element.getSpecifierExpression().getExpression().getTerm();
        var otherwise = branch.getElseClause().getBlock();
        var assertion = (Tree.Assertion) otherwise.getStatements().getFirst();
        var test = (Tree.IsCondition) assertion.getConditionList().getConditions().getFirst();
        require(reads(lookup.getPrimary(), list.declaration().getDirectMember("getFromFirst", null, false))
                && reads(argument(lookup), parameter(model))
                && reads(returned(branch.getIfClause().getBlock()).getExpression().getTerm(),
                        element.getDeclarationModel())
                && test.getType().getTypeModel().getDeclaration() == list.declaration().getTypeParameters().getFirst()
                && reads(test.getVariable().getSpecifierExpression().getExpression().getTerm(), unit.getNullValueDeclaration())
                && reads(returned(otherwise).getExpression().getTerm(), test.getVariable().getDeclarationModel()));
        return new ElementRead(method, branch, element, lookup, assertion);
    }

    private static Cursor verifyCursor(VerifiedSequences.Owner list, Function getElement,
                                       VerifiedSequences.Owner emptyIterator) {
        var method = method(list, list.declaration().getDirectMember("iterator", null, false));
        var branch = branch(method);
        var nonempty = (Tree.LargerOp) test(branch.getIfClause());
        var object = (Tree.ObjectExpression) returned(branch.getIfClause().getBlock()).getExpression().getTerm();
        var body = object.getClassBody().getStatements();
        var index = (Tree.AttributeDeclaration) body.get(0);
        var size = (Tree.AttributeDeclaration) body.get(1);
        var next = (Tree.SpecifierStatement) body.get(2);
        var result = (Tree.DefaultOp) term(next);
        var whenDone = (Tree.ThenOp) result.getLeftTerm();
        var exhausted = (Tree.LargeAsOp) whenDone.getLeftTerm();
        var read = (Tree.InvocationExpression) result.getRightTerm();
        var increment = (Tree.PostfixIncrementOp) argument(read);
        var empty = returned(branch.getElseClause().getBlock());
        var listSize = list.declaration().getDirectMember("size", null, false);
        var unit = method.getUnit();
        require(reads(nonempty.getLeftTerm(), listSize) && zero(nonempty.getRightTerm())
                && index.getDeclarationModel().isVariable() && zero(index.getSpecifierOrInitializerExpression().getExpression().getTerm())
                && outer(size.getSpecifierOrInitializerExpression().getExpression().getTerm(), list, listSize)
                && next.getDeclaration().getRefinedDeclaration() == unit.getIteratorDeclaration().getDirectMember("next", null, false)
                && reads(exhausted.getLeftTerm(), index.getDeclarationModel()) && reads(exhausted.getRightTerm(), size.getDeclarationModel())
                && reads(whenDone.getRightTerm(), unit.getLanguageModuleDeclaration("finished"))
                && reads(read.getPrimary(), getElement) && reads(increment.getTerm(), index.getDeclarationModel())
                && reads(empty.getExpression().getTerm(), emptyIterator.syntax().getDeclarationModel()));
        return new Cursor(method, branch, nonempty, object, index, size, next, exhausted,
                whenDone.getRightTerm(), read, increment, empty);
    }

    private static Tree.MethodDefinition method(VerifiedSequences.Owner list, Declaration model) {
        var syntax = (Tree.InterfaceDefinition) list.syntax();
        return (Tree.MethodDefinition) syntax.getInterfaceBody().getStatements().stream()
                .filter(node -> declaration(node) == model).findFirst().orElseThrow();
    }
    private static Tree.IfStatement branch(Tree.MethodDefinition method) {
        return (Tree.IfStatement) method.getBlock().getStatements().getFirst();
    }
    private static Tree.Return returned(Tree.Block block) { return (Tree.Return) block.getStatements().getLast(); }
    private static Tree.Term test(Tree.IfClause clause) {
        return ((Tree.BooleanCondition) clause.getConditionList().getConditions().getFirst()).getExpression().getTerm();
    }
    private static Tree.Term term(Tree.SpecifierStatement specifier) {
        return specifier.getSpecifierExpression().getExpression().getTerm();
    }
    private static Tree.Term argument(Tree.InvocationExpression call) {
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        require(arguments.size() == 1);
        return ((Tree.ListedArgument) arguments.getFirst()).getExpression().getTerm();
    }
    private static Declaration parameter(Function function) {
        var parameters = function.getFirstParameterList().getParameters();
        require(parameters.size() == 1);
        return parameters.getFirst().getModel();
    }
    private static Declaration constructor(Tree.InvocationExpression call) {
        return ((Tree.BaseTypeExpression) call.getPrimary()).getDeclaration();
    }
    private static boolean reads(Tree.Term term, Declaration model) {
        return term instanceof Tree.BaseMemberExpression read && read.getDeclaration() == model;
    }
    private static boolean outer(Tree.Term term, VerifiedSequences.Owner list, Declaration model) {
        return term instanceof Tree.QualifiedMemberExpression read && read.getDeclaration() == model
                && read.getPrimary() instanceof Tree.Outer receiver
                && receiver.getTypeModel().isExactly(list.declaration().getType());
    }
    private static boolean zero(Tree.Term term) { return term instanceof Tree.NaturalLiteral && "0".equals(term.getText()); }
    private static void require(boolean condition) {
        if (!condition) throw new IllegalStateException("Pinned List.collect body mismatch");
    }
}
