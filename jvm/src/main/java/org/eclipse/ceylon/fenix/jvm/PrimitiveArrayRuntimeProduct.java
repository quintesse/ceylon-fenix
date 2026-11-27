package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reproduces the pinned primitive array sources and selects their executable outer owners. */
final class PrimitiveArrayRuntimeProduct {
    static final String BINDINGS = "primitive-array-bindings.tsv";
    static final String VIEW_BINDINGS = "primitive-array-view-bindings.tsv";
    static final String CEYLON_VIEW_BINDINGS = "ceylon-primitive-array-view-bindings.tsv";
    static final String DIRECTORY = "primitive-arrays/";
    static final String PACKAGE = "org.eclipse.ceylon.compiler.java.language.";
    static final String JAVA_PATH = "org/eclipse/ceylon/compiler/java/language/";
    static final String TEMPLATE = "PrimitiveArray.java.template";
    static final String TEMPLATE_UPSTREAM = "language/template/" + JAVA_PATH + "PrimitiveArray.java";
    static final String TEMPLATE_SHA256 = "1b5746b1ec6c5a800f4fdced90a1cedda8e20563c20201f54248be51b418fad6";
    static final String FILTERS = "filters.tsv";
    static final String FILTERS_SHA256 = "c106036ef50343d8c1c5a8e2e895e392433ab2b4ade95a0411216b2cd1771e54";
    static final String UTIL_EXCERPT = "Util.makeJavaArrayWrapperException.txt";
    static final String UTIL_EXCERPT_SHA256 = "49ca1b8455a38d7a72301c8155b3ce0b965d35752ffd0a92a08d62ed6d40c7bb";
    static final String UTIL_UPSTREAM = "language/runtime/org/eclipse/ceylon/compiler/java/Util.java";
    static final String UTIL_SHA256 = "f795b90ec1fbc1b5e48b3568d0f64dc7af5d68d6911173ce721add594dab1319";
    static final String OMISSIONS = """
            Primitive array named with constructors\tEight with_ constructor marker classes and their constructors require additional metadata and array bridges.
            Primitive array from\tEight Java-boxed and five Ceylon-boxed Array getters alias the primitive storage. The from members remain open.
            Primitive array iterable companions\tEight ArrayIterable classes and eight anonymous iterators require BaseIterable, boxing, Callable and the original iteration protocols.
            Primitive array recognition and lowering\tThe separate JVM caller uses Java array operations. Ceylon source recognition and JVM lowering of primitive array wrappers remain open.
            """;
    private static final Pattern TOKEN = Pattern.compile("@([A-Za-z]+)@");
    private static final Map<String, Class<?>> COMPONENTS = Map.of(
            "BooleanArray", boolean.class, "ByteArray", byte.class, "CharArray", char.class,
            "DoubleArray", double.class, "FloatArray", float.class, "IntArray", int.class,
            "LongArray", long.class, "ShortArray", short.class);
    private static final Map<Class<?>, String> FACTORY_LINES = Map.of(
            char.class, "726–734", byte.class, "736–744", short.class, "746–754", int.class, "756–764",
            long.class, "766–774", float.class, "776–784", double.class, "786–794", boolean.class, "796–804");
    private record CeylonView(String getter, String factory, String box, String lines) {}

    private static final Map<String, CeylonView> CEYLON_VIEWS = Map.of(
            "BooleanArray", new CeylonView("getBooleanArray", "instanceForBooleans", "Boolean", "814–820"),
            "ByteArray", new CeylonView("getByteArray", "instanceForBytes", "Byte", "822–828"),
            "DoubleArray", new CeylonView("getFloatArray", "instanceForFloats", "Float", "806–812"),
            "IntArray", new CeylonView("getCodePointArray", "instanceForCodePoints", "Character", "830–836"),
            "LongArray", new CeylonView("getIntegerArray", "instanceForIntegers", "Integer", "838–844"));
    private static final String OLD_ANNOTATION = "import javax.annotation.Generated;";
    private static final String NEW_ANNOTATION = "import javax.annotation.processing.Generated;";

    record Wrapper(String owner, Class<?> component, String upstream, String digest, String source, String projection) {
        String path() { return JAVA_PATH + owner; }
    }

    private PrimitiveArrayRuntimeProduct() {}

