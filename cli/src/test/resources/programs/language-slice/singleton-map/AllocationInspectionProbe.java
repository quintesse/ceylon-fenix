package org.eclipse.ceylon.fenix.jvm;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.function.Predicate;
import java.util.jar.JarFile;

public final class AllocationInspectionProbe {
    public static void main(String[] args) throws Exception {
        var output = Path.of(args[1]);
        var receipts = LanguageLibraryBuilder.inspectWithModuleDescriptors(Path.of(args[0]), output);
        var rows = receipts.inventory().lines().skip(1).map(line -> line.split("\t", -1)).toList();
        var missing = receipts.firstMissing().lines().skip(1).map(line -> line.split("\t", -1)).toList();
        check(rows.stream().allMatch(row -> row.length == 15), "report column count");
        check(count(rows, "unit") == 223 && count(rows, "descriptor") == 7 && count(rows, "native") == 227,
                "verified source and catalog reconciliation");
        var ids = new HashSet<String>();
        for (var row : rows) {
            if (row[0].equals("site")) check(ids.add(row[3]), "distinct graph site " + row[3]);
        }
        int accounted = rows.stream().filter(row -> row[0].equals("unit")).mapToInt(row -> Integer.parseInt(row[14])).sum();
        check(ids.size() == accounted && rows.stream().filter(row -> row[0].equals("edge")).allMatch(row -> ids.contains(row[3])),
                "site and edge coverage");
        check(has(rows, row -> row[0].equals("receipt") && row[5].equals("ceylon.language::Iterable.size")
                && row[10].equals("CHECKED_BODY") && row[12].equals("ceylon.language.Iterable.getSize()J")), "actual checked size");
        check(has(rows, row -> row[0].equals("edge") && row[5].equals("ceylon.language::Iterable.size")
                && row[6].equals("CALL") && row[8].contains("Iterable.count@") && row[10].equals("VERIFIED_DISPATCH")),
                "proved size invocation binds the checked call occurrence");
        check(has(rows, row -> row[0].equals("edge") && row[5].equals("ceylon.language::Iterable.size")
                && row[6].equals("READ") && row[8].contains("Iterable.count@") && row[10].equals("UNINSTRUMENTED")),
                "separate checked member read retains its own status");
        check(has(rows, row -> row[0].equals("edge") && row[5].equals("ceylon.language::Summary.hash")
                && row[6].equals("OPERATOR") && row[8].isEmpty() && row[10].equals("VERIFIED_OPERATOR")),
                "raw operator carries no model target");
        check(has(rows, row -> row[0].equals("dispatch") && row[5].equals("ceylon.language::Summary.hash")
                && row[6].equals("LREM") && row[8].equals("ceylon.language::Integer.remainder")
                && row[13].equals("ceylon.language.Integer.remainder(JJ)J")), "verified remainder target and opcode");
        check(has(rows, row -> row[0].equals("receipt") && row[5].equals("ceylon.language::Iterable.iterator")
                && row[10].equals("FORMAL_CONTRACT") && row[14].equals("()Lceylon/language/Iterator<+TElement;>;")),
                "published covariant iterator");
        check(has(rows, row -> row[0].equals("edge") && row[10].equals("ERASED") && row[14].contains("enclosing lowered body")),
                "erased local read tied to enclosing implementation");
        check(has(rows, row -> row[0].equals("receipt") && row[5].equals("ceylon.language::String.split")
                && row[10].equals("NATIVE") && row[14].startsWith("1871-1894")), "actual native span");
        check(has(rows, row -> row[0].equals("native-edge") && row[5].equals("ceylon.language::String.split")
                && row[10].equals("VERIFIED_NATIVE_BINDING") && row[13].equals("language/runtime/ceylon/language/String.java")),
                "known native counterpart tied to the selected span");
        check(has(rows, row -> row[0].equals("class") && row[1].endsWith("AbstractArrayIterable$1.class")
                && row[10].equals("DERIVED_HELPER") && row[13].endsWith("AbstractArrayIterable.java")
                && row[14].equals("iterator()Lceylon/language/Iterator;")), "native anonymous cursor");
        check(has(rows, row -> row[0].equals("source-provider") && row[1].endsWith("AbstractArrayIterable.java")
                && row[12].contains("AbstractArrayIterator.<init>(") && row[13].endsWith("AbstractArrayIterator.java")),
                "authenticated reference-array provider");
        check(has(rows, row -> row[0].equals("edge") && row[6].equals("CALL")
                && row[7].contains("Iterable.partition.") && row[8].contains("Array.ofSize@")
                && row[10].equals("VERIFIED_DISPATCH")), "checked nested native sized constructor");
        check(has(rows, row -> row[0].equals("site") && row[5].equals("ceylon.language::Iterable.partition")
                && row[4].startsWith("1352:") && row[10].equals("RECEIPTED")), "checked partition body is implemented");
        var partitionEdges = rows.stream().filter(row -> row[0].equals("edge") && row[5].startsWith("ceylon.language::Iterable.partition.")
                && (row[6].equals("READ") || row[6].equals("CALL"))).toList();
        check(partitionEdges.size() == 21 && partitionEdges.stream().filter(row -> row[6].equals("CALL")).count() == 7
                && partitionEdges.stream().allMatch(row -> row[10].equals("VERIFIED_DISPATCH") || row[10].equals("ERASED")),
                "all earlier missing partition calls and reads have scoped evidence");
        check(has(rows, row -> row[0].equals("site") && row[5].equals("ceylon.language::Iterable.indexes")
                && row[10].equals("RECEIPTED")), "old missing indexes body has an actual implementation");
        check(has(rows, row -> row[0].equals("edge") && row[5].equals("ceylon.language::Iterable.indexes")
                && row[6].equals("READ") && row[8].contains("Iterable.size@") && row[10].equals("VERIFIED_DISPATCH")),
                "old missing indexes size read dispatches virtually");
        check(has(rows, row -> row[0].equals("edge") && row[5].equals("ceylon.language::Iterable.indexes")
                && row[6].equals("OPERATOR") && row[10].equals("VERIFIED_OPERATOR"))
                && has(rows, row -> row[0].equals("dispatch") && row[5].equals("ceylon.language::Sequence.indexes")
                        && row[13].startsWith("ceylon.language.span_.span(")), "actual checked operator factories");
        check(!missing.isEmpty() && missing.getFirst()[5].equals("ceylon.language::Span.by")
                && missing.getFirst()[10].equals("UNSUPPORTED") && missing.getFirst()[14].contains("Span.By")
                && missing.stream().noneMatch(row -> row[5].contains("Iterable.partition") || row[5].contains("Iterable.indexes")),
                "the next original missing body needs both checked Span.By cursor cases");
        check(has(rows, row -> row[0].equals("native") && row[1].endsWith("LazyInvokingIterable.java")
                && row[10].equals("PENDING")) && missing.stream().noneMatch(row -> Arrays.toString(row).contains("LazyInvokingIterable")),
                "pending Java helper has no checked dependency");
        check(has(rows, row -> row[10].equals("VERIFIED_JDK")) && has(rows, row -> row[10].equals("EXCLUDED_BACKEND"))
                && has(rows, row -> row[10].equals("UNINSTRUMENTED")), "separate proof and omission states");
        check(has(rows, row -> row[0].equals("staged-input") && row[1].endsWith("Iterable.java") && row[2].length() == 64)
                && has(rows, row -> row[0].equals("resource") && row[2].length() == 64), "actual staged and resource digests");
        try (var jar = new JarFile(output.toFile())) {
            check(jar.stream().noneMatch(entry -> entry.getName().contains("allocation-inspection")), "evidence stays outside the archive");
            check(List.of("Range", "Span", "Measure", "span_", "measure_", "Span$Cursor", "Measure$Cursor",
                    "IntegerMeasureCursor$").stream().allMatch(owner -> jar.getJarEntry("ceylon/language/" + owner + ".class") != null)
                    && jar.getJarEntry("ceylon/language/Span$By.class") == null, "genuine public range and independent internal search cursor outputs");
        }
        Files.writeString(Path.of(args[2]), receipts.inventory());
        Files.writeString(Path.of(args[3]), receipts.firstMissing());
    }

    private static long count(List<String[]> rows, String kind) {
        return rows.stream().filter(row -> row[0].equals(kind)).count();
    }

    private static boolean has(List<String[]> rows, Predicate<String[]> match) {
        return rows.stream().anyMatch(match);
    }

    private static void check(boolean passed, String reason) {
        if (!passed) throw new AssertionError(reason);
    }
}
