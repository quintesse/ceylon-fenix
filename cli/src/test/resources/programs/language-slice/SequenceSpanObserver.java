import ceylon.language.Array;
import ceylon.language.ArraySequence;
import ceylon.language.Integer;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Sequential;
import ceylon.language.empty_;
import ceylon.language.finished_;
import java.nio.file.Path;
import java.util.Objects;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import org.eclipse.ceylon.fenix.runtime.SequenceSpans;
import producer.Finite;
import producer.SpanReader;

final class SequenceSpanObserver {
    private static final Integer ONE = Integer.instance(1);
    private static final Integer THREE = Integer.instance(3);
    private static final Integer FOUR = Integer.instance(4);
    private static final Integer FIVE = Integer.instance(5);

    static void verify(Path runtime, Path observer, Path producer) throws Exception {
        CategoryObserver.origin(SequenceSpanObserver.class, observer);
        CategoryObserver.origin(SpanReader.class, producer);
        CategoryObserver.origin(SequenceSpans.class, runtime);

        var reader = new SpanReader();
        var finite = new Finite(true);
        var root = arraySequence(finite.collectOffset(8));
        var type = root.$getType$().arguments().getFirst();
        var backing = backing(root);
        var nine = Integer.instance(9);
        var eleven = Integer.instance(11);
        var copy = copied(runtime, reader.rootSpan(root, 0, 2), type, nine, null, eleven);
        check(copy != root && backing(copy).toArray() != backing.toArray(), "full ArraySequence span copies");
        copied(runtime, reader.rootSpan(root, 2, 0), type, eleven, null, nine);
        copied(runtime, reader.rootSpan(root, 1, 2), type, null, eleven);
        copied(runtime, reader.rootSpan(root, -9, 1), type, nine, null);
        copied(runtime, reader.reverseSpan(root, 0, 1), type, eleven, null);
        copied(runtime, reader.reverseSpan(root, 2, 1), type, nine, null);
        copied(runtime, reader.reverseSpan(root, Long.MIN_VALUE, 0), type, nine, null, eleven);
        copied(runtime, reader.restSpan(root, 1, 0), type, eleven, null);
        empty(reader.rootSpan(root, 3, 7));
        empty(reader.rootSpan(root, -1, -2));

        var reversed = (SequenceSpans<?>) reader.reversedView(root);
        CategoryObserver.origin(reversed.getClass(), runtime);
        check(reversed.getClass().getName().equals("ceylon.language.Sequence$Reverse")
                && reversed.getReversed() == root && reader.doubleReverse(root) == root, "original outer after two reversals");
        check(eleven.equals(reversed.getFirst()) && nine.equals(reversed.getLast()), "view swaps first and last");
        verifyResult(reversed, type, eleven, null, nine);
        backing.set(0, Integer.instance(77));
        check(nine.equals(copy.getFromFirst(0)) && Integer.instance(77).equals(reversed.getLast()),
                "span copy is isolated and reversed view reads the original");
        check(finite.acquisitions() == 1 && finite.pulls() == 4 && finite.mapped() == 3 && finite.nulls() == 1,
                "slicing and replay preserve original producer and callback counts");

        var reversedUnion = TypeDescriptor.union(TypeDescriptor.klass(Null.class), TypeDescriptor.klass(Integer.class));
        var wide = new ArraySequence<>(reversedUnion, new Array<>(reversedUnion, items(ONE, null, THREE, FOUR, FIVE)));
        copied(runtime, reader.nestedSpan(wide, 0, 1), reversedUnion, null, THREE);
        copied(runtime, reader.nestedSpan(wide, 4, 6), reversedUnion, FIVE, FOUR);
        copied(runtime, reader.nestedSpan(wide, -5, -4), reversedUnion, (Integer) null, ONE);
        copied(runtime, reader.nestedSpan(wide, Long.MAX_VALUE, Long.MAX_VALUE), reversedUnion, (Integer) null, ONE);
        copied(runtime, reader.reversedSublist(wide, 0, 1), reversedUnion, FOUR, THREE);
        copied(runtime, reader.reversedSublist(wide, 2, 2), reversedUnion, (Integer) null);
        var view = (SequenceSpans<Integer>) wide.sublist(0, 1);
        CategoryObserver.origin(view.getClass(), runtime);
        check(view.getLast() == null && view.getReversed().getFirst() == null, "nullable Subsequence last is data");
        var single = new ArraySequence<>(reversedUnion, new Array<>(reversedUnion, items((Integer) null)));
        check(single.getLast() == null && single.getReversed().getFirst() == null, "nullable native Array last is data");
        empty(reader.restSpan(single, 0, 1));
        empty(reader.nestedSpan(wide, -3, 2).getRest().getRest().getRest());
        check(reader.rootSpan(view, 0, 0) == view, "an unproved non-ArraySequence argument uses the source fallback");

        verifyDefault(runtime, observer, reversedUnion);
    }

