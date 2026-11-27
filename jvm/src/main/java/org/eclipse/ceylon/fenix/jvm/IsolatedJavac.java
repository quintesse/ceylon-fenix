package org.eclipse.ceylon.fenix.jvm;

import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.util.JavacTask;
import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import javax.tools.*;
import org.eclipse.ceylon.fenix.profile.CompilerPhase;

final class IsolatedJavac {
    private static final List<String> OPTIONS = List.of("--release", "25", "-proc:none", "-implicit:none", "-encoding", "UTF-8");

    static List<CompilationUnitTree> parse(Collection<Path> sources) throws IOException {
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IllegalStateException("A full JDK 25 with JavaCompiler is required");
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        try (var manager = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            var task = (JavacTask) compiler.getTask(new StringWriter(), manager, diagnostics, OPTIONS,
                    null, manager.getJavaFileObjectsFromPaths(sources));
            var units = new ArrayList<CompilationUnitTree>();
            task.parse().forEach(units::add);
            if (diagnostics.getDiagnostics().stream().anyMatch(diagnostic -> diagnostic.getKind() == Diagnostic.Kind.ERROR))
                throw new IllegalStateException("Cannot inventory staged Java source: " + diagnostics.getDiagnostics());
            return units;
        }
    }

    static boolean compile(List<Path> sources, Path classes, List<Path> classPath,
            DiagnosticCollector<JavaFileObject> diagnostics, Writer writer,
            Function<StandardJavaFileManager, JavaFileManager> decorate) throws IOException {
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IllegalStateException("A full JDK 25 with JavaCompiler is required");
        try (var phase = CompilerPhase.start("javac");
             var manager = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            manager.setLocationFromPaths(StandardLocation.CLASS_PATH, classPath);
            manager.setLocationFromPaths(StandardLocation.MODULE_PATH, List.of());
            manager.setLocationFromPaths(StandardLocation.SOURCE_PATH, List.of());
            manager.setLocationFromPaths(StandardLocation.ANNOTATION_PROCESSOR_PATH, List.of());
            manager.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(classes));
            return compiler.getTask(writer, decorate.apply(manager), diagnostics,
                    OPTIONS, null, manager.getJavaFileObjectsFromPaths(sources)).call();
        }
    }
}
