package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class OutputPublicationTest {
    @TempDir Path dir;
    private Path stage() throws IOException {
        Path stage = Files.createDirectory(dir.resolve("stage"));
        Files.writeString(stage.resolve("artifact"), "complete");
        return stage;
    }
    @Test void transientDenialThenSuccess() throws Exception {
        Path stage = stage(), output = dir.resolve("output");
        var delays = new ArrayList<Long>();
        int[] attempts = {0};
        new OutputPublication((s, o) -> {
            if (++attempts[0] <= 2) throw new AccessDeniedException(s.toString());
            Files.move(s, o);
        }, delays::add).publish(stage, output);
        assertEquals(3, attempts[0]); assertEquals(List.of(25L, 75L), delays);
        assertEquals("complete", Files.readString(output.resolve("artifact")));
        assertFalse(Files.exists(stage));
    }
    @Test void persistentDenialExhaustsFixedBudget() throws Exception {
        Path stage = stage(), output = dir.resolve("output");
        var denied = new AccessDeniedException(stage.toString());
        var delays = new ArrayList<Long>();
        int[] attempts = {0};
        var publication = new OutputPublication((s, o) -> { attempts[0]++; throw denied; }, delays::add);
        assertSame(denied, assertThrows(AccessDeniedException.class, () -> publication.publish(stage, output)));
        assertEquals(5, attempts[0]); assertEquals(List.of(25L, 75L, 200L, 500L), delays);
        assertEquals(800, delays.stream().mapToLong(Long::longValue).sum());
        assertFalse(Files.exists(output)); assertEquals("complete", Files.readString(stage.resolve("artifact")));
    }
    @Test void destinationAppearingDuringDelayIsPreserved() throws Exception {
        for (boolean directory : List.of(false, true)) {
            Path stage = Files.createTempDirectory(dir, "stage"), output = dir.resolve("output-" + directory);
            int[] attempts = {0};
            var publication = new OutputPublication((s, o) -> {
                attempts[0]++; throw new AccessDeniedException(s.toString());
            }, millis -> {
                try {
                    Path sentinel = directory ? Files.createDirectory(output).resolve("sentinel") : output;
                    Files.writeString(sentinel, "keep");
                } catch (IOException e) { throw new UncheckedIOException(e); }
            });
            assertThrows(FileAlreadyExistsException.class, () -> publication.publish(stage, output));
            assertEquals(1, attempts[0]);
            assertEquals("keep", Files.readString(directory ? output.resolve("sentinel") : output));
        }
    }
    @Test void destinationAppearingAtMoveStopsBeforeDelay() throws Exception {
        Path stage = stage(), output = dir.resolve("output");
        var publication = new OutputPublication((s, o) -> {
            Files.writeString(o, "keep"); throw new AccessDeniedException(s.toString());
        }, millis -> fail("Existing destination must stop retries"));
        assertThrows(FileAlreadyExistsException.class, () -> publication.publish(stage, output));
        assertEquals("keep", Files.readString(output));
    }
    @Test void moveStillProtectsDestinationCreatedAfterExistenceCheck() throws Exception {
        Path stage = stage(), output = dir.resolve("output");
        var publication = new OutputPublication((s, o) -> {
            Files.writeString(o, "keep"); Files.move(s, o);
        }, millis -> fail("Destination race must not be retried"));
        assertThrows(FileAlreadyExistsException.class, () -> publication.publish(stage, output));
        assertEquals("keep", Files.readString(output));
    }
    @Test void unrelatedIoIsNotRetried() throws Exception {
        Path stage = stage(), output = dir.resolve("output");
        var failure = new IOException("unrelated");
        int[] attempts = {0};
        var publication = new OutputPublication((s, o) -> { attempts[0]++; throw failure; },
                millis -> fail("Unrelated I/O must not delay"));
        assertSame(failure, assertThrows(IOException.class, () -> publication.publish(stage, output)));
        assertEquals(1, attempts[0]); assertFalse(Files.exists(output));
    }
    @Test void interruptedDelayRestoresFlagAndStops() throws Exception {
        Path stage = stage(), output = dir.resolve("output");
        int[] attempts = {0};
        var interrupted = new InterruptedException("stop");
        var publication = new OutputPublication((s, o) -> {
            attempts[0]++; throw new AccessDeniedException(s.toString());
        }, millis -> { throw interrupted; });
        try {
            var failure = assertThrows(InterruptedIOException.class, () -> publication.publish(stage, output));
            assertSame(interrupted, failure.getCause()); assertTrue(Thread.currentThread().isInterrupted());
            assertEquals(1, attempts[0]); assertFalse(Files.exists(output));
        } finally { Thread.interrupted(); }
    }
    @Test void existingInterruptStopsWithoutMoveOrDelay() throws Exception {
        Path stage = stage(), output = dir.resolve("output");
        var publication = new OutputPublication((s, o) -> fail("Interrupted publication must not move"),
                millis -> fail("Interrupted publication must not delay"));
        try {
            Thread.currentThread().interrupt();
            assertThrows(InterruptedIOException.class, () -> publication.publish(stage, output));
            assertTrue(Thread.currentThread().isInterrupted()); assertFalse(Files.exists(output));
        } finally { Thread.interrupted(); }
    }
}
