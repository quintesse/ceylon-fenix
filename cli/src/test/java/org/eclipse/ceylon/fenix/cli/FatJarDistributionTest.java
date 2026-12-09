package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("distribution")
class FatJarDistributionTest {
    @TempDir Path temp;
    Path home;
    @BeforeEach void unpack() throws Exception {
        home = DistributionProcess.unpack(Path.of(System.getProperty("ceylon.distribution.zip")), temp.resolve("installed ceylon"));
    }
    void source(String name, String content) throws Exception {
        Path path = temp.resolve("source/" + name); Files.createDirectories(path.getParent()); Files.writeString(path, content);
    }
    DistributionProcess.Result command(String... args) throws Exception {
        var result = DistributionProcess.run(home, temp, true, List.of(args));
        assertEquals(0, result.exit(), result.out() + result.err()); return result;
    }
    String javaJar(String jar, String... args) throws Exception {
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin/java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-jar", jar));
        command.addAll(List.of(args));
        Path output = temp.resolve("java-output.txt");
        var builder = new ProcessBuilder(command).directory(temp.toFile()).redirectErrorStream(true).redirectOutput(output.toFile());
        for (String key : List.of("CLASSPATH", "FENIX_RUNTIME_LIB", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS")) builder.environment().remove(key);
        var process = builder.start();
        assertTrue(process.waitFor(60, java.util.concurrent.TimeUnit.SECONDS));
        String text = Files.readString(output).replace("\r\n", "\n");
        assertEquals(0, process.exitValue(), text); return text;
    }
    @Test void runnableJarIncludesDependenciesAndReflectiveMetamodel() throws Exception {
        source("lib/module.ceylon", "module lib \"1\" {}");
        source("lib/package.ceylon", "shared package lib;");
        source("lib/message.ceylon", "shared String message() => \"from library\";");
        source("app/module.ceylon", "module app \"2\" { import lib \"1\"; }");
        source("app/run.ceylon", """
                import lib { message }
                import ceylon.language.meta { modules, type }
                shared void run() {
                    print(message());
                    assert (exists m=modules.find("lib", "1")); print(m.name);
                    print(`function message`.name);
                    print(type("text").declaration.name);
                    for (argument in process.arguments) { print("[" + argument + "]"); }
                }
                shared void other() { print("alternate"); }
                """);
        command("compile", "lib", "app");
        assertTrue(command("fat-jar", "--out", "application.jar", "app/2").out().contains("main: app.run_"));
        assertEquals("from library\nlib\nmessage\nString\n[hello world]\n", javaJar("application.jar", "hello world"));
        command("fat-jar", "--run", "other", "app");
        assertEquals("alternate\n", javaJar("app-2.jar"));
        var missing = DistributionProcess.run(home, temp, true, List.of("fat-jar", "-p", "modules/app.jar", "app"));
        assertNotEquals(0, missing.exit()); assertTrue(missing.err().contains("lib"), missing.err());
        var wrongVersion = DistributionProcess.run(home, temp, true, List.of("fat-jar", "app/999"));
        assertNotEquals(0, wrongVersion.exit()); assertTrue(wrongVersion.err().contains("version"), wrongVersion.err());
    }
    @Test void defaultModuleAndServiceResourceMerging() throws Exception {
        source("run.ceylon", "shared void run() { print(\"default jar\"); }");
        command("compile", "default");
        for (int n=1; n<=2; n++) {
            var manifest = new Manifest(); manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
            try (var jar = new JarOutputStream(Files.newOutputStream(temp.resolve("extra" + n + ".jar")), manifest)) {
                jar.putNextEntry(new JarEntry("META-INF/services/example.Service"));
                jar.write(("example.Provider" + n + "\nexample.Shared # comment\n").getBytes(java.nio.charset.StandardCharsets.UTF_8)); jar.closeEntry();
                jar.putNextEntry(new JarEntry("META-INF/OLD.SF")); jar.write(new byte[]{1}); jar.closeEntry();
            }
        }
        command("fat-jar", "-cp", String.join(File.pathSeparator, "modules/default.jar", "extra1.jar", "extra2.jar"), "default");
        assertEquals("default jar\n", javaJar("default.jar"));
        try (var jar = new JarFile(temp.resolve("default.jar").toFile())) {
            assertNull(jar.getEntry("module-info.class")); assertNull(jar.getEntry("META-INF/OLD.SF"));
            String providers = new String(jar.getInputStream(jar.getJarEntry("META-INF/services/example.Service")).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            assertEquals("example.Provider1\nexample.Shared\nexample.Provider2\n", providers);
        }
    }
    @Test void javaDependencyIdentitiesMetamodelAndDescriptorOnlyServicesSurviveMerging() throws Exception {
        Path javaSource = temp.resolve("java/api/Answer.java"); Files.createDirectories(javaSource.getParent());
        Files.writeString(javaSource, """
                package api;
                public class Answer implements Runnable {
                    public void run() {}
                    public static long answer() { return 42; }
                    public static long services() { return java.util.ServiceLoader.load(Runnable.class).stream().count(); }
                }
                """);
        Path descriptor = temp.resolve("java/module-info.java");
        Files.writeString(descriptor, "module answer.api { exports api; uses java.lang.Runnable; provides java.lang.Runnable with api.Answer; }");
        Path classes = Files.createDirectory(temp.resolve("java-classes"));
        assertEquals(0, javax.tools.ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "--release", "25", "--module-version", "1", "-d", classes.toString(), descriptor.toString(), javaSource.toString()));
        Path library = temp.resolve("answer.jar");
        try (var jar = new JarOutputStream(Files.newOutputStream(library))) {
            try (var files = Files.walk(classes)) {
                for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                    jar.putNextEntry(new JarEntry(classes.relativize(file).toString().replace('\\', '/')));
                    jar.write(Files.readAllBytes(file)); jar.closeEntry();
                }
            }
            jar.putNextEntry(new JarEntry("META-INF/maven/fixture/answer/pom.properties"));
            jar.write("groupId=fixture\nartifactId=answer\nversion=1\n".getBytes(java.nio.charset.StandardCharsets.UTF_8)); jar.closeEntry();
        }
        for (String module : List.of("bycoordinates", "byname")) {
            String imported = module.equals("bycoordinates") ? "\"fixture:answer\"" : "answer.api";
            source(module + "/module.ceylon", "native(\"jvm\") module " + module + " \"1\" { import " + imported + " \"1\"; }");
            source(module + "/run.ceylon", """
                    import api { Answer }
                    import ceylon.language.meta { modules, type }
                    shared void run() {
                        print(Answer.answer()); print(Answer.services());
                        assert (exists dependency=modules.find("fixture:answer", "1")); print(dependency.name);
                        print(type(Answer()).declaration.name);
                    }
                    """);
            command("compile", "-p", library.toString(), module);
            String path = temp.resolve("modules") + File.pathSeparator + library;
            assertEquals("42\n1\nfixture:answer\nAnswer\n", command("run", "-p", path, module).out());
            command("fat-jar", "-p", path, "--out", module + ".jar", module);
            assertEquals("42\n1\nfixture:answer\nAnswer\n", javaJar(module + ".jar"));
        }
    }
}
