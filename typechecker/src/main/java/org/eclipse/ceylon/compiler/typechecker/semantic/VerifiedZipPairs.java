package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;

/** Checked call and callback owned by the pinned original zipPairs declaration. */
public record VerifiedZipPairs(Tree.InvocationExpression map, Tree.FunctionArgument callback) {
    static VerifiedZipPairs verify(Tree.MethodDeclaration method) {
        var model = method.getDeclarationModel();
        var unit = model.getUnit();
        var types = model.getTypeParameters();
        var parameters = model.getFirstParameterList().getParameters();
        require(model.isShared() && !model.isDeclaredVoid() && model.getParameterLists().size() == 1
                && types.size() == 4 && parameters.size() == 2
                && parameters.stream().noneMatch(p -> p.isDefaulted() || p.isSequenced()));
        require(types.subList(0, 2).stream().noneMatch(t -> t.isConstrained()));
        require(types.subList(2, 4).stream().allMatch(t -> t.getSatisfiedTypes().size() == 1
                && t.getSatisfiedTypes().getFirst().isExactly(unit.getNullType())));
        var iterable = unit.getIterableDeclaration();
        for (int i = 0; i < 2; i++)
            require(parameters.get(i).getType().isExactly(
                    iterable.appliedType(null, List.of(types.get(i).getType(), types.get(i + 2).getType()))));
        var pair = unit.getTupleType(List.of(types.get(0).getType(), types.get(1).getType()), null, -1);
        var absent = ModelUtil.unionType(types.get(2).getType(), types.get(3).getType(), unit);
        require(model.getType().isExactly(iterable.appliedType(null, List.of(pair, absent))));
        var map = (Tree.InvocationExpression) method.getSpecifierExpression().getExpression().getTerm();
        var target = (Tree.BaseMemberExpression) map.getPrimary();
        require(target.getDeclaration() == unit.getLanguageModuleDeclaration("mapPairs")
                && map.getNamedArgumentList() == null && map.getTypeModel().isExactly(model.getType()));
        var actuals = target.getTarget().getTypeArgumentList();
        require(actuals.size() == 5 && actuals.getFirst().isExactly(pair));
        for (int i = 0; i < 4; i++)
            require(actuals.get(i + 1).isExactly(types.get(i).getType()));
        var arguments = map.getPositionalArgumentList().getPositionalArguments();
        require(arguments.size() == 3);
        for (int i = 0; i < 2; i++)
            require(reads(((Tree.ListedArgument) arguments.get(i)).getExpression().getTerm(), parameters.get(i).getModel()));
        var callback = (Tree.FunctionArgument) ((Tree.ListedArgument) arguments.getLast()).getExpression().getTerm();
        var signature = callback.getDeclarationModel();
        var inputs = signature.getFirstParameterList().getParameters();
        require(!signature.isDeclaredVoid() && signature.getParameterLists().size() == 1
                && signature.getType().isExactly(pair) && inputs.size() == 2);
        var tuple = (Tree.Tuple) callback.getExpression().getTerm();
        var positions = tuple.getSequencedArgument().getPositionalArguments();
        require(positions.size() == 2 && tuple.getTypeModel().isExactly(pair));
        for (int i = 0; i < 2; i++)
            require(inputs.get(i).getType().isExactly(types.get(i).getType())
                    && reads(((Tree.ListedArgument) positions.get(i)).getExpression().getTerm(), inputs.get(i).getModel()));
        return new VerifiedZipPairs(map, callback);
    }

    private static boolean reads(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression read && read.getDeclaration() == declaration;
    }

    private static void require(boolean checked) {
        if (!checked) throw new IllegalStateException("Unexpected pinned zipPairs signature or body");
    }
}
