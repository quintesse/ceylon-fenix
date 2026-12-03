package org.eclipse.ceylon.fenix.jvm;

import java.io.File;
import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.instruction.InvokeInstruction;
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

    static void assertIterableAbsence(Object stream, boolean admitsEmpty) throws Exception {
        var loader = stream.getClass().getClassLoader();
        var reified = loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType");
        var generic = loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor$Generic");
        var descriptorType = generic.getSuperclass();
        var descriptor = reified.getMethod("$getType$").invoke(reified.cast(stream));
        var absentType = generic.getMethod("getTypeArgument", int.class).invoke(generic.cast(descriptor), 1);
        if (admitsEmpty) {
            assertEquals(true, descriptorType.getMethod("isNull").invoke(absentType));
        } else {
            assertEquals(descriptorType.getField("NothingType").get(null), absentType);
        }
    }

    static List<InvokeInstruction> compiledCalls(Path classes) throws IOException {
        var calls = new ArrayList<InvokeInstruction>();
        try (var files = Files.walk(classes)) {
            for (var file : files.filter(path -> path.toString().endsWith(".class")).toList()) {
                for (var method : ClassFile.of().parse(file).methods()) {
                    if (method.code().isEmpty()) continue;
                    for (var instruction : method.code().orElseThrow()) {
                        if (instruction instanceof InvokeInstruction call) calls.add(call);
                    }
                }
            }
        }
        return calls;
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
        return new JavaDependencyInputs(withSupportJars(inputs.classPath()));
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
        return names.stream().map(name -> directory.resolve(name).toAbsolutePath().normalize()).toList();
    }
}
