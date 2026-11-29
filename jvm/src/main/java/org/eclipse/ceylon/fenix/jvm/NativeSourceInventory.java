package org.eclipse.ceylon.fenix.jvm;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedLanguageSourceSet;

/** Catalogs the pinned Java inputs independently of this product's compilation admission. */
final class NativeSourceInventory {
    static final String DIRECTORY = "native-inputs/";
    static final String SOURCE = DIRECTORY + "inventory.tsv";
    static final String SHA256 = "bf402a2c3a2882360adee2b7afe8aea2b8f2875849e92aa0617ebdd5e5618f2f";
    static final String RECORD = "native-source-inventory.tsv";
    static final String BINDINGS = "native-helper-bindings.tsv";
    static final String METAMODEL_BINDINGS = "native-metamodel-bindings.tsv";
    static final String METADATA_BINDINGS = "native-metadata-bindings.tsv";
    static final String OMISSIONS = """
            Remaining native Java candidates\tThe selected runtime includes the 14 admitted JDK-only helpers, whole native Byte and the cataloged bounded native owners. Other candidates remain open.
            Metadata emission and reading\tAll 64 original Java metadata definitions are compiled. General generated metadata application and reflective interpretation remain open.
            Checked capture lowering\tThe relocated Java consumer uses the original getters and boxes. Ceylon capture lowering remains open.
            """;

    private static final String RUNTIME = "language/runtime/";
    private static final String ANNOTATION_BEARING = RUNTIME
            + "org/eclipse/ceylon/compiler/java/runtime/metamodel/AnnotationBearing.java";
    private static final String MODEL = "model/src/";
    static final String METADATA_PACKAGE_PATH = "org/eclipse/ceylon/compiler/java/metadata/";
    private static final String METADATA = MODEL + METADATA_PACKAGE_PATH;
    private static final String HEADER = "upstream_path\tsha256\trole\tdisposition";
    private enum Role { COUNTERPART, RUNTIME_HELPER, METAMODEL, REIFICATION, SERIALIZATION, COLLECTION_WRAPPER, IDE_LAUNCHER, METADATA }
    private enum Disposition { WHOLE_OWNER, PARTIAL_OWNER, ADAPTED_WHOLE, GENERATED_WHOLE, ADMITTED_WHOLE, JDK_MAPPED, PENDING, EXCLUDED }

    record Entry(String source, String sha256, Role role, Disposition disposition) {
        String resource() { return role == Role.METADATA ? javaPath() : DIRECTORY + javaPath(); }
        String classPath() { return javaPath().substring(0, javaPath().length() - ".java".length()) + ".class"; }
        String javaPath() { return source.substring((role == Role.METADATA ? MODEL : RUNTIME).length()); }
        boolean wholeOwner() { return disposition == Disposition.WHOLE_OWNER; }
        boolean adaptedWhole() { return disposition == Disposition.ADAPTED_WHOLE; }
        String catalogStatus() { return disposition.name(); }
        String catalogRole() { return role.name(); }
    }

    private final List<Entry> entries;
    private final List<Entry> admitted;
    private final List<Entry> metadata;
    private final List<Entry> metamodel;
    private final Map<String, Entry> bySource;
    private final String record;

    private NativeSourceInventory(List<Entry> entries, String record) {
        this.entries = List.copyOf(entries);
        admitted = entries.stream().filter(entry -> entry.disposition() == Disposition.ADMITTED_WHOLE).toList();
        metadata = entries.stream().filter(entry -> entry.role() == Role.METADATA).toList();
        bySource = entries.stream().collect(Collectors.toUnmodifiableMap(Entry::source, entry -> entry));
        metamodel = entries.stream().filter(entry -> entry.role() == Role.METAMODEL
                && entry.disposition() == Disposition.WHOLE_OWNER).toList();
        this.record = record;
    }