    static List<Wrapper> generate(byte[] template, byte[] filters) throws IOException {
        requireDigest(template, TEMPLATE_SHA256, TEMPLATE_UPSTREAM);
        requireDigest(filters, FILTERS_SHA256, FILTERS);
        var input = new String(template, StandardCharsets.UTF_8);
        var rows = new String(filters, StandardCharsets.UTF_8).lines().toList();
        var columns = rows.getFirst().split("\t", -1);
        var wrappers = new LinkedHashMap<String, Wrapper>();
        for (var row : rows.subList(1, rows.size())) {
            var fields = row.split("\t", -1);
            if (fields.length != columns.length) throw new IOException("Malformed primitive-array filter row: " + row);
            var owner = fields[0];
            var component = COMPONENTS.get(owner);
            var tokens = new HashMap<String, String>();
            for (int i = 2; i < columns.length; i++) {
                if (!fields[i].equals("-")) tokens.put(columns[i], fields[i]);
            }
            if (component == null || wrappers.containsKey(owner) || !owner.equals(tokens.get("Classname"))
                    || !component.getName().equals(tokens.get("PrimitiveType")))
                throw new IOException("Unexpected primitive-array filter owner or carrier: " + owner);
            var upstream = "language/runtime/" + JAVA_PATH + owner + ".java";
            var source = TOKEN.matcher(input).replaceAll(match ->
                    Matcher.quoteReplacement(tokens.getOrDefault(match.group(1), match.group())));
            var digest = fields[1];
            requireDigest(source.getBytes(StandardCharsets.UTF_8), digest, upstream);
            wrappers.put(owner, new Wrapper(owner, component, upstream, digest, source, project(source, owner)));
        }
        if (!wrappers.keySet().equals(COMPONENTS.keySet()))
            throw new IOException("Missing primitive-array filter owners: " + wrappers.keySet());
        return new ArrayList<>(wrappers.values());
    }

    private static String project(String source, String owner) throws IOException {
        var lines = source.lines().toList();
        if (!lines.get(11).equals(OLD_ANNOTATION)
                || !lines.get(68).equals("public final class " + owner + " implements ReifiedType {"))
            throw new IOException("Unexpected primitive-array declaration: " + owner);
        return range(lines, 1, 14).replace(OLD_ANNOTATION, NEW_ANNOTATION)
                + range(lines, 16, 26) + range(lines, 42, 119)
                + range(lines, 182, 236) + range(lines, 246, 255)
                + (CEYLON_VIEWS.containsKey(owner) ? range(lines, 265, 275) : "")
                + range(lines, 276, 409) + "}\n";
    }

    private static String range(List<String> lines, int first, int last) {
        return String.join("\n", lines.subList(first - 1, last)) + "\n";
    }

    static byte[] withExceptionFactory(byte[] util, byte[] excerpt) throws IOException {
        requireDigest(excerpt, UTIL_EXCERPT_SHA256, UTIL_EXCERPT);
        return LanguageLibraryBuilder.appendUtilMember(util, excerpt);
    }

    private static void requireDigest(byte[] bytes, String expected, String source) throws IOException {
        if (!NativeNumbers.digest(bytes).equals(expected)) throw new IOException("Pinned primitive-array input mismatch: " + source);
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var reified = loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType");
        var descriptor = loader.loadClass("org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor");
        var view = loader.loadClass(FloatArrayRuntimeProduct.OWNER);
        for (var entry : COMPONENTS.entrySet()) {
            var type = loader.loadClass(PACKAGE + entry.getKey());
            var component = entry.getValue();
            var array = component.arrayType();
            var tag = type.getField("$TypeDescriptor$").get(null);
            if (!Modifier.isFinal(type.getModifiers()) || !reified.isAssignableFrom(type)
                    || !tag.equals(descriptor.getMethod("klass", Class.class, descriptor.arrayType())
                            .invoke(null, type, java.lang.reflect.Array.newInstance(descriptor, 0)))
                    || type.getField("length").getType() != int.class)
                throw new IllegalStateException("Unexpected primitive-array owner: " + type.getName());
            type.getConstructor(int.class);
            type.getConstructor(int.class, component);
            method(type, "get", false, component, int.class);
            method(type, "get", true, component, array, int.class);
            method(type, "set", false, void.class, int.class, component);
            method(type, "set", true, void.class, array, int.class, component);
            method(type, "instance", true, type, array);
            method(type, "getArray", false, view);
            method(type, "getArray", true, view, array);
            method(view, "instance", true, view, array);
            var ceylonView = CEYLON_VIEWS.get(entry.getKey());
            if (ceylonView != null) {
                method(type, ceylonView.getter(), false, view);
                method(type, ceylonView.getter(), true, view, array);
                method(view, ceylonView.factory(), true, view, array);
            }
            method(type, "$getType$", false, descriptor);
            method(type, "$clone", false, array);
            method(type, "$clone", true, array, array);
            method(type, "copyTo", true, void.class, array, array);
            method(type, "copyTo", true, void.class, array, array, int.class);
            method(type, "copyTo", true, void.class, array, array, int.class, int.class);
            method(type, "copyTo", true, void.class, array, array, int.class, int.class, int.class);
        }
    }

