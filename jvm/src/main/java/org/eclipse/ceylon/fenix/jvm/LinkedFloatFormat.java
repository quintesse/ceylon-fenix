package org.eclipse.ceylon.fenix.jvm;

import java.util.LinkedHashMap;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Parameter;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Checked direct calls to the two original formatter declarations. */
final class LinkedFloatFormat {
    private LinkedFloatFormat() {}

    static Function target(Tree.InvocationExpression call) {
        if (!(call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member)
                || !(member.getDeclaration() instanceof Function method)) return null;
        var unit = call.getUnit();
        if (method == unit.getLanguageModuleDeclaration("formatFloat")
                && (member instanceof Tree.BaseMemberExpression || member instanceof Tree.QualifiedMemberExpression selected
                    && selected.getPrimary() instanceof Tree.Package && selected.getMemberOperator() instanceof Tree.MemberOp))
            return method;
        if (member instanceof Tree.QualifiedMemberExpression selected
                && selected.getStaticMethodReference() && selected.getMemberOperator() instanceof Tree.MemberOp
                && selected.getPrimary() instanceof Tree.BaseTypeExpression owner
                && owner.getDeclaration() == unit.getFloatDeclaration()
                && method == unit.getFloatDeclaration().getDirectMember("format", null, false))
            return method;
        return null;
    }

    static boolean optionalCharacter(Type type, Unit unit) {
        return type != null && type.resolveAliases().isExactly(unit.getOptionalType(unit.getCharacterType()));
    }

    static LinkedHashMap<Parameter, Tree.Expression> written(Tree.InvocationExpression call, Function method) {
        return written(call, method.getFirstParameterList().getParameters());
    }

    static LinkedHashMap<Parameter, Tree.Expression> written(Tree.InvocationExpression call, java.util.List<Parameter> formals) {
        var result = new LinkedHashMap<Parameter, Tree.Expression>();
        if (call.getNamedArgumentList() != null) {
            var named = call.getNamedArgumentList();
            if (named.getSequencedArgument() != null) return null;
            for (var arg : named.getNamedArguments()) {
                if (!(arg instanceof Tree.SpecifiedArgument value) || !formals.contains(arg.getParameter())
                        || result.putIfAbsent(arg.getParameter(), value.getSpecifierExpression().getExpression()) != null) return null;
            }
        } else if (call.getPositionalArgumentList() != null) {
            for (var arg : call.getPositionalArgumentList().getPositionalArguments()) {
                if (!(arg instanceof Tree.ListedArgument value) || !formals.contains(arg.getParameter())
                        || result.putIfAbsent(arg.getParameter(), value.getExpression()) != null) return null;
            }
        } else return null;
        return result;
    }
}
