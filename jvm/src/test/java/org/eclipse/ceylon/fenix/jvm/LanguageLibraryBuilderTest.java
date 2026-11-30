package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.net.URL;
import java.net.URLClassLoader;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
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
        var existing = Files.writeString(directory.resolve("rethrow_.java"),
                "package ceylon.language.impl; class rethrow_ {}");
        var occupied = CheckedEmissionRuntimeProduct.stagedOwners(List.of(existing));
        var collision = assertThrows(IllegalStateException.class,
                () -> CheckedEmissionRuntimeProduct.claimOwner(occupied, "ceylon.language.impl.rethrow_"));
        assertEquals("Checked JVM owner path collides: ceylon.language.impl.rethrow_", collision.getMessage());

        var carrier = Files.writeString(directory.resolve("Carrier.java"), """
                package ceylon.language.impl;
                final class Other {}
                final class Rethrow_ {}
                final class Container {
                    static class $Holder { interface Member {} }
                }
                """);
        var declared = CheckedEmissionRuntimeProduct.stagedOwners(List.of(carrier));
        for (var binary : List.of("rethrow_", "Container$$holder", "Container$$Holder$Member")) {
            var owner = "ceylon.language.impl." + binary;
            var rejected = assertThrows(IllegalStateException.class,
                    () -> CheckedEmissionRuntimeProduct.claimOwner(declared, owner));
            assertEquals("Checked JVM owner path collides: " + owner, rejected.getMessage());
        }
        assertDoesNotThrow(() -> CheckedEmissionRuntimeProduct.claimOwner(declared, "ceylon.language.impl.Carrier"));
        var duplicate = Files.writeString(directory.resolve("Duplicate.java"),
                "package ceylon.language.impl; class Container$$holder {}");
        assertThrows(IllegalStateException.class, () -> CheckedEmissionRuntimeProduct.stagedOwners(List.of(carrier, duplicate)));
        var getter = directory.resolve("Getter.java");
        try (var source = LanguageLibraryBuilder.resource(NativeSourceInventory.DIRECTORY + "org/eclipse/ceylon/compiler/java/language/Getter.java")) {
            Files.copy(source, getter);
        }
        var alias = Files.writeString(directory.resolve("DuplicateGetter.java"),
                "package org.eclipse.ceylon.compiler.java.language; interface getter {}");
        var nativeCollision = assertThrows(IllegalStateException.class,
                () -> CheckedEmissionRuntimeProduct.stagedOwners(List.of(getter, alias)));
        assertEquals("Checked JVM owner path collides: org.eclipse.ceylon.compiler.java.language.getter", nativeCollision.getMessage());
        assertCheckedFormalCollision(Files.writeString(directory.resolve("Unrelated.java"),
                "package sample; class Unrelated {}"));
        assertFalse(Files.exists(directory.resolve("selected-product")));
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

    private static void assertCheckedFormalCollision(Path staged) throws IOException {
        var export = staged.resolveSibling("checked-formal-export");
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
        assertCheckedOwnerAllocation(selection, staged);
        var refinement = CheckedEmissionRuntimeProduct.arrayRefinement(selection);
        var source = "language/src/ceylon/language/meta/model/Gettable.ceylon";
        var unit = SelectedArrayRuntimeProduct.unit(selection, source);
        var name = unit.selectedDeclarations().stream().map(site -> site.declaration().getDeclarationModel())
                .filter(declaration -> declaration.getName().equals("setIfAssignable")).findFirst().orElseThrow();
        // Both formals erase to Object even though one input is an owner variable and the other is Anything.
        name.setName("set");
        var before = Files.readAllBytes(staged);
        var rejected = assertThrows(IllegalStateException.class, () -> CheckedEmissionRuntimeProduct.emit(
                selection, List.of(staged), refinement, "language/runtime/ceylon/language/Array.java"));
        assertTrue(rejected.getMessage().contains("JVM signature collision ceylon.language.meta.model.Gettable#set(Ljava/lang/Object;)"),
                rejected::getMessage);
        name.setName("setIfAssignable");
        var annotated = SelectedArrayRuntimeProduct.unit(selection, "language/src/ceylon/language/Annotated.ceylon");
        var formal = annotated.selectedDeclarations().stream().map(VerifiedLanguageSourceSet.SelectedDeclaration::declaration)
                .filter(Tree.MethodDeclaration.class::isInstance).map(Tree.MethodDeclaration.class::cast).findFirst().orElseThrow();
        var variable = formal.getDeclarationModel().getTypeParameters().getFirst();
        var originalBound = variable.getSatisfiedTypes();
        variable.setSatisfiedTypes(List.of(formal.getUnit().getObjectType()));
        var badBound = assertThrows(IllegalStateException.class, () -> CheckedEmissionRuntimeProduct.emit(
                selection, List.of(staged), refinement, "language/runtime/ceylon/language/Array.java"));
        assertTrue(badBound.getMessage().endsWith("checked syntax and declaration bound"), badBound::getMessage);
        variable.setSatisfiedTypes(originalBound);
        var stream = SelectedArrayRuntimeProduct.unit(selection, "language/src/ceylon/language/any.ceylon");
        var checked = (Tree.MethodDefinition) stream.selectedDeclarations().getFirst().declaration();
        var loop = (Tree.ForStatement) checked.getBlock().getStatements().getFirst();
        var iterator = (Tree.ValueIterator) loop.getForClause().getForIterator();
        var input = (Tree.BaseMemberExpression) iterator.getSpecifierExpression().getExpression().getTerm();
        input.setDeclaration(input.getUnit().getFalseValueDeclaration());
        var badStream = assertThrows(IllegalStateException.class, () -> CheckedEmissionRuntimeProduct.emit(
                selection, List.of(staged), refinement, "language/runtime/ceylon/language/Array.java"));
        assertTrue(badStream.getMessage().endsWith("expected the checked stream input and immutable Boolean loop variable"),
                badStream::getMessage);
        assertArrayEquals(before, Files.readAllBytes(staged));
    }

    private static void assertCheckedOwnerAllocation(VerifiedLanguageSourceSet.Result selection, Path staged) throws IOException {
        var graph = selection.graph();
        var order = org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedOrderingRuntime.from(selection);
        var numeric = CheckedNumericRuntimeProduct.units(selection);
        var allocation = new CheckedRuntimeAllocation(selection, order, numeric, Set.of());
        var sites = graph.unit("language/src/ceylon/language/Comparison.ceylon");
        assertEquals(3, sites.selectedRefinements().size());
        for (var refinement : sites.selectedRefinements()) {
            var shortcut = graph.site(refinement.syntax());
            assertTrue(graph.signature(shortcut).stream().anyMatch(edge -> edge.target() == refinement.inherited()));
            assertTrue(allocation.slot(shortcut.syntax()).owner().endsWith(refinement.owner().getName() + "_"));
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
        var missing = assertThrows(IllegalStateException.class, () -> new CheckedRuntimeAllocation(selection, order,
                numeric.stream().filter(unit -> !unit.unit().sourceName().endsWith("/Summable.ceylon")).toList(), Set.of()));
        assertTrue(missing.getMessage().contains("/plus.ceylon:") && missing.getMessage().contains("missing checked holder provider"),
                missing::getMessage);
        var collision = assertThrows(IllegalStateException.class, () -> new CheckedRuntimeAllocation(selection, order,
                numeric, Set.of("ceylon/language/Equal_$$Holder.java")));
        assertTrue(collision.getMessage().contains("ceylon.language.equal_$$holder"), collision::getMessage);

        var dir = Files.createDirectories(staged.resolveSibling("derived-graph-claim"));
        var primary = Files.writeString(dir.resolve("equal_.java"), """
                package ceylon.language;
                class equal_ { private static class $holder {} }
                """);
        var secondary = Files.writeString(dir.resolve("Carrier.java"), """
                package ceylon.language;
                class Carrier {}
                class Equal_$$Holder {}
                """);
        var hosted = assertThrows(IllegalStateException.class, () -> allocation.verifyStaged(dir, List.of(primary, secondary)));
        assertTrue(hosted.getMessage().contains("ceylon.language.Equal_$$Holder"), hosted::getMessage);
        var emitted = new TreeMap<String, String>();
        var diagnostics = new ArrayList<Diagnostic>();
        CheckedOrderingRuntimeProduct.emit(order, allocation, emitted, diagnostics);
        CheckedNumericRuntimeProduct.emit(selection, order, allocation, emitted, diagnostics);
        assertTrue(diagnostics.isEmpty(), diagnostics::toString);
        var generatedRoot = staged.resolveSibling("allocated-sources");
        var generatedPaths = new ArrayList<Path>();
        for (var entry : emitted.entrySet()) {
            var path = generatedRoot.resolve(entry.getKey());
            Files.createDirectories(path.getParent());
            generatedPaths.add(Files.writeString(path, entry.getValue()));
        }
        var separate = Files.writeString(generatedRoot.resolve("Separate.java"), """
                package ceylon.language;
                final class Separate { private static final class ItsOwnMember {} }
                """);
        generatedPaths.add(separate);
        assertDoesNotThrow(() -> allocation.verifyStaged(generatedRoot, generatedPaths));
        var comparable = generatedRoot.resolve("ceylon/language/Comparable.java");
        var legitimate = Files.readString(comparable);
        var namedMember = legitimate.substring(0, legitimate.lastIndexOf('}')) + "    final class Unassigned {}\n}\n";
        for (var contaminant : List.of(namedMember, legitimate + "final class Extra {}\n")) {
            Files.writeString(comparable, contaminant);
            var unassigned = assertThrows(IOException.class, () -> allocation.verifyStaged(generatedRoot, generatedPaths));
            assertTrue(unassigned.getMessage().contains("unassigned checked JVM owner ceylon.language."
                    + (contaminant == namedMember ? "Comparable$Unassigned" : "Extra")), unassigned::getMessage);
        }
        Files.writeString(comparable, legitimate);
        assertCompanionDispatchRoutes(staged.resolveSibling("companion-dispatch"));
        var binary = graph.unit("language/src/ceylon/language/Binary.ceylon");
        var shift = binary.selectedDeclarations().stream().map(site -> site.declaration().getDeclarationModel())
                .filter(declaration -> declaration.getName().equals("rightLogicalShift")).findFirst().orElseThrow();
        shift.setName("leftLogicalShift");
        try {
            var erased = assertThrows(IllegalStateException.class,
                    () -> new CheckedRuntimeAllocation(selection, order, numeric, Set.of()));
            assertTrue(erased.getMessage().contains("competing checked erased slot") && erased.getMessage().contains("leftLogicalShift"),
                    erased::getMessage);
        } finally {
            shift.setName("rightLogicalShift");
        }
        assertFalse(Files.exists(staged.resolveSibling("selected-product")));
    }

    private static void assertCompanionDispatchRoutes(Path root) throws IOException {
        Files.createDirectories(root);
        var source = Files.writeString(root.resolve("Routes.java"), """
                interface Face {
                    default Object reduce() { return "stable default"; }
                }
                final class Stable implements Face {
                    @Override public Object reduce() { return "other receiver"; }
                }
                final class Separate {
                    static Object entry(Face current) { return helper(current, new Stable()); }
                    static Object helper(Face current, Face other) { return other.reduce(); }
                }
                final class NonVirtual implements Face {
                    Object entry() { return Face.super.reduce(); }
                }
                interface ReenteringDefault extends Face {
                    @Override default Object reduce() { return ((Face) this).reduce(); }
                }
                final class CycleAfterSpecial implements ReenteringDefault {
                    Object entry() { return ReenteringDefault.super.reduce(); }
                }
                final class InstanceRelay implements Face {
                    @Override public Object reduce() { return entry(this); }
                    static Object entry(Face current) { return new InstanceRelay().delegate(current); }
                    private Object delegate(Face current) { return current.reduce(); }
                }
                final class StaticRelay implements Face {
                    @Override public Object reduce() { return entry(this); }
                    static Object entry(Face current) { return delegate(current); }
                    private static Object delegate(Face current) { return current.reduce(); }
                }
                class OrdinaryRelay {
                    public Object delegate(Face current) { return current.reduce(); }
                }
                final class FreshOrdinary implements Face {
                    @Override public Object reduce() { return entry(this); }
                    static Object entry(Face current) { return new OrdinaryRelay().delegate(current); }
                }
                final class FreshOrdinarySafe {
                    static Object entry(Face current) { return forward(new OrdinaryRelay(), new Stable()); }
                    private static Object forward(OrdinaryRelay relay, Face other) { return relay.delegate(other); }
                }
                interface BaseDefaultRelay {
                    default Object delegate(Face current) { return "base"; }
                }
                interface MoreSpecificDefaultRelay extends BaseDefaultRelay {
                    @Override default Object delegate(Face current) { return current.reduce(); }
                }
                class FreshInheritedRelay implements BaseDefaultRelay, MoreSpecificDefaultRelay {}
                final class SpecificDefaultRelay implements Face {
                    @Override public Object reduce() { return entry(this); }
                    static Object entry(Face current) { return new FreshInheritedRelay().delegate(current); }
                }
                final class SpecificDefaultSafe {
                    static Object entry(Face current) { return new FreshInheritedRelay().delegate(new Stable()); }
                }
                final class ExactBodyCycle implements Face {
                    @Override public Object reduce() { return actualBody(this); }
                    private static Object actualBody(ExactBodyCycle current) { return current.reduce(); }
                    static Object entry(Face current) { return actualBody((ExactBodyCycle) current); }
                }
                final class ReceiverOperands {
                    static Object original(Face current, Face other, boolean left) {
                        if (left) return current.reduce();
                        return current.reduce();
                    }
                    static Object substituted(Face current, Face other, boolean left) {
                        if (left) return current.reduce();
                        return other.reduce();
                    }
                    static Object ownFallback(Face current, Face other) {
                        if (current instanceof Stable) return "stable";
                        return current.reduce();
                    }
                    static Object foreignFallback(Face current, Face other) {
                        if (current instanceof Stable) return "stable";
                        return other.reduce();
                    }
                }
                final class Ambiguous {
                    static Object entry(Face current, boolean same) { return (same ? current : new Stable()).reduce(); }
                }
                """);
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "-d", root.toString(), source.toString()));
        for (var owner : List.of("Separate", "FreshOrdinarySafe", "SpecificDefaultSafe"))
            assertDoesNotThrow(() -> verifyCompanionRoute(root, owner, "(LFace;)"));
        assertDoesNotThrow(() -> verifyCompanionRoute(root, "NonVirtual", "()"));
        for (var owner : List.of("InstanceRelay", "StaticRelay")) {
            var cycle = assertThrows(IOException.class, () -> verifyCompanionRoute(root, owner, "(LFace;)"));
            assertTrue(cycle.getMessage().contains(owner + ".delegate through Face.reduce"), cycle::getMessage);
        }
        var fresh = assertThrows(IOException.class, () -> verifyCompanionRoute(root, "FreshOrdinary", "(LFace;)"));
        assertTrue(fresh.getMessage().contains("OrdinaryRelay.delegate through Face.reduce"), fresh::getMessage);
        var mostSpecific = assertThrows(IOException.class, () -> verifyCompanionRoute(root, "SpecificDefaultRelay", "(LFace;)"));
        assertTrue(mostSpecific.getMessage().contains("MoreSpecificDefaultRelay.delegate through Face.reduce"), mostSpecific::getMessage);
        var exactBody = assertThrows(IOException.class, () -> verifyCompanionRoute(root, "ExactBodyCycle", "(LFace;)"));
        assertTrue(exactBody.getMessage().contains("ExactBodyCycle.actualBody through ExactBodyCycle.reduce"), exactBody::getMessage);
        var cycle = assertThrows(IOException.class, () -> verifyCompanionRoute(root, "CycleAfterSpecial", "()"));
        assertTrue(cycle.getMessage().contains("ReenteringDefault.reduce through Face.reduce"), cycle::getMessage);
        var ambiguous = assertThrows(IOException.class, () -> verifyCompanionRoute(root, "Ambiguous", "(LFace;Z)"));
        assertTrue(ambiguous.getMessage().contains("Unproven Iterable companion receiver"), ambiguous::getMessage);
        var original = new CheckedOrderingRuntimeProduct.Slot("ReceiverOperands", "original", "(LFace;LFace;Z)Ljava/lang/Object;");
        var substituted = new CheckedOrderingRuntimeProduct.Slot("ReceiverOperands", "substituted", original.descriptor());
        var virtual = new CheckedOrderingRuntimeProduct.Slot("Face", "reduce", "()Ljava/lang/Object;");
        var models = new java.util.HashMap<String, ClassModel>();
        CompanionDispatchProof.verifyReceiverOperands(root, models, original, virtual, Opcode.INVOKEINTERFACE, 0, 2);
        var wrong = assertThrows(IOException.class, () -> CompanionDispatchProof.verifyReceiverOperands(
                root, models, substituted, virtual, Opcode.INVOKEINTERFACE, 0, 2));
        assertTrue(wrong.getMessage().contains("Unproven companion dispatch receiver"), wrong::getMessage);
        var approved = new CheckedOrderingRuntimeProduct.Slot("ReceiverOperands", "ownFallback", "(LFace;LFace;)Ljava/lang/Object;");
        var rejected = new CheckedOrderingRuntimeProduct.Slot("ReceiverOperands", "foreignFallback", approved.descriptor());
        var condition = List.of("load 0", "INSTANCEOF Stable", "IFEQ");
        var fallback = List.of("load 0", "INVOKEINTERFACE Face.reduce()Ljava/lang/Object;", "ARETURN");
        CompanionDispatchProof.verifyBranchTail(root, models, approved, condition, fallback);
        var wrongFallback = assertThrows(IOException.class, () -> CompanionDispatchProof.verifyBranchTail(
                root, models, rejected, condition, fallback));
        assertTrue(wrongFallback.getMessage().contains("Unproven companion branch receiver"), wrongFallback::getMessage);
    }

    private static void verifyCompanionRoute(Path root, String owner, String arguments) throws IOException {
        var erasedResult = "Ljava/lang/Object;";
        IterableCompanionProduct.verifyBodyEntry(root, new java.util.HashMap<>(),
                new CheckedOrderingRuntimeProduct.Slot(owner, "entry", arguments + erasedResult), "reduce",
                "()" + erasedResult, "()" + erasedResult);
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
    @Test void rejectsUnverifiedComparisonRuntimeBeforeEmission(@TempDir Path directory) throws Exception {
        var runtime = directory.resolve("comparison.jar");
        LanguageLibraryBuilder.buildWithBoxedComparison(runtime);
        var owner = "ceylon/language/smaller_.class";
        var holder = "ceylon/language/smaller_$$holder.class";
        var provenance = "META-INF/ceylon-fenix/library-sources.tsv";
        var inventory = "META-INF/ceylon-fenix/library-entries.tsv";
        var extra = "ceylon/language/unknown_.class";
        try (var input = new JarFile(runtime.toFile())) {
            for (var name : List.of(owner, provenance, inventory)) {
                byte[] changed;
                try (var bytes = input.getInputStream(input.getJarEntry(name))) { changed = bytes.readAllBytes(); }
                changed[changed.length - 1] ^= 1;
                rewriteRuntime(input, directory.resolve(name.substring(name.lastIndexOf('/') + 1) + ".jar"), name, changed);
            }
            rewriteRuntime(input, directory.resolve("missing.jar"), holder, null);
            try (var bytes = input.getInputStream(input.getJarEntry(owner))) {
                rewriteRuntime(input, directory.resolve("extra.jar"), extra, bytes.readAllBytes());
            }
        }
        // Rename an equally sized extra path in the local and central ZIP headers.
        var raw = Files.readString(directory.resolve("extra.jar"), StandardCharsets.ISO_8859_1);
        assertEquals(extra.length(), owner.length());
        Files.writeString(directory.resolve("duplicate.jar"), raw.replace(extra, owner), StandardCharsets.ISO_8859_1);
        var dependency = directory.resolve("collision");
        var binary = "org/eclipse/ceylon/fenix/runtime/NumericValue.class";
        Files.createDirectories(dependency.resolve(binary).getParent());
        try (var jar = new JarFile(runtime.toFile()); var input = jar.getInputStream(jar.getJarEntry(binary))) {
            Files.copy(input, dependency.resolve(binary));
        }
        var rejected = Map.of(
                "smaller_.class.jar", "entry fingerprint mismatch: " + owner,
                "library-sources.tsv.jar", "entry fingerprint mismatch: " + provenance,
                "library-entries.tsv.jar", "entry fingerprint mismatch: " + inventory,
                "missing.jar", "missing entries [" + holder + "]",
                "extra.jar", "unexpected entry " + extra,
                "duplicate.jar", "duplicate ZIP entry " + owner,
                "comparison.jar", "NumericValue collides with language runtime binary");
        var sources = List.of(new SourceUnit("run.ceylon", "app", "shared void run() {}"));
        for (var probe : rejected.entrySet()) {
            var output = directory.resolve("unpublished-" + probe.getKey());
            var dependencies = probe.getKey().equals("comparison.jar") ? List.of(dependency) : List.<Path>of();
            assertRejectedRuntime(sources, directory.resolve(probe.getKey()), output, dependencies, probe.getValue());
        }
    }

    @Test void rejectsUnverifiedOrderingRuntimeBeforeEmission(@TempDir Path directory) throws Exception {
        var runtime = directory.resolve("ordering.jar");
        LanguageLibraryBuilder.buildWithBoxedOrdering(runtime);
        var comparable = "ceylon/language/Comparable.class";
        var smallest = "ceylon/language/smallest_.class";
        var largest = "ceylon/language/largest_.class";
        var extra = "ceylon/language/Comparablo.class";
        var provenance = "META-INF/ceylon-fenix/library-sources.tsv";
        var inventory = "META-INF/ceylon-fenix/library-entries.tsv";
        var omissions = "META-INF/ceylon-fenix/library-omissions.tsv";
        var metadata = "org/eclipse/ceylon/compiler/java/metadata/Name.class";
        var dependency = directory.resolve("metadata-collision");
        var reserved = directory.resolve("reserved-owner");
        try (var input = new JarFile(runtime.toFile())) {
            for (var name : List.of(comparable, largest, provenance, inventory, omissions)) {
                byte[] changed;
                try (var bytes = input.getInputStream(input.getJarEntry(name))) { changed = bytes.readAllBytes(); }
                changed[changed.length - 1] ^= 1;
                rewriteRuntime(input, directory.resolve(name.substring(name.lastIndexOf('/') + 1) + ".jar"), name, changed);
            }
            rewriteRuntime(input, directory.resolve("missing.jar"), smallest, null);
            try (var bytes = input.getInputStream(input.getJarEntry(comparable))) {
                rewriteRuntime(input, directory.resolve("extra.jar"), extra, bytes.readAllBytes());
            }
            for (var entry : Map.of(dependency, metadata, reserved, comparable).entrySet()) {
                var path = entry.getKey().resolve(entry.getValue());
                Files.createDirectories(path.getParent());
                try (var bytes = input.getInputStream(input.getJarEntry(entry.getValue()))) { Files.copy(bytes, path); }
            }
        }
        assertEquals(extra.length(), comparable.length());
        var raw = Files.readString(directory.resolve("extra.jar"), StandardCharsets.ISO_8859_1);
        Files.writeString(directory.resolve("duplicate.jar"), raw.replace(extra, comparable), StandardCharsets.ISO_8859_1);
        var rejected = Map.of(
                "Comparable.class.jar", "entry fingerprint mismatch: " + comparable,
                "largest_.class.jar", "entry fingerprint mismatch: " + largest,
                "library-sources.tsv.jar", "entry fingerprint mismatch: " + provenance,
                "library-entries.tsv.jar", "entry fingerprint mismatch: " + inventory,
                "library-omissions.tsv.jar", "entry fingerprint mismatch: " + omissions,
                "missing.jar", "missing entries [" + smallest + "]",
                "extra.jar", "unexpected entry " + extra,
                "duplicate.jar", "duplicate ZIP entry " + comparable);
        var sources = List.of(new SourceUnit("run.ceylon", "app", "shared void run() {}"));
        for (var probe : rejected.entrySet())
            assertRejectedRuntime(sources, directory.resolve(probe.getKey()),
                    directory.resolve("unpublished-" + probe.getKey()), List.of(), probe.getValue());
        assertRejectedRuntime(sources, runtime, directory.resolve("unpublished-collision"), List.of(dependency),
                "Name collides with language runtime binary");
        assertRejectedRuntime(sources, runtime, directory.resolve("unpublished-reserved"), List.of(reserved),
                "Reserved binary package: ceylon.language");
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
