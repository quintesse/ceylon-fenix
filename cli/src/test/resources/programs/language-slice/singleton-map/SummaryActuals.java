import ceylon.language.Array;
import ceylon.language.Entry;
import ceylon.language.Iterable;
import ceylon.language.Map;
import ceylon.language.Null;
import ceylon.language.finished_;
import ceylon.language.impl.BaseMap;
import ceylon.language.runtime_;
import consumer.Lookup;
import consumer.SummaryCalls;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class SummaryActuals {
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(ceylon.language.Integer.class);
    private static final TypeDescriptor NIL = TypeDescriptor.klass(Null.class);
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, NIL);
    private static final TypeDescriptor TEXT = TypeDescriptor.klass(ceylon.language.String.class);
    private static final TypeDescriptor KEY = TypeDescriptor.klass(Key.class);
    private static final TypeDescriptor INPUT = TypeDescriptor.klass(Input.class);
    private static final TypeDescriptor EMPTY = TypeDescriptor.klass(ceylon.language.Empty.class);
    private static final Object FINISHED = finished_.get_();

    public static void verify() throws Exception {
        var compiler = new SummaryCalls(100);
        var representative = ceylon.language.String.instance("a");
        var equalKey = ceylon.language.String.instance(new String(new char[]{'a'}));
        check(representative != equalKey && representative.equals(equalKey), "equal keys have distinct identities");
        var entries = new InputStream<>(List.of(entry(representative, null), entry(equalKey, value(4)), entry(equalKey, value(5))));
        var first = compiler.first(entries);
        var chosen = compiler.chosen(entries);
        check(first.get(representative).longValue() == 4 && chosen.get(representative).longValue() == 45
                && entries.opens == 2 && entries.pulls == 8, "first wins after null and captured chooser runs in order");
        check(((Entry<?,?>) chosen.iterator().next()).getKey() == representative, "factory retains first key");

        var inputs = new InputStream<>(List.of(value(0), value(-1), value(5), value(9)));
        var totals = compiler.totals(inputs);
        var present = ceylon.language.String.instance("pos");
        var missing = ceylon.language.String.instance("missing");
        check(totals.getEmpty() == false && totals.getSize() == 2 && totals.get(ceylon.language.String.instance("neg")).longValue() == 99
                && totals.getOrDefault(INTEGER, present, value(7)) == null
                && ((ceylon.language.Integer) totals.getOrDefault(INTEGER, missing, value(7))).longValue() == 7
                && inputs.opens == 1 && inputs.pulls == 5, "distinct Element/Group/Result and present-null");
        inputs.values.clear();
        check(totals.$clone() == totals && totals.getSize() == 2 && inputs.opens == 1, "eager summary identity clone");
        var ordinary = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        var sum = method(ordinary, Map.class, Iterable.class, long.class);
        var map = method(ordinary, Map.class, Iterable.class, long.class, long.class);
        var ordinaryTotals = (Map<?,?>) sum.invoke(null, new InputStream<>(List.of(value(0), value(5), value(8))), 10L);
        var ordinaryMap = (Map<?,?>) map.invoke(null, entries, 80L, 100L);
        check(((ceylon.language.Integer) ordinaryTotals.get(ceylon.language.String.instance("present"))).longValue() == 23
                && ((ceylon.language.Integer) ordinaryMap.get(representative)).longValue() == 405,
                "ordinary virtual and static calls use boxed scalar callbacks");

        verifyCheckedCarriers(compiler, ordinary);
        verifyRehashAndArray();
        verifyFactoryFailures(representative);
        var fallback = new InheritedClone();
        fallback.entries.add(entry(representative, value(10)));
        var copied = new Lookup().copied(fallback);
        fallback.entries.set(0, entry(representative, value(20)));
        check(copied != fallback && copied.get(representative).longValue() == 10 && copied.$clone() == copied
                && fallback.get(representative).longValue() == 20, "checked Map clone uses an eager snapshot");
        var empty = new Lookup().copied(new InheritedClone());
        var applied = ((ReifiedType) empty).$getType$();
        check(empty.getEmpty() && applied.arguments().get(1).equals(TEXT) && applied.arguments().get(2).equals(OPTIONAL)
                && empty.iterator().next() == FINISHED, "descriptors survive an empty clone");
    }

    private static void verifyCheckedCarriers(SummaryCalls compiler, Class<?> ordinary) throws Exception {
        var bucket = ceylon.language.String.instance("bucket");
        var optionalReader = method(ordinary, ceylon.language.Character.class, Map.class, String.class);
        var letter = ceylon.language.Character.instance('p');
        var missing = compiler.collect(new InputStream<>(List.of(letter, ceylon.language.Character.instance('z'))));
        var present = compiler.collect(new InputStream<>(List.of(letter)));
        check(missing.defines(bucket) && missing.get(bucket) == null && letter.equals(present.get(bucket))
                && optionalReader.invoke(null, missing, "bucket") == null
                && optionalReader.invoke(null, present, "bucket") == present.get(bucket), "genuine nullable Character carrier");
        check(compiler.existsTotal(new InputStream<>(List.of(value(1), value(2), value(3)))).get(bucket).longValue() == 6,
                "checked exists narrows absent and present accumulator input");

        var array = new Array<>(INTEGER, Array.ofSize_, 3, value(4));
        var arrayCall = method(ordinary, Map.class, Array.class);
        var sizedCall = method(ordinary, Map.class, long.class);
        var ordinaryArray = (Map<?,?>) arrayCall.invoke(null, array);
        var ordinarySized = (Map<?,?>) sizedCall.invoke(null, 3L);
        check(compiler.arrayTotal(array).get(bucket).longValue() == 12
                && compiler.sizedTotal(3).get(bucket).longValue() == 21
                && ((ceylon.language.Integer) ordinaryArray.get(bucket)).longValue() == 12
                && ((ceylon.language.Integer) ordinarySized.get(bucket)).longValue() == 18,
                "ordinary and separate native Array receivers and named constructors");
        check(compiler.sizedTotal(-1).getEmpty() && ((Map<?,?>) sizedCall.invoke(null, -1L)).getEmpty(),
                "native zero-length receiver with absent input");
    }

    private static void verifyRehashAndArray() throws Exception {
        var count = new int[]{0};
        var grouped = new ArrayList<Input>();
        var accumulated = new ArrayList<Input>();
        var observed = new ArrayList<Integer>();
        var initial = new ArrayList<Input>();
        Key representative = null;
        Input duplicate = null;
        for (int i = 0; i < 65; i++) {
            var key = new Key(i, i == 64 ? java.lang.Integer.MIN_VALUE : -7, count);
            if (i == 0) representative = key;
            initial.add(new Input(key, i == 0 || i == 64 ? null : value(i)));
            if (i == 31) {
                duplicate = new Input(new Key(0, -7, count), value(800));
                initial.add(duplicate);
                initial.add(new Input(null, value(900)));
            }
        }
        var source = new InputStream<>(initial);
        var result = source.summarize(INPUT, KEY, OPTIONAL,
                unary(KEY, INPUT, input -> {
                    var pair = (Input) input;
                    observed.add(count[0]);
                    grouped.add(pair);
                    return pair.key();
                }),
                binary(OPTIONAL, OPTIONAL, INPUT, (partial, input) -> {
                    var pair = (Input) input;
                    accumulated.add(pair);
                    check(partial == null, "first values and nullable prior reach accumulator unchanged");
                    return pair.result();
                }));
        check(grouped.equals(initial) && accumulated.size() == 66 && accumulated.get(32) == duplicate
                && observed.get(32) == 32 && observed.get(33) == 33 && observed.get(34) == 33
                && observed.get(35) == 67 && count[0] == 164 && source.opens == 1 && source.pulls == 68
                && result.getSize() == 65, "rehash at 33 and 65 without rerunning source callbacks");
        check(result.getClass().getName().equals("ceylon.language.Summary")
                && result.getClass().getClassLoader() == Map.class.getClassLoader(), "authentic Summary owner");
        var cursorA = result.iterator();
        var cursorB = result.iterator();
        boolean foundFirst = false;
        for (int i = 0; i < 65; i++) {
            var left = (Entry<?,?>) cursorA.next();
            var right = (Entry<?,?>) cursorB.next();
            check(left != right && left.getKey() == right.getKey() && left.getItem() == right.getItem(),
                    "independent cursor and fresh reified entries");
            check(left.$getType$().arguments().equals(List.of(KEY, OPTIONAL)), "applied Entry descriptors");
            if (((Key) left.getKey()).id == 0) {
                check(left.getKey() == representative && ((ceylon.language.Integer) left.getItem()).longValue() == 800, "first representative");
                foundFirst = true;
            }
        }
        check(foundFirst && cursorA.next() == FINISHED && cursorA.next() == FINISHED && cursorB.next() == FINISHED
                && result.defines(new Key(64, java.lang.Integer.MIN_VALUE, count)) && result.get(new Key(64, java.lang.Integer.MIN_VALUE, count)) == null,
                "canonical exhaustion and addressable minimum hash");

        var storeField = result.getClass().getDeclaredField("store");
        storeField.setAccessible(true);
        var store = (Array<?>) storeField.get(result);
        check(store.getSize() == 64, "twice doubled storage");
        var contents = Array.class.getDeclaredField("array");
        contents.setAccessible(true);
        var physical = (Object[]) contents.get(store);
        var node = physical[7];
        check(node != null && physical.getClass().getComponentType() == node.getClass()
                && physical[0] != null && physical[1] == null, "nullable buckets have the original reference component");
        var descriptor = store.$getType$().arguments().getFirst();
        var filled = new Array<>(descriptor, Array.ofSize_, 3, node);
        check(filled.getFromFirst(0) == node && filled.getFromFirst(2) == node, "reference fill retains identity");
        filled.set(1, null);
        check(filled.getFromFirst(1) == null, "native nullable update");
        check(new Array<>(INTEGER, Array.ofSize_, 2, value(7)).getFromFirst(1).equals(value(7))
                && new Array<>(descriptor, Array.ofSize_, -7, node).getSize() == 0, "native primitive fill and negative size");
        try {
            new Array<>(descriptor, Array.ofSize_, runtime_.get_().getMaxArraySize() + 1, node);
            throw new AssertionError("expected native excessive-size failure");
        } catch (ceylon.language.AssertionError failure) {
            check(failure.getMessage().contains("array size must be no larger"), "original maximum-size check");
        }
    }

    private static void verifyFactoryFailures(ceylon.language.String key) {
        var calls = new ArrayList<String>();
        var stream = new InputStream<>(List.of(entry(key, null), entry(key, value(4)), entry(key, value(5))));
        var result = ceylon.language.map_.map(TEXT, OPTIONAL, stream,
                binary(OPTIONAL, OPTIONAL, OPTIONAL, (left, right) -> {
                    calls.add(((ceylon.language.Integer) left).longValue() + ":" + ((ceylon.language.Integer) right).longValue());
                    return (ceylon.language.Integer) null;
                }));
        check(calls.equals(List.of("4:5")) && result.defines(key) && result.get(key) == null, "chooser sees original order and may return null");
        var failure = new IllegalStateException("eager source failure");
        stream.failure = failure;
        try {
            ceylon.language.map_.map(TEXT, OPTIONAL, stream);
            throw new AssertionError("expected eager source failure");
        } catch (IllegalStateException same) {
            check(same == failure, "eager source exception identity");
        }
        stream.failure = null;
        try {
            ceylon.language.map_.map(TEXT, OPTIONAL, stream,
                    binary(OPTIONAL, OPTIONAL, OPTIONAL, (left, right) -> { throw failure; }));
            throw new AssertionError("expected eager callback failure");
        } catch (IllegalStateException same) {
            check(same == failure, "eager callback exception identity");
        }
    }

    public static final class Key {
        final int id;
        final int hash;
        final int[] count;
        Key(int id, int hash, int[] count) { this.id = id; this.hash = hash; this.count = count; }
        @Override public int hashCode() { count[0]++; return hash; }
        @Override public boolean equals(Object other) { return other instanceof Key key && key.id == id; }
    }

    public record Input(Key key, ceylon.language.Integer result) {}

    private static class InputStream<Value> implements Iterable<Value,Null> {
        final List<Value> values;
        int opens;
        int pulls;
        IllegalStateException failure;
        InputStream(List<Value> values) { this.values = new ArrayList<>(values); }
        public ceylon.language.Iterator<Value> iterator() {
            opens++;
            return new ceylon.language.Iterator<>() {
                private int index;
                public Object next() {
                    pulls++;
                    if (index < values.size()) return values.get(index++);
                    if (failure != null) throw failure;
                    return FINISHED;
                }
            };
        }
    }

    private static final class InheritedClone extends BaseMap<ceylon.language.String,ceylon.language.Integer> {
        final List<Entry<ceylon.language.String,ceylon.language.Integer>> entries = new ArrayList<>();
        InheritedClone() { super(TEXT, OPTIONAL); }
        public long getSize() { return entries.size(); }
        public boolean defines(Object key) { return entries.stream().anyMatch(entry -> key.equals(entry.getKey())); }
        public ceylon.language.Integer get(Object key) {
            return entries.stream().filter(entry -> key.equals(entry.getKey())).findFirst().map(Entry::getItem).orElse(null);
        }
        public ceylon.language.Iterator<Entry<? extends ceylon.language.String,? extends ceylon.language.Integer>> iterator() {
            return new InputStream<Entry<? extends ceylon.language.String,? extends ceylon.language.Integer>>(
                    new ArrayList<>(entries)).iterator();
        }
        public TypeDescriptor $getType$() { return TypeDescriptor.klass(Map.class, TEXT, OPTIONAL); }
    }

    private static ceylon.language.Integer value(long number) { return ceylon.language.Integer.instance(number); }
    private static Entry<ceylon.language.String,ceylon.language.Integer> entry(ceylon.language.String key, ceylon.language.Integer value) {
        return new Entry<>(TEXT, OPTIONAL, key, value);
    }

    private static <Result> AbstractCallable<Result> unary(TypeDescriptor output, TypeDescriptor input, Function<Object,Result> action) {
        return new AbstractCallable<Result>(output, one(input), "grouping witness", (short)-1) {
            public Result $call$(Object value) { return action.apply(value); }
        };
    }

    private static <Result> AbstractCallable<Result> binary(TypeDescriptor output, TypeDescriptor left, TypeDescriptor right,
            BiFunction<Object,Object,Result> action) {
        return new AbstractCallable<Result>(output, TypeDescriptor.klass(ceylon.language.Tuple.class,
                TypeDescriptor.union(left, right), left, one(right)), "accumulating witness", (short)-1) {
            public Result $call$(Object first, Object second) { return action.apply(first, second); }
        };
    }

    private static TypeDescriptor one(TypeDescriptor input) {
        return TypeDescriptor.klass(ceylon.language.Tuple.class, input, input, EMPTY);
    }

    private static java.lang.reflect.Method method(Class<?> owner, Class<?> result, Class<?>... types) {
        var method = java.util.Arrays.stream(owner.getDeclaredMethods())
                .filter(candidate -> candidate.getReturnType() == result
                        && java.util.Arrays.equals(candidate.getParameterTypes(), types))
                .findFirst().orElseThrow();
        method.setAccessible(true);
        return method;
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }
}
