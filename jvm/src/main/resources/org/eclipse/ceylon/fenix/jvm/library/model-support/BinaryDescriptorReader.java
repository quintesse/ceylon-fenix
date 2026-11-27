package org.eclipse.ceylon.fenix.runtime.model;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.classfile.AnnotationValue;
import java.lang.classfile.Attributes;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.reflect.AccessFlag;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.eclipse.ceylon.model.loader.mirror.AnnotatedMirror;
import org.eclipse.ceylon.model.loader.mirror.AnnotationMirror;

/** Decodes the registered compiler metadata without loading or reflecting on its annotation classes. */
final class BinaryDescriptorReader {
    private static final String METADATA = "org.eclipse.ceylon.compiler.java.metadata.";
    private static final String CEYLON = METADATA + "Ceylon";
    private static final String MODULE = METADATA + "Module";
    private static final String PACKAGE = METADATA + "Package";
    private static final String IMPORT = METADATA + "Import";
    private static final Set<String> DEFINITIONS = Set.of(CEYLON, MODULE, PACKAGE, IMPORT);

    record Values(Map<String, Object> elements) implements AnnotationMirror {
        @Override public Object getValue(String field) { return elements.get(field); }
        @Override public Object getValue() { return getValue("value"); }
    }

    record Holder(Class<?> owner, Map<String, Values> annotations) implements AnnotatedMirror {
        @Override public String getName() { return owner.getName(); }
        @Override public AnnotationMirror getAnnotation(String name) { return annotations.get(name); }
        @Override public Set<String> getAnnotationNames() { return annotations.keySet(); }
    }

    record Facts(Holder module, Map<String, Holder> packages, Values metadata, Values dependency, Values version) {}

    static Facts read(Map<Class<?>, byte[]> bytes, byte[] original, Map<String, String> coordinates,
            Map<String, Boolean> visibility, Map<String, String> paths) throws IOException {
        var properties = new Properties();
        try (var input = new InputStreamReader(new ByteArrayInputStream(original), StandardCharsets.UTF_8)) {
            properties.load(input);
        }
        var definitions = new HashMap<String, ClassModel>();
        var classes = new HashMap<Class<?>, ClassModel>();
        for (var input : bytes.entrySet()) {
            var owner = input.getKey();
            var model = ClassFile.of().parse(input.getValue());
            require(owner.getClassLoader() == BinaryDescriptorReader.class.getClassLoader()
                    && model.thisClass().asInternalName().equals(owner.getName().replace('.', '/')), owner.getName());
            if (DEFINITIONS.contains(owner.getName())) {
                require(model.flags().has(AccessFlag.ANNOTATION), owner.getName());
                definitions.put(owner.getName(), model);
            } else {
                classes.put(owner, model);
            }
        }
        require(definitions.keySet().equals(DEFINITIONS) && classes.size() == visibility.size() + 1, "inventory");
        var moduleName = coordinates.get("name");
        var module = holder(classes, definitions, moduleName, "module", MODULE, paths.get("module"));
        var version = module.annotations().get(CEYLON);
        var metadata = module.annotations().get(MODULE);
        var dependency = new Values(Map.of("name", coordinates.get("importName"), "version", coordinates.get("importVersion"),
                "nativeBackends", List.of(coordinates.get("importBackend")), "namespace", "", "optional", false, "export", false));
        require(metadata.elements().equals(Map.of("name", moduleName, "version", coordinates.get("version"),
                "group", coordinates.get("group"), "doc", value(properties, "module", "doc"),
                "label", value(properties, "module", "label"), "by", array(properties, "module", "by"),
                "license", value(properties, "module", "license"), "dependencies", List.of(dependency),
                "artifact", "", "nativeBackends", List.of())), "module facts");
        var packages = new HashMap<String, Holder>();
        for (int i = 0; i < visibility.size(); i++) {
            var key = "package." + i;
            var name = properties.getProperty(key + ".name");
            require(visibility.containsKey(name), key);
            var pkg = holder(classes, definitions, name, "package", PACKAGE, paths.get(name));
            require(pkg.annotations().get(PACKAGE).elements().equals(Map.of(
                    "name", name, "shared", visibility.get(name), "doc", value(properties, key, "doc"),
                    "by", array(properties, key, "by"), "license", "")), key);
            packages.put(name, pkg);
        }
        require(classes.isEmpty() && packages.keySet().equals(visibility.keySet()), "unused holders");
        var decodedImport = (Values) ((List<?>) metadata.getValue("dependencies")).getFirst();
        return new Facts(module, Map.copyOf(packages), metadata, decodedImport, version);
    }

