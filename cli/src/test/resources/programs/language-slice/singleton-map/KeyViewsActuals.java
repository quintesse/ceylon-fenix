import ceylon.language.Category;
import ceylon.language.Collection;
import ceylon.language.Correspondence;
import ceylon.language.Entry;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Map;
import ceylon.language.Null;
import ceylon.language.Set;
import ceylon.language.finished_;
import ceylon.language.identity_;
import ceylon.language.impl.BaseMap;
import ceylon.language.set_;
import consumer.KeyViewCalls;
import consumer.OptionalIntegerId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.language.InternalMap;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class KeyViewsActuals {
    private static final TypeDescriptor STRING = TypeDescriptor.klass(ceylon.language.String.class);
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(ceylon.language.Integer.class);
    private static final TypeDescriptor NIL = TypeDescriptor.klass(Null.class);
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, NIL);
    private static final TypeDescriptor KEY = TypeDescriptor.klass(Key.class);
    private static final Object FINISHED = finished_.get_();

    public static void verify() throws Exception {
        var consumer = new KeyViewCalls("b");
        var a = word("a");
        var b = word("b");
        var c = word("c");
        var backing = new TracedMap();
        backing.put(a, null);
        backing.put(b, ceylon.language.Integer.instance(2));
        var nativeMap = new InternalMap<>(STRING, OPTIONAL, backing);
        var view = consumer.live(nativeMap);
        var base = consumer.base(consumer.correspondence(nativeMap));
        var ordinary = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        check(base instanceof Set<?> && consumer.category(view) == view && ((ReifiedType) view).$getType$().arguments().equals(List.of(STRING)),
                "covariant map getter and reified keys");
        check(method(ordinary, Set.class, Map.class).invoke(null, nativeMap) instanceof Set<?>
                && method(ordinary, Category.class, Correspondence.class).invoke(null, nativeMap) instanceof Set<?>,
                "ordinary typed getters preserve the Set refinement");
        check(backing.traversals == 0 && consumer.member(base, "a") && consumer.size(view) == 2 && !consumer.empty(view)
                && backing.traversals == 0 && backing.reads == 0 && backing.membership == 1, "view creation and membership do not traverse or get");
        var first = view.iterator();
        var second = view.iterator();
        check(first.next() == a && second.next() == a && first.next() == b && second.next() == b
                && first.next() == FINISHED && first.next() == FINISHED && second.next() == FINISHED,
                "native insertion order and independent lazy cursor state");
        backing.remove(a);
        backing.put(c, null);
        check(!view.contains(a) && view.contains(c) && view.getSize() == 2, "existing view tracks changes including null item");
        var snapshot = consumer.snapshot(view);
        var collectionSnapshot = consumer.collectionSnapshot(view);
        backing.clear();
        check(view.getEmpty() && snapshot.contains(b) && snapshot.contains(c)
                && collectionSnapshot.getSize() == 2 && snapshot.$clone() == snapshot, "Set and Collection clone bridge snapshot");
        backing.failure = new IllegalStateException("keys traversal failure");
        try {
            view.iterator();
            throw new AssertionError("expected original failure");
        } catch (IllegalStateException expected) {
            check(expected == backing.failure, "native entry traversal failure is preserved");
        }

        var correspondence = new BareCorrespondence();
        var keys = consumer.base(correspondence);
        check(!(keys instanceof Set<?>) && !consumer.member(keys, "a") && correspondence.queries == 1, "base Category");
        correspondence.present = a;
        check(consumer.member(keys, "a") && consumer.every(keys, input(a, a))
                && !consumer.every(keys, input(a, b)) && correspondence.queries == 6, "base Category companion virtual defines");
        var virtual = new TracedProjection();
        var projected = consumer.live(virtual);
        check(virtual.projections == 0 && projected.contains(a) && virtual.projections == 0, "virtual map is lazy");
        check(projected.iterator().next().equals(a) && virtual.projections == 1, "keys iterator invokes virtual Map.map");

        var stream = input(a, b, a);
        var fromDefault = consumer.first(stream);
        var fromChooser = consumer.chosen(stream);
        check(consumer.same(fromDefault, fromChooser) && consumer.subset(fromDefault, fromChooser)
                && consumer.superset(fromDefault, fromChooser) && fromDefault.equals(fromChooser)
                && consumer.setHash(fromDefault) == fromChooser.hashCode() && stream.opens == 2 && stream.pulls == 8,
                "selected Set equality, protocols and eager factory paths");
        check(!consumer.empty(fromChooser) && !consumer.firstKey(fromChooser).equals("empty") && stream.opens == 2,
                "Set iteration through its stored Summary does not revisit input");
        var ordinaryInput = method(ordinary, Set.class, Iterable.class).invoke(null, input(a));
        check(ordinaryInput instanceof Set<?> ordinarySet && ordinarySet.contains(a), "ordinary registered set holder");
        var different = consumer.first(input(c));
        var ordinaryDiffers = method(ordinary, boolean.class, Set.class, Set.class);
        check(!consumer.differs(fromDefault, fromChooser) && consumer.differs(fromDefault, different)
                && !(Boolean) ordinaryDiffers.invoke(null, fromDefault, fromChooser)
                && (Boolean) ordinaryDiffers.invoke(null, fromDefault, different), "negated virtual Set equality");
        var identitySet = method(ordinary, Set.class, Set.class);
        check(consumer.setIdentity(fromDefault) == fromDefault && identitySet.invoke(null, fromDefault) == fromDefault,
                "applied public Set identity preserves the reference");
        var optional = new OptionalIntegerId();
        var integer = ceylon.language.Integer.instance(23);
        check(optional.keep(integer) == integer && optional.keep(null) == null && optional.after(integer) == 23
                && optional.after(null) == -1 && optional.exact(23) == 23, "native optional Integer identity preserves box, null and fallback");
        check((Long) method(ordinary, long.class, long.class).invoke(null, 23L) == 23L, "private application Token keeps local identity transport");
        var rawText = new String(new char[]{'x'});
        check(identity_.identity(STRING, a) == a && identity_.identity(TypeDescriptor.union(STRING,NIL), null) == null
                && consumer.nullable(rawText) == rawText && consumer.nullable(null) == null
                && method(ordinary, String.class, String.class).invoke(null, rawText) == rawText, "generic identity holder");
        verifyFactories();

        var inherited = new InheritedSet();
        inherited.values.add(a);
        inherited.values.add(b);
        check(inherited.contains(b), "Set default calls checked Collection membership");
        var copy = inherited.$clone();
        inherited.values.clear();
        check(copy.contains(a) && copy.contains(b) && copy.$clone() == copy && inherited.getEmpty(), "Set default clone");
    }

    private static void verifyFactories() {
        var first = new Key(1);
        var equal = new Key(1);
        var other = new Key(2);
        var input = input(first, equal, other);
        var pairs = new ArrayList<Object>();
        var chosen = set_.set(KEY, input, chooser(pairs, null));
        check(pairs.equals(List.of(first, equal)) && pairs.get(0) == first && pairs.get(1) == equal,
                "explicit chooser is called once with original ordered identities");
        var seen = new ArrayList<Key>();
        var cursor = chosen.iterator();
        for (Object item; (item = cursor.next()) != FINISHED;) seen.add((Key) item);
        check(seen.stream().anyMatch(key -> key == first) && seen.stream().noneMatch(key -> key == equal)
                && input.opens == 1 && input.pulls == 4 && chosen.$clone() == chosen,
                "the result keeps the first equal group and is an immutable snapshot");
        input.values.clear();
        check(chosen.contains(first) && chosen.getSize() == 2 && input.opens == 1, "factory is eager");
        var flipped = set_.set(KEY, input(other, equal, first));
        check(flipped.equals(chosen) && chosen.equals(flipped) && flipped.hashCode() == chosen.hashCode(), "set equality and hash ignore encounter order");
        var empty = set_.<Key>set(KEY, input());
        check(empty.getEmpty() && empty.iterator().next() == FINISHED && empty.subset(chosen)
                && chosen.superset(empty) && !chosen.subset(empty) && !empty.superset(chosen), "empty and short-circuit operations");

        var failure = new IllegalStateException("duplicate chooser failure");
        try {
            set_.set(KEY, input(first, equal), chooser(new ArrayList<>(), failure));
            throw new AssertionError("expected duplicate chooser failure");
        } catch (IllegalStateException expected) {
            check(expected == failure, "eager chooser failure identity");
        }
    }

    private static AbstractCallable<Key> chooser(List<Object> seen, IllegalStateException failure) {
        var end = TypeDescriptor.klass(ceylon.language.Empty.class);
        var one = TypeDescriptor.klass(ceylon.language.Tuple.class, KEY, KEY, end);
        return new AbstractCallable<Key>(KEY, TypeDescriptor.klass(ceylon.language.Tuple.class, KEY, KEY, one), "tracing chooser", (short)-1) {
            @Override public Key $call$(Object earlier, Object later) {
                if (failure != null) throw failure;
                seen.add(earlier);
                seen.add(later);
                return (Key) later;
            }
        };
    }

    private static final class Key {
        private final int id;
        Key(int id) { this.id = id; }
        @Override public int hashCode() { return -15; }
        @Override public boolean equals(Object other) { return other instanceof Key key && key.id == id; }
    }

    private static final class TracedMap extends LinkedHashMap<ceylon.language.String, ceylon.language.Integer> {
        private int traversals;
        private int reads;
        private int membership;
        private IllegalStateException failure;
        @Override public boolean containsKey(Object key) { membership++; return super.containsKey(key); }
        @Override public ceylon.language.Integer get(Object key) { reads++; return super.get(key); }
        @Override public java.util.Set<java.util.Map.Entry<ceylon.language.String, ceylon.language.Integer>> entrySet() {
            traversals++;
            if (failure != null) throw failure;
            return super.entrySet();
        }
    }

    private static final class BareCorrespondence implements Correspondence<Object,ceylon.language.Integer> {
        private ceylon.language.String present;
        private int queries;
        @Override public ceylon.language.Integer get(Object key) { throw new AssertionError("keys must use defines"); }
        @Override public boolean defines(Object key) { queries++; return key.equals(present); }
        @Override public TypeDescriptor $correspondenceItem$() { return OPTIONAL; }
    }

    private static final class TracedProjection extends BaseMap<ceylon.language.String,ceylon.language.Integer> {
        private int projections;
        TracedProjection() { super(STRING, OPTIONAL); }
        @Override public long getSize() { return 1; }
        @Override public boolean defines(Object key) { return word("a").equals(key); }
        @Override public ceylon.language.Integer get(Object key) { throw new AssertionError("keys must use defines"); }
        @Override public Iterator<Entry<? extends ceylon.language.String,? extends ceylon.language.Integer>> iterator() {
            return KeyViewsActuals.<Entry<? extends ceylon.language.String,? extends ceylon.language.Integer>>input(
                    new Entry<>(STRING, OPTIONAL, word("a"), null)).iterator();
        }
        @Override public <Result> Iterable<Result,Null> map(TypeDescriptor type, ceylon.language.Callable<? extends Result> f) {
            projections++;
            return super.map(type, f);
        }
        @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Map.class, STRING, OPTIONAL); }
    }

    private static final class InheritedSet implements Set<ceylon.language.String> {
        private final List<ceylon.language.String> values = new ArrayList<>();
        @Override public long getSize() { return values.size(); }
        @Override public TypeDescriptor $setElement$() { return STRING; }
        @Override public Iterator<ceylon.language.String> iterator() { return new Input<>(values).iterator(); }
    }

    private static final class Input<Value> implements Iterable<Value,Null> {
        private final List<Value> values;
        private int opens;
        private int pulls;
        Input(List<Value> values) { this.values = new ArrayList<>(values); }
        @Override public Iterator<Value> iterator() {
            opens++;
            var source = values.iterator();
            return () -> {
                pulls++;
                return source.hasNext() ? source.next() : FINISHED;
            };
        }
    }

    @SafeVarargs private static <Value> Input<Value> input(Value... values) { return new Input<>(List.of(values)); }
    private static ceylon.language.String word(String value) { return ceylon.language.String.instance(value); }
    private static java.lang.reflect.Method method(Class<?> owner, Class<?> output, Class<?>... arguments) {
        var method = java.util.Arrays.stream(owner.getDeclaredMethods())
                .filter(candidate -> java.util.Arrays.equals(candidate.getParameterTypes(), arguments)
                        && candidate.getReturnType() == output).findFirst().orElseThrow();
        method.setAccessible(true);
        return method;
    }
    private static void check(boolean result, String message) { if (!result) throw new AssertionError(message); }
}