    private static void verifyDefault(Path runtime, Path observer, TypeDescriptor type) throws Exception {
        var witness = new DefaultWitness(type);
        CategoryObserver.origin(witness.getClass(), observer);
        check(witness.getClass().getMethod("span", long.class, long.class).getDeclaringClass() == SequenceSpans.class,
                "observer inherits the shipped checked span default");
        empty(witness.span(9, 10));
        copied(runtime, witness.span(4, 7), type, FIVE);
        empty(witness.span(9, 5));
        check(witness.span(-4, 9) == witness, "default full forward returns this");
        var reverse = (SequenceSpans<?>) witness.span(8, -3);
        CategoryObserver.origin(reverse.getClass(), runtime);
        check(reverse.getReversed() == witness && FIVE.equals(reverse.getFirst()) && ONE.equals(reverse.getLast()),
                "default full descending returns original checked reversed view");
        verifyResult(reverse, type, FIVE, FOUR, THREE, null, ONE);

        var ascending = copied(runtime, witness.span(1, 3), type, null, THREE, FOUR);
        var descending = copied(runtime, witness.span(3, 1), type, FOUR, THREE, null);
        witness.values[1] = Integer.instance(88);
        check(ascending.getFromFirst(0) == null && descending.getFromFirst(2) == null
                && Integer.instance(88).equals(reverse.getFromFirst(3)), "default partial arrays are independent copies");

        var cursor = reverse.iterator();
        check(FIVE.equals(cursor.next()) && FOUR.equals(cursor.next()), "cursor reaches the failing read");
        witness.failAt = 2;
        try {
            cursor.next();
            throw new AssertionError("failed outer read was swallowed");
        } catch (IllegalStateException expected) {
            check(expected == witness.failure, "original failing read");
        }
        check(Integer.instance(88).equals(cursor.next()) && ONE.equals(cursor.next()) && cursor.next() == finished_.get_(),
                "the cursor decrements before invoking the checked outer read");
    }

    private static ArraySequence<Integer> copied(Path runtime, Sequential<?> result, TypeDescriptor type, Integer... expected)
            throws Exception {
        var copy = arraySequence(result);
        var storage = backing(copy);
        CategoryObserver.origin(copy.getClass(), runtime);
        CategoryObserver.origin(storage.getClass(), runtime);
        check(storage.$getType$().arguments().getFirst() == type && storage.toArray().getClass() == Integer[].class,
                "native nullable reference storage");
        verifyResult(copy, type, expected);
        return copy;
    }

    private static void verifyResult(Sequential<?> result, TypeDescriptor type, Integer... expected) {
        check(((ReifiedType) result).$getType$().arguments().getFirst() == type
                && result.getSize() == expected.length, "exact view descriptor and length");
        var first = result.iterator();
        var second = result.iterator();
        check(first != second, "fresh cursors");
        for (var cursor : java.util.List.of(first, second)) {
            for (int index = 0; index < expected.length; index++)
                check(Objects.equals(result.getFromFirst(index), expected[index]) && Objects.equals(cursor.next(), expected[index]),
                        "indexed and cursor traversal agree");
            check(cursor.next() == finished_.get_() && cursor.next() == finished_.get_(), "canonical Finished remains exhausted");
        }
    }

    private static ceylon.language.Iterable<Integer, Null> items(Integer... values) {
        return () -> new Iterator<>() {
            private int index;
            @Override public Object next() { return index < values.length ? values[index++] : finished_.get_(); }
        };
    }

    @SuppressWarnings("unchecked")
    private static ArraySequence<Integer> arraySequence(Sequential<?> result) {
        check(result instanceof ArraySequence<?>, "published ArraySequence");
        return (ArraySequence<Integer>) result;
    }

    @SuppressWarnings("unchecked")
    private static Array<Integer> backing(ArraySequence<Integer> sequence) throws Exception {
        var field = ArraySequence.class.getDeclaredField("array");
        field.setAccessible(true);
        return (Array<Integer>) field.get(sequence);
    }

    private static void empty(Sequential<?> result) { check(result == empty_.get_(), "canonical Empty"); }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static final class DefaultWitness implements SequenceSpans<Integer> {
        final Integer[] values = {ONE, null, THREE, FOUR, FIVE};
        final TypeDescriptor type;
        int failAt = -1;
        final IllegalStateException failure = new IllegalStateException("witness read");

        DefaultWitness(TypeDescriptor type) { this.type = type; }
        @Override public long getSize() { return values.length; }
        @Override public Integer getFirst() { return values[0]; }
        @Override public Integer getLast() { return values[values.length - 1]; }
        @Override public Integer getFromFirst(long index) {
            if (index == failAt && failAt >= 0) throw failure;
            return 0 <= index && index < values.length ? values[(int) index] : null;
        }
        @Override @SuppressWarnings("unchecked")
        public Iterator<Integer> iterator() {
            // List's cursor is invariant, and all items here come from the same Integer list.
            return (Iterator<Integer>) items(values).iterator();
        }
        @Override public TypeDescriptor $getType$() { return TypeDescriptor.klass(SequenceSpans.class, type); }
    }
}
