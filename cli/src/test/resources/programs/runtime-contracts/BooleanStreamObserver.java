import ceylon.language.Boolean;
import ceylon.language.Empty;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Tuple;
import ceylon.language.any_;
import ceylon.language.count_;
import ceylon.language.every_;
import ceylon.language.finished_;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.Finite;

@SuppressWarnings("unchecked")
public final class BooleanStreamObserver {
    private static final TypeDescriptor BOOLEAN = TypeDescriptor.klass(Boolean.class);
    private static final TypeDescriptor NULL = TypeDescriptor.klass(Null.class);
    private static final TypeDescriptor INPUT = TypeDescriptor.union(TypeDescriptor.klass(Integer.class), NULL);
    private static final TypeDescriptor ARGUMENTS = TypeDescriptor.klass(Tuple.class, INPUT, INPUT, TypeDescriptor.klass(Empty.class));

    public static void main(String[] args) throws Exception {
        verify(Path.of(args[0]).toRealPath(), Path.of(args[1]).toRealPath(), Path.of(args[2]).toRealPath());
    }

    static void verify(Path runtime, Path observer, Path producer) throws Exception {
        check(!runtime.equals(observer) && !runtime.equals(producer) && !observer.equals(producer), "distinct artifacts");
        CategoryObserver.origin(BooleanStreamObserver.class, observer);
        CategoryObserver.origin(Finite.class, producer);
        for (var owner : List.of(any_.class, every_.class, count_.class, Iterable.class, Iterator.class, Boolean.class,
                Boolean.instance(true).getClass(), Boolean.instance(false).getClass(), finished_.class))
            CategoryObserver.origin(owner, runtime);
        guarded();
        composed(runtime);
    }

    private static boolean any(Iterable<? extends Boolean, ?> stream) { return any_.any(stream); }
    private static boolean every(Iterable<? extends Boolean, ?> stream) { return every_.every(stream); }
    private static long count(Iterable<? extends Boolean, ?> stream) { return count_.count(stream); }

    private static void guarded() {
        var empty = new Guarded(true);
        check(!any(empty) && every(empty) && count(empty) == 0L, "empty result for each holder");
        empty.checkPulls(1, 1, 1);

        var allFalse = new Guarded(true, false, false, false);
        check(!any(allFalse) && count(allFalse) == 0L, "all false exhaustive paths");
        allFalse.checkPulls(4, 4);
        var allTrue = new Guarded(true, true, true, true);
        check(every(allTrue) && count(allTrue) == 3L, "all true exhaustive paths");
        allTrue.checkPulls(4, 4);
        var mixed = new Guarded(true, true, false, true, true, false);
        check(count(mixed) == 3L && count(mixed) == 3L, "long count with a new local on each invocation");
        mixed.checkPulls(6, 6);

        var trueFirst = new Guarded(false, true);
        var trueLater = new Guarded(false, false, false, true);
        check(any(trueFirst) && any(trueLater), "any stops at the first true");
        trueFirst.checkPulls(1);
        trueLater.checkPulls(3);
        var falseFirst = new Guarded(false, false);
        var falseLater = new Guarded(false, true, true, false);
        check(!every(falseFirst) && !every(falseLater), "every stops at the first false");
        falseFirst.checkPulls(1);
        falseLater.checkPulls(3);
    }

