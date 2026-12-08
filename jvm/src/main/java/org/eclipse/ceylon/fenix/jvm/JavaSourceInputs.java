package org.eclipse.ceylon.fenix.jvm;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** Explicit handwritten Java units participating in the Ceylon source batch. */
public record JavaSourceInputs(List<Path> sources, Charset encoding) {
    public JavaSourceInputs { sources = List.copyOf(sources); Objects.requireNonNull(encoding); }
    public JavaSourceInputs(List<Path> sources) { this(sources, StandardCharsets.UTF_8); }
    public static JavaSourceInputs empty() { return new JavaSourceInputs(List.of()); }
}
