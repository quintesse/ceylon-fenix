package org.eclipse.ceylon.fenix.cli;

import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

/** One installed-command compile/run smoke; the full matrix is distributionTests. */
class DistributionSmokeTest {
    @TempDir Path temp;
    @Test void installedHello() throws Exception {
        Path home = DistributionProcess.unpack(Path.of(System.getProperty("ceylon.distribution.zip")), temp.resolve("installed ceylon"));
        Path source = Files.createDirectories(temp.resolve("source/hello"));
        Files.writeString(source.resolve("module.ceylon"), "module hello \"1\" {}");
        Files.writeString(source.resolve("run.ceylon"), "shared void run() { print(\"Hello, World!\"); }");
        var compiled = DistributionProcess.run(home, temp, true, List.of("compile", "hello"));
        assertEquals(0, compiled.exit(), compiled.out() + compiled.err());
        var run = DistributionProcess.run(home, temp, true, List.of("run", "hello"));
        assertEquals(0, run.exit(), run.err());
        assertEquals("Hello, World!\n", run.out());
    }
}
