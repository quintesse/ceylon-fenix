package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import java.util.Objects;
import org.eclipse.ceylon.fenix.interop.JavaBindings;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;

/** Lists are snapshots; contained ASTs/models remain mutable and invocation-owned. */
public record TypecheckResult(List<CheckedUnit> units, List<Diagnostic> diagnostics, boolean analysisCompleted, JavaBindings javaBindings) {
    public TypecheckResult(List<CheckedUnit> units, List<Diagnostic> diagnostics, boolean analysisCompleted) {
        this(units, diagnostics, analysisCompleted, JavaBindings.empty());
    }
    public TypecheckResult { Objects.requireNonNull(javaBindings); units = List.copyOf(units); diagnostics = List.copyOf(diagnostics); }
    public boolean successful() {
        return analysisCompleted && diagnostics.stream().noneMatch(d -> d.severity() == Diagnostic.Severity.ERROR);
    }
}
