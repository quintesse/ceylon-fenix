package org.eclipse.ceylon.fenix.generated;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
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
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.jar.JarFile;

/** Opt-in launch against one explicitly registered language runtime. */
public final class RegisteredProgram {
    private static final String ENTRY_INDEX = "META-INF/ceylon-fenix/library-entries.tsv";
    private static final String DESCRIPTORS = "META-INF/ceylon-fenix/language-descriptors.properties";
    private static final String PROVENANCE = "META-INF/ceylon-fenix/library-sources.tsv";
    private static final String MODEL_BINDING = "META-INF/ceylon-fenix/runtime-model-binding.tsv";
    private static final String NOMINAL_BINDING = "META-INF/ceylon-fenix/runtime-nominal-bindings.tsv";
    private static final String BINARY_BINDING = "META-INF/ceylon-fenix/runtime-descriptor-holders.tsv";
    private static final String METADATA = "org.eclipse.ceylon.compiler.java.metadata.";
    private static final String MODEL_ADAPTER = "org.eclipse.ceylon.fenix.runtime.model.RegisteredLanguageModel";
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
            moduleName = facts.coordinates().get("name");
            moduleVersion = facts.coordinates().get("version");
            packages = facts.packages();
            loader = new ArtifactLoader(artifact.toUri().toURL(), this.entries);
            if (entries.containsKey(MODEL_BINDING)) bootstrapModel(facts, this.entries, loader);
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

    private record ModuleFacts(Map<String, String> coordinates, Map<String, Boolean> packages) {}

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
        var group = descriptors.getProperty("module.group");
        var namespace = descriptors.getProperty("module.namespace");
        var importName = descriptors.getProperty("import.name");
        var importVersion = descriptors.getProperty("import.declaredVersion");
        var importLocation = descriptors.getProperty("import.systemModule");
        var importBackend = descriptors.getProperty("import.annotation.native.0");
        if (!"1".equals(descriptors.getProperty("format")) || !"ceylon.language".equals(name)
                || !"1.3.4-SNAPSHOT".equals(version) || !"org.ceylon-lang".equals(group) || !"maven".equals(namespace)
                || !"java.base".equals(importName) || !"7".equals(importVersion) || !"jrt:/java.base".equals(importLocation)
                || !"1".equals(descriptors.getProperty("import.annotation.native.count"))
                || !"jvm".equals(importBackend)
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
        return new ModuleFacts(Map.of("name", name, "version", version, "group", group, "namespace", namespace,
                "importName", importName, "importVersion", importVersion, "importLocation", importLocation,
                "importBackend", importBackend),
                Map.copyOf(declared));
    }

