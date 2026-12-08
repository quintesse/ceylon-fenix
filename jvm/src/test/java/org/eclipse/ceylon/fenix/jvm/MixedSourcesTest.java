package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.nio.charset.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class MixedSourcesTest {
    @TempDir Path temp;
    private Path java(String name, String content) throws Exception {
        Path file = temp.resolve(name); Files.createDirectories(file.getParent()); return Files.writeString(file, content);
    }
    private Path compile(String ceylon, String handwritten) throws Exception {
        Path file = java("Helper.java", "package mixed; " + handwritten);
        Path jar = temp.resolve("mixed.jar");
        var result = CeylonJvmCompiler.compileLibrary(List.of(
                new SourceUnit("module.ceylon", "mixed", "native(\"jvm\") module mixed \"1\" { import java.base \"25\"; }"),
                new SourceUnit("run.ceylon", "mixed", ceylon)), RuntimeTestInputs.libraryOptions(jar), new JavaSourceInputs(List.of(file)));
        assertTrue(result.successful(), result.diagnostics().toString());
        return jar;
    }
    private void run(Path jar, String main, String expected) throws Exception {
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin/java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-cp", RuntimeTestInputs.classPath(jar.toString()), main).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        assertEquals(0, process.waitFor(), output); assertEquals(expected, output);
    }
    @Test void ceylonCallsJavaSource() throws Exception {
        run(compile("shared void run() { print(Helper.number()); }",
                "public class Helper { public static long number() { return 42; } }"), "mixed.run_", "42\n");
    }
    @Test void javaCallsCeylonSource() throws Exception {
        run(compile("shared Integer number() => 42;",
                "public class Helper { public static void main(String[] args) { System.out.println(number_.number()); } }"), "mixed.Helper", "42\n");
    }
    @Test void mutualBodyReferences() throws Exception {
        run(compile("shared Integer number() => 40; shared void run() { print(Helper.number()); }",
                "public class Helper { public static long number() { return number_.number() + 2; } }"), "mixed.run_", "42\n");
    }
    @Test void ceylonTypesInJavaSignatures() throws Exception {
        run(compile("shared class Box(shared Integer number) {} shared void run() { print(Helper.echo(Box(42)).number); }",
                "public class Helper { public static Box echo(Box value) { return value; } }"), "mixed.run_", "42\n");
    }
    @Test void defaultModuleIncludesJavaOnlyPackageAndSecondaryOwner() throws Exception {
        Path helper = java("api/Helper.java", "package api; public class Helper { public static long number() { return Other.number(); } } class Other { static long number() { return 42; } }");
        Path jar = temp.resolve("default.jar");
        var result = CeylonJvmCompiler.compileLibrary(List.of(new SourceUnit("run.ceylon", "", "import api { Helper } shared void run() { print(Helper.number()); }")),
                RuntimeTestInputs.libraryOptions(jar), new JavaSourceInputs(List.of(helper)));
        assertTrue(result.successful(), result.diagnostics().toString()); run(jar, "run_", "42\n");
    }
    @Test void sourceModelsPreserveGenericsOverloadsNestedClassesAndVarargs() throws Exception {
        run(compile("shared void run() { value h = Helper<String>(\"hello\"); print(h.echo(\"world\")); print(Helper.pick(42)); print(Helper.Nested().number()); print(Helper.sum(1,2,3)); }",
                "public class Helper<T> { public Helper(T t) {} public T echo(T t) { return t; } public static long pick(long n) { return n; } public static String pick(String s) { return s; } public static long sum(long... ns) { long n=0; for(long x:ns)n+=x; return n; } public static class Nested { public long number() { return 7; } } }"),
                "mixed.run_", "world\n42\n7\n6\n");
    }
    @Test void javaSourceFunctionalInterfaceAcceptsCeylonLambda() throws Exception {
        run(compile("shared void run() { print(Helper.apply((Integer n) => n + 1, 41)); }",
                "public class Helper { public interface Op { long apply(long n); } public static long apply(Op op, long n) { return op.apply(n); } }"),
                "mixed.run_", "42\n");
    }
    @Test void sourceModulesCompileInDependencyOrder() throws Exception {
        Path libraryJava = java("lib/Helper.java", "package lib; public class Helper { public static long number() { return number_.number(); } }");
        Path appJava = java("app/Helper.java", "package app; public class Helper { public static long number() { return lib.Helper.number()+2; } }");
        var units = List.of(new SourceUnit("lib/module.ceylon", "lib", "native(\"jvm\") module lib \"1\" { import java.base \"25\"; }"),
                new SourceUnit("lib/package.ceylon", "lib", "shared package lib;"),
                new SourceUnit("lib/number.ceylon", "lib", "shared Integer number() => 40;"),
                new SourceUnit("app/module.ceylon", "app", "native(\"jvm\") module app \"1\" { import lib \"1\"; import java.base \"25\"; }"),
                new SourceUnit("app/run.ceylon", "app", "shared void run() { print(Helper.number()); }"));
        Path jar = temp.resolve("batch.jar");
        var result = CeylonJvmCompiler.compileLibrary(units, RuntimeTestInputs.libraryOptions(jar), new JavaSourceInputs(List.of(appJava, libraryJava)));
        assertTrue(result.successful(), result.diagnostics().toString()); run(jar, "app.run_", "42\n");
    }
    @Test void defaultPackageMutualCyclePublishesClassDirectory() throws Exception {
        Path helper = java("Helper.java", "public class Helper { public static long number() { return number_.number()+2; } }");
        Path output = temp.resolve("classes-output");
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("run.ceylon", "", "shared Integer number() => 40; shared void run() { print(Helper.number()); }")),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output), new JavaSourceInputs(List.of(helper)));
        assertTrue(result.successful(), result.diagnostics().toString()); run(output.resolve("classes"), "run_", "42\n");
    }
    @Test void namedAndDefaultBatchesKeepTheirOwnJavaSourcesAndArtifacts() throws Exception {
        Path namedJava = java("app/Helper.java", "package app; public class Helper { public static long number() { return number_.number()+2; } }");
        Path defaultJava = java("default/Helper.java", "public class Helper { public static long number() { return number_.number()+2; } }");
        var units = List.of(new SourceUnit("app/module.ceylon", "app", "native(\"jvm\") module app \"1\" { import java.base \"25\"; }"),
                new SourceUnit("app/run.ceylon", "app", "shared Integer number() => 40; shared void run() { print(Helper.number()); }"),
                new SourceUnit("run.ceylon", "", "shared Integer number() => 41; shared void run() { print(Helper.number()); }"));
        Path jar = temp.resolve("batch.jar");
        var result = CeylonJvmCompiler.compileLibrary(units, RuntimeTestInputs.libraryOptions(jar), new JavaSourceInputs(List.of(namedJava, defaultJava)));
        assertTrue(result.successful(), result.diagnostics().toString());
        Path modules = jar.resolveSibling("batch.jar.modules");
        run(modules.resolve("app.jar"), "app.run_", "42\n");
        run(modules.resolve("default.jar"), "run_", "43\n");
    }
    @Test void javaErrorsRetainOriginalFileAndLocation() throws Exception {
        Path helper = java("Helper.java", "package mixed; public class Helper { public static long number() { return absent; } }");
        var result = CeylonJvmCompiler.compileLibrary(List.of(new SourceUnit("module.ceylon", "mixed", "native(\"jvm\") module mixed \"1\" { import java.base \"25\"; }"),
                        new SourceUnit("run.ceylon", "mixed", "shared void run() { print(Helper.number()); }")),
                RuntimeTestInputs.libraryOptions(temp.resolve("bad.jar")), new JavaSourceInputs(List.of(helper)));
        assertFalse(result.successful());
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.sourceName().equals(helper.toString()) && d.line() == 1 && d.message().contains("absent")), result.diagnostics().toString());
        assertFalse(Files.exists(temp.resolve("bad.jar")));
    }
}
