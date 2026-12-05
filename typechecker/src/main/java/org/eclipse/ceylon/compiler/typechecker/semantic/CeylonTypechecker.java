package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.fenix.profile.CompilerPhase;
import java.io.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.typechecker.analyzer.MissingNativeVisitor;
import org.antlr.runtime.*;
import org.eclipse.ceylon.compiler.typechecker.parser.*;
import org.eclipse.ceylon.compiler.typechecker.tree.*;
import org.eclipse.ceylon.model.typechecker.context.TypeCache;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** Explicit source/binary semantic checking. Every invocation owns a fresh bootstrap, graph, and ASTs. */
public final class CeylonTypechecker {
    private CeylonTypechecker() {}

    /** Bootstrap the original language module itself, without a prechecked consumer graph. */
    public static TypecheckResult checkLanguageSources(List<SourceUnit> sources, ExternalModelInputs models) {
        Boolean previous = TypeCache.setEnabled(false);
        try {
            var diagnostics = new SemanticDiagnostics();
            var units = new ArrayList<CheckedUnit>();
            for (var source : sources) {
                if (!source.packageName().equals("ceylon.language") && !source.packageName().startsWith("ceylon.language."))
                    throw new IllegalArgumentException("Not a language bootstrap source: " + source.sourceName());
                var parsed = CeylonParserFacade.parse(source.sourceName(), source.source());
                var unit = new CheckedUnit(source.sourceName(), source.packageName(), parsed.compilationUnit());
                units.add(unit);
                diagnostics.parsed(unit, parsed.diagnostics());
            }
            if (diagnostics.hasErrors()) return new TypecheckResult(units, diagnostics.sorted(), false);
            var language = new org.eclipse.ceylon.model.typechecker.model.Module();
            language.setName(List.of("ceylon", "language"));
            language.setVersion(LanguageBootstrap.MODULE_VERSION);
            language.setLanguageModule(language);
            language.setAvailable(true);
            new SourceModules(language, units, models, true).validateImports();
            SemanticPipeline.declarations(units);
            SemanticPipeline.remaining(units);
            diagnostics.collect(units);
            return new TypecheckResult(units, diagnostics.sorted(), true);
        } finally { TypeCache.setEnabled(previous); Type.resetDepth(0); }
    }

    public static TypecheckResult check(List<SourceUnit> sources) {
        return check(sources, LanguageBootstrap::load, units -> {});
    }

    public static TypecheckResult check(List<SourceUnit> sources, JavaDependencyInputs dependencies) throws IOException {
        var inputs = validateSources(sources);
        return checkPrepared(inputs, PreparedJavaDependencies.prepare(dependencies, inputs));
    }

    /** Internal compiler bridge; prepared inputs contain no semantic models. */
    public static TypecheckResult checkPrepared(List<SourceUnit> sources, PreparedJavaDependencies dependencies) throws IOException {
        return checkPrepared(sources, dependencies, null);
    }

    public static TypecheckResult checkPrepared(List<SourceUnit> sources, PreparedJavaDependencies dependencies,
            ExternalModelInputs models) throws IOException {
        validateSources(sources);
        return run(sources, LanguageBootstrap::load, units -> {}, Objects.requireNonNull(dependencies), models);
    }

    // Package-private seams permit failures to be tested without global mutable hooks.
    static TypecheckResult check(List<SourceUnit> sources,
                                java.util.function.Supplier<LanguageBootstrap.Model> bootstrap,
                                java.util.function.Consumer<List<CheckedUnit>> beforeAnalysis) {
        try { return run(sources, bootstrap, beforeAnalysis, null, null); }
        catch (IOException e) { throw new UncheckedIOException(e); }
    }

    private static TypecheckResult run(List<SourceUnit> sources,
                                java.util.function.Supplier<LanguageBootstrap.Model> bootstrap,
                                java.util.function.Consumer<List<CheckedUnit>> beforeAnalysis,
                                PreparedJavaDependencies dependencies, ExternalModelInputs models) throws IOException {
        var inputs = validateSources(sources);
        Boolean previous = TypeCache.setEnabled(false);
        try {
            var diagnostics = new SemanticDiagnostics();
            var units = new ArrayList<CheckedUnit>();
            try (var phase = CompilerPhase.start("user.parse")) {
            for (var source : inputs) {
                var parsed = CeylonParserFacade.parse(source.sourceName(), source.source());
                var unit = new CheckedUnit(source.sourceName(), source.packageName(), parsed.compilationUnit());
                units.add(unit);
                diagnostics.parsed(unit, parsed.diagnostics());
                if (unit.compilationUnit() != null) preflight(unit, diagnostics);
            }
            }
            if (diagnostics.hasErrors()) return new TypecheckResult(units, diagnostics.sorted(), false);
            var interop = dependencies == null || models != null ? null : new JavaInterop(dependencies, units);
            if (interop != null && !interop.diagnostics().isEmpty()) {
                var all = new ArrayList<>(diagnostics.sorted()); all.addAll(interop.diagnostics());
                return new TypecheckResult(units, sorted(all), false);
            }
            LanguageBootstrap.Model language;
            try (var phase = CompilerPhase.start("bootstrap.total")) { language = bootstrap.get(); }
            try (var phase = CompilerPhase.start("user.analysis")) {
            var graph = new SourceModules(language, units, models);
            var javaBindings = interop == null ? JavaBindings.empty() : interop.attach(units);
            graph.validateImports();
            diagnostics.collect(units);
            if (diagnostics.hasErrors()) return new TypecheckResult(units, diagnostics.sorted(), false);
            beforeAnalysis.accept(List.copyOf(units));
            SemanticPipeline.declarations(units);
            SemanticPipeline.imports(units);
            if (interop != null && !interop.admit(units, javaBindings).isEmpty()) {
                diagnostics.collect(units);
                var all = new ArrayList<>(diagnostics.sorted()); all.addAll(interop.diagnostics());
                return new TypecheckResult(units, sorted(all), false);
            }
            SemanticPipeline.afterImports(units);
            for (var unit : units) SemanticPipeline.visit(unit.compilationUnit(), new MissingNativeVisitor(Backend.Java) {
                @Override protected boolean checkNative(Node node, org.eclipse.ceylon.model.typechecker.model.Declaration model) {
                    // The bootstrap supplies language native headers. The JVM backend
                    // separately authenticates their implementations in the pinned runtime.
                    return org.eclipse.ceylon.model.typechecker.model.ModelUtil.getPackage(model).getModule().isLanguageModule();
                }
            });
            diagnostics.collect(units);
            var all = new ArrayList<>(diagnostics.sorted());
            if (interop != null && !diagnostics.hasErrors()) {
                interop.validateResolved(units, javaBindings); all.addAll(interop.diagnostics());
            }
            var functionSources = VerifiedLanguageFunction.RESOURCES.stream()
                    .map(VerifiedLanguageFunction.Resource::source).collect(java.util.stream.Collectors.toSet());
            var functionUnits = language.units().stream().filter(u -> functionSources.contains(u.sourceName())).toList();
            return new TypecheckResult(units, sorted(all), true, javaBindings, functionUnits, language.executable(), language.finished(), language.comparison(), language.comparable(), language.numeric(), language.nativeNumbers(), language.streams(), language.array(), language.sequences(), language.span(), language.classNameHeader(), language.entry(), language.initializationError(), language.nothingGetter(), language.resourceProtocols());
            }
        } finally { TypeCache.setEnabled(previous); Type.resetDepth(0); }
    }

