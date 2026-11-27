package org.eclipse.ceylon.fenix.generated;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.InvocationTargetException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.CodeSource;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureClassLoader;
import java.security.cert.Certificate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.jar.JarFile;

/** Opt-in launch against one explicitly registered language runtime. */
public final class RegisteredProgram {
    private static final String ENTRY_INDEX = "META-INF/ceylon-fenix/library-entries.tsv";
    private static final String DESCRIPTORS = "META-INF/ceylon-fenix/language-descriptors.properties";
    private static final String EXPECTED_INDEX = "@ENTRY_INDEX_SHA256@";
    private static final int EXPECTED_INDEX_SIZE = @ENTRY_INDEX_SIZE@;
    private static final Map<String, Boolean> EXPECTED_PACKAGES = Map.of(
            "ceylon.language", true, "ceylon.language.impl", false, "ceylon.language.meta", true,
            "ceylon.language.meta.declaration", true, "ceylon.language.meta.model", true,
            "ceylon.language.serialization", true);

    private RegisteredProgram() {}

    public static void main(String[] args) throws Throwable {
        Registration registration;
        try {
            if (args.length != 1) throw new IllegalArgumentException("Supply one explicit language runtime JAR or class directory");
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
        var attributes = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        if (!attributes.isDirectory()
                && !(attributes.isRegularFile() && path.toString().toLowerCase(Locale.ROOT).endsWith(".jar")))
            throw new IOException("Expected a regular local .jar or class directory: " + supplied);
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
            var facts = moduleFacts(entries.get(DESCRIPTORS));
            moduleName = facts.name();
            moduleVersion = facts.version();
            packages = facts.packages();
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

    private record ModuleFacts(String name, String version, Map<String, Boolean> packages) {}

    private static ModuleFacts moduleFacts(byte[] bytes) throws IOException {
        if (bytes == null) throw new IOException("Missing language runtime descriptor: " + DESCRIPTORS);
        var descriptors = new Properties();
        try (var reader = new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8)) {
            descriptors.load(reader);
        } catch (IllegalArgumentException failure) {
            throw new IOException("Invalid language runtime descriptor: " + DESCRIPTORS, failure);
        }
        var name = descriptors.getProperty("module.name");
        var version = descriptors.getProperty("module.version");
        if (!"1".equals(descriptors.getProperty("format")) || !"ceylon.language".equals(name)
                || !"1.3.4-SNAPSHOT".equals(version) || !"java.base".equals(descriptors.getProperty("import.name"))
                || !"7".equals(descriptors.getProperty("import.declaredVersion"))
                || !"jrt:/java.base".equals(descriptors.getProperty("import.systemModule"))
                || !Integer.toString(EXPECTED_PACKAGES.size()).equals(descriptors.getProperty("package.count")))
            throw new IOException("Unexpected language runtime module facts: " + DESCRIPTORS);
        var declared = new HashMap<String, Boolean>();
        for (int i = 0; i < EXPECTED_PACKAGES.size(); i++) {
            var key = "package." + i;
            var pkg = descriptors.getProperty(key + ".name");
            var shared = descriptors.getProperty(key + ".shared");
            var expected = pkg == null ? null : EXPECTED_PACKAGES.get(pkg);
            if (expected == null || !expected.toString().equals(shared) || declared.putIfAbsent(pkg, expected) != null)
                throw new IOException("Unexpected language runtime package facts: " + key);
        }
        return new ModuleFacts(name, version, Map.copyOf(declared));
    }

    @FunctionalInterface
    private interface OpenEntry {
        InputStream open() throws IOException;
    }

    private record Fingerprint(int size, String sha256) {
        byte[] verify(long sizeOnDisk, OpenEntry input, String failure) throws IOException {
            if (sizeOnDisk != size) throw new IOException(failure);
            try (var stream = input.open()) {
                var bytes = stream.readNBytes(size + 1);
                if (bytes.length != size || !digest(bytes).equals(sha256)) throw new IOException(failure);
                return bytes;
            }
        }
    }

    /** Common authenticated names and payload checks for either physical representation. */
    private static final class VerifiedEntries {
        private final Map<String, Fingerprint> expected = new LinkedHashMap<>();
        private final Set<String> directories = new HashSet<>();
        private final Set<String> seen = new HashSet<>();
        private final Map<String, byte[]> bytes = new HashMap<>();

        private VerifiedEntries(long length, OpenEntry input) throws IOException {
            var index = new Fingerprint(EXPECTED_INDEX_SIZE, EXPECTED_INDEX).verify(length, input,
                    "Language runtime entry index fingerprint mismatch");
            // The compiler has verified the index before embedding its size and digest.
            for (var line : new String(index, StandardCharsets.UTF_8).lines().skip(1).toList()) {
                var row = line.split("\t", -1);
                expected.put(row[0], new Fingerprint(Integer.parseInt(row[1]), row[2]));
                prefixes(row[0]);
            }
            prefixes(ENTRY_INDEX);
            bytes.put(ENTRY_INDEX, index);
        }

        private void prefixes(String name) {
            for (int slash = name.indexOf('/'); slash >= 0; slash = name.indexOf('/', slash + 1))
                directories.add(name.substring(0, slash));
        }

        private void visit(String name) throws IOException {
            if (!seen.add(name)) throw new IOException("Duplicate language runtime entry: " + name);
        }

        private void directory(String relative, String entry) throws IOException {
            visit(entry);
            if (!directories.contains(relative)) throw new IOException("Unexpected language runtime entry: " + entry);
        }

        private void file(String name, long size, OpenEntry input) throws IOException {
            visit(name);
            if (name.equals(ENTRY_INDEX)) return;
            var fingerprint = expected.get(name);
            if (fingerprint == null) throw new IOException("Unexpected language runtime entry: " + name);
            bytes.put(name, fingerprint.verify(size, input, "Language runtime entry fingerprint mismatch: " + name));
        }

        private Map<String, byte[]> finish() throws IOException {
            if (!seen.contains(ENTRY_INDEX)) throw new IOException("Missing language runtime entry index");
            var missing = new LinkedHashSet<>(expected.keySet());
            missing.removeAll(bytes.keySet());
            if (!missing.isEmpty()) throw new IOException("Missing language runtime entries: " + missing);
            return bytes;
        }
    }

    private static Map<String, byte[]> verifiedEntries(Path path) throws IOException {
        return Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS) ? directoryEntries(path) : jarEntries(path);
    }

