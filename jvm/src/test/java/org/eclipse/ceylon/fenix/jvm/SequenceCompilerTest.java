package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

class SequenceCompilerTest extends StreamCompilerTestSupport {
    @Test void joinedSequenceRetainsOperandsAndExecutesOriginalReads() throws Exception {
        String fixture = """
                [Integer+] appendRequired([Integer+] left, Integer[] right) => left.append(right);
                Integer[] appendMaybe(Integer[] left, Integer[] right) => left.append(right);
                Integer[] prependMaybe(Integer[] left, Integer[] right) => left.prepend(right);
                Integer?[] exactAppend(Integer?[] values) => [].append(values);
                Integer?[] exactPrepend(Integer?[] values) => [].prepend(values);
                [Integer?+] appendNullable([Integer?+] left, Integer?[] right) => left.append(right);
                [Integer+] leftItems() => {1,2}.sequence();
                [Integer+] rightItems() => {3,4}.sequence();
                [Integer?+] nullableItems() => {7,null}.sequence();
                [] canonical() => [];
                Integer sizeOf(Integer[] values) => values.size;
                Iterator<Integer> cursorOf(Integer[] values) => values.iterator();
                Integer? indexOf(Integer[] values, Integer index) => values.getFromFirst(index);
                void replay(Integer[] values) { for (item in values) { print(item); } }
                [Integer+] observed([Integer+] values, String label) {
                    print(label);
                    return values;
                }
                shared void run() {
                    value left = leftItems();
                    value right = rightItems();
                    [].append([]);
                    [].prepend([]);
                    value appended = observed(left, "left").append(observed(right, "right"));
                    value prepended = prependMaybe(right, left);
                    print(appended.size);
                    print(appended.first);
                    print(appended.last);
                    print(appended[-1] else -9);
                    print(appended[1] else -9);
                    print(indexOf(appended, 2) else -9);
                    print(appended[4] else -9);
                    replay(appended);
                    replay(prepended);
                    if (nonempty trusted = prepended) {
                        replay(appendRequired(trusted, {5}.sequence()));
                    }
                    value nullable = appendNullable(nullableItems(), {null,8}.sequence());
                    for (item in nullable) { print(item else -9); }
                    print(nullable[1] else -9);
                    print(nullable[2] else -9);
                    print(leftItems()[0..1].size);
                }
                """;
        var output = temp.resolve("joined-sequence");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                left
                right
                4
                1
                4
                -9
                2
                3
                -9
                1
                2
                3
                4
                1
                2
                3
                4
                1
                2
                3
                4
                5
                7
                -9
                -9
                8
                -9
                -9
                2
                """, run.output());
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        String trusted = "\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/";
        for (var anchor : List.of("Sequence.ceylon\t195\t", "Sequence.ceylon\t204\t", "Sequence.ceylon\t423\t",
                "Sequence.ceylon\t425\t", "Sequence.ceylon\t426\t", "Sequence.ceylon\t431\t",
                "Sequence.ceylon\t481\t", "ChainedIterator.ceylon\t25\t", "Empty.ceylon\t217\t", "Empty.ceylon\t220\t"))
            assertTrue(sourceMap.contains(trusted + anchor), anchor);

        try (var loader = RuntimeTestInputs.loader(classes)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var left = sourceMethod(program, app, fixture, " leftItems(").invoke(null);
            var right = sourceMethod(program, app, fixture, " rightItems(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " canonical(").invoke(null);
            var append = sourceMethod(program, app, fixture, " appendMaybe(");
            var prepend = sourceMethod(program, app, fixture, " prependMaybe(");
            var cursor = sourceMethod(program, app, fixture, " cursorOf(");
            var joined = append.invoke(null, left, right);
            var prepended = prepend.invoke(null, right, left);
            var owner = app.objects().stream().filter(o -> o.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            assertEquals(2, owner.state().size());
            var first = joined.getClass().getDeclaredField(owner.state().getFirst().field());
            var second = joined.getClass().getDeclaredField(owner.state().getLast().field());
            first.setAccessible(true);
            second.setAccessible(true);
            for (var result : List.of(joined, prepended)) {
                assertSame(left, first.get(result));
                assertSame(right, second.get(result));
                assertNotSame(cursor.invoke(null, result), cursor.invoke(null, result));
            }
            for (var join : List.of(append, prepend)) {
                assertSame(left, join.invoke(null, empty, left));
                assertSame(left, join.invoke(null, left, empty));
                assertSame(joined, join.invoke(null, empty, joined));
                assertSame(joined, join.invoke(null, joined, empty));
                assertSame(empty, join.invoke(null, empty, empty));
            }
            var nullable = sourceMethod(program, app, fixture, " nullableItems(").invoke(null);
            for (var marker : List.of(" exactAppend(", " exactPrepend("))
                assertSame(nullable, sourceMethod(program, app, fixture, marker).invoke(null, nullable));

            var trace = new ArrayList<String>();
            var deferred = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{second.getType()},
                    (proxy, method, args) -> {
                        trace.add(method.getName());
                        throw new IllegalStateException("deferred right operand");
                    });
            assertSame(deferred, append.invoke(null, empty, deferred));
            var deferredJoin = append.invoke(null, left, deferred);
            assertSame(deferred, second.get(deferredJoin));
            cursor.invoke(null, deferredJoin);
            assertTrue(trace.isEmpty());
            var size = sourceMethod(program, app, fixture, " sizeOf(");
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> size.invoke(null, deferredJoin));
            assertEquals("deferred right operand", failure.getCause().getMessage());
            assertEquals(1, trace.size());
            assertEquals(owner.members().stream().filter(m -> m.location().line() == 423)
                    .findFirst().orElseThrow().binding(), trace.getFirst());
        }
    }

    @Test void joinedSequenceViewsRetainOwnersAndCopyWithBoundedPulls() throws Exception {
        String fixture = """
                [Integer+] joinViews([Integer+] left, Integer[] right) => left.append(right);
                Integer[] cutViews(Integer[] items, Integer from, Integer to) => items.sublist(from,to);
                Integer[] reverseViews(Integer[] items) => items.reversed;
                Iterator<Integer> cursorViews(Integer[] items) => items.iterator();
                Integer?[] nullableViews(Integer?[] items) => items.sublist(1,2).reversed;
                Array<Integer> copyViews(Integer[] items) => Array(items);
                Array<Integer?> copyNullableViews(Integer?[] items) => Array(items);
                [] viewEmpty() => [];
                [Integer+] viewLeft() => {1,2}.sequence();
                [Integer+] viewRight() => {3,4}.sequence();
                void showViews(Integer[] items) {
                    for (item in items) { print(item); }
                }
                Integer[] observeViewReceiver(Integer[] items) {
                    print("receiver");
                    return items;
                }
                Integer viewBound(String name, Integer bound) {
                    print(name);
                    return bound;
                }
                Integer[] cutWithEffects(Integer[] items, Integer() from, Integer() to)
                    => observeViewReceiver(items).sublist(from(),to());
                shared void run() {
                    value joined = joinViews(viewLeft(),viewRight());
                    value nested = joinViews(joined,{5}.sequence());
                    value cut = cutWithEffects(joined, () => viewBound("from",1), () => viewBound("to",2));
                    print(cut.size);
                    print(cut[0] else -1);
                    print(cut[1] else -1);
                    print(cut[2] else -1);
                    showViews(cut);
                    showViews(cut);
                    value reverseJoin = reverseViews(joined);
                    showViews(reverseJoin);
                    showViews(reverseViews(reverseJoin));
                    showViews(cutViews(nested,2,4));
                    if (nonempty cut) {
                        for (item in copyViews(cut.reversed)) { print(item); }
                    }
                    value reverseCut = reverseViews(cut);
                    for (item in copyViews(reverseViews(reverseCut))) { print(item); }
                    for (item in copyViews(reverseViews(viewLeft()))) { print(item); }
                    for (item in copyViews(viewRight())) { print(item); }
                    print(copyViews(cutViews(joined,7,8)).size);
                    print(reverseViews([]).size);
                    value nullable = {7,null}.sequence().append({8,null}.sequence());
                    for (item in copyNullableViews(nullableViews(nullable))) { print(item else -9); }
                }
                """;
        var output = temp.resolve("joined-views");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                receiver
                from
                to
                2
                2
                3
                -1
                2
                3
                2
                3
                4
                3
                2
                1
                1
                2
                3
                4
                3
                4
                5
                3
                2
                2
                3
                2
                1
                3
                4
                0
                0
                8
                -9
                """, run.output());
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        for (var anchor : List.of("Sequence.ceylon\t102\t", "Sequence.ceylon\t103\t", "Sequence.ceylon\t122\t",
                "Sequence.ceylon\t288\t", "Sequence.ceylon\t302\t", "Sequence.ceylon\t370\t", "Array.ceylon\t64\t"))
            assertTrue(sourceMap.contains("/" + anchor), anchor);

        try (var loader = RuntimeTestInputs.loader(classes)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var left = sourceMethod(program, app, fixture, " viewLeft(").invoke(null);
            var right = sourceMethod(program, app, fixture, " viewRight(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " viewEmpty(").invoke(null);
            var join = sourceMethod(program, app, fixture, " joinViews(");
            var cut = sourceMethod(program, app, fixture, " cutViews(");
            var reverse = sourceMethod(program, app, fixture, " reverseViews(");
            var cursor = sourceMethod(program, app, fixture, " cursorViews(");
            var copy = sourceMethod(program, app, fixture, " copyNullableViews(");
            var joined = join.invoke(null, left, right);
            var view = cut.invoke(null, joined, Long.MIN_VALUE, 2L);
            var viewType = app.objects().stream().filter(o -> o.type().binding().equals("$subsequence")).findFirst().orElseThrow();
            var state = viewType.state();
            assertSame(joined, fieldValue(view, state.getFirst().field()));
            assertEquals(0L, fieldValue(view, state.get(2).field()));
            assertEquals(2L, fieldValue(view, state.get(3).field()));
            assertSame(empty, cut.invoke(null, joined, 4L, Long.MAX_VALUE));
            assertSame(empty, cut.invoke(null, empty, Long.MIN_VALUE, Long.MAX_VALUE));
            assertSame(empty, reverse.invoke(null, empty));
            assertSame(joined, reverse.invoke(null, reverse.invoke(null, joined)));
            var reverseView = reverse.invoke(null, view);
            assertSame(view, reverse.invoke(null, reverseView));
            for (var input : List.of(view, reverseView))
                assertNotSame(cursor.invoke(null, input), cursor.invoke(null, input));

            var joinOwner = app.objects().stream().filter(o -> o.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var operand = privateClass(program, joinOwner.state().getLast().type());
            var sizeSlot = sequenceSizeSlot(operand);
            var trace = new ArrayList<String>();
            var deferred = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{operand}, (proxy, method, args) -> {
                trace.add(method.getName());
                if (method.getName().equals(sizeSlot)) return 2L;
                if (method.getName().equals("$sequenceAdmitsNull")) return false;
                throw new IllegalStateException("deferred element access");
            });
            var deferredJoin = join.invoke(null, left, deferred);
            var deferredView = cut.invoke(null, deferredJoin, 1L, 2L);
            assertEquals(List.of(sizeSlot, "$sequenceAdmitsNull", sizeSlot), trace);
            trace.clear();
            reverse.invoke(null, deferredJoin);
            assertTrue(trace.isEmpty());
            assertSame(deferredJoin, fieldValue(deferredView, state.getFirst().field()));
            assertSame(empty, cut.invoke(null, deferredJoin, 2L, 1L));
            assertTrue(trace.isEmpty());

            var effect = sourceMethod(program, app, fixture, " cutWithEffects(");
            var bound = effect.getParameterTypes()[1];
            var from = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{bound}, (proxy, method, args) -> {
                trace.add("from");
                throw new IllegalStateException("failed from");
            });
            var to = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{bound}, (proxy, method, args) -> {
                trace.add("to");
                return 2L;
            });
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> effect.invoke(null, deferredJoin, from, to));
            assertEquals("failed from", failure.getCause().getMessage());
            assertEquals(List.of("from"), trace);

