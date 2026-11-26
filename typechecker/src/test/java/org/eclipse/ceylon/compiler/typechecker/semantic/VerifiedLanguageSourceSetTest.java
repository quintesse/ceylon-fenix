package org.eclipse.ceylon.compiler.typechecker.semantic;

import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.BackendSelection.*;
import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Disposition.*;
import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.Branch;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet.UnitResult;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Key;
import org.eclipse.ceylon.model.typechecker.context.TypeCache;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.ModuleImport;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VerifiedLanguageSourceSetTest {
    private static final String SOURCE = "language/src/ceylon/language/";
    private static final String JAVA = "language/runtime/ceylon/language/";
    private static final String FIXTURES = "org/eclipse/ceylon/fenix/pinned-language/";

    @Test
    void checksOriginalJvmUnitsAndSelectsNativeBranchesAndCounterparts(@TempDir Path root) throws IOException {
        stageSources(root);
        var result = VerifiedLanguageSourceSet.check(root);
        assertFalse(result.successful());
        assertEquals(257, result.sourceDigests().size());
        assertEquals(223, result.units().size());
        var metadata = result.descriptors();
        assertEquals(7, metadata.sourceDigests().size());
        assertEquals("ceylon.language", metadata.module().name());
        assertEquals("1.3.4-SNAPSHOT", metadata.module().version());
        assertEquals("maven", metadata.module().namespace());
        assertEquals("org.ceylon-lang", metadata.module().group());
        assertEquals(new VerifiedLanguageDescriptors.JvmImport("java.base", "7", "jrt:/java.base",
                        List.of(new VerifiedLanguageDescriptors.Annotation("native", List.of("jvm")))),
                metadata.module().jvmImport());
        assertEquals(Map.of("ceylon.language", true, "ceylon.language.impl", false, "ceylon.language.meta", true,
                        "ceylon.language.meta.declaration", true, "ceylon.language.meta.model", true,
                        "ceylon.language.serialization", true),
                metadata.packages().stream().collect(Collectors.toMap(
                        VerifiedLanguageDescriptors.Package::name, VerifiedLanguageDescriptors.Package::shared)));

        var units = result.units().stream().collect(Collectors.toMap(unit -> unit.unit().sourceName(), unit -> unit));
        var language = units.get(SOURCE + "operatingSystem.ceylon").unit().compilationUnit()
                .getUnit().getPackage().getModule();
        assertEquals("org.ceylon-lang", language.getGroupId());
        assertEquals(1, language.getImports().size());
        var javaBase = language.getImports().getFirst();
        assertEquals("java.base", javaBase.getModule().getNameAsString());
        assertEquals("7", javaBase.getModule().getVersion());
        assertEquals(Backend.Java.asSet(), javaBase.getNativeBackends());
        assertTrue(result.units().stream().allMatch(unit ->
                unit.unit().compilationUnit().getUnit().getSupportedBackends().equals(Backend.Java.asSet())));
        checkPackageVisibility(language);

        checkPlatformUse(units.get(SOURCE + "identityHash.ceylon"),
                new Key("java.lang.System", "identityHashCode", "(Ljava/lang/Object;)I"), 22, false, List.of());
        checkPlatformUse(units.get(SOURCE + "infinity.ceylon"),
                new Key("java.lang.Double", "POSITIVE_INFINITY", "D"), 29, true, List.of());
        checkPlatformUse(units.get(SOURCE + "operatingSystem.ceylon"),
                new Key("java.lang.System", "lineSeparator", "()Ljava/lang/String;"), 84, false, List.of());
        checkPlatformUse(units.get(SOURCE + "parseFloat.ceylon"),
                new Key("java.lang.Double", "parseDouble", "(Ljava/lang/String;)D"), 224, false,
                List.of("java.lang.NumberFormatException"));
        checkPlatformUse(units.get(SOURCE + "formatFloat.ceylon"),
                new Key("java.lang.Math", "log10", "(D)D"), 258, false, List.of());
        var remaining = result.units().stream().filter(unit -> !unit.successful()).collect(
                Collectors.toMap(unit -> unit.unit().sourceName().substring(SOURCE.length()),
                        unit -> unit.diagnostics().stream().filter(d -> d.severity() == Diagnostic.Severity.ERROR).count()));
        assertEquals(Map.of("Contextual.ceylon", 9L, "StringBuilder.ceylon", 76L, "StringTokens.ceylon", 10L,
                "process.ceylon", 17L, "runtime.ceylon", 9L, "serialization/NativeDeque.ceylon", 8L,
                "serialization/NativeMap.ceylon", 16L, "system.ceylon", 7L), remaining);

        var declarations = result.units().stream().flatMap(unit -> unit.declarations().stream()).toList();
        assertEquals(Map.of(COMMON, 313L, HEADER, 44L, JVM, 19L, OTHER, 19L),
                declarations.stream().filter(Branch::topLevel)
                        .collect(Collectors.groupingBy(Branch::declaredBackend, Collectors.counting())));
        assertTrue(declarations.stream().anyMatch(branch -> !branch.topLevel()
                && branch.declaredBackend() == COMMON && branch.effectiveBackend() == OTHER));
        assertTrue(declarations.stream().filter(branch -> branch.effectiveBackend() == OTHER)
                .allMatch(branch -> branch.disposition() == EXCLUDED));
        var os = units.get(SOURCE + "operatingSystem.ceylon");
        assertEquals(CEYLON, branch(os, "name", HEADER).disposition());
        assertEquals(CEYLON, branchAt(os, "string", 69).disposition());
        assertEquals(CONTRACT, branch(os, "version", HEADER).disposition());
        assertEquals(branch(os, "version", HEADER).line(), branch(os, "version", JVM).headerLine());
        assertEquals(CEYLON, branch(os, "newline", JVM).disposition());
        assertEquals(branch(os, "newline", HEADER).line(), branch(os, "newline", JVM).headerLine());
        assertEquals(EXCLUDED, branch(os, "newline", OTHER).disposition());
        var tokens = units.get(SOURCE + "StringTokens.ceylon");
        checkReplacement(tokens, "str", 14, 155);
        checkReplacement(tokens, "separator", 15, 156);
        checkReplacement(tokens, "discardSeparators", 16, 157);
        checkReplacement(tokens, "groupSeparators", 17, 158);
        checkReplacement(tokens, "limit", 18, 159);
        var contextual = units.get(SOURCE + "Contextual.ceylon");
        checkReplacement(contextual, "Element", 54, 69);
        checkReplacement(contextual, "newValue", 61, 88);
        var nativeMap = units.get(SOURCE + "serialization/NativeMap.ceylon");
        checkReplacement(nativeMap, "Key", 17, 28);
        checkReplacement(nativeMap, "Element", 17, 28);
        var privateMember = branch(nativeMap, "m", JVM);
        assertEquals(0, privateMember.headerLine());
        assertEquals(CEYLON, privateMember.disposition());
        var builderSetter = units.get(SOURCE + "StringBuilder.ceylon").declarations().stream()
                .filter(branch -> branch.line() == 263).findFirst().orElseThrow();
        assertEquals(JVM, builderSetter.declaredBackend());
        assertEquals(CEYLON, builderSetter.disposition());
        assertEquals(0, builderSetter.headerLine());
        var args = units.get(SOURCE + "vmArguments.ceylon");
        assertEquals(List.of(JAVA + "vmArguments_.java"), args.javaCounterparts());
        assertEquals(CONTRACT, branch(args, "vmArguments", JVM).disposition());
        assertEquals(List.of(JAVA + "Boolean.java", JAVA + "true_.java", JAVA + "false_.java"),
                units.get(SOURCE + "Boolean.ceylon").javaCounterparts());
        assertEquals(List.of(JAVA + "Tuple.java", JAVA + "arrayToTuple_.java"),
                units.get(SOURCE + "Tuple.ceylon").javaCounterparts());
        assertEquals(24, result.units().stream().filter(unit -> !unit.javaCounterparts().isEmpty()).count());
        assertEquals(27, result.units().stream().flatMap(unit -> unit.javaCounterparts().stream()).distinct().count());
    }

    @Test
    void rejectsMissingCounterpartsAndCorruptOriginalsBeforeAnalysis() {
        var java = JAVA + "vmArguments_.java";
        var missing = assertThrows(IOException.class, () ->
                VerifiedLanguageSourceSet.check(path -> path.equals(java) ? null : fixture(path)));
        assertEquals("Cannot read pinned language source: " + java, missing.getMessage());
        for (var changed : List.of(JAVA + "Boolean.java", SOURCE + "module.ceylon", SOURCE + "identityHash.ceylon")) {
            var corrupt = assertThrows(IOException.class, () -> VerifiedLanguageSourceSet.check(path ->
                    path.equals(changed) ? new ByteArrayInputStream(new byte[0]) : fixture(path)));
            assertEquals("Pinned language source mismatch: " + changed, corrupt.getMessage());
        }
    }

    @Test
    void keepsTrustedPackageAndStaticJavaSelectionOutOfOrdinarySourceBatches() {
        var reserved = assertThrows(IllegalArgumentException.class, () -> CeylonTypechecker.check(List.of(
                new SourceUnit("imposter.ceylon", "ceylon.language", "shared value infinity = 1.0;"))));
        assertEquals("Reserved bootstrap package: ceylon.language", reserved.getMessage());
        var ordinary = CeylonTypechecker.check(List.of(
                new SourceUnit("application.ceylon", "application", """
                        import java.lang { System }
                        shared String newline() => System.lineSeparator();
                        """)));
        assertFalse(ordinary.successful());
        assertTrue(ordinary.diagnostics().stream().anyMatch(d -> d.line() == 1 && d.message().contains("java.lang")));
    }

    private static void checkPlatformUse(UnitResult unit, Key key, int line, boolean field, List<String> thrown) {
        assertTrue(unit.successful(), unit.diagnostics()::toString);
        assertEquals(1, unit.platformUses().size(), unit.platformUses()::toString);
        var use = unit.platformUses().getFirst();
        assertEquals(line, use.line());
        assertEquals("jrt:/java.base/" + key.owner().replace('.', '/') + ".class", use.classLocation());
        assertEquals(key, use.member().key());
        assertEquals(key.owner(), use.member().declaringOwner());
        assertTrue(use.member().isStatic());
        assertEquals(field, use.member().field());
        assertEquals(thrown, use.member().thrownTypes());
    }

    private static Branch branch(UnitResult unit, String name, VerifiedLanguageSourceSet.BackendSelection backend) {
        return unit.declarations().stream().filter(branch -> name.equals(branch.name())
                && branch.declaredBackend() == backend).findFirst().orElseThrow();
    }

    private static Branch branchAt(UnitResult unit, String name, int line) {
        return unit.declarations().stream().filter(branch -> name.equals(branch.name()) && branch.line() == line)
                .findFirst().orElseThrow();
    }

    private static void checkReplacement(UnitResult unit, String name, int headerLine, int jvmLine) {
        var header = branchAt(unit, name, headerLine);
        assertEquals(HEADER, header.effectiveBackend());
        assertEquals(CONTRACT, header.disposition(), header::toString);
        var jvm = branchAt(unit, name, jvmLine);
        assertEquals(JVM, jvm.effectiveBackend());
        assertEquals(CEYLON, jvm.disposition(), jvm::toString);
    }

    private static void checkPackageVisibility(Module language) {
        var external = new Module();
        external.setName(List.of("example"));
        external.setLanguageModule(language);
        external.addImport(new ModuleImport(null, language, false, false));
        var path = "visibility.ceylon";
        var parsed = CeylonParserFacade.parse(path, """
                import ceylon.language.impl { BaseIterator }
                import ceylon.language.serialization { Element }
                void run() {}
                """);
        assertTrue(parsed.successful(), parsed.diagnostics()::toString);
        var unit = new CheckedUnit(path, "example", parsed.compilationUnit());
        LanguageBootstrap.bind(unit, LanguageBootstrap.newPackage(external, "example"));
        var previous = TypeCache.setEnabled(false);
        var diagnostics = new SemanticDiagnostics();
        try {
            SemanticPipeline.declarations(List.of(unit));
            SemanticPipeline.remaining(List.of(unit));
            diagnostics.collect(List.of(unit));
        } finally {
            TypeCache.setEnabled(previous);
            Type.resetDepth(0);
        }
        var errors = diagnostics.sorted().stream().filter(d -> d.severity() == Diagnostic.Severity.ERROR).toList();
        assertEquals(1, errors.size(), errors::toString);
        assertEquals(402, errors.getFirst().code());
        assertEquals(1, errors.getFirst().line());
        assertEquals(8, errors.getFirst().column());
        assertTrue(errors.getFirst().message().contains("ceylon.language.impl"));
    }

    private static void stageSources(Path root) throws IOException {
        try (var manifest = Objects.requireNonNull(resource("org/eclipse/ceylon/fenix/pinned-language-sources.tsv"))) {
            for (var row : new String(manifest.readAllBytes(), StandardCharsets.UTF_8).lines().skip(1).toList()) {
                var name = row.substring(0, row.indexOf('\t'));
                var output = root.resolve(name);
                Files.createDirectories(output.getParent());
                try (var input = Objects.requireNonNull(fixture(name), name)) {
                    Files.copy(input, output);
                }
            }
        }
    }

    private static InputStream fixture(String name) {
        if (name.startsWith(VerifiedLanguageSourceSet.SOURCE_ROOT)) {
            var source = resource(LanguageBootstrap.ROOT + name.substring(VerifiedLanguageSourceSet.SOURCE_ROOT.length()));
            if (source != null) return source;
        }
        return resource(FIXTURES + name);
    }

    private static InputStream resource(String name) {
        return VerifiedLanguageSourceSetTest.class.getClassLoader().getResourceAsStream(name);
    }
}
