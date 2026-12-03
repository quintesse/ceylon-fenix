package org.eclipse.ceylon.fenix.jvm;

import java.time.Duration;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Test-only boundary: deadlines never wait for stuck participant cleanup. */
public final class BoundedConcurrency {
    private BoundedConcurrency() {}

    static ExecutorService daemonPool(int workers) {
        return Executors.newFixedThreadPool(workers, task -> {
            var thread = new Thread(task, "fenix-bounded-test");
            thread.setDaemon(true);
            return thread;
        });
    }

    static <T> T within(Duration timeout, Callable<T> exercise) throws Exception {
        var coordinator = daemonPool(1);
        var result = coordinator.submit(exercise);
        try {
            return result.get(timeout.toNanos(), TimeUnit.NANOSECONDS);
        } catch (ExecutionException failure) {
            if (failure.getCause() instanceof Error error) throw error;
            if (failure.getCause() instanceof Exception exception) throw exception;
            throw new AssertionError(failure.getCause());
        } finally {
            result.cancel(true);
            // Class initialization ignores interruption. Neither this coordinator
            // nor participant pools may await termination; all workers are daemon.
            coordinator.shutdownNow();
        }
    }

    private static final CyclicBarrier ready = new CyclicBarrier(2);
    private static final AtomicInteger entered = new AtomicInteger();
    private static Object initialize(String other) throws Exception {
        entered.incrementAndGet();
        ready.await();
        Class.forName(other);
        return new Object();
    }
    private static final class Left {
        static final Object value;
        static { try { value = initialize(Right.class.getName()); } catch (Exception e) { throw new ExceptionInInitializerError(e); } }
    }
    private static final class Right {
        static final Object value;
        static { try { value = initialize(Left.class.getName()); } catch (Exception e) { throw new ExceptionInInitializerError(e); } }
    }

    /** Deliberate cycle runs in a killable child, never in a Gradle test worker. */
    public static void main(String[] args) throws Exception {
        try {
            within(Duration.ofSeconds(1), () -> {
                var participants = daemonPool(2);
                try {
                    var left = participants.submit(() -> Left.value);
                    var right = participants.submit(() -> Right.value);
                    left.get();
                    right.get();
                    throw new AssertionError("Expected a reciprocal class-initialization cycle");
                } finally {
                    participants.shutdownNow();
                }
            });
        } catch (TimeoutException expected) {
            if (entered.get() != 2) throw new AssertionError("Both class initializers must have started", expected);
            System.err.println("Both initializers started; bounded exercise timed out");
            // Uncaught failure must exit naturally despite the stuck daemon tasks.
            throw expected;
        }
    }
}
