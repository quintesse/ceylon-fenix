import ceylon.language.Character;
import ceylon.language.Collection;
import ceylon.language.Entry;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.String;
import ceylon.language.finished_;
import org.eclipse.ceylon.compiler.java.language.InternalMap;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import consumer.Lookup;
import producer.MapIdentity;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

public final class InternalMapActuals {
    private static final TypeDescriptor KEY = TypeDescriptor.klass(String.class);
    private static final TypeDescriptor ITEM = Integer.$TypeDescriptor$;
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(ITEM, TypeDescriptor.klass(Null.class));
    private static final TypeDescriptor ENTRY = TypeDescriptor.klass(Entry.class, KEY, OPTIONAL);
    private static final Object FINISHED = finished_.get_();

    public static void verify(Path artifact) throws Exception {
        var loader = InternalMap.class.getClassLoader();
        for (var type : List.of(InternalMap.class, ceylon.language.impl.BaseMap.class, ceylon.language.Map.class,
                ceylon.language.Correspondence.class, Collection.class, Entry.class, Integer.class)) {
            var origin = Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI());
            check(type.getClassLoader() == loader && origin.toRealPath().equals(artifact.toRealPath()), "registered Map owner");
        }
        var appLoader = InternalMapActuals.class.getClassLoader();
        check(appLoader.getParent() == loader && Lookup.class.getClassLoader() == appLoader
                && MapIdentity.class.getClassLoader() == appLoader, "independently compiled Ceylon callers");

        var present = String.instance("present");
        var storedNull = String.instance("nil");
        var absent = String.instance("absent");
        var wrongType = Character.instance('x');
        var payload = Integer.instance(17);
        var fallback = Integer.instance(83);
        var backing = new TraceMap();
        var table = new InternalMap<>(KEY, OPTIONAL, backing);
        var calls = new Lookup();
        check(new MapIdentity().retained(table) == table, "checked producer retains real Map");
        check(calls.empty(new LocalCollection<Integer>()), "checked Collection empty default");
        check(table.getEmpty() && backing.consume().equals(List.of("empty")), "native empty override");
        backing.put(present, payload);
        backing.put(storedNull, null);
        check(calls.at(table, present) == payload && calls.direct(table, storedNull) == null
                && calls.at(table, absent) == null, "bracket and direct lookup");
        var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        var ordinary = ordinary(program, long.class, ceylon.language.Map.class, Object.class);
        check(ordinary.invoke(null, table, present).equals(17L)
                && ordinary.invoke(null, table, storedNull).equals(-1L)
                && ordinary.invoke(null, table, absent).equals(-1L), "ordinary boxed-to-nullable lookup");
        check(backing.consume().equals(List.of("get:present", "get:nil", "get:absent",
                "get:present", "get:nil", "get:absent")), "ordinary and separate lookups happen once");
        var firstString = ordinary(program, java.lang.String.class, Collection.class);
        var firstValues = new LocalCollection<>(String.instance("first"), String.instance("unread"));
        var noStrings = new LocalCollection<String>();
        check(firstString.invoke(null, firstValues).equals("first")
                && firstString.invoke(null, noStrings).equals("empty")
                && calls.firstString(firstValues).equals("first") && calls.firstString(noStrings).equals("empty")
                && firstValues.pulls == 2 && noStrings.pulls == 2, "native String traversal and exact pulls");
        var characterDefault = ordinary(program, long.class, ceylon.language.Map.class, Object.class, int.class);
        var stringDefault = ordinary(program, java.lang.String.class, ceylon.language.Map.class, Object.class, java.lang.String.class);
        check(characterDefault.invoke(null, table, present, (int) 'x').equals(17L)
                && characterDefault.invoke(null, table, storedNull, (int) 'x').equals(-1L)
                && characterDefault.invoke(null, table, absent, (int) 'x').equals((long) 'x')
                && stringDefault.invoke(null, table, present, "fallback").equals("17")
                && stringDefault.invoke(null, table, storedNull, "fallback").equals("present null")
                && stringDefault.invoke(null, table, absent, "fallback").equals("fallback"),
                "ordinary Item|Default narrows actual Integer, Character, String, and Null");
        check(calls.mixedDefault(table, present, 'x') == 17
                && calls.mixedDefault(table, storedNull, 'x') == -1
                && calls.mixedDefault(table, absent, 'x') == 'x', "separate source-library union narrowing");
        var defaultEvents = List.of("defines:present", "get:present", "defines:nil", "get:nil", "defines:absent");
        check(backing.consume().equals(java.util.stream.Stream.of(defaultEvents, defaultEvents, defaultEvents)
                .flatMap(List::stream).toList()), "each checked union read performs one native lookup");
        var characterOrString = ordinary(program, java.lang.String.class, ceylon.language.Map.class, int.class, Object.class);
        var strings = new LinkedHashMap<String,String>();
        strings.put(present, String.instance("native item"));
        strings.put(storedNull, null);
        var stringTable = new InternalMap<>(KEY, TypeDescriptor.union(KEY, TypeDescriptor.klass(Null.class)), strings);
        check(characterOrString.invoke(null, stringTable, (int) 'x', present).equals("native item")
                && characterOrString.invoke(null, stringTable, (int) 'x', storedNull).equals("present null")
                && characterOrString.invoke(null, stringTable, (int) 'x', absent).equals("x"),
                "normalization follows the checked case, including a String item");
        check(calls.defined(table, storedNull) && !calls.defined(table, absent) && !calls.defined(table, wrongType),
                "virtual defines and Object key");
        backing.consume();
        check(calls.fallback(table, present, 83).longValue() == 17
                && calls.retainedFallback(table, storedNull, fallback) == null
                && calls.retainedFallback(table, absent, fallback) == fallback
                && calls.retainedFallback(table, wrongType, fallback) == fallback,
                "checked default preserves present null and exact fallback");
        check(backing.consume().equals(List.of("defines:present", "get:present", "defines:nil", "get:nil",
                "defines:absent", "defines:x")), "defines before get and absent short circuit");
        var dishonest = new InternalMap<>(KEY, ITEM, backing);
        try {
            calls.strictFallback(dishonest, storedNull, 83);
            throw new AssertionError("getOrDefault returned null for nonnullable Item");
        } catch (ceylon.language.AssertionError expected) {
            check(expected.getMessage().contains("violated is Item null"), "original reified assertion");
        }
        backing.consume();

