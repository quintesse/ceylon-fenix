package org.eclipse.ceylon.fenix.jvm;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.jar.*;
import java.util.zip.Deflater;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedRuntimeObjects;
import org.eclipse.ceylon.fenix.interop.DependencyInputException;
import org.eclipse.ceylon.fenix.interop.PreparedJavaDependencies;

/** Byte-verified local build of a supported language slice. No input class is loaded. */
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
    private static final Set<String> COMPARISON_CASES =
            Set.of("ceylon.language.equal_", "ceylon.language.smaller_", "ceylon.language.larger_");
    private static final Set<String> RUNTIME_SINGLETONS = Arrays.stream(VerifiedRuntimeObjects.Source.values())
            .map(VerifiedRuntimeObjects.Source::owner).collect(java.util.stream.Collectors.toUnmodifiableSet());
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
    private static final String FLOAT_SINGLETON_RECORD = "META-INF/ceylon-fenix/" + SingletonRuntimeProduct.FLOAT_BINDINGS;
    private static final String ADDITIVE_RECORD = "META-INF/ceylon-fenix/" + AdditiveRuntimeProduct.BINDINGS;
    private static final String BINARY_RECORD = "META-INF/ceylon-fenix/" + BinaryRuntimeProduct.BINDINGS;
    private static final String BOXED_BYTE_RECORD = "META-INF/ceylon-fenix/" + ByteRuntimeProduct.BINDINGS;
    private static final String COMPLETE_FLOAT_OWNER = "META-INF/ceylon-fenix/" + FloatCompleteRuntimeProduct.BINDINGS;
    private static final String FLOAT_NATIVE_EXTREMA = "META-INF/ceylon-fenix/" + FloatNativeExtremaRuntimeProduct.BINDINGS;
    private static final String FLOAT_NATIVE_AGGREGATES = "META-INF/ceylon-fenix/" + FloatNativeAggregateRuntimeProduct.BINDINGS;
    private static final String FLOAT_ARRAY_OPERATIONS = "META-INF/ceylon-fenix/" + FloatArrayRuntimeProduct.OPERATIONS;
    private static final String FLOAT_ARRAY_RECORD = "META-INF/ceylon-fenix/" + FloatArrayRuntimeProduct.BINDINGS;
    private static final String FLOAT_INDEXED_RECORD = "META-INF/ceylon-fenix/" + FloatIndexedRuntimeProduct.BINDINGS;
    private static final String FLOAT_FORMAT_RECORD = "META-INF/ceylon-fenix/" + FloatFormatHelpersRuntimeProduct.FORMAT_BINDINGS;
    private static final String FLOAT_FORMAT_HELPERS_RECORD = "META-INF/ceylon-fenix/" + FloatFormatHelpersRuntimeProduct.BINDINGS;
    private static final String STRING_BUILDER_RECORD = "META-INF/ceylon-fenix/" + StringBuilderRuntimeProduct.BINDINGS;
    private static final String FLOAT_PARSE_RECORD = "META-INF/ceylon-fenix/" + FloatParseRuntimeProduct.BINDINGS;
    private static final String FLOAT_PARSER_RECORD = "META-INF/ceylon-fenix/" + FloatParserRuntimeProduct.BINDINGS;
    private static final String FLOAT_PARSE_RESULT_RECORD = "META-INF/ceylon-fenix/" + LinkedFloatParseResult.BINDINGS;
    private static final String FLOAT_EXTREMA_RECORD = "META-INF/ceylon-fenix/" + FloatExtremaRuntimeProduct.BINDINGS;
    private static final String FLOAT_DIRECT_RECORD = "META-INF/ceylon-fenix/" + FloatDirectRuntimeProduct.BINDINGS;
    private static final String FLOAT_PAIR_RECORD = "META-INF/ceylon-fenix/" + FloatPairRuntimeProduct.BINDINGS;
    private static final String FLOAT_AGGREGATES_RECORD = "META-INF/ceylon-fenix/" + FloatAggregateRuntimeProduct.BINDINGS;
    private static final String FLOAT_PROTOCOLS_RECORD = "META-INF/ceylon-fenix/" + FloatProtocolRuntimeProduct.BINDINGS;
    private static final String NUMBER_PROTOCOLS_RECORD = "META-INF/ceylon-fenix/" + NumberRuntimeProduct.BINDINGS;
    private static final String BYTE_SINGLETON_RECORD = "META-INF/ceylon-fenix/" + SingletonRuntimeProduct.BYTE_BINDINGS;
    private static final String STRING_RECORD = "META-INF/ceylon-fenix/" + StringRuntimeProduct.BINDINGS;
    private static final String CATEGORY_RECORD = "META-INF/ceylon-fenix/" + CategoryRuntimeProduct.BINDINGS;
    private static final String PROVENANCE = "META-INF/ceylon-fenix/library-sources.tsv";
    private static final String ENTRY_INDEX = "META-INF/ceylon-fenix/library-entries.tsv";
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
    private static final Pin COMPARISON_PROVENANCE =
            new Pin(2276, "b787e4af036542fd35923a924570f9d5bde06fd6728cc9ae1bd91bd05e51c4f8");
    private static final Map<String, Pin> COMPARISON_PINS = comparisonPins();
    private static final Pin ORDERING_PROVENANCE =
            new Pin(2607, "518dc3f0521730c2ca45f4c7844c8e6819e2352dbbbe805f3ea99f59aedff508");
    private static final Map<String, Pin> ORDERING_PINS = orderingPins();
    private static final Pin JVM_LEAVES_PROVENANCE =
            new Pin(2831, "7b4ac2e5edd38177abbd058b7d3c3a6b838cc336456044595aa4724996c0f431");
    private static final Map<String, Pin> JVM_LEAVES_PINS = jvmLeavesPins();
    private static final Pin ITERATOR_PROVENANCE =
            new Pin(3087, "1ae08bd424517ee639e19fc9340c92546fe616d39106db87bc4b766149ce0ca2");
    private static final Map<String, Pin> ITERATOR_PINS = iteratorPins();

    private static final Pin RUNTIME_OBJECTS_PROVENANCE =
            new Pin(3425, "b7fbedc671d4d3e0eaebbef8ec53086a9b71b83d0c6c684e7c05557c5ddf6a43");
    private static final Map<String, Pin> RUNTIME_OBJECTS_PINS = runtimeObjectsPins();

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

    // The reviewed M149 product adds four owners, three private holders and two records.
    private static Map<String, Pin> comparisonPins() {
        var pins = new HashMap<>(BOXED_PINS);
        pins.put(PROVENANCE, COMPARISON_PROVENANCE);
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(2873, "42d35b8aab3f3b444cdd521f97dce408b59c9fc8952918af929e2b8db9a0212c"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(463, "1068f49bac1bc4f1f8517579cb5a2d9fc5534a5220a2d72e91127b9b9ef34f88"));
        pins.put(classEntry(COMPARISON), new Pin(775, "dbeece5082f755104a984c3f47bedb4ccb7a55a50eec924d1368e1c64a93298b"));
        pins.put("ceylon/language/equal_.class", new Pin(786, "17ae771cb80cefb6b0d149da58d7093eaa48f0e682a0ddf4aa0c3b748d4074de"));
        pins.put("ceylon/language/equal_$$holder.class", new Pin(417, "b6dbccde41763aba0e2aa0d1a1cdb4210a4911e7ce8c14d5e05168723272097d"));
        pins.put("ceylon/language/larger_.class", new Pin(865, "da14cb4cc3ea311f689d0df926d96315f27a1412290f4f1a8519637b3844a4d8"));
        pins.put("ceylon/language/larger_$$holder.class", new Pin(421, "8450dfb4db01940edaccfaea88083a6d243047e4d56c25d77ccab5dd63533fec"));
        pins.put("ceylon/language/smaller_.class", new Pin(869, "c59baeb9d674b63866b37970ddce8ebc3d4e5f30ff8748a62ffd873a5cce37ab"));
        pins.put("ceylon/language/smaller_$$holder.class", new Pin(425, "ab6f3ded8a1e1c0824429d0a1e475e7b0a56161cf4419121fe11bc7135d3c85e"));
        return Map.copyOf(pins);
    }

    // The reviewed M158 ordering product adds one interface, two function owners and updated records.
    private static Map<String, Pin> orderingPins() {
        var pins = new HashMap<>(COMPARISON_PINS);
        pins.put(PROVENANCE, ORDERING_PROVENANCE);
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(3177, "dcc9d1330554beaf15884c25318dd20efdf885f234600bb71da805ca527e7824"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(944, "29b8dad8b939250d8aa88757cb97f39ab529622e8b701245dbf477a4b2372435"));
        pins.put(classEntry(COMPARABLE), new Pin(1012, "d28a96628b2e79900a0938e589026222f124ad990c08ff5d1a0734edce2b7a89"));
        pins.put(classEntry(SMALLEST), new Pin(820, "c312a163e2030d0b119562221f9b63a24e3cf4fa6294a38b467fb613cfbf9747"));
        pins.put(classEntry(LARGEST), new Pin(816, "4cf5edfd49ada8a94c3a30f4210749f863262f679f6d818fa5b7271639971e6b"));
        return Map.copyOf(pins);
    }

    private final Map<String, byte[]> entries;
    private final UpstreamArchive upstreamArchive;
    private record UpstreamArchive(byte[] bytes, Set<String> classEntries, byte[] iterable) {}

    private LanguageRuntime(Map<String, byte[]> entries) {
        this(entries, null);
    }

    private LanguageRuntime(Map<String, byte[]> entries, UpstreamArchive upstreamArchive) {
        this.entries = entries;
        this.upstreamArchive = upstreamArchive;
    }

    private static Map<String, Pin> jvmLeavesPins() {
        var pins = new HashMap<>(ORDERING_PINS);
        pins.put(PROVENANCE, JVM_LEAVES_PROVENANCE);
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(3612, "377123afe76d6879da0fbc0b079b3b0467fb6f7e06ad4b7516f61805956a6b99"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(1441, "db8b85e2a43d005303712da183a1a3467f6d6cf9d1ef85bee69d08467bf657fe"));
        pins.put("META-INF/ceylon-fenix/jvm-leaf-bindings.tsv",
                new Pin(541, "52678d433864332184afe441a4d084edd70abca6dabde43d254436789748f861"));
        pins.put("META-INF/ceylon-fenix/jvm-leaf-source-map.tsv",
                new Pin(459, "56767d68814159d6daccfb5caa836e56aea47c295166a6421f27c69f7f1caaa8"));
        pins.put("ceylon/language/identityHash_.class",
                new Pin(374, "17bc6f276006d922047e20afe7813993089bc82712c891ac094da6273e3b24dc"));
        pins.put("ceylon/language/infinity_.class",
                new Pin(294, "bc758021ce5caf27b06c6c78bfbc3f028614846bde36133f9ee17d14e06bbcb4"));
        return Map.copyOf(pins);
    }

    static void verifyJvmLeavesPayload(Path classes) throws IOException {
        verifyPayload(classes, JVM_LEAVES_PINS, Set.of());
    }

    private static Map<String, Pin> iteratorPins() {
        var pins = new HashMap<>(JVM_LEAVES_PINS);
        pins.put(PROVENANCE, ITERATOR_PROVENANCE);
        pins.put(classEntry(INTEGER), new Pin(6736, "886d0f20a803a1df6641f27620dbcbd6fae950a5438f58646472b7e4699b70dd"));
        pins.put(classEntry(ITERATOR), new Pin(220, "046e1b1bc5cf680ce56be8d2add613ceb4b6af2e4bb77b055768221bd9673339"));
        pins.put("META-INF/ceylon-fenix/iterator-binding.tsv",
                new Pin(138, "ac0c43c4316235b523df503d45140ced9040752d6a1fa0201b9209bb3dd8ed13"));
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(3824, "811e794e8f81c9d85066c3f8792d23ce9da1a614bb9bafe72accb1528ac22bab"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(1878, "1327c14438d7f16395116e854b3198da4e618ead75ba86614a7f46fedc8b211e"));
        return Map.copyOf(pins);
    }

    static void verifyIteratorPayload(Path classes) throws IOException {
        verifyPayload(classes, ITERATOR_PINS, Set.of());
    }

    private static Map<String, Pin> runtimeObjectsPins() {
        var pins = new HashMap<>(ITERATOR_PINS);
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(4605, "c815c749820bc1df7b38ca3787548d558d185ac6951c53f219b9492e7ae44f3f"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(2178, "04c84084c5d178cbceaeaf959905f5f2c9c05eb2ed0adf20b413ad45a678aa74"));
        pins.put(PROVENANCE, RUNTIME_OBJECTS_PROVENANCE);
        pins.put("META-INF/ceylon-fenix/runtime-object-bindings.tsv",
                new Pin(4249, "ae39ca90666d06ea4484d2813e3a4570b83d3dd5f9fc22cab297c7fd8f09e605"));
        pins.put("META-INF/ceylon-fenix/runtime-object-source-map.tsv",
                new Pin(9088, "9df6953c0c562cfd93d0a29289ce7cebf491d37676ed5b54962802a61010029d"));
        pins.put("META-INF/ceylon-fenix/runtime-platform-bindings.tsv",
                new Pin(1722, "1220941d47cf468755260eac55aa315692439bb7fe11f0f7fb35bcf2cc9ef089"));
        pins.put("ceylon/language/$FirstAccess.class",
                new Pin(2019, "e4d5c1ceefeaf9c914dbb3a87f05bdccdcd8ea7937c151ee720276dff16d0de8"));
        pins.put("ceylon/language/InitializationError.class",
                new Pin(265, "0e219d5f551ef990356af5da1b1801c6d84c495635b0162ad3457d99b82b5050"));
        pins.put("ceylon/language/runtime_.class",
                new Pin(3799, "06a49fafad03b39af987dd2c7e18fd1180c0b197525612ff44cc5a0aedc08c75"));
        pins.put("ceylon/language/system_.class",
                new Pin(2646, "57ba85d5f2b14ab522d06ce63063d14fb7345d8e023c0a9b1ad437b3b8932bee"));
        return Map.copyOf(pins);
    }

    static void verifyRuntimeObjectsPayload(Path classes) throws IOException {
        verifyPayload(classes, RUNTIME_OBJECTS_PINS, Set.of());
    }

    private static final Pin NOMINAL_PROVENANCE = new Pin(5631, "d3faf8548d8deea497d183244694e85f38f3d7c56b3d28de49ccf003e413a403");
    private static final Map<String, Pin> NOMINAL_PINS = nominalPins();

    private static Map<String, Pin> nominalPins() {
        var pins = new HashMap<>(RUNTIME_OBJECTS_PINS);
        pins.put(PROVENANCE, NOMINAL_PROVENANCE);
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(6884, "658d854e4a5480884c47c19f2489146cdcdef06519efad736014cb2d69f3f0cb"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(3039, "1a6504f4112612fa50c1dddb8a7fbe71bf1625b44ee2024364289afa397ed4c1"));
        pins.put("META-INF/ceylon-fenix/nominal-bindings.tsv",
                new Pin(3824, "4176477c2d18549e9f4f1b917fd68d93f11422843e894ac33896e0b12d9699d1"));
        pins.put("ceylon/language/AbstractAnnotation$annotation$.class",
                new Pin(517, "8e344364ee7b72606d4b308d4c87ecb4990162ec94979ec14ee637eae4b31749"));
        pins.put("ceylon/language/Boolean.class",
                new Pin(3346, "c08e6442ab15eefbd889f03b144e995930ba9ca8a1608d68ad9987cdfe33c290"));
        pins.put("ceylon/language/ParseException.class",
                new Pin(246, "145db76daa579599a6849519d51ae9e96bcd5ad240f16f3c4c8432119a50c033"));
        pins.put("ceylon/language/StaticAnnotation$annotation$.class",
                new Pin(511, "584d1654c81b297a373e3e7ecced71f225a75e618a722ae1f97e56ecf39293c0"));
        pins.put("ceylon/language/false_.class",
                new Pin(2021, "ffd21b88649e5d265df976cd542d06a735be24d62fa8395a43cbf5cdce88ffe0"));
        pins.put("ceylon/language/impl/BaseIterator.class",
                new Pin(1178, "68a57e67dff723f67d9ec256b6101881875a39a224372f52a0f709e37acd568b"));
        pins.put("ceylon/language/parseBoolean_.class",
                new Pin(1424, "7abb3f1bf4b962390a4dc2a78169257241274c188b534fcac800f20b8d117875"));
        pins.put("ceylon/language/true_.class",
                new Pin(2016, "330c6dee3ea5cc5cb2f0279c04493a60b9eea09748fdbad9ebaf698b9c0c512e"));
        pins.put("org/eclipse/ceylon/compiler/java/language/AbstractArrayIterator.class",
                new Pin(955, "1ced78131da39381b9c3c3f9ca8123c44806bcafb42691faa9044279e6946400"));
        pins.put("org/eclipse/ceylon/compiler/java/language/AbstractIterator.class",
                new Pin(533, "4ba2eb6fb836eb3ec77dd2c55c4ade6a406cd0f7665feeea10e633b8c55f45b6"));
        pins.put("org/eclipse/ceylon/compiler/java/metadata/CaseTypes.class",
                new Pin(520, "3e4bc8761a178b620e1e9623880f98b27cc610ddf35077f622a7f72996b6f32f"));
        pins.put("org/eclipse/ceylon/compiler/java/metadata/Class.class",
                new Pin(585, "60afb20b04068bedc6b99f98acc26da0bd3f4e624abec101e750e40d01409461"));
        pins.put("org/eclipse/ceylon/compiler/java/metadata/Object.class",
                new Pin(461, "df029542da33668d769c2b82ffd60e16f8026be6f4435948f31515a6901a196a"));
        pins.put("org/eclipse/ceylon/compiler/java/metadata/SatisfiedTypes.class",
                new Pin(482, "e043107237f2fc0e15dfe68c79db2cf9a0abfe0f540537f21b655af429404051"));
        pins.put("org/eclipse/ceylon/compiler/java/metadata/Transient.class",
                new Pin(413, "2e25a8d4ba6044fef7f1cc78f42eb3bd0ac8ff4a534e86d301518b8a46f93be7"));
        pins.put("org/eclipse/ceylon/compiler/java/metadata/ValueType.class",
                new Pin(411, "017435921bae42431ad183e731601de13e285da51ada3707d9a6e20afc715b66"));
        pins.put("org/eclipse/ceylon/compiler/java/runtime/model/ReifiedType.class",
                new Pin(238, "921f7fd89dc832e23dc29477f4a5363c57841161ca6d50f9da5a45b48ec7901c"));
        pins.put("org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.class",
                new Pin(2982, "aa00df576d3c6ff1da142f020c92f568569cb01ea930714fae18fefd0c7c729e"));
        return Map.copyOf(pins);
    }

    static void verifyNominalPayload(Path classes) throws IOException {
        verifyPayload(classes, NOMINAL_PINS, Set.of());
    }

    private static final Pin CHARACTER_PROVENANCE = new Pin(6369, "ea94f51823d0ba8b9802f63f281fdf1422a176887e3fee8ea5e901716149c6c0");
    private static final Map<String, Pin> CHARACTER_PINS = characterPins();

    private static Map<String, Pin> characterPins() {
        var pins = new HashMap<>(NOMINAL_PINS);
        pins.put(PROVENANCE, CHARACTER_PROVENANCE);
        pins.put("META-INF/ceylon-fenix/character-bindings.tsv",
                new Pin(1936, "baa46544180f4bb83b27b3e64c8fbf0938ade53672807e162080046fff958e3a"));
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(7750, "085ac24010bf19a4315c4332745b299366c2cae96b52dd9b6e35acfcaa832261"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(3560, "af0969a87100e2499bb699577b0a7869067942cc47fc699453a8b6cf192de0bf"));
        pins.put(classEntry(CHARACTER), new Pin(9950, "44d6bc786d53f7a67252196e97aa47897d306222620f6423735877ac7ed8c2de"));
        pins.put(classEntry(COMPARABLE), new Pin(1004, "30a9ec040d12b2bc4143ad20e0a674c40fbb851729e2376e3b38e8026d892d6b"));
        pins.put(classEntry(COMPARABLE + "$impl"), new Pin(1463, "a535d3ee0cfee94a0b081af63af17a7aceab05876aa57d656241188dbc788874"));
        pins.put(classEntry(ORDINAL), new Pin(312, "54054a98b6313c2d8b5a039b382bccccaf70876daa025db8b34f4e05fb0750b4"));
        pins.put(classEntry(ENUMERABLE), new Pin(993, "d388ff8a26fc2aa6a453e3444584e76bc9f87086f768a9d67484232de1b132b4"));
        pins.put(classEntry(ENUMERABLE + "$impl"), new Pin(975, "d36d6e0de46b0352fc75315c259b51d1c79ffa2118e1e891370aca8546fc6a71"));
        pins.put("ceylon/language/FinalAnnotation$annotation$.class",
                new Pin(478, "33b1394914e9e1512e46951124ead6d7b2c79464104c6c1f7b530eaa74b66adf"));
        pins.put("org/eclipse/ceylon/compiler/java/Util.class",
                new Pin(1088, "7e9794b19c5567b731f934a35546c4bff369b6041a507ee89f7da65f2036b87a"));
        return Map.copyOf(pins);
    }

    static void verifyCharacterPayload(Path classes) throws IOException {
        verifyPayload(classes, CHARACTER_PINS, Set.of());
    }

    private static final Pin EMPTY_SEQUENCE_PROVENANCE = new Pin(7320, "798142e5546f7fd023a2ab7c56ce4c31bd3aed646bd93e313a3231aa29b4b1d3");
    private static final Map<String, Pin> EMPTY_SEQUENCE_PINS = emptySequencePins();

    private static Map<String, Pin> emptySequencePins() {
        var pins = new HashMap<>(CHARACTER_PINS);
        pins.put(PROVENANCE, EMPTY_SEQUENCE_PROVENANCE);
        pins.put("META-INF/ceylon-fenix/empty-sequence-bindings.tsv",
                new Pin(1119, "31ec5d8958f47b70bee59aa62cbd4c55bade406f7a24a80985ff48d36dbebc4f"));
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(8860, "41b4ad487478dd5763fcdbbbbf243fef806addaf3bde55447e60edc210244eac"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(4321, "4dec1c3f4df10420df0afdb62be64e9cf5765bc180e5f4ea928b85823907161d"));
        pins.put(classEntry(LIST), new Pin(554, "17b50607de9dc5a07e4db114f08cb99f212807637cacc97f9ffa31fc13ff6bd0"));
        pins.put(classEntry(SEQUENTIAL), new Pin(481, "739c9787d9994e53a44319a5e6ee93deb4cacbca41850f602a18087cd3fb1204"));
        pins.put(classEntry(EMPTY), new Pin(988, "60a8a2715eb71ded1bef9f19a86a07258b6bda6f9cb5301279661b394942ea35"));
        pins.put(classEntry(EMPTY_SINGLETON), new Pin(429, "0ee6e196423455c550a2ea5ad2b91e9b60c66be56bfad5b2a2e023fb328edd43"));
        pins.put(classEntry(EMPTY_ITERATOR), new Pin(745, "0f5e3e0c76b6da56e37dc0c0863c449c6820d38aaaf8085ea8be44157802b236"));
        pins.put(classEntry(CALLABLE), new Pin(2318, "4551f7432678c4405cb39b51475f87cde3a8e19298248bb5953791c158a65379"));
        pins.put(METADATA + "TypeParameter.class", new Pin(687, "76f3ee643c459f1e3b466cd88b088e7af214408b57f16b44b448ff517e7d2376"));
        pins.put(METADATA + "TypeParameters.class", new Pin(506, "2714c0577e4288d0ba22a3480a834da635ddde0ba62620c4c5385b47da697956"));
        pins.put(METADATA + "Variance.class", new Pin(1418, "0e42aaf614c73aedc61c0860f60faee45fbe8cb21c65075782e8a84d6e4b0811"));
        return Map.copyOf(pins);
    }

    private static final Pin TUPLE_PROVENANCE = new Pin(7798, "4126557041bc367c9ef4439bb638abce46192fd654a6f2df819af9a4c2b92eb6");
    private static final Map<String, Pin> TUPLE_PINS = tuplePins();

    private static Map<String, Pin> tuplePins() {
        var pins = new HashMap<>(EMPTY_SEQUENCE_PINS);
        pins.put(PROVENANCE, TUPLE_PROVENANCE);
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(9280, "6867799e8a072b6d8d609aaacdd96a1eea621e835f1b9a629d1dd859e46c434c"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(5234, "cf0d71c1b56bb2c983c4d0a32865129ac6b26c0c53fd7c740c2d681f612c62a0"));
        pins.put("META-INF/ceylon-fenix/tuple-bindings.tsv",
                new Pin(929, "56da6aecc6508fbf4823ac701b19c94551a577e6e0f2d9cc263cd7d69a1d5091"));
        pins.put(classEntry(SEQUENCE), new Pin(319, "a8208a1ecd1fd6c518c869158a0ab1122e62d20079eedcba621e096fbc47ffd5"));
        pins.put(classEntry(TUPLE), new Pin(5361, "86184e3c54dbe0e97800c52c73d84cd81d8e131ab745085da7ab35ec7a89ef77"));
        pins.put(classEntry(TUPLE + "$TupleIterator"), new Pin(1538, "d121236de367723f8e88db53653bb0b76ca6e2234419d20ba1fa3432d96f08ff"));
        return Map.copyOf(pins);
    }

    static void verifyTuplePayload(Path classes) throws IOException {
        verifyPayload(classes, TUPLE_PINS, Set.of());
    }

    private static final Pin EMPTY_OR_SINGLETON_PROVENANCE =
            new Pin(7916, "1095ea6715d9d9953c881663e02bbc809c77d51ba81b7a75df5e3dcbaea7b0dc");
    private static final Map<String, Pin> EMPTY_OR_SINGLETON_PINS = emptyOrSingletonPins();

    private static Map<String, Pin> emptyOrSingletonPins() {
        var pins = new HashMap<>(TUPLE_PINS);
        pins.put(PROVENANCE, EMPTY_OR_SINGLETON_PROVENANCE);
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(9513, "d5c1b9a3d83e16491b707790de6de86cdde1e8df62fc9d44ca9c55542ee47211"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(5529, "86d0b300c317daf31349711afcd787b241035e3f8811cf443d93712d65a97399"));
        pins.put("META-INF/ceylon-fenix/empty-or-singleton-bindings.tsv",
                new Pin(307, "d6b511baa2a4d3a0a3609280d72819145d19b0a5bcf0422a35b4b937b03c23e5"));
        pins.put(classEntry(EMPTY_OR_SINGLETON), new Pin(1574, "86dcf5e16e915b634aa157157bc3b146a6e6d368716c543a001f40e8abeb48d5"));
        return Map.copyOf(pins);
    }

    static void verifyEmptyOrSingletonPayload(Path classes) throws IOException {
        verifyPayload(classes, EMPTY_OR_SINGLETON_PINS, Set.of());
    }

    private static final Pin SINGLETON_PROVENANCE =
            new Pin(8027, "e0e83470d3ffae845ac657aca7f5f39078e4546bc7efceb47d24e640a98bf171");
    private static final Map<String, Pin> SINGLETON_PINS = singletonPins();

    private static Map<String, Pin> singletonPins() {
        var pins = new HashMap<>(EMPTY_OR_SINGLETON_PINS);
        pins.put(PROVENANCE, SINGLETON_PROVENANCE);
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(9837, "cf06b1074f68a4c741050e62e8d5892c0740265dec880b779cc0c77443edae70"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(6189, "845285091153b400c587f0aa91d472e5278772b202e2a98dcac98a5fb5fb56fa"));
        pins.put("META-INF/ceylon-fenix/singleton-bindings.tsv",
                new Pin(800, "3daba50d43a5a9210b526ff52f1a20b02480c85e284389ad85668d41b3b82927"));
        pins.put(classEntry(SINGLETON_CLASS), new Pin(2333, "de465022b21dc7ba285bd437b5c43a0d47fa5bc212f7ac723338ef3f6c131803"));
        pins.put(classEntry(SINGLETON_CLASS + "$Cursor"), new Pin(981, "96f2be9bba688e0232ee3d1f18ddc160321689ce9f92bf5a3608a92a3b265ab7"));
        return Map.copyOf(pins);
    }

    static void verifySingletonPayload(Path classes) throws IOException {
        verifyPayload(classes, SINGLETON_PINS, Set.of());
    }

    private static final Pin OPTIONAL_SINGLETON_PROVENANCE =
            new Pin(8142, "d1958f85de4294dd56bf1e8b3dc1f75fcde2afac094c55c728c3b81403916c70");
    private static final Map<String, Pin> OPTIONAL_SINGLETON_PINS = optionalSingletonPins();

    private static Map<String, Pin> optionalSingletonPins() {
        var pins = new HashMap<>(SINGLETON_PINS);
        pins.put(PROVENANCE, OPTIONAL_SINGLETON_PROVENANCE);
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(10057, "36420ebe989f4d3c7dc9b7efcd6b5aedfb1e4b8b58330d19401c5a6b16b8ab01"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(6360, "557b7efeaf1e67ffddec77e25298cfb689fa8cbaa1e9a920e39f21e8983f5b97"));
        pins.put("META-INF/ceylon-fenix/optional-descriptor-bindings.tsv",
                new Pin(440, "36638af54f07cf3306108ef86700f463186cfaed5456f3016c262b40c18bb508"));
        pins.put(classEntry(NULL_CLASS), new Pin(198, "fe07e4166e28c0186100cf8f9ea06be5b12127444b826ff770e00c13ff018cf7"));
        pins.put(classEntry(SINGLETON_CLASS), new Pin(2588, "8db61b82ff7fdeb3ddede44f9fb5be1b860509b17bf62dc3e9ef0ceeeece5751"));
        pins.put(classEntry(SINGLETON_CLASS + "$Cursor"), new Pin(981, "56ffc98393fff1ee0d810a94e43d7feeaa25bda3d5862c803cb39d770018c21a"));
        pins.put(classEntry(TYPE_DESCRIPTOR), new Pin(4702, "b10567ff60d07a1793d2cfc2c0498de5fe334dfd6250bc8d0a165ad7f5b13363"));
        return Map.copyOf(pins);
    }

    static void verifyOptionalSingletonPayload(Path classes) throws IOException {
        verifyPayload(classes, OPTIONAL_SINGLETON_PINS, Set.of());
    }

    private static final Pin FIXED_UNARY_CALLABLE_PROVENANCE =
            new Pin(8477, "a361fa8d345b6d721693bbb9b2c446428f7357da25a3e31590c3ccb8cad3c760");
    private static final Map<String, Pin> FIXED_UNARY_CALLABLE_PINS = fixedUnaryCallablePins();

    private static Map<String, Pin> fixedUnaryCallablePins() {
        var pins = new HashMap<>(OPTIONAL_SINGLETON_PINS);
        pins.put(PROVENANCE, FIXED_UNARY_CALLABLE_PROVENANCE);
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(10305, "3e6b86d9414a97bf0c17bac14fdb1c6780bfcd7eb40b61623b2640e90b0b5a52"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(6438, "3ba3b33ff5864adff823ee85325da1273a0629c662f44b11dc3d7ba98709639f"));
        pins.put("META-INF/ceylon-fenix/" + CallableRuntimeProduct.BINDINGS,
                new Pin(542, "f78030f7df0a54f54090672d6854af043b150d8a7052ee36a59dd1aeafe073d7"));
        pins.put(classEntry(ABSTRACT_CALLABLE),
                new Pin(4610, "195e6acc2c2e6a5ba630fbd13bf7bf8724e68cb932472d60055e51afc796e0c1"));
        pins.put(classEntry(TYPE_DESCRIPTOR),
                new Pin(4779, "b3bcdb7ded54a047248f76e22da9ce1e6f5a9468e20a8490c0d96f5c2f7456ef"));
        return Map.copyOf(pins);
    }

    static void verifyFixedUnaryCallablePayload(Path classes) throws IOException {
        verifyPayload(classes, FIXED_UNARY_CALLABLE_PINS, Set.of());
    }

    static void verifyContextualPayload(Path classes) throws IOException {
        var support = new HashMap<>(FIXED_UNARY_CALLABLE_PINS);
        var newEntries = new HashSet<>(ContextualRuntimeProduct.ENTRIES);
        for (var record : List.of(PROVENANCE, "META-INF/ceylon-fenix/library-entries.tsv",
                "META-INF/ceylon-fenix/library-omissions.tsv")) {
            support.remove(record);
            newEntries.add(record);
        }
        verifyPayload(classes, support, newEntries);
    }

    private static final String SINGLETON_MAP_RECORD = "META-INF/ceylon-fenix/" + SingletonMapRuntimeProduct.BINDINGS;
    private static final Map<String, Pin> SINGLETON_MAP_PINS = singletonMapPins();

    private static Map<String, Pin> singletonMapPins() {
        var pins = new HashMap<>(FIXED_UNARY_CALLABLE_PINS);
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(10423, "08e464da3bc9991fae931830527666114927a10cc25a82eff6eb9f9c3072812d"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(6457, "2ecfbc3c063b50aa5c1d17da6c7e948d2a45b557d195f79325faf5f771c44880"));
        pins.put(SINGLETON_MAP_RECORD, new Pin(237, "c7b8b403998ec56cb2dad74a8b441f473cb108866372ff9d7211f9ac30b1504f"));
        pins.put(classEntry(SINGLETON_CLASS),
                new Pin(3044, "bddeed3e5482d6a60431e544a2bb956fa570362e111994704e5259417f8ad938"));
        return Map.copyOf(pins);
    }

    static void verifySingletonMapPayload(Path classes) throws IOException {
        verifyPayload(classes, SINGLETON_MAP_PINS, Set.of());
    }

    private static final String ITERABLE_MAP_RECORD = "META-INF/ceylon-fenix/" + IterableMapRuntimeProduct.BINDINGS;
    private static final Map<String, Pin> ITERABLE_MAP_PINS = iterableMapPins();

    private static Map<String, Pin> iterableMapPins() {
        var pins = new HashMap<>(SINGLETON_MAP_PINS);
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(10845, "0d86e3f36effb1971698601b4226294a414dddd56a9db3ebda710d60d46ed995"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(6744, "2d6b020288d48d1e6e601bbfc64010c70b684497631beea186b3326fb03246b5"));
        pins.put(PROVENANCE, new Pin(8587, "1f318d388aebde2b1209aca84bbc1739a060381123c602a4167bbf90c7083f8e"));
        pins.put(ITERABLE_MAP_RECORD, new Pin(469, "aa9aea153d8bbd57e2f15ce14e0efc01894164f8b8549501b77f47eabc0c069d"));
        pins.put(classEntry(SINGLETON_CLASS),
                new Pin(3338, "59c523efaf548706caa9bbc471779e8d2ae73c008d247c08e3a9db886ebd0c5a"));
        pins.put(classEntry(ITERABLE), new Pin(859, "2e6afa57091fa7e0ad9eb69622714f02f8166c70bbc379fb2f1db107739a5871"));
        pins.put("ceylon/language/Mapped.class",
                new Pin(1867, "1f8c5e71a44b4670a05f187bfbe5b68a73151affb958f36f019a7e2bdd03802a"));
        pins.put("ceylon/language/Mapped$Cursor.class",
                new Pin(1374, "91330d0df17de87c69ae21ca3a85bde4e9609c926660b158adf66ba809d2c5e1"));
        return Map.copyOf(pins);
    }

    static void verifyIterableMapPayload(Path classes) throws IOException {
        verifyPayload(classes, ITERABLE_MAP_PINS, Set.of());
    }

    private static final Map<String, Pin> STRING_PINS = stringPins();

    private static Map<String, Pin> stringPins() {
        var pins = new HashMap<>(ITERABLE_MAP_PINS);
        pins.put("ceylon/language/Empty.class",
                new Pin(1450, "082446c4cd0282bdeba4534200b891684533fe7447698813a062f470395db6c9"));
        pins.put("ceylon/language/Singleton$Cursor.class",
                new Pin(981, "23039f419d7a7d1a1676845352e2b6cbdea998e2cbc39a60f5ba8b85d078c22f"));
        pins.put("ceylon/language/Singleton.class",
                new Pin(3408, "a2ec407b02f3c991b47bfc0b9baf5d4bfd2032623248b8644aa3ee55e5e01d64"));
        pins.put("ceylon/language/String$StringIterator.class",
                new Pin(2406, "d5a9b5435899b8c7bed529e58c70d980bee7ea93425b610a4e5c95b3c2a6be2f"));
        pins.put("ceylon/language/String.class",
                new Pin(5211, "db73b7331e9c49ba0808990e0054fad8fa2f67f8a9546749d178c2e21b503c29"));
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(11170, "0c00ee0b5bc796a04fdbb3ec5bdc67bd7335369fb24e5e6ca084ed4f69a3ff24"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(7384, "a764570c310fdecadd1679bdfaf85dc30086eaf2cb37fc03790075f356ef619e"));
        pins.put(PROVENANCE,
                new Pin(8805, "aadfa76f5ed8319ac8b822e1e13553a00565ded145956108b08fc288d39ce172"));
        pins.put(STRING_RECORD,
                new Pin(854, "14c9b417cdb978048d22dd549edf619d5716e8e84d1177a1d13526f4fb7636d3"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> SELECTED_STRING_PINS = selectedStringPins();
    private static final String SELECTED_ARRAY_RECORD = "META-INF/ceylon-fenix/" + SelectedArrayRuntimeProduct.BINDINGS;
    private static final Map<String, Pin> SELECTED_ARRAY_PINS = selectedArrayPins();
    private static final String SELECTED_SEQUENCE_RECORD = "META-INF/ceylon-fenix/" + SelectedSequenceRuntimeProduct.BINDINGS;
    private static final Map<String, Pin> SELECTED_SEQUENCE_PINS = selectedSequencePins();
    private static final String SELECTED_ITERABLE_SEQUENCE_RECORD =
            "META-INF/ceylon-fenix/" + SelectedSequenceRuntimeProduct.ITERABLE_SEQUENCE_BINDINGS;
    private static final Map<String, Pin> SELECTED_ITERABLE_SEQUENCE_PINS = selectedIterableSequencePins();

    private static final String SELECTED_ITERABLE_COLLECT_RECORD =
            "META-INF/ceylon-fenix/" + SelectedSequenceRuntimeProduct.ITERABLE_COLLECT_BINDINGS;
    private static final Map<String, Pin> SELECTED_ITERABLE_COLLECT_PINS = selectedIterableCollectPins();

    private static final String SELECTED_ARRAY_SEQUENCE_SLICES_RECORD =
            "META-INF/ceylon-fenix/" + SelectedSequenceRuntimeProduct.SLICE_BINDINGS;
    private static final Map<String, Pin> SELECTED_ARRAY_SEQUENCE_SLICES_PINS = selectedArraySequenceSlicesPins();

    private static final String SELECTED_SEQUENCE_SPANS_RECORD =
            "META-INF/ceylon-fenix/" + SelectedSpanRuntimeProduct.BINDINGS;
    private static final Map<String, Pin> SELECTED_SEQUENCE_SPANS_PINS = selectedSequenceSpansPins();

    private static final String SELECTED_OPERATING_SYSTEM_RECORD =
            "META-INF/ceylon-fenix/" + OperatingSystemRuntimeProduct.BINDINGS;
    private static final Map<String, Pin> SELECTED_OPERATING_SYSTEM_PINS = selectedOperatingSystemPins();

    private static final String SELECTED_PRIMITIVE_ARRAY_RECORD =
            "META-INF/ceylon-fenix/" + PrimitiveArrayRuntimeProduct.BINDINGS;
    private static final Map<String, Pin> SELECTED_PRIMITIVE_ARRAY_PINS = selectedPrimitiveArrayPins();

    private static final String SELECTED_SERIALIZATION_RECORD =
            "META-INF/ceylon-fenix/" + SerializationHelpersRuntimeProduct.BINDINGS;
    private static final Map<String, Pin> SELECTED_SERIALIZATION_PINS = selectedSerializationPins();

    private static final String SELECTED_CHECKED_EMISSION_RECORD =
            "META-INF/ceylon-fenix/" + CheckedEmissionRuntimeProduct.BINDINGS;
    private static final Map<String, Pin> SELECTED_CHECKED_EMISSION_PINS = selectedCheckedEmissionPins();

    private static final String SELECTED_NATIVE_HELPERS_RECORD =
            "META-INF/ceylon-fenix/" + NativeSourceInventory.RECORD;
    private static final Map<String, Pin> SELECTED_NATIVE_HELPERS_PINS = selectedNativeHelpersPins();

    private static final String SELECTED_GENERIC_INTERFACES_RECORD =
            "META-INF/ceylon-fenix/" + CheckedEmissionRuntimeProduct.GENERIC_BINDINGS;
    private static final Map<String, Pin> SELECTED_GENERIC_INTERFACES_PINS = selectedGenericInterfacesPins();

    private static final String SELECTED_NATIVE_METADATA_RECORD =
            "META-INF/ceylon-fenix/" + NativeSourceInventory.METADATA_BINDINGS;
    private static final Map<String, Pin> SELECTED_NATIVE_METADATA_PINS = selectedNativeMetadataPins();

    private static final String SELECTED_STREAM_BODIES_RECORD =
            "META-INF/ceylon-fenix/" + CheckedEmissionRuntimeProduct.STREAM_BINDINGS;
    private static final Map<String, Pin> SELECTED_STREAM_BODIES_PINS = selectedStreamBodiesPins();

    private static final String SELECTED_PRIMITIVE_VIEWS_RECORD =
            "META-INF/ceylon-fenix/" + PrimitiveArrayRuntimeProduct.VIEW_BINDINGS;
    private static final Map<String, Pin> SELECTED_PRIMITIVE_VIEWS_PINS = selectedPrimitiveViewsPins();

    private static Map<String, Pin> selectedPrimitiveViewsPins() {
        var pins = new HashMap<>(SELECTED_STREAM_BODIES_PINS);
        var prefix = PrimitiveArrayRuntimeProduct.JAVA_PATH;
        pins.put(ENTRY_INDEX,
                new Pin(27882, "94b7fa43d7b7d4eb3eebec2a137accfc17d2e1769e39d57e55580dd963a86dee"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(13000, "3f89b524da0ac3545a5faee4f799aedc117bc14570948f76b5db7ee40fa6790a"));
        pins.put("META-INF/ceylon-fenix/primitive-array-bindings.tsv",
                new Pin(14651, "7cb68f3420cdc0aa77330cc760eaffb4c43109b6f347f6d9b7fb1c2f13c4ce60"));
        pins.put(SELECTED_PRIMITIVE_VIEWS_RECORD,
                new Pin(7000, "be8b54285a2b70b63a22199bd3b71f4302535101e3acb39d0c8b34d46fc0a2c6"));
        pins.put("ceylon/language/Array$ArrayIterator.class",
                new Pin(1676, "715f0fd43ca0555a3743006616c263f335db86aa63a963e91f10ade41c2761d9"));
        pins.put("ceylon/language/Array$ArrayType.class",
                new Pin(1478, "bf6c5b2211b0ea66e1f047ae38aa5f3f17efefc0a0f401fb94f6562856340616"));
        pins.put("ceylon/language/Array.class",
                new Pin(16829, "734363fcc7fa4906baab6baeed43f7c232325e591f2137f657bcc3407a9c13e9"));
        pins.put(prefix + "BooleanArray.class",
                new Pin(4254, "a4e74d989c9eb3469e13ab6ba302524ef17a74be1495d4435f31d393b7fec882"));
        pins.put(prefix + "ByteArray.class",
                new Pin(4233, "9d0125ddf70a6f68ead680bb3b5e4ed24fe3d476ac0f82d21ae5397b63449722"));
        pins.put(prefix + "CharArray.class",
                new Pin(4253, "d2d08220f70fec9c860b9a9bf777449a47a02619b732d310ed23f03d6f99d8d9"));
        pins.put(prefix + "DoubleArray.class",
                new Pin(4246, "2b5304b3f381f939649d908d3a0eb042d0cefd8db3f1396b1f3137878694694b"));
        pins.put(prefix + "FloatArray.class",
                new Pin(4240, "13b2877a5ded5ae482a2ccba1650fca46c46bb1dae1bfef7e02b441a76cd9512"));
        pins.put(prefix + "IntArray.class",
                new Pin(4223, "f28ece78116b2a5fffe6507fc4b15ea4426b7408a31db46a391d7085d225963a"));
        pins.put(prefix + "LongArray.class",
                new Pin(4236, "905e22e29f0cc1e33228b0dfefc5bc054405f733a56c38fbe85e6ddf868298cb"));
        pins.put(prefix + "ShortArray.class",
                new Pin(4242, "27ed66c8a711150d3d95b2485157640ecfa2978647aedbb361d10a1eb47b67f3"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedStreamBodiesPins() {
        var pins = new HashMap<>(SELECTED_NATIVE_METADATA_PINS);
        pins.put(ENTRY_INDEX, new Pin(27648, "b10c800e115c890cee519b67a09b5dc86203287bcf1b4f96d78fd5d9b3a77dd5"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(12996, "8a54c6de73f6e2f972ab950947fb55764483b69b0aeca01b6b079f4ae2b53699"));
        pins.put("META-INF/ceylon-fenix/library-sources.tsv",
                new Pin(21616, "01e1aeacb55a349f928cfa79383bcaeb1686ae703ce7ea37360f572c330f3119"));
        pins.put(SELECTED_STREAM_BODIES_RECORD,
                new Pin(9755, "dfe0237c6247d11a631f8b85d6e17aa28425c7b32748b36f8e5a38114fcab161"));
        pins.put("ceylon/language/any_.class", new Pin(1022, "9557ef84dd4ff894beb224dc245608fd0d3ebcdcaa60a22a807bca585d87b5ae"));
        pins.put("ceylon/language/count_.class", new Pin(1112, "26c83cd45460f073233bd96c3e2c86c7d3a6ef2be25b7d3ed446dda245439565"));
        pins.put("ceylon/language/every_.class", new Pin(1042, "1d0289941be0b1e122556f8c806833f33fe06845646aa8ae488cb24008428c3d"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedNativeMetadataPins() {
        var pins = new HashMap<>(SELECTED_GENERIC_INTERFACES_PINS);
        var prefix = NativeSourceInventory.METADATA_PACKAGE_PATH;
        pins.put(ENTRY_INDEX,
                new Pin(27228, "5645dd279218a166484ee0cf88d7c730733d0f0624d6b1bc8b82603ddf4bebbd"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(12819, "ade9abcbe07faa95f8425920856e2974cbecb06eefd121537b96a105ca9742ac"));
        pins.put("META-INF/ceylon-fenix/library-sources.tsv",
                new Pin(21297, "8708ca4acf2dd8e5634374fa5d8d578bd7afd570c4df493e398598a17887a0a7"));
        pins.put(SELECTED_NATIVE_METADATA_RECORD,
                new Pin(19095, "83ee57d3b56d437d1272d628341bbfc08d4a4d22989ccf1e370e1f47bef20a0f"));
        pins.put(SELECTED_NATIVE_HELPERS_RECORD,
                new Pin(37347, "ee846b20fa004c182441c977db7f1be14932f2233a4c8bdd1c17fc516dc6606b"));
        pins.put(prefix + "Alias.class",
                new Pin(488, "c77683bbb1e31fd283deb6ffde316ed8e07b9332955697df7c072d0df9c5d7a7"));
        pins.put(prefix + "Annotation.class",
                new Pin(565, "7c6451b2ed9ddad878c3800f7d158b4758747ebdfef202d3004485822cadeacb"));
        pins.put(prefix + "AnnotationInstantiation.class",
                new Pin(592, "a2677241bf060523db4a45ec83c98f49be0fe0de33aa209870d4b502f466f4ca"));
        pins.put(prefix + "AnnotationInstantiationTree.class",
                new Pin(540, "cd06b6a50381d99f52dbe360360e29423dc36f487c2ad926a188e503048cb644"));
        pins.put(prefix + "Annotations.class",
                new Pin(466, "20e6c647b2789dd66304020a668e6fbfdf05556479e251cc82b315698f0882ef"));
        pins.put(prefix + "Attribute.class",
                new Pin(533, "9bda2fc329c5b0b038376acacfebd8ea0aefb6a9296ede6c9c92b31ea9ea2468"));
        pins.put(prefix + "BooleanExprs.class",
                new Pin(499, "d2a1f034b672355d0b9de3881ca3a5b2b5df22f1a054affe92d87b786e3bd6ea"));
        pins.put(prefix + "BooleanValue.class",
                new Pin(502, "f4195dc61fb6f843fafa21df76dc63281ca814b1700e2070c2366d1260490896"));
        pins.put(prefix + "CharacterExprs.class",
                new Pin(505, "81d1c56b1206a85b4fc77b4eb799868db0d6b9c0a9c93ad792000653343f9d89"));
        pins.put(prefix + "CharacterValue.class",
                new Pin(506, "ab5aadf5d8bcc05d828c6e635e8290b754086d50c756c361aad0ca5826288633"));
        pins.put(prefix + "CompileTimeError.class",
                new Pin(425, "df665af93152ceb01d9e22763aa0673de9a99c643931101aaa02c894757c3249"));
        pins.put(prefix + "ConstructorName.class",
                new Pin(515, "57a653b9b4b24adafcfbf39c229c6c6e644260d4ac231df69284b0079a9bd623"));
        pins.put(prefix + "Container.class",
                new Pin(463, "d982d71919a811b3f2aa5ca898951a4558815e39986e76f0cba73babfd461a12"));
        pins.put(prefix + "DeclarationExprs.class",
                new Pin(511, "9961a70d36cee6d932932fec7c0b2385e4102f931bd30020ffcea01b9ecfa6fa"));
        pins.put(prefix + "DeclarationReference.class",
                new Pin(433, "c5b14a6e94f00a5b32e358d978f2248c9a61784ea5704ebc265aa13f2b8bb83c"));
        pins.put(prefix + "DeclarationValue.class",
                new Pin(529, "d6baa35c41a4d58ede1158e4b2cbceedb385ee751829b8196d85d51fc413265d"));
        pins.put(prefix + "Dynamic.class",
                new Pin(407, "56d6b6c785e41a1b1b34560d3b2ed6107b4642eb31b91a9f365ee2bddb3090ba"));
        pins.put(prefix + "Enumerated.class",
                new Pin(434, "6dcc4b19ad161d1e79851c6f4e0d8458997b5c4552530dc4a7fb65fc75fa582e"));
        pins.put(prefix + "EnumerationReference.class",
                new Pin(433, "8c972c84d2d43f0b1b25d13f9d938ab83f237b1c8d978646f2f89f7c44fe2650"));
        pins.put(prefix + "Final.class",
                new Pin(405, "ccf1d7026ca616cee84fce8514b34f379b8e077706360bac600b8cfecd853f26"));
        pins.put(prefix + "FloatExprs.class",
                new Pin(493, "41a389c31a02dff0163cd2ff35d972179e7f200cecefdc1a7abc67b1c35ffc31"));
        pins.put(prefix + "FloatValue.class",
                new Pin(498, "bcf133d9f43987dec154182f5826254f517369267d76bcd6f6d0a7394794f0b4"));
        pins.put(prefix + "FunctionalParameter.class",
                new Pin(513, "61aeb7c32c5b0050c26cf813c82e072e2deec902c19f8fcd4839f3fcb5a6caf5"));
        pins.put(prefix + "Import.class",
                new Pin(564, "08020bbe24751d237c9a4ad2d7a84f26cc08b82b6826e2b6e30c00f29519c8db"));
        pins.put(prefix + "IntegerExprs.class",
                new Pin(499, "6e3725098848441d832b70f7be7935f758807fed5f0e1d0d81a88d46331dbd3f"));
        pins.put(prefix + "IntegerValue.class",
                new Pin(502, "14113519572a6015e0117254242045b3ab35d1f8969b00cfe64680d759dd26c6"));
        pins.put(prefix + "Jpa.class",
                new Pin(406, "d44cc85786fd55984fe2434d02f2255283510f712e5d8741a7fda0d91f400262"));
        pins.put(prefix + "LocalContainer.class",
                new Pin(544, "4b12c9f6fb49807bc8e34e228687c63250288a4ab83a97ce162a116ecd7169d4"));
        pins.put(prefix + "LocalDeclaration.class",
                new Pin(455, "41221b09bbc8818dc3b62684373a708d13903f43424340ab2b00bc0555688b87"));
        pins.put(prefix + "LocalDeclarations.class",
                new Pin(398, "70b774490ad5ef3e59ee121b39fbeecb631d8394f22bb7b4eb9931c7dc22919e"));
        pins.put(prefix + "Member.class",
                new Pin(490, "a0f6cec80f115ff67f240a055da529d0a6329653fb744ebf3e97841b7e82a26b"));
        pins.put(prefix + "Members.class",
                new Pin(410, "fae266c8e639ae93cfdd9c63b2b54df12467bd5151f0aa646baeb2adb50b6690"));
        pins.put(prefix + "Module.class",
                new Pin(780, "746aadd50d88d3e7cfb82f14cfaadbd3d2aae064940f84da94c3c40adab1d034"));
        pins.put(prefix + "NamedArgument.class",
                new Pin(242, "5a9d242c01348b7dc74534ac39d7ca43e5bc92fdcf0a222d2c2889d2fac1a442"));
        pins.put(prefix + "NeedsVoidBridge.class",
                new Pin(424, "6f64c48b6664a830b4712fb7a08aee7a402ec9f294ea096e60761dc2b2d489a4"));
        pins.put(prefix + "NoInitCheck.class",
                new Pin(437, "23a3b99211d833a7e0dedda222500218a8bc02b67704ec822426659ef0b74b50"));
        pins.put(prefix + "ObjectExprs.class",
                new Pin(496, "77a8d18296f01ea8cb7b696c1c840e5df9ed411e6481f80526000798fe302125"));
        pins.put(prefix + "ObjectValue.class",
                new Pin(562, "94fe45ae0e140738141603d21191386e6a5399623e746a92a705ec15c26603d0"));
        pins.put(prefix + "Package.class",
                new Pin(587, "55d89f05c5c54a13a02a046d71efc2926a50fc94a1ca7920bb761b9164a076ea"));
        pins.put(prefix + "ParameterValue.class",
                new Pin(453, "deeab880844679ed010ba5859694275db190f5858181f813b272ee09da966b42"));
        pins.put(prefix + "Sequenced.class",
                new Pin(416, "7dcdb8163d7e95be49df61dfd06b4c4ead24bf76638c4f042f29cd61539f1f32"));
        pins.put(prefix + "Setter.class",
                new Pin(527, "121436d57c719347ea1d0aa001812c6779613ae7d0647a1c4ed7018f4ec735f2"));
        pins.put(prefix + "StringExprs.class",
                new Pin(496, "b835c58758d31047836dd2e9e37f7453da6136e860e7a7edbbaf62c74ae47af1"));
        pins.put(prefix + "StringValue.class",
                new Pin(517, "faa9ae7b1e618f474232f0fc28fd1205f95fa769601b61c8c40c72db9a5a232c"));
        pins.put(prefix + "TupleElementType.class",
                new Pin(1463, "d7753c62f77e525a82de503eaca92b135d170e3e9d2926e72b28f006869e825c"));
        pins.put(prefix + "TupleElementValue.class",
                new Pin(835, "8d0d5d925a4ecd302aeff31f75a742eb49a3918dfe1bc2947f349fc1a581e44f"));
        pins.put(prefix + "TupleExprs.class",
                new Pin(493, "0eec459c4ed2d8746c4d8c08a1af232aadfc6130a120e7efae149b3f47fa2f4f"));
        pins.put(prefix + "TupleValue.class",
                new Pin(558, "84afb78adaa7dfc92c37bda4665add0458b5d95787dd55e3a9b9beeb43792aa3"));
        pins.put(prefix + "TypeAlias.class",
                new Pin(442, "f3369eabe43114325d0596e5817bd24fabe19e03603e63ce6bd84484652bb737"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedGenericInterfacesPins() {
        var pins = new HashMap<>(SELECTED_NATIVE_HELPERS_PINS);
        pins.put(ENTRY_INDEX,
                new Pin(20733, "9eef6410f6752d89325227bb8d7d0362dda053bc20dca4d914731f3833893cb7"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(12795, "ba0de8213c441b3ade1cc074a25e395d186c33ba6db67ca6223003f62c63df4f"));
        pins.put("META-INF/ceylon-fenix/library-sources.tsv",
                new Pin(14680, "bfaa2c95af4a0f4dc6937e54e07613241a5003df40b5a16783092873c57a871b"));
        pins.put(SELECTED_GENERIC_INTERFACES_RECORD,
                new Pin(6237, "9e0f1903760cdeb699c13ea6e502dc13c6c6f1ee2af244109ab3c4f88334961b"));
        pins.put("ceylon/language/Array.class",
                new Pin(10428, "0872cf52d83d07a391d96e18bdaff57d71ee9762eb1160f9a16967c7b06ff098"));
        pins.put("ceylon/language/CorrespondenceMutator.class",
                new Pin(676, "ec6a70d8f9a496beab5ae509360e9c18bb3a19a077d10a9d38a289441d4eb5a0"));
        pins.put("ceylon/language/IndexedCorrespondenceMutator.class",
                new Pin(1111, "e048851d33f0acfdd5ca85a455583b3835f62af04d902674e2df03a63d004f42"));
        pins.put("ceylon/language/KeyedCorrespondenceMutator.class",
                new Pin(1175, "799ca2096b7135e1c8fb35b2e918909801b94c9cb19a94ae8ddf1339781140c4"));
        pins.put("ceylon/language/meta/model/Gettable.class",
                new Pin(1077, "f4d73260105f11326d71f16bfaa711c290a00ac19a8222bd961bbcdbed0e7967"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedNativeHelpersPins() {
        var pins = new HashMap<>(SELECTED_CHECKED_EMISSION_PINS);
        pins.put(ENTRY_INDEX,
                new Pin(20137, "df933bf17d7ce2109c425eadd95e533254a5d33e1cf53086021b0af7c93a2f17"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(12369, "3ebeba14a101514b45140376c683f4a2ff45026b76d15983fa5a6b45629f4257"));
        pins.put("META-INF/ceylon-fenix/library-sources.tsv",
                new Pin(14443, "97ee250a43ce4667e868cc9edfc6f2509c5346894ec6768a42b837a82fbc7250"));
        pins.put("META-INF/ceylon-fenix/native-helper-bindings.tsv",
                new Pin(4213, "d2c12dc6e3517f7e5e19e3152f7f7d2052b3897ad58ab2e2d4d194c7e3db23e2"));
        pins.put(SELECTED_NATIVE_HELPERS_RECORD,
                new Pin(37151, "c616e18addcdbfce375cd35a7ae0c62506a107659b94cd1bb7f47bbf613bca72"));
        pins.put("org/eclipse/ceylon/compiler/java/language/Getter.class",
                new Pin(252, "221ed2235f6342751fca3c996f691776cdb2404b7d04f1bb189d6e60d113a246"));
        pins.put("org/eclipse/ceylon/compiler/java/language/GetterBoolean.class",
                new Pin(170, "adfad1678e81a7573c577f0b83905ede831395a90a775c1813c92c0e8a35ebd8"));
        pins.put("org/eclipse/ceylon/compiler/java/language/GetterByte.class",
                new Pin(164, "e60c45ee818db0cb9dda0f552b8dc673547a9d7a118ec71f4980fdcc9248e712"));
        pins.put("org/eclipse/ceylon/compiler/java/language/GetterChar.class",
                new Pin(164, "aca95ce04cd66098a31a5eae8296a73dce612dd191b7e9a71500ceb743fcc9d3"));
        pins.put("org/eclipse/ceylon/compiler/java/language/GetterDouble.class",
                new Pin(168, "d5f22858ea684bc0ef9f335c6b39872f91e7be4cdc14bb04a7fe6331815d1fcd"));
        pins.put("org/eclipse/ceylon/compiler/java/language/GetterFloat.class",
                new Pin(166, "4f89bddf066bee185fa58d0cf12363131fceecc41cb950750f12b177c2957586"));
        pins.put("org/eclipse/ceylon/compiler/java/language/GetterInt.class",
                new Pin(162, "593228f917ffa9e110d977f6b67d2802b8bb8752da52bce2c88640f093bca92b"));
        pins.put("org/eclipse/ceylon/compiler/java/language/GetterLong.class",
                new Pin(164, "36fd4fe20fb109c472e7ff609a278b3d4bffabcea1d4e9da379bf752f7486223"));
        pins.put("org/eclipse/ceylon/compiler/java/language/VariableBox.class",
                new Pin(599, "b231ed7cdb4168a9a77a6714ccbf2db8c6bb63b157359cff4959b494a6ba4232"));
        pins.put("org/eclipse/ceylon/compiler/java/language/VariableBoxBoolean.class",
                new Pin(448, "6fb43c5b4a0082432096f7fe357f9e65d016c92fec626addb24e6264bf0b7367"));
        pins.put("org/eclipse/ceylon/compiler/java/language/VariableBoxByte.class",
                new Pin(442, "b4edd3de4b65e2abc360a7ef6bcf7055f3876ea19bb3973ac79fc5f5ea3b6656"));
        pins.put("org/eclipse/ceylon/compiler/java/language/VariableBoxDouble.class",
                new Pin(446, "433345cfe16aa5f0f76c0792eb7c50db9c1f81ab2a66176259bed3e11f067977"));
        pins.put("org/eclipse/ceylon/compiler/java/language/VariableBoxInt.class",
                new Pin(440, "1357ece7c459a7c52995f5ac6f7981e87b6a664f315d11ac7068d6e422a24993"));
        pins.put("org/eclipse/ceylon/compiler/java/language/VariableBoxLong.class",
                new Pin(438, "e69e214bf04fd0c6c91fbd3a8be104b8f9ffe1c25a79eac0dc33d1a89dab9597"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedCheckedEmissionPins() {
        var pins = new HashMap<>(SELECTED_SERIALIZATION_PINS);
        pins.put(SELECTED_CHECKED_EMISSION_RECORD,
                new Pin(5994, "c19a481a9e4cd1db687423bd8766220e2cf1af241898d221484b3d204cf77c4e"));
        pins.put(ENTRY_INDEX,
                new Pin(18074, "a41f910440132a61ef267c5dfaaf5eea092f91d825f5cd657d33707e98a89f8b"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(11920, "b866bdc32990ad232aef6fd541cdb9950c008b5fe41a44a3d5f9d3bc6ffaa1c5"));
        pins.put("META-INF/ceylon-fenix/library-sources.tsv",
                new Pin(12299, "1a718b6fe65b328eba9aacb07ddad9963d94043a5045d21114cc037a9ca4bc6b"));
        pins.put("META-INF/ceylon-fenix/primitive-array-bindings.tsv",
                new Pin(14331, "7d52d6f874bdb184d4672531e1a1975ca52354e5183d11b25d1f9d18968483b1"));
        pins.put("ceylon/language/impl/rethrow_.class",
                new Pin(493, "6127c5ec81b67a767f8757de8a8a3ec239f4314a093b9ce9a178a79d8fa3586d"));
        pins.put("ceylon/language/meta/declaration/Variance.class",
                new Pin(871, "bd4a99bd933ede9ec40418421909e626b78f306eecbec69c9a2045b969faec34"));
        pins.put("ceylon/language/meta/declaration/contravariant_$$holder.class",
                new Pin(500, "ba6fc35a23865e30c3481076bae9c9ff365db07fec013c49d7c36b1f5203a5d8"));
        pins.put("ceylon/language/meta/declaration/contravariant_.class",
                new Pin(743, "fd142b13433d5e77ab15c68249ea404fe9371d0fcbd481ef0c0edd8ece96a355"));
        pins.put("ceylon/language/meta/declaration/covariant_$$holder.class",
                new Pin(484, "4a130fb3e79b7bad0b7cf32a50aac3265040077112d6633dcd6ef8980cc704fa"));
        pins.put("ceylon/language/meta/declaration/covariant_.class",
                new Pin(719, "e743dbfead31cd2c9809c9cb78c772d0fb6a514fbff16e763b516ad409006248"));
        pins.put("ceylon/language/meta/declaration/invariant_$$holder.class",
                new Pin(484, "69c58dc4e11d4fbec9c041dbdd4840d32899069abb91d3c443016683f60f0fd7"));
        pins.put("ceylon/language/meta/declaration/invariant_.class",
                new Pin(719, "d1e33a742ff4cce700c393209ba8cec96bda76e9ed0849e96ea91ddca306370c"));
        pins.put("org/eclipse/ceylon/compiler/java/Util.class",
                new Pin(1297, "06f60af23e384f68f621c4de5d37ef811778faefbdbd85619cb01ca56df54fde"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedSerializationPins() {
        var pins = new HashMap<>(SELECTED_PRIMITIVE_ARRAY_PINS);
        pins.put(ENTRY_INDEX,
                new Pin(16984, "47400ca7ca46570a9823d51f7917c2ce14a7707c80cf6c66ce6ee62c8a713ba7"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(11600, "a94fa71e6c0afcbe3016ff364543cc394ab1fc0b7381bc2b26f3e4876f25674e"));
        pins.put("META-INF/ceylon-fenix/library-sources.tsv",
                new Pin(11899, "1b2eabd66fda410aeafcebcf5ecb872332333f950b213d4f5398379128d1205a"));
        pins.put(SELECTED_SERIALIZATION_RECORD,
                new Pin(9439, "cc95fc9a4d798c086d5a740bd67b6332be73e99fafb1ac3f7bfe3754f2b5a1f7"));
        pins.put("ceylon/language/impl/BaseIterable.class",
                new Pin(1351, "0c7f30ba42e2ee019f6688098025d372e104cd026a12cc19405802b7d491b910"));
        pins.put("ceylon/language/serialization/NativeDeque.class",
                new Pin(882, "c2ccc4eadfbb946debdcb7bd1a1fcb552726b0ce28377d44e2422bfcf9610694"));
        pins.put("ceylon/language/serialization/NativeMap$Items.class",
                new Pin(1742, "b6100421eec614a52448e4a172e21a036995ced96962691e4cc1d1cd6815871c"));
        pins.put("ceylon/language/serialization/NativeMap$ItemsCursor.class",
                new Pin(1101, "67273084265cd17b511bcaa42b37142d163250ca2a289f98326555039eb4b7b9"));
        pins.put("ceylon/language/serialization/NativeMap$Keys.class",
                new Pin(1716, "6fc84d672e76db642a61c6d35016b7fd4c5802030d30102dc0f840fc446d0aad"));
        pins.put("ceylon/language/serialization/NativeMap$KeysCursor.class",
                new Pin(1099, "93ed96401d32968090094cc708d0bb701185d17c235d3bf4c1e2217403e3a2ee"));
        pins.put("ceylon/language/serialization/NativeMap.class",
                new Pin(2795, "19dda8d62116f3730361f156bd67dd3d0d89b0d7f89641f286192ea69ab6d7bb"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedPrimitiveArrayPins() {
        var pins = new HashMap<>(SELECTED_OPERATING_SYSTEM_PINS);
        pins.put(ENTRY_INDEX,
                new Pin(16017, "fd3d20ae077e63ed0ecf45c286c46e6796eefbdb40120a86db30fe35b2c73c46"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(11260, "4abc276c5539a9065644d2d19dbfdd404e17bded3b4bc2eb3c7cb1bd9e1598d2"));
        pins.put("META-INF/ceylon-fenix/library-sources.tsv",
                new Pin(11647, "faae0ca19df94205bfc63a62ca57bfa0a0572b64f87a9905064a6473decb4dc3"));
        pins.put(SELECTED_PRIMITIVE_ARRAY_RECORD,
                new Pin(14331, "4ccfa121d46dd8f593a78d062190db8b644003921b4d88009a7fecddda3c4323"));
        pins.put("org/eclipse/ceylon/compiler/java/Util.class",
                new Pin(1168, "9c93f643943f729b857f749bcffd819b70a5404920ffe70d956f21c0518c7c6e"));
        pins.put("org/eclipse/ceylon/compiler/java/language/BooleanArray.class",
                new Pin(3861, "9571c86427da3a4b3c6b4870d6e37d47605af302afd475b82d4ceff5a31c6261"));
        pins.put("org/eclipse/ceylon/compiler/java/language/ByteArray.class",
                new Pin(3849, "75cba33c8c72d632ab10867a523967c88e892f812eb4c7aff8e4a47c253e09ae"));
        pins.put("org/eclipse/ceylon/compiler/java/language/CharArray.class",
                new Pin(3854, "bf984207b73fc4b011ecdeaf33e6ec0f7e5541061f4cb836e9447f81c7663353"));
        pins.put("org/eclipse/ceylon/compiler/java/language/DoubleArray.class",
                new Pin(3856, "7adfcf5160795348cd275034bcf71ec069af51b091be0745acf35a9ebc242bff"));
        pins.put("org/eclipse/ceylon/compiler/java/language/FloatArray.class",
                new Pin(3853, "031239f1e25f20c6c278e613e62aeb518ca39573019b47e2ea19de7a67cf6d6a"));
        pins.put("org/eclipse/ceylon/compiler/java/language/IntArray.class",
                new Pin(3830, "3948b1d53c4e8fa6f8a8a83a370b6b4a0b253eceb913bbe74d81209035844f62"));
        pins.put("org/eclipse/ceylon/compiler/java/language/LongArray.class",
                new Pin(3852, "ea778d285f63b19418b50d307a5ca206cc552d680ec63fec6c4a9b5ffff34b8b"));
        pins.put("org/eclipse/ceylon/compiler/java/language/ShortArray.class",
                new Pin(3855, "23d6c9cbb920f36926c84ac99146cf6ac5886564fb70be1d5ed3902c81bbd112"));
        pins.put("org/eclipse/ceylon/compiler/java/metadata/Defaulted.class",
                new Pin(416, "c0774d699a69fef92573e67476f1b2e42a6c0bd45ea10ad63f97adca28398ff4"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedOperatingSystemPins() {
        var pins = new HashMap<>(SELECTED_SEQUENCE_SPANS_PINS);
        pins.put(classEntry("ceylon.language.operatingSystem_$$holder"),
                new Pin(457, "f273996fa1d5f143fbe7f8cd9e3812940464facbbd0cfa78220ea15315e3796d"));
        pins.put(classEntry("ceylon.language.operatingSystem_"),
                new Pin(2502, "8168c8f5318333fbbbda477bce2e0678e992fee35a09a03d586685f0ba2dfa40"));
        pins.put(classEntry("ceylon.language.process_"),
                new Pin(489, "0f5aa4fd7db388ce7fc86771328cfd531c1ebcb8e857ddf18e8b0f74d5623028"));
        pins.put(classEntry("ceylon.language.String"),
                new Pin(6870, "6a8dd4a2383fe259869db4d77b9b8ca29c9b13c0a9bccbb5f6b213de58ff236c"));
        pins.put(ENTRY_INDEX,
                new Pin(14737, "de1ee32e56a80cf71b36cf1ab324e0ca40c530ee5fb4c6fc7b2b539b9fbc3d6d"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(10572, "766c311b0fb9513c34186487061ff5884efd55f702438848fe8a579ac7a797ca"));
        pins.put("META-INF/ceylon-fenix/library-sources.tsv",
                new Pin(9917, "193bd603035d9f42929939e5d56a93b1cd2ec1d6275d09b0df67c8a84d0700f1"));
        pins.put(SELECTED_OPERATING_SYSTEM_RECORD,
                new Pin(2169, "706c4d924de8bd86c5a323d51e90cb0f073aa879d3cb858a6c7611152d8d976c"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedSequenceSpansPins() {
        var pins = new HashMap<>(SELECTED_ARRAY_SEQUENCE_SLICES_PINS);
        pins.put(classEntry("ceylon.language.Array"),
                new Pin(10319, "fc25e29f6141a0d28b5091a2946da6f44377dea2f2c6a31a0f8957a3196bea4c"));
        pins.put(classEntry("ceylon.language.ArraySequence"),
                new Pin(4117, "b2d7b09e95973407bf8c2b67be230d2a1ad9c9a5788953c0d52000e2032f03ae"));
        pins.put(classEntry("ceylon.language.Sequence$Reverse$Cursor"),
                new Pin(979, "c7d719d3ab7dc5069ab6a1c678cfb7fb27efb209db1c192da12f73875d9c2015"));
        pins.put(classEntry("ceylon.language.Sequence$Reverse"),
                new Pin(2358, "199726d3edb6f2c508bcf24629e4c93a25817c72ea12eec02f8a6c749edc889b"));
        pins.put(classEntry("ceylon.language.Sequence$Subsequence"),
                new Pin(4068, "dfcb770a5fa355739a911dad1a8600506bb712fae0b2c38df58d5b8576f14db3"));
        pins.put(classEntry("ceylon.language.Sequence"),
                new Pin(4551, "3bdc1bdabc42dfd4c83e4cbb6c35f5bdac2fc00fce8c8f0839b0c24826637087"));
        pins.put(ENTRY_INDEX,
                new Pin(14290, "d31aa9922f742a1610a646ed832078674f3c13bf5b19101f7292a345a540667e"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(10233, "e8a6b8bbbcea53c6cdd6dd4c4873a26ffccf1eb1d04cb66a383fc449d8893aff"));
        pins.put(SELECTED_SEQUENCE_SPANS_RECORD,
                new Pin(4589, "9e2ba800ddf5a55c25656407e5002daa3c0eec7eaca24e297248f45c335e5511"));
        pins.put(classEntry("org.eclipse.ceylon.fenix.runtime.SequenceSpans"),
                new Pin(1112, "fcc3b598551b01ace3aa01f133141d2f9908453242f80fb52159dc581b4fe034"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedArraySequenceSlicesPins() {
        var pins = new HashMap<>(SELECTED_ITERABLE_COLLECT_PINS);
        pins.put(classEntry("ceylon.language.Array$ArrayIterator"),
                new Pin(1676, "2f7b6751cccbf529134aa710cdf099267250564e8cd60b52f5d36d20b9f4cd7f"));
        pins.put(classEntry("ceylon.language.Array"),
                new Pin(10228, "e9d081b22d616e940272f8aeb95e61acf04e02af3a297f32351503e81e53841c"));
        pins.put(classEntry("ceylon.language.ArraySequence"),
                new Pin(3611, "fd25862035326fea860e7f3f1637491e5dc438fc1f99a94b1589521655137380"));
        pins.put(SELECTED_ARRAY_SEQUENCE_SLICES_RECORD,
                new Pin(1627, "e3b7e2ea0dd110f0cda77a92f66f791e927751c262938e25121990fa630c62d6"));
        pins.put(ENTRY_INDEX,
                new Pin(13819, "5edb9add9060f4a3dd6e0d27a39d32538a0b25dc13218f003b1cb8814c0ee69a"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(10093, "344b0083aec7ca61819115f0c51e311b9af98c364b4da54aa074c7831738d8cd"));
        pins.put(classEntry("org.eclipse.ceylon.fenix.runtime.ArraySequenceSlices"),
                new Pin(386, "99b14da8704f457e69cac773a0b29373a46c1358aea0594a29d769046dd7e477"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedIterableCollectPins() {
        var pins = new HashMap<>(SELECTED_ITERABLE_SEQUENCE_PINS);
        pins.put(classEntry("ceylon.language.Iterable"),
                new Pin(2543, "838f5c139a0b13534ef539aab65158ccd4860f550f9e6d54083a640fa2a27c3f"));
        pins.put(classEntry("ceylon.language.Mapped$Cursor"),
                new Pin(1374, "2c79e12dc4c64cd1ccfc1d17238d4e55d3eefd289b34b3ebd0962461407c8fab"));
        pins.put(classEntry("ceylon.language.Mapped"),
                new Pin(1867, "06d2f7e59f2322d2ed957b9709832e7db12c1c37242f4b44afc96c06a87cd41f"));
        pins.put(classEntry("ceylon.language.Skipped"),
                new Pin(906, "a2d7158002b2d398bf339ec22515be77f2a59f05539a6f6d771609180e95a4ed"));
        pins.put(classEntry("ceylon.language.Taken$Cursor"),
                new Pin(901, "3b07cec2a2d9dc8dbd9c088778493554c168edfa469f18f5f19df61345745e05"));
        pins.put(classEntry("ceylon.language.Taken"),
                new Pin(878, "06dbb2f49cfb9ac8d63b2d281546667528efedbd66872835332ee3db23d471ec"));
        pins.put(SELECTED_ITERABLE_COLLECT_RECORD,
                new Pin(545, "c4bab2ed73beac6623520896823061f135509d086d08bb1d65e8b282e1377491"));
        pins.put(ENTRY_INDEX,
                new Pin(13563, "a7d1c2b8daf10a4c275bbe28fd0ce02c1b892539076dfb40e65f5514ba28778a"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(9689, "814a79f9b83e450a4a2c8e0061557c8bad5825ba1c5691e0824b8fdc7830c32c"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedIterableSequencePins() {
        var pins = new HashMap<>(SELECTED_SEQUENCE_PINS);
        pins.put(SELECTED_ITERABLE_SEQUENCE_RECORD,
                new Pin(597, "531b9a2cfd6472c065367fc30607f72db4ae4a7973060252a82833cacc3403af"));
        pins.put(ENTRY_INDEX,
                new Pin(13442, "1fd4376e18789e10df1e5377718f7d37e8ff4817404b8f288ff27d28e5b188b8"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(9393, "cae0bb977510f01bad79fca3ae9c62dc030d10f1879ecf9c56a934196313469d"));
        pins.put(classEntry("ceylon.language.Iterable"),
                new Pin(2039, "3f4ad607bbf054136aa1641ace8bb114a10c38421e8f6610ee702026f132f115"));
        pins.put(classEntry("ceylon.language.Mapped$Cursor"),
                new Pin(1374, "b58b0eba12060ac1ba352ef766ceae5f95eae5e70949c23deb60f89e9bae8fe6"));
        pins.put(classEntry("ceylon.language.Mapped"),
                new Pin(1867, "992d481edb22cdbc1600be245475cea5411e8a86680fedc1a7343672ea043026"));
        pins.put(classEntry("ceylon.language.Skipped"),
                new Pin(906, "ecfde0ba7c3173415293d2553b3e1c5f92087b5c1fc85a3025c14e6143b7cc93"));
        pins.put(classEntry("ceylon.language.Taken$Cursor"),
                new Pin(901, "ada411086fc8b567f5f7f976eac1f9ce572f66324afe7d626fd582a8e3e0efb1"));
        pins.put(classEntry("ceylon.language.Taken"),
                new Pin(878, "dceb4c99488244a0e1f655d8113a225d32ef7417c7b16addf9f9ce8da5f175f7"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedSequencePins() {
        var pins = new HashMap<>(SELECTED_ARRAY_PINS);
        pins.put(SELECTED_SEQUENCE_RECORD,
                new Pin(4413, "b6b8b91518d8335ed032be37f0fe578043f1aa1396ddcdc6e9e9f27c70382840"));
        pins.put(ENTRY_INDEX,
                new Pin(13320, "5adaa3437655946407708f0259da44b0946c97b813b0cfd40a72eabbd5ae450c"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(9106, "62360f9b1e155bab4ea6f32f8eb673a03aeff505076017821e09879d1d59647d"));
        pins.put(PROVENANCE,
                new Pin(9691, "e119168cdee30dc472700127ec34d7ac60ce99b9f1d89f87ad723e8dee8506f7"));
        pins.put(classEntry("ceylon.language.Array$ArrayIterator"),
                new Pin(1676, "b589ad165fb903051bf3673f0207aaaf1870de9e1e290d5c9cd5f0a8590e1b47"));
        pins.put(classEntry("ceylon.language.Array"),
                new Pin(8728, "db87b39c051b4f8bea2203214ba15e663e8f6a5d37ff81f7750828f4694c42b2"));
        pins.put(classEntry("ceylon.language.ArraySequence"),
                new Pin(2665, "057d13f619aeb941ef94a3a7b31fdaf026ffbec231e0a142784d779923ff65eb"));
        pins.put(classEntry("ceylon.language.Iterable"),
                new Pin(1300, "3c4b2a1f74dc96380d2654c96247f9fefc9ec44f33c845c1618c2cbe65c45f98"));
        pins.put(classEntry("ceylon.language.List$impl"),
                new Pin(3539, "91c09c4d41a0eac905052be02d52031964dad53440a368e1a290f20b1410807f"));
        pins.put(classEntry("ceylon.language.Mapped$Cursor"),
                new Pin(1374, "d748e14b9aaf3a77b1068c8ba552900cecc2d53663c4902cfa5caae939888a0a"));
        pins.put(classEntry("ceylon.language.Mapped"),
                new Pin(1867, "cbd9950248b666648c6985a83d1d347a37e0059eba65dd409f887b0172a670b5"));
        pins.put(classEntry("ceylon.language.Sequence$Subsequence"),
                new Pin(3362, "b98d5dbad0cdaa9cc84c73ede115c7770729b5b338c82be8c3c7bd516b831d3e"));
        pins.put(classEntry("ceylon.language.Sequence"),
                new Pin(1214, "1ef4e566132a92b3bcd35b41358cfb452b2ea89ed9ac264dd7e609f7e5950385"));
        pins.put(classEntry("ceylon.language.Skipped"),
                new Pin(906, "f967b216e659eab6d65eaf543aeb03885d2351899bd01f3f89d5d99ed9389c32"));
        pins.put(classEntry("ceylon.language.Taken$Cursor"),
                new Pin(901, "0d488df66a60060e67e201c5aa1aabf605a2e6459b4d560b9075656f8ae97c2a"));
        pins.put(classEntry("ceylon.language.Taken"),
                new Pin(878, "d145b4bc3b7348f4e74775853859806afe21bfe82e47ef57d6f5a9886149c06a"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedArrayPins() {
        var pins = new HashMap<>(SELECTED_STRING_PINS);
        pins.put(ENTRY_INDEX, new Pin(12679, "e84cca208cd97270406ffc5848771ea9d0712968085b37e79e14075c8564514f"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(8618, "634210d16438d51019bf44b95c05062e8f12218a8baf773f62614db966e55a9f"));
        pins.put(PROVENANCE, new Pin(9576, "d1d032ca0114badfbfb99219653a7106196fac81a02156277cd4dbb8686343b9"));
        pins.put(SELECTED_ARRAY_RECORD, new Pin(3254, "e6fe7ef66cda580babcbee7333e58ec3f1a1858b6b8b99af504d86f69c2696a5"));
        pins.put(classEntry("ceylon.language.Array$ArrayIterator"),
                new Pin(1676, "7bc514d60c07a62dd43e103c6302cbc53f537567235dd4ae8004cc15a904e007"));
        pins.put(classEntry("ceylon.language.Array"),
                new Pin(7946, "e1d4b703a38801a0f770a03936e31704afe0887143677855a6d0509b788e25cf"));
        pins.put(classEntry("ceylon.language.List$impl$Sublist$Cursor"),
                new Pin(1111, "9b1a98022926df1a97cbc71d95c74de0b6534c005ab36c565ae5e0ce2b190e48"));
        pins.put(classEntry("ceylon.language.List$impl$Sublist"),
                new Pin(1828, "762f82be8ea126e779c29b459962c48377e14678ea104ba0005bd6a8bb7d58b7"));
        pins.put(classEntry("ceylon.language.List$impl"),
                new Pin(3539, "8728ce2cd5ceb6f39f0ba8d1cf444eef9af14ec3bc679cdf9365346498d86776"));
        pins.put(classEntry(TYPE_DESCRIPTOR),
                new Pin(5174, "9efcdc6f430e1d18a19db6a662a242d279ed12d88aef8926394e823bb5792782"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> selectedStringPins() {
        var pins = new HashMap<>(STRING_PINS);
        pins.put(CATEGORY_RECORD, new Pin(2771, "a5cb80066be03ca91bfaed55082e84b84876bf219e7877a72000fcc6f702d1e4"));
        pins.put("META-INF/ceylon-fenix/" + ContextualRuntimeProduct.SOURCE_MAP,
                new Pin(3803, "fd016d90065cf976bc66e4190e4fb8932cb76bc8b77d10c14d8a3f0227125fd5"));
        pins.put(ENTRY_INDEX, new Pin(12020, "7f5c3802e61074dac3a6babb5de7812fd0dccf20ea95f909a5cd1f479f5d3bb8"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(8041, "0e799f498abb8245cdeac993415f39ad8fd5fbf20847be1e8da9ae95a81fa567"));
        pins.put(PROVENANCE, new Pin(9360, "e12472014d6e45e38a4027f922d51116c0745c4c1775b90fd10475224e1d3c61"));
        pins.put(classEntry(CategoryRuntimeProduct.COMPANION),
                new Pin(1160, "e6e1e3a01c807ea5b6a59ba663dd9d4e84816161eb44ba35e22b1890a978b0a5"));
        pins.put(classEntry(CategoryRuntimeProduct.OWNER),
                new Pin(519, "418845b85d08deea6506854e0b4c273d73532bcfd982d087080695411c63eca5"));
        pins.put(classEntry("ceylon.language.Contextual$Using"),
                new Pin(1324, "e48ef8d111d0fb04ec4b523679c1b696600cef3b356d8b0cc986582877306b42"));
        pins.put(classEntry("ceylon.language.Contextual"),
                new Pin(3395, "03ec674a4cf1cdb47a3f832a3e949b2530d7fb961db6c9d64f45b709c22c0609"));
        pins.put(classEntry("ceylon.language.Obtainable"),
                new Pin(215, "d6c787c21d3e406840202c2666959d901fa88f12e7644b16ca7550c3471c6176"));
        pins.put(classEntry(STRING), new Pin(6458, "d0b8e19a05ab9aba151a44327a59efb01425d10d5eb9f3f89dbd9b17f13af736"));
        pins.put(classEntry("ceylon.language.Usable"),
                new Pin(109, "367da4f8292fa8b28634729504a24577672776c31b18cd4256e2d7d87e47b8c6"));
        return Map.copyOf(pins);
    }

    private static final String EVERY_PAIR_RECORD = "META-INF/ceylon-fenix/" + EveryPairRuntimeProduct.BINDINGS;
    private static final Map<String, Pin> EVERY_PAIR_PINS = everyPairPins();

    private static Map<String, Pin> everyPairPins() {
        var pins = new HashMap<>(STRING_PINS);
        pins.put(EVERY_PAIR_RECORD,
                new Pin(498, "ed8a18b1cab6260feb7e900f982b7ae83e469ee9329ab1db9a29d4ccd3a6aa13"));
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(11487, "6d7e644ce0a44fa2a2128660f2bd89f85170368e4380b6fb9d5ff56bbed0c523"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(7830, "426db92d570ecd58c6b0591ce4daed044be119cbd6ad0ec14de16ce0ac6d00fe"));
        pins.put(PROVENANCE,
                new Pin(9029, "93b133f23c5191a8d1909ca11e1faf0c2e39d34ffa263ab2c0a2147ed2caf0b2"));
        pins.put("ceylon/language/Anything.class",
                new Pin(206, "a6e4cd037fe878fb856ca22bd52c180399c2c8992960f1d1c13f69128ad157c6"));
        pins.put("ceylon/language/everyPair_.class",
                new Pin(965, "83309290f46123e7ef6123d8672a0bfd282467b2c2234f4b35f3a99304c5b072"));
        pins.put("org/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor.class",
                new Pin(4845, "950c54131940d0cbac5943ce0969e7f860a295052b2c413324fc539463fbb781"));
        return Map.copyOf(pins);
    }

    private static final String LIST_PREFIX_RECORD = "META-INF/ceylon-fenix/" + ListPrefixRuntimeProduct.BINDINGS;
    private static final Map<String, Pin> LIST_PREFIX_PINS = listPrefixPins();

    private static Map<String, Pin> listPrefixPins() {
        var pins = new HashMap<>(EVERY_PAIR_PINS);
        pins.put("META-INF/ceylon-fenix/library-entries.tsv",
                new Pin(11823, "cc7041eefc4b07cf70f8dcba7a28135dc3b30fd8bfe93129c92ef6f0a1b4db01"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(8337, "16cb8cfad4688edeb561e60316737b57a4a56b21985ec4444ff31c1373736b48"));
        pins.put(LIST_PREFIX_RECORD,
                new Pin(960, "9ce76382b167aaf9c3acd29ae01545f00699a108e8cd70438272e02ab0ceb94e"));
        pins.put("ceylon/language/List$impl$PrefixPredicate.class",
                new Pin(1835, "5ce8a8c0d8312978f4f871ee91fd29dfb37708d09ca30e67de5b626ed6a90b4e"));
        pins.put("ceylon/language/List$impl.class",
                new Pin(2143, "cf95ee3c79e8e451875897e888607ea5ae62d8748c0e31f1d91b277d1c423cf9"));
        pins.put("ceylon/language/List.class",
                new Pin(667, "2af6db94d5bb9a96a49d3a03c3c1509f4fde75fd9cdba9f9747cdb04d2c65707"));
        pins.put("ceylon/language/String.class",
                new Pin(7052, "713b9a94ae4ca4afaa3eb91c029b1b54a953c0e63c734d7ca1f7c76cf05fc968"));
        return Map.copyOf(pins);
    }

    static void verifyListPrefixPayload(Path classes) throws IOException {
        verifyPayload(classes, LIST_PREFIX_PINS, Set.of());
    }

    private static final Map<String, Pin> MODULE_DESCRIPTORS_PINS = moduleDescriptorsPins();

    private static Map<String, Pin> moduleDescriptorsPins() {
        var pins = new HashMap<>(LIST_PREFIX_PINS);
        pins.put(LanguageDescriptorRecord.PATH,
                new Pin(21661, "990e3ed7245b1c7257e79bf2e9499e8eb9c06f0d02a69b5ecf847758cc6a02d3"));
        pins.put(ENTRY_INDEX,
                new Pin(11948, "192bf7f89f3765da33244abe4b2711ce67e9e3edf72eb7de96be913b9f1763f4"));
        pins.put(PROVENANCE,
                new Pin(9843, "2639670f07f46a6b52b1654c92bf2c2f3033fca5f222bac60a6691919a069bfa"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> BOXED_FLOAT_PINS = boxedFloatPins();

    private static Map<String, Pin> boxedFloatPins() {
        var pins = new HashMap<>(MODULE_DESCRIPTORS_PINS);
        pins.put(classEntry(FLOAT), new Pin(6572, "7448d9e65e5c73ff1d198f73f9c81a96e6f846095dfdad26c1ab2bd8ebe13a42"));
        pins.put(classEntry(INTEGER), new Pin(6777, "d5c9098dc8ffaf9a4bf4537efdab0adbfed3f65e73f363a2ba7f565e9f9d159f"));
        pins.put(ENTRY_INDEX, new Pin(12047, "d473144a014d6668d8131e4cf86b10402e1153ca57ff719ba9ffbb15a5851eff"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(8299, "b94f235751df59c4b7095d6bed6fdb2d709254b269df55d9d9f2500c02ab14d1"));
        pins.put(PROVENANCE, new Pin(10218, "52493f7ef1241f9607e891bfe834a36a105b02fcc275cadf63e5ea9bb42115ed"));
        return Map.copyOf(pins);
    }

    static void verifyBoxedFloatPayload(Path classes) throws IOException {
        verifyPayload(classes, BOXED_FLOAT_PINS, Set.of());
    }

    private static final Map<String, Pin> FLOAT_SINGLETON_PINS = floatSingletonPins();

    private static Map<String, Pin> floatSingletonPins() {
        var pins = new HashMap<>(BOXED_FLOAT_PINS);
        pins.put(FLOAT_SINGLETON_RECORD, new Pin(440, "6633756dd1053650f439f9dd53b2dedd17678cec1718128b86a93ae3d9d5b002"));
        pins.put(ENTRY_INDEX, new Pin(12167, "71b7b7be77028be42c8200cbebe032fba370f25f077d7de647ed5458590100e7"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(8275, "e155dd71131fdc0b0b173460f3310535188215d40c9f8e959b3f9cbcaeea2424"));
        pins.put(classEntry(SINGLETON_CLASS), new Pin(3493, "02cf1baf42a003dec9f0c8e0953815801072be7da820081743994de37898ea54"));
        pins.put(classEntry(SINGLETON_CLASS + "$Cursor"), new Pin(981, "b7a4af03e1cd88c1ca85c430b7a1debf26e26c232b5bce4b7c79006e9cd1e301"));
        return Map.copyOf(pins);
    }

    static void verifyFloatSingletonPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_SINGLETON_PINS, Set.of());
    }

    private static final Map<String, Pin> ADDITIVE_PINS = additivePins();

    private static Map<String, Pin> additivePins() {
        var pins = new HashMap<>(FLOAT_SINGLETON_PINS);
        pins.put(ADDITIVE_RECORD, new Pin(555, "bbc113cf5169477308fcc99cc975a432228f4ffe781ce078f9ff15f16cc1f080"));
        pins.put(ENTRY_INDEX, new Pin(12598, "c80e3dbae7cf518ef19c475bec57e612d85cb43e8de12abba6e17898792bda00"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(8509, "d13c66a1db0efac6bc982049189b6b2e5d9dd1245b2d65088c1806968df5dc1d"));
        pins.put(PROVENANCE, new Pin(10440, "fed5fa2553a5717dc5dfb5cdfa52a493c57cbc92216a9945c12c33693d376669"));
        pins.put(classEntry(INVERTIBLE + "$impl"), new Pin(748, "a38911f35a535861d40321b31afe2b46b5c335b1fa1bd1e460b284bea83346e3"));
        pins.put(classEntry(INVERTIBLE), new Pin(788, "e858c847e38e6efa9206c347892249b85add0c3e2e1ba062ba20da90c9b68b8a"));
        pins.put(classEntry(SUMMABLE), new Pin(299, "0c26fefeb23f327902cfdea6d155ebe0dd12b59fcb1cf239a29597257615d2c4"));
        return Map.copyOf(pins);
    }

    static void verifyAdditivePayload(Path classes) throws IOException {
        verifyPayload(classes, ADDITIVE_PINS, Set.of());
    }

    private static final Map<String, Pin> BINARY_PINS = binaryPins();

    private static Map<String, Pin> binaryPins() {
        var pins = new HashMap<>(ADDITIVE_PINS);
        pins.put(BINARY_RECORD, new Pin(1665, "675a8a381c3d5ab4cead9f0d77582fe9d7bd0e349dcd88d9fdcd62f6f6ef7368"));
        pins.put(ENTRY_INDEX, new Pin(12921, "d073d7d97cef3ca192adbb8b1b314df2b1f72e35df44f0cc3fb008b56f82870a"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(8701, "5091d8cf633222fb917c88d3994a6fedd7265c6927bf36af08daedf4e08bda1f"));
        pins.put(PROVENANCE, new Pin(10548, "d41a9f39874c3cbe95a9f828f99e91662c03533f5e72a45289aaaab378757675"));
        pins.put(classEntry(BINARY + "$impl"), new Pin(721, "b90d8548c6b4ec39846da099cb0b82fa2dc24af9098a80a483af6bbbb9d72dfc"));
        pins.put(classEntry(BINARY), new Pin(1147, "a745fe555a926dd60bffdfc9558981341ed191cd7e950a7e630b5027ebecbe9a"));
        return Map.copyOf(pins);
    }

    static void verifyBinaryPayload(Path classes) throws IOException {
        verifyPayload(classes, BINARY_PINS, Set.of());
    }

    private static final Map<String, Pin> BOXED_BYTE_PINS = boxedBytePins();

    private static Map<String, Pin> boxedBytePins() {
        var pins = new HashMap<>(BINARY_PINS);
        pins.put(BOXED_BYTE_RECORD, new Pin(9343, "2fd2428982a052dfe8ebf5ae5e7c6e1c38fc766c2550c4753906848dda41fb48"));
        pins.put(ENTRY_INDEX, new Pin(13383, "79debebb7370d331a0935c313b5882c2f826c5abd9e96550db6979fa0e7a9446"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(8906, "f93dc15f443744d6539aebdeeebe1276a64d0a0997fba22065a4eb092dc67ad9"));
        pins.put(PROVENANCE, new Pin(10894, "80e8a0ff770eaabc0c1e4697aa7e406fa474e4b990da4395aa1ab20da8d14310"));
        pins.put(classEntry("ceylon.language.AliasesAnnotation$annotation$"),
                new Pin(616, "d840daaafcc13decdc1ba1c9791cb4b5e9d00b7ea63ddab53cd34816297d913a"));
        pins.put(classEntry(BYTE), new Pin(10402, "0a6f9be74618bfdede29caf14aa3db9b8ad240061dba0e29f7e9578126e1131a"));
        pins.put(classEntry("org.eclipse.ceylon.compiler.java.metadata.Defaulted"),
                new Pin(416, "c0774d699a69fef92573e67476f1b2e42a6c0bd45ea10ad63f97adca28398ff4"));
        return Map.copyOf(pins);
    }

    static void verifyBoxedBytePayload(Path classes) throws IOException {
        verifyPayload(classes, BOXED_BYTE_PINS, Set.of());
    }

    private static final Map<String, Pin> BYTE_SINGLETON_PINS = byteSingletonPins();

    private static Map<String, Pin> byteSingletonPins() {
        var pins = new HashMap<>(BOXED_BYTE_PINS);
        pins.put(BYTE_SINGLETON_RECORD, new Pin(435, "4eb5f4b6be1c75a5e3902ef2d44375476f2582e2ec79022154b5fff7abecf6f1"));
        pins.put(ENTRY_INDEX, new Pin(13502, "95b1f2945901b0ae9f7ee7d5226a9af6e03448da3a37eba8fc367ce32151a1d9"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(8929, "19dbf26274b37c3a633f440a7630acdd56b40b37bdd6fc2aa9913b088e1595e1"));
        pins.put(classEntry(SINGLETON_CLASS), new Pin(3552, "049db5a0320980845c8989053caa136ceecd16fe744cec206f0ee23c87f817b1"));
        pins.put(classEntry(SINGLETON_CLASS + "$Cursor"),
                new Pin(981, "0eccc30f79af143c47838f5826372bcf3ba66526381feea836fd019deaffbd8b"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> NUMBER_PROTOCOLS_PINS = numberProtocolsPins();

    private static Map<String, Pin> numberProtocolsPins() {
        var pins = new HashMap<>(BYTE_SINGLETON_PINS);
        pins.put(NUMBER_PROTOCOLS_RECORD, new Pin(1877, "de27768b5890a127d8b75fe25ca1274cb6088b6ef208cdd157e01ea8d077bd3d"));
        pins.put(ENTRY_INDEX, new Pin(14135, "be34fdc8f29e771d68d15e13ce1bd59779e012479a4bc37d5035f0619833924a"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(9058, "896e0872474d348da17cbc5ead2b2afd9758f9eaf7ed96aaf9327e9b5e74d99e"));
        pins.put(PROVENANCE, new Pin(11341, "6ac4dafa1e7db0ecc0fc8d4dcafcc71acd76acf82caf4b4da97f4d049903fb7a"));
        pins.put(classEntry("ceylon.language.Exponentiable"),
                new Pin(442, "6579de683be9c013e8a320a92b8a8c314147da8ed075be194e5963c0bd655837"));
        pins.put(classEntry("ceylon.language.Multiplicable"),
                new Pin(315, "d7d393cfd303285fad6d7c0088db9808a2852485c66dd3e15f7643b7fd9a6dfb"));
        pins.put(classEntry("ceylon.language.Number"),
                new Pin(1232, "eb2d37f8c33ca7aa47797f258e9d4de4912f37637e5b3a1e87766425e32934e3"));
        pins.put(classEntry("ceylon.language.Number$impl"),
                new Pin(1794, "fe713da23f092f9a17daafbfe9af2eaad00d3eb5a2874f97d04338e7342fd0d8"));
        pins.put(classEntry("ceylon.language.Numeric"),
                new Pin(447, "d6e67812c692e966fab2c60e36f82472fa51ed40eaae409c53dfeb0f39f439b8"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_PROTOCOLS_PINS = floatProtocolsPins();

    private static Map<String, Pin> floatProtocolsPins() {
        var pins = new HashMap<>(NUMBER_PROTOCOLS_PINS);
        pins.put(FLOAT_PROTOCOLS_RECORD, new Pin(7542, "d0b960de87e474ed17619387c2b25f961c1d99f06be81ccc608bf89769efd9d7"));
        pins.put(ENTRY_INDEX, new Pin(14262, "72e13d30c16936fca2885ca1beadced25b79c483f6fc2691c68b03ffb9e44837"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(9291, "39686ff87fb29a93c26547a4f17fc37d00190a1bc43c8bb594240cae6726a71e"));
        pins.put(PROVENANCE, new Pin(11591, "bc693fd160c9a4f917395761acec66db9808198f1abaf5b489e9af549f62e80f"));
        pins.put(classEntry(FLOAT), new Pin(11351, "df399c396f0c195d69e93efa331fa5607c16b1b714acebb061e1142be82d3afb"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_AGGREGATES_PINS = floatAggregatesPins();

    private static Map<String, Pin> floatAggregatesPins() {
        var pins = new HashMap<>(FLOAT_PROTOCOLS_PINS);
        pins.put(FLOAT_AGGREGATES_RECORD, new Pin(285, "780c5746ceb64a242ac6fd7b095d924f8c9e5685ca275662a5bbfeb24d79c73e"));
        pins.put(ENTRY_INDEX, new Pin(14382, "0182af45c6951b7fa9710a1e5f9d6463c68c70ad307291f9b09109cbf6b1631a"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(9412, "2f70bfae5f1cc659c4226c327063e1f9106072a46f09dd4c346b9f3af5d66d13"));
        pins.put(classEntry(FLOAT), new Pin(11979, "82cfd77236336bf86ccee5de56ac2a34e81d45562083abd6e965fa27e7de8d8b"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_PAIR_PINS = floatPairPins();

    private static Map<String, Pin> floatPairPins() {
        var pins = new HashMap<>(FLOAT_AGGREGATES_PINS);
        pins.put(FLOAT_PAIR_RECORD, new Pin(335, "dcfea3fac0bcec8366a677e069446ef0b7f54d5bddbb728675d3fe86267b5e85"));
        pins.put(ENTRY_INDEX, new Pin(14497, "5c03836f30acb9fab04d7b7ecd2ccb72517117f62dfd23389fcafd33145cf949"));
        pins.put(PROVENANCE, new Pin(11735, "0e9528e353abc8fca77d734a11aac58643a2c00042ea9a90fb6d70acbe98030d"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(9419, "2dfbdc4250ac0e739ba4ece394adcbff374cdba8e507899662d9151540b8f8b0"));
        pins.put(classEntry(FLOAT), new Pin(12186, "f840ba6fb1aa696f4a2d1854592a24aa971f42a81b1517fe1c72e5756cdb4273"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_DIRECT_PINS = floatDirectPins();

    private static Map<String, Pin> floatDirectPins() {
        var pins = new HashMap<>(FLOAT_PAIR_PINS);
        pins.put(FLOAT_DIRECT_RECORD, new Pin(3972, "ab9436606d30b41551a5e4e37e8818d4476bb3be8050c610b54203efc288f169"));
        pins.put(FLOAT_PROTOCOLS_RECORD, new Pin(7543, "d9b94f8baad8549cdaa0de2ec34c6fc4c89d8aeb62ce63bbeeced605baa96a2a"));
        pins.put(ENTRY_INDEX, new Pin(14616, "668762c6dd75663fb96082c36581f442b07fd572d64ee16a4465ce65a8e70295"));
        pins.put(PROVENANCE, new Pin(12134, "7e250c8d8e94f1ebe70ee6af48753623abe99c5170740bf9d785118cd687269f"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(9428, "c670949ef9629ced41e387bbeba2b19604fc63c00687e4c123ac65eab79887af"));
        pins.put(classEntry(FLOAT), new Pin(13098, "cb7b3fe37163bf62a769d2043b22f16e1f3ee4c5bbfad2773abe016fb0ad819b"));
        pins.put(classEntry(EXCEPTION), new Pin(1995, "a916c31a0ee5c11e55d94924d3aeed5e0263b1eeec68c28222e67b9aef0653d9"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_EXTREMA_PINS = floatExtremaPins();

    private static Map<String, Pin> floatExtremaPins() {
        var pins = new HashMap<>(FLOAT_DIRECT_PINS);
        pins.put(FLOAT_EXTREMA_RECORD, new Pin(444, "0c98ce2911269386793bb061fc05632d61c87556df161ad75d4e06bdb5c679e7"));
        pins.put(ENTRY_INDEX, new Pin(14742, "99f617576d3ef20389bdf62aeeac7d33744d7aaf43e860e4d02dc64ffed0d99c"));
        pins.put(PROVENANCE, new Pin(12139, "89c80be45329791b19f53a62108aa56f91e1ee950fe92b9797e88dfc78e716c8"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(9481, "217edec9a19846d7cce56b130f43b1643533e6db96515469bcb8f8ad3eeceed1"));
        pins.put(classEntry(FLOAT), new Pin(14233, "f00e6888066053ef3b3c4efe5ebfbf9954482cfdcf12a0fb4190998a18c7ac36"));
        pins.put(classEntry(TYPE_DESCRIPTOR), new Pin(5567, "ac5e3c149a9beced89ce97ee9f940973e72b5e334cb1cc19fbeb27dd918bd439"));
        pins.put(classEntry(ITERABLE), new Pin(1256, "7d3771c23589e91e282abb8639df010894c94a74915bbe9f8bdf8fc438e9dd52"));
        pins.put(classEntry("ceylon.language.Mapped"), new Pin(1920, "8db682cdfc047679bad277df46b5fea8b0392b25ddd6cd3c39bb5a79ae752874"));
        pins.put(classEntry("ceylon.language.Mapped$Cursor"), new Pin(1374, "d6b007070e8ca253aad68a6c4085424f72dd6c65da2fffa9b6b94c9bc71907aa"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_PARSE_RESULT_PINS = floatParseResultPins();

    private static Map<String, Pin> floatParseResultPins() {
        var pins = new HashMap<>(FLOAT_EXTREMA_PINS);
        pins.put(FLOAT_PARSE_RESULT_RECORD, new Pin(587, "34ffb8a1a11791b75cdc5a860ba47793f61eb07b94c1c31f2e4fc7ebf9e2ff5a"));
        pins.put(ENTRY_INDEX, new Pin(14865, "10afbce141c2671c1608e99afa3ab0a0839b26c19e5306d9f620c6acc404911e"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_PARSER_PINS = floatParserPins();

    private static Map<String, Pin> floatParserPins() {
        var pins = new HashMap<>(FLOAT_PARSE_RESULT_PINS);
        pins.put(PROVENANCE, new Pin(12271, "43827fcf56ab2f672fb1aa39de4d9a3ebae34d726b8fdd69b6487179f734719b"));
        pins.put(FLOAT_PARSER_RECORD, new Pin(744, "81695192b43ac9624bdac6a4f75149338d68bf403d5fb477bbef86b6e5469b6f"));
        pins.put(ENTRY_INDEX, new Pin(15093, "70987a7a85a33425021442fd4c6647eb6a65eadf519a9e370fa169ad32a9c7f2"));
        pins.put(classEntry(STRING), new Pin(7427, "041d8417616d9cefe9cee03d4e377269b569b33de074f8eb3eea313cd40a38cc"));
        pins.put(classEntry(FloatParserRuntimeProduct.OWNER), new Pin(1395, "e2c0c7ab568cd3340cf53f46dcf90b8ef10f10b33c5d8f46b0bd3f6e574f98d3"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv", new Pin(9499, "9b63038a71c4527df9ba71d780385e44f5b60f5531042f63ccad0d5dd50198a5"));
        pins.put(classEntry(FloatParserRuntimeProduct.UTIL), new Pin(1410, "1a771561eae8abb3566bfe439047c4b2c3f6a0d6eed076b882e648ba6a45d6a1"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_PARSE_PINS = floatParsePins();

    private static Map<String, Pin> floatParsePins() {
        var pins = new HashMap<>(FLOAT_PARSER_PINS);
        pins.put(classEntry(FLOAT), new Pin(14397, "33e18996905ce9a8d7b6580aef1b9a13b61d81347fcffe27db6471ba23d3df75"));
        pins.put("ceylon/language/parseFloatInternal_$State.class", new Pin(1701, "62d89913a8138756e007a3ec36e2f6334c439ea670ebe8b187df057fb093f75c"));
        pins.put(classEntry(FloatParseRuntimeProduct.OWNER), new Pin(3604, "7bab05320ac35ea44d6098e929d128932cdacca99d7fceff07fd46a23a5b8b44"));
        pins.put(classEntry(FloatParserRuntimeProduct.OWNER), new Pin(1688, "65006cd596780b04f0cbcfc316747f314e3b65c11fce98cc33fd282dcf7f1934"));
        pins.put(FLOAT_PARSE_RECORD, new Pin(403, "493d3cb2521ddcf5ef824931a9752f22d56cc5da61b57dcc7a341b3bef0d286c"));
        pins.put(ENTRY_INDEX, new Pin(15439, "b5be65a3f766b786a01ac859826937dfe03888236f2571dc7af90617929369ac"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> STRING_BUILDER_PINS = stringBuilderPins();

    private static Map<String, Pin> stringBuilderPins() {
        var pins = new HashMap<>(FLOAT_PARSE_PINS);
        pins.put("ceylon/language/StringBuilder$Cursor.class", new Pin(1286, "2f7d98edb26230d563258847b136930b02261a4624ce87da06dcacf04eb0f1dc"));
        pins.put(classEntry(STRING_BUILDER), new Pin(1760, "a44b637309c95d7c7dd401d8411493354cdf0427a3506d4e7cc6f98d0520f696"));
        pins.put(ENTRY_INDEX, new Pin(15778, "a57790735907dd3b2becd9623abf5a85cec3549e1cb524af80d827fd9f428c90"));
        pins.put(PROVENANCE, new Pin(12721, "04211873e81cda4bf7fa82dce5277153f56098c6846635174f1b432ac87d3a3f"));
        pins.put(STRING_BUILDER_RECORD, new Pin(2408, "cf63fa9229131a9e12fa7f32618641bdb0110f8661b2d3f9de433cd458130225"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_FORMAT_HELPERS_PINS = floatFormatHelpersPins();

    private static Map<String, Pin> floatFormatHelpersPins() {
        var pins = new HashMap<>(STRING_BUILDER_PINS);
        pins.put(classEntry(FloatFormatHelpersRuntimeProduct.OWNER), new Pin(1696, "a449e2f35d2e14a155bc09fa6a443d2f769ec2abf8bbc21904ed65f20666e5df"));
        pins.put(classEntry(STRING), new Pin(7905, "80615a04cf3555f17b09c2cab071e94a54c168a097adc72c33d02b4b8ec39ac7"));
        pins.put("org/eclipse/ceylon/fenix/runtime/UpstreamSpans$Abi.class", new Pin(4373, "da28d0e5d3d4c43449a1dc5fdf1107360da1b733637c34a49dfb3aa224b93467"));
        pins.put("org/eclipse/ceylon/fenix/runtime/UpstreamSpans$Bootstrap.class", new Pin(1647, "e19f8b82f00ba5091d53babc4a55204f651829268aab4360b41cce0b0a7a008f"));
        pins.put("org/eclipse/ceylon/fenix/runtime/UpstreamSpans$SpanLoader.class", new Pin(3880, "0d3e7c18aa2197a4b1c5c215b7950510ea0368d3f653bf9fefa5ec479c846223"));
        pins.put("org/eclipse/ceylon/fenix/runtime/UpstreamSpans.class", new Pin(2620, "fd47ee0355dafdb7e935fce5aad9b95064f2d36b2667cb507597d81fdc17a021"));
        pins.put(FLOAT_FORMAT_HELPERS_RECORD, new Pin(981, "973082a8449244308db70ecd265d0a2c0e2f82c3d687bca4bfed04d3843e87b5"));
        pins.put(ENTRY_INDEX, new Pin(16525, "325ef481d69a92356500d45cc976298732d265b1d7d9a689c7f457dd75f6bd3b"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_FORMAT_PINS = floatFormatPins();

    private static Map<String, Pin> floatFormatPins() {
        var pins = new HashMap<>(FLOAT_FORMAT_HELPERS_PINS);
        pins.put(classEntry(FLOAT), new Pin(15198, "b51e7bf2a90453d926fe9d15885255d9df61fe29c357a62caee48a9735c8494d"));
        pins.put(classEntry(FloatFormatHelpersRuntimeProduct.OWNER),
                new Pin(5571, "33f22f0eac5633351906460893ac31633211dffc4803f470b614f1fc60f76825"));
        pins.put(FLOAT_FORMAT_RECORD, new Pin(1485, "03158d705a14b22aad4147c704943ed990116f4c5a99ffdfff14da04d2135e75"));
        pins.put(ENTRY_INDEX, new Pin(16643, "211a2ccb56fa42ddbcbc5435102268fc787a3d9723bff8c4fbe211ff6fb90be9"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_INDEXED_PINS = floatIndexedPins();

    private static Map<String, Pin> floatIndexedPins() {
        var pins = new HashMap<>(FLOAT_FORMAT_PINS);
        pins.put(classEntry(ITERABLE), new Pin(1604, "d164910c7c7b85aeac13336ae3a695ddc151d46c30182afeae100b14cc0c0517"));
        pins.put("ceylon/language/List$impl$Sublist$Cursor.class",
                new Pin(1552, "b21108874b0f0cdeb04360b9fe5c3ffce0bf5f88fd54b6249abf32dfe24449e9"));
        pins.put("ceylon/language/List$impl$Sublist.class",
                new Pin(1829, "21f70fed7571288cf445f3f603dff3f3bebf95483c3ba43aebc60948c2d0734b"));
        pins.put(classEntry(ListPrefixRuntimeProduct.OWNER),
                new Pin(5130, "7c979a1621e27339df0b28bf257cc415630a87100cbff6d1edcf649cbc652010"));
        pins.put(classEntry(LIST), new Pin(668, "64f972e8f860c19afe10e6a38cd768e9b4500d7bac51119d98e4535fb5e4500d"));
        pins.put("ceylon/language/Mapped$Cursor.class",
                new Pin(1374, "7b6c16abaee567e21355a0e5fcdfc46a08ded8203103f9bd0531d7a8bc2c3772"));
        pins.put("ceylon/language/Mapped.class", new Pin(1920, "4ce7778d7436db9d5731373dadf8434506f74df78ae3689b546eab867962d56d"));
        pins.put(FLOAT_INDEXED_RECORD, new Pin(556, "c97c605935eebdbafda082eb5c7ae92d4a09ac64572e6d66df3ea6bcf6580e01"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv", new Pin(9611, "aad532519e9754f5f9435d65c3511d2dc0eeb2c2a8f8a53c0a3660079babef7f"));
        pins.put(ENTRY_INDEX, new Pin(16988, "5b6d497399f5ba515480ca8cdf44c643afc21340a50f8d8b9090fe44403e2481"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_ARRAY_PINS = floatArrayPins();

    private static Map<String, Pin> floatArrayPins() {
        var pins = new HashMap<>(FLOAT_INDEXED_PINS);
        pins.put(classEntry(FloatArrayRuntimeProduct.OWNER),
                new Pin(19910, "d3f1cfc7241d8e1e2967a49c7ad28826094ccddb04020879300175178b0ef1ee"));
        pins.put(classEntry(FloatArrayRuntimeProduct.OWNER + "$ArrayIterator"),
                new Pin(1676, "0f7f1b005c24786a0b866d0e28a56761a489bc81d3cdadd1d088473c7632f39a"));
        pins.put(classEntry(FloatArrayRuntimeProduct.OWNER + "$ArrayType"),
                new Pin(2290, "2d743949afceff971f643eec89e9386222ae744506ec58745495edeb5a84f9e9"));
        pins.put(classEntry(FloatArrayRuntimeProduct.OWNER + "$ofSize_"),
                new Pin(551, "bded5a657958d2af546161042eb654bb56e4cf4e4157b0beb4cdc09183e6b758"));
        pins.put("org/eclipse/ceylon/compiler/java/metadata/ConstructorName.class",
                new Pin(515, "57a653b9b4b24adafcfbf39c229c6c6e644260d4ac231df69284b0079a9bd623"));
        pins.put(FLOAT_ARRAY_RECORD, new Pin(1468, "2bbd503314ea4fdcb54578ca4b978562325574b0f9060bcde83fc83c9d76ba15"));
        pins.put(ENTRY_INDEX, new Pin(17663, "7ee6dbbd3fcd90c55611fa9eecfc1174412c1e0b84afb2f0cadb6cdf61a0372a"));
        pins.put(PROVENANCE, new Pin(13075, "976a719cb39f0ef5eaae0269b296b604cf0bcfdb628b84c8a406e051c5e3c901"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(10564, "747f6a3c674c44650b125da19a7d70d7f25373d0b0358c8f51b20fbb9a33c35c"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_ARRAY_OPERATIONS_PINS = floatArrayOperationsPins();

    private static Map<String, Pin> floatArrayOperationsPins() {
        var pins = new HashMap<>(FLOAT_ARRAY_PINS);
        pins.put(classEntry(FloatArrayRuntimeProduct.OWNER),
                new Pin(21465, "29ae15a7688a36d351d5553bc1e1ac41aaa67233e5113f9f39235f71b9f5653a"));
        pins.put(classEntry(FloatArrayRuntimeProduct.OWNER + "$1"),
                new Pin(1339, "66849de45f5774d23ba88a8e489759358d903ef113f176ef8491f04fcfbbf7cb"));
        pins.put(classEntry(FloatArrayRuntimeProduct.OWNER + "$1$1"),
                new Pin(1323, "1d55bf6af1caaa930498044c86db5ad4bcb2d902e221de7c6e2ed7fb9e6c7dbf"));
        pins.put(FLOAT_ARRAY_OPERATIONS, new Pin(108, "ea2313d077bf974ed64b5a766fc8518eebf57a1713cc61db733ceb18a66c46e1"));
        pins.put(ENTRY_INDEX, new Pin(17983, "e9df55d9930b75e73edefa0f7ebf37736b6aff9330fa938c5932868a61bccb12"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(10561, "f48cf2d4dd5923035bcdd77be3044b2c21ce9b56d87b8cc69c517303b83f6704"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_NATIVE_AGGREGATES_PINS = nativeFloatAggregatesPins();

    private static Map<String, Pin> nativeFloatAggregatesPins() {
        var pins = new HashMap<>(FLOAT_ARRAY_OPERATIONS_PINS);
        pins.remove(FLOAT_AGGREGATES_RECORD);
        pins.put(FLOAT_NATIVE_AGGREGATES,
                new Pin(302, "9d63a58cf9d64bb8ed04c1ac7655f4a8fcec72c68345ede04e32f97745bf9d56"));
        pins.put(ENTRY_INDEX,
                new Pin(17990, "1e1b298c71080bfe98db5e9aa54511bbdab33717b15d248325d9390671f02286"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(10579, "2fd3665d8c7331fdf9560b3370b40ea733655947515e116fd42667bc9f10cd62"));
        pins.put(PROVENANCE,
                new Pin(13224, "d486ee5672d41421488ecfb2791d0aeffcaa19c655d5c6d815f0c70087274257"));
        pins.put(classEntry(FLOAT),
                new Pin(16101, "73638b5ec27686fd5b48e356ac6c64e6d9bc887350711c0abbed27b3c6b6852a"));
        return Map.copyOf(pins);
    }

    private static final Map<String, Pin> FLOAT_NATIVE_EXTREMA_PINS = nativeFloatExtremaPins();

    private static Map<String, Pin> nativeFloatExtremaPins() {
        var pins = new HashMap<>(FLOAT_NATIVE_AGGREGATES_PINS);
        pins.remove(FLOAT_EXTREMA_RECORD);
        pins.put(FLOAT_NATIVE_EXTREMA,
                new Pin(506, "d34c94d0170999ea52c157cf1ae03cd32a480ee05d5a23dd3cc269cc016a2298"));
        pins.put(ENTRY_INDEX,
                new Pin(17990, "76441149d5f7a013a0d30fd583781423645ff88d1ed0539ca3ef68661554bcb8"));
        pins.put("META-INF/ceylon-fenix/library-omissions.tsv",
                new Pin(10459, "c540f40eea59613f489b53e0e7977f6be26af46ec3aed9502a116b0e616572df"));
        pins.put(PROVENANCE,
                new Pin(13370, "d001f368530af068415361ca855b154e0480714e62d61950fe9380eea7273b4e"));
        pins.put(classEntry(FLOAT),
                new Pin(16971, "32d266a3ea5a2a967179bb50f712bb4e0e8b94a6794cabe9b4d26336683e16fc"));
        return Map.copyOf(pins);
    }

    private static final String COMPLETE_FLOAT_OMISSIONS = "META-INF/ceylon-fenix/library-omissions.tsv";
    private static final Map<String, Pin> INITIAL_COMPLETE_FLOAT_PINS = completeFloatPins();
    private static final Map<String, Pin> COMPLETE_FLOAT_PINS = reconciledFloatPins();

    private static Map<String, Pin> completeFloatPins() {
        var pins = new HashMap<>(FLOAT_NATIVE_EXTREMA_PINS);
        pins.put(COMPLETE_FLOAT_OWNER,
                new Pin(3684, "8222c20c1388555faa540515d0f97d341d4a72680e859e02286086dd4c5249a7"));
        pins.put(ENTRY_INDEX,
                new Pin(18107, "0bf0ba99457f50aa0795510c794e63678bfa3e6936d9a2f58bbb2591e7f32834"));
        pins.put(COMPLETE_FLOAT_OMISSIONS,
                new Pin(10384, "ac224aa46c0e6d056931d1093a1f1a10676aec56afa55df295614678bf29990d"));
        pins.put(PROVENANCE,
                new Pin(12657, "baf21548ff35ccefaef650fec158e2ee17078c241418a39136811f84c3eede00"));
        pins.put(classEntry(FLOAT),
                new Pin(20901, "a31e9c93f1a4d6934f0ec777c3017420e75dbe192ebcd57217964fafe15168e9"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> reconciledFloatPins() {
        var pins = new HashMap<>(INITIAL_COMPLETE_FLOAT_PINS);
        pins.put(ENTRY_INDEX,
                new Pin(18107, "8594e8d78a633afa43e06b9801c193ba9f7591fc1cd0d66e5033c3eff9bf97dd"));
        pins.put(COMPLETE_FLOAT_OMISSIONS,
                new Pin(10233, "1b24875c3b320a8fa425210cfcb0cdd3dfcf7a68e88451b1a37cd9ee7e99537a"));
        return Map.copyOf(pins);
    }

    private static Map<String, Pin> completeFloatArchivePins(JarFile jar) {
        var omissions = jar.getJarEntry(COMPLETE_FLOAT_OMISSIONS);
        // Size selects the historical ledger. Every entry still has to match its pin.
        return omissions != null && omissions.getSize() == INITIAL_COMPLETE_FLOAT_PINS.get(COMPLETE_FLOAT_OMISSIONS).size()
                ? INITIAL_COMPLETE_FLOAT_PINS : COMPLETE_FLOAT_PINS;
    }

    static void verifyCompleteFloatPayload(Path classes) throws IOException {
        verifyPayload(classes, COMPLETE_FLOAT_PINS, Set.of());
    }

    static void verifyNativeFloatExtremaPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_NATIVE_EXTREMA_PINS, Set.of());
    }

    static void verifyNativeFloatAggregatesPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_NATIVE_AGGREGATES_PINS, Set.of());
    }

    static void verifyFloatArrayOperationsPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_ARRAY_OPERATIONS_PINS, Set.of());
    }

    static void verifyFloatArrayPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_ARRAY_PINS, Set.of());
    }

    static void verifyFloatIndexedPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_INDEXED_PINS, Set.of());
    }

    static void verifyFloatFormatPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_FORMAT_PINS, Set.of());
    }

    static void verifyFloatFormatHelpersPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_FORMAT_HELPERS_PINS, Set.of());
    }

    static void verifyStringBuilderPayload(Path classes) throws IOException {
        verifyPayload(classes, STRING_BUILDER_PINS, Set.of());
    }

    static void verifyFloatParsePayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_PARSE_PINS, Set.of());
    }

    static void verifyFloatParserPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_PARSER_PINS, Set.of());
    }

    static void verifyFloatParseResultPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_PARSE_RESULT_PINS, Set.of());
    }

    static void verifyFloatExtremaPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_EXTREMA_PINS, Set.of());
    }

    static void verifyFloatDirectPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_DIRECT_PINS, Set.of());
    }

    static void verifyFloatPairPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_PAIR_PINS, Set.of());
    }

    static void verifyFloatAggregatesPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_AGGREGATES_PINS, Set.of());
    }

    static void verifyFloatProtocolsPayload(Path classes) throws IOException {
        verifyPayload(classes, FLOAT_PROTOCOLS_PINS, Set.of());
    }

    static void verifyNumberProtocolsPayload(Path classes) throws IOException {
        verifyPayload(classes, NUMBER_PROTOCOLS_PINS, Set.of());
    }

    static void verifyByteSingletonPayload(Path classes) throws IOException {
        verifyPayload(classes, BYTE_SINGLETON_PINS, Set.of());
    }

    // One reviewed index identifies the complete model-enabled descriptor product.
    // The legacy descriptor pins also serve as the unchanged base of the Float profiles.
    private static final Pin RUNTIME_MODEL_INDEX =
            new Pin(25372, "6853f8f513acb3a556017308e80eef3408ea9139452006b2387bd0bc70fe2c33");
    private static final Pin RUNTIME_NOMINAL_INDEX =
            new Pin(26190, "3ada8682a9ecbf913246e344f75b2bb243c240a2165e21d553287dee384bebd9");
    private static final Pin INTERNAL_MAP_INDEX = new Pin(57562, "98a68bd394e793dc767fc013578e6675f404b51b087d139d32dad7802e97a3fb");
    private static final Pin TYPE_PARAMETER_MAPS_INDEX = new Pin(63306, "165f5a8ca5a84c41e5f0d2cf6c354cbd7c4b257e017951e45100bd4f9253e876");
    private static final Pin MAP_ITEMS_INDEX = new Pin(64371, "84ab6d5c50766e27a1839357b54842efea47d4e549c03d04e5c604ad8442ad48");
    private static final Pin APPLIED_INTERFACE_INDEX = new Pin(65780, "675e943de63b8c7ab1c82f93bf28df662ef9dbfd20d3ffa96365065a6d5bea0a");
    private static final Pin ITERABLE_COMPANION_INDEX = new Pin(71244, "6d9aa6bc1eb0590ff2f6d037392e5b7702bffc82333cfdfe6994e4a52e4718b1");
    private static final Pin NATIVE_THROWABLE_INDEX = new Pin(72633, "258559e3357dfeb5192b142e2c24e25e08bca6841e066db286d00e54ebaec3e6");
    private static final Pin ITERABLE_VIEW_INDEX = new Pin(75062, "22aea0acb696ff99d01f02481d57afb147d80bc14df3c83662eda57fa869413d");
    private static final Pin ITERABLE_NESTED_INDEX = new Pin(76297, "5575a01cafae6ab99c9924cb6867fb2a1cd8f5982f0be9ffc295729e999358e4");
    private static final Pin ITERABLE_ACCUMULATORS_INDEX = new Pin(76651, "6f19121e3b36aad5e71f96bb24cef7edc7c19b1274d7c6ea84968dbc44945d4a");
    private static final Pin ITERABLE_TABLES_INDEX = new Pin(77917, "864dc7a7213d6d65849327cff31261833d1679a9cf0000da8c780f6879176fd2");
    private static final Pin ITERABLE_MATERIALIZATION_INDEX = new Pin(78589, "eaacc4ca08d05d10eaf7ac6d85ddf8594ffd71f56d2d04156c936661b9c96a76");
    private static final Pin VARIADIC_SEQUENCES_INDEX = new Pin(80499, "1e81b878ba71d1be84a8108f3937370662f720717e6ee7c83d69d392bdc8e95f");
    private static final Pin CALLABLE_SEQUENCES_INDEX = new Pin(79841, "bf5828977b918768e23daea98da5c0a5d8c1564835523c2828871bbbdce323ba");
    private static final Pin PUBLIC_RANGES_INDEX = new Pin(79412, "097fa3b2933829c0bd93d5fa532ee6cb407c7a6681a6694e6251ed1acc4c4472");
    private static final Pin ITERABLE_PREDICATE_INDEX = new Pin(73787, "c7316841c89482bc98681da373cb330c2e4542d8efc35c46b510ef341e407c05");
    private static final Pin SEARCHABLE_LIST_RANGES_INDEX = new Pin(72179, "96aefcbaa26123a18837bc02c4bf118aebbb4e51cf9ba40a03dfb8dbdd4ee3e1");
    private static final Pin SEARCHABLE_LIST_INDEX = new Pin(71938, "9ab4a8e20f30666fc8a6390183e7ff965a71919acf7e4508f981e7758dc53834");
    private static final Pin CORRESPONDENCE_COMPANION_INDEX = new Pin(71599, "5c1c106012efd2f21a3b96a13566b78f233fe3d2176baf8fceeec4828c1dda76");
    private static final Pin ITERABLE_ENUMERATIONS_INDEX = new Pin(71014, "99aab6943f5de48a4c855073e057887d24a38aca01ff9b4675385affe80733e3");
    private static final Pin OPEN_NOMINAL_INDEX = new Pin(69825, "e1e1770a24bb76b2660d3832e424bfffa61ec4852a63af01e9c127c837234238");
    private static final Pin ITERABLE_LOOPS_INDEX = new Pin(68187, "f771e9fa0aa6a863c10ab31015baac87520eb52fdfbb0d972b8b090f96d1c4ff");
    private static final Pin APPLIED_CLASS_INDEX = new Pin(67642, "5759578f907de95e80465f7ff8e7bd88eede4aee3e85ac70b93354fb49e5b914");
    private static final Pin DECLARATION_CONTAINERS_INDEX = new Pin(61238, "c4c559fa077d8629d2179f169ea720829065c37434bb141f211f81e4bdcca154");
    private static final Pin KEY_VIEWS_INDEX = new Pin(59618, "8480f6f86023978844397c912d70e9f8f8cb55aca432b4df972c211d1efe9135");
    private static final Pin SUMMARY_MAP_INDEX = new Pin(58482, "38d074b339fc9e344b3696c63316fa16aee66777f8bc231e717f7733e1e342f1");
    private static final Pin REGISTERED_MIXED_INDEX = new Pin(56296, "595678a9bb44672b367deefe5841b6276a4b67eb1da3d2b9fa113929f8b7daf1");
    private static final Pin RUNTIME_ENTRY_TUPLE_INDEX = new Pin(32192, "053c6173197fb38e82395e0ef0891f88414838747f000c57609f56e2fc5e0450");
    private static final Pin RUNTIME_TYPE_METAMODEL_INDEX = new Pin(29865, "25971823a7e65f11401dce5745ac18c723dbb43f5bd8551d3ab54150279dc0b6");
    private static final Pin RUNTIME_BINARY_INDEX =
            new Pin(28286, "9e5d8a15ea044357655e210db773ca1d2a6206ffcd1382de222ed8f8ae063862");
    private static final String COMPLETE_INTEGER = "META-INF/ceylon-fenix/" + IntegerCompleteRuntimeProduct.BINDINGS;
    private static final Pin COMPLETE_INTEGER_INDEX = new Pin(37639, "3b7ee50178b56e95424bdb9ef2c20526b1a1e1460085d65b15e21e73e0514c87");
    private static final String INTEGER_PARSER = "META-INF/ceylon-fenix/" + IntegerParserRuntimeProduct.BINDINGS;
    private static final Pin INTEGER_PARSER_INDEX = new Pin(36913, "cca36464505a39d0abb16c50ec86bc881c42fd29e8b544952a5586df32070e89");
    private static final String MIXED_FLOAT = "META-INF/ceylon-fenix/" + MixedFloatRuntimeProduct.BINDINGS;
    private static final Pin MIXED_FLOAT_INDEX = new Pin(36574, "9ef9bd94dff0b38dd76434a6bfe2fa0337ed981be93e93d7aac4988f1fa41a99");
    private static final String CHECKED_NUMERIC_RECORD = "META-INF/ceylon-fenix/" + CheckedNumericRuntimeProduct.BINDINGS;
    private static final Pin CHECKED_NUMERIC_INDEX = new Pin(35457, "b19366f119107fef223f9c20dbd18cb690173a74d29593489e922049bff34070");
    private static final String CHECKED_ORDERING_RECORD = "META-INF/ceylon-fenix/" + CheckedOrderingRuntimeProduct.BINDINGS;
    private static final Pin CHECKED_ORDERING_INDEX = new Pin(34327, "8e007680aeea21e4d896133ff8f5bc2680b6d138092898116c209a215a29ed97");
    private static final String COMPLETE_WRAPPERS_RECORD = "META-INF/ceylon-fenix/" + PrimitiveIterableRuntimeProduct.OWNERS;
    private static final Pin COMPLETE_WRAPPERS_INDEX =
            new Pin(34212, "b082c7b5dac74a19092cbf639b514d06676e08b949a27a7f2cfd150b529784fc");
    private static final String CHECKED_ANNOTATION_RECORD = "META-INF/ceylon-fenix/" + CheckedEmissionRuntimeProduct.ANNOTATION_BINDINGS;
    private static final Pin CHECKED_ANNOTATION_INDEX =
            new Pin(30259, "e8df76a0dd9c505279a8f0f503c4407ae9440987a59dce326b3e57e2f7e29aa5");
    private static final String CEYLON_VIEWS_RECORD = "META-INF/ceylon-fenix/" + PrimitiveArrayRuntimeProduct.CEYLON_VIEW_BINDINGS;
    private static final Pin CEYLON_VIEWS_INDEX =
            new Pin(29322, "01b728a18a4ce9652010e4b9435a7627081d4e196898f8114a6513de493b2b82");

    private static Map<String, Pin> indexedPins(byte[] bytes, Pin pin, String product) throws IOException {
        if (bytes.length != pin.size() || !digest(bytes).equals(pin.sha256()))
            throw new IOException(product + " entry index fingerprint mismatch");
        var pins = new TreeMap<String, Pin>();
        for (var line : new String(bytes, java.nio.charset.StandardCharsets.UTF_8).lines().skip(1).toList()) {
            var row = line.split("\\t", -1);
            pins.put(row[0], new Pin(Integer.parseInt(row[1]), row[2]));
        }
        pins.put(ENTRY_INDEX, pin);
        return pins;
    }

    private static Map<String, Pin> indexedPins(JarFile archive, Pin pin, String product) throws IOException {
        var index = archive.getJarEntry(ENTRY_INDEX);
        if (index == null || index.isDirectory() || index.getSize() != pin.size())
            throw new IOException(product + " entry index fingerprint mismatch");
        try (var input = archive.getInputStream(index)) {
            return indexedPins(input.readNBytes(pin.size() + 1), pin, product);
        }
    }

    static void verifyInternalMapPayload(Path classes) throws IOException {
        var index = Files.readAllBytes(classes.resolve(ENTRY_INDEX));
        var pin = Files.isRegularFile(classes.resolve(CallableSequenceProduct.VARIADIC_RECORD)) ? VARIADIC_SEQUENCES_INDEX
                : Files.isRegularFile(classes.resolve(CallableSequenceProduct.RECORD)) ? CALLABLE_SEQUENCES_INDEX
                : Files.isRegularFile(classes.resolve(PublicRangeProduct.RECORD)) ? PUBLIC_RANGES_INDEX
                : Files.isRegularFile(classes.resolve(IterableMaterializationProduct.RECORD)) ? ITERABLE_MATERIALIZATION_INDEX
                : Files.isRegularFile(classes.resolve(IterableTableProduct.RECORD)) ? ITERABLE_TABLES_INDEX
                : Files.isRegularFile(classes.resolve(IterableAccumulatorProduct.RECORD)) ? ITERABLE_ACCUMULATORS_INDEX
                : Files.isRegularFile(classes.resolve(IterableNestedProduct.RECORD)) ? ITERABLE_NESTED_INDEX
                : Files.isRegularFile(classes.resolve(IterableViewProduct.RECORD)) ? ITERABLE_VIEW_INDEX
                : Files.isRegularFile(classes.resolve(IterablePredicateProduct.RECORD)) ? ITERABLE_PREDICATE_INDEX
                : Files.isRegularFile(classes.resolve(NativeThrowableProduct.RECORD)) ? NATIVE_THROWABLE_INDEX
                : Files.isRegularFile(classes.resolve(SearchableListRangesProduct.RECORD)) ? SEARCHABLE_LIST_RANGES_INDEX
                : Files.isRegularFile(classes.resolve(SearchableListRuntimeProduct.RECORD)) ? SEARCHABLE_LIST_INDEX
                : Files.isRegularFile(classes.resolve(CorrespondenceCompanionProduct.RECORD)) ? CORRESPONDENCE_COMPANION_INDEX
                : Files.isRegularFile(classes.resolve(IterableCompanionProduct.RECORD)) ? ITERABLE_COMPANION_INDEX
                : Files.isRegularFile(classes.resolve(IterableEnumerationProduct.RECORD)) ? ITERABLE_ENUMERATIONS_INDEX
                : Files.isRegularFile(classes.resolve(OpenNominalProduct.RECORD)) ? OPEN_NOMINAL_INDEX
                : Files.isRegularFile(classes.resolve(IterableLoopsProduct.RECORD)) ? ITERABLE_LOOPS_INDEX
                : Files.isRegularFile(classes.resolve(AppliedClassProduct.RECORD)) ? APPLIED_CLASS_INDEX
                : Files.isRegularFile(classes.resolve(AppliedInterfaceProduct.RECORD)) ? APPLIED_INTERFACE_INDEX
                : Files.isRegularFile(classes.resolve(MapItemsRuntimeProduct.RECORD)) ? MAP_ITEMS_INDEX
                : Files.isRegularFile(classes.resolve(TypeParameterMapsProduct.RECORD)) ? TYPE_PARAMETER_MAPS_INDEX
                : Files.isRegularFile(classes.resolve(DeclarationContainersProduct.RECORD)) ? DECLARATION_CONTAINERS_INDEX
                : Files.isRegularFile(classes.resolve(KeyViewsRuntimeProduct.RECORD)) ? KEY_VIEWS_INDEX
                : Files.isRegularFile(classes.resolve(SummaryRuntimeProduct.RECORD)) ? SUMMARY_MAP_INDEX : INTERNAL_MAP_INDEX;
        verifyPayload(classes, indexedPins(index, pin, "Registered InternalMap runtime"), Set.of());
    }

    static void verifyEntryTuplePayload(Path classes) throws IOException {
        var index = Files.readAllBytes(classes.resolve(ENTRY_INDEX));
        verifyPayload(classes, indexedPins(index, RUNTIME_ENTRY_TUPLE_INDEX, "Entry and Tuple metamodel runtime"), Set.of());
    }

    static void verifyRuntimeModelPayload(Path classes, boolean typeMetamodel) throws IOException {
        var index = Files.readAllBytes(classes.resolve(ENTRY_INDEX));
        verifyPayload(classes, indexedPins(index, typeMetamodel ? RUNTIME_TYPE_METAMODEL_INDEX : RUNTIME_BINARY_INDEX,
                typeMetamodel ? "Type metamodel runtime" : "Binary runtime descriptors"), Set.of());
    }

    static void verifyEveryPairPayload(Path classes) throws IOException {
        verifyPayload(classes, EVERY_PAIR_PINS, Set.of());
    }

    static void verifyStringPayload(Path classes) throws IOException {
        verifyPayload(classes, STRING_PINS, Set.of());
    }

    static void verifyCompleteIntegerPayload(Path classes) throws IOException {
        var index = Files.readAllBytes(classes.resolve(ENTRY_INDEX));
        verifyPayload(classes, indexedPins(index, COMPLETE_INTEGER_INDEX, "Mixed complete Integer"), Set.of());
    }

    static void verifyEmptySequencePayload(Path classes) throws IOException {
        verifyPayload(classes, EMPTY_SEQUENCE_PINS, Set.of());
    }

    static void verifyComparisonPayload(Path classes, Set<String> additions) throws IOException {
        var expected = new TreeMap<>(COMPARISON_PINS);
        expected.keySet().removeIf(name -> name.startsWith("META-INF/ceylon-fenix/"));
        verifyPayload(classes, expected, additions);
    }

    private static void verifyPayload(Path classes, Map<String, Pin> expected, Set<String> additions) throws IOException {
        var names = new TreeSet<>(expected.keySet());
        names.addAll(additions);
        try (var paths = Files.walk(classes)) {
            var actual = new TreeSet<String>();
            for (var file : paths.filter(Files::isRegularFile).toList())
                actual.add(classes.relativize(file).toString().replace(java.io.File.separatorChar, '/'));
            if (!actual.equals(names))
                throw new IllegalStateException("Unexpected language runtime payload: " + actual);
        }
        for (var entry : expected.entrySet()) {
            var bytes = Files.readAllBytes(classes.resolve(entry.getKey()));
            var pin = entry.getValue();
            if (bytes.length != pin.size() || !digest(bytes).equals(pin.sha256()))
                throw new IllegalStateException("Language runtime payload fingerprint mismatch: " + entry.getKey());
        }
    }

    static LanguageRuntime prepare(Path supplied, PreparedJavaDependencies dependencies) throws IOException {
        var entries = new TreeMap<String, byte[]>();
        try {
            var path = supplied.toRealPath();
            if (!Files.isRegularFile(path) || !path.toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                throw invalid(supplied, "expected a regular .jar");
            // The staged upstream archive predates Fenix's entry index.
            int upstreamArchiveSize = 1_879_329;
            if (Files.size(path) == upstreamArchiveSize) try (var stream = Files.newInputStream(path)) {
                var upstream = stream.readNBytes(upstreamArchiveSize + 1);
                if (digest(upstream).equals(UPSTREAM_LANGUAGE_SHA))
                    return prepareUpstream(upstream, dependencies, supplied);
            }
            try (var jar = new JarFile(path.toFile(), false)) {
                // A binding record can distinguish products built from the same pinned sources.
                // Every entry, including the binding record and provenance, is checked below.
                var provenance = jar.getJarEntry(PROVENANCE);
                var size = provenance == null ? -1 : provenance.getSize();
                boolean completeInteger = jar.getJarEntry(COMPLETE_INTEGER) != null;
                boolean entryTuple = jar.getJarEntry(EntryTupleMetamodelProduct.RECORD) != null;
                var pins = jar.getJarEntry(CallableSequenceProduct.VARIADIC_RECORD) != null
                        ? indexedPins(jar, VARIADIC_SEQUENCES_INDEX, "Registered variadic argument sequences")
                        : jar.getJarEntry(CallableSequenceProduct.RECORD) != null
                        ? indexedPins(jar, CALLABLE_SEQUENCES_INDEX, "Registered callable argument sequences")
                        : jar.getJarEntry(PublicRangeProduct.RECORD) != null
                        ? indexedPins(jar, PUBLIC_RANGES_INDEX, "Registered public ranges")
                        : jar.getJarEntry(IterableMaterializationProduct.RECORD) != null
                        ? indexedPins(jar, ITERABLE_MATERIALIZATION_INDEX, "Registered Iterable materialization")
                        : jar.getJarEntry(IterableTableProduct.RECORD) != null
                        ? indexedPins(jar, ITERABLE_TABLES_INDEX, "Registered Iterable tables")
                        : jar.getJarEntry(IterableAccumulatorProduct.RECORD) != null
                        ? indexedPins(jar, ITERABLE_ACCUMULATORS_INDEX, "Registered Iterable accumulators")
                        : jar.getJarEntry(IterableNestedProduct.RECORD) != null
                        ? indexedPins(jar, ITERABLE_NESTED_INDEX, "Registered nested Iterable")
                        : jar.getJarEntry(IterableViewProduct.RECORD) != null
                        ? indexedPins(jar, ITERABLE_VIEW_INDEX, "Registered Iterable views")
                        : jar.getJarEntry(IterablePredicateProduct.RECORD) != null
                        ? indexedPins(jar, ITERABLE_PREDICATE_INDEX, "Registered Iterable predicate streams")
                        : jar.getJarEntry(NativeThrowableProduct.RECORD) != null
                        ? indexedPins(jar, NATIVE_THROWABLE_INDEX, "Registered native throwables")
                        : jar.getJarEntry(SearchableListRangesProduct.RECORD) != null
                        ? indexedPins(jar, SEARCHABLE_LIST_RANGES_INDEX, "Registered SearchableList inclusion ranges")
                        : jar.getJarEntry(SearchableListRuntimeProduct.RECORD) != null
                        ? indexedPins(jar, SEARCHABLE_LIST_INDEX, "Registered SearchableList runtime")
                        : jar.getJarEntry(CorrespondenceCompanionProduct.RECORD) != null
                        ? indexedPins(jar, CORRESPONDENCE_COMPANION_INDEX, "Registered Correspondence companion runtime")
                        : jar.getJarEntry(IterableCompanionProduct.RECORD) != null
                        ? indexedPins(jar, ITERABLE_COMPANION_INDEX, "Registered Iterable companion runtime")
                        : jar.getJarEntry(IterableEnumerationProduct.RECORD) != null
                        ? indexedPins(jar, ITERABLE_ENUMERATIONS_INDEX, "Registered Iterable enumerations runtime")
                        : jar.getJarEntry(OpenNominalProduct.RECORD) != null
                        ? indexedPins(jar, OPEN_NOMINAL_INDEX, "Registered open nominal runtime")
                        : jar.getJarEntry(IterableLoopsProduct.RECORD) != null
                        ? indexedPins(jar, ITERABLE_LOOPS_INDEX, "Registered Iterable loops runtime")
                        : jar.getJarEntry(AppliedClassProduct.RECORD) != null
                        ? indexedPins(jar, APPLIED_CLASS_INDEX, "Registered applied class runtime")
                        : jar.getJarEntry(AppliedInterfaceProduct.RECORD) != null
                        ? indexedPins(jar, APPLIED_INTERFACE_INDEX, "Registered applied interface runtime")
                        : jar.getJarEntry(MapItemsRuntimeProduct.RECORD) != null
                        ? indexedPins(jar, MAP_ITEMS_INDEX, "Registered map items runtime")
                        : jar.getJarEntry(TypeParameterMapsProduct.RECORD) != null
                        ? indexedPins(jar, TYPE_PARAMETER_MAPS_INDEX, "Registered type parameter maps runtime")
                        : jar.getJarEntry(DeclarationContainersProduct.RECORD) != null
                        ? indexedPins(jar, DECLARATION_CONTAINERS_INDEX, "Registered declaration containers runtime")
                        : jar.getJarEntry(KeyViewsRuntimeProduct.RECORD) != null
                        ? indexedPins(jar, KEY_VIEWS_INDEX, "Registered key views runtime")
                        : jar.getJarEntry(SummaryRuntimeProduct.RECORD) != null
                        ? indexedPins(jar, SUMMARY_MAP_INDEX, "Registered Summary Map runtime")
                        : jar.getJarEntry(InternalMapRuntimeProduct.RECORD) != null
                        ? indexedPins(jar, INTERNAL_MAP_INDEX, "Registered InternalMap runtime")
                        : completeInteger && entryTuple
                        ? indexedPins(jar, REGISTERED_MIXED_INDEX, "Registered mixed runtime")
                        : completeInteger ? indexedPins(jar, COMPLETE_INTEGER_INDEX, "Mixed complete Integer")
                        : jar.getJarEntry(INTEGER_PARSER) != null
                        ? indexedPins(jar, INTEGER_PARSER_INDEX, "Checked Integer parser")
                        : jar.getJarEntry(MIXED_FLOAT) != null
                        ? indexedPins(jar, MIXED_FLOAT_INDEX, "Mixed complete Float")
                        : jar.getJarEntry(CHECKED_NUMERIC_RECORD) != null
                        ? indexedPins(jar, CHECKED_NUMERIC_INDEX, "Checked numeric")
                        : jar.getJarEntry(CHECKED_ORDERING_RECORD) != null
                        ? indexedPins(jar, CHECKED_ORDERING_INDEX, "Checked ordering")
                        : jar.getJarEntry(COMPLETE_WRAPPERS_RECORD) != null
                        ? indexedPins(jar, COMPLETE_WRAPPERS_INDEX, "Complete primitive wrappers")
                        : jar.getJarEntry(CHECKED_ANNOTATION_RECORD) != null
                        ? indexedPins(jar, CHECKED_ANNOTATION_INDEX, "Selected annotation protocols")
                        : jar.getJarEntry(CEYLON_VIEWS_RECORD) != null
                        ? indexedPins(jar, CEYLON_VIEWS_INDEX, "Selected Ceylon views")
                        : entryTuple
                        ? indexedPins(jar, RUNTIME_ENTRY_TUPLE_INDEX, "Entry and Tuple metamodel runtime")
                        : jar.getJarEntry(TypeMetamodelProduct.RECORD) != null
                        ? indexedPins(jar, RUNTIME_TYPE_METAMODEL_INDEX, "Type metamodel runtime")
                        : jar.getJarEntry(BinaryDescriptorProduct.RECORD) != null
                        ? indexedPins(jar, RUNTIME_BINARY_INDEX, "Binary runtime descriptors")
                        : jar.getJarEntry(RuntimeModelProduct.BINDING) != null
                        ? indexedPins(jar, jar.getJarEntry(NominalModelBindings.RECORD) == null
                                ? RUNTIME_MODEL_INDEX : RUNTIME_NOMINAL_INDEX, "Runtime model")
                        : jar.getJarEntry(COMPLETE_FLOAT_OWNER) != null ? completeFloatArchivePins(jar)
                        : jar.getJarEntry(FLOAT_NATIVE_EXTREMA) != null ? FLOAT_NATIVE_EXTREMA_PINS
                        : jar.getJarEntry(FLOAT_NATIVE_AGGREGATES) != null ? FLOAT_NATIVE_AGGREGATES_PINS
                        : jar.getJarEntry(FLOAT_ARRAY_OPERATIONS) != null ? FLOAT_ARRAY_OPERATIONS_PINS
                        : jar.getJarEntry(FLOAT_ARRAY_RECORD) != null ? FLOAT_ARRAY_PINS
                        : jar.getJarEntry(FLOAT_INDEXED_RECORD) != null ? FLOAT_INDEXED_PINS
                        : jar.getJarEntry(FLOAT_FORMAT_RECORD) != null ? FLOAT_FORMAT_PINS
                        : jar.getJarEntry(FLOAT_FORMAT_HELPERS_RECORD) != null ? FLOAT_FORMAT_HELPERS_PINS
                        : jar.getJarEntry(STRING_BUILDER_RECORD) != null ? STRING_BUILDER_PINS
                        : jar.getJarEntry(FLOAT_PARSE_RECORD) != null ? FLOAT_PARSE_PINS
                        : jar.getJarEntry(FLOAT_PARSER_RECORD) != null ? FLOAT_PARSER_PINS
                        : jar.getJarEntry(FLOAT_PARSE_RESULT_RECORD) != null ? FLOAT_PARSE_RESULT_PINS
                        : jar.getJarEntry(FLOAT_EXTREMA_RECORD) != null ? FLOAT_EXTREMA_PINS
                        : jar.getJarEntry(FLOAT_DIRECT_RECORD) != null ? FLOAT_DIRECT_PINS
                        : jar.getJarEntry(FLOAT_PAIR_RECORD) != null ? FLOAT_PAIR_PINS
                        : jar.getJarEntry(FLOAT_AGGREGATES_RECORD) != null ? FLOAT_AGGREGATES_PINS
                        : jar.getJarEntry(FLOAT_PROTOCOLS_RECORD) != null ? FLOAT_PROTOCOLS_PINS
                        : jar.getJarEntry(NUMBER_PROTOCOLS_RECORD) != null ? NUMBER_PROTOCOLS_PINS
                        : jar.getJarEntry(BYTE_SINGLETON_RECORD) != null ? BYTE_SINGLETON_PINS
                        : jar.getJarEntry(BOXED_BYTE_RECORD) != null ? BOXED_BYTE_PINS
                        : jar.getJarEntry(BINARY_RECORD) != null ? BINARY_PINS
                        : jar.getJarEntry(ADDITIVE_RECORD) != null ? ADDITIVE_PINS
                        : jar.getJarEntry(FLOAT_SINGLETON_RECORD) != null ? FLOAT_SINGLETON_PINS
                        : jar.getJarEntry(LanguageDescriptorRecord.PATH) != null
                        ? (jar.getJarEntry(classEntry(FLOAT)) != null ? BOXED_FLOAT_PINS : MODULE_DESCRIPTORS_PINS)
                        : jar.getJarEntry(LIST_PREFIX_RECORD) != null ? LIST_PREFIX_PINS
                        : jar.getJarEntry(EVERY_PAIR_RECORD) != null ? EVERY_PAIR_PINS
                        : jar.getJarEntry(SELECTED_PRIMITIVE_VIEWS_RECORD) != null ? SELECTED_PRIMITIVE_VIEWS_PINS
                        : jar.getJarEntry(SELECTED_STREAM_BODIES_RECORD) != null ? SELECTED_STREAM_BODIES_PINS
                        : jar.getJarEntry(SELECTED_NATIVE_METADATA_RECORD) != null ? SELECTED_NATIVE_METADATA_PINS
                        : jar.getJarEntry(SELECTED_GENERIC_INTERFACES_RECORD) != null ? SELECTED_GENERIC_INTERFACES_PINS
                        : jar.getJarEntry(SELECTED_NATIVE_HELPERS_RECORD) != null ? SELECTED_NATIVE_HELPERS_PINS
                        : jar.getJarEntry(SELECTED_CHECKED_EMISSION_RECORD) != null ? SELECTED_CHECKED_EMISSION_PINS
                        : jar.getJarEntry(SELECTED_SERIALIZATION_RECORD) != null ? SELECTED_SERIALIZATION_PINS
                        : jar.getJarEntry(SELECTED_PRIMITIVE_ARRAY_RECORD) != null ? SELECTED_PRIMITIVE_ARRAY_PINS
                        : jar.getJarEntry(SELECTED_OPERATING_SYSTEM_RECORD) != null ? SELECTED_OPERATING_SYSTEM_PINS
                        : jar.getJarEntry(SELECTED_SEQUENCE_SPANS_RECORD) != null ? SELECTED_SEQUENCE_SPANS_PINS
                        : jar.getJarEntry(SELECTED_ARRAY_SEQUENCE_SLICES_RECORD) != null ? SELECTED_ARRAY_SEQUENCE_SLICES_PINS
                        : jar.getJarEntry(SELECTED_ITERABLE_COLLECT_RECORD) != null ? SELECTED_ITERABLE_COLLECT_PINS
                        : jar.getJarEntry(SELECTED_ITERABLE_SEQUENCE_RECORD) != null ? SELECTED_ITERABLE_SEQUENCE_PINS
                        : jar.getJarEntry(SELECTED_SEQUENCE_RECORD) != null ? SELECTED_SEQUENCE_PINS
                        : jar.getJarEntry(SELECTED_ARRAY_RECORD) != null ? SELECTED_ARRAY_PINS
                        : jar.getJarEntry(CATEGORY_RECORD) != null ? SELECTED_STRING_PINS
                        : jar.getJarEntry(STRING_RECORD) != null ? STRING_PINS
                        : jar.getJarEntry(ITERABLE_MAP_RECORD) != null ? ITERABLE_MAP_PINS
                        : jar.getJarEntry(SINGLETON_MAP_RECORD) != null ? SINGLETON_MAP_PINS
                        : size == FIXED_UNARY_CALLABLE_PROVENANCE.size() ? FIXED_UNARY_CALLABLE_PINS
                        : size == OPTIONAL_SINGLETON_PROVENANCE.size() ? OPTIONAL_SINGLETON_PINS
                        : size == SINGLETON_PROVENANCE.size() ? SINGLETON_PINS
                        : size == EMPTY_OR_SINGLETON_PROVENANCE.size() ? EMPTY_OR_SINGLETON_PINS
                        : size == TUPLE_PROVENANCE.size() ? TUPLE_PINS
                        : size == EMPTY_SEQUENCE_PROVENANCE.size() ? EMPTY_SEQUENCE_PINS
                        : size == CHARACTER_PROVENANCE.size() ? CHARACTER_PINS
                        : size == NOMINAL_PROVENANCE.size() ? NOMINAL_PINS
                        : size == RUNTIME_OBJECTS_PROVENANCE.size() ? RUNTIME_OBJECTS_PINS
                        : size == ITERATOR_PROVENANCE.size() ? ITERATOR_PINS
                        : size == JVM_LEAVES_PROVENANCE.size() ? JVM_LEAVES_PINS
                        : size == ORDERING_PROVENANCE.size() ? ORDERING_PINS
                        : size == COMPARISON_PROVENANCE.size() ? COMPARISON_PINS
                        : size == BOXED_PROVENANCE.size() ? BOXED_PINS : ORIGINAL_PINS;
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
        byte[] iterable = null;
        // Index the same bytes that were verified, independent of subsequent path changes.
        try (var zip = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(archive))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                var name = entry.getName();
                if (!name.endsWith(".class")) continue;
                dependencies.rejectBinaryCollision(name.substring(0, name.length() - 6).replace('/', '.'),
                        "language runtime binary");
                owners.add(name);
                if (name.equals(classEntry(ITERABLE))) iterable = zip.readAllBytes();
            }
        }
        if (iterable == null) throw invalid(supplied, "missing upstream Iterable JVM metadata");
        return new LanguageRuntime(Map.of(), new UpstreamArchive(archive, Set.copyOf(owners), iterable));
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
        if (upstreamArchive != null) return Files.write(jar, upstreamArchive.bytes());
        try (var stream = new BufferedOutputStream(Files.newOutputStream(jar));
             var output = new JarOutputStream(stream)) {
            // This normalized classpath copy is private to javac. The verified entries do not need recompression.
            output.setLevel(Deflater.NO_COMPRESSION);
            for (var entry : entries.entrySet()) {
                output.putNextEntry(new JarEntry(entry.getKey()));
                output.write(entry.getValue());
                output.closeEntry();
            }
        }
        return jar;
    }

    boolean owns(String binaryName) {
        var path = classEntry(binaryName);
        return upstreamArchive == null ? entries.containsKey(path) : upstreamArchive.classEntries().contains(path);
    }

    boolean isUpstream() { return upstreamArchive != null; }

    ReifiedIterableMembers reifiedIterableMembers() {
        return new ReifiedIterableMembers(isUpstream() ? upstreamArchive.iterable() : checkedClassEntry(ITERABLE));
    }

    record RegistrationIndex(int size, String sha256) {}

    Optional<RegistrationIndex> registrationIndex() {
        if (!entries.containsKey(LanguageDescriptorRecord.PATH)) return Optional.empty();
        var index = entries.get(ENTRY_INDEX);
        return Optional.of(new RegistrationIndex(index.length, digest(index)));
    }

    boolean hasFloatSingleton() {
        return entries.containsKey(FLOAT_SINGLETON_RECORD);
    }

    boolean hasByteSingleton() {
        return entries.containsKey(BYTE_SINGLETON_RECORD);
    }

    boolean hasAdditiveProtocols() {
        return entries.containsKey(ADDITIVE_RECORD);
    }

    boolean hasCompleteInteger() { return entries.containsKey(COMPLETE_INTEGER); }
    boolean hasIntegerParser() { return entries.containsKey(INTEGER_PARSER); }

    boolean hasInternalMap() { return entries.containsKey(InternalMapRuntimeProduct.RECORD); }
    boolean hasTypeParameterMaps() { return entries.containsKey(TypeParameterMapsProduct.RECORD); }
    boolean hasMapItems() { return entries.containsKey(MapItemsRuntimeProduct.RECORD); }
    boolean hasAppliedInterface() { return entries.containsKey(AppliedInterfaceProduct.RECORD); }
    boolean hasOpenNominal() { return entries.containsKey(OpenNominalProduct.RECORD); }
    boolean hasIterableLoops() { return entries.containsKey(IterableLoopsProduct.RECORD); }
    boolean hasIterableEnumerations() { return entries.containsKey(IterableEnumerationProduct.RECORD); }
    boolean hasIterableCompanion() { return entries.containsKey(IterableCompanionProduct.RECORD); }
    boolean hasNativeThrowables() { return entries.containsKey(NativeThrowableProduct.RECORD); }
    boolean hasIterablePredicates() { return entries.containsKey(IterablePredicateProduct.RECORD); }
    boolean hasIterableViews() { return entries.containsKey(IterableViewProduct.RECORD); }
    boolean hasIterableNested() { return entries.containsKey(IterableNestedProduct.RECORD); }
    boolean hasIterableAccumulators() { return entries.containsKey(IterableAccumulatorProduct.RECORD); }
    boolean hasIterableTables() { return entries.containsKey(IterableTableProduct.RECORD); }
    boolean hasIterableMaterialization() { return entries.containsKey(IterableMaterializationProduct.RECORD); }
    boolean hasPublicRanges() { return entries.containsKey(PublicRangeProduct.RECORD); }
    boolean hasCallableSequences() { return entries.containsKey(CallableSequenceProduct.RECORD); }
    boolean hasVariadicSequences() { return entries.containsKey(CallableSequenceProduct.VARIADIC_RECORD); }
    boolean hasSearchableListRanges() { return entries.containsKey(SearchableListRangesProduct.RECORD); }
    boolean hasSearchableList() { return entries.containsKey(SearchableListRuntimeProduct.RECORD); }
    boolean hasCorrespondenceCompanion() { return entries.containsKey(CorrespondenceCompanionProduct.RECORD); }
    boolean hasAppliedClass() { return entries.containsKey(AppliedClassProduct.RECORD); }
    boolean hasDeclarationContainers() { return entries.containsKey(DeclarationContainersProduct.RECORD); }
    boolean hasKeyViews() { return entries.containsKey(KeyViewsRuntimeProduct.RECORD); }
    boolean hasSummary() { return entries.containsKey(SummaryRuntimeProduct.RECORD); }

    boolean hasListPrefix() { return entries.containsKey(LIST_PREFIX_RECORD); }

    boolean hasEntryTupleMetamodel() { return entries.containsKey(EntryTupleMetamodelProduct.RECORD); }
    boolean hasTypeMetamodel() { return entries.containsKey(TypeMetamodelProduct.RECORD); }

    boolean hasMixedFloat() { return entries.containsKey(MIXED_FLOAT); }
    boolean hasCheckedNumeric() { return entries.containsKey(CHECKED_NUMERIC_RECORD); }
    boolean hasCheckedOrdering() { return entries.containsKey(CHECKED_ORDERING_RECORD); }
    byte[] checkedBindingEntry(String filename) { return entries.get("META-INF/ceylon-fenix/" + filename); }
    byte[] checkedClassEntry(String owner) { return entries.get(owner.replace('.', '/') + ".class"); }
    boolean hasCompleteFloatOwner() { return entries.containsKey(COMPLETE_FLOAT_OWNER) || hasMixedFloat(); }
    boolean hasNativeFloatExtrema() { return entries.containsKey(FLOAT_NATIVE_EXTREMA) || hasMixedFloat(); }
    boolean hasNativeFloatAggregates() { return entries.containsKey(FLOAT_NATIVE_AGGREGATES) || hasMixedFloat(); }
    boolean hasFloatArrayOperations() { return entries.containsKey(FLOAT_ARRAY_OPERATIONS); }
    boolean hasFloatIndexed() { return entries.containsKey(FLOAT_INDEXED_RECORD) || hasMixedFloat(); }
    boolean hasFloatFormat() { return isUpstream() || entries.containsKey(FLOAT_FORMAT_RECORD) || hasMixedFloat(); }
    boolean hasFloatFormatHelpers() { return isUpstream() || owns(UpstreamSpans.OWNER); }

    boolean hasStringBuilder() { return isUpstream() || entries.containsKey(STRING_BUILDER_RECORD); }

    boolean hasFloatParse() { return entries.containsKey(FLOAT_PARSE_RECORD) || hasMixedFloat(); }

    boolean hasFloatParser() { return entries.containsKey(FLOAT_PARSER_RECORD) || hasMixedFloat(); }

    boolean hasFloatParseResult() {
        return entries.containsKey(FLOAT_PARSE_RESULT_RECORD) || hasMixedFloat();
    }

    boolean hasFloatExtrema() {
        return entries.containsKey(FLOAT_EXTREMA_RECORD) || hasNativeFloatExtrema();
    }

    boolean hasFloatDirect() {
        return entries.containsKey(FLOAT_DIRECT_RECORD) || hasMixedFloat();
    }

    boolean hasFloatPair() {
        return entries.containsKey(FLOAT_PAIR_RECORD) || hasMixedFloat();
    }

    boolean hasFloatAggregates() {
        return entries.containsKey(FLOAT_AGGREGATES_RECORD) || hasNativeFloatAggregates();
    }

    boolean hasFloatProtocols() {
        return entries.containsKey(FLOAT_PROTOCOLS_RECORD) || hasMixedFloat();
    }

    boolean hasNumberProtocols() {
        return entries.containsKey(NUMBER_PROTOCOLS_RECORD) || hasMixedFloat();
    }

    boolean hasBinaryProtocol() {
        return entries.containsKey(BINARY_RECORD);
    }

    boolean hasSingletonMap() {
        return entries.containsKey(SINGLETON_MAP_RECORD);
    }

    boolean hasIterableMap() {
        return entries.containsKey(ITERABLE_MAP_RECORD);
    }

    boolean hasIterableCollect() {
        return entries.containsKey(SELECTED_ITERABLE_COLLECT_RECORD);
    }

    boolean hasArraySequenceSlices() {
        return entries.containsKey(SELECTED_ARRAY_SEQUENCE_SLICES_RECORD);
    }

    boolean hasSequenceSpans() {
        return entries.containsKey(SELECTED_SEQUENCE_SPANS_RECORD);
    }

    static boolean standaloneSingleton(String binding) {
        return SINGLETON.equals(binding) || COMPARISON_CASES.contains(binding) || RUNTIME_SINGLETONS.contains(binding);
    }

    static boolean standaloneReference(String binding) {
        return FINISHED.equals(binding) || COMPARISON.equals(binding) || COMPARABLE.equals(binding)
                || NominalRuntimeProduct.FAILURE.equals(binding)
                || STRING.equals(binding) || STRING_BUILDER.equals(binding) || UpstreamSpans.OWNER.equals(binding) || CHARACTER.equals(binding) || ORDINAL.equals(binding) || ENUMERABLE.equals(binding)
                || LIST.equals(binding) || SEQUENTIAL.equals(binding) || EMPTY.equals(binding) || ITERATOR.equals(binding)
                || TUPLE.equals(binding) || SEQUENCE.equals(binding) || TYPE_DESCRIPTOR.equals(binding) || INTEGER.equals(binding)
                || PublicRangeProduct.RANGE.equals(binding)
                || SelectedSpanRuntimeProduct.OWNER.equals(binding)
                || SelectedSequenceRuntimeProduct.ARRAY_SEQUENCE.equals(binding) || SelectedSequenceRuntimeProduct.SLICE_INTERFACE.equals(binding)
                || SINGLETON_CLASS.equals(binding) || ITERABLE.equals(binding) || FLOAT.equals(binding)
                || BOOLEAN.equals(binding) || NULL.equals(binding)
                || EntryTupleMetamodelProduct.CLOSED_TYPE.binding().equals(binding)
                || EntryTupleMetamodelProduct.VARIANCE_TYPE.binding().equals(binding)
                || InternalMapRuntimeProduct.MAP_TYPE.equals(binding)
                || InternalMapRuntimeProduct.CORRESPONDENCE_TYPE.equals(binding)
                || InternalMapRuntimeProduct.COLLECTION_TYPE.equals(binding)
                || KeyViewsRuntimeProduct.SET.equals(binding) || KeyViewsRuntimeProduct.CATEGORY.equals(binding)
                || LinkedDeclarationContainers.standalone(binding) || LinkedTypeParameterMaps.standalone(binding)
                || LinkedAppliedInterface.standalone(binding) || LinkedAppliedClass.standalone(binding)
                || LinkedOpenNominal.standalone(binding)
                || EntryTupleMetamodelProduct.ENTRY_TYPE.binding().equals(binding)
                || SUMMABLE.equals(binding) || INVERTIBLE.equals(binding)
                || BINARY.equals(binding)
                || "ceylon.language.Multiplicable".equals(binding) || "ceylon.language.Numeric".equals(binding)
                || "ceylon.language.Integral".equals(binding) || "ceylon.language.Number".equals(binding) || "ceylon.language.Exponentiable".equals(binding)
                || BYTE.equals(binding)
                || standaloneSingleton(binding);
    }

    private static String classEntry(String binaryName) {
        return binaryName.replace('.', '/') + ".class";
    }
}