    private static void bootstrapModel(ModuleFacts facts, Map<String, byte[]> entries, ArtifactLoader loader)
            throws IOException {
        var rows = text(entries, MODEL_BINDING).lines().toList();
        if (rows.size() != 2) throw new IOException("Unexpected runtime model binding: " + MODEL_BINDING);
        var binding = rows.getLast().split("\\t", -1);
        if (binding.length != 5 || !facts.packages().containsKey(binding[1])
                || !binding[2].startsWith(binding[1] + "::")
                || !binding[0].equals(binding[2].replace("::", ".")) || !entries.containsKey(classEntry(binding[0])))
            throw new IOException("Unexpected runtime model owner: " + MODEL_BINDING);
        var provenance = new HashMap<String, String>();
        for (var line : text(entries, PROVENANCE).lines().skip(1).toList()) {
            var source = line.split("\\t", -1);
            provenance.put(source[1], source[0]);
        }
        requireSource(provenance.keySet(), binding[3]);
        requireSource(provenance.keySet(), binding[4]);
        var sources = new HashMap<String, String>();
        for (var pkg : facts.packages().keySet())
            sources.put(pkg, requireSource(provenance.keySet(), descriptorPath(pkg, "package.ceylon")));
        sources.put("module", requireSource(provenance.keySet(), descriptorPath(facts.coordinates().get("name"), "module.ceylon")));
        var open = "META-INF/ceylon-fenix/runtime-open-hierarchy.tsv";
        String openRecipes = null;
        if (entries.containsKey(open)) {
            var recipes = text(entries, open);
            for (var row : recipes.lines().skip(1).map(line -> line.split("\t", -1)).toList()) {
                if (row[0].equals("type") && (row.length != 10 || !row[4].equals(provenance.get(row[3]))))
                    throw new IOException("Unverified open nominal source");
            }
            openRecipes = recipes;
        }
        var coordinates = new HashMap<>(facts.coordinates());
        coordinates.put("ownerPackage", binding[1]);
        try {
            var bridge = Class.forName(MODEL_ADAPTER, false, loader);
            var owner = Class.forName(binding[0], false, loader);
            if (bridge.getClassLoader() != loader || owner.getClassLoader() != loader)
                throw new IOException("Unexpected defining loader for the runtime model");
            var lookup = MethodHandles.privateLookupIn(bridge, MethodHandles.lookup());
            if (entries.containsKey(NOMINAL_BINDING)) {
                var nominal = nominalBindings(facts, entries, provenance, loader);
                if (entries.containsKey(BINARY_BINDING)) {
                    var descriptors = binaryBindings(facts, entries, provenance, sources, loader);
                    if (openRecipes != null) sources.put("open-hierarchy", openRecipes);
                    var bootstrap = lookup.findStatic(bridge, "bootstrap", MethodType.methodType(void.class,
                            Map.class, Map.class, Map.class, Class.class, Map.class, Map.class, byte[].class));
                    bootstrap.invokeExact(Map.copyOf(coordinates), facts.packages(), Map.copyOf(sources),
                            owner, nominal, descriptors, entries.get(DESCRIPTORS));
                } else {
                    var bootstrap = lookup.findStatic(bridge, "bootstrap",
                            MethodType.methodType(void.class, Map.class, Map.class, Map.class, Class.class, Map.class));
                    bootstrap.invokeExact(Map.copyOf(coordinates), facts.packages(), Map.copyOf(sources), owner, nominal);
                }
            } else {
                var bootstrap = lookup.findStatic(bridge, "bootstrap",
                        MethodType.methodType(void.class, Map.class, Map.class, Map.class, Class.class));
                bootstrap.invokeExact(Map.copyOf(coordinates), facts.packages(), Map.copyOf(sources), owner);
            }
        } catch (VirtualMachineError | ThreadDeath fatal) {
            throw fatal;
        } catch (Throwable failure) {
            throw new IOException("Cannot install the registered language model", failure);
        }
    }

    private static Map<Class<?>, byte[]> binaryBindings(ModuleFacts facts, Map<String, byte[]> entries,
            Map<String, String> provenance, Map<String, String> sources, ArtifactLoader loader)
            throws IOException, ClassNotFoundException {
        var rows = text(entries, BINARY_BINDING).lines().skip(1).toList();
        if (rows.size() != sources.size()) throw new IOException("Unexpected descriptor holder count");
        var result = new HashMap<Class<?>, byte[]>();
        var remaining = new HashSet<>(sources.values());
        for (var line : rows) {
            var row = line.split("\\t", -1);
            if (row.length != 9) throw new IOException("Malformed descriptor holder binding");
            var name = row[1];
            var path = switch (row[0]) {
                case "module" -> name.equals(facts.coordinates().get("name")) ? sources.get("module") : null;
                case "package" -> facts.packages().containsKey(name) ? sources.get(name) : null;
                default -> null;
            };
            var binary = name + ".$" + row[0] + "_";
            if (path == null || !remaining.remove(path) || !path.equals(row[2])
                    || !row[3].equals(provenance.get(path)) || !binary.equals(row[4]) || !classEntry(binary).equals(row[5]))
                throw new IOException("Unexpected descriptor holder binding: " + line);
            var bytes = entries.get(row[5]);
            if (bytes == null || !row[6].equals(digest(bytes)))
                throw new IOException("Descriptor holder fingerprint mismatch: " + binary);
            addDescriptorInput(loader, result, binary, bytes);
        }
        for (var annotation : Set.of("Ceylon", "Module", "Package", "Import")) {
            var binary = METADATA + annotation;
            addDescriptorInput(loader, result, binary, entries.get(classEntry(binary)));
        }
        return Map.copyOf(result);
    }

