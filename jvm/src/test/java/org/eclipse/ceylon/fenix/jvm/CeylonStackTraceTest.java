package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class CeylonStackTraceTest {
    @TempDir Path temp;

    @ParameterizedTest(name = "stack traces from library JAR: {0}")
    @ValueSource(booleans = {false, true})
    void nestedCallsReportCeylonLocations(boolean library) throws Exception {
        String text;
        try (var input = getClass().getResourceAsStream("/stack-traces/Crash.ceylon")) {
            text = new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        // A second source with the same basename in another package guards map
        // selection by compilation unit, including anonymous callable classes.
        var sources = List.of(new SourceUnit("src/trace/Crash.ceylon", "trace", text),
                new SourceUnit("src/other/Crash.ceylon", "other", """



                        shared void unrelated() {
                            throw Exception("other");
                        }
                        """));
        Path output = temp.resolve(library ? "library.jar" : "application");
        var result = library
                ? CeylonJvmCompiler.compileLibrary(sources, RuntimeTestInputs.libraryOptions(output))
                : CeylonJvmCompiler.compile(sources, RuntimeTestInputs.options(new EntryPoint("trace", "top"), output));
        assertTrue(result.successful(), result.diagnostics()::toString);
        Path classes = library ? output : output.resolve("classes");
        if (!library) {
            // Compile the published Java again to observe javac's unmodified
            // locations, then compare them with the published Ceylon locations.
            Path original = Files.createDirectory(temp.resolve("javac"));
            List<Path> java;
            try (var files = Files.walk(output.resolve("src"))) {
                java = files.filter(p -> p.toString().endsWith(".java")).toList();
            }
            var diagnostics = new javax.tools.DiagnosticCollector<javax.tools.JavaFileObject>();
            assertTrue(IsolatedJavac.compile(java, original, RuntimeTestInputs.classPath(List.of()),
                    diagnostics, new java.io.StringWriter(), manager -> manager), diagnostics.getDiagnostics()::toString);
            String before = trace(original, "trace.top_");
            assertTrue(before.contains("fail_.java:"), before);
            System.out.println("Before debug rewrite:\n" + before + "After debug rewrite:\n" + trace(classes, "trace.top_"));
        }
        for (String entry : List.of("top", "member", "callable", "helper")) {
            String trace = trace(classes, "trace." + entry + "_");
            assertTrue(trace.contains("trace.fail_.fail(Crash.ceylon:2)"), trace);
            switch (entry) {
                case "top" -> assertTrue(trace.contains("trace.top_.top(Crash.ceylon:5)"), trace);
                case "member" -> {
                    assertTrue(trace.contains("trace.Worker.explode(Crash.ceylon:9)"), trace);
                    assertTrue(trace.contains("trace.member_.member(Crash.ceylon:13)"), trace);
                }
                case "callable" -> {
                    assertTrue(trace.matches("(?s).*trace\\.callable_.*\\.\\$call\\$\\(Crash.ceylon:16\\).*"), trace);
                    assertTrue(trace.contains("trace.callable_.callable(Crash.ceylon:17)"), trace);
                }
                case "helper" -> {
                    // This is a layout check only to ensure we exercised the
                    // extracted-helper regression, rather than a hoisted LetExpr.
                    assertTrue(trace.matches("(?s).*trace\\.helper_\\.\\$fenix\\$let\\$[0-9]+\\(Crash.ceylon:22\\).*"), trace);
                    assertTrue(trace.contains("trace.helper_.helper(Crash.ceylon:21)"), trace);
                }
            }
            assertFalse(trace.contains(".java:"), trace);
        }
        assertTrue(trace(classes, "other.unrelated_").contains("other.unrelated_.unrelated(Crash.ceylon:5)"));
    }

    private String trace(Path application, String main) throws Exception {
        Path log = temp.resolve(main + ".log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-cp", RuntimeTestInputs.classPath(application.toString()), main)
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS));
            String trace = Files.readString(log);
            assertNotEquals(0, process.exitValue(), trace);
            return trace;
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }
}
