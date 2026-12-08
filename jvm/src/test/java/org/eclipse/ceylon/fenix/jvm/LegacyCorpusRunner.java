package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.regex.*;
import javax.tools.*;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordingFile;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import org.eclipse.ceylon.fenix.profile.CompilerPhase;

/** Opt-in corpus measurement. Workers never share ASTs or checked language models. */
public final class LegacyCorpusRunner {
    static final Path INPUT = Path.of("src/test/resources/legacy-corpus").toAbsolutePath();
    static final Path OUTPUT = Path.of(System.getProperty("fenix.corpus.output", "build/corpus")).toAbsolutePath();
    static final String PREFIX = "org.eclipse.ceylon.compiler.java.test.";
    static final int TIMEOUT = Integer.getInteger("fenix.corpus.timeoutSeconds", 30);

    record Case(String id, String folder, String stages, String references, String errorLines,
                String runs, String notes, String origin) {
        String[] batches() { return stages.split("\\|", -1); }
        String mode() { return !errorLines.replace("|", "").isEmpty() ? "errors" : !runs.isEmpty() ? "run" : "compile"; }
    }
    record Result(String id, String folder, boolean compiled, boolean ran, boolean passed,
                  String cause, long millis, long bootstrapMillis, String detail) {
        Properties properties() {
            var p = new Properties();
            p.setProperty("id", id); p.setProperty("folder", folder);
            p.setProperty("compiled", "" + compiled); p.setProperty("ran", "" + ran); p.setProperty("passed", "" + passed);
            p.setProperty("cause", cause); p.setProperty("millis", "" + millis);
            p.setProperty("bootstrapMillis", "" + bootstrapMillis); p.setProperty("detail", detail);
            return p;
        }
        static Result read(Path file) throws IOException {
            var p = new Properties(); try (var in = Files.newInputStream(file)) { p.load(in); }
            return new Result(p.getProperty("id"), p.getProperty("folder"), Boolean.parseBoolean(p.getProperty("compiled")),
                    Boolean.parseBoolean(p.getProperty("ran")), Boolean.parseBoolean(p.getProperty("passed")), p.getProperty("cause"),
                    Long.parseLong(p.getProperty("millis")), Long.parseLong(p.getProperty("bootstrapMillis")), p.getProperty("detail"));
        }
    }
    static List<Case> cases() throws IOException {
        var result = new ArrayList<Case>(); var ids = new HashSet<String>();
        var lines = Files.readAllLines(INPUT.resolve("cases.tsv"));
        for (String line : lines.subList(1, lines.size())) {
            String[] f = line.split("\t", -1);
            if (f.length != 8 || !ids.add(f[0])) throw new IOException("Invalid/duplicate corpus row: " + line);
            result.add(new Case(f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7]));
        }
        return result;
    }
    static Set<String> mustPass() throws IOException {
        return new LinkedHashSet<>(Files.readAllLines(INPUT.resolve("must-pass.txt")).stream()
                .map(String::strip).filter(s -> !s.isEmpty() && !s.startsWith("#")).toList());
    }
    static Path directory(Case c) {
        return directory(c, OUTPUT);
    }
    static Path directory(Case c, Path root) {
        // IDs are manifest identities, not arbitrary output paths.
        if (!c.id.matches("[A-Za-z0-9_./-]+") || c.id.contains("..")) throw new IllegalArgumentException(c.id);
        return root.resolve("cases").resolve(c.id);
    }
    static String normalize(String text) {
        if (text == null) return "";
        return text.replaceAll("(?:[A-Za-z]:)?[^\\s\"'<>]*\\.(?:ceylon|java|class|jar)(?![\\w.])(?::\\d+)?", "<source>")
                .replaceAll("(?:[A-Za-z_$][\\w$]*\\.)+[A-Za-z_$][\\w$]*", "<name>")
                .replaceAll("['\"`][^'\"`\\r\\n]*['\"`]", "<name>")
                .replaceAll("\\$[A-Za-z_$]*\\d+", "<name>")
                .replaceAll("\\b\\d+\\b", "#").replaceAll("\\s+", " ").strip();
    }
    static String exceptionCause(Throwable failure, String phase) {
        var seen = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        Throwable root = failure;
        for (Throwable t = failure; t != null && seen.add(t); t = t.getCause()) {
            root = t;
            if (t instanceof UnsupportedOperationException) {
                String message = String.valueOf(t.getMessage());
                if (message.contains("Fenix: checked model declaration is unavailable")
                        || message.contains("Fenix: repeatable annotation container model is unavailable")
                        || message.contains("Fenix: java.base model is not installed")) return "Fenix: D2";
                for (String d : List.of("D1", "D2", "D3", "D4")) {
                    if (message.contains("Fenix: " + d) || d.equals("D1") && message.contains("Java output position mapping")
                            || d.equals("D3") && message.contains("unqualified generic invocation")) return "Fenix: " + d;
                }
                return "UnsupportedOperationException: " + normalize(message);
            }
        }
        Throwable firstCause = root;
        String frame = Arrays.stream(root.getStackTrace())
                .filter(f -> f.getClassName().startsWith("org.eclipse.ceylon.compiler.java.codegen."))
                .findFirst().or(() -> Arrays.stream(firstCause.getStackTrace())
                        .filter(f -> f.getClassName().startsWith(CeylonJvmCompiler.class.getName())).findFirst())
                .map(f -> f.getClassName().substring(f.getClassName().lastIndexOf('.') + 1) + "." + f.getMethodName()).orElse("");
        if (phase.equals("runtime")) return "runtime failure: " + root.getClass().getName();
        if (phase.equals("javac")) return "javac crash: " + root.getClass().getName();
        if (root instanceof org.eclipse.ceylon.fenix.interop.DependencyInputException)
            return "typechecker error: " + normalize(root.getMessage());
        return (phase.equals("typechecker") ? "typechecker exception: " : "codegen exception: ")
                + root.getClass().getName() + (frame.isEmpty() ? "" : " @ " + frame);
    }
    static final class Observation implements CeylonJvmCompiler.Observer {
        final Path directory;
        String phase = "typechecker", cause = "";
        List<Diagnostic> errors = List.of();
        List<SourceUnit> sources = List.of();
        Observation(Path directory) { this.directory = directory; }
        @Override public void checked(TypecheckResult checked) throws IOException {
            errors = checked.diagnostics().stream().filter(d -> d.severity() == Diagnostic.Severity.ERROR).toList();
            Files.writeString(directory.resolve("typechecker.txt"), checked.diagnostics().toString());
            if (!errors.isEmpty()) {
                String message = errors.getFirst().message();
                cause = message.startsWith("unavailable module: ") ? message : "typechecker error: " + normalize(message);
                if (errors.getFirst().code() == 20010) {
                    var available = new HashSet<String>();
                    var pending = new ArrayDeque<org.eclipse.ceylon.model.typechecker.model.Module>();
                    var seen = Collections.newSetFromMap(new IdentityHashMap<org.eclipse.ceylon.model.typechecker.model.Module, Boolean>());
                    for (var unit : checked.units()) pending.add(unit.compilationUnit().getUnit().getPackage().getModule());
                    while (!pending.isEmpty()) {
                        var module = pending.remove();
                        if (!seen.add(module)) continue;
                        if (module.isAvailable()) available.add(module.getNameAsString() + "/" + module.getVersion());
                        for (var dependency : module.getImports()) pending.add(dependency.getModule());
                    }
                    var omitted = LegacyCorpusContext.omittedNativeModule(INPUT, sources, errors.getFirst().sourceName(), available);
                    if (omitted != null) {
                        cause = omitted.cause();
                        Files.writeString(directory.resolve("runner-context.txt"), omitted.descriptor() + "\n" + cause + "\n");
                    }
                }
            }
            phase = "codegen";
        }
        @Override public void generated(String name, String source) throws IOException {
            Path file = directory.resolve("generated-java/" + name.replace('.', '/') + ".java");
            Files.createDirectories(file.getParent()); Files.writeString(file, source);
        }
        @Override public void javac(List<javax.tools.Diagnostic<? extends JavaFileObject>> diagnostics) throws IOException {
            phase = "javac";
            // NamedModuleCompilation emits JPMS sources after the owner observer.
            // Retain them before failed staging is removed, as well as on success.
            try (var stages = Files.newDirectoryStream(directory, ".fenix-transformer-*")) {
                for (Path staging : stages) if (Files.isDirectory(staging)) {
                    try (var modules = Files.newDirectoryStream(staging, "module-*")) {
                        for (Path module : modules) {
                            Path descriptor = module.resolve("module-info.java");
                            if (!Files.isRegularFile(descriptor)) continue;
                            Path retained = directory.resolve("generated-java/module-descriptors")
                                    .resolve(staging.relativize(descriptor));
                            Files.createDirectories(retained.getParent());
                            Files.copy(descriptor, retained, StandardCopyOption.REPLACE_EXISTING);
                        }
                    }
                }
            }
            Files.writeString(directory.resolve("javac.txt"), diagnostics.toString());
            diagnostics.stream().filter(d -> d.getKind() == javax.tools.Diagnostic.Kind.ERROR).findFirst()
                    .ifPresent(d -> cause = "javac error: " + d.getCode());
        }
    }
    static Result execute(Case c, Path dir, boolean profile) throws IOException {
        Files.createDirectories(dir);
        long start = System.nanoTime(), bootstrap = 0;
        boolean compiled = false, ran = false, passed = false;
        String cause = "", detail = "";
        Observation observation = new Observation(dir);
        Recording recording = null;
        if (profile) {
            recording = new Recording();
            recording.enable("org.eclipse.ceylon.fenix.CompilerPhase").withThreshold(Duration.ZERO);
            if (Boolean.getBoolean("fenix.corpus.cpuProfile"))
                recording.enable("jdk.ExecutionSample").withPeriod(Duration.ofMillis(10));
            recording.start();
        }
        try (var phase = CompilerPhase.start("case.execute")) {
            var inputs = LegacyCorpusInputs.configured().forCase(c);
            var previousClasses = new ArrayList<Path>();
            var previousModules = new HashMap<Path, JavaDependencyInputs.ModuleIdentity>();
            var available = new HashSet<JavaDependencyInputs.ModuleIdentity>();
            String[] expected = c.errorLines.split("\\|", -1);
            var stages = inputs.stages(c);
            for (int index = 0; index < stages.size(); index++) {
                var plan = stages.get(index); int i = plan.expectation();
                Path stage = Files.createDirectories(dir.resolve("stage-" + index));
                observation = new Observation(stage);
                var sources = new ArrayList<SourceUnit>(); var java = new ArrayList<Path>();
                available.addAll(previousModules.values());
                var files = plan.javaModule() == null ? inputs.files(INPUT, plan.files(), available) : List.of(plan.files().split(","));
                Files.write(stage.resolve("inputs.txt"), files);
                for (String name : files) {
                    Path file = INPUT.resolve(name).normalize();
                    if (!file.startsWith(INPUT) || !Files.isRegularFile(file)) throw new IOException("Missing corpus input: " + name);
                    if (name.endsWith(".java")) java.add(file);
                    else sources.add(new SourceUnit(name, inputs.packageName(c, name), Files.readString(file)));
                }
                Path output = stage.resolve("output");
                var deps = inputs.dependencies(INPUT, files, previousClasses, previousModules);
                var compileDeps = LegacyCorpusInputs.overlay(deps, stage.resolve("java-inputs"));
                JvmCompileResult result = null;
                if (!java.isEmpty() && sources.isEmpty()) {
                    Path classes = Files.createDirectories(stage.resolve("java-classes"));
                    var ds = new DiagnosticCollector<JavaFileObject>();
                    observation.phase = "javac";
                    boolean ok = IsolatedJavac.compile(java, classes, RuntimeTestInputs.classPath(compileDeps.classPath()), ds, new StringWriter(), m -> m);
                    observation.javac(ds.getDiagnostics());
                    if (!ok) throw new IllegalStateException("Java fixture did not compile");
                    previousClasses.add(classes);
                    if (plan.javaModule() != null) previousModules.put(classes, plan.javaModule());
                    deps = inputs.dependencies(INPUT, files, previousClasses, previousModules);
                    compileDeps = LegacyCorpusInputs.overlay(deps, stage.resolve("ceylon-inputs"));
                }
                if (!sources.isEmpty()) {
                    observation.phase = "typechecker";
                    observation.sources = sources;
                    result = CeylonJvmCompiler.compile(sources, RuntimeTestInputs.options(null, output, compileDeps), observation, new JavaSourceInputs(java));
                }
                String lines = i >= 0 && i < expected.length ? expected[i] : "";
                if (!lines.isEmpty()) {
                    List<Integer> wanted = Arrays.stream(lines.split(",")).map(Integer::parseInt).sorted().toList();
                    List<Integer> actual = observation.errors.stream().map(Diagnostic::line).sorted().toList();
                    if (result != null && !result.successful() && wanted.equals(actual)) continue;
                    cause = observation.cause.isEmpty() ? "wrong output: expected diagnostics" : observation.cause;
                    detail = "Expected diagnostic lines " + wanted + "; actual " + actual;
                    break;
                }
                if (result != null && !result.successful()) { cause = observation.cause; break; }
                for (String file : files) if (file.endsWith("/module.ceylon")) {
                    var descriptor = LegacyCorpusInputs.descriptor(INPUT, file);
                    if (descriptor != null) available.add(descriptor.identity());
                }
                for (Path dependency : deps.classPath()) if (!previousClasses.contains(dependency)) previousClasses.add(dependency);
                previousModules.putAll(deps.modules());
                if (result != null) previousClasses.add(output.resolve("classes"));
                boolean last = index == stages.size() - 1;
                if (last) compiled = true;
                JavaDependencyInputs runtimeDeps = null;
                for (String invocation : c.runs.split(";")) {
                    if (invocation.isEmpty() || !invocation.startsWith(i + ":")) continue;
                    observation.phase = "runtime";
                    String entry = invocation.substring(invocation.indexOf(':') + 1);
                    Path log = stage.resolve("run-" + entry + ".log");
                    Path resultFile = stage.resolve("return-" + entry + ".txt");
                    var command = javaCommand();
                    if (runtimeDeps == null) runtimeDeps = LegacyCorpusInputs.overlay(new JavaDependencyInputs(previousClasses, previousModules),
                            stage.resolve("runtime-inputs"));
                    command.add("-cp");
                    command.add(RuntimeTestInputs.classPath(String.join(File.pathSeparator,
                            concat(runtimeDeps.classPath().stream().map(Path::toString).toList(), List.of(
                                    Path.of(LegacyCorpusInvocation.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString())))));
                    command.add(LegacyCorpusInvocation.class.getName()); command.add(entry); command.add(resultFile.toString());
                    try (var runtimePhase = CompilerPhase.start("runtime.process")) {
                    Process p = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
                    try {
                        if (!p.waitFor(TIMEOUT, TimeUnit.SECONDS)) throw new TimeoutException("Runtime timed out");
                        ran = true;
                        String text = Files.readString(log).replace("\r\n", "\n");
                        String exception = noteValue(c.notes, "expect-exception:" + entry + "=");
                        if (exception.isEmpty() && !c.notes.contains("expect-exception:" + PREFIX))
                            exception = noteValue(c.notes, "expect-exception:");
                        String expectedOutput = noteValue(c.notes, "stdout:");
                        if (!exception.isEmpty()) {
                            if (!expectedExceptionObserved(p.exitValue(), text, exception)) {
                                cause = "wrong output: expected runtime exception"; detail = text; break;
                            }
                        } else if (p.exitValue() != 0) {
                            cause = "runtime failure: " + runtimeCause(text); detail = text; break;
                        } else if (!expectedOutput.isEmpty() && !text.equals(Files.readString(INPUT.resolve(expectedOutput)).replace("\r\n", "\n"))) {
                            cause = "wrong output: stdout"; detail = text; break;
                        }
                    } finally { kill(p); }
                    }
                }
                if (!cause.isEmpty()) break;
            }
            if (cause.isEmpty() && (c.notes.contains("external harness") || c.notes.contains("unresolved ")
                    || c.notes.contains("runtime module/signature") && c.notes.contains("new Class"))) {
                cause = "UnsupportedOperationException: legacy harness expectation"; detail = c.notes;
            }
            passed = cause.isEmpty();
        } catch (Throwable failure) {
            cause = observation.cause.isEmpty() ? exceptionCause(failure, observation.phase) : observation.cause;
            var writer = new StringWriter(); failure.printStackTrace(new PrintWriter(writer)); detail = writer.toString();
        } finally {
            if (recording != null) {
                recording.stop(); Path file = dir.resolve("phases.jfr"); recording.dump(file); recording.close();
                var events = RecordingFile.readAllEvents(file);
                bootstrap = events.stream().filter(e -> e.getEventType().getName().equals("org.eclipse.ceylon.fenix.CompilerPhase")
                        && e.getString("phase").equals("bootstrap.total")).mapToLong(e -> e.getDuration().toMillis()).sum();
                var phases = new TreeMap<String, Long>();
                events.stream().filter(e -> e.getEventType().getName().equals("org.eclipse.ceylon.fenix.CompilerPhase"))
                        .forEach(e -> phases.merge(e.getString("phase"), e.getDuration().toNanos(), Long::sum));
                var timings = new StringBuilder("phase\tnanoseconds\n");
                phases.forEach((name, nanos) -> timings.append(name).append('\t').append(nanos).append('\n'));
                Files.writeString(dir.resolve("timings.tsv"), timings);
            }
        }
        Files.writeString(dir.resolve("failure.txt"), detail);
        // The observer retained Java/diagnostics. Discard failed publication scratch, including runtime JAR copies.
        try (var files = Files.walk(dir)) {
            for (var scratch : files.filter(Files::isDirectory)
                    .filter(p -> p.getFileName().toString().startsWith(".fenix-transformer-")).toList()) deleteTree(scratch);
        }
        if (!passed && c.id.equals("issues/IssuesTests_6500_6999/testBug6846"))
            cause = "expects removed legacy option (auto-export)";
        return new Result(c.id, c.folder, compiled, ran, passed, cause, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start), bootstrap, detail);
    }
    static String packageName(Case c, String name) {
        if (c.folder.equals("task4")) return "taskfour";
        return PREFIX + name.substring(0, name.lastIndexOf('/')).replace('/', '.');
    }
    static String noteValue(String notes, String key) {
        int start = notes.indexOf(key); if (start < 0) return "";
        int stop = notes.indexOf(" ; ", start); return notes.substring(start + key.length(), stop < 0 ? notes.length() : stop);
    }
    static boolean expectedExceptionObserved(int exit, String text, String expected) {
        String header = "Exception in thread \"main\" ceylon.language.Exception \"" + expected + "\"";
        return exit != 0 && text.lines().anyMatch(header::equals);
    }
    static String runtimeCause(String text) {
        Matcher m = Pattern.compile("(?m)^(?:Caused by: |Exception in thread \\\"[^\\\"]+\\\" )?([\\w.$]+(?:Exception|Error))(?::|$)").matcher(text);
        String last = "nonzero exit"; while (m.find()) last = m.group(1); return last;
    }
    static <T> List<T> concat(List<T> a, List<T> b) { var all = new ArrayList<>(a); all.addAll(b); return all; }
    static String classPath() { return System.getProperty("fenix.corpus.classpath", System.getProperty("java.class.path")); }
    static ArrayList<String> javaCommand() {
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-ea", "-Xmx768m", "-Dfile.encoding=UTF-8"));
        command.addAll(RuntimeTestInputs.comparisonJavaOptions());
        return command;
    }
    static void kill(Process process) {
        if (process != null && process.isAlive()) {
            process.descendants().forEach(ProcessHandle::destroyForcibly); process.destroyForcibly();
            try { process.waitFor(5, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }
    static void write(Result result, Path file) throws IOException {
        Path tmp = file.resolveSibling("result.tmp");
        try (var out = Files.newOutputStream(tmp)) { result.properties().store(out, "Corpus result"); }
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
    static void deleteTree(Path path) throws IOException {
        try (var files = Files.walk(path)) {
            for (var file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
        }
    }
    static void worker(boolean profile, Path root) throws Exception {
        var cases = new HashMap<String, Case>(); for (var c : cases()) cases.put(c.id, c);
        try (var reader = new BufferedReader(new InputStreamReader(System.in))) {
            for (String id; (id = reader.readLine()) != null;) {
                Case c = cases.get(id); Path dir = directory(c, root);
                try { write(execute(c, dir, profile), dir.resolve("result.properties")); }
                catch (Throwable t) {
                    write(new Result(c.id, c.folder, false, false, false, exceptionCause(t, "worker"), 0, 0, t.toString()), dir.resolve("result.properties"));
                }
            }
        }
    }
    static class Worker implements AutoCloseable {
        Process process; BufferedWriter input; int count; final int index; final boolean profile;
        final Path root;
        final int timeoutSeconds;
        Worker(int index, boolean profile) { this(index, profile, OUTPUT); }
        Worker(int index, boolean profile, Path root) { this(index, profile, root, TIMEOUT); }
        Worker(int index, boolean profile, Path root, int timeoutSeconds) {
            this.index = index; this.profile = profile; this.root = root; this.timeoutSeconds = timeoutSeconds;
        }
        ArrayList<String> command() {
            var command = javaCommand();
            String jvmArgs = System.getProperty("fenix.corpus.workerJvmArgs", "").strip();
            if (!jvmArgs.isEmpty()) command.addAll(List.of(jvmArgs.split("\\s+")));
            command.add("-cp"); command.add(classPath());
            command.add("-Dfenix.corpus.timeoutSeconds=" + timeoutSeconds);
            command.add("-Dfenix.corpus.cpuProfile=" + Boolean.getBoolean("fenix.corpus.cpuProfile"));
            if (System.getProperty("fenix.corpus.inputs") != null)
                command.add("-Dfenix.corpus.inputs=" + System.getProperty("fenix.corpus.inputs"));
            if (System.getProperty("fenix.corpus.sdkInputs") != null)
                command.add("-Dfenix.corpus.sdkInputs=" + System.getProperty("fenix.corpus.sdkInputs"));
            command.add(LegacyCorpusRunner.class.getName()); command.add("--worker");
            command.add("" + profile); command.add(root.toString());
            return command;
        }
        Result run(Case c) throws Exception {
            if (process == null || !process.isAlive() || count >= Integer.getInteger("fenix.corpus.workerCases", 64)) {
                close(); count = 0;
                Files.createDirectories(root);
                process = new ProcessBuilder(command()).redirectErrorStream(true)
                        .redirectOutput(ProcessBuilder.Redirect.appendTo(root.resolve("worker-" + index + ".log").toFile())).start();
                input = new BufferedWriter(new OutputStreamWriter(process.getOutputStream()));
            }
            Path dir = directory(c, root);
            if (Files.exists(dir)) deleteTree(dir);
            Files.createDirectories(dir);
            Path result = dir.resolve("result.properties"); Files.deleteIfExists(result);
            long start = System.nanoTime(); input.write(c.id); input.newLine(); input.flush(); count++;
            while (!Files.exists(result) && process.isAlive()
                    && System.nanoTime() - start < TimeUnit.SECONDS.toNanos(timeoutSeconds)) Thread.sleep(25);
            if (Files.exists(result)) {
                Result completed = Result.read(result);
                if (profile) Files.writeString(dir.resolve("worker-overhead-ms.txt"),
                        Long.toString(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start) - completed.millis));
                return completed;
            }
            boolean timeout = process.isAlive(); int exit = timeout ? -1 : process.exitValue(); close();
            Result r = new Result(c.id, c.folder, false, false, false,
                    timeout ? "timeout: case" : "worker crash: exit " + exit,
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start), 0, "See worker-" + index + ".log");
            write(r, result); return r;
        }
        @Override public void close() { kill(process); process = null; }
    }
    static String report(List<Result> results, long runtime, int workers, boolean profile) {
        var out = new StringBuilder("# Legacy corpus\n\n");
        out.append("Runtime: ").append(runtime).append(" ms; workers: ").append(workers)
                .append("; per-case timeout: ").append(TIMEOUT).append(" s; fresh checked model per case.\n\n");
        out.append("| Folder | Cases | Compiled | Ran | Passed |\n| --- | ---: | ---: | ---: | ---: |\n");
        var folders = new TreeMap<String, List<Result>>();
        for (var r : results) folders.computeIfAbsent(r.folder, k -> new ArrayList<>()).add(r);
        folders.forEach((folder, rs) -> out.append(tableRow(folder, rs)));
        out.append(tableRow("**Total**", results));
        out.append("\nCompiled means every positive compilation stage succeeded; expected-error passes are not compiled. "
                + "Ran means a runtime process completed. Passed checks the manifest expectation, including expected diagnostic lines.\n\n");
        out.append("## Top 20 first failure causes\n\n| Cause | Count | Two example cases |\n| --- | ---: | --- |\n");
        var causes = new TreeMap<String, List<Result>>();
        for (var r : results) if (!r.passed) causes.computeIfAbsent(r.cause, k -> new ArrayList<>()).add(r);
        causes.entrySet().stream().sorted(Comparator.<Map.Entry<String, List<Result>>>comparingInt(e -> e.getValue().size()).reversed()
                .thenComparing(Map.Entry::getKey)).limit(20).forEach(e -> out.append("| ").append(e.getKey().replace("|", "\\|"))
                        .append(" | ").append(e.getValue().size()).append(" | ")
                        .append(String.join(", ", e.getValue().stream().limit(2).map(r -> "`" + r.id + "`").toList())).append(" |\n"));
        var context = results.stream().filter(r -> r.cause.startsWith("runner context: native(\"jvm\")")).toList();
        if (!context.isEmpty()) {
            out.append("\n## Omitted native module context\n\n| Folder | Cases | Missing imports |\n| --- | ---: | --- |\n");
            for (var entry : folders.entrySet()) {
                var rs = context.stream().filter(r -> r.folder.equals(entry.getKey())).toList();
                if (rs.isEmpty()) continue;
                var missing = new TreeSet<String>();
                for (var r : rs) {
                    String imports = r.cause.substring(r.cause.indexOf("(needs: ") + 8, r.cause.length() - 1);
                    if (!imports.equals("no additional imports")) missing.addAll(Arrays.asList(imports.split(", ")));
                }
                out.append("| ").append(entry.getKey()).append(" | ").append(rs.size()).append(" | ")
                        .append(missing.isEmpty() ? "none" : String.join(", ", missing)).append(" |\n");
            }
        }
        if (profile) out.append("\nProfile totals (sum of case durations): ")
                .append(results.stream().mapToLong(Result::millis).sum()).append(" ms; checked-language bootstrap: ")
                .append(results.stream().mapToLong(Result::bootstrapMillis).sum()).append(" ms. "
                        + "Per-case timings and JFR recordings are beside each result.\n");
        return out.toString();
    }
    static String tableRow(String name, List<Result> rs) {
        return "| " + name + " | " + rs.size() + " | " + rs.stream().filter(Result::compiled).count() + " | "
                + rs.stream().filter(Result::ran).count() + " | " + rs.stream().filter(Result::passed).count() + " |\n";
    }

    static String phaseReport(List<Result> results) throws IOException {
        var totals = new TreeMap<String, Long>();
        long overhead = 0;
        for (var result : results) {
            Path dir = OUTPUT.resolve("cases/" + result.id);
            Path timings = dir.resolve("timings.tsv");
            if (!Files.isRegularFile(timings)) continue;
            var lines = Files.readAllLines(timings);
            for (String line : lines.subList(1, lines.size())) {
                var fields = line.split("\t");
                totals.merge(fields[0], Long.parseLong(fields[1]), Long::sum);
            }
            Path worker = dir.resolve("worker-overhead-ms.txt");
            if (Files.isRegularFile(worker)) overhead += Long.parseLong(Files.readString(worker));
        }
        var out = new StringBuilder("\n## Phase profile\n\nSummed worker time, not wall time. Parent phases include their children; do not add overlapping rows.\n\n| Phase | Seconds |\n| --- | ---: |\n");
        totals.forEach((phase, nanos) -> out.append("| ").append(phase).append(" | ")
                .append(String.format(Locale.ROOT, "%.3f", nanos / 1e9)).append(" |\n"));
        return out.append("\nWorker dispatch/polling and JVM startup after spawn: ").append(overhead)
                .append(" ms (summed). Per-case duration also includes JFR start/stop/report I/O and cleanup.\n").toString();
    }
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--worker")) { worker(Boolean.parseBoolean(args[1]), Path.of(args[2])); return; }
        if (args.length > 0 && args[0].equals("--report")) { refreshReport(); return; }
        long start = System.nanoTime();
        boolean profile = Boolean.getBoolean("fenix.corpus.profile");
        String folder = System.getProperty("fenix.corpus.folder", "");
        int limit = Integer.getInteger("fenix.corpus.limit", Integer.MAX_VALUE);
        String selection = System.getProperty("fenix.corpus.selection");
        Set<String> ids = selection == null ? null : new HashSet<>(Files.readAllLines(Path.of(selection)).stream()
                .map(String::strip).filter(s -> !s.isEmpty() && !s.startsWith("#")).toList());
        List<Case> all = cases();
        if (ids != null && !all.stream().map(Case::id).toList().containsAll(ids))
            throw new IllegalArgumentException("Unknown corpus selection IDs");
        List<Case> selected = new ArrayList<>(all.stream().filter(c -> folder.isEmpty() || Arrays.asList(folder.split(",")).contains(c.folder))
                .filter(c -> ids == null || ids.contains(c.id)).limit(limit).toList());
        if (System.getProperty("fenix.corpus.shuffle") != null)
            Collections.shuffle(selected, new Random(Long.parseLong(System.getProperty("fenix.corpus.shuffle"))));
        if (selected.isEmpty()) throw new IllegalArgumentException("No corpus cases selected");
        int workers = Math.max(1, Integer.getInteger("fenix.corpus.workers", Math.min(8, Runtime.getRuntime().availableProcessors())));
        Files.createDirectories(OUTPUT);
        var configuration = new Properties();
        configuration.setProperty("workers", Integer.toString(workers));
        configuration.setProperty("workerJvmArgs", System.getProperty("fenix.corpus.workerJvmArgs", ""));
        configuration.setProperty("workerCases", System.getProperty("fenix.corpus.workerCases", "64"));
        configuration.setProperty("shuffle", System.getProperty("fenix.corpus.shuffle", "manifest order"));
        configuration.setProperty("profile", Boolean.toString(profile));
        configuration.setProperty("java.version", System.getProperty("java.version"));
        try (var out = Files.newOutputStream(OUTPUT.resolve("run.properties"))) {
            configuration.store(out, "Corpus execution settings");
        }
        var next = new AtomicInteger(); var done = new AtomicInteger();
        var results = new ConcurrentLinkedQueue<Result>();
        try (var pool = Executors.newFixedThreadPool(workers)) {
            var futures = new ArrayList<Future<?>>();
            for (int w = 0; w < workers; w++) {
                int index = w;
                futures.add(pool.submit(() -> {
                    try (var worker = new Worker(index, profile)) {
                        for (int n; (n = next.getAndIncrement()) < selected.size();) {
                            Case c = selected.get(n);
                            try { results.add(worker.run(c)); }
                            catch (Throwable t) {
                                worker.close();
                                results.add(new Result(c.id, c.folder, false, false, false, "worker failure: " + t.getClass().getName(), 0, 0, t.toString()));
                            }
                            int completed = done.incrementAndGet();
                            if (completed % 50 == 0) System.out.println("Corpus: " + completed + "/" + selected.size());
                        }
                    }
                }));
            }
            for (var future : futures) future.get();
        }
        long runtime = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        var sorted = results.stream().sorted(Comparator.comparing(Result::id)).toList();
        writeReports(sorted, runtime, workers, profile);
    }
    static void writeReports(List<Result> sorted, long runtime, int workers, boolean profile) throws IOException {
        var tsv = new StringBuilder("case\tfolder\tmode\tcompiled\tran\tpassed\tcause\tmilliseconds\tbootstrap_ms\tartifacts\tsources\treferences\terror_lines\truns\torigin\tnotes\n");
        Map<String, Case> byId = new HashMap<>(); cases().forEach(c -> byId.put(c.id, c));
        for (var r : sorted) tsv.append(r.id).append('\t').append(r.folder).append('\t').append(byId.get(r.id).mode()).append('\t')
                .append(r.compiled).append('\t').append(r.ran).append('\t').append(r.passed).append('\t')
                .append(r.cause.replace('\t', ' ').replace('\n', ' ')).append('\t').append(r.millis).append('\t')
                .append(r.bootstrapMillis).append('\t').append("cases/").append(r.id).append('\t')
                .append(byId.get(r.id).stages).append('\t').append(byId.get(r.id).references).append('\t')
                .append(byId.get(r.id).errorLines).append('\t').append(byId.get(r.id).runs).append('\t')
                .append(byId.get(r.id).origin).append('\t').append(byId.get(r.id).notes).append('\n');
        Files.writeString(OUTPUT.resolve("results.tsv"), tsv);
        String summary = report(sorted, runtime, workers, profile);
        if (profile) summary += phaseReport(sorted);
        Files.writeString(OUTPUT.resolve("summary.md"), summary); System.out.print(summary);
        Set<String> required = mustPass();
        var failures = sorted.stream().filter(r -> required.contains(r.id) && !r.passed).map(Result::id).toList();
        if (!failures.isEmpty()) throw new AssertionError("Must-pass corpus failures: " + failures);
    }

    /** Rebuild grouping from saved results after classifier/report changes, without rerunning the compiler. */
    static void refreshReport() throws IOException {
        String oldSummary = Files.readString(OUTPUT.resolve("summary.md"));
        Matcher timing = Pattern.compile("Runtime: (\\d+) ms; workers: (\\d+)").matcher(oldSummary);
        if (!timing.find()) throw new IOException("No completed corpus measurement to report");
        long runtime = Long.parseLong(timing.group(1)); int workers = Integer.parseInt(timing.group(2));
        var rows = Files.readAllLines(OUTPUT.resolve("results.tsv"));
        var results = new ArrayList<Result>();
        for (String line : rows.subList(1, rows.size())) {
            String id = line.substring(0, line.indexOf('\t'));
            Result r = Result.read(OUTPUT.resolve("cases/" + id + "/result.properties"));
            String cause = r.cause;
            if (cause.startsWith("UnsupportedOperationException: Fenix: checked model declaration is unavailable")
                    || cause.startsWith("UnsupportedOperationException: Fenix: repeatable annotation container model is unavailable")
                    || cause.startsWith("UnsupportedOperationException: Fenix: java.base model is not installed")) cause = "Fenix: D2";
            if (cause.equals("typechecker exception: org.eclipse.ceylon.fenix.interop.DependencyInputException")) {
                String first = r.detail.lines().findFirst().orElse("");
                cause = "typechecker error: " + normalize(first.substring(first.indexOf(": ") + 2));
            }
            if (cause.startsWith("codegen exception: ") && !cause.contains(" @ ")) {
                String root = r.detail.substring(Math.max(0, r.detail.lastIndexOf("Caused by: ")));
                Matcher frame = Pattern.compile("at org\\.eclipse\\.ceylon\\.(?:compiler\\.java\\.codegen|fenix\\.jvm)\\.([^\\s(]+)\\(").matcher(root);
                if (frame.find()) cause += " @ " + frame.group(1);
            }
            results.add(new Result(r.id, r.folder, r.compiled, r.ran, r.passed, cause, r.millis, r.bootstrapMillis, r.detail));
        }
        writeReports(results, runtime, workers, oldSummary.contains("Profile totals"));
    }
}
