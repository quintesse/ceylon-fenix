package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ParseCommandTest {
    @TempDir Path dir;
    Path lib, script, home;
    record Run(int exit, String out, String err) {}
    @BeforeEach void stageIndependentDistribution() throws Exception {
        lib = Files.createDirectory(dir.resolve("lib"));
        home = Files.createDirectory(dir.resolve("fresh-home"));
        try (var jars = Files.list(Path.of(System.getProperty("parser.lib")))) {
            for (Path jar : jars.toList()) Files.copy(jar, lib.resolve(jar.getFileName()));
        }
        script = Files.copy(Path.of(System.getProperty("parser.script")), dir.resolve("parse.java"));
        try (var inventory = Files.list(lib)) {
        assertEquals(Set.of("cli-0.1.0.jar", "jvm-0.1.0.jar", "typechecker-0.1.0.jar", "model-0.1.0.jar", "antlr-runtime-3.5.2.jar", "org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar"),
                inventory.map(p -> p.getFileName().toString()).collect(java.util.stream.Collectors.toSet()));
        }
    }
    Run sourceLaunch(String... args) throws Exception {
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Duser.home=" + home, "--class-path", lib + "/*", script.toString()));
        command.addAll(List.of(args));
        Path stdout = dir.resolve("stdout"), stderr = dir.resolve("stderr");
        var builder = new ProcessBuilder(command).directory(dir.toFile())
                .redirectOutput(stdout.toFile()).redirectError(stderr.toFile());
        builder.environment().put("HOME", home.toString());
        builder.environment().put("USERPROFILE", home.toString());
        builder.environment().remove("CLASSPATH");
        builder.environment().remove("JAVA_TOOL_OPTIONS");
        builder.environment().remove("JDK_JAVA_OPTIONS");
        var process = builder.start();
        if (!process.waitFor(Long.getLong("fenix.test.sourceLauncherTimeoutSeconds", 30L), TimeUnit.SECONDS)) { process.destroyForcibly(); fail("Source-launch command timed out"); }
        return new Run(process.exitValue(), Files.readString(stdout), Files.readString(stderr));
    }
    Run launch(String... args) throws Exception {
        var resolved = new ArrayList<String>();
        for (var arg : args) resolved.add(arg.startsWith("--") ? arg : dir.resolve(arg).toString());
        var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
        int exit = ParseCommand.run(resolved.toArray(String[]::new), new PrintStream(out), new PrintStream(err));
        return new Run(exit, out.toString(), err.toString());
    }
    @Test void isolatedSourceLauncherPreservesStatusStreamsAndLocations() throws Exception {
        var valid = sourceLaunch(fixture("import absent.pkg { Thing } shared void run(){missing();}").toString());
        assertEquals(0, valid.exit, valid.err); assertEquals("", valid.err);
        assertTrue(valid.out.contains("syntax only"));
        var invalid = sourceLaunch(fixture("shared void run( {").toString());
        assertEquals(1, invalid.exit); assertEquals("", invalid.out);
        assertTrue(invalid.err.matches("(?s).*input\\.ceylon:1:[1-9][0-9]*: error:.*"), invalid.err);
        assertEquals(2, sourceLaunch("missing.ceylon").exit);
        assertFalse(Files.exists(home.resolve(".ceylon")));
    }
    Path fixture(String source) throws Exception {
        return Files.writeString(dir.resolve("input.ceylon"), source, StandardCharsets.UTF_8);
    }
    @Test void commandAcceptsValidUnresolvedUnicodeAndWarnings() throws Exception {
        for (String source : List.of("shared void run() { print(\"Hello\"); }", "",
                "import missing.pkg { Thing } shared void café() { nonexistent(\"世界\"); }",
                "module demo \"1.0\" { import absent \"2.0\"; }",
                "shared void run() { print(\"Hello \\{name}\"); }")) {
            var r = launch(fixture(source).toString());
            assertEquals(0, r.exit, r.err); assertTrue(r.out.contains("syntax only")); assertEquals("", r.err);
        }
        var warning = launch(fixture("shared void run() { value [a,b] = [1,2]; }").toString());
        assertEquals(0, warning.exit, warning.err); assertTrue(warning.err.contains(": warning: ")); assertFalse(warning.out.isEmpty());
        assertFalse(Files.exists(home.resolve(".ceylon")));
    }
    @Test void commandRejectsSyntaxAndLexerFailures() throws Exception {
        for (String source : List.of("shared void run( { }", "shared void run() { print(1) }",
                "shared void run() {} }", "shared void run() { print(\"unterminated); }",
                "\u0001shared void run() {}", "shared void run() { print(\"Hello \\{name\u0001}\"); }")) {
            var r = launch(fixture(source).toString());
            assertEquals(1, r.exit, r.err); assertEquals("", r.out); assertTrue(r.err.contains(": error: "));
            assertFalse(r.err.contains("\u0001"));
        }
    }
    @Test void commandUsageAndInputContract() throws Exception {
        assertEquals(0, launch("--help").exit);
        assertTrue(launch("--help").out.contains("Usage:"));
        assertEquals(2, launch().exit);
        assertEquals(2, launch("a", "b").exit);
        assertEquals(2, launch(dir.resolve("missing.ceylon").toString()).exit);
        // A directory is a portable unreadable-as-source fixture, even under an elevated test user.
        var unreadable = launch(dir.toString());
        assertEquals(2, unreadable.exit); assertTrue(unreadable.err.contains("Cannot read input"));
        var malformed = Files.write(dir.resolve("invalid-utf8"), new byte[] {(byte)0xc3, 0x28});
        assertEquals(2, launch(malformed.toString()).exit);
    }
    @Test void astShowsDeclarationAndExpressionStructure() throws Exception {
        var r = launch("--ast", fixture("shared void run() { print(1 + 2); }").toString());
        assertEquals(0, r.exit, r.err);
        assertEquals("", r.err);
        assertTrue(r.out.contains("[CompilationUnit]"), r.out);
        assertTrue(r.out.contains("[MethodDefinition]"), r.out);
        assertTrue(r.out.contains("run [Identifier]"), r.out);
        assertTrue(r.out.contains("[Block]"), r.out);
        assertTrue(r.out.contains("[InvocationExpression]"), r.out);
        assertTrue(r.out.contains("print [Identifier]"), r.out);
        assertTrue(r.out.contains("[SumOp]"), r.out);
        assertTrue(r.out.contains("1 [NaturalLiteral]"), r.out);
        assertTrue(r.out.contains("2 [NaturalLiteral]"), r.out);
        assertTrue(r.out.contains("|  |  "), r.out);
    }
    @Test void astPreservesRecoveryWarningsAndUsageContract() throws Exception {
        var recovered = launch("--ast", fixture("shared void run() { print(1) }").toString());
        assertEquals(1, recovered.exit, recovered.err);
        assertTrue(recovered.out.contains("[MethodDefinition]"), recovered.out);
        assertTrue(recovered.out.contains("[InvocationExpression]"), recovered.out);
        assertFalse(recovered.out.contains("successfully"));
        assertFalse(recovered.out.contains("incorrect syntax"));
        assertTrue(recovered.err.contains(": error: "));
        var warning = launch("--ast", fixture("shared void run() { value [a,b] = [1,2]; }").toString());
        assertEquals(0, warning.exit, warning.err);
        assertTrue(warning.out.contains("[CompilationUnit]"));
        assertFalse(warning.out.contains("[!]"));
        assertFalse(warning.out.contains("[X]"));
        assertTrue(warning.err.contains(": warning: "));
        assertTrue(launch("--help").out.contains("--ast"));
        assertEquals(2, launch("--ast").exit);
        assertEquals(2, launch("--ast", "--ast").exit);
        var missing = launch("--ast", dir.resolve("missing.ceylon").toString());
        assertEquals(2, missing.exit);
        assertEquals("", missing.out);
    }
    @Test void commandRecoversTruncatedPatternWithAndWithoutAst() throws Exception {
        var input = fixture("shared void run() { value [a,");
        var ordinary = launch(input.toString());
        assertEquals(1, ordinary.exit, ordinary.err);
        assertEquals("", ordinary.out);
        assertTrue(ordinary.err.contains(": error: "));
        var ast = launch("--ast", input.toString());
        assertEquals(1, ast.exit, ast.err);
        assertTrue(ast.out.contains("[CompilationUnit]"), ast.out);
        assertTrue(ast.out.contains("[MethodDefinition]"), ast.out);
        assertTrue(ast.err.contains(": error: "));
        assertFalse(ast.out.contains("successfully"));
        assertFalse(ast.out.contains("[X]"));
    }
    @Test void commandReportsUnexpectedImplementationFailuresSeparately() throws Exception {
        var bytes = new ByteArrayOutputStream();
        var broken = new PrintStream(OutputStream.nullOutputStream()) {
            @Override public void println(String message) { throw new IllegalStateException("test output failure"); }
        };
        int status = ParseCommand.run(new String[] {fixture("").toString()}, broken, new PrintStream(bytes));
        assertEquals(3, status);
        assertTrue(bytes.toString().contains("Internal parser failure"));
        assertTrue(bytes.toString().contains("IllegalStateException"));
    }
    @Test void commandRejectsInvalidPathWithoutCrashing() {
        var bytes = new ByteArrayOutputStream();
        assertEquals(2, ParseCommand.run(new String[] {"bad\u0000path"}, System.out, new PrintStream(bytes)));
        assertFalse(bytes.toString().contains("\u0000"));
        assertTrue(bytes.toString().contains("\\u0000"));
    }
}
