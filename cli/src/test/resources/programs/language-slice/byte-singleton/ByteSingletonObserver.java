import byteconsumer.Consumer;
import byteproducer.Producer;
import ceylon.language.Byte;
import ceylon.language.Float;
import ceylon.language.Integer;
import ceylon.language.Singleton;
import ceylon.language.finished_;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import org.eclipse.ceylon.fenix.generated.RegisteredProgram;

public final class ByteSingletonObserver {
    public static void main(String[] args) throws Exception {
        var runtime = Path.of(args[0]).toRealPath();
        var producer = Path.of(args[1]).toRealPath();
        var consumer = Path.of(args[2]).toRealPath();
        var application = Path.of(args[3]).toRealPath();

        for (var owner : verifyTransport(producer, consumer))
            require(origin(owner).equals(runtime) && owner.getClassLoader() == Byte.class.getClassLoader(),
                    "ordinary runtime ownership");

        var registered = RegisteredProgram.register(runtime);
        try (var loader = registered.applicationLoader()) {
            var verifier = Class.forName(ByteSingletonObserver.class.getName(), true, loader);
            require(verifier.getClassLoader() == loader && origin(verifier).equals(application), "registered observer origin");
            var classes = (List<?>) verifier.getMethod("verifyTransport", Path.class, Path.class)
                    .invoke(null, application, application);
            for (var type : classes) {
                var owner = (Class<?>) type;
                require(registered.owns(owner) && origin(owner).equals(runtime), "registered runtime ownership");
            }
            require(!registered.owns(Byte.class) && !registered.owns(verifier), "defining loader decides ownership");
        }
        System.out.println("independent Byte Singleton transport preserves payload, descriptors and Finished");
    }

    public static List<Class<?>> verifyTransport(Path producerOrigin, Path consumerOrigin) throws Exception {
        require(origin(Producer.class).equals(producerOrigin), "producer artifact");
        require(origin(Consumer.class).equals(consumerOrigin), "consumer artifact");
        var producer = new Producer();
        var consumer = new Consumer();

        var singleton = producer.one(new Byte(-1).byteValue());
        var first = singleton.getFirst();
        var cursor = consumer.cursor(singleton);
        var pulled = consumer.pull(cursor);
        require(first == pulled, "first and next share the original runtime Byte");
        require(first.getClass() == Byte.class && first.getSigned() == -1 && first.getUnsigned() == 255
                && consumer.first(singleton) == (byte) -1 && consumer.unsignedFirst(singleton) == 255,
                "signed and unsigned values survive the boundary");

        var element = Byte.$TypeDescriptor$;
        var singletonType = singleton.$getType$();
        var cursorType = ((ReifiedType) cursor).$getType$();
        require(element.getKlass() == Byte.class && first.$getType$() == element
                && singletonType.getKlass() == Singleton.class && singletonType.arguments().equals(List.of(element))
                && cursorType.getKlass() == ceylon.language.impl.BaseIterator.class && cursorType.arguments().equals(List.of(element)),
                "exact nominal Byte singleton and cursor descriptors");

        var finished = finished_.get_();
        require(consumer.pull(cursor) == finished && consumer.pull(cursor) == finished, "repeated canonical Finished");
        require(consumer.signedPull(cursor) == 0, "Ceylon handles Finished before unboxing");
        var wrapped = producer.one(new Byte(511).byteValue());
        var value = (Byte) consumer.pull(consumer.cursor(wrapped));
        require(value == wrapped.getFirst() && value != first && value.equals(first) && first.equals(value)
                && value.hashCode() == first.hashCode(), "independently boxed wrapped Byte equality and hash");
        require(consumer.signedPull(consumer.cursor(wrapped)) == -1
                && consumer.signedPull(consumer.cursor(producer.one((byte) 128))) == -128, "Ceylon unboxes before dispatch");

        rejects(TypeDescriptor.klass(Integer.class), first);
        rejects(Float.$TypeDescriptor$, first);
        rejects(element, Integer.instance(-1));
        rejects(element, java.lang.Byte.valueOf((byte) -1));
        rejects(element, null);
        rejects(TypeDescriptor.klass(Singleton.class, element), first);
        var real = Float.instance(42.0);
        var realSingleton = new Singleton<>(Float.$TypeDescriptor$, real);
        var realCursor = realSingleton.iterator();
        var integral = Integer.instance(42);
        require(realSingleton.getFirst() == real && realCursor.next() == real && realCursor.next() == finished,
                "Float transport shares the runtime payload and Finished");
        require(real.equals(integral) && integral.equals(real) && real.hashCode() == integral.hashCode(),
                "runtime Float and Integer agree on equality and hash");
        return List.of(first.getClass(), real.getClass(), singleton.getClass(), cursor.getClass(), finished.getClass());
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
