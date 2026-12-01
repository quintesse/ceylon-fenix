package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Checked applications and source refinements of the upstream Iterable map slot. */
final class LinkedUpstreamMap {
    private static final String COLLECTING = "$upstreamIterableCollecting";
    private static final String REFINED_COLLECTING = "$upstreamIterableRefinedCollecting";

    private LinkedUpstreamMap() {}

    static Type iterable(Type type, Unit unit) {
        var iterable = type == null ? null : type.getSupertype(unit.getIterableDeclaration());
        if (iterable == null || !iterable.getVarianceOverrides().isEmpty()) return null;
        var absent = iterable.getTypeArgumentList().getLast();
        return absent.isExactly(unit.getNullType()) || absent.isNothing() ? iterable : null;
    }

    static Type element(Type type, Unit unit) {
        var iterable = iterable(type, unit);
        return iterable == null ? null : iterable.getTypeArgumentList().getFirst();
    }

    static Kind scalar(Type type, Unit unit) {
        if (type == null) return null;
        if (type.isExactly(unit.getCharacterType())) return Kind.CHARACTER;
        return type.isExactly(unit.getIntegerType()) ? Kind.INTEGER : null;
    }

    static Callable collecting(Kind input, Kind result) {
        return new Callable(COLLECTING, new Logical(result, List.of()), List.of(new Logical(input, List.of())));
    }

    static boolean collecting(Kind type) {
        return type instanceof Callable callable && callable.binding().equals(COLLECTING);
    }

    static Callable refinementSignature(Kind input) {
        return new Callable(REFINED_COLLECTING, new Logical(Kind.ERASED, List.of()), List.of(new Logical(input, List.of())));
    }

    static boolean refinementCollecting(Kind type) {
        return type instanceof Callable callable && callable.binding().equals(REFINED_COLLECTING);
    }

    static boolean exactCallback(Type type, Type input, Type result, Unit unit) {
        var callable = type.resolveAliases();
        return callable.getDeclaration() == unit.getCallableDeclaration() && callable.getVarianceOverrides().isEmpty()
                && unit.getCallableReturnType(callable).isExactly(result)
                && unit.getCallableTuple(callable).isExactly(unit.getTupleType(List.of(input), null, -1));
    }

    static boolean refinementResult(Type type, Unit unit) {
        if (type == null || type.getDeclaration() != unit.getIterableDeclaration()) return false;
        var iterable = iterable(type, unit);
        return iterable != null && iterable.getTypeArgumentList().getLast().isExactly(unit.getNullType())
                && iterable.getTypeArgumentList().getFirst().getDeclaration() instanceof TypeParameter parameter
                && parameter.getContainer() instanceof Function method && method.isActual()
                && LinkedRuntimeIteration.slot(method, unit, "map");
    }
}
