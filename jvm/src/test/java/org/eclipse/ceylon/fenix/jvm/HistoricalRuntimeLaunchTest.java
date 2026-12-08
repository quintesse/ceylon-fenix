package org.eclipse.ceylon.fenix.jvm;

import static org.junit.jupiter.api.Assertions.*;

import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HistoricalRuntimeLaunchTest {
    @TempDir Path temp;

    @org.junit.jupiter.api.Test
    void builtRuntimeRejectsChangedEntriesAndRequiresSupport() throws Exception {
        var runtime = RuntimeTestInputs.classPath(List.of());
        var bytes = Files.readAllBytes(runtime.getFirst());
        var candidate = temp.resolve("comparison.jar");
        try (var out = new java.util.jar.JarOutputStream(Files.newOutputStream(candidate));
             var in = new java.util.jar.JarFile(runtime.getFirst().toFile())) {
            for (var entry : in.stream().toList()) {
                out.putNextEntry(new java.util.jar.JarEntry(entry.getName()));
                try (var stream = in.getInputStream(entry)) { stream.transferTo(out); }
                out.closeEntry();
            }
            out.putNextEntry(new java.util.jar.JarEntry("unexpected.txt")); out.write(1); out.closeEntry();
        }
        var dependencies = org.eclipse.ceylon.fenix.interop.PreparedJavaDependencies.prepare(
                new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(runtime.subList(1,3)), List.of());
        String key = "fenix.language.comparison.sha256";
        String previous = System.getProperty(key);
        try {
            System.clearProperty(key);
            assertThrows(org.eclipse.ceylon.fenix.interop.DependencyInputException.class,
                    () -> LanguageRuntime.prepare(candidate, dependencies));
            System.setProperty(key, "0".repeat(64));
            assertThrows(org.eclipse.ceylon.fenix.interop.DependencyInputException.class,
                    () -> LanguageRuntime.prepare(candidate, dependencies));
            System.setProperty(key, LanguageRuntime.digest(Files.readAllBytes(candidate)));
            assertTrue(LanguageRuntime.prepare(candidate, dependencies).owns("ceylon.language.String"));
            var empty = org.eclipse.ceylon.fenix.interop.PreparedJavaDependencies.prepare(
                    org.eclipse.ceylon.fenix.interop.JavaDependencyInputs.empty(), List.of());
            assertThrows(org.eclipse.ceylon.fenix.interop.DependencyInputException.class,
                    () -> LanguageRuntime.prepare(candidate, empty));
        } finally {
            if(previous == null) System.clearProperty(key); else System.setProperty(key,previous);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "runtime argument"})
    void legacyMainRunsOnOnlyTheThreeBuiltJars(String argument) throws Exception {
        var runtime = RuntimeTestInputs.classPath(List.of());
        assertEquals(3, runtime.size());
        assertTrue(LanguageRuntime.verifyBuiltInventory(Files.readAllBytes(runtime.getFirst())));

        var source = temp.resolve("run_.java");
        try (var input = getClass().getResourceAsStream("/runtime-launch/run_.java")) {
            assertNotNull(input);
            Files.copy(input, source);
        }
        var classes = Files.createDirectory(temp.resolve("classes"));
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        var compilerOutput = new StringWriter();
        assertTrue(IsolatedJavac.compile(List.of(source), classes, runtime, diagnostics, compilerOutput,
                manager -> manager), () -> diagnostics.getDiagnostics() + "\n" + compilerOutput);

        // A fresh JVM excludes the frontend/test classpath and any prior runtime initialization.
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-cp", RuntimeTestInputs.classPath(classes.toString()), "runtimeprobe.run_"));
        if (!argument.isEmpty()) command.add(argument);
        var output = temp.resolve("launch.log");
        var process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(output.toFile()).start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS), "Runtime launch timed out");
            var text = Files.readString(output).replace("\r\n", "\n");
            assertEquals(0, process.exitValue(), text);
            assertEquals("Hello, world!\n" + (argument.isEmpty() ? "" : argument + "\n"), text);
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }
}
