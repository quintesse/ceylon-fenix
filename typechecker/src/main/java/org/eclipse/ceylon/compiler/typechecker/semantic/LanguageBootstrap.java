package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.eclipse.ceylon.fenix.profile.CompilerPhase;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Key;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Request;
import org.eclipse.ceylon.fenix.interop.PlatformStringBuilder;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.common.Backends;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Package;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Reads a bounded bundle through this compiler's classloader, never through the filesystem. */
final class LanguageBootstrap {
    static final String ROOT = "org/eclipse/ceylon/fenix/bootstrap/";
    static final String MODULE_NAME = "ceylon.language";
    static final String MODULE_VERSION = "1.3.4-SNAPSHOT";
    static final Set<String> PACKAGES = Set.of(MODULE_NAME, "ceylon.language.meta",
            "ceylon.language.meta.declaration", "ceylon.language.meta.model");
    @FunctionalInterface interface Resources { InputStream open(String name) throws IOException; }
    record Model(Module module, List<CheckedUnit> units, List<Diagnostic> diagnostics, List<VerifiedLanguageFunction> executable, VerifiedFinishedUnit finished, VerifiedComparisonUnit comparison, VerifiedComparableUnit comparable, List<VerifiedNumericUnit> numeric, VerifiedNativeNumbers nativeNumbers, List<VerifiedStreamUnit> streams, VerifiedArray array, VerifiedSequences sequences, VerifiedSpan span, Function classNameHeader, VerifiedEntry entry, VerifiedInitializationError initializationError, VerifiedNothingGetter nothingGetter, VerifiedResourceProtocols resourceProtocols, List<VerifiedJvmLeaves.Body> jvmLeaves, List<VerifiedJvmLeaves.Publication> publishedJvmDeclarations, List<VerifiedRuntimeObjects> runtimeObjects, VerifiedFloatParser floatParser, VerifiedStringBuilder stringBuilder, VerifiedFormatHelpers formatHelpers) {}

    private enum JvmDeclarations { NONE, VERIFY, PUBLISH }

    static Model load() {
        // Only the original resources from this compiler use the post-refinement cache.
        return load(name -> LanguageBootstrap.class.getClassLoader().getResourceAsStream(name),
                JvmDeclarations.NONE, false, false, false, false, false, PlatformJavaMembers::resolveRequests, true);
    }

    static Model loadForPublication(Resources resources) {
        return load(resources, JvmDeclarations.PUBLISH, true, false, false, false, false,
                PlatformJavaMembers::resolveRequests, false);
    }

    static Model load(Resources resources) { return load(resources, false, false); }

    static Model load(Resources resources, boolean checkJvmLeaves, boolean checkRuntimeObjects) {
        return load(resources, checkJvmLeaves, checkRuntimeObjects, PlatformJavaMembers::resolveRequests);
    }

    @FunctionalInterface interface PlatformSymbols {
        Map<Key, PlatformJavaMembers.Member>
                resolve(List<Request> requests) throws IOException;
    }

    static Model load(Resources resources, boolean checkJvmLeaves, boolean checkRuntimeObjects, PlatformSymbols platformSymbols) {
        return load(resources, checkJvmLeaves, checkRuntimeObjects, false, platformSymbols);
    }

    static Model load(Resources resources, boolean checkJvmLeaves, boolean checkRuntimeObjects,
            boolean nominalDescriptors, PlatformSymbols platformSymbols) {
        return load(resources, checkJvmLeaves, checkRuntimeObjects, nominalDescriptors, false, platformSymbols);
    }

    static Model load(Resources resources, boolean checkJvmLeaves, boolean checkRuntimeObjects,
            boolean nominalDescriptors, boolean checkFloatParser, PlatformSymbols platformSymbols) {
        return load(resources, checkJvmLeaves, checkRuntimeObjects, nominalDescriptors, checkFloatParser, false, platformSymbols);
    }

    static Model load(Resources resources, boolean checkJvmLeaves, boolean checkRuntimeObjects,
            boolean nominalDescriptors, boolean checkFloatParser, boolean checkBuilder, PlatformSymbols platformSymbols) {
        return load(resources, checkJvmLeaves, checkRuntimeObjects, nominalDescriptors, checkFloatParser, checkBuilder, false, platformSymbols);
    }

