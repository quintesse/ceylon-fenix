import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.ModuleImport;
import org.eclipse.ceylon.model.typechecker.model.Package;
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
        var paths = new HashSet<String>();
        for (var member : module.getPackages()) {
            var name = member.getNameAsString();
            check(member.getModule() == module && module.getDirectPackage(name) == member
                    && Boolean.valueOf(member.isShared()).equals(PACKAGES.get(name)), "declared package " + name);
            var path = "language/src/" + name.replace('.', '/') + "/";
            verifyUnit(member.getUnit(), member, path + "package.ceylon");
            if (member == pkg) verifyUnit(module.getUnit(), member, path + "module.ceylon");
            for (var unit : member.getUnits()) {
                check(unit == member.getUnit() || (member == pkg && unit == module.getUnit()), "unit inserted by identity");
                check(paths.add(unit.getFullPath()), "unique original unit path");
            }
        }
        check(paths.size() == 7, "seven original descriptors");
        return module;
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
