package org.eclipse.ceylon.fenix.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedNativeNumbers;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Unit;
import org.eclipse.ceylon.model.typechecker.model.Parameter;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;

final class FloatDirectRuntimeProduct {
    static final String BINDINGS = "float-direct-bindings.tsv";
    static final String SOURCE = "Float.direct";
    static final String SOURCE_DIGEST = "3c96f6f441e8a1fb364df43794f157e3b50cf15a0f1c29aa4e68fecbb96348e4";
    static final String EXCEPTION_SOURCE = "Exception.float-direct";
    static final String EXCEPTION_SOURCE_DIGEST = "a91bc3a42648c5734e29dd7436e4b8d20d2ce5873299d28433f780676ca20cce";
    static final String EXCEPTION_UPSTREAM = "language/runtime/ceylon/language/Exception.java";
    static final String EXCEPTION_UPSTREAM_DIGEST = "199bb45a07493f066c1413b910f1a231cac8b0cef03d609fe12fb991f22b50e6";
    private static final String DECLARATION = "language/src/ceylon/language/Float.ceylon";
    private static final String BOX = "Lceylon/language/Float;";
    private static final String COMPARISON = "Lceylon/language/Comparison;";
    private static final List<String> NAMES = List.of("undefined", "infinite", "finite", "sign", "positive", "negative",
            "strictlyPositive", "strictlyNegative", "equals", "hash", "compare", "negated", "plus", "minus", "times",
            "divided", "power", "wholePart", "fractionalPart", "magnitude", "integer", "timesInteger", "plusInteger",
            "powerOfInteger", "string", "largerThan", "smallerThan", "notSmallerThan", "notLargerThan");

    private static final Set<String> STATIC_NAMES = Set.of("smallest", "largest", "parse", "format",
            "min", "max", "sum", "product");

    record Slot(String name, String descriptor, boolean isStatic) {}

    private FloatDirectRuntimeProduct() {}

    static boolean constructor(Tree.InvocationExpression call) {
        return call.getPrimary() instanceof Tree.BaseTypeExpression type
                && type.getDeclaration() == type.getUnit().getFloatDeclaration();
    }

    static boolean staticDeclaration(Declaration declaration, Unit unit) {
        var floating = unit.getFloatDeclaration();
        return declaration instanceof Function method && method.isStatic() && STATIC_NAMES.contains(method.getName())
                && method.getContainer() == floating
                && floating.getDirectMember(method.getName(), null, false) == method;
    }

    static Function staticTarget(Tree.InvocationExpression call, boolean imported) {
        return call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression member ? staticTarget(member, imported) : null;
    }

    static Function staticTarget(Tree.StaticMemberOrTypeExpression member, boolean imported) {
        if (!staticDeclaration(member.getDeclaration(), member.getUnit())) return null;
        if (member instanceof Tree.BaseMemberExpression && imported
                || member instanceof Tree.QualifiedMemberExpression selected
                    && selected.getMemberOperator() instanceof Tree.MemberOp
                    && selected.getPrimary() instanceof Tree.BaseTypeExpression owner
                    && owner.getDeclaration() == member.getUnit().getFloatDeclaration()) {
            return (Function) member.getDeclaration();
        }
        return null;
    }

    static List<Parameter> constructorParameters(Unit unit) {
        return ((Class) unit.getFloatDeclaration()).getDefaultConstructor().getParameterList().getParameters();
    }

    static TypedDeclaration target(Tree.QualifiedMemberExpression member) {
        if (member.getStaticMethodReference()) return null;
        return instanceTarget(member, member.getPrimary().getTypeModel());
    }

    static TypedDeclaration instanceTarget(Tree.QualifiedMemberExpression member, Type receiver) {
        if (!(member.getMemberOperator() instanceof Tree.MemberOp)
                || !(member.getDeclaration() instanceof TypedDeclaration declaration)
                || !NAMES.contains(declaration.getName())) return null;
        var floating = member.getUnit().getFloatDeclaration();
        return receiver != null && receiver.isExactly(floating.getType())
                && declaration.getContainer() == floating
                && declaration == floating.getDirectMember(declaration.getName(), null, false) ? declaration : null;
    }