    private static void composed(Path runtime) throws Exception {
        var source = new Finite(true);
        var unreachable = new IllegalStateException("unreachable mapper");
        var immediate = new Mapper(null, unreachable, true);
        var mapped = source.map(BOOLEAN, immediate);
        CategoryObserver.origin(mapped.getClass(), runtime);
        var descriptors = java.util.List.of(((TypeDescriptor.Generic) ((ReifiedType) mapped).$getType$()).getTypeArguments());
        check(descriptors.getFirst() == BOOLEAN && descriptors.getLast().equals(NULL)
                && source.acquisitions() == 0 && source.pulls() == 0 && immediate.calls == 0, "lazy native Boolean map");
        check(any(mapped) && source.acquisitions() == 1 && source.pulls() == 1 && immediate.calls == 1,
                "direct Ceylon producer stops before a failing mapper");

        var inputs = new InspectedFinite(null, 2);
        var later = new Mapper(inputs.delivered, unreachable, true, false);
        check(!every(inputs.map(BOOLEAN, later)), "every stops before the deliberately failing next pull");
        inputs.checkReads(2, 2);
        check(later.calls == 2, "later mapped false");

        var exhaust = new InspectedFinite(null, -1);
        var exhaustive = new Mapper(exhaust.delivered, unreachable, true, false, true);
        check(count(exhaust.map(BOOLEAN, exhaustive)) == 2L, "count traverses mapped boxed true, false, true");
        exhaust.checkReads(4, 4);
        check(exhaustive.calls == 3, "no mapped callback for Finished");

        var sourceFailure = new UnsupportedOperationException("source failure");
        var brokenSource = new InspectedFinite(sourceFailure, 2);
        var beforeFailure = new Mapper(brokenSource.delivered, unreachable, false, false);
        sameFailure(sourceFailure, () -> any(brokenSource.map(BOOLEAN, beforeFailure)));
        brokenSource.checkReads(3, 2);
        check(beforeFailure.calls == 2, "no mapper after source failure");

        var mapperFailure = new IllegalStateException("mapper failure");
        var goodSource = new InspectedFinite(null, -1);
        var brokenMapper = new Mapper(goodSource.delivered, mapperFailure, true);
        sameFailure(mapperFailure, () -> count(goodSource.map(BOOLEAN, brokenMapper)));
        goodSource.checkReads(2, 2);
        check(brokenMapper.calls == 2, "no reads after mapper failure");
    }

    private static void sameFailure(RuntimeException expected, Runnable action) {
        try {
            action.run();
            throw new AssertionError("expected a source or mapper failure");
        } catch (RuntimeException actual) {
            check(actual == expected, "exact propagated exception object");
        }
    }

    private static final class Mapper extends AbstractCallable<Boolean> {
        private final List<Object> delivered;
        private final RuntimeException beyondExpected;
        private final boolean[] flags;
        int calls;

        Mapper(List<Object> delivered, RuntimeException beyondExpected, boolean... flags) {
            super(BOOLEAN, ARGUMENTS, "Boolean(Integer?)", (short) -1);
            this.delivered = delivered;
            this.beyondExpected = beyondExpected;
            this.flags = flags;
        }

        @Override public Boolean $call$(Object input) {
            var index = calls++;
            if (delivered != null) check(input == delivered.get(index), "original Ceylon value reference");
            check(switch (index) {
                case 0 -> input instanceof Integer number && number.longValue() == 1;
                case 1 -> input == null;
                case 2 -> input instanceof Integer number && number.longValue() == 3;
                default -> false;
            }, "mapper receives the checked producer sequence in order");
            if (index >= flags.length) throw beyondExpected;
            return Boolean.instance(flags[index]);
        }
    }

    private static final class InspectedFinite extends ceylon.language.impl.BaseIterable<Integer, Null> {
        private final Finite source = new Finite(true);
        private final RuntimeException failure;
        private final int failureIndex;
        final List<Object> delivered = new ArrayList<>();
        private int reads;

        InspectedFinite(RuntimeException failure, int failureIndex) {
            super(INPUT, NULL);
            this.failure = failure;
            this.failureIndex = failureIndex;
        }

        @Override public Iterator<Integer> iterator() {
            var cursor = source.iterator();
            return () -> {
                if (reads++ == failureIndex) {
                    if (failure != null) throw failure;
                    throw new AssertionError("pulled after the decisive value");
                }
                var item = cursor.next();
                if (item != finished_.get_()) delivered.add(item);
                return item;
            };
        }

        void checkReads(int requested, long deliveredReads) {
            check(source.acquisitions() == 1 && reads == requested && source.pulls() == deliveredReads, "mapped pull counts");
        }
    }

    private static final class Guarded extends ceylon.language.impl.BaseIterable<Boolean, Null> {
        private final boolean exhausted;
        private final boolean[] flags;
        private final List<java.lang.Integer> pulls = new ArrayList<>();

        Guarded(boolean exhausted, boolean... flags) {
            super(BOOLEAN, NULL);
            this.exhausted = exhausted;
            this.flags = flags;
        }

        @Override public Iterator<Boolean> iterator() {
            int cursor = pulls.size();
            pulls.add(0);
            return () -> {
                int index = pulls.get(cursor);
                pulls.set(cursor, index + 1);
                if (index < flags.length) return Boolean.instance(flags[index]);
                check(exhausted && index == flags.length, "extra pull after the decisive value or exhaustion");
                return finished_.get_();
            };
        }

        void checkPulls(java.lang.Integer... expected) {
            check(pulls.equals(List.of(expected)), "one iterator and exact pulls per call");
        }
    }

    private static void check(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }
}