    static NativeSourceInventory parse(byte[] bytes) throws IOException {
        var record = new String(bytes, StandardCharsets.UTF_8);
        var rows = record.lines().toList();
        if (rows.isEmpty() || !rows.getFirst().equals(HEADER)) throw new IOException("Invalid native source inventory header");
        var entries = new ArrayList<Entry>();
        var previous = "";
        for (var row : rows.subList(1, rows.size())) {
            var fields = row.split("\t", -1);
            if (fields.length != 4 || fields[0].compareTo(previous) <= 0
                    || !fields[0].endsWith(".java") || !fields[1].matches("[0-9a-f]{64}"))
                throw new IOException("Invalid or duplicate native inventory row: " + row);
            var role = Role.valueOf(fields[2]);
            if (!fields[0].startsWith(role == Role.METADATA ? METADATA : RUNTIME))
                throw new IOException("Invalid native inventory source root: " + row);
            previous = fields[0];
            var disposition = Disposition.valueOf(fields[3]);
            if (role == Role.METADATA && disposition != Disposition.WHOLE_OWNER)
                throw new IOException("Native metadata must have a whole owner: " + row);
            if (disposition == Disposition.ADAPTED_WHOLE && role != Role.COUNTERPART)
                throw new IOException("An adapted whole owner must have a native counterpart: " + row);
            if (disposition == Disposition.ADMITTED_WHOLE && role != Role.RUNTIME_HELPER)
                throw new IOException("Invalid admitted runtime helper: " + row);
            entries.add(new Entry(fields[0], fields[1], role, disposition));
        }
        compare(entries, entry -> entry.role() != Role.METADATA, 163,
                "a751bd2f3150f1fa6b008bbc7dca2aab4bb8bf5c2151e00812e6ce77718e3177", "runtime candidates");
        compare(entries, entry -> entry.disposition() == Disposition.ADMITTED_WHOLE, 14,
                "f5233d99cf23fa735a77cd34d52463ef85c3ef8c09cc1b6c85bf500e81d2bd32", "admitted helpers");
        compare(entries, entry -> entry.role() == Role.METADATA, 64,
                "0fd374d6693f8ca89b75bfc36d05f3eafcb829150abb88d8b223bda509c92a33", "model metadata");
        var inventory = new NativeSourceInventory(entries, record);
        if (!inventory.metamodel.stream().map(Entry::source).toList().equals(List.of(ANNOTATION_BEARING)))
            throw new IOException("Native source inventory mismatch: selected metamodel owner");
        return inventory;
    }

    private static void compare(List<Entry> entries, Predicate<Entry> selected, int expected, String digest, String group)
            throws IOException {
        var subset = entries.stream().filter(selected).toList();
        var lock = new StringBuilder();
        for (var entry : subset) lock.append(entry.source()).append('\t').append(entry.sha256()).append('\n');
        if (subset.size() != expected || !NativeNumbers.digest(lock.toString().getBytes(StandardCharsets.UTF_8)).equals(digest))
            throw new IOException("Native source inventory mismatch: " + group);
    }

    List<Entry> admitted() { return admitted; }
    List<Entry> entries() { return entries; }
    List<Entry> metadata() { return metadata; }
    List<Entry> metamodel() { return metamodel; }
    String record() { return record; }

    Entry requireEntry(String source) throws IOException {
        var entry = bySource.get(source);
        if (entry == null) throw new IOException("Missing native inventory binding for " + source);
        return entry;
    }

    NativeSourceInventory withRegisteredOwners() throws IOException {
        verifyTypeMetamodelPins();
        requireCandidate(InternalMapRuntimeProduct.NATIVE, InternalMapRuntimeProduct.SHA, Role.RUNTIME_HELPER);
        requireCandidate(DeclarationContainersProduct.MODULES, DeclarationContainersProduct.MODULES_SHA, Role.COUNTERPART);
        requireCandidate(CallableSequenceProduct.NATIVE, CallableSequenceProduct.NATIVE_SHA, Role.COUNTERPART);
        for (var pin : NativeThrowableProduct.PINS.entrySet()) requireCandidate(pin.getKey(), pin.getValue(), Role.COUNTERPART);
        var containers = DeclarationContainersProduct.allNativePins();
        for (var pin : containers.entrySet())
            requireCandidate(pin.getKey(), pin.getValue(),
                    IterableLoopsProduct.NATIVE_PINS.containsKey(pin.getKey()) || IterableEnumerationProduct.PINS.containsKey(pin.getKey())
                            ? Role.RUNTIME_HELPER : Role.METAMODEL);
        var combined = new StringBuilder(HEADER).append('\n');
        var selected = new ArrayList<Entry>();
        for (var entry : entries) {
            var disposition = switch (entry.source()) {
                case TypeMetamodelProduct.NATIVE, InternalMapRuntimeProduct.NATIVE,
                        DeclarationContainersProduct.MODULES, DeclarationContainersProduct.MODEL_ERROR,
                        AppliedInterfaceProduct.WHOLE_NATIVE, AppliedClassProduct.DEFAULT_PROVIDER,
                        IterableLoopsProduct.ABSTRACT, IterableLoopsProduct.OBJECT,
                        NativeThrowableProduct.ASSERTION, NativeThrowableProduct.TRACE,
                        CallableSequenceProduct.NATIVE -> Disposition.WHOLE_OWNER;
                case NativeThrowableProduct.EXCEPTION -> Disposition.ADAPTED_WHOLE;
                case NativeThrowableProduct.MAPPED -> Disposition.JDK_MAPPED;
                case TypeMetamodelProduct.METAMODEL -> Disposition.PARTIAL_OWNER;
                default -> IterableEnumerationProduct.PINS.containsKey(entry.source()) ? Disposition.ADAPTED_WHOLE
                        : OpenNominalProduct.NATIVE_PINS.containsKey(entry.source())
                            && (entry.source().endsWith("/OpenClassTypeImpl.java") || entry.source().endsWith("/OpenInterfaceTypeImpl.java"))
                                ? Disposition.WHOLE_OWNER
                                : containers.containsKey(entry.source()) ? Disposition.PARTIAL_OWNER : entry.disposition();
            };
            selected.add(new Entry(entry.source(), entry.sha256(), entry.role(), disposition));
            combined.append(entry.source()).append('\t').append(entry.sha256()).append('\t')
                    .append(entry.role()).append('\t').append(disposition).append('\n');
        }
        return new NativeSourceInventory(selected, combined.toString());
    }

