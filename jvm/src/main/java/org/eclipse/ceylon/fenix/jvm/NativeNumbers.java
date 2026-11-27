package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.security.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Pinned, packaged JDK-only native excerpts, staged in the same output transaction. */
final class NativeNumbers {
    static final Set<String> OVERFLOW_OWNERS = Set.of(LanguageRuntime.OVERFLOW_EXCEPTION, LanguageRuntime.EXCEPTION);
    private static final Map<String,String> PINS=Map.ofEntries(
        Map.entry("ByteValue.java","6a5acc69d12505dc32c846d45bea17054cd2000bc22c0664f4960d8897cb6ab1"),
        Map.entry("Byte.java","2cb4edad611dba438563a8db41340162d2681f1d0f5c72cf79f1fae6ab3ec452"),
        Map.entry("LICENSE","cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30"),
        Map.entry("AssertionError.java","302aa006803eb5e2ed45200e968180c22eb17547b2fbca2b2bb41318227164de"),
        Map.entry("Exception.java","027544646aa2da7cbafc7abe2b9451e42fe46c718823481589118e594f102c4e"),
        Map.entry("Float.java","1c8640ea1792e50a1016a31d0f9ad53163d9a2cca8efb6090a54266d1a9cca52"),
        Map.entry("Integer.java","e843c3c4b10254d7b110b591d33f1ff69ac6624869465b1aab4f0607aaf5d567"),
        Map.entry("NumericValue.java","ec274e981b41a7208c5d495d1764e22fcb1e60f96c48b159b7d03f6e4cfe26b7"),
        Map.entry("OverflowException.java","19df244c9f9456eb1fe3f4515367203a152e3bd98f76ed3c26bdd3746c2b8b0e"));
    private static final String BOX = "Integer.box";
    private static final String BOX_PIN = "9f89ff72c122aa515907e10f9f4a575f91de0a2348372d0494946497640ea334";
    private static final String ITERATOR_BOX = "Integer.iterator-box";
    private static final String ITERATOR_BOX_PIN = "9d82f48a8007700f6e2df0aa824a92ca0565a26a7acdbf4bc3f44c032f34e96b";
    private static final String FLOAT_BOX = "Float.box";
    private static final String FLOAT_BOX_PIN = "e02d55a803f7561a3391a55fdeabd4e85d4eb2d760edc84692156aa7b4db8909";
    private static final String INTEGER_FLOAT_BOX = "Integer.float-box";
    private static final String INTEGER_FLOAT_BOX_PIN = "b9f5f0d759481a9bce7f890598afd64aeeef214bfe7f9c9090203567be7b300b";
    private static final List<String> INTEGER_SOURCES =
            List.of("Integer.java", "NumericValue.java", "AssertionError.java", "Exception.java", "OverflowException.java");
    private static final Set<String> OWNERS = PINS.keySet().stream()
            .filter(name -> name.endsWith(".java"))
            .map(NativeNumbers::binaryName)
            .collect(Collectors.toUnmodifiableSet());

    static Set<String> inputs() { return PINS.keySet(); }

    static Set<String> embeddedOwners(LanguageRuntime runtime) {
        return runtime == null ? OWNERS : OWNERS.stream()
                .filter(name -> !runtime.owns(name))
                .collect(Collectors.toUnmodifiableSet());
    }

    static List<Path> stage(Path directory, Set<String> owners) throws IOException {
        return stage(directory, owners, name -> NativeNumbers.class.getResourceAsStream("numeric/" + name));
    }
    static List<Path> stage(Path directory, Function<String, InputStream> resources) throws IOException {
        return stage(directory, OWNERS, resources);
    }

    private static List<Path> stage(Path directory, Set<String> owners, Function<String, InputStream> resources)
            throws IOException {
        var files=new ArrayList<Path>();
        for(var pin:PINS.entrySet()) {
            var name = pin.getKey();
            if(name.equals("LICENSE")) {
                var bytes = readPinned(name, pin.getValue(), resources);
                var notices=Files.createDirectories(directory.getParent().resolve("classes/META-INF"));
                Files.write(notices.resolve("ceylon-language-LICENSE"),bytes);
            } else if (owners.contains(binaryName(name)))
                files.add(writeSource(directory, name, readPinned(name, pin.getValue(), resources)));
        }
        return files;
    }

