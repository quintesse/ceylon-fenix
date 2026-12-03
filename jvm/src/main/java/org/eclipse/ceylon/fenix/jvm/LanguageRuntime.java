package org.eclipse.ceylon.fenix.jvm;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.zip.Deflater;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedRuntimeObjects;
import org.eclipse.ceylon.fenix.interop.DependencyInputException;
import org.eclipse.ceylon.fenix.interop.PreparedJavaDependencies;

/** Authenticated classfile metadata and snapshot of a supported language runtime. */
final class LanguageRuntime {
    static final String UPSTREAM_LANGUAGE_SHA = "7d9a2696b289ff7879a5d179691a4f695c0ab65288e653a759af7152dc813250";
    static final String UPSTREAM_COMMON_SHA = "8565409901a5be7cf1bd8f47bf368ba380287b25b09070e830dd128a86aea9a4";
    static final String UPSTREAM_MODEL_SHA = "a14332e745cfe1b655f1e9c366fea8a7cea750e380093b0848b3d2785e564aab";
    static final String FINISHED = "ceylon.language.Finished";
    static final String SINGLETON = "ceylon.language.finished_";
    static final String COMPARISON = "ceylon.language.Comparison";
    static final String COMPARABLE = "ceylon.language.Comparable";
    static final String ANYTHING = "ceylon.language.Anything";
    static final String EVERY_PAIR = "ceylon.language.everyPair_";
    static final String STRING = "ceylon.language.String";
    static final String STRING_BUILDER = "ceylon.language.StringBuilder";
    static final String CHARACTER = "ceylon.language.Character";
    static final String ORDINAL = "ceylon.language.Ordinal";
    static final String ENUMERABLE = "ceylon.language.Enumerable";
    static final String SUMMABLE = "ceylon.language.Summable";
    static final String INVERTIBLE = "ceylon.language.Invertible";
    static final String BINARY = "ceylon.language.Binary";
    static final String BYTE = "ceylon.language.Byte";
    static final String SMALLEST = "ceylon.language.smallest_";
    static final String LARGEST = "ceylon.language.largest_";
    static final String CLASS_NAME = "ceylon.language.className_";
    static final String INTEGER = "ceylon.language.Integer";
    static final String BOOLEAN = "ceylon.language.Boolean";
    static final String NULL = "ceylon.language.Null";
    static final String FLOAT = "ceylon.language.Float";
    static final String ITERATOR = "ceylon.language.Iterator";
    static final String ITERABLE = "ceylon.language.Iterable";
    static final String LIST = "ceylon.language.List";
    static final String TUPLE = "ceylon.language.Tuple";
    static final String SEQUENCE = "ceylon.language.Sequence";
    static final String SEQUENTIAL = "ceylon.language.Sequential";
    static final String EMPTY = "ceylon.language.Empty";
    static final String EMPTY_SINGLETON = "ceylon.language.empty_";
    static final String EMPTY_ITERATOR = "ceylon.language.emptyIterator_";
    static final String CALLABLE = "ceylon.language.Callable";
    static final String ABSTRACT_CALLABLE = "org.eclipse.ceylon.compiler.java.language.AbstractCallable";
    static final String EMPTY_OR_SINGLETON = "ceylon.language.emptyOrSingleton_";
    static final String SINGLETON_CLASS = "ceylon.language.Singleton";
    static final String NULL_CLASS = "ceylon.language.Null";
    static final String TYPE_DESCRIPTOR = "org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor";
    static final String ASSERTION_ERROR = "ceylon.language.AssertionError";
    static final String EXCEPTION = "ceylon.language.Exception";
    static final String OVERFLOW_EXCEPTION = "ceylon.language.OverflowException";
    static final String INITIALIZATION_ERROR = "ceylon.language.InitializationError";
    private static final Set<String> COMPARISON_CASES =
            Set.of("ceylon.language.equal_", "ceylon.language.smaller_", "ceylon.language.larger_");
    private static final Set<String> RUNTIME_SINGLETONS = Arrays.stream(VerifiedRuntimeObjects.Source.values())
            .map(VerifiedRuntimeObjects.Source::owner).collect(java.util.stream.Collectors.toUnmodifiableSet());

