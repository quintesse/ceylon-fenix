package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;
import java.util.jar.*;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedComparisonUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedEmptyOrSingleton;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNullRuntime;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedJvmLeaves;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageFunction;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedStreamUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedRuntimeObjects;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedOperatingSystem;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedInitializationError;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNominalRuntime;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedCharacterRuntime;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageDescriptors;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSlice;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedOrderingRuntime;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedArray;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedFloatParser;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedFormatHelpers;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedStringBuilder;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNativeNumbers;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNumericUnit;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSlice.AnnotationProjection;

/** Builds the pinned mixed-source language slice using only the staged compiler and JDK. */
public final class LanguageLibraryBuilder {
    private static final String REVISION = "060c4faecbcf0f334565832354683b4bb1d31e2c";
    private static final String METADATA = NativeSourceInventory.METADATA_PACKAGE_PATH;
    private static final String NUMERIC = "numeric/";
    private static final String RESOURCE_ROOT = "jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/";
    private static final String LICENSE_HASH = "cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30";
    private static final String RECORDS = "META-INF/ceylon-fenix/";
    private static final String ENTRY_RECORD = RECORDS + "library-entries.tsv";
    private static final String OMISSION_RECORD = RECORDS + "library-omissions.tsv";
    private enum Product { MINIMAL, BOXED_INTEGER, BOXED_COMPARISON, BOXED_ORDERING, JVM_LEAVES, ITERATOR, RUNTIME_OBJECTS, NOMINAL_DESCRIPTORS, CHARACTER, EMPTY_SEQUENCE, ONE_ELEMENT_TUPLE, EMPTY_OR_SINGLETON, SINGLETON, OPTIONAL_SINGLETON, FIXED_UNARY_CALLABLE, SINGLETON_MAP, ITERABLE_MAP, STRING, EVERY_PAIR, LIST_PREFIX, MODULE_DESCRIPTORS, BOXED_FLOAT, FLOAT_SINGLETON, ADDITIVE_PROTOCOLS, BINARY_PROTOCOL, BOXED_BYTE, BYTE_SINGLETON, NUMBER_PROTOCOLS, FLOAT_PROTOCOLS, FLOAT_AGGREGATES, FLOAT_PAIR_EXTREMA, FLOAT_DIRECT, FLOAT_STREAM_EXTREMA, FLOAT_PARSE_RESULT, FLOAT_PARSER_INPUTS, FLOAT_PARSE, STRING_BUILDER, FLOAT_FORMAT_HELPERS, FLOAT_FORMAT, FLOAT_INDEXED, FLOAT_ARRAY, FLOAT_ARRAY_OPERATIONS, FLOAT_NATIVE_AGGREGATES, FLOAT_NATIVE_EXTREMA, COMPLETE_FLOAT_OWNER }
    private record Pin(String resource, String upstream, String digest) {}
    private static final Pin FLOAT_DECLARATION = VerifiedNativeNumbers.PINS.stream()
            .filter(pin -> pin.name().equals("Float")).findFirst()
            .map(pin -> new Pin(pin.source(), "language/src/ceylon/language/Float.ceylon", pin.sha256()))
            .orElseThrow();
    private static final Pin BYTE_NATIVE = languageNative("ceylon/language/Byte.java",
            "39171aadf7845649d3373334c06f6443323263cd9a34e3cc259ecaf120b01ce3");
    private static final Pin DEFAULTED = metadata("Defaulted",
            "203dd8e27c7acb5df7e4bc8793359f3483f0ef81435fd29bee55097776ebe722");
    private static final String PRIMITIVE_ARRAY_RESOURCE = PrimitiveArrayRuntimeProduct.DIRECTORY;
    private static final Pin PRIMITIVE_ARRAY_TEMPLATE = new Pin(PRIMITIVE_ARRAY_RESOURCE + PrimitiveArrayRuntimeProduct.TEMPLATE,
            PrimitiveArrayRuntimeProduct.TEMPLATE_UPSTREAM, PrimitiveArrayRuntimeProduct.TEMPLATE_SHA256);
    private static final Pin PRIMITIVE_ARRAY_FILTERS = new Pin(PRIMITIVE_ARRAY_RESOURCE + PrimitiveArrayRuntimeProduct.FILTERS,
            RESOURCE_ROOT + "library/" + PRIMITIVE_ARRAY_RESOURCE + PrimitiveArrayRuntimeProduct.FILTERS,
            PrimitiveArrayRuntimeProduct.FILTERS_SHA256);
    private static final Pin PRIMITIVE_ARRAY_NON_NULL = new Pin(PRIMITIVE_ARRAY_RESOURCE + PrimitiveArrayRuntimeProduct.NON_NULL,
            PrimitiveArrayRuntimeProduct.NON_NULL_UPSTREAM, PrimitiveArrayRuntimeProduct.NON_NULL_DIGEST);
    private static final Pin PRIMITIVE_ARRAY_EXCERPT = new Pin(PRIMITIVE_ARRAY_RESOURCE + PrimitiveArrayRuntimeProduct.UTIL_EXCERPT,
            RESOURCE_ROOT + "library/" + PRIMITIVE_ARRAY_RESOURCE + PrimitiveArrayRuntimeProduct.UTIL_EXCERPT,
            PrimitiveArrayRuntimeProduct.UTIL_EXCERPT_SHA256);
    private static final Pin RETHROW_UTIL_EXCERPT = new Pin(CheckedEmissionRuntimeProduct.UTIL_EXCERPT,
            RESOURCE_ROOT + "library/" + CheckedEmissionRuntimeProduct.UTIL_EXCERPT, CheckedEmissionRuntimeProduct.UTIL_EXCERPT_SHA256);
    private static final Pin NATIVE_SOURCE_CATALOG = new Pin(NativeSourceInventory.SOURCE,
            RESOURCE_ROOT + "library/" + NativeSourceInventory.SOURCE, NativeSourceInventory.SHA256);
    private static final List<Pin> DESCRIPTOR_METADATA = List.of(
            metadata("Module", "79730a2efcdcfa6dc4f6d89abc5b680bf1394a97084416590e6ba1b0e438e345"),
            metadata("Package", "67b2133cde9df5bd70db84c5c4fc9f30060a7f5dfea555049af0819985a92e08"),
            metadata("Import", "fafc36912a8e1d49b25c298de93cb782be7ace38343e37f7c42192ce59851e5b"));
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
    private static final String JAVAC_RUNTIME = "org/eclipse/ceylon/compiler/java/";
    private static final String DESCRIPTOR_SOURCE = JAVAC_RUNTIME + "runtime/model/TypeDescriptor.java";
    private static final Pin OPTIONAL_DESCRIPTOR_PIN = new Pin("optional/" + DESCRIPTOR_SOURCE, RESOURCE_ROOT + "library/optional/" + DESCRIPTOR_SOURCE,
            "53e77d9d0a429916e5475f241ef2f88826bbb4f07a53acecb0c30daebb247996");
    private static final Pin CALLABLE_DESCRIPTOR_PIN = new Pin("callable/" + DESCRIPTOR_SOURCE, RESOURCE_ROOT + "library/callable/" + DESCRIPTOR_SOURCE,
            "2fb9b73c39ee8be5884a0b4186dc671b7adefd410f1ce755e62d654310694161");
    static final String BINARY_CALLABLE_DESCRIPTOR_SOURCE = "binary-callable/" + DESCRIPTOR_SOURCE;
    private static final Pin BINARY_CALLABLE_DESCRIPTOR_PIN = new Pin(BINARY_CALLABLE_DESCRIPTOR_SOURCE,
            RESOURCE_ROOT + "library/binary-callable/" + DESCRIPTOR_SOURCE, "5fb2f13014ad8f0bc7695507da4d75b4a05194188897499df0ff1d9f472b0a80");
    private static final Pin FLOAT_EXTREMA_DESCRIPTOR_PIN = new Pin("float-stream-extrema/" + DESCRIPTOR_SOURCE,
            RESOURCE_ROOT + "library/float-stream-extrema/" + DESCRIPTOR_SOURCE, "96512c4ab2725cd298bb5901ad4a57e0f5c5fe66329eaf565193452a1dc097db");
    private static final String ABSTRACT_CALLABLE_SOURCE = JAVAC_RUNTIME + "language/AbstractCallable.java";
    private static final Pin ABSTRACT_CALLABLE_PIN = new Pin(ABSTRACT_CALLABLE_SOURCE, RESOURCE_ROOT + "library/" + ABSTRACT_CALLABLE_SOURCE,
            "9173f01baa692be3c611cab7429b43b3b00eb9e1ae49d7c8b1fd569db057e88f");
    private static final String UTIL_SOURCE = JAVAC_RUNTIME + "Util.java";
    private static final Pin FLOAT_PARSER_UTIL = new Pin("float-parser-inputs/" + UTIL_SOURCE,
            RESOURCE_ROOT + "library/float-parser-inputs/" + UTIL_SOURCE,
            "0ed8e4b94e6cc262b8d09d66a5f5deabdbbe2bae302a3880685df7d13f710cbf");
    private static final List<Pin> CHARACTER_PINS = List.of(
            languageNative("ceylon/language/Character.java", "c2726241836a40bf2a928f0569712bd6c65ffea887ac6082ddf12769d1fc0aad"),
            new Pin(UTIL_SOURCE, RESOURCE_ROOT + "library/" + UTIL_SOURCE,
                    "6c2ca25d55872a9026894ddcb57476f877210edf5fc00d69fc435fb8cd70b502"));
    private static final Pin ARRAY_NATIVE = languageNative(FloatArrayRuntimeProduct.SOURCE, FloatArrayRuntimeProduct.SHA256);
    private static final Pin SELECTED_INTEGER_NATIVE = languageNative("ceylon/language/Integer.java",
            "b18ddd9b572b01753899fd9d2728f787424302e1f3af54461592b8fd72b1d796");
    private static final Pin SELECTED_FLOAT_NATIVE = languageNative("ceylon/language/Float.java",
            FloatCompleteRuntimeProduct.SOURCE_DIGEST);
    private static final Pin ARRAY_CONSTRUCTOR_NAME = metadata("ConstructorName", FloatArrayRuntimeProduct.CONSTRUCTOR_METADATA_SHA256);
    private static final Pin STRING_PIN = languageNative(StringRuntimeProduct.SOURCE,
            "95764f1365d389cacf47850f8c0866e4fe52789ba238d64dd32d893792e14740");
    private static final Pin TUPLE_PIN = new Pin("ceylon/language/Tuple.java",
            RESOURCE_ROOT + "library/ceylon/language/Tuple.java",
            "a07af5dd3195d47629d53df254ef9d73d405b956e8b07ad272808fd286d98841");
    private static final List<Pin> EMPTY_SEQUENCE_PINS = List.of(
            languageNative("ceylon/language/Callable.java", "cccd5bb1f97f19da85c2fcd5babdfce024c8879f5614b9f95ef5b63539f748f9"),
            metadata("TypeParameter", "792d978fd6fa44e7b7d1e667a3f4aa276fee3719db72257b727f1b3c1969f36f"),
            metadata("TypeParameters", "1cab5454f45045f9f65f8aa86777ada38a607b98320f8c1bae1a29337bb8fe51"),
            metadata("Variance", "29dae379077539e605c5541922a6fb7f0103b2936540850238b361e69bf5dd92"));
    private static final List<Pin> NOMINAL_PINS = List.of(
            languageNative("ceylon/language/Boolean.java", "823ac45b6a25d637614bc2e3d112f69929f33bde12444be16d9508f243a42afa"),
            languageNative("ceylon/language/true_.java", "3f07830624750c3a832f6fb9a5f993dc238228981641d4366014e3b3e7afbc69"),
            languageNative("ceylon/language/false_.java", "768351f7cd4d314c24b7c8495d8a4b4189be9fa3184eceed55902d889be48502"),
            languageNative(JAVAC_RUNTIME + "language/AbstractIterator.java", "459600c9562d908c88c8bb85957da1d5c9010b9ab88151d44e843580d975801d"),
            languageNative(JAVAC_RUNTIME + "language/AbstractArrayIterator.java", "8ec52d7204eac53fb42a3204262e14d99815b30a61cd316f0c84334e4c72b3b9"),
            languageNative(JAVAC_RUNTIME + "runtime/model/ReifiedType.java", "fc0281752b11e9fe1be4466a81c4689cc9807ff10ef8d84b5f04b78876b066b4"),
            metadata("CaseTypes", "0e00ac61fc18ddaba20e187789c26be2ce45d62e91b54ec4fc2e5529010ebce8"),
            metadata("Class", "bf249116d80cb9ef0470180afc2749017a72406c6ba68faad74e5bac5e488b52"),
            metadata("SatisfiedTypes", "0f8c13749c170f521f1a144581fca65e82dba88697e3d3131ae266a9572f706e"),
            metadata("ValueType", "c7300fb779f919ce5ade9dddf234b092124407768b860dc25ad95c9ad1594769"),
            metadata("Object", "2e52aa7db6791a0c9295f44bd940e5bfef9862757e8c937897f3e475e545b985"),
            metadata("Transient", "1ebe1c040d98dfc1892b62ebee9b0f2f580ec81eff65eba8421eb9aa7e2fb76b"),
            new Pin(DESCRIPTOR_SOURCE, RESOURCE_ROOT + "library/" + DESCRIPTOR_SOURCE,
                    "12cd5124eb49e8c087cf52bc17c61ed81814c7fcfa1a23b02fb430aa4e1573e3"));

    private LanguageLibraryBuilder() {}

