package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Keeps the selected bodies from the byte-pinned native String source. */
final class StringRuntimeProduct {
    static final String SOURCE = "ceylon/language/String.java";
    static final String BINDINGS = "string-bindings.tsv";
    static final String RECORD = """
            source\tselection\towner\tmember\tdescriptor
            language/runtime/ceylon/language/String.java\tString fast path and generic cursor body\tceylon.language.String\t<init>\t(Lceylon/language/Iterable;)V
            language/runtime/ceylon/language/String.java\tnative bodies\tceylon.language.String\tinstance,getSize,getFromFirst,iterator,getRest,pad,pad$character\tboxed owner and scalar helpers
            language/runtime/ceylon/language/String.java\tnative cursor\tceylon.language.String$StringIterator\tnext\t()Ljava/lang/Object;
            language/src/ceylon/language/Empty.ceylon\tcanonical traversal and checked map returning this\tceylon.language.Empty\titerator,map\tshared Iterable slots
            language/src/ceylon/language/Singleton.ceylon\tclosed Character descriptor and matching native box\tceylon.language.Singleton\t<init>\t(Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;Ljava/lang/Object;)V
            """;
    static final String OMISSIONS = """
            String constructor Array.ArrayIterable fast path\tOnly String, canonical Empty and Singleton<Character> are admitted by linked lowering; other collection inputs remain open
            String native source outside selected bodies\tComparable, Summable, SearchableList, Ranged, collection companions, tokenization, equality, membership, other text operations and class metadata are outside this projection
            String indexed and iterator signatures\tCharacter boxes use public Iterator and List slots, with no general Iterable or List transport
            String pad metadata\tThe checked defaulted parameter and retained overloads provide the default; the JVM Defaulted annotation is omitted
            """;

    static final int INTEGER_PARSER_FIRST_START = 2232;
    static final int INTEGER_PARSER_FIRST_END = 2239;

    private StringRuntimeProduct() {}

    static String extract(byte[] source, boolean listPrefix, boolean floatParser, boolean formatHelpers, boolean category, boolean integerParser) {
        // Ranges refer to the checked-in upstream bytes; the builder checks their digest before extraction.
        var lines = new String(source, StandardCharsets.UTF_8).lines().toList();
        String categoryInterface = category ? "Category<java.lang.Object>, " : "";
        return select(lines, 1, 10) + """

                import ceylon.language.impl.BaseIterator;
                import org.eclipse.ceylon.compiler.java.Util;
                import org.eclipse.ceylon.compiler.java.metadata.Ignore;
                import org.eclipse.ceylon.compiler.java.metadata.Name;
                import org.eclipse.ceylon.compiler.java.metadata.Transient;
                import org.eclipse.ceylon.compiler.java.metadata.TypeInfo;
                import org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType;
                import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;

                public final class String implements %sList<Character>, Iterable<Character, Null>, ReifiedType {
                """.formatted(categoryInterface)
                + select(lines, 67, 69) + select(lines, 80, 81) + "\n"
                // Java cannot represent Empty's covariant Nothing with Void as Character's subtype.
                + select(lines, 89, 94).replace("Iterable<? extends Character, ?>", "Iterable<?, ?>")
                + select(lines, 102, 108).replace("Iterator<? extends Character>", "Iterator<?>").indent(-4)
                + select(lines, 110, 111) + "\n"
                + select(lines, 113, 132) + "\n"
                + select(lines, 259, 261) + select(lines, 263, 273) + "\n"
                + select(lines, 348, 366) + "\n"
                + select(lines, 1028, 1038) + "\n"
                + select(lines, 1151, 1192) + "\n"
                + select(lines, 2199, 2204) + "\n"
                + select(lines, 2804, 2808) + "\n"
                + select(lines, 2886, 2890) + select(lines, 2892, 2927)
                + (listPrefix ? prefixMembers(lines) : "")
                + (category ? categoryMembers(lines, listPrefix) : "")
                + (floatParser ? "\n" + select(lines, 1526, 1555) : "")
                + (integerParser ? "\n" + select(lines, INTEGER_PARSER_FIRST_START, INTEGER_PARSER_FIRST_END) : "")
                + (formatHelpers ? "\n" + select(lines, 1742, 1757) + "\n" + select(lines, 1764, 1776) : "")
                + (category ? "\n" + select(lines, 162, 167).replace("Locale.ROOT", "java.util.Locale.ROOT")
                        + "\n" + select(lines, 294, 298) : "") + "}\n";
    }