            var copyInput = app.functions().stream().filter(fn -> fn.binding().equals(copy.getName()))
                    .findFirst().orElseThrow().parameters().getFirst().type();
            var bridge = app.arrayInputs().stream()
                    .filter(input -> input.iterable().equals(copyInput) || input.lists().contains(copyInput))
                    .findFirst().orElseThrow();
            var viewInput = privateClass(program, bridge.lists().getFirst());
            var iterator = viewInput.getMethod(bridge.iteratorSlot()).getReturnType();
            var nextSlot = bridge.nextSlot();
            var array = loader.loadClass("ceylon.language.Array");
            var storage = array.getMethod("toArray");
            assertSame(array, copy.getReturnType());
            RuntimeTestInputs.assertLanguageOrigin(array);
            var size = new long[]{2};
            var item = loader.loadClass("ceylon.language.Integer").getMethod("instance", long.class).invoke(null, 7L);
            var instrumentedCursor = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{iterator}, (proxy, method, args) -> {
                assertEquals(nextSlot, method.getName());
                int next = trace.size();
                trace.add("next");
                if (next == 2) return null;
                if (next == 3) return item;
                throw new AssertionError("unexpected terminal pull");
            });
            var instrumentedView = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{viewInput}, (proxy, method, args) -> {
                if (method.getName().equals(bridge.sizeSlot())) {
                    trace.add("size");
                    return size[0];
                }
                assertEquals(bridge.iteratorSlot(), method.getName());
                trace.add("iterator");
                return instrumentedCursor;
            });
            trace.clear();
            var saved = copy.invoke(null, instrumentedView);
            var contents = (Object[]) storage.invoke(saved);
            assertArrayEquals(new Object[]{null, item}, contents);
            assertEquals(List.of("size", "iterator", "next", "next"), trace);
            for (long oversized : new long[]{(long) Integer.MAX_VALUE + 1, (long) Integer.MIN_VALUE - 1}) {
                trace.clear();
                size[0] = oversized;
                var overflow = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> copy.invoke(null, instrumentedView));
                assertEquals("ceylon.language.OverflowException", overflow.getCause().getClass().getName());
                assertEquals(List.of("size"), trace);
            }
            trace.clear();
            size[0] = 0;
            assertArrayEquals(new Object[0], (Object[]) storage.invoke(copy.invoke(null, instrumentedView)));
            assertEquals(List.of("size", "iterator"), trace);

            trace.clear();
            var finished = loader.loadClass("ceylon.language.finished_").getMethod("get_").invoke(null);
            var iterableCursor = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{iterator}, (proxy, method, args) -> {
                assertEquals(nextSlot, method.getName());
                trace.add("next");
                return trace.size() == 2 ? item : finished;
            });
            var iterable = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{operand}, (proxy, method, args) -> {
                assertEquals(bridge.iteratorSlot(), method.getName());
                trace.add("iterator");
                return iterableCursor;
            });
            assertArrayEquals(new Object[]{item}, (Object[]) storage.invoke(copy.invoke(null, iterable)));
            assertEquals(List.of("iterator", "next", "next"), trace);
        }
    }

    @Test void joinedSequenceSpanRetainsSeamsAndExecutesOriginalFallback() throws Exception {
        String fixture = """
                [Integer+] joinSpan([Integer+] left, Integer[] right) => left.append(right);
                [Integer+] leftSpan() => {1,2}.sequence();
                [Integer+] rightSpan() => {3,4}.sequence();
                [Integer+] ordinarySpan() => {1,2,3,4}.sequence();
                [] emptySpan() => [];
                Integer[] indexedSpan(Integer[] items, Integer from, Integer to) => items[from..to];
                Integer[] directSpan(Integer[] items, Integer from, Integer to) => items.span(from,to);
                Integer?[] nullableSpan(Integer?[] items, Integer from, Integer to) => items[from..to];
                Integer[](Integer,Integer) retainedSpan(Integer[] items) => items.span;
                Integer[] observeSpan(Integer[] items, String label) {
                    print(label);
                    return items;
                }
                Integer markSpan(String label, Integer bound) {
                    print(label);
                    return bound;
                }
                void showSpan(Integer[] items) {
                    print(items.size);
                    if (nonempty items) {
                        print(items[0]);
                        for (item in items) { print(item); }
                    }
                }
                shared void run() {
                    value original = joinSpan(leftSpan(),rightSpan());
                    value forward = observeSpan(original,"index")[markSpan("from",1)..markSpan("to",2)];
                    value backward = observeSpan(original,"direct").span(markSpan("from",2),markSpan("to",1));
                    showSpan(forward);
                    showSpan(backward);
                    showSpan(forward);
                    showSpan(indexedSpan(original,-4,1));
                    showSpan(indexedSpan(original,2,8));
                    showSpan(directSpan(original,0,3));
                    showSpan(directSpan(original,3,0));
                    showSpan(indexedSpan(original,-5,-2));
                    showSpan(directSpan(original,8,6));
                    showSpan(indexedSpan(original,1,1));
                    showSpan(directSpan(ordinarySpan(),0,3));
                    showSpan(retainedSpan(ordinarySpan())(1,2));
                    showSpan(original);
                    value nested = joinSpan(joinSpan(joinSpan(leftSpan(),rightSpan()),{5}.sequence()),{6}.sequence());
                    value across = indexedSpan(nested,3,5);
                    print(across[1] else -1);
                    showSpan(across);
                    showSpan(indexedSpan(nested,4,2));
                    for (item in Array(backward.sublist(0,1))) { print(item); }
                    value nullable = {7,null}.sequence().append({8,null}.sequence());
                    for (item in nullableSpan(nullable,1,2)) { print(item else -9); }
                }
                """;
        var output = temp.resolve("joined-span");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                index
                from
                to
                direct
                from
                to
                2
                2
                2
                3
                2
                3
                3
                2
                2
                2
                2
                3
                2
                1
                1
                2
                2
                3
                3
                4
                4
                1
                1
                2
                3
                4
                4
                4
                4
                3
                2
                1
                0
                0
                1
                2
                2
                4
                1
                1
                2
                3
                4
                2
                2
                2
                3
                4
                1
                1
                2
                3
                4
                5
                3
                4
                4
                5
                6
                3
                5
                5
                4
                3
                3
                2
                -9
                8
                """, run.output());
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        for (var anchor : List.of("Sequence.ceylon\t233\t", "Sequence.ceylon\t240\t", "Sequence.ceylon\t249\t",
                "Sequence.ceylon\t468\t", "Sequence.ceylon\t473\t", "Sequence.ceylon\t477\t", "Array.ceylon\t64\t"))
            assertTrue(sourceMap.contains("/" + anchor), anchor);

        try (var loader = RuntimeTestInputs.loader(classes)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var left = sourceMethod(program, app, fixture, " leftSpan(").invoke(null);
            var right = sourceMethod(program, app, fixture, " rightSpan(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " emptySpan(").invoke(null);
            var ordinary = sourceMethod(program, app, fixture, " ordinarySpan(").invoke(null);
            var join = sourceMethod(program, app, fixture, " joinSpan(");
            var indexed = sourceMethod(program, app, fixture, " indexedSpan(");
            var direct = sourceMethod(program, app, fixture, " directSpan(");
            var joined = join.invoke(null, left, right);
            var nestedLeft = join.invoke(null, joined, right);
            var nestedRight = join.invoke(null, left, joined);
            var reverseType = app.objects().stream().filter(o -> o.type().binding().equals("$reverse")).findFirst().orElseThrow();
            var arrayType = app.objects().stream().filter(o -> o.type().binding().equals("$arraySequence")).findFirst().orElseThrow();
            var reverseOuter = reverseType.state().getFirst().field();
            var arrayField = arrayType.state().getFirst().field();
            for (var span : List.of(direct, indexed)) {
                assertSame(left, span.invoke(null, joined, -4L, 1L));
                assertSame(right, span.invoke(null, joined, 2L, 8L));
                assertSame(joined, span.invoke(null, nestedLeft, -4L, 3L));
                assertSame(joined, span.invoke(null, nestedRight, 2L, 8L));
                assertSame(joined, span.invoke(null, joined, 0L, 3L));
                assertSame(joined, span.invoke(null, joined, Long.MIN_VALUE, Long.MAX_VALUE));
                assertSame(joined, fieldValue(span.invoke(null, joined, 3L, 0L), reverseOuter));
                assertSame(joined, fieldValue(span.invoke(null, joined, Long.MAX_VALUE, Long.MIN_VALUE), reverseOuter));
                assertSame(empty, span.invoke(null, joined, -5L, -2L));
                assertSame(empty, span.invoke(null, joined, 8L, 6L));
                assertSame(empty, span.invoke(null, empty, 0L, 3L));
                var nativeCopy = span.invoke(null, ordinary, 0L, 3L);
                assertNotSame(ordinary, nativeCopy);
                assertNotSame(fieldValue(ordinary, arrayField), fieldValue(nativeCopy, arrayField));
                for (var bounds : List.of(List.of(1L, 2L), List.of(2L, 1L), List.of(1L, 1L))) {
                    var copy = span.invoke(null, joined, bounds.getFirst(), bounds.getLast());
                    var next = span.invoke(null, joined, bounds.getFirst(), bounds.getLast());
                    assertSame(ordinary.getClass(), copy.getClass());
                    assertNotSame(fieldValue(copy, arrayField), fieldValue(next, arrayField));
                }
            }

            var trace = new ArrayList<String>();
            var failure = new IllegalStateException("failed operand size");
            var joinType = app.objects().stream().filter(o -> o.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var operand = privateClass(program, joinType.state().getFirst().type());
            var sizeSlot = sequenceSizeSlot(operand);
            var leftCapture = spanOperand(loader, operand, sizeSlot, "left", trace, null);
            var rightCapture = spanOperand(loader, operand, sizeSlot, "right", trace, null);
            var constructor = privateClass(program, joinType.type()).getDeclaredConstructor(operand, operand);
            constructor.setAccessible(true);
            var measured = constructor.newInstance(leftCapture, rightCapture);
            assertSame(leftCapture, direct.invoke(null, measured, -4L, 1L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            assertSame(rightCapture, indexed.invoke(null, measured, 2L, 8L));
            assertEquals(List.of("left", "left", "right"), trace);
            trace.clear();
            var failedRight = constructor.newInstance(leftCapture,
                    spanOperand(loader, operand, sizeSlot, "right", trace, failure));
            assertSame(leftCapture, direct.invoke(null, failedRight, -4L, 1L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> indexed.invoke(null, failedRight, 2L, 8L));
            assertSame(failure, thrown.getCause());
            assertEquals(List.of("left", "left", "right"), trace);
        }
    }

    private static Object spanOperand(ClassLoader loader, Class<?> type, String sizeSlot,
                                      String side, List<String> trace, RuntimeException failure) {
        return java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{type}, (proxy, method, args) -> {
            assertEquals(sizeSlot, method.getName());
            trace.add(side);
            if (failure != null) throw failure;
            return 2L;
        });
    }


    @Test void joinedDirectionalSlicesPreserveCutoverAndVirtualSpan() throws Exception {
        String fixture = """
                [Integer+] joinDirectional([Integer+] left, Integer[] right) => left.append(right);
                [Integer+] leftDirectional() => {1,2}.sequence();
                [Integer+] rightDirectional() => {3,4}.sequence();
                [Integer+] ordinaryDirectional() => {1,2,3,4}.sequence();
                [] emptyDirectional() => [];
                Integer[] prefix(Integer[] xs, Integer to) => xs[...to];
                Integer[] suffix(Integer[] xs, Integer from) => xs[from...];
                Integer[] measureIndex(Integer[] xs, Integer from, Integer length) => xs[from:length];
                Integer[] prefixDirect(Integer[] xs, Integer to) => xs.spanTo(to);
                Integer[] suffixDirect(Integer[] xs, Integer from) => xs.spanFrom(from);
                Integer[] measureDirect(Integer[] xs, Integer from, Integer length) => xs.measure(from,length);
                Integer[] observedDirectional(Integer[] xs, String name) {
                    print(name);
                    return xs;
                }
                Integer directionalBound(String name, Integer endpoint) {
                    print(name);
                    return endpoint;
                }
                void showDirectional(String name, Integer[] xs) {
                    print(name);
                    for (x in xs) { print(x); }
                }
                Integer? readDirectional(Integer[] xs, Integer index) => xs[index];
                shared void run() {
                    value left = leftDirectional();
                    value xs = joinDirectional(left,rightDirectional());
                    value cutover = left.size;
                    showDirectional("prefix", observedDirectional(xs,"prefix receiver")[...directionalBound("to",cutover-1)]);
                    showDirectional("suffix", observedDirectional(xs,"suffix receiver").spanFrom(directionalBound("from",cutover)));
                    value across = observedDirectional(xs,"measure receiver")
                        [directionalBound("from",cutover-1):directionalBound("length",cutover)];
                    showDirectional("across", across);
                    print(readDirectional(across,1) else -1);
                    showDirectional("prefix miss", prefixDirect(xs,2));
                    showDirectional("suffix miss", suffix(xs,1));
                    showDirectional("redispatch", measureDirect(xs,-1,3));
                    print(prefix(xs,-1).size);
                    print(suffixDirect(xs,4).size);
                    print(measureIndex(xs,1,0).size);
                    print(measureDirect(xs,1,-1).size);
                    print(measureIndex([],0,1).size);
                    showDirectional("wrapped", measureIndex(xs,3,9223372036854775807));
                    showDirectional("native", measureIndex(ordinaryDirectional(),3,9223372036854775807));
                    value nested = joinDirectional(xs,{5}.sequence());
                    showDirectional("nested", prefixDirect(nested,xs.size-1));
                    value nullable = {7,null}.sequence().append({8,null}.sequence());
                    for (x in nullable.measure(1,2)) { print(x else -9); }
                }
                """;
        var output = temp.resolve("joined-directional");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                prefix receiver
                to
                prefix
                1
                2
                suffix receiver
                from
                suffix
                3
                4
                measure receiver
                from
                length
                across
                2
                3
                3
                prefix miss
                1
                2
                3
                suffix miss
                2
                3
                4
                redispatch
                1
                2
                0
                0
                0
                0
                0
                wrapped
                4
                3
                2
                1
                native
                nested
                1
                2
                3
                4
                -9
                8
                """, run.output());
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        for (var anchor : List.of("Sequence.ceylon\t255\t", "Sequence.ceylon\t259\t", "Sequence.ceylon\t264\t",
                "Sequence.ceylon\t444\t", "Sequence.ceylon\t449\t", "Sequence.ceylon\t462\t"))
            assertTrue(sourceMap.contains("/" + anchor), anchor);

        try (var loader = RuntimeTestInputs.loader(classes)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var left = sourceMethod(program, app, fixture, " leftDirectional(").invoke(null);
            var right = sourceMethod(program, app, fixture, " rightDirectional(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " emptyDirectional(").invoke(null);
            var ordinary = sourceMethod(program, app, fixture, " ordinaryDirectional(").invoke(null);
            var join = sourceMethod(program, app, fixture, " joinDirectional(");
            var joined = join.invoke(null, left, right);
            var nested = join.invoke(null, joined, right);
            var prefixes = List.of(sourceMethod(program, app, fixture, " prefix("),
                    sourceMethod(program, app, fixture, " prefixDirect("));
            var suffixes = List.of(sourceMethod(program, app, fixture, " suffix("),
                    sourceMethod(program, app, fixture, " suffixDirect("));
            var measures = List.of(sourceMethod(program, app, fixture, " measureIndex("),
                    sourceMethod(program, app, fixture, " measureDirect("));
            for (var prefix : prefixes) {
                assertSame(left, prefix.invoke(null, joined, 1L));
                assertSame(joined, prefix.invoke(null, nested, 3L));
                assertSame(empty, prefix.invoke(null, joined, -1L));
                assertSame(empty, prefix.invoke(null, empty, 1L));
            }
            for (var suffix : suffixes) {
                assertSame(right, suffix.invoke(null, joined, 2L));
                assertSame(empty, suffix.invoke(null, joined, 4L));
                assertSame(empty, suffix.invoke(null, empty, 0L));
            }
            var reverseType = app.objects().stream().filter(o -> o.type().binding().equals("$reverse")).findFirst().orElseThrow();
            var arrayType = app.objects().stream().filter(o -> o.type().binding().equals("$arraySequence")).findFirst().orElseThrow();
            var arrayField = arrayType.state().getFirst().field();
            for (var measure : measures) {
                assertSame(left, measure.invoke(null, joined, 0L, 2L));
                assertSame(right, measure.invoke(null, joined, 2L, 8L));
                assertSame(left, measure.invoke(null, joined, -1L, 3L));
                assertSame(empty, measure.invoke(null, empty, 0L, 1L));
                assertSame(empty, measure.invoke(null, joined, 1L, 0L));
                assertSame(empty, measure.invoke(null, joined, 1L, -1L));
                assertSame(empty, measure.invoke(null, ordinary, 3L, Long.MAX_VALUE));
                var wrapped = measure.invoke(null, joined, 3L, Long.MAX_VALUE);
                assertSame(joined, fieldValue(wrapped, reverseType.state().getFirst().field()));
                var copy = measure.invoke(null, joined, 1L, 2L);
                assertSame(ordinary.getClass(), copy.getClass());
                assertNotSame(fieldValue(copy, arrayField), fieldValue(measure.invoke(null, joined, 1L, 2L), arrayField));
            }

            var joinType = app.objects().stream().filter(o -> o.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var operand = privateClass(program, joinType.state().getFirst().type());
            var constructor = privateClass(program, joinType.type()).getDeclaredConstructor(operand, operand);
            constructor.setAccessible(true);
            var sizeSlot = sequenceSizeSlot(operand);
            var trace = new ArrayList<String>();
            var leftCapture = spanOperand(loader, operand, sizeSlot, "left", trace, null);
            var rightCapture = spanOperand(loader, operand, sizeSlot, "right", trace, null);
            var sample = constructor.newInstance(leftCapture, rightCapture);
            var prefix = prefixes.getFirst();
            var suffix = suffixes.getLast();
            var measure = measures.getLast();
            assertSame(leftCapture, prefix.invoke(null, sample, 1L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            assertSame(rightCapture, suffix.invoke(null, sample, 2L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            assertSame(leftCapture, measure.invoke(null, sample, 0L, 2L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            assertSame(rightCapture, measure.invoke(null, sample, 2L, 8L));
            assertEquals(List.of("left", "right"), trace);
            trace.clear();
            assertSame(leftCapture, measure.invoke(null, sample, -1L, 3L));
            assertEquals(List.of("left", "left"), trace);
            trace.clear();
            assertSame(empty, measure.invoke(null, sample, 1L, 0L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            assertSame(empty, prefix.invoke(null, sample, -1L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            assertSame(empty, suffix.invoke(null, sample, 4L));
            assertEquals(List.of("left", "left", "right"), trace);
            trace.clear();

            var failure = new IllegalStateException("failed right size");
            var failed = constructor.newInstance(leftCapture, spanOperand(loader, operand, sizeSlot, "right", trace, failure));
            assertSame(leftCapture, prefix.invoke(null, failed, 1L));
            assertEquals(List.of("left"), trace);
            trace.clear();
            var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> measure.invoke(null, failed, 2L, 8L));
            assertSame(failure, thrown.getCause());
            assertEquals(List.of("left", "right"), trace);
        }
    }


    @Test void joinedSplitPreservesSeamAndRedispatchesThroughTheOriginalDefault() throws Exception {
        String fixture = """
                Integer[][2] split(Integer[] xs, Integer index) => xs.slice(index);
                Integer[][2] exactSplit([Integer+] xs, Integer index) => xs.slice(index);
                Integer?[][2] nullableSplit(Integer?[] xs, Integer index) => xs.slice(index);
                [Integer+] joinForSplit([Integer+] a, [Integer+] b) => a.append(b);
                [Integer+] leftInput() => {1,2}.sequence();
                [Integer+] rightInput() => {3,4}.sequence();
                [] vacantInput() => [];
                Integer[] splitHead(Integer[][2] pair) => pair.first;
                Integer[] splitTail(Integer[][2] pair) => pair[1];
                void showSplit(Integer[] xs) { for (item in xs) { print(item); } }
                shared void run() {
                    value joined = joinForSplit(leftInput(),rightInput());
                    value seam = split(joined,2);
                    showSplit(splitHead(seam));
                    showSplit(splitTail(seam));
                    value off = leftInput().append(rightInput()).slice(1);
                    showSplit(off[0]);
                    showSplit(off[1]);
                    value nested = joinForSplit(joined,{5,6}.sequence());
                    showSplit(splitHead(exactSplit(nested,4)));
                    value nullable = nullableSplit({null,8}.sequence().append({9,null}.sequence()),1);
                    print(nullable.first[0] else -1);
                    print(nullable[1][0] else -1);
                    print(nullable[1][1] else -1);
                    print(nullable[1][2] else -1);
                    print(split(split(joined,0)[1],2).first.size);
                    print(split(leftInput(),1).first.size);
                    print(split([],0)[1].size);
                }
                """;
        var output = temp.resolve("joined-split");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                1
                2
                3
                4
                1
                2
                3
                4
                1
                2
                3
                4
                -1
                8
                9
                -1
                2
                1
                0
                """, run.output());
        var map = Files.readString(output.resolve("source-map.tsv"));
        for (int line : new int[]{229, 437, 438, 439, 444, 449})
            assertTrue(map.contains("/Sequence.ceylon\t" + line + "\t"), Integer.toString(line));

        try (var loader = RuntimeTestInputs.loader(classes)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var join = sourceMethod(program, app, fixture, " joinForSplit(");
            var split = sourceMethod(program, app, fixture, " split(");
            var exact = sourceMethod(program, app, fixture, " exactSplit(");
            var head = sourceMethod(program, app, fixture, " splitHead(");
            var tail = sourceMethod(program, app, fixture, " splitTail(");
            var left = sourceMethod(program, app, fixture, " leftInput(").invoke(null);
            var right = sourceMethod(program, app, fixture, " rightInput(").invoke(null);
            var vacant = sourceMethod(program, app, fixture, " vacantInput(").invoke(null);
            var joined = join.invoke(null, left, right);
            var nested = join.invoke(null, joined, right);
            var backing = app.objects().stream().filter(o -> o.type().binding().equals("$arraySequence")).findFirst().orElseThrow()
                    .state().getFirst().field();
            for (var method : List.of(split, exact)) {
                var seam = method.invoke(null, joined, 2L);
                assertSame(left, head.invoke(null, seam));
                assertSame(right, tail.invoke(null, seam));
                assertNotSame(seam, method.invoke(null, joined, 2L));
                assertSame(joined, head.invoke(null, method.invoke(null, nested, 4L)));
                var zero = method.invoke(null, joined, 0L);
                assertSame(vacant, head.invoke(null, zero));
                assertSame(joined, tail.invoke(null, zero));
                var end = method.invoke(null, joined, 4L);
                assertSame(joined, head.invoke(null, end));
                assertSame(vacant, tail.invoke(null, end));
                var min = method.invoke(null, joined, Long.MIN_VALUE);
                assertSame(joined, head.invoke(null, min));
                assertSame(joined, tail.invoke(null, min));
                var off = method.invoke(null, joined, 1L);
                var again = method.invoke(null, joined, 1L);
                for (var project : List.of(head, tail)) {
                    var partial = project.invoke(null, off);
                    assertEquals(left.getClass(), partial.getClass());
                    assertNotSame(fieldValue(left, backing), fieldValue(partial, backing));
                    assertNotSame(fieldValue(right, backing), fieldValue(partial, backing));
                    assertNotSame(fieldValue(partial, backing), fieldValue(project.invoke(null, again), backing));
                }
            }
            var empty = split.invoke(null, vacant, 2L);
            assertSame(vacant, head.invoke(null, empty));
            assertSame(vacant, tail.invoke(null, empty));
            assertSame(left, tail.invoke(null, split.invoke(null, left, 0L)));

            var joinedType = app.objects().stream().filter(o -> o.type().binding().equals("$joinedSequence")).findFirst().orElseThrow();
            var capture = privateClass(program, joinedType.state().getFirst().type());
            var constructor = privateClass(program, joinedType.type()).getDeclaredConstructor(capture, capture);
            constructor.setAccessible(true);
            var calls = new ArrayList<String>();
            var sizeSlot = sequenceSizeSlot(capture);
            var leftProbe = spanOperand(loader, capture, sizeSlot, "left", calls, null);
            var failure = new IllegalStateException("unexpected size read");
            var rightProbe = spanOperand(loader, capture, sizeSlot, "right", calls, failure);
            var probedSeam = split.invoke(null, constructor.newInstance(leftProbe, rightProbe), 2L);
            assertSame(leftProbe, head.invoke(null, probedSeam));
            assertSame(rightProbe, tail.invoke(null, probedSeam));
            assertEquals(List.of("left"), calls);
            calls.clear();
            var failed = constructor.newInstance(spanOperand(loader, capture, sizeSlot, "left", calls, failure), rightProbe);
            var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> split.invoke(null, failed, 2L));
            assertSame(failure, thrown.getCause());
            assertEquals(List.of("left"), calls);
        }
    }

    @Test void joinedSplitProofRejectsMutableEscapesFromEitherPosition() throws Exception {
        RejectionBatch.reject(temp.resolve("joined-split-escapes"), List.of(
                """
                Integer[][2] split(Integer[] xs, Integer index) => xs.slice(index);
                Integer[] head(Integer[][2] pair) => pair[0];
                void unused([Integer+] a, Integer[] b) {
                    variable Integer[] escaped = head(split(a.append(b),4));
                    print(escaped.size);
                }
                """,
                """
                Integer[][2] split(Integer[] xs, Integer index) => xs.slice(index);
                Integer[] tail(Integer[][2] pair) => pair[1];
                void unused([Integer+] a, Integer[] b) {
                    variable Integer[] escaped = tail(split(a.append(b),0));
                    print(escaped.size);
                }
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("joined sequence requires"));
    }

    @Test void checkedJoinSplitKeepsItsOriginalSeamAndOperands() throws Exception {
        String fixture = """
                Integer? optional(Integer n) => n;
                Integer? missing() => null;
                [Integer?+] leftInputs() => {optional(7),missing()}.sequence();
                [Integer?+] rightInputs() => {optional(11),optional(13)}.sequence();
                [] noInputs() => [];
                [Integer?+] marked(String label, [Integer?+] input) {
                    print(label);
                    return input;
                }
                Integer markedCut(Integer index) {
                    print("cut");
                    return index;
                }
                [Integer?+] combine([Integer?+] left, Integer?[] right)
                        => left.append { elements=right; };
                Integer?[] before(Integer?[] left, Integer?[] right) => left.prepend(right);
                Integer?[][2] divide(Integer?[] input, Integer key) => input.slice { index=key; };
                shared void run() {
                    value left = leftInputs();
                    value right = rightInputs();
                    value joined = combine(marked("left",left),marked("right",right));
                    value seam = divide(joined,markedCut(2));
                    for (n in seam.first) { print(n else -1); }
                    for (n in seam[1]) { print(n else -1); }
                    value within = divide(joined,1);
                    for (n in within[1]) { print(n else -1); }
                    print(combine(left,noInputs()).size);
                    print(before(noInputs(),right).size);
                }
                """;
        var output = temp.resolve("checked-join-split");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all",
                "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("left\nright\ncut\n7\n-1\n11\n13\n-1\n11\n13\n2\n2\n", run.output());
        var map = Files.readString(output.resolve("source-map.tsv"));
        for (int line : List.of(195,204,229,437,439))
            assertTrue(map.contains("/Sequence.ceylon\t" + line + "\t"), "Sequence.ceylon line " + line);

        try (var loader = RuntimeTestInputs.loader(classes)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var left = sourceMethod(program, app, fixture, " leftInputs(").invoke(null);
            var right = sourceMethod(program, app, fixture, " rightInputs(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " noInputs(").invoke(null);
            var combine = sourceMethod(program, app, fixture, " combine(");
            var prepend = sourceMethod(program, app, fixture, " before(");
            assertSame(left, combine.invoke(null, left, empty));
            assertSame(right, prepend.invoke(null, empty, right));
            var joined = combine.invoke(null, left, right);
            var divide = sourceMethod(program, app, fixture, " divide(");
            var halves = divide.invoke(null, joined, 2L);
            var index = halves.getClass().getDeclaredMethod(app.fixedTuple().index(), long.class);
            index.setAccessible(true);
            assertSame(left, index.invoke(halves, 0L));
            assertSame(right, index.invoke(halves, 1L));
        }
    }

    @Test void ordinarySequenceSplitExecutesOriginalBodiesInOrder() throws Exception {
        String fixture = """
                Integer[][2] split(Integer[] xs, Integer cut) => xs.slice(cut);
                Integer[][2] splitExact([Integer+] xs, Integer cut) => xs.slice(cut);
                Integer?[][2] splitNullable(Integer?[] xs, Integer cut) => xs.slice(cut);
                [][2] splitEmpty(Integer cut) => [].slice(cut);
                [Integer+] input() => {1,2,3,4}.sequence();
                [] emptyInput() => [];
                Integer[] observedReceiver(Integer[] xs) {
                    print("receiver");
                    return xs;
                }
                Integer observedCut(Integer cut) {
                    print("cut");
                    return cut;
                }
                Integer[][2] observedSplit(Integer[] xs, Integer cut) => observedReceiver(xs).slice(observedCut(cut));
                void showSplitHalf(Integer[] xs) { for (item in xs) { print(item); } }
                shared void run() {
                    value halves = observedSplit(input(), 2);
                    showSplitHalf(halves.first);
                    showSplitHalf(halves[1]);
                    value atMin = split(input(), -9223372036854775808);
                    print(atMin[0].size);
                    print(atMin[1].size);
                    value nullable = splitNullable({null,8,9}.sequence(), 2);
                    print(nullable.first.size);
                    print(nullable.first[0] else -1);
                    print(nullable[0][1] else -1);
                    print(nullable[1][0] else -1);
                    value vacant = splitEmpty(4);
                    [] left = vacant.first;
                    [] right = vacant[1];
                    print(left.size);
                    print(right.size);
                }
                """;
        var output = temp.resolve("ordinary-split");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                receiver
                cut
                1
                2
                3
                4
                4
                4
                2
                -1
                8
                9
                0
                0
                """, run.output());
        var sourceMap = Files.readString(output.resolve("source-map.tsv"));
        assertTrue(sourceMap.contains("/Sequence.ceylon\t229\t"));
        assertTrue(sourceMap.contains("/Empty.ceylon\t262\t"));

        try (var loader = RuntimeTestInputs.loader(classes)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var splitOwner = app.objects().stream().filter(o -> o.type().binding().equals("$splitSequence")).findFirst().orElseThrow();
            var split = sourceMethod(program, app, fixture, " split(");
            var exact = sourceMethod(program, app, fixture, " splitExact(");
            var xs = sourceMethod(program, app, fixture, " input(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " emptyInput(").invoke(null);
            var splitEmpty = sourceMethod(program, app, fixture, " splitEmpty(");
            var atMid = split.invoke(null, xs, 2L);
            var position = atMid.getClass().getDeclaredMethod(app.fixedTuple().index(), long.class);
            position.setAccessible(true);
            var backing = app.objects().stream().filter(o -> o.type().binding().equals("$arraySequence")).findFirst().orElseThrow()
                    .state().getFirst().field();
            for (var method : List.of(split, exact)) {
                for (long bound : new long[]{-5L, 0L}) {
                    var pair = method.invoke(null, xs, bound);
                    assertSame(empty, position.invoke(pair, 0L));
                    assertSame(xs, position.invoke(pair, 1L));
                }
                for (long bound : new long[]{4L, 12L, Long.MAX_VALUE}) {
                    var pair = method.invoke(null, xs, bound);
                    assertSame(xs, position.invoke(pair, 0L));
                    assertSame(empty, position.invoke(pair, 1L));
                }
                var min = method.invoke(null, xs, Long.MIN_VALUE);
                assertSame(xs, position.invoke(min, 0L));
                assertSame(xs, position.invoke(min, 1L));
                var second = method.invoke(null, xs, 2L);
                assertNotSame(atMid, second);
                for (long slot : new long[]{0L, 1L}) {
                    var half = position.invoke(atMid, slot);
                    assertEquals(xs.getClass(), half.getClass());
                    assertNotSame(fieldValue(xs, backing), fieldValue(half, backing));
                    assertNotSame(fieldValue(half, backing), fieldValue(position.invoke(second, slot), backing));
                }
            }
            for (var pair : List.of(split.invoke(null, empty, Long.MIN_VALUE), splitEmpty.invoke(null, Long.MAX_VALUE))) {
                assertSame(empty, position.invoke(pair, 0L));
                assertSame(empty, position.invoke(pair, 1L));
            }

            var trace = new ArrayList<Long>();
            var failure = new IllegalStateException("prefix failed");
            var failPrefix = new java.util.concurrent.atomic.AtomicBoolean();
            var splitInterface = privateClass(program, splitOwner.type());
            var lookup = MethodHandles.privateLookupIn(splitInterface, MethodHandles.lookup());
            var splitSlot = splitOwner.members().getFirst().binding();
            var proxy = Proxy.newProxyInstance(loader, new Class<?>[]{splitInterface},
                    (receiver, method, args) -> {
                        if (method.getName().equals(splitSlot))
                            return lookup.unreflectSpecial(method, splitInterface).bindTo(receiver).invokeWithArguments(args);
                        trace.add((Long) args[0]);
                        if (failPrefix.get() && trace.size() == 1) throw failure;
                        return empty;
                    });
            var computed = split.invoke(null, proxy, 2L);
            assertEquals(List.of(1L, 2L), trace);
            assertSame(empty, position.invoke(computed, 0L));
            assertSame(empty, position.invoke(computed, 1L));
            trace.clear();
            failPrefix.set(true);
            var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> split.invoke(null, proxy, 2L));
            assertSame(failure, thrown.getCause());
            assertEquals(List.of(1L), trace);
        }
    }

    @Test void ordinarySequenceSplitRejectsUnsupportedReceiversAndMethodValues() throws Exception {
        RejectionBatch.reject(temp.resolve("split-boundaries"), List.of(
                "void unused(List<Integer> items) { items.slice(0); }",
                "void unused(Integer[] items) { value retained = items.slice; }",
                "void unused() { [\"a\",\"b\"].slice(0); }",
                "void unused() { [\"a\",*{1,2}.sequence()].slice(1); }",
                "void unused(Integer[] items) { items.reversed.slice(0); }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
    }

    @Test void sequencePairsPreservePositionsAndOwnersThroughHelpers() throws Exception {
        String fixture = """
                Integer[][2] boxes(Integer[] left, Integer[] right) => [left,right];
                [Integer[],Integer[]] relay([Integer[],Integer[]] pair) => pair;
                Integer[] head(Integer[][02] pair) => pair.first;
                Integer[] atZero([Integer[],Integer[]] pair) => pair[0];
                Integer[] tail(Integer[][0_002] pair) => pair[1];
                [Integer+] ordinary() => {1,2}.sequence();
                [Integer+] nested() => ordinary().append({3}.sequence()).append({4}.sequence());
                [] emptyPosition() => [];
                [Integer+] exactHead([Integer+] left) {
                    value pair = [left,[]];
                    [] empty = pair[1];
                    print(empty.size);
                    return pair.first;
                }
                [][2] emptyPair() => [[],[]];
                Integer?[][2] nullablePair([Integer?+] left) => [left,[]];
                [Integer?+] nullableInput() => {null,8}.sequence();
                Integer? nullableAt(Integer?[][2] pair, Integer i) => pair[0][i];
                Integer[] observedPairOperand(Integer[] xs, String label) {
                    print(label);
                    return xs;
                }
                Integer[] checkedPairOperand(Integer[] xs) {
                    if (xs.size > 0) { return xs; }
                    return [];
                }
                Integer[][2] orderedPair(Integer[] first, Integer[] second)
                        => [checkedPairOperand(first), checkedPairOperand(second)];
                void showPairPosition(Integer[] xs) {
                    for (x in xs) { print(x); }
                }
                shared void run() {
                    value pair = relay(boxes(observedPairOperand(nested(),"left"),observedPairOperand([],"right")));
                    showPairPosition(head(pair));
                    print(tail(pair).size);
                    print(atZero(relay(boxes(ordinary(),nested())))[1] else -1);
                    print(tail(relay(boxes([],nested()))).size);
                    print(exactHead(ordinary()).size);
                    value empty = emptyPair();
                    print(empty.first.size);
                    print(empty[1].size);
                    value nullable = nullablePair(nullableInput());
                    print(nullableAt(nullable,0) else -1);
                    print(nullableAt(nullable,1) else -1);
                }
                """;
        var source = new SourceUnit("test.ceylon", "", fixture);
        var output = temp.resolve("sequence-pairs");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(source), RuntimeTestInputs.options(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                left
                right
                1
                2
                3
                4
                0
                2
                4
                0
                2
                0
                0
                -1
                8
                """, run.output());
        try (var loader = RuntimeTestInputs.loader(classes)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var boxes = sourceMethod(program, app, fixture, " boxes(");
            var relay = sourceMethod(program, app, fixture, " relay(");
            var head = sourceMethod(program, app, fixture, " head(");
            var atZero = sourceMethod(program, app, fixture, " atZero(");
            var tail = sourceMethod(program, app, fixture, " tail(");
            var ordinary = sourceMethod(program, app, fixture, " ordinary(").invoke(null);
            var nested = sourceMethod(program, app, fixture, " nested(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " emptyPosition(").invoke(null);
            for (var operands : List.of(List.of(ordinary, nested), List.of(nested, empty), List.of(empty, ordinary))) {
                var pair = boxes.invoke(null, operands.getFirst(), operands.getLast());
                assertSame(pair, relay.invoke(null, pair));
                assertSame(operands.getFirst(), head.invoke(null, pair));
                assertSame(operands.getFirst(), atZero.invoke(null, pair));
                assertSame(operands.getLast(), tail.invoke(null, pair));
            }
            var nullableInput = sourceMethod(program, app, fixture, " nullableInput(").invoke(null);
            var nullablePair = sourceMethod(program, app, fixture, " nullablePair(").invoke(null, nullableInput);
            assertSame(nullableInput, head.invoke(null, nullablePair));
            assertSame(empty, tail.invoke(null, nullablePair));

            var sequence = boxes.getParameterTypes()[0];
            var inaccessible = Proxy.newProxyInstance(loader, new Class<?>[]{sequence},
                    (proxy, method, args) -> { throw new AssertionError(method); });
            var pair = boxes.invoke(null, inaccessible, inaccessible);
            assertSame(inaccessible, head.invoke(null, pair));
            assertSame(inaccessible, tail.invoke(null, pair));

            var trace = new ArrayList<String>();
            var size = sequenceSizeSlot(sequence);
            var left = spanOperand(loader, sequence, size, "left", trace, null);
            var right = spanOperand(loader, sequence, size, "right", trace, null);
            var ordered = sourceMethod(program, app, fixture, " orderedPair(");
            assertSame(right, tail.invoke(null, ordered.invoke(null, left, right)));
            assertEquals(List.of("left", "right"), trace);
            trace.clear();
            var failure = new IllegalStateException("first expression");
            var failing = spanOperand(loader, sequence, size, "failing", trace, failure);
            var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> ordered.invoke(null, failing, right));
            assertSame(failure, thrown.getCause());
            assertEquals(List.of("failing"), trace);
        }
    }

    @Test void sequencePairsRejectUnprovedUsesAndJoinedPositionEscapes() throws Exception {
        RejectionBatch.reject(temp.resolve("pair-uses"), List.of(
                "void unused(Integer[][2] pair, Integer i) { value picked = pair[i]; }",
                "void unused(Integer[02] scalars) { print(scalars.first); }",
                "void unused(Integer[][2] pair) { for (xs in pair) { print(xs.size); } }",
                "void unused(Integer[] xs) { variable Integer[][2] pair = [xs,[]]; print(pair.first.size); }",
                "void unused(Integer[] xs) { value pair = [xs,[]]; value copy = [xs,*pair]; print(copy); }",
                "void unused(Integer[] left, Integer?[] right) { value pair = [left,right]; print(pair[0].size); }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().toLowerCase(Locale.ROOT).contains("tuple"));
        RejectionBatch.reject(temp.resolve("pair-join-escape"), List.of(
                """
                Integer[][2] boxes(Integer[] left, Integer[] right) => [left,right];
                Integer[] second(Integer[][2] pair) => pair[1];
                Integer[] relay(Integer[] xs) => xs;
                void unused([Integer+] left, Integer[] right) {
                    variable Integer[] escaped = relay(second(boxes([],left.append(right))));
                    print(escaped.size);
                }
                """,
                """
                Integer[][2] boxes(Integer[] left, Integer[] right) => [left,right];
                Integer[] head(Integer[][2] pair) => pair.first;
                void unused([Integer+] left, Integer[] right) {
                    variable Integer[] escaped = head(boxes(left.append(right),[]));
                    print(escaped.size);
                }
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("joined sequence requires"));
    }

    @Test void joinedSequenceProofRejectsUnknownOwnersAndOperations() throws Exception {
        RejectionBatch.reject(temp.resolve("join-uses"), List.of(
                """
                [Integer+] wider([Integer+] x, Integer[] y) => x.prepend(y);
                [Integer+] unused(Integer[] y) => wider([1,2], y);
                """,
                """
                [Integer+] made(Integer[] y) => {1,2}.sequence().append(y);
                Integer[](Integer) retain(Integer[] values) => values.spanFrom;
                Integer[](Integer) unused(Integer[] y) => retain(made(y));
                """,
                "void unused(Integer[] y) { [1,2].prepend(y); }",
                """
                [Integer+] wider([Integer+] x, Integer[] y) => x.prepend(y);
                [Integer+] unused([Integer+] x) => wider(x, [1,2]);
                """,
                "Integer[] unused([Integer+] x, Integer[] y) => x.append(y)[1..2][0...];",
                "Integer[](Integer) unused([Integer+] x, Integer[] y) => x.append(y).spanTo;",
                "Integer[](Integer,Integer) unused([Integer+] x, Integer[] y) => x.append(y).span;",
                "Array<Integer> unused([Integer+] x, Integer[] y) => Array(x.append(y)[1..2]);",
                "Array<Integer> unused([Integer+] x, Integer[] y) => Array(x.append(y)[3..0].reversed);",
                """
                Integer[] cut(Integer[] xs) => xs.span(3,0);
                Integer[] reverse(Integer[] xs) => xs.reversed;
                Array<Integer> copy(Integer[] xs) => Array(xs);
                Array<Integer> unused([Integer+] x, Integer[] y) {
                    value result = cut(x.append(y));
                    copy(result.sublist(0,1));
                    return copy(reverse(result));
                }
                """,
                "Integer[] unused([Integer+] x, Integer[] y) => x.append(y)[1..2].append(y);",
                "Integer[](Integer,Integer) unused([Integer+] x, Integer[] y) => x.prepend(y).measure;",
                "Array<Integer> unused([Integer+] x, Integer[] y) => Array(x.append(y)[3:9223372036854775807].reversed);",
                """
                void unused([Integer+] x, Integer[] y) {
                    variable Integer[] saved = x.append(y)[...1];
                    print(saved.size);
                }
                """,
                "void unused([Integer+] x, Integer[] y) { value retained = x.append(y).slice; }",
                "Integer[] unused([Integer+] x, Integer[] y) => x.append(y).reversed[0..1];",
                "Integer[](Integer,Integer) unused([Integer+] x, Integer[] y) => x.append(y).sublist;",
                "Array<Integer> unused([Integer+] x, Integer[] y) => Array(x.append(y).reversed.reversed);",
                """
                Integer[] reverse(Integer[] items) => items.reversed;
                Array<Integer> copy(Integer[] items) => Array(items);
                Array<Integer> unused([Integer+] x, Integer[] y) {
                    value joined = x.append(y);
                    value view = reverse(joined);
                    copy(view);
                    return copy(reverse(view));
                }
                """,
                """
                void unused([Integer+] x, Integer[] y) {
                    variable Integer[] saved = x.append(y).sublist(0,1);
                    print(saved.size);
                }
                """,
                "Integer[](Integer[]) unused([Integer+] x) => x.append<Integer>;",
                "[Integer?+] unused([Integer+] x, Integer?[] y) => x.append(y);"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                && (d.message().contains("joined sequence requires") || d.message().contains("fixed Tuple requires")
                    || d.message().contains("matching Integer") || d.message().contains("admitted receiver")));
    }

    @Test void nativeArrayHelpersUseHistoricalSlicesSortAndCopy() throws Exception {
        var result = objects.helper.compile("""
            Array<Integer> suffix(Array<Integer> xs) => xs[1...];
            Array<Integer> span(Array<Integer> xs) => xs[0..1];
            Array<Integer> measure(Array<Integer> xs) => xs[0:1];
            Array<Integer> namedTo(Array<Integer> xs) => xs.spanTo(1);
            Integer bound(Integer n) { print(n); return n; }
            Array<Integer> namedSpan(Array<Integer> xs) => xs.span { to=bound(1); from=bound(0); };
            Array<Integer> namedMeasure(Array<Integer> xs) => xs.measure(0,1);
            Integer[] sorted(Array<Integer> xs) => xs.sort((Integer x,Integer y)=>x<=>y);
            void change(Array<Integer> xs) { xs.sortInPlace((Integer x,Integer y)=>x<=>y); }
            Array<Integer?> widened({Integer*} input) => Array<Integer?>(input);
            Array<Integer> copy(Array<Integer> input) => Array(input);
            {Integer*} exposed(Array<Integer> input) => input;
            {Integer*} firstOnly(Array<Integer> input) => input.take(1);
            Integer? lookup(Array<Integer> input) => input[0];
            shared void run() {
                value source = Array({3,1,2});
                print(suffix(source)[0] else -1);
                print(span(source)[1] else -1);
                print(measure(source)[1] else -1);
                print(namedTo(source)[1] else -1);
                print(namedSpan(source)[1] else -1);
                print(namedMeasure(source)[1] else -1);
                print(sorted(source)[0] else -1);
                print(source[0] else -1);
                value old = copy(source);
                change(source);
                print(source[0] else -1);
                print(old[0] else -1);
                value optional = widened({42});
                print(optional[0] else -1);
                print(optional[1] else -1);
                for (item in exposed(old)) { print(item); }
                for (item in firstOnly(old)) { print(item); }
                print(lookup(old) else -1);
            }
            """);
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-Xverify:all", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("1\n1\n-1\n1\n1\n0\n1\n-1\n1\n3\n1\n3\n42\n-1\n3\n1\n2\n3\n3\n", run.output());

        var calls = RuntimeTestInputs.compiledCalls(classes).stream().map(call ->
                call.owner().asInternalName() + "." + call.name().stringValue() + call.type().stringValue()).toList();
        var array = "ceylon/language/Array";
        var integer = "Lceylon/language/Integer;";
        var callable = "Lceylon/language/Callable;";
        var arrayReturn = "L" + array + ";";
        for (String member : List.of(
                array + ".spanFrom(" + integer + ")" + arrayReturn,
                array + ".spanTo(" + integer + ")" + arrayReturn,
                array + ".span(" + integer + integer + ")" + arrayReturn,
                array + ".measure(" + integer + "J)" + arrayReturn,
                array + ".sort(" + callable + ")Lceylon/language/Sequential;",
                array + ".sortInPlace(" + callable + ")V",
                array + ".<init>(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Lceylon/language/Iterable;)V",
                array + ".getFromFirst(J)Ljava/lang/Object;",
                "ceylon/language/Iterable.take(J)Lceylon/language/Iterable;")) {
            assertTrue(calls.contains(member), member);
        }
        try (var loader = RuntimeTestInputs.loader(classes)) {
            RuntimeTestInputs.assertLanguageOrigin(loader.loadClass("ceylon.language.Array"));
        }
    }

    @Test void sliceRejectionsAreLocatedAndPublishNoApplication() throws Exception {
        RejectionBatch.reject(temp.resolve("unsupported-slices"), List.of(
                "void unused(Array<Integer> xs) { value slice = xs.spanFrom; }",
                "void unused(Array<Integer> xs) { value slice = xs.span; }",
                "void unused(Array<Integer> xs) { value slice = xs.measure; }",
                "void unused(List<Integer> xs) { for (n in xs.spanTo(1)) { print(n); } }",
                "void unused(List<Integer> xs) { value slice = xs.spanFrom; for (n in slice(1)) { print(n); } }",
                "void unused(List<Integer> xs) { for (n in xs.span(0,1)) { print(n); } }",
                "void unused(List<Integer> xs) { value slice = xs.span; for (n in slice(0,1)) { print(n); } }",
                "void unused(List<Integer> xs) { for (n in xs[0:1]) { print(n); } }",
                "void unused(List<Integer> xs) { for (n in xs.measure(0,1)) { print(n); } }",
                "void unused(List<Integer> xs) { value slice = xs.measure; for (n in slice(0,1)) { print(n); } }",
                "String unused(String xs) => xs[0..1];",
                "String unused(String xs) => xs[...1];",
                "String unused(String xs) => xs[0:1];",
                "String unused(String xs) => xs.measure(0,1);",
                "void unused(String xs) { value slice = xs.measure; }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("wrong-slice-bounds"), List.of(
                "Integer[] unused(Integer[] xs) => xs[false...];",
                "Integer[] unused(Integer[] xs) => xs[...\"end\"];",
                "Integer[] unused(Integer[] xs) => xs[false..1];",
                "Integer[] unused(Integer[] xs) => xs[0..\"end\"];",
                "Integer[] unused(Integer[] xs) => xs[false:1];",
                "Integer[] unused(Integer[] xs) => xs.spanFrom(false);",
                "Integer[] unused(Integer[] xs) => xs.span(0,\"end\");",
                "Integer[] unused(Integer[] xs) { value slice = xs.spanTo; return slice(false); }",
                "Integer[] unused(Integer[] xs) => xs.measure(0,false);",
                "Integer[] unused(Integer[] xs) { value slice = xs.measure; return slice(false,1); }"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("assignable"));
        RejectionBatch.reject(temp.resolve("wrong-measure-length"), List.of(
                "Integer[] unused(Integer[] xs) => xs[0:\"length\"];"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("length must be an integer"));
        RejectionBatch.reject(temp.resolve("assigned-measure"), List.of(
                "void unused(Integer[] xs) { xs[0:1] = []; }"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("ranged index assignment"));
        RejectionBatch.reject(temp.resolve("overflowing-slice-bounds"), List.of(
                "Integer[] unused(Integer[] xs) => xs[9223372036854775808...];",
                "Integer[] unused(Integer[] xs) => xs[0..9223372036854775808];",
                "Integer[] unused(Integer[] xs) => xs[...#1_0000_0000_0000_0000];",
                "Integer[] unused(Integer[] xs) => xs[0:9223372036854775808];"
        ), d -> d.origin() == Diagnostic.Origin.CODEGEN && d.message().contains("Integer literal exceeds JVM 64-bit range"));
    }

    @Test void nativeArraySlicesAndCheckedSequenceRefinementsKeepTheirOwners() throws Exception {
        String fixture = """
            Integer?[] items() => {4,null,9}.sequence();
            [] canonical() => [];
            Integer?[] same(Integer?[] input) => input.spanFrom(0);
            Integer?[] fresh(Integer?[] input) => input[2..0];
            Integer?[] below(Integer?[] input) => input.spanTo(-9223372036854775808);
            Integer mark(Integer argument) { print(argument); return argument; }
            Array<Integer?> stored = Array<Integer?>({4,null,9});
            Array<Integer?> receiver() {
                print("receiver");
                return stored;
            }
            shared void run() {
                value adjacent = [99,101];
                print(adjacent[0]);
                value input = items();
                print(same(input).size);
                for (n in fresh(input)) { print(n else -9); }
                print(below(input).empty);
                for (n in input.measure { length=mark(3); from=mark(-1); }) { print(n else -9); }
                for (n in receiver()[...-9223372036854775808]) { print(n else -9); }
                value singleton = {9}.sequence().measure(-1,2);
                for (n in singleton) { print(n); }
            }
            """;
        var output = temp.resolve("array-slices");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all",
                "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                99
                3
                9
                -9
                4
                true
                3
                -1
                4
                -9
                receiver
                4
                9
                """, run.output());
        try (var loader = RuntimeTestInputs.loader(classes)) {
            var program = loader.loadClass(compiled.mainClass());
            var original = sourceMethod(program, ir[0], fixture, " items(").invoke(null);
            var empty = sourceMethod(program, ir[0], fixture, " canonical(").invoke(null);
            assertSame(original, sourceMethod(program, ir[0], fixture, " same(").invoke(null, original));
            assertNotSame(original, sourceMethod(program, ir[0], fixture, " fresh(").invoke(null, original));
            assertSame(empty, sourceMethod(program, ir[0], fixture, " below(").invoke(null, original));
        }
        var map = Files.readString(output.resolve("source-map.tsv"));
        assertTrue(map.contains("/Sequence.ceylon\t68\t"), map);
    }

    @Test void nativeArrayOrderingUsesCheckedCasesAndKeepsTheOriginalCopy() throws Exception {
        var observer = temp.resolve("array-sort-observer");
        objects.helper.javac(observer, "demo.ArraySortFailure", """
                package demo;
                public final class ArraySortFailure {
                    private static final ceylon.language.AssertionError MARKER = new ceylon.language.AssertionError("marker");
                    public static void raise() { throw MARKER; }
                }
                """);
        var fixture = """
            import demo { ArraySortFailure }
            class Label(shared Integer rank, shared String text) {}
            Integer rank(Label? label) {
                if (exists label) { return label.rank; }
                return 0;
            }
            Comparison compare(Label? left, Label? right) => rank(left) <=> rank(right);
            Comparison fail(Label? left, Label? right) {
                print("compare");
                throw AssertionError("marker");
            }
            Array<Label?> receiver(Array<Label?> input) {
                print("receiver");
                return input;
            }
            Comparison(Label?,Label?) comparator() {
                print("comparator");
                return compare;
            }
            Comparison nativeFailure(Integer left, Integer right) {
                if (left != right) { ArraySortFailure.raise(); }
                return equal;
            }
            void verifyFailureIdentity() {
                value values = Array<Integer>({2,1});
                values.sort(nativeFailure);
            }
            shared void run() {
                value a = Label(3,"a");
                value b = Label(1,"b");
                value c = Label(3,"c");
                value stored = Array<Label?>({a,null,b,c});
                value ordered = receiver(stored).sort { comparing = comparator(); };
                for (item in ordered) {
                    if (exists item) { print(item.text); }
                    else { print("null"); }
                }
                try { stored.sort(fail); } catch (AssertionError fault) { print("caught"); }
                for (item in stored) {
                    if (exists item) { print(item.text); }
                    else { print("null"); }
                }
                stored.sortInPlace(compare);
                for (item in stored) {
                    if (exists item) { print(item.text); }
                    else { print("null"); }
                }
                value vacant = Array<Integer>({ for (n in {1}) if (n>9) n });
                print(vacant.sort((Integer x,Integer y) { print("unexpected"); return x<=>y; }).empty);
            }
            """;
        var output = temp.resolve("array-ordering");
        var app = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), output,
                        new org.eclipse.ceylon.fenix.interop.JavaDependencyInputs(List.of(observer))),
                ir -> { app[0] = ir; return new JavaEmitter().emit(ir); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all",
                "-cp", classes + java.io.File.pathSeparator + observer, compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("receiver\ncomparator\nnull\nb\na\nc\ncompare\ncaught\na\nnull\nb\nc\nnull\nb\na\nc\ntrue\n",
                run.output());
        try (var loader = RuntimeTestInputs.loader(classes, observer)) {
            var program = loader.loadClass(compiled.mainClass());
            var marker = loader.loadClass("demo.ArraySortFailure").getDeclaredField("MARKER");
            marker.setAccessible(true);
            var verify = sourceMethod(program, app[0], fixture, " verifyFailureIdentity()");
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> verify.invoke(null));
            assertSame(marker.get(null), failure.getCause());
            RuntimeTestInputs.assertLanguageOrigin(failure.getCause().getClass());
        }
    }

    @Test void bracketMeasureDemandsLastIndexAndSizeWithoutDirectCalls() throws Exception {
        var source = new SourceUnit("measure.ceylon", "", """
            shared void run() {
                Integer[] xs = {4,7,9}.sequence();
                for (n in xs[-1:3]) { print(n); }
            }
            """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("measure")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("4\n7\n", run.output());
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(map.contains("/Sequence.ceylon\t68\t"), map);
    }

    @Test void positionQueriesDemandTheirOriginalDelegates() throws Exception {
        record Query(String expression, String output, int listExpression) {}
        for (var query : List.of(new Query("xs.defines(1)", "true\n", 126),
                new Query("xs.getFromLast(0) else -1", "9\n", 100))) {
            var source = new SourceUnit("position.ceylon", "", """
                shared void run() {
                    Integer?[] xs = {4,null,9}.sequence();
                    print(%s);
                }
                """.formatted(query.expression()));
            var result = CeylonJvmCompiler.compile(List.of(source),
                    RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("position-" + query.listExpression())));
            var classes = objects.helper.classes(result);
            var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
            assertEquals(0, run.exit(), run.output());
            assertEquals(query.output(), run.output());
            var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
            assertTrue(map.contains("/List.ceylon\t" + query.listExpression() + "\t"), map);
            assertTrue(map.contains("/ArraySequence.ceylon\t35\t"), map);
            assertTrue(map.contains("position.ceylon\t"), map);
            assertFalse(Files.exists(classes.resolve("ceylon/language/Array.class")));
        }
    }

    @Test void positionQueriesRetainBoundReceiversAndKeepEmptyDemandLocal() throws Exception {
        objects.execute("""
                class UnusedCursor() satisfies Iterator<Integer?> {
                    shared actual Integer?|Finished next() { print("unused pull"); return finished; }
                }
                class Source() satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() { print("unused open"); return UnusedCursor(); }
                    shared actual [Integer?+]|[] sequence() { print("override"); return {4,null,9}.sequence(); }
                }
                class LocalQuery() {
                    shared Boolean defines(Integer index) => index == 9;
                    shared Integer getFromLast(Integer index) => 70 + index;
                }
                Integer?[] make() {
                    print("receiver");
                    {Integer?*} source = Source();
                    return source.sequence();
                }
                Integer at(String label, Integer index) { print(label); return index; }
                shared void run() {
                    value tag = [1,"mixed Tuple"];
                    print(tag[1]);
                    value backwards = make().getFromLast;
                    value contains = make().defines;
                    print(contains(at("null position", 1)));
                    print(backwards(at("null read", 1)) else -1);
                    print(contains(at("absent position", 8)));
                    print(backwards(at("last", 0)) else -1);
                    print(backwards(-1) else -2);
                    print(backwards(-9223372036854775808) else -3);
                    print(contains(9223372036854775807));
                    print(LocalQuery().defines(9));
                    print(LocalQuery().getFromLast(2));
                }
                """, "mixed Tuple\nreceiver\noverride\nreceiver\noverride\nnull position\ntrue\nnull read\n-1\n"
                        + "absent position\nfalse\nlast\n9\n-2\n-3\nfalse\ntrue\n72\n");

        var narrow = objects.execute("""
                shared void run() {
                    Integer?[] values = {4, null, 9}.sequence();
                    [] absent = [];
                    print(values.size);
                    print(absent.getFromLast(0) else -1);
                    value lookup = absent.get;
                    print(lookup(0) else -2);
                }
                """, "3\n-1\n-2\n");
        var narrowMap = Files.readString(objects.helper.classes(narrow).getParent().resolve("source-map.tsv"));
        assertTrue(narrowMap.contains("/Empty.ceylon\t29\t"), narrowMap);
        assertTrue(narrowMap.contains("/Empty.ceylon\t32\t"), narrowMap);
        assertTrue(narrowMap.contains("/List.ceylon\t82\t"), narrowMap);
        assertFalse(narrowMap.contains("/List.ceylon\t100\t"), narrowMap);
        assertFalse(narrowMap.contains("/Array.ceylon\t95\t"), narrowMap);

        var known = objects.execute("""
                shared void run() {
                    [Integer?+] values = {4, null, 9}.sequence();
                    print(values.defines(1));
                    print(values.getFromLast(0) else -1);
                    print(values.lastIndex);
                    [] absent = [];
                    print(absent.get(0) else -2);
                    print(values.get(0) else -3);
                }
                """, "true\n9\n2\n-2\n4\n");
        var knownMap = Files.readString(objects.helper.classes(known).getParent().resolve("source-map.tsv"));
        assertTrue(knownMap.contains("/Sequence.ceylon\t68\t"), knownMap);
        assertFalse(knownMap.contains("/Empty.ceylon\t29\t"), knownMap);
        assertFalse(knownMap.contains("/Empty.ceylon\t38\t"), knownMap);

        objects.execute("""
                Integer? reverse([Integer?+] values) => values.getFromLast(0);
                shared void run() {
                    value pair = [7, 8];
                    print(pair[1]);
                    Integer?[] maybe = {4, null, 9}.sequence();
                    if (nonempty maybe) {
                        print(reverse(maybe) else -2);
                        print(maybe.lastIndex);
                    }
                    [] absent = [];
                    print(absent.getFromLast(0) else -3);
                    print(absent.lastIndex else -4);
                }
                """, "8\n9\n2\n-3\n-4\n");
    }

    @Test void unsupportedPositionQueriesAndChainedComparisonsPublishNoApplication() throws Exception {
        RejectionBatch.reject(temp.resolve("position-receivers"), List.of(
                "Boolean unused(List<Integer> xs) => xs.defines(0);",
                "Integer? unused(List<Integer> xs) => xs.getFromLast(0);",
                "void unused(List<Integer> xs) { value back = xs.getFromLast; print(back(0) else -1); }",
                "Boolean unused(Correspondence<Integer,Integer> xs) => xs.defines(0);",
                "void unused(Correspondence<Integer,Integer> xs) { value defined = xs.defines; print(defined(0)); }",
                "Integer? unused(List<Integer> xs) => xs.lastIndex;",
                "List<Integer> unused(List<Integer> xs) => xs.initial(1);",
                "List<Integer>(Integer) unused(List<Integer> xs) => xs.terminal;",
                "Integer? unused(List<Integer> xs) => xs.firstIndexWhere((Integer n)=>true);",
                "Integer?(Boolean(Integer)) unused(List<Integer> xs) => xs.lastIndexWhere;",
                "{Integer*} unused(List<Integer> xs) => xs.indexesWhere((Integer n)=>true);",
                "List<Integer> unused(List<Integer> xs) => xs.trimLeading((Integer n)=>true);",
                "List<Integer>(Boolean(Integer)) unused(List<Integer> xs) => xs.trimTrailing;",
                "List<Integer> unused(List<Integer> xs) => xs.trim((Integer n)=>true);",
                "Integer[] unused(List<Integer> xs) => xs.sort((Integer x,Integer y)=>x<=>y);",
                "Integer[] unused({Integer*} xs) => xs.sort((Integer x,Integer y)=>x<=>y);",
                "Integer[](Comparison(Integer,Integer)) unused(Array<Integer> xs) => xs.sort;",
                "void unused(Array<Integer> xs) { value sort = xs.sortInPlace; sort((Integer x,Integer y)=>x<=>y); }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED);
        var positive = objects.helper.compile("""
            Integer readBound(Integer end) {
                for (index in 0..end) { print(index); }
                return end;
            }
            {Integer*} indexes(Integer size) => {for (index in 0:size) index};
            class Source() satisfies {Integer*} {
                shared actual Iterator<Integer> iterator() => {1}.iterator();
                shared actual {Integer*} skip(Integer count) {
                    print(count);
                    return this;
                }
            }
            {Integer*} first(Source xs) => xs.take(1);
            shared void run() {
                for (item in first(Source())) { print(item); }
                for (item in Source().skip(5)) { print(item); }
                for (item in indexes(2)) { print(item); }
                print(readBound(2));
            }
            """);
        var classes = objects.helper.classes(positive);
        var execution = objects.helper.runJava("-Xverify:all", "-cp", classes.toString(), positive.mainClass());
        assertEquals(0, execution.exit(), execution.output());
        assertEquals("1\n5\n1\n0\n1\n0\n1\n2\n2\n", execution.output());

        RejectionBatch.reject(temp.resolve("bound-array-skip"), List.of(
                "{Integer*}(Integer) unused(Array<Integer> xs) => xs.skip;"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("Array supports empty, size and iterator()"));
        RejectionBatch.reject(temp.resolve("unowned-eager-range-else"), List.of(
                "void unused() { for (index in 0..1) { print(index); } else { print(-1); } }"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("loop-else"));
        RejectionBatch.reject(temp.resolve("chained-domains"), List.of(
                "Boolean unused(Float middle) => 0.0 <= middle < 1.0;",
                "Boolean unused(String middle) => \"a\" <= middle < \"z\";"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("three exact Integer operands"));
        RejectionBatch.reject(temp.resolve("position-operand-types"), List.of(
                "Boolean unused(Integer[] xs) => xs.defines(false);",
                "Integer? unused(Integer[] xs) => xs.getFromLast(\"key\");",
                "Integer? unused(Integer[] xs) { value back = xs.getFromLast; return back(false); }",
                "Integer unused(Integer[] xs) => xs.lastIndex;",
                "Integer[] unused(Integer[] xs) => xs.initial(false);",
                "Integer[] unused(Integer[] xs) { value terminal = xs.terminal; return terminal(false); }",
                "Integer? unused(Integer?[] xs) => xs.firstIndexWhere((String text)=>true);",
                "Integer? unused(Integer?[] xs) { value last=xs.lastIndexWhere; return last((String text)=>true); }",
                "{Integer*} unused(Integer?[] xs) => xs.indexesWhere((String text)=>true);",
                "Integer?[] unused(Integer?[] xs) => xs.trimLeading((String text)=>true);",
                "Integer?[] unused(Integer?[] xs) => xs.trim((String text)=>true);",
                "Integer?[] unused(Integer?[] xs) => xs.sort((String x,String y)=>equal);"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("assignable"));
        RejectionBatch.reject(temp.resolve("chained-operand-types"), List.of(
                "Boolean unused(Boolean condition) => 0 <= condition < 1;"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("must be comparable"));
    }

    @Test void unsupportedSubsequenceUsesPublishNoApplication() throws Exception {
        RejectionBatch.reject(temp.resolve("subsequence-escapes"), List.of(
                """
                Integer[] relay(Integer[] xs) => xs;
                Integer[] cut(Integer[] xs) => xs.rest;
                Integer invalid(Integer[] xs) => relay(cut(xs)).count((Integer n) => n>0);
                """,
                "Integer(Boolean(Integer)) invalid(Integer[] xs) => xs.rest.count;",
                "Integer invalid(Integer[] xs) => xs.sublist(1,2).count((Integer n) => n>0);",
                "Integer invalid(Integer[] xs) => xs.rest.sublistFrom(0).count((Integer n) => n>0);",
                "Integer[](Integer) invalid(Integer[] xs) => xs.sublistTo;",
                """
                Integer[](Integer,Integer) retainCut(Integer[] xs) => xs.sublist;
                Integer invalid(Integer[] xs) => (retainCut(xs))(0,1).count((Integer n) => n>0);
                """,
                """
                Integer[] keep(Integer[] xs) => xs;
                Integer(Boolean(Integer)) invalid(Integer[] xs) => keep(xs.sublistTo(1)).count;
                """,
                """
                Integer invalid(Integer[] xs) {
                    value tail = xs.rest;
                    if (nonempty tail) { return tail.count((Integer n) => n>0); }
                    return 0;
                }
                """,
                """
                Integer invalid(Integer[] xs) {
                    value tail = xs.rest;
                    if (!is [Integer+] tail) { return 0; }
                    else { return tail.count((Integer n) => n>0); }
                }
                """,
                """
                Integer() invalid(Integer[] xs) {
                    value tail = xs.rest;
                    return () => tail.size;
                }
                """,
                """
                Integer apply(Integer(Integer[]) callback, Integer[] xs) => callback(xs);
                Integer invalid(Integer[] xs) => apply((Integer[] arg) => arg.size, xs.rest);
                """,
                "class Escape(Integer[] xs) { shared Integer[] stored = xs.rest; }",
                "Object invalid(Integer[] xs) => xs.rest;",
                "{Integer*} invalid(Integer[] xs) => xs.rest;",
                """
                Integer[] cut(Integer[] xs) => xs.rest;
                Integer[](Integer[]) invalid() => cut;
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("A sequence view"));
    }

    @Test void unsupportedReverseUsesPublishNoApplication() throws Exception {
        RejectionBatch.reject(temp.resolve("reverse-escapes"), List.of(
                "Integer bad(Integer[] xs) => xs.reversed.reversed.count((Integer n) => n>0);",
                "Array<String> bad(String[] xs) => Array(xs.reversed);",
                "Array<Integer> bad(Integer[] xs) => Array(xs.rest);",
                "Integer bad(Integer[] xs) => xs.reversed.sequence().count((Integer n) => n>0);",
                "Integer[](Integer, Integer) bad(Integer[] xs) => xs.reversed.sublist;",
                "Integer bad(Integer[] xs) => xs.reversed.rest.count((Integer n) => n>0);",
                "Integer bad(Integer[] xs) => xs.reversed.sublistFrom(0).count((Integer n) => n>0);",
                "{Integer*} bad(Integer[] xs) => xs.reversed;",
                """
                Integer bad({Integer*} xs) => xs.sequence().count((Integer n) => n>0);
                Integer[] allowSort(Integer[] xs) => xs.sort((Integer a, Integer b) => a <=> b);
                Integer invalid(Integer[] xs) => bad(xs.reversed);
                """,
                """
                Integer[] relay(Integer[] xs) => xs;
                Integer bad(Integer[] xs) {
                    value cut = relay(xs.reversed).sublist(0,1);
                    if (!is [Integer+] cut) { return 0; }
                    else { return cut.count((Integer n) => n>0); }
                }
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("A sequence view"));
    }

    @Test void checkedViewTrimComposesWithNativeListProjection() throws Exception {
        var fixture = """
                String render(Integer item) => item.string;
                Boolean zero(Integer item) => item == 0;
                shared void run() {
                    value reversed = {0,2,7,0}.sequence().reversed;
                    for (n in reversed.trim(zero)) { print(n); }
                    value items = Array({8,9});
                    for (text in items.collect(render)) { print(text); }
                }
                """;
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("trim-list.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("trim-list")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all", "-cp",
                classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("7\n2\n8\n9\n", run.output());
        var sources = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(sources.contains("Sequential.ceylon\t103\t"));
        assertTrue(sources.contains("List.ceylon\t465\t"));
        assertTrue(sources.contains("List.ceylon\t640\t"));
    }

    @Test void checkedSubsequenceRetainsNullableReadsAndReplay() throws Exception {
        var fixture = """
                void show(Integer?[] values) { for (item in values) { print(item else -1); } }
                shared void run() {
                    value source = {null,6,null,8}.sequence();
                    value view = source.sublist(1,2);
                    show(view);
                    show(view);
                    value taken = source.take(3).sequence();
                    value skipped = source.skip(2).sequence();
                    print(taken.first else -2);
                    print(skipped.first else -3);
                    show(taken);
                    show(skipped);
                    print(source.take(-9223372036854775808).empty);
                    print(source.skip(9223372036854775807).empty);
                }
                """;
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("checked-subsequence.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("checked-subsequence")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all", "-cp",
                classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("6\n-1\n6\n-1\n-2\n-3\n-1\n6\n-1\n-1\n8\ntrue\ntrue\n", run.output());
        var sources = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(sources.contains("Sequence.ceylon\t104\t"));
        assertTrue(sources.contains("Sequence.ceylon\t370\t"));
        assertTrue(sources.contains("Iterable.ceylon\t1026\t"));
        assertTrue(sources.contains("Iterable.ceylon\t1058\t"));
        assertTrue(sources.contains("checked-subsequence.ceylon\t"), sources);
    }

    @Test void checkedReverseRetainsItsSequenceAndRoutesDirectAndBoundSpans() throws Exception {
        var fixture = """
                Integer?[](Integer,Integer) spanOf(Integer?[] source) => source.span;
                void show(Integer?[] source) { for (item in source) { print(item else -1); } }
                Integer mark(Integer position) { print(position); return position; }
                shared void run() {
                    value left = {9,null,7,5}.sequence();
                    value right = {6,null,2}.sequence();
                    value reversed = left.reversed;
                    value adjacent = right.reversed;
                    print(reversed.first else -2);
                    print(adjacent.last else -2);
                    show(reversed);
                    show(adjacent);
                    show(reversed.reversed);
                    show(spanOf(reversed)(1,2));
                    show(reversed.span { to=mark(2); from=mark(1); });
                    print(reversed[-9223372036854775807-1 .. 9223372036854775807].empty);
                }
                """;
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("checked-reverse.ceylon", "", fixture)),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("checked-reverse")));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.runJava("-Xverify:all", "-cp",
                classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("5\n6\n5\n7\n-1\n9\n2\n-1\n6\n9\n-1\n7\n5\n7\n-1\n2\n1\n7\n-1\ntrue\n", run.output());
        var sources = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(sources.contains("Sequence.ceylon\t122\t"));
        assertTrue(sources.contains("Sequence.ceylon\t296\t"));
        assertTrue(sources.contains("checked-reverse.ceylon\t"), sources);
        assertFalse(Files.exists(classes.resolve("ceylon/language/Array.class")));
    }

    @Test void reverseSlicesWorkWithoutSubsequenceProducers() throws Exception {
        var source = new SourceUnit("reverse-slices.ceylon", "", """
            Integer[](Integer,Integer) retainSpan(Integer[] xs) => xs.span;
            Boolean zero(Integer n) => n==0;
            void show(Integer[] xs) { print(xs.size); for (n in xs) { print(n); } }
            shared void run() {
                value r = {0,2,5,0}.sequence().reversed;
                show((retainSpan(r))(1,2));
                show(r.trim(zero));
                show(r.initial(2));
                show(r.terminal(2));
                show(r[1:2].sort((Integer a,Integer b)=>a<=>b));
                show(r[-9223372036854775807-1 .. 9223372036854775807]);
            }
            """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("reverse-slices")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("2\n5\n2\n2\n5\n2\n2\n0\n5\n2\n2\n0\n2\n2\n5\n0\n", run.output());
    }

    @Test void originalViewSortPreservesStableTiesAndOwnerAfterFailure() throws Exception {
        var fixture = """
            class Item(shared Integer key, shared String name) {}
            Comparison compare(Item a, Item b) => a.key <=> b.key;
            Comparison fail(Item a, Item b) {
                if (a.name=="a" || b.name=="a") {
                    value zero = a.key - a.key;
                    return a.key / zero <=> b.key;
                }
                return compare(a,b);
            }
            [Item+] makeOwner() => {Item(2, "a"), Item(1, "b"), Item(2, "c"), Item(0, "d")}.sequence();
            [Item+] makeView([Item+] xs) => xs.reversed;
            [Item+] sorted([Item+] xs) => xs.sort(compare);
            [Item+] failing([Item+] xs) => xs.sort(fail);
            Item? itemAt([Item+] xs, Integer i) => xs[i];
            [Integer+] receiver() {
                print("receiver");
                return {3, 1, 2}.sequence().reversed;
            }
            Comparison(Integer?, Integer?) factory() {
                print("factory");
                return (Integer? a, Integer? b) {
                    print("compare");
                    return (a else -1) <=> (b else -1);
                };
            }
            Integer?[] redirected({Integer?*} xs, Comparison(Integer?,Integer?) compare) => xs.sequence().sort(compare);
            Integer? readRedirected(Integer?[] xs) => xs[0];
            [Integer+] requiredOwner() => {3,2}.sequence();
            Integer[] requiredTail([Integer+] xs) => xs.rest;
            void show(Integer?[] xs) {
                for (n in xs) { if (exists n) { print(n); } else { print("null"); } }
            }
            shared void run() {
                assert (requiredTail(requiredOwner()).size == 1);
                value physical = makeOwner();
                value view = makeView(physical);
                for (item in sorted(view)) { print(item.name); }
                value direct = receiver().sort(factory());
                print("direct result");
                for (n in direct) { print(n); }
                value retained = receiver().sort;
                print("bound");
                value again = retained(factory());
                print("retained result");
                for (n in again) { print(n); }
                value nullable = {4,null,3}.sequence().reversed;
                show(redirected(nullable, (Integer? a, Integer? b) => (a else -1) <=> (b else -1)));
                show(nullable);
            }
            """;
        var source = new SourceUnit("test.ceylon", "", fixture);
        var ir = new ScalarIr.Application[1];
        var out = temp.resolve("view-sort");
        var result = CeylonJvmCompiler.compile(List.of(source), RuntimeTestInputs.options(new EntryPoint("", "run"), out),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertTrue(run.output().matches(
                "d\nb\nc\na\nreceiver\nfactory\n(compare\n)+direct result\n1\n2\n3\n"
                + "receiver\nbound\nfactory\n(compare\n)+retained result\n1\n2\n3\nnull\n3\n4\n3\nnull\n4\n"),
                run.output());
        var map = Files.readString(out.resolve("source-map.tsv"));
        long site = fixture.lines().takeWhile(line -> !line.contains("value direct = receiver().sort")).count() + 1;
        assertTrue(map.contains("test.ceylon\t" + site + "\t"), map);
        assertTrue(RuntimeTestInputs.compiledCalls(classes).stream().anyMatch(call ->
                call.owner().asInternalName().equals("ceylon/language/Array")
                        && (call.name().equalsString("sortInPlace") || call.name().equalsString("sort"))));

        try (var loader = RuntimeTestInputs.loader(classes)) {
            var program = loader.loadClass(result.mainClass());
            var owner = sourceMethod(program, ir[0], fixture, " makeOwner(").invoke(null);
            var view = sourceMethod(program, ir[0], fixture, " makeView(").invoke(null, owner);
            var read = sourceMethod(program, ir[0], fixture, " itemAt(");
            var before = new Object[4];
            for (int i = 0; i < before.length; i++) before[i] = read.invoke(null, owner, (long) i);
            var sorted = sourceMethod(program, ir[0], fixture, " sorted(").invoke(null, view);
            var positions = List.of(3, 1, 2, 0);
            for (int i = 0; i < before.length; i++)
                assertSame(before[positions.get(i)], read.invoke(null, sorted, (long) i));
            var failing = sourceMethod(program, ir[0], fixture, " failing(");
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> failing.invoke(null, view));
            assertInstanceOf(ArithmeticException.class, failure.getCause());
            for (int i = 0; i < before.length; i++) {
                assertSame(before[i], read.invoke(null, owner, (long) i));
                assertSame(before[before.length - 1 - i], read.invoke(null, view, (long) i));
            }
            var requiredOwner = sourceMethod(program, ir[0], fixture, " requiredOwner(").invoke(null);
            var required = sourceMethod(program, ir[0], fixture, " requiredTail(").invoke(null, requiredOwner);
            var comparator = sourceMethod(program, ir[0], fixture, " factory(").invoke(null);
            // Pass a nonnullable physical view to the erased helper's nullable argument.
            var widened = sourceMethod(program, ir[0], fixture, " redirected(").invoke(null, required, comparator);
            var first = sourceMethod(program, ir[0], fixture, " readRedirected(").invoke(null, widened);
            assertEquals("2", first.toString());
        }
    }

    @Test void arrayCopyPreservesTheActualStorageAndIsolatesMutation() throws Exception {
        var source = new SourceUnit("array-copy.ceylon", "", """
                shared void run() {
                    value original = Array<Integer?>({4,null,2});
                    value copy = Array(original);
                    original.sortInPlace((Integer? left, Integer? right) => (left else -1) <=> (right else -1));
                    for (n in original) { print(n else -1); }
                    for (n in copy) { print(n else -1); }
                }
                """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("array-copy")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-Xverify:all",
                "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("-1\n2\n4\n4\n-1\n2\n", run.output());
    }

    @Test void checkedListProjectionUsesActualRefinementsAndReplaysNullableResults() throws Exception {
        var source = new SourceUnit("projection.ceylon", "", """
                Integer? transform(Integer n) {
                    print(n);
                    return n!=5 then n*10;
                }
                Integer?[] through({Integer*} source) => source.collect(transform);
                void read(Integer?[] values) {
                    for (n in values) { print(n else -1); }
                }
                shared void run() {
                    value fromArray = Array({4,5}).collect(transform);
                    print("native copied");
                    read(fromArray);
                    read(fromArray);
                    value actual = {7,5}.sequence();
                    value checked = through(actual);
                    print("sequence copied");
                    read(checked);
                    value absent = empty.collect<Integer?>(transform);
                    print(absent.empty);
                    value plain = through({1,5});
                    print("ordinary copied");
                    read(plain);
                }
                """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("checked-list-projection")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-Xverify:all",
                "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("4\n5\nnative copied\n40\n-1\n40\n-1\n7\n5\nsequence copied\n70\n-1\ntrue\n"
                + "1\n5\nordinary copied\n10\n-1\n", run.output());
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(map.contains("projection.ceylon\t"), map);
        assertTrue(RuntimeTestInputs.compiledCalls(classes).stream().anyMatch(call ->
                call.owner().asInternalName().equals("ceylon/language/Array")));
    }

    @Test void collectOnlyDemandsTheOriginalListAndCursorBodies() throws Exception {
        var source = new SourceUnit("collect.ceylon", "", """
            Boolean project(Integer n) { print(n); return n==7; }
            shared void run() {
                value projected = Array({4,7}).collect(project);
                print("returned");
            }
            """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("collect")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("4\n7\nreturned\n", run.output());
        var calls = RuntimeTestInputs.compiledCalls(classes);
        assertTrue(calls.stream().anyMatch(call -> call.owner().asInternalName().equals("ceylon/language/Array")
                && call.name().equalsString("collect") && call.type().equalsString(
                        "(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Lceylon/language/Callable;)Lceylon/language/Sequential;")));
        assertFalse(Files.exists(classes.resolve("ceylon/language/Array.class")));
    }

    @Test void collectMaterializesOriginalSequenceViewsThroughTypedHelpers() throws Exception {
        var source = new SourceUnit("view-collect.ceylon", "", """
            [Integer?+] receiver() {
                print("receiver");
                value middle = {9,0,4,null,7,0,8}.sequence().rest.exceptLast;
                if (nonempty middle) { return middle.reversed; }
                return {null,0}.sequence();
            }
            String?(Integer?) factory() {
                print("factory");
                return (Integer? n) {
                    if (exists n) {
                        print(n);
                        if (n!=0) { return n.string; }
                    } else { print("null"); }
                    return null;
                };
            }
            String?[] widenedMaybe({Integer?*} xs, String?(Integer?) projecting) => xs.collect(projecting);
            [String?+](String?(Integer?)) retained({Integer?+} xs) => xs.collect<String?>;
            void show(String?[] xs) { for (n in xs) { if (exists n) { print(n); } else { print("null"); } } }
            shared void run() {
                value view = receiver();
                value project = retained(view);
                print("bound");
                value saved = project(factory());
                print("saved");
                show(saved);
                show(saved);
                print("widened");
                show(widenedMaybe(view, factory()));
                value plain = {3,1,2}.sequence().sort((Integer a,Integer b)=>a<=>b);
                print(plain.first);
            }
            """);
        var ir = new ScalarIr.Application[1];
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("view-collect")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                receiver
                bound
                factory
                0
                7
                null
                4
                0
                saved
                null
                7
                null
                4
                null
                null
                7
                null
                4
                null
                widened
                factory
                0
                7
                null
                4
                0
                null
                7
                null
                4
                null
                1
                """, run.output());
        assertSequenceCollectOwners(ir[0], classes);
    }

    @Test void tailCollectDemandsSequenceGetElementWithoutReversal() throws Exception {
        var source = new SourceUnit("tail-collect.ceylon", "", """
            String? project(Integer? n) => if (exists n) then n.string else null;
            shared void run() {
                value tail = {2,null,5}.sequence().rest;
                value saved = tail.collect(project);
                for (n in saved) { if (exists n) { print(n); } else { print("null"); } }
            }
            """);
        var ir = new ScalarIr.Application[1];
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("tail-collect")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("null\n5\n", run.output());
        assertSequenceCollectOwners(ir[0], classes);
        assertFalse(ir[0].objects().stream().anyMatch(owner -> owner.type().binding().equals("$reverse")));
    }

    private void assertSequenceCollectOwners(ScalarIr.Application app, Path classes) throws Exception {
        var sequence = app.objects().stream().filter(owner -> owner.type().binding().equals("$nonemptySequence"))
                .findFirst().orElseThrow();
        assertTrue(sequence.members().stream().anyMatch(member -> member.location().source().endsWith("/Sequence.ceylon")
                && member.location().line() == 158));
        assertTrue(sequence.members().stream().anyMatch(member -> member.location().line() == 270
                && member.location().source().endsWith("/Sequence.ceylon")));
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        for (int line : List.of(167,168,169,170,171,172,174,270,271,275))
            assertTrue(map.contains("/Sequence.ceylon\t" + line + "\t"), "Sequence.ceylon line " + line + "\n" + map);
        assertTrue(map.contains("/List.ceylon\t164\t"), map);
        assertFalse(Files.exists(classes.resolve("ceylon/language/Array.class")));
    }

    @Test void arrayCollectRejectsWrongCallbacksAndUnverifiedReceiversBeforePublication() throws Exception {
        RejectionBatch.reject(temp.resolve("collect-frontend"), List.of(
                "void unused(Array<Integer> xs) { xs.collect<String>((String text) => text); }",
                "[String+] unused(Array<Integer> xs) => xs.collect((Integer n) => n.string);",
                "void unused(Integer[] xs) { xs.collect<String>((String text) => text); }",
                "[String+] unused(Integer[] xs) => xs.collect((Integer n) => n.string);",
                "void unused({Integer+} xs) { xs.collect<String>((String text) => text); }",
                "[String+] unused({Integer*} xs) => xs.collect((Integer n) => n.string);"
        ), d -> d.origin() == Diagnostic.Origin.SEMANTIC && d.message().contains("assignable"));
        RejectionBatch.reject(temp.resolve("collect-receivers"), List.of(
                "String[] unused(List<Integer> xs) => xs.collect((Integer n) => n.string);",
                "String[] unused(Array<out Integer> xs) => xs.collect((Integer n) => n.string);",
                "void unused(String(Nothing) callback) {}"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && switch (d.sourceName()) {
            case "case0/test.ceylon" -> d.message().contains("Executable sequence types require Sequential, Sequence or Empty");
            case "case1/test.ceylon" -> d.message().contains("Array requires an exact invariant element type");
            case "case2/test.ceylon" -> d.message().contains("Callables require one finite required positional signature");
            default -> false;
        });
        objects.execute("""
                class Producer() satisfies {Integer+} {
                    shared actual Iterator<Integer> iterator() { print("unexpected"); return {2}.iterator(); }
                    shared actual [Result+] collect<Result>(Result collecting(Integer item)) {
                        print("actual");
                        return {collecting(1)}.sequence();
                    }
                }
                shared void run() {
                    for (word in Producer().collect((Integer n) { print(n); return n.string; })) { print(word); }
                }
                """, "actual\n1\n1\n");
    }

    @Test void sequenceCollectDemandsItsOriginalOverrideAndAssertedDelegate() throws Exception {
        var source = new SourceUnit("collect.ceylon", "", """
            String? project(Integer n) { print(n); return null; }
            String?[] widened({Integer*} xs) => xs.collect(project);
            shared void run() {
                [Integer+] nums = {4,7}.sequence();
                [String?+] projected = nums.collect<String?>(project);
                [] absent = empty.collect<String?>(project);
                [String?+] literal = {2,5}.collect(project);
                print(literal.size);
                print(widened(nums).size);
                print(widened([]).size);
                print("returned");
            }
            """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                RuntimeTestInputs.options(new EntryPoint("", "run"), temp.resolve("collect")));
        var classes = objects.helper.classes(result);
        var run = objects.helper.runJava("-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("4\n7\n2\n5\n2\n4\n7\n2\n0\nreturned\n", run.output());
        var calls = RuntimeTestInputs.compiledCalls(classes);
        assertTrue(calls.stream().anyMatch(call -> call.owner().asInternalName().equals("ceylon/language/Iterable")
                && call.name().equalsString("collect") && call.type().equalsString(
                        "(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Lceylon/language/Callable;)Lceylon/language/Sequential;")));
        assertTrue(calls.stream().anyMatch(call -> call.owner().asInternalName().equals("ceylon/language/empty_")
                && call.name().equalsString("get_")));
    }

}
