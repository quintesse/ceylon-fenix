package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.function.Function;
import java.util.jar.*;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSlice;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSlice.AnnotationProjection;

/** Builds the pinned mixed-source language slice using only the staged compiler and JDK. */
public final class LanguageLibraryBuilder {
    private static final String REVISION = "060c4faecbcf0f334565832354683b4bb1d31e2c";
    private static final String METADATA = "org/eclipse/ceylon/compiler/java/metadata/";
    private static final String LICENSE_HASH = "cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30";
    private record Pin(String resource, String upstream, String digest) {}
    private static final List<Pin> PINS = List.of(
            new Pin("ceylon/language/className_.java", "language/runtime/ceylon/language/className_.java",
                    "01ecff360f33224864e52d170a169defe3f4e4d45083f6f3646da7d07830c25f"),
            metadata("Ceylon", "f7cd20e1b8a4b3cd5d7cf60e8bc40824eeec03bb163abb850966c72c1b3c7c1b"),
            metadata("Ignore", "615e561cb47bb4b1a2c2168f456287544ce62b5b8b965e6e3b03faa4d0078250"),
            metadata("Method", "38b960bb18fac64fa6db23f693a9c5535ee70aaeefbecf9657b7aabd1e864687"),
            metadata("Name", "bdcb7cee6bfbb99e913d58463364a33e5bada3758b1bc392f85932304739821d"),
            metadata("TypeInfo", "4d988d2ec2b3ac151ced14ec33194f82cdd194ef031de605751e3b1d7133206f"),
            new Pin("META-INF/licenses/language-LICENSE", "language/LICENSE", LICENSE_HASH),
            new Pin("META-INF/licenses/model-LICENSE", "model/LICENSE", LICENSE_HASH));

    private LanguageLibraryBuilder() {}

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Usage: LanguageLibraryBuilder <new-output.jar>");
            System.exit(2);
        }
        try {
            build(Path.of(args[0]));
        } catch (IOException | IllegalArgumentException | IllegalStateException failure) {
            System.err.println(failure.getMessage());
            System.exit(1);
        }
    }

    public static void build(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource);
    }

    static InputStream resource(String name) {
        return LanguageLibraryBuilder.class.getResourceAsStream("library/" + name);
    }

    static void build(Path outputJar, Function<String, InputStream> resources) throws IOException {
        var output = outputJar.toAbsolutePath().normalize();
        if (Files.exists(output, LinkOption.NOFOLLOW_LINKS)) throw new FileAlreadyExistsException(output.toString());
        if (output.getParent() == null) throw new IllegalArgumentException("Output must have a parent directory");

        var inputs = new LinkedHashMap<Pin, byte[]>();
        for (var pin : PINS) inputs.put(pin, readPinned(pin, resources));
        var checked = VerifiedLanguageSlice.check();
        var diagnostics = new ArrayList<Diagnostic>();
        var getter = new ScalarLowering(diagnostics).lowerFinishedGetter(checked.finished());
        var generated = new TreeMap<>(JavaEmitter.emitFinished(getter));
        for (var annotation : checked.annotations())
            generated.put("ceylon/language/" + annotation.owner() + ".java", project(annotation));

        Files.createDirectories(output.getParent());
        var stage = Files.createTempDirectory(output.getParent(), ".fenix-library-");
        try {
            var sources = stage.resolve("src");
            var classes = Files.createDirectory(stage.resolve("classes"));
            var javaFiles = new ArrayList<Path>();
            var provenance = new TreeMap<>(VerifiedLanguageSlice.sourceDigests());
            for (var entry : generated.entrySet())
                javaFiles.add(write(sources.resolve(entry.getKey()), entry.getValue().getBytes(StandardCharsets.UTF_8)));
            for (var entry : inputs.entrySet()) {
                var pin = entry.getKey();
                provenance.put(pin.upstream(), pin.digest());
                if (pin.resource().endsWith(".java")) javaFiles.add(write(sources.resolve(pin.resource()), entry.getValue()));
                else write(classes.resolve(pin.resource()), entry.getValue());
            }
            var listener = new DiagnosticCollector<JavaFileObject>();
            var writer = new StringWriter();
            if (!IsolatedJavac.compile(javaFiles, classes, List.of(), listener, writer, manager -> manager))
                throw new IllegalStateException("Language library javac failed: " + listener.getDiagnostics() + "\n" + writer);
            verifyNativeBinding(classes, checked.nativeName());
            var record = new StringBuilder("upstream-revision\t").append(REVISION).append('\n');
            provenance.forEach((path, digest) -> record.append(digest).append('\t').append(path).append('\n'));
            write(classes.resolve("META-INF/ceylon-fenix/library-sources.tsv"), record.toString().getBytes(StandardCharsets.UTF_8));
            var jar = stage.resolve("library.jar");
            packageClasses(classes, jar);
            new OutputPublication().publish(jar, output);
        } finally {
            try (var paths = Files.walk(stage)) {
                for (var path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
            }
        }
    }

    private static Pin metadata(String name, String digest) {
        var path = METADATA + name + ".java";
        return new Pin(path, "model/src/" + path, digest);
    }

    private static byte[] readPinned(Pin pin, Function<String, InputStream> resources) throws IOException {
        try (var input = resources.apply(pin.resource())) {
            if (input == null) throw new IOException("Missing pinned library input: " + pin.upstream());
            var bytes = input.readAllBytes();
            if (!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).equals(pin.digest()))
                throw new IOException("Pinned library input mismatch: " + pin.upstream());
            return bytes;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String project(AnnotationProjection annotation) {
        var targets = String.join(", ", annotation.targets().stream().sorted()
                .map(target -> "ElementType." + target.name()).toList());
        var member = annotation.stringSequence()
                .map(name -> "java.lang.String[] " + name + "() default {};").orElse("");
        return """
                package ceylon.language;
                import java.lang.annotation.*;
                import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                @Retention(RetentionPolicy.RUNTIME)
                @Target({%s})
                @Ignore
                public @interface %s { %s }
                """.formatted(targets, annotation.owner(), member);
    }

    private static Path write(Path file, byte[] content) throws IOException {
        Files.createDirectories(file.getParent());
        return Files.write(file, content);
    }

    private static void verifyNativeBinding(Path classes, String name) throws IOException {
        var urls = new URL[] {classes.toUri().toURL()};
        try (var loader = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader())) {
            var owner = Class.forName("ceylon.language." + name + "_", false, loader);
            MethodHandles.publicLookup().findStatic(owner, name, MethodType.methodType(String.class, Object.class));
        } catch (ReflectiveOperationException | LinkageError failure) {
            throw new IllegalStateException("Native language binding mismatch: " + name, failure);
        }
    }

    private static void packageClasses(Path classes, Path jar) throws IOException {
        try (var files = Files.walk(classes);
             var archive = new JarOutputStream(Files.newOutputStream(jar))) {
            for (var file : files.filter(Files::isRegularFile).sorted().toList()) {
                var name = classes.relativize(file).toString().replace(File.separatorChar, '/');
                var entry = new JarEntry(name);
                entry.setTime(0);
                archive.putNextEntry(entry);
                Files.copy(file, archive);
                archive.closeEntry();
            }
        }
    }
}
