package org.eclipse.ceylon.fenix.interop;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Explicit local binary roots. Construction performs no I/O. */
public record JavaDependencyInputs(List<Path> classPath, Map<Path, ModuleIdentity> modules) {
    /** Caller-supplied identity for an ordinary Java input; never a resolution request. */
    public record ModuleIdentity(String name, String version) {
        public ModuleIdentity {
            Objects.requireNonNull(name); Objects.requireNonNull(version);
            if (name.isBlank() || version.isBlank()) throw new IllegalArgumentException("Empty Java module identity");
        }
    }
    public JavaDependencyInputs {
        classPath = List.copyOf(classPath); modules = Map.copyOf(modules);
        if (!classPath.containsAll(modules.keySet())) throw new IllegalArgumentException("Module identity requires an explicit classpath input");
    }
    public JavaDependencyInputs(List<Path> classPath) { this(classPath, Map.of()); }
    public static JavaDependencyInputs empty() { return new JavaDependencyInputs(List.of()); }
}
