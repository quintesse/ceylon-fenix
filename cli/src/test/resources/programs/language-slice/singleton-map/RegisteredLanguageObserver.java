import java.io.IOException;
import java.io.OutputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.Properties;
import java.util.jar.JarFile;
import org.eclipse.ceylon.fenix.generated.RegisteredProgram;

final class RegisteredLanguageObserver {
    private static final String LICENSE = "META-INF/licenses/language-LICENSE";
    private static final String INDEX = "META-INF/ceylon-fenix/library-entries.tsv";
    private static final String DESCRIPTORS = "META-INF/ceylon-fenix/language-descriptors.properties";
    private static final String HOLDER = "ceylon/language/$module_.class";
    private static final String ADAPTER = "org.eclipse.ceylon.fenix.runtime.model.RegisteredLanguageModel";
    private static final String BOX = "ceylon/language/String.class";
    private static final String DECOY = "META-INF/ceylon-fenix/absent-resource.txt";

    public static void main(String[] args) throws Exception {
        var artifact = Path.of(args[0]).toRealPath();
        var application = Path.of(args[3]).toRealPath();
        var observer = origin(RegisteredLanguageObserver.class).toUri().toURL();
        var expanded = Path.of(args[4]).toRealPath();
        var snapshots = Files.createDirectory(Path.of(args[5]));
        java.util.Map<String, byte[]> oracle = new java.util.HashMap<>();
        try (var jar = new JarFile(artifact.toFile())) {
            for (var entry : jar.stream().filter(item -> !item.isDirectory()).toList()) {
                try (var stream = jar.getInputStream(entry)) {
                    oracle.put(entry.getName(), stream.readAllBytes());
                }
            }
        }
        for (var entry : oracle.entrySet())
            check(Arrays.equals(Files.readAllBytes(expanded.resolve(entry.getKey())), entry.getValue()), "exact expanded path " + entry.getKey());
        var path = new URL[]{artifact.toUri().toURL(), Path.of(args[1]).toUri().toURL(),
                Path.of(args[2]).toUri().toURL(), application.toUri().toURL(), observer};
        try (var plain = new URLClassLoader(path, ClassLoader.getPlatformClassLoader())) {
            var main = plain.loadClass("TextListObserver").getDeclaredMethod("main", String[].class);
            main.setAccessible(true);
            main.invoke(null, (Object) args);
            var foreign = plain.loadClass("ceylon.language.String");
            verify(artifact, expanded, application, oracle, foreign);
            verify(expanded, artifact, application, oracle, foreign);
            malformed(artifact);
            snapshots(artifact, expanded, snapshots, oracle, foreign);
        }
        refusedDirectories(expanded, snapshots, oracle);
    }

