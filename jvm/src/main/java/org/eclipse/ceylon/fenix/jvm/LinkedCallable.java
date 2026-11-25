package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** The closed fixed-unary Callable projection shared by source-library artifacts. */
final class LinkedCallable {
    static final String JAVA = LanguageRuntime.CALLABLE + "<" + LanguageRuntime.INTEGER + ">";
    private static final ScalarIr.Logical INTEGER = new ScalarIr.Logical(ScalarIr.Kind.INTEGER, List.of());
    private static final ScalarIr.Logical OPTIONAL_INTEGER = new ScalarIr.Logical(LinkedSingleton.OPTIONAL_ELEMENT, List.of());
    static final ScalarIr.Callable SIGNATURE = new ScalarIr.Callable(LanguageRuntime.CALLABLE, INTEGER, List.of(INTEGER));
    static final ScalarIr.Callable OPTIONAL_SIGNATURE = new ScalarIr.Callable(LanguageRuntime.CALLABLE, INTEGER, List.of(OPTIONAL_INTEGER));

    private LinkedCallable() {}

    static ScalarIr.Callable signature(Type type, Unit unit, boolean optional) {
        if (type == null) return null;
        var callable = type.resolveAliases();
        if (callable.getDeclaration() != unit.getCallableDeclaration() || !callable.getVarianceOverrides().isEmpty())
            return null;
        var integer = unit.getIntegerType();
        if (!unit.getCallableReturnType(callable).isExactly(integer)) return null;
        var tuple = unit.getCallableTuple(callable);
        if (tuple.isExactly(unit.getTupleType(List.of(integer), null, -1))) return SIGNATURE;
        if (optional && tuple.isExactly(unit.getTupleType(List.of(unit.getOptionalType(integer)), null, -1)))
            return OPTIONAL_SIGNATURE;
        return null;
    }

    static boolean nativeSignature(ScalarIr.Kind kind) {
        return SIGNATURE.equals(kind) || OPTIONAL_SIGNATURE.equals(kind);
    }

    static boolean optionalInput(ScalarIr.Kind kind) {
        return OPTIONAL_SIGNATURE.equals(kind);
    }

    static boolean widens(ScalarIr.Kind actual, ScalarIr.Kind target) {
        return OPTIONAL_SIGNATURE.equals(actual) && SIGNATURE.equals(target);
    }

    static String logical(ScalarIr.Kind kind) {
        return optionalInput(kind) ? "Integer(Integer?)" : "Integer(Integer)";
    }
}
