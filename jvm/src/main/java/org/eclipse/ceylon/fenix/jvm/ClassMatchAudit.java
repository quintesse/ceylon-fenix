package org.eclipse.ceylon.fenix.jvm;

import java.lang.classfile.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

/** Pairs local implementation classes without hiding their remaining ABI properties. */
public final class ClassMatchAudit {
    private ClassMatchAudit() {}
    private static Map<String, ClassModel> classes(Path jar) throws Exception {
        var result = new TreeMap<String, ClassModel>();
        try (var archive = new JarFile(jar.toFile())) {
            for (var entry : archive.stream().filter(e -> e.getName().endsWith(".class")).toList())
                try (var input = archive.getInputStream(entry)) { result.put(entry.getName(), ClassFile.of().parse(input.readAllBytes())); }
        }
        return result;
    }
    private static String source(ClassModel c) {
        String path = c.thisClass().asInternalName(); int slash = path.lastIndexOf('/');
        return path.substring(0, slash+1) + c.findAttribute(Attributes.sourceFile()).orElseThrow().sourceFile().stringValue();
    }
    private static boolean anonymous(ClassModel c) {
        return c.findAttribute(Attributes.innerClasses()).stream().flatMap(a -> a.classes().stream())
                .anyMatch(i -> i.innerClass().asInternalName().equals(c.thisClass().asInternalName()) && i.innerName().isEmpty());
    }
    private static String metadata(Map<String, String> inventory, String owner) {
        String value = inventory.getOrDefault("class " + owner + "\tmetadata-visible", "");
        return value.contains("/metadata/Method;") && value.contains("/metadata/LocalDeclaration;")
                && value.contains("/metadata/Name;") ? value : null;
    }
    private static String shape(ClassModel c, Map<String, String> inventory, String path, Normalizer normalize) {
        var enclosing = c.findAttribute(Attributes.enclosingMethod());
        if (enclosing.isEmpty()) return null;
        var e = enclosing.get();
        return source(c) + "\t" + normalize.apply(e.enclosingClass().asInternalName()) + "\t"
                + e.enclosingMethod().map(m -> m.name().stringValue() + normalize.apply(m.type().stringValue())).orElse("<init>")
                + "\t" + normalize.apply(inventory.getOrDefault("class " + path + "\tsignature", ""))
                + "\t" + normalize.apply(c.superclass().map(s -> s.asInternalName()).orElse(""))
                + "\t" + c.methods().stream().filter(m -> !m.methodName().equalsString("<init>")
                        && (m.flags().flagsMask() & ClassFile.ACC_SYNTHETIC) == 0)
                    .map(m -> m.methodName().stringValue() + normalize.apply(m.methodType().stringValue())).sorted().toList();
    }
    private static final class Normalizer {
        final Map<String, String> names = new HashMap<>(); final Pattern pattern;
        Normalizer(Map<String, String> beforeToAfter) {
            beforeToAfter.forEach((old, modern) -> names.put(modern.replaceFirst("\\.class$", ""), old.replaceFirst("\\.class$", "")));
            pattern = names.isEmpty() ? Pattern.compile("(?!)") : Pattern.compile("(?:" + String.join("|", names.keySet().stream()
                    .sorted(Comparator.comparingInt(String::length).reversed()).map(Pattern::quote).toList())
                    + ")(?=\\.class(?:\\t| |$)|[;<>,\\]]|$)");
        }
        String apply(String value) { return pattern.matcher(value).replaceAll(m -> java.util.regex.Matcher.quoteReplacement(names.get(m.group()))); }
    }
    public static void main(String[] args) throws Exception {
        if (args.length < 3 || args.length > 4) throw new IllegalArgumentException("ClassMatchAudit pinned.jar candidate.jar report-directory [classified.tsv]");
        var before = JarAbi.inventory(Path.of(args[0])); var after = JarAbi.inventory(Path.of(args[1]));
        var oldClasses = classes(Path.of(args[0])); var modernClasses = classes(Path.of(args[1]));
        var matches = new TreeMap<String, String>(); var reasons = new TreeMap<String, String>();
        var left = new TreeMap<String, List<String>>(); var right = new TreeMap<String, List<String>>();
        for (var entry : oldClasses.entrySet()) {
            String annotation = metadata(before, entry.getKey());
            if (annotation != null && anonymous(entry.getValue())) left.computeIfAbsent(source(entry.getValue()) + "\t" + annotation, k -> new ArrayList<>()).add(entry.getKey());
        }
        for (var entry : modernClasses.entrySet()) {
            String annotation = metadata(after, entry.getKey());
            if (annotation != null) right.computeIfAbsent(source(entry.getValue()) + "\t" + annotation, k -> new ArrayList<>()).add(entry.getKey());
        }
        unique(left, right, matches, reasons, "exact callable declaration metadata and Ceylon source");
        boolean changed;
        do {
            int count = matches.size(); left.clear(); right.clear(); var normalize = new Normalizer(matches);
            for (var entry : oldClasses.entrySet()) if (!matches.containsKey(entry.getKey()) && anonymous(entry.getValue()) && metadata(before, entry.getKey()) == null) {
                String key = shape(entry.getValue(), before, entry.getKey(), new Normalizer(Map.of()));
                if (key != null) left.computeIfAbsent(key, k -> new ArrayList<>()).add(entry.getKey());
            }
            for (var entry : modernClasses.entrySet()) if (!matches.containsValue(entry.getKey()) && anonymous(entry.getValue()) && metadata(after, entry.getKey()) == null) {
                String key = shape(entry.getValue(), after, entry.getKey(), normalize);
                if (key != null) right.computeIfAbsent(key, k -> new ArrayList<>()).add(entry.getKey());
            }
            unique(left, right, matches, reasons, "unique source/enclosing method/ancestry/declared method shape");
            changed = matches.size() != count;
        } while (changed);
        var alignment = new TreeMap<>(matches);
        // A renumbered class may take another class's old physical name. Keep
        // any unresolved occupant explicit instead of pairing it by that name.
        for (String modern : modernClasses.keySet())
            if (!matches.containsValue(modern) && matches.containsKey(modern) && !matches.get(modern).equals(modern))
                alignment.put("unmatched-candidate/" + modern, modern);
        var normalize = new Normalizer(alignment); var aligned = new TreeMap<String, String>();
        after.forEach((key, value) -> {
            String normalizedKey = normalize.apply(key);
            String property = key.substring(key.indexOf('\t')+1);
            String normalizedValue = property.startsWith("metadata") ? value : normalize.apply(value);
            if (aligned.putIfAbsent(normalizedKey, normalizedValue) != null) throw new IllegalStateException("Ambiguous normalized ABI key " + normalizedKey);
        });
        var output = Files.createDirectories(Path.of(args[2]));
        Files.write(output.resolve("class-matches.tsv"), matches.entrySet().stream().map(e -> e.getKey()+"\t"+e.getValue()+"\t"+reasons.get(e.getKey())).toList());
        var metadataProof = new ArrayList<String>();
        matches.forEach((old, modern) -> {
            if (reasons.get(old).startsWith("exact callable")) metadataProof.add(old+"\t"+modern+"\t"
                    + Objects.equals(metadata(before,old),metadata(after,modern))+"\t"+metadata(before,old));
        });
        Files.write(output.resolve("callable-metadata.tsv"), metadataProof);
        Files.write(output.resolve("before.tsv"), before.entrySet().stream().map(e -> e.getKey()+"\t"+e.getValue()).toList());
        Files.write(output.resolve("after-name-aligned.tsv"), aligned.entrySet().stream().map(e -> e.getKey()+"\t"+e.getValue()).toList());
        var differences = JarAbi.compare(before, aligned); var counts = new TreeMap<String, Integer>();
        differences.forEach(d -> counts.merge(d.kind(), 1, Integer::sum));
        Files.write(output.resolve("name-aligned-differences.tsv"), differences.stream().map(JarAbi.Difference::line).toList());
        var accounting = new ArrayList<String>();
        var artifactProperties = new HashMap<String, String>();
        if (args.length == 4) for (String line : Files.readAllLines(Path.of(args[3]))) {
            var p = line.split("\t");
            if (p[0].startsWith("javac-version:")) artifactProperties.put(p[2]+"\t"+p[3],p[0]);
        }
        var checkpoint = new ArrayList<String>(metadataProof.stream().map(p -> "restored callable metadata\t"+p).toList());
        for (var d : JarAbi.compare(before, after)) if (d.kind().equals("class-removed")) {
            String owner = d.key().split(" ")[1].split("\t")[0]; String property = d.key().substring(d.key().indexOf('\t')+1);
            String counterpart = matches.get(owner);
            String classification = counterpart != null ? "matched class: " + counterpart
                    : artifactProperties.containsKey(d.key()) ? "proven artifact: " + artifactProperties.get(d.key()) : "unexplained removed property";
            String value = counterpart == null ? null : after.get("class " + counterpart + "\t" + property);
            accounting.add(classification+"\t"+d.line()+"\t"+Objects.toString(value,"<absent>")
                    +"\t"+(Objects.equals(d.before(),value) ? "property identical" : "property differs; retained in name-aligned comparison"));
            if (artifactProperties.containsKey(d.key())) checkpoint.add(classification+"\t"+d.line());
        }
        Files.write(output.resolve("class-removed-accounting.tsv"), accounting);
        Files.write(output.resolve("approved-checkpoint-removed-accounting.tsv"), checkpoint);
        String summary = "Matched " + matches.size() + " local classes (" + matches.entrySet().stream().filter(e -> !e.getKey().equals(e.getValue())).count()
                + " renamed); name-aligned ABI: " + differences.size() + " " + counts;
        Files.writeString(output.resolve("summary.txt"), summary+"\n"); System.out.println(summary);
    }
    private static void unique(Map<String, List<String>> left, Map<String, List<String>> right, Map<String, String> matches,
            Map<String, String> reasons, String reason) {
        for (var e : left.entrySet()) if (e.getValue().size()==1 && right.containsKey(e.getKey()) && right.get(e.getKey()).size()==1) {
            String old = e.getValue().getFirst(), modern = right.get(e.getKey()).getFirst();
            matches.put(old, modern); reasons.put(old, reason);
        }
    }
}