    static List<Slot> slots(VerifiedNativeNumbers verified) {
        var floating = (Class) verified.floating();
        var initializer = floating.getDefaultConstructor();
        require(initializer != null && initializer.isShared(), "<init>");
        var parameters = initializer.getParameterList().getParameters();
        require(parameters.size() == 1 && parameters.getFirst().getName().equals("float")
                && required(parameters.getFirst()) && parameters.getFirst().getType().isExactly(floating.getType()), "<init>");
        var slots = new ArrayList<Slot>();
        slots.add(new Slot("<init>", "(D)V", false));
        for (var name : NAMES) {
            var member = (TypedDeclaration) floating.getDirectMember(name, null, false);
            require(member != null && member.getContainer() == floating && member.isShared() && !member.isStatic(), name);
            String input = "";
            if (member instanceof Function function) {
                require(function.getTypeParameters().isEmpty() && function.getParameterLists().size() == 1, name);
                var formals = function.getFirstParameterList().getParameters();
                require(formals.size() == 1 && required(formals.getFirst()), name);
                input = descriptor(formals.getFirst().getType());
            }
            var output = name.equals("hash") ? "I" : descriptor(member.getType());
            require(!name.equals("hash") || member.getType().isExactly(floating.getUnit().getIntegerType()), name);
            slots.add(new Slot(javaName(member), "(" + input + ")" + output, false));
        }
        slots.add(new Slot("compare", "(DD)" + COMPARISON, true));
        return List.copyOf(slots);
    }

    static String javaName(TypedDeclaration member) {
        return switch (member.getName()) {
            case "hash" -> "hashCode";
            case "string" -> "toString";
            default -> LinkedNumericProtocols.javaName(member);
        };
    }

    static String bindings(List<Slot> slots) {
        var rows = new StringBuilder("source\towner\tmember\tdescriptor\tdispatch\n");
        for (var slot : slots)
            row(rows, DECLARATION, LanguageRuntime.FLOAT, slot.name(), slot.descriptor(),
                    slot.isStatic() ? "native scalar" : "native instance");
        row(rows, EXCEPTION_UPSTREAM, LanguageRuntime.EXCEPTION, "<init>", "(Lceylon/language/String;)V", "boxed message");
        row(rows, EXCEPTION_UPSTREAM, LanguageRuntime.EXCEPTION, "<init>", "(Lceylon/language/String;Ljava/lang/Throwable;)V", "boxed message and cause");
        row(rows, EXCEPTION_UPSTREAM, LanguageRuntime.EXCEPTION, "getMessage", "()Ljava/lang/String;", "boxed message");
        return rows.toString();
    }

    static void verify(ClassLoader loader, List<Slot> slots) throws ReflectiveOperationException {
        var lookup = MethodHandles.publicLookup();
        var owner = loader.loadClass(LanguageRuntime.FLOAT);
        for (var slot : slots) {
            var signature = MethodType.fromMethodDescriptorString(slot.descriptor(), loader);
            var handle = slot.name().equals("<init>") ? lookup.findConstructor(owner, signature)
                    : slot.isStatic() ? lookup.findStatic(owner, slot.name(), signature)
                    : lookup.findVirtual(owner, slot.name(), signature);
            require(lookup.revealDirect(handle).getDeclaringClass() == owner, slot.name());
        }
        var exception = loader.loadClass(LanguageRuntime.EXCEPTION);
        var string = loader.loadClass(LanguageRuntime.STRING);
        lookup.findConstructor(exception, MethodType.methodType(void.class, string));
        lookup.findConstructor(exception, MethodType.methodType(void.class, string, Throwable.class));
        require(loader.loadClass(LanguageRuntime.OVERFLOW_EXCEPTION).getSuperclass() == exception, "OverflowException");
    }

    private static void row(StringBuilder rows, String source, String owner, String name, String descriptor, String dispatch) {
        rows.append(source).append('\t').append(owner).append('\t').append(name).append('\t').append(descriptor)
                .append('\t').append(dispatch).append('\n');
    }

    private static boolean required(Parameter parameter) {
        return !parameter.isDefaulted() && !parameter.isSequenced();
    }

    private static String descriptor(Type type) {
        var unit = type.getDeclaration().getUnit();
        if (type.isExactly(unit.getFloatType())) return BOX;
        if (type.isExactly(unit.getIntegerType())) return "J";
        if (type.isExactly(unit.getBooleanType())) return "Z";
        if (type.isExactly(unit.getStringType())) return "Ljava/lang/String;";
        if (type.isExactly(unit.getComparisonType())) return COMPARISON;
        if (type.isExactly(unit.getObjectType())) return "Ljava/lang/Object;";
        throw new IllegalStateException("Unsupported checked Float member carrier: " + type.asString());
    }

    private static void require(boolean condition, String member) {
        if (!condition) throw new IllegalStateException("Unexpected pinned direct Float binding: " + member);
    }
}
