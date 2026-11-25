package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodType;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

/** Inventory of the complete pinned JVM Byte implementation and its checked Ceylon declaration. */
final class ByteRuntimeProduct {
    static final String BINDINGS = "boxed-byte-bindings.tsv";
    static final String OMISSIONS = """
            Byte.ceylon native source bodies	The pinned JVM implementation supplies the complete Byte behavior
            Byte collection transport	This product selects Byte's native box, scalar helpers and exact protocol slots
            """;
    private static final String BOX = "Lceylon/language/Byte;";
    private static final String OBJECT = "Ljava/lang/Object;";
    private static final String STRING = "Ljava/lang/String;";
    private static final String DESCRIPTOR = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    private static final Set<String> DECLARATIONS = Set.of("and", "clear", "equals", "even", "flip", "get", "hash",
            "leftLogicalShift", "negated", "neighbour", "not", "offset", "offsetSign", "or", "plus", "predecessor",
            "rightArithmeticShift", "rightLogicalShift", "set", "signed", "string", "successor", "unit", "unsigned", "xor", "zero");
    private static final Set<String> METHODS = methods();

    private ByteRuntimeProduct() {}

    static String bindings(ClassOrInterface checked) {
        var unit = checked.getUnit();
        if (!(checked instanceof org.eclipse.ceylon.model.typechecker.model.Class klass)
                || checked.getExtendedType().getDeclaration() != unit.getObjectDeclaration())
            throw new IllegalStateException("Incompatible checked Byte class");
        var parameters = klass.getParameterList().getParameters();
        if (parameters.size() != 1 || !parameters.getFirst().getName().equals("congruent")
                || !parameters.getFirst().getType().isExactly(unit.getIntegerType()))
            throw new IllegalStateException("Incompatible checked Byte constructor");
        var declared = checked.getMembers().stream().filter(member -> member.isShared())
                .map(member -> (TypedDeclaration) member).toList();
        if (!declared.stream().map(TypedDeclaration::getName).collect(Collectors.toSet()).equals(DECLARATIONS))
            throw new IllegalStateException("Incompatible checked Byte declaration inventory");
        var rows = new StringBuilder("source\tselection\tmember\tdescriptor\n");
        ceylon(rows, "<init>", "(J)V");
        for (var member : declared.stream().sorted(java.util.Comparator.comparing(TypedDeclaration::getName)).toList()) {
            String name = switch (member.getName()) {
                case "hash" -> "hashCode";
                case "string" -> "toString";
                default -> LinkedNumericProtocols.javaName(member);
            };
            var inputs = member instanceof Function function ? function.getFirstParameterList().getParameters().stream()
                    .map(parameter -> descriptor(parameter.getType().getDeclaration().getName())).toList() : List.<String>of();
            var result = name.equals("hashCode") ? "I" : descriptor(member.getType().getDeclaration().getName());
            var slot = "(" + String.join("", inputs) + ")" + result;
            if (!METHODS.contains("instance\t" + name + "\t" + slot))
                throw new IllegalStateException("Incompatible checked Byte slot " + member.getName());
            ceylon(rows, name, slot);
        }
        for (var method : new TreeSet<>(METHODS))
            rows.append("language/runtime/ceylon/language/Byte.java\t").append(method).append("\n");
        return rows.toString();
    }

    private static void ceylon(StringBuilder rows, String member, String descriptor) {
        rows.append("language/src/ceylon/language/Byte.ceylon\tchecked native declaration\t")
                .append(member).append("\t").append(descriptor).append("\n");
    }

    private static String descriptor(String logical) {
        return switch (logical) {
            case "Byte" -> BOX;
            case "Integer" -> "J";
            case "Boolean" -> "Z";
            case "Object" -> OBJECT;
            case "String" -> STRING;
            default -> throw new IllegalStateException("Unsupported Byte signature type " + logical);
        };
    }

