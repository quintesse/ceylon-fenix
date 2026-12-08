import ceylon.language.ArraySequence;
import ceylon.language.Integer;
import ceylon.language.Iterator;
import ceylon.language.Range;
import ceylon.language.Sequence;
import ceylon.language.Sequential;
import ceylon.language.Singleton;
import ceylon.language.Tuple;
import ceylon.language.apply_;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.span_;
import ceylon.language.unflatten_;
import consumer.VariadicArgumentCalls;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.eclipse.ceylon.compiler.java.Util;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.VariadicCallableProvider;

public final class VariadicSequenceActuals {
    private static final TypeDescriptor INTEGER = Integer.$TypeDescriptor$;
    private static final TypeDescriptor ANYTHING = TypeDescriptor.klass(ceylon.language.Anything.class);
    private static final TypeDescriptor CELL = TypeDescriptor.union(INTEGER,
            TypeDescriptor.klass(ceylon.language.Null.class), TypeDescriptor.klass(Sequential.class, INTEGER));
    private static final TypeDescriptor ARGS = TypeDescriptor.klass(Sequential.class, ANYTHING);

    public static void verify() {
        var provider = new VariadicCallableProvider();
        var consumer = new VariadicArgumentCalls();
        var escaped = provider.escape(20);
        require(escaped.$getVariadicParameterIndex$() == 0 && provider.escapeFour(20).$getVariadicParameterIndex$() == 4);
        require(consumer.forward(escaped, integers(2, 3)) == 22);
        require(consumer.forward(escaped, empty_.get_()) == 120);
        require(consumer.forwardFixed(escaped) == 26);
        require(consumer.forwardFour(provider.escapeFour(1), integers(10, 20, 30, 40)) == 201);
        require(consumer.forwardFour(provider.escapeFour(1), integers(10, 20, 30, 40, 5)) == 106);
        require(consumer.forwardNonempty(provider.escapeNonempty(2), integers(3, 4)) == 5);
        require(consumer.inline(10) == 33);
        require(((ReifiedType) escaped).$getType$().arguments().equals(
                List.of(INTEGER, TypeDescriptor.klass(Sequential.class, INTEGER))));

        var nested = integers(33, 34);
        Object[] values = {Integer.instance(21), null, nested, Integer.instance(24), Integer.instance(25), Integer.instance(26)};
        for (short index = 0; index <= 4; index++) {
            for (int size : new int[]{index, index + 1, values.length}) {
                var log = new ArrayList<java.lang.String>();
                var cells = Arrays.copyOf(values, size);
                var source = new Observed(cells, log);
                var target = new Recorder(index, log);
                require(apply_.apply(INTEGER, ARGS, target, source).longValue() == 42);
                checkRoute(size, index, cells, source, target, log);
                log.clear();
                require(unflatten_.unflatten(INTEGER, ARGS, target).$call$(source).longValue() == 42);
                checkRoute(size, index, cells, source, target, log);
            }
        }

        var log = new ArrayList<java.lang.String>();
        var source = new Observed(values, log);
        var target = new Recorder((short) 0, log);
        Util.apply(target, source, CELL);
        require(target.tail instanceof ArraySequence<?> && target.tail != source);
        require(((ReifiedType) target.tail).$getType$().arguments().equals(List.of(CELL)));
        sameContents(values, target.tail);
        require(log.subList(0, 4).equals(List.of("index", "size", "empty", "empty")));
        var ending = new Observed(new Object[]{Integer.instance(7), nested, null}, new ArrayList<>());
        var prefixed = new Recorder((short) 1, new ArrayList<>());
        Util.apply(prefixed, ending, CELL);
        require(prefixed.tail instanceof ArraySequence<?>);
        sameContents(new Object[]{nested, null}, prefixed.tail);
        var emptySlice = new Observed(new Object[]{Integer.instance(1), Integer.instance(2)}, new ArrayList<>()) {
            @Override public Sequential<? extends Object> spanFrom(Integer index) { return empty_.get_(); }
        };
        Util.apply(prefixed, emptySlice, CELL);
        require(prefixed.tail == empty_.get_());

        var failure = new IllegalStateException("variadic callback sentinel");
        var throwing = new AbstractCallable<Integer>(INTEGER, ARGS, "throws", (short) 1) {
            @Override public Integer $callvariadic$(Object head, Sequential<?> tail) { throw failure; }
        };
        try {
            consumer.forwardFour(throwing, integers(1, 2, 3, 4, 5));
            throw new AssertionError("Expected callback failure");
        } catch (IllegalStateException observed) {
            require(observed == failure);
        }

        var range = (Range<?>) span_.span(INTEGER, Integer.instance(9), Integer.instance(12));
        var joined = Tuple.instance(INTEGER, new Object[]{Integer.instance(7), Integer.instance(8)}, range);
        require(joined.$getType$().arguments().getFirst().equals(INTEGER));
        numericContents(joined.span(Integer.instance(-2), Integer.instance(1)), 7, 8);
        numericContents(joined.span(Integer.instance(1), Integer.instance(0)), 8, 7);
        numericContents(joined.span(Integer.instance(2), Integer.instance(3)), 9, 10);
        numericContents(joined.span(Integer.instance(4), Integer.instance(2)), 11, 10, 9);
        numericContents(joined.span(Integer.instance(1), Integer.instance(4)), 8, 9, 10, 11);
        numericContents(joined.span(Integer.instance(4), Integer.instance(1)), 11, 10, 9, 8);
        numericContents(joined.span(Integer.instance(99), Integer.instance(-5)), 12, 11, 10, 9, 8, 7);
        require(joined.spanFrom(Integer.instance(6)) == empty_.get_());
        require(joined.span(Integer.instance(-4), Integer.instance(-1)) == empty_.get_());
        try {
            joined.span(Integer.instance(java.lang.Long.MAX_VALUE), Integer.instance(0));
            throw new AssertionError("Expected checked Integer narrowing");
        } catch (ceylon.language.OverflowException expected) {
            require(expected.getMessage() != null);
        }
        var singleton = new Singleton<>(INTEGER, Integer.instance(7));
        require(singleton.span(Integer.instance(7), Integer.instance(-4)) == singleton);
        require(singleton.spanFrom(Integer.instance(0)) == singleton);
        require((Sequential<?>)singleton.spanFrom(Integer.instance(1)) == empty_.get_());
        require(empty_.get_().span(Integer.instance(7), Integer.instance(-4)) == empty_.get_());
        require(empty_.get_().spanFrom(Integer.instance(100)) == empty_.get_());

        var independent = new Observed(values, new ArrayList<>());
        require(independent.span(Integer.instance(-2), Integer.instance(100)) == independent);
        require(independent.span(Integer.instance(1), Integer.instance(2)) instanceof ArraySequence<?>);
        sameContents(new Object[]{null, nested}, independent.span(Integer.instance(1), Integer.instance(2)));
        sameContents(new Object[]{nested, null}, independent.span(Integer.instance(2), Integer.instance(1)));
        require(independent.getReversed().getReversed() == independent);
        numericContents(consumer.slice(joined, 4, 2), 11, 10, 9);
        numericContents(consumer.retained(range, 1), 8, 9, 10, 11, 12);
    }

