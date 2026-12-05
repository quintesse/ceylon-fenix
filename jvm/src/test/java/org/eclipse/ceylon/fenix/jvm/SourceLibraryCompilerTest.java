package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.Objects;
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

class SourceLibraryCompilerTest {
    @Test void callableDeclarationMetadataSurvivesJavaSourceCompilation(@TempDir Path directory) throws Exception {
        var output = directory.resolve("callable-metadata.jar");
        var result = CeylonJvmCompiler.compileLibrary(List.of(new SourceUnit("callable.ceylon", "callablemeta", """
                shared class Maker(shared Integer base) {
                    shared String(Integer) annotated() => (Integer n) => (base+n).string;
                    shared String(Integer)(Integer)(Integer) nested() =>
                        (Integer a) => (Integer b) => (Integer c) => (base+a+b+c).string;
                    shared String localCapture() {
                        variable String text = "";
                        void append(Integer n) { text += n.string; }
                        {1,2}.each((Integer n) => append(n));
                        return text;
                    }
                }
                """)), RuntimeTestInputs.libraryOptions(output));
        assertTrue(result.successful(), result.diagnostics().toString());
        try (var loader = RuntimeTestInputs.loader(output)) {
            var maker = loader.loadClass("callablemeta.Maker");
            var callable = maker.getMethod("annotated").invoke(maker.getConstructor(long.class).newInstance(3L));
            var annotations = java.util.Arrays.stream(callable.getClass().getDeclaredAnnotations())
                    .map(a -> a.annotationType().getName()).collect(java.util.stream.Collectors.toSet());
            for (var annotation : List.of("Method", "Name", "LocalDeclaration"))
                assertTrue(annotations.contains("org.eclipse.ceylon.compiler.java.metadata." + annotation), annotations.toString());
            var integer = loader.loadClass("ceylon.language.Integer").getMethod("instance", long.class).invoke(null, 4L);
            var call = callable.getClass().getMethod("$call$", Object.class);
            call.setAccessible(true);
            assertEquals("7", call.invoke(callable, integer).toString());
            Object nested=maker.getMethod("nested").invoke(maker.getConstructor(long.class).newInstance(3L));
            for(int i=0;i<3;i++) {
                var next=nested.getClass().getMethod("$call$",Object.class);next.setAccessible(true);
                nested=next.invoke(nested,integer);
            }
            assertEquals("15",nested.toString());
            assertEquals("12",maker.getMethod("localCapture").invoke(maker.getConstructor(long.class).newInstance(3L)));
        }
    }
    @Test void bottomRefinementReturnsPreserveCeylonBehavior(@TempDir Path directory) throws Exception {
        var output = directory.resolve("bottom.jar");
        var result = CeylonJvmCompiler.compileLibrary(List.of(new SourceUnit("bottom.ceylon", "bottom", """
                shared interface Vacant satisfies Iterable<Nothing> {
                    shared actual formal Empty collect<Result>(Result collecting(Nothing element));
                }
                shared class VacantImpl() satisfies Vacant {
                    shared actual Iterator<Nothing> iterator() => [].iterator();
                    shared actual Empty collect<Result>(Result collecting(Nothing element)) => [];
                }
                shared Boolean observe() => VacantImpl().collect((Nothing n) => n).empty;
                """)), RuntimeTestInputs.libraryOptions(output));
        assertTrue(result.successful(), result.diagnostics().toString());
        try (var loader = RuntimeTestInputs.loader(output)) {
            assertEquals(true, loader.loadClass("bottom.observe_").getMethod("observe").invoke(null));
        }
    }

    @Test void inheritedGenericMethodDoesNotCaptureEnclosingTypeParameter(@TempDir Path directory) throws Exception {
        var output = directory.resolve("capture.jar");
        var result = CeylonJvmCompiler.compileLibrary(List.of(new SourceUnit("capture.ceylon", "capture", """
                shared class Container<Result>(shared Result item) satisfies Iterable<Result> {
                    shared actual Iterator<Result> iterator() => [item].iterator();
                }
                shared String observe() => Container(1).tabulate((Integer elem) => elem.string)[1] else "missing";
                """)), RuntimeTestInputs.libraryOptions(output));
        assertTrue(result.successful(), result.diagnostics().toString());
        try (var loader = RuntimeTestInputs.loader(output)) {
            assertEquals("1", loader.loadClass("capture.observe_").getMethod("observe").invoke(null));
        }
    }

