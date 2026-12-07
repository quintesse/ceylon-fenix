package org.eclipse.ceylon.fenix.cli;

import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("distribution")
class VersionDistributionTest {
    @TempDir Path temp;
    Path home;
    @BeforeEach void unpack() throws Exception {
        home = DistributionProcess.unpack(Path.of(System.getProperty("ceylon.distribution.zip")), temp.resolve("installed ceylon"));
    }
    Path source(String name, String content) throws Exception {
        Path path = temp.resolve("source/" + name); Files.createDirectories(path.getParent()); return Files.writeString(path, content);
    }
    DistributionProcess.Result command(String... args) throws Exception {
        var result = DistributionProcess.run(home, temp, true, List.of(args));
        assertEquals(0, result.exit(), result.out() + result.err()); return result;
    }
    @Test void updatesOwnModuleAndImportsByNameAndCoordinatesThenCompiles() throws Exception {
        Path lib = source("lib/module.ceylon", "// keep 1.0\r\nmodule lib \"1.0\" {} // trailing comment\r\n");
        source("lib/package.ceylon", "shared package lib;"); source("lib/message.ceylon", "shared String message = \"versioned\";");
        Path app = source("app/module.ceylon", "// Café 1.0\r\nmodule app \"9\" {\r\n    shared import lib \"1.0\"; // keep\r\n}\r\n");
        Path client = source("client/module.ceylon", "module client \"9\" { import \"lib:lib\" \"1.0\"; }");
        source("app/run.ceylon", "import lib { message } shared void run() { print(message); }");
        source("client/run.ceylon", "import lib { message } shared void run() { print(message); }");
        assertEquals("app/9\nclient/9\nlib/1.0\n", command("version").out());
        assertEquals("lib/1.0\napp/9 depends on lib/1.0\nclient/9 depends on lib:lib/1.0\n", command("version", "--dependencies", "lib").out());
        command("version", "--set", "2.0", "--confirm=none", "lib");
        assertEquals("// keep 1.0\r\nmodule lib \"2.0\" {} // trailing comment\r\n", Files.readString(lib));
        assertEquals("// Café 1.0\r\nmodule app \"9\" {\r\n    shared import lib \"2.0\"; // keep\r\n}\r\n", Files.readString(app));
        assertEquals("module client \"9\" { import \"lib:lib\" \"2.0\"; }", Files.readString(client));
        command("compile", "lib", "app");
        command("compile", "-p", "modules/lib.jar", "client");
        assertEquals("versioned\n", command("run", "app").out());
        assertEquals("versioned\n", command("run", "client").out());
        command("version", "--set=3.0", "--confirm=none", "--no-update-dependencies", "lib");
        assertTrue(Files.readString(app).contains("lib \"2.0\""));
        assertEquals("lib/3.0\n", command("version", "lib").out());
        assertTrue(command("help", "version").out().contains("--set"));
    }
    @Test void validatesEveryDescriptorAndRetainsEncoding() throws Exception {
        Path first = source("first/module.ceylon", "");
        Files.writeString(first, "// Café\r\nmodule first \"1\" {}\r\n", StandardCharsets.UTF_16);
        command("version", "--encoding=UTF-16", "--set=2", "--confirm=none");
        assertEquals("// Café\r\nmodule first \"2\" {}\r\n", Files.readString(first, StandardCharsets.UTF_16));
        assertEquals("first/2\n", command("version", "--encoding=UTF-16").out());
        byte[] before = Files.readAllBytes(first);
        Path broken = source("broken/module.ceylon", ""); Files.writeString(broken, "module broken", StandardCharsets.UTF_16);
        var invalid = DistributionProcess.run(home, temp, true, List.of("version", "--encoding=UTF-16", "--set=3", "--confirm=none"));
        assertNotEquals(0, invalid.exit()); assertArrayEquals(before, Files.readAllBytes(first));
    }
}
