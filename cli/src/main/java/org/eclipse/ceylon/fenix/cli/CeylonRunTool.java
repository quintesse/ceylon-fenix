package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.common.JVMModuleUtil;
import org.eclipse.ceylon.common.tool.*;
import org.eclipse.ceylon.compiler.java.runtime.tools.RuntimeLayout;
import org.eclipse.ceylon.model.loader.LocalArtifactMetadata;

@Summary("Runs a compiled module with the installed runtime")
@Description("Run `<module>[/<version>] [arguments...]`. Options precede the module; all following arguments, "
        + "including switches, reach the program unchanged. Uses the module path by default, or the classpath "
        + "with `--classpath-mode`. The unnamed `default` module always uses the classpath. "
        + "The default local module path is `modules`.")
public final class CeylonRunTool extends LocalInputsTool {
    private boolean classpathMode;
    private String function, module;
    private List<String> arguments = List.of();
    @Option(longName="classpath-mode")
    @Description("Run all supplied inputs on the classpath.")
    public void setClasspathMode(boolean value) { classpathMode = value; }
    @OptionArgument(longName="run", argumentName="function")
    @Description("Function to run (default: run). Accepts a name in the module's root package or package::function.")
    public void setRun(String value) { function = value; }
    @Argument(argumentName="module", multiplicity="1")
    public void setModule(String value) { module = value; }
    @Argument(argumentName="arguments", multiplicity="*", order=1)
    public void setArguments(List<String> value) { arguments = value; }
    @Override public void run() throws Exception {
        String[] parts = module.split("/", -1);
        if (parts.length > 2 || parts[0].isBlank() || parts.length == 2 && parts[1].isBlank())
            throw new ToolUsageError("Expected module[/version]");
        String name = parts[0]; String version = parts.length == 2 ? parts[1] : null;
        var runtime = RuntimeLayout.read(null);
        var cp = new LinkedHashSet<Path>(paths(classPaths));
        var mp = new LinkedHashSet<Path>(RuntimeLayout.moduleInputs(paths(modulePaths)));
        if (classPaths.isEmpty() && modulePaths.isEmpty()) mp.addAll(RuntimeLayout.moduleInputs(List.of(applyCwd(new File("modules")).toPath())));
        var all = new LinkedHashSet<Path>(mp); all.addAll(cp);
        Path target = null; String javaModule = null;
        for (Path input : all) {
            var facts = LocalArtifactMetadata.read(input, null);
            // Match the compiler's metadata-based path classification. Even an input
            // supplied with -cp may have a named/automatic identity required by JPMS.
            if (!classpathMode && !name.equals("default")) {
                if (facts.descriptor() != null) { mp.add(input); cp.remove(input); }
                else { cp.add(input); mp.remove(input); }
            }
            boolean match = facts.ceylonModules().stream().anyMatch(i -> i.name().equals(name) && (version == null || version.equals(i.version())));
            if (name.equals("default")) match = facts.ceylonModules().isEmpty() && hasDefaultEntry(input, function);
            if (match) {
                if (target != null) throw new ToolUsageError("Multiple artifacts provide module " + module);
                target = input; javaModule = facts.descriptor() == null ? null : facts.descriptor().name();
            }
        }
        if (target == null) throw new ToolUsageError("Module not present on the explicit paths: " + module);
        String runnable = function;
        if (runnable != null && !runnable.contains(".") && !runnable.contains("::") && !name.equals("default")) runnable = name + "::" + runnable;
        String main = JVMModuleUtil.javaClassNameFromCeylon(name, runnable);
        var command = new ArrayList<String>();
        command.add(Path.of(System.getProperty("java.home"), "bin", File.separatorChar == '\\' ? "java.exe" : "java").toString());
        // The application inherits these streams; use their actual character encodings too.
        command.add("-Dstdout.encoding=" + System.out.charset().name());
        command.add("-Dstderr.encoding=" + System.err.charset().name());
        if (classpathMode || name.equals("default")) {
            all.addAll(runtime.jars()); command.addAll(List.of("-cp", joined(all), main));
        } else {
            if (javaModule == null) throw new ToolUsageError("Module has no Java module descriptor; use --classpath-mode: " + module);
            mp.add(target); cp.remove(target); mp.addAll(runtime.jars());
            command.addAll(List.of("--module-path", joined(mp), "--add-modules", "ALL-MODULE-PATH"));
            if (!cp.isEmpty()) command.addAll(List.of("--class-path", joined(cp), "--add-reads", javaModule + "=ALL-UNNAMED"));
            command.addAll(List.of("-m", javaModule + "/" + main));
        }
        command.addAll(arguments);
        var process = new ProcessBuilder(command).directory(validCwd()).inheritIO().start();
        int exit;
        try { exit = process.waitFor(); }
        catch (InterruptedException e) { process.destroy(); Thread.currentThread().interrupt(); throw e; }
        if (exit != 0) throw new ToolError("Program exited with code " + exit, exit) {};
    }
    private static String joined(Collection<Path> paths) {
        return String.join(File.pathSeparator, paths.stream().map(p -> p.toAbsolutePath().normalize().toString()).toList());
    }
    private static boolean hasDefaultEntry(Path input, String function) throws IOException {
        String entry = JVMModuleUtil.javaClassNameFromCeylon("default", function).replace('.', '/') + ".class";
        if (Files.isDirectory(input)) return Files.isRegularFile(input.resolve(entry));
        try (var jar = new java.util.jar.JarFile(input.toFile())) { return jar.getEntry(entry) != null; }
    }
}
