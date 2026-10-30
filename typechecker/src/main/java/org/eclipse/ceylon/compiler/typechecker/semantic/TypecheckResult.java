package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;

/** Lists are snapshots; contained ASTs/models remain mutable and invocation-owned. */
public record TypecheckResult(List<CheckedUnit> units, List<Diagnostic> diagnostics, boolean analysisCompleted) {
    public TypecheckResult { units = List.copyOf(units); diagnostics = List.copyOf(diagnostics); }
    public boolean successful() {
        return analysisCompleted && diagnostics.stream().noneMatch(d -> d.severity() == Diagnostic.Severity.ERROR);
    }
}
