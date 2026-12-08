import ceylon.language.Array;
import ceylon.language.Binary;
import ceylon.language.Character;
import ceylon.language.Exponentiable;
import ceylon.language.Float;
import ceylon.language.Integer;
import ceylon.language.Integral;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.OverflowException;
import ceylon.language.ParseException;
import ceylon.language.finished_;
import ceylon.language.formatInteger_;
import org.eclipse.ceylon.compiler.java.language.LongArray;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.CompleteIntegerCalls;
import java.nio.file.Path;
import java.util.List;

@SuppressWarnings({"unchecked", "deprecation"})
public final class CompleteIntegerObserver {
    private static final TypeDescriptor NULL = TypeDescriptor.klass(Null.class);
    private static final TypeDescriptor NOTHING = TypeDescriptor.NothingType;
    private static final TypeDescriptor INTEGER = Integer.$TypeDescriptor$;
    private static final TypeDescriptor CHARACTER = TypeDescriptor.klass(Character.class);

    static void verify(Path runtime, Path observer, Path producer) throws Exception {
        CategoryObserver.origin(CompleteIntegerObserver.class, observer);
        CategoryObserver.origin(CompleteIntegerCalls.class, producer);
        for (var owner : List.of(Integer.class, Integral.class, Binary.class, Exponentiable.class,
                LongArray.class, Array.class, Iterable.class, formatInteger_.class))
            CategoryObserver.origin(owner, runtime);

        var calls = new CompleteIntegerCalls();
        long[] storage = {4, -7, 2};
        var view = LongArray.getIntegerArray(storage);
        var javaView = LongArray.getArray(storage);
        check(List.of(((TypeDescriptor.Generic) view.$getType$()).getTypeArguments()).equals(List.of(INTEGER)) && view.toArray() == storage
                && javaView.toArray() == storage && javaView.getFromFirst(0) instanceof Long, "alias and type");
        var box = view.getFromFirst(0);
        check(calls.keep(box) == box && box.$getType$() == INTEGER, "identical native box reaches checked Integral");
        check(calls.modulo(box, 3) == 1 && modulo(box, Integer.instance(3)).longValue() == 1
                && box.remainder(Integer.instance(3)).longValue() == 1 && ((Integral<Integer>) box).divides(Integer.instance(8)),
                "checked, generic and direct Integral calls");
        check(calls.power(box, 2) == 16 && power(box, Integer.instance(2)).longValue() == 16, "generic virtual power");
        check(calls.set(box, 0) == 5 && calls.set(box, 63) == (4 | Long.MIN_VALUE)
                && calls.set(box, 64) == 4 && !box.get(-1), "native bits and out-of-range index");
        Binary<Integer> bits = box;
        check(bits.set$bit(63) && bits.set(63, false).longValue() == 4 && bits.clear(2).longValue() == 0,
                "native Binary defaults and overrides");
        expect(ceylon.language.AssertionError.class, () -> calls.modulo(box, -1));
        expect(ArithmeticException.class, () -> calls.modulo(box, 0));
        expect(ceylon.language.AssertionError.class, () -> calls.power(box, -1));
        expect(OverflowException.class, () -> Integer.neighbour(Long.MAX_VALUE, 1));
        expect(OverflowException.class, () -> Integer.offset(Long.MAX_VALUE, Long.MIN_VALUE));
        check(Integer.offsetSign(Long.MIN_VALUE, Long.MAX_VALUE) == -1
                && Integer.offset(Long.MAX_VALUE, Long.MAX_VALUE - 1) == 1, "endpoint sign and offset");
        long edge = 1L << 53;
        for (long limit : new long[]{edge, -edge}) {
            expect(OverflowException.class, () -> Integer.getFloat(limit));
            long inside = limit - Long.signum(limit);
            check(Integer.getFloat(inside) == (double) inside, "exact Float inside bound");
        }
        var floatBox = Float.instance(4.0);
        check(box.equals(floatBox) && floatBox.equals(box) && box.plus(Float.instance(0.5)).doubleValue() == 4.5
                && !Integer.instance(edge).equals(Float.instance(edge)), "mixed equality and arithmetic");
        check(Integer.valueOf("+004").longValue() == 4 && Integer.parse("4").equals(box), "Java and Ceylon parsing");
        expect(NumberFormatException.class, () -> Integer.valueOf("1k"));
        check(Integer.parse("1k").equals(Integer.instance(1000)), "native Ceylon suffix");

        var snapshot = view.sequence();
        storage[0] = 65536;
        check(calls.formatValue(view.getFromFirst(0).longValue(), 16, '_').equals("1_0000"), "live alias formatting");
        view.set(0, Integer.instance(16));
        check(storage[0] == 16 && javaView.getFromFirst(0) == 16 && snapshot.getFromFirst(0).equals(box),
                "boxed write and snapshot isolation");
        check(calls.sumValues(view) == 11 && calls.productValues(view) == -224
                && calls.lowestOr(view, 0) == -7, "checked native aggregate calls");
        verifyAggregates(calls);
        verifyFormatting();
        verifyFollow(runtime);
    }

