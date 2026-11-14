package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.eclipse.ceylon.compiler.typechecker.parser.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.cli.CompileCommand;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import static org.junit.jupiter.api.Assertions.*;

/** Exact production.py M11 negative variants, with fresh invocation-owned models and outputs. */
@Tag("m11-acceptance")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class M11AcceptanceTest {
    abstract int shardIndex();
    long cpuStart;
    static long cpu() { return ((com.sun.management.OperatingSystemMXBean)java.lang.management.ManagementFactory.getOperatingSystemMXBean()).getProcessCpuTime(); }
    // Match the external runner's workspace volume rather than the OS temp volume.
    static final class WorkspaceTemp implements org.junit.jupiter.api.io.TempDirFactory {
        @Override public Path createTempDirectory(org.junit.jupiter.api.extension.AnnotatedElementContext element,
                org.junit.jupiter.api.extension.ExtensionContext context) throws IOException {
            return Files.createTempDirectory(Files.createDirectories(Path.of("build/tmp/m11-acceptance", context.getRequiredTestClass().getSimpleName())), "case-").toAbsolutePath();
        }
    }
    @TempDir(factory = WorkspaceTemp.class) Path temp;
    @BeforeAll void environment() {
        cpuStart = cpu();
        System.out.println("M11 java.home=" + System.getProperty("java.home")
                + " java.version=" + System.getProperty("java.version"));
    }
    @AfterAll void resources() {
        long peakHeap = java.lang.management.ManagementFactory.getMemoryPoolMXBeans().stream()
                .filter(p -> p.getType() == java.lang.management.MemoryType.HEAP)
                .mapToLong(p -> p.getPeakUsage().getUsed()).sum();
        System.out.printf(Locale.ROOT, "M11 worker pid=%d shard=%d cpu_ms=%.3f peak_heap_pool_bytes=%d%n",
                ProcessHandle.current().pid(), shardIndex(), (cpu()-cpuStart)/1e6, peakHeap);
    }
    record Case(String id, String family, List<String> sources, boolean reverse) {
        @Override public String toString() { return id; }
    }

    Stream<Case> cases() throws IOException {
        String fixtures;
        try (var input = Objects.requireNonNull(M11AcceptanceTest.class.getResourceAsStream("/m11-negative-cases.txt"))) {
            fixtures = new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
        var result = new ArrayList<Case>();
        for (String block : fixtures.split("(?m)^=== ")) {
            if (block.isBlank()) continue;
            int newline = block.indexOf('\n');
            String family = block.substring(0, newline);
            String[] parts = block.substring(newline + 1).split("\n--- use\n", -1);
            String declaration = parts[0], use = parts[1].stripTrailing();
            if (family.startsWith("semantic-")) {
                // Sorted physical filenames: entry.ceylon precedes part.ceylon.
                add(result, family, 0, List.of("shared void run(){print(\"valid\");}", declaration));
            } else {
                String unused = "void unused(){" + use + "}";
                boolean useOnly = Set.of("callable", "named", "spread").contains(family);
                var variants = List.of(List.of(declaration + (useOnly ? "\n" + unused : "")),
                        List.of(unused + "\n" + declaration), List.of(declaration + "\n" + unused),
                        List.of(declaration, unused));
                for (int variant = 0; variant < variants.size(); variant++) {
                    var sources = new ArrayList<>(variants.get(variant));
                    sources.add("shared void run(){print(\"valid\");}");
                    add(result, family, variant, sources);
                }
            }
        }
        assertEquals(280, result.size(), "complete historical matrix");
        assertEquals(280, result.stream().map(Case::id).distinct().count(), "unique stable case IDs");
        Pattern selection = Pattern.compile(System.getProperty("fenix.m11.case", ".*"));
        int shards = Integer.getInteger("fenix.m11.workers", 1);
        assertTrue(shards == 1 || shards == 2, "one or two process workers only");
        var selected = java.util.stream.IntStream.range(0, result.size())
                .filter(i -> i % shards == shardIndex()).mapToObj(result::get)
                .filter(c -> selection.matcher(c.id()).find()).toList();
        assertFalse(selected.isEmpty(), "case selector matched no cases");
        return selected.stream();
    }

    private static void add(List<Case> cases, String family, int variant, List<String> sources) {
        for (int order = 0; order < 2; order++)
            cases.add(new Case(family + "/v" + variant + "/order" + order, family, List.copyOf(sources), order == 1));
    }

    @ParameterizedTest(name = "{0}") @MethodSource("cases")
    void rejectedBatch(Case test) throws Exception {
        long started = System.nanoTime();
        var units = new ArrayList<SourceUnit>();
        var files = new ArrayList<Path>();
        for (int i = 0; i < test.sources().size(); i++) {
            Path file = temp.resolve(test.family().startsWith("semantic-")
                    ? (i == 0 ? "entry.ceylon" : "part.ceylon") : "part" + i + ".ceylon");
            Files.writeString(file, test.sources().get(i).replace("\n", System.lineSeparator())); files.add(file);
            var unit = new SourceUnit(file.toString(), "", Files.readString(file));
            assertTrue(CeylonParserFacade.parse(unit.sourceName(), unit.source()).successful(), "invalid fixture");
            units.add(unit);
        }
        if (test.reverse()) { Collections.reverse(units); Collections.reverse(files); }
        var syntax = ScalarLowering.originalSyntax(units);
        // The old worker checked the direct frontend once per physical fixture, before both argv orders.
        // Keep that check on order0; order1 has independent compiler/CLI invocations, without shared models.
        var frontend = test.reverse() ? null : CeylonTypechecker.check(units);
        Path output = temp.resolve("api");
        var result = CeylonJvmCompiler.compile(units,
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { fail("rejected batch reached emission"); return null; },
                stage -> fail("rejected batch reached publication"),
                batch -> {
                    assertTrue(syntax.isEmpty(), "syntax rejection reached semantic checker");
                    return CeylonTypechecker.check(batch);
                });
        assertFalse(result.successful()); assertTrue(result.artifacts().isEmpty()); assertFalse(Files.exists(output));
        String boundary = !syntax.isEmpty() ? "syntax"
                : result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.SEMANTIC) ? "semantic" : "typed";
        var expected = test.family().startsWith("semantic-") ? Diagnostic.Origin.SEMANTIC : Diagnostic.Origin.UNSUPPORTED;
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == expected && d.line() > 0 && d.column() > 0), result.diagnostics().toString());
        assertFalse(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.LEXER
                || d.origin() == Diagnostic.Origin.PARSER || (expected == Diagnostic.Origin.UNSUPPORTED && d.origin() == Diagnostic.Origin.SEMANTIC)));
        int code = switch (test.family()) {
            case "semantic-competing-refinements" -> 350;
            case "semantic-missing-actual" -> 600;
            case "semantic-wrong-type" -> 9000;
            case "semantic-illegal-nondefault", "semantic-illegal-reopen", "semantic-aliased-nondefault" -> 500;
            default -> 0;
        };
        if (code != 0) assertTrue(result.diagnostics().stream().anyMatch(d -> d.code() == code));

        var args = new ArrayList<>(List.of("--out", temp.resolve("cli").toString(), "--entry", "run"));
        files.forEach(file -> args.add(file.toString()));
        var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
        int exit = CompileCommand.run(args.toArray(String[]::new), new PrintStream(out), new PrintStream(err));
        assertEquals(1, exit, err.toString()); assertEquals("", out.toString());
        assertTrue(err.toString().contains(": error:")); assertFalse(err.toString().contains("Internal"));
        assertTrue(Pattern.compile(":\\d+:\\d+: error:").matcher(err.toString()).find(), err.toString());
        assertFalse(Files.exists(temp.resolve("cli")));
        try (var entries = Files.list(temp)) { assertFalse(entries.anyMatch(p -> p.getFileName().toString().startsWith(".fenix-staging-"))); }
        System.out.printf(Locale.ROOT, "M11 case=%s boundary=%s direct-semantic=%s elapsed_ms=%.3f child_processes=0%n",
                test.id(), boundary, frontend == null ? "not-repeated" : frontend.successful(), (System.nanoTime() - started) / 1_000_000.0);
    }
}
