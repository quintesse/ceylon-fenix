package org.eclipse.ceylon.compiler.typechecker.semantic;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Checked branches, owners and captures of the original Iterable take and skip bodies. */
public record VerifiedStreamSlice(Tree.MethodDefinition method, Tree.IfStatement branch, Tree.SmallAsOp nonpositive,
        Tree.Return emptyOrSelf, Tree.ObjectExpression wrapper, Tree.MethodDefinition iterator,
        Tree.Outer source, Tree.AttributeDeclaration upstream, Tree.Return iteratorResult,
        Tree.SpecifierStatement first, Tree.Outer firstSource, Tree.Outer stringSource, Cursor cursor) {
    public record Cursor(Tree.ObjectExpression object, Tree.AttributeDeclaration index, Tree.SpecifierStatement next,
                         Tree.ThenOp cutoff, Tree.InvocationExpression pull) {}

    public Function root() { return method.getDeclarationModel(); }

    public Value count() {
        return (Value) root().getFirstParameterList().getParameters().getFirst().getModel();
    }

    static VerifiedStreamSlice verify(Tree.MethodDefinition method, Interface iterable) {
        var root = method.getDeclarationModel();
        var unit = root.getUnit();
        var element = iterable.getTypeParameters().getFirst().getType();
        var iterator = unit.getIteratorDeclaration();
        var iteratorType = unit.getIteratorType(element);
        var sourceIterator = iterable.getDirectMember("iterator", null, false);
        var sourceFirst = iterable.getDirectMember("first", null, false);
        var nextSlot = iterator.getDirectMember("next", null, false);
        var parameters = root.getFirstParameterList().getParameters();
        var result = unit.getIterableType(element);
        require(root.isDefault() && !root.isActual() && !root.isDeclaredVoid()
                && root.getType().isExactly(result) && parameters.size() == 1);
        var parameter = parameters.getFirst();
        require(!parameter.isDefaulted() && !parameter.isSequenced() && parameter.getModel() instanceof Value
                && parameter.getType().isExactly(unit.getIntegerType()));
        var count = parameter.getModel();
        boolean take = root.getName().equals("take");
        var branch = (Tree.IfStatement) only(method.getBlock());
        var nonpositive = (Tree.SmallAsOp) test(branch.getIfClause().getConditionList());
        require(reads(nonpositive.getLeftTerm(), count) && zero(nonpositive.getRightTerm()));
        var emptyOrSelf = (Tree.Return) only(branch.getIfClause().getBlock());
        var immediate = emptyOrSelf.getExpression().getTerm();
        if (take) {
            var empty = (Tree.SequenceEnumeration) immediate;
            require(empty.getSequencedArgument() == null && empty.getStatements().isEmpty()
                    && empty.getTypeModel().isExactly(unit.getIterableType(unit.getNothingType())));
        } else require(immediate instanceof Tree.This && immediate.getTypeModel().isExactly(iterable.getType()));
        var wrapper = (Tree.ObjectExpression) ((Tree.Return) only(branch.getElseClause().getBlock())).getExpression().getTerm();
        require(wrapper.getAnonymousClass().getType().getSupertype(iterable).isExactly(result));
        var members = wrapper.getClassBody().getStatements();
        require(members.size() == 2);
        var open = (Tree.MethodDefinition) members.getFirst();
        var openModel = open.getDeclarationModel();
        require(openModel.isShared() && openModel.isActual() && openModel.getRefinedDeclaration() == sourceIterator
                && openModel.getType().isExactly(iteratorType) && openModel.getFirstParameterList().getParameters().isEmpty());
        var openBody = open.getBlock().getStatements();
        var upstream = (Tree.AttributeDeclaration) openBody.getFirst();
        var openCall = (Tree.InvocationExpression) upstream.getSpecifierOrInitializerExpression().getExpression().getTerm();
        var outerIterator = (Tree.QualifiedMemberExpression) openCall.getPrimary();
        var outer = (Tree.Outer) outerIterator.getPrimary();
        require(noArguments(openCall) && outerIterator.getDeclaration() == sourceIterator
                && outer.getTypeModel().isExactly(iterable.getType()) && !upstream.getDeclarationModel().isVariable());
        var iteratorResult = (Tree.Return) openBody.getLast();
        var returned = iteratorResult.getExpression().getTerm();
        var second = (Tree.SpecifierStatement) members.getLast();
        if (!take) {
            require(openBody.size() == 4 && reads(returned, upstream.getDeclarationModel()));
            var index = (Tree.AttributeDeclaration) openBody.get(1);
            var loop = (Tree.WhileStatement) openBody.get(2);
            var guard = (Tree.AndOp) test(loop.getWhileClause().getConditionList());
            var remaining = (Tree.SmallerOp) guard.getLeftTerm();
            var increment = (Tree.PostfixIncrementOp) remaining.getLeftTerm();
            var unfinished = (Tree.NotOp) guard.getRightTerm();
            var finished = (Tree.IsOp) ungroup(unfinished.getTerm());
            require(counter(index) && reads(increment.getTerm(), index.getDeclarationModel())
                    && reads(remaining.getRightTerm(), count) && loop.getWhileClause().getBlock().getStatements().isEmpty()
                    && finished.getType().getTypeModel().getDeclaration() == unit.getLanguageModuleDeclaration("Finished")
                    && pulls((Tree.InvocationExpression) finished.getTerm(), upstream.getDeclarationModel(), nextSlot));
            return new VerifiedStreamSlice(method, branch, nonpositive, emptyOrSelf, wrapper, open, outer, upstream,
                    iteratorResult, null, null, stringSource(second), null);
        }
        require(openBody.size() == 2 && second.getDeclaration().getRefinedDeclaration() == sourceFirst);
        var first = (Tree.QualifiedMemberExpression) term(second);
        var firstSource = (Tree.Outer) first.getPrimary();
        require(first.getDeclaration() == sourceFirst && firstSource.getTypeModel().isExactly(iterable.getType()));
        var object = (Tree.ObjectExpression) returned;
        require(object.getAnonymousClass().getType().getSupertype(iterator).isExactly(iteratorType));
        var cursorMembers = object.getClassBody().getStatements();
        require(cursorMembers.size() == 3);
        var index = (Tree.AttributeDeclaration) cursorMembers.getFirst();
        var next = (Tree.SpecifierStatement) cursorMembers.get(1);
        var choice = (Tree.DefaultOp) term(next);
        var cutoff = (Tree.ThenOp) choice.getLeftTerm();
        var limit = (Tree.LargerOp) cutoff.getLeftTerm();
        var increment = (Tree.IncrementOp) limit.getLeftTerm();
        var pull = (Tree.InvocationExpression) choice.getRightTerm();
        require(counter(index) && next.getDeclaration().getRefinedDeclaration() == nextSlot
                && reads(increment.getTerm(), index.getDeclarationModel()) && reads(limit.getRightTerm(), count)
                && reads(cutoff.getRightTerm(), unit.getLanguageModuleDeclaration("finished"))
                && pulls(pull, upstream.getDeclarationModel(), nextSlot));
        return new VerifiedStreamSlice(method, branch, nonpositive, emptyOrSelf, wrapper, open, outer, upstream,
                iteratorResult, second, firstSource, stringSource((Tree.SpecifierStatement) cursorMembers.getLast()),
                new Cursor(object, index, next, cutoff, pull));
    }

    private static Tree.Outer stringSource(Tree.SpecifierStatement string) {
        require(string.getDeclaration().getRefinedDeclaration()
                == string.getUnit().getObjectDeclaration().getDirectMember("string", null, false));
        return (Tree.Outer) ((Tree.QualifiedMemberExpression) ((Tree.SumOp) term(string)).getLeftTerm()).getPrimary();
    }

    private static Tree.Term ungroup(Tree.Term term) {
        while (term instanceof Tree.Expression group) term = group.getTerm();
        return term;
    }

    private static Tree.Term test(Tree.ConditionList conditions) {
        require(conditions.getConditions().size() == 1);
        return ((Tree.BooleanCondition) conditions.getConditions().getFirst()).getExpression().getTerm();
    }

    private static Tree.Statement only(Tree.Block block) {
        require(block.getStatements().size() == 1);
        return block.getStatements().getFirst();
    }

    private static Tree.Term term(Tree.SpecifierStatement specifier) {
        return specifier.getSpecifierExpression().getExpression().getTerm();
    }

    private static boolean pulls(Tree.InvocationExpression call, Declaration cursor, Declaration next) {
        return call.getPrimary() instanceof Tree.QualifiedMemberExpression primary && primary.getDeclaration() == next
                && reads(primary.getPrimary(), cursor) && noArguments(call);
    }

    private static boolean noArguments(Tree.InvocationExpression call) {
        return call.getNamedArgumentList() == null && call.getPositionalArgumentList().getPositionalArguments().isEmpty();
    }

    private static boolean reads(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression read && read.getDeclaration() == declaration;
    }

    private static boolean counter(Tree.AttributeDeclaration declaration) {
        return declaration.getDeclarationModel().isVariable()
                && zero(declaration.getSpecifierOrInitializerExpression().getExpression().getTerm());
    }

    private static boolean zero(Tree.Term term) {
        return term instanceof Tree.NaturalLiteral && term.getText().equals("0");
    }

    private static void require(boolean condition) {
        if (!condition) throw new IllegalStateException("Unexpected pinned Iterable take/skip body");
    }
}
