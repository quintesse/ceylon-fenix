package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.tree.TreeUtil;
import org.eclipse.ceylon.fenix.interop.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.jvm.*;

/** Source-launch command; all semantic/backend work belongs to the libraries. */
public final class CompileCommand {
    private static final String USAGE = "Usage: compile.java --out <new-directory> --entry <function-or-package::function> [--source-root <directory>] [--java-dependency <jar-or-class-directory>]... --language-runtime <runtime.jar> <file.ceylon>..."
            + "\ncompile.java --library --out <new.jar> --source-root <directory> [--java-dependency <jar-or-class-directory>]... --language-runtime <runtime.jar> <file.ceylon>..."
            + "\ncompile.java --help";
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
            if (libraryOptions == null) sources = applicationModule(sources, options.entryPoint());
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
        } catch (InvalidModule e) {
            err.println(ParseCommand.escape(e.getMessage())); return 1;
        } catch (IOException e) {
            err.println("Cannot write output: " + ParseCommand.escape(e.toString())); return 2;
        } catch (Exception e) {
            err.println("Internal JVM compiler failure: " + ParseCommand.escape(e.toString()));
            var trace = new StringWriter(); e.printStackTrace(new PrintWriter(trace));
            err.println(ParseCommand.escape(trace.toString())); return 3;
        }
    }
    private static List<SourceUnit> applicationModule(List<SourceUnit> sources, EntryPoint entry) throws InvalidModule {
        var descriptors = sources.stream()
                .filter(s -> Path.of(s.sourceName()).getFileName().toString().equals("module.ceylon")).toList();
        if (descriptors.isEmpty()) return sources;
        var source = descriptors.getFirst();
        var parsed = CeylonParserFacade.parse(source.sourceName(), source.source());
        if (!parsed.diagnostics().isEmpty()) {
            var diagnostic = parsed.diagnostics().getFirst();
            throw new InvalidModule(source.sourceName() + ":" + ParseCommand.position(diagnostic.line()) + ":"
                    + ParseCommand.position(diagnostic.column()) + ": error: " + diagnostic.message());
        }
        var root = parsed.compilationUnit();
        if (descriptors.size() != 1 || root.getModuleDescriptors().size() != 1
                || !root.getPackageDescriptors().isEmpty() || !root.getDeclarations().isEmpty()
                || !root.getCompilerAnnotations().isEmpty() || !root.getImportList().getImports().isEmpty())
            throw invalidModule(source, "expected one descriptor-only application module");
        var module = root.getModuleDescriptors().getFirst();
        var name = module.getImportPath() == null ? "" : TreeUtil.formatPath(module.getImportPath().getIdentifiers());
        var imports = module.getImportModuleList();
        if (name.isEmpty() || !name.equals(source.packageName()) || module.getNamespace() != null
                || module.getGroupQuotedLiteral() != null || module.getGroupImportPath() != null
                || module.getArtifact() != null || module.getClassifier() != null
                || !module.getCompilerAnnotations().isEmpty() || !module.getAnnotationList().getAnnotations().isEmpty()
                || module.getAnnotationList().getAnonymousAnnotation() != null
                || !imports.getConstants().isEmpty() || !imports.getImportModules().isEmpty())
            throw invalidModule(source, "expected an unannotated local module with no imports and a matching source directory");
        var initialName = module.getImportPath().getIdentifiers().getFirst().getText();
        if (initialName.equals("default") || name.equals("ceylon"))
            throw invalidModule(source, "reserved module name: '" + initialName + "'");
        if (initialName.equals("java") || initialName.equals("javax"))
            throw invalidModule(source, "unsupported module name: this namespace is used by Java platform modules");
        var version = module.getVersion() == null ? "" : module.getVersion().getText();
        if (version.length() <= 2 || version.charAt(0) != '"')
            throw invalidModule(source, "expected a nonempty double-quoted module version");
        if (version.codePoints().anyMatch(Character::isWhitespace))
            throw invalidModule(source, "module version may not contain whitespace");
        var bodies = sources.stream().filter(s -> s != source).toList();
        if (bodies.isEmpty() || !insideModule(entry.packageName(), name)
                || bodies.stream().anyMatch(s -> !insideModule(s.packageName(), name)))
            throw invalidModule(source, "application sources and entry must belong to " + name);
        return bodies;
    }

    private static boolean insideModule(String pkg, String module) {
        return pkg.equals(module) || pkg.startsWith(module + ".");
    }

    private static InvalidModule invalidModule(SourceUnit source, String message) {
        return new InvalidModule(source.sourceName() + ":1:1: error: " + message);
    }

    private static final class InvalidModule extends Exception {
        InvalidModule(String message) { super(message); }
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
