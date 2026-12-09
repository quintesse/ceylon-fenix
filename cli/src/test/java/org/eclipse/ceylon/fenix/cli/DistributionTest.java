package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("distribution")
class DistributionTest {
    @TempDir Path temp;
    Path home;
    @BeforeEach void unpack() throws Exception {
        home = DistributionProcess.unpack(Path.of(System.getProperty("ceylon.distribution.zip")), temp.resolve("installed ceylon"));
        // Guard against accidentally shipping ignored IDE class output from cli/bin.
        try (var files = Files.walk(home.resolve("bin"))) {
            assertEquals(Set.of("ceylon", "ceylon.bat"), files.filter(Files::isRegularFile)
                    .map(p -> home.resolve("bin").relativize(p).toString()).collect(java.util.stream.Collectors.toSet()));
        }
    }
    private Path source(Path project, String name, String content) throws IOException {
        Path path = project.resolve("source/" + name); Files.createDirectories(path.getParent()); return Files.writeString(path, content);
    }
    private DistributionProcess.Result command(Path project, String... args) throws Exception {
        var result = DistributionProcess.run(home, project, true, List.of(args));
        assertEquals(0, result.exit(), () -> Arrays.toString(args) + "\n" + result.out() + result.err());
        assertTrue(result.err().isEmpty(), result.err()); return result;
    }
    @Test void applicationInheritsConfiguredStreamEncodings() throws Exception {
        source(temp, "hello/module.ceylon", "module hello \"1.0\" {}");
        source(temp, "hello/run.ceylon", "shared void run() { print(\"Fénix🙂\"); process.writeErrorLine(\"Ω\"); }");
        command(temp, "compile", "hello");
        Path out = temp.resolve("utf16.out"), err = temp.resolve("utf16.err");
        var builder = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Dstdout.encoding=UTF-16LE", "-Dstderr.encoding=UTF-16LE",
                "-Dceylon.home=" + home, "-Dceylon.runtime.lib=" + home.resolve("lib"),
                "-cp", home.resolve("lib") + File.separator + "*", "org.eclipse.ceylon.common.tools.CeylonTool", "run", "hello")
                .directory(temp.toFile()).redirectOutput(out.toFile()).redirectError(err.toFile());
        for (String key : List.of("CLASSPATH", "FENIX_RUNTIME_LIB", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS"))
            builder.environment().remove(key);
        var process = builder.start();
        try {
            assertTrue(process.waitFor(45, java.util.concurrent.TimeUnit.SECONDS));
            assertEquals(0, process.exitValue());
            assertEquals("Fénix🙂\n", Files.readString(out, java.nio.charset.StandardCharsets.UTF_16LE).replace("\r\n", "\n"));
            assertEquals("Ω\n", Files.readString(err, java.nio.charset.StandardCharsets.UTF_16LE).replace("\r\n", "\n"));
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }
    @Test void helloBothPathsAlternateEntryArgumentsAndPlainJava() throws Exception {
        source(temp, "hello/module.ceylon", "module hello \"1.0\" {}");
        source(temp, "hello/run.ceylon", """
                shared void run() { print("Hello, World!"); }
                shared void greet() { for (arg in process.arguments) { print("[" + arg + "]"); } }
                """);
        assertTrue(command(temp, "compile", "hello").out().startsWith("Compiled hello/1.0 ->"));
        assertEquals("Hello, World!\n", command(temp, "run", "hello/1.0").out());
        assertEquals("Hello, World!\n", command(temp, "run", "--classpath-mode", "-cp", "modules/hello.jar", "hello").out());
        assertEquals("[Fénix🙂]\n[]\n[-cp]\n[--help]\n[hello world!]\n", command(temp, "run", "--run", "greet", "hello", "Fénix🙂", "", "-cp", "--help", "hello world!").out());
        var plain = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-p", temp.resolve("modules") + File.pathSeparator + home.resolve("lib"), "-m", "hello/hello.run_")
                .redirectErrorStream(true).start();
        assertEquals("Hello, World!\n", new String(plain.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).replace("\r\n", "\n"));
        assertEquals(0, plain.waitFor());
    }
    @Test void mixedSourcesWithTypedCycleEncodingAndJavaOnlyPackage() throws Exception {
        Path descriptor = source(temp, "mixed/module.ceylon", "");
        Path program = source(temp, "mixed/run.ceylon", "");
        Path helper = source(temp, "mixed/api/Helper.java", "");
        Files.writeString(descriptor, "native(\"jvm\") module mixed \"1\" { import java.base \"25\"; }", java.nio.charset.StandardCharsets.UTF_16);
        Files.writeString(program, "import mixed.api { Helper } shared class Box(shared Integer number) {} shared void run() { print(Helper.echo(Box(42)).number); print(Helper.message()); }", java.nio.charset.StandardCharsets.UTF_16);
        Files.writeString(helper, "/* handwritten */ package mixed.api; import mixed.Box; public class Helper { public static Box echo(Box b) { return b; } public static String message() { return \"Café\"; } }", java.nio.charset.StandardCharsets.UTF_16);
        Path defaultProgram = source(temp, "run.ceylon", "");
        Path defaultJava = source(temp, "Helper.java", "");
        Files.writeString(defaultProgram, "shared Integer number() => 41; shared void run() { print(Helper.number()); }", java.nio.charset.StandardCharsets.UTF_16);
        Files.writeString(defaultJava, "public class Helper { public static long number() { return number_.number()+2; } }", java.nio.charset.StandardCharsets.UTF_16);
        command(temp, "compile", "--encoding", "UTF-16", "mixed", "default");
        assertEquals("43\n", command(temp, "run", "default").out());
        assertEquals("42\nCafé\n", command(temp, "run", "mixed").out());
        assertEquals("42\nCafé\n", command(temp, "run", "--classpath-mode", "-cp", "modules/mixed.jar", "mixed").out());
    }
    @Test void explicitJavaLibraryDependency() throws Exception {
        Path javaSource = temp.resolve("java/api/Answer.java"); Files.createDirectories(javaSource.getParent());
        Files.writeString(javaSource, "package api; public class Answer { public static long answer() { return 42; } }");
        Path classes = temp.resolve("java-classes"); Files.createDirectory(classes);
        assertEquals(0, javax.tools.ToolProvider.getSystemJavaCompiler().run(null, null, null, "-d", classes.toString(), javaSource.toString()));
        Path library = temp.resolve("answer.jar");
        var manifest = new Manifest(); manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
        manifest.getMainAttributes().putValue("Automatic-Module-Name", "answer.api");
        try (var jar = new JarOutputStream(Files.newOutputStream(library), manifest)) {
            jar.putNextEntry(new JarEntry("api/Answer.class")); jar.write(Files.readAllBytes(classes.resolve("api/Answer.class"))); jar.closeEntry();
            jar.putNextEntry(new JarEntry("META-INF/maven/fixture/answer/pom.properties"));
            jar.write("groupId=fixture\nartifactId=answer\nversion=1\n".getBytes(java.nio.charset.StandardCharsets.UTF_8)); jar.closeEntry();
        }
        source(temp, "app/module.ceylon", "native(\"jvm\") module app \"1\" { import \"fixture:answer\" \"1\"; }");
        source(temp, "app/run.ceylon", "import api { Answer } shared void run() { print(Answer.answer()); }");
        command(temp, "compile", "-cp", library.toString(), "app");
        assertEquals("42\n", command(temp, "run", "-p", "modules" + File.pathSeparator + library, "app").out());
        assertEquals("42\n", command(temp, "run", "--classpath-mode", "-cp", "modules/app.jar" + File.pathSeparator + library, "app").out());
        assertEquals("42\n", command(temp, "run", "-cp", "modules/app.jar" + File.pathSeparator + library, "app").out());
        command(temp, "compile", "-p", library.toString(), "app");
    }
    @Test void twoModulesBatchAndSeparateCompilationWithMetamodel() throws Exception {
        source(temp, "lib/module.ceylon", "module lib \"1\" {}");
        source(temp, "lib/package.ceylon", "shared package lib;");
        source(temp, "lib/message.ceylon", "shared String message = \"from library\";");
        source(temp, "app/module.ceylon", "module app \"1\" { import lib \"1\"; }");
        source(temp, "app/run.ceylon", """
                import lib { message }
                import ceylon.language.meta { modules }
                shared void run() { print(message); assert (exists m=modules.find("lib", "1")); print(m.name); }
                """);
        command(temp, "compile", "lib", "app");
        assertEquals("from library\nlib\n", command(temp, "run", "app").out());
        command(temp, "compile", "-p", "modules/lib.jar", "app");
        command(temp, "compile", "-p", "modules", "app");
        assertEquals("from library\nlib\n", command(temp, "run", "--classpath-mode", "-cp", "modules/app.jar" + File.pathSeparator + "modules/lib.jar", "app").out());
    }
    @Test void encodingAndProgramExitStatus() throws Exception {
        Path descriptor = source(temp, "app/module.ceylon", "");
        Path program = source(temp, "app/run.ceylon", "");
        Files.writeString(descriptor, "module app \"1\" {}", java.nio.charset.StandardCharsets.UTF_16);
        Files.writeString(program, "shared void run() { print(\"Café\"); process.exit(7); }", java.nio.charset.StandardCharsets.UTF_16);
        command(temp, "compile", "--encoding", "UTF-16", "app");
        assertTrue(command(temp, "describe", "--encoding", "UTF-16").out().contains("module app/1"));
        var result = DistributionProcess.run(home, temp, true, List.of("run", "app"));
        assertEquals(7, result.exit()); assertEquals("Café\n", result.out());
        assertTrue(result.err().contains("Program exited with code 7"));
        var badJvmOption = DistributionProcess.run(home, temp, true, List.of("--java=-notAJavaOption", "help"));
        assertNotEquals(0, badJvmOption.exit()); assertTrue(badJvmOption.err().contains("notAJavaOption"));
    }
    @Test void describeHelpArgumentFilesAndDiagnostics() throws Exception {
        source(temp, "app/module.ceylon", "native(\"jvm\") module app \"1\" { shared import absent \"2\"; optional import maven:\"fixture:answer\" \"1\"; }");
        String text = command(temp, "describe").out();
        assertTrue(text.contains("module app/1 (app:app:1) native(jvm)"));
        assertTrue(text.contains("shared import absent/2 [ceylon]"));
        assertTrue(text.contains("optional import fixture:answer/1 [coordinates]"));
        String json = command(temp, "describe", "--json").out();
        assertTrue(json.startsWith("[{\"name\":\"app\",\"version\":\"1\""));
        assertTrue(json.contains("\"kind\":\"coordinates\",\"shared\":false,\"optional\":true"));
        String help = command(temp, "help", "compile").out();
        assertTrue(help.contains("--source")); assertTrue(help.contains("--module-path"));
        assertFalse(help.contains("--rep")); assertFalse(help.contains("--offline"));
        assertEquals(help, command(temp, "compile", "--help").out());
        Files.writeString(temp.resolve("args.txt"), "help compile\n");
        assertEquals(help, command(temp, "@args.txt").out());
        var invalid = DistributionProcess.run(home, temp, true, List.of("compile", "--rep", "somewhere"));
        assertEquals(2, invalid.exit()); assertTrue(invalid.err().contains("--rep"));
        var invalidRun = DistributionProcess.run(home, temp, true, List.of("run", "--rep", "somewhere", "app"));
        assertEquals(2, invalidRun.exit()); assertTrue(invalidRun.err().contains("--rep"));
        assertEquals(3, DistributionProcess.run(home, temp, true, List.of("compiel")).exit());
    }
    @ParameterizedTest @ValueSource(strings={"helloworld", "interop-java", "with-module", "no-module"})
    void originalSample(String sample) throws Exception {
        Path project = home.resolve("samples/" + sample);
        String module = switch (sample) {
            case "helloworld" -> "com.example.helloworld";
            case "interop-java" -> "com.example.interop";
            case "with-module" -> "com.example.withmodule";
            default -> "default";
        };
        String sdk = System.getProperty("ceylon.sample.collection");
        if (sample.equals("with-module")) command(project, "compile", "-p", sdk, module);
        else command(project, "compile", module);
        String output = sample.equals("with-module") ? command(project, "run", "-p", "modules" + File.pathSeparator + sdk, module).out()
                : command(project, "run", module).out();
        switch (sample) {
            case "helloworld" -> assertEquals("Hello, World!\n", output);
            case "interop-java" -> assertEquals("Hello, World!\nHello again, World!\n", output);
            case "no-module" -> assertEquals("Look, Ma! No module!\n", output);
            default -> {
                assertEquals(21, output.lines().count(), output);
                assertTrue(output.lines().findFirst().orElseThrow().startsWith("a->"), output);
                assertTrue(output.contains("adipiscing"), output);
            }
        }
    }
}
