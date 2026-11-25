package org.eclipse.ceylon.fenix.jvm;

import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNumericUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

/** Java interface projection of the checked Binary declaration and defaults. */
final class BinaryRuntimeProduct {
    static final VerifiedNumericUnit.Resource SOURCE = VerifiedNumericUnit.RESOURCES.stream()
            .filter(resource -> resource.name().equals("Binary")).findFirst().orElseThrow();
    static final String BINDINGS = "binary-protocol-bindings.tsv";
    static final String OMISSIONS = """
            Binary annotations and documentation	Checked metadata is omitted from the Java projection
            Binary boxed Integer linkage	This product covers the checked Binary slots on source-library witnesses
            """;
    private static final String ACCESSOR = "$ceylon$language$Binary$impl";

    private BinaryRuntimeProduct() {}

    static String emit(VerifiedNumericUnit checked, Map<String, String> generated) {
        var model = checked.declaration();
        var self = model.getTypeParameters().getFirst().getName();
        var parameter = "<" + self + " extends java.lang.Object & Binary<" + self + ">>";
        var api = new StringBuilder("""
                package ceylon.language;
                public interface Binary%s {
                    default Binary$impl<%s> %s() { return new Binary$impl<>(this); }
                """.formatted(parameter, self, ACCESSOR));
        var companion = new StringBuilder("""
                package ceylon.language;
                public final class Binary$impl%s {
                    private final Binary<%s> owner;
                    public Binary$impl(Binary<%s> owner) { this.owner = owner; }
                """.formatted(parameter, self, self));
        var bindings = new StringBuilder("source\tselection\towner\tmember\tdescriptor\n");
        for (var owner : checked.metadataOwners().subList(1, checked.metadataOwners().size())) {
            var member = (TypedDeclaration) owner.getDeclarationModel();
            var name = LinkedNumericProtocols.javaName(member);
            var parameters = member instanceof Function function ? function.getFirstParameterList().getParameters() : List.<org.eclipse.ceylon.model.typechecker.model.Parameter>of();
            var inputs = parameters.stream().map(input -> carrier(input.getType()) + " " + input.getName()).toList();
            var signature = carrier(member.getType()) + " " + name + "(" + String.join(", ", inputs) + ")";
            var slot = "(" + String.join("", parameters.stream().map(input -> descriptor(input.getType())).toList())
                    + ")" + descriptor(member.getType());
            row(bindings, member.isFormal() ? "formal" : "checked default", "", name, slot);
            if (member.isFormal()) api.append("    ").append(signature).append(";\n");
            var index = parameters.isEmpty() ? "" : parameters.getFirst().getName();
            if (name.equals("set")) {
                var method = (Tree.MethodDeclaration) owner;
                var bit = (Tree.AttributeDeclaration) ((Tree.ValueParameterDeclaration)
                        method.getParameterLists().getFirst().getParameters().getLast()).getTypedDeclaration();
                var value = (Tree.BaseMemberExpression) bit.getSpecifierOrInitializerExpression().getExpression().getTerm();
                var provider = name + "$" + bit.getDeclarationModel().getName();
                api.append("""
                            default boolean %s(long %s) { return %s().%s(%s); }
                            default %s %s(long %s) { return %s(%s, %s(%s)); }
                        """.formatted(provider, index, ACCESSOR, provider, index,
                        self, name, index, name, index, provider, index));
                companion.append("    public boolean ").append(provider).append("(long ").append(index)
                        .append(") { return ").append(value.getDeclaration().getName()).append("; }\n");
                row(bindings, "default argument", "", provider, "(J)Z");
                row(bindings, "checked default argument", "$impl", provider, "(J)Z");
                row(bindings, "omitted argument dispatch", "", name, "(J)Ljava/lang/Object;");
            } else if (name.equals("clear")) {
                var call = (Tree.InvocationExpression) ((Tree.MethodDeclaration) owner)
                        .getSpecifierExpression().getExpression().getTerm();
                var target = (Tree.BaseMemberExpression) call.getPrimary();
                var arguments = call.getPositionalArgumentList().getPositionalArguments().stream()
                        .map(argument -> ((Tree.BaseMemberExpression) ((Tree.ListedArgument) argument)
                                .getExpression().getTerm()).getDeclaration().getName()).toList();
                api.append("    default ").append(signature).append(" { return ").append(ACCESSOR)
                        .append("().").append(name).append("(").append(index).append("); }\n");
                companion.append("    public ").append(signature).append(" { return owner.")
                        .append(target.getDeclaration().getName()).append("(").append(String.join(", ", arguments)).append("); }\n");
                row(bindings, "checked default body", "$impl", name, slot);
            }
        }
        generated.put("ceylon/language/Binary.java", api.append("}\n").toString());
        generated.put("ceylon/language/Binary$impl.java", companion.append("}\n").toString());
        return bindings.toString();
    }

    private static void row(StringBuilder bindings, String selection, String suffix, String member, String descriptor) {
        bindings.append("language/src/ceylon/language/Binary.ceylon\t").append(selection)
                .append("\tceylon.language.Binary").append(suffix).append("\t").append(member).append("\t").append(descriptor).append("\n");
    }

    private static String carrier(Type type) {
        return switch (descriptor(type)) {
            case "J" -> "long";
            case "Z" -> "boolean";
            default -> type.getDeclaration().getName();
        };
    }

    private static String descriptor(Type type) {
        var declaration = type.getDeclaration();
        var unit = declaration.getUnit();
        if (declaration == unit.getIntegerDeclaration()) return "J";
        if (declaration == unit.getBooleanDeclaration()) return "Z";
        return "Ljava/lang/Object;";
    }

    static void verify(ClassLoader loader) throws ReflectiveOperationException {
        var api = loader.loadClass(LanguageRuntime.BINARY);
        var companion = loader.loadClass(LanguageRuntime.BINARY + "$impl");
        if (!api.isInterface()) throw new IllegalStateException("Binary runtime owner must be an interface");
        verifySlot(api, "getNot", Object.class, false);
        for (var name : List.of("leftLogicalShift", "rightLogicalShift", "rightArithmeticShift", "flip"))
            verifySlot(api, name, Object.class, false, long.class);
        for (var name : List.of("and", "or", "xor"))
            verifySlot(api, name, Object.class, false, Object.class);
        verifySlot(api, "get", boolean.class, false, long.class);
        verifySlot(api, "set", Object.class, false, long.class, boolean.class);
        verifySlot(api, "set", Object.class, true, long.class);
        verifySlot(api, "set$bit", boolean.class, true, long.class);
        verifySlot(api, "clear", Object.class, true, long.class);
        verifySlot(api, ACCESSOR, companion, true);
        companion.getConstructor(api);
        if (companion.getMethod("clear", long.class).getReturnType() != Object.class
                || companion.getMethod("set$bit", long.class).getReturnType() != boolean.class)
            throw new IllegalStateException("Incompatible Binary companion descriptors");
    }

    private static void verifySlot(Class<?> owner, String name, Class<?> result, boolean defaulted, Class<?>... parameters)
            throws ReflectiveOperationException {
        var method = owner.getDeclaredMethod(name, parameters);
        if (method.getReturnType() != result || method.isDefault() != defaulted
                || Modifier.isAbstract(method.getModifiers()) == defaulted)
            throw new IllegalStateException("Incompatible Binary slot " + name);
    }
}