    private static void checkRoute(int size, int index, Object[] cells, Observed source, Recorder target,
                                   List<java.lang.String> log) {
        var trace = new ArrayList<>(List.of("index", "size"));
        if (index >= 4 && size >= 4) {
            trace.addAll(List.of("size", "size", "iterator"));
            for (int i = 0; i < index; i++) trace.add("pull:" + i);
        } else {
            for (int i = 0; i < index; i++) trace.add("read:" + i);
        }
        for (int i = 0; i < index; i++) require(target.prefix[i] == cells[i]);
        if (size > index) {
            if (index > 0) trace.add("span:" + index);
            trace.add("packed:" + index);
            if (index == 0) require(target.tail == source);
        } else {
            trace.add("ordinary:" + index);
            require(target.tail == null);
        }
        require(log.equals(trace), "Unexpected dispatch " + log + ", expected " + trace);
        if (target.tail != null) sameContents(Arrays.copyOfRange(cells, index, size), target.tail);
        log.clear();
    }

    private static Tuple<?, ?, ?> integers(long... values) {
        return Tuple.instance(INTEGER, Arrays.stream(values).mapToObj(Integer::instance).toArray());
    }

    private static void numericContents(Sequential<?> sequence, long... expected) {
        require(sequence.getSize() == expected.length);
        var cursor = sequence.iterator();
        for (var value : expected) require(((Integer)cursor.next()).longValue() == value);
        require(cursor.next() == finished_.get_());
    }

