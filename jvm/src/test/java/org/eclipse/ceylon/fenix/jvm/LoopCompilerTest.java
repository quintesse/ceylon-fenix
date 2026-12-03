package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.*;
import java.io.File;
import java.math.BigInteger;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.eclipse.ceylon.fenix.interop.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LoopCompilerTest {
    @TempDir(factory = JavaInteropCompilerTest.WorkspaceTemp.class) Path temp;
    JavaInteropCompilerTest helper;
    @BeforeEach void setup() { helper = new JavaInteropCompilerTest(); helper.temp = temp; }
    void run(String source, String expected, Path... dependencies) throws Exception {
        var result = helper.compile(source, dependencies);
        var classes = helper.classes(result);
        String cp = classes + String.join("", Arrays.stream(dependencies).map(p -> File.pathSeparator+p).toList());
        var execution = helper.runJava("-cp", cp, result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals(expected, execution.output());
        String map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(map.contains("test.ceylon\t"));
        try (var files = Files.walk(classes)) {
            assertEquals(List.of("org/eclipse/ceylon/fenix/generated/Program.class"),
                    files.filter(Files::isRegularFile).map(p -> classes.relativize(p).toString().replace('\\','/')).toList());
        }
    }
    void rejected(String source, Diagnostic.Origin origin) throws Exception {
        var output = temp.resolve("reject" + helper.sequence++);
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("bad.ceylon", "", source)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output),
                app -> { fail("Rejected batch reached emission"); return null; }, stage -> {});
        assertFalse(result.successful(), source);
        assertFalse(Files.exists(output));
        assertTrue(result.artifacts().isEmpty());
        assertTrue(result.diagnostics().stream().anyMatch(d -> d.origin() == origin
                && d.line() > 0 && d.column() > 0), source + result.diagnostics());
    }
    @Test void booleanWhileTransfersAndNearestTargets() throws Exception {
        run("""
            Boolean test(Integer n) { print(n); return n<4; }
            shared void run() {
                variable Integer n=0;
                while(test(n)) {
                    n=n+1;
                    if(n==2){continue;}
                    while(true){print(n*10);break;}
                    if(n==3){break;}
                }
                print(n);
                while(test(n)){n=n+1;continue;}
            }
            """, "0\n10\n1\n2\n30\n3\n3\n4\n");
    }
    @Test void existsWhileReadCountsAndTransferGuards() throws Exception {
        var root = temp.resolve("dependency");
        helper.javac(root, "demo.Reads", """
            package demo; public final class Reads {
                private static long n;
                public static String next(){return ++n<4 ? "v" : null;}
                public static long calls(){return n;}
            }
            """);
        run("""
            import demo { Reads }
            void present(String? text) {
                while(true){if(exists text){}else{continue;} print(text);break;}
                while(true){if(exists text){}else{break;} print(text);break;}
            }
            void absent(String? text) {
                while(true){if(exists text){continue;} Reads.next(); break;}
                while(true){if(exists text){break;} Reads.next(); break;}
            }
            shared void run(){
                while(exists s=Reads.next()){continue;}
                print(Reads.calls());
                while(exists s=Reads.next()){print(s);}
                print(Reads.calls());
                present("ok"); absent(null); print(Reads.calls());
            }
            """, "4\n5\nok\nok\n7\n", root);
    }
    @Test void frontendTransferAndFlowErrors() throws Exception {
        for (String source : List.of(
                "shared void run(){break;}", "shared void run(){continue;}",
                "shared void run(){while(true){break;print(1);}}",
                "shared void run(){while(true){continue;print(1);}}",
                "Integer f(){while(true){break;}} shared void run(){}"))
            rejected(source, Diagnostic.Origin.SEMANTIC);
    }
    @Test void spansSignsGroupingRadicesAndAliases() throws Exception {
        run("""
            import ceylon.language { Whole=Integer }
            Integer first(){for(i in 7..7){return i;}}
            shared void run(){
                for(i in 1..3){print(i);}
                for(Integer i in 3..1){print(i);}
                for(Whole i in ((-2)..(+(2)))){print(i);}
                for(i in #ff..$11111101){print(i);}
                for(i in 1_000..1k){print(i);}
                for(i in -#ffffffffffffffff..+$1){print(i);}
                for(i in 9..9){continue;}
                print(first());
            }
            """, "1\n2\n3\n3\n2\n1\n-2\n-1\n0\n1\n2\n255\n254\n253\n1000\n1\n7\n");
    }
    @Test void savedIntegerSpansKeepEndpointsAndReplayOriginalCursors() throws Exception {
        var result = helper.compile("""
            import ceylon.language { Whole=Integer }
            Integer endpoint(Integer n) { print(n*10); return n; }
            Range<Whole> make(Whole first, Whole last) => endpoint(first)..endpoint(last);
            Range<Integer> relay(Range<Integer> input) => input;
            void traverse(Range<Integer> input) {
                print(input.first);
                print(input.last);
                for (x in input) { print(x); }
            }
            void readBoundary(Integer first, Integer last) {
                value saved = first..last;
                for (x in saved) { print(x); continue; }
            }
            shared void run() {
                value saved = relay(make(3,1));
                traverse(saved);
                for (x in saved) { print(x); break; }
                for (x in saved) { print(x); }
                value left = saved.iterator();
                value right = saved.iterator();
                value a = left.next();
                value b = left.next();
                value c = right.next();
                if (!is Finished a) { print(a); }
                if (!is Finished b) { print(b); }
                if (!is Finished c) { print(c); }
                readBoundary(1,3);
                readBoundary(9223372036854775806,9223372036854775807);
                readBoundary(-9223372036854775807,-9223372036854775808);
                readBoundary(9223372036854775807,9223372036854775807);
                readBoundary(-9223372036854775808,-9223372036854775808);
                for (x in 6..5) { print(x); }
                for (x in {8}.sequence()) { print(x); }
            }
            """);
        var classes = helper.classes(result);
        var execution = helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("30\n10\n3\n1\n3\n2\n1\n3\n3\n2\n1\n3\n2\n3\n1\n2\n3\n"
                + "9223372036854775806\n9223372036854775807\n-9223372036854775807\n-9223372036854775808\n"
                + "9223372036854775807\n-9223372036854775808\n6\n5\n8\n", execution.output());
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(map.contains("test.ceylon\t"), map);
        assertTrue(RuntimeTestInputs.compiledCalls(classes).stream().anyMatch(call ->
                call.owner().asInternalName().equals("ceylon/language/span_") && call.name().equalsString("span")));
        assertFalse(Files.exists(classes.resolve("ceylon/language/Span.class")));
    }

    @Test void savedSpansUseNativeOffsetOnlyOnPull() throws Exception {
        var result = helper.compile("""
            shared void run() {
                Integer low = -9223372036854775808;
                Integer high = 9223372036854775807;
                print(high.successor);
                print(low.predecessor);
                value oneWay = low..0;
                for (x in oneWay) { print(x); break; }
                value tooWide = low..high;
                print(tooWide.first);
                print(tooWide.last);
                value cursor = tooWide.iterator();
                print("cursor created");
                value item = cursor.next();
                if (!is Finished item) { print(item); }
            }
            """);
        var classes = helper.classes(result);
        var execution = helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(1, execution.exit(), execution.output());
        assertTrue(execution.output().startsWith("-9223372036854775808\n9223372036854775807\n"
                + "-9223372036854775808\n-9223372036854775808\n9223372036854775807\ncursor created\n"
                + "Exception in thread \"main\" ceylon.language.OverflowException \"offset from -9223372036854775808 to 9223372036854775807 cannot be represented as a 64 bit integer.\"\n"
                + "\tat ceylon.language.Integer.offset("), execution.output());
        try (var loader = RuntimeTestInputs.loader(classes)) {
            var integer = loader.loadClass("ceylon.language.Integer");
            var neighbour = integer.getMethod("neighbour", long.class, long.class);
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> neighbour.invoke(null, Long.MAX_VALUE, 1L)).getCause();
            assertEquals("ceylon.language.OverflowException", failure.getClass().getName());
            assertEquals("9223372036854775807 has no neighbour with offset 1", failure.getMessage());
        }
    }

    @Test void storedSpanAndIndexedSequenceShareIterationWithoutSharingIndexSlots() throws Exception {
        var result = helper.compile("""
                Integer invalidFirst() { print("left"); throw AssertionError("left"); }
                Integer last() { print("right"); return 3; }
                shared void run() {
                    try {
                        value unavailable = invalidFirst()..last();
                        print(unavailable.first);
                    } catch (AssertionError failure) {
                        print("caught");
                    }
                    value saved = 1..3;
                    Integer?[] results = {4, null, 9}.sequence();
                    print(results.size);
                    print(results.getFromLast(0) else -1);
                    print(saved.first);
                    for (item in saved) { print(item); }
                }
                """);
        var classes = helper.classes(result);
        var run = helper.runJava("-Xverify:all", "-cp",
                classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("left\ncaught\n3\n9\n1\n1\n2\n3\n", run.output());
        String wide = "shared void run() { value wide = -9223372036854775808..9223372036854775807; ";
        var direct = helper.compile(wide + """
                value view = wide.sequence();
                print("ready");
                for (n in view) { print(n); break; }
            }
            """);
        var pull = helper.runJava("-Xverify:all", "-cp", helper.classes(direct).toString(), direct.mainClass());
        assertEquals(1, pull.exit(), pull.output());
        assertTrue(pull.output().startsWith("ready\nException in thread \"main\" ceylon.language.OverflowException"), pull.output());
        assertTrue(pull.output().contains("offset from -9223372036854775808 to 9223372036854775807 "
                + "cannot be represented as a 64 bit integer"), pull.output());
        RejectionBatch.reject(temp.resolve("partial-range-members"), List.of(
                wide + "value materialize = wide.sequence; value view = materialize(); print(\"ready\"); }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                && d.message().contains("Unsupported JVM scalar type: [Integer+]"));
    }

    @Test void integerSpansCrossSupportedBoundariesAndRejectUnsupportedUses() throws Exception {
        var result = helper.compile("""
            void read({Integer+} values) { for (i in values) { print(i); } }
            Range<Integer> make() => 1..2;
            shared void run() {
                variable Range<Integer> mutable = 1..2;
                mutable = 4..3;
                for (i in mutable) { print(i); }
                read(1..2);
                value retained = make;
                for (i in retained()) { print(i); }
            }
            """);
        var execution = helper.runJava("-Xverify:all", "-cp", helper.classes(result).toString(), result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("4\n3\n1\n2\n1\n2\n", execution.output());

        RejectionBatch.reject(temp.resolve("span-escapes"), List.of(
                "Integer[] widen(Range<Integer> r) => r; shared void run() { widen(1..2); }",
                "shared void run() { value saved = 1..2; print(saved.contains(1)); }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && switch (d.sourceName()) {
            case "case0/test.ceylon" -> d.message().contains("Unsupported value carrier");
            case "case1/test.ceylon" -> d.message().contains("Unsupported JVM scalar expression");
            default -> false;
        });
        var boundCursor = helper.compile("""
            shared void run(){
                value saved=1..2;
                value retained=saved.iterator;
                value first=retained().next();
                if(!is Finished first){print(first);}
            }
            """);
        assertFalse(boundCursor.successful());
        assertTrue(boundCursor.artifacts().isEmpty());
        assertTrue(boundCursor.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                && d.line() == 3 && d.column() > 0 && d.message().contains("Unsupported JVM scalar expression")),
                boundCursor.diagnostics().toString());
    }

    @Test void storedSpanTraversesWithAnExplicitStride() throws Exception {
        var compiled = helper.compile("shared void run() { value saved = 1..2; for (x in saved.by(2)) { print(x); } }");
        var execution = helper.runJava("-Xverify:all", "-cp", helper.classes(compiled).toString(), compiled.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("1\n", execution.output());
    }

    @Test void savedIntegerMeasuresKeepOriginalCasesAndIndependentCursors() throws Exception {
        var result = helper.compile("""
            Integer effect(Integer n) { print(n); return n; }
            Range<Integer>|[] make(Integer length) => effect(3):effect(length);
            []|Range<Integer> relay([]|Range<Integer> input) => input;
            Range<Integer>|[] savedSpan() { value span = 6..5; return span; }
            Range<Integer>|[] canonical() => relay([]);
            void replay(Range<Integer>|[] input) {
                if (nonempty present = input) {
                    print(present.first);
                    print(present.last);
                } else { print("empty"); }
                for (x in input) { print(x); }
                if (is Range<Integer> input) {
                    value left = input.iterator();
                    value right = input.iterator();
                    value a = left.next();
                    value b = left.next();
                    value c = right.next();
                    if (!is Finished a) { print(a); }
                    if (!is Finished b) { print(b); }
                    if (!is Finished c) { print(c); }
                } else {
                    for (x in input) {} else { print("finished"); }
                }
            }
            shared void run() {
                value saved = relay(make(2));
                replay(saved);
                replay(relay(make(0)));
                replay(relay(make(-1)));
                replay(savedSpan());
                replay(canonical());
                for (x in 7:9223372036854775807) { print(x); break; }
                for (x in 9..8) { print(x); }
                for (x in {18}.sequence()) { print(x); }
            }
            """);
        var classes = helper.classes(result);
        var execution = helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("3\n2\n3\n4\n3\n4\n3\n4\n3\n3\n0\nempty\nfinished\n3\n-1\nempty\nfinished\n"
                + "6\n5\n6\n5\n6\n5\n6\nempty\nfinished\n7\n9\n8\n18\n", execution.output());

        try (var loader = RuntimeTestInputs.loader(classes)) {
            var program = loader.loadClass(result.mainClass());
            var sequential = loader.loadClass("ceylon.language.Sequential");
            var factory = Arrays.stream(program.getDeclaredMethods())
                    .filter(m -> m.getReturnType() == sequential
                            && Arrays.equals(m.getParameterTypes(), new Class<?>[]{long.class}))
                    .findFirst().orElseThrow();
            factory.setAccessible(true);
            var measure = loader.loadClass("ceylon.language.Measure");
            var empty = loader.loadClass("ceylon.language.empty_");
            RuntimeTestInputs.assertLanguageOrigin(measure);
            RuntimeTestInputs.assertLanguageOrigin(empty);
            var singleton = empty.getMethod("get_").invoke(null);
            var positive = factory.invoke(null, 2L);
            assertEquals(measure, positive.getClass());
            var reified = loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType");
            var generic = loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor$Generic");
            var measureType = reified.getMethod("$getType$").invoke(positive);
            var element = generic.getMethod("getTypeArgument", int.class).invoke(measureType, 0);
            assertEquals(loader.loadClass("ceylon.language.Integer").getField("$TypeDescriptor$").get(null), element);
            assertSame(singleton, factory.invoke(null, 0L));
            assertSame(singleton, factory.invoke(null, -1L));
        }
    }

    @Test void integerMeasureTraversalWrapsButDemandedLastChecksNeighbour() throws Exception {
        var result = helper.compile("""
            shared void run() {
                Integer max = 9223372036854775807;
                value singleton = max:1;
                if (nonempty singleton) { print(singleton.last); }
                value once = singleton.iterator();
                value head = once.next();
                if (!is Finished head) { print(head); }
                value terminal = once.next();
                if (is Finished terminal) { print("finished"); }
                value wraps = max:2;
                value cursor = wraps.iterator();
                value first = cursor.next();
                value second = cursor.next();
                value end = cursor.next();
                value again = cursor.next();
                if (!is Finished first) { print(first); }
                if (!is Finished second) { print(second); }
                if (is Finished end) { print("finished"); }
                if (is Finished again) { print("still finished"); }
                if (is Range<Integer> wraps) { print(wraps.last); }
            }
            """);
        var classes = helper.classes(result);
        var execution = helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(1, execution.exit(), execution.output());
        assertTrue(execution.output().startsWith("9223372036854775807\n9223372036854775807\nfinished\n"
                + "9223372036854775807\n-9223372036854775808\nfinished\nstill finished\n"
                + "Exception in thread \"main\" ceylon.language.OverflowException \"9223372036854775807 has no neighbour with offset 1\"\n"
                + "\tat ceylon.language.Integer.neighbour("), execution.output());
        assertTrue(execution.output().contains("ceylon.language.Measure.getLast(Measure.ceylon:32)"), execution.output());
    }

    @Test void integerMeasureEmptyGuardsPreserveTheCheckedRangeComplement() throws Exception {
        var result = helper.compile("""
            Range<Integer>|[] measureOf(Integer size) => 3:size;
            Range<Integer>|[] relay(Range<Integer>|[] range) => range;
            void guards(Range<Integer>|[] input) {
                if (is Empty input) { print("empty"); }
                else {
                    print(input.first);
                    print(input.last);
                    for (x in relay(input)) { print(x); }
                }
                if (!(input is Empty)) {
                    value cursor = input.iterator();
                    if (!is Finished head = cursor.next()) { print(head); }
                } else { print("empty again"); }
                if (is [] input) { return; }
                for (x in relay(input)) { print(x); break; }
            }
            shared void run() {
                guards(measureOf(2));
                guards(8..7);
                guards(measureOf(0));
                guards([]);
            }
            """);
        var classes = helper.classes(result);
        var execution = helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("3\n4\n3\n4\n3\n3\n8\n7\n8\n7\n8\n8\nempty\nempty again\nempty\nempty again\n",
                execution.output());
    }

    @Test void integerMeasuresRunCheckedConsumersAndRejectUnsupportedTransfers() throws Exception {
        var result = helper.compile("""
            Range<Integer>|[] measured(Integer size) { print(size); return 1:size; }
            Range<Integer>|[] make() => 1:2;
            void read({Integer*} values) { for (n in values) { print(n); } }
            shared void run() {
                variable Range<Integer>|[] mutable = 1:2;
                mutable = 4:2;
                for (n in mutable) { print(n); }
                read(1:2);
                value retained = make;
                for (n in retained()) { print(n); }
                value saved = 1:2;
                if (is Range<Integer> saved) { for (n in saved.by(2)) { print(n); } }
                print(saved.first);
                for (n in {for (i in saved) i}) { print(n); }
                value cursor = saved.iterator;
                if (!is Finished first = cursor().next()) { print(first); }
                value capture = measured(2).iterator;
                print("captured");
                value left = capture();
                value right = capture();
                if (!is Finished head = left.next()) { print(head); }
                if (!is Finished tail = left.next()) { print(tail); }
                if (!is Finished head = right.next()) { print(head); }
                if (is Finished exhausted = left.next()) { print("left done"); }
                value captureEmpty = measured(0).iterator;
                if (is Finished exhausted = captureEmpty().next()) { print("empty done"); }
            }
            """);
        var classes = helper.classes(result);
        var execution = helper.runJava("-Xverify:all", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("4\n5\n1\n2\n1\n2\n1\n1\n1\n2\n1\n2\ncaptured\n1\n2\n1\nleft done\n0\nempty done\n",
                execution.output());
        assertTrue(RuntimeTestInputs.compiledCalls(classes).stream().anyMatch(call ->
                call.owner().asInternalName().equals("ceylon/language/Iterable") && call.name().equalsString("iterator")
                        && call.type().equalsString("()Lceylon/language/Iterator;")));

        RejectionBatch.reject(temp.resolve("measure-escapes"), List.of(
                "void read(Integer[] values) {} shared void run() { read(1:2); }",
                "Integer[] widen(Range<Integer>|[] r) => r; shared void run() { widen(1:2); }",
                "shared void run() { value saved = 1:2; if (nonempty saved) { print(saved.contains(1)); } }",
                "void widen(Integer[] input) {} shared void run() { value saved = 1:2; if (is Empty saved) {} else { widen(saved); } }",
                "shared void run() { value saved = 1:2; if (is Empty saved) {} else { print(saved.contains(1)); } }",
                "void measureChar(Character first) { value saved = first:2; } shared void run() {}"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && switch (d.sourceName()) {
            case "case0/test.ceylon", "case1/test.ceylon", "case3/test.ceylon" ->
                    d.message().contains("Unsupported value carrier");
            case "case2/test.ceylon", "case4/test.ceylon" -> d.message().contains("Unsupported JVM scalar expression");
            case "case5/test.ceylon" -> d.message().contains("Stored measure values require supported JVM range and Empty transport");
            default -> false;
        });
    }

    @Test void integerRangeCollectionOperationsDispatchAndPreserveViewOwners() throws Exception {
        var result = helper.compile("""
            Comparison parity(Integer x, Integer y) => (x%2) <=> (y%2);
            Integer[] slice(Range<Integer> input) => input[0..2];
            Integer[] reverse(Integer[] input) => input.sequence().reversed;
            void emit(Integer[] xs) { for (x in xs) { print(x); } }
            void inspect(Range<Integer> input) {
                print(input.size);
                print(input[0]);
                print(input.get(1) else -1);
                print(input.getFromFirst(-1) else -1);
                emit(input.reversed);
                emit(input.span(2, 0));
                emit(input[1...]);
                emit(input[...1]);
                emit(input[1:2]);
            }
            shared void run() {
                inspect(9..5);
                value input = 5:4;
                if (nonempty input) {
                    inspect(input);
                    value view = slice(input);
                    value reversed = reverse(view);
                    emit(reversed);
                    emit(reversed.sort(parity));
                    emit(view);
                }
                value arrayBacked = {11, 12, 13}.sequence();
                emit(reverse(arrayBacked).exceptLast);
            }
            """);
        var classes = helper.classes(result);
        var execution = helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("5\n9\n8\n-1\n5\n6\n7\n8\n9\n7\n8\n9\n8\n7\n6\n5\n9\n8\n8\n7\n"
                + "4\n5\n6\n-1\n8\n7\n6\n5\n7\n6\n5\n6\n7\n8\n5\n6\n7\n"
                + "7\n6\n5\n6\n7\n5\n5\n6\n7\n13\n12\n", execution.output());

    }

    @Test void integerRangeSlicesKeepOriginalClippingAndSignedBoundaries() throws Exception {
        var result = helper.compile("""
            void emit(Integer[] xs) {
                if (is Empty xs) { print("empty"); }
                else { for (x in xs) { print(x); } }
            }
            Integer[] justSlice(Range<Integer> input) => input[2..0];
            shared void run() {
                value descending = 9..5;
                print(descending[-9223372036854775808] else -1);
                print(descending[9223372036854775807] else -1);
                emit(descending[-2..2]);
                emit(descending[-2..-1]);
                emit(descending.measure(0, 0));
                value signed = 0..-9223372036854775808;
                print(signed.size);
                value measure = 5:4;
                if (is Empty measure) { return; }
                print(measure.size);
                if (nonempty measure) {
                    print(measure[9223372036854775807] else -1);
                    emit(measure.span(-1, 0));
                    emit(measure.measure(-1, 2));
                    emit(measure[3:5]);
                    emit(measure[9...]);
                    emit(measure[...-1]);
                    emit(justSlice(measure));
                }
                value singleton = 5:1;
                if (is Range<Integer> singleton) { emit(singleton.spanTo(0)); }
            }
            """);
        var execution = helper.runJava("-cp", helper.classes(result).toString(), result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("-1\n-1\n9\n8\n7\nempty\nempty\n-9223372036854775807\n"
                + "4\n-1\n4\n5\n4\n5\n8\nempty\nempty\n7\n6\n5\n5\n", execution.output());
    }

    @Test void integerRangeFailuresReachTheOriginalDemandedOperation() throws Exception {
        var sources = List.of(
                "value range = 0..9223372036854775807; print(range.size);",
                "value range = 9223372036854775806..9223372036854775807; print(range[2] else -1);",
                "value range = 9223372036854775807..-9223372036854775808; print(range.reversed.first); print(range.reversed.size);",
                "value range = 5:4; if (nonempty range) { value slice = range.spanTo(0); print(slice.size); }",
                "value range = 0..4294967295; value slice = range[0...]; value sorted = slice.sort(compare); print(sorted.size);");
        var failures = List.of(
                "ceylon.language.OverflowException \"size of range\"",
                "ceylon.language.OverflowException \"9223372036854775806 has no neighbour with offset 2\"",
                "ceylon.language.OverflowException \"offset from -9223372036854775808 to 9223372036854775807 cannot be represented as a 64 bit integer.\"",
                "ceylon.language.AssertionError \"Assertion failed: must be nonempty",
                "ceylon.language.OverflowException \"4294967296 cannot be safely converted into a 32-bit integer\"");
        var sites = List.of("ceylon.language.Span.getSize(Span.ceylon:82)",
                "ceylon.language.Span.getFromFirst(Span.ceylon:126)",
                "ceylon.language.Span.getSize(Span.ceylon:77)",
                "ceylon.language.Measure.spanTo(Measure.ceylon:196)",
                "ceylon.language.Array.createArrayFromList(Array.java:289)");
        for (int i = 0; i < sources.size(); i++) {
            var result = helper.compile("Comparison compare(Integer x, Integer y) { print(\"compared\"); return x<=>y; }"
                    + "shared void run() { " + sources.get(i) + " }");
            var classes = helper.classes(result);
            var execution = helper.runJava("-cp", classes.toString(), result.mainClass());
            assertEquals(1, execution.exit(), execution.output());
            var prefix = i == 2 ? "-9223372036854775808\n" : "";
            assertTrue(execution.output().startsWith(prefix + "Exception in thread \"main\" " + failures.get(i)), execution.output());
            assertFalse(execution.output().contains("compared"), execution.output());
            assertTrue(execution.output().contains(sites.get(i)), execution.output());
        }
    }

    @Test void sortingSlicedRangeChecksNativeListSizeBeforeComparing() throws Exception {
        var result = helper.compile("""
                Comparison compare(Integer left, Integer right) {
                    print("compared");
                    return left <=> right;
                }
                shared void run() {
                    value range = 0..4294967295;
                    value sorted = range[0...].sort(compare);
                    print(sorted.size);
                }
                """);
        var classes = helper.classes(result);
        var run = helper.runJava("-Xmx32m", "-Xverify:all",
                "-cp", classes.toString(), result.mainClass());
        assertEquals(1, run.exit(), run.output());
        assertTrue(run.output().startsWith("Exception in thread \"main\" ceylon.language.OverflowException "
                + "\"4294967296 cannot be safely converted into a 32-bit integer\""), run.output());
        assertFalse(run.output().contains("compared"), run.output());
        assertFalse(Files.exists(classes.resolve("ceylon/language/OverflowException.class")));
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(map.contains("test.ceylon\t7\t"), map);
    }

    @Test void retainedRangeOrderingCopiesTheOriginalListAtInvocation() throws Exception {
        var result = helper.compile("""
                Range<Integer> receiver(Integer first, Integer last) {
                    print("receiver");
                    return first..last;
                }
                Comparison comparing(Integer left, Integer right) {
                    print("compare");
                    return left <=> right;
                }
                Comparison(Integer,Integer) make() {
                    print("callback");
                    return comparing;
                }
                shared void run() {
                    value ordering = receiver(9,7).sort;
                    print("retained");
                    for (n in ordering(make())) { print(n); }
                    for (n in ordering(make())) { print(n); }
                }
                """);
        var classes = helper.classes(result);
        var run = helper.runJava("-Xverify:all",
                "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("receiver\nretained\ncallback\ncompare\ncompare\n7\n8\n9\n"
                + "callback\ncompare\ncompare\n7\n8\n9\n", run.output());
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(map.contains("test.ceylon\t14\t"), map);
        assertTrue(RuntimeTestInputs.compiledCalls(classes).stream().anyMatch(call ->
                call.owner().asInternalName().equals("ceylon/language/Range") && call.name().equalsString("sort")));
    }

    @Test void measureSlicesReplayTheOriginalReverseWithNoOtherRangeOwner() throws Exception {
        var result = helper.compile("""
            Integer index(Integer i) { print(i); return i; }
            Range<Integer>|[] input() { print("input"); return 5:4; }
            shared void run() {
                value measured = input();
                if (nonempty measured) {
                    value reversed = measured[index(2)..index(0)];
                    print("slice");
                    for (n in reversed) { print(n); }
                    print("replay");
                    for (n in reversed) { print(n); }
                    if (is Empty missing = measured[...index(-1)]) { print("empty"); }
                    try {
                        value invalid = measured.spanTo(index(0));
                        print(invalid.size);
                    } catch (AssertionError failure) {
                        print("original assertion");
                    }
                }
            }
            """);
        var classes = helper.classes(result);
        var execution = helper.runJava("-Xverify:all", "-cp",
                classes.toString(), result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("input\n2\n0\nslice\n7\n6\n5\nreplay\n7\n6\n5\n-1\nempty\n0\noriginal assertion\n", execution.output());
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(map.contains("test.ceylon\t7\t"), map);
        var calls = RuntimeTestInputs.compiledCalls(classes);
        assertTrue(calls.stream().anyMatch(call ->
                call.owner().asInternalName().equals("ceylon/language/measure_") && call.name().equalsString("measure")));
        assertTrue(calls.stream().anyMatch(call ->
                call.owner().asInternalName().equals("ceylon/language/Range") && call.name().equalsString("spanTo")));
        assertFalse(calls.stream().anyMatch(call -> call.owner().asInternalName().equals("ceylon/language/span_")));
    }

    @Test void rangeSliceUsesTheHistoricalVirtualExceptLast() throws Exception {
        var result = helper.compile("""
            Integer[] tailCut(Integer[] input) => input.exceptLast;
            shared void run() {
                value interval = 3..6;
                for (n in tailCut(interval[0..2])) { print(n); }
            }
            """);
        var classes = helper.classes(result);
        var execution = helper.runJava("-Xverify:all", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("3\n4\n", execution.output());
        assertTrue(RuntimeTestInputs.compiledCalls(classes).stream().anyMatch(call ->
                call.owner().asInternalName().equals("ceylon/language/Sequential")
                        && call.name().equalsString("getExceptLast")));
    }

    @Test void retainedRangeOrderComposesWithWidenedPositionalDispatch() throws Exception {
        var result = helper.compile("""
                Integer[] clip(Integer[] items) => items.span(0,1);
                Comparison compare(Integer left, Integer right) {
                    print(left);
                    print(right);
                    return left <=> right;
                }
                shared void run() {
                    value range = 3..1;
                    value clipped = range[0..1];
                    value order = clipped.sort;
                    print("retained");
                    for (n in order(compare)) { print(n); }
                    for (n in clip(clipped)) { print(n); }
                }
                """);
        var classes = helper.classes(result);
        var run = helper.runJava("-Xverify:all",
                "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("retained\n2\n3\n2\n3\n3\n2\n", run.output());
    }

    @Test void integerRangeDerivedSliceMethodsMatchBracketSyntax() throws Exception {
        var result = helper.compile("""
            void emit(Integer[] xs) { for (x in xs) { print(x); } }
            Integer[] namedSpan(Integer[] xs) => xs.span(1, 0);
            Integer[] bracketSpan(Integer[] xs) => xs[1..0];
            void compareSlices(Integer[] xs) {
                emit(namedSpan(xs));
                emit(bracketSpan(xs));
                emit(xs.spanFrom(1));
                emit(xs[1...]);
                emit(xs.spanTo(1));
                emit(xs[...1]);
                emit(xs.measure(1, 2));
                emit(xs[1:2]);
            }
            shared void run() {
                value bounded = 5:4;
                if (nonempty bounded) {
                    compareSlices(bounded[0..2].reversed);
                }
                compareSlices({7,6,5}.sequence());
            }
            """);
        var execution = helper.runJava("-cp", helper.classes(result).toString(), result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("6\n7\n6\n7\n6\n5\n6\n5\n7\n6\n7\n6\n6\n5\n6\n5\n".repeat(2), execution.output());
    }

    @Test void integerRangeBackedViewsExecuteCheckedConsumersAndRejectUnsupportedTransfers() throws Exception {
        var result = helper.compile("""
            void sequence() {
                value range = 1..3;
                for (item in range.sequence()) { print(item); }
            }
            void sort() {
                value range = 1..3;
                for (item in range.sort((Integer x, Integer y) => x <=> y)) { print(item); }
            }
            void retainedSort() {
                value range = 3..1;
                value result = range[0..1];
                value sorted = result.sort;
                for (item in sorted((Integer x, Integer y) => x <=> y)) { print(item); }
            }
            Integer[] retain(Integer[] xs) => xs.exceptLast;
            void retainedSlice() {
                value range = 1..3;
                for (item in retain(range[0..1])) { print(item); }
            }
            {Integer*} widen(Integer[] xs) => xs;
            void widenedSlice() {
                value range = 1..3;
                for (item in widen(range[0..1])) { print(item); }
            }
            shared void run() {
                sequence();
                sort();
                retainedSort();
                retainedSlice();
                widenedSlice();
                value measured = 1:3;
                print(measured.size);
            }
            """);
        var execution = helper.runJava("-Xverify:all", "-cp", helper.classes(result).toString(), result.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("1\n2\n3\n1\n2\n3\n2\n3\n1\n1\n2\n3\n", execution.output());

        RejectionBatch.reject(temp.resolve("range-derived-escapes"), List.of(
                "shared void run() { value range = 1..3; value result = range[0..1]; variable Integer[] retained = result; }",
                "void retain(Integer[] xs) { value saved = xs.span; } shared void run() { value range = 1..3; retain(range[0..2]); }",
                "shared void run() { value range = 1:3; print(range[0] else -1); }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && switch (d.sourceName()) {
            case "case0/test.ceylon" -> d.message().contains("Unsupported value carrier");
            case "case1/test.ceylon" -> d.message().contains("Unsupported JVM scalar expression");
            case "case2/test.ceylon" -> d.message().contains("Indexed reads require");
            default -> false;
        });
        var reslice = helper.compile("""
            Integer[] reslice(Integer[] xs) => xs.span(0, 1);
            shared void run() { value range = 1..3; value result = reslice(range[0..2]).exceptLast; }
            """);
        assertFalse(reslice.successful());
        assertTrue(reslice.artifacts().isEmpty());
        assertTrue(reslice.diagnostics().stream().anyMatch(d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                && d.sourceName().endsWith("/Sequence.ceylon") && d.line() > 0 && d.column() > 0
                && d.message().contains("Refinement of inherited runtime members")), reslice.diagnostics().toString());
    }

    @Test void extremeEndpointsFinalContinueAndExactDistance() throws Exception {
        run("""
            shared void run(){
                for(i in 9223372036854775806..9223372036854775807){print(i);continue;}
                for(i in -9223372036854775807..(-9223372036854775808)){print(i);continue;}
                for(i in -9223372036854775808..-9223372036854775807){print(i);}
                for(i in 9223372036854775807..9223372036854775806){print(i);}
                for(i in -9223372036854775808..-9223372036854775808){print(i);continue;}
                for(i in 9223372036854775807..9223372036854775807){print(i);continue;}
                for(i in 0..9223372036854775807){print(i);break;}
                for(i in 9223372036854775807..0){print(i);break;}
                for(i in -9223372036854775808..-1){print(i);break;}
                for(i in -1..-9223372036854775808){print(i);break;}
            }
            """, "9223372036854775806\n9223372036854775807\n-9223372036854775807\n-9223372036854775808\n"
                + "-9223372036854775808\n-9223372036854775807\n9223372036854775807\n9223372036854775806\n"
                + "-9223372036854775808\n9223372036854775807\n0\n9223372036854775807\n-9223372036854775808\n-1\n");
    }
    @Test void mixedNestedLoopsDisjointBindingsAndReturn() throws Exception {
        run("""
            Integer answer(){for(i in 3..1){while(true){return i;}}}
            shared void run(){
                for(i in 1..2){
                    while(true){
                        for(j in 3..1){if(j==2){continue;}if(j==1){break;}print(i*j);}
                        break;
                    }
                    if(i==1){continue;}print(20);
                }
                for(i in 8..8){print(i);}
                while(true){for(i in 9..9){continue;}break;}
                print(answer());
            }
            """, "3\n6\n20\n8\n3\n");
    }

    @Test void literalValidationCannotBeBypassedByGrouping() throws Exception {
        for (String endpoint : List.of("9223372036854775808", "-(9223372036854775808)",
                "+9223372036854775808", "((9223372036854775808))", "#10000000000000000", "$"+"1".repeat(65)))
            rejected("shared void run(){for(i in "+endpoint+"..1){break;}}", Diagnostic.Origin.CODEGEN);
    }
    @Test void iteratorImmutabilityScopeAndReturnFlowRemainSemantic() throws Exception {
        for (String source : List.of(
                "shared void run(){for(i in 1..3){i=2;}}",
                "shared void run(){for(i in 1..3){}print(i);}",
                "shared void run(){for(i in 1..3){continue;print(i);}}",
                "Integer f(){for(i in 1..3){break;}} shared void run(){}",
                "Integer f(){for(i in 1..3){continue;}} shared void run(){}"))
            rejected(source, Diagnostic.Origin.SEMANTIC);
    }
    @Test void nullableSnapshotsPostGuardViewsAndExistsBreak() throws Exception {
        var root = temp.resolve("dependency");
        helper.javac(root, "demo.Reads", """
            package demo; public final class Reads {
                private static long n;
                public static String next(){n++;return "present";}
                public static long calls(){return n;}
                public static void nullable(String text){System.out.println(text==null ? "NULL" : text);}
            }
            """);
        run("""
            import demo { Reads }
            void nullGuard(String? text){
                for(i in 1..1){if(exists text){continue;} Reads.nullable(text);}
                for(i in 1..1){if(exists text){break;} Reads.nullable(text);}
            }
            shared void run(){
                while(exists line=Reads.next()){print(line);break;}
                print(Reads.calls());
                variable String? source="snapshot";
                for(i in 1..2){
                    if(exists saved=source){source=null;print(saved);continue;}else{Reads.nullable(source);}
                }
                nullGuard(null);nullGuard("skip");
                String? text="post";
                for(i in 1..1){if(exists text){}else{continue;}print(text);}
                for(i in 1..1){if(exists text){}else{break;}print(text);}
            }
            """, "present\n1\nsnapshot\nNULL\nNULL\nNULL\npost\npost\n", root);
    }
    @Test void throwingCallsAndEvaluationOrderAreUnchanged() throws Exception {
        var root = temp.resolve("dependency");
        helper.javac(root, "demo.Effects", """
            package demo; public final class Effects {
                private static long n;
                public static long next(){System.out.println(++n);return n;}
                public static void pair(long a,long b){System.out.println(a*10+b);}
                public static boolean yes(){System.out.println("YES");return true;}
                public static void fail(){throw new IllegalStateException("LOOP FAILURE");}
            }
            """);
        run("""
            import demo { Effects }
            shared void run(){for(i in 1..2){
                if(false && Effects.yes()){break;}
                if(true || Effects.yes()){Effects.pair(Effects.next(),Effects.next());}
                continue;
            }}
            """, "1\n2\n12\n3\n4\n34\n", root);
        var result=helper.compile("import demo {Effects} shared void run(){for(i in 1..2){Effects.fail();Effects.next();}}", root);
        var classes=helper.classes(result);
        var execution=helper.runJava("-cp", classes+File.pathSeparator+root, result.mainClass());
        assertEquals(1, execution.exit());
        assertTrue(execution.output().contains("java.lang.IllegalStateException: LOOP FAILURE"));
        assertFalse(execution.output().contains("\n1\n"));
        var emitted=Files.readString(classes.getParent().resolve("src/org/eclipse/ceylon/fenix/generated/Program.java"));
        assertFalse(emitted.contains("catch"));
    }
    @Test void generatedSmallSpansMatchBigIntegerOracle() throws Exception {
        var source = new StringBuilder();
        var calls = new StringBuilder("shared void run(){");
        var expected = new StringBuilder();
        int sequence = 0;
        for (int first=-3; first<=3; first++) for (int last=-3; last<=3; last++) {
            String name = "span" + sequence++;
            source.append("void ").append(name).append("(){"); calls.append(name).append("();");
            for (boolean skipEven : List.of(false, true)) for (int limit : List.of(2, 20)) {
                String loop = "variable Integer n=0; for(i in " + first + ".." + last
                        + "){n=n+1;if(n>"+limit+"){break;}"
                        + (skipEven ? "if(i%2==0){continue;}" : "") + "print(i);}print(\"end\");";
                // Ceylon has no standalone statement blocks: use a Boolean branch for scope.
                source.append("if(true){").append(loop).append('}');
                BigInteger current=BigInteger.valueOf(first), end=BigInteger.valueOf(last);
                BigInteger step=BigInteger.valueOf(first<=last ? 1 : -1);
                for (int visits=1; visits<=limit; visits++) {
                    if (!skipEven || current.remainder(BigInteger.TWO).signum()!=0)
                        expected.append(current).append('\n');
                    if (current.equals(end)) break;
                    current=current.add(step);
                }
                expected.append("end\n");
            }
            source.append('}');
        }
        run(source.append(calls).append('}').toString(), expected.toString());
    }
    @Test void existsWhileInsideRangeAndRangeInsideExists() throws Exception {
        var root=temp.resolve("dependency");
        helper.javac(root, "demo.Reads", """
            package demo; public final class Reads {
                private static long n;
                public static String next(){n++;return "v";}
                public static long calls(){return n;}
            }
            """);
        run("""
            import demo {Reads}
            shared void run(){
                for(i in 1..2){
                    while(exists text=Reads.next()){
                        for(j in 3..1){if(j==2){continue;}if(j==1){break;}print(i*j);}
                        if(i==1 && Reads.calls()==1){continue;}
                        print(text);break;
                    }
                }
                print(Reads.calls());
            }
            """, "3\n3\nv\n6\nv\n3\n", root);
    }
}
