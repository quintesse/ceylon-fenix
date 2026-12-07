package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.eclipse.ceylon.fenix.interop.DependencyInputException;
import org.eclipse.ceylon.fenix.interop.PreparedJavaDependencies;

/** Integrity-checked classfile metadata and snapshot of a built language runtime. */
final class LanguageRuntime {
    private final byte[] archive;
    private final Set<String> classEntries;
    Map<String, byte[]> modelClasses() throws IOException {
        var result = new TreeMap<String, byte[]>();
        try (var zip = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(archive))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry())
                if (entry.getName().endsWith(".class") && !entry.getName().equals("module-info.class"))
                    result.put(entry.getName().substring(0, entry.getName().length() - 6).replace('/', '.'), zip.readAllBytes());
        }
        return result;
    }
    private LanguageRuntime(byte[] archive, Set<String> classEntries) {
        this.archive = archive;
        this.classEntries = classEntries;
    }

    static LanguageRuntime prepare(Path supplied, PreparedJavaDependencies dependencies) throws IOException {
        try {
            var path = supplied.toRealPath();
            if (!Files.isRegularFile(path) || !path.toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                throw invalid(supplied, "expected a regular .jar");
            byte[] built = Files.readAllBytes(path);
            if (verifyBuiltInventory(built)) return prepareRuntime(built, dependencies, supplied);
            // Optional explicit comparison baseline.
            String comparison = System.getProperty("fenix.language.comparison.sha256");
            if (comparison != null && comparison.matches("[0-9a-f]{64}")) {
                byte[] bytes = Files.readAllBytes(path);
                if (digest(bytes).equals(comparison)) return prepareRuntime(bytes, dependencies, supplied);
            }
            throw invalid(supplied, "archive fingerprint mismatch: expected a Fenix-built language JAR");
        } catch (DependencyInputException e) {
            throw e;
        } catch (IOException e) {
            throw invalid(supplied, "cannot read JAR: " + e.getMessage());
        }
    }

    // The build records the exact output inventory inside the JAR. This checks
    // accidental corruption/substitution without pinning a historical binary.
    static boolean verifyBuiltInventory(byte[] bytes) throws IOException {
        var entries = new TreeMap<String, byte[]>();
        try (var zip = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(bytes))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (!entry.isDirectory() && entries.put(entry.getName(), zip.readAllBytes()) != null) return false;
            }
        }
        byte[] inventory = entries.remove("META-INF/fenix-runtime.sha256");
        if (inventory == null) return false;
        var expected = new TreeMap<String, String>();
        for (String line : new String(inventory, java.nio.charset.StandardCharsets.UTF_8).lines().toList()) {
            if (line.length() < 67 || !line.substring(64, 66).equals("  ")) return false;
            if (expected.put(line.substring(66), line.substring(0, 64)) != null) return false;
        }
        if (!entries.keySet().equals(expected.keySet())) return false;
        for (var entry : entries.entrySet()) if (!digest(entry.getValue()).equals(expected.get(entry.getKey()))) return false;
        return entries.containsKey("ceylon/language/$module_.class") && entries.containsKey("ceylon/language/Anything.class");
    }

    static void recordBuiltInventory(Path jar) throws IOException {
        var entries = new TreeMap<String, byte[]>();
        try (var input = new java.util.jar.JarFile(jar.toFile())) {
            for (var entry : input.stream().filter(e -> !e.isDirectory()).toList())
                try (var stream = input.getInputStream(entry)) { entries.put(entry.getName(), stream.readAllBytes()); }
        }
        var inventory = new StringBuilder();
        entries.forEach((name, bytes) -> inventory.append(digest(bytes)).append("  ").append(name).append('\n'));
        entries.put("META-INF/fenix-runtime.sha256", inventory.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        OutputPublication.packageClasses(entries, jar);
    }

    // Support inputs remain explicit; no bootstrap binary is required.
    private static LanguageRuntime prepareRuntime(byte[] archive,
            PreparedJavaDependencies dependencies, Path supplied) throws IOException {
        var required = new HashSet<>(Set.of("org.eclipse.ceylon.common.Backend", "org.eclipse.ceylon.model.loader.AbstractModelLoader"));
        required.removeAll(dependencies.binaryNames());
        if (!required.isEmpty())
            throw invalid(supplied, "runtime requires common and model JARs as explicit Java dependencies");
        var owners = new HashSet<String>();
        // Index the same bytes that were verified, independent of subsequent path changes.
        try (var zip = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(archive))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                var name = entry.getName();
                if (!name.endsWith(".class") || name.equals("module-info.class")) continue;
                dependencies.rejectBinaryCollision(binaryName(name),
                        "language runtime binary");
                owners.add(name);
            }
        }
        return new LanguageRuntime(archive, Set.copyOf(owners));
    }

    private static DependencyInputException invalid(Path supplied, String reason) {
        return new DependencyInputException(supplied.toString(), "Invalid language runtime: " + reason);
    }

    static String digest(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }

    Path stage(Path directory) throws IOException {
        return Files.write(directory.resolve("language-runtime.jar"), archive);
    }

    boolean owns(String binaryName) {
        return classEntries.contains(classEntry(binaryName));
    }

    private static String binaryName(String classEntry) {
        return classEntry.substring(0, classEntry.length() - ".class".length()).replace('/', '.');
    }

    private static String classEntry(String binaryName) {
        return binaryName.replace('.', '/') + ".class";
    }
}
