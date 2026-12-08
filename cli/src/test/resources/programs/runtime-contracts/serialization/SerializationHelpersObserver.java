package ceylon.language.serialization;

import ceylon.language.Character;
import ceylon.language.Boolean;
import ceylon.language.Empty;
import ceylon.language.Tuple;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterable;
import ceylon.language.impl.BaseIterator;
import java.lang.reflect.Modifier;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

@SuppressWarnings("unchecked")
public final class SerializationHelpersObserver {
    private static final TypeDescriptor CHARACTER = TypeDescriptor.klass(Character.class);
    private static final TypeDescriptor NULL = TypeDescriptor.klass(Null.class);
    private static final TypeDescriptor OPTIONAL_INTEGER = TypeDescriptor.union(TypeDescriptor.klass(Integer.class), NULL);
    private static final Object FINISHED = finished_.get_();

    public static void main(String[] args) throws Exception {
        var runtime = Path.of(args[0]).toRealPath();
        var observer = Path.of(args[1]).toRealPath();
        check(!runtime.equals(observer) && origin(SerializationHelpersObserver.class).equals(observer), "observer JAR origin");
        for (var owner : List.of(NativeMap.class, NativeDeque.class, BaseIterable.class, BaseIterator.class)) {
            check(origin(owner).equals(runtime) && owner.getClassLoader() == SerializationHelpersObserver.class.getClassLoader(),
                    "relocated runtime owner: " + owner);
        }
        check(!Modifier.isPublic(NativeMap.class.getModifiers()) && !Modifier.isPublic(NativeDeque.class.getModifiers()),
                "both Ceylon owners are package local");

        map();
        reverseDescriptors();
        inheritedIterable();
        deque();
        CheckedEmissionObserver.verify(runtime, observer);
        NativeHelpersObserver.verify(runtime, observer);
        GenericInterfacesObserver.verify(runtime, observer);
        NativeMetadataObserver.verify(runtime, observer);
        AnnotationProtocolsObserver.verify(runtime, observer);
    }

    private static void inheritedIterable() {
        var character = TypeDescriptor.klass(Character.class);
        var integer = TypeDescriptor.klass(Integer.class);
        var map = new NativeMap<Character, Integer>(character, OPTIONAL_INTEGER);
        var first = Character.instance('a');
        var second = Character.instance('b');
        var third = Character.instance('c');
        var one = Integer.instance(1);
        var two = Integer.instance(2);
        var zero = Integer.instance(0);
        map.put(first, one);
        map.put(second, null);
        map.put(third, two);
        var items = base(map.getItems());
        var keys = base(map.getKeys());
        var current = list(items);
        check(current.size() == 3 && current.contains(null) && keys.getSize() == 3 && !items.getEmpty()
                && items.getSize() == 3 && items.contains(one) && !items.contains(null) && !items.contains(zero),
                "actual inherited size, emptiness and non-null member comparison");
        check(items.getFirst() == current.getFirst() && items.getLast() == current.getLast()
                && list(items.getRest()).equals(current.subList(1, 3)) && items.by(1) == items
                && list(items.by(2)).equals(Arrays.asList(current.getFirst(), current.getLast()))
                && items.longerThan(-1) && items.longerThan(2) && !items.longerThan(3)
                && !items.shorterThan(3) && items.shorterThan(4) && !items.shorterThan(0),
                "first, last, rest, striding and length tests use real map iteration");
        try {
            items.by(0);
            throw new AssertionError("accepted a nonpositive step");
        } catch (ceylon.language.AssertionError expected) {
            check(expected.getMessage().contains("step size"), "checked stride assertion");
        }
        check(items.containsEvery(elements(one, two)) && !items.containsEvery(elements(one, zero))
                && items.containsAny(elements(zero, two)) && !items.containsAny(elements(null, zero)),
                "real Category membership loops call the map view's checked contains");
        var visits = new java.util.concurrent.atomic.AtomicInteger();
        var tuple = TypeDescriptor.klass(Tuple.class, OPTIONAL_INTEGER, OPTIONAL_INTEGER, TypeDescriptor.klass(Empty.class));
        check(items.any(new AbstractCallable<Boolean>(Boolean.$TypeDescriptor$, tuple, "Boolean(Integer?)", (short)-1) {
            @Override public Boolean $call$(Object value) { return Boolean.instance(visits.incrementAndGet() == 1); }
        }) && visits.get() == 1, "original checked any stops after the first match");
        var coalesced = items.getCoalesced();
        var sameDefault = items.defaultNullElements(integer, zero);
        var mixedDefault = items.defaultNullElements(character, first);
        check(list(coalesced).equals(current.stream().filter(java.util.Objects::nonNull).toList())
                && list(sameDefault).equals(current.stream().map(value -> value == null ? zero : value).toList())
                && list(mixedDefault).equals(current.stream().map(value -> value == null ? first : value).toList()),
                "nullable map values preserve order across real null filter and virtual map");
        var coalescedType = ((TypeDescriptor.Generic) ((ReifiedType) coalesced).$getType$()).getTypeArgument(0);
        var sameType = ((TypeDescriptor.Generic) ((ReifiedType) sameDefault).$getType$()).getTypeArgument(0);
        var mixedType = ((TypeDescriptor.Generic) ((ReifiedType) mixedDefault).$getType$()).getTypeArgument(0);
        var definite = TypeDescriptor.intersection(OPTIONAL_INTEGER, ceylon.language.Object.$TypeDescriptor$);
        check(coalescedType.equals(definite) && sameType.equals(TypeDescriptor.union(integer, definite))
                && mixedType.equals(TypeDescriptor.union(character, definite)) && !mixedType.containsNull(),
                "reified null exclusion and genuine mixed result union");
        var keyCopy = keys.sequence();
        var valueCopy = items.sequence();
        var keyOrder = list(keys);
        map.put(second, zero);
        check(list(coalesced).contains(zero) && items.contains(zero) && valueCopy.getSize() == 3 && keyCopy.getSize() == 3,
                "lazy inherited views see mutation and materialized sequence keeps its size");
        for (int i = 0; i < 3; i++)
            check(keyCopy.getFromFirst(i).equals(keyOrder.get(i)),
                    "materialized Character keys retain order");
        for (int i = 0; i < 3; i++)
            check(valueCopy.getFromFirst(i) == current.get(i), "nullable Integer sequence retains original values and order");
    }

