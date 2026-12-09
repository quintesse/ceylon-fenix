package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.jar.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class TypecheckCommandTest {
    @TempDir Path dir;
    Path lib, home;
    record Run(int exit, String out, String err) {}
    @BeforeEach void stage() throws Exception {
        lib = Files.createDirectory(dir.resolve("lib"));
        home = Files.createDirectory(dir.resolve("home"));
        try (var jars = Files.list(Path.of(System.getProperty("parser.lib")))) {
            for (var jar : jars.toList()) Files.copy(jar, lib.resolve(jar.getFileName()));
        }
    }
    Run launch(String... args) throws Exception {
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-Duser.home=" + home, "--class-path",
                Path.of(TypecheckTestInvocation.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                        + File.pathSeparator + lib + "/*", TypecheckTestInvocation.class.getName()));
        command.addAll(List.of(args));
        var stdout = dir.resolve("stdout"); var stderr = dir.resolve("stderr");
        var builder = new ProcessBuilder(command).directory(dir.toFile()).redirectOutput(stdout.toFile()).redirectError(stderr.toFile());
        builder.environment().put("HOME", home.toString()); builder.environment().put("USERPROFILE", home.toString());
        for (var key : List.of("CLASSPATH", "JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS", "_JAVA_OPTIONS")) builder.environment().remove(key);
        var process = builder.start();
        if (!process.waitFor(Long.getLong("fenix.test.processTimeoutSeconds", 45L), TimeUnit.SECONDS)) { process.destroyForcibly(); fail("Typechecker fixture timed out"); }
        return new Run(process.exitValue(), Files.readString(stdout), Files.readString(stderr));
    }
    // Exercise option/report combinations in-process. Resolve fixture paths explicitly;
    // never change process working directory or user.home. Strip only the temporary
    // fixture prefix from captured text so the existing relative-label assertions apply.
    Run command(String... args) throws Exception {
        var resolved = new ArrayList<String>();
        for (var arg : args) {
            if (arg.startsWith("--")) resolved.add(arg);
            else {
                try { resolved.add(Path.of(arg).isAbsolute() ? arg : dir + File.separator + arg); }
                catch (InvalidPathException e) { resolved.add(arg); }
            }
        }
        var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
        int exit = TypecheckCommand.run(resolved.toArray(String[]::new),
                new PrintStream(out, true, StandardCharsets.UTF_8), new PrintStream(err, true, StandardCharsets.UTF_8));
        String prefix = dir + File.separator;
        return new Run(exit, out.toString(StandardCharsets.UTF_8).replace(prefix, ""),
                err.toString(StandardCharsets.UTF_8).replace(prefix, ""));
    }
    Path fixture(String path, String source) throws Exception {
        Path file = dir.resolve(path); Files.createDirectories(file.getParent());
        return Files.writeString(file, source, StandardCharsets.UTF_8);
    }
    @Test void sourceCheckingAndPackagedInventory() throws Exception {
        var result = launch(fixture("hello.ceylon", "shared void run() { print(\"Hello\"); }").toString());
        assertEquals(0, result.exit, result.err); assertEquals("", result.err); assertTrue(result.out.contains("Typechecked 1"));
        var warning = launch(fixture("warning.ceylon", "shared void run() { value [a,b] = [1,2]; }").toString());
        assertEquals(0, warning.exit, warning.err); assertTrue(warning.err.contains(": warning: ")); assertTrue(warning.out.contains("successfully"));
        assertEquals(0, launch("--help").exit);
        var failed = launch(fixture("unknown.ceylon", "shared void run() { missing(); }").toString());
        assertEquals(1, failed.exit); assertEquals("", failed.out); assertTrue(failed.err.contains(": error: "));
        var missing = launch("missing.ceylon");
        assertEquals(2, missing.exit); assertEquals("", missing.out);
        assertFalse(Files.exists(home.resolve(".ceylon")));
        try (var jar = new JarFile(lib.resolve("typechecker-0.1.0.jar").toFile())) {
            var prefix = "org/eclipse/ceylon/fenix/bootstrap/";
            var packaged = new HashSet<>(jar.stream().map(JarEntry::getName)
                    .filter(name -> name.endsWith(".ceylon")).toList());
            var bases = prefix + "ceylon/language/impl/bases.ceylon";
            assertEquals(208, packaged.size());
            assertTrue(packaged.remove(bases), bases);
            for (var descriptor : List.of("module.ceylon", "package.ceylon", "impl/package.ceylon",
                    "meta/package.ceylon", "meta/declaration/package.ceylon", "meta/model/package.ceylon",
                    "serialization/package.ceylon")) {
                var resource = prefix + "ceylon/language/" + descriptor;
                assertTrue(packaged.remove(resource), resource);
            }
            try (var manifest = jar.getInputStream(jar.getJarEntry(prefix + "sources.txt"))) {
                var ordinary = new String(manifest.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
                assertEquals(200, ordinary.size());
                assertEquals(packaged, new HashSet<>(ordinary.stream().map(name -> prefix + name).toList()));
            }
        }
    }
    @Test void errorsAndUnsupportedConstructsExitOne() throws Exception {
        var unresolved = fixture("errors/unknown/missing.ceylon", "shared void run() { missing(); }");
        var mismatch = fixture("errors/type/mismatch.ceylon", "shared void run() { Integer n = \"bad\"; }");
        var rejected = command("--source-root", "errors", unresolved.toString(), mismatch.toString());
        assertEquals(1, rejected.exit, rejected.err);
        assertEquals("", rejected.out);
        for (var source : List.of(unresolved, mismatch))
            assertTrue(rejected.err.lines().anyMatch(line -> line.contains(source.getFileName() + ":1:")
                    && line.contains(": error: ")), rejected.err);
        for (var text : List.of("shared void run( {", "module demo \"1\" {}", "native shared void run();",
                "shared void run() { dynamic { missing(); } }")) {
            var result = command(fixture("bad.ceylon", text).toString());
            assertEquals(1, result.exit, result.err); assertEquals("", result.out); assertTrue(result.err.contains(": error: "));
        }
    }
    @Test void crossPackageSourcesAndRootContainment() throws Exception {
        fixture("src/helper/answer.ceylon", "shared Integer answer() => 42;");
        fixture("src/run.ceylon", "import helper { answer } shared void run() { print(answer()); }");
        var result = command("--source-root", "src", "src/run.ceylon", "src/helper/answer.ceylon");
        assertEquals(0, result.exit, result.err); assertTrue(result.out.contains("Typechecked 2"));
        assertEquals(1, command("--source-root", "src", "src/run.ceylon").exit);
        assertEquals(1, command("src/run.ceylon", "src/helper/answer.ceylon").exit);
        fixture("outside.ceylon", "shared void outside() {}");
        assertEquals(2, command("--source-root", "src", "outside.ceylon").exit);
        // Operands are working-directory relative, not root-relative.
        assertEquals(2, command("--source-root", "src", "run.ceylon").exit);
        fixture("src/if/x.ceylon", "shared void x() {}");
        assertEquals(0, command("--source-root", "src", "src/if/x.ceylon").exit);
        for (var folder : List.of("a.b", "Upper", "ceylon/language")) {
            fixture("src/" + folder + "/x.ceylon", "shared void x() {}");
            assertEquals(2, command("--source-root", "src", "src/" + folder + "/x.ceylon").exit, folder);
        }
    }
    @Test void usageUtf8MissingDirectoriesAndDuplicateFilesExitTwo() throws Exception {
        fixture("valid.ceylon", "shared void run() {}");
        assertEquals(0, command("--help").exit);
        for (String[] args : List.of(new String[]{}, new String[]{"--ast"}, new String[]{"--source-root"},
                new String[]{"missing.ceylon"}, new String[]{"."}, new String[]{"lib/typechecker-0.1.0.jar"},
                new String[]{"valid.ceylon", "./valid.ceylon"}, new String[]{"--source-root", "valid.ceylon", "valid.ceylon"},
                new String[]{"--source-root", ".", "--source-root", ".", "valid.ceylon"})) {
            var result = command(args); assertEquals(2, result.exit, result.err); assertEquals("", result.out);
        }
        Files.write(dir.resolve("invalid.ceylon"), new byte[]{(byte)0xc3, 0x28});
        assertEquals(2, command("invalid.ceylon").exit);
        fixture("a/same.ceylon", ""); fixture("b/same.ceylon", "");
        assertEquals(2, command("a/same.ceylon", "b/same.ceylon").exit);
        var escaped = command("bad\u0001.ceylon"); assertEquals(2, escaped.exit); assertFalse(escaped.err.contains("\u0001"));
    }
    @Test void damagedPackagedBootstrapExitsThree() throws Exception {
        Path jarPath = lib.resolve("typechecker-0.1.0.jar"), replacement = dir.resolve("broken.jar");
        try (var jar = new JarFile(jarPath.toFile()); var output = new JarOutputStream(Files.newOutputStream(replacement))) {
            for (var entry : jar.stream().toList()) {
                if (entry.getName().endsWith("/Integer.ceylon")) continue;
                output.putNextEntry(new JarEntry(entry.getName()));
                try (var input = jar.getInputStream(entry)) { input.transferTo(output); }
                output.closeEntry();
            }
        }
        Files.move(replacement, jarPath, StandardCopyOption.REPLACE_EXISTING);
        var result = launch(fixture("hello.ceylon", "shared void run() { print(1); }").toString());
        assertEquals(3, result.exit, result.err); assertEquals("", result.out);
        assertTrue(result.err.contains("bootstrap")); assertTrue(result.err.contains("Integer.ceylon"));
        for (var flag : List.of("--ast", "--types")) {
            var inspected = launch(flag, "hello.ceylon");
            assertEquals(3, inspected.exit, inspected.err); assertEquals("", inspected.out);
        }
    }

    @Test void typesReportShowsModelsNestingAndSignatureDetails() throws Exception {
        fixture("report.ceylon", "shared void run() { value greeting = \"Hello\"; value total = 2 + 3; "
                + "function inferred() => total; String repeat(String text, Integer count) => text.repeat(count); "
                + "Integer explicit = 1; Integer? maybe = 1; if (exists maybe) { print(maybe); } } "
                + "class Box<out T=String>(shared T item) { shared T get() { value local = item; return local; } } "
                + "interface Named { shared formal String name; } alias Names => String[]; "
                + "Integer add(Integer x = 1)(Integer y) => x+y; void many(String* words) {} void some(String+ words) {} "
                + "T identity<T>(T item) => item;");
        var result = launch("--types", "report.ceylon");
        assertEquals(0, result.exit, result.err); assertEquals("", result.err);
        for (var fragment : List.of("report.ceylon\n  run() → void\n", "    greeting : String [inferred]\n",
                "    total : Integer [inferred]\n", "    inferred() → Integer [inferred]\n",
                "    repeat(String text, Integer count) → String\n", "    explicit : Integer\n",
                "  class Box<out T = String>(T item)\n    get() → T\n      local : T [inferred]\n",
                "  interface Named\n    name : String\n", "  alias Names => String[]\n",
                "  add(Integer x = ...)(Integer y) → Integer\n", "  many(String[] words*) → void\n",
                "  some([String+] words+) → void\n", "  identity<T>(T item) → T\n"))
            assertTrue(result.out.contains(fragment), fragment + "\n" + result.out);
        assertFalse(result.out.contains("text :")); assertFalse(result.out.contains("item :"));
        assertFalse(result.out.contains("Typechecked"));
        assertEquals(1, result.out.lines().filter(line -> line.contains("maybe :")).count(), result.out);
        assertTrue(result.out.indexOf("greeting :") < result.out.indexOf("total :"));
    }

    @Test void annotatedAstShowsTypesReferencesBindingsGenericsAndRefinement() throws Exception {
        fixture("report.ceylon", "T identity<T>(T item) => item; "
                + "interface Named { shared formal String name; } "
                + "class Person() satisfies Named { shared actual String name => \"Ada\"; } "
                + "shared void run() { value total = 2 + 3; value greeting = identity(\"Hello\"); print(greeting); }");
        var result = launch("--ast", "report.ceylon");
        assertEquals(0, result.exit, result.err); assertEquals("", result.err);
        assertTrue(result.out.startsWith("report.ceylon\n+ "), result.out);
        for (var fragment : List.of("[CompilationUnit]", "[SumOp]", " : Integer", " : String",
                " : function identity", " : <String>", "value identity<T>.item", "(refines Named.name)"))
            assertTrue(result.out.contains(fragment), fragment + "\n" + result.out);
        assertFalse(result.out.contains("Typechecked")); assertFalse(result.out.contains("[X]"));
        assertEquals(1, result.out.lines().filter(line -> line.contains("[CompilationUnit]")).count());
    }

    @Test void outputFlagsSupportRootAndDeterministicMultipleFiles() throws Exception {
        fixture("src/helper/answer.ceylon", "shared Integer answer() => 42;");
        fixture("src/run.ceylon", "import helper { answer } shared Integer result() => answer();");
        for (var flag : List.of("--ast", "--types")) {
            var before = command(flag, "--source-root", "src", "src/run.ceylon", "src/helper/answer.ceylon");
            var after = command("--source-root", "src", flag, "src/helper/answer.ceylon", "src/run.ceylon");
            assertEquals(0, before.exit, before.err); assertEquals(0, after.exit, after.err);
            assertEquals(before.out, after.out); assertEquals("", before.err);
            assertTrue(before.out.startsWith("src/helper/answer.ceylon\n"), before.out);
            assertTrue(before.out.contains("\nsrc/run.ceylon\n"), before.out);
            assertFalse(before.out.contains("Typechecked"));
            if (flag.equals("--types")) {
                assertEquals(1, before.out.lines().filter(line -> line.contains("answer() → Integer")).count());
                assertTrue(before.out.contains("result() → Integer"));
            }
        }
    }

    @Test void reportsKeepPartialErrorsAndGrammarWarningsOnSeparateStreams() throws Exception {
        fixture("partial.ceylon", "shared void run() { value total = 2 + 3; value unknown = missing(); }");
        var plain = command("partial.ceylon");
        for (var flag : List.of("--ast", "--types")) {
            var result = command(flag, "partial.ceylon");
            assertEquals(1, result.exit, result.err); assertEquals(plain.err, result.err);
            assertTrue(result.out.contains("incomplete: source errors"), result.out);
            assertFalse(result.out.contains("Typechecked")); assertFalse(result.out.contains(": error:"));
            assertFalse(result.out.contains("[X]")); assertFalse(result.out.contains("[!]"));
            if (flag.equals("--types")) {
                assertTrue(result.out.contains("total : Integer [inferred]"), result.out);
                assertTrue(result.out.contains("unknown : <unknown> [inference unavailable]"), result.out);
                assertFalse(result.out.contains("unknown : Anything"));
            } else assertTrue(result.out.contains("[CompilationUnit]"));
        }
        fixture("warning.ceylon", "shared void run() { value [a,b] = [1,2]; }");
        var warnings = command("warning.ceylon");
        for (var flag : List.of("--ast", "--types")) {
            var result = command(flag, "warning.ceylon");
            assertEquals(0, result.exit, result.err); assertEquals(warnings.err, result.err);
            assertFalse(result.out.contains("incomplete")); assertFalse(result.out.contains("[!]"));
            assertFalse(result.out.contains("[X]"));
        }
    }

    @Test void reportsLabelSyntaxOnlyOrUnavailableWithoutSemanticCascades() throws Exception {
        for (var source : List.of("shared void run() { value [a,", "shared void run() { dynamic { missing(); } }")) {
            fixture("preflight.ceylon", source);
            var plain = command("preflight.ceylon");
            var ast = command("--ast", "preflight.ceylon");
            var types = command("--types", "preflight.ceylon");
            assertEquals(1, ast.exit, ast.err); assertEquals(1, types.exit, types.err);
            assertEquals(plain.err, ast.err); assertEquals(plain.err, types.err);
            assertTrue(ast.out.contains("syntax-only; semantic information unavailable"), ast.out);
            assertTrue(ast.out.contains("[CompilationUnit]"), ast.out);
            assertTrue(types.out.contains("Semantic information unavailable"), types.out);
            assertFalse(types.out.contains("run()")); assertFalse(ast.out.contains("[X]"));
        }
    }

    @Test void outputFlagConflictsAndInputFailuresRemainUsageErrors() throws Exception {
        fixture("valid.ceylon", "shared void run() {}");
        for (var flags : List.of(new String[]{"--ast", "--types"}, new String[]{"--types", "--ast"},
                new String[]{"--ast", "--ast"}, new String[]{"--types", "--types"})) {
            var result = command(flags[0], "--source-root", ".", flags[1], "valid.ceylon");
            assertEquals(2, result.exit, result.err); assertEquals("", result.out);
        }
        for (var flag : List.of("--ast", "--types")) {
            assertEquals(2, command(flag).exit);
            var missing = command(flag, "missing.ceylon"); assertEquals(2, missing.exit); assertEquals("", missing.out);
            Files.write(dir.resolve("bad-utf8.ceylon"), new byte[]{(byte)0xc3, 0x28});
            assertEquals(2, command(flag, "bad-utf8.ceylon").exit);
        }
        var help = command("--help");
        assertTrue(help.out.contains("--ast")); assertTrue(help.out.contains("--types"));
        var plain = command("valid.ceylon");
        assertEquals(0, plain.exit, plain.err); assertEquals("", plain.err);
        assertEquals("Typechecked 1 source file(s) successfully (source-only semantics)." + System.lineSeparator(), plain.out);
    }
}
