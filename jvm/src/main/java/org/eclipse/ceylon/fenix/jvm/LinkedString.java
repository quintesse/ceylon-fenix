package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Checked call sites for the bounded native String and character traversal. */
final class LinkedString {
    static final Reference BOX = new Reference(LanguageRuntime.STRING);
    static final Reference CURSOR = character(LanguageRuntime.ITERATOR);
    static final Reference SINGLETON = character(LanguageRuntime.SINGLETON_CLASS);
    static final OptionalValue OPTIONAL_CHARACTER = new OptionalValue(Kind.CHARACTER);

    enum Slot {
        SIZE("getSize"), REST("getRest"), FIRST("getFirst"), INDEXED("getFromFirst"), GET("get"),
        ITERATOR("iterator"), NEXT("next"), PAD("pad"), PREFIX("startsWith"), CONTAINS("contains"), EQUALS("equals");
        final String method;
        Slot(String method) { this.method = method; }
    }

    private LinkedString() {}

    private static Reference character(String binding) {
        return new Reference(binding, List.of(Kind.CHARACTER));
    }

    static boolean exact(Type type, Unit unit) {
        return type != null && type.resolveAliases().isExactly(unit.getStringType());
    }

    static Reference carrier(Type type, Unit unit) {
        if (type == null) return null;
        var checked = type.resolveAliases();
        var owner = checked.getDeclaration();
        if (owner != unit.getIteratorDeclaration() && !LinkedSingleton.owner(owner, unit)) return null;
        var arguments = checked.getTypeArgumentList();
        if (arguments.size() != 1 || !arguments.getFirst().isExactly(unit.getCharacterType())
                || !checked.getVarianceOverrides().isEmpty()) return null;
        return owner == unit.getIteratorDeclaration() ? CURSOR : SINGLETON;
    }

    static boolean constructor(Tree.InvocationExpression call) {
        return call.getPrimary() instanceof Tree.BaseTypeExpression type
                && type.getDeclaration() == call.getUnit().getStringDeclaration();
    }

    static String categoryDefault(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !exact(member.getPrimary().getTypeModel(), member.getUnit())) return null;
        var unit = member.getUnit();
        var declaration = member.getDeclaration();
        if (declaration == null) return null;
        var name = declaration.getName();
        if (CategoryRuntimeProduct.DEFAULTS.stream().noneMatch(slot -> slot.name().equals(name))) return null;
        return declaration == unit.getCategoryDeclaration().getDirectMember(name, null, false)
                && declaration == unit.getStringDeclaration().getMember(name, null, false) ? name : null;
    }

    static Slot slot(Tree.QualifiedMemberExpression member, boolean listPrefix) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)) return null;
        var unit = member.getUnit();
        var type = member.getPrimary().getTypeModel();
        if (type == null) return null;
        var declaration = member.getDeclaration();
        if (declaration == null) return null;
        var carrier = carrier(type, unit);
        if (CURSOR.equals(carrier)) {
            return declaration == unit.getIteratorDeclaration().getDirectMember("next", null, false) ? Slot.NEXT : null;
        }
        var string = exact(type, unit);
        if (!string && !SINGLETON.equals(carrier)) return null;
        var owner = type.resolveAliases().getDeclaration();
        var name = declaration.getName();
        if (declaration != owner.getMember(name, null, false)) return null;
        return switch (name) {
            case "size" -> Slot.SIZE;
            case "rest" -> Slot.REST;
            case "first" -> string ? null : Slot.FIRST;
            case "getFromFirst" -> Slot.INDEXED;
            case "get" -> Slot.GET;
            case "iterator" -> Slot.ITERATOR;
            case "pad" -> string ? Slot.PAD : null;
            case "startsWith" -> string && listPrefix ? Slot.PREFIX : null;
            case "contains" -> string && listPrefix ? Slot.CONTAINS : null;
            case "equals" -> string && listPrefix ? Slot.EQUALS : null;
            default -> null;
        };
    }
}
