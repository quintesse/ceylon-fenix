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

class StreamCompilerTest extends StreamCompilerTestSupport {
    @Test void appliedGenericFunctionsReuseCheckedBodiesAndKeepWrittenArgumentOrder() throws Exception {
        var source = """
                Integer inspect<Item>({Item*} input, Integer depth, Integer read(Item item)) {
                    if (depth > 0) { return inspect<Item>(input, depth - 1, read); }
                    for (item in input) { return read(item); }
                    return -1;
                }
                Integer forward<Value>({Value*} values, Integer depth, Integer read(Value item))
                        => inspect(values, depth, read);
                Integer promote<Item>({Item*} input, Integer depth) {
                    if (depth > 0) { return promote<Item?>([], depth - 1); }
                    return depth;
                }
                {Integer*} input() { print("input"); return {7, 9}; }
                Integer depth() { print("depth"); return 2; }
                Integer(Integer) callback() { print("callback"); return (Integer item) => item + 1; }
                shared void run() {
                    print(forward<Integer> { read = callback(); depth = depth(); values = input(); });
                    print(forward({3}, 1, (Integer item) => item));
                    print(forward<Integer?>({null, 8}, 0, (Integer? item) => item else -2));
                    print(promote<Integer>({7}, 2));
                }
                """;
        ScalarIr.Application[] application = {null};
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "app", source)),
                new JvmCompileOptions(new EntryPoint("app", "run"), temp.resolve("applied-generic")),
                app -> { application[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-Xverify:all", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("callback\ndepth\ninput\n8\n3\n-2\n0\n", run.output());
        for (int line : List.of(1, 6)) {
            var compiled = application[0].functions().stream().filter(function -> function.location().line() == line).toList();
            assertEquals(2, compiled.size());
            var inputs = compiled.stream().map(function -> ((ScalarIr.Callable) function.parameters().getLast().type())
                    .parameters().getFirst().carrier()).collect(java.util.stream.Collectors.toSet());
            assertEquals(Set.of(ScalarIr.Kind.INTEGER, new ScalarIr.OptionalValue(ScalarIr.Kind.INTEGER)), inputs);
        }

        var expanding = objects.rejected("""
                class Envelope<Element>() {}
                void grow<Element>({Element*} input) => grow<Envelope<Element>>([]);
                shared void run() { grow<Integer>({1}); }
                """, Diagnostic.Origin.UNSUPPORTED);
        assertTrue(expanding.diagnostics().stream().anyMatch(diagnostic -> diagnostic.line() == 2
                && diagnostic.message().contains("Recursive generic invocation expands its checked type arguments")),
                expanding.diagnostics().toString());

        var unsupported = objects.rejected("""
                Integer unsupported<Item>({Item*} input) => input.hash;
                Integer relay<Item>({Item*} input) => unsupported(input);
                shared void run() { print(relay<Integer>({1})); }
                """, Diagnostic.Origin.UNSUPPORTED);
        assertEquals(List.of(1, 2, 3), unsupported.diagnostics().stream()
                .filter(diagnostic -> diagnostic.origin() == Diagnostic.Origin.UNSUPPORTED)
                .map(Diagnostic::line).distinct().sorted().toList(), unsupported.diagnostics().toString());
    }

    @Test void checkedIterableMaterializationRetainsOriginalStorageAndAssertions() throws Exception {
        var source = """
                class Cursor(Integer length) satisfies Iterator<Integer?> {
                    variable Integer position = 0;
                    shared actual Integer?|Finished next() {
                        print("pull");
                        if (++position > length) { return finished; }
                        if (position == 1) { return null; }
                        return 7;
                    }
                }
                class Source(Integer length) satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() { print("open"); return Cursor(length); }
                }
                class BrokenCursor() satisfies Iterator<Integer> {
                    shared actual Integer|Finished next() { print("broken pull"); return finished; }
                }
                class Broken() satisfies {Integer+} {
                    shared actual Iterator<Integer> iterator() { print("broken open"); return BrokenCursor(); }
                }
                class Override() satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() { print("unwanted open"); return Cursor(0); }
                    shared actual [Integer?+]|[] sequence() { print("override"); return []; }
                }
                class Calibration(raw) {
                    shared Integer raw;
                    assert (raw > 0);
                }
                Integer?[] nullableSnapshot() => Source(2).sequence();
                Integer[] definiteSnapshot() => {1, 2}.sequence();
                Integer?[] nullableProjection() {
                    {Integer*} items = {7};
                    return items.map<Integer?>((Integer item) => item).sequence();
                }
                Integer[] definiteProjection() {
                    {Integer*} items = {7};
                    value project = items.map<Integer>;
                    return project((Integer item) => item).sequence();
                }
                Integer?[] emptySnapshot() => Source(0).sequence();
                Integer?[] repeat(Integer?[] saved) => saved.sequence();
                Integer?[] canonical() => [];
                Integer[] brokenSnapshot() => Broken().sequence();
                shared void run() {
                    value saved = nullableSnapshot();
                    print("saved");
                    print(saved.size);
                    for (item in saved) { print(item else -1); }
                    for (item in repeat(saved)) { print(item else -1); }
                    {Integer?*} overridden = Override();
                    print(overridden.sequence().empty);
                    print(Calibration(2).raw);
                }
                """;
        ScalarIr.Application[] application = {null};
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "app", source)),
                new JvmCompileOptions(new EntryPoint("app", "run"), temp.resolve("materialization")),
                app -> { application[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-Xverify:all", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("open\npull\npull\npull\nsaved\n2\n-1\n7\n-1\n7\noverride\ntrue\n2\n", run.output());
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        for (int line : List.of(295, 298, 302)) assertTrue(map.contains("/Iterable.ceylon\t" + line + "\t"), map);
        for (int line : List.of(23, 25, 35)) assertTrue(map.contains("/ArraySequence.ceylon\t" + line + "\t"), map);
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var app = application[0];
            var program = loader.loadClass(result.mainClass());
            var empty = sourceMethod(program, app, source, " canonical()").invoke(null);
            assertSame(empty, sourceMethod(program, app, source, " emptySnapshot()").invoke(null));
            var nullable = sourceMethod(program, app, source, " nullableSnapshot()").invoke(null);
            var definite = sourceMethod(program, app, source, " definiteSnapshot()").invoke(null);
            assertSame(nullable, sourceMethod(program, app, source, " repeat(").invoke(null, nullable));
            var admitsNull = nullable.getClass().getDeclaredMethod(ScalarIr.SEQUENCE_ADMITS_NULL);
            admitsNull.setAccessible(true);
            assertEquals(true, admitsNull.invoke(nullable));
            assertEquals(false, admitsNull.invoke(definite));
            assertEquals(true, admitsNull.invoke(sourceMethod(program, app, source, " nullableProjection()").invoke(null)));
            assertEquals(false, admitsNull.invoke(sourceMethod(program, app, source, " definiteProjection()").invoke(null)));
            var assertion = loader.loadClass("ceylon.language.AssertionError");
            assertSequenceAssertion(assertion, "nonempty stream has no elements",
                    () -> sourceMethod(program, app, source, " brokenSnapshot()").invoke(null));
            var array = privateClass(program, app.array().type());
            var constructArray = array.getDeclaredConstructor(privateClass(program, app.array().iterable()), boolean.class);
            var constructSequence = nullable.getClass().getDeclaredConstructor(array);
            constructArray.setAccessible(true);
            constructSequence.setAccessible(true);
            assertSequenceAssertion(assertion, "!array.empty",
                    () -> constructSequence.newInstance(constructArray.newInstance(empty, true)));
        }
    }

    private void assertSequenceOwners(String fixture, ScalarIr.Application app, Path classes, String mainClass) throws Exception {
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(mainClass);
            var empty = sourceMethod(program, app, fixture, " literalEmpty48(").invoke(null);
            assertSame(empty, sourceMethod(program, app, fixture, " emptyIndexes62(").invoke(null, empty));
            assertSame(empty, sourceMethod(program, app, fixture, " allLeading63(").invoke(null));
            assertSame(empty, sourceMethod(program, app, fixture, " emptyTrailing63(").invoke(null, empty));
            assertSame(empty, sourceMethod(program, app, fixture, " exhaustFirstTrim64(").invoke(null));
            assertSame(empty, sourceMethod(program, app, fixture, " exhaustLastTrim64(").invoke(null));
            assertSame(empty, sourceMethod(program, app, fixture, " emptyTrim64(").invoke(null, empty));
            assertSame(empty, sourceMethod(program, app, fixture, " emptySort65(").invoke(null, empty));
            for (var marker : List.of(" takeEmpty66(", " skipEmpty66(", " takeSlice66(", " skipSlice66(")) {
                var slice = sourceMethod(program, app, fixture, marker);
                for (long count : new long[] {Long.MIN_VALUE, -1, 0, 1, Long.MAX_VALUE})
                    assertSame(empty, slice.invoke(null, empty, count), marker);
            }
            for (var marker : List.of(" objectEmpty48(", " refinedEmpty48(", " nativeEmpty48(", " projectedEmpty48(", " inheritedEmpty49(",
                    " noSelection51(", " emptySelection51(", " retainedEmptySelection51("))
                assertSame(empty, sourceMethod(program, app, fixture, marker).invoke(null), marker);
            var refine = sourceMethod(program, app, fixture, " copiedEmpty48(");
            assertSame(empty, refine.invoke(null, empty));
            var virtual = sourceMethod(program, app, fixture, " freezeMaybe49(");
            assertSame(empty, virtual.invoke(null, empty));
            var select = sourceMethod(program, app, fixture, " selectView51(");
            assertSame(empty, select.invoke(null, empty));
            var emptyCursor = sourceMethod(program, app, fixture, " cursorEmpty48(").invoke(null);
            assertSame(emptyCursor, sourceMethod(program, app, fixture, " viewedCursorEmpty48(").invoke(null, empty));

            var item = sourceMethod(program, app, fixture, " snapshotItem48(").invoke(null);
            var array = sourceMethod(program, app, fixture, " arrayForSnapshot48(").invoke(null, item);
            var snapshot = sourceMethod(program, app, fixture, " copiedSnapshot48(").invoke(null, array);
            assertSame(snapshot, refine.invoke(null, snapshot));
            assertSame(snapshot, virtual.invoke(null, snapshot));
            // Reference result assertions use a nullable Integer sequence matching these checked slots.
            var nullableInts = sourceMethod(program, app, fixture, " nullableSnapshot66(").invoke(null);
            var take = sourceMethod(program, app, fixture, " takeSlice66(");
            var skip = sourceMethod(program, app, fixture, " skipSlice66(");
            for (long count : new long[] {Long.MIN_VALUE, -1, 0}) {
                assertSame(empty, take.invoke(null, nullableInts, count));
                assertSame(nullableInts, skip.invoke(null, nullableInts, count));
            }
            assertNotSame(nullableInts, take.invoke(null, nullableInts, Long.MAX_VALUE));
            assertNotSame(empty, skip.invoke(null, nullableInts, Long.MAX_VALUE));
            var cursor = sourceMethod(program, app, fixture, " viewedCursorEmpty48(");
            assertNotSame(cursor.invoke(null, snapshot), cursor.invoke(null, snapshot));

            var storage = array.getClass().getDeclaredField("elements");
            storage.setAccessible(true);
            var backing = Arrays.stream(snapshot.getClass().getDeclaredFields())
                    .filter(field -> field.getType() == array.getClass()).findFirst().orElseThrow();
            backing.setAccessible(true);
            var original = (Object[]) storage.get(array);
            var copy = (Object[]) storage.get(backing.get(snapshot));
            assertNotSame(original, copy);
            assertSame(item, copy[0]);
            original[0] = null;
            assertSame(item, copy[0]);

            var unsorted = sourceMethod(program, app, fixture, " unsortedItems65(").invoke(null);
            var unsortedStorage = (Object[]) storage.get(backing.get(unsorted));
            var unsortedBefore = unsortedStorage.clone();
            var sorted = sourceMethod(program, app, fixture, " sortItems65(").invoke(null, unsorted);
            var sortedStorage = (Object[]) storage.get(backing.get(sorted));
            assertNotSame(unsorted, sorted);
            assertNotSame(unsortedStorage, sortedStorage);
            assertSame(unsortedBefore[1], sortedStorage[0]);
            assertSame(unsortedBefore[0], sortedStorage[1]);
            assertSame(unsortedBefore[2], sortedStorage[2]);
            var failSort = sourceMethod(program, app, fixture, " failSort65(");
            var failedSort = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> failSort.invoke(null, unsorted));
            assertInstanceOf(ArithmeticException.class, failedSort.getCause());
            for (int index = 0; index < unsortedBefore.length; index++) assertSame(unsortedBefore[index], unsortedStorage[index]);

            var items = sourceMethod(program, app, fixture, " sliceItems52(").invoke(null, item, item);
            var suffix = sourceMethod(program, app, fixture, " itemSuffix52(");
            var prefix = sourceMethod(program, app, fixture, " itemPrefix52(");
            assertSame(items, suffix.invoke(null, items, 0L));
            assertSame(items, suffix.invoke(null, items, Long.MIN_VALUE));
            assertSame(items, prefix.invoke(null, items, 2L));
            assertSame(items, prefix.invoke(null, items, Long.MAX_VALUE));
            assertSame(empty, suffix.invoke(null, items, 3L));
            assertSame(empty, suffix.invoke(null, items, 1L << 32));
            assertSame(empty, prefix.invoke(null, items, -1L));
            assertSame(empty, prefix.invoke(null, items, Long.MIN_VALUE));
            assertSame(empty, suffix.invoke(null, empty, Long.MIN_VALUE));
            assertSame(empty, sourceMethod(program, app, fixture, " emptySuffix52(").invoke(null, empty, Long.MAX_VALUE));
            assertSame(empty, sourceMethod(program, app, fixture, " emptyPrefix52(").invoke(null, empty, Long.MIN_VALUE));
            var permitsNull = array.getClass().getDeclaredField("admitsNull");
            permitsNull.setAccessible(true);
            var itemsStorage = (Object[]) storage.get(backing.get(items));
            assertNull(sourceMethod(program, app, fixture, " emptyLastIndex60(").invoke(null, empty));
            var initial = sourceMethod(program, app, fixture, " initialItems60(");
            var terminal = sourceMethod(program, app, fixture, " terminalItems60(");
            for (var window : List.of(initial, terminal)) {
                for (long length : new long[] {3, 8, Long.MIN_VALUE, Long.MAX_VALUE})
                    assertSame(items, window.invoke(null, items, length));
                for (long length : new long[] {0, -1})
                    assertSame(empty, window.invoke(null, items, length));
                assertSame(empty, window.invoke(null, empty, Long.MIN_VALUE));
            }
            for (var marker : List.of(" initialEmpty60(", " terminalEmpty60(")) {
                var window = sourceMethod(program, app, fixture, marker);
                for (long length : new long[] {0, -1, 2, Long.MIN_VALUE, Long.MAX_VALUE})
                    assertSame(empty, window.invoke(null, empty, length));
            }
            var leadingArray = backing.get(initial.invoke(null, items, 2L));
            var trailingArray = backing.get(terminal.invoke(null, items, 2L));
            var leading = (Object[]) storage.get(leadingArray);
            var trailing = (Object[]) storage.get(trailingArray);
            assertNotSame(itemsStorage, leading);
            assertNotSame(itemsStorage, trailing);
            assertArrayEquals(new Object[] {item, null}, leading);
            assertArrayEquals(new Object[] {null, item}, trailing);
            assertTrue(permitsNull.getBoolean(leadingArray));
            assertTrue(permitsNull.getBoolean(trailingArray));
            var tail = suffix.invoke(null, items, 1L);
            var head = prefix.invoke(null, items, 1L);
            assertNotSame(items, tail);
            assertNotSame(items, head);
            var tailArray = backing.get(tail);
            var headArray = backing.get(head);
            var tailStorage = (Object[]) storage.get(tailArray);
            var headStorage = (Object[]) storage.get(headArray);
            assertNotSame(itemsStorage, tailStorage);
            assertNotSame(itemsStorage, headStorage);
            assertSame(item, tailStorage[1]);
            assertNull(tailStorage[0]);
            assertSame(item, headStorage[0]);

            var collect = sourceMethod(program, app, fixture, " collectReferences56(");
            var collected = collect.invoke(null, item, item);
            var anotherCollect = collect.invoke(null, item, item);
            var collectArray = backing.get(collected);
            var collectStorage = (Object[]) storage.get(collectArray);
            assertNotSame(collected, anotherCollect);
            assertNotSame(collectStorage, storage.get(backing.get(anotherCollect)));
            assertSame(item, collectStorage[0]);
            assertSame(item, collectStorage[1]);
            assertTrue(permitsNull.getBoolean(collectArray), "nullable Result with entirely present values");
            assertSame(empty, sourceMethod(program, app, fixture, " emptyCollect56(").invoke(null));
            var nullableArray = sourceMethod(program, app, fixture, " collectNullableArray56(").invoke(null);
            var required = sourceMethod(program, app, fixture, " collectRequired56(").invoke(null, nullableArray);
            assertTrue(permitsNull.getBoolean(nullableArray));
            assertFalse(permitsNull.getBoolean(backing.get(required)));
            assertArrayEquals(new Object[] {"input null", "7"}, (Object[]) storage.get(backing.get(required)));

            // Bypass the checked caller only here to exercise both assertion paths.
            var assertCollect = sourceMethod(program, app, fixture, " collectAssert56(");
            var ints = sourceMethod(program, app, fixture, " collectArray56(").invoke(null);
            var callbackCount = new java.util.concurrent.atomic.AtomicInteger();
            var invalidCallback = java.lang.reflect.Proxy.newProxyInstance(loader,
                    new Class<?>[] {assertCollect.getParameterTypes()[1]}, (proxy, method, args) -> {
                        callbackCount.incrementAndGet();
                        return null;
                    });
            var outputFailure = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> assertCollect.invoke(null, ints, invalidCallback)).getCause();
            assertEquals("ceylon.language.AssertionError", outputFailure.getClass().getName());
            assertTrue(outputFailure.getMessage().contains("is Element null"), outputFailure.toString());
            assertEquals(1, callbackCount.get());
            ((Object[]) storage.get(ints))[0] = null;
            var inputFailure = assertThrows(java.lang.reflect.InvocationTargetException.class,
                    () -> assertCollect.invoke(null, ints, invalidCallback)).getCause();
            assertSame(outputFailure.getClass(), inputFailure.getClass());
            assertTrue(inputFailure.getMessage().contains("is Element null"), inputFailure.toString());
            assertEquals(1, callbackCount.get(), "the input assertion precedes the callback");

            for (var marker : List.of(" collectEmptyDirect57(", " collectEmptyRetained57(", " collectMaybe57("))
                assertSame(empty, sourceMethod(program, app, fixture, marker).invoke(null, empty), marker);
            var sequenceInput = sourceMethod(program, app, fixture, " collectInput57(").invoke(null);
            var virtualCollect = sourceMethod(program, app, fixture, " collectMaybe57(");
            var virtualResult = virtualCollect.invoke(null, sequenceInput);
            assertNotSame(sequenceInput, virtualResult);
            assertNotSame(backing.get(sequenceInput), backing.get(virtualResult));
            assertFalse(permitsNull.getBoolean(backing.get(sequenceInput)));
            assertTrue(permitsNull.getBoolean(backing.get(virtualResult)));
            assertArrayEquals(new Object[] {"4", "7"}, (Object[]) storage.get(backing.get(virtualResult)));
            assertNull(headStorage[1]);
            assertTrue(permitsNull.getBoolean(tailArray));
            assertTrue(permitsNull.getBoolean(headArray));
            itemsStorage[0] = null;
            itemsStorage[2] = null;
            assertSame(item, tailStorage[1]);
            assertSame(item, headStorage[0]);

            var other = sourceMethod(program, app, fixture, " snapshotItem48(").invoke(null);
            var spanSource = sourceMethod(program, app, fixture, " sliceItems52(").invoke(null, item, other);
            var span = sourceMethod(program, app, fixture, " spanItems53(");
            var full = span.invoke(null, spanSource, Long.MIN_VALUE, Long.MAX_VALUE);
            var reversed = span.invoke(null, spanSource, Long.MAX_VALUE, Long.MIN_VALUE);
            assertNotSame(spanSource, full);
            assertNotSame(spanSource, reversed);
            var originalSpanStorage = (Object[]) storage.get(backing.get(spanSource));
            var fullBacking = backing.get(full);
            var reversedBacking = backing.get(reversed);
            var fullStorage = (Object[]) storage.get(fullBacking);
            var reversedStorage = (Object[]) storage.get(reversedBacking);
            assertNotSame(originalSpanStorage, fullStorage);
            assertNotSame(originalSpanStorage, reversedStorage);
            assertTrue(permitsNull.getBoolean(fullBacking));
            assertTrue(permitsNull.getBoolean(reversedBacking));
            assertEquals(3, fullStorage.length);
            assertEquals(3, reversedStorage.length);
            assertSame(item, fullStorage[0]);
            assertNull(fullStorage[1]);
            assertSame(other, fullStorage[2]);
            assertSame(other, reversedStorage[0]);
            assertNull(reversedStorage[1]);
            assertSame(item, reversedStorage[2]);
            assertSame(item, originalSpanStorage[0]);
            assertSame(other, originalSpanStorage[2]);
            assertSame(empty, span.invoke(null, spanSource, 3L, Long.MAX_VALUE));
            assertSame(empty, span.invoke(null, spanSource, -1L, Long.MIN_VALUE));
            assertSame(empty, sourceMethod(program, app, fixture, " spanEmpty53(").invoke(null, empty, Long.MAX_VALUE, Long.MIN_VALUE));
            assertSame(empty, sourceMethod(program, app, fixture, " spanEmptyBrackets53(").invoke(null, empty, Long.MIN_VALUE, Long.MAX_VALUE));

            var measure = sourceMethod(program, app, fixture, " measureItems54(");
            var measured = measure.invoke(null, spanSource, 0L, Long.MAX_VALUE);
            assertNotSame(spanSource, measured);
            var measuredBacking = backing.get(measured);
            var measuredStorage = (Object[]) storage.get(measuredBacking);
            assertNotSame(originalSpanStorage, measuredStorage);
            assertEquals(3, measuredStorage.length);
            assertSame(item, measuredStorage[0]);
            assertNull(measuredStorage[1]);
            assertSame(other, measuredStorage[2]);
            assertTrue(permitsNull.getBoolean(measuredBacking));
            var measuredSnapshot = measure.invoke(null, snapshot, 0L, 1L);
            assertFalse(permitsNull.getBoolean(backing.get(measuredSnapshot)));
            assertSame(empty, measure.invoke(null, spanSource, 1L, Long.MAX_VALUE));
            assertSame(empty, measure.invoke(null, spanSource, Long.MIN_VALUE, Long.MAX_VALUE));
            assertSame(empty, measure.invoke(null, empty, 0L, Long.MAX_VALUE));
            assertSame(empty, sourceMethod(program, app, fixture, " measureEmpty54(").invoke(null, empty, 0L, Long.MAX_VALUE));

            var constructArray = array.getClass().getDeclaredConstructor(Object[].class, boolean.class);
            var constructSequence = snapshot.getClass().getDeclaredConstructor(array.getClass());
            constructArray.setAccessible(true);
            constructSequence.setAccessible(true);
            var assertion = loader.loadClass("ceylon.language.AssertionError");
            assertSequenceAssertion(assertion, "!array.empty",
                    () -> constructSequence.newInstance(constructArray.newInstance(new Object[0], false)));
            var malformed = constructSequence.newInstance(constructArray.newInstance(new Object[]{null}, false));
            var first = sourceMethod(program, app, fixture, " firstSnapshot48(");
            assertSequenceAssertion(assertion, "is Element null", () -> first.invoke(null, malformed));
            var reduce = sourceMethod(program, app, fixture, " reduceSnapshot48(");
            assertSequenceAssertion(assertion, "is Result|Element result", () -> reduce.invoke(null, malformed));
        }
    }

    private void assertSequenceAssertion(Class<?> assertion, String condition, org.junit.jupiter.api.function.Executable probe) {
        var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, probe).getCause();
        assertSame(assertion, failure.getClass());
        assertTrue(failure.getMessage().contains(condition), failure.getMessage());
    }
    private void assertSubsequence(String fixture, ScalarIr.Application app, Path classes, String mainClass) throws Exception {
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(mainClass);
            var input = sourceMethod(program, app, fixture, " tailInput67(").invoke(null);
            var singleton = sourceMethod(program, app, fixture, " tailSingleton67(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " literalEmpty48(").invoke(null);
            var view = sourceMethod(program, app, fixture, " view67(").invoke(null, input);
            var rest = sourceMethod(program, app, fixture, " rest67(");
            var exceptLast = sourceMethod(program, app, fixture, " exceptLast67(");
            var identity = sourceMethod(program, app, fixture, " viewIdentity67(");
            var cursor = sourceMethod(program, app, fixture, " viewCursor67(");
            assertNotSame(input.getClass(), view.getClass());
            assertSame(view, identity.invoke(null, view));
            assertSame(empty, identity.invoke(null, empty));
            assertNotSame(cursor.invoke(null, view), cursor.invoke(null, view));
            for (var tail : List.of(rest, exceptLast)) {
                assertSame(empty, tail.invoke(null, empty));
                assertSame(empty, tail.invoke(null, singleton));
                assertSame(empty, tail.invoke(null, tail.invoke(null, view)));
            }
            var outer = Arrays.stream(view.getClass().getDeclaredFields())
                    .filter(field -> field.getType() == rest.getParameterTypes()[0]).findFirst().orElseThrow();
            outer.setAccessible(true);
            assertSame(input, outer.get(view));
            assertSame(input, outer.get(rest.invoke(null, view)));
            assertSame(input, outer.get(exceptLast.invoke(null, view)));

            var sublist = sourceMethod(program, app, fixture, " sublistView68(");
            var span = sourceMethod(program, app, fixture, " spanView68(");
            var cut = sublist.invoke(null, view, 0L, 1L);
            assertSame(view.getClass(), cut.getClass());
            assertSame(input, outer.get(cut));
            assertSame(input, outer.get(sublist.invoke(null, input, -1L, 2L)));
            assertSame(cut, identity.invoke(null, cut));
            assertSame(input.getClass(), span.invoke(null, view, 1L, 0L).getClass());
            assertSame(empty, sublist.invoke(null, view, 2L, 3L));
            assertSame(empty, sublist.invoke(null, empty, 0L, 5L));

            // Inject nulls through a private carrier to verify the checked original assertion sites.
            var backingType = input.getClass().getDeclaredFields()[0].getType();
            var sourceConstructor = input.getClass().getDeclaredConstructor(backingType);
            var backingConstructor = backingType.getDeclaredConstructor(Object[].class, boolean.class);
            sourceConstructor.setAccessible(true);
            backingConstructor.setAccessible(true);
            var malformed = sourceConstructor.newInstance(backingConstructor.newInstance(new Object[]{null, null, null}, false));
            var malformedView = rest.invoke(null, malformed);
            var assertion = loader.loadClass("ceylon.language.AssertionError");
            for (var marker : List.of(" firstView67(", " lastView67(")) {
                var getter = sourceMethod(program, app, fixture, marker);
                assertSequenceAssertion(assertion, "is Element null", () -> getter.invoke(null, malformedView));
            }
        }
    }
    private void assertReverse(String fixture, ScalarIr.Application app, Path classes, String mainClass) throws Exception {
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(mainClass);
            var input = sourceMethod(program, app, fixture, " tailInput67(").invoke(null);
            var singleton = sourceMethod(program, app, fixture, " tailSingleton67(").invoke(null);
            var empty = sourceMethod(program, app, fixture, " literalEmpty48(").invoke(null);
            var nested = sourceMethod(program, app, fixture, " view67(").invoke(null, input);
            var reverse = sourceMethod(program, app, fixture, " reverse69(");
            var exactEmpty = sourceMethod(program, app, fixture, " reverseEmpty69(");
            var sameSequence = sourceMethod(program, app, fixture, " viewIdentity67(");
            var iterator = sourceMethod(program, app, fixture, " viewCursor67(");
            var pull = sourceMethod(program, app, fixture, " pullReverse69(");
            assertSame(empty, reverse.invoke(null, empty));
            assertSame(empty, exactEmpty.invoke(null, empty));
            for (var owner : List.of(input, nested, singleton)) {
                var reversed = reverse.invoke(null, owner);
                assertNotSame(owner, reversed);
                assertNotSame(reversed, reverse.invoke(null, owner));
                assertSame(owner, reverse.invoke(null, reversed));
                assertSame(reversed, sameSequence.invoke(null, reversed));
                assertNotSame(iterator.invoke(null, reversed), iterator.invoke(null, reversed));
            }

            var rest = sourceMethod(program, app, fixture, " rest67(");
            var backingType = input.getClass().getDeclaredFields()[0].getType();
            var sourceConstructor = input.getClass().getDeclaredConstructor(backingType);
            var backingConstructor = backingType.getDeclaredConstructor(Object[].class, boolean.class);
            sourceConstructor.setAccessible(true);
            backingConstructor.setAccessible(true);
            var malformed = sourceConstructor.newInstance(backingConstructor.newInstance(new Object[]{null, null}, false));
            var assertion = loader.loadClass("ceylon.language.AssertionError");
            for (var owner : List.of(malformed, rest.invoke(null, malformed))) {
                var cursor = iterator.invoke(null, reverse.invoke(null, owner));
                assertSequenceAssertion(assertion, "is Element null", () -> pull.invoke(null, cursor));
                if (owner == malformed)
                    assertSequenceAssertion(assertion, "is Element null", () -> pull.invoke(null, cursor));
                assertSame(pull.invoke(null, iterator.invoke(null, empty)), pull.invoke(null, cursor));
            }
            var singletonCursor = iterator.invoke(null, reverse.invoke(null, singleton));
            assertNull(pull.invoke(null, singletonCursor));
            var terminal = pull.invoke(null, singletonCursor);
            assertSame(pull.invoke(null, iterator.invoke(null, empty)), terminal);
            assertSame(terminal, pull.invoke(null, singletonCursor));

            var tail = sourceMethod(program, app, fixture, " reverseTail70(").invoke(null, input);
            var cut = sourceMethod(program, app, fixture, " reverseCut70(").invoke(null, input);
            var span = sourceMethod(program, app, fixture, " reverseSpan70(");
            var capturedOwner = tail.getClass().getDeclaredFields()[0];
            capturedOwner.setAccessible(true);
            var reverseOwner = capturedOwner.get(tail);
            assertSame(input, reverse.invoke(null, reverseOwner));
            assertSame(input, reverse.invoke(null, capturedOwner.get(cut)));
            assertSame(reverseOwner, capturedOwner.get(sourceMethod(program, app, fixture, " view67(")
                    .invoke(null, reverseOwner)));
            assertSame(reverseOwner, capturedOwner.get(sourceMethod(program, app, fixture, " sublistView68(")
                    .invoke(null, reverseOwner, 1L, 2L)));
            assertSame(tail, sameSequence.invoke(null, tail));
            assertSame(cut, sameSequence.invoke(null, cut));
            assertNotSame(iterator.invoke(null, tail), iterator.invoke(null, tail));
            assertSame(input.getClass(), span.invoke(null, input, 0L, 2L).getClass());
            assertSame(input.getClass(), span.invoke(null, cut, 0L, 1L).getClass());
            assertSame(empty, span.invoke(null, input, Long.MIN_VALUE, Long.MAX_VALUE));
            var first = sourceMethod(program, app, fixture, " firstView67(");
            assertSequenceAssertion(assertion, "is Element null", () -> first.invoke(null,
                    sourceMethod(program, app, fixture, " reverseCut70(").invoke(null, malformed)));
        }
    }
    private void assertProducerIdentity(String fixture, ScalarIr.Application app, Path classes, String mainClass) throws Exception {
        long producerLine=fixture.lines().takeWhile(line->!line.startsWith("{Integer+} nonemptyNumbers(")).count()+1;
        long widenLine=fixture.lines().takeWhile(line->!line.startsWith("{Integer*} widenNonempty(")).count()+1;
        var producer=app.functions().stream().filter(f->f.location().source().equals("test.ceylon")
            && f.location().line()==producerLine).findFirst().orElseThrow();
        var widen=app.functions().stream().filter(f->f.location().source().equals("test.ceylon")
            && f.location().line()==widenLine).findFirst().orElseThrow();
        try(var loader=new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()},null)) {
            var program=loader.loadClass(mainClass);
            var factory=program.getDeclaredMethod(producer.binding());
            var transport=program.getDeclaredMethod(widen.binding(),factory.getReturnType());
            factory.setAccessible(true);
            transport.setAccessible(true);
            var exact=factory.invoke(null);
            assertSame(exact,transport.invoke(null,exact));
        }
    }
    @Test void originalAlgorithmsAndDefaultsExecuteWithOriginalMaps() throws Exception {
        ScalarIr.Application[] ir={null};
        var fixture=Files.readString(Path.of("src/test/resources/programs/streams/success.ceylon"));
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon","",fixture)),
            new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("acceptance")),app->{ir[0]=app;return new JavaEmitter().emit(app);},stage->{});
        var classes=objects.helper.classes(result);
        var run=objects.helper.tool("java","--limit-modules","java.base","-cp",classes.toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals(Files.readString(Path.of("src/test/resources/programs/streams/expected.txt")).replace("\r\n","\n"),run.output());
        assertProducerIdentity(fixture,ir[0],classes,result.mainClass());
        assertSequenceOwners(fixture,ir[0],classes,result.mainClass());
        assertSubsequence(fixture,ir[0],classes,result.mainClass());
        assertReverse(fixture,ir[0],classes,result.mainClass());
        var original=new ArrayList<ScalarIr.Function>();original.addAll(ir[0].functions());
        ir[0].objects().forEach(o->original.addAll(o.members()));
        for(String name:List.of("any","every","count")) assertEquals(1,original.stream().filter(f->f.location().source().endsWith("/"+name+".ceylon")).count());
        assertEquals(28,original.stream().filter(f->f.location().source().endsWith("/Iterable.ceylon") && f.bodyKind()!=ScalarIr.BodyKind.ABSTRACT).count());
        assertFalse(original.stream().anyMatch(f->f.location().source().endsWith("/Category.ceylon")));
        assertEquals(1,original.stream().filter(f->f.location().source().endsWith("/Iterable.ceylon") && f.result() instanceof ScalarIr.Variable).count());
        String map=Files.readString(classes.getParent().resolve("source-map.tsv"));
        for (int line : List.of(1023, 1027, 1030, 1054, 1055, 1059, 1063, 1069))
            assertTrue(map.contains("/Iterable.ceylon\t" + line + "\t"), "Missing Iterable source line " + line);
        for (int line : List.of(80, 88, 95, 336, 339, 348, 357, 359, 362, 366, 370))
            assertTrue(map.contains("/Sequence.ceylon\t" + line + "\t"), "Missing Sequence source line " + line);
        for (int line : List.of(102, 104, 105, 112, 117, 255, 259, 263, 372, 374, 375, 378, 381, 382, 385, 386))
            assertTrue(map.contains("/Sequence.ceylon\t" + line + "\t"), "Missing Sequence source line " + line);
        for (int line : List.of(122, 270, 271, 275, 284, 285, 286, 288, 290, 293, 296, 300, 301, 302, 303, 304))
            assertTrue(map.contains("/Sequence.ceylon\t" + line + "\t"), "Missing reverse body line " + line);
        assertTrue(map.contains("/Empty.ceylon\t53\t"));
        for (int line : List.of(135, 140))
            assertTrue(map.contains("/Integer.ceylon\t" + line + "\t"), "Missing Integer source line " + line);
        for (int line : List.of(76, 80)) assertTrue(map.contains("/Empty.ceylon\t" + line + "\t"));
        for (int line : List.of(64, 106, 110, 112))
            assertTrue(map.contains("/Array.ceylon\t" + line + "\t"), map);
        for (String source : List.of("ArraySequence", "Sequence", "Sequential", "Empty", "List"))
            assertTrue(map.contains("/" + source + ".ceylon\t"), source);
        var lookup = original.stream().filter(f -> f.location().source().endsWith("/List.ceylon")
                && f.body().stream().anyMatch(statement -> statement.location().line() == 82)).findFirst().orElseThrow();
        assertEquals(ScalarIr.BodyKind.IMPLEMENTED, lookup.bodyKind());
        var delegate = assertInstanceOf(ScalarIr.MemberCall.class, lookup.body().getLast().expression());
        assertNotEquals(lookup.binding(), delegate.binding());
        for (String source : List.of("ArraySequence", "Empty"))
            assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/" + source + ".ceylon")
                    && f.binding().equals(delegate.binding())), source);
        assertTrue(map.contains("/List.ceylon\t82\t"), map);
        record SliceLines(int refinement, int backingRange, int empty, int nativeArray) {}
        for (var slice : List.of(new SliceLines(136, 141, 118, 173), new SliceLines(148, 153, 114, 175),
                new SliceLines(108, 116, 106, 177))) {
            var implementation = original.stream().filter(f -> f.location().source().endsWith("/ArraySequence.ceylon")
                    && f.location().line() == slice.refinement()).findFirst().orElseThrow();
            assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/Empty.ceylon")
                    && f.binding().equals(implementation.binding()) && f.bodyKind() == ScalarIr.BodyKind.IMPLEMENTED));
            assertTrue(map.contains("/ArraySequence.ceylon\t" + slice.backingRange() + "\t"), map);
            assertTrue(map.contains("/Empty.ceylon\t" + slice.empty() + "\t"), map);
            assertTrue(map.contains("/Array.ceylon\t" + slice.nativeArray() + "\t"), map);
        }
        for (int line : List.of(110, 113)) assertTrue(map.contains("/ArraySequence.ceylon\t" + line + "\t"), map);
        assertTrue(map.contains("/Sequence.ceylon\t68\t"), map);
        assertTrue(map.contains("/Empty.ceylon\t67\t"), map);
        for (int line : List.of(81, 89)) assertTrue(map.contains("/Sequential.ceylon\t" + line + "\t"), map);
        for (int line : List.of(235, 238)) assertTrue(map.contains("/Empty.ceylon\t" + line + "\t"), map);
        for (int line : List.of(420, 422, 424, 441, 442, 444))
            assertTrue(map.contains("/List.ceylon\t" + line + "\t"), "List.ceylon line " + line + "\n" + map);
        for (int line : List.of(246, 250))
            assertTrue(map.contains("/Empty.ceylon\t" + line + "\t"), map);
        for (int line : List.of(403, 404, 405, 406))
            assertTrue(map.contains("/List.ceylon\t" + line + "\t"), "List.ceylon line " + line + "\n" + map);
        assertTrue(map.contains("/Empty.ceylon\t242\t"), map);
        var sort = original.stream().filter(f -> f.location().source().endsWith("/ArraySequence.ceylon")
                && f.location().line() == 100).findFirst().orElseThrow();
        assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/Empty.ceylon")
                && f.location().line() == 175 && f.binding().equals(sort.binding())
                && f.parameters().getFirst().type().equals(sort.parameters().getFirst().type())));
        assertTrue(original.stream().anyMatch(f -> f.bodyKind() == ScalarIr.BodyKind.ABSTRACT
                && f.binding().equals(sort.binding()) && f.parameters().getFirst().type().equals(sort.parameters().getFirst().type())));
        assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/Sequence.ceylon")
                && f.location().line() == 146 && f.binding().equals(sort.binding())
                && f.parameters().getFirst().type().equals(sort.parameters().getFirst().type())));
        assertTrue(map.contains("/ArraySequence.ceylon\t103\t"), map);
        assertTrue(map.contains("/ArraySequence.ceylon\t104\t"), map);
        assertTrue(map.contains("/Array.ceylon\t285\t"), map);
        assertTrue(map.contains("/Comparison.ceylon\t"), map);
        var indexProducer = ir[0].producers().stream()
                .filter(p -> p.location().source().endsWith("/List.ceylon") && p.location().line() == 403).findFirst().orElseThrow();
        assertEquals(ScalarIr.ProducerSource.OWNED_INDEXES, indexProducer.source());
        assertInstanceOf(ScalarIr.MemberCall.class, indexProducer.initialization());
        assertEquals(ScalarIr.Kind.INTEGER, indexProducer.element().type());
        assertNotNull(indexProducer.presence());
        assertNotNull(indexProducer.guard());
        record TrimLines(int range, int span, int wrapper, int empty, boolean ascending) {}
        for (var trim : List.of(new TrimLines(505, 508, 114, 256, true),
                new TrimLines(528, 531, 125, 259, false))) {
            var list = original.stream().filter(f -> f.location().source().endsWith("/List.ceylon")
                    && f.body().stream().flatMap(s -> s.body().stream())
                        .anyMatch(s -> s.span() != null && s.location().line() == trim.range())).findFirst().orElseThrow();
            var loop = list.body().getFirst().body().getLast().span();
            assertEquals(trim.ascending(), loop.ascending());
            assertTrue(loop.first() instanceof ScalarIr.LocalRead || loop.last() instanceof ScalarIr.LocalRead);
            var wrapper = original.stream().filter(f -> f.location().source().endsWith("/Sequential.ceylon")
                    && f.body().stream().anyMatch(s -> s.location().line() == trim.wrapper())).findFirst().orElseThrow();
            var sequence = assertInstanceOf(ScalarIr.MemberCall.class, wrapper.body().getFirst().expression());
            var listCall = assertInstanceOf(ScalarIr.MemberCall.class, sequence.receiver());
            assertEquals(list.binding(), listCall.binding());
            assertNotEquals(wrapper.binding(), listCall.binding());
            assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/Empty.ceylon")
                    && f.binding().equals(wrapper.binding()) && f.body().getFirst().expression() instanceof ScalarIr.ThisExpr));
            for (int line : List.of(trim.range(), trim.span())) assertTrue(map.contains("/List.ceylon\t" + line + "\t"), map);
            assertTrue(map.contains("/Sequential.ceylon\t" + trim.wrapper() + "\t"), map);
            assertTrue(map.contains("/Empty.ceylon\t" + trim.empty() + "\t"), map);
        }
        var twoEnded = original.stream().filter(f -> f.location().source().endsWith("/List.ceylon")
                && f.body().stream().flatMap(s -> s.body().stream()).filter(s -> s.span() != null).count() == 2)
                .findFirst().orElseThrow();
        var scans = twoEnded.body().getFirst().body().stream().filter(s -> s.span() != null).toList();
        assertEquals(List.of(true, false), scans.stream().map(s -> s.span().ascending()).toList());
        for (var scan : scans) {
            assertTrue(scan.loop().tracksExhaustion);
            assertEquals("return", scan.alternative().getFirst().operation());
            var branch = scan.body().getFirst().body().getFirst().body();
            assertEquals(List.of("assign", "break"), branch.stream().map(ScalarIr.Statement::operation).toList());
            assertSame(scan.loop(), branch.getLast().loop());
        }
        var trimWrapper = original.stream().filter(f -> f.location().source().endsWith("/Sequential.ceylon")
                && f.body().stream().anyMatch(s -> s.location().line() == 103)).findFirst().orElseThrow();
        var trimSequence = assertInstanceOf(ScalarIr.MemberCall.class, trimWrapper.body().getFirst().expression());
        assertEquals(twoEnded.binding(), assertInstanceOf(ScalarIr.MemberCall.class, trimSequence.receiver()).binding());
        for (int line : List.of(465, 468, 469, 473, 475, 478, 479, 483, 485))
            assertTrue(map.contains("/List.ceylon\t" + line + "\t"), map);
        assertTrue(map.contains("/Empty.ceylon\t253\t"), map);
        var span = original.stream().filter(f -> f.location().source().endsWith("/ArraySequence.ceylon")
                && f.location().line() == 120).findFirst().orElseThrow();
        assertEquals(2, span.parameters().size());
        assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/Empty.ceylon")
                && f.binding().equals(span.binding()) && f.bodyKind() == ScalarIr.BodyKind.IMPLEMENTED));
        assertTrue(map.contains("/Empty.ceylon\t110\t"), map);
        assertTrue(map.contains("/Array.ceylon\t171\t"), map);
        for (int line : List.of(124, 126, 130, 132)) assertTrue(map.contains("/ArraySequence.ceylon\t" + line + "\t"), map);
        record PositionLines(int list, int expression, int empty) {}
        for (var position : List.of(new PositionLines(123, 126, 38), new PositionLines(92, 100, 29))) {
            var implementation = original.stream().filter(f -> f.location().source().endsWith("/List.ceylon")
                    && f.location().line() == position.list()).findFirst().orElseThrow();
            assertEquals(ScalarIr.BodyKind.OVERRIDABLE, implementation.bodyKind());
            assertTrue(original.stream().anyMatch(f -> f.location().source().endsWith("/Empty.ceylon")
                    && f.binding().equals(implementation.binding()) && f.bodyKind() == ScalarIr.BodyKind.IMPLEMENTED));
            assertTrue(map.contains("/List.ceylon\t" + position.expression() + "\t"), map);
            assertTrue(map.contains("/Empty.ceylon\t" + position.empty() + "\t"), map);
        }
        for(int line:List.of(528,529))assertTrue(map.contains("/Iterable.ceylon\t"+line+"\t"),map);
        assertTrue(map.contains("/Iterable.ceylon\t197\t"),map);
        for(int line:List.of(199,208,209,216,225,226,233,238,242,249,255,262,272,295,296,298,299,302,379,409,445,477,534,567,568,569,570,571,573,576,578,651,667,674,691,1226,1228,1241))
            assertTrue(map.contains("/Iterable.ceylon\t"+line+"\t"),map);
        var pinnedProducers=ir[0].producers().stream().filter(p->p.location().source().endsWith("/Iterable.ceylon")).toList();
        assertTrue(ir[0].listedProducers().stream().anyMatch(p->p.ownerCapture() && p.values().size()==3));
        assertEquals(List.of(409,477,1241),pinnedProducers.stream().map(p->p.location().line()).sorted().toList());
        var filter=pinnedProducers.stream().filter(p->p.location().line()==477).findFirst().orElseThrow();
        assertTrue(filter.ownerCapture());assertNotNull(filter.guard());
        assertEquals(477,filter.guard().location().line());assertEquals(477,filter.yielded().location().line());
        assertEquals(ScalarIr.Kind.ERASED,filter.element().type());
        var projection=pinnedProducers.stream().filter(p->p.location().line()==409).findFirst().orElseThrow();
        assertTrue(projection.ownerCapture());assertNull(projection.guard());
        assertEquals(409,projection.yielded().location().line());
        assertEquals(ScalarIr.Kind.ERASED,projection.sourceApplication().arguments().getFirst().carrier());
        assertInstanceOf(ScalarIr.Variable.class,projection.resultApplication().arguments().getFirst().carrier());
        assertEquals(ScalarIr.StreamAbsence.OPEN,projection.sourceApplication().streamAbsence());
        assertEquals(ScalarIr.StreamAbsence.OPEN,projection.resultApplication().streamAbsence());
        var coalesced=pinnedProducers.stream().filter(p->p.location().line()==1241).findFirst().orElseThrow();
        assertTrue(coalesced.ownerCapture());assertNull(coalesced.guard());assertNotNull(coalesced.presence());
        assertEquals(1241,coalesced.initialization().location().line());
        assertEquals(1241,coalesced.recovery().location().line());
        assertEquals(1241,coalesced.presence().value().location().line());
        assertEquals(1241,coalesced.yielded().location().line());
        assertEquals(ScalarIr.Kind.ERASED,coalesced.presence().view());
        assertFalse(coalesced.sourceApplication().arguments().getFirst().presentStreamElement());
        assertTrue(coalesced.resultApplication().arguments().getFirst().presentStreamElement());
        var nullableProducer=ir[0].producers().stream().filter(p->p.presence()!=null
            && p.element().type() instanceof ScalarIr.OptionalValue).findFirst().orElseThrow();
        var optionalInteger=new ScalarIr.OptionalValue(ScalarIr.Kind.INTEGER);
        assertEquals(optionalInteger,nullableProducer.recovery().type());
        assertEquals(optionalInteger,nullableProducer.presence().value().type());
        assertEquals(ScalarIr.Kind.INTEGER,nullableProducer.presence().view());
        assertEquals(new ScalarIr.NextResult(ScalarIr.Kind.INTEGER),nullableProducer.yielded().type());
        assertEquals(1,original.stream().filter(f->f.location().source().endsWith("/Iterable.ceylon") && f.location().line()==379).count());
        assertTrue(ir[0].producers().stream().anyMatch(p->p.guard()==null));
        assertTrue(ir[0].producers().stream().anyMatch(p->!p.sourceApplication().arguments().equals(p.resultApplication().arguments())));
        assertTrue(ir[0].producers().stream().allMatch(p->p.initialization() instanceof ScalarIr.MemberCall || p.initialization() instanceof ScalarIr.RegionExpr));
        assertTrue(ir[0].closures().stream().anyMatch(c->c.location().source().endsWith("/Iterable.ceylon") && c.location().line()==197));
        var isolated=CeylonJvmCompiler.compile(List.of(new SourceUnit(VerifiedStreamUnit.RESOURCES.getFirst().source(),"","""
            import ceylon.language { Cursor=Iterator }
            Cursor<String> keep(Cursor<String> cursor)=>cursor;
            Integer|Finished stop()=>finished;
            shared void run(){if(is Finished end=stop()){print(end===finished);}}
            """)),new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("iterator-only")),app->{ir[0]=app;return new JavaEmitter().emit(app);},stage->{});
        var isolatedClasses=objects.helper.classes(isolated);
        var isolatedRun=objects.helper.tool("java","--limit-modules","java.base","-cp",isolatedClasses.toString(),isolated.mainClass());
        assertEquals(0,isolatedRun.exit(),isolatedRun.output());assertEquals("true\n",isolatedRun.output());
        assertTrue(ir[0].boxes().isEmpty());assertTrue(ir[0].producers().isEmpty());
        var isolatedMap=Files.readString(isolatedClasses.getParent().resolve("source-map.tsv"));
        assertFalse(isolatedMap.contains("/Iterable.ceylon\t"),isolatedMap);
        assertTrue(isolatedMap.contains("user:"+VerifiedStreamUnit.RESOURCES.getFirst().source()),isolatedMap);

        var control=CeylonJvmCompiler.compile(List.of(new SourceUnit("control.ceylon","","""
            class Cursor() satisfies Iterator<Integer>{shared actual Integer|Finished next()=>finished;}
            class Values() satisfies {Integer*}{shared actual Iterator<Integer> iterator()=>Cursor();}
            class Lookalike({Integer*} source){
                shared {String*} map(String(Integer) projection)=>{for(n in source) projection(n)};
                shared Boolean longerThan(Integer n)=>false;
                shared Boolean shorterThan(Integer n)=>true;
                shared Integer coalesced=>41;
                shared T reduce<T>(T input)=>input;
                shared T defaultNullElements<T>(T input)=>input;
            }
            shared void run(){
                value v=Values().filter((Integer n)=>n>0);
                print(v.fold(0,(Integer a,Integer n)=>a+n));
                value other=Lookalike(v);print(other.map((Integer n)=>n.string).size);
                print(other.longerThan(0));print(other.shorterThan(0));
                print(other.coalesced);print(other.reduce("unrelated reduce"));
                print(other.defaultNullElements("unrelated replacement"));
            }
            """)),new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("existing-streams")),app->{ir[0]=app;return new JavaEmitter().emit(app);},stage->{});
        var controlClasses=objects.helper.classes(control);
        var controlRun=objects.helper.tool("java","--limit-modules","java.base","-cp",controlClasses.toString(),control.mainClass());
        assertEquals(0,controlRun.exit(),controlRun.output());
        assertEquals("0\n0\nfalse\ntrue\n41\nunrelated reduce\nunrelated replacement\n",controlRun.output());
        var defaults=ir[0].objects().stream().flatMap(o->o.members().stream())
            .filter(f->f.location().source().endsWith("/Iterable.ceylon") && f.bodyKind()!=ScalarIr.BodyKind.ABSTRACT).toList();
        assertEquals(8,defaults.size());
        assertTrue(defaults.stream().noneMatch(f->List.of(199,216,233,249,262,379,534,651,674,1226,1228).contains(f.location().line())));
        assertEquals(List.of(477),ir[0].producers().stream().filter(p->p.location().source().endsWith("/Iterable.ceylon")).map(p->p.location().line()).toList());
    }

    @Test void comprehensionAdmissionRejectsUnusedUnsupportedFormsBeforeEmission() throws Exception {
        RejectionBatch.reject(temp.resolve("shape"),List.of(
            "void unused({Integer*} xs){value c={for(x in xs) for(y in xs) x+y};}",
            "void unused({Integer*} xs){value c={for(x in xs) if(x>0) if(x<3) x};}",
            "void unused({String?*} xs){value c={for(x in xs) if(!exists x) \"absent\"};}",
            "void unused({String?*} xs){value c={for(x in xs) if(is String x) x};}",
            "void unused({String?*} xs){value c={for(x in xs) if(exists x, x==\"x\") x};}",
            "void unused({Integer*} xs){value c={for(x in xs) if(x>0,x<3) x};}",
            "void unused({Integer*} input){{Integer*} spread={1,*input};}"
        ),d->d.origin()==Diagnostic.Origin.UNSUPPORTED);
        RejectionBatch.reject(temp.resolve("domains"),List.of(
            "void unused(){{Integer?*} widened={1,2};}",
            "void unused(){print({1,2}.size);}",
            "void unused({Integer*} xs){variable Integer offset=1;value c={for(x in xs) x+offset};}",
            "void unused({Integer*} xs){variable Integer offset=1;value c={for(x in xs) if(x>offset) x};}",
            "void unused({Integer*} xs){variable {Integer*} source=xs;value c={for(x in source) x};}",
            "void unused({Integer*} xs){value c={for(x in xs) {for(y in xs) y}};}",
            "void unused({Integer*} xs){value c={for(x in xs) xs};}",
            "void unused({Integer*} xs){value c={for(x in xs) if(x>0) then x else null};}",
            "void unused({Integer*} xs){{String?*} widened=xs.map((Integer x)=>x.string);}",
            "void unused({String*} xs){value c={for(x in xs) x};{String?*} wider=c;}",
            "void unused({String*} xs){value c={for(x in xs) x};value f=()=>c;{String?*} wider=f();}",
            "void unused({Integer+} xs){value c={for(x in xs) x};}"
        ),d->d.origin()==Diagnostic.Origin.UNSUPPORTED);
    }

    @Test void nestedStreamCovarianceFailsBeforeEmission() throws Exception {
        RejectionBatch.reject(temp.resolve("nested-variance"),List.of(
            """
            class Box<T>(shared T item) {}
            void unused(Box<{Integer+}> input) { Box<out {Integer?+}> wider=input; }
            """,
            """
            interface Source<out T> { shared formal T item; }
            class Values(shared actual {Integer+} item) satisfies Source<{Integer+}> {}
            Source<{Integer?+}> wider(Values source) => source;
            """,
            """
            class Box<T>(shared T item) {}
            void unused(Box<Box<{Integer+}>> input) { Box<out Box<out {Integer?+}>> wider=input; }
            """,
            """
            class Sink<T>() { shared void put(T item) {} }
            interface Source<out T> { shared formal T item; }
            class Values(shared actual {Integer+} item) satisfies Source<{Integer+}> {}
            void unused(Sink<Source<{Integer?+}>> input) { Sink<in Values> narrower=input; }
            """
        ),d->d.origin()==Diagnostic.Origin.UNSUPPORTED && d.message().contains("Nested stream transport"));
        RejectionBatch.reject(temp.resolve("substituted-inputs"),List.of(
            """
            class Box<T>(shared T item) {}
            void unused({Integer+} input) { Box<{Integer?+}>(input); }
            """,
            """
            class Sink<T>() { shared void put(T item) {} }
            void unused(Sink<{Integer?+}> sink,{Integer+} input) { sink.put(input); }
            """
        ),d->d.origin()==Diagnostic.Origin.UNSUPPORTED && d.message().contains("exactly matching"));
    }
    @Test void ordinaryGenericMembersAndAlphaRenamedOverrides() throws Exception {
        objects.execute("""
            interface Accumulator {
                shared default Result combine<Result>(Result initial,Integer next,
                    Result accumulating(Result partial,Integer element))=>accumulating(initial,next);
            }
            interface ValueAccumulator {
                shared default T combine<T>(T initial,Integer next,T(T,Integer) accumulating)=>accumulating(initial,next);
                shared default T change<T>(T initial,T(T) callback)=>callback(initial);
            }
            class ValueDefault() satisfies ValueAccumulator {}
            class ValueActual() satisfies ValueAccumulator {
                shared actual Answer combine<Answer>(Answer initial,Integer next,
                    Answer accumulating(Answer partial,Integer element))=>initial;
            }
            class DefaultAccumulator() satisfies Accumulator {}
            class IdentityAccumulator() satisfies Accumulator {
                shared actual Answer combine<Answer>(Answer initial,Integer next,
                    Answer accumulating(Answer partial,Integer element))=>initial;
            }
            class InlineActual() satisfies Accumulator {
                shared actual Answer combine<Answer>(Answer initial,Integer next,Answer(Answer,Integer) accumulating)=>initial;
            }
            Accumulator marked() { print("receiver"); return DefaultAccumulator(); }
            class Empty() satisfies Iterator<Integer> {shared actual Integer|Finished next()=>finished;}
            class Override() satisfies {Integer*} {
                shared actual Iterator<Integer> iterator(){print("bad iterator");return Empty();}
                shared actual Answer fold<Answer>(Answer seed,
                    Answer accumulating(Answer previous,Integer element))=>seed;
            }
            shared void run() {
                value retained=marked().combine<Integer>;
                print(retained(2,3,(Integer a,Integer b)=>a+b));
                Accumulator special=IdentityAccumulator();
                print(special.combine<Integer>(2,3,(Integer a,Integer b)=>a+b));
                print(DefaultAccumulator().combine<String>("v",3,(String a,Integer b)=>a+b.string));
                {Integer*} values=Override();
                print(values.fold(42,(Integer a,Integer b)=>a+b));
                value fold=values.fold<Integer>;print(fold(43,(Integer a,Integer b)=>a+b));
                print(ValueDefault().combine<String>("value",3,(String a,Integer b)=>a+b.string));
                print(ValueDefault().change<Integer>(7,(Integer a)=>a+1));
                ValueAccumulator valueActual=ValueActual();value combine=valueActual.combine<Integer>;
                print(combine(11,9,(Integer a,Integer b)=>a+b));
                Accumulator inlineActual=InlineActual();
                print(inlineActual.combine<String>("inline",8,(String a,Integer b)=>a+b.string));
            }
            ""","receiver\n5\n2\nv3\n42\n43\nvalue3\n8\n11\ninline\n");
    }
    @Test void foldEffectsEmptyIdentityAndRetainedTransport() throws Exception {
        objects.execute("""
            class Cursor(Integer length) satisfies Iterator<Integer> {
                variable Integer i=0;
                shared actual Integer|Finished next(){print("next");if(i>=length){return finished;}return ++i;}
            }
            class Values(Integer length) satisfies {Integer*} {
                shared actual Iterator<Integer> iterator(){print("iterator");return Cursor(length);}
            }
            {Integer*} source(Integer length){print("receiver");return Values(length);}
            Integer initial(){print("initial");return 20;}
            Integer(Integer,Integer) callback(){print("factory");return (Integer a,Integer b){print("callback");return a-b;};}
            Integer(Integer,Integer(Integer,Integer)) keep(Integer(Integer,Integer(Integer,Integer)) f)=>f;
            void invoke(Integer(Integer,Integer(Integer,Integer)) f){print(f(20,callback()));}
            shared void run(){
                print(source(3).fold<Integer>(initial(),callback()));
                print(source(0).fold<Integer>(initial(),callback()));
                print(source(1).fold<Integer>(initial(),callback()));
                value f=keep(source(1).fold<Integer>);value capture=()=>f;
                invoke(capture());invoke(f);
            }
            ""","receiver\ninitial\nfactory\niterator\nnext\ncallback\nnext\ncallback\nnext\ncallback\nnext\n14\nreceiver\ninitial\nfactory\niterator\nnext\n20\nreceiver\ninitial\nfactory\niterator\nnext\ncallback\nnext\n19\nreceiver\nfactory\niterator\nnext\ncallback\nnext\n19\nfactory\niterator\nnext\ncallback\nnext\n19\n");
    }
    @Test void m32OnlyProgramsDoNotSelectFold() throws Exception {
        ScalarIr.Application[] ir={null};
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon","","""
            class Values() satisfies Iterator<Integer>&{Integer*} {
                shared actual Integer|Finished next()=>finished;
                shared actual Iterator<Integer> iterator()=>this;
            }
            shared void run(){print(Values().size);}
            """)),new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("m32-only")),app->{ir[0]=app;return new JavaEmitter().emit(app);},stage->{});
        objects.helper.classes(result);
        assertEquals(6,ir[0].objects().stream().flatMap(o->o.members().stream()).filter(f->f.location().source().endsWith("/Iterable.ceylon") && f.bodyKind()!=ScalarIr.BodyKind.ABSTRACT).count());
        assertTrue(ir[0].producers().isEmpty());
    }
    @Test void demandsOnlyTheCheckedPrivateDefaultsAndTheirDelegates() throws Exception {
        var source = new SourceUnit("test.ceylon", "", """
                class Cursor() satisfies Iterator<Integer> {
                    variable Integer position = 0;
                    shared actual Integer|Finished next() {
                        print("pull");
                        if (++position == 1) { return 7; }
                        return finished;
                    }
                }
                class Values() satisfies {Integer*} {
                    shared actual Iterator<Integer> iterator() => Cursor();
                    shared actual Integer count(Boolean selecting(Integer element)) {
                        print("override");
                        return if (selecting(7)) then 42 else 0;
                    }
                }
                shared void run() {
                    {Integer*} values = Values();
                    print(values.size);
                    print(values.longerThan(0));
                    print(values.longerThan(1));
                }
                """);
        ScalarIr.Application[] lowered = {null};
        var result = CeylonJvmCompiler.compile(List.of(source),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("private-defaults")),
                application -> {
                    lowered[0] = application;
                    return new JavaEmitter().emit(application);
                }, stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("override\n42\npull\ntrue\npull\npull\nfalse\n", run.output());
        var defaults = lowered[0].objects().stream().flatMap(owner -> owner.members().stream())
                .filter(member -> member.bodyKind() != ScalarIr.BodyKind.ABSTRACT
                        && member.location().source().endsWith("/Iterable.ceylon"))
                .map(member -> member.location().line()).sorted().toList();
        assertEquals(List.of(194, 199, 954), defaults);
    }
    @Test void originalFoldExecutes() throws Exception {
        var source="""
class Cursor(Integer length) satisfies Iterator<Integer> {
 variable Integer index=0;
 shared actual Integer|Finished next(){if(index>=length){return finished;}return ++index;}
}
class Numbers(Integer length) satisfies {Integer*} {
 shared actual Iterator<Integer> iterator()=>Cursor(length);
}
shared void run(){
 value numbers=Numbers(3);
 print(numbers.fold<Integer>(0,(Integer total,Integer n)=>total+n));
 print(numbers.fold<String>("seed",(String total,Integer n)=>total+n.string));
 value retained=numbers.fold<Integer>;
 print(retained(10,(Integer total,Integer n)=>total+n));
 print(Numbers(0).fold<Integer>(17,(Integer total,Integer n)=>total+n));
 value nullable=numbers.fold<String?>(null,(String? previous,Integer n)=>n.string);
 if(exists nullable){print(nullable);}
}

            """;
        ScalarIr.Application[] ir={null};
        var result=CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon","",source)),
            new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("fold-only")),app->{ir[0]=app;return new JavaEmitter().emit(app);},stage->{});
        var classes=objects.helper.classes(result);
        var run=objects.helper.tool("java","--limit-modules","java.base","-cp",classes.toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());assertEquals("6\nseed123\n16\n17\n3\n",run.output());
        assertTrue(ir[0].producers().isEmpty());
        assertEquals(5,ir[0].objects().stream().flatMap(o->o.members().stream()).filter(f->f.location().source().endsWith("/Iterable.ceylon") && f.bodyKind()!=ScalarIr.BodyKind.ABSTRACT).count());
    }
    @Test void nullableReferenceResultsNarrowStoreCaptureAndRetain() throws Exception {
        objects.execute("""
            class Item(shared Integer number) {}
            class Cursor(Item item) satisfies Iterator<Item?> {
                variable Integer i=0;
                shared actual Item?|Finished next(){i++;if(i==1){return null;}if(i==2){return item;}return finished;}
            }
            class Items(Item item) satisfies {Item?*} {
                shared actual Iterator<Item?> iterator()=>Cursor(item);
            }
            class Store(shared Iterator<Item?> cursor,shared Item?|Finished result) {}
            Iterator<Item?> marked(Item item){print("receiver");return Cursor(item);}
            Item? echo(Item? item)=>item;
            void guarded(Item?|Finished result,Item expected){if(is Finished result){return;}if(exists result){print(result===expected);}}
            void endGuard(Item?|Finished result){if(!is Finished result){return;}print(result===finished);}
            shared void run(){
                value item=Item(7);value items=Items(item);print(items.empty);print(items.size);
                print(items.count((Item? x)=>true));items.each((Item? x){if(exists x){print(x===item);}else{print("null");}});
                for(x in items){value saved=()=>echo(x);if(exists y=saved()){print(y===item);}else{print("captured null");}}
                value cursor=Cursor(item);value get=marked(item).next;value result=get();value store=Store(cursor,result);
                value stored=store.result;if(is Finished stored){print("bad");}else{if(exists stored){print("bad");}else{print("stored null");}}
                value second=get();if(!is Finished second){if(exists second){value retain=()=>second;print(retain()===item);}}
                value end=get();if(is Finished end){print(end===finished);}else{print("bad");}
                if(!is Finished end){print("bad");}else{print(end===finished);}
                print(get() is Finished);guarded(second,item);endGuard(end);
                while(is Finished stop=get()){print(stop===finished);break;}
                value cursorCapture=()=>cursor;print(cursorCapture().next() is Finished);
            }
            ""","false\n2\n2\nnull\ntrue\ncaptured null\ntrue\nreceiver\nstored null\ntrue\ntrue\ntrue\ntrue\ntrue\ntrue\ntrue\nfalse\n");
    }
    @Test void traceShortCircuitLoopElseAndNestedTransfers() throws Exception {
        objects.execute("""
            class Cursor(Integer length) satisfies Iterator<Boolean> {
                variable Integer i=0;
                shared actual Boolean|Finished next(){print("next");if(i>=length){return finished;}i++;return i==2;}
            }
            class Values(Integer length) satisfies {Boolean*} {
                shared actual Iterator<Boolean> iterator(){print("iterator");return Cursor(length);}
            }
            {Boolean*} source(Integer length){print("source");return Values(length);}
            Boolean callback(Boolean b){print("callback");return b;}
            void returned(){for(b in source(3)){print(b);return;}else{print("bad");}}
            shared void run(){
                print(any(source(3)));print(every(source(3)));
                print(source(3).any(callback));print(source(3).every(callback));
                for(b in source(0)){print("bad");}else{print("empty else");}
                for(b in source(2)){if(!b){continue;}print(b);}else{print("continued else");}
                for(a in source(2)){for(b in source(2)){break;}else{print("bad");}if(a){break;}}else{print("bad");}
                returned();
            }
            ""","source\niterator\nnext\nnext\ntrue\nsource\niterator\nnext\nfalse\nsource\niterator\nnext\ncallback\nnext\ncallback\ntrue\nsource\niterator\nnext\ncallback\nfalse\nsource\niterator\nnext\nempty else\nsource\niterator\nnext\nnext\ntrue\nnext\ncontinued else\nsource\niterator\nnext\nsource\niterator\nnext\nnext\nsource\niterator\nnext\nsource\niterator\nnext\nfalse\n");
    }
    @Test void numericPayloadBitsAndVirtualOverrides() throws Exception {
        objects.execute("""
            class Longs() satisfies Iterator<Integer> & {Integer*} {
                variable Integer i=0;
                shared actual Iterator<Integer> iterator()=>this;
                shared actual Integer|Finished next(){i++;if(i==1){return 9007199254740993;}return finished;}
            }
            class Floats() satisfies Iterator<Float> & {Float*} {
                variable Integer i=0;
                shared actual Iterator<Float> iterator()=>this;
                shared actual Float|Finished next(){i++;if(i==1){return -0.0;}if(i==2){return 0.0/0.0;}return finished;}
            }
            class Bytes() satisfies Iterator<Byte> & {Byte*} {
                variable Integer i=0;
                shared actual Iterator<Byte> iterator()=>this;
                shared actual Byte|Finished next(){i++;if(i==1){return 255.byte;}return finished;}
            }
            class Override() satisfies {Boolean*} {
                shared actual Iterator<Boolean> iterator()=>Empty();
                shared actual Boolean empty=>false;
                shared actual Integer count(Boolean selecting(Boolean b))=>41;
                shared actual Boolean any(Boolean selecting(Boolean b))=>true;
                shared actual Boolean every(Boolean selecting(Boolean b))=>false;
                shared actual void each(void step(Boolean b)){step(true);}
            }
            class Empty() satisfies Iterator<Boolean>{shared actual Boolean|Finished next()=>finished;}
            class Pair() satisfies Iterator<Boolean> & {Boolean*} {
                variable Integer i=0;
                shared actual Iterator<Boolean> iterator()=>this;
                shared actual Boolean|Finished next(){i++;if(i>2){return finished;}return i==2;}
            }
            class NumberResult(){shared Integer|Finished result=>9007199254740993;}
            {Boolean*} marked(){print("marked");return Override();}
            void relay(void step(Boolean b)){step(true);}
            shared void run(){
                for(n in Longs()){print(n);print(n+1);}
                for(f in Floats()){print(f);print(f==f);}
                for(b in Bytes()){print(b.unsigned);}
                {Boolean*} stream=Override();print(stream.empty);print(stream.size);print(stream.count((Boolean b)=>b));
                print(stream.any((Boolean b)=>b));print(stream.every((Boolean b)=>b));stream.each((Boolean b){print(b);});
                value count=marked().count;print(count((Boolean b)=>false));
                value each=marked().each;each((Boolean b){print(b);});
                value factory=marked().iterator;value cursor=factory();value next=cursor.next;print(next() is Finished);
                variable Boolean() first=()=>false;variable Boolean() second=()=>false;
                for(b in Pair()){if(!b){first=()=>b;}else{second=()=>b;}}
                print(first());print(second());
                value left=Pair();value right=Pair();value l=left.next();value r=right.next();
                if(!is Finished l){print(l);}if(!is Finished r){print(r);}
                value get=()=>NumberResult().result;if(!is Finished n=get()){print(n);}
                print(Longs().count((Integer n)=>n==9007199254740993));
                Bytes().each((Byte b){print(b.unsigned);});
                print(Floats().any((Float f)=>f!=f));
                relay((Boolean b){print(b);});relay((Boolean b)=>print(b));
            }
            ""","9007199254740993\n9007199254740994\n-0.0\ntrue\nNaN\nfalse\n255\nfalse\n41\n41\ntrue\nfalse\ntrue\nmarked\n41\nmarked\ntrue\nmarked\ntrue\nfalse\ntrue\nfalse\nfalse\n9007199254740993\n1\n255\ntrue\ntrue\ntrue\n");
    }
    @Test void postGuardReferencesAndScalarConditionalsRetainPayloadViews() throws Exception {
        objects.execute("""
            class Item(shared Integer id) {}
            void visit(Item? item) {
                if(exists item){}else{return;}
                value saved=()=>item;print(saved().id);
            }
            Integer visitExpression(Item? item)=>if(exists item) then item.id else 0;
            Item? reference(Item? item){print("reference");return item;}
            Integer|Finished number(Boolean end){print("number");if(end){return finished;}return 7;}
            Float|Finished floating()=>-0.0;
            Byte|Finished byteValue()=>255.byte;
            Boolean|Finished bit()=>false;
            Integer|Finished emptyInteger()=>finished;
            Float|Finished emptyFloat()=>finished;
            Byte|Finished emptyByte()=>finished;
            class EmptyFloats() satisfies Iterator<Float> & {Float*} {
                shared actual Float|Finished next()=>finished;
                shared actual Iterator<Float> iterator()=>this;
            }
            String?|Finished nextText(Integer state){print("text");if(state==0){return null;}if(state==1){return "ok";}return finished;}
            shared void run(){
                visit(Item(3));visit(null);print(visitExpression(Item(4)));print(visitExpression(null));
                print(if(exists item=reference(Item(9))) then item.id else 0);
                print(if(exists item=reference(null)) then item.id else 0);
                value n=number(false);print(if(!is Finished n) then n else 0);print(if(is Finished n) then 0 else n);
                print(if(!is Finished item=number(true)) then item else 0);
                print(if(is Finished end=number(true)) then end===finished else false);
                print(if(!is Finished valueFloat=floating()) then 1.0/valueFloat else 1.0);
                print(if(!is Finished valueByte=byteValue()) then valueByte.unsigned else 0);
                print(if(!is Finished valueBoolean=bit()) then valueBoolean else true);
                value text0=nextText(0);print(if(is Finished text0) then "end" else if(exists text0) then text0 else "null");
                value text1=nextText(1);print(if(is Finished text1) then "end" else if(exists text1) then text1 else "null");
                value text2=nextText(2);print(if(is Finished text2) then "end" else if(exists text2) then text2 else "null");
                print(if(!is Finished i=emptyInteger()) then i else 0);
                print(if(!is Finished f=emptyFloat()) then f else 0.0);
                print(if(!is Finished b=emptyByte()) then b.unsigned else 0);
                for(f in EmptyFloats()){print("bad");}else{print("empty float");}
            }
            ""","3\n4\n0\nreference\n9\nreference\n0\nnumber\n7\n7\nnumber\n0\nnumber\ntrue\n-Infinity\n255\nfalse\ntext\nnull\ntext\nok\ntext\nend\n0\n0.0\n0\nempty float\n");
    }
    @Test void retainedStreamArgumentsKeepExactLogicalApplications() throws Exception {
        objects.execute("""
            class Texts() satisfies Iterator<String> & {String*} {
                shared actual String|Finished next()=>finished;
                shared actual Iterator<String> iterator()=>this;
            }
            Boolean accept(Iterator<String> cursor)=>cursor.next() is Finished;
            Boolean acceptIterable({String*} stream)=>stream.empty;
            Boolean apply(Boolean(Iterator<String>) callback,Iterator<String> cursor)=>callback(cursor);
            shared void run(){
                value acceptCursor=accept;print(acceptCursor(Texts()));
                value acceptStream=acceptIterable;print(acceptStream(Texts()));
                value lambda=(Iterator<String> cursor)=>cursor.next() is Finished;print(lambda(Texts()));
                print(apply(acceptCursor,Texts()));
            }
            ""","true\ntrue\ntrue\ntrue\n");
    }
    @Test void failuresPropagateAtEachBoundaryAndInfiniteAlgorithmsStop() throws Exception {
        var dependency=temp.resolve("dependency");
        objects.helper.javac(dependency,"demo.StreamFailure","""
            package demo;
            public final class StreamFailure {
                public static void hit(String name) {
                    System.out.println(name);
                    if(name.equals(System.getProperty("fail"))) throw new IllegalStateException(name,new ArithmeticException("cause"));
                }
                public static long mode(){return Long.parseLong(System.getProperty("mode","0"));}
                public static void step(long index){if(index>2)throw new ArithmeticException("forbidden next");}
            }
            """);
        var result=objects.helper.compile("""
            import demo { StreamFailure }
            class Cursor() satisfies Iterator<Boolean> {
                shared actual Boolean|Finished next(){StreamFailure.hit("next");return true;}
            }
            class Values() satisfies {Boolean*} {
                shared actual Iterator<Boolean> iterator(){StreamFailure.hit("iterator");return Cursor();}
            }
            {Boolean*} source(){StreamFailure.hit("source");return Values();}
            void callback(Boolean b){StreamFailure.hit("callback");}
            Boolean guard(Boolean b){StreamFailure.hit("guard");return b;}
            Boolean yielded(Boolean b){StreamFailure.hit("yield");return b;}
            Boolean predicate(Boolean b){StreamFailure.hit("predicate");return b;}
            Boolean(Boolean) mapper(){StreamFailure.hit("mapper factory");return (Boolean b){StreamFailure.hit("mapper");return b;};}
            class OptionalCursor() satisfies Iterator<Integer?> {
                variable Integer i=0;
                shared actual Integer?|Finished next(){
                    StreamFailure.hit("next");i++;
                    if(i==1){return null;}if(i==2){return 2;}return finished;
                }
            }
            class OptionalValues() satisfies {Integer?*} {
                shared actual Iterator<Integer?> iterator(){StreamFailure.hit("iterator");return OptionalCursor();}
            }
            class FailingArrayCursor() satisfies Iterator<Integer> {
                variable Boolean first = true;
                shared actual Integer|Finished next() {
                    if (first) {first=false;StreamFailure.hit("first array pull");return 23;}
                    StreamFailure.hit("second array pull");return finished;
                }
            }
            class FailingArrayInput() satisfies {Integer*} {
                shared actual Iterator<Integer> iterator(){StreamFailure.hit("array iterator");return FailingArrayCursor();}
            }
            {Integer*} arraySource(){StreamFailure.hit("array source");return FailingArrayInput();}
            Boolean sequencePredicate(Integer n) {
                print(n);
                if(n==1) { StreamFailure.hit("sequence predicate"); }
                return false;
            }
            Boolean failingIndexPredicate(Integer n) {
                print(n);
                if(n==7) { StreamFailure.hit("index predicate"); }
                return false;
            }
            Boolean failingTrimPredicate(Integer n) {
                print(n);
                if(n==7) { StreamFailure.hit("trim predicate"); }
                return true;
            }
            Boolean failingSecondTrimPredicate(Integer n) {
                print(n);
                if(n==9) { StreamFailure.hit("second trim predicate"); }
                return n==0;
            }
            {Integer?*} optionalSource(){StreamFailure.hit("source");return OptionalValues();}
            Array<Integer> collectSource() { StreamFailure.hit("collect receiver"); return Array({2,1,0}); }
            {Integer+} collectStreamSource() { StreamFailure.hit("collect stream receiver"); return {2,1,0}; }
            String(Integer) collectCallback() {
                StreamFailure.hit("collect factory");
                return (Integer n) {
                    print(n);
                    if (n==1) { StreamFailure.hit("collect callback"); }
                    return n.string;
                };
            }
            String failingViewCollect(Integer? n) {
                if (exists n) {
                    print(n);
                    if (n==4) { StreamFailure.hit("view collect callback"); }
                } else { print("null"); }
                return "value";
            }
            Integer? presence(Integer? n){StreamFailure.hit("presence");return n;}
            Integer optionalYield(Integer n){StreamFailure.hit("yield");return n*10;}
            Integer bound(){StreamFailure.hit("bound");return 1;}
            Integer item(String name){StreamFailure.hit(name);return 5;}
            String fallback(){StreamFailure.hit("fallback");return "missing";}
            String(Boolean|String,Boolean) reducer(){
                StreamFailure.hit("reducer factory");
                return (Boolean|String partial,Boolean b){StreamFailure.hit("reducer");return "result";};
            }
            class Infinite() satisfies Iterator<Boolean> & {Boolean*} {
                variable Integer i=0;
                shared actual Iterator<Boolean> iterator()=>this;
                shared actual Boolean|Finished next(){i++;StreamFailure.step(i);return i==2;}
            }
            class BrokenCursor() satisfies Iterator<String?> {
                shared actual String?|Finished next(){print("broken pull");return finished;}
            }
            interface BrokenSource satisfies {String?+} {}
            class Broken() satisfies BrokenSource {
                shared actual Iterator<String?> iterator(){print("broken iterator");return BrokenCursor();}
            }
            String? mapBroken(String? item){print("bad mapper");return item;}
            String?[] widenedProjection({String?*} stream) {
                value project=stream.map<String?>;
                value mapped=project(mapBroken);
                print("broken projection");
                return mapped.sequence();
            }
            String? reduceBroken(String? partial,String? item){print("bad reducer");return item;}
            shared void run(){
                value mode=StreamFailure.mode();
                if(mode==0){source().each(callback);print("bad");}
                if(mode==24){value array=Array(arraySource());print("bad");print(array.size);}
                if(mode==25){
                    {Integer?*} items={1,null,2};
                    {Integer?*} saved=Array(items).sequence();
                    saved.findLast(sequencePredicate);
                    print("bad");
                }
                if(mode==28){value snapshot=arraySource().sequence();print("bad");print(snapshot.size);}
                if(mode==29){value snapshot=arraySource().select(sequencePredicate);print("bad");print(snapshot.size);}
                if(mode==30){value snapshot={2,1,0}.select(sequencePredicate);print("bad");print(snapshot.size);}
                if(mode==31){value snapshot=collectSource().collect(collectCallback());print("bad");print(snapshot.size);}
                if(mode==32){value project=collectSource().sequence().collect<String>;project(collectCallback());print("bad");}
                if(mode==33){value project=empty.collect<String>;project(collectCallback());print("bad");}
                if(mode==36){collectStreamSource().collect(collectCallback());print("bad");}
                if(mode==37){
                    value project=collectStreamSource().collect<String>;
                    print("bound stream collect");
                    (project)(collectCallback());
                    print("bad");
                }
                if(mode==38 || mode==39){
                    [Integer?+] saved={null,4,7,9,null}.sequence();
                    if(mode==38){saved.firstIndexWhere(failingIndexPredicate);}
                    else {
                        value last=saved.lastIndexWhere;
                        (last)(failingIndexPredicate);
                    }
                    print("bad");
                }
                if(mode==40){
                    [Integer?+] saved={null,4,7,9,null}.sequence();
                    value indexes=saved.indexesWhere(failingIndexPredicate);
                    print("indexes created");
                    value cursor=indexes.iterator();
                    print("indexes opened");
                    cursor.next();
                    print("bad");
                }
                if(mode==41 || mode==42){
                    [Integer?+] saved={null,4,7,9,null}.sequence();
                    if(mode==41){saved.trimLeading(failingTrimPredicate);}
                    else {
                        value trim=saved.trimTrailing;
                        print("bound trim");
                        (trim)(failingTrimPredicate);
                    }
                    print("bad");
                }
                if(mode==43){
                    [Integer?+] saved={null,0,4,null,7,9,null}.sequence();
                    value trim=saved.trim;
                    print("bound two-ended trim");
                    (trim)(failingSecondTrimPredicate);
                    print("bad");
                }
                if(mode==44){
                    value view={9,0,4,null,7,0,8}.sequence().rest.exceptLast.reversed;
                    print("view ready");
                    value saved=view.collect(failingViewCollect);
                    print("bad");
                }
                if(mode==1){print(any(Infinite()));print(every(Infinite()));}
                if(mode==2){print(Infinite().any((Boolean b)=>b));print(Infinite().every((Boolean b)=>b));}
                if(mode==3){for(b in Infinite()){print(b);break;}else{print("bad");}}
                if(mode==5){value c={for(b in source()) if(guard(b)) yielded(b)};print("constructed");value cursor=c.iterator();print("initialized");cursor.next();print("bad");}
                if(mode==6){value c=source().filter(predicate);print("filtered");value cursor=c.iterator();print("initialized");cursor.next();print("bad");}
                if(mode==7){print(Infinite().filter((Boolean b)=>b).any((Boolean b)=>b));print(Infinite().filter((Boolean b)=>!b).every((Boolean b)=>b));}
                if(mode==8){for(b in {for(b in Infinite()) if(b) b}){print(b);break;}}
                if(mode==9){value c=source().map<Boolean>(mapper());print("mapped");value cursor=c.iterator();print("initialized");cursor.next();print("bad");}
                if(mode==10){print(source().longerThan(bound()));print("bad");}
                if(mode==11){print(source().shorterThan(bound()));print("bad");}
                if(mode==12){print(Infinite().longerThan(1));print(Infinite().shorterThan(2));print(Infinite().map((Boolean b)=>!b).any((Boolean b)=>b));}
                if(mode==13){print(source().longerThan(-1));print(source().shorterThan(0));}
                if(mode==14){value c={for(n in optionalSource()) if(exists present=presence(n)) optionalYield(present)};
                    print("constructed");value cursor=c.iterator();print("initialized");if(!is Finished n=cursor.next()){print(n);}print("after pull");}
                if(mode==15){source().reduce<String>(reducer());print("bad");}
                if(mode==16){
                    {Integer?+} input={item("first"),null,item("failure"),item("later")};
                    {Integer?*} widened=input;
                    value filled=widened.defaultNullElements(fallback());print("constructed");
                    value cursor=filled.iterator();print("initialized");
                    cursor.next();cursor.next();cursor.next();cursor.next();print("bad");
                }
                if(mode>=17){
                    {String?*} widened=Broken();
                    if(mode==17){print(Broken().first else "bad");}
                    if(mode==18){print(widened.first else "bad");}
                    if(mode==19){print(widened.reduce<String?>(reduceBroken) else "bad");}
                    if(mode==20){
                        value map=widened.map<String?>;
                        value mapped=map(mapBroken).map<String?>(mapBroken);
                        print("mapped");
                        print(mapped.first else "bad");
                    }
                    if(mode==21){print(widened.defaultNullElements("fallback").first else "bad");}
                    if(mode==22){print(Broken().reduce<String?>(reduceBroken) else "bad");}
                    if(mode==23){
                        value reduce=Broken().reduce<String?>;
                        print("retained broken reduce");
                        print(reduce(reduceBroken) else "bad");
                    }
                    if(mode==26){print(Broken().sequence().size);print("bad");}
                    if(mode==27){print(widened.sequence().size);print("bad");}
                    if(mode==34){
                        value mapped=Broken().map(mapBroken);
                        print("broken projection");
                        [String?+] snapshot=mapped.sequence();
                        print(snapshot.size);
                    }
                    if(mode==35){print(widenedProjection(Broken()).size);}
                }
                if(mode==4){print(source().fold<Integer>(0,(Integer a,Boolean b){StreamFailure.hit("callback");return a+1;}));print("bad");}
            }
            """,dependency);
        var classes=objects.helper.classes(result);String cp=classes+java.io.File.pathSeparator+dependency;
        for(int mode:List.of(0,4))for(var stage:List.of("source","iterator","next","callback")) {
            var run=objects.helper.tool("java","-Dmode="+mode,"-Dfail="+stage,"-cp",cp,result.mainClass());
            assertNotEquals(0,run.exit(),run.output());
            var prefix=new StringBuilder();for(var point:List.of("source","iterator","next","callback")){prefix.append(point).append("\n");if(point.equals(stage))break;}
            assertTrue(run.output().startsWith(prefix.toString()),run.output());
            assertTrue(run.output().contains("java.lang.IllegalStateException: "+stage),run.output());
            assertTrue(run.output().contains("Caused by: java.lang.ArithmeticException: cause"),run.output());assertFalse(run.output().contains("bad"));
        }
        for(var stage:List.of("source","iterator","next","guard","yield")) {
            var run=objects.helper.tool("java","-Dmode=5","-Dfail="+stage,"-cp",cp,result.mainClass());
            assertNotEquals(0,run.exit(),run.output());
            var prefix=new StringBuilder("constructed\n");
            for(var point:List.of("source","iterator","initialized","next","guard","yield")){prefix.append(point).append("\n");if(point.equals(stage))break;}
            assertTrue(run.output().startsWith(prefix.toString()),run.output());
            assertTrue(run.output().contains("java.lang.IllegalStateException: "+stage),run.output());
            assertTrue(run.output().contains("Caused by: java.lang.ArithmeticException: cause"),run.output());assertFalse(run.output().contains("bad"));
        }
        for(var stage:List.of("source","iterator","next","predicate")) {
            var run=objects.helper.tool("java","-Dmode=6","-Dfail="+stage,"-cp",cp,result.mainClass());
            assertNotEquals(0,run.exit(),run.output());
            var prefix=new StringBuilder();
            for(var point:List.of("source","filtered","iterator","initialized","next","predicate")){prefix.append(point).append("\n");if(point.equals(stage))break;}
            assertTrue(run.output().startsWith(prefix.toString()),run.output());
            assertTrue(run.output().contains("java.lang.IllegalStateException: "+stage),run.output());
            assertTrue(run.output().contains("Caused by: java.lang.ArithmeticException: cause"),run.output());assertFalse(run.output().contains("bad"));
        }
        for(int mode:List.of(1,2,3,7,8)) {
            var run=objects.helper.tool("java","-Dmode="+mode,"-cp",cp,result.mainClass());
            assertEquals(0,run.exit(),run.output());assertEquals(mode==3?"false\n":mode==8?"true\n":"true\nfalse\n",run.output());
        }
        var mapEffects=List.of("source","mapper factory","mapped","iterator","initialized","next","mapper");
        assertStageFailures(result,cp,9,mapEffects,List.of("source","mapper factory","iterator","next","mapper"));
        var boundEffects=List.of("source","bound","iterator","next");
        assertStageFailures(result,cp,10,boundEffects,boundEffects);
        assertStageFailures(result,cp,11,boundEffects,boundEffects);
        var prefix=objects.helper.tool("java","-Dmode=12","-cp",cp,result.mainClass());
        assertEquals(0,prefix.exit(),prefix.output());assertEquals("true\nfalse\ntrue\n",prefix.output());
        var fast=objects.helper.tool("java","-Dmode=13","-Dfail=iterator","-cp",cp,result.mainClass());
        assertEquals(0,fast.exit(),fast.output());assertEquals("source\ntrue\nsource\nfalse\n",fast.output());
        var presenceEffects=List.of("constructed","source","iterator","initialized","next","presence","next","presence","yield");
        assertStageFailures(result,cp,14,presenceEffects,List.of("presence","yield"));
        var successfulPresence=objects.helper.tool("java","-Dmode=14","-cp",cp,result.mainClass());
        assertEquals(0,successfulPresence.exit(),successfulPresence.output());
        assertEquals(String.join("\n",presenceEffects)+"\n20\nafter pull\n",successfulPresence.output());
        // The first pull seeds the accumulator. A failure at the callback must
        // occur after exactly two pulls, with no pull or effect after it.
        var reduction=objects.helper.tool("java","-Dmode=15","-Dfail=reducer","-cp",cp,result.mainClass());
        assertNotEquals(0,reduction.exit(),reduction.output());
        var reductionLines=reduction.output().lines().toList();
        assertEquals(List.of("source","reducer factory","iterator","next","next","reducer"),
            reductionLines.subList(0,6),reduction.output());
        assertTrue(reductionLines.get(6).contains("java.lang.IllegalStateException: reducer"),reduction.output());
        assertTrue(reduction.output().contains("Caused by: java.lang.ArithmeticException: cause"),reduction.output());
        assertFalse(reductionLines.contains("bad"),reduction.output());
        var listedEffects=List.of("fallback","constructed","initialized","first","failure");
        assertStageFailures(result,cp,16,listedEffects,List.of("fallback","failure"));
        for(int mode:List.of(17,18,19,20,21,22,23,26,27,34,35)) {
            var assertion=objects.helper.tool("java","-Dmode="+mode,"-cp",cp,result.mainClass());
            assertNotEquals(0,assertion.exit(),assertion.output());
            var marker=switch(mode) {
                case 20 -> "mapped\n";
                case 23 -> "retained broken reduce\n";
                case 34,35 -> "broken projection\n";
                default -> "";
            };
            var assertionPrefix=marker+"broken iterator\nbroken pull\n";
            var message=switch(mode) {
                case 19,22,23 -> "iterable must be empty";
                case 26,27,34,35 -> "nonempty stream has no elements";
                default -> "iterator for nonempty iterable must produce at";
            };
            assertTrue(assertion.output().startsWith(assertionPrefix+"Exception in thread \"main\" ceylon.language.AssertionError \""+message),assertion.output());
            assertFalse(assertion.output().lines().anyMatch(line->line.startsWith("bad")),assertion.output());
        }
        var map=Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertStageFailures(result,cp,24,List.of("array source","array iterator","first array pull","second array pull"),
                List.of("second array pull"));
        assertStageFailures(result,cp,25,List.of("2","1","sequence predicate"),List.of("sequence predicate"));
        assertStageFailures(result,cp,28,List.of("array source","array iterator","first array pull","second array pull"),
                List.of("second array pull"));
        assertStageFailures(result,cp,29,List.of("array source","array iterator","first array pull","23","second array pull"),
                List.of("second array pull"));
        assertStageFailures(result,cp,30,List.of("2","1","sequence predicate"),List.of("sequence predicate"));
        assertStageFailures(result,cp,31,List.of("collect receiver","collect factory","2","1","collect callback"),List.of("collect callback"));
        assertStageFailures(result,cp,32,List.of("collect receiver","collect factory","2","1","collect callback"),List.of("collect callback"));
        assertStageFailures(result,cp,33,List.of("collect factory"),List.of("collect factory"));
        assertStageFailures(result,cp,36,List.of("collect stream receiver","collect factory","2","1","collect callback"),List.of("collect callback"));
        assertStageFailures(result,cp,37,List.of("collect stream receiver","bound stream collect","collect factory","2","1","collect callback"),List.of("collect callback"));
        assertStageFailures(result,cp,38,List.of("4","7","index predicate"),List.of("index predicate"));
        assertStageFailures(result,cp,39,List.of("9","7","index predicate"),List.of("index predicate"));
        assertStageFailures(result,cp,40,List.of("indexes created","indexes opened","4","7","index predicate"),List.of("index predicate"));
        assertStageFailures(result,cp,41,List.of("4","7","trim predicate"),List.of("trim predicate"));
        assertStageFailures(result,cp,42,List.of("bound trim","9","7","trim predicate"),List.of("trim predicate"));
        assertStageFailures(result,cp,43,List.of("bound two-ended trim","0","4","9","second trim predicate"),List.of("second trim predicate"));
        assertStageFailures(result,cp,44,List.of("view ready","0","7","null","4","view collect callback"),List.of("view collect callback"));
        assertTrue(map.contains("/Iterable.ceylon\t374\t"),map);
        assertTrue(map.contains("test.ceylon\t"),map);
    }
    @Test void malformedProtocolRefinementsAndArgumentsRemainFrontendErrors() throws Exception {
        RejectionBatch.reject(temp.resolve("frontend"),List.of(
            "class C() satisfies Iterator<Boolean>{}",
            "interface C{shared default T member<T>(T x,T y)=>if(x==y) then x else y;}",
            "void unused({Integer*} x){x.fold<Integer>(0,(String a,Integer b)=>b);}",
            "interface Parent{shared default T member<T>(T x)=>x;}class C() satisfies Parent{shared actual T member<T>(Integer x)=>x;}",
            "class C() satisfies Iterator<Boolean>{shared actual String next()=>\"bad\";}",
            "class C() satisfies {Boolean*}{shared actual Integer iterator()=>1;}",
            "class C() satisfies Iterator<Boolean>{shared actual Boolean|Finished next()=>1;}",
            "void unused({Integer*} stream){stream.any((String text)=>true);}",
            "void unused({Integer*} stream){stream.map<String>((String text)=>text);}",
            "void unused({Integer+} stream){stream.map<String>((String text)=>text);}",
            "[String+] unused({Integer*} stream)=>stream.map((Integer n)=>n.string).sequence();",
            "void unused({Integer*} stream){stream.reduce<String>((String partial,Integer n)=>partial+n.string);}",
            "void unused({Integer?*} stream){stream.defaultNullElements(null);}",
            "Integer? unused({Integer*} stream)=>stream.getFromFirst(\"index\");",
            "Integer? unused({Integer*} stream)=>stream[0];",
            "Integer? unused(Integer[] xs)=>xs[\"index\"];",
            "Integer? unused(Integer[] xs)=>xs[1_1];",
            "Integer unused({Integer*} stream)=>stream.first;",
            "[Integer+] unused({Integer+} stream)=>stream.select((Integer item)=>true);",
            "void unused({String?*} stream){stream.find((Integer n)=>n>0);}",
            "Boolean unused({Boolean?*} stream)=>any(stream);",
            "{Integer*} unused({Integer?*} stream)=>stream;",
            "{Integer+} unused({Integer*} stream)=>stream;"
        ),d->d.origin()==Diagnostic.Origin.SEMANTIC);
    }

    @Test void eagerSequenceDefaultsDispatchThroughActualProducers() throws Exception {
        var source = new SourceUnit("eager.ceylon", "", """
            class Candidate() satisfies {Integer*} {
                shared actual Iterator<Integer> iterator() { print("unexpected"); return {2}.iterator(); }
                shared actual [Integer+]|[] sequence() { print("actual sequence"); return {7,8}.sequence(); }
            }
            class Choices() satisfies {Integer*} {
                shared actual Iterator<Integer> iterator() { print("unexpected"); return {2}.iterator(); }
                shared actual {Integer*} filter(Boolean keep(Integer n)) { print("actual filter"); return Candidate(); }
            }
            class Projection() satisfies {Integer*} {
                shared actual Iterator<Integer> iterator() { print("unexpected"); return {2}.iterator(); }
                shared actual {Output*} map<Output>(Output convert(Integer n)) {
                    print("actual map");
                    return {convert(23)};
                }
            }
            Boolean(Integer) predicate() {
                print("create predicate");
                return (Integer n) { print("unexpected predicate"); return true; };
            }
            Integer?(Integer) callback() {
                print("create projection");
                return (Integer n) { print(n); return n != 23 then n; };
            }
            Integer[] choose({Integer*} input) => input.select(predicate());
            void count({Integer*} input) { print(input.size); }
            Integer?[] transform({Integer*} input) => input.collect(callback());
            shared void run() {
                count({9,5}.sequence());
                for (n in choose(Choices())) { print(n); }
                value mapped = transform(Projection());
                print("saved");
                for (n in mapped) { print(n else -1); }
                for (n in mapped) { print(n else -1); }
                print(transform([]).empty);
            }
            """);
        var output = temp.resolve("eager-defaults");
        var compiled = CeylonJvmCompiler.compile(List.of(source),
                new JvmCompileOptions(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-Xverify:all",
                "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                2
                create predicate
                actual filter
                actual sequence
                7
                8
                create projection
                actual map
                23
                saved
                -1
                -1
                create projection
                true
                """, run.output());
        var map = Files.readString(output.resolve("source-map.tsv"));
        assertTrue(map.contains("/Iterable.ceylon\t952\t"), map);
        assertTrue(map.contains("/Iterable.ceylon\t936\t"), map);

        RejectionBatch.reject(temp.resolve("missing-projection-refinement"), List.of("""
                Integer[] unknown({Integer*} input) => input.collect((Integer n) => n + 4);
                void use() { value raw = {7,8}.sequence(); unknown(raw); }
                """), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED
                    && d.message().contains("checked executable projection refinement"));
    }

    @Test void originalSelectDemandsBothVirtualDelegates() throws Exception {
        ScalarIr.Application[] lowered = {null};
        var source = new SourceUnit("select.ceylon","", """
            Boolean keep(Integer n) {
                print(n);
                return n > 1;
            }
            shared void run() {
                {Integer+} xs = {1,3,2};
                Integer[] saved = xs.select(keep);
                print("saved");
                print(saved[1] else -1);
                for (x in saved) { print(x); }
            }
            """);
        var result = CeylonJvmCompiler.compile(List.of(source),
                new JvmCompileOptions(new EntryPoint("","run"),temp.resolve("select")),
                app -> {lowered[0] = app; return new JavaEmitter().emit(app);},stage -> {});
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java","--limit-modules","java.base","-cp",classes.toString(),result.mainClass());
        assertEquals(0,run.exit(),run.output());
        assertEquals("1\n3\n2\nsaved\n2\n3\n2\n",run.output());
        var iterable = lowered[0].objects().stream().map(ScalarIr.ObjectType::members)
                .filter(members -> members.stream().anyMatch(function -> function.location().source().endsWith("/Iterable.ceylon")))
                .findFirst().orElseThrow();
        var select = iterable.stream().filter(function -> function.body().stream()
                .anyMatch(statement -> statement.location().line() == 952)).findFirst().orElseThrow();
        assertEquals(ScalarIr.BodyKind.OVERRIDABLE,select.bodyKind());
        var materialize = assertInstanceOf(ScalarIr.MemberCall.class,select.body().getLast().expression());
        assertTrue(iterable.stream().anyMatch(function -> function.binding().equals(materialize.binding())
                && function.bodyKind() == ScalarIr.BodyKind.OVERRIDABLE));
        var filter = assertInstanceOf(ScalarIr.MemberCall.class,materialize.receiver());
        assertTrue(iterable.stream().anyMatch(function -> function.binding().equals(filter.binding())
                && function.bodyKind() == ScalarIr.BodyKind.OVERRIDABLE));
        var nullable = assertInstanceOf(ScalarIr.LocalRead.class,materialize.arguments().getFirst());
        assertEquals(select.parameters().getLast().binding(),nullable.binding());
        assertTrue(lowered[0].producers().stream().anyMatch(producer -> producer.location().source().endsWith("/Iterable.ceylon")
                && producer.location().line() == 477));
        var map = Files.readString(classes.getParent().resolve("source-map.tsv"));
        assertTrue(map.contains("/Iterable.ceylon\t952\t"),map);
        assertTrue(map.contains("/Empty.ceylon\t185\t"),map);
    }
    @Test void unsupportedViewsAndUnusedMembersFailBeforeEmission() throws Exception {
        RejectionBatch.reject(temp.resolve("unsupported"),List.of(
            "void unused(Iterator<Anything> input){}",
            "void unused({Integer*} stream){sequence(stream);}",
            "Array<Integer?> unused({Integer*} input)=>Array<Integer?>(input);",
            "void unused(Array<out Integer> input){}",
            "Array<Integer> unused()=>Array<Integer>.ofSize(2,0);",
            "{Integer*} unused(Array<Integer> array)=>array;",
            "Array<Integer> unused(Array<Integer> array)=>Array(array);",
            "Integer? unused(Array<Integer> array)=>array[0];",
            "Integer? unused(Array<Integer> array)=>array.get(0);",
            "Integer[] unused(Array<Integer> array)=>array.select((Integer n)=>true);",
            "void unused(Array<Integer> array){array[0]=1;}",
            "Character? unused(String text)=>text[0];",
            "void unused({Integer*} x){value f=x.fold;}",
            "void unused({Integer*} x){x.fold<Anything>(null,(Anything a,Integer b)=>a);}",
            "void unused({Integer*} x){value callback=(Integer? a,Integer b)=>b;x.fold<Integer?>(null,callback);}",
            "void unused({Integer*} x){value callback=(String? a,Integer b)=>b.string;x.fold<String?>(null,callback);}",
            "interface C{shared default T member<T,U>(T x)=>x;}",
            "interface C{shared default T member<T>(T x,T(T,Integer,Integer) callback)=>x;}",
            "interface C{shared default T member<T>(T x,T(T,Integer*) callback)=>x;}",
            "interface C{shared default T member<T>(T x) given T satisfies Object =>x;}",
            "interface C{shared default T member<T>(T x)=>this.member<T>(x);}",
            "interface C{shared default T member<T>(T x){value f=this.member<T>;return x;}}",
            "void unused({Integer*} x){value open=x.map;}",
            "void unused({Integer*} x){value callback=(Integer n)=>n;value project=x.map<Integer?>;project(callback);}",
            "void unused({Integer*} x){x.map<Anything>((Integer n)=>n);}",
            "void unused({Integer*} x){value callback=(Integer n)=>n.string;x.map<String?>(callback);}",
            "void unused({Integer*} x){value callback=(Integer n)=>n.string;value project=x.map<String?>;project(callback);}",
            "void unused({String*} x){x.map<String?>((String? text)=>null);}",
            "void unused({String*} x){value project=x.map<String?>;project((String? text)=>null);}",
            "void unused(){value standalone=(Integer n)=>null;}",
            "\\Ifalse|Integer narrow(Boolean pick)=>if(pick) then false else 5;",
            "Integer unused({Integer*} x)=>let ({String?*} widened=x.map<String>((Integer n)=>n.string)) widened.size;",
            "void accept({String?*}(String(Integer)) project){}void unused({Integer*} x){accept(x.map<String>);}",
            "interface C{shared formal {T*} project<T>(T(Integer,Integer) convert);}",
            "interface C{shared formal {T*} project<T>(T convert);}",
            "interface C{shared formal Iterator<T> project<T>(T(Integer) convert);}",
            "interface C{shared formal {T*} project<T>(T(T) convert);}",
            "void unused(Integer|String|Float input){}",
            "void unused(Boolean pick,Boolean ret){print(if(pick) then (if(ret) then false else 5) else \"third\");}",
            "void unused(Iterator<Integer|String|Float> input){}",
            "void unused({Integer|String|Null*} input){input.defaultNullElements<Float>(0.0);}",
            "void unused({Integer|String|Null*} input){value fill=input.defaultNullElements<Float>;}",
            "void unused({Integer|String|Null*} input){input.reduce<Float>((Integer|String|Float|Null a,Integer|String|Null b)=>0.0);}",
            "void unused({Integer*} input){input.reduce<String|Float>((String|Float|Integer a,Integer b)=>b.string);}",
            "void unused({Integer*} input){value step=(Integer|String|Null a,Integer b)=>b.string;input.reduce<String>(step);}",
            "void unused({Integer*} input){input.reduce<Integer?>((Integer|String|Null partial,Integer next)=>null);}",
            "void unused({Integer*} input){value use=input.reduce<Integer?>;use((Integer|String|Null partial,Integer next)=>null);}",
            "void accept(String(Integer|String) f){} String inexact(Integer|String|Null x)=>\"bad\"; void unused(){accept(inexact);}",
            "void unused(String|Integer|Null input){if(is Object input){print(\"wide\");}}",
            "void unused({Integer+} input){input.reduce<String|Float>((String|Float|Integer a,Integer b)=>b.string);}",
            "void unused({Integer+} input){value reduce=input.reduce<String|Float>;}",
            "void unused({Integer+} input){value reduce=input.reduce<Integer?>;reduce((Integer|String|Null a,Integer b)=>null);}",
            "void unused({String?*} input){input.find((String? text)=>true);}",
            "void unused({String?*} input){value search=input.findLast;search((String? text)=>true);}",
            "void unused({String?*} input){String?(Boolean(String?)) widened=input.find;}",
            "{Integer?*} widened({Integer*} input)=>input;",
            "class Cursor() satisfies Iterator<Integer>{shared actual Integer|Finished next()=>finished;} class Values() satisfies {Integer*}{shared actual Iterator<Integer> iterator()=>Cursor();shared actual Values coalesced=>this;}",
            "void unused({Integer+} input){input.find((Integer n)=>n>0);}",
            "class Unrelated(){shared Integer|String|Null first=>\"unrelated\";}",
            "class Unrelated(){shared Integer|String|Null first=\"unrelated\";}",
            "class Unrelated(shared Integer|String|Null first){}",
            "class Cursor() satisfies Iterator<String>{shared actual String|Finished next()=>finished;} class Values() satisfies {String*}{shared actual Iterator<String> iterator()=>Cursor();shared actual String first=>\"narrower\";}",
            "void unused(String? text){if(exists text, text==\"hit\"){print(text);}else{print(\"miss\");}}",
            "void unused(String? text){while(exists text, text==\"hit\"){return;}}",
            "void unused(Iterator<Finished> input){}",
            "Iterator<Integer?> widened(Iterator<Integer> input)=>input;",
            "{Integer?*} widened({Integer+} input)=>input;",
            "void unused({Integer+} input){value callback=(Integer n)=>n.string;value project=input.map<String?>;project(callback);}",
            "void unused({Integer+} input){input.filter((Integer n)=>true);}",
            "void unused({Integer*} input){input.select((Integer? n)=>true);}",
            "void unused(Nothing item){value selected=empty.select;}",
            "void unused(){value selected=empty.select;value unsupported=(Nothing item)=>7;}",
            "void accept({Integer*}() produce){} {Integer+} exact()=>{1}; void unused(){accept(exact);}",
            "void accept({Integer*}({Integer+}) transport){} {Integer*} wide({Integer*} input)=>input; void unused(){accept(wide);}",
            "Integer?[] unused({Integer*} input)=>input.sequence();",
            "void unused({Integer*} input){input.contains(1);}",
            "Integer?[]() unused({Integer*} input)=>input.sequence;",
            "class C<T>() satisfies Iterator<T>{shared actual T|Finished next()=>finished;}",
            "Iterator<String?> widened(Iterator<String> x)=>x;",
            "{String?*} widened({String*} x)=>x;",
            "void unused(Iterator<String> x){Iterator<String?> wider=x;}",
            "void consume(Iterator<String?> x){}void unused(Iterator<String> x){consume(x);}",
            "class C(Iterator<String> input){shared Iterator<String?> widened=input;}",
            "class C(Iterator<String> input){shared Iterator<String?> widened=>input;}",
            "Iterator<String?> widened(Iterator<String> x){return x;}",
            "class TextCursor() satisfies Iterator<String>{shared actual String|Finished next()=>finished;} class Both() satisfies Iterator<Boolean>&{String*}{shared actual Boolean|Finished next()=>finished;shared actual Iterator<String> iterator()=>TextCursor();}",
            "void unused(Boolean callback(Boolean b)){}",
            "void accept(Iterator<String?> x){}void unused(Iterator<String> x){value f=accept;f(x);}",
            "void accept({String?*} x){}void unused({String*} x){value f=accept;f(x);}",
            "void unused(Iterator<String> x){value f=(Iterator<String?> c)=>true;f(x);}",
            "void unused({String*} x){value f=({String?*} c)=>true;f(x);}",
            "Integer|Finished choose(Boolean b)=>if(b) then 7 else finished;"



        ),d->d.origin()==Diagnostic.Origin.UNSUPPORTED);
        objects.rejected("interface C{shared default T member<T>(T x,T(T,Integer=) callback)=>x;} shared void run(){}",Diagnostic.Origin.UNSUPPORTED);
        objects.rejected("shared void run(){Integer[] range=1..2;}",Diagnostic.Origin.UNSUPPORTED);
        objects.rejected("void unused(Iterator<out String> input){} shared void run(){}",Diagnostic.Origin.SEMANTIC);
    }

    @Test void chainExecutesOriginalCursorAndEmptyRefinement() throws Exception {
        String fixture = """
                class TraceCursor(String label, {Integer?*} values) satisfies Iterator<Integer?> {
                    value downstream = values.iterator();
                    shared actual Integer?|Finished next() {
                        print(label);
                        return downstream.next();
                    }
                }
                class TraceSource(String label, String pull, {Integer?*} values) satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() {
                        print(label);
                        return TraceCursor(pull, values);
                    }
                }
                {Integer?*} observed({Integer?*} values, String label, String pull) {
                    print(label);
                    return TraceSource(label, pull, values);
                }
                {Integer?*} chain({Integer?*} a, {Integer?*} b) => a.chain(b);
                {Integer?*} save({Integer?*} items) => items;
                {Integer?*} exactEmpty({Integer?*} items) => [].chain(items);
                {Integer?*} ordinary() => {2,null};
                {Integer?*} exhausted({Integer?*} items) => items.filter((Integer? n) => false);
                [] canonical() => [];
                [] markedEmpty(String label) {
                    print(label);
                    return [];
                }
                {Integer*} emptyPair([] first, [] second) => first.chain(second);
                Iterator<Integer?> open({Integer?*} items) => items.iterator();
                Boolean pull(Iterator<Integer?> cursor) => cursor.next() is Finished;
                {Integer+} requiredChain({Integer*} a, {Integer+} b) => a.chain(b);
                shared void run() {
                    value both = save(observed({1,null}, "left", "L").chain(observed({null,3}, "right", "R")));
                    print("constructed");
                    for (n in both) { print(n else -1); break; }
                    print("replay");
                    for (n in both) { print(n else -1); }
                    print("transition");
                    value noLeft = TraceSource("empty", "E", exhausted(ordinary())).chain(observed({9,null}, "last", "Q"));
                    if (!is Finished item = open(noLeft).next()) { print(item else -1); }
                    print("nested");
                    for (n in { for (n in requiredChain({5},{6}).chain({7})) n }) { print(n); }
                    print(ordinary().size);
                    [].chain([]);
                    value noItems = markedEmpty("empty left").chain(markedEmpty("empty right"));
                    Iterator<Integer> emptyCursor = noItems.iterator();
                    print(emptyCursor.next() is Finished);
                }
                """;
        var output = temp.resolve("chain");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                left
                right
                constructed
                left
                L
                1
                replay
                left
                L
                1
                L
                -1
                L
                right
                R
                -1
                R
                3
                R
                transition
                last
                empty
                E
                last
                Q
                9
                nested
                5
                6
                7
                2
                empty left
                empty right
                true
                """, run.output());
        var map = Files.readString(output.resolve("source-map.tsv"));
        String trusted = "\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/";
        for (var anchor : List.of("Iterable.ceylon\t1470\t", "ChainedIterator.ceylon\t19\t",
                "ChainedIterator.ceylon\t24\t", "ChainedIterator.ceylon\t25\t",
                "ChainedIterator.ceylon\t26\t", "ChainedIterator.ceylon\t27\t", "Empty.ceylon\t126\t"))
            assertTrue(map.contains(trusted + anchor), anchor);

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var app = ir[0];
            var empty = sourceMethod(program, app, fixture, " canonical(").invoke(null);
            var normal = sourceMethod(program, app, fixture, " ordinary(").invoke(null);
            var chain = sourceMethod(program, app, fixture, " chain(");
            var open = sourceMethod(program, app, fixture, " open(");
            var pull = sourceMethod(program, app, fixture, " pull(");
            var exactEmpty = sourceMethod(program, app, fixture, " exactEmpty(");
            var emptyPair = sourceMethod(program, app, fixture, " emptyPair(");
            assertSame(empty, emptyPair.invoke(null, empty, empty));
            var trace = new ArrayList<String>();
            var failing = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{chain.getParameterTypes()[1]},
                    (proxy, method, args) -> {
                        trace.add(method.getName());
                        throw new IllegalStateException("deferred right open");
                    });
            assertSame(failing, exactEmpty.invoke(null, failing));
            assertSame(failing, chain.invoke(null, empty, failing));
            assertTrue(trace.isEmpty());
            var nonEmpty = chain.invoke(null, normal, failing);
            assertTrue(trace.isEmpty());
            var cursor = open.invoke(null, nonEmpty);
            assertNotSame(cursor, open.invoke(null, nonEmpty));
            assertFalse((Boolean) pull.invoke(null, cursor));
            assertFalse((Boolean) pull.invoke(null, cursor)); // null remains an ordinary element.
            assertTrue(trace.isEmpty());
            var failure = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> pull.invoke(null, cursor));
            assertEquals("deferred right open", failure.getCause().getMessage());
            assertEquals(1, trace.size());
            var exhausted = sourceMethod(program, app, fixture, " exhausted(").invoke(null, normal);
            var alreadyEmpty = open.invoke(null, chain.invoke(null, exhausted, failing));
            assertEquals(1, trace.size());
            var immediately = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> pull.invoke(null, alreadyEmpty));
            assertEquals("deferred right open", immediately.getCause().getMessage());
            assertEquals(2, trace.size());
        }
    }

    @Test void independentVirtualMethodAppliesBothCheckedTypeArguments() throws Exception {
        var result = objects.helper.compile("""
                interface Selector {
                    shared formal Right choose<Left,Right>(Left left, Right right);
                }
                class TakeRight() satisfies Selector {
                    shared actual Output choose<Ignored,Output>(Ignored first, Output second) {
                        print("right");
                        return second;
                    }
                }
                class Label(shared String text) {}
                shared void run() {
                    Selector selector = TakeRight();
                    print(selector.choose<Integer,String>(6,"word"));
                    print(selector.choose<String,Integer>("ignored",7));
                    print(selector.choose<Integer,Label>(8,Label("label")).text);
                }
                """);
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("right\nword\nright\n7\nright\nlabel\n", run.output());
    }

    @Test void virtualStreamResultRetainsASingleReifiedElement() throws Exception {
        String source = """
                interface Factory {
                    shared formal Iterable<Item,Absent> make<Item,Absent>(Item item) given Absent satisfies Null;
                }
                class RetainingFactory() satisfies Factory {
                    shared actual Iterable<Payload,Missing> make<Payload,Missing>(Payload valueToKeep) given Missing satisfies Null {
                        return object satisfies Iterable<Payload,Missing> {
                            shared actual Iterator<Payload> iterator() {
                                return object satisfies Iterator<Payload> {
                                    variable Boolean givenOnce = false;
                                    shared actual Payload|Finished next() {
                                        if (givenOnce) { return finished; }
                                        givenOnce = true;
                                        return valueToKeep;
                                    }
                                };
                            }
                        };
                    }
                }
                {Integer?*} joined() { Factory source = RetainingFactory(); return source.make<Integer?,Null>(null); }
                [Integer?*] captured() => joined().sequence();
                shared void run(){ for(n in captured()) { print(n else -1); } }
                """;
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("reified-result")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("-1\n", run.output());
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            for (var name : List.of("joined", "captured")) {
                var value = sourceMethod(program, ir[0], source, " " + name + "(").invoke(null);
                var nullability = value.getClass().getMethod(ScalarIr.SEQUENCE_ADMITS_NULL);
                nullability.setAccessible(true);
                assertEquals(true, nullability.invoke(value), name);
            }
        }
    }

    @Test void chainMaterializationPreservesTheCheckedAbsenceContract() throws Exception {
        String source = """
                class Missing(String name) satisfies {Integer+} {
                    shared actual Iterator<Integer> iterator() {
                        print(name);
                        return [].iterator();
                    }
                }
                void inspect({Integer*} source) {
                    print("built");
                    try { print(source.sequence().size); }
                    catch (AssertionError failure) { print("checked absence"); }
                }
                Integer?[] nullableStorage() {
                    {Integer?*} left = {1,null};
                    return left.chain({null,2}).sequence();
                }
                Integer[] nonnullStorage() => {1}.chain({2}).sequence();
                {Integer?*} joined({Integer?*} left, {Integer?*} right) => left.chain(right);
                Integer cardinality({Integer?*} items) => items.size;
                Boolean noElements({Integer?*} items) => items.empty;
                [] canonicalEmpty() => [];
                shared void run() {
                    inspect(Missing("left").chain(Missing("right")));
                    inspect(Missing("left").chain([]));
                    inspect([].chain(Missing("right")));
                    inspect([].chain([]));
                }
                """;
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", source)),
                new JvmCompileOptions(new EntryPoint("", "run"), temp.resolve("chain-storage")),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("built\nleft\nright\nchecked absence\nbuilt\nleft\nchecked absence\n"
                + "built\nright\nchecked absence\nbuilt\n0\n", run.output());
        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            for (var name : List.of("nullableStorage", "nonnullStorage")) {
                var sequence = sourceMethod(program, ir[0], source, " " + name + "(").invoke(null);
                var nullability = sequence.getClass().getMethod(ScalarIr.SEQUENCE_ADMITS_NULL);
                nullability.setAccessible(true);
                assertEquals(name.equals("nullableStorage"), nullability.invoke(sequence), name);
            }
            var join = sourceMethod(program, ir[0], source, " joined(");
            var size = sourceMethod(program, ir[0], source, " cardinality(");
            var empty = sourceMethod(program, ir[0], source, " noElements(");
            var canonical = sourceMethod(program, ir[0], source, " canonicalEmpty(").invoke(null);
            var stream = join.getParameterTypes()[0];
            var lookup = MethodHandles.privateLookupIn(stream, MethodHandles.lookup());
            var trace = new ArrayList<String>();
            var leftIsEmpty = new java.util.concurrent.atomic.AtomicBoolean();
            var right = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                if (method.getReturnType() == boolean.class) { trace.add("right.empty"); return true; }
                assertEquals(long.class, method.getReturnType());
                trace.add("right.size");
                return 7L;
            });
            var left = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                if (method.getReturnType() == stream) {
                    assertSame(right, args[0]);
                    assertArrayEquals(new Object[]{right, true, true}, args);
                    return lookup.unreflectSpecial(method, stream).bindTo(proxy).invokeWithArguments(args);
                }
                if (method.getReturnType() == boolean.class) { trace.add("left.empty"); return leftIsEmpty.get(); }
                assertEquals(long.class, method.getReturnType());
                trace.add("left.size");
                return 5L;
            });
            assertSame(right, join.invoke(null, canonical, right));
            var saved = join.invoke(null, left, right);
            assertTrue(trace.isEmpty());
            assertEquals(false, empty.invoke(null, saved));
            assertEquals(List.of("left.empty"), trace);
            leftIsEmpty.set(true);
            assertEquals(true, empty.invoke(null, saved));
            assertEquals(12L, size.invoke(null, saved));
            assertEquals(List.of("left.empty", "left.empty", "right.empty", "left.size", "right.size"), trace);
        }
    }

    @Test void chainCardinalityDispatchesOnEachOperand() throws Exception {
        String fixture = """
                class Traced(String name, {Integer?*} items) satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() { print("unexpected cursor"); return items.iterator(); }
                    Boolean readEmpty() { print(name + " empty"); return items.empty; }
                    Integer readSize() { print(name + " size"); return items.size; }
                    shared actual Boolean empty => readEmpty();
                    shared actual Integer size => readSize();
                }
                {Integer?*} together({Integer?*} left, {Integer?*} right) => left.chain(right);
                {Integer?*} keep({Integer?*} items) => items;
                Boolean empty({Integer?*} items) => items.empty;
                Integer size({Integer?*} items) => items.size;
                void printRequired({Integer?+} items) { print(items.empty); print(items.size); }
                [] canonical() => [];
                shared void run() {
                    value ordinary = keep(Traced("left", {null,2}));
                    value right = Traced("right", {null,4}.sequence());
                    value saved = keep(together(ordinary, right));
                    print(empty(ordinary));
                    print(size(ordinary));
                    print(empty(saved));
                    print(size(saved));
                    value stopped = keep({1,null}).filter((Integer? n) => false);
                    value nested = together(stopped, together(Traced("exhausted", stopped), saved));
                    print(empty(nested));
                    print(size(nested));
                    print(empty(together(stopped, [])));
                    print(size(together(stopped, [])));
                    print(empty(keep([].chain(ordinary))));
                    print(size(keep([].chain(ordinary))));
                    print({null,1}.chain({2,null}).empty);
                    value required = {3,null}.chain({null,4,5});
                    print(required.size);
                    printRequired(required);
                    printRequired({null,6});
                }
                """;
        var output = temp.resolve("chain-cardinality");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                left empty
                false
                left size
                2
                left empty
                false
                left size
                right size
                4
                exhausted empty
                left empty
                false
                exhausted size
                left size
                right size
                4
                true
                0
                left empty
                false
                left size
                2
                false
                5
                false
                5
                false
                2
                """, run.output());
        var map = Files.readString(output.resolve("source-map.tsv"));
        for (int line : List.of(197, 963, 965, 1435, 1437))
            assertTrue(map.contains("\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/Iterable.ceylon\t" + line + "\t"), map);

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var chain = sourceMethod(program, ir[0], fixture, " together(");
            var empty = sourceMethod(program, ir[0], fixture, "Boolean empty(");
            var size = sourceMethod(program, ir[0], fixture, "Integer size(");
            var canonical = sourceMethod(program, ir[0], fixture, " canonical(").invoke(null);
            var stream = chain.getParameterTypes()[0];
            var lookup = MethodHandles.privateLookupIn(stream, MethodHandles.lookup());
            var trace = new ArrayList<String>();
            var leftSizes = new java.util.concurrent.atomic.AtomicInteger(5);
            var leftEmpty = new java.util.concurrent.atomic.AtomicBoolean();
            var left = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                if (method.getParameterCount() == 1 && method.getReturnType() == stream)
                    return lookup.unreflectSpecial(method, stream).bindTo(proxy).invokeWithArguments(args);
                if (method.getReturnType() == boolean.class) { trace.add("left.empty"); return leftEmpty.get(); }
                if (method.getReturnType() == long.class) { trace.add("left.size"); return (long) leftSizes.getAndIncrement(); }
                throw new AssertionError(method);
            });
            var right = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                if (method.getReturnType() == boolean.class) { trace.add("right.empty"); return true; }
                if (method.getReturnType() == long.class) { trace.add("right.size"); return 7L; }
                throw new AssertionError(method);
            });
            assertSame(right, chain.invoke(null, canonical, right));
            var saved = chain.invoke(null, left, right);
            assertTrue(trace.isEmpty());
            assertEquals(false, empty.invoke(null, saved));
            assertEquals(List.of("left.empty"), trace);
            leftEmpty.set(true);
            assertEquals(true, empty.invoke(null, saved));
            assertEquals(12L, size.invoke(null, saved));
            assertEquals(13L, size.invoke(null, saved));
            assertEquals(List.of("left.empty", "left.empty", "right.empty", "left.size", "right.size",
                    "left.size", "right.size"), trace);
        }
    }

    @Test void chainPredicatesDispatchAndForwardOneCallback() throws Exception {
        String fixture = """
                class Traced(String label, {Integer?*} items) satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() { print("unexpected cursor"); return items.iterator(); }
                    shared actual Boolean any(Boolean test(Integer? item)) { print(label + " any"); return items.any(test); }
                    shared actual Boolean every(Boolean test(Integer? item)) { print(label + " every"); return items.every(test); }
                    shared actual Integer count(Boolean test(Integer? item)) { print(label + " count"); return items.count(test); }
                }
                {Integer?*} together({Integer?*} left, {Integer?*} right) => left.chain(right);
                {Integer?*} keep({Integer?*} items) => items;
                Boolean anyQuery({Integer?*} items, Boolean(Integer?) test) => items.any(test);
                Boolean everyQuery({Integer?*} items, Boolean(Integer?) test) => items.every(test);
                Integer countQuery({Integer?*} items, Boolean(Integer?) test) => items.count(test);
                Boolean(Integer?) predicate(String label, Integer target, Boolean invert) {
                    print(label);
                    return (Integer? item) {
                        value key = item else -1;
                        print(key);
                        return if (invert) then key != target else key == target;
                    };
                }
                shared void run() {
                    value left = keep(Traced("left", {null,2}));
                    value pair = keep(together(left, Traced("right", {3,null})));
                    print(anyQuery(left, predicate("ordinary", 2, false)));
                    print(anyQuery(pair, predicate("any left", 2, false)));
                    print(anyQuery(pair, predicate("any right", 3, false)));
                    print(everyQuery(pair, predicate("every left", -1, true)));
                    print(everyQuery(pair, predicate("every right", 3, true)));
                    value nested = together(pair, {null,6}.sequence());
                    print(countQuery(nested, predicate("count", -1, false)));
                    print(countQuery([].chain(left), predicate("exact empty", -1, false)));
                    print(anyQuery(together(left, []), predicate("right empty", 0, false)));
                    value empty = together([], []);
                    print(anyQuery(empty, predicate("empty any", -1, false)));
                    print(everyQuery(empty, predicate("empty every", -1, false)));
                    print(countQuery(empty, predicate("empty count", -1, false)));
                }
                """;
        var output = temp.resolve("chain-predicates");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                ordinary
                left any
                -1
                2
                true
                any left
                left any
                -1
                2
                true
                any right
                left any
                -1
                2
                right any
                3
                true
                every left
                left every
                -1
                false
                every right
                left every
                -1
                2
                right every
                3
                false
                count
                left count
                -1
                2
                right count
                3
                -1
                -1
                6
                3
                exact empty
                left count
                -1
                2
                1
                right empty
                left any
                -1
                2
                false
                empty any
                false
                empty every
                true
                empty count
                0
                """, run.output());
        var map = Files.readString(output.resolve("source-map.tsv"));
        for (int line : List.of(1440, 1441, 1448, 1449, 1458, 1459))
            assertTrue(map.contains("\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/Iterable.ceylon\t" + line + "\t"), map);

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var chain = sourceMethod(program, ir[0], fixture, " together(");
            var count = sourceMethod(program, ir[0], fixture, " countQuery(");
            var stream = chain.getParameterTypes()[0];
            var lookup = MethodHandles.privateLookupIn(stream, MethodHandles.lookup());
            var trace = new ArrayList<String>();
            var callbacks = new ArrayList<Object>();
            var left = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                if (method.getReturnType() == stream)
                    return lookup.unreflectSpecial(method, stream).bindTo(proxy).invokeWithArguments(args);
                assertEquals(long.class, method.getReturnType());
                assertEquals(1, method.getParameterCount());
                trace.add("left");
                callbacks.add(args[0]);
                return 11L;
            });
            var right = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                assertEquals(long.class, method.getReturnType());
                assertEquals(1, method.getParameterCount());
                trace.add("right");
                callbacks.add(args[0]);
                return 13L;
            });
            var callback = Proxy.newProxyInstance(loader, new Class<?>[]{count.getParameterTypes()[1]},
                    (proxy, method, args) -> { throw new AssertionError(method); });
            var saved = chain.invoke(null, left, right);
            assertEquals(24L, count.invoke(null, saved, callback));
            assertEquals(List.of("left", "right"), trace);
            assertEquals(2, callbacks.size());
            assertSame(callbacks.getFirst(), callbacks.getLast());
        }
    }

    @Test void nativeArrayPredicatesRetainCheckedCallbackOrder() throws Exception {
        var fixture = """
            Boolean scan(String text) {
                print(text);
                if (text == "throw") { throw AssertionError("marker"); }
                return text == "left";
            }
            Array<String?> saved = Array<String?>({null, "left", "throw", null});
            Array<String?> receiver() {
                print("receiver");
                return saved;
            }
            Boolean(String) callback() {
                print("callback");
                return scan;
            }
            shared void run() {
                print(receiver().find { selecting=callback(); } else "missing");
                try {
                    print(receiver().findLast(callback()) else "missing");
                } catch (AssertionError error) { print("caught"); }
                value absent = Array<Integer?>({null, 8, null});
                print(absent.findLast((Integer input) => input == 0) else -107);
            }
            """;
        var output = temp.resolve("array-predicates");
        var result = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output));
        var classes = objects.helper.classes(result);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-Xverify:all",
                "-cp", classes.toString(), result.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                receiver
                callback
                left
                left
                receiver
                callback
                throw
                caught
                -107
                """, run.output());
        var map = Files.readString(output.resolve("source-map.tsv"));
        for (int line : List.of(1793, 1811))
            assertTrue(map.contains("\tlanguage/runtime/ceylon/language/Array.java\t" + line + "\t"), map);
    }

    @Test void chainSearchesDispatchInTheirOriginalDirection() throws Exception {
        String fixture = """
                class Traced(String label, {Integer?*} items) satisfies {Integer?*} {
                    shared actual Iterator<Integer?> iterator() { print("unexpected cursor"); return items.iterator(); }
                    shared actual Integer? find(Boolean test(Integer item)) { print(label + " find"); return items.find(test); }
                    shared actual Integer? findLast(Boolean test(Integer item)) { print(label + " findLast"); return items.findLast(test); }
                }
                {Integer?*} together({Integer?*} left, {Integer?*} right) => left.chain(right);
                {Integer?*} keep({Integer?*} items) => items;
                Integer? forward({Integer?*} items, Boolean(Integer) test) => items.find(test);
                Integer? backward({Integer?*} items, Boolean(Integer) test) => items.findLast(test);
                [] canonical() => [];
                Boolean(Integer) matching(String label, Integer wanted) {
                    print(label);
                    return (Integer item) { print(item); return item == wanted; };
                }
                shared void run() {
                    value left = keep(Traced("left", {null,1,2}));
                    value right = keep(Traced("right", {null,3,4,null}.sequence()));
                    value saved = keep(together(left, right));
                    print(forward(left, matching("ordinary", 2)) else -1);
                    print(forward(saved, matching("first left", 1)) else -1);
                    print(forward(saved, matching("first right", 4)) else -1);
                    print(backward(saved, matching("last right", 4)) else -1);
                    print(backward(saved, matching("last left", 1)) else -1);
                    value nested = together(saved, []);
                    print(forward(nested, matching("first miss", 9)) else -1);
                    print(backward(nested, matching("last miss", 9)) else -1);
                    print(backward([].chain(right), matching("exact empty", 3)) else -1);
                    value empty = together([], []);
                    print(forward(empty, matching("empty first", 9)) else -1);
                    print(backward(empty, matching("empty last", 9)) else -1);
                }
                """;
        var output = temp.resolve("chain-searches");
        var ir = new ScalarIr.Application[1];
        var compiled = CeylonJvmCompiler.compile(List.of(new SourceUnit("test.ceylon", "", fixture)),
                new JvmCompileOptions(new EntryPoint("", "run"), output),
                app -> { ir[0] = app; return new JavaEmitter().emit(app); }, stage -> {});
        var classes = objects.helper.classes(compiled);
        var run = objects.helper.tool("java", "--limit-modules", "java.base", "-cp", classes.toString(), compiled.mainClass());
        assertEquals(0, run.exit(), run.output());
        assertEquals("""
                ordinary
                left find
                1
                2
                2
                first left
                left find
                1
                1
                first right
                left find
                1
                2
                right find
                3
                4
                4
                last right
                right findLast
                4
                4
                last left
                right findLast
                4
                3
                left findLast
                1
                2
                1
                first miss
                left find
                1
                2
                right find
                3
                4
                -1
                last miss
                right findLast
                4
                3
                left findLast
                1
                2
                -1
                exact empty
                right findLast
                4
                3
                3
                empty first
                -1
                empty last
                -1
                """, run.output());
        var map = Files.readString(output.resolve("source-map.tsv"));
        for (int line : List.of(1462, 1463, 1466, 1467))
            assertTrue(map.contains("\torg/eclipse/ceylon/fenix/bootstrap/ceylon/language/Iterable.ceylon\t" + line + "\t"), map);

        try (var loader = new URLClassLoader(new java.net.URL[]{classes.toUri().toURL()}, null)) {
            var program = loader.loadClass(compiled.mainClass());
            var chain = sourceMethod(program, ir[0], fixture, " together(");
            var canonical = sourceMethod(program, ir[0], fixture, " canonical(").invoke(null);
            var stream = chain.getParameterTypes()[0];
            var lookup = MethodHandles.privateLookupIn(stream, MethodHandles.lookup());
            for (boolean reverse : List.of(false, true)) {
                var search = sourceMethod(program, ir[0], fixture, reverse ? " backward(" : " forward(");
                var trace = new ArrayList<String>();
                var callbacks = new ArrayList<Object>();
                var fails = new java.util.concurrent.atomic.AtomicBoolean(false);
                var failure = new IllegalStateException("first search failed");
                var left = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                    if (method.getReturnType() == stream)
                        return lookup.unreflectSpecial(method, stream).bindTo(proxy).invokeWithArguments(args);
                    assertEquals(1, method.getParameterCount());
                    trace.add("left");
                    callbacks.add(args[0]);
                    if (!reverse && fails.get()) throw failure;
                    return null;
                });
                var right = Proxy.newProxyInstance(loader, new Class<?>[]{stream}, (proxy, method, args) -> {
                    assertEquals(1, method.getParameterCount());
                    trace.add("right");
                    callbacks.add(args[0]);
                    if (reverse && fails.get()) throw failure;
                    return null;
                });
                var callback = Proxy.newProxyInstance(loader, new Class<?>[]{search.getParameterTypes()[1]},
                        (proxy, method, args) -> { throw new AssertionError(method); });
                assertSame(right, chain.invoke(null, canonical, right));
                var saved = chain.invoke(null, left, right);
                assertNull(search.invoke(null, saved, callback));
                assertEquals(reverse ? List.of("right", "left") : List.of("left", "right"), trace);
                assertEquals(2, callbacks.size());
                assertSame(callbacks.getFirst(), callbacks.getLast());
                trace.clear();
                fails.set(true);
                var thrown = assertThrows(java.lang.reflect.InvocationTargetException.class, () -> search.invoke(null, saved, callback));
                assertSame(failure, thrown.getCause());
                assertEquals(List.of(reverse ? "right" : "left"), trace);
            }
        }
    }

    @Test void chainUseProofRejectsUnsupportedApplicationsAndEscapes() throws Exception {
        RejectionBatch.reject(temp.resolve("chain-applications"), List.of(
                "{String*} unused({String*} a, {String*} b) => a.chain(b);",
                "{Integer?*} unused({Integer*} a, {Integer?*} b) => a.chain(b);"
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("requires matching Integer"));
        RejectionBatch.reject(temp.resolve("chain-uses"), List.of(
                "Integer? unused({Integer*} a, {Integer*} b) => a.chain(b).first;",
                "Integer?(Boolean(Integer)) unused({Integer*} a, {Integer*} b) => a.chain(b).find;",
                "Integer?(Boolean(Integer)) unused({Integer*} a, {Integer*} b) => a.chain(b).findLast;",
                "Boolean(Boolean(Integer)) unused({Integer*} a, {Integer*} b) => a.chain(b).any;",
                "Boolean(Boolean(Integer)) unused({Integer*} a, {Integer*} b) => a.chain(b).every;",
                "Integer(Boolean(Integer)) unused({Integer*} a, {Integer*} b) => a.chain(b).count;",
                "void unused({Integer*} a, {Integer*} b) { value packed = [1, *a.chain(b)]; }",
                """
                {Integer*} pass({Integer*} items) => items;
                Boolean read({Integer*} items) => items.contains(1);
                Boolean unused({Integer*} a, {Integer*} b) => read(pass(a.chain(b)));
                """,
                """
                void read({Integer*} items) { items.each((Integer n) => print(n)); }
                void unused({Integer*} a, {Integer*} b) { read([].chain(a.chain(b))); }
                """,
                """
                void unused({Integer*} a, {Integer*} b) {
                    value retained = a.chain<Integer,Null>;
                }
                """,
                """
                void unused({Integer*} a, {Integer*} b) {
                    variable {Integer*} stored = a.chain(b);
                    stored = b;
                }
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("Iterable.chain result requires"));
        RejectionBatch.reject(temp.resolve("chain-owner"), List.of("""
                {Integer*} together({Integer*} left, {Integer*} right) => left.chain(right);
                Integer unused() => together({5}, {1,2}.sequence().append({3}.sequence())).size;
                """), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("joined sequence requires"));
        RejectionBatch.reject(temp.resolve("chain-nonempty-reads"), List.of(
                """
                Boolean chainRead() => {1}.chain({2}).empty;
                Boolean ordinaryRead({Integer+} items) => items.empty;
                """,
                """
                Integer chainRead() => {1}.chain({2}).size;
                Integer ordinaryRead({Integer+} items) => items.size;
                """,
                """
                Boolean chainRead() => {1}.chain({2}).any((Integer n) => n > 0);
                Boolean ordinaryRead({Integer+} items) => items.any((Integer n) => n > 0);
                """,
                """
                Integer? chainRead() => {1}.chain({2}).findLast((Integer n) => n > 0);
                Integer? ordinaryRead({Integer+} items) => items.findLast((Integer n) => n > 0);
                """
        ), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.line() == 2
                && d.message().contains("Iterable defaults on nonempty receivers are unsupported"));
        RejectionBatch.reject(temp.resolve("chain-predicate-carriers"), List.of("""
                Boolean wider({Integer*} a, {Integer*} b) => a.chain(b).every((Integer? n) => (n else 0) > 0);
                """, """
                Integer? wider({Integer?*} a, {Integer?*} b) => a.chain(b).find((Integer? n) => (n else 0) > 0);
                """), d -> d.origin() == Diagnostic.Origin.UNSUPPORTED && d.message().contains("value carrier"));
    }
}
