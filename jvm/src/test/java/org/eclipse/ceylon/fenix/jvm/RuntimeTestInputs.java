package org.eclipse.ceylon.fenix.jvm;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import static org.junit.jupiter.api.Assertions.assertEquals;

final class RuntimeTestInputs {
    private static final List<Path> RUNTIME = runtimeJars();

    private RuntimeTestInputs() {}

    static Path language() {
        return RUNTIME.getFirst();
    }

    static void assertLanguageOrigin(Class<?> owner) throws Exception {
        var source = owner.getProtectionDomain().getCodeSource().getLocation();
        assertEquals(language().toRealPath(), Path.of(source.toURI()).toRealPath(), owner::getName);
    }

    static JvmCompileOptions options(EntryPoint entry, Path output) {
        return options(entry, output, JavaDependencyInputs.empty());
    }

    static JvmCompileOptions options(EntryPoint entry, Path output, JavaDependencyInputs dependencies) {
        return new JvmCompileOptions(entry, output, withRuntime(dependencies), language());
    }

    static JvmLibraryCompileOptions libraryOptions(Path output) {
        return libraryOptions(output, JavaDependencyInputs.empty());
    }

    static JvmLibraryCompileOptions libraryOptions(Path output, JavaDependencyInputs dependencies) {
        return new JvmLibraryCompileOptions(output, withRuntime(dependencies), language());
    }

    private static JavaDependencyInputs withRuntime(JavaDependencyInputs inputs) {
        return new JavaDependencyInputs(withSupportJars(inputs.classPath()), inputs.modules());
    }

    private static List<Path> withSupportJars(List<Path> inputs) {
        var files = new ArrayList<>(RUNTIME.subList(1, RUNTIME.size()));
        files.addAll(inputs);
        return files;
    }

    static List<Path> classPath(List<Path> application) {
        var files = new ArrayList<>(application);
        files.addAll(RUNTIME);
        return files;
    }

    static String classPath(String application) {
        var entries = new ArrayList<>(List.of(application));
        RUNTIME.forEach(path -> entries.add(path.toString()));
        return String.join(File.pathSeparator, entries);
    }

    static List<String> comparisonJavaOptions() {
        var result = new ArrayList<String>();
        for (String key : List.of("fenix.language.runtime", "fenix.language.comparison.sha256"))
            if (System.getProperty(key) != null) result.add("-D" + key + "=" + System.getProperty(key));
        return result;
    }

    static URLClassLoader loader(Path... application) throws Exception {
        var paths = classPath(List.of(application));
        var urls = new URL[paths.size()];
        for (int i = 0; i < urls.length; i++) urls[i] = paths.get(i).toUri().toURL();
        return new URLClassLoader(urls, ClassLoader.getPlatformClassLoader());
    }

    private static List<Path> runtimeJars() {
        var configured = System.getenv("FENIX_BOOTSTRAP_LIB");
        var localData = System.getenv("LOCALAPPDATA");
        var directory = configured != null && !configured.isBlank() ? Path.of(configured)
                : localData == null ? null : Path.of(localData, "ceylon-fenix", "bootstrap", "060c4faecb", "lib");
        var names = List.of("ceylon.language-1.3.4-SNAPSHOT.jar", "org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar",
                "org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar");
        if (directory == null || names.stream().anyMatch(name -> !Files.isRegularFile(directory.resolve(name)))) {
            throw new IllegalStateException("Provision the pinned upstream JARs and set FENIX_BOOTSTRAP_LIB. "
                    + "See docs/usage/jvm-execution.md.");
        }
        var result = new ArrayList<>(names.stream().map(name -> directory.resolve(name).toAbsolutePath().normalize()).toList());
        if (System.getProperty("fenix.language.runtime") != null)
            result.set(0, Path.of(System.getProperty("fenix.language.runtime")).toAbsolutePath().normalize());
        return List.copyOf(result);
    }
}
