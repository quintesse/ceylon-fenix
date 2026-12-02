package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.net.URL;
import java.net.URLClassLoader;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.JarFile;
import javax.tools.ToolProvider;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.fenix.interop.DependencyInputException;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LanguageLibraryBuilderTest {
    @Test void compilesDifferentSourceLibraryWithPrivateStateAndSharedFirstAccess(@TempDir Path directory)
            throws Exception {
        var output = directory.resolve("alternate.jar");
        var result = CeylonJvmCompiler.compileLibrary(List.of(new SourceUnit("exports.ceylon", "alternate", """
                import ceylon.language { Text = String }
                class Detail(shared Text payload) {}
                shared class Parcel(Text input) {
                    Text captured = input;
                    Text reveal() => captured;
                    shared Text text => reveal();
                    shared Text getCaptured() => "explicit method";
                }
                shared Parcel ready = Parcel("different body");
                shared Text? missing = null;
                shared object cycles { shared Text caption = loop; }
                shared Text loop = cycles.caption;
                shared interface Named { shared formal Text name; }
                shared class Label(shared actual Text name) satisfies Named {}
                shared interface Source<out T> { shared formal T item; }
                shared class Feed(shared actual Label item) satisfies Source<Label> {}
                shared interface Producer { shared formal Named label; shared formal Source<Label> source; }
                shared class Supplies() satisfies Producer {
                    shared actual Label label => Label("narrower");
                    shared actual Feed source => Feed(label);
                    shared Source<Label> exact(Source<Label> input) => input;
                }
                """)), new JvmLibraryCompileOptions(output));
        assertTrue(result.successful(), result.diagnostics().toString());
        assertNull(result.mainClass());
        assertEquals(List.of(output), result.artifacts());
        try (var loader = new URLClassLoader(new URL[] {output.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
            var detail = loader.loadClass("alternate.Detail");
            assertFalse(java.lang.reflect.Modifier.isPublic(detail.getModifiers()));
            var ready = loader.loadClass("alternate.ready_").getMethod("get_");
            var first = ready.invoke(null);
            assertSame(first, ready.invoke(null));
            assertEquals("different body", first.getClass().getMethod("getText").invoke(first));
            assertEquals("explicit method", first.getClass().getMethod("getCaptured").invoke(first));
            assertThrows(NoSuchMethodException.class, () -> first.getClass().getMethod("getInput"));
            assertThrows(NoSuchMethodException.class, () -> first.getClass().getMethod("reveal"));
            var missing = loader.loadClass("alternate.missing_").getMethod("get_");
            assertNull(missing.invoke(null));
            assertNull(missing.invoke(null));
            var loop = loader.loadClass("alternate.loop_").getMethod("get_");
            var cycles = loader.loadClass("alternate.cycles_").getMethod("get_");
            var cycle = assertThrows(InvocationTargetException.class, () -> loop.invoke(null)).getCause();
            assertEquals("ceylon.language.InitializationError", cycle.getClass().getName());
            assertEquals("Cyclic initialization trying to read the value of 'loop' before it was set", cycle.getMessage());
            assertSame(loader, cycle.getClass().getClassLoader());
            assertSame(cycle, assertThrows(InvocationTargetException.class, () -> cycles.invoke(null)).getCause());
            assertSame(cycle, assertThrows(InvocationTargetException.class, () -> loop.invoke(null)).getCause());
            assertSame(first, ready.invoke(null));
        }
    }
    @Test void rejectsUnavailableLibraryShapesAndJavaSignatureCollisions(@TempDir Path directory) throws Exception {
        assertLibraryRefusal(directory, "body", "sample", """
                shared class Extra() {
                    shared String unused() => "x".uppercased;
                }
                """, "Unsupported source-library member access", 2);
        assertLibraryRefusal(directory, "signature", "sample", """
                shared class Extra() {
                    shared String caption => "one";
                    shared String getCaption() => "two";
                }
                """, "Generated library signature collision: getCaption()", 3);
        assertLibraryRefusal(directory, "inherited", "sample", """
                shared class Extra() {
                    shared String getClass() => "invalid";
                }
                """, "Generated library signature collision: getClass()", 2);
        assertLibraryRefusal(directory, "name", "sample", "shared String yield = \"x\";",
                "Unsupported source-library export name: yield", 1);
        assertLibraryRefusal(directory, "java", "java.sample", "shared class Extra() {}",
                "Source libraries require an admitted named package", 1);
        if (System.getProperty("os.name").startsWith("Windows")) {
            var output = directory.resolve("case.jar");
            var result = CeylonJvmCompiler.compileLibrary(List.of(
                    new SourceUnit("First.ceylon", "aliases", "shared class First() {}"),
                    new SourceUnit("Second.ceylon", "aliaseS", "shared class Second() {}")),
                    new JvmLibraryCompileOptions(output));
            assertFalse(result.successful());
            assertTrue(result.diagnostics().stream().anyMatch(diagnostic ->
                    diagnostic.message().contains("Library package paths collide on Windows")), result.diagnostics()::toString);
            assertFalse(Files.exists(output));
        }
    }

    @Test void checkedSourceGraphRetainsRefinementsAndOperators(@TempDir Path directory) throws Exception {
        var export = directory.resolve("checked-formal-export");
        var classpath = LanguageLibraryBuilderTest.class.getClassLoader();
        try (var manifest = Objects.requireNonNull(classpath.getResourceAsStream("org/eclipse/ceylon/fenix/pinned-language-sources.tsv"))) {
            for (var row : new String(manifest.readAllBytes(), StandardCharsets.UTF_8).lines().skip(1).toList()) {
                var path = row.substring(0, row.indexOf('\t'));
                var fixture = path.startsWith("language/src/")
                        ? "org/eclipse/ceylon/fenix/bootstrap/" + path.substring("language/src/".length()) : "";
                var output = export.resolve(path);
                Files.createDirectories(output.getParent());
                var bootstrap = fixture.isEmpty() ? null : classpath.getResourceAsStream(fixture);
                try (var input = bootstrap != null ? bootstrap : classpath.getResourceAsStream("org/eclipse/ceylon/fenix/pinned-language/" + path)) {
                    Files.copy(Objects.requireNonNull(input, path), output);
                }
            }
        }
        var selection = VerifiedLanguageSourceSet.check(export);
        assertTrue(selection.successful());
        var graph = selection.graph();
        var sites = graph.unit("language/src/ceylon/language/Comparison.ceylon");
        assertEquals(3, sites.selectedRefinements().size());
        for (var refinement : sites.selectedRefinements()) {
            var shortcut = graph.site(refinement.syntax());
            assertTrue(graph.signature(shortcut).stream().anyMatch(edge -> edge.target() == refinement.inherited()));
        }
        var numericModel = graph.unit("language/src/ceylon/language/Number.ceylon").selectedDeclarations().getFirst().declaration();
        var parents = graph.signature(graph.site(numericModel)).stream().filter(edge -> edge.kind().name().equals("SATISFIES"))
                .map(edge -> edge.target().getName()).toList();
        assertTrue(parents.containsAll(List.of("Numeric", "Comparable")));
        var plus = graph.unit("language/src/ceylon/language/plus.ceylon").selectedDeclarations().getFirst().declaration();
        var expressions = graph.expressions(graph.site(plus));
        assertTrue(expressions.stream().anyMatch(edge -> edge.syntax() instanceof Tree.SumOp));
        assertTrue(expressions.stream().anyMatch(edge -> edge.kind().name().equals("METADATA")));
        assertTrue(expressions.stream().anyMatch(edge -> edge.kind().name().equals("LOCAL")));
    }

    private static void assertLibraryRefusal(Path directory, String key, String pkg, String source,
            String message, int expectedLine) throws Exception {
        var output = directory.resolve(key + ".jar");
        var result = CeylonJvmCompiler.compileLibrary(List.of(new SourceUnit(key + ".ceylon", pkg, source)),
                new JvmLibraryCompileOptions(output));
        assertFalse(result.successful());
        assertNull(result.mainClass());
        assertTrue(result.artifacts().isEmpty());
        assertTrue(result.diagnostics().stream().anyMatch(diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                && diagnostic.sourceName().equals(key + ".ceylon") && diagnostic.line() == expectedLine
                && diagnostic.column() > 0 && diagnostic.message().contains(message)), result.diagnostics()::toString);
        assertFalse(Files.exists(output));
    }
    @Test void rejectsVarianceConversionsWithoutJavaApplications(@TempDir Path directory) throws Exception {
        var common = """
                shared interface Named {}
                shared class Label() satisfies Named {}
                shared interface Source<out T> { shared formal T item; }
                shared class Feed(shared actual Label item) satisfies Source<Label> {}
                """;
        assertLibraryRefusal(directory, "variance-refinement", "sample", common + """
                shared interface Factory { shared formal Source<Named> source; }
                shared class Concrete(Label label) satisfies Factory {
                    shared actual Source<Label> source => Feed(label);
                }
                """, "Source library refinement requires a Java-compatible applied result", 7);
        assertLibraryRefusal(directory, "variance-argument", "sample", common + """
                shared class Target(Source<Named> input) {}
                shared class Caller() {
                    shared Target make(Source<Label> input) => Target(input);
                }
                """, "Source library argument requires a Java-compatible applied type", 7);
        assertLibraryRefusal(directory, "variance-result", "sample", common + """
                shared class Caller() {
                    shared Source<Named> widen(Source<Label> input) { return input; }
                }
                """, "Source library expression requires a Java-compatible applied type", 6);
        assertLibraryRefusal(directory, "variance-initializer", "sample", common + """
                shared Source<Named> cached = Feed(Label());
                """, "Source library expression requires a Java-compatible applied type", 5);
    }
    @Test void rejectsDependencyPackageCaptureAcrossGeneratedJavaUnits(@TempDir Path directory) throws Exception {
        var dep = Files.createDirectory(directory.resolve("dependency"));
        var java = Files.writeString(directory.resolve("alpha.java"), "public class alpha {}");
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "--release", "25", "-proc:none", "-d", dep.toString(), java.toString()));
        var source = List.of(new SourceUnit("Alpha.ceylon", "alpha", "shared class Label(shared String title) {}"),
                new SourceUnit("Beta.ceylon", "beta", """
                        import alpha { Label }
                        shared Label label = Label("x");
                        """));
        var output = directory.resolve("rejected.jar");
        var before = Files.readAllBytes(dep.resolve("alpha.class"));
        var error = assertThrows(DependencyInputException.class, () -> CeylonJvmCompiler.compileLibrary(source,
                new JvmLibraryCompileOptions(output, new JavaDependencyInputs(List.of(dep)))));
        assertTrue(error.getMessage().contains("canonical source library type reference"), error::toString);
        assertArrayEquals(before, Files.readAllBytes(dep.resolve("alpha.class")));
        assertFalse(Files.exists(output));
    }
    @Test void executesThePinnedNativeBodyFromTheBuiltArchive(@TempDir Path directory) throws Exception {
        var runtime = directory.resolve("native.jar");
        LanguageLibraryBuilder.build(runtime);
        try (var jar = new JarFile(runtime.toFile());
             var loader = new URLClassLoader(new URL[] {runtime.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
            var owner = loader.loadClass("ceylon.language.className_");
            assertEquals(runtime.toRealPath(), Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath());
            var className = owner.getMethod("className", Object.class);
            assertEquals("ceylon.language.null_", className.invoke(null, new Object[] {null}));
            assertEquals("java.lang.String", className.invoke(null, "sample"));
            try (var input = jar.getInputStream(jar.getJarEntry("META-INF/ceylon-fenix/library-sources.tsv"))) {
                assertTrue(new String(input.readAllBytes(), StandardCharsets.UTF_8).contains(
                        "01ecff360f33224864e52d170a169defe3f4e4d45083f6f3646da7d07830c25f\tlanguage/runtime/ceylon/language/className_.java"));
            }
        }
    }
    @Test void rejectsModifiedNativeBindingsBeforeEmission(@TempDir Path directory) throws Exception {
        var runtime = directory.resolve("native.jar");
        LanguageLibraryBuilder.build(runtime);
        var owner = "ceylon/language/className_.class";
        var extra = "ceylon/language/classNamo_.class";
        var provenance = "META-INF/ceylon-fenix/library-sources.tsv";
        var metadata = "org/eclipse/ceylon/compiler/java/metadata/Name.class";
        var dependency = directory.resolve("dependency");
        try (var jar = new JarFile(runtime.toFile())) {
            for (var entry : List.of(owner, provenance)) {
                try (var input = jar.getInputStream(jar.getJarEntry(entry))) {
                    var bytes = input.readAllBytes();
                    bytes[bytes.length - 1] ^= 1;
                    rewriteRuntime(jar, directory.resolve(Path.of(entry).getFileName() + ".jar"), entry, bytes);
                }
            }
            rewriteRuntime(jar, directory.resolve("missing.jar"), owner, null);
            try (var input = jar.getInputStream(jar.getJarEntry(owner))) {
                rewriteRuntime(jar, directory.resolve("extra.jar"), extra, input.readAllBytes());
            }
            Files.createDirectories(dependency.resolve(metadata).getParent());
            try (var input = jar.getInputStream(jar.getJarEntry(metadata))) {
                Files.copy(input, dependency.resolve(metadata));
            }
        }
        var zip = Files.readString(directory.resolve("extra.jar"), StandardCharsets.ISO_8859_1);
        assertEquals(extra.length(), owner.length());
        Files.writeString(directory.resolve("duplicate.jar"), zip.replace(extra, owner), StandardCharsets.ISO_8859_1);
        var sources = List.of(new SourceUnit("run.ceylon", "app", "shared void run() {}"));
        for (var probe : Map.of(
                "className_.class.jar", "entry fingerprint mismatch: " + owner,
                "library-sources.tsv.jar", "entry fingerprint mismatch: " + provenance,
                "missing.jar", "missing entries [" + owner + "]",
                "extra.jar", "unexpected entry " + extra,
                "duplicate.jar", "duplicate ZIP entry " + owner).entrySet()) {
            assertRejectedRuntime(sources, directory.resolve(probe.getKey()),
                    directory.resolve("unpublished-" + probe.getKey()), List.of(), probe.getValue());
        }
        assertRejectedRuntime(sources, runtime, directory.resolve("unpublished-collision"), List.of(dependency),
                "Name collides with language runtime binary");
    }

    private static void assertRejectedRuntime(List<SourceUnit> sources, Path runtime, Path output,
            List<Path> dependencies, String expected) {
        var options = new JvmCompileOptions(new EntryPoint("app", "run"), output, new JavaDependencyInputs(dependencies), runtime);
        var failure = assertThrows(DependencyInputException.class,
                () -> CeylonJvmCompiler.compile(sources, options, app -> fail("Invalid runtime reached emission"),
                        stage -> fail("Invalid runtime reached publication")));
        assertTrue(failure.getMessage().contains(expected), failure::getMessage);
        assertFalse(Files.exists(output));
    }

    private static void rewriteRuntime(JarFile input, Path output, String replaced, byte[] replacement) throws IOException {
        try (var jar = new JarOutputStream(Files.newOutputStream(output))) {
            for (var entry : input.stream().toList()) {
                if (entry.getName().equals(replaced)) continue;
                jar.putNextEntry(new JarEntry(entry.getName()));
                try (var bytes = input.getInputStream(entry)) { bytes.transferTo(jar); }
                jar.closeEntry();
            }
            if (replacement != null) {
                jar.putNextEntry(new JarEntry(replaced));
                jar.write(replacement);
                jar.closeEntry();
            }
        }
    }
}