        var match = new Entry<>(KEY, OPTIONAL, String.instance("present"), Integer.instance(17));
        var mismatch = new Entry<>(KEY, OPTIONAL, present, fallback);
        var nil = new Entry<>(KEY, OPTIONAL, storedNull, null);
        var missing = new Entry<>(KEY, OPTIONAL, absent, null);
        check(calls.includes(table, match) && !calls.includes(table, mismatch)
                && calls.includes(table, nil) && !calls.includes(table, missing)
                && !calls.includes(table, absent), "checked entry membership");
        check(backing.consume().equals(List.of("defines:present", "get:present", "defines:present", "get:present",
                "defines:nil", "get:nil", "defines:absent")), "membership same order and absence");
        check(table.containsEvery(keys(false,match,nil)) && table.containsAny(keys(true, match)),
                "shared Category companion dispatches to Map.contains");
        backing.consume();

        check(calls.every(table, keys(false, present, storedNull)) && !calls.every(table, keys(true, absent))
                && calls.any(table, keys(true, present)) && !calls.any(table, keys(false))
                && calls.every(table, keys(false)), "checked Correspondence short-circuit and empty");
        check(backing.consume().equals(List.of("defines:present", "defines:nil", "defines:absent", "defines:present")),
                "virtual defines traversal");
        var streams = calls.lookups(table, keys(false, present, storedNull, absent));
        check(backing.consume().isEmpty(), "lookup comprehension is lazy");
        check(((ReifiedType) streams).$getType$().arguments().equals(List.of(OPTIONAL, TypeDescriptor.klass(Null.class))),
                "lookup descriptors");
        for (int i = 0; i < 2; i++) {
            var cursor = streams.iterator();
            check(backing.consume().isEmpty() && cursor.next() == payload && cursor.next() == null
                    && cursor.next() == null && cursor.next() == FINISHED, "lazy lookup order, repetition and nulls");
            check(backing.consume().equals(List.of("get:present", "get:nil", "get:absent")), "one get per key");
        }
        check(calls.lookups(table, keys(false)).iterator().next() == FINISHED && backing.consume().isEmpty(), "empty lookups");
        var throwing = calls.lookups(table, keys(true, present));
        var throwingCursor = throwing.iterator();
        check(backing.consume().isEmpty() && throwingCursor.next() == payload, "getAll defers the tail");
        try {
            throwingCursor.next();
            throw new AssertionError("getAll suppressed the original tail failure");
        } catch (AssertionError expected) {
            check(expected.getMessage().equals("tail must remain unread")
                    && backing.consume().equals(List.of("get:present")), "getAll preserves the tail failure");
        }
        var nonempty = calls.nonemptyLookups(table, () -> keys(false, storedNull).iterator());
        check(((ReifiedType) nonempty).$getType$().arguments().getLast() == TypeDescriptor.nothing()
                && nonempty.iterator().next() == null && backing.consume().equals(List.of("get:nil")),
                "checked Nothing absence and one null element");

