package org.eclipse.ceylon.fenix.cli;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.stream.Collectors;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Class;

/** A modest source-order declaration outline, not a Ceylon signature serializer. */
final class DeclarationReport extends Visitor {
    private final StringBuilder output;
    private final Set<Declaration> seen = Collections.newSetFromMap(new IdentityHashMap<>());
    private int depth = 1;
    private int parameterDepth;

    DeclarationReport(StringBuilder output) { this.output = output; }

    @Override public void handleException(Exception exception, Node node) {
        throw new IllegalStateException("Failed to print declaration report", exception);
    }

    @Override public void visitAny(Node node) {
        if (node instanceof Tree.ParameterDeclaration) {
            parameterDepth++;
            try { super.visitAny(node); } finally { parameterDepth--; }
            return;
        }
        if (node instanceof Tree.Declaration syntax && include(syntax)) {
            var model = syntax.getDeclarationModel();
            output.append("  ".repeat(depth)).append(ParseCommand.escape(signature(syntax, model))).append('\n');
            depth++;
            try { super.visitAny(node); } finally { depth--; }
        } else super.visitAny(node);
    }

    private boolean include(Tree.Declaration syntax) {
        // Only declarations physically represented in this user's AST can become entries.
        // Parameters and type parameters belong to signatures, not standalone outline rows.
        var model = syntax.getDeclarationModel();
        if (syntax instanceof Tree.TypedDeclaration typed && typed.getType() instanceof Tree.SyntheticVariable) return false;
        if (syntax.getIdentifier() == null || syntax.getIdentifier().getToken() == null) return false;
        if (model == null) return parameterDepth == 0
                && ((syntax instanceof Tree.TypedDeclaration && !(syntax instanceof Tree.AttributeSetterDefinition))
                    || syntax instanceof Tree.AnyClass || syntax instanceof Tree.AnyInterface || syntax instanceof Tree.TypeAliasDeclaration);
        return model.getName() != null && !model.isAnonymous() && !model.isParameter()
                && (model instanceof Value || model instanceof Function || model instanceof Class
                    || model instanceof Interface || model instanceof TypeAlias)
                && seen.add(model);
    }

    private static String signature(Tree.Declaration syntax, Declaration model) {
        if (model == null) return syntax.getIdentifier().getText() + " : <unavailable> [model unavailable]"
                + (syntax instanceof Tree.TypedDeclaration typed && typed.getType() instanceof Tree.LocalModifier
                    ? " [inference unavailable]" : "");
        String name = model.getName() + generics(model);
        String result;
        Type inferredType = null;
        if (model instanceof Function function) {
            result = name + parameters(function) + " → " + (function.isDeclaredVoid() ? "void" : type(function.getType()));
            inferredType = function.getType();
        } else if (model instanceof Value value) {
            result = name + " : " + type(value.getType());
            inferredType = value.getType();
        } else if (model instanceof TypeAlias alias) {
            result = "alias " + name + " => " + type(alias.getExtendedType());
        } else if (model instanceof Class clazz) {
            result = "class " + name + parameters(clazz);
            if (clazz.isAlias()) result += " => " + type(clazz.getExtendedType());
        } else if (model instanceof Interface iface) {
            result = "interface " + name;
            if (iface.isAlias()) result += " => " + type(iface.getExtendedType());
        } else throw new IllegalStateException("Unexpected declaration model " + model);
        if (syntax instanceof Tree.TypedDeclaration typed && typed.getType() instanceof Tree.LocalModifier)
            result += inferredType == null || inferredType.containsUnknowns() ? " [inference unavailable]" : " [inferred]";
        return result;
    }

    private static String generics(Declaration declaration) {
        var types = declaration.getTypeParameters();
        if (types.isEmpty()) return "";
        return types.stream().map(parameter -> (parameter.isCovariant() ? "out " : parameter.isContravariant() ? "in " : "")
                + parameter.getName() + (parameter.isDefaulted() ? " = " + type(parameter.getDefaultTypeArgument()) : ""))
                .collect(Collectors.joining(", ", "<", ">"));
    }

    private static String parameters(Functional function) {
        return function.getParameterLists().stream().map(list -> list.getParameters().stream()
                .map(DeclarationReport::parameter).collect(Collectors.joining(", ", "(", ")")))
                .collect(Collectors.joining());
    }

    private static String parameter(Parameter parameter) {
        var model = parameter.getModel();
        String result = (parameter.isDeclaredVoid() ? "void" : type(parameter.getType())) + " "
                + (parameter.getName() == null ? "<unnamed>" : parameter.getName());
        if (model instanceof Function function) result += generics(function) + parameters(function);
        if (parameter.isSequenced()) result += parameter.isAtLeastOne() ? "+" : "*";
        if (parameter.isDefaulted()) result += " = ...";
        return result;
    }

    private static String type(Type type) {
        if (type == null) return "<unavailable>";
        if (type.isUnknown()) return "<unknown>";
        // asString uses the existing TypePrinter, including generic/tuple/callable abbreviations.
        return type.asString() + (type.containsUnknowns() ? " [contains unknown types]" : "");
    }
}
