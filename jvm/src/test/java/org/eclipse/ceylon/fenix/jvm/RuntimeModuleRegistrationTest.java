package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.jar.*;
import javax.tools.ToolProvider;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class RuntimeModuleRegistrationTest {
    @TempDir Path temp;

    @Test void plainJavaDiscoversTheSameCeylonAndJavaGraphOnBothPaths() throws Exception {
        Path java = javaLibrary();
        Path dependency = temp.resolve("dependency.jar");
        var produced = CeylonJvmCompiler.compileLibrary(List.of(
                unit("module.ceylon", "dependency", "module dependency \"1\" {}"),
                unit("package.ceylon", "dependency", "shared package dependency;"),
                unit("token.ceylon", "dependency", "shared class Token() {} shared String message() => \"ceylon\";")),
                RuntimeTestInputs.libraryOptions(dependency, JavaDependencyInputs.empty()));
        assertTrue(produced.successful(), produced.diagnostics().toString());
        Path app = temp.resolve("application.jar");
        var result = CeylonJvmCompiler.compileLibrary(List.of(
                unit("module.ceylon", "application", "native(\"jvm\") module application \"1\" { import dependency \"1\"; import fixture.java \"1\"; }"),
                unit("package.ceylon", "application", "shared package application;"),
                unit("run.ceylon", "application", """
                    import ceylon.language.meta { modules, type }
                    import dependency { Token, message }
                    import fixture.api { Api }
                    shared interface Greeting { shared formal String text; }
                    service(`interface Greeting`)
                    shared class Greeter() satisfies Greeting { shared actual String text => "service"; }
                    shared void run() {
                        assert(exists own = modules.find("application", "1"));
                        assert(exists greeter = own.findServiceProviders(`Greeting`).first);
                        assert(greeter.text == "service");
                        assert(exists dependencyModule = modules.find("dependency", "1"));
                        assert(exists javaModule = modules.find("example:api", "1"));
                        for (dependencyImport in javaModule.dependencies) {
                            assert(exists imported = modules.find(dependencyImport.name, dependencyImport.version));
                        }
                        assert(`class Token`.containingPackage.container == dependencyModule);
                        assert(type(Api()).declaration.containingPackage.container == javaModule);
                        print(message() + ":" + Api().message + ":" + own.name);
                    }
                    """)), RuntimeTestInputs.libraryOptions(app, new JavaDependencyInputs(List.of(dependency, java))));
        assertTrue(result.successful(), result.diagnostics().toString());
        var graph = org.eclipse.ceylon.model.loader.RuntimeModuleGraph.read(
                RuntimeTestInputs.classPath(List.of(app, dependency, java)), getClass().getClassLoader());
        assertTrue(graph.stream().noneMatch(r -> r.artifact().name().equals("default")),
                "runtime implementation classes belong to ceylon.language, not an anonymous module");
        for (boolean modular : List.of(false, true))
            run(List.of(app, dependency, java), modular, "application/application.run_", "ceylon:java:application\n");
        // Classpath discovery must not depend on a JPMS descriptor.
        Path classes = Files.createDirectory(temp.resolve("app-without-module-info"));
        try (var jar = new JarFile(app.toFile())) {
            for (var entry : jar.stream().filter(e -> !e.isDirectory() && !e.getName().equals("module-info.class")).toList()) {
                Path file = classes.resolve(entry.getName()); Files.createDirectories(file.getParent());
                try (var in = jar.getInputStream(entry)) { Files.copy(in, file); }
            }
        }
        run(List.of(classes, dependency, java), false, "application.run_", "ceylon:java:application\n");
    }

    @Test void hostCanResetDiscoveryAndRegisterAnExplicitGraph() throws Exception {
        Path app = temp.resolve("embedded.jar");
        var produced = CeylonJvmCompiler.compileLibrary(List.of(
                unit("module.ceylon", "embedded", "module embedded \"1\" {}"),
                unit("token.ceylon", "embedded", "shared class Token() {}")),
                RuntimeTestInputs.libraryOptions(app, JavaDependencyInputs.empty()));
        assertTrue(produced.successful(), produced.diagnostics().toString());
        Path host = temp.resolve("Host.java"), classes = Files.createDirectory(temp.resolve("host"));
        Files.writeString(host, """
                import java.nio.file.*;
                import java.util.*;
                import org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel;
                import org.eclipse.ceylon.model.loader.RuntimeModuleGraph;
                public class Host {
                    public static void main(String[] args) throws Exception {
                        Metamodel.resetModuleManager();
                        var graph = RuntimeModuleGraph.read(Arrays.stream(args).map(Path::of).toList(), Host.class.getClassLoader());
                        Metamodel.registerModuleGraph(graph);
                        Metamodel.registerModuleGraph(graph); // Idempotent installation.
                        var module = Metamodel.getModuleManager().findLoadedModule("embedded", "1");
                        if (module == null || !module.isAvailable()) throw new AssertionError("missing module");
                        var declaration = Metamodel.getOrCreateMetamodel(Class.forName("embedded.Token"));
                        if (!declaration.getQualifiedName().equals("embedded::Token")) throw new AssertionError(declaration);
                        System.out.println("explicit graph");
                    }
                }
                """);
        var inputs = RuntimeTestInputs.classPath(List.of(app));
        String cp = String.join(File.pathSeparator, inputs.stream().map(Path::toString).toList());
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-proc:none", "-cp", cp,
                "-d", classes.toString(), host.toString()));
        // An explicit host graph must not scan unrelated classpath metadata.
        Path ignored = temp.resolve("ignored-extra.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(ignored))) {
            out.putNextEntry(new JarEntry("META-INF/maven/ignored/extra/pom.xml"));
            out.write("<project><unclosed>".getBytes(java.nio.charset.StandardCharsets.UTF_8)); out.closeEntry();
        }
        Path log = temp.resolve("embedding.log");
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin/java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-cp",
                classes + File.pathSeparator + cp + File.pathSeparator + ignored, "Host"));
        inputs.forEach(path -> command.add(path.toString()));
        var process = new ProcessBuilder(command).directory(temp.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS));
            assertEquals(0, process.exitValue(), Files.readString(log));
            assertEquals("explicit graph\n", Files.readString(log).replace("\r\n", "\n"));
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }

    @Test void anonymousJarAndClassDirectoryDiscoverTheDefaultModule() throws Exception {
        var sources = List.of(unit("run.ceylon", "", """
                import ceylon.language.meta { modules }
                shared class Token() {}
                shared void run() {
                    assert(exists defaultModule = modules.default);
                    assert(`class Token`.containingPackage.container == defaultModule);
                    print(defaultModule.name);
                }
                """));
        Path jar = temp.resolve("anonymous.jar");
        var library = CeylonJvmCompiler.compileLibrary(sources, RuntimeTestInputs.libraryOptions(jar, JavaDependencyInputs.empty()));
        assertTrue(library.successful(), library.diagnostics().toString());
        run(List.of(jar), false, "run_", "default\n");
        Path output = temp.resolve("directory");
        var executable = CeylonJvmCompiler.compile(sources, RuntimeTestInputs.options(new EntryPoint("", "run"), output, JavaDependencyInputs.empty()));
        assertTrue(executable.successful(), executable.diagnostics().toString());
        run(List.of(output.resolve("classes")), false, "run_", "default\n");
    }

    private SourceUnit unit(String name, String pkg, String text) { return new SourceUnit(name, pkg, text); }
    private Path javaLibrary() throws Exception {
        Path source = temp.resolve("Api.java"), descriptor = temp.resolve("module-info.java");
        Files.writeString(source, "package fixture.api; public class Api { public Api() {} public String getMessage() { return \"java\"; } }");
        Files.writeString(descriptor, "module fixture.java { exports fixture.api; opens fixture.api to ceylon.language, org.eclipse.ceylon.model; }");
        Path classes = Files.createDirectory(temp.resolve("java-classes"));
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-proc:none", "--module-version", "1",
                "-d", classes.toString(), source.toString(), descriptor.toString()));
        Path jar = temp.resolve("java-api.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(jar)); var files = Files.walk(classes)) {
            for (var file : files.filter(Files::isRegularFile).toList()) {
                out.putNextEntry(new JarEntry(classes.relativize(file).toString().replace('\\', '/')));
                Files.copy(file, out); out.closeEntry();
            }
            out.putNextEntry(new JarEntry("META-INF/maven/example/api/pom.properties"));
            out.write("groupId=example\nartifactId=api\nversion=1\n".getBytes(java.nio.charset.StandardCharsets.UTF_8)); out.closeEntry();
        }
        return jar;
    }
    private void run(List<Path> inputs, boolean modular, String entry, String expected) throws Exception {
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin/java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8"));
        String path = String.join(File.pathSeparator, RuntimeTestInputs.classPath(inputs).stream().map(Path::toString).toList());
        command.addAll(modular ? List.of("-p", path, "-m", entry)
                : List.of("-cp", path, entry.substring(entry.indexOf('/') + 1)));
        Path log = temp.resolve("run-" + UUID.randomUUID() + ".log");
        var process = new ProcessBuilder(command).directory(temp.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS));
            String text = Files.readString(log).replace("\r\n", "\n");
            assertEquals(0, process.exitValue(), text); assertEquals(expected, text);
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }
}
