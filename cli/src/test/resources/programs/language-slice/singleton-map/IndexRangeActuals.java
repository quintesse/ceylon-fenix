import ceylon.language.Array;
import ceylon.language.Byte;
import ceylon.language.Character;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Measure;
import ceylon.language.Null;
import ceylon.language.OverflowException;
import ceylon.language.Range;
import ceylon.language.Sequence;
import ceylon.language.Span;
import ceylon.language.String;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.measure_;
import ceylon.language.span_;
import consumer.IndexRangeCalls;
import java.util.List;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class IndexRangeActuals {
    private static final TypeDescriptor INTEGER = Integer.$TypeDescriptor$;
    private static final TypeDescriptor CHARACTER = Character.$TypeDescriptor$;
    private static final TypeDescriptor BYTE = Byte.$TypeDescriptor$;
    private static final Object FINISHED = finished_.get_();
    private static final Object EMPTY = empty_.get_();

    public static void verify() throws ReflectiveOperationException {
        var caller = new IndexRangeCalls();
        nativeRoutes(caller);
        virtualDispatch(caller);
        rangeBodies(caller);
    }

    @SuppressWarnings("unchecked")
    private static void nativeRoutes(IndexRangeCalls caller) throws ReflectiveOperationException {
        var input = new Array<>(INTEGER, Array.ofSize_, 2, Integer.instance(10));
        var tuple = (Sequence<Integer>) (Sequence<?>) Tuple.pair(INTEGER, INTEGER, Integer.instance(10), Integer.instance(20));
        var boxed = String.instance("🚀x");
        var array = (Measure<?>) input.indexes();
        var sequence = (Span<?>) tuple.indexes();
        require(caller.indexes(input) instanceof Measure<?> && caller.sequence(tuple) instanceof Span<?>
                && caller.keys(tuple) instanceof Span<?> && caller.sequentialKeys(tuple) instanceof Span<?>, "registered caller routes");
        require(caller.text("🚀x") instanceof Span<?> && caller.textKeys("🚀x") instanceof Span<?>
                && boxed.indexes() instanceof Measure<?> && boxed.getKeys() instanceof Span<?>, "distinct String routes");
        require(caller.textKeyScore("🚀x") == 21 && caller.textKeyScore("") == -1, "saved String keys metadata and indexed reads");
        var staticText = (Span<?>) String.indexes("🚀x");
        require(array.getSize() == 2 && sequence.getSize() == 2 && staticText.getSize() == 2
                && boxed.indexes().equals(staticText) && staticText.equals(boxed.indexes()), "code points, not UTF-16 units");
        require(caller.text("") == EMPTY && caller.textKeys("") == EMPTY && caller.emptyIndexes(empty_.get_()) == EMPTY
                && caller.emptyKeys(empty_.get_()) == EMPTY, "canonical empty from exact branches");
        require(caller.guarded(caller.indexes(input)) == 1 && caller.guarded(caller.text("")) == -8
                && caller.walk(caller.indexes(input)) == 1 && caller.walk(caller.text("")) == 0, "separate range guard and traversal");
        require(array.$getType$().equals(TypeDescriptor.klass(Measure.class, INTEGER))
                && sequence.$getType$().equals(TypeDescriptor.klass(Span.class, INTEGER))
                && array.getClass().getClassLoader() == Range.class.getClassLoader(), "authentic range owners and reification");

        var holder = Class.forName("org.eclipse.ceylon.fenix.generated.Program", false, IndexRangeActuals.class.getClassLoader());
        var method = java.util.Arrays.stream(holder.getDeclaredMethods())
                .filter(candidate -> java.util.Arrays.equals(candidate.getParameterTypes(),
                        new Class<?>[]{Array.class, Sequence.class, java.lang.String.class}))
                .findFirst().orElseThrow();
        method.setAccessible(true);
        require(method.invoke(null, input, tuple, "🚀x").equals(211L)
                && method.invoke(null, new Array<Integer>(INTEGER, Array.ofSize_, 0, null), tuple, "x").equals(-1L),
                "ordinary captured public range");
    }

    private static void virtualDispatch(IndexRangeCalls caller) {
        var sizeCalls = new int[]{0};
        Iterable<Integer, Null> source = new Iterable<>() {
            @Override public long getSize() { return ++sizeCalls[0] == 1 ? 3 : 0; }
            @Override public Iterator<Integer> iterator() { throw new AssertionError("indexes must dispatch size only"); }
        };
        require(((Range<?>) caller.indexes(source)).getSize() == 3 && caller.indexes(source) == EMPTY && sizeCalls[0] == 2,
                "virtual size once per call");

        var lastCalls = new int[]{0};
        var custom = new Sequence<Integer>() {
            @Override public long getSize() { throw new AssertionError("Sequence must dispatch virtual lastIndex"); }
            @Override public long getLastIndex() { lastCalls[0]++; return 6; }
            @Override public Integer getFirst() { return Integer.instance(0); }
            @Override public Integer getFromFirst(long index) { return null; }
            @Override public Iterator<Integer> iterator() { return () -> FINISHED; }
            @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Sequence.class, INTEGER); }
        };
        require(caller.sequence(custom).getLast().longValue() == 6 && caller.keys(custom).getLast().longValue() == 6
                && lastCalls[0] == 2, "independently implemented Sequence virtual lastIndex");
        var marker = span_.span(INTEGER, Integer.instance(3), Integer.instance(5));
        var refined = new Sequence<Integer>() {
            @Override public long getSize() { throw new AssertionError("keys must dispatch virtual indexes"); }
            @Override public Range<Integer> indexes() { return marker; }
            @Override public Integer getFirst() { return Integer.instance(0); }
            @Override public Integer getFromFirst(long index) { return null; }
            @Override public Iterator<Integer> iterator() { return () -> FINISHED; }
            @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Sequence.class, INTEGER); }
        };
        require(caller.keys(refined) == marker, "keys preserves actual indexes refinement");
    }

    private static void rangeBodies(IndexRangeCalls caller) {
        var measured = new Measure<>(INTEGER, Integer.instance(4), 3);
        var ascending = new Span<>(INTEGER, Integer.instance(4), Integer.instance(6));
        var descending = new Span<>(INTEGER, Integer.instance(6), Integer.instance(4));
        require(measured.equals(ascending) && ascending.equals(measured) && measured.getHash() == ascending.getHash()
                && !ascending.equals(descending), "actual range overrides and structural hash");
        require(measured.getLast().longValue() == 6 && measured.getLastIndex() == 2 && measured.getFromFirst(-1) == null
                && measured.getFromFirst(3) == null && measured.getRest() instanceof Measure<?> rest && rest.getSize() == 2,
                "checked Measure reads, bounds and rest");
        require(ascending.getIncreasing() && descending.getDecreasing() && descending.getFromFirst(1).longValue() == 5
                && descending.getRest() instanceof Span<?> rest && rest.getSize() == 2 && descending.getReversed().equals(ascending),
                "checked Span direction, indexed reads, rest and reversal");
        require(measured.getCoalesced() == measured && ascending.getDistinct() == ascending
                && ascending.shifted(0) == ascending && measured.shifted(2).getFirst().longValue() == 6
                && ascending.getString().equals("4..6") && measured.getString().equals("4:3"), "identity, shift and rendering");
        require(measured.includesRange(ascending) && ascending.includesRange(measured)
                && descending.includesRange(descending) && !measured.includesRange(descending)
                && !descending.includesRange(measured) && measured.contains(Integer.instance(5))
                && !measured.contains(Character.instance(5)) && !ascending.contains(null), "membership respects actual range cases and reification");
        require(caller.contains(measured, 5) && !caller.contains(measured, 3)
                && caller.rangeHash(measured) == caller.rangeHash(ascending) && caller.rendered(descending).equals("6..4"),
                "separately compiled range bodies");
        require(caller.shorter(ascending, 0) && caller.shorter(ascending, -1) && !caller.shorter(ascending, 3)
                && caller.shorter(ascending, 4) && !caller.shorter(measured, 0) && caller.shorter(measured, 4),
                "original Span and Measure thresholds");
        require(caller.savedSlices(new Span<>(INTEGER, Integer.instance(9), Integer.instance(5))) == 79,
                "checked public span and subscript reach the distinct original bounds");
        var first = descending.iterator();
        var second = descending.iterator();
        require(first.next().equals(Integer.instance(6)) && first.next().equals(Integer.instance(5))
                && second.next().equals(Integer.instance(6)) && first.next().equals(Integer.instance(4))
                && first.next() == FINISHED && first.next() == FINISHED, "independent Span cursors and finished singleton");

        require(caller.counted(4, 0) == EMPTY && measure_.measure(INTEGER, Integer.instance(4), -2) == EMPTY,
                "nonpositive factory branches bypass construction");
        try {
            new Measure<>(INTEGER, Integer.instance(4), 0);
            throw new AssertionError("invalid direct measure");
        } catch (ceylon.language.AssertionError expected) {
            require(expected.getMessage().equals("must be nonempty\n\tviolated size > 0"), "checked assertion");
        }

        var boundary = new Measure<>(INTEGER, Integer.instance(Long.MAX_VALUE), 2);
        var wrapping = boundary.iterator();
        require(wrapping.next().equals(Integer.instance(Long.MAX_VALUE)) && wrapping.next().equals(Integer.instance(Long.MIN_VALUE))
                && wrapping.next() == FINISHED && boundary.getFromFirst(-1) == null, "wrapping successor precedes checked neighbour");
        overflow(boundary::getLast);
        overflow(() -> boundary.getFromFirst(1));
        var huge = span_.span(INTEGER, Integer.instance(0), Integer.instance(Long.MAX_VALUE));
        overflow(huge::getSize);
        require(huge.getFromFirst(-1) == null && huge.getFirst().longValue() == 0, "huge span remains lazy");
        var high = span_.span(INTEGER, Integer.instance(Long.MAX_VALUE - 1), Integer.instance(Long.MAX_VALUE));
        overflow(() -> high.getFromFirst(2));

        var characters = caller.characters('a', 'c');
        require(characters.$getType$().equals(TypeDescriptor.klass(Span.class, CHARACTER))
                && characters.getLast().intValue() == 'c' && characters.contains(Character.instance('b'))
                && !characters.contains(Integer.instance('b')) && caller.guarded(characters) == -8,
                "second real Enumerable and reified guard at the erased union boundary");
        var bytes = span_.span(BYTE, Byte.instance((byte)254), Byte.instance((byte)1));
        var recursive = bytes.iterator();
        for (var expected : List.of(254, 255, 0, 1))
            require(recursive.next().equals(Byte.instance((byte)expected.intValue())), "original recursive cursor");
        require(recursive.next() == FINISHED && bytes.getSize() == 4 && bytes.getReversed().getFirst().equals(Byte.instance((byte)1)),
                "recursive range reversal uses the real Sequence view");
    }

    private static void overflow(Runnable demand) {
        try {
            demand.run();
            throw new AssertionError("expected checked range overflow");
        } catch (OverflowException expected) {
            // The original Enumerable slot is responsible for this failure.
        }
    }

    private static void require(boolean condition, java.lang.String detail) {
        if (!condition) throw new AssertionError(detail);
    }
}
