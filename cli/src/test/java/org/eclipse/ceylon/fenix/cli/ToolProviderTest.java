package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarFile;
import org.eclipse.ceylon.compiler.java.runtime.tools.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ToolProviderTest {
    @TempDir Path temp;
    private Path source(String name, String content) throws IOException {
        Path path = temp.resolve("source/" + name); Files.createDirectories(path.getParent());
        return Files.writeString(path, content);
    }
    private CompilerOptions options() {
        var options = new CompilerOptions(); options.setWorkingDirectory(temp.toFile());
        options.setRuntimeDirectory(new File(System.getenv("FENIX_RUNTIME_LIB"))); return options;
    }
    static class Listener implements CompilationListener {
        final List<String> errors = new ArrayList<>(), modules = new ArrayList<>();
        @Override public void error(File file, long line, long column, String message) { errors.add(message); }
        @Override public void warning(File file, long line, long column, String message) {}
        @Override public void moduleCompiled(String name, String version) { modules.add(name + "/" + version); }
    }
    @Test void compileWithListenerAndRecompile() throws Exception {
        source("hello/module.ceylon", "module hello \"1.0\" {}");
        source("hello/run.ceylon", "shared void run() { print(\"hello\"); }");
        var listener = new Listener(); var options = options(); options.addModule("hello");
        var compiler = CeylonToolProvider.getCompiler(Backend.Java);
        assertTrue(compiler.compile(options, listener), listener.errors.toString());
        assertEquals(List.of("hello/1.0"), listener.modules);
        try (var jar = new JarFile(temp.resolve("modules/hello.jar").toFile())) {
            assertNotNull(jar.getEntry("module-info.class"));
            assertNotNull(jar.getEntry("META-INF/maven/hello/hello/pom.properties"));
        }
        assertTrue(compiler.compile(options, new Listener()));
    }
    @Test void invalidSourceReportsLocationsAndDoesNotPublish() throws Exception {
        source("broken/module.ceylon", "module broken \"1.0\" {}");
        source("broken/run.ceylon", "shared void run() { missing(); }");
        var listener = new Listener() {
            @Override public void error(File file, long line, long column, String message) {
                super.error(file, line, column, message); assertNotNull(file); assertTrue(line > 0);
            }
        };
        assertFalse(CeylonToolProvider.getCompiler().compile(options(), listener));
        assertFalse(listener.errors.isEmpty()); assertTrue(listener.modules.isEmpty());
        assertFalse(Files.exists(temp.resolve("modules/broken.jar")));
    }
    @Test void selectionIgnoresUnselectedProgramsAndBundlesJavaHelpers() throws Exception {
        source("hello/module.ceylon", "native(\"jvm\") module hello \"1.0\" { import java.base \"25\"; }");
        source("hello/Helper.java", "package hello; public class Helper { public static long number() { return 42; } }");
        source("hello/run.ceylon", "shared void run() { print(Helper.number()); }");
        source("broken/module.ceylon", "module broken \"1.0\" {}");
        source("broken/run.ceylon", "shared void run() { missing(); }");
        var options = options(); options.addModule("hello"); var listener = new Listener();
        assertTrue(CeylonToolProvider.getCompiler().compile(options, listener), listener.errors.toString());
        try (var jar = new JarFile(temp.resolve("modules/hello.jar").toFile())) { assertNotNull(jar.getEntry("hello/Helper.class")); }
        assertFalse(Files.exists(temp.resolve("modules/broken.jar")));
    }
    @Test void descriptionNeedsNoRuntimeOrDependencies() throws Exception {
        Path file = source("demo/module.ceylon", """
                native("jvm") module demo "1.0" {
                    shared import absent.library "2";
                    optional import maven:"org.example:library" "3";
                    native("jvm") import java.base "25";
                }
                """);
        var description = ModuleDescriptors.read(file);
        assertEquals("demo:demo:1.0", description.coordinates());
        assertEquals(List.of("jvm"), description.nativeBackends());
        assertTrue(description.imports().get(0).shared());
        var coordinates = description.imports().get(1);
        assertEquals("org.example:library", coordinates.name());
        assertTrue(coordinates.optional()); assertEquals(ModuleDescriptors.ImportKind.COORDINATES, coordinates.kind());
        assertEquals(List.of("jvm"), description.imports().get(2).nativeBackends());
    }
}
