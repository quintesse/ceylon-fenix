package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.jvm.*;

/** Test adapter for explicit compiler API input and diagnostic fixtures. */
public final class CompileCommand {
    private static final String USAGE = "Usage: compiler-fixture --out <new-directory> --entry <function-or-package::function> [--source-root <directory>] [--java-dependency <jar-or-class-directory>]... --language-runtime <runtime.jar> <file.ceylon>..."
            + "\ncompiler-fixture --library --out <new.jar> --source-root <directory> [--java-dependency <jar-or-class-directory>]... --language-runtime <runtime.jar> <file.ceylon>..."
            + "\ncompiler-fixture --help";
    private CompileCommand() {}
    public static int run(String[] args, PrintStream out, PrintStream err) {
        return run(args, out, err, CeylonJvmCompiler::compile);
    }
    @FunctionalInterface interface Compiler {
        JvmCompileResult compile(List<SourceUnit> sources, JvmCompileOptions options) throws IOException;
    }
    // Invocation-local seam verifies exception classification without mutable global hooks.
    static int run(String[] args, PrintStream out, PrintStream err, Compiler compiler) {
        return run(args, out, err, compiler, CeylonJvmCompiler::compileLibrary);
    }
    @FunctionalInterface interface LibraryCompiler {
        JvmCompileResult compile(List<SourceUnit> sources, JvmLibraryCompileOptions options) throws IOException;
    }
    static int run(String[] args, PrintStream out, PrintStream err, Compiler compiler, LibraryCompiler libraryCompiler) {
        if (args.length == 1 && args[0].equals("--help")) { out.println(USAGE); return 0; }
        List<SourceUnit> sources;
        JvmCompileOptions options = null;
        JvmLibraryCompileOptions libraryOptions = null;
        try {
            var flags = new HashMap<String, String>();
            var dependencies = new ArrayList<Path>();
            var operands = new ArrayList<String>();
            boolean library = false;
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                if (arg.equals("--library")) {
                    if (library) throw new IllegalArgumentException("Supply --library once");
                    library = true;
                } else if (arg.equals("--java-dependency")) {
                    if (++i == args.length || args[i].startsWith("--")) throw new IllegalArgumentException("Supply --java-dependency with one local path");
                    dependencies.add(JavaDependencyOptions.path(args[i]));
                } else if (arg.startsWith("--")) {
                    if (!Set.of("--out", "--entry", "--source-root", "--language-runtime").contains(arg))
                        throw new IllegalArgumentException("Unknown option: " + arg);
                    if (flags.containsKey(arg) || ++i == args.length || args[i].startsWith("--"))
                        throw new IllegalArgumentException("Supply " + arg + " once with an operand");
                    flags.put(arg, args[i]);
                } else operands.add(arg);
            }
            if (library && flags.containsKey("--entry"))
                throw new IllegalArgumentException("Choose either --library or --entry");
            if (!flags.containsKey("--out") || !library && !flags.containsKey("--entry"))
                throw new IllegalArgumentException(library ? "--out is required with --library" : "--out and --entry are required");
            if (library && !flags.containsKey("--source-root"))
                throw new IllegalArgumentException("--source-root is required with --library");
            Path root = flags.containsKey("--source-root") ? Path.of(flags.get("--source-root")).toRealPath() : null;
            if (root != null && !Files.isDirectory(root)) throw new IllegalArgumentException("Source root must be a directory");
            sources = SourceInputs.read(operands, root);
            EntryPoint entry = library ? null : applicationEntry(flags.get("--entry"));
            Path output = Path.of(flags.get("--out")).toAbsolutePath().normalize();
            if (Files.exists(output, LinkOption.NOFOLLOW_LINKS))
                throw new FileAlreadyExistsException(output.toString());
            // Resolve existing ancestors, including symlinks, before checking containment.
            Path ancestor = output;
            while (ancestor != null && !Files.exists(ancestor, LinkOption.NOFOLLOW_LINKS)) ancestor = ancestor.getParent();
            if (ancestor == null) throw new IllegalArgumentException("Invalid output path");
            Path canonical = ancestor.toRealPath().resolve(ancestor.relativize(output)).normalize();
            for (var operand : operands) {
                Path input = Path.of(operand).toRealPath();
                if (input.startsWith(canonical) || canonical.startsWith(input))
                    throw new IllegalArgumentException("Output overlaps source input: " + operand);
            }
            Path runtime = flags.containsKey("--language-runtime")
                    ? JavaDependencyOptions.path(flags.get("--language-runtime"), "--language-runtime", "language runtime JAR") : null;
            if (runtime == null) throw new IllegalArgumentException("Supply --language-runtime with the pinned language JAR");
            var javaInputs = new JavaDependencyInputs(dependencies);
            if (library) {
                if (!canonical.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                    throw new IllegalArgumentException("Library output requires a .jar path");
                libraryOptions = new JvmLibraryCompileOptions(canonical, javaInputs, runtime);
            } else options = new JvmCompileOptions(entry, canonical, javaInputs, runtime);
        } catch (IOException | IllegalArgumentException e) {
            err.println("Cannot compile input: " + ParseCommand.escape(e.toString())); err.println(USAGE); return 2;
        }
        try {
            var result = libraryOptions == null ? compiler.compile(sources, options)
                    : libraryCompiler.compile(sources, libraryOptions);
            for (var d : result.diagnostics()) err.printf("%s:%s:%s: %s: %s%n",
                    ParseCommand.escape(d.sourceName()), ParseCommand.position(d.line()), ParseCommand.position(d.column()),
                    d.severity().name().toLowerCase(Locale.ROOT), ParseCommand.escape(d.message()));
            if (!result.successful()) return 1;
            if (libraryOptions == null)
                out.println("Compiled to " + ParseCommand.escape(options.outputDirectory().toString())
                        + "; main class: " + result.mainClass());
            else out.println("Compiled library to " + ParseCommand.escape(result.artifacts().getFirst().toString()));
            return 0;
        } catch (DependencyInputException e) {
            JavaDependencyOptions.diagnostics(e, err); return 2;
        } catch (IOException e) {
            err.println("Cannot write output: " + ParseCommand.escape(e.toString())); return 2;
        } catch (Exception e) {
            err.println("Internal JVM compiler failure: " + ParseCommand.escape(e.toString()));
            var trace = new StringWriter(); e.printStackTrace(new PrintWriter(trace));
            err.println(ParseCommand.escape(trace.toString())); return 3;
        }
    }
    private static EntryPoint applicationEntry(String name) {
        String[] entry = name.split("::", -1);
        if (entry.length > 2 || entry[entry.length - 1].isBlank())
            throw new IllegalArgumentException("Invalid entry: " + name);
        String pkg = entry.length == 1 ? "" : entry[0];
        CeylonTypechecker.validatePackageName(pkg);
        return new EntryPoint(pkg, entry[entry.length - 1]);
    }
}
