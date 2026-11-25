import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.jar.JarFile;
import org.eclipse.ceylon.fenix.generated.RegisteredProgram;

final class RegisteredLanguageObserver {
    private static final String LICENSE = "META-INF/licenses/language-LICENSE";
    private static final String DECOY = "META-INF/ceylon-fenix/absent-resource.txt";

    public static void main(String[] args) throws Exception {
        TextListObserver.main(args);
        var artifact = Path.of(args[0]).toRealPath();
        var application = Path.of(args[3]).toRealPath();
        byte[] expectedLicense;
        try (var jar = new JarFile(artifact.toFile());
             var stream = jar.getInputStream(jar.getJarEntry(LICENSE))) {
            expectedLicense = stream.readAllBytes();
        }
        var first = RegisteredProgram.register(artifact);
        var second = RegisteredProgram.register(artifact);
        check(first.moduleName().equals("ceylon.language") && first.moduleVersion().equals("1.3.4-SNAPSHOT"),
                "module identity");
        check(first.packages().equals(Map.of("ceylon.language", true, "ceylon.language.impl", false,
                "ceylon.language.meta", true, "ceylon.language.meta.declaration", true,
                "ceylon.language.meta.model", true, "ceylon.language.serialization", true)), "declared package facts");
        check(Arrays.equals(read(first, LICENSE), expectedLicense), "exact artifact license");
        try (var resource = first.resource(LICENSE).orElseThrow()) {
            resource.transferTo(new OutputStream() {
                @Override public void write(int value) {}
                @Override public void write(byte[] bytes, int start, int length) {
                    Arrays.fill(bytes, start, start + length, (byte) 0);
                }
            });
        }
        check(Arrays.equals(read(first, LICENSE), expectedLicense), "resource streams cannot mutate verified bytes");
        try (var ambient = RegisteredLanguageObserver.class.getClassLoader().getResourceAsStream(DECOY)) {
            check(ambient != null && ambient.read() >= 0, "ambient fixture");
        }
        check(Files.isRegularFile(artifact.getParent().resolve(DECOY)), "adjacent fixture");
        check(first.resource(DECOY).isEmpty(), "absent runtime resource has no ambient or adjacent fallback");
        check(first.definingLoader().getParent() == ClassLoader.getPlatformClassLoader(), "closed runtime parent");
        try (var app = first.applicationLoader()) {
            check(app.getParent() == first.definingLoader(), "application parent is the registered loader");
            var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program", false, app);
            check(program.getClassLoader() == app && !first.owns(program) && origin(program).equals(application),
                    "separate application owner");
            check(app.getResource(DECOY) == null && first.definingLoader().getResource(DECOY) == null,
                    "ambient resource invisible from both loaders");
            try {
                Class.forName(RegisteredLanguageObserver.class.getName(), false, app);
                throw new AssertionError("ambient observer class visible from application loader");
            } catch (ClassNotFoundException expected) {
                // The system classpath is outside the application parent chain.
            }
            var string = Class.forName("ceylon.language.String", true, app);
            var boxed = string.getMethod("instance", String.class).invoke(null, "boxed");
            check(first.owns(boxed.getClass()) && origin(boxed.getClass()).equals(artifact), "boxed String owner");
            check(string != ceylon.language.String.class && !first.owns(ceylon.language.String.class),
                    "same binary name in ambient loader has different ownership");
        }
        var firstFinished = finished(first);
        var secondFinished = finished(second);
        check(firstFinished == finished(first) && firstFinished != secondFinished
                && first.owns(firstFinished.getClass()) && second.owns(secondFinished.getClass())
                && !first.owns(secondFinished.getClass()) && origin(firstFinished.getClass()).equals(artifact),
                "canonical Finished per defining loader");

        var copy = Files.copy(artifact, artifact.resolveSibling("snapshot.jar"));
        first.register(artifact);
        try {
            first.register(copy);
            throw new AssertionError("conflicting registration succeeded");
        } catch (IOException expected) {
            check(expected.getMessage().contains("already registered"), "existing registration diagnostic");
        }
        check(firstFinished == finished(first) && Arrays.equals(read(first, LICENSE), expectedLicense),
                "conflict preserves pre-existing owner and resource");
        var snapshot = RegisteredProgram.register(copy);
        Files.writeString(copy, "replacement");
        var snapString = Class.forName("ceylon.language.String", false, snapshot.definingLoader());
        check(snapshot.owns(snapString) && origin(snapString).equals(copy.toRealPath())
                && Arrays.equals(read(snapshot, LICENSE), expectedLicense), "class and resource snapshot survives replacement");
    }

    private static Object finished(RegisteredProgram.Registration registration) throws Exception {
        return Class.forName("ceylon.language.finished_", true, registration.definingLoader()).getMethod("get_").invoke(null);
    }

    private static byte[] read(RegisteredProgram.Registration registration, String name) throws IOException {
        try (var stream = registration.resource(name).orElseThrow()) {
            return stream.readAllBytes();
        }
    }

    private static Path origin(Class<?> type) throws Exception {
        return Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
