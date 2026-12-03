package org.eclipse.ceylon.fenix.jvm;
import java.nio.file.Path;
import java.util.Objects;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
public record JvmCompileOptions(EntryPoint entryPoint, Path outputDirectory, JavaDependencyInputs javaDependencies,
                                Path languageRuntime) {
    public JvmCompileOptions { Objects.requireNonNull(javaDependencies); }
    public JvmCompileOptions(EntryPoint entryPoint, Path outputDirectory, JavaDependencyInputs javaDependencies) {
        this(entryPoint, outputDirectory, javaDependencies, null);
    }
    public JvmCompileOptions(EntryPoint entryPoint, Path outputDirectory) {
        this(entryPoint, outputDirectory, JavaDependencyInputs.empty());
    }
}
