import ceylon.language.Array;
import ceylon.language.Boolean;
import ceylon.language.Callable;
import ceylon.language.Character;
import ceylon.language.Correspondence;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Singleton;
import ceylon.language.String;
import ceylon.language.false_;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterable;
import ceylon.language.true_;
import consumer.CardinalityCalls;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.language.ConstantIterable;
import org.eclipse.ceylon.compiler.java.language.LazyIterable;
import org.eclipse.ceylon.compiler.java.language.StringTokens;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class IterableCardinalityActuals {
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(Integer.class);
    private static final TypeDescriptor CHARACTER = TypeDescriptor.klass(Character.class);
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, Null.$TypeDescriptor$);

    public static void verify() throws Exception {
        var calls = new CardinalityCalls();
        var ordinary = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        verifyCorrespondence(calls, ordinary);
        verifySearchableList(calls, ordinary);
        verifySearchableRanges(calls, ordinary);
        var nativeSlice = method(ordinary, long.class, java.lang.String.class, long.class, boolean.class);
        var points = "\ud83d\ude80a\ud83d\ude80z";
        check((long) nativeSlice.invoke(null, points, 1L, true) == 1 && (long) nativeSlice.invoke(null, points, 1L, false) == 3
                && calls.slice(points, 1, true) == 1 && calls.slice(points, 1, false) == 3
                && calls.sumTailCodePoints(points, 1) == 'a' + 0x1f680 + 'z',
                "ordinary and separately compiled Ceylon call original native String.take and String.skip");
        var cardinality = method(ordinary, long.class, Iterable.class, long.class, long.class);
        var listing = method(ordinary, Iterable.class, long.class, boolean.class);
        var tokenizer = method(ordinary, Iterable.class, java.lang.String.class, int.class, boolean.class, boolean.class);
        var boundTail = method(ordinary, Iterable.class, boolean.class);
        var widen = method(ordinary, long.class, long.class, boolean.class, boolean.class);
        var named = method(ordinary, Iterable.class, java.lang.String.class, int.class, boolean.class);
        var choose = method(ordinary, Iterable.class, boolean.class, Iterable.class);
        var sharedLazy = method(ordinary, Iterable.class, boolean.class, long.class);
        var privateMap = method(ordinary, long.class, long.class, int.class);
        var traversal = method(ordinary, void.class, int.class, long.class);
        var nullableTraversal = method(ordinary, void.class, Iterable.class, int.class);
        var nullable = new CursorProbe(5, null, Integer.instance(8));
        check(!calls.isEmpty(nullable) && nullable.opens == 1 && nullable.pulls == 1, "nullable head is present");
        var empty = new CursorProbe(1);
        check(calls.isEmpty(empty) && empty.opens == 1 && empty.pulls == 1, "empty is one canonical Finished pull");
        var bounded = new CursorProbe(3, null, null, null);
        check(calls.longer(bounded, -1) && !calls.shorter(bounded, 0) && bounded.opens == 0, "negative and zero avoid opening");
        check(calls.longer(bounded, 2) && bounded.pulls == 3, "postincrement stops at first excess");
        var threshold = new CursorProbe(2, null, null, null);
        check(!calls.shorter(threshold, 2) && threshold.pulls == 2, "preincrement stops at threshold");
        var exhausted = new CursorProbe(2, Integer.instance(1));
        check(calls.shorter(exhausted, 2) && exhausted.pulls == 2, "shorter detects exhaustion");
        check((long) cardinality.invoke(null, new CursorProbe(8, null, Integer.instance(8)), 1L, -1L) == 2L,
                "ordinary caller shares four checked slots");
        var plain = new CountOverride();
        var inherited = new BaseCountOverride();
        check(calls.measure(plain) == 73 && inherited.getSize() == 73 && plain.calls == 1 && inherited.calls == 1,
                "size dispatches virtual count including BaseIterable");

        var integers = calls.constants();
        var chars = calls.characters();
        check(integers instanceof ConstantIterable && chars instanceof ConstantIterable
                && calls.measureNonempty(integers) == 3
                && values(integers).equals(List.of(Integer.instance(1), Integer.instance(-2), Integer.instance(3)))
                && values(chars).equals(List.of(Character.instance('a'), Character.instance('b'))), "separate constant producer");
        check(reified(integers).equals(List.of(INTEGER, TypeDescriptor.NothingType))
                && reified(chars).equals(List.of(CHARACTER, TypeDescriptor.NothingType)), "nonempty constant reification");
        var ordinaryConstant = (Iterable<?, ?>) listing.invoke(null, 0L, false);
        check(ordinaryConstant instanceof ConstantIterable && ordinaryConstant.getSize() == 2, "ordinary constant");
        for (var tail : List.of(calls.boundTail(), (Iterable<?, ?>) boundTail.invoke(null, true))) {
            check(tail instanceof ConstantIterable && tail.getSize() == 3
                    && values(tail).equals(List.of(Integer.instance(1), Integer.instance(2), Integer.instance(3)))
                    && reified(tail).equals(List.of(INTEGER, TypeDescriptor.NothingType)),
                    "inferred bound native constant tail and its absence survive composition");
        }
        check((long) widen.invoke(null, 20L, true, false) == 2
                && (long) widen.invoke(null, 20L, false, true) == 3
                && (long) widen.invoke(null, 20L, false, false) == 2
                && calls.widen(true) == 3 && calls.widen(false) == 3 && calls.countLiteral() == 2,
                "registered Nothing to Null transport through a local, literal or direct helper argument");
        check((long) privateMap.invoke(null, 2L, (int) 'p') == 42
                && (long) privateMap.invoke(null, 2L, (int) 'h') == 42,
                "typed private enumerated local and helper maps still execute");
        var rest = new Tail();
        var constant = new ConstantIterable<Integer, Null>(INTEGER, Null.$TypeDescriptor$, rest, Integer.instance(7), Integer.instance(8));
        check(!constant.getEmpty() && constant.getSize() == 5 && constant.longerThan(4) && !constant.shorterThan(4)
                && rest.lengths.equals(List.of(2L, 2L)) && rest.sizes == 1 && rest.empties == 0, "native constant tail thresholds");
        var nullableTail = calls.tailOnly(new CursorProbe(3));
        check(nullableTail.getEmpty() && nullableTail.getSize() == 0
                && reified(nullableTail).equals(List.of(INTEGER, Null.$TypeDescriptor$)), "exact nullable carrier");

        var stdout = System.out;
        var bytes = new ByteArrayOutputStream();
        try (var capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            var lazy = calls.lazy(10);
            var ordinaryLazy = (Iterable<?, ?>) listing.invoke(null, 31L, true);
            check(lazy instanceof LazyIterable && ordinaryLazy instanceof LazyIterable && lazy.getSize() == 2
                    && ordinaryLazy.getSize() == 2 && bytes.size() == 0
                    && reified(lazy).equals(List.of(INTEGER, TypeDescriptor.NothingType)), "lazy fast size and reification");
            var left = lazy.iterator();
            var right = lazy.iterator();
            check(left.next().equals(Integer.instance(10)) && right.next().equals(Integer.instance(10))
                    && left.next().equals(Integer.instance(11)) && left.next() == finished_.get_()
                    && left.next() == finished_.get_() && ordinaryLazy.iterator().next().equals(Integer.instance(31))
                    && trace(bytes).equals(List.of("10", "10", "11", "31")), "ordered evaluation and fresh cursors");
            bytes.reset();
            var failing = calls.failing(0).iterator();
            check(failing.next().equals(Integer.instance(21)), "producer defers failing next expression");
            try {
                failing.next();
                throw new AssertionError("deferred division did not throw");
            } catch (ArithmeticException expected) {
                check(trace(bytes).equals(List.of("21")), "exception occurs at its pull");
            }
            bytes.reset();
            var tail = new CursorProbe(12, Integer.instance(32), Integer.instance(33));
            var inner = calls.spread(31, tail);
            var nested = calls.spreadNonempty(30, inner);
            check(nested.getSize() == 4 && trace(bytes).equals(List.of("30", "31")),
                    "lazy spread forces cardinality through original nested cursor");
            bytes.reset();
            check(values(nested).equals(List.of(Integer.instance(30), Integer.instance(31), Integer.instance(32), Integer.instance(33)))
                    && trace(bytes).equals(List.of("30", "31")), "lazy spread reopens bound tail");
            bytes.reset();
            var separateLazy = calls.sharedLazy(false, 61);
            var ordinaryAlias = (Iterable<?, ?>) sharedLazy.invoke(null, false, 71L);
            var separateMixed = calls.sharedLazy(true, 81);
            var ordinaryMixed = (Iterable<?, ?>) sharedLazy.invoke(null, true, 91L);
            check(separateLazy instanceof LazyIterable && ordinaryAlias instanceof LazyIterable
                    && calls.choose(false, separateLazy) == separateLazy && choose.invoke(null, false, ordinaryAlias) == ordinaryAlias
                    && values(calls.choose(true, separateLazy)).equals(List.of(Integer.instance(97)))
                    && values((Iterable<?, ?>) choose.invoke(null, true, ordinaryAlias)).equals(List.of(Integer.instance(97)))
                    && separateMixed.getSize() == 3 && ordinaryMixed.getSize() == 3 && bytes.size() == 0,
                    "native alias and mixed return keep identity and defer stored lazy values");
            check(values(separateMixed).equals(List.of(Integer.instance(1), Integer.instance(81), Integer.instance(82)))
                    && values(ordinaryMixed).equals(List.of(Integer.instance(1), Integer.instance(91), Integer.instance(92)))
                    && trace(bytes).equals(List.of("81", "82", "91", "92")),
                    "each stored lazy tail is traversed in order at its pull");
            bytes.reset();
            tokens(calls, tokenizer, bytes);
            bytes.reset();
            check(texts(calls.namedSplit("a,b,c", ',', true)).equals(List.of("a", "b,c"))
                    && trace(bytes).equals(List.of("91", "92", "93", "94")),
                    "separate named arguments preserve receiver and written argument order");
            bytes.reset();
            check(texts((Iterable<?, ?>) named.invoke(null, "a,b,c", (int) ',', false)).equals(List.of("a", "b", "c"))
                    && trace(bytes).equals(List.of("91", "92", "93", "94")),
                    "ordinary named arguments preserve order and the null limit");
            var traversals = List.of(List.of("a", "b", "done"), List.of("2", "1", "2"), List.of("1", "2", "3"),
                    List.of("2", "97"));
            for (int mode = 0; mode < traversals.size(); mode++) {
                bytes.reset();
                traversal.invoke(null, (int) ',', (long) mode);
                check(trace(bytes).equals(traversals.get(mode)), "registered boxed traversal mode " + mode);
            }
            bytes.reset();
            var nullableInput = new CursorProbe(8, Integer.instance(1), null, Integer.instance(2));
            nullableTraversal.invoke(null, nullableInput, (int) 'n');
            check(trace(bytes).equals(List.of("3", "1", "-1", "2")) && nullableInput.pulls == 8,
                    "registered nullable traversal distinguishes null from Finished");
        } finally {
            System.setOut(stdout);
        }
    }

    private static void tokens(CardinalityCalls calls, java.lang.reflect.Method ordinary, ByteArrayOutputStream trace) throws Exception {
        var sample = "🚀a🚀🚀b🚀";
        int separator = 0x1f680;
        var kept = calls.splitText(sample, separator, false, true, null);
        check((Object) kept instanceof StringTokens && trace.size() == 0 && !kept.getEmpty()
                && ((ReifiedType) kept).$getType$().getKlass() == StringTokens.class, "native token acquisition is lazy");
        var first = kept.iterator();
        var second = kept.iterator();
        check(first.next().equals(String.instance("")) && second.next().equals(String.instance(""))
                && trace(trace).equals(List.of("128640", "128640")), "independent leading boundary and Unicode callback");
        check(first.next().equals(String.instance("🚀")) && trace(trace).equals(List.of("128640", "128640", "128640", "97")),
                "grouped early cursor callback order");
        var keptExpected = List.of("", "🚀", "a", "🚀🚀", "b", "🚀", "");
        check(texts(kept).equals(keptExpected) && calls.tokenCount(kept) == 7, "grouped token content and public size");
        var ungrouped = calls.splitText(sample, separator, false, false, null);
        check(texts(ungrouped).equals(List.of("", "🚀", "a", "🚀", "", "🚀", "b", "🚀", "")), "consecutive separate tokens");
        var discarded = calls.splitText("a🚀b🚀c", separator, true, true, Integer.instance(1));
        check(texts(discarded).equals(List.of("a", "b🚀c")), "positive token limit");
        var atMost = calls.splitText(sample, separator, true, true, Integer.instance(0));
        var empty = calls.splitText("", separator, false, true, null);
        check(atMost instanceof Singleton && empty instanceof Singleton && texts(atMost).equals(List.of(sample))
                && texts(empty).equals(List.of("")), "actual Singleton fast paths");
        var ordinaryTokens = (Iterable<?, ?>) ordinary.invoke(null, sample, separator, false, true);
        check(ordinaryTokens instanceof StringTokens && texts(ordinaryTokens).equals(keptExpected), "ordinary static String bridge");
        var boxed = String.instance(sample).split(new AbstractCallable<Boolean>(Boolean.$TypeDescriptor$,
                TypeDescriptor.klass(ceylon.language.Tuple.class, CHARACTER, CHARACTER, TypeDescriptor.klass(ceylon.language.Empty.class)),
                "Boolean(Character)", (short)-1) {
            @Override public Boolean $call$(Object value) {
                return ((Character) value).intValue() == separator ? true_.get_() : false_.get_();
            }
        }, false, true, null);
        check(boxed instanceof StringTokens && texts(boxed).equals(keptExpected), "actual boxed String bridge");
    }


    private static void verifySearchableList(CardinalityCalls calls, Class<?> ordinary) throws Exception {
        var first = Integer.instance(137);
        var nullable = new Array<Integer>(OPTIONAL, 2, null);
        nullable.set(0, first);
        var missing = new Array<Integer>(OPTIONAL, 1, null);
        var empty = new Array<Integer>(OPTIONAL, 0, null);
        check(nullable.occursAt(0, first) && nullable.occursAt(0, Integer.instance(137))
                && !nullable.occursAt(0, Integer.instance(138)) && nullable.occursAt(1, null)
                && !nullable.occursAt(-1, null) && !nullable.occursAt(2, null), "native Array storage equality and index guard");
        check(nullable.includesAt(1, missing) && !nullable.includesAt(0, missing)
                && !nullable.includesAt(-1, empty) && nullable.includesAt(0, empty)
                && nullable.includesAt(2, empty) && !nullable.includesAt(3, empty), "Array checked bounds and nullable matching");
        var primitive = Array.instanceForIntegers(new long[]{137});
        check(primitive.occursAt(0, Integer.instance(137)) && !primitive.occursAt(0, Integer.instance(138)),
                "Ceylon long storage calls the native scalar equality");
        var javaNumbers = Array.instance(new int[]{137});
        check(javaNumbers.occursAt(0, java.lang.Integer.valueOf(137)) && !javaNumbers.occursAt(0, null)
                && !javaNumbers.occursAt(0, java.lang.Integer.valueOf(138)), "native Java int storage dispatch");

        var points = "\ud83d\ude80z";
        var boxed = String.instance(points);
        var rocket = Character.instance(0x1f680);
        var rocketText = String.instance("\ud83d\ude80");
        var rocketArray = Array.instanceForCodePoints(new int[]{0x1f680});
        var emptyChars = Array.instanceForCodePoints(new int[0]);
        check(boxed.occursAt(0, rocket) && String.occursAt(points, 0, 0x1f680)
                && !boxed.occursAt(-1, rocket) && !String.occursAt(points, 2, 0x1f680),
                "boxed and static String count code points");
        for (var pattern : List.<ceylon.language.List<Character>>of(rocketText, rocketArray)) {
            check(boxed.includesAt(0, pattern) && String.includesAt(points, 0, pattern)
                    && !boxed.includesAt(1, pattern) && !String.includesAt(points, 1, pattern)
                    && !boxed.includesAt(-1, pattern) && !String.includesAt(points, -1, pattern),
                    "both native String paths find actual supplementary elements");
        }
        check(boxed.includesAt(2, emptyChars) && String.includesAt(points, 2, emptyChars)
                && !boxed.includesAt(3, emptyChars) && !String.includesAt(points, 3, emptyChars)
                && boxed.includesAt(3, String.instance("")) && String.includesAt(points, 3, String.instance(""))
                && !String.includesAt(points, 4, String.instance("")), "original JVM String and checked List empty boundaries");

        var arrayOccurs = method(ordinary, boolean.class, Array.class, long.class, long.class, boolean.class);
        var arrayMatches = method(ordinary, boolean.class, Array.class, long.class, Array.class);
        var stringOccurs = method(ordinary, boolean.class, java.lang.String.class, long.class, int.class);
        var stringMatches = method(ordinary, boolean.class, java.lang.String.class, long.class, java.lang.String.class);
        var charMatches = method(ordinary, boolean.class, java.lang.String.class, long.class, Array.class);
        var factory = method(ordinary, boolean.class, java.lang.String.class, long.class, int.class, long.class);
        check((boolean) arrayOccurs.invoke(null, nullable, 1L, 371L, true)
                && (boolean) arrayOccurs.invoke(null, nullable, 0L, 137L, false)
                && !(boolean) arrayOccurs.invoke(null, nullable, 2L, 371L, true)
                && (boolean) arrayMatches.invoke(null, nullable, 1L, missing)
                && !(boolean) arrayMatches.invoke(null, nullable, 0L, missing)
                && calls.arrayOccursAt(nullable, 1, null) && calls.arrayOccursAt(nullable, 0, Integer.instance(137))
                && !calls.arrayOccursAt(nullable, 2, null) && calls.arrayIncludesAt(nullable, 1, missing)
                && !calls.arrayIncludesAt(nullable, 0, missing), "ordinary and separate Ceylon select nullable native Array");
        check((boolean) stringOccurs.invoke(null, points, 0L, 0x1f680)
                && (boolean) stringMatches.invoke(null, points, 3L, "")
                && (boolean) charMatches.invoke(null, points, 0L, rocketArray)
                && (boolean) factory.invoke(null, points, 0L, 0x1f680, 1L)
                && calls.stringOccursAt(points, 0, 0x1f680) && calls.stringIncludesAt(points, 3, "")
                && calls.characterIncludesAt(points, 0, rocketArray) && calls.characterFactory(points, 0, 0x1f680, 1)
                && !calls.characterIncludesAt(points, 3, emptyChars), "ordinary and separate Ceylon reach native String fast and fallback paths");

        check(calls.arrayEmptyPattern(1, 1) && !calls.arrayEmptyPattern(2, 1),
                "ordinary Empty pattern uses the actual selected List under a primitive Array");
        var ordinaryEmpty = method(ordinary, boolean.class, java.lang.String.class, boolean.class, long.class);
        var actualEmpty = ceylon.language.empty_.get_();
        for (long index : new long[]{-1, 2, 3}) {
            boolean expected = index == 2;
            check((boolean) ordinaryEmpty.invoke(null, points, false, index) == expected
                    && (boolean) ordinaryEmpty.invoke(null, points, true, index) == expected
                    && calls.emptyPattern(points, index, actualEmpty) == expected
                    && calls.savedEmptyPattern(points, index, false) == expected
                    && calls.savedEmptyPattern(points, index, true) == expected,
                    "stored, aliased and passed Empty select checked fallback in both modes");
        }
        var searchOrder = method(ordinary, boolean.class, java.lang.String.class, long.class);
        var before = System.out;
        var output = new ByteArrayOutputStream();
        try (var capture = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            check((boolean) searchOrder.invoke(null, points, 1L)
                    && calls.searchOrder(points, 1), "named argument patterns use the original fallback");
        } finally {
            System.setOut(before);
        }
        check(output.toString(StandardCharsets.UTF_8).lines().toList().equals(List.of("81", "82", "83", "91", "1", "1")),
                "both callers evaluate receiver and written named arguments once in order");

        var checked = new CheckedList(OPTIONAL, first, null);
        check(checked.occursAt(0, Integer.instance(137)) && checked.reads == 1 && checked.sizes == 0
                && checked.occursAt(1, null) && checked.reads == 2 && checked.sizes == 1
                && !checked.occursAt(-1, null) && checked.reads == 3 && checked.sizes == 1,
                "original indexed read occurs once before any necessary bounds check");
        check(checked.includesAt(0, new CheckedList(OPTIONAL, first, null)), "independent inherited checked defaults");
        var receiver = new CheckedList(INTEGER, first, first, first) {
            @Override public boolean occursAt(long index, Integer item) {
                compared.add(index);
                return index != 1;
            }
        };
        var pattern = new CheckedList(INTEGER, first, first, first);
        check(!receiver.includesAt(0, pattern) && receiver.compared.equals(List.of(0L, 1L))
                && pattern.opens == 1 && pattern.pulls == 2, "checked default virtually dispatches and stops at first mismatch");
        check(!receiver.includesAt(-1, pattern) && pattern.opens == 1 && pattern.pulls == 2,
                "negative bounds skip the iterator");
        var broken = new CheckedList(OPTIONAL, (Integer) null);
        try {
            receiver.includesAt(0, broken);
            throw new java.lang.AssertionError("Unchecked null reached a definite SearchableList");
        } catch (ceylon.language.AssertionError expected) {
            check(expected.getMessage().contains("is Element null") && broken.opens == 1 && broken.pulls == 1
                    && receiver.compared.equals(List.of(0L, 1L)), "true reified assertion precedes virtual matching");
        }
    }


    private static void verifySearchableRanges(CardinalityCalls calls, Class<?> ordinary) throws Exception {
        var repeated = Integer.instance(137);
        var different = Integer.instance(271);
        var array = new Array<Integer>(OPTIONAL, 4, null);
        array.set(0, repeated);
        array.set(2, repeated);
        var pattern = new Array<Integer>(OPTIONAL, 2, null);
        pattern.set(0, repeated);
        var empty = new Array<Integer>(OPTIONAL, 0, null);
        var absent = new Array<Integer>(OPTIONAL, 1, different);
        check(index(array.firstInclusion(pattern), 0) && index(array.firstInclusion(pattern, 1), 2)
                && index(array.lastInclusion(pattern), 2) && index(array.lastInclusion(pattern, 1), 0)
                && array.includes(pattern) && array.includes(pattern, -1)
                && !array.includes(absent) && array.lastInclusion(absent) == null
                && index(array.firstInclusion(empty, 4), 4) && array.firstInclusion(empty, 5) == null,
                "actual nullable Array inclusion ranges, omissions and no match");
        check(array.firstInclusion$from(pattern) == 0 && array.lastInclusion$from(pattern) == 0
                && array.includes$from(pattern) == 0, "native Array original default suppliers");

        var text = "\ud83d\ude80z\ud83d\ude80z";
        var boxedText = String.instance(text);
        var textPattern = String.instance("\ud83d\ude80z");
        var charPattern = Array.instanceForCodePoints(new int[]{0x1f680, 'z'});
        var emptyText = String.instance("");
        var emptyChars = Array.instanceForCodePoints(new int[0]);
        for (var sublist : List.<ceylon.language.List<Character>>of(textPattern, charPattern)) {
            check(boxedText.includes(sublist) && boxedText.includes(sublist, -1) && String.includes(text, sublist, -1)
                    && index(boxedText.firstInclusion(sublist), 0) && index(String.firstInclusion(text, sublist, 1), 2)
                    && index(boxedText.lastInclusion(sublist), 2) && index(boxedText.lastInclusion(sublist, 1), 0)
                    && index(String.lastInclusion(text, sublist, 1), 0), "native String fast or generic range path");
        }
        check(index(String.firstInclusion(text, charPattern, Long.MIN_VALUE), 0)
                && boxedText.firstInclusion(charPattern, Long.MIN_VALUE) == null
                && index(String.lastInclusion(text, charPattern, Long.MIN_VALUE), 2)
                && boxedText.lastInclusion(charPattern, Long.MIN_VALUE) == null
                && String.includes(text, charPattern, Long.MIN_VALUE)
                && !boxedText.includes(charPattern, Long.MIN_VALUE), "static String normalization differs from the direct boxed fallback");
        check(index(String.firstInclusion(text, emptyText, 4), 4)
                && index(String.firstInclusion(text, emptyChars, 4), 4)
                && String.firstInclusion(text, emptyText, 5) == null
                && String.firstInclusion(text, emptyChars, 5) == null
                && index(String.lastInclusion(text, emptyText), 4) && index(String.lastInclusion(text, emptyChars), 4),
                "native String empty pattern insertion points count code points");

        var arrayRange = method(ordinary, long.class, Array.class, Array.class, long.class, int.class);
        var stringRange = method(ordinary, long.class, java.lang.String.class, java.lang.String.class, long.class, int.class);
        var charsRange = method(ordinary, long.class, java.lang.String.class, Array.class, long.class, int.class);
        for (var ordinaryRange : List.of(arrayRange, stringRange, charsRange)) {
            Object receiver = ordinaryRange == arrayRange ? array : text;
            Object sublist = ordinaryRange == arrayRange ? pattern : ordinaryRange == stringRange ? textPattern.toString() : charPattern;
            check((long) ordinaryRange.invoke(null, receiver, sublist, 1L, (int) 'f') == 2
                    && (long) ordinaryRange.invoke(null, receiver, sublist, 1L, (int) 'l') == 0
                    && (long) ordinaryRange.invoke(null, receiver, sublist, 1L, (int) 'F') == 0
                    && (long) ordinaryRange.invoke(null, receiver, sublist, 1L, (int) 'L') == 2
                    && (long) ordinaryRange.invoke(null, receiver, sublist, 1L, (int) 'i') == 1
                    && (long) ordinaryRange.invoke(null, receiver, sublist, 1L, (int) 'I') == 1,
                    "ordinary Ceylon native inclusion arities and nullable results");
        }
        check(index(calls.arrayFirstRange(array, pattern, 1), 2) && index(calls.arrayLastRange(array, pattern, 1), 0)
                && index(calls.arrayLastDefault(array, pattern), 2) && calls.arrayRangeIncludes(array, pattern)
                && index(calls.stringFirstRange(text, textPattern.toString(), 1), 2)
                && index(calls.stringLastDefault(text, textPattern.toString()), 2)
                && calls.stringRangeIncludes(text, textPattern.toString(), 1)
                && index(calls.characterFirstRange(text, charPattern, 1), 2)
                && index(calls.characterLastRange(text, charPattern, 1), 0)
                && index(calls.characterFirstDefault(text, charPattern), 0) && calls.characterRangeIncludes(text, charPattern)
                && calls.characterIndexOr(text, charPattern, 3) == -1,
                "separately compiled genuine calls preserve boxed optional results and default arguments");

        var effectful = method(ordinary, long.class, java.lang.String.class, int.class, long.class);
        var before = System.out;
        var effectTrace = new ByteArrayOutputStream();
        try (var capture = new PrintStream(effectTrace, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            check((long) effectful.invoke(null, text, (int) 'z', 0L) == 1 && calls.searchRangeOrder(text, 0) == 1,
                    "native named range arguments produce the original index");
        } finally {
            System.setOut(before);
        }
        check(effectTrace.toString(StandardCharsets.UTF_8).lines().toList().equals(List.of("81", "83", "82", "91", "0", "1")),
                "ordinary and separate evaluate the receiver and named range arguments once in written order");

        var patternProbe = new CheckedList(INTEGER, repeated, different);
        var receiver = new CheckedList(INTEGER, repeated, different, repeated, different) {
            @Override public boolean includesAt(long index, ceylon.language.List<? extends Integer> sublist) {
                check(compared.size() < 8 && sublist == patternProbe, "bounded original receiver and sublist");
                compared.add(index);
                return false;
            }
        };
        check(receiver.firstInclusion(patternProbe, 1) == null && receiver.compared.equals(List.of(1L, 2L)),
                "checked forward visits only the exact source measure");
        receiver.compared.clear();
        check(receiver.lastInclusion(patternProbe, 1) == null && receiver.compared.equals(List.of(1L, 0L)),
                "checked reverse visits the precise reversed source measure");
        receiver.compared.clear();
        check(receiver.firstInclusion(patternProbe, -1) == null && receiver.compared.equals(List.of(-1L, 0L, 1L, 2L)),
                "checked first inclusion does not clamp negatives");
        receiver.compared.clear();
        int sizeReads = receiver.sizes;
        int patternReads = patternProbe.sizes;
        check(receiver.firstInclusion(patternProbe, Long.MIN_VALUE) == null
                && receiver.lastInclusion(patternProbe, Long.MIN_VALUE) == null && receiver.compared.isEmpty()
                && receiver.sizes == sizeReads + 2 && patternProbe.sizes == patternReads + 2,
                "signed length overflow still evaluates both sizes and opens the empty traversal");
        var early = new CheckedList(INTEGER, repeated, different, repeated, different) {
            @Override public boolean includesAt(long index, ceylon.language.List<? extends Integer> sublist) {
                compared.add(index);
                return index == 1;
            }
        };
        check(index(early.firstInclusion(patternProbe), 1) && early.compared.equals(List.of(0L, 1L)),
                "first successful candidate terminates the traversal");
        early.compared.clear();
        check(index(early.lastInclusion(patternProbe), 1) && early.compared.equals(List.of(2L, 1L)),
                "last successful candidate terminates the reverse traversal");
        var overridden = new CheckedList(INTEGER, repeated) {
            @Override public Integer firstInclusion(ceylon.language.List<? extends Integer> sublist, long from) {
                check(sublist == patternProbe, "virtual first inclusion uses original List");
                compared.add(from);
                return Integer.instance(311);
            }
        };
        check(overridden.includes(patternProbe, 19) && overridden.includes(patternProbe)
                && overridden.compared.equals(List.of(19L, 0L)), "checked includes dispatches overridden first inclusion");

        var cursor = Class.forName("ceylon.language.IntegerMeasureCursor$", true, searchableListLoader());
        var open = cursor.getDeclaredMethod("open", long.class, long.class, boolean.class);
        var next = cursor.getDeclaredMethod("next");
        var hasNext = cursor.getDeclaredMethod("hasNext");
        for (var slot : List.of(open, next, hasNext)) slot.setAccessible(true);
        var forward = open.invoke(null, Long.MAX_VALUE, 2L, false);
        check((boolean) hasNext.invoke(forward) && (long) next.invoke(forward) == Long.MAX_VALUE
                && (long) next.invoke(forward) == Long.MIN_VALUE && !(boolean) hasNext.invoke(forward),
                "opening and taking the first value never demand Measure.last, successor wraps");
        var reverse = open.invoke(null, Long.MAX_VALUE, 2L, true);
        try {
            next.invoke(reverse);
            throw new java.lang.AssertionError("Reverse indexing should check original Integer.neighbour");
        } catch (java.lang.reflect.InvocationTargetException caught) {
            check(caught.getCause() instanceof ceylon.language.OverflowException, "first reverse pull propagates neighbour overflow");
        }
    }

    private static ClassLoader searchableListLoader() {
        return ceylon.language.SearchableList.class.getClassLoader();
    }

    private static boolean index(Integer result, long expected) {
        return result != null && result.longValue() == expected;
    }

    private static class CheckedList implements ceylon.language.SearchableList<Integer> {
        private final TypeDescriptor element;
        private final Integer[] values;
        final List<Long> compared = new ArrayList<>();
        int reads;
        int sizes;
        int opens;
        int pulls;

        CheckedList(TypeDescriptor element, Integer... values) {
            this.element = element;
            this.values = values;
        }

        @Override public TypeDescriptor $searchableElement$() { return element; }
        @Override public ceylon.language.SearchableList$impl<Integer> $ceylon$language$SearchableList$impl() {
            return new ceylon.language.SearchableList$impl<>(element, this);
        }
        @Override public long getSize() { sizes++; return values.length; }
        @Override public ceylon.language.List<Integer> getRest() { throw new java.lang.AssertionError("Rest was not requested"); }
        @Override public Integer getFromFirst(long index) {
            reads++;
            return index >= 0 && index < values.length ? values[(int) index] : null;
        }
        @Override public Iterator<Integer> iterator() {
            opens++;
            return new Iterator<Integer>() {
                private int index;
                @Override public Object next() {
                    pulls++;
                    return index < values.length ? values[index++] : finished_.get_();
                }
            };
        }
    }

    @SuppressWarnings("unchecked")
    private static void verifyCorrespondence(CardinalityCalls calls, Class<?> ordinary) throws Exception {
        var zero = Integer.instance(0);
        var one = Integer.instance(1);
        var negative = Integer.instance(-1);
        var past = Integer.instance(2);
        var first = Integer.instance(137);
        var later = Integer.instance(271);
        var nullable = new Array<Integer>(OPTIONAL, 2, null);
        nullable.set(0, first);
        var sample = "\ud83d\ude80z";
        var boxed = String.instance(sample);
        var arrayPredicate = method(ordinary, boolean.class, Array.class, Iterable.class, boolean.class);
        var stringPredicate = method(ordinary, boolean.class, java.lang.String.class, Iterable.class, boolean.class);
        var arrayLookup = method(ordinary, Iterable.class, Array.class, Iterable.class);
        var stringLookup = method(ordinary, Iterable.class, java.lang.String.class, Iterable.class);
        check(nullable.defines(one) && nullable.get(one) == null && nullable.get(0L) == first
                && !nullable.defines(negative) && !nullable.defines(past), "native nullable Array index and old primitive List access");
        check(boxed.defines(one) && !boxed.defines(past) && !boxed.defines(negative)
                && boxed.get(zero).intValue() == 0x1f680 && boxed.get(one).intValue() == 'z', "native String code-point indexing");
        check(!Correspondence.class.isAssignableFrom(Array.class) && !Correspondence.class.isAssignableFrom(String.class),
                "native receivers retain their public List keys hierarchy");
        for (var owner : List.<Class<?>>of(Array.class, String.class)) {
            var access = owner.getMethod("$ceylon$language$Correspondence$impl");
            Object instance = owner == Array.class ? nullable : boxed;
            check(access.invoke(instance).getClass() == ceylon.language.Correspondence$impl.class,
                    "native accessor returns the genuine checked companion");
            for (var name : List.of("get", "defines")) {
                var bridge = owner.getMethod(name, Object.class);
                check(bridge.isBridge() && bridge.isSynthetic(), "native carrier publishes the erased javac bridge");
                var result = bridge.invoke(instance, one);
                check(name.equals("defines") ? java.lang.Boolean.TRUE.equals(result)
                        : owner == Array.class ? result == null : Character.instance('z').equals(result), "native erased bridge result");
            }
            var lookup = owner.getMethod("getAll", TypeDescriptor.class, Iterable.class);
            check(lookup.getTypeParameters().length == 1 && lookup.getGenericReturnType().getTypeName().endsWith("? extends Absent>")
                    && lookup.getGenericParameterTypes()[1].getTypeName().endsWith("? extends Absent>"),
                    "original concrete lookup generic signature");
        }
        check(!calls.arrayEvery(nullable, new CursorProbe(1, negative, one))
                && calls.arrayAny(nullable, new CursorProbe(1, one, negative))
                && !(boolean) arrayPredicate.invoke(null, nullable, new CursorProbe(1, negative, one), true)
                && (boolean) arrayPredicate.invoke(null, nullable, new CursorProbe(1, one, negative), false),
                "Array predicates stop on the first decisive key in both Ceylon modes");
        check(!calls.stringEvery(sample, new CursorProbe(1, past, zero))
                && calls.stringAny(sample, new CursorProbe(1, one, negative))
                && !(boolean) stringPredicate.invoke(null, sample, new CursorProbe(1, past, zero), true)
                && (boolean) stringPredicate.invoke(null, sample, new CursorProbe(1, one, past), false),
                "String predicates stop on the first decisive code-point key");
        check(calls.arrayEvery(nullable, new CursorProbe(1)) && !calls.arrayAny(nullable, new CursorProbe(1))
                && calls.stringEvery(sample, new CursorProbe(1)) && !calls.stringAny(sample, new CursorProbe(1)),
                "original predicates retain their empty answers");
        check(calls.stringEmptyKeys(sample) && calls.buildNullableArray(2) && calls.observeArrayAlias(nullable)
                && (boolean) method(ordinary, boolean.class, long.class).invoke(null, 2L),
                "empty source literals and native nullable size construction in both checked entry modes");
        var stdout = System.out;
        var effects = new ByteArrayOutputStream();
        try (var capture = new PrintStream(effects, false, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            var factory = method(ordinary, long.class, long.class, java.lang.String.class);
            var empty = new Array<Integer>(OPTIONAL, 0, null);
            check((long) factory.invoke(null, 2L, "lookup") == 3
                    && (long) factory.invoke(null, 2L, "direct") == 3
                    && calls.arrayFromFactory(empty, true) && !calls.arrayFromFactory(empty, false)
                    && trace(effects).equals(List.of("31", "31", "32")),
                    "exact returned Array and mixed arms keep native receiver identity and run each factory once");
        } finally {
            System.setOut(stdout);
        }
        check((long) method(ordinary, long.class, long.class, long.class).invoke(null, 39L, 1L) == 40,
                "disjoint private Array constructor and traversal stay executable in the same program");

        var keys = new CursorProbe(12, zero, one, zero, past);
        var live = calls.arrayAll(nullable, keys);
        check(keys.opens == 0 && keys.pulls == 0 && reified(live).equals(List.of(OPTIONAL, Null.$TypeDescriptor$)),
                "separate getAll retains exact nullable item and absence without pulling keys");
        nullable.set(0, later);
        var cursor = live.iterator();
        check(keys.opens == 1 && keys.pulls == 0 && cursor.next() == later && cursor.next() == null,
                "first pulls read live native nullable Array values");
        nullable.set(0, first);
        check(cursor.next() == first && cursor.next() == null && cursor.next() == finished_.get_()
                && cursor.next() == finished_.get_() && keys.pulls == 5, "repeat key and miss preserve order and stable exhaustion");
        check(values(live).equals(Arrays.asList(first, null, first, null)) && keys.opens == 2 && keys.pulls == 10,
                "fresh lookup cursor replays the true native receiver");
        var ordinaryArray = (Iterable<?, ?>) arrayLookup.invoke(null, nullable, new CursorProbe(5, zero, one, past));
        check(values(ordinaryArray).equals(Arrays.asList(first, null, null)) && reified(ordinaryArray).equals(reified(live)),
                "ordinary null-aware Array lookup");

        var nonemptyKeys = new CursorProbe(12, zero, past, one, zero);
        Iterable<Integer, Void> nonempty = nonemptyKeys::iterator;
        var expected = Arrays.asList(Character.instance(0x1f680), null, Character.instance('z'), Character.instance(0x1f680));
        var stringResult = calls.stringAll(sample, nonempty);
        var ordinaryString = (Iterable<?, ?>) stringLookup.invoke(null, sample, nonempty);
        var resultArguments = List.of(TypeDescriptor.union(CHARACTER, Null.$TypeDescriptor$), TypeDescriptor.NothingType);
        check(values(stringResult).equals(expected) && values(ordinaryString).equals(expected)
                && reified(stringResult).equals(resultArguments) && reified(ordinaryString).equals(resultArguments)
                && calls.stringCount(sample) == 3, "both Ceylon modes keep optional supplementary Character and Nothing");
        Iterable<Integer, Void> characterKeys = new CursorProbe(5, zero, past, one)::iterator;
        check(calls.observedStringCodePoint(sample, characterKeys) == 0x1f680 - 1 + 'z',
                "separate traverses optional Character result and keeps missing positions");

        var observed = new ArrayList<Object>();
        Correspondence<Integer,Integer> custom = new Correspondence<>() {
            @Override public boolean defines(Integer key) { observed.add(key); return key.longValue() == 0; }
            @Override public Integer get(Integer key) { observed.add(key); return key.longValue() == 0 ? first : null; }
            @Override public TypeDescriptor $correspondenceItem$() { return INTEGER; }
        };
        check(custom.definesAny(new CursorProbe(1, zero, past)) && observed.equals(List.of(zero)),
                "existing public Correspondence default invokes the virtual predicate");
        observed.clear();
        check(!custom.definesEvery(new CursorProbe(1, past, zero)) && observed.equals(List.of(past)),
                "public Correspondence uses the same short-circuiting checked body");
        observed.clear();
        var deferred = custom.getAll(Null.$TypeDescriptor$, new CursorProbe(3, past, zero));
        check(observed.isEmpty() && values(deferred).equals(Arrays.asList(null, first)) && observed.equals(List.of(past, zero)),
                "public lookup retains original virtual get and deferred order");
    }

    private static List<Object> values(Iterable<?, ?> iterable) {
        var cursor = iterable.iterator();
        var results = new ArrayList<>();
        for (var value = cursor.next(); value != finished_.get_(); value = cursor.next()) results.add(value);
        check(cursor.next() == finished_.get_(), "repeat uses canonical Finished");
        return results;
    }

    private static List<java.lang.String> texts(Iterable<?, ?> iterable) {
        return values(iterable).stream().map(Object::toString).toList();
    }

    private static List<TypeDescriptor> reified(Object value) { return ((ReifiedType) value).$getType$().arguments(); }

    private static List<java.lang.String> trace(ByteArrayOutputStream bytes) {
        return bytes.toString(StandardCharsets.UTF_8).lines().toList();
    }

    private static java.lang.reflect.Method method(Class<?> owner, Class<?> result, Class<?>... formals) {
        var found = Arrays.stream(owner.getDeclaredMethods()).filter(candidate -> candidate.getReturnType() == result
                && Arrays.equals(candidate.getParameterTypes(), formals)).findFirst().orElseThrow();
        found.setAccessible(true);
        return found;
    }

    private static void check(boolean condition, java.lang.String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static class CursorProbe implements Iterable<Integer, Null> {
        private final int budget;
        private final Object[] values;
        int opens;
        int pulls;
        CursorProbe(int budget, Object... values) { this.budget = budget; this.values = values; }
        public Iterator<Integer> iterator() {
            opens++;
            int[] index = {0};
            return () -> {
                check(++pulls <= budget, "excess cursor pull");
                return index[0] < values.length ? values[index[0]++] : finished_.get_();
            };
        }
    }

    private static final class Tail extends CursorProbe {
        final List<Long> lengths = new ArrayList<>();
        int sizes;
        int empties;
        Tail() { super(0); }
        @Override public boolean getEmpty() { empties++; return false; }
        @Override public long getSize() { sizes++; return 3; }
        @Override public boolean longerThan(long length) { lengths.add(length); return 3 > length; }
        @Override public boolean shorterThan(long length) { lengths.add(length); return 3 < length; }
    }

    private static final class CountOverride extends CursorProbe {
        int calls;
        CountOverride() { super(0); }
        @Override public long count(Callable<? extends Boolean> predicate) {
            calls++;
            check(predicate.$call$((Object) null) == true_.get_(), "checked predicate applies to null");
            return 73;
        }
    }

    private static final class BaseCountOverride extends BaseIterable<Integer, Null> {
        int calls;
        BaseCountOverride() { super(OPTIONAL, Null.$TypeDescriptor$); }
        @Override public Iterator<Integer> iterator() { throw new AssertionError("virtual count bypassed"); }
        @Override public long count(Callable<? extends Boolean> predicate) {
            calls++;
            check(predicate.$call$((Object) null) == true_.get_(), "checked BaseIterable predicate applies to null");
            return 73;
        }
    }
}
