package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Checked wrapper, counter and switch from the pinned Iterable.indexed default. */
public record VerifiedIndexed(Tree.AttributeDeclaration getter, Tree.ObjectExpression wrapper,
        Tree.SpecifierStatement iterator, Tree.Variable upstream, Tree.Outer source, Tree.ObjectExpression cursor,
        Tree.AttributeDeclaration counter, Tree.SpecifierStatement next, Tree.SwitchExpression choice,
        Tree.Variable pulled, Tree.InvocationExpression pull, Tree.CaseClause finished, Tree.EntryOp yielded) {

    public Value root() { return getter.getDeclarationModel(); }

    static VerifiedIndexed verify(Tree.AttributeDeclaration getter, Interface iterable) {
        var model = getter.getDeclarationModel();
        var unit = model.getUnit();
        var parameters = iterable.getTypeParameters();
        var element = parameters.getFirst().getType();
        var integer = unit.getIntegerType();
        var entry = unit.getEntryType(integer, element);
        var result = iterable.appliedType(null, List.of(entry, parameters.getLast().getType()));
        var iterator = unit.getIteratorDeclaration();
        var iteratorType = unit.getIteratorType(entry);
        var finishedType = unit.getType((TypeDeclaration) unit.getLanguageModuleDeclaration("Finished"));
        var finishedValue = unit.getLanguageModuleDeclaration("finished");
        var nextSlot = iterator.getDirectMember("next", null, false);
        require(model.isDefault() && !model.isActual() && !model.isVariable() && model.getType().isExactly(result));

        var wrapper = (Tree.ObjectExpression) getter.getSpecifierOrInitializerExpression().getExpression().getTerm();
        require(wrapper.getAnonymousClass().getType().getSupertype(iterable).isExactly(result));
        var wrapperBody = wrapper.getClassBody().getStatements();
        require(wrapperBody.size() == 1);
        var open = (Tree.SpecifierStatement) wrapperBody.getFirst();
        var openModel = (Function) open.getDeclaration();
        var iteratorSlot = iterable.getDirectMember("iterator", null, false);
        require(openModel.getRefinedDeclaration() == iteratorSlot && openModel.getType().isExactly(iteratorType)
                && openModel.getFirstParameterList().getParameters().isEmpty());
        var let = (Tree.LetExpression) open.getSpecifierExpression().getExpression().getTerm();
        require(let.getLetClause().getVariables().size() == 1);
        var upstream = (Tree.Variable) let.getLetClause().getVariables().getFirst();
        var opening = (Tree.InvocationExpression) upstream.getSpecifierExpression().getExpression().getTerm();
        var outer = (Tree.Outer) ((Tree.QualifiedMemberExpression) opening.getPrimary()).getPrimary();
        require(!upstream.getDeclarationModel().isVariable()
                && upstream.getDeclarationModel().getType().isExactly(unit.getIteratorType(element))
                && invokes(opening, iteratorSlot) && outer.getTypeModel().isExactly(iterable.getType()));

        var cursor = (Tree.ObjectExpression) let.getLetClause().getExpression().getTerm();
        require(cursor.getAnonymousClass().getType().getSupertype(iterator).isExactly(iteratorType));
        var statements = cursor.getClassBody().getStatements();
        require(statements.size() == 3);
        var counter = (Tree.AttributeDeclaration) statements.getFirst();
        var state = counter.getDeclarationModel();
        require(state.isVariable() && !state.isShared() && state.getType().isExactly(integer)
                && counter.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.NaturalLiteral zero
                && zero.getText().equals("0"));
        var next = (Tree.SpecifierStatement) statements.get(1);
        var nextModel = (Function) next.getDeclaration();
        require(nextModel.getRefinedDeclaration() == nextSlot && nextModel.getFirstParameterList().getParameters().isEmpty()
                && nextModel.getType().isExactly(ModelUtil.unionType(entry, finishedType, unit)));
        var choice = (Tree.SwitchExpression) next.getSpecifierExpression().getExpression().getTerm();
        var pulled = choice.getSwitchClause().getSwitched().getVariable();
        var pull = (Tree.InvocationExpression) pulled.getSpecifierExpression().getExpression().getTerm();
        require(!pulled.getDeclarationModel().isVariable() && invokes(pull, nextSlot)
                && pull.getTypeModel().isExactly(ModelUtil.unionType(element, finishedType, unit))
                && pulled.getDeclarationModel().getType().isExactly(pull.getTypeModel())
                && reads(((Tree.QualifiedMemberExpression) pull.getPrimary()).getPrimary(), upstream.getDeclarationModel()));
        var cases = choice.getSwitchCaseList();
        require(cases.getCaseClauses().size() == 1);
        var done = cases.getCaseClauses().getFirst();
        var match = (Tree.MatchCase) done.getCaseItem();
        var labels = match.getExpressionList();
        require(labels.getTypes().isEmpty() && labels.getExpressions().size() == 1
                && reads(labels.getExpressions().getFirst().getTerm(), finishedValue)
                && reads(done.getExpression().getTerm(), finishedValue));
        var otherwise = cases.getElseClause();
        var yielded = (Tree.EntryOp) otherwise.getExpression().getTerm();
        var present = otherwise.getVariable() == null ? pulled : otherwise.getVariable();
        require(yielded.getTypeModel().isExactly(entry)
                && yielded.getLeftTerm() instanceof Tree.PostfixIncrementOp increment && reads(increment.getTerm(), state)
                && reads(yielded.getRightTerm(), present.getDeclarationModel())
                && yielded.getRightTerm().getTypeModel().isExactly(element));
        return new VerifiedIndexed(getter, wrapper, open, upstream, outer, cursor, counter, next, choice, pulled, pull, done, yielded);
    }

    private static boolean invokes(Tree.InvocationExpression call, Declaration slot) {
        return call.getPrimary() instanceof Tree.QualifiedMemberExpression member && member.getDeclaration() == slot
                && member.getMemberOperator() instanceof Tree.MemberOp && call.getNamedArgumentList() == null
                && call.getPositionalArgumentList().getPositionalArguments().isEmpty();
    }

    private static boolean reads(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression member && member.getDeclaration() == declaration;
    }

    private static void require(boolean checked) {
        if (!checked) throw new IllegalStateException("Unexpected pinned Iterable.indexed signature or body");
    }
}
