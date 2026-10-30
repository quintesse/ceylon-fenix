package org.eclipse.ceylon.fenix.jvm;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
public record JvmCompileResult(boolean successful, List<Diagnostic> diagnostics, String mainClass, List<Path> artifacts) {
    public JvmCompileResult { diagnostics = List.copyOf(diagnostics); artifacts = List.copyOf(artifacts); }
}
