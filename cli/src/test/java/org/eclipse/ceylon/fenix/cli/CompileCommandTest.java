package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.lang.classfile.Annotation;
import java.lang.classfile.AnnotationValue;
import java.lang.classfile.AttributedElement;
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
import org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder;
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

    private static Path runtimeFixture;

    /** Keep the builder's archive intact when a test edits or relocates its copy. */
    private static void copyRuntimeFixture(Path output) throws IOException {
        if (runtimeFixture == null) {
            var archive = sharedRuntimeDirectory.resolve("language.jar");
            LanguageLibraryBuilder.build(archive);
            runtimeFixture = archive;
        }
        Files.createDirectories(output.getParent());
        Files.copy(runtimeFixture, output);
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
        all.addAll(List.of(args)); return process("java", all);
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
        options.addAll(List.of(args));
        return process("java", options);
    }
    private static String compilerClassPath(Path directory) throws IOException {
        try (var entries = Files.list(directory)) {
            return String.join(File.pathSeparator, entries.filter(path -> path.toString().endsWith(".jar"))
                    .sorted().map(Path::toString).toList());
        }
    }
    Run command(String... args) throws Exception {
        var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
        int exit = CompileCommand.run(absoluteArguments(args).toArray(String[]::new), new PrintStream(out), new PrintStream(err));
        return new Run(exit, out.toString(), err.toString());
    }
    private Run compileFixture(String... args) throws Exception {
        if (compilerWorker == null)
            compilerWorker = new FixtureToolWorker(Files.createDirectory(sharedRuntimeDirectory.resolve("fixture-compiler")),
                    fixtureCompilerLib(), 8);
        var result = compilerWorker.run("compile", absoluteArguments(args), dir);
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

    @Test void retainedRefinementsUseCheckedDefaultsAndVirtualDispatch() throws Exception {
        Files.writeString(dir.resolve("test.ceylon"), """
                Integer mark(String label, Integer number) { print(label); return number; }
                interface Combine {
                    shared formal Integer combine(Integer first,
                        Integer second = mark("default second", first + 1),
                        Integer third = mark("default third", second + 1));
                }
                class Actual() satisfies Combine {
                    shared actual Integer combine(Integer left, Integer middle, Integer right) {
                        print("override");
                        return left * 100 + middle * 10 + right;
                    }
                }
                Combine receiver() { print("receiver"); return Actual(); }
                shared void run() {
                    print(receiver().combine {
                        third = mark("supplied third", 9);
                        first = mark("supplied first", 3);
                    });
                    value retained = receiver().combine;
                    print(retained(mark("one argument", 1)));
                    print(retained(2, 5));
                    print(retained(3, 5, 8));
                    print(Actual().combine(4));
                    value bit = 0.byte.set;
                    print(bit(7).unsigned);
                    print(bit(7, false).unsigned);
                }
                """);
        var runtime = upstreamLanguageJar();
        var bootstrap = runtime.getParent();
        var compiled = launchWithCache("--out", "app", "--entry", "run", "--language-runtime", runtime.toString(),
                "--java-dependency", bootstrap.resolve("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar").toString(),
                "--java-dependency", bootstrap.resolve("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar").toString(),
                "test.ceylon");
        assertEquals(0, compiled.exit(), compiled.err());
        var classes = dir.resolve("app/classes");
        assertBatchExit("""
                receiver
                supplied third
                supplied first
                default second
                override
                349
                receiver
                one argument
                default second
                default third
                override
                123
                default third
                override
                256
                override
                358
                default second
                default third
                override
                456
                128
                0
                """, process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                upstreamRuntimeClassPath() + File.pathSeparator + classes, UPSTREAM_PROGRAM.replace('/', '.'))));
        try (var nested = Files.list(classes.resolve("org/eclipse/ceylon/fenix/generated"))) {
            var bindings = new HashSet<String>();
            for (var file : nested.filter(path -> path.toString().endsWith(".class")).toList())
                invocations(Files.readAllBytes(file)).forEach(call -> bindings.add(memberKey(call)));
            assertTrue(bindings.contains("ceylon/language/Byte.set(BJ)B"), bindings.toString());
            assertTrue(bindings.contains("ceylon/language/Byte.set(BJZ)B"), bindings.toString());
        }
    }

    @Test void localApplicationDescriptorIsValidatedBeforeCheckingItsBody() throws Exception {
        var demo = Files.createDirectories(dir.resolve("sources/demo"));
        var descriptor = demo.resolve("module.ceylon");
        Files.writeString(demo.resolve("run.ceylon"), "shared void run() { print(1); }");
        String[] args = {"--out", "app", "--source-root", "sources", "--entry", "demo::run",
                "sources/demo/module.ceylon", "sources/demo/run.ceylon"};
        for (var invalid : List.of("module demo \"1\" { import other \"1\"; }", "module other \"1\" {}",
                "module demo \"\" {}", "module demo \"1\" {", "@error; module demo \"1\" {}",
                "module demo \"1 2\" {}")) {
            Files.writeString(descriptor, invalid);
            var result = command(args);
            assertEquals(1, result.exit(), result.err());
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
        var bootstrap = upstreamBootstrap();
        var language = bootstrap.resolve("ceylon.language-1.3.4-SNAPSHOT.jar");
        var common = bootstrap.resolve("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar");
        var model = bootstrap.resolve("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar");
        var classPath = String.join(File.pathSeparator, language.toString(), common.toString(), model.toString());
        var sources = Files.createDirectories(dir.resolve("sources/demo"));
        for (var name : List.of("module.ceylon", "run.ceylon")) {
            try (var input = getClass().getResourceAsStream("/programs/upstream-range/demo/" + name)) {
                Files.copy(Objects.requireNonNull(input), sources.resolve(name));
            }
        }
        var compiled = launchWithCache("--out", "app", "--entry", "demo::run", "--source-root", "sources",
                "--language-runtime", language.toString(), "--java-dependency", common.toString(),
                "--java-dependency", model.toString(), "sources/demo/module.ceylon", "sources/demo/run.ceylon");
        assertEquals(0, compiled.exit(), compiled.err());
        assertEquals("", compiled.err());
        var program = "org/eclipse/ceylon/fenix/generated/Program";
        assertEquals(Set.of(program + ".class"), directoryClassDigests(dir.resolve("app/classes")).keySet());
        assertFalse(Files.exists(dir.resolve("app/language-runtime.jar")));
        var emitted = dir.resolve("app/src/" + program + ".java");
        var source = Files.readString(emitted);
        assertEquals(1, source.lines().filter(line -> line.contains(".iterator()")).count());
        assertEquals(1, source.lines().filter(line -> line.contains(".next()")).count());
        assertEquals(1, source.lines().filter(line -> line.contains("== ceylon.language.finished_.get_()")).count());
        assertEquals(1, source.lines().filter(line -> line.contains("ceylon.language.print_.print(")).count());
        for (var element : List.of("Integer", "Character")) {
            assertEquals(1, source.lines().filter(line -> line.contains("span_.span(")
                    && line.contains("TypeDescriptor.klass(ceylon.language." + element + ".class)")).count());
        }
        var classes = Files.createDirectory(dir.resolve("stock-classes"));
        var javac = process("javac", List.of("--release", "25", "-proc:none", "-cp", classPath,
                "-d", classes.toString(), emitted.toString()));
        assertEquals(0, javac.exit(), javac.err());
        assertEquals(Set.of(program + ".class"), directoryClassDigests(classes).keySet());
        var bytes = Files.readAllBytes(classes.resolve(program + ".class"));
        var invocations = invocations(bytes);
        var rangeCalls = invocations.stream().filter(call -> call.owner().asInternalName().equals("ceylon/language/span_")).toList();
        assertEquals(2, rangeCalls.size());
        assertSharedUpstreamLoops(bytes, program, 2L);
        var artifact = dir.resolve("application.jar");
        var packaged = process("jar", List.of("--create", "--file", artifact.toString(), "-C", classes.toString(), "."));
        assertEquals(0, packaged.exit(), packaged.err());
        assertEquals(Set.of(program + ".class"), jarClassDigests(artifact).keySet());
        var executed = process("java", List.of("-Xlog:class+load=info:file=class-load.log", "-cp",
                artifact + File.pathSeparator + classPath, program.replace('/', '.')));
        assertEquals(0, executed.exit(), executed.err());
        assertEquals("1\n2\n3\na\nb\nc\n", executed.out());
        assertEquals("", executed.err());
        var loaded = Files.readString(dir.resolve("class-load.log"));
        for (var owner : List.of("Iterable", "Iterator", "span_", "Span", "print_", "finished_", "Integer", "Character")) {
            assertTrue(loaded.lines().anyMatch(line -> line.contains("ceylon.language." + owner + " source: ")
                    && line.endsWith(language.getFileName().toString())), owner);
        }
        for (var name : List.of("iteration.ceylon", "indexing.ceylon")) {
            try (var input = getClass().getResourceAsStream("/programs/upstream-range/demo/" + name)) {
                Files.copy(Objects.requireNonNull(input), sources.resolve(name));
            }
        }
        Files.writeString(sources.resolve("print-scalars.ceylon"), """
                void printByte(Byte? item) { print(item); }
                void printMixed(Byte|String item) { print(item); }
                void printOptionals(Float? number, Boolean? flag, Character? letter, Integer? integer, String? text) {
                    print(number);
                    print(flag);
                    print(letter);
                    print(integer);
                    print(text);
                }
                void printScalars() {
                    print(255.byte);
                    print(-0.0);
                    print(true);
                    print(42);
                    print('é');
                    print("text");
                    print(null);
                    printByte(255.byte);
                    printByte(null);
                    printMixed(255.byte);
                    printMixed("mixed");
                    printOptionals(1.5, false, 'x', 7, "optional");
                    printOptionals(null, null, null, null, null);
                }
                shared void runAll() {
                    runGeneral();
                    printScalars();
                    preserveSequenceOperations();
                    runIndexed();
                    runInclusiveSlices();
                    runPages();
                    runMatches();
                    runCountOverrides();
                    runFilters();
                    runFilterOverrides();
                    runMaps();
                    runMapOverrides();
                    runFolds();
                    runSameTypeMapAndFold();
                    runNonemptyMapAndFold();
                    runGenericFirstChoices();
                }
                Empty acquireEmpty() {
                    print(31);
                    return [];
                }
                class Words() satisfies Iterator<Object> {
                    variable Boolean done = false;
                    shared actual Object next() {
                        if (done) { return finished; }
                        done = true;
                        return "word";
                    }
                }
                class WordStream() satisfies {Object*} {
                    shared actual Iterator<Object> iterator() => Words();
                }
                void preserveSequenceOperations() {
                    print(empty.size);
                    print([].size);
                    Integer[] values = [];
                    print(values.size);
                    print(empty[0] else 9);
                    show(acquireEmpty());
                    value saved = acquireEmpty();
                    show(saved);
                    {Object*} emptyIterable = saved;
                    show(emptyIterable);
                    value named = empty;
                    show(named);
                    Iterator<Object> words = Words();
                    print(words.next());
                    show(WordStream());
                }
                """);
        var generalCompile = launchWithCache("--out", "general-app", "--entry", "demo::runAll", "--source-root", "sources",
                "--language-runtime", language.toString(), "--java-dependency", common.toString(),
                "--java-dependency", model.toString(), "sources/demo/module.ceylon", "sources/demo/run.ceylon",
                "sources/demo/iteration.ceylon", "sources/demo/indexing.ceylon", "sources/demo/print-scalars.ceylon");
        assertEquals(0, generalCompile.exit(), generalCompile.err());
        var generalJava = Files.readString(dir.resolve("general-app/src/" + program + ".java"));
        for (var type : List.of("Byte", "Float", "Boolean", "Integer", "Character", "String"))
            assertTrue(generalJava.contains("ceylon.language." + type + ".instance("), type);
        assertTrue(generalJava.contains("extends ceylon.language.impl.BaseIterable<ceylon.language.Integer, ceylon.language.Null>"));
        assertTrue(generalJava.contains("extends ceylon.language.impl.BaseIterator<ceylon.language.Integer>"));
        assertTrue(generalJava.contains("extends ceylon.language.impl.BaseIterator<java.lang.Object>"));
        assertEquals(9, generalJava.lines().filter(line -> line.contains("ceylon.language.empty_.get_()")).count());
        var generalClasses = dir.resolve("general-app/classes");
        var generalBytes = Files.readAllBytes(generalClasses.resolve(program + ".class"));
        assertSharedUpstreamLoops(generalBytes, program, 6L, 8L, 15L);
        var generalCalls = invocations(generalBytes);
        assertUpstreamIterableSlices(generalCalls, 2, 9);
        assertUpstreamIterablePredicate(generalClasses, "count", "J", "Integer", "longValue()J");
        assertUpstreamIterableFilter(generalClasses, "Integer", "longValue()J");
        assertUpstreamIterableMap(generalBytes, Map.of("Character", 5, "Integer", 1));
        assertUpstreamIterableFold(generalBytes, Map.of("Character", 4, "Integer", 3));
        var indexCalls = generalCalls.stream()
                .filter(call -> call.owner().asInternalName().equals("ceylon/language/Range")
                        && call.name().equalsString("getFromFirst"))
                .toList();
        assertEquals(2, indexCalls.size());
        for (var call : indexCalls) {
            assertEquals("ceylon/language/Range.getFromFirst(J)Lceylon/language/Enumerable;", memberKey(call));
            assertEquals(Opcode.INVOKEVIRTUAL, call.opcode());
        }
        var inclusiveSlices = generalCalls.stream()
                .filter(call -> call.owner().asInternalName().equals("ceylon/language/Range")
                        && call.name().equalsString("span"))
                .toList();
        assertEquals(2, inclusiveSlices.size());
        for (var call : inclusiveSlices) {
            assertEquals("ceylon/language/Range.span(Lceylon/language/Integer;Lceylon/language/Integer;)Lceylon/language/Sequential;",
                    memberKey(call));
            assertEquals(Opcode.INVOKEVIRTUAL, call.opcode());
        }
        var measures = generalCalls.stream()
                .filter(call -> call.owner().asInternalName().equals("ceylon/language/measure_")).toList();
        assertEquals(1, measures.size());
        assertEquals(Opcode.INVOKESTATIC, measures.getFirst().opcode());
        assertEquals("ceylon/language/measure_.measure(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;"
                + "Lceylon/language/Enumerable;J)Ljava/lang/Object;", memberKey(measures.getFirst()));
        assertBatchExit("", packFixture("general-app.jar", "general-app/classes"));
        var inventory = jarClassDigests(dir.resolve("general-app.jar"));
        assertEquals(directoryClassDigests(generalClasses), inventory);
        for (var privateOwner : List.of("$integerRange", "$integerMeasure", "$measureCursor"))
            assertFalse(inventory.containsKey(program + "$" + privateOwner + ".class"), privateOwner);
        var scalarSupport = Set.of("org/eclipse/ceylon/fenix/runtime/NumericValue.class",
                "org/eclipse/ceylon/fenix/runtime/ByteValue.class");
        assertTrue(inventory.keySet().stream().allMatch(name -> name.startsWith(program) || scalarSupport.contains(name)),
                inventory::toString);
        var generalClasspath = dir.resolve("general-app.jar") + File.pathSeparator + classPath;
        var general = process("java", List.of("-Dfile.encoding=UTF-8", "-Xlog:class+load=info:file=general-class-load.log",
                "-cp", generalClasspath, program.replace('/', '.')));
        assertEquals(0, general.exit(), general.err());
        assertEquals("1\n2\n3\na\nb\nc\n100\n101\n1\n7\n11\n2\n7\n11\n"
                + "255\n-0.0\ntrue\n42\né\ntext\n<null>\n255\n<null>\n255\nmixed\n"
                + "1.5\nfalse\nx\n7\noptional\n<null>\n<null>\n<null>\n<null>\n<null>\n"
                + "0\n0\n0\n9\n31\n31\nword\nword\n8\n-7\n-7\n5\n-7\n-7\n-8\n"
                + "9\n5\n1\n3\n8\n7\n6\n6\n7\n8\nready\n1\n21\n2\n21\ndone\n"
                + "3\n4\n5\n2\n0\n30\n42\n30\n42\n30\n9\n42\n"
                + "ready\n2\n3\n4\n14\n2\n3\n4\n14\ndone\n"
                + "override\n9\n40\n41\noverride\n9\n40\n41\n"
                + "ready\n1\nA\nagain\n1\nA\n2\nB\n3\nB\ndone\n"
                + "override\n90\noverride\n90\nchild\n91\noverride\n90\nchild\n91\n"
                + "1\n2\n3\n🙂\nZ\noverride\n9\n🙂\noverride\n9\n🙂\n"
                + "receiver\naccumulating\ninitial\n2\n🙂\n!\n_\n🙂\n123\n321\n294\n90\n6\n"
                + "4000000010\n128578\n4000000012\n128578\n", general.out());
        assertEquals("", general.err());
        var languageSource = language.toUri().toURL().toString();
        var generalLoads = Files.readString(dir.resolve("general-class-load.log"));
        for (var owner : List.of("span_", "Range", "Span", "Span$1anonymous_0_", "Integer", "measure_", "Measure", "empty_")) {
            assertTrue(generalLoads.lines().anyMatch(line -> line.endsWith("ceylon.language." + owner
                    + " source: " + languageSource)), owner);
        }
        assertObjectIterationDescriptors(generalClasspath, program.replace('/', '.'));
        assertUpstreamFormatterLibrary(language, common, model, classPath);
        var refusals = new ArrayList<Refusal>();
        refusals.add(new Refusal("shared void run() { value builder = StringBuilder(); value cursor = builder.iterator(); }",
                "StringBuilder requires the verified StringBuilder runtime"));
        for (var operation : List.of(".size", "[2..1]", "[0]", ".getFromFirst(0)", ".span(2, 1)", ".rest"))
            refusals.add(new Refusal("shared void run() { print(((9..5)[1..3])" + operation + "); }",
                    "Slicing requires a Sequential, Sequence or Empty receiver"));
        for (var condition : List.of("is [Integer+] part", "nonempty part"))
            refusals.add(new Refusal("shared void run() { print([].size); if (" + condition
                    + " = (9..5)[1..3]) { print(8); } else { print(0); } }",
                    "Slicing requires a Sequential, Sequence or Empty receiver"));
        assertGroupedApplicationRejections("upstream-outside-slots", refusals,
                "--language-runtime", language.toString(), "--java-dependency", common.toString(),
                "--java-dependency", model.toString());
    }

    @Test
    void upstreamIntegerRangeSurvivesReturnLocalAndParameter() throws Exception {
        var bootstrap = upstreamBootstrap();
        var language = bootstrap.resolve("ceylon.language-1.3.4-SNAPSHOT.jar");
        var common = bootstrap.resolve("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar");
        var model = bootstrap.resolve("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar");
        var sources = Files.createDirectories(dir.resolve("sources/demo"));
        for (var name : List.of("module.ceylon", "run.ceylon")) {
            try (var input = getClass().getResourceAsStream("/programs/upstream-range/floor-stop/demo/" + name)) {
                Files.copy(Objects.requireNonNull(input), sources.resolve(name));
            }
        }
        var compiled = launchWithCache("--out", "app", "--entry", "demo::run", "--source-root", "sources",
                "--language-runtime", language.toString(), "--java-dependency", common.toString(),
                "--java-dependency", model.toString(), "sources/demo/module.ceylon", "sources/demo/run.ceylon");
        assertEquals(0, compiled.exit(), compiled.err());
        assertEquals("", compiled.err());
        var program = "org/eclipse/ceylon/fenix/generated/Program";
        var emitted = Files.readString(dir.resolve("app/src/" + program + ".java"));
        assertTrue(emitted.contains("static ceylon.language.Range "));
        assertEquals(3, emitted.lines().filter(line -> line.contains("ceylon.language.Range ")).count());
        assertEquals(1, emitted.lines().filter(line -> line.contains("ceylon.language.span_.span(")).count());
        assertEquals(1, emitted.lines().filter(line -> line.contains(").span(")).count());
        assertEquals(1, emitted.lines().filter(line -> line.contains(".iterator()")).count());
        assertBatchExit("", packFixture("app.jar", "app/classes"));
        var artifact = dir.resolve("app.jar");
        assertEquals(Set.of(program + ".class"), jarClassDigests(artifact).keySet());
        var classPath = String.join(File.pathSeparator, artifact.toString(), language.toString(), common.toString(), model.toString());
        var executed = process("java", List.of("-cp", classPath, program.replace('/', '.')));
        assertEquals(0, executed.exit(), executed.err());
        assertEquals("8\n7\n6\n6\n7\n8\n", executed.out());
        assertEquals("", executed.err());

        Files.writeString(sources.resolve("mixed-range.ceylon"), """
                Integer privateFirst(Range<Integer> range) => range.first;
                Range<Integer> keepPrivate(Range<Integer> range) => range;
                Range<Integer> relayPrivate(Range<Integer> range) => keepPrivate(range);
                Range<Integer> keepUpstream(Range<Integer> range) => range;
                Range<Integer> route() => keepUpstream(9..5);
                Integer unusedEndpoint(Range<Integer> range) => range.first;
                Integer unusedPrivateRelay(Range<Integer> range) => privateFirst(keepPrivate(range));
                Range<Integer> unusedUpstreamRelay(Range<Integer> range) => keepUpstream(range);
                Range<Integer> selectRange(Range<Integer> range, Range<Integer> spare) => range;
                Range<Integer> unusedFirstArgument(Range<Integer> range) => selectRange(range, 9..5);
                Range<Integer> unusedSecondArgument(Range<Integer> range) => selectRange(9..5, range);
                Integer unusedRecursive(Range<Integer> range, Integer depth) {
                    if (depth == 0) { return range.first; }
                    return unusedRecursive(range, depth - 1);
                }
                Range<Integer> unusedRecursiveResult(Range<Integer> range, Integer depth) {
                    if (depth == 0) {
                        print(range.first);
                        return range;
                    }
                    return unusedRecursiveResult(range, depth - 1);
                }
                Integer unusedMutualLeft(Range<Integer> range, Integer depth) {
                    if (depth == 0) { return range.last; }
                    return unusedMutualRight(range, depth - 1);
                }
                Integer unusedMutualRight(Range<Integer> range, Integer depth) => unusedMutualLeft(range, depth);
                Range<Integer> unusedAlternative(Range<Integer> range, Boolean useRange) {
                    if (useRange) { return range; }
                    return 9..5;
                }
                Integer[] preserveItems(Integer[] items) => items;
                Integer[] unusedPrivateSlice(Range<Integer> range, Boolean useRange) {
                    if (useRange) {
                        print(range.first);
                        value middle = range[1..2];
                        return preserveItems(middle);
                    }
                    return preserveItems([]);
                }
                Range<Integer> nativeRecursive(Range<Integer> range, Integer depth) {
                    if (depth == 0) { return range; }
                    return nativeRecursive(range, depth - 1);
                }
                void mixed(Integer offset) {
                    value measured = 4:3;
                    if (is Range<Integer> range = measured) {
                        print(privateFirst(relayPrivate(range)));
                        print(keepPrivate(range).first);
                        print(keepPrivate(range)[offset] else -1);
                    }
                    value outbound = nativeRecursive(route(), 1);
                    for (floor in keepUpstream(outbound)[1..3]) {
                        print(floor);
                    }
                }
                shared void mixedRange() { mixed(1); }
                """);
        var mixed = launchWithCache("--out", "mixed", "--entry", "demo::mixedRange", "--source-root", "sources",
                "--language-runtime", language.toString(), "--java-dependency", common.toString(),
                "--java-dependency", model.toString(), "sources/demo/module.ceylon", "sources/demo/mixed-range.ceylon");
        assertEquals(0, mixed.exit(), mixed.err());
        assertEquals("", mixed.err());
        var mixedJava = Files.readString(dir.resolve("mixed/src/" + program + ".java"));
        assertTrue(mixedJava.contains("static $integerRange "));
        assertTrue(mixedJava.contains("static ceylon.language.Range "));
        var mixedClassPath = String.join(File.pathSeparator, dir.resolve("mixed/classes").toString(),
                language.toString(), common.toString(), model.toString());
        var mixedRun = process("java", List.of("-cp", mixedClassPath, program.replace('/', '.')));
        assertEquals(0, mixedRun.exit(), mixedRun.err());
        assertEquals("4\n4\n5\n8\n7\n6\n", mixedRun.out());
        assertEquals("", mixedRun.err());
    }

    @Test
    void upstreamStringTraversesDirectlyAndAsAnIterableArgument() throws Exception {
        var app = packageUpstreamApplication("upstream-string");
        var source = app.source();
        for (var slot : List.of(".iterator()", ".next()",
                "== ceylon.language.finished_.get_()")) {
            assertEquals(2, source.lines().filter(line -> line.contains(slot)).count(), slot);
        }
        assertEquals(2, source.lines().filter(line -> line.contains("ceylon.language.Iterable")
                && line.contains("ceylon.language.String.instance(")).count());
        assertFalse(source.contains(".storeArgs("), source);
        assertBatchExit("direct\nF\ne\nn\ni\nx\niterable\nF\ne\nn\ni\nx\n"
                        + "direct\niterable\ndirect\nA\n😀\nB\niterable\nA\n😀\nB\n",
                launchUpstreamApplication(app));
    }

    @Test
    void upstreamWordCounterUsesTheArgumentsOfEachPackagedLaunch() throws Exception {
        var app = packageUpstreamApplication("upstream-word-count");
        var source = app.source();
        assertTrue(source.contains("org.eclipse.ceylon.compiler.java.Util.storeArgs(args);"), source);
        assertTrue(source.contains("(ceylon.language.process_.get_()).getArguments()"), source);
        for (var slot : List.of(".iterator()", ".next()", "== ceylon.language.finished_.get_()")) {
            assertEquals(2, source.lines().filter(line -> line.contains(slot)).count(), slot);
        }
        assertBatchExit("0\n", launchUpstreamApplication(app));
        assertBatchExit("0\n", launchUpstreamApplication(app, ""));
        assertBatchExit("5\n", launchUpstreamApplication(app, "  one  two", "A😀B", "three\tfour"));
    }

    @Test
    void upstreamArgumentsKeepBoundariesAndOrderThroughCheckedHelpers() throws Exception {
        var fixture = prepareUpstreamApplication("upstream-word-count/argument-boundaries");
        var compiled = command(fixture.compileArguments());
        assertEquals(0, compiled.exit(), compiled.err());
        assertEquals("", compiled.err());
        var source = Files.readString(dir.resolve("app/src/" + UPSTREAM_PROGRAM + ".java"));
        var classes = dir.resolve("app/classes");
        var app = new UpstreamApplication(source, classes + File.pathSeparator + fixture.runtimeClassPath(),
                UPSTREAM_PROGRAM.replace('/', '.'));
        assertBatchExit("0\n[up]\n[down]\nup\n", launchUpstreamApplication(app));
        assertBatchExit("0\n[up]\n[down]\nup\n[]\n[  alpha  beta]\n[😀]\n[c\td]\n",
                launchUpstreamApplication(app, "", "  alpha  beta", "😀", "c\td"));
    }

    @Test
    void linkedArraySequenceSlicesPreserveNativeIntegerPulls() throws Exception {
        fixture("""
                void read(Integer[] values) {
                    print(values.size);
                    for (n in values) { print(n); }
                }
                shared void run() {
                    Integer[] saved = {9,4,7,2}.sequence();
                    read(saved);
                    read(saved.span(9223372036854775807,-9223372036854775808));
                    read(saved[-2:4]);
                    value head = {29}.sequence().measure(-1,2);
                    print(head[0] else -1);
                    print(head[1] else -1);
                    print(head.first else -1);
                    print(head.last else -1);
                    print(head.getFromFirst(0) else -1);
                    print(head.get(0) else -1);
                }
                """);
        var language = upstreamLanguageJar();
        var compiled = command(withUpstreamRuntime(language, "--out", "slices", "--entry", "run", "test.ceylon"));
        assertEquals(0, compiled.exit(), compiled.err());
        assertEquals("", compiled.err());
        var runtime = upstreamRuntimePaths(language);
        var manifest = Files.writeString(dir.resolve("slices.mf"), "Manifest-Version: 1.0\nMain-Class: "
                + UPSTREAM_PROGRAM.replace('/', '.') + "\nClass-Path: " + String.join(" ",
                        runtime.stream().map(path -> path.toUri().toASCIIString()).toList()) + "\n\n");
        assertBatchExit("", packFixture("slices.jar", "slices/classes", "--manifest", manifest.toString()));
        var inventory = jarClassDigests(dir.resolve("slices.jar"));
        assertFalse(inventory.containsKey("org/eclipse/ceylon/compiler/java/Util.class"), inventory::toString);
        assertFalse(inventory.containsKey("ceylon/language/Integer.class"), inventory::toString);
        assertBatchExit("4\n9\n4\n7\n2\n4\n2\n7\n4\n9\n2\n9\n4\n29\n-1\n29\n29\n29\n29\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-jar", "slices.jar")));
    }

    @Test
    void upstreamArrayOrderingUsesAuthenticatedComparisonCases() throws Exception {
        fixture("""
                Comparison verdict(Integer left, Integer right) => left <=> right;
                shared void run() {
                    print(verdict(1,2) === smaller);
                    value ordered = {3,1,2}.sequence().sort(verdict);
                    for (n in ordered) { print(n); }
                    value vacant = Array<Integer>({ for (n in {1}) if (n>9) n });
                    print(vacant.sort((Integer x,Integer y) {
                        print("unexpected");
                        return x <=> y;
                    }).empty);
                }
                """);
        var language = upstreamLanguageJar();
        var compiled = command(withUpstreamRuntime(language, "--out", "ordering", "--entry", "run", "test.ceylon"));
        assertEquals(0, compiled.exit(), compiled.err());
        assertEquals("", compiled.err());
        var classes = dir.resolve("ordering/classes");
        var calls = invocations(Files.readAllBytes(classes.resolve(UPSTREAM_PROGRAM + ".class")));
        assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKESTATIC
                && memberKey(call).equals("ceylon/language/Integer.compare(JJ)Lceylon/language/Comparison;")));
        var runtime = upstreamRuntimePaths(language);
        var manifest = Files.writeString(dir.resolve("ordering.mf"), "Manifest-Version: 1.0\nMain-Class: "
                + UPSTREAM_PROGRAM.replace('/', '.') + "\nClass-Path: " + String.join(" ",
                        runtime.stream().map(path -> path.toUri().toASCIIString()).toList()) + "\n\n");
        assertBatchExit("", packFixture("ordering.jar", "ordering/classes", "--manifest", manifest.toString()));
        var inventory = jarClassDigests(dir.resolve("ordering.jar"));
        assertFalse(inventory.containsKey("ceylon/language/Integer.class"), inventory::toString);
        assertFalse(inventory.containsKey("ceylon/language/Comparison.class"), inventory::toString);
        assertFalse(inventory.containsKey("ceylon/language/smaller_.class"), inventory::toString);
        assertBatchExit("true\n1\n2\n3\ntrue\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-jar", "ordering.jar")));
    }

    @Test
    void publicStringSequenceLiteralsKeepRuntimeCarrierAndEvaluationOrder() throws Exception {
        var fixture = prepareUpstreamApplication("upstream-word-count/argument-boundaries");
        Files.writeString(dir.resolve("sources/demo/run.ceylon"), """
                String marked(String stage, String text) { print(stage); return text; }
                Integer index(Integer position) { print("index"); return position; }
                String[] receiver(String[] text, String stage) { print(stage); return text; }
                String[] blank() => [];
                String[] arguments() => process.arguments;
                String[] relay(String[] text) => text;
                String[] build(String text) => [marked("first", ""), marked("second", text)];
                String[] block(String text) { return [text]; }
                void show(String[] text, Integer position) {
                    print("[" + (receiver(text, "receiver")[index(position)] else "missing") + "]");
                }
                shared void run() {
                    String[] listed = [marked("local", "plain")];
                    show(listed, 0);
                    String[] returned = build("😀");
                    show(returned, 0);
                    show(returned, 1);
                    show { position = index(-1); text = [marked("named", "unused")]; };
                    show(block("return"), 0);
                    show(relay(arguments()), 1);
                    value privateTuple = ["private", "other"];
                    print(privateTuple[0]);
                }
                """);
        var compiled = command(fixture.compileArguments());
        assertEquals(0, compiled.exit(), compiled.err());
        assertEquals("", compiled.err());
        var classes = dir.resolve("app/classes");
        var calls = invocations(Files.readAllBytes(classes.resolve(UPSTREAM_PROGRAM + ".class")));
        assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKESTATIC
                && memberKey(call).equals("ceylon/language/empty_.get_()Lceylon/language/empty_;")));
        assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKESTATIC
                && memberKey(call).equals("ceylon/language/Tuple.instance("
                        + "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;[Ljava/lang/Object;)"
                        + "Lceylon/language/Tuple;")));
        assertEquals(1, calls.stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                && memberKey(call).equals("ceylon/language/List.getFromFirst(J)Ljava/lang/Object;")).count());
        assertTrue(Files.exists(classes.resolve(UPSTREAM_PROGRAM + "$$fixedTuple.class")));

        assertBatchExit("", packFixture("public-string-sequences.jar", classes.toString()));
        var artifact = dir.resolve("public-string-sequences.jar");
        var owners = jarClassDigests(artifact).keySet();
        for (var owner : List.of("List", "Tuple", "empty_"))
            assertFalse(owners.contains("ceylon/language/" + owner + ".class"));
        var classPath = artifact + File.pathSeparator + fixture.runtimeClassPath();
        Files.writeString(dir.resolve("PublicSequenceObserver.java"), """
                import ceylon.language.Sequential;
                import ceylon.language.empty_;
                import ceylon.language.process_;
                import org.eclipse.ceylon.fenix.generated.Program;
                public class PublicSequenceObserver {
                    public static void main(java.lang.String[] args) throws Exception {
                        Program.main(args);
                        var processArgumentsClass = process_.get_().getArguments().getClass();
                        boolean canonicalEmpty = false;
                        Object suppliedArguments = null;
                        java.lang.reflect.Method relay = null;
                        for (var method : Program.class.getDeclaredMethods()) {
                            if (method.getReturnType() != Sequential.class) continue;
                            if (method.getParameterCount() == 0) {
                                method.setAccessible(true);
                                var result = method.invoke(null);
                                canonicalEmpty |= result == empty_.get_();
                                if (result.getClass() == processArgumentsClass) suppliedArguments = result;
                            } else if (method.getParameterCount() == 1
                                    && method.getParameterTypes()[0] == Sequential.class) {
                                if (relay != null) throw new AssertionError("Expected one sequence relay");
                                method.setAccessible(true);
                                relay = method;
                            }
                        }
                        if (!canonicalEmpty || suppliedArguments == null || relay == null
                                || relay.invoke(null, suppliedArguments) != suppliedArguments) throw new AssertionError();
                    }
                }
                """);
        assertBatchExit("", compileObserver(classPath, "PublicSequenceObserver.java"));
        assertBatchExit("local\nreceiver\nindex\n[plain]\nfirst\nsecond\nreceiver\nindex\n[]\n"
                        + "receiver\nindex\n[😀]\nindex\nnamed\nreceiver\nindex\n[missing]\n"
                        + "receiver\nindex\n[return]\nreceiver\nindex\n[actual]\nprivate\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        "observer" + File.pathSeparator + classPath, "PublicSequenceObserver", "ignored", "actual")));
    }

    @Test
    void publicAndPrivateTupleStreamsKeepTheirCarriers() throws Exception {
        var fixture = prepareUpstreamApplication("upstream-word-count/argument-boundaries");
        Files.writeString(dir.resolve("sources/demo/run.ceylon"), """
                shared void run() {
                    String[] arguments = process.arguments;
                    value words = arguments.paired;
                    value cursor = words.iterator();
                    value pulled = cursor.next();
                    if (!is Finished pulled) { print(pulled[1]); }
                    for (word in words) {
                        let ([first,second] = word);
                        print("[" + first + "][" + second + "]");
                    } else { print("arguments exhausted"); }
                    {Integer?*} numbers = {1,null,3};
                    for ([head,tip] in numbers.paired) {
                        print(head else -1);
                        print(tip else -2);
                    }
                }
                """);
        var compiled = command(fixture.compileArguments());
        assertEquals(0, compiled.exit(), compiled.err());
        assertEquals("", compiled.err());
        var classes = dir.resolve("app/classes");
        var calls = invocations(Files.readAllBytes(classes.resolve(UPSTREAM_PROGRAM + ".class")));
        assertEquals(1, calls.stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                && memberKey(call).equals("ceylon/language/Iterable.getPaired()Lceylon/language/Iterable;")).count());
        assertEquals(3, calls.stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                && memberKey(call).equals("ceylon/language/List.getFromFirst(J)Ljava/lang/Object;")).count());
        var mappings = Files.readString(dir.resolve("app/source-map.tsv"));
        assertTrue(mappings.contains("/Iterable.ceylon\t1313\t"), mappings);
        assertBatchExit("", packFixture("public-and-private-tuples.jar", classes.toString()));
        var jar = dir.resolve("public-and-private-tuples.jar");
        assertFalse(jarClassDigests(jar).containsKey("ceylon/language/Iterable.class"));
        var main = UPSTREAM_PROGRAM.replace('/', '.');
        var classPath = classes + File.pathSeparator + fixture.runtimeClassPath();
        var jarPath = jar + File.pathSeparator + fixture.runtimeClassPath();
        assertBatchExit("arguments exhausted\n1\n-2\n-1\n3\n",
                process("java", List.of("--limit-modules", "java.base,java.logging", "-Xverify:all", "-cp", classPath, main)));
        assertBatchExit("é\n[][é]\n[é][😀]\narguments exhausted\n1\n-2\n-1\n3\n",
                process("java", List.of("--limit-modules", "java.base,java.logging", "-Xverify:all", "-cp", jarPath, main, "", "é", "😀")));
    }

    @Test
    void upstreamCharacterExcerptSlicesEachArgumentByCodePoint() throws Exception {
        var app = packageUpstreamApplication("upstream-character-excerpt");
        var main = Files.readAllBytes(dir.resolve("stock-classes/" + UPSTREAM_PROGRAM + ".class"));
        assertUpstreamIterableSlices(invocations(main), 1, 1);
        assertBatchExit("", launchUpstreamApplication(app));
        assertBatchExit("", launchUpstreamApplication(app, ""));
        assertBatchExit("🙂\nB\ny\n", launchUpstreamApplication(app, "A🙂BC", "", "xy"));
    }

    @Test
    void upstreamCharacterCountUsesTheCheckedPredicateForEachArgument() throws Exception {
        var app = packageUpstreamApplication("upstream-character-count");
        assertUpstreamIterablePredicate(dir.resolve("stock-classes"), "count", "J", "Character", "intValue()I");
        assertBatchExit("", launchUpstreamApplication(app));
        assertBatchExit("0\n", launchUpstreamApplication(app, ""));
        assertBatchExit("3\n0\n2\n0\n", launchUpstreamApplication(app, "A🙂 B", "", "x\ty", "  "));
    }

    @Test
    void upstreamCharacterFilterDisplaysOnlyVisibleCodePoints() throws Exception {
        var app = packageUpstreamApplication("upstream-character-filter");
        assertUpstreamIterableFilter(dir.resolve("stock-classes"), "Character", "intValue()I");
        assertBatchExit("", launchUpstreamApplication(app));
        assertBatchExit("", launchUpstreamApplication(app, "", "  "));
        assertBatchExit("A\n🙂\nB\nx\ny\n", launchUpstreamApplication(app, "A🙂 B", "", "x\ty", "  "));
    }

    @Test
    void upstreamCharacterMapDisplaysArgumentCodePoints() throws Exception {
        var app = packageUpstreamApplication("upstream-character-map");
        var program = Files.readAllBytes(dir.resolve("stock-classes/" + UPSTREAM_PROGRAM + ".class"));
        assertUpstreamIterableMap(program, Map.of("Integer", 1));
        assertBatchExit("", launchUpstreamApplication(app));
        assertBatchExit("", launchUpstreamApplication(app, ""));
        assertBatchExit("65\n128578\n120\n9\n121\n", launchUpstreamApplication(app, "A🙂", "", "x\ty"));
    }

    @Test
    void upstreamCharacterFoldChecksumsCommandLineArguments() throws Exception {
        var app = packageUpstreamApplication("upstream-character-fold");
        var program = Files.readAllBytes(dir.resolve("stock-classes/" + UPSTREAM_PROGRAM + ".class"));
        assertUpstreamIterableFold(program, Map.of("Integer", 1));
        assertBatchExit("", launchUpstreamApplication(app));
        assertBatchExit("1\n", launchUpstreamApplication(app, ""));
        assertBatchExit("3042\n3072\n128609\n1\n", launchUpstreamApplication(app, "AB", "BA", "🙂", ""));
    }

    @Test
    void upstreamMapAndFoldCountUtf8BytesForEachArgument() throws Exception {
        var app = packageUpstreamApplication("upstream-utf8-byte-length");
        var program = Files.readAllBytes(dir.resolve("stock-classes/" + UPSTREAM_PROGRAM + ".class"));
        assertUpstreamIterableMap(program, Map.of("Integer", 2));
        assertUpstreamIterableFold(program, Map.of("Integer", 1));
        assertBatchExit("", launchUpstreamApplication(app));
        assertBatchExit("0\n1\n2\n3\n4\n10\n", launchUpstreamApplication(app, "", "A", "é", "€", "🙂", "Aé€🙂"));
    }

    @Test
    void upstreamNonemptyMapKeepsFirstAndFoldAcrossTypedHelpers() throws Exception {
        var app = packageUpstreamApplication("upstream-nonempty-map-fold", true);
        var program = Files.readAllBytes(dir.resolve("stock-classes/" + UPSTREAM_PROGRAM + ".class"));
        assertUpstreamIterableMap(program, Map.of("Integer", 2));
        assertUpstreamIterableFold(program, Map.of("Integer", 1));
        assertReifiedIterableCalls(program, "scan", "Ljava/lang/Object;Lceylon/language/Callable;",
                "Lceylon/language/Iterable;", Map.of("Integer", 1));
        var first = "ceylon/language/Iterable.getFirst()Ljava/lang/Object;";
        assertEquals(1, invocations(program).stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                && memberKey(call).equals(first)).count(), first);
        assertFalse(Files.exists(dir.resolve("stock-classes/" + UPSTREAM_PROGRAM + "$$sequential.class")),
                "The empty override should return upstream Empty without emitting a private sequence runtime");
        assertBatchExit("4\n29\n16\n29\n9\n9\n10\n10\n11\n13\n16\n25\n", launchUpstreamApplication(app));

        var bootstrap = upstreamBootstrap();
        assertGroupedApplicationRejections("upstream-possibly-empty-map", List.of(new Refusal(
                "shared void run() { {Integer*} items = []; {Integer+} mapped = items.map((Integer n) => n * n); }",
                "specified expression must be assignable")), "--language-runtime",
                bootstrap.resolve("ceylon.language-1.3.4-SNAPSHOT.jar").toString(), "--java-dependency",
                bootstrap.resolve("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar").toString(), "--java-dependency",
                bootstrap.resolve("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar").toString());
    }

    @Test
    void upstreamRuntimePreservesPrivateListedEntryMap() throws Exception {
        var app = packageUpstreamApplication("upstream-listed-entry-map");
        assertBatchExit("one\ntwo\n", launchUpstreamApplication(app));
    }

    @Test
    void upstreamNonemptyFirstUsesOneGenericBodyForIntegerAndCharacter() throws Exception {
        var app = packageUpstreamApplication("upstream-generic-first");
        var program = Files.readAllBytes(dir.resolve("stock-classes/" + UPSTREAM_PROGRAM + ".class"));
        var first = "ceylon/language/Iterable.getFirst()Ljava/lang/Object;";
        var methods = ClassFile.of().parse(program).methods();
        var readers = methods.stream().filter(method -> method.code().stream()
                .flatMap(body -> body.elementStream()).filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast)
                .anyMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE && memberKey(call).equals(first))).toList();
        assertEquals(1, readers.size(), first);
        var beginning = readers.getFirst();
        var signature = "(Lceylon/language/Iterable;)Ljava/lang/Object;";
        assertEquals(signature, beginning.methodType().stringValue());
        var entry = UPSTREAM_PROGRAM + "." + beginning.methodName().stringValue() + signature;
        var calls = invocations(program);
        assertEquals(1, calls.stream().filter(call -> memberKey(call).equals(first)).count(), first);
        assertEquals(2, calls.stream().filter(call -> call.opcode() == Opcode.INVOKESTATIC
                && memberKey(call).equals(entry)).count(), entry);
        assertBatchExit("4000000002\n🙂\n128578\n", launchUpstreamApplication(app));

        var bootstrap = upstreamBootstrap();
        var runtime = new String[]{"--language-runtime",
                bootstrap.resolve("ceylon.language-1.3.4-SNAPSHOT.jar").toString(), "--java-dependency",
                bootstrap.resolve("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar").toString(), "--java-dependency",
                bootstrap.resolve("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar").toString()};
        assertGroupedApplicationRejections("upstream-possibly-empty-first", List.of(new Refusal(
                "Element beginning<Element>({Element+} items) => items.first; "
                        + "Element relay<Element>({Element*} items) => beginning(items); shared void run() {}",
                "argument must be assignable")), runtime);
        assertGroupedApplicationRejections("upstream-generic-first-outside-carriers", List.of(
                new Refusal("Element beginning<Element>({Element+} items) => items.first; "
                        + "String outside({String+} items) => beginning(items); shared void run() {}",
                        "Generic nonempty Iterable helpers require Character or Integer elements"),
                new Refusal("{Element+} mapped<Element>({Element+} items) => items.map((Element item) => item);",
                        "Upstream Iterable.map requires a checked Character or Integer iterable"),
                new Refusal("Element folded<Element>({Element+} items, Element seed) "
                        + "=> items.fold(seed, (Element partial, Element item) => item);",
                        "Upstream Iterable.fold requires a checked Character or Integer iterable")), runtime);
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
        var app = packageUpstreamApplication("upstream-ballot-tally");
        assertFrequencyMapCalls(app, "String");
        assertFrequencyOutput(app, List.of());
        assertFrequencyOutput(app, List.of("blue=1", "red=2"), "red", "blue", "red");
        assertFrequencyOutput(app, List.of("=2", "two words=2", "🙂=1"), "two words", "", "two words", "🙂", "");
    }

    @Test
    void upstreamBallotLookupReportsSelectedCountsFromOnePackagedApplication() throws Exception {
        var app = packageUpstreamApplication("upstream-ballot-lookup");
        var main = Files.readAllBytes(dir.resolve("stock-classes/" + UPSTREAM_PROGRAM + ".class"));
        assertTrue(invocations(main).stream().anyMatch(call -> call.owner().asInternalName().equals("ceylon/language/Iterable")
                && call.name().equalsString("frequencies")));
        assertUpstreamMapLookups(main, 1);
        assertBatchExit("0\n0\n", launchUpstreamApplication(app));
        assertBatchExit("2\n1\n", launchUpstreamApplication(app, "yes", "no", "yes", "undecided"));
        assertBatchExit("1\n0\n", launchUpstreamApplication(app, "yes", "", "🙂"));
    }

    private static void assertUpstreamMapLookups(byte[] main, long expected) {
        assertEquals(expected, invocations(main).stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                && memberKey(call).equals("ceylon/language/Map.get(Ljava/lang/Object;)Ljava/lang/Object;")).count());
    }

    @Test
    void upstreamCharacterHistogramCountsCodePointsInEachArgument() throws Exception {
        var app = packageUpstreamApplication("upstream-character-histogram");
        assertFrequencyMapCalls(app, "Character");
        assertFrequencyOutput(app, List.of());
        assertFrequencyOutput(app, List.of(), "");
        assertFrequencyOutput(app, List.of("A=2", "🙂=2"), "A🙂A🙂", "");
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
        var fixture = prepareUpstreamApplication("upstream-ballot-tally");
        var run = dir.resolve("sources/demo/run.ceylon");
        var source = Files.readString(run);
        Files.writeString(run, source.substring(0, source.indexOf("shared void run()")) + """
                shared void run() {
                    report(tally([]));
                    value counts = tally(["literal", "literal"]);
                    report(counts);
                    print(counts.get("literal") else 0);
                    print(counts.get("absent") else 0);
                    print({"a", "a"}.frequencies().get("a") else 0);
                    report(process.arguments.frequencies());
                }
                """);
        var compiled = command(fixture.compileArguments());
        assertEquals(0, compiled.exit(), compiled.err());
        assertEquals("", compiled.err());
        var calls = invocations(Files.readAllBytes(dir.resolve("app/classes/" + UPSTREAM_PROGRAM + ".class")));
        assertEquals(3L, calls.stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                && call.owner().asInternalName().equals("ceylon/language/Iterable")
                && call.name().equalsString("frequencies")).count());
        var app = new UpstreamApplication("", dir.resolve("app/classes") + File.pathSeparator + fixture.runtimeClassPath(),
                UPSTREAM_PROGRAM.replace('/', '.'));
        assertFrequencyOutput(app, List.of("0", "2", "2", "=1", "literal=2", "two words=1"), "", "two words");
    }

    @Test
    void upstreamTraversalAndPrivatePositionQueriesPreserveScalarResults() throws Exception {
        var fixture = prepareUpstreamApplication("upstream-ballot-tally");
        Files.writeString(dir.resolve("sources/demo/run.ceylon"), """
                Boolean truth(Boolean input) => input;

                shared void run() {
                    String[] labels = process.arguments;
                    print(labels.size);
                    for (label in labels) { print(label); }

                    Integer?[] numbers = {4, null, 9}.sequence();
                    print(numbers.defines(1));
                    value number = numbers.getFromLast;
                    print(number(0) else -1);
                    print(number(1) else -2);
                    print(numbers.getFromLast(9) else -3);

                    String?[] words = {"a", null, "b"}.sequence();
                    value word = words.getFromLast;
                    print(word(0) else "missing");
                    print(words.getFromLast(1) else "null");

                    Boolean?[] flags = {true, null, false}.sequence();
                    if (exists flag = flags.getFromLast(0)) { print(flag); }
                    if (exists flag = flags.getFromLast(1)) { print(flag); }

                    value mixed = {"a", null, truth(false)}.sequence();
                    value item = mixed.getFromLast;
                    if (is Boolean flag = item(0)) { print(flag); }
                    if (is String text = item(2)) { print(text); }
                    if (exists missing = item(1)) { print("present union"); }
                    else { print("null union"); }
                }
                """);
        var compiled = command(fixture.compileArguments());
        assertEquals(0, compiled.exit(), compiled.err());
        var artifact = dir.resolve("positions.jar");
        var program = UPSTREAM_PROGRAM.replace('/', '.');
        var packed = process("jar", List.of("--create", "--file", artifact.toString(), "-C", "app/classes", "."));
        assertEquals(0, packed.exit(), packed.err());
        var run = process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                artifact + File.pathSeparator + fixture.runtimeClassPath(), program, "label"));
        assertEquals(0, run.exit(), run.err());
        assertEquals("1\nlabel\ntrue\n9\n-2\n-3\nb\nnull\nfalse\nfalse\na\nnull union\n", run.out());
        assertEquals("", run.err());
    }

    @Test
    void upstreamIteratorBoundaryKeepsLocalObjectInstancesPrivate() throws Exception {
        var fixture = prepareUpstreamApplication("upstream-ballot-tally");
        Files.writeString(dir.resolve("sources/demo/run.ceylon"), """
                {Integer*} build(Integer seed) {
                    object source satisfies {Integer*} {
                        shared actual Iterator<Integer> iterator() => object satisfies Iterator<Integer> {
                            variable Integer item = seed;
                            shared actual Integer|Finished next() {
                                if (item > seed + 1) { return finished; }
                                value result = item;
                                item = item + 1;
                                return result;
                            }
                        };
                    }
                    return source;
                }
                shared void run() {
                    value values = build(20);
                    value first = values.iterator();
                    value second = values.iterator();
                    if (!is Finished a = first.next()) { print(a); }
                    if (!is Finished b = first.next()) { print(b); }
                    if (!is Finished c = second.next()) { print(c); }
                    print(first.next() is Finished);
                }
                """);
        var compiled = command(fixture.compileArguments());
        assertEquals(0, compiled.exit(), compiled.err());
        var program = UPSTREAM_PROGRAM.replace('/', '.');
        var artifact = dir.resolve("cursors.jar");
        var packaged = process("jar", List.of("--create", "--file", artifact.toString(), "-C", "app/classes", "."));
        assertEquals(0, packaged.exit(), packaged.err());
        var run = process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                artifact + File.pathSeparator + fixture.runtimeClassPath(), program));
        assertEquals(0, run.exit(), run.err());
        assertEquals("20\n21\n20\ntrue\n", run.out());
        assertEquals("", run.err());
    }

    @Test
    void upstreamIntegerFrequencyEntriesKeepTheirTypesThroughHelpers() throws Exception {
        var fixture = prepareUpstreamApplication("upstream-character-histogram");
        Files.writeString(dir.resolve("sources/demo/run.ceylon"), """
                Map<Integer,Integer> frequencies({Integer*} numbers) => numbers.frequencies();

                void report(Map<Integer,Integer> counts) {
                    for (row in counts) {
                        print(row.key * 10 + row.item);
                    }
                }

                Integer? lookup(Map<Integer,Integer> counts, Object key) => counts.get(key);

                shared void run() {
                    report(frequencies(3..5));
                    value counts = (3..5).frequencies();
                    print((lookup(counts, 4) else -11) + 10);
                    print(lookup(counts, 6) else -1);
                    print(lookup(counts, "4") else -1);
                    print(counts[4] else -1);
                    print(counts[6] else -1);
                }
                """);
        var compiled = command(fixture.compileArguments());
        assertEquals(0, compiled.exit(), compiled.err());
        assertEquals("", compiled.err());
        var app = new UpstreamApplication("", dir.resolve("app/classes") + File.pathSeparator + fixture.runtimeClassPath(),
                UPSTREAM_PROGRAM.replace('/', '.'));
        assertUpstreamMapLookups(Files.readAllBytes(dir.resolve("app/classes/" + UPSTREAM_PROGRAM + ".class")), 3);
        var run = launchUpstreamApplication(app);
        assertEquals(0, run.exit(), run.err());
        assertEquals("", run.err());
        var lines = run.out().lines().toList();
        assertEquals(List.of("31", "41", "51"), lines.subList(0, 3).stream().sorted().toList());
        assertEquals(List.of("11", "-1", "-1", "1", "-1"), lines.subList(3, lines.size()));
    }

    @Test
    void upstreamCharacterFrequencyLookupsRunFallbackOnlyOnMiss() throws Exception {
        var fixture = prepareUpstreamApplication("upstream-character-histogram");
        Files.writeString(dir.resolve("sources/demo/run.ceylon"), """
                Integer fallback(String site) {
                    print(site);
                    return 0;
                }

                shared void run() {
                    value counts = "A🙂🙂".frequencies();
                    print(counts.get('🙂') else fallback("get hit"));
                    print(counts['A'] else fallback("index hit"));
                    print(counts.get('B') else fallback("get miss"));
                    print(counts['B'] else fallback("index miss"));
                }
                """);
        var compiled = command(fixture.compileArguments());
        assertEquals(0, compiled.exit(), compiled.err());
        assertEquals("", compiled.err());
        var classes = dir.resolve("app/classes");
        assertUpstreamMapLookups(Files.readAllBytes(classes.resolve(UPSTREAM_PROGRAM + ".class")), 4);
        var app = new UpstreamApplication("", classes + File.pathSeparator + fixture.runtimeClassPath(),
                UPSTREAM_PROGRAM.replace('/', '.'));
        assertBatchExit("2\n1\nget miss\n0\nindex miss\n0\n", launchUpstreamApplication(app));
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

    private static List<String> upstreamRuntimeOptions(Path language) {
        var runtime = upstreamRuntimePaths(language);
        return List.of("--language-runtime", runtime.getFirst().toString(),
                "--java-dependency", runtime.get(1).toString(), "--java-dependency", runtime.getLast().toString());
    }

    private static String[] withUpstreamRuntime(Path language, String... compileArgs) {
        var arguments = new ArrayList<>(upstreamRuntimeOptions(language));
        arguments.addAll(List.of(compileArgs));
        return arguments.toArray(String[]::new);
    }

    private static Path upstreamLanguageJar() throws IOException {
        return upstreamBootstrap().resolve("ceylon.language-1.3.4-SNAPSHOT.jar");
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
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        "observer" + File.pathSeparator + observerPath, "FormatterUpstreamObserver",
                        language.toString(), artifact.toString())));
    }

    private void assertUpstreamCharacterSpanLoaded(String log) throws IOException {
        var source = upstreamBootstrap().resolve("ceylon.language-1.3.4-SNAPSHOT.jar").toUri().toURL().toString();
        var loaded = Files.readString(dir.resolve(log));
        for (var owner : List.of("span_", "Span", "Span$1anonymous_0_")) {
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
        var failed = process("java", List.of("--limit-modules", "java.base", "-cp", classpath,
                "org.eclipse.ceylon.fenix.generated.Program"));
        assertNotEquals(0, failed.exit, failed.err);
        assertEquals("iterator\npull\n", failed.out);
        assertTrue(failed.err.startsWith("Exception in thread \"main\" ceylon.language.AssertionError \"" + message + "\""), failed.err);
    }
    @Test void invokesOriginalExtremaWithSeparateJavaConsumer() throws Exception {
        var output = dir.resolve("ordering.jar");
        copyRuntimeFixture(output);
        Files.writeString(dir.resolve("ExtremaConsumer.java"), """
                import ceylon.language.Comparable;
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
                    static class Rank implements Comparable {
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
                        public Comparison compare(Object other) {
                            events.add(name + ".compare");
                            require(other == argument && argument != null, "comparison operand identity");
                            if (comparisonFailure != null) throw comparisonFailure;
                            return result;
                        }
                    }

                    static final class OverrideRank extends Rank {
                        boolean directChoice;
                        OverrideRank(List<String> events) { super(events, "y"); }
                        public boolean smallerThan(Object other) {
                            events.add("y.smallerThan");
                            return directChoice || !super.smallerThan(other);
                        }
                        public boolean largerThan(Object other) {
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
                        check("smallest", smallest_::smallest, smaller_.get_(), larger_.get_(), "y.smallerThan");
                        check("largest", largest_::largest, larger_.get_(), smaller_.get_(), "y.largerThan");
                    }
                }
                """);
        Files.createDirectory(dir.resolve("empty"));
        var compiled = process("javac", List.of("--release", "25", "-proc:none", "-implicit:none", "-cp",
                output.toString(), "--source-path", "empty", "--module-path", "empty", "-d", "consumer", "ExtremaConsumer.java"));
        assertBatchExit("", compiled);
        var run = process("java", List.of("--limit-modules", "java.base", "-cp",
                "consumer" + File.pathSeparator + output, "ExtremaConsumer"));
        assertBatchExit("smallest\nlargest\n", run);
    }

    @Test void linksStandaloneLanguageSliceAcrossProcessesAndApplicationLoaders() throws Exception {
        var runtime = dir.resolve("language.jar");
        copyRuntimeFixture(runtime);
        try (var input = getClass().getResourceAsStream("/programs/language-slice/run.ceylon")) {
            fixture(new String(input.readAllBytes(), StandardCharsets.UTF_8));
        }
        var compiled = launchWithCache("--out", "linked", "--entry", "run", "--language-runtime", "language.jar", "test.ceylon");
        assertEquals(0, compiled.exit, compiled.err);
        assertEquals("", compiled.err);
        var linked = dir.resolve("linked");
        var java = Files.readString(linked.resolve("src/org/eclipse/ceylon/fenix/generated/Program.java"));
        assertTrue(java.contains("ceylon.language.className_.className("), java);
        assertTrue(java.contains("== ceylon.language.finished_.get_()"), java);
        assertTrue(java.contains("default: return ceylon.language.finished_.get_()"), java);
        assertTrue(java.contains(".getString()"), java);
        assertFalse(java.contains(".$instance()"), java);
        assertTrue(java.contains("ceylon.language.Integer.getSuccessor("), java);
        assertTrue(Files.isRegularFile(linked.resolve("classes/ceylon/language/Integer.class")));
        assertFalse(Files.exists(linked.resolve("language-runtime.jar")));

        var expected = """
                ceylon.language.finished_
                ceylon.language.null_
                finished
                local function
                null data
                tail
                true
                evaluated
                ceylon.language.finished_
                finished
                true
                true
                null data
                tail
                2
                """;
        var entry = "org.eclipse.ceylon.fenix.generated.Program";
        var packed = packFixture("linked.jar", "linked/classes");
        assertEquals(0, packed.exit, packed.err);
        try (var jar = new JarFile(dir.resolve("linked.jar").toFile());
             var library = new JarFile(runtime.toFile())) {
            for (var owner : library.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                assertFalse(Files.exists(linked.resolve("classes").resolve(owner.getName())), owner.getName());
                assertNull(jar.getJarEntry(owner.getName()), owner.getName());
            }
        }
        for (var application : List.of("linked/classes", "linked.jar")) {
            var run = process("java", List.of("--limit-modules", "java.base", "-cp",
                    application + File.pathSeparator + "language.jar", entry));
            assertEquals(0, run.exit, run.err);
            assertEquals("", run.err);
            assertEquals(expected, run.out);
        }

        var repacked = dir.resolve("repacked.jar");
        rewriteRuntime(runtime, repacked, null, null);
        assertFalse(Arrays.equals(Files.readAllBytes(runtime), Files.readAllBytes(repacked)));
        fixture("Finished other()=>finished; shared void run(){ print(className(other())); }");
        var other = command("--out", "second", "--entry", "run", "--language-runtime", "repacked.jar", "test.ceylon");
        assertEquals(0, other.exit, other.err);
        assertFalse(Files.exists(dir.resolve("second/classes/ceylon/language")));
        assertFalse(Files.exists(dir.resolve("second/native-origins.tsv")));
        try (var library = new URLClassLoader(new URL[] {runtime.toUri().toURL()}, ClassLoader.getPlatformClassLoader());
             var first = new URLClassLoader(new URL[] {dir.resolve("linked.jar").toUri().toURL()}, library);
             var second = new URLClassLoader(new URL[] {dir.resolve("second/classes").toUri().toURL()}, library)) {
            var owned = library.loadClass("ceylon.language.Finished");
            var instance = library.loadClass("ceylon.language.finished_").getMethod("get_").invoke(null);
            var firstProgram = first.loadClass(entry);
            var secondProgram = second.loadClass(entry);
            assertNotSame(firstProgram, secondProgram);
            assertSame(first, firstProgram.getClassLoader());
            assertSame(second, secondProgram.getClassLoader());
            assertSame(library, instance.getClass().getClassLoader());
            for (var program : List.of(firstProgram, secondProgram)) {
                var methods = Arrays.stream(program.getDeclaredMethods())
                        .filter(m -> m.getReturnType() == owned && m.getParameterCount() == 0).toList();
                assertEquals(1, methods.size());
                methods.getFirst().setAccessible(true);
                assertSame(instance, methods.getFirst().invoke(null));
            }
        }

        fixture("shared void run(){ print(finished.string); print(finished===finished); print(2^3); }");
        var embedded = compileWithCache();
        assertEquals(0, embedded.exit, embedded.err);
        var unlinked = process("java", List.of("--limit-modules", "java.base", "-cp", "app/classes", entry));
        assertEquals(0, unlinked.exit, unlinked.err);
        assertEquals("finished\ntrue\n8\n", unlinked.out);
        assertTrue(Files.isRegularFile(dir.resolve("app/classes/ceylon/language/Integer.class")));
        assertTrue(Files.readString(dir.resolve("app/src/org/eclipse/ceylon/fenix/generated/Program.java")).contains(".$instance()"));

        fixture("shared void run(){ print(className(null)); }");
        var absent = command("--out", "rejected", "--entry", "run", "test.ceylon");
        assertEquals(1, absent.exit, absent.err);
        assertTrue(absent.err.matches("(?s).*test\\.ceylon:1:[1-9][0-9]*: error: className requires an explicit language runtime JAR.*"), absent.err);
        assertFalse(Files.exists(dir.resolve("rejected")));
        fixture("shared void run(){ print(className(0)); }");
        var unsupported = command("--out", "rejected", "--entry", "run", "--language-runtime", "language.jar", "test.ceylon");
        assertEquals(1, unsupported.exit, unsupported.err);
        assertTrue(unsupported.err.matches("(?s).*test\\.ceylon:1:[1-9][0-9]*: error: className on Integer requires the boxed Integer language runtime JAR.*"), unsupported.err);
        assertFalse(Files.exists(dir.resolve("rejected")));

        fixture("shared void run() {}");
        for (var probe : List.of(
                new String[] {"absent.jar", "cannot read JAR"},
                new String[] {"modified.jar", "entry fingerprint mismatch: ceylon/language/className_.class"},
                new String[] {"provenance.jar", "entry fingerprint mismatch: META-INF/ceylon-fenix/library-sources.tsv"},
                new String[] {"indirect.jar", "JAR manifests and multi-release entries are unsupported"},
                new String[] {"multi.jar", "JAR manifests and multi-release entries are unsupported"},
                new String[] {"extra.jar", "unexpected entry"},
                new String[] {"incomplete.jar", "missing entries"})) {
            var path = dir.resolve(probe[0]);
            switch (probe[0]) {
                case "modified.jar" -> {
                    var name = "ceylon/language/className_.class";
                    try (var jar = new JarFile(runtime.toFile()); var input = jar.getInputStream(jar.getJarEntry(name))) {
                        var bytes = new String(input.readAllBytes(), StandardCharsets.ISO_8859_1);
                        assertTrue(bytes.contains("ceylon.language.null_"));
                        rewriteRuntime(runtime, path, name, bytes.replace("ceylon.language.null_", "ceylon.language.fake_")
                                .getBytes(StandardCharsets.ISO_8859_1));
                    }
                }
                case "provenance.jar" -> rewriteRuntime(runtime, path, "META-INF/ceylon-fenix/library-sources.tsv", new byte[] {0});
                case "indirect.jar" -> rewriteRuntime(runtime, path, "META-INF/MANIFEST.MF",
                        "Manifest-Version: 1.0\nClass-Path: indirect.jar\n\n".getBytes(StandardCharsets.UTF_8));
                case "multi.jar" -> rewriteRuntime(runtime, path, "META-INF/versions/25/ceylon/language/finished_.class", new byte[] {0});
                case "extra.jar" -> rewriteRuntime(runtime, path, "ceylon/language/Another.class", new byte[] {0});
                case "incomplete.jar" -> rewriteRuntime(runtime, path, "ceylon/language/Finished.class", null);
            }
            var rejected = command("--out", "rejected", "--entry", "run", "--language-runtime", probe[0], "test.ceylon");
            assertEquals(2, rejected.exit, rejected.err);
            assertTrue(rejected.err.contains(probe[1]), rejected.err);
            assertFalse(Files.exists(dir.resolve("rejected")));
        }
        var metadata = "org/eclipse/ceylon/compiler/java/metadata/Name.class";
        var conflicting = dir.resolve("duplicate").resolve(metadata);
        Files.createDirectories(conflicting.getParent());
        try (var jar = new JarFile(runtime.toFile()); var input = jar.getInputStream(jar.getJarEntry(metadata))) {
            Files.copy(input, conflicting);
        }
        var conflict = command("--out", "rejected", "--entry", "run", "--language-runtime", "language.jar",
                "--java-dependency", "duplicate", "test.ceylon");
        assertEquals(2, conflict.exit, conflict.err);
        assertTrue(conflict.err.contains("collides with language runtime binary"), conflict.err);
        var ordinaryInput = command("--out", "rejected", "--entry", "run", "--java-dependency", "language.jar", "test.ceylon");
        assertEquals(2, ordinaryInput.exit, ordinaryInput.err);
        assertTrue(ordinaryInput.err.contains("Reserved binary package: ceylon.language"), ordinaryInput.err);
        assertFalse(Files.exists(dir.resolve("rejected")));
    }

    @Test void linkedPlatformLeavesKeepCheckedAliasesAndObjectIdentity() throws Exception {
        var archive = dir.resolve("language.jar");
        copyRuntimeFixture(archive);
        fixture("""
                import ceylon.language { hash=identityHash, upper=infinity, endOfInput=finished }
                class Token() {}
                Integer identityHash(Identifiable item) { print("local hash"); return 19; }
                Float infinity = 2.0;
                Token marked(Token item) { print("argument"); return item; }
                Finished sentinel() => endOfInput;
                shared void run() {
                    value token = Token();
                    print(identityHash(token));
                    print(infinity);
                    print(hash { identifiable = marked(token); } == hash(token));
                    print(upper > 1.0);
                    {String?*} inputs = {null, "tail"};
                    value cursor = inputs.iterator();
                    if (!is Finished first = cursor.next()) { print(if (exists first) then first else "null data"); }
                    if (!is Finished second = cursor.next()) { print(if (exists second) then second else "missing"); }
                    if (is Finished end = cursor.next()) { print(end === sentinel()); }
                    if (is Finished again = cursor.next()) { print(again === sentinel()); }
                }
                """);
        var compiled = compileFixture("--out", "linked", "--entry", "run", "--language-runtime",
                archive.toString(), "test.ceylon");
        assertEquals(0, compiled.exit, compiled.err);
        var classes = dir.resolve("linked/classes");
        var program = "org.eclipse.ceylon.fenix.generated.Program";
        assertTrue(Collections.disjoint(directoryClassDigests(classes).keySet(), jarClassDigests(archive).keySet()));
        var invocations = invocations(Files.readAllBytes(classes.resolve(program.replace('.', '/') + ".class"))).stream()
                .map(CompileCommandTest::memberKey).toList();
        assertEquals(2, Collections.frequency(invocations, "ceylon/language/identityHash_.identityHash(Ljava/lang/Object;)J"));
        assertEquals(1, Collections.frequency(invocations, "ceylon/language/infinity_.get_()D"));
        assertBatchExit("", packFixture("linked.jar", "linked/classes"));
        for (var artifact : List.of("linked/classes", "linked.jar"))
            assertBatchExit("local hash\n19\n2.0\nargument\ntrue\ntrue\nnull data\ntail\ntrue\ntrue\n",
                    process("java", List.of("-Xverify:all", "--limit-modules", "java.base", "-cp",
                            artifact + File.pathSeparator + archive, program)));
    }

    @Test void linkedIdentityHashUsesTheAuthenticatedBooleanBox() throws Exception {
        var archive = dir.resolve("language.jar");
        copyRuntimeFixture(archive);
        fixture("""
                import ceylon.language { platformHash=identityHash }
                Integer hashed(Boolean flag) => platformHash(flag);
                shared void run() {
                    print(platformHash(true) == hashed(true));
                    print(platformHash(false) == hashed(false));
                }
                """);
        var sparse = compileFixture("--out", "rejected", "--entry", "run", "--language-runtime",
                archive.toString(), "test.ceylon");
        assertEquals(1, sparse.exit, sparse.err);
        assertTrue(sparse.err.contains("No public boxed representation"), sparse.err);
        assertFalse(Files.exists(dir.resolve("rejected")));

        var upstream = upstreamBootstrap();
        var language = upstream.resolve("ceylon.language-1.3.4-SNAPSHOT.jar");
        var common = upstream.resolve("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar");
        var model = upstream.resolve("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar");
        var linked = compileFixture("--out", "linked", "--entry", "run", "--language-runtime", language.toString(),
                "--java-dependency", common.toString(), "--java-dependency", model.toString(), "test.ceylon");
        assertEquals(0, linked.exit, linked.err);
        var classes = dir.resolve("linked/classes");
        var program = "org.eclipse.ceylon.fenix.generated.Program";
        var calls = invocations(Files.readAllBytes(classes.resolve(program.replace('.', '/') + ".class"))).stream()
                .map(CompileCommandTest::memberKey).toList();
        var hash = "ceylon/language/identityHash_.identityHash(Ljava/lang/Object;)J";
        assertEquals(3, Collections.frequency(calls, hash));
        for (int i = 0; i < calls.size(); i++) if (calls.get(i).equals(hash))
            assertEquals("ceylon/language/Boolean.instance(Z)Lceylon/language/Boolean;", calls.get(i - 1));
        Files.writeString(dir.resolve("BooleanIdentityObserver.java"), """
                import java.util.Arrays;
                public class BooleanIdentityObserver {
                    public static void main(String[] args) throws Exception {
                        var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
                        var hashed = Arrays.stream(program.getDeclaredMethods())
                                .filter(method -> method.getReturnType() == long.class
                                        && Arrays.equals(method.getParameterTypes(), new Class<?>[] {boolean.class}))
                                .findFirst().orElseThrow();
                        hashed.setAccessible(true);
                        for (boolean flag : new boolean[] {true, false}) {
                            long expected = System.identityHashCode(ceylon.language.Boolean.instance(flag));
                            if ((long) hashed.invoke(null, flag) != expected)
                                throw new AssertionError("Wrong linked Boolean identity");
                        }
                        program.getMethod("main", String[].class).invoke(null, (Object) new String[0]);
                    }
                }
                """);
        Files.createDirectory(dir.resolve("empty"));
        var cp = String.join(File.pathSeparator, language.toString(), common.toString(), model.toString(), classes.toString());
        assertBatchExit("", compileObserver(cp, "BooleanIdentityObserver.java"));
        assertBatchExit("true\ntrue\n", process("java", List.of("-Xverify:all", "--limit-modules", "java.base", "-cp",
                cp + File.pathSeparator + "observer", "BooleanIdentityObserver")));
    }

    @Test void nativeClassNameArchiveLinksThroughPublicCliWithVerifiedOwner() throws Exception {
        var archive = dir.resolve("language.jar");
        assertBatchExit("", process("java", List.of("-cp", lib + "/*",
                LanguageLibraryBuilder.class.getName(), archive.toString())));
        try (var jar = new JarFile(archive.toFile())) {
            var provenance = jarText(jar, "META-INF/ceylon-fenix/library-sources.tsv");
            assertTrue(provenance.contains("upstream-revision\t060c4faecbcf0f334565832354683b4bb1d31e2c\n"), provenance);
            assertTrue(provenance.contains("01ecff360f33224864e52d170a169defe3f4e4d45083f6f3646da7d07830c25f"
                    + "\tlanguage/runtime/ceylon/language/className_.java\n"), provenance);
        }
        fixture("shared void run() { print(className(null)); }");
        var compiled = launch("--out", "app", "--entry", "run", "--language-runtime", archive.toString(), "test.ceylon");
        assertEquals(0, compiled.exit(), compiled.err());
        var program = "org.eclipse.ceylon.fenix.generated.Program";
        var classes = dir.resolve("app/classes");
        assertFalse(Files.exists(classes.resolve("ceylon/language/className_.class")));
        var bytes = Files.readAllBytes(classes.resolve(program.replace('.', '/') + ".class"));
        assertTrue(invocations(bytes).stream().map(CompileCommandTest::memberKey)
                .anyMatch("ceylon/language/className_.className(Ljava/lang/Object;)Ljava/lang/String;"::equals));
        assertBatchExit("", packFixture("app.jar", "app/classes"));
        var run = process("java", List.of("-Xverify:all", "--limit-modules", "java.base",
                "-Xlog:class+load=info:file=class-name-owners.log", "-cp", "app.jar" + File.pathSeparator + archive, program));
        assertBatchExit("ceylon.language.null_\n", run);
        var classLoads = Files.readString(dir.resolve("class-name-owners.log"));
        var source = archive.toUri().toURL().toString();
        assertTrue(classLoads.lines().anyMatch(line -> line.contains("ceylon.language.className_ source: " + source)), source);
    }

    private String boxedScalarOracle() throws IOException {
        try (var input = getClass().getResourceAsStream("/programs/language-slice/boxed.out")) {
            return new String(input.readAllBytes(), UTF_8);
        }
    }

    @Test void linksBoxedFloatWithoutDuplicatingItsRuntimeOwner() throws Exception {
        for (var name : List.of("boxed.ceylon", "BoxedFloatObserver.java")) {
            try (var input = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(input, dir.resolve(name));
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated")).resolve("boxed-float.jar");
        copyRuntimeFixture(runtime);
        var compiled = compileFixture("--out", "scalar", "--entry", "run", "--language-runtime",
                runtime.toString(), "boxed.ceylon");
        assertEquals(0, compiled.exit, compiled.err);
        var classes = dir.resolve("scalar/classes");
        var app = runtime.resolveSibling("scalar.jar");
        assertBatchExit("", packFixture(app.toString(), classes.toString()));
        var appClasses = jarClassDigests(app).keySet();
        var runtimeClasses = jarClassDigests(runtime).keySet();
        assertTrue(Collections.disjoint(appClasses, runtimeClasses));
        assertTrue(runtimeClasses.contains("ceylon/language/Float.class"));
        assertTrue(appClasses.contains("ceylon/language/Byte.class"));
        assertEquals("ceylon.language.Byte\tlanguage/runtime/ceylon/language/Byte.java\n",
                Files.readString(dir.resolve("scalar/native-origins.tsv")));

        var program = "org.eclipse.ceylon.fenix.generated.Program";
        var bytes = Files.readAllBytes(classes.resolve(program.replace('.', '/') + ".class"));
        var calls = invocations(bytes).stream().map(CompileCommandTest::memberKey).toList();
        assertTrue(calls.contains("ceylon/language/Float.equals(DLjava/lang/Object;)Z"), calls::toString);
        assertTrue(calls.contains("ceylon/language/Float.hashCode(D)I"), calls::toString);
        assertBatchExit(boxedScalarOracle(), process("java", List.of("--limit-modules", "java.base", "-Xverify:all",
                "-cp", app + File.pathSeparator + runtime, program)));
        assertBatchExit(boxedScalarOracle(), registeredLaunch(app, runtime.toString()));

        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(runtime.toString(), "BoxedFloatObserver.java"));
        assertBatchExit("linked Float boxes, nominal descriptor and native numeric equality\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all",
                        "-cp", "observer" + File.pathSeparator + runtime, "BoxedFloatObserver", runtime.toString())));

        var tampered = dir.resolve("tampered-float.jar");
        rewriteRuntime(runtime, tampered, "ceylon/language/Float.class", new byte[] {0});
        var rejected = command("--out", "refused", "--entry", "run", "--language-runtime",
                tampered.toString(), "boxed.ceylon");
        assertEquals(2, rejected.exit, rejected.err);
        assertTrue(rejected.err.contains("entry fingerprint mismatch: ceylon/language/Float.class"), rejected.err);
        assertFalse(Files.exists(dir.resolve("refused")));
    }

    @Test void transportsFloatThroughIndependentlyCompiledSingletonConsumers() throws Exception {
        var root = "float-singleton";
        var producerSource = root + "/producer/Producer.ceylon";
        var iterableSource = root + "/producer/Values.ceylon";
        var nonemptySource = root + "/producer/Nonempty.ceylon";
        var resultProducerSource = root + "/producer/ParseResults.ceylon";
        var consumerSource = root + "/consumer/Consumer.ceylon";
        var observer = root + "/FloatSingletonObserver.java";
        var pairSource = root + "/consumer/PairExtrema.ceylon";
        var directSource = root + "/consumer/Direct.ceylon";
        var extremaSource = root + "/consumer/Extrema.ceylon";
        var resultConsumerSource = root + "/consumer/ParseResultReader.ceylon";
        var combined = "singleton-map/combined.ceylon";
        var map = "singleton-map/run.ceylon";
        var witness = root + "/withFloat.ceylon";
        var prefix = "singleton-map/combined.out";
        var suffix = root + "/float.out";
        var aggregates = root + "/withFloatAggregates.ceylon";
        var aggregateLines = root + "/float-aggregates.out";
        var direct = root + "/withFloatDirect.ceylon";
        var directLines = root + "/float-direct.out";
        var extrema = root + "/withFloatExtrema.ceylon";
        var extremaLines = root + "/float-stream-extrema.out";
        var parseResult = root + "/withFloatParseResult.ceylon";
        var resultLines = root + "/float-parse-result.out";
        var parserInputs = root + "/withFloatParserInputs.ceylon";
        var parserLines = root + "/float-parser-inputs.out";
        var nativeCatch = root + "/nativeCatch.ceylon";
        var parserConsumerSource = root + "/consumer/FloatParser.ceylon";
        var parser = root + "/withFloatParser.ceylon";
        var parseLines = root + "/float-parse.out";
        var builderConsumer = root + "/consumer/Builder.ceylon";
        var builderWitness = root + "/withStringBuilder.ceylon";
        var builderLines = root + "/string-builder.out";
        var formatConsumer = root + "/consumer/FormatterInputs.ceylon";
        var formatWitness = root + "/withFormatterInputs.ceylon";
        var formatLines = root + "/formatter-inputs.out";
        var formatter = root + "/withFormatter.ceylon";
        var formatterLines = root + "/formatter.out";
        var floatList = root + "/producer/FloatList.ceylon";
        var indexed = root + "/consumer/Indexed.ceylon";
        var arrayProducer = root + "/producer/ArrayProducer.ceylon";
        var arrayConsumer = root + "/consumer/ArrayConsumer.ceylon";
        var arrayWitness = root + "/withArray.ceylon";
        var arrayLines = root + "/array.out";
        var nativeAggregateConsumer = root + "/consumer/NativeAggregate.ceylon";
        var nativeAggregateWitness = root + "/withNativeAggregates.ceylon";
        var nativeAggregateLines = root + "/native-aggregates.out";
        var nativeExtremaConsumer = root + "/consumer/NativeExtrema.ceylon";
        var nativeExtremaWitness = root + "/withNativeExtrema.ceylon";
        var nativeExtremaLines = root + "/native-extrema.out";
        var checkedCallsConsumer = root + "/consumer/CheckedFloatCalls.ceylon";
        var checkedCallsWitness = root + "/withCheckedFloatCalls.ceylon";
        var checkedCallsLines = root + "/checked-float-calls.out";
        var standaloneStreams = root + "/withStandaloneFloatStreams.ceylon";
        var standaloneLines = root + "/standalone-float-streams.out";
        var callableWitness = root + "/withFloatCallables.ceylon";
        var callableLines = root + "/float-callables.out";
        var formatterCallableWitness = root + "/withFormatterCallables.ceylon";
        var formatterCallableLines = root + "/formatter-callables.out";
        var reifiedFloatWitness = root + "/withReifiedFloatAbsence.ceylon";
        var reifiedFloatLines = root + "/reified-float-absence.out";
        var replaySources = List.of("byte-singleton/withByte.ceylon", "byte-singleton/numeric.ceylon",
                root + "/replay.ceylon", root + "/replayPrelude.ceylon");
        var replayOutput = List.of("byte-singleton/byte.out", "byte-singleton/numeric.out", root + "/replay.out");
        var adapterSource = root + "/FloatWitness.java";
        var fixtures = new ArrayList<>(List.of(producerSource, iterableSource, nonemptySource, resultProducerSource, consumerSource,
                pairSource, directSource, extremaSource, resultConsumerSource, observer, combined, map, witness,
                prefix, suffix, aggregates, aggregateLines, direct, directLines, extrema, extremaLines, parseResult, resultLines,
                parserInputs, parserLines, nativeCatch, parserConsumerSource, parser, parseLines, builderConsumer, builderWitness, builderLines,
                formatConsumer, formatWitness, formatLines, formatter, formatterLines, floatList, indexed, arrayProducer, arrayConsumer, arrayWitness, arrayLines,
                nativeAggregateConsumer, nativeAggregateWitness, nativeAggregateLines,
                nativeExtremaConsumer, nativeExtremaWitness, nativeExtremaLines,
                checkedCallsConsumer, checkedCallsWitness, checkedCallsLines, standaloneStreams, standaloneLines,
                callableWitness, callableLines, formatterCallableWitness, formatterCallableLines,
                reifiedFloatWitness, reifiedFloatLines, "boxed.ceylon", adapterSource));
        fixtures.addAll(replaySources);
        fixtures.addAll(replayOutput);
        for (var name : fixtures) {
            var target = dir.resolve(name);
            Files.createDirectories(target.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(input, target);
            }
        }

        var runtime = Files.createDirectory(dir.resolve("relocated")).resolve("complete-float-owner.jar");
        copyRuntimeFixture(runtime);
        var producer = dir.resolve("producer.jar");
        var consumer = dir.resolve("consumer.jar");
        var made = compileFixture("--library", "--source-root", root, "--out", "producer.jar", "--language-runtime",
                runtime.toString(), producerSource, iterableSource, nonemptySource, resultProducerSource, floatList, arrayProducer);
        assertEquals(0, made.exit, made.err);
        var consumed = command("--library", "--source-root", root, "--out", "consumer.jar", "--language-runtime",
                runtime.toString(), consumerSource, pairSource, directSource, extremaSource, resultConsumerSource, parserConsumerSource, builderConsumer, formatConsumer, indexed, arrayConsumer, nativeAggregateConsumer,
                nativeExtremaConsumer, checkedCallsConsumer);
        assertEquals(0, consumed.exit, consumed.err);
        assertEquals(Set.of("producer/Producer.class", "producer/Values.class", "producer/Cursor.class", "producer/Nonempty.class",
                        "producer/ParseResults.class", "producer/FloatList.class", "producer/SizedByLast.class", "producer/ArrayProducer.class"),
                jarClassDigests(producer).keySet());
        assertEquals(Set.of("consumer/Consumer.class", "consumer/Operands.class", "consumer/PairExtrema.class",
                        "consumer/Direct.class", "consumer/DirectOperands.class", "consumer/Extrema.class",
                        "consumer/ExtremaInputs.class", "consumer/ParseResultReader.class", "consumer/ParseResultSource.class",
                        "consumer/FloatParser.class", "consumer/Builder.class", "consumer/FormatterInputs.class", "consumer/Indexed.class",
                        "consumer/ArrayConsumer.class", "consumer/NativeAggregate.class", "consumer/NativeExtrema.class",
                        "consumer/CheckedFloatCalls.class", "consumer/CheckedFloatOperands.class"),
                jarClassDigests(consumer).keySet());
        verifyFloatSingletonBytecode(runtime, producer, consumer);
        verifySourceFloatIterableBytecode(producer, consumer);
        verifyFloatPairBytecode(runtime, consumer);
        verifyFloatDirectBytecode(runtime, consumer);
        verifyFloatParseResultBytecode(producer, consumer);
        verifyFloatIndexedBytecode(runtime, producer, consumer);
        verifyFloatArrayBytecode(runtime);

        var scalar = command("--out", "scalar", "--entry", "run", "--language-runtime", runtime.toString(), "boxed.ceylon");
        assertEquals(0, scalar.exit, scalar.err);
        var scalarClasses = dir.resolve("scalar/classes");
        var cp = String.join(File.pathSeparator, runtime.toString(), producer.toString(), consumer.toString());
        var empty = Files.createDirectory(dir.resolve("empty"));
        try (var diagnostics = new ByteArrayOutputStream()) {
            var javac = ToolProvider.getSystemJavaCompiler();
            assertEquals(0, javac.run(null, diagnostics, diagnostics,
                    "--release", "25", "-proc:none", "-implicit:none", "-Xlint:unchecked", "-Werror",
                    "-sourcepath", empty.toString(), "--module-path", empty.toString(),
                    "-cp", cp + File.pathSeparator + scalarClasses, "-d", dir.resolve("observer").toString(),
                    dir.resolve(observer).toString(), dir.resolve(adapterSource).toString()), diagnostics.toString(UTF_8));
            assertEquals("", diagnostics.toString(UTF_8));
        }

        var adapter = dir.resolve("adapter");
        var adapterClass = "replay/FloatWitness.class";
        copyReplayClass(dir.resolve("observer"), adapter, adapterClass);
        verifyFloatReplayAdapter(Files.readAllBytes(adapter.resolve(adapterClass)));
        var arguments = new ArrayList<>(List.of("--out", "float-combined", "--entry", "withReifiedFloatAbsence",
                "--language-runtime", runtime.toString(), "--java-dependency", adapter.toString(),
                map, combined, witness, aggregates, direct, extrema, parseResult, parserInputs, parser,
                builderWitness, formatWitness, formatter, arrayWitness, nativeAggregateWitness, nativeExtremaWitness,
                checkedCallsWitness, standaloneStreams, callableWitness, formatterCallableWitness, reifiedFloatWitness));
        arguments.addAll(replaySources);
        var compiled = command(arguments.toArray(String[]::new));
        assertEquals(0, compiled.exit, compiled.err);
        var classes = dir.resolve("float-combined/classes");
        var appClasses = directoryClassDigests(classes);
        assertTrue(Collections.disjoint(appClasses.keySet(), jarClassDigests(runtime).keySet()));
        var program = Files.readAllBytes(classes.resolve("org/eclipse/ceylon/fenix/generated/Program.class"));
        var entryMethod = methodInstructions(program, "main").stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        verifyReifiedFloatBytecode(program);
        entryMethod = methodInstructions(program, entryMethod).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        verifyFormatterCallableBytecode(classes, program, entryMethod);
        entryMethod = methodInstructions(program, entryMethod).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        verifyFloatCallableBytecode(classes, program, entryMethod);
        entryMethod = methodInstructions(program, entryMethod).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        verifyStandaloneFloatStreamBytecode(program, entryMethod);
        entryMethod = methodInstructions(program, entryMethod).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        verifyCheckedFloatCallBytecode(consumer, program, entryMethod);
        entryMethod = methodInstructions(program, entryMethod).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        verifyFloatExtremumBytecode(runtime, consumer, program, entryMethod);
        entryMethod = methodInstructions(program, entryMethod).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        verifyNativeFloatAggregateBytecode(runtime, consumer, program, entryMethod);
        entryMethod = methodInstructions(program, entryMethod).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        verifyFloatArrayOperationsBytecode(runtime, producer, consumer, program, entryMethod);
        entryMethod = methodInstructions(program, entryMethod).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        verifyFloatFormatterBytecode(runtime, consumer, program, entryMethod);
        entryMethod = methodInstructions(program, entryMethod).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        verifyFormatHelpersBytecode(runtime, consumer, program, entryMethod);
        var builderEntry = methodInstructions(program, entryMethod).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        verifyStringBuilderBytecode(runtime, consumer, program, builderEntry);
        var parseWitness = methodInstructions(program, builderEntry).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        verifyFloatParseBytecode(runtime, consumer, program, parseWitness);
        var inputWitness = methodInstructions(program, parseWitness).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        verifyFloatParserInputsBytecode(runtime, program, inputWitness);
        var resultWitness = methodInstructions(program, inputWitness).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).findFirst().orElseThrow().name().stringValue();
        var entryCalls = methodInstructions(program, resultWitness).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).toList();
        var extremaWitness = entryCalls.stream().filter(call -> memberKey(call).startsWith(
                "org/eclipse/ceylon/fenix/generated/Program.")).findFirst().orElseThrow().name().stringValue();
        var directWitness = methodInstructions(program, extremaWitness).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).filter(call -> memberKey(call).startsWith(
                        "org/eclipse/ceylon/fenix/generated/Program.")).findFirst().orElseThrow().name().stringValue();
        var transport = methodInstructions(program, directWitness);
        assertTrue(transport.stream().filter(TypeCheckInstruction.class::isInstance).map(TypeCheckInstruction.class::cast)
                .noneMatch(instruction -> instruction.type().asInternalName().contains("$floatBox")));
        assertTrue(transport.stream().filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                .map(CompileCommandTest::memberKey).noneMatch(member -> member.contains("$floatBox")));
        assertTrue(entryCalls.stream().map(CompileCommandTest::memberKey).noneMatch(member -> member.contains("$floatBox")));
        assertTrue(methodInstructions(program, resultWitness).stream().filter(TypeCheckInstruction.class::isInstance)
                .map(TypeCheckInstruction.class::cast).filter(test -> test.opcode() == Opcode.INSTANCEOF)
                .map(test -> test.type().asInternalName()).toList()
                .containsAll(List.of("ceylon/language/Float", "ceylon/language/ParseException")));

        verifyCompleteFloatAbi(runtime, empty);
        var wrongArrayCarrier = Files.writeString(dir.resolve("WrongNativeAggregate.java"), """
                import ceylon.language.Array;
                import ceylon.language.Float;
                final class WrongNativeAggregate {
                    double sum() { return Float.sum(Array.instance(new float[]{1f})); }
                    double product() { return Float.product(Array.instance(new double[]{1d})); }
                }
                """);
        try (var diagnostics = new ByteArrayOutputStream()) {
            assertEquals(1, ToolProvider.getSystemJavaCompiler().run(null, diagnostics, diagnostics,
                    "--release", "25", "-proc:none", "-implicit:none", "-Xlint:unchecked", "-Werror",
                    "-sourcepath", empty.toString(), "--module-path", empty.toString(),
                    "-cp", runtime.toString(), "-d", dir.resolve("observer").toString(),
                    wrongArrayCarrier.toString()), diagnostics.toString(UTF_8));
            var report = diagnostics.toString(UTF_8);
            assertTrue(report.contains("WrongNativeAggregate.java:4:") && report.contains("WrongNativeAggregate.java:5:")
                    && report.contains("2 errors"), report);
            assertFalse(Files.exists(dir.resolve("observer/WrongNativeAggregate.class")));
        }
        copyReplayLauncher(runtime, scalarClasses, classes);
        for (var dependency : List.of(producer, consumer)) copyReplayLibrary(dependency, classes);
        copyReplayClass(adapter, classes, adapterClass);
        for (var entry : List.of("FloatSingletonObserver.class", "FloatSingletonObserver$1.class",
                "FloatSingletonObserver$DirectEffects.class", "FloatSingletonObserver$FloatIdentity.class",
                "FloatSingletonObserver$CheckedCallEffects.class",
                "FloatSingletonObserver$DerivedParseFailure.class", "FloatSingletonObserver$BuilderCandidates.class",
                "FloatSingletonObserver$IndexedNumbers.class", "FloatSingletonObserver$CompilerNumber.class"))
            Files.copy(dir.resolve("observer").resolve(entry), classes.resolve(entry));
        var app = runtime.resolveSibling("combined.jar");
        var jar = java.util.spi.ToolProvider.findFirst("jar").orElseThrow();
        try (var diagnostics = new ByteArrayOutputStream(); var writer = new PrintWriter(diagnostics, true, UTF_8)) {
            assertEquals(0, jar.run(writer, writer, "--create", "--file", app.toString(), "-C", classes.toString(), "."),
                    diagnostics.toString(UTF_8));
            assertEquals("", diagnostics.toString(UTF_8));
        }
        var packaged = jarClassDigests(app);
        for (var dependency : List.of(producer, consumer))
            assertTrue(packaged.entrySet().containsAll(jarClassDigests(dependency).entrySet()));
        var expected = Files.readString(dir.resolve(prefix)) + Files.readString(dir.resolve(suffix));
        assertEquals(50, expected.lines().count());
        expected += Files.readString(dir.resolve(aggregateLines));
        assertEquals(52, expected.lines().count());
        expected += Files.readString(dir.resolve(directLines));
        assertEquals(56, expected.lines().count());
        expected += Files.readString(dir.resolve(extremaLines));
        assertEquals(59, expected.lines().count());
        expected += Files.readString(dir.resolve(resultLines));
        assertEquals(61, expected.lines().count());
        expected += Files.readString(dir.resolve(parserLines));
        assertEquals(79, expected.lines().count());
        expected += Files.readString(dir.resolve(parseLines));
        assertEquals(87, expected.lines().count());
        expected += Files.readString(dir.resolve(builderLines));
        assertEquals(100, expected.lines().count());
        expected += Files.readString(dir.resolve(formatLines));
        assertEquals(113, expected.lines().count());
        expected += Files.readString(dir.resolve(formatterLines));
        assertEquals(133, expected.lines().count());
        expected += Files.readString(dir.resolve(arrayLines));
        assertEquals(161, expected.lines().count());
        expected += Files.readString(dir.resolve(nativeAggregateLines));
        assertEquals(167, expected.lines().count());
        expected += Files.readString(dir.resolve(nativeExtremaLines));
        assertEquals(173, expected.lines().count());
        expected += Files.readString(dir.resolve(checkedCallsLines));
        assertEquals(197, expected.lines().count());
        expected += Files.readString(dir.resolve(standaloneLines));
        assertEquals(256, expected.lines().count());
        expected += Files.readString(dir.resolve(callableLines));
        assertEquals(299, expected.lines().count());
        expected += Files.readString(dir.resolve(formatterCallableLines));
        assertEquals(333, expected.lines().count());
        expected += Files.readString(dir.resolve(reifiedFloatLines));
        assertEquals(357, expected.lines().count());
        int sharedPrefix = Files.readString(dir.resolve(prefix)).length() + Files.readString(dir.resolve(suffix)).length();
        var replayOracle = new StringBuilder(expected.substring(0, sharedPrefix));
        for (var oracle : replayOutput) replayOracle.append(Files.readString(dir.resolve(oracle)));
        assertEquals(70, replayOracle.toString().lines().count());
        replayOracle.append(expected.substring(sharedPrefix));
        assertEquals(377, replayOracle.toString().lines().count());
        assertEquals("7fb150c762d77c687d4424b3486d1271328aa08faad834f5129376cbf84d9a96",
                sha256(replayOracle.toString().getBytes(UTF_8)));
        assertBatchExit(replayOracle.toString(), verifiedFloatReplay(app, runtime, false));
        assertBatchExit(replayOracle.toString(), verifiedFloatReplay(app, runtime, true));
        assertBatchExit("independent Float Singleton transport preserves payload, descriptors and Finished\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all",
                        "-Xlog:class+load=info:file=formatter-owners.log", "-cp",
                        String.join(File.pathSeparator, "observer", cp, app.toString()), "FloatSingletonObserver",
                        runtime.toString(), producer.toString(), consumer.toString(), app.toString())));
        assertUpstreamCharacterSpanLoaded("formatter-owners.log");

        verifyInferredJavaCatch(runtime, nativeCatch);
        verifyStringBuilderRefusal(runtime, root);

        var bad = root + "/consumer/Wrong.ceylon";
        Files.writeString(dir.resolve(bad), """
                shared class Wrong() {
                    shared Singleton<Float> mismatch(Singleton<Integer> item) => item;
                    shared Float wrongCursor(Iterator<Integer> cursor) => Consumer().recover(cursor);
                    shared Float wrongPower(Exponentiable<Float,Float> item) => item.power("wrong");
                    shared Iterator<Float> wrongStream(Iterable<Integer,Null> items) => items.iterator();
                    shared Float? wrongExtremaElement(Iterable<Integer,Null> items) => Float.min(items);
                    shared Float wrongExtremaAbsence(Iterable<Float,Null> items) => Float.max<Nothing>(items);
                    shared Float|ParseException wrongParseNull() => null;
                    shared Float|ParseException wrongParseOwner() => PretendFailure();
                    shared void wrongArrayValue(Array<Float> array) => array.set(0, "wrong");
                    shared Boolean wrongObject(Float operand) => operand.equals { that=null; };
                }
                class PretendFailure() {
                    shared String message => "lookalike";
                }
                """);
        var rejected = command("--library", "--source-root", root, "--out", "bad.jar", "--language-runtime",
                runtime.toString(), consumerSource, bad);
        assertEquals(1, rejected.exit, rejected.err);
        for (int line : new int[] {2, 3, 4, 5, 6, 7, 8, 9, 10, 11})
            assertTrue(rejected.err.lines().anyMatch(error -> error.contains("Wrong.ceylon:" + line + ":")
                    && error.contains("assignable")), rejected.err);
        assertFalse(Files.exists(dir.resolve("bad.jar")));
        var optional = root + "/consumer/Optional.ceylon";
        Files.writeString(dir.resolve(optional), """
                shared class OptionalIterable() {
                    shared Iterable<Float?,Null> pass(Iterable<Float?,Null> items) => items;
                }
                shared class OptionalCursor() {
                    shared Iterator<Float?> pass(Iterator<Float?> cursor) => cursor;
                }
                shared class OtherFailure() {}
                shared class OtherResult() {
                    shared Float|OtherFailure pass(Float|OtherFailure input) => input;
                }
                """);
        var refused = command("--library", "--source-root", root, "--out", "bad.jar",
                "--language-runtime", runtime.toString(), optional);
        assertEquals(1, refused.exit, refused.err);
        assertTrue(refused.err.contains("Optional.ceylon:2:") && refused.err.contains("admit Iterable"), refused.err);
        assertTrue(refused.err.contains("Optional.ceylon:5:") && refused.err.contains("exact applied"), refused.err);
        assertTrue(refused.err.contains("Optional.ceylon:9:")
                && refused.err.contains("Source library types require admitted source references"), refused.err);
        assertFalse(Files.exists(dir.resolve("bad.jar")));
        verifyFloatRuntimeRefusals(runtime, app, producer, consumer, root, resultConsumerSource);
    }

    private void verifyStringBuilderRefusal(Path runtime, String root) throws Exception {
        var source = root + "/consumer/UnsupportedBuilder.ceylon";
        Files.writeString(dir.resolve(source), """
                shared class UnsupportedBuilder() {
                    shared StringBuilder insert(StringBuilder builder) => builder.insert(0, "x");
                }
                """);
        var refused = command("--library", "--out", "refused-builder.jar", "--source-root", root,
                "--language-runtime", runtime.toString(), source);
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
        var compiled = command("--out", "native-catch", "--entry", "nativeCatch", "--language-runtime",
                runtime.toString(), "--java-dependency", nativeInput.toString(), source);
        assertEquals(0, compiled.exit, compiled.err);
        var launched = process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                String.join(File.pathSeparator, "native-catch/classes", nativeInput.toString(), runtime.toString()),
                "org.eclipse.ceylon.fenix.generated.Program"));
        assertEquals(1, launched.exit, launched.err);
        assertEquals("0\nunderlying Ω\ndirect 😀\n", launched.out);
        assertTrue(launched.err.contains("java.lang.AssertionError: native error escaped"), launched.err);
    }

    private void verifyFloatRuntimeRefusals(Path runtime, Path app, Path producer, Path consumer, String root, String source)
            throws Exception {
        var mutations = RuntimeEntries.read(runtime);
        var binding = "META-INF/ceylon-fenix/boxed-float-protocol-bindings.tsv";
        var floating = "ceylon/language/Float.class";
        var stripped = dir.resolve("missing-float-protocol-binding.jar");
        var changedBinding = dir.resolve("changed-float-protocol-binding.jar");
        var changedOwner = dir.resolve("changed-float-protocol-owner.jar");
        mutations.rewrite(stripped, binding, null);
        mutations.rewrite(changedBinding, binding, new byte[] {0});
        mutations.rewrite(changedOwner, floating, mutations.bytes("ceylon/language/Integer.class"));
        var protectedDigests = new java.util.LinkedHashMap<Path, String>();
        for (var path : List.of(runtime, app, producer, consumer))
            protectedDigests.put(path, sha256(Files.readAllBytes(path)));
        var aggregate = "META-INF/ceylon-fenix/float-native-aggregate-bindings.tsv";
        var strippedAggregate = dir.resolve("missing-float-aggregate-binding.jar");
        var changedAggregate = dir.resolve("changed-float-aggregate-binding.jar");
        mutations.rewrite(strippedAggregate, aggregate, null);
        mutations.rewrite(changedAggregate, aggregate, new byte[] {0});
        var pair = "META-INF/ceylon-fenix/float-pair-bindings.tsv";
        var missingPair = dir.resolve("missing-float-pair-binding.jar");
        var changedPair = dir.resolve("changed-float-pair-binding.jar");
        mutations.rewrite(missingPair, pair, null);
        mutations.rewrite(changedPair, pair, new byte[] {0});
        var direct = "META-INF/ceylon-fenix/float-direct-bindings.tsv";
        var exception = "ceylon/language/Exception.class";
        var missingDirect = dir.resolve("missing-float-direct-binding.jar");
        var changedDirect = dir.resolve("changed-float-direct-binding.jar");
        var changedException = dir.resolve("changed-float-exception.jar");
        mutations.rewrite(missingDirect, direct, null);
        mutations.rewrite(changedDirect, direct, new byte[] {0});
        mutations.rewrite(changedException, exception, mutations.bytes("ceylon/language/OverflowException.class"));
        var completeOwner = "META-INF/ceylon-fenix/float-complete-owner.tsv";
        var alteredCompleteOwner = dir.resolve("altered-complete-float-owner.jar");
        mutations.rewrite(alteredCompleteOwner, completeOwner, new byte[] {0});
        var extrema = "META-INF/ceylon-fenix/float-native-extrema-bindings.tsv";
        var missingExtrema = dir.resolve("missing-float-stream-extrema-binding.jar");
        var changedExtrema = dir.resolve("changed-float-stream-extrema-binding.jar");
        mutations.rewrite(missingExtrema, extrema, null);
        mutations.rewrite(changedExtrema, extrema, new byte[] {0});
        var result = "META-INF/ceylon-fenix/float-parse-result-bindings.tsv";
        var parseFailure = "ceylon/language/ParseException.class";
        var missingResult = dir.resolve("missing-float-parse-result-binding.jar");
        var changedResult = dir.resolve("changed-float-parse-result-binding.jar");
        var changedFailure = dir.resolve("changed-float-parse-failure.jar");
        mutations.rewrite(missingResult, result, null);
        mutations.rewrite(changedResult, result, new byte[] {0});
        mutations.rewrite(changedFailure, parseFailure, mutations.bytes("ceylon/language/OverflowException.class"));
        var parserBinding = "META-INF/ceylon-fenix/float-parser-inputs-bindings.tsv";
        var parserOwner = "ceylon/language/parseFloat_.class";
        var missingParserBinding = dir.resolve("missing-float-parser-inputs-binding.jar");
        var changedParser = dir.resolve("changed-float-parser-inputs-owner.jar");
        var implementation = "ceylon/language/parseFloatInternal_.class";
        var changedImplementation = dir.resolve("changed-float-parse-implementation.jar");
        var builder = "ceylon/language/StringBuilder.class";
        var substitutedBuilder = dir.resolve("substituted-string-builder.jar");
        var helpers = "ceylon/language/formatFloat_.class";
        var substitutedHelpers = dir.resolve("substituted-float-format-helpers.jar");
        var formatBinding = "META-INF/ceylon-fenix/float-format-bindings.tsv";
        var changedFormatBinding = dir.resolve("changed-float-format-binding.jar");
        var indexedList = "ceylon/language/List.class";
        var substitutedList = dir.resolve("substituted-indexed-list.jar");
        var array = "ceylon/language/Array.class";
        var substitutedArray = dir.resolve("substituted-array.jar");
        var operations = "META-INF/ceylon-fenix/float-array-operations.tsv";
        var changedOperations = dir.resolve("changed-float-array-operations.jar");
        mutations.rewrite(missingParserBinding, parserBinding, null);
        var failure = mutations.bytes("ceylon/language/ParseException.class");
        mutations.rewrite(changedParser, parserOwner, failure);
        mutations.rewrite(changedImplementation, implementation, failure);
        mutations.rewrite(substitutedBuilder, builder, mutations.bytes("ceylon/language/String.class"));
        mutations.rewrite(substitutedHelpers, helpers, failure);
        mutations.rewrite(changedFormatBinding, formatBinding, new byte[] {0});
        mutations.rewrite(substitutedList, indexedList, mutations.bytes("ceylon/language/Sequential.class"));
        mutations.rewrite(substitutedArray, array, mutations.bytes(floating));
        mutations.rewrite(changedOperations, operations, new byte[] {0});
        for (var rejected : Map.ofEntries(
                Map.entry(stripped, "missing entries [" + binding + "]"),
                Map.entry(changedBinding, "entry fingerprint mismatch: " + binding),
                Map.entry(changedOwner, "entry fingerprint mismatch: " + floating),
                Map.entry(strippedAggregate, "missing entries [" + aggregate + "]"),
                Map.entry(changedAggregate, "entry fingerprint mismatch: " + aggregate),
                Map.entry(missingPair, "missing entries [" + pair + "]"),
                Map.entry(changedPair, "entry fingerprint mismatch: " + pair),
                Map.entry(missingDirect, "missing entries [" + direct + "]"),
                Map.entry(changedDirect, "entry fingerprint mismatch: " + direct),
                Map.entry(changedException, "entry fingerprint mismatch: " + exception),
                Map.entry(missingExtrema, "missing entries [" + extrema + "]"),
                Map.entry(alteredCompleteOwner, "entry fingerprint mismatch: " + completeOwner),
                Map.entry(changedExtrema, "entry fingerprint mismatch: " + extrema),
                Map.entry(missingResult, "missing entries [" + result + "]"),
                Map.entry(changedResult, "entry fingerprint mismatch: " + result),
                Map.entry(changedFailure, "entry fingerprint mismatch: " + parseFailure),
                Map.entry(missingParserBinding, "missing entries [" + parserBinding + "]"),
                Map.entry(changedParser, "entry fingerprint mismatch: " + parserOwner),
                Map.entry(changedImplementation, "entry fingerprint mismatch: " + implementation),
                Map.entry(substitutedBuilder, "entry fingerprint mismatch: " + builder),
                Map.entry(substitutedHelpers, "entry fingerprint mismatch: " + helpers),
                Map.entry(changedFormatBinding, "entry fingerprint mismatch: " + formatBinding),
                Map.entry(substitutedList, "entry fingerprint mismatch: " + indexedList),
                Map.entry(substitutedArray, "entry fingerprint mismatch: " + array),
                Map.entry(changedOperations, "entry fingerprint mismatch: " + operations)).entrySet()) {
            var refused = command("--library", "--source-root", root, "--out", "refused-float.jar",
                    "--language-runtime", rejected.getKey().toString(), source);
            assertEquals(2, refused.exit, refused.err);
            assertTrue(refused.err.contains(rejected.getValue()), refused.err);
            assertFalse(Files.exists(dir.resolve("refused-float.jar")));
        }
        assertRegistrationRefused(registeredLaunch(app, alteredCompleteOwner.toString()), "entry fingerprint mismatch: " + completeOwner);
        assertRegistrationRefused(registeredLaunch(app, changedExtrema.toString()), "entry fingerprint mismatch: " + extrema);
        assertRegistrationRefused(registeredLaunch(app, changedAggregate.toString()), "entry fingerprint mismatch: " + aggregate);
        assertRegistrationRefused(registeredLaunch(app, changedFailure.toString()), "entry fingerprint mismatch: " + parseFailure);
        assertRegistrationRefused(registeredLaunch(app, changedParser.toString()), "entry fingerprint mismatch: " + parserOwner);
        assertRegistrationRefused(registeredLaunch(app, changedImplementation.toString()), "entry fingerprint mismatch: " + implementation);
        assertRegistrationRefused(registeredLaunch(app, substitutedBuilder.toString()), "entry fingerprint mismatch: " + builder);
        assertRegistrationRefused(registeredLaunch(app, substitutedHelpers.toString()), "entry fingerprint mismatch: " + helpers);
        assertRegistrationRefused(registeredLaunch(app, changedFormatBinding.toString()), "entry fingerprint mismatch: " + formatBinding);
        assertRegistrationRefused(registeredLaunch(app, substitutedList.toString()), "entry fingerprint mismatch: " + indexedList);
        assertRegistrationRefused(registeredLaunch(app, substitutedArray.toString()), "entry fingerprint mismatch: " + array);
        assertRegistrationRefused(registeredLaunch(app, changedOperations.toString()), "entry fingerprint mismatch: " + operations);
        for (var artifact : protectedDigests.entrySet())
            assertEquals(artifact.getValue(), sha256(Files.readAllBytes(artifact.getKey())));
    }

    @Test void transportsByteThroughIndependentlyCompiledSingletonConsumers() throws Exception {
        String root = "byte-singleton";
        String producerSource = root + "/byteproducer/Producer.ceylon";
        String consumerSource = root + "/byteconsumer/Consumer.ceylon";
        String observer = root + "/ByteSingletonObserver.java";
        String mapSource = "singleton-map/run.ceylon";
        String combinedSource = "singleton-map/combined.ceylon";
        String floatSource = "float-singleton/withFloat.ceylon";
        String byteSource = root + "/withByte.ceylon";
        String numericSource = root + "/numeric.ceylon";
        String numericOracle = root + "/numeric.out";
        String floatRoot = "float-singleton";
        String floatProducerSource = floatRoot + "/producer/Producer.ceylon";
        String floatValuesSource = floatRoot + "/producer/Values.ceylon";
        String floatConsumerSource = floatRoot + "/consumer/Consumer.ceylon";
        String floatObserver = floatRoot + "/FloatWitness.java";
        String floatPairSource = floatRoot + "/consumer/PairExtrema.ceylon";
        String replaySource = floatRoot + "/replay.ceylon";
        String replayOracle = floatRoot + "/replay.out";
        String numberRoot = "number-protocols";
        String numberSource = numberRoot + "/witness/Step.ceylon";
        String numberObserver = numberRoot + "/NumberProtocolObserver.java";
        var oracles = List.of("singleton-map/combined.out", "float-singleton/float.out", root + "/byte.out");
        var fixtures = new ArrayList<>(List.of(producerSource, consumerSource, observer, mapSource, combinedSource,
                floatSource, byteSource, numericSource, numericOracle, "boxed.ceylon", "boxed.out",
                numberSource, numberObserver, floatProducerSource, floatValuesSource, floatConsumerSource,
                floatObserver, floatPairSource, replaySource, replayOracle));
        fixtures.addAll(oracles);
        for (var name : fixtures) {
            var target = dir.resolve(name);
            Files.createDirectories(target.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(input, target);
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated runtime %")).resolve("float-aggregates.jar");
        copyRuntimeFixture(runtime);
        var producer = dir.resolve("producer.jar");
        var consumer = dir.resolve("consumer.jar");
        var made = launchWithCache("--library", "--source-root", root, "--out", "producer.jar", "--language-runtime",
                runtime.toString(), producerSource);
        assertEquals(0, made.exit, made.err);
        var consumed = command("--library", "--source-root", root, "--out", "consumer.jar", "--language-runtime",
                runtime.toString(), consumerSource);
        assertEquals(0, consumed.exit, consumed.err);
        assertEquals(Set.of("byteproducer/Producer.class"), jarClassDigests(producer).keySet());
        assertEquals(Set.of("byteconsumer/Consumer.class"), jarClassDigests(consumer).keySet());
        verifyByteSingletonBytecode(producer, consumer);
        var numberLibrary = dir.resolve("number-library.jar");
        var numbers = command("--library", "--source-root", numberRoot, "--out", "number-library.jar",
                "--language-runtime", runtime.toString(), numberSource);
        assertEquals(0, numbers.exit, numbers.err);
        verifyNumberProtocolBytecode(runtime, numberLibrary);

        var floatProducer = dir.resolve("float-producer.jar");
        var floatConsumer = dir.resolve("float-consumer.jar");
        var producedFloats = command("--library", "--source-root", floatRoot, "--out", floatProducer.toString(),
                "--language-runtime", runtime.toString(), floatProducerSource, floatValuesSource);
        assertEquals(0, producedFloats.exit, producedFloats.err);
        var consumedFloats = command("--library", "--source-root", floatRoot, "--out", floatConsumer.toString(),
                "--language-runtime", runtime.toString(), floatConsumerSource);
        assertEquals(0, consumedFloats.exit, consumedFloats.err);
        assertEquals(Set.of("producer/Producer.class", "producer/Values.class", "producer/Cursor.class"),
                jarClassDigests(floatProducer).keySet());
        assertEquals(Set.of("consumer/Consumer.class"), jarClassDigests(floatConsumer).keySet());
        verifyFloatSingletonBytecode(runtime, floatProducer, floatConsumer);
        verifySourceFloatIterableBytecode(floatProducer, floatConsumer);
        verifyFloatAggregateBytecode(runtime, floatConsumer);
        var rejectedPair = command("--library", "--source-root", floatRoot, "--out", "missing-pair.jar",
                "--language-runtime", runtime.toString(), floatPairSource);
        assertEquals(1, rejectedPair.exit, rejectedPair.err);
        assertTrue(rejectedPair.err.contains("PairExtrema.ceylon:6:")
                && rejectedPair.err.contains("Float pair extrema require the verified Float pair runtime"), rejectedPair.err);
        assertFalse(Files.exists(dir.resolve("missing-pair.jar")));

        var scalar = launchWithCache("--out", "scalar", "--entry", "run", "--language-runtime", runtime.toString(), "boxed.ceylon");
        assertEquals(0, scalar.exit, scalar.err);
        var relocated = launchWithCache("--out", "relocated scalar %", "--entry", "run", "--language-runtime", runtime.toString(), "boxed.ceylon");
        assertEquals(0, relocated.exit, relocated.err);
        var scalarClasses = dir.resolve("scalar/classes");
        var scalarInventory = directoryClassDigests(scalarClasses);
        assertEquals(scalarInventory, directoryClassDigests(dir.resolve("relocated scalar %/classes")));
        for (var generated : List.of("src/org/eclipse/ceylon/fenix/generated/Program.java", "source-map.tsv"))
            assertArrayEquals(Files.readAllBytes(dir.resolve("scalar").resolve(generated)),
                    Files.readAllBytes(dir.resolve("relocated scalar %").resolve(generated)), generated);
        assertTrue(Collections.disjoint(scalarInventory.keySet(), jarClassDigests(runtime).keySet()));
        var scalarExpected = Files.readString(dir.resolve("boxed.out"));
        assertEquals(41, scalarExpected.lines().count());
        assertBatchExit(scalarExpected, verifiedClasses(scalarClasses, runtime));
        assertBatchExit(scalarExpected, registeredLaunch(scalarClasses, runtime.toString()));

        var cp = String.join(File.pathSeparator, runtime.toString(), producer.toString(), consumer.toString());
        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(String.join(File.pathSeparator,
                cp, scalarClasses.toString(), numberLibrary.toString(), floatProducer.toString(), floatConsumer.toString()),
                observer, numberObserver, floatObserver));
        var adapter = dir.resolve("adapter");
        var adapterClass = "replay/FloatWitness.class";
        copyReplayClass(dir.resolve("observer"), adapter, adapterClass);
        verifyFloatReplayAdapter(Files.readAllBytes(adapter.resolve(adapterClass)));

        var sources = List.of(mapSource, combinedSource, floatSource, byteSource, numericSource, replaySource);
        var compiled = compileNumericReplay("byte-combined", runtime, sources, adapter);
        assertEquals(0, compiled.exit, compiled.err);
        var classes = dir.resolve("byte-combined/classes");
        var originalClasses = directoryClassDigests(classes);
        verifyNumericReplayBytecode(classes);

        copyReplayLauncher(runtime, scalarClasses, classes);
        var dependencies = List.of(producer, consumer, floatProducer, floatConsumer);
        for (var dependency : dependencies) copyReplayLibrary(dependency, classes);
        copyReplayClass(adapter, classes, adapterClass);
        copyReplayClass(dir.resolve("observer"), classes, "ByteSingletonObserver.class");
        var app = runtime.resolveSibling("combined.jar");
        assertBatchExit("", packFixture(app.toString(), classes.toString()));
        var packaged = jarClassDigests(app);
        assertEquals(directoryClassDigests(classes), packaged);
        assertTrue(packaged.entrySet().containsAll(originalClasses.entrySet()));
        assertTrue(Collections.disjoint(packaged.keySet(), jarClassDigests(runtime).keySet()));
        for (var dependency : dependencies)
            assertTrue(packaged.entrySet().containsAll(jarClassDigests(dependency).entrySet()));

        var scalarApp = runtime.resolveSibling("scalar.jar");
        assertBatchExit("", packFixture(scalarApp.toString(), scalarClasses.toString()));
        assertEquals(scalarInventory, jarClassDigests(scalarApp));
        assertBatchExit(scalarExpected, verifiedClasses(scalarApp, runtime));
        assertBatchExit(scalarExpected, registeredLaunch(scalarApp, runtime.toString()));
        var expected = new StringBuilder();
        for (var oracle : oracles) expected.append(Files.readString(dir.resolve(oracle)));
        assertEquals(55, expected.toString().lines().count());
        expected.append(Files.readString(dir.resolve(numericOracle)));
        assertEquals(65, expected.toString().lines().count());
        expected.append(Files.readString(dir.resolve(replayOracle)));
        assertEquals(70, expected.toString().lines().count());
        for (var application : List.of(classes, app)) {
            assertBatchExit(expected.toString(), verifiedFloatReplay(application, runtime, false));
            assertBatchExit(expected.toString(), verifiedFloatReplay(application, runtime, true));
        }
        assertBatchExit("independent Byte Singleton transport preserves payload, descriptors and Finished\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        String.join(File.pathSeparator, "observer", cp, app.toString()), "ByteSingletonObserver",
                        runtime.toString(), producer.toString(), consumer.toString(), app.toString())));

        assertBatchExit("linked numeric defaults and distinct exponent dispatch\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        String.join(File.pathSeparator, "observer", numberLibrary.toString(), runtime.toString()),
                        "NumberProtocolObserver", runtime.toString(), numberLibrary.toString())));
        verifyNumberProtocolRefusals(runtime, numberLibrary, numberRoot, numberSource);

        var appDigest = sha256(Files.readAllBytes(app));
        var scalarDigest = sha256(Files.readAllBytes(scalarApp));
        var runtimeDigest = sha256(Files.readAllBytes(runtime));
        verifyNumericReplayRefusals(runtime, app, adapter, sources);
        assertEquals(appDigest, sha256(Files.readAllBytes(app)));
        assertEquals(scalarDigest, sha256(Files.readAllBytes(scalarApp)));
        assertEquals(runtimeDigest, sha256(Files.readAllBytes(runtime)));
        assertEquals(packaged, directoryClassDigests(classes));
        assertEquals(scalarInventory, directoryClassDigests(scalarClasses));

        var bad = root + "/byteconsumer/Wrong.ceylon";
        Files.writeString(dir.resolve(bad), """
                shared class Wrong() {
                    shared Singleton<Byte> mismatch(Singleton<Float> item) => item;
                    shared Integer wrongCursor(Iterator<Integer> cursor) => Consumer().signedPull(cursor);
                }
                """);
        var rejected = command("--library", "--source-root", root, "--out", "bad.jar", "--language-runtime",
                runtime.toString(), consumerSource, bad);
        assertEquals(1, rejected.exit, rejected.err);
        for (int line : new int[] {2, 3})
            assertTrue(rejected.err.lines().anyMatch(error -> error.contains("Wrong.ceylon:" + line + ":")
                    && error.contains("assignable")), rejected.err);
        assertFalse(Files.exists(dir.resolve("bad.jar")));
        Files.writeString(dir.resolve(bad), """
                shared class Wrong() satisfies Iterator<Byte> {
                    shared actual Byte|Finished next() => finished;
                }
                """);
        var privateCursor = command("--library", "--source-root", root, "--out", "bad.jar", "--language-runtime",
                runtime.toString(), bad);
        assertEquals(1, privateCursor.exit, privateCursor.err);
        assertTrue(privateCursor.err.contains("requires the runtime Singleton cursor"), privateCursor.err);
        assertFalse(Files.exists(dir.resolve("bad.jar")));
    }

    private void verifyNumberProtocolRefusals(Path runtime, Path library, String root, String source) throws Exception {
        var wrong = root + "/witness/Wrong.ceylon";
        Files.writeString(dir.resolve(wrong), """
                shared abstract class WrongSelf() satisfies Number<Step> {}
                shared class Wrong() {
                    shared Step wrongArgument(Exponentiable<Step,Count> number, Step exponent) => number.power(exponent);
                }
                """);
        var rejected = command("--library", "--source-root", root, "--out", "refused-number.jar",
                "--language-runtime", runtime.toString(), source, wrong);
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
        var primitiveExponent = command("--library", "--source-root", root, "--out", "refused-number.jar",
                "--language-runtime", runtime.toString(), wrong);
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
        assertTrue(refused.err.contains("entry fingerprint mismatch: " + exponentiable), refused.err);
        assertFalse(Files.exists(dir.resolve("refused-number.jar")));
        assertEquals(digest, sha256(Files.readAllBytes(library)));
    }

    private static void verifyNumberProtocolBytecode(Path runtime, Path library) throws Exception {
        var signature = java.lang.classfile.Attributes.signature();
        var selfSlot = "(Ljava/lang/Object;)Ljava/lang/Object;";
        var compareSlot = "(Ljava/lang/Object;)Lceylon/language/Comparison;";
        try (var jar = new JarFile(runtime.toFile()); var witness = new JarFile(library.toFile())) {
            var protocols = Map.of(
                    "Multiplicable", "<Other:Ljava/lang/Object;:Lceylon/language/Multiplicable<TOther;>;>Ljava/lang/Object;",
                    "Numeric", "<Other:Ljava/lang/Object;:Lceylon/language/Numeric<TOther;>;>Ljava/lang/Object;"
                            + "Lceylon/language/Invertible<TOther;>;Lceylon/language/Multiplicable<TOther;>;",
                    "Number", "<Other:Ljava/lang/Object;:Lceylon/language/Number<TOther;>;>Ljava/lang/Object;"
                            + "Lceylon/language/Numeric<TOther;>;Lceylon/language/Comparable<TOther;>;",
                    "Exponentiable", "<This:Ljava/lang/Object;:Lceylon/language/Exponentiable<TThis;TOther;>;"
                            + "Other:Ljava/lang/Object;:Lceylon/language/Numeric<TOther;>;>Ljava/lang/Object;Lceylon/language/Numeric<TThis;>;");
            for (var protocol : protocols.entrySet()) {
                var model = ClassFile.of().parse(jarBytes(jar, "ceylon/language/" + protocol.getKey() + ".class"));
                assertEquals(protocol.getValue(), model.findAttribute(signature).orElseThrow().signature().stringValue());
                var slots = model.methods().stream()
                        .map(method -> method.methodName().stringValue() + method.methodType().stringValue()).toList();
                var expected = switch (protocol.getKey()) {
                    case "Multiplicable" -> List.of("times" + selfSlot);
                    case "Numeric" -> List.of("divided" + selfSlot);
                    case "Exponentiable" -> List.of("power" + selfSlot);
                    case "Number" -> List.of("$ceylon$language$Number$impl()Lceylon/language/Number$impl;",
                            "getMagnitude()Ljava/lang/Object;", "getSign()J", "getPositive()Z", "getNegative()Z",
                            "getFractionalPart()Ljava/lang/Object;", "getWholePart()Ljava/lang/Object;",
                            "timesInteger(J)Ljava/lang/Object;", "plusInteger(J)Ljava/lang/Object;",
                            "powerOfInteger(J)Ljava/lang/Object;", "compare" + compareSlot);
                    default -> throw new AssertionError(protocol);
                };
                assertEquals(new HashSet<>(expected), new HashSet<>(slots));
                if (protocol.getKey().equals("Exponentiable"))
                    assertEquals("(TOther;)TThis;", model.methods().getFirst().findAttribute(signature).orElseThrow()
                            .signature().stringValue());
            }
            var companion = jarBytes(jar, "ceylon/language/Number$impl.class");
            assertEquals(List.of("ceylon/language/Invertible.minus" + selfSlot, "ceylon/language/Number.getPositive()Z",
                    "ceylon/language/Number.getNegative()Z"), interfaceCalls(companion, "compare"));
            assertTrue(invokedMembers(companion).containsAll(List.of("ceylon/language/larger_.get_()Lceylon/language/larger_;", "ceylon/language/smaller_.get_()Lceylon/language/smaller_;",
                    "ceylon/language/equal_.get_()Lceylon/language/equal_;")));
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
            var provenance = jarText(jar, "META-INF/ceylon-fenix/library-sources.tsv");
            for (var owner : protocols.keySet())
                assertTrue(provenance.lines().anyMatch(row -> row.endsWith("\tlanguage/src/ceylon/language/"
                        + owner + ".ceylon")), provenance);
        }
    }

    private static byte[] jarBytes(JarFile jar, String entry) throws IOException {
        try (var input = jar.getInputStream(jar.getJarEntry(entry))) {
            return input.readAllBytes();
        }
    }

    private static void copyReplayLauncher(Path runtime, Path scalarClasses, Path combinedClasses) throws Exception {
        var pkg = "org/eclipse/ceylon/fenix/generated/";
        var launchers = List.of("RegisteredProgram.class", "RegisteredProgram$ArtifactLoader.class",
                "RegisteredProgram$Fingerprint.class", "RegisteredProgram$ModuleFacts.class",
                "RegisteredProgram$OpenEntry.class", "RegisteredProgram$Registration.class", "RegisteredProgram$VerifiedEntries.class")
                .stream().map(name -> pkg + name).toList();
        assertEquals(Set.copyOf(launchers), directoryClassDigests(scalarClasses).keySet().stream()
                .filter(name -> name.startsWith(pkg + "RegisteredProgram")).collect(java.util.stream.Collectors.toSet()));
        assertTrue(directoryClassDigests(combinedClasses).keySet().stream()
                .noneMatch(name -> name.startsWith(pkg + "RegisteredProgram")));
        var launcher = ClassFile.of().parse(scalarClasses.resolve(launchers.getFirst()));
        var fingerprint = launcher.fields().stream().filter(field -> field.fieldName().equalsString("EXPECTED_INDEX"))
                .findFirst().orElseThrow().findAttribute(java.lang.classfile.Attributes.constantValue()).orElseThrow().constant();
        var indexSize = launcher.fields().stream().filter(field -> field.fieldName().equalsString("EXPECTED_INDEX_SIZE"))
                .findFirst().orElseThrow().findAttribute(java.lang.classfile.Attributes.constantValue()).orElseThrow().constant();
        try (var jar = new JarFile(runtime.toFile())) {
            var index = jarBytes(jar, "META-INF/ceylon-fenix/library-entries.tsv");
            assertEquals(sha256(index),
                    ((java.lang.classfile.constantpool.StringEntry) fingerprint).stringValue());
            assertEquals(index.length, ((java.lang.classfile.constantpool.IntegerEntry) indexSize).intValue());
        }
        for (var name : launchers) copyReplayClass(scalarClasses, combinedClasses, name);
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

    private Run verifiedFloatReplay(Path application, Path runtime, boolean registered) throws Exception {
        var cp = registered ? application.toString() : application + File.pathSeparator + runtime;
        var args = new ArrayList<>(List.of("-Dfenix.replay.application=" + application, "-Dfenix.replay.runtime=" + runtime,
                "-Dfenix.replay.registered=" + registered, "--limit-modules", "java.base", "-Xverify:all", "-cp", cp,
                "org.eclipse.ceylon.fenix.generated." + (registered ? "RegisteredProgram" : "Program")));
        if (registered) args.add(runtime.toString());
        return process("java", args);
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
        var arguments = new ArrayList<>(List.of("--out", output, "--entry", "combinedFloat", "--language-runtime", runtime.toString()));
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

        var adapter = Files.readAllBytes(generated.resolve("Program$$byteBox.class"));
        var protocolSlots = entryCalls.stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE)
                .filter(call -> call.owner().asInternalName().startsWith("org/eclipse/ceylon/fenix/generated/Program$"))
                .flatMap(call -> interfaceCalls(adapter, call.name().stringValue()).stream()).toList();
        assertEquals(List.of("ceylon/language/Binary.set(JZ)Ljava/lang/Object;",
                "ceylon/language/Binary.set(JZ)Ljava/lang/Object;", "ceylon/language/Binary.clear(J)Ljava/lang/Object;",
                "ceylon/language/Binary.xor(Ljava/lang/Object;)Ljava/lang/Object;",
                "ceylon/language/Invertible.minus(Ljava/lang/Object;)Ljava/lang/Object;",
                "ceylon/language/Ordinal.getSuccessor()Ljava/lang/Object;",
                "ceylon/language/Ordinal.getPredecessor()Ljava/lang/Object;"), protocolSlots);
    }

    private void verifyNumericReplayRefusals(Path runtime, Path app, Path adapter, List<String> sources) throws Exception {
        String byteOwner = "ceylon/language/Byte.class";
        String binding = "META-INF/ceylon-fenix/byte-singleton-bindings.tsv";
        String indexPath = "META-INF/ceylon-fenix/library-entries.tsv";
        var duplicateRoot = dir.resolve("duplicate");
        var duplicate = duplicateRoot.resolve(byteOwner);
        Files.createDirectories(duplicate.getParent());
        String index;
        try (var archive = new JarFile(runtime.toFile());
                var owner = archive.getInputStream(archive.getJarEntry(byteOwner));
                var indexEntry = archive.getInputStream(archive.getJarEntry(indexPath))) {
            Files.copy(owner, duplicate);
            index = new String(indexEntry.readAllBytes(), UTF_8);
        }
        var conflict = compileNumericReplay("refused", runtime, sources, adapter, duplicateRoot);
        assertEquals(2, conflict.exit, conflict.err);
        assertTrue(conflict.err.contains("duplicate!ceylon/language/Byte.class")
                && conflict.err.contains("Reserved binary package: ceylon.language"), conflict.err);
        assertFalse(Files.exists(dir.resolve("refused")));

        var missing = dir.resolve("missing-byte.jar");
        var changed = dir.resolve("changed-byte.jar");
        var changedBinding = dir.resolve("changed-binding.jar");
        var forged = dir.resolve("reindexed-binding.jar");
        byte[] substituted = {0};
        rewriteRuntime(runtime, missing, byteOwner, null);
        rewriteRuntime(runtime, changed, byteOwner, substituted);
        rewriteRuntime(runtime, changedBinding, binding, substituted);
        var bindingRow = index.lines().filter(row -> row.startsWith(binding + "\t")).findFirst().orElseThrow();
        rewriteRuntime(changedBinding, forged, indexPath,
                index.replace(bindingRow, binding + "\t1\t" + sha256(substituted)).getBytes(UTF_8));
        for (var failure : Map.of(missing, byteOwner, changed, "entry fingerprint mismatch: " + byteOwner,
                changedBinding, "entry fingerprint mismatch: " + binding, forged, "entry fingerprint mismatch: " + binding).entrySet()) {
            var denied = compileNumericReplay("refused", failure.getKey(), sources, adapter);
            assertEquals(2, denied.exit, denied.err);
            assertTrue(denied.err.contains(failure.getValue()), denied.err);
            assertFalse(Files.exists(dir.resolve("refused")));
        }
        assertRegistrationRefused(registeredLaunch(app, forged.toString()), "entry index fingerprint mismatch");

        var floatOwner = "ceylon/language/Float.class";
        var aggregateBinding = "META-INF/ceylon-fenix/float-aggregate-bindings.tsv";
        var missingFloat = dir.resolve("missing-float.jar");
        var changedAggregate = dir.resolve("changed-aggregate.jar");
        rewriteRuntime(runtime, missingFloat, floatOwner, null);
        rewriteRuntime(runtime, changedAggregate, aggregateBinding, substituted);
        for (var failure : Map.of(missingFloat, "[" + floatOwner + "]",
                changedAggregate, "entry fingerprint mismatch: " + aggregateBinding).entrySet()) {
            var invalid = failure.getKey();
            var cause = failure.getValue();
            var denied = compileNumericReplay("refused", invalid, sources, adapter);
            assertEquals(2, denied.exit, denied.err);
            assertEquals("", denied.out, denied.err);
            assertTrue(denied.err.contains(invalid.toString()) && denied.err.contains(cause), denied.err);
            assertFalse(Files.exists(dir.resolve("refused")));
            assertRegistrationRefused(registeredLaunch(app, invalid.toString()), cause);
        }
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
        String root = "additive-protocols";
        String source = root + "/witness/Step.ceylon";
        String observer = root + "/AdditiveObserver.java";
        for (var name : List.of(source, observer)) {
            var target = dir.resolve(name);
            Files.createDirectories(target.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(input, target);
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated runtime")).resolve("language.jar");
        copyRuntimeFixture(runtime);
        var made = compileFixture("--library", "--source-root", root, "--out", "witness.jar", "--language-runtime",
                runtime.toString(), source);
        assertEquals(0, made.exit, made.err);
        var witness = dir.resolve("witness.jar");
        assertEquals(Set.of("witness/Step.class"), jarClassDigests(witness).keySet());
        try (var jar = new JarFile(witness.toFile()); var language = new JarFile(runtime.toFile())) {
            var step = jar.getInputStream(jar.getJarEntry("witness/Step.class")).readAllBytes();
            String subtract = "ceylon/language/Invertible.minus(Ljava/lang/Object;)Ljava/lang/Object;";
            for (var method : List.of("subtract", "subtractSelf", "operator"))
                assertEquals(List.of(subtract), interfaceCalls(step, method));
            assertEquals(List.of("ceylon/language/Summable.plus(Ljava/lang/Object;)Ljava/lang/Object;"),
                    interfaceCalls(step, "add"));
            assertEquals(List.of("ceylon/language/Invertible.getNegated()Ljava/lang/Object;"),
                    interfaceCalls(step, "negateThrough"));
            var companion = language.getInputStream(language.getJarEntry("ceylon/language/Invertible$impl.class")).readAllBytes();
            assertEquals(List.of("ceylon/language/Invertible.getNegated()Ljava/lang/Object;",
                    "ceylon/language/Invertible.plus(Ljava/lang/Object;)Ljava/lang/Object;"),
                    interfaceCalls(companion, "minus"));
        }
        var cp = String.join(File.pathSeparator, runtime.toString(), witness.toString());
        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(cp, observer));
        assertBatchExit("""
                right
                right.negated
                left.plus
                right
                right.negated
                left.plus
                left
                right
                right.negated
                left.plus
                right.negated
                left.plus
                left.plus
                left.negated
                left.negated
                independent additive dispatch
                """, process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                cp + File.pathSeparator + "observer", "AdditiveObserver")));

        var bad = root + "/witness/Wrong.ceylon";
        Files.writeString(dir.resolve(bad), """
                shared class Wrong() satisfies Summable<Step> {
                    shared actual Step plus(Step other) => other;
                }
                shared class Projection() {
                    shared Summable<out Step> projected(Step item) => item;
                }
                """);
        var wrong = command("--library", "--source-root", root, "--out", "wrong-self.jar",
                "--language-runtime", runtime.toString(), source, bad);
        assertEquals(1, wrong.exit, wrong.err);
        assertTrue(wrong.err.contains("Wrong.ceylon:1:") && wrong.err.contains("Step"), wrong.err);
        assertFalse(Files.exists(dir.resolve("wrong-self.jar")));
        Files.writeString(dir.resolve(bad), """
                shared class Projection() {
                    shared Summable<out Step> projected(Step item) => item;
                }
                """);
        var projection = command("--library", "--source-root", root, "--out", "wrong-self.jar",
                "--language-runtime", runtime.toString(), source, bad);
        assertEquals(1, projection.exit, projection.err);
        assertTrue(projection.err.contains("Wrong.ceylon:2:")
                && projection.err.contains("exact source-library self type"), projection.err);
        assertFalse(Files.exists(dir.resolve("wrong-self.jar")));

        String invertible = "ceylon/language/Invertible.class";
        byte[] wrongDescriptor = ClassFile.of().build(ClassDesc.of("ceylon.language.Invertible"), owner ->
                owner.withFlags(ClassFile.ACC_PUBLIC | ClassFile.ACC_ABSTRACT | ClassFile.ACC_INTERFACE)
                        .withMethod("minus", MethodTypeDesc.of(ConstantDescs.CD_int, ConstantDescs.CD_Object),
                                ClassFile.ACC_PUBLIC | ClassFile.ACC_ABSTRACT, method -> {}));
        var altered = dir.resolve("altered.jar");
        rewriteRuntime(runtime, altered, invertible, wrongDescriptor);
        var incompatible = command("--library", "--source-root", root, "--out", "incompatible.jar",
                "--language-runtime", altered.toString(), source);
        assertEquals(2, incompatible.exit, incompatible.err);
        assertTrue(incompatible.err.contains("entry fingerprint mismatch: " + invertible), incompatible.err);
        assertFalse(Files.exists(dir.resolve("incompatible.jar")));
    }

    @Test void linksOriginalBinaryDefaultsAcrossIndependentArtifacts() throws Exception {
        String root = "binary-protocol";
        String source = root + "/witness/Bit.ceylon";
        String observer = root + "/BinaryObserver.java";
        for (var name : List.of(source, observer)) {
            var target = dir.resolve(name);
            Files.createDirectories(target.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(input, target);
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated runtime")).resolve("language.jar");
        copyRuntimeFixture(runtime);
        var made = compileFixture("--library", "--source-root", root, "--out", "witness.jar", "--language-runtime",
                runtime.toString(), source);
        assertEquals(0, made.exit, made.err);
        var witness = dir.resolve("witness.jar");
        assertEquals(Set.of("witness/Bit.class"), jarClassDigests(witness).keySet());
        String prefix = "ceylon/language/Binary.";
        String binaryEntry = "ceylon/language/Binary.class";
        String erasedResult = "Ljava/lang/Object;";
        String set = "set(JZ)" + erasedResult;
        byte[] binary;
        try (var jar = new JarFile(witness.toFile()); var language = new JarFile(runtime.toFile())) {
            var bit = jar.getInputStream(jar.getJarEntry("witness/Bit.class")).readAllBytes();
            binary = language.getInputStream(language.getJarEntry(binaryEntry)).readAllBytes();
            for (var method : List.of("clearSelf", "clearThrough"))
                assertEquals(List.of(prefix + "clear(J)" + erasedResult), interfaceCalls(bit, method));
            for (var method : List.of("setSelf", "omitted"))
                assertEquals(List.of(prefix + "set(J)" + erasedResult), interfaceCalls(bit, method));
            assertEquals(List.of(prefix + set), interfaceCalls(bit, "explicit"));
            assertEquals(List.of(prefix + "get(J)Z"), interfaceCalls(bit, "readSlot"));
            assertEquals(List.of(prefix + "xor(Ljava/lang/Object;)" + erasedResult), interfaceCalls(bit, "selfSlot"));
            var companion = language.getInputStream(language.getJarEntry("ceylon/language/Binary$impl.class")).readAllBytes();
            assertEquals(List.of(prefix + set), interfaceCalls(companion, "clear"));
            var omitted = ClassFile.of().parse(binary).methods().stream()
                    .filter(method -> method.methodName().equalsString("set") && method.methodType().equalsString("(J)" + erasedResult))
                    .findFirst().orElseThrow();
            assertEquals(List.of(prefix + "set$bit(J)Z", prefix + set),
                    omitted.code().orElseThrow().elementStream().filter(InvokeInstruction.class::isInstance)
                            .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList());
        }
        var cp = String.join(File.pathSeparator, runtime.toString(), witness.toString());
        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(cp, observer));
        assertBatchExit("""
                index
                set.false
                index
                set.true
                receiver
                index
                set.false
                receiver
                index
                provider
                set.true
                receiver
                index
                bit
                set.false
                receiver
                index
                provider
                set.true
                set.false
                set.true
                independent Binary defaults
                """, process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                cp + File.pathSeparator + "observer", "BinaryObserver")));

        var published = Files.readAllBytes(witness);
        var classFile = ClassFile.of();
        var model = classFile.parse(binary);
        for (var name : List.of("set", "set$bit")) {
            boolean provider = name.equals("set$bit");
            String descriptor = provider ? "(J)Z" : "(JZ)" + erasedResult;
            var changed = classFile.transformClass(model, (owner, element) -> {
                if (!(element instanceof MethodModel method) || !method.methodName().equalsString(name)
                        || !method.methodType().equalsString(descriptor)) {
                    owner.with(element);
                } else if (provider) {
                    owner.withMethodBody(name, MethodTypeDesc.of(ConstantDescs.CD_long, ConstantDescs.CD_long),
                            ClassFile.ACC_PUBLIC, code -> code.lconst_0().lreturn());
                } else {
                    owner.withMethod(name, MethodTypeDesc.of(ConstantDescs.CD_Object, ConstantDescs.CD_long, ConstantDescs.CD_long),
                            ClassFile.ACC_PUBLIC | ClassFile.ACC_ABSTRACT, ignored -> {});
                }
            });
            var altered = dir.resolve(name + "-altered.jar");
            rewriteRuntime(runtime, altered, binaryEntry, changed);
            var incompatible = command("--library", "--source-root", root, "--out", "incompatible.jar",
                    "--language-runtime", altered.toString(), source);
            assertEquals(2, incompatible.exit, incompatible.err);
            assertTrue(incompatible.err.contains("entry fingerprint mismatch: " + binaryEntry), incompatible.err);
            assertFalse(Files.exists(dir.resolve("incompatible.jar")));
            assertArrayEquals(published, Files.readAllBytes(witness));
        }
    }

    @Test void linkedSelfProtocolsKeepNamedArgumentOrderAcrossArtifacts() throws Exception {
        var sourceRoot = Files.createDirectory(dir.resolve("source"));
        var packageRoot = Files.createDirectory(sourceRoot.resolve("witness"));
        var source = packageRoot.resolve("Toggle.ceylon");
        Files.writeString(source, """
                import ceylon.language { Bits=Binary, Positions=Ordinal, Inverse=Invertible }
                shared class Toggle(shared Boolean selected) satisfies Bits<Toggle> {
                    shared actual Toggle not => Toggle(!selected);
                    shared actual Toggle leftLogicalShift(Integer count) => this;
                    shared actual Toggle rightLogicalShift(Integer count) => this;
                    shared actual Toggle rightArithmeticShift(Integer count) => this;
                    shared actual Toggle and(Toggle other) => other;
                    shared actual Toggle or(Toggle other) => this;
                    shared actual Toggle xor(Toggle other) => other;
                    shared actual Boolean get(Integer position) => selected;
                    shared actual Toggle flip(Integer position) => not;
                    shared actual Toggle set(Integer position, Boolean enabled) {
                        print(enabled);
                        return Toggle(enabled);
                    }
                    Bits<Toggle> receiving(Bits<Toggle> view) { print("receiver"); return view; }
                    Boolean flag() { print("flag"); return false; }
                    Integer position() { print("position"); return 0; }
                    shared Toggle explicit(Bits<Toggle> view)
                            => receiving(view).set { bit = flag(); index = position(); };
                    shared Toggle inherited(Bits<Toggle> view)
                            => receiving(view).set { index = position(); };
                }
                shared class Counter(shared Integer stored) satisfies Positions<Counter> {
                    shared actual Counter successor => Counter(stored + 1);
                    shared actual Counter predecessor => Counter(stored - 1);
                    shared Counter step(Positions<Counter> view) => view.successor;
                }
                shared class Ledger(shared Integer amount) satisfies Inverse<Ledger> {
                    shared actual Ledger plus(Ledger other) => Ledger(amount + other.amount);
                    shared actual Ledger negated => Ledger(-amount);
                    shared actual Ledger minus(Ledger other) => Ledger(27);
                    shared Ledger through(Inverse<Ledger> left, Ledger other) => left.minus(other);
                }
                """);
        var runtime = dir.resolve("language.jar");
        copyRuntimeFixture(runtime);
        var artifact = dir.resolve("witness.jar");
        var compiled = compileFixture("--library", "--source-root", sourceRoot.toString(), "--out", artifact.toString(),
                "--language-runtime", runtime.toString(), source.toString());
        assertEquals(0, compiled.exit, compiled.err);
        assertEquals(Set.of("witness/Toggle.class", "witness/Counter.class", "witness/Ledger.class"),
                jarClassDigests(artifact).keySet());
        try (var jar = new JarFile(artifact.toFile())) {
            var toggle = jarBytes(jar, "witness/Toggle.class");
            var counter = jarBytes(jar, "witness/Counter.class");
            assertEquals(List.of("ceylon/language/Binary.set(JZ)Ljava/lang/Object;"), interfaceCalls(toggle, "explicit"));
            assertEquals(List.of("ceylon/language/Binary.set(J)Ljava/lang/Object;"), interfaceCalls(toggle, "inherited"));
            assertEquals(List.of("ceylon/language/Ordinal.getSuccessor()Ljava/lang/Object;"), interfaceCalls(counter, "step"));
        }
        Files.writeString(dir.resolve("ProtocolObserver.java"), """
                import witness.Counter;
                import witness.Ledger;
                import witness.Toggle;
                import ceylon.language.Invertible;
                public class ProtocolObserver {
                    public static void main(String[] args) {
                        var toggle = new Toggle(true);
                        if (toggle.explicit(toggle).getSelected() || !toggle.inherited(toggle).getSelected())
                            throw new AssertionError("Wrong explicit or default Boolean");
                        var counter = new Counter(4);
                        if (counter.step(counter).getStored() != 5)
                            throw new AssertionError("Wrong Ordinal refinement");
                        var ledger = new Ledger(9);
                        if (ledger.through(ledger, ledger).getAmount() != 27
                                || ledger.through(new Adjustment(), ledger).getAmount() != 34)
                            throw new AssertionError("Wrong typed minus refinement");
                    }
                    private static final class Adjustment implements Invertible<Ledger> {
                        public Ledger plus(Ledger other) { throw new AssertionError("Unexpected plus"); }
                        public Ledger getNegated() { throw new AssertionError("Unexpected negated"); }
                        @Override public Ledger minus(Ledger other) { return new Ledger(34); }
                    }
                }
                """);
        Files.createDirectory(dir.resolve("empty"));
        var cp = runtime + File.pathSeparator + artifact;
        assertBatchExit("", compileObserver(cp, "ProtocolObserver.java"));
        assertBatchExit("receiver\nflag\nposition\nfalse\nreceiver\nposition\ntrue\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        cp + File.pathSeparator + "observer", "ProtocolObserver")));
    }

    @Test void linksOriginalByteOwnerAndPreservesPrivateScalarCarriers() throws Exception {
        String root = "boxed-byte";
        String edgeSource = root + "/edges.ceylon";
        String observer = root + "/ByteObserver.java";
        for (var name : List.of(edgeSource, root + "/edges.out", observer, "boxed.ceylon", "boxed.out")) {
            var target = dir.resolve(name);
            Files.createDirectories(target.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(input, target);
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated runtime")).resolve("language.jar");
        copyRuntimeFixture(runtime);
        assertTrue(jarClassDigests(runtime).containsKey("ceylon/language/Byte.class"));

        var scalar = compileFixture("--out", "scalar", "--entry", "run", "--language-runtime", runtime.toString(), "boxed.ceylon");
        assertEquals(0, scalar.exit, scalar.err);
        var scalarClasses = dir.resolve("scalar/classes");
        var inventory = directoryClassDigests(scalarClasses);
        assertTrue(Collections.disjoint(inventory.keySet(), jarClassDigests(runtime).keySet()));
        assertTrue(inventory.keySet().stream().noneMatch(path -> path.contains("$byteBox") || path.endsWith("/ByteValue.class")),
                inventory::toString);
        var programPath = "org/eclipse/ceylon/fenix/generated/Program.class";
        var calls = invokedMembers(Files.readAllBytes(scalarClasses.resolve(programPath)));
        assertTrue(calls.contains("ceylon/language/Byte.toString(B)Ljava/lang/String;"));
        var scalarExpected = Files.readString(dir.resolve("boxed.out"));
        assertEquals(41, scalarExpected.lines().count());
        assertBatchExit(scalarExpected, verifiedClasses(scalarClasses, runtime));
        assertBatchExit(scalarExpected, registeredLaunch(scalarClasses, runtime.toString()));

        var linked = command("--out", "linked", "--entry", "run", "--language-runtime", runtime.toString(), edgeSource);
        assertEquals(0, linked.exit, linked.err);
        var linkedClasses = dir.resolve("linked/classes");
        var linkedInventory = directoryClassDigests(linkedClasses);
        assertTrue(Collections.disjoint(linkedInventory.keySet(), jarClassDigests(runtime).keySet()));
        var byteMethods = invokedMembers(Files.readAllBytes(linkedClasses.resolve(programPath)));
        assertTrue(byteMethods.containsAll(List.of("ceylon/language/Byte.set(BJ)B", "ceylon/language/Byte.set(BJZ)B",
                "ceylon/language/Byte.instance(B)Lceylon/language/Byte;", "ceylon/language/Byte.equals(BLjava/lang/Object;)Z",
                "ceylon/language/Integer.equals(JLjava/lang/Object;)Z", "ceylon/language/Float.equals(DLjava/lang/Object;)Z")),
                byteMethods::toString);
        var adapter = linkedClasses.resolve("org/eclipse/ceylon/fenix/generated/Program$$byteBox.class");
        var adapterBytes = Files.readAllBytes(adapter);
        var slots = instructions(adapterBytes).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).filter(call -> call.opcode() == Opcode.INVOKEINTERFACE)
                .map(CompileCommandTest::memberKey).collect(java.util.stream.Collectors.toSet());
        assertTrue(slots.containsAll(List.of("ceylon/language/Binary.set(JZ)Ljava/lang/Object;",
                "ceylon/language/Binary.clear(J)Ljava/lang/Object;", "ceylon/language/Binary.xor(Ljava/lang/Object;)Ljava/lang/Object;",
                "ceylon/language/Summable.plus(Ljava/lang/Object;)Ljava/lang/Object;", "ceylon/language/Invertible.minus(Ljava/lang/Object;)Ljava/lang/Object;",
                "ceylon/language/Ordinal.getSuccessor()Ljava/lang/Object;", "ceylon/language/Ordinal.getPredecessor()Ljava/lang/Object;",
                "ceylon/language/Enumerable.offset(Ljava/lang/Object;)J")), slots::toString);
        assertTrue(invokedMembers(adapterBytes).containsAll(List.of(
                "ceylon/language/Byte.instance(B)Lceylon/language/Byte;", "ceylon/language/Byte.byteValue()B")));
        var expected = Files.readString(dir.resolve(root + "/edges.out"));
        assertBatchExit(expected, verifiedClasses(linkedClasses, runtime));
        assertBatchExit(expected, registeredLaunch(linkedClasses, runtime.toString()));

        var embedded = command("--out", "embedded", "--entry", "run", edgeSource);
        assertEquals(0, embedded.exit, embedded.err);
        var embeddedClasses = dir.resolve("embedded/classes");
        var embeddedInventory = directoryClassDigests(embeddedClasses);
        assertTrue(embeddedInventory.keySet().containsAll(List.of("ceylon/language/Byte.class",
                "org/eclipse/ceylon/fenix/runtime/ByteValue.class")));
        assertBatchExit(expected, verifiedClasses(embeddedClasses, null));

        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(runtime.toString(), observer));
        assertBatchExit("native Byte verified across 256 carriers\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        runtime + File.pathSeparator + "observer", "ByteObserver")));

        String byteEntry = "ceylon/language/Byte.class";
        var parser = ClassFile.of();
        byte[] alteredByte;
        try (var jar = new JarFile(runtime.toFile())) {
            var owner = parser.parse(jar.getInputStream(jar.getJarEntry(byteEntry)).readAllBytes());
            alteredByte = parser.transformClass(owner, (builder, element) -> {
                if (element instanceof MethodModel method && method.methodName().equalsString("instance")
                        && method.methodType().equalsString("(B)Lceylon/language/Byte;"))
                    builder.withMethodBody("instance", MethodTypeDesc.of(ClassDesc.of("ceylon.language.Byte"), ConstantDescs.CD_int),
                            ClassFile.ACC_PUBLIC | ClassFile.ACC_STATIC, code -> code.aconst_null().areturn());
                else builder.with(element);
            });
        }
        var alteredRuntime = dir.resolve("altered-byte.jar");
        rewriteRuntime(runtime, alteredRuntime, byteEntry, alteredByte);
        var refused = command("--out", "refused", "--entry", "run", "--language-runtime", alteredRuntime.toString(), edgeSource);
        assertEquals(2, refused.exit, refused.err);
        assertTrue(refused.err.contains("entry fingerprint mismatch: " + byteEntry), refused.err);
        assertFalse(Files.exists(dir.resolve("refused")));
        var existing = command("--out", "linked", "--entry", "run", "--language-runtime", alteredRuntime.toString(), edgeSource);
        assertEquals(2, existing.exit, existing.err);
        assertEquals(linkedInventory, directoryClassDigests(linkedClasses));
        assertEquals(inventory, directoryClassDigests(scalarClasses));
    }

    private Run verifiedClasses(Path classes, Path runtime) throws Exception {
        var cp = runtime == null ? classes.toString() : classes + File.pathSeparator + runtime;
        return process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                cp, "org.eclipse.ceylon.fenix.generated.Program"));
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
        var erasedPower = "ceylon/language/Exponentiable.power(Ljava/lang/Object;)Ljava/lang/Object;";
        var producerMethods = ClassFile.of().parse(producerClass).methods();
        var asNumber = producerMethods.stream().filter(method -> method.methodName().equalsString("asNumber")).findFirst().orElseThrow();
        assertEquals("(D)Lceylon/language/Number<Lceylon/language/Float;>;", genericSignature(asNumber));
        var factoryCalls = methodInstructions(producerClass, "asNumber").stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey)
                .filter(call -> call.startsWith("ceylon/language/")).toList();
        assertEquals(List.of(factory), factoryCalls);
        assertEquals(List.of("ceylon/language/Number.getSign()J"), interfaceCalls(consumerClass, "sign"));
        assertEquals(List.of("ceylon/language/Number.getFractionalPart()Ljava/lang/Object;"), interfaceCalls(consumerClass, "fraction"));
        assertEquals(List.of(erasedPower), interfaceCalls(consumerClass, "powerOf"));
        assertEquals(List.of("ceylon/language/Number.getFractionalPart()Ljava/lang/Object;"),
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
            boolean complete = jar.getJarEntry("META-INF/ceylon-fenix/float-complete-owner.tsv") != null;
            if (!complete) assertEquals("Ljava/lang/Object;Lorg/eclipse/ceylon/fenix/runtime/NumericValue;"
                            + "Lorg/eclipse/ceylon/compiler/java/runtime/model/ReifiedType;"
                            + "Lceylon/language/Number<Lceylon/language/Float;>;"
                            + "Lceylon/language/Exponentiable<Lceylon/language/Float;Lceylon/language/Float;>;",
                    floating.findAttribute(Attributes.signature()).orElseThrow().signature().stringValue());
            var bridges = floating.methods().stream().filter(method -> method.flags().has(java.lang.reflect.AccessFlag.BRIDGE)).toList();
            assertEquals(complete ? 18 : 17, bridges.size());
            var bridge = bridges.stream().filter(method -> method.methodName().equalsString("power")).findFirst().orElseThrow();
            assertTrue(bridge.flags().has(java.lang.reflect.AccessFlag.SYNTHETIC));
            assertEquals("(Ljava/lang/Object;)Ljava/lang/Object;", bridge.methodType().stringValue());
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
                    || call.startsWith(descriptor + ".klass(") || call.startsWith(descriptor + ".nothing(")), bindings.toString());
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
                "ceylon/language/Iterator.next()Ljava/lang/Object;",
                "ceylon/language/Array.$listedFloats([Ljava/util/function/DoubleSupplier;)Lceylon/language/Iterable;"))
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

    private void verifyCompleteFloatAbi(Path runtime, Path empty) throws IOException, java.security.NoSuchAlgorithmException {
        var original = dir.resolve("Float.java");
        try (var input = LanguageLibraryBuilder.class.getResourceAsStream("/org/eclipse/ceylon/fenix/jvm/numeric/Float.complete")) {
            Files.copy(Objects.requireNonNull(input), original);
        }
        assertEquals("794a3575e4a277b7540829122a27a04b97b1fb246e602b9c12737cce397a755e", sha256(Files.readAllBytes(original)));
        var classes = Files.createDirectory(dir.resolve("original-float-owner"));
        try (var diagnostics = new ByteArrayOutputStream()) {
            assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, diagnostics, diagnostics,
                    "--release", "25", "-encoding", "UTF-8", "-proc:none", "-implicit:none", "-Xlint:unchecked", "-Werror",
                    "-sourcepath", empty.toString(), "--module-path", empty.toString(),
                    "-cp", runtime.toString(), "-d", classes.toString(), original.toString()), diagnostics.toString(UTF_8));
            assertEquals("", diagnostics.toString(UTF_8));
        }
        try (var jar = new JarFile(runtime.toFile())) {
            var upstream = ClassFile.of().parse(Files.readAllBytes(classes.resolve("ceylon/language/Float.class")));
            var actual = ClassFile.of().parse(jarBytes(jar, "ceylon/language/Float.class"));
            var signature = Attributes.signature();
            assertEquals(upstream.findAttribute(signature).orElseThrow().signature().stringValue(),
                    actual.findAttribute(signature).orElseThrow().signature().stringValue()
                            .replace("Lorg/eclipse/ceylon/fenix/runtime/NumericValue;", ""));
            assertEquals(upstream.flags().flags(), actual.flags().flags());
            assertEquals(floatAnnotations(upstream), floatAnnotations(actual));
            assertEquals(upstream.fields().stream().map(field -> List.of(field.fieldName().stringValue(),
                            field.fieldType().stringValue(), field.flags().flags(), floatAnnotations(field))).toList(),
                    actual.fields().stream().map(field -> List.of(field.fieldName().stringValue(),
                            field.fieldType().stringValue(), field.flags().flags(), floatAnnotations(field))).toList());

            var inventory = new TreeMap<String, Object>();
            for (var method : actual.methods()) inventory.put(floatMethodKey(method), floatMethodShape(method));
            var bindings = new String(jarBytes(jar, "META-INF/ceylon-fenix/float-complete-owner.tsv"), UTF_8)
                    .lines().skip(1).map(line -> line.split("\t")).toList();
            assertEquals(42, bindings.size());
            assertEquals(38, bindings.stream().filter(row -> row[3].startsWith("checked")).count());
            var omissions = new String(jarBytes(jar, "META-INF/ceylon-fenix/library-omissions.tsv"), UTF_8);
            assertFalse(omissions.contains("Remaining Float source linkage"));
            assertFalse(omissions.contains("Remaining Float collection transport"));
            for (var row : bindings) {
                assertEquals("ceylon.language.Float", row[0]);
                assertTrue(inventory.containsKey(row[1] + row[2]));
            }
            assertEquals(118, upstream.methods().stream()
                    .filter(method -> !method.methodName().equalsString("<clinit>")).count());
            assertEquals(18, upstream.methods().stream()
                    .filter(method -> method.flags().has(java.lang.reflect.AccessFlag.BRIDGE)).count());
            for (var method : upstream.methods())
                assertEquals(floatMethodShape(method), inventory.remove(floatMethodKey(method)), floatMethodKey(method));
            assertEquals(Set.of("$integer()Z", "$long()J", "$double()D",
                    "compare(DDLjava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"), inventory.keySet());
        }
    }

    private static String floatMethodKey(MethodModel method) {
        return method.methodName().stringValue() + method.methodType().stringValue();
    }

    private static List<?> floatMethodShape(MethodModel method) {
        return List.of(method.flags().flags(), method.findAttribute(Attributes.signature())
                        .map(a -> a.signature().stringValue()).orElse(""), floatAnnotations(method),
                method.findAttribute(Attributes.runtimeVisibleParameterAnnotations()).map(a -> a.parameterAnnotations().stream()
                        .map(list -> list.stream().map(CompileCommandTest::floatAnnotation).toList()).toList()).orElse(List.of()));
    }

    private static List<String> floatAnnotations(AttributedElement element) {
        return element.findAttribute(Attributes.runtimeVisibleAnnotations()).stream().flatMap(a -> a.annotations().stream())
                .map(CompileCommandTest::floatAnnotation).toList();
    }

    private static String floatAnnotation(Annotation annotation) {
        return annotation.className().stringValue() + annotation.elements().stream()
                .map(element -> element.name().stringValue() + "=" + floatAnnotationValue(element.value())).toList();
    }

    private static String floatAnnotationValue(AnnotationValue value) {
        return switch (value) {
            case AnnotationValue.OfConstant constant -> constant.tag() + ":" + constant.resolvedValue();
            case AnnotationValue.OfClass type -> type.className().stringValue();
            case AnnotationValue.OfEnum enumeration -> enumeration.className().stringValue() + "." + enumeration.constantName().stringValue();
            case AnnotationValue.OfAnnotation nested -> floatAnnotation(nested.annotation());
            case AnnotationValue.OfArray array -> array.values().stream().map(CompileCommandTest::floatAnnotationValue).toList().toString();
        };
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
            assertEquals(List.of("ceylon/language/finished_.get_()Lceylon/language/Finished;",
                    "ceylon/language/Float.instance(D)Lceylon/language/Float;",
                    "ceylon/language/Float.instance(D)Lceylon/language/Float;",
                    "ceylon/language/finished_.get_()Lceylon/language/Finished;"), floatProtocolCalls(cursor, "next"));
            assertEquals(List.of("ceylon/language/Iterable.iterator()Lceylon/language/Iterator;"),
                    interfaceCalls(reader, "start"));
            assertEquals(List.of("ceylon/language/Iterator.next()Ljava/lang/Object;"), floatProtocolCalls(reader, "pull"));
            assertEquals(List.of("ceylon/language/Iterator.next()Ljava/lang/Object;",
                    "ceylon/language/finished_.get_()Lceylon/language/Finished;", "ceylon/language/Float.doubleValue()D"),
                    floatProtocolCalls(reader, "read"));
        }
    }

    private static void verifyFloatAggregateBytecode(Path runtime, Path consumer) throws IOException {
        try (var jar = new JarFile(runtime.toFile()); var source = new JarFile(consumer.toFile())) {
            var floating = jarBytes(jar, "ceylon/language/Float.class");
            var caller = jarBytes(source, "consumer/Consumer.class");
            var model = ClassFile.of().parse(floating);
            for (var name : List.of("sum", "product")) {
                var method = model.methods().stream().filter(candidate -> candidate.methodName().equalsString(name))
                        .findFirst().orElseThrow();
                var key = "ceylon/language/Float." + name + "(Lceylon/language/Iterable;)D";
                for (var suffix : List.of("", "One", "Empty")) {
                    var calls = methodInstructions(caller, name + suffix).stream()
                            .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast).toList();
                    assertEquals(1, calls.stream().filter(call -> call.opcode() == Opcode.INVOKESTATIC && memberKey(call).equals(key)).count());
                }
                assertEquals("(Lceylon/language/Iterable;)D", method.methodType().stringValue());
                assertEquals("(Lceylon/language/Iterable<+Lceylon/language/Float;+Ljava/lang/Object;>;)D", genericSignature(method));
                assertEquals(List.of("ceylon/language/Iterable.iterator()Lceylon/language/Iterator;",
                        "ceylon/language/Iterator.next()Ljava/lang/Object;",
                        "ceylon/language/finished_.get_()Lceylon/language/Finished;", "ceylon/language/Float.doubleValue()D"),
                        floatProtocolCalls(floating, name));
                var opcodes = methodInstructions(floating, name).stream().map(Instruction::opcode).toList();
                assertTrue(opcodes.contains(Opcode.IF_ACMPEQ) || opcodes.contains(Opcode.IF_ACMPNE));
                assertTrue(opcodes.contains(name.equals("sum") ? Opcode.DADD : Opcode.DMUL));
            }
        }
    }

    private static void verifyNativeFloatAggregateBytecode(Path runtime, Path consumer, byte[] program,
            String entry) throws IOException {
        try (var jar = new JarFile(runtime.toFile()); var source = new JarFile(consumer.toFile())) {
            var floating = jarBytes(jar, "ceylon/language/Float.class");
            var caller = jarBytes(source, "consumer/NativeAggregate.class");
            var plain = jarBytes(source, "consumer/Consumer.class");
            var methods = ClassFile.of().parse(floating).methods();
            for (var name : List.of("sum", "product")) {
                var method = methods.stream().filter(candidate -> candidate.methodName().equalsString(name))
                        .findFirst().orElseThrow();
                var key = "ceylon/language/Float." + name + "(Lceylon/language/Iterable;)D";
                assertTrue(floatProtocolCalls(program, entry).contains(key));
                for (var suffix : List.of("Array", "List"))
                    assertEquals(1, floatProtocolCalls(caller, name + suffix).stream().filter(key::equals).count());
                for (var suffix : List.of("", "One", "Empty"))
                    assertEquals(1, floatProtocolCalls(plain, name + suffix).stream().filter(key::equals).count());
                assertEquals("(Lceylon/language/Iterable;)D", method.methodType().stringValue());
                assertEquals("(Lceylon/language/Iterable<+Lceylon/language/Float;+Ljava/lang/Object;>;)D", genericSignature(method));
                assertEquals(List.of("ceylon/language/Array.toArray()Ljava/lang/Object;", "ceylon/language/List.getSize()J",
                        "ceylon/language/List.getFromFirst(J)Ljava/lang/Object;",
                        "ceylon/language/Iterable.iterator()Lceylon/language/Iterator;",
                        "ceylon/language/Iterator.next()Ljava/lang/Object;",
                        "ceylon/language/finished_.get_()Lceylon/language/Finished;"), floatProtocolCalls(floating, name));
                var opcodes = methodInstructions(floating, name).stream().map(Instruction::opcode).toList();
                boolean sum = name.equals("sum");
                assertTrue(opcodes.containsAll(List.of(Opcode.FALOAD, Opcode.F2D, Opcode.DALOAD,
                        sum ? Opcode.FADD : Opcode.FMUL, sum ? Opcode.DADD : Opcode.DMUL)));
                var code = method.code().orElseThrow().elementList();
                var doubleArrayTest = code.stream().filter(TypeCheckInstruction.class::isInstance)
                        .map(TypeCheckInstruction.class::cast)
                        .filter(test -> test.opcode() == Opcode.INSTANCEOF && test.type().asInternalName().equals("[D"))
                        .findFirst().orElseThrow();
                // A recognized Array with other backing continues at the same List test as a non-Array input.
                var branch = code.subList(code.indexOf(doubleArrayTest) + 1, code.size()).stream()
                        .filter(Instruction.class::isInstance).findFirst().orElseThrow();
                assertEquals(Opcode.IFEQ, ((Instruction) branch).opcode());
                var target = ((java.lang.classfile.instruction.BranchInstruction) branch).target();
                var label = code.stream().filter(java.lang.classfile.instruction.LabelTarget.class::isInstance)
                        .map(java.lang.classfile.instruction.LabelTarget.class::cast)
                        .filter(binding -> binding.label() == target).findFirst().orElseThrow();
                var listTest = code.subList(code.indexOf(label) + 1, code.size()).stream()
                        .filter(Instruction.class::isInstance).limit(2).toList().getLast();
                assertEquals(Opcode.INSTANCEOF, ((Instruction) listTest).opcode());
                assertEquals("ceylon/language/List", ((TypeCheckInstruction) listTest).type().asInternalName());
            }
        }
    }

    private static void verifyFloatPairBytecode(Path runtime, Path consumer) throws IOException {
        try (var jar = new JarFile(runtime.toFile()); var source = new JarFile(consumer.toFile())) {
            var owner = jarBytes(jar, "ceylon/language/Float.class");
            var caller = jarBytes(source, "consumer/PairExtrema.class");
            for (var entry : Map.of("smallest", "min", "largest", "max").entrySet()) {
                var member = entry.getKey();
                var operation = entry.getValue();
                var nativeCalls = methodInstructions(owner, member).stream().filter(InvokeInstruction.class::isInstance)
                        .map(InvokeInstruction.class::cast).toList();
                assertEquals(1, nativeCalls.size());
                assertEquals(Opcode.INVOKESTATIC, nativeCalls.getFirst().opcode());
                assertEquals("java/lang/Math." + operation + "(DD)D", memberKey(nativeCalls.getFirst()));
                var method = ClassFile.of().parse(owner).methods().stream()
                        .filter(candidate -> candidate.methodName().equalsString(member)).findFirst().orElseThrow();
                assertEquals("(DD)D", method.methodType().stringValue());
                assertTrue(method.flags().has(java.lang.reflect.AccessFlag.PUBLIC) && method.flags().has(java.lang.reflect.AccessFlag.STATIC));
                var calls = methodInstructions(caller, operation + "imum").stream().filter(InvokeInstruction.class::isInstance)
                        .map(InvokeInstruction.class::cast).filter(call -> call.opcode() == Opcode.INVOKESTATIC)
                        .map(CompileCommandTest::memberKey).filter(call -> call.startsWith("ceylon/language/Float.")).toList();
                assertEquals(List.of("ceylon/language/Float." + member + "(DD)D"), calls);
            }
        }
    }

    private static void verifyFloatDirectBytecode(Path runtime, Path consumer) throws IOException {
        try (var jar = new JarFile(runtime.toFile()); var source = new JarFile(consumer.toFile())) {
            byte[] caller = jarBytes(source, "consumer/Direct.class");
            var calls = instructions(caller).stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
            var bindings = new String(jarBytes(jar, "META-INF/ceylon-fenix/float-direct-bindings.tsv"), StandardCharsets.UTF_8);
            var owner = "ceylon.language.Float";
            var expected = bindings.lines().skip(1).map(line -> line.split("\t"))
                    .filter(columns -> columns[1].equals(owner))
                    .map(columns -> owner.replace('.', '/') + "." + columns[2] + columns[3]).toList();
            assertEquals(31, expected.size());
            assertTrue(calls.containsAll(expected), () -> "Missing direct Float calls: "
                    + expected.stream().filter(call -> !calls.contains(call)).toList());
            var floating = jarBytes(jar, "ceylon/language/Float.class");
            var boxedMessages = ClassFile.of().parse(floating).methods().stream()
                    .filter(method -> method.methodName().equalsString("compare")).flatMap(method -> method.code().stream())
                    .flatMap(code -> code.elementStream()).filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey)
                    .filter(call -> call.equals("ceylon/language/Exception.<init>(Lceylon/language/String;)V")).count();
            assertEquals(jar.getJarEntry("META-INF/ceylon-fenix/float-complete-owner.tsv") != null ? 3 : 2, boxedMessages);
        }
    }

    private static void verifyFloatExtremumBytecode(Path runtime, Path consumer, byte[] program, String entryMethod) throws IOException {
        var descriptor = "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor";
        var signature = "(L" + descriptor + ";Lceylon/language/Iterable;)Ljava/lang/Object;";
        try (var jar = new JarFile(runtime.toFile()); var source = new JarFile(consumer.toFile())) {
            var implementation = jarBytes(jar, "ceylon/language/Float.class");
            var caller = jarBytes(source, "consumer/Extrema.class");
            var nativeCaller = jarBytes(source, "consumer/NativeExtrema.class");
            for (var selector : List.of("min", "max")) {
                var calls = methodInstructions(implementation, selector).stream().filter(InvokeInstruction.class::isInstance)
                        .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
                assertEquals(1, Collections.frequency(calls, "ceylon/language/Iterable.iterator()Lceylon/language/Iterator;"));
                assertEquals(1, Collections.frequency(calls, "ceylon/language/Iterator.next()Ljava/lang/Object;"));
                assertTrue(calls.contains("ceylon/language/finished_.get_()Lceylon/language/Finished;"));
                assertTrue(calls.contains("ceylon/language/Array.toArray()Ljava/lang/Object;"));
                assertEquals(1, Collections.frequency(calls, "ceylon/language/List.getSize()J"));
                assertEquals(1, Collections.frequency(calls, "ceylon/language/Iterable.getFromFirst(J)Ljava/lang/Object;"));
                assertEquals(1, Collections.frequency(calls, "ceylon/language/List.getFromFirst(J)Ljava/lang/Object;"));
                assertTrue(calls.indexOf("ceylon/language/Iterable.getFromFirst(J)Ljava/lang/Object;")
                        < calls.indexOf("ceylon/language/List.getFromFirst(J)Ljava/lang/Object;"));
                assertEquals(1, Collections.frequency(calls, "java/lang/Math." + selector + "(FF)F"));
                assertEquals(3, Collections.frequency(calls, "java/lang/Math." + selector + "(DD)D"));
                assertFalse(calls.contains("java/lang/Math." + (selector.equals("min") ? "max" : "min") + "(DD)D"));
                assertFalse(calls.contains(descriptor + ".containsNull()Z"));
                var ops = methodInstructions(implementation, selector).stream().map(Instruction::opcode).toList();
                assertTrue(ops.containsAll(List.of(Opcode.FALOAD, Opcode.DALOAD, Opcode.F2D)));
                var key = "ceylon/language/Float." + selector + signature;
                assertTrue(floatProtocolCalls(program, entryMethod).contains(key));
                var prefix = selector.equals("min") ? "least" : "greatest";
                for (var suffix : List.of("Array", "List"))
                    assertEquals(1, Collections.frequency(floatProtocolCalls(nativeCaller, prefix + suffix), key));
            }
            for (var entry : Map.of("least", "min", "leastNonempty", "min", "greatest", "max",
                    "greatestNonempty", "max", "greatestSingleton", "max", "widened", "min", "leastEmpty", "min").entrySet()) {
                var name = entry.getKey();
                var calls = methodInstructions(caller, name).stream().filter(InvokeInstruction.class::isInstance)
                        .map(InvokeInstruction.class::cast).filter(call -> call.opcode() == Opcode.INVOKESTATIC)
                        .map(CompileCommandTest::memberKey).toList();
                assertEquals(1, Collections.frequency(calls, "ceylon/language/Float." + entry.getValue() + signature));
                boolean nonempty = name.endsWith("Nonempty") || name.endsWith("Singleton");
                if (nonempty)
                    assertTrue(calls.contains(descriptor + ".nothing()L" + descriptor + ";"), calls::toString);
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

    private static void verifyFloatArrayBytecode(Path runtime) throws IOException {
        try (var jar = new JarFile(runtime.toFile())) {
            var array = jarBytes(jar, "ceylon/language/Array.class");
            var model = ClassFile.of().parse(array);
            assertEquals(List.of("ceylon/language/List", "ceylon/language/Iterable",
                    "org/eclipse/ceylon/compiler/java/runtime/model/ReifiedType", "java/io/Serializable"),
                    model.interfaces().stream().map(entry -> entry.asInternalName()).toList());
            assertTrue(floatProtocolCalls(array, "getFromFirst").contains("ceylon/language/Float.instance(D)Lceylon/language/Float;"));
            var copies = floatProtocolCalls(array, "createArrayFromList");
            assertTrue(copies.indexOf("ceylon/language/List.getSize()J")
                    < copies.indexOf("ceylon/language/List.iterator()Lceylon/language/Iterator;"));
            assertTrue(copies.stream().anyMatch(call -> call.startsWith("ceylon/language/Array.createArrayFromArray(")));
            assertEquals(List.of("ceylon/language/Array.$ceylon$language$List$impl()Lceylon/language/List$impl;",
                    "ceylon/language/List$impl.getRest()Lceylon/language/List;"), floatProtocolCalls(array, "getRest"));
            assertEquals(List.of("ceylon/language/Array.unsafeItem(I)Ljava/lang/Object;"),
                    floatProtocolCalls(jarBytes(jar, "ceylon/language/Array$ArrayIterator.class"), "next"));
            var bindings = new String(jarBytes(jar, "META-INF/ceylon-fenix/float-array-bindings.tsv"), StandardCharsets.UTF_8);
            assertEquals(17, bindings.lines().skip(1).count());
            assertTrue(bindings.contains("instanceForFloats\t([D)Lceylon/language/Array;")
                    && bindings.contains("ConstructorName\tvalue\t()Ljava/lang/String;"));
            var marker = ClassFile.of().parse(jarBytes(jar, "ceylon/language/Array$ofSize_.class"));
            var constructorName = annotation(marker, "Lorg/eclipse/ceylon/compiler/java/metadata/ConstructorName;");
            assertEquals("ofSize", ((AnnotationValue.OfString) annotationElement(constructorName, "value")).stringValue());
        }
    }

    private static void verifyFloatArrayOperationsBytecode(Path runtime, Path producer, Path consumer, byte[] program,
            String entry) throws IOException {
        var owner = "ceylon/language/Array";
        var descriptor = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        var constructor = owner + ".<init>(" + descriptor + "Lceylon/language/Iterable;)V";
        var sized = owner + ".<init>(" + descriptor + "Lceylon/language/Array$ofSize_;JLjava/lang/Object;)V";
        var set = owner + ".set(JLjava/lang/Object;)Ljava/lang/Object;";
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
        try (var jar = new JarFile(runtime.toFile())) {
            var binding = new String(jarBytes(jar, "META-INF/ceylon-fenix/float-array-operations.tsv"), UTF_8);
            assertEquals(1, binding.lines().skip(1).count());
            assertTrue(binding.contains("Array.java	ceylon.language.Array	set	(JLjava/lang/Object;)Ljava/lang/Object;"));
        }
    }

    private static void verifyFloatIndexedBytecode(Path runtime, Path producer, Path consumer) throws IOException {
        var list = "ceylon/language/List";
        var iterable = "ceylon/language/Iterable";
        var index = ".getFromFirst(J)Ljava/lang/Object;";
        try (var jar = new JarFile(producer.toFile())) {
            var model = ClassFile.of().parse(jarBytes(jar, "producer/FloatList.class"));
            assertEquals(List.of(list, iterable), model.interfaces().stream().map(entry -> entry.asInternalName()).toList());
            assertTrue(model.methods().stream().anyMatch(method -> method.methodName().equalsString("getFromFirst")
                    && method.methodType().equalsString("(J)Ljava/lang/Object;")
                    && method.flags().has(java.lang.reflect.AccessFlag.BRIDGE)));
        }
        try (var jar = new JarFile(consumer.toFile())) {
            var caller = jarBytes(jar, "consumer/Indexed.class");
            assertEquals(List.of(list + index), floatProtocolCalls(caller, "byList"));
            assertEquals(List.of(iterable + index), floatProtocolCalls(caller, "byIterable"));
            assertEquals(List.of(iterable + index), floatProtocolCalls(caller, "byNonempty"));
            assertEquals(List.of("ceylon/language/List$impl.$floatIterable(Lceylon/language/List;)Lceylon/language/Iterable;"),
                    floatProtocolCalls(caller, "widen"));
            assertEquals(List.of("ceylon/language/List$impl.$floatRest(Lceylon/language/List;)Lceylon/language/List;"),
                    floatProtocolCalls(caller, "tail"));
        }
        try (var jar = new JarFile(runtime.toFile())) {
            var owner = jarBytes(jar, iterable + ".class");
            assertEquals(List.of(iterable + ".iterator()Lceylon/language/Iterator;",
                    "ceylon/language/Iterator.next()Ljava/lang/Object;", "ceylon/language/finished_.get_()Lceylon/language/Finished;"),
                    floatProtocolCalls(owner, "getFromFirst"));
            var companion = jarBytes(jar, "ceylon/language/List$impl.class");
            assertEquals(2, floatProtocolCalls(companion, "getRest").stream()
                    .filter(call -> call.equals(list + ".getSize()J")).count());
            var omissions = new String(jarBytes(jar, "META-INF/ceylon-fenix/library-omissions.tsv"), StandardCharsets.UTF_8);
            assertTrue(omissions.contains("map and getFromFirst defaults are projected")
                    && omissions.contains("the live rest and Sublist paths"));
        }
    }

    private static final String UPSTREAM_CHARACTER_SPAN
            = "org/eclipse/ceylon/fenix/runtime/UpstreamSpans.characters(II)Lceylon/language/Iterable;";

    private static void verifyFloatFormatterBytecode(Path runtime, Path consumer, byte[] program, String entry) throws IOException {
        var descriptor = "(DJJILceylon/language/Character;)Ljava/lang/String;";
        var top = "ceylon/language/formatFloat_.formatFloat";
        var member = "ceylon/language/Float.format";
        assertTrue(floatProtocolCalls(program, entry).containsAll(List.of(top + descriptor, member + descriptor,
                top + "$decimalSeparator(DJJ)I", member + "$minDecimalPlaces(D)J")));
        try (var jar = new JarFile(consumer.toFile())) {
            var caller = jarBytes(jar, "consumer/FormatterInputs.class");
            assertEquals(List.of(top + descriptor), floatProtocolCalls(caller, "top"));
            assertEquals(List.of(member + descriptor), floatProtocolCalls(caller, "statically"));
            assertEquals(List.of(top + "$minDecimalPlaces(D)J", top + "$maxDecimalPlaces(DJ)J",
                    top + "$decimalSeparator(DJJ)I", top + "$thousandsSeparator(DJJI)Lceylon/language/Character;",
                    top + descriptor), floatProtocolCalls(caller, "defaults"));
            assertEquals(List.of(member + "$minDecimalPlaces(D)J", member + "$decimalSeparator(DJJ)I",
                    member + "$thousandsSeparator(DJJI)Lceylon/language/Character;", member + descriptor),
                    floatProtocolCalls(caller, "namedDefaults"));
        }
        try (var jar = new JarFile(runtime.toFile())) {
            var format = jarBytes(jar, "ceylon/language/formatFloat_.class");
            var body = ClassFile.of().parse(format).methods().stream()
                    .filter(methodModel -> methodModel.methodName().equalsString("formatFloat")
                            && methodModel.methodType().equalsString(descriptor))
                    .findFirst().orElseThrow().code().orElseThrow();
            var calls = body.elementList().stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
            assertTrue(calls.containsAll(List.of("ceylon/language/StringBuilder.containsAny(Lceylon/language/Iterable;)Z",
                    UPSTREAM_CHARACTER_SPAN, "ceylon/language/String.getReversed(Ljava/lang/String;)Ljava/lang/String;",
                    "ceylon/language/formatFloat_.halfEven(D)D", "ceylon/language/formatFloat_.scaleByPowerOfTen(DJ)D",
                    "ceylon/language/Character.getDigit(I)Z")));
            var floating = ClassFile.of().parse(jarBytes(jar, "ceylon/language/Float.class"));
            var wrapper = floating.methods().stream().filter(model -> model.methodName().equalsString("format")
                    && model.methodType().equalsString(descriptor)).findFirst().orElseThrow().code().orElseThrow();
            assertEquals(List.of(top + descriptor), wrapper.elementList().stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList());
            assertEquals(18, new String(jarBytes(jar, "META-INF/ceylon-fenix/float-format-bindings.tsv"), StandardCharsets.UTF_8)
                    .lines().skip(1).count());
        }
    }

    private static void verifyFormatHelpersBytecode(Path runtime, Path consumer, byte[] program, String entry) throws IOException {
        var repeat = "ceylon/language/String.repeat(Ljava/lang/String;J)Ljava/lang/String;";
        var reversed = "ceylon/language/String.getReversed(Ljava/lang/String;)Ljava/lang/String;";
        var span = UPSTREAM_CHARACTER_SPAN;
        var iterator = "ceylon/language/Iterable.iterator()Lceylon/language/Iterator;";
        assertTrue(floatProtocolCalls(program, entry).containsAll(List.of(repeat, reversed, span)));
        assertTrue(methodInstructions(program, entry).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).anyMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE
                        && memberKey(call).equals(iterator)));
        try (var jar = new JarFile(consumer.toFile())) {
            var caller = jarBytes(jar, "consumer/FormatterInputs.class");
            assertEquals(List.of(repeat), floatProtocolCalls(caller, "repeat"));
            assertEquals(List.of(reversed), floatProtocolCalls(caller, "reverse"));
            assertEquals(List.of(span), floatProtocolCalls(caller, "span"));
            assertTrue(methodInstructions(caller, "cursor").stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).anyMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE
                            && memberKey(call).equals(iterator)));
        }
        try (var jar = new JarFile(runtime.toFile())) {
            var helper = jarBytes(jar, "ceylon/language/formatFloat_.class");
            var leaf = methodInstructions(helper, "log10").stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
            assertEquals(List.of("java/lang/Math.log10(D)D"), leaf);
            assertTrue(floatProtocolCalls(helper, "scaleByPowerOfTen").containsAll(List.of(
                    "ceylon/language/formatFloat_.smallestInteger(JJ)J", "ceylon/language/formatFloat_.largestInteger(JJ)J",
                    "ceylon/language/formatFloat_.doScale(DJ)D")));
            assertNotNull(jar.getJarEntry("org/eclipse/ceylon/fenix/runtime/UpstreamSpans.class"));
            assertNull(jar.getJarEntry("ceylon/language/CharacterSpan.class"));
            assertNull(jar.getJarEntry("ceylon/language/CharacterSpan$Cursor.class"));
        }
    }

    private static void verifyStringBuilderBytecode(Path runtime, Path consumer, byte[] program, String entry) throws IOException {
        var prefix = "ceylon/language/StringBuilder.";
        var append = prefix + "append(Ljava/lang/String;)Lceylon/language/StringBuilder;";
        var appendCharacter = prefix + "appendCharacter(I)Lceylon/language/StringBuilder;";
        var content = prefix + "getString()Ljava/lang/String;";
        var candidates = prefix + "containsAny(Lceylon/language/Iterable;)Z";
        var cursor = prefix + "iterator()Lceylon/language/Iterator;";
        assertTrue(floatProtocolCalls(program, entry).containsAll(List.of(append, appendCharacter, content, candidates, cursor)));
        try (var jar = new JarFile(consumer.toFile())) {
            var caller = jarBytes(jar, "consumer/Builder.class");
            assertEquals(List.of(append, appendCharacter), floatProtocolCalls(caller, "append"));
            assertEquals(List.of(content), floatProtocolCalls(caller, "content"));
            assertEquals(List.of(candidates), floatProtocolCalls(caller, "candidates"));
            assertEquals(List.of(cursor), floatProtocolCalls(caller, "cursor"));
        }
        try (var jar = new JarFile(runtime.toFile())) {
            var builder = jarBytes(jar, "ceylon/language/StringBuilder.class");
            var next = jarBytes(jar, "ceylon/language/StringBuilder$Cursor.class");
            assertTrue(methodInstructions(builder, "append").stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey)
                    .anyMatch(call -> call.equals("java/lang/StringBuilder.append(Ljava/lang/String;)Ljava/lang/StringBuilder;")));
            var cursorCalls = methodInstructions(next, "next").stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
            assertTrue(cursorCalls.containsAll(List.of("java/lang/StringBuilder.length()I",
                    "java/lang/StringBuilder.codePointAt(I)I", "java/lang/Character.charCount(I)I")));
            var record = new String(jarBytes(jar, "META-INF/ceylon-fenix/string-builder-bindings.tsv"), StandardCharsets.UTF_8);
            assertTrue(record.contains("LENGTH\texecuted\tjava.lang.AbstractStringBuilder\tjava.lang.StringBuilder\tlength\t()I"));
            assertTrue(record.contains("CODE_POINT_AT\texecuted\tjava.lang.AbstractStringBuilder\tjava.lang.StringBuilder\tcodePointAt\t(I)I"));
        }
    }

    private static void verifyFloatParseBytecode(Path runtime, Path consumer, byte[] program, String entry) throws IOException {
        var parse = "ceylon/language/Float.parse(Ljava/lang/String;)Ljava/lang/Object;";
        var optional = "ceylon/language/parseFloat_.parseFloat(Ljava/lang/String;)Lceylon/language/Float;";
        var internal = "ceylon/language/parseFloatInternal_.parseFloatInternal(Ljava/lang/String;)Ljava/lang/Object;";
        assertTrue(floatProtocolCalls(program, entry).containsAll(List.of(parse, optional)));
        try (var jar = new JarFile(consumer.toFile())) {
            var caller = jarBytes(jar, "consumer/FloatParser.class");
            assertEquals(List.of(parse), floatProtocolCalls(caller, "checked"));
            assertEquals(List.of(optional), floatProtocolCalls(caller, "optional"));
        }
        try (var jar = new JarFile(runtime.toFile())) {
            assertEquals(List.of(internal), floatProtocolCalls(jarBytes(jar, "ceylon/language/Float.class"), "parse"));
            var wrapper = jarBytes(jar, "ceylon/language/parseFloat_.class");
            assertEquals(List.of(internal), floatProtocolCalls(wrapper, "parseFloat"));
            var opcodes = methodInstructions(wrapper, "parseFloat").stream().map(Instruction::opcode).toList();
            assertTrue(opcodes.indexOf(Opcode.IFNONNULL) >= 0 && opcodes.indexOf(Opcode.IFNONNULL) < opcodes.indexOf(Opcode.INVOKESTATIC));
            var body = jarBytes(jar, "ceylon/language/parseFloatInternal_.class");
            var calls = floatProtocolCalls(body, "parseFloatInternal");
            assertTrue(calls.containsAll(List.of("ceylon/language/String.iterator(Ljava/lang/String;)Lceylon/language/Iterator;",
                    "ceylon/language/Character.toString(I)Ljava/lang/String;",
                    "ceylon/language/String.measure(Ljava/lang/String;JJ)Ljava/lang/String;",
                    "ceylon/language/parseFloat_.parseSuffix(I)J",
                    "ceylon/language/parseFloat_.nativeParseFloat(Ljava/lang/String;)D")));
            var method = ClassFile.of().parse(body).methods().stream()
                    .filter(candidate -> candidate.methodName().equalsString("parseFloatInternal")).findFirst().orElseThrow();
            assertTrue(method.code().orElseThrow().exceptionHandlers().stream().anyMatch(handler -> handler.catchType()
                    .map(type -> type.asInternalName().equals("java/lang/Exception")).orElse(false)));
        }
    }

    private static void verifyFloatParserInputsBytecode(Path runtime, byte[] program, String entry) throws IOException {
        try (var jar = new JarFile(runtime.toFile())) {
            var owner = jarBytes(jar, "ceylon/language/parseFloat_.class");
            var call = methodInstructions(owner, "nativeParseFloat").stream()
                    .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast).toList();
            assertEquals(1, call.size());
            assertEquals(Opcode.INVOKESTATIC, call.getFirst().opcode());
            assertEquals("java/lang/Double.parseDouble(Ljava/lang/String;)D", memberKey(call.getFirst()));
            var suffix = ClassFile.of().parse(owner).methods().stream()
                    .filter(method -> method.methodName().equalsString("parseSuffix")).findFirst().orElseThrow();
            assertTrue(suffix.methodType().equalsString("(I)J"));
            assertFalse(suffix.flags().has(java.lang.reflect.AccessFlag.PUBLIC));
        }
        var calls = floatProtocolCalls(program, entry);
        assertTrue(calls.containsAll(List.of("ceylon/language/Character.notLargerThan(II)Z",
                "ceylon/language/String.contains(Ljava/lang/String;Ljava/lang/Object;)Z",
                "ceylon/language/String.iterator(Ljava/lang/String;)Lceylon/language/Iterator;",
                "ceylon/language/String.measure(Ljava/lang/String;JJ)Ljava/lang/String;",
                "ceylon/language/finished_.get_()Lceylon/language/Finished;")), calls::toString);
        var code = ClassFile.of().parse(program).methods().stream().filter(method -> method.methodName().equalsString(entry))
                .findFirst().orElseThrow().code().orElseThrow();
        assertTrue(code.elementStream().filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                .map(CompileCommandTest::memberKey).anyMatch(call -> call.equals(
                        "org/eclipse/ceylon/compiler/java/Util.throwableMessage(Ljava/lang/Throwable;)Ljava/lang/String;")));
        assertTrue(code.exceptionHandlers().stream().anyMatch(handler -> handler.catchType()
                .map(type -> type.asInternalName().equals("java/lang/Exception")).orElse(false)));
    }

    private static List<String> floatProtocolCalls(byte[] owner, String method) {
        return methodInstructions(owner, method).stream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey)
                .filter(call -> call.startsWith("ceylon/language/") || call.equals(UPSTREAM_CHARACTER_SPAN)).toList();
    }

    private static String genericSignature(MethodModel method) {
        return method.findAttribute(java.lang.classfile.Attributes.signature()).orElseThrow().signature().stringValue();
    }

    @Test void linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses() throws Exception {
        var runtime = dir.resolve("boxed.jar");
        copyRuntimeFixture(runtime);
        var repacked = dir.resolve("repacked-boxed.jar");
        rewriteRuntime(runtime, repacked, null, null);
        assertFalse(Arrays.equals(Files.readAllBytes(runtime), Files.readAllBytes(repacked)));

        try (var input = getClass().getResourceAsStream("/programs/language-slice/boxed.ceylon")) {
            fixture(new String(input.readAllBytes(), StandardCharsets.UTF_8));
        }
        var compiled = launch("--out", "linked", "--entry", "run", "--language-runtime", "repacked-boxed.jar", "test.ceylon");
        assertEquals(0, compiled.exit, compiled.err);
        assertEquals("", compiled.err);
        var linked = dir.resolve("linked");
        var source = Files.readString(linked.resolve("src/org/eclipse/ceylon/fenix/generated/Program.java"));
        assertEquals(2, source.lines().filter(line -> line.contains("className(ceylon.language.Integer.instance(")).count(), source);
        assertTrue(source.contains("ceylon.language.Integer.power("), source);
        assertTrue(source.contains("ceylon.language.Float.hashCode("), source);
        assertTrue(source.contains("ceylon.language.Byte.toString("), source);
        assertFalse(Files.exists(linked.resolve("language-runtime.jar")));
        assertFalse(Files.exists(linked.resolve("classes/ceylon/language/Array.class")));
        assertTrue(Files.isRegularFile(linked.resolve("classes/org/eclipse/ceylon/fenix/generated/Program$$array.class")));
        assertTrue(Files.isRegularFile(linked.resolve("classes/org/eclipse/ceylon/fenix/generated/Program$$arraySequence.class")));
        assertTrue(Files.isRegularFile(linked.resolve("classes/org/eclipse/ceylon/fenix/generated/Program$$emptySequence.class")));
        assertEquals("""
                ceylon.language.Float	language/runtime/ceylon/language/Float.java
                ceylon.language.Byte	language/runtime/ceylon/language/Byte.java
                """, Files.readString(linked.resolve("native-origins.tsv")));

        var packed = packFixture("linked.jar", "linked/classes");
        assertEquals(0, packed.exit, packed.err);
        try (var app = new JarFile(dir.resolve("linked.jar").toFile()); var library = new JarFile(runtime.toFile())) {
            for (var entry : library.stream().filter(entry -> entry.getName().endsWith(".class")).toList()) {
                assertNull(app.getJarEntry(entry.getName()), entry.getName());
                assertFalse(Files.exists(linked.resolve("classes").resolve(entry.getName())), entry.getName());
            }
            for (var name : List.of("ceylon/language/Float.class", "ceylon/language/Byte.class",
                    "org/eclipse/ceylon/fenix/runtime/ByteValue.class")) {
                assertNotNull(app.getJarEntry(name), name);
                assertTrue(Files.isRegularFile(linked.resolve("classes").resolve(name)), name);
            }
        }
        for (var application : List.of("linked/classes", "linked.jar")) {
            var run = process("java", List.of("--limit-modules", "java.base", "-cp", application + File.pathSeparator + runtime,
                    "org.eclipse.ceylon.fenix.generated.Program"));
            assertEquals(0, run.exit, run.err);
            assertEquals("", run.err);
            assertEquals(boxedScalarOracle(), run.out, application);
        }

        fixture("shared void run() { print(className(2^3)); }");
        var minimal = command("--out", "minimal", "--entry", "run", "--language-runtime", "boxed.jar", "test.ceylon");
        assertEquals(0, minimal.exit, minimal.err);
        assertFalse(Files.exists(dir.resolve("minimal/native-origins.tsv")));
        assertFalse(Files.exists(dir.resolve("minimal/classes/ceylon")));

        fixture(BROKEN_TEXT_STREAM);
        var broken = command("--out", "broken-linked", "--entry", "run", "--language-runtime", "boxed.jar", "test.ceylon");
        assertEquals(0, broken.exit, broken.err);
        assertFalse(Files.exists(dir.resolve("broken-linked/native-origins.tsv")));
        assertFalse(Files.exists(dir.resolve("broken-linked/classes/ceylon")));
        assertStreamAssertionProcess("broken-linked/classes" + File.pathSeparator + runtime,
                FIRST_ASSERTION);
        var brokenReduce = command("--out", "broken-reduce", "--entry", "reduce", "--language-runtime", "boxed.jar", "test.ceylon");
        assertEquals(0, brokenReduce.exit, brokenReduce.err);
        assertFalse(Files.exists(dir.resolve("broken-reduce/native-origins.tsv")));
        assertFalse(Files.exists(dir.resolve("broken-reduce/classes/ceylon")));
        assertStreamAssertionProcess("broken-reduce/classes" + File.pathSeparator + runtime, "iterable must be empty");
        fixture(BROKEN_SEQUENCE_STREAM);
        var brokenSequence = command("--out", "broken-sequence", "--entry", "snapshot", "--language-runtime", "boxed.jar", "test.ceylon");
        assertEquals(0, brokenSequence.exit, brokenSequence.err);
        assertFalse(Files.exists(dir.resolve("broken-sequence/classes/ceylon")));
        assertStreamAssertionProcess("broken-sequence/classes" + File.pathSeparator + runtime, SEQUENCE_ASSERTION);
        try (var library = new URLClassLoader(new URL[] {runtime.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
            for (var classes : List.of("broken-linked/classes", "broken-reduce/classes", "broken-sequence/classes")) {
                try (var application = new URLClassLoader(new URL[] {dir.resolve(classes).toUri().toURL()}, library)) {
                    var entry = application.loadClass("org.eclipse.ceylon.fenix.generated.Program").getMethod("main", String[].class);
                    var failure = assertThrows(java.lang.reflect.InvocationTargetException.class,
                            () -> entry.invoke(null, (Object)new String[0])).getCause();
                    assertSame(library.loadClass("ceylon.language.AssertionError"), failure.getClass());
                }
            }
        }
    }

    @Test void linksBoxedComparisonAcrossProcessesAndApplicationLoaders() throws Exception {
        var runtime = dir.resolve("comparison.jar");
        copyRuntimeFixture(runtime);
        rewriteRuntime(runtime, dir.resolve("repacked-comparison.jar"), null, null);
        try (var input = getClass().getResourceAsStream("/programs/comparison/run.ceylon")) {
            var source = new String(input.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("shared void run() {", "shared void run() { linkedOperations();");
            fixture(source + """

                    class Rank(shared Integer n) satisfies Comparable<Rank> {
                        shared actual Comparison compare(Rank other) => n <=> other.n;
                    }
                    Comparison runtimeLow() => 1 <=> 2;
                    void linkedOperations() {
                        print(runtimeLow() === low);
                        print((3.5 <=> 2.5) === larger);
                        print(decreasing(Rank(1), Rank(2)) === larger);
                        print(increasing(Rank(1), Rank(2)) === low);
                        print(Rank(1).smallerThan(Rank(2)));
                        value project = byIncreasing<Rank,Rank>((Rank r) => r);
                        print(project(Rank(1), Rank(2)) === low);
                        Integer[] sorted = {3, 1, 2}.sequence().sort((Integer a, Integer b) => a <=> b);
                        for (item in sorted) { print(item); }
                    }
                    """);
        }
        var compiled = launchWithCache("--out", "linked-comparison", "--entry", "run", "--language-runtime",
                "repacked-comparison.jar", "test.ceylon");
        assertEquals(0, compiled.exit, compiled.err);
        assertEquals("", compiled.err);
        var linked = dir.resolve("linked-comparison");
        var source = Files.readString(linked.resolve("src/org/eclipse/ceylon/fenix/generated/Program.java"));
        assertTrue(source.contains("ceylon.language.smaller_.get_()"), source);
        assertTrue(source.contains(".getReversed()"), source);
        assertFalse(Files.readString(linked.resolve("source-map.tsv")).contains("/Comparison.ceylon\t"));
        assertFalse(Files.exists(linked.resolve("language-runtime.jar")));
        var packed = packFixture("comparison-app.jar", "linked-comparison/classes");
        assertEquals(0, packed.exit, packed.err);
        var app = dir.resolve("comparison-app.jar");
        try (var jar = new JarFile(app.toFile()); var library = new JarFile(runtime.toFile())) {
            for (var owner : library.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                assertFalse(Files.exists(linked.resolve("classes").resolve(owner.getName())), owner.getName());
                assertNull(jar.getJarEntry(owner.getName()), owner.getName());
            }
        }
        String expected;
        try (var input = getClass().getResourceAsStream("/programs/comparison/expected.txt")) {
            expected = "true\n".repeat(6) + "1\n2\n3\n"
                    + new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
        var entry = "org.eclipse.ceylon.fenix.generated.Program";
        for (var application : List.of("linked-comparison/classes", "comparison-app.jar")) {
            var run = process("java", List.of("--limit-modules", "java.base", "-cp",
                    application + File.pathSeparator + runtime, entry));
            assertEquals(0, run.exit, run.err);
            assertEquals("", run.err);
            assertEquals(expected, run.out);
        }

        fixture("Comparison runtimeLow() => larger.reversed; shared void run() {}");
        var second = command("--out", "second-comparison", "--entry", "run", "--language-runtime",
                "comparison.jar", "test.ceylon");
        assertEquals(0, second.exit, second.err);
        var classes = dir.resolve("second-comparison/classes");
        var urls = new URL[]{runtime.toUri().toURL()};
        try (var library = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader());
             var firstChild = new URLClassLoader(new URL[]{app.toUri().toURL()}, library);
             var secondChild = new URLClassLoader(new URL[]{classes.toUri().toURL()}, library);
             var isolated = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader());
             var isolatedChild = new URLClassLoader(new URL[]{app.toUri().toURL()}, isolated)) {
            var comparison = library.loadClass("ceylon.language.Comparison");
            var singleton = library.loadClass("ceylon.language.smaller_").getMethod("get_").invoke(null);
            var firstProgram = firstChild.loadClass(entry);
            var secondProgram = secondChild.loadClass(entry);
            assertNotSame(firstProgram, secondProgram);
            assertSame(firstChild, firstProgram.getClassLoader());
            assertSame(secondChild, secondProgram.getClassLoader());
            assertSame(singleton, invokeUniqueNoArgMethod(firstProgram, comparison));
            assertSame(singleton, invokeUniqueNoArgMethod(secondProgram, comparison));
            var isolatedBase = isolated.loadClass("ceylon.language.Comparison");
            var isolatedSingleton = isolated.loadClass("ceylon.language.smaller_").getMethod("get_").invoke(null);
            assertSame(isolatedSingleton, invokeUniqueNoArgMethod(isolatedChild.loadClass(entry), isolatedBase));
            assertNotSame(singleton, isolatedSingleton);
            assertFalse(comparison.isInstance(isolatedSingleton));
        }
    }

    private static Object invokeUniqueNoArgMethod(Class<?> program, Class<?> resultType) throws Exception {
        var candidates = Arrays.stream(program.getDeclaredMethods()).filter(m -> m.getReturnType() == resultType
                && m.getParameterCount() == 0).toList();
        assertEquals(1, candidates.size());
        var method = candidates.getFirst();
        method.setAccessible(true);
        return method.invoke(null);
    }

    @Test void linksCheckedComparableAcrossProcessesAndApplicationLoaders() throws Exception {
        var runtime = dir.resolve("ordering.jar");
        copyRuntimeFixture(runtime);
        rewriteRuntime(runtime, dir.resolve("repacked-ordering.jar"), null, null);
        fixture("""
                import ceylon.language {
                    Contract=Comparable, Result=Comparison, low=smaller, same=equal,
                    first=smallest, last=largest
                }
                interface Comparable<in T> given T satisfies Comparable<T> {
                    shared formal Result compare(T other);
                    shared default Boolean smallerThan(T other) => compare(other) === low;
                }
                class Homonym() satisfies Comparable<Homonym> {
                    shared actual Result compare(Homonym other) { print("local"); return low; }
                }
                class Rank(shared Integer n) satisfies Contract<Rank> {
                    shared actual Result compare(Rank other) {
                        print("compare " + n.string);
                        return n <=> other.n;
                    }
                }
                class Flip() satisfies Contract<Flip> {
                    shared actual Result compare(Flip other) => same;
                    shared actual Boolean smallerThan(Flip other) { print("override"); return true; }
                }
                Contract<Rank> witness() => Rank(4);
                Contract<Rank> asContract(Rank rank) => rank;
                Contract<Integer> numeric(Integer n) => n;
                Result bounded<T>(T a, T b) given T satisfies Contract<T> => a <=> b;
                Integer smallest(Integer input) => input + 100;
                shared void run() {
                    value x = Rank(1);
                    value y = Rank(2);
                    print(x.compare(y) === low);
                    print(asContract(y).largerThan(x));
                    print(x.smallerThan(y));
                    print(y.notLargerThan(x));
                    print(asContract(x).notSmallerThan(x));
                    value call = asContract(y).smallerThan;
                    print(call(x));
                    print(bounded(x, y) === low);
                    print(x < y);
                    print(first(y, x) === x);
                    print(last(x, y) === y);
                    value selector = first<Rank>;
                    print(selector(y, x) === x);
                    value a = Flip();
                    value b = Flip();
                    print(a.smallerThan(b));
                    print(first(a, b) === b);
                    print(numeric(1).smallerThan(2));
                    print(Homonym().smallerThan(Homonym()));
                    print(smallest(7));
                }
                """);
        var built = launchWithCache("--out", "ordering-app", "--entry", "run", "--language-runtime",
                "repacked-ordering.jar", "test.ceylon");
        assertEquals(0, built.exit, built.err);
        assertEquals("", built.err);
        var output = dir.resolve("ordering-app");
        var map = Files.readString(output.resolve("source-map.tsv"));
        assertFalse(map.contains("/Comparable.ceylon\t"), map);
        assertFalse(map.contains("/Comparison.ceylon\t"), map);
        assertFalse(map.contains("/smallest.ceylon\t"), map);
        assertFalse(map.contains("/largest.ceylon\t"), map);
        var java = Files.readString(output.resolve("src/org/eclipse/ceylon/fenix/generated/Program.java"));
        assertTrue(java.contains("implements ceylon.language.Comparable"), java);
        assertTrue(java.contains("compare(java.lang.Object "), java);
        assertTrue(java.contains("smallerThan(java.lang.Object "), java);
        assertTrue(java.contains("ceylon.language.smallest_.smallest("), java);
        assertTrue(java.contains("ceylon.language.largest_.largest("), java);

        var packed = packFixture("ordering-app.jar", "ordering-app/classes");
        assertEquals(0, packed.exit, packed.err);
        var app = dir.resolve("ordering-app.jar");
        try (var jar = new JarFile(app.toFile()); var language = new JarFile(runtime.toFile())) {
            for (var entry : language.stream().filter(n -> n.getName().endsWith(".class")).toList()) {
                assertFalse(Files.exists(output.resolve("classes").resolve(entry.getName())), entry.getName());
                assertNull(jar.getJarEntry(entry.getName()), entry.getName());
            }
        }
        String expected = """
                compare 1
                true
                compare 2
                true
                compare 1
                true
                compare 2
                false
                compare 1
                true
                compare 2
                false
                compare 1
                true
                compare 1
                true
                compare 1
                true
                compare 2
                true
                compare 1
                true
                override
                true
                override
                true
                true
                local
                true
                107
                """;
        String entry = "org.eclipse.ceylon.fenix.generated.Program";
        for (var application : List.of("ordering-app/classes", "ordering-app.jar"))
            assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp",
                    application + File.pathSeparator + runtime, entry)));

        fixture("""
                import ceylon.language { Order=Comparable }
                class Score() satisfies Order<Score> {
                    shared actual Comparison compare(Score other) => equal;
                }
                Order<Score> witness() => Score();
                shared void run() {}
                """);
        var second = command("--out", "ordering-other", "--entry", "run", "--language-runtime", "ordering.jar", "test.ceylon");
        assertEquals(0, second.exit, second.err);
        assertEquals("", second.err);
        var secondClasses = dir.resolve("ordering-other/classes");
        var urls = new URL[]{runtime.toUri().toURL()};
        try (var language = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader());
             var firstChild = new URLClassLoader(new URL[]{app.toUri().toURL()}, language);
             var secondChild = new URLClassLoader(new URL[]{secondClasses.toUri().toURL()}, language);
             var isolated = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader());
             var isolatedChild = new URLClassLoader(new URL[]{secondClasses.toUri().toURL()}, isolated)) {
            var contract = language.loadClass("ceylon.language.Comparable");
            var same = language.loadClass("ceylon.language.equal_").getMethod("get_").invoke(null);
            var first = invokeUniqueNoArgMethod(firstChild.loadClass(entry), contract);
            var other = invokeUniqueNoArgMethod(secondChild.loadClass(entry), contract);
            assertSame(firstChild, first.getClass().getClassLoader());
            assertSame(secondChild, other.getClass().getClassLoader());
            assertEquals(List.of(contract), List.of(first.getClass().getInterfaces()));
            assertEquals(List.of(contract), List.of(other.getClass().getInterfaces()));
            var compare = contract.getMethod("compare", Object.class);
            assertSame(same, compare.invoke(first, first));
            assertSame(same, compare.invoke(other, other));
            assertFalse((boolean)contract.getMethod("smallerThan", Object.class).invoke(other, other));
            var wrong = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> compare.invoke(first, other));
            assertInstanceOf(ClassCastException.class, wrong.getCause());
            var localContract = isolated.loadClass("ceylon.language.Comparable");
            var local = invokeUniqueNoArgMethod(isolatedChild.loadClass(entry), localContract);
            var localSame = isolated.loadClass("ceylon.language.equal_").getMethod("get_").invoke(null);
            assertNotSame(same, localSame);
            assertFalse(contract.isInstance(local));
            assertSame(localSame, localContract.getMethod("compare", Object.class).invoke(local, local));
        }
    }

    @Test void linkedOrderingUsesCheckedAliasesAndWrittenArguments() throws Exception {
        var runtime = dir.resolve("ordering-aliases.jar");
        copyRuntimeFixture(runtime);
        fixture("""
                import ceylon.language { Order=Comparable, choose=smallest, low=smaller }
                class Item(shared String label, shared Integer score) satisfies Order<Item> {
                    shared actual Boolean equals(Object other) { print("equal " + label); return true; }
                    shared actual Comparison compare(Item other) {
                        print("compare " + label);
                        return score <=> other.score;
                    }
                }
                Item effect(String label, Item item) { print(label); return item; }
                String smallest(String item) => "local " + item;
                shared void run() {
                    print(smallest("owner"));
                    value left = Item("left",5);
                    value right = Item("right",3);
                    value chosen = choose { y=effect("y",right); x=effect("x",left); };
                    print(chosen.label);
                    value retained = choose<Item>;
                    print(retained(right,left).label);
                    print(low.reversed.string);
                }
                """);
        var linked = launchWithCache("--out", "linked", "--entry", "run", "--language-runtime",
                runtime.getFileName().toString(), "test.ceylon");
        assertEquals(0, linked.exit, linked.err);
        assertEquals("", linked.err);
        String expected = "local owner\ny\nx\nequal left\ncompare right\nright\nequal right\ncompare left\nright\nlarger\n";
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp",
                "linked/classes" + File.pathSeparator + runtime, "org.eclipse.ceylon.fenix.generated.Program")));
        assertLinkedExecutableJar(expected, runtime.getFileName().toString());
    }

    @Test void linkedAssertedRankingRunsInClassesAndJars() throws Exception {
        var resource = "/programs/ordering/asserted-ranking";
        try (var source = getClass().getResourceAsStream(resource + ".ceylon")) {
            fixture(new String(source.readAllBytes(), StandardCharsets.UTF_8));
        }
        String expected;
        try (var oracle = getClass().getResourceAsStream(resource + ".txt")) {
            expected = new String(oracle.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
        var runtime = dir.resolve("ordering.jar");
        copyRuntimeFixture(runtime);
        var linked = launchWithCache("--out", "linked", "--entry", "run", "--language-runtime", "ordering.jar", "test.ceylon");
        assertEquals(0, linked.exit, linked.err);
        assertEquals(1, linked.err.lines().count(), linked.err);
        assertTrue(linked.err.contains("warning: discouraged 'catch' type: 'AssertionError'"), linked.err);
        var map = Files.readString(dir.resolve("linked/source-map.tsv"));
        for (var position : List.of("23\t13", "32\t32", "33\t32", "34\t11", "35\t7"))
            assertTrue(map.contains("test.ceylon\t" + position + "\n"), map);
        for (var owner : List.of("Comparable", "Comparison", "smallest", "largest"))
            assertFalse(map.contains("/" + owner + ".ceylon\t"), map);
        var generated = Files.readString(dir.resolve("linked/src/org/eclipse/ceylon/fenix/generated/Program.java"));
        assertTrue(generated.contains("ceylon.language.smallest_.smallest("), generated);
        assertTrue(generated.contains("ceylon.language.largest_.largest("), generated);

        var packed = packFixture("linked-plain.jar", "linked/classes");
        assertEquals(0, packed.exit, packed.err);
        var main = "org.eclipse.ceylon.fenix.generated.Program";
        for (var classes : List.of("linked/classes", "linked-plain.jar"))
            assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp",
                    classes + File.pathSeparator + runtime, main)));
        assertLinkedExecutableJar(expected, "ordering.jar");
        try (var language = new JarFile(runtime.toFile());
             var plain = new JarFile(dir.resolve("linked-plain.jar").toFile());
             var executable = new JarFile(dir.resolve("linked-executable.jar").toFile())) {
            for (var owner : language.stream().filter(entry -> entry.getName().endsWith(".class")).toList()) {
                assertFalse(Files.exists(dir.resolve("linked/classes").resolve(owner.getName())), owner.getName());
                assertNull(plain.getJarEntry(owner.getName()), owner.getName());
                assertNull(executable.getJarEntry(owner.getName()), owner.getName());
            }
            byte[] changed;
            var largest = "ceylon/language/largest_.class";
            try (var input = language.getInputStream(language.getJarEntry(largest))) { changed = input.readAllBytes(); }
            changed[changed.length - 1] ^= 1;
            rewriteRuntime(runtime, dir.resolve("tampered-ordering.jar"), largest, changed);
        }
        var rejected = command("--out", "rejected-ordering", "--entry", "run", "--language-runtime",
                "tampered-ordering.jar", "test.ceylon");
        assertEquals(2, rejected.exit, rejected.err);
        assertTrue(rejected.err.contains("entry fingerprint mismatch: ceylon/language/largest_.class"), rejected.err);
        assertFalse(Files.exists(dir.resolve("rejected-ordering")));

        var embedded = compileWithCache();
        assertEquals(0, embedded.exit, embedded.err);
        var embeddedMap = Files.readString(dir.resolve("app/source-map.tsv"));
        assertTrue(embeddedMap.contains("/smallest.ceylon\t"), embeddedMap);
        assertTrue(embeddedMap.contains("/largest.ceylon\t"), embeddedMap);
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp", "app/classes", main)));
    }

    @Test void linkedComparisonBatchExitRunsInClassesAndJars() throws Exception {
        var runtime = dir.resolve("boxed-comparison.jar");
        copyRuntimeFixture(runtime);
        String portable = comparisonFixture("run.ceylon");
        String portableOutput = comparisonFixture("expected.txt");
        fixture(portable);
        Files.writeString(dir.resolve("linked-names.ceylon"), comparisonFixture("linked-batch-exit.ceylon"));
        var compiled = launchWithCache("--out", "linked", "--entry", "linkedRun", "--language-runtime",
                "boxed-comparison.jar", "test.ceylon", "linked-names.ceylon");
        assertEquals(0, compiled.exit, compiled.err);
        assertEquals("", compiled.err);
        var linked = dir.resolve("linked");
        var generated = Files.readString(linked.resolve("src/org/eclipse/ceylon/fenix/generated/Program.java"));
        assertTrue(generated.contains("ceylon.language.className_.className((ceylon.language.smaller_.get_()).getReversed())"),
                generated);
        var map = Files.readString(linked.resolve("source-map.tsv"));
        assertTrue(map.contains("linked-names.ceylon\t5\t"), map);
        assertFalse(map.contains("/Comparison.ceylon\t"), map);
        var expected = portableOutput + comparisonFixture("linked-batch-exit.txt");
        var entry = "org.eclipse.ceylon.fenix.generated.Program";
        var packed = packFixture("linked-comparison.jar", "linked/classes");
        assertEquals(0, packed.exit, packed.err);
        for (var app : List.of("linked/classes", "linked-comparison.jar")) {
            assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp",
                    app + File.pathSeparator + runtime, entry)));
        }
        assertLinkedExecutableJar(expected, runtime.getFileName().toString());
        try (var originals = new JarFile(runtime.toFile());
             var plain = new JarFile(dir.resolve("linked-comparison.jar").toFile());
             var executable = new JarFile(dir.resolve("linked-executable.jar").toFile())) {
            for (var owner : originals.stream().filter(e -> e.getName().endsWith(".class")).toList()) {
                assertFalse(Files.exists(linked.resolve("classes").resolve(owner.getName())), owner.getName());
                assertNull(plain.getJarEntry(owner.getName()), owner.getName());
                assertNull(executable.getJarEntry(owner.getName()), owner.getName());
            }
        }

        copyRuntimeFixture(dir.resolve("minimal.jar"));
        copyRuntimeFixture(dir.resolve("boxed.jar"));
        for (var old : List.of("minimal", "boxed")) {
            var out = "portable-" + old;
            var built = command("--out", out, "--entry", "run", "--language-runtime", old + ".jar", "test.ceylon");
            assertEquals(0, built.exit, built.err);
            assertBatchExit(portableOutput, process("java", List.of("--limit-modules", "java.base", "-cp",
                    out + "/classes" + File.pathSeparator + old + ".jar", entry)));
            assertTrue(Files.readString(dir.resolve(out + "/source-map.tsv")).contains("/Comparison.ceylon\t"));
        }

        fixture("shared void run() { print(className(smaller.reversed)); }");
        assertComparisonClassNameRejected(null, "requires an explicit language runtime JAR");
        assertComparisonClassNameRejected("minimal.jar", "on Comparison requires the boxed Comparison language runtime JAR");
        assertComparisonClassNameRejected("boxed.jar", "on Comparison requires the boxed Comparison language runtime JAR");
        var comparisonRefusal = "className supports Null, the linked Finished sentinel, boxed Integer, and non-null linked Comparison values";
        assertGroupedApplicationRejections("unsupported-comparison-names", List.of(
                new Refusal("void bad(Comparison c) { print(className(c of Comparison?)); } shared void run() {}", comparisonRefusal),
                new Refusal("class Other() {} shared void run() { print(className(Other())); }", comparisonRefusal)),
                "--language-runtime", "boxed-comparison.jar");
    }

    private String comparisonFixture(String name) throws IOException {
        try (var input = getClass().getResourceAsStream("/programs/comparison/" + name)) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }

    private void assertComparisonClassNameRejected(String runtime, String message) throws Exception {
        var args = new ArrayList<>(List.of("--out", "rejected-comparison", "--entry", "run"));
        if (runtime != null) args.addAll(List.of("--language-runtime", runtime));
        args.add("test.ceylon");
        var rejected = command(args.toArray(String[]::new));
        assertEquals(1, rejected.exit, rejected.err);
        assertEquals("", rejected.out);
        assertTrue(rejected.err.matches("(?s).*test\\.ceylon:1:[1-9][0-9]*: error: className .*?"
                + java.util.regex.Pattern.quote(message) + ".*"), rejected.err);
        assertFalse(Files.exists(dir.resolve("rejected-comparison")));
    }

    @Test void rejectsUpstreamArchiveChangesCollisionsAndUnsupportedArguments() throws Exception {
        var runtime = stageUpstreamRuntime();
        var nativeArchive = dir.resolve("native.jar");
        copyRuntimeFixture(nativeArchive);
        var integer = "ceylon/language/Integer.class";
        var origin = "META-INF/ceylon-fenix/library-sources.tsv";
        try (var jar = new JarFile(runtime.toFile())) {
            var bytes = jarBytes(jar, integer);
            bytes[bytes.length - 1] ^= 1;
            rewriteRuntime(runtime, runtime.resolveSibling("changed.jar"), integer, bytes);
        }
        rewriteRuntime(runtime, runtime.resolveSibling("incomplete.jar"), integer, null);
        try (var jar = new JarFile(nativeArchive.toFile())) {
            rewriteRuntime(runtime, runtime.resolveSibling("hybrid.jar"), origin, jarBytes(jar, origin));
        }
        fixture("shared void run() {}");
        for (var probe : List.of("changed.jar", "incomplete.jar", "hybrid.jar")) {
            var rejected = command(withUpstreamRuntime(runtime.resolveSibling(probe),
                    "--out", "rejected", "--entry", "run", "test.ceylon"));
            assertEquals(2, rejected.exit, rejected.err);
            assertTrue(rejected.err.contains("Invalid language runtime:"), rejected.err);
            assertTrue(rejected.err.contains("archive fingerprint does not match") || rejected.err.contains("unexpected entry"),
                    rejected.err);
            assertFalse(Files.exists(dir.resolve("rejected")));
        }
        var shared = "org/eclipse/ceylon/compiler/java/Util.class";
        var duplicate = dir.resolve("duplicate").resolve(shared);
        Files.createDirectories(duplicate.getParent());
        Files.write(duplicate, ClassFile.of().build(ClassDesc.of("org.eclipse.ceylon.compiler.java.Util"),
                owner -> owner.withFlags(ClassFile.ACC_PUBLIC)));
        var conflict = command(withUpstreamRuntime(runtime, "--out", "rejected", "--entry", "run",
                "--java-dependency", "duplicate", "test.ceylon"));
        assertEquals(2, conflict.exit, conflict.err);
        assertTrue(conflict.err.contains("Util collides with language runtime binary"), conflict.err);
        assertFalse(Files.exists(dir.resolve("rejected")));

        fixture("""
                void probe(Integer? number) { print(className(number)); }
                shared void run() {
                    print(className(1.5));
                    print(className(Byte(1)));
                    print(className(true));
                    print(className("text"));
                    probe(null);
                    probe(42);
                }
                """);
        var linked = command(withUpstreamRuntime(runtime, "--out", "names", "--entry", "run", "test.ceylon"));
        assertEquals(0, linked.exit, linked.err);
        assertBatchExit("", packFixture("names.jar", "names/classes"));
        assertBatchExit("""
                ceylon.language.Float
                ceylon.language.Byte
                ceylon.language.true_
                ceylon.language.String
                ceylon.language.null_
                ceylon.language.Integer
                """, process("java", List.of("-Xverify:all", "--limit-modules", "java.base", "-cp",
                "names.jar" + File.pathSeparator + upstreamRuntimeClassPath(runtime),
                "org.eclipse.ceylon.fenix.generated.Program")));

        assertGroupedApplicationRejections("unsupported-boxed-names", List.of("1.5", "Byte(1)", "true", "\"text\"", "number").stream()
                .map(expression -> new Refusal("void probe(Integer? number) { print(className(" + expression + ")); }\nshared void run() {}",
                        "No public boxed representation for")).toList(),
                "--language-runtime", nativeArchive.toString());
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
        assertPackagedStreamFixtures("batch-exit", "fixed-tuple", "stream-chain");
    }

    @Test void linkedTupleValidatesTheBorrowedSequenceBeforeTraversal() throws Exception {
        fixture("""
                Integer[] relay(Integer[] input) => input;
                shared void run() {
                    value tail = relay((3..1).reversed[0..1]);
                    value small = ["label",*tail];
                    for (item in small) {
                        if (is String item) { print(item); }
                        else { print(item); }
                    }
                    value indexed = [0,*tail];
                    print(indexed[1] else -1);
                    Integer dynamicIndex = 2;
                    print(indexed[dynamicIndex] else -1);
                    value wide = -9223372036854775808..9223372036854775807;
                    value nativeTail = relay(wide.reversed);
                    print("before tuple");
                    try {
                        value tuple = ["unchecked",*nativeTail];
                        print("constructed");
                        for (item in tuple) {
                            if (is String item) { print(item); }
                            else { print(item); }
                        }
                    } catch (OverflowException failure) {
                        print("checked before traversal");
                    }
                }
                """);
        var runtime = stageUpstreamRuntime();
        var linked = command(withUpstreamRuntime(runtime, "--out", "linked", "--entry", "run", "test.ceylon"));
        assertEquals(0, linked.exit, linked.err);
        assertEquals("", linked.err);
        var execution = process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                "linked/classes" + File.pathSeparator + upstreamRuntimeClassPath(runtime),
                "org.eclipse.ceylon.fenix.generated.Program"));
        assertBatchExit("label\n1\n2\n1\n2\nbefore tuple\nchecked before traversal\n", execution);
    }

    @Test void sequenceViewsRangesAndJoinsRunInClassesAndJars() throws Exception {
        assertPackagedStreamFixtures("view-stage-exit", "range-tuple-batch-exit", "joined-sequence");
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
        assertStreamExitRunsInClassesAndJars("collection-composition-batch-exit");
    }

    @Test void lazyMapRetainsCallbackEffectsBeforeTypedFailureInClassesAndJars() throws Exception {
        assertLinkedExecutableJar(assertStreamExitRunsInClassesAndJars("lazy-map-capture-and-throw"));
        for (var output : List.of("app", "linked")) {
            var mappings = Files.readString(dir.resolve(output).resolve("source-map.tsv"));
            assertTrue(mappings.contains("\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/Iterable.ceylon\t409\t37\n"), mappings);
        }
    }

    @Test void appliedStreamColumnsNormalizeRetainedCallbacksInClassesAndJars() throws Exception {
        var trace = assertStreamExitRunsInClassesAndJars("""
                class Cursor() satisfies Iterator<String?> {
                    variable Integer position = 0;
                    shared actual String?|Finished next() {
                        position++;
                        if (position == 1) { return null; }
                        if (position == 2) { return "right"; }
                        return finished;
                    }
                }
                class Source() satisfies {String?+} {
                    shared actual Iterator<String?> iterator() { print("open"); return Cursor(); }
                }
                [Iterable<Text,Absent>,Iterable<Count,Absent>]
                project<Item,Text,Count,Absent>(Iterable<Item,Absent> source, Text(Item) text, Count(Item) count)
                        given Absent satisfies Null
                        => [source.map(text), source.map(count)];
                String? text(String? item) { print("text callback"); return item; }
                Integer count(String? item) { print("count callback"); return if (exists item) then 1 else 0; }
                shared void run() {
                    let ([labels,counts] = project<String?,String?,Integer,Nothing>(Source(), text, count));
                    print("built");
                    for (label in labels) { print(label else "missing"); }
                    for (number in counts) { print(number); }
                }
                """, "built\nopen\ntext callback\nmissing\ntext callback\nright\n"
                        + "open\ncount callback\n0\ncount callback\n1\n");
        assertLinkedExecutableJar(trace);
        for (var output : List.of("app", "linked"))
            assertTrue(Files.readString(dir.resolve(output).resolve("source-map.tsv"))
                    .contains("/Iterable.ceylon\t409\t37"), output);
    }

    @Test void lazyEntryMapRetainsNullableItemsAndSharedCallbackStateInClassesAndJars() throws Exception {
        assertLinkedExecutableJar(assertStreamExitRunsInClassesAndJars("entry-map-inline-callback"));
        for (var output : List.of("app", "linked")) {
            var mappings = Files.readString(dir.resolve(output).resolve("source-map.tsv"));
            assertTrue(mappings.contains("\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/Iterable.ceylon\t409\t37\n"), mappings);
        }
    }

    @Test void lazyEntryMapStopsAtTypedFailureAndRunsCleanupInClassesAndJars() throws Exception {
        assertLinkedExecutableJar(assertStreamExitRunsInClassesAndJars("entry-map-capture-and-cleanup"));
        var language = "\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/";
        for (var output : List.of("app", "linked")) {
            var mappings = Files.readString(dir.resolve(output).resolve("source-map.tsv"));
            for (var location : List.of("Iterable.ceylon\t409\t37", "Iterable.ceylon\t1263\t27",
                    "Entry.ceylon\t20\t31", "Entry.ceylon\t25\t16", "Entry.ceylon\t28\t17"))
                assertTrue(mappings.contains(language + location + "\n"),
                        () -> "Missing original mapping in " + output + " for " + location);
        }
    }

    @Test void sequenceTupleAndCallArgumentsRunInClassesAndExecutableJars() throws Exception {
        assertLinkedExecutableJar(assertPackagedStreamFixtures(
                "sequence-and-tuple-overnight-batch-exit", "direct-call-arguments-batch-exit"));
    }

    @Test void pairedStreamBatchExitRunsInClassesAndExecutableJars() throws Exception {
        assertLinkedExecutableJar(assertStreamExitRunsInClassesAndJars("paired-stream-batch-exit"));
        var mappings = Files.readString(dir.resolve("app/source-map.tsv"));
        for (String original : List.of("pairs.ceylon\t", "zip.ceylon\t56\t", "Iterable.ceylon\t1313\t"))
            assertTrue(mappings.contains("/" + original), mappings);
    }

    @Test void linkedGenericProducersKeepTheirCheckedPayloadsAndAbsence() throws Exception {
        fixture("""
                Iterable<Output, Null> relay<Input, Output>({Input*} seed, Output(Input) transform) {
                    return object satisfies Iterable<Output, Null> {
                        shared actual Iterator<Output> iterator() {
                            print("open");
                            value upstream = seed.iterator();
                            return object satisfies Iterator<Output> {
                                shared actual Output|Finished next() {
                                    if (!is Finished item = upstream.next()) { return transform(item); }
                                    return finished;
                                }
                            };
                        }
                    };
                }
                {String+} exported(Integer stamp) => {"", "Ω", "😀"};
                Integer[] stored() => {1}.sequence();
                void observe({Integer?*} items, Integer(Integer,Integer?) combine) {
                    items.each((Integer? item) { print(item else -1); });
                }
                shared void run() {
                    value texts = exported(0);
                    value transformed = relay(texts, (String word) { print("text"); return "[" + word + "]"; });
                    print("built");
                    for (word in transformed) { print(word); }
                    for (word in transformed) { print(word); }
                    value copied = relay({4, null}, (Integer? item) { print("number"); return item; });
                    observe(copied, (Integer sum, Integer? item) => sum);
                    print(stored().size);
                }
                """);
        var runtime = stageUpstreamRuntime();
        var compiled = command(withUpstreamRuntime(runtime, "--out", "transport", "--entry", "run", "test.ceylon"));
        assertEquals(0, compiled.exit(), compiled.err());
        assertEquals("", compiled.err());
        assertBatchExit("", packFixture("transport.jar", "transport/classes"));
        assertFalse(jarClassDigests(dir.resolve("transport.jar")).containsKey("ceylon/language/Iterator.class"));

        var expected = """
                built
                open
                text
                []
                text
                [Ω]
                text
                [😀]
                open
                text
                []
                text
                [Ω]
                text
                [😀]
                open
                number
                4
                number
                -1
                1
                """;
        var main = UPSTREAM_PROGRAM.replace('/', '.');
        for (String application : List.of("transport/classes", "transport.jar")) {
            var classpath = application + File.pathSeparator + upstreamRuntimeClassPath(runtime);
            assertBatchExit(expected, process("java", List.of("-Xverify:all", "--limit-modules", "java.base",
                    "-cp", classpath, main)));
        }

        Files.writeString(dir.resolve("ObserveProducer.java"), """
                import java.util.Arrays;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                public class ObserveProducer {
                    public static void main(String[] args) throws Exception {
                        var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
                        var factories = Arrays.stream(program.getDeclaredMethods())
                                .filter(method -> method.getReturnType() == ceylon.language.Iterable.class
                                        && Arrays.equals(method.getParameterTypes(), new Class<?>[]{long.class})).toList();
                        if (factories.size() != 1) throw new AssertionError(factories);
                        var factory = factories.getFirst();
                        factory.setAccessible(true);
                        var stream = (ceylon.language.Iterable<?,?>) factory.invoke(null, 0L);
                        System.out.println(((ReifiedType) stream).$getType$());
                        for (Class<?> protocol : new Class<?>[]{ceylon.language.Iterable.class, ceylon.language.Iterator.class})
                            if (!protocol.getProtectionDomain().getCodeSource().getLocation().getPath().endsWith(args[0]))
                                throw new AssertionError(protocol);
                        var left = stream.iterator();
                        var right = stream.iterator();
                        if (left == right) throw new AssertionError("cursor reuse");
                        for (String expected : java.util.List.of("", "Ω", "😀")) {
                            for (var cursor : java.util.List.of(left, right)) {
                                if (!(cursor.next() instanceof ceylon.language.String actual) || !actual.toString().equals(expected))
                                    throw new AssertionError(expected);
                            }
                        }
                        var end = ceylon.language.finished_.get_();
                        if (left.next() != end || left.next() != end || right.next() != end)
                            throw new AssertionError("Finished identity");
                        System.out.println("public boxes, independent cursors and Finished identity");
                    }
                }
                """);
        var classpath = "transport.jar" + File.pathSeparator + upstreamRuntimeClassPath(runtime);
        assertBatchExit("", process("javac", List.of("-encoding", "UTF-8", "-cp", classpath, "ObserveProducer.java")));
        assertBatchExit("""
                ceylon.language.impl.BaseIterable<ceylon.language.String,ceylon.language.Nothing>
                public boxes, independent cursors and Finished identity
                """, process("java", List.of("-Xverify:all", "--limit-modules", "java.base", "-cp",
                "." + File.pathSeparator + classpath, "ObserveProducer", runtime.getFileName().toString())));
    }

    @Test void entryRecordStageExitRunsInClassesAndExecutableJars() throws Exception {
        assertLinkedExecutableJar(assertStreamExitRunsInClassesAndJars("entry-record-stage-exit"));
        var mappings = Files.readString(dir.resolve("app/source-map.tsv"));
        assertTrue(mappings.contains("/Entry.ceylon\t34\t32"), mappings);
    }

    @Test void originalEntryProducersRunInClassesAndExecutableJars() throws Exception {
        assertLinkedExecutableJar(assertPackagedStreamFixtures(
                "indexed-producer-stage-exit", "entry-indexed-batch-exit", "fixed-pair-projection-batch-exit"));
        var mappings = Files.readString(dir.resolve("app/source-map.tsv"));
        for (String original : List.of("Entry.ceylon\t20\t", "zip.ceylon\t32\t34", "pairs.ceylon\t50\t",
                "Iterable.ceylon\t1263\t", "Empty.ceylon\t89\t", "Singleton.ceylon\t209\t",
                "Entry.ceylon\t34\t", "Iterable.ceylon\t409\t", "unzip.ceylon\t62\t", "unzip.ceylon\t63\t",
                "unzip.ceylon\t44\t", "unzip.ceylon\t45\t", "pairs.ceylon\t88\t"))
            assertTrue(mappings.contains("/" + original), () -> "Missing original mapping for " + original);
    }

    private void assertLinkedExecutableJar(String expected) throws Exception {
        assertLinkedExecutableJar(expected, String.join(" ", upstreamRuntimeEntries()));
    }

    private void assertLinkedExecutableJar(String expected, String runtime) throws Exception {
        Files.writeString(dir.resolve("linked-exit.mf"), """
                Manifest-Version: 1.0
                Main-Class: org.eclipse.ceylon.fenix.generated.Program
                Class-Path: %s

                """.formatted(runtime));
        var jar = packFixture("linked-executable.jar", "linked/classes", "--manifest", dir.resolve("linked-exit.mf").toString());
        assertEquals(0, jar.exit, jar.err);
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-jar", "linked-executable.jar")));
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
        String mainClass = "org.eclipse.ceylon.fenix.generated.Program";
        // Exercise both products through the command and run each in a fresh JVM.
        // The relocated distribution cases cover Java source-file launch.
        var compiled = command("--out", "app", "--entry", "run", "test.ceylon");
        assertEquals(0, compiled.exit, compiled.err);
        assertEquals("", compiled.err);
        var packed = packFixture("app.jar", "app/classes", "--main-class", mainClass);
        assertEquals(0, packed.exit, packed.err);
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp", "app/classes", mainClass)));
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-jar", "app.jar")));

        var runtime = stageUpstreamRuntime();
        var linked = command(withUpstreamRuntime(runtime, "--out", "linked", "--entry", "run", "test.ceylon"));
        assertEquals(0, linked.exit, linked.err);
        assertEquals("", linked.err);
        assertFalse(Files.exists(dir.resolve("linked/classes/ceylon/language/Integer.class")));
        var linkedJar = packFixture("linked.jar", "linked/classes");
        assertEquals(0, linkedJar.exit, linkedJar.err);
        for (String application : List.of("linked/classes", "linked.jar"))
            assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp",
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
        for (var mode : List.of("embedded", "linked")) {
            var arguments = new ArrayList<>(List.of("--out", mode, "--entry", "run"));
            if (mode.equals("linked")) arguments.addAll(upstreamRuntimeOptions(upstream));
            arguments.add("test.ceylon");
            var built = command(arguments.toArray(String[]::new));
            assertEquals(0, built.exit, built.err);
            assertEquals("", built.err);
            var classes = dir.resolve(mode + "/classes");
            assertEquals(mode.equals("embedded"), Files.isRegularFile(classes.resolve("ceylon/language/AssertionError.class")));
            assertFalse(Files.exists(classes.resolve("ceylon/language/Integer.class")));
            var cp = classes + (mode.equals("linked") ? File.pathSeparator + upstreamRuntimeClassPath(upstream) : "");
            var run = process("java", List.of("--limit-modules", "java.base", "-cp", cp,
                    "org.eclipse.ceylon.fenix.generated.Program"));
            assertEquals(1, run.exit, run.err);
            assertEquals("first pass\nsecond pass\nafter passing\ntested\nfailing left\nfailing right\n", run.out);
            assertTrue(run.err.startsWith(message), run.err);
        }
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
        assertTrue(Files.isRegularFile(classes.resolve("ceylon/language/AssertionError.class")));
        var map = Files.readString(dir.resolve("app/source-map.tsv"));
        assertTrue(map.contains("test.ceylon\t4\t13"), map);
        var run = process("java", List.of("--limit-modules", "java.base", "-cp", classes.toString(),
                "org.eclipse.ceylon.fenix.generated.Program"));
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
            var map = Files.readString(dir.resolve(out + "/source-map.tsv"));
            assertTrue(map.contains("test.ceylon\t11\t"), map);
            var cp = classes.toString();
            if (failed == conditions.size() - 1) {
                var app = out + ".jar";
                var packed = packFixture(app, cp);
                assertEquals(0, packed.exit, packed.err);
                cp = app;
            }
            var run = process("java", List.of("--limit-modules", "java.base", "-cp", cp + File.pathSeparator + upstreamRuntimeClassPath(runtime),
                    "org.eclipse.ceylon.fenix.generated.Program"));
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

    @Test void typedOverflowCatchRunsWithEmbeddedAndLinkedOwners() throws Exception {
        var expected = assertStreamExitRunsInClassesAndJars("""
                Integer fail(OverflowException failure) {
                    throw failure;
                }
                shared void run() {
                    value saved = OverflowException("saved");
                    try {
                        print("before");
                        print(fail(saved));
                        print("after");
                    } catch (OverflowException caught) {
                        print(caught === saved);
                    }
                    print("done");
                }
                """, "before\ntrue\ndone\n");
        try (var embedded = new JarFile(dir.resolve("app.jar").toFile());
             var linked = new JarFile(dir.resolve("linked.jar").toFile());
             var boxed = new JarFile(dir.resolve(upstreamRuntimeEntries().getFirst()).toFile())) {
            var languageClasses = embedded.stream().map(JarEntry::getName)
                    .filter(name -> name.startsWith("ceylon/language/") && name.endsWith(".class")).toList();
            assertEquals(Set.of("ceylon/language/Exception.class", "ceylon/language/OverflowException.class"),
                    new HashSet<>(languageClasses));
            for (var name : languageClasses) {
                assertTrue(Files.exists(dir.resolve("app/classes").resolve(name)), name);
                assertFalse(Files.exists(dir.resolve("linked/classes").resolve(name)), name);
                assertNull(linked.getJarEntry(name), name);
                assertNotNull(boxed.getJarEntry(name), name);
            }
            assertNotNull(embedded.getJarEntry("META-INF/ceylon-language-LICENSE"));
            assertFalse(embedded.stream().map(JarEntry::getName).anyMatch(name -> name.endsWith("Value.class")));
        }
        copyRuntimeFixture(dir.resolve("finished.jar"));
        var compiled = command("--out", "with-finished", "--entry", "run", "--language-runtime", "finished.jar", "test.ceylon");
        assertEquals(0, compiled.exit, compiled.err);
        assertTrue(Files.exists(dir.resolve("with-finished/classes/ceylon/language/Exception.class")));
        assertTrue(Files.exists(dir.resolve("with-finished/classes/ceylon/language/OverflowException.class")));
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp",
                "with-finished/classes" + File.pathSeparator + "finished.jar", "org.eclipse.ceylon.fenix.generated.Program")));
    }

    @Test void exactAssertionErrorCatchRunsWithEmbeddedAndLinkedOwners() throws Exception {
        fixture("""
                import ceylon.language { Failure=AssertionError }
                String message() { print("message"); return "saved text"; }
                void throwSaved(Failure saved) { throw saved; }
                shared void run() {
                    value saved = Failure(message());
                    try {
                        throwSaved(saved);
                        print("unexpected tail");
                    } catch (Failure caught) { print(caught === saved); }
                    print("done");
                }
                shared void escapes() { throw Failure(message()); }
                """);
        copyRuntimeFixture(dir.resolve("finished.jar"));
        var upstream = upstreamLanguageJar();
        String main = "org.eclipse.ceylon.fenix.generated.Program";
        var owner = "ceylon/language/AssertionError.class";
        for (var mode : List.of("embedded", "finished", "boxed")) {
            var args = new ArrayList<>(List.of("--out", mode, "--entry", "run"));
            var runtime = switch (mode) {
                case "finished" -> File.pathSeparator + "finished.jar";
                case "boxed" -> File.pathSeparator + upstreamRuntimeClassPath(upstream);
                default -> "";
            };
            if (mode.equals("boxed")) args.addAll(upstreamRuntimeOptions(upstream));
            if (mode.equals("finished")) args.addAll(List.of("--language-runtime", "finished.jar"));
            args.add("test.ceylon");
            var compiled = command(args.toArray(String[]::new));
            assertEquals(0, compiled.exit, compiled.err);
            assertEquals(1, compiled.err.lines().count(), compiled.err);
            assertTrue(compiled.err.contains("warning: discouraged 'catch' type"), compiled.err);
            assertTrue(compiled.err.contains("is not a subtype of 'Exception'"), compiled.err);
            var map = Files.readString(dir.resolve(mode + "/source-map.tsv"));
            assertTrue(map.contains("test.ceylon\t3\t34\n"), map);
            assertTrue(map.contains("test.ceylon\t9\t7\n"), map);
            var classes = dir.resolve(mode + "/classes");
            assertEquals(!mode.equals("boxed"), Files.isRegularFile(classes.resolve(owner)));
            assertFalse(Files.exists(classes.resolve("ceylon/language/Integer.class")));
            assertFalse(Files.exists(classes.resolve("ceylon/language/OverflowException.class")));
            assertBatchExit("message\ntrue\ndone\n", process("java", List.of("--limit-modules", "java.base", "-cp",
                    classes + runtime, main)));
            if (mode.equals("finished")) continue;
            var jarPath = mode + "-app.jar";
            var packaged = packFixture(jarPath, classes.toString());
            assertEquals(0, packaged.exit, packaged.err);
            try (var jar = new JarFile(dir.resolve(jarPath).toFile())) {
                assertEquals(mode.equals("embedded"), jar.getJarEntry(owner) != null);
            }
            assertBatchExit("message\ntrue\ndone\n", process("java", List.of("--limit-modules", "java.base", "-cp",
                    jarPath + runtime, main)));
        }
        var compiled = command(withUpstreamRuntime(upstream, "--out", "failure", "--entry", "escapes", "test.ceylon"));
        assertEquals(0, compiled.exit, compiled.err);
        var failure = process("java", List.of("--limit-modules", "java.base", "-cp",
                "failure/classes" + File.pathSeparator + upstreamRuntimeClassPath(upstream), main));
        assertEquals(1, failure.exit, failure.err);
        assertEquals("message\n", failure.out);
        assertTrue(failure.err.startsWith("Exception in thread \"main\" ceylon.language.AssertionError \"saved text\""
                + System.lineSeparator()), failure.err);
    }

    @Test void catchlessFinallyRunsBeforeAssertionHandlersInClassesAndJar() throws Exception {
        fixture("""
                class Rank(shared Integer n) satisfies Comparable<Rank> {
                    shared actual Comparison compare(Rank other) { print(n); return n <=> other.n; }
                }
                String? markLabel(String? label) { print("label"); return label; }
                Integer|String markToken(Integer|String token) { print("token"); return token; }
                Rank parseRank(String? label, Integer|String token) {
                    "need a positive, labeled integer"
                    assert (exists title = markLabel(label), is Integer n = markToken(token), n > 0);
                    print(title);
                    return Rank(n);
                }
                void report(String? label, Integer|String raw) {
                    try {
                        try {
                            value rank = parseRank(label, raw);
                            value base = Rank(3);
                            print(smallest(rank, base).n);
                            print(largest(rank, base).n);
                        } finally { print("cleanup"); }
                    } catch (AssertionError failure) { print("invalid"); }
                }
                shared void run() { report("ok", 2); report(null, 2); report("bad", "oops"); }
                """);
        var built = command("--out", "app", "--entry", "run", "test.ceylon");
        assertEquals(0, built.exit, built.err);
        assertEquals(1, built.err.lines().count(), built.err);
        assertTrue(built.err.contains("warning: discouraged 'catch' type: 'AssertionError'"), built.err);
        var map = Files.readString(dir.resolve("app/source-map.tsv"));
        assertTrue(map.contains("test.ceylon\t19\t11\n"), map);
        var java = Files.readString(dir.resolve("app/src/org/eclipse/ceylon/fenix/generated/Program.java"));
        assertEquals(1, java.lines().filter(line -> line.contains("} finally {")).count(), java);
        assertEquals(1, java.lines().filter(line -> line.contains("} catch (")).count(), java);
        String main = "org.eclipse.ceylon.fenix.generated.Program";
        var packed = packFixture("app.jar", "app/classes", "--main-class", main);
        assertEquals(0, packed.exit, packed.err);
        var expected = "label\ntoken\nok\n3\n2\n3\n3\ncleanup\nlabel\ncleanup\ninvalid\nlabel\ntoken\ncleanup\ninvalid\n";
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp", "app/classes", main)));
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-jar", "app.jar")));
    }

    @Test void nothingResultsPreserveOrderAndTheThrownInstanceInClassesAndJar() throws Exception {
        try (var input = getClass().getResourceAsStream("/programs/nothing-results.ceylon")) {
            fixture(new String(input.readAllBytes(), StandardCharsets.UTF_8));
        }
        var built = command("--out", "app", "--entry", "run", "test.ceylon");
        assertEquals(0, built.exit, built.err);
        assertEquals(7, built.err.lines().count(), built.err);
        assertTrue(built.err.lines().allMatch(line -> line.contains("warning: discouraged 'catch' type: 'AssertionError'")), built.err);
        var map = Files.readString(dir.resolve("app/source-map.tsv"));
        assertTrue(map.contains("test.ceylon\t3\t"), map);
        assertTrue(map.contains("test.ceylon\t25\t"), map);
        String main = "org.eclipse.ceylon.fenix.generated.Program";
        var packed = packFixture("app.jar", "app/classes", "--main-class", main);
        assertEquals(0, packed.exit, packed.err);
        var expected = "ok\nleft\nfail\ncleanup\ntrue\ndirect left\nown argument\nfail\ntrue\n"
                + "fail\ntrue\nfail\ntrue\nfail\ntrue\nlocal argument\ntrue\ntrue\nfail\ntrue\n";
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp", "app/classes", main)));
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-jar", "app.jar")));
    }

    @Test void originalNothingGetterRunsInEmbeddedClassesAndOrderingLinkedJar() throws Exception {
        try (var source = getClass().getResourceAsStream("/programs/original-nothing.ceylon")) {
            fixture(new String(source.readAllBytes(), StandardCharsets.UTF_8));
        }
        var runtime = upstreamLanguageJar();
        String owner = "ceylon/language/AssertionError.class";
        String main = "org.eclipse.ceylon.fenix.generated.Program";
        String expected = "ok\ncleanup\nfalse\n";
        var embedded = command("--out", "app", "--entry", "run", "test.ceylon");
        var linked = command(withUpstreamRuntime(runtime, "--out", "linked", "--entry", "run", "test.ceylon"));
        for (var built : List.of(embedded, linked)) {
            assertEquals(0, built.exit, built.err);
            assertEquals(2, built.err.lines().count(), built.err);
            assertTrue(built.err.lines().allMatch(line -> line.contains("warning: discouraged 'catch' type: 'AssertionError'")), built.err);
        }
        for (String app : List.of("app", "linked")) {
            var map = Files.readString(dir.resolve(app + "/source-map.tsv"));
            assertTrue(map.contains("ceylon/language/nothing.ceylon\t21\t13\n"), map);
            assertTrue(map.contains("test.ceylon\t2\t51\n"), map);
            assertEquals(app.equals("app"), Files.isRegularFile(dir.resolve(app + "/classes").resolve(owner)));
        }
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp", "app/classes", main)));
        var packed = packFixture("getter.jar", "linked/classes");
        assertEquals(0, packed.exit, packed.err);
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp",
                "getter.jar" + File.pathSeparator + upstreamRuntimeClassPath(runtime), main)));
        try (var application = new JarFile(dir.resolve("getter.jar").toFile());
             var language = new JarFile(runtime.toFile())) {
            assertNotNull(application.getJarEntry(main.replace('.', '/') + ".class"));
            assertNotNull(language.getJarEntry(owner));
            for (var entry : language.stream().filter(item -> item.getName().endsWith(".class")).toList())
                assertNull(application.getJarEntry(entry.getName()), entry.getName());
        }

        fixture("String get() => nothing; shared void run() { print(get()); }");
        var uncaught = command("--out", "uncaught", "--entry", "run", "test.ceylon");
        assertEquals(0, uncaught.exit, uncaught.err);
        assertEquals("", uncaught.err);
        var failed = process("java", List.of("--limit-modules", "java.base", "-cp", "uncaught/classes", main));
        assertEquals(1, failed.exit, failed.err);
        assertEquals("", failed.out);
        String prefix = "Exception in thread \"main\" ceylon.language.AssertionError \"Assertion failed: nothing may not be evaluated"
                + System.lineSeparator() + "\tviolated false\"" + System.lineSeparator();
        assertTrue(failed.err.startsWith(prefix), failed.err);
    }

    @Test void resourceProtocolsKeepThrowableIdentityWithEmbeddedAndExplicitOwners() throws Exception {
        try (var source = getClass().getResourceAsStream("/programs/resource-protocols.ceylon")) {
            fixture(new String(source.readAllBytes(), StandardCharsets.UTF_8));
        }
        var runtime = upstreamLanguageJar();
        var embedded = command("--out", "app", "--entry", "run", "test.ceylon");
        var linked = command(withUpstreamRuntime(runtime, "--out", "linked", "--entry", "run", "test.ceylon"));
        for (var built : List.of(embedded, linked)) {
            assertEquals(0, built.exit, built.err);
            assertEquals("", built.err);
        }
        try (var library = new JarFile(runtime.toFile())) {
            for (String name : List.of("OverflowException", "Exception", "AssertionError")) {
                String owner = "ceylon/language/" + name + ".class";
                assertTrue(Files.isRegularFile(dir.resolve("app/classes").resolve(owner)), owner);
                assertFalse(Files.exists(dir.resolve("linked/classes").resolve(owner)), owner);
                assertNotNull(library.getJarEntry(owner), owner);
            }
            for (String name : List.of("Throwable", "Usable", "Destroyable", "Obtainable")) {
                String owner = "ceylon/language/" + name + ".class";
                assertFalse(Files.exists(dir.resolve("app/classes").resolve(owner)), owner);
                assertFalse(Files.exists(dir.resolve("linked/classes").resolve(owner)), owner);
            }
        }
        for (String output : List.of("app", "linked")) {
            var map = Files.readString(dir.resolve(output + "/source-map.tsv"));
            for (String original : List.of("Usable", "Destroyable", "Obtainable"))
                assertTrue(map.contains("ceylon/language/" + original + ".ceylon\t"), map);
        }

        Files.writeString(dir.resolve("ResourceObserver.java"), """
                import java.lang.reflect.*;
                import java.util.*;
                public final class ResourceObserver {
                    private static void require(boolean result) {
                        if (!result) throw new AssertionError("Unexpected resource protocol or cause");
                    }
                    private static Throwable failure(String owner) throws Exception {
                        return (Throwable) Class.forName("ceylon.language." + owner)
                                .getConstructor(String.class).newInstance(owner);
                    }
                    public static void main(String[] args) throws Exception {
                        Class<?> program = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
                        var protocols = Arrays.stream(program.getDeclaredClasses()).filter(Class::isInterface).toList();
                        require(protocols.size() == 3 && protocols.stream().allMatch(p -> Modifier.isPrivate(p.getModifiers())));
                        var common = protocols.stream().filter(p -> p.getDeclaredMethods().length == 0)
                                .findFirst().orElseThrow();
                        require(common.getInterfaces().length == 0);
                        for (int slotCount : List.of(1, 2)) {
                            var protocol = protocols.stream().filter(p -> p.getDeclaredMethods().length == slotCount)
                                    .findFirst().orElseThrow();
                            require(Arrays.equals(protocol.getInterfaces(), new Class<?>[] {common}));
                            var slots = Arrays.asList(protocol.getDeclaredMethods());
                            require(slots.stream().allMatch(slot -> slot.getReturnType() == void.class));
                            require(slots.stream().filter(slot -> Arrays.equals(slot.getParameterTypes(),
                                    new Class<?>[] {Throwable.class})).count() == 1);
                            require(slots.stream().filter(slot -> slot.getParameterCount() == 0).count() == slotCount - 1);
                        }
                        var checks = Arrays.stream(program.getDeclaredMethods()).filter(method ->
                                method.getReturnType() == boolean.class && Arrays.equals(method.getParameterTypes(),
                                    new Class<?>[] {Throwable.class, Throwable.class})).toList();
                        require(checks.size() == 1);
                        var hasCause = checks.getFirst();
                        hasCause.setAccessible(true);
                        for (String owner : List.of("OverflowException", "AssertionError")) {
                            var primary = failure(owner);
                            var cause = failure(owner.equals("AssertionError") ? "OverflowException" : "AssertionError");
                            require(Boolean.FALSE.equals(hasCause.invoke(null, primary, cause)));
                            if (args.length == 0) {
                                primary.initCause(cause);
                            } else if (owner.equals("AssertionError")) {
                                primary = (Throwable) primary.getClass().getConstructor(String.class, Throwable.class)
                                        .newInstance(owner, cause);
                            } else {
                                // Upstream OverflowException fixes the cause at construction. Use
                                // its base type's cause-taking constructor to exercise this branch.
                                var description = Class.forName("ceylon.language.String");
                                primary = (Throwable) primary.getClass().getSuperclass()
                                        .getConstructor(description, Throwable.class).newInstance(null, cause);
                            }
                            require(Boolean.TRUE.equals(hasCause.invoke(null, primary, cause)));
                            require(Boolean.FALSE.equals(hasCause.invoke(null, primary, primary)));
                        }
                        program.getMethod("main", String[].class).invoke(null, (Object) new String[0]);
                    }
                }
                """);
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", "25", "-proc:none",
                "-d", dir.toString(), dir.resolve("ResourceObserver.java").toString()));
        String trace = "true\ntrue\ntrue\ntrue\ndestroy\nnormal\ndestroy\ntrue\nno cause\n"
                + "obtain\nrelease\nnormal\nrelease\ntrue\nno cause\n";
        assertBatchExit(trace, process("java", List.of("--limit-modules", "java.base", "-cp",
                "app/classes" + File.pathSeparator + ".", "ResourceObserver")));
        assertBatchExit(trace, process("java", List.of("--limit-modules", "java.base", "-cp",
                "linked/classes" + File.pathSeparator + upstreamRuntimeClassPath(runtime) + File.pathSeparator + ".",
                "ResourceObserver", "upstream")));
    }

    @Test void r3ResourceWitnessRunsInFiveFormsWithVerifiedOwners() throws Exception {
        try (var source = getClass().getResourceAsStream("/programs/r3-resource-exit.ceylon")) {
            fixture(new String(source.readAllBytes(), StandardCharsets.UTF_8));
        }
        String expected;
        try (var oracle = getClass().getResourceAsStream("/programs/r3-resource-exit.txt")) {
            expected = new String(oracle.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
        var runtime = stageUpstreamRuntime();
        var embedded = command("--out", "app", "--entry", "run", "test.ceylon");
        var linked = launchWithCache(withUpstreamRuntime(runtime, "--out", "linked", "--entry", "run", "test.ceylon"));
        for (var built : List.of(embedded, linked)) {
            assertEquals(0, built.exit, built.err);
            assertEquals(1, built.err.lines().count(), built.err);
            assertTrue(built.err.contains("warning: discouraged 'catch' type: 'AssertionError'"), built.err);
        }
        for (String output : List.of("app", "linked")) {
            var map = Files.readString(dir.resolve(output + "/source-map.tsv"));
            for (String name : List.of("Usable", "Destroyable", "Obtainable"))
                assertTrue(map.contains("ceylon/language/" + name + ".ceylon\t"), map);
            for (int line : List.of(5, 19, 43, 44, 47, 50, 53, 55))
                assertTrue(map.contains("test.ceylon\t" + line + "\t"), map);
        }

        String main = "org.eclipse.ceylon.fenix.generated.Program";
        var embeddedJar = packFixture("embedded.jar", "app/classes", "--main-class", main);
        assertEquals(0, embeddedJar.exit, embeddedJar.err);
        var plainJar = packFixture("linked-plain.jar", "linked/classes");
        assertEquals(0, plainJar.exit, plainJar.err);
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp", "app/classes", main)));
        assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-jar", "embedded.jar")));
        for (var application : List.of("linked/classes", "linked-plain.jar"))
            assertBatchExit(expected, process("java", List.of("--limit-modules", "java.base", "-cp",
                    application + File.pathSeparator + upstreamRuntimeClassPath(runtime), main)));
        assertLinkedExecutableJar(expected);

        var embeddedClasses = directoryClassDigests(dir.resolve("app/classes"));
        var linkedClasses = directoryClassDigests(dir.resolve("linked/classes"));
        var runtimeClasses = jarClassDigests(runtime);
        assertEquals(embeddedClasses, jarClassDigests(dir.resolve("embedded.jar")));
        assertEquals(linkedClasses, jarClassDigests(dir.resolve("linked-plain.jar")));
        assertEquals(linkedClasses, jarClassDigests(dir.resolve("linked-executable.jar")));
        assertTrue(Collections.disjoint(linkedClasses.keySet(), runtimeClasses.keySet()));
        for (String name : List.of("OverflowException", "Exception", "AssertionError")) {
            String owner = "ceylon/language/" + name + ".class";
            assertTrue(embeddedClasses.containsKey(owner), owner);
            assertTrue(runtimeClasses.containsKey(owner), owner);
        }
    }

    @Test void linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava() throws Exception {
        String root = "/programs/language-slice/";
        try (var source = getClass().getResourceAsStream(root + "jvm-leaves.ceylon")) {
            fixture(new String(source.readAllBytes(), StandardCharsets.UTF_8));
        }
        var missing = command("--out", "missing", "--entry", "run", "test.ceylon");
        assertEquals(1, missing.exit, missing.err);
        assertTrue(missing.err.contains("test.ceylon:5:") && missing.err.contains("requires the JVM-leaves language runtime JAR"), missing.err);
        assertFalse(Files.exists(dir.resolve("missing")));

        var runtime = dir.resolve("relocated/leaves.jar");
        copyRuntimeFixture(runtime);
        var linked = launchWithCache("--out", "linked", "--entry", "run", "--language-runtime", runtime.toString(), "test.ceylon");
        assertEquals(0, linked.exit, linked.err);
        assertEquals("", linked.err);
        var classes = dir.resolve("linked/classes");
        String main = "org/eclipse/ceylon/fenix/generated/Program";
        var generated = Files.readString(dir.resolve("linked/src/" + main + ".java"));
        var sourceMap = Files.readString(dir.resolve("linked/source-map.tsv"));
        for (String call : List.of("ceylon.language.identityHash_.identityHash(", "ceylon.language.infinity_.get_(")) {
            assertTrue(generated.contains(call), call);
            int line = generated.substring(0, generated.indexOf(call)).lines().toArray().length;
            assertTrue(sourceMap.lines().anyMatch(row -> row.startsWith(line + "\t")
                    && row.contains("test.ceylon\t" + (call.contains("identityHash") ? "5\t" : "11\t"))), sourceMap);
        }
        var calls = instructions(Files.readAllBytes(classes.resolve(main + ".class"))).stream()
                .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                .filter(call -> call.owner().asInternalName().startsWith("ceylon/language/"))
                .map(CompileCommandTest::memberKey).toList();
        assertTrue(calls.contains("ceylon/language/identityHash_.identityHash(Ljava/lang/Object;)J"), calls::toString);
        assertTrue(calls.contains("ceylon/language/infinity_.get_()D"), calls::toString);
        assertTrue(Collections.disjoint(directoryClassDigests(classes).keySet(), jarClassDigests(runtime).keySet()));

        String owner = "ceylon/language/identityHash_.class";
        String record = "META-INF/ceylon-fenix/";
        try (var jar = new JarFile(runtime.toFile())) {
            byte[] hashClass = jar.getInputStream(jar.getJarEntry(owner)).readAllBytes();
            var hashCode = instructions(hashClass);
            assertEquals(1, hashCode.stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey)
                    .filter("java/lang/System.identityHashCode(Ljava/lang/Object;)I"::equals).count());
            assertTrue(java.util.stream.IntStream.range(0, hashCode.size() - 1).anyMatch(index ->
                    hashCode.get(index) instanceof InvokeInstruction call
                            && memberKey(call).equals("java/lang/System.identityHashCode(Ljava/lang/Object;)I")
                            && hashCode.get(index + 1).opcode() == Opcode.I2L), hashCode::toString);
            var bindings = new String(jar.getInputStream(jar.getJarEntry(record + "jvm-leaf-bindings.tsv")).readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(bindings.contains("\tjava.lang.Double\tPOSITIVE_INFINITY\tD\tceylon.language.infinity_\tget_\t()D"), bindings);
            var leafMap = new String(jar.getInputStream(jar.getJarEntry(record + "jvm-leaf-source-map.tsv")).readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(leafMap.contains("identityHash.ceylon\t22\t19") && leafMap.contains("infinity.ceylon\t29\t19"), leafMap);
        }
        // A valid class with the wrong return descriptor has its own self-reported entry hash.
        byte[] substitute = ClassFile.of().build(ClassDesc.of("ceylon.language.identityHash_"), ownerClass ->
                ownerClass.withMethodBody("identityHash", MethodTypeDesc.of(ConstantDescs.CD_int, ConstantDescs.CD_Object),
                        ClassFile.ACC_PUBLIC | ClassFile.ACC_STATIC, code -> code.iconst_0().ireturn()));
        var changed = dir.resolve("changed.jar");
        var spoofed = dir.resolve("spoofed.jar");
        rewriteRuntime(runtime, changed, owner, substitute);
        try (var jar = new JarFile(changed.toFile())) {
            var entries = new String(jar.getInputStream(jar.getJarEntry(record + "library-entries.tsv")).readAllBytes(), StandardCharsets.UTF_8);
            var original = entries.lines().filter(line -> line.startsWith(owner + "\t")).findFirst().orElseThrow();
            rewriteRuntime(changed, spoofed, record + "library-entries.tsv", entries.replace(original,
                    owner + "\t" + substitute.length + "\t" + sha256(substitute)).getBytes(StandardCharsets.UTF_8));
        }
        var substituted = command("--out", "substituted", "--entry", "run", "--language-runtime", "spoofed.jar", "test.ceylon");
        assertEquals(2, substituted.exit, substituted.err);
        assertTrue(substituted.err.contains("entry fingerprint mismatch"), substituted.err);
        assertFalse(Files.exists(dir.resolve("substituted")));

        var java = dir.resolve("JvmLeafObserver.java");
        try (var source = getClass().getResourceAsStream(root + "JvmLeafObserver.java")) { Files.copy(source, java); }
        var observer = Files.createDirectory(dir.resolve("observer"));
        var empty = Files.createDirectory(dir.resolve("empty"));
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", "25", "-proc:none",
                "-sourcepath", empty.toString(), "-classpath", runtime.toString(), "-d", observer.toString(), java.toString()));
        assertBatchExit("true\ntrue\n", process("java", List.of("--limit-modules", "java.base", "-cp",
                String.join(File.pathSeparator, classes.toString(), runtime.toString(), observer.toString()), "JvmLeafObserver")));
    }

    private Map<String, String> pinnedLanguageDigests() throws IOException {
        var pins = new TreeMap<String, String>();
        try (var manifest = Objects.requireNonNull(getClass().getResourceAsStream(
                "/org/eclipse/ceylon/fenix/pinned-language-sources.tsv"))) {
            for (var row : new String(manifest.readAllBytes(), UTF_8).lines().skip(1).toList()) {
                var fields = row.split("\t", -1);
                pins.put(fields[0], fields[1]);
            }
        }
        return pins;
    }

    @Test void linksSelectedContextualAndRunsRelocatedJavaObserver() throws Exception {
        var jar = dir.resolve("contextual.jar");
        copyRuntimeFixture(jar);

        var source = dir.resolve("ContextualObserver.java");
        try (var fixture = getClass().getResourceAsStream("/programs/language-slice/ContextualObserver.java")) {
            Files.copy(Objects.requireNonNull(fixture), source);
        }
        var empty = Files.createDirectory(dir.resolve("empty"));
        var classes = Files.createDirectory(dir.resolve("observer"));
        assertBatchExit("", fixtureTool("javac", List.of("--release", "25", "-proc:none", "-implicit:none",
                "-sourcepath", empty.toString(), "--module-path", empty.toString(), "-classpath", jar.toString(),
                "-d", classes.toString(), source.toString())));
        var relocated = Files.createDirectory(dir.resolve("relocated"));
        var runtime = Files.copy(jar, relocated.resolve("contextual.jar"));
        var linked = Files.move(classes, relocated.resolve("observer"));
        assertBatchExit("contextual\n", process("java", List.of("-Xverify:all", "--limit-modules", "java.base", "-cp",
                String.join(File.pathSeparator, linked.toString(), runtime.toString()), "ContextualObserver", runtime.toString())));
        assertContextualOrigin(runtime);
    }

    private static void assertContextualOrigin(Path jar) throws IOException {
        try (var archive = new JarFile(jar.toFile())) {
            var using = jarBytes(archive, "ceylon/language/Contextual$Using.class");
            var release = methodInstructions(using, "release").stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
            assertEquals(List.of("java/lang/ThreadLocal.set(Ljava/lang/Object;)V", "java/lang/ThreadLocal.remove()V"), release);
            var mappings = jarText(archive, "META-INF/ceylon-fenix/contextual-source-map.tsv").lines().toList();
            var source = "language/src/ceylon/language/Contextual.ceylon";
            for (var member : List.of("75:<init>()V", "78:get()Ljava/lang/Object;", "93:get()Ljava/lang/Object;",
                    "95:set(Ljava/lang/Object;)V", "97:set(Ljava/lang/Object;)V",
                    "103:set(Ljava/lang/Object;)V", "105:remove()V")) {
                var expected = member.split(":", 2);
                assertTrue(mappings.stream().anyMatch(line -> {
                    var fields = line.split("\t");
                    return fields.length > 5 && fields[2].equals(source) && fields[3].equals(expected[0])
                            && fields[5].equals("java.lang.ThreadLocal." + expected[1]);
                }), member);
            }
        }
    }

    @Test void linksNativeStringToSelectedCategoryAndRelocatedCallers() throws Exception {
        var output = dir.resolve("product");
        var built = output.resolve("string.jar");
        copyRuntimeFixture(built);

        var source = dir.resolve("category-contains-every.ceylon");
        var observer = dir.resolve("CategoryObserver.java");
        var nullableArrayObserver = dir.resolve("NullableArrayObserver.java");
        var collectObserver = dir.resolve("IterableCollectObserver.java");
        var sliceObserver = dir.resolve("ArraySequenceSliceObserver.java");
        var spanObserver = dir.resolve("SequenceSpanObserver.java");
        var streamObserver = dir.resolve("BooleanStreamObserver.java");
        var operatingSystemObserver = dir.resolve("OperatingSystemObserver.java");
        var primitiveArrayObserver = dir.resolve("PrimitiveArrayObserver.java");
        var wrapperIterableObserver = dir.resolve("WrapperIterableObserver.java");
        var orderingObserver = dir.resolve("CheckedOrderingObserver.java");
        var numericObserver = dir.resolve("CheckedNumericObserver.java");
        var mixedFloatObserver = dir.resolve("MixedFloatObserver.java");
        var integerParserObserver = dir.resolve("IntegerParserObserver.java");
        var completeIntegerObserver = dir.resolve("CompleteIntegerObserver.java");
        var integerParserSource = dir.resolve("integer-parser.ceylon");
        var producerRoot = dir.resolve("sources");
        var producerSource = producerRoot.resolve("producer/Finite.ceylon");
        var sliceSource = producerRoot.resolve("producer/SliceReader.ceylon");
        var spanSource = producerRoot.resolve("producer/SpanReader.ceylon");
        var leastSource = producerRoot.resolve("producer/least.ceylon");
        var greatestSource = producerRoot.resolve("producer/greatest.ceylon");
        var addSource = producerRoot.resolve("producer/addFrom.ceylon");
        var multiplySource = producerRoot.resolve("producer/multiplyFrom.ceylon");
        var mixedFloatSource = producerRoot.resolve("producer/MixedFloatCalls.ceylon");
        var integerArithmeticSource = producerRoot.resolve("producer/IntegerArithmetic.ceylon");
        var completeIntegerSource = producerRoot.resolve("producer/CompleteIntegerCalls.ceylon");
        Files.createDirectories(producerSource.getParent());
        for (var file : List.of(source, observer, nullableArrayObserver, collectObserver, sliceObserver, spanObserver,
                streamObserver, operatingSystemObserver, primitiveArrayObserver, wrapperIterableObserver, orderingObserver, numericObserver, mixedFloatObserver, integerParserObserver, completeIntegerObserver, integerParserSource,
                producerSource, sliceSource, spanSource, leastSource, greatestSource, addSource, multiplySource,
                mixedFloatSource, integerArithmeticSource, completeIntegerSource)) {
            var relative = file.startsWith(producerRoot) ? producerRoot.relativize(file).toString().replace('\\', '/')
                    : file.getFileName().toString();
            try (var fixture = getClass().getResourceAsStream("/programs/language-slice/" + relative)) {
                Files.copy(Objects.requireNonNull(fixture), file);
            }
        }
        var compiledProducer = dir.resolve("producer.jar");
        assertBatchExit("Compiled library to " + compiledProducer + System.lineSeparator(),
                command("--library", "--source-root", producerRoot.toString(), "--out", compiledProducer.toString(),
                        "--language-runtime", built.toString(), producerSource.toString(), sliceSource.toString(), spanSource.toString(),
                        leastSource.toString(), greatestSource.toString(), addSource.toString(), multiplySource.toString(), mixedFloatSource.toString(), integerArithmeticSource.toString(), completeIntegerSource.toString()));
        var shadow = Files.createDirectories(producerRoot.resolve("shadow")).resolve("local.ceylon");
        Files.writeString(shadow, """
                shared T plus<T>(T first, T second) given T satisfies Summable<T> => first;
                shared T redirect<T>(T first, T second) given T satisfies Summable<T> => plus<T>(second,first);
                """);
        var refusedForwarder = dir.resolve("refused-shadow-forwarder.jar");
        var rejectedForwarder = command("--library", "--source-root", producerRoot.toString(),
                "--out", refusedForwarder.toString(), "--language-runtime", built.toString(), shadow.toString());
        assertEquals(1, rejectedForwarder.exit, rejectedForwarder.err);
        assertTrue(rejectedForwarder.err.contains("local.ceylon:2:"), rejectedForwarder.err);
        assertFalse(Files.exists(refusedForwarder));
        var empty = Files.createDirectory(dir.resolve("empty"));
        var compiledObserver = Files.createDirectory(dir.resolve("compiled-observer"));
        assertBatchExit("", fixtureTool("javac", List.of("--release", "25", "-proc:none", "-implicit:none",
                "-sourcepath", empty.toString(), "--module-path", empty.toString(), "-classpath",
                built + File.pathSeparator + compiledProducer,
                "-d", compiledObserver.toString(), observer.toString(), nullableArrayObserver.toString(),
                collectObserver.toString(), sliceObserver.toString(), spanObserver.toString(), operatingSystemObserver.toString(),
                primitiveArrayObserver.toString(), wrapperIterableObserver.toString(), streamObserver.toString(), orderingObserver.toString(), numericObserver.toString(), mixedFloatObserver.toString(), integerParserObserver.toString(), completeIntegerObserver.toString())));
        var serializationSource = dir.resolve("SerializationHelpersObserver.java");
        try (var fixture = getClass().getResourceAsStream("/programs/language-slice/serialization/SerializationHelpersObserver.java")) {
            Files.copy(Objects.requireNonNull(fixture), serializationSource);
        }
        var checkedEmissionSource = dir.resolve("CheckedEmissionObserver.java");
        try (var fixture = getClass().getResourceAsStream("/programs/language-slice/serialization/CheckedEmissionObserver.java")) {
            Files.copy(Objects.requireNonNull(fixture), checkedEmissionSource);
        }
        var nativeHelpersSource = dir.resolve("NativeHelpersObserver.java");
        try (var fixture = getClass().getResourceAsStream("/programs/language-slice/serialization/NativeHelpersObserver.java")) {
            Files.copy(Objects.requireNonNull(fixture), nativeHelpersSource);
        }
        var genericInterfacesSource = dir.resolve("GenericInterfacesObserver.java");
        try (var fixture = getClass().getResourceAsStream("/programs/language-slice/serialization/GenericInterfacesObserver.java")) {
            Files.copy(Objects.requireNonNull(fixture), genericInterfacesSource);
        }
        var annotationProtocolsSource = dir.resolve("AnnotationProtocolsObserver.java");
        try (var fixture = getClass().getResourceAsStream("/programs/language-slice/serialization/AnnotationProtocolsObserver.java")) {
            Files.copy(Objects.requireNonNull(fixture), annotationProtocolsSource);
        }
        var nativeMetadataSource = dir.resolve("NativeMetadataObserver.java");
        try (var fixture = getClass().getResourceAsStream("/programs/language-slice/serialization/NativeMetadataObserver.java")) {
            Files.copy(Objects.requireNonNull(fixture), nativeMetadataSource);
        }
        var serializationClasses = Files.createDirectory(dir.resolve("serialization-classes"));
        assertBatchExit("", fixtureTool("javac", List.of("--release", "25", "-proc:none", "-implicit:none",
                "-sourcepath", empty.toString(), "--module-path", empty.toString(), "-classpath", built.toString(),
                "-d", serializationClasses.toString(), serializationSource.toString(), checkedEmissionSource.toString(),
                nativeHelpersSource.toString(), genericInterfacesSource.toString(), nativeMetadataSource.toString(), annotationProtocolsSource.toString())));
        var serializationOwner = "ceylon/language/serialization/SerializationHelpersObserver";
        var serializationJar = dir.resolve("serialization-observer.jar");
        try (var outputJar = new JarOutputStream(Files.newOutputStream(serializationJar)); var paths = Files.walk(serializationClasses)) {
            for (var entry : paths.filter(path -> Files.isRegularFile(path) && path.toString().endsWith(".class")).sorted().toList()) {
                var name = serializationClasses.relativize(entry).toString().replace(File.separatorChar, '/');
                outputJar.putNextEntry(new JarEntry(name));
                Files.copy(entry, outputJar);
                outputJar.closeEntry();
            }
        }
        var relocated = Files.createDirectory(dir.resolve("relocated"));
        var jar = Files.copy(built, relocated.resolve("string.jar"));
        var serialization = Files.move(serializationJar, relocated.resolve("serialization-observer.jar"));
        var producer = Files.move(compiledProducer, relocated.resolve("producer.jar"));
        var observerClasses = Files.move(compiledObserver, relocated.resolve("observer"));
        var compiled = launchWithCache("--out", "app", "--entry", "run", "--language-runtime", jar.toString(), source.toString());
        assertEquals(0, compiled.exit, compiled.err);
        var classes = Files.move(dir.resolve("app/classes"), relocated.resolve("classes"));
        assertTrue(Collections.disjoint(directoryClassDigests(classes).keySet(), jarClassDigests(jar).keySet()));
        var parsed = command("--out", "integer-app", "--entry", "run", "--language-runtime", jar.toString(), integerParserSource.toString());
        assertEquals(0, parsed.exit, parsed.err);
        var parserClasses = Files.move(dir.resolve("integer-app/classes"), relocated.resolve("integer application"));
        assertTrue(Collections.disjoint(directoryClassDigests(parserClasses).keySet(), jarClassDigests(jar).keySet()));
        assertBatchExit("128\nillegal format for Integer: unexpected character '😀'\n20\n171\n-1\n999\n10000\n-1_000\n1_0000\n-1000\n",
                process(relocated, "java", List.of("-Xverify:all", "--limit-modules", "java.base", "-cp",
                        parserClasses.getFileName() + File.pathSeparator + jar.getFileName(),
                        "org.eclipse.ceylon.fenix.generated.Program")));
        assertBatchExit("", process(relocated, "java", List.of("-Xverify:all", "--limit-modules", "java.base", "-cp",
                serialization.getFileName() + File.pathSeparator + jar.getFileName(), serializationOwner.replace('/', '.'),
                jar.getFileName().toString(), serialization.getFileName().toString())));
        assertBatchExit("true\nfalse\ntrue\nfalse\ntrue\nfalse\nfalse\ntrue\ntrue\ntrue\ntrue\n", process("java", List.of("-Xverify:all", "--limit-modules", "java.base",
                "-Xlog:class+load=info:file=mixed-float-owners.log",
                "-cp", String.join(File.pathSeparator, classes.toString(), observerClasses.toString(), producer.toString(), jar.toString()),
                "CategoryObserver", jar.toString(), classes.toString(), observerClasses.toString(), producer.toString())));
        assertUpstreamCharacterSpanLoaded("mixed-float-owners.log");

        var pins = pinnedLanguageDigests();
        assertCategoryBytecode(jar, classes, pins);
        assertNullableArrayBytecode(jar, pins);
        assertArraySequenceBytecode(jar, pins);
        assertIterableSequenceBytecode(jar, observerClasses);
        assertIterableCollectBytecode(jar, producer);
        assertArraySequenceSliceBytecode(jar, producer);
        assertSequenceSpanBytecode(jar, producer);
        assertOperatingSystemBytecode(jar, observerClasses, pins);
        assertPrimitiveArrayBytecode(jar, observerClasses);
        assertSerializationBytecode(jar);
        assertCheckedEmissionBytecode(jar);
        assertNativeHelperBytecode(jar, serialization, pins);
        assertGenericInterfaceBytecode(jar, serialization);
        assertNativeMetadataBytecode(jar, serialization);
        assertAnnotationProtocolBytecode(jar, serialization);
        assertCheckedStreamBytecode(jar, observerClasses);
        assertCheckedOrderingBytecode(jar, producer, classes, pins);
        assertCheckedNumericBytecode(jar, producer, pins);
        assertMixedFloatBytecode(jar, producer, pins);
        assertIntegerParserBytecode(jar, parserClasses, pins);
        assertCompleteIntegerBytecode(jar, producer, parserClasses, pins);

        assertGroupedApplicationRejections("unsupported-string-operands", List.of("containsEvery", "containsAny").stream()
                .map(method -> new Refusal("shared void run() { print(\"A\"." + method + "([\"A\"])); }",
                        "Linked String." + method + " requires an exact String operand")).toList(),
                "--language-runtime", jar.toString());

        var unsupportedCollect = Files.writeString(producerRoot.resolve("producer/UnsupportedCollect.ceylon"), """
                shared class UnsupportedCollect(Iterator<Integer?> cursor) satisfies Iterable<Integer?,Null> {
                    shared actual Iterator<Integer?> iterator() => cursor;
                    shared void result(Integer collecting(Integer? item)) { collect<Integer>(collecting); }
                }
                class OtherReceiver() {
                    shared void other(Iterable<Integer?,Null> source, Integer collecting(Integer? item)) {
                        source.collect<Integer?>(collecting);
                    }
                }
                class UnguardedSlice() {
                    shared Integer?[] slice(Sequence<Integer?> source, Integer from) => source.spanFrom(from);
                }
                class DifferentSequence() {
                    shared Integer?[] slice(Sequence<Integer?> source, Sequence<Integer?> other, Integer end) {
                        if (is ArraySequence<Anything> actualSource = source) { return other.spanTo(end); }
                        return source;
                    }
                }
                class OutsideTrueArm() {
                    shared Integer?[] slice(Sequence<Integer?> source, Integer length) {
                        if (is ArraySequence<Anything> actualSource = source) { return source; }
                        return source.measure(0, length);
                    }
                }
                class UnguardedSpan() {
                    shared Integer?[] slice(Sequence<Integer?> source) => source.span(0, 1);
                }
                class UnprovedReversed() {
                    shared Integer?[] slice(Sequence<Integer?> source, Sequence<Integer?> other) {
                        if (is ArraySequence<Anything> actualSource = source) { return other.reversed.span(0, 1); }
                        return source;
                    }
                }
                """);
        var rejectedCollect = dir.resolve("unsupported-collect.jar");
        var unsupported = command("--library", "--source-root", producerRoot.toString(), "--out", rejectedCollect.toString(),
                "--language-runtime", jar.toString(), unsupportedCollect.toString());
        assertEquals(1, unsupported.exit, unsupported.err);
        assertTrue(unsupported.err.lines().anyMatch(line -> line.contains("UnsupportedCollect.ceylon:3:")
                && line.contains("Linked Iterable.collect requires the checked Integer? result")), unsupported.err);
        assertTrue(unsupported.err.lines().anyMatch(line -> line.contains("UnsupportedCollect.ceylon:7:")
                && line.contains("Linked Iterable.collect requires self")), unsupported.err);
        for (int line : List.of(11, 15, 22))
            assertTrue(unsupported.err.lines().anyMatch(error -> error.contains("UnsupportedCollect.ceylon:" + line + ":")
                    && error.contains("Sequence slicing requires an ArraySequence guard for the same source parameter")), unsupported.err);
        for (int line : List.of(26, 30))
            assertTrue(unsupported.err.lines().anyMatch(error -> error.contains("UnsupportedCollect.ceylon:" + line + ":")
                    && error.contains("Sequence spans require a guarded ArraySequence root or a proved view")), unsupported.err);
        assertFalse(Files.exists(rejectedCollect));

        var collectRecord = "META-INF/ceylon-fenix/iterable-collect-bindings.tsv";
        for (boolean remove : List.of(false, true)) {
            var changedCollectJar = dir.resolve(remove ? "missing-collect.jar" : "tampered-collect.jar");
            rewriteRuntime(jar, changedCollectJar, collectRecord, remove ? null : new byte[] {0});
            var changedCollect = command("--out", "changed-collect", "--entry", "run", "--language-runtime",
                    changedCollectJar.toString(), source.toString());
            assertEquals(2, changedCollect.exit, changedCollect.err);
            assertTrue(changedCollect.err.contains(remove ? "missing entries [" + collectRecord + "]"
                    : "entry fingerprint mismatch: " + collectRecord),
                    changedCollect.err);
            assertFalse(Files.exists(dir.resolve("changed-collect")));
        }

        var sliceRecord = "META-INF/ceylon-fenix/array-sequence-slice-bindings.tsv";
        for (boolean remove : List.of(false, true)) {
            var changedSliceJar = dir.resolve(remove ? "missing-slice.jar" : "tampered-slice.jar");
            rewriteRuntime(jar, changedSliceJar, sliceRecord, remove ? null : new byte[] {0});
            var changedSlice = command("--out", "changed-slice", "--entry", "run", "--language-runtime",
                    changedSliceJar.toString(), source.toString());
            assertEquals(2, changedSlice.exit, changedSlice.err);
            assertTrue(changedSlice.err.contains(remove ? "missing entries [" + sliceRecord + "]"
                    : "entry fingerprint mismatch: " + sliceRecord),
                    changedSlice.err);
            assertFalse(Files.exists(dir.resolve("changed-slice")));
        }

        var spanRecord = "META-INF/ceylon-fenix/sequence-view-span-bindings.tsv";
        for (boolean remove : List.of(false, true)) {
            var changedSpanJar = dir.resolve(remove ? "missing-span.jar" : "tampered-span.jar");
            rewriteRuntime(jar, changedSpanJar, spanRecord, remove ? null : new byte[] {0});
            var changedSpan = command("--out", "changed-span", "--entry", "run", "--language-runtime",
                    changedSpanJar.toString(), source.toString());
            assertEquals(2, changedSpan.exit, changedSpan.err);
            assertTrue(changedSpan.err.contains(remove ? "missing entries [" + spanRecord + "]"
                    : "entry fingerprint mismatch: " + spanRecord),
                    changedSpan.err);
            assertFalse(Files.exists(dir.resolve("changed-span")));
        }

        var operatingSystemRecord = "META-INF/ceylon-fenix/operating-system-bindings.tsv";
        for (boolean remove : List.of(false, true)) {
            var changedSystemJar = dir.resolve(remove ? "missing-system.jar" : "tampered-system.jar");
            rewriteRuntime(jar, changedSystemJar, operatingSystemRecord, remove ? null : new byte[] {0});
            var changedSystem = command("--out", "changed-system", "--entry", "run", "--language-runtime",
                    changedSystemJar.toString(), source.toString());
            assertEquals(2, changedSystem.exit, changedSystem.err);
            assertTrue(changedSystem.err.contains(remove ? "Invalid language runtime:"
                    : "entry fingerprint mismatch: " + operatingSystemRecord), changedSystem.err);
            assertFalse(Files.exists(dir.resolve("changed-system")));
        }

        var tampered = dir.resolve("tampered-category.jar");
        rewriteRuntime(jar, tampered, "ceylon/language/Category$impl.class", new byte[] {0});
        var changed = command("--out", "changed", "--entry", "run", "--language-runtime", tampered.toString(), source.toString());
        assertEquals(2, changed.exit, changed.err);
        assertTrue(changed.err.contains("entry fingerprint mismatch: ceylon/language/Category$impl.class"), changed.err);
        assertFalse(Files.exists(dir.resolve("changed")));

        var tamperedArray = dir.resolve("tampered-array.jar");
        var arrayEntry = "ceylon/language/Array.class";
        rewriteRuntime(jar, tamperedArray, arrayEntry, new byte[] {0});
        var changedArray = command("--out", "changed-array", "--entry", "run", "--language-runtime",
                tamperedArray.toString(), source.toString());
        assertEquals(2, changedArray.exit, changedArray.err);
        assertTrue(changedArray.err.contains("entry fingerprint mismatch: " + arrayEntry), changedArray.err);
        assertFalse(Files.exists(dir.resolve("changed-array")));

    }

    private static void assertNullableArrayBytecode(Path jar,
            Map<String, String> pins) throws IOException {
        var arraySource = "language/src/ceylon/language/Array.ceylon";
        var listSource = "language/src/ceylon/language/List.ceylon";
        var nativeSource = "language/runtime/ceylon/language/Array.java";
        var descriptor = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        var constructor = "(" + descriptor + "Lceylon/language/Iterable;)V";
        var rest = "()Lceylon/language/List;";
        try (var archive = new JarFile(jar.toFile())) {
            var provenance = jarText(archive, "META-INF/ceylon-fenix/library-sources.tsv");
            for (var source : List.of(arraySource, listSource, nativeSource))
                assertTrue(provenance.contains(pins.get(source) + "\t" + source + "\n"));
            var source = archive.getInputStream(archive.getJarEntry("ceylon/language/Array.class")).readAllBytes();
            var cursor = archive.getInputStream(archive.getJarEntry("ceylon/language/List$impl$Sublist$Cursor.class")).readAllBytes();
            var companion = archive.getInputStream(archive.getJarEntry("ceylon/language/List$impl.class")).readAllBytes();
            assertEquals(List.of("ceylon/language/Array.$ceylon$language$List$impl()Lceylon/language/List$impl;",
                            "ceylon/language/List$impl.getRest" + rest),
                    methodCalls(source, "getRest", rest).stream().map(CompileCommandTest::memberKey).toList());
            assertEquals(List.of("ceylon/language/finished_.get_()Lceylon/language/Finished;",
                            "ceylon/language/List$impl.getElement(J)Ljava/lang/Object;"),
                    methodCalls(cursor, "next", "()Ljava/lang/Object;").stream().map(CompileCommandTest::memberKey).toList());
            var indexed = methodCalls(companion, "getElement", "(J)Ljava/lang/Object;").getFirst();
            assertEquals("ceylon/language/List.getFromFirst(J)Ljava/lang/Object;", memberKey(indexed));
            assertEquals(Opcode.INVOKEINTERFACE, indexed.opcode());
        }
    }

    private static void assertArraySequenceBytecode(Path jar,
                                                    Map<String, String> pins) throws IOException {
        var iterableMapRecord = "META-INF/ceylon-fenix/iterable-map-bindings.tsv";
        var tail = "()Lceylon/language/Sequential;";
        var iterator = "()Lceylon/language/Iterator;";
        var slice = "(J)Lceylon/language/Iterable;";
        var element = "()Ljava/lang/Object;";
        var indexed = "(J)Ljava/lang/Object;";
        var descriptor = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        var constructor = "(Lceylon/language/Sequence;JJ)V";
        var array = "ceylon/language/Array";
        var sequence = "ceylon/language/Sequence";
        var root = "ceylon/language/ArraySequence";
        var view = sequence + "$Subsequence";
        var iterable = "ceylon/language/Iterable";
        var map = "(" + descriptor + "Lceylon/language/Callable;)Lceylon/language/Iterable;";
        try (var archive = new JarFile(jar.toFile())) {
            var provenance = jarText(archive, "META-INF/ceylon-fenix/library-sources.tsv");
            for (var name : List.of("ArraySequence", "Sequence", "Iterable")) {
                var source = "language/src/ceylon/language/" + name + ".ceylon";
                assertTrue(provenance.contains(pins.get(source) + "\t" + source + "\n"));
            }
            assertTrue(jarText(archive, iterableMapRecord).contains("\tceylon.language.Iterable\tmap\t"));
            var omissions = jarText(archive, "META-INF/ceylon-fenix/library-omissions.tsv").lines().toList();
            assertTrue(omissions.stream().anyMatch(line -> line.startsWith("Iterable.map receivers\t")
                    && line.contains("ArraySequence and Subsequence expose the projected JVM Iterable.")));
            assertTrue(omissions.stream().anyMatch(line -> line.startsWith("Iterable surface\t")
                    && line.contains("iterator formal, the map, take and skip defaults and the bounded sequence and collect default-body bindings")));
            assertTrue(omissions.stream().anyMatch(line -> line.startsWith("Other Sequence slots\t")
                    && line.contains("first, lastIndex and rest slots")));
            assertMemberCalls(archive, array, "sequence", tail, List.of(
                    array + ".getEmpty()Z", "ceylon/language/empty_.get_()Lceylon/language/Empty;",
                    array + ".copyArray" + element, array + ".<init>(" + descriptor + "Ljava/lang/Object;)V",
                    root + ".<init>(" + descriptor + "Lceylon/language/Array;)V"));
            var copies = new ArrayList<String>();
            for (var carrier : List.of("[Ljava/lang/Object;", "[J", "[D", "[Z", "[I", "[B", "[S", "[F", "[C"))
                copies.add("java/util/Arrays.copyOf(" + carrier + "I)" + carrier);
            copies.add("ceylon/language/AssertionError.<init>(Ljava/lang/String;)V");
            assertMemberCalls(archive, array, "copyArray", element, copies);
            assertMemberCalls(archive, root, "getSize", "()J", List.of(array + ".getSize()J"));
            assertMemberCalls(archive, root, "getFromFirst", indexed, List.of(array + ".getFromFirst" + indexed));
            assertMemberCalls(archive, root, "iterator", iterator, List.of(array + ".iterator" + iterator));
            assertMemberCalls(archive, root, "getFirst", element, List.of(array + ".getFirst" + element,
                    "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.containsNull()Z",
                    "ceylon/language/List$impl.missingElement(" + descriptor + ")Lceylon/language/AssertionError;"));
            assertMemberCalls(archive, sequence, "getRest", tail, List.of(
                    sequence + ".getSize()J", sequence + ".getLastIndex()J", view + ".<init>" + constructor,
                    sequence + ".emptyTail" + tail));
            assertMemberCalls(archive, view, "getRest", tail,
                    List.of(view + ".getSize()J", sequence + ".emptyTail" + tail, view + ".<init>" + constructor));
            assertMemberCalls(archive, view, "getFromFirst", indexed, List.of(sequence + ".getFromFirst" + indexed));
            assertMemberCalls(archive, view, "iterator", iterator, List.of(
                    view + ".iterableOuter()Lceylon/language/Iterable;",
                    iterable + ".take" + slice, iterable + ".skip" + slice, iterable + ".iterator" + iterator));
            assertMemberCalls(archive, "ceylon/language/Taken", "iterator", iterator,
                    List.of(iterable + ".iterator" + iterator, "ceylon/language/Taken$Cursor.<init>(Lceylon/language/Iterator;J)V"));
            assertMemberCalls(archive, "ceylon/language/Taken$Cursor", "next", element,
                    List.of("ceylon/language/finished_.get_()Lceylon/language/Finished;", "ceylon/language/Iterator.next" + element));
            assertMemberCalls(archive, "ceylon/language/Skipped", "iterator", iterator,
                    List.of(iterable + ".iterator" + iterator, "ceylon/language/Iterator.next" + element));
        }
    }

    private static void assertIterableSequenceBytecode(Path jar, Path observer)
            throws IOException {
        var source = "language/src/ceylon/language/Iterable.ceylon";
        var owner = "ceylon/language/Iterable";
        var method = "$sequence$default";
        var typeDescriptor = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        var signature = "(" + typeDescriptor + "Lceylon/language/Iterable;)Lceylon/language/Sequential;";
        var bindingRecord = "META-INF/ceylon-fenix/iterable-sequence-bindings.tsv";
        var attribution = "Static JVM default-body binding for Iterable<Integer?,Null>; the caller selects the inherited body";
        var caller = Files.readAllBytes(observer.resolve("NullableArrayObserver.class"));
        var calls = methodCalls(caller, "materialize",
                "(" + typeDescriptor + "Lproducer/Finite;)Lceylon/language/Sequential;");
        assertEquals(List.of(owner + "." + method + signature), calls.stream().map(CompileCommandTest::memberKey).toList());
        assertEquals(Opcode.INVOKESTATIC, calls.getFirst().opcode());

        try (var archive = new JarFile(jar.toFile())) {
            var bindings = jarText(archive, bindingRecord).lines().toList();
            assertEquals(2, bindings.size());
            assertTrue(bindings.getLast().startsWith(source + "\t294-304\tceylon.language.Iterable\t" + method + "\t"
                    + signature + "\t" + attribution));
            var omissions = jarText(archive, "META-INF/ceylon-fenix/library-omissions.tsv");
            assertTrue(omissions.lines().anyMatch(line -> line.startsWith("Other Iterable.sequence linkage\t")
                    && line.contains("admitted Array element descriptors") && line.contains("BaseIterable exposes virtual sequence dispatch")));
            assertFalse(omissions.contains("Iterable.sequence remain open"));
            assertMemberCalls(archive, owner, method, signature, List.of(
                    "ceylon/language/Array.<init>(" + typeDescriptor + "Lceylon/language/Iterable;)V",
                    "ceylon/language/Array.getEmpty()Z",
                    "ceylon/language/empty_.get_()Lceylon/language/Empty;",
                    "ceylon/language/ArraySequence.<init>(" + typeDescriptor + "Lceylon/language/Array;)V"));

            var code = methodInstructions(archive.getInputStream(archive.getJarEntry(owner + ".class")).readAllBytes(), method);
            var constructors = code.stream().filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                    .filter(call -> call.name().equalsString("<init>")).toList();
            int createArray = code.indexOf(constructors.getFirst());
            int createSequence = code.indexOf(constructors.getLast());
            int savedArray = assertInstanceOf(StoreInstruction.class, code.get(createArray + 1)).slot();
            assertEquals(savedArray, assertInstanceOf(LoadInstruction.class, code.get(createArray + 2)).slot());
            assertEquals(savedArray, assertInstanceOf(LoadInstruction.class, code.get(createSequence - 1)).slot());
            assertEquals(0, assertInstanceOf(LoadInstruction.class, code.get(createArray - 2)).slot());
            assertEquals(0, assertInstanceOf(LoadInstruction.class, code.get(createSequence - 2)).slot());
        }
    }

    private static void assertIterableCollectBytecode(Path runtime, Path producer)
            throws IOException {
        var source = "language/src/ceylon/language/Iterable.ceylon";
        var owner = "ceylon/language/Iterable";
        var method = "$collect$default";
        var descriptor = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        var callable = "Lceylon/language/Callable;";
        var iterable = "Lceylon/language/Iterable;";
        var sequential = "Lceylon/language/Sequential;";
        var signature = "(" + descriptor + iterable + callable + ")" + sequential;
        var binding = "META-INF/ceylon-fenix/iterable-collect-bindings.tsv";
        var attribution = "Static JVM default-body binding for inherited collect and map, Null absence and Integer? result";

        try (var archive = new JarFile(runtime.toFile()); var artifact = new JarFile(producer.toFile())) {
            var bindings = jarText(archive, binding).lines().toList();
            assertEquals(2, bindings.size());
            assertTrue(bindings.getLast().startsWith(source + "\t933-936\tceylon.language.Iterable\t" + method + "\t"
                    + signature + "\t" + attribution));
            var code = methodInstructions(archive.getInputStream(archive.getJarEntry(owner + ".class")).readAllBytes(), method);
            assertEquals(9, code.size());
            assertEquals(1, assertInstanceOf(LoadInstruction.class, code.get(0)).slot());
            assertEquals(0, assertInstanceOf(LoadInstruction.class, code.get(1)).slot());
            assertEquals(2, assertInstanceOf(LoadInstruction.class, code.get(2)).slot());
            var map = assertInstanceOf(InvokeInstruction.class, code.get(3));
            assertEquals(Opcode.INVOKEINTERFACE, map.opcode());
            assertEquals(owner + ".map(" + descriptor + callable + ")" + iterable, memberKey(map));
            int mapped = assertInstanceOf(StoreInstruction.class, code.get(4)).slot();
            assertEquals(0, assertInstanceOf(LoadInstruction.class, code.get(5)).slot());
            assertEquals(mapped, assertInstanceOf(LoadInstruction.class, code.get(6)).slot());
            var sequence = assertInstanceOf(InvokeInstruction.class, code.get(7));
            assertEquals(Opcode.INVOKESTATIC, sequence.opcode());
            assertEquals(owner + ".$sequence$default(" + descriptor + iterable + ")" + sequential, memberKey(sequence));

            var caller = artifact.getInputStream(artifact.getJarEntry("producer/Finite.class")).readAllBytes();
            var key = owner + "." + method + signature;
            var captured = methodCalls(caller, "collectOffset", "(J)" + sequential);
            assertEquals(1, captured.stream().filter(call -> call.opcode() == Opcode.INVOKESTATIC
                    && memberKey(call).equals(key)).count());
            assertTrue(captured.stream().anyMatch(call -> call.name().equalsString("union")
                    && call.type().equalsString("([" + descriptor + ")" + descriptor)));
            var forwarding = methodInstructions(caller, "collectUsing");
            var forwarded = forwarding.stream().filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                    .filter(call -> memberKey(call).equals(key)).findFirst().orElseThrow();
            assertEquals(Opcode.INVOKESTATIC, forwarded.opcode());
            int invocation = forwarding.indexOf(forwarded);
            assertEquals(0, assertInstanceOf(LoadInstruction.class, forwarding.get(invocation - 2)).slot());
            assertEquals(1, assertInstanceOf(LoadInstruction.class, forwarding.get(invocation - 1)).slot());
        }
    }

    private static void assertArraySequenceSliceBytecode(Path runtime, Path producer)
            throws IOException {
        var root = "ceylon/language/ArraySequence";
        var array = "ceylon/language/Array";
        var sliceInterface = "org/eclipse/ceylon/fenix/runtime/ArraySequenceSlices";
        var record = "META-INF/ceylon-fenix/array-sequence-slice-bindings.tsv";
        var descriptor = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        var boxed = "Lceylon/language/Integer;";
        var rawArray = "Lceylon/language/Array;";
        var sequential = "Lceylon/language/Sequential;";
        var empty = "ceylon/language/empty_.get_()Lceylon/language/Empty;";
        var integer = "ceylon/language/Integer.instance(J)" + boxed;
        var construct = root + ".<init>(" + descriptor + rawArray + ")V";
        var nativeConstruct = array + ".<init>(" + descriptor + "Ljava/lang/Object;)V";
        var copy = "java/util/Arrays.copyOfRange([Ljava/lang/Object;II)[Ljava/lang/Object;";
        var toInt = "org/eclipse/ceylon/compiler/java/Util.toInt(J)I";
        var span = "(" + boxed + boxed + ")" + rawArray;

        try (var archive = new JarFile(runtime.toFile()); var artifact = new JarFile(producer.toFile())) {
            var bindings = jarText(archive, record).lines().toList();
            assertEquals(9, bindings.size());
            assertTrue(bindings.stream().anyMatch(line -> line.contains(sliceInterface.replace('/', '.') + "\t<type>")));
            var caller = artifact.getInputStream(artifact.getJarEntry("producer/SliceReader.class")).readAllBytes();
            var view = archive.getInputStream(archive.getJarEntry(root + ".class")).readAllBytes();
            for (var method : List.of("measure", "spanFrom", "spanTo")) {
                boolean measure = method.equals("measure");
                var bounds = measure ? "JJ" : "J";
                var signature = "(" + bounds + ")" + sequential;
                var nativeSignature = "(" + boxed + (measure ? "J" : "") + ")" + rawArray;
                var calls = methodCalls(caller, method, "(Lceylon/language/Sequence;" + bounds + ")" + sequential).stream()
                        .filter(call -> call.opcode() == Opcode.INVOKEINTERFACE).toList();
                assertEquals(List.of(sliceInterface + "." + method + signature), calls.stream().map(CompileCommandTest::memberKey).toList());
                var code = methodInstructions(caller, method);
                assertTrue(code.stream().anyMatch(insn -> insn instanceof TypeCheckInstruction checked
                        && checked.opcode() == Opcode.INSTANCEOF && checked.type().asInternalName().equals(root)));
                assertTrue(code.stream().anyMatch(insn -> insn instanceof TypeCheckInstruction checked
                        && checked.opcode() == Opcode.CHECKCAST && checked.type().asInternalName().equals(sliceInterface)));
                var backingReads = methodInstructions(view, method).stream().filter(FieldInstruction.class::isInstance)
                        .map(FieldInstruction.class::cast).map(insn -> insn.name().stringValue() + ":" + insn.type().stringValue()).toList();
                assertEquals(List.of("elementType:" + descriptor, "array:" + rawArray), backingReads);
                var limit = root + (method.equals("spanFrom") ? ".getSize()J" : ".getLastIndex()J");
                var delegate = array + "." + method + nativeSignature;
                assertMemberCalls(archive, root, method, signature, measure
                        ? List.of(limit, empty, integer, delegate, construct)
                        : List.of(limit, integer, delegate, construct, empty));
                if (!measure)
                    assertMemberCalls(archive, array, method, nativeSignature, List.of(integer, array + ".span" + span));
            }
            var longValue = "ceylon/language/Integer.longValue()J";
            var slices = new ArrayList<String>();
            for (var carrier : List.of("[C", "[B", "[S", "[I", "[J", "[F", "[D", "[Z"))
                slices.add("java/util/Arrays.copyOfRange(" + carrier + "II)" + carrier);
            slices.add(copy);
            slices.add(nativeConstruct);
            var nativeSpan = new ArrayList<>(List.of(longValue, longValue, nativeConstruct, toInt, toInt));
            nativeSpan.addAll(slices);
            var nativeMeasure = new ArrayList<>(List.of(longValue, nativeConstruct, toInt, toInt));
            nativeMeasure.addAll(slices);
            assertMemberCalls(archive, array, "span", span, nativeSpan);
            assertMemberCalls(archive, array, "measure", "(" + boxed + "J)" + rawArray, nativeMeasure);
        }
    }

    private static void assertSequenceSpanBytecode(Path runtime, Path producer)
            throws IOException {
        var protocol = "org/eclipse/ceylon/fenix/runtime/SequenceSpans";
        var sequence = "ceylon/language/Sequence";
        var arraySequence = "ceylon/language/ArraySequence";
        var array = "ceylon/language/Array";
        var sublist = sequence + "$Subsequence";
        var reverse = sequence + "$Reverse";
        var cursor = reverse + "$Cursor";
        var result = "Lceylon/language/Sequential;";
        var bounds = "(JJ)" + result;
        var nominal = "L" + protocol + ";";
        var defaultSpan = "(" + nominal + "JJ)" + result;
        var descriptor = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        var backing = "Lceylon/language/Array;";
        var marker = "META-INF/ceylon-fenix/sequence-view-span-bindings.tsv";
        try (var archive = new JarFile(runtime.toFile()); var artifact = new JarFile(producer.toFile())) {
            var bindings = jarText(archive, marker).lines().toList();
            assertTrue(bindings.stream().anyMatch(line -> line.contains("\t378\tSpecifierStatement:span\tceylon.language.Sequence$Subsequence\tspan")));
            assertTrue(bindings.stream().anyMatch(line -> line.contains("\t295\tSpecifierStatement:span\tceylon.language.Sequence$Reverse\tspan")));
            assertTrue(bindings.stream().anyMatch(line -> line.contains("\t302\tSpecifierStatement:next\tceylon.language.Sequence$Reverse$Cursor\tnext")));
            assertMemberCalls(archive, protocol, "span", bounds, List.of(sequence + ".$span$default" + defaultSpan));
            var sequenceBytes = archive.getInputStream(archive.getJarEntry(sequence + ".class")).readAllBytes();
            var calls = methodCalls(sequenceBytes, "$span$default", defaultSpan);
            assertEquals(2, calls.stream().map(CompileCommandTest::memberKey).filter(key ->
                    key.equals(protocol + ".sublist" + bounds)).count());
            assertEquals(2, calls.stream().map(CompileCommandTest::memberKey).filter(key ->
                    key.equals(array + ".<init>(" + descriptor + "Lceylon/language/Iterable;)V")).count());
            assertEquals(2, calls.stream().map(CompileCommandTest::memberKey).filter(key ->
                    key.equals(arraySequence + ".<init>(" + descriptor + backing + ")V")).count());
            assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE
                    && memberKey(call).equals(protocol + ".getReversed()" + nominal)));

            var arraySpan = archive.getInputStream(archive.getJarEntry(arraySequence + ".class")).readAllBytes();
            var arrayCalls = methodCalls(arraySpan, "span", bounds).stream().map(CompileCommandTest::memberKey).toList();
            assertTrue(arrayCalls.contains(array + ".span(Lceylon/language/Integer;Lceylon/language/Integer;)" + backing));
            assertTrue(arrayCalls.contains(arraySequence + ".<init>(" + descriptor + backing + ")V"));
            var sublistSpan = archive.getInputStream(archive.getJarEntry(sublist + ".class")).readAllBytes();
            assertEquals(2, methodCalls(sublistSpan, "span", bounds).stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                    && memberKey(call).equals(protocol + ".span" + bounds)).count());
            assertMemberCalls(archive, reverse, "span", bounds, List.of(reverse + ".outerIndex(J)J",
                    reverse + ".outerIndex(J)J", protocol + ".span" + bounds));
            assertMemberCalls(archive, cursor, "next", "()Ljava/lang/Object;", List.of("ceylon/language/finished_.get_()Lceylon/language/Finished;",
                    sequence + ".getElement(J)Ljava/lang/Object;"));

            var caller = artifact.getInputStream(artifact.getJarEntry("producer/SpanReader.class")).readAllBytes();
            var signature = "(Lceylon/language/Sequence;JJ)" + result;
            var virtualSpan = protocol + ".span" + bounds;
            for (var method : List.of("rootSpan", "reverseSpan", "nestedSpan", "reversedSublist", "restSpan"))
                assertEquals(1, methodCalls(caller, method, signature).stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                        && memberKey(call).equals(virtualSpan)).count(), method);
            var nested = methodCalls(caller, "nestedSpan", signature).stream().map(CompileCommandTest::memberKey).toList();
            assertEquals(2, nested.stream().filter(call -> call.equals(protocol + ".sublist" + bounds)).count());
            assertTrue(methodCalls(caller, "reverseSpan", signature).stream().anyMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE
                    && memberKey(call).equals(protocol + ".getReversed()" + nominal)));
        }
    }

    private static void assertOperatingSystemBytecode(Path runtime, Path observers,
            Map<String, String> pins) throws IOException {
        var owner = "ceylon/language/operatingSystem_";
        var holder = owner + "$$holder";
        var process = "ceylon/language/process_";
        var string = "ceylon/language/String";
        var source = "language/src/ceylon/language/operatingSystem.ceylon";
        var processSource = "language/src/ceylon/language/process.ceylon";
        var binding = "META-INF/ceylon-fenix/operating-system-bindings.tsv";
        var text = "Ljava/lang/String;";
        var boxed = "Lceylon/language/String;";
        var getter = "()" + text;
        var lookup = "(" + text + ")" + text;
        var read = process + ".$propertyValue$" + lookup;
        var lower = string + ".getLowercased" + lookup;
        var instance = string + ".instance(" + text + ")" + boxed;
        var get = "java/lang/System.getProperty" + lookup;
        var newline = "java/lang/System.lineSeparator" + getter;
        var value = "()L" + owner + ";";


        try (var archive = new JarFile(runtime.toFile())) {
            var records = jarText(archive, binding);
            assertTrue(records.contains("\t162-167\tceylon.language.String\tgetLowercased\t" + lookup));
            assertTrue(records.contains("\t1195-1212\tceylon.language.String\tcontains\t(Ljava/lang/Object;)Z"));
            var provenance = jarText(archive, "META-INF/ceylon-fenix/library-sources.tsv");
            for (var path : List.of(source, processSource))
                assertTrue(provenance.contains(pins.get(path) + "\t" + path));
            assertMemberCalls(archive, owner, "<init>", "()V", List.of("java/lang/Object.<init>()V"));
            assertMemberCalls(archive, holder, "<clinit>", "()V", List.of(owner + ".<init>()V"));
            var body = archive.getInputStream(archive.getJarEntry(owner + ".class")).readAllBytes();
            var slot = assertInstanceOf(FieldInstruction.class, methodInstructions(body, "get_").getFirst());
            assertEquals(Opcode.GETSTATIC, slot.opcode());
            assertEquals(holder, slot.owner().asInternalName());
            assertEquals("$value", slot.name().stringValue());

            var calls = new ArrayList<>(List.of(read, lower, instance));
            for (int i = 0; i < 8; i++) {
                calls.add(instance);
                calls.add(string + ".contains(Ljava/lang/Object;)Z");
            }
            assertMemberCalls(archive, owner, "getName", getter, calls);
            var name = methodInstructions(body, "getName");
            var nameInvocations = name.stream().filter(InvokeInstruction.class::isInstance).toList();
            int property = name.indexOf(nameInvocations.get(0));
            int lowerCase = name.indexOf(nameInvocations.get(1));
            assertTrue(name.subList(property + 1, lowerCase).stream().anyMatch(insn -> insn.opcode() == Opcode.IFNULL));
            assertMemberCalls(archive, owner, "getVersion", getter, List.of(read));
            assertMemberCalls(archive, owner, "getNewline", getter, List.of(newline));
            assertMemberCalls(archive, owner, "getString", getter,
                    List.of(owner + ".getName" + getter, owner + ".getVersion" + getter));
            assertMemberCalls(archive, process, "$propertyValue$", lookup, List.of(string + ".getEmpty(" + text + ")Z", get));
            var bridge = archive.getInputStream(archive.getJarEntry(process + ".class")).readAllBytes();
            assertTrue(methodCalls(bridge, "$propertyValue$", lookup).stream().allMatch(call -> call.opcode() == Opcode.INVOKESTATIC));
            assertMemberCalls(archive, string, "getLowercased", lookup, List.of(
                    "java/lang/String.replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;",
                    "java/lang/String.toLowerCase(Ljava/util/Locale;)Ljava/lang/String;"));
        }

        var caller = Files.readAllBytes(observers.resolve("OperatingSystemObserver.class"));
        var calls = methodCalls(caller, "verify", "(Ljava/nio/file/Path;Ljava/nio/file/Path;)V");
        assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKESTATIC && memberKey(call).equals(owner + ".get_" + value)));
        for (var method : List.of("getName", "getVersion", "getNewline", "getFileSeparator", "getPathSeparator", "getString"))
            assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKEVIRTUAL
                    && memberKey(call).equals(owner + "." + method + getter)), method);
        assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKESTATIC && memberKey(call).equals(read)));
    }

    private static void assertPrimitiveArrayBytecode(Path runtime, Path observers) throws Exception {
        var record = "META-INF/ceylon-fenix/primitive-array-bindings.tsv";
        var viewRecord = "META-INF/ceylon-fenix/primitive-array-view-bindings.tsv";
        var prefix = "org/eclipse/ceylon/compiler/java/language/";
        var factory = "org/eclipse/ceylon/compiler/java/Util.makeJavaArrayWrapperException()Ljava/lang/RuntimeException;";
        var descriptor = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        var carriers = Map.of("BooleanArray", "Z", "ByteArray", "B", "CharArray", "C", "DoubleArray", "D",
                "FloatArray", "F", "IntArray", "I", "LongArray", "J", "ShortArray", "S");
        var caller = Files.readAllBytes(observers.resolve("PrimitiveArrayObserver.class"));
        var viewCalls = methodCalls(caller, "views", "()V");
        var ceylonCalls = methodCalls(caller, "ceylonViews", "()V");
        try (var archive = new JarFile(runtime.toFile())) {
            var ledger = new String(archive.getInputStream(archive.getJarEntry(record)).readAllBytes(), UTF_8).lines().toList();
            assertEquals(0, ledger.stream().filter(line -> line.startsWith("omitted\t")).count());
            assertEquals(32, ledger.stream().filter(line -> line.startsWith("generated-and-selected\t")).count());
            var views = new String(jarBytes(archive, viewRecord), UTF_8).lines().toList();
            assertEquals(8, views.stream().filter(row -> row.startsWith("wrapper-view\t")).count());
            assertEquals(8, views.stream().filter(row -> row.startsWith("native-factory\t")).count());
            assertTrue(views.stream().anyMatch(row -> row.startsWith("native-owner\t") && row.contains("\tceylon/language/Array$ArrayType.class\t")));
            var nativeArray = ClassFile.of().parse(jarBytes(archive, "ceylon/language/Array.class"));
            var namedRecord = "META-INF/ceylon-fenix/ceylon-primitive-array-view-bindings.tsv";
            var namedViews = new String(jarBytes(archive, namedRecord), UTF_8).lines().toList();
            assertEquals(5, namedViews.stream().filter(row -> row.startsWith("wrapper-view\t")).count());
            assertEquals(5, namedViews.stream().filter(row -> row.startsWith("native-factory\t")).count());
            var named = Map.of(
                    "BooleanArray", List.of("getBooleanArray", "instanceForBooleans", "Boolean"),
                    "ByteArray", List.of("getByteArray", "instanceForBytes", "Byte"),
                    "DoubleArray", List.of("getFloatArray", "instanceForFloats", "Float"),
                    "IntArray", List.of("getCodePointArray", "instanceForCodePoints", "Character"),
                    "LongArray", List.of("getIntegerArray", "instanceForIntegers", "Integer"));
            for (var entry : carriers.entrySet()) {
                var owner = prefix + entry.getKey();
                var component = entry.getValue();
                var array = "[" + component;
                var payload = archive.getInputStream(archive.getJarEntry(owner + ".class")).readAllBytes();
                var source = "language/runtime/" + owner + ".java";
                var sourceClaim = "generated-and-selected\t" + source + "\t";
                var classClaim = "\t" + owner + ".class\t" + sha256(payload) + "\t";
                var generatedSource = ledger.stream().filter(row -> row.startsWith(sourceClaim) && row.contains(classClaim))
                        .findFirst().orElseThrow(() -> new AssertionError("Missing origin for " + owner)).split("\t")[2];
                for (var helperClass : List.of("$with_", "Iterable", "Iterable$1")) {
                    var className = owner + helperClass + ".class";
                    var digest = sha256(jarBytes(archive, className));
                    assertTrue(ledger.stream().anyMatch(row -> row.startsWith("generated-and-selected\t")
                            && row.contains("\t" + generatedSource + "\t" + className + "\t" + digest + "\t")), className);
                }
                assertNull(archive.getJarEntry(owner + "$from_.class"));
                var base = "ceylon/language/impl/BaseIterable";
                var helper = owner + "Iterable";
                assertMemberCalls(archive, owner, "getIterable", "(" + array + ")Lceylon/language/Iterable;",
                        List.of(helper + ".<init>(" + array + ")V"));
                assertMemberCalls(archive, owner, "getIterable", "()Lceylon/language/Iterable;", List.of(factory));
                assertMemberCalls(archive, helper, "sequence", "()Lceylon/language/Sequential;",
                        List.of(base + ".sequence()Lceylon/language/Sequential;"));
                assertTrue(methodCalls(jarBytes(archive, helper + ".class"), "iterator", "()Lceylon/language/Iterator;")
                        .stream().map(CompileCommandTest::memberKey).anyMatch(key -> key.startsWith("ceylon/language/emptyIterator_.get_")));
                assertTrue(methodCalls(jarBytes(archive, helper + ".class"), "any", "(Lceylon/language/Callable;)Z")
                        .stream().map(CompileCommandTest::memberKey).anyMatch(key -> key.equals(
                                "ceylon/language/Callable.$call$(Ljava/lang/Object;)Ljava/lang/Object;")));
                assertTrue(methodCalls(jarBytes(archive, helper + "$1.class"), "next", "()Ljava/lang/Object;")
                        .stream().map(CompileCommandTest::memberKey).anyMatch(key -> key.startsWith("ceylon/language/finished_.get_")));
                var length = ClassFile.of().parse(payload).fields().stream().filter(field -> field.fieldName().equalsString("length"))
                        .findFirst().orElseThrow();
                assertTrue(length.fieldType().equalsString("I"));
                assertEquals(0, length.findAttribute(Attributes.constantValue()).orElseThrow().constant().constantValue());
                var annotations = ClassFile.of().parse(payload).findAttribute(Attributes.runtimeVisibleAnnotations()).orElseThrow()
                        .annotations().stream().map(annotation -> annotation.className().stringValue()).toList();
                for (var name : List.of("Ceylon", "Class", "ValueType"))
                    assertTrue(annotations.contains("Lorg/eclipse/ceylon/compiler/java/metadata/" + name + ";"), owner);
                assertMemberCalls(archive, owner, "<clinit>", "()V", List.of(
                        "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.klass(Ljava/lang/Class;[" + descriptor + ")" + descriptor));
                assertMemberCalls(archive, owner, "<init>", "(I)V", List.of("java/lang/Object.<init>()V", factory));
                assertMemberCalls(archive, owner, "<init>", "(I" + component + ")V", List.of("java/lang/Object.<init>()V", factory));
                assertMemberCalls(archive, owner, "get", "(I)" + component, List.of(factory));
                assertMemberCalls(archive, owner, "get", "(" + array + "I)" + component, List.of(factory));
                assertMemberCalls(archive, owner, "set", "(I" + component + ")V", List.of(factory));
                assertMemberCalls(archive, owner, "set", "(" + array + "I" + component + ")V", List.of(factory));
                assertMemberCalls(archive, owner, "instance", "(" + array + ")L" + owner + ";", List.of(factory));
                var viewDescriptor = "(" + array + ")Lceylon/language/Array;";
                assertMemberCalls(archive, owner, "getArray", "()Lceylon/language/Array;", List.of(factory));
                assertMemberCalls(archive, owner, "getArray", viewDescriptor, List.of("ceylon/language/Array.instance" + viewDescriptor));
                assertMemberCalls(archive, "ceylon/language/Array", "instance", viewDescriptor, List.of(
                        "ceylon/language/Array.<init>(" + descriptor + "Ljava/lang/Object;)V"));
                assertEquals(4, viewCalls.stream().filter(call -> call.opcode() == Opcode.INVOKESTATIC
                        && memberKey(call).equals(owner + ".getArray" + viewDescriptor)).count());
                var box = entry.getKey().replace("Array", "");
                box = box.equals("Char") ? "Character" : box.equals("Int") ? "Integer" : box;
                var signature = "(" + array + ")Lceylon/language/Array<Ljava/lang/" + box + ";>;";
                assertGenericArrayView(ClassFile.of().parse(payload).methods(), "getArray", viewDescriptor, signature);
                assertGenericArrayView(nativeArray.methods(), "instance", viewDescriptor, signature);
                var namedView = named.get(entry.getKey());
                if (namedView != null) {
                    var getter = namedView.get(0);
                    var nativeFactory = namedView.get(1);
                    var ceylonBox = "ceylon/language/" + namedView.get(2);
                    var ceylonSignature = "(" + array + ")Lceylon/language/Array<L" + ceylonBox + ";>;";
                    var wrapper = ClassFile.of().parse(payload);
                    assertMemberCalls(archive, owner, getter, "()Lceylon/language/Array;", List.of(factory));
                    assertMemberCalls(archive, owner, getter, viewDescriptor, List.of("ceylon/language/Array." + nativeFactory + viewDescriptor));
                    assertMemberCalls(archive, "ceylon/language/Array", nativeFactory, viewDescriptor, List.of(
                            "ceylon/language/Array.<init>(" + descriptor + "Ljava/lang/Object;)V"));
                    assertGenericArrayView(wrapper.methods(), getter, viewDescriptor, ceylonSignature);
                    assertGenericArrayView(nativeArray.methods(), nativeFactory, viewDescriptor, ceylonSignature);
                    for (var member : List.of(arrayViewMethod(wrapper.methods(), getter, viewDescriptor),
                            arrayViewMethod(nativeArray.methods(), nativeFactory, viewDescriptor))) {
                        assertTrue(member.findAttribute(Attributes.runtimeVisibleAnnotations()).orElseThrow()
                                .annotations().stream().anyMatch(annotation -> annotation.className()
                                        .equalsString("Lorg/eclipse/ceylon/compiler/java/metadata/Ignore;")));
                    }
                    var guard = arrayViewMethod(wrapper.methods(), getter, "()Lceylon/language/Array;");
                    var guardType = guard.findAttribute(Attributes.runtimeVisibleAnnotations()).orElseThrow().annotations().stream()
                            .filter(annotation -> annotation.className().equalsString("Lorg/eclipse/ceylon/compiler/java/metadata/TypeInfo;"))
                            .findFirst().orElseThrow().elements().stream().filter(element -> element.name().equalsString("value"))
                            .findFirst().orElseThrow().value();
                    assertEquals("ceylon.language::Array<ceylon.language::" + namedView.get(2) + ">",
                            assertInstanceOf(java.lang.classfile.AnnotationValue.OfString.class, guardType).stringValue());
                    var nativeBody = nativeArray.methods().stream().filter(m -> m.methodName().equalsString(nativeFactory))
                            .findFirst().orElseThrow().code().orElseThrow();
                    assertTrue(nativeBody.elementStream().filter(FieldInstruction.class::isInstance)
                            .map(FieldInstruction.class::cast).anyMatch(field -> field.opcode() == Opcode.GETSTATIC
                                    && field.owner().asInternalName().equals(ceylonBox)
                                    && field.name().equalsString("$TypeDescriptor$") && field.type().equalsString(descriptor)));
                    assertEquals(4, ceylonCalls.stream().filter(call -> call.opcode() == Opcode.INVOKESTATIC
                            && memberKey(call).equals(owner + "." + getter + viewDescriptor)).count());
                    assertEquals(3, ceylonCalls.stream().filter(call -> call.opcode() == Opcode.INVOKESTATIC
                            && memberKey(call).equals(owner + ".getArray" + viewDescriptor)).count());
                }
                assertTrue(views.stream().anyMatch(row -> row.contains("\t" + owner + ".class\t")
                        && row.contains("\tgetArray\t" + viewDescriptor + "\t")));
                assertTrue(views.stream().anyMatch(row -> row.contains("\tceylon/language/Array.class\t")
                        && row.contains("\tinstance\t" + viewDescriptor + "\t")));
                assertMemberCalls(archive, owner, "$getType$", "()" + descriptor, List.of(factory));
                for (int extra = 0; extra <= 3; extra++) {
                    var defaults = "I".repeat(extra);
                    assertMemberCalls(archive, owner, "copyTo", "(" + array + array + defaults + ")V",
                            List.of("java/lang/System.arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V"));
                    assertMemberCalls(archive, owner, "copyTo", "(" + array + defaults + ")V", List.of(factory));
                }
                assertMemberCalls(archive, owner, "copyTo$sourcePosition", "(" + array + ")I", List.of(factory));
                assertMemberCalls(archive, owner, "copyTo$destinationPosition", "(" + array + "I)I", List.of(factory));
                assertMemberCalls(archive, owner, "copyTo$length", "(" + array + "II)I", List.of(factory));
                assertMemberCalls(archive, owner, "$clone", "()" + array, List.of(factory));
                assertMemberCalls(archive, owner, "$clone", "(" + array + ")" + array, List.of(array + ".clone()Ljava/lang/Object;"));
                assertMemberCalls(archive, owner, "equals", "(" + array + "Ljava/lang/Object;)Z", List.of("java/lang/Object.equals(Ljava/lang/Object;)Z"));
                assertMemberCalls(archive, owner, "hashCode", "(" + array + ")I", List.of("java/lang/Object.hashCode()I"));
                assertMemberCalls(archive, owner, "toString", "(" + array + ")Ljava/lang/String;", List.of("java/lang/Object.toString()Ljava/lang/String;"));
            }
        }
        var witness = methodInstructions(caller, "verify");
        for (var opcode : List.of(Opcode.NEWARRAY, Opcode.IALOAD, Opcode.IASTORE)) {
            assertTrue(witness.stream().anyMatch(instruction -> instruction.opcode() == opcode), opcode.toString());
        }
        var calls = methodCalls(caller, "verify", "(Ljava/nio/file/Path;Ljava/nio/file/Path;)V");
        for (var member : List.of("copyTo([I[I)V", "copyTo([I[II)V", "copyTo([I[III)V", "copyTo([I[IIII)V", "$clone([I)[I"))
            assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKESTATIC
                    && memberKey(call).equals(prefix + "IntArray." + member)), member);
    }

    private static void assertGenericArrayView(List<MethodModel> methods, String method, String descriptor, String signature) {
        var model = arrayViewMethod(methods, method, descriptor);
        assertEquals(signature, model.findAttribute(Attributes.signature()).orElseThrow().signature().stringValue());
        assertTrue(model.flags().has(java.lang.reflect.AccessFlag.STATIC));
    }

    private static MethodModel arrayViewMethod(List<MethodModel> methods, String method, String descriptor) {
        return methods.stream().filter(item -> item.methodName().equalsString(method) && item.methodType().equalsString(descriptor))
                .findFirst().orElseThrow();
    }

    private static void assertSerializationBytecode(Path runtime) throws IOException {
        var prefix = "ceylon/language/serialization/";
        var map = prefix + "NativeMap";
        var deque = prefix + "NativeDeque";
        var base = "ceylon/language/impl/BaseIterable";
        var type = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        var object = "Ljava/lang/Object;";
        var text = "()Ljava/lang/String;";
        var mapSource = "language/src/" + map + ".ceylon";
        var dequeSource = "language/src/" + deque + ".ceylon";
        var record = "META-INF/ceylon-fenix/serialization-helper-bindings.tsv";
        try (var archive = new JarFile(runtime.toFile())) {
            var rows = new String(archive.getInputStream(archive.getJarEntry(record)).readAllBytes(), UTF_8).lines().toList();
            assertTrue(rows.stream().anyMatch(row -> row.startsWith("language-use\t" + mapSource + "\t92\t")
                    && row.contains("ceylon.language::Object.string")));
            assertTrue(rows.stream().anyMatch(row -> row.startsWith("language-use\t" + dequeSource + "\t39\t")
                    && row.contains("ceylon.language::Object.string")));
            for (var owner : List.of(map, deque)) {
                var input = archive.getInputStream(archive.getJarEntry(owner + ".class")).readAllBytes();
                assertFalse(ClassFile.of().parse(input).flags().has(java.lang.reflect.AccessFlag.PUBLIC), owner);
            }
            var input = archive.getInputStream(archive.getJarEntry(map + ".class")).readAllBytes();
            var factory = methodCalls(input, "<init>", "(" + type + type + ")V");
            assertTrue(factory.stream().anyMatch(call -> call.opcode() == Opcode.INVOKESPECIAL
                    && memberKey(call).equals("java/util/HashMap.<init>()V")));
            assertMemberCalls(archive, map, "put", "(" + object + object + ")V", List.of("java/util/HashMap.put(" + object + object + ")" + object));
            assertTrue(methodInstructions(input, "put").stream().anyMatch(insn -> insn.opcode() == Opcode.POP));
            assertMemberCalls(archive, map, "get", "(" + object + ")" + object, List.of("java/util/HashMap.get(" + object + ")" + object));
            assertMemberCalls(archive, map, "contains", "(" + object + ")Z", List.of("java/util/HashMap.containsKey(" + object + ")Z"));
            assertMemberCalls(archive, map, "getSize", "()J", List.of("java/util/HashMap.size()I"));
            assertTrue(methodInstructions(input, "getSize").stream().anyMatch(insn -> insn.opcode() == Opcode.I2L));
            assertMemberCalls(archive, map, "getString", text, List.of("java/util/HashMap.toString" + text));
            assertMemberCalls(archive, deque, "<init>", "()V", List.of("java/lang/Object.<init>()V", "java/util/ArrayDeque.<init>()V"));
            assertMemberCalls(archive, deque, "pushFront", "(" + object + ")V", List.of("java/util/Deque.addFirst(" + object + ")V"));
            assertMemberCalls(archive, deque, "pushBack", "(" + object + ")V", List.of("java/util/Deque.addLast(" + object + ")V"));
            assertMemberCalls(archive, deque, "popFront", "()" + object, List.of("java/util/Deque.pollFirst()" + object));
            assertMemberCalls(archive, deque, "getEmpty", "()Z", List.of("java/util/Deque.isEmpty()Z"));
            assertMemberCalls(archive, deque, "getString", text, List.of("java/util/Deque.toString" + text));

            for (var view : List.of("Items", "Keys")) {
                var viewOwner = map + "$" + view;
                var cursor = viewOwner + "Cursor";
                var collection = view.equals("Items") ? "Collection" : "Set";
                var viewMethod = view.equals("Items") ? "values" : "keySet";
                var constructor = "(" + type + "Ljava/util/Iterator;)V";
                assertMemberCalls(archive, map, "get" + view, "()Lceylon/language/Iterable;",
                        List.of(viewOwner + ".<init>(L" + map + ";" + type + ")V"));
                assertMemberCalls(archive, viewOwner, "iterator", "()Lceylon/language/Iterator;",
                        List.of("java/util/HashMap." + viewMethod + "()Ljava/util/" + collection + ";",
                                "java/util/" + collection + ".iterator()Ljava/util/Iterator;", cursor + ".<init>" + constructor));
                assertMemberCalls(archive, cursor, "<init>", constructor,
                        List.of("ceylon/language/impl/BaseIterator.<init>(" + type + ")V"));
                assertMemberCalls(archive, cursor, "next", "()" + object, List.of("java/util/Iterator.hasNext()Z",
                        "java/util/Iterator.next()" + object, "ceylon/language/finished_.get_()Lceylon/language/Finished;"));
                var bytes = archive.getInputStream(archive.getJarEntry(cursor + ".class")).readAllBytes();
                assertTrue(methodInstructions(bytes, "next").stream().anyMatch(insn -> insn.opcode() == Opcode.IFEQ));
            }
            var support = archive.getInputStream(archive.getJarEntry(base + ".class")).readAllBytes();
            var signature = ClassFile.of().parse(support).findAttribute(Attributes.signature()).orElseThrow().signature().stringValue();
            assertTrue(signature.startsWith("<Element:Ljava/lang/Object;Absent:Lceylon/language/Null;>"));
            var omissions = new String(archive.getInputStream(archive.getJarEntry("META-INF/ceylon-fenix/library-omissions.tsv"))
                    .readAllBytes(), UTF_8);
            assertTrue(omissions.contains("The checked BaseIterable and BaseIterator are emitted"));
        }
    }

    private static void assertCheckedEmissionBytecode(Path runtime) throws IOException {
        var binding = "META-INF/ceylon-fenix/checked-emission-bindings.tsv";
        var root = "ceylon/language/meta/declaration/";
        var variance = root + "Variance";
        var thrower = "ceylon/language/impl/rethrow_";
        var util = "org/eclipse/ceylon/compiler/java/Util";
        var throwable = "(Ljava/lang/Throwable;)V";
        var type = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        var string = "()Ljava/lang/String;";
        var source = "language/src/" + variance + ".ceylon";
        try (var archive = new JarFile(runtime.toFile())) {
            var rows = new String(archive.getInputStream(archive.getJarEntry(binding)).readAllBytes(), UTF_8).lines().toList();
            assertEquals(5, rows.stream().filter(row -> row.startsWith("declaration\t")).count());
            assertEquals(3, rows.stream().filter(row -> row.startsWith("shortcut-COMMON\t")).count());
            assertTrue(rows.stream().anyMatch(row -> row.startsWith("native\tlanguage/runtime/" + util + ".java\t1582\t")
                    && row.endsWith(util.replace('/', '.') + "\trethrow\t" + throwable)));
            assertTrue(rows.stream().anyMatch(row -> row.startsWith("statement\tlanguage/src/ceylon/language/impl/rethrow.ceylon\t14\t")
                    && row.contains("::rethrow.x") && row.endsWith("\trethrow\t" + throwable)));
            assertTrue(rows.stream().anyMatch(row -> row.startsWith("jvm-helper\t") && row.endsWith("\t$throwChecked\t" + throwable)));
            assertMemberCalls(archive, util, "rethrow", throwable, List.of(thrower + ".rethrow" + throwable));
            assertMemberCalls(archive, thrower, "rethrow", throwable, List.of(thrower + ".$throwChecked" + throwable));
            var body = archive.getInputStream(archive.getJarEntry(thrower + ".class")).readAllBytes();
            assertTrue(methodInstructions(body, "$throwChecked").stream().anyMatch(instruction -> instruction.opcode() == Opcode.ATHROW));
            assertMemberCalls(archive, variance, "<clinit>", "()V", List.of(
                    "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.klass(Ljava/lang/Class;[" + type + ")" + type));
            var names = List.of("invariant", "covariant", "contravariant");
            for (int i = 0; i < names.size(); i++) {
                var name = names.get(i);
                var owner = root + name + "_";
                var holder = owner + "$$holder";
                var shortcut = "shortcut-COMMON\t" + source + "\t" + (16 + i * 5) + "\t";
                assertTrue(rows.stream().anyMatch(row -> row.startsWith(shortcut)
                        && row.contains("::" + name + ".string\tceylon.language::Object.string")
                        && row.endsWith(owner.replace('/', '.') + "\tgetString\t" + string)));
                assertMemberCalls(archive, owner, "toString", string, List.of(owner + ".getString" + string));
                assertMemberCalls(archive, holder, "<clinit>", "()V", List.of(owner + ".<init>()V"));
                var accessor = archive.getInputStream(archive.getJarEntry(owner + ".class")).readAllBytes();
                assertTrue(methodInstructions(accessor, "get_").stream().filter(FieldInstruction.class::isInstance)
                        .map(FieldInstruction.class::cast).anyMatch(field -> field.opcode() == Opcode.GETSTATIC
                                && field.owner().asInternalName().equals(holder) && field.name().equalsString("$value")));
            }
        }
    }

    private static void assertCompleteIntegerBytecode(Path runtime, Path producer, Path application, Map<String, String> pins) throws IOException {
        var source = "language/runtime/ceylon/language/Integer.java";
        try (var archive = new JarFile(runtime.toFile()); var library = new JarFile(producer.toFile())) {
            var rows = new String(jarBytes(archive, "META-INF/ceylon-fenix/mixed-complete-integer.tsv"), UTF_8).lines().toList();
            assertEquals(147, rows.stream().filter(row -> row.startsWith("native\t" + source + "\t" + pins.get(source))).count());
            assertEquals(2, rows.stream().filter(row -> row.startsWith("adapted-native\t")).count());
            assertEquals(37, rows.stream().filter(row -> row.startsWith("javac-bridge\t")).count());
            assertEquals(5, rows.stream().filter(row -> row.startsWith("Fenix\t")).count());
            var nativeInteger = ClassFile.of().parse(jarBytes(archive, "ceylon/language/Integer.class"));
            assertEquals(192, nativeInteger.methods().size());
            var compiledCalls = invocations(jarBytes(library, "producer/CompleteIntegerCalls.class")).stream()
                    .map(CompileCommandTest::memberKey).toList();
            for (var call : List.of("ceylon/language/Integral.modulo(Ljava/lang/Object;)Ljava/lang/Object;",
                    "ceylon/language/Binary.set(J)Ljava/lang/Object;",
                    "ceylon/language/Exponentiable.power(Ljava/lang/Object;)Ljava/lang/Object;",
                    "ceylon/language/Integer.sum(Lceylon/language/Iterable;)J",
                    "ceylon/language/Integer.min(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Lceylon/language/Iterable;)Ljava/lang/Object;"))
                assertTrue(compiledCalls.contains(call), compiledCalls::toString);
        }
        var applicationCalls = invocations(Files.readAllBytes(application.resolve("org/eclipse/ceylon/fenix/generated/Program.class")))
                .stream().map(CompileCommandTest::memberKey).toList();
        for (var call : List.of("ceylon/language/formatInteger_.formatInteger(J)Ljava/lang/String;",
                "ceylon/language/formatInteger_.formatInteger(JJ)Ljava/lang/String;",
                "ceylon/language/formatInteger_.formatInteger(JJLceylon/language/Character;)Ljava/lang/String;",
                "ceylon/language/Integer.format(JJLceylon/language/Character;)Ljava/lang/String;"))
            assertTrue(applicationCalls.contains(call), applicationCalls::toString);
    }

    private static void assertIntegerParserBytecode(Path runtime, Path application,
            Map<String, String> pins) throws IOException {
        var record = "META-INF/ceylon-fenix/checked-integer-parser.tsv";
        try (var archive = new JarFile(runtime.toFile())) {
            var rows = new String(jarBytes(archive, record), UTF_8).lines().toList();
            assertEquals(4, rows.stream().filter(row -> row.startsWith("checked\t")).count());
            assertEquals(5, rows.stream().filter(row -> row.startsWith("constant\t")).count());
            assertEquals(2, rows.stream().filter(row -> row.startsWith("checked-default\t")).count());
            assertEquals(3, rows.stream().filter(row -> row.startsWith("native-forward\t")).count());
            assertEquals(4, rows.stream().filter(row -> row.startsWith("string-link\t")).count());
            assertEquals(1, rows.stream().filter(row -> row.startsWith("native-string\t")).count());
            var source = "language/src/ceylon/language/parseInteger.ceylon";
            var provenance = new String(jarBytes(archive, "META-INF/ceylon-fenix/library-sources.tsv"), UTF_8).lines().toList();
            for (var path : List.of(source, "language/runtime/ceylon/language/Integer.java", "language/runtime/ceylon/language/String.java"))
                assertTrue(provenance.contains(pins.get(path) + "\t" + path), path);
        }

        var bytes = Files.readAllBytes(application.resolve("org/eclipse/ceylon/fenix/generated/Program.class"));
        var calls = ClassFile.of().parse(bytes).methods().stream().flatMap(method -> method.code().stream())
                .flatMap(code -> code.elementStream()).filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
        for (var target : List.of("ceylon/language/Integer.parse(Ljava/lang/String;J)Ljava/lang/Object;",
                "ceylon/language/Integer.parse(Ljava/lang/String;)Ljava/lang/Object;",
                "ceylon/language/parseInteger_.parseInteger(Ljava/lang/String;J)Lceylon/language/Integer;",
                "ceylon/language/parseInteger_.parseInteger(Ljava/lang/String;)Lceylon/language/Integer;",
                "ceylon/language/Integer.longValue()J"))
            assertTrue(calls.contains(target), calls::toString);
    }

    private static void assertMixedFloatBytecode(Path runtime, Path producer,
            Map<String, String> pins) throws IOException {
        var records = "META-INF/ceylon-fenix/";
        try (var archive = new JarFile(runtime.toFile()); var library = new JarFile(producer.toFile())) {
            var rows = new String(jarBytes(archive, records + "mixed-complete-float.tsv"), UTF_8).lines().toList();
            assertEquals(122, rows.stream().filter(row -> row.startsWith("classfile\t")).count());
            assertEquals(18, rows.stream().filter(row -> row.endsWith("\tsynthetic bridge")).count());
            assertEquals(38, rows.stream().filter(row -> row.startsWith("binding\t") && row.contains("\tchecked ")).count());
            assertEquals(7, rows.stream().filter(row -> row.startsWith("helper\t")).count());
            assertTrue(rows.stream().anyMatch(row -> row.startsWith("helper-link\tceylon/language/formatFloat_.formatFloat(")
                    && row.contains("org/eclipse/ceylon/fenix/runtime/UpstreamSpans\tcharacters\t(II)Lceylon/language/Iterable;")));
            var targets = Set.copyOf(rows.stream().filter(row -> row.startsWith("shared-link\t")).map(row -> row.split("\t"))
                    .map(fields -> fields[2] + "." + fields[3] + fields[4]).toList());
            assertEquals(Set.of("ceylon/language/Exception.<init>(Lceylon/language/String;)V",
                    "ceylon/language/Iterable.getFromFirst(J)Ljava/lang/Object;", "ceylon/language/String.measure(Ljava/lang/String;JJ)Ljava/lang/String;",
                    "org/eclipse/ceylon/compiler/java/Util.throwableMessage(Ljava/lang/Throwable;)Ljava/lang/String;",
                    "ceylon/language/String.repeat(Ljava/lang/String;J)Ljava/lang/String;",
                    "ceylon/language/String.getReversed(Ljava/lang/String;)Ljava/lang/String;"), targets);
            var provenance = new String(jarBytes(archive, records + "library-sources.tsv"), UTF_8).lines().toList();
            for (var source : List.of("language/runtime/ceylon/language/Float.java", "language/src/ceylon/language/parseFloat.ceylon",
                    "language/src/ceylon/language/formatFloat.ceylon", "language/src/ceylon/language/StringBuilder.ceylon",
                    "language/src/ceylon/language/Span.ceylon"))
                assertTrue(provenance.contains(pins.get(source) + "\t" + source), source);
            var caller = jarBytes(library, "producer/MixedFloatCalls.class");
            for (var item : List.of(List.of("magnitude", "(Lceylon/language/Number;)D", "ceylon/language/Number.getMagnitude()Ljava/lang/Object;"),
                    List.of("powerOfInteger", "(Lceylon/language/Number;J)D", "ceylon/language/Number.powerOfInteger(J)Ljava/lang/Object;"),
                    List.of("power", "(Lceylon/language/Exponentiable;D)D", "ceylon/language/Exponentiable.power(Ljava/lang/Object;)Ljava/lang/Object;"),
                    List.of("compare", "(Lceylon/language/Number;D)Lceylon/language/Comparison;", "ceylon/language/Comparable.compare(Ljava/lang/Object;)Lceylon/language/Comparison;"))) {
                var virtual = methodCalls(caller, item.get(0), item.get(1)).stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE)
                        .map(CompileCommandTest::memberKey).toList();
                assertEquals(List.of(item.get(2)), virtual);
            }
            var format = methodCalls(caller, "format", "(D)Ljava/lang/String;").stream().map(CompileCommandTest::memberKey)
                    .filter(call -> call.startsWith("ceylon/language/Float.format")).toList();
            assertEquals(5, format.size());
            assertEquals(4, format.stream().filter(call -> call.contains("format$")).count());
        }
    }

    private static void assertCheckedNumericBytecode(Path runtime, Path producer, Map<String, String> pins) throws IOException {
        var record = "META-INF/ceylon-fenix/checked-numeric.tsv";
        var expected = Map.ofEntries(Map.entry("Summable", 4), Map.entry("Multiplicable", 4), Map.entry("Invertible", 5),
                Map.entry("Numeric", 4), Map.entry("Number", 13), Map.entry("Integral", 8), Map.entry("Scalable", 6),
                Map.entry("Exponentiable", 6), Map.entry("Binary", 14), Map.entry("plus", 1), Map.entry("times", 1));
        try (var library = new JarFile(producer.toFile()); var language = new JarFile(runtime.toFile())) {
            var rows = new String(jarBytes(language, record), UTF_8).lines().toList();
            var sourceDigests = new String(jarBytes(language, "META-INF/ceylon-fenix/library-sources.tsv"), UTF_8).lines().toList();
            assertEquals(9, rows.stream().filter(row -> row.startsWith("body\t")).count());
            for (var entry : expected.entrySet()) {
                var source = "language/src/ceylon/language/" + entry.getKey() + ".ceylon";
                var digest = pins.get(source);
                assertTrue(sourceDigests.contains(digest + "\t" + source), source);
            }
            for (var descriptor : List.of(List.of("plus", "Summable", "addFrom", "Summable"),
                    List.of("times", "Numeric", "multiplyFrom", "Multiplicable"))) {
                var name = descriptor.get(0);
                var carrier = "Lceylon/language/" + descriptor.get(1) + ";";
                var signature = "(" + carrier + carrier + ")" + carrier;
                var forwarder = descriptor.get(2);
                var caller = jarBytes(library, "producer/" + forwarder + "_.class");
                var staticCalls = methodCalls(caller, forwarder, signature);
                assertEquals(1, staticCalls.size());
                assertEquals(Opcode.INVOKESTATIC, staticCalls.getFirst().opcode());
                assertEquals("ceylon/language/" + name + "_." + name + signature, memberKey(staticCalls.getFirst()));
                var holder = jarBytes(language, "ceylon/language/" + name + "_.class");
                assertEquals(List.of("ceylon/language/" + descriptor.get(3) + "." + name
                                + "(Ljava/lang/Object;)Ljava/lang/Object;"),
                        methodCalls(holder, name, signature).stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE)
                                .map(CompileCommandTest::memberKey).toList());
            }
            var integral = jarBytes(language, "ceylon/language/Integral$impl.class");
            var modulo = methodCalls(integral, "modulo", "(Ljava/lang/Object;)Ljava/lang/Object;").stream()
                    .map(CompileCommandTest::memberKey).toList();
            assertTrue(modulo.contains("ceylon/language/Integral.getString()Ljava/lang/String;"), modulo::toString);
            assertTrue(modulo.contains("ceylon/language/Integral.remainder(Ljava/lang/Object;)Ljava/lang/Object;"), modulo::toString);
            assertTrue(modulo.contains("ceylon/language/Summable.plus(Ljava/lang/Object;)Ljava/lang/Object;"), modulo::toString);
            assertTrue(modulo.contains("ceylon/language/AssertionError.<init>(Ljava/lang/String;)V"), modulo::toString);
            assertFalse(modulo.stream().anyMatch(call -> call.contains("toString")), modulo::toString);
            var binary = jarBytes(language, "ceylon/language/Binary.class");
            var support = methodCalls(binary, "set$bit", "(J)Z");
            assertEquals(List.of(Opcode.INVOKEINTERFACE, Opcode.INVOKEVIRTUAL),
                    support.stream().map(InvokeInstruction::opcode).toList());
            assertEquals(List.of("ceylon/language/Binary.$ceylon$language$Binary$impl()Lceylon/language/Binary$impl;",
                    "ceylon/language/Binary$impl.set$bit(J)Z"), support.stream().map(CompileCommandTest::memberKey).toList());
            var delegates = methodCalls(binary, "set", "(J)Ljava/lang/Object;");
            assertEquals(List.of(Opcode.INVOKEINTERFACE, Opcode.INVOKEINTERFACE),
                    delegates.stream().map(InvokeInstruction::opcode).toList());
            assertEquals(List.of("ceylon/language/Binary.set$bit(J)Z", "ceylon/language/Binary.set(JZ)Ljava/lang/Object;"),
                    delegates.stream().map(CompileCommandTest::memberKey).toList());
        }
    }

    private static void assertCheckedOrderingBytecode(Path runtime, Path producer, Path application, Map<String, String> pins) throws IOException {
        var descriptor = "(Lceylon/language/Comparable;Lceylon/language/Comparable;)Lceylon/language/Comparable;";
        var ledger = "META-INF/ceylon-fenix/checked-ordering.tsv";
        var applicationCalls = invocations(Files.readAllBytes(application.resolve("org/eclipse/ceylon/fenix/generated/Program.class")))
                .stream().map(CompileCommandTest::memberKey).toList();
        try (var library = new JarFile(producer.toFile()); var language = new JarFile(runtime.toFile())) {
            var rows = new String(jarBytes(language, ledger), UTF_8).lines().toList();
            assertEquals(3, rows.stream().filter(row -> row.startsWith("shortcut\t")).count());
            var enumerable = jarBytes(language, "ceylon/language/Enumerable$impl.class");
            var sign = methodCalls(enumerable, "offsetSign", "(Ljava/lang/Object;)J");
            assertEquals(List.of(Opcode.INVOKEINTERFACE, Opcode.INVOKESTATIC), sign.stream().map(InvokeInstruction::opcode).toList());
            assertEquals(List.of("ceylon/language/Enumerable.offset(Ljava/lang/Object;)J",
                    "ceylon/language/Integer.getSign(J)J"), sign.stream().map(CompileCommandTest::memberKey).toList());
            var provenance = jarText(language, "META-INF/ceylon-fenix/library-sources.tsv").lines().toList();
            for (var unit : List.of("Comparable", "Comparison", "Ordinal", "Enumerable", "smallest", "largest")) {
                var source = "language/src/ceylon/language/" + unit + ".ceylon";
                assertTrue(provenance.contains(pins.get(source) + "\t" + source), source);
            }
            for (var entry : Map.of("least", "smallest", "greatest", "largest").entrySet()) {
                var forwarder = entry.getKey();
                var target = entry.getValue();
                var owner = "ceylon/language/" + target + "_";
                var caller = jarBytes(library, "producer/" + forwarder + "_.class");
                var calls = methodCalls(caller, forwarder, descriptor);
                assertEquals(1, calls.size());
                assertEquals(Opcode.INVOKESTATIC, calls.getFirst().opcode());
                assertEquals(owner + "." + target + descriptor, memberKey(calls.getFirst()));
                assertTrue(applicationCalls.contains(owner + "." + target + descriptor), applicationCalls::toString);
                var body = jarBytes(language, owner + ".class");
                var identity = target.equals("smallest") ? "smallerThan" : "largerThan";
                assertEquals(List.of("ceylon/language/Comparable.equals(Ljava/lang/Object;)Z",
                        "ceylon/language/Comparable." + identity + "(Ljava/lang/Object;)Z"),
                        methodCalls(body, target, descriptor).stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE)
                                .map(CompileCommandTest::memberKey).toList());
            }
        }
    }

    private static void assertCheckedStreamBytecode(Path runtime, Path observer) throws IOException {
        var binding = "META-INF/ceylon-fenix/checked-stream-body-bindings.tsv";
        var input = "(Lceylon/language/Iterable;)";
        var caller = Files.readAllBytes(observer.resolve("BooleanStreamObserver.class"));
        try (var archive = new JarFile(runtime.toFile())) {
            var rows = new String(jarBytes(archive, binding), UTF_8).lines().toList();
            assertEquals(3, rows.stream().filter(row -> row.startsWith("body\t")).count());
                for (var item : Map.of("any", 978, "every", 996, "count", 958).entrySet()) {
                var name = item.getKey();
                var descriptor = input + (name.equals("count") ? "J" : "Z");
                var owner = "ceylon/language/" + name + "_";
                assertTrue(rows.stream().anyMatch(row -> row.startsWith("body\tlanguage/src/ceylon/language/" + name + ".ceylon\t")
                        && row.contains("ceylon.language::Iterable<ceylon.language::Boolean,ceylon.language::Null>")
                        && row.endsWith(owner.replace('/', '.') + "\t" + name + "\t" + descriptor)), rows::toString);
                var calls = methodCalls(caller, name, descriptor);
                assertEquals(1, calls.size());
                assertEquals(Opcode.INVOKESTATIC, calls.getFirst().opcode());
                assertEquals(owner + "." + name + descriptor, memberKey(calls.getFirst()));
                var body = jarBytes(archive, owner + ".class");
                var steps = methodCalls(body, name, descriptor).stream()
                        .filter(call -> !call.owner().asInternalName().equals(owner)
                                && !call.owner().asInternalName().equals("java/lang/AssertionError")).toList();
                var expected = new ArrayList<>(List.of("ceylon/language/Iterable.iterator()Lceylon/language/Iterator;",
                        "ceylon/language/Iterator.next()Ljava/lang/Object;", "ceylon/language/finished_.get_()Lceylon/language/Finished;",
                        "ceylon/language/Boolean.booleanValue()Z"));
                if (name.equals("count")) expected.add("ceylon/language/Integer.getSuccessor(J)J");
                assertEquals(expected, steps.stream().map(CompileCommandTest::memberKey).toList());
                assertEquals(List.of(Opcode.INVOKEINTERFACE, Opcode.INVOKEINTERFACE, Opcode.INVOKESTATIC, Opcode.INVOKEVIRTUAL),
                        steps.subList(0, 4).stream().map(InvokeInstruction::opcode).toList());
                var instructions = methodInstructions(body, name);
                assertTrue(instructions.stream().anyMatch(instruction -> instruction.opcode() == Opcode.IF_ACMPNE
                        || instruction.opcode() == Opcode.IF_ACMPEQ));
                assertEquals(List.of("ceylon/language/Boolean"), instructions.stream().filter(TypeCheckInstruction.class::isInstance)
                        .map(TypeCheckInstruction.class::cast).map(instruction -> instruction.type().asInternalName()).toList());
                var ops = instructions.stream().map(Instruction::opcode).toList();
                if (name.equals("count")) {
                    assertEquals(List.of(Opcode.LCONST_0, Opcode.LSTORE_1), ops.subList(0, 2));
                    assertEquals(2, Collections.frequency(ops, Opcode.LSTORE_1));
                    assertEquals(Opcode.LLOAD_1, ops.get(ops.indexOf(Opcode.LRETURN) - 1));
                    assertTrue(rows.stream().anyMatch(row -> row.startsWith("postfix-increment\t")
                            && row.contains("\tceylon.language::count.count\t")));
                } else {
                    var returned = new ArrayList<Opcode>();
                    for (int i = 1; i < ops.size(); i++) if (ops.get(i) == Opcode.IRETURN) returned.add(ops.get(i - 1));
                    assertEquals(name.equals("any") ? List.of(Opcode.ICONST_1, Opcode.ICONST_0)
                            : List.of(Opcode.ICONST_0, Opcode.ICONST_1), returned);
                }
            }
        }
    }

    private static void assertGenericInterfaceBytecode(Path runtime, Path observerJar) throws IOException {
        var binding = "META-INF/ceylon-fenix/checked-generic-interface-bindings.tsv";
        var gettable = "language/src/ceylon/language/meta/model/Gettable.ceylon";
        var array = "ceylon/language/Array";
        var indexed = "ceylon/language/IndexedCorrespondenceMutator";
        var setter = "(JLjava/lang/Object;)Ljava/lang/Object;";
        try (var archive = new JarFile(runtime.toFile()); var observer = new JarFile(observerJar.toFile())) {
            assertNull(archive.getJarEntry("ceylon/language/Correspondence.class"));
            var rows = new String(archive.getInputStream(archive.getJarEntry(binding)).readAllBytes(), UTF_8).lines().toList();
            assertEquals(5, rows.stream().filter(row -> row.startsWith("formal\t")).count());
            assertTrue(rows.stream().anyMatch(row -> row.startsWith("interface\t" + gettable + "\t14\t")
                    && row.contains("\tsealed\t")));
            assertTrue(rows.stream().anyMatch(row -> row.startsWith("native-refinement\tlanguage/src/" + array + ".ceylon\t126\t")
                    && row.endsWith("ceylon.language::IndexedCorrespondenceMutator.set\tceylon.language.Array\tset\t" + setter)));
            assertTrue(rows.stream().anyMatch(row -> row.startsWith("native-member\tlanguage/runtime/" + array + ".java\t1403\t")
                    && row.endsWith("\tceylon.language.Array\tset\t" + setter)));
            var bytes = observer.getInputStream(observer.getJarEntry("ceylon/language/serialization/GenericInterfacesObserver.class")).readAllBytes();
            assertGenericSetterCall(bytes, "indexedWrite", Opcode.INVOKEINTERFACE, indexed, setter);
            assertGenericSetterCall(bytes, "directWrite", Opcode.INVOKEVIRTUAL, array, setter);
        }
    }

    private static void assertGenericSetterCall(byte[] observer, String method, Opcode opcode, String owner, String setter) {
        var calls = methodCalls(observer, method, "(L" + owner + ";JLceylon/language/Integer;)Ljava/lang/Object;");
        assertEquals(1, calls.size());
        assertEquals(opcode, calls.getFirst().opcode());
        assertEquals(owner + ".set" + setter, memberKey(calls.getFirst()));
    }

    private static void assertNativeHelperBytecode(Path runtime, Path observerJar,
                                                   Map<String, String> frontendPins) throws Exception {
        var records = "META-INF/ceylon-fenix/";
        var catalogPath = records + "native-source-inventory.tsv";
        var bindings = records + "native-helper-bindings.tsv";
        var prefix = "org/eclipse/ceylon/compiler/java/language/";
        var carriers = Map.of("", "Ljava/lang/Object;", "Boolean", "Z", "Byte", "B", "Char", "C", "Double", "D", "Float", "F", "Int", "I", "Long", "J");
        try (var archive = new JarFile(runtime.toFile()); var observer = new JarFile(observerJar.toFile())) {
            var catalog = new String(archive.getInputStream(archive.getJarEntry(catalogPath)).readAllBytes(), UTF_8);
            var rows = catalog.lines().skip(1).map(row -> row.split("\t")).toList();
            assertEquals(163, rows.stream().filter(row -> row[0].startsWith("language/runtime/")).count());
            assertEquals(64, rows.stream().filter(row -> row[2].equals("METADATA")).count());
            assertEquals(64, rows.stream().filter(row -> row[2].equals("METADATA") && row[3].equals("WHOLE_OWNER")).count());
            assertEquals(27, rows.stream().filter(row -> row[2].equals("COUNTERPART")).count());
            assertEquals(14, rows.stream().filter(row -> row[3].equals("ADMITTED_WHOLE")).count());
            for (var row : rows) {
                if (row[2].equals("COUNTERPART")) assertEquals(frontendPins.get(row[0]), row[1], row[0]);
                if (row[3].equals("PENDING") || row[3].equals("EXCLUDED")) {
                    var javaPath = row[0].replaceFirst("^(language/runtime|model/src)/", "");
                    assertNull(archive.getJarEntry(javaPath.substring(0, javaPath.length() - 5) + ".class"), row[0]);
                }
            }
            var ledger = new String(archive.getInputStream(archive.getJarEntry(bindings)).readAllBytes(), UTF_8).lines().toList();
            assertEquals(15, ledger.size());
            var program = observer.getInputStream(observer.getJarEntry("ceylon/language/serialization/NativeHelpersObserver.class")).readAllBytes();
            var calls = methodCalls(program, "capture", "()V");
            var fields = instructions(program).stream().filter(FieldInstruction.class::isInstance).map(FieldInstruction.class::cast).toList();
            for (var type : carriers.entrySet()) {
                var getter = prefix + "Getter" + type.getKey();
                var descriptor = type.getValue();
                var getterEntry = getter + ".class";
                assertNativeHelperEntry(archive, rows, ledger, getterEntry);
                var klass = ClassFile.of().parse(archive.getInputStream(archive.getJarEntry(getterEntry)).readAllBytes());
                assertTrue(klass.flags().has(java.lang.reflect.AccessFlag.INTERFACE));
                var method = klass.methods().getFirst();
                assertEquals("get_", method.methodName().stringValue());
                assertEquals("()" + descriptor, method.methodType().stringValue());
                assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE
                        && memberKey(call).equals(getter + ".get_()" + descriptor)), getter);
                if (type.getKey().equals("Char") || type.getKey().equals("Float")) continue;
                var box = prefix + "VariableBox" + type.getKey();
                var boxEntry = box + ".class";
                assertNativeHelperEntry(archive, rows, ledger, boxEntry);
                var owner = ClassFile.of().parse(archive.getInputStream(archive.getJarEntry(boxEntry)).readAllBytes());
                var field = owner.fields().stream().filter(candidate -> candidate.fieldName().equalsString("ref")).findFirst().orElseThrow();
                assertEquals(descriptor, field.fieldType().stringValue());
                assertTrue(field.flags().has(java.lang.reflect.AccessFlag.PUBLIC));
                for (var args : List.of("()V", "(" + descriptor + ")V")) {
                    assertTrue(owner.methods().stream().anyMatch(candidate -> candidate.methodName().equalsString("<init>")
                            && candidate.methodType().equalsString(args)), box + args);
                    assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKESPECIAL
                            && memberKey(call).equals(box + ".<init>" + args)), box + args);
                }
                for (var operation : List.of(Opcode.GETFIELD, Opcode.PUTFIELD))
                    assertTrue(fields.stream().anyMatch(access -> access.opcode() == operation && access.owner().asInternalName().equals(box)
                            && access.name().equalsString("ref") && access.type().equalsString(descriptor)), box + operation);
            }
            for (var license : List.of("language", "model")) {
                var path = "META-INF/licenses/" + license + "-LICENSE";
                assertEquals("cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30",
                        sha256(archive.getInputStream(archive.getJarEntry(path)).readAllBytes()));
            }
        }
    }

    private static void assertAnnotationProtocolBytecode(Path runtime, Path observerJar)
            throws Exception {
        var nativeOwner = "org/eclipse/ceylon/compiler/java/runtime/metamodel/AnnotationBearing";
        var nativeSource = "language/runtime/" + nativeOwner + ".java";
        var digest = "48ba347505fca41d76aee00c86053111ca7b3cece5691ff563fdfe15e369d54b";
        var records = "META-INF/ceylon-fenix/";
        var formal = "(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;)Z";
        var javaAnnotations = "()[Ljava/lang/annotation/Annotation;";
        try (var archive = new JarFile(runtime.toFile()); var observer = new JarFile(observerJar.toFile())) {
            var ledger = new String(jarBytes(archive, records + "checked-annotation-protocol-bindings.tsv"), UTF_8).lines().toList();
            assertEquals(2, ledger.stream().filter(row -> row.startsWith("self-case\t")).count());
            assertEquals(1, ledger.stream().filter(row -> row.startsWith("method-type-parameter\t")
                    && row.endsWith("annotated\t" + formal)).count());
            assertEquals(1, ledger.stream().filter(row -> row.startsWith("method-constraint\t")
                    && row.contains("ceylon.language::Annotation")).count());
            for (var owner : Map.of("Annotation", 1L, "Annotated", 2L, "ConstrainedAnnotation", 7L,
                    "OptionalAnnotation", 6L, "SequencedAnnotation", 6L).entrySet()) {
                var source = "language/src/ceylon/language/" + owner.getKey() + ".ceylon";
            }
            var nativeBytes = jarBytes(archive, nativeOwner + ".class");
            var nativeLedger = new String(jarBytes(archive, records + "native-metamodel-bindings.tsv"), UTF_8).lines().toList();
            assertEquals(2, nativeLedger.size());
            assertEquals(String.join("\t", nativeSource, digest, nativeOwner + ".class", sha256(nativeBytes),
                    "unchanged whole metamodel interface source"), nativeLedger.getLast());
            assertTrue(new String(jarBytes(archive, records + "native-source-inventory.tsv"), UTF_8).lines()
                    .anyMatch(row -> row.equals(nativeSource + "\t" + digest + "\tMETAMODEL\tWHOLE_OWNER")));
            var initializer = methodInstructions(nativeBytes, "<clinit>");
            assertEquals(List.of(Opcode.ICONST_0, Opcode.ANEWARRAY, Opcode.PUTSTATIC, Opcode.RETURN),
                    initializer.stream().map(Instruction::opcode).toList());
            var array = (java.lang.classfile.instruction.NewReferenceArrayInstruction) initializer.get(1);
            assertEquals("java/lang/annotation/Annotation", array.componentType().asInternalName());
            var field = (FieldInstruction) initializer.get(2);
            assertEquals(nativeOwner, field.owner().asInternalName());
            assertEquals("NONE", field.name().stringValue());
            assertEquals("[Ljava/lang/annotation/Annotation;", field.type().stringValue());
            var caller = jarBytes(observer, "ceylon/language/serialization/AnnotationProtocolsObserver.class");
            var expected = Set.of("ceylon/language/Annotated.annotated" + formal, nativeOwner + ".$getJavaAnnotations$" + javaAnnotations,
                    nativeOwner + ".$isAnnotated$(Ljava/lang/Class;)Z");
            assertEquals(expected, instructions(caller).stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).filter(call -> call.opcode() == Opcode.INVOKEINTERFACE)
                    .map(CompileCommandTest::memberKey).filter(expected::contains).collect(java.util.stream.Collectors.toSet()));
            assertNull(archive.getJarEntry("org/eclipse/ceylon/compiler/java/language/Nonbean.class"));
            assertNull(archive.getJarEntry("ceylon/language/AnnotationAnnotation$annotation$.class"));
        }
    }

    private static void assertNativeMetadataBytecode(Path runtime, Path observerJar) throws Exception {
        var prefix = "org/eclipse/ceylon/compiler/java/metadata/";
        var binding = "META-INF/ceylon-fenix/native-metadata-bindings.tsv";
        try (var archive = new JarFile(runtime.toFile()); var observer = new JarFile(observerJar.toFile())) {
            var ledger = new String(jarBytes(archive, binding), UTF_8).lines().toList();
            assertEquals(65, ledger.size());
            var catalog = new String(jarBytes(archive, "META-INF/ceylon-fenix/native-source-inventory.tsv"), UTF_8)
                    .lines().filter(row -> row.endsWith("\tMETADATA\tWHOLE_OWNER")).map(row -> row.split("\t")).toList();
            var classes = archive.stream().map(JarEntry::getName).filter(name -> name.startsWith(prefix) && name.endsWith(".class"))
                    .collect(java.util.stream.Collectors.toSet());
            assertEquals(64, classes.size());
            var enumNames = Set.of(prefix + "Variance", prefix + "TupleElementType");
            for (var row : catalog) {
                var owner = row[0].substring("model/src/".length(), row[0].length() - ".java".length());
                var entry = owner + ".class";
                assertTrue(classes.remove(entry), entry);
                var bytes = jarBytes(archive, entry);
                assertTrue(ledger.contains(row[0] + "\t" + row[1] + "\t" + entry + "\t" + sha256(bytes)
                        + "\tunchanged whole model metadata source"), entry);
                var model = ClassFile.of().parse(bytes);
                assertEquals(owner, model.thisClass().asInternalName());
                assertEquals(enumNames.contains(owner), model.flags().has(java.lang.reflect.AccessFlag.ENUM), owner);
                assertEquals(!enumNames.contains(owner), model.flags().has(java.lang.reflect.AccessFlag.ANNOTATION), owner);
            }
            assertTrue(classes.isEmpty(), classes::toString);
            var program = ClassFile.of().parse(jarBytes(observer, "ceylon/language/serialization/NativeMetadataObserver.class"));
            var module = annotation(program, "L" + prefix + "Module;");
            assertEquals("ceylon.fenix.observer", ((AnnotationValue.OfString) annotationElement(module, "name")).stringValue());
            var imports = (AnnotationValue.OfArray) annotationElement(module, "dependencies");
            assertEquals(2, imports.values().size());
            var first = ((AnnotationValue.OfAnnotation) imports.values().getFirst()).annotation();
            var second = ((AnnotationValue.OfAnnotation) imports.values().getLast()).annotation();
            assertEquals("L" + prefix + "Import;", first.className().stringValue());
            assertEquals(first.className().stringValue(), second.className().stringValue());
            assertEquals(List.of("name"), first.elements().stream().map(element -> element.name().stringValue()).toList());
            assertTrue(((AnnotationValue.OfBoolean) annotationElement(second, "export")).booleanValue());
            assertTrue(((AnnotationValue.OfBoolean) annotationElement(second, "optional")).booleanValue());
            var method = program.methods().stream().filter(item -> item.methodName().equalsString("example")).findFirst().orElseThrow();
            var visible = method.findAttribute(Attributes.runtimeVisibleAnnotations()).orElseThrow().annotations();
            var invisible = method.findAttribute(Attributes.runtimeInvisibleAnnotations()).orElseThrow().annotations();
            assertEquals(List.of("L" + prefix + "Final;"), visible.stream().map(a -> a.className().stringValue()).toList());
            assertEquals(Set.of("L" + prefix + "AnnotationInstantiation;", "L" + prefix + "NamedArgument;"),
                    invisible.stream().map(a -> a.className().stringValue()).collect(java.util.stream.Collectors.toSet()));
            var instantiation = invisible.stream().filter(a -> a.className().equalsString("L" + prefix + "AnnotationInstantiation;"))
                    .findFirst().orElseThrow();
            assertEquals("Ljava/lang/String;", ((AnnotationValue.OfClass) annotationElement(instantiation, "primary")).className().stringValue());
            var arguments = ((AnnotationValue.OfArray) annotationElement(instantiation, "arguments")).values();
            assertEquals(List.of((short) 4, (short) -1), arguments.stream().map(value -> ((AnnotationValue.OfShort) value).shortValue()).toList());
            var importModel = ClassFile.of().parse(jarBytes(archive, prefix + "Import.class"));
            for (var name : List.of("export", "optional")) {
                var flag = importModel.methods().stream().filter(item -> item.methodName().equalsString(name)).findFirst().orElseThrow();
                assertEquals("()Z", flag.methodType().stringValue());
                var value = flag.findAttribute(Attributes.annotationDefault()).orElseThrow().defaultValue();
                assertFalse(((AnnotationValue.OfBoolean) value).booleanValue());
            }
        }
    }

    private static Annotation annotation(AttributedElement owner, String descriptor) {
        return owner.findAttribute(Attributes.runtimeVisibleAnnotations()).orElseThrow().annotations().stream()
                .filter(value -> value.className().equalsString(descriptor)).findFirst().orElseThrow();
    }

    private static AnnotationValue annotationElement(Annotation annotation, String name) {
        return annotation.elements().stream().filter(element -> element.name().equalsString(name)).findFirst().orElseThrow().value();
    }

    private static void assertNativeHelperEntry(JarFile archive, List<String[]> rows, List<String> ledger, String entry) throws Exception {
        var source = "language/runtime/" + entry.substring(0, entry.length() - 6) + ".java";
        var pinned = rows.stream().filter(row -> row[0].equals(source) && row[3].equals("ADMITTED_WHOLE")).findFirst().orElseThrow();
        var bytes = archive.getInputStream(archive.getJarEntry(entry)).readAllBytes();
        assertTrue(ledger.contains(source + "\t" + pinned[1] + "\t" + entry + "\t" + sha256(bytes) + "\tunchanged whole Java source"));
    }

    private static void assertMemberCalls(JarFile archive, String owner, String method, String descriptor,
                                          List<String> expected) throws IOException {
        var entry = archive.getJarEntry(owner + ".class");
        assertNotNull(entry, owner);
        var bytes = archive.getInputStream(entry).readAllBytes();
        assertEquals(expected, methodCalls(bytes, method, descriptor).stream().map(CompileCommandTest::memberKey).toList(),
                owner + "." + method + descriptor);
    }

    private static void assertCategoryBindings(List<String> bindings, String method, int callback,
                                               String scalarRange, String instanceRange) {
        var category = "language/src/ceylon/language/Category.ceylon";
        var companion = "ceylon.language.Category$impl\t" + method + "\t(Lceylon/language/Iterable;)Z";
        var instance = "ceylon.language.String\t" + method + "\t(Lceylon/language/Iterable;)Z";
        var nativeSource = "language/runtime/ceylon/language/String.java";
    }

    private static void assertCategoryBytecode(Path jar, Path classes, Map<String, String> pins) throws IOException {
        String bridge = "(Ljava/lang/String;Lceylon/language/Iterable;)Z";
        String slot = "(Lceylon/language/Iterable;)Z";
        var appClass = classes.resolve("org/eclipse/ceylon/fenix/generated/Program.class");
        var applicationCalls = invocations(Files.readAllBytes(appClass));
        try (var archive = new JarFile(jar.toFile())) {
            var source = archive.getInputStream(archive.getJarEntry("ceylon/language/String.class")).readAllBytes();
            var companion = archive.getInputStream(archive.getJarEntry("ceylon/language/Category$impl.class")).readAllBytes();
            for (var method : List.of("containsEvery", "containsAny")) {
                var applicationBridges = applicationCalls.stream()
                        .filter(call -> memberKey(call).equals("ceylon/language/String." + method + bridge)).toList();
                assertEquals(method.equals("containsEvery") ? 4 : 3, applicationBridges.size());
                assertTrue(applicationBridges.stream().allMatch(call -> call.opcode() == Opcode.INVOKESTATIC));
                assertEquals(List.of("ceylon/language/String.instance(Ljava/lang/String;)Lceylon/language/String;",
                        "ceylon/language/String." + method + slot), methodCalls(source, method, bridge).stream()
                        .map(CompileCommandTest::memberKey).toList());
                assertEquals(List.of("ceylon/language/String.$ceylon$language$Category$impl()Lceylon/language/Category$impl;",
                        "ceylon/language/Category$impl." + method + slot), methodCalls(source, method, slot).stream()
                        .map(CompileCommandTest::memberKey).toList());
                var calls = methodCalls(companion, method, slot);
                assertEquals(List.of("ceylon/language/Iterable.iterator()Lceylon/language/Iterator;",
                        "ceylon/language/Iterator.next()Ljava/lang/Object;", "ceylon/language/finished_.get_()Lceylon/language/Finished;",
                        "ceylon/language/Category.contains(Ljava/lang/Object;)Z"),
                        calls.stream().map(CompileCommandTest::memberKey).toList());
                assertEquals(Opcode.INVOKEINTERFACE, calls.getLast().opcode());
            }
            var provenance = jarText(archive, "META-INF/ceylon-fenix/library-sources.tsv").lines().toList();
            for (var input : List.of("language/src/ceylon/language/Category.ceylon", "language/runtime/ceylon/language/String.java"))
                assertTrue(provenance.contains(pins.get(input) + "\t" + input), input);
            var bindings = jarText(archive, "META-INF/ceylon-fenix/category-bindings.tsv").lines().toList();
            assertCategoryBindings(bindings, "containsEvery", 90, "1268-1273", "3350-3353");
            assertCategoryBindings(bindings, "containsAny", 105, "1261-1266", "3345-3348");
        }
    }

    private static List<InvokeInstruction> methodCalls(byte[] bytecode, String name, String descriptor) {
        return ClassFile.of().parse(bytecode).methods().stream()
                .filter(method -> method.methodName().equalsString(name) && method.methodType().equalsString(descriptor))
                .findFirst().orElseThrow().code().orElseThrow().elementStream()
                .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast).toList();
    }

    @Test void linksOriginalBooleanCasesAndNativeIteratorHelpersWithClosedDescriptors() throws Exception {
        String input = "boolean.ceylon";
        for (var name : List.of(input, "NominalRuntimeObserver.java")) {
            try (var fixture = getClass().getResourceAsStream("/programs/language-slice/nominal-descriptors/" + name)) {
                Files.copy(fixture, dir.resolve(name));
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated")).resolve("nominal.jar");
        copyRuntimeFixture(runtime);
        var linked = compileFixture("--out", "linked", "--entry", "run", "--language-runtime", runtime.toString(), input);
        assertEquals(0, linked.exit, linked.err);
        var classes = dir.resolve("linked/classes");
        var before = directoryClassDigests(classes);
        assertTrue(Collections.disjoint(before.keySet(), jarClassDigests(runtime).keySet()));
        var main = "org.eclipse.ceylon.fenix.generated.Program";
        var calls = invocations(Files.readAllBytes(classes.resolve(main.replace('.', '/') + ".class"))).stream()
                .map(CompileCommandTest::memberKey).toList();
        assertTrue(calls.contains("ceylon/language/Boolean.parse(Ljava/lang/String;)Ljava/lang/Object;"), calls::toString);
        assertTrue(calls.contains("ceylon/language/parseBoolean_.parseBoolean(Ljava/lang/String;)Lceylon/language/Boolean;"), calls::toString);
        assertBatchExit("invalid\nnull\n", process("java", List.of("--limit-modules", "java.base", "-cp",
                String.join(File.pathSeparator, runtime.toString(), classes.toString()), main)));
        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(runtime.toString(), "NominalRuntimeObserver.java"));
        assertBatchExit("nominal\n", process("java", List.of("--limit-modules", "java.base", "-cp",
                String.join(File.pathSeparator, runtime.toString(), "observer"), "NominalRuntimeObserver", runtime.toString())));
        String records = "META-INF/ceylon-fenix/";
        String descriptor = "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.class";
        try (var jar = new JarFile(runtime.toFile())) {
            assertEquals(62, jar.size());
            var sources = jarText(jar, records + "library-sources.tsv");
            for (var path : List.of("language/src/ceylon/language/impl/bases.ceylon", "language/src/ceylon/language/parseBoolean.ceylon",
                    "language/runtime/ceylon/language/Boolean.java", "model/src/org/eclipse/ceylon/compiler/java/metadata/CaseTypes.java"))
                assertTrue(sources.contains(path + "\n"), sources);
            var bindings = jarText(jar, records + "nominal-bindings.tsv");
            assertTrue(bindings.contains("String switch\tceylon.language.parseBoolean_\tparseBooleanInternal"), bindings);
            assertTrue(bindings.contains("closed nominal factory\torg.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor\tklass"), bindings);
            var omission = jarText(jar, records + "library-omissions.tsv");
            assertTrue(omission.contains("Descriptor subtype queries and metamodel conversion"), omission);
        }
        for (var damaged : List.of("missing", "changed")) {
            var jar = dir.resolve(damaged + ".jar");
            rewriteRuntime(runtime, jar, descriptor, damaged.equals("changed") ? new byte[] {0} : null);
            var rejected = command("--out", "rejected", "--entry", "run", "--language-runtime", jar.toString(), input);
            assertEquals(2, rejected.exit, rejected.err);
            assertTrue(rejected.err.contains(descriptor), rejected.err);
            assertFalse(Files.exists(dir.resolve("rejected")));
        }
        Files.writeString(dir.resolve("unsupported.ceylon"), """
                shared void run() {
                    value result = Boolean.parse("true");
                    if (is Boolean|String result) {
                        print("unexpected");
                    }
                }
                """);
        var unsupported = command("--out", "rejected", "--entry", "run", "--language-runtime", runtime.toString(), "unsupported.ceylon");
        assertEquals(1, unsupported.exit, unsupported.err);
        assertTrue(unsupported.err.matches("(?s).*unsupported\\.ceylon:3:[1-9][0-9]*: error: Type tests require an exact admitted union case.*"),
                unsupported.err);
        assertFalse(Files.exists(dir.resolve("rejected")));
        assertEquals(before, directoryClassDigests(classes));
    }

    @Test void linksCharacterAcrossIndependentCursorLibrariesAndGenericProtocols() throws Exception {
        String producerSource = "producer/Producer.ceylon", consumerSource = "consumer/Consumer.ceylon";
        for (var name : List.of(producerSource, consumerSource, "dispatch.ceylon", "CharacterObserver.java")) {
            var target = dir.resolve("character").resolve(name);
            Files.createDirectories(target.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/character/" + name)) {
                Files.copy(input, target);
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated")).resolve("character.jar");
        copyRuntimeFixture(runtime);
        for (var name : List.of("producer", "consumer")) {
            boolean producing = name.equals("producer");
            String[] arguments = {"--library", "--source-root", "character", "--out", name + ".jar",
                    "--language-runtime", runtime.toString(), "character/" + (producing ? producerSource : consumerSource)};
            var result = producing ? compileFixture(arguments) : command(arguments);
            assertEquals(0, result.exit, result.err);
            assertEquals("", result.err);
        }
        var produced = dir.resolve("producer.jar");
        var consumed = dir.resolve("consumer.jar");
        assertEquals(Set.of("producer/Producer.class"), jarClassDigests(produced).keySet());
        assertEquals(Set.of("consumer/Consumer.class"), jarClassDigests(consumed).keySet());
        try (var producer = new JarFile(produced.toFile()); var consumer = new JarFile(consumed.toFile())) {
            var producerClass = ClassFile.of().parse(producer.getInputStream(producer.getJarEntry("producer/Producer.class")).readAllBytes());
            assertTrue(producerClass.methods().stream().anyMatch(method ->
                    method.methodName().stringValue().equals("scalar") && method.methodType().stringValue().equals("()I")));
            assertTrue(jarText(producer, "META-INF/ceylon-fenix/declarations.tsv").contains(
                    "satisfies\tproducer.Producer\tceylon.language.Iterator<Character?>"));
            var consumerClass = ClassFile.of().parse(consumer.getInputStream(consumer.getJarEntry("consumer/Consumer.class")).readAllBytes());
            var classify = consumerClass.methods().stream().filter(method -> method.methodName().stringValue().equals("classify"))
                    .findFirst().orElseThrow();
            assertEquals("(Lceylon/language/Iterator<Lceylon/language/Character;>;)Ljava/lang/String;",
                    classify.findAttribute(java.lang.classfile.Attributes.signature()).orElseThrow().signature().stringValue());
            var calls = classify.code().orElseThrow().elementStream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).toList();
            assertEquals(1, calls.stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                    && memberKey(call).equals("ceylon/language/Iterator.next()Ljava/lang/Object;")).count());
            assertTrue(calls.stream().anyMatch(call -> memberKey(call).equals("ceylon/language/Character.intValue()I")),
                    calls::toString);
            assertTrue(invocations(producer.getInputStream(producer.getJarEntry("producer/Producer.class")).readAllBytes())
                    .stream().anyMatch(call -> memberKey(call).equals("ceylon/language/Character.instance(I)Lceylon/language/Character;")));
        }

        var linked = command("--out", "dispatch", "--entry", "run", "--language-runtime", runtime.toString(), "character/dispatch.ceylon");
        assertEquals(0, linked.exit, linked.err);
        var classes = dir.resolve("dispatch/classes");
        var classDigests = directoryClassDigests(classes);
        assertEquals(2, classDigests.size(), classDigests::toString);
        var main = "org.eclipse.ceylon.fenix.generated.Program";
        var mainClass = Files.readAllBytes(classes.resolve(main.replace('.', '/') + ".class"));
        var dispatch = invocations(mainClass);
        for (var method : List.of("Comparable.compare(Ljava/lang/Object;)Lceylon/language/Comparison;",
                "Enumerable.neighbour(J)Ljava/lang/Object;", "Enumerable.offset(Ljava/lang/Object;)J",
                "Ordinal.getPredecessor()Ljava/lang/Object;")) {
            assertTrue(dispatch.stream().anyMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE
                    && memberKey(call).equals("ceylon/language/" + method)), dispatch::toString);
        }
        assertEquals(2, dispatch.stream().filter(call -> memberKey(call).equals("ceylon/language/Character.hashCode(I)I")).count());
        var ops = ClassFile.of().parse(mainClass).methods().stream().flatMap(method -> method.code().stream())
                .flatMap(code -> code.elementStream()).filter(Instruction.class::isInstance)
                .map(Instruction.class::cast).map(Instruction::opcode).toList();
        assertEquals(2, Collections.frequency(ops, Opcode.I2L));
        assertTrue(ops.contains(Opcode.LMUL), ops::toString);
        assertBatchExit("128512\n16515334144\ntrue\n-1\ntrue\ntrue\ntrue\n", process("java", List.of("--limit-modules", "java.base", "-cp",
                String.join(File.pathSeparator, runtime.toString(), classes.toString()), main)));
        Files.createDirectory(dir.resolve("empty"));
        String cp = String.join(File.pathSeparator, runtime.toString(), "producer.jar", "consumer.jar");
        assertBatchExit("", compileObserver(cp, "character/CharacterObserver.java"));
        assertBatchExit("128512 null finished finished\n", process("java", List.of("--limit-modules", "java.base", "-cp",
                cp + File.pathSeparator + "observer", "CharacterObserver", runtime.toString(), "producer.jar", "consumer.jar")));

        try (var jar = new JarFile(runtime.toFile())) {
            assertEquals(70, jar.size());
            assertEquals(57, jarClassDigests(runtime).size());
            var bindings = jarText(jar, "META-INF/ceylon-fenix/character-bindings.tsv");
            assertTrue(bindings.contains("checked default sign\tceylon.language.Enumerable$impl\toffsetSign"), bindings);
            var omissions = jarText(jar, "META-INF/ceylon-fenix/library-omissions.tsv");
            assertTrue(omissions.contains("String and full collections remain open"), omissions);
        }
        var prior = Files.readAllBytes(produced);
        Files.writeString(dir.resolve("collection.ceylon"),
                "shared void run() { print(emptyOrSingleton(42).size); }\n");
        var collection = command("--out", "unsupported-collection", "--entry", "run",
                "--language-runtime", runtime.toString(), "collection.ceylon");
        assertEquals(1, collection.exit, collection.err);
        assertTrue(collection.err.contains("collection.ceylon:1:27: error: Stream elements require an exact admitted scalar"),
                collection.err);
        assertFalse(Files.exists(dir.resolve("unsupported-collection")));
        var wrongSource = Files.createDirectory(dir.resolve("character/wrong")).resolve("Wrong.ceylon");
        for (var declaration : List.of("String next() => \"wrong\";", "Character next() => 'x';")) {
            Files.writeString(wrongSource, "shared class Wrong() satisfies Iterator<Character?> {\n"
                    + "    shared actual " + declaration + "\n}\n");
            var rejected = command("--library", "--source-root", "character", "--language-runtime", runtime.toString(),
                    "--out", "refused.jar", wrongSource.toString());
            assertEquals(1, rejected.exit, rejected.err);
            assertTrue(rejected.err.contains("Wrong.ceylon:2:") && rejected.err.contains("next"), rejected.err);
            if (declaration.startsWith("Character"))
                assertTrue(rejected.err.contains("exact Character?|Finished"), rejected.err);
            assertFalse(Files.exists(dir.resolve("refused.jar")));
        }
        var missing = dir.resolve("missing.jar");
        var changed = dir.resolve("changed.jar");
        String helper = "ceylon/language/Enumerable$impl.class", owner = "ceylon/language/Character.class";
        rewriteRuntime(runtime, missing, helper, null);
        rewriteRuntime(runtime, changed, owner, new byte[] {0});
        for (var input : Map.of(missing, helper, changed, owner).entrySet()) {
            var refused = command("--library", "--source-root", "character", "--language-runtime", input.getKey().toString(),
                    "--out", "refused.jar", "character/" + producerSource);
            assertEquals(2, refused.exit, refused.err);
            assertTrue(refused.err.contains(input.getValue()), refused.err);
            assertFalse(Files.exists(dir.resolve("refused.jar")));
            var existing = command("--library", "--source-root", "character", "--language-runtime", input.getKey().toString(),
                    "--out", "producer.jar", "character/" + producerSource);
            assertEquals(2, existing.exit, existing.err);
            assertArrayEquals(prior, Files.readAllBytes(produced));
        }
    }

    @Test void sharesCanonicalEmptyAcrossIndependentLibrariesAndNativeCallable() throws Exception {
        String producerSource = "empty-sequence/producer/Producer.ceylon";
        String consumerSource = "empty-sequence/consumer/Consumer.ceylon";
        String observer = "empty-sequence/EmptySequenceObserver.java";
        String appSource = "empty-sequence/application.ceylon";
        String mixedSource = "empty-sequence/mixed.ceylon";
        for (var name : List.of(producerSource, consumerSource, observer, appSource, mixedSource)) {
            var target = dir.resolve(name);
            Files.createDirectories(target.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(input, target);
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated")).resolve("empty.jar");
        copyRuntimeFixture(runtime);
        for (var source : Map.of("producer.jar", producerSource, "consumer.jar", consumerSource).entrySet()) {
            String[] arguments = {"--library", "--source-root", "empty-sequence", "--out", source.getKey(),
                    "--language-runtime", runtime.toString(), source.getValue()};
            var result = source.getKey().equals("producer.jar") ? compileFixture(arguments) : command(arguments);
            assertEquals(0, result.exit, result.err);
            assertEquals("", result.err);
        }
        var producer = dir.resolve("producer.jar");
        var consumer = dir.resolve("consumer.jar");
        assertEquals(Set.of("producer/Producer.class"), jarClassDigests(producer).keySet());
        assertEquals(Set.of("consumer/Consumer.class"), jarClassDigests(consumer).keySet());
        try (var produced = new JarFile(producer.toFile()); var consumed = new JarFile(consumer.toFile())) {
            var producerBytes = produced.getInputStream(produced.getJarEntry("producer/Producer.class")).readAllBytes();
            var producerClass = ClassFile.of().parse(producerBytes);
            var create = producerClass.methods().stream().filter(method -> method.methodName().equalsString("create"))
                    .findFirst().orElseThrow();
            assertEquals("()Lceylon/language/Sequential;", create.methodType().stringValue());
            assertEquals("()Lceylon/language/Sequential<Ljava/lang/Void;>;",
                    create.findAttribute(java.lang.classfile.Attributes.signature()).orElseThrow().signature().stringValue());
            assertEquals(3, invocations(producerBytes).stream().filter(call ->
                    memberKey(call).equals("ceylon/language/empty_.get_()Lceylon/language/Empty;")).count());
            var consumerBytes = consumed.getInputStream(consumed.getJarEntry("consumer/Consumer.class")).readAllBytes();
            var calls = invocations(consumerBytes).stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE)
                    .map(CompileCommandTest::memberKey).toList();
            for (var method : List.of("Sequential.getSize()J", "Sequential.get(J)Ljava/lang/Object;",
                    "Sequential.getRest()Lceylon/language/Sequential;", "Sequential.iterator()Lceylon/language/Iterator;"))
                assertTrue(calls.contains("ceylon/language/" + method), calls::toString);
            assertEquals(2, Collections.frequency(calls, "ceylon/language/Iterator.next()Ljava/lang/Object;"));
        }
        Files.createDirectory(dir.resolve("empty"));
        String cp = String.join(File.pathSeparator, runtime.toString(), "producer.jar", "consumer.jar");
        assertBatchExit("", compileObserver(cp, observer));
        assertBatchExit("0 null same finished finished callable\n", process("java", List.of("--limit-modules", "java.base",
                "-Xverify:all", "-cp", cp + File.pathSeparator + "observer", "EmptySequenceObserver",
                runtime.toString(), "producer.jar", "consumer.jar")));

        var app = command("--out", "application", "--entry", "run", "--language-runtime", runtime.toString(), appSource);
        assertEquals(0, app.exit, app.err);
        var main = "org.eclipse.ceylon.fenix.generated.Program";
        var classes = dir.resolve("application/classes");
        assertEquals(Set.of(main.replace('.', '/') + ".class"), directoryClassDigests(classes).keySet());
        var appCalls = invocations(Files.readAllBytes(classes.resolve(main.replace('.', '/') + ".class"))).stream()
                .map(CompileCommandTest::memberKey).toList();
        assertTrue(appCalls.contains("ceylon/language/Empty.getRest()Lceylon/language/Empty;"), appCalls::toString);
        assertTrue(appCalls.contains("ceylon/language/List.getSize()J"), appCalls::toString);
        assertBatchExit("0\n0\ntrue\nceylon.language.finished_\nceylon.language.finished_\n", process("java", List.of(
                "--limit-modules", "java.base", "-Xverify:all", "-cp", runtime + File.pathSeparator + classes, main)));

        var mixed = command("--out", "mixed", "--entry", "run", "--language-runtime", runtime.toString(), mixedSource);
        assertEquals(0, mixed.exit, mixed.err);
        var mixedClasses = dir.resolve("mixed/classes");
        var mixedCalls = invocations(Files.readAllBytes(mixedClasses.resolve(main.replace('.', '/') + ".class"))).stream()
                .map(CompileCommandTest::memberKey).toList();
        assertTrue(mixedCalls.contains("ceylon/language/Empty.getSize()J"), mixedCalls::toString);
        assertTrue(mixedCalls.contains("ceylon/language/List.getSize()J"), mixedCalls::toString);
        assertTrue(mixedCalls.contains("org/eclipse/ceylon/fenix/generated/Program$$fixedTuple.rest()"
                + "Lorg/eclipse/ceylon/fenix/generated/Program$$sequential;"), mixedCalls::toString);
        String mixedOutput = "0\n0\ntail\n0\n0\n0\ntrue\n0\ntail\n0\ntrue\n0\n"
                + "0\n0\n0\nguard\n0\ntrue\n0\nguard\n0\n0\n";
        assertBatchExit(mixedOutput, process("java", List.of(
                "--limit-modules", "java.base", "-Xverify:all", "-cp", runtime + File.pathSeparator + mixedClasses, main)));

        Files.writeString(dir.resolve("private-list.ceylon"), """
                Integer size(Integer[] items) {
                    List<Integer> tail = items.rest;
                    return tail.size;
                }
                shared void run() { print(size([11, 12])); }
                """);
        var privateList = command("--out", "private-list", "--entry", "run", "--language-runtime", runtime.toString(), "private-list.ceylon");
        assertEquals(1, privateList.exit, privateList.err);
        assertTrue(privateList.err.contains("A sequence view requires a supported read"), privateList.err);
        assertFalse(Files.exists(dir.resolve("private-list")));

        var missing = dir.resolve("missing.jar");
        var changed = dir.resolve("changed.jar");
        String absent = "ceylon/language/Sequential.class", modified = "ceylon/language/empty_.class";
        rewriteRuntime(runtime, missing, absent, null);
        rewriteRuntime(runtime, changed, modified, new byte[] {0});
        var rejected = dir.resolve("refused.jar");
        var acceptedBytes = Files.readAllBytes(producer);
        for (var input : Map.of(missing, "missing entries [" + absent + "]", changed, "entry fingerprint mismatch: " + modified).entrySet()) {
            var result = command("--library", "--source-root", "empty-sequence", "--language-runtime", input.getKey().toString(),
                    "--out", rejected.toString(), producerSource);
            assertEquals(2, result.exit, result.err);
            assertTrue(result.err.contains(input.getValue()), result.err);
            assertFalse(Files.exists(rejected));
            var existing = command("--library", "--source-root", "empty-sequence", "--language-runtime", input.getKey().toString(),
                    "--out", producer.toString(), producerSource);
            assertEquals(2, existing.exit, existing.err);
            assertArrayEquals(acceptedBytes, Files.readAllBytes(producer));
        }
        assertBatchExit("missing Sequential\n", process("java", List.of("--limit-modules", "java.base", "-cp",
                String.join(File.pathSeparator, missing.toString(), "producer.jar", "consumer.jar", "observer"),
                "EmptySequenceObserver", "missing-sequential")));
    }

    @Test void linksNativeOneElementTupleAcrossIndependentLibraries() throws Exception {
        String root = "one-element-tuple";
        String producerSource = root + "/producer/Producer.ceylon";
        String consumerSource = root + "/consumer/Consumer.ceylon";
        String observer = root + "/TupleObserver.java";
        String mixedSource = root + "/mixed.ceylon";
        String optionalProducer = root + "/producer/OptionalProducer.ceylon";
        String optionalConsumer = root + "/consumer/OptionalConsumer.ceylon";
        String optionalObserver = root + "/EmptyOrSingletonObserver.java";
        String optionalApplication = root + "/optional-application.ceylon";
        for (var name : List.of(producerSource, consumerSource, observer, mixedSource,
                optionalProducer, optionalConsumer, optionalObserver, optionalApplication)) {
            var target = dir.resolve(name);
            Files.createDirectories(target.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(input, target);
            }
        }
        var built = dir.resolve("built.jar");
        copyRuntimeFixture(built);
        var runtime = Files.move(built, Files.createDirectory(dir.resolve("relocated")).resolve("tuple.jar"));
        var producer = dir.resolve("producer.jar");
        var consumer = dir.resolve("consumer.jar");
        for (var source : Map.of(producer, List.of(producerSource, optionalProducer),
                consumer, List.of(consumerSource, optionalConsumer)).entrySet()) {
            String[] arguments = {"--library", "--source-root", root, "--out", source.getKey().toString(),
                    "--language-runtime", runtime.toString(), source.getValue().getFirst(), source.getValue().getLast()};
            var result = source.getKey().equals(producer) ? compileFixture(arguments) : command(arguments);
            assertEquals(0, result.exit, result.err);
            assertEquals("", result.err);
        }
        assertEquals(Set.of("producer/Producer.class", "producer/OptionalProducer.class"), jarClassDigests(producer).keySet());
        assertEquals(Set.of("consumer/Consumer.class", "consumer/OptionalConsumer.class"), jarClassDigests(consumer).keySet());
        String descriptor = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        String emptyOrSingletonCall = "ceylon/language/emptyOrSingleton_.emptyOrSingleton(" + descriptor
                + "Ljava/lang/Object;)Lceylon/language/Sequential;";
        try (var produced = new JarFile(producer.toFile()); var consumed = new JarFile(consumer.toFile());
                var language = new JarFile(runtime.toFile())) {
            var producerBytes = produced.getInputStream(produced.getJarEntry("producer/Producer.class")).readAllBytes();
            var create = ClassFile.of().parse(producerBytes).methods().stream()
                    .filter(method -> method.methodName().equalsString("create")).findFirst().orElseThrow();
            assertEquals("(J)Lceylon/language/Tuple<Lceylon/language/Integer;Lceylon/language/Integer;Lceylon/language/Empty;>;",
                    create.findAttribute(java.lang.classfile.Attributes.signature()).orElseThrow().signature().stringValue());
            var producerCalls = invocations(producerBytes).stream().map(CompileCommandTest::memberKey).toList();
            assertEquals(2, Collections.frequency(producerCalls, "ceylon/language/Tuple.<init>(" + descriptor.repeat(3)
                    + "Ljava/lang/Object;Lceylon/language/Sequential;)V"));
            var consumerBytes = consumed.getInputStream(consumed.getJarEntry("consumer/Consumer.class")).readAllBytes();
            var consumerCalls = invocations(consumerBytes).stream().map(CompileCommandTest::memberKey).toList();
            for (var method : List.of("Sequence.getSize()J", "Sequence.getFirst()Ljava/lang/Object;",
                    "Sequence.get(J)Ljava/lang/Object;", "Sequence.iterator()Lceylon/language/Iterator;",
                    "Tuple.getRest()Lceylon/language/Sequential;", "Iterator.next()Ljava/lang/Object;"))
                assertTrue(consumerCalls.contains("ceylon/language/" + method), consumerCalls::toString);
            for (var entry : Map.of(produced, "producer/OptionalProducer.class", consumed, "consumer/OptionalConsumer.class").entrySet()) {
                var bytes = entry.getKey().getInputStream(entry.getKey().getJarEntry(entry.getValue())).readAllBytes();
                var calls = invocations(bytes).stream().map(CompileCommandTest::memberKey).toList();
                assertEquals(entry.getKey() == produced ? 1 : 2, Collections.frequency(calls, emptyOrSingletonCall), calls::toString);
                assertFalse(calls.stream().anyMatch(call -> call.startsWith("ceylon/language/Tuple.<init>")), calls::toString);
            }
            var optionalBytes = consumed.getInputStream(consumed.getJarEntry("consumer/OptionalConsumer.class")).readAllBytes();
            var commonCalls = invocations(optionalBytes).stream().map(CompileCommandTest::memberKey).toList();
            for (var slot : List.of("getSize()J", "get(J)Ljava/lang/Object;", "getRest()Lceylon/language/Sequential;",
                    "iterator()Lceylon/language/Iterator;"))
                assertTrue(commonCalls.contains("ceylon/language/Sequential." + slot), commonCalls::toString);
            var originalBytes = language.getInputStream(language.getJarEntry("ceylon/language/emptyOrSingleton_.class")).readAllBytes();
            var original = ClassFile.of().parse(originalBytes).methods().stream().filter(method -> method.methodName().equalsString("emptyOrSingleton"))
                    .findFirst().orElseThrow();
            assertEquals("<Element:Ljava/lang/Object;>(" + descriptor + "TElement;)Lceylon/language/Sequential<*>;",
                    original.findAttribute(java.lang.classfile.Attributes.signature()).orElseThrow().signature().stringValue());
            var originalCalls = invocations(originalBytes).stream().map(CompileCommandTest::memberKey).toList();
            assertEquals(2, Collections.frequency(originalCalls, "ceylon/language/empty_.get_()Lceylon/language/Empty;"));
            assertTrue(originalCalls.contains("ceylon/language/Tuple.<init>(" + descriptor.repeat(3)
                    + "Ljava/lang/Object;Lceylon/language/Sequential;)V"), originalCalls::toString);
        }
        Files.createDirectory(dir.resolve("empty"));
        String cp = String.join(File.pathSeparator, runtime.toString(), producer.toString(), consumer.toString());
        assertBatchExit("", compileObserver(cp, observer, optionalObserver));
        assertBatchExit("one same null empty finished Integer Character\n1 same empty finished 0 empty finished evaluations=2\n",
                process("java", List.of("--limit-modules", "java.base",
                "-Xverify:all", "-cp", cp + File.pathSeparator + "observer", "EmptyOrSingletonObserver",
                runtime.toString(), producer.toString(), consumer.toString())));

        var mixed = command("--out", "mixed", "--entry", "runBoth", "--language-runtime", runtime.toString(), mixedSource, optionalApplication);
        assertEquals(0, mixed.exit, mixed.err);
        var main = "org.eclipse.ceylon.fenix.generated.Program";
        var classes = dir.resolve("mixed/classes");
        var mixedCalls = invocations(Files.readAllBytes(classes.resolve(main.replace('.', '/') + ".class"))).stream()
                .map(CompileCommandTest::memberKey).toList();
        assertTrue(mixedCalls.contains("ceylon/language/Sequence.getFirst()Ljava/lang/Object;"), mixedCalls::toString);
        assertTrue(mixedCalls.contains("ceylon/language/Tuple.getRest()Lceylon/language/Sequential;"), mixedCalls::toString);
        assertTrue(mixedCalls.contains("org/eclipse/ceylon/fenix/generated/Program$$fixedTuple.rest()"
                + "Lorg/eclipse/ceylon/fenix/generated/Program$$sequential;"), mixedCalls::toString);
        assertTrue(mixedCalls.contains("ceylon/language/Iterator.next()Ljava/lang/Object;"), mixedCalls::toString);
        assertEquals(2, Collections.frequency(mixedCalls, emptyOrSingletonCall), mixedCalls::toString);
        String mixedOutput = "item\ntail\n1\n42\n-1\n0\n42\ntrue\nprivate\n17\n17\n17\n2\n2\n1\n17\n1\n17\n42\n"
                + "evaluate\nevaluate\n1\n42\n0\n0\n-1\n42\ntrue\ntrue\ntrue\n0\n2\n";
        assertBatchExit(mixedOutput, process("java", List.of(
                "--limit-modules", "java.base", "-Xverify:all", "-cp", runtime + File.pathSeparator + classes, main)));

        var accepted = Files.readAllBytes(producer);
        var mixedClasses = directoryClassDigests(classes);
        assertGroupedApplicationRejections("unsupported-tuple-operands",
                List.of("Tuple<String,String,Empty>(\"wrong\", [])", "Tuple<Integer,Integer,[Integer]>(1, [2])").stream()
                        .map(bad -> new Refusal("shared void run() { value wrong = " + bad + "; }",
                                "Linked Tuple construction requires exact")).toList(),
                "--language-runtime", runtime.toString());
        assertEquals(mixedClasses, directoryClassDigests(classes));
        Files.writeString(dir.resolve("public-unsupported.ceylon"), """
                void read() { value tuple = Tuple(17, []); print(tuple.last); }
                void slice() { value tuple = Tuple(17, []); print(tuple[0..0].size); }
                void each() { value tuple = Tuple(17, []); for (item in tuple) { print(item); } }
                shared void run() { read(); slice(); each(); }
                """);
        var unsupported = command("--out", "public-unsupported", "--entry", "run", "--language-runtime", runtime.toString(),
                "public-unsupported.ceylon");
        assertEquals(1, unsupported.exit, unsupported.err);
        assertTrue(unsupported.err.contains("public-unsupported.ceylon:1:")
                && unsupported.err.contains("Member is outside the projected public Tuple"), unsupported.err);
        assertTrue(unsupported.err.contains("public-unsupported.ceylon:2:")
                && unsupported.err.contains("Public Tuple indexing requires a single Integer index"), unsupported.err);
        assertTrue(unsupported.err.contains("public-unsupported.ceylon:3:")
                && unsupported.err.contains("Public Tuple traversal requires an explicit iterator pull"), unsupported.err);
        assertFalse(Files.exists(dir.resolve("public-unsupported")));
        Files.writeString(dir.resolve("wrong-optional.ceylon"), """
                shared void run() { value result = emptyOrSingleton<String?>("wrong"); print(result.size); }
                """);
        var wrong = command("--out", "wrong-optional", "--entry", "run", "--language-runtime", runtime.toString(), "wrong-optional.ceylon");
        assertEquals(1, wrong.exit, wrong.err);
        assertTrue(wrong.err.contains("wrong-optional.ceylon:1:") && wrong.err.contains("Linked emptyOrSingleton requires"), wrong.err);
        assertFalse(Files.exists(dir.resolve("wrong-optional")));
        assertEquals(mixedClasses, directoryClassDigests(classes));
        var missing = dir.resolve("missing.jar");
        var missingFunction = dir.resolve("missing-function.jar");
        var substituted = dir.resolve("substituted.jar");
        String absent = "ceylon/language/Tuple$TupleIterator.class", changed = "ceylon/language/Sequence.class";
        String functionOwner = "ceylon/language/emptyOrSingleton_.class";
        rewriteRuntime(runtime, missing, absent, null);
        rewriteRuntime(runtime, missingFunction, functionOwner, null);
        try (var jar = new JarFile(runtime.toFile())) {
            rewriteRuntime(runtime, substituted, changed, jar.getInputStream(jar.getJarEntry("ceylon/language/Sequential.class")).readAllBytes());
        }
        for (var invalid : Map.of(missing, "missing entries [" + absent + "]", missingFunction, "missing entries [" + functionOwner + "]",
                substituted, "entry fingerprint mismatch: " + changed).entrySet()) {
            var result = command("--library", "--source-root", root, "--language-runtime", invalid.getKey().toString(),
                    "--out", "refused.jar", producerSource);
            assertEquals(2, result.exit, result.err);
            assertTrue(result.err.contains(invalid.getValue()), result.err);
            assertFalse(Files.exists(dir.resolve("refused.jar")));
            var existing = command("--library", "--source-root", root, "--language-runtime", invalid.getKey().toString(),
                    "--out", producer.toString(), producerSource);
            assertEquals(2, existing.exit, existing.err);
            assertArrayEquals(accepted, Files.readAllBytes(producer));
        }
    }

    @Test void linksSourceSingletonAcrossIndependentLibrariesAndPreservesPrivateSequences() throws Exception {
        String root = "singleton";
        String producerSource = root + "/producer/Producer.ceylon";
        String consumerSource = root + "/consumer/Consumer.ceylon";
        String mixedSource = root + "/mixed.ceylon";
        String observer = root + "/SingletonObserver.java";
        for (var name : List.of(producerSource, consumerSource, mixedSource, observer)) {
            var target = dir.resolve(name);
            Files.createDirectories(target.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(input, target);
            }
        }
        var built = dir.resolve("built.jar");
        copyRuntimeFixture(built);
        var runtime = Files.move(built, Files.createDirectory(dir.resolve("relocated")).resolve("singleton.jar"));
        var producer = dir.resolve("producer.jar");
        var consumer = dir.resolve("consumer.jar");
        for (var artifact : Map.of(producer, producerSource, consumer, consumerSource).entrySet()) {
            String[] arguments = {"--library", "--source-root", root, "--out", artifact.getKey().toString(),
                    "--language-runtime", runtime.toString(), artifact.getValue()};
            var result = artifact.getKey().equals(producer) ? compileFixture(arguments) : command(arguments);
            assertEquals(0, result.exit, result.err);
            assertEquals("", result.err);
        }
        assertEquals(Set.of("producer/Producer.class"), jarClassDigests(producer).keySet());
        assertEquals(Set.of("consumer/Consumer.class"), jarClassDigests(consumer).keySet());
        String constructor = "ceylon/language/Singleton.<init>(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Ljava/lang/Object;)V";
        try (var produced = new JarFile(producer.toFile()); var consumed = new JarFile(consumer.toFile());
                var language = new JarFile(runtime.toFile())) {
            var producerBytes = produced.getInputStream(produced.getJarEntry("producer/Producer.class")).readAllBytes();
            var make = ClassFile.of().parse(producerBytes).methods().stream()
                    .filter(method -> method.methodName().equalsString("make")).findFirst().orElseThrow();
            assertEquals("(J)Lceylon/language/Singleton<Lceylon/language/Integer;>;",
                    make.findAttribute(java.lang.classfile.Attributes.signature()).orElseThrow().signature().stringValue());
            assertTrue(invocations(producerBytes).stream().map(CompileCommandTest::memberKey).anyMatch(constructor::equals));
            var consumerBytes = consumed.getInputStream(consumed.getJarEntry("consumer/Consumer.class")).readAllBytes();
            var calls = invocations(consumerBytes).stream().map(CompileCommandTest::memberKey).toList();
            for (var slot : List.of("Sequence.getSize()J", "Sequence.getFirst()Ljava/lang/Object;",
                    "Sequence.get(J)Ljava/lang/Object;", "Sequence.iterator()Lceylon/language/Iterator;",
                    "Singleton.getRest()Lceylon/language/Sequential;", "Singleton.getFromFirst(J)Ljava/lang/Object;",
                    "Iterator.next()Ljava/lang/Object;"))
                assertTrue(calls.contains("ceylon/language/" + slot), calls::toString);
            var list = language.getInputStream(language.getJarEntry("ceylon/language/List.class")).readAllBytes();
            assertTrue(invocations(list).stream().map(CompileCommandTest::memberKey)
                    .anyMatch("ceylon/language/List.getFromFirst(J)Ljava/lang/Object;"::equals));
        }
        Files.createDirectory(dir.resolve("empty"));
        String cp = String.join(File.pathSeparator, runtime.toString(), producer.toString(), consumer.toString());
        assertBatchExit("", compileObserver(cp, observer));
        assertBatchExit("Singleton<Integer> one identical box null bounds Empty two independent cursors Finished\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp", cp + File.pathSeparator + "observer",
                        "SingletonObserver", runtime.toString(), producer.toString(), consumer.toString())));
        var mixed = command("--out", "mixed", "--entry", "run", "--language-runtime", runtime.toString(), mixedSource);
        assertEquals(0, mixed.exit, mixed.err);
        var classes = dir.resolve("mixed/classes");
        var main = "org.eclipse.ceylon.fenix.generated.Program";
        var classDigests = directoryClassDigests(classes);
        var calls = invocations(Files.readAllBytes(classes.resolve(main.replace('.', '/') + ".class"))).stream()
                .map(CompileCommandTest::memberKey).toList();
        assertEquals(1, Collections.frequency(calls, constructor), calls::toString);
        assertTrue(calls.contains("ceylon/language/Sequence.getFirst()Ljava/lang/Object;"), calls::toString);
        assertTrue(classDigests.keySet().stream().anyMatch(name -> name.contains("$indexedSingleton$INTEGER")));
        assertTrue(classDigests.keySet().stream().anyMatch(name -> name.contains("$indexedSingleton$NULLABLE_STRING")));
        assertTrue(classDigests.keySet().stream().anyMatch(name -> name.contains("$fixedTuple")));
        assertTrue(Collections.disjoint(classDigests.keySet(), jarClassDigests(runtime).keySet()));
        assertBatchExit("1\n42\n-1\n0\n42\ntrue\n0\n17\n0\nseventeen\n19\n25\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp", runtime + File.pathSeparator + classes, main)));

        var unsupported = root + "/producer/Unsupported.ceylon";
        Files.writeString(dir.resolve(unsupported), """
                shared class Unsupported() {
                    shared void make() { print(Singleton<String>("wrong")); }
                }
                """);
        var rejected = command("--library", "--source-root", root, "--language-runtime", runtime.toString(),
                "--out", "refused.jar", unsupported);
        assertEquals(1, rejected.exit, rejected.err);
        assertTrue(rejected.err.contains("Unsupported.ceylon:2:")
                && rejected.err.contains("Linked Singleton construction requires exact Singleton<Integer>"), rejected.err);
        assertFalse(Files.exists(dir.resolve("refused.jar")));
        var wrong = root + "/producer/Wrong.ceylon";
        Files.writeString(dir.resolve(wrong), """
                shared class Wrong() {
                    shared Singleton<Integer> make() => Singleton<Integer>("wrong");
                }
                """);
        var wrongArgument = command("--library", "--source-root", root, "--language-runtime", runtime.toString(),
                "--out", "refused.jar", wrong);
        assertEquals(1, wrongArgument.exit, wrongArgument.err);
        assertTrue(wrongArgument.err.contains("Wrong.ceylon:2:") && wrongArgument.err.contains("not assignable"), wrongArgument.err);
        assertFalse(Files.exists(dir.resolve("refused.jar")));
        Files.writeString(dir.resolve("mixed-helper.ceylon"), """
                Singleton<Integer> pass(Singleton<Integer> item) => item;
                shared void run() {
                    for (index->item in pass(Singleton<Integer>(17)).indexed) { print(index); print(item); }
                    print(pass(Singleton<Integer>(42)).size);
                }
                """);
        var mixedHelper = command("--out", "refused-helper", "--entry", "run", "--language-runtime", runtime.toString(),
                "mixed-helper.ceylon");
        assertEquals(1, mixedHelper.exit, mixedHelper.err);
        assertTrue(mixedHelper.err.contains("mixed-helper.ceylon:4:")
                && mixedHelper.err.contains("A Singleton<Integer> helper cannot mix public and private indexed uses"), mixedHelper.err);
        assertFalse(Files.exists(dir.resolve("refused-helper")));
        var priorProducer = Files.readAllBytes(producer);
        var invalid = dir.resolve("missing-descriptor.jar");
        var descriptorEntry = "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.class";
        rewriteRuntime(runtime, invalid, descriptorEntry, null);
        var missing = command("--library", "--source-root", root, "--language-runtime", invalid.toString(),
                "--out", "refused.jar", producerSource);
        assertEquals(2, missing.exit, missing.err);
        assertTrue(missing.err.contains(invalid.toString()) && missing.err.contains("missing entries [" + descriptorEntry + "]"), missing.err);
        assertFalse(Files.exists(dir.resolve("refused.jar")));
        var existing = command("--library", "--source-root", root, "--language-runtime", invalid.toString(),
                "--out", producer.toString(), producerSource);
        assertEquals(2, existing.exit, existing.err);
        assertArrayEquals(priorProducer, Files.readAllBytes(producer));
    }

    @Test void retainsOptionalSingletonDescriptorsAndCursorNullAcrossArtifacts() throws Exception {
        String root = "optional-singleton";
        String producerSource = root + "/producer/Producer.ceylon";
        String consumerSource = root + "/consumer/Consumer.ceylon";
        String application = root + "/run.ceylon";
        String observer = root + "/OptionalSingletonObserver.java";
        for (var name : List.of(producerSource, consumerSource, application, observer)) {
            var target = dir.resolve(name);
            Files.createDirectories(target.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(input, target);
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated")).resolve("optional-singleton.jar");
        copyRuntimeFixture(runtime);
        var producer = dir.resolve("producer.jar");
        var consumer = dir.resolve("consumer.jar");
        for (var artifact : Map.of(producer, producerSource, consumer, consumerSource).entrySet()) {
            String[] arguments = {"--library", "--source-root", root, "--out", artifact.getKey().toString(),
                    "--language-runtime", runtime.toString(), artifact.getValue()};
            var result = artifact.getKey().equals(producer) ? compileFixture(arguments) : command(arguments);
            assertEquals(0, result.exit, result.err);
            assertEquals("", result.err);
        }
        assertEquals(Set.of("producer/Producer.class"), jarClassDigests(producer).keySet());
        assertEquals(Set.of("consumer/Consumer.class"), jarClassDigests(consumer).keySet());
        String descriptor = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        String union = "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.union([" + descriptor + ")" + descriptor;
        String constructor = "ceylon/language/Singleton.<init>(" + descriptor + "Ljava/lang/Object;)V";
        String collapse = "ceylon/language/emptyOrSingleton_.emptyOrSingleton(" + descriptor
                + "Ljava/lang/Object;)Lceylon/language/Sequential;";
        try (var produced = new JarFile(producer.toFile()); var consumed = new JarFile(consumer.toFile())) {
            String declarations = "META-INF/ceylon-fenix/declarations.tsv";
            var producerBindings = new String(produced.getInputStream(produced.getJarEntry(declarations)).readAllBytes(),
                    java.nio.charset.StandardCharsets.UTF_8);
            var consumerBindings = new String(consumed.getInputStream(consumed.getJarEntry(declarations)).readAllBytes(),
                    java.nio.charset.StandardCharsets.UTF_8);
            assertTrue(producerBindings.contains("\tmake\tmake\tshared\tInteger?\tSingleton<Integer?>\t"), producerBindings);
            assertTrue(consumerBindings.contains("\twidenCursor\twidenCursor\tshared\tceylon.language.Iterator<Integer>\tceylon.language.Iterator<Integer?>\t"),
                    consumerBindings);
            assertTrue(consumerBindings.contains("\twiden\twiden\tshared\tSingleton<Integer?>\tSequence<Integer?>\t"), consumerBindings);
            assertTrue(consumerBindings.contains("\tsequential\tsequential\tshared\tSequence<Integer?>\tSequential<Integer?>\t"), consumerBindings);
            var producerBytes = produced.getInputStream(produced.getJarEntry("producer/Producer.class")).readAllBytes();
            var producerCalls = invocations(producerBytes).stream().map(CompileCommandTest::memberKey).toList();
            assertEquals(2, Collections.frequency(producerCalls, union), producerCalls::toString);
            assertEquals(3, Collections.frequency(producerCalls, constructor), producerCalls::toString);
            assertEquals(1, Collections.frequency(producerCalls, collapse), producerCalls::toString);
            var consumerBytes = consumed.getInputStream(consumed.getJarEntry("consumer/Consumer.class")).readAllBytes();
            var consumerCalls = invocations(consumerBytes).stream().map(CompileCommandTest::memberKey).toList();
            for (var slot : List.of("Sequence.getSize()J", "Sequence.getFirst()Ljava/lang/Object;",
                    "Sequential.get(J)Ljava/lang/Object;", "Sequence.iterator()Lceylon/language/Iterator;",
                    "Sequential.iterator()Lceylon/language/Iterator;", "Iterator.next()Ljava/lang/Object;"))
                assertTrue(consumerCalls.contains("ceylon/language/" + slot), consumerCalls::toString);
        }
        Files.createDirectory(dir.resolve("empty"));
        String cp = String.join(File.pathSeparator, runtime.toString(), producer.toString(), consumer.toString());
        assertBatchExit("", compileObserver(cp, observer));
        assertBatchExit("Integer? null then Finished, present original box, equal union descriptors, empty comparison\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp", cp + File.pathSeparator + "observer",
                        "OptionalSingletonObserver", runtime.toString(), producer.toString(), consumer.toString())));

        var mixed = command("--out", "mixed", "--entry", "run", "--language-runtime", runtime.toString(), application);
        assertEquals(0, mixed.exit, mixed.err);
        var classes = dir.resolve("mixed/classes");
        assertTrue(Collections.disjoint(directoryClassDigests(classes).keySet(), jarClassDigests(runtime).keySet()));
        assertBatchExit("evaluate\n1\n1\n-1\n42\ntrue\ntrue\ntrue\n0\ntrue\n19\n23\n-1\ntrue\n0\n17\n25\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp", runtime + File.pathSeparator + classes,
                        "org.eclipse.ceylon.fenix.generated.Program")));

        var badSource = root + "/producer/Unsupported.ceylon";
        Files.writeString(dir.resolve(badSource), """
                shared class Unsupported() {
                    shared void make() { print(Singleton<String?>(null)); }
                }
                """);
        var wrongType = command("--library", "--source-root", root, "--language-runtime", runtime.toString(),
                "--out", "refused.jar", badSource);
        assertEquals(1, wrongType.exit, wrongType.err);
        assertTrue(wrongType.err.contains("Unsupported.ceylon:2:")
                && wrongType.err.contains("Singleton<Integer> or Singleton<Integer?>"), wrongType.err);
        assertFalse(Files.exists(dir.resolve("refused.jar")));
        var invalid = dir.resolve("missing-null.jar");
        rewriteRuntime(runtime, invalid, "ceylon/language/Null.class", null);
        var missing = command("--library", "--source-root", root, "--language-runtime", invalid.toString(),
                "--out", "refused.jar", producerSource);
        assertEquals(2, missing.exit, missing.err);
        assertTrue(missing.err.contains(invalid.toString()) && missing.err.contains("missing entries [ceylon/language/Null.class]"), missing.err);
        assertFalse(Files.exists(dir.resolve("refused.jar")));
    }

    @Test void invokesCapturedFixedUnaryCallablesAcrossIndependentLibraries() throws Exception {
        String root = "fixed-unary-callable";
        String producerSource = root + "/producer/Producer.ceylon";
        String consumerSource = root + "/consumer/Consumer.ceylon";
        String observer = root + "/CallableObserver.java";
        for (var name : List.of(producerSource, consumerSource, observer)) {
            var target = dir.resolve(name);
            Files.createDirectories(target.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(input, target);
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated")).resolve("callable.jar");
        copyRuntimeFixture(runtime);
        var producer = dir.resolve("producer.jar");
        var consumer = dir.resolve("consumer.jar");
        for (var artifact : Map.of(producer, producerSource, consumer, consumerSource).entrySet()) {
            String[] arguments = {"--library", "--source-root", root, "--out", artifact.getKey().toString(),
                    "--language-runtime", runtime.toString(), artifact.getValue()};
            var result = artifact.getKey().equals(producer) ? compileFixture(arguments) : command(arguments);
            assertEquals(0, result.exit, result.err);
            assertEquals("", result.err);
        }
        var firstClosure = "producer/Producer$$closure0.class";
        var wrapper = "consumer/Consumer$$closure0.class";
        assertEquals(Set.of("producer/Producer.class", "producer/Projections.class", firstClosure,
                "producer/Producer$$closure1.class", "producer/Producer$$closure2.class"), jarClassDigests(producer).keySet());
        assertEquals(Set.of("consumer/Consumer.class", wrapper), jarClassDigests(consumer).keySet());
        assertTrue(Collections.disjoint(jarClassDigests(producer).keySet(), jarClassDigests(runtime).keySet()));
        var collision = dir.resolve("collision").resolve(firstClosure);
        Files.createDirectories(collision.getParent());
        try (var produced = new JarFile(producer.toFile()); var consumed = new JarFile(consumer.toFile())) {
            var declarations = "META-INF/ceylon-fenix/declarations.tsv";
            var producerBindings = new String(produced.getInputStream(produced.getJarEntry(declarations)).readAllBytes(), UTF_8);
            var consumerBindings = new String(consumed.getInputStream(consumed.getJarEntry(declarations)).readAllBytes(), UTF_8);
            assertTrue(producerBindings.contains("\toffset\toffset\tshared\tInteger\tInteger(Integer)\t"), producerBindings);
            assertTrue(consumerBindings.contains("\tapply\tapply\tshared\tInteger(Integer),Integer\tInteger\t"), consumerBindings);
            var sourceOwners = "META-INF/ceylon-fenix/library-sources.tsv";
            var inventory = new String(produced.getInputStream(produced.getJarEntry(sourceOwners)).readAllBytes(), UTF_8);
            assertTrue(inventory.contains("emitted-owner\tproducer.Producer$$closure0\n"), inventory);
            var bytes = produced.getInputStream(produced.getJarEntry(firstClosure)).readAllBytes();
            Files.write(collision, bytes);
            var closure = ClassFile.of().parse(bytes);
            assertEquals("org/eclipse/ceylon/compiler/java/language/AbstractCallable",
                    closure.superclass().orElseThrow().asInternalName());
            assertTrue(closure.methods().stream().anyMatch(method -> method.methodName().equalsString("$call$")
                    && method.methodType().equalsString("(Ljava/lang/Object;)Ljava/lang/Object;")));
            var slot = "ceylon/language/Callable.$call$(Ljava/lang/Object;)Ljava/lang/Object;";
            var producerBytes = produced.getInputStream(produced.getJarEntry("producer/Producer.class")).readAllBytes();
            for (var method : List.of("applyStep", "applyRead")) {
                var calls = methodInstructions(producerBytes, method).stream().filter(InvokeInstruction.class::isInstance)
                        .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
                assertEquals(1, Collections.frequency(calls, "producer/Producer.counters(J)Lproducer/Projections;"), calls::toString);
                assertEquals(1, Collections.frequency(calls, slot), calls::toString);
            }
            for (var entry : List.of("consumer/Consumer.class", wrapper)) {
                var calls = invocations(consumed.getInputStream(consumed.getJarEntry(entry)).readAllBytes());
                assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE && memberKey(call).equals(slot)),
                        () -> calls.stream().map(CompileCommandTest::memberKey).toList().toString());
            }
        }
        Files.createDirectory(dir.resolve("empty"));
        var cp = String.join(File.pathSeparator, runtime.toString(), producer.toString(), consumer.toString());
        assertBatchExit("", compileObserver(cp, observer));
        assertBatchExit("42 through native Callable, shared cells, isolated factories, original failure and forwarding\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp", cp + File.pathSeparator + "observer",
                        "CallableObserver", runtime.toString(), producer.toString(), consumer.toString())));

        var before = Files.readAllBytes(producer);
        var existing = command("--library", "--source-root", root, "--language-runtime", runtime.toString(),
                "--out", producer.toString(), producerSource);
        assertEquals(2, existing.exit, existing.err);
        assertArrayEquals(before, Files.readAllBytes(producer));
        var shadowed = command("--library", "--source-root", root, "--language-runtime", runtime.toString(),
                "--java-dependency", "collision", "--out", "refused.jar", producerSource);
        assertEquals(2, shadowed.exit, shadowed.err);
        assertTrue(shadowed.err.contains("Source/binary package conflict: producer"), shadowed.err);
        assertFalse(Files.exists(dir.resolve("refused.jar")));

        Map<String, String> rejected = Map.of(
                "WrongArgument", "shared Integer apply(Integer(Integer) callback) => callback(\"41\");",
                "WrongResult", "shared Integer(Integer) make() => (Integer item) => \"42\";",
                "UnsupportedSignature", "shared String(Integer) make() => (Integer item) => \"42\";");
        for (var item : rejected.entrySet()) {
            var source = root + "/producer/" + item.getKey() + ".ceylon";
            Files.writeString(dir.resolve(source), "shared class " + item.getKey() + "() {\n    " + item.getValue() + "\n}\n");
            var result = command("--library", "--source-root", root, "--language-runtime", runtime.toString(),
                    "--out", "refused.jar", source);
            assertEquals(1, result.exit, result.err);
            assertTrue(result.err.contains(item.getKey() + ".ceylon:2:") && result.err.contains("Integer"), result.err);
            assertFalse(Files.exists(dir.resolve("refused.jar")));
        }
        var predecessor = dir.resolve("optional-singleton.jar");
        copyRuntimeFixture(predecessor);
        var missingCapability = command("--library", "--source-root", root, "--language-runtime", predecessor.toString(),
                "--out", "refused.jar", producerSource);
        assertEquals(1, missingCapability.exit, missingCapability.err);
        assertTrue(missingCapability.err.contains("Producer.ceylon:1:")
                && missingCapability.err.contains("require the fixed-unary callable language runtime"), missingCapability.err);
        assertFalse(Files.exists(dir.resolve("refused.jar")));
        var invalid = dir.resolve("missing-callable.jar");
        var owner = "org/eclipse/ceylon/compiler/java/language/AbstractCallable.class";
        rewriteRuntime(runtime, invalid, owner, null);
        var missing = command("--library", "--source-root", root, "--language-runtime", invalid.toString(),
                "--out", "refused.jar", producerSource);
        assertEquals(2, missing.exit, missing.err);
        assertTrue(missing.err.contains("missing entries [" + owner + "]"), missing.err);
        assertFalse(Files.exists(dir.resolve("refused.jar")));
    }

    @Test void invokesLinkedNativeStringThroughCheckedCalls() throws Exception {
        var root = "/programs/language-slice/string/";
        for (var name : List.of("run.ceylon", "StringObserver.java")) {
            try (var source = getClass().getResourceAsStream(root + name)) {
                Files.copy(source, dir.resolve(name));
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated")).resolve("string.jar");
        copyRuntimeFixture(runtime);
        var compiled = compileFixture("--out", "app", "--entry", "run", "--language-runtime", runtime.toString(), "run.ceylon");
        assertEquals(0, compiled.exit, compiled.err);
        var app = dir.resolve("app/classes");
        assertBatchExit("""
                😀
                0
                2
                128512
                missing
                overflow
                65
                128512
                finished
                128512
                128512
                0
                receiver
                size
                 x\s
                receiver
                size
                fill
                😀x😀
                receiver
                size
                throwing fill
                argument rejected
                scalar A😀
                """, process("java", List.of("--limit-modules", "java.base", "-Xverify:all",
                        "-cp", app + File.pathSeparator + runtime, "org.eclipse.ceylon.fenix.generated.Program")));

        assertBatchExit("", compileObserver(runtime.toString(), "StringObserver.java"));
        assertBatchExit("native String, List, Character, Singleton and canonical traversal\n", process("java",
                List.of("--limit-modules", "java.base", "-Xverify:all", "-cp", runtime + File.pathSeparator + "observer",
                        "StringObserver", runtime.toString())));

        var program = app.resolve("org/eclipse/ceylon/fenix/generated/Program.class");
        var invocationSites = ClassFile.of().parse(Files.readAllBytes(program)).methods().stream()
                .flatMap(method -> method.code().stream()).flatMap(code -> code.elementStream())
                .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                .map(CompileCommandTest::memberKey).toList();
        assertEquals(4, Collections.frequency(invocationSites, "ceylon/language/String.<init>(Lceylon/language/Iterable;)V"),
                invocationSites::toString);
        assertEquals(1, Collections.frequency(invocationSites, "ceylon/language/String.pad(J)Ljava/lang/String;"));
        assertEquals(2, Collections.frequency(invocationSites, "ceylon/language/String.pad(JI)Ljava/lang/String;"));
        try (var jar = new JarFile(runtime.toFile())) {
            var owner = jar.getInputStream(jar.getJarEntry("ceylon/language/String.class")).readAllBytes();
            assertTrue(ClassFile.of().parse(owner).methods().stream().anyMatch(method -> method.methodName().equalsString("pad")
                    && method.methodType().equalsString("(J)Ljava/lang/String;")
                    && method.code().orElseThrow().elementStream().filter(InvokeInstruction.class::isInstance)
                        .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey)
                        .anyMatch(site -> site.equals("ceylon/language/String.pad$character(J)I"))));
        }

        var unsupported = dir.resolve("unsupported.ceylon");
        Files.writeString(unsupported, """
                shared void unsupportedCarrier() {
                    print(String({'a'}));
                }
                shared void unsupportedMember() {
                    print("a".startsWith("a"));
                }
                shared void run() {
                    unsupportedCarrier();
                    unsupportedMember();
                }
                """);
        var refused = command("--out", "refused", "--entry", "run", "--language-runtime",
                dir.relativize(runtime).toString(), "unsupported.ceylon");
        assertEquals(1, refused.exit, refused.err);
        assertTrue(refused.err.contains("unsupported.ceylon:2:") && refused.err.contains("canonical Empty or Singleton<Character>"),
                refused.err);
        assertTrue(refused.err.matches("(?s).*unsupported\\.ceylon:5:[1-9][0-9]*: error:.*"), refused.err);
        assertFalse(Files.exists(dir.resolve("refused")));
        Files.writeString(unsupported, "shared void run() { print(String(\"A😀\")); }");
        var absent = command("--out", "absent", "--entry", "run", "unsupported.ceylon");
        assertEquals(1, absent.exit, absent.err);
        assertTrue(absent.err.matches("(?s).*unsupported\\.ceylon:1:[1-9][0-9]*: error:.*"), absent.err);
        assertFalse(Files.exists(dir.resolve("absent")));
        rewriteRuntime(runtime, dir.resolve("substituted.jar"), "ceylon/language/String.class", new byte[] {0});
        var substituted = command("--out", "substituted", "--entry", "run", "--language-runtime",
                "substituted.jar", "run.ceylon");
        assertEquals(2, substituted.exit, substituted.err);
        assertTrue(substituted.err.contains("entry fingerprint mismatch: ceylon/language/String.class"), substituted.err);
        assertFalse(Files.exists(dir.resolve("substituted")));
    }

    @Test void invokesOriginalEveryPairAcrossIndependentLibraries() throws Exception {
        var root = "every-pair";
        var producerSource = root + "/producer/Producer.ceylon";
        var consumerSource = root + "/consumer/Consumer.ceylon";
        var observer = root + "/EveryPairObserver.java";
        var application = root + "/run.ceylon";
        for (var name : List.of(producerSource, consumerSource, observer, application)) {
            var target = dir.resolve(name);
            Files.createDirectories(target.getParent());
            try (var source = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(source, target);
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated")).resolve("pairs.jar");
        copyRuntimeFixture(runtime);
        var producer = compileFixture("--library", "--source-root", root, "--out", "producer.jar",
                "--language-runtime", runtime.toString(), producerSource);
        var consumer = command("--library", "--source-root", root, "--out", "consumer.jar",
                "--language-runtime", runtime.toString(), consumerSource);
        for (var compiled : List.of(producer, consumer)) {
            assertEquals(0, compiled.exit, compiled.err);
            assertEquals("", compiled.err);
        }
        var runtimeAndLibraries = String.join(File.pathSeparator, runtime.toString(), "producer.jar", "consumer.jar");
        assertBatchExit("", compileObserver(runtimeAndLibraries, observer));
        assertBatchExit("everyPair preserves binary descriptors, pull order, data null and failure identity\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        runtimeAndLibraries + File.pathSeparator + "observer", "EveryPairObserver",
                        runtime.toString(), "producer.jar", "consumer.jar")));

        var app = command("--out", "app", "--entry", "run", "--language-runtime", runtime.toString(), application);
        assertEquals(0, app.exit, app.err);
        assertBatchExit("true\ntrue\ntrue\n", process("java", List.of("--limit-modules", "java.base", "-Xverify:all",
                "-cp", "app/classes" + File.pathSeparator + runtime, "org.eclipse.ceylon.fenix.generated.Program")));
        var binary = "ceylon/language/Callable.$call$(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";
        var pair = "ceylon/language/everyPair_.everyPair(Lceylon/language/Iterable;Lceylon/language/Iterable;Lceylon/language/Callable;)Z";
        try (var library = new JarFile(runtime.toFile()); var caller = new JarFile(dir.resolve("consumer.jar").toFile())) {
            var body = library.getInputStream(library.getJarEntry("ceylon/language/everyPair_.class")).readAllBytes();
            assertEquals(List.of("ceylon/language/Iterable.iterator()Lceylon/language/Iterator;",
                    "ceylon/language/Iterable.iterator()Lceylon/language/Iterator;",
                    "ceylon/language/Iterator.next()Ljava/lang/Object;", "ceylon/language/Iterator.next()Ljava/lang/Object;",
                    binary, "ceylon/language/Boolean.booleanValue()Z"),
                    methodInstructions(body, "everyPair").stream().filter(InvokeInstruction.class::isInstance)
                        .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList());
            var callSites = caller.getInputStream(caller.getJarEntry("consumer/Consumer.class")).readAllBytes();
            assertTrue(methodInstructions(callSites, "matching").stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).anyMatch(instruction -> memberKey(instruction).equals(pair)));
            assertTrue(methodInstructions(callSites, "direct").stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).anyMatch(instruction -> instruction.opcode() == Opcode.INVOKEINTERFACE
                            && memberKey(instruction).equals(binary)));
        }
        var incompatible = dir.resolve(root + "/incompatible.ceylon");
        Files.writeString(incompatible, """
                shared void run() {
                    print(everyPair("x", "y", (Integer left, Character right) => true));
                }
                """);
        var rejected = command("--out", "refused-type", "--entry", "run", "--language-runtime",
                runtime.toString(), root + "/incompatible.ceylon");
        assertEquals(1, rejected.exit, rejected.err);
        assertTrue(rejected.err.matches("(?s).*incompatible\\.ceylon:2:[1-9][0-9]*: error:.*"), rejected.err);
        assertFalse(Files.exists(dir.resolve("refused-type")));
        Files.writeString(incompatible, """
                shared void run() {
                    print(everyPair({'x'}, "y", (Character left, Character right) => true));
                }
                """);
        rejected = command("--out", "refused-iterable", "--entry", "run", "--language-runtime",
                runtime.toString(), root + "/incompatible.ceylon");
        assertEquals(1, rejected.exit, rejected.err);
        assertTrue(rejected.err.contains("Linked everyPair requires a checked Character iterable or canonical Empty"), rejected.err);
        assertFalse(Files.exists(dir.resolve("refused-iterable")));
        Files.writeString(dir.resolve(root + "/producer/Unsupported.ceylon"), """
                shared class Unsupported() {
                    shared Boolean(Character*) variadic(Boolean(Character*) selecting) => selecting;
                }
                """);
        var unsupported = command("--library", "--source-root", root, "--out", "refused.jar", "--language-runtime",
                runtime.toString(), root + "/producer/Unsupported.ceylon");
        assertEquals(1, unsupported.exit, unsupported.err);
        assertTrue(unsupported.err.contains("Unsupported.ceylon:2:")
                && unsupported.err.contains("admitted fixed binary Boolean predicate"), unsupported.err);
        assertFalse(Files.exists(dir.resolve("refused.jar")));
    }

    @Test void invokesOriginalMapsAcrossIndependentLibraries() throws Exception {
        var root = "singleton-map";
        var producerSource = root + "/producer/Producer.ceylon";
        var consumerSource = root + "/consumer/Consumer.ceylon";
        var application = root + "/run.ceylon";
        var observer = root + "/SingletonMapObserver.java";
        for (var name : List.of(producerSource, consumerSource, application, observer)) {
            var target = dir.resolve(name);
            Files.createDirectories(target.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(input, target);
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated")).resolve("iterable-map.jar");
        copyRuntimeFixture(runtime);
        var producer = dir.resolve("producer.jar");
        var consumer = dir.resolve("consumer.jar");
        for (var artifact : Map.of(producer, producerSource, consumer, consumerSource).entrySet()) {
            String[] arguments = {"--library", "--source-root", root, "--out", artifact.getKey().toString(),
                    "--language-runtime", runtime.toString(), artifact.getValue()};
            var result = artifact.getKey().equals(producer) ? compileFixture(arguments) : command(arguments);
            assertEquals(0, result.exit, result.err);
            assertEquals("", result.err);
        }
        assertEquals(Set.of("producer/Producer.class", "producer/Producer$$closure0.class",
                "producer/Producer$$closure1.class", "producer/LazyInput.class",
                "producer/LazyInput$$closure2.class", "producer/NullableCursor.class"), jarClassDigests(producer).keySet());
        assertEquals(Set.of("consumer/Consumer.class"), jarClassDigests(consumer).keySet());
        var descriptor = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
        var slot = "ceylon/language/Singleton.map(" + descriptor + "Lceylon/language/Callable;)Lceylon/language/Singleton;";
        var defaultSlot = "ceylon/language/Iterable.map(" + descriptor + "Lceylon/language/Callable;)Lceylon/language/Iterable;";
        var call = "ceylon/language/Callable.$call$(Ljava/lang/Object;)Ljava/lang/Object;";
        try (var library = new JarFile(runtime.toFile()); var consumed = new JarFile(consumer.toFile());
                var produced = new JarFile(producer.toFile())) {
            var singleton = library.getInputStream(library.getJarEntry("ceylon/language/Singleton.class")).readAllBytes();
            assertEquals(List.of(call, "ceylon/language/Singleton.<init>(" + descriptor + "Ljava/lang/Object;)V"),
                    methodInstructions(singleton, "map").stream().filter(InvokeInstruction.class::isInstance)
                            .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList());
            assertTrue(ClassFile.of().parse(singleton).methods().stream().anyMatch(method ->
                    method.methodName().equalsString("map") && method.flags().has(java.lang.reflect.AccessFlag.BRIDGE)
                            && method.methodType().equalsString(defaultSlot.substring(defaultSlot.indexOf('(')))));
            var bytes = consumed.getInputStream(consumed.getJarEntry("consumer/Consumer.class")).readAllBytes();
            for (var method : List.of("project", "projectOptional", "projectAliased")) {
                var calls = methodInstructions(bytes, method).stream().filter(InvokeInstruction.class::isInstance)
                        .map(InvokeInstruction.class::cast).toList();
                assertTrue(calls.stream().anyMatch(insn -> insn.opcode() == Opcode.INVOKEVIRTUAL
                        && memberKey(insn).equals(slot)), calls::toString);
                assertTrue(calls.stream().noneMatch(insn -> memberKey(insn).equals(call)), calls::toString);
            }
            assertEquals(Opcode.INVOKEINTERFACE, methodInstructions(bytes, "projectLazy").stream()
                    .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                    .filter(insn -> memberKey(insn).equals(defaultSlot)).findFirst().orElseThrow().opcode());
            assertEquals(List.of(defaultSlot, "ceylon/language/Iterable.iterator()Lceylon/language/Iterator;",
                            "ceylon/language/Iterator.next()Ljava/lang/Object;"),
                    methodInstructions(bytes, "pullLazy").stream().filter(InvokeInstruction.class::isInstance)
                            .map(InvokeInstruction.class::cast).filter(insn -> insn.opcode() == Opcode.INVOKEINTERFACE)
                            .map(CompileCommandTest::memberKey).toList());
            var producerBytes = produced.getInputStream(produced.getJarEntry("producer/LazyInput.class")).readAllBytes();
            assertEquals(List.of(defaultSlot), methodInstructions(producerBytes, "transformed").stream()
                    .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                    .filter(insn -> insn.opcode() == Opcode.INVOKEINTERFACE).map(CompileCommandTest::memberKey).toList());
            var iterable = library.getInputStream(library.getJarEntry("ceylon/language/Iterable.class")).readAllBytes();
            assertTrue(methodInstructions(iterable, "map").stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey)
                    .noneMatch(member -> member.equals(call) || member.contains(".iterator(")));
            var cursor = library.getInputStream(library.getJarEntry("ceylon/language/Mapped$Cursor.class")).readAllBytes();
            assertTrue(methodInstructions(cursor, "next").stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey)
                    .anyMatch(call::equals));
            var declarations = "META-INF/ceylon-fenix/declarations.tsv";
            var shapes = new String(consumed.getInputStream(consumed.getJarEntry(declarations)).readAllBytes(), UTF_8);
            assertTrue(shapes.contains("\tprojectOptional\tprojectOptional\tshared\tSingleton<Integer?>,Integer(Integer?)\tSingleton<Integer>\t"),
                    shapes);
            assertTrue(shapes.contains("\tprojectLazy\tprojectLazy\tshared\tIterable<Integer?,Null>,Integer(Integer?)\tIterable<Integer,Null>\t"),
                    shapes);
        }
        Files.createDirectory(dir.resolve("empty"));
        var cp = String.join(File.pathSeparator, runtime.toString(), producer.toString(), consumer.toString());
        var compiled = command("--out", "app", "--entry", "run", "--language-runtime", runtime.toString(), application);
        assertEquals(0, compiled.exit, compiled.err);
        var classes = dir.resolve("app/classes");
        var appClasses = directoryClassDigests(classes);
        assertTrue(Collections.disjoint(appClasses.keySet(), jarClassDigests(runtime).keySet()));
        assertTrue(Collections.disjoint(appClasses.keySet(), jarClassDigests(producer).keySet()));
        assertTrue(Collections.disjoint(appClasses.keySet(), jarClassDigests(consumer).keySet()));
        var program = "org.eclipse.ceylon.fenix.generated.Program";
        var programBytes = Files.readAllBytes(classes.resolve(program.replace('.', '/') + ".class"));
        verifyPackagedMapCalls(program, programBytes, slot, defaultSlot);
        var appJar = dir.resolve("relocated/app.jar");
        assertBatchExit("", packFixture(appJar.toString(), "app/classes"));
        assertEquals(appClasses, jarClassDigests(appJar));
        assertBatchExit("""
                        1
                        42
                        1
                        2
                        42
                        1
                        42
                        2
                        1
                        1
                        42
                        1
                        true
                        41
                        41
                        1
                        1
                        42
                        2
                        true
                        0
                        1
                        1
                        null element
                        true
                        true
                        42
                        """,
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        runtime + File.pathSeparator + appJar, program)));
        assertBatchExit("", compileObserver(cp, observer));
        assertBatchExit("eager map 41 and null to 42, one invocation, original box and failure\n"
                        + "lazy map 41 and null to 42 and 99, independent cursors and delayed failure\n"
                        + "packaged common map slot preserves result descriptors, owners and dispatch timing\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        String.join(File.pathSeparator, cp, appJar.toString(), "observer"), "SingletonMapObserver",
                        runtime.toString(), producer.toString(), consumer.toString(), appJar.toString())));
        var missingRuntime = command("--out", "unlinked-app", "--entry", "run", "--language-runtime",
                "absent-runtime.jar", application);
        assertEquals(2, missingRuntime.exit, missingRuntime.err);
        assertTrue(missingRuntime.err.contains("absent-runtime.jar"), missingRuntime.err);
        assertFalse(Files.exists(dir.resolve("unlinked-app")));
        var omittedRuntime = command("--out", "unlinked-app", "--entry", "run", application);
        assertEquals(1, omittedRuntime.exit, omittedRuntime.err);
        assertTrue(omittedRuntime.err.contains("run.ceylon:6:"), omittedRuntime.err);
        assertFalse(Files.exists(dir.resolve("unlinked-app")));
        var tampered = dir.resolve("substituted-map.jar");
        try (var trusted = new JarFile(runtime.toFile())) {
            var substitute = trusted.getInputStream(trusted.getJarEntry("ceylon/language/Iterator.class")).readAllBytes();
            rewriteRuntime(runtime, tampered, "ceylon/language/Iterable.class", substitute);
        }
        var substituted = command("--out", "refused-app", "--entry", "run", "--language-runtime",
                tampered.toString(), application);
        assertEquals(2, substituted.exit, substituted.err);
        assertTrue(substituted.err.contains("entry fingerprint mismatch: ceylon/language/Iterable.class"), substituted.err);
        assertFalse(Files.exists(dir.resolve("refused-app")));
        var applicationSource = Files.readString(dir.resolve(application));
        var privateCursor = root + "/PrivateCursor.ceylon";
        Files.writeString(dir.resolve(privateCursor), applicationSource.replace(
                "Singleton<Integer?>(item).iterator()", "{ item }.iterator()"));
        var adaptedCursor = command("--out", "adapted-cursor-app", "--entry", "run", "--language-runtime",
                runtime.toString(), privateCursor);
        assertEquals(0, adaptedCursor.exit, adaptedCursor.err);
        var implicit = root + "/ImplicitMap.ceylon";
        Files.writeString(dir.resolve(implicit), applicationSource.replace("shared Integer?|Finished directNext()", """
                shared Iterable<Integer,Null> mapped(Integer(Integer?) callback) => map<Integer>(callback);
                    shared Integer?|Finished directNext()"""));
        var calls = root + "/MapCalls.ceylon";
        Files.writeString(dir.resolve(calls), """
                void boundIterator(Iterable<Integer?,Null> input, Integer(Integer?) operation) {
                    value open = input.iterator; value cursor = open();
                }
                void boundMap(Iterable<Integer?,Null> input, Integer(Integer?) operation) {
                    value map = input.map<Integer>;
                    value mapped = map((Integer? item) => item else 0);
                }
                void qualifiedMap(Input input, Integer(Integer?) collecting) {
                    value directCursor = input.map<Integer>(collecting).iterator();
                }
                """);
        var rejectedCalls = command("--out", "refused-app", "--entry", "run", "--language-runtime",
                runtime.toString(), implicit, calls);
        assertEquals(1, rejectedCalls.exit, rejectedCalls.err);
        assertTrue(rejectedCalls.err.lines().anyMatch(line -> line.contains("MapCalls.ceylon:2:")
                && line.contains("members require a direct call")), rejectedCalls.err);
        assertTrue(rejectedCalls.err.lines().anyMatch(line -> line.contains("MapCalls.ceylon:5:")
                && line.contains("members require a direct call")), rejectedCalls.err);
        assertEquals(2, rejectedCalls.err.lines().filter(line -> line.contains("error:")).count(), rejectedCalls.err);
        assertFalse(Files.exists(dir.resolve("refused-app")));
        assertEquals(appClasses, jarClassDigests(appJar));
        assertEquals(appClasses, directoryClassDigests(classes));

        var bad = root + "/consumer/Bad.ceylon";
        Files.writeString(dir.resolve(bad), """
                shared class Bad() {
                    shared Singleton<Integer> project(Singleton<Integer?> source, Integer(Integer) collecting)
                            => source.map<Integer>(collecting);
                }
                """);
        var unsupported = root + "/consumer/NonProjected.ceylon";
        Files.writeString(dir.resolve(unsupported), """
                shared class NonProjected() {
                    shared Iterable<Integer,Null> emptyView() => [];
                }
                """);
        var nonProjected = command("--library", "--source-root", root, "--language-runtime", runtime.toString(),
                "--out", "refused.jar", unsupported);
        assertEquals(1, nonProjected.exit, nonProjected.err);
        assertTrue(nonProjected.err.contains("NonProjected.ceylon:2:")
                && nonProjected.err.contains("requires a projected Iterable carrier"), nonProjected.err);
        assertFalse(Files.exists(dir.resolve("refused.jar")));

        var reverse = root + "/consumer/Reverse.ceylon";
        Files.writeString(dir.resolve(reverse), """
                shared class Reverse() {
                    shared Integer(Integer?) invalid(Integer(Integer) collecting) {
                        Integer(Integer?) saved = collecting;
                        return saved;
                    }
                    shared Iterable<Integer,Null> narrow(Iterable<Integer?,Null> source) => source;
                }
                """);
        var wrongView = command("--library", "--source-root", root, "--language-runtime", runtime.toString(),
                "--out", "refused.jar", bad, reverse);
        assertEquals(1, wrongView.exit, wrongView.err);
        for (String location : List.of("Bad.ceylon:3:", "Reverse.ceylon:3:")) {
            assertTrue(wrongView.err.lines().anyMatch(line -> line.contains(location) && line.contains("assignable")),
                    wrongView.err);
        }
        assertTrue(wrongView.err.contains("Reverse.ceylon:6:"), wrongView.err);
        assertFalse(Files.exists(dir.resolve("refused.jar")));
        var legacySource = root + "/consumer/LegacyProbe.ceylon";
        Files.writeString(dir.resolve(legacySource), """
                shared class LegacyProbe() {
                    shared Singleton<Integer> project(Singleton<Integer> source, Integer(Integer) collecting)
                            => source.map<Integer>(collecting);
                }
                """);
        var invalid = dir.resolve("missing-singleton.jar");
        rewriteRuntime(runtime, invalid, "ceylon/language/Singleton.class", null);
        var missing = command("--library", "--source-root", root, "--language-runtime", invalid.toString(),
                "--out", "refused.jar", legacySource);
        assertEquals(2, missing.exit, missing.err);
        assertTrue(missing.err.contains("missing entries [ceylon/language/Singleton.class]"), missing.err);
        assertFalse(Files.exists(dir.resolve("refused.jar")));
        verifyPackagedListPrefix(root, application, producer, consumer, runtime, slot, defaultSlot);
    }

    @Test void upstreamMapUsesTheOriginalDefaultForSourceReceivers() throws Exception {
        var sourceOnly = "sourceOnly.ceylon";
        try (var source = getClass().getResourceAsStream("/programs/language-slice/singleton-map/" + sourceOnly)) {
            Files.copy(Objects.requireNonNull(source), dir.resolve(sourceOnly));
        }
        var runtime = upstreamLanguageJar();
        var bootstrap = runtime.getParent();
        var program = "org.eclipse.ceylon.fenix.generated.Program";
        var defaultSlot = "ceylon/language/Iterable.map(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;"
                + "Lceylon/language/Callable;)Lceylon/language/Iterable;";
        var isolated = launchWithCache("--out", "source-only", "--entry", "run",
                "--language-runtime", runtime.toString(),
                "--java-dependency", bootstrap.resolve("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar").toString(),
                "--java-dependency", bootstrap.resolve("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar").toString(),
                sourceOnly);
        assertEquals(0, isolated.exit, isolated.err);
        var isolatedClasses = dir.resolve("source-only/classes");
        var isolatedBytes = Files.readAllBytes(isolatedClasses.resolve(program.replace('.', '/') + ".class"));
        var project = ClassFile.of().parse(isolatedBytes).methods().stream().filter(method -> method.methodType()
                .equalsString("(Lceylon/language/Iterable;Lceylon/language/Callable;)Lceylon/language/Iterable;"))
                .findFirst().orElseThrow();
        assertEquals(List.of(defaultSlot), project.code().orElseThrow().elementStream()
                .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                .filter(instruction -> instruction.opcode() == Opcode.INVOKEINTERFACE)
                .map(CompileCommandTest::memberKey).toList());
        var projectSite = program.replace('.', '/') + "." + project.methodName().stringValue()
                + project.methodType().stringValue();
        assertEquals(1, invocations(isolatedBytes).stream().map(CompileCommandTest::memberKey).filter(projectSite::equals).count());
        assertFalse(Files.exists(isolatedClasses.resolve("ceylon/language/Iterable$impl.class")));
        assertBatchExit("0\n0\nnull element\n99\n1\ntrue\n1\n8\n", process("java", List.of(
                "--limit-modules", "java.base", "-Xverify:all", "-Xlog:class+load=info:file=upstream-map-owners.log",
                "-cp", upstreamRuntimeClassPath() + File.pathSeparator + isolatedClasses, program)));
        var owners = Files.readString(dir.resolve("upstream-map-owners.log"));
        var implementation = "ceylon.language.Iterable$impl source: " + runtime.toUri().toURL();
        assertTrue(owners.lines().anyMatch(line -> line.contains(implementation)), implementation);
    }

    @Test void upstreamMapKeepsPublicAndPrivateStreamBoundaries() throws Exception {
        var privateBoundary = "privateBoundary.ceylon";
        try (var source = getClass().getResourceAsStream("/programs/language-slice/singleton-map/" + privateBoundary)) {
            Files.copy(Objects.requireNonNull(source), dir.resolve(privateBoundary));
        }
        var runtime = upstreamLanguageJar();
        var bootstrap = runtime.getParent();
        var program = "org.eclipse.ceylon.fenix.generated.Program";
        var adapted = compileFixture("--out", "private-boundary", "--entry", "run",
                "--language-runtime", runtime.toString(),
                "--java-dependency", bootstrap.resolve("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar").toString(),
                "--java-dependency", bootstrap.resolve("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar").toString(),
                privateBoundary);
        assertEquals(0, adapted.exit, adapted.err);
        assertBatchExit("""
                        2
                        false
                        -1
                        8
                        1
                        0
                        8
                        0
                        8
                        0
                        8
                        0
                        8
                        0
                        8
                        0
                        0
                        null element
                        99
                        8
                        true
                        2
                        null element
                        99
                        8
                        4
                        """, process("java", List.of(
                "--limit-modules", "java.base", "-Xverify:all", "-cp",
                upstreamRuntimeClassPath() + File.pathSeparator + dir.resolve("private-boundary/classes"), program)));
    }

    @Test void upstreamFoldReturnsANullableCursorToPrivateCode() throws Exception {
        Files.writeString(dir.resolve("test.ceylon"), """
                class Cursor() satisfies Iterator<Integer?> {
                    variable Integer position = 0;
                    shared actual Integer?|Finished next() {
                        print("pull");
                        position++;
                        if (position == 1) { return null; }
                        if (position == 2) { return 8; }
                        return finished;
                    }
                }
                class NullableValues() satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() { print("open"); return Cursor(); }
                    shared actual Integer size => 71;
                    shared actual Integer? first { print("first override"); return 91; }
                    shared actual Integer? last { print("last override"); return 81; }
                }
                class Refined() extends NullableValues() {
                    shared actual Result fold<Result>(Result initial, Result accumulating(Result partial, Integer? item)) {
                        print("fold override");
                        return initial;
                    }
                }
                Integer accumulate(Iterable<Integer?,Null> values, Integer(Integer,Integer?) combine)
                        => values.fold<Integer>(0, combine);
                Integer relay(Iterable<Integer?,Null> values, Integer(Integer,Integer?) combine)
                        => accumulate(values, combine);
                Iterable<Integer?,Null> throughPublic(Iterable<Integer?,Null> values, Integer(Integer,Integer?) combine)
                        => values;
                class Keep(shared {Integer?*} items) {}
                interface Reader {
                    shared default Integer read(Iterable<Integer?,Null> incoming, Integer offset = 0)
                            => incoming.size + offset;
                }
                class ActualReader() satisfies Reader {}
                void inspect(Iterable<Integer?,Null> values, Integer(Integer,Integer?) combine) {
                    values.each((Integer? item) { print(item else -1); });
                    value projected = { for (item in values) if (exists item) "seen" };
                    for (item in projected) { print(item); }
                    for (item in Keep(values).items) { print(item else -1); }
                    value size = (Iterable<Integer?,Null> incoming) => incoming.size;
                    print(size(values));
                    value keep = () => values;
                    for (item in keep()) { print(item else -1); }
                    print(ActualReader().read(values));
                }
                Integer readLast({Integer?*} values) => values.last else -2;
                Iterator<Integer?> examine(Iterable<Integer?,Null> values, Integer(Integer,Integer?) combine) {
                    print(relay(values, combine));
                    print(values.size);
                    print(values.first else -1);
                    print(readLast(values));
                    return values.iterator();
                }
                shared void run() {
                    value cursor = examine(NullableValues(), (Integer sum, Integer? item) {
                        print(item else -1);
                        return sum + (item else 0);
                    });
                    print("returned");
                    if (!is Finished first = cursor.next()) { print(first else -1); }
                    if (!is Finished second = cursor.next()) { print(second else -1); }
                    if (is Finished end = cursor.next()) { print(end === finished); }
                    value retainedRelay = relay;
                    print(retainedRelay(Refined(), (Integer sum, Integer? item) => sum + (item else 0)));
                    value returned = throughPublic(Refined(), (Integer sum, Integer? item) => sum);
                    print(returned.fold<Integer>(71, (Integer sum, Integer? item) => sum));
                    inspect({null, 7}, (Integer sum, Integer? item) => sum);
                }
                """);
        var runtime = upstreamLanguageJar();
        var bootstrap = runtime.getParent();
        var compiled = launchWithCache("--out", "fold-boundary", "--entry", "run", "--language-runtime", runtime.toString(),
                "--java-dependency", bootstrap.resolve("org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar").toString(),
                "--java-dependency", bootstrap.resolve("org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar").toString(), "test.ceylon");
        assertEquals(0, compiled.exit(), compiled.err());
        var classes = dir.resolve("fold-boundary/classes");
        assertBatchExit("open\npull\n-1\npull\n8\npull\n8\n71\nfirst override\n91\nlast override\n81\n"
                        + "open\nreturned\npull\n-1\npull\n8\npull\ntrue\nfold override\n0\nfold override\n71\n"
                        + "-1\n7\nseen\n-1\n7\n2\n-1\n7\n2\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        upstreamRuntimeClassPath() + File.pathSeparator + classes, UPSTREAM_PROGRAM.replace('/', '.'))));
        var methods = ClassFile.of().parse(Files.readAllBytes(classes.resolve(UPSTREAM_PROGRAM + ".class"))).methods();
        var integerSignature = "(Lceylon/language/Iterable;Lceylon/language/Callable;)J";
        var checkedHelpers = methods.stream().filter(method -> method.methodType().equalsString(integerSignature)).toList();
        assertEquals(2, checkedHelpers.size());
        var calls = methods.stream().filter(method -> method.methodType().stringValue()
                .startsWith("(Lceylon/language/Iterable;Lceylon/language/Callable;)L"))
                .flatMap(method -> method.code().orElseThrow().elementStream()).filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).filter(call -> call.opcode() == Opcode.INVOKEINTERFACE)
                .map(CompileCommandTest::memberKey).toList();
        assertEquals(List.of("ceylon/language/Iterable.getSize()J", "ceylon/language/Iterable.getFirst()Ljava/lang/Object;",
                "ceylon/language/Iterable.iterator()Lceylon/language/Iterator;"), calls);
        var integerCalls = checkedHelpers.stream().flatMap(method -> method.code().orElseThrow().elementStream())
                .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                .filter(call -> call.opcode() == Opcode.INVOKEINTERFACE && call.owner().asInternalName().equals("ceylon/language/Iterable"))
                .map(CompileCommandTest::memberKey).toList();
        assertEquals(List.of("ceylon/language/Iterable.fold(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;"
                + "Ljava/lang/Object;Lceylon/language/Callable;)Ljava/lang/Object;"), integerCalls);
    }

    @Test void checkedPipelinePreservesNestedAndDirectCallbackTraces() throws Exception {
        var root = "singleton-map";
        Files.createDirectory(dir.resolve(root));
        Files.createDirectory(dir.resolve("empty"));
        var cp = upstreamRuntimeClassPath();
        var pipeline = root + "/Pipeline.ceylon";
        var pipelineObserver = root + "/PipelineObserver.java";
        for (var name : List.of(pipeline, pipelineObserver)) {
            try (var input = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(input, dir.resolve(name));
            }
        }
        var generatedPipeline = root + "/CheckedPipeline.java";
        org.eclipse.ceylon.fenix.jvm.CheckedPipelineFixture.emit(dir.resolve(pipeline), dir.resolve(generatedPipeline));
        assertCheckedIterableObserverCompiled(compileObserver(cp, generatedPipeline, pipelineObserver));
        assertBatchExit("cursors ready\nfirst 20\nsecond 21\n42\nsecond 20\n40\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        cp + File.pathSeparator + "observer", "ceylon.language.PipelineObserver", upstreamLanguageJar().toString())));
    }

    @Test void checkedOriginalMapBodyRunsBesideUpstreamRefinements() throws Exception {
        var observer = "OriginalMapObserver.java";
        try (var source = getClass().getResourceAsStream("/programs/language-slice/singleton-map/" + observer)) {
            Files.copy(Objects.requireNonNull(source), dir.resolve(observer));
        }
        Files.createDirectory(dir.resolve("empty"));
        var generated = "CheckedOriginalMap.java";
        org.eclipse.ceylon.fenix.jvm.CheckedPipelineFixture.emitOriginalMap(dir.resolve(generated));
        var cp = upstreamRuntimeClassPath();
        assertCheckedIterableObserverCompiled(compileObserver(cp, generated, observer));
        assertBatchExit("checked original Iterable.map and upstream Singleton and Empty refinements\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        cp + File.pathSeparator + "observer", "ceylon.language.OriginalMapObserver", upstreamLanguageJar().toString())));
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
            Path predecessor, String slot, String defaultSlot) throws Exception {
        var source = root + "/combined.ceylon";
        var observer = root + "/TextListObserver.java";
        var registeredObserver = root + "/RegisteredLanguageObserver.java";
        var modelObserver = root + "/RegisteredModelObserver.java";
        var oracle = root + "/combined.out";
        for (var name : List.of(source, observer, registeredObserver, modelObserver, oracle)) {
            try (var fixture = getClass().getResourceAsStream("/programs/language-slice/" + name)) {
                Files.copy(fixture, dir.resolve(name));
            }
        }
        var inputRuntime = dir.resolve("combined-input.jar");
        copyRuntimeFixture(inputRuntime);
        var compiled = launchWithCache("--out", "combined", "--entry", "combined", "--language-runtime",
                inputRuntime.toString(), mapSource, source);
        assertEquals(0, compiled.exit, compiled.err);
        var runtime = Files.move(inputRuntime, dir.resolve("relocated/module-descriptors.jar"));
        var explodedInput = expandRuntime(runtime, dir.resolve("expanded-input"));
        var expandedParent = Files.createDirectory(dir.resolve("relocated directory"));
        var expanded = Files.move(explodedInput, expandedParent.resolve("runtime classes"));
        var classes = dir.resolve("combined/classes");
        var appClasses = directoryClassDigests(classes);
        for (var dependency : List.of(runtime, producer, consumer))
            assertTrue(Collections.disjoint(appClasses.keySet(), jarClassDigests(dependency).keySet()));
        var program = "org.eclipse.ceylon.fenix.generated.Program";
        var programBytes = Files.readAllBytes(classes.resolve(program.replace('.', '/') + ".class"));
        var calls = verifyPackagedMapCalls(program, programBytes, slot, defaultSlot);
        assertEquals(6, Collections.frequency(calls, "ceylon/language/String.startsWith(Lceylon/language/List;)Z"));
        assertEquals(3, Collections.frequency(calls, "ceylon/language/String.contains(Ljava/lang/Object;)Z"));
        assertEquals(3, Collections.frequency(calls, "ceylon/language/String.equals(Ljava/lang/Object;)Z"));
        assertEquals(1, Collections.frequency(calls, "ceylon/language/String.pad(J)Ljava/lang/String;"));
        assertEquals(1, Collections.frequency(calls, "ceylon/language/String.pad(JI)Ljava/lang/String;"));
        try (var jar = new JarFile(runtime.toFile())) {
            verifyLanguageDescriptors(jar);
            verifyRuntimeLicenses(jar);
            verifyTypeLiteralDispatch(jar);
            verifyGeneratedMapContracts(jar);
            var text = jar.getInputStream(jar.getJarEntry("ceylon/language/String.class")).readAllBytes();
            var startsWith = methodInstructions(text, "startsWith").stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
            assertTrue(startsWith.contains("java/lang/String.startsWith(Ljava/lang/String;)Z"), startsWith::toString);
            assertTrue(startsWith.contains("ceylon/language/List$impl.startsWith(Lceylon/language/List;)Z"), startsWith::toString);
            var companion = jar.getInputStream(jar.getJarEntry("ceylon/language/List$impl.class")).readAllBytes();
            var fallback = methodInstructions(companion, "startsWith").stream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
            assertEquals(List.of("ceylon/language/List.getSize()J", "ceylon/language/List.shorterThan(J)Z"),
                    fallback.subList(0, 2));
            assertEquals("ceylon/language/everyPair_.everyPair(Lceylon/language/Iterable;Lceylon/language/Iterable;Lceylon/language/Callable;)Z",
                    fallback.getLast());
            var predicate = jar.getInputStream(jar.getJarEntry("ceylon/language/List$impl$PrefixPredicate.class")).readAllBytes();
            assertTrue(ClassFile.of().parse(predicate).methods().stream().anyMatch(method -> method.methodName().equalsString("$call$")
                    && method.flags().has(java.lang.reflect.AccessFlag.BRIDGE)
                    && method.methodType().equalsString("(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")));
        }

        var packaged = dir.resolve("relocated/combined.jar");
        assertBatchExit("", packFixture(packaged.toString(), "combined/classes"));
        assertEquals(appClasses, jarClassDigests(packaged));
        var expected = Files.readString(dir.resolve(oracle)).replace("\r\n", "\n");
        assertBatchExit(expected, process("java",
                List.of("--limit-modules", "java.base", "-Xverify:all", "-cp", runtime + File.pathSeparator + packaged, program)));
        assertBatchExit(expected, registeredLaunch(packaged, runtime.toString()));
        assertBatchExit(expected, registeredLaunch(packaged, expanded.toString()));
        verifyRegisteredTypeMetamodel(root, runtime, expanded);
        var decoy = "META-INF/ceylon-fenix/absent-resource.txt";
        for (var location : List.of(runtime.getParent(), expandedParent, dir.resolve("observer"))) {
            var decoyPath = location.resolve(decoy);
            Files.createDirectories(decoyPath.getParent());
            Files.writeString(decoyPath, "unowned decoy");
        }
        var cp = String.join(File.pathSeparator, runtime.toString(), producer.toString(), consumer.toString());
        assertBatchExit("", compileObserver(String.join(File.pathSeparator, cp, packaged.toString(), "observer"),
                observer, registeredObserver, modelObserver));
        var modelApplication = dir.resolve("relocated/combined-model-observer.jar");
        Files.copy(packaged, modelApplication);
        assertBatchExit("", fixtureTool("jar", List.of("--update", "--file", modelApplication.toString(),
                "-C", dir.resolve("observer").toString(), "RegisteredModelObserver.class")));
        var snapshots = dir.resolve("snapshot inputs");
        assertBatchExit("eager map 41 and null to 42, one invocation, original box and failure\n"
                        + "lazy map 41 and null to 42 and 99, independent cursors and delayed failure\n"
                        + "packaged common map slot preserves result descriptors, owners and dispatch timing\n"
                        + "native text and original List prefix retain boxed owners, size guard and pair order\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        String.join(File.pathSeparator, modelApplication.toString(), "observer"),
                        "RegisteredLanguageObserver", runtime.toString(), producer.toString(), consumer.toString(), modelApplication.toString(),
                        expanded.toString(), snapshots.toString())));
        assertRegistrationRefused(registeredLaunch(packaged, snapshots.resolve("extra").toString()),
                "Unexpected language runtime entry: META-INF/unrelated");

        for (var input : List.of(dir.resolve("absent-combined.jar"), predecessor)) {
            var missing = input.equals(predecessor) ? 1 : 2;
            var rejected = command("--out", "refused-combined", "--entry", "combined", "--language-runtime",
                    input.toString(), mapSource, source);
            assertEquals(missing, rejected.exit, rejected.err);
            assertFalse(Files.exists(dir.resolve("refused-combined")));
        }
        var corrupt = dir.resolve("substituted-prefix.jar");
        rewriteRuntime(runtime, corrupt, "ceylon/language/String.class", new byte[]{0});
        var substituted = command("--out", "refused-combined", "--entry", "combined", "--language-runtime",
                corrupt.toString(), mapSource, source);
        assertEquals(2, substituted.exit, substituted.err);
        assertTrue(substituted.err.contains("entry fingerprint mismatch: ceylon/language/String.class"), substituted.err);
        assertFalse(Files.exists(dir.resolve("refused-combined")));
        verifyRegistrationRefusals(packaged, runtime, predecessor, producer, corrupt);
        var corruptDescriptor = dir.resolve("substituted-descriptor.jar");
        var descriptorPath = "META-INF/ceylon-fenix/language-descriptors.properties";
        rewriteRuntime(runtime, corruptDescriptor, descriptorPath, new byte[]{0});
        var rejectedDescriptor = command("--out", "refused-combined", "--entry", "combined", "--language-runtime",
                corruptDescriptor.toString(), mapSource, source);
        assertEquals(2, rejectedDescriptor.exit, rejectedDescriptor.err);
        assertTrue(rejectedDescriptor.err.contains("entry fingerprint mismatch: " + descriptorPath), rejectedDescriptor.err);
        assertFalse(Files.exists(dir.resolve("refused-combined")));
        var corruptHolder = dir.resolve("substituted-module-holder.jar");
        var holderPath = "ceylon/language/$module_.class";
        rewriteRuntime(runtime, corruptHolder, holderPath, new byte[]{0});
        var rejectedHolder = command("--out", "refused-combined", "--entry", "combined", "--language-runtime",
                corruptHolder.toString(), mapSource, source);
        assertEquals(2, rejectedHolder.exit, rejectedHolder.err);
        assertTrue(rejectedHolder.err.contains("entry fingerprint mismatch: " + holderPath), rejectedHolder.err);
        assertFalse(Files.exists(dir.resolve("refused-combined")));
        assertRegistrationRefused(registeredLaunch(packaged, corruptHolder.toString()), "entry fingerprint mismatch: " + holderPath);
        var entryRecord = "META-INF/ceylon-fenix/checked-entry-tuple-metamodel.tsv";
        var integerRecord = "META-INF/ceylon-fenix/mixed-complete-integer.tsv";
        var missingRecord = dir.resolve("missing-entry-binding.jar");
        var changedRecord = dir.resolve("changed-integer-binding.jar");
        rewriteRuntime(runtime, missingRecord, entryRecord, null);
        rewriteRuntime(runtime, changedRecord, integerRecord, new byte[]{0});
        for (var alteration : Map.of(missingRecord, "missing entries",
                                      changedRecord, "entry fingerprint mismatch: " + integerRecord).entrySet()) {
            var rejected = command("--out", "refused-combined", "--entry", "combined", "--language-runtime",
                    alteration.getKey().toString(), mapSource, source);
            assertEquals(2, rejected.exit, rejected.err);
            assertTrue(rejected.err.contains(alteration.getValue()), rejected.err);
            assertFalse(Files.exists(dir.resolve("refused-combined")));
        }
        assertRegistrationRefused(registeredLaunch(packaged, missingRecord.toString()), "Missing language runtime entries");
        assertRegistrationRefused(registeredLaunch(packaged, changedRecord.toString()), "entry fingerprint mismatch: " + integerRecord);
        var mapRecord = "META-INF/ceylon-fenix/checked-map-bindings.tsv";
        var brokenMap = dir.resolve("altered-Map-binding.jar");
        rewriteRuntime(runtime, brokenMap, mapRecord, new byte[]{0});
        var alteredMap = command("--out", "refused-combined", "--entry", "combined", "--language-runtime",
                brokenMap.toString(), mapSource, source);
        assertEquals(2, alteredMap.exit, alteredMap.err);
        assertTrue(alteredMap.err.contains("entry fingerprint mismatch: " + mapRecord), alteredMap.err);
        assertFalse(Files.exists(dir.resolve("refused-combined")));
        var bad = root + "/unsupported-prefix.ceylon";
        Files.writeString(dir.resolve(bad), "shared void run() { print(\"a\".startsWith(['x','y'])); }");
        var unsupported = command("--out", "refused-combined", "--entry", "run", "--language-runtime",
                runtime.toString(), bad);
        assertEquals(1, unsupported.exit, unsupported.err);
        assertTrue(unsupported.err.contains("unsupported-prefix.ceylon:1:")
                && unsupported.err.contains("checked List<Anything> slot"), unsupported.err);
        assertFalse(Files.exists(dir.resolve("refused-combined")));
        assertEquals(appClasses, jarClassDigests(packaged));
        assertEquals(appClasses, directoryClassDigests(classes));
    }

    private static void verifyTypeLiteralDispatch(JarFile jar) throws Exception {
        var nativeOwner = "ceylon/language/meta/typeLiteral_.class";
        var nativeMethod = methodCalls(jarBytes(jar, nativeOwner), "typeLiteral",
                "(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;)Lceylon/language/meta/model/Type;");
        assertEquals(List.of("org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel.getAppliedMetamodel"
                + "(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;)Lceylon/language/meta/model/Type;"),
                nativeMethod.stream().map(CompileCommandTest::memberKey).toList());
        assertEquals(Opcode.INVOKESTATIC, nativeMethod.getFirst().opcode());
    }

    private static void verifyGeneratedMapContracts(JarFile jar) throws Exception {
        var searchableFace = ClassFile.of().parse(jarBytes(jar, "ceylon/language/SearchableList.class"));
        assertEquals(List.of("ceylon/language/List"),
                searchableFace.interfaces().stream().map(item -> item.asInternalName()).toList());
        var summary = ClassFile.of().parse(jarBytes(jar, "ceylon/language/Summary.class"));
        assertTrue(summary.methods().stream().filter(method -> method.methodName().equalsString("hash"))
                .flatMap(method -> method.code().orElseThrow().elementStream())
                .anyMatch(element -> element instanceof Instruction instruction && instruction.opcode() == Opcode.LREM));
        assertNotNull(jar.getJarEntry("ceylon/language/Set.class"));
        assertNull(jar.getJarEntry("ceylon/language/emptySet_.class"));
        var map = ClassFile.of().parse(jarBytes(jar, "ceylon/language/Map.class"));
        var bridge = map.methods().stream().filter(method -> method.methodName().equalsString("getKeys")
                && method.methodType().equalsString("()Lceylon/language/Category;")).findFirst().orElseThrow();
        assertTrue(bridge.flags().has(java.lang.reflect.AccessFlag.BRIDGE));
        assertTrue(bridge.code().orElseThrow().elementStream().anyMatch(element -> element instanceof InvokeInstruction call
                && call.opcode() == Opcode.INVOKEINTERFACE && memberKey(call).equals("ceylon/language/Map.getKeys()Lceylon/language/Set;")));
        var dispatchOwner = "org/eclipse/ceylon/compiler/java/runtime/metamodel/ConstructorDispatch";
        var dispatch = ClassFile.of().parse(jarBytes(jar, dispatchOwner + ".class"));
        var unary = "(Ljava/lang/Object;)Ljava/lang/Object;";
        var call = dispatch.methods().stream().filter(method -> method.methodName().equalsString("$call$")
                && method.methodType().equalsString(unary)).findFirst().orElseThrow();
        assertTrue(call.code().orElseThrow().elementStream().anyMatch(element -> element instanceof InvokeInstruction invocation
                && invocation.opcode() == Opcode.INVOKEVIRTUAL
                && memberKey(invocation).equals("java/lang/invoke/MethodHandle.invokeExact" + unary)));
    }

    private void verifyRegisteredTypeMetamodel(String root, Path runtime, Path expanded) throws Exception {
        var source = root + "/type-metamodel.ceylon";
        var observer = root + "/TypeMetamodelObserver.java";
        var actuals = root + "/TypeMetamodelActuals.java";
        var entryActuals = root + "/EntryTupleActuals.java";
        var entryProducer = root + "/producer/MetaInputs.ceylon";
        var mixedActuals = root + "/RegisteredMixedActuals.java";
        var integerProducer = "producer/CompleteIntegerCalls.ceylon";
        var finiteProducer = "producer/Finite.ceylon";
        var mapProducer = root + "/producer/MapIdentity.ceylon";
        var mapConsumer = root + "/consumer/Lookup.ceylon";
        var mapActuals = root + "/InternalMapActuals.java";
        var summaryConsumer = root + "/consumer/SummaryCalls.ceylon";
        var summaryActuals = root + "/SummaryActuals.java";
        var keysConsumer = root + "/consumer/KeyViewCalls.ceylon";
        var optionalIdentity = root + "/consumer/OptionalIntegerId.ceylon";
        var keysActuals = root + "/KeyViewsActuals.java";
        var containerConsumer = root + "/consumer/DeclarationCalls.ceylon";
        var containerActuals = root + "/DeclarationContainerActuals.java";
        var typeParameterConsumer = root + "/consumer/TypeArgumentCalls.ceylon";
        var typeParameterActuals = root + "/TypeArgumentActuals.java";
        var itemsConsumer = root + "/consumer/MapItemsCalls.ceylon";
        var itemsActuals = root + "/MapItemsActuals.java";
        var appliedConsumer = root + "/consumer/AppliedInterfaceCalls.ceylon";
        var appliedActuals = root + "/AppliedInterfaceActuals.java";
        var classConsumer = root + "/consumer/AppliedClassCalls.ceylon";
        var classActuals = root + "/AppliedClassActuals.java";
        var loopConsumer = root + "/consumer/LoopCalls.ceylon";
        var loopActuals = root + "/IterableLoopActuals.java";
        var openConsumer = root + "/consumer/OpenNominalCalls.ceylon";
        var openActuals = root + "/OpenNominalActuals.java";
        var cardinalityConsumer = root + "/consumer/CardinalityCalls.ceylon";
        var cardinalityActuals = root + "/IterableCardinalityActuals.java";
        var ordinaryCardinality = root + "/ordinary-cardinality.ceylon";
        var throwableConsumer = root + "/consumer/ThrowableCalls.ceylon";
        var throwableActuals = root + "/NativeThrowableActuals.java";
        var ordinaryThrowables = root + "/ordinary-throwables.ceylon";
        var predicateConsumer = root + "/consumer/PredicateCalls.ceylon";
        var predicateActuals = root + "/IterablePredicateActuals.java";
        var ordinaryPredicates = root + "/ordinary-predicates.ceylon";
        var viewConsumer = root + "/consumer/ViewCalls.ceylon";
        var viewActuals = root + "/IterableViewActuals.java";
        var ordinaryViews = root + "/ordinary-views.ceylon";
        var nestedConsumer = root + "/consumer/NestedCalls.ceylon";
        var nestedActuals = root + "/NestedIterableActuals.java";
        var ordinaryNested = root + "/ordinary-nested.ceylon";
        var accumulatorConsumer = root + "/consumer/AccumulatorCalls.ceylon";
        var accumulatorActuals = root + "/AccumulatorActuals.java";
        var ordinaryAccumulators = root + "/ordinary-accumulators.ceylon";
        var tableConsumer = root + "/consumer/TableCalls.ceylon";
        var tableActuals = root + "/IterableTableActuals.java";
        var ordinaryTables = root + "/ordinary-tables.ceylon";
        var materializationConsumer = root + "/consumer/MaterializationCalls.ceylon";
        var materializationActuals = root + "/MaterializationActuals.java";
        var ordinaryMaterialization = root + "/ordinary-materialization.ceylon";
        var rangeConsumer = root + "/consumer/IndexRangeCalls.ceylon";
        var rangeActuals = root + "/IndexRangeActuals.java";
        var ordinaryRanges = root + "/ordinary-index-ranges.ceylon";
        var argumentProvider = root + "/producer/FixedCallableProvider.ceylon";
        var argumentConsumer = root + "/consumer/ArgumentSequenceCalls.ceylon";
        var argumentActuals = root + "/ArgumentSequenceActuals.java";
        var ordinaryArguments = root + "/ordinary-argument-sequences.ceylon";
        var variadicProvider = root + "/producer/VariadicCallableProvider.ceylon";
        var variadicConsumer = root + "/consumer/VariadicArgumentCalls.ceylon";
        var variadicActuals = root + "/VariadicSequenceActuals.java";
        var ordinaryVariadic = root + "/ordinary-variadic-sequences.ceylon";
        Files.createDirectories(dir.resolve(root + "/producer"));
        Files.createDirectories(dir.resolve("producer"));
        for (var name : List.of(source, observer, actuals, entryActuals, mixedActuals, entryProducer, integerProducer,
                mapProducer, mapConsumer, mapActuals, finiteProducer, summaryConsumer, summaryActuals, keysConsumer, optionalIdentity,
                keysActuals, containerConsumer, containerActuals, typeParameterConsumer, typeParameterActuals,
                itemsConsumer, itemsActuals, appliedConsumer, appliedActuals, classConsumer, classActuals, loopConsumer, loopActuals,
                openConsumer, openActuals, cardinalityConsumer, cardinalityActuals, ordinaryCardinality,
                throwableConsumer, throwableActuals, ordinaryThrowables, predicateConsumer, predicateActuals, ordinaryPredicates,
                viewConsumer, viewActuals, ordinaryViews, nestedConsumer, nestedActuals, ordinaryNested,
                accumulatorConsumer, accumulatorActuals, ordinaryAccumulators, tableConsumer, tableActuals, ordinaryTables,
                materializationConsumer, materializationActuals, ordinaryMaterialization, rangeConsumer, rangeActuals, ordinaryRanges,
                argumentProvider, argumentConsumer, argumentActuals, ordinaryArguments,
                variadicProvider, variadicConsumer, variadicActuals, ordinaryVariadic)) {
            try (var fixture = Objects.requireNonNull(getClass().getResourceAsStream("/programs/language-slice/" + name))) {
                Files.copy(fixture, dir.resolve(name));
            }
        }
        var checked = command("--out", "type-metamodel", "--entry", "run", "--language-runtime", runtime.toString(),
                source, ordinaryCardinality, ordinaryThrowables, ordinaryPredicates, ordinaryViews, ordinaryNested, ordinaryAccumulators,
                ordinaryTables, ordinaryMaterialization, ordinaryRanges, ordinaryArguments, ordinaryVariadic);
        assertEquals(0, checked.exit, checked.err);
        var application = dir.resolve("type-metamodel/classes");
        var program = "org/eclipse/ceylon/fenix/generated/Program.class";
        assertTrue(Collections.disjoint(directoryClassDigests(application).keySet(), jarClassDigests(runtime).keySet()));
        var callerMethods = ClassFile.of().parse(Files.readAllBytes(application.resolve(program))).methods();
        var nestedEntrypoint = callerMethods.stream().filter(method -> method.code().stream().flatMap(code -> code.elementStream())
                .anyMatch(element -> element instanceof InvokeInstruction invoke
                        && invoke.name().equalsString("$product$nestedChecked$"))).findFirst().orElseThrow();
        var collectingEntrypoint = callerMethods.stream().filter(method -> method.code().stream().flatMap(code -> code.elementStream())
                .filter(element -> element instanceof InvokeInstruction invoke
                        && invoke.name().equalsString("$flatMap$nestedChecked$")).count() == 5).findFirst().orElseThrow();
        var repairedCalls = collectingEntrypoint.code().orElseThrow().elementStream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
        assertEquals(2, repairedCalls.stream().filter(slot -> slot.startsWith("ceylon/language/Iterable.$chain$nestedChecked$(")).count());
        var accumulatorMethods = callerMethods.stream().filter(method -> method.code().stream().flatMap(code -> code.elementStream())
                .anyMatch(element -> element instanceof InvokeInstruction invoke
                        && invoke.name().stringValue().endsWith("$accumulatorChecked$"))).toList();
        var accumulatorCalls = accumulatorMethods.stream().flatMap(method -> method.code().orElseThrow().elementStream())
                .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
        assertAccumulatorCalls(accumulatorCalls, 5, 4, 3);
        var tableMethods = callerMethods.stream().filter(method -> method.code().stream().flatMap(code -> code.elementStream())
                .anyMatch(element -> element instanceof InvokeInstruction invoke
                        && invoke.name().stringValue().endsWith("$tableChecked$"))).toList();
        assertTableCalls(tableMethods.stream().flatMap(method -> method.code().orElseThrow().elementStream())
                .filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList(), 3, 1);
        var calls = callerMethods.stream().filter(method -> method != nestedEntrypoint && method != collectingEntrypoint
                        && !accumulatorMethods.contains(method) && !tableMethods.contains(method))
                .flatMap(method -> method.code().stream())
                .flatMap(code -> code.elementStream()).toList();
        var nestedCalls = nestedEntrypoint.code().orElseThrow().elementStream().filter(InvokeInstruction.class::isInstance)
                .map(InvokeInstruction.class::cast).map(CompileCommandTest::memberKey).toList();
        for (var name : List.of("chain", "product", "flatMap", "cycled"))
            assertEquals(name.equals("chain") || name.equals("product") ? 4 : 3,
                    nestedCalls.stream().filter(slot -> slot.startsWith("ceylon/language/Iterable.$" + name + "$nestedChecked$(")).count());
        assertTrue(nestedCalls.stream().anyMatch(slot -> slot.startsWith("ceylon/language/expand_.expand(")));
        // The public finite predicate fixture also reifies its listing as nonempty.
        assertEquals(25, calls.stream().filter(FieldInstruction.class::isInstance).map(FieldInstruction.class::cast)
                .filter(field -> field.opcode() == Opcode.GETSTATIC && field.name().equalsString("NothingType")).count());
        var staticCalls = calls.stream().filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                .filter(call -> call.opcode() == Opcode.INVOKESTATIC).map(CompileCommandTest::memberKey).toList();
        assertEquals(6, staticCalls.stream().filter(call -> call.startsWith("ceylon/language/meta/typeLiteral_.typeLiteral(")).count());
        assertTrue(staticCalls.stream().anyMatch(call -> call.contains("Metamodel.getInterfaceDeclaration(")));
        assertTrue(staticCalls.stream().anyMatch(call -> call.contains("Metamodel.isRegisteredAppliedInterface(")));
        assertTrue(staticCalls.stream().anyMatch(call -> call.contains("Metamodel.isRegisteredAppliedClass(")));
        assertTrue(staticCalls.stream().anyMatch(call -> call.contains("Metamodel.initializerArguments(")));
        var virtual = calls.stream().filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                .filter(call -> call.opcode() == Opcode.INVOKEINTERFACE).map(CompileCommandTest::memberKey).toList();
        for (var name : List.of("union", "intersection", "typeOf", "exactly", "supertypeOf", "subtypeOf"))
            assertTrue(virtual.stream().anyMatch(call -> call.startsWith("ceylon/language/meta/model/Type." + name + "(")), virtual::toString);
        assertTrue(virtual.stream().anyMatch(call -> call.startsWith("ceylon/language/Iterable.summarize(")), virtual::toString);

        var library = dir.resolve("linked Entry inputs.jar");
        assertBatchExit("Compiled library to " + library + System.lineSeparator(),
                command("--library", "--source-root", dir.resolve(root).toString(), "--out", library.toString(),
                        "--language-runtime", runtime.toString(), entryProducer, mapProducer, argumentProvider, variadicProvider));
        try (var artifact = new JarFile(library.toFile())) {
            var callsToInputs = invocations(jarBytes(artifact, "producer/MetaInputs.class")).stream()
                    .map(CompileCommandTest::memberKey).toList();
            assertEquals(2, callsToInputs.stream().filter(slot -> slot.startsWith("ceylon/language/Entry.<init>")).count());
            assertTrue(callsToInputs.stream().anyMatch(slot -> slot.startsWith("ceylon/language/Tuple.pair")), callsToInputs::toString);
            assertTrue(callsToInputs.contains("ceylon/language/Entry.getPair()Lceylon/language/Tuple;"), callsToInputs::toString);
        }
        var integerLibrary = dir.resolve("linked Integer inputs.jar");
        assertBatchExit("Compiled library to " + integerLibrary + System.lineSeparator(),
                command("--library", "--source-root", dir.toString(), "--out", integerLibrary.toString(),
                        "--language-runtime", runtime.toString(), integerProducer, finiteProducer));
        try (var artifact = new JarFile(integerLibrary.toFile())) {
            assertNotNull(artifact.getJarEntry("producer/Finite.class"));
            var modulo = invocations(jarBytes(artifact, "producer/CompleteIntegerCalls.class")).stream()
                    .filter(call -> memberKey(call).equals("ceylon/language/Integral.modulo(Ljava/lang/Object;)Ljava/lang/Object;"))
                    .findFirst().orElseThrow();
            assertEquals(Opcode.INVOKEINTERFACE, modulo.opcode());
        }
        var mapLibrary = dir.resolve("linked Map consumer.jar");
        var consumerResult = command("--library", "--source-root", dir.resolve(root).toString(), "--out", mapLibrary.toString(),
                "--language-runtime", runtime.toString(), mapConsumer, summaryConsumer, keysConsumer, optionalIdentity,
                containerConsumer, typeParameterConsumer, itemsConsumer, appliedConsumer, classConsumer, loopConsumer, openConsumer,
                cardinalityConsumer, throwableConsumer, predicateConsumer, viewConsumer, nestedConsumer, accumulatorConsumer, tableConsumer,
                materializationConsumer, rangeConsumer, argumentConsumer, variadicConsumer);
        assertEquals(0, consumerResult.exit, consumerResult.err);
        assertEquals("Compiled library to " + mapLibrary + System.lineSeparator(), consumerResult.out);
        assertEquals(1, consumerResult.err.lines().count(), consumerResult.err);
        assertTrue(consumerResult.err.contains("warning: discouraged 'catch' type: 'Throwable'"), consumerResult.err);
        try (var artifact = new JarFile(mapLibrary.toFile())) {
            var fixed = invocations(jarBytes(artifact, "consumer/ArgumentSequenceCalls.class")).stream()
                    .map(CompileCommandTest::memberKey).toList();
            assertEquals(4, fixed.stream().filter(slot -> slot.startsWith("org/eclipse/ceylon/compiler/java/Util.apply(")).count());
            assertEquals(12, fixed.stream().filter(slot -> slot.startsWith("ceylon/language/apply_.apply(")).count());
            assertEquals(3, fixed.stream().filter(slot -> slot.startsWith("ceylon/language/unflatten_.unflatten(")).count());
            assertTrue(fixed.stream().anyMatch(slot -> slot.equals("ceylon/language/Sequential.getFromFirst(J)Ljava/lang/Object;")));
            var accumulators = invocations(jarBytes(artifact, "consumer/AccumulatorCalls.class")).stream()
                    .map(CompileCommandTest::memberKey).toList();
            assertAccumulatorCalls(accumulators, 5, 4, 6);
            assertTableCalls(invocations(jarBytes(artifact, "consumer/TableCalls.class")).stream()
                    .map(CompileCommandTest::memberKey).toList(), 2, 3);
            var members = invocations(jarBytes(artifact, "consumer/Lookup.class")).stream()
                    .filter(call -> call.opcode() == Opcode.INVOKEINTERFACE).map(CompileCommandTest::memberKey).toList();
            for (var target : List.of("Map.get(", "Correspondence.get(", "Correspondence.defines(", "Map.getOrDefault(",
                    "Correspondence.getAll(", "Map.iterator(", "Map.$clone(", "Collection.$clone(", "Collection.getEmpty("))
                assertTrue(members.stream().anyMatch(member -> member.startsWith("ceylon/language/" + target)), members::toString);
            var summary = invocations(jarBytes(artifact, "consumer/SummaryCalls.class"));
            assertEquals(5, summary.stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                    && memberKey(call).startsWith("ceylon/language/Iterable.summarize(")).count());
            assertEquals(2, summary.stream().filter(call -> call.opcode() == Opcode.INVOKESTATIC
                    && memberKey(call).startsWith("ceylon/language/map_.map(")).map(CompileCommandTest::memberKey).distinct().count());
            var keys = invocations(jarBytes(artifact, "consumer/KeyViewCalls.class")).stream().map(CompileCommandTest::memberKey).toList();
            for (var target : List.of("Map.getKeys()Lceylon/language/Set;", "Correspondence.getKeys()Lceylon/language/Category;",
                    "Set.$clone()Lceylon/language/Set;", "Collection.$clone()Lceylon/language/Collection;", "identity_.identity("))
                assertTrue(keys.stream().anyMatch(slot -> slot.startsWith("ceylon/language/" + target)), keys::toString);
            assertEquals(2, keys.stream().filter(name -> name.startsWith("ceylon/language/set_.set(")).distinct().count());
            var declarationCalls = ClassFile.of().parse(jarBytes(artifact, "consumer/DeclarationCalls.class"));
            assertTrue(declarationCalls.methods().stream().anyMatch(method -> method.methodName().equalsString("lookup")
                    && method.methodType().equalsString("(Ljava/lang/String;Ljava/lang/String;)Lceylon/language/meta/declaration/Module;")));
            assertTrue(declarationCalls.methods().stream().anyMatch(method -> method.methodName().equalsString("packageModule")
                    && method.methodType().equalsString("(Lceylon/language/meta/declaration/Package;)Lceylon/language/meta/declaration/Module;")));
            assertTrue(declarationCalls.methods().stream().anyMatch(method -> method.methodName().equalsString("importModule")
                    && method.methodType().equalsString("(Lceylon/language/meta/declaration/Import;)Lceylon/language/meta/declaration/Module;")));
            var callsFromDeclarations = invocations(jarBytes(artifact, "consumer/DeclarationCalls.class")).stream()
                    .map(CompileCommandTest::memberKey).toList();
            for (var target : List.of("ceylon/language/meta/modules_.get_", "ceylon/language/meta/modules_.find",
                    "ceylon/language/meta/declaration/Module.findPackage", "ceylon/language/meta/declaration/Module.findImportedPackage",
                    "ceylon/language/Sequential.getFromFirst", "ceylon/language/Sequential.iterator",
                    "ceylon/language/Annotated.annotated"))
                assertTrue(callsFromDeclarations.stream().anyMatch(call -> call.startsWith(target + "(")), callsFromDeclarations::toString);
            assertTrue(Collections.disjoint(jarClassDigests(mapLibrary).keySet(), jarClassDigests(runtime).keySet()));
            var typeArguments = jarBytes(artifact, "consumer/TypeArgumentCalls.class");
            var argumentOperations = invocations(typeArguments).stream().map(CompileCommandTest::memberKey).toList();
            assertTrue(argumentOperations.contains("org/eclipse/ceylon/compiler/java/runtime/metamodel/Metamodel.getOrCreateMetamodel"
                    + "(Ljava/lang/Class;)Lceylon/language/meta/declaration/NestableDeclaration;"), argumentOperations::toString);
            assertTrue(argumentOperations.contains("ceylon/language/meta/declaration/GenericDeclaration.getTypeParameterDeclarations()Lceylon/language/Sequential;"),
                    argumentOperations::toString);
            assertTrue(argumentOperations.stream().anyMatch(call -> call.endsWith("Map.defines(Ljava/lang/Object;)Z")), argumentOperations::toString);
            assertTrue(argumentOperations.stream().anyMatch(call -> call.endsWith("Map.iterator()Lceylon/language/Iterator;")), argumentOperations::toString);
            var typeArgumentClass = ClassFile.of().parse(typeArguments);
            var correspondenceKey = "Lceylon/language/Correspondence<-Lceylon/language/meta/declaration/TypeParameter;+";
            for (var name : List.of("correspondence", "varianceCorrespondence", "correspondenceGet", "varianceCorrespondenceGet",
                    "correspondenceIndex", "varianceCorrespondenceIndex", "correspondenceDefines", "varianceCorrespondenceDefines")) {
                var slot = typeArgumentClass.methods().stream().filter(method -> method.methodName().equalsString(name))
                        .findFirst().orElseThrow();
                var signature = slot.findAttribute(java.lang.classfile.Attributes.signature()).orElseThrow().signature().stringValue();
                assertTrue(signature.contains(correspondenceKey), signature);
            }
            assertEquals(4, argumentOperations.stream().filter(call -> call.equals(
                    "ceylon/language/Correspondence.get(Ljava/lang/Object;)Ljava/lang/Object;")).count());
            assertEquals(2, argumentOperations.stream().filter(call -> call.equals(
                    "ceylon/language/Correspondence.defines(Ljava/lang/Object;)Z")).count());
            var items = invocations(jarBytes(artifact, "consumer/MapItemsCalls.class")).stream()
                    .filter(call -> call.opcode() == Opcode.INVOKEINTERFACE).map(CompileCommandTest::memberKey).toList();
            for (var target : List.of("ceylon/language/Map.getItems()Lceylon/language/Collection;",
                    "ceylon/language/Collection.$clone()Lceylon/language/Collection;",
                    "ceylon/language/Collection.contains(Ljava/lang/Object;)Z",
                    "ceylon/language/Collection.iterator()Lceylon/language/Iterator;",
                    "ceylon/language/Sequential.iterator()Lceylon/language/Iterator;",
                    "ceylon/language/meta/model/Generic.getTypeArgumentList()Lceylon/language/Sequential;",
                    "ceylon/language/meta/model/Generic.getTypeArgumentWithVarianceList()Lceylon/language/Sequential;"))
                assertTrue(items.contains(target), items::toString);
            var applied = invocations(jarBytes(artifact, "consumer/AppliedInterfaceCalls.class")).stream()
                    .filter(call -> call.opcode() == Opcode.INVOKEINTERFACE).map(CompileCommandTest::memberKey).toList();
            for (var target : List.of(
                    "ceylon/language/meta/model/Declared.getContainer()Ljava/lang/Object;",
                    "ceylon/language/meta/model/Model.getContainer()Lceylon/language/meta/model/Type;",
                    "ceylon/language/meta/model/InterfaceModel.getDeclaration()Lceylon/language/meta/declaration/InterfaceDeclaration;",
                    "ceylon/language/meta/declaration/NestableDeclaration.getContainingPackage()Lceylon/language/meta/declaration/Package;",
                    "ceylon/language/meta/declaration/GenericDeclaration.getTypeParameterDeclaration(Ljava/lang/String;)Lceylon/language/meta/declaration/TypeParameter;",
                    "ceylon/language/meta/model/Type.typeOf(Ljava/lang/Object;)Z",
                    "ceylon/language/meta/model/Type.union(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Lceylon/language/meta/model/Type;)Lceylon/language/meta/model/Type;"))
                assertTrue(applied.contains(target), applied::toString);
            for (var getter : List.of("getTypeArguments()Lceylon/language/Map;", "getTypeArgumentWithVariances()Lceylon/language/Map;",
                    "getTypeArgumentList()Lceylon/language/Sequential;", "getTypeArgumentWithVarianceList()Lceylon/language/Sequential;"))
                assertEquals(2, Collections.frequency(applied, "ceylon/language/meta/model/Generic." + getter), applied::toString);
            var open = invocations(jarBytes(artifact, "consumer/OpenNominalCalls.class")).stream()
                    .filter(call -> call.opcode() == Opcode.INVOKEINTERFACE).map(CompileCommandTest::memberKey).toList();
            assertEquals(2, Collections.frequency(open,
                    "ceylon/language/meta/declaration/TypedDeclaration.getOpenType()Lceylon/language/meta/declaration/OpenType;"));
            for (var method : List.of("getTypeArguments", "getTypeArgumentList", "getTypeArgumentWithVariances", "getTypeArgumentWithVarianceList"))
                assertTrue(open.stream().anyMatch(slot -> slot.startsWith("ceylon/language/meta/declaration/OpenClassOrInterfaceType." + method + "(")), open::toString);
            var loops = invocations(jarBytes(artifact, "consumer/LoopCalls.class")).stream()
                    .filter(call -> call.opcode() == Opcode.INVOKEINTERFACE).map(CompileCommandTest::memberKey).toList();
            for (var loop : List.of("each", "find", "findLast", "count", "every", "reduce"))
                assertTrue(loops.stream().anyMatch(slot -> slot.startsWith("ceylon/language/Iterable." + loop + "(")), loops::toString);
            var cardinality = invocations(jarBytes(artifact, "consumer/CardinalityCalls.class")).stream()
                    .map(CompileCommandTest::memberKey).toList();
            for (var slot : List.of("ceylon/language/Iterable.getEmpty()Z", "ceylon/language/Iterable.getSize()J",
                    "ceylon/language/Iterable.longerThan(J)Z", "ceylon/language/Iterable.shorterThan(J)Z",
                    "ceylon/language/String.take(J)Lceylon/language/Iterable;", "ceylon/language/String.skip(J)Lceylon/language/Iterable;",
                    "ceylon/language/String.split(Ljava/lang/String;Lceylon/language/Callable;ZZLceylon/language/Integer;)Lceylon/language/Iterable;"))
                assertTrue(cardinality.contains(slot), cardinality::toString);
            for (var receiver : List.of("Array", "String")) {
                for (var operation : List.of("definesAny", "definesEvery", "getAll"))
                    assertTrue(cardinality.stream().anyMatch(slot -> slot.startsWith("ceylon/language/" + receiver + "." + operation + "(")),
                            cardinality::toString);
            }
            for (var slot : List.of("ceylon/language/Array.occursAt(JLjava/lang/Object;)Z",
                    "ceylon/language/Array.includesAt(JLceylon/language/List;)Z",
                    "ceylon/language/String.occursAt(Ljava/lang/String;JI)Z",
                    "ceylon/language/String.includesAt(Ljava/lang/String;JLceylon/language/List;)Z"))
                assertTrue(cardinality.contains(slot), cardinality::toString);
            for (var slot : List.of("ceylon/language/Array.firstInclusion(Lceylon/language/List;J)Lceylon/language/Integer;",
                    "ceylon/language/Array.lastInclusion(Lceylon/language/List;)Lceylon/language/Integer;",
                    "ceylon/language/Array.includes(Lceylon/language/List;)Z",
                    "ceylon/language/String.firstInclusion(Ljava/lang/String;Lceylon/language/List;J)Lceylon/language/Integer;",
                    "ceylon/language/String.lastInclusion(Ljava/lang/String;Lceylon/language/List;)Lceylon/language/Integer;",
                    "ceylon/language/String.includes(Ljava/lang/String;Lceylon/language/List;J)Z"))
                assertTrue(cardinality.contains(slot), cardinality::toString);
            var initializers = invocations(jarBytes(artifact, "consumer/AppliedClassCalls.class")).stream()
                    .filter(call -> call.opcode() == Opcode.INVOKEINTERFACE).map(CompileCommandTest::memberKey).toList();
            for (var target : List.of("ceylon/language/meta/model/Applicable.apply(Lceylon/language/Sequential;)Ljava/lang/Object;",
                    "ceylon/language/meta/model/Applicable.namedApply(Lceylon/language/Iterable;)Ljava/lang/Object;",
                    "ceylon/language/Callable.$call$(Ljava/lang/Object;)Ljava/lang/Object;",
                    "ceylon/language/meta/model/ClassModel.getDeclaration()Lceylon/language/meta/declaration/ClassDeclaration;",
                    "ceylon/language/meta/model/Generic.getTypeArguments()Lceylon/language/Map;",
                    "ceylon/language/meta/model/Generic.getTypeArgumentWithVariances()Lceylon/language/Map;",
                    "ceylon/language/meta/model/Generic.getTypeArgumentList()Lceylon/language/Sequential;",
                    "ceylon/language/meta/model/Generic.getTypeArgumentWithVarianceList()Lceylon/language/Sequential;"))
                assertTrue(initializers.contains(target), initializers::toString);
            var identity = ClassFile.of().parse(jarBytes(artifact, "consumer/OptionalIntegerId.class"));
            var keep = identity.methods().stream().filter(method -> method.methodName().equalsString("keep")).findFirst().orElseThrow();
            assertEquals("(Lceylon/language/Integer;)Lceylon/language/Integer;", keep.methodType().stringValue());
            assertTrue(keep.code().orElseThrow().elementStream().anyMatch(element -> element instanceof InvokeInstruction call
                    && call.opcode() == Opcode.INVOKESTATIC && memberKey(call).startsWith("ceylon/language/identity_.identity(")));
        }
        var rejectedMapSource = root + "/RefusedKeyPaths.ceylon";
        Files.writeString(dir.resolve(rejectedMapSource), """
                void algebra(Set<String> left, Set<String> right) { value outside = left.union(right); }
                void privateStream() {
                    value input = [1,2,3];
                    value output = input.summarize<String,Integer>((Integer n) => "key",
                        (Integer? total, Integer n) => (total else 0)+n);
                }
                shared void run() {}
                """);
        var rejectedMap = command("--out", "refused-combined", "--entry", "run", "--language-runtime",
                runtime.toString(), rejectedMapSource);
        assertEquals(1, rejectedMap.exit, rejectedMap.err);
        assertTrue(rejectedMap.err.contains("Checked Summary and map require a registered Iterable carrier"), rejectedMap.err);
        assertFalse(Files.exists(dir.resolve("refused-combined")));
        assertGroupedApplicationRejections("unselected-object-iteration", List.of(new Refusal(
                "shared void show({Object*} inputs) { for (item in inputs) {} } shared void run() {}",
                "Stream elements require an exact admitted scalar or concrete source reference")),
                "--language-runtime", runtime.toString());
        var javaClasses = Files.createDirectory(dir.resolve("type metamodel Java"));
        assertBatchExit("", process("javac", List.of("-encoding", "UTF-8", "--release", "25", "-proc:none", "-implicit:none",
                "-sourcepath", "empty", "--module-path", "empty", "-processorpath", "empty",
                "-cp", String.join(File.pathSeparator, runtime.toString(), application.toString(), library.toString(), integerLibrary.toString(), mapLibrary.toString()),
                "-d", javaClasses.toString(), observer, actuals, entryActuals, mixedActuals, mapActuals, summaryActuals,
                keysActuals, containerActuals, typeParameterActuals, itemsActuals, appliedActuals, classActuals, loopActuals,
                openActuals, cardinalityActuals, throwableActuals, predicateActuals, viewActuals, nestedActuals, accumulatorActuals,
                tableActuals, materializationActuals, rangeActuals, argumentActuals, variadicActuals)));
        var jar = dir.resolve("relocated/type metamodel.jar");
        assertBatchExit("", process("jar", List.of("--create", "--file", jar.toString(), "-C", application.toString(), ".",
                "-C", javaClasses.toString(), ".")));
        var compiledInputs = Files.createDirectory(dir.resolve("entry input classes"));
        for (var input : List.of(library, integerLibrary))
            assertBatchExit("", process(compiledInputs, "jar", List.of("--extract", "--file", input.toString(), "producer")));
        assertBatchExit("", process(compiledInputs, "jar", List.of("--extract", "--file", mapLibrary.toString(), "consumer")));
        assertBatchExit("", process("jar", List.of("--update", "--file", jar.toString(), "-C", compiledInputs.toString(), "producer",
                "-C", compiledInputs.toString(), "consumer")));
        var expected = "Nothing\ntrue\nfalse\ntrue\ntrue\ntrue\ntrue\ntrue\nn->17\n17\n17\n17-><null>\n17\n-1\nabsent\n"
                + "2\nceylon.language\n1.3.4-SNAPSHOT\njava.base\n7\nceylon.language\n6\ntrue\n"
                + "ceylon.language\ntrue\nceylon.language.impl\nfalse\nceylon.language.meta\ntrue\n"
                + "ceylon.language.meta.declaration\ntrue\nceylon.language.meta.model\ntrue\nceylon.language.serialization\ntrue\n"
                + "java.base\nfalse\njava.base\nfalse\nfalse\nceylon.language\nmissing\nno default\n"
                + "Character\ntrue\ntrue\nSingleton\nceylon.language::Singleton.Element\nfalse\nSingleton\nceylon.language\n1.3.4-SNAPSHOT\n0\n"
                + "61\n62\n123\n64\n65\n129\n123\n9\n10\n123\n1234\n15\n-1\n123\n"
                + "81\npresent\n82\nabsent\nspread\n83\npresent\n84\nabsent\n85\n86\n87\n"
                + "91\n-1\n92\n93\n93\n-94\n-1\n95\n96\n97\n98\n99\n"
                + "100\n1\n220\n22\n6\n64\n500\n105\n8\n9\n21\n21\n"
                + "5\n2\n2\n9\n10\n1\n3\n10\n9\n2\n10\n11\ntrue\ntrue\n"
                + "12\n105\n14\n13\n111\n13\n12\n";
        assertBatchExit(expected, registeredLaunch(jar, runtime.toString()));
        assertBatchExit(expected, registeredLaunch(jar, expanded.toString()));
        assertBatchExit("registered original Nothing metamodel and checked virtual slots\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp", jar.toString(),
                        "TypeMetamodelObserver", runtime.toString(), expanded.toString())));
        var mixedPrivate = dir.resolve("mixed-private-map.ceylon");
        Files.writeString(mixedPrivate, """
                shared void run() {
                    Iterable<Integer,Nothing> items = { 40 };
                    print(items.size);
                    value mapped = items.map((Integer item) => item+2);
                    for (item in mapped) { print(item); }
                }
                """);
        var mixedCall = command("--out", "mixed-private-map", "--entry", "run", "--language-runtime",
                runtime.toString(), mixedPrivate.toString());
        assertEquals(1, mixedCall.exit, mixedCall.err);
        assertTrue(mixedCall.err.contains("mixed-private-map.ceylon:4:"), mixedCall.err);
        assertTrue(mixedCall.err.contains("Registered Iterable has no checked binding for this map call"), mixedCall.err);
        var hierarchy = "META-INF/ceylon-fenix/runtime-open-hierarchy.tsv";
        var altered = dir.resolve("altered-open-hierarchy.jar");
        try (var runtimeJar = new JarFile(runtime.toFile())) {
            var recipes = new String(jarBytes(runtimeJar, hierarchy), UTF_8);
            assertTrue(recipes.contains("Object\tSequence(@0)"), recipes);
            rewriteRuntime(runtime, altered, hierarchy, recipes.replace("Object\tSequence(@0)", "Anything\tSequence(@0)").getBytes(UTF_8));
        }
        assertRegistrationRefused(registeredLaunch(jar, altered.toString()), "Language runtime entry fingerprint mismatch: " + hierarchy);
        var unregistered = process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                runtime + File.pathSeparator + jar, "org.eclipse.ceylon.fenix.generated.Program"));
        assertEquals(1, unregistered.exit, unregistered.err);
        assertTrue(unregistered.err.contains("Language model is not registered"), unregistered.err);
    }

    private Run registeredLaunch(Path application, String... args) throws Exception {
        var command = new ArrayList<>(List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                application.toString(), "org.eclipse.ceylon.fenix.generated.RegisteredProgram"));
        command.addAll(List.of(args));
        return process("java", command);
    }

    private static void verifyRuntimeLicenses(JarFile runtime) throws IOException, java.security.NoSuchAlgorithmException {
        for (var role : List.of("language", "model", "common"))
            assertEquals("cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30",
                    sha256(jarBytes(runtime, "META-INF/licenses/" + role + "-LICENSE")));
    }

    private static Path expandRuntime(Path runtime, Path directory) throws IOException {
        Files.createDirectory(directory);
        try (var jar = new JarFile(runtime.toFile())) {
            for (var entry : jar.stream().filter(item -> !item.isDirectory()).toList()) {
                var target = directory.resolve(entry.getName()).normalize();
                assertTrue(target.startsWith(directory));
                Files.createDirectories(target.getParent());
                try (var stream = jar.getInputStream(entry)) {
                    Files.copy(stream, target);
                }
            }
        }
        return directory;
    }

    private void verifyRegistrationRefusals(Path application, Path runtime, Path predecessor, Path unrelated, Path altered)
            throws Exception {
        var indexPath = "META-INF/ceylon-fenix/library-entries.tsv";
        var owner = "ceylon/language/String.class";
        String index;
        try (var jar = new JarFile(runtime.toFile()); var stream = jar.getInputStream(jar.getJarEntry(indexPath))) {
            index = new String(stream.readAllBytes(), UTF_8);
        }
        var original = index.lines().filter(line -> line.startsWith(owner + "\t")).findFirst().orElseThrow();
        var reindexed = dir.resolve("reindexed-prefix.jar");
        rewriteRuntime(altered, reindexed, indexPath,
                index.replace(original, owner + "\t1\t" + sha256(new byte[]{0})).getBytes(UTF_8));
        var duplicate = dir.resolve("duplicate-prefix.jar");
        duplicateRuntimeEntry(runtime, duplicate, owner);
        assertRegistrationRefused(registeredLaunch(application), "Supply one explicit");
        for (var failure : Map.of(
                dir.resolve("absent-combined.jar"), "absent-combined.jar",
                predecessor, "entry index fingerprint mismatch",
                unrelated, "Missing language runtime entry index",
                altered, "entry fingerprint mismatch: " + owner,
                reindexed, "entry index fingerprint mismatch",
                duplicate, "Duplicate language runtime entry: " + owner).entrySet()) {
            assertRegistrationRefused(registeredLaunch(application, failure.getKey().toString()), failure.getValue());
        }
    }

    private static void duplicateRuntimeEntry(Path runtime, Path target, String owner) throws IOException {
        var alias = owner.replace("String.class", "Strinq.class");
        var aliasBytes = alias.getBytes(UTF_8);
        var ownerBytes = owner.getBytes(UTF_8);
        assertEquals(ownerBytes.length, aliasBytes.length);
        var buffer = new ByteArrayOutputStream();
        try (var jar = new JarFile(runtime.toFile()); var copy = new JarOutputStream(buffer)) {
            for (var entry : jar.stream().filter(item -> !item.isDirectory()).toList()) {
                copy.putNextEntry(new JarEntry(entry.getName()));
                try (var input = jar.getInputStream(entry)) { input.transferTo(copy); }
                copy.closeEntry();
            }
            copy.putNextEntry(new JarEntry(alias));
            copy.write(jarBytes(jar, owner));
            copy.closeEntry();
        }
        var bytes = buffer.toByteArray();
        int names = 0;
        // Patch the equal-length local and central file names after the ZIP writer has checked uniqueness.
        for (int offset = 0; offset <= bytes.length - aliasBytes.length; offset++) {
            if (Arrays.equals(bytes, offset, offset + aliasBytes.length, aliasBytes, 0, aliasBytes.length)) {
                System.arraycopy(ownerBytes, 0, bytes, offset, ownerBytes.length);
                names++;
            }
        }
        assertEquals(2, names);
        Files.write(target, bytes);
    }

    private static void assertRegistrationRefused(Run actual, String diagnostic) {
        assertEquals(2, actual.exit, actual.err);
        assertEquals("", actual.out, actual.err);
        assertTrue(actual.err.contains("Cannot register language runtime:") && actual.err.contains(diagnostic), actual.err);
    }

    private static void verifyLanguageDescriptors(JarFile jar) throws IOException {
        var descriptorPath = "META-INF/ceylon-fenix/language-descriptors.properties";
        var metadata = new Properties();
        try (var reader = new InputStreamReader(jar.getInputStream(jar.getJarEntry(descriptorPath)), UTF_8)) {
            metadata.load(reader);
        }
        assertEquals("1", metadata.getProperty("format"));
        assertEquals("ceylon.language", metadata.getProperty("module.name"));
        assertEquals("1.3.4-SNAPSHOT", metadata.getProperty("module.version"));
        assertEquals("maven", metadata.getProperty("module.namespace"));
        assertEquals("org.ceylon-lang", metadata.getProperty("module.group"));
        assertEquals("Ceylon Language Module", metadata.getProperty("module.annotation.label.0"));
        assertEquals("5", metadata.getProperty("module.annotation.by.count"));
        assertEquals("Enrique Zamudio", metadata.getProperty("module.annotation.by.4"));
        assertEquals("http://www.apache.org/licenses/LICENSE-2.0.html", metadata.getProperty("module.annotation.license.0"));
        assertTrue(metadata.getProperty("module.annotation.doc.0").contains("\n\n- The [[root package"));
        assertEquals("java.base", metadata.getProperty("import.name"));
        assertEquals("7", metadata.getProperty("import.declaredVersion"));
        assertEquals("jrt:/java.base", metadata.getProperty("import.systemModule"));
        assertEquals("1", metadata.getProperty("import.annotation.native.count"));
        assertEquals("jvm", metadata.getProperty("import.annotation.native.0"));
        assertEquals("6", metadata.getProperty("package.count"));
        var expectedNames = List.of("ceylon.language", "ceylon.language.impl", "ceylon.language.meta",
                "ceylon.language.meta.declaration", "ceylon.language.meta.model", "ceylon.language.serialization");
        for (int i = 0; i < expectedNames.size(); i++) {
            var key = "package." + i;
            var name = expectedNames.get(i);
            assertEquals(name, metadata.getProperty(key + ".name"));
            assertTrue(metadata.getProperty(key + ".annotation.doc.0").length() > 100);
            assertEquals(i == 1 ? "false" : "true", metadata.getProperty(key + ".shared"));
            assertEquals(i == 1 ? null : "0", metadata.getProperty(key + ".annotation.shared.count"));
            if (name.startsWith("ceylon.language.meta"))
                assertEquals("Metamodel", metadata.getProperty(key + ".annotation.tagged.0"));
        }
        assertEquals("Serialization", metadata.getProperty("package.5.annotation.tagged.0"));
        assertEquals("1.2.0", metadata.getProperty("package.5.annotation.since.0"));
    }

    @Test void linkedRuntimeObjectsPreserveOriginalStorageAndReadTheCurrentJvmEnvironment() throws Exception {
        String input = "environment.ceylon";
        for (var name : List.of(input, "RuntimeObjectsObserver.java")) {
            try (var fixture = getClass().getResourceAsStream("/programs/language-slice/runtime-objects/" + name)) {
                Files.copy(fixture, dir.resolve(name));
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated")).resolve("environment.jar");
        copyRuntimeFixture(runtime);
        var linked = launchWithCache("--out", "linked", "--entry", "run", "--language-runtime", runtime.toString(), input);
        assertEquals(0, linked.exit, linked.err);
        assertEquals("", linked.err);
        var classes = dir.resolve("linked/classes");
        var classDigests = directoryClassDigests(classes);
        assertTrue(Collections.disjoint(classDigests.keySet(), jarClassDigests(runtime).keySet()));
        String program = "org/eclipse/ceylon/fenix/generated/Program";
        var calls = invocations(Files.readAllBytes(classes.resolve(program + ".class"))).stream()
                .map(CompileCommandTest::memberKey).toList();
        for (var member : List.of("runtime_.get_()Lceylon/language/runtime_;", "system_.get_()Lceylon/language/system_;",
                "runtime_.getEpsilon()D", "system_.getTimezoneOffset()J",
                "identityHash_.identityHash(Ljava/lang/Object;)J", "infinity_.get_()D"))
            assertTrue(calls.contains("ceylon/language/" + member), calls::toString);

        String runtimeOwner = "ceylon/language/runtime_.class";
        String records = "META-INF/ceylon-fenix/";
        try (var jar = new JarFile(runtime.toFile())) {
            var vm = jar.getInputStream(jar.getJarEntry(runtimeOwner)).readAllBytes();
            var host = jar.getInputStream(jar.getJarEntry("ceylon/language/system_.class")).readAllBytes();
            for (var property : List.of("getMaxArraySize", "getEpsilon", "getMaxExactIntegralFloat")) {
                var code = methodInstructions(vm, property);
                assertEquals(1, code.stream().filter(instruction -> instruction.opcode() == Opcode.GETFIELD).count(), property);
                assertTrue(code.stream().filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                        .allMatch(call -> Set.of("ceylon/language/runtime_.$condition(Z)Z",
                                "java/lang/AssertionError.<init>(Ljava/lang/Object;)V").contains(memberKey(call))), property);
            }
            var constructor = methodInstructions(vm, "<init>");
            assertTrue(constructor.stream().filter(InvokeInstruction.class::isInstance).map(InvokeInstruction.class::cast)
                    .anyMatch(call -> memberKey(call).equals("java/lang/Math.ulp(D)D")), constructor::toString);
            assertEquals(3, constructor.stream().filter(instruction -> instruction.opcode() == Opcode.PUTFIELD).count());

            assertPlatformCall(vm, "getVersion", "java/lang/System.getProperty(Ljava/lang/String;)Ljava/lang/String;");
            assertPlatformCall(host, "getMilliseconds", "java/lang/System.currentTimeMillis()J");
            assertPlatformCall(host, "getNanoseconds", "java/lang/System.nanoTime()J");
            assertPlatformCall(host, "getTimezoneOffset", "java/util/TimeZone.getDefault()Ljava/util/TimeZone;");
            assertPlatformCall(host, "getLocale", "java/util/Locale.toLanguageTag()Ljava/lang/String;");
            assertPlatformCall(host, "getCharacterEncoding", "java/nio/charset/Charset.defaultCharset()Ljava/nio/charset/Charset;");
            var offset = methodInstructions(host, "getTimezoneOffset");
            assertTrue(java.util.stream.IntStream.range(0, offset.size() - 1).anyMatch(index ->
                    offset.get(index) instanceof InvokeInstruction call
                            && memberKey(call).equals("java/util/TimeZone.getOffset(J)I")
                            && offset.get(index + 1).opcode() == Opcode.I2L), offset::toString);

            var bindings = jarText(jar, records + "runtime-object-bindings.tsv");
            assertEquals(22, bindings.lines().count());
            assertTrue(bindings.contains("runtime.epsilon\tjvm\tstored\tceylon.language.runtime_\tgetEpsilon\t()D"), bindings);
            assertTrue(bindings.contains("system.timezoneOffset\tjvm\tcomputed\tceylon.language.system_\tgetTimezoneOffset\t()J"), bindings);
            assertTrue(bindings.contains("runtime.string\tshared\tcomputed"), bindings);
            var platform = jarText(jar, records + "runtime-platform-bindings.tsv");
            assertEquals(16, platform.lines().count());
            assertTrue(platform.contains("java.lang.Long\tMIN_VALUE\tJ\tfield"), platform);
            assertTrue(platform.contains("java.util.TimeZone\tgetDefault\t()Ljava/util/TimeZone;\tbean"), platform);
            var mapping = jarText(jar, records + "runtime-object-source-map.tsv");
            assertTrue(mapping.contains("runtime.ceylon\t145\t20"), mapping);
            assertTrue(mapping.contains("system.ceylon\t65\t33"), mapping);
            var entries = jarText(jar, records + "library-entries.tsv");
            assertEquals(jar.size(), entries.lines().count());
            for (var entry : entries.lines().skip(1).toList()) {
                var row = entry.split("\t");
                var bytes = jar.getInputStream(jar.getJarEntry(row[0])).readAllBytes();
                assertEquals(bytes.length, Integer.parseInt(row[1]), entry);
                assertEquals(sha256(bytes), row[2], entry);
            }
        }

        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(runtime.toString(), "RuntimeObjectsObserver.java"));
        assertBatchExit("linked\n", process("java", List.of("--limit-modules", "java.base", "-cp",
                String.join(File.pathSeparator, classes.toString(), runtime.toString(), "observer"), "RuntimeObjectsObserver")));

        var badOwner = ClassFile.of().build(ClassDesc.of("ceylon.language.runtime_"), owner -> owner
                .withMethodBody("getEpsilon", MethodTypeDesc.of(ConstantDescs.CD_float), ClassFile.ACC_PUBLIC,
                        code -> code.fconst_0().freturn()));
        var tampered = dir.resolve("tampered.jar");
        rewriteRuntime(runtime, tampered, runtimeOwner, badOwner);
        var incompatible = command("--out", "refused", "--entry", "run", "--language-runtime", tampered.toString(), input);
        assertEquals(2, incompatible.exit, incompatible.err);
        assertTrue(incompatible.err.contains("tampered.jar") && incompatible.err.contains("entry fingerprint mismatch: " + runtimeOwner),
                incompatible.err);
        assertFalse(Files.exists(dir.resolve("refused")));
        var existing = command("--out", "linked", "--entry", "run", "--language-runtime", tampered.toString(), input);
        assertEquals(2, existing.exit, existing.err);
        assertEquals(classDigests, directoryClassDigests(classes));

        Files.writeString(dir.resolve("native.ceylon"), """
                shared native("jvm") object imitate {
                    shared Integer valueOf() => 1;
                }
                shared void run() {}
                """);
        var nativeUser = command("--out", "native", "--entry", "run", "--language-runtime", runtime.toString(), "native.ceylon");
        assertEquals(1, nativeUser.exit, nativeUser.err);
        assertTrue(nativeUser.err.matches("(?s).*native\\.ceylon:1:[1-9][0-9]*:.*[Nn]ative.*"), nativeUser.err);
        assertFalse(Files.exists(dir.resolve("native")));

        assertModifiedRuntimeHeadersAreRejected(runtime);
        assertEquals(classDigests, directoryClassDigests(classes));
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
            var rejected = launch("--out", "refused", "--entry", "run", "--language-runtime", runtime.toString(), "test.ceylon");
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
        var root = Files.createDirectory(dir.resolve("sources"));
        for (var file : List.of("reading/Reader.ceylon", "ObserveRuntimeIterators.java")) {
            var path = root.resolve(file);
            Files.createDirectories(path.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/native-base-iterators/" + file)) {
                Files.copy(input, path);
            }
        }
        var runtime = dir.resolve("relocated base iterators").resolve("language.jar");
        var reader = dir.resolve("reader.jar");
        copyRuntimeFixture(runtime);
        assertBatchExit("Compiled library to " + reader + System.lineSeparator(),
                command("--library", "--source-root", "sources", "--out", "reader.jar", "--language-runtime",
                        runtime.toString(), "sources/reading/Reader.ceylon"));
        assertEquals(Set.of("reading/Reader.class"), jarClassDigests(reader).keySet());
        try (var archive = new JarFile(runtime.toFile());
             var artifact = new JarFile(reader.toFile())) {
            var sources = jarText(archive, "META-INF/ceylon-fenix/library-sources.tsv");
            assertTrue(sources.contains("48b7c07da3e9c706d9973374fcd4c29174de15b806d5c1f6e27c1402f86f360d"
                    + "\tlanguage/src/ceylon/language/impl/bases.ceylon"), sources);
            assertTrue(sources.contains("459600c9562d908c88c8bb85957da1d5c9010b9ab88151d44e843580d975801d"
                    + "\tlanguage/runtime/org/eclipse/ceylon/compiler/java/language/AbstractIterator.java"), sources);
            assertTrue(sources.contains("8ec52d7204eac53fb42a3204262e14d99815b30a61cd316f0c84334e4c72b3b9"
                    + "\tlanguage/runtime/org/eclipse/ceylon/compiler/java/language/AbstractArrayIterator.java"), sources);
            var origins = jarText(archive, "META-INF/ceylon-fenix/library-source-map.tsv");
            assertTrue(origins.lines().anyMatch(origin -> origin.startsWith("ceylon.language.impl.BaseIterator\t")
                    && origin.contains("/impl/bases.ceylon\t16\t")), origins);
            var calls = invocations(jarBytes(artifact, "reading/Reader.class"));
            assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE
                    && memberKey(call).equals("ceylon/language/Iterator.next()Ljava/lang/Object;")), calls::toString);
        }
        var classPath = String.join(File.pathSeparator, runtime.toString(), reader.toString());
        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(classPath, "sources/ObserveRuntimeIterators.java"));
        assertBatchExit("checked base iterators preserve signed positions, retries, descriptors and canonical Finished\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        classPath + File.pathSeparator + "observer", "ObserveRuntimeIterators", runtime.toString(), reader.toString())));
        var tampered = dir.resolve("tampered-descriptors.jar");
        var descriptor = "org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.class";
        rewriteRuntime(runtime, tampered, descriptor, new byte[] {0});
        var rejected = command("--library", "--source-root", "sources", "--out", "rejected.jar", "--language-runtime",
                tampered.toString(), "sources/reading/Reader.ceylon");
        assertEquals(2, rejected.exit(), rejected.err());
        assertTrue(rejected.err().contains(descriptor), rejected.err());
        assertFalse(Files.exists(dir.resolve("rejected.jar")));
    }

    @Test void linksOriginalListPositionsAcrossIndependentArtifacts() throws Exception {
        var root = Files.createDirectory(dir.resolve("sources"));
        for (var file : List.of("shelf/Locator.ceylon", "ObserveNominalPositions.java", "ObserveExternalListOrdering.java")) {
            var path = root.resolve(file);
            Files.createDirectories(path.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/public-positions/" + file)) {
                Files.copy(input, path);
            }
        }
        var runtime = dir.resolve("relocated positions").resolve("language.jar");
        var consumer = dir.resolve("consumer.jar");
        copyRuntimeFixture(runtime);
        assertBatchExit("Compiled library to " + consumer + System.lineSeparator(),
                command("--library", "--source-root", "sources", "--out", "consumer.jar", "--language-runtime",
                        runtime.toString(), "sources/shelf/Locator.ceylon"));
        assertEquals(Set.of("shelf/Locator.class", "shelf/Source.class"), jarClassDigests(consumer).keySet());
        try (var archive = new JarFile(runtime.toFile());
             var artifact = new JarFile(consumer.toFile())) {
            var origins = jarText(archive, "META-INF/ceylon-fenix/library-source-map.tsv");
            for (int line : List.of(82, 100, 121, 126))
                assertTrue(origins.lines().anyMatch(origin -> origin.startsWith("ceylon.language.List\t")
                        && origin.contains("/List.ceylon\t" + line + "\t")), origins);
            assertTrue(origins.lines().anyMatch(origin -> origin.startsWith("ceylon.language.Sequence\t")
                    && origin.contains("/Sequence.ceylon\t68\t")), origins);
            var calls = invocations(jarBytes(artifact, "shelf/Locator.class")).stream()
                    .filter(call -> call.opcode() == Opcode.INVOKEINTERFACE).map(CompileCommandTest::memberKey).toList();
            assertEquals(3, Collections.frequency(calls, "ceylon/language/List.get(Ljava/lang/Long;)Ljava/lang/Object;"));
            assertTrue(calls.contains("ceylon/language/List.defines(Ljava/lang/Long;)Z"), calls::toString);
            assertTrue(calls.contains("ceylon/language/Sequence.getLastIndex()Ljava/lang/Long;"), calls::toString);
        }
        var classPath = String.join(File.pathSeparator, runtime.toString(), consumer.toString());
        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(classPath, "sources/ObserveNominalPositions.java", "sources/ObserveExternalListOrdering.java"));
        var launch = List.of("--limit-modules", "java.base", "-Xverify:all", "-cp", classPath + File.pathSeparator + "observer");
        var defaults = new ArrayList<>(launch);
        defaults.add("ObserveNominalPositions");
        assertBatchExit("original checked List positions retain virtual override, signed offset and exact failure order\n",
                process("java", defaults));
        var ordered = new ArrayList<>(launch);
        ordered.addAll(List.of("ObserveExternalListOrdering", consumer.toString()));
        assertBatchExit("separate Ceylon ordered call preserves authentic boxed index and exact source/index/virtual effects\n",
                process("java", ordered));
    }

    @Test void linksOriginalPublicMapAndNativeBooleanAcrossArtifacts() throws Exception {
        var root = Files.createDirectory(dir.resolve("sources"));
        var observers = List.of("ObserveCheckedPublicMap.java", "ObserveCompiledClosures.java", "ObserveNativeTruth.java");
        var inputs = new ArrayList<>(observers);
        inputs.add("cycle/Cycle.ceylon");
        for (var file : inputs) {
            var path = root.resolve(file);
            Files.createDirectories(path.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/public-map/" + file)) {
                Files.copy(input, path);
            }
        }
        var runtime = dir.resolve("relocated public projection").resolve("language.jar");
        copyRuntimeFixture(runtime);
        var consumer = dir.resolve("consumer.jar");
        assertBatchExit("Compiled library to " + consumer + System.lineSeparator(),
                command("--library", "--source-root", "sources", "--out", "consumer.jar", "--language-runtime",
                        runtime.toString(), "sources/cycle/Cycle.ceylon"));
        assertTrue(jarClassDigests(consumer).keySet().stream().allMatch(entry -> entry.startsWith("cycle/")));
        try (var archive = new JarFile(runtime.toFile());
             var artifact = new JarFile(consumer.toFile())) {
            var origins = jarText(archive, "META-INF/ceylon-fenix/library-source-map.tsv");
            var producers = origins.lines().filter(line -> line.contains("/Iterable.ceylon\t409\t37"))
                    .map(line -> line.split("\t")[0]).distinct().toList();
            assertEquals(1, producers.size(), origins);
            var cursor = jarBytes(archive, producers.getFirst().replace('.', '/') + "$$cursor.class");
            assertTrue(invocations(cursor).stream().anyMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE
                    && memberKey(call).equals("ceylon/language/Callable.$call$(Ljava/lang/Object;)Ljava/lang/Object;")));
            var calls = invocations(jarBytes(artifact, "cycle/Cycle.class"));
            assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE
                    && memberKey(call).equals("ceylon/language/Iterable.map(Lceylon/language/Callable;)Lceylon/language/Iterable;")),
                    calls::toString);
            var sources = jarText(archive, "META-INF/ceylon-fenix/library-sources.tsv");
            assertTrue(sources.contains("823ac45b6a25d637614bc2e3d112f69929f33bde12444be16d9508f243a42afa"
                    + "\tlanguage/runtime/ceylon/language/Boolean.java"), sources);
            assertTrue(sources.contains("2d9bd921e2041f865d1b7da510ac10e0ac7f1a8128d43d0a5ec83b1982a385bf"
                    + "\tlanguage/src/ceylon/language/ParseException.ceylon"), sources);
        }
        var classPath = String.join(File.pathSeparator, runtime.toString(), consumer.toString());
        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(classPath, observers.stream().map(file -> "sources/" + file).toArray(String[]::new)));
        var expected = List.of("checked public projection calls the actual native Callable and original membership body\n",
                "separately compiled closures retain exact caller values\n",
                "true and false retain native identity and original parse outcomes\n");
        for (int i = 0; i < observers.size(); i++)
            assertBatchExit(expected.get(i), process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                    classPath + File.pathSeparator + "observer", observers.get(i).replace(".java", ""), runtime.toString())));
        Files.writeString(root.resolve("identity.ceylon"), """
                Boolean invert(Boolean input) => !input;
                Integer fingerprint(Boolean input) => identityHash(input);
                shared void run() {
                    print(invert(false));
                    print(invert(true));
                    print(fingerprint(true) == identityHash(true));
                    print(fingerprint(false) == identityHash(false));
                }
                """);
        var identity = command("--out", "identity", "--entry", "run", "--language-runtime",
                runtime.toString(), "sources/identity.ceylon");
        assertEquals(0, identity.exit(), identity.err());
        var program = "org.eclipse.ceylon.fenix.generated.Program";
        var fingerprint = invocations(Files.readAllBytes(dir.resolve("identity/classes").resolve(program.replace('.', '/') + ".class")))
                .stream().map(CompileCommandTest::memberKey).toList();
        var hash = "ceylon/language/identityHash_.identityHash(Ljava/lang/Object;)J";
        assertEquals(3, Collections.frequency(fingerprint, hash));
        for (int i = 0; i < fingerprint.size(); i++) if (fingerprint.get(i).equals(hash))
            assertEquals("ceylon/language/Boolean.instance(Z)Lceylon/language/Boolean;", fingerprint.get(i - 1));
        assertBatchExit("true\nfalse\ntrue\ntrue\n", process("java", List.of("--limit-modules", "java.base",
                "-Xverify:all", "-cp", runtime + File.pathSeparator + "identity/classes", program)));
        var tampered = dir.resolve("tampered-boolean.jar");
        rewriteRuntime(runtime, tampered, "ceylon/language/Boolean.class", new byte[]{0});
        var rejected = command("--library", "--source-root", "sources", "--out", "rejected.jar", "--language-runtime",
                tampered.toString(), "sources/cycle/Cycle.ceylon");
        assertEquals(2, rejected.exit(), rejected.err());
        assertTrue(rejected.err().contains("ceylon/language/Boolean.class"), rejected.err());
        assertFalse(Files.exists(dir.resolve("rejected.jar")));
    }

    @Test void linksOriginalNativeCallableAndCheckedSequenceContractsAcrossArtifacts() throws Exception {
        var root = Files.createDirectory(dir.resolve("sources"));
        for (var file : List.of("cycle/Cycle.ceylon", "ObserveCallableContracts.java")) {
            var path = root.resolve(file);
            Files.createDirectories(path.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/public-callable/" + file)) {
                Files.copy(input, path);
            }
        }
        var runtime = dir.resolve("relocated callable owners").resolve("language.jar");
        var consumer = dir.resolve("consumer.jar");
        copyRuntimeFixture(runtime);
        assertBatchExit("Compiled library to " + consumer + System.lineSeparator(),
                command("--library", "--source-root", "sources", "--out", "consumer.jar", "--language-runtime",
                        runtime.toString(), "sources/cycle/Cycle.ceylon"));
        assertEquals(Set.of("cycle/Cycle.class"), jarClassDigests(consumer).keySet());
        var provenance = "META-INF/ceylon-fenix/library-contracts.tsv";
        try (var archive = new JarFile(runtime.toFile());
             var artifact = new JarFile(consumer.toFile())) {
            var contracts = jarText(archive, provenance);
            assertTrue(contracts.contains("ceylon.language.Sequential\tchecked\tRanged<Integer,Element,Element[]>"), contracts);
            assertTrue(contracts.contains("ceylon.language.Sequential\tjvm\tceylon.language.List<Element>"), contracts);
            var originals = jarText(archive, "META-INF/ceylon-fenix/library-sources.tsv");
            assertTrue(originals.contains("cccd5bb1f97f19da85c2fcd5babdfce024c8879f5614b9f95ef5b63539f748f9"
                    + "\tlanguage/runtime/ceylon/language/Callable.java"), originals);
            var calls = invocations(jarBytes(artifact, "cycle/Cycle.class"));
            assertEquals(2, calls.stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                    && memberKey(call).equals("ceylon/language/Callable.$call$(Ljava/lang/Object;)Ljava/lang/Object;")).count(),
                    calls::toString);
        }
        var classPath = String.join(File.pathSeparator, runtime.toString(), consumer.toString());
        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(classPath, "sources/ObserveCallableContracts.java"));
        assertBatchExit("original native Callable descriptors preserve real sequence inheritance and dispatch\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        classPath + File.pathSeparator + "observer", "ObserveCallableContracts", runtime.toString(), consumer.toString())));
        var tampered = dir.resolve("tampered-contract.jar");
        rewriteRuntime(runtime, tampered, provenance, new byte[]{0});
        var rejected = command("--library", "--source-root", "sources", "--out", "rejected.jar", "--language-runtime",
                tampered.toString(), "sources/cycle/Cycle.ceylon");
        assertEquals(2, rejected.exit(), rejected.err());
        assertTrue(rejected.err().contains(provenance), rejected.err());
        assertFalse(Files.exists(dir.resolve("rejected.jar")));
    }

    @Test void linksCheckedIterableReadsAndCategoryAcrossIndependentArtifacts() throws Exception {
        var root = Files.createDirectory(dir.resolve("sources"));
        for (var file : List.of("real/Views.ceylon", "bag/Checking.ceylon", "passing/Navigation.ceylon",
                "missing/LegalButDeferred.ceylon", "ObserveIterableCore.java", "ObserveCeylonIterable.java",
                "ObserveCategoryPredicates.java")) {
            var path = root.resolve(file);
            Files.createDirectories(path.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/public-iterable/" + file)) {
                Files.copy(input, path);
            }
        }
        var runtime = dir.resolve("public owners").resolve("iterable.jar");
        copyRuntimeFixture(runtime);
        for (var job : List.of(List.of("views.jar", "real/Views.ceylon"), List.of("category.jar", "bag/Checking.ceylon"),
                List.of("reader.jar", "passing/Navigation.ceylon"))) {
            assertBatchExit("Compiled library to " + dir.resolve(job.getFirst()) + System.lineSeparator(),
                    command("--library", "--source-root", "sources", "--out", job.getFirst(), "--language-runtime",
                            runtime.toString(), "sources/" + job.getLast()));
        }
        var producer = dir.resolve("views.jar");
        var reader = dir.resolve("reader.jar");
        assertTrue(jarClassDigests(producer).keySet().stream().allMatch(entry -> entry.startsWith("real/")));
        assertEquals(Set.of("passing/Navigation.class"), jarClassDigests(reader).keySet());
        try (var archive = new JarFile(runtime.toFile());
             var producerJar = new JarFile(producer.toFile());
             var readerJar = new JarFile(reader.toFile())) {
            var declarations = jarText(producerJar, "META-INF/ceylon-fenix/declarations.tsv");
            assertTrue(declarations.contains("satisfies\treal.OptionalView\tceylon.language.Iterable<String?,Null>"), declarations);
            assertTrue(declarations.contains("satisfies\treal.RequiredView\tceylon.language.Iterable<String,Nothing>"), declarations);
            var readerDeclarations = jarText(readerJar, "META-INF/ceylon-fenix/declarations.tsv");
            assertTrue(readerDeclarations.contains("ceylon.language.Iterable<String?,Null>"), readerDeclarations);
            assertTrue(readerDeclarations.contains("ceylon.language.Iterable<String,Nothing>"), readerDeclarations);
            var calls = invocations(archive.getInputStream(archive.getJarEntry("ceylon/language/Iterable.class")).readAllBytes());
            assertTrue(calls.stream().anyMatch(call -> call.opcode() == Opcode.INVOKEINTERFACE
                    && memberKey(call).equals("ceylon/language/Iterator.next()Ljava/lang/Object;")), calls::toString);
            var origins = jarText(archive, "META-INF/ceylon-fenix/library-source-map.tsv");
            assertTrue(origins.lines().anyMatch(line -> line.startsWith("ceylon.language.Iterable\t")
                    && line.contains("/Iterable.ceylon\t242\t13")), origins);
            assertTrue(origins.lines().anyMatch(line -> line.startsWith("ceylon.language.Category\t")
                    && line.contains("/Category.ceylon\t90\t18")), origins);
            assertTrue(origins.lines().anyMatch(line -> line.startsWith("ceylon.language.Category\t")
                    && line.contains("/Category.ceylon\t105\t17")), origins);
        }
        var classPath = String.join(File.pathSeparator, runtime.toString(), "views.jar", "reader.jar", "category.jar");
        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(classPath, "sources/ObserveIterableCore.java", "sources/ObserveCeylonIterable.java",
                "sources/ObserveCategoryPredicates.java"));
        var launch = List.of("--limit-modules", "java.base", "-Xverify:all", "-cp", classPath + File.pathSeparator + "observer");
        var coreArgs = new ArrayList<>(launch);
        coreArgs.add("ObserveIterableCore");
        assertBatchExit("published Category and checked Iterable defaults preserve virtual order, absence, and failure identity\n",
                process("java", coreArgs));
        var linkageArgs = new ArrayList<>(launch);
        linkageArgs.addAll(List.of("ObserveCeylonIterable", runtime.toString(), "views.jar", "reader.jar", "category.jar"));
        assertBatchExit("separate Ceylon producers and consumers preserve checked Null/Nothing and virtual Category ownership\n",
                process("java", linkageArgs));
        var predicatesArgs = new ArrayList<>(launch);
        predicatesArgs.add("ObserveCategoryPredicates");
        assertBatchExit("checked Category aggregates preserve virtual membership, pull order and empty identity\n",
                process("java", predicatesArgs));
        var missing = command("--library", "--source-root", "sources", "--out", "missing.jar", "--language-runtime",
                runtime.toString(), "sources/missing/LegalButDeferred.ceylon");
        assertEquals(1, missing.exit(), missing.err());
        assertTrue(missing.err().contains("LegalButDeferred.ceylon:2:1: error: Concrete source library class requires implementations"),
                missing.err());
        assertFalse(Files.exists(dir.resolve("missing.jar")));
    }

    @Test void linksPublicNullableTextIteratorsAndCanonicalEmptyAcrossArtifacts() throws Exception {
        var root = Files.createDirectory(dir.resolve("sources"));
        for (var file : List.of("book/Tape.ceylon", "ribbon/Ribbon.ceylon", "readtext/LineReader.ceylon",
                "ObserveTextIteration.java")) {
            var path = root.resolve(file);
            Files.createDirectories(path.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/public-iteration/" + file)) {
                Files.copy(input, path);
            }
        }
        var runtime = dir.resolve("relocated public owners").resolve("iteration.jar");
        copyRuntimeFixture(runtime);
        for (var job : List.of(List.of("text-producer.jar", "sources/book/Tape.ceylon", "sources/ribbon/Ribbon.ceylon"),
                List.of("text-consumer.jar", "sources/readtext/LineReader.ceylon"))) {
            var args = new ArrayList<>(List.of("--library", "--source-root", "sources", "--out", job.getFirst(),
                    "--language-runtime", runtime.toString()));
            args.addAll(job.subList(1, job.size()));
            assertBatchExit("Compiled library to " + dir.resolve(job.getFirst()) + System.lineSeparator(),
                    command(args.toArray(String[]::new)));
        }
        assertEquals(Set.of("book/Tape.class", "ribbon/Ribbon.class"),
                jarClassDigests(dir.resolve("text-producer.jar")).keySet());
        assertEquals(Set.of("readtext/LineReader.class"), jarClassDigests(dir.resolve("text-consumer.jar")).keySet());
        try (var archive = new JarFile(runtime.toFile())) {
            var entry = archive.getJarEntry("META-INF/ceylon-fenix/library-source-map.tsv");
            var origins = new String(archive.getInputStream(entry).readAllBytes(), UTF_8);
            assertTrue(origins.lines().anyMatch(line -> line.startsWith("ceylon.language.emptyIterator_\t")
                    && line.endsWith("/Empty.ceylon\t281\t15")), origins);
        }
        try (var artifact = new JarFile(dir.resolve("text-consumer.jar").toFile())) {
            var bytes = artifact.getInputStream(artifact.getJarEntry("readtext/LineReader.class")).readAllBytes();
            assertEquals(2, invocations(bytes).stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE
                    && memberKey(call).equals("ceylon/language/Iterator.next()Ljava/lang/Object;")).count());
        }
        var classPath = String.join(File.pathSeparator, runtime.toString(), "text-producer.jar", "text-consumer.jar");
        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(classPath, "sources/ObserveTextIteration.java"));
        assertBatchExit("nullable String, Unicode identity and canonical cursor owners across separate artifacts\n",
                process("java", List.of("--limit-modules", "java.base", "-Xverify:all", "-cp",
                        classPath + File.pathSeparator + "observer", "ObserveTextIteration", runtime.toString(),
                        "text-producer.jar", "text-consumer.jar")));
    }

    @Test void linksIndependentIteratorLibrariesAndJavaProducer() throws Exception {
        var root = Files.createDirectory(dir.resolve("sources"));
        for (var file : List.of("producer/Producer.ceylon", "producer/Exhausted.ceylon", "consumer/Consumer.ceylon", "IterationObserver.java")) {
            var path = root.resolve(file);
            Files.createDirectories(path.getParent());
            try (var input = getClass().getResourceAsStream("/programs/language-slice/iteration/" + file)) {
                Files.copy(input, path);
            }
        }
        var runtime = Files.createDirectory(dir.resolve("relocated")).resolve("iterator.jar");
        copyRuntimeFixture(runtime);
        var producer = compileFixture("--library", "--source-root", "sources", "--out", "producer.jar", "--language-runtime", runtime.toString(),
                "sources/producer/Producer.ceylon", "sources/producer/Exhausted.ceylon");
        var consumer = command("--library", "--source-root", "sources", "--out", "consumer.jar", "--language-runtime", runtime.toString(),
                "sources/consumer/Consumer.ceylon");
        for (var compiled : List.of(producer, consumer)) {
            assertEquals(0, compiled.exit, compiled.err);
            assertEquals("", compiled.err);
        }

        String producerClass = "producer/Producer.class";
        String consumerClass = "consumer/Consumer.class";
        assertEquals(Set.of(producerClass, "producer/Exhausted.class"), jarClassDigests(dir.resolve("producer.jar")).keySet());
        assertEquals(Set.of(consumerClass), jarClassDigests(dir.resolve("consumer.jar")).keySet());
        try (var jar = new JarFile(dir.resolve("producer.jar").toFile())) {
            var calls = invocations(jar.getInputStream(jar.getJarEntry(producerClass)).readAllBytes());
            assertTrue(calls.stream().anyMatch(call -> memberKey(call).equals("ceylon/language/Integer.instance(J)Lceylon/language/Integer;")), calls::toString);
            assertTrue(calls.stream().anyMatch(call -> memberKey(call).equals("ceylon/language/finished_.get_()Lceylon/language/Finished;")), calls::toString);
            var declarations = new String(jar.getInputStream(jar.getJarEntry("META-INF/ceylon-fenix/declarations.tsv")).readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(declarations.contains("satisfies\tproducer.Producer\tceylon.language.Iterator<Integer?>"), declarations);
            assertTrue(declarations.contains("\tInteger?|Finished\tceylon.language.Iterator.next"), declarations);
        }
        try (var jar = new JarFile(dir.resolve("consumer.jar").toFile())) {
            var model = ClassFile.of().parse(jar.getInputStream(jar.getJarEntry(consumerClass)).readAllBytes());
            var method = model.methods().stream().filter(m -> m.methodName().stringValue().equals("classify")).findFirst().orElseThrow();
            var calls = method.code().orElseThrow().elementStream().filter(InvokeInstruction.class::isInstance)
                    .map(InvokeInstruction.class::cast).toList();
            assertEquals(1, calls.stream().filter(call -> call.opcode() == Opcode.INVOKEINTERFACE &&
                    memberKey(call).equals("ceylon/language/Iterator.next()Ljava/lang/Object;")).count());
            assertTrue(calls.stream().anyMatch(call -> memberKey(call).equals("ceylon/language/Integer.longValue()J")), calls::toString);
            assertEquals("(Lceylon/language/Iterator<Lceylon/language/Integer;>;)Ljava/lang/String;",
                    method.findAttribute(java.lang.classfile.Attributes.signature()).orElseThrow().signature().stringValue());
        }

        String classPath = String.join(File.pathSeparator, runtime.toString(), "producer.jar", "consumer.jar");
        Files.createDirectory(dir.resolve("empty"));
        assertBatchExit("", compileObserver(classPath, "sources/IterationObserver.java"));
        assertBatchExit("42\nnull\nfinished\nfinished\n", process("java", List.of("--limit-modules", "java.base", "-cp",
                classPath + File.pathSeparator + "observer", "IterationObserver")));

        String input = "sources/producer/Producer.ceylon";
        var missing = command("--library", "--source-root", "sources", "--out", "missing.jar", input);
        assertEquals(1, missing.exit, missing.err);
        assertTrue(missing.err.contains("requires the Iterator language runtime JAR"), missing.err);
        var wrongSource = Files.createDirectory(root.resolve("wrong")).resolve("Wrong.ceylon");
        Files.writeString(wrongSource, """
                shared class Wrong() satisfies Iterator<Integer?> {
                    shared actual String next() => "wrong";
                }
                """);
        var wrong = command("--library", "--source-root", "sources", "--out", "wrong.jar", "--language-runtime",
                runtime.toString(), wrongSource.toString());
        assertEquals(1, wrong.exit, wrong.err);
        assertTrue(wrong.err.contains("Wrong.ceylon:2:") && wrong.err.contains("next"), wrong.err);
        Files.writeString(wrongSource, """
                shared class Wrong() satisfies Iterator<Integer?> {
                    shared actual Integer next() => 42;
                }
                """);
        var narrowed = command("--library", "--source-root", "sources", "--out", "wrong.jar", "--language-runtime",
                runtime.toString(), wrongSource.toString());
        assertEquals(1, narrowed.exit, narrowed.err);
        assertTrue(narrowed.err.contains("Wrong.ceylon:2:") && narrowed.err.contains("exact Integer?|Finished"), narrowed.err);
        var incompatible = ClassFile.of().build(ClassDesc.of("ceylon.language.Iterator"), cls -> cls
                .withFlags(ClassFile.ACC_PUBLIC | ClassFile.ACC_INTERFACE | ClassFile.ACC_ABSTRACT)
                .withMethod("next", MethodTypeDesc.of(ConstantDescs.CD_String), ClassFile.ACC_PUBLIC | ClassFile.ACC_ABSTRACT, method -> {}));
        rewriteRuntime(runtime, dir.resolve("stale.jar"), "ceylon/language/Iterator.class", incompatible);
        var stale = command("--library", "--source-root", "sources", "--out", "refused.jar", "--language-runtime", "stale.jar", input);
        assertEquals(2, stale.exit, stale.err);
        assertTrue(stale.err.contains("entry fingerprint mismatch: ceylon/language/Iterator.class"), stale.err);
        var duplicate = command("--library", "--source-root", "sources", "--out", "duplicate.jar", "--language-runtime",
                runtime.toString(), "--java-dependency", runtime.toString(), input);
        assertEquals(2, duplicate.exit, duplicate.err);
        assertTrue(duplicate.err.contains("Reserved binary package: ceylon.language"), duplicate.err);
        var prior = Files.readAllBytes(dir.resolve("producer.jar"));
        var existing = command("--library", "--source-root", "sources", "--out", "producer.jar", "--language-runtime", "stale.jar", input);
        assertEquals(2, existing.exit, existing.err);
        assertArrayEquals(prior, Files.readAllBytes(dir.resolve("producer.jar")));
        for (var name : List.of("missing.jar", "wrong.jar", "refused.jar", "duplicate.jar")) assertFalse(Files.exists(dir.resolve(name)));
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
        stagePrivateCompilerLib();
        String expected;
        try(var in=getClass().getResourceAsStream("/programs/streams/success.ceylon")){fixture(new String(in.readAllBytes(),StandardCharsets.UTF_8));}
        try(var in=getClass().getResourceAsStream("/programs/streams/expected.txt")){expected=new String(in.readAllBytes(),StandardCharsets.UTF_8).replace("\r\n","\n");}
        var compiled=compile();assertEquals(0,compiled.exit,compiled.err);assertEquals("",compiled.err);
        var sourceMap=Files.readString(dir.resolve("app/source-map.tsv"));
        for(int line:List.of(199,209,216,226,233,249,262,295,298,302,379,409,445,477,534,567,571,578,651,674,1226,1228,1241))assertTrue(sourceMap.contains("/Iterable.ceylon\t"+line+"\t"),sourceMap);
        assertTrue(Files.readString(dir.resolve("app/src/org/eclipse/ceylon/fenix/generated/Program.java")).contains("private static final class $producer"));
        var run=process("java",List.of("--limit-modules","java.base","-cp","app/classes","org.eclipse.ceylon.fenix.generated.Program"));
        assertEquals(0,run.exit,run.err);assertEquals("",run.err);assertEquals(expected,run.out);
        var deps=process("jdeps",List.of("--print-module-deps","app/classes"));assertEquals(0,deps.exit,deps.err);assertEquals("java.base\n",deps.out);
        assertEquals(0,process("jar",List.of("--create","--file","app.jar","--main-class","org.eclipse.ceylon.fenix.generated.Program","-C","app/classes",".")).exit);
        var jar=process("java",List.of("--limit-modules","java.base","-jar","app.jar"));assertEquals(0,jar.exit,jar.err);assertEquals("",jar.err);assertEquals(expected,jar.out);
        var files=new TreeMap<Path,byte[]>();try(var paths=Files.walk(dir.resolve("app"))){for(var path:paths.filter(Files::isRegularFile).toList())files.put(path,Files.readAllBytes(path));}
        var old=compile();assertEquals(2,old.exit,old.err);assertEquals("",old.out);for(var e:files.entrySet())assertArrayEquals(e.getValue(),Files.readAllBytes(e.getKey()));
        try(var paths=Files.walk(dir.resolve("app"))){assertEquals(files.keySet(),new TreeSet<>(paths.filter(Files::isRegularFile).toList()));}
        fixture("""
            class Cursor() satisfies Iterator<Integer>{shared actual Integer|Finished next()=>finished;}
            class Values() satisfies {Integer*}{shared actual Iterator<Integer> iterator()=>Cursor();}
            shared void run(){print(Values().map((Integer n)=>n.string).longerThan(-1));if(exists n=Values().last){print(n);}else{print("absent");}}
            """);
        var selected=command("--out","selected","--entry","run","test.ceylon");assertEquals(0,selected.exit,selected.err);assertEquals("",selected.err);
        var selectedMap=Files.readString(dir.resolve("selected/source-map.tsv"));
        for(int line:List.of(199,209,233,249,379,409))assertTrue(selectedMap.contains("/Iterable.ceylon\t"+line+"\t"),selectedMap);
        for(int line:List.of(197,216,226,262,445,477,528,529,534,567,651,674,958,1226,1228,1241))assertFalse(selectedMap.contains("/Iterable.ceylon\t"+line+"\t"),selectedMap);
        var selectedRun=process("java",List.of("--limit-modules","java.base","-cp","selected/classes","org.eclipse.ceylon.fenix.generated.Program"));
        assertEquals(0,selectedRun.exit,selectedRun.err);assertEquals("",selectedRun.err);assertEquals("true\nabsent\n",selectedRun.out);
        fixture(BROKEN_TEXT_STREAM);
        var broken=command("--out","broken-embedded","--entry","run","test.ceylon");
        assertEquals(0,broken.exit,broken.err);
        assertTrue(Files.isRegularFile(dir.resolve("broken-embedded/classes/ceylon/language/AssertionError.class")));
        var brokenSource=Files.readString(dir.resolve("broken-embedded/src/org/eclipse/ceylon/fenix/generated/Program.java"));
        assertFalse(brokenSource.contains("ceylon.language.Integer."),brokenSource);
        assertFalse(brokenSource.contains("org.eclipse.ceylon.fenix.runtime.NumericValue"),brokenSource);
        assertStreamAssertionProcess("broken-embedded/classes", FIRST_ASSERTION);
        fixture(BROKEN_SEQUENCE_STREAM);
        var brokenSnapshot=command("--out","broken-embedded-sequence","--entry","snapshot","test.ceylon");
        assertEquals(0,brokenSnapshot.exit,brokenSnapshot.err);
        assertTrue(Files.isRegularFile(dir.resolve("broken-embedded-sequence/classes/ceylon/language/AssertionError.class")));
        assertStreamAssertionProcess("broken-embedded-sequence/classes", SEQUENCE_ASSERTION);
        assertStreamRejections(List.of(
                new Refusal("void guard({Integer?*} stream){value filtered={for(n in stream) if(is Integer n) n};}", "single Boolean or positive exists")));
        assertStreamRejections(List.of(
                new Refusal("void mapper({Integer*} stream){stream.map<String>((String s)=>s);}", "not assignable"),
                new Refusal("void sequence({Integer*} stream){[Integer+] exact=stream.sequence();}", "not assignable")));
        assertStreamRejections(List.of(
                new Refusal("void search({String?*} stream){value found=stream.find;found((String? text)=>true);}", "value carrier"),
                new Refusal("void result({Integer*} stream){{Integer?*} wide=stream.map((Integer n)=>n);}", "exactly matching"),
                new Refusal("void callable({Integer*} stream){value map=stream.map<Integer?>;value callback=(Integer n)=>n;map(callback);}", "value carrier"),
                new Refusal("Integer mapped({Integer*} stream)=>let ({String?*} wide=stream.map<String>((Integer n)=>n.string)) wide.size;", "exactly matching"),
                new Refusal("void reductionTest(String|Integer|Null input){if(is Object input){print(\"wide\");}}", "exact admitted union case"),
                new Refusal("void reduction({Integer+} stream){value operation=stream.reduce<String|Float>;}", "Unsupported JVM scalar type"),
                new Refusal("void replacement({Integer|String|Null*} input){input.defaultNullElements<Float>(0.0);}", "Unsupported JVM scalar type"),
                new Refusal("void accept(Iterator<String?> cursor){} void argument(Iterator<String> cursor){value call=accept;call(cursor);}", "exactly matching"),
                new Refusal("{Integer?*} widened({Integer+} source)=>source;", "exactly matching"),
                new Refusal("void arrayRefinement({Integer*} input){value array=Array(input);array.each((Integer item){print(item);});}", "Array supports empty, size and iterator")));
        Path checker = lib.resolve("typechecker-0.1.0.jar");
        Path original = Files.copy(checker, dir.resolve("intact-checker.jar"));
        for (var pin : List.of("Iterator", "Iterable", "Array", "ArraySequence")) {
            Files.copy(original, checker, StandardCopyOption.REPLACE_EXISTING);
            try (var archive = FileSystems.newFileSystem(checker)) {
                var entry = archive.getPath("/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/" + pin + ".ceylon");
                if (pin.equals("Iterator")) {
                    Files.delete(entry);
                } else {
                    var bytes = Files.readAllBytes(entry);
                    bytes[0] ^= 1;
                    Files.write(entry, bytes);
                }
            }
            fixture("shared void run(){}");
            var failed = launch("--out", "broken" + pin, "--entry", "run", "test.ceylon");
            assertEquals(3, failed.exit, failed.err);
            assertEquals("", failed.out);
            assertTrue(failed.err.contains(pin + ".ceylon"), failed.err);
            assertFalse(Files.exists(dir.resolve("broken" + pin)));
        }
    }
    @Test void isolatedDistributionCompileRunJdepsAndJar() throws Exception {
        stagePrivateCompilerLib();
        try (var in = getClass().getResourceAsStream("/programs/text-predicates/candidate/app/run.ceylon")) {
            fixture(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        }
        var result = compile(); assertEquals(0, result.exit, result.err); assertEquals("", result.err);
        assertTrue(result.out.contains("org.eclipse.ceylon.fenix.generated.Program"));
        var run = process("java", List.of("--class-path", "app/classes", "org.eclipse.ceylon.fenix.generated.Program"));
        assertEquals(0, run.exit, run.err); assertEquals("", run.err); try (var in = getClass().getResourceAsStream("/programs/text-predicates/candidate.expected.txt")) {
            assertEquals(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).replace("\r\n", "\n"), run.out);
        }
        var deps = process("jdeps", List.of("--print-module-deps", "app/classes"));
        assertEquals(0, deps.exit, deps.err); assertEquals("java.base\n", deps.out);
        assertEquals(0, process("jar", List.of("--create", "--file", "app.jar", "--main-class",
                "org.eclipse.ceylon.fenix.generated.Program", "-C", "app/classes", ".")).exit);
        var jar = process("java", List.of("--limit-modules", "java.base", "-jar", "app.jar"));
        assertEquals(0, jar.exit, jar.err); assertEquals("", jar.err); assertEquals(run.out, jar.out);
        String sourceMap = Files.readString(dir.resolve("app/source-map.tsv"));
        assertTrue(sourceMap.contains("test.ceylon"));
        assertTrue(sourceMap.lines().anyMatch(line -> line.contains("/Finished.ceylon\t21\t")), sourceMap);
        assertTrue(Files.exists(dir.resolve("app/src/org/eclipse/ceylon/fenix/generated/Program.java")));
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
        var sourceArguments = firstAccessSourceArguments("first-access", List.of("app/run.ceylon", "lib/values.ceylon", "base/seed.ceylon"));
        var arguments = new ArrayList<>(List.of("--out", "values"));
        arguments.addAll(sourceArguments);
        var result = launchWithCache(arguments.toArray(String[]::new));
        assertEquals(0, result.exit, result.err);
        assertEquals("", result.err);
        var main = "org.eclipse.ceylon.fenix.generated.Program";
        var run = process("java", List.of("--limit-modules", "java.base", "-cp", "values/classes", main));
        assertEquals(0, run.exit, run.err);
        assertEquals("", run.err);
        assertEquals("""
                start
                seed
                store
                true
                true
                computed
                computed
                computed
                computed
                null-attempt
                fallback
                fallback
                """, run.out);
        assertTrue(Files.isRegularFile(dir.resolve("values/classes/META-INF/ceylon-language-LICENSE")));
        assertTrue(Files.readString(dir.resolve("values/initialization-error-source-map.tsv"))
                .contains("ceylon/language/InitializationError.ceylon\t21\t17"));
        var sourceMap = Files.readString(dir.resolve("values/source-map.tsv"));
        assertTrue(sourceMap.lines().anyMatch(line -> line.contains("values.ceylon\t3\t")), sourceMap);

        var classes = dir.resolve("values/classes");
        assertFalse(Files.exists(classes.resolve("ceylon/language/Integer.class")));
        var urls = new URL[] {classes.toUri().toURL()};
        var saved = System.out;
        var captured = new ByteArrayOutputStream();
        try (var output = new PrintStream(captured, true, StandardCharsets.UTF_8);
             var first = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader());
             var second = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader())) {
            System.setOut(output);
            var program = Class.forName(main, true, first);
            var secondProgram = Class.forName(main, true, second);
            assertEquals("", captured.toString(StandardCharsets.UTF_8));
            var firstValue = raceFirstAccess(accessor(program, "stored"));
            assertEquals("seed", observableText(firstValue));
            var secondRead = accessor(secondProgram, "stored");
            var secondValue = secondRead.invoke(null);
            assertSame(secondValue, secondRead.invoke(null));
            assertNotSame(firstValue, secondValue);
            assertSame(first, firstValue.getClass().getClassLoader());
            assertSame(second, secondValue.getClass().getClassLoader());
            assertFirstAccessFailures(program, first);
            assertSame(firstValue, accessor(program, "stored").invoke(null));
        } finally {
            System.setOut(saved);
        }
        assertEquals("seed\nstore\nseed\nstore\nfail-attempt\naa-attempt\nbb-attempt\n",
                captured.toString(StandardCharsets.UTF_8).replace("\r\n", "\n"));

        var finished = dir.resolve("finished.jar");
        var boxed = upstreamLanguageJar();
        copyRuntimeFixture(finished);
        for (var runtime : List.of(finished, boxed)) {
            boolean hasAssertionError = runtime.equals(boxed);
            String destination = hasAssertionError ? "with-boxed" : "with-finished";
            arguments = new ArrayList<>(List.of("--out", destination));
            arguments.addAll(hasAssertionError ? upstreamRuntimeOptions(runtime) : List.of("--language-runtime", runtime.toString()));
            arguments.addAll(sourceArguments);
            var linked = command(arguments.toArray(String[]::new));
            assertEquals(0, linked.exit, linked.err);
            var linkedClasses = dir.resolve(destination).resolve("classes");
            assertEquals(!hasAssertionError, Files.exists(linkedClasses.resolve("ceylon/language/AssertionError.class")));
            try (var library = new URLClassLoader(hasAssertionError ? upstreamRuntimeUrls(runtime) : new URL[] {runtime.toUri().toURL()}, ClassLoader.getPlatformClassLoader());
                 var consumer = new URLClassLoader(new URL[] {linkedClasses.toUri().toURL()}, library);
                 var output = new PrintStream(captured, true, StandardCharsets.UTF_8)) {
                captured.reset();
                System.setOut(output);
                assertFirstAccessFailures(Class.forName(main, true, consumer), hasAssertionError ? library : consumer);
            } finally {
                System.setOut(saved);
            }
            assertEquals("fail-attempt\naa-attempt\nbb-attempt\n",
                    captured.toString(StandardCharsets.UTF_8).replace("\r\n", "\n"));
        }
        var generated = dir.resolve("values/src/org/eclipse/ceylon/fenix/generated/Program.java");
        var before = Files.readAllBytes(generated);
        arguments = new ArrayList<>(List.of("--out", "values"));
        arguments.addAll(sourceArguments);
        var existing = command(arguments.toArray(String[]::new));
        assertEquals(2, existing.exit, existing.err);
        assertTrue(existing.err.contains("FileAlreadyExistsException"), existing.err);
        assertArrayEquals(before, Files.readAllBytes(generated));
    }
    @Test void ordinaryObjectFirstAccessSharesValueFailureAndLoaderOwnership() throws Exception {
        var sourceArguments = firstAccessSourceArguments("first-access-objects",
                List.of("app/run.ceylon", "cache/cache.ceylon", "store/objects.ceylon"));
        var arguments = new ArrayList<>(List.of("--out", "objects"));
        arguments.addAll(sourceArguments);
        var result = launchWithCache(arguments.toArray(String[]::new));
        assertEquals(0, result.exit, result.err);
        assertEquals("", result.err);
        String main = "org.eclipse.ceylon.fenix.generated.Program";
        var run = process("java", List.of("--limit-modules", "java.base", "-cp", "objects/classes", main));
        assertEquals(0, run.exit, run.err);
        assertEquals("", run.err);
        assertEquals("start\nvalue\nstore\ndata\ntrue\n", run.out);
        var sourceMap = Files.readString(dir.resolve("objects/source-map.tsv")).replace('\\', '/');
        for (var point : List.of("store/objects.ceylon\t3\t5", "store/objects.ceylon\t4\t19",
                "cache/cache.ceylon\t2\t", "app/run.ceylon\t6\t"))
            assertTrue(sourceMap.contains(point), point + "\n" + sourceMap);
        var classes = dir.resolve("objects/classes");
        var urls = new URL[] {classes.toUri().toURL()};
        var saved = System.out;
        var captured = new ByteArrayOutputStream();
        try (var output = new PrintStream(captured, true, StandardCharsets.UTF_8);
             var first = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader());
             var second = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader())) {
            System.setOut(output);
            var program = Class.forName(main, true, first);
            var secondProgram = Class.forName(main, true, second);
            var store = accessor(program, "store");
            var storeInSecond = accessor(secondProgram, "store");
            assertEquals("", captured.toString(StandardCharsets.UTF_8));
            var firstValue = raceFirstAccess(store);
            var secondValue = storeInSecond.invoke(null);
            assertSame(secondValue, storeInSecond.invoke(null));
            assertNotSame(firstValue, secondValue);
            assertSame(first, firstValue.getClass().getClassLoader());
            assertSame(second, secondValue.getClass().getClassLoader());
            for (var value : List.of(firstValue, secondValue)) {
                var methods = Arrays.stream(value.getClass().getDeclaredMethods())
                        .filter(method -> !java.lang.reflect.Modifier.isStatic(method.getModifiers())).toList();
                assertEquals(2, methods.size());
                for (var method : methods) method.setAccessible(true);
                var label = methods.getFirst().invoke(value);
                assertSame(label, methods.getLast().invoke(value));
                assertEquals("data", observableText(label));
            }

            var value = accessor(program, "cyclic");
            var object = accessor(program, "recursive");
            var cycle = invocationCause(value);
            assertCycle(cycle, "cyclic", first, first);
            assertSame(cycle, invocationCause(object));
            assertSame(cycle, invocationCause(value));
            assertSame(cycle, invocationCause(object));
            var failed = accessor(program, "failed");
            var broken = accessor(program, "broken");
            var failure = invocationCause(failed);
            assertInstanceOf(ArithmeticException.class, failure);
            assertEquals("/ by zero", failure.getMessage());
            assertSame(failure, invocationCause(broken));
            assertSame(failure, invocationCause(failed));
            assertSame(failure, invocationCause(broken));
            assertSame(firstValue, store.invoke(null));
            var recursive = accessor(secondProgram, "recursive");
            var cycleInSecond = invocationCause(recursive);
            assertCycle(cycleInSecond, "recursive", second, second);
            assertSame(cycleInSecond, invocationCause(accessor(secondProgram, "cyclic")));
            assertSame(cycleInSecond, invocationCause(recursive));
        } finally {
            System.setOut(saved);
        }
        assertEquals("store\nstore\nvalue-attempt\nobject-attempt\nbroken-attempt\nobject-attempt\nvalue-attempt\n",
                captured.toString(StandardCharsets.UTF_8).replace("\r\n", "\n"));

        var generated = dir.resolve("objects/src/org/eclipse/ceylon/fenix/generated/Program.java");
        var before = Files.readAllBytes(generated);
        var existing = command(arguments.toArray(String[]::new));
        assertEquals(2, existing.exit, existing.err);
        assertTrue(existing.err.contains("FileAlreadyExistsException"), existing.err);
        assertArrayEquals(before, Files.readAllBytes(generated));

        fixture("""
                Integer readAgain() => repeats.number;
                object repeats {
                    print("object-only");
                    shared Integer number = readAgain();
                }
                shared void run() {}
                """);
        var finished = dir.resolve("finished.jar");
        var boxed = upstreamLanguageJar();
        copyRuntimeFixture(finished);
        for (var mode : List.of("embedded", "finished", "boxed")) {
            arguments = new ArrayList<>(List.of("--out", mode, "--entry", "run"));
            boolean linked = !mode.equals("embedded");
            var runtime = mode.equals("boxed") ? boxed : finished;
            var upstream = mode.equals("boxed");
            if (linked) arguments.addAll(upstream ? upstreamRuntimeOptions(runtime) : List.of("--language-runtime", runtime.toString()));
            arguments.add("test.ceylon");
            var compiled = command(arguments.toArray(String[]::new));
            assertEquals(0, compiled.exit, compiled.err);
            var emitted = dir.resolve(mode).resolve("classes");
            assertEquals(!upstream, Files.isRegularFile(emitted.resolve("ceylon/language/InitializationError.class")));
            assertEquals(!mode.equals("boxed"), Files.exists(emitted.resolve("ceylon/language/AssertionError.class")));
            try (var library = new URLClassLoader(upstream ? upstreamRuntimeUrls(runtime) : linked ? new URL[] {runtime.toUri().toURL()} : new URL[0],
                         ClassLoader.getPlatformClassLoader());
                 var consumer = new URLClassLoader(new URL[] {emitted.toUri().toURL()}, library);
                 var output = new PrintStream(captured, true, StandardCharsets.UTF_8)) {
                captured.reset();
                System.setOut(output);
                var repeats = accessor(Class.forName(main, true, consumer), "repeats");
                assertEquals("", captured.toString(StandardCharsets.UTF_8));
                var cycle = invocationCause(repeats);
                assertCycle(cycle, "repeats", upstream ? library : consumer, upstream ? library : consumer);
                assertSame(cycle, invocationCause(repeats));
            } finally {
                System.setOut(saved);
            }
            assertEquals("object-only\n", captured.toString(StandardCharsets.UTF_8).replace("\r\n", "\n"));
        }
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
    private static void assertCycle(Throwable cycle, String declaration, ClassLoader owner, ClassLoader assertionOwner) {
        assertEquals("ceylon.language.InitializationError", cycle.getClass().getName());
        assertSame(owner, cycle.getClass().getClassLoader());
        assertEquals("ceylon.language.AssertionError", cycle.getClass().getSuperclass().getName());
        assertSame(assertionOwner, cycle.getClass().getSuperclass().getClassLoader());
        assertEquals("Cyclic initialization trying to read the value of '" + declaration + "' before it was set", cycle.getMessage());
    }
    private static Throwable invocationCause(java.lang.reflect.Method method) {
        return assertThrows(java.lang.reflect.InvocationTargetException.class, () -> method.invoke(null)).getCause();
    }
    @Test void sourceLibraryMatchesPinnedDeclarationAndSeparateConsumer() throws Exception {
        var fixture = Files.createDirectory(dir.resolve("source-library"));
        try (var input = getClass().getResourceAsStream("/programs/source-library/candidate-inputs.tsv")) {
            byte[] manifest = input.readAllBytes();
            assertEquals("66e319521e53795be6df261d712b8980a2a7db97c3ca2858d5fb8f968eb26ad2", sha256(manifest));
            for (var line : new String(manifest, StandardCharsets.UTF_8).lines().toList()) {
                var pin = line.split("\t", -1);
                try (var resource = getClass().getResourceAsStream("/programs/source-library/" + pin[2])) {
                    byte[] bytes = resource.readAllBytes();
                    assertEquals(Integer.parseInt(pin[1]), bytes.length, pin[2]);
                    assertEquals(pin[0], sha256(bytes), pin[2]);
                    var path = fixture.resolve(pin[2]);
                    Files.createDirectories(path.getParent());
                    Files.write(path, bytes);
                }
            }
        }
        var oracle = Files.readString(fixture.resolve("oracle.txt")).replace("\r\n", "\n");
        String sourceRoot = "source-library/ceylon";
        String port = sourceRoot + "/api/Port.ceylon", channel = sourceRoot + "/impl/Channel.ceylon";
        var library = launchWithCache("--library", "--out", "library.jar", "--source-root", sourceRoot, channel, port);
        assertEquals(0, library.exit, library.err);
        assertEquals("", library.err);
        assertTrue(library.out.contains("library.jar"), library.out);
        assertFalse(library.out.contains("main class"), library.out);
        var application = command("--out", "application", "--source-root", sourceRoot, "--entry", "client::run",
                sourceRoot + "/client/run.ceylon", channel, port);
        assertEquals(0, application.exit, application.err);
        assertEquals("", application.err);
        var appRun = process("java", List.of("--limit-modules", "java.base", "-cp", "application/classes",
                "org.eclipse.ceylon.fenix.generated.Program"));
        assertEquals(new Run(0, oracle, ""), appRun);

        String observer = """
                public final class LoaderConsumer {
                    public static Object object() { return impl.defaults_.get_(); }
                    public static Object installed() { return impl.installed_.get_(); }
                    public static Object seed() { return impl.defaults_.get_().getSeed(); }
                }
                """;
        Files.writeString(dir.resolve("LoaderConsumer.java"), observer);
        var compiled = process("javac", List.of("--release", "25", "-proc:none", "-cp", "library.jar",
                "-d", "consumer-classes", "source-library/client/Consumer.java", "LoaderConsumer.java"));
        assertEquals(new Run(0, "", ""), compiled);
        var javaRun = process("java", List.of("--limit-modules", "java.base", "-cp",
                "consumer-classes" + File.pathSeparator + "library.jar", "Consumer"));
        assertEquals(new Run(0, oracle, ""), javaRun);
        verifySourceLibraryAbi(fixture);
        verifyLibraryDefiningLoader();

        var archive = dir.resolve("library.jar");
        var bytes = Files.readAllBytes(archive);
        var existing = command("--library", "--out", "library.jar", "--source-root", sourceRoot, channel, port);
        assertEquals(2, existing.exit, existing.err);
        assertTrue(existing.err.contains("FileAlreadyExistsException"), existing.err);
        assertArrayEquals(bytes, Files.readAllBytes(archive));
        for (var args : List.of(
                new String[]{"--library", "--entry", "run"},
                new String[]{"--library", "--language-runtime", "library.jar"},
                new String[]{"--library", "--java-dependency", "missing.jar"})) {
            var command = new ArrayList<>(List.of("--out", "refused.jar", "--source-root", sourceRoot));
            command.addAll(List.of(args));
            command.addAll(List.of(channel, port));
            var refused = command(command.toArray(String[]::new));
            assertEquals(2, refused.exit, refused.err);
            assertFalse(Files.exists(dir.resolve("refused.jar")));
        }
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
            var expectedInventory = new TreeSet<>(Set.of("ceylon/language/InitializationError.class",
                    "ceylon/language/AssertionError.class", "impl/$FirstAccess.class"));
            for (var entry : expected.entrySet()) {
                var binary = entry.getKey();
                var classPath = binary.replace('.', '/') + ".class";
                expectedInventory.add(classPath);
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
            assertEquals(expectedInventory, inventory);
            assertNotNull(jar.getJarEntry("META-INF/ceylon-language-LICENSE"));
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
        var library = new URL[] {dir.resolve("library.jar").toUri().toURL()};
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
        try (var in = getClass().getResourceAsStream("/programs/generic-abstract-superclass/run.ceylon")) {
            fixture(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        var result = compileWithCache();
        assertEquals(0, result.exit, result.err);
        assertEquals("", result.err);
        var run = process("java", List.of("--limit-modules", "java.base", "-cp", "app/classes",
                "org.eclipse.ceylon.fenix.generated.Program"));
        assertEquals(0, run.exit, run.err);
        assertEquals("", run.err);
        assertEquals("""
                super-arg
                parent-init
                child-init
                true
                true
                choose-candidate
                true
                choose-other
                true
                true
                choose-other
                true
                """, run.out);

        fixture("""
                abstract class Parent<T>() {}
                class Child() extends Parent<Integer>() {}
                shared void run() {}
                """);
        var rejected = command("--out", "rejected", "--entry", "run", "test.ceylon");
        assertEquals(1, rejected.exit, rejected.err);
        assertEquals("", rejected.out);
        assertTrue(rejected.err.matches("(?s).*test\\.ceylon:2:[1-9][0-9]*: error: Generic arguments require non-null admitted source references.*"),
                rejected.err);
        assertFalse(Files.exists(dir.resolve("rejected")));
    }
    @Test void isolatedComparisonUnitAndRejectedPublication() throws Exception {
        try (var in = getClass().getResourceAsStream("/programs/comparison/run.ceylon")) {
            fixture(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }
        var result = compileWithCache(); assertEquals(0, result.exit, result.err); assertEquals("", result.err);
        String expected;
        try (var in = getClass().getResourceAsStream("/programs/comparison/expected.txt")) {
            expected = new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
        var run = process("java", List.of("--limit-modules", "java.base", "-cp", "app/classes", "org.eclipse.ceylon.fenix.generated.Program"));
        assertEquals(0, run.exit, run.err); assertEquals("", run.err); assertEquals(expected, run.out);
        var deps = process("jdeps", List.of("--print-module-deps", "app/classes"));
        assertEquals(0, deps.exit, deps.err); assertEquals("java.base\n", deps.out);
        assertEquals(0, process("jar", List.of("--create", "--file", "app.jar", "--main-class",
                "org.eclipse.ceylon.fenix.generated.Program", "-C", "app/classes", ".")).exit);
        var jar = process("java", List.of("--limit-modules", "java.base", "-jar", "app.jar"));
        assertEquals(0, jar.exit, jar.err); assertEquals("", jar.err); assertEquals(expected, jar.out);
        var before = new TreeMap<String, String>();
        try (var files = Files.walk(dir.resolve("app"))) {
            for (var file : files.filter(Files::isRegularFile).toList())
                before.put(dir.resolve("app").relativize(file).toString(), Base64.getEncoder().encodeToString(Files.readAllBytes(file)));
        }
        fixture("String mark(){print(1);return \"x\";} abstract class Signal(shared actual String string) of stop {} "
                + "object stop extends Signal(mark()){} shared void run(){}");
        for (String output : List.of("rejected", "app")) {
            var rejected = command("--out", output, "--entry", "run", "test.ceylon");
            assertEquals(output.equals("app") ? 2 : 1, rejected.exit, rejected.err); assertEquals("", rejected.out);
            if (output.equals("app")) assertTrue(rejected.err.contains("FileAlreadyExistsException"), rejected.err);
            else assertTrue(rejected.err.contains("test.ceylon:1:") && rejected.err.contains("plain String literal"), rejected.err);
        }
        assertFalse(Files.exists(dir.resolve("rejected")));
        var after = new TreeMap<String, String>();
        try (var files = Files.walk(dir.resolve("app"))) {
            for (var file : files.filter(Files::isRegularFile).toList())
                after.put(dir.resolve("app").relativize(file).toString(), Base64.getEncoder().encodeToString(Files.readAllBytes(file)));
        }
        assertEquals(before, after);
    }
    @Test void isolatedComparableUnitAndRejectedPublication() throws Exception {
        try (var in = getClass().getResourceAsStream("/programs/comparable/run.ceylon")) {
            String base=new String(in.readAllBytes(), StandardCharsets.UTF_8);
            try(var numeric=getClass().getResourceAsStream("/programs/practical-numbers/run.ceylon")) {
                String number=new String(numeric.readAllBytes(),StandardCharsets.UTF_8).replace("import ceylon.language { add=plus, multiply=times }","")
                    .replace("shared void run() {","void practicalRun() {");
                try(var protocol=getClass().getResourceAsStream("/programs/protocols/run.ceylon")) {
                    String source=new String(protocol.readAllBytes(),StandardCharsets.UTF_8).replace("shared void run() {","void protocolRun() {")
                        .replace("class Whole", "class ProtocolWhole").replace("Whole", "ProtocolWhole").replace("ProtocolProtocolWhole","ProtocolWhole");
                    fixture(base.replace("shared void run() {","shared void run() { practicalRun(); protocolRun();")+number+source);
                }
            }
        }
        var result = compileWithCache(); assertEquals(0, result.exit, result.err); assertEquals("", result.err);
        String expected;
        try (var in = getClass().getResourceAsStream("/programs/comparable/expected.txt")) {
            expected = new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
        try(var numeric=getClass().getResourceAsStream("/programs/practical-numbers/expected.txt")) {
            try(var protocol=getClass().getResourceAsStream("/programs/protocols/expected.txt")) {
                expected=new String(numeric.readAllBytes(),StandardCharsets.UTF_8).replace("\r\n","\n")
                    +new String(protocol.readAllBytes(),StandardCharsets.UTF_8).replace("\r\n","\n")+expected;
            }
        }
        String map=Files.readString(dir.resolve("app/source-map.tsv"));
        for(String file:List.of("byIncreasing","byDecreasing"))for(int line:List.of(27,44)) assertTrue(map.contains("/"+file+".ceylon\t"+line+"\t"),map);
        assertTrue(map.contains("/functions.ceylon\t13\t"),map);
        for(int line:List.of(78,79,94)) assertTrue(map.contains("/Enumerable.ceylon\t"+line+"\t"),map);
        for(int line:List.of(76,77,79,80,81,83,96)) assertTrue(map.contains("/Integral.ceylon\t"+line+"\t"),map);
        for(int line:List.of(77,83)) assertTrue(map.contains("/Binary.ceylon\t"+line+"\t"),map);
        assertTrue(Files.readString(dir.resolve("app/native-origins.tsv")).contains("ceylon.language.Byte\tlanguage/runtime/ceylon/language/Byte.java"));
        for(String file:List.of("plus","times")) assertTrue(map.contains("/"+file+".ceylon\t17\t"),map);
        assertTrue(map.contains("/Invertible.ceylon\t43\t"),map);
        for(int line:List.of(47,48,49,61,62,63,110,111,112,113)) assertTrue(map.contains("/Number.ceylon\t"+line+"\t"),map);
        for(int line:List.of(37,38,39,40,44)) assertTrue(map.contains("/comparing.ceylon\t"+line+"\t"),map);
        var run = process("java", List.of("--limit-modules", "java.base", "-cp", "app/classes", "org.eclipse.ceylon.fenix.generated.Program"));
        assertEquals(0, run.exit, run.err); assertEquals("", run.err); assertEquals(expected, run.out);
        var deps = process("jdeps", List.of("--print-module-deps", "app/classes"));
        assertEquals(0, deps.exit, deps.err); assertEquals("java.base\n", deps.out);
        assertEquals(0, process("jar", List.of("--create", "--file", "app.jar", "--main-class",
                "org.eclipse.ceylon.fenix.generated.Program", "-C", "app/classes", ".")).exit);
        var jar = process("java", List.of("--limit-modules", "java.base", "-jar", "app.jar"));
        assertEquals(0, jar.exit, jar.err); assertEquals("", jar.err); assertEquals(expected, jar.out);
        var before = new TreeMap<String, String>();
        try (var files = Files.walk(dir.resolve("app"))) {
            for (var file : files.filter(Files::isRegularFile).toList())
                before.put(dir.resolve("app").relativize(file).toString(), Base64.getEncoder().encodeToString(Files.readAllBytes(file)));
        }
        fixture("class Rank() satisfies Comparable<Rank>{shared actual Comparison compare(Rank x)=>equal;} "
                + "class Foreign() satisfies Comparable<Rank>{shared actual Comparison compare(Rank x)=>equal;} shared void run(){}");
        Files.writeString(dir.resolve("valid.ceylon"), "void valid(){}");
        for (String output : List.of("rejected", "app")) {
            var rejected = command("--out", output, "--entry", "run", "valid.ceylon", "test.ceylon");
            assertEquals(output.equals("app") ? 2 : 1, rejected.exit, rejected.err); assertEquals("", rejected.out);
            if (output.equals("app")) assertTrue(rejected.err.contains("FileAlreadyExistsException"), rejected.err);
            else assertTrue(rejected.err.contains("test.ceylon:1:") && rejected.err.contains("direct self-application"), rejected.err);
        }
        assertFalse(Files.exists(dir.resolve("rejected")));
        var after = new TreeMap<String, String>();
        try (var files = Files.walk(dir.resolve("app"))) {
            for (var file : files.filter(Files::isRegularFile).toList())
                after.put(dir.resolve("app").relativize(file).toString(), Base64.getEncoder().encodeToString(Files.readAllBytes(file)));
        }
        assertEquals(before, after);
        assertGroupedApplicationRejections("ordering-checking", List.of(
                new Refusal("class Rank() satisfies Comparable<Rank>{shared actual Comparison compare(Rank x)=>equal;} String wrong(Rank x)=>\"x\";shared void run(){byIncreasing<Rank,Rank>(wrong);}",
                        "argument must be assignable to parameter 'comparable' of 'byIncreasing'"),
                new Refusal("shared void run(){times<Boolean>(true,false);}",
                        "type parameter 'Value' of declaration 'times' has argument 'Boolean' which is not assignable"),
                new Refusal("Boolean wrong(String x,String y)=>true;shared void run(){comparing<String>(wrong);}",
                        "argument must be assignable to variadic parameter 'comparators' of 'comparing'")));
        assertGroupedApplicationRejections("ordering-lowering", List.of(
                new Refusal("String key(String x)=>x;shared void run(){byIncreasing<String,String>(key);}",
                        "Ordering calls require an exact concrete original Comparable self-application"),
                new Refusal("shared void run(){plus<String>(\"a\",\"b\");}",
                        "Arithmetic calls require an exact concrete source self-application"),
                new Refusal("interface Label{}class Row() satisfies Label{}Comparison wide(Label x,Label y)=>equal;shared void run(){comparing<Row>(wide);}",
                        "Unsupported value carrier for scalar consumption: Callable"),
                new Refusal("interface Named{}class Row() satisfies Named{}class Rank() satisfies Comparable<Rank>{shared actual Comparison compare(Rank x)=>equal;} Rank wide(Named x)=>Rank();shared void run(){byIncreasing<Row,Rank>(wide);}",
                        "Unsupported value carrier for scalar consumption: Callable")));

    }
    @Test void sourceFailuresAndEntryFailures() throws Exception {
        for (var text : List.of("shared void run() { absent(); }", "shared void run() { print([1,2]); }",
                "shared void run() { value [x,y]=[1,2]; }", "void run() {}", "shared Integer run()=>1;",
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
        fixture("class Plain() {} shared void run(){print(Plain().string);}");
        var plainString=command("--out","plain-rejected","--entry","run","test.ceylon");
        assertEquals(1,plainString.exit,plainString.err);assertEquals("",plainString.out);
        assertTrue(plainString.err.matches("(?s).*test\\.ceylon:1:[1-9][0-9]*: error: Object\\.string requires an executable refinement on the receiver.*"),plainString.err);
        assertFalse(Files.exists(dir.resolve("plain-rejected")));
        String floats=String.join(",",java.util.stream.IntStream.range(0,128).mapToObj(i->"Float p"+i).toList());
        String mixed=String.join(",",java.util.stream.IntStream.range(0,126).mapToObj(i->"Float p"+i).toList())+",Integer whole,Boolean flag";
        assertGroupedApplicationRejections("wide", List.of(floats, mixed).stream()
                .map(parameters -> new Refusal("class Wide(" + parameters + "){} shared void run(){}",
                        "Constructor exceeds JVM parameter-slot limit")).toList());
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
            var executed = process("java", List.of("-cp", app + "/classes" + File.pathSeparator + input,
                    "org.eclipse.ceylon.fenix.generated.Program"));
            assertEquals(0, executed.exit, executed.err); assertEquals("42\n", executed.out);
            assertFalse(Files.exists(marker), "Explicit dependency processor ran during application execution");
            var missing = process("java", List.of("-cp", app + "/classes", "org.eclipse.ceylon.fenix.generated.Program"));
            assertNotEquals(0, missing.exit); assertTrue(missing.err.contains("NoClassDefFoundError"), missing.err);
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
        assertEquals(0, command("--help").exit);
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
    @Test void omittedDefaultConstructorArgumentIsExitOne() throws Exception {
        omittedDefaultIsExitOne("class Box(shared String name=\"x\") {}", "Box();");
    }
    @Test void omittedDefaultInstanceArgumentIsExitOne() throws Exception {
        omittedDefaultIsExitOne("class Box(){shared void call(String s=\"x\") {}}", "Box().call();");
    }
    @Test void omittedDefaultFormalInterfaceArgumentIsExitOne() throws Exception {
        omittedDefaultIsExitOne("interface I {shared formal String f(String s=\"x\");} "
                + "class C() satisfies I {shared actual String f(String s)=>s;}", "I c=C(); print(c.f());");
    }
    @Test void omittedDefaultInheritedImplementationIsExitOne() throws Exception {
        omittedDefaultIsExitOne("interface I {shared default String f(String s=\"x\")=>s;} class C() satisfies I {}",
                "I c=C(); print(c.f());");
    }
    @Test void inheritedComputedGetterCompilesAndExcludedBlockIsLocated() throws Exception {
        fixture("interface I {shared formal Integer size; shared default Boolean empty=>size==0;} "
                + "class C(shared actual Integer size) satisfies I {} "
                + "shared void run(){I item=C(0); print(item.empty);}");
        var success = compileWithCache();
        assertEquals(0, success.exit, success.err);
        assertEquals("true\n", process("java", List.of("--class-path", "app/classes",
                "org.eclipse.ceylon.fenix.generated.Program")).out);
        try (var files = Files.walk(dir.resolve("app"))) {
            files.sorted(Comparator.reverseOrder()).forEach(p -> {
                try { Files.delete(p); } catch (IOException e) { throw new UncheckedIOException(e); }
            });
        }
        fixture("interface I {shared default Boolean empty {return true;}} shared void run(){}");
        var rejected = compileWithCache();
        assertEquals(1, rejected.exit, rejected.err);
        assertEquals("", rejected.out);
        assertTrue(rejected.err.matches("(?s).*test\\.ceylon:1:[1-9][0-9]*: error:.*"), rejected.err);
        assertFalse(Files.exists(dir.resolve("app")));
        try (var files = Files.list(dir)) {
            assertFalse(files.anyMatch(p -> p.getFileName().toString().startsWith(".fenix-staging-")));
        }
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
        fixture("shared void run() { object box {} }");
        var rejected = compile();
        assertEquals(1, rejected.exit, rejected.err); assertEquals("", rejected.out);
        assertTrue(rejected.err.contains("Unsupported JVM scalar syntax"));
        assertFalse(Files.exists(dir.resolve("app")));
        Files.write(jar,intact);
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
        fixture("shared void run(){print(1.0+2.0);}");
        Path nativeJar=lib.resolve("jvm-0.1.0.jar");
        try(var input=new JarFile(nativeJar.toFile());var output=new JarOutputStream(Files.newOutputStream(corrupt))) {
            for(var entry:Collections.list(input.entries())) {
                output.putNextEntry(new JarEntry(entry.getName()));
                try(var data=input.getInputStream(entry)) {
                    var bytes=data.readAllBytes();
                    if(entry.getName().endsWith("/numeric/Float.java")) bytes[0]^=1;
                    output.write(bytes);
                }
                output.closeEntry();
            }
        }
        Files.move(corrupt,nativeJar,StandardCopyOption.REPLACE_EXISTING);
        var nativeFailure=compile();assertEquals(3,nativeFailure.exit,nativeFailure.err);assertEquals("",nativeFailure.out);
        assertTrue(nativeFailure.err.contains("Pinned native input mismatch"),nativeFailure.err);assertFalse(Files.exists(dir.resolve("app")));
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
        var r = process("java", List.of("--class-path", "app/classes", "org.eclipse.ceylon.fenix.generated.Program"));
        assertEquals(0, r.exit, r.err); assertEquals("safe\n", r.out);
    }
    @Test void internalExceptionsAreExitThreeAndIoIsExitTwo() throws Exception {
        fixture("shared void run(){}");
        for (String marker : List.of("injected emitter failure", "injected javac failure", "unexpected visitor failure")) {
            var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
            int exit = CompileCommand.run(new String[]{"--out", dir.resolve("app").toString(), "--entry", "run", dir.resolve("test.ceylon").toString()},
                    new PrintStream(out), new PrintStream(err), (sources, options) -> { throw new IllegalStateException(marker); });
            assertEquals(3, exit); assertEquals("", out.toString()); assertTrue(err.toString().contains(marker));
            assertFalse(Files.exists(dir.resolve("app")));
        }
        assertEquals(2, CompileCommand.run(new String[]{"--out", dir.resolve("app").toString(), "--entry", "run", dir.resolve("test.ceylon").toString()},
                new PrintStream(new ByteArrayOutputStream()), new PrintStream(new ByteArrayOutputStream()),
                (sources, options) -> { throw new IOException("injected disk failure"); }));
        for (IOException failure : List.of(new AccessDeniedException("persistent publication denial"),
                new java.io.InterruptedIOException("interrupted publication"))) {
            var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
            assertEquals(2, CompileCommand.run(new String[]{"--out", dir.resolve("app").toString(), "--entry", "run", dir.resolve("test.ceylon").toString()},
                    new PrintStream(out), new PrintStream(err), (sources, options) -> { throw failure; }));
            assertEquals("", out.toString()); assertTrue(err.toString().contains(failure.getMessage()));
            assertFalse(Files.exists(dir.resolve("app")));
        }
    }
}
