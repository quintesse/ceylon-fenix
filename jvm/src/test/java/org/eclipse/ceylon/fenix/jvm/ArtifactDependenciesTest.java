package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import java.util.concurrent.TimeUnit;
import javax.tools.ToolProvider;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ArtifactDependenciesTest {
    @TempDir Path temp;
    int sequence;

    @Test void ceylonMetadataWinsForEveryArtifactIdentity() throws Exception {
        Path library = temp.resolve("library.jar");
        var produced = CeylonJvmCompiler.compileLibrary(List.of(
                new SourceUnit("module.ceylon", "fixture", "module fixture \"1\" {}"),
                new SourceUnit("package.ceylon", "fixture", "shared package fixture;"),
                new SourceUnit("answer.ceylon", "fixture", "shared Integer answer(Integer n=40) => n+2;")),
                RuntimeTestInputs.libraryOptions(library, JavaDependencyInputs.empty()));
        assertTrue(produced.successful(), produced.diagnostics().toString());
        Path jar = repack(library, "advertised-1.jar", "fixture.java", Map.of(
                "META-INF/maven/example/fixture/pom.properties", "groupId=example\nartifactId=fixture\nversion=1\n"));
        var inputs = new JavaDependencyInputs(List.of(jar), Map.of(jar,
                new JavaDependencyInputs.ModuleIdentity("build.tool.identity", "1")));
        for (String name : List.of("fixture", "\"example:fixture\"", "maven:\"example:fixture\"", "fixture.java", "build.tool.identity"))
            succeeds(inputs, "import " + name + " \"1\";", "import fixture { answer } shared void run() { print(answer()); }", "42\n");
        // Two spellings in one compilation must still use the same declaration model.
        succeeds(inputs, "import fixture \"1\"; import \"example:fixture\" \"1\";",
                "import fixture { answer } shared void run() { print(answer()); }", "42\n");
    }

    @Test void plainArtifactsHaveCoordinatesAndAutomaticOrFilenameNames() throws Exception {
        Path classes = javaClasses("plain", "plainapi.Api", "package plainapi; public class Api { public static long answer(){return 42;} }", null, List.of());
        Path plain = jar(classes, "plain-api-1.jar", null, Map.of());
        succeeds(new JavaDependencyInputs(List.of(plain)), "import plain.api \"1\";",
                "import plainapi { Api } shared void run() { print(Api.answer()); }", "42\n");
        Path pom = jar(classes, "renamed-1.jar", "advertised.api", Map.of(
                "META-INF/maven/example/plain/pom.properties", "groupId=example\nartifactId=plain\nversion=1\n",
                "META-INF/maven/example/plain/pom.xml", "<project><groupId>example</groupId><artifactId>plain</artifactId><version>1</version></project>"));
        for (String name : List.of("advertised.api", "\"example:plain\"", "maven:example:\"plain\""))
            succeeds(new JavaDependencyInputs(List.of(pom)), "import " + name + " \"1\";",
                    "import plainapi { Api } shared void run() { print(Api.answer()); }", "42\n");
    }

    @Test void unnamedJavaDirectoriesDoNotBypassNamedModuleImports() throws Exception {
        Path classes = javaClasses("unnamed", "plainapi.Api", "package plainapi; public class Api { public static long answer(){return 42;} }", null, List.of());
        rejectsHiddenPackage(new JavaDependencyInputs(List.of(classes)), "", "plainapi", "Api");
        succeeds(new JavaDependencyInputs(List.of(classes), Map.of(classes, new JavaDependencyInputs.ModuleIdentity("example:plain", "1"))),
                "import \"example:plain\" \"1\";", "import plainapi { Api } shared void run() { print(Api.answer()); }", "42\n");
    }

    @Test void pomDependenciesArePrivateEvenWhenBothArtifactsAreExplicitInputs() throws Exception {
        Path b = jar(javaClasses("b", "bapi.B", "package bapi; public class B { public static long answer(){return 42;} }", null, List.of()),
                "dependency-1.jar", "dependency.api", Map.of("META-INF/maven/example/b/pom.properties", "groupId=example\nartifactId=b\nversion=1\n"));
        Path a = jar(javaClasses("a", "aapi.A", "package aapi; public class A { public static long answer(){return bapi.B.answer();} }", null, List.of(b)),
                "wrapper-1.jar", "wrapper.api", Map.of(
                        "META-INF/maven/example/a/pom.properties", "groupId=example\nartifactId=a\nversion=1\n",
                        "META-INF/maven/example/a/pom.xml", """
                        <project><properties><dependency.version>1</dependency.version></properties><dependencies><dependency>
                        <groupId>example</groupId><artifactId>b</artifactId><version>${dependency.version}</version>
                        </dependency></dependencies></project>
                        """));
        var inputs = new JavaDependencyInputs(List.of(a, b));
        for (String name : List.of("wrapper.api", "\"example:a\"", "maven:\"example:a\"")) {
            String imports = "import " + name + " \"1\";";
            succeeds(inputs, imports, "import aapi { A } shared void run() { print(A.answer()); }", "42\n");
            rejectsHiddenPackage(inputs, imports, "bapi", "B");
            succeeds(inputs, imports + " import \"example:b\" \"1\";",
                    "import bapi { B } shared void run() { print(B.answer()); }", "42\n");
        }
    }

    @Test void javaRequiresTransitiveExportsButOrdinaryRequiresDoesNot() throws Exception {
        Path b = jar(javaClasses("modb", "bapi.B", "package bapi; public class B { public static long answer(){return 42;} }",
                "module dependency.api { exports bapi; }", List.of()), "dependency-1.jar", null, Map.of());
        for (boolean shared : List.of(false, true)) {
            Path a = jar(javaClasses("moda" + shared, "aapi.A", "package aapi; public class A { public static long answer(){return bapi.B.answer();} }",
                    "module wrapper.api { requires " + (shared ? "transitive " : "") + "dependency.api; exports aapi; }", List.of(b)),
                    "wrapper-" + (shared ? "shared" : "private") + "-1.jar", null,
                    Map.of("META-INF/maven/example/a/pom.properties", "groupId=example\nartifactId=a\nversion=1\n"));
            var inputs = new JavaDependencyInputs(List.of(a, b));
            for (String name : List.of("wrapper.api", "\"example:a\"")) {
                String imports = "import " + name + " \"1\";";
                succeeds(inputs, imports, "import aapi { A } shared void run() { print(A.answer()); }", "42\n");
                if (shared) succeeds(inputs, imports, "import bapi { B } shared void run() { print(B.answer()); }", "42\n");
                else rejectsHiddenPackage(inputs, imports, "bapi", "B");
            }
        }
    }

    @Test void ceylonSharedImportsKeepTheirMeaningThroughCoordinateAliases() throws Exception {
        Path b = temp.resolve("base.jar");
        var produced = CeylonJvmCompiler.compileLibrary(List.of(
                new SourceUnit("module.ceylon", "base", "module base \"1\" {}"),
                new SourceUnit("package.ceylon", "base", "shared package base;"),
                new SourceUnit("answer.ceylon", "base", "shared Integer answer() => 42;")), RuntimeTestInputs.libraryOptions(b, JavaDependencyInputs.empty()));
        assertTrue(produced.successful(), produced.diagnostics().toString());
        for (boolean shared : List.of(false, true)) {
            Path a = temp.resolve("wrapper" + shared + ".jar");
            var result = CeylonJvmCompiler.compileLibrary(List.of(
                    new SourceUnit("module.ceylon", "wrapper", "module wrapper \"1\" { " + (shared ? "shared " : "") + "import base \"1\"; }"),
                    new SourceUnit("package.ceylon", "wrapper", "shared package wrapper;")),
                    RuntimeTestInputs.libraryOptions(a, new JavaDependencyInputs(List.of(b))));
            assertTrue(result.successful(), result.diagnostics().toString());
            a = repack(a, "alias" + shared + "-1.jar", null, Map.of("META-INF/maven/example/wrapper/pom.properties", "groupId=example\nartifactId=wrapper\nversion=1\n"));
            var inputs = new JavaDependencyInputs(List.of(a, b));
            String imports = "import \"example:wrapper\" \"1\";";
            if (shared) succeeds(inputs, imports, "import base { answer } shared void run() { print(answer()); }", "42\n");
            else rejectsHiddenPackage(inputs, imports, "base", "answer");
        }
    }

    private List<SourceUnit> application(String imports, String body) {
        return List.of(new SourceUnit("module.ceylon", "app", "native(\"jvm\") module app \"1\" { " + imports + " }"), new SourceUnit("run.ceylon", "app", body));
    }
    private void succeeds(JavaDependencyInputs inputs, String imports, String body, String expected) throws Exception {
        Path output = temp.resolve("output" + sequence++);
        var result = CeylonJvmCompiler.compile(application(imports, body), RuntimeTestInputs.options(new EntryPoint("app", "run"), output, inputs));
        assertTrue(result.successful(), result.diagnostics().toString());
        var paths = new ArrayList<>(inputs.classPath()); paths.add(output.resolve("classes"));
        Path log = temp.resolve("run" + sequence + ".log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin/java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-cp",
                String.join(File.pathSeparator, RuntimeTestInputs.classPath(paths).stream().map(Path::toString).toList()), result.mainClass())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS));
            String text = Files.readString(log).replace("\r\n", "\n");
            assertEquals(0, process.exitValue(), text); assertEquals(expected, text);
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }
    private void rejectsHiddenPackage(JavaDependencyInputs inputs, String imports, String pkg, String member) throws Exception {
        var result = CeylonJvmCompiler.compile(application(imports, "import " + pkg + " { " + member + " } shared void run() {}"),
                RuntimeTestInputs.options(new EntryPoint("app", "run"), temp.resolve("invalid" + sequence++), inputs));
        assertFalse(result.successful());
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.message().contains("package") && d.message().contains(pkg)), result.diagnostics().toString());
    }
    private Path javaClasses(String label, String name, String code, String module, List<Path> dependencies) throws IOException {
        Path root = Files.createDirectories(temp.resolve(label)), output = Files.createDirectories(root.resolve("classes"));
        Path source = root.resolve(name.substring(name.lastIndexOf('.') + 1) + ".java"); Files.writeString(source, code);
        var args = new ArrayList<>(List.of("-proc:none", "-d", output.toString()));
        if (!dependencies.isEmpty()) args.addAll(List.of(module == null ? "-cp" : "--module-path", String.join(File.pathSeparator, dependencies.stream().map(Path::toString).toList())));
        if (module != null) {
            Path descriptor = root.resolve("module-info.java"); Files.writeString(descriptor, module);
            args.addAll(List.of("--module-version", "1", descriptor.toString()));
        }
        args.add(source.toString());
        var log = new ByteArrayOutputStream();
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, log, log, args.toArray(String[]::new)), log.toString());
        return output;
    }
    private Path repack(Path original, String name, String automatic, Map<String, String> metadata) throws IOException {
        Path classes = Files.createDirectories(temp.resolve("unpack" + sequence++));
        try (var input = new JarFile(original.toFile())) {
            // The fixture advertises an automatic-module identity; an explicit
            // descriptor would take precedence over Automatic-Module-Name.
            for (var entry : input.stream().filter(e -> !e.isDirectory() && !e.getName().equals("META-INF/MANIFEST.MF")
                    && (automatic == null || !e.getName().equals("module-info.class"))).toList()) {
                Path file = classes.resolve(entry.getName()); Files.createDirectories(file.getParent());
                try (var stream = input.getInputStream(entry)) { Files.copy(stream, file); }
            }
        }
        return jar(classes, name, automatic, metadata);
    }
    private Path jar(Path classes, String name, String automatic, Map<String, String> metadata) throws IOException {
        Path output = temp.resolve(name);
        var manifest = new Manifest(); manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
        if (automatic != null) manifest.getMainAttributes().putValue("Automatic-Module-Name", automatic);
        try (var jar = new JarOutputStream(Files.newOutputStream(output), manifest); var walk = Files.walk(classes)) {
            for (var file : walk.filter(Files::isRegularFile).sorted().toList()) {
                jar.putNextEntry(new JarEntry(classes.relativize(file).toString().replace('\\', '/'))); Files.copy(file, jar); jar.closeEntry();
            }
            for (var entry : metadata.entrySet()) {
                jar.putNextEntry(new JarEntry(entry.getKey())); jar.write(entry.getValue().getBytes(java.nio.charset.StandardCharsets.UTF_8)); jar.closeEntry();
            }
        }
        return output;
    }
}
