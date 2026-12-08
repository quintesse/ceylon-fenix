import ceylon.language.Character;
import ceylon.language.Singleton;
import java.io.IOException;
import java.lang.classfile.AnnotationElement;
import java.lang.classfile.AnnotationValue;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.attribute.AnnotationDefaultAttribute;
import java.lang.classfile.attribute.RuntimeVisibleAnnotationsAttribute;
import java.lang.constant.ClassDesc;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarFile;
import org.eclipse.ceylon.compiler.java.metadata.Ceylon;
import org.eclipse.ceylon.compiler.java.metadata.Import;
import org.eclipse.ceylon.model.loader.mirror.AnnotatedMirror;
import org.eclipse.ceylon.model.loader.mirror.AnnotationMirror;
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
    private static final String METADATA = "org.eclipse.ceylon.compiler.java.metadata.";
    private static final String DESCRIPTORS = "META-INF/ceylon-fenix/language-descriptors.properties";
    private static final Map<String, Boolean> PACKAGES = Map.of(
            "ceylon.language", true, "ceylon.language.impl", false, "ceylon.language.meta", true,
            "ceylon.language.meta.declaration", true, "ceylon.language.meta.model", true,
            "ceylon.language.serialization", true);

    public static Object verify(Class<?> owner, Class<?> foreign, Path runtime, String hierarchy) throws Exception {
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
        var declarations = nominalUnits(bridge, resolve, owner, foreign, pkg, runtime, hierarchy);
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
        if (module.getJvmMajor() != 0) binary(bridge, module, foreign);
        return module;
    }

    private static void binary(Class<?> bridge, Module module, Class<?> foreign) throws Exception {
        var reverse = method(bridge, "resolveDescriptorOwner", Class.class);
        var mirrorLookup = method(bridge, "resolveDescriptorMirror", Class.class);
        var forward = method(bridge, "resolveDescriptor", Object.class);
        var holder = binaryHolder(bridge, foreign, module, module.getNameAsString() + ".$module_",
                forward, reverse, mirrorLookup, org.eclipse.ceylon.compiler.java.metadata.Module.class);
        var annotation = holder.getAnnotation(org.eclipse.ceylon.compiler.java.metadata.Module.class);
        var binary = (AnnotatedMirror) mirrorLookup.invoke(null, holder);
        var metadata = binary.getAnnotation(METADATA + "Module");
        check(annotation.name().equals(module.getNameAsString()) && annotation.version().equals(module.getVersion())
                && annotation.group().equals(module.getGroupId()) && annotation.artifact().isEmpty()
                && annotation.nativeBackends().length == 0 && annotation.dependencies().length == 1,
                "reflected module identity, group and defaults");
        check(annotation.doc().equals(metadata.getValue("doc")) && annotation.label().equals(metadata.getValue("label"))
                && annotation.license().equals(metadata.getValue("license"))
                && List.of(annotation.by()).equals(metadata.getValue("by")) && metadata.getValue() == null,
                "reflected original module document, label, authors and license");
        var imported = annotation.dependencies()[0];
        var mirrored = (AnnotationMirror) ((List<?>) metadata.getValue("dependencies")).getFirst();
        var dependency = module.getImports().getFirst();
        check(imported.annotationType() == Import.class && imported.name().equals(dependency.getModule().getNameAsString())
                && imported.version().equals(dependency.getModule().getVersion())
                && List.of(imported.nativeBackends()).equals(List.of("jvm"))
                && imported.name().equals(mirrored.getValue("name")) && imported.version().equals(mirrored.getValue("version"))
                && List.of(imported.nativeBackends()).equals(mirrored.getValue("nativeBackends"))
                && imported.namespace().equals(mirrored.getValue("namespace")) && imported.namespace().isEmpty()
                && imported.optional() == dependency.isOptional() && imported.optional() == (boolean) mirrored.getValue("optional")
                && imported.export() == dependency.isExport() && imported.export() == (boolean) mirrored.getValue("export"),
                "reflected nested JVM import and registered definition defaults");
        check(module.getJvmMajor() == holder.getAnnotation(Ceylon.class).major()
                && module.getJvmMinor() == holder.getAnnotation(Ceylon.class).minor(), "graph receives binary JVM version");
        for (var pkg : module.getPackages()) {
            var name = pkg.getNameAsString();
            var packageHolder = binaryHolder(bridge, foreign, pkg, name + ".$package_", forward, reverse, mirrorLookup,
                    org.eclipse.ceylon.compiler.java.metadata.Package.class);
            var reflection = packageHolder.getAnnotation(org.eclipse.ceylon.compiler.java.metadata.Package.class);
            var values = ((AnnotatedMirror) mirrorLookup.invoke(null, packageHolder)).getAnnotation(METADATA + "Package");
            check(packageHolder != holder && reflection.name().equals(name) && reflection.shared() == pkg.isShared()
                    && reflection.doc().equals(values.getValue("doc")) && List.of(reflection.by()).equals(values.getValue("by"))
                    && reflection.license().equals(values.getValue("license")) && reflection.license().isEmpty(),
                    "reflected package identity, sharing, document, authors and license default: " + name);
        }
        check(reverse.invoke(null, bridge) == null && reverse.invoke(null, AnnotatedMirror.class) == null
                && mirrorLookup.invoke(null, Ceylon.class) == null && forward.invoke(null, module.getImports().getFirst().getModule()) == null,
                "unbound support and installed platform model");
    }

    private static Class<?> binaryHolder(Class<?> bridge, Class<?> foreign, Object model, String name, Method forward,
            Method reverse, Method mirrorLookup, Class<? extends java.lang.annotation.Annotation> type) throws Exception {
        var registered = bridge.getClassLoader();
        var holder = (Class<?>) forward.invoke(null, model);
        var mirror = (AnnotatedMirror) mirrorLookup.invoke(null, holder);
        var other = Class.forName(name, false, foreign.getClassLoader());
        var version = holder.getAnnotation(Ceylon.class);
        check(holder == Class.forName(name, false, registered) && holder.getClassLoader() == registered
                && reverse.invoke(null, holder) == model && holder != other && reverse.invoke(null, other) == null
                && mirrorLookup.invoke(null, other) == null && mirror.getName().equals(name)
                && mirror.getAnnotationNames().equals(Set.of(type.getName(), Ceylon.class.getName()))
                && mirror.getAnnotation(Import.class.getName()) == null && holder.getAnnotation(type).annotationType() == type
                && version.major() == 8 && version.minor() == 1
                && Integer.valueOf(version.major()).equals(mirror.getAnnotation(Ceylon.class.getName()).getValue("major"))
                && Integer.valueOf(version.minor()).equals(mirror.getAnnotation(Ceylon.class.getName()).getValue("minor"))
                && AnnotatedMirror.class.getClassLoader() == registered && AnnotationMirror.class.getClassLoader() == registered
                && mirror.getClass().getClassLoader() == registered && type.getClassLoader() == registered,
                "loader-local holder, reflection, mirror and reverse identity: " + name);
        return holder;
    }

    public static void checkMalformed(ClassLoader loader, Path runtime) throws Exception {
        var bytecode = new HashMap<Class<?>, byte[]>();
        byte[] original;
        var paths = new HashMap<String, String>();
        try (var jar = new JarFile(runtime.toFile())) {
            try (var input = jar.getInputStream(jar.getJarEntry(DESCRIPTORS))) {
                original = input.readAllBytes();
            }
            for (var name : PACKAGES.keySet()) {
                paths.put(name, "language/src/" + name.replace('.', '/') + "/package.ceylon");
                addBytecode(bytecode, jar, loader, name + ".$package_");
            }
            paths.put("module", "language/src/ceylon/language/module.ceylon");
            addBytecode(bytecode, jar, loader, "ceylon.language.$module_");
            for (var name : List.of("Ceylon", "Module", "Package", "Import"))
                addBytecode(bytecode, jar, loader, METADATA + name);
        }
        var coordinates = Map.of("name", "ceylon.language", "version", "1.3.4-SNAPSHOT", "group", "org.ceylon-lang",
                "importName", "java.base", "importVersion", "7", "importBackend", "jvm");
        var reader = loader.loadClass("org.eclipse.ceylon.fenix.runtime.model.BinaryDescriptorReader");
        var read = method(reader, "read", Map.class, byte[].class, Map.class, Map.class, Map.class);
        check(read.invoke(null, bytecode, original, coordinates, PACKAGES, paths) != null, "pristine direct binary read");
        var file = ClassFile.of();
        var owner = loader.loadClass("ceylon.language.$module_");
        var dependency = loader.loadClass(METADATA + "Import");
        var wrongDefault = file.transformClass(file.parse(bytecode.get(dependency)),
                ClassTransform.transformingMethods(m -> m.methodName().equalsString("optional"), (builder, element) ->
                        builder.with(element instanceof AnnotationDefaultAttribute
                                ? AnnotationDefaultAttribute.of(AnnotationValue.ofBoolean(true)) : element)));
        var noDefault = file.transformClass(file.parse(bytecode.get(dependency)),
                ClassTransform.transformingMethods(m -> m.methodName().equalsString("optional"), (builder, element) -> {
                    if (!(element instanceof AnnotationDefaultAttribute)) builder.with(element);
                }));
        var changes = Map.of(
                "module facts", Map.entry(dependency, wrongDefault),
                "Import.optional missing value", Map.entry(dependency, noDefault),
                "ceylon.language.$module_", Map.entry(owner, bytecode.get(loader.loadClass("ceylon.language.impl.$package_"))),
                "wrong value type", Map.entry(owner, changeModule(bytecode.get(owner), "dependencies",
                        AnnotationElement.ofArray("dependencies", AnnotationValue.ofAnnotation(java.lang.classfile.Annotation.of(
                                ClassDesc.of(METADATA + "Import"), AnnotationElement.ofInt("version", 7)))), false)),
                "duplicate element", Map.entry(owner, changeModule(bytecode.get(owner), "name",
                        AnnotationElement.ofString("name", "other"), true)),
                "Module.name missing value", Map.entry(owner, changeModule(bytecode.get(owner), "name", null, false)));
        for (var change : changes.entrySet()) {
            var different = new HashMap<>(bytecode);
            different.put(change.getValue().getKey(), change.getValue().getValue());
            try {
                read.invoke(null, different, original, coordinates, PACKAGES, paths);
                throw new AssertionError("invalid classfile facts accepted: " + change.getKey());
            } catch (InvocationTargetException expected) {
                check(expected.getCause() instanceof IOException && expected.getCause().getMessage().contains(change.getKey()),
                        "reader-specific rejection: " + expected.getCause());
            }
        }
    }

    private static byte[] changeModule(byte[] bytes, String name, AnnotationElement value, boolean duplicate) {
        var file = ClassFile.of();
        return file.transformClass(file.parse(bytes), (builder, element) -> {
            if (element instanceof RuntimeVisibleAnnotationsAttribute attr) {
                builder.with(RuntimeVisibleAnnotationsAttribute.of(attr.annotations().stream().map(annotation -> {
                    if (!annotation.className().equalsString("Lorg/eclipse/ceylon/compiler/java/metadata/Module;"))
                        return annotation;
                    var elements = new ArrayList<>(annotation.elements());
                    if (!duplicate) elements.removeIf(item -> item.name().equalsString(name));
                    if (value != null) elements.add(value);
                    return java.lang.classfile.Annotation.of(annotation.className(), elements);
                }).toList()));
            } else builder.with(element);
        });
    }

    private static void addBytecode(Map<Class<?>, byte[]> bytecode, JarFile jar, ClassLoader loader, String name)
            throws Exception {
        var entry = jar.getJarEntry(name.replace('.', '/') + ".class");
        try (var input = jar.getInputStream(entry)) {
            bytecode.put(loader.loadClass(name), input.readAllBytes());
        }
    }

    private static List<Unit> nominalUnits(Class<?> bridge, Method resolvePackage, Class<?> string, Class<?> foreign, Package pkg,
            Path runtime, String hierarchy) throws Exception {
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
        var units = new ArrayList<>(List.of(character.getUnit(), list.getUnit()));
        if (java.util.Arrays.stream(bridge.getDeclaredMethods()).anyMatch(method -> method.getName().equals("physicalClass"))) {
            var top = parameter.getExtendedType();
            check(top != null && top.isAnything() && top.getDeclaration() == pkg.getDirectMember("Anything", null, false)
                    && parameter.getSatisfiedTypes().isEmpty(), "checked implicit Anything separate from explicit bounds");
            var source = top.getDeclaration().getUnit();
            verifyUnit(source, pkg, "language/src/ceylon/language/Anything.ceylon");
            check(source.getDeclarations().stream().anyMatch(member -> member == top.getDeclaration()),
                    "implicit bound uses its authenticated source unit");
            units.add(source);
        }
        if (pkg.getDirectMember("Iterator", null, false) instanceof org.eclipse.ceylon.model.typechecker.model.Interface face) {
            var value = (org.eclipse.ceylon.model.typechecker.model.Value) pkg.getDirectMember("emptyIterator", null, false);
            var anonymous = value.getType().getDeclaration();
            var interfaceUnit = face.getUnit();
            var objectUnit = value.getUnit();
            verifyUnit(interfaceUnit, pkg, "language/src/ceylon/language/Iterator.ceylon");
            verifyUnit(objectUnit, pkg, "language/src/ceylon/language/Empty.ceylon");
            check(interfaceUnit.getDeclarations().stream().anyMatch(member -> member == face)
                    && anonymous.isAnonymous() && anonymous.getUnit() == objectUnit
                    && objectUnit.getDeclarations().stream().anyMatch(member -> member == value)
                    && objectUnit.getDeclarations().stream().anyMatch(member -> member == anonymous),
                    "checked registered interface and object source identity");
            units.addAll(List.of(interfaceUnit, objectUnit));
        }
        for (var line : hierarchy.lines().skip(1).toList()) {
            var row = line.split("\t", -1);
            if (!row[0].equals("type")) continue;
            var declared = pkg.getDirectMember(row[1], null, false);
            var source = declared.getUnit();
            verifyUnit(source, pkg, row[3]);
            check(declared.getScope() == pkg && source.getDeclarations().stream().anyMatch(model -> model == declared),
                    "authenticated hierarchy unit owns " + row[1]);
            if (units.stream().noneMatch(unit -> unit == source)) units.add(source);
        }
        return units;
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
