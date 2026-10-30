package org.eclipse.ceylon.fenix.jvm;
import java.nio.file.Path;
public record JvmCompileOptions(EntryPoint entryPoint, Path outputDirectory) {}