    private static final int UPSTREAM_ARCHIVE_SIZE = 1_879_329;

    private record Pin(int size, String sha256) {}

    // Authenticate contents independently of ZIP timestamps, ordering and compression.
    private static final Map<String, Pin> NATIVE_PINS = Map.ofEntries(
            Map.entry("META-INF/ceylon-fenix/jvm-leaf-bindings.tsv", new Pin(287, "e2e4c857ea830e43e2fcbb11fdfd11f2aa204b76f99241c9789582b542e35d74")),
            Map.entry("META-INF/ceylon-fenix/jvm-leaf-source-map.tsv", new Pin(914, "7794e90a8a18cd79a6e9f6285b99ca4cd4ea1976b10642506a4cceca8df28c7e")),
            Map.entry("META-INF/ceylon-fenix/library-contracts.tsv", new Pin(1626, "5a552e52474df131ae192dc84dcfe29d1d60e64b5c439abf5ecbfef14ed3e801")),
            Map.entry("META-INF/ceylon-fenix/library-entries.tsv", new Pin(9156, "f806ec45751d90166e2ce828b2a84369e038d40c42a7925e3515408b06ff45c9")),
            Map.entry("META-INF/ceylon-fenix/library-source-map.tsv", new Pin(58414, "fd0d18ea64396a62bd5897f3d83b202ca2b6c36b2621fb05fff3a8773ff8b194")),
            Map.entry("META-INF/ceylon-fenix/library-sources.tsv", new Pin(6965, "ddc71746b42d5f08c3b59ff10cbae8e3e93102ac528022e64c6210be6b7e457d")),
            Map.entry("META-INF/ceylon-fenix/runtime-object-bindings.tsv", new Pin(1792, "729c9f83ec805a6f38a3b37679b9c8d94313c91f56465a9a8133a0be9a171c1e")),
            Map.entry("META-INF/ceylon-fenix/runtime-object-source-map.tsv", new Pin(6707, "2fee73ada12cf6184490c02781c5b5adef603e20e78812a490f22727ee5ce8c5")),
            Map.entry("META-INF/ceylon-fenix/runtime-platform-bindings.tsv", new Pin(736, "9fc0e3271219f3451987ebfdec06beeecc82c14207acb870ded818109f3f1aec")),
            Map.entry("META-INF/ceylon-language-LICENSE", new Pin(11358, "cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30")),
            Map.entry("META-INF/licenses/language-LICENSE", new Pin(11358, "cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30")),
            Map.entry("META-INF/licenses/model-LICENSE", new Pin(11358, "cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30")),
            Map.entry("ceylon/language/$FirstAccess.class", new Pin(2019, "e4d5c1ceefeaf9c914dbb3a87f05bdccdcd8ea7937c151ee720276dff16d0de8")),
            Map.entry("ceylon/language/$closure0.class", new Pin(4281, "2c3e850dc3055447c8e267abb1887e3fa223407a23aa3a8597d385014505220c")),
            Map.entry("ceylon/language/$producer0$$cursor.class", new Pin(988, "8e5f21d6c84dfff53e9574845ed61c39c365fed3b682a67de17830ab7e786ddc")),
            Map.entry("ceylon/language/$producer0.class", new Pin(916, "0b66715422bb16e1efcf8729b37998802f74a9ed5d2d48e8804f387cad6cd417")),
            Map.entry("ceylon/language/AbstractAnnotation$annotation$.class", new Pin(517, "8e344364ee7b72606d4b308d4c87ecb4990162ec94979ec14ee637eae4b31749")),
            Map.entry("ceylon/language/AssertionError.class", new Pin(923, "3c561867faa8013c452bd45eb7b4218caaa3c7006cff03b95e819be719e047ec")),
            Map.entry("ceylon/language/Binary$impl.class", new Pin(1194, "9597e60c14514de6bbe6c41facfd92c78814cf155470a0c270b61f4de6b15d5a")),
            Map.entry("ceylon/language/Binary.class", new Pin(1031, "e70b8fd2ac00488763a7ed0a5e9171f4800a65503a9ce8854ae40ac0d2d8f757")),
            Map.entry("ceylon/language/Boolean.class", new Pin(3346, "c08e6442ab15eefbd889f03b144e995930ba9ca8a1608d68ad9987cdfe33c290")),
            Map.entry("ceylon/language/Callable.class", new Pin(2318, "4551f7432678c4405cb39b51475f87cde3a8e19298248bb5953791c158a65379")),
            Map.entry("ceylon/language/Category.class", new Pin(1299, "fc0e59506a2b2b0bba13ea43b54700bb4b185ff3915fc7679cd23fb61c1c302c")),
            Map.entry("ceylon/language/Collection.class", new Pin(525, "1d1a3c352848aedda3395df83b712b72087b6f2b28ea699507101308e1f32d16")),
            Map.entry("ceylon/language/Comparable.class", new Pin(1172, "8cbadd5fc3d1776196019bd57882cbe7951b43f7699fe37a5e9513c39f8316bf")),
            Map.entry("ceylon/language/Comparison.class", new Pin(653, "1448e26ec6712e9cb9b43c5396228ffeaa0efbb317584dc67b1b4a936f6c4088")),
            Map.entry("ceylon/language/Correspondence.class", new Pin(450, "5cb32c956ebd9fb664dad51edf5a7ef3e70c0bef384e5decdacc4404e0d2fadc")),
            Map.entry("ceylon/language/Exception.class", new Pin(924, "dca1bb6e686726e0ae85e014600cef1b29843ffcf2e63edb0123bbabb65620f3")),
            Map.entry("ceylon/language/FinalAnnotation$annotation$.class", new Pin(478, "33b1394914e9e1512e46951124ead6d7b2c79464104c6c1f7b530eaa74b66adf")),
            Map.entry("ceylon/language/Finished.class", new Pin(313, "c675e5bc3bac81c8936840b9615cf5fa0ccbf3b2584a38158e615c5921e502d3")),
            Map.entry("ceylon/language/InitializationError.class", new Pin(265, "0e219d5f551ef990356af5da1b1801c6d84c495635b0162ad3457d99b82b5050")),
            Map.entry("ceylon/language/Invertible$impl.class", new Pin(866, "de2dd216944d47908f538d38bed89a86da2dd0e467c2fc08d79395dc391ddd33")),
            Map.entry("ceylon/language/Invertible.class", new Pin(636, "bad6e6b91faa5a9628a7f0ec36d95f110cd25b8dec8b319d4e9e19c406ed9aeb")),
            Map.entry("ceylon/language/Iterable.class", new Pin(2778, "f02d27a6da94b41ae09209fefb772ed1dd86a8bb9cd13df108f66fa2f4ed7223")),
            Map.entry("ceylon/language/Iterator.class", new Pin(305, "181bf8abdf0bae954a9fd523659493aec521d02160ed321558b6273e14b1d2fc")),
            Map.entry("ceylon/language/List.class", new Pin(1927, "2c946eb25ec69debec4df6af0f58974ee70b63619d410bb7e86e9e5c9364f290")),
            Map.entry("ceylon/language/NativeAnnotation$annotation$.class", new Pin(615, "c41e21e65a8fa80891b3486b725d36fe79ba5bd654adc691c53c82ec7a183cd0")),
            Map.entry("ceylon/language/Ordinal.class", new Pin(362, "c67f83b19cab85c22c56f9c97b2a055a6b1b539005710a6a8c798a1f2f5aaba5")),
            Map.entry("ceylon/language/ParseException.class", new Pin(372, "a3caa3e473e8c13a031fc6c6a40a855c47be4c323e2923ef74f9f80e6fa888b6")),
            Map.entry("ceylon/language/Ranged.class", new Pin(716, "92bddb1b19bfad6e73868c1b52b56789cb81f60a39ab54241402a5eb2fc51273")),
            Map.entry("ceylon/language/Sequence.class", new Pin(969, "20d6fe97a47df178661a3674538c3a2a5fa10ae75481c3adcbc7927838ca14e5")),
            Map.entry("ceylon/language/Sequential.class", new Pin(1206, "ee5bfa56cb4d3f6d4bd05cc43475623c4a11dcbccca5ba921d0570a6da059481")),
            Map.entry("ceylon/language/SharedAnnotation$annotation$.class", new Pin(543, "7476de6889bae8ae2cc3a8cae3a41696ac951d46e868ca2ac0f65f136ea2cdb0")),
            Map.entry("ceylon/language/StaticAnnotation$annotation$.class", new Pin(511, "584d1654c81b297a373e3e7ecced71f225a75e618a722ae1f97e56ecf39293c0")),
            Map.entry("ceylon/language/Summable.class", new Pin(348, "98a8cceae9704bfc477478c392457c775c042bdf21ed44cce2f5338cc3bd3618")),
            Map.entry("ceylon/language/className_.class", new Pin(1017, "b826ef60f6a404a763a59703720f8e63d47b37168dcc0d60f582a6c44809138d")),
            Map.entry("ceylon/language/emptyIterator_.class", new Pin(1833, "ed8c767aadf8604853a7703809c7b3c5ae30b3b52c3cb4ae0c557addc2fc44f5")),
            Map.entry("ceylon/language/equal_$$t2$holder.class", new Pin(423, "bb3c11ba0a93286ec15558e5ca8a1d222eba943d66d4cc078a9646a009cacf00")),
            Map.entry("ceylon/language/equal_.class", new Pin(793, "ada0920dae38ad6a86644e90b3cb8394966ebddddf43b93e6573eb9db4955bfd")),
            Map.entry("ceylon/language/false_.class", new Pin(2021, "ffd21b88649e5d265df976cd542d06a735be24d62fa8395a43cbf5cdce88ffe0")),
            Map.entry("ceylon/language/finished_$$t7$holder.class", new Pin(435, "16a32b7a6f8e2bd765c52d0b9ffc558b8c0cb43ca0cac3aa52a7d44334f084ec")),
            Map.entry("ceylon/language/finished_.class", new Pin(772, "e0a1fb4d499568f57c036711f79c5a6c36c341550b47758563961d8fd7e6f485")),
            Map.entry("ceylon/language/identityHash_.class", new Pin(596, "ebe674f3bd95affa336276035f2646ebf4e212dffa81cb39d0bc0127ddd68a10")),
            Map.entry("ceylon/language/impl/BaseIterator.class", new Pin(1091, "ec9c69982794dda4aa207face02d9ee0bb211ce7bf53d36915c5d80cdaf59809")),
            Map.entry("ceylon/language/infinity_.class", new Pin(516, "67c700115ca8d83a8309b9bc51d9536d2840dce9f051ac087e5d89a8237d58f1")),
            Map.entry("ceylon/language/larger_$$t4$holder.class", new Pin(427, "10efab335e04204a290d5fc601db99b30bd63d5b30f4d1b630de5b82e3941f89")),
            Map.entry("ceylon/language/larger_.class", new Pin(872, "f8647b1f74e77dc60690390f223c9c0d4fa29211a101b4108607090583c1d040")),
            Map.entry("ceylon/language/largest_.class", new Pin(817, "669965cd4bd08c81c91e967ddd45fce1f751c10ff53edac5d408d07e09c20307")),
            Map.entry("ceylon/language/runtime_.class", new Pin(3733, "eee0fe80043a14ffa01bdebf13949a2eb60f05237eb802594eac36872c3d99f6")),
            Map.entry("ceylon/language/smaller_$$t3$holder.class", new Pin(431, "8308732823952bf0016369d6826426eb348fdd0c46abddec16eeadaaf515970a")),
            Map.entry("ceylon/language/smaller_.class", new Pin(876, "af5b93e2f778548841056ef18bb1b83fde3b97ab725cb366301ecc49fc6d5fe8")),
            Map.entry("ceylon/language/smallest_.class", new Pin(821, "61d8eb68fcd215e0294ec8e8b1d5658dfdb9d4d2bd0044c375afe635a40e71e8")),
            Map.entry("ceylon/language/system_.class", new Pin(2646, "57ba85d5f2b14ab522d06ce63063d14fb7345d8e023c0a9b1ad437b3b8932bee")),
            Map.entry("ceylon/language/true_.class", new Pin(2016, "330c6dee3ea5cc5cb2f0279c04493a60b9eea09748fdbad9ebaf698b9c0c512e")),
            Map.entry("org/eclipse/ceylon/compiler/java/language/AbstractArrayIterator.class", new Pin(956, "050247bc6592438b8e86d48444923fc326dffcc0f2c6d176a3f25aaf77b931f8")),
            Map.entry("org/eclipse/ceylon/compiler/java/language/AbstractIterator.class", new Pin(533, "4ba2eb6fb836eb3ec77dd2c55c4ade6a406cd0f7665feeea10e633b8c55f45b6")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/CaseTypes.class", new Pin(520, "3e4bc8761a178b620e1e9623880f98b27cc610ddf35077f622a7f72996b6f32f")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/Ceylon.class", new Pin(486, "08dbe57d89f6ab3534d42fc638fd9ec6b1528531c25e6c68fa5f9ab32a19963a")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/Class.class", new Pin(585, "60afb20b04068bedc6b99f98acc26da0bd3f4e624abec101e750e40d01409461")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/Ignore.class", new Pin(377, "174302a3b550fc65018f2623943d5ccb56cfe8491f7ddb8293fede86e3fdea52")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/Method.class", new Pin(405, "d9b860e29907b2072eb3827ffa463b9f40535b021d76b77b40259ab34b52bbd9")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/Name.class", new Pin(527, "6ec6eb94362e85ce7d27244eb0074625ffba7ba6d01d0bd93bb35847ae95ea52")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/Object.class", new Pin(461, "df029542da33668d769c2b82ffd60e16f8026be6f4435948f31515a6901a196a")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/SatisfiedTypes.class", new Pin(482, "e043107237f2fc0e15dfe68c79db2cf9a0abfe0f540537f21b655af429404051")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/Transient.class", new Pin(413, "2e25a8d4ba6044fef7f1cc78f42eb3bd0ac8ff4a534e86d301518b8a46f93be7")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/TypeInfo.class", new Pin(622, "ae84bf6912ae0bce06a4ed82a36fa8f5b09260cf6636ae660fa5656b830ceae0")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/TypeParameter.class", new Pin(687, "76f3ee643c459f1e3b466cd88b088e7af214408b57f16b44b448ff517e7d2376")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/TypeParameters.class", new Pin(506, "2714c0577e4288d0ba22a3480a834da635ddde0ba62620c4c5385b47da697956")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/ValueType.class", new Pin(411, "017435921bae42431ad183e731601de13e285da51ada3707d9a6e20afc715b66")),
            Map.entry("org/eclipse/ceylon/compiler/java/metadata/Variance.class", new Pin(1418, "0e42aaf614c73aedc61c0860f60faee45fbe8cb21c65075782e8a84d6e4b0811")),
            Map.entry("org/eclipse/ceylon/compiler/java/runtime/model/ReifiedType.class", new Pin(238, "921f7fd89dc832e23dc29477f4a5363c57841161ca6d50f9da5a45b48ec7901c")),
            Map.entry("org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor$Form.class", new Pin(1397, "7062152d02cc869641fc2259ca51814fc63e4c5a7b7d1831b1681ca9c57099e1")),
            Map.entry("org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.class", new Pin(6446, "f8049aea5a4ed18d2b7383c4b5cba165f386bac82c821e7f08cc043c6e5eb7a9")));

    private final byte[] archive;
    private final Set<String> classEntries;
    private final JvmInstanceMembers members;
    private final boolean upstream;
    final RuntimeTopLevels topLevels;

    private LanguageRuntime(byte[] archive, Set<String> classEntries, boolean upstream,
                            JvmInstanceMembers members, Map<String, byte[]> holders) {
        this.archive = archive;
        this.classEntries = classEntries;
        this.upstream = upstream;
        this.members = members;
        this.topLevels = new RuntimeTopLevels(holders);
    }

    static LanguageRuntime prepare(Path supplied, PreparedJavaDependencies dependencies) throws IOException {
        try {
            var path = supplied.toRealPath();
            if (!Files.isRegularFile(path) || !path.toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                throw invalid(supplied, "expected a regular .jar");
            if (Files.size(path) == UPSTREAM_ARCHIVE_SIZE) try (var stream = Files.newInputStream(path)) {
                var bytes = stream.readNBytes(UPSTREAM_ARCHIVE_SIZE + 1);
                if (digest(bytes).equals(UPSTREAM_LANGUAGE_SHA))
                    return prepareUpstream(bytes, dependencies, supplied);
            }
            try (var jar = new JarFile(path.toFile(), false)) {
                return prepareNative(jar, dependencies, supplied);
            }
        } catch (DependencyInputException e) {
            throw e;
        } catch (IOException e) {
            throw invalid(supplied, "cannot read JAR: " + e.getMessage());
        }
    }

    private static LanguageRuntime prepareNative(JarFile jar, PreparedJavaDependencies dependencies, Path supplied)
            throws IOException {
        var entries = new TreeMap<String, byte[]>();
        var seen = new HashSet<String>();
        var owners = new HashSet<String>();
        var enumeration = jar.entries();
        while (enumeration.hasMoreElements()) {
            var entry = enumeration.nextElement();
            var name = entry.getName();
            if (!seen.add(name)) throw invalid(supplied, "duplicate ZIP entry " + name);
            if (name.equalsIgnoreCase(JarFile.MANIFEST_NAME) || name.startsWith("META-INF/versions/"))
                throw invalid(supplied, "JAR manifests and multi-release entries are unsupported (unexpected entry " + name + ")");
            if (entry.isDirectory() && entry.getSize() == 0
                    && NATIVE_PINS.keySet().stream().anyMatch(path -> path.startsWith(name))) continue;
            var pin = NATIVE_PINS.get(name);
            if (pin == null) throw invalid(supplied, "unexpected entry " + name);
            try (var stream = jar.getInputStream(entry)) {
                var bytes = stream.readNBytes(pin.size() + 1);
                if (entry.getSize() != pin.size() || bytes.length != pin.size() || !digest(bytes).equals(pin.sha256()))
                    throw invalid(supplied, "entry fingerprint mismatch: " + name);
                entries.put(name, bytes);
            }
            if (name.endsWith(".class")) owners.add(name);
        }
        if (!entries.keySet().equals(NATIVE_PINS.keySet())) {
            var missing = new HashSet<>(NATIVE_PINS.keySet());
            missing.removeAll(entries.keySet());
            throw invalid(supplied, "missing entries " + missing.stream().sorted().toList());
        }
        for (var name : owners) dependencies.rejectBinaryCollision(binaryName(name), "language runtime binary");
        var snapshot = new ByteArrayOutputStream();
        try (var output = new JarOutputStream(snapshot)) {
            output.setLevel(Deflater.NO_COMPRESSION);
            for (var entry : entries.entrySet()) {
                var staged = new JarEntry(entry.getKey());
                staged.setTime(0);
                output.putNextEntry(staged);
                output.write(entry.getValue());
                output.closeEntry();
            }
        }
        var memberFiles = new TreeMap<String, byte[]>();
        var holders = new TreeMap<String, byte[]>();
        for (var entry : owners) {
            var owner = binaryName(entry);
            var contents = entries.get(entry);
            memberFiles.put(owner, contents);
            if (RuntimeTopLevels.holder(owner)) holders.put(owner, contents);
        }
        return new LanguageRuntime(snapshot.toByteArray(), Set.copyOf(owners), false,
                JvmInstanceMembers.forVerifiedArchive(memberFiles), holders);
    }

    // Whole-archive pins for the reviewed upstream bootstrap build at 060c4faecb.
    private static LanguageRuntime prepareUpstream(byte[] archive,
            PreparedJavaDependencies dependencies, Path supplied) throws IOException {
        var expected = new HashSet<>(Set.of(UPSTREAM_COMMON_SHA, UPSTREAM_MODEL_SHA));
        for (var dependency : dependencies.classPath())
            if (Files.isRegularFile(dependency))
                expected.remove(digest(Files.readAllBytes(dependency)));
        if (!expected.isEmpty())
            throw invalid(supplied, "upstream bootstrap requires its matching common and model JARs as explicit Java dependencies");
        var owners = new HashSet<String>();
        var memberOwners = new HashSet<>(Set.of(ITERABLE, PublicAppliedTypes.MAP, PublicAppliedTypes.ENTRY, CHARACTER,
                BYTE, FLOAT, INTEGER, STRING, LIST, TUPLE, EMPTY_SINGLETON, COMPARISON, UpstreamIteration.RANGE_OWNER));
        memberOwners.addAll(COMPARISON_CASES);
        memberOwners.addAll(RUNTIME_SINGLETONS);
        var memberFiles = new TreeMap<String, byte[]>();
        var holders = new TreeMap<String, byte[]>();
        // Index the same bytes that were verified, independent of subsequent path changes.
        try (var zip = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(archive))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                var name = entry.getName();
                if (!name.endsWith(".class")) continue;
                dependencies.rejectBinaryCollision(binaryName(name),
                        "language runtime binary");
                owners.add(name);
                var owner = binaryName(name);
                boolean members = memberOwners.contains(owner);
                boolean holder = RuntimeTopLevels.holder(owner);
                if (members || holder) {
                    var contents = zip.readAllBytes();
                    if (members) memberFiles.put(owner, contents);
                    if (holder) holders.put(owner, contents);
                }
            }
        }
        if (!memberFiles.keySet().equals(memberOwners)) throw invalid(supplied, "missing upstream JVM member metadata");
        return new LanguageRuntime(archive, Set.copyOf(owners), true, new JvmInstanceMembers(memberFiles), holders);
    }

