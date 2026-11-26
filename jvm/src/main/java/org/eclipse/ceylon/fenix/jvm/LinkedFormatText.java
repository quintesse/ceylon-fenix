package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;

/** Exact checked String text slots used by the original formatter. */
final class LinkedFormatText {
    private LinkedFormatText() {}

    static boolean reversed(Tree.QualifiedMemberExpression member) { return selects(member, "reversed"); }
    static boolean repeat(Tree.QualifiedMemberExpression member) { return selects(member, "repeat"); }

    private static boolean selects(Tree.QualifiedMemberExpression member, String name) {
        var unit = member.getUnit();
        return !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                && LinkedString.exact(member.getPrimary().getTypeModel(), unit)
                && member.getDeclaration() == unit.getStringDeclaration().getDirectMember(name, null, false);
    }
}
