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
            assertTrue(unit.getIntegerType().isSubtypeOf(unit.getObjectType()));
            assertFalse(unit.getStringType().isSubtypeOf(unit.getIntegerType()));
            assertTrue(unit.getNothingType().isSubtypeOf(unit.getStringType()));
            for (var name : new String[]{"Integer", "String", "Boolean", "Anything", "Object", "Null", "Callable", "Tuple", "Iterable", "Numeric", "Annotation"})
                assertNotNull(model.module().getPackage("ceylon.language").getDirectMember(name, null, false), name);
        } finally { TypeCache.setEnabled(previous); Type.resetDepth(0); }
    }

    @Test void missingCorruptDuplicateAndUnreadableResourcesFail() {
        var loader = getClass().getClassLoader();
        for (int mode = 0; mode < 5; mode++) {
            final int failure = mode;
            var error = assertThrows(BootstrapException.class, () -> LanguageBootstrap.load(name -> {
                if (name.endsWith("sources.txt") && failure == 2)
                    return new ByteArrayInputStream("duplicate\nduplicate\n".getBytes(StandardCharsets.UTF_8));
                if (name.endsWith("/Character.ceylon")) {
                    if (failure == 0) return null;
                    if (failure == 1) return new ByteArrayInputStream("shared class {".getBytes(StandardCharsets.UTF_8));
                    if (failure == 3) throw new java.io.IOException("injected read failure");
                }
                if (failure == 4 && name.equals(VerifiedEntry.SOURCE))
                    return new ByteArrayInputStream(new byte[] {0});
                return loader.getResourceAsStream(name);
            }));
            assertTrue(error.getMessage().contains("bootstrap") || error.getMessage().contains("Bundled"));
            if (failure == 1) assertFalse(error.diagnostics().isEmpty());
            if (failure == 4) assertTrue(error.getCause().getCause().getMessage()
                    .equals("Pinned bootstrap resource mismatch: " + VerifiedEntry.SOURCE));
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
