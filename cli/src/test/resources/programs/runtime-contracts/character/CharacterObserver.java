import ceylon.language.Character;
import ceylon.language.Comparable;
import ceylon.language.Enumerable;
import ceylon.language.FinalAnnotation$annotation$;
import ceylon.language.Iterator;
import ceylon.language.Ordinal;
import ceylon.language.OverflowException;
import ceylon.language.equal_;
import ceylon.language.finished_;
import ceylon.language.smaller_;
import consumer.Consumer;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.Util;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.Producer;

public final class CharacterObserver {
    private static void require(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
    }

    private static void origin(Class<?> owner, Path jar) throws Exception {
        var location = Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
        require(location.equals(jar.toRealPath()), owner.getName() + " origin " + location);
    }

    private static void overflows(Runnable step, String codePoint) {
        try {
            step.run();
            throw new AssertionError("accepted " + codePoint);
        } catch (OverflowException overflow) {
            require(overflow.getMessage().equals(codePoint + " is not a possible Unicode code point"),
                    overflow.getMessage());
        }
    }

    private static final class Step implements Enumerable<Step> {
        private final long value;
        private final ceylon.language.Enumerable$impl<Step> defaults =
                new ceylon.language.Enumerable$impl<>(TypeDescriptor.klass(Step.class), this);
        Step(long value) { this.value = value; }
        long value() { return value; }
        public ceylon.language.Enumerable$impl<Step> $ceylon$language$Enumerable$impl() { return defaults; }
        public Step getSuccessor() { return defaults.getSuccessor(); }
        public Step getPredecessor() { return defaults.getPredecessor(); }
        public long offsetSign(Step other) { return defaults.offsetSign(other); }
        public Step neighbour(long offset) { return new Step(value + offset); }
        public long offset(Step other) { return value - other.value; }
    }

    public static void main(String[] args) throws Exception {
        var runtime = Path.of(args[0]);
        for (var owner : new Class<?>[] { Character.class, Comparable.class, Ordinal.class, Enumerable.class,
                Iterator.class, finished_.class, TypeDescriptor.class, OverflowException.class, Util.class })
            origin(owner, runtime);
        origin(Producer.class, Path.of(args[1]));
        origin(Consumer.class, Path.of(args[2]));

        var producer = new Producer();
        Character value = (Character) producer.next();
        require(value.intValue() == 128512 && producer.scalar() == 128512, "32-bit code point");
        String text = value.toString();
        require(text.length() == 2 && text.codePointCount(0, 2) == 1 && text.codePointAt(0) == 128512,
                "supplementary Java string");
        var second = (Character) new Producer().next();
        require(value != second && value.equals(second) && second.equals(value), "independent equal boxes");
        require(value.hashCode() == second.hashCode() && value.hashCode() == 128512
                && !value.equals(Character.instance(128513)), "value hash and inequality");
        require(value.$getType$() == Character.$TypeDescriptor$
                && value.$getType$().equals(TypeDescriptor.klass(Character.class)),
                "closed descriptor owner");
        require(Character.class.isAnnotationPresent(FinalAnnotation$annotation$.class), "final annotation");
        require(producer.next() == null && producer.next() == finished_.get_() && producer.next() == finished_.get_()
                && producer.count() == 4, "null and stable exhaustion");

        Comparable<Character> ordered = value;
        Enumerable<Character> enumerated = value;
        Ordinal<Character> ordinal = value;
        var next = enumerated.neighbour(1);
        require(ordered.compare(next) == smaller_.get_() && ordered.compare(second) == equal_.get_(), "generic ordering");
        require(enumerated.offset(next) == -1 && enumerated.offsetSign(next) == -1 && ordinal.getSuccessor().equals(next),
                "generic enumeration");
        require(Character.class.getMethod("compare", Comparable.class).isBridge()
                && Character.class.getMethod("offset", Enumerable.class).isBridge(), "javac bridges");
        var step = new Step(5);
        Enumerable<Step> defaulted = step;
        require(defaulted.getSuccessor().value() == 6 && defaulted.getPredecessor().value() == 4
                && defaulted.offsetSign(new Step(10)) == -1 && defaulted.offsetSign(step) == 0
                && defaulted.offsetSign(new Step(0)) == 1, "original Enumerable defaults on a refinement");
        overflows(() -> Character.instance(0).getPredecessor(), "-1");
        overflows(() -> ((Enumerable<Character>) Character.instance(0x10FFFF)).neighbour(1), "1114112");

        var consumer = new Consumer();
        var throughConsumer = new Producer();
        require(consumer.classify(throughConsumer).equals(text), "Ceylon consumer returns supplementary string");
        String absent = consumer.classify(throughConsumer), end = consumer.classify(throughConsumer);
        String again = consumer.classify(throughConsumer);
        require(absent.equals("null") && end.equals("finished") && again.equals(end) && throughConsumer.count() == 4,
                "Ceylon consumer sees complete sequence with one pull per call");
        require(consumer.same(new Producer(), new Producer()) && !consumer.same(new Producer(), () -> next)
                && consumer.classify(() -> second).equals(text), "Ceylon value equality and Java producer");
        System.out.println(text.codePointAt(0) + " " + absent + " " + end + " " + again);
    }
}