    public static void main(String[] args) {
        if (args.length > 0 && (args[0].equals("--selected-jvm-leaves") || args[0].equals("--selected-contextual")
                || args[0].equals("--selected-string-contains-every"))) {
            if (args.length != 3) {
                System.err.println("Usage: LanguageLibraryBuilder " + args[0] + " <source-export> <new-output-directory>");
                System.exit(2);
            }
            try {
                var export = Path.of(args[1]);
                var output = Path.of(args[2]);
                switch (args[0]) {
                    case "--selected-contextual" -> buildSelectedContextual(export, output);
                    case "--selected-string-contains-every" -> buildSelectedStringContainsEvery(export, output);
                    default -> buildSelectedJvmLeaves(export, output);
                }
            } catch (IOException | IllegalArgumentException | IllegalStateException failure) {
                System.err.println(failure.getMessage());
                System.exit(1);
            }
            return;
        }
        var product = args.length == 0 ? Product.MINIMAL : switch (args[0]) {
            case "--boxed-integer" -> Product.BOXED_INTEGER;
            case "--boxed-comparison" -> Product.BOXED_COMPARISON;
            case "--boxed-ordering" -> Product.BOXED_ORDERING;
            case "--jvm-leaves" -> Product.JVM_LEAVES;
            case "--iterator" -> Product.ITERATOR;
            case "--runtime-objects" -> Product.RUNTIME_OBJECTS;
            case "--nominal-descriptors" -> Product.NOMINAL_DESCRIPTORS;
            case "--character" -> Product.CHARACTER;
            case "--empty-sequence" -> Product.EMPTY_SEQUENCE;
            case "--one-element-tuple" -> Product.ONE_ELEMENT_TUPLE;
            case "--empty-or-singleton" -> Product.EMPTY_OR_SINGLETON;
            case "--singleton" -> Product.SINGLETON;
            case "--optional-singleton" -> Product.OPTIONAL_SINGLETON;
            case "--fixed-unary-callable" -> Product.FIXED_UNARY_CALLABLE;
            case "--singleton-map" -> Product.SINGLETON_MAP;
            case "--iterable-map" -> Product.ITERABLE_MAP;
            case "--string" -> Product.STRING;
            case "--every-pair" -> Product.EVERY_PAIR;
            case "--list-prefix" -> Product.LIST_PREFIX;
            case "--module-descriptors" -> Product.MODULE_DESCRIPTORS;
            case "--boxed-float" -> Product.BOXED_FLOAT;
            case "--float-singleton" -> Product.FLOAT_SINGLETON;
            case "--additive-protocols" -> Product.ADDITIVE_PROTOCOLS;
            case "--binary-protocol" -> Product.BINARY_PROTOCOL;
            case "--boxed-byte" -> Product.BOXED_BYTE;
            case "--byte-singleton" -> Product.BYTE_SINGLETON;
            case "--number-protocols" -> Product.NUMBER_PROTOCOLS;
            case "--float-protocols" -> Product.FLOAT_PROTOCOLS;
            case "--float-aggregates" -> Product.FLOAT_AGGREGATES;
            case "--float-pair-extrema" -> Product.FLOAT_PAIR_EXTREMA;
            case "--float-direct" -> Product.FLOAT_DIRECT;
            case "--float-stream-extrema" -> Product.FLOAT_STREAM_EXTREMA;
            case "--float-parse-result" -> Product.FLOAT_PARSE_RESULT;
            case "--float-parser-inputs" -> Product.FLOAT_PARSER_INPUTS;
            case "--float-parse" -> Product.FLOAT_PARSE;
            case "--string-builder" -> Product.STRING_BUILDER;
            case "--float-format-helpers" -> Product.FLOAT_FORMAT_HELPERS;
            case "--float-format" -> Product.FLOAT_FORMAT;
            case "--float-indexed" -> Product.FLOAT_INDEXED;
            case "--float-array" -> Product.FLOAT_ARRAY;
            case "--float-array-operations" -> Product.FLOAT_ARRAY_OPERATIONS;
            case "--float-native-aggregates" -> Product.FLOAT_NATIVE_AGGREGATES;
            case "--float-native-extrema" -> Product.FLOAT_NATIVE_EXTREMA;
            case "--complete-float-owner" -> Product.COMPLETE_FLOAT_OWNER;
            default -> Product.MINIMAL;
        };
        if (product == Product.MODULE_DESCRIPTORS && args.length == 3) {
            try {
                buildWithModuleDescriptors(Path.of(args[1]), Path.of(args[2]));
            } catch (IOException | IllegalArgumentException | IllegalStateException failure) {
                System.err.println(failure.getMessage());
                System.exit(1);
            }
            return;
        }
        int output = product == Product.MINIMAL ? 0 : 1;
        if (args.length != output + 1) {
            System.err.println("Usage: LanguageLibraryBuilder [--boxed-integer | --boxed-comparison | --boxed-ordering | --jvm-leaves | --iterator | --runtime-objects | --nominal-descriptors | --character | --empty-sequence | --one-element-tuple | --empty-or-singleton | --singleton | --optional-singleton | --fixed-unary-callable | --singleton-map | --iterable-map | --string | --every-pair | --list-prefix | --module-descriptors | --boxed-float | --float-singleton | --additive-protocols | --binary-protocol | --boxed-byte | --byte-singleton | --number-protocols | --float-protocols | --float-aggregates | --float-pair-extrema | --float-direct | --float-stream-extrema | --float-parse-result | --float-parser-inputs | --float-parse | --string-builder | --float-format-helpers | --float-format | --float-indexed | --float-array | --float-array-operations | --float-native-aggregates | --float-native-extrema | --complete-float-owner] <new-output.jar>");
            System.exit(2);
        }
        try {
            build(Path.of(args[output]), LanguageLibraryBuilder::resource, product);
        } catch (IOException | IllegalArgumentException | IllegalStateException failure) {
            System.err.println(failure.getMessage());
            System.exit(1);
        }
    }

