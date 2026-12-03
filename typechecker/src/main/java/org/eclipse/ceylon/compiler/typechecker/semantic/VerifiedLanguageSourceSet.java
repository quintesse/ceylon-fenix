package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.interop.PlatformJavaSurface;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Key;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Member;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Request;
import org.eclipse.ceylon.fenix.interop.PlatformStringBuilder;
import org.eclipse.ceylon.model.typechecker.context.TypeCache;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.ModuleImport;
import org.eclipse.ceylon.model.typechecker.model.Package;
import org.eclipse.ceylon.model.typechecker.model.Type;

/** Trusted JVM frontend for the pinned original ceylon.language source set. */
public final class VerifiedLanguageSourceSet {
    public static final String REVISION = "060c4faecbcf0f334565832354683b4bb1d31e2c";
    static final String SOURCE_ROOT = "language/src/";
    private static final String JAVA_ROOT = "language/runtime/";
    private static final String MANIFEST = "/org/eclipse/ceylon/fenix/pinned-language-sources.tsv";
    private static final Key LINE_SEPARATOR = new Key("java.lang.System", "lineSeparator", "()Ljava/lang/String;");
    private static final List<Request> BASE_MEMBERS = List.of(
            new Request(VerifiedJvmLeaves.Leaf.IDENTITY_HASH.platform, true, false),
            new Request(VerifiedJvmLeaves.Leaf.INFINITY.platform, true, false),
            new Request(LINE_SEPARATOR, true, false),
            VerifiedFloatParser.REQUEST,
            VerifiedFormatHelpers.REQUEST);
    private static final List<Request> PLATFORM_MEMBERS = java.util.stream.Stream.of(
            BASE_MEMBERS, PlatformStringBuilder.requests(), VerifiedRuntimeObjects.requests(), List.of(
                    new Request(new Key("java.lang.System", "out", "Ljava/io/PrintStream;"), true, false),
                    new Request(new Key("java.lang.System", "err", "Ljava/io/PrintStream;"), true, false),
                    new Request(new Key("java.lang.System", "in", "Ljava/io/InputStream;"), true, false),
                    new Request(new Key("java.lang.System", "exit", "(I)V"), true, false),
                    new Request(new Key("java.lang.System", "getenv", "(Ljava/lang/String;)Ljava/lang/String;"), true, false)))
            .flatMap(List::stream).distinct().toList();

    public enum BackendSelection { COMMON, HEADER, JVM, OTHER }
    public enum Disposition { CEYLON, CONTRACT, EXCLUDED }
    public record Branch(String name, int line, String syntax, boolean topLevel,
                         BackendSelection declaredBackend, BackendSelection effectiveBackend,
                         Disposition disposition, int headerLine) {}
    public record PlatformUse(int line, Member member, String classLocation) {}
    public record SelectedLeaf(VerifiedJvmLeaves.Body body, Branch branch, PlatformUse platformUse) {}
    public record SelectedDeclaration(Tree.Declaration declaration, Tree.Declaration header, Branch branch) {}
    public record SelectedRefinement(Tree.SpecifierStatement syntax, ClassOrInterface owner, Declaration declaration,
                                     Declaration inherited, Tree.Expression expression,
                                     BackendSelection effectiveBackend) {}
    public record SelectedPlatformUse(Tree.MemberOrTypeExpression expression, PlatformUse use) {}

