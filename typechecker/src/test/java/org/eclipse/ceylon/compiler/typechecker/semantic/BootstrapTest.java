package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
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
}