    private static void addAppliedInterfaceBindings(Map<String, byte[]> entries, Map<String, String> provenance,
            ArtifactLoader loader, Map<Class<?>, Map<String, String>> result) throws IOException, ClassNotFoundException {
        var path = "META-INF/ceylon-fenix/runtime-applied-interface-bindings.tsv";
        if (!entries.containsKey(path)) return;
        var rows = text(entries, path).lines().toList();
        if (rows.size() != 3 || !rows.getFirst().equals("physical\tshape\tsemantic\tsource\tsource_sha256\tclass_sha256\trecipe"))
            throw new IOException("Invalid registered applied interface binding rows");
        var specs = List.of(
                List.of("ceylon.language.Iterator", "interface", "Iterator", "language/src/ceylon/language/Iterator.ceylon", "Element:out:Anything"),
                List.of("ceylon.language.emptyIterator_", "object", "emptyIterator", "language/src/ceylon/language/Empty.ceylon",
                        "ceylon.language::Iterator<Nothing>"));
        for (int index = 0; index < specs.size(); index++) {
            var spec = specs.get(index);
            var row = rows.get(index + 1).split("\\t", -1);
            if (row.length != 7 || !List.of(row[0], row[1], row[2], row[3], row[6]).equals(spec)
                    || !row[4].equals(provenance.get(row[3])))
                throw new IOException("Invalid registered applied interface recipe");
            var bytes = entries.get(classEntry(row[0]));
            if (bytes == null || !row[5].equals(digest(bytes)))
                throw new IOException("Invalid registered applied interface class fingerprint: " + row[0]);
            var owner = Class.forName(row[0], false, loader);
            if (owner.getClassLoader() != loader || owner.isInterface() != row[1].equals("interface")
                    || result.putIfAbsent(owner, Map.of("shape", row[1], "name", row[2], "source", row[3], "recipe", row[6])) != null)
                throw new IOException("Invalid registered applied interface defining owner: " + row[0]);
        }
    }

    private static void addDescriptorInput(ArtifactLoader loader, Map<Class<?>, byte[]> inputs, String binary, byte[] bytes)
            throws IOException, ClassNotFoundException {
        if (bytes == null) throw new IOException("Missing registered descriptor input: " + binary);
        var owner = Class.forName(binary, false, loader);
        if (owner.getClassLoader() != loader || inputs.putIfAbsent(owner, bytes) != null)
            throw new IOException("Unexpected descriptor defining loader or duplicate holder: " + binary);
    }