    private static Holder holder(Map<Class<?>, ClassModel> classes, Map<String, ClassModel> definitions,
            String name, String role, String annotation, String path) throws IOException {
        var simpleName = "$" + role + "_";
        var binary = name + "." + simpleName;
        var owner = classes.keySet().stream().filter(type -> type.getName().equals(binary)).findFirst()
                .orElseThrow(() -> malformed(binary));
        var model = classes.remove(owner);
        var sourcePath = "language/src/" + name.replace('.', '/') + "/" + role + ".ceylon";
        require(sourcePath.equals(path)
                && model.findAttribute(Attributes.sourceFile()).orElseThrow(() -> malformed(binary))
                        .sourceFile().equalsString(simpleName + ".java"), binary + " source");
        require(model.flags().has(AccessFlag.FINAL) && !model.flags().has(AccessFlag.PUBLIC)
                && !model.flags().has(AccessFlag.INTERFACE) && model.fields().isEmpty() && model.methods().size() == 1,
                binary + " shape");
        var constructor = model.methods().getFirst();
        require(constructor.methodName().equalsString("<init>") && constructor.methodType().equalsString("()V")
                && constructor.flags().has(AccessFlag.PRIVATE), binary + " constructor");
        var values = new HashMap<String, Values>();
        for (var entry : model.findAttribute(Attributes.runtimeVisibleAnnotations())
                .orElseThrow(() -> malformed(binary + " annotations")).annotations()) {
            var descriptor = entry.className().stringValue();
            var type = Set.of(CEYLON, annotation).stream().filter(candidate -> descriptor.equals(descriptor(candidate)))
                    .findFirst().orElseThrow(() -> malformed(binary + " annotation " + descriptor));
            require(values.putIfAbsent(type, decode(entry, type, definitions)) == null, type + " duplicate");
        }
        require(values.keySet().equals(Set.of(CEYLON, annotation))
                && values.get(CEYLON).elements().equals(Map.of("major", 8, "minor", 1)), binary + " metadata");
        return new Holder(owner, Map.copyOf(values));
    }

    private static Values decode(java.lang.classfile.Annotation annotation, String type, Map<String, ClassModel> definitions)
            throws IOException {
        var definition = definitions.get(type);
        require(definition != null && annotation.className().equalsString(descriptor(type)), type);
        var explicit = new HashMap<String, AnnotationValue>();
        for (var element : annotation.elements())
            require(explicit.putIfAbsent(element.name().stringValue(), element.value()) == null, type + " duplicate element");
        var result = new HashMap<String, Object>();
        for (var method : definition.methods()) {
            var name = method.methodName().stringValue();
            var signature = method.methodType().stringValue();
            require(signature.startsWith("()"), type + "." + name);
            var value = explicit.remove(name);
            if (value == null) value = method.findAttribute(Attributes.annotationDefault())
                    .orElseThrow(() -> malformed(type + "." + name + " missing value")).defaultValue();
            require(result.putIfAbsent(name, decodeValue(value, signature.substring(2), definitions)) == null,
                    type + "." + name + " duplicate definition");
        }
        require(explicit.isEmpty(), type + " unexpected element");
        return new Values(Map.copyOf(result));
    }

    private static Object decodeValue(AnnotationValue value, String type, Map<String, ClassModel> definitions)
            throws IOException {
        if ((type.equals("[Ljava/lang/String;") || type.equals("[" + descriptor(IMPORT)))
                && value instanceof AnnotationValue.OfArray array) {
            var result = new ArrayList<>();
            for (var item : array.values()) result.add(decodeValue(item, type.substring(1), definitions));
            return List.copyOf(result);
        }
        if (type.equals("Ljava/lang/String;") && value instanceof AnnotationValue.OfString string) return string.stringValue();
        if (type.equals("I") && value instanceof AnnotationValue.OfInt integer) return integer.intValue();
        if (type.equals("Z") && value instanceof AnnotationValue.OfBoolean bool) {
            var raw = bool.constant().intValue();
            require(raw == 0 || raw == 1, "non-boolean constant");
            return bool.booleanValue();
        }
        if (type.equals(descriptor(IMPORT)) && value instanceof AnnotationValue.OfAnnotation nested)
            return decode(nested.annotation(), IMPORT, definitions);
        throw malformed("wrong value type for " + type);
    }

    private static String descriptor(String name) { return "L" + name.replace('.', '/') + ";"; }

    private static String value(Properties properties, String owner, String name) {
        return properties.getProperty(owner + ".annotation." + name + ".0", "");
    }

    private static List<String> array(Properties properties, String owner, String name) {
        var key = owner + ".annotation." + name;
        var count = Integer.parseInt(properties.getProperty(key + ".count", "0"));
        var result = new ArrayList<String>(count);
        for (int i = 0; i < count; i++) result.add(properties.getProperty(key + "." + i));
        return List.copyOf(result);
    }

    private static void require(boolean condition, String detail) throws IOException {
        if (!condition) throw malformed(detail);
    }

    private static IOException malformed(String detail) {
        return new IOException("Invalid binary language descriptor: " + detail);
    }
}
