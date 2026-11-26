package org.eclipse.ceylon.fenix.jvm;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassAlias;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** Checked references to the fixed-arity Float callable slots. */
final class LinkedFloatCallables {
    private LinkedFloatCallables() {}

    static Function staticTarget(Tree.Term term) {
        if (!(term instanceof Tree.StaticMemberOrTypeExpression member)) return null;
        var target = FloatDirectRuntimeProduct.staticTarget(member, true);
        return target != null && !target.getName().equals("format") ? target : null;
    }

    static Type streamInput(Tree.Term term) {
        var target = staticTarget(term);
        if (target == null || !(term instanceof Tree.StaticMemberOrTypeExpression member)
                || member.getTarget() == null || !member.getTarget().getFullType().isExactly(member.getTypeModel())) return null;
        var unit = term.getUnit();
        switch (target.getName()) {
            case "max", "min":
                if (!(member.getTypeArguments() instanceof Tree.TypeArgumentList)
                        || FloatExtremaRuntimeProduct.absence(member, unit.getCallableReturnType(member.getTypeModel())) == null)
                    return null;
                break;
            case "sum", "product":
                break;
            default:
                return null;
        }
        var arguments = unit.getCallableArgumentTypes(member.getTypeModel());
        return arguments.size() == 1 ? arguments.getFirst() : null;
    }

    static Tree.InvocationExpression aliasInvocation(Tree.ClassDeclaration declaration) {
        if (declaration.getTypeParameterList() != null || declaration.getParameterList() == null
                || declaration.getParameterList().getParameters().size() != 1
                || !(declaration.getParameterList().getParameters().getFirst() instanceof Tree.ValueParameterDeclaration)
                || declaration.getClassSpecifier() == null) return null;
        var invocation = declaration.getClassSpecifier().getInvocationExpression();
        if (invocation == null || !(invocation.getPrimary() instanceof Tree.ExtendedTypeExpression)
                || invocation.getNamedArgumentList() != null || invocation.getPositionalArgumentList() == null) return null;
        var arguments = invocation.getPositionalArgumentList().getPositionalArguments();
        return arguments.size() == 1 && arguments.getFirst() instanceof Tree.ListedArgument supplied
                && supplied.getExpression().getTerm() instanceof Tree.BaseMemberExpression ? invocation : null;
    }

    static boolean transparentAlias(Tree.ClassDeclaration declaration) {
        var invocation = aliasInvocation(declaration);
        if (invocation == null || !(declaration.getDeclarationModel() instanceof ClassAlias alias)) return false;
        var unit = declaration.getUnit();
        var constructor = (Tree.ExtendedTypeExpression) invocation.getPrimary();
        var argument = (Tree.ListedArgument) invocation.getPositionalArgumentList().getPositionalArguments().getFirst();
        var forwarded = (Tree.BaseMemberExpression) argument.getExpression().getTerm();
        var formal = alias.getParameterList().getParameters().getFirst();
        return constructor.getDeclaration() == unit.getFloatDeclaration()
                && alias.getExtendedType().isExactly(unit.getFloatType())
                && formal.getType().isExactly(unit.getFloatType()) && !formal.isDefaulted() && !formal.isSequenced()
                && forwarded.getDeclaration() == formal.getModel();
    }
}
