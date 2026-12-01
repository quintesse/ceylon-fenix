package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Checked accumulator signatures at the pinned upstream Iterable fold slot. */
final class LinkedUpstreamFold {
    private static final String REFINED_ACCUMULATING = "$upstreamIterableRefinedAccumulating";

    private LinkedUpstreamFold() {}

    static boolean exactCallback(Type type, Type element, Type result, Unit unit) {
        var callable = type.resolveAliases();
        return callable.getDeclaration() == unit.getCallableDeclaration() && callable.getVarianceOverrides().isEmpty()
                && unit.getCallableReturnType(callable).isExactly(result)
                && unit.getCallableTuple(callable).isExactly(unit.getTupleType(List.of(result, element), null, -1));
    }

    static Callable refinementSignature(Kind element, Kind result) {
        var partial = new Logical(result, List.of());
        return new Callable(REFINED_ACCUMULATING, partial, List.of(partial, new Logical(element, List.of())));
    }

    static boolean refinementCallback(Kind type) {
        return type instanceof Callable callable && callable.binding().equals(REFINED_ACCUMULATING);
    }
}