    void verifyTypeMetamodelPins() throws IOException {
        requireCandidate(TypeMetamodelProduct.NATIVE, TypeMetamodelProduct.NATIVE_SHA, Role.COUNTERPART);
        requireCandidate(TypeMetamodelProduct.METAMODEL, TypeMetamodelProduct.METAMODEL_SHA, Role.METAMODEL);
        requireCandidate(NominalDescriptorProduct.SOURCE, NominalDescriptorProduct.DIGEST, Role.REIFICATION);
    }

    private void requireCandidate(String source, String digest, Role role) throws IOException {
        var entry = bySource.get(source);
        if (entry == null || !entry.sha256().equals(digest) || entry.role() != role)
            throw new IOException("Missing native inventory binding for " + source);
    }

    void verifyReuse(VerifiedLanguageSourceSet.Result frontend, List<PrimitiveArrayRuntimeProduct.Wrapper> wrappers)
            throws IOException {
        var counterparts = frontend.units().stream().flatMap(unit -> unit.javaCounterparts().stream()).collect(Collectors.toSet());
        var expected = entries.stream().filter(entry -> entry.role() == Role.COUNTERPART)
                .map(Entry::source).collect(Collectors.toSet());
        if (!expected.equals(counterparts)) throw new IOException("Native source inventory counterpart paths differ from the checked export");
        for (var path : counterparts) verifyDigest(path, frontend.sourceDigests().get(path));
        var generated = entries.stream().filter(entry -> entry.disposition() == Disposition.GENERATED_WHOLE)
                .map(Entry::source).collect(Collectors.toSet());
        if (!generated.equals(wrappers.stream().map(PrimitiveArrayRuntimeProduct.Wrapper::upstream).collect(Collectors.toSet())))
            throw new IOException("Native source inventory wrapper paths differ from the generated sources");
        for (var wrapper : wrappers) verifyDigest(wrapper.upstream(), wrapper.digest());
    }

    void verifyProvenance(Map<String, String> provenance) throws IOException {
        for (var pin : provenance.entrySet())
            if (bySource.containsKey(pin.getKey())) verifyDigest(pin.getKey(), pin.getValue());
    }

    private void verifyDigest(String path, String digest) throws IOException {
        var entry = bySource.get(path);
        if (entry == null || !entry.sha256().equals(digest))
            throw new IOException("Native source inventory digest differs: " + path);
    }

    record Bindings(String helpers, String metadata, String metamodel) {}

    Bindings reconcile(Path classes) throws IOException {
        for (var entry : entries) {
            var present = Files.isRegularFile(classes.resolve(entry.classPath()));
            var expected = entry.disposition() != Disposition.PENDING && entry.disposition() != Disposition.EXCLUDED
                    && entry.disposition() != Disposition.JDK_MAPPED;
            if (present != expected) throw new IOException("Native source inventory owner disagrees with build: " + entry.source());
        }
        var expectedMetadata = metadata.stream().map(Entry::classPath).collect(Collectors.toSet());
        try (var paths = Files.walk(classes.resolve(METADATA_PACKAGE_PATH))) {
            var actualMetadata = paths.filter(Files::isRegularFile).map(classes::relativize)
                    .map(path -> path.toString().replace(File.separatorChar, '/')).collect(Collectors.toSet());
            if (!actualMetadata.equals(expectedMetadata))
                throw new IOException("Native metadata class paths differ from the pinned definitions: " + actualMetadata);
        }
        return new Bindings(ledger(classes, admitted, "unchanged whole Java source"),
                ledger(classes, metadata, "unchanged whole model metadata source"),
                ledger(classes, metamodel, "unchanged whole metamodel interface source"));
    }

    private static String ledger(Path classes, List<Entry> selected, String attribution) throws IOException {
        var ledger = new StringBuilder("upstream_path\tsource_sha256\tclass_entry\tclass_sha256\tselection\n");
        for (var entry : selected) {
            var path = entry.classPath();
            ledger.append(entry.source()).append('\t').append(entry.sha256()).append('\t').append(path).append('\t')
                    .append(NativeNumbers.digest(Files.readAllBytes(classes.resolve(path)))).append('\t').append(attribution).append('\n');
        }
        return ledger.toString();
    }
}