    private static void verifyAggregates(CompleteIntegerCalls calls) {
        var indexed = new Indexed();
        check(Integer.sum(indexed) == -1 && Integer.product(indexed) == -56
                && Integer.min(NULL, indexed).equals(Integer.instance(-7))
                && Integer.max(NULL, indexed).equals(Integer.instance(4)), "indexed aggregates");
        check(indexed.visits.equals(List.of(-1L, 0L, 1L, 2L, -1L, 0L, 1L, 2L,
                -1L, 0L, 1L, 2L, -1L, 0L, 1L, 2L)), "indexed calls and acquisition order");
        var endpoints = LongArray.getIntegerArray(new long[]{Long.MAX_VALUE, Long.MIN_VALUE});
        check(Integer.min(NULL, endpoints).equals(Integer.instance(Long.MIN_VALUE))
                && Integer.max(NULL, endpoints).equals(Integer.instance(Long.MAX_VALUE)), "primitive array extrema");
        var empty = LongArray.getIntegerArray(new long[0]);
        check(Integer.sum(empty) == 0 && Integer.product(empty) == 1 && calls.lowestOr(empty, 99) == 99
                && Integer.min(NOTHING, empty) == null && Integer.max(NULL, empty) == null, "empty identities and native null");
        var pulls = new int[1];
        Iterable<Integer, java.lang.Void> stream = input(INTEGER, NOTHING, () -> () -> switch (pulls[0]++) {
            case 0 -> Integer.instance(-3);
            case 1 -> Integer.instance(6);
            default -> finished_.get_();
        });
        check(calls.strictMin(stream) == -3 && pulls[0] == 3, "checked nonempty streaming minimum");
        Iterable<Integer, java.lang.Void> dishonest = input(INTEGER, NOTHING, () -> () -> finished_.get_());
        var absence = expect(ceylon.language.AssertionError.class, () -> calls.strictMin(dishonest));
        check(absence.getMessage().contains("violated is Absent null"), "checked absence assertion");
        var failure = new IllegalStateException("native tail");
        Iterable<Integer, Null> throwing = input(INTEGER, NULL, () -> () -> { throw failure; });
        check(expect(IllegalStateException.class, () -> Integer.sum(throwing)) == failure, "native stream failure identity");
    }

    private static void verifyFormatting() {
        check(Integer.format$radix(9) == 10 && formatInteger_.formatInteger$radix(9) == 10
                && Integer.format$groupingSeparator(9, 10) == null
                && formatInteger_.formatInteger$groupingSeparator(9, 10) == null, "checked default suppliers");
        for (long value : new long[]{0, 999, 1000, -1000, Long.MIN_VALUE, Long.MAX_VALUE}) {
            check(Integer.format(value).equals(Long.toString(value))
                    && Integer.format(value).equals(formatInteger_.formatInteger(value)), "unary format");
            for (int radix = 2; radix <= 36; radix++) {
                var formatted = Integer.format(value, radix);
                check(formatted.equals(Long.toString(value, radix))
                        && formatted.equals(formatInteger_.formatInteger(value, radix))
                        && Integer.parse(formatted, radix).equals(Integer.instance(value)), "format/read round trip");
            }
        }
        checkFormat(999, 10, '_', "999");
        checkFormat(-1000, 10, '_', "-1_000");
        checkFormat(65536, 16, '_', "1_0000");
        checkFormat(16, 2, '_', "1_0000");
        checkFormat(32768, 8, '_', "100000");
        checkFormat(35, 36, '_', "z");
        checkFormat(Long.MIN_VALUE, 10, '_', "-9_223_372_036_854_775_808");
        checkFormat(Long.MAX_VALUE, 10, 0x1f680, "9🚀223🚀372🚀036🚀854🚀775🚀807");
        check(Integer.parse("1_000") instanceof ParseException, "grouped output is outside parser input");
        for (long radix : new long[]{1, 37}) {
            var failure = expect(ceylon.language.AssertionError.class, () -> Integer.format(0, radix, Character.instance('-')));
            check(failure.getMessage().contains("minRadix <= radix <= maxRadix"), "radix checked before separator and zero");
        }
        for (int invalid : new int[]{'-', 0x0662, 'é'}) {
            var failure = expect(ceylon.language.AssertionError.class, () -> Integer.format(0, 8, Character.instance(invalid)));
            check(failure.getMessage().contains("groupingSeparator may not be"), "separator checked on zero and ungrouped radix");
        }
    }

