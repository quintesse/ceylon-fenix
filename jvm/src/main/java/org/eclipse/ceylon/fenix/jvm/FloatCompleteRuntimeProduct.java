package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNativeNumbers;

final class FloatCompleteRuntimeProduct {
    static final String SOURCE = "Float.complete";
    static final String SOURCE_DIGEST = FloatProtocolRuntimeProduct.UPSTREAM_DIGEST;
    static final String BINDINGS = "float-complete-owner.tsv";

    private static final Map<String, String> STATIC = Map.of(
            "sum", "(Lceylon/language/Iterable;)D",
            "product", "(Lceylon/language/Iterable;)D",
            "min", FloatExtremaRuntimeProduct.DESCRIPTOR,
            "max", FloatExtremaRuntimeProduct.DESCRIPTOR,
            "smallest", "(DD)D",
            "largest", "(DD)D",
            "parse", "(Ljava/lang/String;)Ljava/lang/Object;",
            "format", "(DJJILceylon/language/Character;)Ljava/lang/String;");
    private static final String SCALAR_COMPARE = "(DDLjava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";

    private FloatCompleteRuntimeProduct() {}

    static String source(byte[] original, byte[] scalar, boolean nominalInstanceEquality) {
        var upstream = new String(original, StandardCharsets.UTF_8).replace("\r\n", "\n");
        var helpers = new String(scalar, StandardCharsets.UTF_8).replace("\r\n", "\n");
        var start = helpers.indexOf("    public static <T> T compare(");
        var end = helpers.indexOf("\n    }", start) + "\n    }".length();
        require(start >= 0 && end > start, "scalar comparison");
        var compare = helpers.substring(start, end).replace(
                "new Exception(\"NaN is not comparable\")", "new Exception(new String(\"NaN is not comparable\"))");
        var source = replace(upstream, "implements Number<Float>", "implements NumericValue, Number<Float>");
        source = replace(source, "package ceylon.language;", """
                package ceylon.language;

                import org.eclipse.ceylon.fenix.runtime.NumericValue;""");
        source = replace(source, "min = Math.max(min, x);", "min = Math.min(min, x);");
        if (nominalInstanceEquality)
            source = replace(source, "return equals(value, that);",
                    "return (that instanceof Integer || that instanceof Float) && equals(value, that);");
        source = replace(source, """
                        else if (that instanceof Float) {
                            return value == ((Float)that).value;
                """ + "        } ", """
                        else if (that instanceof Float) {
                            return value == ((Float)that).value;
                        }
                        else if (that instanceof NumericValue numeric) {
                            if (!numeric.$integer()) return value == numeric.$double();
                            long integer = numeric.$long();
                            return value == integer && integer > -Integer.TWO_FIFTY_THREE
                                    && integer < Integer.TWO_FIFTY_THREE;
                        }""");
        return source.substring(0, source.lastIndexOf('}')) + """
                    @Ignore
                    public boolean $integer() { return false; }

                    @Ignore
                    public long $long() { return (long)value; }

                    @Ignore
                    public double $double() { return value; }

                """ + compare + "\n}\n";
    }

    private static String replace(String source, String before, String after) {
        int at = source.indexOf(before);
        require(at >= 0 && source.indexOf(before, at + before.length()) < 0, before);
        return source.substring(0, at) + after + source.substring(at + before.length());
    }

    static String bindings(VerifiedNativeNumbers checked, List<FloatDirectRuntimeProduct.Slot> direct) {
        require(checked.floating().getMembers().stream().filter(d -> d.isStatic() && d.isShared())
                .map(d -> d.getName()).collect(java.util.stream.Collectors.toSet()).equals(STATIC.keySet()),
                "checked static surface");
        var slots = direct.stream().filter(slot -> !slot.isStatic()).toList();
        require(slots.size() == 30, "checked instance surface");
        var rows = new StringBuilder("owner\tmember\tdescriptor\tselection\n");
        for (var slot : slots) row(rows, slot.name(), slot.descriptor(), "checked constructor or member");
        STATIC.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(
                entry -> row(rows, entry.getKey(), entry.getValue(), "checked static member"));
        row(rows, "$integer", "()Z", "Fenix NumericValue");
        row(rows, "$long", "()J", "Fenix NumericValue");
        row(rows, "$double", "()D", "Fenix NumericValue");
        row(rows, "compare", SCALAR_COMPARE, "Fenix scalar comparison");
        return rows.toString();
    }

    private static void row(StringBuilder rows, String name, String descriptor, String selection) {
        rows.append(LanguageRuntime.FLOAT).append('\t').append(name).append('\t').append(descriptor)
                .append('\t').append(selection).append('\n');
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var owner = loader.loadClass(LanguageRuntime.FLOAT);
        var methods = owner.getDeclaredMethods();
        require(methods.length + owner.getDeclaredConstructors().length == 122
                && Arrays.stream(methods).filter(method -> method.isBridge() && method.isSynthetic()).count() == 18,
                "complete method and bridge inventory");
        require(List.of(owner.getInterfaces()).stream().map(Class::getName).toList().equals(List.of(
                "org.eclipse.ceylon.fenix.runtime.NumericValue", "ceylon.language.Number", "ceylon.language.Exponentiable",
                "org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType", "java.io.Serializable", "java.lang.Comparable")),
                "complete interfaces");
        var lookup = MethodHandles.publicLookup();
        for (var name : List.of("$integer", "$long", "$double"))
            lookup.findVirtual(owner, name, MethodType.methodType(switch (name) {
                case "$integer" -> boolean.class;
                case "$long" -> long.class;
                default -> double.class;
            }));
        lookup.findStatic(owner, "compare", MethodType.fromMethodDescriptorString(SCALAR_COMPARE, loader));
        for (var entry : STATIC.entrySet())
            lookup.findStatic(owner, entry.getKey(), MethodType.fromMethodDescriptorString(entry.getValue(), loader));
    }

    private static void require(boolean condition, String site) {
        if (!condition) throw new IllegalStateException("Unexpected complete Float owner " + site);
    }
}
