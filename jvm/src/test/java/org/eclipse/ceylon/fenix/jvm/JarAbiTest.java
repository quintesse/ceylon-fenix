package org.eclipse.ceylon.fenix.jvm;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JarAbiTest {
    @TempDir Path temp;

    @Test void pinnedRuntimeAgainstItselfHasNoDifferences() throws Exception {
        var path = RuntimeTestInputs.language();
        assertEquals(LanguageRuntime.UPSTREAM_LANGUAGE_SHA, LanguageRuntime.digest(Files.readAllBytes(path)));
        var before = JarAbi.inventory(path);
        assertTrue(before.keySet().stream().anyMatch(k -> k.startsWith("class ceylon/language/String.class")));
        assertTrue(before.keySet().stream().anyMatch(k -> k.contains("\tmetadata-visible")));
        assertTrue(JarAbi.compare(before, JarAbi.inventory(path)).isEmpty());
    }

    @Test void ignoresCodeDebugPrivateMembersAndArchiveOrder() throws Exception {
        var first = jar("first", "public class Api { public int value() { return 1; } private int hidden; }", true);
        var second = jar("second", "public class Api { private String hidden; public int value() { return 99; } }", false);
        assertEquals(JarAbi.inventory(first), JarAbi.inventory(second));
    }

    @Test void reportsDescriptorsSignaturesFlagsConstantsAndClassChanges() throws Exception {
        var first = JarAbi.inventory(jar("before", """
                public class Api {
                    public static final int C = 1;
                    protected java.util.List<String> values;
                    public Number value() { return null; }
                    protected static class Nested {}
                }
                class Removed {}
                """, false));
        var second = JarAbi.inventory(jar("after", """
                public final class Api {
                    public static final int C = 2;
                    protected java.util.List<Integer> values;
                    public Integer value() { return null; }
                    public static class Nested {}
                }
                class Added {}
                """, false));
        var differences = JarAbi.compare(first, second);
        for (String property : List.of("signature", "flags", "inner-flags", "constant"))
            assertTrue(differences.stream().anyMatch(d -> d.key().endsWith("\t" + property)), property);
        assertTrue(differences.stream().anyMatch(d -> d.kind().equals("method-removed") && d.key().contains("()Ljava/lang/Number;")));
        assertTrue(differences.stream().anyMatch(d -> d.kind().equals("method-added") && d.key().contains("()Ljava/lang/Integer;")));
        assertTrue(differences.stream().anyMatch(d -> d.kind().equals("class-removed") && d.key().contains("Removed.class")));
        assertTrue(differences.stream().anyMatch(d -> d.kind().equals("class-added") && d.key().contains("Added.class")));
        assertEquals(differences, JarAbi.compare(first, second));
    }

    @Test void metadataIncludesNestedArraysEnumsClassesDefaultsAndParameters() throws Exception {
        String source = """
                import org.eclipse.ceylon.compiler.java.metadata.Probe;
                @Probe(text="%s", nested=@Probe.Nested("nested"), types={String.class, Integer.class}, choice=Probe.Choice.ONE)
                public class Api {
                    public void call(@Probe(text="%s") String argument) {}
                }
                """;
        var first = JarAbi.inventory(jar("metaBefore", source.formatted("before\\nvalue", "before"), false));
        var second = JarAbi.inventory(jar("metaAfter", source.formatted("after\\tvalue", "after"), false));
        var changes = JarAbi.compare(first, second);
        assertEquals(2, changes.size(), changes.toString());
        assertTrue(changes.stream().anyMatch(d -> d.key().endsWith("metadata-visible-parameter-0")));
        assertTrue(changes.stream().anyMatch(d -> d.key().startsWith("class Api.class")));
        assertTrue(first.values().stream().anyMatch(v -> v.contains("nested") && v.contains("Ljava/lang/String;") && v.contains("ONE")));
        assertTrue(first.keySet().stream().anyMatch(k -> k.endsWith("\tannotation-default")));
        assertTrue(first.values().stream().noneMatch(v -> v.contains("\n") || v.contains("\t")));
    }

    @Test void malformedClassIsAnInputError() throws Exception {
        var jar = temp.resolve("invalid.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(jar))) {
            out.putNextEntry(new JarEntry("Broken.class")); out.write(new byte[24]); out.closeEntry();
        }
        assertThrows(IOException.class, () -> JarAbi.inventory(jar));
    }

    private Path jar(String name, String source, boolean debug) throws Exception {
        Path root = Files.createDirectory(temp.resolve(name));
        Path api = root.resolve("Api.java"); Files.writeString(api, source);
        Path annotation = root.resolve("org/eclipse/ceylon/compiler/java/metadata/Probe.java");
        Files.createDirectories(annotation.getParent());
        Files.writeString(annotation, """
                package org.eclipse.ceylon.compiler.java.metadata;
                import java.lang.annotation.*;
                @Retention(RetentionPolicy.RUNTIME)
                @Target({ElementType.TYPE, ElementType.METHOD, ElementType.FIELD, ElementType.PARAMETER})
                public @interface Probe {
                    String text() default "";
                    Nested nested() default @Nested("default");
                    Class<?>[] types() default {};
                    Choice choice() default Choice.ONE;
                    enum Choice { ONE, TWO }
                    @interface Nested { String value(); }
                }
                """);
        Path classes = Files.createDirectory(root.resolve("classes"));
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "-proc:none", debug ? "-g" : "-g:none", "-d", classes.toString(), api.toString(), annotation.toString()));
        Path jar = root.resolve("api.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(jar)); var files = Files.walk(classes)) {
            var entries = files.filter(Files::isRegularFile).sorted(debug ? Comparator.reverseOrder() : Comparator.naturalOrder()).toList();
            for (var file : entries) {
                out.putNextEntry(new JarEntry(classes.relativize(file).toString().replace('\\', '/')));
                Files.copy(file, out); out.closeEntry();
            }
        }
        return jar;
    }
}
