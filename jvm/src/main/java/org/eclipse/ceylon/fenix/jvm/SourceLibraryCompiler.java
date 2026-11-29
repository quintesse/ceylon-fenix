package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.interop.DependencyInputException;
import org.eclipse.ceylon.fenix.interop.PreparedJavaDependencies;
import org.eclipse.ceylon.fenix.profile.CompilerPhase;

/** Entryless library validation, JDK compilation and transactional JAR publication. */
final class SourceLibraryCompiler {
    private static final String METADATA = "META-INF/ceylon-fenix";
    private static final Set<String> ASSERTION_REFERENCES = Set.of("java.lang.Error", "java.lang.String",
            "java.lang.Throwable", "java.lang.Class");

    static JvmCompileResult compile(List<SourceUnit> supplied, JvmLibraryCompileOptions options) throws IOException {
        var sources = CeylonJvmCompiler.sourceBatch(supplied);
        if (options == null || options.outputJar() == null)
            throw new IllegalArgumentException("Supply a new source library JAR path");
        var output = options.outputJar().toAbsolutePath().normalize();
        if (output.getParent() == null || !output.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
            throw new IllegalArgumentException("Library output requires a .jar path");
        if (Files.exists(output, LinkOption.NOFOLLOW_LINKS)) throw new FileAlreadyExistsException(output.toString());
        output = resolveOutput(output);
        sources = CeylonTypechecker.validateSources(sources);
        var dependencies = PreparedJavaDependencies.prepare(options.javaDependencies(), sources);
        var runtime = options.languageRuntime() == null ? null : LanguageRuntime.prepare(options.languageRuntime(), dependencies);
        if (runtime != null && runtime.isUpstream())
            throw new DependencyInputException(options.languageRuntime().toString(), "Upstream bootstrap currently supports application compilation");
        for (var dependency : dependencies.classPath())
            if (output.startsWith(dependency)) throw new IOException("Library output overlaps an explicit dependency: " + dependency);
        var syntax = CeylonJvmCompiler.originalSyntax(sources, runtime);
        if (hasErrors(syntax)) return CeylonJvmCompiler.failure(syntax);
        TypecheckResult checked;
        try (var phase = CompilerPhase.start("frontend.total")) {
            checked = options.javaDependencies().classPath().isEmpty() ? CeylonTypechecker.check(sources)
                    : CeylonTypechecker.checkPrepared(sources, dependencies);
        }
        var diagnostics = new ArrayList<>(checked.diagnostics());
        if (!checked.successful()) return CeylonJvmCompiler.failure(diagnostics);
        boolean sharedTuple = runtime != null && runtime.owns(LanguageRuntime.TUPLE);
        var iterator = LinkedIterator.from(checked, runtime != null && runtime.owns(LanguageRuntime.CHARACTER), sharedTuple,
                runtime != null && runtime.hasStringBuilder(), LinkedSingleton.Numeric.admitted(runtime));
        boolean sharedIteration = runtime != null && runtime.owns(LanguageRuntime.ITERATOR);
        boolean sharedEmpty = runtime != null && runtime.owns(LanguageRuntime.EMPTY);
        boolean sharedSingleton = runtime != null && runtime.owns(LanguageRuntime.EMPTY_OR_SINGLETON);
        boolean publicSingleton = runtime != null && runtime.owns(LanguageRuntime.SINGLETON_CLASS);
        boolean optionalSingleton = runtime != null && runtime.owns(LanguageRuntime.NULL_CLASS);
        boolean sharedCallable = runtime != null && runtime.owns(LanguageRuntime.ABSTRACT_CALLABLE);
        boolean singletonMap = runtime != null && runtime.hasSingletonMap();
        boolean iterableMap = runtime != null && runtime.hasIterableMap();
        boolean everyPair = runtime != null && runtime.owns(LanguageRuntime.EVERY_PAIR);
        var numericProtocols = LinkedNumericProtocols.from(runtime);
        var floatExtrema = runtime != null && runtime.hasFloatExtrema();
        var iterable = new LinkedIterable(checked.executableStreamUnits().getLast().declaration(),
                numericProtocols.floating(), floatExtrema, runtime != null && runtime.hasIterableCollect(), numericProtocols.integer());
        var slices = new LinkedArraySequenceSlices(checked, runtime != null && runtime.hasArraySequenceSlices(),
                runtime != null && runtime.hasSequenceSpans());
        var forwarders = CheckedStaticForwarders.select(checked, runtime);
        var symbols = SourceLibrarySymbols.inspect(checked, diagnostics, iterator, sharedIteration, sharedEmpty,
                sharedTuple, sharedSingleton, publicSingleton, optionalSingleton, sharedCallable, singletonMap, iterable, iterableMap, everyPair, slices, numericProtocols, forwarders.keySet(),
                runtime != null && runtime.hasFloatAggregates(), runtime != null && runtime.hasFloatPair(),
                runtime != null && runtime.hasFloatDirect(), runtime != null && runtime.hasFloatParseResult(),
                runtime != null && runtime.hasFloatParse(), runtime != null && runtime.hasStringBuilder(),
                runtime != null && runtime.hasFloatFormatHelpers(), runtime != null && runtime.owns(CharacterSpanRuntimeProduct.OWNER),
                runtime != null && runtime.hasFloatFormat(),
                runtime != null && runtime.hasFloatIndexed(), runtime != null && runtime.hasFloatArrayOperations(),
                runtime != null && runtime.hasNativeFloatAggregates(), runtime != null && runtime.hasNativeFloatExtrema(),
                runtime != null && runtime.hasCompleteFloatOwner(), runtime != null && runtime.hasEntryTupleMetamodel(),
                runtime != null && runtime.hasInternalMap(), runtime != null && runtime.hasSummary(), runtime != null && runtime.hasKeyViews(),
                runtime != null && runtime.hasDeclarationContainers(), runtime != null && runtime.hasTypeParameterMaps(),
                runtime != null && runtime.hasMapItems(), runtime != null && runtime.hasAppliedInterface(),
                runtime != null && runtime.hasAppliedClass(), runtime != null && runtime.hasIterableLoops(), runtime != null && runtime.hasOpenNominal(),
                runtime != null && runtime.hasIterableEnumerations(), runtime != null && runtime.hasIterableCompanion(),
                runtime != null && runtime.hasCorrespondenceCompanion(), runtime != null && runtime.hasSearchableList(),
                runtime != null && runtime.hasSearchableListRanges(), runtime != null && runtime.hasNativeThrowables(),
                runtime != null && runtime.hasIterablePredicates(), runtime != null && runtime.hasIterableViews(),
                runtime != null && runtime.hasIterableNested(), runtime != null && runtime.hasIterableAccumulators(),
                runtime != null && runtime.hasIterableTables(), runtime != null && runtime.hasIterableMaterialization(),
                runtime != null && runtime.hasPublicRanges(), runtime != null && runtime.hasCallableSequences(),
                runtime != null && runtime.hasVariadicSequences());
        if (hasErrors(diagnostics)) return CeylonJvmCompiler.failure(diagnostics);
        var lowering = new ScalarLowering(diagnostics);
        ScalarIr.Application library;
        try (var phase = CompilerPhase.start("lowering")) { library = lowering.lowerLibrary(checked, runtime, sharedIteration ? iterator : null, slices, forwarders.keySet()); }
        if (hasErrors(diagnostics)) return CeylonJvmCompiler.failure(diagnostics);
        var linkage = lowering.libraryLinkage(symbols);
        if (!library.functions().isEmpty() || !library.signatures().isEmpty()
                || library.closures().stream().anyMatch(closure -> closure.libraryOwner() == null
                        || !LinkedCallable.nativeSignature(closure.signature()))
                || !library.producers().isEmpty()
                || library.listedProducers().stream().anyMatch(producer -> producer.nativeListing() == null
                        || producer.nativeListing().libraryOwner() == null)
                || !library.boxes().isEmpty()
                || library.array() != null || library.fixedTuple() != null || library.entry() != null)
            throw new IllegalStateException("Unsupported application machinery reached library lowering");
        Map<String, JavaEmitter.Output> emitted;
        try (var phase = CompilerPhase.start("emission")) { emitted = JavaEmitter.emitLibrary(library, linkage); }
        forwarders.values().forEach(forwarder -> emitted.put(forwarder.owner(), forwarder.emit()));
        if (library.usesFirstAccess() && (runtime == null || !runtime.owns(LanguageRuntime.INITIALIZATION_ERROR)))
            emitted.put(LanguageRuntime.INITIALIZATION_ERROR,
                    JavaEmitter.emitInitializationError(Objects.requireNonNull(checked.executableInitializationError())));
        var inventory = new TreeSet<>(emitted.keySet());
        var closureBinaries = new TreeSet<String>();
        for (var closure : library.closures()) {
            var owner = Objects.requireNonNull(linkage.objects().get(closure.libraryOwner()));
            var binary = owner.binaryName() + "$" + closure.binding();
            if (!inventory.add(binary)) throw new IllegalStateException("Duplicate generated closure binary " + binary);
            closureBinaries.add(binary);
        }
        boolean embeddedAssertion = library.usesFirstAccess() && (runtime == null || !runtime.owns(LanguageRuntime.ASSERTION_ERROR));
        if (embeddedAssertion) inventory.add(LanguageRuntime.ASSERTION_ERROR);
        for (var owner : inventory) {
            dependencies.rejectBinaryCollision(owner, "generated source library binary");
            if (runtime != null && runtime.owns(owner)) throw new IOException("Generated library binary conflicts with supplied language runtime: " + owner);
        }
        var hazards = new TreeSet<String>();
        emitted.forEach((owner, unit) -> hazards.addAll(GeneratedJavaFileManager.prefixHazards(packageName(owner),
                unit.referencedTypes())));
        if (library.usesFirstAccess()) hazards.addAll(GeneratedJavaFileManager.prefixHazards("ceylon.language",
                ASSERTION_REFERENCES));
        for (var hazard : hazards) {
            if (inventory.contains(hazard)) {
                var implicated = checked.units().getFirst();
                diagnostics.add(ScalarLowering.diagnostic(implicated.sourceName(), implicated.compilationUnit(),
                        Diagnostic.Origin.UNSUPPORTED, "Library owner obscures a canonical Java reference: " + hazard));
                return CeylonJvmCompiler.failure(diagnostics);
            }
            dependencies.rejectBinaryCollision(hazard, "canonical source library type reference");
        }
        dependencies.recheck();
        Files.createDirectories(output.getParent());
        var stage = Files.createTempDirectory(output.getParent(), ".fenix-library-");
        try {
            var javaRoot = stage.resolve("src");
            var classes = Files.createDirectory(stage.resolve("classes"));
            var metadata = classes.resolve(METADATA);
            var javaFiles = new ArrayList<Path>();
            for (var entry : emitted.entrySet()) {
                String path = sourcePath(entry.getKey());
                var unit = entry.getValue();
                javaFiles.add(write(javaRoot.resolve(path), unit.source()));
                write(metadata.resolve("java").resolve(path), unit.source());
                var map = new StringBuilder();
                unit.sourceMap().lines().forEach(line -> map.append(path).append('\t').append(line).append('\n'));
                write(metadata.resolve("maps").resolve(path + ".tsv"), map.toString());
            }
            if (embeddedAssertion) {
                var nativeFiles = NativeNumbers.stage(javaRoot, Set.of(LanguageRuntime.ASSERTION_ERROR));
                javaFiles.addAll(nativeFiles);
                for (var file : nativeFiles) {
                    var path = javaRoot.relativize(file);
                    var copy = metadata.resolve("java").resolve(path);
                    Files.createDirectories(copy.getParent());
                    Files.copy(file, copy);
                    write(metadata.resolve("maps").resolve(path + ".tsv"), "");
                }
            }
            var listener = new DiagnosticCollector<JavaFileObject>();
            var writer = new StringWriter();
            var classPath = new ArrayList<>(dependencies.classPath());
            if (runtime != null) classPath.add(runtime.stage(stage));
            if (!IsolatedJavac.compile(javaFiles, classes, classPath, listener, writer,
                    manager -> new GeneratedJavaFileManager(manager, hazards)))
                throw new IllegalStateException("Source library javac failed: " + listener.getDiagnostics() + "\n" + writer);
            for (var binary : closureBinaries)
                if (!Files.isRegularFile(classes.resolve(binary.replace('.', '/') + ".class")))
                    throw new IllegalStateException("Missing generated closure binary " + binary);
            write(metadata.resolve("library-sources.tsv"), provenance(sources, linkage, inventory, library.usesFirstAccess(), embeddedAssertion, forwarders.values()));
            var declarations = new StringBuilder(declarationMap(linkage));
            forwarders.values().stream().sorted(Comparator.comparing(CheckedStaticForwarders.Forwarder::owner))
                    .forEach(forwarder -> declarations.append(forwarder.declarations()));
            write(metadata.resolve("declarations.tsv"), declarations.toString());
            var jar = stage.resolve("library.jar");
            LanguageLibraryBuilder.packageClasses(classes, jar);
            dependencies.recheck();
            new OutputPublication().publish(jar, output);
            return new JvmCompileResult(true, CeylonJvmCompiler.sorted(diagnostics), null, List.of(output));
        } finally {
            try (var paths = Files.walk(stage)) {
                for (var path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
            }
        }
    }

    private static Path resolveOutput(Path output) throws IOException {
        var ancestor = output.getParent();
        while (!Files.exists(ancestor, LinkOption.NOFOLLOW_LINKS)) ancestor = ancestor.getParent();
        return ancestor.toRealPath().resolve(ancestor.relativize(output));
    }
    private static String packageName(String owner) { return owner.substring(0, owner.lastIndexOf('.')); }
    private static String sourcePath(String owner) { return owner.replace('.', '/') + ".java"; }
    private static boolean hasErrors(List<Diagnostic> diagnostics) {
        return diagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR);
    }
    private static Path write(Path path, String text) throws IOException {
        Files.createDirectories(path.getParent());
        return Files.writeString(path, text, StandardCharsets.UTF_8);
    }
    private static List<SourceLibrarySymbols.DeclarationShape> owners(SourceLibrarySymbols.Linkage linkage) {
        var owners = new ArrayList<>(linkage.objects().values());
        owners.addAll(linkage.values().values());
        owners.sort(Comparator.comparing(SourceLibrarySymbols.DeclarationShape::binaryName));
        return owners;
    }
    private static String provenance(List<SourceUnit> sources, SourceLibrarySymbols.Linkage linkage, Set<String> inventory,
            boolean firstAccess, boolean embeddedAssertion, Collection<CheckedStaticForwarders.Forwarder> forwarders) {
        var out = new StringBuilder();
        sources.stream().sorted(Comparator.comparing(SourceUnit::sourceName)).forEach(source -> out.append("source\t")
                .append(NativeNumbers.digest(source.source().getBytes(StandardCharsets.UTF_8))).append('\t')
                .append(source.packageName()).append('\t').append(source.sourceName()).append('\n'));
        for (var owner : owners(linkage))
            out.append("source-owner\t").append(owner.binaryName()).append('\t').append(owner.sourceName()).append('\n');
        forwarders.stream().sorted(Comparator.comparing(CheckedStaticForwarders.Forwarder::owner))
                .forEach(forwarder -> out.append("source-owner\t").append(forwarder.owner()).append('\t')
                        .append(forwarder.source()).append('\n'));
        for (var owner : inventory) out.append("emitted-owner\t").append(owner).append('\n');
        if (linkage.sharedIteration()) out.append("runtime-protocol\t").append(LanguageRuntime.ITERATOR)
                .append(".next\t()Ljava/lang/Object;\n");
        if (firstAccess) out.append("runtime-source\t").append(LanguageRuntime.INITIALIZATION_ERROR)
                .append("\tlanguage/src/ceylon/language/InitializationError.ceylon\n");
        if (embeddedAssertion) out.append("runtime-source\t").append(LanguageRuntime.ASSERTION_ERROR)
                .append("\tlanguage/runtime/ceylon/language/AssertionError.java\n");
        return out.toString();
    }
    private static String declarationMap(SourceLibrarySymbols.Linkage linkage) {
        var out = new StringBuilder();
        for (var owner : owners(linkage)) {
            var binary = owner.binaryName();
            out.append("owner\t").append(binary).append('\t').append(owner.shape()).append('\t')
                    .append(owner.shared() ? "shared" : "package").append('\n');
            for (var variable : owner.variables()) out.append("type-parameter\t").append(variable.owner()).append('\t')
                    .append(variable.position()).append('\t').append(variable.name()).append('\t').append(variable.variance()).append('\n');
            for (var parent : owner.parents())
                out.append("satisfies\t").append(binary).append('\t').append(parent.logical()).append('\n');
            if (owner.shape() == SourceLibrarySymbols.Shape.CLASS)
                out.append("constructor\t").append(binary).append('\t').append(String.join(",", owner.constructor().stream()
                        .map(parameter -> parameter.name() + ":" + parameter.type().logical()).toList())).append('\n');
            if (owner.shape() == SourceLibrarySymbols.Shape.OBJECT || owner.shape() == SourceLibrarySymbols.Shape.VALUE)
                out.append("accessor\t").append(binary).append("\tget_\t")
                        .append(owner.valueType() == null ? binary : owner.valueType().logical()).append('\n');
        }
        linkage.implementations().values().stream().sorted(Comparator.comparing(SourceLibrarySymbols.Member::owner)
                .thenComparing(SourceLibrarySymbols.Member::javaName).thenComparing(member -> logical(member.parameters())))
                .forEach(member -> {
                    if (member.callable())
                        out.append("member\t").append(member.owner()).append('\t')
                                .append(member.sourceName()).append('\t').append(member.javaName()).append('\t')
                                .append(member.shared() ? "shared" : "private").append('\t')
                                .append(logical(member.parameters())).append('\t').append(member.result().logical()).append('\t')
                                .append(member.rootOwner()).append('.').append(member.rootName()).append('\n');
                    else out.append("state\t").append(member.owner()).append('\t').append(member.sourceName())
                            .append("\tprivate\t").append(member.result().logical()).append('\n');
                });
        return out.toString();
    }
    private static String logical(List<SourceLibrarySymbols.TypeUse> types) {
        return String.join(",", types.stream().map(SourceLibrarySymbols.TypeUse::logical).toList());
    }
}
