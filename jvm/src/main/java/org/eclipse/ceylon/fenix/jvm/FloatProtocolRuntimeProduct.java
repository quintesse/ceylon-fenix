package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodType;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

/** Native JVM Float dispatch tied to the checked protocol refinements. */
final class FloatProtocolRuntimeProduct {
    static final String BINDINGS = "boxed-float-protocol-bindings.tsv";
    static final String UPSTREAM = "language/runtime/ceylon/language/Float.java";
    static final String UPSTREAM_DIGEST = "794a3575e4a277b7540829122a27a04b97b1fb246e602b9c12737cce397a755e";
    static final String SOURCE = "Float.protocols";
    static final String SOURCE_DIGEST = "c62cb33108ba93fcbc12b6a8690be2d129466258db4a91bb9db737fceb82b7fa";
    static final String OMISSIONS = """
            Remaining Float collection transport	Exact Singleton transport is selected
            Float native Array aggregates, extrema, parsing and formatting	Require collection or text owners beyond this projection
            Other Float native overloads and metadata	The projection selects the instance implementations and companion accessors of the linked protocols
            """;
    private static final String BOX = "Lceylon/language/Float;";
    private static final List<String> NAMES = List.of("plus", "minus", "negated", "times", "divided", "magnitude",
            "sign", "positive", "negative", "fractionalPart", "wholePart", "timesInteger", "plusInteger",
            "powerOfInteger", "compare", "largerThan", "smallerThan", "notLargerThan", "notSmallerThan", "power");
    private static final List<String> COMPANIONS = List.of("Number", "Invertible", "Comparable");
    record Slot(String owner, String name, String typed, String erased) {}

    private FloatProtocolRuntimeProduct() {}

    static List<Slot> slots(ClassOrInterface model) {
        var unit = model.getUnit();
        var parents = model.getSatisfiedTypes();
        require(parents.size() == 2 && parents.get(0).getDeclaration() == unit.getLanguageModuleDeclaration("Number")
                && parents.get(1).getDeclaration() == unit.getLanguageModuleDeclaration("Exponentiable")
                && parents.get(0).getTypeArgumentList().size() == 1
                && parents.get(1).getTypeArgumentList().size() == 2
                && parents.stream().allMatch(type -> type.getVarianceOverrides().isEmpty()
                        && type.getTypeArgumentList().stream().allMatch(argument -> argument.isExactly(model.getType()))),
                "checked parents");
        return NAMES.stream().map(name -> {
            var member = (TypedDeclaration) model.getDirectMember(name, null, false);
            require(member.isActual() && member.isNative() && member.isShared(), name);
            var root = member;
            while (root.getRefinedDeclaration() != root) root = (TypedDeclaration) root.getRefinedDeclaration();
            require(root != member && root.getContainer() instanceof ClassOrInterface owner
                    && model.getType().getSupertype(owner) != null, name);
            return new Slot(((ClassOrInterface) root.getContainer()).getQualifiedNameString().replace("::", "."),
                    LinkedNumericProtocols.javaName(member), descriptor(member), descriptor(root));
        }).toList();
    }

    private static String descriptor(TypedDeclaration declaration) {
        var inputs = declaration instanceof Function function
                ? function.getFirstParameterList().getParameters().stream()
                        .map(parameter -> descriptor(parameter.getType())).collect(Collectors.joining()) : "";
        return "(" + inputs + ")" + descriptor(declaration.getType());
    }

    private static String descriptor(Type type) {
        if (type.getDeclaration() instanceof TypeParameter) return "Ljava/lang/Object;";
        var unit = type.getDeclaration().getUnit();
        if (type.isExactly(unit.getFloatType())) return BOX;
        if (type.isExactly(unit.getIntegerType())) return "J";
        if (type.isExactly(unit.getBooleanType())) return "Z";
        require(type.getDeclaration() == unit.getLanguageModuleDeclaration("Comparison"), "carrier " + type.asString());
        return "Lceylon/language/Comparison;";
    }

    static String bindings(List<Slot> slots, boolean direct) {
        var rows = new StringBuilder("source\tselection\towner\tmember\tdescriptor\n");
        for (var slot : slots) {
            row(rows, "protocol refinement", slot.owner(), slot.name(), slot.erased());
            row(rows, !direct && slot.name().equals("compare") ? "adapted native body" : "original native body",
                    LanguageRuntime.FLOAT, slot.name(), slot.typed());
            if (!slot.erased().equals(slot.typed()))
                row(rows, "javac bridge", LanguageRuntime.FLOAT, slot.name(), slot.erased());
        }
        for (var companion : COMPANIONS)
            row(rows, "original native accessor", LanguageRuntime.FLOAT, accessor(companion), companionDescriptor(companion));
        return rows.toString();
    }

    private static void row(StringBuilder target, String selection, String owner, String name, String descriptor) {
        var source = selection.equals("protocol refinement") ? "language/src/ceylon/language/Float.ceylon" : UPSTREAM;
        target.append(source).append('\t').append(selection).append('\t').append(owner)
                .append('\t').append(name).append('\t').append(descriptor).append('\n');
    }

    private static String accessor(String companion) { return "$ceylon$language$" + companion + "$impl"; }

    private static String companionDescriptor(String companion) { return "()Lceylon/language/" + companion + "$impl;"; }

    static void verify(ClassLoader loader, List<Slot> slots, boolean completeFloat) throws ReflectiveOperationException {
        var floating = loader.loadClass(LanguageRuntime.FLOAT);
        var applications = Arrays.stream(floating.getGenericInterfaces()).filter(ParameterizedType.class::isInstance)
                .map(ParameterizedType.class::cast).toList();
        for (int i = 0; i < applications.size(); i++) {
            require(applications.get(i).getActualTypeArguments().length == (i == 1 ? 2 : 1)
                    && Arrays.stream(applications.get(i).getActualTypeArguments()).allMatch(argument -> argument == floating),
                    "generic argument");
        }
        require(applications.stream().map(type -> type.getRawType().getTypeName()).toList()
                .equals(completeFloat ? List.of("ceylon.language.Number", "ceylon.language.Exponentiable", "java.lang.Comparable")
                        : List.of("ceylon.language.Number", "ceylon.language.Exponentiable")), "runtime interfaces");
        var methods = Arrays.stream(floating.getDeclaredMethods()).filter(method -> !Modifier.isStatic(method.getModifiers()));
        var byDescriptor = methods.collect(Collectors.toUnmodifiableMap(method -> method.getName()
                + MethodType.methodType(method.getReturnType(), method.getParameterTypes()).descriptorString(), method -> method));
        for (var slot : slots) {
            var typed = byDescriptor.get(slot.name() + slot.typed());
            require(typed != null && !typed.isBridge() && Modifier.isPublic(typed.getModifiers()), slot.name());
            if (!slot.typed().equals(slot.erased())) {
                var bridge = byDescriptor.get(slot.name() + slot.erased());
                require(bridge != null && bridge.isBridge() && bridge.isSynthetic(), slot.name() + " bridge");
            }
        }
        require(byDescriptor.values().stream().filter(java.lang.reflect.Method::isBridge).count() == (completeFloat ? 18 : 17), "bridge inventory");
        for (var companion : COMPANIONS)
            require(byDescriptor.containsKey(accessor(companion) + companionDescriptor(companion)), companion + " accessor");
    }

    private static void require(boolean condition, String site) {
        if (!condition) throw new IllegalStateException("Incompatible Float protocol binding: " + site);
    }
}
