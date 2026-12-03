import ceylon.language.Array;
import ceylon.language.Boolean;
import ceylon.language.Callable;
import ceylon.language.Character;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Tuple;
import ceylon.language.finished_;
import consumer.NestedCalls;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class NestedIterableActuals {
    private static final TypeDescriptor INTEGER = Integer.$TypeDescriptor$;
    private static final TypeDescriptor CHARACTER = Character.$TypeDescriptor$;
    private static final TypeDescriptor NULL = Null.$TypeDescriptor$;
    private static final TypeDescriptor NOTHING = TypeDescriptor.NothingType;
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, NULL);
    private static final Object FINISHED = finished_.get_();

    public static void verify() throws Exception {
        var calls = new NestedCalls();
        verifyNative(calls);
        verifyNested(calls);
        verifyChain(calls);
        verifyCycleAndContains(calls);
    }

    private static void verifyNative(NestedCalls calls) throws Exception {
        var array = new Array<Integer>(OPTIONAL, 3, null);
        array.set(0, Integer.instance(13));
        array.set(2, Integer.instance(29));
        require(read(calls.chainArray(array), 5).equals(List.of("13", "null", "29", "a", "b")), "native Array chain");
        require(read(calls.productArray(array), 6).equals(List.of("13/a", "13/b", "null/a", "null/b", "29/a", "29/b")), "native Array product");
        require(read(calls.flattenArray(array), 6).equals(List.of("13", "21", "11", "21", "29", "21")), "native Array flatMap");
        require(read(calls.flattenNamed(array), 3).equals(List.of("13", "7", "29")), "named collecting alias");
        require(read(calls.flattenConditional(array), 3).equals(List.of("13", "5", "29")), "both conditional collecting arms");
        require(read(calls.flattenEmptyArm(array), 3).equals(List.of("13", "29")), "checked implicit empty enumeration in a block");
        require(read(calls.flattenForwarded(array), 3).equals(List.of("13", "29")), "stored conditional through a named forwarder");
        require(read(calls.flattenLocal(array), 3).equals(List.of("13", "29")), "local named collecting alias");
        require(read(calls.cycleArray(array), 4).equals(List.of("13", "null", "29", "13")), "native Array cycled");
        require(calls.emptyExpand() && calls.emptyProduct(array), "canonical Empty in checked nested calls");
        require(array.contains(Integer.instance(29)) && !array.contains(Integer.instance(99)), "original native Array membership");

        var source = "🚀ab";
        require(read(calls.chainText(source), 4).equals(List.of("🚀", "a", "b", "c")), "native String chain");
        require(read(calls.productText(source), 3).equals(List.of("🚀/2", "a/2", "b/2")), "native String product");
        require(read(calls.flattenText(source), 3).equals(List.of("128640", "97", "98")), "native String flatMap");
        require(read(calls.cycleText(source), 4).equals(List.of("🚀", "a", "b", "🚀")), "native String cycled");

        var tuple = new Tuple<>(INTEGER, INTEGER, ceylon.language.Empty.$TypeDescriptor$, Integer.instance(7), ceylon.language.empty_.get_());
        require(read(calls.chainTuple(tuple), 2).equals(List.of("7", "8")), "native Tuple chain");
        require(read(calls.productTuple(tuple), 2).equals(List.of("7/a", "7/b")), "native Tuple product");
        require(read(calls.flattenTuple(tuple), 1).equals(List.of("9")), "native Tuple flatMap");
        require(read(calls.cycleTuple(tuple), 3).equals(List.of("7", "7", "7")), "native Tuple cycled");

        var holder = java.lang.Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        var method = java.util.Arrays.stream(holder.getDeclaredMethods())
                .filter(candidate -> candidate.getReturnType() == long.class && java.util.Arrays.equals(candidate.getParameterTypes(),
                        new java.lang.Class<?>[] { Array.class, java.lang.String.class })).findFirst().orElseThrow();
        method.setAccessible(true);
        require(method.invoke(null, array, source).equals(516066L), "ordinary calls through all twelve native operations");
    }

    private static void verifyNested(NestedCalls calls) {
        var trace = new ArrayList<java.lang.String>();
        var empty = new Trace<Integer,Null>("empty", trace);
        var inner = new Trace<Integer,Null>("inner", trace, Integer.instance(3), null);
        var alternate = new Trace<Integer,Null>("other", trace, Integer.instance(7));
        var outer = new Trace<Iterable<Integer,Null>,Null>("outer", trace, empty, inner, empty, alternate);
        var expanded = calls.exactExpand(outer);
        require(trace.isEmpty() && descriptor(expanded).arguments().equals(List.of(INTEGER, NULL)), "expand lazy construction and exact logical parameters");
        var cursor = expanded.iterator();
        require(trace.equals(List.of("open outer")), "expand opens only the outer cursor");
        require(cursor.next().equals(Integer.instance(3)) && cursor.next() == null, "leading empties and null inner value");
        require(cursor.next().equals(Integer.instance(7)) && cursor.next() == FINISHED && cursor.next() == FINISHED, "intervening empty and stable completion");
        require(trace.equals(List.of("open outer", "outer 0", "open empty", "empty finished", "outer 1", "open inner", "inner 0",
                "inner 1", "inner finished", "outer 2", "open empty", "empty finished", "outer 3", "open other", "other 0",
                "other finished", "outer finished")), "expand pull and acquisition trace");
        require(expanded.iterator().next().equals(Integer.instance(3)), "expand restart");
        require(calls.exactExpand(new Trace<Iterable<Integer,Null>,Null>("outer-empty", trace)).iterator().next() == FINISHED,
                "expand empty outer");
        var failure = new IllegalStateException("failing inner cursor");
        Iterable<Integer,Null> failing = () -> () -> { throw failure; };
        try {
            calls.exactExpand(new Trace<Iterable<Integer,Null>,Null>("throwing", trace, failing)).iterator().next();
            throw new java.lang.AssertionError("missing inner exception");
        } catch (IllegalStateException actual) { require(actual == failure, "same inner failure"); }

        trace.clear();
        var left = new Trace<Integer,Void>("left", trace, Integer.instance(11), Integer.instance(22));
        var right = new Trace<Character,Null>("right", trace, Character.instance('a'), Character.instance('b'));
        var product = calls.productExact(left, right);
        var result = descriptor(product);
        var tuple = result.arguments().getFirst().arguments();
        require(result.arguments().getLast().equals(NULL) && tuple.get(1).equals(INTEGER)
                && tuple.getLast().arguments().get(1).equals(CHARACTER), "product's declared unequal positions and absence union");
        require(read(product,5).equals(List.of("11/a","11/b","22/a","22/b"))
                && trace.stream().filter("open right"::equals).count() == 2, "product reacquires the original right stream");

        trace.clear();
        var forever = (Iterable<Iterable<Integer,Null>,Null>) () -> () -> alternate;
        require(read(calls.exactExpand(forever),3).equals(List.of("7","7","7")), "bounded prefix from a nonfinite outer");

        var callbackCalls = new int[] {0};
        var collectingResult = TypeDescriptor.klass(Iterable.class, INTEGER, NULL);
        var collecting = new AbstractCallable<Iterable>(collectingResult, carrier(INTEGER), "collecting", (short)-1) {
            @Override public Iterable $call$(Object item) {
                callbackCalls[0]++;
                return new Trace<Integer,Null>("callback", trace, item);
            }
        };
        var selected = new MappingOverride(collecting, alternate, trace);
        var flat = calls.flatExact(selected, collecting);
        require(selected.mapCalls == 1 && selected.mappedElement.equals(collectingResult) && callbackCalls[0] == 0,
                "flatMap passes the original callable and stream descriptor to virtual map");
        require(read(flat,2).equals(List.of("7")) && descriptor(flat).arguments().equals(List.of(INTEGER, NULL)),
                "flatMap expands the map override's actual result");
        require(read(calls.flatExact(left, collecting),3).equals(List.of("11","22")) && callbackCalls[0] == 2,
                "default flatMap calls collecting lazily for each source value");
    }

    private static void verifyChain(NestedCalls calls) {
        var trace = new ArrayList<java.lang.String>();
        var left = new Query("left", trace, true, 2, null, Integer.instance(29));
        var right = new Query("right", trace, false, 4, Integer.instance(31), null);
        var chain = calls.chainNullable(left, right);
        require(!chain.getEmpty(), "empty conjunction");
        observed(trace, "left empty", "right empty");
        require(chain.getSize() == 6, "sum sizes");
        observed(trace, "left size", "right size");
        var predicate = new AbstractCallable<Boolean>(Boolean.$TypeDescriptor$, carrier(OPTIONAL), "predicate", (short)-1) {
            @Override public Boolean $call$(Object item) { return Boolean.instance(item != null); }
        };
        require(chain.any(predicate), "short-circuit any");
        observed(trace, "left any");
        require(chain.contains(Integer.instance(2)), "short-circuit contains");
        observed(trace, "left contains");
        require(chain.count(predicate) == 6, "sum counts");
        observed(trace, "left count", "right count");
        require(!chain.every(predicate), "short-circuit each predicate");
        observed(trace, "left every");
        var effect = new AbstractCallable<java.lang.Object>(TypeDescriptor.klass(java.lang.Object.class), carrier(OPTIONAL), "each", (short)-1) {};
        chain.each(effect);
        observed(trace, "left each", "right each");
        require(chain.find(predicate).equals(Integer.instance(31)), "find left and then right");
        observed(trace, "left find", "right find");
        require(chain.findLast(predicate).equals(Integer.instance(29)), "findLast right and then left");
        observed(trace, "right findLast", "left findLast");

        var nonempty = new Trace<Integer,Void>("exact", trace, Integer.instance(1));
        var other = new Trace<Character,Null>("optional", trace, Character.instance('z'));
        var mixed = calls.chainExact(nonempty, other);
        require(descriptor(mixed).arguments().equals(List.of(TypeDescriptor.union(INTEGER, CHARACTER), NOTHING)), "chain intersection keeps Nothing");
        var output = mixed.iterator();
        observed(trace, "open exact");
        require(output.toString().equals("exact.chain(optional).iterator()"), "original chain cursor string");
        require(output.next().equals(Integer.instance(1)) && output.next().equals(Character.instance('z'))
                && output.next() == FINISHED && output.next() == FINISHED, "chain values and termination");
        observed(trace, "exact 0", "exact finished", "open optional", "optional 0", "optional finished", "optional finished");
    }

    private static void verifyCycleAndContains(NestedCalls calls) {
        var trace = new ArrayList<java.lang.String>();
        var opens = new int[] {0};
        Iterable<Integer,Void> changing = () -> {
            var run = ++opens[0];
            return new Trace<Integer,Void>("cycle"+run, trace, Integer.instance(run)).iterator();
        };
        var repeated = calls.cycleExact(changing);
        require(opens[0] == 0 && descriptor(repeated).arguments().equals(List.of(INTEGER, NOTHING)), "cycle preserves exact reification");
        var cursor = repeated.iterator();
        require(opens[0] == 0, "cycle cursor starts empty");
        require(cursor.next().equals(Integer.instance(1)) && cursor.next().equals(Integer.instance(2)) && opens[0] == 2,
                "each cycle opens current receiver");
        var empty = new Trace<Integer,Null>("empty", trace);
        var repeatedEmpty = calls.cycleNullable(empty);
        var next = repeatedEmpty.iterator();
        trace.clear();
        require(next.next() == FINISHED && next.next() == FINISHED, "an empty cycle can retry on subsequent pulls");
        observed(trace, "open empty", "empty finished", "empty finished", "open empty", "empty finished");
        try {
            repeatedEmpty.getSize();
            throw new java.lang.AssertionError("cycled size returned normally");
        } catch (ceylon.language.AssertionError expected) {
            require(expected.getMessage().contains("stream is infinite"), "original cycle size assertion");
        }

        var checkedAny = new Membership();
        require(calls.includesValue(checkedAny) && checkedAny.anyCalls == 1 && checkedAny.callbackAccepted,
                "contains calls virtual any with exact predicate, skips null and compares actual element");
    }

    private static TypeDescriptor carrier(TypeDescriptor item) {
        return TypeDescriptor.klass(Tuple.class, item, item, TypeDescriptor.klass(ceylon.language.Empty.class));
    }
    private static TypeDescriptor descriptor(Object value) { return ((ReifiedType) value).$getType$(); }
    private static void observed(List<java.lang.String> trace, java.lang.String... expected) {
        require(trace.equals(List.of(expected)), trace.toString());
        trace.clear();
    }
    private static void require(boolean accepted, java.lang.String reason) {
        if (!accepted) throw new java.lang.AssertionError(reason);
    }
    private static java.lang.String label(Object element) {
        if (element instanceof Integer value) return java.lang.Long.toString(value.longValue());
        if (element instanceof Character value) return new java.lang.String(java.lang.Character.toChars(value.intValue()));
        if (element instanceof Tuple<?,?,?> tuple) return label(tuple.getFromFirst(0)) + "/" + label(tuple.getFromFirst(1));
        return java.lang.String.valueOf(element);
    }
    private static List<java.lang.String> read(Iterable<?,?> input, int count) {
        var values = new ArrayList<java.lang.String>();
        var iterator = input.iterator();
        while (values.size() < count) {
            var value = iterator.next();
            if (value == FINISHED) break;
            values.add(label(value));
        }
        return values;
    }

    private static class Trace<Element,Absent> implements Iterable<Element,Absent> {
        private final java.lang.String name;
        private final List<java.lang.String> trace;
        private final Object[] values;

        Trace(java.lang.String name, List<java.lang.String> trace, Object... values) {
            this.name = name;
            this.trace = trace;
            this.values = values;
        }

        @Override public Iterator<Element> iterator() {
            trace.add("open " + name);
            return new Iterator<>() {
                private int index;
                @Override public Object next() {
                    if (index == values.length) {
                        trace.add(name + " finished");
                        return FINISHED;
                    }
                    trace.add(name + " " + index);
                    return values[index++];
                }
            };
        }

        @Override public java.lang.String toString() { return name; }
    }

    private static final class MappingOverride extends Trace<Integer,Void> {
        private final Callable<?> expected;
        private final Iterable<Integer,Null> value;
        private final List<java.lang.String> trace;
        int mapCalls;
        TypeDescriptor mappedElement;

        MappingOverride(Callable<?> expected, Iterable<Integer,Null> value, List<java.lang.String> trace) {
            super("map input", trace);
            this.expected = expected;
            this.value = value;
            this.trace = trace;
        }

        @Override public <Result> Iterable<Result,Void> map(TypeDescriptor descriptor, Callable<? extends Result> actual) {
            require(actual == expected, "map callback reference");
            mapCalls++;
            mappedElement = descriptor;
            return new Trace<>("map override", trace, value);
        }
    }

    private static final class Query extends Trace<Integer,Null> {
        private final java.lang.String name;
        private final List<java.lang.String> trace;
        private final boolean empty;
        private final long count;
        private final Integer first;
        private final Integer last;

        Query(java.lang.String name, List<java.lang.String> trace, boolean empty, long count, Integer first, Integer last) {
            super(name, trace);
            this.name = name;
            this.trace = trace;
            this.empty = empty;
            this.count = count;
            this.first = first;
            this.last = last;
        }

        private void event(java.lang.String operation) { trace.add(name + " " + operation); }
        @Override public boolean getEmpty() { event("empty"); return empty; }
        @Override public long getSize() { event("size"); return count; }
        @Override public boolean any(Callable<? extends Boolean> predicate) { event("any"); return true; }
        @Override public boolean contains(Object element) { event("contains"); return true; }
        @Override public long count(Callable<? extends Boolean> predicate) { event("count"); return count; }
        @Override public Object each(Callable<? extends Object> step) { event("each"); return null; }
        @Override public boolean every(Callable<? extends Boolean> predicate) { event("every"); return false; }
        @Override public Integer find(Callable<? extends Boolean> predicate) { event("find"); return first; }
        @Override public Integer findLast(Callable<? extends Boolean> predicate) { event("findLast"); return last; }
    }

    private static final class Membership implements Iterable<Integer,Null> {
        int anyCalls;
        boolean callbackAccepted;
        @Override public Iterator<Integer> iterator() { throw new java.lang.AssertionError("contains called iterator instead of virtual any"); }
        @Override public boolean any(Callable<? extends Boolean> predicate) {
            anyCalls++;
            var type = descriptor(predicate).arguments();
            callbackAccepted = type.getFirst().equals(Boolean.$TypeDescriptor$)
                    && type.getLast().arguments().get(1).equals(INTEGER)
                    && !predicate.$call$((Object) null).booleanValue()
                    && !predicate.$call$(Integer.instance(11)).booleanValue();
            return predicate.$call$(Integer.instance(23)).booleanValue();
        }
    }
}
