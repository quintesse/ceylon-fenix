package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** Checked calls and transport for the published Float aggregation slots. */
final class LinkedFloatAggregates {
    private LinkedFloatAggregates() {}

    static Function target(Tree.InvocationExpression invocation) {
        if (!(invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || !(member.getPrimary() instanceof Tree.BaseTypeExpression qualifier)
                || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !(member.getDeclaration() instanceof Function method)) return null;
        var name = method.getName();
        if (!method.isStatic() || !name.equals("sum") && !name.equals("product")) return null;
        var floating = member.getUnit().getFloatDeclaration();
        return qualifier.getDeclaration() == floating && method.getContainer() == floating
                && floating.getDirectMember(name, null, false) == method ? method : null;
    }

    static String admittedInputs(boolean nativeDispatch) {
        return nativeDispatch ? "Linked Float aggregation requires Array<Float>, List<Float>, "
                + "Empty, Singleton<Float> or an admitted Float Iterable"
                : "Linked Float aggregation requires Empty, Singleton<Float> or exact Iterable<Float,Null>";
    }

    static boolean exactIterable(Type input) {
        var type = input.resolveAliases();
        var unit = type.getDeclaration().getUnit();
        var arguments = type.getTypeArgumentList();
        return type.getDeclaration() == unit.getIterableDeclaration() && type.getVarianceOverrides().isEmpty()
                && arguments.size() == 2 && arguments.getFirst().isExactly(unit.getFloatType())
                && arguments.getLast().isExactly(unit.getNullType());
    }

    static boolean input(Type type, LinkedIterable iterable, boolean nativeDispatch) {
        var unit = type.getDeclaration().getUnit();
        if (nativeDispatch && (LinkedFloatArray.exact(type, unit) || LinkedFloatIndex.receiver(type, unit))) return true;
        return LinkedEmptySequence.EMPTY.equals(LinkedEmptySequence.carrier(type))
                || LinkedSingleton.Numeric.FLOAT.singleton.equals(LinkedSingleton.carrier(type, false,
                        java.util.Set.of(LinkedSingleton.Numeric.FLOAT)))
                || exactIterable(type)
                || iterable != null && (LinkedIterable.floatTransport(iterable.carrier(type))
                        || LinkedIterable.floatTransport(iterable.sourceProducer(type)));
    }
}
