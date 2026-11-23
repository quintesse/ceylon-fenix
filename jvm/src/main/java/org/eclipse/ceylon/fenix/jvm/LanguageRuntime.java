package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.jar.*;
import org.eclipse.ceylon.fenix.interop.DependencyInputException;
import org.eclipse.ceylon.fenix.interop.PreparedJavaDependencies;

/** Byte-verified local build of a supported language slice. No input class is loaded. */
final class LanguageRuntime {
    static final String FINISHED = "ceylon.language.Finished";
    static final String SINGLETON = "ceylon.language.finished_";
    static final String CLASS_NAME = "ceylon.language.className_";
    static final String INTEGER = "ceylon.language.Integer";
    static final String ASSERTION_ERROR = "ceylon.language.AssertionError";
    static final String EXCEPTION = "ceylon.language.Exception";
    static final String OVERFLOW_EXCEPTION = "ceylon.language.OverflowException";
    static final String INITIALIZATION_ERROR = "ceylon.language.InitializationError";
    private static final String PROVENANCE = "META-INF/ceylon-fenix/library-sources.tsv";
    private static final String METADATA = "org/eclipse/ceylon/compiler/java/metadata/";
    private static final String LICENSE = "cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30";
    private record Pin(int size, String sha256) {}
    // Entry contents from the reviewed M40 product. Pin each class, including metadata
    // and implementation bodies, independently of ZIP ordering, compression and timestamps.
    private static final Map<String, Pin> ORIGINAL_PINS = Map.ofEntries(
            Map.entry(PROVENANCE, new Pin(1313, "fe18411d4dbd0b0859c5fdd43071f54feb967f53cf22098b9277affcc0c79dd4")),
            Map.entry("META-INF/licenses/language-LICENSE", new Pin(11358, LICENSE)),
            Map.entry("META-INF/licenses/model-LICENSE", new Pin(11358, LICENSE)),
            Map.entry("ceylon/language/Finished.class", new Pin(312, "5bcb0246bac47270dc892dfe7b7a22583016873bae7ad674ea954c89d3d4b428")),
            Map.entry("ceylon/language/finished_.class", new Pin(510, "c47b14ee0351605bf0ae21896df521e42bcebf11aa42de3d6e0cd22eac393cff")),
            Map.entry("ceylon/language/className_.class", new Pin(1017, "b826ef60f6a404a763a59703720f8e63d47b37168dcc0d60f582a6c44809138d")),
            Map.entry("ceylon/language/NativeAnnotation$annotation$.class", new Pin(615, "c41e21e65a8fa80891b3486b725d36fe79ba5bd654adc691c53c82ec7a183cd0")),
            Map.entry("ceylon/language/SharedAnnotation$annotation$.class", new Pin(543, "7476de6889bae8ae2cc3a8cae3a41696ac951d46e868ca2ac0f65f136ea2cdb0")),
            Map.entry(METADATA + "Ceylon.class", new Pin(486, "08dbe57d89f6ab3534d42fc638fd9ec6b1528531c25e6c68fa5f9ab32a19963a")),
            Map.entry(METADATA + "Ignore.class", new Pin(377, "174302a3b550fc65018f2623943d5ccb56cfe8491f7ddb8293fede86e3fdea52")),
            Map.entry(METADATA + "Method.class", new Pin(405, "d9b860e29907b2072eb3827ffa463b9f40535b021d76b77b40259ab34b52bbd9")),
            Map.entry(METADATA + "Name.class", new Pin(527, "6ec6eb94362e85ce7d27244eb0074625ffba7ba6d01d0bd93bb35847ae95ea52")),
            Map.entry(METADATA + "TypeInfo.class", new Pin(622, "ae84bf6912ae0bce06a4ed82a36fa8f5b09260cf6636ae660fa5656b830ceae0")));

    // The reviewed M42 product shares the original classes and licenses.
    private static final Pin BOXED_PROVENANCE =
            new Pin(2164, "a21cc7d64b6619ecc53b109158b4edd7f47ccc33ba68be433292b9c56085ace4");
    private static final Map<String, Pin> BOXED_PINS = boxedPins();

