package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers.Key;
import org.eclipse.ceylon.fenix.interop.PlatformStringBuilder;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.junit.jupiter.api.Test;
import org.eclipse.ceylon.model.typechecker.context.TypeCache;
import org.eclipse.ceylon.model.typechecker.model.Type;
import static org.junit.jupiter.api.Assertions.*;

class BootstrapTest {
    @Test void completeBootstrapHasRealTypes() {
        Boolean previous = TypeCache.setEnabled(false);
        try {
            var model = LanguageBootstrap.load();
            assertEquals(200, model.units().size());
            assertEquals(java.util.Map.of("ceylon.language", 126L, "ceylon.language.meta", 7L,
                    "ceylon.language.meta.declaration", 32L, "ceylon.language.meta.model", 35L),
                    model.units().stream().collect(java.util.stream.Collectors.groupingBy(CheckedUnit::packageName, java.util.stream.Collectors.counting())));
            assertTrue(model.diagnostics().stream().noneMatch(d -> d.severity().name().equals("ERROR")));
            var unit = model.units().getFirst().compilationUnit().getUnit();
            assertSame(unit.getEntryDeclaration(), model.entry().declaration());
            assertEquals(java.util.List.of("key", "item"), model.entry().fields().stream()
                    .map(field -> field.getDeclarationModel().getName()).toList());
            assertEquals(21, model.initializationError().delegationLine());
            assertEquals(17, model.initializationError().delegationColumn());
            var nothing = model.nothingGetter();
            assertSame(unit.getLanguageModuleDeclaration("nothing"), nothing.declaration());
            assertSame(nothing.assertion(), nothing.getter().getBlock().getStatements().getFirst());
            assertEquals(20, nothing.assertion().getToken().getLine());
            var condition = nothing.assertion().getConditionList().getConditions().getFirst();
            assertEquals(21, condition.getToken().getLine());
            assertEquals("false", nothing.sourceText().substring(condition.getStartIndex(), condition.getEndIndex()));
            var resources = model.resourceProtocols();
            assertSame(unit.getThrowableType().getDeclaration(), resources.throwable());
            assertSame(resources.throwable().getDirectMember("cause", null, false), resources.cause());
            assertTrue(resources.cause().getType().isExactly(unit.getOptionalType(unit.getThrowableType())));
            assertEquals(java.util.List.of("Usable", "Destroyable", "Obtainable"),
                    resources.protocols().stream().map(p -> p.syntax().getDeclarationModel().getName()).toList());
            for (var protocol : resources.protocols())
                assertTrue(resources.owns(protocol.syntax().getDeclarationModel()));
            assertTrue(unit.getIntegerType().isSubtypeOf(unit.getObjectType()));
            assertFalse(unit.getStringType().isSubtypeOf(unit.getIntegerType()));
            assertTrue(unit.getNothingType().isSubtypeOf(unit.getStringType()));
            for (var name : new String[]{"Integer", "String", "Boolean", "Anything", "Object", "Null", "Callable", "Tuple", "Iterable", "Numeric", "Annotation"})
                assertNotNull(model.module().getPackage("ceylon.language").getDirectMember(name, null, false), name);
        } finally { TypeCache.setEnabled(previous); Type.resetDepth(0); }
    }

    @Test void missingCorruptDuplicateAndUnreadableResourcesFail() {
        var loader = getClass().getClassLoader();
        for (int mode = 0; mode < 6 + VerifiedResourceProtocols.PINS.size(); mode++) {
            final int failure = mode;
            var pinned = switch (failure) {
                case 4 -> VerifiedEntry.SOURCE;
                case 5 -> VerifiedInitializationError.SOURCE;
                default -> failure >= 6 ? VerifiedResourceProtocols.PINS.get(failure - 6).source() : null;
            };
            var error = assertThrows(BootstrapException.class, () -> LanguageBootstrap.load(name -> {
                if (name.endsWith("sources.txt") && failure == 2)
                    return new ByteArrayInputStream("duplicate\nduplicate\n".getBytes(StandardCharsets.UTF_8));
                if (name.endsWith("/Character.ceylon")) {
                    if (failure == 0) return null;
                    if (failure == 1) return new ByteArrayInputStream("shared class {".getBytes(StandardCharsets.UTF_8));
                    if (failure == 3) throw new java.io.IOException("injected read failure");
                }
                if (name.equals(pinned))
                    return new ByteArrayInputStream(new byte[] {0});
                return loader.getResourceAsStream(name);
            }));
            assertTrue(error.getMessage().contains("bootstrap") || error.getMessage().contains("Bundled"));
            if (failure == 1) assertFalse(error.diagnostics().isEmpty());
            if (pinned != null) assertEquals("Pinned bootstrap resource mismatch: " + pinned,
                    error.getCause().getCause().getMessage());
        }
    }