    private static DependencyInputException invalid(Path supplied, String reason) {
        return new DependencyInputException(supplied.toString(), "Invalid language runtime: " + reason);
    }

    private static String digest(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }

    Path stage(Path directory) throws IOException {
        return Files.write(directory.resolve("language-runtime.jar"), archive);
    }

    boolean owns(String binaryName) {
        return classEntries.contains(classEntry(binaryName));
    }

    boolean isUpstream() {
        return upstream;
    }

    JvmInstanceMembers members() { return members; }

    JvmInstanceMembers upstreamMembers() {
        if (!isUpstream()) throw new IllegalStateException("Public JVM bindings require the upstream language runtime");
        return members;
    }

    ReifiedIterableMembers reifiedIterableMembers() {
        if (!isUpstream()) throw new IllegalStateException("Public Iterable requires the upstream language runtime");
        return new ReifiedIterableMembers(members);
    }

    static boolean standaloneSingleton(String binding) {
        return SINGLETON.equals(binding) || COMPARISON_CASES.contains(binding) || RUNTIME_SINGLETONS.contains(binding);
    }

    static boolean standaloneReference(String binding) {
        return binding.startsWith("ceylon.language.")
                || binding.startsWith("org.eclipse.ceylon.compiler.java.runtime.");
    }

    private static String binaryName(String classEntry) {
        return classEntry.substring(0, classEntry.length() - ".class".length()).replace('/', '.');
    }

    private static String classEntry(String binaryName) {
        return binaryName.replace('.', '/') + ".class";
    }
}