    @SuppressWarnings("unchecked")
    private static <E> BaseIterable<E, Null> base(Iterable<E, ?> view) { return (BaseIterable<E, Null>) view; }

    private static List<Object> list(Iterable<?, ?> view) {
        var captured = new ArrayList<Object>();
        var cursor = view.iterator();
        for (var item = cursor.next(); item != FINISHED; item = cursor.next()) captured.add(item);
        return captured;
    }

    private static Iterable<Object, Null> elements(Object... values) {
        return new BaseIterable<>(ceylon.language.Anything.$TypeDescriptor$, Null.$TypeDescriptor$) {
            @Override public ceylon.language.Iterator<Object> iterator() {
                var cursor = Arrays.asList(values).iterator();
                return () -> cursor.hasNext() ? cursor.next() : FINISHED;
            }
        };
    }

    private static void map() {
        var map = new NativeMap<Character, Integer>(CHARACTER, OPTIONAL_INTEGER);
        var other = new NativeMap<Character, Integer>(CHARACTER, OPTIONAL_INTEGER);
        descriptor(map, NativeMap.class, CHARACTER, OPTIONAL_INTEGER);
        var key = Character.instance('x');
        var missing = Character.instance('!');
        var before = map.getItems();
        descriptor(before, BaseIterable.class, OPTIONAL_INTEGER, NULL);
        check(before != map.getItems() && map.getKeys() != map.getKeys(), "fresh views");
        check(map.getSize() == 0 && !map.contains(key) && map.get(key) == null, "fresh map");
        exhausted(before.iterator());
        exhausted(map.getKeys().iterator());

        var first = Integer.instance(8_123);
        var changed = Integer.instance(7_124);
        var extra = Character.instance('z');
        var empty = Character.instance('n');
        var second = Character.instance('y');
        map.put(key, first);
        check(map.get(key) == first && map.getSize() == 1, "insert boxed identity");
        check(map.toString().equals(java.util.Map.of(key, first).toString()), "backing Java map string");
        map.put(Character.instance('x'), changed);
        check(map.get(key) == changed && map.getSize() == 1 && map.contains(key), "overwrite by equal key");
        map.put(second, changed);
        map.put(extra, first);
        map.put(empty, null);
        check(map.get(empty) == null && map.contains(empty), "present null differs from missing");
        check(map.get(missing) == null && !map.contains(missing) && map.getSize() == 4, "missing key");
        check(other.getSize() == 0 && !other.contains(key), "independent map instances");

        var cursor = before.iterator();
        var peer = before.iterator();
        check(cursor != peer, "fresh identifiable cursors");
        descriptor(cursor, BaseIterator.class, OPTIONAL_INTEGER);
        var firstFromCursor = cursor.next();
        check(firstFromCursor != FINISHED && firstFromCursor == peer.next(), "cursor positions are independent");
        var values = collect(cursor);
        values.add(firstFromCursor);
        check(values.size() == 4 && Collections.frequency(values, changed) == 2
                && Collections.frequency(values, first) == 1 && Collections.frequency(values, null) == 1,
                "earlier view observes later insert and retains value multiplicity");
        check(collect(peer).size() == 3, "advancing a cursor leaves its sibling untouched");
        var keys = map.getKeys();
        descriptor(keys, BaseIterable.class, CHARACTER, NULL);
        var keyCursor = keys.iterator();
        descriptor(keyCursor, BaseIterator.class, CHARACTER);
        var keyValues = collect(keyCursor);
        check(keyValues.size() == 4 && keyValues.containsAll(List.of(key, second, extra, empty)), "unordered keys");
    }

