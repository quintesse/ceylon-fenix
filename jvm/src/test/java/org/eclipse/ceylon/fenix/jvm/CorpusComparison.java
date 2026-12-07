package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Exact per-case isolation evidence, independent of timings and staging paths. */
public final class CorpusComparison {
    private CorpusComparison() {}

    static Map<String, List<String>> outcomes(Path root) throws IOException {
        var result = new TreeMap<String, List<String>>();
        var lines = Files.readAllLines(root.resolve("results.tsv"));
        for (String line : lines.subList(1, lines.size())) {
            var fields = line.split("\t", -1);
            if (result.put(fields[0], List.of(fields[3], fields[4], fields[5], fields[6])) != null)
                throw new IOException("Duplicate case: " + fields[0]);
        }
        return result;
    }

    static Map<String, String> javaOutput(Path directory) throws Exception {
        var result = new TreeMap<String, String>();
        if (!Files.isDirectory(directory)) throw new IOException("Missing case: " + directory);
        try (var files = Files.walk(directory)) {
            for (var file : files.filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java") && p.toString().contains("generated-java")).toList()) {
                result.put(directory.relativize(file).toString().replace('\\', '/'),
                        HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))));
            }
        }
        return result;
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 3) throw new IllegalArgumentException("Supply before, after and report paths");
        Path before = Path.of(args[0]), after = Path.of(args[1]), report = Path.of(args[2]);
        var original = outcomes(before); var updated = outcomes(after);
        var expected = new TreeSet<>(LegacyCorpusRunner.cases().stream().map(LegacyCorpusRunner.Case::id).toList());
        if (!original.keySet().equals(expected) || !original.keySet().equals(updated.keySet()))
            throw new AssertionError("Comparison requires two complete corpus runs with identical case IDs");
        var differences = new ArrayList<String>();
        var hashes = new StringBuilder("case\tpath\tsha256\n");
        int sources = 0;
        for (String id : original.keySet()) {
            if (!original.get(id).equals(updated.get(id))) differences.add(id + "\toutcome/first cause");
            var left = javaOutput(before.resolve("cases/" + id));
            var right = javaOutput(after.resolve("cases/" + id));
            if (!left.equals(right)) differences.add(id + "\tgenerated Java");
            sources += left.size();
            left.forEach((name, hash) -> hashes.append(id).append('\t').append(name).append('\t').append(hash).append('\n'));
        }
        Files.createDirectories(report.toAbsolutePath().getParent());
        Files.writeString(report.resolveSibling(report.getFileName() + ".java-sha256.tsv"), hashes);
        String text = "Cases: " + original.size() + "; generated Java files: " + sources
                + "; differences: " + differences.size() + "\n" + String.join("\n", differences);
        Files.writeString(report, text); System.out.print(text);
        if (!differences.isEmpty()) throw new AssertionError("Corpus isolation differences; see " + report);
    }
}
