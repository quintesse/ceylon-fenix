package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.semantic.TypecheckResult;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** The checked formal and the one applied Iterator boundary exported by source libraries. */
record LinkedIterator(Interface owner, Function next, Type element, Type result) {
    static LinkedIterator from(TypecheckResult checked) {
        var iterator = checked.executableStreamUnits().getFirst();
        var owner = iterator.declaration();
        var next = (Function) iterator.owners().getLast().getDeclarationModel();
        var unit = owner.getUnit();
        var element = unit.getOptionalType(unit.getIntegerType());
        return new LinkedIterator(owner, next, element,
                owner.appliedType(null, List.of(element)).getTypedReference(next, List.of()).getType());
    }

    boolean accepts(Type applied) {
        return applied.getDeclaration() == owner && applied.getVarianceOverrides().isEmpty()
                && applied.getTypeArgumentList().size() == 1 && applied.getTypeArgumentList().getFirst().isExactly(element);
    }
}