    private static void reverseDescriptors() {
        var map = new NativeMap<Integer, Character>(OPTIONAL_INTEGER, CHARACTER);
        descriptor(map, NativeMap.class, OPTIONAL_INTEGER, CHARACTER);
        var key = Integer.instance(39_000);
        var one = Character.instance('a');
        var two = Character.instance('b');
        var before = map.getKeys();
        map.put(null, one);
        map.put(key, two);
        check(map.getSize() == 2 && map.contains(null) && map.get(null) == one && map.get(key) == two, "null key and boxed values");
        descriptor(before, BaseIterable.class, OPTIONAL_INTEGER, NULL);
        var keys = before.iterator();
        descriptor(keys, BaseIterator.class, OPTIONAL_INTEGER);
        var keyValues = collect(keys);
        check(keyValues.size() == 2 && keyValues.contains(null) && keyValues.stream().anyMatch(item -> item == key), "null and boxed key identity");
        var items = map.getItems();
        descriptor(items, BaseIterable.class, CHARACTER, NULL);
        var values = items.iterator();
        descriptor(values, BaseIterator.class, CHARACTER);
        var itemsRead = collect(values);
        check(itemsRead.size() == 2 && itemsRead.stream().anyMatch(item -> item == one)
                && itemsRead.stream().anyMatch(item -> item == two), "boxed item identity");
        var oracle = new HashMap<Integer, Character>();
        oracle.put(null, one);
        oracle.put(key, two);
        check(map.toString().equals(oracle.toString()), "same backing map string");
    }

    private static void deque() {
        var deque = new NativeDeque();
        var other = new NativeDeque();
        var oracle = new ArrayDeque<Object>();
        check(deque.getEmpty() && deque.popFront() == null && deque.popFront() == null, "empty polling returns null repeatedly");
        var front = Character.instance('f');
        var middle = Integer.instance(123_000);
        var end = Character.instance('e');
        deque.pushBack(middle);
        oracle.addLast(middle);
        deque.pushFront(front);
        oracle.addFirst(front);
        deque.pushBack(end);
        oracle.addLast(end);
        rejected(() -> deque.pushFront(null));
        rejected(() -> deque.pushBack(null));
        check(!deque.getEmpty() && deque.toString().equals(oracle.toString()), "mixed pushes and Java string");
        check(other.getEmpty() && other.popFront() == null, "independent deque instances");
        check(deque.popFront() == front && deque.popFront() == middle && !deque.getEmpty() && deque.popFront() == end,
                "original order, identity and contents after rejected pushes");
        check(deque.getEmpty() && deque.popFront() == null, "empty transition");
    }

    private static void rejected(Runnable push) {
        try {
            push.run();
            throw new AssertionError("Java ArrayDeque accepted a null push");
        } catch (NullPointerException expected) {
            // The selected operation preserves the backing Java exception.
        }
    }

    private static ArrayList<Object> collect(Iterator<?> cursor) {
        var values = new ArrayList<Object>();
        for (var item = cursor.next(); item != FINISHED; item = cursor.next()) values.add(item);
        exhausted(cursor);
        return values;
    }

    private static void exhausted(Iterator<?> cursor) {
        check(cursor.next() == FINISHED && cursor.next() == FINISHED, "canonical repeated Finished");
    }

    private static void descriptor(Object value, Class<?> owner, TypeDescriptor... arguments) {
        var type = ((ReifiedType) value).$getType$();
        if (type instanceof TypeDescriptor.Member member) type = member.getMember();
        check(owner.isInstance(value), "reified owner " + owner);
        if (((TypeDescriptor.Class) type).getKlass() == owner)
            check(List.of(((TypeDescriptor.Generic) type).getTypeArguments()).equals(List.of(arguments)),
                    "reified arguments for " + owner);
        else check(org.eclipse.ceylon.compiler.java.Util.isReified(value, TypeDescriptor.klass(owner, arguments)),
                "reified parent arguments for " + owner);
    }

    private static Path origin(Class<?> owner) throws Exception {
        return Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void check(boolean result, String detail) {
        if (!result) throw new AssertionError(detail);
    }
}
