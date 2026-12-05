package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import javax.tools.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class ModuleImportCarrierTest {
    @TempDir Path temp;

    @ParameterizedTest @ValueSource(booleans = {false, true})
    void illegalCarriersAreOmittedWithOrWithoutAnnotations(boolean library) throws Exception {
        var roots = new ArrayList<Path>();
        var identities = new HashMap<Path, JavaDependencyInputs.ModuleIdentity>();
        for (String type : List.of("Api", "Plain")) {
            String pkg = type.toLowerCase(Locale.ROOT) + "fixture";
            Path source = temp.resolve(type + ".java");
            Files.writeString(source, "package " + pkg + "; public class " + type
                    + " { public static long answer() { return " + (type.equals("Api") ? 40 : 2) + "; } }");
            Path classes = Files.createDirectory(temp.resolve(type));
            var diagnostics = new DiagnosticCollector<JavaFileObject>();
            assertTrue(IsolatedJavac.compile(List.of(source), classes, List.of(), diagnostics, new StringWriter(), m -> m),
                    diagnostics.getDiagnostics().toString());
            roots.add(classes);
            identities.put(classes, new JavaDependencyInputs.ModuleIdentity("example:" + type.toLowerCase(Locale.ROOT) + "-api", "1.0.Final"));
        }
        var dependencies = new JavaDependencyInputs(roots, identities);
        var sources = List.of(
                new SourceUnit("module.ceylon", "app", """
                        native("jvm") module app "1" {
                            "hidden import doc" deprecated
                            import maven:"example:api-api" "1.0.Final";
                            import maven:"example:plain-api" "1.0.Final";
                            "visible import doc" import java.base "7";
                        }
                        """),
                new SourceUnit("run.ceylon", "app", """
                        import apifixture { Api }
                        import plainfixture { Plain }
                        shared void run() { print(Api.answer() + Plain.answer()); }
                        """));
        Path output = temp.resolve(library ? "app.jar" : "app");
        var generated = new LinkedHashMap<String, String>();
        var result = library ? CeylonJvmCompiler.compileLibrary(sources, RuntimeTestInputs.libraryOptions(output, dependencies))
                : CeylonJvmCompiler.compile(sources, RuntimeTestInputs.options(new EntryPoint("app", "run"), output, dependencies),
                        new CeylonJvmCompiler.Observer() {
                            @Override public void generated(String name, String java) { generated.put(name, java); }
                        });
        assertTrue(result.successful(), result.diagnostics().toString());
        Path binary = library ? output : output.resolve("classes");
        run(binary, roots, library ? "library" : "classes");
        try (var loader = RuntimeTestInputs.loader(binary, roots.get(0), roots.get(1))) {
            var module = Class.forName("app.$module_", true, loader);
            // Guard the precise source-legality bug and the approved metamodel limitation.
            assertFalse(Arrays.stream(module.getFields()).anyMatch(f -> f.getName().equals("example:api-api") || f.getName().equals("example:plain-api")));
            assertTrue(Arrays.stream(module.getField("java$base").getAnnotations()).anyMatch(a -> a.toString().contains("visible import doc")));
            var metadata = Arrays.stream(module.getAnnotations()).filter(a -> a.annotationType().getName().endsWith(".metadata.Module")).findFirst().orElseThrow();
            var imported = new HashSet<String>();
            for (Object dependency : (Object[]) metadata.annotationType().getMethod("dependencies").invoke(metadata))
                imported.add((String) dependency.getClass().getMethod("name").invoke(dependency));
            assertTrue(imported.containsAll(List.of("example:api-api", "example:plain-api", "java.base")));
        }
        if (!library) {
            var java = new ArrayList<Path>();
            for (var entry : generated.entrySet()) {
                Path file = temp.resolve("plain-java/" + entry.getKey().replace('.', '/') + ".java");
                Files.createDirectories(file.getParent()); Files.writeString(file, entry.getValue()); java.add(file);
            }
            Path classes = Files.createDirectory(temp.resolve("stock-javac"));
            var diagnostics = new DiagnosticCollector<JavaFileObject>();
            assertTrue(IsolatedJavac.compile(java, classes, RuntimeTestInputs.classPath(roots), diagnostics, new StringWriter(), m -> m),
                    diagnostics.getDiagnostics().toString());
            // No Fenix post-javac transform runs on these classfiles.
            run(classes, roots, "stock");
        }
    }
    private void run(Path application, List<Path> dependencies, String label) throws Exception {
        var paths = new ArrayList<>(dependencies); paths.add(application);
        Path log = temp.resolve(label + ".log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-cp",
                String.join(File.pathSeparator, RuntimeTestInputs.classPath(paths).stream().map(Path::toString).toList()), "app.run_")
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS));
            String text = Files.readString(log).replace("\r\n", "\n");
            assertEquals(0, process.exitValue(), text); assertEquals("42\n", text);
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }
}
