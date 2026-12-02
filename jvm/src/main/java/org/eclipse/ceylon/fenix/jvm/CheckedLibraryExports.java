package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.CheckedUnit;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ClassOrInterface;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;
import static org.eclipse.ceylon.fenix.jvm.SourceLibrarySymbols.*;

/** Projects selected checked implementations into the shared public library writer. */
final class CheckedLibraryExports {
    private final Map<Declaration, DeclarationShape> declarations = new IdentityHashMap<>();
    private final Map<Declaration, String> bindings;

    private CheckedLibraryExports(Map<Declaration, String> bindings) {
        this.bindings = bindings;
    }

    static Linkage link(ScalarIr.Application application, List<CheckedUnit> units,
            Map<Declaration, ScalarIr.Reference> references, Map<Declaration, String> bindings) {
        var exports = new CheckedLibraryExports(bindings);
        var objects = new LinkedHashMap<ScalarIr.Reference, DeclarationShape>();
        var declarations = new LinkedHashMap<ScalarIr.Reference, ClassOrInterface>();
        var methods = new LinkedHashMap<String, Function>();
        for (var unit : units) for (var syntax : unit.compilationUnit().getDeclarations()) {
            var declaration = syntax.getDeclarationModel();
            var model = syntax instanceof Tree.ObjectDefinition item ? item.getAnonymousClass() : declaration;
            var kind = syntax instanceof Tree.ObjectDefinition ? Shape.OBJECT
                    : model instanceof org.eclipse.ceylon.model.typechecker.model.Interface ? Shape.INTERFACE : Shape.CLASS;
            var shape = exports.shape(unit, declaration, kind);
            exports.declarations.put(model, shape);
            if (model instanceof ClassOrInterface owner) {
                var physical = Objects.requireNonNull(references.get(owner));
                objects.put(physical, shape);
                declarations.put(physical, owner);
            } else if (model instanceof Function method) {
                methods.put(Objects.requireNonNull(bindings.get(method)), method);
            }
        }

        var implementations = new LinkedHashMap<String, Member>();
        var slots = new LinkedHashMap<String, String>();
        for (var object : application.objects()) {
            var owner = Objects.requireNonNull(declarations.get(object.type()));
            for (var state : object.state()) if (state.getter() != null)
                exports.member(owner, state.getter(), implementations, slots);
            for (var method : object.members())
                exports.member(owner, method, implementations, slots);
        }

        var functions = new LinkedHashMap<String, PublishedFunction>();
        for (var function : application.functions()) {
            var declaration = Objects.requireNonNull(methods.get(function.binding()));
            var owner = exports.declarations.get(declaration);
            var signature = exports.signature(owner, declaration, false);
            var typeParameters = declaration.getTypeParameters().stream().map(exports::methodParameter).toList();
            functions.put(function.binding(), new PublishedFunction(owner, signature, typeParameters));
        }
        return new Linkage(Map.copyOf(objects), Map.of(), Map.copyOf(implementations), Map.copyOf(slots), Map.copyOf(functions));
    }

    private DeclarationShape shape(CheckedUnit unit, Declaration declaration, Shape kind) {
        var variables = new ArrayList<TypeVariable>();
        var constructor = new ArrayList<ConstructorParameter>();
        List<TypeUse> interfaces = List.of();
        var name = ownerName(declaration.getName(), declaration instanceof ClassOrInterface);
        if (declaration instanceof ClassOrInterface owner) {
            for (var parameter : owner.getTypeParameters()) {
                var variance = parameter.isContravariant() ? "in" : parameter.isCovariant() ? "out" : "invariant";
                variables.add(new TypeVariable(unit.packageName() + "." + name, variables.size(), parameter.getName(), variance));
            }
            interfaces = owner.getSatisfiedTypes().stream().map(CheckedLibraryExports::type).toList();
            if (owner instanceof org.eclipse.ceylon.model.typechecker.model.Class concrete
                    && concrete.getParameterList() != null) {
                for (var parameter : concrete.getParameterList().getParameters())
                    constructor.add(new ConstructorParameter(parameter.getName(), type(parameter.getType())));
            }
        }
        return new DeclarationShape(unit.packageName(), name, kind, declaration.isShared(), unit.sourceName(),
                List.copyOf(variables), interfaces, List.copyOf(constructor), null);
    }

