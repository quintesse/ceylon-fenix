package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LocalGetterSetterTest {
    @TempDir Path temp;

    @Test void originalLocalMetamodelChecksUseOnlyTheJavaExpressibleLink() throws Exception {
        var original = Path.of("src/test/resources/language-suite/test/metamodel/Locals.ceylon");
        var library = temp.resolve("locals.jar");
        var result = CeylonJvmCompiler.compileLibrary(List.of(
                new SourceUnit("locals.ceylon", "metamodel", Files.readString(original)),
                new SourceUnit("run.ceylon", "metamodel", "shared void run() { locals(); print(\"linked\"); }")),
                RuntimeTestInputs.libraryOptions(library));
        assertTrue(result.successful(), result.diagnostics().toString());
        var inputs = new ArrayList<Path>();
        inputs.add(Path.of(LanguageSuiteInvocation.class.getProtectionDomain().getCodeSource().getLocation().toURI()));
        inputs.add(library);
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin/java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-ea",
                "-Dfenix.suite.language=" + RuntimeTestInputs.language(), "-Dfenix.suite.application=" + library,
                "-Dfenix.suite.group=default", "-cp", RuntimeTestInputs.classPath(
                        String.join(java.io.File.pathSeparator, inputs.stream().map(Path::toString).toList())),
                LanguageSuiteInvocation.class.getName(), "metamodel.run"));
        var log = temp.resolve("run.log");
        var process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(45, TimeUnit.SECONDS));
            assertEquals(0, process.exitValue(), Files.readString(log));
            assertEquals("linked\n", Files.readString(log).replace("\r\n", "\n"));
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }
}
