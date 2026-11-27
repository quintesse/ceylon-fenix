import ceylon.language.Character;
import ceylon.language.Singleton;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.ModuleImport;
import org.eclipse.ceylon.model.typechecker.model.Package;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Typed observation of the registered model through the application's child loader. */
public final class RegisteredModelObserver {
    private static final String ADAPTER = "org.eclipse.ceylon.fenix.runtime.model.RegisteredLanguageModel";
    private static final Map<String, Boolean> PACKAGES = Map.of(
            "ceylon.language", true, "ceylon.language.impl", false, "ceylon.language.meta", true,
            "ceylon.language.meta.declaration", true, "ceylon.language.meta.model", true,
            "ceylon.language.serialization", true);

    public static Object verify(Class<?> owner, Class<?> foreign, Path runtime) throws Exception {
        var loader = RegisteredModelObserver.class.getClassLoader();
        var registered = owner.getClassLoader();
        var bridge = Class.forName(ADAPTER, false, registered);
        check(loader.getParent() == registered && bridge.getClassLoader() == registered, "adapter is runtime-owned");
        for (var type : List.of(Module.class, Package.class, Unit.class, ModuleImport.class, Backend.class)) {
            check(type.getClassLoader() == registered
                    && Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(runtime),
                    "registered model class origin " + type);
        }
        var resolve = method(bridge, "resolvePackage", Class.class);
        var pkg = (Package) resolve.invoke(null, owner);
        check(pkg != null && resolve.invoke(null, owner) == pkg && resolve.invoke(null, foreign) == null
                && resolve.invoke(null, RegisteredModelObserver.class) == null && resolve.invoke(null, Module.class) == null
                && resolve.invoke(null, Class.forName("ceylon.language.Boolean", false, registered)) == null
                && resolve.invoke(null, String.class) == null, "explicit class identity binding");
        var module = pkg.getModule();
        check(pkg == module.getDirectPackage("ceylon.language") && module.getLanguageModule() == module && module.isAvailable()
                && module.getName().equals(List.of("ceylon", "language")) && module.getVersion().equals("1.3.4-SNAPSHOT")
                && module.getGroupId().equals("org.ceylon-lang")
                && method(bridge, "moduleNamespace").invoke(null).equals("maven"), "module coordinates and identity");

        check(module.getImports().size() == 1, "single JVM import");
        var dependency = module.getImports().getFirst();
        var platform = dependency.getModule();
        check(platform.getName().equals(List.of("java", "base")) && platform.getVersion().equals("7")
                && platform.isAvailable() && platform.getLanguageModule() == module
                && dependency.getNativeBackends().equals(Backend.Java.asSet())
                && dependency.getNamespace() == null && !dependency.isOptional() && !dependency.isExport(),
                "semantic JVM import");
        var system = method(bridge, "resolveSystemModule", Class.class);
        check(system.invoke(null, String.class) == ModuleLayer.boot().findModule("java.base").orElseThrow()
                && system.invoke(null, owner) == null && system.invoke(null, Module.class) == null,
                "installed JVM provider");

        check(module.getPackages().size() == PACKAGES.size() && module.getUnit() != pkg.getUnit(), "package count and distinct descriptors");
        var declarations = nominalUnits(bridge, resolve, owner, foreign, pkg, runtime);
        var paths = new HashSet<String>();
        for (var member : module.getPackages()) {
            var name = member.getNameAsString();
            check(member.getModule() == module && module.getDirectPackage(name) == member
                    && Boolean.valueOf(member.isShared()).equals(PACKAGES.get(name)), "declared package " + name);
            var path = "language/src/" + name.replace('.', '/') + "/";
            verifyUnit(member.getUnit(), member, path + "package.ceylon");
            if (member == pkg) verifyUnit(module.getUnit(), member, path + "module.ceylon");
            for (var unit : member.getUnits()) {
                check(unit == member.getUnit() || (member == pkg && (unit == module.getUnit()
                        || declarations.stream().anyMatch(declared -> declared == unit))), "unit inserted by identity");
                check(paths.add(unit.getFullPath()), "unique original unit path");
            }
        }
        check(paths.size() == 7 + declarations.size(), "seven original descriptors and exact nominal source units");
        return module;
    }

