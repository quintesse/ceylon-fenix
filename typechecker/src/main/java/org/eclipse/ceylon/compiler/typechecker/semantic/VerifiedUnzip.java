package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** The two projections of one checked Entries parameter in the pinned original function. */
public record VerifiedUnzip(Tree.Tuple result) {
    static VerifiedUnzip verify(Tree.MethodDeclaration method) {
        var model = method.getDeclarationModel();
        var unit = model.getUnit();
        var types = model.getTypeParameters();
        require(model.isShared() && !model.isDeclaredVoid() && model.getParameterLists().size() == 1
                && types.size() == 3 && model.getFirstParameterList().getParameters().size() == 1);
        var parameter = model.getFirstParameterList().getParameters().getFirst();
        require(!parameter.isDefaulted() && !parameter.isSequenced()
                && types.getFirst().getSatisfiedTypes().size() == 1
                && types.getFirst().getSatisfiedTypes().getFirst().isExactly(unit.getObjectType())
                && !types.get(1).isConstrained()
                && types.getLast().getSatisfiedTypes().size() == 1
                && types.getLast().getSatisfiedTypes().getFirst().isExactly(unit.getNullType()));
        var key = types.getFirst().getType();
        var item = types.get(1).getType();
        var absent = types.getLast().getType();
        var entry = unit.getEntryType(key, item);
        var iterable = unit.getIterableDeclaration();
        var input = iterable.appliedType(null, List.of(entry, absent));
        require(parameter.getType().isExactly(input));
        var positions = List.of(iterable.appliedType(null, List.of(key, absent)),
                iterable.appliedType(null, List.of(item, absent)));
        require(model.getType().isExactly(unit.getTupleType(positions, null, -1)));

        var tuple = (Tree.Tuple) method.getSpecifierExpression().getExpression().getTerm();
        var elements = tuple.getSequencedArgument().getPositionalArguments();
        require(tuple.getTypeModel().isExactly(model.getType()) && elements.size() == 2);
        var map = (Function) iterable.getDirectMember("map", null, false);
        for (int i = 0; i < elements.size(); i++) {
            var call = (Tree.InvocationExpression) ((Tree.ListedArgument) elements.get(i)).getExpression().getTerm();
            var slot = (Tree.QualifiedMemberExpression) call.getPrimary();
            var projected = types.get(i).getType();
            require(slot.getDeclaration() == map && slot.getPrimary() instanceof Tree.BaseMemberExpression receiver
                    && receiver.getDeclaration() == parameter.getModel()
                    && receiver.getTypeModel().isExactly(input) && call.getTypeModel().isExactly(positions.get(i))
                    && slot.getTarget().getTypeArgumentList().size() == 1
                    && slot.getTarget().getTypeArgumentList().getFirst().isExactly(projected)
                    && call.getNamedArgumentList() == null);
            var arguments = call.getPositionalArgumentList().getPositionalArguments();
            require(arguments.size() == 1);
            var callback = (Tree.QualifiedMemberExpression) ((Tree.ListedArgument) arguments.getFirst()).getExpression().getTerm();
            var accessor = unit.getEntryDeclaration().getDirectMember(i == 0 ? "key" : "item", null, false);
            require(accessor instanceof Value && callback.getStaticMethodReference()
                    && callback.getPrimary() instanceof Tree.BaseTypeExpression qualifier
                    && qualifier.getDeclaration() == unit.getEntryDeclaration()
                    && callback.getDeclaration() == accessor && callback.getTarget().getDeclaration() == accessor
                    && callback.getTarget().getQualifyingType().isExactly(entry)
                    && unit.getCallableReturnType(callback.getTypeModel()).isExactly(projected)
                    && unit.getCallableTuple(callback.getTypeModel()).isExactly(unit.getTupleType(List.of(entry), null, -1))
                    && slot.getTarget().getTypedParameter(map.getFirstParameterList().getParameters().getFirst())
                            .getFullType().isExactly(callback.getTypeModel()));
        }
        return new VerifiedUnzip(tuple);
    }

    private static void require(boolean checked) {
        if (!checked) throw new IllegalStateException("Unexpected pinned unzipEntries signature or body");
    }
}
