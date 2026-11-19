package org.eclipse.ceylon.fenix.jvm;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LanguageLibraryBuilderTest {
    @Test void rejectsMissingAndModifiedNativeInputsBeforeStaging(@TempDir Path directory) {
        var output = directory.resolve("unpublished/slice.jar");
        var missing = assertThrows(IOException.class, () -> LanguageLibraryBuilder.build(output,
                name -> name.endsWith("/Name.java") ? null : LanguageLibraryBuilder.resource(name)));
        assertTrue(missing.getMessage().contains("Missing pinned library input"), missing.getMessage());
        assertTrue(missing.getMessage().endsWith("/Name.java"), missing.getMessage());
        var mismatch = assertThrows(IOException.class, () -> LanguageLibraryBuilder.build(output,
                name -> name.endsWith("/className_.java") ? new ByteArrayInputStream(new byte[] {0})
                        : LanguageLibraryBuilder.resource(name)));
        assertTrue(mismatch.getMessage().contains("Pinned library input mismatch"), mismatch.getMessage());
        assertTrue(mismatch.getMessage().endsWith("/className_.java"), mismatch.getMessage());
        assertFalse(Files.exists(output.getParent()));
    }

    @Test void rejectsMissingOrModifiedBoxedIntegerInputsAndPreservesDestination(@TempDir Path directory)
            throws IOException {
        var output = directory.resolve("unpublished/boxed.jar");
        var missing = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithBoxedInteger(output,
                name -> name.equals("numeric/Integer.box") ? null : LanguageLibraryBuilder.resource(name)));
        assertEquals("Missing pinned native input: Integer.box", missing.getMessage());
        var mismatch = assertThrows(IllegalStateException.class, () -> LanguageLibraryBuilder.buildWithBoxedInteger(output,
                name -> name.equals("numeric/Integer.java") ? new ByteArrayInputStream(new byte[] {0})
                        : LanguageLibraryBuilder.resource(name)));
        assertEquals("Pinned native input mismatch: Integer.java", mismatch.getMessage());
        assertFalse(Files.exists(output.getParent()));

        var existing = Files.writeString(directory.resolve("existing.jar"), "existing contents");
        assertThrows(FileAlreadyExistsException.class, () -> LanguageLibraryBuilder.buildWithBoxedInteger(existing,
                name -> { throw new AssertionError("Read input before rejecting an existing destination"); }));
        assertEquals("existing contents", Files.readString(existing));
    }
}
