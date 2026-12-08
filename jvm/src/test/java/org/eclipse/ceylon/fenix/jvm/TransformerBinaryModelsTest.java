package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import javax.tools.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class TransformerBinaryModelsTest {
    @TempDir Path temp;
    @Test void explicitSourceOverridesAnEarlierBinaryDefinition() throws Exception {
        var old = temp.resolve("old");
        var produced = CeylonJvmCompiler.compile(List.of(new SourceUnit("Thing.ceylon", "sample",
                "shared class Thing() { shared String text => \"old\"; }")),
                RuntimeTestInputs.options(null, old), CeylonJvmCompiler.Observer.NONE);
        assertTrue(produced.successful(), produced.diagnostics().toString());
        var output = temp.resolve("new");
        var result = CeylonJvmCompiler.compile(List.of(
                new SourceUnit("Thing.ceylon", "sample", "shared class Thing() { shared String text => \"new\"; }"),
                new SourceUnit("run.ceylon", "sample", "import sample { ... } shared void run() { print(Thing().text); }")),
                RuntimeTestInputs.options(new EntryPoint("sample", "run"), output, new JavaDependencyInputs(List.of(old.resolve("classes")))));
        assertTrue(result.successful(), result.diagnostics().toString());
        run(output.resolve("classes"), old.resolve("classes"), result.mainClass(), "new\n");
    }
    @Test void compiledCeylonModuleRetainsGenericsGettersAndDefaultArguments() throws Exception {
        Path producer = temp.resolve("producer");
        var produced = CeylonJvmCompiler.compile(List.of(
                new SourceUnit("lib/module.ceylon", "lib", "module lib \"1\" {}"),
                new SourceUnit("lib/package.ceylon", "lib", "shared package lib;"),
                new SourceUnit("lib/Box.ceylon", "lib", "shared class Box<T>(shared T item) {}"),
                new SourceUnit("lib/answer.ceylon", "lib", "shared Integer answer(Integer n=40) => n+2;")),
                RuntimeTestInputs.options(null, producer), CeylonJvmCompiler.Observer.NONE);
        assertTrue(produced.successful(), produced.diagnostics().toString());
        var consumer = temp.resolve("consumer");
        var consumed = CeylonJvmCompiler.compile(List.of(
                new SourceUnit("app/module.ceylon", "app", "module app \"1\" { import lib \"1\"; }"),
                new SourceUnit("app/run.ceylon", "app", "import lib { Box, answer } shared void run() { print(answer()); print(Box(\"box\").item); }")),
                RuntimeTestInputs.options(new EntryPoint("app", "run"), consumer,
                        new JavaDependencyInputs(List.of(producer.resolve("classes")))));
        assertTrue(consumed.successful(), consumed.diagnostics().toString());
        run(consumer.resolve("classes"), producer.resolve("classes"), consumed.mainClass(), "42\nbox\n");
    }
    @Test void javaConstructorsMembersAndNestedStaticImportsUseSuppliedClassfiles() throws Exception {
        var file = temp.resolve("Counter.java");
        Files.writeString(file, """
                package sample;
                public class Counter {
                    static { if (!Boolean.getBoolean("fenix.allow.fixture.initialization")) throw new AssertionError("checker initialized user class"); }
                    private final long value;
                    public Counter(long value) { this.value = value; }
                    public long getValue() { return value; }
                    public long add(long n) { return value+n; }
                    public static class Nested { public static long twice(long n) { return 2*n; } }
                }
                """);
        var fixture = Files.createDirectory(temp.resolve("fixture"));
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        assertTrue(IsolatedJavac.compile(List.of(file), fixture, List.of(), diagnostics, new StringWriter(), m -> m), diagnostics.getDiagnostics().toString());
        var output = temp.resolve("output");
        var result = CeylonJvmCompiler.compile(List.of(
                new SourceUnit("module.ceylon", "sample", "native(\"jvm\") module sample \"1\" {}"),
                new SourceUnit("run.ceylon", "sample",
                "import sample { Counter { Nested } } shared void run() { value c=Counter(40); print(c.add(2)); print(c.\\ivalue); print(Nested.twice(3)); }")),
                RuntimeTestInputs.options(new EntryPoint("sample", "run"), output, new JavaDependencyInputs(List.of(fixture))));
        assertTrue(result.successful(), result.diagnostics().toString());
        run(output.resolve("classes"), fixture, result.mainClass(), "42\n40\n6\n");
    }
    @Test void explicitJavaJarModuleIdentityResolvesWithoutARepository() throws Exception {
        var source = temp.resolve("Api.java");
        Files.writeString(source, "package fixtureapi; public final class Api { public static long answer(){return 7;} }");
        var fixture = Files.createDirectory(temp.resolve("fixture"));
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        assertTrue(IsolatedJavac.compile(List.of(source), fixture, List.of(), diagnostics, new StringWriter(), m -> m));
        var jar = temp.resolve("fixture-1.jar");
        var manifest = new java.util.jar.Manifest();
        manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
        manifest.getMainAttributes().putValue("Automatic-Module-Name", "explicit.fixture");
        try (var stream = new java.util.jar.JarOutputStream(Files.newOutputStream(jar), manifest)) {
            stream.putNextEntry(new java.util.jar.JarEntry("fixtureapi/Api.class"));
            stream.write(Files.readAllBytes(fixture.resolve("fixtureapi/Api.class"))); stream.closeEntry();
        }
        var output = temp.resolve("output");
        var result = CeylonJvmCompiler.compile(List.of(
                new SourceUnit("module.ceylon", "app", "native(\"jvm\") module app \"1\" { import explicit.fixture \"1\"; }"),
                new SourceUnit("run.ceylon", "app", "import fixtureapi { Api } shared void run() { print(Api.answer()); }")),
                RuntimeTestInputs.options(new EntryPoint("app", "run"), output, new JavaDependencyInputs(List.of(jar))));
        assertTrue(result.successful(), result.diagnostics().toString());
        run(output.resolve("classes"), jar, result.mainClass(), "7\n");
    }
    @Test void callerSuppliedJavaIdentityUsesTheExactLocalInputAndVersion() throws Exception {
        var source = temp.resolve("Api.java");
        Files.writeString(source, "package fixtureapi; public final class Api { public static long answer(){return 42;} }");
        var fixture = Files.createDirectory(temp.resolve("fixture"));
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        assertTrue(IsolatedJavac.compile(List.of(source), fixture, List.of(), diagnostics, new StringWriter(), m -> m));
        var identity = new JavaDependencyInputs.ModuleIdentity("explicit.supplied", "1.0.Final");
        var dependencies = new JavaDependencyInputs(List.of(fixture), Map.of(fixture, identity));
        for (boolean library : List.of(false, true)) {
            var sources = List.of(
                    new SourceUnit("module.ceylon", "app", "native(\"jvm\") module app \"1\" { import explicit.supplied \"1.0.Final\"; import java.base \"7\"; }"),
                    new SourceUnit("run.ceylon", "app", "import fixtureapi { Api } shared void run() { print(Api.answer()); }"));
            var output = temp.resolve(library ? "library.jar" : "output");
            var result = library ? CeylonJvmCompiler.compileLibrary(sources, RuntimeTestInputs.libraryOptions(output, dependencies))
                    : CeylonJvmCompiler.compile(sources, RuntimeTestInputs.options(new EntryPoint("app", "run"), output, dependencies));
            assertTrue(result.successful(), result.diagnostics().toString());
            Path binary = library ? output : output.resolve("classes");
            run(binary, fixture, "app.run_", "42\n");
        }
    }
    @Test void quotedAndSplitMavenImportsCheckAgainstTheSameLocalIdentity() throws Exception {
        var source = temp.resolve("Api.java");
        Files.writeString(source, "package fixtureapi; public final class Api { public static long answer(){return 42;} }");
        var fixture = Files.createDirectory(temp.resolve("fixture"));
        assertTrue(IsolatedJavac.compile(List.of(source), fixture, List.of(), new DiagnosticCollector<>(), new StringWriter(), m -> m));
        var identity = new JavaDependencyInputs.ModuleIdentity("example:fixture-api", "1.0.Final");
        var dependencies = RuntimeTestInputs.options(null, temp.resolve("unused"),
                new JavaDependencyInputs(List.of(fixture), Map.of(fixture, identity))).javaDependencies();
        for (String imported : List.of("maven:\"example:fixture-api\"", "maven:example:\"fixture-api\"")) {
            var sources = List.of(
                    new SourceUnit("module.ceylon", "app", "native(\"jvm\") module app \"1\" { import " + imported + " \"1.0.Final\"; }"),
                    new SourceUnit("run.ceylon", "app", "import fixtureapi { Api } shared void run() { print(Api.answer()); }"));
            var prepared = org.eclipse.ceylon.fenix.interop.PreparedJavaDependencies.prepare(dependencies, sources);
            var runtime = LanguageRuntime.prepare(RuntimeTestInputs.language(), prepared);
            var checked = org.eclipse.ceylon.compiler.typechecker.semantic.CeylonTypechecker.checkPrepared(sources, prepared,
                    new ClassFileModelInputs(prepared, runtime.modelClasses()));
            assertTrue(checked.successful(), checked.diagnostics().toString());
        }
    }
    private void run(Path application, Path dependency, String entry, String expected) throws Exception {
        var log = temp.resolve("run.log");
        String cp = String.join(File.pathSeparator, RuntimeTestInputs.classPath(List.of(application, dependency)).stream().map(Path::toString).toList());
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-Dfenix.allow.fixture.initialization=true", "-cp", cp, entry)
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS));
            String text = Files.readString(log).replace("\r\n", "\n");
            assertEquals(0, process.exitValue(), text); assertEquals(expected, text);
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }
}
