package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;
import static org.eclipse.ceylon.fenix.jvm.SourceLibrarySymbols.*;

/** JVM signatures associated with checked source declarations. */
final class CheckedLibraryExports {
    private CheckedLibraryExports() {}

    static String providerName(Function method, org.eclipse.ceylon.model.typechecker.model.Parameter parameter) {
        return method.getName() + "$" + parameter.getName();
    }

    static Type formalType(org.eclipse.ceylon.model.typechecker.model.Parameter formal) {
        return formal.getModel() instanceof Function && formal.getDeclaration() instanceof Function method
                ? method.getTypedReference().getTypedParameter(formal).getFullType()
                : formal.getType();
    }

    static TypeUse type(Type checked) {
        var type = checked.resolveAliases();
        var unit = type.getDeclaration().getUnit();
        if (type.isNothing() || type.isExactly(unit.getNullType()))
            return new TypeUse("java.lang.Void", "java.lang.Void", type.asString(), Set.of("java.lang.Void"));
        if (type.isUnion()) {
            var physical = optionalHostScalar(type);
            return physical != null ? physical : new TypeUse("java.lang.Object", "java.lang.Object", type.asString(), Set.of("java.lang.Object"));
        }
        if (type.isExactly(unit.getStringType()))
            return new TypeUse("java.lang.String", "java.lang.String", "String", Set.of("java.lang.String"));
        if (type.isExactly(unit.getObjectType()) || type.isExactly(unit.getAnythingType()))
            return new TypeUse("java.lang.Object", "java.lang.Object", type.asString(), Set.of("java.lang.Object"));
        if (type.isExactly(unit.getIdentifiableType()))
            return new TypeUse("java.lang.Object", "java.lang.Object", "Identifiable", Set.of("java.lang.Object"));
        if (type.isExactly(unit.getFloatType()))
            return scalarGetter(ScalarIr.Kind.FLOAT);
        if (type.isExactly(unit.getIntegerType()))
            return scalarGetter(ScalarIr.Kind.INTEGER);
        if (type.isExactly(unit.getBooleanType()))
            return new TypeUse("boolean", "boolean", "Boolean", Set.of());
        if (type.getDeclaration() instanceof TypeParameter parameter) {
            var erased = parameter.getContainer() instanceof Function && !parameter.getSatisfiedTypes().isEmpty()
                    ? binaryName(parameter.getSatisfiedTypes().getFirst()) : "java.lang.Object";
            return new TypeUse(parameter.getName(), erased, parameter.getName(), Set.of());
        }
        if (type.getDeclaration() == unit.getCallableDeclaration()) {
            var result = unit.getCallableReturnType(type);
            var physical = result.isExactly(unit.getBooleanType()) ? LanguageRuntime.BOOLEAN : type(result).javaName();
            return new TypeUse(LanguageRuntime.CALLABLE + "<" + physical + ">", LanguageRuntime.CALLABLE,
                    type.asString(), Set.of(LanguageRuntime.CALLABLE));
        }
        var binary = binaryName(type);
        var arguments = type.getTypeArgumentList().stream().map(CheckedLibraryExports::argumentType).toList();
        var references = new java.util.LinkedHashSet<String>();
        references.add(binary);
        arguments.forEach(argument -> references.addAll(argument.references()));
        return new TypeUse(applied(binary, arguments.stream().map(TypeUse::javaName).toList()), binary,
                type.asString(), references);
    }

    static TypeUse optionalHostScalar(Type checked) {
        var unit = checked.getDeclaration().getUnit();
        for (var scalar : List.of(unit.getIntegerType(), unit.getFloatType())) {
            if (!checked.isExactly(unit.getOptionalType(scalar))) continue;
            var physical = argumentType(scalar);
            return new TypeUse(physical.javaName(), physical.erasure(), checked.asString(), physical.references());
        }
        return null;
    }

    private static TypeUse argumentType(Type checked) {
        var arg = type(checked);
        if (!arg.references().isEmpty() || arg.javaName().equals("void") || !arg.javaName().equals(arg.erasure())) return arg;
        var boxed = switch (arg.javaName()) {
            case "long" -> "java.lang.Long";
            case "boolean" -> "java.lang.Boolean";
            case "double" -> "java.lang.Double";
            default -> arg.javaName();
        };
        return new TypeUse(boxed, boxed, arg.logical(), Set.of(boxed));
    }

    static String memberName(TypedDeclaration declaration) {
        return declaration instanceof Value ? getter(declaration.getName()) : declaration.getName();
    }

    static List<ScalarIr.Kind> argumentCarriers(TypedDeclaration declaration) {
        return declaration instanceof Function method
                ? method.getFirstParameterList().getParameters().stream().map(parameter -> carrier(formalType(parameter))).toList()
                : List.of();
    }

    static ScalarIr.Kind carrier(Type checked) {
        var erasure = type(checked).erasure();
        return switch (erasure) {
            case "long" -> ScalarIr.Kind.INTEGER;
            case "double" -> ScalarIr.Kind.FLOAT;
            case "boolean" -> ScalarIr.Kind.BOOLEAN;
            case "java.lang.String" -> ScalarIr.Kind.STRING;
            case "java.lang.Object" -> ScalarIr.Kind.ERASED;
            default -> new ScalarIr.Reference(erasure);
        };
    }

    static String descriptor(List<ScalarIr.Kind> arguments, ScalarIr.Kind result) {
        return "(" + String.join("", arguments.stream().map(CheckedLibraryExports::descriptor).toList()) + ")"
                + descriptor(result);
    }

    private static String descriptor(ScalarIr.Kind type) {
        if (type == ScalarIr.Kind.VOID) return "V";
        if (type == ScalarIr.Kind.BOOLEAN) return "Z";
        if (type == ScalarIr.Kind.INTEGER) return "J";
        if (type == ScalarIr.Kind.FLOAT) return "D";
        if (type == ScalarIr.Kind.STRING) return "Ljava/lang/String;";
        if (type == ScalarIr.Kind.ERASED) return "Ljava/lang/Object;";
        return "L" + ((ScalarIr.Reference) type).binding().replace('.', '/') + ";";
    }

    private static String binaryName(Type type) {
        return type.getDeclaration().getQualifiedNameString().replace("::", ".");
    }
}
