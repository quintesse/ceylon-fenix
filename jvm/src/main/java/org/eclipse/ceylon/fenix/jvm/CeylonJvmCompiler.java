package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.fenix.profile.CompilerPhase;
import javax.tools.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;

/**
 * Closed source-batch compiler. Inputs/results are snapshots and each invocation
 * owns its mutable frontend models and staging state. No concurrency guarantee.
 * Invalid API arguments throw IllegalArgumentException; I/O failures throw IOException;
 * unexpected frontend/emitter/javac failures propagate as internal exceptions.
 */
public final class CeylonJvmCompiler {
    public static final String MAIN_CLASS = "org.eclipse.ceylon.fenix.generated.Program";
    private CeylonJvmCompiler() {}
    public static JvmCompileResult compile(List<SourceUnit> sources, JvmCompileOptions options) throws IOException {
        return compile(sources, options, new JavaEmitter()::emit, stage -> {});
    }
    // Invocation-local failure/publication seams; no process-global test switches.
    static JvmCompileResult compile(List<SourceUnit> sources, JvmCompileOptions options,
            java.util.function.Function<ScalarIr.Application, JavaEmitter.Output> emitter,
            java.util.function.Consumer<Path> beforePublish) throws IOException {
        return compile(sources, options, emitter, beforePublish, CeylonTypechecker::check);
    }
    // Invocation-local semantic boundary: rejected batches must never reach the checker/bootstrap.
    static JvmCompileResult compile(List<SourceUnit> sources, JvmCompileOptions options,
            java.util.function.Function<ScalarIr.Application, JavaEmitter.Output> emitter,
            java.util.function.Consumer<Path> beforePublish,
            java.util.function.Function<List<SourceUnit>, TypecheckResult> checker) throws IOException {
        return compile(sources, options, emitter, beforePublish, checker, new OutputPublication());
    }
    static JvmCompileResult compile(List<SourceUnit> sources, JvmCompileOptions options,
            java.util.function.Function<ScalarIr.Application, JavaEmitter.Output> emitter,
            java.util.function.Consumer<Path> beforePublish,
            java.util.function.Function<List<SourceUnit>, TypecheckResult> checker,
            OutputPublication publication) throws IOException {
        if (sources == null || sources.isEmpty() || sources.stream().anyMatch(Objects::isNull)
                || sources.stream().anyMatch(s -> s.source() == null || s.sourceName() == null || s.packageName() == null))
            throw new IllegalArgumentException("Supply a nonempty source batch with non-null fields");
        sources = List.copyOf(sources);
        if (options == null || options.entryPoint() == null || options.outputDirectory() == null
                || options.entryPoint().packageName() == null || options.entryPoint().functionName() == null
                || options.entryPoint().functionName().isBlank())
            throw new IllegalArgumentException("Supply entry package/function and new output directory");
        CeylonTypechecker.validatePackageName(options.entryPoint().packageName());
        Path output = options.outputDirectory().toAbsolutePath().normalize();
        if (Files.exists(output, LinkOption.NOFOLLOW_LINKS)) throw new FileAlreadyExistsException(output.toString());
        if (output.getParent() == null) throw new IllegalArgumentException("Output must have a parent directory");
        sources = CeylonTypechecker.validateSources(sources);
        var dependencies = PreparedJavaDependencies.prepare(options.javaDependencies(), sources);
        dependencies.rejectBinaryCollision(MAIN_CLASS);
        List<Diagnostic> original;
        try (var phase = CompilerPhase.start("admission.syntax")) { original = ScalarLowering.originalSyntax(sources); }
        // Later semantic diagnostics are unavailable on syntax/admission rejection.
        if (original.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR)) return failure(original);
        TypecheckResult checked;
        try (var phase = CompilerPhase.start("frontend.total")) { checked = options.javaDependencies().classPath().isEmpty() ? checker.apply(sources)
                : CeylonTypechecker.checkPrepared(sources, dependencies); }
        var diagnostics = new ArrayList<>(checked.diagnostics());
        // The checker reparses fresh trees and supplies syntax warnings once, without duplication.
        if (!checked.successful()) return failure(diagnostics);
        ScalarIr.Application application;
        try (var phase = CompilerPhase.start("lowering")) {
            application = new ScalarLowering(diagnostics).lower(checked, options.entryPoint());
        }
        if (diagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR)) return failure(diagnostics);
        for (var object : application.objects()) {
            dependencies.rejectBinaryCollision(MAIN_CLASS + "$" + object.type().binding());
            if (object.superclass() != null)
                dependencies.rejectBinaryCollision(MAIN_CLASS + "$" + object.singletonHolder());
        }
        for (var signature : application.signatures())
            dependencies.rejectBinaryCollision(MAIN_CLASS + "$" + signature.binding());
        for (var closure : application.closures())
            dependencies.rejectBinaryCollision(MAIN_CLASS + "$" + closure.binding());
        JavaEmitter.Output generated;
        try (var phase = CompilerPhase.start("emission")) { generated = emitter.apply(application); }
        dependencies.recheck();
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IllegalStateException("A full JDK 25 with JavaCompiler is required");
        Files.createDirectories(output.getParent());
        Path stage = Files.createTempDirectory(output.getParent(), ".fenix-staging-");
        boolean retained = false;
        try {
            Path source, classes;
            var javaSources=new ArrayList<Path>();
            try (var phase = CompilerPhase.start("filesystem.stage")) {
            source = stage.resolve("src/org/eclipse/ceylon/fenix/generated/Program.java");
            classes = Files.createDirectory(stage.resolve("classes"));
            Files.createDirectories(source.getParent());
            Files.writeString(source, generated.source(), StandardCharsets.UTF_8);
            javaSources.add(source);
            if(generated.referencedTypes().stream().anyMatch(t -> t.startsWith("ceylon.language.") || t.startsWith("org.eclipse.ceylon.fenix.runtime."))) {
                for(var name:List.of("Byte","Integer","Float","Exception","OverflowException","AssertionError"))
                    dependencies.rejectBinaryCollision("ceylon.language."+name);
                dependencies.rejectBinaryCollision("org.eclipse.ceylon.fenix.runtime.NumericValue");
                dependencies.rejectBinaryCollision("org.eclipse.ceylon.fenix.runtime.ByteValue");
                javaSources.addAll(NativeNumbers.stage(stage.resolve("src")));
                Files.writeString(stage.resolve("native-origins.tsv"),
                    "ceylon.language.Integer\tlanguage/runtime/ceylon/language/Integer.java\n"
                    +"ceylon.language.Float\tlanguage/runtime/ceylon/language/Float.java\n"
                    +"ceylon.language.Byte\tlanguage/runtime/ceylon/language/Byte.java\n",StandardCharsets.UTF_8);
            }
            Files.writeString(stage.resolve("source-map.tsv"), generated.sourceMap(), StandardCharsets.UTF_8);
            }
            var listener = new DiagnosticCollector<JavaFileObject>();
            var writer = new StringWriter();
            boolean success;
            try (var phase = CompilerPhase.start("javac");
                 var manager = compiler.getStandardFileManager(listener, Locale.ROOT, StandardCharsets.UTF_8)) {
                manager.setLocationFromPaths(StandardLocation.CLASS_PATH, dependencies.classPath());
                manager.setLocationFromPaths(StandardLocation.MODULE_PATH, List.of());
                manager.setLocationFromPaths(StandardLocation.SOURCE_PATH, List.of());
                manager.setLocationFromPaths(StandardLocation.ANNOTATION_PROCESSOR_PATH, List.of());
                manager.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(classes));
                var generatedManager = new GeneratedJavaFileManager(manager,
                        MAIN_CLASS.substring(0, MAIN_CLASS.lastIndexOf('.')), generated.referencedTypes());
                success = compiler.getTask(writer, generatedManager, listener,
                        List.of("--release", "25", "-proc:none", "-implicit:none", "-encoding", "UTF-8"),
                        null, manager.getJavaFileObjectsFromPaths(javaSources)).call();
            } catch (RuntimeException e) {
                retained = true;
                throw internal(stage, listener, writer, e);
            }
            if (!success) {
                retained = true;
                throw internal(stage, listener, writer, null);
            }
            beforePublish.accept(stage);
            try (var phase = CompilerPhase.start("publication")) { publication.publish(stage, output); }
            try (var files = Files.walk(output)) {
                return new JvmCompileResult(true, sorted(diagnostics), MAIN_CLASS,
                        files.filter(Files::isRegularFile).sorted().toList());
            }
        } finally {
            if (!retained && Files.exists(stage)) {
                try (var files = Files.walk(stage)) {
                    for (var file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
                }
            }
        }
    }
    private static IllegalStateException internal(Path stage, DiagnosticCollector<JavaFileObject> listener,
            StringWriter writer, Throwable cause) throws IOException {
        String details = "Internal JVM backend failure; diagnostic staging retained at " + stage
                + "\n" + listener.getDiagnostics() + "\n" + writer;
        Files.writeString(stage.resolve("INTERNAL-FAILURE.txt"), details, StandardCharsets.UTF_8);
        return new IllegalStateException(details, cause);
    }
    private static List<Diagnostic> sorted(List<Diagnostic> diagnostics) {
        return diagnostics.stream().sorted(Comparator.comparing(Diagnostic::sourceName)
                .thenComparingInt(Diagnostic::line).thenComparingInt(Diagnostic::column)).toList();
    }
    private static JvmCompileResult failure(List<Diagnostic> diagnostics) {
        return new JvmCompileResult(false, sorted(diagnostics), null, List.of());
    }
}
