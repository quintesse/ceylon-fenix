import ceylon.language.Array;
import ceylon.language.Character;
import ceylon.language.Exponentiable;
import ceylon.language.Float;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Number;
import ceylon.language.ParseException;
import ceylon.language.finished_;
import ceylon.language.larger_;
import producer.MixedFloatCalls;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.DoubleArray;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class MixedFloatObserver {
    private static final TypeDescriptor NULL = TypeDescriptor.klass(Null.class);

    static void verify(Path runtime, Path observer, Path producer) throws java.lang.Exception {
        CategoryObserver.origin(MixedFloatObserver.class, observer);
        CategoryObserver.origin(MixedFloatCalls.class, producer);
        for (var owner : List.of(Float.class, Array.class, Number.class, Exponentiable.class, ParseException.class,
                ceylon.language.String.class, ceylon.language.StringBuilder.class, TypeDescriptor.class))
            CategoryObserver.origin(owner, runtime);
        for (var helper : List.of("parseFloat_", "parseFloatInternal_", "formatFloat_",
                "StringBuilder$1stringBuilderIterator_"))
            CategoryObserver.origin(Class.forName("ceylon.language." + helper), runtime);
        check(!TypeDescriptor.NothingType.containsNull() && TypeDescriptor.NothingType != NULL
                && NULL.containsNull(), "canonical distinct bottom descriptor");

        var calls = new MixedFloatCalls();
        double[] values = {-0.0, +0.0, 16.0, Double.NaN};
        Array<Float> view = DoubleArray.getFloatArray(values);
        Array<Double> javaView = DoubleArray.getArray(values);
        check(java.util.List.of(((TypeDescriptor.Generic) view.$getType$()).getTypeArguments()).equals(List.of(Float.$TypeDescriptor$)), "array element reification");
        check(javaView.getFromFirst(0) instanceof Double, "sibling Java Double carrier");
        check(view.toArray() == values && javaView.toArray() == values, "both alias the same primitive storage");
        Float negativeZero = view.getFromFirst(0);
        check(calls.keep(negativeZero) == negativeZero && negativeZero.$getType$() == Float.$TypeDescriptor$, "same native box in checked Number");
        bits(calls.magnitude(negativeZero), +0.0, "checked native magnitude of negative zero");
        bits(magnitude(negativeZero).doubleValue(), +0.0, "erased generic native magnitude");
        var sixteen = view.getFromFirst(2);
        check(calls.power(sixteen, 0.5) == 4.0 && power(sixteen, Float.instance(0.5)).doubleValue() == 4.0,
                "checked and independently compiled fractional virtual powers");
        check(calls.powerOfInteger(sixteen, 2) == 256.0 && ((Number<Float>) sixteen).powerOfInteger(-1).doubleValue() == 0.0625,
                "checked and raw Number integer-power bridges");
        check(calls.compare(sixteen, 1.0) == larger_.get_(), "checked virtual comparison");
        try {
            calls.compare(view.getFromFirst(3), 1.0);
            throw new AssertionError("NaN compare accepted");
        } catch (ceylon.language.Exception failure) {
            check(failure.getMessage().equals("NaN is not comparable"), "selected boxed Exception message");
        }
        check(view.getFromFirst(3).compareTo(sixteen) > 0 && !view.getFromFirst(3).equals(view.getFromFirst(3)),
                "Java ordering and Ceylon nominal NaN equality");
        values[2] = 9.0;
        check(calls.power(view.getFromFirst(2), 0.5) == 3.0, "primitive write reaches the checked view");
        view.set(2, Float.instance(25.0));
        check(values[2] == 25.0 && javaView.getFromFirst(2) == 25.0, "boxed write reaches both views");
        var snapshot = view.sequence();
        var cursor = view.iterator();
        bits(((Float) cursor.next()).doubleValue(), -0.0, "iterator negative zero");
        bits(((Float) cursor.next()).doubleValue(), +0.0, "iterator positive zero");
        values[2] = 36.0;
        check(((Float) cursor.next()).doubleValue() == 36.0 && ((Float) cursor.next()).getUndefined()
                && cursor.next() == finished_.get_(), "live iterator and canonical Finished");
        bits(snapshot.getFromFirst(0).doubleValue(), -0.0, "snapshot negative zero");
        bits(snapshot.getFromFirst(1).doubleValue(), +0.0, "snapshot positive zero");
        check(snapshot.getFromFirst(2).doubleValue() == 25.0 && snapshot.getFromFirst(3).getUndefined(), "snapshot isolation and NaN");

        Array<Float> aggregate = DoubleArray.getFloatArray(new double[]{4.0, -3.0, 8.0, 2.0});
        assertAggregates(aggregate, 11.0, -192.0, -3.0, 8.0);
        var indexed = new Indexed(4.0, -3.0, 8.0, 2.0);
        assertAggregates(indexed, 11.0, -192.0, -3.0, 8.0);
        check(indexed.reads.equals(List.of(-1L, 0L, 1L, 2L, 3L, -1L, 0L, 1L, 2L, 3L,
                -1L, 0L, 1L, 2L, 3L, -1L, 0L, 1L, 2L, 3L)), "native List slot order");
        var plain = new Plain(4.0, -3.0, 8.0, 2.0);
        check(Float.sum(plain) == 11.0 && Float.product(plain) == -192.0
                && asFloat(Float.max(NULL, plain)) == 8.0, "plain iterable aggregates");
        var plainMinimum = asFloat(Float.min(NULL, plain));
        check(plain.opens == 4 && plain.pulls == 20, "one traversal to Finished per aggregate");
        check(((Float) plain.getFromFirst(1)).doubleValue() == -3.0 && plain.pulls == 22, "checked inherited Iterable index stops at match");
        check(calls.lowest(aggregate).doubleValue() == -3.0, "checked nullable minimum of live array");
        var guaranteed = new ceylon.language.impl.BaseIterable<Float, Void>(Float.$TypeDescriptor$, TypeDescriptor.NothingType) {
            public Iterator<Float> iterator() { return new Plain(7.0, -3.0, 5.0).iterator(); }
        };
        check(calls.strictMin(guaranteed) == -3.0, "checked Nothing minimum");
        var empty = new Plain();
        check(Float.sum(empty) == 0 && Float.product(empty) == 1 && Float.min(NULL, empty) == null && Float.max(NULL, empty) == null
                && calls.lowest(empty) == null, "empty native and checked Null results");
        try {
            calls.strictMin(new ceylon.language.impl.BaseIterable<Float, Void>(Float.$TypeDescriptor$, TypeDescriptor.NothingType) {
                public Iterator<Float> iterator() { return () -> finished_.get_(); }
            });
            throw new AssertionError("falsely nonempty source accepted");
        } catch (ceylon.language.AssertionError failure) {
            check(failure.getMessage().equals("Assertion failed" + java.lang.System.lineSeparator() + "\tviolated is Absent null"), "checked Nothing assertion");
        }
        check(Float.min(TypeDescriptor.NothingType, empty) == null, "raw native Nothing result stays null");
        var plainZeroMinimum = asFloat(Float.min(NULL, new Plain(+0.0, -0.0)));
        bits(asFloat(Float.min(NULL, DoubleArray.getFloatArray(new double[]{+0.0, -0.0}))), -0.0, "array minimum signed zero");
        bits(asFloat(Float.max(NULL, new Plain(-0.0, +0.0))), +0.0, "maximum signed zero");
        check(Double.isNaN(asFloat(Float.min(NULL, new Plain(2.0, Double.NaN))))
                && asFloat(Float.max(NULL, new Plain(2.0, Double.POSITIVE_INFINITY))) == Double.POSITIVE_INFINITY,
                "native NaN and infinite extrema");
        check(calls.parse("1.25k") instanceof Float parsed && parsed.doubleValue() == 1250.0, "checked suffix parsing");
        check(Float.parse("1e-2") instanceof Float fraction && fraction.doubleValue() == 0.01, "native decimal conversion");
        check(calls.parse("1.2q") instanceof ParseException failure && !failure.getMessage().isBlank(), "genuine parse error");
        check(ceylon.language.parseFloat_.parseFloat(ceylon.language.String.instance("bad")) == null, "nullable parse wrapper");
        check(calls.format(23.5).equals("23.5") && Float.format(23.5, 2).equals("23.50")
                && Float.format(1.25, 0, 1).equals("1.2") && Float.format(12.5, 1, 1, 0x066b).equals("12٫5")
                && Float.format(12345.5, 1, 1, 0x066b, Character.instance(0x202f)).equals("12 345٫5"), "five native formatting arities");
        check(Float.format(-12345.625, 2, 2, '.', Character.instance(',')).equals("-12,345.62")
                && Float.format(-0.004, 2, 2, '.', null).equals("0.00"), "negative digit span and suppressed rounded minus");
        check(Float.format(Double.NaN).equals("NaN") && Float.format(Double.POSITIVE_INFINITY).equals("Infinity"), "special formatting");
        check(!Float.equals(3.5, Double.valueOf(3.5)) && !Float.instance(3.5).equals(Double.valueOf(3.5)),
                "native Float is distinct from a Java Double");
        long boundary = 1L << 53;
        for (long integer : new long[]{-boundary - 1, -boundary, -boundary + 1, boundary - 1, boundary, boundary + 1}) {
            boolean expected = -boundary < integer && integer < boundary;
            var box = ceylon.language.Integer.instance(integer);
            check(Float.equals((double) integer, box) == expected && Float.instance((double) integer).equals(box) == expected,
                    "mixed integer equality near 2^53 at " + integer);
        }
        check(plainMinimum == -3.0 && Double.doubleToRawLongBits(plainZeroMinimum) == Long.MIN_VALUE,
                "plain iterable minima must preserve order and negative zero");
    }

    private static <T extends Number<T>> T magnitude(Number<T> value) { return value.getMagnitude(); }
    private static <T extends Exponentiable<T, E>, E extends ceylon.language.Numeric<E>> T power(Exponentiable<T, E> value, E exponent) {
        return value.power(exponent);
    }

    private static double asFloat(Object value) { return ((Float) value).doubleValue(); }
    private static void assertAggregates(Iterable<Float, ?> values, double sum, double product, double minimum, double maximum) {
        check(Float.sum(values) == sum && Float.product(values) == product && asFloat(Float.min(NULL, values)) == minimum
                && asFloat(Float.max(NULL, values)) == maximum, "native aggregate branches");
    }

    private static final class Plain extends ceylon.language.impl.BaseIterable<Float, Null> {
        private final double[] values;
        int opens, pulls;
        Plain(double... values) { super(Float.$TypeDescriptor$, NULL); this.values = values; }
        @Override public Iterator<Float> iterator() {
            opens++;
            return new Iterator<>() {
                int next;
                @Override public Object next() {
                    pulls++;
                    if (next < values.length) return Float.instance(values[next++]);
                    if (next++ == values.length) return finished_.get_();
                    throw new AssertionError("read after Finished");
                }
            };
        }
    }

    private static final class Indexed extends ceylon.language.impl.BaseList<Float> {
        private final double[] values;
        final List<Long> reads = new ArrayList<>();
        Indexed(double... values) { super(Float.$TypeDescriptor$); this.values = values; }
        @Override public long getSize() { reads.add(-1L); return values.length; }
        @Override public Float getFromFirst(long index) { reads.add(index); return Float.instance(values[(int) index]); }
        @Override public ceylon.language.Integer getLastIndex() {
            return ceylon.language.Integer.instance(values.length - 1);
        }
        @Override public ceylon.language.List<Float> getRest() { throw new AssertionError("indexed branch used rest"); }
    }

    private static void bits(double actual, double expected, String label) {
        check(Double.doubleToRawLongBits(actual) == Double.doubleToRawLongBits(expected), label);
    }
    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }
}
