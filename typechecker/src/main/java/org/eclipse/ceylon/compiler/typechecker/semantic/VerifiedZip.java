package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** Checked delegation and callback from a pinned original zip declaration. */
public record VerifiedZip(Tree.InvocationExpression map, Tree.Term callback, boolean entries) {
    static VerifiedZip verify(Tree.MethodDeclaration method, boolean entries) {
        var model = method.getDeclarationModel();
        var unit = model.getUnit();
        var types = model.getTypeParameters();
        var parameters = model.getFirstParameterList().getParameters();
        require(model.isShared() && !model.isDeclaredVoid() && model.getParameterLists().size() == 1
                && types.size() == 4 && parameters.size() == 2
                && parameters.stream().noneMatch(p -> p.isDefaulted() || p.isSequenced()));
        require(!types.get(1).isConstrained() && (entries
                ? types.get(0).getSatisfiedTypes().size() == 1
                    && types.get(0).getSatisfiedTypes().getFirst().isExactly(unit.getObjectType())
                : !types.get(0).isConstrained()));
        require(types.subList(2, 4).stream().allMatch(t -> t.getSatisfiedTypes().size() == 1
                && t.getSatisfiedTypes().getFirst().isExactly(unit.getNullType())));
        var iterable = unit.getIterableDeclaration();
        for (int i = 0; i < 2; i++)
            require(parameters.get(i).getType().isExactly(
                    iterable.appliedType(null, List.of(types.get(i).getType(), types.get(i + 2).getType()))));
        var positions = List.of(types.get(0).getType(), types.get(1).getType());
        var pair = entries ? unit.getEntryType(positions.getFirst(), positions.getLast())
                : unit.getTupleType(positions, null, -1);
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
        var callback = ((Tree.ListedArgument) arguments.getLast()).getExpression().getTerm();
        if (entries) {
            require(callback instanceof Tree.BaseTypeExpression constructor
                    && constructor.getDeclaration() == unit.getEntryDeclaration()
                    && constructor.getTypeArguments() instanceof Tree.TypeArgumentList
                    && constructor.getTarget() instanceof Type application
                    && application.isExactly(pair)
                    && constructor.getTypeModel().isExactly(application.getFullType())
                    && unit.getCallableReturnType(constructor.getTypeModel()).isExactly(pair)
                    && unit.getCallableTuple(constructor.getTypeModel()).isExactly(unit.getTupleType(positions, null, -1)));
            return new VerifiedZip(map, callback, true);
        }
        var lambda = (Tree.FunctionArgument) callback;
        var signature = lambda.getDeclarationModel();
        var inputs = signature.getFirstParameterList().getParameters();
        require(!signature.isDeclaredVoid() && signature.getParameterLists().size() == 1
                && signature.getType().isExactly(pair) && inputs.size() == 2);
        var tuple = (Tree.Tuple) lambda.getExpression().getTerm();
        var elements = tuple.getSequencedArgument().getPositionalArguments();
        require(elements.size() == 2 && tuple.getTypeModel().isExactly(pair));
        for (int i = 0; i < 2; i++)
            require(inputs.get(i).getType().isExactly(types.get(i).getType())
                    && reads(((Tree.ListedArgument) elements.get(i)).getExpression().getTerm(), inputs.get(i).getModel()));
        return new VerifiedZip(map, callback, false);
    }

    private static boolean reads(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression read && read.getDeclaration() == declaration;
    }

    private static void require(boolean checked) {
        if (!checked) throw new IllegalStateException("Unexpected pinned zip signature or body");
    }
}
