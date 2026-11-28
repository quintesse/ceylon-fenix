import ceylon.language.Array;
import ceylon.language.ArraySequence;
import ceylon.language.Boolean;
import ceylon.language.Callable;
import ceylon.language.Character;
import ceylon.language.Collection;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Singleton;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.emptyIterator_;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterable;
import ceylon.language.meta.declaration.Import;
import ceylon.language.meta.declaration.Module;
import consumer.LoopCalls;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.eclipse.ceylon.compiler.java.language.AbstractArrayIterable;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.language.InternalMap;
import org.eclipse.ceylon.compiler.java.language.ObjectArrayIterable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.Finite;

public final class IterableLoopActuals {
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(Integer.class);
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, Null.$TypeDescriptor$);
    private static final TypeDescriptor BOOLEAN = TypeDescriptor.klass(Boolean.class);
    private static final TypeDescriptor STRING = TypeDescriptor.klass(ceylon.language.String.class);
    private static final TypeDescriptor ANYTHING = TypeDescriptor.klass(ceylon.language.Anything.class);

    public static Object[] verify() throws Exception {
        var first = Integer.instance(177);
        var equal = Integer.instance(177);
        var last = Integer.instance(379);
        check(first != equal && first.equals(equal), "distinct equal elements");
        verifyCompanions(first, equal, last);
        var source = new Source<>(OPTIONAL, Null.$TypeDescriptor$, first, null, equal, last);
        var log = new ArrayList<Object>();
        var accept = unary(BOOLEAN, OPTIONAL, value -> { log.add(value); return Boolean.instance(true); });
        check(source.find(accept) == first && log.equals(List.of(first)) && source.requests == 1 && source.pulls == 1,
                "checked forward first match");
        log.clear();
        check(source.findLast(accept) == last && log.equals(List.of(first, equal, last)) && source.requests == 2 && source.pulls == 6,
                "checked forward last match and one iterator per call");
        log.clear();
        check(source.count(accept) == 4 && log.equals(Arrays.asList(first, null, equal, last)), "checked count receives null");
        log.clear();
        check(source.every(unary(BOOLEAN, OPTIONAL, value -> { log.add(value); return Boolean.instance(value != null); })) == false
                && log.equals(Arrays.asList(first, null)), "checked every short-circuits at rejected null");
        log.clear();
        check(source.each(unary(ANYTHING, OPTIONAL, value -> { log.add(value); return first; })) == null
                && log.equals(Arrays.asList(first, null, equal, last)), "checked action ignores results");
        var failure = new IllegalStateException("original failure");
        expectSame(failure, () -> source.findLast(unary(BOOLEAN, OPTIONAL, value -> {
            if (value == last) throw failure;
            return Boolean.instance(true);
        })));
        var failedPull = new BaseIterable<Integer, Null>(INTEGER, Null.$TypeDescriptor$) {
            @Override public Iterator<Integer> iterator() {
                return new Iterator<>() {
                    private boolean primed;
                    @Override public Object next() {
                        if (primed) throw failure;
                        primed = true;
                        return first;
                    }
                };
            }
        };
        expectSame(failure, () -> failedPull.findLast(accept));

        var reductions = new ArrayList<Object>();
        var fold = binary(STRING, OPTIONAL, (prior, item) -> {
            reductions.add(prior);
            reductions.add(item);
            return ceylon.language.String.instance(item == null ? "null" : Long.toString(((Integer) item).longValue()));
        });
        var nullFirst = new Source<Integer>(OPTIONAL, Null.$TypeDescriptor$, null, first, last);
        check(nullFirst.reduce(STRING, fold).toString().equals("379")
                && reductions.size() == 4 && reductions.get(0) == null && reductions.get(1) == first
                && reductions.get(2).toString().equals("177") && reductions.get(3) == last
                && nullFirst.requests == 1 && nullFirst.pulls == 4, "checked reduce primes null and transports distinct Result");
        var nullResult = binary(ANYTHING, OPTIONAL, (partial, item) -> {
            check(item == first || partial == null, "null accumulator stays a real partial");
            return null;
        });
        check(nullFirst.reduce(ANYTHING, nullResult) == null, "nullable accumulator result");
        Callable<Boolean> never = unary(BOOLEAN, OPTIONAL, value -> { throw new AssertionError("empty callback"); });
        var empty = new Source<Integer>(OPTIONAL, Null.$TypeDescriptor$);
        check(empty.every(never) && empty.count(never) == 0 && empty.find(never) == null
                && empty.findLast(never) == null && empty.reduce(STRING, fold) == null, "actual Null absence");
        var impossible = new Source<Integer>(INTEGER, TypeDescriptor.NothingType);
        try {
            impossible.reduce(STRING, fold);
            throw new AssertionError("missing checked Nothing assertion");
        } catch (ceylon.language.AssertionError expected) {
            check(expected.getMessage().contains("iterable must be empty"), "original absence assertion");
        }
        var one = new Singleton<>(OPTIONAL, first);
        check(one.reduce(STRING, fold) == first && one.findLast(accept) == first
                && ((Iterable<?,?>) empty_.get_()).reduce(STRING, fold) == null, "Singleton and Empty refinements");
        Iterable<Integer, Null> sam = () -> () -> finished_.get_();
        check(sam.every(never), "public Iterable retains Java SAM");
        verifyDerivedAbsence(first, impossible, sam);

        var data = new Integer[]{first, null, equal, null, last, null};
        var raw = new ObjectArrayIterable<Integer>(data, data.length);
        var explicit = new ObjectArrayIterable<Integer>(OPTIONAL, data);
        var strided = new ObjectArrayIterable<Integer>(data, 0, 3, 2);
        check(raw.arrayValue() == data && explicit.arrayValue() == data && strided.arrayValue() == data
                && explicit.$getType$().getKlass() == AbstractArrayIterable.class
                && explicit.$getType$().arguments().equals(List.of(OPTIONAL)), "whole native constructors and descriptors");
        expect(IllegalArgumentException.class, "expects 1 descriptor arguments",
                () -> TypeDescriptor.klass(AbstractArrayIterable.class, OPTIONAL, ANYTHING));
        check(strided.getFirst() == first && strided.getLast() == last && strided.getSize() == 3
                && !strided.getEmpty() && strided.longerThan(2) && strided.shorterThan(4)
                && strided.getRest().getFirst() == equal && strided.skip(1).getLast() == last
                && strided.take(2).getLast() == equal && raw.by(2).getLast() == last, "strided native views");
        check(explicit.skip(0) == explicit && explicit.take(6) == explicit
                && explicit.skip(1).$getType$().arguments().equals(List.of(INTEGER)),
                "unchanged view identity and sliced descriptor recovery");
        var snapshot = strided.sequence();
        check(snapshot instanceof ArraySequence<?> && snapshot.getFromFirst(0) == first
                && snapshot.getFromFirst(1) == equal && snapshot.getFromFirst(2) == last
                && ((ReifiedType) snapshot).$getType$().arguments().equals(List.of(INTEGER)), "native reference snapshot");
        var declaredSnapshot = explicit.sequence();
        check(declaredSnapshot.getFromFirst(1) == null && ((ReifiedType) declaredSnapshot).$getType$().arguments().equals(List.of(OPTIONAL)),
                "declared nullable snapshot descriptor");
        var cursor = strided.iterator();
        data[0] = last;
        data[2] = first;
        check(cursor.next() == last && cursor.next() == first && cursor.next() == last && cursor.next() == finished_.get_()
                && cursor.next() == finished_.get_() && snapshot.getFromFirst(0) == first, "live native cursor and isolated copy");
        check(raw.take(0).iterator() == (Object) emptyIterator_.get_() && raw.take(0).sequence() == (Object) empty_.get_(),
                "native canonical empty cursor and snapshot");
        log.clear();
        check(explicit.findLast(accept) == last && log.equals(List.of(last)), "native reverse short-circuit");
        log.clear();
        check(explicit.each(unary(ANYTHING, OPTIONAL, value -> { log.add(value); return null; })) == null
                && log.equals(Arrays.asList(last, null, first, null, last, null)), "native live each visits null");
        check(explicit.count(accept) == 6 && explicit.any(accept) && explicit.every(accept)
                && explicit.find(accept) == last && explicit.reduce(STRING, fold).toString().equals("null"), "all original native overrides");
        expectSame(failure, () -> explicit.findLast(unary(BOOLEAN, OPTIONAL, value -> { throw failure; })));
        expect(ceylon.language.AssertionError.class, "len must be non-negative", () -> explicit.take(-1));
        expect(ArithmeticException.class, "zero", () -> explicit.by(0));
        check(explicit.skip(1L << 32).getSize() == 6, "native long skip narrows through int");
        var nativeArray = new Array<Integer>(OPTIONAL, 3, null);
        nativeArray.set(0, first);
        nativeArray.set(2, last);
        log.clear();
        check(nativeArray.findLast(accept) == last && log.equals(List.of(last)), "original Array reverse refinement");
        var unicode = ceylon.language.String.instance("a\ud83d\ude42z");
        var characters = new ArrayList<Object>();
        check(unicode.findLast(unary(BOOLEAN, TypeDescriptor.klass(Character.class), value -> {
            characters.add(((Character) value).intValue());
            return Boolean.instance(true);
        })).intValue() == 'z' && characters.equals(List.of(97, 0x1f642, 122)), "original String forward code point refinement");

        var callers = new LoopCalls();
        var finite = new Finite(true);
        check(callers.findLastArray(nativeArray, 0) == last
                && callers.findLastString("a\ud83d\ude42z", 0x1f642).intValue() == 0x1f642,
                "direct Ceylon native Array and String refinements");
        check(finite.getClass().getMethod("findLast", Callable.class).getDeclaringClass() == Iterable.class
                && callers.find(finite, 2).longValue() == 3 && callers.findLast(finite, 1).longValue() == 3
                && callers.findLast(explicit, 170) == last && callers.count(finite, 0) == 3
                && callers.every(finite, 0) && !callers.every(explicit, 1)
                && callers.reduce(finite, "f").equals("f03") && callers.reduce(explicit, "w").equals("w017703790")
                && callers.reduce(new Finite(false), "e").equals("none"), "independent Ceylon captured virtual slots and checked absence");
        check(output(() -> callers.each(finite, 10)).equals("11\n10\n13\n"), "independent Ceylon captured action");
        var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        check((boolean) ordinary(program, boolean.class, finite, new Class<?>[]{long.class}, 0L)
                && (long) ordinary(program, long.class, finite, new Class<?>[]{long.class, boolean.class}, 2L, true) == 3
                && (long) ordinary(program, long.class, finite, new Class<?>[]{long.class, boolean.class}, 4L, false) == -1
                && ((long) ordinary(program, long.class, finite, new Class<?>[]{long.class}, 0L)) == 3
                && ordinary(program, java.lang.String.class, finite, new Class<?>[]{java.lang.String.class}, "o").equals("o03"),
                "ordinary registered captured default calls");
        check(output(() -> ordinary(program, void.class, finite, new Class<?>[]{long.class}, 20L)).equals("21\n20\n23\n"),
                "ordinary registered captured action");

        var modules = callers.modulesList();
        var module = modules.getFromFirst(0);
        var imports = callers.dependencies(module);
        check(modules.getSize() == 2 && imports.getSize() == 1 && imports == callers.dependencies(module),
                "public restored module traversal and cached import");
        var oversized = new Module[]{module, null, null};
        var prefix = new ObjectArrayIterable<Module>(Module.$TypeDescriptor$, oversized).take(1).sequence();
        check(prefix.getSize() == 1 && prefix.getFromFirst(0) == module && imports.getFromFirst(0) instanceof Import,
                "controlled unavailable-tail prefix and real import");
        return new Object[]{source, snapshot, module, imports};
    }

    private static void verifyCompanions(Integer first, Integer equal, Integer last) throws Exception {
        var array = new Array<Integer>(OPTIONAL, 4, null);
        array.set(0, first);
        array.set(2, equal);
        array.set(3, last);
        var mappedArguments = new ArrayList<Object>();
        var mapped = array.map(OPTIONAL, unary(OPTIONAL, OPTIONAL, value -> {
            mappedArguments.add(value);
            return (Integer) value;
        }));
        check(mappedArguments.isEmpty(), "native Array.map remains lazy");
        var mappedValues = values(mapped);
        check(mappedArguments.size() == 4 && mappedValues.get(0) == first && mappedValues.get(1) == null
                && mappedValues.get(2) == equal && mappedValues.get(3) == last && mappedArguments.equals(mappedValues),
                "native Array.map preserves the null and actual element identities");
        var head = Integer.instance(997);
        var followed = values(array.follow(INTEGER, head));
        check(followed.size() == 5 && followed.getFirst() == head && followed.get(1) == first && followed.get(2) == null
                && followed.get(3) == equal && followed.getLast() == last, "native Array.follow keeps head and nullable tail");
        var counts = array.frequencies();
        check(counts.getSize() == 2 && counts.get(first).longValue() == 2 && counts.get(last).longValue() == 1,
                "native Array.frequencies filters null and uses structural keys");
        var grouped = new ArrayList<Object>();
        var summarized = array.summarize(INTEGER, INTEGER, unary(INTEGER, OPTIONAL, value -> {
            grouped.add(value);
            return value == null ? first : (Integer) value;
        }), binary(INTEGER, OPTIONAL, (prior, value) -> Integer.instance(prior == null ? 1 : ((Integer) prior).longValue() + 1)));
        check(grouped.equals(Arrays.asList(first, null, equal, last)) && summarized.getSize() == 2
                && summarized.get(first).longValue() == 3 && summarized.get(last).longValue() == 1,
                "native Array.summarize calls checked grouping/accumulation in encounter order");

        var rocket = Character.instance(0x1f680);
        var text = ceylon.language.String.instance("\ud83d\ude80a\ud83d\ude80z");
        var sequence = text.sequence();
        check(sequence.getSize() == 4 && rocket.equals(sequence.getFromFirst(0)) && rocket.equals(sequence.getFromFirst(2)),
                "native String.sequence uses the companion Character descriptor");
        check(values(text.take(2)).equals(List.of(rocket, Character.instance('a')))
                && values(text.skip(2)).equals(List.of(rocket, Character.instance('z'))),
                "native String boundaries count supplementary characters once");
        var character = TypeDescriptor.klass(Character.class);
        check(values(text.map(INTEGER, unary(INTEGER, character, value -> Integer.instance(((Character) value).intValue()))))
                .equals(List.of(Integer.instance(0x1f680), Integer.instance('a'), Integer.instance(0x1f680), Integer.instance('z'))),
                "native String.map uses genuine Character callback arguments");

        var tuple = new Tuple<Integer, Integer, ceylon.language.Sequential<Integer>>(INTEGER, new Object[]{first, equal, last});
        Iterable<Integer, Void> inherited = tuple;
        check(inherited.$iterableAbsentType$() == TypeDescriptor.NothingType && values(inherited).getFirst() == first
                && !inherited.shorterThan(3) && inherited.shorterThan(4), "Tuple has a real checked nonempty Iterable parent");
        var order = new ArrayList<Object>();
        var reducer = binary(INTEGER, INTEGER, (prior, item) -> {
            order.add(prior);
            order.add(item);
            return (Integer) item;
        });
        check(tuple.reduce(INTEGER, reducer) == last && order.size() == 4 && order.get(0) == first
                && order.get(1) == equal && order.get(2) == equal && order.get(3) == last, "native Tuple.reduce retains callback identity");
        var singleton = new Tuple<Integer, Integer, ceylon.language.Sequential<Integer>>(INTEGER, new Object[]{first});
        check(singleton.reduce(INTEGER, reducer) == first && order.size() == 4, "native one-cell Tuple.reduce never invokes callback");
        check(values(tuple.take(2)).get(1) == equal && values(tuple.skip(2)).getFirst() == last
                && values(tuple.getCoalesced()).getFirst() == first && values(tuple.follow(INTEGER, head)).getFirst() == head,
                "native Tuple take, skip, coalesced and follow cross the real companion");

        var refined = new Source<Integer>(INTEGER, Null.$TypeDescriptor$, last);
        var calls = new ArrayList<Object>();
        Iterable<Integer, Null> virtual = new Iterable<>() {
            @Override public Iterator<Integer> iterator() { throw new AssertionError("frequencies ignored coalesced refinement"); }
            @Override public Iterable<Integer, Null> getCoalesced() { calls.add(this); return refined; }
        };
        var viaCompanion = new ceylon.language.Iterable$impl<>(INTEGER, Null.$TypeDescriptor$, virtual).frequencies();
        check(calls.size() == 1 && calls.getFirst() == virtual && refined.requests == 1
                && viaCompanion.getSize() == 1 && viaCompanion.get(last).longValue() == 1,
                "companion frequencies preserves the distinct virtual coalesced call");
    }

    private static List<Object> values(Iterable<?, ?> iterable) {
        var values = new ArrayList<Object>();
        var iterator = iterable.iterator();
        for (Object item; (item = iterator.next()) != finished_.get_();) values.add(item);
        return values;
    }

    @SuppressWarnings("unchecked")
    private static void verifyDerivedAbsence(Integer item, Source<Integer> impossible, Iterable<Integer, Null> sam)
            throws ClassNotFoundException {
        var one = new Array<Integer>(INTEGER, 1, item);
        var allNull = new Array<Integer>(OPTIONAL, 2, null);
        Callable<Integer> map = unary(INTEGER, INTEGER, value -> { throw new AssertionError("empty map callback"); });
        Callable<ceylon.language.String> reduce = binary(STRING, OPTIONAL, (prior, value) -> { throw new AssertionError("empty reduce callback"); });
        var mapped = impossible.map(INTEGER, map);
        check(mapped instanceof ReifiedType reified && reified.$getType$().arguments().getLast() == TypeDescriptor.NothingType,
                "map preserves the actual Nothing descriptor");
        expect(ceylon.language.AssertionError.class, "iterable must be empty", () -> mapped.reduce(STRING, reduce));
        expect(IllegalArgumentException.class, "requires receiver absence evidence", () -> sam.map(INTEGER, map).reduce(STRING, reduce));
        var unknown = new Source<Integer>(INTEGER, ANYTHING);
        expect(IllegalArgumentException.class, "Unsupported checked receiver absence", () -> unknown.reduce(STRING, reduce));
        var sequence = (Iterable<Integer, ?>) one.sequence();
        var mappedSequence = sequence.map(INTEGER, unary(INTEGER, INTEGER, value -> (Integer) value));
        check(mappedSequence instanceof ReifiedType view && view.$getType$().arguments().getLast() == TypeDescriptor.NothingType
                && ((Integer) mappedSequence.reduce(STRING, reduce)).longValue() == item.longValue(),
                "original nonempty Sequence absence and singleton reduction");

        var application = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        var caller = new LoopCalls();
        for (var view : List.of(one.skip(2), ((Iterable<?, ?>) empty_.get_()).take(1), allNull.getCoalesced(),
                allNull.take(1).getCoalesced(), ((Iterable<Integer, Null>) one.skip(2)).map(INTEGER, map))) {
            var actual = (Iterable<Integer, Null>) view;
            check(actual.reduce(STRING, reduce) == null && caller.reduce(actual, "empty").equals("none")
                    && ordinary(application, java.lang.String.class, actual, new Class<?>[]{java.lang.String.class}, "empty").equals("none"),
                    "checked empty view returns null through Java and both Ceylon caller families");
        }
        expect(ceylon.language.AssertionError.class, "iterable must be empty", () -> caller.reduce(mapped, "empty"));
        expect(ceylon.language.AssertionError.class, "iterable must be empty",
                () -> ordinary(application, java.lang.String.class, mapped, new Class<?>[]{java.lang.String.class}, "empty"));

        var table = new InternalMap<>(STRING, OPTIONAL, new HashMap<ceylon.language.String, Integer>());
        var items = (Collection<Integer>) table.getItems();
        check(items.reduce(STRING, reduce) == null && caller.reduce(items, "empty").equals("none")
                && ordinary(application, java.lang.String.class, items, new Class<?>[]{java.lang.String.class}, "empty").equals("none"),
                "registered Map.Items supplies checked Collection absence to all three callers");
        check(table.reduce(STRING, reduce) == null && table.getKeys().reduce(STRING, reduce) == null
                && new ceylon.language.StringBuilder().reduce(STRING, reduce) == null,
                "empty native Map, Map keys, and checked StringBuilder reductions");
        var mappedItems = items.map(INTEGER, map);
        check(((ReifiedType) mappedItems).$getType$().arguments().getLast().equals(Null.$TypeDescriptor$)
                && mappedItems.reduce(STRING, reduce) == null, "mapped items retain Collection absence");
        class ReifiedCollection implements Collection<Integer>, ReifiedType {
            @Override public long getSize() { return 0; }
            @Override public Collection<Integer> $clone() { return this; }
            @Override public Iterator<Integer> iterator() { return () -> finished_.get_(); }
            @Override public TypeDescriptor $getType$() {
                return TypeDescriptor.klass(Iterable.class, INTEGER, TypeDescriptor.NothingType);
            }
        }
        expect(ceylon.language.AssertionError.class, "iterable must be empty",
                () -> new ReifiedCollection().reduce(STRING, reduce));
    }

    private static <R> Callable<R> unary(TypeDescriptor result, TypeDescriptor input, Function<Object,R> callback) {
        return new AbstractCallable<R>(result, TypeDescriptor.klass(ceylon.language.Tuple.class, input, input,
                TypeDescriptor.klass(ceylon.language.Empty.class)), "unary", (short)-1) {
            @Override public R $call$(Object value) { return callback.apply(value); }
        };
    }

    private static <R> Callable<R> binary(TypeDescriptor result, TypeDescriptor input, BiFunction<Object,Object,R> callback) {
        var partial = TypeDescriptor.union(result, input);
        var empty = TypeDescriptor.klass(ceylon.language.Empty.class);
        var tail = TypeDescriptor.klass(ceylon.language.Tuple.class, input, input, empty);
        return new AbstractCallable<R>(result, TypeDescriptor.klass(ceylon.language.Tuple.class, partial, partial, tail), "binary", (short)-1) {
            @Override public R $call$(Object left, Object right) { return callback.apply(left, right); }
        };
    }

    private static final class Source<E> extends BaseIterable<E, Null> {
        private final Object[] items;
        private int requests;
        private int pulls;

        private Source(TypeDescriptor element, TypeDescriptor absent, Object... items) {
            super(element, absent);
            this.items = items;
        }

        @Override public Iterator<E> iterator() {
            requests++;
            return new Iterator<>() {
                private int index;
                @Override public Object next() {
                    pulls++;
                    return index == items.length ? finished_.get_() : items[index++];
                }
            };
        }
    }

    private static Object ordinary(Class<?> program, Class<?> result, Iterable<?,?> source, Class<?>[] types, Object... arguments) {
        var parameters = new ArrayList<Class<?>>();
        parameters.add(Iterable.class);
        parameters.addAll(List.of(types));
        var target = Arrays.stream(program.getDeclaredMethods()).filter(method -> method.getReturnType() == result
                && List.of(method.getParameterTypes()).equals(parameters)).findFirst().orElseThrow();
        var values = new ArrayList<Object>();
        values.add(source);
        values.addAll(List.of(arguments));
        try {
            target.setAccessible(true);
            return target.invoke(null, values.toArray());
        } catch (InvocationTargetException failure) {
            if (failure.getCause() instanceof RuntimeException runtime) throw runtime;
            if (failure.getCause() instanceof Error error) throw error;
            throw new AssertionError(failure.getCause());
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static java.lang.String output(Runnable action) {
        var saved = System.out;
        var buffer = new ByteArrayOutputStream();
        try (var target = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            System.setOut(target);
            action.run();
        } finally {
            System.setOut(saved);
        }
        return buffer.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private static void expectSame(RuntimeException cause, Runnable action) {
        try { action.run(); throw new AssertionError("missing failure"); }
        catch (RuntimeException failure) { check(failure == cause, "actual failure identity"); }
    }

    private static void expect(Class<? extends Throwable> type, java.lang.String message, Runnable action) {
        try { action.run(); throw new AssertionError("missing failure"); }
        catch (Throwable failure) { check(failure.getClass() == type && failure.getMessage().contains(message), failure.toString()); }
    }

    private static void check(boolean valid, java.lang.String label) {
        if (!valid) throw new AssertionError(label);
    }
}