    private static void method(Class<?> owner, String name, boolean isStatic, Class<?> result, Class<?>... parameters)
            throws NoSuchMethodException {
        var method = owner.getDeclaredMethod(name, parameters);
        if (method.getReturnType() != result || !Modifier.isPublic(method.getModifiers())
                || Modifier.isStatic(method.getModifiers()) != isStatic)
            throw new NoSuchMethodException(method.toString());
    }

    static String bindings(List<Wrapper> wrappers, Path classes) throws IOException {
        var ledger = new StringBuilder("kind\tinput\tsha256\tentry\tclass_sha256\tselection\n");
        row(ledger, "template", TEMPLATE_UPSTREAM, TEMPLATE_SHA256, "", "", "Pinned template bytes");
        row(ledger, "filters", FILTERS, FILTERS_SHA256, "", "", "Eight pinned XML filter maps");
        row(ledger, "upstream-filter-source", "language/build.xml",
                "f2740d6f17390ecd4be765238d66d17d687134778134cf4833f4cbf510d22860", "", "", "Active copy/filter operations at lines 222–437");
        for (var wrapper : wrappers) {
            var entry = wrapper.path() + ".class";
            row(ledger, "generated-and-selected", wrapper.upstream(), wrapper.digest(), entry, classDigest(classes, entry),
                    "Fenix template regeneration with a JDK 25 Generated import adaptation for compilation; selected " + wrapper.component().descriptorString() + " carrier");
            row(ledger, "throwing", wrapper.upstream(), "", entry, "", "65–119, 192–236, 246–249, 289–295, 327–366, 368–372, 379–383, 389–393, 399–405: original wrapper guards and zero length field");
            row(ledger, "executable", wrapper.upstream(), "", entry, "", "251–255, 296–325, 373–377, 384–387, 394–397, 406–409: Java-boxed Array view, JVM copy, identity equality/hash/text and array clone; 71–73 initializes the nominal descriptor");
            if (CEYLON_VIEWS.containsKey(wrapper.owner())) {
                row(ledger, "throwing", wrapper.upstream(), "", entry, "", "265–269: original named value-type guard");
                row(ledger, "executable", wrapper.upstream(), "", entry, "", "271–275: original named Ceylon-boxed Array view");
            }
            row(ledger, "omitted", wrapper.upstream(), "", wrapper.path() + "$with_.class", "",
                    "Named constructor and metadata; from also deferred");
            row(ledger, "omitted", wrapper.upstream(), "", wrapper.path() + "Iterable.class", "",
                    "Original iterable requires BaseIterable, iterator protocol and boxed applications");
            row(ledger, "omitted", wrapper.upstream(), "", wrapper.path() + "Iterable$1.class", "",
                    "Anonymous iterator belongs to the deferred iterable companion");
        }
        var util = "org/eclipse/ceylon/compiler/java/Util.class";
        row(ledger, "support", UTIL_UPSTREAM, UTIL_SHA256, util, classDigest(classes, util),
                "Exact lines 1567–1569 selected from Util; excerpt SHA-256 " + UTIL_EXCERPT_SHA256);
        var defaulted = "org/eclipse/ceylon/compiler/java/metadata/Defaulted";
        row(ledger, "support", "model/src/" + defaulted + ".java",
                "203dd8e27c7acb5df7e4bc8793359f3483f0ef81435fd29bee55097776ebe722",
                defaulted + ".class", classDigest(classes, defaulted + ".class"), "Unchanged metadata source");
        return ledger.toString();
    }

