package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;

/** Experiment in the frontend package to observe the existing invocation-local test seam. */
public final class BootstrapProbe {
    public record Snapshot(TypecheckResult user, List<CheckedUnit> selected) {}

    public static Snapshot inspect(SourceUnit user, List<String> names) {
        var model = LanguageBootstrap.load();
        var checked = CeylonTypechecker.check(List.of(user), () -> model, units -> {});
        if (!checked.successful()) throw new AssertionError(checked.diagnostics());
        var root = checked.units().getFirst().compilationUnit();
        var selected = names.stream().map(name -> {
            var path = LanguageBootstrap.ROOT + "ceylon/language/" + name + ".ceylon";
            var unit = model.units().stream().filter(u -> u.sourceName().equals(path)).findFirst().orElseThrow();
            var declarations = unit.compilationUnit().getDeclarations();
            if (declarations.size() != 1) throw new AssertionError(path);
            var method = (Tree.MethodDeclaration) declarations.getFirst();
            var declaration = method.getDeclarationModel();
            if (declaration != root.getUnit().getLanguageModuleDeclaration(name)) throw new AssertionError(name);
            int[] calls = {0};
            root.visit(new Visitor() {
                @Override public void visit(Tree.InvocationExpression call) {
                    if (call.getPrimary() instanceof Tree.BaseMemberExpression expression
                            && expression.getDeclaration() == declaration) calls[0]++;
                    super.visit(call);
                }
            });
            if (calls[0] == 0 || checked.units().contains(unit)) throw new AssertionError(name);
            var term = method.getSpecifierExpression().getExpression().getTerm();
            System.out.printf("ID %s %s %s %s calls=%d returned=%d bootstrap=%d%n",
                    declaration.getQualifiedNameString(), path, term.getNodeType(), term.getLocation(),
                    calls[0], checked.units().size(), model.units().size());
            return unit;
        }).toList();
        return new Snapshot(checked, selected);
    }
}
