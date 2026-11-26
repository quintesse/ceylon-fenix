package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.eclipse.ceylon.compiler.typechecker.semantic.TypecheckResult;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** The checked formal and the one applied Iterator boundary exported by source libraries. */
record LinkedIterator(Interface owner, Function next, List<Element> elements, Set<LinkedSingleton.Numeric> numeric) {
    record Element(Type type, Type result, String logical, String box) {}

    static LinkedIterator from(TypecheckResult checked, boolean character, boolean tuple,
            boolean characterCursor, Set<LinkedSingleton.Numeric> numeric) {
        var iterator = checked.executableStreamUnits().getFirst();
        var owner = iterator.declaration();
        var next = (Function) iterator.owners().getLast().getDeclarationModel();
        var unit = owner.getUnit();
        var inputs = character ? Stream.of(unit.getIntegerType(), unit.getCharacterType()) : Stream.of(unit.getIntegerType());
        var elements = inputs.map(present -> element(owner, next, unit.getOptionalType(present),
                present.getDeclaration().getName(), true));
        if (characterCursor)
            elements = Stream.concat(elements, Stream.of(element(owner, next, unit.getCharacterType(), "Character", false)));
        if (tuple) elements = Stream.concat(elements, Stream.of(element(owner, next, unit.getIntegerType(), "Integer", false)));
        elements = Stream.concat(elements, numeric.stream().sorted()
                .map(transport -> element(owner, next, transport.element(unit), transport.logical, false)));
        return new LinkedIterator(owner, next, elements.toList(), numeric);
    }

    private static Element element(Interface owner, Function next, Type type, String name, boolean optional) {
        var result = owner.appliedType(null, List.of(type)).getTypedReference(next, List.of()).getType();
        return new Element(type, result, name + (optional ? "?" : ""), "ceylon.language." + name);
    }

    Element application(Type applied) {
        if (applied == null || applied.getDeclaration() != owner || !applied.getVarianceOverrides().isEmpty()
                || applied.getTypeArgumentList().size() != 1) return null;
        return elements.stream().filter(element -> element.type().isExactly(applied.getTypeArgumentList().getFirst()))
                .findFirst().orElse(null);
    }

    String admitted() {
        return String.join(" or ", elements.stream().map(element -> "Iterator<" + element.logical() + ">").toList());
    }
}