    private static final Set<String> RETAINED_SELECTIONS = Set.of(
            SOURCE_ROOT + "ceylon/language/Array.ceylon",
            SOURCE_ROOT + "ceylon/language/ArraySequence.ceylon",
            SOURCE_ROOT + "ceylon/language/Sequence.ceylon",
            SOURCE_ROOT + "ceylon/language/Iterable.ceylon",
            SOURCE_ROOT + "ceylon/language/List.ceylon",
            SOURCE_ROOT + "ceylon/language/Category.ceylon",
            SOURCE_ROOT + "ceylon/language/String.ceylon",
            SOURCE_ROOT + "ceylon/language/operatingSystem.ceylon",
            SOURCE_ROOT + "ceylon/language/process.ceylon",
            VerifiedSerializationHelpers.MAP,
            VerifiedSerializationHelpers.DEQUE,
            VerifiedSerializationHelpers.BASES,
            SOURCE_ROOT + "ceylon/language/impl/rethrow.ceylon",
            SOURCE_ROOT + "ceylon/language/meta/declaration/Variance.ceylon",
            SOURCE_ROOT + "ceylon/language/Correspondence.ceylon",
            SOURCE_ROOT + "ceylon/language/meta/model/Gettable.ceylon",
            SOURCE_ROOT + "ceylon/language/Annotation.ceylon",
            SOURCE_ROOT + "ceylon/language/Annotated.ceylon",
            SOURCE_ROOT + "ceylon/language/ConstrainedAnnotation.ceylon",
            SOURCE_ROOT + "ceylon/language/OptionalAnnotation.ceylon",
            SOURCE_ROOT + "ceylon/language/SequencedAnnotation.ceylon",
            SOURCE_ROOT + "ceylon/language/any.ceylon",
            SOURCE_ROOT + "ceylon/language/every.ceylon",
            SOURCE_ROOT + "ceylon/language/count.ceylon",
            SOURCE_ROOT + "ceylon/language/Contextual.ceylon",
            SOURCE_ROOT + "ceylon/language/Usable.ceylon",
            SOURCE_ROOT + "ceylon/language/Obtainable.ceylon");

    static boolean retainsSelection(CheckedUnit unit) { return RETAINED_SELECTIONS.contains(unit.sourceName()); }

    public record UnitResult(CheckedUnit unit, List<String> javaCounterparts, List<Diagnostic> diagnostics,
                             List<Branch> declarations, List<PlatformUse> platformUses, SelectedLeaf selectedLeaf,
                             List<SelectedDeclaration> selectedDeclarations, List<SelectedPlatformUse> selectedPlatformUses,
                             List<SelectedRefinement> selectedRefinements) {
        public UnitResult {
            javaCounterparts = List.copyOf(javaCounterparts);
            diagnostics = List.copyOf(diagnostics);
            declarations = List.copyOf(declarations);
            platformUses = List.copyOf(platformUses);
            selectedDeclarations = List.copyOf(selectedDeclarations);
            selectedPlatformUses = List.copyOf(selectedPlatformUses);
            selectedRefinements = List.copyOf(selectedRefinements);
        }

        public boolean successful() {
            return diagnostics.stream().noneMatch(diagnostic -> diagnostic.severity() == Diagnostic.Severity.ERROR);
        }
    }

    public record Result(VerifiedLanguageDescriptors descriptors, Map<String, String> sourceDigests,
                         List<UnitResult> units, VerifiedMixedFloat mixedFloat, CheckedDeclarationGraph graph) {
        public Result {
            sourceDigests = Map.copyOf(sourceDigests);
            units = List.copyOf(units);
        }

        public boolean successful() {
            return units.stream().allMatch(UnitResult::successful);
        }
    }

    private record Pin(String path, String sha256, List<String> javaCounterparts) {}

    private VerifiedLanguageSourceSet() {}

    /**
     * Reads the pinned paths from an explicit local checkout or source export.
     * The result includes semantic diagnostics from all declaration units.
     */
    public static Result check(Path root) throws IOException {
        return check(path -> Files.newInputStream(root.resolve(path)));
    }

    public static Result checkWithMixedFloat(Path root) throws IOException {
        return check(path -> Files.newInputStream(root.resolve(path)), true);
    }

    static boolean matchesSource(CheckedUnit unit, String resource) {
        return unit.sourceName().equals(resource) || resource.startsWith(LanguageBootstrap.ROOT)
                && unit.sourceName().equals(SOURCE_ROOT + resource.substring(LanguageBootstrap.ROOT.length()));
    }

    static Result check(LanguageBootstrap.Resources resources) throws IOException {
        return check(resources, false);
    }