    static Model load(Resources resources, boolean checkJvmLeaves, boolean checkRuntimeObjects,
            boolean nominalDescriptors, boolean checkFloatParser, boolean checkBuilder, boolean checkFormatHelpers,
            PlatformSymbols platformSymbols) {
        return load(resources, checkJvmLeaves ? JvmDeclarations.VERIFY : JvmDeclarations.NONE,
                checkRuntimeObjects, nominalDescriptors, checkFloatParser, checkBuilder,
                checkFormatHelpers, platformSymbols, false);
    }

    private static Model load(Resources resources, JvmDeclarations jvmDeclarations, boolean checkRuntimeObjects,
            boolean nominalDescriptors, boolean checkFloatParser, boolean checkBuilder, boolean checkFormatHelpers,
            PlatformSymbols platformSymbols, boolean bundledBootstrap) {
        var diagnostics = new SemanticDiagnostics();
        boolean checkJvmLeaves = jvmDeclarations != JvmDeclarations.NONE;
        try {
            var names = read(resources, "sources.txt").lines().toList();
            if (names.size() != 200 || new HashSet<>(names).size() != 200
                    || !names.equals(names.stream().sorted().toList()))
                throw new IOException("Expected 200 unique sorted bootstrap paths in " + ROOT + "sources.txt");
            var module = new Module();
            module.setName(List.of(MODULE_NAME.split("\\.")));
            module.setVersion(MODULE_VERSION);
            module.setLanguageModule(module);
            module.setAvailable(true);
            var packages = new HashMap<String, Package>();
            for (var name : PACKAGES) packages.put(name, newPackage(module, name));
            var units = new ArrayList<CheckedUnit>();
            String nothingText = null;
            for (var name : names) {
                int slash = name.lastIndexOf('/');
                String pkg = slash < 0 ? "" : name.substring(0, slash).replace('/', '.');
                String file = name.substring(slash + 1);
                if (!PACKAGES.contains(pkg) || !file.matches("[A-Za-z0-9_]+\\.ceylon")
                        || file.equals("module.ceylon") || file.equals("package.ceylon"))
                    throw new IOException("Invalid bootstrap resource path: " + name);
                String source = read(resources, name);
                if ((ROOT + name).equals(VerifiedNothingGetter.SOURCE)) nothingText = source;
                org.eclipse.ceylon.compiler.typechecker.parser.ParseResult parsed;
                try (var phase = CompilerPhase.start("bootstrap.parse")) {
                    parsed = CeylonParserFacade.parse(ROOT + name, source);
                }
                var unit = new CheckedUnit(ROOT + name, pkg, parsed.compilationUnit());
                units.add(unit);
                diagnostics.parsed(unit, parsed.diagnostics());
                if (parsed.successful()) {
                    bind(unit, packages.get(pkg));
                    if (checkJvmLeaves && VerifiedJvmLeaves.selection(unit.sourceName()).isPresent()
                            || checkRuntimeObjects && VerifiedRuntimeObjects.selection(unit.sourceName()).isPresent()
                            || checkFloatParser && unit.sourceName().equals(VerifiedFloatParser.SOURCE)
                            || checkBuilder && unit.sourceName().equals(VerifiedStringBuilder.SOURCE)
                            || checkFormatHelpers && unit.sourceName().equals(VerifiedFormatHelpers.SOURCE))
                        unit.compilationUnit().getUnit().setSupportedBackends(Backend.Java.asSet());
                }
            }
            if (nominalDescriptors) {
                var source = VerifiedNominalRuntime.Source.BASES;
                var parsed = CeylonParserFacade.parse(source.path(), read(resources, source.relative()));
                var pkg = newPackage(module, "ceylon.language.impl");
                pkg.setShared(false);
                var unit = new CheckedUnit(source.path(), "ceylon.language.impl", parsed.compilationUnit());
                units.add(unit);
                diagnostics.parsed(unit, parsed.diagnostics());
                if (parsed.successful()) bind(unit, pkg);
            }
            List<VerifiedJvmLeaves.Body> jvmLeaves = List.of();
            List<VerifiedJvmLeaves.Publication> publishedJvmDeclarations = List.of();
            List<VerifiedRuntimeObjects> runtimeObjects = List.of();
            VerifiedFloatParser floatParser = null;
            VerifiedStringBuilder stringBuilder = null;
            VerifiedFormatHelpers formatHelpers = null;
            if (!diagnostics.hasErrors()) {
                try (var phase = CompilerPhase.start("bootstrap.analysis")) {
                    SemanticPipeline.declarations(units);
                    VerifiedJvmLeaves leaves = null;
                    TrustedPlatformModel platform = null;
                    Map<Key,
                            PlatformJavaMembers.Member> members = Map.of();
                    if (checkJvmLeaves || checkRuntimeObjects || checkFloatParser || checkBuilder || checkFormatHelpers) {
                        var requests = new ArrayList<Request>();
                        if (checkJvmLeaves) for (var leaf : VerifiedJvmLeaves.Leaf.values())
                            requests.add(new Request(leaf.platform, true, false));
                        if (checkRuntimeObjects) requests.addAll(VerifiedRuntimeObjects.requests());
                        if (checkFloatParser) requests.add(VerifiedFloatParser.REQUEST);
                        if (checkBuilder) requests.addAll(PlatformStringBuilder.requests());
                        if (checkFormatHelpers) requests.add(VerifiedFormatHelpers.REQUEST);
                        members = platformSymbols.resolve(requests);
                        platform = new TrustedPlatformModel(module, members);
                        if (checkJvmLeaves) leaves = VerifiedJvmLeaves.attach(platform, members);
                    }
                    if (bundledBootstrap) SemanticPipeline.remainingBundledBootstrap(units);
                    else SemanticPipeline.remaining(units);
                    diagnostics.collect(units);
                    if (leaves != null && !diagnostics.hasErrors()) {
                        if (jvmDeclarations == JvmDeclarations.PUBLISH) publishedJvmDeclarations = leaves.select(units);
                        else jvmLeaves = leaves.verify(units, diagnostics);
                    }
                    if (checkRuntimeObjects && !diagnostics.hasErrors())
                        runtimeObjects = VerifiedRuntimeObjects.verify(units, platform, members, diagnostics);
                    if (checkFloatParser && !diagnostics.hasErrors())
                        floatParser = VerifiedFloatParser.verify(units, platform, members);
                    if (checkBuilder && !diagnostics.hasErrors())
                        stringBuilder = VerifiedStringBuilder.verify(units, platform, members);
                    if (checkFormatHelpers && !diagnostics.hasErrors())
                        formatHelpers = VerifiedFormatHelpers.verify(units, platform, members);
                }
            }
            if (diagnostics.hasErrors()) throw new BootstrapException("Bundled language analysis failed", null, diagnostics.sorted());
            var functions = VerifiedLanguageFunction.DESCRIPTORS.stream()
                    .map(d -> VerifiedLanguageFunction.verified(d, units, module)).toList();
            var array = VerifiedArray.verified(units, module);
            var numbers = VerifiedNativeNumbers.verified(units, module);
            return new Model(module, List.copyOf(units), diagnostics.sorted(), functions,
                    VerifiedFinishedUnit.verified(units, module), VerifiedComparisonUnit.verified(units, module), VerifiedComparableUnit.verified(units, module),
                    VerifiedNumericUnit.RESOURCES.stream().map(r -> VerifiedNumericUnit.verified(r, units, module)).toList(), numbers, VerifiedStreamUnit.RESOURCES.stream().limit(2).map(r->VerifiedStreamUnit.verified(r,units,module)).toList(),
                    array, VerifiedSequences.verified(units, module, array), VerifiedSpan.verified(units, numbers), VerifiedLanguageSlice.verifyClassNameHeader(units),
                    VerifiedEntry.verified(units), VerifiedInitializationError.verified(units, module),
                    VerifiedNothingGetter.verified(units, module, Objects.requireNonNull(nothingText)),
                    VerifiedResourceProtocols.verified(units, module), jvmLeaves, publishedJvmDeclarations,
                    runtimeObjects, floatParser, stringBuilder, formatHelpers);
        } catch (BootstrapException e) { throw e; }
        catch (Exception e) { throw new BootstrapException("Cannot initialize bundled language: " + e.getMessage(), e, diagnostics.sorted()); }
    }