    @Test void libraryOnlyPinsRejectModifiedHeaderAndMissingAnnotationDeclarations() {
        var loader = getClass().getClassLoader();
        for (var filename : new String[] {"className.ceylon", "annotations.ceylon"}) {
            var error = assertThrows(BootstrapException.class, () -> VerifiedLanguageSlice.check(name -> {
                if (name.endsWith("/" + filename))
                    return filename.equals("className.ceylon") ? new ByteArrayInputStream(new byte[] {0}) : null;
                return loader.getResourceAsStream(name);
            }));
            assertTrue(error.getCause().getCause().getMessage().contains(filename), error::toString);
        }
    }

    @Test void selectsJvmNativeBodiesByCheckedHeaderDespiteSameNamedJsImplementations() {
        var loader = getClass().getClassLoader();
        var checked = VerifiedLanguageSlice.checkWithJvmLeaves(loader::getResourceAsStream);
        assertEquals(List.of(VerifiedJvmLeaves.Leaf.IDENTITY_HASH, VerifiedJvmLeaves.Leaf.INFINITY),
                checked.jvmLeaves().stream().map(VerifiedJvmLeaves.Body::leaf).toList());
        for (var body : checked.jvmLeaves()) {
            var header = body.leaf().declaration(body.implementation().getUnit());
            assertSame(body.implementation().getDeclarationModel(), ModelUtil.getNativeDeclaration(header, Backend.Java));
            assertNotNull(ModelUtil.getNativeDeclaration(header, Backend.JavaScript));
            assertNotSame(body.implementation().getDeclarationModel(), ModelUtil.getNativeDeclaration(header, Backend.JavaScript));
            assertEquals(body.leaf().platform, body.platform());
            assertEquals("java.base", body.member().getDeclaration().getUnit().getPackage().getModule().getNameAsString());
            assertTrue(body.member().getDeclaration().isJava());
        }
    }

    @Test void checksAndMergesTheRuntimeAndSystemJvmBodies() {
        var checked = VerifiedLanguageSlice.checkWithRuntimeObjects(getClass().getClassLoader()::getResourceAsStream);
        assertEquals(List.of("runtime", "system"), checked.runtimeObjects().stream()
                .map(object -> object.header().getDeclarationModel().getName()).toList());
        assertEquals(List.of(13, 6), checked.runtimeObjects().stream().map(object -> object.properties().size()).toList());
        assertEquals(List.of(7, 8), checked.runtimeObjects().stream().map(object -> object.platform().size()).toList());
    }

    @Test void rejectsRuntimeObjectPlatformDescriptorAndMissingMemberWithSourceLocations() {
        var resources = getClass().getClassLoader();
        var requests = VerifiedRuntimeObjects.requests();
        var field = requests.stream().filter(request -> request.key().equals(new Key("java.lang.Long", "MIN_VALUE", "J")))
                .findFirst().orElseThrow();
        var overload = requests.stream().filter(request -> request.key().equals(new Key("java.lang.Math", "ulp", "(D)D")))
                .findFirst().orElseThrow();
        var missing = requests.stream().filter(request -> request.key().equals(new Key("java.util.Locale", "toLanguageTag", "()Ljava/lang/String;")))
                .findFirst().orElseThrow();
        var bad = java.util.Map.of(
                field, new Key("java.lang.Long", "MIN_VALUE", "I"),
                overload, new Key("java.lang.Math", "ulp", "(F)F"),
                missing, new Key("java.util.Locale", "missingLanguageTag", "()Ljava/lang/String;"));
        for (var fault : bad.entrySet()) {
            var request = fault.getKey();
            var replacement = new PlatformJavaMembers.Request(fault.getValue(), request.isStatic(), request.beanProperty());
            var failure = assertThrows(BootstrapException.class, () -> TypeCache.doWithoutCaching(() ->
                    LanguageBootstrap.load(resources::getResourceAsStream, true, true, selected ->
                            PlatformJavaMembers.resolveRequests(selected.stream()
                                    .map(candidate -> candidate.equals(request) ? replacement : candidate).toList()))));
            String expected = request == field ? "minValue" : request == overload ? "(D)D" : "toLanguageTag";
            var source = request == missing ? VerifiedRuntimeObjects.Source.SYSTEM : VerifiedRuntimeObjects.Source.RUNTIME;
            assertTrue(failure.diagnostics().stream().anyMatch(diagnostic -> diagnostic.sourceName().equals(source.path())
                    && diagnostic.line() > 0 && diagnostic.column() > 0 && diagnostic.message().contains(expected)),
                    failure::getMessage);
        }
    }

