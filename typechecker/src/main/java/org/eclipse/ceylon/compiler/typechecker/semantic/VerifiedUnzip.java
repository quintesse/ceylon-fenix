package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** The two projections of one checked stream parameter in a pinned unzip function. */
public record VerifiedUnzip(Tree.Tuple result, boolean entries) {
    static VerifiedUnzip verify(Tree.MethodDeclaration method, boolean entries) {
        var model = method.getDeclarationModel();
        var unit = model.getUnit();
        var types = model.getTypeParameters();
        require(model.isShared() && !model.isDeclaredVoid() && model.getParameterLists().size() == 1
                && types.size() == 3 && model.getFirstParameterList().getParameters().size() == 1);
        var parameter = model.getFirstParameterList().getParameters().getFirst();
        require(!parameter.isDefaulted() && !parameter.isSequenced()
                && (entries ? types.getFirst().getSatisfiedTypes().size() == 1
                        && types.getFirst().getSatisfiedTypes().getFirst().isExactly(unit.getObjectType())
                        : !types.getFirst().isConstrained())
                && !types.get(1).isConstrained()
                && types.getLast().getSatisfiedTypes().size() == 1
                && types.getLast().getSatisfiedTypes().getFirst().isExactly(unit.getNullType()));
        var key = types.getFirst().getType();
        var item = types.get(1).getType();
        var absent = types.getLast().getType();
        var row = entries ? unit.getEntryType(key, item) : unit.getTupleType(List.of(key, item), null, -1);
        var iterable = unit.getIterableDeclaration();
        var input = iterable.appliedType(null, List.of(row, absent));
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
            var callback = ((Tree.ListedArgument) arguments.getFirst()).getExpression().getTerm();
            require((entries ? entryProjection(callback, row, i) : pairProjection(callback, row, i))
                    && unit.getCallableReturnType(callback.getTypeModel()).isExactly(projected)
                    && unit.getCallableTuple(callback.getTypeModel()).isExactly(unit.getTupleType(List.of(row), null, -1))
                    && slot.getTarget().getTypedParameter(map.getFirstParameterList().getParameters().getFirst())
                            .getFullType().isExactly(callback.getTypeModel()));
        }
        return new VerifiedUnzip(tuple, entries);
    }

    private static boolean entryProjection(Tree.Term callback, Type row, int position) {
        var owner = callback.getUnit().getEntryDeclaration();
        var accessor = owner.getDirectMember(position == 0 ? "key" : "item", null, false);
        return callback instanceof Tree.QualifiedMemberExpression member
                && accessor instanceof Value && member.getStaticMethodReference()
                && member.getPrimary() instanceof Tree.BaseTypeExpression qualifier && qualifier.getDeclaration() == owner
                && member.getDeclaration() == accessor && member.getTarget().getDeclaration() == accessor
                && member.getTarget().getQualifyingType().isExactly(row);
    }

    private static boolean pairProjection(Tree.Term callback, Type row, int position) {
        if (!(callback instanceof Tree.FunctionArgument lambda) || lambda.getTypeParameterList() != null
                || lambda.getParameterLists().size() != 1 || lambda.getParameterLists().getFirst().getParameters().size() != 1
                || !(lambda.getParameterLists().getFirst().getParameters().getFirst() instanceof Tree.ValueParameterDeclaration value)
                || lambda.getExpression() == null || !(lambda.getExpression().getTerm() instanceof Tree.IndexExpression index))
            return false;
        var parameter = value.getParameterModel();
        return !parameter.isDefaulted() && !parameter.isSequenced() && parameter.getType().isExactly(row)
                && !index.getAssigned() && index.getPrimary() instanceof Tree.BaseMemberExpression receiver
                && receiver.getDeclaration() == parameter.getModel()
                && index.getElementOrRange() instanceof Tree.Element element
                && element.getExpression().getTerm() instanceof Tree.NaturalLiteral literal
                && literal.getText().equals(Integer.toString(position));
    }

    private static void require(boolean checked) {
        if (!checked) throw new IllegalStateException("Unexpected pinned unzip signature or body");
    }
}