    private static Result check(LanguageBootstrap.Resources resources, boolean mixedFloat) throws IOException {
        var pins = pins();
        var digests = new LinkedHashMap<String, String>();
        var sources = new LinkedHashMap<Pin, byte[]>();
        var descriptors = new HashMap<String, byte[]>();
        for (var pin : pins) {
            var bytes = read(pin, resources);
            digests.put(pin.path(), pin.sha256());
            if (pin.path().startsWith(SOURCE_ROOT)) {
                var resource = LanguageBootstrap.ROOT + pin.path().substring(SOURCE_ROOT.length());
                if (VerifiedLanguageDescriptors.selects(resource)) descriptors.put(resource, bytes);
                else sources.put(pin, bytes);
            }
        }
        var metadata = VerifiedLanguageDescriptors.check(name -> {
            var bytes = descriptors.get(name);
            return bytes == null ? null : new ByteArrayInputStream(bytes);
        });
        var previous = TypeCache.setEnabled(false);
        try {
            return analyze(metadata, digests, sources, mixedFloat);
        } finally {
            TypeCache.setEnabled(previous);
            Type.resetDepth(0);
        }
    }

    private static Result analyze(VerifiedLanguageDescriptors metadata, Map<String, String> digests,
                                  Map<Pin, byte[]> sources, boolean mixedFloat) throws IOException {
        var language = module(metadata.module().name(), metadata.module().version());
        language.setGroupId(metadata.module().group());
        language.setLanguageModule(language);
        var descriptorImport = metadata.module().jvmImport();
        var javaBase = module(descriptorImport.name(), descriptorImport.declaredVersion());
        javaBase.setLanguageModule(language);
        var backend = Backend.fromAnnotation(descriptorImport.annotations().getFirst().arguments().getFirst());
        language.addImport(new ModuleImport(null, javaBase, false, false, backend.asSet()));
        var packages = new HashMap<String, Package>();
        for (var descriptor : metadata.packages()) {
            var pkg = LanguageBootstrap.newPackage(language, descriptor.name());
            pkg.setShared(descriptor.shared());
            packages.put(descriptor.name(), pkg);
        }
        var units = new ArrayList<CheckedUnit>();
        var counterparts = new HashMap<String, List<String>>();
        for (var entry : sources.entrySet()) {
            var pin = entry.getKey();
            var path = pin.path();
            var packageName = path.substring(SOURCE_ROOT.length(), path.lastIndexOf('/')).replace('/', '.');
            var pkg = packages.get(packageName);
            if (pkg == null) throw new IOException("Missing pinned package descriptor for " + path);
            var parsed = CeylonParserFacade.parse(path, new String(entry.getValue(), StandardCharsets.UTF_8));
            if (!parsed.successful()) throw new IOException("Cannot parse pinned language source: " + parsed.diagnostics());
            var unit = new CheckedUnit(path, packageName, parsed.compilationUnit());
            LanguageBootstrap.bind(unit, pkg);
            unit.compilationUnit().getUnit().setSupportedBackends(backend.asSet());
            units.add(unit);
            counterparts.put(path, pin.javaCounterparts());
        }

        SemanticPipeline.declarations(units);
        var surface = PlatformJavaSurface.resolve(PLATFORM_MEMBERS);
        var members = surface.members();
        var symbols = new IdentityHashMap<Declaration, Member>();
        var platform = new TrustedPlatformModel(javaBase, descriptorImport.systemModule(), surface);
        for (var callable : surface.callables())
            symbols.put(platform.declaration(callable.member().key()), callable.member());
        for (var request : PLATFORM_MEMBERS) {
            var key = request.key();
            if (!members.containsKey(key)) throw new IOException("Missing pinned java.base symbol: " + key);
            symbols.put(platform.declaration(key), members.get(key));
        }
        SemanticPipeline.remaining(units);
        var diagnostics = new SemanticDiagnostics();
        diagnostics.collect(units);
        var bySource = new HashMap<String, List<Diagnostic>>();
        for (var diagnostic : diagnostics.sorted())
            bySource.computeIfAbsent(diagnostic.sourceName(), name -> new ArrayList<>()).add(diagnostic);
        var leaves = new HashMap<String, VerifiedJvmLeaves.Body>();
        if (bySource.values().stream().flatMap(List::stream)
                .noneMatch(diagnostic -> diagnostic.severity() == Diagnostic.Severity.ERROR)) {
            var verifier = VerifiedJvmLeaves.attach(platform, members);
            for (var leaf : VerifiedJvmLeaves.Leaf.values()) {
                var unit = units.stream().filter(candidate -> candidate.sourceName().equals(leaf.upstream()))
                        .findFirst().orElseThrow(() -> new IOException("Missing pinned JVM leaf: " + leaf.upstream()));
                var body = verifier.verify(leaf, unit, diagnostics);
                if (body == null) throw new IOException("Cannot verify pinned JVM leaf: " + diagnostics.sorted());
                leaves.put(unit.sourceName(), body);
            }
        }
        var ownerRoots = VerifiedOrderingRuntime.roots(packages.get("ceylon.language"));
        VerifiedNumericUnit.addExportRoots(ownerRoots, packages.get("ceylon.language"));
        ownerRoots.add(packages.get("ceylon.language").getDirectMember("parseInteger", null, false));
        ownerRoots.add(packages.get("ceylon.language").getDirectMember("formatInteger", null, false));
        var meta = packages.get("ceylon.language.meta");
        var model = packages.get("ceylon.language.meta.model");
        ownerRoots.add(meta.getDirectMember("typeLiteral", null, false));
        for (var name : List.of("Type", "UnionType", "IntersectionType", "Functional", "Qualified", "nothingType"))
            ownerRoots.add(model.getDirectMember(name, null, false));
        var results = new ArrayList<UnitResult>();
        var graph = new CheckedDeclarationGraph.Builder();
        for (var unit : units)
            results.add(LanguageJvmDeclarations.select(unit, counterparts.get(unit.sourceName()), symbols,
                    bySource.getOrDefault(unit.sourceName(), List.of()), leaves.get(unit.sourceName()), ownerRoots, graph));
        var floating = mixedFloat && results.stream().allMatch(UnitResult::successful)
                ? VerifiedMixedFloat.verify(units, language, platform, members) : null;
        return new Result(metadata, digests, results, floating, graph.build(results));
    }

