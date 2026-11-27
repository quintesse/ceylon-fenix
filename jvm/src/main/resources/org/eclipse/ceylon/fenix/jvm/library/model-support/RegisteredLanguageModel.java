package org.eclipse.ceylon.fenix.runtime.model;

import java.io.IOException;
import java.lang.module.ModuleFinder;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.common.Backends;
import org.eclipse.ceylon.compiler.java.runtime.model.TypeDescriptor;
import org.eclipse.ceylon.model.loader.mirror.AnnotatedMirror;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.ModuleImport;
import org.eclipse.ceylon.model.typechecker.model.Package;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.Unit;

/** Loader-local model materialized from the registered artifact's authenticated facts. */
final class RegisteredLanguageModel {
    private record Graph(Map<Class<?>, Package> owners, String namespace, java.lang.Module systemModule,
            Module module, Map<Class<?>, org.eclipse.ceylon.model.typechecker.model.Class> declarations,
            Map<TypeDescriptor, Type> converted, Map<Object, Class<?>> descriptorClasses,
            Map<Class<?>, Object> descriptorOwners, Map<Class<?>, BinaryDescriptorReader.Holder> descriptorMirrors) implements TypeDescriptor.Resolver {
        @Override public Module findModuleForClass(Class<?> owner) {
            if (!declarations.containsKey(owner)) throw new IllegalArgumentException("Unbound nominal owner: " + owner.getName());
            return module;
        }

        @Override public TypeDeclaration findTypeDeclaration(Module owner, String binaryName) {
            if (owner == module) {
                for (var binding : declarations.entrySet()) {
                    if (!binding.getKey().getName().equals(binaryName)) continue;
                    var declaration = binding.getValue();
                    var pkg = owners.get(binding.getKey());
                    if (pkg.getModule() == module && pkg.getDirectMember(declaration.getName(), null, false) == declaration)
                        return declaration;
                }
            }
            throw new IllegalArgumentException("Unbound nominal declaration: " + binaryName);
        }

        @Override public synchronized Type resolve(TypeDescriptor descriptor) {
            if (!(descriptor instanceof TypeDescriptor.Class nominal))
                throw new IllegalArgumentException("Expected a registered nominal descriptor");
            var owner = nominal.getKlass();
            findModuleForClass(owner);
            var arguments = nominal.arguments();
            var arity = declarations.get(owner).getTypeParameters().size();
            if (arguments.size() != arity)
                throw new IllegalArgumentException("Wrong registered nominal arity: " + owner.getName());
            if (arity != 0 && (!(arguments.getFirst() instanceof TypeDescriptor.Class argument)
                    || argument.getKlass() != ceylon.language.Character.class))
                throw new IllegalArgumentException("Expected the registered Character argument");
            var existing = converted.get(descriptor);
            if (existing != null) return existing;
            var type = nominal.toType(this);
            converted.put(descriptor, type);
            return type;
        }
    }

    private static volatile Graph graph;

    private RegisteredLanguageModel() {}

    private static synchronized void bootstrap(Map<String, String> coordinates, Map<String, Boolean> visibility,
            Map<String, String> paths, Class<?> owner, Map<Class<?>, Map<String, String>> nominal,
            Map<Class<?>, byte[]> descriptorBytes, byte[] originalDescriptors) throws IOException {
        if (graph != null) throw new IllegalStateException("Language model already installed");
        install(coordinates, visibility, paths, owner, nominal,
                BinaryDescriptorReader.read(descriptorBytes, originalDescriptors, coordinates, visibility, paths));
    }