    private static List<Unit> nominalUnits(Class<?> bridge, Method resolvePackage, Class<?> string, Class<?> foreign, Package pkg,
            Path runtime) throws Exception {
        Method resolve;
        try {
            resolve = method(bridge, "resolveType", TypeDescriptor.class);
        } catch (NoSuchMethodException legacy) {
            return List.of();
        }
        var element = Character.instance(0x1f642);
        var elementDescriptor = element.$getType$();
        var singleton = new Singleton<>(elementDescriptor, element);
        var singletonDescriptor = singleton.$getType$();
        check(singleton.getFirst() == element && singletonDescriptor.arguments().getFirst() == elementDescriptor,
                "actual Singleton holds the original box and descriptor");
        check(elementDescriptor.getClass() == singletonDescriptor.getClass()
                && elementDescriptor.getClass().getName().endsWith("TypeDescriptor$Class"), "nominal descriptor implementation");
        var elementType = (Type) resolve.invoke(null, elementDescriptor);
        var singletonType = (Type) resolve.invoke(null, singletonDescriptor);
        var character = declaration(elementType, pkg, "Character", true, false);
        var list = declaration(singletonType, pkg, "Singleton", false, true);
        check(elementType.getTypeArgumentList().isEmpty() && elementType.getTypeArguments().isEmpty()
                && character.getTypeParameters().isEmpty(), "zero Character arguments");
        var parameter = list.getTypeParameters().getFirst();
        check(parameter.getName().equals("Element") && parameter.isCovariant() && !parameter.isContravariant()
                && !parameter.isDefaulted() && parameter.getDeclaration() == list && parameter.getContainer() == list
                && parameter.getScope() == list && parameter.getUnit() == list.getUnit(), "actual ordered Element parameter");
        check(singletonType.getTypeArgumentList().size() == 1 && singletonType.getTypeArgumentList().getFirst() == elementType
                && singletonType.getTypeArguments().size() == 1 && singletonType.getTypeArguments().get(parameter) == elementType
                && elementType.getVarianceOverrides().isEmpty() && singletonType.getVarianceOverrides().isEmpty(),
                "canonical argument and no use-site variance");
        var equal = singleton.$getType$();
        check(equal != singletonDescriptor && equal.equals(singletonDescriptor)
                && equal.hashCode() == singletonDescriptor.hashCode()
                && resolve.invoke(null, equal) == singletonType && resolve.invoke(null, element.$getType$()) == elementType,
                "registration-local recursive type reuse");
        for (var owner : List.of(Character.class, Singleton.class, elementDescriptor.getClass(), Type.class,
                character.getClass(), parameter.getClass())) {
            check(owner.getClassLoader() == string.getClassLoader()
                    && Path.of(owner.getProtectionDomain().getCodeSource().getLocation().toURI()).toRealPath().equals(runtime),
                    "registered nominal class origin " + owner);
        }
        check(resolvePackage.invoke(null, Character.class) == pkg && resolvePackage.invoke(null, Singleton.class) == pkg,
                "the prior package lookup includes both attributed owners");
        var foreignCharacter = Class.forName("ceylon.language.Character", false, foreign.getClassLoader());
        var wrong = TypeDescriptor.klass(foreignCharacter);
        for (var unsupported : List.of(wrong, TypeDescriptor.klass(Singleton.class, wrong), TypeDescriptor.klass(string),
                TypeDescriptor.klass(RegisteredModelObserver.class), TypeDescriptor.klass(Type.class), TypeDescriptor.klass(String.class),
                TypeDescriptor.klass(Singleton.class, singletonDescriptor),
                TypeDescriptor.union(TypeDescriptor.klass(ceylon.language.Integer.class), TypeDescriptor.klass(ceylon.language.Null.class)))) {
            try {
                resolve.invoke(null, unsupported);
                throw new AssertionError("unbound descriptor resolved");
            } catch (InvocationTargetException refused) {
                check(refused.getCause() instanceof IllegalArgumentException, "unbound nominal diagnostic");
            }
        }
        return List.of(character.getUnit(), list.getUnit());
    }

    private static org.eclipse.ceylon.model.typechecker.model.Class declaration(Type type, Package pkg, String name,
            boolean nativeHeader, boolean serializable) {
        var declaration = (org.eclipse.ceylon.model.typechecker.model.Class) type.getDeclaration();
        check(pkg.getDirectMember(name, null, false) == declaration && declaration.getScope() == pkg
                && declaration.getContainer() == pkg && declaration.isToplevel() && declaration.isShared() && declaration.isFinal()
                && declaration.isNativeHeader() == nativeHeader && declaration.isSerializable() == serializable
                && type.getQualifyingType() == null, "checked canonical declaration " + name);
        var unit = declaration.getUnit();
        verifyUnit(unit, pkg, "language/src/ceylon/language/" + name + ".ceylon");
        check(unit.getDeclarations().stream().anyMatch(member -> member == declaration), "source owns the checked declaration");
        return declaration;
    }

    private static void verifyUnit(Unit unit, Package pkg, String path) {
        check(unit.getPackage() == pkg && unit.getFullPath().equals(path) && unit.getRelativePath().equals(path)
                && unit.getFilename().equals(path.substring(path.lastIndexOf('/') + 1)), "descriptor unit " + path);
    }

    private static Method method(Class<?> type, String name, Class<?>... parameters) throws Exception {
        var method = type.getDeclaredMethod(name, parameters);
        method.setAccessible(true);
        return method;
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }
}
