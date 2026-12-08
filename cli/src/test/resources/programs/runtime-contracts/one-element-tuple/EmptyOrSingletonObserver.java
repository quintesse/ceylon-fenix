import ceylon.language.Empty;
import ceylon.language.Integer;
import ceylon.language.Sequential;
import ceylon.language.Tuple;
import ceylon.language.emptyOrSingleton_;
import ceylon.language.empty_;
import ceylon.language.finished_;
import consumer.OptionalConsumer;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.OptionalProducer;

public class EmptyOrSingletonObserver {
    public static void main(String[] args) throws Exception {
        TupleObserver.main(args);
        var producer = new OptionalProducer();
        var consumer = new OptionalConsumer();
        var payload = Integer.instance(42);
        var empty = empty_.get_();
        var finished = finished_.get_();
        var present = producer.make(payload);
        check(producer.count() == 1, "present argument evaluated once");
        var absent = producer.make(null);
        check(producer.count() == 2, "absent argument evaluated once");
        check(absent == empty && consumer.choose(null) == empty, "canonical empty result across artifacts");
        check(consumer.fromEmpty(empty) == empty && consumer.sizeOfEmptyLiteral() == 0, "direct public Empty widening");
        check(consumer.sizeOfEmptyArm(null) == 0 && consumer.sizeOfEmptyArm(payload) == -1, "narrowed public Empty widening");
        check(consumer.size(absent) == 0 && consumer.at(absent, 0) == null && consumer.rest(absent) == empty,
                "common empty sequence reads");
        var emptyCursor = consumer.cursor(absent);
        check(consumer.pull(emptyCursor) == finished && consumer.pull(emptyCursor) == finished, "immediate stable exhaustion");

        observePresent(consumer, present, payload);
        observePresent(consumer, consumer.choose(payload), payload);
        var type = TypeDescriptor.klass(Integer.class);
        check(emptyOrSingleton_.emptyOrSingleton(type, null) == empty, "direct call to the original owner");
        observePresent(consumer, (Sequential<?>) emptyOrSingleton_.emptyOrSingleton(type, payload), payload);

        var runtime = Path.of(args[0]);
        for (var owner : List.of(Empty.class, Sequential.class, Tuple.class, emptyOrSingleton_.class, empty_.class,
                emptyCursor.getClass(), finished.getClass(), consumer.cursor(present).getClass()))
            defining(owner, runtime);
        defining(OptionalProducer.class, Path.of(args[1]));
        defining(OptionalConsumer.class, Path.of(args[2]));
        System.out.println("1 same empty finished 0 empty finished evaluations=2");
    }

    private static void observePresent(OptionalConsumer consumer, Sequential<?> result, Integer payload) {
        check(result instanceof Tuple<?, ?, ?> && consumer.size(result) == 1 && consumer.at(result, 0) == payload
                && consumer.at(result, 1) == null && consumer.rest(result) == empty_.get_(), "one original box and canonical tail");
        var iterator = consumer.cursor(result);
        var finished = finished_.get_();
        check(consumer.pull(iterator) == payload && consumer.pull(iterator) == finished && consumer.pull(iterator) == finished,
                "present cursor retains the box and exhausts stably");
    }

    private static void defining(Class<?> owner, Path expected) throws Exception {
        check(owner.getClassLoader() == emptyOrSingleton_.class.getClassLoader()
                && Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(expected.toRealPath()),
                "defining product for " + owner.getName());
    }

    private static void check(boolean condition, String subject) {
        if (!condition) throw new AssertionError(subject);
    }
}