    private static void verifyFollow(Path runtime) throws Exception {
        var effects = new int[3];
        var tailType = TypeDescriptor.union(INTEGER, NULL);
        Iterable<Integer, Null> tail = input(tailType, NULL, () -> {
            effects[1]++;
            return new Iterator<>() {
                private int index;
                public Object next() {
                    effects[2]++;
                    return switch (index++) {
                        case 0 -> Integer.instance(5);
                        case 1 -> null;
                        default -> finished_.get_();
                    };
                }
            };
        });
        var head = Character.instance('X');
        var result = tail.follow(CHARACTER, head(effects, head));
        CategoryObserver.origin(result.getClass(), runtime);
        var descriptor = ((ReifiedType) result).$getType$();
        var arguments = List.of(((TypeDescriptor.Generic) descriptor).getTypeArguments());
        check(arguments.size() == 2 && arguments.get(1) == NOTHING
                && arguments.getFirst().equals(TypeDescriptor.union(CHARACTER, INTEGER, NULL)),
                "heterogeneous union and Nothing absence");
        var first = result.iterator();
        var second = result.iterator();
        check(effects[0] == 1 && effects[1] == 0 && first.next() == head && effects[1] == 0, "eager head and lazy tail");
        check(second.next() == head && first.next().equals(Integer.instance(5)) && first.next() == null
                && first.next() == finished_.get_() && effects[2] == 3 && first.next() == finished_.get_(),
                "terminal null, canonical Finished and no tail overread");
        check(second.next().equals(Integer.instance(5)) && second.next() == null && effects[1] == 2, "independent cursors");
        var failure = new IllegalStateException("follow tail");
        Iterable<Integer, Null> throwing = input(INTEGER, NULL, () -> { throw failure; });
        var cursor = throwing.follow(CHARACTER, head).iterator();
        check(cursor.next() == head && expect(IllegalStateException.class, cursor::next) == failure, "exception from lazy acquisition");
        Iterable<Integer, Null> throwingRead = input(INTEGER, NULL, () -> () -> { throw failure; });
        var reader = throwingRead.follow(CHARACTER, head).iterator();
        check(reader.next() == head && expect(IllegalStateException.class, reader::next) == failure, "exception from lazy pull");
    }

    private static <A> Iterable<Integer, A> input(TypeDescriptor element, TypeDescriptor absent,
            java.util.function.Supplier<Iterator<Integer>> iterator) {
        return new ceylon.language.impl.BaseIterable<>(element, absent) {
            public Iterator<Integer> iterator() { return iterator.get(); }
        };
    }

    private static final class Indexed extends ceylon.language.impl.BaseList<Integer> {
        Indexed() { super(INTEGER); }
        public Integer getLastIndex() { return Integer.instance(data.length - 1); }
        private final long[] data = {4, -7, 2};
        private final java.util.ArrayList<Long> visits = new java.util.ArrayList<>();

        public long getSize() { visits.add(-1L); return data.length; }
        public Integer getFromFirst(long index) {
            visits.add(index);
            return Integer.instance(data[(int) index]);
        }
        public ceylon.language.List<Integer> getRest() { throw new AssertionError("indexed rest"); }
    }

    private static Character head(int[] effects, Character value) {
        effects[0]++;
        return value;
    }

    private static void checkFormat(long value, int radix, int separator, String expected) {
        var character = Character.instance(separator);
        check(Integer.format(value, radix, character).equals(expected)
                && formatInteger_.formatInteger(value, radix, character).equals(expected), "format " + value + "/" + radix);
    }

    private static <T extends Integral<T>> T modulo(Integral<T> input, T modulus) {
        return input.modulo(modulus);
    }

    private static <T extends Exponentiable<T, O>, O extends ceylon.language.Numeric<O>> T power(Exponentiable<T, O> input, O exponent) {
        return input.power(exponent);
    }

    private static <E extends Throwable> E expect(Class<E> type, Runnable action) {
        try {
            action.run();
        } catch (Throwable failure) {
            if (type.isInstance(failure)) return type.cast(failure);
            throw new AssertionError("wrong exception for " + type, failure);
        }
        throw new AssertionError("missing " + type);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
