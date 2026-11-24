package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import java.util.stream.Stream;
import org.eclipse.ceylon.compiler.typechecker.semantic.TypecheckResult;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** The checked formal and the one applied Iterator boundary exported by source libraries. */
record LinkedIterator(Interface owner, Function next, List<Element> elements) {
    record Element(Type optional, Type result, String name, String box) {
        String logical() { return name + "?"; }
    }

    static LinkedIterator from(TypecheckResult checked, boolean character) {
        var iterator = checked.executableStreamUnits().getFirst();
        var owner = iterator.declaration();
        var next = (Function) iterator.owners().getLast().getDeclarationModel();
        var unit = owner.getUnit();
        var inputs = character ? Stream.of(unit.getIntegerType(), unit.getCharacterType()) : Stream.of(unit.getIntegerType());
        return new LinkedIterator(owner, next, inputs.map(present -> {
            var optional = unit.getOptionalType(present);
            var result = owner.appliedType(null, List.of(optional)).getTypedReference(next, List.of()).getType();
            var name = present.getDeclaration().getName();
            return new Element(optional, result, name, "ceylon.language." + name);
        }).toList());
    }

    Element application(Type applied) {
        if (applied == null || applied.getDeclaration() != owner || !applied.getVarianceOverrides().isEmpty()
                || applied.getTypeArgumentList().size() != 1) return null;
        return elements.stream().filter(element -> element.optional().isExactly(applied.getTypeArgumentList().getFirst()))
                .findFirst().orElse(null);
    }

    String admitted() {
        return String.join(" or ", elements.stream().map(element -> "Iterator<" + element.logical() + ">").toList());
    }
}
