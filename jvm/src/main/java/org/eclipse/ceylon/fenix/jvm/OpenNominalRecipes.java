package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedDeclarationGraph;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;

/** The inheritance and parameter closure used by the selected open producers. */
final class OpenNominalRecipes {
    static final String PATH = "META-INF/ceylon-fenix/runtime-open-hierarchy.tsv";
    private static final List<String> ROOTS = List.of("Anything", "Object", "Character", "Singleton", "Iterator", "Sequence");

    private final ArrayDeque<TypeDeclaration> pending = new ArrayDeque<>();
    private final Map<String, TypeDeclaration> owners = new TreeMap<>();
    private final Map<String, String> rows = new TreeMap<>();

    static TypeDeclaration checked(CheckedDeclarationGraph graph, String name) {
        return graph.sites().stream().map(CheckedDeclarationGraph.Site::declaration)
                .filter(model -> model instanceof TypeDeclaration && model.getQualifiedNameString().equals("ceylon.language::" + name))
                .map(TypeDeclaration.class::cast).findFirst().orElseThrow();
    }

    static String build(CheckedDeclarationGraph graph, Map<String, String> digests) {
        var recipes = new OpenNominalRecipes();
        for (var root : ROOTS) recipes.pending.add(checked(graph, root));
        while (!recipes.pending.isEmpty()) recipes.record(recipes.pending.removeFirst(), digests);
        return "kind\towner\tverified-shape\n" + String.join("", recipes.rows.values());
    }

    private void record(TypeDeclaration owner, Map<String, String> digests) {
        var name = owner.getName();
        var previous = owners.putIfAbsent(name, owner);
        if (previous == owner) return;
        if (previous != null || !owner.getQualifiedNameString().equals("ceylon.language::" + name)
                || !owner.isToplevel() || !(owner instanceof org.eclipse.ceylon.model.typechecker.model.Class
                    || owner instanceof org.eclipse.ceylon.model.typechecker.model.Interface))
            throw new IllegalStateException("Unexpected checked open hierarchy owner " + owner);
        var source = "language/src/ceylon/language/" + owner.getUnit().getFilename();
        rows.put(name, String.join("\t", "type", name, owner instanceof org.eclipse.ceylon.model.typechecker.model.Class ? "class" : "interface",
                source, Objects.requireNonNull(digests.get(source), source), Boolean.toString(owner.isShared()),
                Boolean.toString(owner.isAbstract()), Boolean.toString(owner.isFinal()),
                type(owner, owner.getExtendedType()), list(owner, owner.getSatisfiedTypes())) + "\n");
        var parameters = owner.getTypeParameters();
        for (int i = 0; i < parameters.size(); i++) {
            var parameter = parameters.get(i);
            if (parameter.getDeclaration() != owner || parameter.getContainer() != owner || parameter.getUnit() != owner.getUnit())
                throw new IllegalStateException("Unexpected checked type parameter " + parameter);
            rows.put(name + "/" + i, String.join("\t", "parameter", name, Integer.toString(i), parameter.getName(),
                    parameter.isCovariant() ? "out" : parameter.isContravariant() ? "in" : "invariant",
                    type(owner, parameter.getExtendedType()), type(owner, parameter.getDefaultTypeArgument()),
                    list(owner, parameter.getSatisfiedTypes()), list(owner, parameter.getCaseTypes())) + "\n");
        }
    }

    private String list(TypeDeclaration owner, List<Type> types) {
        return types == null || types.isEmpty() ? "-" : String.join(";", types.stream().map(type -> type(owner, type)).toList());
    }

    private String type(TypeDeclaration owner, Type value) {
        if (value == null) return "-";
        var type = value.resolveAliases();
        if (type.isNothing()) return "#";
        var declaration = type.getDeclaration();
        if (declaration instanceof TypeParameter parameter) {
            for (int index = 0; index < owner.getTypeParameters().size(); index++)
                if (owner.getTypeParameters().get(index) == parameter) return "@" + index;
            throw new IllegalStateException("Foreign parameter in checked hierarchy " + parameter);
        }
        if (type.getQualifyingType() != null || type.isUnion() || type.isIntersection())
            throw new IllegalStateException("Unexpected checked ancestor application " + type);
        pending.add(declaration);
        var formals = declaration.getTypeParameters();
        if (formals.isEmpty()) return declaration.getName();
        var arguments = type.getTypeArguments();
        var variances = type.getVarianceOverrides();
        var encoded = new java.util.ArrayList<String>();
        for (var formal : formals) {
            var variance = variances.get(formal);
            encoded.add((variance == null ? "" : variance == org.eclipse.ceylon.model.typechecker.model.SiteVariance.OUT ? "+" : "-")
                    + type(owner, Objects.requireNonNull(arguments.get(formal), formal.getName())));
        }
        return declaration.getName() + "(" + String.join(",", encoded) + ")";
    }
}