    private static String prefixMembers(List<String> source) {
        // The bounded List interface projects shorterThan; startsWith remains the native String JVM slot.
        return "\n" + select(source, 169, 190) + "\n" + select(source, 204, 213)
                + "\n" + select(source, 1195, 1212) + select(source, 1214, 1235)
                + "\n" + select(source, 1304, 1331)
                + "\n    @Ignore\n" + select(source, 3377, 3379);
    }

    private static String categoryMembers(List<String> source, boolean membershipIncluded) {
        var members = new StringBuilder("\n");
        if (!membershipIncluded) members.append(select(source, 1195, 1212));
        members.append(select(source, 3340, 3343)
                .replace("Category$impl<? super java.lang.Object>", "Category$impl<java.lang.Object>")
                .replace("Object.$TypeDescriptor$, this", "this"));
        for (var slot : CategoryRuntimeProduct.DEFAULTS) {
            members.append(select(source, slot.scalarStart(), slot.scalarEnd()));
            members.append(select(source, slot.instanceStart(), slot.instanceEnd()));
        }
        return members.toString();
    }

    private static String select(List<String> lines, int from, int to) {
        return String.join("\n", lines.subList(from - 1, to)) + "\n";
    }

    static void verifyChecked(org.eclipse.ceylon.model.typechecker.model.Class string, boolean listPrefix, boolean floatParser, boolean formatHelpers) {
        var unit = string.getUnit();
        var character = unit.getCharacterType();
        var constructor = string.getDefaultConstructor();
        require(string.isNative() && string.isFinal() && constructor != null && constructor.isShared()
                && constructor.isNative() && parameter(constructor.getParameterList().getParameters(), unit.getIterableType(character)),
                "checked String constructor");
        require(string.getType().getSupertype(unit.getListDeclaration()).isExactly(
                unit.getListDeclaration().appliedType(null, List.of(character)))
                && string.getType().getSupertype(unit.getIterableDeclaration()).isExactly(unit.getIterableType(character)),
                "checked List and Iterable applications");
        var size = (Value) string.getDirectMember("size", null, false);
        var indexed = (Function) string.getDirectMember("getFromFirst", null, false);
        var iterator = (Function) string.getDirectMember("iterator", null, false);
        var rest = (Value) string.getDirectMember("rest", null, false);
        var pad = (Function) string.getDirectMember("pad", null, false);
        require(size.isNative() && size.getType().isExactly(unit.getIntegerType())
                && rest.isNative() && rest.getType().isExactly(string.getType())
                && indexed.isNative() && indexed.getType().isExactly(unit.getOptionalType(character))
                && parameter(indexed.getFirstParameterList().getParameters(), unit.getIntegerType())
                && iterator.isNative() && iterator.getFirstParameterList().getParameters().isEmpty()
                && iterator.getType().isExactly(unit.getIteratorDeclaration().appliedType(null, List.of(character))),
                "checked size, indexed access, iterator and rest");
        var parameters = pad.getFirstParameterList().getParameters();
        require(pad.isNative() && pad.getType().isExactly(string.getType()) && parameters.size() == 2
                && parameter(parameters.subList(0, 1), unit.getIntegerType())
                && parameters.getLast().isDefaulted() && !parameters.getLast().isSequenced()
                && parameters.getLast().getType().isExactly(character), "checked pad default");
        if (formatHelpers) {
            var reversed = (Value) string.getDirectMember("reversed", null, false);
            var repeat = (Function) string.getDirectMember("repeat", null, false);
            require(reversed.isShared() && reversed.isNative() && reversed.isActual()
                    && reversed.getType().isExactly(unit.getStringType())
                    && repeat.isShared() && repeat.isNative() && repeat.isActual()
                    && repeat.getType().isExactly(unit.getStringType())
                    && parameter(repeat.getFirstParameterList().getParameters(), unit.getIntegerType()),
                    "checked String repetition and reversal");
        }
        if (floatParser) {
            var measure = (Function) string.getDirectMember("measure", null, false);
            var bounds = measure.getFirstParameterList().getParameters();
            require(measure.isShared() && measure.isNative() && measure.isActual()
                    && measure.getType().isExactly(unit.getStringType()) && bounds.size() == 2
                    && parameter(bounds.subList(0, 1), unit.getIntegerType())
                    && parameter(bounds.subList(1, 2), unit.getIntegerType()), "checked String measure");
        }
        if (listPrefix) {
            for (var name : List.of("startsWith", "contains", "equals", "shorterThan")) {
                var member = (Function) string.getDirectMember(name, null, false);
                var argument = switch (name) {
                    case "startsWith" -> unit.getListDeclaration().appliedType(null, List.of(unit.getAnythingType()));
                    case "shorterThan" -> unit.getIntegerType();
                    default -> unit.getObjectType();
                };
                require(member.isShared() && member.isActual() && member.isNative()
                        && member.getType().isExactly(unit.getBooleanType())
                        && parameter(member.getFirstParameterList().getParameters(), argument), "checked " + name);
            }
        }
    }

