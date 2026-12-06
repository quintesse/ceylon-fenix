package org.eclipse.ceylon.fenix.interop;

import java.io.*;
import java.lang.classfile.*;
import java.lang.classfile.attribute.*;
import java.lang.module.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;

/** Local artifact facts, read without loading user classes or resolving dependencies. */
public record ArtifactMetadata(List<JavaDependencyInputs.ModuleIdentity> identities,
                               List<JavaDependencyInputs.ModuleIdentity> ceylonModules,
                               ModuleDescriptor descriptor, List<Requirement> requirements) {
    public record Requirement(String name, String version, boolean shared, boolean optional) {}
    public ArtifactMetadata {
        identities = List.copyOf(identities); ceylonModules = List.copyOf(ceylonModules);
        requirements = List.copyOf(requirements);
    }
    public static String normalize(String name) {
        return name.startsWith("maven:") ? name.substring(6) : name;
    }
    static ArtifactMetadata read(Path root, JavaDependencyInputs.ModuleIdentity supplied) throws IOException {
        var files = new TreeMap<String, byte[]>();
        if (Files.isDirectory(root)) {
            try (var walk = Files.walk(root)) {
                for (var file : walk.filter(Files::isRegularFile).sorted().toList()) {
                    String name = root.relativize(file).toString().replace('\\', '/');
                    if (interesting(name)) files.put(name, Files.readAllBytes(file));
                }
            }
        } else try (var jar = new JarFile(root.toFile(), false)) {
            for (var entry : jar.stream().filter(e -> interesting(e.getName())).toList())
                try (var in = jar.getInputStream(entry)) { files.put(entry.getName(), in.readAllBytes()); }
        }
        var identities = new LinkedHashSet<JavaDependencyInputs.ModuleIdentity>();
        var ceylon = new ArrayList<JavaDependencyInputs.ModuleIdentity>();
        var requirements = new ArrayList<Requirement>();
        try {
            for (var entry : files.entrySet()) if (entry.getKey().endsWith("module_.class")) {
                var model = ClassFile.of().parse(entry.getValue());
                for (var attribute : model.attributes()) {
                    List<Annotation> annotations = attribute instanceof RuntimeVisibleAnnotationsAttribute a ? a.annotations()
                            : attribute instanceof RuntimeInvisibleAnnotationsAttribute a ? a.annotations() : List.of();
                    for (var annotation : annotations)
                        if (annotation.classSymbol().descriptorString().equals("Lorg/eclipse/ceylon/compiler/java/metadata/Module;")) {
                            String name = string(annotation, "name"), version = string(annotation, "version");
                            if (name != null && version != null) ceylon.add(new JavaDependencyInputs.ModuleIdentity(name, version));
                        }
                }
            }
            identities.addAll(ceylon);
            if (supplied != null) identities.add(new JavaDependencyInputs.ModuleIdentity(normalize(supplied.name()), supplied.version()));
            for (var entry : files.entrySet()) if (entry.getKey().endsWith("/pom.properties")) {
                var properties = new Properties();
                properties.load(new ByteArrayInputStream(entry.getValue()));
                String group = properties.getProperty("groupId"), artifact = properties.getProperty("artifactId");
                if (group != null && artifact != null)
                    identities.add(new JavaDependencyInputs.ModuleIdentity(group + ":" + artifact, properties.getProperty("version", "unversioned")));
            }
            ModuleDescriptor descriptor = null;
            if (files.containsKey("module-info.class")) descriptor = ModuleDescriptor.read(new ByteArrayInputStream(files.get("module-info.class")));
            else if (Files.isRegularFile(root)) {
                try { descriptor = ModuleFinder.of(root).findAll().iterator().next().descriptor(); }
                catch (FindException | NoSuchElementException invalidAutomaticName) {
                    // A valid classpath artifact can lack a usable automatic Java module name.
                }
            }
            if (descriptor != null) {
                String version = descriptor.rawVersion().orElseGet(() -> identities.stream()
                        .filter(i -> !ceylon.contains(i)).map(JavaDependencyInputs.ModuleIdentity::version).findFirst().orElse("unversioned"));
                identities.add(new JavaDependencyInputs.ModuleIdentity(descriptor.name(), version));
                if (!descriptor.isAutomatic()) for (var required : descriptor.requires())
                    requirements.add(new Requirement(required.name(), required.compiledVersion().map(Object::toString).orElse(null),
                            required.modifiers().contains(ModuleDescriptor.Requires.Modifier.TRANSITIVE),
                            required.modifiers().contains(ModuleDescriptor.Requires.Modifier.STATIC)));
            }
            if (descriptor == null || descriptor.isAutomatic())
                for (var entry : files.entrySet()) if (entry.getKey().endsWith("/pom.xml")) readPom(entry.getValue(), requirements);
            return new ArtifactMetadata(List.copyOf(identities), ceylon, descriptor, requirements);
        } catch (IllegalArgumentException | InvalidModuleDescriptorException e) {
            throw PreparedJavaDependencies.error(root.toString(), "Invalid artifact metadata: " + e.getMessage());
        }
    }
    private static boolean interesting(String name) {
        return name.endsWith("module_.class") || name.equals("module-info.class")
                || name.startsWith("META-INF/maven/") && (name.endsWith("/pom.properties") || name.endsWith("/pom.xml"));
    }
    private static String string(Annotation annotation, String name) {
        for (var element : annotation.elements())
            if (element.name().stringValue().equals(name) && element.value() instanceof AnnotationValue.OfString value)
                return value.stringValue();
        return null;
    }
    private static void readPom(byte[] bytes, List<Requirement> requirements) throws IOException {
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            var project = factory.newDocumentBuilder().parse(new ByteArrayInputStream(bytes)).getDocumentElement();
            var properties = new HashMap<String, String>();
            Element declared = child(project, "properties");
            if (declared != null) for (var node = declared.getFirstChild(); node != null; node = node.getNextSibling())
                if (node instanceof Element element) properties.put(element.getTagName(), element.getTextContent().trim());
            for (String key : List.of("groupId", "artifactId", "version")) {
                String value = text(project, key);
                if (value == null && child(project, "parent") != null) value = text(child(project, "parent"), key);
                if (value != null) { properties.put("project." + key, value); properties.put("pom." + key, value); }
            }
            Element dependencies = child(project, "dependencies");
            if (dependencies == null) return;
            for (var node = dependencies.getFirstChild(); node != null; node = node.getNextSibling())
                if (node instanceof Element dependency && dependency.getTagName().equals("dependency")) {
                    String scope = resolve(text(dependency, "scope"), properties);
                    if (Set.of("test", "provided", "system", "import").contains(scope == null ? "" : scope)) continue;
                    String group = resolve(text(dependency, "groupId"), properties), artifact = resolve(text(dependency, "artifactId"), properties);
                    if (group != null && artifact != null && !group.contains("${") && !artifact.contains("${"))
                        requirements.add(new Requirement(group + ":" + artifact, resolve(text(dependency, "version"), properties),
                                false, "true".equals(resolve(text(dependency, "optional"), properties))));
                }
        } catch (Exception e) { throw new IOException("Cannot read local pom metadata: " + e.getMessage(), e); }
    }
    private static String resolve(String value, Map<String, String> properties) {
        if (value != null) for (int i = 0; i < properties.size() + 1; i++) {
            String previous = value;
            for (var property : properties.entrySet()) value = value.replace("${" + property.getKey() + "}", property.getValue());
            if (value.equals(previous)) break;
        }
        return value;
    }
    private static Element child(Element parent, String name) {
        for (var node = parent.getFirstChild(); node != null; node = node.getNextSibling())
            if (node instanceof Element element && element.getTagName().equals(name)) return element;
        return null;
    }
    private static String text(Element parent, String name) {
        var element = child(parent, name); return element == null ? null : element.getTextContent().trim();
    }
}