        var values = new LocalCollection<>(null, payload);
        check(!calls.empty(values) && calls.has(values, Integer.instance(17))
                && !calls.has(values, Integer.instance(18)) && values.pulls == 5, "separate checked Collection defaults");
        check(calls.size(table) == 2 && !table.getEmpty() && backing.consume().equals(List.of("size", "empty")), "live size and empty");
        var left = table.iterator();
        var right = table.iterator();
        var first = (Entry<?,?>) left.next();
        var repeated = (Entry<?,?>) right.next();
        var second = (Entry<?,?>) left.next();
        check(left != right && first != repeated && first.getKey() == present && first.getItem() == payload
                && second.getKey() == storedNull && second.getItem() == null && left.next() == FINISHED
                && left.next() == FINISHED && calls.first(table).equals("present") && calls.firstEntry(table).getItem() == payload,
                "native Entry iteration and separate typed Ceylon loop");
        check(first.$getType$().equals(ENTRY) && ((ReifiedType) left).$getType$().arguments().equals(List.of(ENTRY)),
                "nested Entry descriptor");
        var more = String.instance("new");
        backing.put(more, Integer.instance(31));
        var copy = calls.copied(table);
        var collectionCopy = calls.copiedEntries(table);
        check(collectionCopy != table && collectionCopy != copy && collectionCopy instanceof InternalMap<?,?> copied
                && copied.get(present) == payload && copied.$getType$().equals(table.$getType$()),
                "Collection clone interface bridge");
        backing.remove(storedNull);
        backing.put(present,Integer.instance(99));
        check(copy != table && copy instanceof InternalMap<?,?> && copy.$getType$().equals(table.$getType$())
                && copy.get(present) == payload && copy.defines(storedNull) && copy.get(storedNull) == null
                && copy.get(more).longValue() == 31 && table.get(present).longValue() == 99
                && !table.defines(storedNull), "checked clone reaches the original independent HashMap copy");
    }

    private static Iterable<Object, Null> keys(boolean failAfterValues, Object... values) {
        return () -> new Iterator<>() {
            private int index;

            public Object next() {
                if (index < values.length) return values[index++];
                if (failAfterValues) throw new AssertionError("tail must remain unread");
                return FINISHED;
            }
        };
    }

    private static final class TraceMap extends LinkedHashMap<String,Integer> {
        private final ArrayList<java.lang.String> events = new ArrayList<>();

        @Override public boolean containsKey(Object key) {
            events.add("defines:" + key);
            return super.containsKey(key);
        }

        @Override public Integer get(Object key) {
            events.add("get:" + key);
            return super.get(key);
        }

        @Override public int size() {
            events.add("size");
            return super.size();
        }

        @Override public boolean isEmpty() {
            events.add("empty");
            return super.isEmpty();
        }

        List<java.lang.String> consume() {
            var result = List.copyOf(events);
            events.clear();
            return result;
        }
    }

    private static final class LocalCollection<Element> implements Collection<Element> {
        private final Element[] values;
        private int pulls;

        @SafeVarargs
        LocalCollection(Element... values) { this.values = values; }

        public long getSize() { return values.length; }
        public Collection<Element> $clone() { return new LocalCollection<>(values.clone()); }
        public Iterator<Element> iterator() {
            return new Iterator<>() {
                private int index;
                public Object next() {
                    pulls++;
                    return index == values.length ? FINISHED : values[index++];
                }
            };
        }
    }

    private static java.lang.reflect.Method ordinary(java.lang.Class<?> program, java.lang.Class<?> result, java.lang.Class<?>... parameters) {
        var method = java.util.Arrays.stream(program.getDeclaredMethods())
                .filter(candidate -> candidate.getReturnType() == result
                        && java.util.Arrays.equals(candidate.getParameterTypes(), parameters))
                .findFirst().orElseThrow();
        method.setAccessible(true);
        return method;
    }

    private static void check(boolean condition, java.lang.String label) {
        if (!condition) throw new AssertionError(label);
    }
}
