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
    Path home;
    record Run(int exit, String out, String err) {}
    @BeforeEach void stage() throws Exception {
        home = Files.createDirectory(dir.resolve("fresh-home"));
    }
    Run launch(String... args) throws Exception {
        var resolved = new ArrayList<String>();
        for (var arg : args) resolved.add(arg.startsWith("--") ? arg : dir.resolve(arg).toString());
        var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
        int exit = ParseCommand.run(resolved.toArray(String[]::new), new PrintStream(out), new PrintStream(err));
        return new Run(exit, out.toString(), err.toString());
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
