import ceylon.language.Callable;
import ceylon.language.Empty;
import ceylon.language.Integer;
import ceylon.language.Sequential;
import ceylon.language.Tuple;
import ceylon.language.empty_;
import consumer.Consumer;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import producer.Producer;

final class CallableObserver {
    public static void main(String[] args) throws Exception {
        var producer = new Producer();
        var consumer = new Consumer();
        Callable<Integer> offset = producer.offset(1);
        var fortyOne = Integer.instance(41);
        var fortyTwo = offset.$call$(fortyOne);
        demand(fortyTwo.getClass() == Integer.class && fortyTwo.longValue() == 42);
        demand(consumer.apply(offset, 41) == 42 && consumer.invoke(offset, 41) == 42);
        demand(offset.$getVariadicParameterIndex$() == -1 && offset.toString().equals("Integer(Integer)"));
        demand(!offset.equals(offset));

        var integer = TypeDescriptor.klass(Integer.class);
        var empty = TypeDescriptor.klass(Empty.class);
        var tuple = TypeDescriptor.klass(Tuple.class, integer, integer, empty);
        var descriptor = ((AbstractCallable<?>) offset).$getType$();
        demand(descriptor.getKlass() == AbstractCallable.class && descriptor.arguments().equals(List.of(integer, tuple)));
        demand(tuple.arguments().equals(List.of(integer, integer, empty)));
        demand(descriptor.equals(TypeDescriptor.klass(AbstractCallable.class, integer, tuple)));
        demand(!descriptor.equals(TypeDescriptor.klass(AbstractCallable.class, tuple, integer)));
        expect(IllegalArgumentException.class, () -> TypeDescriptor.klass(AbstractCallable.class, integer));
        expect(IllegalArgumentException.class, () -> TypeDescriptor.klass(Callable.class, integer, tuple));
        expect(IllegalArgumentException.class, () -> TypeDescriptor.klass(Tuple.class, integer));
        var runtime = Path.of(args[0]).toRealPath();
        try (var loader = new URLClassLoader(new URL[]{runtime.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
            var otherOwner = loader.loadClass(AbstractCallable.class.getName());
            demand(otherOwner != AbstractCallable.class);
            expect(IllegalArgumentException.class, () -> TypeDescriptor.klass(otherOwner, integer, tuple));
            demand(TypeDescriptor.klass(otherOwner, integer).getKlass() == otherOwner);
        }

        var first = producer.counters(10);
        var second = new Producer().counters(100);
        var third = producer.counters(1000);
        demand(consumer.apply(first.getRead(), 0) == 10);
        demand(consumer.apply(first.getStep(), 1) == 11);
        demand(consumer.apply(second.getStep(), 2) == 102);
        demand(consumer.apply(first.getRead(), 2) == 13);
        demand(consumer.apply(first.getStep(), 4) == 15);
        demand(consumer.apply(second.getRead(), 0) == 102 && consumer.apply(third.getRead(), 0) == 1000);
        demand(consumer.apply(first.getRead(), 0) == 15);
        demand(first.advance(2) == 17 && consumer.apply(first.getRead(), 0) == 17);
        demand(producer.count() == 2);
        demand(producer.applyStep(40, 2) == 42 && producer.count() == 3);
        demand(producer.applyRead(41, 1) == 42 && producer.count() == 4);

        expect(UnsupportedOperationException.class, offset::$call$);
        expect(UnsupportedOperationException.class, () -> offset.$call$(fortyOne, fortyOne));
        expect(UnsupportedOperationException.class, () -> offset.$call$(fortyOne, fortyOne, fortyOne));
        expect(UnsupportedOperationException.class, () -> offset.$call$(new Object[]{fortyOne}));
        expect(UnsupportedOperationException.class, () -> offset.$callvariadic$(fortyOne));
        expect(ClassCastException.class, () -> offset.$call$("41"));
        expect(NullPointerException.class, () -> offset.$call$((Object) null));

        var failure = new IllegalStateException("sentinel");
        var calls = new int[1];
        var throwing = new AbstractCallable<Integer>(integer, tuple, "throwing", (short) -1) {
            @Override public Integer $call$(Object value) {
                demand(((Integer) value).longValue() == 41);
                calls[0]++;
                throw failure;
            }
        };
        var wrapped = consumer.wrap(throwing);
        demand(expect(IllegalStateException.class, () -> consumer.apply(wrapped, 41)) == failure && calls[0] == 1);

        var forwarding = new AbstractCallable<Integer>(integer, tuple, "forwarding", (short) 0) {
            private Integer check(Sequential<?> tail, Object... arguments) {
                demand(tail == empty_.get_());
                for (var argument : arguments) demand(argument == fortyOne);
                return Integer.instance(arguments.length);
            }
            @Override public Integer $callvariadic$(Sequential<?> tail) { return check(tail); }
            @Override public Integer $callvariadic$(Object a, Sequential<?> tail) { return check(tail, a); }
            @Override public Integer $callvariadic$(Object a, Object b, Sequential<?> tail) { return check(tail, a, b); }
            @Override public Integer $callvariadic$(Object a, Object b, Object c, Sequential<?> tail) { return check(tail, a, b, c); }
        };
        demand(forwarding.$callvariadic$().longValue() == 0);
        demand(forwarding.$callvariadic$(fortyOne).longValue() == 1);
        demand(forwarding.$callvariadic$(fortyOne, fortyOne).longValue() == 2);
        demand(forwarding.$callvariadic$(fortyOne, fortyOne, fortyOne).longValue() == 3);
        demand(forwarding.$getVariadicParameterIndex$() == 0);

        for (var type : List.of(Callable.class, AbstractCallable.class, TypeDescriptor.class, Tuple.class, Integer.class, Empty.class))
            owner(type, runtime);
        owner(Producer.class, Path.of(args[1]));
        owner(offset.getClass(), Path.of(args[1]));
        owner(Consumer.class, Path.of(args[2]));
        owner(wrapped.getClass(), Path.of(args[2]));
        System.out.println("42 through native Callable, shared cells, isolated factories, original failure and forwarding");
    }

    private static void owner(Class<?> type, Path artifact) throws Exception {
        demand(Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath()
                .equals(artifact.toRealPath()));
    }

    private static Throwable expect(Class<? extends Throwable> type, Runnable action) {
        try { action.run(); }
        catch (Throwable error) {
            if (type.isInstance(error)) return error;
            throw error;
        }
        throw new AssertionError("Expected " + type.getName());
    }

    private static void demand(boolean condition) {
        if (!condition) throw new AssertionError("Native Callable witness failed");
    }
}