    private static Map<Class<?>, Map<String, String>> nominalBindings(ModuleFacts facts, Map<String, byte[]> entries,
            Map<String, String> provenance, ArtifactLoader loader) throws IOException, ClassNotFoundException {
        var result = new HashMap<Class<?>, Map<String, String>>();
        var rows = text(entries, NOMINAL_BINDING).lines().skip(1).toList();
        if (rows.size() != 2) throw new IOException("Unexpected registered nominal binding count");
        for (var line : rows) {
            var row = line.split("\\t", -1);
            if (row.length != 18 || !"class".equals(row[3]) || !facts.packages().containsKey(row[1])
                    || !row[2].startsWith(row[1] + "::") || !row[0].equals(row[2].replace("::", "."))
                    || !row[5].equals(provenance.get(row[4])) || !row[9].equals(provenance.get(row[8]))
                    || !"none".equals(row[16]) || !"none".equals(row[17]))
                throw new IOException("Unexpected registered nominal binding: " + line);
            var bytes = entries.get(classEntry(row[0]));
            if (bytes == null || !row[6].equals(digest(bytes)))
                throw new IOException("Registered nominal class fingerprint mismatch: " + row[0]);
            var type = Class.forName(row[0], false, loader);
            var name = row[2].substring(row[1].length() + 2);
            var fields = Map.of("package", row[1], "name", name, "source", row[4], "shared", row[10],
                    "final", row[11], "serializable", row[12], "native", row[13], "parameter", row[14], "variance", row[15]);
            if (type.getClassLoader() != loader || result.putIfAbsent(type, fields) != null)
                throw new IOException("Unexpected registered nominal defining loader or duplicate owner: " + row[0]);
        }
        if (entries.containsKey("META-INF/ceylon-fenix/runtime-nominal-initializers.tsv")) {
            var shapes = text(entries, "META-INF/ceylon-fenix/runtime-nominal-initializers.tsv").lines().skip(1).toList();
            var seen = new HashSet<Class<?>>();
            if (shapes.size() != result.size()) throw new IOException("Unexpected initializer binding count");
            for (var line : shapes) {
                var row = line.split("\t", -1);
                if (row.length != 9 || !row[2].equals(provenance.get(row[1]))
                        || !row[3].equals("primary") || !row[4].equals("false") || !row[5].equals("false") || !row[6].equals("false"))
                    throw new IOException("Unexpected registered initializer binding: " + line);
                var owner = Class.forName(row[0], false, loader);
                var nominal = result.get(owner);
                if (owner.getClassLoader() != loader || nominal == null || !row[1].equals(nominal.get("source"))
                        || !seen.add(owner) || !(nominal.get("parameter").isEmpty()
                            ? row[7].equals("none") && row[8].equals("none")
                            : row[7].equals("ceylon.language::Anything")
                                && row[8].equals(provenance.get("language/src/ceylon/language/Anything.ceylon"))))
                    throw new IOException("Unbound initializer owner or extended parameter: " + row[0]);
                var fields = new HashMap<>(nominal);
                fields.put("initializer", row[3]);
                fields.put("hasConstructors", row[4]);
                fields.put("hasEnumerated", row[5]);
                fields.put("isAnonymous", row[6]);
                fields.put("extended", row[7]);
                result.put(owner, Map.copyOf(fields));
            }
        }
        addAppliedInterfaceBindings(entries, provenance, loader, result);
        addAppliedClassParameters(entries, provenance, loader, result);
        return Map.copyOf(result);
    }

    private static void addAppliedClassParameters(Map<String, byte[]> entries, Map<String, String> provenance,
            ArtifactLoader loader, Map<Class<?>, Map<String, String>> result) throws IOException, ClassNotFoundException {
        var path = "META-INF/ceylon-fenix/runtime-applied-class-parameters.tsv";
        if (!entries.containsKey(path)) return;
        var rows = text(entries, path).lines().toList();
        if (rows.size() != 3 || !rows.getFirst().equals("owner\tsource\tsha256\tparameter\ttype\tdefaulted\tsequenced"))
            throw new IOException("Invalid registered primary initializer parameter rows");
        var shapes = List.of(List.of("Character", "character", "Character"), List.of("Singleton", "element", "Element"));
        for (int index = 0; index < shapes.size(); index++) {
            var shape = shapes.get(index);
            var row = rows.get(index + 1).split("\\t", -1);
            var binary = "ceylon.language." + shape.getFirst();
            if (row.length != 7 || !row[0].equals(binary) || !row[2].equals(provenance.get(row[1]))
                    || !row[3].equals(shape.get(1)) || !row[4].equals(shape.get(2))
                    || !row[5].equals("false") || !row[6].equals("false"))
                throw new IOException("Invalid registered primary initializer parameter: " + binary);
            var owner = Class.forName(binary, false, loader);
            var old = result.get(owner);
            if (old == null || owner.getClassLoader() != loader || !row[1].equals(old.get("source"))
                    || !"primary".equals(old.get("initializer")))
                throw new IOException("Unbound registered primary initializer parameter: " + binary);
            var fields = new HashMap<>(old);
            fields.put("initializer-parameter", row[3]);
            fields.put("initializer-type", row[4]);
            result.put(owner, Map.copyOf(fields));
        }
    }

    private static String text(Map<String, byte[]> entries, String name) throws IOException {
        var bytes = entries.get(name);
        if (bytes == null) throw new IOException("Missing language runtime record: " + name);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static String requireSource(Set<String> sources, String path) throws IOException {
        if (!sources.contains(path)) throw new IOException("Missing runtime source attribution: " + path);
        return path;
    }

    private static String descriptorPath(String pkg, String name) {
        return "language/src/" + pkg.replace('.', '/') + "/" + name;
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
