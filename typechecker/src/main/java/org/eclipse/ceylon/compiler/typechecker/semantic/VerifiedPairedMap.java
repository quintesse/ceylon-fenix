package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;

/** Checked wrapper, cursor, and captures from the pinned original mapPairs body. */
public record VerifiedPairedMap(Tree.ObjectDefinition wrapper, Tree.Return wrapperResult,
        Tree.MethodDefinition iterator, Tree.ObjectDefinition cursor, Tree.Return iteratorResult,
        List<Tree.AttributeDeclaration> openings, Tree.MethodDefinition next, Tree.Return mappedResult) {
    public VerifiedPairedMap {
        openings = List.copyOf(openings);
    }

    static VerifiedPairedMap verify(Tree.MethodDefinition method) {
        var model = method.getDeclarationModel();
        var unit = model.getUnit();
        var types = model.getTypeParameters();
        var parameters = model.getFirstParameterList().getParameters();
        require(model.isShared() && !model.isDeclaredVoid() && model.getParameterLists().size() == 1
                && types.size() == 5 && parameters.size() == 3
                && types.stream().noneMatch(t -> t.isCovariant() || t.isContravariant() || t.isDefaulted() || t.isTypeConstructor())
                && parameters.stream().noneMatch(p -> p.isDefaulted() || p.isSequenced()));
        require(types.subList(0, 3).stream().noneMatch(t -> t.isConstrained()));
        require(types.subList(3, 5).stream().allMatch(t -> t.getSatisfiedTypes().size() == 1
                && t.getSatisfiedTypes().getFirst().isExactly(unit.getNullType())));
        var result = types.getFirst().getType();
        var absent = ModelUtil.unionType(types.get(3).getType(), types.get(4).getType(), unit);
        var iterable = unit.getIterableDeclaration();
        var expected = iterable.appliedType(null, List.of(result, absent));
        require(model.getType().isExactly(expected));
        for (int i = 0; i < 2; i++)
            require(parameters.get(i).getType().isExactly(
                    iterable.appliedType(null, List.of(types.get(i + 1).getType(), types.get(i + 3).getType()))));
        var callback = (Function) parameters.getLast().getModel();
        var inputs = callback.getFirstParameterList().getParameters();
        require(!callback.isDeclaredVoid() && callback.getType().isExactly(result) && callback.getTypeParameters().isEmpty()
                && callback.getParameterLists().size() == 1 && inputs.size() == 2
                && inputs.stream().noneMatch(p -> p.isDefaulted() || p.isSequenced())
                && inputs.get(0).getType().isExactly(types.get(1).getType())
                && inputs.get(1).getType().isExactly(types.get(2).getType()));

        var body = method.getBlock().getStatements();
        require(body.size() == 2);
        var wrapper = (Tree.ObjectDefinition) body.getFirst();
        var wrapperResult = (Tree.Return) body.getLast();
        require(reads(wrapperResult.getExpression().getTerm(), wrapper.getDeclarationModel())
                && wrapper.getAnonymousClass().getType().getSupertype(iterable).isExactly(expected));
        var wrapperBody = wrapper.getClassBody().getStatements();
        require(wrapperBody.size() == 1);
        var iterator = (Tree.MethodDefinition) wrapperBody.getFirst();
        var iteratorSlot = iterable.getDirectMember("iterator", null, false);
        var iteratorType = unit.getIteratorType(result);
        require(refines(iterator, iteratorSlot) && iterator.getDeclarationModel().getType().isExactly(iteratorType));
        var wrapperIteratorBody = iterator.getBlock().getStatements();
        require(wrapperIteratorBody.size() == 2);
        var cursor = (Tree.ObjectDefinition) wrapperIteratorBody.getFirst();
        var iteratorResult = (Tree.Return) wrapperIteratorBody.getLast();
        require(reads(iteratorResult.getExpression().getTerm(), cursor.getDeclarationModel())
                && cursor.getAnonymousClass().getType().getSupertype(unit.getIteratorDeclaration()).isExactly(iteratorType));
        var cursorBody = cursor.getClassBody().getStatements();
        require(cursorBody.size() == 4);
        var openings = List.of((Tree.AttributeDeclaration) cursorBody.get(0), (Tree.AttributeDeclaration) cursorBody.get(1));
        for (int i = 0; i < openings.size(); i++) {
            var opening = openings.get(i);
            require(!opening.getDeclarationModel().isVariable() && calls(
                    opening.getSpecifierOrInitializerExpression().getExpression().getTerm(), parameters.get(i).getModel(), iteratorSlot));
        }

        var next = (Tree.MethodDefinition) cursorBody.get(2);
        var nextSlot = unit.getIteratorDeclaration().getDirectMember("next", null, false);
        var finished = (ClassOrInterface) unit.getLanguageModuleDeclaration("Finished");
        require(refines(next, nextSlot) && next.getDeclarationModel().getType()
                .isExactly(ModelUtil.unionType(result, finished.getType(), unit)));
        var branch = (Tree.IfStatement) only(next.getBlock());
        var conditions = branch.getIfClause().getConditionList().getConditions();
        require(conditions.size() == 2);
        var first = (Tree.IsCondition) conditions.getFirst();
        var second = (Tree.IsCondition) conditions.getLast();
        var tests = List.of(first, second);
        for (int i = 0; i < tests.size(); i++) {
            var test = tests.get(i);
            require(test.getNot() && test.getType().getTypeModel().getDeclaration() == finished
                    && calls(test.getVariable().getSpecifierExpression().getExpression().getTerm(),
                            openings.get(i).getDeclarationModel(), nextSlot));
        }
        var returned = (Tree.Return) only(branch.getIfClause().getBlock());
        var apply = (Tree.InvocationExpression) returned.getExpression().getTerm();
        require(reads(apply.getPrimary(), callback) && apply.getNamedArgumentList() == null);
        var arguments = apply.getPositionalArgumentList().getPositionalArguments();
        require(arguments.size() == 2);
        for (int i = 0; i < arguments.size(); i++)
            require(arguments.get(i) instanceof Tree.ListedArgument argument
                    && reads(argument.getExpression().getTerm(), tests.get(i).getVariable().getDeclarationModel()));
        var end = (Tree.Return) only(branch.getElseClause().getBlock());
        require(reads(end.getExpression().getTerm(), unit.getLanguageModuleDeclaration("finished")));
        var string = (Tree.SpecifierStatement) cursorBody.getLast();
        require(string.getDeclaration().getRefinedDeclaration() == unit.getObjectDeclaration().getDirectMember("string", null, false));
        return new VerifiedPairedMap(wrapper, wrapperResult, iterator, cursor, iteratorResult, openings, next, returned);
    }

    private static boolean refines(Tree.MethodDefinition method, Declaration original) {
        var model = method.getDeclarationModel();
        return model.isShared() && model.isActual() && model.getRefinedDeclaration() == original
                && model.getFirstParameterList().getParameters().isEmpty();
    }

    private static Tree.Statement only(Tree.Block block) {
        require(block.getStatements().size() == 1);
        return block.getStatements().getFirst();
    }

    private static boolean calls(Tree.Term term, Declaration receiver, Declaration original) {
        return term instanceof Tree.InvocationExpression call
                && call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && member.getDeclaration() == original && reads(member.getPrimary(), receiver)
                && call.getNamedArgumentList() == null && call.getPositionalArgumentList().getPositionalArguments().isEmpty();
    }

    private static boolean reads(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression read && read.getDeclaration() == declaration;
    }

    private static void require(boolean checked) {
        if (!checked) throw new IllegalStateException("Unexpected pinned mapPairs signature or body");
    }
}
