package org.eclipse.ceylon.fenix.cli;

import java.io.File;
import java.util.*;
import org.eclipse.ceylon.common.tool.*;
import org.eclipse.ceylon.compiler.java.runtime.tools.*;

@Summary("Compiles local Ceylon sources to ordinary module JARs")
@Description("Compile the given modules or source files with the installed runtime and stock JDK 25 javac. "
        + "With no operands, compile all source modules. Outputs are `<module>.jar` (`default.jar` for the default module). "
        + "All dependencies must be supplied locally; nothing is downloaded.")
public final class CeylonCompileTool extends LocalInputsTool {
    private List<File> source = List.of(new File("source"));
    private File output = new File("modules");
    private String encoding = "UTF-8";
    private List<String> operands = List.of();
    @OptionArgument(argumentName="directory")
    @Description("Source root; repeat for multiple roots. Default: source.")
    public void setSource(List<File> value) { source = value; }
    @OptionArgument(argumentName="directory")
    @Description("Output directory for module JARs. Default: modules. Existing JARs are replaced only after successful compilation.")
    public void setOut(File value) { output = value; }
    @OptionArgument(argumentName="charset")
    @Description("Source encoding. Default: UTF-8.")
    public void setEncoding(String value) { encoding = value; }
    @Argument(argumentName="module-or-file", multiplicity="*")
    public void setOperands(List<String> value) { operands = value; }
    @Override public void run() {
        var options = new CompilerOptions();
        options.setWorkingDirectory(validCwd()); options.setSourcePath(source);
        options.setOutputDirectory(output); options.setEncoding(encoding);
        options.setClassPath(paths(classPaths).stream().map(java.nio.file.Path::toFile).toList());
        options.setModulePath(paths(modulePaths).stream().map(java.nio.file.Path::toFile).toList());
        for (String operand : operands) {
            if (operand.endsWith(".ceylon") || operand.endsWith(".java")) options.addFile(new File(operand));
            else options.addModule(operand);
        }
        boolean success = CeylonToolProvider.getCompiler().compile(options, new CompilationListener() {
            @Override public void error(File file, long line, long column, String message) { diagnostic("error", file, line, column, message); }
            @Override public void warning(File file, long line, long column, String message) { diagnostic("warning", file, line, column, message); }
            @Override public void moduleCompiled(String name, String version) {
                System.out.println("Compiled " + name + "/" + version + " -> " + applyCwd(output).toPath().resolve(name + ".jar"));
            }
        });
        if (!success) throw new ToolError("Compilation failed", 1) {};
    }
    private static void diagnostic(String severity, File file, long line, long column, String message) {
        if (file != null) System.err.print(file + ":" + line + ":" + column + ": ");
        System.err.println(severity + ": " + message);
    }
}
