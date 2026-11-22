package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Checked owners, cursor initialization and state transition of the pinned Iterable.paired body. */
public record VerifiedAdjacentPairs(Tree.AttributeDeclaration getter, Tree.ObjectExpression wrapper,
        Tree.SpecifierStatement iterator, Tree.Variable upstream, Tree.Outer source, Tree.ObjectExpression cursor,
        Tree.AttributeDeclaration previous, Tree.MethodDefinition next, Tree.IsCondition head, Tree.Return pair) {

    public Value root() { return getter.getDeclarationModel(); }

    static VerifiedAdjacentPairs verify(Tree.AttributeDeclaration getter, Interface iterable) {
        var model = getter.getDeclarationModel();
        var unit = model.getUnit();
        var element = iterable.getTypeParameters().getFirst().getType();
        var pairType = unit.getTupleType(List.of(element, element), null, -1);
        var result = unit.getIterableType(pairType);
        var iterator = unit.getIteratorDeclaration();
        var iteratorType = unit.getIteratorType(pairType);
        var finished = (TypeDeclaration) unit.getLanguageModuleDeclaration("Finished");
        var finishedType = unit.getType(finished);
        var payload = ModelUtil.unionType(element, finishedType, unit);
        require(model.isDefault() && !model.isActual() && !model.isVariable()
                && model.getType().isExactly(result));
        var wrapper = (Tree.ObjectExpression) getter.getSpecifierOrInitializerExpression().getExpression().getTerm();
        require(wrapper.getAnonymousClass().getType().getSupertype(iterable).isExactly(result));
        var wrapperBody = wrapper.getClassBody().getStatements();
        require(wrapperBody.size() == 3);
        var open = (Tree.SpecifierStatement) wrapperBody.getLast();
        var openModel = (Function) open.getDeclaration();
        var openSlot = iterable.getDirectMember("iterator", null, false);
        require(openModel.getRefinedDeclaration() == openSlot && openModel.getType().isExactly(iteratorType)
                && openModel.getFirstParameterList().getParameters().isEmpty());
        var let = (Tree.LetExpression) open.getSpecifierExpression().getExpression().getTerm();
        require(let.getLetClause().getVariables().size() == 1);
        var upstream = (Tree.Variable) let.getLetClause().getVariables().getFirst();
        var upstreamModel = upstream.getDeclarationModel();
        var opening = (Tree.InvocationExpression) upstream.getSpecifierExpression().getExpression().getTerm();
        var outer = (Tree.Outer) ((Tree.QualifiedMemberExpression) opening.getPrimary()).getPrimary();
        require(!upstreamModel.isVariable() && upstreamModel.getType().isExactly(unit.getIteratorType(element))
                && invokes(opening, outer, openSlot) && outer.getTypeModel().isExactly(iterable.getType()));
        var cursor = (Tree.ObjectExpression) let.getLetClause().getExpression().getTerm();
        require(cursor.getAnonymousClass().getType().getSupertype(iterator).isExactly(iteratorType));
        var cursorBody = cursor.getClassBody().getStatements();
        require(cursorBody.size() == 2);
        var previous = (Tree.AttributeDeclaration) cursorBody.getFirst();
        var state = previous.getDeclarationModel();
        var seed = (Tree.InvocationExpression) previous.getSpecifierOrInitializerExpression().getExpression().getTerm();
        var nextSlot = iterator.getDirectMember("next", null, false);
        require(state.isVariable() && !state.isShared() && state.getType().isExactly(payload)
                && pulls(seed, upstreamModel, nextSlot));
        var next = (Tree.MethodDefinition) cursorBody.getLast();
        var nextModel = next.getDeclarationModel();
        require(nextModel.getRefinedDeclaration() == nextSlot && nextModel.getFirstParameterList().getParameters().isEmpty()
                && nextModel.getType().isExactly(ModelUtil.unionType(pairType, finishedType, unit)));
        var statements = next.getBlock().getStatements();
        require(statements.size() == 1);
        var advance = (Tree.IfStatement) statements.getFirst();
        var conditions = advance.getIfClause().getConditionList().getConditions();
        require(conditions.size() == 2);
        var head = (Tree.IsCondition) conditions.getFirst();
        var tip = (Tree.IsCondition) conditions.getLast();
        var headVariable = capture(head, finished, element);
        var tipVariable = capture(tip, finished, element);
        require(reads(headVariable.getSpecifierExpression().getExpression().getTerm(), state)
                && pulls((Tree.InvocationExpression) tipVariable.getSpecifierExpression().getExpression().getTerm(),
                        upstreamModel, nextSlot));
        var success = advance.getIfClause().getBlock().getStatements();
        require(success.size() == 2);
        var store = (Tree.SpecifierStatement) success.getFirst();
        require(!store.getRefinement() && reads(store.getBaseMemberExpression(), state)
                && reads(store.getSpecifierExpression().getExpression().getTerm(), tipVariable.getDeclarationModel()));
        var pair = (Tree.Return) success.getLast();
        var tuple = (Tree.Tuple) pair.getExpression().getTerm();
        var positions = tuple.getSequencedArgument().getPositionalArguments();
        require(tuple.getTypeModel().isExactly(pairType) && positions.size() == 2
                && reads(listed(positions.getFirst()), headVariable.getDeclarationModel())
                && reads(listed(positions.getLast()), tipVariable.getDeclarationModel()));
        var exhausted = advance.getElseClause().getBlock().getStatements();
        require(exhausted.size() == 1 && reads(((Tree.Return) exhausted.getFirst()).getExpression().getTerm(),
                unit.getLanguageModuleDeclaration("finished")));
        return new VerifiedAdjacentPairs(getter, wrapper, open, upstream, outer, cursor, previous, next, head, pair);
    }

    static Tree.AttributeDeclaration verifyEmpty(Tree.AttributeDeclaration getter, Interface iterable) {
        var model = getter.getDeclarationModel();
        var empty = model.getUnit().getEmptyType();
        var expression = getter.getSpecifierOrInitializerExpression().getExpression().getTerm();
        require(model.isShared() && model.isActual() && !model.isVariable()
                && model.getRefinedDeclaration() == iterable.getDirectMember("paired", null, false)
                && model.getType().isExactly(empty) && expression instanceof Tree.This
                && expression.getTypeModel().isExactly(empty));
        return getter;
    }

    private static Tree.Variable capture(Tree.IsCondition condition, Declaration finished, Type element) {
        var variable = (Tree.Variable) condition.getVariable();
        require(condition.getNot() && condition.getType().getTypeModel().getDeclaration() == finished
                && variable.getDeclarationModel().getType().isExactly(element));
        return variable;
    }

    private static boolean pulls(Tree.InvocationExpression call, Declaration cursor, Declaration next) {
        return call.getPrimary() instanceof Tree.QualifiedMemberExpression access
                && reads(access.getPrimary(), cursor) && invokes(call, access.getPrimary(), next);
    }

    private static boolean invokes(Tree.InvocationExpression call, Tree.Term receiver, Declaration slot) {
        return call.getPrimary() instanceof Tree.QualifiedMemberExpression access && access.getPrimary() == receiver
                && access.getDeclaration() == slot && access.getMemberOperator() instanceof Tree.MemberOp
                && call.getNamedArgumentList() == null && call.getPositionalArgumentList().getPositionalArguments().isEmpty();
    }

    private static Tree.Term listed(Tree.PositionalArgument argument) {
        return ((Tree.ListedArgument) argument).getExpression().getTerm();
    }

    private static boolean reads(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression read && read.getDeclaration() == declaration;
    }

    private static void require(boolean checked) {
        if (!checked) throw new IllegalStateException("Unexpected pinned Iterable.paired signature or body");
    }
}
