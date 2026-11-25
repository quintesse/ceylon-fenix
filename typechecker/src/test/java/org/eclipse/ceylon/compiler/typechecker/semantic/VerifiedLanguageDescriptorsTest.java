package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.io.IOException;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VerifiedLanguageDescriptorsTest {
    @Test void verifiesDescriptorIdentityAndJvmImportBeyondTheBytePins() throws Exception {
        var modulePath = "ceylon/language/module.ceylon";
        var module = VerifiedLanguageDescriptors.parse(modulePath, """
                module ceylon.language maven:"org.ceylon-lang" "1.3.4-SNAPSHOT" {
                    native("js") import java.base "7";
                }
                """);
        var backend = assertThrows(IOException.class, () -> VerifiedLanguageDescriptors.verifyModule(modulePath, module));
        assertEquals("language/src/" + modulePath + ": expected the JVM-only java.base \"7\" import", backend.getMessage());

        var packagePath = "ceylon/language/serialization/package.ceylon";
        var otherPackage = VerifiedLanguageDescriptors.parse(packagePath, "shared package ceylon.language.meta;");
        var identity = assertThrows(IOException.class, () -> VerifiedLanguageDescriptors.verifyPackage(packagePath, otherPackage));
        assertEquals("language/src/" + packagePath + ": expected package ceylon.language.serialization, got ceylon.language.meta",
                identity.getMessage());
        var privatePackage = VerifiedLanguageDescriptors.parse(packagePath, "package ceylon.language.serialization;");
        var visibility = assertThrows(IOException.class, () -> VerifiedLanguageDescriptors.verifyPackage(packagePath, privatePackage));
        assertEquals("language/src/" + packagePath + ": unexpected package visibility for ceylon.language.serialization",
                visibility.getMessage());
    }

    @Test void descriptorSyntaxRemainsUnsupportedInOrdinarySourceBatches() {
        var result = CeylonTypechecker.check(List.of(
                new SourceUnit("demo/module.ceylon", "demo", "module demo \"1\" { import unavailable \"2\"; }"),
                new SourceUnit("demo/package.ceylon", "demo", "shared package demo;")));
        assertFalse(result.successful());
        assertFalse(result.analysisCompleted());
        assertEquals(List.of("demo/module.ceylon", "demo/package.ceylon"),
                result.diagnostics().stream().map(Diagnostic::sourceName).toList());
        for (var diagnostic : result.diagnostics()) {
            assertEquals(Diagnostic.Origin.UNSUPPORTED, diagnostic.origin());
            assertEquals(1, diagnostic.line());
            assertTrue(diagnostic.column() > 0);
            assertEquals("Module and package descriptors are not supported in source batches", diagnostic.message());
        }
    }
}
