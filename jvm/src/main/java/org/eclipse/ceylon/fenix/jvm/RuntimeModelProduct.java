package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSlice;

/** Source and class attribution for the model carried by the descriptor product. */
final class RuntimeModelProduct {
    private static final String INPUTS = "model-support/";
    private static final String RECORDS = "META-INF/ceylon-fenix/";
    private static final String LOCAL_ROOT = "model/src/main/java/";
    private static final String SOURCES = "sources.tsv";
    private static final String SOURCE_RECORD = RECORDS + "runtime-model-sources.tsv";
    private static final String CLASS_RECORD = RECORDS + "runtime-model-classes.tsv";
    static final String BINDING = RECORDS + "runtime-model-binding.tsv";
    private static final String ADAPTER = "org/eclipse/ceylon/fenix/runtime/model/RegisteredLanguageModel";
    private static final String ADAPTER_INPUT = "RegisteredLanguageModel.java";
    private static final String BINARY_READER = "BinaryDescriptorReader.java";
    private static final String RESOURCE = "jvm/src/main/resources/org/eclipse/ceylon/fenix/jvm/library/" + INPUTS;
    private static final Map<String, String> MIRRORS = Map.of(
            "org/eclipse/ceylon/model/loader/mirror/AnnotatedMirror.java",
            "b38449a23c1c9173e77848cb60d7f134d7807905d2a07eaac94d055ebaa9d977",
            "org/eclipse/ceylon/model/loader/mirror/AnnotationMirror.java",
            "fa8c2e54595f576455488446e78c0f2310490deb456d1762f02e4a922a6c803e");
    private static final String STRING_OWNER = "ceylon.language.String";
    private static final String STRING_DECLARATION = "language/src/ceylon/language/String.ceylon";
    private static final String LICENSE = "META-INF/licenses/common-LICENSE";
    static final String NON_NULL = "org/eclipse/ceylon/common/NonNull.java";
    private static final String NULLABLE = "org/eclipse/ceylon/common/Nullable.java";

    private final Map<String, String> owners = new TreeMap<>();
    private final byte[] manifest;
    private final Map<String, byte[]> support = new TreeMap<>();
    private final byte[] license;
    private final TreeSet<String> outputs;

    private RuntimeModelProduct(Function<String, InputStream> resources, boolean typeMetamodel, boolean containers, String hierarchy) throws IOException {
        manifest = pinned(resources, SOURCES, "96bc43fdc50d522b71a07e1c686787eb270d776e83938c0742e2a9fb6b6910f4");
        outputs = new TreeSet<>(lines(pinned(resources, "classes.txt",
                "5d0b438735f84cf18255adb61b596bd54b131b28426b3c8f436ee77da6987eae")));
        outputs.add(ADAPTER + ".class");
        outputs.add(ADAPTER + "$Graph.class");
        var pkg = ADAPTER.substring(0, ADAPTER.lastIndexOf('/') + 1);
        for (var source : List.of(ADAPTER_INPUT, BINARY_READER)) {
            var relative = pkg + source;
            var bytes = read(resources, source);
            if (source.equals(ADAPTER_INPUT)) {
                if (typeMetamodel) bytes = TypeMetamodelProduct.extendGraph(bytes);
                if (containers) bytes = AppliedClassSources.graph(AppliedInterfaceGraph.extend(
                        TypeParameterMapsProduct.extendGraph(DeclarationContainersProduct.extendGraph(bytes))));
                if (hierarchy != null) bytes = OpenNominalProduct.graph(bytes);
            }
            support.put(relative, bytes);
            owners.put(relative, RESOURCE + source);
        }
        if (hierarchy != null) {
            var helper = "OpenNominalGraph.java";
            var source = new String(read(resources, helper), StandardCharsets.UTF_8);
            var digest = NativeNumbers.digest(hierarchy.getBytes(StandardCharsets.UTF_8));
            support.put(pkg + helper, source.replace("__OPEN_HIERARCHY_SHA256__", digest).getBytes(StandardCharsets.UTF_8));
            owners.put(pkg + helper, RESOURCE + helper);
            outputs.add(pkg + "OpenNominalGraph.class");
            outputs.add(pkg + "OpenNominalGraph$Cursor.class");
        }
        if (containers) {
            var relative = NULLABLE;
            var path = "native-inputs/" + relative;
            try (var stream = resources.apply(path)) {
                if (stream == null) throw new IOException("Missing pinned native dependency " + relative);
                var bytes = stream.readAllBytes();
                if (!NativeNumbers.digest(bytes).equals("2d3bd596de9f8a0c66c55a76f0771a6747a2c3dc28391f8379f28199f8b742ac"))
                    throw new IOException("Pinned native dependency mismatch: " + relative);
                support.put(relative, bytes);
            }
            owners.put(relative, "common/src/" + relative);
            outputs.add(relative.replace(".java", ".class"));
        }
        for (var entry : MIRRORS.entrySet()) {
            var relative = entry.getKey();
            support.put(relative, pinned(resources, "java/" + relative, entry.getValue()));
            owners.put(relative, RESOURCE + "java/" + relative);
            outputs.add(relative.replace(".java", ".class"));
        }
        for (var binary : List.of("BinaryDescriptorReader", "BinaryDescriptorReader$Holder",
                "BinaryDescriptorReader$Values", "BinaryDescriptorReader$Facts"))
            outputs.add(pkg + binary + ".class");
        license = pinned(resources, "common-LICENSE", "cfc7749b96f63bd31c3c42b5c471bf756814053e847c10f3eb003417bc523d30");
    }