    static Map<String, byte[]> readBoxedInputs(Function<String, InputStream> resources, boolean iterator, boolean boxedFloat, boolean floatProtocols,
            boolean floatPair, boolean floatDirect, boolean nativeFloatAggregates, boolean nativeFloatExtrema, boolean completeFloat) {
        var inputs = new LinkedHashMap<String, byte[]>();
        for (var name : INTEGER_SOURCES) inputs.put(name, readPinned(name, PINS.get(name), resources));
        inputs.put(BOX, readPinned(BOX, BOX_PIN, resources));
        if (boxedFloat) {
            inputs.put(INTEGER_FLOAT_BOX, readPinned(INTEGER_FLOAT_BOX, INTEGER_FLOAT_BOX_PIN, resources));
            inputs.put("Float.java", readPinned("Float.java", PINS.get("Float.java"), resources));
            if (!completeFloat) inputs.put(FLOAT_BOX, readPinned(FLOAT_BOX, FLOAT_BOX_PIN, resources));
        } else if (iterator) {
            inputs.put(ITERATOR_BOX, readPinned(ITERATOR_BOX, ITERATOR_BOX_PIN, resources));
        }
        if (floatProtocols && !completeFloat) inputs.put(FloatProtocolRuntimeProduct.SOURCE,
                readPinned(FloatProtocolRuntimeProduct.SOURCE, FloatProtocolRuntimeProduct.SOURCE_DIGEST, resources));
        if (floatPair && !completeFloat) inputs.put(FloatPairRuntimeProduct.SOURCE,
                readPinned(FloatPairRuntimeProduct.SOURCE, FloatPairRuntimeProduct.SOURCE_DIGEST, resources));
        if (floatDirect) {
            if (!completeFloat) inputs.put(FloatDirectRuntimeProduct.SOURCE, readPinned(FloatDirectRuntimeProduct.SOURCE,
                    FloatDirectRuntimeProduct.SOURCE_DIGEST, resources));
            inputs.put(FloatDirectRuntimeProduct.EXCEPTION_SOURCE, readPinned(FloatDirectRuntimeProduct.EXCEPTION_SOURCE,
                    FloatDirectRuntimeProduct.EXCEPTION_SOURCE_DIGEST, resources));
        }
        if (nativeFloatAggregates && !completeFloat) inputs.put(FloatNativeAggregateRuntimeProduct.SOURCE,
                readPinned(FloatNativeAggregateRuntimeProduct.SOURCE, FloatNativeAggregateRuntimeProduct.SOURCE_DIGEST, resources));
        if (nativeFloatExtrema && !completeFloat) inputs.put(FloatNativeExtremaRuntimeProduct.SOURCE,
                readPinned(FloatNativeExtremaRuntimeProduct.SOURCE, FloatNativeExtremaRuntimeProduct.SOURCE_DIGEST, resources));
        if (completeFloat) inputs.put(FloatCompleteRuntimeProduct.SOURCE,
                readPinned(FloatCompleteRuntimeProduct.SOURCE, FloatCompleteRuntimeProduct.SOURCE_DIGEST, resources));
        return inputs;
    }

