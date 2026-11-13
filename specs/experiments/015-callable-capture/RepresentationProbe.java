/** Handwritten JDK 25 representation experiment, NOT Fenix output or library code. */
public final class RepresentationProbe {
    private interface LongCall { long invoke(long value); }
    private interface BoolCall { boolean invoke(long value); }
    private interface Step { long next(long delta); }
    private static final class Counter implements Step {
        private long count;
        private final String tag;
        Counter(long initial, String tag) {
            this.tag = tag;
            count = initial;
            System.out.println(tag + " init");
        }
        public long next(long delta) {
            System.out.println(tag + " next");
            count = count + delta;
            return count;
        }
        long current() { return count; }
    }
    private static final class Offset implements LongCall {
        private final Step step;
        private final long offset;
        Offset(Step step, long offset) { this.step = step; this.offset = offset; }
        public long invoke(long x) { return step.next(x + offset); }
    }
    private static final class Bound implements LongCall {
        private final Step receiver;
        Bound(Step receiver) { this.receiver = receiver; }
        public long invoke(long x) { return receiver.next(x); }
    }
    private static final class Negated implements BoolCall {
        private final BoolCall predicate;
        Negated(BoolCall predicate) { this.predicate = predicate; }
        public boolean invoke(long n) { return !predicate.invoke(n); }
    }
    private static final class Positive implements BoolCall {
        public boolean invoke(long n) {
            System.out.println("predicate");
            return n > 0;
        }
    }
    private static LongCall make(Step step, long offset) {
        System.out.println("capture");
        return new Offset(step, offset);
    }
    private static Step acquire(Step step) { System.out.println("receiver"); return step; }
    private static long mark(String label, long n) { System.out.println(label); return n; }
    private static LongCall select(LongCall value) { System.out.println("callee"); return value; }
    private static void show(long before, long result, long after) {
        System.out.println(before); System.out.println(result); System.out.println(after);
    }
    public static void main(String[] args) {
        var a = new Counter(10, "a");
        var b = new Counter(100, "b");
        var f = make(a, 2);
        var g = new Bound(acquire(a));
        System.out.println("ready");
        System.out.println(f.invoke(mark("arg", 3)));
        System.out.println(g.invoke(1));
        System.out.println(new Negated(new Positive()).invoke(0));
        var h = make(b, 0);
        System.out.println(select(f).invoke(mark("first", 1)));
        System.out.println(false && h.invoke(99) > 0);
        System.out.println(b.current());
        System.out.println(h.invoke(2));
        Step selected = a;
        var bound = new Bound(acquire(selected));
        selected = b;
        System.out.println(bound.invoke(1));
        // Explicit region snapshot corresponding to the Ceylon if-expression argument.
        long before = a.current();
        long result = f.invoke(0);
        show(before, result, a.current());
        System.out.println(make(a, 1).invoke(2));
    }
}
