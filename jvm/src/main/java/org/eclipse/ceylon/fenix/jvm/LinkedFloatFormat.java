package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Checked targets for the two original formatter declarations. */
final class LinkedFloatFormat {
    private LinkedFloatFormat() {}

    static Function target(Tree.InvocationExpression call, boolean imported) {
        return call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member ? target(member, imported) : null;
    }

    static Function target(Tree.StaticMemberOrTypeExpression member, boolean imported) {
        if (!(member.getDeclaration() instanceof Function method)) return null;
        var unit = member.getUnit();
        if (method == unit.getLanguageModuleDeclaration("formatFloat")
                && (member instanceof Tree.BaseMemberExpression || member instanceof Tree.QualifiedMemberExpression selected
                    && selected.getPrimary() instanceof Tree.Package && selected.getMemberOperator() instanceof Tree.MemberOp))
            return method;
        if (method.getName().equals("format") && FloatDirectRuntimeProduct.staticTarget(member, imported) == method)
            return method;
        return null;
    }

    static boolean optionalCharacter(Type type, Unit unit) {
        return type != null && type.resolveAliases().isExactly(unit.getOptionalType(unit.getCharacterType()));
    }
}
