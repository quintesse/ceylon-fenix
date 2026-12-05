package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;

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

    static void packageClasses(Path classes, Path jar) throws IOException {
        Comparator<Path> order = Comparator.comparing(file -> classes.relativize(file).toString().replace(File.separatorChar, '/'));
        try (var files = Files.walk(classes);
             var archive = new JarOutputStream(Files.newOutputStream(jar))) {
            for (var file : files.filter(Files::isRegularFile).sorted(order).toList()) {
                var name = classes.relativize(file).toString().replace(File.separatorChar, '/');
                var entry = new JarEntry(name);
                entry.setTime(0);
                archive.putNextEntry(entry);
                Files.copy(file, archive);
                archive.closeEntry();
            }
        }
    }

    static void packageClasses(Map<String, byte[]> classes, Path jar) throws IOException {
        try (var archive = new JarOutputStream(Files.newOutputStream(jar))) {
            for (String name : new TreeSet<>(classes.keySet())) {
                var entry = new JarEntry(name); entry.setTime(0);
                archive.putNextEntry(entry); archive.write(classes.get(name)); archive.closeEntry();
            }
        }
    }

    static Path resolveOutput(Path output) throws IOException {
        var ancestor = output.getParent();
        while (!Files.exists(ancestor, LinkOption.NOFOLLOW_LINKS)) ancestor = ancestor.getParent();
        return ancestor.toRealPath().resolve(ancestor.relativize(output));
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
