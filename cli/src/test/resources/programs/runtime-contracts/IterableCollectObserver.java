import ceylon.language.Array;
import ceylon.language.ArraySequence;
import ceylon.language.Callable;
import ceylon.language.Empty;
import ceylon.language.Integer;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.Sequential;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import ceylon.language.finished_;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.Finite;
import producer.OwnCollect;

@SuppressWarnings("unchecked")
final class IterableCollectObserver {
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(Integer.class);
    private static final TypeDescriptor NULL = TypeDescriptor.klass(Null.class);
    private static final TypeDescriptor ELEMENT = TypeDescriptor.union(INTEGER, NULL);

    static void verify(Path runtime, Path observer, Path producer) throws Exception {
        CategoryObserver.origin(IterableCollectObserver.class, observer);
        CategoryObserver.origin(Finite.class, producer);
        CategoryObserver.origin(OwnCollect.class, producer);
        CategoryObserver.origin(AbstractCallable.class, runtime);
        check(new OwnCollect().sameName() == 102, "user collect dispatch");
        verifyCallableDescriptor(producer);

        var source = new Finite(true);
        var sequence = source.collectOffset(8);
        check(source.acquisitions() == 1 && source.pulls() == 4 && source.mapped() == 3 && source.nulls() == 1,
                "all input and callback effects completed before return");
        var actual = ((TypeDescriptor.Generic) ((ReifiedType) sequence).$getType$()).getTypeArgument(0);
        check(actual.equals(ELEMENT), "the generated caller supplied Integer|Null");
        verifySequence(runtime, sequence, actual, Integer.instance(9), null, Integer.instance(11));
        check(source.acquisitions() == 1 && source.pulls() == 4 && source.mapped() == 3 && source.nulls() == 1,
                "replay had no source or callback effects");

        var emptySource = new Finite(false);
        var empty = emptySource.collectOffset(8);
        check(empty == empty_.get_() && emptySource.acquisitions() == 1 && emptySource.pulls() == 1
                && emptySource.mapped() == 0 && emptySource.nulls() == 0, "empty input returns canonical Empty");
        finished(empty.iterator());

        var failureSource = new Finite(true);
        var failure = new IllegalStateException("fail on the interior element");
        var aborting = new AbstractCallable<Integer>(ELEMENT, arguments(ELEMENT), "Integer?(Integer?)", (short)-1) {
            private int calls;

            @Override public Integer $call$(Object element) {
                if (++calls == 1 && element instanceof Integer first && first.longValue() == 1) return first;
                check(calls == 2 && element == null, "exception callback received the original prefix");
                throw failure;
            }
        };
        try {
            failureSource.collectUsing(aborting);
            throw new AssertionError("callback exception was swallowed");
        } catch (IllegalStateException observed) {
            check(observed == failure, "the original callback exception propagates");
        }
        check(failureSource.acquisitions() == 1 && failureSource.pulls() == 2, "no pull after the throwing callback");

        distinctCarriers(runtime, ELEMENT, Integer.instance(13));
        distinctCarriers(runtime, TypeDescriptor.union(NULL, INTEGER), null);
    }

    @SuppressWarnings("unchecked")
    private static void verifyCallableDescriptor(Path producer) throws Exception {
        var adapter = java.util.Arrays.stream(Finite.class.getDeclaredClasses())
                .filter(AbstractCallable.class::isAssignableFrom).findFirst().orElseThrow();
        CategoryObserver.origin(adapter, producer);
        var constructor = adapter.getDeclaredConstructor(long.class, Finite.class);
        constructor.setAccessible(true);
        var source = new Finite(true);
        var callback = (AbstractCallable<?>) constructor.newInstance(8L, source);
        var descriptors = java.util.List.of(((TypeDescriptor.Generic) callback.$getType$()).getTypeArguments());
        check(source.applyCallback((Callable<Integer>) callback, null) == null, "nullable indirect invocation");
        check(descriptors.equals(java.util.List.of(ELEMENT, arguments(ELEMENT)))
                && callback.$getVariadicParameterIndex$() == -1, "generated fixed unary callable descriptors");
    }

