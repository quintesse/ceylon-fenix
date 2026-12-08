import ceylon.language.Callable;
import ceylon.language.Empty;
import ceylon.language.Iterator;
import ceylon.language.Integer;
import ceylon.language.List;
import ceylon.language.Sequential;
import ceylon.language.emptyIterator_;
import ceylon.language.empty_;
import ceylon.language.finished_;
import consumer.Consumer;
import java.nio.file.Path;
import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;
import org.eclipse.ceylon.compiler.java.metadata.Variance;
import producer.Producer;

public class EmptySequenceObserver {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && args[0].equals("missing-sequential")) {
            try {
                Callable.class.getDeclaredMethods();
                throw new AssertionError("Callable unexpectedly resolved with Sequential missing");
            } catch (NoClassDefFoundError expected) {
                check(expected.getMessage().equals("ceylon/language/Sequential"), "missing Sequential diagnostic");
            }
            System.out.println("missing Sequential");
            return;
        }
        for (var owner : new Class<?>[] {Callable.class, Empty.class, Iterator.class, List.class, Sequential.class,
                empty_.class, emptyIterator_.class, finished_.class}) belongsTo(owner, args[0]);
        belongsTo(Producer.class, args[1]);
        belongsTo(Consumer.class, args[2]);

        var producer = new Producer();
        var consumer = new Consumer();
        Sequential<Void> seq = producer.create();
        check((Object) seq == empty_.get_() && seq == producer.literal() && seq == producer.rest(), "canonical producer identity");
        check(consumer.size(seq) == 0 && consumer.atZero(seq) == null && consumer.rest(seq) == seq
                && consumer.emptyRest(seq) && consumer.exhausted(seq), "Ceylon consumer results");
        List<?> list = seq;
        check(seq.getSize() == 0 && list.getSize() == 0 && seq.get(Integer.instance(0)) == null && list.getFromFirst(0) == null
                && seq.getRest() == seq && list.getRest() == seq, "Java sequence results");
        Iterator<?> cursor = seq.iterator();
        check((Object) cursor == emptyIterator_.get_() && cursor == producer.cursor() && cursor == consumer.cursor(seq)
                && cursor.next() == finished_.get_() && cursor.next() == finished_.get_(),
                "canonical Java exhaustion");

        var parameters = Callable.class.getAnnotation(TypeParameters.class).value();
        check(Callable.class.getTypeParameters().length == 1 && parameters.length == 2
                && parameters[0].value().equals("Return") && parameters[0].variance() == Variance.OUT
                && parameters[1].value().equals("Arguments") && parameters[1].variance() == Variance.IN
                && java.util.Arrays.equals(parameters[1].satisfies(),
                        new String[] {"ceylon.language::Sequential<ceylon.language::Anything>"}), "original Callable metadata");
        Callable<Sequential<?>> callable = new EchoEmpty(seq);
        check(callable.$call$() == seq && callable.$call$("x") == seq && callable.$call$("x", "y") == seq
                && callable.$call$("x", "y", "z") == seq && callable.$call$(new Object[] {"w", "x", "y", "z"}) == seq,
                "fixed calls");
        check(callable.$callvariadic$() == seq && callable.$callvariadic$("x") == seq
                && callable.$callvariadic$("x", "y") == seq && callable.$callvariadic$("x", "y", "z") == seq
                && callable.$callvariadic$(new Object[] {"w", "x", "y", "z"}) == seq, "variadic calls");
        check(callable.$callvariadic$(seq) == seq && callable.$callvariadic$("x", seq) == seq
                && callable.$callvariadic$("x", "y", seq) == seq && callable.$callvariadic$("x", "y", "z", seq) == seq
                && callable.$getVariadicParameterIndex$() == 0, "sequence-taking calls");
        System.out.println("0 null same finished finished callable");
    }

    private static void belongsTo(Class<?> owner, String file) throws Exception {
        var path = Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI());
        check(path.toRealPath().equals(Path.of(file).toRealPath()), owner.getName() + " defining JAR");
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    private record EchoEmpty(Sequential<?> empty) implements Callable<Sequential<?>> {
        public Sequential<?> $call$() { return empty; }
        public Sequential<?> $call$(Object a) { return empty; }
        public Sequential<?> $call$(Object a, Object b) { return empty; }
        public Sequential<?> $call$(Object a, Object b, Object c) { return empty; }
        public Sequential<?> $call$(Object... args) { return empty; }
        public Sequential<?> $callvariadic$() { return empty; }
        public Sequential<?> $callvariadic$(Object a) { return empty; }
        public Sequential<?> $callvariadic$(Object a, Object b) { return empty; }
        public Sequential<?> $callvariadic$(Object a, Object b, Object c) { return empty; }
        public Sequential<?> $callvariadic$(Object... args) { return empty; }
        public Sequential<?> $callvariadic$(Sequential<?> args) { return args; }
        public Sequential<?> $callvariadic$(Object a, Sequential<?> args) { return args; }
        public Sequential<?> $callvariadic$(Object a, Object b, Sequential<?> args) { return args; }
        public Sequential<?> $callvariadic$(Object a, Object b, Object c, Sequential<?> args) { return args; }
        public short $getVariadicParameterIndex$() { return 0; }
    }
}
