package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Closed native Callable projections shared by source-library artifacts. */
final class LinkedCallable {
    private static final ScalarIr.Logical INTEGER = new ScalarIr.Logical(ScalarIr.Kind.INTEGER, List.of());
    private static final ScalarIr.Logical OPTIONAL_INTEGER = new ScalarIr.Logical(LinkedSingleton.OPTIONAL_ELEMENT, List.of());
    private static final ScalarIr.Logical BOOLEAN = new ScalarIr.Logical(ScalarIr.Kind.BOOLEAN, List.of());
    static final ScalarIr.Callable SIGNATURE = new ScalarIr.Callable(LanguageRuntime.CALLABLE, INTEGER, List.of(INTEGER));
    static final ScalarIr.Callable OPTIONAL_SIGNATURE = new ScalarIr.Callable(LanguageRuntime.CALLABLE, INTEGER, List.of(OPTIONAL_INTEGER));

    private static final ScalarIr.Callable OPTIONAL_RESULT = new ScalarIr.Callable(LanguageRuntime.CALLABLE,
            OPTIONAL_INTEGER, List.of(INTEGER));
    private static final ScalarIr.Callable OPTIONAL_INPUT_RESULT = new ScalarIr.Callable(LanguageRuntime.CALLABLE,
            OPTIONAL_INTEGER, List.of(OPTIONAL_INTEGER));

    private LinkedCallable() {}

    static ScalarIr.Callable signature(Type type, Unit unit, boolean optional) {
        return signature(type, unit, optional, false, false);
    }

    static ScalarIr.Callable signature(Type type, Unit unit, boolean optional, boolean paired, boolean nullableResult) {
        var unary = unarySignature(type, unit, optional, nullableResult);
        return unary != null || !paired ? unary : binarySignature(type, unit);
    }

    private static ScalarIr.Callable unarySignature(Type type, Unit unit, boolean optional, boolean nullableResult) {
        if (type == null) return null;
        var callable = type.resolveAliases();
        if (callable.getDeclaration() != unit.getCallableDeclaration() || !callable.getVarianceOverrides().isEmpty())
            return null;
        var integer = unit.getIntegerType();
        var optionalInteger = unit.getOptionalType(integer);
        var result = unit.getCallableReturnType(callable);
        boolean optionalOutput = nullableResult && result.isExactly(optionalInteger);
        if (!optionalOutput && !result.isExactly(integer)) return null;
        var tuple = unit.getCallableTuple(callable);
        if (tuple.isExactly(unit.getTupleType(List.of(integer), null, -1)))
            return optionalOutput ? OPTIONAL_RESULT : SIGNATURE;
        if (optional && tuple.isExactly(unit.getTupleType(List.of(optionalInteger), null, -1)))
            return optionalOutput ? OPTIONAL_INPUT_RESULT : OPTIONAL_SIGNATURE;
        return null;
    }

    static boolean nativeSignature(ScalarIr.Kind kind) {
        return LinkedArgumentSequences.registered(kind) || SIGNATURE.equals(kind) || OPTIONAL_SIGNATURE.equals(kind) || optionalResult(kind) || binary(kind)
                || LinkedSummary.callback(kind) || LinkedIterableLoops.callback(kind) || LinkedIterableNested.callback(kind)
                || LinkedIterableAccumulators.callback(kind) || LinkedUpstreamMap.collecting(kind)
                || LinkedUpstreamMap.refinementCollecting(kind) || LinkedUpstreamFold.refinementCallback(kind);
    }

    static ScalarIr.Callable binarySignature(Type input, Unit unit) {
        if (input == null) return null;
        var type = input.resolveAliases();
        if (type.getDeclaration() != unit.getCallableDeclaration() || !type.getVarianceOverrides().isEmpty()
                || !unit.getCallableReturnType(type).isExactly(unit.getBooleanType())) return null;
        var positions = unit.getCallableArgumentTypes(type);
        if (positions.size() != 2 || !unit.getCallableTuple(type).isExactly(unit.getTupleType(positions, null, -1)))
            return null;
        var left = predicateCarrier(positions.getFirst(), unit);
        var right = predicateCarrier(positions.getLast(), unit);
        if (left == null || right == null || left == ScalarIr.Kind.ERASED && right != ScalarIr.Kind.ERASED) return null;
        return new ScalarIr.Callable(LanguageRuntime.CALLABLE, BOOLEAN,
                List.of(new ScalarIr.Logical(left, List.of()), new ScalarIr.Logical(right, List.of())));
    }

    static ScalarIr.Kind predicateCarrier(Type type, Unit unit) {
        if (type.isExactly(unit.getCharacterType())) return ScalarIr.Kind.CHARACTER;
        if (type.isExactly(unit.getOptionalType(unit.getCharacterType()))) return LinkedString.OPTIONAL_CHARACTER;
        return type.isExactly(unit.getAnythingType()) ? ScalarIr.Kind.ERASED : null;
    }

    static boolean binary(ScalarIr.Kind kind) {
        return kind instanceof ScalarIr.Callable callable && LanguageRuntime.CALLABLE.equals(callable.binding())
                && callable.result().equals(BOOLEAN);
    }

    static String javaResult(ScalarIr.Kind kind) {
        if (LinkedArgumentSequences.registered(kind))
            return LinkedArgumentSequences.box(((ScalarIr.Callable) kind).result().carrier());
        if (LinkedIterableNested.callback(kind)) return LanguageRuntime.ITERABLE;
        if (LinkedSummary.callback(kind) || LinkedIterableLoops.callback(kind) || LinkedIterableAccumulators.callback(kind)
                || LinkedUpstreamMap.collecting(kind))
            return LinkedSummary.box(((ScalarIr.Callable) kind).result().carrier());
        return binary(kind) ? NominalRuntimeProduct.BOOLEAN : LanguageRuntime.INTEGER;
    }

    static String predicateName(ScalarIr.Kind kind) {
        if (kind == ScalarIr.Kind.CHARACTER) return "Character";
        if (LinkedString.OPTIONAL_CHARACTER.equals(kind)) return "Character?";
        if (kind == ScalarIr.Kind.ERASED) return "Anything";
        throw new IllegalArgumentException("Unexpected binary predicate carrier " + kind);
    }

    static boolean optionalInput(ScalarIr.Kind kind) {
        return OPTIONAL_SIGNATURE.equals(kind) || OPTIONAL_INPUT_RESULT.equals(kind);
    }

    static boolean optionalResult(ScalarIr.Kind kind) {
        return OPTIONAL_RESULT.equals(kind) || OPTIONAL_INPUT_RESULT.equals(kind);
    }

    static boolean widens(ScalarIr.Kind actual, ScalarIr.Kind target) {
        return OPTIONAL_SIGNATURE.equals(actual) && SIGNATURE.equals(target);
    }

    static String logical(ScalarIr.Kind kind) {
        if (LinkedIterableNested.callback(kind)) return "Iterable collecting callback";
        if (LinkedSummary.callback(kind) || LinkedIterablePredicates.callback(kind) || LinkedIterableAccumulators.callback(kind))
            return LinkedSummary.logical((ScalarIr.Callable) kind);
        if (LinkedNativeThrowables.writer(kind)) return "void(String)";
        if (binary(kind)) {
            var callable = (ScalarIr.Callable) kind;
            return "Boolean(" + predicateName(callable.parameters().getFirst().carrier()) + ","
                    + predicateName(callable.parameters().getLast().carrier()) + ")";
        }
        return (optionalResult(kind) ? "Integer?" : "Integer") + (optionalInput(kind) ? "(Integer?)" : "(Integer)");
    }
}