    @Test void preservesUsefulGenericParentWhenCovariantAncestryRepeats(@TempDir Path directory) throws Exception {
        var output = directory.resolve("generic.jar");
        var result = CeylonJvmCompiler.compileLibrary(List.of(new SourceUnit("generic.ceylon", "generic", """
                shared interface Parent<out Item> { shared formal Item item; }
                shared interface Composite<out Item> satisfies Parent<Item> { shared formal Integer size; }
                shared class Both() satisfies Composite<String> & Parent<Object> {
                    shared actual String item = "kept";
                    shared actual Integer size = 1;
                }
                shared interface Range<out Item, out Self> given Self satisfies Range<Item,Self> {
                    shared formal Item rangeItem;
                    shared formal Self tail;
                }
                shared interface Items<out Item> satisfies Range<Item,Items<Item>> {}
                shared class Strings() satisfies Items<String> {
                    shared actual String rangeItem = "bound";
                    shared actual Strings tail => this;
                }
                """)), RuntimeTestInputs.libraryOptions(output));
        assertTrue(result.successful(), result.diagnostics().toString());
        var observer = directory.resolve("Observer.java");
        Files.writeString(observer, """
                public class Observer {
                    static ceylon.language.String bound(generic.Range<ceylon.language.String, ?> range) {
                        return range.getTail().getRangeItem();
                    }
                    public static String observe() {
                        generic.Composite<ceylon.language.String> composite = new generic.Both();
                        generic.Parent<ceylon.language.String> parent = composite;
                        generic.Items<ceylon.language.String> items = new generic.Strings();
                        generic.Range<ceylon.language.String, ? extends generic.Items<? extends ceylon.language.String>> range = items;
                        return parent.getItem().toString() + composite.getSize() + bound(range);
                    }
                }
                """);
        var errors = new java.io.ByteArrayOutputStream();
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, errors,
                "--release", "25", "-proc:none", "-Xlint:unchecked", "-Werror", "-classpath",
                RuntimeTestInputs.classPath(output.toString()), "-d", directory.toString(), observer.toString()), errors.toString());
        try (var loader = RuntimeTestInputs.loader(directory, output)) {
            assertEquals("kept1bound", loader.loadClass("Observer").getMethod("observe").invoke(null));
        }
    }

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
                """)), RuntimeTestInputs.libraryOptions(output));
        assertTrue(result.successful(), result.diagnostics().toString());
        assertNull(result.mainClass());
        assertEquals(List.of(output), result.artifacts());
        try (var loader = RuntimeTestInputs.loader(output)) {
            var detail = loader.loadClass("alternate.Detail");
            assertFalse(java.lang.reflect.Modifier.isPublic(detail.getModifiers()));
            var ready = loader.loadClass("alternate.ready_").getMethod("get_");
            var first = ready.invoke(null);
            assertSame(first, ready.invoke(null));
            assertEquals("different body", first.getClass().getMethod("getText").invoke(first));
            assertEquals("explicit method", first.getClass().getMethod("$getCaptured").invoke(first));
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
            RuntimeTestInputs.assertLanguageOrigin(cycle.getClass());
            assertSame(cycle, assertThrows(InvocationTargetException.class, () -> cycles.invoke(null)).getCause());
            assertSame(cycle, assertThrows(InvocationTargetException.class, () -> loop.invoke(null)).getCause());
            assertSame(first, ready.invoke(null));
        }
    }

    @Test void checkedSourceGraphRetainsRefinementsAndOperators(@TempDir Path directory) throws Exception {
        var export = directory.resolve("checked-formal-export");
        var classpath = SourceLibraryCompilerTest.class.getClassLoader();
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
                RuntimeTestInputs.libraryOptions(output));
        assertFalse(result.successful());
        assertNull(result.mainClass());
        assertTrue(result.artifacts().isEmpty());
        assertTrue(result.diagnostics().stream().anyMatch(diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED
                && diagnostic.sourceName().equals(key + ".ceylon") && diagnostic.line() == expectedLine
                && diagnostic.column() > 0 && diagnostic.message().contains(message)), result.diagnostics()::toString);
        assertFalse(Files.exists(output));
    }

}
