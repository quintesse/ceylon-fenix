import ceylon.language.Array;
import ceylon.language.ArraySequence;
import ceylon.language.Callable;
import ceylon.language.Character;
import ceylon.language.Collection;
import ceylon.language.Empty;
import ceylon.language.Entry;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Map;
import ceylon.language.Null;
import ceylon.language.Sequence;
import ceylon.language.Sequential;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.sequence_;
import ceylon.language.meta.declaration.TypeParameter;
import ceylon.language.meta.declaration.Variance;
import ceylon.language.meta.declaration.invariant_;
import ceylon.language.meta.model.Generic;
import ceylon.language.meta.model.Type;
import consumer.MapItemsCalls;
import java.util.LinkedHashMap;
import org.eclipse.ceylon.compiler.java.language.InternalMap;
import org.eclipse.ceylon.compiler.java.runtime.metamodel.Metamodel;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class MapItemsActuals {
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(Integer.class);
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, Null.$TypeDescriptor$);
    private static final TypeDescriptor STRING = TypeDescriptor.klass(ceylon.language.String.class);
    private static final MapItemsCalls CONSUMER = new MapItemsCalls();

    public static void verify(
            Map<? extends TypeParameter, ? extends Type<?>> types,
            Map<? extends TypeParameter, ? extends Sequence<? extends Object>> variances,
            Map<? extends TypeParameter, ? extends Type<?>> emptyTypes,
            Map<? extends TypeParameter, ? extends Sequence<? extends Object>> emptyVariances,
            TypeParameter parameter) {
        views();
        definiteSnapshots();
        var actual = new NativeArgumentMaps(types, variances);
        var expectedType = types.get(parameter);
        var expectedPair = (Tuple<?, ?, ?>) variances.get(parameter);
        var typeList = actual.getTypeArgumentList();
        var varianceList = actual.getTypeArgumentWithVarianceList();
        check(actual.getTypeArguments() == types && actual.getTypeArgumentWithVariances() == variances
                && typeList instanceof ArraySequence<?> && varianceList instanceof ArraySequence<?>
                && typeList.getFromFirst(0) == expectedType && varianceList.getFromFirst(0) == expectedPair
                && CONSUMER.typeSize(actual) == 1 && CONSUMER.varianceSize(actual) == 1
                && CONSUMER.firstType(actual) == expectedType && CONSUMER.firstVariance(actual) == expectedPair
                && CONSUMER.traverseType(actual) == expectedType && CONSUMER.traverseVariance(actual) == expectedPair
                && expectedPair.getFromFirst(0) == expectedType && expectedPair.getFromFirst(1) == invariant_.get_(),
                "original native argument lists, exact references and separate Ceylon access");
        var typeView = CONSUMER.typeItems(types);
        var pairView = CONSUMER.varianceItems(tupleMap(variances));
        check(typeView.iterator().next() == expectedType
                && ((Sequential<?>) CONSUMER.typeCopy(typeView)).getFromFirst(0) == expectedType
                && pairView.iterator().next() == expectedPair && CONSUMER.traverseItems(pairView) == expectedPair
                && CONSUMER.containsPair(pairView, expectedPair)
                && CONSUMER.traverseItems(CONSUMER.varianceItems(tupleMap(emptyVariances))) == null
                && !CONSUMER.containsPair(CONSUMER.varianceItems(tupleMap(emptyVariances)), expectedPair),
                "separate Ceylon typed Items views");
        var declaredType = ((ArraySequence<?>) typeList).$getType$().arguments().getFirst();
        var declaredPair = ((ArraySequence<?>) varianceList).$getType$().arguments().getFirst();
        check(declaredType.equals(Metamodel.TD_ClosedTypeOfAnything) && declaredPair.equals(Metamodel.TD_ClosedTypeArgument)
                && !expectedPair.$getType$().equals(declaredPair), "list storage retains declared descriptors");
        var empty = new NativeArgumentMaps(emptyTypes, emptyVariances);
        check((Object) empty.getTypeArgumentList() == empty_.get_()
                && (Object) empty.getTypeArgumentWithVarianceList() == empty_.get_()
                && CONSUMER.firstType(empty) == null && CONSUMER.firstVariance(empty) == null
                && CONSUMER.traverseType(empty) == null && CONSUMER.traverseVariance(empty) == null,
                "both native helpers return canonical Empty for real empty maps");
        ordinary(actual, empty, pairView, CONSUMER.varianceItems(tupleMap(emptyVariances)), expectedType, expectedPair);

        var variance = TypeDescriptor.klass(Variance.class);
        var type = Metamodel.TD_ClosedTypeOfAnything;
        var backwards = TypeDescriptor.klass(Tuple.class, TypeDescriptor.tupleUnion(type, variance), variance,
                TypeDescriptor.klass(Tuple.class, type, type, TypeDescriptor.klass(Empty.class)));
        refuses(() -> new Array<>(backwards, 1, expectedPair));
        refuses(() -> new Array<>(TypeDescriptor.klass(Type.class, TypeDescriptor.nothing()), 1, expectedType));
    }

    private static void ordinary(Generic actual, Generic empty, Collection<?> items, Collection<?> emptyItems,
                                 Type<?> expectedType, Tuple<?, ?, ?> expectedPair) {
        try {
            var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program", false, MapItemsActuals.class.getClassLoader());
            var types = method(program, Type.class, Generic.class);
            var pairs = method(program, Tuple.class, Generic.class);
            var view = method(program, Tuple.class, Collection.class);
            var contains = method(program, boolean.class, Collection.class, Tuple.class);
            check(types.invoke(null, actual) == expectedType && types.invoke(null, empty) == null
                    && pairs.invoke(null, actual) == expectedPair && pairs.invoke(null, empty) == null
                    && view.invoke(null, items) == expectedPair && view.invoke(null, emptyItems) == null
                    && (boolean) contains.invoke(null, items, expectedPair)
                    && !(boolean) contains.invoke(null, emptyItems, expectedPair),
                    "ordinary registered Type and variance list loops and tuple item contains");
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError(failure);
        }
    }

    private static java.lang.reflect.Method method(Class<?> owner, Class<?> output, Class<?>... arguments) {
        var method = java.util.Arrays.stream(owner.getDeclaredMethods()).filter(candidate -> candidate.getReturnType() == output
                && java.util.Arrays.equals(candidate.getParameterTypes(), arguments)).findFirst().orElseThrow();
        method.setAccessible(true);
        return method;
    }

    private static void definiteSnapshots() {
        var integer = Integer.instance(1_234_567_890L);
        var character = Character.instance(0x1F642);
        check(new Array<>(INTEGER, 1, integer).toArray().getClass() == long[].class,
                "ordinary Integer Array keeps primitive storage");
        var characterType = TypeDescriptor.klass(Character.class);
        check(new Array<>(characterType, 1, character).toArray().getClass() == int[].class,
                "ordinary Character Array keeps primitive storage");
        shallow(INTEGER, integer);
        shallow(characterType, character);
    }

    private static <E> void shallow(TypeDescriptor element, E original) {
        var backing = new LinkedHashMap<ceylon.language.String, E>();
        backing.put(key("first"), original);
        backing.put(key("second"), original);
        var map = new InternalMap<>(STRING, element, backing);
        var items = map.getItems();
        var clone = items.$clone();
        var sequence = (ArraySequence<?>) clone;
        check(sequence.$getType$().arguments().getFirst() == element && sequence.getFromFirst(0) == original
                && sequence.iterator().next() == original && sequence.getFromFirst(1) == original
                && sequence.getFirst() == original && ((Sequential<?>) sequence.measure(1, 1)).getFromFirst(0) == original
                && ((Sequential<?>) sequence.spanFrom(1)).getFromFirst(0) == original
                && sequence_.sequence(element, Null.$TypeDescriptor$, items).getFromFirst(0) == original,
                "definite item snapshots and slices retain exact boxed references");
        backing.clear();
        check(items.getEmpty() && sequence.getSize() == 2 && (Object) items.$clone() == empty_.get_(),
                "definite clone snapshot and canonical Empty");
    }

    private static void views() {
        var one = Integer.instance(17);
        var two = Integer.instance(2147483647L);
        var backing = new LinkedHashMap<ceylon.language.String, Integer>();
        var receiver = new ObservedMap(backing);
        var view = CONSUMER.items(receiver);
        var empty = CONSUMER.copy(view);
        check(receiver.maps == 1 && receiver.predicates == 0 && (Object) empty == empty_.get_()
                && empty.$clone() == empty && !empty.contains(one) && view.getEmpty(), "actual empty Collection/Sequential");
        backing.put(key("a"), one);
        var single = CONSUMER.copy(view);
        check(single instanceof ArraySequence<?> && ((Sequential<?>) single).getFromFirst(0) == one
                && single.$clone() == single, "single snapshot is the original ArraySequence with Collection refinement");
        int before = receiver.maps;
        int preProjection = receiver.projected;
        var future = CONSUMER.items(receiver);
        check(receiver.maps == before, "getter does not invoke outer map");
        backing.put(key("b"), null);
        backing.put(key("c"), one);
        backing.put(key("d"), two);
        var first = future.iterator();
        var second = future.iterator();
        check(receiver.maps == before + 2 && receiver.projected == preProjection, "iterator invokes outer map, projection waits until next");
        check(first.next() == one && second.next() == one && first.next() == null && first.next() == one
                && first.next() == two && first.next() == finished_.get_() && first.next() == finished_.get_()
                && second.next() == null && CONSUMER.size(future) == 4, "order, nulls, duplicate references and fresh cursors");
        int checks = receiver.checked;
        check(future.contains(one) && receiver.checked == checks + 1 && receiver.predicates == 1,
                "virtual checked any and predicate short circuit");
        receiver.forceAny = true;
        check(future.contains(Integer.instance(500)) && receiver.checked == checks + 1, "receiver override owns result");
        receiver.forceAny = false;
        receiver.mapFailure = new IllegalStateException("mapping failure");
        try {
            future.iterator();
            throw new AssertionError("mapping failure did not escape");
        } catch (IllegalStateException failure) {
            check(failure == receiver.mapFailure, "identity of mapping failure");
        }
        receiver.mapFailure = null;

        var clone = CONSUMER.copy(future);
        var sequential = (Sequential<?>) clone;
        check(clone instanceof ArraySequence<?> && clone.getSize() == 4 && sequential.getFromFirst(0) == one
                && sequential.getFromFirst(1) == null && sequential.getFromFirst(2) == one
                && sequential.getFromFirst(3) == two && clone.contains(two), "shallow native snapshot");
        var snapshotCarrier = (ArraySequence<?>) clone;
        Iterable<Object, Null> override = new Iterable<>() {
            @Override public Iterator<Object> iterator() { throw new AssertionError("sequence must be virtual"); }
            @Override public Sequential<?> sequence() { return snapshotCarrier; }
        };
        check(sequence_.sequence(OPTIONAL, Null.$TypeDescriptor$, override) == snapshotCarrier, "holder preserves override identity");
        try {
            sequence_.sequence(OPTIONAL, TypeDescriptor.nothing(), empty_.get_());
            throw new AssertionError("impossible absent accepted");
        } catch (ceylon.language.AssertionError expected) {
            check(expected.getMessage().contains("is Absent null"), "checked absent assertion");
        }
        check(sequence_.sequence(INTEGER, Null.$TypeDescriptor$, empty_.get_()) == null, "holder nullable empty result");

        var permutation = nativeMap(two, null, one, one, null);
        var varied = nativeMap(two, one, two);
        check(future.equals(permutation.getItems()) && permutation.getItems().equals(future)
                && !future.equals(varied.getItems()) && !future.equals(clone), "original Items test and nonnull multiset equality");
        long expectedHash = new Entry<>(INTEGER, INTEGER, one, Integer.instance(2)).getHash()
                + new Entry<>(INTEGER, INTEGER, two, Integer.instance(1)).getHash();
        var frequencies = future.frequencies(OPTIONAL);
        check(frequencies.get(one).longValue() == 2 && frequencies.get(two).longValue() == 1
                && frequencies.getSize() == 2 && frequencies.getHash() == expectedHash
                && expectedHash > java.lang.Integer.MAX_VALUE && future.hashCode() == (int) expectedHash
                && future.hashCode() == permutation.getItems().hashCode(), "actual Summary long hash, counts and JVM bridge");
        backing.clear();
        check(view.getEmpty() && future.getSize() == 0 && sequential.getSize() == 4, "live view and isolated shallow snapshot");
    }

    private record NativeArgumentMaps(Map<? extends TypeParameter, ? extends Type<?>> getTypeArguments,
                                      Map<? extends TypeParameter, ? extends Sequence<? extends Object>> getTypeArgumentWithVariances)
            implements Generic {
        @Override public Sequential<? extends Type<?>> getTypeArgumentList() { return Metamodel.getTypeArgumentList(this); }
        @Override public Sequential<? extends Sequence<? extends Object>> getTypeArgumentWithVarianceList() {
            return Metamodel.getTypeArgumentWithVarianceList(this);
        }
    }

    private static final class ObservedMap extends InternalMap<ceylon.language.String, Integer> {
        int maps, predicates, checked, projected;
        boolean forceAny;
        IllegalStateException mapFailure;

        ObservedMap(LinkedHashMap<ceylon.language.String, Integer> backing) { super(STRING, OPTIONAL, backing); }

        @Override public boolean any(Callable<? extends ceylon.language.Boolean> selecting) {
            predicates++;
            if (forceAny) return true;
            var cursor = iterator();
            for (Object entry; (entry = cursor.next()) != finished_.get_();) {
                checked++;
                if (selecting.$call$(entry).booleanValue()) return true;
            }
            return false;
        }

        @Override public <R> Iterable<R, Null> map(TypeDescriptor type, Callable<? extends R> collecting) {
            maps++;
            if (mapFailure != null) throw mapFailure;
            if (type != OPTIONAL) throw new AssertionError("projected callable lost its explicit result descriptor");
            var mapped = super.map(type, collecting);
            return () -> {
                var cursor = mapped.iterator();
                return () -> { projected++; return cursor.next(); };
            };
        }
    }

    private static InternalMap<ceylon.language.String, Integer> nativeMap(Integer... values) {
        var map = new LinkedHashMap<ceylon.language.String, Integer>();
        for (int i = 0; i < values.length; i++) map.put(key(java.lang.Integer.toString(i)), values[i]);
        return new InternalMap<>(STRING, OPTIONAL, map);
    }

    private static ceylon.language.String key(String name) { return ceylon.language.String.instance(name); }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Map<? extends TypeParameter, ? extends Tuple<?, ?, ?>> tupleMap(
            Map<? extends TypeParameter, ? extends Sequence<? extends Object>> map) { return (Map) map; }

    private static void refuses(Runnable action) {
        try {
            action.run();
            throw new AssertionError("unbound descriptor accepted");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains("Array requires"), expected.toString());
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
