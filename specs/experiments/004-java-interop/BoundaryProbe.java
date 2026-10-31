// Investigation only: a small input-policy demonstrator, not a production dependency loader.
package org.eclipse.ceylon.fenix.experiments;

import java.io.*;
import java.lang.classfile.ClassFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import javax.lang.model.element.*;
import javax.tools.*;
import com.sun.source.util.JavacTask;
import static org.eclipse.ceylon.fenix.experiments.ModelProbe.require;

public final class BoundaryProbe {
    interface Action { void run() throws Exception; }
    static void rejected(String name, Action action, String expected) throws Exception {
        try { action.run(); } catch (IllegalArgumentException e) {
            require(e.getMessage().contains(expected), e); System.out.println(name + ": " + e.getMessage()); return;
        }
        throw new AssertionError("Expected rejection: " + name);
    }
    static Map<String, Path> index(List<Path> roots) throws Exception {
        var result = new TreeMap<String, Path>(); var canonical = new HashSet<Path>();
        for (Path supplied : roots) {
            Path root = supplied.toRealPath();
            if (!canonical.add(root)) throw new IllegalArgumentException("Duplicate root: " + root);
            if (Files.isDirectory(root)) {
                try (var files = Files.walk(root)) {
                    for (var path : files.filter(p -> p.toString().endsWith(".class")).sorted().toList())
                        add(result, root, root.relativize(path).toString().replace('\\', '/'), Files.readAllBytes(path));
                }
            } else try (var jar = new JarFile(root.toFile(), false)) {
                var manifest = jar.getManifest();
                if (manifest != null) {
                    var attrs = manifest.getMainAttributes();
                    if (attrs.getValue("Class-Path") != null && !attrs.getValue("Class-Path").isBlank())
                        throw new IllegalArgumentException("Manifest Class-Path is unsupported: " + root);
                    if ("true".equalsIgnoreCase(attrs.getValue("Multi-Release")))
                        throw new IllegalArgumentException("Multi-release JAR is unsupported: " + root);
                }
                for (var entry : jar.stream().sorted(Comparator.comparing(JarEntry::getName)).toList()) {
                    if (entry.getName().startsWith("META-INF/versions/"))
                        throw new IllegalArgumentException("Versioned JAR entry is unsupported: " + root);
                    if (entry.getName().endsWith(".class")) try (var stream = jar.getInputStream(entry)) {
                        add(result, root, entry.getName(), stream.readAllBytes());
                    }
                }
            }
        }
        return result;
    }
    static void add(Map<String, Path> index, Path root, String entry, byte[] bytes) {
        if (entry.equals("module-info.class")) throw new IllegalArgumentException("module-info is unsupported: " + root);
        if (bytes.length < 8 || java.nio.ByteBuffer.wrap(bytes).getInt() != 0xCAFEBABE)
            throw new IllegalArgumentException("Malformed classfile: " + entry);
        int major = Short.toUnsignedInt(java.nio.ByteBuffer.wrap(bytes).getShort(6));
        int minor = Short.toUnsignedInt(java.nio.ByteBuffer.wrap(bytes).getShort(4));
        if (major > 69 || minor == 65535)
            throw new IllegalArgumentException("Unsupported classfile version: " + major + "." + minor);
        var model = ClassFile.of().parse(bytes);
        String binary = model.thisClass().asInternalName();
        require(entry.equals(binary + ".class"), "Binary path mismatch " + entry);
        Path previous = index.putIfAbsent(binary, root);
        if (previous != null) throw new IllegalArgumentException("Duplicate binary name " + binary + ": " + previous + " and " + root);
    }
    static void compile(Path destination, List<Path> cp, String name, String code) throws Exception {
        Files.createDirectories(destination);
        var compiler = ToolProvider.getSystemJavaCompiler();
        try (var fm = compiler.getStandardFileManager(null, Locale.ROOT, StandardCharsets.UTF_8)) {
            fm.setLocationFromPaths(StandardLocation.CLASS_PATH, cp);
            fm.setLocationFromPaths(StandardLocation.SOURCE_PATH, List.of());
            fm.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(destination));
            require(compiler.getTask(null, fm, null, List.of("--release", "25", "-proc:none", "-implicit:none"), null,
                    List.of(ModelProbe.source(name.replace('.', '/'), code))).call(), "Fixture javac failed");
        }
    }
    static void jar(Path file, Path classes, String... manifestLines) throws Exception {
        var manifest = new Manifest(); manifest.getMainAttributes().putValue("Manifest-Version", "1.0");
        for (int i=0; i<manifestLines.length; i+=2) manifest.getMainAttributes().putValue(manifestLines[i], manifestLines[i+1]);
        try (var out = new JarOutputStream(Files.newOutputStream(file), manifest); var files = Files.walk(classes)) {
            for (var path : files.filter(Files::isRegularFile).sorted().toList()) {
                out.putNextEntry(new JarEntry(classes.relativize(path).toString().replace('\\', '/')));
                Files.copy(path, out); out.closeEntry();
            }
        }
    }
    static boolean symbol(List<Path> roots, String name, boolean printMissing) throws Exception {
        var compiler = ToolProvider.getSystemJavaCompiler(); var diagnostics = new DiagnosticCollector<JavaFileObject>();
        try (var fm = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            fm.setLocationFromPaths(StandardLocation.CLASS_PATH, roots);
            fm.setLocationFromPaths(StandardLocation.SOURCE_PATH, List.of());
            fm.setLocationFromPaths(StandardLocation.ANNOTATION_PROCESSOR_PATH, List.of());
            var task = (JavacTask) compiler.getTask(null, fm, diagnostics,
                    List.of("--release", "25", "-proc:none", "-implicit:none"), null,
                    List.of(ModelProbe.source("BoundaryAnchor", "class BoundaryAnchor {}")));
            task.parse(); task.analyze();
            var cls = task.getElements().getTypeElement(name);
            if (printMissing) {
                var method = cls.getEnclosedElements().stream().filter(e -> e.getSimpleName().contentEquals("missing")).findFirst().orElseThrow();
                var type = ((ExecutableElement)method).getReturnType();
                System.out.println("missing-reference mirror: " + type + " kind=" + type.getKind());
                // Checking only a return-kind enum is insufficient: resolution itself must be checked.
                require(task.getElements().getTypeElement("absent.Gone") == null, "Unexpected missing class");
                System.out.println("missing-reference explicit lookup: absent.Gone unavailable; reject before adaptation");
            }
            return cls != null;
        }
    }
    public static void main(String[] args) throws Exception {
        Path out = Files.createDirectories(Path.of(args[0])); Path dependency = Path.of(args[1]); Path ordinaryJar = Path.of(args[2]);
        require(index(List.of(dependency)).size() == 4, "Fixture directory index");
        require(index(List.of(ordinaryJar)).size() == 4, "Fixture JAR index");
        rejected("duplicate roots", () -> index(List.of(dependency, dependency.resolve("."))), "Duplicate root");
        rejected("ambiguous binary", () -> index(List.of(dependency, ordinaryJar)), "Duplicate binary name");
        require(!symbol(List.of(), "demo.Numbers", false), "Ambient launcher classpath leaked");
        System.out.println("explicit empty classpath: demo.Numbers absent despite launcher classpath");
        Path hidden = out.resolve("hidden");
        compile(hidden, List.of(), "hidden.Helper", "package hidden; public final class Helper { public static long value(){return 42;} }");
        jar(out.resolve("hidden.jar"), hidden);
        Path linked = out.resolve("linked.jar"); jar(linked, dependency, "Class-Path", "hidden.jar");
        require(symbol(List.of(linked), "hidden.Helper", false), "Expected javac manifest expansion was not observed");
        System.out.println("CONTROL: standard javac silently follows manifest Class-Path");
        rejected("manifest boundary", () -> index(List.of(linked)), "Manifest Class-Path");
        Path sourceOnly = Files.createDirectories(out.resolve("source-only/hidden"));
        Files.writeString(sourceOnly.resolve("SourceOnly.java"), "package hidden; public class SourceOnly {}");
        require(!symbol(List.of(sourceOnly.getParent()), "hidden.SourceOnly", false), "Implicit source discovery");
        require(!Files.exists(sourceOnly.resolve("SourceOnly.class")), "Implicit class generation");
        System.out.println("explicit empty sourcepath: source-only dependency invisible");
        Path missing = out.resolve("missing"), support = out.resolve("support");
        compile(support, List.of(), "absent.Gone", "package absent; public class Gone {}");
        compile(missing, List.of(support), "broken.Uses", "package broken; public final class Uses { public static absent.Gone missing(){return null;} }");
        symbol(List.of(missing), "broken.Uses", true);
        Path unsupported = out.resolve("unsupported");
        compile(unsupported, List.of(), "bad.Strings", "package bad; public final class Strings { public static String echo(String s){return s;} }");
        rejected("unsupported Java String", () -> ModelProbe.read(unsupported, List.of("bad.Strings")), "Unsupported signature");
        Path future = Files.createDirectories(out.resolve("future/demo"));
        byte[] bytes = Files.readAllBytes(dependency.resolve("demo/Numbers.class")); bytes[6]=0; bytes[7]=70;
        Files.write(future.resolve("Numbers.class"), bytes);
        rejected("future classfile", () -> index(List.of(future.getParent())), "Unsupported classfile version");
        Path malformed = Files.createDirectories(out.resolve("malformed/demo"));
        Files.write(malformed.resolve("Numbers.class"), new byte[3]);
        rejected("malformed classfile", () -> index(List.of(malformed.getParent())), "Malformed classfile");
        Path mr = out.resolve("mr.jar"); jar(mr, dependency, "Multi-Release", "true");
        rejected("multi-release", () -> index(List.of(mr)), "Multi-release");
        Path modular = Files.createDirectories(out.resolve("modular"));
        Files.write(modular.resolve("module-info.class"), new byte[0]);
        rejected("module descriptor", () -> index(List.of(modular)), "module-info");
        // File managers and JarFiles have been closed; Windows can reopen each JAR exclusively.
        try (var channel = java.nio.channels.FileChannel.open(ordinaryJar, StandardOpenOption.WRITE);
                var lock = channel.tryLock()) { require(lock != null, "JAR lock remains"); }
        System.out.println("boundary assertions passed; post-reader JAR write-lock probe passed");
    }
}