    private static Map<String, Pin> boxedPins() {
        var pins = new HashMap<>(ORIGINAL_PINS);
        pins.put(PROVENANCE, BOXED_PROVENANCE);
        pins.put(classEntry(INTEGER), new Pin(6423, "85c008cdc8e30eb9233378b628c04e023aed6a72f01e8d1ba940d24578afc872"));
        pins.put("ceylon/language/AssertionError.class", new Pin(923, "3c561867faa8013c452bd45eb7b4218caaa3c7006cff03b95e819be719e047ec"));
        pins.put(classEntry(EXCEPTION), new Pin(924, "dca1bb6e686726e0ae85e014600cef1b29843ffcf2e63edb0123bbabb65620f3"));
        pins.put(classEntry(OVERFLOW_EXCEPTION), new Pin(939, "54151a5717073b322bbc9230614dfed37fae83d833d9d3f8f83505c205ebb476"));
        pins.put("org/eclipse/ceylon/fenix/runtime/NumericValue.class",
                new Pin(209, "7d9458c5ca71e65e1e490afa23583e1288e70e0cdf74d30fbf81adc439bea2bc"));
        return Map.copyOf(pins);
    }

    private final Map<String, byte[]> entries;

    private LanguageRuntime(Map<String, byte[]> entries) {
        this.entries = entries;
    }

    static LanguageRuntime prepare(Path supplied, PreparedJavaDependencies dependencies) throws IOException {
        var entries = new TreeMap<String, byte[]>();
        try {
            var path = supplied.toRealPath();
            if (!Files.isRegularFile(path) || !path.toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                throw invalid(supplied, "expected a regular .jar");
            try (var jar = new JarFile(path.toFile(), false)) {
                // Size selects the candidate inventory. Every byte, including provenance, is checked below.
                var provenance = jar.getJarEntry(PROVENANCE);
                var pins = provenance != null && provenance.getSize() == BOXED_PROVENANCE.size()
                        ? BOXED_PINS : ORIGINAL_PINS;
                var seen = new HashSet<String>();
                var enumeration = jar.entries();
                while (enumeration.hasMoreElements()) {
                    var entry = enumeration.nextElement();
                    var name = entry.getName();
                    if (!seen.add(name)) throw invalid(supplied, "duplicate ZIP entry " + name);
                    if (name.equalsIgnoreCase("META-INF/MANIFEST.MF") || name.startsWith("META-INF/versions/"))
                        throw invalid(supplied, "JAR manifests and multi-release entries are unsupported: " + name);
                    if (entry.isDirectory() && pins.keySet().stream().anyMatch(pathName -> pathName.startsWith(name))
                            && entry.getSize() == 0) continue;
                    var pin = pins.get(name);
                    if (pin == null) throw invalid(supplied, "unexpected entry " + name);
                    try (var stream = jar.getInputStream(entry)) {
                        var bytes = stream.readNBytes(pin.size() + 1);
                        if (entry.getSize() != pin.size() || bytes.length != pin.size() || !digest(bytes).equals(pin.sha256()))
                            throw invalid(supplied, "entry fingerprint mismatch: " + name);
                        entries.put(name, bytes);
                    }
                }
                if (!entries.keySet().equals(pins.keySet())) {
                    var missing = new TreeSet<>(pins.keySet());
                    missing.removeAll(entries.keySet());
                    throw invalid(supplied, "missing entries " + missing);
                }
            }
        } catch (DependencyInputException e) {
            throw e;
        } catch (IOException e) {
            throw invalid(supplied, "cannot read JAR: " + e.getMessage());
        }
        for (var name : entries.keySet()) if (name.endsWith(".class"))
            dependencies.rejectBinaryCollision(name.substring(0, name.length() - ".class".length()).replace('/', '.'),
                    "language runtime binary");
        return new LanguageRuntime(entries);
    }

    private static DependencyInputException invalid(Path supplied, String reason) {
        return new DependencyInputException(supplied.toString(), "Invalid language runtime: " + reason);
    }

    private static String digest(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }

    Path stage(Path directory) throws IOException {
        var jar = directory.resolve("language-runtime.jar");
        try (var output = new JarOutputStream(Files.newOutputStream(jar))) {
            for (var entry : entries.entrySet()) {
                output.putNextEntry(new JarEntry(entry.getKey()));
                output.write(entry.getValue());
                output.closeEntry();
            }
        }
        return jar;
    }

    boolean owns(String binaryName) {
        return entries.containsKey(classEntry(binaryName));
    }

    private static String classEntry(String binaryName) {
        return binaryName.replace('.', '/') + ".class";
    }
}
