package org.eclipse.ceylon.compiler.typechecker.semantic;

import org.junit.jupiter.api.Test;
import org.eclipse.ceylon.compiler.typechecker.util.SourceNames;
import static org.junit.jupiter.api.Assertions.*;

class SourceNamesTest {
    @Test void extractedNamingPreservesAcronymsUnderscoresAndCodePoints() {
        assertEquals("urlDecoder", SourceNames.getJavaBeanName("URLDecoder"));
        assertEquals("url", SourceNames.getJavaBeanName("URL"));
        assertEquals("maxValue", SourceNames.getJavaBeanName("MAX_VALUE"));
        assertEquals("someValue", SourceNames.getJavaBeanName("SOME__VALUE"));
        assertEquals("Foo", SourceNames.capitalize("foo"));
        assertEquals("Élève", SourceNames.capitalize("élève"));
        // Deseret has case mappings outside the BMP.
        String lower = new String(Character.toChars(0x10428));
        String upper = new String(Character.toChars(0x10400));
        assertEquals(upper + "name", SourceNames.capitalize(lower + "name"));
        assertEquals(lower + "name", SourceNames.getJavaBeanName(upper + "name"));
        assertTrue(SourceNames.isInitialLowerCase(lower));
        assertTrue(SourceNames.isInitialLowerCase("_name"));
        assertFalse(SourceNames.isInitialLowerCase(""));
        assertFalse(SourceNames.isLowerCase(0x10400));
    }
}