    private static void distinctCarriers(Path runtime, TypeDescriptor result, Integer expected) throws Exception {
        var inputType = ceylon.language.String.$TypeDescriptor$;
        var callback = new AbstractCallable<Integer>(result, arguments(inputType), "Integer?(String)", (short)-1) {
            @Override public Integer $call$(Object element) {
                check(element.toString().equals("input"), "String was the original payload");
                return expected == null ? null : Integer.instance(element.toString().length() + 8);
            }
        };
        var probe = new Probe(result, callback);
        var output = probe.collect(result, callback);
        check(probe.maps == 1 && probe.opens == 1 && probe.pulls == 2, "one virtual map and one full singleton traversal");
        CategoryObserver.origin(probe.mapped.getClass(), runtime);
        verifySequence(runtime, output, result, expected);
        check(probe.maps == 1 && probe.opens == 1 && probe.pulls == 2, "singleton replay had no source visits");
    }

    private static void verifySequence(Path runtime, Sequential<?> result, TypeDescriptor descriptor, Integer... expected)
            throws Exception {
        check(result instanceof ArraySequence<?>, "selected nonempty result is ArraySequence");
        var sequence = (ArraySequence<?>) result;
        var storage = ArraySequence.class.getDeclaredField("array");
        storage.setAccessible(true);
        var array = (Array<?>) storage.get(sequence);
        CategoryObserver.origin(sequence.getClass(), runtime);
        CategoryObserver.origin(array.getClass(), runtime);
        check(sequence.getSize() == expected.length && array.getSize() == expected.length
                && array.toArray().getClass() == Integer[].class
                && ((TypeDescriptor.Generic) array.$getType$()).getTypeArgument(0) == descriptor
                && ((TypeDescriptor.Generic) sequence.$getType$()).getTypeArgument(0) == descriptor, "backing storage and original descriptor");
        var first = sequence.iterator();
        var second = sequence.iterator();
        check(first != second, "fresh cursors");
        for (var cursor : java.util.List.of(first, second)) {
            for (int index = 0; index < expected.length; index++) {
                check(java.util.Objects.equals(sequence.getFromFirst(index), expected[index]), "indexed result order");
                check(java.util.Objects.equals(cursor.next(), expected[index]), "cursor result order");
            }
            finished(cursor);
        }
    }

    private static TypeDescriptor arguments(TypeDescriptor input) {
        return TypeDescriptor.klass(Tuple.class, input, input, TypeDescriptor.klass(Empty.class));
    }

    private static void finished(Iterator<?> cursor) {
        check(cursor.next() == finished_.get_() && cursor.next() == finished_.get_(), "canonical Finished on repeated pulls");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Probe extends ceylon.language.impl.BaseIterable<ceylon.language.String, Null> {
        final TypeDescriptor result;
        final Callable<?> callback;
        Iterable<?, ?> mapped;
        int maps;
        int opens;
        int pulls;

        Probe(TypeDescriptor result, Callable<?> callback) {
            super(ceylon.language.String.$TypeDescriptor$, NULL);
            this.result = result;
            this.callback = callback;
        }

        @Override public <R> Iterable<? extends R, ? extends Null> map(TypeDescriptor descriptor, Callable<? extends R> collecting) {
            check(++maps == 1 && descriptor == result && collecting == callback, "map received the result descriptor and original callable");
            // Observe the inherited map projection while keeping its mapped receiver and sequence contract.
            var stream = super.<R>map(descriptor, collecting);
            mapped = stream;
            var arguments = java.util.List.of(((TypeDescriptor.Generic) ((ReifiedType) stream).$getType$()).getTypeArguments());
            check(arguments.getFirst() == descriptor && arguments.getLast().equals(NULL), "mapped result and absence descriptors");
            return stream;
        }

        @Override public Iterator<ceylon.language.String> iterator() {
            check(++opens == 1, "one cursor");
            return () -> switch (++pulls) {
                case 1 -> ceylon.language.String.instance("input");
                case 2 -> finished_.get_();
                default -> throw new AssertionError("pull beyond Finished");
            };
        }
    }
}
