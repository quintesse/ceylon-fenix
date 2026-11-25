package replay;

import ceylon.language.Exponentiable;
import ceylon.language.Finished;
import ceylon.language.Float;
import ceylon.language.Iterable;
import ceylon.language.Iterator;
import ceylon.language.Number;
import ceylon.language.Singleton;
import ceylon.language.finished_;
import consumer.Consumer;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;
import producer.Producer;
import producer.Values;

public final class FloatWitness {
    private FloatWitness() {}

    public static void observe() {
        var source = new Producer();
        var client = new Consumer();
        var singleton = source.one(-0.25);
        var box = singleton.getFirst();
        Number<Float> number = box;
        Exponentiable<Float, Float> powers = box;
        var stream = new Values(2, false);
        var cursor = client.start(stream);
        var first = cursor.next();
        var second = cursor.next();
        var end = cursor.next();
        require(first instanceof Float && second instanceof Float && end == finished_.get_(), "traversed Float and Finished owners");
        verifyOwners(List.of(stream.getClass(), cursor.getClass()),
                List.of(singleton.getClass(), box.getClass(), first.getClass(), second.getClass(), end.getClass()));

        System.out.println(client.sign(number));
        System.out.println(client.fraction(number));
        System.out.println(client.powerOf(powers, 2.0));
        System.out.println(client.sum(stream));
        System.out.println(client.product(stream));
    }

    private static void verifyOwners(List<Class<?>> traversalClasses, List<Class<?>> runtimeObjects) {
        try {
            var application = FloatWitness.class.getClassLoader();
            var runtime = Float.class.getClassLoader();
            var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program", false, application);
            var applicationPath = Path.of(System.getProperty("fenix.replay.application")).toRealPath();
            var runtimePath = Path.of(System.getProperty("fenix.replay.runtime")).toRealPath();
            for (var type : List.of(program, FloatWitness.class, Producer.class, Values.class, Consumer.class))
                requireOwner(type, application, applicationPath);
            for (var type : traversalClasses) requireOwner(type, application, applicationPath);
            for (var type : List.of(Float.class, Number.class, Exponentiable.class, Iterable.class,
                    Iterator.class, Singleton.class, Finished.class, finished_.class))
                requireOwner(type, runtime, runtimePath);
            for (var type : runtimeObjects) requireOwner(type, runtime, runtimePath);
            if (Boolean.getBoolean("fenix.replay.registered")) {
                require(application != ClassLoader.getSystemClassLoader()
                        && "ceylon-fenix-application".equals(application.getName()) && application.getParent() == runtime
                        && "ceylon-fenix-language".equals(runtime.getName())
                        && runtime.getParent() == ClassLoader.getPlatformClassLoader(), "registered loader boundary");
            } else {
                require(application == ClassLoader.getSystemClassLoader() && runtime == application, "ordinary loader boundary");
            }
        } catch (ClassNotFoundException | URISyntaxException | IOException failure) {
            throw new AssertionError(failure);
        }
    }

    private static void requireOwner(Class<?> type, ClassLoader loader, Path path) throws URISyntaxException, IOException {
        var origin = Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
        require(type.getClassLoader() == loader && origin.equals(path), "owner of " + type.getName());
    }

    private static void require(boolean condition, String check) {
        if (!condition) throw new AssertionError(check);
    }
}
