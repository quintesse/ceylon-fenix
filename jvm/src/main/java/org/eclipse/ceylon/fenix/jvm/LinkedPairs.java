package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Exact checked carriers for the linked Character everyPair call. */
final class LinkedPairs {
    private LinkedPairs() {}

    static boolean call(Tree.InvocationExpression call) {
        return call.getPrimary() instanceof Tree.BaseMemberExpression member
                && member.getDeclaration() == call.getUnit().getLanguageModuleDeclaration("everyPair");
    }

    static Reference iterable(Type input, Unit unit) {
        if (input == null) return null;
        var type = input.resolveAliases();
        if (type.getDeclaration() != unit.getIterableDeclaration() || !type.getVarianceOverrides().isEmpty()) return null;
        var parameters = type.getTypeArgumentList();
        if (parameters.size() != 2 || !parameters.getLast().isExactly(unit.getNullType())) return null;
        var element = LinkedCallable.predicateCarrier(parameters.getFirst(), unit);
        return element == null ? null : new Reference(LanguageRuntime.ITERABLE, List.of(element));
    }

    static boolean input(Type input, Unit unit) {
        return iterable(input, unit) != null || LinkedString.exact(input, unit)
                || LinkedString.SINGLETON.equals(LinkedString.carrier(input, unit))
                || LinkedEmptySequence.EMPTY.equals(LinkedEmptySequence.carrier(input));
    }
}