    static RuntimeModelProduct stage(Path sources, List<Path> javaFiles, Function<String, InputStream> resources,
                                     boolean typeMetamodel, Path sharedNonNull, boolean containers, String hierarchy)
            throws IOException {
        var product = new RuntimeModelProduct(resources, typeMetamodel, containers, hierarchy);
        for (var line : lines(product.manifest).stream().skip(1).toList()) {
            var row = line.split("\\t", -1);
            var relative = row[0].substring(LOCAL_ROOT.length());
            var input = pinned(resources, "java/" + relative, row[1]);
            if (sharedNonNull != null && relative.equals(NON_NULL)) {
                if (!javaFiles.contains(sharedNonNull) || !java.util.Arrays.equals(input, Files.readAllBytes(sharedNonNull)))
                    throw new IOException("Conflicting shared runtime model source " + relative);
            } else {
                javaFiles.add(write(sources.resolve(relative), input));
            }
            product.owners.put(relative, row[0]);
        }
        for (var input : product.support.entrySet())
            javaFiles.add(write(sources.resolve(input.getKey()), input.getValue()));
        return product;
    }

    void record(Path classes, String checkedName, Map<String, String> provenance,
            String nativeStringSource, String nativeStringDigest) throws IOException {
        var graphBinding = new StringBuilder("owner\tpackage\tdeclaration\tsource\tnative_source\n");
        var nativeOwner = ClassFile.of().parse(classes.resolve(StringRuntimeProduct.SOURCE.replace(".java", ".class")));
        var separator = checkedName.lastIndexOf("::");
        var pkg = checkedName.substring(0, separator);
        if (!nativeOwner.thisClass().asInternalName().replace('/', '.').equals(STRING_OWNER)
                || !(pkg + "." + checkedName.substring(separator + 2)).equals(STRING_OWNER)
                || !nativeStringDigest.equals(provenance.get(nativeStringSource))
                || !VerifiedLanguageSlice.STRING_SHA256.equals(provenance.get(STRING_DECLARATION))
                || StringRuntimeProduct.RECORD.lines().skip(1).noneMatch(line -> {
                    var row = line.split("\\t", -1);
                    return row[0].equals(nativeStringSource) && row[2].equals(STRING_OWNER);
                }))
            throw new IOException("Unexpected native String model binding");
        graphBinding.append(STRING_OWNER).append('\t').append(pkg).append('\t').append(checkedName)
                .append('\t').append(STRING_DECLARATION).append('\t').append(nativeStringSource).append('\n');
        var classRecord = new StringBuilder("entry\tclass_sha256\tlocal_source\n");
        var actual = modelClassFiles(classes);
        if (!actual.keySet().equals(outputs)) throw new IOException("Unexpected runtime model class inventory: " + actual.keySet());
        for (var output : actual.entrySet()) {
            var entry = output.getKey();
            var bytes = Files.readAllBytes(output.getValue());
            var model = ClassFile.of().parse(bytes);
            var source = model.findAttribute(Attributes.sourceFile()).orElseThrow().sourceFile().stringValue();
            var owner = owners.get(entry.substring(0, entry.lastIndexOf('/') + 1) + source);
            if (owner == null || !entry.equals(model.thisClass().asInternalName() + ".class"))
                throw new IOException("Unattributed runtime model class: " + entry);
            classRecord.append(entry).append('\t').append(NativeNumbers.digest(bytes)).append('\t').append(owner).append('\n');
        }
        var sources = new StringBuilder(new String(manifest, StandardCharsets.UTF_8));
        for (var input : support.entrySet()) {
            var relative = input.getKey();
            var fingerprint = NativeNumbers.digest(input.getValue());
            sources.append(owners.get(relative)).append('\t').append(fingerprint);
            if (MIRRORS.containsKey(relative))
                sources.append("\t060c4faecbcf0f334565832354683b4bb1d31e2c\tmodel/src/").append(relative)
                        .append('\t').append(fingerprint).append("\tunchanged-mirror\n");
            else if (relative.equals(NULLABLE))
                sources.append("\t060c4faecbcf0f334565832354683b4bb1d31e2c\tcommon/src/").append(relative)
                        .append('\t').append(fingerprint).append("\tunchanged-native-dependency\n");
            else sources.append("\t\t\t\tfenix\n");
        }
        write(classes.resolve(SOURCE_RECORD), sources.toString().getBytes(StandardCharsets.UTF_8));
        write(classes.resolve(CLASS_RECORD), classRecord.toString().getBytes(StandardCharsets.UTF_8));
        write(classes.resolve(BINDING), graphBinding.toString().getBytes(StandardCharsets.UTF_8));
        var runtimeLicense = classes.resolve(LICENSE);
        if (Files.exists(runtimeLicense)) {
            if (!java.util.Arrays.equals(license, Files.readAllBytes(runtimeLicense)))
                throw new IOException("Conflicting shared runtime license " + LICENSE);
        } else write(runtimeLicense, license);
    }