    @Test void rejectsMissingOrMismatchedJvmBodiesAndPlatformMembersWithSourceLocations() throws Exception {
        var leaf = VerifiedJvmLeaves.Leaf.IDENTITY_HASH;
        var wrongDescriptor = new Key(leaf.platform.owner(), leaf.platform.name(), "(Ljava/lang/Object;)J");
        var missingMember = new Key(leaf.platform.owner(), "missingIdentityHashCode", leaf.platform.descriptor());
        var members = PlatformJavaMembers.resolve(List.of(leaf.platform, wrongDescriptor, missingMember));
        assertEquals(java.util.Set.of(leaf.platform), members.keySet());
        var parser = VerifiedFloatParser.REQUEST;
        var wrongParserDescriptor = new Key(parser.key().owner(), parser.key().name(), "(Ljava/lang/String;)F");
        var log10 = VerifiedFormatHelpers.REQUEST;
        var wrongLog10 = new Key(log10.key().owner(), log10.key().name(), "(F)F");
        var exact = PlatformJavaMembers.resolveRequests(List.of(parser, log10,
                new PlatformJavaMembers.Request(wrongLog10, true, false),
                new PlatformJavaMembers.Request(log10.key(), true, false, List.of("java.lang.NumberFormatException")),
                new PlatformJavaMembers.Request(wrongParserDescriptor, true, false, parser.thrownTypes()),
                new PlatformJavaMembers.Request(leaf.platform, true, false, parser.thrownTypes())));
        assertEquals(java.util.Set.of(parser.key(), log10.key()), exact.keySet());
        assertEquals(List.of(), exact.get(log10.key()).thrownTypes());
        assertEquals(List.of("java.lang.NumberFormatException"), exact.get(parser.key()).thrownTypes());
        assertTrue(PlatformJavaMembers.resolveRequests(List.of(
                new PlatformJavaMembers.Request(parser.key(), true, false),
                new PlatformJavaMembers.Request(parser.key(), true, false, List.of("java.lang.Exception")))).isEmpty());
        var builderRequests = new java.util.ArrayList<>(PlatformStringBuilder.requests());
        var wrongLength = new Key(PlatformStringBuilder.OWNER, "length", "()J");
        var unselectedAppend = new Key(PlatformStringBuilder.OWNER, "append", "(I)Ljava/lang/StringBuilder;");
        builderRequests.add(new PlatformJavaMembers.Request(wrongLength, false, false));
        builderRequests.add(new PlatformJavaMembers.Request(unselectedAppend, false, false));
        var builder = PlatformJavaMembers.resolveRequests(builderRequests);
        assertEquals(20, builder.size());
        assertEquals(PlatformStringBuilder.OWNER,
                builder.get(PlatformStringBuilder.CONSTRUCTOR.key()).declaringOwner());
        assertEquals(PlatformStringBuilder.DECLARING_BASE,
                builder.get(PlatformStringBuilder.LENGTH.key()).declaringOwner());
        assertEquals(PlatformStringBuilder.DECLARING_BASE,
                builder.get(PlatformStringBuilder.CODE_POINT_AT.key()).declaringOwner());
        assertEquals(List.of("I", "[C"), builder.get(PlatformStringBuilder.INSERT_CHAR_ARRAY.key()).parameterTypes());
        assertEquals("V", builder.get(PlatformStringBuilder.SET_LENGTH.key()).resultType());
        assertFalse(builder.containsKey(wrongLength));
        assertFalse(builder.containsKey(unselectedAppend));
        Boolean previous = TypeCache.setEnabled(false);
        try {
            var model = LanguageBootstrap.load();
            var pkg = model.module().getPackage("ceylon.language");
            var original = model.units().stream().filter(unit -> unit.sourceName().equals(leaf.source())).findFirst().orElseThrow();
            pkg.removeUnit(original.compilationUnit().getUnit());
            var bindings = VerifiedJvmLeaves.attach(model.module(), members);
            var header = "shared native Integer identityHash(Identifiable identifiable);\n";
            var js = "shared native(\"js\") Integer identityHash(Identifiable identifiable) { return 0; }\n";
            var cases = java.util.Map.of(
                    header + js, "Expected matching JVM implementation",
                    header + """
                            shared native("jvm") Integer identityHash(Identifiable identifiable) {
                                import java.lang { System }
                                return 42;
                            }
                            """ + js, "Expected the original Identifiable parameter",
                    header + """
                            shared native("jvm") Integer identityHash(Identifiable identifiable) {
                                import java.lang { System }
                                return System.missingIdentityHashCode(identifiable);
                            }
                            """ + js, "missingIdentityHashCode");
            for (var entry : cases.entrySet()) {
                var parsed = CeylonParserFacade.parse(leaf.source(), entry.getKey());
                assertTrue(parsed.successful(), parsed.diagnostics()::toString);
                var unit = new CheckedUnit(leaf.source(), "ceylon.language", parsed.compilationUnit());
                LanguageBootstrap.bind(unit, pkg);
                unit.compilationUnit().getUnit().setSupportedBackends(Backend.Java.asSet());
                var units = List.of(unit);
                var diagnostics = new SemanticDiagnostics();
                SemanticPipeline.declarations(units);
                SemanticPipeline.remaining(units);
                diagnostics.collect(units);
                if (!diagnostics.hasErrors()) assertNull(bindings.verify(leaf, unit, diagnostics));
                assertTrue(diagnostics.sorted().stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR
                        && d.sourceName().equals(leaf.source()) && d.line() > 0 && d.column() > 0
                        && d.message().contains(entry.getValue())), diagnostics.sorted()::toString);
                pkg.removeUnit(unit.compilationUnit().getUnit());
            }
        } finally { TypeCache.setEnabled(previous); Type.resetDepth(0); }
    }
}
