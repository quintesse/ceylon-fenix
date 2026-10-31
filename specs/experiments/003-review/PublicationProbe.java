import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import javax.tools.*;

/** JDK-only directory-publication investigation; no Fenix classes or dependencies. */
public class PublicationProbe {
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory(Files.createDirectories(Path.of(args[0])), "publication-");
        System.out.println("Evidence: " + root);
        int firstFailures = 0, persistentFailures = 0;
        for (String mode : List.of("plain", "javac")) {
            for (int i = 0; i < 30; i++) {
                Path stage = Files.createTempDirectory(root, ".fenix-staging-");
                Path classes = Files.createDirectory(stage.resolve("classes"));
                Path source = stage.resolve("src/org/eclipse/ceylon/fenix/generated/Program.java");
                Files.createDirectories(source.getParent());
                Files.writeString(source, "package org.eclipse.ceylon.fenix.generated; public class Program { public static void main(String[] args) { System.out.println(42); } }");
                Files.writeString(stage.resolve("source-map.tsv"), "probe\n");
                if (mode.equals("javac")) {
                    var compiler = ToolProvider.getSystemJavaCompiler();
                    try (var manager = compiler.getStandardFileManager(null, Locale.ROOT, StandardCharsets.UTF_8)) {
                        manager.setLocationFromPaths(StandardLocation.CLASS_PATH, List.of());
                        manager.setLocationFromPaths(StandardLocation.SOURCE_PATH, List.of());
                        manager.setLocationFromPaths(StandardLocation.ANNOTATION_PROCESSOR_PATH, List.of());
                        manager.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(classes));
                        if (!compiler.getTask(null, manager, null, List.of("--release", "25", "-proc:none", "-implicit:none"), null,
                                manager.getJavaFileObjectsFromPaths(List.of(source))).call()) throw new AssertionError("javac failed");
                    }
                } else Files.write(classes.resolve("dummy.class"), new byte[]{1, 2, 3});
                Path output = root.resolve(mode + "-" + i);
                long start = System.nanoTime();
                try { Files.move(stage, output); }
                catch (AccessDeniedException first) {
                    firstFailures++;
                    System.out.println("DENIED " + mode + "[" + i + "] " + first);
                    boolean moved = false;
                    for (int delay : new int[]{50, 200, 1000}) {
                        Thread.sleep(delay);
                        try {
                            Files.move(stage, output); moved = true;
                            System.out.printf(Locale.ROOT, "RECOVERED after %.1f ms%n", (System.nanoTime() - start) / 1e6);
                            break;
                        } catch (AccessDeniedException repeated) { }
                    }
                    if (!moved) { persistentFailures++; System.out.println("STILL DENIED " + stage); }
                }
            }
        }
        System.out.println("Initial access-denied failures=" + firstFailures + "; persistent=" + persistentFailures + "; attempts=60");
    }
}
