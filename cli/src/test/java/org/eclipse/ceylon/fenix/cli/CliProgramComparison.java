package org.eclipse.ceylon.fenix.cli;

import org.eclipse.ceylon.fenix.jvm.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;

/** Opt-in behavior comparison; neither the product CLI nor its backend is switched. */
public final class CliProgramComparison {
    static final Path INPUT = Path.of("build/resources/test/programs").toAbsolutePath().normalize();
    static final Path OUTPUT = Path.of("build/cli-programs").toAbsolutePath();
    record Run(List<String> arguments, String expected, String comparison) {}
    record Program(String id, String files, String root, String entry, String prerequisites, List<Run> runs) {}

    static List<Program> programs() throws IOException {
        var programs = new LinkedHashMap<String, Program>();
        for (String line : Files.readAllLines(Path.of("src/test/resources/programs/manifest.tsv"))) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t", -1);
            if (f.length != 9 || !f[0].matches("[a-z0-9-]+")) throw new IOException("Invalid CLI comparison row: " + line);
            var program = programs.computeIfAbsent(f[0], id -> new Program(id, f[1], f[2], f[3], f[7], new ArrayList<>()));
            if (!program.files.equals(f[1]) || !program.root.equals(f[2]) || !program.entry.equals(f[3]) || !program.prerequisites.equals(f[7]))
                throw new IOException("Inconsistent CLI comparison inputs: " + f[0]);
            var arguments = f[4].isEmpty() ? List.<String>of() : Arrays.stream(f[4].split("\\|", -1)).map(CliProgramComparison::unescape).toList();
            String expected;
            if (f[5].startsWith("@")) {
                var oracle = new StringBuilder();
                for (String file : f[5].substring(1).split(",")) oracle.append(Files.readString(INPUT.resolve(file)));
                expected = oracle.toString();
            } else expected = unescape(f[5]);
            if (!Set.of("exact", "sorted", "head3").contains(f[6])) throw new IOException("Invalid comparison: " + f[6]);
            program.runs.add(new Run(arguments, expected.replace("\r\n", "\n"), f[6]));
        }
        if (programs.isEmpty()) throw new IOException("Empty CLI program manifest");
        return List.copyOf(programs.values());
    }
    static String unescape(String text) {
        var result = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != '\\') result.append(c);
            else switch (text.charAt(++i)) {
                case 'n' -> result.append('\n'); case 't' -> result.append('\t');
                case '\\' -> result.append('\\'); case 'e' -> { }
                default -> throw new IllegalArgumentException("Invalid manifest escape: " + text);
            }
        }
        return result.toString();
    }

    static List<Path> prerequisites(Program program, Path stage, String backend) throws Exception {
        var artifacts = new ArrayList<Path>();
        if (program.prerequisites.isEmpty()) return artifacts;
        int index = 0;
        for (String specification : program.prerequisites.split(";")) {
            String[] fields = specification.split("@", -1);
            Path output = stage.resolve("prerequisite-" + index++ + (fields[0].equals("lib") ? ".jar" : ""));
            var diagnostics = new ByteArrayOutputStream();
            int code;
            if (fields[0].equals("lib")) {
                var args = new ArrayList<>(List.of("--library", "--out", output.toString(), "--source-root", INPUT.resolve(fields[1]).toString(),
                        "--language-runtime", runtimeJars().getFirst().toString()));
                for (Path jar : runtimeJars().subList(1, 3)) args.addAll(List.of("--java-dependency", jar.toString()));
                for (String file : fields[2].split(",")) args.add(INPUT.resolve(file).toString());
                for (Path artifact : artifacts) args.addAll(List.of("--java-dependency", artifact.toString()));
                code = CompileCommand.run(args.toArray(String[]::new), new PrintStream(diagnostics), new PrintStream(diagnostics),
                        backend.equals("transformer") ? TransformerJvmCompiler::compile : CeylonJvmCompiler::compile,
                        backend.equals("transformer") ? TransformerJvmCompiler::compileLibrary : CeylonJvmCompiler::compileLibrary);
            } else if (fields[0].equals("java")) {
                Files.createDirectories(output);
                var paths = new ArrayList<Path>(runtimeJars()); paths.addAll(artifacts);
                var args = new ArrayList<>(List.of("--release", "25", "-proc:none", "-implicit:none", "-classpath",
                        String.join(File.pathSeparator, paths.stream().map(Path::toString).toList()), "-d", output.toString()));
                for (String file : fields[1].split(",")) args.add(INPUT.resolve(file).toString());
                code = javax.tools.ToolProvider.getSystemJavaCompiler().run(null, diagnostics, diagnostics, args.toArray(String[]::new));
            } else throw new IOException("Unknown prerequisite: " + specification);
            if (code != 0) throw new IOException("prerequisite " + specification + ": " + diagnostics.toString(java.nio.charset.StandardCharsets.UTF_8));
            artifacts.add(output);
        }
        return artifacts;
    }

    static void copyClasses(Path input, Path output) throws IOException {
        if (Files.isDirectory(input)) {
            try (var files = Files.walk(input)) {
                for (Path file : files.filter(p -> p.toString().endsWith(".class")).toList()) {
                    Path target = output.resolve(input.relativize(file)); Files.createDirectories(target.getParent()); Files.copy(file, target);
                }
            }
        } else try (var jar = new java.util.jar.JarFile(input.toFile())) {
            for (var entry : jar.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                Path target = output.resolve(entry.getName()).normalize();
                if (!target.startsWith(output)) throw new IOException("Invalid fixture entry: " + entry.getName());
                Files.createDirectories(target.getParent()); try (var stream = jar.getInputStream(entry)) { Files.copy(stream, target); }
            }
        }
    }

    static List<SourceUnit> sources(Program program) throws IOException {
        var sources = new ArrayList<SourceUnit>();
        Path root = program.root.equals("-") ? INPUT : INPUT.resolve(program.root).normalize();
        for (String name : program.files.split(",")) {
            Path file = INPUT.resolve(name).normalize();
            if (!file.startsWith(root) || !root.startsWith(INPUT)) throw new IOException("Invalid program source: " + name);
            String relative = root.relativize(file).toString().replace('\\', '/');
            int slash = relative.lastIndexOf('/');
            String pkg = slash < 0 ? "" : relative.substring(0, slash).replace('/', '.');
            sources.add(new SourceUnit(relative, pkg, Files.readString(file)));
        }
        if (program.id.equals("comparable")) {
            // Same assembly as CompileCommandTest.isolatedComparableUnitAndRejectedPublication.
            String base = sources.getFirst().source().replace("shared void run() {", "shared void run() { practicalRun(); protocolRun();");
            String number = Files.readString(INPUT.resolve("practical-numbers/run.ceylon"))
                    .replace("import ceylon.language { add=plus, multiply=times }", "")
                    .replace("shared void run() {", "void practicalRun() {");
            String protocol = Files.readString(INPUT.resolve("protocols/run.ceylon"))
                    .replace("shared void run() {", "void protocolRun() {")
                    .replace("class Whole", "class ProtocolWhole").replace("Whole", "ProtocolWhole").replace("ProtocolProtocolWhole", "ProtocolWhole");
            sources.set(0, new SourceUnit(sources.getFirst().sourceName(), "", base + number + protocol));
        }
        return sources;
    }

    static void execute(Program program, String backend, Path directory) throws Exception {
        Files.createDirectories(directory);
        var status = new Properties();
        boolean compiled = false, ran = false, passed = false;
        String cause = "";
        try {
            Path stage = Files.createTempDirectory(directory, "compilation-");
            Path output = stage.resolve("output");
            boolean libraryCheck = program.entry.startsWith("java:");
            var artifacts = prerequisites(program, stage, backend);
            JvmCompileResult result;
            if (libraryCheck) {
                result = new JvmCompileResult(true, List.of(), program.entry.substring(5), artifacts);
                compiled = true;
            } else {
                var inputs = sources(program);
                Path sourceRoot = Files.createDirectory(stage.resolve("sources"));
                var arguments = new ArrayList<String>(List.of("--out", output.toString(),
                        "--entry", program.entry, "--language-runtime", runtimeJars().getFirst().toString()));
                if (!program.root.equals("-")) arguments.addAll(List.of("--source-root", sourceRoot.toString()));
                for (var dependency : runtimeJars().subList(1, 3)) {
                    arguments.add("--java-dependency"); arguments.add(dependency.toString());
                }
                for (var artifact : artifacts) if (Files.isDirectory(artifact)) arguments.addAll(List.of("--java-dependency", artifact.toString()));
                for (var source : inputs) {
                    Path file = sourceRoot.resolve(source.sourceName());
                    Files.createDirectories(file.getParent()); Files.writeString(file, source.source());
                    arguments.add(file.toString());
                }
                var captured = new JvmCompileResult[1];
                var compilerOut = new ByteArrayOutputStream(); var compilerErr = new ByteArrayOutputStream();
                int code;
                try (var out = new PrintStream(compilerOut, true, java.nio.charset.StandardCharsets.UTF_8);
                     var err = new PrintStream(compilerErr, true, java.nio.charset.StandardCharsets.UTF_8)) {
                    code = CompileCommand.run(arguments.toArray(String[]::new), out, err, (batch, options) -> {
                        captured[0] = backend.equals("transformer") ? TransformerJvmCompiler.compile(batch, options) : CeylonJvmCompiler.compile(batch, options);
                        return captured[0];
                    });
                }
                result = captured[0];
                String diagnostics = compilerErr.toString(java.nio.charset.StandardCharsets.UTF_8);
                Files.writeString(directory.resolve("diagnostics.txt"), diagnostics);
                compiled = code == 0 && result != null && result.successful();
                if (!compiled) cause = diagnostics;
            }
            if (compiled) {
                boolean replay = program.id.equals("float-replay") || program.id.equals("byte-replay");
                if (replay) for (Path artifact : artifacts) copyClasses(artifact, output.resolve("classes"));
                int index = 0;
                for (var run : program.runs) {
                    var command = javaCommand();
                    command.add("-Dfenix.replay.application=" + output.resolve("classes"));
                    command.add("-Dfenix.replay.runtime=" + runtimeJars().getFirst());
                    command.add("-cp"); command.add(runtimeClassPath(output.resolve("classes"))
                            + (replay || artifacts.isEmpty() ? "" : File.pathSeparator
                            + String.join(File.pathSeparator, artifacts.stream().map(Path::toString).toList())));
                    command.add(result.mainClass());
                    for (String argument : run.arguments) {
                        if (argument.equals("$runtime")) command.add(runtimeJars().getFirst().toString());
                        else if (argument.equals("$common")) command.add(runtimeJars().get(1).toString());
                        else if (argument.equals("$model")) command.add(runtimeJars().get(2).toString());
                        else if (argument.matches("\\$artifact[0-9]+")) command.add(artifacts.get(Integer.parseInt(argument.substring(9))).toString());
                        else command.add(argument);
                    }
                    Path stdout = directory.resolve("run-" + index + ".out"), stderr = directory.resolve("run-" + index++ + ".err");
                    var process = new ProcessBuilder(command).redirectOutput(stdout.toFile()).redirectError(stderr.toFile()).start();
                    try {
                        if (!process.waitFor(30, TimeUnit.SECONDS)) throw new TimeoutException("Runtime timed out");
                        ran = true;
                        String actual = Files.readString(stdout).replace("\r\n", "\n");
                        var expectedLines = run.expected.lines().toList(); var actualLines = actual.lines().toList();
                        boolean matches = switch (run.comparison) {
                            case "sorted" -> expectedLines.stream().sorted().toList().equals(actualLines.stream().sorted().toList());
                            case "head3" -> actualLines.size() == expectedLines.size() && actualLines.size() >= 3
                                    && actualLines.subList(0, 3).stream().sorted().toList().equals(expectedLines.subList(0, 3))
                                    && actualLines.subList(3, actualLines.size()).equals(expectedLines.subList(3, expectedLines.size()));
                            default -> run.expected.equals(actual);
                        };
                        if (process.exitValue() != 0 || Files.size(stderr) != 0) {
                            cause = "runtime: exit " + process.exitValue() + "; " + Files.readString(stderr); break;
                        }
                        if (!matches) { cause = "stdout mismatch; expected " + run.expected + "; actual " + actual; break; }
                    } finally { kill(process); }
                }
                passed = cause.isEmpty();
            }
        } catch (Throwable failure) {
            cause = failure.toString();
            var detail = new StringWriter(); failure.printStackTrace(new PrintWriter(detail));
            Files.writeString(directory.resolve("failure.txt"), detail.toString());
        }
        status.setProperty("compiled", "" + compiled); status.setProperty("ran", "" + ran); status.setProperty("passed", "" + passed);
        status.setProperty("cause", cause);
        try (var stream = Files.newOutputStream(directory.resolve("result.properties"))) { status.store(stream, program.id + " " + backend); }
    }

    private static List<Path> runtimeJars() {
        String configured = System.getenv("FENIX_BOOTSTRAP_LIB");
        Path directory = configured == null || configured.isBlank()
                ? Path.of(System.getenv("LOCALAPPDATA"), "ceylon-fenix", "bootstrap", "060c4faecb", "lib") : Path.of(configured);
        return List.of(directory.resolve("ceylon.language-1.3.4-SNAPSHOT.jar"),
                directory.resolve("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar"), directory.resolve("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar"));
    }
    private static String runtimeClassPath(Path application) {
        var paths = new ArrayList<String>(); paths.add(application.toString());
        runtimeJars().forEach(p -> paths.add(p.toString())); return String.join(File.pathSeparator, paths);
    }
    private static ArrayList<String> javaCommand() {
        return new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-ea", "-Xmx768m", "-Dfile.encoding=UTF-8"));
    }
    private static void kill(Process process) {
        if (process != null && process.isAlive()) { process.descendants().forEach(ProcessHandle::destroyForcibly); process.destroyForcibly(); }
    }

    public static void main(String[] args) throws Exception {
        var programs = programs();
        if (args.length > 0) {
            var program = programs.stream().filter(p -> p.id.equals(args[1])).findFirst().orElseThrow();
            execute(program, args[0], Path.of(args[2])); return;
        }
        Files.createDirectories(OUTPUT);
        String selection = System.getProperty("fenix.cliPrograms.selection", "");
        Set<String> selected = selection.isEmpty() ? Set.of() : Set.of(selection.split(","));
        if (!programs.stream().map(Program::id).toList().containsAll(selected)) throw new IOException("Unknown CLI selection: " + selection);
        try (var pool = Executors.newFixedThreadPool(4)) {
            var futures = new ArrayList<Future<?>>();
            for (var program : programs) {
                if (!selected.isEmpty() && !selected.contains(program.id)) continue;
                for (String backend : List.of("old", "transformer")) futures.add(pool.submit(() -> {
                Path directory = OUTPUT.resolve(program.id).resolve(backend);
                try {
                    Files.createDirectories(directory);
                    Files.deleteIfExists(directory.resolve("result.properties"));
                    var command = javaCommand();
                    command.add("-cp"); command.add(System.getProperty("fenix.cliPrograms.classpath", System.getProperty("java.class.path")));
                    command.add(CliProgramComparison.class.getName()); command.add(backend); command.add(program.id); command.add(directory.toString());
                    var process = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(directory.resolve("worker.log").toFile()).start();
                    try {
                        if (!process.waitFor(120, TimeUnit.SECONDS)) throw new TimeoutException("Compiler worker timed out");
                        if (process.exitValue() != 0) throw new IOException("Worker exited " + process.exitValue());
                    } finally { kill(process); }
                } catch (Exception failure) {
                    var status = new Properties();
                    status.setProperty("compiled", "false"); status.setProperty("ran", "false"); status.setProperty("passed", "false");
                    status.setProperty("cause", "worker: " + failure);
                    try (var stream = Files.newOutputStream(directory.resolve("result.properties"))) { status.store(stream, program.id + " " + backend); }
                    catch (IOException writeFailure) { throw new UncheckedIOException(writeFailure); }
                }
            }));
            }
            for (var future : futures) future.get();
        }
        var report = new StringBuilder("# CLI program comparison\n\n" + programs.size() + " explicit programs; the same source batches, arguments, oracles and pinned runtime for both backends. Fresh compiler worker per program/backend. Product CLI unchanged.\n\n");
        report.append("| Program | Old backend | Transformer |\n| --- | --- | --- |\n");
        int old = 0, transformer = 0;
        var details = new StringBuilder("program\tbackend\tcompiled\tran\tpassed\tcause\n");
        for (var program : programs) {
            report.append("| ").append(program.id).append(" | ");
            for (String backend : List.of("old", "transformer")) {
                var status = new Properties();
                try (var stream = Files.newInputStream(OUTPUT.resolve(program.id).resolve(backend).resolve("result.properties"))) { status.load(stream); }
                boolean passed = Boolean.parseBoolean(status.getProperty("passed"));
                if (passed) { if (backend.equals("old")) old++; else transformer++; }
                report.append(passed ? "pass" : "fail").append(" | ");
                details.append(program.id).append('\t').append(backend).append('\t').append(status.getProperty("compiled")).append('\t')
                        .append(status.getProperty("ran")).append('\t').append(passed).append('\t')
                        .append(status.getProperty("cause").replaceAll("\\s+", " ")).append('\n');
            }
            report.append('\n');
        }
        report.append("\nOld backend: **").append(old).append('/').append(programs.size()).append("**. Transformer: **").append(transformer).append('/').append(programs.size()).append("**.\n");
        Files.writeString(OUTPUT.resolve("summary.md"), report); Files.writeString(OUTPUT.resolve("results.tsv"), details);
        System.out.print(report);
    }
}
