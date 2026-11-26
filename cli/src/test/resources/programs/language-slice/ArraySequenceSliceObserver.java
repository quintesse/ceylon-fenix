import ceylon.language.Array;
import ceylon.language.ArraySequence;
import ceylon.language.Integer;
import ceylon.language.Null;
import ceylon.language.Sequence;
import ceylon.language.Sequential;
import ceylon.language.empty_;
import ceylon.language.finished_;
import java.nio.file.Path;
import java.util.Objects;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import org.eclipse.ceylon.fenix.runtime.ArraySequenceSlices;
import producer.Finite;
import producer.SliceReader;

final class ArraySequenceSliceObserver {
    private static final Integer NINE = Integer.instance(9);
    private static final Integer ELEVEN = Integer.instance(11);

    static void verify(Path runtime, Path observer, Path producer) throws Exception {
        CategoryObserver.origin(ArraySequenceSliceObserver.class, observer);
        CategoryObserver.origin(SliceReader.class, producer);
        CategoryObserver.origin(ArraySequenceSlices.class, runtime);

        var finite = new Finite(true);
        var sequence = nonempty(finite.collectOffset(8));
        var backing = backing(sequence);
        var descriptor = sequence.$getType$().arguments().getFirst();
        var reader = new SliceReader();

        var full = verifyCopy(runtime, reader.measure(sequence, 0, 3), backing, descriptor, NINE, null, ELEVEN);
        verifyCopy(runtime, reader.measure(sequence, -2, 20), backing, descriptor, NINE, null, ELEVEN);
        verifyCopy(runtime, reader.measure(sequence, 1, 2), backing, descriptor, null, ELEVEN);
        verifyCopy(runtime, reader.measure(sequence, 1, 1), backing, descriptor, (Integer) null);
        verifyCopy(runtime, reader.measure(sequence, -1, 3), backing, descriptor, NINE, null);
        verifyCopy(runtime, reader.spanFrom(sequence, 1), backing, descriptor, null, ELEVEN);
        verifyCopy(runtime, reader.spanTo(sequence, 1), backing, descriptor, NINE, null);
        verifyCopy(runtime, reader.spanFrom(sequence, 2), backing, descriptor, ELEVEN);
        verifyCopy(runtime, reader.spanTo(sequence, 0), backing, descriptor, NINE);

        for (long from : new long[] {0, Long.MIN_VALUE}) check(reader.spanFrom(sequence, from) == sequence, "full suffix identity");
        for (long to : new long[] {2, Long.MAX_VALUE}) check(reader.spanTo(sequence, to) == sequence, "full prefix identity");
        for (long from : new long[] {3, Long.MAX_VALUE}) empty(reader.spanFrom(sequence, from));
        for (long to : new long[] {-1, Long.MIN_VALUE}) empty(reader.spanTo(sequence, to));
        for (long[] bounds : new long[][] {{0, 0}, {2, -1}, {8, 2}, {-1, 1}, {Long.MIN_VALUE, 3}, {1, Long.MAX_VALUE}})
            empty(reader.measure(sequence, bounds[0], bounds[1]));

        var other = (Sequence<Integer>) sequence.getRest();
        check(other instanceof Sequence.Subsequence<?> && reader.spanFrom(other, 1) == other
                && reader.spanTo(other, 0) == other && reader.measure(other, 0, 1) == other,
                "another Sequence implementation follows the source fallback");

        var reverseDescriptor = TypeDescriptor.union(TypeDescriptor.klass(Null.class), TypeDescriptor.klass(Integer.class));
        var reverseBacking = new Array<>(reverseDescriptor, new Finite(true));
        var reversedUnion = new ArraySequence<>(reverseDescriptor, reverseBacking);
        verifyCopy(runtime, reader.measure(reversedUnion, 0, 2), reverseBacking, reverseDescriptor, Integer.instance(1), null);
        verifyCopy(runtime, reader.spanFrom(reversedUnion, 1), reverseBacking, reverseDescriptor, null, Integer.instance(3));
        verifyCopy(runtime, reader.spanTo(reversedUnion, 1), reverseBacking, reverseDescriptor, Integer.instance(1), null);

        var descending = backing.span(Integer.instance(2), Integer.instance(0));
        check(descending.$getType$().arguments().getFirst() == descriptor && descending.toArray() != backing.toArray()
                && descending.getSize() == 3 && ELEVEN.equals(descending.getFromFirst(0))
                && descending.getFromFirst(1) == null && NINE.equals(descending.getFromFirst(2)), "native descending copy");
        var nativeEmpty = backing.measure(Integer.instance(1), Long.MAX_VALUE);
        check(nativeEmpty.getEmpty() && nativeEmpty.toArray().getClass() == Object[].class
                && nativeEmpty.$getType$().arguments().getFirst() == descriptor, "native empty sentinel storage");

        backing.set(0, Integer.instance(77));
        check(Integer.instance(77).equals(sequence.getFromFirst(0)) && NINE.equals(full.getFromFirst(0)),
                "the full measured copy survives a write to the original native backing");
        check(finite.acquisitions() == 1 && finite.pulls() == 4 && finite.mapped() == 3 && finite.nulls() == 1,
                "slices and replay have no effects on the original collect source and callback");
    }

    private static ArraySequence<Integer> verifyCopy(Path runtime, Sequential<?> result, Array<Integer> original,
            TypeDescriptor descriptor, Integer... expected) throws Exception {
        var sequence = nonempty(result);
        var copy = backing(sequence);
        CategoryObserver.origin(sequence.getClass(), runtime);
        CategoryObserver.origin(copy.getClass(), runtime);
        check(copy != original && copy.toArray() != original.toArray() && copy.toArray().getClass() == Integer[].class
                && copy.$getType$().arguments().getFirst() == descriptor
                && sequence.$getType$().arguments().getFirst() == descriptor
                && sequence.getSize() == expected.length, "independent nullable Integer storage and preserved descriptor");
        var first = sequence.iterator();
        var second = sequence.iterator();
        check(first != second, "fresh cursors");
        for (var cursor : java.util.List.of(first, second)) {
            for (int i = 0; i < expected.length; i++) {
                check(Objects.equals(expected[i], sequence.getFromFirst(i)), "indexed slice order");
                check(Objects.equals(expected[i], cursor.next()), "slice replay order");
            }
            check(cursor.next() == finished_.get_() && cursor.next() == finished_.get_(), "repeated canonical Finished");
        }
        return sequence;
    }

    private static void empty(Sequential<?> result) {
        check(result == empty_.get_(), "canonical Empty");
    }

    @SuppressWarnings("unchecked")
    private static ArraySequence<Integer> nonempty(Sequential<?> result) {
        check(result instanceof ArraySequence<?>, "published ArraySequence");
        return (ArraySequence<Integer>) result;
    }

    @SuppressWarnings("unchecked")
    private static Array<Integer> backing(ArraySequence<Integer> sequence) throws Exception {
        var field = ArraySequence.class.getDeclaredField("array");
        field.setAccessible(true);
        return (Array<Integer>) field.get(sequence);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