    static List<Path> stageBoxed(Path directory, Map<String, byte[]> inputs, String floatMembers, byte[] selectedNativeInteger)
            throws IOException {
        var sources = new ArrayList<Path>();
        var integer = new String(inputs.get("Integer.java"), StandardCharsets.UTF_8);
        var box = new String(inputs.get(BOX), StandardCharsets.UTF_8);
        boolean boxedFloat = inputs.containsKey("Float.java");
        var iteratorBox = inputs.get(boxedFloat ? INTEGER_FLOAT_BOX : ITERATOR_BOX);
        if (iteratorBox != null) {
            integer = integer.replace("public final class Integer {", "public final class Integer implements NumericValue {");
            box += new String(iteratorBox, StandardCharsets.UTF_8);
        }
        if (selectedNativeInteger != null) {
            var original = new String(selectedNativeInteger, StandardCharsets.UTF_8).lines().toList();
            integer = integer.replace("implements NumericValue {", "implements NumericValue, ReifiedType {")
                    .replace("import org.eclipse.ceylon.fenix.runtime.NumericValue;", """
                            import org.eclipse.ceylon.fenix.runtime.NumericValue;
                            import org.eclipse.ceylon.compiler.java.metadata.Defaulted;
                            import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                            import org.eclipse.ceylon.compiler.java.metadata.Name;
                            import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;
                            import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;""");
            box += "\n" + String.join("\n", original.subList(51, 54)) + "\n\n"
                    + String.join("\n", original.subList(1098, 1103)) + "\n"
                    + IntegerParserRuntimeProduct.nativeMembers(original);
        }
        var combined = withBox(integer, box);
        var direct = inputs.get(FloatDirectRuntimeProduct.SOURCE);
        var complete = inputs.get(FloatCompleteRuntimeProduct.SOURCE);
        for (var name : INTEGER_SOURCES) {
            var bytes = name.equals("Integer.java") ? combined.getBytes(StandardCharsets.UTF_8) : inputs.get(name);
            if (name.equals("Exception.java") && (direct != null || complete != null))
                bytes = inputs.get(FloatDirectRuntimeProduct.EXCEPTION_SOURCE);
            sources.add(writeSource(directory, name, bytes));
        }
        if (complete != null) {
            var source = FloatCompleteRuntimeProduct.source(complete, inputs.get("Float.java"), selectedNativeInteger != null);
            sources.add(writeSource(directory, "Float.java", source.getBytes(StandardCharsets.UTF_8)));
        } else if (boxedFloat) {
            var floating = new String(inputs.get("Float.java"), StandardCharsets.UTF_8)
                    .replace("import org.eclipse.ceylon.fenix.runtime.NumericValue;", """
                            import org.eclipse.ceylon.fenix.runtime.NumericValue;
                            import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                            import org.eclipse.ceylon.compiler.java.metadata.Name;
                            import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                            import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;""")
                    .replace(" No runtime box.", "")
                    .replace("public final class Float {", "public final class Float implements NumericValue, ReifiedType {");
            var nativeExtrema = inputs.get(FloatNativeExtremaRuntimeProduct.SOURCE);
            if (nativeExtrema != null) {
                floating = floating.replace("import org.eclipse.ceylon.compiler.java.metadata.Name;", """
                        import org.eclipse.ceylon.compiler.java.metadata.Name;
                        import org.eclipse.ceylon.compiler.java.metadata.TypeParameter;
                        import org.eclipse.ceylon.compiler.java.metadata.TypeParameters;""");
                var excerpt = new String(nativeExtrema, StandardCharsets.UTF_8);
                floatMembers = excerpt.substring(excerpt.indexOf("    @TypeParameters")) + floatMembers;
            }
            var nativeAggregates = inputs.get(FloatNativeAggregateRuntimeProduct.SOURCE);
            if (nativeAggregates != null) {
                floating = floating.replace("import org.eclipse.ceylon.compiler.java.metadata.Name;",
                        "import org.eclipse.ceylon.compiler.java.metadata.Name;\nimport org.eclipse.ceylon.compiler.java.metadata.TypeInfo;");
                var excerpt = new String(nativeAggregates, StandardCharsets.UTF_8);
                floatMembers = excerpt.substring(excerpt.indexOf("    public static double sum(")) + floatMembers;
            }
            var floatBox = new String(inputs.get(FLOAT_BOX), StandardCharsets.UTF_8);
            var protocols = inputs.get(FloatProtocolRuntimeProduct.SOURCE);
            if (protocols != null) {
                floating = floating.replace("import org.eclipse.ceylon.fenix.runtime.NumericValue;", """
                        import org.eclipse.ceylon.fenix.runtime.NumericValue;
                        import org.eclipse.ceylon.compiler.java.Util;
                        import org.eclipse.ceylon.compiler.java.metadata.Transient;""")
                        .replace("implements NumericValue, ReifiedType {",
                                "implements NumericValue, ReifiedType, Number<Float>, Exponentiable<Float,Float> {");
                var members = new String(protocols, StandardCharsets.UTF_8);
                if (direct == null) members = members.replace("new Exception(new String(\"NaN is not comparable\"))",
                        "new Exception(\"NaN is not comparable\")");
                floatBox += "\n" + members;
            }
            var pair = inputs.get(FloatPairRuntimeProduct.SOURCE);
            if (pair != null) floatMembers += "\n" + new String(pair, StandardCharsets.UTF_8);
            if (direct != null) floatMembers += "\n" + new String(direct, StandardCharsets.UTF_8);
            sources.add(writeSource(directory, "Float.java", withBox(floating, floatBox + floatMembers).getBytes(StandardCharsets.UTF_8)));
        }
        return sources;
    }

    private static String withBox(String helpers, String box) {
        return helpers.substring(0, helpers.lastIndexOf('}')) + "\n" + box + "}\n";
    }

    private static Path writeSource(Path directory, String name, byte[] bytes) throws IOException {
        var file = directory.resolve(binaryName(name).replace('.', '/') + ".java");
        Files.createDirectories(file.getParent());
        return Files.write(file, bytes);
    }

    private static String binaryName(String source) {
        var prefix = Set.of("NumericValue.java", "ByteValue.java").contains(source)
                ? "org.eclipse.ceylon.fenix.runtime." : "ceylon.language.";
        return prefix + source.substring(0, source.length() - ".java".length());
    }

    private static byte[] readPinned(String name, String expected, Function<String, InputStream> resources) {
        try (var input = resources.apply(name)) {
            if (input == null) throw new IllegalStateException("Missing pinned native input: " + name);
            var bytes = input.readAllBytes();
            if (!digest(bytes).equals(expected)) throw new IllegalStateException("Pinned native input mismatch: " + name);
            return bytes;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read pinned native input: " + name, e);
        }
    }

    static String digest(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