    private static Map<String, byte[]> jarEntries(Path path) throws IOException {
        try (var jar = new JarFile(path.toFile(), false)) {
            var indexEntry = jar.getJarEntry(ENTRY_INDEX);
            if (indexEntry == null || indexEntry.isDirectory())
                throw new IOException("Missing language runtime entry index");
            var entries = new VerifiedEntries(indexEntry.getSize(), () -> jar.getInputStream(indexEntry));
            for (var enumeration = jar.entries(); enumeration.hasMoreElements();) {
                var entry = enumeration.nextElement();
                var name = entry.getName();
                if (entry.isDirectory()) {
                    if (entry.getSize() != 0) throw new IOException("Unexpected language runtime entry: " + name);
                    entries.directory(name.substring(0, name.length() - 1), name);
                } else {
                    entries.file(name, entry.getSize(), () -> jar.getInputStream(entry));
                }
            }
            return entries.finish();
        }
    }

    private static Map<String, byte[]> directoryEntries(Path root) throws IOException {
        var index = root.resolve(ENTRY_INDEX);
        BasicFileAttributes indexAttributes;
        try {
            var parent = root;
            for (var component : Path.of(ENTRY_INDEX).getParent()) {
                parent = parent.resolve(component);
                if (!directoryAttributes(parent).isDirectory())
                    throw new IOException("Invalid language runtime entry index directory: " + parent);
            }
            indexAttributes = directoryAttributes(index);
        } catch (NoSuchFileException failure) {
            throw new IOException("Missing language runtime entry index: " + index, failure);
        }
        if (!indexAttributes.isRegularFile()) throw new IOException("Missing language runtime entry index: " + index);
        var entries = new VerifiedEntries(indexAttributes.size(), () -> Files.newInputStream(index, LinkOption.NOFOLLOW_LINKS));
        readDirectory(root, root, entries);
        return entries.finish();
    }

    private static void readDirectory(Path root, Path directory, VerifiedEntries entries) throws IOException {
        if (!directoryAttributes(directory).isDirectory())
            throw new IOException("Invalid language runtime directory: " + directory);
        try (var children = Files.newDirectoryStream(directory)) {
            for (var path : children) {
                var name = root.relativize(path).toString().replace(File.separatorChar, '/');
                var attributes = directoryAttributes(path);
                if (attributes.isDirectory()) {
                    entries.directory(name, name);
                    readDirectory(root, path, entries);
                } else {
                    entries.file(name, attributes.size(), () -> Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS));
                }
            }
        } catch (DirectoryIteratorException failure) {
            throw failure.getCause();
        }
    }

    private static BasicFileAttributes directoryAttributes(Path path) throws IOException {
        var attributes = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        // A Windows junction may present as a directory. Compare the resolved path as well.
        if (!(attributes.isDirectory() || attributes.isRegularFile()) || !path.toRealPath().toString().equals(path.toString()))
            throw new IOException("Linked, aliased or nonregular language runtime entry: " + path);
        return attributes;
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
