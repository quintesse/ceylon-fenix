package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.fenix.interop.PlatformJavaSurface;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers;
import org.eclipse.ceylon.fenix.interop.PlatformStringBuilder;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Projects only resolved platform declarations selected for a trusted source build. */
final class TrustedPlatformModel {
    private final Module javaBase;
    private final String systemModule;
    private final Map<String, ClassOrInterface> owners = new TreeMap<>();
    private final Map<PlatformJavaMembers.Key, Declaration> declarations = new HashMap<>();

    TrustedPlatformModel(Module language, Map<PlatformJavaMembers.Key, PlatformJavaMembers.Member> members) {
        this(boundedBootstrapImport(language), "jrt:/java.base", members, null);
    }

    private static Module boundedBootstrapImport(Module language) {
        var javaBase = new Module();
        javaBase.setName(List.of("java", "base"));
        javaBase.setVersion("25");
        javaBase.setAvailable(true);
        javaBase.setLanguageModule(language);
        language.addImport(new ModuleImport(null, javaBase, false, false, Backend.Java.asSet()));
        return javaBase;
    }

    TrustedPlatformModel(Module javaBase, String systemModule, PlatformJavaSurface.Surface surface) {
        this(javaBase, systemModule, surface.members(), surface);
    }

    private TrustedPlatformModel(Module javaBase, String systemModule,
            Map<PlatformJavaMembers.Key, PlatformJavaMembers.Member> members, PlatformJavaSurface.Surface surface) {
        this.javaBase = javaBase;
        this.systemModule = systemModule;
        if (surface != null) bindSurfaceOwners(surface.owners());
        var ownerNames = new TreeSet<String>();
        for (var fact : members.values()) {
            ownerNames.add(fact.key().owner());
            if (reference(fact.resultType())) ownerNames.add(binaryName(fact.resultType()));
            for (var parameter : fact.parameterTypes())
                if (reference(parameter)) ownerNames.add(binaryName(parameter));
        }
        boolean builder = members.containsKey(PlatformStringBuilder.CONSTRUCTOR.key());
        if (builder) {
            ownerNames.add(PlatformStringBuilder.INDEX_ERROR);
            ownerNames.add(PlatformStringBuilder.CHAR_ARRAY);
        }
        for (var name : ownerNames) {
            var owner = owners.get(name);
            if (owner == null) owner = bindOwner(name, false, name.equals(PlatformStringBuilder.INDEX_ERROR));
            if (builder && name.equals(PlatformStringBuilder.OWNER)) {
                ((org.eclipse.ceylon.model.typechecker.model.Class) owner).setParameterList(positionalParameters());
                declarations.put(PlatformStringBuilder.CONSTRUCTOR.key(), owner);
            }
        }
        var ordered = members.values().stream()
                .sorted(Comparator.comparing((PlatformJavaMembers.Member m) -> m.key().owner())
                        .thenComparing(m -> m.key().name()).thenComparing(m -> m.key().descriptor()))
                .toList();
        for (var fact : ordered) {
            if (fact.key().equals(PlatformStringBuilder.CONSTRUCTOR.key())) continue;
            var owner = owners.get(fact.key().owner());
            var unit = owner.getUnit();
            var member = fact.property() ? value(unit, owner, fact.ceylonName(), type(unit, fact.resultType()))
                    : method(unit, owner, fact, type(unit, fact.resultType()),
                            fact.parameterTypes().stream().map(descriptor -> type(unit, descriptor)).toList());
            member.setStatic(fact.isStatic());
            if (surface != null && fact.key().owner().equals("java.lang.System")
                    && (fact.key().name().equals("getProperty") || fact.key().name().equals("getenv")))
                member.setUncheckedNullType(true);
            registerMember(owner, fact.key(), member);
        }
        if (builder) {
            builderOverloads(PlatformStringBuilder.INSERT_STRING, PlatformStringBuilder.INSERT_CHAR_ARRAY);
            builderOverloads(PlatformStringBuilder.SUBSTRING_FROM, PlatformStringBuilder.SUBSTRING_RANGE);
        }
        if (surface != null) bindSurfaceCallables(surface.callables());
    }

