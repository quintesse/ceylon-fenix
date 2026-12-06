package org.eclipse.ceylon.fenix.interop;

import java.io.*;
import java.lang.classfile.*;
import java.lang.classfile.attribute.*;
import java.lang.module.ModuleFinder;
import java.nio.ByteBuffer;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.jar.*;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;

/** Internal compiler bridge: physical facts only, never a reusable semantic graph. */
public final class PreparedJavaDependencies {
    record Entry(String binaryName, String origin, String fingerprint, Map<String, Integer> methods,
                 Map<String, Integer> fields, List<String> accessibleNestedTypes,
                 boolean annotated, Set<String> annotatedMethods, Path root) {}
    private final List<Path> roots;
    private final Map<Path, JavaDependencyInputs.ModuleIdentity> modules;
    private final Map<Path, ArtifactMetadata> artifacts;
    final Map<String, Entry> entries;
    private final Set<String> packages;
    private final Map<Path, String> jarFingerprints;
    private PreparedJavaDependencies(List<Path> roots, Map<String, Entry> entries, Map<Path, String> jarFingerprints,
                                     Map<Path, JavaDependencyInputs.ModuleIdentity> modules, Map<Path, ArtifactMetadata> artifacts) {
        this.artifacts = Map.copyOf(artifacts);
        this.modules = Map.copyOf(modules);
        this.jarFingerprints = Map.copyOf(jarFingerprints);
        this.roots = List.copyOf(roots); this.entries = Map.copyOf(entries);
        var names = new TreeSet<String>();
        entries.keySet().forEach(n -> names.add(packageName(n))); packages = Set.copyOf(names);
    }
    public Map<Path, ArtifactMetadata> artifacts() { return artifacts; }
    public List<Path> classPath() { return roots; }
    public Map<Path, JavaDependencyInputs.ModuleIdentity> modules() { return modules; }
    public Set<String> binaryNames() { return entries.keySet(); }
    public Path classPathRoot(String binaryName) {
        var entry = entries.get(binaryName);
        if (entry == null) return null;
        return entry.root();
    }
    /** Read indexed bytes only, retaining the physical input fingerprint check. */
    public byte[] classBytes(String binaryName) throws IOException {
        var entry = entries.get(binaryName);
        if (entry == null) return null;
        {
            var root = entry.root();
            String relative = binaryName.replace('.', '/') + ".class";
            byte[] bytes;
            if (Files.isDirectory(root)) bytes = Files.readAllBytes(root.resolve(relative));
            else try (var jar = new JarFile(root.toFile(), false); var stream = jar.getInputStream(jar.getJarEntry(relative))) {
                bytes = stream.readAllBytes();
            }
            if (!hash(bytes).equals(entry.fingerprint())) throw error(entry.origin(), "Dependency inputs changed during model loading");
            return bytes;
        }
    }
    /** Compiler preflight against every indexed entry, including unimported implementation helpers. */
    public void rejectBinaryCollision(String generatedBinaryName) throws DependencyInputException {
        rejectBinaryCollision(generatedBinaryName, "generated application binary");
    }
    public void rejectBinaryCollision(String binaryName, String owner) throws DependencyInputException {
        var collision = entries.get(binaryName);
        if (collision != null) throw error(collision.origin(), "Dependency binary name " + binaryName
                + " collides with " + owner);
    }
    Set<String> packages() { return packages; }
    static String packageName(String name) { int i = name.lastIndexOf('.'); return i < 0 ? "" : name.substring(0, i); }
    public static PreparedJavaDependencies prepare(JavaDependencyInputs inputs, List<SourceUnit> sources) throws IOException {
        Objects.requireNonNull(inputs);
        var roots = new ArrayList<Path>();
        var modules = new HashMap<Path, JavaDependencyInputs.ModuleIdentity>();
        var entries = new TreeMap<String, Entry>();
        var artifacts = new LinkedHashMap<Path, ArtifactMetadata>();
        var jarFingerprints = new HashMap<Path, String>();
        for (var supplied : inputs.classPath()) {
            Path root;
            try { root = supplied.toRealPath(); }
            catch (IOException e) { throw error(supplied.toString(), "Cannot resolve dependency: " + e); }
            for (var previous : roots) {
                if (Files.isSameFile(previous, root) || (Files.isDirectory(previous) && Files.isDirectory(root)
                        && (root.startsWith(previous) || previous.startsWith(root))))
                    throw error(supplied + " -> " + root, "Duplicate or overlapping dependency roots: " + previous);
            }
            roots.add(root);
            if (inputs.modules().containsKey(supplied)) modules.put(root, inputs.modules().get(supplied));
            try {
                if (Files.isDirectory(root)) {
                    try (var walk = Files.walk(root)) {
                        for (var file : walk.sorted().toList()) {
                            if (!file.equals(root) && (Files.isSymbolicLink(file)
                                    || !file.toRealPath().equals(file.toAbsolutePath().normalize())))
                                throw error(file.toString(), "Symlink/reparse entry beneath dependency root " + root);
                            if (Files.isRegularFile(file) && file.toString().endsWith(".class"))
                                add(entries, root, root.relativize(file).toString().replace('\\', '/'), Files.readAllBytes(file));
                        }
                    }
                } else {
                    if (!Files.isRegularFile(root) || !root.toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                        throw error(supplied + " -> " + root, "Expected class directory or ordinary .jar");
                    jarFingerprints.put(root, hash(Files.readAllBytes(root)));
                    try (var jar = new JarFile(root.toFile(), false)) {
                        var manifest = jar.getManifest();
                        if (manifest != null) {
                            var attrs = manifest.getMainAttributes();
                            String linked = attrs.getValue("Class-Path");
                            if (linked != null && !linked.isEmpty()) throw error(root.toString(),
                                    "JAR manifest Class-Path is unsupported; supply a JAR without this attribute and list dependency roots explicitly");
                            if ("true".equalsIgnoreCase(attrs.getValue("Multi-Release")))
                                throw error(root.toString(), "Multi-release JAR is unsupported");
                        }
                        var seen = new HashSet<String>();
                        for (var entry : jar.stream().sorted(Comparator.comparing(JarEntry::getName)).toList()) {
                            if (!seen.add(entry.getName())) throw error(root + "!" + entry.getName(), "Duplicate ZIP entry");
                            if (entry.getName().startsWith("META-INF/versions/"))
                                throw error(root + "!" + entry.getName(), "Multi-release layout is unsupported");
                            if (entry.getName().endsWith(".class")) try (var stream = jar.getInputStream(entry)) {
                                add(entries, root, entry.getName(), stream.readAllBytes());
                            }
                        }
                    }
                }
                artifacts.put(root, ArtifactMetadata.read(root, modules.get(root)));
            } catch (DependencyInputException e) { throw e; }
            catch (IOException | UncheckedIOException e) { throw error(supplied + " -> " + root, "Cannot read dependency: " + e); }
        }
        var owners = new HashMap<JavaDependencyInputs.ModuleIdentity, Path>();
        for (var root : roots) for (var identity : artifacts.get(root).identities()) {
            var previous = owners.putIfAbsent(identity, root);
            if (previous != null && !previous.equals(root))
                throw error(root.toString(), "Ambiguous explicit artifact identity " + identity.name() + "/" + identity.version() + " in " + previous);
        }
        return new PreparedJavaDependencies(roots, entries, jarFingerprints, modules, artifacts);
    }
    public void recheck() throws IOException {
        PreparedJavaDependencies now;
        try { now = prepare(new JavaDependencyInputs(roots, modules), List.of()); }
        catch (DependencyInputException e) { throw error(roots.toString(), "Dependency inputs changed or became unreadable: " + e.getMessage()); }
        if (!entries.equals(now.entries) || !jarFingerprints.equals(now.jarFingerprints) || !artifacts.equals(now.artifacts)) throw error(roots.toString(), "Dependency inputs changed during compilation");
    }
    static DependencyInputException error(String origin, String text) { return new DependencyInputException(origin, text); }
    private static void add(Map<String, Entry> entries, Path root, String path, byte[] bytes) throws IOException {
        String origin = root + "!" + path;
        if (path.equals("module-info.class")) {
            try { java.lang.module.ModuleDescriptor.read(new ByteArrayInputStream(bytes)); }
            catch (RuntimeException e) { throw error(origin, "Invalid module descriptor: " + e.getMessage()); }
            return;
        }
        if (bytes.length < 10 || ByteBuffer.wrap(bytes).getInt() != 0xCAFEBABE) throw error(origin, "Invalid classfile header");
        int minor = Short.toUnsignedInt(ByteBuffer.wrap(bytes).getShort(4));
        int major = Short.toUnsignedInt(ByteBuffer.wrap(bytes).getShort(6));
        if (major < 45 || major > 69 || minor == 65535 || (major >= 56 && minor != 0))
            throw error(origin, "Unsupported classfile version " + major + "." + minor + " (release 25)");
        try {
            var model = ClassFile.of().parse(bytes);
            model.thisClass().asSymbol();
            String internal = model.thisClass().asInternalName();
            if (!path.equals(internal + ".class")) throw error(origin, "Class internal name/path mismatch: " + internal);
            String name = internal.replace('/', '.'); String pkg = packageName(name);
            var reserved = new HashSet<String>();
            org.eclipse.ceylon.model.typechecker.util.JdkModules.platform().values().forEach(m -> reserved.addAll(m.packages()));
            if (pkg.equals("java") || pkg.startsWith("java.") || reserved.contains(pkg)
                    || pkg.equals("ceylon.language") || pkg.startsWith("ceylon.language."))
                throw error(origin, "Reserved binary package: " + pkg);
            inspect(model, origin);
            model.superclass().ifPresent(c -> c.asInternalName()); model.interfaces().forEach(c -> c.asInternalName());
            var methods = new TreeMap<String, Integer>();
            for (var method : model.methods()) {
                method.methodTypeSymbol();
                methods.put(method.methodName().stringValue() + method.methodType().stringValue(), method.flags().flagsMask());
            }
            var fields = new TreeMap<String, Integer>();
            for (var field : model.fields()) {
                field.fieldTypeSymbol(); fields.put(field.fieldName().stringValue() + ":" + field.fieldType().stringValue(), field.flags().flagsMask());
            }
            var nestedTypes = new ArrayList<String>();
            for (var attribute : model.attributes()) if (attribute instanceof InnerClassesAttribute a)
                for (var nested : a.classes()) if ((nested.flagsMask() & (1 | 4)) != 0
                        && nested.outerClass().map(c -> c.asInternalName().equals(internal)).orElse(false))
                    nestedTypes.add(nested.innerClass().asInternalName().replace('/', '.'));
            boolean annotated = annotated(model.attributes());
            var annotatedMethods = new TreeSet<String>();
            for (var method : model.methods()) if (annotated(method.attributes()))
                annotatedMethods.add(method.methodName().stringValue() + method.methodType().stringValue());
            String fingerprint = hash(bytes);
            var previous = entries.putIfAbsent(name, new Entry(name, origin, fingerprint, Map.copyOf(methods), Map.copyOf(fields), List.copyOf(nestedTypes), annotated, Set.copyOf(annotatedMethods), root));
            if (previous != null) throw error(origin, "Duplicate binary name " + name + " in " + previous.origin() + " and " + origin);
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) { throw error(origin, "Invalid classfile: " + e); }
    }
    // Raw presence only: annotation implementation classes are never resolved or loaded.
    // Code attributes/private implementation annotations are deliberately outside this gate.
    private static boolean annotated(List<Attribute<?>> attributes) {
        for (var a : attributes) {
            if (a instanceof RuntimeVisibleAnnotationsAttribute v && !v.annotations().isEmpty()) return true;
            if (a instanceof RuntimeInvisibleAnnotationsAttribute v && !v.annotations().isEmpty()) return true;
            if (a instanceof RuntimeVisibleTypeAnnotationsAttribute v && !v.annotations().isEmpty()) return true;
            if (a instanceof RuntimeInvisibleTypeAnnotationsAttribute v && !v.annotations().isEmpty()) return true;
            if (a instanceof RuntimeVisibleParameterAnnotationsAttribute v && v.parameterAnnotations().stream().anyMatch(l -> !l.isEmpty())) return true;
            if (a instanceof RuntimeInvisibleParameterAnnotationsAttribute v && v.parameterAnnotations().stream().anyMatch(l -> !l.isEmpty())) return true;
        }
        return false;
    }
    private static String hash(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (NoSuchAlgorithmException e) { throw new AssertionError(e); }
    }
    private static void inspect(CompoundElement<?> model, String origin) throws IOException {
        for (var element : model) {
            if (element instanceof SignatureAttribute signature) {
                if (model instanceof ClassModel) signature.asClassSignature();
                else if (model instanceof MethodModel) signature.asMethodSignature();
                else signature.asTypeSignature();
            }
            inspectElement(element, origin);
        }
    }
    private static void inspectElement(ClassFileElement element, String origin) throws IOException {
            if (element instanceof RuntimeVisibleAnnotationsAttribute a) annotations(a.annotations(), origin);
            if (element instanceof RuntimeInvisibleAnnotationsAttribute a) annotations(a.annotations(), origin);
            if (element instanceof RuntimeVisibleParameterAnnotationsAttribute a)
                for (var list : a.parameterAnnotations()) annotations(list, origin);
            if (element instanceof RuntimeInvisibleParameterAnnotationsAttribute a)
                for (var list : a.parameterAnnotations()) annotations(list, origin);
            if (element instanceof RuntimeVisibleTypeAnnotationsAttribute a)
                annotations(a.annotations().stream().map(TypeAnnotation::annotation).toList(), origin);
            if (element instanceof RuntimeInvisibleTypeAnnotationsAttribute a)
                annotations(a.annotations().stream().map(TypeAnnotation::annotation).toList(), origin);
            if (element instanceof RecordAttribute record) for (var component : record.components()) {
                component.descriptorSymbol();
                for (var attribute : component.attributes()) {
                    if (attribute instanceof SignatureAttribute signature) signature.asTypeSignature();
                    inspectElement(attribute, origin);
                }
            }
            if (element instanceof AnnotationDefaultAttribute a) annotationValue(a.defaultValue(), origin);
            if (element instanceof PermittedSubclassesAttribute p) p.permittedSubclasses().forEach(c -> c.asSymbol());
            if (element instanceof NestHostAttribute n) n.nestHost().asSymbol();
            if (element instanceof NestMembersAttribute n) n.nestMembers().forEach(c -> c.asSymbol());
            if (element instanceof EnclosingMethodAttribute e) { e.enclosingClass().asSymbol(); e.enclosingMethodTypeSymbol(); }
            if (element instanceof MethodParametersAttribute p) p.parameters().forEach(v -> { v.name().ifPresent(n -> n.stringValue()); v.flagsMask(); });
            if (element instanceof ExceptionsAttribute exceptions) exceptions.exceptions().forEach(e -> e.asInternalName());
            if (element instanceof InnerClassesAttribute classes) classes.classes().forEach(c -> c.innerClass().asInternalName());
            if (element instanceof CompoundElement<?> child) inspect(child, origin);
    }
    private static void annotationValue(AnnotationValue value, String origin) throws IOException {
        if (value instanceof AnnotationValue.OfAnnotation a) annotations(List.of(a.annotation()), origin);
        else if (value instanceof AnnotationValue.OfArray a) for (var child : a.values()) annotationValue(child, origin);
        else value.toString();
    }
    private static void annotations(List<Annotation> annotations, String origin) throws IOException {
        for (var a : annotations) {
            a.classSymbol();
            for (var element : a.elements()) annotationValue(element.value(), origin);
        }
    }
}
