import ceylon.language.Array;
import ceylon.language.ArraySequence;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.List;
import ceylon.language.Null;
import ceylon.language.Sequence;
import ceylon.language.Sequential;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterator;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.Finite;

final class NullableArrayObserver {
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(Integer.class);
    private static final TypeDescriptor NULL = TypeDescriptor.klass(Null.class);
    private static final TypeDescriptor ELEMENT = TypeDescriptor.union(INTEGER, NULL);
    private static final Integer ONE = Integer.instance(1);
    private static final Integer THREE = Integer.instance(3);
    private static final Integer NINE = Integer.instance(9);

    private NullableArrayObserver() {}

    static void verify(Path runtime, Path observer) throws Exception {
        CategoryObserver.origin(NullableArrayObserver.class, observer);
        for (var owner : new Class<?>[] {Array.class, List.class, Sequential.class, Sequence.class, ArraySequence.class,
                Sequence.Subsequence.class, TypeDescriptor.class, Integer.class,
                BaseIterator.class, ceylon.language.List$impl.class}) {
            CategoryObserver.origin(owner, runtime);
        }

        var producer = new Guarded(false, ONE, null, THREE);
        var array = new Array<Integer>(ELEMENT, producer);
        producer.checkVisits(4);
        check(!array.getEmpty() && array.getSize() == 3, "native size and empty");
        check(array.toArray().getClass() == Integer[].class, "boxed JVM component");
        check(array.$getType$().getKlass() == Array.class && array.$getType$().arguments().getFirst() == ELEMENT,
                "exact reified argument");
        check(array.getFromFirst(Long.MIN_VALUE) == null && array.getFromFirst(1) == null
                && array.getFromFirst(3) == null && array.getFromFirst(Long.MAX_VALUE) == null, "null and indexed bounds");
        var arrayCursor = array.iterator();
        CategoryObserver.origin(arrayCursor.getClass(), runtime);
        check(arrayCursor instanceof BaseIterator<?> && arrayCursor.next() == ONE && arrayCursor.next() == null
                && arrayCursor.next() == THREE, "native iterator preserves all positions");
        exhausted(arrayCursor);

        List<Integer> list = array;
        List<Integer> tail = list.getRest();
        List<Integer> singletonTail = tail.getRest();
        var cursor = tail.iterator();
        var snapshot = nonempty(array.sequence());
        var snapshotTail = nonempty(snapshot.getRest());
        var snapshotCursor = snapshotTail.iterator();
        check(array.getFirst() == ONE, "native first before mutation");
        CategoryObserver.origin(tail.getClass(), runtime);
        CategoryObserver.origin(singletonTail.getClass(), runtime);
        CategoryObserver.origin(cursor.getClass(), runtime);
        check(tail.getSize() == 2 && tail.getFromFirst(0) == null && tail.getFromFirst(1) == THREE
                && tail.getFromFirst(-1) == null && tail.getFromFirst(2) == null, "relative tail indices");
        check(singletonTail.getSize() == 1 && singletonTail.getFromFirst(0) == THREE, "nested singleton tail");
        check(array.set(0, null) == null && array.getFirst() == null
                && array.set(2, NINE) == null && array.getFromFirst(2) == NINE
                && tail.getFromFirst(1) == NINE && singletonTail.getFromFirst(0) == NINE, "both tails see the mutation");
        check(cursor.next() == null && cursor.next() == NINE, "existing cursor reads current elements");
        exhausted(cursor);
        var fresh = tail.iterator();
        check(fresh != cursor && fresh.next() == null && fresh.next() == NINE, "fresh cursor starts at the tail's first position");
        exhausted(fresh);
        check((Object) singletonTail.getRest() == empty_.get_(), "singleton tail returns canonical Empty");
        verifySnapshot(array, snapshot, snapshotTail, snapshotCursor, runtime);
        producer.checkVisits(4);

        var empty = new Array<Integer>(ELEMENT, new Guarded(false));
        var singleton = new Array<Integer>(ELEMENT, new Guarded(false, ONE));
        check(empty.getEmpty() && empty.getSize() == 0 && (Object) empty.getRest() == empty_.get_(), "empty Array tail");
        check((Object) singleton.getRest() == empty_.get_(), "singleton Array tail");
        check(empty.getFirst() == null && (Object) empty.sequence() == empty_.get_(), "empty Array snapshot");
        rejects(() -> new ArraySequence<>(ELEMENT, empty), "!array.empty");
        exhausted(empty.iterator());

        var sized = new GuardedList(THREE, null, ONE);
        var reversed = TypeDescriptor.union(NULL, INTEGER);
        var fromList = new Array<Integer>(reversed, sized);
        sized.checkVisits(3);
        check(sized.sizeReads == 1 && fromList.getSize() == 3 && fromList.getFromFirst(0) == THREE
                && fromList.getFromFirst(1) == null && fromList.getFromFirst(2) == ONE, "sized List constructor route");
        check(fromList.$getType$().arguments().getFirst() == reversed && fromList.toArray().getClass() == Integer[].class,
                "reverse union preserves its descriptor and storage");
        var copy = new Array<Integer>(ELEMENT, fromList);
        fromList.set(0, null);
        var reversedSnapshot = nonempty(fromList.sequence());
        var reversedTail = nonempty(reversedSnapshot.getRest());
        fromList.set(0, NINE);
        fromList.set(2, null);
        check(copy.toArray() != fromList.toArray() && copy.getFromFirst(0) == THREE
                && copy.getFromFirst(1) == null && copy.getFromFirst(2) == ONE, "Array constructor copies reference storage");
        check(reversedSnapshot.getFirst() == null && reversedSnapshot.getFromFirst(2) == ONE
                && reversedSnapshot.$getType$().arguments().getFirst() == reversed
                && reversedTail.$getType$().arguments().getFirst() == reversed,
                "nullable first and tails preserve the reverse-order union descriptor");
        var nonnull = new ArraySequence<>(INTEGER, array);
        rejects(nonnull::getFirst, "is Element null");
        rejects(nonempty(nonnull.getRest())::getFirst, "is Element null");
        verifyTraversal(runtime);

        var good = new Guarded(false, ONE, THREE);
        var unboxed = new Array<Integer>(INTEGER, good);
        good.checkVisits(3);
        check(unboxed.toArray().getClass() == long[].class && ((long[]) unboxed.toArray())[1] == 3,
                "nonnull Integer uses the original primitive constructor branch");
        var unsupported = new Guarded(false, ONE);
        try {
            new Array<Integer>(TypeDescriptor.klass(ceylon.language.String.class), unsupported);
            throw new AssertionError("accepted an unsupported element descriptor");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains("Integer|Null") && unsupported.opened == 0, "descriptor rejection before traversal");
        }
        badWrite(array, -1, "array index -1 may not be negative");
        badWrite(array, 3, "array index 3 must be less than size of array 3");
        check(array.getFromFirst(2) == NINE, "failed writes preserve the array");

