package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedEmptyOrSingleton;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** The closed application of the original generic function and its shared Sequential view. */
final class LinkedEmptyOrSingleton {
    // The element argument distinguishes this carrier from Sequential<Nothing>, which can cross
    // to a private Empty carrier without copying or discarding a nonempty value.
    static final ScalarIr.Reference RESULT = new ScalarIr.Reference(LanguageRuntime.SEQUENTIAL, List.of(ScalarIr.Kind.INTEGER));

    private LinkedEmptyOrSingleton() {}

    static boolean declaration(Declaration declaration, Unit unit) {
        return declaration != null && declaration == unit.getLanguageModuleDeclaration(VerifiedEmptyOrSingleton.NAME);
    }

    static boolean call(Tree.InvocationExpression call) {
        return call.getPrimary() instanceof Tree.BaseMemberExpression member
                && declaration(member.getDeclaration(), call.getUnit());
    }

    static boolean application(Tree.InvocationExpression call) {
        if (!call(call) || !resultUnion(call.getTypeModel())) return false;
        var typeArguments = ((Tree.BaseMemberExpression) call.getPrimary()).getTypeArguments().getTypeModels();
        var unit = call.getUnit();
        return typeArguments.size() == 1 && typeArguments.getFirst().isExactly(unit.getOptionalType(unit.getIntegerType()));
    }

    static boolean view(Type input) {
        if (input == null) return false;
        var type = input.resolveAliases();
        var owner = type.getDeclaration();
        if (owner == null || owner.getUnit() == null || !type.getVarianceOverrides().isEmpty()) return false;
        var unit = owner.getUnit();
        var arguments = type.getTypeArgumentList();
        return owner == unit.getSequentialDeclaration() && arguments.size() == 1
                && arguments.getFirst().isExactly(unit.getIntegerType()) || resultUnion(type);
    }

    private static boolean resultUnion(Type type) {
        if (type == null || !type.isUnion() || type.getCaseTypes().size() != 2) return false;
        var cases = type.getCaseTypes();
        return empty(cases.getFirst()) && LinkedTuple.TUPLE.equals(LinkedTuple.carrier(cases.getLast()))
                || empty(cases.getLast()) && LinkedTuple.TUPLE.equals(LinkedTuple.carrier(cases.getFirst()));
    }

    private static boolean empty(Type type) {
        return LinkedEmptySequence.EMPTY.equals(LinkedEmptySequence.carrier(type));
    }

    static boolean emptyTest(Type input, Type tested) {
        return view(input) && empty(tested);
    }

    static boolean indexed(Tree.IndexExpression index) {
        return !index.getAssigned() && index.getElementOrRange() instanceof Tree.Element && view(index.getPrimary().getTypeModel());
    }

    static LinkedEmptySequence.Slot slot(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || !view(member.getPrimary().getTypeModel()) || member.getDeclaration() == null) return null;
        var declaration = member.getDeclaration();
        var unit = member.getUnit();
        for (var slot : LinkedEmptySequence.Slot.values()) {
            if (slot != LinkedEmptySequence.Slot.NEXT && slot != LinkedEmptySequence.Slot.FIRST
                    && (declaration == unit.getSequentialDeclaration().getDirectMember(slot.name, null, false)
                        || declaration == unit.getListDeclaration().getDirectMember(slot.name, null, false)
                        || slot == LinkedEmptySequence.Slot.ITERATOR
                            && declaration == unit.getIterableDeclaration().getDirectMember(slot.name, null, false))) return slot;
        }
        return null;
    }
}