    private static List<Diagnostic> sorted(List<Diagnostic> diagnostics) {
        return diagnostics.stream().sorted(Comparator.comparing(Diagnostic::sourceName)
                .thenComparingInt(Diagnostic::line).thenComparingInt(Diagnostic::column)).toList();
    }

    private static void preflight(CheckedUnit unit, SemanticDiagnostics diagnostics) {
        SemanticPipeline.visit(unit.compilationUnit(), new Visitor() {
            @Override public void visitAny(Node node) {
                // Fenix: match the legacy JVM UnsupportedVisitor's native-backend gate.
                if (node instanceof Tree.Declaration declaration) {
                    var backends = TreeUtil.getNativeBackend(declaration.getAnnotationList(), null);
                    if (!backends.none() && !backends.header() && !backends.supports(Backend.Java)) return;
                }
                if (node instanceof Tree.Dynamic || node instanceof Tree.DynamicModifier || node instanceof Tree.DynamicStatement)
                    diagnostics.unsupported(unit.sourceName(), node, "Dynamic constructs are not supported");
                super.visitAny(node);
            }
        });
    }

    /** Validates the complete batch and returns an immutable, source-name-ordered snapshot.
     * Does not parse sources or load the language bootstrap.
     */
    public static List<SourceUnit> validateSources(List<SourceUnit> sources) {
        if (sources == null || sources.isEmpty()) throw new IllegalArgumentException("Supply a nonempty source batch");
        var snapshot = new ArrayList<SourceUnit>(sources);
        var names = new HashSet<String>();
        var identities = new HashSet<List<String>>();
        for (var source : snapshot) {
            if (source == null || source.sourceName() == null || source.packageName() == null || source.source() == null)
                throw new IllegalArgumentException("Source fields must be non-null");
            String name = source.sourceName();
            String basename = name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);
            if (!basename.endsWith(".ceylon") || basename.length() <= ".ceylon".length()
                    || name.codePoints().anyMatch(Character::isISOControl))
                throw new IllegalArgumentException("Source name must supply a meaningful .ceylon basename: " + name);
            validatePackageName(source.packageName());
            if (!names.add(name) || !identities.add(List.of(source.packageName(), basename)))
                throw new IllegalArgumentException("Duplicate source name or package/filename: " + name);
        }
        snapshot.sort(Comparator.comparing(SourceUnit::sourceName));
        return List.copyOf(snapshot);
    }

    /** Validates an explicit identity, using the Ceylon lexer rather than Java/ASCII identifiers. */
    public static void validatePackageName(String name) {
        if (name == null) throw new IllegalArgumentException("Null package name");
        if (name.equals("ceylon.language") || name.startsWith("ceylon.language."))
            throw new IllegalArgumentException("Reserved bootstrap package: " + name);
        if (name.isEmpty()) return;
        for (var segment : name.split("\\.", -1)) {
            // API package identities are unescaped names, like filesystem paths.
            // A keyword segment is spelled with \\i in Ceylon source; validate
            // that spelling instead of rejecting its unescaped model identity.
            var lexer = new CeylonLexer(new ANTLRStringStream("\\i" + segment + " "));
            var tokens = new CommonTokenStream(lexer);
            Token first = tokens.LT(1);
            Token end = tokens.LT(2);
            if (segment.isEmpty() || segment.indexOf('\\') >= 0 || segment.indexOf('/') >= 0
                    || !(segment.charAt(0) == '_' || Character.isLowerCase(segment.codePointAt(0)))
                    || first.getType() != CeylonLexer.LIDENTIFIER || !("\\i" + segment).equals(first.getText())
                    || end.getType() != Token.EOF || !lexer.getErrors().isEmpty())
                throw new IllegalArgumentException("Invalid Ceylon package segment: " + segment);
        }
    }
}
