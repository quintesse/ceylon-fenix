package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

final class LinkedCharacterSpan {
    static final Reference CARRIER = new Reference(CharacterSpanRuntimeProduct.OWNER);

    private LinkedCharacterSpan() {}

    static boolean exact(Type input, Unit unit) {
        if (input == null) return false;
        var type = input.resolveAliases();
        var owner = type.getDeclaration();
        var parameters = type.getTypeArgumentList();
        return (owner == unit.getRangeDeclaration() || owner == unit.getSpanDeclaration())
                && type.getVarianceOverrides().isEmpty() && parameters.size() == 1
                && parameters.getFirst().isExactly(unit.getCharacterType());
    }

    static boolean iterator(Tree.QualifiedMemberExpression member) {
        var unit = member.getUnit();
        return !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                && exact(member.getPrimary().getTypeModel(), unit) && member.getDeclaration() != null
                && member.getDeclaration().getRefinedDeclaration()
                        == unit.getIterableDeclaration().getDirectMember("iterator", null, false);
    }
}
