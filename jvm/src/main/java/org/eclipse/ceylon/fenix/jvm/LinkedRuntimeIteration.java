package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** The linked JVM interfaces shared by upstream and source-built runtime carriers. */
final class LinkedRuntimeIteration {
    private LinkedRuntimeIteration() {}

    static Type element(Type type, Unit unit) {
        var iterable = type == null ? null : type.getSupertype(unit.getIterableDeclaration());
        return iterable == null ? null : iterable.getTypeArgumentList().getFirst();
    }

    static boolean iterator(Tree.QualifiedMemberExpression member) {
        var unit = member.getUnit();
        return !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                && member.getDeclaration() != null && member.getDeclaration().getRefinedDeclaration()
                == unit.getIterableDeclaration().getDirectMember("iterator", null, false);
    }
}