    private static boolean parameter(List<org.eclipse.ceylon.model.typechecker.model.Parameter> parameters,
            org.eclipse.ceylon.model.typechecker.model.Type type) {
        return parameters.size() == 1 && !parameters.getFirst().isDefaulted() && !parameters.getFirst().isSequenced()
                && parameters.getFirst().getType().isExactly(type);
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var string = loader.loadClass(LanguageRuntime.STRING);
        var list = loader.loadClass(LanguageRuntime.LIST);
        var iterable = loader.loadClass(LanguageRuntime.ITERABLE);
        var iterator = loader.loadClass(LanguageRuntime.ITERATOR);
        var character = loader.loadClass(LanguageRuntime.CHARACTER);
        var lookup = MethodHandles.publicLookup();
        require(list.isAssignableFrom(string) && iterable.isAssignableFrom(string)
                && iterable.isAssignableFrom(loader.loadClass(LanguageRuntime.EMPTY)), "native List and Iterable slots");
        lookup.findConstructor(string, MethodType.methodType(void.class, iterable));
        lookup.findStatic(string, "instance", MethodType.methodType(string, String.class));
        lookup.findVirtual(string, "getSize", MethodType.methodType(long.class));
        lookup.findVirtual(string, "getRest", MethodType.methodType(string));
        lookup.findVirtual(string, "getFromFirst", MethodType.methodType(character, long.class));
        lookup.findVirtual(string, "iterator", MethodType.methodType(iterator));
        lookup.findVirtual(string, "pad", MethodType.methodType(String.class, long.class));
        lookup.findVirtual(string, "pad", MethodType.methodType(String.class, long.class, int.class));
        lookup.findStatic(string, "pad$character", MethodType.methodType(int.class, long.class));
        require(Arrays.stream(string.getMethods()).anyMatch(method -> method.isBridge()
                && method.getName().equals("getFromFirst") && method.getReturnType() == Object.class)
                && Arrays.stream(string.getMethods()).anyMatch(method -> method.isBridge()
                    && method.getName().equals("getRest") && method.getReturnType() == list), "native List bridges");
    }

    static void verifyFormatText(ClassLoader loader) throws ReflectiveOperationException {
        var owner = loader.loadClass(LanguageRuntime.STRING);
        var lookup = MethodHandles.publicLookup();
        lookup.findStatic(owner, "getReversed", MethodType.methodType(String.class, String.class));
        lookup.findStatic(owner, "repeat", MethodType.methodType(String.class, String.class, long.class));
    }

    private static void require(boolean condition, String subject) {
        if (!condition) throw new IllegalStateException("Unexpected String runtime binding: " + subject);
    }
}