    private static void sameContents(Object[] expected, Sequential<?> values) {
        require(values.getSize() == expected.length);
        for (int i = 0; i < expected.length; i++) require(values.getFromFirst(i) == expected[i]);
    }

    private static void require(boolean condition) { require(condition, "Variadic argument or slice invariant"); }
    private static void require(boolean condition, java.lang.String reason) { if (!condition) throw new AssertionError(reason); }

    private static class Observed implements Sequence<Object> {
        private final Object[] values;
        private final List<java.lang.String> events;
        Observed(Object[] values, List<java.lang.String> events) { this.values = values; this.events = events; }
        @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Sequence.class, CELL); }
        @Override public Object getFirst() { return values[0]; }
        @Override public long getSize() { events.add("size"); return values.length; }
        @Override public boolean getEmpty() { events.add("empty"); return values.length == 0; }
        @Override public Object getFromFirst(long index) {
            events.add("read:" + index);
            return index >= 0 && index < values.length ? values[(int) index] : null;
        }
        @Override public Sequential<? extends Object> spanFrom(Integer index) {
            events.add("span:" + index.longValue());
            var at = Util.toInt(index.longValue());
            return at >= values.length ? empty_.get_() : Tuple.instance(CELL, Arrays.copyOfRange(values, at, values.length));
        }
        @Override public Iterator<Object> iterator() {
            events.add("iterator");
            return new Iterator<>() {
                private int index;
                @Override public Object next() {
                    events.add("pull:" + index);
                    return index < values.length ? values[index++] : finished_.get_();
                }
            };
        }
    }

    private static final class Recorder extends AbstractCallable<Integer> {
        private final List<java.lang.String> events;
        private Object[] prefix;
        private Sequential<?> tail;
        Recorder(short index, List<java.lang.String> events) {
            super(INTEGER, ARGS, "variadic overload observer", index);
            this.events = events;
        }
        @Override public short $getVariadicParameterIndex$() { events.add("index"); return super.$getVariadicParameterIndex$(); }
        private Integer record(Sequential<?> tail, Object... prefix) {
            this.prefix = prefix;
            this.tail = tail;
            events.add((tail == null ? "ordinary:" : "packed:") + prefix.length);
            return Integer.instance(42);
        }
        @Override public Integer $call$() { return record(null); }
        @Override public Integer $call$(Object a) { return record(null, a); }
        @Override public Integer $call$(Object a,Object b) { return record(null, a,b); }
        @Override public Integer $call$(Object a,Object b,Object c) { return record(null, a,b,c); }
        @Override public Integer $call$(Object... args) { return record(null, args); }
        @Override public Integer $callvariadic$(Sequential<?> suffix) { return record(suffix); }
        @Override public Integer $callvariadic$(Object a,Sequential<?> suffix) { return record(suffix,a); }
        @Override public Integer $callvariadic$(Object a,Object b,Sequential<?> suffix) { return record(suffix,a,b); }
        @Override public Integer $callvariadic$(Object a,Object b,Object c,Sequential<?> suffix) { return record(suffix,a,b,c); }
        @Override public Integer $callvariadic$(Object... args) {
            return record((Sequential<?>)args[args.length - 1], Arrays.copyOf(args,args.length - 1));
        }
    }
}
