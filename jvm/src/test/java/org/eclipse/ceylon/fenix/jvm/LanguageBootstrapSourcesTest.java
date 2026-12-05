package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LanguageBootstrapSourcesTest {
    @Test void checksTheCompleteOriginalLanguageWithoutBinaryLanguageOwners() throws Exception {
        Path root = Path.of("src/language");
        var sources = new ArrayList<SourceUnit>();
        try (var walk = Files.walk(root.resolve("src"))) {
            for (var file : walk.filter(p -> p.toString().endsWith(".ceylon")).sorted().toList()) {
                String name = root.resolve("src").relativize(file).toString().replace('\\', '/');
                sources.add(new SourceUnit(name, name.substring(0, name.lastIndexOf('/')).replace('/', '.'), Files.readString(file)));
            }
        }
        List<Path> java;
        try (var walk = Files.walk(root.resolve("runtime"))) { java = walk.filter(p -> p.toString().endsWith(".java")).sorted().toList(); }
        var owners = new HashSet<String>();
        for (var unit : IsolatedJavac.parse(java)) for (var type : unit.getTypeDecls())
            if (type instanceof com.sun.source.tree.ClassTree declaration) owners.add(unit.getPackageName() + "." + declaration.getSimpleName());
        var support = RuntimeTestInputs.classPath(List.of()).subList(1, 3);
        var dependencies = PreparedJavaDependencies.prepare(new JavaDependencyInputs(support), List.of());
        try (var nativeModels = new JavaSourceMirrors(java, support, owners);
             var models = new ClassFileModelInputs(dependencies, Map.of(), owners, nativeModels)) {
            var result = CeylonTypechecker.checkLanguageSources(sources, models);
            assertTrue(result.successful(), () -> result.diagnostics().toString());
            assertEquals(230, result.units().size());
            assertTrue(result.units().stream().anyMatch(u -> u.packageName().equals("ceylon.language.serialization")));
            assertNotNull(nativeModels.find("org.eclipse.ceylon.compiler.java.language.CharArray"));
        }
    }
}