        var nonnullable = new ceylon.language.List$impl<Integer>(INTEGER, array).getRest().iterator();
        try {
            nonnullable.next();
            throw new AssertionError("the checked outer getElement assertion accepted null for non-null Integer");
        } catch (ceylon.language.AssertionError expected) {
            check(expected.getMessage().contains("is Element null") && expected.getMessage().contains("ceylon.language::Integer"),
                    "checked List null assertion");
        }
        check(nonnullable.next() == NINE, "assertion follows the original postincrement");
        exhausted(nonnullable);
    }

    static void verifyIterableSequence(Path runtime, Path producer) throws Exception {
        CategoryObserver.origin(Finite.class, producer);
        CategoryObserver.origin(Class.forName("producer.FiniteCursor"), producer);
        var probe = ArraySequence.class.getDeclaredField("array");
        probe.setAccessible(true);
        for (var element : new TypeDescriptor[] {ELEMENT, TypeDescriptor.union(NULL, INTEGER)}) {
            var source = new Finite(true);
            var materialized = materialize(element, source);
            visits(source, 1, 4);
            check(materialized instanceof ArraySequence<?>, "default returns the published ArraySequence");
            var sequence = (ArraySequence<Integer>) materialized;
            CategoryObserver.origin(sequence.getClass(), runtime);
            var backing = (Array<?>) probe.get(sequence);
            CategoryObserver.origin(backing.getClass(), runtime);
            check(backing.toArray().getClass() == Integer[].class && backing.getSize() == 3
                    && backing.$getType$().arguments().getFirst() == element
                    && sequence.$getType$().arguments().getFirst() == element, "materialized storage and element descriptor");
            check(sequence.getSize() == 3 && sequence.getFromFirst(0).longValue() == 1
                    && sequence.getFromFirst(1) == null && sequence.getFromFirst(2).longValue() == 3, "indexed result");
            var first = sequence.iterator();
            var second = sequence.iterator();
            CategoryObserver.origin(first.getClass(), runtime);
            check(first != second, "fresh result cursors");
            for (var cursor : java.util.List.of(first, second)) {
                check(cursor.next() instanceof Integer one && one.longValue() == 1 && cursor.next() == null
                        && cursor.next() instanceof Integer three && three.longValue() == 3, "materialized traversal");
                exhausted(cursor);
            }
            visits(source, 1, 4);
        }

        var source = new Finite(false);
        var materialized = materialize(ELEMENT, source);
        visits(source, 1, 1);
        check((Object) materialized == empty_.get_(), "default returns canonical Empty");
        var cursor = materialized.iterator();
        CategoryObserver.origin(cursor.getClass(), runtime);
        exhausted(cursor);
        visits(source, 1, 1);

        var nonnullEmpty = new Finite(false);
        check((Object) materialize(INTEGER, nonnullEmpty) == empty_.get_(), "nonnull Integer materialization admits an empty producer");
        visits(nonnullEmpty, 1, 1);
        try {
            materialize(TypeDescriptor.klass(ceylon.language.String.class), source);
            throw new AssertionError("unsupported descriptor accepted by the default binding");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains("Integer|Null"), "native Array descriptor validation");
        }
        visits(source, 1, 1);
    }

    private static Sequential<Integer> materialize(TypeDescriptor element, Finite source) {
        return Iterable.$sequence$default(element, source);
    }

    private static void visits(Finite source, long acquisitions, long pulls) {
        check(source.acquisitions() == acquisitions && source.pulls() == pulls, "Ceylon producer acquisitions and pulls");
    }

    private static void verifySnapshot(Array<Integer> original, Sequence<Integer> snapshot, Sequence<Integer> tail,
                                       Iterator<Integer> opened, Path runtime) throws Exception {
        CategoryObserver.origin(opened.getClass(), runtime);
        check(snapshot instanceof ArraySequence<?> && tail instanceof Sequence.Subsequence<?>
                && snapshot.$getType$().getKlass() == ArraySequence.class
                && tail.$getType$().getKlass() == Sequence.Subsequence.class
                && snapshot.$getType$().arguments().getFirst() == ELEMENT
                && tail.$getType$().arguments().getFirst() == ELEMENT, "published root and view owners retain the descriptor");
        var backingField = ArraySequence.class.getDeclaredField("array");
        backingField.setAccessible(true);
        var backing = (Array<?>) backingField.get(snapshot);
        check(backing != original && backing.toArray() != original.toArray() && backing.toArray().getClass() == Integer[].class
                && backing.$getType$().arguments().getFirst() == ELEMENT, "snapshot retains boxed storage and array descriptor");

        check(snapshot.getSize() == 3 && snapshot.getLastIndex() == 2 && snapshot.getFirst() == ONE
                && snapshot.getFromFirst(0) == ONE && snapshot.getFromFirst(1) == null && snapshot.getFromFirst(2) == THREE,
                "snapshot preserves the original values");
        bounds(snapshot);
        var root = snapshot.iterator();
        check(root.next() == ONE && root.next() == null && root.next() == THREE, "snapshot iteration order");
        exhausted(root);

        check(tail.getSize() == 2 && tail.getLastIndex() == 1 && tail.getFirst() == null
                && tail.getFromFirst(0) == null && tail.getFromFirst(1) == THREE, "checked relative view reads");
        bounds(tail);
        List<Integer> throughList = snapshot;
        Sequential<Integer> throughSequential = snapshot;
        check(throughList.getRest() instanceof Sequence.Subsequence<?> && throughSequential.getRest().getSize() == 2,
                "both published rest slots dispatch to the checked view");
        var fresh = tail.iterator();
        check(fresh != opened && opened.next() == null && opened.next() == THREE && fresh.next() == null && fresh.next() == THREE,
                "existing and fresh cursors preserve snapshot values");
        exhausted(opened);
        exhausted(fresh);
        var nested = nonempty(tail.getRest());
        var last = nested.iterator();
        check(nested.getSize() == 1 && nested.getFirst() == THREE && nested.$getType$().arguments().getFirst() == ELEMENT
                && nested.getFromFirst(0) == THREE && (Object) nested.getRest() == empty_.get_() && last.next() == THREE,
                "nested view skips null, keeps its descriptor, and has a canonical empty tail");
        bounds(nested);
        exhausted(last);
    }

    private static void verifyTraversal(Path runtime) throws Exception {
        var producer = new Guarded(true, ONE, null, THREE);
        var taken = producer.take(2);
        var skipped = taken.skip(1);
        CategoryObserver.origin(taken.getClass(), runtime);
        CategoryObserver.origin(skipped.getClass(), runtime);
        check(producer.opened == 0 && producer.reads == 0 && producer.skip(0) == producer
                && producer.skip(Long.MIN_VALUE) == producer && (Object) producer.take(Long.MIN_VALUE) == empty_.get_(),
                "slice wrappers and nonpositive branches");
        var cursor = skipped.iterator();
        producer.checkVisits(1);
        check(cursor.next() == null, "take and skip preserve a yielded null");
        exhausted(cursor);
        producer.checkVisits(2);

        var shortInput = new Guarded(false, (Integer) null);
        shortInput.skip(10).iterator();
        shortInput.checkVisits(2);

        var outer = new ArraySequence<>(ELEMENT, new Array<Integer>(ELEMENT, new Guarded(false, ONE)));
        var constructor = Sequence.Subsequence.class.getDeclaredConstructor(Sequence.class, long.class, long.class);
        constructor.setAccessible(true);
        for (long[] positions : new long[][] {{-1, -1}, {0, -1}, {1, 0}}) {
            var from = positions[0];
            var to = positions[1];
            try {
                constructor.newInstance(outer, from, to);
                throw new AssertionError("invalid Subsequence bounds accepted");
            } catch (java.lang.reflect.InvocationTargetException expected) {
                var condition = from < 0 ? "from>=0" : to < 0 ? "to>=0" : "from<=to";
                check(expected.getCause() instanceof ceylon.language.AssertionError
                        && expected.getCause().getMessage().contains("\tviolated " + condition), "Subsequence bound assertion order");
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static Sequence<Integer> nonempty(Sequential<? extends Integer> result) {
        return (Sequence<Integer>) result;
    }

    private static void bounds(List<Integer> sequence) {
        check(sequence.getFromFirst(-1) == null && sequence.getFromFirst(Long.MIN_VALUE) == null
                && sequence.getFromFirst(sequence.getSize()) == null && sequence.getFromFirst(Long.MAX_VALUE) == null,
                "sequence read is bounded before index translation");
    }

    private static void rejects(Runnable operation, String condition) {
        try {
            operation.run();
            throw new AssertionError("checked assertion accepted invalid input");
        } catch (ceylon.language.AssertionError expected) {
            check(expected.getMessage().contains("violated " + condition), "checked sequence assertion");
        }
    }

    private static void exhausted(Iterator<? extends Integer> cursor) {
        check(cursor.next() == finished_.get_() && cursor.next() == finished_.get_(), "repeated canonical Finished");
    }

    private static void badWrite(Array<Integer> array, long index, String message) {
        try {
            array.set(index, NINE);
            throw new AssertionError("invalid array index accepted: " + index);
        } catch (ceylon.language.AssertionError expected) {
            check(expected.getMessage().equals(message), "original native set assertion");
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static class Guarded implements Iterable<Integer, Null> {
        private final boolean sized;
        final Integer[] values;
        private int opened;
        private int reads;

        Guarded(boolean sized, Integer... values) {
            this.sized = sized;
            this.values = values;
        }

        @Override public Iterator<Integer> iterator() {
            check(++opened == 1, "opened more than one input iterator");
            return () -> {
                int index = reads++;
                if (index < values.length) return values[index];
                check(!sized && index == values.length, "read beyond the input contract");
                return finished_.get_();
            };
        }

        void checkVisits(int expectedReads) {
            check(opened == 1 && reads == expectedReads, "wrong producer open or read count");
        }
    }

    private static final class GuardedList extends Guarded implements List<Integer> {
        private int sizeReads;

        GuardedList(Integer... values) {
            super(true, values);
        }

        @Override public long getSize() {
            sizeReads++;
            return values.length;
        }

        @Override public List<Integer> getRest() { throw new AssertionError("unexpected tail read"); }
        @Override public Integer getFromFirst(long index) { throw new AssertionError("unexpected indexed read"); }
    }
}
