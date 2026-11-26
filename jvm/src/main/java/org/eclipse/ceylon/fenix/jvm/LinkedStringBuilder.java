package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Checked StringBuilder call identities and its concrete linked carrier. */
final class LinkedStringBuilder {
    static final Reference CARRIER = new Reference(LanguageRuntime.STRING_BUILDER);

    enum Slot {
        APPEND("append", CARRIER), APPEND_CHARACTER("appendCharacter", CARRIER), STRING("getString", Kind.STRING),
        ITERATOR("iterator", LinkedString.CURSOR), CONTAINS("contains", Kind.BOOLEAN), ANY("containsAny", Kind.BOOLEAN);

        final String method;
        final Kind result;

        Slot(String method, Kind result) {
            this.method = method;
            this.result = result;
        }
    }

    private LinkedStringBuilder() {}

    static Class owner(Unit unit) {
        return (Class) unit.getLanguageModuleDeclaration("StringBuilder");
    }

    static boolean exact(Type input, Unit unit) {
        return input != null && input.resolveAliases().isExactly(owner(unit).getType());
    }

    static boolean constructor(Tree.InvocationExpression call) {
        return call.getPrimary() instanceof Tree.BaseTypeExpression type && owner(call.getUnit()).equals(type.getDeclaration());
    }

    static Slot slot(Tree.QualifiedMemberExpression member) {
        var unit = member.getUnit();
        var declaration = member.getDeclaration();
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || declaration == null || !exact(member.getPrimary().getTypeModel(), unit)
                || !declaration.equals(owner(unit).getMember(declaration.getName(), null, false))) return null;
        return switch (declaration.getName()) {
            case "append" -> Slot.APPEND;
            case "appendCharacter" -> Slot.APPEND_CHARACTER;
            case "string" -> Slot.STRING;
            case "iterator" -> Slot.ITERATOR;
            case "contains" -> Slot.CONTAINS;
            case "containsAny" -> Slot.ANY;
            default -> null;
        };
    }

    static boolean candidates(Type input, Unit unit) {
        var iterable = LinkedPairs.iterable(input, unit);
        return iterable != null && iterable.arguments().equals(java.util.List.of(Kind.CHARACTER))
                || LinkedString.exact(input, unit) || LinkedString.SINGLETON.equals(LinkedString.carrier(input, unit))
                || LinkedEmptySequence.EMPTY.equals(LinkedEmptySequence.carrier(input)) || exact(input, unit);
    }

    static boolean importable(Declaration declaration, Unit unit) {
        return owner(unit).equals(declaration);
    }
}
