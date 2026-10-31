// Experiment-only package access to the existing invocation-local checker seam.
// No production source is changed, copied or shadowed by this class.
package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import java.util.function.Consumer;
import org.eclipse.ceylon.compiler.typechecker.analyzer.ImportVisitor;

public final class SemanticBridge {
    public static TypecheckResult check(List<SourceUnit> sources, Consumer<List<CheckedUnit>> attach) {
        return CeylonTypechecker.check(sources, LanguageBootstrap::load, attach);
    }
    private static final class Inspected extends RuntimeException {}
    // Stop at the proposed gate position; never execute declaration/import phases twice.
    public static void inspectAfterImports(List<SourceUnit> sources, Consumer<List<CheckedUnit>> attach,
                                           Consumer<List<CheckedUnit>> inspect) {
        try {
            check(sources, units -> {
                attach.accept(units);
                SemanticPipeline.declarations(units);
                for (var unit : units)
                    SemanticPipeline.visit(unit.compilationUnit(), new ImportVisitor(null));
                inspect.accept(units);
                throw new Inspected();
            });
            throw new AssertionError("Import inspection was not reached");
        } catch (Inspected expected) { /* CeylonTypechecker finally restores semantic state. */ }
    }
}
