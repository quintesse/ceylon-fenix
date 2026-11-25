package org.eclipse.ceylon.fenix.generated;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureClassLoader;
import java.security.cert.Certificate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.jar.JarFile;

/** Opt-in launch against one explicitly registered language runtime. */
public final class RegisteredProgram {
    private static final String ENTRY_INDEX = "META-INF/ceylon-fenix/library-entries.tsv";
    private static final String DESCRIPTORS = "META-INF/ceylon-fenix/language-descriptors.properties";
    private static final String EXPECTED_INDEX = "@ENTRY_INDEX_SHA256@";
    private static final int MAX_INDEX_BYTES = 64 * 1024;

    private RegisteredProgram() {}

    public static void main(String[] args) throws Throwable {
        Registration registration;
        try {
            if (args.length != 1) throw new IllegalArgumentException("Supply one explicit language runtime JAR path");
            registration = register(Path.of(args[0]));
        } catch (IOException | IllegalArgumentException failure) {
            System.err.println("Cannot register language runtime: " + failure.getMessage());
            System.exit(2);
            return;
        }
        try (var application = registration.applicationLoader()) {
            var program = Class.forName("org.eclipse.ceylon.fenix.generated.Program", false, application);
            if (program.getClassLoader() != application)
                throw new IllegalStateException("Program must be defined by its application loader");
            try {
                program.getMethod("main", String[].class).invoke(null, (Object) new String[0]);
            } catch (InvocationTargetException failure) {
                throw failure.getCause();
            }
        }
    }

    public static Registration register(Path artifact) throws IOException {
        var path = artifactPath(artifact);
        return new Registration(path, verifiedEntries(path));
    }

    private static Path artifactPath(Path supplied) throws IOException {
        var path = supplied.toRealPath();
        if (!Files.isRegularFile(path) || !path.toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
            throw new IOException("Expected a regular local .jar: " + supplied);
        return path;
    }

    /** The package declarations and verified bytes belong to this registration's loader. */
    public static final class Registration {
        private final Path artifact;
        private final ArtifactLoader loader;
        private final Map<String, byte[]> entries;
        private final String moduleName;
        private final String moduleVersion;
        private final Map<String, Boolean> packages;

        private Registration(Path artifact, Map<String, byte[]> entries) throws IOException {
            this.artifact = artifact;
            this.entries = Map.copyOf(entries);
            var descriptors = new Properties();
            try (var reader = new InputStreamReader(new ByteArrayInputStream(entries.get(DESCRIPTORS)),
                    StandardCharsets.UTF_8)) {
                descriptors.load(reader);
            }
            moduleName = descriptors.getProperty("module.name");
            moduleVersion = descriptors.getProperty("module.version");
            var declared = new HashMap<String, Boolean>();
            for (int i = 0; i < Integer.parseInt(descriptors.getProperty("package.count")); i++) {
                var key = "package." + i;
                declared.put(descriptors.getProperty(key + ".name"), Boolean.parseBoolean(descriptors.getProperty(key + ".shared")));
            }
            packages = Map.copyOf(declared);
            loader = new ArtifactLoader(artifact.toUri().toURL(), this.entries);
        }

        /** Recheck this loader's existing registration without replacing its verified snapshot. */
        public void register(Path candidate) throws IOException {
            var path = artifactPath(candidate);
            if (!artifact.equals(path)) throw new IOException("Language runtime already registered from " + artifact);
            verifiedEntries(path);
        }

        public String moduleName() { return moduleName; }
        public String moduleVersion() { return moduleVersion; }
        public Map<String, Boolean> packages() { return packages; }
        public ClassLoader definingLoader() { return loader; }

        public boolean owns(Class<?> type) {
            return type.getClassLoader() == loader && entries.containsKey(classEntry(type.getName()));
        }

        public Optional<InputStream> resource(String path) {
            return Optional.ofNullable(entries.get(path)).map(bytes -> new ByteArrayInputStream(bytes.clone()));
        }

        public URLClassLoader applicationLoader() {
            var location = RegisteredProgram.class.getProtectionDomain().getCodeSource().getLocation();
            return new URLClassLoader("ceylon-fenix-application", new URL[]{location}, loader);
        }
    }

    private record Fingerprint(int size, String sha256) {}

    private static Map<String, byte[]> verifiedEntries(Path path) throws IOException {
        try (var jar = new JarFile(path.toFile(), false)) {
            var indexEntry = jar.getJarEntry(ENTRY_INDEX);
            if (indexEntry == null || indexEntry.isDirectory())
                throw new IOException("Missing language runtime entry index");
            byte[] index;
            try (var stream = jar.getInputStream(indexEntry)) {
                index = stream.readNBytes(MAX_INDEX_BYTES + 1);
            }
            if (index.length > MAX_INDEX_BYTES || indexEntry.getSize() != index.length
                    || !digest(index).equals(EXPECTED_INDEX))
                throw new IOException("Language runtime entry index fingerprint mismatch");
            var expected = new LinkedHashMap<String, Fingerprint>();
            // The compiler has verified the index bytes independently before embedding its digest.
            new String(index, StandardCharsets.UTF_8).lines().skip(1).forEach(line -> {
                var row = line.split("\t", -1);
                expected.put(row[0], new Fingerprint(Integer.parseInt(row[1]), row[2]));
            });
            var entries = new HashMap<String, byte[]>();
            var seen = new HashSet<String>();
            for (var enumeration = jar.entries(); enumeration.hasMoreElements();) {
                var entry = enumeration.nextElement();
                var name = entry.getName();
                if (!seen.add(name)) throw new IOException("Duplicate language runtime entry: " + name);
                if (name.equals(ENTRY_INDEX)) continue;
                if (entry.isDirectory() && entry.getSize() == 0
                        && (ENTRY_INDEX.startsWith(name) || expected.keySet().stream().anyMatch(item -> item.startsWith(name))))
                    continue;
                var fingerprint = expected.get(name);
                if (fingerprint == null) throw new IOException("Unexpected language runtime entry: " + name);
                if (entry.getSize() != fingerprint.size())
                    throw new IOException("Language runtime entry fingerprint mismatch: " + name);
                try (var stream = jar.getInputStream(entry)) {
                    var bytes = stream.readNBytes(fingerprint.size() + 1);
                    if (bytes.length != fingerprint.size() || !digest(bytes).equals(fingerprint.sha256()))
                        throw new IOException("Language runtime entry fingerprint mismatch: " + name);
                    entries.put(name, bytes);
                }
            }
            if (!entries.keySet().equals(expected.keySet())) {
                expected.keySet().removeAll(entries.keySet());
                throw new IOException("Missing language runtime entries: " + expected.keySet());
            }
            entries.put(ENTRY_INDEX, index);
            return entries;
        }
    }

    private static String digest(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException failure) {
            throw new AssertionError(failure);
        }
    }

    private static String classEntry(String binaryName) {
        return binaryName.replace('.', '/') + ".class";
    }

    private static final class ArtifactLoader extends SecureClassLoader {
        private final CodeSource origin;
        private final Map<String, byte[]> entries;

        private ArtifactLoader(URL origin, Map<String, byte[]> entries) {
            super("ceylon-fenix-language", ClassLoader.getPlatformClassLoader());
            this.origin = new CodeSource(origin, (Certificate[]) null);
            this.entries = entries;
        }

        @Override protected Class<?> findClass(String name) throws ClassNotFoundException {
            var bytes = entries.get(classEntry(name));
            if (bytes == null) throw new ClassNotFoundException(name);
            return defineClass(name, bytes, 0, bytes.length, origin);
        }
    }
}
