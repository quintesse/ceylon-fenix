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
    void annotationsSurviveJavaLegalCarriers(boolean library) throws Exception {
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
            // Guard the precise Java-source legality bug.
            assertFalse(Arrays.stream(module.getFields()).anyMatch(f -> f.getName().equals("example:api-api") || f.getName().equals("example:plain-api")));
            assertTrue(Arrays.stream(module.getField("java$base").getAnnotations()).anyMatch(a -> a.toString().contains("visible import doc")));
            assertTrue(Arrays.stream(module.getField(org.eclipse.ceylon.common.ModuleUtil.importAnnotationFieldName("example:api-api")).getAnnotations())
                    .anyMatch(a -> a.toString().contains("hidden import doc")));
            assertImportMetamodel(loader, binary, "example:api-api", "hidden import doc");
            assertImportMetamodel(loader, binary, "java.base", "visible import doc");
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
    private static void assertImportMetamodel(ClassLoader loader, Path binary, String name, String doc) throws Exception {
        var artifact = loader.loadClass("org.eclipse.ceylon.model.cmr.ArtifactResult");
        Object input = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{artifact}, (proxy, method, args) -> switch(method.getName()) {
            case "name" -> "app"; case "version" -> "1"; case "artifact" -> binary.toFile();
            case "dependencies", "getExclusions" -> List.of(); case "optional", "exported" -> false;
            case "type", "moduleScope", "visibilityType" -> method.getReturnType().getEnumConstants()[0];
            case "hashCode" -> System.identityHashCode(proxy); case "equals" -> proxy == args[0];
            default -> null;
        });
        var metamodel = loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel");
        metamodel.getMethod("loadModule", String.class, String.class, artifact, ClassLoader.class)
                .invoke(null, "app", "1", input, loader);
        Object manager = metamodel.getMethod("getModuleManager").invoke(null);
        Object modules = manager.getClass().getMethod("getModules").invoke(manager);
        var moduleType = loader.loadClass("org.eclipse.ceylon.model.typechecker.model.Module");
        Object app = ((Set<?>) modules.getClass().getMethod("getListOfModules").invoke(modules)).stream()
                .filter(m -> { try { return moduleType.getMethod("getNameAsString").invoke(m).equals("app"); }
                    catch (Exception e) { throw new RuntimeException(e); } }).findFirst().orElseThrow();
        Object dependency = ((List<?>) moduleType.getMethod("getImports").invoke(app)).stream()
                .filter(m -> { try { Object target = m.getClass().getMethod("getModule").invoke(m);
                    return moduleType.getMethod("getNameAsString").invoke(target).equals(name); }
                    catch(Exception e) { throw new RuntimeException(e); } }).findFirst().orElseThrow();
        var moduleImpl = loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ModuleImpl");
        Object declaration = moduleImpl.getConstructor(moduleType).newInstance(app);
        var importImpl = loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.metamodel.decl.ImportImpl");
        Object imported = importImpl.getConstructor(moduleImpl, loader.loadClass("org.eclipse.ceylon.model.typechecker.model.ModuleImport"))
                .newInstance(declaration, dependency);
        var annotations = (Object[]) importImpl.getMethod("$getJavaAnnotations$").invoke(imported);
        assertTrue(Arrays.stream(annotations).anyMatch(a -> a.toString().contains(doc)), Arrays.toString(annotations));
        var annotation = (java.lang.annotation.Annotation) Arrays.stream(annotations)
                .filter(a -> a.toString().contains(doc)).findFirst().orElseThrow();
        assertEquals(true, importImpl.getMethod("$isAnnotated$", Class.class).invoke(imported, annotation.annotationType()));
    }

    @org.junit.jupiter.api.Test void encodingSeparatesPunctuationDollarsAndReservedPrefixes() {
        var names = List.of("a.b", "a$b", "group:artifact", "group:arti-fact", "class", "single",
                "$fenix$import$0061002e0062", "group:arti_fact");
        var fields = names.stream().map(org.eclipse.ceylon.common.ModuleUtil::importAnnotationFieldName).toList();
        assertEquals(names.size(), new HashSet<>(fields).size());
        assertTrue(fields.stream().allMatch(javax.lang.model.SourceVersion::isIdentifier));
    }

    private void run(Path application, List<Path> dependencies, String label) throws Exception {
        var paths = new ArrayList<>(dependencies); paths.add(application);
        Path log = temp.resolve(label + ".log");
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-cp",
                String.join(File.pathSeparator, RuntimeTestInputs.classPath(paths).stream().map(Path::toString).toList()), "app.run_")
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertTrue(process.waitFor(20, TimeUnit.SECONDS));
            String text = Files.readString(log).replace("\r\n", "\n");
            assertEquals(0, process.exitValue(), text); assertEquals("42\n", text);
        } finally { if (process.isAlive()) process.destroyForcibly(); }
    }
}
