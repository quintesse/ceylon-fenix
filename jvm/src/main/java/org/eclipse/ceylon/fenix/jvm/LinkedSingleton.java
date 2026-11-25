package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Checked uses of the public source-defined Singleton. */
final class LinkedSingleton {
    static final ScalarIr.Reference OWNER = new ScalarIr.Reference(LanguageRuntime.SINGLETON_CLASS);

    private LinkedSingleton() {}

    static boolean owner(Declaration declaration, Unit unit) {
        return declaration != null && declaration == unit.getLanguageModuleDeclaration("Singleton");
    }

    static boolean application(Type input) {
        if (input == null) return false;
        var type = input.resolveAliases();
        var declaration = type.getDeclaration();
        if (declaration == null || declaration.getUnit() == null) return false;
        var unit = declaration.getUnit();
        return owner(declaration, unit) && type.getVarianceOverrides().isEmpty()
                && type.getTypeArgumentList().size() == 1
                && type.getTypeArgumentList().getFirst().isExactly(unit.getIntegerType());
    }

    static boolean constructor(Tree.InvocationExpression call) {
        return call.getPrimary() instanceof Tree.BaseTypeExpression type && owner(type.getDeclaration(), call.getUnit());
    }

    static boolean indexed(Tree.IndexExpression index) {
        return !index.getAssigned() && index.getElementOrRange() instanceof Tree.Element
                && application(index.getPrimary().getTypeModel());
    }

    static LinkedEmptySequence.Slot slot(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !application(member.getPrimary().getTypeModel()) || member.getDeclaration() == null) return null;
        var unit = member.getUnit();
        var owner = unit.getLanguageModuleDeclaration("Singleton");
        var declaration = member.getDeclaration();
        for (var slot : LinkedEmptySequence.Slot.values()) {
            if (slot != LinkedEmptySequence.Slot.NEXT && (declaration == owner.getMember(slot.name, null, false)
                    || declaration == unit.getListDeclaration().getDirectMember(slot.name, null, false))) return slot;
        }
        return null;
    }
}
