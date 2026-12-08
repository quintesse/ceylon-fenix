package org.eclipse.ceylon.fenix.cli;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Locale;
import org.eclipse.ceylon.fenix.interop.DependencyInputException;

/** Shared one-option/one-local-path policy; canonical I/O belongs to the library. */
final class JavaDependencyOptions {
    static Path path(String value) {
        return path(value, "--java-dependency", "JAR or class-directory");
    }
    static Path path(String value, String option, String kind) {
        if (value.isBlank() || value.contains("*") || value.contains("?") || value.contains(";")
                || value.indexOf(':', value.matches("^[A-Za-z]:.*") ? 2 : 0) >= 0)
            throw new IllegalArgumentException(option + " requires one local " + kind + " path: " + value);
        return Path.of(value);
    }
    static void diagnostics(DependencyInputException exception, PrintStream err) {
        for (var d : exception.diagnostics()) err.printf("%s:%s:%s: %s: %s%n",
                ParseCommand.escape(d.sourceName()), ParseCommand.position(d.line()), ParseCommand.position(d.column()),
                d.severity().name().toLowerCase(Locale.ROOT), ParseCommand.escape(d.message()));
    }
}
