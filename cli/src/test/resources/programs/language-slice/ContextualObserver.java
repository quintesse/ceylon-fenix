import ceylon.language.Callable;
import ceylon.language.Contextual;
import ceylon.language.Empty;
import ceylon.language.Integer;
import ceylon.language.Null;
import ceylon.language.Obtainable;
import ceylon.language.Usable;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.eclipse.ceylon.compiler.java.language.AbstractCallable;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

public final class ContextualObserver {
    private static final TypeDescriptor INTEGER = TypeDescriptor.klass(Integer.class);
    private static final TypeDescriptor NULL = TypeDescriptor.klass(Null.class);
    private static final TypeDescriptor EMPTY = TypeDescriptor.klass(Empty.class);
    private static final TypeDescriptor OPTIONAL = TypeDescriptor.union(INTEGER, NULL);
    private static final TypeDescriptor INTEGER_CALLABLE = TypeDescriptor.klass(AbstractCallable.class, INTEGER, EMPTY);

    public static void main(String[] args) throws Exception {
        checkOrigins(Path.of(args[0]).toRealPath());
        integerBindings();
        nullableBindings();
        callableBindings();
        threadIsolation();
        System.out.println("contextual");
    }

    private static void checkOrigins(Path runtime) throws Exception {
        for (var owner : new Class<?>[] {Contextual.class, Contextual.Using.class, Usable.class, Obtainable.class,
                Callable.class, AbstractCallable.class, ceylon.language.AssertionError.class, TypeDescriptor.class}) {
            check(Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(runtime),
                    "Wrong runtime origin for " + owner);
        }
    }

    private static void integerBindings() {
        var context = new Contextual<Integer>(INTEGER);
        var other = new Contextual<Integer>(INTEGER);
        uninitialized(context);
        with(context.new Using(box(11)), () -> {
            number(context, 11);
            with(context.new Using(box(22)), () -> number(context, 22));
            number(context, 11);
            uninitialized(other);
            with(other.new Using(box(33)), () -> {
                number(other, 33);
                number(context, 11);
            });
            var factoryFailure = new IllegalStateException("factory sentinel");
            var broken = context.new Using(factory(INTEGER, () -> { throw factoryFailure; }));
            expectSame(factoryFailure, () -> with(broken, () -> { throw fail("Failed obtain ran the body"); }));
            number(context, 11);
            var bodyFailure = new IllegalArgumentException("body sentinel");
            expectSame(bodyFailure, () -> with(context.new Using(box(22)), () -> {
                number(context, 22);
                throw bodyFailure;
            }));
            number(context, 11);
            invalid("Unsupported Contextual element descriptor", () -> new Contextual<>(EMPTY));
            number(context, 11);
            Object unclassified = Proxy.newProxyInstance(Callable.class.getClassLoader(), new Class<?>[] {Callable.class},
                    (proxy, method, arguments) -> { throw fail("Unclassifiable callable was accessed"); });
            invalid("Unsupported Contextual callable shape",
                    () -> with(context.new Using(unclassified), () -> { throw fail("Unclassifiable callable was installed"); }));
            var wrongArity = new AbstractCallable<Integer>(INTEGER,
                    TypeDescriptor.klass(ceylon.language.Tuple.class, INTEGER, INTEGER, EMPTY), "unary", (short) -1) {};
            invalid("Unsupported Contextual callable shape", context.new Using(wrongArity)::obtain);
            number(context, 11);
        });
        uninitialized(context);
        uninitialized(other);

        var count = new AtomicInteger();
        var reusable = context.new Using(factory(INTEGER, () -> box(count.incrementAndGet())));
        check(count.get() == 0, "Using construction invoked the factory");
        for (int i = 1; i <= 2; i++) {
            int expected = i;
            with(reusable, () -> {
                number(context, expected);
                number(context, expected);
                check(count.get() == expected, "Repeated get invoked the factory");
            });
            check(count.get() == expected, "Obtain or release called the factory more than once");
            uninitialized(context);
        }
    }

