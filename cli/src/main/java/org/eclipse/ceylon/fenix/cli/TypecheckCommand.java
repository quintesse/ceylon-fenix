package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;

/** Explicit local sources only. The source root maps packages; it never discovers files. */
public final class TypecheckCommand {
    private static final String USAGE = "Usage: java --class-path \"cli/build/parser/lib/*\" cli/typecheck.java [--ast | --types] [--source-root <directory>] [--java-dependency <jar-or-class-directory>]... <file.ceylon>...\n"
            + "  --ast          Print user ASTs with available semantic annotations (human-readable debugging output).\n"
            + "  --types        Print a compact declaration report from semantic models.\n"
            + "  --source-root  Map relative parent directories to packages; operands remain relative to the working directory.\n"
            + "  --help         Show this help. Checks supplied sources and explicit supported Java binaries; no discovery or code generation.";
    private TypecheckCommand() {}

    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length == 1 && args[0].equals("--help")) { out.println(USAGE); return 0; }
        final List<SourceUnit> sources;
        String outputMode = null;
        var dependencies = new ArrayList<Path>();
        try {
            Path root = null;
            var operands = new ArrayList<String>();
            for (int i = 0; i < args.length; i++) {
                if (args[i].equals("--ast") || args[i].equals("--types")) {
                    if (outputMode != null) throw new IllegalArgumentException("Supply only one output flag, once: --ast or --types");
                    outputMode = args[i];
                } else if (args[i].equals("--java-dependency")) {
                    if (++i == args.length || args[i].startsWith("--")) throw new IllegalArgumentException("Supply --java-dependency with one local path");
                    dependencies.add(JavaDependencyOptions.path(args[i]));
                } else if (args[i].equals("--source-root")) {
                    if (root != null || ++i == args.length) throw new IllegalArgumentException("Supply --source-root once with a directory");
                    root = Path.of(args[i]).toRealPath();
                    if (!Files.isDirectory(root)) throw new IllegalArgumentException("Source root must be a directory");
                } else if (args[i].startsWith("--")) throw new IllegalArgumentException("Unknown option: " + args[i]);
                else operands.add(args[i]);
            }
            sources = SourceInputs.read(operands, root);
        } catch (IOException | IllegalArgumentException e) {
            err.println("Cannot read input: " + ParseCommand.escape(e.toString()));
            err.println(USAGE);
            return 2;
        }
        try {
            var result = CeylonTypechecker.check(sources, new JavaDependencyInputs(dependencies));
            for (var d : result.diagnostics()) err.printf("%s:%s:%s: %s: %s%n",
                    ParseCommand.escape(d.sourceName()), ParseCommand.position(d.line()), ParseCommand.position(d.column()),
                    d.severity().name().toLowerCase(Locale.ROOT), ParseCommand.escape(d.message()));
            if (outputMode != null) out.print(TypecheckReports.render(result, outputMode.equals("--ast")));
            else if (result.successful()) out.println("Typechecked " + result.units().size() + " source file(s) successfully" + (dependencies.isEmpty() ? " (source-only semantics)." : " (explicit Java dependencies)."));
            return result.successful() ? 0 : 1;
        } catch (DependencyInputException e) {
            JavaDependencyOptions.diagnostics(e, err); return 2;
        } catch (IOException e) {
            err.println("Cannot read input: " + ParseCommand.escape(e.toString())); return 2;
        } catch (Exception e) {
            err.println("Internal typechecker failure: " + ParseCommand.escape(e.toString()));
            var trace = new StringWriter();
            e.printStackTrace(new PrintWriter(trace));
            err.println(ParseCommand.escape(trace.toString()));
            return 3;
        }
    }
}
