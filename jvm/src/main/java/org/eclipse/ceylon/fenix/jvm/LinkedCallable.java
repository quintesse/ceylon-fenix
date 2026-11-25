package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** The closed fixed-unary Callable projection shared by source-library artifacts. */
final class LinkedCallable {
    static final String LOGICAL = "Integer(Integer)";
    static final String JAVA = LanguageRuntime.CALLABLE + "<" + LanguageRuntime.INTEGER + ">";
    private static final ScalarIr.Logical INTEGER = new ScalarIr.Logical(ScalarIr.Kind.INTEGER, List.of());
    static final ScalarIr.Callable SIGNATURE = new ScalarIr.Callable(LanguageRuntime.CALLABLE, INTEGER, List.of(INTEGER));

    private LinkedCallable() {}

    static boolean admits(Type type, Unit unit) {
        if (type == null) return false;
        var callable = type.resolveAliases();
        if (callable.getDeclaration() != unit.getCallableDeclaration() || !callable.getVarianceOverrides().isEmpty())
            return false;
        var integer = unit.getIntegerType();
        return unit.getCallableReturnType(callable).isExactly(integer)
                && unit.getCallableTuple(callable).isExactly(unit.getTupleType(List.of(integer), null, -1));
    }
}
