import ceylon.language.Array;
import ceylon.language.Callable;
import ceylon.language.Character;
import ceylon.language.Empty;
import ceylon.language.Entry;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Map;
import ceylon.language.Null;
import ceylon.language.Sequence;
import ceylon.language.Singleton;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterable;
import ceylon.language.impl.BaseMap;
import consumer.TableCalls;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class IterableTableActuals {
    private static final TypeDescriptor CHARACTER = TypeDescriptor.klass(Character.class);
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(ceylon.language.Integer.class);
    private static final TypeDescriptor STRING = TypeDescriptor.klass(ceylon.language.String.class);
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, Null.$TypeDescriptor$);
    private static final Object FINISHED = finished_.get_();

    public static void verify() throws Exception {
        distinct();
        tabulate();
        group();
        mapped();
        appliedKeys();
        nativeCalls();
        compiledCalls();
    }

    private static void distinct() {
        var keyType = TypeDescriptor.klass(Key.class);
        var element = TypeDescriptor.union(keyType, Null.$TypeDescriptor$);
        var original = new ArrayList<Key>();
        var values = new ArrayList<Key>();
        values.add(null);
        values.add(null);
        for (int index = 0; index < 35; index++) {
            var representative = new Key(index);
            original.add(representative);
            values.add(representative);
            values.add(new Key(index));
        }
        values.add(new Key(0));
        values.add(new Key(15));
        values.add(null);
        var input = new Stream<>(element, values);
        var view = input.getDistinct();
        require(input.opens == 0 && input.pulls == 0, "distinct creation is lazy");
        require(descriptor(view).arguments().equals(List.of(element, Null.$TypeDescriptor$)), "distinct carries Element and Absent");
        var first = view.iterator();
        require(input.opens == 1 && input.pulls == 0, "cursor opens before first pull");
        require(first.next() == null && first.next() == original.getFirst() && input.pulls == 3, "null and duplicate pull timing");
        for (var key : original.subList(1, original.size()))
            require(first.next() == key, "distinct returns the first representative through resize");
        require(first.next() == FINISHED, "resize retains previous members and null");
        var extra = new Key(35);
        values.add(extra);
        var repeated = values(view);
        require(repeated.size() == 37 && repeated.getFirst() == null && repeated.getLast() == extra && input.opens == 2,
                "each cursor preserves independent mutable source traversal");
    }

    private static void tabulate() {
        var one = ceylon.language.Integer.instance(1);
        var two = ceylon.language.Integer.instance(2);
        var input = new Stream<>(OPTIONAL, Arrays.asList(null, one, one, one, two, two, null));
        var calls = new ArrayList<java.lang.Long>();
        var table = input.tabulate(OPTIONAL, new AbstractCallable<ceylon.language.Integer>(OPTIONAL, one(OPTIONAL), "collecting", (short)-1) {
            @Override public ceylon.language.Integer $call$(Object key) {
                var value = ((ceylon.language.Integer) key).longValue();
                calls.add(value);
                return value == 1 && calls.stream().filter(c -> c == 1L).count() == 2 ? two : null;
            }
        });
        require(input.coalesced == 1 && input.opens == 1, "tabulate dispatches through the actual coalesced receiver");
        require(calls.equals(List.of(1L, 1L, 2L, 2L)), "tabulate retries null and retains non-null result");
        require(descriptor(table).arguments().equals(List.of(INTEGER, INTEGER, OPTIONAL))
                && table.$mapKey$().equals(INTEGER) && table.$correspondenceItem$().equals(OPTIONAL), "tabulate reified nonnull key and optional item");
        require(table.get(one) == two && table.defines(two) && table.get(two) == null && table.getSize() == 2, "present-null table");
        var sentinel = new Object();
        require(table.getOrDefault(TypeDescriptor.klass(Object.class), two, sentinel) == null
                && table.getOrDefault(TypeDescriptor.klass(Object.class), ceylon.language.Integer.instance(3), sentinel) == sentinel,
                "tabulate mapped absence and real present null");
        var failure = new IllegalStateException("collecting failure");
        var throwing = new Stream<>(OPTIONAL, Arrays.asList(null, one, two));
        try {
            throwing.tabulate(OPTIONAL, new AbstractCallable<ceylon.language.Integer>(OPTIONAL, one(OPTIONAL), "raise", (short)-1) {
                @Override public ceylon.language.Integer $call$(Object key) { throw failure; }
            });
            throw new java.lang.AssertionError("tabulate did not propagate collecting failure");
        } catch (IllegalStateException actual) {
            require(actual == failure && throwing.pulls == 2, "tabulate propagates first collecting failure at the first present key");
        }
    }

    private static void group() {
        var first = ceylon.language.Integer.instance(4);
        var last = ceylon.language.Integer.instance(9);
        var discarded = ceylon.language.Integer.instance(7);
        var kept = ceylon.language.String.instance("kept");
        var input = new Stream<>(OPTIONAL, Arrays.asList(first, discarded, null, last));
        var trace = new ArrayList<Object>();
        var grouping = new AbstractCallable<ceylon.language.String>(TypeDescriptor.union(STRING, Null.$TypeDescriptor$),
                one(OPTIONAL), "grouping", (short)-1) {
            @Override public ceylon.language.String $call$(Object element) {
                trace.add(element);
                return discarded.equals(element) ? null : kept;
            }
        };
        var groups = input.group(STRING, grouping);
        require(input.summaries == 1 && trace.equals(Arrays.asList(first, discarded, null, last)), "eager virtual summarize including null");
        require(descriptor(groups).arguments().equals(List.of(STRING, TypeDescriptor.klass(Sequence.class, OPTIONAL))),
                "group reifies the checked nonempty sequence");
        require(!groups.defines(ceylon.language.String.instance("discarded")) && groups.getSize() == 1, "group discards null keys");
        var group = groups.get(kept);
        var later = groups.get(kept);
        require(group != later && group.getSize() == 3 && group instanceof ceylon.language.ArraySequence<?> concrete && values(concrete).equals(Arrays.asList(first, null, last)),
                "group preserves encounter order and builds its sequence on each mapped access");
        require(groups.iterator().next() instanceof Entry<?,?>, "group iterates real Entry values");
    }

    private static void mapped() {
        var key = new Singleton<>(CHARACTER, Character.instance('z'));
        var other = new Singleton<>(CHARACTER, Character.instance('q'));
        var wrong = new Singleton<>(INTEGER, ceylon.language.Integer.instance(31));
        var outer = new TracedMap<>(TypeDescriptor.klass(Singleton.class, CHARACTER), key);
        var trace = new ArrayList<Object>();
        var transform = new AbstractCallable<ceylon.language.String>(TypeDescriptor.union(STRING, Null.$TypeDescriptor$),
                two(outer.$mapKey$(), OPTIONAL), "mapping", (short)-1) {
            @Override public ceylon.language.String $call$(Object k, Object value) {
                trace.add(k);
                trace.add(value);
                return null;
            }
        };
        var view = outer.mapItems(TypeDescriptor.union(STRING, Null.$TypeDescriptor$), transform);
        var sentinel = new Object();
        require(trace.isEmpty() && outer.lookups == 0, "mapped view construction is lazy");
        require(view.get(wrong) == null && view.getOrDefault(TypeDescriptor.klass(Object.class), wrong, sentinel) == sentinel
                && outer.lookups == 0, "same-erasure wrong application bypasses the original lookup");
        require(view.get(other) == null && outer.lookups == 1 && trace.isEmpty(), "absent accepted key bypasses mapper");
        require(view.get(key) == null && view.getOrDefault(TypeDescriptor.klass(Object.class), key, sentinel) == null
                && trace.equals(Arrays.asList(key, null, key, null)), "present null mapped on each access including default");
        require(view.defines(wrong) && outer.defines == 1 && view.getSize() == 1 && view.getKeys() == outer.getKeys(),
                "defines and keys and size use the actual outer refinements");
        var cursor = view.iterator();
        require(trace.size() == 4, "mapped iterator creation leaves the mapper lazy");
        require(cursor.next() instanceof Entry<?,?> entry && entry.getKey() == key && entry.getItem() == null
                && cursor.next() == FINISHED && trace.size() == 6, "original iterator maps real key to a real reified Entry");
        var copy = view.$clone();
        require(outer.clones == 1 && trace.size() == 6, "mapped clone is lazy and uses actual outer clone");
        outer.item = ceylon.language.Integer.instance(71);
        copy.get(key);
        require(trace.getLast() == null, "outer clone snapshots actual map before mapping");
    }

    private static void appliedKeys() {
        var integer = ceylon.language.Integer.instance(7);
        var character = Character.instance('q');
        var text = ceylon.language.String.instance("value");
        var single = new Singleton<>(INTEGER, integer);
        var wrongSingle = new Singleton<>(CHARACTER, character);
        var entry = new Entry<>(INTEGER, STRING, integer, text);
        var wrongEntry = new Entry<>(CHARACTER, STRING, character, text);
        appliedKey(TypeDescriptor.klass(Singleton.class, INTEGER), single, wrongSingle);
        appliedKey(TypeDescriptor.klass(Singleton.class, OPTIONAL), single, wrongSingle);
        appliedKey(TypeDescriptor.klass(Entry.class, INTEGER, STRING), entry, wrongEntry);
        appliedKey(TypeDescriptor.klass(Entry.class, INTEGER, TypeDescriptor.union(STRING, Null.$TypeDescriptor$)),
                entry, wrongEntry);
        var bottom = ceylon.language.meta.typeLiteral_.typeLiteral(TypeDescriptor.NothingType);
        var bottomType = TypeDescriptor.klass(ceylon.language.meta.model.Type.class, TypeDescriptor.NothingType);
        var anythingType = TypeDescriptor.klass(ceylon.language.meta.model.Type.class,
                TypeDescriptor.klass(ceylon.language.Anything.class));
        var characterType = ceylon.language.meta.typeLiteral_.typeLiteral(CHARACTER);
        appliedKey(bottomType, bottom, characterType);
        appliedKey(anythingType, bottom, new Object());
        appliedKey(anythingType, characterType, new Object());
        var iteratorTarget = TypeDescriptor.klass(Iterator.class, TypeDescriptor.NothingType);
        var iteratorType = ceylon.language.meta.typeLiteral_.typeLiteral(iteratorTarget);
        appliedKey(TypeDescriptor.klass(ceylon.language.meta.model.Type.class, iteratorTarget), iteratorType, characterType);
        appliedKey(TypeDescriptor.klass(Entry.class, INTEGER, anythingType),
                new Entry<>(INTEGER, bottomType, integer, bottom),
                new Entry<>(CHARACTER, bottomType, character, bottom));
        appliedKey(TypeDescriptor.klass(Entry.class, INTEGER, Null.$TypeDescriptor$),
                new Entry<>(INTEGER, Null.$TypeDescriptor$, integer, null), entry);
        try {
            TypeDescriptor.klass(Entry.class);
            throw new java.lang.AssertionError("a raw Entry descriptor was accepted");
        } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains("expects 2 descriptor arguments"), "erased Entry fails existing descriptor validation");
        }
    }

    private static <Key> void appliedKey(TypeDescriptor keyType, Key key, Object wrong) {
        var outer = new TracedMap<>(keyType, key);
        var mapped = outer.mapItems(INTEGER, new AbstractCallable<ceylon.language.Integer>(INTEGER, two(keyType, OPTIONAL),
                "applied mapping", (short)-1) {
            @Override public ceylon.language.Integer $call$(Object actual, Object item) {
                require(actual == key && item == null, "applied key keeps the exact callback operands");
                return ceylon.language.Integer.instance(42);
            }
        });
        var fallback = ceylon.language.Integer.instance(-1);
        require(mapped.get(wrong) == null && mapped.getOrDefault(INTEGER, wrong, fallback) == fallback && outer.lookups == 0,
                "same-erasure wrong applied key never reaches lookup or mapping");
        require(mapped.get(key).longValue() == 42 && outer.lookups == 1
                && mapped.getOrDefault(INTEGER, key, fallback).equals(ceylon.language.Integer.instance(42)) && outer.lookups == 2,
                "exact or covariant applied key preserves original lookup and default dispatch");
    }

    private static void nativeCalls() {
        var collector = new AbstractCallable<ceylon.language.Integer>(INTEGER, one(CHARACTER), "characterCode", (short)-1) {
            @Override public ceylon.language.Integer $call$(Object c) { return ceylon.language.Integer.instance(((Character) c).intValue()); }
        };
        var grouping = new AbstractCallable<ceylon.language.String>(STRING, one(CHARACTER), "characterGroup", (short)-1) {
            @Override public ceylon.language.String $call$(Object c) { return ceylon.language.String.instance("all"); }
        };
        var text = "a🙂a";
        var boxed = ceylon.language.String.instance(text);
        var array = new Array<Character>(CHARACTER, 2, Character.instance('a'));
        var tuple = new Tuple<Character,Character,Empty>(CHARACTER, CHARACTER, Empty.$TypeDescriptor$,
                Character.instance('a'), empty_.get_());
        var mixed = Tuple.pair(CHARACTER, INTEGER, Character.instance('a'), ceylon.language.Integer.instance(37));
        var mixedGroup = new AbstractCallable<ceylon.language.String>(STRING,
                one(TypeDescriptor.union(CHARACTER, INTEGER)), "mixedGroup", (short)-1) {
            @Override public ceylon.language.String $call$(Object c) { return ceylon.language.String.instance("mixed"); }
        };
        var mixedSequence = mixed.group(STRING, mixedGroup).get(ceylon.language.String.instance("mixed"));
        require(mixedSequence instanceof ceylon.language.ArraySequence<?> actual
                && values(actual).equals(List.of(Character.instance('a'), ceylon.language.Integer.instance(37))),
                "heterogeneous native Tuple groups through actual reference storage");
        var key = Character.instance('a');
        var all = ceylon.language.String.instance("all");
        require(values(boxed.getDistinct()).equals(values(ceylon.language.String.getDistinct(text)))
                && values(array.getDistinct()).size() == 1 && values(tuple.getDistinct()).size() == 1, "native distinct forwards");
        for (var result : List.of(boxed.tabulate(INTEGER, collector), ceylon.language.String.tabulate(INTEGER, text, collector),
                array.tabulate(INTEGER, collector), tuple.tabulate(INTEGER, collector)))
            require(result.get(key).longValue() == 'a', "native tabulate forwards");
        for (var result : List.of(boxed.group(STRING, grouping), array.group(STRING, grouping), tuple.group(STRING, grouping)))
            require(result.get(all).getSize() > 0, "native group forwards");
        require((Object) ceylon.language.String.group(text, STRING, grouping) instanceof Map<?,?> grouped
                && ((Sequence<?>) grouped.get(all)).getSize() == 3, "native static String group uses its original Iterable result slot");
    }


    private static void compiledCalls() throws Exception {
        var calls = new TableCalls();
        var four = ceylon.language.Integer.instance(4);
        var source = new Array<ceylon.language.Integer>(OPTIONAL, 3, null);
        source.set(0, four);
        source.set(2, four);
        require(values(calls.distinct(source)).equals(Arrays.asList(four, null)), "separate Array distinct retains nullable elements");
        var table = calls.table(source);
        require(table.get(four).equals(four) && table.getSize() == 1, "separate Array tabulate");
        require(calls.mapped(table).get(four).toString().equals("present"), "separate Map mapping");
        var groups = calls.groups("aab");
        require(calls.characters(groups) == 2 && calls.traverse(groups.get(ceylon.language.String.instance("a"))) == 194,
                "separate grouped sequence lookup and traversal");
        require(calls.characters(calls.groups("bb")) == -1, "separate missing group follows its null arm");
        var pair = Tuple.pair(INTEGER, CHARACTER, four, Character.instance('q'));
        require(values(calls.distinctPair(pair)).equals(List.of(four, Character.instance('q'))),
                "separate stored heterogeneous tuple distinct keeps both scalar carriers");
        long groupScore = calls.nullableScore(source);
        require(groupScore == 45, "separate nullable grouped first, index and traversal defaults: " + groupScore);
        require(calls.storedScore(source) == 14, "separate nullable grouped first and index survive immutable aliases");

        var closedAnything = TypeDescriptor.klass(ceylon.language.meta.model.Type.class, TypeDescriptor.klass(ceylon.language.Anything.class));
        var bottom = ceylon.language.meta.typeLiteral_.<java.lang.Void>typeLiteral(TypeDescriptor.NothingType);
        var typedMap = new TracedMap<ceylon.language.meta.model.Type<?>>(closedAnything, INTEGER, bottom);
        typedMap.item = ceylon.language.Integer.instance(0);
        var mappedTypes = typedMap.mapItems(INTEGER, new AbstractCallable<ceylon.language.Integer>(INTEGER,
                two(closedAnything, INTEGER), "mapped Type key", (short)-1) {
            @Override public ceylon.language.Integer $call$(Object key, Object item) {
                require(key == bottom && item.equals(ceylon.language.Integer.instance(0)), "actual canonical Type key reaches mapping");
                return ceylon.language.Integer.instance(42);
            }
        });
        require(calls.typeScore(typedMap, bottom) == 0 && calls.typeScore(mappedTypes, bottom) == 42,
                "separate direct Type key retains the original mapped lookup");
        var fake = java.lang.reflect.Proxy.newProxyInstance(IterableTableActuals.class.getClassLoader(),
                new java.lang.Class<?>[]{ceylon.language.meta.model.Type.class, ReifiedType.class},
                (value, operation, arguments) -> { throw new java.lang.AssertionError("unchecked Type implementation invoked"); });
        require(mappedTypes.get(fake) == null && typedMap.lookups == 1, "an erasure-compatible Type implementation cannot reach mapping");

        var holder = java.lang.Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        var typeRead = Arrays.stream(holder.getDeclaredMethods()).filter(method -> method.getReturnType() == long.class
                && Arrays.equals(method.getParameterTypes(), new java.lang.Class<?>[]{Map.class, ceylon.language.meta.model.Type.class}))
                .findFirst().orElseThrow();
        typeRead.setAccessible(true);
        require(typeRead.invoke(null, mappedTypes, bottom).equals(42L), "ordinary direct Type key uses the mapped lookup");
        var ordinary = Arrays.stream(holder.getDeclaredMethods()).filter(method -> method.getReturnType() == long.class
                && Arrays.equals(method.getParameterTypes(), new java.lang.Class<?>[]{java.lang.String.class, Array.class, long.class}))
                .findFirst().orElseThrow();
        ordinary.setAccessible(true);
        require(ordinary.invoke(null, "a🙂ab", source, 4L).equals(128879L),
                "ordinary Unicode distinct, native Array tabulate, grouped sequence and Map mapping");
        var mixed = Arrays.stream(holder.getDeclaredMethods()).filter(method -> method.getReturnType() == long.class
                && Arrays.equals(method.getParameterTypes(), new java.lang.Class<?>[]{long.class, int.class, long.class}))
                .findFirst().orElseThrow();
        mixed.setAccessible(true);
        require(mixed.invoke(null, 4L, (int) 'q', 3L).equals(120L), "ordinary stored heterogeneous tuple distinct");
    }

    private record Key(int value) {
        @Override public int hashCode() { return -3; }
    }

    private static final class Stream<T> extends BaseIterable<T,Null> {
        private final List<T> values;
        int opens, pulls, coalesced, summaries;
        Stream(TypeDescriptor element, List<T> values) { super(element, Null.$TypeDescriptor$); this.values = values; }
        @Override public Iterator<T> iterator() {
            opens++;
            return new Iterator<>() {
                private int index;
                @Override public Object next() {
                    if (index >= values.size()) return FINISHED;
                    pulls++;
                    return values.get(index++);
                }
            };
        }
        @Override public Iterable<? extends T,?> getCoalesced() { coalesced++; return super.getCoalesced(); }
        @Override public <Group,Result> Map<Group,Result> summarize(TypeDescriptor element, TypeDescriptor group, TypeDescriptor result,
                Callable<? extends Group> grouping, Callable<? extends Result> accumulating) {
            summaries++;
            return Iterable.$summarize$body$(this, element, group, result, grouping, accumulating);
        }
    }

    private static final class TracedMap<Key> extends BaseMap<Key,ceylon.language.Integer> {
        private final TypeDescriptor key;
        private final TypeDescriptor value;
        private final Key only;
        private final ceylon.language.Set<Key> keys;
        int lookups, defines, clones;
        ceylon.language.Integer item;

        TracedMap(TypeDescriptor key, Key only) {
            this(key, OPTIONAL, only);
        }

        TracedMap(TypeDescriptor key, TypeDescriptor value, Key only) {
            super(key, value);
            this.key = key;
            this.value = value;
            this.only = only;
            this.keys = super.getKeys();
        }

        @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Map.class, key, value); }
        @Override public ceylon.language.Integer get(Object candidate) { return only.equals(candidate) ? item : null; }
        @Override public boolean defines(Object anyKey) { defines++; return true; }
        @Override public <Default> Object getOrDefault(TypeDescriptor type, Object candidate, Default fallback) {
            lookups++;
            return only.equals(candidate) ? item : fallback;
        }
        @Override public long getSize() { return 1L; }
        @Override public ceylon.language.Set<Key> getKeys() { return keys; }
        @Override public Iterator<Entry<Key,ceylon.language.Integer>> iterator() {
            return new Iterator<>() {
                private boolean fresh = true;
                @Override public Object next() {
                    if (!fresh) return FINISHED;
                    fresh = false;
                    return new Entry<>(key, value, only, item);
                }
            };
        }
        @Override public Map<Key,ceylon.language.Integer> $clone() {
            clones++;
            var copy = new TracedMap<>(key, value, only);
            copy.item = item;
            return copy;
        }
    }

    private static List<Object> values(Iterable<?,?> stream) {
        var result = new ArrayList<Object>();
        var cursor = stream.iterator();
        for (Object value; (value = cursor.next()) != FINISHED;) result.add(value);
        return result;
    }

    private static TypeDescriptor one(TypeDescriptor value) {
        return TypeDescriptor.klass(Tuple.class, value, value, Empty.$TypeDescriptor$);
    }

    private static TypeDescriptor two(TypeDescriptor first, TypeDescriptor second) {
        return TypeDescriptor.klass(Tuple.class, TypeDescriptor.union(first, second), first, one(second));
    }

    private static TypeDescriptor descriptor(Object value) { return ((ReifiedType) value).$getType$(); }

    private static void require(boolean condition, java.lang.String message) {
        if (!condition) throw new java.lang.AssertionError(message);
    }
}
