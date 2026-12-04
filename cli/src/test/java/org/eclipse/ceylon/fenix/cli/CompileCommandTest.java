package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Instruction;
import java.lang.classfile.MethodModel;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.LoadInstruction;
import java.lang.classfile.instruction.StoreInstruction;
import java.lang.classfile.instruction.TypeCheckInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.jar.*;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class CompileCommandTest {
    @TempDir static Path sharedRuntimeDirectory;
    @TempDir Path dir;
    private static FixtureToolWorker stockToolWorker;
    private static FixtureToolWorker compilerWorker;
    private static Path fixtureCompilerLib;
    private static boolean startupCacheChecked;
    private static Path startupCache;
    private static int cachedLaunches;
    private static int fixtureCompiles;
    private static final List<String> STARTUP_CACHE_FLAGS = List.of("-XX:+UnlockDiagnosticVMOptions", "-XX:-AOTAdapterCaching");

    private static void stageUpstreamRuntime(Path language) throws IOException {
        var bootstrap = upstreamBootstrap();
        Files.createDirectories(language.getParent());
        for (var destination : upstreamRuntimePaths(language)) {
            var name = destination.equals(language) ? "ceylon.language-1.3.4-SNAPSHOT.jar" : destination.getFileName().toString();
            if (!Files.exists(destination)) Files.copy(bootstrap.resolve(name), destination);
        }
    }

    Path lib, home, script;
    record Run(int exit, String out, String err) {}
    @BeforeEach void stage() throws Exception {
        lib = fixtureCompilerLib();
        home = Files.createDirectory(dir.resolve("home"));
        script = Files.copy(Path.of(System.getProperty("compiler.script")), dir.resolve("compile.java"));
    }
    // Archive mutations and relocation checks work on a separate distribution.
    private void stagePrivateCompilerLib() throws IOException {
        lib = copyCompilerLib(dir.resolve("lib"));
    }

    private static Path copyCompilerLib(Path target) throws IOException {
        Files.createDirectory(target);
        try (var jars = Files.list(Path.of(System.getProperty("parser.lib")))) {
            for (var jar : jars.toList()) Files.copy(jar, target.resolve(jar.getFileName()), StandardCopyOption.COPY_ATTRIBUTES);
        }
        return target;
    }
    private static Path fixtureCompilerLib() throws IOException {
        if (fixtureCompilerLib == null) fixtureCompilerLib = copyCompilerLib(sharedRuntimeDirectory.resolve("fixture-lib"));
        return fixtureCompilerLib;
    }
    private Run fixtureTool(String tool, List<String> arguments) throws Exception {
        if (stockToolWorker == null)
            stockToolWorker = new FixtureToolWorker(Files.createDirectory(sharedRuntimeDirectory.resolve("stock-tools")), null, 24);
        var result = stockToolWorker.run(tool, arguments, dir);
        return new Run(result.exit(), result.out(), result.err());
    }
    private Run compileObserver(String classPath, String... sources) throws Exception {
        return compileFixtureSources(dir.resolve("observer"), classPath, sources);
    }
    private Run compileFixtureSources(Path destination, String classPath, String... sources) throws Exception {
        var empty = dir.resolve("empty").toString();
        var absoluteClasspath = new StringJoiner(File.pathSeparator);
        for (var entry : classPath.split(java.util.regex.Pattern.quote(File.pathSeparator), -1))
            absoluteClasspath.add(dir.resolve(entry).toString());
        var arguments = new ArrayList<>(List.of("-encoding", "UTF-8", "--release", "25", "-proc:none", "-implicit:none",
                "-sourcepath", empty, "--module-path", empty, "-cp", absoluteClasspath.toString(),
                "-d", destination.toString()));
        for (var source : sources) arguments.add(dir.resolve(source).toString());
        return fixtureTool("javac", arguments);
    }
    private Run packFixture(String jar, String classes, String... options) throws Exception {
        var arguments = new ArrayList<>(List.of("--create", "--file", dir.resolve(jar).toString()));
        arguments.addAll(List.of(options));
        arguments.addAll(List.of("-C", dir.resolve(classes).toString(), "."));
        return fixtureTool("jar", arguments);
    }
    @AfterAll static void closeFixtureWorkers() throws Exception {
        try (var stock = stockToolWorker; var compiler = compilerWorker) {
            // Scope exit closes any lazy workers started by the selected cases.
        }
        if (cachedLaunches > 0) System.out.println("Compiler source launches with a startup cache: " + cachedLaunches);
        if (fixtureCompiles > 0) System.out.println("Compilations in a fixture worker: " + fixtureCompiles);
    }
    void fixture(String text) throws Exception { Files.writeString(dir.resolve("test.ceylon"), text); }
    Run process(String tool, List<String> args) throws Exception {
        return process(dir, tool, args);
    }

    private Run process(Path workingDirectory, String tool, List<String> args) throws Exception {
        var command = new ArrayList<String>();
        command.add(Path.of(System.getProperty("java.home"), "bin", tool).toString()); command.addAll(args);
        Path stdout = Files.createTempFile(dir, "stdout", ".txt"), stderr = Files.createTempFile(dir, "stderr", ".txt");
        var builder = new ProcessBuilder(command).directory(workingDirectory.toFile())
                .redirectOutput(stdout.toFile()).redirectError(stderr.toFile());
        for (String key : List.of("CLASSPATH", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS")) builder.environment().remove(key);
        builder.environment().put("HOME", home.toString()); builder.environment().put("USERPROFILE", home.toString());
        if (tool.equals("java") && !builder.environment().containsKey("FENIX_BOOTSTRAP_LIB")
                && System.getenv("LOCALAPPDATA") != null) {
            builder.environment().put("FENIX_BOOTSTRAP_LIB",
                    Path.of(System.getenv("LOCALAPPDATA"), "ceylon-fenix", "bootstrap", "060c4faecb", "lib").toString());
        }
        var p = builder.start();
        if (!p.waitFor(Long.getLong("fenix.test.sourceLauncherTimeoutSeconds", 45L), TimeUnit.SECONDS)) { p.destroyForcibly(); fail("Subprocess timed out"); }
        return new Run(p.exitValue(), Files.readString(stdout).replace("\r\n", "\n"), Files.readString(stderr));
    }
    Run launch(String... args) throws Exception {
        var all = new ArrayList<>(List.of("-Duser.home=" + home, "--class-path", lib + "/*", script.toString()));
        all.addAll(List.of(withPinnedRuntimeOptions(args)));
        return process("java", all);
    }
    // These cases still get a fresh Java source launcher. Train only on the suite's intact compiler distribution.
    private Run launchWithCache(String... args) throws Exception {
        if (!startupCacheChecked) return recordStartupCache(args);
        if (startupCache == null) return launch(args);
        var all = new ArrayList<>(STARTUP_CACHE_FLAGS);
        all.addAll(List.of("-XX:AOTMode=on", "-XX:AOTCache=" + startupCache));
        cachedLaunches++;
        return launchWithCompilerClassPath(lib, all, args);
    }
    private Run recordStartupCache(String[] args) throws Exception {
        startupCacheChecked = true;
        var capability = new ArrayList<>(STARTUP_CACHE_FLAGS);
        capability.addAll(List.of("-XX:AOTMode=auto", "-version"));
        var supported = process("java", capability);
        if (supported.exit() != 0) return launch(args);
        var compilerLib = fixtureCompilerLib();
        var configuration = sharedRuntimeDirectory.resolve("compiler.aotconf");
        var record = new ArrayList<>(STARTUP_CACHE_FLAGS);
        record.addAll(List.of("-Xlog:aot=off", "-XX:AOTMode=record", "-XX:AOTConfiguration=" + configuration));
        var compilation = launchWithCompilerClassPath(compilerLib, record, args);
        if (compilation.exit() == 0 && Files.isRegularFile(configuration)) assembleStartupCache(compilerLib, configuration);
        var receipt = " AOTConfiguration recorded: " + configuration + "\n";
        var stdout = compilation.out();
        // HotSpot adds this exact receipt after the application's output.
        if (stdout.endsWith(receipt)) stdout = stdout.substring(0, stdout.length() - receipt.length());
        return new Run(compilation.exit(), stdout, compilation.err());
    }
    private void assembleStartupCache(Path compilerLib, Path configuration) throws Exception {
        var archive = sharedRuntimeDirectory.resolve("compiler.aot");
        var options = new ArrayList<>(STARTUP_CACHE_FLAGS);
        options.addAll(List.of("--add-modules=ALL-DEFAULT", "-XX:AOTMode=create", "-XX:AOTConfiguration=" + configuration,
                "-XX:AOTCache=" + archive, "--class-path", compilerClassPath(compilerLib)));
        var assembly = process("java", options);
        if (assembly.exit() == 0 && Files.isRegularFile(archive)) startupCache = archive;
    }
    private Run launchWithCompilerClassPath(Path compilerLib, List<String> options, String[] args) throws Exception {
        options.addAll(List.of("-Duser.home=" + home, "--class-path", compilerClassPath(compilerLib), script.toString()));
        options.addAll(List.of(withPinnedRuntimeOptions(args)));
        return process("java", options);
    }
    private static String compilerClassPath(Path directory) throws IOException {
        try (var entries = Files.list(directory)) {
            return String.join(File.pathSeparator, entries.filter(path -> path.toString().endsWith(".jar"))
                    .sorted().map(Path::toString).toList());
        }
    }
    Run command(String... args) throws Exception {
        return commandWithExactInputs(withPinnedRuntimeOptions(args));
    }

    private Run commandWithExactInputs(String... args) {
        var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
        int exit = CompileCommand.run(absoluteArguments(args).toArray(String[]::new), new PrintStream(out), new PrintStream(err));
        return new Run(exit, out.toString(), err.toString());
    }
    private Run compileFixture(String... args) throws Exception {
        if (compilerWorker == null)
            compilerWorker = new FixtureToolWorker(Files.createDirectory(sharedRuntimeDirectory.resolve("fixture-compiler")),
                    fixtureCompilerLib(), 8);
        var result = compilerWorker.run("compile", absoluteArguments(withPinnedRuntimeOptions(args)), dir);
        fixtureCompiles++;
        return new Run(result.exit(), result.out(), result.err());
    }
    private List<String> absoluteArguments(String[] args) {
        var resolved = new ArrayList<String>();
        boolean entry = false;
        for (var arg : args) {
            resolved.add(arg.startsWith("--") || entry ? arg : dir.resolve(arg).toString());
            entry = arg.equals("--entry");
        }
        return resolved;
    }
    Run compile() throws Exception { return launch("--out", "app", "--entry", "run", "test.ceylon"); }
    private Run compileWithCache() throws Exception { return launchWithCache("--out", "app", "--entry", "run", "test.ceylon"); }

    private void acceptance(String... ids) throws Exception {
        var programs = CliPrograms.programs();
        for (String id : ids) {
            var program = programs.stream().filter(p -> p.id().equals(id)).findFirst().orElseThrow();
            Path directory = Files.createDirectories(dir.resolve(id));
            CliPrograms.execute(program, directory);
            var status = new Properties();
            try (var input = Files.newInputStream(directory.resolve("result.properties"))) { status.load(input); }
            assertEquals("true", status.getProperty("passed"), id + ": " + status.getProperty("cause"));
        }
    }

    @Test void retainedRefinementsUseCheckedDefaultsAndVirtualDispatch() throws Exception {
        acceptance("retained-refinements");
    }

    @Test void localApplicationDescriptorIsValidatedBeforeCheckingItsBody() throws Exception {
        var demo = Files.createDirectories(dir.resolve("sources/demo"));
        var descriptor = demo.resolve("module.ceylon");
        Files.writeString(demo.resolve("run.ceylon"), "shared void run() { print(1); }");
        String[] args = {"--out", "app", "--source-root", "sources", "--entry", "demo::run",
                "sources/demo/module.ceylon", "sources/demo/run.ceylon"};
        for (var invalid : List.of("module other \"1\" {}",
                "module demo \"\" {}", "module demo \"1\" {",
                "module demo \"1 2\" {}")) {
            Files.writeString(descriptor, invalid);
            var result = command(args);
            assertEquals(1, result.exit(), invalid + ": " + result.err());
            assertTrue(result.err().matches("(?s).*module\\.ceylon:[1-9][0-9]*:[1-9][0-9]*: error:.*"), result.err());
            assertFalse(Files.exists(dir.resolve("app")));
        }
        for (var name : List.of("ceylon", "java", "javax.example")) {
            var path = "sources/" + name.replace('.', '/');
            Files.createDirectories(dir.resolve(path));
            Files.writeString(dir.resolve(path + "/module.ceylon"), "module " + name + " \"1\" {}");
            Files.writeString(dir.resolve(path + "/run.ceylon"), "shared void run() {}");
            var rejected = command("--out", "app", "--source-root", "sources", "--entry", name + "::run",
                    path + "/module.ceylon", path + "/run.ceylon");
            assertEquals(1, rejected.exit(), rejected.err());
            assertTrue(rejected.err().contains(name.equals("ceylon") ? "reserved module name" : "Java platform modules"),
                    rejected.err());
            assertFalse(Files.exists(dir.resolve("app")));
        }
        Files.writeString(descriptor, "module demo \"1\" {}");
        var result = command(args);
        assertEquals(0, result.exit(), result.err());
    }

    private static Path upstreamBootstrap() throws IOException {
        var configured = System.getenv("FENIX_BOOTSTRAP_LIB");
        var localData = System.getenv("LOCALAPPDATA");
        var directory = configured != null && !configured.isBlank() ? Path.of(configured)
                : localData == null ? null : Path.of(localData, "ceylon-fenix", "bootstrap", "060c4faecb", "lib");
        assertTrue(directory != null && Files.isDirectory(directory),
                "Provision the pinned upstream JARs and set FENIX_BOOTSTRAP_LIB to their directory. See docs/usage/jvm-execution.md.");
        return directory.toRealPath();
    }

    @Test
    void upstreamRangesShareOneCheckedLoopInThePackagedApplication() throws Exception {
        acceptance("upstream-range", "range-general-inline", "range-control-0", "range-control-1");
    }

    @Test
    void upstreamIntegerRangeSurvivesReturnLocalAndParameter() throws Exception {
        acceptance("range-floor-stop", "range-mixed");
    }

    @Test
    void upstreamStringTraversesDirectlyAndAsAnIterableArgument() throws Exception {
        acceptance("upstream-string");
    }

    @Test
    void upstreamWordCounterUsesTheArgumentsOfEachPackagedLaunch() throws Exception {
        acceptance("upstream-word-count");
    }

    @Test
    void upstreamArgumentsKeepBoundariesAndOrderThroughCheckedHelpers() throws Exception {
        acceptance("argument-boundaries");
    }

    @Test
    void linkedArraySequenceSlicesPreserveNativeIntegerPulls() throws Exception {
        acceptance("array-slices");
    }

    @Test
    void upstreamArrayOrderingUsesAuthenticatedComparisonCases() throws Exception {
        acceptance("array-ordering");
    }

    @Test
    void publicStringSequenceLiteralsKeepRuntimeCarrierAndEvaluationOrder() throws Exception {
        acceptance("public-string-sequences");
    }

    @Test
    void publicAndPrivateTupleStreamsKeepTheirCarriers() throws Exception {
        acceptance("tuple-streams");
    }

    @Test
    void upstreamCharacterExcerptSlicesEachArgumentByCodePoint() throws Exception {
        acceptance("upstream-character-excerpt");
    }

    @Test
    void upstreamCharacterCountUsesTheCheckedPredicateForEachArgument() throws Exception {
        acceptance("upstream-character-count");
    }

    @Test
    void upstreamCharacterFilterDisplaysOnlyVisibleCodePoints() throws Exception {
        acceptance("upstream-character-filter");
    }

    @Test
    void upstreamCharacterMapDisplaysArgumentCodePoints() throws Exception {
        acceptance("upstream-character-map");
    }

    @Test
    void upstreamCharacterFoldChecksumsCommandLineArguments() throws Exception {
        acceptance("upstream-character-fold");
    }

    @Test
    void upstreamMapAndFoldCountUtf8BytesForEachArgument() throws Exception {
        acceptance("upstream-utf8-byte-length");
    }

    @Test
    void upstreamNonemptyMapKeepsFirstAndFoldAcrossTypedHelpers() throws Exception {
        acceptance("upstream-nonempty-map-fold");
    }

    @Test
    void upstreamRuntimePreservesPrivateListedEntryMap() throws Exception {
        acceptance("upstream-listed-entry-map");
    }

    @Test
    void upstreamNonemptyFirstUsesOneGenericBodyForIntegerAndCharacter() throws Exception {
        acceptance("upstream-generic-first");
    }

    private static void assertUpstreamIterableFold(byte[] program, Map<String, Integer> expected) {
        assertReifiedIterableCalls(program, "fold", "Ljava/lang/Object;Lceylon/language/Callable;",
                "Ljava/lang/Object;", expected);
    }

    private static void assertUpstreamIterableMap(byte[] program, Map<String, Integer> expected) {
        assertReifiedIterableCalls(program, "map", "Lceylon/language/Callable;", "Lceylon/language/Iterable;", expected);
    }

    private static void assertReifiedIterableCalls(byte[] program, String operation, String arguments,
            String result, Map<String, Integer> expected) {
        var descriptor = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        var factory = "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.klass(Ljava/lang/Class;[" + descriptor + ")" + descriptor;
        var slot = "ceylon/language/Iterable." + operation + "(" + descriptor + arguments + ")" + result;
        var matching = new java.util.HashMap<String, Integer>();
        for (var method : ClassFile.of().parse(program).methods()) {
            var code = method.code().stream().flatMap(body -> body.elementStream())
                    .filter(java.lang.classfile.Instruction.class::isInstance).toList();
            java.lang.constant.ClassDesc reified = null;
            for (int index = 0; index < code.size(); index++) {
                if (code.get(index) instanceof FieldInstruction field && field.opcode() == Opcode.GETSTATIC
                        && field.name().equalsString("$TypeDescriptor$") && field.type().equalsString(descriptor)) {
                    reified = field.owner().asSymbol();
                }
                if (!(code.get(index) instanceof InvokeInstruction call)) continue;
                var member = memberKey(call);
                if (member.equals(factory) && index >= 3
                        && code.get(index - 3) instanceof java.lang.classfile.instruction.ConstantInstruction load
                        && load.constantValue() instanceof java.lang.constant.ClassDesc type) {
                    reified = type;
                } else if (call.opcode() == Opcode.INVOKEINTERFACE && member.equals(slot)) {
                    assertNotNull(reified, method.methodName().stringValue());
                    assertTrue(expected.keySet().stream().map(name -> "Lceylon/language/" + name + ";").toList()
                            .contains(reified.descriptorString()), reified::descriptorString);
                    matching.merge(reified.displayName(), 1, Integer::sum);
                    reified = null;
                }
            }
        }
        assertEquals(expected, matching, slot);
    }

    private static void assertUpstreamIterableFilter(Path classes, String element, String unbox) throws IOException {
        assertUpstreamIterablePredicate(classes, "filter", "Lceylon/language/Iterable;", element, unbox);
        var program = Files.readAllBytes(classes.resolve(UPSTREAM_PROGRAM + ".class"));
        assertTrue(invocations(program).stream().anyMatch(call ->
                memberKey(call).equals("ceylon/language/" + element + "." + unbox)));
    }

    private static void assertUpstreamIterablePredicate(Path classes, String name, String result,
            String element, String unbox) throws IOException {
        var program = classes.resolve(UPSTREAM_PROGRAM + ".class");
        var slot = "ceylon/language/Iterable." + name + "(Lceylon/language/Callable;)" + result;
        assertEquals(1, invocations(Files.readAllBytes(program)).stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                && memberKey(call).equals(slot)).count(), slot);
        var unboxKey = "ceylon/language/" + element + "." + unbox;
        var boxKey = "ceylon/language/Boolean.instance(Z)Lceylon/language/Boolean;";
        try (var siblings = Files.list(program.getParent())) {
            for (var sibling : siblings.filter(path -> path.getFileName().toString().endsWith(".class")).toList()) {
                var model = ClassFile.of().parse(Files.readAllBytes(sibling));
                if (model.superclass().stream().noneMatch(owner ->
                        owner.asInternalName().equals("org/eclipse/ceylon/compiler/java/language/AbstractCallable"))) continue;
                var calls = invocations(Files.readAllBytes(sibling)).stream().map(CompileCommandTest::memberKey).toList();
                if (calls.contains(unboxKey) && calls.contains(boxKey)) return;
            }
        }
        fail("Missing upstream Callable bridge with " + unboxKey + " and " + boxKey);
    }

    private static void assertUpstreamIterableSlices(List<InvokeInstruction> calls, long skips, long takes) {
        for (var operation : Map.of("skip", skips, "take", takes).entrySet()) {
            var slot = "ceylon/language/Iterable." + operation.getKey() + "(J)Lceylon/language/Iterable;";
            assertEquals(operation.getValue().longValue(), calls.stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                    && memberKey(call).equals(slot)).count(), operation.getKey());
        }
    }

    @Test
    void upstreamBallotTallyPassesFrequencyMapBetweenCheckedHelpers() throws Exception {
        acceptance("upstream-ballot-tally");
    }

    @Test
    void upstreamBallotLookupReportsSelectedCountsFromOnePackagedApplication() throws Exception {
        acceptance("upstream-ballot-lookup");
    }

    private static void assertUpstreamMapLookups(byte[] main, long expected) {
        assertEquals(expected, invocations(main).stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                && memberKey(call).equals("ceylon/language/Map.get(Ljava/lang/Object;)Ljava/lang/Object;")).count());
    }

    @Test
    void upstreamCharacterHistogramCountsCodePointsInEachArgument() throws Exception {
        acceptance("upstream-character-histogram");
    }

    private void assertFrequencyMapCalls(UpstreamApplication app, String key) throws IOException {
        var source = app.source();
        var type = "ceylon.language.Map<? extends ceylon.language." + key + ", ? extends ceylon.language.Integer>";
        assertTrue(source.lines().anyMatch(line -> line.contains("static " + type + " ")), source);
        assertTrue(source.lines().anyMatch(line -> line.contains("static void ") && line.contains("(" + type + " ")), source);
        var calls = invocations(Files.readAllBytes(dir.resolve("stock-classes/" + UPSTREAM_PROGRAM + ".class")));
        assertTrue(calls.stream().anyMatch(call -> call.owner().asInternalName().equals("ceylon/language/Iterable")
                && call.name().equalsString("frequencies")));
        assertTrue(calls.stream().anyMatch(call -> call.owner().asInternalName().equals("ceylon/language/Map")
                && call.name().equalsString("iterator")));
    }

    @Test
    void upstreamFrequencyMapSurvivesLocalStorageWithLiteralBallots() throws Exception {
        acceptance("local-frequency");
    }

    @Test
    void upstreamTraversalAndPrivatePositionQueriesPreserveScalarResults() throws Exception {
        acceptance("upstream-local-position");
    }

    @Test
    void upstreamIteratorBoundaryKeepsLocalObjectInstancesPrivate() throws Exception {
        acceptance("upstream-private-iterator");
    }

    @Test
    void upstreamIntegerFrequencyEntriesKeepTheirTypesThroughHelpers() throws Exception {
        acceptance("integer-frequency");
    }

    @Test
    void upstreamCharacterFrequencyLookupsRunFallbackOnlyOnMiss() throws Exception {
        acceptance("upstream-character-lookups");
    }

    private void assertFrequencyOutput(UpstreamApplication app, List<String> expected, String... arguments) throws Exception {
        var run = launchUpstreamApplication(app, arguments);
        assertEquals(0, run.exit(), run.err());
        assertEquals("", run.err());
        assertEquals(expected, run.out().lines().sorted().toList());
    }

    private static final String UPSTREAM_PROGRAM = "org/eclipse/ceylon/fenix/generated/Program";

    private record UpstreamApplicationFixture(String runtimeClassPath, String[] compileArguments) {}

    private record UpstreamApplication(String source, String classPath, String mainClass) {}

    private Run launchUpstreamApplication(UpstreamApplication app, String... arguments) throws Exception {
        var command = new ArrayList<>(List.of("-cp", app.classPath(), app.mainClass()));
        command.addAll(List.of(arguments));
        return process("java", command);
    }

    private static String upstreamRuntimeClassPath() throws IOException {
        return upstreamRuntimeClassPath(upstreamLanguageJar());
    }

    private static String upstreamRuntimeClassPath(Path language) {
        return String.join(File.pathSeparator, upstreamRuntimePaths(language).stream().map(Path::toString).toList());
    }

    private static List<Path> upstreamRuntimePaths(Path language) {
        return List.of(language, language.resolveSibling("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar"),
                language.resolveSibling("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar"));
    }

    private static URL[] upstreamRuntimeUrls(Path language) throws IOException {
        var paths = upstreamRuntimePaths(language);
        var urls = new URL[paths.size()];
        for (var index = 0; index < urls.length; index++) urls[index] = paths.get(index).toUri().toURL();
        return urls;
    }

    private static List<String> upstreamRuntimeOptions(Path language) throws IOException {
        var runtime = upstreamRuntimePaths(language);
        var common = runtime.get(1);
        var model = runtime.getLast();
        if (!Files.isRegularFile(common)) common = upstreamBootstrap().resolve(common.getFileName());
        if (!Files.isRegularFile(model)) model = upstreamBootstrap().resolve(model.getFileName());
        return List.of("--language-runtime", runtime.getFirst().toString(),
                "--java-dependency", common.toString(), "--java-dependency", model.toString());
    }

    private static String[] withUpstreamRuntime(Path language, String... compileArgs) throws IOException {
        var arguments = new ArrayList<>(upstreamRuntimeOptions(language));
        arguments.addAll(List.of(compileArgs));
        return arguments.toArray(String[]::new);
    }

    private static Path upstreamLanguageJar() throws IOException {
        return upstreamBootstrap().resolve("ceylon.language-1.3.4-SNAPSHOT.jar");
    }

    static String[] withPinnedRuntimeOptions(String... args) throws IOException {
        if (List.of(args).contains("--language-runtime")) return args;
        return withUpstreamRuntime(upstreamLanguageJar(), args);
    }

    private static String applicationClassPath(String application) throws IOException {
        return application + File.pathSeparator + upstreamRuntimeClassPath();
    }

    private static URL[] applicationUrls(Path application) throws IOException {
        var urls = new ArrayList<URL>();
        urls.add(application.toUri().toURL());
        urls.addAll(List.of(upstreamRuntimeUrls(upstreamLanguageJar())));
        return urls.toArray(URL[]::new);
    }

    @Test void stagedCompilerKeepsCompilerClassesAndCheckerBootstrap() throws Exception {
        try (var jvm = new JarFile(lib.resolve("jvm-0.1.0.jar").toFile());
             var checker = new JarFile(lib.resolve("typechecker-0.1.0.jar").toFile())) {
            assertNotNull(jvm.getJarEntry("org/eclipse/ceylon/fenix/jvm/CeylonJvmCompiler.class"));
            var unexpected = jvm.stream().filter(entry -> !entry.isDirectory()).map(JarEntry::getName)
                    .filter(name -> name.startsWith("ceylon/language/")
                            || name.startsWith("org/eclipse/ceylon/fenix/jvm/library/")
                            || name.startsWith("org/eclipse/ceylon/fenix/jvm/numeric/")
                            || name.startsWith("org/eclipse/ceylon/fenix/jvm/numeric-abi/"))
                    .toList();
            assertEquals(List.of(), unexpected);
            assertNotNull(checker.getJarEntry("org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Number.ceylon"));
        }
    }

    private Run launchApplicationJar(String jarName) throws Exception {
        try (var jar = new JarFile(dir.resolve(jarName).toFile())) {
            var main = jar.getManifest().getMainAttributes().getValue(java.util.jar.Attributes.Name.MAIN_CLASS);
            assertNotNull(main, "Packaged program must declare its main class");
            return process("java", List.of("-Xverify:all", "-cp",
                    applicationClassPath(jarName), main));
        }
    }

    private UpstreamApplicationFixture prepareUpstreamApplication(String fixture) throws IOException {
        var bootstrap = upstreamBootstrap();
        var language = bootstrap.resolve("ceylon.language-1.3.4-SNAPSHOT.jar");
        var common = bootstrap.resolve("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar");
        var model = bootstrap.resolve("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar");
        var classPath = String.join(File.pathSeparator, language.toString(), common.toString(), model.toString());
        var sources = Files.createDirectories(dir.resolve("sources/demo"));
        for (var name : List.of("module.ceylon", "run.ceylon")) {
            try (var input = getClass().getResourceAsStream("/programs/" + fixture + "/demo/" + name)) {
                Files.copy(Objects.requireNonNull(input), sources.resolve(name));
            }
        }
        var arguments = new String[]{"--out", "app", "--entry", "demo::run", "--source-root", "sources",
                "--language-runtime", language.toString(), "--java-dependency", common.toString(),
                "--java-dependency", model.toString(), "sources/demo/module.ceylon", "sources/demo/run.ceylon"};
        return new UpstreamApplicationFixture(classPath, arguments);
    }

    private UpstreamApplication packageUpstreamApplication(String name) throws Exception {
        return packageUpstreamApplication(name, false);
    }

    private UpstreamApplication packageUpstreamApplication(String name, boolean hasSourceIterableRefinement) throws Exception {
        var fixture = prepareUpstreamApplication(name);
        var emitted = dir.resolve("app/src/" + UPSTREAM_PROGRAM + ".java");
        var compiled = launchWithCache(fixture.compileArguments());
        assertEquals(0, compiled.exit(), compiled.err());
        var unchecked = "Note: " + emitted + " uses unchecked or unsafe operations.\n"
                + "Note: Recompile with -Xlint:unchecked for details.\n";
        assertTrue(compiled.err().isEmpty() || hasSourceIterableRefinement && compiled.err().replace("\r\n", "\n").equals(unchecked),
                compiled::err);

        var classes = Files.createDirectory(dir.resolve("stock-classes"));
        var stock = compileFixtureSources(classes, fixture.runtimeClassPath(), emitted.toString());
        assertEquals(0, stock.exit(), stock.err());
        assertEquals("", stock.out());
        assertTrue(stock.err().isEmpty() || hasSourceIterableRefinement && stock.err().replace("\r\n", "\n").equals(unchecked),
                stock::err);
        var artifact = dir.resolve("app.jar");
        assertBatchExit("", packFixture(artifact.toString(), classes.toString()));
        return new UpstreamApplication(Files.readString(emitted),
                artifact + File.pathSeparator + fixture.runtimeClassPath(), UPSTREAM_PROGRAM.replace('/', '.'));
    }

    private void assertUpstreamFormatterLibrary(Path language, Path common, Path model, String classPath) throws Exception {
        var sources = Files.createDirectories(dir.resolve("formatter-sources/consumer"));
        var resource = "/programs/language-slice/float-singleton/consumer/FormatterInputs.ceylon";
        try (var input = getClass().getResourceAsStream(resource)) {
            Files.copy(Objects.requireNonNull(input), sources.resolve("FormatterInputs.ceylon"));
        }
        var artifact = dir.resolve("upstream-formatter-consumer.jar");
        var compiled = launchWithCache("--library", "--source-root", "formatter-sources", "--out", artifact.toString(),
                "--language-runtime", language.toString(), "--java-dependency", common.toString(),
                "--java-dependency", model.toString(), sources.resolve("FormatterInputs.ceylon").toString());
        assertEquals(0, compiled.exit(), compiled.err());
        assertEquals("", compiled.err());
        try (var jar = new JarFile(artifact.toFile())) {
            var caller = jarBytes(jar, "consumer/FormatterInputs.class");
            assertEquals(Set.of("consumer/FormatterInputs.class"), jarClassDigests(artifact).keySet());
            var factory = "ceylon/language/span_.span(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;"
                    + "Lceylon/language/Enumerable;Lceylon/language/Enumerable;)Lceylon/language/Range;";
            assertTrue(methodCalls(caller, "span", "(II)Lceylon/language/Range;").stream()
                    .anyMatch(call -> call.opcode() == Opcode.INVOKESTATIC && memberKey(call).equals(factory)));
            assertTrue(methodCalls(caller, "cursor", "(Lceylon/language/Range;)Lceylon/language/Iterator;").stream()
                    .anyMatch(call -> memberKey(call).endsWith(".iterator()Lceylon/language/Iterator;")));
        }
        try (var input = getClass().getResourceAsStream("/programs/upstream-range/FormatterUpstreamObserver.java")) {
            Files.copy(Objects.requireNonNull(input), dir.resolve("FormatterUpstreamObserver.java"));
        }
        var observerPath = artifact + File.pathSeparator + classPath;
        assertBatchExit("", compileObserver(observerPath, "FormatterUpstreamObserver.java"));
        assertBatchExit("upstream FormatterInputs owns real Character ranges and cursors\n",
                process("java", List.of("-Xverify:all", "-cp",
                        "observer" + File.pathSeparator + observerPath, "FormatterUpstreamObserver",
                        language.toString(), artifact.toString())));
    }

    private void assertUpstreamCharacterSpanLoaded(Path runtime, String log) throws IOException {
        assertLoadedFromUpstream(runtime, log, "span_", "Span");
    }

    private void assertLoadedFromUpstream(Path runtime, String log, String... owners) throws IOException {
        var source = runtime.toUri().toURL().toString();
        var loaded = Files.readString(dir.resolve(log));
        for (var owner : owners) {
            assertTrue(loaded.lines().anyMatch(line -> line.contains("ceylon.language." + owner + " source: " + source)),
                    () -> "Expected upstream runtime owner " + owner + " from " + source);
        }
    }

    private void assertObjectIterationDescriptors(String classPath, String program) throws Exception {
        Files.writeString(dir.resolve("IterationDescriptors.java"), """
                import java.lang.reflect.ParameterizedType;
                import ceylon.language.Iterable;
                import ceylon.language.impl.BaseIterable;
                import ceylon.language.impl.BaseIterator;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                class IterationDescriptors {
                    static Object instantiateObjectCarrier(Class<?> program, Class<?> base) throws Exception {
                        for (var type : program.getDeclaredClasses()) {
                            if (type.getGenericSuperclass() instanceof ParameterizedType superclass
                                    && superclass.getRawType() == base
                                    && superclass.getActualTypeArguments()[0] == Object.class) {
                                var constructor = type.getDeclaredConstructor();
                                constructor.setAccessible(true);
                                return constructor.newInstance();
                            }
                        }
                        throw new AssertionError("Missing generated Object carrier for " + base);
                    }

                    static void checkElement(Object value) {
                        var descriptor = ((TypeDescriptor.Generic) ((ReifiedType) value).$getType$()).getTypeArguments()[0];
                        if (!ceylon.language.Object.$TypeDescriptor$.equals(descriptor))
                            throw new AssertionError("Wrong Ceylon Object descriptor for " + value.getClass() + ": " + descriptor);
                    }

                    public static void main(String[] args) throws Exception {
                        var program = Class.forName(args[0]);
                        var producer = (Iterable<?, ?>) instantiateObjectCarrier(program, BaseIterable.class);
                        checkElement(producer);
                        checkElement(instantiateObjectCarrier(program, BaseIterator.class));
                        checkElement(producer.sequence());
                    }
                }
                """);
        assertBatchExit("", compileObserver(classPath, "IterationDescriptors.java"));
        assertBatchExit("", process("java", List.of("-cp", dir.resolve("observer") + File.pathSeparator + classPath,
                "IterationDescriptors", program)));
    }

    private static void assertSharedUpstreamLoops(byte[] bytes, String program, Long... expectedCalls) {
        var loops = ClassFile.of().parse(bytes).methods().stream().filter(method -> method.code().stream()
                .flatMap(code -> code.elementList().stream()).filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).anyMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE
                        && call.owner().asInternalName().equals("ceylon/language/Iterable")
                        && call.name().equalsString("iterator"))).toList();
        var calls = invocations(bytes).stream().filter(call -> call.owner().asInternalName().equals(program)).toList();
        assertEquals(List.of(expectedCalls), loops.stream()
                .map(loop -> calls.stream().filter(call -> call.name().equalsString(loop.methodName().stringValue())).count())
                .sorted().toList());
    }
    private static final String FIRST_ASSERTION = "iterator for nonempty iterable must produce at \nleast one element";
    private static final String SEQUENCE_ASSERTION = "nonempty stream has no elements";
    private static final String BROKEN_TEXT_PRODUCER = """
        class Cursor() satisfies Iterator<String?> {
            shared actual String?|Finished next() { print("pull"); return finished; }
        }
        class Broken() satisfies {String?+} {
            shared actual Iterator<String?> iterator() { print("iterator"); return Cursor(); }
        }
        """;
    private static final String BROKEN_TEXT_STREAM = BROKEN_TEXT_PRODUCER + """
        shared void run() {
            {String?*} widened=Broken();
            print(widened.defaultNullElements("fallback").first else "bad");
        }
        shared void reduce() {
            value operation=Broken().reduce<String?>;
            print(operation((String? partial,String? item)=>"unexpected callback") else "bad");
        }
        """;
    private static final String BROKEN_SEQUENCE_STREAM = BROKEN_TEXT_PRODUCER + """
        shared void snapshot() {
            {String?*} widened = Broken();
            value operation = widened.sequence;
            operation();
            print("bad");
        }
        """;
    private void assertStreamAssertionProcess(String classpath, String message) throws Exception {
        var failed = process("java", List.of("-cp", classpath,
                "run_"));
        assertNotEquals(0, failed.exit, failed.err);
        assertEquals("iterator\npull\n", failed.out);
        assertTrue(failed.err.startsWith("Exception in thread \"main\" ceylon.language.AssertionError \"" + message + "\""), failed.err);
    }
    @Test void invokesOriginalExtremaWithSeparateJavaConsumer() throws Exception {
        var output = dir.resolve("ordering.jar");
        stageUpstreamRuntime(output);
        Files.writeString(dir.resolve("ExtremaConsumer.java"), """
                import ceylon.language.Comparable;
                import ceylon.language.Comparable$impl;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
                import ceylon.language.Comparison;
                import ceylon.language.equal_;
                import ceylon.language.larger_;
                import ceylon.language.smaller_;
                import ceylon.language.largest_;
                import ceylon.language.smallest_;
                import java.util.ArrayList;
                import java.util.List;
                import java.util.function.BiFunction;

                public class ExtremaConsumer {
                    static class Rank implements Comparable<Rank> {
                        static final TypeDescriptor TYPE = TypeDescriptor.klass(Rank.class);
                        private final Comparable$impl<Rank> defaults = new Comparable$impl<>(TYPE, this);
                        public Comparable$impl<Rank> $ceylon$language$Comparable$impl() { return defaults; }
                        public boolean smallerThan(Rank other) { return defaults.smallerThan(other); }
                        public boolean largerThan(Rank other) { return defaults.largerThan(other); }
                        public boolean notSmallerThan(Rank other) { return defaults.notSmallerThan(other); }
                        public boolean notLargerThan(Rank other) { return defaults.notLargerThan(other); }
                        final List<String> events;
                        final String name;
                        Rank argument;
                        Comparison result = equal_.get_();
                        boolean reflexive = true;
                        RuntimeException equalityFailure;
                        RuntimeException comparisonFailure;

                        Rank(List<String> events, String name) { this.events = events; this.name = name; }
                        public boolean equals(Object other) {
                            events.add(name + ".equals");
                            require(other == this, "reflexivity operand identity");
                            if (equalityFailure != null) throw equalityFailure;
                            return reflexive;
                        }
                        public Comparison compare(Rank other) {
                            events.add(name + ".compare");
                            require(other == argument && argument != null, "comparison operand identity");
                            if (comparisonFailure != null) throw comparisonFailure;
                            return result;
                        }
                    }

                    static final class OverrideRank extends Rank {
                        boolean directChoice;
                        OverrideRank(List<String> events) { super(events, "y"); }
                        public boolean smallerThan(Rank other) {
                            events.add("y.smallerThan");
                            return directChoice || !super.smallerThan(other);
                        }
                        public boolean largerThan(Rank other) {
                            events.add("y.largerThan");
                            return directChoice || !super.largerThan(other);
                        }
                    }

                    static void require(boolean condition, String problem) {
                        if (!condition) throw new AssertionError(problem);
                    }
                    static void events(List<String> actual, String... expected) {
                        require(actual.equals(List.of(expected)), "events " + actual);
                        actual.clear();
                    }
                    static void sameFailure(Runnable operation, RuntimeException expected) {
                        try { operation.run(); } catch (RuntimeException actual) {
                            require(actual == expected, "failure identity");
                            return;
                        }
                        throw new AssertionError("missing failure");
                    }

                    static void check(String label, BiFunction<Rank, Rank, Rank> extrema,
                            Comparison wins, Comparison loses, String overrideSlot) {
                        var trace = new ArrayList<String>();
                        var x = new Rank(trace, "x");
                        var y = new Rank(trace, "y");
                        y.argument = x;

                        require(extrema.apply(x, y) == x, "tie preserves left identity");
                        events(trace, "x.equals", "y.compare");
                        y.result = wins;
                        require(extrema.apply(x, y) == y, "right wins");
                        events(trace, "x.equals", "y.compare");
                        y.result = loses;
                        require(extrema.apply(x, y) == x, "right loses");
                        events(trace, "x.equals", "y.compare");

                        var failure = new IllegalStateException("injected");
                        x.reflexive = false;
                        y.comparisonFailure = failure;
                        require(extrema.apply(x, y) == y, "nonreflexive left");
                        events(trace, "x.equals");
                        x.reflexive = true;
                        x.equalityFailure = failure;
                        sameFailure(() -> extrema.apply(x, y), failure);
                        events(trace, "x.equals");
                        x.equalityFailure = null;
                        sameFailure(() -> extrema.apply(x, y), failure);
                        events(trace, "x.equals", "y.compare");

                        var override = new OverrideRank(trace);
                        override.argument = x;
                        override.result = wins;
                        require(extrema.apply(x, override) == x, "right override reverses original default");
                        events(trace, "x.equals", overrideSlot, "y.compare");
                        override.directChoice = true;
                        override.comparisonFailure = failure;
                        require(extrema.apply(x, override) == override, "right override supplies its own result");
                        events(trace, "x.equals", overrideSlot);
                        System.out.println(label);
                    }

                    public static void main(String[] args) {
                        require(smallest_.class.getClassLoader() == Comparable.class.getClassLoader()
                                && largest_.class.getClassLoader() == Comparison.class.getClassLoader(), "runtime owners");
                        check("smallest", (x, y) -> smallest_.smallest(Rank.TYPE, x, y), smaller_.get_(), larger_.get_(), "y.smallerThan");
                        check("largest", (x, y) -> largest_.largest(Rank.TYPE, x, y), larger_.get_(), smaller_.get_(), "y.largerThan");
                    }
                }
                """);
        Files.createDirectory(dir.resolve("empty"));
        var compiled = process("javac", List.of("--release", "25", "-proc:none", "-implicit:none", "-cp",
                upstreamRuntimeClassPath(output), "--source-path", "empty", "--module-path", "empty", "-d", "consumer", "ExtremaConsumer.java"));
        assertBatchExit("", compiled);
        var run = process("java", List.of("-cp",
                "consumer" + File.pathSeparator + upstreamRuntimeClassPath(output), "ExtremaConsumer"));
        assertBatchExit("smallest\nlargest\n", run);
    }

    @Test void linksHistoricalLanguageRuntimeAcrossProcessesAndApplicationLoaders() throws Exception {
        acceptance("linked-scalar-boxes", "language-leaves");
    }

    @Test void linkedPlatformLeavesKeepCheckedAliasesAndObjectIdentity() throws Exception {
        acceptance("platform-leaves");
    }

    @Test void linkedIdentityHashUsesTheAuthenticatedBooleanBox() throws Exception {
        acceptance("boolean-identity");
    }

    @Test void nativeClassNameArchiveLinksThroughPublicCliWithVerifiedOwner() throws Exception {
        acceptance("native-class-name");
    }

    private String boxedScalarOracle() throws IOException {
        try (var input = getClass().getResourceAsStream("/programs/language-slice/boxed.out")) {
            return new String(input.readAllBytes(), UTF_8);
        }
    }

    @Test void linksBoxedFloatWithoutDuplicatingItsRuntimeOwner() throws Exception {
        acceptance("boxed-float");
    }

    @Test void transportsFloatThroughIndependentlyCompiledSingletonConsumers() throws Exception {
        acceptance("float-replay");
    }

    private void verifyStringBuilderRefusal(Path runtime, String root) throws Exception {
        var source = root + "/consumer/UnsupportedBuilder.ceylon";
        Files.writeString(dir.resolve(source), """
                shared class UnsupportedBuilder() {
                    shared StringBuilder insert(StringBuilder builder) => builder.insert(0, "x");
                }
                """);
        var refused = command(withUpstreamRuntime(runtime, "--library", "--out", "refused-builder.jar", "--source-root", root, source));
        assertEquals(1, refused.exit, refused.err);
        assertTrue(refused.err.contains("UnsupportedBuilder.ceylon:2:"), refused.err);
        assertFalse(Files.exists(dir.resolve("refused-builder.jar")));
    }

    private void verifyInferredJavaCatch(Path runtime, String source) throws Exception {
        var nativeInput = Files.createDirectory(dir.resolve("native-input"));
        var failureClass = nativeInput.resolve("floatparser/NativeFailures.class");
        Files.createDirectories(failureClass.getParent());
        try (var input = getClass().getResourceAsStream("/floatparser/NativeFailures.class")) {
            Files.copy(input, failureClass);
        }
        var compiled = command(withUpstreamRuntime(runtime, "--out", "native-catch", "--entry", "nativeCatch", "--java-dependency", nativeInput.toString(), source));
        assertEquals(0, compiled.exit, compiled.err);
        var launched = process("java", List.of("-Xverify:all", "-cp",
                String.join(File.pathSeparator, "native-catch/classes", nativeInput.toString(), upstreamRuntimeClassPath(runtime)),
                "run_"));
        assertEquals(1, launched.exit, launched.err);
        assertEquals("0\nunderlying Ω\ndirect 😀\n", launched.out);
        assertTrue(launched.err.contains("java.lang.AssertionError: native error escaped"), launched.err);
    }

    private void verifyFloatRuntimeRefusals(Path runtime, Path app, Path producer, Path consumer, String root, String source)
            throws Exception {
        var protectedDigests = new LinkedHashMap<Path, String>();
        for (var artifact : List.of(app, producer, consumer)) protectedDigests.put(artifact, sha256(Files.readAllBytes(artifact)));
        var altered = runtime.resolveSibling("changed-float.jar");
        rewriteRuntime(runtime, altered, "ceylon/language/Float.class", new byte[] {0});
        var refused = command(withUpstreamRuntime(altered, "--library", "--source-root", root, "--out", "refused-float.jar", source));
        assertEquals(2, refused.exit, refused.err);
        assertTrue(refused.err.contains("archive fingerprint mismatch"), refused.err);
        assertFalse(Files.exists(dir.resolve("refused-float.jar")));
        for (var artifact : protectedDigests.entrySet())
            assertEquals(artifact.getValue(), sha256(Files.readAllBytes(artifact.getKey())));
    }

    @Test void transportsByteThroughIndependentlyCompiledSingletonConsumers() throws Exception {
        acceptance("byte-replay-scalar", "byte-replay");
    }

    private void verifyNumberProtocolRefusals(Path runtime, Path library, String root, String source) throws Exception {
        var wrong = root + "/witness/Wrong.ceylon";
        Files.writeString(dir.resolve(wrong), """
                shared abstract class WrongSelf() satisfies Number<Step> {}
                shared class Wrong() {
                    shared Step wrongArgument(Exponentiable<Step,Count> number, Step exponent) => number.power(exponent);
                }
                """);
        var rejected = command(withUpstreamRuntime(runtime, "--library", "--source-root", root, "--out", "refused-number.jar", source, wrong));
        assertEquals(1, rejected.exit, rejected.err);
        assertTrue(rejected.err.contains("self type constraint on type parameter 'Other' of 'Number'"), rejected.err);
        assertTrue(rejected.err.contains("'Step' is not assignable to 'Count'"), rejected.err);
        assertFalse(Files.exists(dir.resolve("refused-number.jar")));

        Files.writeString(dir.resolve(wrong), Files.readString(dir.resolve(source)).replace(
                "Exponentiable<Step,Count>", "Exponentiable<Step,Integer>").replace("Count exponent", "Integer exponent")
                .replace("n ^ exponent.n", "n ^ exponent") + """
                shared class WrongBound() {
                    shared Exponentiable<Step,String> fail(Exponentiable<Step,String> number) => number;
                }
                """);
        var primitiveExponent = command(withUpstreamRuntime(runtime, "--library", "--source-root", root, "--out", "refused-number.jar", wrong));
        assertEquals(1, primitiveExponent.exit, primitiveExponent.err);
        assertEquals(2, primitiveExponent.err.lines().filter(line -> line.contains(
                "Linked Exponentiable requires an exact Numeric exponent source type")).count(), primitiveExponent.err);
        assertFalse(Files.exists(dir.resolve("refused-number.jar")));

        var exponentiable = "ceylon/language/Exponentiable.class";
        var substitution = ClassFile.of().build(ClassDesc.of("ceylon.language.Exponentiable"), owner -> owner
                .withFlags(ClassFile.ACC_PUBLIC | ClassFile.ACC_ABSTRACT | ClassFile.ACC_INTERFACE)
                .withMethod("power", MethodTypeDesc.of(ConstantDescs.CD_Object, ConstantDescs.CD_String),
                        ClassFile.ACC_PUBLIC | ClassFile.ACC_ABSTRACT, ignored -> {}));
        var changed = dir.resolve("changed-exponentiable.jar");
        rewriteRuntime(runtime, changed, exponentiable, substitution);
        var digest = sha256(Files.readAllBytes(library));
        var refused = command("--library", "--source-root", root, "--out", "refused-number.jar",
                "--language-runtime", changed.toString(), source);
        assertEquals(2, refused.exit, refused.err);
        assertTrue(refused.err.contains("archive fingerprint mismatch"), refused.err);
        assertFalse(Files.exists(dir.resolve("refused-number.jar")));
        assertEquals(digest, sha256(Files.readAllBytes(library)));
    }

    private static void verifyNumberProtocolBytecode(Path library) throws Exception {
        var signature = java.lang.classfile.Attributes.signature();
        var selfSlot = "(Lceylon/language/Numeric;)Lceylon/language/Exponentiable;";
        var compareSlot = "(Lceylon/language/Comparable;)Lceylon/language/Comparison;";
        try (var witness = new JarFile(library.toFile())) {
            var step = jarBytes(witness, "witness/Step.class");
            var model = ClassFile.of().parse(step);
            assertEquals("Ljava/lang/Object;Lceylon/language/Number<Lwitness/Step;>;"
                    + "Lceylon/language/Exponentiable<Lwitness/Step;Lwitness/Count;>;",
                    model.findAttribute(signature).orElseThrow().signature().stringValue());
            var raised = model.methods().stream().filter(method -> method.methodName().equalsString("raised")).findFirst().orElseThrow();
            assertEquals("(Lceylon/language/Exponentiable<Lwitness/Step;Lwitness/Count;>;Lwitness/Count;)Lwitness/Step;",
                    raised.findAttribute(signature).orElseThrow().signature().stringValue());
            assertEquals(List.of("ceylon/language/Exponentiable.power" + selfSlot), interfaceCalls(step, "raised"));
            assertEquals(List.of("ceylon/language/Comparable.compare" + compareSlot), interfaceCalls(step, "compareThroughNumber"));
            var bridge = model.methods().stream().filter(method -> method.methodName().equalsString("power")
                    && method.flags().has(java.lang.reflect.AccessFlag.BRIDGE)).findFirst().orElseThrow();
            assertEquals(selfSlot, bridge.methodType().stringValue());
            var instructions = bridge.code().orElseThrow().elementStream().toList();
            assertTrue(instructions.stream().anyMatch(element -> element instanceof TypeCheckInstruction cast
                    && cast.opcode() == Opcode.CHECKCAST && cast.type().asInternalName().equals("witness/Count")));
            assertTrue(instructions.stream().anyMatch(element -> element instanceof InvokeInstruction call
                    && memberKey(call).equals("witness/Step.power(Lwitness/Count;)Lwitness/Step;")));
            assertEquals(Set.of("witness/Step.class", "witness/Count.class"), jarClassDigests(library).keySet());
            var declarations = jarText(witness, "META-INF/ceylon-fenix/declarations.tsv");
            assertTrue(declarations.contains("satisfies\twitness.Step\tNumber<witness.Step>"));
            assertTrue(declarations.contains("satisfies\twitness.Step\tExponentiable<witness.Step,witness.Count>"));

        }
    }

    private static byte[] jarBytes(JarFile jar, String entry) throws IOException {
        try (var input = jar.getInputStream(jar.getJarEntry(entry))) {
            return input.readAllBytes();
        }
    }

    private static void copyReplayLibrary(Path library, Path destination) throws IOException {
        try (var archive = new JarFile(library.toFile())) {
            for (var name : archive.stream().filter(entry -> entry.getName().endsWith(".class")).map(JarEntry::getName).toList()) {
                var target = destination.resolve(name);
                assertFalse(Files.exists(target), "replay class collision: " + name);
                Files.createDirectories(target.getParent());
                try (var input = archive.getInputStream(archive.getJarEntry(name))) {
                    Files.copy(input, target);
                }
            }
        }
    }

    private static void copyReplayClass(Path source, Path destination, String name) throws IOException {
        var target = destination.resolve(name);
        assertFalse(Files.exists(target), "replay class collision: " + name);
        Files.createDirectories(target.getParent());
        Files.copy(source.resolve(name), target);
    }

    private Run verifiedFloatReplay(Path application, Path runtime) throws Exception {
        return process("java", List.of("-Dfenix.replay.application=" + application, "-Dfenix.replay.runtime=" + runtime,
                "-Xverify:all", "-cp",
                application + File.pathSeparator + upstreamRuntimeClassPath(runtime), "run_"));
    }

    private static void verifyFloatReplayAdapter(byte[] adapter) {
        var calls = methodInstructions(adapter, "observe").stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
        assertTrue(calls.containsAll(List.of("producer/Producer.one(D)Lceylon/language/Singleton;",
                "producer/Values.<init>(JZ)V", "consumer/Consumer.sign(Lceylon/language/Number;)J",
                "consumer/Consumer.fraction(Lceylon/language/Number;)D",
                "consumer/Consumer.powerOf(Lceylon/language/Exponentiable;D)D",
                "consumer/Consumer.sum(Lceylon/language/Iterable;)D", "consumer/Consumer.product(Lceylon/language/Iterable;)D")),
                calls::toString);
    }

    private Run compileNumericReplay(String output, Path runtime, List<String> sources, Path... dependencies) throws Exception {
        var arguments = new ArrayList<>(upstreamRuntimeOptions(runtime));
        arguments.addAll(List.of("--out", output, "--entry", "combinedFloat"));
        for (var dependency : dependencies) arguments.addAll(List.of("--java-dependency", dependency.toString()));
        arguments.addAll(sources);
        return command(arguments.toArray(String[]::new));
    }

    private static void verifyNumericReplayBytecode(Path classes) throws IOException {
        var generated = classes.resolve("org/eclipse/ceylon/fenix/generated");
        var program = Files.readAllBytes(generated.resolve("Program.class"));
        var entry = methodInstructions(program, "main").stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        var replayCalls = methodInstructions(program, entry).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).toList();
        assertEquals(2, replayCalls.size());
        assertEquals("org/eclipse/ceylon/fenix/generated/Program", replayCalls.getFirst().owner().asInternalName());
        assertEquals("replay/FloatWitness.observe()V", memberKey(replayCalls.getLast()));
        var numeric = replayCalls.getFirst().name().stringValue();
        var entryCalls = methodInstructions(program, numeric).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).toList();
        var calls = entryCalls.stream().map(CompileCommandTest::memberKey).toList();
        assertTrue(calls.containsAll(List.of("ceylon/language/Byte.instance(B)Lceylon/language/Byte;",
                "ceylon/language/Byte.byteValue()B", "ceylon/language/Float.instance(D)Lceylon/language/Float;",
                "ceylon/language/Float.doubleValue()D", "ceylon/language/Float.equals(DLjava/lang/Object;)Z",
                "ceylon/language/Integer.equals(JLjava/lang/Object;)Z")), calls::toString);

    }

    private void verifyNumericReplayRefusals(Path runtime, Path app, Path adapter, List<String> sources) throws Exception {
        var before = Files.readAllBytes(app);
        var owner = "ceylon/language/Byte.class";
        var duplicateRoot = dir.resolve("duplicate");
        var duplicate = duplicateRoot.resolve(owner);
        Files.createDirectories(duplicate.getParent());
        try (var archive = new JarFile(runtime.toFile())) {
            Files.write(duplicate, jarBytes(archive, owner));
        }
        var conflict = compileNumericReplay("refused", runtime, sources, adapter, duplicateRoot);
        assertEquals(2, conflict.exit, conflict.err);
        assertTrue(conflict.err.contains("duplicate!ceylon/language/Byte.class")
                && conflict.err.contains("Reserved binary package: ceylon.language"), conflict.err);
        assertFalse(Files.exists(dir.resolve("refused")));

        var wrong = runtime.resolveSibling("changed-byte.jar");
        rewriteRuntime(runtime, wrong, owner, new byte[] {0});
        var denied = compileNumericReplay("refused", wrong, sources, adapter);
        assertEquals(2, denied.exit, denied.err);
        assertTrue(denied.err.contains("archive fingerprint mismatch"), denied.err);
        assertFalse(Files.exists(dir.resolve("refused")));
        assertArrayEquals(before, Files.readAllBytes(app));
    }

    private static void verifyByteSingletonBytecode(Path producer, Path consumer) throws IOException {
        try (var producerJar = new JarFile(producer.toFile()); var consumerJar = new JarFile(consumer.toFile())) {
            var producerClass = producerJar.getInputStream(producerJar.getJarEntry("byteproducer/Producer.class")).readAllBytes();
            var consumerClass = consumerJar.getInputStream(consumerJar.getJarEntry("byteconsumer/Consumer.class")).readAllBytes();
            var model = ClassFile.of().parse(producerClass);
            assertTrue(model.methods().stream().anyMatch(method -> method.methodName().equalsString("one")
                    && method.methodType().equalsString("(B)Lceylon/language/Singleton;")));
            assertTrue(invokedMembers(producerClass).containsAll(List.of(
                    "ceylon/language/Byte.instance(B)Lceylon/language/Byte;",
                    "ceylon/language/Singleton.<init>(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Ljava/lang/Object;)V")));
            assertEquals(List.of("ceylon/language/Iterator.next()Ljava/lang/Object;"), interfaceCalls(consumerClass, "pull"));
            var calls = invokedMembers(consumerClass);
            assertTrue(calls.containsAll(List.of("ceylon/language/Singleton.getFirst()Ljava/lang/Object;",
                    "ceylon/language/Singleton.iterator()Lceylon/language/Iterator;",
                    "ceylon/language/Byte.byteValue()B", "ceylon/language/Byte.getSigned(B)J",
                    "ceylon/language/Byte.getUnsigned(B)J")), calls::toString);
            assertFalse(calls.stream().anyMatch(call -> call.contains("$byteBox")), calls::toString);
        }
    }

    @Test void linksOriginalAdditiveDefaultsAcrossIndependentArtifacts() throws Exception {
        acceptance("library-additive");
    }

    @Test void linksOriginalBinaryDefaultsAcrossIndependentArtifacts() throws Exception {
        acceptance("library-binary");
    }

    @Test void linkedSelfProtocolsKeepNamedArgumentOrderAcrossArtifacts() throws Exception {
        acceptance("library-self-protocols");
    }

    @Test void linksOriginalByteOwnerAndPreservesPrivateScalarCarriers() throws Exception {
        acceptance("byte-edges", "boxed-byte");
    }

    private Run verifiedClasses(Path classes, Path runtime) throws Exception {
        var cp = classes + File.pathSeparator + upstreamRuntimeClassPath(runtime == null ? upstreamLanguageJar() : runtime);
        return process("java", List.of("-Xverify:all", "-cp",
                cp, "run_"));
    }

    private static Set<String> invokedMembers(byte[] owner) {
        return instructions(owner).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey)
                .collect(java.util.stream.Collectors.toSet());
    }

    private static List<String> interfaceCalls(byte[] owner, String method) {
        return methodInstructions(owner, method).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).filter(call -> call.opcode() == Opcode.INVOKEINTERFACE)
                .map(CompileCommandTest::memberKey).toList();
    }

    private static void verifyFloatSingletonBytecode(Path runtime, Path producer, Path consumer) throws IOException {
        byte[] producerClass;
        byte[] consumerClass;
        try (var jar = new JarFile(producer.toFile())) {
            producerClass = jar.getInputStream(jar.getJarEntry("producer/Producer.class")).readAllBytes();
        }
        try (var jar = new JarFile(consumer.toFile())) {
            consumerClass = jar.getInputStream(jar.getJarEntry("consumer/Consumer.class")).readAllBytes();
        }
        var producerCalls = methodInstructions(producerClass, "one").stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
        assertTrue(producerCalls.contains("ceylon/language/Float.instance(D)Lceylon/language/Float;"), producerCalls::toString);
        assertTrue(producerCalls.contains("ceylon/language/Singleton.<init>(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Ljava/lang/Object;)V"),
                producerCalls::toString);
        var pull = methodInstructions(consumerClass, "pull").stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).filter(insn -> insn.opcode() == Opcode.INVOKEINTERFACE)
                .map(CompileCommandTest::memberKey).toList();
        assertEquals(List.of("ceylon/language/Iterator.next()Ljava/lang/Object;"), pull);
        for (var method : List.of("first", "recover", "fraction", "powerOf")) {
            var calls = methodInstructions(consumerClass, method).stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
            assertTrue(calls.contains("ceylon/language/Float.doubleValue()D"), calls::toString);
        }

        var factory = "ceylon/language/Float.instance(D)Lceylon/language/Float;";
        var erasedPower = "ceylon/language/Exponentiable.power(Lceylon/language/Numeric;)Lceylon/language/Exponentiable;";
        var producerMethods = ClassFile.of().parse(producerClass).methods();
        var asNumber = producerMethods.stream().filter(method -> method.methodName().equalsString("asNumber")).findFirst().orElseThrow();
        assertEquals("(D)Lceylon/language/Number<Lceylon/language/Float;>;", genericSignature(asNumber));
        var factoryCalls = methodInstructions(producerClass, "asNumber").stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey)
                .filter(call -> call.startsWith("ceylon/language/")).toList();
        assertEquals(List.of(factory), factoryCalls);
        assertEquals(List.of("ceylon/language/Number.getSign()J"), interfaceCalls(consumerClass, "sign"));
        assertEquals(List.of("ceylon/language/Number.getFractionalPart()Lceylon/language/Number;"), interfaceCalls(consumerClass, "fraction"));
        assertEquals(List.of(erasedPower), interfaceCalls(consumerClass, "powerOf"));
        assertEquals(List.of("ceylon/language/Number.getFractionalPart()Lceylon/language/Number;"),
                floatProtocolCalls(consumerClass, "fractionAsNumber"));
        assertEquals(List.of(factory, erasedPower), floatProtocolCalls(consumerClass, "powerAsProtocol"));
        var power = ClassFile.of().parse(consumerClass).methods().stream()
                .filter(method -> method.methodName().equalsString("powerOf")).findFirst().orElseThrow();
        assertEquals("(Lceylon/language/Exponentiable<Lceylon/language/Float;Lceylon/language/Float;>;D)D",
                genericSignature(power));
        assertEquals("(Lceylon/language/Exponentiable;D)D", power.methodType().stringValue());
        assertEquals(List.of(factory, erasedPower, "ceylon/language/Float.doubleValue()D"),
                floatProtocolCalls(consumerClass, "powerOf"));

        try (var jar = new JarFile(runtime.toFile())) {
            var floating = ClassFile.of().parse(jarBytes(jar, "ceylon/language/Float.class"));
            var bridges = floating.methods().stream().filter(method -> method.flags().has(java.lang.reflect.AccessFlag.BRIDGE)).toList();
            var bridge = bridges.stream().filter(method -> method.methodName().equalsString("power")).findFirst().orElseThrow();
            assertTrue(bridge.flags().has(java.lang.reflect.AccessFlag.SYNTHETIC));
            assertEquals("(Lceylon/language/Numeric;)Lceylon/language/Exponentiable;", bridge.methodType().stringValue());
            var elements = bridge.code().orElseThrow().elementStream().toList();
            assertTrue(elements.stream().anyMatch(element -> element instanceof TypeCheckInstruction cast
                    && cast.opcode() == Opcode.CHECKCAST && cast.type().asInternalName().equals("ceylon/language/Float")));
            assertTrue(elements.stream().anyMatch(element -> element instanceof InvokeInstruction call
                    && memberKey(call).equals("ceylon/language/Float.power(Lceylon/language/Float;)Lceylon/language/Float;")));
        }
    }

    private static void verifyReifiedFloatBytecode(byte[] program) {
        var descriptor = "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor";
        var stream = "(L" + descriptor + ";Lceylon/language/Iterable;)Lceylon/language/Float;";
        var boxed = "(L" + descriptor + ";Lceylon/language/Float;)Lceylon/language/Float;";
        var functions = ClassFile.of().parse(program).methods();
        assertEquals(4, functions.stream().filter(method -> method.methodType().equalsString(stream)).count());
        assertEquals(1, functions.stream().filter(method -> method.methodType().equalsString(boxed)).count());
        var nativeMinimum = "ceylon/language/Float.min(L" + descriptor + ";Lceylon/language/Iterable;)Ljava/lang/Object;";
        int guarded = 0;
        int forwarded = 0;
        for (var function : functions) {
            if (!function.methodType().equalsString(stream)) continue;
            var instructions = function.code().orElseThrow().elementList();
            var calls = instructions.stream().filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast).toList();
            var bindings = calls.stream().map(CompileCommandTest::memberKey).toList();
            assertTrue(instructions.stream().filter(LoadInstruction.class::isInstance).map(LoadInstruction.class::cast)
                    .anyMatch(load -> load.slot() == 0), function.methodName().stringValue());
            assertFalse(bindings.stream().anyMatch(call -> call.contains("$mappedAbsent")
                    || call.startsWith(descriptor + ".klass(")), bindings.toString());
            if (bindings.contains(nativeMinimum)) {
                assertTrue(bindings.contains(descriptor + ".containsNull()Z"), bindings.toString());
                assertTrue(bindings.contains("ceylon/language/AssertionError.<init>(Ljava/lang/String;)V"), bindings.toString());
                guarded++;
            } else if (calls.stream().anyMatch(call -> call.owner().asInternalName().equals("org/eclipse/ceylon/fenix/generated/Program")
                    && call.type().equalsString(stream))) forwarded++;
        }
        assertEquals(2, guarded);
        assertEquals(2, forwarded);
    }

    private static void verifyFormatterCallableBytecode(Path classes, byte[] program, String entry) throws IOException {
        var expected = Map.of("ceylon/language/Float", "format", "ceylon/language/formatFloat_", "formatFloat");
        var verified = new HashSet<String>();
        var closures = methodInstructions(program, entry).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).filter(invoke -> invoke.name().equalsString("<init>"))
                .map(invoke -> invoke.owner().asInternalName())
                .filter(owner -> owner.startsWith("org/eclipse/ceylon/fenix/generated/Program$$closure")).distinct().toList();
        var defaults = List.of("$minDecimalPlaces(D)J", "$maxDecimalPlaces(DJ)J", "$decimalSeparator(DJJ)I",
                "$thousandsSeparator(DJJI)Lceylon/language/Character;");
        for (var closure : closures) {
            var methods = ClassFile.of().parse(Files.readAllBytes(classes.resolve(closure + ".class"))).methods();
            var arities = new HashSet<Integer>();
            for (var method : methods) {
                if (!method.methodName().equalsString("$invoke")) continue;
                var calls = method.code().orElseThrow().elementList().stream().filter(InvokeInstruction.class::isInstance)
                        .map(InvokeInstruction.class::cast).filter(call -> expected.containsKey(call.owner().asInternalName())).toList();
                if (calls.isEmpty()) continue;
                var runtimeOwner = calls.getLast().owner().asInternalName();
                var target = runtimeOwner + "." + expected.get(runtimeOwner);
                int arity = method.methodTypeSymbol().parameterCount();
                assertTrue(arities.add(arity), closure);
                var bindings = new ArrayList<String>();
                for (var helper : defaults.subList(arity - 1, defaults.size())) bindings.add(target + helper);
                bindings.add(target + "(DJJILceylon/language/Character;)Ljava/lang/String;");
                assertEquals(bindings, calls.stream().map(CompileCommandTest::memberKey).toList(), closure);
                verified.add(runtimeOwner);
            }
            if (!arities.isEmpty()) assertEquals(Set.of(1, 2, 3, 4, 5), arities, closure);
        }
        assertEquals(expected.keySet(), verified);
    }

    private static void verifyFloatCallableBytecode(Path classes, byte[] program, String entry) throws IOException {
        var calls = new ArrayDeque<InvokeInstruction>();
        methodInstructions(program, entry).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).forEach(calls::add);
        var visited = new HashSet<String>();
        var bindings = new HashSet<String>();
        while (!calls.isEmpty()) {
            var call = calls.removeFirst();
            bindings.add(memberKey(call));
            var owner = call.owner().asInternalName();
            if (owner.startsWith("org/eclipse/ceylon/fenix/generated/Program$$closure") && visited.add(owner)) {
                methodInstructions(Files.readAllBytes(classes.resolve(owner + ".class")), "$invoke").stream()
                        .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast).forEach(calls::add);
            }
        }
        var extrema = "(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Lceylon/language/Iterable;)Ljava/lang/Object;";
        assertTrue(bindings.containsAll(List.of("ceylon/language/Float.<init>(D)V", "ceylon/language/Float.smallest(DD)D",
                "ceylon/language/Float.largest(DD)D", "ceylon/language/Float.plus(Lceylon/language/Float;)Lceylon/language/Float;",
                "ceylon/language/Float.minus(Lceylon/language/Float;)Lceylon/language/Float;",
                "ceylon/language/Float.getStrictlyNegative()Z", "ceylon/language/Float.getInteger()J",
                "ceylon/language/Float.equals(Ljava/lang/Object;)Z", "ceylon/language/Float.parse(Ljava/lang/String;)Ljava/lang/Object;",
                "ceylon/language/Float.sum(Lceylon/language/Iterable;)D", "ceylon/language/Float.product(Lceylon/language/Iterable;)D",
                "ceylon/language/Float.min" + extrema, "ceylon/language/Float.max" + extrema)), bindings.toString());
    }

    private static void verifyStandaloneFloatStreamBytecode(byte[] program, String entry) {
        var calls = methodInstructions(program, entry).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
        for (var binding : List.of("ceylon/language/Float.sum(Lceylon/language/Iterable;)D",
                "ceylon/language/Float.product(Lceylon/language/Iterable;)D",
                "ceylon/language/Iterator.next()Ljava/lang/Object;"))
            assertTrue(calls.contains(binding), calls.toString());
        assertTrue(calls.stream().anyMatch(call -> call.startsWith("ceylon/language/Float.min(")), calls.toString());
        assertTrue(calls.stream().anyMatch(call -> call.startsWith("ceylon/language/Float.max(")), calls.toString());
    }

    private static void verifyCheckedFloatCallBytecode(Path consumer, byte[] program, String entry) throws IOException {
        byte[] reader;
        try (var archive = new JarFile(consumer.toFile()); var input = archive.getInputStream(
                archive.getJarEntry("consumer/CheckedFloatCalls.class"))) {
            reader = input.readAllBytes();
        }
        var equality = "ceylon/language/Float.equals(Ljava/lang/Object;)Z";
        assertTrue(methodInstructions(reader, "matches").stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).anyMatch(equality::equals));
        var boxed = java.lang.classfile.ClassFile.of().parse(reader).methods().stream()
                .filter(method -> method.methodName().equalsString("boxFloat")).findFirst().orElseThrow();
        assertEquals("(D)Ljava/lang/Object;", boxed.methodType().stringValue());
        assertTrue(methodInstructions(reader, "boxFloat").stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey)
                .anyMatch("ceylon/language/Float.instance(D)Lceylon/language/Float;"::equals));
        var bindings = methodInstructions(program, entry).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
        assertTrue(bindings.containsAll(List.of("ceylon/language/Float.<init>(D)V",
                "ceylon/language/Float.smallest(DD)D", "ceylon/language/Float.largest(DD)D", equality)), bindings.toString());
    }

    private static void verifySourceFloatIterableBytecode(Path producer, Path consumer) throws IOException {
        try (var producerJar = new JarFile(producer.toFile()); var consumerJar = new JarFile(consumer.toFile())) {
            var values = jarBytes(producerJar, "producer/Values.class");
            var cursor = jarBytes(producerJar, "producer/Cursor.class");
            var reader = jarBytes(consumerJar, "consumer/Consumer.class");
            var signature = java.lang.classfile.Attributes.signature();
            assertEquals("Ljava/lang/Object;Lceylon/language/Iterable<Lceylon/language/Float;Lceylon/language/Null;>;",
                    ClassFile.of().parse(values).findAttribute(signature).orElseThrow().signature().stringValue());
            assertEquals("Ljava/lang/Object;Lceylon/language/Iterator<Lceylon/language/Float;>;",
                    ClassFile.of().parse(cursor).findAttribute(signature).orElseThrow().signature().stringValue());
            var iterator = ClassFile.of().parse(values).methods().stream()
                    .filter(method -> method.methodName().equalsString("iterator")).findFirst().orElseThrow();
            assertEquals("()Lceylon/language/Iterator<Lceylon/language/Float;>;", genericSignature(iterator));
            assertEquals("()Lceylon/language/Iterator;", iterator.methodType().stringValue());
            assertTrue(invokedMembers(values).contains("producer/Cursor.<init>(JZ)V"));
            var next = ClassFile.of().parse(cursor).methods().stream()
                    .filter(method -> method.methodName().equalsString("next")).findFirst().orElseThrow();
            assertEquals("()Ljava/lang/Object;", next.methodType().stringValue());
            assertEquals(List.of("ceylon/language/finished_.get_()Lceylon/language/finished_;",
                    "ceylon/language/Float.instance(D)Lceylon/language/Float;",
                    "ceylon/language/Float.instance(D)Lceylon/language/Float;",
                    "ceylon/language/finished_.get_()Lceylon/language/finished_;"), floatProtocolCalls(cursor, "next"));
            assertEquals(List.of("ceylon/language/Iterable.iterator()Lceylon/language/Iterator;"),
                    interfaceCalls(reader, "start"));
            assertEquals(List.of("ceylon/language/Iterator.next()Ljava/lang/Object;"), floatProtocolCalls(reader, "pull"));
            assertEquals(List.of("ceylon/language/Iterator.next()Ljava/lang/Object;",
                    "ceylon/language/finished_.get_()Lceylon/language/finished_;", "ceylon/language/Float.doubleValue()D"),
                    floatProtocolCalls(reader, "read"));
        }
    }

    private static void verifyFloatExtremumBytecode(Path consumer, byte[] program, String entryMethod) throws IOException {
        var descriptor = "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor";
        var signature = "(L" + descriptor + ";Lceylon/language/Iterable;)Ljava/lang/Object;";
        try (var source = new JarFile(consumer.toFile())) {
            var caller = jarBytes(source, "consumer/Extrema.class");
            var nativeCaller = jarBytes(source, "consumer/NativeExtrema.class");
            for (var selector : List.of("min", "max")) {
                var key = "ceylon/language/Float." + selector + signature;
                assertTrue(floatProtocolCalls(program, entryMethod).contains(key));
                var prefix = selector.equals("min") ? "least" : "greatest";
                for (var suffix : List.of("Array", "List"))
                    assertEquals(1, Collections.frequency(floatProtocolCalls(nativeCaller, prefix + suffix), key));
            }
            for (var entry : Map.of("least", "min", "leastNonempty", "min", "greatest", "max",
                    "greatestNonempty", "max", "greatestSingleton", "max", "widened", "min", "leastEmpty", "min").entrySet()) {
                var name = entry.getKey();
                var instructions = methodInstructions(caller, name);
                var calls = instructions.stream().filter(InvokeInstruction.class::isInstance)
                        .map(InvokeInstruction.class::cast).filter(call -> call.opcode() == Opcode.INVOKESTATIC)
                        .map(CompileCommandTest::memberKey).toList();
                assertEquals(1, Collections.frequency(calls, "ceylon/language/Float." + entry.getValue() + signature));
                boolean nonempty = name.endsWith("Nonempty") || name.endsWith("Singleton");
                if (nonempty)
                    assertTrue(instructions.stream().filter(FieldInstruction.class::isInstance).map(FieldInstruction.class::cast)
                            .anyMatch(field -> field.opcode() == Opcode.GETSTATIC && field.owner().asInternalName().equals(descriptor)
                                    && field.name().equalsString("NothingType")), calls::toString);
                else assertTrue(calls.stream().anyMatch(call -> call.startsWith(descriptor + ".klass(")), calls::toString);
                assertEquals(nonempty, floatProtocolCalls(caller, name).contains(
                        "ceylon/language/AssertionError.<init>(Ljava/lang/String;)V"));
            }
        }
    }

    private static void verifyFloatParseResultBytecode(Path producer, Path consumer) throws IOException {
        try (var source = new JarFile(producer.toFile()); var destination = new JarFile(consumer.toFile())) {
            var writer = jarBytes(source, "producer/ParseResults.class");
            var reader = jarBytes(destination, "consumer/ParseResultReader.class");
            for (var methods : List.of(ClassFile.of().parse(writer).methods(), ClassFile.of().parse(reader).methods())) {
                var pass = methods.stream().filter(method -> method.methodName().equalsString("forward")).findFirst().orElseThrow();
                assertEquals("(Ljava/lang/Object;)Ljava/lang/Object;", pass.methodType().stringValue());
            }
            assertPlatformCall(writer, "success", "ceylon/language/Float.instance(D)Lceylon/language/Float;");
            assertPlatformCall(writer, "failure", "ceylon/language/ParseException.<init>(Ljava/lang/String;)V");
            assertPlatformCall(reader, "number", "ceylon/language/Float.doubleValue()D");
            assertPlatformCall(reader, "message", "ceylon/language/ParseException.getMessage()Ljava/lang/String;");
            for (var entry : Map.of("number", "Float", "message", "ParseException").entrySet()) {
                var test = methodInstructions(reader, entry.getKey()).stream().filter(TypeCheckInstruction.class::isInstance)
                        .map(TypeCheckInstruction.class::cast).filter(instruction -> instruction.opcode() == Opcode.INSTANCEOF)
                        .map(instruction -> instruction.type().asInternalName()).toList();
                assertEquals(List.of("ceylon/language/" + entry.getValue()), test);
            }
        }
    }

    private static void verifyFloatArrayOperationsBytecode(Path producer, Path consumer, byte[] program,
            String entry) throws IOException {
        var owner = "ceylon/language/Array";
        var descriptor = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        var constructor = owner + ".<init>(" + descriptor + "Lceylon/language/Iterable;)V";
        var sized = owner + ".<init>(" + descriptor + "Lceylon/language/Array$ofSize_;JLjava/lang/Object;)V";
        var set = owner + ".set(JLjava/lang/Object;)V";
        var read = owner + ".getFromFirst(J)Ljava/lang/Object;";
        var calls = floatProtocolCalls(program, entry);
        assertTrue(calls.containsAll(List.of(constructor, sized, set, read, owner + ".iterator()Lceylon/language/Iterator;")));
        try (var jar = new JarFile(producer.toFile())) {
            var caller = jarBytes(jar, "producer/ArrayProducer.class");
            assertEquals(List.of(constructor), floatProtocolCalls(caller, "copyArray"));
            assertTrue(floatProtocolCalls(caller, "sized").contains(sized));
            assertTrue(floatProtocolCalls(caller, "listed").contains(constructor));
            assertTrue(floatProtocolCalls(caller, "fromTuple").contains(constructor));
        }
        try (var jar = new JarFile(consumer.toFile())) {
            var caller = jarBytes(jar, "consumer/ArrayConsumer.class");
            assertTrue(floatProtocolCalls(caller, "read").contains(read));
            assertTrue(floatProtocolCalls(caller, "indexed").contains(read));
            assertTrue(floatProtocolCalls(caller, "write").contains(set));
            assertTrue(floatProtocolCalls(caller, "assigned").contains(set));
            assertTrue(floatProtocolCalls(caller, "asIterable").isEmpty());
            assertTrue(floatProtocolCalls(caller, "asList").isEmpty());
        }
    }

    private static List<String> floatProtocolCalls(byte[] owner, String method) {
        return methodInstructions(owner, method).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey)
                .filter(call -> call.startsWith("ceylon/language/")).toList();
    }

    private static String genericSignature(MethodModel method) {
        return method.findAttribute(java.lang.classfile.Attributes.signature()).orElseThrow().signature().stringValue();
    }

    @Test void linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses() throws Exception {
        acceptance("boxed-integer");
    }

    @Test void linksBoxedComparisonAcrossProcessesAndApplicationLoaders() throws Exception {
        acceptance("comparison-linked");
    }

    private static Object invokeUniqueNoArgMethod(Class<?> program, Class<?> resultType) throws Exception {
        var candidates = Arrays.stream(program.getDeclaredMethods()).filter(m -> m.getReturnType() == resultType
                && m.getParameterCount() == 0).toList();
        assertEquals(1, candidates.size());
        var method = candidates.getFirst();
        method.setAccessible(true);
        return method.invoke(null);
    }

    @Test void linkedComparableBehaviorsAndComparisonIdentityAcrossApplicationLoaders() throws Exception {
        acceptance("comparable-linked");
    }

    @Test void linkedSourceComparableUsesHistoricalOwnerAcrossDefiningLoaders() throws Exception {
        acceptance("source-comparable");
    }

    @Test void linkedOrderingUsesCheckedAliasesAndWrittenArguments() throws Exception {
        acceptance("ordering-aliases");
    }

    @Test void linkedAssertedRankingRunsInClassesAndJars() throws Exception {
        acceptance("ordering");
    }

    @Test void linkedComparisonBatchExitRunsInClassesAndJars() throws Exception {
        acceptance("comparison-batch");
    }

    private String comparisonFixture(String name) throws IOException {
        try (var input = getClass().getResourceAsStream("/programs/comparison/" + name)) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }

    private void assertComparisonClassNameRejected() {
        var args = new ArrayList<>(List.of("--out", "rejected-comparison", "--entry", "run"));
        args.add("test.ceylon");
        var rejected = commandWithExactInputs(args.toArray(String[]::new));
        assertEquals(1, rejected.exit, rejected.err);
        assertEquals("", rejected.out);
        assertTrue(rejected.err.matches("(?s).*test\\.ceylon:1:[1-9][0-9]*: error: Comparison requires "
                + "the pinned historical language runtime JAR.*"), rejected.err);
        assertFalse(Files.exists(dir.resolve("rejected-comparison")));
    }

    @Test void rejectsUpstreamArchiveChangesCollisionsAndUnsupportedArguments() throws Exception {
        acceptance("runtime-class-names");
    }

    private record RuntimeEntry(String name, byte[] contents) {}

    private record RuntimeEntries(List<RuntimeEntry> ordered) {
        static RuntimeEntries read(Path from) throws IOException {
            var entries = new ArrayList<RuntimeEntry>();
            try (var jar = new JarFile(from.toFile())) {
                for (var entry : Collections.list(jar.entries()).reversed()) {
                    try (var input = jar.getInputStream(entry)) {
                        entries.add(new RuntimeEntry(entry.getName(), input.readAllBytes()));
                    }
                }
            }
            return new RuntimeEntries(List.copyOf(entries));
        }

        byte[] bytes(String name) {
            return ordered.stream().filter(entry -> entry.name().equals(name)).findFirst().orElseThrow().contents();
        }

        void rewrite(Path to, String replaced, byte[] replacement) throws IOException {
            try (var stream = new java.io.BufferedOutputStream(Files.newOutputStream(to));
                 var output = new JarOutputStream(stream)) {
                output.setLevel(java.util.zip.Deflater.NO_COMPRESSION);
                for (var entry : ordered)
                    if (!entry.name().equals(replaced)) write(output, entry.name(), entry.contents());
                if (replacement != null) write(output, replaced, replacement);
            }
        }

        private static void write(JarOutputStream output, String name, byte[] bytes) throws IOException {
            output.putNextEntry(new JarEntry(name));
            output.write(bytes);
            output.closeEntry();
        }
    }

    private static void rewriteRuntime(Path from, Path to, String replaced, byte[] replacement) throws IOException {
        try (var input = new JarFile(from.toFile()); var stream = new BufferedOutputStream(Files.newOutputStream(to));
             var output = new JarOutputStream(stream)) {
            output.setLevel(java.util.zip.Deflater.NO_COMPRESSION);
            for (var entry : Collections.list(input.entries()).reversed()) {
                if (entry.getName().equals(replaced)) continue;
                output.putNextEntry(new JarEntry(entry.getName()));
                try (var content = input.getInputStream(entry)) { content.transferTo(output); }
                output.closeEntry();
            }
            if (replacement != null) {
                output.putNextEntry(new JarEntry(replaced));
                output.write(replacement);
                output.closeEntry();
            }
        }
    }
    @Test void streamProjectionFixedTupleAndChainRunInClassesAndJars() throws Exception {
        acceptance("streams-batch-exit");
    }

    @Test void linkedTupleValidatesTheBorrowedSequenceBeforeTraversal() throws Exception {
        acceptance("tuple-validation");
    }

    @Test void sequenceViewsRangesAndJoinsRunInClassesAndJars() throws Exception {
        acceptance("streams-view-stage-exit");
    }

    @Test void entryNullKeyGetsLocatedCheckerDiagnostic() throws Exception {
        fixture("""
                shared void run() {
                    value entry = null->7;
                }
                """);
        var rejected = compile();
        assertEquals(1, rejected.exit, rejected.err);
        assertEquals("", rejected.out);
        assertTrue(rejected.err.matches("(?s).*test\\.ceylon:2:19: error: .*operand expression must not be an optional type.*"), rejected.err);
        assertFalse(Files.exists(dir.resolve("app")));
    }

    @Test void collectionCompositionBatchExitRunsInClassesAndJars() throws Exception {
        acceptance("streams-collection-composition-batch-exit");
    }

    @Test void lazyMapRetainsCallbackEffectsBeforeTypedFailureInClassesAndJars() throws Exception {
        acceptance("streams-lazy-map-capture-and-throw");
    }

    @Test void appliedStreamColumnsNormalizeRetainedCallbacksInClassesAndJars() throws Exception {
        acceptance("streams-inline-4107");
    }

    @Test void lazyEntryMapRetainsNullableItemsAndSharedCallbackStateInClassesAndJars() throws Exception {
        acceptance("streams-entry-map-inline-callback");
    }

    @Test void lazyEntryMapStopsAtTypedFailureAndRunsCleanupInClassesAndJars() throws Exception {
        acceptance("streams-entry-map-capture-and-cleanup");
    }

    @Test void sequenceTupleAndCallArgumentsRunInClassesAndExecutableJars() throws Exception {
        acceptance("streams-sequence-and-tuple-overnight-batch-exit");
    }

    @Test void pairedStreamBatchExitRunsInClassesAndExecutableJars() throws Exception {
        acceptance("streams-paired-stream-batch-exit");
    }

    @Test void linkedGenericProducersKeepTheirCheckedPayloadsAndAbsence() throws Exception {
        acceptance("generic-producers");
    }

    @Test void entryRecordStageExitRunsInClassesAndExecutableJars() throws Exception {
        acceptance("streams-entry-record-stage-exit");
    }

    @Test void originalEntryProducersRunInClassesAndExecutableJars() throws Exception {
        acceptance("streams-indexed-producer-stage-exit");
    }

    private void assertLinkedExecutableJar(String expected) throws Exception {
        assertLinkedExecutableJar(expected, String.join(" ", upstreamRuntimeEntries()));
    }

    private String runtimeManifestEntries(Path runtime) {
        return String.join(" ", upstreamRuntimePaths(runtime).stream()
                .map(path -> dir.relativize(path).toString().replace(File.separatorChar, '/')).toList());
    }

    private void assertLinkedExecutableJar(String expected, String runtime) throws Exception {
        Files.writeString(dir.resolve("linked-exit.mf"), """
                Manifest-Version: 1.0
                Main-Class: run_
                Class-Path: %s

                """.formatted(runtime));
        var jar = packFixture("linked-executable.jar", "linked/classes", "--manifest", dir.resolve("linked-exit.mf").toString());
        assertEquals(0, jar.exit, jar.err);
        assertBatchExit(expected, process("java", List.of("-jar", "linked-executable.jar")));
    }

    private String assertStreamExitRunsInClassesAndJars(String fixtureName) throws Exception {
        return assertStreamExitRunsInClassesAndJars(streamFixture(fixtureName, ".ceylon"), streamFixture(fixtureName, ".txt"));
    }

    private String assertPackagedStreamFixtures(String... names) throws Exception {
        var source = new StringBuilder();
        var run = new StringBuilder("shared void run() {");
        var expected = new StringBuilder();
        for (int i = 0; i < names.length; i++) {
            String entry = "scenario" + i + "()";
            String fixture = streamFixture(names[i], ".ceylon");
            assertTrue(fixture.contains("shared void run()"), names[i]);
            source.append(fixture.replace("shared void run()", "void " + entry)).append('\n');
            run.append(entry).append(';');
            expected.append(streamFixture(names[i], ".txt"));
        }
        return assertStreamExitRunsInClassesAndJars(source.append(run).append('}').toString(), expected.toString());
    }

    private String streamFixture(String name, String extension) throws IOException {
        try (var input = getClass().getResourceAsStream("/programs/streams/" + name + extension)) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }

    private String assertStreamExitRunsInClassesAndJars(String source, String expected) throws Exception {
        fixture(source);
        String mainClass = "run_";
        var runtime = stageUpstreamRuntime();
        var linked = command(withUpstreamRuntime(runtime, "--out", "linked", "--entry", "run", "test.ceylon"));
        assertEquals(0, linked.exit, linked.err);
        assertEquals("", linked.err);
        assertFalse(Files.exists(dir.resolve("linked/classes/ceylon/language/Integer.class")));
        var linkedJar = packFixture("linked.jar", "linked/classes");
        assertEquals(0, linkedJar.exit, linkedJar.err);
        for (String application : List.of("linked/classes", "linked.jar"))
            assertBatchExit(expected, process("java", List.of("-Xverify:all", "-cp",
                    application + File.pathSeparator + upstreamRuntimeClassPath(runtime), mainClass)));
        return expected;
    }

    private Path stageUpstreamRuntime() throws IOException {
        var runtime = upstreamRuntimeEntries();
        Files.createDirectory(dir.resolve("runtime"));
        var bootstrap = upstreamBootstrap();
        for (var entry : runtime) {
            var path = dir.resolve(entry);
            Files.copy(bootstrap.resolve(path.getFileName()), path);
        }
        return dir.resolve(runtime.getFirst());
    }

    private static List<String> upstreamRuntimeEntries() {
        return List.of("runtime/ceylon.language-1.3.4-SNAPSHOT.jar",
                "runtime/org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar",
                "runtime/org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar");
    }

    private static void assertBatchExit(String expected, Run run) {
        assertEquals(0, run.exit, run.err);
        assertEquals("", run.err);
        assertEquals(expected, run.out);
    }

    @Test void orderedBooleanAssertionsCutOffEffectsAndKeepTheOriginalError() throws Exception {
        fixture("""
                Boolean check(String label, Boolean passes) { print(label); return passes; }
                shared void run() {
                    assert (check("first pass", true), check("second pass", true));
                    print("after passing");
                    "positive \\"value\\" required"
                    assert (check /* retained */ ("tested", true),
                        check("failing left",
                            false) == check("failing right", true),
                        check("unexpected condition", true));
                    print("unexpected statement");
                }
                """.replace("\n", "\r\n"));
        var upstream = upstreamLanguageJar();
        var message = """
                Exception in thread "main" ceylon.language.AssertionError "Assertion failed: positive "value" required
                \tunviolated check /* retained */ ("tested", true)
                \tviolated check("failing left",
                            false) == check("failing right", true)
                \tuntested check("unexpected condition", true)
                \t\tleft-hand expression is false
                \t\tright-hand expression is true
                \t\tleft-hand expression has type ceylon.language::false
                \t\tright-hand expression has type ceylon.language::true"
                """.replace("\n", System.lineSeparator())
                        .replace("\"failing left\"," + System.lineSeparator(), "\"failing left\",\n");
        var arguments = new ArrayList<>(List.of("--out", "linked", "--entry", "run"));
        arguments.addAll(upstreamRuntimeOptions(upstream));
        arguments.add("test.ceylon");
        var built = command(arguments.toArray(String[]::new));
        assertEquals(0, built.exit, built.err);
        assertEquals("", built.err);
        var classes = dir.resolve("linked/classes");
        assertFalse(Files.exists(classes.resolve("ceylon/language/AssertionError.class")));
        assertFalse(Files.exists(classes.resolve("ceylon/language/Integer.class")));
        var cp = classes + File.pathSeparator + upstreamRuntimeClassPath(upstream);
        var run = process("java", List.of("-cp", cp,
                "run_"));
        assertEquals(1, run.exit, run.err);
        assertEquals("first pass\nsecond pass\nafter passing\ntested\nfailing left\nfailing right\n", run.out);
        assertTrue(run.err.startsWith(message), run.err);
    }

    @Test void existsAssertionReportsSourceAndStopsBeforeUsingTheBinding() throws Exception {
        fixture("""
                String? readLabel() { print("read"); return null; }
                shared void run() {
                    "need a label"
                    assert (exists label /* input */ = readLabel());
                    value deferred = () => label;
                    print(deferred());
                }
                """);
        var built = compileWithCache();
        assertEquals(0, built.exit, built.err);
        assertEquals("", built.err);
        var classes = dir.resolve("app/classes");
        assertFalse(Files.exists(classes.resolve("ceylon/language/AssertionError.class")));
        var run = process("java", List.of("-cp", applicationClassPath(classes.toString()),
                "run_"));
        assertEquals(1, run.exit, run.err);
        assertEquals("read\n", run.out);
        assertTrue(run.err.startsWith("Exception in thread \"main\" ceylon.language.AssertionError \"Assertion failed: need a label"
                + System.lineSeparator() + "\tviolated exists label /* input */ = readLabel()\"" + System.lineSeparator()),
                run.err);
    }

    @Test void mixedAssertionReportsEachFailureAndSkipsTheRemainingConditions() throws Exception {
        var conditions = List.of("start(mode)", "exists title /* once */ = label(mode)",
                "is Integer n = token(mode, title)", "score(n) > 0");
        var effects = List.of("start\n", "label\n", "token for score\n", "score\n");
        var runtime = upstreamLanguageJar();
        for (int failed = 0; failed < conditions.size(); failed++) {
            fixture("""
                    Boolean start(Integer mode) { print("start"); return mode != 0; }
                    String? label(Integer mode) { print("label"); if (mode == 1) { return null; } return "score"; }
                    Integer|String token(Integer mode, String title) {
                        print("token for " + title);
                        if (mode == 2) { return "invalid"; }
                        return -1;
                    }
                    Integer score(Integer n) { print("score"); return n; }
                    void check(Integer mode) {
                        "need a positive score"
                        assert (start(mode),
                            exists title /* once */ = label(mode),
                            is Integer n = token(mode, title),
                            score(n) > 0);
                        print("unexpected statement");
                    }
                    shared void run() { check(%d); }
                    """.formatted(failed));
            var out = "app-" + failed;
            var built = command(withUpstreamRuntime(runtime, "--out", out, "--entry", "run", "test.ceylon"));
            assertEquals(0, built.exit, built.err);
            assertEquals("", built.err);
            var classes = dir.resolve(out + "/classes");
            assertFalse(Files.exists(classes.resolve("ceylon/language/AssertionError.class")));
            var cp = classes.toString();
            if (failed == conditions.size() - 1) {
                var app = out + ".jar";
                var packed = packFixture(app, cp);
                assertEquals(0, packed.exit, packed.err);
                cp = app;
            }
            var run = process("java", List.of("-cp", cp + File.pathSeparator + upstreamRuntimeClassPath(runtime),
                    "run_"));
            assertEquals(1, run.exit, run.err);
            assertEquals(String.join("", effects.subList(0, failed + 1)), run.out);
            var message = new ArrayList<>(List.of(
                    "Exception in thread \"main\" ceylon.language.AssertionError \"Assertion failed: need a positive score"));
            for (int i = 0; i < conditions.size(); i++) {
                var status = i < failed ? "unviolated" : i == failed ? "violated" : "untested";
                message.add("\t" + status + " " + conditions.get(i));
            }
            if (failed == 2)
                message.add("\t\texpression has type ceylon.language::String which is not a subtype of ceylon.language::Integer");
            if (failed == conditions.size() - 1)
                message.addAll(List.of("\t\tleft-hand expression is -1", "\t\tright-hand expression is 0"));
            assertTrue(run.err.startsWith(String.join(System.lineSeparator(), message) + "\"" + System.lineSeparator()), run.err);
        }
    }

    @Test void typedOverflowCatchUsesHistoricalRuntimeOwner() throws Exception {
        acceptance("streams-inline-4509");
    }

    @Test void exactAssertionErrorCatchUsesHistoricalRuntimeOwner() throws Exception {
        acceptance("assertion-error-catch");
    }

    @Test void catchlessFinallyRunsBeforeAssertionHandlersInClassesAndJar() throws Exception {
        acceptance("catchless-finally");
    }

    @Test void nothingResultsPreserveOrderAndTheThrownInstanceInClassesAndJar() throws Exception {
        acceptance("nothing-results");
    }

    @Test void originalNothingGetterRunsInClassesAndJar() throws Exception {
        acceptance("original-nothing");
    }

    @Test void resourceProtocolsKeepThrowableIdentityWithExplicitOwners() throws Exception {
        acceptance("resource-protocols");
    }

    @Test void resourceWitnessRunsInClassesAndJarsWithVerifiedOwners() throws Exception {
        acceptance("r3-resource-exit");
    }

    @Test void linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava() throws Exception {
        String root = "/programs/language-slice/";
        try (var source = getClass().getResourceAsStream(root + "jvm-leaves.ceylon")) {
            fixture(new String(source.readAllBytes(), StandardCharsets.UTF_8));
        }
        var missing = commandWithExactInputs("--out", "missing", "--entry", "run", "test.ceylon");
        assertEquals(2, missing.exit, missing.err);
        assertTrue(missing.err.contains("--language-runtime"), missing.err);
        assertFalse(Files.exists(dir.resolve("missing")));

        var runtime = dir.resolve("relocated/leaves.jar");
        stageUpstreamRuntime(runtime);
        var linked = launchWithCache(withUpstreamRuntime(runtime, "--out", "linked", "--entry", "run", "test.ceylon"));
        assertEquals(0, linked.exit, linked.err);
        assertEquals("", linked.err);
        var classes = dir.resolve("linked/classes");
        var calls = new ArrayList<String>();
        try (var files = Files.walk(classes)) {
            for (var file : files.filter(p -> p.toString().endsWith(".class")).toList())
                instructions(Files.readAllBytes(file)).stream().filter(InvokeInstruction.class::isInstance)
                        .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).forEach(calls::add);
        }
        assertTrue(calls.contains("ceylon/language/identityHash_.identityHash(Ljava/lang/Object;)J"), calls::toString);
        assertTrue(calls.contains("ceylon/language/infinity_.get_()D"), calls::toString);
        assertTrue(Collections.disjoint(directoryClassDigests(classes).keySet(), jarClassDigests(runtime).keySet()));

        String owner = "ceylon/language/identityHash_.class";
        var altered = runtime.resolveSibling("altered.jar");
        byte[] substitute = ClassFile.of().build(ClassDesc.of("ceylon.language.identityHash_"), ownerClass ->
                ownerClass.withMethodBody("identityHash", MethodTypeDesc.of(ConstantDescs.CD_int, ConstantDescs.CD_Object),
                        ClassFile.ACC_PUBLIC | ClassFile.ACC_STATIC, code -> code.iconst_0().ireturn()));
        rewriteRuntime(runtime, altered, owner, substitute);
        var rejected = command(withUpstreamRuntime(altered, "--out", "rejected", "--entry", "run", "test.ceylon"));
        assertEquals(2, rejected.exit, rejected.err);
        assertTrue(rejected.err.contains("archive fingerprint mismatch"), rejected.err);
        assertFalse(Files.exists(dir.resolve("rejected")));

        var java = dir.resolve("JvmLeafObserver.java");
        try (var source = getClass().getResourceAsStream(root + "JvmLeafObserver.java")) { Files.copy(source, java); }
        var observer = Files.createDirectory(dir.resolve("observer"));
        var empty = Files.createDirectory(dir.resolve("empty"));
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", "25", "-proc:none",
                "-sourcepath", empty.toString(), "-classpath", upstreamRuntimeClassPath(runtime), "-d", observer.toString(), java.toString()));
        assertBatchExit("true\ntrue\n", process("java", List.of("-cp",
                String.join(File.pathSeparator, classes.toString(), upstreamRuntimeClassPath(runtime), observer.toString()), "JvmLeafObserver")));
    }

    @Test void linksSelectedContextualAndRunsRelocatedJavaObserver() throws Exception {
        var jar = dir.resolve("contextual.jar");
        stageUpstreamRuntime(jar);

        var source = dir.resolve("ContextualObserver.java");
        try (var fixture = getClass().getResourceAsStream("/programs/language-slice/ContextualObserver.java")) {
            Files.copy(Objects.requireNonNull(fixture), source);
        }
        var empty = Files.createDirectory(dir.resolve("empty"));
        var classes = Files.createDirectory(dir.resolve("observer"));
        assertBatchExit("", fixtureTool("javac", List.of("--release", "25", "-proc:none", "-implicit:none",
                "-sourcepath", empty.toString(), "--module-path", empty.toString(), "-classpath", upstreamRuntimeClassPath(jar),
                "-d", classes.toString(), source.toString())));
        var relocated = Files.createDirectory(dir.resolve("relocated"));
        var runtime = relocated.resolve("contextual.jar");
        stageUpstreamRuntime(runtime);
        var linked = Files.move(classes, relocated.resolve("observer"));
        assertBatchExit("contextual\n", process("java", List.of("-Xverify:all", "-cp",
                String.join(File.pathSeparator, linked.toString(), upstreamRuntimeClassPath(runtime)), "ContextualObserver", runtime.toString())));
    }

    @Test void linksOriginalRuntimeSerializationAndAnnotationProtocolObservers() throws Exception {
        var runtime = dir.resolve("input/language.jar");
        stageUpstreamRuntime(runtime);
        var sources = List.of("SerializationHelpersObserver.java", "CheckedEmissionObserver.java",
                "NativeHelpersObserver.java", "GenericInterfacesObserver.java", "NativeMetadataObserver.java",
                "AnnotationProtocolsObserver.java");
        for (var source : sources)
            try (var fixture = getClass().getResourceAsStream("/programs/language-slice/serialization/" + source)) {
                Files.copy(Objects.requireNonNull(fixture), dir.resolve(source));
            }
        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(upstreamRuntimeClassPath(runtime), sources.toArray(String[]::new)));
        var relocatedRuntime = dir.resolve("relocated/language.jar");
        stageUpstreamRuntime(relocatedRuntime);
        var observer = relocatedRuntime.resolveSibling("serialization-observer.jar");
        assertBatchExit("", packFixture(observer.toString(), "observer"));
        assertBatchExit("", process("java", List.of("-Xverify:all", "-cp",
                observer + File.pathSeparator + upstreamRuntimeClassPath(relocatedRuntime),
                "ceylon.language.serialization.SerializationHelpersObserver", relocatedRuntime.toString(), observer.toString())));
    }

    @Test void linksNativeStringToSelectedCategoryAndRelocatedCallers() throws Exception {
        acceptance("integer-parser", "string-category");
    }

    private static List<InvokeInstruction> methodCalls(byte[] bytecode, String name, String descriptor) {
        return ClassFile.of().parse(bytecode).methods().stream()
                .filter(method -> method.methodName().equalsString(name) && method.methodType().equalsString(descriptor))
                .findFirst().orElseThrow().code().orElseThrow().elementStream()
                .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast).toList();
    }

    @Test void linksOriginalBooleanCasesAndNativeIteratorHelpersWithClosedDescriptors() throws Exception {
        acceptance("boolean-parser");
    }

    @Test void linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols() throws Exception {
        acceptance("character-dispatch");
    }

    @Test void sharesCanonicalEmptyAcrossIndependentLibrariesAndNativeCallable() throws Exception {
        acceptance("empty-application", "empty-mixed");
    }

    @Test void linksNativeOneElementTupleAcrossIndependentLibraries() throws Exception {
        acceptance("tuple-mixed");
    }

    @Test void linksSourceSingletonAcrossIndependentLibrariesAndPreservesPrivateSequences() throws Exception {
        acceptance("singleton-mixed");
    }

    @Test void retainsOptionalSingletonDescriptorsAndCursorNullAcrossArtifacts() throws Exception {
        acceptance("optional-singleton");
    }

    @Test void invokesCapturedFixedUnaryCallablesAcrossIndependentLibraries() throws Exception {
        acceptance("library-fixed-callable");
    }

    @Test void invokesLinkedNativeStringThroughCheckedCalls() throws Exception {
        acceptance("native-string");
    }

    @Test void invokesOriginalEveryPairAcrossIndependentLibraries() throws Exception {
        acceptance("every-pair");
    }

    @Test void invokesOriginalMapsAcrossIndependentLibraries() throws Exception {
        acceptance("singleton-map");
    }

    @Test void upstreamMapUsesTheOriginalDefaultForSourceReceivers() throws Exception {
        acceptance("map-source-defaults");
    }

    @Test void upstreamMapKeepsPublicAndPrivateStreamBoundaries() throws Exception {
        acceptance("map-private-boundaries");
    }

    @Test void upstreamFoldReturnsANullableCursorToPrivateCode() throws Exception {
        acceptance("upstream-nullable-fold");
    }

    private static void assertCheckedIterableObserverCompiled(Run compiled) {
        assertEquals(0, compiled.exit(), compiled.err());
        assertEquals("", compiled.out());
        assertTrue(compiled.err().isEmpty() || compiled.err().replace("\r\n", "\n").equals(
                "Note: Some input files use unchecked or unsafe operations.\n"
                + "Note: Recompile with -Xlint:unchecked for details.\n"), compiled.err());
    }

    private List<String> verifyPackagedMapCalls(String program, byte[] programBytes, String slot, String defaultSlot) {
        var programCalls = invocations(programBytes)
                .stream().map(CompileCommandTest::memberKey).toList();
        assertEquals(2, Collections.frequency(programCalls, slot), programCalls::toString);
        assertEquals(1, Collections.frequency(programCalls, defaultSlot), programCalls::toString);
        var project = ClassFile.of().parse(programBytes).methods().stream().filter(method -> method.methodType()
                .equalsString("(Lceylon/language/Iterable;Lceylon/language/Callable;)Lceylon/language/Iterable;")).findFirst().orElseThrow();
        var projectCalls = project.code().orElseThrow().elementStream()
                .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast).toList();
        assertEquals(List.of(defaultSlot), projectCalls.stream().filter(callInsn -> callInsn.opcode() == Opcode.INVOKEINTERFACE)
                .map(CompileCommandTest::memberKey).toList());
        var projectSite = program.replace('.', '/') + "." + project.methodName().stringValue()
                + project.methodType().stringValue();
        assertEquals(2, Collections.frequency(programCalls, projectSite), programCalls::toString);
        assertTrue(programCalls.stream().noneMatch(member -> member.startsWith("ceylon/language/Tuple.<init>")), programCalls::toString);
        var callbackLoads = new ArrayList<Integer>();
        for (var method : ClassFile.of().parse(programBytes).methods()) {
            var instructions = method.code().orElseThrow().elementStream().filter(Instruction.class::isInstance).toList();
            for (int index = 0; index < instructions.size(); index++) {
                if (instructions.get(index) instanceof InvokeInstruction callInsn && memberKey(callInsn).equals(projectSite))
                    callbackLoads.add(assertInstanceOf(LoadInstruction.class, instructions.get(index - 1)).slot());
            }
        }
        assertEquals(2, callbackLoads.size());
        assertEquals(callbackLoads.getFirst(), callbackLoads.getLast());
        assertTrue(programCalls.stream().anyMatch(member -> member.startsWith("ceylon/language/emptyOrSingleton_.")), programCalls::toString);
        assertTrue(programCalls.stream().anyMatch(member -> member.startsWith("ceylon/language/infinity_.")), programCalls::toString);
        return programCalls;
    }

    private void verifyPackagedListPrefix(String root, String mapSource, Path producer, Path consumer,
            Path runtime) throws Exception {
        var source = root + "/combined.ceylon";
        var oracle = root + "/combined.out";
        for (var name : List.of(source, oracle)) {
            try (var fixture = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(fixture, dir.resolve(name));
            }
        }
        var arguments = withUpstreamRuntime(runtime, "--out", "combined", "--entry", "combined", mapSource, source);
        var compiled = launchWithCache(arguments);
        assertEquals(0, compiled.exit, compiled.err);
        var classes = dir.resolve("combined/classes");
        var appClasses = directoryClassDigests(classes);
        for (var dependency : List.of(runtime, producer, consumer))
            assertTrue(Collections.disjoint(appClasses.keySet(), jarClassDigests(dependency).keySet()));
        var packaged = runtime.resolveSibling("combined.jar");
        assertBatchExit("", packFixture(packaged.toString(), classes.toString()));
        assertEquals(appClasses, jarClassDigests(packaged));
        var expected = Files.readString(dir.resolve(oracle)).replace("\r\n", "\n");
        assertBatchExit(expected, process("java", List.of("-Xverify:all", "-cp",
                upstreamRuntimeClassPath(runtime) + File.pathSeparator + packaged, "run_")));
    }

    @Test void linkedRuntimeObjectsPreserveOriginalStorageAndReadTheCurrentJvmEnvironment() throws Exception {
        acceptance("runtime-environment");
    }

    private void assertModifiedRuntimeHeadersAreRejected(Path runtime) throws Exception {
        stagePrivateCompilerLib();
        var checker = lib.resolve("typechecker-0.1.0.jar");
        var intact = Files.readAllBytes(checker);
        for (var property : List.of("runtime.integerSize", "system.milliseconds")) {
            var name = property.substring(0, property.indexOf('.'));
            var member = property.substring(property.indexOf('.') + 1);
            var source = "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/" + name + ".ceylon";
            String original;
            try (var jar = new JarFile(checker.toFile())) {
                original = jarText(jar, source);
            }
            var altered = original.replace("Integer " + member + ";", "Float " + member + ";");
            assertNotEquals(original, altered);
            var modified = lib.resolve("modified.tmp");
            rewriteRuntime(checker, modified, source, altered.getBytes(StandardCharsets.UTF_8));
            Files.move(modified, checker, StandardCopyOption.REPLACE_EXISTING);
            fixture("shared void run() { Float valueCopy = " + property + "; print(valueCopy.string); }");
            var rejected = launch(withUpstreamRuntime(runtime, "--out", "refused", "--entry", "run", "test.ceylon"));
            assertEquals(3, rejected.exit, rejected.err);
            assertEquals("", rejected.out);
            assertTrue(rejected.err.contains("Pinned bootstrap resource mismatch: " + source), rejected.err);
            assertFalse(Files.exists(dir.resolve("refused")));
            Files.write(checker, intact);
        }
    }

    private static List<Instruction> methodInstructions(byte[] bytes, String name) {
        var method = ClassFile.of().parse(bytes).methods().stream()
                .filter(candidate -> candidate.methodName().equalsString(name)).findFirst().orElseThrow();
        return method.code().orElseThrow().elementStream().filter(Instruction.class::isInstance).map(Instruction.class::cast).toList();
    }

    private static void assertPlatformCall(byte[] owner, String method, String target) {
        var code = methodInstructions(owner, method);
        assertTrue(code.stream().filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                .anyMatch(call -> memberKey(call).equals(target)), code::toString);
    }

    private static List<Instruction> instructions(byte[] classBytes) {
        return ClassFile.of().parse(classBytes).methods().stream().flatMap(method -> method.code().stream())
                .flatMap(code -> code.elementStream()).filter(Instruction.class::isInstance).map(Instruction.class::cast).toList();
    }

    private static void assertTableCalls(List<String> calls, long distinct, long group) {
        assertEquals(distinct, calls.stream().filter(slot -> slot.startsWith("ceylon/language/Iterable.$distinct$tableChecked$(")).count());
        for (var member : List.of("tabulate", "group"))
            assertEquals(member.equals("group") ? group : 1,
                    calls.stream().filter(slot -> slot.startsWith("ceylon/language/Iterable.$" + member + "$tableChecked$(")).count(),
                    calls::toString);
        assertEquals(1, calls.stream().filter(slot -> slot.startsWith("ceylon/language/Map.mapItems(")).count(), calls::toString);
        assertTrue(calls.contains("ceylon/language/Sequence.getFirst()Ljava/lang/Object;"), calls::toString);
    }

    private static void assertAccumulatorCalls(List<String> calls, long fold, long scan, long max) {
        Map.of("fold", fold, "scan", scan, "max", max).forEach((name, count) -> assertEquals(count.longValue(),
                calls.stream().filter(slot -> slot.startsWith("ceylon/language/Iterable.$" + name + "$accumulatorChecked$(")).count(),
                calls::toString));
    }

    private static String memberKey(InvokeInstruction call) {
        return call.owner().asInternalName() + "." + call.name().stringValue() + call.type().stringValue();
    }

    @Test void linksNativeBaseIteratorsAndClosedDescriptorsAcrossArtifacts() throws Exception {
        acceptance("library-base-iterators");
    }

    @Test void linksOriginalListPositionsAcrossIndependentArtifacts() throws Exception {
        acceptance("library-list-positions", "library-list-ordering");
    }

    @Test void linksOriginalPublicMapAndNativeBooleanAcrossArtifacts() throws Exception {
        acceptance("library-public-map", "library-public-closures", "public-boolean-identity");
    }

    @Test void linksOriginalNativeCallableAndCheckedSequenceContractsAcrossArtifacts() throws Exception {
        acceptance("library-callable-contracts");
    }

    @Test void linksCheckedIterableReadsAndCategoryAcrossIndependentArtifacts() throws Exception {
        acceptance("library-iterable-linkage", "library-category-predicates");
    }

    @Test void linksPublicNullableTextIteratorsAndCanonicalEmptyAcrossArtifacts() throws Exception {
        acceptance("library-text-iteration");
    }

    @Test void linksSourceStringIteratorThroughTheHistoricalNextSlot() throws Exception {
        acceptance("source-string-iterator");
    }

    @Test void linksIndependentIteratorLibrariesAndJavaProducer() throws Exception {
        acceptance("library-independent-iteration");
    }

    private static List<InvokeInstruction> invocations(byte[] bytes) {
        return instructions(bytes).stream().filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast).toList();
    }

    private static Map<String, String> directoryClassDigests(Path root) throws Exception {
        var entries = new TreeMap<String, String>();
        try (var files = Files.walk(root)) {
            for (var file : files.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".class")).toList())
                entries.put(root.relativize(file).toString().replace('\\', '/'), sha256(Files.readAllBytes(file)));
        }
        return entries;
    }

    private static Map<String, String> jarClassDigests(Path path) throws Exception {
        var entries = new TreeMap<String, String>();
        try (var jar = new JarFile(path.toFile())) {
            for (var entry : jar.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                try (var input = jar.getInputStream(entry)) {
                    assertNull(entries.put(entry.getName(), sha256(input.readAllBytes())), entry.getName());
                }
            }
        }
        return entries;
    }

    private record Refusal(String declaration, String message) {}

    private void assertGroupedApplicationRejections(String name, List<Refusal> refusals, String... options) throws Exception {
        var root = Files.createDirectory(dir.resolve(name));
        var output = dir.resolve(name + "-rejected");
        var arguments = new ArrayList<>(List.of("--source-root", root.toString(), "--out", output.toString(),
                "--entry", "case0::run"));
        arguments.addAll(List.of(options));
        var sources = new ArrayList<Path>();
        for (var refusal : refusals) {
            var source = Files.createDirectory(root.resolve("case" + sources.size())).resolve("test.ceylon");
            Files.writeString(source, refusal.declaration());
            sources.add(source);
            arguments.add(source.toString());
        }
        var rejected = command(arguments.toArray(String[]::new));
        assertEquals(1, rejected.exit(), rejected.err());
        assertEquals("", rejected.out());
        assertFalse(Files.exists(output));
        for (int i = 0; i < refusals.size(); i++) {
            var location = sources.get(i) + ":1:";
            var message = refusals.get(i).message();
            var pattern = java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(location)
                    + "[1-9][0-9]*: error: " + java.util.regex.Pattern.quote(message));
            assertTrue(rejected.err().lines().anyMatch(line -> pattern.matcher(line).find()), rejected.err());
        }
    }

    // Each declaration has its own diagnostic location. An earlier compiler phase can mask later ones.
    private void assertStreamRejections(List<Refusal> refusals) throws Exception {
        var source = new StringBuilder();
        for (var refusal : refusals) source.append(refusal.declaration()).append('\n');
        fixture(source + "shared void run() {}");
        var result = command("--out", "refused-stream", "--entry", "run", "test.ceylon");
        assertEquals(1, result.exit, result.err);
        assertEquals("", result.out);
        assertFalse(Files.exists(dir.resolve("refused-stream")));
        for (int i = 0; i < refusals.size(); i++) {
            var expected = refusals.get(i);
            String location = "test\\.ceylon:" + (i + 1) + ":[1-9][0-9]*: error: ";
            assertTrue(result.err.lines().anyMatch(line -> line.matches(".*" + location + ".*")
                    && line.contains(expected.message())), () -> expected + "\n" + result.err);
        }
    }

    @Test void isolatedSourceStreamsClassesJarAndTransactionalFailures() throws Exception {
        acceptance("streams");
    }
    @Test void isolatedDistributionCompileRunJdepsAndJar() throws Exception {
        acceptance("text-predicates");
    }
    private List<String> firstAccessSourceArguments(String fixture, List<String> files) throws IOException {
        for (var file : files) {
            var destination = dir.resolve("source").resolve(file);
            Files.createDirectories(destination.getParent());
            try (var input = getClass().getResourceAsStream("/programs/" + fixture + "/" + file)) {
                Files.copy(input, destination);
            }
        }
        var sourceArguments = new ArrayList<>(List.of("--source-root", "source", "--entry", "app::run"));
        files.forEach(file -> sourceArguments.add("source/" + file));
        return sourceArguments;
    }
    @Test void topLevelFirstAccessAcrossFilesAndDefiningLoaders() throws Exception {
        acceptance("first-access");
    }
    @Test void ordinaryObjectFirstAccessSharesValueFailureAndLoaderOwnership() throws Exception {
        acceptance("first-access-objects");
    }
    private static java.lang.reflect.Method accessor(Class<?> program, String name) throws Exception {
        var accessor = accessorOnOwner(program, name);
        if (accessor != null) return accessor;
        for (var owner : program.getDeclaredClasses()) {
            accessor = accessorOnOwner(owner, name);
            if (accessor != null) return accessor;
        }
        throw new AssertionError("Missing accessor for " + name);
    }
    private static java.lang.reflect.Method accessorOnOwner(Class<?> owner, String name) throws Exception {
        for (var field : owner.getDeclaredFields()) {
            if (!field.getType().getSimpleName().equals("$FirstAccess")) continue;
            var description = field.getType().getDeclaredField("description");
            field.setAccessible(true);
            description.setAccessible(true);
            if (!name.equals(description.get(field.get(null)))) continue;
            var binding = field.getName();
            var method = owner.getDeclaredMethod(binding.equals("$cell") ? "$instance"
                    : binding.substring(0, binding.length() - "$cell".length()));
            method.setAccessible(true);
            return method;
        }
        return null;
    }
    private static Object raceFirstAccess(java.lang.reflect.Method accessor) throws Exception {
        int readers = 8;
        var ready = new CountDownLatch(readers);
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(readers, Thread.ofVirtual().factory());
        try {
            var reads = new ArrayList<Future<Object>>();
            for (int i = 0; i < readers; i++) reads.add(executor.submit(() -> {
                ready.countDown();
                assertTrue(start.await(5, TimeUnit.SECONDS));
                return accessor.invoke(null);
            }));
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            var first = reads.getFirst().get(5, TimeUnit.SECONDS);
            for (var read : reads) {
                var value = read.get(5, TimeUnit.SECONDS);
                assertSame(first, value);
            }
            return first;
        } finally {
            executor.shutdownNow();
        }
    }
    private static String observableText(Object value) throws Exception {
        var getter = Arrays.stream(value.getClass().getDeclaredMethods())
                .filter(method -> method.getReturnType() == String.class && method.getParameterCount() == 0)
                .findFirst().orElseThrow();
        getter.setAccessible(true);
        return (String)getter.invoke(value);
    }
    private static void assertFirstAccessFailures(Class<?> program, ClassLoader failureOwner) throws Exception {
        var failing = accessor(program, "failing");
        var failed = invocationCause(failing);
        assertInstanceOf(ArithmeticException.class, failed);
        assertEquals("/ by zero", failed.getMessage());
        assertSame(failed, invocationCause(failing));

        var aa = accessor(program, "aa");
        var bb = accessor(program, "bb");
        var cycle = invocationCause(aa);
        assertCycle(cycle, "aa", failureOwner, failureOwner);
        assertSame(cycle, invocationCause(bb));
        assertSame(cycle, invocationCause(aa));
        assertSame(cycle, invocationCause(bb));
    }
    private static void assertCycle(Throwable cycle, String declaration, ClassLoader owner, ClassLoader assertionOwner)
            throws Exception {
        assertEquals("ceylon.language.InitializationError", cycle.getClass().getName());
        assertSame(owner, cycle.getClass().getClassLoader());
        assertEquals("ceylon.language.AssertionError", cycle.getClass().getSuperclass().getName());
        assertSame(assertionOwner, cycle.getClass().getSuperclass().getClassLoader());
        var origin = cycle.getClass().getProtectionDomain().getCodeSource().getLocation();
        assertEquals(upstreamLanguageJar().toRealPath(), Path.of(origin.toURI()).toRealPath());
        assertEquals("Cyclic initialization trying to read the value of '" + declaration + "' before it was set", cycle.getMessage());
    }
    private static Throwable invocationCause(java.lang.reflect.Method method) {
        return assertThrows(java.lang.reflect.InvocationTargetException.class, () -> method.invoke(null)).getCause();
    }
    @Test void sourceLibraryMatchesPinnedDeclarationAndSeparateConsumer() throws Exception {
        acceptance("source-library-client", "library-source-client");
    }
    private void verifySourceLibraryAbi(Path fixture) throws Exception {
        var expected = new TreeMap<String, Set<String>>();
        for (var line : Files.readString(fixture.resolve("exports.tsv")).lines().skip(1).toList()) {
            var columns = line.split("\t");
            var owner = columns[0].split("<", 2)[0];
            expected.computeIfAbsent(owner, key -> new TreeSet<>()).add(columns[1] + columns[2]);
        }
        try (var jar = new JarFile(dir.resolve("library.jar").toFile())) {
            var inventory = new TreeSet<String>();
            jar.stream().filter(entry -> entry.getName().endsWith(".class")).forEach(entry -> inventory.add(entry.getName()));
            for (var entry : expected.entrySet()) {
                var binary = entry.getKey();
                var classPath = binary.replace('.', '/') + ".class";
                assertTrue(inventory.contains(classPath), classPath);
                java.lang.classfile.ClassModel model;
                try (var contents = jar.getInputStream(jar.getJarEntry(classPath))) {
                    model = java.lang.classfile.ClassFile.of().parse(contents.readAllBytes());
                }
                assertTrue(model.flags().has(java.lang.reflect.AccessFlag.PUBLIC), binary);
                var publicMethods = new TreeSet<String>();
                var bridges = new TreeSet<String>();
                for (var method : model.methods()) {
                    var name = method.methodName().stringValue();
                    var descriptor = method.methodType().stringValue();
                    if (method.flags().has(java.lang.reflect.AccessFlag.PUBLIC)) publicMethods.add(name + descriptor);
                    if (method.flags().has(java.lang.reflect.AccessFlag.BRIDGE)) {
                        assertTrue(method.flags().has(java.lang.reflect.AccessFlag.SYNTHETIC));
                        bridges.add(name + descriptor);
                    }
                    if (name.equals("<init>") && binary.endsWith("_"))
                        assertTrue(method.flags().has(java.lang.reflect.AccessFlag.PRIVATE));
                }
                assertEquals(entry.getValue(), publicMethods, binary);
                assertEquals(binary.equals("impl.Channel") ? Set.of("send(Ljava/lang/Object;)Ljava/lang/Object;",
                        "getItem()Ljava/lang/Object;") : Set.of(), bridges, binary);
                if (binary.equals("api.Port") || binary.equals("impl.Channel")) {
                    var signature = model.findAttribute(java.lang.classfile.Attributes.signature()).orElseThrow()
                            .signature().stringValue();
                    assertEquals(binary.equals("api.Port") ? "<I:Ljava/lang/Object;O:Ljava/lang/Object;>Ljava/lang/Object;"
                            : "Ljava/lang/Object;Lapi/Port<Limpl/Label;Limpl/Label;>;", signature, binary);
                }
            }
            assertTrue(inventory.stream().allMatch(name -> name.startsWith("api/") || name.startsWith("impl/")),
                    inventory::toString);
            var declarations = jarText(jar, "META-INF/ceylon-fenix/declarations.tsv");
            for (var row : List.of("type-parameter\tapi.Port\t0\tI\tin", "type-parameter\tapi.Port\t1\tO\tout",
                    "satisfies\timpl.Channel\tapi.Port<impl.Label,impl.Label>",
                    "member\tapi.Port\tforward\tforward\tshared\tapi.Port#0\tapi.Port#1\tapi.Port.forward",
                    "member\timpl.Channel\tsend\tsend\tshared\timpl.Label\timpl.Label\tapi.Port.send",
                    "accessor\timpl.defaults_\tget_\timpl.defaults_",
                    "accessor\timpl.installed_\tget_\timpl.Channel"))
                assertTrue(declarations.lines().anyMatch(row::equals), row + "\n" + declarations);
            var port = jarText(jar, "META-INF/ceylon-fenix/java/api/Port.java");
            assertTrue(port.contains("public interface Port<I,O>"), port);
            assertTrue(port.matches("(?s).*public O send\\(I \\$b[0-9]+\\);.*public O getItem\\(\\);.*public default O forward\\(I .*"), port);
            var channel = jarText(jar, "META-INF/ceylon-fenix/java/impl/Channel.java");
            assertTrue(channel.contains("public final class Channel implements api.Port<impl.Label,impl.Label>"), channel);
            assertTrue(channel.matches("(?s).*public Channel\\(impl.Label \\$b[0-9]+\\).*public impl.Label send\\(impl.Label \\$b[0-9]+\\).*"), channel);
            var map = jarText(jar, "META-INF/ceylon-fenix/maps/impl/Channel.java.tsv");
            assertTrue(map.matches("(?s).*impl/Channel\\.java\\t[0-9]+\\t.*Channel\\.ceylon\\t4\\t.*"), map);
            var provenance = jarText(jar, "META-INF/ceylon-fenix/library-sources.tsv");
            assertTrue(provenance.contains("source-owner\timpl.Channel\t"), provenance);
            assertTrue(provenance.contains("emitted-owner\timpl.$FirstAccess\n"), provenance);
            assertFalse(provenance.contains("client/run.ceylon"), provenance);
        }
        var disassembly = process("javap", List.of("-p", "-s", "-c", "-v", "-cp", "library.jar", "api.Port", "impl.Channel"));
        assertEquals(0, disassembly.exit, disassembly.err);
        for (var pattern : List.of(
                "invokeinterface[^\n]+InterfaceMethod send:\\(Ljava/lang/Object;\\)Ljava/lang/Object;",
                "checkcast[^\n]+class impl/Label",
                "invokevirtual[^\n]+Method send:\\(Limpl/Label;\\)Limpl/Label;",
                "invokevirtual[^\n]+Method getItem:\\(\\)Limpl/Label;",
                "invokevirtual[^\n]+Method impl/Label\\.getText:\\(\\)Ljava/lang/String;"))
            assertTrue(java.util.regex.Pattern.compile(pattern).matcher(disassembly.out).find(), pattern + "\n" + disassembly.out);
    }
    private void verifyLibraryDefiningLoader() throws Exception {
        var library = applicationUrls(dir.resolve("library.jar"));
        var compiled = new URL[] {dir.resolve("consumer-classes").toUri().toURL()};
        var captured = new ByteArrayOutputStream();
        var saved = System.out;
        try (var shared = new URLClassLoader(library, ClassLoader.getPlatformClassLoader());
             var independent = new URLClassLoader(library, ClassLoader.getPlatformClassLoader());
             var left = new URLClassLoader(compiled, shared);
             var right = new URLClassLoader(compiled, shared);
             var fresh = new URLClassLoader(compiled, independent);
             var output = new PrintStream(captured, true, StandardCharsets.UTF_8)) {
            System.setOut(output);
            var leftCaller = left.loadClass("LoaderConsumer");
            var rightCaller = right.loadClass("LoaderConsumer");
            var freshCaller = fresh.loadClass("LoaderConsumer");
            assertNotSame(leftCaller, rightCaller);
            var installed = leftCaller.getMethod("installed").invoke(null);
            assertSame(shared, installed.getClass().getClassLoader());
            assertSame(installed, rightCaller.getMethod("installed").invoke(null));
            var object = leftCaller.getMethod("object").invoke(null);
            assertSame(object, rightCaller.getMethod("object").invoke(null));
            var seed = leftCaller.getMethod("seed").invoke(null);
            assertSame(seed, rightCaller.getMethod("seed").invoke(null));
            assertSame(seed, installed.getClass().getMethod("getItem").invoke(installed));
            var independentValue = freshCaller.getMethod("installed").invoke(null);
            assertSame(independent, independentValue.getClass().getClassLoader());
            assertNotSame(installed, independentValue);
            assertNotSame(object, freshCaller.getMethod("object").invoke(null));
            assertNotSame(seed, freshCaller.getMethod("seed").invoke(null));
        } finally {
            System.setOut(saved);
        }
        assertEquals("object-init\nchannel-init\nobject-init\nchannel-init\n",
                captured.toString(StandardCharsets.UTF_8).replace("\r\n", "\n"));
    }
    private static String jarText(JarFile jar, String entry) throws IOException {
        try (var stream = jar.getInputStream(jar.getJarEntry(entry))) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
    private static String sha256(byte[] bytes) throws java.security.NoSuchAlgorithmException {
        return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes));
    }
    @Test void isolatedGenericAbstractSuperclassConstruction() throws Exception {
        acceptance("generic-abstract-superclass");
    }
    @Test void isolatedComparisonUnitAndRejectedPublication() throws Exception {
        acceptance("comparison");
    }
    @Test void isolatedComparableUnitAndRejectedPublication() throws Exception {
        acceptance("comparable");
    }
    @Test void sourceFailuresAndEntryFailures() throws Exception {
        for (var text : List.of("shared void run() { absent(); }",
                "void run() {}", "shared Integer run()=>1;",
                "shared void run(Integer n){}", "shared void other(){}", "shared void run() { @; }",
                "shared void run() { print(9223372036854775808); }")) {
            fixture(text);
            // Keep ordinary semantic and lexer diagnostics and a fresh launcher for admission failures.
            Run r;
            if (text.contains("absent()") || text.contains("@;")) r = compile();
            else if (text.contains("[1,2]")) r = compileWithCache();
            else r = command("--out", "app", "--entry", "run", "test.ceylon");
            assertEquals(1, r.exit, text + r.err); assertEquals("", r.out);
            assertFalse(Files.exists(dir.resolve("app"))); assertTrue(r.err.contains(": error:"));
        }
    }
    @Test void explicitDirectoryAndJarInputsStayExternalAtRuntime() throws Exception {
        Path dependency = Files.createDirectory(dir.resolve("dependency with spaces"));
        Path java = dir.resolve("Numbers.java");
        Files.writeString(java, "package demo; public final class Numbers {public static long twice(long n){return n*2;}}");
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "--release", "25", "-proc:none", "-d", dependency.toString(), java.toString()));
        Path processorSource = dir.resolve("MarkerProcessor.java");
        Path processorClasses = Files.createDirectory(dir.resolve("processor-classes"));
        Files.writeString(processorSource, """
            package processors;
            import javax.annotation.processing.*;
            import javax.lang.model.element.*;
            import javax.lang.model.SourceVersion;
            import java.util.Set;
            @SupportedAnnotationTypes("*")
            public class MarkerProcessor extends AbstractProcessor {
                public SourceVersion getSupportedSourceVersion() { return SourceVersion.latestSupported(); }
                public boolean process(Set<? extends TypeElement> a, RoundEnvironment r) {
                    try { java.nio.file.Files.writeString(java.nio.file.Path.of("processor.marker"), "executed"); }
                    catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
                    return false;
                }
            }
            """);
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "--release", "25", "-proc:none", "-d", processorClasses.toString(), processorSource.toString()));
        Path jar = dir.resolve("dependency.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry("demo/Numbers.class"));
            Files.copy(dependency.resolve("demo/Numbers.class"), out); out.closeEntry();
            out.putNextEntry(new JarEntry("processors/MarkerProcessor.class"));
            Files.copy(processorClasses.resolve("processors/MarkerProcessor.class"), out); out.closeEntry();
            out.putNextEntry(new JarEntry("META-INF/services/javax.annotation.processing.Processor"));
            out.write("processors.MarkerProcessor\n".getBytes(StandardCharsets.UTF_8)); out.closeEntry();
        }
        Path marker = dir.resolve("processor.marker");
        var control = process("javac", List.of("-proc:only", "--processor-path", jar.toString(),
                "-processor", "processors.MarkerProcessor", java.toString()));
        assertEquals(0, control.exit, control.err);
        assertEquals("executed", Files.readString(marker));
        Files.delete(marker);
        fixture("import demo {Numbers} shared void run(){print(Numbers.twice(21));}");
        int sequence = 0;
        for (var input : List.of(dependency, jar)) {
            String app = "external" + sequence++;
            var compiled = launch("--out", app, "--entry", "run", "--java-dependency", input.toString(), "test.ceylon");
            assertEquals(0, compiled.exit, compiled.err); assertEquals("", compiled.err);
            assertFalse(Files.exists(marker), "Explicit dependency processor ran during compilation");
            assertFalse(Files.exists(dir.resolve(app + "/classes/demo")));
            var executed = process("java", List.of("-cp", applicationClassPath(app + "/classes" + File.pathSeparator + input),
                    "run_"));
            assertEquals(0, executed.exit, executed.err); assertEquals("42\n", executed.out);
            assertFalse(Files.exists(marker), "Explicit dependency processor ran during application execution");
            var missing = process("java", List.of("-cp", applicationClassPath(app + "/classes"), "run_"));
            assertNotEquals(0, missing.exit); assertTrue(missing.err.contains("NoClassDefFoundError: demo/Numbers"), missing.err);
        }
        if (System.getProperty("os.name").startsWith("Windows")) {
            try (var locked = Files.newByteChannel(jar,
                    Set.of(StandardOpenOption.READ, com.sun.nio.file.ExtendedOpenOption.NOSHARE_READ))) {
                var denied = command("--out", "locked-output", "--entry", "run", "--java-dependency", jar.toString(), "test.ceylon");
                assertEquals(2, denied.exit, denied.err); assertEquals("", denied.out);
                assertFalse(Files.exists(dir.resolve("locked-output")));
            }
            try (var locked = Files.newByteChannel(dir.resolve("test.ceylon"),
                    Set.of(StandardOpenOption.READ, com.sun.nio.file.ExtendedOpenOption.NOSHARE_READ))) {
                var denied = command("--out", "locked-source", "--entry", "run", "test.ceylon");
                assertEquals(2, denied.exit, denied.err); assertEquals("", denied.out);
                assertTrue(denied.err.contains("Cannot compile input") && denied.err.contains("test.ceylon"), denied.err);
                assertFalse(Files.exists(dir.resolve("locked-source")));
            }
        }
        // Successful compiler and runtime readers release the caller's archive.
        Files.move(jar, dir.resolve("released.jar"));
    }
    @Test void inputAndFlagErrors() throws Exception {
        fixture("shared void run(){}");
        for (var args : List.of(new String[]{}, new String[]{"--out", "app"}, new String[]{"--wat"},
                new String[]{"--out", "app", "--out", "other", "--entry", "run", "test.ceylon"},
                new String[]{"--out", "app", "--entry", "run", "test.ceylon", "test.ceylon"},
                new String[]{"--out", "app", "--entry", "run", "missing.ceylon"},
                new String[]{"--out", "app", "--entry", "run", "."})) {
            var r = command(args); assertEquals(2, r.exit, r.err); assertEquals("", r.out);
        }
        Files.createDirectory(dir.resolve("app")); assertEquals(2, command("--out", "app", "--entry", "run", "test.ceylon").exit);
        Files.delete(dir.resolve("app"));
        Files.write(dir.resolve("test.ceylon"), new byte[]{(byte)0xc3, 0x28}); assertEquals(2, command("--out", "app", "--entry", "run", "test.ceylon").exit);
        Files.createDirectory(dir.resolve("root"));
        assertEquals(2, command("--out", "app", "--entry", "run", "--source-root", "root", "test.ceylon").exit);
        assertEquals(0, commandWithExactInputs("--help").exit);
        var missing = launch("--out", "app", "--entry", "run", "missing.ceylon");
        assertEquals(2, missing.exit); assertEquals("", missing.out);
    }
    void omittedDefaultIsExitOne(String declarations, String call) throws Exception {
        String entry = "shared void run(){" + call + "}";
        for (boolean before : List.of(false)) {
            fixture(before ? entry + "\n" + declarations : declarations + "\n" + entry);
            var result = command("--out", "app", "--entry", "run", "test.ceylon");
            assertEquals(1, result.exit, result.err); assertEquals("", result.out);
            assertTrue(result.err.matches("(?s).*test\\.ceylon:" + (before ? 1 : 2)
                    + ":[1-9][0-9]*: error: Defaulted and sequenced parameters are unsupported.*"), result.err);
            assertFalse(result.err.contains("Internal"), result.err);
            assertFalse(Files.exists(dir.resolve("app")));
            try (var files = Files.list(dir)) {
                assertFalse(files.anyMatch(p -> p.getFileName().toString().startsWith(".fenix-staging-")));
            }
        }
    }

    @Test void omittedDefaultFormalInterfaceArgumentRunsInEitherDeclarationOrder() throws Exception {
        acceptance("default-dispatch-7918-0", "default-dispatch-7918-1");
    }
    @Test void omittedDefaultInheritedImplementationRunsInEitherDeclarationOrder() throws Exception {
        acceptance("default-dispatch-7922-0", "default-dispatch-7922-1");
    }
    private void assertOmittedDefaultDispatch(String declarations) throws Exception {
        var entry = "shared void run(){I c=C(); print(c.f());}";
        for (boolean before : List.of(false, true)) {
            var output = before ? "entry-first" : "declarations-first";
            fixture(before ? entry + "\n" + declarations : declarations + "\n" + entry);
            var result = command("--out", output, "--entry", "run", "test.ceylon");
            assertEquals(0, result.exit, result.err);
            assertEquals("", result.err);
            assertBatchExit("x\n", process("java", List.of("-Xverify:all", "-cp",
                    applicationClassPath(output + "/classes"), "run_")));
        }
    }
    @Test void inheritedComputedGetterCompilesAndExcludedBlockIsLocated() throws Exception {
        acceptance("inherited-getter");
    }
    @Test void corruptBootstrapIsInternal() throws Exception {
        stagePrivateCompilerLib();
        fixture("shared void run(){}");
        Path jar = lib.resolve("typechecker-0.1.0.jar"), corrupt = lib.resolve("corrupt.tmp");
        byte[] intact=Files.readAllBytes(jar);
        try (var input = new JarFile(jar.toFile()); var output = new JarOutputStream(Files.newOutputStream(corrupt))) {
            for (var entry : Collections.list(input.entries())) {
                if (entry.getName().endsWith("/bootstrap/ceylon/language/Number.ceylon")) continue;
                output.putNextEntry(new JarEntry(entry.getName()));
                try (var data = input.getInputStream(entry)) { data.transferTo(output); }
                output.closeEntry();
            }
        }
        Files.move(corrupt, jar, StandardCopyOption.REPLACE_EXISTING);
        var r = compile(); assertEquals(3, r.exit, r.err); assertEquals("", r.out);
        assertTrue(r.err.contains("bootstrap") || r.err.contains("bundled language")); assertFalse(Files.exists(dir.resolve("app")));
        Files.write(jar, intact);
        fixture("import ceylon.language { impossible=nothing } String get() => impossible; shared void run(){}");
        var nothingSource = org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNothingGetter.SOURCE;
        byte[] changed;
        try (var input = new JarFile(jar.toFile()); var source = input.getInputStream(input.getJarEntry(nothingSource))) {
            changed = source.readAllBytes();
        }
        changed[0] ^= 1;
        rewriteRuntime(jar, corrupt, nothingSource, changed);
        Files.move(corrupt, jar, StandardCopyOption.REPLACE_EXISTING);
        var getterFailure = compile();
        assertEquals(3, getterFailure.exit, getterFailure.err);
        assertEquals("", getterFailure.out);
        assertTrue(getterFailure.err.contains("Pinned bootstrap resource mismatch: " + nothingSource), getterFailure.err);
        assertFalse(Files.exists(dir.resolve("app")));
        Files.write(jar, intact);
    }
    @Test void unrelatedAnnotationProcessorCannotRun() throws Exception {
        stagePrivateCompilerLib();
        fixture("shared void run(){print(\"safe\");}");
        Path src = dir.resolve("Poison.java"), classes = Files.createDirectory(dir.resolve("poison"));
        Files.writeString(src, """
            import javax.annotation.processing.*;
            import javax.lang.model.element.*;
            import javax.lang.model.SourceVersion;
            import java.util.Set;
            @SupportedAnnotationTypes("*")
            public class Poison extends AbstractProcessor {
                public SourceVersion getSupportedSourceVersion() { return SourceVersion.latestSupported(); }
                public boolean process(Set<? extends TypeElement> a, RoundEnvironment r) {
                    throw new AssertionError("POISON PROCESSOR EXECUTED");
                }
            }
            """);
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-proc:none", "-d", classes.toString(), src.toString()));
        try (var jar = new JarOutputStream(Files.newOutputStream(lib.resolve("unrelated.jar")))) {
            jar.putNextEntry(new JarEntry("Poison.class")); Files.copy(classes.resolve("Poison.class"), jar); jar.closeEntry();
            jar.putNextEntry(new JarEntry("META-INF/services/javax.annotation.processing.Processor"));
            jar.write("Poison\n".getBytes(java.nio.charset.StandardCharsets.UTF_8)); jar.closeEntry();
        }
        Files.writeString(dir.resolve("Program.java"), "invalid unrelated source");
        var result = compile(); assertEquals(0, result.exit, result.err);
        var r = process("java", List.of("--class-path", applicationClassPath("app/classes"), "run_"));
        assertEquals(0, r.exit, r.err); assertEquals("safe\n", r.out);
    }
    @Test void internalExceptionsAreExitThreeAndIoIsExitTwo() throws Exception {
        fixture("shared void run(){}");
        for (String marker : List.of("injected emitter failure", "injected javac failure", "unexpected visitor failure")) {
            var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
            int exit = CompileCommand.run(withPinnedRuntimeOptions(new String[]{"--out", dir.resolve("app").toString(), "--entry", "run", dir.resolve("test.ceylon").toString()}),
                    new PrintStream(out), new PrintStream(err), (sources, options) -> { throw new IllegalStateException(marker); });
            assertEquals(3, exit); assertEquals("", out.toString()); assertTrue(err.toString().contains(marker));
            assertFalse(Files.exists(dir.resolve("app")));
        }
        assertEquals(2, CompileCommand.run(withPinnedRuntimeOptions(new String[]{"--out", dir.resolve("app").toString(), "--entry", "run", dir.resolve("test.ceylon").toString()}),
                new PrintStream(new ByteArrayOutputStream()), new PrintStream(new ByteArrayOutputStream()),
                (sources, options) -> { throw new IOException("injected disk failure"); }));
        for (IOException failure : List.of(new AccessDeniedException("persistent publication denial"),
                new java.io.InterruptedIOException("interrupted publication"))) {
            var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
            assertEquals(2, CompileCommand.run(withPinnedRuntimeOptions(new String[]{"--out", dir.resolve("app").toString(), "--entry", "run", dir.resolve("test.ceylon").toString()}),
                    new PrintStream(out), new PrintStream(err), (sources, options) -> { throw failure; }));
            assertEquals("", out.toString()); assertTrue(err.toString().contains(failure.getMessage()));
            assertFalse(Files.exists(dir.resolve("app")));
        }
    }
}
