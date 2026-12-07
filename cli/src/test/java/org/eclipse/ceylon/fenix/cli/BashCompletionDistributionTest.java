package org.eclipse.ceylon.fenix.cli;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("distribution")
class BashCompletionDistributionTest {
    @TempDir Path temp;
    @Test void suggestsToolsOptionsAndLocalPaths() throws Exception {
        Path home = DistributionProcess.unpack(Path.of(System.getProperty("ceylon.distribution.zip")), temp.resolve("installed ceylon"));
        assertTrue(Files.isRegularFile(home.resolve("contrib/ceylon-completion.bash")));
        assertEquals("fat-jar \n", complete(home, "1", "ceylon", "fat"));
        assertEquals("--module-path\\= \n", complete(home, "2", "ceylon", "compile", "--module-p"));
        assertEquals("--confirm=none \n", complete(home, "2", "ceylon", "version", "--confirm=n"));
        String tools = complete(home, "1", "ceylon", "");
        assertTrue(tools.contains("doc\n")); assertTrue(tools.contains("new\n")); assertFalse(tools.contains("bash-completion"));
        Files.createDirectories(temp.resolve("output folders/nested dir"));
        String path = complete(home, "2", "ceylon", "compile", "--out=output folders/nest");
        assertEquals("--out=output folders/nested dir/ \n", path);
        assertEquals("", complete(home, "2", "ceylon", "compile", "--nonexistent=x"));
        assertEquals("", complete(home, "3", "ceylon", "compile", "--", "--module-p"));
    }
    String complete(Path home, String index, String... words) throws Exception {
        var args = new ArrayList<>(List.of("bash-completion", "--cword=" + index, "--")); args.addAll(List.of(words));
        var result = DistributionProcess.run(home, temp, true, args);
        assertEquals(0, result.exit(), result.out() + result.err()); assertEquals("", result.err()); return result.out();
    }
}