    private ClassOrInterface bindOwner(String name, boolean isInterface, boolean extendsException) {
        int delimiter = name.lastIndexOf('.');
        var packageName = name.substring(0, delimiter);
        var pkg = javaBase.getPackage(packageName);
        if (pkg == null) pkg = LanguageBootstrap.newPackage(javaBase, packageName);
        var ownerName = name.substring(delimiter + 1);
        var unit = new ExternalUnit();
        unit.setPackage(pkg);
        unit.setFilename(ownerName + ".class");
        unit.setRelativePath(packageName.replace('.', '/') + "/" + unit.getFilename());
        unit.setFullPath(systemModule + "/" + unit.getRelativePath());
        unit.setSupportedBackends(Backend.Java.asSet());
        ClassOrInterface owner = isInterface ? new Interface() {
            @Override public boolean isJava() { return true; }
        } : new org.eclipse.ceylon.model.typechecker.model.Class() {
            @Override public boolean isJava() { return true; }
        };
        bind(owner, ownerName, pkg, unit);
        owner.setExtendedType(isInterface ? unit.getObjectType()
                : extendsException ? unit.getExceptionType() : unit.getBasicType());
        unit.addDeclaration(owner);
        pkg.addUnit(unit);
        owners.put(name, owner);
        return owner;
    }

    private void bindSurfaceOwners(List<PlatformJavaSurface.Owner> surfaceOwners) {
        for (var fact : surfaceOwners) {
            var owner = bindOwner(fact.name(), fact.isInterface(), fact.extendsJavaException());
            var unit = owner.getUnit();
            var parameters = new ArrayList<TypeParameter>();
            for (var name : fact.parameters()) {
                var parameter = new TypeParameter();
                bind(parameter, name, owner, unit);
                parameter.setDeclaration(owner);
                parameter.setExtendedType(unit.getAnythingType());
                parameter.setReified(false);
                parameter.setShared(false);
                owner.addMember(parameter);
                parameters.add(parameter);
            }
            owner.setTypeParameters(parameters);
        }
        for (var fact : surfaceOwners) {
            var owner = owners.get(fact.name());
            for (var parent : fact.parents()) {
                var type = type(owner, parent);
                if (type.getDeclaration() instanceof Interface) {
                    var satisfied = new ArrayList<>(owner.getSatisfiedTypes());
                    satisfied.add(type);
                    owner.setSatisfiedTypes(satisfied);
                } else {
                    owner.setExtendedType(type);
                }
            }
        }
    }

    private void bindSurfaceCallables(List<PlatformJavaSurface.Callable> callables) {
        for (var callable : callables) {
            var fact = callable.member();
            var owner = owners.get(fact.key().owner());
            var unit = owner.getUnit();
            var parameters = callable.parameters().stream().map(parameter -> type(owner, parameter)).toList();
            if (callable.constructor()) {
                ((org.eclipse.ceylon.model.typechecker.model.Class) owner).setParameterList(
                        positionalParameters(owner, parameters));
                declarations.put(fact.key(), owner);
                continue;
            }
            var result = type(owner, callable.result());
            var member = fact.property() ? value(unit, owner, fact.ceylonName(), result)
                    : method(unit, owner, fact, result, parameters);
            var referenceResult = fact.resultType().startsWith("L");
            member.setUnboxed(!referenceResult || callable.result() == PlatformJavaSurface.Scalar.STRING);
            member.setUncheckedNullType(referenceResult);
            registerMember(owner, fact.key(), member);
        }
    }

    private Type type(ClassOrInterface receiver, PlatformJavaSurface.TypeRef reference) {
        var unit = receiver.getUnit();
        return switch (reference) {
            case PlatformJavaSurface.Scalar scalar -> switch (scalar) {
                case VOID, OBJECT -> unit.getAnythingType();
                case BOOLEAN -> unit.getBooleanType();
                case INT -> unit.getIntegerType();
                case STRING -> unit.getStringType();
            };
            case PlatformJavaSurface.OwnerParameter parameter -> receiver.getTypeParameters().get(parameter.index()).getType();
            case PlatformJavaSurface.Applied applied -> owners.get(applied.owner()).appliedType(null,
                    applied.arguments().stream().map(argument -> type(receiver, argument)).toList());
        };
    }

