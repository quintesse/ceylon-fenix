import ceylon.language.Boolean;
import ceylon.language.Callable;
import ceylon.language.Character;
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
