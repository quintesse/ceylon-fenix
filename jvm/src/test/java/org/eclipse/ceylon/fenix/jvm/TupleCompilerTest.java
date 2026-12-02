package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Proxy;
import java.net.URLClassLoader;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class TupleCompilerTest extends StreamCompilerTestSupport {
    @Test void tupleLetEvaluatesOnceAndBindsCheckedPositionsWithoutReadingHalves() throws Exception {
        String fixture = """
                Integer[][2] split(Integer[] xs, Integer cut) {
                    print("rhs");
                    return xs.slice(cut);
                }
                Integer[][2] pair(Integer[] first, Integer[] second) => [first,second];
                Integer[] firstBinding(Integer[][2] p) { let ([a,b] = p); return a; }
                Integer[] secondBinding(Integer[][2] p) { let ([a,b] = p); return b; }
                void show(Integer[] xs) { for (x in xs) { print(x); } }
                shared void run() {
                    value terminal = {2,3}.sequence().append({4,5}.sequence());
                    let ([before,after] = split([0,1,*terminal],2));
                    show(before);
                    show(after);
                    let ([number,word] = [7,"tag"]);
                    print(number+1);
                    print(word);
                    Integer? missing = null;
                    let ([maybe,tail] = [missing,9]);
                    print(maybe else -1);
                    print(tail);
                    value tagged = ["tag",1,2].slice(1);
                    let ([head,rest] = tagged);
                    if (is String label = head.first) { print(label); }
                    if (is Integer n = rest.first) { print(n); }
                }
                """;
        var output = temp.resolve("tuple-let");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                rhs
                0
                1
                2
                3
                4
                5
                8
                tag
                -1
                9
                tag
                1
                """, run.output());
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var type = privateClass(program, fixedTupleSlots(app).sequential());
            var left = Proxy.newProxyInstance(loader, new Class<?>[]{type}, (p, method, args) -> { throw new AssertionError(method); });
            var right = Proxy.newProxyInstance(loader, new Class<?>[]{type}, (p, method, args) -> { throw new AssertionError(method); });
            var pair = sourceMethod(program, app, fixture, " pair(").invoke(null, left, right);
            assertSame(left, sourceMethod(program, app, fixture, " firstBinding(").invoke(null, pair));
            assertSame(right, sourceMethod(program, app, fixture, " secondBinding(").invoke(null, pair));
        }
    }

    @Test void tupleLetStopsFollowingStatementsWhenTheRightHandSideThrows() throws Exception {
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", """
                [Integer,String] make(Integer divisor) {
                    print("rhs");
                    return [1/divisor,"tag"];
                }
                shared void run() {
                    print("before");
                    let ([number,word] = make(0));
                    print(word);
                }
                """)), new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("tuple-let-failure")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(1, run.exit(), run.output());
        assertTrue(run.output().startsWith("before\nrhs\n"), run.output());
        assertTrue(run.output().contains("ArithmeticException"), run.output());
        assertFalse(run.output().lines().anyMatch(line -> line.equals("tag")), run.output());
    }

    @Test void tupleLetKeepsOwnerEscapesAndOtherPatternsOutsideTheSubset() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-let-boundaries"), List.of(
                """
                Integer[][2] split(Integer[] xs, Integer cut) => xs.slice(cut);
                shared void run() {
                    value inner = {1,2}.sequence().append({3,4}.sequence());
                    value xs = inner.append({5,6}.sequence());
                    let ([before,after] = split(xs,4));
                    variable Integer[] escaped = before;
                    print(escaped.size);
                }
                """,
                """
                Integer[][2] split(Integer[] xs) => xs.slice(1);
                shared void run() {
                    let ([before,after] = split([0,1]));
                    print(after.slice(0).first.size);
                }
                """,
                "void unused() { let ([[a,b],c] = [[1,2],3]); print(a); }",
                "void unused() { let ([a,*rest] = [1,2]); print(a); }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("tuple-expression-and-loop-patterns"), List.of(
                "Integer unused() => let ([a,b] = [1,2]) a+b;",
                "void unused() { for ([a,*rest] in {[1,2]}) { print(a); } }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("tuple-let-arity"), List.of(
                "void unused() { let ([a,b,c] = [1,2]); print(a); }"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC);
    }

    @Test void tupleSplitUsesOriginalPairOrderAndPreservesPhysicalHalves() throws Exception {
        String fixture = """
                [Integer+] left() => {2,3}.sequence();
                [Integer+] right() => {4,5}.sequence();
                [] vacant() => [];
                [Integer,Integer] closed() => [7,8];
                [Integer,Integer,Integer+] pack([Integer+] tail) => [0,1,*tail];
                [Integer,Integer,Integer*] packMaybe(Integer[] tail) => [0,1,*tail];
                [Integer?+] nullableTail(Integer? item) => {item,3}.sequence();
                Integer[][2] splitWide(Integer[] xs, Integer cut) => xs.slice(cut);
                Integer[][2] splitExact([Integer,Integer,Integer+] xs, Integer cut) => xs.slice(cut);
                Integer?[][2] splitNullable(Integer?[] xs) => xs.slice(1);
                Integer[] before(Integer[][2] pair) => pair.first;
                Integer[] after(Integer[][2] pair) => pair[1];
                void show(Integer[] xs) { for (item in xs) { print(item); } }
                void showBoth(Integer[][2] pair) {
                    show(before(pair));
                    show(after(pair));
                }
                <String|Integer>[][2] tagged([String,Integer,Integer] xs) => xs.slice(1);
                void showTagged(<String|Integer>[][2] pair) {
                    if (is String label = pair.first.first) { print(label); }
                    if (is Integer n = pair[1].first) { print(n); }
                }
                shared void run() {
                    value joined = left().append(right());
                    value opened = pack(joined);
                    showBoth(splitWide(opened,2));
                    showBoth(splitExact(opened,2));
                    showBoth(splitWide(closed(),0));
                    showBoth(closed().slice(0));
                    showBoth(splitWide(left(),0));
                    showBoth(splitWide(joined,2));
                    print(before(splitWide([],0)).size);
                    print(after(splitWide([],0)).size);
                    showTagged(tagged(["tag",1,2]));
                    value nullable = [0,null];
                    value parts = nullable.slice(1);
                    for (item in parts.first) { print(item else -9); }
                    for (item in parts[1]) { print(item else -9); }
                    value openNullable = splitNullable([0,*nullableTail(null)]);
                    for (item in openNullable.first) { print(item else -9); }
                    for (item in openNullable[1]) { print(item else -9); }
                    showBoth(splitWide(packMaybe([]),2));
                }
                """;
        var output = temp.resolve("tuple-split");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                0
                1
                2
                3
                4
                5
                0
                1
                2
                3
                4
                5
                7
                8
                7
                8
                2
                3
                2
                3
                4
                5
                0
                0
                tag
                1
                0
                -9
                0
                -9
                3
                0
                1
                """, run.output());
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var pack = sourceMethod(program, app, fixture, " pack(");
            var wide = sourceMethod(program, app, fixture, " splitWide(");
            var exact = sourceMethod(program, app, fixture, " splitExact(");
            var before = sourceMethod(program, app, fixture, " before(");
            var after = sourceMethod(program, app, fixture, " after(");
            var left = sourceMethod(program, app, fixture, " left(").invoke(null);
            var right = sourceMethod(program, app, fixture, " right(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " vacant(").invoke(null);
            var closed = sourceMethod(program, app, fixture, " closed(").invoke(null);
            var joinedType = app.objects().stream().filter(t -> t.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var operand = privateClass(program, joinedType.state().getFirst().type());
            var join = privateClass(program, joinedType.type()).getDeclaredConstructor(operand, operand);
            join.setAccessible(true);
            var joined = join.newInstance(left, right);
            var opened = pack.invoke(null, joined);
            for (var split : List.of(wide, exact)) {
                var pair = split.invoke(null, opened, 2L);
                var prefix = before.invoke(null, pair);
                assertSame(opened.getClass(), prefix.getClass());
                assertSame(empty, fieldValue(prefix, "terminal"));
                assertNotSame(fieldValue(opened, "prefix"), fieldValue(prefix, "prefix"));
                assertArrayEquals((Object[]) fieldValue(opened, "prefix"), (Object[]) fieldValue(prefix, "prefix"));
                assertSame(joined, after.invoke(null, pair));
            }
            var closedPair = wide.invoke(null, closed, 0L);
            assertSame(empty, before.invoke(null, closedPair));
            var closedSuffix = after.invoke(null, closedPair);
            assertNotSame(closed, closedSuffix);
            assertNotSame(fieldValue(closed, "prefix"), fieldValue(closedSuffix, "prefix"));
            assertSame(left, after.invoke(null, wide.invoke(null, left, 0L)));
            var joinedPair = wide.invoke(null, joined, 2L);
            assertSame(left, before.invoke(null, joinedPair));
            assertSame(right, after.invoke(null, joinedPair));

            var slots = fixedTupleSlots(app);
            var sequence = privateClass(program, slots.sequential());
            var sizeSlot = sequenceSizeSlot(sequence);
            var emptyRead = sequenceOperation(sequence, boolean.class, "empty query");
            var span = sequenceCapability(program, sequence, "terminal span", long.class, long.class);
            var trace = new ArrayList<String>();
            var terminalFailure = new IllegalStateException("prefix terminal");
            var failSpan = new java.util.concurrent.atomic.AtomicBoolean();
            var proxy = Proxy.newProxyInstance(loader, new Class<?>[]{span.getDeclaringClass()}, (p, method, args) -> {
                if (method.getName().equals(sizeSlot)) {
                    trace.add("size");
                    return 4L;
                }
                if (method.equals(emptyRead)) {
                    trace.add("empty");
                    return false;
                }
                if (method.equals(span)) {
                    trace.add(args[0] + ".." + args[1]);
                    if (failSpan.get()) throw terminalFailure;
                    return joined;
                }
                throw new AssertionError(method);
            });
            var instrumented = pack.invoke(null, proxy);
            trace.clear();
            var overflow = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> exact.invoke(null, instrumented, Long.MIN_VALUE));
            assertEquals("ceylon.language.OverflowException", overflow.getCause().getClass().getName());
            assertEquals(List.of("size", "empty", "0..3", "size"), trace);
            trace.clear();
            failSpan.set(true);
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> wide.invoke(null, instrumented, Long.MIN_VALUE));
            assertSame(terminalFailure, failure.getCause());
            assertEquals(List.of("size", "empty", "0..3"), trace);
        }
    }

    @Test void tupleSplitKeepsOwnerRestrictionsAcrossPairHelpers() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-split-boundaries"), List.of(
                """
                Integer[][2] split(Integer[] xs) => xs.slice(0);
                Integer[] second(Integer[][2] p) => p[1];
                shared void run() { value xs = second(split([0,1])); print(xs.slice(1).first.size); }
                """,
                """
                Integer[][2] split(Integer[] xs) => xs.slice(0);
                shared void run() { value tail = {1,2}.sequence().reversed; print(split([0,*tail]).first.size); }
                """,
                """
                <String|Integer>[][2] relay(<String|Integer>[][2] pair) => pair;
                shared void run() {
                    value pair = relay(["tag",1,2].slice(1));
                    variable <String|Integer>[] half = pair[1];
                    print(half.size);
                }
                """), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("requires a supported read"));
    }

    @Test void openTupleMeasureDispatchesAtAndAcrossThePrefixBoundary() throws Exception {
        String fixture = """
                [Integer+] left() => {2,3}.sequence();
                [Integer+] right() => {4,5}.sequence();
                [] vacant() => [];
                [Integer,Integer,Integer+] pack([Integer+] tail) => [0,1,*tail];
                [Integer,Integer,Integer*] packMaybe(Integer[] tail) => [0,1,*tail];
                [Integer?+] nullableTail(Integer? item) => {item,3}.sequence();
                Integer[] bracket([Integer,Integer,Integer+] xs, Integer from, Integer length) => xs[from:length];
                Integer[] direct([Integer,Integer,Integer+] xs, Integer from, Integer length) => xs.measure(from,length);
                void show(Integer[] xs) { for (item in xs) { print(item); } }
                shared void run() {
                    value xs = pack(left().append(right()));
                    show(bracket(xs,2,2));
                    show(direct(xs,1,3));
                    show(bracket(xs,4,99));
                    show(direct(xs,0,2));
                    show(packMaybe([])[0:99]);
                    show(pack(left())[3:1]);
                    value nullable = [0,1,*nullableTail(null)];
                    for (item in nullable[1:3]) { print(item else -9); }
                    show(bracket(xs,-1,-9223372036854775808));
                    print(direct(xs,2,0).size);
                }
                """;
        var output = temp.resolve("open-tuple-measure");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                2
                3
                1
                2
                3
                4
                5
                0
                1
                0
                1
                3
                1
                -9
                3
                0
                1
                2
                3
                4
                5
                0
                """, run.output());
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var pack = sourceMethod(program, app, fixture, " pack(");
            var bracket = sourceMethod(program, app, fixture, " bracket(");
            var direct = sourceMethod(program, app, fixture, " direct(");
            var left = sourceMethod(program, app, fixture, " left(").invoke(null);
            var right = sourceMethod(program, app, fixture, " right(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " vacant(").invoke(null);
            var joinedType = app.objects().stream().filter(t -> t.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var operand = privateClass(program, joinedType.state().getFirst().type());
            var join = privateClass(program, joinedType.type()).getDeclaredConstructor(operand, operand);
            join.setAccessible(true);
            var tuple = pack.invoke(null, join.newInstance(left, right));
            for (var measure : List.of(bracket, direct)) {
                assertSame(left, measure.invoke(null, tuple, 2L, 2L));
                assertSame(right, measure.invoke(null, tuple, 4L, 99L));
                var crossing = measure.invoke(null, tuple, 1L, 3L);
                assertSame(tuple.getClass(), crossing.getClass());
                assertSame(left, fieldValue(crossing, "terminal"));
                assertArrayEquals(new Object[]{((Object[]) fieldValue(tuple, "prefix"))[1]},
                        (Object[]) fieldValue(crossing, "prefix"));
            }

            var partial = bracket.invoke(null, pack.invoke(null, left), 3L, 1L);
            assertSame(left.getClass(), partial.getClass());
            var backing = Arrays.stream(left.getClass().getDeclaredFields()).findFirst().orElseThrow();
            backing.setAccessible(true);
            assertNotSame(backing.get(left), backing.get(partial));
            assertNotSame(fieldValue(backing.get(left), "elements"), fieldValue(backing.get(partial), "elements"));

            var sequence = privateClass(program, fixedTupleSlots(app).sequential());
            var sizeSlot = sequenceSizeSlot(sequence);
            var measure = sequenceOperation(sequence, sequence, "terminal measure", long.class, long.class);
            var trace = new ArrayList<String>();
            var failure = new IllegalStateException("original terminal failure");
            var failSize = new java.util.concurrent.atomic.AtomicBoolean();
            var failMeasure = new java.util.concurrent.atomic.AtomicBoolean();
            var proxy = Proxy.newProxyInstance(loader, new Class<?>[]{sequence}, (p, method, args) -> {
                if (method.getName().equals(sizeSlot)) {
                    trace.add("size");
                    if (failSize.get()) throw failure;
                    return 4L;
                }
                if (method.equals(measure)) {
                    trace.add(args[0] + ":" + args[1]);
                    if (failMeasure.get()) throw failure;
                    return (long) args[1] == 0L ? empty : left;
                }
                throw new AssertionError(method);
            });
            var instrumented = pack.invoke(null, proxy);
            trace.clear();
            assertSame(empty, bracket.invoke(null, instrumented, 0L, 0L));
            assertEquals(List.of("size"), trace);
            trace.clear();
            var interior = bracket.invoke(null, instrumented, 0L, 1L);
            assertSame(empty, fieldValue(interior, "terminal"));
            assertEquals(List.of("size"), trace);
            trace.clear();
            var boundary = bracket.invoke(null, instrumented, 0L, 2L);
            assertNotSame(instrumented, boundary);
            assertSame(empty, fieldValue(boundary, "terminal"));
            assertNotSame(fieldValue(instrumented, "prefix"), fieldValue(boundary, "prefix"));
            assertArrayEquals((Object[]) fieldValue(instrumented, "prefix"), (Object[]) fieldValue(boundary, "prefix"));
            assertEquals(List.of("size", "0:0"), trace);
            trace.clear();
            failSize.set(true);
            var sizeThrown = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> direct.invoke(null, instrumented, 0L, 0L));
            assertSame(failure, sizeThrown.getCause());
            assertEquals(List.of("size"), trace);
            trace.clear();
            failSize.set(false);
            failMeasure.set(true);
            var measureThrown = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> direct.invoke(null, instrumented, 1L, 3L));
            assertSame(failure, measureThrown.getCause());
            assertEquals(List.of("size", "0:2"), trace);
        }
    }

    @Test void openTupleMeasureUsesJoinCreatedByNativeAppend() throws Exception {
        objects.execute("""
                shared void run() {
                    value source = [0,1,*{2,3}.sequence()];
                    value extended = source.append({4,5}.sequence());
                    for (item in extended[1:3]) { print(item); }
                }
                """, "1\n2\n3\n");
    }

    @Test void openTupleSpansDispatchToTheTerminalAndReverseAfterCrossing() throws Exception {
        String fixture = """
                [Integer+] left() => {2,3}.sequence();
                [Integer+] right() => {4,5}.sequence();
                [Integer,Integer,Integer+] pack([Integer+] tail) => [0,1,*tail];
                [Integer,Integer,Integer*] packMaybe(Integer[] tail) => [0,1,*tail];
                [Integer,Integer] closed() => [6,7];
                Integer[] full([Integer,Integer] items) => items[0..1];
                Integer[] bracket([Integer,Integer,Integer+] items, Integer low, Integer high) => items[low..high];
                Integer[] direct([Integer,Integer,Integer+] items, Integer low, Integer high) => items.span(low,high);
                [Integer+] suffix([Integer,Integer,Integer+] items) => items[2...];
                [Integer+] narrowerSuffix([Integer?,Integer,Integer+] items) => items[2...];
                [Integer,Integer+] exact([Integer,Integer,Integer+] items) => items[1...];
                Integer[] directSuffix([Integer,Integer,Integer+] items) => items.spanFrom(2);
                Integer[] prefix([Integer,Integer,Integer+] items) => items[...3];
                Integer[] directPrefix([Integer,Integer,Integer+] items) => items.spanTo(3);
                Integer[] emptyTerminal(Integer[] tail) => packMaybe(tail)[1..7];
                [Integer?+] nullableTail(Integer? n) => {n,3}.sequence();
                void show(Integer[] items) { for (x in items) { print(x); } }
                shared void run() {
                    value joined = left().append(right());
                    value xs = pack(joined);
                    show(bracket(xs,2,3));
                    show(direct(xs,5,4));
                    show(bracket(xs,1,3));
                    show(direct(xs,3,1));
                    print(suffix(xs).first);
                    print(exact(xs).first);
                    print(narrowerSuffix([null,1,*left()]).first);
                    show(directSuffix(xs));
                    show(prefix(xs));
                    show(directPrefix(xs));
                    show(emptyTerminal([]));
                    show(pack(left())[3..1]);
                    value nullable = [0,1,*nullableTail(null)];
                    for (x in nullable[3..1]) { print(x else -9); }
                    show([1,2].append({3}.sequence()).spanFrom(1));
                }
                """;
        var output = temp.resolve("open-tuple-span");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                2
                3
                5
                4
                1
                2
                3
                3
                2
                1
                2
                1
                2
                2
                3
                4
                5
                0
                1
                2
                3
                0
                1
                2
                3
                1
                3
                2
                1
                3
                -9
                1
                2
                3
                """, run.output());
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var pack = sourceMethod(program, app, fixture, " pack(");
            var bracket = sourceMethod(program, app, fixture, " bracket(");
            var direct = sourceMethod(program, app, fixture, " direct(");
            var left = sourceMethod(program, app, fixture, " left(").invoke(null);
            var right = sourceMethod(program, app, fixture, " right(").invoke(null);
            var joinedType = app.objects().stream().filter(t -> t.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var operand = privateClass(program, joinedType.state().getFirst().type());
            var join = privateClass(program, joinedType.type()).getDeclaredConstructor(operand, operand);
            join.setAccessible(true);
            var tuple = pack.invoke(null, join.newInstance(left, right));
            var closed = sourceMethod(program, app, fixture, " closed(").invoke(null);
            var full = sourceMethod(program, app, fixture, " full(").invoke(null, closed);
            assertNotSame(closed, full);
            assertSame(fieldValue(closed, "terminal"), fieldValue(full, "terminal"));
            assertNotSame(fieldValue(closed, "prefix"), fieldValue(full, "prefix"));
            assertArrayEquals((Object[]) fieldValue(closed, "prefix"), (Object[]) fieldValue(full, "prefix"));
            assertSame(left, bracket.invoke(null, tuple, 2L, 3L));
            assertSame(right, direct.invoke(null, tuple, 4L, 5L));
            var ascending = bracket.invoke(null, tuple, 1L, 3L);
            assertSame(tuple.getClass(), ascending.getClass());
            assertSame(left, fieldValue(ascending, "terminal"));
            var descending = direct.invoke(null, tuple, 3L, 1L);
            var reverseType = app.objects().stream().filter(t -> t.type().binding().equals("$reverse")).findFirst().orElseThrow();
            assertSame(privateClass(program, reverseType.type()), descending.getClass());
            var outer = fieldValue(descending, reverseType.state().getFirst().field());
            assertSame(tuple.getClass(), outer.getClass());
            assertSame(left, fieldValue(outer, "terminal"));
            assertArrayEquals((Object[]) fieldValue(ascending, "prefix"), (Object[]) fieldValue(outer, "prefix"));
            assertNotSame(fieldValue(ascending, "prefix"), fieldValue(outer, "prefix"));

            var slots = fixedTupleSlots(app);
            var sequence = privateClass(program, slots.sequential());
            var sizeSlot = sequenceSizeSlot(sequence);
            var emptyRead = sequenceOperation(sequence, boolean.class, "empty query");
            var span = sequenceCapability(program, sequence, "terminal span", long.class, long.class);
            var trace = new ArrayList<String>();
            var failure = new IllegalStateException("terminal size failed");
            var failSize = new java.util.concurrent.atomic.AtomicBoolean();
            var proxy = Proxy.newProxyInstance(loader, new Class<?>[]{span.getDeclaringClass()}, (p, method, args) -> {
                if (method.getName().equals(sizeSlot)) {
                    trace.add("size");
                    if (failSize.get()) throw failure;
                    return 4L;
                }
                if (method.equals(emptyRead)) {
                    trace.add("empty");
                    return false;
                }
                if (method.equals(span)) {
                    trace.add(args[0] + ".." + args[1]);
                    return left;
                }
                throw new AssertionError(method);
            });
            var instrumented = pack.invoke(null, proxy);
            trace.clear();
            bracket.invoke(null, instrumented, 0L, 1L);
            assertEquals(List.of("size"), trace);
            trace.clear();
            assertSame(left, direct.invoke(null, instrumented, 5L, 4L));
            assertEquals(List.of("size", "empty", "3..2"), trace);
            trace.clear();
            var crossing = direct.invoke(null, instrumented, 3L, 1L);
            var crossingOwner = fieldValue(crossing, reverseType.state().getFirst().field());
            assertSame(left, fieldValue(crossingOwner, "terminal"));
            assertEquals(List.of("size", "empty", "0..1"), trace);
            trace.clear();
            failSize.set(true);
            var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> bracket.invoke(null, instrumented, 1L, 4L));
            assertSame(failure, thrown.getCause());
            assertEquals(List.of("size"), trace);
            trace.clear();
            var overflow = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> bracket.invoke(null, instrumented, 2147483648L, 4L));
            assertEquals("ceylon.language.OverflowException", overflow.getCause().getClass().getName());
            assertTrue(trace.isEmpty(), trace.toString());
        }
    }

    @Test void openTupleSpanFollowsJoinCreatedByNativeAppend() throws Exception {
        objects.execute("""
                shared void run() {
                    value source = [0,1,*{2,3}.sequence()];
                    value extended = source.append({4,5}.sequence());
                    for (item in extended[3..1]) { print(item); }
                }
                """, "3\n2\n1\n");
    }

    @Test void tupleReversalUsesOriginalViewAndDefersTerminalReads() throws Exception {
        String fixture = """
                [Integer,Integer?*] pack(Integer?[] terminal) => [0,*terminal];
                [Integer?+] reverseTuple([Integer,Integer?*] items) => items.reversed;
                [Integer?+] reverseView([Integer?+] items) => items.reversed;
                Iterator<Integer?> openView([Integer?+] items) => items.iterator();
                Integer? pullView(Iterator<Integer?> cursor) {
                    if (!is Finished next = cursor.next()) { return next; }
                    return -8;
                }
                [Integer?+] nullableTail(Integer? n) => {n}.sequence();
                void showView([Integer?+] items) {
                    print(items.first else -9);
                    print(items.last else -9);
                    print(items[1] else -9);
                    print(items.size);
                    for (item in items) { print(item else -9); }
                }
                shared void run() {
                    value closed = [0,1].reversed;
                    for (item in closed) { print(item); }
                    value closedNullable = [0,null].reversed;
                    showView(closedNullable);
                    showView(reverseTuple(pack([])));
                    value tail = nullableTail(2).append({null,3}.sequence());
                    value reversed = reverseTuple(pack(tail));
                    showView(reversed);
                    showView(reversed);
                    showView(reverseView(reversed));
                }
                """;
        var output = temp.resolve("tuple-reversal");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        var app = ir[0];
        try (var loader = new URLClassLoader(new java.net.URL[]{output.resolve("classes").toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var pack = sourceMethod(program, app, fixture, " pack(");
            var reverse = sourceMethod(program, app, fixture, " reverseTuple(");
            var restore = sourceMethod(program, app, fixture, " reverseView(");
            var open = sourceMethod(program, app, fixture, " openView(");
            var pull = sourceMethod(program, app, fixture, " pullView(");
            var trace = new ArrayList<String>();
            var slots = fixedTupleSlots(app);
            var sequence = privateClass(program, slots.sequential());
            var sizeSlot = sequenceSizeSlot(sequence);
            var integer = loader.loadClass(compiled.mainClass() + "$$integerBox").getDeclaredConstructor(long.class);
            integer.setAccessible(true);
            var seven = integer.newInstance(7L);
            var failure = new IllegalStateException("terminal size");
            var throwsOnSize = new java.util.concurrent.atomic.AtomicBoolean();
            var terminal = Proxy.newProxyInstance(loader, new Class<?>[]{privateClass(program, slots.sequence())}, (proxy, method, args) -> {
                if (method.getName().equals(sizeSlot)) {
                    trace.add("size");
                    if (throwsOnSize.get()) throw failure;
                    return 2L;
                }
                if (method.getName().equals(slots.index())) {
                    trace.add("index " + args[0]);
                    return (long) args[0] == 1 ? seven : null;
                }
                if (method.getName().equals(slots.admitsNull())) return true;
                if (method.getDeclaringClass() == sequence && method.getReturnType() == boolean.class
                        && method.getParameterCount() == 0) return false;
                throw new AssertionError(method);
            });
            var tuple = pack.invoke(null, terminal);
            assertEquals(List.of("size"), trace);
            trace.clear();
            throwsOnSize.set(true);
            var view = reverse.invoke(null, tuple);
            assertNotSame(tuple, view);
            assertSame(tuple, restore.invoke(null, view));
            assertTrue(trace.isEmpty(), trace.toString());
            var opening = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> open.invoke(null, view));
            assertSame(failure, opening.getCause());
            assertEquals(List.of("size"), trace);
            trace.clear();
            throwsOnSize.set(false);
            var cursor = open.invoke(null, view);
            var second = open.invoke(null, view);
            assertNotSame(cursor, second);
            assertEquals(List.of("size", "size"), trace);
            assertEquals(7L, fieldValue(pull.invoke(null, cursor), "$value"));
            assertNull(pull.invoke(null, cursor));
            assertEquals(7L, fieldValue(pull.invoke(null, second), "$value"));
            assertEquals(List.of("size", "size", "index 1", "index 0", "index 1"), trace);
        }
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                1
                0
                -9
                0
                0
                2
                -9
                0
                0
                0
                -9
                1
                0
                3
                0
                -9
                4
                3
                -9
                2
                0
                3
                0
                -9
                4
                3
                -9
                2
                0
                0
                3
                2
                4
                0
                2
                -9
                3
                """, run.output());
    }

    @Test void tupleReversalRejectsUnprovedTerminalsAndRestoredOwnerEscapes() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-reversal-owners"), List.of(
                """
                Integer firstReverse([Integer,Integer*] xs) => xs.reversed.first;
                shared void run() { value range = 1..3; print(firstReverse([0,*range])); }
                """,
                """
                Integer firstReverse([Integer,Integer*] xs) => xs.reversed.first;
                shared void run() { print(firstReverse([0,*{1,2}.sequence().reversed])); }
                """,
                """
                [Integer+] restore([Integer+] view) => view.reversed;
                shared void run() {
                    variable [Integer+] saved = restore([0,1].reversed);
                    print(saved.size);
                }
                """,
                """
                Integer[] cut([Integer+] xs) => xs.reversed[0..1];
                shared void run() { print(cut([0,1].reversed).size); }
                """), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("requires a supported read"));
    }

    @Test void fixedTupleRejectionsKeepCheckerTypesAndOwnerBoundaries() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-types"), List.of(
                "void unused(){value pair=[1,\"two\"]; Integer wrong=pair[1];}",
                "void unused(){value pair=[1,\"two\"]; String wrong=pair[2];}",
                "void unused(){value pair=[1,\"two\"]; Integer wrong=pair[-1];}"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC);
        RejectionBatch.reject(temp.resolve("tuple-escapes"), List.of(
                "void unused(){value pair=[1,2]; value saved=()=>pair.first;}",
                "void unused(){variable [Integer,String] pair=[1,\"two\"];}",
                "void unused(){value pair=[1,2]; value saved=let (other=pair) other.first;}",
                "void unused(){Integer[] pair=[1,2]; value saved=()=>pair.first;}",
                "void unused(){value pair=[1,2]; value saved=pair.iterator;}",
                "[Integer,String] make()=>[1,\"two\"]; void unused(){value saved=make;}",
                "Integer[] span(Integer[] items)=>items[0..1]; void unused(){span([1,2]);}",
                "Integer[] except(Integer[] items)=>items.exceptLast; void unused(){except([1,2]);}",
                "Integer[] pass(Integer[] items)=>items; Integer[] span(Integer[] items)=>items.span(0,1); "
                        + "void unused(){span(pass([1,2]));}",
                "class Holding([Integer, String] pair){shared Integer head => pair.first;}",
                "void unused(){value pair=[1,true];}"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("tuple-spread"), List.of(
                "void unused(){value pair=[1,\"two\"]; value combined=[*pair];}"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("listed expressions"));
    }

    @Test void fixedTupleSpreadDoesNotOpenOtherSpreadsOrRecoveredTailOperations() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-spread-syntax"), List.of(
                "void target(Integer a, Integer b){} void unused(){target(*[1,2]);}"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("SpreadArgument"));
        RejectionBatch.reject(temp.resolve("tuple-spread-admission"), List.of(
                "void unused(){value xs=[0,*{1,2}];}",
                "void unused({Integer*} xs){value packed=[0,*xs];}",
                "void unused(){value packed=[0,*(1..2)];}",
                "void unused(Integer[] xs){value reference=xs.withLeading<Integer>;}",
                "Integer[] keep(Integer[] xs)=>xs; Integer[] rest([String,Integer*] xs)=>keep(xs.rest); "
                        + "void unused(){value range=1..3; value got=rest([\"x\",*range.spanFrom(0)]); print(got.exceptLast.size);}",
                "Integer[] keep(Integer[] xs)=>xs; Integer[] rest([Integer,Integer*] xs)=>keep(xs.rest); "
                        + "void unused(){Integer[] pair=[1,2]; value got=rest([0,*pair]); "
                        + "print(got.sort((Integer a,Integer b)=>a<=>b).size);}"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        String wrapped = "Integer[] recover([String,Integer*] xs) => let (tag=0) xs.rest; "
                + "void unused(){value range=1..3; value got=recover([\"x\",*(let (tag=0) range.spanFrom(0))]); "
                + "print(got.exceptLast.size);}";
        RejectionBatch.reject(temp.resolve("tuple-spread-wrapped-recovery"), List.of(wrapped),
                d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.column() >= wrapped.indexOf("got.exceptLast")
                        && d.message().contains("Tuple requires"));
    }

    @Test void fixedTupleSpreadRetainsPhysicalSequenceAndNativeFailureTiming() throws Exception {
        String fixture = """
                class Point() {}
                Point point() => Point();
                [] canonical() => [];
                Integer[] snapshot() => {7,8}.sequence();
                Integer[] rangeTail() => (1..3).spanFrom(0);
                Integer[] hugeTail() => (0..9223372036854775806).spanFrom(0);
                Integer[] overflowingTail() => (0..9223372036854775807).spanFrom(0);
                Point[] references(Point item) => {item}.sequence();
                [Integer,Point*] withReference(Point[] xs) => [0,*xs];
                [Integer,Integer*] spread(Integer[] xs) => [4,*xs];
                [Integer,Integer*] lead(Integer[] xs) => xs.withLeading(5);
                [Integer,Integer,Integer*] flatten([Integer,Integer*] xs) => [6,*xs];
                [Integer,Integer,Integer*] nativeLead([Integer,Integer*] xs) => xs.withLeading(9);
                Integer[] rest([Integer,Integer*] xs) => xs.rest;
                [Integer,Integer*] drop([Integer,Integer,Integer*] xs) => xs.rest;
                Iterator<Integer> open([Integer,Integer*] xs) => xs.iterator();
                Integer size([Integer,Integer*] xs) => xs.size;
                shared void run() {}
                """;
        var ir = new ScalarIr.Application[1];
        var output = temp.resolve("tuple-spread");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        assertTrue(sourceMap.contains("/Sequence.ceylon\t182\t"), sourceMap);
        assertTrue(sourceMap.contains("/Empty.ceylon\t211\t"), sourceMap);
        var app = ir[0];
        try (var loader = new URLClassLoader(new java.net.URL[]{output.resolve("classes").toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var spread = sourceMethod(program, app, fixture, " spread(");
            var lead = sourceMethod(program, app, fixture, " lead(");
            var rest = sourceMethod(program, app, fixture, " rest(");
            var drop = sourceMethod(program, app, fixture, " drop(");
            var empty = sourceMethod(program, app, fixture, " canonical(").invoke(null);
            var snapshot = sourceMethod(program, app, fixture, " snapshot(").invoke(null);
            var range = sourceMethod(program, app, fixture, " rangeTail(").invoke(null);
            var packed = spread.invoke(null, range);
            var prefix = packed.getClass().getDeclaredField("prefix");
            var terminal = packed.getClass().getDeclaredField("terminal");
            prefix.setAccessible(true);
            terminal.setAccessible(true);
            assertSame(empty, rest.invoke(null, spread.invoke(null, empty)));
            assertSame(empty, rest.invoke(null, lead.invoke(null, empty)));
            assertSame(snapshot, terminal.get(spread.invoke(null, snapshot)));
            assertSame(snapshot, rest.invoke(null, lead.invoke(null, snapshot)));
            assertSame(range, terminal.get(packed));
            assertSame(range, rest.invoke(null, packed));
            assertEquals(1, ((Object[]) prefix.get(packed)).length);
            for (var marker : List.of(" flatten(", " nativeLead(", " lead(")) {
                var joined = sourceMethod(program, app, fixture, marker).invoke(null, packed);
                assertSame(range, terminal.get(joined));
                assertNotSame(prefix.get(packed), prefix.get(joined));
                assertEquals(2, ((Object[]) prefix.get(joined)).length);
                assertSame(((Object[]) prefix.get(packed))[0], ((Object[]) prefix.get(joined))[1]);
                var suffix = drop.invoke(null, joined);
                assertNotSame(packed, suffix);
                assertSame(range, rest.invoke(null, suffix));
            }
            var point = sourceMethod(program, app, fixture, " point(").invoke(null);
            var items = sourceMethod(program, app, fixture, " references(").invoke(null, point);
            var tuple = sourceMethod(program, app, fixture, " withReference(").invoke(null, items);
            var index = tuple.getClass().getDeclaredMethod(fixedTupleSlots(app).index(), long.class);
            index.setAccessible(true);
            assertSame(items, terminal.get(tuple));
            assertSame(point, index.invoke(tuple, 1L));

            var huge = sourceMethod(program, app, fixture, " hugeTail(").invoke(null);
            var size = sourceMethod(program, app, fixture, " size(");
            assertEquals(Long.MIN_VALUE, size.invoke(null, spread.invoke(null, huge)));
            var overflowing = sourceMethod(program, app, fixture, " overflowingTail(").invoke(null);
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> spread.invoke(null, overflowing));
            assertEquals("ceylon.language.OverflowException", failure.getCause().getClass().getName());
            assertEquals("size of range", failure.getCause().getMessage());

            var slots = fixedTupleSlots(app);
            var sizeSlot = sequenceSizeSlot(privateClass(program, slots.sequential()));
            var zeroTotal = java.lang.reflect.Proxy.newProxyInstance(loader, spread.getParameterTypes(), (proxy, method, args) -> {
                assertEquals(sizeSlot, method.getName());
                return -1L;
            });
            var zero = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> spread.invoke(null, zeroTotal));
            assertEquals("ceylon.language.AssertionError", zero.getCause().getClass().getName());
            assertEquals("Tuple may not have zero elements", zero.getCause().getMessage());
            var trace = new ArrayList<String>();
            var deferred = java.lang.reflect.Proxy.newProxyInstance(loader, spread.getParameterTypes(), (proxy, method, args) -> {
                trace.add(method.getName());
                if (method.getName().equals(sizeSlot)) return 1L;
                if (method.getName().equals(slots.open())) throw new IllegalStateException("deferred cursor");
                throw new AssertionError(method.getName());
            });
            var deferredTuple = spread.invoke(null, deferred);
            assertEquals(List.of(sizeSlot), trace);
            var open = sourceMethod(program, app, fixture, " open(");
            var cursorFailure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> open.invoke(null, deferredTuple));
            assertEquals("deferred cursor", cursorFailure.getCause().getMessage());
            assertEquals(List.of(sizeSlot, slots.open()), trace);
        }
    }

    @Test void nativeTupleAppendCopiesOrDelegatesThroughTheCheckedSlot() throws Exception {
        String fixture = """
                [String,<String|Integer|Null>*] addTagged([String,Integer*] left, Integer?[] right) => left.append(right);
                [Integer+] addWidened([Integer+] left, Integer[] right) => left.append(right);
                [Integer+] ordinary() => {1,2}.sequence();
                [Integer+] converted() => {1,2}.sequence().tuple();
                [Integer+] joined() => {1}.sequence().append({2}.sequence());
                [String] tag() => ["tag"];
                [String,Integer*] openOrdinary() => ["tag", *ordinary()];
                [String,Integer*] openJoined() => ["tag", *joined()];
                [String,Integer*] packed(Integer[] values) => ["packed", *values];
                [String,Integer*] leadingPack(Integer[] values) => values.withLeading("leading");
                [] canonical() => [];
                Integer? optional(Integer item) => item;
                void tagged([String,<String|Integer|Null>*] items) {
                    String head = items.first;
                    print(head);
                    for (item in items.rest) {
                        if (is String item) { print(item); } else { print(item else -9); }
                    }
                }
                shared void run() {
                    tagged(addTagged(tag(), {3,null,4}.sequence()));
                    tagged(addTagged(openOrdinary(), {optional(5),6}.sequence()));
                    tagged(addTagged(openJoined(), {optional(7),8}.sequence()));
                    for (item in addWidened(converted(), {9}.sequence())) { print(item); }
                    for (item in addWidened(ordinary(), {9}.sequence())) { print(item); }
                    for (item in openJoined().rest) { print(item); }
                    value copied = tag().append(joined());
                    print(copied.first);
                    for (item in copied.rest) {
                        if (is String item) { print(item); } else { print(item); }
                    }
                    for (item in [1].append({null,4}.sequence())) { print(item else -9); }
                    value saved = ordinary();
                    print(packed(saved.reversed).first);
                    tagged(packed(saved).append({3}.sequence()));
                    print(leadingPack(saved.reversed).first);
                    tagged(leadingPack(saved).append({4}.sequence()));
                }
                """;
        var output = temp.resolve("native-tuple-append");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                tag
                3
                -9
                4
                tag
                1
                2
                5
                6
                tag
                1
                2
                7
                8
                1
                2
                9
                1
                2
                9
                1
                2
                tag
                1
                2
                1
                -9
                4
                packed
                packed
                1
                2
                3
                leading
                leading
                1
                2
                4
                """, run.output());

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var slots = fixedTupleSlots(app);
            var empty = sourceMethod(program, app, fixture, " canonical(").invoke(null);
            var ordinary = sourceMethod(program, app, fixture, " ordinary(").invoke(null);
            var converted = sourceMethod(program, app, fixture, " converted(").invoke(null);
            var closed = sourceMethod(program, app, fixture, " tag(").invoke(null);
            var addTagged = sourceMethod(program, app, fixture, " addTagged(");
            var addWidened = sourceMethod(program, app, fixture, " addWidened(");
            var owner = closed.getClass();
            var prefix = owner.getDeclaredField("prefix");
            var nullable = owner.getDeclaredField("nullable");
            var terminal = owner.getDeclaredField("terminal");
            for (var field : List.of(prefix, nullable, terminal)) field.setAccessible(true);
            assertSame(ordinary, addWidened.invoke(null, ordinary, empty));
            var copied = addWidened.invoke(null, converted, empty);
            assertNotSame(converted, copied);
            assertSame(converted.getClass(), copied.getClass());
            assertNotSame(prefix.get(converted), prefix.get(copied));
            assertArrayEquals((Object[]) prefix.get(converted), (Object[]) prefix.get(copied));
            assertSame(empty, terminal.get(copied));

            var joinedOwner = sourceMethod(program, app, fixture, " joined(").invoke(null).getClass();
            for (var marker : List.of(" openOrdinary(", " openJoined(")) {
                var open = sourceMethod(program, app, fixture, marker).invoke(null);
                var joined = addTagged.invoke(null, open, ordinary);
                assertNotSame(open, joined);
                assertSame(prefix.get(open), prefix.get(joined));
                assertSame(nullable.get(open), nullable.get(joined));
                assertSame(joinedOwner, terminal.get(joined).getClass());
                var keepTerminal = addTagged.invoke(null, open, empty);
                assertNotSame(open, keepTerminal);
                assertSame(prefix.get(open), prefix.get(keepTerminal));
                assertSame(terminal.get(open), terminal.get(keepTerminal));
            }

            var open = empty.getClass().getDeclaredMethod(slots.open());
            open.setAccessible(true);
            var emptyIterator = open.invoke(empty);
            var next = emptyIterator.getClass().getDeclaredMethod(slots.next());
            next.setAccessible(true);
            var finished = next.invoke(emptyIterator);
            var element = ((Object[]) prefix.get(converted))[0];
            var events = new ArrayList<String>();
            var calls = new int[1];
            var iterator = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{open.getReturnType()},
                    (proxy, method, args) -> {
                        assertEquals(slots.next(), method.getName());
                        events.add("pull");
                        return switch (calls[0]++) {
                            case 0 -> element;
                            case 1 -> null;
                            case 2 -> finished;
                            default -> throw new AssertionError("post-Finished pull");
                        };
                    });
            var sequence = terminal.getType();
            var sizeSlot = sequenceSizeSlot(sequence);
            var values = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{sequence}, (proxy, method, args) -> {
                if (method.getName().equals(sizeSlot)) { events.add("size"); return 2L; }
                if (method.getName().equals(slots.open())) { events.add("open"); return iterator; }
                throw new AssertionError(method.getName());
            });
            var result = addTagged.invoke(null, closed, values);
            assertEquals(List.of("size", "open", "pull", "pull", "pull"), events);
            var items = (Object[]) prefix.get(result);
            assertSame(((Object[]) prefix.get(closed))[0], items[0]);
            assertSame(element, items[1]);
            assertNull(items[2]);
            assertArrayEquals(new boolean[]{false, true, true}, (boolean[]) nullable.get(result));
            assertSame(empty, terminal.get(result));
            assertEquals(1, ((Object[]) prefix.get(closed)).length);

            for (long count : new long[]{(long) Integer.MAX_VALUE + 1, Integer.MAX_VALUE}) {
                events.clear();
                var huge = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{sequence}, (proxy, method, args) -> {
                    events.add(method.getName());
                    assertEquals(sizeSlot, method.getName());
                    return count;
                });
                var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> addTagged.invoke(null, closed, huge));
                if (count > Integer.MAX_VALUE) {
                    assertEquals("ceylon.language.OverflowException", failure.getCause().getClass().getName());
                    assertEquals(count + " cannot be safely converted into a 32-bit integer", failure.getCause().getMessage());
                } else assertInstanceOf(NegativeArraySizeException.class, failure.getCause());
                assertEquals(List.of(sizeSlot), events);
            }

            var append = sequenceCapability(program, sequence, "terminal append", sequence, boolean.class);
            var emptyRead = sequenceOperation(sequence, boolean.class, "empty query");
            var newTerminal = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{sequence}, (proxy, method, args) -> {
                assertEquals(sizeSlot, method.getName());
                events.add("new size");
                return 2L;
            });
            var oldTerminal = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{append.getDeclaringClass()}, (proxy, method, args) -> {
                if (method.getName().equals(sizeSlot)) { events.add("old size"); return 1L; }
                if (method.equals(emptyRead)) { events.add("empty"); return false; }
                assertEquals(append, method);
                assertSame(values, args[0]);
                assertEquals(true, args[1]);
                events.add("append");
                return newTerminal;
            });
            var constructor = owner.getDeclaredConstructor(Object[].class, boolean[].class, sequence);
            constructor.setAccessible(true);
            events.clear();
            var virtual = constructor.newInstance(prefix.get(closed), nullable.get(closed), oldTerminal);
            assertEquals(List.of("old size"), events);
            events.clear();
            var delegated = addTagged.invoke(null, virtual, values);
            assertEquals(List.of("empty", "append", "new size"), events);
            assertSame(prefix.get(virtual), prefix.get(delegated));
            assertSame(newTerminal, terminal.get(delegated));
        }
    }

    @Test void nativeTupleAppendRejectsUnprovedTerminalsAndEscapes() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-append-uses"), List.of(
                "void unused(String[] xs, Integer[] ys) { [\"tag\", *xs].append(ys); }",
                """
                [String,Integer*] packed([Integer+] xs) => ["tag", *xs.reversed];
                void unused([Integer+] xs, Integer[] ys) { packed(xs).append(ys); }
                """,
                """
                [String,Integer*] packed() => ["tag", *(1..3)[0..1]];
                void unused(Integer[] ys) { packed().append(ys); }
                """,
                """
                [String,Integer*] packed(Integer[] xs) => ["tag", *xs];
                void unused([Integer+] xs, Integer[] ys) { packed(xs.reversed).append(ys); }
                """,
                """
                [String,Integer*] packed(Integer[] xs) => xs.withLeading("tag");
                void unused([Integer+] xs, Integer[] ys) { packed(xs.reversed).append(ys); }
                """,
                "void unused(Integer[] xs) { value retained = [1,2].append<Integer>; }",
                """
                [Integer+] wider([Integer+] x, Integer[] y) => x.append(y);
                void unused([Integer+] xs) { wider(xs, [1,2]); }
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                && (d.message().contains("Tuple append requires") || d.message().contains("fixed Tuple requires")));
    }

    @Test void tupleConversionUsesCheckedOwnerAndNativeCopyRules() throws Exception {
        String fixture = """
                class Point() {}
                Point point() => Point();
                [] canonical() => [];
                [Point?+] snapshot(Point left, Point right) => {left,null,right}.sequence();
                [Point?+] reverse([Point?+] items) => items.reversed;
                [Point?+] convert([Point?+] items) => items.tuple();
                [Point?+] pass([Point?+] items) => items;
                Point?[] tail([Point?+] items) => items.rest;
                Point?[] skip([Point?+] items) => let (tag=0) tail(pass(items));
                [String,Point?*] repack([Point?+] items) => ["tag",*skip(items)];
                Point? first([Point?+] items) => items.first;
                Integer read([Integer+] items, Integer index) => items[index] else 0;
                [Integer+] convertIntegers([Integer+] items) => items.tuple();
                [Integer+] fromRange(Integer start, Integer count) {
                    if (is Range<Integer> range = start:count) {
                        if (nonempty tail = range.spanFrom(0)) { return convertIntegers(tail); }
                    }
                    return {0}.sequence().tuple();
                }
                [Integer+] fromOpen(Integer start, Integer count) {
                    if (is Range<Integer> range = start:count) {
                        if (nonempty tail = range.spanFrom(0)) { return [-1,*tail].tuple(); }
                    }
                    return {0}.sequence().tuple();
                }
                [Integer+] convertFixed([Integer,Integer] items) => items.tuple();
                [Integer,Integer] fixed() => [1,2];
                shared void run() {
                    value values = snapshot(point(), point());
                    value converted = pass(convert(reverse(values)));
                    print(converted.size);
                    value saved = skip(converted);
                    for (item in saved) {
                        if (exists item) { print("point"); } else { print("null"); }
                    }
                    for (item in saved) {
                        if (exists item) { print("point"); } else { print("null"); }
                    }
                    if (nonempty saved) { print(saved.rest.size); }
                    print(values[1..2].size);
                }
                """;
        var ir = new ScalarIr.Application[1];
        var output = temp.resolve("tuple-conversion");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp",
                objects.helper.classes(compiled).toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("3\nnull\npoint\nnull\npoint\n1\n2\n", run.output());
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        assertTrue(sourceMap.contains("/Sequence.ceylon\t84\t"), sourceMap);
        assertTrue(sourceMap.contains("/ArraySequence.ceylon\t57\t"), sourceMap);
        var app = ir[0];
        try (var loader = new URLClassLoader(new java.net.URL[]{output.resolve("classes").toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var empty = sourceMethod(program, app, fixture, " canonical(").invoke(null);
            var pointFactory = sourceMethod(program, app, fixture, " point(");
            var left = pointFactory.invoke(null);
            var right = pointFactory.invoke(null);
            var snapshot = sourceMethod(program, app, fixture, " snapshot(").invoke(null, left, right);
            var convert = sourceMethod(program, app, fixture, " convert(");
            var converted = convert.invoke(null, snapshot);
            var prefix = converted.getClass().getDeclaredField("prefix");
            var terminal = converted.getClass().getDeclaredField("terminal");
            prefix.setAccessible(true);
            terminal.setAccessible(true);
            var backing = snapshot.getClass().getDeclaredFields()[0];
            backing.setAccessible(true);
            var storage = backing.get(snapshot).getClass().getDeclaredField("elements");
            storage.setAccessible(true);
            assertSame(storage.get(backing.get(snapshot)), prefix.get(converted));
            assertNotSame(converted, convert.invoke(null, snapshot));
            assertSame(converted, convert.invoke(null, converted));
            assertSame(empty, terminal.get(converted));

            var reversed = sourceMethod(program, app, fixture, " reverse(").invoke(null, snapshot);
            var copy = convert.invoke(null, reversed);
            assertNotSame(prefix.get(converted), prefix.get(copy));
            assertArrayEquals(new Object[]{right, null, left}, (Object[]) prefix.get(copy));
            assertSame(right, sourceMethod(program, app, fixture, " first(").invoke(null, copy));
            var tail = sourceMethod(program, app, fixture, " skip(").invoke(null, copy);
            assertArrayEquals(new Object[]{null, left}, (Object[]) prefix.get(tail));
            assertSame(empty, terminal.get(tail));
            assertSame(tail, convert.invoke(null, tail));
            var packed = sourceMethod(program, app, fixture, " repack(").invoke(null, copy);
            assertArrayEquals(new Object[]{"tag", null, left}, (Object[]) prefix.get(packed));
            assertSame(empty, terminal.get(packed));
            var fixed = sourceMethod(program, app, fixture, " fixed(").invoke(null);
            assertSame(fixed, sourceMethod(program, app, fixture, " convertFixed(").invoke(null, fixed));

            var range = sourceMethod(program, app, fixture, " fromRange(");
            var open = sourceMethod(program, app, fixture, " fromOpen(");
            var read = sourceMethod(program, app, fixture, " read(");
            var values = range.invoke(null, Long.MAX_VALUE, 2L);
            assertEquals(Long.MAX_VALUE, read.invoke(null, values, 0L));
            assertEquals(Long.MIN_VALUE, read.invoke(null, values, 1L));
            var closed = open.invoke(null, 5L, 2L);
            assertSame(empty, terminal.get(closed));
            assertEquals(5L, read.invoke(null, closed, 1L));
            assertEquals(6L, read.invoke(null, closed, 2L));
            assertSame(closed, sourceMethod(program, app, fixture, " convertIntegers(").invoke(null, closed));
            assertEquals("ceylon.language.OverflowException", assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> open.invoke(null, Long.MAX_VALUE, 2L)).getCause().getClass().getName());
            var oversized = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> range.invoke(null, 0L, 4294967296L)).getCause();
            assertEquals("ceylon.language.OverflowException", oversized.getClass().getName());
            assertEquals("4294967296 cannot be safely converted into a 32-bit integer", oversized.getMessage());
            var narrowed = open.invoke(null, 0L, 4294967296L);
            assertSame(empty, terminal.get(narrowed));
            assertEquals(-1L, read.invoke(null, narrowed, 0L));
            assertEquals(1, ((Object[]) prefix.get(narrowed)).length);
            assertInstanceOf(ArrayIndexOutOfBoundsException.class,
                    assertThrows(java.lang.reflect.InvocationTargetException.class,
                            () -> open.invoke(null, 0L, 4294967295L)).getCause());

            var slots = fixedTupleSlots(app);
            var owner = snapshot.getClass().getInterfaces()[0];
            var sizeSlot = sequenceSizeSlot(owner);
            var conversion = tupleConversionMethod(program, app, owner);
            var lookup = java.lang.invoke.MethodHandles.privateLookupIn(owner, java.lang.invoke.MethodHandles.lookup());
            var iteratorType = owner.getMethod(slots.open()).getReturnType();
            var trace = new ArrayList<String>();
            var valuesToCopy = Arrays.asList(left, null);
            for (int size : List.of(2, 0)) {
                trace.clear();
                var iterator = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{iteratorType},
                        (proxy, method, args) -> {
                            assertEquals(slots.next(), method.getName());
                            trace.add("pull");
                            return valuesToCopy.get(trace.size() - 3);
                        });
                var source = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{owner},
                        (proxy, method, args) -> {
                            if (method.equals(conversion))
                                return lookup.unreflectSpecial(method, owner).bindTo(proxy).invokeWithArguments();
                            if (method.getName().equals(slots.admitsNull())) return true;
                            if (method.getName().equals(sizeSlot)) {
                                trace.add("size");
                                return (long) size;
                            }
                            assertEquals(slots.open(), method.getName());
                            trace.add("open");
                            return iterator;
                        });
                if (size == 0) {
                    var assertion = assertThrows(java.lang.reflect.InvocationTargetException.class,
                            () -> convert.invoke(null, source)).getCause();
                    assertEquals("ceylon.language.AssertionError", assertion.getClass().getName());
                    assertEquals("array must not be empty", assertion.getMessage());
                    assertEquals(List.of("size", "open"), trace);
                } else {
                    assertArrayEquals(valuesToCopy.toArray(), (Object[]) prefix.get(convert.invoke(null, source)));
                    assertEquals(List.of("size", "open", "pull", "pull"), trace);
                }
            }
        }
    }

    @Test void tupleConversionOnlyDemandAndBoundedUses() throws Exception {
        var output = temp.resolve("conversion-only");
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", """
                shared void run() { value converted = {7,8}.sequence().tuple(); print(converted.first); }
                """)), new JvmCompileOptions(new EntryPoint("", "run"), output));
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        assertTrue(Files.isRegularFile(output.resolve("classes/org/eclipse/ceylon/fenix/generated/Program$$fixedTuple.class")));
        RejectionBatch.reject(temp.resolve("tuple-conversion-uses"), List.of(
                "void unused([Integer+] items){value retained=items.tuple;}",
                "void unused([Integer,Integer] items){value retained=items.tuple;}",
                "void unused(Integer[] items){value converted=items.tuple();}",
                "void unused(){value converted=(1..2).tuple();}",
                "Integer[] saved([Integer+] items)=>items.tuple().rest; "
                        + "void unused(){value xs={1,2,3}.sequence(); print(xs[1..2].size); print(saved(xs)[1..2].size);}",
                "Integer[] keep(Integer[] items)=>items; "
                        + "void unused(){value xs={1,2,3}.sequence(); print(xs.exceptLast.size); "
                        + "print(keep(xs.tuple().rest).exceptLast.size);}"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && (d.message().contains("Tuple requires")
                || d.message().contains("Tuple conversion requires") || d.message().contains("integer Range")));
    }

    @Test void fixedTupleTraversalOnlyDemandsSlotsAndCanonicalSentinels() throws Exception {
        String fixture = """
                [Integer, Null] make() => [9, null];
                [Null] tail([Integer, Null] pair) => pair.rest;
                [] emptyTail([Null] one) => one.rest;
                [] canonical() => [];
                Iterator<Integer|Null> open([Integer, Null] pair) => pair.iterator();
                Integer[] widen([Integer,Integer] pair) => pair;
                Integer[] through(Integer[] items) => items;
                Iterator<Integer> widened({Integer*} input) => input.iterator();
                Iterator<Null> emptyCursor() => [].iterator();
                shared void run() {
                    value pair = make();
                    for (item in pair) {
                        if (exists item) { print(item); }
                        else { print("null"); }
                    }
                    value only = [4, 5];
                    value it = widened(through(widen(only)));
                    if (!is Finished item = it.next()) { print(item); }
                }
                """;
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("tuple-traversal")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var app = ir[0];
        assertTrue(compiled.successful(), compiled.diagnostics().toString());
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp",
                objects.helper.classes(compiled).toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("9\nnull\n4\n", run.output());
        try (var loader = new URLClassLoader(new java.net.URL[] {
                temp.resolve("tuple-traversal/classes").toUri().toURL()}, null)) {
            var program = loader.loadClass(CeylonJvmCompiler.MAIN_CLASS);
            var pair = sourceMethod(program, app, fixture, " make(").invoke(null);
            var tail = sourceMethod(program, app, fixture, " tail(").invoke(null, pair);
            var empty = sourceMethod(program, app, fixture, " canonical(").invoke(null);
            assertSame(empty, sourceMethod(program, app, fixture, " emptyTail(").invoke(null, tail));
            var open = sourceMethod(program, app, fixture, " open(");
            var first = open.invoke(null, pair);
            var second = open.invoke(null, pair);
            assertNotSame(first, second);
            var next = first.getClass().getDeclaredMethod(fixedTupleSlots(app).next());
            next.setAccessible(true);
            assertSame(next.invoke(first), next.invoke(second));
            assertNull(next.invoke(first));
            var emptyCursor = sourceMethod(program, app, fixture, " emptyCursor(").invoke(null);
            var pullEmpty = emptyCursor.getClass().getDeclaredMethod(fixedTupleSlots(app).next());
            pullEmpty.setAccessible(true);
            var finished = pullEmpty.invoke(emptyCursor);
            assertSame(finished, next.invoke(first));
            assertNull(next.invoke(second));
            assertSame(finished, next.invoke(second));
            assertSame(finished, next.invoke(first));
        }
    }

    @Test void indexLiteralsRetainBackendRangeDiagnostics() throws Exception {
        RejectionBatch.reject(temp.resolve("literal-overflow"), List.of(
                "Integer? unused(Integer[] xs)=>xs[9223372036854775808];",
                "Integer? unused(Integer[] xs)=>xs[-9223372036854775809];",
                "Integer? unused(Integer[] xs)=>xs[#1_0000_0000_0000_0000];"
        ), d -> d.origin() == Diagnostic.Origin.CODEGEN && d.message().contains("Integer literal exceeds JVM 64-bit range"));
    }

    @Test void closedTupleMeasurePreservesNativeWraparoundAndTerminalEffects() throws Exception {
        String fixture = """
                [Integer,Integer,Integer] input() => [7,8,9];
                [Integer?,Integer,Integer] nullableInput() => [null,8,9];
                [] vacant() => [];
                Integer[] bracket([Integer,Integer,Integer] xs, Integer start, Integer count) => xs[start:count];
                Integer[] direct([Integer,Integer,Integer] xs, Integer start, Integer count) => xs.measure(start,count);
                Integer?[] nullableMeasure([Integer?,Integer,Integer] xs) => xs[0:2];
                void showMeasure(Integer[] xs) { for (item in xs) { print(item); } }
                shared void run() {
                    value xs = input();
                    showMeasure(bracket(xs,-1,3));
                    showMeasure(bracket(xs,1,99));
                    print(bracket(xs,7,1).size);
                    showMeasure(direct(xs,-1,-9223372036854775808));
                    print(direct(xs,2147483648,1).size);
                    value nullable = nullableMeasure(nullableInput());
                    print(nullable[0] else -1);
                    print(nullable[1] else -1);
                    value tagged = ["tag",8,9];
                    for (part in tagged[0:2]) {
                        if (is String part) { print(part); } else { print(part); }
                    }
                }
                """;
        var output = temp.resolve("closed-tuple-measure");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                7
                8
                8
                9
                0
                7
                8
                9
                0
                -1
                8
                tag
                8
                """, run.output());
        assertTrue(Files.readString(output.resolve("source-map.tsv"))
                .contains("language/runtime/ceylon/language/Tuple.java\t352\t5"));
        assertFalse(Files.readString(output.resolve("src/org/eclipse/ceylon/fenix/generated/Program.java")).contains("$tupleSpan("));

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var input = sourceMethod(program, app, fixture, " input(").invoke(null);
            var nullable = sourceMethod(program, app, fixture, " nullableInput(").invoke(null);
            var vacant = sourceMethod(program, app, fixture, " vacant(").invoke(null);
            var measuredNullable = sourceMethod(program, app, fixture, " nullableMeasure(").invoke(null, nullable);
            assertArrayEquals(new boolean[]{true, false}, (boolean[]) fieldValue(measuredNullable, "nullable"));
            for (var marker : List.of(" bracket(", " direct(")) {
                var method = sourceMethod(program, app, fixture, marker);
                var full = method.invoke(null, input, -1L, Long.MIN_VALUE);
                assertNotSame(input, full);
                assertSame(input.getClass(), full.getClass());
                assertSame(vacant, fieldValue(full, "terminal"));
                assertNotSame(fieldValue(input, "prefix"), fieldValue(full, "prefix"));
                assertNotSame(fieldValue(input, "nullable"), fieldValue(full, "nullable"));
                assertArrayEquals((Object[]) fieldValue(input, "prefix"), (Object[]) fieldValue(full, "prefix"));
                assertSame(vacant, method.invoke(null, input, 1L, 0L));
                assertSame(vacant, method.invoke(null, input, Long.MAX_VALUE, 2L));
            }

            var slots = fixedTupleSlots(app);
            var sequence = privateClass(program, slots.sequential());
            var sizeSlot = sequenceSizeSlot(sequence);
            var measure = sequenceOperation(sequence, sequence, "terminal measure", long.class, long.class);
            var constructor = input.getClass().getDeclaredConstructor(Object[].class, boolean[].class, sequence);
            constructor.setAccessible(true);
            var calls = new ArrayList<String>();
            var failSize = new java.util.concurrent.atomic.AtomicBoolean();
            var failMeasure = new java.util.concurrent.atomic.AtomicBoolean();
            var sizeFailure = new IllegalStateException("size failed");
            var measureFailure = new IllegalStateException("terminal measure failed");
            var terminal = Proxy.newProxyInstance(loader, new Class<?>[]{sequence}, (proxy, method, args) -> {
                if (sizeSlot.equals(method.getName())) {
                    calls.add("size");
                    if (failSize.get()) throw sizeFailure;
                    return 0L;
                }
                assertEquals(measure, method);
                assertArrayEquals(new Object[]{0L, 0L}, args);
                calls.add("measure");
                if (failMeasure.get()) throw measureFailure;
                return vacant;
            });
            var probed = constructor.newInstance(fieldValue(input, "prefix"), fieldValue(input, "nullable"), terminal);
            var bracket = sourceMethod(program, app, fixture, " bracket(");
            calls.clear();
            bracket.invoke(null, probed, 0L, 2L);
            assertEquals(List.of("size"), calls);
            calls.clear();
            var boundary = bracket.invoke(null, probed, 1L, 2L);
            assertEquals(List.of("size", "measure"), calls);
            assertSame(vacant, fieldValue(boundary, "terminal"));
            calls.clear();
            failMeasure.set(true);
            var terminalFailed = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> bracket.invoke(null, probed, 0L, 3L));
            assertSame(measureFailure, terminalFailed.getCause());
            assertEquals(List.of("size", "measure"), calls);
            calls.clear();
            failSize.set(true);
            var zeroLength = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> bracket.invoke(null, probed, Long.MAX_VALUE, 0L));
            assertSame(sizeFailure, zeroLength.getCause());
            assertEquals(List.of("size"), calls);
        }
    }

    @Test void closedTupleMeasureRejectsUnprovedOwnersAndMutableResults() throws Exception {
        RejectionBatch.reject(temp.resolve("tuple-measure-boundaries"), List.of(
                "Integer[] unused() { value tail = 2..3; return [1,*tail][0:1]; }",
                "Integer[] unused() { value tail = {2,3}.sequence().reversed; return [1,*tail].measure(0,1); }",
                "String[] unused(String[] tail) => [\"head\",*tail].measure(0,1);",
                "void unused() { value xs = [1,2]; value retained = xs.measure; }",
                "void unused() { variable Integer[] xs = [1,2][0:1]; print(xs.size); }",
                "Integer[][2] unused() { value xs = [1,2][0:1]; return xs.slice(0); }",
                "Integer unused() { value xs = [1,*{2,3}.sequence()][1:2]; return [1,*xs].size; }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("Tuple"));
        RejectionBatch.reject(temp.resolve("tuple-measure-static-result"), List.of(
                "[Integer+] unused([Integer,Integer+] xs, Integer length) => xs[0:length];"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC);
    }

    @Test void closedTupleDirectionalSpansPreserveTypedSuffixAndGuardOrder() throws Exception {
        String fixture = """
                [String,Integer,Integer] tagged() => ["tag",1,2];
                [] vacant() => [];
                [Integer,Integer] exactSuffix([String,Integer,Integer] xs) => xs[1...];
                [String,Integer,Integer] zeroSuffix([String,Integer,Integer] xs) => xs[0...];
                Integer firstSuffix([Integer,Integer] suffix) => suffix.first;
                <String|Integer>[] suffixBracket([String,Integer,Integer] xs, Integer bound) => xs[bound...];
                <String|Integer>[] suffixMethod([String,Integer,Integer] xs, Integer bound) => xs.spanFrom(bound);
                <String|Integer>[] prefixBracket([String,Integer,Integer] xs, Integer bound) => xs[...bound];
                <String|Integer>[] prefixMethod([String,Integer,Integer] xs, Integer bound) => xs.spanTo(bound);
                void showParts(<String|Integer>[] xs) {
                    for (item in xs) {
                        if (is String item) { print(item); } else { print(item); }
                    }
                }
                shared void run() {
                    value xs = tagged();
                    [Integer,Integer] saved = xs[1...];
                    Integer n = saved.first;
                    print(n);
                    print(firstSuffix(exactSuffix(xs)));
                    showParts(prefixBracket(xs,1));
                    showParts(prefixMethod(xs,1));
                    showParts(suffixBracket(xs,2));
                    showParts(suffixMethod(xs,2));
                    [] beyond = xs[2147483648...];
                    print(beyond.size);
                }
                """;
        var output = temp.resolve("directional-tuple");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                1
                1
                tag
                1
                tag
                1
                2
                2
                0
                """, run.output());
        var map = Files.readString(output.resolve("source-map.tsv"));
        for (int line : new int[]{402, 472, 484})
            assertTrue(map.contains("language/runtime/ceylon/language/Tuple.java\t" + line + "\t5"));

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var input = sourceMethod(program, app, fixture, " tagged(").invoke(null);
            var vacant = sourceMethod(program, app, fixture, " vacant(").invoke(null);
            var slots = fixedTupleSlots(app);
            var sequence = privateClass(program, slots.sequential());
            var sizeSlot = sequenceSizeSlot(sequence);
            var constructor = input.getClass().getDeclaredConstructor(Object[].class, boolean[].class, sequence);
            constructor.setAccessible(true);
            var calls = new ArrayList<String>();
            var failSize = new java.util.concurrent.atomic.AtomicBoolean();
            var sizeFailure = new IllegalStateException("size was read");
            var terminal = Proxy.newProxyInstance(loader, new Class<?>[]{sequence}, (proxy, method, args) -> {
                assertEquals(sizeSlot, method.getName());
                calls.add(method.getName());
                if (failSize.get()) throw sizeFailure;
                return 0L;
            });
            var probed = constructor.newInstance(fieldValue(input, "prefix"), fieldValue(input, "nullable"), terminal);
            calls.clear();
            failSize.set(true);
            for (var marker : List.of(" prefixBracket(", " prefixMethod(")) {
                var prefix = sourceMethod(program, app, fixture, marker);
                assertSame(vacant, prefix.invoke(null, probed, Long.MIN_VALUE));
                assertTrue(calls.isEmpty());
                var failed = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> prefix.invoke(null, probed, 1L));
                assertSame(sizeFailure, failed.getCause());
                assertEquals(List.of(sizeSlot), calls);
                calls.clear();
            }
            failSize.set(false);
            for (var marker : List.of(" suffixBracket(", " suffixMethod(")) {
                var suffix = sourceMethod(program, app, fixture, marker);
                assertSame(vacant, suffix.invoke(null, probed, 2147483648L));
                assertEquals(List.of(sizeSlot), calls);
                calls.clear();
                var failed = assertThrows(java.lang.reflect.InvocationTargetException.class,
                        () -> suffix.invoke(null, probed, -2147483649L)).getCause();
                assertEquals("ceylon.language.OverflowException", failed.getClass().getName());
                assertEquals("-2147483649 cannot be safely converted into a 32-bit integer", failed.getMessage());
                assertEquals(List.of(sizeSlot), calls);
                calls.clear();
            }
            var zero = sourceMethod(program, app, fixture, " zeroSuffix(").invoke(null, input);
            assertSame(input.getClass(), zero.getClass());
            assertNotSame(input, zero);
            assertNotSame(fieldValue(input, "prefix"), fieldValue(zero, "prefix"));
            assertArrayEquals((Object[]) fieldValue(input, "prefix"), (Object[]) fieldValue(zero, "prefix"));
        }
    }

    @Test void directionalTupleSpansRejectUnprovedOwnersAndInventedPositions() throws Exception {
        RejectionBatch.reject(temp.resolve("directional-tuple-owners"), List.of(
                "Integer[] unused() { value tail = 2..3; return [1,*tail][0...]; }",
                "Integer[] unused() { value tail = {2,3}.sequence().reversed; return [1,*tail].spanTo(1); }",
                "void unused() { value xs = [1,2]; value retained = xs.spanFrom; }",
                "void unused() { variable Integer[] saved = [1,2].spanFrom(0); print(saved.size); }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("Tuple"));
        RejectionBatch.reject(temp.resolve("directional-tuple-positions"), List.of(
                "String unused([String,Integer,Integer] xs) => xs[1...].first;",
                "[Integer,Integer] unused([String,Integer,Integer] xs) => xs.spanFrom(1);",
                "[Integer,Integer] unused([String,Integer,Integer] xs, Integer cut) => xs[cut...];"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC);
    }

    @Test void closedTupleInclusiveSpansPreserveNativeCopyAndFailureOrder() throws Exception {
        String fixture = """
                [Integer,Integer,Integer] input() => [1,2,3];
                [Integer?,Integer,Integer] nullableInput() => [null,2,3];
                [] vacant() => [];
                Integer[] bracket([Integer,Integer,Integer] xs, Integer low, Integer high) => xs[low..high];
                Integer[] direct([Integer,Integer,Integer] xs, Integer low, Integer high) => xs.span(low,high);
                Integer?[] nullableSpan([Integer?,Integer,Integer] xs) => xs[2..0];
                [Integer,Integer,Integer] observe([Integer,Integer,Integer] xs) {
                    print("receiver");
                    return xs;
                }
                Integer bound(String name, Integer n) {
                    print(name);
                    return n;
                }
                void showSpan(Integer[] xs) { for (item in xs) { print(item); } }
                shared void run() {
                    value xs = input();
                    showSpan(observe(xs)[bound("first",0)..bound("last",2147483648)]);
                    showSpan(direct(xs,1,0));
                    print(bracket(xs,7,9).size);
                    value tag = ["tag",1,2];
                    for (item in tag[2..0]) {
                        if (is String item) { print(item); } else { print(item); }
                    }
                    for (item in tag[-2..0]) {
                        if (is String item) { print(item); } else { print(item); }
                    }
                    value reversed = nullableSpan(nullableInput());
                    print(reversed[0] else -1);
                    print(reversed[2] else -1);
                }
                """;
        var output = temp.resolve("closed-tuple-span");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                receiver
                first
                last
                1
                2
                3
                2
                1
                0
                2
                1
                tag
                tag
                3
                -1
                """, run.output());
        assertTrue(Files.readString(output.resolve("source-map.tsv"))
                .contains("language/runtime/ceylon/language/Tuple.java\t402\t5"));

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var input = sourceMethod(program, app, fixture, " input(").invoke(null);
            var nullableInput = sourceMethod(program, app, fixture, " nullableInput(").invoke(null);
            var vacant = sourceMethod(program, app, fixture, " vacant(").invoke(null);
            for (var method : List.of(sourceMethod(program, app, fixture, " bracket("),
                    sourceMethod(program, app, fixture, " direct("))) {
                var full = method.invoke(null, input, 0L, Long.MAX_VALUE);
                assertNotSame(input, full);
                assertSame(input.getClass(), full.getClass());
                assertNotSame(fieldValue(input, "prefix"), fieldValue(full, "prefix"));
                assertNotSame(fieldValue(input, "nullable"), fieldValue(full, "nullable"));
                assertArrayEquals((Object[]) fieldValue(input, "prefix"), (Object[]) fieldValue(full, "prefix"));
                assertSame(vacant, fieldValue(full, "terminal"));
                assertSame(vacant, method.invoke(null, input, 7L, 9L));
                assertSame(vacant, method.invoke(null, input, -2L, Long.MIN_VALUE));
            }
            var reversed = sourceMethod(program, app, fixture, " nullableSpan(").invoke(null, nullableInput);
            assertArrayEquals(new boolean[]{true, false, false}, (boolean[]) fieldValue(nullableInput, "nullable"));
            assertArrayEquals(new boolean[]{false, false, true}, (boolean[]) fieldValue(reversed, "nullable"));

            // Inject a terminal that exposes the ordering of the native guards.
            var slots = fixedTupleSlots(app);
            var sequence = privateClass(program, slots.sequential());
            var sizeSlot = sequenceSizeSlot(sequence);
            var constructor = input.getClass().getDeclaredConstructor(Object[].class, boolean[].class, sequence);
            constructor.setAccessible(true);
            var calls = new ArrayList<String>();
            var failSize = new java.util.concurrent.atomic.AtomicBoolean();
            var sizeFailure = new IllegalStateException("size was read");
            var probe = Proxy.newProxyInstance(loader, new Class<?>[]{sequence}, (proxy, method, args) -> {
                assertEquals(sizeSlot, method.getName());
                calls.add(method.getName());
                if (failSize.get()) throw sizeFailure;
                return 0L;
            });
            var probed = constructor.newInstance(fieldValue(input, "prefix"), fieldValue(input, "nullable"), probe);
            calls.clear();
            failSize.set(true);
            var bracket = sourceMethod(program, app, fixture, " bracket(");
            var overflow = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> bracket.invoke(null, probed, 2147483648L, 0L)).getCause();
            assertEquals("ceylon.language.OverflowException", overflow.getClass().getName());
            assertEquals("2147483648 cannot be safely converted into a 32-bit integer", overflow.getMessage());
            assertTrue(calls.isEmpty());
            var sized = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> bracket.invoke(null, probed, 0L, 2147483648L)).getCause();
            assertSame(sizeFailure, sized);
            assertEquals(List.of(sizeSlot), calls);
        }
    }

    @Test void closedTupleSpanRejectsOpenTerminalsAndUnsupportedEscapes() throws Exception {
        RejectionBatch.reject(temp.resolve("native-tuple-span-uses"), List.of(
                "Integer[] unused() { value tail = 2..3; return [1,*tail][0..1]; }",
                "String[] unused(String[] tail) => [\"head\",*tail].span(0,1);",
                "Integer[] unused() { value tail = {2,3,4}.sequence().rest; return [1,*tail].span(0,1); }",
                "void unused() { value xs = [1,2]; value retained = xs.span; }",
                "void unused() { variable Integer[] xs = [1,2][0..1]; print(xs.size); }",
                "void unused() { value pair = [{1}.sequence(),[]]; value sliced = pair[0..1]; }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("Tuple"));
    }

    private static ScalarIr.FixedTupleOwner fixedTupleSlots(ScalarIr.Application app) {
        var tuple = app.fixedTuple();
        assertNotNull(tuple, "Expected an emitted private fixed-tuple owner");
        return tuple;
    }

    private static java.lang.reflect.Method sequenceOperation(Class<?> sequence, Class<?> result,
            String operation, Class<?>... parameters) {
        var methods = Arrays.stream(sequence.getMethods())
                .filter(method -> method.getReturnType() == result && Arrays.equals(method.getParameterTypes(), parameters))
                .toList();
        assertEquals(1, methods.size(), () -> "Expected one emitted " + operation + " on " + sequence.getName() + ": " + methods);
        return methods.getFirst();
    }

    private static java.lang.reflect.Method sequenceCapability(Class<?> program, Class<?> sequence,
            String operation, Class<?>... parameters) {
        var methods = Arrays.stream(program.getDeclaredClasses())
                .filter(owner -> owner != sequence && owner.isInterface() && sequence.isAssignableFrom(owner))
                .flatMap(owner -> Arrays.stream(owner.getDeclaredMethods()))
                .filter(method -> java.lang.reflect.Modifier.isAbstract(method.getModifiers())
                        && method.getReturnType() == sequence && Arrays.equals(method.getParameterTypes(), parameters))
                .toList();
        assertEquals(1, methods.size(), () -> "Expected one emitted " + operation + " capability for " + sequence.getName() + ": " + methods);
        return methods.getFirst();
    }

    private static java.lang.reflect.Method tupleConversionMethod(Class<?> program, ScalarIr.Application app, Class<?> owner)
            throws NoSuchMethodException {
        var conversions = app.objects().stream()
                .filter(type -> owner.getName().equals(program.getName() + "$" + type.type().binding()))
                .flatMap(type -> type.members().stream())
                .filter(method -> method.location().source().endsWith("/Sequence.ceylon") && method.location().line() == 84)
                .toList();
        assertEquals(1, conversions.size(), () -> "Expected one emitted tuple conversion from Sequence.ceylon:84 on "
                + owner.getName() + ": " + conversions);
        var conversion = owner.getDeclaredMethod(conversions.getFirst().binding());
        assertTrue(conversion.isDefault(), conversion::toString);
        return conversion;
    }
}
