package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ModelAbiTest {
    @TempDir Path temp;
    private List<Path> support() { return RuntimeTestInputs.classPath(List.of()).subList(1, 3); }
    private ModelAbi.Inventory load(Path jar) throws Exception {
        try (var session = new ModelAbi.Session(jar, support())) {
            var result = session.inventory(); assertTrue(result.complete(), result.errors().toString());
            return result;
        }
    }
    @Test void builtRuntimeAgainstItselfHasZeroDifferencesWithoutSourceLanguageModels() throws Exception {
        var before = load(RuntimeTestInputs.language());
        assertTrue(before.owners().size() > 5000);
        try (var jar = new JarFile(RuntimeTestInputs.language().toFile())) {
            assertEquals(jar.stream().filter(e -> e.getName().endsWith(".class")).count(), before.coverage().size());
        }
        assertTrue(before.properties().keySet().stream().anyMatch(k -> k.endsWith("non-erased-bounds")));
        assertTrue(ModelAbi.compare(before, load(RuntimeTestInputs.language())).isEmpty());
    }
    @Test void metadataPreservesTheLoadedModelAfterRawSuperinterfaceAndReturnErasure() throws Exception {
        var before = load(fixture("before", "java.util.function.Supplier<T>", "", "T", ""));
        String pinnedModelType = before.properties().entrySet().stream().filter(e -> e.getKey().contains("audit::Probe:")
                && e.getKey().endsWith("\tsatisfied")).map(Map.Entry::getValue).findFirst().orElseThrow();
        assertEquals("[java.util.function::Supplier<T>]", pinnedModelType);
        var after = load(fixture("after", "java.util.function.Supplier",
                "@org.eclipse.ceylon.compiler.java.metadata.SatisfiedTypes(\"" + pinnedModelType.substring(1, pinnedModelType.length()-1) + "\")", "java.lang.Object",
                "@org.eclipse.ceylon.compiler.java.metadata.TypeInfo(\"T\")"));
        assertTrue(ModelAbi.compare(before, after).isEmpty(), () -> ModelAbi.compare(before, after).toString());
    }
    @Test void missingMetadataChangesTheCeylonModel() throws Exception {
        var before = load(fixture("typed", "java.util.function.Supplier<T>", "", "T", ""));
        var after = load(fixture("raw", "java.util.function.Supplier", "", "java.lang.Object", ""));
        var differences = ModelAbi.compare(before, after);
        assertTrue(differences.stream().anyMatch(d -> d.declaration().startsWith("audit::Probe:") && d.property().equals("satisfied")));
        assertTrue(differences.stream().anyMatch(d -> d.property().equals("type")));
    }
    @Test void boundsVarianceAndDefaultsAreCompared() throws Exception {
        var before = load(fixture("plain", "java.util.function.Supplier<T>", "", "T", ""));
        var after = load(fixture("bounded", "java.util.function.Supplier<T>", "", "T", "",
                "value=\"T\", variance=org.eclipse.ceylon.compiler.java.metadata.Variance.OUT, satisfies=\"ceylon.language::Object\", defaultValue=\"ceylon.language::String\""));
        var differences = ModelAbi.compare(before, after);
        for (String property : List.of("variance", "bounds", "default"))
            assertTrue(differences.stream().anyMatch(d -> d.property().equals("type-parameter[0]." + property)), property);
    }
    @Test void javaNonErasedBoundsAreComparedEvenWhenTypeParameterMetadataIsUnchanged() throws Exception {
        var before = load(fixture("unbounded", "java.util.function.Supplier<T>", "", "T", ""));
        var after = load(fixture("javaBounded", "java.util.function.Supplier<T>", "", "T", "", "\"T\"", "T extends java.lang.Number"));
        assertTrue(ModelAbi.compare(before, after).stream().anyMatch(d -> d.property().equals("type-parameter[0].non-erased-bounds")
                && d.before().equals("false") && d.after().equals("true")));
    }
    @Test void localDeclarationMemberTypesAreComparedInTheirLoadedScopes() throws Exception {
        var before = load(localFixture("localBefore", "String"));
        var after = load(localFixture("localAfter", "Integer"));
        assertTrue(ModelAbi.compare(before, after).stream().anyMatch(d -> d.property().equals("type")
                && d.before().equals("ceylon.language::String") && d.after().equals("ceylon.language::Integer")));
    }
    private Path localFixture(String name, String type) throws Exception {
        var root = Files.createDirectory(temp.resolve(name));
        var source = root.resolve("LocalOwner.java");
        Files.writeString(source, """
                package audit;
                @org.eclipse.ceylon.compiler.java.metadata.Ceylon(major=8)
                @org.eclipse.ceylon.compiler.java.metadata.Class
                @org.eclipse.ceylon.compiler.java.metadata.LocalDeclarations("1Hidden")
                public class LocalOwner {
                    public LocalOwner() {
                        @org.eclipse.ceylon.compiler.java.metadata.Ceylon(major=8)
                        @org.eclipse.ceylon.compiler.java.metadata.Class
                        @org.eclipse.ceylon.compiler.java.metadata.LocalDeclaration(qualifier="1")
                        class Hidden {
                            @org.eclipse.ceylon.compiler.java.metadata.TypeInfo("ceylon.language::%s")
                            public Object getText() { return null; }
                        }
                        new Hidden();
                    }
                }
                """.formatted(type));
        var classes = Files.createDirectory(root.resolve("classes"));
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", "25", "-proc:none",
                "-classpath", RuntimeTestInputs.classPath(""), "-d", classes.toString(), source.toString()));
        return jar(root, classes);
    }
    private Path fixture(String name, String parent, String annotation, String result, String methodAnnotation) throws Exception {
        return fixture(name, parent, annotation, result, methodAnnotation, "\"T\"");
    }
    private Path fixture(String name, String parent, String annotation, String result, String methodAnnotation, String typeParameter) throws Exception {
        return fixture(name, parent, annotation, result, methodAnnotation, typeParameter, "T");
    }
    private Path fixture(String name, String parent, String annotation, String result, String methodAnnotation, String typeParameter, String javaParameter) throws Exception {
        var root = Files.createDirectory(temp.resolve(name));
        var source = root.resolve("Probe.java");
        Files.writeString(source, """
                package audit;
                @org.eclipse.ceylon.compiler.java.metadata.Ceylon(major=8)
                @org.eclipse.ceylon.compiler.java.metadata.Class
                @org.eclipse.ceylon.compiler.java.metadata.TypeParameters(@org.eclipse.ceylon.compiler.java.metadata.TypeParameter(%s))
                %s
                public abstract class Probe<%s> implements %s {
                    public Probe(@org.eclipse.ceylon.compiler.java.metadata.Ignore org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor reifiedT) {}
                    %s public abstract %s get();
                }
                """.formatted(typeParameter, annotation, javaParameter, parent, methodAnnotation, result));
        var classes = Files.createDirectory(root.resolve("classes"));
        String cp = String.join(java.io.File.pathSeparator, RuntimeTestInputs.classPath(List.of()).stream().map(Path::toString).toList());
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", "25", "-proc:none", "-classpath", cp,
                "-d", classes.toString(), source.toString()));
        return jar(root, classes);
    }
    private Path jar(Path root, Path classes) throws Exception {
        Path jar = root.resolve("language.jar");
        // Keep the entire binary language graph. The fixture is a declaration in
        // the explicit classpath module, with its Java parent in java.base.
        try (var input = new JarFile(RuntimeTestInputs.language().toFile()); var output = new JarOutputStream(Files.newOutputStream(jar))) {
            for (var entry : input.stream().filter(e -> !e.isDirectory()).toList()) {
                output.putNextEntry(new JarEntry(entry.getName()));
                try (var stream = input.getInputStream(entry)) { stream.transferTo(output); }
                output.closeEntry();
            }
            try (var files = Files.walk(classes)) {
                for (var file : files.filter(p -> p.toString().endsWith(".class")).toList()) {
                    output.putNextEntry(new JarEntry(classes.relativize(file).toString().replace('\\', '/')));
                    Files.copy(file, output); output.closeEntry();
                }
            }
        }
        return jar;
    }
}
