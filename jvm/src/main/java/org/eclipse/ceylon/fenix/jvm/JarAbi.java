package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.lang.classfile.*;
import java.lang.classfile.attribute.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.jar.JarFile;

/** Deterministic, class-loading-free ABI inventories using the JDK 25 ClassFile API. */
public final class JarAbi {
    private static final String METADATA = "Lorg/eclipse/ceylon/compiler/java/metadata/";

    private JarAbi() {}

    /** A key identifies an owner/member and one ABI property; values never contain raw newlines. */
    public static SortedMap<String, String> inventory(Path jar) throws IOException {
        var result = new TreeMap<String, String>();
        try (var archive = new JarFile(jar.toFile())) {
            // Versioned entries have separate keys: no host-dependent multi-release selection.
            for (var entry : archive.stream().filter(e -> !e.isDirectory() && e.getName().endsWith(".class"))
                    .sorted(Comparator.comparing(java.util.jar.JarEntry::getName)).toList()) {
                ClassModel model;
                try (var input = archive.getInputStream(entry)) {
                    model = ClassFile.of().parse(input.readAllBytes());
                }
                String owner = "class " + entry.getName();
                if (result.containsKey(owner + "\tname")) throw new IOException("Duplicate class entry: " + entry.getName());
                put(result, owner, "name", model.thisClass().asInternalName());
                put(result, owner, "flags", flags(model.flags().flagsMask()));
                put(result, owner, "super", model.superclass().map(c -> c.asInternalName()).orElse(""));
                put(result, owner, "interfaces", model.interfaces().stream().map(c -> c.asInternalName()).toList().toString());
                // Nested access/static flags live in InnerClasses, not the class access_flags.
                model.findAttribute(Attributes.innerClasses()).ifPresent(a -> a.classes().stream()
                        .filter(i -> i.innerClass().asInternalName().equals(model.thisClass().asInternalName()))
                        .forEach(i -> put(result, owner, "inner-flags", flags(i.flagsMask()))));
                attributes(result, owner, model.attributes());
                for (var field : model.fields()) if (visible(field.flags().flagsMask())) {
                    String member = "field " + entry.getName() + " " + field.fieldName().stringValue()
                            + " " + field.fieldType().stringValue();
                    put(result, member, "flags", flags(field.flags().flagsMask()));
                    attributes(result, member, field.attributes());
                    field.findAttribute(Attributes.constantValue()).ifPresent(a ->
                            put(result, member, "constant", scalar(a.constant().constantValue())));
                }
                for (var method : model.methods()) if (visible(method.flags().flagsMask())) {
                    String member = "method " + entry.getName() + " " + method.methodName().stringValue()
                            + " " + method.methodType().stringValue();
                    put(result, member, "flags", flags(method.flags().flagsMask()));
                    attributes(result, member, method.attributes());
                    method.findAttribute(Attributes.exceptions()).ifPresent(a -> put(result, member, "throws",
                            a.exceptions().stream().map(c -> c.asInternalName()).sorted().toList().toString()));
                    method.findAttribute(Attributes.annotationDefault()).ifPresent(a ->
                            put(result, member, "annotation-default", value(a.defaultValue())));
                }
            }
        } catch (IllegalArgumentException ex) {
            throw new IOException("Invalid classfile in " + jar + ": " + ex.getMessage(), ex);
        }
        return Collections.unmodifiableSortedMap(result);
    }

    private static boolean visible(int flags) { return (flags & (ClassFile.ACC_PUBLIC | ClassFile.ACC_PROTECTED)) != 0; }
    private static String flags(int flags) { return String.format(Locale.ROOT, "0x%04x", flags); }
    private static void put(Map<String, String> into, String owner, String property, String value) {
        into.put(owner + "\t" + property, value);
    }

    private static void attributes(Map<String, String> into, String owner, List<Attribute<?>> attributes) {
        for (var attribute : attributes) {
            if (attribute instanceof SignatureAttribute a) put(into, owner, "signature", quote(a.signature().stringValue()));
            else if (attribute instanceof RuntimeVisibleAnnotationsAttribute a)
                annotations(into, owner, "metadata-visible", a.annotations());
            else if (attribute instanceof RuntimeInvisibleAnnotationsAttribute a)
                annotations(into, owner, "metadata-invisible", a.annotations());
            else if (attribute instanceof RuntimeVisibleParameterAnnotationsAttribute a)
                parameters(into, owner, "metadata-visible-parameter", a.parameterAnnotations());
            else if (attribute instanceof RuntimeInvisibleParameterAnnotationsAttribute a)
                parameters(into, owner, "metadata-invisible-parameter", a.parameterAnnotations());
        }
    }

