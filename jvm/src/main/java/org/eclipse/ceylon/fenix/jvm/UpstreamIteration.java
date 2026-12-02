package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Checked iteration and range carriers for the upstream language runtime. */
final class UpstreamIteration {
    static final String BASE_ITERABLE = "ceylon.language.impl.BaseIterable";
    static final String BASE_ITERATOR = "ceylon.language.impl.BaseIterator";
    static final String OBJECT_DESCRIPTOR_OWNER = "ceylon.language.Object";
    static final String RANGE_OWNER = "ceylon.language.Range";
    static final ScalarIr.Reference RANGE = new ScalarIr.Reference(RANGE_OWNER);
    static final ScalarIr.Reference PUBLIC_ITERABLE = new ScalarIr.Reference(LanguageRuntime.ITERABLE);
    static final ScalarIr.Reference PUBLIC_CURSOR = new ScalarIr.Reference(LanguageRuntime.ITERATOR);
    static final ScalarIr.Reference ERASED_ITERABLE = new ScalarIr.Reference(LanguageRuntime.ITERABLE,
            java.util.List.of(ScalarIr.Kind.ERASED, ScalarIr.Kind.ERASED));
    static final ScalarIr.Reference STRINGS = new ScalarIr.Reference(LanguageRuntime.SEQUENTIAL,
            java.util.List.of(new ScalarIr.Reference(LanguageRuntime.STRING)));
    static final String STRING_VIEW = "$upstreamStringIterable";
    static final String COPY_ARGUMENTS = "$copyProcessArguments";
    static final ScalarIr.Reference CHARACTER_RANGE = new ScalarIr.Reference(RANGE_OWNER,
            java.util.List.of(new ScalarIr.Reference(LanguageRuntime.CHARACTER)));
    private UpstreamIteration() {}

    static Type element(Type type, Unit unit) {
        var iterable = type == null ? null : type.getSupertype(unit.getIterableDeclaration());
        return iterable == null ? null : iterable.getTypeArgumentList().getFirst();
    }

    static ScalarIr.Reference elementBox(Type element, Unit unit) {
        if (element.isExactly(unit.getIntegerType())) return new ScalarIr.Reference(LanguageRuntime.INTEGER);
        if (element.isExactly(unit.getCharacterType())) return new ScalarIr.Reference(LanguageRuntime.CHARACTER);
        return element.isExactly(unit.getObjectType()) ? ScalarIr.OBJECT : null;
    }

    static boolean characterRange(Type type, Unit unit) {
        return range(type, unit, unit.getCharacterType());
    }

    static boolean integerRange(Type type, Unit unit) {
        return range(type, unit, unit.getIntegerType());
    }

    private static boolean range(Type type, Unit unit, Type element) {
        if (type == null) return false;
        var resolved = type.resolveAliases();
        var owner = resolved.getDeclaration();
        var arguments = resolved.getTypeArgumentList();
        return (owner == unit.getRangeDeclaration() || owner == unit.getSpanDeclaration())
                && resolved.getVarianceOverrides().isEmpty() && arguments.size() == 1
                && arguments.getFirst().isExactly(element);
    }

    static boolean iterator(Tree.QualifiedMemberExpression member) {
        var unit = member.getUnit();
        return !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                && slot(member.getDeclaration(), unit, "iterator");
    }

    static String slice(Tree.QualifiedMemberExpression member) {
        var declaration = member.getDeclaration();
        if (declaration == null || member.getStaticMethodReference()
                || !(member.getMemberOperator() instanceof Tree.MemberOp)) return null;
        var name = declaration.getName();
        if (!("skip".equals(name) || "take".equals(name)) || !slot(declaration, member.getUnit(), name)) return null;
        var unit = member.getUnit();
        var element = element(member.getPrimary().getTypeModel(), unit);
        return element != null && (element.isExactly(unit.getCharacterType()) || element.isExactly(unit.getIntegerType()))
                ? name : null;
    }

    static boolean slot(Declaration member, Unit unit, String name) {
        if (member == null || !name.equals(member.getName())) return false;
        var owner = name.equals("next") ? unit.getIteratorDeclaration() : unit.getIterableDeclaration();
        return member.getRefinedDeclaration() == owner.getDirectMember(name, null, false);
    }
}
