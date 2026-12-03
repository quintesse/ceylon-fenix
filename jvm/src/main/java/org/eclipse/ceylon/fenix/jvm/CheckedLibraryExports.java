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
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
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
        var methods = new LinkedHashMap<String, TypedDeclaration>();
        for (var unit : units) for (var syntax : unit.compilationUnit().getDeclarations()) {
            var declaration = syntax.getDeclarationModel();
            if (declaration.isNativeHeader() || declaration.isNativeImplementation() && !bindings.containsKey(declaration)) continue;
            var model = syntax instanceof Tree.ObjectDefinition item ? item.getAnonymousClass() : declaration;
            var kind = syntax instanceof Tree.ObjectDefinition ? Shape.OBJECT
                    : model instanceof org.eclipse.ceylon.model.typechecker.model.Interface ? Shape.INTERFACE : Shape.CLASS;
            if (model instanceof ClassOrInterface owner ? !references.containsKey(owner) : !bindings.containsKey(model)) continue;
            var shape = exports.shape(unit, declaration, model, kind);
            exports.declarations.put(model, shape);
            if (model instanceof ClassOrInterface owner) {
                var physical = Objects.requireNonNull(references.get(owner));
                objects.put(physical, shape);
                declarations.put(physical, owner);
            } else if (model instanceof TypedDeclaration typed) {
                methods.put(Objects.requireNonNull(bindings.get(typed)), typed);
            }
        }

        var implementations = new LinkedHashMap<String, Member>();
        var slots = new LinkedHashMap<String, String>();
        var publicSlots = new LinkedHashMap<String, Member>();
        var defaults = new LinkedHashMap<String, List<DefaultArguments>>();
        var companions = new java.util.LinkedHashSet<String>();
        for (var object : application.objects()) {
            var owner = Objects.requireNonNull(declarations.get(object.type()));
            for (var state : object.state()) if (state.getter() != null)
                exports.member(owner, state.getter(), implementations, slots, publicSlots);
            for (var method : object.members())
                exports.member(owner, method, implementations, slots, publicSlots);
            if (object.formal() && owner.getSelfType() != null
                    && object.members().stream().anyMatch(method -> method.bodyKind() != ScalarIr.BodyKind.ABSTRACT))
                companions.add(objects.get(object.type()).binaryName());
            var omitted = exports.defaultArguments(owner, object.members());
            if (!omitted.isEmpty()) defaults.put(objects.get(object.type()).binaryName(), omitted);
        }

        var functions = new LinkedHashMap<String, PublishedFunction>();
        for (var function : application.functions()) {
            var declaration = Objects.requireNonNull(methods.get(function.binding()));
            var owner = exports.declarations.get(declaration);
            var signature = exports.signature(owner, declaration, false);
            if (declaration instanceof Value value) signature = new Member(owner.binaryName(), "get_", true,
                    value.getName(), signature.result(), List.of(), owner.binaryName(), "get_", false);
            var typeParameters = declaration instanceof Function method
                    ? method.getTypeParameters().stream().map(exports::methodParameter).toList() : List.<String>of();
            functions.put(function.binding(), new PublishedFunction(owner, signature, typeParameters));
        }
        return new Linkage(Map.copyOf(objects), Map.of(), Map.copyOf(implementations), Map.copyOf(slots),
                Map.copyOf(functions), Map.copyOf(publicSlots), Map.copyOf(defaults), Set.copyOf(companions));
    }

    private DeclarationShape shape(CheckedUnit unit, Declaration declaration, Declaration model, Shape kind) {
        var variables = new ArrayList<TypeVariable>();
        var constructor = new ArrayList<ConstructorParameter>();
        List<TypeUse> interfaces = List.of();
        List<TypeUse> physicalInterfaces = List.of();
        var name = ownerName(declaration.getName(), declaration instanceof ClassOrInterface);
        if (model instanceof ClassOrInterface owner) {
            for (var parameter : owner.getTypeParameters()) {
                var variance = parameter.isContravariant() ? "in" : parameter.isCovariant() ? "out" : "invariant";
                variables.add(new TypeVariable(unit.packageName() + "." + name, variables.size(), parameter.getName(), variance));
            }
            interfaces = owner.getSatisfiedTypes().stream().map(CheckedLibraryExports::type).toList();
            physicalInterfaces = owner.getSatisfiedTypes().stream().filter(parent -> owner.getSatisfiedTypes().stream()
                    .noneMatch(other -> other != parent && other.getSupertype(parent.getDeclaration()) instanceof Type inherited
                            && parent.isSubtypeOf(inherited))).map(CheckedLibraryExports::type).toList();
            if (owner instanceof org.eclipse.ceylon.model.typechecker.model.Class concrete
                    && concrete.getParameterList() != null) {
                for (var parameter : concrete.getParameterList().getParameters())
                    constructor.add(new ConstructorParameter(parameter.getName(), type(parameter.getType())));
            }
        }
        return new DeclarationShape(unit.packageName(), name, kind, declaration.isShared(), unit.sourceName(),
                List.copyOf(variables), interfaces, List.copyOf(constructor), null, physicalInterfaces);
    }

    private void member(ClassOrInterface owner, ScalarIr.Function method, Map<String, Member> implementations,
            Map<String, String> slots, Map<String, Member> publicSlots) {
        var declared = bindings.entrySet().stream()
                .filter(entry -> method.implementation().equals(entry.getValue()))
                .map(Map.Entry::getKey).filter(TypedDeclaration.class::isInstance).map(TypedDeclaration.class::cast)
                .filter(member -> member.getContainer() instanceof ClassOrInterface container
                        && (owner == container || owner.getType().getSupertype(container) != null
                            || owner.isNativeImplementation() && ModelUtil.getNativeHeader(owner) == container))
                .findFirst().orElse(null);
        var shape = declarations.get(owner);
        var signature = declared == null ? provider(owner, method, shape)
                : signature(shape, declared, owner.getSelfType() == null && shape.shape() == Shape.INTERFACE
                        && method.bodyKind() != ScalarIr.BodyKind.ABSTRACT);
        implementations.put(method.implementation(), signature);
        if (declared == null || declared.getRefinedDeclaration() == declared) publicSlots.put(method.binding(), signature);
        var previous = slots.putIfAbsent(method.binding(), signature.javaName());
        if (previous != null && !previous.equals(signature.javaName()))
            throw new IllegalStateException("Conflicting checked public slot: " + method.binding());
    }

    private Member provider(ClassOrInterface owner, ScalarIr.Function function, DeclarationShape shape) {
        for (var member : owner.getMembers()) {
            if (!(member instanceof Function method) || method.getParameterLists().size() != 1) continue;
            var parameters = method.getFirstParameterList().getParameters();
            for (int i = 0; i < parameters.size(); i++) {
                var parameter = parameters.get(i);
                var binding = bindings.get(parameter.getModel());
                if (!parameter.isDefaulted() || binding == null || !(binding + "$default").equals(function.binding()))
                    continue;
                var visible = providerName(method, parameter);
                var inputs = parameters.subList(0, i).stream().map(earlier -> type(earlier.getType())).toList();
                return new Member(shape.binaryName(), visible, method.isShared(), parameter.getName(),
                        type(parameter.getType()), inputs, shape.binaryName(), visible, false);
            }
        }
        throw new IllegalStateException("Public member has no checked declaration on " + owner + ": " + function.implementation());
    }

    static String providerName(Function method, org.eclipse.ceylon.model.typechecker.model.Parameter parameter) {
        return method.getName() + "$" + parameter.getName();
    }

    private List<DefaultArguments> defaultArguments(ClassOrInterface owner, List<ScalarIr.Function> emitted) {
        var defaults = new ArrayList<DefaultArguments>();
        for (var member : owner.getMembers()) {
            if (!(member instanceof Function method) || method.getParameterLists().size() != 1
                    || method.getRefinedDeclaration() != method) continue;
            var parameters = method.getFirstParameterList().getParameters();
            int required = parameters.size();
            while (required > 0 && parameters.get(required - 1).isDefaulted()) required--;
            if (required == parameters.size()) continue;
            var trailing = parameters.subList(required, parameters.size());
            if (trailing.stream().anyMatch(parameter -> emitted.stream().noneMatch(
                    function -> function.binding().equals(bindings.get(parameter.getModel()) + "$default")))) continue;
            var shape = declarations.get(owner);
            defaults.add(new DefaultArguments(signature(shape, method, false),
                    trailing.stream().map(parameter -> providerName(method, parameter)).toList(), required));
        }
        return List.copyOf(defaults);
    }

    private Member signature(DeclarationShape owner, TypedDeclaration declaration, boolean eraseParameters) {
        var root = declaration.getRefinedDeclaration();
        var parameters = declaration instanceof Function method
                ? method.getFirstParameterList().getParameters().stream().map(formal -> type(formalType(formal))).toList()
                : List.<TypeUse>of();
        var publicParameters = eraseParameters ? parameters.stream().map(CheckedLibraryExports::erased).toList() : parameters;
        if (declaration instanceof Function leaf && root instanceof Function inherited && declaration != root) {
            var bridge = new ArrayList<>(publicParameters);
            for (int i = 0; i < parameters.size(); i++) {
                var actual = formalType(leaf.getFirstParameterList().getParameters().get(i));
                var parent = formalType(inherited.getFirstParameterList().getParameters().get(i));
                if (parent.getDeclaration() instanceof TypeParameter && actual.isExactly(leaf.getUnit().getIntegerType()))
                    bridge.set(i, argumentType(actual));
            }
            publicParameters = List.copyOf(bridge);
        }
        var result = declaration instanceof Function method && method.isDeclaredVoid()
                ? new TypeUse("void", "void", "void", Set.of()) : type(declaration.getType());
        if (declaration instanceof Value leaf && root instanceof Value inherited && declaration != root) {
            var physical = optionalHostScalar(inherited.getType());
            if (physical != null && leaf.getType().isSubtypeOf(inherited.getType()))
                result = new TypeUse(physical.javaName(), physical.erasure(), result.logical(), physical.references());
        }
        var name = memberName(declaration);
        return new Member(owner.binaryName(), name, declaration.isShared(), declaration.getName(), result, publicParameters,
                root.getContainer() instanceof ClassOrInterface type ? type.getQualifiedNameString() : owner.binaryName(),
                name, false, parameters, declaration instanceof Function method
                        ? method.getTypeParameters().stream().map(this::methodParameter).toList() : List.of());
    }

    static boolean hasSignatureOwners(TypedDeclaration declaration, Set<String> owners) {
        var references = new java.util.LinkedHashSet<>(type(declaration.getType()).references());
        if (declaration instanceof Function method) {
            for (var formal : method.getFirstParameterList().getParameters()) references.addAll(type(formal.getType()).references());
            for (var parameter : method.getTypeParameters())
                for (var bound : parameter.getSatisfiedTypes()) references.addAll(type(bound).references());
        }
        return references.stream().allMatch(reference -> !reference.startsWith("ceylon.language.") || owners.contains(reference));
    }

    static Type formalType(org.eclipse.ceylon.model.typechecker.model.Parameter formal) {
        return formal.getModel() instanceof Function && formal.getDeclaration() instanceof Function method
                ? method.getTypedReference().getTypedParameter(formal).getFullType()
                : formal.getType();
    }

    private static TypeUse erased(TypeUse checked) {
        if (checked.javaName().equals(checked.erasure()) || !checked.references().isEmpty()) return checked;
        return new TypeUse(checked.erasure(), checked.erasure(), checked.logical(), Set.of(checked.erasure()));
    }

    private String methodParameter(TypeParameter parameter) {
        var bounds = parameter.getSatisfiedTypes().stream().map(CheckedLibraryExports::type).map(TypeUse::erasure).toList();
        return bounds.isEmpty() ? parameter.getName() : parameter.getName() + " extends " + String.join(" & ", bounds);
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
