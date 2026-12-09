package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Instruction;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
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
    private static Path fixtureCompilerLib;

    private static void stageUpstreamRuntime(Path language) throws IOException {
        var bootstrap = upstreamBootstrap();
        Files.createDirectories(language.getParent());
        for (var destination : upstreamRuntimePaths(language)) {
            var name = destination.equals(language) ? "ceylon.language-1.3.4-SNAPSHOT.jar" : destination.getFileName().toString();
            if (!Files.exists(destination)) Files.copy(bootstrap.resolve(name), destination);
        }
    }

    Path lib, home;
    record Run(int exit, String out, String err) {}
    @BeforeEach void stage() throws Exception {
        lib = fixtureCompilerLib();
        home = Files.createDirectory(dir.resolve("home"));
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
        try (var stock = stockToolWorker) {
            // Scope exit closes any lazy workers started by the selected cases.
        }
    }
    void fixture(String text) throws Exception { Files.writeString(dir.resolve("test.ceylon"), text); }
    Run process(String tool, List<String> args) throws Exception {
        return process(dir, tool, args);
    }

    private Run process(Path workingDirectory, String tool, List<String> args) throws Exception {
        var command = new ArrayList<String>();
        command.add(Path.of(System.getProperty("java.home"), "bin", tool).toString()); command.addAll(args);
        if (tool.equals("java")) command.addAll(1, List.of("-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8"));
        Path stdout = Files.createTempFile(dir, "stdout", ".txt"), stderr = Files.createTempFile(dir, "stderr", ".txt");
        var builder = new ProcessBuilder(command).directory(workingDirectory.toFile())
                .redirectOutput(stdout.toFile()).redirectError(stderr.toFile());
        for (String key : List.of("CLASSPATH", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS")) builder.environment().remove(key);
        builder.environment().put("HOME", home.toString()); builder.environment().put("USERPROFILE", home.toString());
        var p = builder.start();
        long timeout = Long.getLong("fenix.test.processTimeoutSeconds", 45L);
        boolean finished;
        try {
            finished = p.waitFor(timeout, TimeUnit.SECONDS);
        } finally {
            if (p.isAlive()) {
                p.descendants().forEach(ProcessHandle::destroyForcibly);
                p.destroyForcibly();
                if (!p.waitFor(10, TimeUnit.SECONDS)) throw new IOException("Subprocess did not terminate: " + command);
            }
        }
        if (!finished) fail("Subprocess timed out after " + timeout + "s: " + command + "\n" + Files.readString(stdout) + Files.readString(stderr));
        return new Run(p.exitValue(), Files.readString(stdout).replace("\r\n", "\n"), Files.readString(stderr));
    }
    Run launch(String... args) throws Exception {
        var testClasses = Path.of(CompilerTestInvocation.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        var all = new ArrayList<>(List.of("-Duser.home=" + home, "--class-path",
                testClasses + File.pathSeparator + lib + "/*", CompilerTestInvocation.class.getName()));
        all.addAll(List.of(withPinnedRuntimeOptions(args)));
        return process("java", all);
    }
    Run command(String... args) throws Exception {
        return commandWithExactInputs(withPinnedRuntimeOptions(args));
    }

    private Run commandWithExactInputs(String... args) {
        var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
        int exit = CompileCommand.run(absoluteArguments(args).toArray(String[]::new), new PrintStream(out), new PrintStream(err));
        return new Run(exit, out.toString(), err.toString());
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
        var directory = Path.of(System.getenv("FENIX_RUNTIME_LIB"));
        assertTrue(Files.isDirectory(directory), "Build the runtime with :jvm:runtime.");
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

    @Test
    void upstreamBallotTallyPassesFrequencyMapBetweenCheckedHelpers() throws Exception {
        acceptance("upstream-ballot-tally");
    }

    @Test
    void upstreamBallotLookupReportsSelectedCountsFromOnePackagedApplication() throws Exception {
        acceptance("upstream-ballot-lookup");
    }

    @Test
    void upstreamCharacterHistogramCountsCodePointsInEachArgument() throws Exception {
        acceptance("upstream-character-histogram");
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

    private static final String UPSTREAM_PROGRAM = "org/eclipse/ceylon/fenix/generated/Program";

    private record UpstreamApplicationFixture(String runtimeClassPath, String[] compileArguments) {}

    private record UpstreamApplication(String source, String classPath, String mainClass) {}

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
        var compiled = launch(fixture.compileArguments());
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

    @Test void linksBoxedFloatWithoutDuplicatingItsRuntimeOwner() throws Exception {
        acceptance("boxed-float");
    }

    @Test void transportsFloatThroughIndependentlyCompiledSingletonConsumers() throws Exception {
        acceptance("float-java-interop");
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
        acceptance("byte-scalar", "byte-java-interop");
    }

    private static byte[] jarBytes(JarFile jar, String entry) throws IOException {
        try (var input = jar.getInputStream(jar.getJarEntry(entry))) {
            return input.readAllBytes();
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

    @Test void linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses() throws Exception {
        acceptance("boxed-integer");
    }

    @Test void linksBoxedComparisonAcrossProcessesAndApplicationLoaders() throws Exception {
        acceptance("comparison-linked");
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
        var built = compile();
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
        acceptance("resource-exit");
    }

    @Test void linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava() throws Exception {
        String root = "/programs/runtime-contracts/";
        try (var source = getClass().getResourceAsStream(root + "jvm-leaves.ceylon")) {
            fixture(new String(source.readAllBytes(), StandardCharsets.UTF_8));
        }
        var missing = commandWithExactInputs("--out", "missing", "--entry", "run", "test.ceylon");
        assertEquals(2, missing.exit, missing.err);
        assertTrue(missing.err.contains("--language-runtime"), missing.err);
        assertFalse(Files.exists(dir.resolve("missing")));

        var runtime = dir.resolve("relocated/leaves.jar");
        stageUpstreamRuntime(runtime);
        var linked = launch(withUpstreamRuntime(runtime, "--out", "linked", "--entry", "run", "test.ceylon"));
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
        try (var fixture = getClass().getResourceAsStream("/programs/runtime-contracts/ContextualObserver.java")) {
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
            try (var fixture = getClass().getResourceAsStream("/programs/runtime-contracts/serialization/" + source)) {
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

    private void verifyPackagedListPrefix(String root, String mapSource, Path producer, Path consumer,
            Path runtime) throws Exception {
        var source = root + "/combined.ceylon";
        var oracle = root + "/combined.out";
        for (var name : List.of(source, oracle)) {
            try (var fixture = getClass().getResourceAsStream("/programs/runtime-contracts/" + name)) {
                Files.copy(fixture, dir.resolve(name));
            }
        }
        var arguments = withUpstreamRuntime(runtime, "--out", "combined", "--entry", "combined", mapSource, source);
        var compiled = launch(arguments);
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

    private static List<Instruction> methodInstructions(byte[] bytes, String name) {
        var method = ClassFile.of().parse(bytes).methods().stream()
                .filter(candidate -> candidate.methodName().equalsString(name)).findFirst().orElseThrow();
        return method.code().orElseThrow().elementStream().filter(Instruction.class::isInstance).map(Instruction.class::cast).toList();
    }

    private static List<Instruction> instructions(byte[] classBytes) {
        return ClassFile.of().parse(classBytes).methods().stream().flatMap(method -> method.code().stream())
                .flatMap(code -> code.elementStream()).filter(Instruction.class::isInstance).map(Instruction.class::cast).toList();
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

    // Each declaration has its own diagnostic location. An earlier compiler phase can mask later ones.

    @Test void isolatedSourceStreamsClassesJarAndTransactionalFailures() throws Exception {
        acceptance("streams");
    }
    @Test void isolatedDistributionCompileRunJdepsAndJar() throws Exception {
        acceptance("text-predicates");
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
    @Test void sourceLibraryMatchesPinnedDeclarationAndSeparateConsumer() throws Exception {
        acceptance("source-library-client", "library-source-client");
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
            else if (text.contains("[1,2]")) r = compile();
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