    public static void build(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource);
    }

    /** Builds the slice with the additional primitive helpers and boxed Integer binding. */
    public static void buildWithBoxedInteger(Path outputJar) throws IOException {
        buildWithBoxedInteger(outputJar, LanguageLibraryBuilder::resource);
    }

    /** Extends the boxed Integer slice with the standalone original Comparison unit. */
    public static void buildWithBoxedComparison(Path outputJar) throws IOException {
        buildWithBoxedComparison(outputJar, LanguageLibraryBuilder::resource);
    }

    /** Extends the boxed Comparison slice with the original Comparable protocol and extrema. */
    public static void buildWithBoxedOrdering(Path outputJar) throws IOException {
        buildWithBoxedOrdering(outputJar, LanguageLibraryBuilder::resource);
    }

    /** Extends the ordering runtime with the original identityHash and infinity JVM bodies. */
    public static void buildWithJvmLeaves(Path outputJar) throws IOException {
        buildWithJvmLeaves(outputJar, LanguageLibraryBuilder::resource);
    }

    /** Publishes the mixed leaves JAR and selection report from an explicit pinned source export. */
    public static void buildSelectedJvmLeaves(Path sourceExport, Path outputDirectory) throws IOException {
        buildSelected(sourceExport, outputDirectory, Product.JVM_LEAVES);
    }

    /** Publishes Contextual and its callable and resource support from an explicit pinned source export. */
    public static void buildSelectedContextual(Path sourceExport, Path outputDirectory) throws IOException {
        buildSelected(sourceExport, outputDirectory, Product.FIXED_UNARY_CALLABLE);
    }

    /** Publishes the selected runtime with String, Category, native Array and checked List tail linkage. */
    public static void buildSelectedStringContainsEvery(Path sourceExport, Path outputDirectory) throws IOException {
        buildSelected(sourceExport, outputDirectory, Product.STRING);
    }

    private static void buildSelected(Path sourceExport, Path outputDirectory, Product support) throws IOException {
        buildSelected(sourceExport, outputDirectory, support, LanguageLibraryBuilder::resource);
    }

    static void buildSelectedStringContainsEvery(Path sourceExport, Path outputDirectory,
                                                 Function<String, InputStream> resources) throws IOException {
        buildSelected(sourceExport, outputDirectory, Product.STRING, resources);
    }

    private static void buildSelected(Path sourceExport, Path outputDirectory, Product support,
                                      Function<String, InputStream> resources) throws IOException {
        var catalog = support == Product.STRING ? selectedCatalog(resources) : null;
        var selection = verifySelection(sourceExport, catalog != null);
        var nativeInputs = catalog == null ? null : selectedNative(sourceExport, selection, catalog);
        build(outputDirectory, resources, support, selection, nativeInputs, null);
    }

    private static VerifiedLanguageSourceSet.Result verifySelection(Path sourceExport, boolean mixed) throws IOException {
        var selection = mixed ? VerifiedLanguageSourceSet.checkWithMixedFloat(sourceExport)
                : VerifiedLanguageSourceSet.check(sourceExport);
        if (!selection.successful()) throw new IOException("Cannot check pinned language source: "
                + selection.units().stream().flatMap(unit -> unit.diagnostics().stream())
                        .filter(diagnostic -> diagnostic.severity() == Diagnostic.Severity.ERROR).toList());
        return selection;
    }

    private record SelectedCatalog(List<PrimitiveArrayRuntimeProduct.Wrapper> wrappers, NativeSourceInventory inventory,
                                   Map<Pin, byte[]> admitted) {}

    private static SelectedCatalog selectedCatalog(Function<String, InputStream> resources) throws IOException {
        var wrappers = PrimitiveArrayRuntimeProduct.generate(
                readPinned(PRIMITIVE_ARRAY_TEMPLATE, resources), readPinned(PRIMITIVE_ARRAY_FILTERS, resources));
        var inventory = NativeSourceInventory.parse(readPinned(NATIVE_SOURCE_CATALOG, resources));
        var admitted = new LinkedHashMap<Pin, byte[]>();
        readCatalogInputs(inventory.admitted(), admitted, resources);
        readCatalogInputs(inventory.metadata(), admitted, resources);
        readCatalogInputs(inventory.metamodel(), admitted, resources);
        return new SelectedCatalog(wrappers, inventory, Collections.unmodifiableMap(admitted));
    }

    private static SelectedNative selectedNative(Path sourceExport, VerifiedLanguageSourceSet.Result selection,
                                                 SelectedCatalog catalog) throws IOException {
        catalog.inventory().verifyReuse(selection, catalog.wrappers());
        return new SelectedNative(readSelectedNative(sourceExport, selection, STRING_PIN),
                readSelectedNative(sourceExport, selection, ARRAY_NATIVE),
                readSelectedNative(sourceExport, selection, BYTE_NATIVE),
                readSelectedNative(sourceExport, selection, SELECTED_INTEGER_NATIVE),
                readSelectedNative(sourceExport, selection, SELECTED_FLOAT_NATIVE),
                readSelectedNative(sourceExport, selection, new Pin("", IntegerParserRuntimeProduct.SOURCE, IntegerParserRuntimeProduct.SHA)),
                readSelectedNative(sourceExport, selection, new Pin("", IntegerFormatRuntimeProduct.SOURCE, IntegerFormatRuntimeProduct.SHA)),
                readSelectedNative(sourceExport, selection, new Pin(VerifiedFormatHelpers.SOURCE,
                        "language/src/ceylon/language/formatFloat.ceylon", VerifiedFormatHelpers.SHA256)),
                catalog.wrappers(), catalog.inventory(), catalog.admitted());
    }

    private record SelectedNative(byte[] string, byte[] array, byte[] boxedByte, byte[] integer,
                                  byte[] floating, byte[] integerParser, byte[] integerFormatter, byte[] formatter, List<PrimitiveArrayRuntimeProduct.Wrapper> wrappers,
                                  NativeSourceInventory inventory, Map<Pin, byte[]> admitted) {}

    private static void readCatalogInputs(List<NativeSourceInventory.Entry> entries,
            Map<Pin, byte[]> inputs, Function<String, InputStream> resources) throws IOException {
        for (var entry : entries) {
            var pin = new Pin(entry.resource(), entry.source(), entry.sha256());
            inputs.put(pin, readPinned(pin, resources));
        }
    }

    private static byte[] readSelectedNative(Path export, VerifiedLanguageSourceSet.Result selection, Pin pin)
            throws IOException {
        var source = pin.upstream();
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(export.resolve(source));
        } catch (IOException failure) {
            throw new IOException("Cannot read pinned language source: " + source, failure);
        }
        var digest = NativeNumbers.digest(bytes);
        if (!digest.equals(selection.sourceDigests().get(source)) || !digest.equals(pin.digest()))
            throw new IOException("Pinned language source mismatch: " + source);
        return bytes;
    }

    /** Adds the shared Iterator protocol and value-based Integer box. */
    public static void buildWithIterator(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.ITERATOR);
    }

    /** Includes the original runtime and system object implementations. */
    public static void buildWithRuntimeObjects(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.RUNTIME_OBJECTS);
    }

    /** Adds the bounded descriptor ABI, Boolean cases and native iterator helpers. */
    public static void buildWithNominalDescriptors(Path outputJar) throws IOException {
        buildWithNominalDescriptors(outputJar, LanguageLibraryBuilder::resource);
    }

    public static void buildWithCharacter(Path outputJar) throws IOException {
        buildWithCharacter(outputJar, LanguageLibraryBuilder::resource);
    }

    /** Adds the shared empty sequence and complete native Callable interface. */
    public static void buildWithEmptySequence(Path outputJar) throws IOException {
        buildWithEmptySequence(outputJar, LanguageLibraryBuilder::resource);
    }

    /** Adds the public Sequence interface and bounded native Tuple. */
    public static void buildWithOneElementTuple(Path outputJar) throws IOException {
        buildWithOneElementTuple(outputJar, LanguageLibraryBuilder::resource);
    }

    static void buildWithOneElementTuple(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.ONE_ELEMENT_TUPLE);
    }

    /** Adds the original generic emptyOrSingleton body and its common public result view. */
    public static void buildWithEmptyOrSingleton(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.EMPTY_OR_SINGLETON);
    }

    /** Adds the checked source-defined Singleton to the public sequence projection. */
    public static void buildWithSingleton(Path outputJar) throws IOException {
        buildWithSingleton(outputJar, LanguageLibraryBuilder::resource);
    }

    static void buildWithSingleton(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.SINGLETON);
    }

    public static void buildWithOptionalSingleton(Path outputJar) throws IOException {
        buildWithOptionalSingleton(outputJar, LanguageLibraryBuilder::resource);
    }

    static void buildWithOptionalSingleton(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.OPTIONAL_SINGLETON);
    }

    public static void buildWithFixedUnaryCallable(Path outputJar) throws IOException {
        buildWithFixedUnaryCallable(outputJar, LanguageLibraryBuilder::resource);
    }

    static void buildWithFixedUnaryCallable(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.FIXED_UNARY_CALLABLE);
    }

    public static void buildWithSingletonMap(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.SINGLETON_MAP);
    }

    public static void buildWithIterableMap(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.ITERABLE_MAP);
    }

    public static void buildWithString(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.STRING);
    }

    public static void buildWithEveryPair(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.EVERY_PAIR);
    }

    public static void buildWithListPrefix(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.LIST_PREFIX);
    }

    public static void buildWithModuleDescriptors(Path outputJar) throws IOException {
        buildWithModuleDescriptors(outputJar, LanguageLibraryBuilder::resource);
    }

    private record RegisteredSources(byte[] typeLiteral, byte[] tuple, byte[] internalMap, byte[] modules,
            Map<String, byte[]> declarationWrappers, Map<String, byte[]> throwables, byte[] unflatten) {}

    /** Builds the descriptor and checked type metamodel runtime from an explicit pinned source export. */
    public static void buildWithModuleDescriptors(Path sourceExport, Path outputJar) throws IOException {
        buildRegistered(sourceExport, outputJar, false);
    }

    static AllocationInspection inspectWithModuleDescriptors(Path sourceExport, Path outputJar) throws IOException {
        return buildRegistered(sourceExport, outputJar, true);
    }

    private static AllocationInspection buildRegistered(Path sourceExport, Path outputJar, boolean inspect) throws IOException {
        var mapPath = sourceExport.resolve(InternalMapRuntimeProduct.NATIVE);
        if (!Files.isRegularFile(mapPath)) throw new IOException("Missing pinned language source: " + InternalMapRuntimeProduct.NATIVE);
        var internalMap = Files.readAllBytes(mapPath);
        if (!NativeNumbers.digest(internalMap).equals(InternalMapRuntimeProduct.SHA))
            throw new IOException("Pinned language source mismatch: " + InternalMapRuntimeProduct.NATIVE);
        var catalog = selectedCatalog(LanguageLibraryBuilder::resource);
        var selection = verifySelection(sourceExport, true);
        var selected = selectedNative(sourceExport, selection, catalog);
        var pin = new Pin("", TypeMetamodelProduct.NATIVE, TypeMetamodelProduct.NATIVE_SHA);
        var tuple = new Pin("", EntryTupleMetamodelProduct.TUPLE, EntryTupleMetamodelProduct.TUPLE_SHA);
        return build(outputJar, LanguageLibraryBuilder::resource, Product.MODULE_DESCRIPTORS, selection, selected,
                new RegisteredSources(readSelectedNative(sourceExport, selection, pin),
                        readSelectedNative(sourceExport, selection, tuple), internalMap,
                        readSelectedNative(sourceExport, selection, new Pin("", DeclarationContainersProduct.MODULES,
                                DeclarationContainersProduct.MODULES_SHA)), DeclarationContainersProduct.readInputs(sourceExport),
                        NativeThrowableProduct.readInputs(sourceExport),
                        readSelectedNative(sourceExport, selection, new Pin("", CallableSequenceProduct.NATIVE,
                                CallableSequenceProduct.NATIVE_SHA))), inspect);
    }

    static void buildWithModuleDescriptors(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.MODULE_DESCRIPTORS);
    }

    public static void buildWithBoxedFloat(Path outputJar) throws IOException {
        buildWithBoxedFloat(outputJar, LanguageLibraryBuilder::resource);
    }

    static void buildWithBoxedFloat(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.BOXED_FLOAT);
    }

    public static void buildWithFloatSingleton(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.FLOAT_SINGLETON);
    }

    public static void buildWithAdditiveProtocols(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.ADDITIVE_PROTOCOLS);
    }

    public static void buildWithBinaryProtocol(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.BINARY_PROTOCOL);
    }

    public static void buildWithBoxedByte(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.BOXED_BYTE);
    }

    public static void buildWithFloatProtocols(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.FLOAT_PROTOCOLS);
    }

    public static void buildWithNumberProtocols(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.NUMBER_PROTOCOLS);
    }

    public static void buildWithByteSingleton(Path outputJar) throws IOException {
        build(outputJar, LanguageLibraryBuilder::resource, Product.BYTE_SINGLETON);
    }

    static InputStream resource(String name) {
        if (VerifiedLanguageDescriptors.selects(name) || name.equals(FLOAT_DECLARATION.resource()) || AdditiveRuntimeProduct.selects(name)
                || NumberRuntimeProduct.selects(name)
                || BinaryRuntimeProduct.SOURCE.source().equals(name)
                || VerifiedNativeNumbers.BYTE.source().equals(name) || VerifiedFloatParser.SOURCE.equals(name)
                || VerifiedStringBuilder.PINS.containsKey(name)
                || VerifiedLanguageSlice.orderingSource(name) || name.equals(VerifiedStreamUnit.RESOURCES.getFirst().source())
                || name.equals(VerifiedStreamUnit.ITERABLE.source()) || name.equals(VerifiedLanguageSlice.STRING_SOURCE)
                || name.equals(VerifiedLanguageSlice.ANYTHING_SOURCE) || name.equals(VerifiedLanguageSlice.EVERY_PAIR.source())
                || VerifiedNominalRuntime.selects(name) || VerifiedCharacterRuntime.selects(name)
                || VerifiedLanguageSlice.emptySequenceSource(name) || VerifiedLanguageSlice.tupleRuntimeSource(name)
                || name.equals(VerifiedEmptyOrSingleton.SOURCE)
                || name.equals(VerifiedLanguageSlice.SINGLETON_SOURCE.source())
                || name.equals(VerifiedNullRuntime.SOURCE)
                || name.equals("org/eclipse/ceylon/fenix/bootstrap/ceylon/language/annotations.ceylon")
                || Arrays.stream(VerifiedRuntimeObjects.Source.values()).anyMatch(source -> source.path().equals(name))
                || Arrays.stream(VerifiedJvmLeaves.Leaf.values()).anyMatch(leaf -> leaf.source().equals(name)))
            return VerifiedLanguageSlice.class.getClassLoader().getResourceAsStream(name);
        return LanguageLibraryBuilder.class.getResourceAsStream(name.startsWith(NUMERIC) ? name : "library/" + name);
    }

    static void build(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.MINIMAL);
    }

    static void buildWithBoxedInteger(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.BOXED_INTEGER);
    }

    static void buildWithBoxedComparison(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.BOXED_COMPARISON);
    }

    static void buildWithBoxedOrdering(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.BOXED_ORDERING);
    }

    static void buildWithJvmLeaves(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.JVM_LEAVES);
    }

    static void buildWithNominalDescriptors(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.NOMINAL_DESCRIPTORS);
    }

    static void buildWithCharacter(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.CHARACTER);
    }

    static void buildWithEmptySequence(Path outputJar, Function<String, InputStream> resources) throws IOException {
        build(outputJar, resources, Product.EMPTY_SEQUENCE);
    }

    private static void build(Path outputJar, Function<String, InputStream> resources, Product product)
            throws IOException {
        build(outputJar, resources, product, null, null, null);
    }

    private static void build(Path destination, Function<String, InputStream> resources, Product product,
                              VerifiedLanguageSourceSet.Result selection, SelectedNative selectedNative, RegisteredSources registeredSources) throws IOException {
        build(destination, resources, product, selection, selectedNative, registeredSources, false);
    }

    private static AllocationInspection build(Path destination, Function<String, InputStream> resources, Product product,
                              VerifiedLanguageSourceSet.Result selection, SelectedNative selectedNative,
                              RegisteredSources registeredSources, boolean inspect) throws IOException {
        var output = destination.toAbsolutePath().normalize();
        if (Files.exists(output, LinkOption.NOFOLLOW_LINKS)) throw new FileAlreadyExistsException(output.toString());
        if (output.getParent() == null) throw new IllegalArgumentException("Output must have a parent directory");
        boolean typeMetamodel = registeredSources != null;
        boolean selectedString = selectedNative != null;
        boolean registeredMixed = selectedString && typeMetamodel;
        var nativeInventory = registeredMixed ? selectedNative.inventory().withRegisteredOwners()
                : selectedString ? selectedNative.inventory() : null;
        var mixedFloat = selectedString ? Objects.requireNonNull(selection.mixedFloat()) : null;
        boolean selectedContextual = selection != null && (product == Product.FIXED_UNARY_CALLABLE || selectedString);

        boolean completeFloat = product == Product.COMPLETE_FLOAT_OWNER;
        boolean nativeFloatExtrema = product == Product.FLOAT_NATIVE_EXTREMA || completeFloat;
        boolean nativeFloatAggregates = product == Product.FLOAT_NATIVE_AGGREGATES || nativeFloatExtrema;
        boolean floatArrayOperations = product == Product.FLOAT_ARRAY_OPERATIONS || nativeFloatAggregates;
        boolean floatArray = product == Product.FLOAT_ARRAY || floatArrayOperations;
        boolean floatIndexed = product == Product.FLOAT_INDEXED || floatArray;
        boolean floatFormat = product == Product.FLOAT_FORMAT || floatIndexed;
        boolean formatHelpers = product == Product.FLOAT_FORMAT_HELPERS || floatFormat;
        boolean stringBuilder = product == Product.STRING_BUILDER || formatHelpers;
        boolean floatParse = product == Product.FLOAT_PARSE || stringBuilder;
        boolean floatParser = product == Product.FLOAT_PARSER_INPUTS || floatParse;
        boolean floatParseResult = product == Product.FLOAT_PARSE_RESULT || floatParser;
        boolean floatExtrema = product == Product.FLOAT_STREAM_EXTREMA || floatParseResult;
        boolean floatDirect = product == Product.FLOAT_DIRECT || floatExtrema;
        boolean floatPair = product == Product.FLOAT_PAIR_EXTREMA || floatDirect;
        boolean floatAggregates = product == Product.FLOAT_AGGREGATES || floatPair;
        boolean floatProtocols = product == Product.FLOAT_PROTOCOLS || floatAggregates;
        boolean numberProtocols = product == Product.NUMBER_PROTOCOLS || floatProtocols;
        boolean byteSingleton = product == Product.BYTE_SINGLETON || numberProtocols;
        boolean boxedByte = product == Product.BOXED_BYTE || byteSingleton;
        boolean binary = product == Product.BINARY_PROTOCOL || boxedByte;
        boolean additive = product == Product.ADDITIVE_PROTOCOLS || binary;
        var numericSources = new ArrayList<VerifiedNumericUnit.Resource>();
        if (additive || selectedString) numericSources.addAll(AdditiveRuntimeProduct.SOURCES);
        if (binary || selectedString) numericSources.add(BinaryRuntimeProduct.SOURCE);
        if (numberProtocols) numericSources.addAll(NumberRuntimeProduct.SOURCES);
        boolean floatSingleton = product == Product.FLOAT_SINGLETON || additive;
        boolean boxedFloat = product == Product.BOXED_FLOAT || floatSingleton;
        var descriptors = typeMetamodel ? selection.descriptors()
                : product == Product.MODULE_DESCRIPTORS || boxedFloat ? VerifiedLanguageDescriptors.check(resources) : null;
        var inputs = new LinkedHashMap<Pin, byte[]>();
        for (var pin : PINS) inputs.put(pin, readBuildInput(pin, selectedNative, resources));
        if (product == Product.MODULE_DESCRIPTORS) {
            for (var pin : DESCRIPTOR_METADATA) inputs.put(pin, readBuildInput(pin, selectedNative, resources));
        }
        if (boxedByte) inputs.put(BYTE_NATIVE, readPinned(BYTE_NATIVE, resources));
        if (selectedString) inputs.put(BYTE_NATIVE, selectedNative.boxedByte());
        if (boxedByte || selectedString) inputs.put(DEFAULTED, readBuildInput(DEFAULTED, selectedNative, resources));
        if (boxedFloat) readPinned(FLOAT_DECLARATION, resources);
        boolean boxedInteger = product != Product.MINIMAL;
        boolean listPrefix = product == Product.LIST_PREFIX || descriptors != null;
        boolean everyPair = product == Product.EVERY_PAIR || listPrefix;
        boolean string = product == Product.STRING || everyPair;
        boolean iterableMap = product == Product.ITERABLE_MAP || string;
        boolean singletonMap = product == Product.SINGLETON_MAP || iterableMap;
        boolean fixedUnaryCallable = product == Product.FIXED_UNARY_CALLABLE || singletonMap;
        boolean optionalSingleton = product == Product.OPTIONAL_SINGLETON || fixedUnaryCallable;
        boolean singleton = product == Product.SINGLETON || optionalSingleton;
        boolean emptyOrSingleton = product == Product.EMPTY_OR_SINGLETON || singleton;
        boolean tuple = product == Product.ONE_ELEMENT_TUPLE || emptyOrSingleton;
        boolean emptySequence = product == Product.EMPTY_SEQUENCE || tuple;
        boolean character = product == Product.CHARACTER || emptySequence;
        boolean nominal = product == Product.NOMINAL_DESCRIPTORS || character;
        if (nominal) for (var pin : NOMINAL_PINS) {
            var selected = !pin.resource().equals(DESCRIPTOR_SOURCE) ? pin
                    : floatExtrema ? FLOAT_EXTREMA_DESCRIPTOR_PIN
                    : everyPair ? BINARY_CALLABLE_DESCRIPTOR_PIN : fixedUnaryCallable ? CALLABLE_DESCRIPTOR_PIN : optionalSingleton ? OPTIONAL_DESCRIPTOR_PIN : pin;
            inputs.put(selected, readBuildInput(selected, selectedNative, resources));
        }
        if (character) for (var pin : CHARACTER_PINS) {
            var selected = floatParser && pin.resource().equals(UTIL_SOURCE) ? FLOAT_PARSER_UTIL : pin;
            inputs.put(selected, readPinned(selected, resources));
        }
        var stringNative = selectedString ? selectedNative.string() : string ? readPinned(STRING_PIN, resources) : null;
        var arrayNative = floatArray ? readPinned(ARRAY_NATIVE, resources) : null;
        if (floatArray) inputs.put(ARRAY_CONSTRUCTOR_NAME, readBuildInput(ARRAY_CONSTRUCTOR_NAME, selectedNative, resources));
        if (tuple) inputs.put(TUPLE_PIN, readPinned(TUPLE_PIN, resources));
        if (emptySequence) for (var pin : EMPTY_SEQUENCE_PINS) inputs.put(pin, readBuildInput(pin, selectedNative, resources));
        if (fixedUnaryCallable) inputs.put(ABSTRACT_CALLABLE_PIN, readPinned(ABSTRACT_CALLABLE_PIN, resources));
        if (selectedString) {
            inputs.putAll(selectedNative.admitted());
            inputs.put(PRIMITIVE_ARRAY_NON_NULL, readPinned(PRIMITIVE_ARRAY_NON_NULL, resources));
        }
        boolean runtimeObjects = product == Product.RUNTIME_OBJECTS || nominal;
        boolean iterator = product == Product.ITERATOR || runtimeObjects;
        boolean jvmLeaves = product == Product.JVM_LEAVES || iterator;
        boolean boxedOrdering = product == Product.BOXED_ORDERING || jvmLeaves;
        boolean boxedComparison = product == Product.BOXED_COMPARISON || boxedOrdering;
        var numericInputs = boxedInteger ? NativeNumbers.readBoxedInputs(name -> mixedFloat != null && name.equals(FloatCompleteRuntimeProduct.SOURCE)
                ? new ByteArrayInputStream(selectedNative.floating()) : resources.apply(NUMERIC + name), iterator,
                boxedFloat || selectedString, floatProtocols, floatPair, floatDirect || mixedFloat != null,
                nativeFloatAggregates, nativeFloatExtrema, completeFloat || mixedFloat != null)
                : Map.<String, byte[]>of();
        var checked = switch (product) {
            case JVM_LEAVES -> selection == null ? VerifiedLanguageSlice.checkWithJvmLeaves(resources)
                    : VerifiedLanguageSlice.checkWithOrdering(resources);
            case ITERATOR -> VerifiedLanguageSlice.checkWithJvmLeaves(resources, true);
            case RUNTIME_OBJECTS -> VerifiedLanguageSlice.checkWithRuntimeObjects(resources);
            case NOMINAL_DESCRIPTORS -> VerifiedLanguageSlice.checkWithNominalRuntime(resources);
            case CHARACTER -> VerifiedLanguageSlice.checkWithCharacterRuntime(resources);
            case EMPTY_SEQUENCE -> VerifiedLanguageSlice.checkWithEmptySequenceRuntime(resources);
            case ONE_ELEMENT_TUPLE -> VerifiedLanguageSlice.checkWithTupleRuntime(resources);
            case EMPTY_OR_SINGLETON -> VerifiedLanguageSlice.checkWithEmptyOrSingletonRuntime(resources);
            case SINGLETON -> VerifiedLanguageSlice.checkWithSingletonRuntime(resources);
            case OPTIONAL_SINGLETON, FIXED_UNARY_CALLABLE, SINGLETON_MAP ->
                    VerifiedLanguageSlice.checkWithOptionalSingletonRuntime(resources);
            case ITERABLE_MAP -> VerifiedLanguageSlice.checkWithIterableMapRuntime(resources);
            case STRING -> VerifiedLanguageSlice.checkWithStringRuntime(resources);
            case EVERY_PAIR, LIST_PREFIX, MODULE_DESCRIPTORS, BOXED_FLOAT, FLOAT_SINGLETON -> VerifiedLanguageSlice.checkWithEveryPairRuntime(resources);
            case ADDITIVE_PROTOCOLS, BINARY_PROTOCOL -> VerifiedLanguageSlice.checkWithEveryPairRuntime(resources,
                    numericSources.stream().map(source -> source.source()).toArray(String[]::new));
            case BOXED_BYTE, BYTE_SINGLETON, NUMBER_PROTOCOLS, FLOAT_PROTOCOLS, FLOAT_AGGREGATES, FLOAT_PAIR_EXTREMA, FLOAT_DIRECT, FLOAT_STREAM_EXTREMA, FLOAT_PARSE_RESULT, FLOAT_PARSER_INPUTS, FLOAT_PARSE, STRING_BUILDER, FLOAT_FORMAT_HELPERS, FLOAT_FORMAT, FLOAT_INDEXED, FLOAT_ARRAY, FLOAT_ARRAY_OPERATIONS, FLOAT_NATIVE_AGGREGATES, FLOAT_NATIVE_EXTREMA, COMPLETE_FLOAT_OWNER -> {
                var selected = new ArrayList<>(numericSources.stream().map(source -> source.source()).toList());
                selected.add(VerifiedNativeNumbers.BYTE.source());
                if (floatParser) selected.add(VerifiedFloatParser.SOURCE);
                if (stringBuilder) selected.addAll(VerifiedStringBuilder.PINS.keySet());
                yield VerifiedLanguageSlice.checkWithEveryPairRuntime(resources, formatHelpers, selected.toArray(String[]::new));
            }
            case BOXED_ORDERING -> VerifiedLanguageSlice.checkWithOrdering(resources);
            case BOXED_COMPARISON -> VerifiedLanguageSlice.checkWithComparison(() -> resources.apply(VerifiedComparisonUnit.SOURCE));
            default -> VerifiedLanguageSlice.check();
        };
        var diagnostics = new ArrayList<Diagnostic>();
        var getter = new ScalarLowering(diagnostics).lowerFinishedGetter(checked.finished());
        var generated = new TreeMap<>(JavaEmitter.emitFinished(getter));
        for (var annotation : checked.annotations())
            generated.put("ceylon/language/" + annotation.owner() + ".java", project(annotation));
        if (selectedString) {
            var aliases = VerifiedLanguageSlice.verifiedExportAliases(selection);
            generated.put("ceylon/language/" + aliases.owner() + ".java", project(aliases));
        }
        var ordering = selectedString ? VerifiedOrderingRuntime.from(selection) : null;
        var checkedAllocation = ordering == null ? null : new CheckedRuntimeAllocation(selection, ordering,
                CheckedNumericRuntimeProduct.units(selection), generated.keySet());
        var checkedOrdering = ordering == null ? null : CheckedOrderingRuntimeProduct.emit(ordering, checkedAllocation, generated, diagnostics);
        if (boxedComparison && checkedOrdering == null) {
            var comparison = new ScalarLowering(diagnostics).lowerComparison(checked.comparison());
            if (diagnostics.stream().anyMatch(diagnostic -> diagnostic.severity() == Diagnostic.Severity.ERROR))
                throw new IllegalStateException("Cannot lower pinned Comparison: " + diagnostics);
            generated.putAll(JavaEmitter.emitComparison(comparison));
        }
        if (boxedOrdering && checkedOrdering == null) {
            var lowering = new ScalarLowering(diagnostics);
            var comparable = lowering.lowerComparable(checked.comparable(), checked.comparison());
            if (comparable == null || diagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR))
                throw new IllegalStateException("Cannot lower pinned Comparable: " + diagnostics);
            if (character) generated.putAll(JavaEmitter.emitGenericComparable(comparable,
                    checked.comparable().declaration().getDeclarationModel().getTypeParameters().getFirst().getName()));
            else generated.put("ceylon/language/Comparable.java", JavaEmitter.emitComparable(comparable));
            for (var extremum : checked.extrema()) {
                var name = extremum.declaration().getName();
                var function = lowering.lowerExtremum(extremum);
                if (function == null || diagnostics.stream().anyMatch(d -> d.severity() == Diagnostic.Severity.ERROR))
                    throw new IllegalStateException("Cannot lower pinned " + name + ": " + diagnostics);
                generated.put("ceylon/language/" + name + "_.java", JavaEmitter.emitExtremum(name, function));
            }
        }

        if (iterator) generated.put("ceylon/language/Iterator.java", JavaEmitter.emitIterator(checked.iterator()));
        var leafBindings = new StringBuilder("source\tsha256\tdeclaration\tbackend\tjdk-owner\tjdk-member\tjdk-descriptor\towner\tmember\tdescriptor\n");
        var leafMap = new StringBuilder("owner\tgenerated-line\tsource\tline\tcolumn\n");
        var leafBodies = selection == null ? checked.jvmLeaves() : selection.units().stream()
                .map(VerifiedLanguageSourceSet.UnitResult::selectedLeaf).filter(Objects::nonNull)
                .map(VerifiedLanguageSourceSet.SelectedLeaf::body)
                .sorted(Comparator.comparing(VerifiedJvmLeaves.Body::leaf)).toList();
        for (var body : leafBodies) {
            var leaf = body.leaf();
            var path = leaf.owner().replace('.', '/');
            var emitted = JavaEmitter.emitJvmLeaf(body);
            generated.put(path + ".java", emitted.source());
            var target = body.platform();
            leafBindings.append(leaf.upstream()).append('\t').append(leaf.digest()).append('\t')
                    .append(body.implementation().getIdentifier().getText()).append("\tjvm\t").append(target.owner())
                    .append('\t').append(target.name()).append('\t').append(target.descriptor()).append('\t')
                    .append(leaf.owner()).append('\t').append(leaf.member()).append('\t').append(leaf.descriptor()).append('\n');
            emitted.sourceMap().lines().forEach(line -> leafMap.append(leaf.owner()).append('\t').append(line).append('\n'));
        }
        var contextual = selectedContextual ? ContextualRuntimeProduct.emit(selection, generated) : null;
        var category = selectedString ? CategoryRuntimeProduct.emit(selection, generated) : null;

        Map<String, String> runtimeRecords = Map.of();
        if (runtimeObjects) {
            var projection = new TreeMap<>(new ScalarLowering(diagnostics).lowerRuntimeObjects(checked));
            if (diagnostics.stream().anyMatch(diagnostic -> diagnostic.severity() == Diagnostic.Severity.ERROR))
                throw new IllegalStateException("Cannot lower pinned JVM objects: " + diagnostics);
            projection.put(LanguageRuntime.INITIALIZATION_ERROR, JavaEmitter.emitInitializationError(checked.initializationError()));
            projection.forEach((owner, emitted) -> generated.put(owner.replace('.', '/') + ".java", emitted.source()));
            runtimeRecords = RuntimeObjectProduct.records(checked, projection);
        }
        var nominalRecords = nominal ? NominalRuntimeProduct.emit(checked.nominalRuntime(), generated) : Map.<String, String>of();
        var characterBindings = checkedOrdering != null ? checkedOrdering.characterBindings()
                : character ? CharacterRuntimeProduct.emit(checked.characterRuntime(), generated) : null;
        var prefixList = !everyPair ? null : (org.eclipse.ceylon.compiler.typechecker.tree.Tree.InterfaceDefinition) (registeredMixed
                ? SelectedArrayRuntimeProduct.unit(selection, SelectedArrayRuntimeProduct.LIST_SOURCE).unit().compilationUnit()
                        .getDeclarations().getFirst()
                : checked.emptySequenceRuntime().list().syntax());
        var prefixMember = listPrefix ? ListPrefixRuntimeProduct.shorterThan(prefixList) : "";
        if (listPrefix && !selectedString) ListPrefixRuntimeProduct.emitCompanion(generated);
        var emptyBindings = emptySequence
                ? EmptySequenceRuntimeProduct.emit(checked.emptySequenceRuntime(), generated, string, prefixMember) : null;

        var tupleBindings = tuple ? TupleRuntimeProduct.emit(checked.emptySequenceRuntime(), generated) : null;
        var optionalBindings = emptyOrSingleton ? EmptyOrSingletonRuntimeProduct.emit(checked.emptyOrSingleton(), generated) : null;
        var singletonBindings = singleton ? SingletonRuntimeProduct.emit(checked.emptySequenceRuntime(), generated,
                optionalSingleton, singletonMap, iterableMap, string, floatSingleton, byteSingleton) : null;
        if (iterableMap) IterableMapRuntimeProduct.emit(registeredMixed
                ? VerifiedStreamUnit.verifiedExport(VerifiedStreamUnit.ITERABLE, selection) : checked.iterable(),
                generated, floatExtrema);
        if (floatIndexed) FloatIndexedRuntimeProduct.emit(checked.iterable(), checked.emptySequenceRuntime(), generated);
        if (floatArray) FloatArrayRuntimeProduct.emit(checked.array(), arrayNative, floatArrayOperations, generated);
        var arrayRefinement = selectedString ? CheckedEmissionRuntimeProduct.arrayRefinement(selection) : null;
        var selectedArray = selectedString
                ? SelectedArrayRuntimeProduct.emit(selection, ARRAY_NATIVE.upstream(), selectedNative.array(), arrayRefinement, listPrefix, registeredMixed, generated)
                : null;
        var selectedSequence = selectedString
                ? SelectedSequenceRuntimeProduct.emit(selection, ARRAY_NATIVE.upstream(), selectedNative.array(), generated)
                : null;
        var operatingSystem = selectedString
                ? OperatingSystemRuntimeProduct.emit(selection, STRING_PIN.upstream(), generated)
                : null;
        var serialization = selectedString ? SerializationHelpersRuntimeProduct.emit(selection, generated) : null;
        if (selectedString) for (var wrapper : selectedNative.wrappers())
            generated.put(wrapper.path() + ".java", wrapper.projection());
        var stringDeclaration = !string ? null : (registeredMixed ? prefixList.getUnit()
                : checked.emptySequenceRuntime().empty().declaration().getUnit()).getStringDeclaration();
        if (string) {
            StringRuntimeProduct.verifyChecked(stringDeclaration, listPrefix, floatParser || mixedFloat != null, formatHelpers || mixedFloat != null);
            generated.put(StringRuntimeProduct.SOURCE,
                    StringRuntimeProduct.extract(stringNative, listPrefix, floatParser || mixedFloat != null, formatHelpers || mixedFloat != null, selectedString, selectedString));
        }
        String formatterMembers = "";
        if (formatHelpers) {
            var formatSource = floatFormat ? new String(readPinned(new Pin(VerifiedFormatHelpers.SOURCE,
                    "language/src/ceylon/language/formatFloat.ceylon", VerifiedFormatHelpers.SHA256), resources), StandardCharsets.UTF_8) : null;
            formatterMembers = FloatFormatHelpersRuntimeProduct.emit(checked.formatHelpers(), checked.extrema(),
                    generated, floatFormat ? checked.nativeNumbers() : null, formatSource);
            CharacterSpanRuntimeProduct.emit(checked.span(), generated);
        }
        var builderBindings = stringBuilder ? StringBuilderRuntimeProduct.emit(checked.stringBuilder(), generated) : null;
        var parse = floatParse ? FloatParseRuntimeProduct.project(checked.floatParser(), checked.nativeNumbers(), generated) : null;
        if (floatParser) FloatParserRuntimeProduct.emit(checked.floatParser(), generated, parse == null ? "" : parse.wrapper());
        String mixedBuilderBindings = null;
        if (mixedFloat != null) {
            FloatFormatHelpersRuntimeProduct.emit(mixedFloat.formatter(), mixedFloat.extrema(), generated,
                    mixedFloat.numbers(), new String(selectedNative.formatter(), StandardCharsets.UTF_8));
            CharacterSpanRuntimeProduct.emit(mixedFloat.span(), generated);
            mixedBuilderBindings = StringBuilderRuntimeProduct.emit(mixedFloat.builder(), generated);
            var mixedParse = FloatParseRuntimeProduct.project(mixedFloat.parser(), mixedFloat.numbers(), generated);
            FloatParserRuntimeProduct.emit(mixedFloat.parser(), generated, mixedParse.wrapper());
            var iterable = SelectedArrayRuntimeProduct.unit(selection, IterableMapRuntimeProduct.UPSTREAM).unit();
            FloatIndexedRuntimeProduct.emitIterableIndex((org.eclipse.ceylon.compiler.typechecker.tree.Tree.InterfaceDefinition)
                    iterable.compilationUnit().getDeclarations().getFirst(), generated);
        }
        if (selectedString) {
            IntegerParserRuntimeProduct.emit(selection, selectedNative.integerParser(), generated);
            IntegerFormatRuntimeProduct.emit(selection, selectedNative.integerFormatter(), generated);
        }
        if (everyPair) EveryPairRuntimeProduct.emit(registeredMixed
                ? VerifiedLanguageFunction.verifiedExport(VerifiedLanguageSlice.EVERY_PAIR, selection) : checked.everyPair(), prefixList, generated);
        var optionalDescriptorBindings = optionalSingleton ? SingletonRuntimeProduct.emitNull(checked.nullRuntime(), generated, selectedString) : null;
        var checkedNumeric = selectedString ? numericSources.stream()
                .map(source -> VerifiedNumericUnit.verifiedExport(source, selection)).toList() : checked.numericProtocols();
        if (additive && !selectedString) AdditiveRuntimeProduct.emit(checkedNumeric, generated);
        var checkedNumber = selectedString ? CheckedNumericRuntimeProduct.emit(selection, ordering, checkedAllocation, generated, diagnostics) : null;
        var iterableSource = registeredMixed ? IterableLoopsProduct.reserve(checkedAllocation) : null;
        var correspondenceSource = registeredMixed ? CorrespondenceCompanionProduct.reserve(checkedAllocation) : null;
        var checkedSummary = registeredMixed ? SummaryRuntimeProduct.emit(checkedAllocation, generated) : null;
        var checkedKeys = registeredMixed ? KeyViewsRuntimeProduct.emit(checkedAllocation, generated) : null;
        var declarationContainers = registeredMixed
                ? DeclarationContainersProduct.emit(checkedAllocation, generated, registeredSources.modules()) : null;
        var typeParameters = registeredMixed
                ? TypeParameterMapsProduct.emit(checkedAllocation, generated, selection.sourceDigests()) : null;
        var mapItems = registeredMixed
                ? MapItemsRuntimeProduct.emit(checkedAllocation, generated, selection.sourceDigests()) : null;
        var appliedInterface = registeredMixed
                ? AppliedInterfaceProduct.emit(checkedAllocation, generated, selection.sourceDigests()) : null;
        var appliedClass = registeredMixed
                ? AppliedClassProduct.emit(checkedAllocation, generated, selection.sourceDigests()) : null;
        var openNominal = registeredMixed ? OpenNominalProduct.emit(checkedAllocation, generated, selection.sourceDigests()) : null;
        var iterableLoops = registeredMixed ? IterableLoopsProduct.emit(checkedAllocation, iterableSource, selectedSequence, generated,
                selectedNative.array(), selectedNative.string(), selection.sourceDigests()) : null;
        var enumerations = registeredMixed ? IterableEnumerationProduct.emit(checkedAllocation, generated, nativeInventory,
                registeredSources.declarationWrappers(), selectedNative.string(), selection.sourceDigests()) : null;
        String numberBindings = null;
        if (numberProtocols) {
            var number = new ScalarLowering(diagnostics).lowerNumber(checked.numericProtocols(), checked.comparable(), checked.comparison());
            if (number == null || !diagnostics.isEmpty())
                throw new IllegalStateException("Cannot lower pinned Number: " + diagnostics);
            var model = checked.numericProtocols().stream().map(VerifiedNumericUnit::declaration)
                    .filter(declaration -> declaration.getName().equals("Number")).findFirst().orElseThrow();
            numberBindings = NumberRuntimeProduct.emit(checked.numericProtocols(), generated);
            generated.putAll(JavaEmitter.emitNumber(number, model));
        }
        var aggregates = floatAggregates ? FloatAggregateRuntimeProduct.project(checked.nativeNumbers()) : null;
        var pairBindings = floatPair ? FloatPairRuntimeProduct.bindings(checked.nativeNumbers()) : null;
        var extrema = floatExtrema ? FloatExtremaRuntimeProduct.project(checked.nativeNumbers()) : null;
        var directSlots = floatDirect ? FloatDirectRuntimeProduct.slots(checked.nativeNumbers())
                : List.<FloatDirectRuntimeProduct.Slot>of();
        var mixedSlots = mixedFloat == null ? List.<FloatDirectRuntimeProduct.Slot>of()
                : FloatDirectRuntimeProduct.slots(mixedFloat.numbers());
        var floatSlots = floatProtocols ? FloatProtocolRuntimeProduct.slots(checked.nativeNumbers().floating())
                : List.<FloatProtocolRuntimeProduct.Slot>of();
        var binaryBindings = binary || selectedString ? BinaryRuntimeProduct.emit(checkedNumeric.stream()
                .filter(protocol -> protocol.declaration().getName().equals(BinaryRuntimeProduct.SOURCE.name())).findFirst().orElseThrow(),
                selectedString ? new HashMap<>() : generated) : null;

        var checkedRanges = registeredMixed ? org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSpan.verifiedExport(selection) : null;
        if (registeredMixed) VariadicSequenceSlices.generate(checkedAllocation, generated);
        var iterableCompanion = registeredMixed ? IterableCompanionProduct.emit(checkedAllocation, iterableSource, generated,
                nativeInventory, List.of(selectedNative.array(), selectedNative.string(), registeredSources.tuple()), checkedRanges) : null;
        var correspondenceCompanion = registeredMixed ? CorrespondenceCompanionProduct.emit(checkedAllocation,
                correspondenceSource, generated, nativeInventory, selectedNative.array(), selectedNative.string()) : null;
        var searchableList = registeredMixed ? SearchableListRuntimeProduct.emit(checkedAllocation, generated,
                nativeInventory, selectedNative.array(), selectedNative.string(), selection, checkedRanges.measure()) : null;
        if (iterableLoops != null)
            iterableLoops.defineSources(checkedAllocation, generated, nativeInventory, registeredSources.declarationWrappers());
        var nativeThrowables = registeredMixed ? NativeThrowableProduct.emit(checkedAllocation, selection, nativeInventory,
                registeredSources.throwables(), generated) : null;
        if (iterableCompanion != null) {
            iterableCompanion.finalizeRangeInterfaces(generated);
            VariadicSequenceSlices.bindFinalOwners(checkedAllocation, generated, nativeInventory, registeredSources.tuple());
        }
        var callableSequences = registeredMixed
                ? new CallableSequenceProduct(checkedAllocation, nativeInventory, registeredSources.unflatten()) : null;
        Files.createDirectories(output.getParent());
        var stage = Files.createTempDirectory(output.getParent(), ".fenix-library-");
        try {
            var sources = stage.resolve("src");
            var classes = Files.createDirectory(stage.resolve("classes"));
            var javaFiles = new ArrayList<Path>();
            var provenance = new TreeMap<>(VerifiedLanguageSlice.sourceDigests());
            if (nativeThrowables != null) nativeThrowables.provenance(provenance);
            if (checkedNumber != null) provenance.putAll(checkedNumber.sourceDigests());
            if (floatArray) {
                provenance.put(ARRAY_NATIVE.upstream(), ARRAY_NATIVE.digest());
                provenance.put("language/src/ceylon/language/Array.ceylon", VerifiedArray.SHA256);
            }
            if (selectedArray != null) {
                for (var source : List.of(ARRAY_NATIVE.upstream(), SelectedArrayRuntimeProduct.ARRAY_SOURCE,
                        SelectedArrayRuntimeProduct.LIST_SOURCE))
                    provenance.put(source, selection.sourceDigests().get(source));
            }
            if (selectedSequence != null)
                for (var source : SelectedSequenceRuntimeProduct.SOURCES)
                    provenance.put(source, selection.sourceDigests().get(source));
            if (operatingSystem != null)
                for (var source : List.of(VerifiedOperatingSystem.SOURCE, VerifiedOperatingSystem.PROCESS))
                    provenance.put(source, selection.sourceDigests().get(source));
            if (selectedString) {
                var license = new Pin("model-support/common-LICENSE", "common/LICENSE", LICENSE_HASH);
                write(classes.resolve("META-INF/licenses/common-LICENSE"), readPinned(license, resources));
                provenance.put(license.upstream(), license.digest());
                provenance.put(SELECTED_INTEGER_NATIVE.upstream(), SELECTED_INTEGER_NATIVE.digest());
                provenance.put(IntegerParserRuntimeProduct.SOURCE, IntegerParserRuntimeProduct.SHA);
                provenance.put(IntegerFormatRuntimeProduct.SOURCE, IntegerFormatRuntimeProduct.SHA);
                provenance.put(SELECTED_FLOAT_NATIVE.upstream(), SELECTED_FLOAT_NATIVE.digest());
                for (var name : List.of("Integer", "Float", "Byte", "annotations")) {
                    var path = "language/src/ceylon/language/" + name + ".ceylon";
                    provenance.put(path, selection.sourceDigests().get(path));
                }
                for (var pin : List.of(PRIMITIVE_ARRAY_TEMPLATE, PRIMITIVE_ARRAY_FILTERS, PRIMITIVE_ARRAY_EXCERPT, RETHROW_UTIL_EXCERPT))
                    provenance.put(pin.upstream(), pin.digest());
                provenance.put(PrimitiveArrayRuntimeProduct.UTIL_UPSTREAM, PrimitiveArrayRuntimeProduct.UTIL_SHA256);
                provenance.put(NATIVE_SOURCE_CATALOG.upstream(), NATIVE_SOURCE_CATALOG.digest());
                for (var wrapper : selectedNative.wrappers()) provenance.put(wrapper.upstream(), wrapper.digest());
                for (var source : SerializationHelpersRuntimeProduct.SOURCES) provenance.put(source, selection.sourceDigests().get(source));
            }
            if (floatParser) provenance.put("language/src/ceylon/language/parseFloat.ceylon", VerifiedFloatParser.SHA256);
            if (stringBuilder) VerifiedStringBuilder.PINS.forEach((source, digest) -> provenance.put(
                    "language/src/ceylon/language/" + source.substring(source.lastIndexOf('/') + 1), digest));
            for (var entry : generated.entrySet())
                javaFiles.add(write(sources.resolve(entry.getKey()), entry.getValue().getBytes(StandardCharsets.UTF_8)));
            for (var entry : inputs.entrySet()) {
                var pin = entry.getKey();
                provenance.put(pin.upstream(), pin.digest());
                var bytes = selectedArray != null && pin == CALLABLE_DESCRIPTOR_PIN
                        ? SelectedArrayRuntimeProduct.withNullAdmission(entry.getValue()) : entry.getValue();
                if (mixedFloat != null && pin == CALLABLE_DESCRIPTOR_PIN) {
                    bytes = MixedFloatRuntimeProduct.withBottomDescriptor(bytes, readPinned(FLOAT_EXTREMA_DESCRIPTOR_PIN, resources));
                    provenance.put(FLOAT_EXTREMA_DESCRIPTOR_PIN.upstream(), FLOAT_EXTREMA_DESCRIPTOR_PIN.digest());
                }
                if (typeMetamodel && pin == TUPLE_PIN)
                    bytes = EntryTupleMetamodelProduct.tuple(bytes, registeredSources.tuple());
                if (registeredMixed && pin == TUPLE_PIN) {
                    bytes = iterableCompanion.tuple(AppliedInterfaceSources.tupleMethods(bytes, registeredSources.tuple()));
                    bytes = VariadicSequenceSlices.tuple(bytes, registeredSources.tuple());
                }
                if (product == Product.MODULE_DESCRIPTORS && pin == BINARY_CALLABLE_DESCRIPTOR_PIN) {
                    bytes = NominalDescriptorProduct.project(bytes, stage.resolve("nominal-input"), resources, typeMetamodel, registeredMixed);
                    provenance.put(NominalDescriptorProduct.SOURCE, NominalDescriptorProduct.DIGEST);
                }
                if (selectedString && pin.resource().equals(UTIL_SOURCE)) {
                    bytes = PrimitiveArrayRuntimeProduct.withExceptionFactory(bytes, readPinned(PRIMITIVE_ARRAY_EXCERPT, resources));
                    bytes = appendUtilMember(bytes, readPinned(RETHROW_UTIL_EXCERPT, resources));
                    var parserUtil = new String(readPinned(FLOAT_PARSER_UTIL, resources), StandardCharsets.UTF_8);
                    var member = "    public static String throwableMessage(java.lang.Throwable t) {";
                    int from = parserUtil.indexOf(member);
                    if (from < 0 || parserUtil.indexOf(member, from + member.length()) >= 0)
                        throw new IOException("Unexpected pinned Throwable message helper");
                    bytes = appendUtilMember(bytes, parserUtil.substring(from, parserUtil.lastIndexOf('}')).getBytes(StandardCharsets.UTF_8));
                    provenance.put(FLOAT_PARSER_UTIL.upstream(), FLOAT_PARSER_UTIL.digest());
                    if (registeredMixed) {
                        bytes = DeclarationContainersProduct.extendUtil(bytes, resources);
                        var excerpt = CallableSequenceProduct.UTIL_INPUT;
                        var pinning = new Pin(excerpt, RESOURCE_ROOT + "library/" + excerpt, CallableSequenceProduct.UTIL_INPUT_SHA);
                        var variadic = CallableSequenceProduct.VARIADIC_INPUT;
                        var variadicPin = new Pin(variadic, RESOURCE_ROOT + "library/" + variadic, CallableSequenceProduct.VARIADIC_INPUT_SHA);
                        callableSequences.util(bytes, readPinned(pinning, resources), readPinned(variadicPin, resources));
                        provenance.put(pinning.upstream(), pinning.digest());
                        provenance.put(variadicPin.upstream(), variadicPin.digest());
                        continue;
                    }
                }
                if (pin.resource().endsWith(".java")) javaFiles.add(write(sources.resolve(pin.resource()), bytes));
                else write(classes.resolve(pin.resource()), bytes);
            }
            if (boxedComparison) provenance.putAll(VerifiedLanguageSlice.comparisonSourceDigests());
            if (boxedOrdering) {
                provenance.putAll(VerifiedLanguageSlice.comparableSourceDigests());
                provenance.putAll(VerifiedLanguageSlice.extremaSourceDigests());
            }
            for (var body : leafBodies) provenance.put(body.leaf().upstream(), body.leaf().digest());
            if (contextual != null) provenance.putAll(contextual.sources());
            if (category != null) provenance.put(CategoryRuntimeProduct.SOURCE, selection.sourceDigests().get(CategoryRuntimeProduct.SOURCE));
            if (iterator) provenance.put("language/src/ceylon/language/Iterator.ceylon", VerifiedStreamUnit.RESOURCES.getFirst().sha256());
            if (iterableMap) provenance.put(IterableMapRuntimeProduct.UPSTREAM, VerifiedStreamUnit.ITERABLE.sha256());
            if (string) {
                provenance.put(STRING_PIN.upstream(), STRING_PIN.digest());
                provenance.put("language/src/ceylon/language/String.ceylon", VerifiedLanguageSlice.STRING_SHA256);
            }
            if (everyPair) {
                provenance.put("language/src/ceylon/language/Anything.ceylon", VerifiedLanguageSlice.ANYTHING_SHA256);
                provenance.put("language/src/ceylon/language/pairs.ceylon", VerifiedLanguageSlice.EVERY_PAIR.resource().sha256());
            }
            if (runtimeObjects) {
                for (var object : VerifiedRuntimeObjects.Source.values()) provenance.put(object.upstream(), object.digest());
                provenance.put("language/src/ceylon/language/InitializationError.ceylon", VerifiedInitializationError.SHA256);
            }
            if (nominal) for (var source : VerifiedNominalRuntime.Source.values())
                provenance.put(source.upstream(), source.digest());
            if (character) {
                for (var source : VerifiedCharacterRuntime.Source.values())
                    provenance.put(source.upstream(), source.digest());
                provenance.put("language/runtime/" + UTIL_SOURCE,
                        "f795b90ec1fbc1b5e48b3568d0f64dc7af5d68d6911173ce721add594dab1319");
            }
            if (emptySequence) provenance.putAll(VerifiedLanguageSlice.emptySequenceSourceDigests());
            if (tuple) {
                provenance.putAll(VerifiedLanguageSlice.tupleRuntimeSourceDigests());
                provenance.put("language/runtime/ceylon/language/Tuple.java",
                        "3da30ffe6f27913c616322765e8adcb29a49631d537b7663b67c62782ae27eb3");
            }
            if (emptyOrSingleton) provenance.put("language/src/ceylon/language/emptyOrSingleton.ceylon", VerifiedEmptyOrSingleton.SHA256);
            if (singleton) provenance.put("language/src/ceylon/language/Singleton.ceylon", VerifiedLanguageSlice.SINGLETON_SOURCE.sha256());
            if (optionalSingleton) provenance.put("language/src/ceylon/language/Null.ceylon", VerifiedNullRuntime.SHA256);
            if (fixedUnaryCallable) provenance.put("language/runtime/" + ABSTRACT_CALLABLE_SOURCE,
                    "7e39d34fed6c01edff14849f9ca9664e767fbc40d029a0d6759651823e2aebf3");
            if (boxedInteger) {
                var members = (aggregates == null || nativeFloatAggregates ? "" : aggregates.members()) + (extrema == null || nativeFloatExtrema ? "" : extrema.members())
                        + (parse == null ? "" : parse.floating()) + formatterMembers;
                javaFiles.addAll(NativeNumbers.stageBoxed(sources, numericInputs, members,
                        selectedString ? selectedNative.integer() : null, nativeThrowables != null));
                numericInputs.forEach((name, bytes) -> {
                    if ((nativeThrowables == null || !NativeThrowableProduct.displaced(name))
                            && (!selectedString || NativeNumbers.usedByCompleteInteger(name)))
                        provenance.put(RESOURCE_ROOT + NUMERIC + name, NativeNumbers.digest(bytes));
                });
            }
            if (descriptors != null) provenance.putAll(descriptors.sourceDigests());
            if (boxedFloat) provenance.put(FLOAT_DECLARATION.upstream(), FLOAT_DECLARATION.digest());
            if (floatProtocols) provenance.put(FloatProtocolRuntimeProduct.UPSTREAM, FloatProtocolRuntimeProduct.UPSTREAM_DIGEST);
            if (floatDirect) provenance.put(FloatDirectRuntimeProduct.EXCEPTION_UPSTREAM,
                    FloatDirectRuntimeProduct.EXCEPTION_UPSTREAM_DIGEST);
            numericSources.forEach(source ->
                    provenance.put("language/src/ceylon/language/" + source.name() + ".ceylon", source.sha256()));
            if (boxedByte) provenance.put("language/src/ceylon/language/Byte.ceylon", VerifiedNativeNumbers.BYTE.sha256());
            var checkedEmission = selectedString
                    ? CheckedEmissionRuntimeProduct.emit(selection, javaFiles, arrayRefinement, ARRAY_NATIVE.upstream(), registeredMixed) : null;
            if (checkedEmission != null) {
                for (var source : CheckedEmissionRuntimeProduct.SOURCES) provenance.put(source, selection.sourceDigests().get(source));
                for (var source : CheckedEmissionRuntimeProduct.GENERIC_SOURCES) provenance.put(source, selection.sourceDigests().get(source));
                for (var source : CheckedEmissionRuntimeProduct.ANNOTATION_SOURCES) provenance.put(source, selection.sourceDigests().get(source));
                for (var source : CheckedEmissionRuntimeProduct.STREAM_SOURCES) provenance.put(source, selection.sourceDigests().get(source));
                for (var entry : checkedEmission.sources().entrySet())
                    javaFiles.add(write(sources.resolve(entry.getKey()), entry.getValue().getBytes(StandardCharsets.UTF_8)));
            }
            if (mixedFloat != null) {
                for (var name : List.of("parseFloat", "formatFloat", "StringBuilder", "Span", "Range", "Measure", "ParseException", "Exception")) {
                    var path = "language/src/ceylon/language/" + name + ".ceylon";
                    provenance.put(path, Objects.requireNonNull(selection.sourceDigests().get(path), path));
                }
                provenance.put(FloatDirectRuntimeProduct.EXCEPTION_UPSTREAM, FloatDirectRuntimeProduct.EXCEPTION_UPSTREAM_DIGEST);
            }
            var runtimeModel = product == Product.MODULE_DESCRIPTORS
                    ? RuntimeModelProduct.stage(sources.resolve("runtime-model"), javaFiles, resources, typeMetamodel,
                            registeredMixed ? sources.resolve(PRIMITIVE_ARRAY_NON_NULL.resource()) : null, registeredMixed,
                            openNominal == null ? null : openNominal.recipes()) : null;
            var binaryDescriptors = runtimeModel == null ? null
                    : BinaryDescriptorProduct.stage(sources, javaFiles, descriptors);
            if (registeredMixed)
                InternalMapRuntimeProduct.stage(sources, javaFiles, selection, registeredSources.internalMap(), provenance,
                        checkedSummary, checkedKeys, mapItems, correspondenceCompanion, iterableCompanion);
            var metamodel = typeMetamodel ? TypeMetamodelProduct.stage(stage, sources, javaFiles,
                    selection, registeredSources.typeLiteral(), resources, provenance, registeredMixed) : null;
            if (declarationContainers != null) declarationContainers.stage(sources, stage.resolve("declaration-inputs"), javaFiles,
                    registeredSources.declarationWrappers(), provenance, selection.sourceDigests());
            if (typeParameters != null) typeParameters.stage(sources, stage.resolve("type-parameter-inputs"), javaFiles,
                    registeredSources.declarationWrappers(), provenance);
            if (appliedInterface != null) appliedInterface.stage(sources, javaFiles, registeredSources.declarationWrappers(), provenance);
            if (appliedClass != null) appliedClass.stage(sources, javaFiles, registeredSources.declarationWrappers(), provenance);
            if (openNominal != null) openNominal.stage(sources, javaFiles, registeredSources.declarationWrappers(), provenance);
            if (iterableLoops != null) javaFiles.addAll(checkedAllocation.stageInto(sources, javaFiles, provenance));
            if (nativeInventory != null) nativeInventory.verifyProvenance(provenance);
            if (checkedAllocation != null) checkedAllocation.verifyStaged(sources, javaFiles);
            var listener = new DiagnosticCollector<JavaFileObject>();
            var writer = new StringWriter();
            if (!IsolatedJavac.compile(javaFiles, classes, List.of(), listener, writer, manager -> manager))
                throw new IllegalStateException("Language library javac failed: " + listener.getDiagnostics() + "\n" + writer);
            if (iterableLoops != null) checkedAllocation.verifySourceOutputs(classes);
            if (checkedAllocation != null) checkedAllocation.verifyDispatches(classes);
            if (checkedSummary != null) checkedSummary.record(classes);
            if (checkedKeys != null) checkedKeys.record(classes);
            if (declarationContainers != null) declarationContainers.record(classes);
            if (typeParameters != null) typeParameters.record(classes);
            if (mapItems != null) mapItems.record(classes, provenance);
            if (appliedInterface != null) appliedInterface.record(classes);
            if (appliedClass != null) appliedClass.record(classes);
            if (iterableLoops != null) iterableLoops.record(classes);
            if (enumerations != null) enumerations.record(classes);
            if (iterableCompanion != null) iterableCompanion.record(classes);
            if (correspondenceCompanion != null) correspondenceCompanion.record(classes);
            if (searchableList != null) searchableList.record(classes);
            if (nativeThrowables != null) nativeThrowables.record(classes);
            if (openNominal != null) openNominal.record(classes);
            if (callableSequences != null) callableSequences.record(classes);
            if (boxedOrdering && !jvmLeaves)
                LanguageRuntime.verifyComparisonPayload(classes, Set.of("ceylon/language/Comparable.class",
                        "ceylon/language/smallest_.class", "ceylon/language/largest_.class"));
            verifyBindings(classes, checked.nativeName(), product, floatSlots, directSlots, selectedContextual, selectedString);
            var record = new StringBuilder("upstream-revision\t").append(REVISION).append('\n');
            provenance.forEach((path, digest) -> record.append(digest).append('\t').append(path).append('\n'));
            write(classes.resolve(RECORDS + "library-sources.tsv"), record.toString().getBytes(StandardCharsets.UTF_8));
            if (jvmLeaves) {
                write(classes.resolve(RECORDS + "jvm-leaf-bindings.tsv"), leafBindings.toString().getBytes(StandardCharsets.UTF_8));
                write(classes.resolve(RECORDS + "jvm-leaf-source-map.tsv"), leafMap.toString().getBytes(StandardCharsets.UTF_8));
            }
            if (contextual != null) write(classes.resolve(RECORDS + ContextualRuntimeProduct.SOURCE_MAP),
                    contextual.sourceMap().getBytes(StandardCharsets.UTF_8));
            if (category != null) write(classes.resolve(RECORDS + CategoryRuntimeProduct.BINDINGS),
                    category.bindings().getBytes(StandardCharsets.UTF_8));
            if (selectedArray != null) write(classes.resolve(RECORDS + SelectedArrayRuntimeProduct.BINDINGS),
                    selectedArray.bindings().getBytes(StandardCharsets.UTF_8));
            if (selectedSequence != null) {
                write(classes.resolve(RECORDS + SelectedSequenceRuntimeProduct.BINDINGS),
                        selectedSequence.bindings().getBytes(StandardCharsets.UTF_8));
                write(classes.resolve(RECORDS + SelectedSequenceRuntimeProduct.ITERABLE_SEQUENCE_BINDINGS),
                        selectedSequence.iterableBindings().getBytes(StandardCharsets.UTF_8));
                write(classes.resolve(RECORDS + SelectedSequenceRuntimeProduct.ITERABLE_COLLECT_BINDINGS),
                        selectedSequence.collectBindings().getBytes(StandardCharsets.UTF_8));
                write(classes.resolve(RECORDS + SelectedSequenceRuntimeProduct.SLICE_BINDINGS),
                        selectedSequence.sliceBindings().getBytes(StandardCharsets.UTF_8));
                write(classes.resolve(RECORDS + SelectedSpanRuntimeProduct.BINDINGS),
                        selectedSequence.spanBindings().getBytes(StandardCharsets.UTF_8));
            }
            var numericBindings = checkedNumber == null ? null : checkedNumber.bindings(classes);
            if (numericBindings != null) write(classes.resolve(RECORDS + CheckedNumericRuntimeProduct.BINDINGS),
                    numericBindings.getBytes(StandardCharsets.UTF_8));
            var orderingBindings = checkedOrdering == null ? null : checkedOrdering.bindings(classes);
            if (orderingBindings != null) write(classes.resolve(RECORDS + CheckedOrderingRuntimeProduct.BINDINGS),
                    orderingBindings.getBytes(StandardCharsets.UTF_8));
            var nativeBindings = nativeInventory == null ? null : nativeInventory.reconcile(classes);
            if (nativeBindings != null) {
                write(classes.resolve(RECORDS + NativeSourceInventory.RECORD), nativeInventory.record().getBytes(StandardCharsets.UTF_8));
                write(classes.resolve(RECORDS + NativeSourceInventory.BINDINGS), nativeBindings.helpers().getBytes(StandardCharsets.UTF_8));
                write(classes.resolve(RECORDS + NativeSourceInventory.METADATA_BINDINGS), nativeBindings.metadata().getBytes(StandardCharsets.UTF_8));
                write(classes.resolve(RECORDS + NativeSourceInventory.METAMODEL_BINDINGS), nativeBindings.metamodel().getBytes(StandardCharsets.UTF_8));
            }
            var primitiveArrayBindings = selectedString ? PrimitiveArrayRuntimeProduct.bindings(selectedNative.wrappers(), classes) : null;
            var primitiveViewBindings = selectedString ? PrimitiveArrayRuntimeProduct.viewBindings(
                    selectedNative.wrappers(), classes, ARRAY_NATIVE.upstream(), ARRAY_NATIVE.digest()) : null;
            var ceylonViewBindings = selectedString ? PrimitiveArrayRuntimeProduct.ceylonViewBindings(
                    selectedNative.wrappers(), classes, ARRAY_NATIVE.upstream(), ARRAY_NATIVE.digest()) : null;
            var scalarBindings = selectedString ? SelectedScalarRuntimeProduct.bindings(classes, provenance) : null;
            if (primitiveArrayBindings != null) write(classes.resolve(RECORDS + PrimitiveArrayRuntimeProduct.BINDINGS),
                    primitiveArrayBindings.getBytes(StandardCharsets.UTF_8));
            if (primitiveViewBindings != null) write(classes.resolve(RECORDS + PrimitiveArrayRuntimeProduct.VIEW_BINDINGS),
                    primitiveViewBindings.getBytes(StandardCharsets.UTF_8));
            if (ceylonViewBindings != null) write(classes.resolve(RECORDS + PrimitiveArrayRuntimeProduct.CEYLON_VIEW_BINDINGS),
                    ceylonViewBindings.getBytes(StandardCharsets.UTF_8));
            var checkedBindings = checkedEmission == null ? null : checkedEmission.bindings() + CheckedEmissionRuntimeProduct.nativeBinding();
            if (checkedBindings != null) write(classes.resolve(RECORDS + CheckedEmissionRuntimeProduct.BINDINGS),
                    checkedBindings.getBytes(StandardCharsets.UTF_8));
            if (checkedEmission != null) write(classes.resolve(RECORDS + CheckedEmissionRuntimeProduct.GENERIC_BINDINGS),
                    checkedEmission.genericBindings().getBytes(StandardCharsets.UTF_8));
            if (checkedEmission != null) write(classes.resolve(RECORDS + CheckedEmissionRuntimeProduct.ANNOTATION_BINDINGS),
                    checkedEmission.annotationBindings().getBytes(StandardCharsets.UTF_8));
            if (checkedEmission != null) write(classes.resolve(RECORDS + CheckedEmissionRuntimeProduct.STREAM_BINDINGS),
                    checkedEmission.streamBindings().getBytes(StandardCharsets.UTF_8));
            if (serialization != null) write(classes.resolve(RECORDS + PrimitiveIterableRuntimeProduct.OWNERS),
                    serialization.iterableBindings().getBytes(StandardCharsets.UTF_8));
            if (serialization != null) write(classes.resolve(RECORDS + SerializationHelpersRuntimeProduct.BINDINGS),
                    serialization.bindings().getBytes(StandardCharsets.UTF_8));
            if (operatingSystem != null) write(classes.resolve(RECORDS + OperatingSystemRuntimeProduct.BINDINGS),
                    operatingSystem.bindings().getBytes(StandardCharsets.UTF_8));
            if (iterator) write(classes.resolve(RECORDS + "iterator-binding.tsv"), ("owner\tparameter\tvariance\tformal\tlogical-result\tdescriptor\n"
                    + "ceylon.language.Iterator\tElement\tout\tnext\tElement|Finished\t()Ljava/lang/Object;\n").getBytes(StandardCharsets.UTF_8));
            for (var entry : runtimeRecords.entrySet())
                write(classes.resolve(RECORDS + entry.getKey()), entry.getValue().getBytes(StandardCharsets.UTF_8));
            for (var entry : nominalRecords.entrySet())
                write(classes.resolve(RECORDS + entry.getKey()), entry.getValue().getBytes(StandardCharsets.UTF_8));
            if (character) write(classes.resolve(RECORDS + CharacterRuntimeProduct.BINDINGS), characterBindings.getBytes(StandardCharsets.UTF_8));
            if (emptySequence) write(classes.resolve(RECORDS + EmptySequenceRuntimeProduct.BINDINGS), emptyBindings.getBytes(StandardCharsets.UTF_8));
            if (tuple) write(classes.resolve(RECORDS + TupleRuntimeProduct.BINDINGS), tupleBindings.getBytes(StandardCharsets.UTF_8));
            if (emptyOrSingleton) write(classes.resolve(RECORDS + EmptyOrSingletonRuntimeProduct.BINDINGS), optionalBindings.getBytes(StandardCharsets.UTF_8));
            if (singleton) write(classes.resolve(RECORDS + SingletonRuntimeProduct.BINDINGS), singletonBindings.getBytes(StandardCharsets.UTF_8));
            if (optionalSingleton) write(classes.resolve(RECORDS + SingletonRuntimeProduct.OPTIONAL_BINDINGS), optionalDescriptorBindings.getBytes(StandardCharsets.UTF_8));
            if (fixedUnaryCallable) write(classes.resolve(RECORDS + CallableRuntimeProduct.BINDINGS),
                    CallableRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            if (singletonMap) write(classes.resolve(RECORDS + SingletonMapRuntimeProduct.BINDINGS),
                    SingletonMapRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            if (iterableMap) write(classes.resolve(RECORDS + IterableMapRuntimeProduct.BINDINGS),
                    IterableMapRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            if (string) write(classes.resolve(RECORDS + StringRuntimeProduct.BINDINGS),
                    StringRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            if (everyPair) write(classes.resolve(RECORDS + EveryPairRuntimeProduct.BINDINGS),
                    EveryPairRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            if (listPrefix) write(classes.resolve(RECORDS + ListPrefixRuntimeProduct.BINDINGS),
                    ListPrefixRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            if (floatSingleton) write(classes.resolve(RECORDS + SingletonRuntimeProduct.FLOAT_BINDINGS),
                    SingletonRuntimeProduct.FLOAT_RECORD.getBytes(StandardCharsets.UTF_8));
            if (byteSingleton) write(classes.resolve(RECORDS + SingletonRuntimeProduct.BYTE_BINDINGS),
                    SingletonRuntimeProduct.BYTE_RECORD.getBytes(StandardCharsets.UTF_8));
            if (additive || selectedString) write(classes.resolve(RECORDS + AdditiveRuntimeProduct.BINDINGS),
                    AdditiveRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            if (binaryBindings != null) write(classes.resolve(RECORDS + BinaryRuntimeProduct.BINDINGS), binaryBindings.getBytes(StandardCharsets.UTF_8));
            if (boxedByte || selectedString) write(classes.resolve(RECORDS + ByteRuntimeProduct.BINDINGS),
                    ByteRuntimeProduct.bindings(selectedString ? SelectedScalarRuntimeProduct.checkedByte(selection)
                            : checked.nativeNumbers().bytes()).getBytes(StandardCharsets.UTF_8));
            if (scalarBindings != null) write(classes.resolve(RECORDS + SelectedScalarRuntimeProduct.BINDINGS),
                    scalarBindings.getBytes(StandardCharsets.UTF_8));
            if (numberProtocols) write(classes.resolve(RECORDS + NumberRuntimeProduct.BINDINGS),
                    numberBindings.getBytes(StandardCharsets.UTF_8));
            if (floatProtocols) write(classes.resolve(RECORDS + FloatProtocolRuntimeProduct.BINDINGS),
                    FloatProtocolRuntimeProduct.bindings(floatSlots, floatDirect).getBytes(StandardCharsets.UTF_8));
            if (nativeFloatAggregates) write(classes.resolve(RECORDS + FloatNativeAggregateRuntimeProduct.BINDINGS),
                    FloatNativeAggregateRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            else if (aggregates != null) write(classes.resolve(RECORDS + FloatAggregateRuntimeProduct.BINDINGS),
                    aggregates.bindings().getBytes(StandardCharsets.UTF_8));
            if (pairBindings != null) write(classes.resolve(RECORDS + FloatPairRuntimeProduct.BINDINGS),
                    pairBindings.getBytes(StandardCharsets.UTF_8));
            if (floatDirect) write(classes.resolve(RECORDS + FloatDirectRuntimeProduct.BINDINGS),
                    FloatDirectRuntimeProduct.bindings(directSlots).getBytes(StandardCharsets.UTF_8));
            var mixedFloatBindings = mixedFloat == null ? null : MixedFloatRuntimeProduct.bindings(classes, selection, mixedSlots);
            if (mixedFloatBindings != null) {
                write(classes.resolve(RECORDS + MixedFloatRuntimeProduct.BINDINGS), mixedFloatBindings.getBytes(StandardCharsets.UTF_8));
                write(classes.resolve(RECORDS + StringBuilderRuntimeProduct.BINDINGS), mixedBuilderBindings.getBytes(StandardCharsets.UTF_8));
            }
            var integerParserBindings = selectedString ? IntegerParserRuntimeProduct.bindings(classes, selection, selectedNative.integer(), selectedNative.string()) : null;
            if (integerParserBindings != null) write(classes.resolve(RECORDS + IntegerParserRuntimeProduct.BINDINGS),
                    integerParserBindings.getBytes(StandardCharsets.UTF_8));
            String completeIntegerBindings = null;
            if (selectedString) {
                var original = stage.resolve("integer-provenance/Integer.java");
                write(original, selectedNative.integer());
                completeIntegerBindings = IntegerCompleteRuntimeProduct.bindings(original, classes, selection);
                write(classes.resolve(RECORDS + IntegerCompleteRuntimeProduct.BINDINGS),
                        completeIntegerBindings.getBytes(StandardCharsets.UTF_8));
            }
            if (completeFloat) write(classes.resolve(RECORDS + FloatCompleteRuntimeProduct.BINDINGS),
                    FloatCompleteRuntimeProduct.bindings(checked.nativeNumbers(), directSlots).getBytes(StandardCharsets.UTF_8));
            if (nativeFloatExtrema) write(classes.resolve(RECORDS + FloatNativeExtremaRuntimeProduct.BINDINGS),
                    FloatNativeExtremaRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            else if (extrema != null) write(classes.resolve(RECORDS + FloatExtremaRuntimeProduct.BINDINGS),
                    extrema.bindings().getBytes(StandardCharsets.UTF_8));
            if (floatParseResult) write(classes.resolve(RECORDS + LinkedFloatParseResult.BINDINGS),
                    LinkedFloatParseResult.RECORD.getBytes(StandardCharsets.UTF_8));
            if (floatParser) write(classes.resolve(RECORDS + FloatParserRuntimeProduct.BINDINGS),
                    FloatParserRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            if (floatParse) write(classes.resolve(RECORDS + FloatParseRuntimeProduct.BINDINGS),
                    FloatParseRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            if (builderBindings != null) write(classes.resolve(RECORDS + StringBuilderRuntimeProduct.BINDINGS),
                    builderBindings.getBytes(StandardCharsets.UTF_8));
            if (formatHelpers) write(classes.resolve(RECORDS + FloatFormatHelpersRuntimeProduct.BINDINGS),
                    FloatFormatHelpersRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            if (floatFormat) write(classes.resolve(RECORDS + FloatFormatHelpersRuntimeProduct.FORMAT_BINDINGS),
                    FloatFormatHelpersRuntimeProduct.formatRecord().getBytes(StandardCharsets.UTF_8));
            if (floatIndexed) write(classes.resolve(RECORDS + FloatIndexedRuntimeProduct.BINDINGS),
                    FloatIndexedRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            if (floatArray) write(classes.resolve(RECORDS + FloatArrayRuntimeProduct.BINDINGS),
                    FloatArrayRuntimeProduct.RECORD.getBytes(StandardCharsets.UTF_8));
            if (floatArrayOperations) write(classes.resolve(RECORDS + FloatArrayRuntimeProduct.OPERATIONS),
                    FloatArrayRuntimeProduct.OPERATIONS_RECORD.getBytes(StandardCharsets.UTF_8));
            if (descriptors != null) write(classes.resolve(LanguageDescriptorRecord.PATH), LanguageDescriptorRecord.encode(descriptors));
            if (runtimeModel != null) {
                runtimeModel.record(classes, stringDeclaration.getQualifiedNameString(), provenance, STRING_PIN.upstream(), STRING_PIN.digest());
                NominalModelBindings.record(classes, checked, provenance);
                NominalDescriptorProduct.record(classes);
                binaryDescriptors.record(classes);
                if (metamodel != null) metamodel.record(classes, registeredSources.tuple());
            }
            if (registeredMixed) InternalMapRuntimeProduct.record(classes, selection);
            if (boxedComparison) writeOrderingRecords(classes, boxedOrdering, jvmLeaves, iterator, runtimeObjects, nominal,
                    character, emptySequence, tuple, emptyOrSingleton, singleton, optionalSingleton, fixedUnaryCallable, singletonMap, iterableMap, string, everyPair, listPrefix, boxedFloat, floatSingleton, additive, binary, boxedByte, byteSingleton, numberProtocols, floatProtocols, floatAggregates, floatPair, floatDirect, floatExtrema, floatParser, floatIndexed, floatArray, floatArrayOperations, nativeFloatAggregates, nativeFloatExtrema, completeFloat, selectedContextual, selectedString, typeMetamodel);
            if (registeredMixed) LanguageRuntime.verifyInternalMapPayload(classes);
            else if (selectedString) LanguageRuntime.verifyCompleteIntegerPayload(classes);
            else if (selectedContextual) LanguageRuntime.verifyContextualPayload(classes);
            else if (completeFloat) LanguageRuntime.verifyCompleteFloatPayload(classes);
            else if (nativeFloatExtrema) LanguageRuntime.verifyNativeFloatExtremaPayload(classes);
            else if (nativeFloatAggregates) LanguageRuntime.verifyNativeFloatAggregatesPayload(classes);
            else if (floatArrayOperations) LanguageRuntime.verifyFloatArrayOperationsPayload(classes);
            else if (floatArray) LanguageRuntime.verifyFloatArrayPayload(classes);
            else if (floatIndexed) LanguageRuntime.verifyFloatIndexedPayload(classes);
            else if (floatFormat) LanguageRuntime.verifyFloatFormatPayload(classes);
            else if (formatHelpers) LanguageRuntime.verifyFloatFormatHelpersPayload(classes);
            else if (stringBuilder) LanguageRuntime.verifyStringBuilderPayload(classes);
            else if (floatParse) LanguageRuntime.verifyFloatParsePayload(classes);
            else if (floatParser) LanguageRuntime.verifyFloatParserPayload(classes);
            else if (floatParseResult) LanguageRuntime.verifyFloatParseResultPayload(classes);
            else if (floatExtrema) LanguageRuntime.verifyFloatExtremaPayload(classes);
            else if (floatDirect) LanguageRuntime.verifyFloatDirectPayload(classes);
            else if (floatPair) LanguageRuntime.verifyFloatPairPayload(classes);
            else if (floatAggregates) LanguageRuntime.verifyFloatAggregatesPayload(classes);
            else if (floatProtocols) LanguageRuntime.verifyFloatProtocolsPayload(classes);
            else if (numberProtocols) LanguageRuntime.verifyNumberProtocolsPayload(classes);
            else if (byteSingleton) LanguageRuntime.verifyByteSingletonPayload(classes);
            else if (boxedByte) LanguageRuntime.verifyBoxedBytePayload(classes);
            else if (binary) LanguageRuntime.verifyBinaryPayload(classes);
            else if (additive) LanguageRuntime.verifyAdditivePayload(classes);
            else if (floatSingleton) LanguageRuntime.verifyFloatSingletonPayload(classes);
            else if (boxedFloat) LanguageRuntime.verifyBoxedFloatPayload(classes);
            else if (runtimeModel != null) {
                if (typeMetamodel) LanguageRuntime.verifyEntryTuplePayload(classes);
                else LanguageRuntime.verifyRuntimeModelPayload(classes, false);
            }
            else if (listPrefix) LanguageRuntime.verifyListPrefixPayload(classes);
            else if (everyPair) LanguageRuntime.verifyEveryPairPayload(classes);
            else if (string) LanguageRuntime.verifyStringPayload(classes);
            else if (iterableMap) LanguageRuntime.verifyIterableMapPayload(classes);
            else if (singletonMap) LanguageRuntime.verifySingletonMapPayload(classes);
            else if (fixedUnaryCallable) LanguageRuntime.verifyFixedUnaryCallablePayload(classes);
            else if (optionalSingleton) LanguageRuntime.verifyOptionalSingletonPayload(classes);
            else if (singleton) LanguageRuntime.verifySingletonPayload(classes);
            else if (emptyOrSingleton) LanguageRuntime.verifyEmptyOrSingletonPayload(classes);
            else if (tuple) LanguageRuntime.verifyTuplePayload(classes);
            else if (emptySequence) LanguageRuntime.verifyEmptySequencePayload(classes);
            else if (character) LanguageRuntime.verifyCharacterPayload(classes);
            else if (nominal) LanguageRuntime.verifyNominalPayload(classes);
            else if (runtimeObjects) LanguageRuntime.verifyRuntimeObjectsPayload(classes);
            else if (iterator) LanguageRuntime.verifyIteratorPayload(classes);
            if (jvmLeaves && !iterator) LanguageRuntime.verifyJvmLeavesPayload(classes);
            boolean report = selection != null && !typeMetamodel;
            var publication = !report ? stage : Files.createDirectory(stage.resolve("publication"));
            var jar = publication.resolve(selectedString ? "string.jar"
                    : selectedContextual ? "contextual.jar" : !report ? "library.jar" : "leaves.jar");
            packageClasses(classes, jar, registeredMixed);
            if (report && selectedString) for (var wrapper : selectedNative.wrappers())
                write(publication.resolve("generated/" + wrapper.path() + ".java"), wrapper.source().getBytes(StandardCharsets.UTF_8));
            if (report)
                LanguageSelectionReport.write(publication.resolve("selection.tsv"), selection, leafBodies, contextual, category,
                        selectedArray, selectedSequence, operatingSystem, primitiveArrayBindings, primitiveViewBindings,
                        ceylonViewBindings, scalarBindings, serialization, checkedEmission, checkedBindings, nativeBindings, checkedOrdering, orderingBindings, checkedNumber, numericBindings, mixedFloatBindings, integerParserBindings, completeIntegerBindings, jar);
            var inspection = inspect
                    ? AllocationInspection.inspect(selection, nativeInventory, checkedAllocation, provenance, sources, classes) : null;
            new OutputPublication().publish(report ? publication : jar, output);
            return inspection;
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

    private static Pin languageNative(String path, String digest) {
        return new Pin(path, "language/runtime/" + path, digest);
    }

    static byte[] appendUtilMember(byte[] util, byte[] excerpt) throws IOException {
        var source = new String(util, StandardCharsets.UTF_8);
        if (!source.endsWith("}\n")) throw new IOException("Unexpected selected Util source");
        return (source.substring(0, source.length() - 2) + "\n" + new String(excerpt, StandardCharsets.UTF_8) + "}\n")
                .getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] readBuildInput(Pin pin, SelectedNative selected, Function<String, InputStream> resources) throws IOException {
        if (selected == null || !pin.resource().startsWith(METADATA)) return readPinned(pin, resources);
        var bytes = selected.admitted().get(pin);
        if (bytes == null) throw new IOException("Metadata input differs from the selected catalog: " + pin.upstream());
        return bytes;
    }

    private static byte[] readPinned(Pin pin, Function<String, InputStream> resources) throws IOException {
        try (var input = resources.apply(pin.resource())) {
            if (input == null) throw new IOException("Missing pinned library input: " + pin.upstream());
            var bytes = input.readAllBytes();
            if (!NativeNumbers.digest(bytes).equals(pin.digest()))
                throw new IOException("Pinned library input mismatch: " + pin.upstream());
            return bytes;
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

    private static void verifyBindings(Path classes, String name, Product product,
            List<FloatProtocolRuntimeProduct.Slot> floatSlots, List<FloatDirectRuntimeProduct.Slot> directSlots,
            boolean contextual, boolean selectedString) throws IOException {
        var urls = new URL[] {classes.toUri().toURL()};
        try (var loader = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader())) {
            var lookup = MethodHandles.publicLookup();
            var owner = Class.forName("ceylon.language." + name + "_", false, loader);
            lookup.findStatic(owner, name, MethodType.methodType(String.class, Object.class));
            if (product != Product.MINIMAL) {
                var integer = Class.forName("ceylon.language.Integer", false, loader);
                lookup.findStatic(integer, "instance", MethodType.methodType(integer, long.class));
                lookup.findVirtual(integer, "longValue", MethodType.methodType(long.class));
            }
            if (product.ordinal() >= Product.BOXED_FLOAT.ordinal()) {
                var floating = Class.forName(LanguageRuntime.FLOAT, false, loader);
                var descriptor = Class.forName(LanguageRuntime.TYPE_DESCRIPTOR, false, loader);
                lookup.findConstructor(floating, MethodType.methodType(void.class, double.class));
                lookup.findStatic(floating, "instance", MethodType.methodType(floating, double.class));
                lookup.findVirtual(floating, "doubleValue", MethodType.methodType(double.class));
                lookup.findVirtual(floating, "$getType$", MethodType.methodType(descriptor));
                lookup.findStaticGetter(floating, "$TypeDescriptor$", descriptor);
                floating.getDeclaredMethod("equals", Object.class);
                floating.getDeclaredMethod("hashCode");
            }
            if (product.ordinal() >= Product.ITERATOR.ordinal()) {
                var ownerType = Class.forName(LanguageRuntime.ITERATOR, false, loader);
                if (!ownerType.isInterface() || ownerType.getTypeParameters().length != 1 || ownerType.getMethods().length != 1)
                    throw new IllegalStateException("Expected the original Iterator interface and formal next");
                lookup.findVirtual(ownerType, "next", MethodType.methodType(Object.class));
            }
            if (product.ordinal() >= Product.JVM_LEAVES.ordinal()) {
                for (var leaf : VerifiedJvmLeaves.Leaf.values()) {
                    var projected = Class.forName(leaf.owner(), false, loader);
                    lookup.findStatic(projected, leaf.member(), MethodType.fromMethodDescriptorString(leaf.descriptor(), loader));
                }
            }
            if (product.ordinal() >= Product.RUNTIME_OBJECTS.ordinal()) RuntimeObjectProduct.verify(loader);
            if (product.ordinal() >= Product.NOMINAL_DESCRIPTORS.ordinal()) NominalRuntimeProduct.verify(loader);
            boolean character = product.ordinal() >= Product.CHARACTER.ordinal();
            if (character) CharacterRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.EMPTY_SEQUENCE.ordinal()) EmptySequenceRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.ONE_ELEMENT_TUPLE.ordinal()) TupleRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.EMPTY_OR_SINGLETON.ordinal()) EmptyOrSingletonRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.SINGLETON.ordinal()) SingletonRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.OPTIONAL_SINGLETON.ordinal()) SingletonRuntimeProduct.verifyOptional(loader);
            if (product.ordinal() >= Product.FLOAT_SINGLETON.ordinal()) SingletonRuntimeProduct.verifyFloat(loader);
            if (product.ordinal() >= Product.ADDITIVE_PROTOCOLS.ordinal()) AdditiveRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.BINARY_PROTOCOL.ordinal()) BinaryRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.BOXED_BYTE.ordinal()) ByteRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.BYTE_SINGLETON.ordinal())
                SingletonRuntimeProduct.verifyByte(loader);
            if (!floatSlots.isEmpty()) FloatProtocolRuntimeProduct.verify(loader, floatSlots, product == Product.COMPLETE_FLOAT_OWNER);
            if (product == Product.COMPLETE_FLOAT_OWNER) FloatCompleteRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.FLOAT_AGGREGATES.ordinal()) FloatAggregateRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.FLOAT_PAIR_EXTREMA.ordinal()) FloatPairRuntimeProduct.verify(loader);
            if (!directSlots.isEmpty()) FloatDirectRuntimeProduct.verify(loader, directSlots);
            if (product.ordinal() >= Product.FLOAT_STREAM_EXTREMA.ordinal()) FloatExtremaRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.FLOAT_PARSE_RESULT.ordinal()) LinkedFloatParseResult.verify(loader);
            if (product.ordinal() >= Product.FLOAT_PARSER_INPUTS.ordinal())
                FloatParserRuntimeProduct.verify(loader, product.ordinal() >= Product.FLOAT_PARSE.ordinal());
            if (product.ordinal() >= Product.FLOAT_PARSE.ordinal()) FloatParseRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.STRING_BUILDER.ordinal()) StringBuilderRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.FLOAT_ARRAY.ordinal())
                FloatArrayRuntimeProduct.verify(loader, product.ordinal() >= Product.FLOAT_ARRAY_OPERATIONS.ordinal());
            if (product.ordinal() >= Product.FLOAT_INDEXED.ordinal()) FloatIndexedRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.FLOAT_FORMAT.ordinal()) FloatFormatHelpersRuntimeProduct.verifyFormat(loader);
            if (product.ordinal() >= Product.FLOAT_FORMAT_HELPERS.ordinal()) {
                FloatFormatHelpersRuntimeProduct.verify(loader);
                CharacterSpanRuntimeProduct.verify(loader);
                StringRuntimeProduct.verifyFormatText(loader);
            }
            if (product.ordinal() >= Product.FIXED_UNARY_CALLABLE.ordinal()) CallableRuntimeProduct.verify(loader);
            if (contextual) ContextualRuntimeProduct.verify(loader);
            if (selectedString) {
                FloatCompleteRuntimeProduct.verify(loader);
                FloatParseRuntimeProduct.verify(loader);
                FloatParserRuntimeProduct.verify(loader, true);
                FloatFormatHelpersRuntimeProduct.verify(loader);
                StringBuilderRuntimeProduct.verify(loader);
                CharacterSpanRuntimeProduct.verify(loader);
                AdditiveRuntimeProduct.verify(loader);
                BinaryRuntimeProduct.verify(loader);
                ByteRuntimeProduct.verify(loader);
                SelectedScalarRuntimeProduct.verify(loader);
                CategoryRuntimeProduct.verify(loader);
                SelectedArrayRuntimeProduct.verify(loader);
                SelectedSequenceRuntimeProduct.verify(loader);
                SelectedSpanRuntimeProduct.verify(loader);
                OperatingSystemRuntimeProduct.verify(loader);
                PrimitiveArrayRuntimeProduct.verify(loader);
                SerializationHelpersRuntimeProduct.verify(loader);
            }
            if (product.ordinal() >= Product.SINGLETON_MAP.ordinal()) SingletonMapRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.ITERABLE_MAP.ordinal()) IterableMapRuntimeProduct.verify(loader, selectedString);
            if (product.ordinal() >= Product.STRING.ordinal()) StringRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.EVERY_PAIR.ordinal()) EveryPairRuntimeProduct.verify(loader);
            if (product.ordinal() >= Product.LIST_PREFIX.ordinal()) ListPrefixRuntimeProduct.verify(loader);
            if (product != Product.MINIMAL && product != Product.BOXED_INTEGER) {
                var comparison = Class.forName("ceylon.language.Comparison", false, loader);
                lookup.findVirtual(comparison, "getString", MethodType.methodType(String.class));
                lookup.findVirtual(comparison, "getReversed", MethodType.methodType(comparison));
                if (!comparison.isSealed()) throw new IllegalStateException("Expected sealed Comparison base");
                var permitted = Set.of(comparison.getPermittedSubclasses());
                if (permitted.size() != 3) throw new IllegalStateException("Expected three sealed Comparison cases");
                for (var caseName : List.of("equal_", "larger_", "smaller_")) {
                    var singleton = Class.forName("ceylon.language." + caseName, false, loader);
                    if (!permitted.contains(singleton)) throw new IllegalStateException("Unexpected Comparison case: " + caseName);
                    lookup.findStatic(singleton, "get_", MethodType.methodType(singleton));
                }
                if (product != Product.BOXED_COMPARISON) {
                    var comparable = verifyComparableBinding(loader, comparison, character);
                    for (var method : List.of("smallest", "largest")) {
                        var extremum = Class.forName("ceylon.language." + method + "_", false, loader);
                        lookup.findStatic(extremum, method, MethodType.methodType(comparable, comparable, comparable));
                    }
                }
            }
        } catch (ReflectiveOperationException | LinkageError failure) {
            var description = product != Product.MINIMAL && product != Product.BOXED_INTEGER
                    ? "Language binding mismatch" : "Native language binding mismatch";
            throw new IllegalStateException(description + ": " + failure, failure);
        }
    }

    private static Class<?> verifyComparableBinding(ClassLoader loader, Class<?> comparison, boolean generic) throws ReflectiveOperationException {
        var comparable = Class.forName(LanguageRuntime.COMPARABLE, false, loader);
        var compare = comparable.getMethod("compare", Object.class);
        if (!comparable.isInterface() || comparable.getInterfaces().length != 0 || comparable.getMethods().length != (generic ? 6 : 5)
                || !Modifier.isAbstract(compare.getModifiers()) || compare.getReturnType() != comparison)
            throw new IllegalStateException("Expected original Comparable formal compare(Object)");
        for (var name : List.of("largerThan", "smallerThan", "notSmallerThan", "notLargerThan")) {
            var method = comparable.getMethod(name, Object.class);
            if (!method.isDefault() || method.getReturnType() != boolean.class)
                throw new IllegalStateException("Expected original Comparable default " + name);
        }
        return comparable;
    }

    private static void writeOrderingRecords(Path classes, boolean comparable, boolean jvmLeaves, boolean iterator,
            boolean runtimeObjects, boolean nominal, boolean character, boolean emptySequence, boolean tuple,
            boolean emptyOrSingleton, boolean singleton, boolean optionalSingleton, boolean fixedUnaryCallable,
            boolean singletonMap, boolean iterableMap, boolean string, boolean everyPair, boolean listPrefix, boolean boxedFloat, boolean floatSingleton,
            boolean additive, boolean binary, boolean boxedByte, boolean byteSingleton, boolean numberProtocols, boolean floatProtocols, boolean floatAggregates, boolean floatPair, boolean floatDirect, boolean floatExtrema, boolean floatParser,
            boolean floatIndexed, boolean floatArray, boolean floatArrayOperations, boolean nativeFloatAggregates,
            boolean nativeFloatExtrema, boolean completeFloat, boolean contextual, boolean selectedString, boolean typeMetamodel) throws IOException {
        var omissions = """
                omitted\treason
                ceylon.language.Basic\tImplicit superclass uses the Java Object carrier
                """ + (comparable ? "" : "ceylon.language.Comparable\tReferenced by documentation only\n") + """
                ceylon.language.Object\tImplicit superclass uses java.lang.Object
                """ + (string ? "" : "ceylon.language.String\tString state and results use java.lang.String\n") + (nominal ? "ceylon.language.meta.*\tNo metamodel in this projection\n"
                        : "ceylon.language.meta.*\tNo metamodel or reified type descriptors in this projection\n") + """
                Comparison annotations: by, see, since, tagged\tChecked metadata is omitted from the Java projection
                """;
        if (jvmLeaves) omissions += """
                identityHash JS body and _BasicId	Only the checked JVM implementation is selected
                infinity JS body	Only the checked JVM implementation is selected
                identityHash and infinity documentation and annotations	Checked metadata is omitted from these JVM projections
                ceylon.language.Identifiable	Checked identity parameter uses the unboxed java.lang.Object reference
                Full JVM language target	Remaining source, native, generated, descriptor and resource outputs are accounted for in the R4 target inventory
                """;
        if (comparable) omissions += """
                Comparable annotations: by, see, since, tagged\tChecked metadata is omitted from the Java projection
                Comparable.Other\tChecked self bound and variance erase to java.lang.Object in Java method parameters
                Comparable see targets: sort, max, min\tReferenced by documentation only
                Extrema annotations: see, tagged\tChecked metadata is omitted from the Java projection
                Extrema.Element self bound\tThe Java generic bound uses the projected Comparable interface
                Extrema see targets: min, max, Integer and Float overloads\tReferenced by documentation only
                """;
        if (iterator) omissions += """
                Iterator annotations and documentation\tChecked metadata is omitted from the Java projection
                Iterator.Element and Element|Finished reification\tJava generic signature retains Element, result uses Object, and nullability and variance are compile-time facts
                """;
        if (iterator && !boxedFloat) omissions +=
                "Integer and Float boxed cross-type equality\tThe linked Iterator carrier supports Integer boxes only; existing scalar helpers retain their mixed comparison and strict precision bounds\n";
        if (floatProtocols) omissions += FloatProtocolRuntimeProduct.OMISSIONS;
        else if (floatSingleton) omissions +=
                "Float boxed protocols\tThe selected transport covers exact Singleton construction, first and iterator pulls\n";
        else if (boxedFloat) omissions +=
                "Float boxed protocols and collection transport\tThis slice selects boxing, nominal reification and equality/hash; scalar helpers remain available\n";
        if (runtimeObjects) omissions += RuntimeObjectProduct.OMISSIONS;
        if (nominal) omissions += NominalRuntimeProduct.omissions(optionalSingleton);
        if (character) omissions += string ? CharacterRuntimeProduct.OMISSIONS.replace("ranges, String and full collections", "ranges and full collections")
                : CharacterRuntimeProduct.OMISSIONS;
        if (selectedString) omissions = omissions.replace(
                "Ordinal and Enumerable annotations and documentation\tChecked declaration metadata is omitted from the Java projections",
                "Ordinal and Enumerable documentation\tDescriptive documentation metadata is outside the checked ordering runtime");
        if (floatParser) omissions = omissions.replace(
                "beyond toInt and makeUnimplementedMixinAccessException",
                "beyond toInt, makeUnimplementedMixinAccessException and throwableMessage");
        if (emptySequence) omissions += EmptySequenceRuntimeProduct.omissions(tuple, fixedUnaryCallable);
        if (tuple) omissions += TupleRuntimeProduct.omissions(selectedString);
        if (emptyOrSingleton) omissions += EmptyOrSingletonRuntimeProduct.OMISSIONS;
        if (singleton) omissions += string ? SingletonRuntimeProduct.optionalOmissions(singletonMap)
                .replace("outside Integer and Integer?", "outside Integer, Integer? and Character")
                .replace("only the checked Integer and Integer|Null applications", "only the checked Integer, Integer|Null and Character applications")
                : optionalSingleton ? SingletonRuntimeProduct.optionalOmissions(singletonMap) : SingletonRuntimeProduct.OMISSIONS;
        if (floatSingleton) omissions = omissions
                .replace("outside Integer, Integer? and Character", "outside Integer, Integer?, Character and Float")
                .replace("only the checked Integer, Integer|Null and Character applications",
                        "only the checked Integer, Integer|Null, Character and Float applications");
        if (fixedUnaryCallable) omissions += CallableRuntimeProduct.omissions(singletonMap, everyPair);
        if (iterableMap) omissions += IterableMapRuntimeProduct.omissions(string, selectedString);
        if (string) omissions += Files.isRegularFile(classes.resolve(IterableViewProduct.RECORD))
                ? StringRuntimeProduct.OMISSIONS.replace(
                        "String constructor Array.ArrayIterable fast path\tOnly String, canonical Empty and Singleton<Character> are admitted by linked lowering; other collection inputs remain open",
                        "String constructor transport\tRegistered Character iterables include genuine native Array views; arbitrary private collection carriers remain open")
                : StringRuntimeProduct.OMISSIONS;
        if (everyPair) {
            omissions = omissions.replace("Descriptor unions other than Integer|Null",
                    "Descriptor unions other than Integer|Null and Character|Null")
                    .replace("variance overrides and tuple descriptors", "variance overrides and general tuple descriptors");
            omissions += EveryPairRuntimeProduct.OMISSIONS;
        }
        if (listPrefix) {
            omissions = omissions.replace("List, Sequential and Empty outside size, indexed lookup, rest and iterator",
                    "List, Sequential and Empty outside size, indexed lookup, rest, iterator and selected prefix bodies")
                    .replace("nonempty List execution is outside this product", "other nonempty List defaults are outside this product")
                    .replace("Ranged and String/List remain open", "Ranged and general String/List dispatch remain open")
                    .replace("collection companions, tokenization, equality, membership, other text operations",
                            "other collection companions, tokenization, other text operations");
            omissions += ListPrefixRuntimeProduct.OMISSIONS;
        }
        if (additive) omissions += AdditiveRuntimeProduct.OMISSIONS;
        if (binary) omissions += BinaryRuntimeProduct.OMISSIONS;
        if (boxedByte) omissions += ByteRuntimeProduct.OMISSIONS;
        if (byteSingleton) omissions = omissions
                .replace("outside Integer, Integer?, Character and Float", "outside Integer, Integer?, Character, Float and Byte")
                .replace("only the checked Integer, Integer|Null, Character and Float applications",
                        "only the checked Integer, Integer|Null, Character, Float and Byte applications")
                .replace("Byte collection transport\tThis product selects Byte's native box, scalar helpers and exact protocol slots",
                        "Other Byte collection transport\tThe selected transport covers exact Singleton construction, first and iterator pulls");
        if (numberProtocols) omissions = omissions.replace(
                "Other numeric protocol linkage	This product selects application of Summable and Invertible to closed source-library witnesses\n", "")
                + NumberRuntimeProduct.OMISSIONS;
        if (floatProtocols) omissions = omissions.replace("primitive exponent boxing", "exponent boxing beyond Float");
        if (floatAggregates) omissions = omissions.replace("Float native Array aggregates, extrema, parsing and formatting",
                "Float native Array and List aggregate fast paths, extrema, parsing and formatting")
                + "Float-precision Array accumulation\tThe linked checked loops work on the admitted public Float streams\n";
        if (floatPair) omissions = omissions.replace("aggregate fast paths, extrema, parsing and formatting",
                "aggregate fast paths, stream extrema, parsing and formatting");
        if (floatDirect) omissions = omissions.replace(
                "The projection selects the instance implementations and companion accessors of the linked protocols",
                "The projection selects the direct Float constructor and members, protocol dispatch and admitted static slots");
        if (floatExtrema) omissions = omissions
                .replace("stream extrema, parsing and formatting", "native stream extrema fast paths, parsing and formatting")
                .replace("Source producers with Null absence inherit the default.",
                        "Source producers preserve their admitted Null or Nothing absence in the inherited default.");
        if (floatIndexed) omissions = FloatIndexedRuntimeProduct.omissions(omissions);
        if (floatArray) omissions += FloatArrayRuntimeProduct.OMISSIONS;
        if (floatArrayOperations) omissions = FloatArrayRuntimeProduct.operationOmissions(omissions);
        if (nativeFloatAggregates) omissions = FloatNativeAggregateRuntimeProduct.omissions(omissions);
        if (nativeFloatExtrema) omissions = FloatNativeExtremaRuntimeProduct.omissions(omissions);
        if (completeFloat) omissions = omissions
                .replace("Other Float native overloads and metadata\tThe projection selects the direct Float constructor and members, protocol dispatch and admitted static slots\n", "")
                .replace("Remaining Float collection transport\tExact Singleton transport is selected\n", "");
        if (contextual) omissions += ContextualRuntimeProduct.OMISSIONS;
        if (selectedString) omissions = omissions.replace("equality, membership, other text operations",
                "equality, other membership operations, other text operations")
                .replace("The bounded projection uses the checked Empty refinements; nonempty List execution is outside this product",
                        "The projection supplies checked Empty refinements and the live List rest and Sublist paths. Other List defaults are open.")
                .replace("process, language and operatingSystem remain outside this slice", "language remains outside this slice")
                .replace("The original source is checked and only BaseIterator is emitted",
                        "The checked BaseIterable and BaseIterator are emitted. Other bases remain open.")
                .replace("Only the selected Boolean owners and BaseIterator supply reified descriptors",
                        "Selected Boolean owners, bases and other explicitly linked owners supply reified descriptors.")
                + CategoryRuntimeProduct.OMISSIONS + SelectedArrayRuntimeProduct.OMISSIONS + SelectedSequenceRuntimeProduct.OMISSIONS
                + OperatingSystemRuntimeProduct.OMISSIONS + PrimitiveArrayRuntimeProduct.OMISSIONS
                        .replace("require BaseIterable, boxing", "require further BaseIterable behavior, boxing")
                + SerializationHelpersRuntimeProduct.OMISSIONS + CheckedEmissionRuntimeProduct.OMISSIONS + NativeSourceInventory.OMISSIONS;
        if (typeMetamodel) omissions = omissions
                .replace("Tuple other constructors, shapes, flattening and collection methods",
                        "Tuple other constructors, shapes and collection methods")
                .replace("The native selection accepts one payload and the canonical Empty tail",
                        "The registered JVM selection adds the two-element initializer, native factory and reified suffix")
                .replace("Integer and Empty have closed nominal mappings; Character provides ReifiedType and Empty contributes bottom",
                        "Registered two-element shapes add precise boxed and singleton descriptors; general metamodel lookup remains open")
                + "Named application\tThe original private argument collector is linked. Native callable application and declaration models remain open.\n";
        if (typeMetamodel && selectedString) omissions = omissions
                .replace("ceylon.language.meta.*\tNo metamodel in this projection\n",
                        "Remaining ceylon.language.meta declarations\tSelected Type, Entry and Tuple inputs and registered nominal and bottom conversions are linked. The wider declaration, callable model and other applied shapes remain open.\n")
                .replace("Integer and Float boxed cross-type equality\tThe linked Iterator carrier supports Integer boxes only; existing scalar helpers retain their mixed comparison and strict precision bounds\n", "")
                .replace("No declaration or supertype model is provided by this projection",
                        "The installed graph resolves the checked Character and Singleton<Character> definitions and bottom. Other applied shapes and descriptor subtype queries remain open.")
                .replace("String interpolation, stringify and outer.string are outside the projection",
                        "Entry uses the checked stringify helper. Singleton and its iterator retain their bounded string paths.")
                .replace("Descriptor unions other than Integer|Null and Character|Null\tNested or larger unions, general intersections, variance overrides and general tuple descriptors remain outside this projection",
                        "Descriptor composition\tSelected stream and tuple paths normalize union alternatives. General intersections, variance overrides and arbitrary tuple descriptors remain open.")
                .replace("The bounded companion supplies only startsWith and its original binary predicate. Other List defaults remain open.",
                        "The companion includes the original binary prefix predicate and the selected live rest/Sublist operations. Other List defaults remain open.")
                .replace("Descriptive annotations and mixed metamodel linkage remain open.",
                        "The cases are reified and used by the registered model. Descriptive annotations remain open.");
        if (typeMetamodel && selectedString) omissions = omissions
                .replace("Ordinary Correspondence defaults, other owners, class and nested-body lowering, and descriptive annotations remain open.",
                        "The registered Map checkpoint links checked lookup, membership, key traversal and lazy getAll. Other owners, class and nested-body lowering, and descriptive annotations remain open.")
                + "Map and Correspondence keys\tThe checked keys surfaces need the real Set view and factory.\n"
                + "Map clone fallback\tInternalMap's native shallow copy is linked. The original Map factory and other default implementations remain open.\n";
        write(classes.resolve(OMISSION_RECORD), omissions.getBytes(StandardCharsets.UTF_8));
        var entries = new StringBuilder("path\tbytes\tsha256\n");
        try (var paths = Files.walk(classes)) {
            var files = new TreeMap<String, Path>();
            for (var path : paths.filter(Files::isRegularFile).toList())
                files.put(classes.relativize(path).toString().replace(File.separatorChar, '/'), path);
            for (var entry : files.entrySet()) {
                var bytes = Files.readAllBytes(entry.getValue());
                entries.append(entry.getKey()).append('\t').append(bytes.length)
                        .append('\t').append(NativeNumbers.digest(bytes)).append('\n');
            }
        }
        write(classes.resolve(ENTRY_RECORD), entries.toString().getBytes(StandardCharsets.UTF_8));
    }

    static void packageClasses(Path classes, Path jar) throws IOException {
        packageClasses(classes, jar, false);
    }

    private static void packageClasses(Path classes, Path jar, boolean portableOrder) throws IOException {
        Comparator<Path> order = portableOrder
                ? Comparator.comparing(file -> classes.relativize(file).toString().replace(File.separatorChar, '/'))
                : Comparator.naturalOrder();
        try (var files = Files.walk(classes);
             var archive = new JarOutputStream(Files.newOutputStream(jar))) {
            for (var file : files.filter(Files::isRegularFile).sorted(order).toList()) {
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
