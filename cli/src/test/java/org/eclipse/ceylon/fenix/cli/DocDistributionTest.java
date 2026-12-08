package org.eclipse.ceylon.fenix.cli;

import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("distribution")
class DocDistributionTest {
    @TempDir Path temp;
    @Test void documentsNamedModuleThroughSourceAlias() throws Exception {
        Path home = DistributionProcess.unpack(Path.of(System.getProperty("ceylon.distribution.zip")), temp.resolve("installed ceylon"));
        Path root = Files.createDirectories(temp.resolve("real sources"));
        Path source = Files.createDirectories(root.resolve("example"));
        Files.writeString(source.resolve("module.ceylon"), "module example \"1.0\" {}");
        Files.writeString(source.resolve("package.ceylon"), "shared package example;");
        Files.writeString(source.resolve("run.ceylon"), "\"Aliased API.\" shared void run() {}");
        try { Files.createSymbolicLink(temp.resolve("source"), root); }
        catch (java.io.IOException | UnsupportedOperationException unavailable) {
            Assumptions.assumeTrue(false, "Directory symlinks unavailable: " + unavailable);
        }
        var result = DistributionProcess.run(home, temp, true, List.of("doc", "--out", "docs", "--source-code", "--ignore-missing-doc", "example"));
        assertEquals(0, result.exit(), result.out() + result.err());
        assertTrue(Files.readString(temp.resolve("docs/example/1.0/module-doc/api/run.ceylon.html")).contains("Aliased API"));
    }
    @Test void documentsDefaultModuleWithoutADescriptor() throws Exception {
        Path home = DistributionProcess.unpack(Path.of(System.getProperty("ceylon.distribution.zip")), temp.resolve("installed ceylon"));
        Path root = Files.createDirectories(temp.resolve("source"));
        Files.writeString(root.resolve("run.ceylon"), "\"Default API.\" shared void run() { print(\"hello\"); }");
        var result = DistributionProcess.run(home, temp, true, List.of("doc", "--out", "docs", "--ignore-missing-doc", "default"));
        assertEquals(0, result.exit(), result.out() + result.err());
        String index = Files.readString(temp.resolve("docs/default/unversioned/module-doc/api/index.html"));
        assertTrue(index.contains("Default API"), index);
    }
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
                shared class Factory {
                    "Create with [[text]]."
                    shared new named("Input." String text) {}
                }
                """);
        Path dependencyDocs = Files.createDirectories(temp.resolve("dependency docs/ceylon/language/1.3.4-SNAPSHOT/module-doc/api"));
        Files.writeString(dependencyDocs.resolve("String.type.html"), "<html><body>String dependency API</body></html>");
        var result = DistributionProcess.run(home, temp, true, List.of("doc", "--out", "docs", "--source-code", "--link", "dependency docs", "--ignore-missing-doc", "--ignore-missing-throws", "example"));
        assertEquals(0, result.exit(), result.out() + result.err());
        Path api = temp.resolve("docs/example/1.0/module-doc/api");
        String index = Files.readString(api.resolve("index.html"));
        assertTrue(index.contains("<strong>API</strong>"), index);
        assertTrue(index.contains("Greeting.type.html"), index);
        String greeting = Files.readString(api.resolve("Greeting.type.html"));
        assertTrue(greeting.contains("Print the message"));
        assertTrue(greeting.contains(dependencyDocs.resolve("String.type.html").toFile().toURI().toString()), greeting);
        assertTrue(Files.readString(api.resolve(".resources/index.js")).contains("Greeting"));
        assertTrue(Files.readString(api.resolve("run.ceylon.html")).contains("Greeting"));
        assertFalse(Files.exists(api.resolve("Hidden.type.html")));
        assertTrue(Files.isRegularFile(api.resolve(".resources/ceylondoc.css")));
        String factory = Files.readString(api.resolve("Factory.type.html"));
        assertTrue(factory.contains("Factory.type.html#named-text"), factory);
        assertTrue(factory.contains("id='named-text'"), factory);
        assertFalse(factory.contains("Factory.named.type.html"), factory);
        var help = DistributionProcess.run(home, temp, true, List.of("help", "doc"));
        assertEquals(0, help.exit(), help.err()); assertTrue(help.out().contains("--classpath"));
        Files.writeString(source.resolve("module.ceylon"), "module example \"1.0\" { import absent \"1\"; }");
        var invalid = DistributionProcess.run(home, temp, true, List.of("doc", "example"));
        assertNotEquals(0, invalid.exit()); assertTrue(invalid.err().contains("absent"), invalid.err());
    }
}
