import ceylon.language.Category;
import ceylon.language.Character;
import ceylon.language.Finished;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Null;
import ceylon.language.String;
import ceylon.language.empty_;
import ceylon.language.finished_;
import ceylon.language.impl.BaseIterable;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class CategoryObserver {
    public static void main(java.lang.String[] args) throws Exception {
        var runtime = Path.of(args[0]).toRealPath();
        var application = Class.forName("org.eclipse.ceylon.fenix.generated.Program");
        for (var owner : new Class<?>[] {String.class, Category.class, ceylon.language.Category$impl.class,
                Iterable.class, Iterator.class, Character.class, Finished.class, finished_.class, empty_.class}) {
            origin(owner, runtime);
        }
        origin(application, Path.of(args[1]).toRealPath());
        NullableArrayObserver.verify(runtime, Path.of(args[2]).toRealPath());
        var producer = Path.of(args[3]).toRealPath();
        NullableArrayObserver.verifyIterableSequence(runtime, producer);
        IterableCollectObserver.verify(runtime, Path.of(args[2]).toRealPath(), producer);
        ArraySequenceSliceObserver.verify(runtime, Path.of(args[2]).toRealPath(), producer);
        SequenceSpanObserver.verify(runtime, Path.of(args[2]).toRealPath(), producer);
        BooleanStreamObserver.verify(runtime, Path.of(args[2]).toRealPath(), producer);
        CheckedOrderingObserver.verify(runtime, Path.of(args[2]).toRealPath(), producer);
        CheckedNumericObserver.verify(runtime, Path.of(args[2]).toRealPath(), producer);
        MixedFloatObserver.verify(runtime, Path.of(args[2]).toRealPath(), producer);
        IntegerParserObserver.verify(runtime, Path.of(args[2]).toRealPath(), producer);
        CompleteIntegerObserver.verify(runtime, Path.of(args[2]).toRealPath(), producer);

        var receiver = String.instance("A🚀BC");
        var matching = new Guarded(false, Character.instance(0x1f680), String.instance("BC"), Character.instance('A'));
        check(receiver.containsEvery(matching), "Character and boxed substring membership");
        matching.checkVisits(4);
        var failing = new Guarded(true, Character.instance('A'), Character.instance('Z'));
        check(!receiver.containsEvery(failing), "Failed membership should short circuit");
        failing.checkVisits(2);
        var firstMatch = new Guarded(true, Character.instance('Z'), String.instance("BC"));
        check(receiver.containsAny(firstMatch), "Matching boxed substring should short circuit");
        firstMatch.checkVisits(2);
        var empty = new Guarded(false);
        check(String.containsEvery("A🚀BC", empty), "Exhausted cursor should succeed");
        empty.checkVisits(1);
        check(receiver.containsEvery(empty_.get_()), "Canonical Empty uses the library Finished sentinel");
        application.getMethod("main", java.lang.String[].class).invoke(null, (Object) new java.lang.String[0]);
        OperatingSystemObserver.verify(runtime, Path.of(args[2]).toRealPath());
        PrimitiveArrayObserver.verify(runtime, Path.of(args[2]).toRealPath());
        WrapperIterableObserver.verify(runtime, Path.of(args[2]).toRealPath());
    }

    static void origin(Class<?> owner, Path expected) throws Exception {
        var origin = Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
        check(origin.equals(expected), "Wrong defining origin for " + owner);
    }

    private static void check(boolean condition, java.lang.String message) {
        if (!condition) throw new AssertionError(message);
    }

    @SuppressWarnings("unchecked") // The historical BaseIterable has erased bridge returns.
    private static final class Guarded extends BaseIterable<Object, Null> {
        private final boolean poisonExhaustion;
        private final Object[] values;
        private int opened;
        private int reads;

        Guarded(boolean poisonExhaustion, Object... values) {
            super(TypeDescriptor.klass(Object.class), Null.$TypeDescriptor$);
            this.poisonExhaustion = poisonExhaustion;
            this.values = values;
        }

        @Override public Iterator<Object> iterator() {
            check(++opened == 1, "Opened more than one iterator");
            return () -> {
                int index = reads++;
                if (index < values.length) return values[index];
                check(!poisonExhaustion && index == values.length, "Read after the decisive element or exhaustion");
                return finished_.get_();
            };
        }

        void checkVisits(int expectedReads) {
            check(opened == 1 && reads == expectedReads, "Wrong iterator invocation counts");
        }
    }
}
