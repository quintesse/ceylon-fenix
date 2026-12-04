package org.eclipse.ceylon.fenix.jvm;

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

    private final byte[] archive;
    private final Set<String> classEntries;
    private final JvmInstanceMembers members;
    Map<String, byte[]> modelClasses() throws IOException {
        var result = new TreeMap<String, byte[]>();
        try (var zip = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(archive))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry())
                if (entry.getName().endsWith(".class"))
                    result.put(entry.getName().substring(0, entry.getName().length() - 6).replace('/', '.'), zip.readAllBytes());
        }
        return result;
    }
    final RuntimeTopLevels topLevels;

    private LanguageRuntime(byte[] archive, Set<String> classEntries,
                            JvmInstanceMembers members, Map<String, byte[]> holders) {
        this.archive = archive;
        this.classEntries = classEntries;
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
            throw invalid(supplied, "archive fingerprint mismatch for the pinned upstream language JAR");
        } catch (DependencyInputException e) {
            throw e;
        } catch (IOException e) {
            throw invalid(supplied, "cannot read JAR: " + e.getMessage());
        }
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
                BYTE, FLOAT, INTEGER, STRING, LIST, SEQUENCE, SEQUENTIAL, TUPLE, EMPTY_SINGLETON, COMPARISON, CALLABLE, BOOLEAN, ITERATOR, FINISHED, SUMMABLE, ORDINAL,
                INVERTIBLE, INVERTIBLE + "$impl", BINARY, BINARY + "$impl",
                COMPARABLE, COMPARABLE + "$impl", ENUMERABLE, ENUMERABLE + "$impl", SMALLEST, LARGEST,
                "ceylon.language.Integral", "ceylon.language.Integral$impl",
                "ceylon.language.Number", "ceylon.language.Number$impl",
                "ceylon.language.Numeric", "ceylon.language.Exponentiable",
                "ceylon.language.Multiplicable", "ceylon.language.Scalable",
                UpstreamIteration.RANGE_OWNER));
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
        return new LanguageRuntime(archive, Set.copyOf(owners), new JvmInstanceMembers(memberFiles), holders);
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

    JvmInstanceMembers members() { return members; }

    JvmInstanceMembers upstreamMembers() {
        return members;
    }

    ReifiedIterableMembers reifiedIterableMembers() {
        return new ReifiedIterableMembers(members);
    }

    static boolean standaloneSingleton(String binding) {
        return SINGLETON.equals(binding) || COMPARISON_CASES.contains(binding) || RUNTIME_SINGLETONS.contains(binding);
    }

    static boolean standaloneReference(String binding) {
        return binding.startsWith("ceylon.language.")
                || binding.startsWith("org.eclipse.ceylon.compiler.java.runtime.")
                || binding.startsWith("org.eclipse.ceylon.compiler.java.language.")
                || binding.equals("org.eclipse.ceylon.compiler.java.Util");
    }

    private static String binaryName(String classEntry) {
        return classEntry.substring(0, classEntry.length() - ".class".length()).replace('/', '.');
    }

    private static String classEntry(String binaryName) {
        return binaryName.replace('.', '/') + ".class";
    }
}