    private static void verify(Path artifact, Path otherForm, Path application, Map<String, byte[]> oracle, Class<?> foreign)
            throws Exception {
        var expectedLicense = oracle.get(LICENSE);
        var first = RegisteredProgram.register(artifact);
        var second = RegisteredProgram.register(artifact);
        check(first.moduleName().equals("ceylon.language") && first.moduleVersion().equals("1.3.4-SNAPSHOT"),
                "module identity");
        check(first.packages().equals(Map.of("ceylon.language", true, "ceylon.language.impl", false,
                "ceylon.language.meta", true, "ceylon.language.meta.declaration", true,
                "ceylon.language.meta.model", true, "ceylon.language.serialization", true)), "declared package facts");
        check(Arrays.equals(read(first, LICENSE), expectedLicense), "exact artifact license");
        check(Arrays.equals(read(first, INDEX), oracle.get(INDEX)) && Arrays.equals(read(first, DESCRIPTORS), oracle.get(DESCRIPTORS)),
                "exact authenticated index and descriptor bytes");
        var descriptors = new Properties();
        try (var reader = new InputStreamReader(first.resource(DESCRIPTORS).orElseThrow(), StandardCharsets.UTF_8)) {
            descriptors.load(reader);
        }
        check(descriptors.getProperty("import.name").equals("java.base") && descriptors.getProperty("import.declaredVersion").equals("7")
                && descriptors.getProperty("import.systemModule").equals("jrt:/java.base"), "exact recorded JDK dependency");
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
        check(first.resource(DECOY).isEmpty() && first.resource("/" + LICENSE).isEmpty()
                && first.resource("META-INF/licenses/Language-LICENSE").isEmpty()
                && first.resource("META-INF/licenses/../licenses/language-LICENSE").isEmpty(),
                "exact resource names without ambient or adjacent fallback");
        check(first.definingLoader().getParent() == ClassLoader.getPlatformClassLoader(), "closed runtime parent");
        try (var app = first.applicationLoader()) {
            check(app.getParent() == first.definingLoader(), "application parent is the registered loader");
            var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program", false, app);
            check(program.getClassLoader() == app && !first.owns(program) && !first.owns(String.class)
                    && !first.owns(RegisteredLanguageObserver.class) && origin(program).equals(application),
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
            check(string != foreign && !first.owns(foreign),
                    "same binary name in ambient loader has different ownership");
        }
        var firstFinished = finished(first);
        var secondFinished = finished(second);
        check(firstFinished == finished(first) && firstFinished != secondFinished
                && first.owns(firstFinished.getClass()) && second.owns(secondFinished.getClass())
                && !first.owns(secondFinished.getClass()) && origin(firstFinished.getClass()).equals(artifact),
                "canonical Finished per defining loader");

        var firstGraph = graph(first, artifact, secondFinished.getClass().getClassLoader().loadClass("ceylon.language.String"));
        var secondGraph = graph(second, artifact, foreign);
        check(firstGraph != secondGraph && firstGraph.getClass() != secondGraph.getClass(), "distinct graph per registration");
        var holder = descriptor(first, firstGraph);
        check(holder != null && first.owns(holder) && descriptor(first, secondGraph) == null,
                "registration rejects a foreign model object");
        first.register(artifact);
        refused(() -> first.register(otherForm), "already registered");
        check(firstGraph == graph(first, artifact, foreign) && holder == descriptor(first, firstGraph)
                && firstFinished == finished(first)
                && Arrays.equals(read(first, LICENSE), expectedLicense),
                "conflict preserves pre-existing owner and resource");
    }

    private static Class<?> descriptor(RegisteredProgram.Registration registration, Object graph) throws Exception {
        var lookup = registration.definingLoader().loadClass(ADAPTER).getDeclaredMethod("resolveDescriptor", Object.class);
        lookup.setAccessible(true);
        return (Class<?>) lookup.invoke(null, graph);
    }

    private static void malformed(Path artifact) throws Exception {
        var registration = RegisteredProgram.register(artifact);
        try (var application = registration.applicationLoader()) {
            var observer = Class.forName("RegisteredModelObserver", true, application);
            observer.getMethod("checkMalformed", ClassLoader.class, Path.class).invoke(null, registration.definingLoader(), artifact);
        }
    }

    private static Object graph(RegisteredProgram.Registration registration, Path artifact, Class<?> foreign) throws Exception {
        try (var application = registration.applicationLoader()) {
            var observer = Class.forName("RegisteredModelObserver", true, application);
            check(observer.getClassLoader() == application, "typed observer uses the application child");
            var owner = Class.forName("ceylon.language.String", false, registration.definingLoader());
            var resource = registration.resource("META-INF/ceylon-fenix/runtime-open-hierarchy.tsv");
            String hierarchy = "";
            if (resource.isPresent()) {
                try (var input = resource.get()) {
                    hierarchy = new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                }
            }
            return observer.getMethod("verify", Class.class, Class.class, Path.class, String.class)
                    .invoke(null, owner, foreign, artifact, hierarchy);
        }
    }

    private static void snapshots(Path artifact, Path expanded, Path snapshots, Map<String, byte[]> oracle, Class<?> foreign)
            throws Exception {
        var jarCopy = Files.copy(artifact, snapshots.resolve("runtime-copy.jar"));
        var dirCopy = copyDirectory(oracle, snapshots.resolve("runtime-copy"));
        var originalJar = RegisteredProgram.register(artifact);
        var originalDirectory = RegisteredProgram.register(expanded);
        refused(() -> originalJar.register(jarCopy), "already registered");
        refused(() -> originalDirectory.register(dirCopy), "already registered");
        for (var copy : java.util.List.of(jarCopy, dirCopy)) {
            var snapshot = RegisteredProgram.register(copy);
            var canonical = finished(snapshot);
            var graph = graph(snapshot, copy.toRealPath(), foreign);
            var holder = descriptor(snapshot, graph);
            if (Files.isDirectory(copy)) {
                Files.writeString(copy.resolve(HOLDER), "replacement descriptor class");
                refused(() -> snapshot.register(copy), "entry fingerprint mismatch: " + HOLDER);
                refused(() -> RegisteredProgram.register(copy), "entry fingerprint mismatch: " + HOLDER);
                Files.writeString(copy.resolve(BOX), "replacement class");
                Files.writeString(copy.resolve(LICENSE), "replacement license");
                refused(() -> snapshot.register(copy), "entry fingerprint mismatch");
                refused(() -> RegisteredProgram.register(copy), "entry fingerprint mismatch");
            } else {
                Files.writeString(copy, "replacement");
                refused(() -> snapshot.register(copy), "zip");
            }
            var boxed = Class.forName("ceylon.language.String", false, snapshot.definingLoader());
            check(snapshot.owns(boxed) && origin(boxed).equals(copy.toRealPath()) && canonical == finished(snapshot)
                    && graph == graph(snapshot, copy.toRealPath(), foreign) && holder == descriptor(snapshot, graph)
                    && Arrays.equals(read(snapshot, HOLDER), oracle.get(HOLDER))
                    && Arrays.equals(read(snapshot, BOX), oracle.get(BOX))
                    && Arrays.equals(read(snapshot, LICENSE), oracle.get(LICENSE)), "original snapshot survives disk replacement");
        }
    }

    private static void refusedDirectories(Path expanded, Path snapshots, Map<String, byte[]> oracle) throws Exception {
        var incomplete = copyDirectory(oracle, snapshots.resolve("incomplete"));
        Files.delete(incomplete.resolve(BOX));
        refused(() -> RegisteredProgram.register(incomplete), "Missing language runtime entries: [" + BOX);
        Files.delete(incomplete.resolve(INDEX));
        refused(() -> RegisteredProgram.register(incomplete), "Missing language runtime entry index");
        var extra = copyDirectory(oracle, snapshots.resolve("extra"));
        Files.writeString(extra.resolve("ceylon/language/Extra.class"), "unowned class");
        refused(() -> RegisteredProgram.register(extra), "Unexpected language runtime entry: ceylon/language/Extra.class");
        Files.delete(extra.resolve("ceylon/language/Extra.class"));
        var unowned = Files.writeString(extra.resolve("META-INF/ceylon-fenix/extra.txt"), "unowned resource");
        refused(() -> RegisteredProgram.register(extra), "Unexpected language runtime entry: META-INF/ceylon-fenix/extra.txt");
        Files.delete(unowned);
        Files.createDirectories(extra.resolve("META-INF/unrelated/subtree"));
        refused(() -> RegisteredProgram.register(extra), "Unexpected language runtime entry: META-INF/unrelated");
        var alias = copyDirectory(oracle, snapshots.resolve("wrong spelling"));
        var original = alias.resolve(BOX);
        var alternate = Files.move(original, original.resolveSibling("renaming.class"));
        Files.move(alternate, original.resolveSibling("string.class"));
        refused(() -> RegisteredProgram.register(alias), "Unexpected language runtime entry: ceylon/language/string.class");
        var reindexed = copyDirectory(oracle, snapshots.resolve("reindexed"));
        var index = reindexed.resolve(INDEX);
        var contents = Files.readAllBytes(index);
        contents[contents.length - 2] ^= 1;
        Files.write(index, contents);
        refused(() -> RegisteredProgram.register(reindexed), "entry index fingerprint mismatch");
        if (escape(snapshots, "index link", "META-INF/ceylon-fenix", expanded.resolve("META-INF/ceylon-fenix"), Map.of())) {
            var subset = new java.util.HashMap<>(oracle);
            subset.keySet().removeIf(name -> name.startsWith("ceylon/language/"));
            check(escape(snapshots, "payload link", "ceylon/language", expanded.resolve("ceylon/language"), subset),
                    "same link support for index and payload");
        }
    }

    private static boolean escape(Path snapshots, String name, String relative, Path target, Map<String, byte[]> entries)
            throws Exception {
        var root = copyDirectory(entries, snapshots.resolve(name));
        var link = root.resolve(relative);
        Files.createDirectories(link.getParent());
        try {
            try {
                Files.createSymbolicLink(link, target);
            } catch (UnsupportedOperationException | IOException unsupported) {
                if (!System.getProperty("os.name").startsWith("Windows")) return false;
                var create = new ProcessBuilder("cmd.exe", "/d", "/c", "mklink", "/J", link.toString(), target.toString())
                        .redirectErrorStream(true).start();
                try (var output = create.getInputStream()) {
                    output.transferTo(OutputStream.nullOutputStream());
                }
                if (create.waitFor() != 0) return false;
            }
            refused(() -> RegisteredProgram.register(root), "Linked, aliased or nonregular language runtime entry:");
            return true;
        } finally {
            Files.deleteIfExists(link);
        }
    }

    private static Path copyDirectory(Map<String, byte[]> entries, Path root) throws IOException {
        Files.createDirectory(root);
        for (var entry : entries.entrySet()) {
            var target = root.resolve(entry.getKey());
            Files.createDirectories(target.getParent());
            Files.write(target, entry.getValue());
        }
        return root;
    }

    @FunctionalInterface
    private interface CheckedAction { void run() throws IOException; }

    private static void refused(CheckedAction action, String diagnostic) throws IOException {
        try {
            action.run();
            throw new AssertionError("expected registration failure " + diagnostic);
        } catch (IOException expected) {
            check(expected.getMessage().contains(diagnostic), expected.toString());
        }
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
