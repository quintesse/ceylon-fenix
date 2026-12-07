package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.Trees;
import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.net.URI;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.util.function.BiFunction;
import java.util.function.Function;
import javax.tools.*;
import org.eclipse.ceylon.fenix.profile.CompilerPhase;

final class IsolatedJavac {
    private static final List<String> OPTIONS = List.of("--release", "25", "-g", "-proc:none", "-implicit:none", "-encoding", "UTF-8");

    static List<CompilationUnitTree> parse(Collection<Path> sources) throws IOException {
        return parse(sources, (unit, positions) -> unit);
    }

    static <T> List<T> parse(Collection<Path> sources, BiFunction<CompilationUnitTree, SourcePositions, T> select)
            throws IOException {
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IllegalStateException("A full JDK 25 with JavaCompiler is required");
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        try (var manager = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            var task = (JavacTask) compiler.getTask(new StringWriter(), manager, diagnostics, OPTIONS,
                    null, manager.getJavaFileObjectsFromPaths(sources));
            var units = new ArrayList<T>();
            var positions = Trees.instance(task).getSourcePositions();
            task.parse().forEach(unit -> units.add(select.apply(unit, positions)));
            if (diagnostics.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getKind() == Diagnostic.Kind.ERROR))
                throw new IllegalStateException("Cannot inventory staged Java source: " + diagnostics.getDiagnostics());
            return units;
        }
    }

    static boolean compile(List<Path> sources, Path classes, List<Path> classPath,
            DiagnosticCollector<JavaFileObject> diagnostics, Writer writer,
            Function<StandardJavaFileManager, JavaFileManager> decorate) throws IOException {
        return compile(sources, classes, classPath, diagnostics, writer, decorate, null);
    }

    static boolean compile(List<Path> sources, Path classes, List<Path> classPath,
            DiagnosticCollector<JavaFileObject> diagnostics, Writer writer,
            Function<StandardJavaFileManager, JavaFileManager> decorate, Map<String, byte[]> output) throws IOException {
        return compile(sources, classes, classPath, diagnostics, writer, decorate, output, 100);
    }

    static boolean compile(List<Path> sources, Path classes, List<Path> classPath,
            DiagnosticCollector<JavaFileObject> diagnostics, Writer writer,
            Function<StandardJavaFileManager, JavaFileManager> decorate, Map<String, byte[]> output, int maxErrors) throws IOException {
        return compile(sources, classes, classPath, List.of(), List.of(), diagnostics, writer, decorate, output, maxErrors);
    }

    private static Path commonSourceRoot(List<Path> sources) {
        Path root = sources.getFirst().toAbsolutePath().getParent();
        for (Path source : sources) while (!source.toAbsolutePath().startsWith(root)) root = root.getParent();
        return root;
    }

    static boolean compile(List<Path> sources, Path classes, List<Path> classPath, List<Path> modulePath,
            List<String> moduleOptions, DiagnosticCollector<JavaFileObject> diagnostics, Writer writer,
            Function<StandardJavaFileManager, JavaFileManager> decorate, Map<String, byte[]> output, int maxErrors) throws IOException {
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IllegalStateException("A full JDK 25 with JavaCompiler is required");
        try (var phase = CompilerPhase.start("javac");
             var manager = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            manager.setLocationFromPaths(StandardLocation.CLASS_PATH, classPath);
            manager.setLocationFromPaths(StandardLocation.MODULE_PATH, modulePath);
            manager.setLocationFromPaths(StandardLocation.SOURCE_PATH, moduleOptions.isEmpty() ? List.of()
                    : List.of(commonSourceRoot(sources)));
            manager.setLocationFromPaths(StandardLocation.ANNOTATION_PROCESSOR_PATH, List.of());
            manager.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(classes));
            JavaFileManager view = decorate.apply(manager);
            if (output != null) view = new ForwardingJavaFileManager<JavaFileManager>(view) {
                @Override public JavaFileObject getJavaFileForOutput(Location location, String name,
                        JavaFileObject.Kind kind, FileObject sibling) throws IOException {
                    if (location != StandardLocation.CLASS_OUTPUT || kind != JavaFileObject.Kind.CLASS)
                        return super.getJavaFileForOutput(location, name, kind, sibling);
                    String entry = name.replace('.', '/') + ".class";
                    return new SimpleJavaFileObject(URI.create("memory:///" + entry), kind) {
                        @Override public OutputStream openOutputStream() {
                            return new ByteArrayOutputStream() {
                                @Override public void close() throws IOException {
                                    super.close(); output.put(entry, toByteArray());
                                }
                            };
                        }
                    };
                }
            };
            var options = new ArrayList<>(OPTIONS);
            options.addAll(moduleOptions);
            options.addAll(List.of("-Xmaxerrs", Integer.toString(maxErrors)));
            return compiler.getTask(writer, view, diagnostics,
                    options, null, manager.getJavaFileObjectsFromPaths(sources)).call();
        }
    }
}
