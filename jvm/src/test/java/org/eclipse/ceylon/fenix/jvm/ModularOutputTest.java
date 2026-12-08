package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.lang.module.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarFile;
import java.util.concurrent.TimeUnit;
import javax.tools.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ModularOutputTest {
    @TempDir Path temp;

    @Test void modulesDescribeThemselvesAndRunWithClasspathAndModulePath() throws Exception {
        Path apiSource = temp.resolve("Api.java"), probeSource = temp.resolve("RegistrationObserver.java");
        Files.writeString(apiSource, "package fixture; public class Api { public static long answer() { return 2; } }");
        try (var input = getClass().getResourceAsStream("/module-output/RegistrationObserver.java")) { Files.copy(input, probeSource); }
        Path helpers = Files.createDirectory(temp.resolve("helpers"));
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        assertTrue(IsolatedJavac.compile(List.of(apiSource, probeSource), helpers, RuntimeTestInputs.classPath(List.of()),
                diagnostics, new StringWriter(), m -> m), diagnostics.getDiagnostics().toString());
        Path api = temp.resolve("fixture-api.jar"); OutputPublication.packageClasses(helpers, api);
        Path lib = temp.resolve("sample.lib.jar");
        var library = CeylonJvmCompiler.compileLibrary(List.of(
                new SourceUnit("module.ceylon", "sample.lib", "module sample.lib maven:\"custom.group\" \"1\" {}"),
                new SourceUnit("package.ceylon", "sample.lib", "shared package sample.lib;"),
                new SourceUnit("answer.ceylon", "sample.lib", "shared Integer answer() => 40;")), RuntimeTestInputs.libraryOptions(lib));
        assertTrue(library.successful(), library.diagnostics().toString());
        Path app = temp.resolve("sample.app.jar");
        var deps = new JavaDependencyInputs(List.of(lib, api), Map.of(api, new JavaDependencyInputs.ModuleIdentity("fixture:api", "1")));
        var application = CeylonJvmCompiler.compileLibrary(List.of(
                new SourceUnit("module.ceylon", "sample.app", """
                        native("jvm") module sample.app "1" {
                            "library docs" shared import "custom.group:sample.lib" "1";
                            "java docs" import fixture.api "1";
                            "sql docs" shared optional import java.jdbc "7";
                        }
                        """),
                new SourceUnit("package.ceylon", "sample.app", "shared package sample.app;"),
                new SourceUnit("run.ceylon", "sample.app", """
                        import sample.lib { answer }
                        import fixture { Api }
                        String secret => "hidden";
                        shared void run() { print(answer() + Api.answer()); }
                        """)), RuntimeTestInputs.libraryOptions(app, deps));
        assertTrue(application.successful(), application.diagnostics().toString());
        var descriptor = ModuleFinder.of(app).find("sample.app").orElseThrow().descriptor();
        assertEquals("1", descriptor.rawVersion().orElseThrow());
        assertTrue(descriptor.requires().stream().anyMatch(r -> r.name().equals("sample.lib") && r.modifiers().contains(ModuleDescriptor.Requires.Modifier.TRANSITIVE)));
        assertTrue(descriptor.requires().stream().anyMatch(r -> r.name().equals("java.sql") && r.modifiers().containsAll(Set.of(ModuleDescriptor.Requires.Modifier.STATIC, ModuleDescriptor.Requires.Modifier.TRANSITIVE))));
        assertTrue(descriptor.requires().stream().anyMatch(r -> r.name().equals("fixture.api")));
        assertTrue(descriptor.opens().stream().anyMatch(o -> o.source().equals("sample.app") && o.targets().equals(Set.of("ceylon.language", "org.eclipse.ceylon.model"))));
        try (var jar = new JarFile(lib.toFile())) {
            var properties = new Properties();
            properties.load(jar.getInputStream(jar.getJarEntry("META-INF/maven/custom.group/sample.lib/pom.properties")));
            assertEquals("sample.lib", properties.getProperty("artifactId"));
        }
        try (var jar = new JarFile(app.toFile())) {
            var properties = new Properties();
            properties.load(jar.getInputStream(jar.getJarEntry("META-INF/maven/sample/app/pom.properties")));
            assertEquals("app", properties.getProperty("artifactId"));
            String pom = new String(jar.getInputStream(jar.getJarEntry("META-INF/maven/sample/app/pom.xml")).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(pom.contains("<groupId>custom.group</groupId><artifactId>sample.lib</artifactId>"), pom);
            assertTrue(pom.contains("<groupId>fixture</groupId><artifactId>api</artifactId>"), pom);
            assertFalse(pom.contains("<artifactId>jdbc</artifactId>"), pom);
        }
        var paths = RuntimeTestInputs.classPath(List.of(app, lib, api));
        String joined = String.join(File.pathSeparator, paths.stream().map(Path::toString).toList());
        for (boolean modular : List.of(false, true)) {
            run(modular ? List.of("-p", joined, "-m", "sample.app/sample.app.run_") : List.of("-cp", joined, "sample.app.run_"), "42\n");
            var args = new ArrayList<>(modular ? List.of("-p", joined, "--add-modules", "ALL-MODULE-PATH", "-m", "fixture.api/fixture.RegistrationObserver")
                    : List.of("-cp", joined, "fixture.RegistrationObserver"));
            paths.forEach(p -> args.add(p.toString()));
            run(args, "metamodel ok\n");
        }
    }

    @Test void sourceBatchPublishesOneNamedJarPerModuleAndAClasspathView() throws Exception {
        Path output = temp.resolve("batch.jar");
        var result = CeylonJvmCompiler.compileLibrary(List.of(
                new SourceUnit("lib/module.ceylon", "batch.lib", "module batch.lib \"1\" {}"),
                new SourceUnit("lib/package.ceylon", "batch.lib", "shared package batch.lib;"),
                new SourceUnit("lib/value.ceylon", "batch.lib", "shared Integer answer => 42;"),
                new SourceUnit("app/module.ceylon", "batch.app", "module batch.app \"1\" { import batch.lib \"1\"; }"),
                new SourceUnit("app/run.ceylon", "batch.app", "import batch.lib { answer } shared void run() { print(answer); }")),
                RuntimeTestInputs.libraryOptions(output));
        assertTrue(result.successful(), result.diagnostics().toString());
        assertEquals(3, result.artifacts().size());
        var named = result.artifacts().subList(1, 3);
        assertEquals(Set.of("batch.lib", "batch.app"), java.lang.module.ModuleFinder.of(named.toArray(Path[]::new))
                .findAll().stream().map(r -> r.descriptor().name()).collect(java.util.stream.Collectors.toSet()));
        run(List.of("-cp", String.join(File.pathSeparator, RuntimeTestInputs.classPath(List.of(output)).stream().map(Path::toString).toList()),
                "batch.app.run_"), "42\n");
        run(List.of("-p", String.join(File.pathSeparator, RuntimeTestInputs.classPath(named).stream().map(Path::toString).toList()),
                "-m", "batch.app/batch.app.run_"), "42\n");
    }

    @Test void patchedJavaHelpersTravelWithTheirNamedLibrary() throws Exception {
        Path source = Files.writeString(temp.resolve("NativeApi.java"),
                "package mixed.lib; public class NativeApi { public static long answer() { return 42; } }");
        Path helpers = Files.createDirectory(temp.resolve("java-helpers"));
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        assertTrue(IsolatedJavac.compile(List.of(source), helpers, List.of(), diagnostics, new StringWriter(), m -> m));
        Path lib = temp.resolve("mixed.lib.jar");
        var input = new JavaDependencyInputs(List.of(helpers), Map.of(helpers, new JavaDependencyInputs.ModuleIdentity("mixed.lib", "1")));
        var library = CeylonJvmCompiler.compileLibrary(List.of(
                new SourceUnit("module.ceylon", "mixed.lib", "native(\"jvm\") module mixed.lib \"1\" {}"),
                new SourceUnit("package.ceylon", "mixed.lib", "shared package mixed.lib;"),
                new SourceUnit("answer.ceylon", "mixed.lib", "import mixed.lib { NativeApi } shared Integer answer() => NativeApi.answer();")),
                RuntimeTestInputs.libraryOptions(lib, input));
        assertTrue(library.successful(), library.diagnostics().toString());
        try (var jar = new JarFile(lib.toFile())) {
            var bytes = jar.getInputStream(jar.getJarEntry("mixed/lib/NativeApi.class")).readAllBytes();
            assertEquals("NativeApi.java", java.lang.classfile.ClassFile.of().parse(bytes)
                    .findAttribute(java.lang.classfile.Attributes.sourceFile()).orElseThrow().sourceFile().stringValue());
        }
        Path app = temp.resolve("mixed.app.jar");
        var application = CeylonJvmCompiler.compileLibrary(List.of(
                new SourceUnit("module.ceylon", "mixed.app", "native(\"jvm\") module mixed.app \"1\" { import mixed.lib \"1\"; }"),
                new SourceUnit("run.ceylon", "mixed.app", "import mixed.lib { answer } shared void run() { print(answer()); }")),
                RuntimeTestInputs.libraryOptions(app, new JavaDependencyInputs(List.of(lib))));
        assertTrue(application.successful(), application.diagnostics().toString());
        // The original helper directory is deliberately absent from both launches.
        String paths = String.join(File.pathSeparator, RuntimeTestInputs.classPath(List.of(app, lib)).stream().map(Path::toString).toList());
        run(List.of("-cp", paths, "mixed.app.run_"), "42\n");
        run(List.of("-p", paths, "-m", "mixed.app/mixed.app.run_"), "42\n");
    }

    @Test void moduleBatchesPreserveCaseDistinctLibraryOwners() throws Exception {
        Path output = temp.resolve("variants.jar");
        var result = CeylonJvmCompiler.compileLibrary(List.of(
                new SourceUnit("lib/module.ceylon", "variant.lib", "module variant.lib \"1\" {}"),
                new SourceUnit("lib/package.ceylon", "variant.lib", "shared package variant.lib;"),
                new SourceUnit("lib/functions.ceylon", "variant.lib", "shared Integer parseUri() => 1; shared Integer parseURI() => 2;"),
                new SourceUnit("app/module.ceylon", "variant.app", "module variant.app \"1\" { import variant.lib \"1\"; }"),
                new SourceUnit("app/run.ceylon", "variant.app", "import variant.lib { parseUri, parseURI } shared void run() { print(parseUri()+parseURI()); }")),
                RuntimeTestInputs.libraryOptions(output));
        assertTrue(result.successful(), result.diagnostics().toString());
        String paths = String.join(File.pathSeparator, RuntimeTestInputs.classPath(result.artifacts().subList(1, 3))
                .stream().map(Path::toString).toList());
        run(List.of("-p", paths, "-m", "variant.app/variant.app.run_"), "3\n");
    }

    private void run(List<String> arguments, String expected) throws Exception {
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin/java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")); command.addAll(arguments);
        Path log = temp.resolve("run-" + UUID.randomUUID() + ".log");
        var process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(40, TimeUnit.SECONDS));
            assertEquals(0, process.exitValue(), Files.readString(log));
            assertEquals(expected, Files.readString(log).replace("\r\n", "\n"));
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }
}
