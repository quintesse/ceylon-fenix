import ceylon.language.Float;
import ceylon.language.Integer;
import ceylon.language.Singleton;
import ceylon.language.finished_;
import consumer.Consumer;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import org.eclipse.ceylon.fenix.generated.RegisteredProgram;
import producer.Producer;

public final class FloatSingletonObserver {
    public static void main(String[] args) throws Exception {
        var runtime = Path.of(args[0]).toRealPath();
        var producer = Path.of(args[1]).toRealPath();
        var consumer = Path.of(args[2]).toRealPath();
        var application = Path.of(args[3]).toRealPath();

        for (var owner : verifyTransport(producer, consumer))
            require(origin(owner).equals(runtime) && owner.getClassLoader() == Float.class.getClassLoader(),
                    "ordinary runtime ownership");

        var registered = RegisteredProgram.register(runtime);
        try (var loader = registered.applicationLoader()) {
            var verifier = Class.forName(FloatSingletonObserver.class.getName(), true, loader);
            require(verifier.getClassLoader() == loader && origin(verifier).equals(application), "registered observer origin");
            var classes = (List<?>) verifier.getMethod("verifyTransport", Path.class, Path.class)
                    .invoke(null, application, application);
            for (var type : classes) {
                var owner = (Class<?>) type;
                require(registered.owns(owner) && origin(owner).equals(runtime), "registered runtime ownership");
            }
            require(!registered.owns(Float.class) && !registered.owns(verifier), "defining loader decides ownership");
        }
        System.out.println("independent Float Singleton transport preserves payload, descriptors and Finished");
    }

    public static List<Class<?>> verifyTransport(Path producerOrigin, Path consumerOrigin) throws Exception {
        require(origin(Producer.class).equals(producerOrigin), "producer artifact");
        require(origin(Consumer.class).equals(consumerOrigin), "consumer artifact");
        var producer = new Producer();
        var consumer = new Consumer();

        var singleton = producer.one(-0.0);
        var first = singleton.getFirst();
        var cursor = consumer.cursor(singleton);
        var pulled = consumer.pull(cursor);
        require(first == pulled, "first and next share the original runtime Float");
        require(first.getClass() == Float.class
                && Double.doubleToRawLongBits(first.doubleValue()) == Long.MIN_VALUE
                && Double.doubleToRawLongBits(consumer.first(singleton)) == Long.MIN_VALUE, "negative zero survives");

        var element = Float.$TypeDescriptor$;
        var singletonType = singleton.$getType$();
        var cursorType = ((ReifiedType) cursor).$getType$();
        require(element.getKlass() == Float.class && first.$getType$() == element
                && singletonType.getKlass() == Singleton.class && singletonType.arguments().equals(List.of(element))
                && cursorType.getKlass() == ceylon.language.impl.BaseIterator.class && cursorType.arguments().equals(List.of(element)),
                "exact nominal Float singleton and cursor descriptors");

        var finished = finished_.get_();
        require(consumer.pull(cursor) == finished && consumer.pull(cursor) == finished, "repeated canonical Finished");
        require(consumer.recover(cursor) == -1.0, "Ceylon handles Finished before unboxing");
        var positive = producer.one(42.0);
        var recovered = (Float) consumer.pull(consumer.cursor(positive));
        var integer = Integer.instance(42);
        require(recovered == positive.getFirst() && recovered.equals(integer) && integer.equals(recovered)
               && recovered.hashCode() == integer.hashCode(), "traversed Float and Integer equality and hash");
        require(consumer.recover(consumer.cursor(positive)) == 42.5, "Ceylon unboxes and adds to traversed Float");

        var expectedInteger = TypeDescriptor.klass(Integer.class);
        rejects(expectedInteger, first);
        rejects(element, integer);
        rejects(element, Double.valueOf(-0.0));
        rejects(element, null);
        rejects(TypeDescriptor.klass(Singleton.class, element), first);
        return List.of(first.getClass(), singleton.getClass(), cursor.getClass(), finished.getClass());
    }

    private static void rejects(TypeDescriptor descriptor, Object value) {
        try {
            new Singleton<>(descriptor, value);
            throw new AssertionError("constructor accepted incompatible descriptor or payload");
        } catch (IllegalArgumentException expected) {
            require(expected.getMessage().contains("matching payload"), "construction rejection diagnostic");
        }
    }

    private static Path origin(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
