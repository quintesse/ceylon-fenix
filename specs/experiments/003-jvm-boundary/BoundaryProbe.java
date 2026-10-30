// Investigation only: no Ceylon-to-Java translator is implemented here.
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.lang.classfile.*;
import java.lang.constant.*;
import java.util.*;
import java.util.jar.*;
import javax.lang.model.element.*;
import javax.tools.*;
import com.sun.source.util.JavacTask;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;

public class BoundaryProbe {
    static final JavaCompiler JAVAC = ToolProvider.getSystemJavaCompiler();
    static Path output;
    static JavaFileObject source(String name, String text) {
        return new SimpleJavaFileObject(URI.create("string:///" + name.replace('.', '/') + ".java"), JavaFileObject.Kind.SOURCE) {
            @Override public CharSequence getCharContent(boolean ignore) { return text; }
        };
    }
    static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    static void compile(String name, String text, Path dest, List<Path> classpath) throws Exception {
        Files.createDirectories(dest);
        try (var fm = JAVAC.getStandardFileManager(null, Locale.ROOT, StandardCharsets.UTF_8)) {
            fm.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(dest));
            fm.setLocationFromPaths(StandardLocation.CLASS_PATH, classpath);
            fm.setLocationFromPaths(StandardLocation.SOURCE_PATH, List.of());
            var diagnostics = new DiagnosticCollector<JavaFileObject>();
            boolean ok = JAVAC.getTask(null, fm, diagnostics, List.of("--release", "25", "-proc:none", "-implicit:none"), null,
                    List.of(source(name, text))).call();
            require(ok, diagnostics.getDiagnostics().toString());
        }
    }
    static void symbols(Path artifact) throws Exception {
        try (var fm = JAVAC.getStandardFileManager(null, Locale.ROOT, StandardCharsets.UTF_8)) {
            fm.setLocationFromPaths(StandardLocation.CLASS_PATH, List.of(artifact));
            fm.setLocationFromPaths(StandardLocation.SOURCE_PATH, List.of());
            var diagnostics = new DiagnosticCollector<JavaFileObject>();
            var task = (JavacTask) JAVAC.getTask(null, fm, diagnostics,
                    List.of("--release", "25", "-proc:none", "-implicit:none"), null,
                    List.of(source("ProbeAnchor", "class ProbeAnchor {}")));
            task.parse(); task.analyze();
            var element = task.getElements().getTypeElement("fixture.Library");
            require(element != null, "Missing explicit Java class");
            require(element.getTypeParameters().getFirst().getBounds().toString().contains("Number"), "Missing generic bound");
            long overloads = element.getEnclosedElements().stream().filter(e -> e.getSimpleName().contentEquals("twice")).count();
            require(overloads == 2, "Missing overloads");
            var string = task.getElements().getTypeElement("java.lang.String");
            require(task.getElements().getModuleOf(string).getQualifiedName().contentEquals("java.base"), "Missing JDK module");
            require(diagnostics.getDiagnostics().stream().noneMatch(d -> d.getKind() == Diagnostic.Kind.ERROR), diagnostics.getDiagnostics().toString());
            System.out.println("symbols " + artifact.getFileName() + ": generic bound, two overloads, java.base String; no class initialization");
        }
    }
    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]).toAbsolutePath();
        output = Path.of(args[1]).toAbsolutePath();
        Files.createDirectories(output);
        String ceylon = Files.readString(root.resolve("program.ceylon"));
        var checked = CeylonTypechecker.check(List.of(new SourceUnit("program.ceylon", "", ceylon)));
        require(checked.successful(), checked.diagnostics().toString());
        System.out.println("Ceylon acceptance source: semantic success");

        // Explicit hand-written lowering of program.ceylon, NOT output of an implemented emitter.
        compile("HandLowered", """
            public final class HandLowered {
                static long square(long n) { return n * n; }
                public static void main(String[] args) {
                    long n = 1L; long total = 0L;
                    while (n <= 5L) { total = total + square(n); n = n + 1L; }
                    if (total == 55L) {
                        System.out.println(new StringBuilder().append("sum of squares: ").append(total).toString());
                    } else { System.out.println("unexpected result"); }
                    System.out.println(("ceylon" + " fenix").equals("ceylon fenix"));
                    System.out.println(-7L / 3L);
                    System.out.println(-7L % 3L);
                }
            }
            """, output.resolve("executable"), List.of());
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", output.resolve("executable").toString(), "HandLowered").redirectErrorStream(true).start();
        String result = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        require(process.waitFor() == 0, result);
        require(result.equals("sum of squares: 55\ntrue\n-2\n-1\n"), result);
        System.out.println("hand lowering compiled by JavaCompiler; JDK-only subprocess output:\n" + result.stripTrailing());

        var cd = ClassDesc.of("DirectProbe");
        byte[] bytes = ClassFile.of().build(cd, builder -> builder.withMethodBody("answer", MethodTypeDesc.of(ConstantDescs.CD_long),
                ClassFile.ACC_PUBLIC | ClassFile.ACC_STATIC,
                code -> code.ldc(40L).ldc(2L).ladd().lreturn()));
        Files.write(output.resolve("DirectProbe.class"), bytes);
        class ProbeLoader extends ClassLoader { Class<?> define() { return defineClass("DirectProbe", bytes, 0, bytes.length); } }
        require(new ProbeLoader().define().getMethod("answer").invoke(null).equals(42L), "Direct bytecode result");
        require(ClassFile.of().parse(bytes).majorVersion() == 69, "JDK 25 classfile");
        System.out.println("direct Class-File API: version 69, answer=42, no preview/library");

        Path library = output.resolve("library");
        compile("fixture.Library", """
            package fixture;
            public class Library<T extends Number> {
                static { if (true) throw new AssertionError("must not initialize during symbol inspection"); }
                public static long twice(long n) { return n * 2; }
                public static String twice(String s) { return s + s; }
                public T identity(T item) { return item; }
            }
            """, library, List.of());
        symbols(library);
        Path jar = output.resolve("library.jar");
        try (var zip = new JarOutputStream(Files.newOutputStream(jar))) {
            zip.putNextEntry(new JarEntry("fixture/Library.class"));
            zip.write(Files.readAllBytes(library.resolve("fixture/Library.class"))); zip.closeEntry();
        }
        symbols(jar);
        var cf = ClassFile.of().parse(library.resolve("fixture/Library.class"));
        require(cf.findAttribute(java.lang.classfile.Attributes.signature()).isPresent(), "No classfile generic signature");
        System.out.println("raw classfile: " + cf.thisClass().asInternalName() + ", generic signature present");

        // A launcher classpath is not a Ceylon semantic environment.
        var missing = CeylonTypechecker.check(List.of(new SourceUnit("missing.ceylon", "",
                "import fixture { Library } shared void run() {}")));
        require(!missing.successful(), "Unexpected Java interop");
        System.out.println("Ceylon import of fixture.Library: rejected (no semantic loader)");
    }
}
