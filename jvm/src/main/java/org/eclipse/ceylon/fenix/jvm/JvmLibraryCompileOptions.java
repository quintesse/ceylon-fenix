package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.Path;
import java.util.Objects;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;

/** Options for an entryless, standalone source JAR. */
public record JvmLibraryCompileOptions(Path outputJar, JavaDependencyInputs javaDependencies, Path languageRuntime) {
    public JvmLibraryCompileOptions { Objects.requireNonNull(javaDependencies); }
    public JvmLibraryCompileOptions(Path outputJar, JavaDependencyInputs javaDependencies) {
        this(outputJar, javaDependencies, null);
    }
    public JvmLibraryCompileOptions(Path outputJar) { this(outputJar, JavaDependencyInputs.empty(), null); }
}
