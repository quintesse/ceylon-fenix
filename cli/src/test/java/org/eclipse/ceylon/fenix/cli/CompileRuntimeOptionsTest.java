package org.eclipse.ceylon.fenix.cli;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class CompileRuntimeOptionsTest {
    @TempDir Path temp;
    @Test void missingRuntimeIsAnInputErrorForApplicationsAndLibraries() throws Exception {
        Path source = Files.writeString(temp.resolve("run.ceylon"), "shared void run(){}");
        for (boolean library : List.of(false, true)) {
            Path output = temp.resolve(library ? "library.jar" : "application");
            var arguments = new ArrayList<>(List.of("--out", output.toString(), "--source-root", temp.toString()));
            arguments.addAll(library ? List.of("--library") : List.of("--entry", "run")); arguments.add(source.toString());
            var out = new ByteArrayOutputStream(); var err = new ByteArrayOutputStream();
            assertEquals(2, CompileCommand.run(arguments.toArray(String[]::new), new PrintStream(out), new PrintStream(err)));
            assertEquals("", out.toString()); assertTrue(err.toString().contains("--language-runtime"));
            assertFalse(Files.exists(output));
        }
    }
}