    private static void parameters(Map<String, String> into, String owner, String property, List<List<Annotation>> parameters) {
        for (int i = 0; i < parameters.size(); i++) annotations(into, owner, property + "-" + i, parameters.get(i));
    }

    private static void annotations(Map<String, String> into, String owner, String property, List<Annotation> annotations) {
        var metadata = annotations.stream().filter(a -> a.className().stringValue().startsWith(METADATA))
                .map(JarAbi::annotation).sorted().toList();
        if (!metadata.isEmpty()) put(into, owner, property, metadata.toString());
    }

    private static String annotation(Annotation annotation) {
        return annotation.className().stringValue() + annotation.elements().stream()
                .map(e -> quote(e.name().stringValue()) + "=" + value(e.value())).sorted().toList();
    }

    private static String value(AnnotationValue value) {
        String content = switch (value) {
            case AnnotationValue.OfConstant c -> scalar(c.resolvedValue());
            case AnnotationValue.OfEnum e -> e.className().stringValue() + "." + e.constantName().stringValue();
            case AnnotationValue.OfClass c -> c.className().stringValue();
            case AnnotationValue.OfAnnotation a -> annotation(a.annotation());
            case AnnotationValue.OfArray a -> a.values().stream().map(JarAbi::value).toList().toString();
        };
        return (char) value.tag() + ":" + content;
    }

    private static String scalar(Object value) {
        if (value instanceof String s) return quote(s);
        if (value instanceof Character c) return Integer.toString(c);
        if (value instanceof Float f) return "float:" + Float.toHexString(f);
        if (value instanceof Double d) return "double:" + Double.toHexString(d);
        return value.getClass().getSimpleName() + ":" + value;
    }

    private static String quote(String text) {
        var result = new StringBuilder("\"");
        text.codePoints().forEach(c -> {
            if (c == '"' || c == '\\') result.append('\\').appendCodePoint(c);
            else if (c < 32 || c == 127) result.append(String.format(Locale.ROOT, "\\u%04x", c));
            else result.appendCodePoint(c);
        });
        return result.append('"').toString();
    }

    public record Difference(String kind, String key, String before, String after) {
        public String line() { return kind + "\t" + key + "\t" + Objects.toString(before, "<absent>")
                + "\t" + Objects.toString(after, "<absent>"); }
    }

    public static List<Difference> compare(Map<String, String> before, Map<String, String> after) {
        var keys = new TreeSet<>(before.keySet()); keys.addAll(after.keySet());
        var result = new ArrayList<Difference>();
        for (var key : keys) if (!Objects.equals(before.get(key), after.get(key))) {
            String change = !before.containsKey(key) ? "added" : !after.containsKey(key) ? "removed" : "changed";
            String category = key.startsWith("class ") ? "class" : key.startsWith("field ") ? "field" : "method";
            result.add(new Difference(category + "-" + change, key, before.get(key), after.get(key)));
        }
        return List.copyOf(result);
    }

    /** Usage: JarAbi before.jar after.jar [report-directory]. Exit 1 for differences, 2 for invalid input. */
    public static void main(String[] args) {
        if (args.length < 2 || args.length > 3) {
            System.err.println("Usage: JarAbi before.jar after.jar [report-directory]"); System.exit(2); return;
        }
        try {
            var before = inventory(Path.of(args[0])); var after = inventory(Path.of(args[1]));
            var differences = compare(before, after);
            var counts = new TreeMap<String, Long>();
            differences.forEach(d -> counts.merge(d.kind(), 1L, Long::sum));
            String summary = "ABI: " + classes(before) + " / " + classes(after) + " classes; "
                    + before.size() + " / " + after.size() + " properties; " + differences.size() + " differences " + counts;
            if (args.length == 3) {
                var output = Files.createDirectories(Path.of(args[2]));
                writeInventory(output.resolve("before.tsv"), before); writeInventory(output.resolve("after.tsv"), after);
                Files.write(output.resolve("differences.tsv"), differences.stream().map(Difference::line).toList());
                Files.writeString(output.resolve("summary.txt"), summary + "\n");
            } else differences.forEach(d -> System.out.println(d.line()));
            System.out.println(summary);
            if (!differences.isEmpty()) System.exit(1);
        } catch (IOException | RuntimeException e) {
            System.err.println("ABI input error: " + e.getMessage()); System.exit(2);
        }
    }

    private static long classes(Map<String, String> inventory) {
        return inventory.keySet().stream().filter(k -> k.startsWith("class ") && k.endsWith("\tname")).count();
    }
    private static void writeInventory(Path file, Map<String, String> inventory) throws IOException {
        Files.write(file, inventory.entrySet().stream().map(e -> e.getKey() + "\t" + e.getValue()).toList());
    }
}
