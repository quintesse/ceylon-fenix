package org.eclipse.ceylon.fenix.interop;
import java.io.IOException;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
public final class DependencyInputException extends IOException {
    private final List<Diagnostic> diagnostics;
    public DependencyInputException(String origin, String reason) {
        super(reason + " in " + origin);
        diagnostics = List.of(new Diagnostic(origin, Diagnostic.Severity.ERROR,
                Diagnostic.Origin.DEPENDENCY, 0, 0, reason, 0));
    }
    public List<Diagnostic> diagnostics() { return diagnostics; }
}