    private void registerMember(ClassOrInterface owner, PlatformJavaMembers.Key key, Declaration member) {
        owner.addMember(member);
        owner.getUnit().addDeclaration(member);
        declarations.put(key, member);
    }

    private void builderOverloads(PlatformStringBuilder first, PlatformStringBuilder second) {
        var left = (Function) declarations.get(first.key());
        var right = (Function) declarations.get(second.key());
        if (left == null || right == null) return;
        var owner = owners.get(PlatformStringBuilder.OWNER);
        var unit = owner.getUnit();
        var group = new Function();
        bind(group, first.key().name(), owner, unit);
        group.setType(new UnknownType(unit).getType());
        group.setAbstraction(true);
        group.setOverloaded(true);
        group.setOverloads(List.of(left, right));
        left.setOverloaded(true);
        right.setOverloaded(true);
        owner.addMember(group);
        unit.addDeclaration(group);
    }

    Declaration declaration(PlatformJavaMembers.Key key) { return declarations.get(key); }

    private static boolean reference(String descriptor) {
        return descriptor.startsWith("L") && !descriptor.equals("Ljava/lang/Object;")
                && !descriptor.equals("Ljava/lang/String;");
    }

    private static String binaryName(String descriptor) {
        return descriptor.substring(1, descriptor.length() - 1).replace('/', '.');
    }

    private Type type(Unit unit, String descriptor) {
        return switch (descriptor) {
            case "V" -> unit.getAnythingType();
            case "[C" -> owners.get(PlatformStringBuilder.CHAR_ARRAY).getType();
            case "I", "J" -> unit.getIntegerType();
            case "D", "F" -> unit.getFloatType();
            case "Ljava/lang/String;" -> unit.getStringType();
            case "Ljava/lang/Object;" -> unit.getObjectType();
            default -> owners.get(binaryName(descriptor)).getType();
        };
    }

    private static void bind(Declaration declaration, String name, Scope scope, Unit unit) {
        declaration.setName(name);
        declaration.setScope(scope);
        declaration.setContainer(scope);
        declaration.setUnit(unit);
        declaration.setShared(true);
        ModelUtil.setVisibleScope(declaration);
    }

    private static Function method(Unit unit, Scope owner, PlatformJavaMembers.Member fact, Type result, List<Type> parameters) {
        var method = new Function() { @Override public boolean isJava() { return true; } };
        bind(method, fact.ceylonName(), owner, unit);
        method.setType(result);
        method.setUnboxed(true);
        method.setDeclaredVoid(fact.resultType().equals("V"));
        method.setRefinedDeclaration(method);
        method.addParameterList(positionalParameters(method, parameters));
        return method;
    }

    private static <D extends Declaration & Scope> ParameterList positionalParameters(D owner, List<Type> parameters) {
        var list = positionalParameters();
        for (var type : parameters) {
            var argument = value(owner.getUnit(), owner, "arg" + list.getParameters().size(), type);
            argument.setShared(false);
            var parameter = new Parameter();
            parameter.setName(argument.getName());
            parameter.setModel(argument);
            parameter.setDeclaration(owner);
            argument.setInitializerParameter(parameter);
            owner.addMember(argument);
            list.getParameters().add(parameter);
        }
        return list;
    }

    private static ParameterList positionalParameters() {
        var parameters = new ParameterList();
        parameters.setFirst(true);
        parameters.setNamedParametersSupported(false);
        return parameters;
    }

    private static Value value(Unit unit, Scope owner, String name, Type type) {
        var value = new Value() { @Override public boolean isJava() { return true; } };
        bind(value, name, owner, unit);
        value.setType(type);
        value.setUnboxed(true);
        value.setRefinedDeclaration(value);
        return value;
    }
}
