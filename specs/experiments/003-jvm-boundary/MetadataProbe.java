// Investigation only. Compile two original annotation sources; do not copy/import a loader.
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.lang.classfile.*;
import java.util.*;
import javax.tools.*;

public class MetadataProbe {
    public static void main(String[] args) throws Exception {
        Path legacy = Path.of(args[0]).toAbsolutePath();
        Path out = Path.of(args[1]).toAbsolutePath();
        Files.createDirectories(out);
        Path metadata = legacy.resolve("model/src/org/eclipse/ceylon/compiler/java/metadata");
        var javac = ToolProvider.getSystemJavaCompiler();
        try (var fm = javac.getStandardFileManager(null, Locale.ROOT, StandardCharsets.UTF_8)) {
            fm.setLocationFromPaths(StandardLocation.CLASS_PATH, List.of());
            fm.setLocationFromPaths(StandardLocation.SOURCE_PATH, List.of());
            fm.setLocationFromPaths(StandardLocation.CLASS_OUTPUT, List.of(out));
            if (!javac.getTask(null, fm, null, List.of("--release", "25", "-proc:none"), null,
                    fm.getJavaFileObjectsFromPaths(List.of(metadata.resolve("Ceylon.java"), metadata.resolve("TypeInfo.java")))).call())
                throw new AssertionError("Annotation compilation");
            Path fixture = out.resolve("MetadataFixture.java");
            Files.writeString(fixture, """
                @org.eclipse.ceylon.compiler.java.metadata.Ceylon(major=8)
                public class MetadataFixture {
                    @org.eclipse.ceylon.compiler.java.metadata.TypeInfo("ceylon.language::String|ceylon.language::Integer")
                    public static Object union() { return "fixture"; }
                }
                """);
            fm.setLocationFromPaths(StandardLocation.CLASS_PATH, List.of(out));
            if (!javac.getTask(null, fm, null, List.of("--release", "25", "-proc:none"), null,
                    fm.getJavaFileObjectsFromPaths(List.of(fixture))).call()) throw new AssertionError("Fixture compilation");
        }
        // Inspection uses bytes only. Annotation classes never enter this process's classpath.
        var model = ClassFile.of().parse(out.resolve("MetadataFixture.class"));
        var method = model.methods().stream().filter(m -> m.methodName().equalsString("union")).findFirst().orElseThrow();
        var annotation = method.findAttribute(Attributes.runtimeVisibleAnnotations()).orElseThrow().annotations().getFirst();
        String union = ((AnnotationValue.OfString) annotation.elements().getFirst().value()).stringValue();
        if (!method.methodType().equalsString("()Ljava/lang/Object;") || !union.equals("ceylon.language::String|ceylon.language::Integer"))
            throw new AssertionError("Metadata mismatch");
        System.out.println("JVM descriptor: " + method.methodType().stringValue());
        System.out.println("Original TypeInfo annotation: " + union);
        System.out.println("Ceylon marker: " + model.findAttribute(Attributes.runtimeVisibleAnnotations()).orElseThrow().annotations().getFirst().className().stringValue());
    }
}
