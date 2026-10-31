package org.eclipse.ceylon.fenix.interop;

import java.nio.file.Path;
import java.util.List;

/** Explicit local binary roots. Construction performs no I/O. */
public record JavaDependencyInputs(List<Path> classPath) {
    public JavaDependencyInputs { classPath = List.copyOf(classPath); }
    public static JavaDependencyInputs empty() { return new JavaDependencyInputs(List.of()); }
}
