import ceylon.language.Array;
import ceylon.language.ArraySequence;
import ceylon.language.Callable;
import ceylon.language.Character;
import ceylon.language.Comparison;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Sequence;
import ceylon.language.Sequential;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.equal_;
import ceylon.language.finished_;
import ceylon.language.larger_;
import ceylon.language.smaller_;
import ceylon.language.impl.BaseIterable;
import consumer.MaterializationCalls;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class MaterializationActuals {
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(Integer.class);
    private static final TypeDescriptor CHARACTER = TypeDescriptor.klass(Character.class);
    private static final TypeDescriptor COMPARISON = TypeDescriptor.klass(Comparison.class);
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, Null.$TypeDescriptor$);
    private static final Object FINISHED = finished_.get_();

    public static void verify() throws ReflectiveOperationException {
        var caller = new MaterializationCalls();
        partitions(caller);
        sorting(caller);
        var holder = Class.forName("org.eclipse.ceylon.fenix.generated.Program", false, MaterializationActuals.class.getClassLoader());
        var method = java.util.Arrays.stream(holder.getDeclaredMethods()).filter(candidate -> candidate.getReturnType() == long.class
                && java.util.Arrays.equals(candidate.getParameterTypes(), new Class<?>[]{java.lang.String.class, Array.class, long.class, long.class}))
                .findFirst().orElseThrow();
        method.setAccessible(true);
        require(method.invoke(null, "🚀ab", array(Integer.instance(4), null, Integer.instance(9)), 7L, 3L).equals(128835L),
                "ordinary stored partition, nullable sort and genuine Tuple caller");
    }

    private static void partitions(MaterializationCalls caller) {
        var trace = new ArrayList<java.lang.String>();
        var source = MaterializationActuals.<Null>probe(Null.$TypeDescriptor$, trace, Integer.instance(19), null, Integer.instance(7));
        var view = caller.chunks(source, 2);
        require(trace.isEmpty(), "partition captures the input and size without traversal");
        var chunkDescriptor = TypeDescriptor.klass(Sequence.class, OPTIONAL);
        require(descriptor(view).arguments().equals(List.of(chunkDescriptor, Null.$TypeDescriptor$)), "partition result descriptor");
        require(view.getSize() == 2 && !view.getEmpty() && trace.equals(List.of("size", "empty")), "partition virtual size and empty");
        trace.clear();
        var left = view.iterator();
        var right = view.iterator();
        require(trace.equals(List.of("open", "open")), "independent cursors acquire their source on demand");
        var first = left.next();
        require(first instanceof ArraySequence<?> actual && actual.getSize() == 2 && actual.getFirst().equals(Integer.instance(19))
                && actual.getFromFirst(1) == null && descriptor(actual).arguments().equals(List.of(OPTIONAL)), "nullable ArraySequence chunk");
        require(trace.equals(List.of("open", "open", "pull0", "pull1")), "full chunk has no lookahead");
        require(right.next().equals(first), "another cursor starts at the same value");
        require(left.next() instanceof ArraySequence<?> last && last.getSize() == 1 && last.getFirst().equals(Integer.instance(7)), "native span for partial chunk");
        require(left.next() == FINISHED && left.next() == FINISHED && trace.getLast().equals("pull3"), "subsequent exhaustion still calls the cursor");
        var empty = caller.chunks(probe(Null.$TypeDescriptor$, new ArrayList<>()), 1);
        require(empty.getEmpty() && empty.getSize() == 0 && empty.iterator().next() == FINISHED, "empty source");
        var definite = new BaseIterable<Integer,Null>(INTEGER, TypeDescriptor.NothingType) {
            @Override public Iterator<Integer> iterator() { return () -> Integer.instance(11); }
        };
        var unbounded = definite.partition(3);
        require(descriptor(unbounded).arguments().getLast().equals(TypeDescriptor.NothingType), "partition preserves definite absence");
        require(unbounded.iterator().next() instanceof Sequence<?> head && head.getSize() == 3, "bounded request from an unbounded source");
        try {
            source.partition(0);
            throw new java.lang.AssertionError("zero width accepted");
        } catch (ceylon.language.AssertionError expected) {
            require(expected.getMessage().equals("length must be strictly positive"), expected.toString());
        }
        var failure = new IllegalStateException("partition pull failed");
        var failing = new BaseIterable<Integer,Null>(OPTIONAL, Null.$TypeDescriptor$) {
            @Override public Iterator<Integer> iterator() { return () -> { throw failure; }; }
        };
        try {
            failing.partition(2).iterator().next();
            throw new java.lang.AssertionError("throwing source accepted");
        } catch (IllegalStateException actual) { require(actual == failure, "preserve source exception identity"); }
        var array = array(Integer.instance(4), null, Integer.instance(9), Integer.instance(2));
        var chunks = array.partition(2);
        require(chunks.getSize() == 2 && caller.chunkScore(array) == 19 && caller.chunkScore(array()) == 1000,
                "Array route and actual exact-multiple and empty chunk metadata");
        var saved = (Sequence<?>) chunks.iterator().next();
        array.set(0, Integer.instance(8));
        require(saved.getFirst().equals(Integer.instance(4)), "previous chunk storage is independent");
        var text = ceylon.language.String.partition("🚀ab", 2).iterator();
        require(text.next() instanceof Sequence<?> points && points.getFirst().equals(Character.instance(128640))
                && points.getSize() == 2, "native static String partitions Unicode scalars");
        var tuple = Tuple.pair(INTEGER, INTEGER, Integer.instance(4), Integer.instance(2));
        require(tuple.partition(1).getSize() == 2 && tuple.partition(1).iterator().next() instanceof Sequence<?> item
                && item.getSize() == 1 && item.getFirst().equals(Integer.instance(4)), "native Tuple singleton chunks");
    }

    private static void sorting(MaterializationCalls caller) {
        var left = Integer.instance(31);
        var right = Integer.instance(31);
        require(left != right, "distinguishable equal references");
        var array = array(left, Integer.instance(2), null, right);
        var trace = new ArrayList<java.lang.String>();
        var comparing = comparator(OPTIONAL, (a, b) -> {
            trace.add("compare");
            return order(a, b);
        });
        var ordered = array.sort(comparing);
        require(ordered instanceof ArraySequence<?> sequence && sequence.getFromFirst(0) == null
                && sequence.getFromFirst(2) == left && sequence.getFromFirst(3) == right
                && descriptor(sequence).arguments().equals(List.of(OPTIONAL)), "stable native reference sort and result descriptor");
        require(!trace.isEmpty() && array.getFromFirst(0) == left && array.getFromFirst(2) == null, "native Array.sort uses its clone");
        array.set(0, Integer.instance(71));
        require(ordered.getFromFirst(2) == left, "sort result owns its copied storage");
        caller.sortHere(array);
        require(array.getFromFirst(0) == null && array.getFromFirst(3).longValue() == 71, "native sortInPlace mutation");
        require(caller.sortedScore(probe(Null.$TypeDescriptor$, new ArrayList<>(), Integer.instance(4), null, Integer.instance(1))) == 14,
                "original generic sort through separately compiled Ceylon");
        var reads = new ArrayList<java.lang.String>();
        require(caller.sortedProperties(probe(Null.$TypeDescriptor$, reads, Integer.instance(4), null, Integer.instance(1))) == 288
                && reads.equals(List.of("open", "pull0", "pull1", "pull2", "pull3")),
                "separate actual sorted metadata and single materialization with nullable first");
        require(caller.sortedProperties(probe(Null.$TypeDescriptor$, new ArrayList<>())) == -1103,
                "separate empty sort reports true empty and fails the nonempty guard");
        require(caller.sortOrEmpty(false, array) == (Object) empty_.get_()
                && caller.sortOrEmpty(true, array).getSize() == 4,
                "separate conditional retains a typed canonical Empty alias and actual sorted result");
        trace.clear();
        require(array().sort(comparing) == (Object) empty_.get_()
                && ceylon.language.String.sort("", comparing) == (Object) empty_.get_() && trace.isEmpty(), "native empty fast paths avoid comparator");
        var empty = probe(Null.$TypeDescriptor$, trace);
        require(empty.sort(comparing) == (Object) empty_.get_() && trace.equals(List.of("open", "pull0")), "generic sort materializes before the empty test");
        try {
            MaterializationActuals.<java.lang.Void>probe(TypeDescriptor.NothingType, trace).sort(comparing);
            throw new java.lang.AssertionError("lying nonempty sort accepted");
        } catch (ceylon.language.AssertionError expected) {
            require(expected.getMessage().equals("nonempty stream has no elements"), expected.toString());
        }
        var unicode = ceylon.language.String.sort("🚀az", comparator(CHARACTER,
                (a, b) -> comparison(java.lang.Integer.compare(((Character) b).intValue(), ((Character) a).intValue()))));
        require(unicode instanceof Sequence<?> chars && chars.getFirst().equals(Character.instance(128640))
                && chars.getFromFirst(1).equals(Character.instance('z')), "native static String codepoint ordering");
        var tuple = Tuple.pair(INTEGER, INTEGER, Integer.instance(7), Integer.instance(1));
        @SuppressWarnings("unchecked") var sequence = (Sequence<Integer>) (Sequence<?>) tuple;
        require(caller.sortSequence(sequence).getFirst().longValue() == 7, "separate covariant Sequence sort on genuine Tuple");
        var tupleOrder = tuple.sort(comparing);
        require(tupleOrder instanceof ArraySequence<?> && tupleOrder.getFirst().equals(Integer.instance(1)), "direct Tuple nonempty Sequence body");
        var nonempty = MaterializationActuals.<java.lang.Void>probe(INTEGER, TypeDescriptor.NothingType, new ArrayList<>(),
                Integer.instance(9), Integer.instance(2));
        var checked = caller.sortNonempty(nonempty);
        require(checked instanceof ArraySequence<?> && checked.getFirst().longValue() == 2
                && descriptor(checked).arguments().equals(List.of(INTEGER)), "generic Nothing sort returns actual nonempty Sequence");
        try {
            caller.sortNonempty(MaterializationActuals.<java.lang.Void>probe(INTEGER, TypeDescriptor.NothingType, new ArrayList<>()));
            throw new java.lang.AssertionError("separate generic nonempty sort accepted a lying input");
        } catch (ceylon.language.AssertionError expected) {
            require(expected.getMessage().equals("nonempty stream has no elements"), expected.toString());
        }
        var failure = new IllegalStateException("comparator failed");
        try {
            array.sort(comparator(OPTIONAL, (a, b) -> { throw failure; }));
            throw new java.lang.AssertionError("throwing comparator accepted");
        } catch (IllegalStateException actual) { require(actual == failure, "preserve comparator exception identity"); }
    }

    private static Array<Integer> array(Integer... values) {
        var result = new Array<Integer>(OPTIONAL, values.length, null);
        for (int i = 0; i < values.length; i++) result.set(i, values[i]);
        return result;
    }

    private static <Absent> Iterable<Integer,Absent> probe(TypeDescriptor absent, List<java.lang.String> log, Integer... values) {
        return probe(OPTIONAL, absent, log, values);
    }

    private static <Absent> Iterable<Integer,Absent> probe(TypeDescriptor element, TypeDescriptor absent,
            List<java.lang.String> log, Integer... values) {
        class Probe implements Iterable<Integer,Absent>, ReifiedType {
            @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Iterable.class, element, absent); }
            @Override public long getSize() { log.add("size"); return values.length; }
            @Override public boolean getEmpty() { log.add("empty"); return values.length == 0; }
            @Override public Iterator<Integer> iterator() {
                log.add("open");
                return new Iterator<Integer>() {
                    private int index;
                    @Override public Object next() {
                        log.add("pull" + index);
                        return index < values.length ? values[index++] : FINISHED;
                    }
                };
            }
        }
        return new Probe();
    }

    private static Callable<Comparison> comparator(TypeDescriptor element, java.util.function.BiFunction<Object,Object,Comparison> compare) {
        var tuple = TypeDescriptor.klass(Tuple.class, element, element, TypeDescriptor.klass(Tuple.class,
                element, element, TypeDescriptor.klass(ceylon.language.Empty.class)));
        return new AbstractCallable<Comparison>(COMPARISON, tuple, "comparing", (short) -1) {
            @Override public Comparison $call$(Object left, Object right) { return compare.apply(left, right); }
        };
    }

    private static Comparison order(Object a, Object b) {
        long left = a == null ? -1 : ((Integer) a).longValue();
        long right = b == null ? -1 : ((Integer) b).longValue();
        return comparison(java.lang.Long.compare(left, right));
    }

    private static Comparison comparison(int order) {
        return order < 0 ? smaller_.get_() : order > 0 ? larger_.get_() : equal_.get_();
    }

    private static TypeDescriptor.Class descriptor(Object value) { return (TypeDescriptor.Class) ((ReifiedType) value).$getType$(); }

    private static void require(boolean condition, java.lang.String explanation) {
        if (!condition) throw new java.lang.AssertionError(explanation);
    }
}
