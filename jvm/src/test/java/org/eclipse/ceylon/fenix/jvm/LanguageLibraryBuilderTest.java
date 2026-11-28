package org.eclipse.ceylon.fenix.jvm;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.classfile.ClassModel;
import java.lang.classfile.Opcode;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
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
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedComparableUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedComparisonUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageFunction;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSlice;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedJvmLeaves;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNominalRuntime;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNullRuntime;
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
        assertEquals(223, selection.units().size());
        assertEquals(2198, graph.sites().stream().filter(site -> site.branch() != null).count());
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
        assertMixedSourceAllocation(allocation, generatedRoot, generatedPaths);
        assertCompanionDispatchRoutes(staged.resolveSibling("companion-dispatch"));
        assertFinalizedNativeSourceProviders(new CheckedRuntimeAllocation(selection, order, numeric, Set.of()),
                staged.resolveSibling("registered-reference-source-plan"));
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

    private static void assertMixedSourceAllocation(CheckedRuntimeAllocation allocation, Path root, List<Path> paths)
            throws IOException {
        var unit = IterableLoopsProduct.reserve(allocation);
        var iterable = allocation.graph().unit(IterableLoopsProduct.SOURCE).unit().compilationUnit().getUnit().getIterableDeclaration();
        NativeSourceInventory inventory;
        try (var stream = LanguageLibraryBuilder.resource(NativeSourceInventory.SOURCE)) {
            inventory = NativeSourceInventory.parse(stream.readAllBytes());
        }
        var pending = inventory.requireEntry(IterableLoopsProduct.ABSTRACT);
        var unselected = assertThrows(IOException.class, () -> allocation.reserveWhole(pending));
        assertTrue(unselected.getMessage().contains("Not an admitted whole native source"), unselected::getMessage);
        var nativeEntry = inventory.withRegisteredOwners().requireEntry(pending.source());
        var nativeUnit = allocation.reserveWhole(nativeEntry);
        var badNative = assertThrows(IOException.class, () -> allocation.whole(nativeUnit, new byte[]{0}));
        assertEquals("Pinned language source mismatch: " + pending.source(), badNative.getMessage());
        byte[] raw;
        try (var stream = LanguageLibraryBuilder.resource(nativeEntry.resource())) {
            raw = stream.readAllBytes();
        }
        allocation.whole(nativeUnit, raw);
        var competingPlan = assertThrows(IllegalStateException.class, () -> IterableLoopsProduct.reserve(allocation));
        assertEquals("Competing source writer: ceylon/language/Iterable.java", competingPlan.getMessage());
        var wronglyCasedClaim = assertThrows(IllegalStateException.class, () -> allocation.claimContributionOwner(
                iterable, CheckedRuntimeAllocation.Writer.SHARED, LanguageRuntime.ITERABLE, "ceylon/language/ITERABLE.java"));
        assertTrue(wronglyCasedClaim.getMessage().contains("competing checked source writer"), wronglyCasedClaim::getMessage);
        allocation.claimContributionOwner(iterable, CheckedRuntimeAllocation.Writer.SHARED, LanguageRuntime.ITERABLE, unit.path());
        var companion = allocation.reserveDerivedSource(iterable, "ceylon.language.Iterable$impl");
        var duplicateCompanion = assertThrows(IllegalStateException.class,
                () -> allocation.reserveDerivedSource(iterable, "ceylon.language.Iterable$impl"));
        assertTrue(duplicateCompanion.getMessage().contains(companion.path()), duplicateCompanion::getMessage);
        allocation.define(companion, "package ceylon.language; public final class Iterable$impl {}" + "\n");
        var take = iterable.getDirectMember("take", null, false);
        var takeSite = allocation.graph().sites(take).getFirst().syntax();
        var companionSlot = IterableCompanionProduct.Operation.TAKE.companion();
        allocation.contribution(takeSite, companionSlot, "derived-iterable-companion-method");
        var invalidSlot = new CheckedOrderingRuntimeProduct.Slot(companionSlot.owner(), companionSlot.member(), "(J)Ljava/lang/Object;");
        var companionClash = assertThrows(IllegalStateException.class,
                () -> allocation.contribution(takeSite, invalidSlot, "derived-iterable-companion-method"));
        assertTrue(companionClash.getMessage().contains("competing checked erased slot"), companionClash::getMessage);
        var java = "package ceylon.language; public interface Iterable<T,A> {}\n";
        allocation.define(unit, java);
        var competingBytes = assertThrows(IOException.class, () -> allocation.define(unit, java));
        assertEquals("Competing source writer: ceylon/language/Iterable.java", competingBytes.getMessage());

        var each = iterable.getDirectMember("each", null, false);
        var syntax = allocation.graph().sites(each).getFirst().syntax();
        var slot = new CheckedOrderingRuntimeProduct.Slot(LanguageRuntime.ITERABLE, "each", IterableLoopsProduct.descriptor("each"));
        allocation.requireSlot(unit, slot);
        var provenance = new TreeMap<String, String>();
        for (var path : List.of(unit.path(), "ceylon/language/ITERABLE.java")) {
            var aliased = new ArrayList<>(paths);
            aliased.add(root.resolve(path));
            var collision = assertThrows(IOException.class, () -> allocation.stageInto(root, aliased, provenance));
            assertEquals("Competing staged source path: " + unit.path(), collision.getMessage());
        }
        var missing = assertThrows(IOException.class, () -> allocation.stageInto(root, paths, provenance));
        assertTrue(missing.getMessage().contains("Missing allocated checked erased slot"), missing::getMessage);
        assertFalse(Files.exists(root.resolve(unit.path())));
        allocation.contribution(syntax, slot, "checked-loop-default");
        var other = new CheckedOrderingRuntimeProduct.Slot(slot.owner(), slot.member(), "(Lceylon/language/Callable;)V");
        var erased = assertThrows(IllegalStateException.class, () -> allocation.contribution(syntax, other, "checked-loop-default"));
        assertTrue(erased.getMessage().contains("competing checked erased slot"), erased::getMessage);

        var provider = "Separate.java";
        var providerSlot = new CheckedOrderingRuntimeProduct.Slot("ceylon.language.Separate", "<type>", "Lceylon/language/Separate;");
        allocation.requireSource(unit, providerSlot, provider);
        var misplaced = new ArrayList<>(paths);
        misplaced.remove(root.resolve(provider));
        var decoy = Files.write(root.resolve("Carrier.java"), Files.readAllBytes(root.resolve(provider)));
        misplaced.add(decoy);
        var allocated = allocation.stageInto(root, paths, provenance);
        assertEquals(List.of(root.resolve(unit.path()), root.resolve(nativeUnit.path()), root.resolve(companion.path())), allocated);
        assertEquals(java, Files.readString(allocated.getFirst()));
        assertArrayEquals(raw, Files.readAllBytes(allocated.get(1)));
        assertEquals(Map.of(nativeEntry.source(), nativeEntry.sha256()), provenance);
        misplaced.addAll(allocated);
        var outsideProvider = assertThrows(IOException.class, () -> allocation.verifyStaged(root, misplaced));
        assertTrue(outsideProvider.getMessage().contains("missing staged JVM provider ceylon.language.Separate"), outsideProvider::getMessage);
        paths.addAll(allocated);
        var stagedNative = allocated.get(1);
        Files.writeString(stagedNative, "\n", StandardOpenOption.APPEND);
        var changed = assertThrows(IOException.class, () -> allocation.verifyStaged(root, paths));
        assertEquals("Staged source differs from its checked allocation: " + nativeUnit.path(), changed.getMessage());
        Files.write(stagedNative, raw);
        assertDoesNotThrow(() -> allocation.verifyStaged(root, paths));
    }

    private static void assertFinalizedNativeSourceProviders(CheckedRuntimeAllocation allocation, Path root) throws IOException {
        NativeSourceInventory inventory;
        try (var stream = LanguageLibraryBuilder.resource(NativeSourceInventory.SOURCE)) {
            inventory = NativeSourceInventory.parse(stream.readAllBytes()).withRegisteredOwners();
        }
        var inputs = new TreeMap<String, byte[]>();
        for (var name : List.of(IterableLoopsProduct.ABSTRACT, IterableLoopsProduct.OBJECT)) {
            var entry = inventory.requireEntry(name);
            try (var stream = LanguageLibraryBuilder.resource(entry.resource())) {
                inputs.put(name, stream.readAllBytes());
            }
        }
        var selected = IterableLoopsProduct.defineNativeSources(allocation, inventory, inputs);
        assertThrows(IllegalStateException.class, allocation::sourceReceipts);
        var iterator = inventory.requireEntry("language/runtime/org/eclipse/ceylon/compiler/java/language/AbstractArrayIterator.java");
        byte[] raw;
        try (var stream = LanguageLibraryBuilder.resource(iterator.javaPath())) {
            raw = stream.readAllBytes();
        }
        assertEquals(iterator.sha256(), NativeNumbers.digest(raw));
        var providerPath = root.resolve(iterator.javaPath());
        Files.createDirectories(providerPath.getParent());
        Files.write(providerPath, raw);
        var staged = allocation.stageInto(root, List.of(providerPath), new TreeMap<>());
        assertEquals(List.of(root.resolve(selected.abstractArray().path()), root.resolve(selected.objectArray().path())), staged);
        assertArrayEquals(inputs.get(IterableLoopsProduct.ABSTRACT), Files.readAllBytes(staged.getFirst()));
        assertArrayEquals(inputs.get(IterableLoopsProduct.OBJECT), Files.readAllBytes(staged.getLast()));
        var iteratorConstructor = new CheckedOrderingRuntimeProduct.Slot("org.eclipse.ceylon.compiler.java.language.AbstractArrayIterator",
                "<init>", "(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;III)V");
        var withProvider = new ArrayList<>(staged);
        withProvider.add(providerPath);
        allocation.verifySourceProvider(selected.abstractArray(), iteratorConstructor, root,
                CheckedEmissionRuntimeProduct.stagedOwnerSources(withProvider));
        Files.delete(providerPath);
        var missing = assertThrows(IOException.class, () -> allocation.verifySourceProvider(selected.abstractArray(), iteratorConstructor,
                root, CheckedEmissionRuntimeProduct.stagedOwnerSources(staged)));
        assertTrue(missing.getMessage().endsWith(" at " + iterator.javaPath()), missing::getMessage);
        assertThrows(IllegalStateException.class, allocation::sourceReceipts);
        var wrongPath = Files.write(providerPath.resolveSibling("WrongPath.java"), raw);
        withProvider.set(withProvider.size() - 1, wrongPath);
        var misplaced = assertThrows(IOException.class, () -> allocation.verifySourceProvider(selected.abstractArray(), iteratorConstructor,
                root, CheckedEmissionRuntimeProduct.stagedOwnerSources(withProvider)));
        assertEquals(missing.getMessage(), misplaced.getMessage());
        var competing = assertThrows(IllegalStateException.class, () -> allocation.requireSource(selected.abstractArray(), iteratorConstructor,
                iterator.javaPath().replace("AbstractArrayIterator", "WrongPath")));
        assertTrue(competing.getMessage().contains("competing staged provider paths"), competing::getMessage);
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
    @Test void rejectsMissingAndModifiedNativeInputsBeforeStaging(@TempDir Path directory) {
        var output = directory.resolve("unpublished/slice.jar");
        var missing = assertThrows(IOException.class, () -> LanguageLibraryBuilder.build(output,
                name -> name.endsWith("/Name.java") ? null : LanguageLibraryBuilder.resource(name)));
        assertTrue(missing.getMessage().contains("Missing pinned library input"), missing.getMessage());
        assertTrue(missing.getMessage().endsWith("/Name.java"), missing.getMessage());
        var mismatch = assertThrows(IOException.class, () -> LanguageLibraryBuilder.build(output,
                name -> name.endsWith("/className_.java") ? new ByteArrayInputStream(new byte[] {0})
                        : LanguageLibraryBuilder.resource(name)));
        assertTrue(mismatch.getMessage().contains("Pinned library input mismatch"), mismatch.getMessage());
        assertTrue(mismatch.getMessage().endsWith("/className_.java"), mismatch.getMessage());
        for (var corrupt : List.of(PrimitiveArrayRuntimeProduct.TEMPLATE, PrimitiveArrayRuntimeProduct.FILTERS)) {
            var error = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildSelectedStringContainsEvery(
                    directory.resolve("unused-export"), output, name -> name.endsWith("/" + corrupt)
                            ? new ByteArrayInputStream(new byte[] {0}) : LanguageLibraryBuilder.resource(name)));
            assertTrue(error.getMessage().startsWith("Pinned library input mismatch:"), error.getMessage());
            assertTrue(error.getMessage().endsWith(corrupt.equals(PrimitiveArrayRuntimeProduct.TEMPLATE)
                    ? PrimitiveArrayRuntimeProduct.TEMPLATE_UPSTREAM : corrupt), error.getMessage());
        }
        var helper = "org/eclipse/ceylon/compiler/java/language/Getter.java";
        for (boolean remove : List.of(false, true)) {
            var problem = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildSelectedStringContainsEvery(
                    directory.resolve("unused-export"), output, name -> name.equals(NativeSourceInventory.DIRECTORY + helper)
                            ? remove ? null : new ByteArrayInputStream(new byte[] {0}) : LanguageLibraryBuilder.resource(name)));
            assertEquals((remove ? "Missing pinned library input: " : "Pinned library input mismatch: ")
                    + "language/runtime/" + helper, problem.getMessage());
        }
        var annotationBearing = "org/eclipse/ceylon/compiler/java/runtime/metamodel/AnnotationBearing.java";
        for (boolean remove : List.of(false, true)) {
            var failure = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildSelectedStringContainsEvery(
                    directory.resolve("unused-export"), output, name -> name.equals(NativeSourceInventory.DIRECTORY + annotationBearing)
                            ? remove ? null : new ByteArrayInputStream(new byte[] {0}) : LanguageLibraryBuilder.resource(name)));
            assertEquals((remove ? "Missing pinned library input: " : "Pinned library input mismatch: ")
                    + "language/runtime/" + annotationBearing, failure.getMessage());
        }
        for (var metadata : List.of("Module.java", "ConstructorName.java", "Ceylon.java")) {
            var path = NativeSourceInventory.METADATA_PACKAGE_PATH + metadata;
            var problem = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildSelectedStringContainsEvery(
                    directory.resolve("unused-export"), output, name -> name.equals(path)
                            ? new ByteArrayInputStream(new byte[] {0}) : LanguageLibraryBuilder.resource(name)));
            assertEquals("Pinned library input mismatch: model/src/" + path, problem.getMessage());
        }
        assertFalse(Files.exists(output.getParent()));
    }

    @Test void rejectsMissingModifiedAndMisplacedLanguageDescriptorsBeforeStaging(@TempDir Path directory) throws IOException {
        var output = directory.resolve("unpublished/descriptors.jar");
        var root = "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/";
        var module = root + "module.ceylon";
        var serialization = root + "serialization/package.ceylon";
        var missing = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildWithModuleDescriptors(output,
                name -> name.equals(serialization) ? null : LanguageLibraryBuilder.resource(name)));
        assertEquals("Missing pinned language descriptor: " + serialization, missing.getMessage());
        var changed = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildWithModuleDescriptors(output,
                name -> name.equals(module) ? new ByteArrayInputStream(new byte[] {0}) : LanguageLibraryBuilder.resource(name)));
        assertEquals("Pinned language descriptor mismatch: " + module, changed.getMessage());
        var misplaced = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildWithModuleDescriptors(output,
                name -> LanguageLibraryBuilder.resource(name.equals(serialization) ? root + "package.ceylon" : name)));
        assertEquals("Pinned language descriptor mismatch: " + serialization, misplaced.getMessage());
        assertFalse(Files.exists(output.getParent()));
        verifyModelClassOrdering(directory);
    }

    private static void verifyModelClassOrdering(Path directory) throws IOException {
        // ZIP paths compare by exact spelling even on case-insensitive hosts.
        try (var filesystem = FileSystems.newFileSystem(directory.resolve("model-classes.zip"), Map.of("create", "true"))) {
            var root = filesystem.getPath("/");
            var prefix = "org/eclipse/ceylon/model/typechecker/model/";
            Files.createDirectories(root.resolve(prefix));
            var member = Files.createFile(root.resolve(prefix + "ImportList.class"));
            var scope = Files.createFile(root.resolve(prefix + "ImportableScope.class"));
            Files.createFile(root.resolve(prefix + "importList.class"));
            assertTrue(member.compareTo(scope) < 0, "fixture paths use exact-name ordering");
            assertEquals(List.of(prefix + "ImportableScope.class", prefix + "ImportList.class", prefix + "importList.class"),
                    List.copyOf(RuntimeModelProduct.modelClassFiles(root).keySet()));
        }
    }

    @Test void rejectsMissingOrModifiedBoxedFloatInputsBeforeStaging(@TempDir Path directory) {
        var output = directory.resolve("unpublished/float.jar");
        var declaration = "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Float.ceylon";
        var changed = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildWithBoxedFloat(output,
                name -> name.equals(declaration) ? new ByteArrayInputStream(new byte[] {0})
                        : LanguageLibraryBuilder.resource(name)));
        assertEquals("Pinned library input mismatch: language/src/ceylon/language/Float.ceylon", changed.getMessage());

        for (var source : List.of("Float.java", "Float.box", "Integer.float-box")) {
            var missing = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithBoxedFloat(output,
                    name -> name.equals("numeric/" + source) ? null : LanguageLibraryBuilder.resource(name)));
            assertEquals("Missing pinned native input: " + source, missing.getMessage());
        }
        assertFalse(Files.exists(output.getParent()));
    }

    @Test void rejectsMissingOrModifiedBoxedIntegerInputsAndPreservesDestination(@TempDir Path directory)
            throws IOException {
        var output = directory.resolve("unpublished/boxed.jar");
        var missing = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithBoxedInteger(output,
                name -> name.equals("numeric/Integer.box") ? null : LanguageLibraryBuilder.resource(name)));
        assertEquals("Missing pinned native input: Integer.box", missing.getMessage());
        var mismatch = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithBoxedInteger(output,
                name -> name.equals("numeric/Integer.java") ? new ByteArrayInputStream(new byte[] {0})
                        : LanguageLibraryBuilder.resource(name)));
        assertEquals("Pinned native input mismatch: Integer.java", mismatch.getMessage());
        assertFalse(Files.exists(output.getParent()));

        var existing = Files.writeString(directory.resolve("existing.jar"), "existing contents");
        assertThrows(FileAlreadyExistsException.class, () -> LanguageLibraryBuilder.buildWithBoxedInteger(existing,
                name -> { throw new AssertionError("Read input before rejecting an existing destination"); }));
        assertEquals("existing contents", Files.readString(existing));
    }

    @Test void rejectsMissingOrModifiedComparisonSourceAndPreservesDestination(@TempDir Path directory)
            throws IOException {
        var output = directory.resolve("unpublished/comparison.jar");
        var path = VerifiedComparisonUnit.SOURCE;
        var missing = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithBoxedComparison(output,
                name -> name.equals(path) ? null : LanguageLibraryBuilder.resource(name)));
        assertEquals("Missing bootstrap resource " + path, missing.getCause().getCause().getMessage());
        byte[] changed;
        try (var original = LanguageLibraryBuilder.resource(path)) { changed = original.readAllBytes(); }
        changed[0] ^= 1;
        var mismatch = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithBoxedComparison(output,
                name -> name.equals(path) ? new ByteArrayInputStream(changed) : LanguageLibraryBuilder.resource(name)));
        assertEquals("Pinned bootstrap resource mismatch: " + path, mismatch.getCause().getCause().getMessage());
        assertFalse(Files.exists(output.getParent()));

        var existing = Files.writeString(directory.resolve("existing.jar"), "existing contents");
        assertThrows(FileAlreadyExistsException.class, () -> LanguageLibraryBuilder.buildWithBoxedComparison(existing,
                name -> { throw new AssertionError("Read input before rejecting an existing destination"); }));
        assertEquals("existing contents", Files.readString(existing));
    }

    @Test void rejectsMissingOrModifiedOrderingSourcesAndPreservesDestination(@TempDir Path directory)
            throws IOException {
        var output = directory.resolve("unpublished/ordering.jar");
        var paths = new ArrayList<>(List.of(VerifiedComparableUnit.SOURCE, VerifiedComparisonUnit.SOURCE));
        VerifiedLanguageFunction.RESOURCES.stream().map(VerifiedLanguageFunction.Resource::source)
                .filter(VerifiedLanguageSlice::orderingSource).forEach(paths::add);
        for (var path : paths) {
            var missing = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithBoxedOrdering(output,
                    name -> name.equals(path) ? null : LanguageLibraryBuilder.resource(name)));
            assertEquals("Missing bootstrap resource " + path, missing.getCause().getCause().getMessage());
            byte[] changed;
            try (var original = LanguageLibraryBuilder.resource(path)) { changed = original.readAllBytes(); }
            changed[0] ^= 1;
            var mismatch = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithBoxedOrdering(output,
                    name -> name.equals(path) ? new ByteArrayInputStream(changed) : LanguageLibraryBuilder.resource(name)));
            assertEquals("Pinned bootstrap resource mismatch: " + path, mismatch.getCause().getCause().getMessage());
            assertFalse(Files.exists(output.getParent()));
        }

        var existing = Files.writeString(directory.resolve("existing.jar"), "previous destination");
        assertThrows(FileAlreadyExistsException.class, () -> LanguageLibraryBuilder.buildWithBoxedOrdering(existing,
                name -> { throw new AssertionError("Read input before rejecting an existing destination"); }));
        assertEquals("previous destination", Files.readString(existing));
    }

    @Test void rejectsAlteredOrMissingPinnedJvmLeafInputsBeforeStaging(@TempDir Path directory) {
        var output = directory.resolve("unpublished/leaves.jar");
        var missing = VerifiedJvmLeaves.Leaf.IDENTITY_HASH.source();
        var error = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithJvmLeaves(output,
                name -> name.equals(missing) ? null : LanguageLibraryBuilder.resource(name)));
        assertEquals("Missing bootstrap resource " + missing, error.getCause().getCause().getMessage());
        var altered = VerifiedJvmLeaves.Leaf.INFINITY.source();
        var mismatch = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithJvmLeaves(output,
                name -> name.equals(altered) ? new ByteArrayInputStream(new byte[] {0}) : LanguageLibraryBuilder.resource(name)));
        assertEquals("Pinned bootstrap resource mismatch: " + altered, mismatch.getCause().getCause().getMessage());
        assertFalse(Files.exists(output.getParent()));
    }

    @Test void rejectsMissingNominalNativeInputAndModifiedCeylonBodyBeforeStaging(@TempDir Path directory) {
        var output = directory.resolve("unpublished/nominal.jar");
        var nativeInput = "org/eclipse/ceylon/compiler/java/language/AbstractArrayIterator.java";
        var missing = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildWithNominalDescriptors(output,
                name -> name.equals(nativeInput) ? null : LanguageLibraryBuilder.resource(name)));
        assertEquals("Missing pinned library input: language/runtime/" + nativeInput, missing.getMessage());
        var parser = VerifiedNominalRuntime.Source.PARSERS.path();
        var changed = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithNominalDescriptors(output,
                name -> name.equals(parser) ? new ByteArrayInputStream(new byte[] {0}) : LanguageLibraryBuilder.resource(name)));
        assertEquals("Pinned bootstrap resource mismatch: " + parser, changed.getCause().getCause().getMessage());
        assertFalse(Files.exists(output.getParent()));
    }

    @Test void rejectsAbsentCharacterHelperAndChangedEnumerableBeforePublication(@TempDir Path directory) throws IOException {
        var output = directory.resolve("unpublished/character.jar");
        var helper = "org/eclipse/ceylon/compiler/java/Util.java";
        var missing = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildWithCharacter(output,
                name -> name.equals(helper) ? null : LanguageLibraryBuilder.resource(name)));
        assertTrue(missing.getMessage().startsWith("Missing pinned library input: "));
        assertTrue(missing.getMessage().endsWith(helper));
        var source = org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedCharacterRuntime.Source.ENUMERABLE.path();
        var changed = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithCharacter(output,
                name -> name.equals(source) ? new ByteArrayInputStream(new byte[] {0}) : LanguageLibraryBuilder.resource(name)));
        assertEquals("Pinned bootstrap resource mismatch: " + source, changed.getCause().getCause().getMessage());
        assertFalse(Files.exists(output.getParent()));
    }

    @Test void rejectsAbsentCallableAndChangedSequentialBeforePublication(@TempDir Path directory) {
        var output = directory.resolve("unpublished/empty-sequence.jar");
        var callable = "ceylon/language/Callable.java";
        var missing = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildWithEmptySequence(output,
                name -> name.equals(callable) ? null : LanguageLibraryBuilder.resource(name)));
        assertEquals("Missing pinned library input: language/runtime/" + callable, missing.getMessage());
        var source = "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Sequential.ceylon";
        var changed = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithEmptySequence(output,
                name -> name.equals(source) ? new ByteArrayInputStream(new byte[] {0}) : LanguageLibraryBuilder.resource(name)));
        assertEquals("Pinned bootstrap resource mismatch: " + source, changed.getCause().getCause().getMessage());
        assertFalse(Files.exists(output.getParent()));
    }

    @Test void rejectsAbsentOrChangedSingletonSourceBeforePublication(@TempDir Path directory) {
        var output = directory.resolve("unpublished/singleton.jar");
        var path = VerifiedLanguageSlice.SINGLETON_SOURCE.source();
        var missing = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithSingleton(output,
                name -> name.equals(path) ? null : LanguageLibraryBuilder.resource(name)));
        assertEquals("Missing bootstrap resource " + path, missing.getCause().getCause().getMessage());
        var changed = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithSingleton(output,
                name -> name.equals(path) ? new ByteArrayInputStream(new byte[] {0}) : LanguageLibraryBuilder.resource(name)));
        assertEquals("Pinned bootstrap resource mismatch: " + path, changed.getCause().getCause().getMessage());
        assertFalse(Files.exists(output.getParent()));
    }

    @Test void rejectsAbsentNullSourceAndChangedOptionalDescriptorBeforePublication(@TempDir Path directory) {
        var output = directory.resolve("unpublished/optional-singleton.jar");
        var missing = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithOptionalSingleton(output,
                name -> name.equals(VerifiedNullRuntime.SOURCE) ? null : LanguageLibraryBuilder.resource(name)));
        assertEquals("Missing library source " + VerifiedNullRuntime.SOURCE, missing.getCause().getCause().getMessage());
        var descriptor = "optional/org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.java";
        var changed = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildWithOptionalSingleton(output,
                name -> name.equals(descriptor) ? new ByteArrayInputStream(new byte[] {0}) : LanguageLibraryBuilder.resource(name)));
        assertTrue(changed.getMessage().startsWith("Pinned library input mismatch: "));
        assertTrue(changed.getMessage().endsWith(descriptor));
        assertFalse(Files.exists(output.getParent()));
    }

    @Test void rejectsMissingCallableSourceAndChangedCallableDescriptorBeforePublication(@TempDir Path directory) {
        var output = directory.resolve("unpublished/fixed-unary-callable.jar");
        var source = "org/eclipse/ceylon/compiler/java/language/AbstractCallable.java";
        var missing = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildWithFixedUnaryCallable(output,
                name -> name.equals(source) ? null : LanguageLibraryBuilder.resource(name)));
        assertTrue(missing.getMessage().contains(source), missing.getMessage());
        var descriptor = "callable/org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.java";
        var changed = assertThrows(IOException.class, () -> LanguageLibraryBuilder.buildWithFixedUnaryCallable(output,
                name -> name.equals(descriptor) ? new ByteArrayInputStream(new byte[] {0}) : LanguageLibraryBuilder.resource(name)));
        assertTrue(changed.getMessage().startsWith("Pinned library input mismatch: "));
        assertTrue(changed.getMessage().endsWith(descriptor));
        assertFalse(Files.exists(output.getParent()));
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

    @Test void comparisonStaysEmbeddedWithHistoricalRuntimeProducts(@TempDir Path directory) throws Exception {
        var minimal = directory.resolve("minimal.jar");
        var boxed = directory.resolve("boxed.jar");
        LanguageLibraryBuilder.build(minimal);
        LanguageLibraryBuilder.buildWithBoxedInteger(boxed);
        var source = List.of(new SourceUnit("run.ceylon", "app",
                "Comparison pick()=>larger.reversed; shared void run(){print(pick().string);}"));
        for (var runtime : List.of(minimal, boxed)) {
            var output = directory.resolve(runtime.getFileName() + "-app");
            var options = new JvmCompileOptions(new EntryPoint("app", "run"), output,
                    new JavaDependencyInputs(List.of()), runtime);
            var result = CeylonJvmCompiler.compile(source, options);
            assertTrue(result.successful(), result.diagnostics()::toString);
            assertTrue(Files.readString(output.resolve("source-map.tsv")).contains("/Comparison.ceylon\t"));
            var generated = Files.readString(output.resolve("src/org/eclipse/ceylon/fenix/generated/Program.java"));
            assertTrue(generated.contains(".$instance()"), generated);
            assertFalse(generated.contains("ceylon.language.smaller_.get_()"), generated);
        }
    }
}
