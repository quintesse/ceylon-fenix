package org.eclipse.ceylon.fenix.cli;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DocDistributionTest {
    @TempDir Path temp;
    @Test void rendersAnnotationsTypesLinksSearchAndSourceThroughDistribution() throws Exception {
        Path home = DistributionProcess.unpack(Path.of(System.getProperty("ceylon.distribution.zip")), temp.resolve("installed ceylon"));
        Path source = Files.createDirectories(temp.resolve("source/example"));
        Files.writeString(source.resolve("module.ceylon"), "\"Example **API**.\" module example \"1.0\" {}");
        Files.writeString(source.resolve("package.ceylon"), "\"Example package.\" shared package example;");
        Files.writeString(source.resolve("run.ceylon"), """
                "A documented **class**."
                shared class Greeting(shared String message) {
                    "Print the message."
                    shared void say() { print(message); }
                }
                "Use [[Greeting]]."
                shared void run() { Greeting("Hello").say(); }
                class Hidden() {}
                """);
        var result = DistributionProcess.run(home, temp, true, List.of("doc", "--out", "docs", "--source-code", "--ignore-missing-doc", "--ignore-missing-throws", "example"));
        assertEquals(0, result.exit(), result.out() + result.err());
        Path api = temp.resolve("docs/example/1.0/module-doc/api");
        String index = Files.readString(api.resolve("index.html"));
        assertTrue(index.contains("<strong>API</strong>"), index);
        assertTrue(index.contains("Greeting.type.html"), index);
        assertTrue(Files.readString(api.resolve("Greeting.type.html")).contains("Print the message"));
        assertTrue(Files.readString(api.resolve(".resources/index.js")).contains("Greeting"));
        assertTrue(Files.readString(api.resolve("run.ceylon.html")).contains("Greeting"));
        assertFalse(Files.exists(api.resolve("Hidden.type.html")));
        assertTrue(Files.isRegularFile(api.resolve(".resources/ceylondoc.css")));
        var help = DistributionProcess.run(home, temp, true, List.of("help", "doc"));
        assertEquals(0, help.exit(), help.err()); assertTrue(help.out().contains("--classpath"));
        Files.writeString(source.resolve("module.ceylon"), "module example \"1.0\" { import absent \"1\"; }");
        var invalid = DistributionProcess.run(home, temp, true, List.of("doc", "example"));
        assertNotEquals(0, invalid.exit()); assertTrue(invalid.err().contains("absent"), invalid.err());
    }
}
