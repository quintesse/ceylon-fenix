package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** Closed constructor and receiver shapes selected by the public native Tuple product. */
final class LinkedTuple {
    static final ScalarIr.Reference TUPLE = new ScalarIr.Reference(LanguageRuntime.TUPLE);
    static final ScalarIr.Reference SEQUENCE = new ScalarIr.Reference(LanguageRuntime.SEQUENCE);

    private LinkedTuple() {}

    static ScalarIr.Reference carrier(Type input) {
        if (input == null) return null;
        var type = input.resolveAliases();
        var owner = type.getDeclaration();
        if (owner == null || owner.getUnit() == null || !type.getVarianceOverrides().isEmpty()) return null;
        var unit = owner.getUnit();
        var arguments = type.getTypeArgumentList();
        if (owner == unit.getSequenceDeclaration() && arguments.size() == 1
                && arguments.getFirst().isExactly(unit.getIntegerType())) return SEQUENCE;
        if (owner != unit.getTupleDeclaration() || arguments.size() != 3) return null;
        return arguments.get(0).isExactly(unit.getIntegerType()) && arguments.get(1).isExactly(unit.getIntegerType())
                && arguments.get(2).isExactly(unit.getEmptyType()) ? TUPLE : null;
    }

    static boolean integerIterator(Type input) {
        if (input == null) return false;
        var type = input.resolveAliases();
        var unit = type.getDeclaration().getUnit();
        return unit != null && type.getDeclaration() == unit.getIteratorDeclaration() && type.getVarianceOverrides().isEmpty()
                && type.getTypeArgumentList().size() == 1 && type.getTypeArgumentList().getFirst().isExactly(unit.getIntegerType());
    }

    static boolean sequence(ScalarIr.Kind carrier) {
        return TUPLE.equals(carrier) || SEQUENCE.equals(carrier);
    }

    static boolean widens(ScalarIr.Kind source, ScalarIr.Kind target) {
        return TUPLE.equals(source) && SEQUENCE.equals(target);
    }

    static boolean constructor(Tree.InvocationExpression call) {
        return call.getPrimary() instanceof Tree.BaseTypeExpression type
                && type.getDeclaration() == call.getUnit().getTupleDeclaration();
    }

    static boolean indexed(Tree.IndexExpression index) {
        return !index.getAssigned() && index.getElementOrRange() instanceof Tree.Element
                && sequence(carrier(index.getPrimary().getTypeModel()));
    }

    static LinkedEmptySequence.Slot slot(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !sequence(carrier(member.getPrimary().getTypeModel())) || member.getDeclaration() == null) return null;
        var declaration = member.getDeclaration();
        var unit = member.getUnit();
        for (var slot : LinkedEmptySequence.Slot.values()) {
            if (slot != LinkedEmptySequence.Slot.NEXT && (declaration == unit.getTupleDeclaration().getDirectMember(slot.name, null, false)
                    || declaration == unit.getSequenceDeclaration().getDirectMember(slot.name, null, false)
                    || declaration == unit.getSequentialDeclaration().getDirectMember(slot.name, null, false)
                    || declaration == unit.getListDeclaration().getDirectMember(slot.name, null, false)
                    || slot == LinkedEmptySequence.Slot.ITERATOR
                        && declaration == unit.getIterableDeclaration().getDirectMember(slot.name, null, false))) return slot;
        }
        return null;
    }
}
