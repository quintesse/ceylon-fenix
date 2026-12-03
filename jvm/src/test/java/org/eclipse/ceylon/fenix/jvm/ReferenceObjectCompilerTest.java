package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.util.*;
import java.io.File;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.eclipse.ceylon.fenix.jvm.ScalarIr.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ReferenceObjectCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    JavaInteropCompilerTest helper;
    @BeforeEach void setup() { helper = new JavaInteropCompilerTest(); helper.temp = temp; }
    JvmCompileResult execute(String source, String expected, Path... dependencies) throws Exception {
        var result = helper.compile(source, dependencies);
        var classes = helper.classes(result);
        String cp = classes + String.join("", Arrays.stream(dependencies).map(p -> File.pathSeparator + p).toList());
        var execution = helper.runJava("-cp", cp, result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals(expected, execution.output());
        assertTrue(Files.readString(classes.getParent().resolve("source-map.tsv")).contains("test.ceylon\t"));
        return result;
    }

    @Test void checkedMemberClassCapturesItsAppliedOuterAndOrdersNamedOperands() throws Exception {
        execute("""
                class Shelf<Item>(shared Item original) {
                    shared class Place(Item first, Item second) {
                        shared Item outerItem => outer.original;
                        shared Item initial => first;
                        shared Item follow => second;
                        shared Item accept(Item input) => input;
                    }
                }
                Shelf<Integer> open(Shelf<Integer> source) { print("open"); return source; }
                Integer mark(Integer item) { print(item); return item; }
                shared void run() {
                    value north = Shelf<Integer>(20);
                    value south = Shelf<Integer>(90);
                    value words = Shelf<String>("shelf");
                    value left = open(north).Place { second=mark(8); first=mark(3); };
                    value right = south.Place(4,6);
                    value word = words.Place("first","second");
                    print(left.outerItem);
                    print(left.initial);
                    print(left.follow);
                    print(right.outerItem);
                    print(right.accept(11));
                    print(word.outerItem);
                    print(word.initial);
                    print(word.accept("kept"));
                }
                """, "open\n8\n3\n20\n3\n8\n90\n11\nshelf\nfirst\nkept\n");
    }

    @Test void inheritedLiteralStateAndExactBaseFormalDispatch() throws Exception {
        execute("""
            abstract class Direction(shared actual String string) of east | west {
                shared formal Direction opposite;
            }
            object east extends Direction("east") { opposite => west; }
            object west extends Direction("west") { shared actual Direction opposite => east; }
            Direction turn(Direction d) => d.opposite;
            Direction marked() { print("receiver"); return east; }
            T carry<T>(T x) => x;
            shared void run() {
                print(east.string); print(turn(east).string); print(turn(turn(east)) === east);
            }
            """, "east\nwest\ntrue\n");
        execute("""
            abstract class Direction(shared actual String string) of east | west {
                shared formal Direction opposite;
            }
            object east extends Direction("east") { opposite => next(); }
            object west extends Direction("west") { shared actual Direction opposite => east; }
            Direction next() { print("getter"); return west; }
            Direction marked() { print("receiver"); return east; }
            T carry<T>(T x) => x;
            shared void run() {
                print(marked().opposite.string);
                print(false && marked().opposite === west);
                value saved = carry<Direction>(east); print(saved.opposite.string);
                value inferred = east; print(inferred.opposite.string); print(east.opposite.string);
            }
            """, "receiver\ngetter\nwest\nfalse\ngetter\nwest\ngetter\nwest\ngetter\nwest\n");
    }

    @Test void genericChildrenForwardAppliedOperandsAndOverrideInheritedSlots() throws Exception {
        execute("""
                class Named(shared String text) {}
                class Holder<T>(T seed) {
                    print("parent");
                    shared default T chosen => seed;
                    shared T original => seed;
                    shared default T choose(T fallback) => seed;
                }
                class Replacement<Item>(Item seed, Item update) extends Holder<Item>(seed) {
                    print("child");
                    shared actual Item chosen => update;
                    shared actual Item choose(Item fallback) => fallback;
                }
                shared void run() {
                    value words = Replacement<String>("before", "after");
                    Holder<String> text = words;
                    print(words.original);
                    print(text.chosen);
                    print(text.choose("fallback"));
                    value items = Replacement<Named>(Named("left"), Named("right"));
                    Holder<Named> box = items;
                    print(items.original.text);
                    print(box.chosen.text);
                    print(box.choose(Named("third")).text);
                    value integers = Replacement<Integer>(2, 4);
                    Holder<Integer> numbers = integers;
                    print(integers.original);
                    print(numbers.chosen);
                    print(numbers.choose(8));
                    value fractions = Replacement<Float>(1.5, 2.5);
                    Holder<Float> decimals = fractions;
                    print(fractions.original);
                    print(decimals.chosen);
                    print(decimals.choose(3.5));
                }
                """, "parent\nchild\nbefore\nafter\nfallback\nparent\nchild\nleft\nright\nthird\n"
                + "parent\nchild\n2\n4\n8\nparent\nchild\n1.5\n2.5\n3.5\n");
    }

    @Test void checkedNominalUnionNarrowsAnUnrelatedAppliedHierarchy() throws Exception {
        execute("""
                abstract class Holder<Item>() {
                    shared formal Item read();
                }
                class Chosen<Item>(Item item) extends Holder<Item>() {
                    shared actual Item read() => item;
                }
                Holder<Integer>|[] choose(Boolean include) {
                    print("select");
                    return include then Chosen<Integer>(7) else [];
                }
                void inspect(Boolean include) {
                    value result = choose(include);
                    if (is Empty result) {
                        print("empty");
                    } else {
                        print(result.read());
                    }
                    value saved = choose(include);
                    if (!is Empty saved) {
                        print(saved.read());
                    } else {
                        print("empty again");
                    }
                }
                shared void run() {
                    inspect(true);
                    inspect(false);
                }
                """, "select\n7\nselect\n7\nselect\nempty\nselect\nempty again\n");
    }

    @Test void originalComparisonExecutesIntactUnit() throws Exception {
        Application[] lowered = {null};
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("left.ceylon", "app", """
            import ceylon.language { less=smaller }
            Comparison first() => less;
            """), new SourceUnit("right.ceylon", "app", """
            Comparison second() => larger;
            Comparison reverse(Comparison c) => c.reversed;
            shared void run() {
                print(reverse(smaller).string);
                print(reverse(larger).string);
                print(reverse(equal).string);
                print(identical(reverse(equal), equal));
                print(reverse(reverse(smaller)) === smaller);
                print(reverse(larger) === larger);
            }
            """)), RuntimeTestInputs.options(new EntryPoint("app", "run"), temp.resolve("comparison")),
            app -> { lowered[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = helper.classes(result); var app = lowered[0];
        var first = app.functions().stream().filter(f -> f.location().source().equals("left.ceylon")).findFirst().orElseThrow();
        var second = app.functions().stream().filter(f -> f.location().source().equals("right.ceylon") && f.location().line() == 1).findFirst().orElseThrow();
        BoundedConcurrency.within(java.time.Duration.ofSeconds(10), () -> {
            try (var loader = RuntimeTestInputs.loader(classes)) {
                var program = loader.loadClass(result.mainClass());
                var a = program.getDeclaredMethod(first.binding()); var b = program.getDeclaredMethod(second.binding());
                a.setAccessible(true); b.setAccessible(true);
                var ready = new java.util.concurrent.CyclicBarrier(2);
                var pool = BoundedConcurrency.daemonPool(2);
                try {
                    var x = pool.submit(() -> { ready.await(10, java.util.concurrent.TimeUnit.SECONDS); return a.invoke(null); });
                    var y = pool.submit(() -> { ready.await(10, java.util.concurrent.TimeUnit.SECONDS); return b.invoke(null); });
                    var east = x.get(10, java.util.concurrent.TimeUnit.SECONDS); var west = y.get(10, java.util.concurrent.TimeUnit.SECONDS);
                    var comparison = loader.loadClass("ceylon.language.Comparison");
                    RuntimeTestInputs.assertLanguageOrigin(comparison);
                    assertSame(loader.loadClass("ceylon.language.smaller_").getMethod("get_").invoke(null), east);
                    assertSame(loader.loadClass("ceylon.language.larger_").getMethod("get_").invoke(null), west);
                    var reverse = comparison.getMethod("getReversed");
                    assertEquals("smaller", east.toString());
                    assertEquals("larger", west.toString());
                    assertSame(west, reverse.invoke(east)); assertSame(east, reverse.invoke(west));
                    assertSame(east, a.invoke(null)); assertSame(west, b.invoke(null));
                } finally { pool.shutdownNow(); }
            }
            return null;
        });
        var run = helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output()); assertEquals("larger\nsmaller\nequal\ntrue\ntrue\nfalse\n", run.output());
        assertFalse(Files.exists(classes.resolve("ceylon/language")));
    }

    @Test void reciprocalInitializationFailureCannotHangTheRunner() throws Exception {
        var javaExecutable = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        var testClasses = Path.of(BoundedConcurrency.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        var stdout = temp.resolve("cycle.stdout"); var stderr = temp.resolve("cycle.stderr");
        var child = new ProcessBuilder(javaExecutable, "-cp", testClasses.toString(), BoundedConcurrency.class.getName())
                .redirectOutput(stdout.toFile()).redirectError(stderr.toFile()).start();
        try {
            assertTrue(child.waitFor(4, java.util.concurrent.TimeUnit.SECONDS), "Cycle runner did not exit before watchdog");
            assertEquals(1, child.exitValue());
            assertEquals("", Files.readString(stdout));
            var error = Files.readString(stderr);
            assertTrue(error.contains("Both initializers started; bounded exercise timed out"), error);
            assertTrue(error.contains("java.util.concurrent.TimeoutException"), error);
        } finally {
            child.destroyForcibly();
            assertTrue(child.waitFor(2, java.util.concurrent.TimeUnit.SECONDS), "Cycle child survived forced termination");
        }
    }

    @Test void independentEnumerationFeaturesAndDeclarationOrder() throws Exception {
        execute("""
            object west extends Direction() { shared actual Direction opposite => east; }
            Direction turn(Direction d) => d.opposite;
            abstract class Direction() of east | west { shared formal Direction opposite; }
            object east extends Direction() { opposite => west; }
            object stop extends Signal("stop") {}
            abstract class Signal(shared actual String string) of stop {}
            shared void run() { print(turn(east) === west); print(stop.string); }
            """, "true\nstop\n");
    }

    @Test void singletonSwitchPreservesNarrowingAndLoopTransfers() throws Exception {
        execute("""
            abstract class Signal() of stop | go {}
            object stop extends Signal() { shared String label() => "stop"; }
            object go extends Signal() { shared String label() => "go"; }
            String describe(Signal signal) {
                switch (signal)
                case (package.go) { value text = signal.label(); return text; }
                case (stop) { value text = signal.label(); return text; }
            }
            Signal choose(Integer i) { print(i); if (i < 2) { return go; } return stop; }
            shared void run() {
                print(describe(go)); print(describe(stop));
                variable Signal mutable = go;
                switch (mutable)
                case (go) { mutable = stop; print(describe(mutable)); }
                case (stop) { print("unexpected"); }
                for (i in 0..4) {
                    switch (choose(i))
                    case (go) {
                        if (i == 0) { continue; }
                        print("go arm");
                    }
                    case (stop) { break; }
                    print("after switch");
                }
                print("after loop");
            }
            """, "go\nstop\nstop\n0\n1\ngo arm\nafter switch\n2\nafter loop\n");
    }

    @Test void singletonSwitchRequiresDistinctExhaustiveCasesOnExactBase() throws Exception {
        String comparison = "import ceylon.language { low=smaller }\n";
        var missing = rejected(comparison + """
            void classify(Comparison c) {
                switch (c) case (low) {} case (equal) {}
            }
            shared void run() {}
            """, Diagnostic.Origin.SEMANTIC);
        assertTrue(missing.diagnostics().stream().anyMatch(d -> d.line() == 3
                && d.message().contains("case types must cover all cases")), missing.diagnostics().toString());
        var duplicate = rejected(comparison + """
            void classify(Comparison c) {
                switch (c) case (low) {} case (equal) {} case (larger) {} case (smaller) {}
            }
            shared void run() {}
            """, Diagnostic.Origin.SEMANTIC);
        assertTrue(duplicate.diagnostics().stream().anyMatch(d -> d.line() == 3
                && d.message().contains("disjoint")), duplicate.diagnostics().toString());

        var selectors = List.of(
                "switch (c) case (low | equal) {} case (larger) {}",
                "switch (c) case (low) {} else {}",
                "switch (c) case (is Comparison) {}",
                "switch (value chosen = c) case (low) {} case (equal) {} case (larger) {}",
                "switch (c) case (low) {} else case (equal) {} case (larger) {}");
        var messages = List.of("one named singleton", "without else", "one named singleton",
                "without a new binding", "one named singleton");
        for (int i = 0; i < selectors.size(); i++) {
            var result = rejected(comparison + "void classify(Comparison c) {\n" + selectors.get(i)
                    + "\n}\nshared void run() {}", Diagnostic.Origin.UNSUPPORTED);
            String message = messages.get(i);
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.line() == 3 && d.column() > 0
                    && d.message().contains(message)), result.diagnostics().toString());
        }
        var union = rejected("""
            abstract class Signal() of stop {}
            object stop extends Signal() {}
            void classify(Comparison selector) {
                switch (selector of Comparison|Signal) case (smaller) {} case (equal) {} case (larger) {} case (stop) {}
            }
            shared void run() {}
            """, Diagnostic.Origin.UNSUPPORTED);
        assertTrue(union.diagnostics().stream().anyMatch(d -> d.line() == 4 && d.column() > 0
                && d.message().contains("exact admitted source enumerated base")), union.diagnostics().toString());
    }

    @Test void comparisonSelectionUsesCheckedIdentities() throws Exception {
        for (String source : List.of(
                "Box<Comparison> keep(Box<Comparison> x)=>x; class Box<T>(shared T x){} shared void run(){}",
                "import ceylon.language { C=Comparison, less=smaller } shared void run(){}",
                "import ceylon.language { same=equal } shared void run(){}",
                "import ceylon.language { more=larger } shared void run(){}",
                "class Comparison(){} shared void run(){Comparison();}", "shared void run(){}")) {
            var result = CeylonJvmCompiler.compile(List.of(new SourceUnit(VerifiedComparisonUnit.SOURCE, "app", source)),
                    RuntimeTestInputs.options(new EntryPoint("app", "run"), temp.resolve("selection" + helper.sequence++)));
            var classes = helper.classes(result); var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
            assertTrue(map.contains("user:" + VerifiedComparisonUnit.SOURCE), map);
            assertFalse(Files.exists(classes.resolve("ceylon/language")));
        }
        execute("abstract class Comparison() of equal {} object equal extends Comparison(){ string=>\"user\"; } shared void run(){print(equal.string);}", "user\n");
    }

    @Test void unsupportedEnumerationStateAndFormalShapesAreLocated() throws Exception {
        var shapes = List.of(
                "abstract class Signal(shared actual String string=\"x\") of stop {} object stop extends Signal(){}",
                "String mark(){print(1);return \"x\";} abstract class Signal(shared actual String string) of stop {} object stop extends Signal(mark()){}",
                "abstract class Signal(shared actual String string) of stop {} object stop extends Signal(\"``1``\"){}",
                "abstract class Signal(shared actual String string) of stop {} object stop extends Signal(finished.string){}",
                "abstract class Signal(shared actual String string, Integer extra) of stop {} object stop extends Signal(\"x\",1){}",
                "abstract class Signal() of stop {shared String extra=\"x\";} object stop extends Signal(){}",
                "abstract class Signal() of stop {print(1);} object stop extends Signal(){}",
                "abstract class Signal() of stop {} object stop extends Signal(){shared Signal unrelated=>stop;}",
                "abstract class Signal() of stop {shared formal String unrelated;} object stop extends Signal(){shared actual String unrelated=>\"x\";}",
                "abstract class Signal() of stop {shared formal Signal a; shared formal Signal b;} object stop extends Signal(){a=>stop;b=>stop;}");
        // Every package is semantically valid and independent. One checked batch
        // still must report the particular unsupported cause at every source;
        // an accepted or masked case makes its own assertion fail.
        var messages = List.of("required immutable actual String string", "plain String literal",
                "plain String literal", "plain String literal", "one required actual String string parameter",
                "immutable shared formal exact-base value", "empty abstract class", "non-null scalar results",
                "immutable shared formal exact-base value", "empty abstract class");
        var sources = new ArrayList<SourceUnit>();
        for (int i = 0; i < shapes.size(); i++) sources.add(new SourceUnit("shape" + i + ".ceylon", "shape" + i, shapes.get(i)));
        sources.add(new SourceUnit("entry.ceylon", "app", "shared void run(){}"));
        var output = temp.resolve("shapes");
        var result = CeylonJvmCompiler.compile(sources, RuntimeTestInputs.options(new EntryPoint("app", "run"), output),
                app -> { fail("Rejected shapes reached emission"); return null; }, stage -> fail("Rejected shapes published"));
        assertFalse(result.successful()); assertFalse(Files.exists(output)); assertTrue(result.artifacts().isEmpty());
        for (int i = 0; i < shapes.size(); i++) {
            String source = "shape" + i + ".ceylon", message = messages.get(i);
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.sourceName().equals(source)
                    && d.origin() == Diagnostic.Origin.UNSUPPORTED && d.line() == 1 && d.column() > 0
                    && d.message().contains(message)), source + ": " + result.diagnostics());
        }
        rejected("abstract class Signal() of stop {shared formal Signal a;} object stop extends Signal(){} shared void run(){}", Diagnostic.Origin.SEMANTIC);
        rejected("shared void run(){Comparison();}", Diagnostic.Origin.SEMANTIC);
        var compiled = execute("shared void run(){print(equal);}", "equal\n");
        assertTrue(RuntimeTestInputs.compiledCalls(helper.classes(compiled)).stream().anyMatch(call ->
                call.owner().asInternalName().equals("ceylon/language/equal_") && call.name().equalsString("get_")));
    }

    @Test void enumeratedSingletonsDispatchAndPreserveIdentity() throws Exception {
        execute("""
            Signal first() => stop;
            Signal second() => go;
            abstract class Signal() of stop | go {}
            object stop extends Signal() { string => "stop"; shared Integer count() => 1; }
            object go extends Signal() { shared actual String string => "go"; }
            shared void run() {
                value saved = stop;
                print(saved.string);
                print(second().string);
                print(first() === saved);
                print(first() === second());
                print(identical(first(), saved));
                print(stop.count());
            }
            """, "stop\ngo\ntrue\nfalse\ntrue\n1\n");
    }

    @Test void pinnedFinishedIsSharedByApplicationsWithOneLanguageLoader() throws Exception {
        var sources = List.of(new SourceUnit("left.ceylon", "app", """
            import ceylon.language { done=finished }
            Finished end() => done;
            """), new SourceUnit("right.ceylon", "app", """
            Finished other() => finished;
            Finished mark(String label) { print(label); return finished; }
            shared void run() {
                value inferred = finished;
                print(inferred.string);
                print(mark("receiver").string);
                print(mark("left") === mark("right"));
                print(identical(mark("original left"), mark("original right")));
                print(identical(end(), other()));
                print(false && mark("untaken") === finished);
            }
            """));
        try (var runtime = RuntimeTestInputs.loader()) {
            var owner = runtime.loadClass("ceylon.language.Finished");
            var canonical = runtime.loadClass("ceylon.language.finished_").getMethod("get_").invoke(null);
            RuntimeTestInputs.assertLanguageOrigin(owner);
            for (int i = 0; i < 2; i++) {
                ScalarIr.Application[] lowered = {null};
                var result = CeylonJvmCompiler.compile(sources,
                        RuntimeTestInputs.options(new EntryPoint("app", "run"), temp.resolve("finished" + i)),
                        app -> { lowered[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
                var classes = helper.classes(result);
                var app = lowered[0];
                var end = app.functions().stream().filter(f -> f.location().source().equals("left.ceylon")).findFirst().orElseThrow();
                var other = app.functions().stream().filter(f -> f.location().source().equals("right.ceylon")
                        && f.location().line() == 1).findFirst().orElseThrow();
                try (var loader = new java.net.URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, runtime)) {
                    var program = loader.loadClass(result.mainClass());
                    var first = program.getDeclaredMethod(end.binding());
                    var second = program.getDeclaredMethod(other.binding());
                    first.setAccessible(true);
                    second.setAccessible(true);
                    var ready = new java.util.concurrent.CyclicBarrier(2);
                    try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
                        var a = pool.submit(() -> { ready.await(10, java.util.concurrent.TimeUnit.SECONDS); return first.invoke(null); });
                        var b = pool.submit(() -> { ready.await(10, java.util.concurrent.TimeUnit.SECONDS); return second.invoke(null); });
                        var observed = a.get(10, java.util.concurrent.TimeUnit.SECONDS);
                        assertSame(canonical, observed);
                        assertSame(observed, b.get(10, java.util.concurrent.TimeUnit.SECONDS));
                        assertSame(observed, first.invoke(null));
                        assertSame(observed, second.invoke(null));
                        assertSame(owner, first.getReturnType());
                        assertSame(runtime, observed.getClass().getClassLoader());
                    }
                }
                assertFalse(Files.exists(classes.resolve("ceylon/language")));
                if (i != 0) continue;
                var run = helper.runJava("-cp", classes.toString(), result.mainClass());
                assertEquals(0, run.exit(), run.output());
                assertEquals("finished\nreceiver\nfinished\nleft\nright\ntrue\noriginal left\noriginal right\ntrue\ntrue\nfalse\n", run.output());
            }
            try (var isolated = RuntimeTestInputs.loader()) {
                var other = isolated.loadClass("ceylon.language.finished_").getMethod("get_").invoke(null);
                assertNotSame(canonical, other);
                assertFalse(owner.isInstance(other));
            }
        }
    }

    @Test void finishedSelectionFollowsCheckedTypeAndImportIdentity() throws Exception {
        var cases = List.of(
                "Box<Finished> keep(Box<Finished> x) => x; class Box<T>(shared T item) {} shared void run() {}",
                "import ceylon.language { stop=finished } shared void run() {}",
                "class Finished() {} shared void run() { Finished(); }");
        for (var source : cases) {
            var result = CeylonJvmCompiler.compile(List.of(new SourceUnit(VerifiedFinishedUnit.SOURCE, "app", source)),
                    RuntimeTestInputs.options(new EntryPoint("app", "run"), temp.resolve("selection" + helper.sequence++)));
            var classes = helper.classes(result);
            var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
            var sources = map.lines().map(line -> line.split("\t")[1]).toList();
            assertTrue(sources.contains("user:" + VerifiedFinishedUnit.SOURCE), map);
            assertFalse(Files.exists(classes.resolve("ceylon/language")));
        }
        execute("""
            abstract class Finished() of finished {}
            object finished extends Finished() { string => "user"; }
            Finished end() => finished;
            shared void run() { print(end().string); }
            """, "user\n");
    }

    @Test void unsupportedSingletonShapesAndObjectOperationsFailBeforeEmission() throws Exception {
        String shape = "abstract class Signal() of stop | go {} "
                + "object stop extends Signal() { string => \"stop\"; } object go extends Signal() {} ";
        var unsupported = Map.ofEntries(
                Map.entry("abstract class Signal() of stop {} object stop extends Signal(){print(1);} shared void run(){}",
                        "Singletons require empty initialization"),
                Map.entry("abstract class Signal() of stop {} object stop extends Signal(){variable Integer value1=1;} shared void run(){}",
                        "Singletons require empty initialization"),
                Map.entry("abstract class Signal() of stop {} object stop extends Signal(){object nested{}} shared void run(){}",
                        "Unsupported JVM scalar syntax"),
                Map.entry("abstract class Signal() of stop {print(1);} object stop extends Signal(){} shared void run(){}",
                        "Enumerated bases require an empty abstract class"),
                Map.entry("class Box<T>() {} class Base<T>() {} class Derived() extends Base<Box<Integer>>() {} shared void run(){}",
                        "Generic arguments require non-null admitted source references"),
                Map.entry("class Base<T>(T seed) {} class Derived<T>(T seed) extends Base<T>(seed) {} shared void run(){}",
                        "Inheritance requires a nongeneric concrete source child"),
                Map.entry("class Plain() {} shared void run(){print(Plain().string);}",
                        "requires an executable refinement"),
                Map.entry(shape + "Signal get()=>stop; shared void run(){print(get().string);}",
                        "requires an executable refinement"),
                Map.entry("shared void run(){print(finished);}", "Unsupported stringification"),
                Map.entry("shared void run(){print(\"value: ``finished``\");}", "Unsupported stringification"),
                Map.entry("shared void run(){print(finished == finished);}", "operand"),
                Map.entry("shared void run(){print(finished.hash);}", "Unsupported"),
                Map.entry("void inspect(Identifiable x){print(x.string);} shared void run(){inspect(finished);}", "admitted source reference"),
                Map.entry("Integer|String|Float stop()=>1; shared void run(){}", "Unsupported JVM scalar type"),
                Map.entry("Iterator<Anything> keep(Iterator<Anything> x)=>x; shared void run(){}", "Unsupported JVM scalar type"),
                Map.entry("shared void run(){if(is Finished end=finished){}}", "next-result"),
                Map.entry("tagged(\"Streams\") class User(){} shared void run(){}", "Unsupported annotation"),
                Map.entry("see (interface Iterator) class User(){} shared void run(){}", "InterfaceLiteral"));
        var typed = new LinkedHashMap<String, String>();
        for (var example : unsupported.entrySet()) {
            // Syntax failures short-circuit checking, so retain their separate compilations.
            if (List.of("Unsupported JVM scalar syntax", "UnionType", "IsCondition", "InterfaceLiteral").contains(example.getValue())) {
                var result = rejected(example.getKey(), Diagnostic.Origin.UNSUPPORTED);
                assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                        && d.sourceName().equals("bad.ceylon") && d.line() > 0 && d.column() > 0
                        && d.message().contains(example.getValue())), example + ": " + result.diagnostics());
            } else typed.put(example.getKey(), example.getValue());
        }
        rejectedBatch(typed);
        rejected("shared void run(){Finished();}", Diagnostic.Origin.SEMANTIC);
        rejected("class Other(){} shared void run(){print(finished === Other());}", Diagnostic.Origin.SEMANTIC);
    }

    @Test void sourceIdentityAndProvenParameterForwarding() throws Exception {
        execute("""
            class Ticket() {}
            Boolean same(Identifiable x, Identifiable y) => x === y;
            Boolean forwarded(Identifiable x, Identifiable y) => same(x, y);
            Ticket mark(String label, Ticket ticket) { print(label); return ticket; }
            shared void run() {
                value t = Ticket();
                print(same(t, t)); print(forwarded(t, Ticket()));
                print(mark("left", t) === mark("right", t));
            }
            """, "true\nfalse\nleft\nright\ntrue\n");
    }

    @Test void originalIdentityAliasHomonymAndComparisonAttribution() throws Exception {
        ScalarIr.Application[] lowered = {null};
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("identity.ceylon", "", """
            import ceylon.language { original=identical }
            class Ticket() {} class Stamp() {}
            Boolean identical(Identifiable x, Identifiable y) => true;
            shared void run() {
                print(identical(Ticket(), Stamp()));
                print(original(Ticket(), Stamp()));
            }
            """)), RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("identity")),
            app -> { lowered[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = helper.classes(result);
        var run = helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output()); assertEquals("true\nfalse\n", run.output());
        var originals = lowered[0].functions().stream().filter(f -> f.location().source().endsWith("/identical.ceylon")).toList();
        assertEquals(1, originals.size());
        var original = originals.getFirst();
        var comparison = assertInstanceOf(IdentityExpr.class, original.body().getFirst().expression());
        assertEquals(20, comparison.location().line());
        assertTrue(original.parameters().stream().allMatch(p -> p.type() == ScalarIr.Identity.IDENTIFIABLE));
        assertEquals(original.parameters().stream().map(ScalarIr.Parameter::binding).toList(),
                List.of(comparison.left(), comparison.right()).stream().map(e -> assertInstanceOf(LocalRead.class, e).binding()).toList());
        var caller = lowered[0].functions().stream().filter(f -> f.binding().equals(lowered[0].entry())).findFirst().orElseThrow();
        var print = assertInstanceOf(RuntimeCall.class, caller.body().get(1).expression());
        assertEquals("ceylon.language.print_", print.owner());
        String map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        String generated = Files.readString(classes.getParent().resolve("src/org/eclipse/ceylon/fenix/generated/Program.java"));
        assertTrue(map.lines().anyMatch(row -> {
            var fields = row.split("\t");
            return fields[1].endsWith("/identical.ceylon") && fields[2].equals("20")
                    && generated.lines().toList().get(Integer.parseInt(fields[0])-1).contains(" == ");
        }), map);
        var bytecode = helper.tool("javap", "-c", "-p", "-classpath", classes.toString(), result.mainClass());
        assertEquals(0, bytecode.exit(), bytecode.output());
        String body = bytecode.output().split("boolean " + java.util.regex.Pattern.quote(original.binding()) + "\\(")[1].split("private static|public static")[0];
        assertTrue(body.contains("if_acmpne") || body.contains("if_acmpeq"), body);
        assertTrue(bytecode.output().contains("Method " + original.binding() + ":(Ljava/lang/Object;Ljava/lang/Object;)Z"), bytecode.output());
    }

    @Test void identitySemanticAndCarrierBoundariesFailBeforeEmission() throws Exception {
        rejected("class Ticket(){} class Stamp(){} shared void run(){print(Ticket() === Stamp());}", Diagnostic.Origin.SEMANTIC);
        rejected("shared void run(){print(identical(\"A\", \"A\"));}", Diagnostic.Origin.SEMANTIC);
        rejected("shared void run(){print(\"A\" === \"A\");}", Diagnostic.Origin.SEMANTIC);
        var primitive = rejected("shared void run(){print(identical(true, true));}", Diagnostic.Origin.UNSUPPORTED);
        assertTrue(primitive.diagnostics().stream().anyMatch(d -> d.sourceName().equals("bad.ceylon")
                && d.message().contains("Identifiable requires an admitted")), primitive.diagnostics().toString());
        execute("""
            class Ticket() { shared actual String string => "ticket"; }
            void show(Identifiable x) { print(x); }
            shared void run() { show(Ticket()); }
            """, "ticket\n");
        var template = rejected("""
            class Ticket() {}
            void show(Identifiable x) {
                print("value: ``x``");
            }
            shared void run() { show(Ticket()); }
            """, Diagnostic.Origin.UNSUPPORTED);
        assertTrue(template.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                && d.sourceName().equals("bad.ceylon") && d.line() == 3 && d.column() > 0
                && d.message().contains("stringification")), template.diagnostics().toString());
        var declarations = new LinkedHashMap<String, String>();
        for (String declaration : List.of(
                "Identifiable f(Identifiable x)=>x;",
                "Boolean f<T>(Identifiable x)=>x===x;",
                "Boolean f(Identifiable x)()=>x===x;",
                "class C(){ shared Boolean f(Identifiable x)=>x===x; }",
                "class C(){} Boolean f(Identifiable x){Identifiable y=x;return x===y;}",
                "class C(){} Boolean f(Identifiable x){value g=()=>x===x;return g();}",
                "class C(){} Boolean f(Identifiable x)=>x===x; void unused(){value g=f;g(C());}",
                "class C(){} Boolean f(Identifiable x)=>x===x; void unused(){f(true);}"))
            declarations.put(declaration + " shared void run(){}", "");
        rejectedBatch(declarations);
    }

    @Test void concreteConstructionAndIndependentState() throws Exception {
        execute("""
            class Label(shared String name, shared Integer count, shared Boolean active) {
                shared String render(String prefix) => prefix + name;
            }
            Label make(String name) => Label(name, 7, true);
            shared void run() {
                value one = make("one"); Label two = Label("two", 8, false);
                print(one.name); print(two.render("!")); print(one.count); print(two.active);
            }
            """, "one\n!two\n7\nfalse\n");
    }
    @Test void exactAcceptance() throws Exception {
        execute("""
            shared interface Named { shared formal String name; }
            shared class Label(shared actual String name) satisfies Named {}
            String read(Named item) => item.name;
            shared void run() { print(read(Label("ready"))); }
            """, "ready\n");
    }
    @Test void methodsGettersThisReferencesAndRecursion() throws Exception {
        execute("""
            interface Named {
                shared formal String name;
                shared formal String render(String prefix);
                shared formal Named choose(Named other, Boolean yes);
            }
            String observed(String name) { print("get:" + name); return name; }
            class Label(shared actual String name) satisfies Named {
                shared actual String render(String prefix) => prefix + this.name;
                shared actual Named choose(Named other, Boolean yes) {
                    if (yes) { return this; } else { return other; }
                }
                shared Integer sum(Integer n) {
                    if(n==0) { return 0; }
                    variable Integer s=0;
                    for(i in 1..3) { if(i==2){continue;} s=s+i; }
                    return s + sum(n-1);
                }
            }
            class Loud(shared String text) satisfies Named {
                shared actual String name => observed(text);
                shared actual String render(String prefix) => prefix + name;
                shared actual Named choose(Named other, Boolean yes) => other;
            }
            Named forward(Named item) => item;
            shared void run() {
                value a=Label("a"); Named b=Loud("b");
                print(a.sum(2)); print(forward(a).render("!"));
                print(b.name); print(b.name); print(b.render("?"));
                print(a.choose(b,false).name); print(a.choose(b,true).name);
            }
            """, "8\n!a\nget:b\nb\nget:b\nb\nget:b\n?b\nget:b\nb\na\n");
    }
    void rejectedBatch(Map<String, String> examples) throws Exception {
        var sources = new ArrayList<SourceUnit>();
        var messages = new HashMap<String, String>();
        int index = 0;
        for (var example : examples.entrySet()) {
            String pkg = "rejection" + index++;
            sources.add(new SourceUnit(pkg + "/bad.ceylon", pkg, example.getKey()));
            messages.put(pkg + "/bad.ceylon", example.getValue());
        }
        Path output = temp.resolve("reject-batch" + helper.sequence++);
        var result = CeylonJvmCompiler.compile(sources,
                RuntimeTestInputs.options(new EntryPoint(sources.getFirst().packageName(), "run"), output),
                app -> { throw new AssertionError("Rejected batch reached emission"); },
                stage -> { throw new AssertionError("Rejected batch published"); });
        assertFalse(result.successful()); assertTrue(result.artifacts().isEmpty()); assertFalse(Files.exists(output));
        for (var source : sources)
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                    && d.sourceName().equals(source.sourceName()) && d.line() > 0 && d.column() > 0
                    && d.message().contains(messages.get(source.sourceName()))), source.source() + result.diagnostics());
    }
    JvmCompileResult rejected(String source, Diagnostic.Origin origin) throws Exception {
        var output = temp.resolve("reject" + helper.sequence++);
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("bad.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output),
                app -> { fail("Rejected batch reached emission"); return null; }, stage -> fail("Rejected batch published"));
        assertFalse(result.successful(), source);
        assertFalse(Files.exists(output)); assertTrue(result.artifacts().isEmpty());
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == origin && d.line() > 0 && d.column() > 0),
                source + result.diagnostics());
        return result;
    }
    void omittedDefaultRejected(String declarations, String call) throws Exception {
        String entry = "shared void run(){" + call + "}";
        for (boolean before : List.of(false, true)) {
            String source = before ? entry + "\n" + declarations : declarations + "\n" + entry;
            var result = rejected(source, Diagnostic.Origin.UNSUPPORTED);
            assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                    && d.sourceName().equals("bad.ceylon") && d.line() == (before ? 1 : 2)
                    && d.column() == source.lines().toList().get(d.line()-1).indexOf(call.contains("c.f()") ? "c.f()" : call) + 1
                    && d.message().contains("Defaulted and sequenced")), result.diagnostics().toString());
        }
    }
    @Test void omittedDefaultConstructorArgumentIsUnsupported() throws Exception {
        omittedDefaultRejected("class Box(shared String name=\"x\") {}", "Box();");
    }
    @Test void omittedDefaultInstanceArgumentIsUnsupported() throws Exception {
        omittedDefaultRejected("class Box(){shared void call(String s=\"x\") {}}", "Box().call();");
    }
    @Test void omittedDefaultFormalInterfaceArgumentAccuratelyDispatches() throws Exception {
        var declarations = "interface I {shared formal String f(String s=\"x\");} "
                + "class C() satisfies I {shared actual String f(String s)=>s;}";
        var entry = "shared void run(){I c=C(); print(c.f());}";
        for (boolean before : List.of(false, true))
            execute(before ? entry + "\n" + declarations : declarations + "\n" + entry, "x\n");
    }
    @Test void compatibleMultipleInterfacesAndEmptyObjects() throws Exception {
        execute("""
            interface Empty {} class EmptyClass() satisfies Empty {}
            interface First { shared formal String name; }
            interface Second { shared formal Integer size(String text); }
            class Both(shared actual String name) satisfies First & Second {
                shared actual Integer size(String text) => 42;
            }
            void first(First one) {print(one.name);}
            void second(Second two) {print(two.size("y"));}
            shared void run() { EmptyClass(); value both=Both("both"); first(both); second(both); }
            """, "both\n42\n");
    }
    @Test void receiverArgumentsConstructionAndShortCircuitOrder() throws Exception {
        execute("""
            String trace(String s) { print(s); return s; }
            class Record(shared String name) {
                shared String join(String a, String b) => name + a + b;
                shared Boolean yes() { print("yes"); return true; }
            }
            class Pair(shared String first, shared String second) {}
            Record receiver() {print("receiver"); return Record(trace("state"));}
            shared void run() {
                print(receiver().join(trace("a"),trace("b")));
                print(Pair(trace("c"),trace("d")).first);
                print(false && Record(trace("bad")).yes());
                print(true || receiver().yes());
            }
            """, "receiver\nstate\na\nb\nstateab\nc\nd\nc\nfalse\ntrue\n");
    }
    @Test void abruptReceiverAndArgumentsPreventLaterEffects() throws Exception {
        var dep = temp.resolve("dependency");
        helper.javac(dep, "demo.Fail", "package demo; public final class Fail {public static long now(){throw new IllegalStateException(\"failed\");}}");
        String common = """
            import demo { Fail }
            Integer later() { print("LATER"); return 7; }
            class Record(shared Integer number) { shared Integer add(Integer a, Integer b) => number+a+b; }
            class Pair(shared Integer first, shared Integer second) {}
            Record receiver() {print("receiver"); return Record(Fail.now());}
            """;
        for (String body : List.of("receiver().add(later(),later());", "Record(1).add(Fail.now(),later());", "Record(Fail.now());", "Pair(Fail.now(),later());")) {
            var result = helper.compile(common + "shared void run(){" + body + "}", dep);
            var execution = helper.runJava("-cp", helper.classes(result) + File.pathSeparator + dep, result.mainClass());
            assertNotEquals(0, execution.exit()); assertTrue(execution.output().contains("IllegalStateException: failed"));
            assertFalse(execution.output().contains("LATER"), execution.output());
        }
    }
    @Test void nullableSnapshotsAndNullableMethodsRemainBounded() throws Exception {
        var dep = temp.resolve("text");
        helper.javac(dep, "demo.Text", "package demo; public final class Text {public static String read(){return \"snapshot\";}}");
        execute("""
            import demo { Text }
            class Label(shared String name) {
                shared String? maybe(String? text) => text;
            }
            shared void run() {
                variable String? text=Text.read();
                if(exists saved=text) {
                    value label=Label(saved); text="changed";
                    print(label.name);
                    if(exists result=label.maybe(saved)) {print(result);}
                }
            }
            """, "snapshot\nsnapshot\n", dep);
        var result = helper.compile("import demo { Text } class Label(shared String name) {} shared void run(){Label(Text.read());}", dep);
        assertFalse(result.successful());
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin()==Diagnostic.Origin.UNSUPPORTED && d.message().contains("Possibly-null")));
    }
    @Test void crossPackageAliasesShadowingAndInvocationOwnedIdentities() throws Exception {
        var left = new SourceUnit("left.ceylon", "left", """
            shared interface Named { shared formal String name; }
            shared class Label(shared actual String name) satisfies Named { shared String render(String name) => name + this.name; }
            shared Named make(String name) => Label(name);
            """);
        var right = new SourceUnit("right.ceylon", "right", """
            shared class Label(shared String name) { shared String render(String name) => this.name + name; }
            """);
        var main = new SourceUnit("run.ceylon", "app", """
            import left { N=Named, A=Label, make }
            import right { B=Label }
            String read(N item) => item.name;
            shared void run() {
                value a=A("left"); value b=B("right");
                print(a.render("!")); print(b.render("?")); print(read(make("again")));
            }
            """);
        for (var batch : List.of(List.of(left,right,main),List.of(main,right,left))) {
            var result = CeylonJvmCompiler.compile(batch, RuntimeTestInputs.options(new EntryPoint("app","run"),temp.resolve("batch"+helper.sequence++)));
            var execution = helper.runJava("-cp", helper.classes(result).toString(), result.mainClass());
            assertEquals(0, execution.exit(), execution.output()); assertEquals("!left\nright?\nagain\n",execution.output());
        }
    }

    @Test void frontendStillOwnsInvalidObjectsAndMembers() throws Exception {
        RejectionBatch.reject(temp.resolve("semantic"), List.of(
                "interface Named {shared formal String name;} class Box() satisfies Named {}",
                "interface Named {shared formal String name;} class Box(shared actual Integer name) satisfies Named {}",
                "class Box(shared String name) {} void unused(){value b=Box(\"x\"); b.name=\"y\";}",
                "class Box() {String name=>\"x\";} void unused(){print(Box().name);}",
                "void unused(){print(this);}",
                "interface First {shared formal String name;} interface Second {shared formal String name;} "
                    + "class Both(shared actual String name) satisfies First & Second {}",
                "class Box(shared String name) {} void unused(){Box(1);}").stream()
                .map(text -> text + " shared void run(){}").toList(),
                d -> d.origin() == Diagnostic.Origin.SEMANTIC);
    }
    @Test void everyGeneratedBinaryCollidesBeforeEmission() throws Exception {
        for (String nested : List.of("$t0", "$t1", "$t1$holder")) {
            String source = nested.endsWith("$holder")
                    ? "abstract class Signal() of stop {} object stop extends Signal() {} shared void run(){}"
                    : "interface Named {shared formal String name;} class Box(shared actual String name) satisfies Named {} shared void run(){}";
            var root = temp.resolve("collision"+helper.sequence++);
            helper.javac(root, CeylonJvmCompiler.MAIN_CLASS + "$" + nested,
                    "package org.eclipse.ceylon.fenix.generated; public class Program$" + nested + " {}");
            for (var dependency : List.of(root, helper.jar(root))) {
                var output = temp.resolve("collision-output"+helper.sequence++);
                var failure = assertThrows(DependencyInputException.class, () -> CeylonJvmCompiler.compile(
                        List.of(new SourceUnit("collision.ceylon", "", source)),
                        RuntimeTestInputs.options(new EntryPoint("","run"),output,new JavaDependencyInputs(List.of(dependency))),
                        app -> {fail("Collision reached emission"); return null;}, stage -> fail("Collision reached publication")));
                assertTrue(failure.getMessage().contains("Program$"+nested),failure.toString());
                assertFalse(Files.exists(output));
            }
            if (nested.endsWith("$holder")) {
                var ordinary = execute("""
                    class Base() { shared Integer count => 1; }
                    class Derived() extends Base() {}
                    shared void run() { Base item = Derived(); print(item.count); }
                    """, "1\n", root);
                var classes = helper.classes(ordinary);
                var generated = classes.resolve("org/eclipse/ceylon/fenix/generated");
                try (var files = Files.list(generated)) {
                    assertEquals(List.of("Program$$t0.class", "Program$$t1.class", "Program.class"),
                            files.map(p -> p.getFileName().toString()).sorted().toList());
                }
            }
            Files.delete(temp.resolve("dependency.jar"));
        }
    }

    @Test void nestedObjectsResistHostileDependencyTypePrefixes() throws Exception {
        var root = temp.resolve("hostile");
        for (String name : List.of("java", "org", "demo", "String", "System", "AssertionError", "Program$$unused"))
            helper.javac(root, "org.eclipse.ceylon.fenix.generated." + name,
                    "package org.eclipse.ceylon.fenix.generated; public final class " + name + " {}");
        helper.javac(root, "demo.Numbers", "package demo; public final class Numbers {public static long next(){return 42;}}");
        for (var dependency : List.of(root, helper.jar(root)))
            execute("""
                import demo { Numbers }
                interface Named {shared formal String name;}
                class Label(shared actual String name) satisfies Named {
                    shared Integer number() => Numbers.next();
                }
                shared void run(){value label=Label("ready"); Named named=label; print(named.name); print(label.number());}
                """, "ready\n42\n", dependency);
    }

    @Test void voidDispatchReferenceParametersAndAnnotationAliases() throws Exception {
        execute("""
            import ceylon.language { expose=shared, implementation=actual, required=formal }
            interface Sink {expose required void accept(Label label);}
            class Label(expose String name) {}
            class Writer() satisfies Sink {
                expose implementation void accept(Label label) {
                    for(i in 1..3) {if(i==2){break;} print(label.name);}
                    return;
                }
            }
            expose void run(){Sink sink=Writer(); sink.accept(Label("written"));}
            """, "written\n");
    }

}