    static String viewBindings(List<Wrapper> wrappers, Path classes, String nativeArray, String sourceDigest) throws IOException {
        var ledger = new StringBuilder("kind\tinput\tsha256\tlines\tentry\tclass_sha256\tmember\tdescriptor\tselection\n");
        var array = FloatArrayRuntimeProduct.SOURCE.replace(".java", ".class");
        var arrayDigest = classDigest(classes, array);
        for (var wrapper : wrappers) {
            var entry = wrapper.path() + ".class";
            var descriptor = "(" + wrapper.component().arrayType().descriptorString() + ")Lceylon/language/Array;";
            row(ledger, "wrapper-view", wrapper.upstream(), wrapper.digest(), "251–255", entry, classDigest(classes, entry),
                    "getArray", descriptor, "Direct original Array.instance call");
            row(ledger, "native-factory", nativeArray, sourceDigest, FACTORY_LINES.get(wrapper.component()), array, arrayDigest,
                    "instance", descriptor, "Null guard and fresh view over the supplied carrier");
        }
        row(ledger, "native-storage", nativeArray, sourceDigest, "604–612,619,692–694,701–703,2504–2559", array, arrayDigest,
                "<init>,elementType", "(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Ljava/lang/Object;)V",
                "Nullable reference or exact Java box; nominal getKlass replaces legacy element-class lookup");
        row(ledger, "native-index", nativeArray, sourceDigest, "1225–1252,1268–1314,1401–1434,1589–1621", array, arrayDigest,
                "getFromFirst,unsafeItem,getJavaItem,set,setJavaItem", "(J)Ljava/lang/Object;,(JLjava/lang/Object;)Ljava/lang/Object;",
                "Reference and Java primitive arms with original bounds, box casts and unboxing");
        row(ledger, "native-copies", nativeArray, sourceDigest, "857–991,994–1049,1629–1669,1997–2009", array, arrayDigest,
                "span,measure,copyArray,sequence", "", "Original primitive and reference copy paths");
        var storageType = "ceylon/language/Array$ArrayType.class";
        row(ledger, "native-owner", nativeArray, sourceDigest, "2475–2502", storageType, classDigest(classes, storageType),
                "", "", "Selected storage classifications");
        return ledger.toString();
    }

    static String ceylonViewBindings(List<Wrapper> wrappers, Path classes, String nativeArray, String sourceDigest)
            throws IOException {
        var ledger = new StringBuilder("kind\tinput\tsha256\tlines\tentry\tclass_sha256\tmember\tdescriptor\tselection\n");
        var array = "ceylon/language/Array.class";
        var arrayDigest = classDigest(classes, array);
        for (var wrapper : wrappers) {
            var view = CEYLON_VIEWS.get(wrapper.owner());
            if (view == null) continue;
            var entry = wrapper.path() + ".class";
            var descriptor = "(" + wrapper.component().arrayType().descriptorString() + ")Lceylon/language/Array;";
            row(ledger, "wrapper-view", wrapper.upstream(), wrapper.digest(), "265–275", entry, classDigest(classes, entry),
                    view.getter(), descriptor, "Original throwing witness and direct " + view.factory() + " call");
            row(ledger, "native-factory", nativeArray, sourceDigest, view.lines(), array, arrayDigest,
                    view.factory(), descriptor, "Null guard and live Array with " + view.box() + ".$TypeDescriptor$");
        }
        row(ledger, "native-storage", nativeArray, sourceDigest, "79–83,91–106,604–679,692–703,2504–2549,2556–2559",
                array, arrayDigest, "<init>,elementType", "", "Original typed fields and shared primitive empty carriers");
        row(ledger, "native-boxing", nativeArray, sourceDigest, "1237–1246,1274–1283,1418–1427", array, arrayDigest,
                "getFromFirst,unsafeItem,set", "", "Original Ceylon box factories and direct field or virtual unboxing");
        row(ledger, "native-copies", nativeArray, sourceDigest, "857–1049,1629–1669,1997–2009", array, arrayDigest,
                "span,measure,copyArray,sequence", "", "Shared native copy arms preserve the element descriptor");
        return ledger.toString();
    }

    private static void row(StringBuilder ledger, String... fields) {
        ledger.append(String.join("\t", fields)).append('\n');
    }

    private static String classDigest(Path classes, String entry) throws IOException {
        return NativeNumbers.digest(Files.readAllBytes(classes.resolve(entry)));
    }
}

