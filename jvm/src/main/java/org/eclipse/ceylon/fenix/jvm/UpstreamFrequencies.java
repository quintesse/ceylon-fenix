package org.eclipse.ceylon.fenix.jvm;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

import static org.eclipse.ceylon.fenix.jvm.ScalarIr.Kind;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.Reference;

/** Checked String frequency maps in applications linked against the upstream runtime. */
final class UpstreamFrequencies {
    private UpstreamFrequencies() {}

    static final Reference STRINGS = new Reference(LanguageRuntime.ITERABLE, List.of(LinkedString.BOX));
    private static final List<Kind> COMPONENTS = List.of(LinkedString.BOX, new Reference(LanguageRuntime.INTEGER));
    static final Reference MAP = new Reference("ceylon.language.Map", COMPONENTS);
    static final Reference ENTRY = new Reference("ceylon.language.Entry", COMPONENTS);
    static final String VIEW = "$upstreamStringIterable";

    static boolean map(Type type, Unit unit) {
        return type.getDeclaration() == unit.getMapDeclaration()
                && type.getVarianceOverrides().isEmpty()
                && type.getTypeArgumentList().getFirst().isExactly(unit.getStringType())
                && type.getTypeArgumentList().getLast().isExactly(unit.getIntegerType());
    }

    static boolean call(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.QualifiedMemberExpression member)
                || member.getStaticMethodReference() || !(member.getMemberOperator() instanceof Tree.MemberOp)
                || member.getDeclaration() == null) return false;
        var unit = call.getUnit();
        return member.getDeclaration().getRefinedDeclaration() == unit.getIterableDeclaration()
                .getDirectMember("frequencies", null, false)
                && map(call.getTypeModel().resolveAliases(), unit);
    }
}
