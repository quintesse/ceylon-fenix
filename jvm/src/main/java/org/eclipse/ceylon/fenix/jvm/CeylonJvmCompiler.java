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
    public static JvmCompileResult compileLibrary(List<SourceUnit> sources, JvmLibraryCompileOptions options)
            throws IOException {
        return SourceLibraryCompiler.compile(sources, options);
    }
    // Invocation-local failure/publication seams; no process-global test switches.
    static JvmCompileResult compile(List<SourceUnit> sources, JvmCompileOptions options,
            java.util.function.Function<ScalarIr.Application, JavaEmitter.Output> emitter,
            java.util.function.Consumer<Path> beforePublish) throws IOException {
        return compile(sources, options, emitter, beforePublish, CeylonTypechecker::checkPrepared);
    }
    @FunctionalInterface
    interface Checker {
        TypecheckResult check(List<SourceUnit> sources, PreparedJavaDependencies dependencies) throws IOException;
    }
    // Invocation-local semantic boundary: rejected batches must never reach the checker/bootstrap.
    static JvmCompileResult compile(List<SourceUnit> sources, JvmCompileOptions options,
            java.util.function.Function<ScalarIr.Application, JavaEmitter.Output> emitter,
            java.util.function.Consumer<Path> beforePublish,
            Checker checker) throws IOException {
        return compile(sources, options, emitter, beforePublish, checker, new OutputPublication());
    }
    static JvmCompileResult compile(List<SourceUnit> sources, JvmCompileOptions options,
            java.util.function.Function<ScalarIr.Application, JavaEmitter.Output> emitter,
            java.util.function.Consumer<Path> beforePublish,
            Checker checker,
            OutputPublication publication) throws IOException {
        sources = sourceBatch(sources);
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
        var runtime = options.languageRuntime() == null ? null : LanguageRuntime.prepare(options.languageRuntime(), dependencies);
        var original = originalSyntax(sources);
        // Later semantic diagnostics are unavailable on syntax/admission rejection.
        if (original.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR)) return failure(original);
        TypecheckResult checked;
        try (var phase = CompilerPhase.start("frontend.total")) { checked = checker.check(sources, dependencies); }
        var diagnostics = new ArrayList<>(checked.diagnostics());
        // The checker reparses fresh trees and supplies syntax warnings once, without duplication.
        if (!checked.successful()) return failure(diagnostics);
        ScalarIr.Application application;
        try (var phase = CompilerPhase.start("lowering")) {
            application = new ScalarLowering(diagnostics, sources).lower(checked, options.entryPoint(), runtime);
        }
        if (diagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR)) return failure(diagnostics);
        if (application.fixedTuple() != null) {
            for (var type : List.of(ScalarIr.FIXED_TUPLE, ScalarIr.FIXED_TUPLE_CURSOR))
                dependencies.rejectBinaryCollision(MAIN_CLASS + "$" + type.binding());
        }
        for (var object : application.objects()) {
            dependencies.rejectBinaryCollision(MAIN_CLASS + "$" + object.type().binding());
            if (object.hasSingletonHolder())
                dependencies.rejectBinaryCollision(MAIN_CLASS + "$" + object.singletonHolder());
        }
        for (var signature : application.signatures())
            dependencies.rejectBinaryCollision(MAIN_CLASS + "$" + signature.binding());
        for (var closure : application.closures())
            dependencies.rejectBinaryCollision(MAIN_CLASS + "$" + closure.binding());
        if (application.usesFirstAccess()) dependencies.rejectBinaryCollision(MAIN_CLASS + "$" + ScalarIr.FIRST_ACCESS);
        JavaEmitter.Output generated;
        try (var phase = CompilerPhase.start("emission")) { generated = emitter.apply(application); }
        if (runtime == null && needsLanguageRuntime(generated)) return missingLanguageRuntime(checked, diagnostics);
        dependencies.recheck();
        Files.createDirectories(output.getParent());
        Path stage = Files.createTempDirectory(output.getParent(), ".fenix-staging-");
        boolean retained = false;
        try {
            Path source, classes;
            try (var phase = CompilerPhase.start("filesystem.stage")) {
                source = stage.resolve("src/org/eclipse/ceylon/fenix/generated/Program.java");
                classes = Files.createDirectory(stage.resolve("classes"));
                Files.createDirectories(source.getParent());
                Files.writeString(source, generated.source(), StandardCharsets.UTF_8);
                Files.writeString(stage.resolve("source-map.tsv"), generated.sourceMap(), StandardCharsets.UTF_8);
            }
            var listener = new DiagnosticCollector<JavaFileObject>();
            var writer = new StringWriter();
            var classPath = new ArrayList<>(dependencies.classPath());
            var runtimeSnapshot = runtime == null ? null : runtime.stage(stage);
            if (runtimeSnapshot != null) classPath.add(runtimeSnapshot);
            boolean success;
            try {
                success = IsolatedJavac.compile(List.of(source), classes, classPath, listener, writer,
                        manager -> new GeneratedJavaFileManager(manager,
                                MAIN_CLASS.substring(0, MAIN_CLASS.lastIndexOf('.')), generated.referencedTypes()));
            } catch (RuntimeException e) {
                retained = true;
                throw internal(stage, listener, writer, e);
            }
            if (!success) {
                retained = true;
                throw internal(stage, listener, writer, null);
            }
            if (runtimeSnapshot != null) Files.delete(runtimeSnapshot);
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
    static List<SourceUnit> sourceBatch(List<SourceUnit> sources) {
        if (sources == null || sources.isEmpty() || sources.stream().anyMatch(Objects::isNull)
                || sources.stream().anyMatch(s -> s.source() == null || s.sourceName() == null || s.packageName() == null))
            throw new IllegalArgumentException("Supply a nonempty source batch with non-null fields");
        return List.copyOf(sources);
    }
    static boolean needsLanguageRuntime(JavaEmitter.Output generated) {
        return generated.referencedTypes().stream().anyMatch(LanguageRuntime::standaloneReference);
    }

    static JvmCompileResult missingLanguageRuntime(TypecheckResult checked, List<Diagnostic> diagnostics) {
        var source = checked.units().getFirst();
        diagnostics.add(ScalarLowering.diagnostic(source.sourceName(), source.compilationUnit(), Diagnostic.Origin.UNSUPPORTED,
                "JVM code requires the pinned historical language runtime JAR and its explicit common and model dependencies"));
        return failure(diagnostics);
    }
    static List<Diagnostic> originalSyntax(List<SourceUnit> sources) {
        try (var phase = CompilerPhase.start("admission.syntax")) {
            return ScalarLowering.originalSyntax(sources);
        }
    }
    private static IllegalStateException internal(Path stage, DiagnosticCollector<JavaFileObject> listener,
            StringWriter writer, Throwable cause) throws IOException {
        String details = "Internal JVM backend failure; diagnostic staging retained at " + stage
                + "\n" + listener.getDiagnostics() + "\n" + writer;
        Files.writeString(stage.resolve("INTERNAL-FAILURE.txt"), details, StandardCharsets.UTF_8);
        return new IllegalStateException(details, cause);
    }
    static List<Diagnostic> sorted(List<Diagnostic> diagnostics) {
        return diagnostics.stream().sorted(Comparator.comparing(Diagnostic::sourceName)
                .thenComparingInt(Diagnostic::line).thenComparingInt(Diagnostic::column)).toList();
    }
    static JvmCompileResult failure(List<Diagnostic> diagnostics) {
        return new JvmCompileResult(false, sorted(diagnostics), null, List.of());
    }
}