    private static String read(Resources resources, String name) throws IOException {
        try (var phase = CompilerPhase.start("bootstrap.resource");
             var input = resources.open(ROOT + name)) {
            if (input == null) throw new FileNotFoundException("Missing bootstrap resource " + ROOT + name);
            byte[] bytes = input.readAllBytes();
            String source = ROOT + name;
            for (var descriptor : VerifiedLanguageFunction.RESOURCES) if (source.equals(descriptor.source()))
                verifyBytes(source, bytes, descriptor.bytes(), descriptor.sha256());
            if (source.equals(VerifiedEntry.SOURCE))
                verifyBytes(source, bytes, VerifiedEntry.BYTES, VerifiedEntry.SHA256);
            if (source.equals(VerifiedInitializationError.SOURCE))
                verifyBytes(source, bytes, VerifiedInitializationError.BYTES, VerifiedInitializationError.SHA256);
            if (source.equals(VerifiedNothingGetter.SOURCE))
                verifyBytes(source, bytes, VerifiedNothingGetter.BYTES, VerifiedNothingGetter.SHA256);
            for (var pin : VerifiedResourceProtocols.PINS) if (source.equals(pin.source()))
                verifyBytes(source, bytes, pin.bytes(), pin.sha256());
            if (source.equals(VerifiedFinishedUnit.SOURCE))
                verifyBytes(source, bytes, VerifiedFinishedUnit.BYTES, VerifiedFinishedUnit.SHA256);
            for (var pin : VerifiedLanguageSlice.BOOLEAN_SOURCES) if (source.equals(pin.source()))
                verifyBytes(source, bytes, pin.bytes(), pin.sha256());
            if (source.equals(VerifiedLanguageSlice.CALLABLE))
                verifyBytes(source, bytes, 2688, VerifiedLanguageSlice.CALLABLE_SHA256);
            if (source.equals(VerifiedLanguageSlice.CLASS_NAME))
                verifyBytes(source, bytes, 1157, VerifiedLanguageSlice.CLASS_NAME_SHA256);
            if (source.equals(VerifiedComparisonUnit.SOURCE))
                verifyBytes(source, bytes, VerifiedComparisonUnit.BYTES, VerifiedComparisonUnit.SHA256);
            for(var resource:VerifiedNumericUnit.RESOURCES) if(source.equals(resource.source()))
                verifyBytes(source,bytes,resource.bytes(),resource.sha256());
            for(var resource:VerifiedStreamUnit.RESOURCES) if(source.equals(resource.source()))
                verifyBytes(source,bytes,resource.bytes(),resource.sha256());
            if (source.equals(VerifiedArray.SOURCE))
                verifyBytes(source, bytes, VerifiedArray.BYTES, VerifiedArray.SHA256);
            for (var pin : VerifiedSequences.PINS) if (source.equals(pin.source()))
                verifyBytes(source, bytes, pin.bytes(), pin.sha256());
            for(var pin:VerifiedNativeNumbers.PINS) if(source.equals(pin.source()))
                verifyBytes(source,bytes,pin.bytes(),pin.sha256());
            for (var pin : VerifiedSpan.PINS) if (source.equals(pin.source()))
                verifyBytes(source, bytes, pin.bytes(), pin.sha256());
            if (source.equals(VerifiedComparableUnit.SOURCE))
                verifyBytes(source, bytes, VerifiedComparableUnit.BYTES, VerifiedComparableUnit.SHA256);
            var leaf = VerifiedJvmLeaves.selection(source).orElse(null);
            if (leaf != null) verifyBytes(source, bytes, leaf.bytes, leaf.sha256);
            var object = VerifiedRuntimeObjects.selection(source).orElse(null);
            if (object != null) verifyBytes(source, bytes, object.bytes, object.digest());
            var nominalSource = VerifiedNominalRuntime.source(source);
            if (nominalSource != null) verifyBytes(source, bytes, nominalSource.bytes, nominalSource.digest());
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
        } catch (IOException | java.security.NoSuchAlgorithmException e) { throw new IOException("Cannot read bootstrap resource " + ROOT + name, e); }
    }

    private static void verifyBytes(String source, byte[] bytes, int size, String sha256)
            throws IOException, java.security.NoSuchAlgorithmException {
        String digest = HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
        if (bytes.length != size || !digest.equals(sha256))
            throw new IOException("Pinned bootstrap resource mismatch: " + source);
    }

    static Package newPackage(Module module, String name) {
        var pkg = new Package();
        pkg.setName(name.isEmpty() ? List.of() : List.of(name.split("\\.")));
        pkg.setModule(module);
        pkg.setShared(true);
        module.getPackages().add(pkg);
        return pkg;
    }

    static void bind(CheckedUnit checked, Package pkg) {
        String name = checked.sourceName();
        var unit = new Unit();
        unit.setFilename(name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1));
        unit.setFullPath(name);
        unit.setRelativePath(name);
        unit.setPackage(pkg);
        unit.setSupportedBackends(Backends.ANY);
        pkg.addUnit(unit);
        checked.compilationUnit().setUnit(unit);
    }
}
