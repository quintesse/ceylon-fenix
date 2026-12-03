import ceylon.language.Array;
import ceylon.language.Anything;
import ceylon.language.Boolean;
import ceylon.language.Callable;
import ceylon.language.Character;
import ceylon.language.Empty;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Sequential;
import ceylon.language.Tuple;
import ceylon.language.emptyIterator_;
import ceylon.language.empty_;
import ceylon.language.false_;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterable;
import ceylon.language.true_;
import consumer.PredicateCalls;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class IterablePredicateActuals {
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(Integer.class);
    private static final TypeDescriptor CHARACTER = TypeDescriptor.klass(Character.class);
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, Null.$TypeDescriptor$);

    public static void verify() throws Exception {
        nativeConsumers();
        cursorSchedule();
        overridesAndFinitePrefix();
        checkedElementBoundary();
    }

    private static void nativeConsumers() throws Exception {
        var calls = new PredicateCalls();
        var ordinary = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        var textQuery = method(ordinary, Iterable.class, java.lang.String.class, long.class);
        var textSelect = method(ordinary, Sequential.class, java.lang.String.class);
        var tupleQuery = method(ordinary, Iterable.class, Tuple.class, long.class);
        var tupleSelect = method(ordinary, Sequential.class, Tuple.class);
        var arrayQuery = method(ordinary, Iterable.class, Array.class, long.class);
        var arraySelect = method(ordinary, Sequential.class, Array.class);
        var tuple = new Tuple<>(INTEGER, INTEGER, Empty.$TypeDescriptor$, Integer.instance(137), empty_.get_());
        var text = "\ud83d\ude80x!";
        for (long operation = 0; operation <= 2; operation++) {
            var expectedText = switch ((int) operation) {
                case 0 -> List.of("128640", "33");
                case 1 -> List.of("120", "33");
                default -> List.of("128640");
            };
            for (var stream : List.of(calls.textPredicates(text, operation), asIterable(textQuery.invoke(null, text, operation)))) {
                check(values(stream).equals(expectedText), "real String predicate route " + operation);
                check(descriptor(stream).arguments().equals(List.of(CHARACTER, Null.$TypeDescriptor$)), "native String supplies Character and Null");
            }
            var expectedTuple = operation == 1 ? List.of() : List.of("137");
            for (var stream : List.of(calls.tuplePredicates(tuple, operation), asIterable(tupleQuery.invoke(null, tuple, operation)))) {
                check(values(stream).equals(expectedTuple), "real Tuple predicate route " + operation);
                check(descriptor(stream).arguments().equals(List.of(INTEGER, Null.$TypeDescriptor$)), "checked absence changes from Nothing to Null");
            }
        }
        for (var sequence : List.of(asIterable(calls.textSelect(text)), asIterable(textSelect.invoke(null, text))))
            check(values(sequence).equals(List.of("128640", "33")), "String.select traverses supplementary characters");
        check(calls.textSelect("xx") == (Object) empty_.get_(), "empty selection is canonical");
        for (var sequence : List.of(asIterable(calls.tupleSelect(tuple)), asIterable(tupleSelect.invoke(null, tuple))))
            check(values(sequence).equals(List.of("137")), "eager Tuple selection");

        var array = new Array<Integer>(OPTIONAL, 4, null);
        for (boolean separate : List.of(false, true)) {
            var a = Integer.instance(141);
            var b = Integer.instance(253);
            var c = Integer.instance(888);
            array.set(0, a);
            array.set(1, Integer.instance(-9));
            array.set(2, null);
            array.set(3, b);
            var filtered = separate ? calls.arrayPredicates(array, 0) : asIterable(arrayQuery.invoke(null, array, 0L));
            check(filtered.getClass().getName().equals("ceylon.language.Array$1"), "actual original native Array.filter result");
            array.set(0, c);
            var first = filtered.iterator();
            check(first.next() == c, "view observes mutation before opening");
            array.set(2, a);
            check(first.next() == a, "cursor reads live native storage between pulls");
            check(first.next() == b && first.next() == finished_.get_() && first.next() == finished_.get_(), "native filter bound");
            check(filtered.iterator().next() == c, "native view opens a fresh cursor");
            check(descriptor(filtered).arguments().equals(List.of(OPTIONAL, Null.$TypeDescriptor$)), "native optional descriptor");
            for (long operation : List.of(1L, 2L)) {
                var input = separate ? calls.arrayPredicates(array, operation) : asIterable(arrayQuery.invoke(null, array, operation));
                var expected = operation == 1 ? List.of("-9", "141", "253") : List.of("888");
                check(values(input).equals(expected), "native Array companion routes");
            }
            array.set(2, null);
            var selected = separate ? calls.arraySelect(array) : (Sequential<?>) arraySelect.invoke(null, array);
            array.set(0, a);
            check(selected.getSize() == 3 && selected.getFromFirst(0) == c && selected.getFromFirst(1) == null
                    && selected.getFromFirst(2) == b, "native Array.select preserves live-source identities in the completed snapshot");
            check(descriptor(selected).arguments().equals(List.of(OPTIONAL)), "selection keeps nullable Element");
        }
    }

    private static void cursorSchedule() {
        var source = new Probe(6, 2, null, 5, 7);
        var selecting = new Criterion(source.events, value -> value == null || value.longValue() >= 5);
        var stream = source.filter(selecting);
        check(source.events.isEmpty(), "filter construction does not open the source");
        var cursor = stream.iterator();
        events(source, "open", "filter opens once at iterator acquisition");
        check(cursor.next() == null, "filter returns selected null as data");
        events(source, "open pull:2 predicate:2 pull:null predicate:null", "filter guards during the pull");
        check(cursor.next() == source.items[2] && cursor.next() == source.items[3] && cursor.next() == finished_.get_()
                && cursor.next() == finished_.get_(), "filter preserves identities and the underlying exhaustion route");
        events(source, "open pull:2 predicate:2 pull:null predicate:null pull:5 predicate:5 pull:7 predicate:7 end end", "checked filter search");
        check(stream.iterator().next() == null, "a second filter iteration reruns the guard on a fresh cursor");

        source.events.clear();
        var skipping = new Criterion(source.events, value -> value != null && value.longValue() < 5);
        var tail = source.skipWhile(skipping);
        check(source.events.isEmpty(), "skipWhile construction is lazy");
        var skipped = tail.iterator();
        events(source, "open pull:2 predicate:2 pull:null predicate:null", "skipWhile scans at acquisition");
        check(skipped.next() == null, "skipWhile buffers the first rejected null");
        events(source, "open pull:2 predicate:2 pull:null predicate:null", "first returned value is buffered exactly once");
        check(skipped.next() == source.items[2] && skipped.next() == source.items[3]
                && skipped.next() == finished_.get_(), "skipWhile delegates subsequent pulls");
        events(source, "open pull:2 predicate:2 pull:null predicate:null pull:5 pull:7 end", "skipWhile never retests the tail");
        check(skipped.toString().equals("{ <null>, 5, 7 }.iterator()"), "the actual enclosing view string refinement");
        var all = new Probe(7, 1, 2);
        var allSkipped = all.skipWhile(new Criterion(all.events, value -> true));
        check(allSkipped.iterator() == (Object) emptyIterator_.get_(), "all-skipped returns the canonical empty iterator");

        source.events.clear();
        var taking = new Criterion(source.events, value -> value != null);
        var head = source.takeWhile(taking);
        check(source.events.isEmpty(), "takeWhile view construction is lazy");
        var taken = head.iterator();
        events(source, "open", "takeWhile only acquires at iterator creation");
        check(taken.next() == source.items[0] && taken.next() == finished_.get_() && taken.next() == finished_.get_(),
                "takeWhile stops after rejection");
        events(source, "open pull:2 predicate:2 pull:null predicate:null", "rejected value is consumed and the cursor stops");
        check(taken.toString().equals("{ 2 }.iterator()"), "takeWhile uses the actual enclosing view string");
        var natural = new Probe(8, 9);
        var end = natural.takeWhile(new Criterion(natural.events, value -> true)).iterator();
        check(end.next() == natural.items[0] && end.next() == finished_.get_() && end.next() == finished_.get_(),
                "natural exhaustion retains the original alive branch");
        events(natural, "open pull:9 predicate:9 end end", "natural done still pulls on the next request");

        var fault = new IllegalArgumentException("predicate sentinel");
        var bad = new Criterion(source.events, value -> { throw fault; });
        expectIdentity(() -> source.filter(bad).iterator().next(), fault);
        expectIdentity(() -> source.skipWhile(bad).iterator(), fault);
        expectIdentity(() -> source.takeWhile(bad).iterator().next(), fault);
    }

    private static void overridesAndFinitePrefix() {
        var original = new Probe(8, 1, null, 3);
        var eager = original.select(new Criterion(original.events, value -> value == null || value.longValue() > 1));
        events(original, "open pull:1 predicate:1 pull:null predicate:null pull:3 predicate:3 end", "select materializes before returning");
        check(eager.getSize() == 2 && eager.getFromFirst(0) == null && eager.getFromFirst(1) == original.items[2],
                "generic select materializes the returned stream");
        var trace = new ArrayList<java.lang.String>();
        var overriding = new Probe(4) {
            @Override public Iterable<? extends Integer, ? extends Null> filter(ceylon.language.Callable<? extends Boolean> predicate) {
                trace.add("filter");
                return new Probe(5) {
                    @Override public Sequential<? extends Integer> sequence() {
                        trace.add("sequence");
                        return new Array<>(INTEGER, 1, Integer.instance(747)).sequence();
                    }
                };
            }
        };
        var result = overriding.select(new Criterion(trace, value -> { throw new AssertionError("wrong receiver"); }));
        check(trace.equals(List.of("filter", "sequence")) && result.getFromFirst(0).longValue() == 747,
                "select invokes filter on self then sequence on the distinct result");
        var infinite = new Probe(19) {
            @Override public Iterator<? extends Integer> iterator() {
                events.add("open");
                return new Iterator<Integer>() {
                    long n;
                    @Override public Object next() {
                        if (n > 9) throw new AssertionError("unbounded pull");
                        events.add("pull:" + n);
                        return Integer.instance(n++);
                    }
                };
            }
        };
        var finite = infinite.filter(new Criterion(infinite.events, value -> value.longValue() % 2 == 1)).take(2);
        check(values(finite).equals(List.of("1", "3")), "finite prefix of the genuine nonfinite cursor");
        events(infinite, "open pull:0 predicate:0 pull:1 predicate:1 pull:2 predicate:2 pull:3 predicate:3", "no unrelated infinite pulls");
    }

    private static void checkedElementBoundary() {
        var calls = new PredicateCalls();
        Iterable<Integer,Void> source = IterablePredicateActuals::threeItems;
        var plain = plainCriterion();
        var anything = TypeDescriptor.klass(Anything.class);
        var wider = new AbstractCallable<Boolean>(Boolean.$TypeDescriptor$,
                TypeDescriptor.klass(Tuple.class, anything, anything, Empty.$TypeDescriptor$), "wider", (short) -1) {
            @Override public Boolean $call$(Object item) { return criterion(item); }
        };
        for (var callback : List.of(plain, wider)) {
            for (int op = 0; op < 3; op++) {
                var view = calls.checkedPredicates(source, callback, op);
                exactIntegerView(view, op == 1 ? List.of("3") : List.of("1", "2"));
            }
            var selected = calls.checkedSelect(source, callback);
            check(values(asIterable(selected)).equals(List.of("1", "2"))
                    && descriptor(selected).arguments().equals(List.of(INTEGER)), "checked materialization has exact Element");
            expectUnproved(() -> source.filter(callback));
        }

        var other = plainCriterion();
        var outer = new Iterable<Integer,Void>() {
            @Override public Iterator<? extends Integer> iterator() { return threeItems(); }
            @Override public Iterable<? extends Integer,? extends Null> filter(Callable<? extends Boolean> callback) {
                check(callback == plain, "original virtual refinement receives the same callback");
                expectUnproved(() -> source.filter(callback));
                expectUnproved(() -> Iterable.super.filter(other));
                exactIntegerView(calls.checkedPredicates(source, plain, 2), List.of("1", "2"));
                return Iterable.super.filter(callback);
            }
        };
        exactIntegerView(calls.checkedPredicates(outer, plain, 0), List.of("1", "2"));
        expectUnproved(() -> source.filter(plain));
        var failure = new IllegalArgumentException("virtual predicate refinement");
        var throwing = new Iterable<Integer,Void>() {
            @Override public Iterator<? extends Integer> iterator() { throw new AssertionError("unwanted iterator"); }
            @Override public Iterable<? extends Integer,? extends Null> filter(Callable<? extends Boolean> callback) {
                throw failure;
            }
        };
        expectIdentity(() -> calls.checkedPredicates(throwing, plain, 0), failure);
        expectUnproved(() -> source.filter(plain));
    }

    private static void exactIntegerView(Iterable<?,?> view, List<java.lang.String> expected) {
        check(descriptor(view).arguments().equals(List.of(INTEGER, Null.$TypeDescriptor$)),
                "exact checked Element survives the scoped invocation");
        check(values(view).equals(expected) && values(view).equals(expected), "fresh cursors outside the scope");
    }

    private static void expectUnproved(Runnable action) {
        try {
            action.run();
            throw new AssertionError("a different unchecked receiver or callback obtained reification");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains("exact element reification"), "controlled missing reification");
        }
    }

    @SuppressWarnings("unchecked")
    private static Callable<Boolean> plainCriterion() {
        return (Callable<Boolean>) Proxy.newProxyInstance(Callable.class.getClassLoader(), new Class<?>[] { Callable.class },
                (proxy, method, arguments) -> {
                    if (method.getName().equals("$call$") && arguments != null && arguments.length == 1)
                        return criterion(arguments[0]);
                    throw new AssertionError(method);
                });
    }

    private static Boolean criterion(Object item) { return Boolean.instance(((Integer) item).longValue() <= 2L); }

    private static Iterator<Integer> threeItems() {
        return new Iterator<>() {
            private int next = 1;
            @Override public Object next() { return next <= 3 ? Integer.instance(next++) : finished_.get_(); }
        };
    }

    private static Method method(Class<?> owner, Class<?> result, Class<?>... parameters) throws Exception {
        var methods = Arrays.stream(owner.getDeclaredMethods()).filter(method -> method.getReturnType() == result
                && Arrays.equals(method.getParameterTypes(), parameters)).toList();
        check(methods.size() == 1, "unique ordinary predicate fixture " + methods);
        var method = methods.getFirst();
        method.setAccessible(true);
        return method;
    }

    private static Iterable<?,?> asIterable(Object candidate) { return (Iterable<?,?>) candidate; }
    private static TypeDescriptor descriptor(Object stream) { return ((ReifiedType) stream).$getType$(); }

    private static List<java.lang.String> values(Iterable<?,?> stream) {
        var output = new ArrayList<java.lang.String>();
        var iterator = stream.iterator();
        for (;;) {
            var item = iterator.next();
            if (item == finished_.get_()) return output;
            if (output.size() > 9) throw new AssertionError("unexpected unbounded result");
            output.add(item instanceof Character character ? java.lang.Integer.toString(character.intValue()) : label(item));
        }
    }

    private static java.lang.String label(Object element) {
        return element instanceof Integer integer ? java.lang.Long.toString(integer.longValue()) : java.lang.String.valueOf(element);
    }

    private static void events(Probe source, java.lang.String expected, java.lang.String label) {
        check(java.lang.String.join(" ", source.events).equals(expected), label + " " + source.events);
    }

    private static void expectIdentity(Runnable action, IllegalArgumentException sentinel) {
        try { action.run(); throw new AssertionError("predicate failure was swallowed"); }
        catch (IllegalArgumentException failure) { check(failure == sentinel, "unchanged predicate exception"); }
    }

    private static void check(boolean condition, java.lang.String label) {
        if (!condition) throw new AssertionError(label);
    }

    private static class Probe extends BaseIterable<Integer,Null> {
        final List<java.lang.String> events = new ArrayList<>();
        final Integer[] items;
        final int budget;
        Probe(int budget, java.lang.Integer... words) {
            super(OPTIONAL, Null.$TypeDescriptor$);
            this.budget = budget;
            items = Arrays.stream(words).map(word -> word == null ? null : Integer.instance(word)).toArray(Integer[]::new);
        }

        @Override public Iterator<? extends Integer> iterator() {
            events.add("open");
            return new Iterator<Integer>() {
                int index;
                int pulls;
                @Override public Object next() {
                    if (++pulls > budget) throw new AssertionError("too many source pulls");
                    if (index == items.length) { events.add("end"); return finished_.get_(); }
                    var item = items[index++];
                    events.add("pull:" + label(item));
                    return item;
                }
            };
        }
    }

    private static final class Criterion extends AbstractCallable<Boolean> {
        private final List<java.lang.String> events;
        private final Predicate<Integer> predicate;
        Criterion(List<java.lang.String> events, Predicate<Integer> predicate) {
            super(TypeDescriptor.klass(Boolean.class), TypeDescriptor.klass(Tuple.class, OPTIONAL, OPTIONAL, Empty.$TypeDescriptor$),
                    "predicate", (short) -1);
            this.events = events;
            this.predicate = predicate;
        }
        @Override public Boolean $call$(Object value) {
            events.add("predicate:" + label(value));
            return predicate.test((Integer) value) ? true_.get_() : false_.get_();
        }
    }
}
