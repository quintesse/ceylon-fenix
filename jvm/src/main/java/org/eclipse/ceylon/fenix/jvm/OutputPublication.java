package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.List;

/** Bounded recovery for access denial at the final, non-replacing directory move only. */
final class OutputPublication {
    @FunctionalInterface interface Move { void move(Path stage, Path output) throws IOException; }
    @FunctionalInterface interface Delay { void sleep(long millis) throws InterruptedException; }

    private final Move move;
    private final Delay delay;

    OutputPublication() { this((stage, output) -> Files.move(stage, output), Thread::sleep); }
    OutputPublication(Move move, Delay delay) { this.move = move; this.delay = delay; }

    void publish(Path stage, Path output) throws IOException {
        var backoff = List.of(25L, 75L, 200L, 500L);
        for (int attempt = 0; ; attempt++) {
            checkDestination(output);
            checkInterrupted();
            try {
                // Neither REPLACE_EXISTING nor ATOMIC_MOVE: the latter may replace
                // a destination even without REPLACE_EXISTING on some providers.
                move.move(stage, output);
                return;
            } catch (AccessDeniedException denied) {
                checkDestination(output);
                if (attempt == backoff.size()) throw denied;
                checkInterrupted();
                try {
                    delay.sleep(backoff.get(attempt));
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    var failure = new InterruptedIOException("Interrupted while publishing output: " + output);
                    failure.initCause(interrupted);
                    throw failure;
                }
            }
        }
    }

    private static void checkDestination(Path output) throws FileAlreadyExistsException {
        if (Files.exists(output, LinkOption.NOFOLLOW_LINKS))
            throw new FileAlreadyExistsException(output.toString());
    }
    private static void checkInterrupted() throws InterruptedIOException {
        if (Thread.currentThread().isInterrupted())
            throw new InterruptedIOException("Interrupted while publishing output");
    }
}
