package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SourceModulesTest {
    private TypecheckResult check(String version, boolean shared) {
        var sources = new ArrayList<>(List.of(
                new SourceUnit("lib/module.ceylon", "lib", "module lib \"1\" {}"),
                new SourceUnit("lib/answer.ceylon", "lib", "shared Integer answer => 42;"),
                new SourceUnit("app/module.ceylon", "app", "module app \"1\" { import lib \"" + version + "\"; }"),
                new SourceUnit("app/run.ceylon", "app", "import lib { answer } shared Integer result => answer;")));
        if (shared) sources.add(new SourceUnit("lib/package.ceylon", "lib", "shared package lib;"));
        Collections.reverse(sources);
        return CeylonTypechecker.check(sources);
    }
    @Test void importsRespectPackageVisibilityAndExplicitVersions() {
        var good = check("1", true);
        assertTrue(good.successful(), good.diagnostics().toString());
        var hidden = check("1", false);
        assertFalse(hidden.successful());
        assertTrue(hidden.diagnostics().stream().anyMatch(d -> d.message().contains("not shared by module")), hidden.diagnostics().toString());
        var absentVersion = check("2", true);
        assertFalse(absentVersion.successful());
        assertTrue(absentVersion.diagnostics().stream().anyMatch(d -> d.message().equals("unavailable module: lib")), absentVersion.diagnostics().toString());
    }
    @Test void jdkImportsUseTargetPlatformAndExplainRemovedAliases() {
        var good = CeylonTypechecker.check(List.of(new SourceUnit("app/module.ceylon", "app",
                "module app \"1\" { import javax.xml \"7\"; import java.base \"25\"; }")));
        assertTrue(good.successful(), good.diagnostics().toString());
        var missing = CeylonTypechecker.check(List.of(new SourceUnit("app/module.ceylon", "app",
                "module app \"1\" { import javax.jaxws \"7\"; }")));
        assertTrue(missing.diagnostics().stream().anyMatch(d -> d.message().equals(
                "module not available in this JDK: java.xml.ws")), missing.diagnostics().toString());
    }
}
