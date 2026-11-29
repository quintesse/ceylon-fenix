package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** The linked JVM interfaces shared by upstream and source-built runtime carriers. */
final class LinkedRuntimeIteration {
    static final String BASE_ITERABLE = "ceylon.language.impl.BaseIterable";
    static final String BASE_ITERATOR = "ceylon.language.impl.BaseIterator";
    static final String OBJECT_DESCRIPTOR_OWNER = "ceylon.language.Object";
    private LinkedRuntimeIteration() {}

    static Type element(Type type, Unit unit) {
        var iterable = type == null ? null : type.getSupertype(unit.getIterableDeclaration());
        return iterable == null ? null : iterable.getTypeArgumentList().getFirst();
    }

    static boolean iterator(Tree.QualifiedMemberExpression member) {
        var unit = member.getUnit();
        return !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                && slot(member.getDeclaration(), unit, "iterator");
    }

    static boolean slot(Declaration member, Unit unit, String name) {
        if (member == null || !name.equals(member.getName())) return false;
        var owner = name.equals("iterator") ? unit.getIterableDeclaration() : unit.getIteratorDeclaration();
        return member.getRefinedDeclaration() == owner.getDirectMember(name, null, false);
    }
}
