import ceylon.language.Array;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.List;
import ceylon.language.Null;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterator;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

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
        for (var owner : new Class<?>[] {Array.class, List.class, TypeDescriptor.class, Integer.class,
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
        CategoryObserver.origin(tail.getClass(), runtime);
        CategoryObserver.origin(singletonTail.getClass(), runtime);
        CategoryObserver.origin(cursor.getClass(), runtime);
        check(tail.getSize() == 2 && tail.getFromFirst(0) == null && tail.getFromFirst(1) == THREE
                && tail.getFromFirst(-1) == null && tail.getFromFirst(2) == null, "relative tail indices");
        check(singletonTail.getSize() == 1 && singletonTail.getFromFirst(0) == THREE, "nested singleton tail");
        check(array.set(2, NINE) == null && array.getFromFirst(2) == NINE
                && tail.getFromFirst(1) == NINE && singletonTail.getFromFirst(0) == NINE, "both tails see the mutation");
        check(cursor.next() == null && cursor.next() == NINE, "existing cursor reads current elements");
        exhausted(cursor);
        var fresh = tail.iterator();
        check(fresh != cursor && fresh.next() == null && fresh.next() == NINE, "fresh cursor starts at the tail's first position");
        exhausted(fresh);
        check((Object) singletonTail.getRest() == empty_.get_(), "singleton tail returns canonical Empty");

        var empty = new Array<Integer>(ELEMENT, new Guarded(false));
        var singleton = new Array<Integer>(ELEMENT, new Guarded(false, ONE));
        check(empty.getEmpty() && empty.getSize() == 0 && (Object) empty.getRest() == empty_.get_(), "empty Array tail");
        check((Object) singleton.getRest() == empty_.get_(), "singleton Array tail");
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
        fromList.set(0, NINE);
        fromList.set(2, null);
        check(copy.toArray() != fromList.toArray() && copy.getFromFirst(0) == THREE
                && copy.getFromFirst(1) == null && copy.getFromFirst(2) == ONE, "Array constructor copies reference storage");

        var unsupported = new Guarded(false, ONE);
        try {
            new Array<Integer>(INTEGER, unsupported);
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

    private static void exhausted(Iterator<Integer> cursor) {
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
