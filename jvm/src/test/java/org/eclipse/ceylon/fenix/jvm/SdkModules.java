package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs.ModuleIdentity;

/** Builds copied SDK consumers with explicit local inputs, never a repository. */
public final class SdkModules {
    static final String VERSION = "1.3.4-SNAPSHOT";
    static final Path SOURCES = Path.of("src/test/resources/sdk-source").toAbsolutePath();
    static final Path OUTPUT = Path.of(System.getProperty("fenix.sdk.output", "build/sdk")).toAbsolutePath();

    static void compile(String module, List<String> imports) throws Exception {
        Path directory = OUTPUT.resolve(module);
        Files.createDirectories(directory);
        Path jar = directory.resolve(module + ".jar");
        Files.deleteIfExists(jar);
        Path source = SOURCES.resolve(module.replace('.', '/'));
        List<Path> files;
        try (var walk = Files.walk(source)) { files = walk.filter(Files::isRegularFile).sorted().toList(); }
        var dependencies = new ArrayList<Path>();
        for (String dependency : imports) {
            Path input = OUTPUT.resolve(dependency).resolve(dependency + ".jar");
            if (!Files.isRegularFile(input)) throw new IOException("Uncompiled SDK dependency: " + dependency);
            dependencies.add(input);
        }
        // The interop module's Java helpers depend only on the pinned language/JDK.
        var javaFiles = files.stream().filter(p -> p.toString().endsWith(".java")).toList();
        Path helpers = directory.resolve("java-classes");
        var identities = new HashMap<Path, ModuleIdentity>();
        if (!javaFiles.isEmpty()) {
            if (Files.exists(helpers)) LegacyCorpusRunner.deleteTree(helpers);
            Files.createDirectories(helpers);
            var args = new ArrayList<>(List.of("--release", "25", "-proc:none", "-implicit:none", "-g", "-classpath",
                    String.join(File.pathSeparator, RuntimeTestInputs.classPath(dependencies).stream().map(Path::toString).toList()),
                    "-d", helpers.toString()));
            javaFiles.forEach(p -> args.add(p.toString()));
            var messages = new ByteArrayOutputStream();
            int code = javax.tools.ToolProvider.getSystemJavaCompiler().run(null, messages, messages, args.toArray(String[]::new));
            Files.writeString(directory.resolve("java.txt"), messages.toString(java.nio.charset.StandardCharsets.UTF_8));
            if (code != 0) throw new IOException("SDK Java helpers failed: " + messages);
            dependencies.add(helpers);
            identities.put(helpers, new ModuleIdentity(module, VERSION));
        }
        var units = new ArrayList<SourceUnit>();
        for (Path file : files) if (file.toString().endsWith(".ceylon")) {
            String relative = SOURCES.relativize(file).toString().replace('\\', '/');
            units.add(new SourceUnit(relative, relative.substring(0, relative.lastIndexOf('/')).replace('/', '.'), Files.readString(file)));
        }
        var result = CeylonJvmCompiler.compileLibrary(units,
                RuntimeTestInputs.libraryOptions(jar, new JavaDependencyInputs(dependencies, identities)));
        Files.writeString(directory.resolve("diagnostics.txt"), result.diagnostics().toString());
        if (!result.successful()) throw new IOException("SDK Ceylon compilation failed: " + result.diagnostics());
        if (!javaFiles.isEmpty()) {
            Path merged = directory.resolve("merged.jar");
            try (var output = new JarOutputStream(Files.newOutputStream(merged)); var input = new JarFile(jar.toFile());
                 var walk = Files.walk(helpers)) {
                for (var entry : input.stream().toList()) {
                    output.putNextEntry(new JarEntry(entry.getName()));
                    try (var stream = input.getInputStream(entry)) { stream.transferTo(output); }
                    output.closeEntry();
                }
                for (Path file : walk.filter(Files::isRegularFile).sorted().toList()) {
                    output.putNextEntry(new JarEntry(helpers.relativize(file).toString().replace('\\', '/')));
                    Files.copy(file, output); output.closeEntry();
                }
            }
            Files.move(merged, jar, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0) { compile(args[0], args.length == 1 || args[1].isEmpty() ? List.of() : List.of(args[1].split(","))); return; }
        Files.createDirectories(OUTPUT);
        var manifest = new StringBuilder();
        var report = new StringBuilder("module\tcompiled\tmilliseconds\n");
        int failures = 0;
        for (String line : Files.readAllLines(Path.of("src/test/resources/sdk-modules.tsv"))) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] fields = line.split("\t", -1);
            if (fields.length != 2 || !fields[0].matches("ceylon(?:\\.[a-z]+)+"))
                throw new IOException("Invalid SDK module recipe: " + line);
            String module = fields[0], imports = fields[1];
            Path directory = OUTPUT.resolve(module); Files.createDirectories(directory);
            Files.deleteIfExists(directory.resolve(module + ".jar"));
            var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin/java").toString(),
                    "-ea", "-Xmx768m", "-Dfile.encoding=UTF-8", "-cp", System.getProperty("java.class.path"),
                    SdkModules.class.getName(), module, imports));
            command.addAll(1, RuntimeTestInputs.comparisonJavaOptions());
            if (System.getProperty("fenix.sdk.output") != null) command.add(1,"-Dfenix.sdk.output="+System.getProperty("fenix.sdk.output"));
            long start = System.nanoTime();
            var process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(directory.resolve("compile.log").toFile()).start();
            int code = process.waitFor();
            long millis = (System.nanoTime() - start) / 1_000_000;
            report.append(module).append('\t').append(code == 0).append('\t').append(millis).append('\n');
            System.out.println(module + ": " + (code == 0 ? "compiled" : "FAILED; see " + directory.resolve("compile.log")) + " (" + millis + " ms)");
            if (code != 0) failures++;
            else manifest.append(module).append('\t').append(VERSION).append('\t')
                    .append(directory.resolve(module + ".jar")).append('\t').append(imports).append('\n');
        }
        Files.writeString(OUTPUT.resolve("inputs.tsv"), manifest);
        Files.writeString(OUTPUT.resolve("results.tsv"), report);
        if (failures != 0) throw new AssertionError(failures + " SDK modules failed; see build/sdk");
    }
}
