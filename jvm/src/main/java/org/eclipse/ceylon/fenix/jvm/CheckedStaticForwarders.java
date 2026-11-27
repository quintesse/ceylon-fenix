package org.eclipse.ceylon.fenix.jvm;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.TypecheckResult;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;

/** Erased JVM calls allocated from an explicitly admitted, checked static slot. */
final class CheckedStaticForwarders {
    record Forwarder(String name, String packageName, String source, Tree.MethodDeclaration syntax,
                     String bound, CheckedOrderingRuntimeProduct.Slot target, List<Integer> arguments) {
        String owner() { return (packageName.isEmpty() ? "" : packageName + ".") + SourceLibrarySymbols.ownerName(name, false); }

        String declarations() {
            return "owner\t" + owner() + "\tFUNCTION\tshared\n"
                    + "type-parameter\t" + owner() + "\t0\t" + syntax.getDeclarationModel().getTypeParameters().getFirst().getName()
                    + "\tinvariant\t" + bound + "\n"
                    + "static-call\t" + owner() + "\t" + name + "\t" + target.descriptor() + "\t" + target.symbol() + "\n";
        }

        JavaEmitter.Output emit() {
            var binary = SourceLibrarySymbols.ownerName(name, false);
            var out = new StringBuilder();
            if (!packageName.isEmpty()) out.append("package ").append(packageName).append(";\n");
            out.append("public final class ").append(binary).append(" {\n")
                    .append("    private ").append(binary).append("() {}\n")
                    .append("    public static <T extends ").append(bound).append("<T>> T ").append(name)
                    .append("(T first, T second) {\n")
                    .append("        return ").append(target.symbol()).append('(')
                    .append(arguments.getFirst() == 0 ? "first" : "second").append(", ")
                    .append(arguments.getLast() == 0 ? "first" : "second").append(");\n")
                    .append("    }\n}\n");
            var token = syntax.getSpecifierExpression().getExpression().getTerm().getToken();
            return new JavaEmitter.Output(out.toString(), (packageName.isEmpty() ? 4 : 5) + "\t" + source
                    + "\t" + token.getLine() + "\t" + (token.getCharPositionInLine() + 1) + "\n",
                    Set.of(bound, target.owner()));
        }
    }

    static Map<Tree.Declaration, Forwarder> select(TypecheckResult checked, LanguageRuntime runtime) {
        var selected = new LinkedHashMap<Tree.Declaration, Forwarder>();
        if (runtime == null || !runtime.hasCheckedOrdering() && !runtime.hasCheckedNumeric()) return selected;
        var bindings = new CheckedStaticBindings(runtime);
        for (var unit : checked.units()) for (var declaration : unit.compilationUnit().getDeclarations()) {
            if (!(declaration instanceof Tree.MethodDeclaration method)) continue;
            var model = method.getDeclarationModel();
            if (!model.isShared() || model.isNative() || method.getSpecifierExpression() == null
                    || method.getAnnotationList() != null && (method.getAnnotationList().getAnonymousAnnotation() != null
                            || method.getAnnotationList().getAnnotations().stream().anyMatch(annotation ->
                                !(annotation.getPrimary() instanceof Tree.BaseMemberExpression member)
                                        || member.getDeclaration() != method.getUnit().getLanguageModuleDeclaration("shared"))))
                continue;
            if (!(method.getSpecifierExpression().getExpression().getTerm() instanceof Tree.InvocationExpression call)
                    || !(call.getPrimary() instanceof Tree.BaseMemberExpression primary)
                    || !(primary.getDeclaration() instanceof Function target)
                    || call.getPositionalArgumentList() == null || call.getNamedArgumentList() != null)
                continue;
            var bound = recursiveBound(target);
            if (bound == null || variable(target, bound) == null) continue;
            var binding = bindings.resolve(target, bound);
            if (binding == null) continue;
            var variable = variable(model, bound);
            if (variable == null || call.getTypeModel().getDeclaration() != variable
                    || primary.getTarget().getTypeArgumentList().size() != 1
                    || primary.getTarget().getTypeArgumentList().getFirst().getDeclaration() != variable)
                continue;
            var parameters = model.getFirstParameterList().getParameters();
            var arguments = new ArrayList<Integer>();
            for (var supplied : call.getPositionalArgumentList().getPositionalArguments()) {
                if (!(supplied instanceof Tree.ListedArgument positional)
                        || !(positional.getExpression().getTerm() instanceof Tree.BaseMemberExpression read)) break;
                var referenced = read.getDeclaration();
                if (referenced != parameters.getFirst().getModel() && referenced != parameters.getLast().getModel()) break;
                arguments.add(referenced == parameters.getFirst().getModel() ? 0 : 1);
            }
            if (arguments.size() == 2 && call.getPositionalArgumentList().getPositionalArguments().size() == 2)
                selected.put(method, new Forwarder(model.getName(), unit.packageName(), unit.sourceName(), method,
                        bound.getQualifiedNameString().replace("::", "."), binding.slot(), List.copyOf(arguments)));
        }
        return selected;
    }

    static Declaration recursiveBound(Function method) {
        if (method.getTypeParameters().size() != 1) return null;
        var bounds = method.getTypeParameters().getFirst().getSatisfiedTypes();
        return bounds.size() == 1 ? bounds.getFirst().getDeclaration() : null;
    }

    private static TypeParameter variable(Function method, Declaration bound) {
        if (method.getTypeParameters().size() != 1 || method.getParameterLists().size() != 1) return null;
        var variable = method.getTypeParameters().getFirst();
        var parameters = method.getFirstParameterList().getParameters();
        if (variable.isDefaulted() || variable.isTypeConstructor() || variable.isCovariant()
                || variable.isContravariant() || variable.getSatisfiedTypes().size() != 1
                || variable.getCaseTypes() != null && !variable.getCaseTypes().isEmpty()
                || method.getType().getDeclaration() != variable || parameters.size() != 2
                || parameters.stream().anyMatch(p -> p.isDefaulted() || p.isSequenced() || p.getType().getDeclaration() != variable))
            return null;
        var constraint = variable.getSatisfiedTypes().getFirst();
        return constraint.getDeclaration() == bound && constraint.getTypeArgumentList().size() == 1
                && constraint.getVarianceOverrides().isEmpty()
                && constraint.getTypeArgumentList().getFirst().getDeclaration() == variable ? variable : null;
    }
}
