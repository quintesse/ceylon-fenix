package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.fenix.interop.PlatformJavaMembers;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Projects only resolved platform declarations selected for a trusted source build. */
final class TrustedPlatformModel {
    private final Map<String, org.eclipse.ceylon.model.typechecker.model.Class> owners = new TreeMap<>();
    private final Map<PlatformJavaMembers.Key, Declaration> declarations = new HashMap<>();

    TrustedPlatformModel(Module language, Map<PlatformJavaMembers.Key, PlatformJavaMembers.Member> members) {
        var javaBase = new Module();
        javaBase.setName(List.of("java", "base"));
        javaBase.setVersion("25");
        javaBase.setAvailable(true);
        javaBase.setLanguageModule(language);
        language.addImport(new ModuleImport(null, javaBase, false, false, Backend.Java.asSet()));
        var ownerNames = new TreeSet<String>();
        for (var fact : members.values()) {
            ownerNames.add(fact.key().owner());
            if (reference(fact.resultType())) ownerNames.add(binaryName(fact.resultType()));
            for (var parameter : fact.parameterTypes())
                if (reference(parameter)) ownerNames.add(binaryName(parameter));
        }
        for (var name : ownerNames) {
            int delimiter = name.lastIndexOf('.');
            var packageName = name.substring(0, delimiter);
            var pkg = javaBase.getPackage(packageName);
            if (pkg == null) pkg = LanguageBootstrap.newPackage(javaBase, packageName);
            var ownerName = name.substring(delimiter + 1);
            var unit = new ExternalUnit();
            unit.setPackage(pkg);
            unit.setFilename(ownerName + ".class");
            unit.setRelativePath(packageName.replace('.', '/') + "/" + unit.getFilename());
            unit.setFullPath("jrt:/java.base/" + unit.getRelativePath());
            unit.setSupportedBackends(Backend.Java.asSet());
            var owner = new org.eclipse.ceylon.model.typechecker.model.Class() {
                @Override public boolean isJava() { return true; }
            };
            bind(owner, ownerName, pkg, unit);
            owner.setExtendedType(unit.getBasicType());
            unit.addDeclaration(owner);
            pkg.addUnit(unit);
            owners.put(name, owner);
        }
        var ordered = members.values().stream()
                .sorted(Comparator.comparing((PlatformJavaMembers.Member m) -> m.key().owner())
                        .thenComparing(m -> m.key().name()).thenComparing(m -> m.key().descriptor()))
                .toList();
        for (var fact : ordered) {
            var owner = owners.get(fact.key().owner());
            var unit = owner.getUnit();
            var member = fact.property() ? value(unit, owner, fact.ceylonName(), type(unit, fact.resultType()))
                    : method(unit, owner, fact);
            member.setStatic(fact.isStatic());
            owner.addMember(member);
            unit.addDeclaration(member);
            declarations.put(fact.key(), member);
        }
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

    private Function method(Unit unit, Scope owner, PlatformJavaMembers.Member fact) {
        var method = new Function() { @Override public boolean isJava() { return true; } };
        bind(method, fact.ceylonName(), owner, unit);
        method.setType(type(unit, fact.resultType()));
        method.setUnboxed(true);
        method.setRefinedDeclaration(method);
        var list = new ParameterList();
        list.setFirst(true);
        list.setNamedParametersSupported(false);
        for (var descriptor : fact.parameterTypes()) {
            var argument = value(unit, method, "arg" + list.getParameters().size(), type(unit, descriptor));
            argument.setShared(false);
            var parameter = new Parameter();
            parameter.setName(argument.getName());
            parameter.setModel(argument);
            parameter.setDeclaration(method);
            argument.setInitializerParameter(parameter);
            method.addMember(argument);
            list.getParameters().add(parameter);
        }
        method.addParameterList(list);
        return method;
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
