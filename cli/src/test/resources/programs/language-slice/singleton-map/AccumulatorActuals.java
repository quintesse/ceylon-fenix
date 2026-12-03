import ceylon.language.Array;
import ceylon.language.Callable;
import ceylon.language.Character;
import ceylon.language.Comparison;
import ceylon.language.Empty;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.equal_;
import ceylon.language.finished_;
import ceylon.language.larger_;
import ceylon.language.smaller_;
import consumer.AccumulatorCalls;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class AccumulatorActuals {
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(Integer.class);
    private static final TypeDescriptor CHARACTER = TypeDescriptor.klass(Character.class);
    private static final TypeDescriptor COMPARISON = TypeDescriptor.klass(Comparison.class);
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, Null.$TypeDescriptor$);
    private static final Object FINISHED = finished_.get_();

    public static void verify() throws Exception {
        var calls = new AccumulatorCalls();
        verifyNative(calls);
        verifyFold(calls);
        verifyScan(calls);
        verifyMax(calls);
    }

    private static void verifyNative(AccumulatorCalls calls) throws Exception {
        var array = new Array<Integer>(OPTIONAL, 3, null);
        array.set(0, Integer.instance(13));
        array.set(2, Integer.instance(29));
        require(calls.foldArray(array, 4) == 46 && calls.maxArray(array).longValue() == 29, "native Array fold and max");
        require(calls.foldNamed(array).longValue() == 29, "separate named accumulator with nullable scalars");
        var emptyArray = new Array<Integer>(OPTIONAL, 0, null);
        require(calls.foldArray(emptyArray, 77) == 77 && calls.maxArray(emptyArray) == null, "native empty Array");
        var scan = calls.scanArray(array, 1);
        require(descriptor(scan).arguments().equals(List.of(OPTIONAL, TypeDescriptor.NothingType)), "nonempty scan with optional result");
        require(read(scan, 6).equals(List.of("41", "55", "null", "30")), "native Array scan and captured bonus");
        array.set(2, Integer.instance(31));
        require(read(scan, 6).equals(List.of("41", "55", "null", "32")), "scan reads live Array storage");
        array.set(2, Integer.instance(29));

        java.lang.String text = "🚀a";
        require(calls.foldString(text) == 128740 && calls.maxString(text).intValue() == 128640, "native String and supplementary code point");
        require(calls.maxString("") == null && read(calls.scanString(""), 2).equals(List.of("2")), "native empty String");
        require(read(calls.scanString(text), 5).equals(List.of("2", "128642", "128739")), "native String scan");
        var addCharacter = new AbstractCallable<Integer>(INTEGER, arguments(INTEGER, CHARACTER), "addCharacter", (short)-1) {
            @Override public Integer $call$(Object left, Object right) {
                return Integer.instance(((Integer)left).longValue() + ((Character)right).intValue());
            }
        };
        var compareCharacter = new AbstractCallable<Comparison>(COMPARISON, arguments(CHARACTER, CHARACTER), "compareCharacter", (short)-1) {
            @Override public Comparison $call$(Object left, Object right) {
                return order(((Character)left).intValue(), ((Character)right).intValue());
            }
        };
        require(ceylon.language.String.fold(INTEGER, text, Integer.instance(3), addCharacter).longValue() == 128740, "static String.fold");
        require(read(ceylon.language.String.scan(INTEGER, text, Integer.instance(2), addCharacter), 6)
                .equals(List.of("2", "128642", "128739")), "static String.scan");
        require(((Character)ceylon.language.String.max(text, compareCharacter)).intValue() == 128640, "static String.max");

        var tuple = new Tuple<Integer,Integer,Empty>(INTEGER, INTEGER, Empty.$TypeDescriptor$, Integer.instance(7), empty_.get_());
        require(calls.foldTuple(tuple) == 9 && read(calls.scanTuple(tuple), 3).equals(List.of("1", "8")), "native Tuple forwarders");
        try {
            tuple.max(comparing(new ArrayList<>()));
            throw new java.lang.AssertionError("unlinked native Tuple.max must retain its refusal");
        } catch (UnsupportedOperationException expected) {
            require(expected.getMessage().contains("native Tuple.max"), expected.toString());
        }

        var holder = java.lang.Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        var ordinary = java.util.Arrays.stream(holder.getDeclaredMethods()).filter(method -> method.getReturnType() == long.class
                && java.util.Arrays.equals(method.getParameterTypes(), new java.lang.Class<?>[]{ java.lang.String.class, Array.class })).findFirst().orElseThrow();
        ordinary.setAccessible(true);
        require(ordinary.invoke(null, text, array).equals(515221L), "ordinary accumulator slots, forwarded callbacks and prior private fold");
    }

    private static void verifyFold(AccumulatorCalls calls) {
        var trace = new ArrayList<java.lang.String>();
        var seed = Integer.instance(401);
        var accumulate = accumulating(trace);
        require(calls.foldIndependent(new Trace<Null>(trace), seed, accumulate) == seed, "empty fold returns the identical seed");
        observed(trace, "open", "finished");
        require(calls.foldIndependent(new Trace<Null>(trace), null, accumulate) == null, "empty fold preserves null seed");
        observed(trace, "open", "finished");
        var input = new Trace<Null>(trace, Integer.instance(13), null, Integer.instance(29));
        require(calls.foldIndependent(input, seed, accumulate).longValue() == 29, "fold accepts null elements and null partials");
        observed(trace, "open", "pull 13", "step 401 13", "pull null", "step 414 null", "pull 29", "step null 29", "finished");

        var failure = new IllegalStateException("checked callback failure");
        var throwing = new AbstractCallable<Integer>(OPTIONAL, arguments(OPTIONAL, OPTIONAL), "throwing", (short)-1) {
            @Override public Integer $call$(Object left, Object right) { trace.add("raise"); throw failure; }
        };
        try {
            calls.foldIndependent(input, seed, throwing);
            throw new java.lang.AssertionError("fold did not throw");
        } catch (IllegalStateException observed) { require(observed == failure, "fold exception identity"); }
        observed(trace, "open", "pull 13", "raise");
    }

    private static void verifyScan(AccumulatorCalls calls) {
        var trace = new ArrayList<java.lang.String>();
        var seed = Integer.instance(41);
        var input = new Trace<Null>(trace, Integer.instance(13), null) {
            @Override public long getSize() { trace.add("size"); return Long.MAX_VALUE; }
        };
        var scan = calls.scanIndependent(input, seed, accumulating(trace));
        require(trace.isEmpty() && !scan.getEmpty() && scan.getFirst() == seed && trace.isEmpty(), "scan initial getters are independent of cursor acquisition");
        require(scan.getSize() == Long.MIN_VALUE && scan.getSize() == Long.MIN_VALUE, "repeated source size and signed addition");
        observed(trace, "size", "size");
        var left = scan.iterator();
        var right = scan.iterator();
        observed(trace, "open", "open");
        require(left.next() == seed && right.next() == seed && trace.isEmpty(), "both cursors yield the same initial reference before pulling");
        var saved = left.next();
        require(saved instanceof Integer i && i.longValue() == 54, "first partial result");
        require(left.next() == null && right.next().equals(saved) && left.next() == FINISHED, "independent cursor state and natural exhaustion");
        observed(trace, "pull 13", "step 41 13", "pull null", "step 54 null", "pull 13", "step 41 13", "finished");
        require(read(calls.scanIndependent(new Trace<Null>(trace), null, accumulating(trace)), 2).equals(List.of("null")),
                "empty source still emits the initial item");
        observed(trace, "open", "finished");
        Iterable<Integer,Null> infinite = () -> () -> Integer.instance(3);
        require(read(calls.scanIndependent(infinite, seed, accumulating(trace)), 4).equals(List.of("41", "44", "47", "50")),
                "bounded prefix of an unbounded source");
        observed(trace, "step 41 3", "step 44 3", "step 47 3");
        var failure = new IllegalStateException("scan callback failure");
        var throwing = new AbstractCallable<Integer>(OPTIONAL, arguments(OPTIONAL, OPTIONAL), "throwing", (short)-1) {
            @Override public Integer $call$(Object partial, Object item) { trace.add("raise"); throw failure; }
        };
        var stopped = calls.scanIndependent(input, seed, throwing).iterator();
        require(stopped.next() == seed, "scan emits the initial value before a throwing callback");
        try {
            stopped.next();
            throw new java.lang.AssertionError("scan did not throw");
        } catch (IllegalStateException observed) { require(observed == failure, "scan exception identity"); }
        observed(trace, "open", "pull 13", "raise");
        require(scan.iterator().toString().endsWith(".iterator()"), "original scan iterator string suffix");
    }

    private static void verifyMax(AccumulatorCalls calls) {
        var trace = new ArrayList<java.lang.String>();
        var comparator = comparing(trace);
        var first = Integer.instance(137);
        var equal = Integer.instance(137);
        require(first != equal, "equal distinct Integer values for identity test");
        require(calls.maxOptional(new Trace<Null>(trace, first, equal), comparator) == first, "tie retains the first reference");
        observed(trace, "open", "pull 137", "pull 137", "compare 137 137", "finished");
        require(calls.constantTie(new Trace<Null>(trace, first, Integer.instance(219))) == first, "inline Comparison case preserves the first reference");
        observed(trace, "open", "pull 137", "pull 219", "finished");
        require(calls.maxOptional(new Trace<Null>(trace, null, first), comparator) == first, "real null is a comparator operand");
        observed(trace, "open", "pull null", "pull 137", "compare 137 null", "finished");
        require(calls.maxOptional(new Trace<Null>(trace, first), comparator) == first, "singleton has no comparison");
        observed(trace, "open", "pull 137", "finished");
        require(calls.maxOptional(new Trace<Null>(trace), comparator) == null, "checked Null absence");
        observed(trace, "open", "finished");
        class ReifiedEmpty extends Trace<Void> implements ReifiedType {
            ReifiedEmpty() { super(trace); }
            @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(Iterable.class, INTEGER, TypeDescriptor.NothingType); }
        }
        try {
            calls.maxWidened(new ReifiedEmpty());
            throw new java.lang.AssertionError("lexical widening suppressed actual Nothing");
        } catch (ceylon.language.AssertionError expected) {
            require(expected.getMessage().equals("iterable must be empty"), expected.toString());
        }
        observed(trace, "open", "finished");
        try {
            calls.maxWidened(new Trace<Void>(trace) {
                @Override public TypeDescriptor $iterableAbsentType$() { return TypeDescriptor.NothingType; }
            });
            throw new java.lang.AssertionError("lexical widening suppressed a provided absence slot");
        } catch (ceylon.language.AssertionError expected) {
            require(expected.getMessage().equals("iterable must be empty"), expected.toString());
        }
        observed(trace, "open", "finished");
        try {
            calls.maxNonempty(new Trace<Void>(trace), comparator);
            throw new java.lang.AssertionError("lying nonempty source was accepted");
        } catch (ceylon.language.AssertionError expected) {
            require(expected.getMessage().equals("iterable must be empty"), expected.toString());
        }
        observed(trace, "open", "finished");
        var failure = new IllegalStateException("comparison failure");
        var throwing = new AbstractCallable<Comparison>(COMPARISON, arguments(OPTIONAL, OPTIONAL), "throwing", (short)-1) {
            @Override public Comparison $call$(Object candidate, Object current) { trace.add("raise"); throw failure; }
        };
        try {
            calls.maxOptional(new Trace<Null>(trace, first, equal, Integer.instance(156)), throwing);
            throw new java.lang.AssertionError("max did not throw");
        } catch (IllegalStateException observed) { require(observed == failure, "max exception identity"); }
        observed(trace, "open", "pull 137", "pull 137", "raise");
    }

    private static Callable<Integer> accumulating(List<java.lang.String> trace) {
        return new AbstractCallable<>(OPTIONAL, arguments(OPTIONAL, OPTIONAL), "accumulating", (short)-1) {
            @Override public Integer $call$(Object partial, Object item) {
                trace.add("step " + label(partial) + " " + label(item));
                return item == null ? null : Integer.instance((partial == null ? 0 : ((Integer)partial).longValue()) + ((Integer)item).longValue());
            }
        };
    }

    private static Callable<Comparison> comparing(List<java.lang.String> trace) {
        return new AbstractCallable<>(COMPARISON, arguments(OPTIONAL, OPTIONAL), "comparing", (short)-1) {
            @Override public Comparison $call$(Object candidate, Object current) {
                trace.add("compare " + label(candidate) + " " + label(current));
                return order(candidate == null ? Long.MIN_VALUE : ((Integer)candidate).longValue(),
                        current == null ? Long.MIN_VALUE : ((Integer)current).longValue());
            }
        };
    }

    private static Comparison order(long left, long right) { return left > right ? larger_.get_() : left < right ? smaller_.get_() : equal_.get_(); }

    private static TypeDescriptor arguments(TypeDescriptor a, TypeDescriptor b) {
        return TypeDescriptor.klass(Tuple.class, TypeDescriptor.union(a, b), a,
                TypeDescriptor.klass(Tuple.class, b, b, Empty.$TypeDescriptor$));
    }

    private static TypeDescriptor.Class descriptor(Object value) { return (TypeDescriptor.Class)((ReifiedType)value).$getType$(); }

    private static List<java.lang.String> read(Iterable<?,?> source, int limit) {
        var values = new ArrayList<java.lang.String>();
        var cursor = source.iterator();
        while (values.size() < limit) {
            var value = cursor.next();
            if (value == FINISHED) break;
            values.add(label(value));
        }
        return values;
    }

    private static java.lang.String label(Object value) {
        return value == null ? "null" : Long.toString(((Integer)value).longValue());
    }

    private static void observed(List<java.lang.String> trace, java.lang.String... expected) {
        require(trace.equals(List.of(expected)), trace.toString());
        trace.clear();
    }

    private static void require(boolean accepted, java.lang.String reason) {
        if (!accepted) throw new java.lang.AssertionError(reason);
    }

    private static class Trace<Absent> implements Iterable<Integer,Absent> {
        private final List<java.lang.String> trace;
        private final Object[] items;

        Trace(List<java.lang.String> trace, Object... items) { this.trace = trace; this.items = items; }

        @Override public Iterator<Integer> iterator() {
            trace.add("open");
            return new Iterator<>() {
                private int index;
                @Override public Object next() {
                    if (index == items.length) { trace.add("finished"); return FINISHED; }
                    var value = items[index++];
                    trace.add("pull " + label(value));
                    return value;
                }
            };
        }
    }
}