    private void member(ClassOrInterface owner, ScalarIr.Function method, Map<String, Member> implementations,
            Map<String, String> slots) {
        var declared = owner.getMembers().stream().filter(member -> method.implementation().equals(bindings.get(member)))
                .filter(TypedDeclaration.class::isInstance).map(TypedDeclaration.class::cast).findFirst().orElseThrow(
                        () -> new IllegalStateException("Public member has no checked declaration on " + owner + ": " + method.implementation()));
        var shape = declarations.get(owner);
        var signature = signature(shape, declared, shape.shape() == Shape.INTERFACE
                && method.bodyKind() != ScalarIr.BodyKind.ABSTRACT);
        implementations.put(method.implementation(), signature);
        var previous = slots.putIfAbsent(method.binding(), signature.javaName());
        if (previous != null && !previous.equals(signature.javaName()))
            throw new IllegalStateException("Conflicting checked public slot: " + method.binding());
    }

    private Member signature(DeclarationShape owner, TypedDeclaration declaration, boolean eraseParameters) {
        var root = declaration.getRefinedDeclaration();
        var parameters = declaration instanceof Function method
                ? method.getFirstParameterList().getParameters().stream().map(formal -> type(formal.getType())).toList()
                : List.<TypeUse>of();
        var publicParameters = eraseParameters ? parameters.stream().map(CheckedLibraryExports::erased).toList() : parameters;
        var result = declaration instanceof Function method && method.isDeclaredVoid()
                ? new TypeUse("void", "void", "void", Set.of()) : type(declaration.getType());
        var name = memberName(declaration);
        return new Member(owner.binaryName(), name, declaration.isShared(), declaration.getName(), result, publicParameters,
                root.getContainer() instanceof ClassOrInterface type ? type.getQualifiedNameString() : owner.binaryName(),
                name, false, parameters);
    }

    private static TypeUse erased(TypeUse checked) {
        if (checked.javaName().equals(checked.erasure())) return checked;
        return new TypeUse(checked.erasure(), checked.erasure(), checked.logical(), Set.of(checked.erasure()));
    }

    private String methodParameter(TypeParameter parameter) {
        var bounds = parameter.getSatisfiedTypes().stream().map(CheckedLibraryExports::type).map(TypeUse::erasure).toList();
        return bounds.isEmpty() ? parameter.getName() : parameter.getName() + " extends " + String.join(" & ", bounds);
    }

    static TypeUse type(Type checked) {
        var type = checked.resolveAliases();
        var unit = type.getDeclaration().getUnit();
        if (type.isExactly(unit.getStringType()))
            return new TypeUse("java.lang.String", "java.lang.String", "String", Set.of("java.lang.String"));
        if (type.isExactly(unit.getBooleanType()))
            return new TypeUse("boolean", "boolean", "Boolean", Set.of());
        if (type.getDeclaration() instanceof TypeParameter parameter) {
            var erased = parameter.getContainer() instanceof Function && !parameter.getSatisfiedTypes().isEmpty()
                    ? binaryName(parameter.getSatisfiedTypes().getFirst()) : "java.lang.Object";
            return new TypeUse(parameter.getName(), erased, parameter.getName(), Set.of());
        }
        var binary = binaryName(type);
        var arguments = type.getTypeArgumentList().stream().map(CheckedLibraryExports::type).toList();
        var references = new java.util.LinkedHashSet<String>();
        references.add(binary);
        arguments.forEach(argument -> references.addAll(argument.references()));
        return new TypeUse(applied(binary, arguments.stream().map(TypeUse::javaName).toList()), binary,
                type.asString(), references);
    }

    static String memberName(TypedDeclaration declaration) {
        return declaration instanceof Value ? getter(declaration.getName()) : declaration.getName();
    }

    static List<ScalarIr.Kind> argumentCarriers(TypedDeclaration declaration) {
        return declaration instanceof Function method
                ? method.getFirstParameterList().getParameters().stream().map(parameter -> carrier(parameter.getType())).toList()
                : List.of();
    }

    static ScalarIr.Kind carrier(Type checked) {
        return switch (type(checked).erasure()) {
            case "boolean" -> ScalarIr.Kind.BOOLEAN;
            case "java.lang.String" -> ScalarIr.Kind.STRING;
            case "java.lang.Object" -> ScalarIr.Kind.ERASED;
            default -> new ScalarIr.Reference(type(checked).erasure());
        };
    }

    static String descriptor(List<ScalarIr.Kind> arguments, ScalarIr.Kind result) {
        return "(" + String.join("", arguments.stream().map(CheckedLibraryExports::descriptor).toList()) + ")"
                + descriptor(result);
    }

    private static String descriptor(ScalarIr.Kind type) {
        if (type == ScalarIr.Kind.BOOLEAN) return "Z";
        if (type == ScalarIr.Kind.STRING) return "Ljava/lang/String;";
        if (type == ScalarIr.Kind.ERASED) return "Ljava/lang/Object;";
        return "L" + ((ScalarIr.Reference) type).binding().replace('.', '/') + ";";
    }

    private static String binaryName(Type type) {
        return type.getDeclaration().getQualifiedNameString().replace("::", ".");
    }
}