    private static void install(Map<String, String> coordinates, Map<String, Boolean> visibility,
            Map<String, String> paths, Class<?> owner, Map<Class<?>, Map<String, String>> nominal,
            BinaryDescriptorReader.Facts descriptors) {
        if (graph != null) throw new IllegalStateException("Language model already installed");
        if (owner.getClassLoader() != RegisteredLanguageModel.class.getClassLoader())
            throw new IllegalArgumentException("Language model owner belongs to another loader");

        var name = descriptors == null ? coordinates.get("name") : (String) descriptors.metadata().getValue("name");
        var version = descriptors == null ? coordinates.get("version") : (String) descriptors.metadata().getValue("version");
        var language = module(name, version);
        language.setLanguageModule(language);
        language.setGroupId(descriptors == null ? coordinates.get("group") : (String) descriptors.metadata().getValue("group"));
        if (descriptors != null) {
            language.setJvmMajor((int) descriptors.version().getValue("major"));
            language.setJvmMinor((int) descriptors.version().getValue("minor"));
        }

        var imported = descriptors == null ? null : descriptors.dependency();
        var dependency = imported == null ? coordinates.get("importName") : (String) imported.getValue("name");
        var installed = ModuleFinder.ofSystem().find(dependency).orElseThrow();
        var boot = ModuleLayer.boot();
        var provider = boot.findModule(dependency).orElseThrow();
        var resolved = boot.configuration().findModule(dependency).orElseThrow().reference();
        var location = installed.location().orElseThrow();
        if (!location.toString().equals(coordinates.get("importLocation"))
                || !installed.descriptor().equals(resolved.descriptor()) || !installed.location().equals(resolved.location())
                || provider != String.class.getModule())
            throw new IllegalArgumentException("Installed system module differs from the declared JVM provider");

        var base = module(dependency, imported == null ? coordinates.get("importVersion") : (String) imported.getValue("version"));
        base.setLanguageModule(language);
        var namespace = imported == null ? "" : (String) imported.getValue("namespace");
        var backend = imported == null ? coordinates.get("importBackend")
                : (String) ((List<?>) imported.getValue("nativeBackends")).getFirst();
        language.addImport(new ModuleImport(namespace.isEmpty() ? null : namespace, base,
                imported != null && (boolean) imported.getValue("optional"),
                imported != null && (boolean) imported.getValue("export"), Backend.fromAnnotation(backend)));

        var mirrors = new IdentityHashMap<Class<?>, BinaryDescriptorReader.Holder>();
        var descriptorOwners = new IdentityHashMap<Class<?>, Object>();
        var descriptorClasses = new IdentityHashMap<Object, Class<?>>();
        if (descriptors != null) bind(language, descriptors.module(), mirrors, descriptorOwners, descriptorClasses);
        for (var row : new TreeMap<>(visibility).entrySet()) {
            var pkg = new Package();
            var holder = descriptors == null ? null : descriptors.packages().get(row.getKey());
            var annotation = holder == null ? null : holder.getAnnotation("org.eclipse.ceylon.compiler.java.metadata.Package");
            var packageName = annotation == null ? row.getKey() : (String) annotation.getValue("name");
            pkg.setName(segments(packageName));
            pkg.setModule(language);
            pkg.setShared(annotation == null ? row.getValue() : (boolean) annotation.getValue("shared"));
            pkg.setUnit(unit(pkg, paths.get(packageName)));
            language.getPackages().add(pkg);
            if (holder != null) bind(pkg, holder, mirrors, descriptorOwners, descriptorClasses);
        }
        language.setUnit(unit(language.getDirectPackage(name), paths.get("module")));
        var bound = language.getDirectPackage(coordinates.get("ownerPackage"));
        if (bound == null) throw new IllegalArgumentException("Language model owner package is undeclared");
        var owners = new IdentityHashMap<Class<?>, Package>();
        owners.put(owner, bound);
        var declarations = new IdentityHashMap<Class<?>, org.eclipse.ceylon.model.typechecker.model.Class>();
        for (var entry : nominal.entrySet()) {
            var binary = entry.getKey();
            var fields = entry.getValue();
            var pkg = language.getDirectPackage(fields.get("package"));
            if (pkg == null || binary.getClassLoader() != RegisteredLanguageModel.class.getClassLoader()
                    || !binary.getName().equals(pkg.getNameAsString() + "." + fields.get("name"))
                    || binary.getEnclosingClass() != null)
                throw new IllegalArgumentException("Invalid nominal owner: " + binary.getName());
            declarations.put(binary, declaration(pkg, fields));
            owners.put(binary, pkg);
        }
        graph = new Graph(Collections.unmodifiableMap(owners), coordinates.get("namespace"), provider, language,
                Collections.unmodifiableMap(declarations), new HashMap<>(), Collections.unmodifiableMap(descriptorClasses),
                Collections.unmodifiableMap(descriptorOwners), Collections.unmodifiableMap(mirrors));
    }

    private static void bind(Object model, BinaryDescriptorReader.Holder holder,
            Map<Class<?>, BinaryDescriptorReader.Holder> mirrors, Map<Class<?>, Object> owners,
            Map<Object, Class<?>> classes) {
        mirrors.put(holder.owner(), holder);
        owners.put(holder.owner(), model);
        classes.put(model, holder.owner());
    }

    private static org.eclipse.ceylon.model.typechecker.model.Class declaration(Package pkg, Map<String, String> fields) {
        var unit = unit(pkg, fields.get("source"));
        var declaration = new org.eclipse.ceylon.model.typechecker.model.Class();
        declaration.setName(fields.get("name"));
        declaration.setShared(Boolean.parseBoolean(fields.get("shared")));
        declaration.setFinal(Boolean.parseBoolean(fields.get("final")));
        declaration.setSerializable(Boolean.parseBoolean(fields.get("serializable")));
        if (fields.get("native").equals("header")) declaration.setNativeBackends(Backends.HEADER);
        declaration.setContainer(pkg);
        declaration.setScope(pkg);
        declaration.setUnit(unit);
        var name = fields.get("parameter");
        if (!name.isEmpty()) {
            var parameter = new TypeParameter();
            parameter.setName(name);
            parameter.setCovariant(fields.get("variance").equals("out"));
            parameter.setDeclaration(declaration);
            parameter.setContainer(declaration);
            parameter.setScope(declaration);
            parameter.setUnit(unit);
            declaration.setTypeParameters(List.of(parameter));
        }
        unit.addDeclaration(declaration);
        pkg.addMember(declaration);
        return declaration;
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

    private static Class<?> resolveDescriptor(Object model) {
        return graph.descriptorClasses().get(model);
    }

    private static Object resolveDescriptorOwner(Class<?> holder) {
        return graph.descriptorOwners().get(holder);
    }

    private static AnnotatedMirror resolveDescriptorMirror(Class<?> holder) {
        return graph.descriptorMirrors().get(holder);
    }

    private static Type resolveType(TypeDescriptor descriptor) {
        return graph.resolve(descriptor);
    }

    private static java.lang.Module resolveSystemModule(Class<?> owner) {
        var provider = graph.systemModule();
        return owner.getModule() == provider ? provider : null;
    }

    private static String moduleNamespace() {
        return graph.namespace();
    }
}