    private static Module module(String name, String version) {
        var module = new Module();
        module.setName(List.of(name.split("\\.")));
        module.setVersion(version);
        module.setAvailable(true);
        return module;
    }

    private static List<Pin> pins() throws IOException {
        var pins = new LinkedHashMap<String, Pin>();
        try (var stream = VerifiedLanguageSourceSet.class.getResourceAsStream(MANIFEST)) {
            if (stream == null) throw new IOException("Missing pinned language source inventory");
            var rows = new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            if (rows.isEmpty() || !rows.getFirst().equals("upstream_path\tsha256\tjava_counterparts"))
                throw new IOException("Invalid pinned language source inventory header");
            for (var row : rows.subList(1, rows.size())) {
                var columns = row.split("\t", -1);
                if (columns.length != 3 || !columns[1].matches("[0-9a-f]{64}")
                        || !columns[0].matches("language/(src|runtime)/ceylon/language/[A-Za-z0-9_/]+\\.(ceylon|java)")
                        || !(columns[0].startsWith(SOURCE_ROOT) && columns[0].endsWith(".ceylon")
                             || columns[0].startsWith(JAVA_ROOT) && columns[0].endsWith(".java") && columns[2].isEmpty()))
                    throw new IOException("Invalid pinned language inventory row: " + row);
                var java = columns[2].isEmpty() ? List.<String>of() : List.of(columns[2].split(", "));
                if (pins.putIfAbsent(columns[0], new Pin(columns[0], columns[1], java)) != null)
                    throw new IOException("Duplicate pinned language source: " + columns[0]);
            }
        }
        var selectedJava = pins.values().stream().flatMap(pin -> pin.javaCounterparts().stream()).sorted().toList();
        var java = pins.keySet().stream().filter(path -> path.startsWith(JAVA_ROOT)).sorted().toList();
        if (!selectedJava.equals(java)) throw new IOException("Unpaired pinned language Java counterpart");
        return List.copyOf(pins.values());
    }

    private static byte[] read(Pin pin, LanguageBootstrap.Resources resources) throws IOException {
        byte[] bytes;
        try (InputStream stream = resources.open(pin.path())) {
            if (stream == null) throw new IOException("Resource is missing");
            bytes = stream.readAllBytes();
        } catch (IOException failure) {
            throw new IOException("Cannot read pinned language source: " + pin.path(), failure);
        }
        try {
            var digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            if (!digest.equals(pin.sha256())) throw new IOException("Pinned language source mismatch: " + pin.path());
        } catch (NoSuchAlgorithmException failure) {
            throw new AssertionError(failure);
        }
        return bytes;
    }
}
