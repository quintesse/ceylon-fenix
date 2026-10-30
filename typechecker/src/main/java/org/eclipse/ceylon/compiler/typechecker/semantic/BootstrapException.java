package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;

/** Broken compiler resources or bootstrap analysis, never a user source error. */
public final class BootstrapException extends IllegalStateException {
    private final List<Diagnostic> diagnostics;
    BootstrapException(String message, Throwable cause, List<Diagnostic> diagnostics) {
        super(message + (diagnostics.isEmpty() ? "" : ": " + diagnostics), cause);
        this.diagnostics = List.copyOf(diagnostics);
    }
    public List<Diagnostic> diagnostics() { return diagnostics; }
}
