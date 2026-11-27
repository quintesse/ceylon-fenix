package org.eclipse.ceylon.fenix.runtime.model;

import java.lang.module.ModuleFinder;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.ModuleImport;
import org.eclipse.ceylon.model.typechecker.model.Package;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Loader-local model materialized from the registered artifact's authenticated facts. */
final class RegisteredLanguageModel {
    private record Graph(Map<Class<?>, Package> owners, String namespace, java.lang.Module systemModule) {}

    private static volatile Graph graph;

    private RegisteredLanguageModel() {}

    private static synchronized void bootstrap(Map<String, String> coordinates, Map<String, Boolean> visibility,
            Map<String, String> paths, Class<?> owner) {
        if (graph != null) throw new IllegalStateException("Language model already installed");
        if (owner.getClassLoader() != RegisteredLanguageModel.class.getClassLoader())
            throw new IllegalArgumentException("Language model owner belongs to another loader");

        var name = coordinates.get("name");
        var language = module(name, coordinates.get("version"));
        language.setLanguageModule(language);
        language.setGroupId(coordinates.get("group"));

        var dependency = coordinates.get("importName");
        var installed = ModuleFinder.ofSystem().find(dependency).orElseThrow();
        var boot = ModuleLayer.boot();
        var provider = boot.findModule(dependency).orElseThrow();
        var resolved = boot.configuration().findModule(dependency).orElseThrow().reference();
        var location = installed.location().orElseThrow();
        if (!location.toString().equals(coordinates.get("importLocation"))
                || !installed.descriptor().equals(resolved.descriptor()) || !installed.location().equals(resolved.location())
                || provider != String.class.getModule())
            throw new IllegalArgumentException("Installed system module differs from the declared JVM provider");

        var base = module(dependency, coordinates.get("importVersion"));
        base.setLanguageModule(language);
        language.addImport(new ModuleImport(null, base, false, false, Backend.fromAnnotation(coordinates.get("importBackend"))));

        for (var row : new TreeMap<>(visibility).entrySet()) {
            var pkg = new Package();
            pkg.setName(segments(row.getKey()));
            pkg.setModule(language);
            pkg.setShared(row.getValue());
            pkg.setUnit(unit(pkg, paths.get(row.getKey())));
            language.getPackages().add(pkg);
        }
        language.setUnit(unit(language.getDirectPackage(name), paths.get("module")));
        var bound = language.getDirectPackage(coordinates.get("ownerPackage"));
        if (bound == null) throw new IllegalArgumentException("Language model owner package is undeclared");
        var owners = new IdentityHashMap<Class<?>, Package>();
        owners.put(owner, bound);
        graph = new Graph(Collections.unmodifiableMap(owners), coordinates.get("namespace"), provider);
    }

    private static Module module(String name, String version) {
        var module = new Module();
        module.setName(segments(name));
        module.setVersion(version);
        module.setAvailable(true);
        return module;
    }

    private static List<String> segments(String name) {
        return List.of(name.split("\\."));
    }

    private static Unit unit(Package pkg, String path) {
        var unit = new Unit();
        unit.setFilename(path.substring(path.lastIndexOf('/') + 1));
        unit.setRelativePath(path);
        unit.setFullPath(path);
        unit.setPackage(pkg);
        pkg.addUnit(unit);
        return unit;
    }

    private static Package resolvePackage(Class<?> owner) {
        return graph.owners().get(owner);
    }

    private static java.lang.Module resolveSystemModule(Class<?> owner) {
        var provider = graph.systemModule();
        return owner.getModule() == provider ? provider : null;
    }

    private static String moduleNamespace() {
        return graph.namespace();
    }
}
