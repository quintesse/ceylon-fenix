package org.eclipse.ceylon.fenix.jvm;

import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

final class LinkedCorrespondenceCompanion {
    private static final Set<String> OPERATIONS = Set.of("definesAny", "definesEvery", "getAll");

    record Call(Tree.QualifiedMemberExpression member, String operation, boolean array, Type absent) {
        boolean lookup() { return operation.equals("getAll"); }
    }

    private LinkedCorrespondenceCompanion() {}

    static Call call(Tree.InvocationExpression invocation) {
        if (!(invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)) return null;
        var unit = invocation.getUnit();
        var receiver = member.getPrimary().getTypeModel();
        boolean array = LinkedIterableLoops.array(receiver, unit);
        if (!array && !LinkedString.exact(receiver, unit)) return null;
        var method = member.getDeclaration();
        if (method == null || !OPERATIONS.contains(method.getName())) return null;
        var name = method.getName();
        var formal = unit.getCorrespondenceDeclaration().getDirectMember(name, null, false);
        if (method != formal && method.getRefinedDeclaration() != formal) return null;
        var absent = name.equals("getAll") ? member.getTarget().getTypeArguments().get(method.getTypeParameters().getFirst()) : null;
        if (name.equals("getAll") && (absent == null || !absent.isNothing() && !absent.isNull())) return null;
        return new Call(member, name, array, absent);
    }

    static boolean keys(Type type, Unit unit) {
        var stream = LinkedIterableCardinality.stream(type, unit);
        return stream != null && stream.element().isExactly(unit.getIntegerType());
    }

    static boolean predicate(Tree.Term expression) {
        while (expression instanceof Tree.Expression inner) expression = inner.getTerm();
        var call = expression instanceof Tree.InvocationExpression invocation ? call(invocation) : null;
        return call != null && !call.lookup();
    }

    static boolean emptyKeys(Tree.Term input) {
        while (input instanceof Tree.Expression expression) input = expression.getTerm();
        if (LinkedEmptySequence.literal(input)) return true;
        if (!(input instanceof Tree.SequenceEnumeration sequence) || !emptyEnumeration(sequence)) return false;
        var unit = sequence.getUnit();
        var view = sequence.getTypeModel().getSupertype(unit.getIterableDeclaration());
        return view != null && view.getTypeArgumentList().getFirst().isNothing()
                && view.getTypeArgumentList().getLast().isNull();
    }

    static Tree.SequenceEnumeration syntacticEmptyKeys(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || !OPERATIONS.contains(member.getIdentifier().getText())) return null;
        Tree.Term argument = CheckedArguments.singleListed(call);
        if (call.getNamedArgumentList() != null && call.getNamedArgumentList().getNamedArguments().size() == 1
                && call.getNamedArgumentList().getNamedArguments().getFirst() instanceof Tree.SpecifiedArgument named
                && named.getSpecifierExpression() != null)
            argument = named.getSpecifierExpression().getExpression();
        while (argument instanceof Tree.Expression expression) argument = expression.getTerm();
        return argument instanceof Tree.SequenceEnumeration sequence && emptyEnumeration(sequence) ? sequence : null;
    }

    private static boolean emptyEnumeration(Tree.SequenceEnumeration sequence) {
        return sequence.getStatements().isEmpty() && (sequence.getSequencedArgument() == null
                || sequence.getSequencedArgument().getPositionalArguments().isEmpty());
    }
}
