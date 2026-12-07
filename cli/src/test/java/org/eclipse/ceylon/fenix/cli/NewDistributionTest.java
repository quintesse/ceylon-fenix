package org.eclipse.ceylon.fenix.cli;

import java.io.File;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

@org.junit.jupiter.api.Tag("distribution")
class NewDistributionTest {
    @TempDir Path temp;
    @ParameterizedTest @ValueSource(strings={"hello-world", "java-interop", "module", "simple"})
    void originalTemplatesCompileAndRun(String template) throws Exception {
        Path home = DistributionProcess.unpack(Path.of(System.getProperty("ceylon.distribution.zip")), temp.resolve("installed ceylon"));
        Path project = Files.createDirectories(temp.resolve("new project"));
        var args = new ArrayList<>(List.of("new", template));
        String module = "example." + template.replace('-', '_');
        if (template.equals("module")) args.addAll(List.of(module, "2.3"));
        else args.addAll(List.of("--module-name", module, "--module-version", "2.3", project.toString()));
        var created = DistributionProcess.run(home, project, true, args);
        assertEquals(0, created.exit(), created.out() + created.err()); assertTrue(created.out().startsWith("Created " + template));
        String cp = System.getProperty("ceylon.template.interop") + File.pathSeparator + System.getProperty("ceylon.sample.collection");
        var compiled = DistributionProcess.run(home, project, true, List.of("compile", "-p", cp, module));
        assertEquals(0, compiled.exit(), compiled.out() + compiled.err());
        var ran = DistributionProcess.run(home, project, true, List.of("run", "-p", project.resolve("modules") + File.pathSeparator + cp, module));
        assertEquals(0, ran.exit(), ran.out() + ran.err());
        assertEquals(switch(template) { case "hello-world" -> "Hello, World!\n"; case "java-interop" -> "Java Interop Test\n"; default -> ""; }, ran.out());
        Path run = project.resolve("source/" + module.replace('.', '/') + "/run.ceylon");
        String original = Files.readString(run);
        Files.writeString(run, original + "\n// User edit\n");
        var duplicate = DistributionProcess.run(home, project, true, args);
        assertNotEquals(0, duplicate.exit()); assertEquals(original + "\n// User edit\n", Files.readString(run));
        var help = DistributionProcess.run(home, project, true, List.of("help", "new"));
        assertEquals(0, help.exit(), help.err()); assertTrue(help.out().contains("hello-world"));
    }
}
