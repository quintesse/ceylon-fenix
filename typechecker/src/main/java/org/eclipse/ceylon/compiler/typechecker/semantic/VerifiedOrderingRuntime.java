package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Package;

/** Complete ordering units from the single verified language model. */
public record VerifiedOrderingRuntime(VerifiedComparableUnit comparable, VerifiedComparisonUnit comparison,
        VerifiedCharacterRuntime ordinalProtocols, List<VerifiedLanguageFunction> extrema,
        List<VerifiedLanguageSourceSet.UnitResult> units) {
    private static final List<String> ROOTS = List.of("Comparable", "Comparison", "Ordinal", "Enumerable", "smallest", "largest");

    static Set<Declaration> roots(Package language) {
        Set<Declaration> identities = Collections.newSetFromMap(new IdentityHashMap<>());
        for (var root : ROOTS) identities.add(Objects.requireNonNull(language.getDirectMember(root, null, false), root));
        return identities;
    }

    public static VerifiedOrderingRuntime from(VerifiedLanguageSourceSet.Result source) {
        if (!source.successful()) throw new IllegalArgumentException("Ordering requires a verified language source set");
        var module = source.units().getFirst().unit().compilationUnit().getUnit().getPackage().getModule();
        var language = module.getPackage("ceylon.language");
        Map<Declaration, Tree.Declaration> declarations = new IdentityHashMap<>();
        Map<Declaration, VerifiedLanguageSourceSet.UnitResult> units = new IdentityHashMap<>();
        for (var unit : source.units()) for (var syntax : unit.unit().compilationUnit().getDeclarations()) {
            var model = syntax.getDeclarationModel();
            if (declarations.put(model, syntax) != null)
                throw new IllegalStateException("Duplicate checked owner " + model.getQualifiedNameString());
            units.put(model, unit);
        }
        var roots = ROOTS.stream().map(name -> language.getDirectMember(name, null, false)).toList();
        var selected = roots.stream().map(root -> Objects.requireNonNull(units.get(root))).toList();
        if (new HashSet<>(selected).size() != ROOTS.size()) throw new IllegalStateException("Incomplete ordering source family");
        var comparable = VerifiedComparableUnit.verified(selected.get(0).unit(), module);
        var comparison = VerifiedComparisonUnit.verified(selected.get(1).unit(), module);
        var characterModel = language.getDirectMember("Character", null, false);
        var ordinal = (Tree.InterfaceDefinition) declarations.get(roots.get(2));
        var enumerable = (Tree.InterfaceDefinition) declarations.get(roots.get(3));
        var ordinalProtocols = VerifiedCharacterRuntime.verify((Tree.ClassDefinition) declarations.get(characterModel), ordinal, enumerable);
        var extrema = roots.subList(4, 6).stream().map(root -> {
            var descriptor = VerifiedLanguageFunction.DESCRIPTORS.stream().filter(d -> d.name().equals(root.getName())).findFirst().orElseThrow();
            return VerifiedLanguageFunction.verified(descriptor, units.get(root).unit(), module);
        }).toList();
        return new VerifiedOrderingRuntime(comparable, comparison, ordinalProtocols, extrema, selected);
    }
}