    private static Set<String> methods() {
        var slots = new TreeSet<String>();
        for (var name : List.of("getZero", "getEven", "getUnit")) add(slots, name, "", "Z", false);
        for (var name : List.of("getSigned", "getUnsigned")) add(slots, name, "", "J", false);
        add(slots, "hashCode", "", "I", false);
        add(slots, "toString", "", STRING, false);
        add(slots, "equals", OBJECT, "Z", false);
        add(slots, "get", "J", "Z", false);
        for (var name : List.of("getNegated", "getNot", "getPredecessor", "getSuccessor")) add(slots, name, "", BOX, true);
        for (var name : List.of("plus", "minus", "and", "or", "xor")) add(slots, name, BOX, BOX, true);
        for (var name : List.of("leftLogicalShift", "rightLogicalShift", "rightArithmeticShift", "clear", "flip", "neighbour", "set"))
            add(slots, name, "J", BOX, true);
        add(slots, "set", "JZ", BOX, true);
        for (var name : List.of("offset", "offsetSign")) add(slots, name, BOX, "J", true);
        for (var name : List.of("Binary", "Invertible", "Enumerable"))
            slots.add("instance\t$ceylon$language$" + name + "$impl\t()Lceylon/language/" + name + "$impl;");
        slots.add("instance\tset$bit\t(J)Z");
        slots.add("instance\t$getType$\t()" + DESCRIPTOR);
        slots.add("instance\tbyteValue\t()B");
        slots.add("static\tinstance\t(B)" + BOX);
        slots.add("static\tvalueOf\t(" + STRING + ")" + BOX);
        return Set.copyOf(slots);
    }

    private static void add(Set<String> slots, String name, String parameters, String result, boolean bridge) {
        slots.add("instance\t" + name + "\t(" + parameters + ")" + result);
        slots.add("static\t" + name + "\t(B" + parameters.replace(BOX, "B") + ")" + result.replace(BOX, "B"));
        if (bridge) slots.add("bridge\t" + name + "\t(" + parameters.replace(BOX, OBJECT) + ")" + result.replace(BOX, OBJECT));
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var owner = loader.loadClass(LanguageRuntime.BYTE);
        var descriptor = loader.loadClass(LanguageRuntime.TYPE_DESCRIPTOR);
        if (!Modifier.isFinal(owner.getModifiers())
                || !Arrays.stream(owner.getInterfaces()).map(Class::getName).toList().equals(List.of(
                    LanguageRuntime.BINARY, LanguageRuntime.INVERTIBLE, LanguageRuntime.ENUMERABLE,
                    "org.eclipse.ceylon.compiler.java.runtime.model.ReifiedType", "java.io.Serializable"))
                || owner.getConstructors().length != 2 || owner.getField("$TypeDescriptor$").getType() != descriptor)
            throw new IllegalStateException("Incompatible Byte class inventory");
        owner.getConstructor(byte.class);
        owner.getConstructor(long.class);
        var methods = new TreeSet<String>();
        for (var method : owner.getDeclaredMethods()) {
            String kind = method.isBridge() ? "bridge" : Modifier.isStatic(method.getModifiers()) ? "static" : "instance";
            methods.add(kind + "\t" + method.getName() + "\t"
                    + MethodType.methodType(method.getReturnType(), method.getParameterTypes()).descriptorString());
        }
        if (!methods.equals(METHODS))
            throw new IllegalStateException("Incompatible Byte method inventory: " + methods);
        var defaulted = owner.getMethod("set", long.class, boolean.class).getParameterAnnotations()[1];
        if (Arrays.stream(defaulted).noneMatch(annotation -> annotation.annotationType().getName()
                .equals("org.eclipse.ceylon.compiler.java.metadata.Defaulted")))
            throw new IllegalStateException("Byte set default metadata is missing");
        var aliases = loader.loadClass("ceylon.language.AliasesAnnotation$annotation$");
        var values = aliases.getMethod("aliases");
        for (var shift : List.of("left", "right")) {
            var annotations = owner.getMethod(shift + "LogicalShift", long.class).getAnnotations();
            var alias = Arrays.stream(annotations).filter(annotation -> annotation.annotationType() == aliases)
                    .findFirst().orElseThrow();
            if (!Arrays.equals((String[]) values.invoke(alias), new String[] {shift + "Shift"}))
                throw new IllegalStateException("Incompatible Byte shift aliases");
        }
    }
}