    static Map<String, Path> modelClassFiles(Path classes) throws IOException {
        // The authenticated ledger must have the same order on every filesystem.
        var outputs = new TreeMap<String, Path>(String.CASE_INSENSITIVE_ORDER.thenComparing(String::compareTo));
        try (var files = Files.walk(classes)) {
            for (var file : files.filter(Files::isRegularFile).toList()) {
                var entry = classes.relativize(file).toString().replace(java.io.File.separatorChar, '/');
                if (isModelOutput(entry)) outputs.put(entry, file);
            }
        }
        return outputs;
    }

    private static boolean isModelOutput(String entry) {
        return entry.endsWith(".class") && (entry.startsWith("org/eclipse/ceylon/model/")
                || entry.startsWith("org/eclipse/ceylon/common/") || entry.startsWith("org/eclipse/ceylon/fenix/runtime/model/"));
    }

    private static List<String> lines(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8).lines().toList();
    }

    private static byte[] pinned(Function<String, InputStream> resources, String entry, String sha256) throws IOException {
        var bytes = read(resources, entry);
        if (!NativeNumbers.digest(bytes).equals(sha256)) throw new IOException("Pinned runtime model input mismatch: " + entry);
        return bytes;
    }

    private static byte[] read(Function<String, InputStream> resources, String entry) throws IOException {
        try (var bytes = resources.apply(INPUTS + entry)) {
            if (bytes == null) throw new IOException("Missing runtime model input: " + entry);
            return bytes.readAllBytes();
        }
    }

    private static Path write(Path path, byte[] bytes) throws IOException {
        Files.createDirectories(path.getParent());
        return Files.write(path, bytes);
    }
}