    private static void nullableBindings() {
        var context = new Contextual<Integer>(OPTIONAL);
        check(context.get() == null, "Unset nullable context");
        with(context.new Using(box(11)), () -> {
            with(context.new Using(null), () -> check(context.get() == null, "Direct null"));
            number(context, 11);
            with(context.new Using(factory(INTEGER, () -> box(22))), () -> number(context, 22));
            number(context, 11);
            with(context.new Using(factory(OPTIONAL, () -> null)), () -> check(context.get() == null, "Optional factory"));
            number(context, 11);
            with(context.new Using(factory(NULL, () -> null)), () -> check(context.get() == null, "Null factory"));
            number(context, 11);
        });
        check(context.get() == null, "Nullable context after cleanup");
    }

    private static void callableBindings() {
        var context = new Contextual<AbstractCallable<Integer>>(INTEGER_CALLABLE);
        var count = new AtomicInteger();
        var factoryCount = new AtomicInteger();
        var callback = factory(INTEGER, () -> box(count.incrementAndGet()));
        Object erased = callback;
        with(context.new Using(erased), () -> {
            check(context.get() == callback && context.get() == callback && count.get() == 0, "Direct callback");
        });
        Object factory = factory(INTEGER_CALLABLE, () -> {
            factoryCount.incrementAndGet();
            return callback;
        });
        with(context.new Using(factory), () -> {
            check(context.get() == callback && context.get() == callback, "Factory returned a callback");
            check(count.get() == 0 && factoryCount.get() == 1, "Reading callback invoked it or its factory");
        });
        uninitialized(context);
    }

    private static void threadIsolation() throws Exception {
        var context = new Contextual<Integer>(INTEGER);
        Obtainable outer = context.new Using(box(11));
        var active = new CountDownLatch(1);
        var proceed = new CountDownLatch(1);
        var executor = Executors.newSingleThreadExecutor();
        outer.obtain();
        try {
            var worker = executor.submit(() -> {
                uninitialized(context);
                with(context.new Using(box(22)), () -> {
                    number(context, 22);
                    active.countDown();
                    await(proceed);
                    number(context, 22);
                });
                uninitialized(context);
            });
            try {
                if (!active.await(5, TimeUnit.SECONDS)) {
                    worker.get(5, TimeUnit.SECONDS);
                    throw fail("Worker did not enter binding");
                }
                number(context, 11);
            } finally {
                proceed.countDown();
            }
            worker.get(5, TimeUnit.SECONDS);
            number(context, 11);
        } finally {
            outer.release(null);
            executor.shutdownNow();
        }
        uninitialized(context);
    }

    private static void await(CountDownLatch latch) {
        try {
            check(latch.await(5, TimeUnit.SECONDS), "Thread handshake timed out");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new java.lang.AssertionError(interrupted);
        }
    }

    private static void with(Obtainable resource, Runnable action) {
        resource.obtain();
        Throwable failure = null;
        try {
            action.run();
        } catch (RuntimeException | Error thrown) {
            failure = thrown;
            throw thrown;
        } finally {
            resource.release(failure);
        }
    }

    private static <T> AbstractCallable<T> factory(TypeDescriptor result, Supplier<T> action) {
        return new AbstractCallable<T>(result, EMPTY, "factory", (short) -1) {
            @Override public T $call$() { return action.get(); }
        };
    }

    private static void uninitialized(Contextual<?> context) {
        try {
            context.get();
            throw fail("An unset context did not assert");
        } catch (ceylon.language.AssertionError failure) {
            check(failure.getMessage().contains("not properly initialized"), "Wrong Ceylon assertion description");
        }
    }

    private static void invalid(String message, Runnable action) {
        try {
            action.run();
            throw fail("Unsupported Java input was accepted");
        } catch (IllegalArgumentException failure) {
            check(message.equals(failure.getMessage()), "Wrong Java admission message");
        }
    }

    private static void expectSame(RuntimeException expected, Runnable action) {
        try {
            action.run();
            throw fail("Missing sentinel");
        } catch (RuntimeException failure) {
            check(failure == expected, "Wrong thrown instance");
        }
    }

    private static Integer box(long value) { return Integer.instance(value); }

    private static void number(Contextual<Integer> context, long expected) {
        Integer value = context.get();
        check(value != null && value.longValue() == expected, "Expected " + expected + ", got " + value);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw fail(message);
    }

    private static java.lang.AssertionError fail(String message) { return new java.lang.AssertionError(message); }
}
