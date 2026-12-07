/********************************************************************************
 * Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others
 *
 * This program and the accompanying materials are made available under the
 * terms of the Apache License, Version 2.0 which is available at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * SPDX-License-Identifier: Apache-2.0
 ********************************************************************************/
package org.eclipse.ceylon.model.loader;

import java.io.*;
import java.lang.classfile.ClassFile;
import java.lang.classfile.Annotation;
import java.lang.classfile.AnnotationValue;
import java.lang.classfile.AnnotationElement;
import java.lang.classfile.attribute.RuntimeVisibleAnnotationsAttribute;
import java.lang.module.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.eclipse.ceylon.model.cmr.*;
import org.eclipse.ceylon.model.loader.LocalArtifactMetadata.Identity;
import org.eclipse.ceylon.model.loader.LocalArtifactMetadata.Requirement;

/** Fenix: local module graph discovery, adapted from legacy Main.ClassPath/setup.
 * No classes are initialized, no repositories are consulted and no paths fetched.
 */
public final class RuntimeModuleGraph {
    private RuntimeModuleGraph() {}

    /** A host may supply these directly, including its own content-aware artifacts. */
    public record Registration(ArtifactResult artifact, ClassLoader classLoader, List<Identity> identities) {
        public Registration { Objects.requireNonNull(artifact); identities = List.copyOf(identities); }
    }

    /** Boot layer modules and the local classpath visible to the runtime's loader. */
    public static List<Registration> discover(ClassLoader loader) throws IOException {
        var paths = new LinkedHashMap<Path, ClassLoader>();
        for (var module : ModuleLayer.boot().modules().stream().sorted(Comparator.comparing(java.lang.Module::getName)).toList()) {
            var reference = ModuleLayer.boot().configuration().findModule(module.getName()).orElseThrow().reference();
            reference.location().filter(uri -> uri.getScheme().equals("file"))
                    .ifPresent(uri -> paths.put(Path.of(uri).toAbsolutePath().normalize(), module.getClassLoader()));
        }
        for (ClassLoader current = loader; current != null; current = current.getParent()) {
            if (current instanceof URLClassLoader urls) for (URL url : urls.getURLs()) {
                try { if (url.getProtocol().equals("file")) paths.putIfAbsent(Path.of(url.toURI()).toAbsolutePath().normalize(), loader); }
                catch (URISyntaxException invalid) { throw new IOException(invalid); }
            }
            if (current == ClassLoader.getSystemClassLoader())
                for (String entry : System.getProperty("java.class.path", "").split(java.util.regex.Pattern.quote(File.pathSeparator)))
                    if (!entry.isEmpty()) paths.putIfAbsent(Path.of(entry).toAbsolutePath().normalize(), loader);
        }
        // The JVM honors manifest Class-Path for ordinary classpath launches too.
        var queue = new ArrayDeque<>(paths.keySet());
        while (!queue.isEmpty()) {
            Path path = queue.remove();
            if (!Files.isRegularFile(path)) continue;
            try (var jar = new JarFile(path.toFile())) {
                var manifest = jar.getManifest();
                String cp = manifest == null ? null : manifest.getMainAttributes().getValue(Attributes.Name.CLASS_PATH);
                if (cp != null) for (String entry : cp.trim().split("\\s+")) {
                    URI uri = path.toUri().resolve(entry);
                    if (!uri.getScheme().equals("file")) continue;
                    Path dependency = Path.of(uri).toAbsolutePath().normalize();
                    if (!paths.containsKey(dependency)) { paths.put(dependency, paths.get(path)); queue.add(dependency); }
                }
            }
        }
        return read(paths);
    }

    /** Explicit local inputs for embedding; this does not change the metamodel. */
    public static List<Registration> read(Collection<Path> paths, ClassLoader loader) throws IOException {
        var inputs = new LinkedHashMap<Path, ClassLoader>();
        paths.forEach(path -> inputs.put(path.toAbsolutePath().normalize(), loader));
        return read(inputs);
    }

    private static List<Registration> read(Map<Path, ClassLoader> paths) throws IOException {
        var registrations = new ArrayList<Registration>();
        var defaults = new ArrayList<View>(); ClassLoader defaultLoader = null;
        for (var input : paths.entrySet()) {
            Path path = input.getKey();
            if (!Files.exists(path)) continue; // Java also ignores absent classpath entries.
            var view = new View(path);
            var facts = LocalArtifactMetadata.read(path, null);
            var descriptors = new LinkedHashMap<Identity, Annotation>();
            for (String entry : view.entries) if (entry.endsWith("module_.class")) {
                var annotation = annotation(view.bytes(entry), "Module");
                if (annotation != null) descriptors.put(new Identity(string(annotation, "name"), string(annotation, "version")), annotation);
            }
            for (var descriptor : descriptors.entrySet()) {
                Identity identity = descriptor.getKey();
                var module = view.select(entry -> owns(identity.name(), entry, descriptors.keySet()));
                var artifact = new LocalArtifact(identity.name(), identity.version(), List.of(module), imports(descriptor.getValue()));
                List<Identity> aliases = descriptors.size() == 1 ? facts.identities() : List.of(identity);
                registrations.add(new Registration(artifact, input.getValue(), aliases));
            }
            if (descriptors.isEmpty() && !facts.identities().isEmpty()) {
                Identity identity = facts.identities().getFirst();
                registrations.add(new Registration(new LocalArtifact(identity.name(), identity.version(), List.of(view), facts.requirements()),
                        input.getValue(), facts.identities()));
            }
            // Anonymous Ceylon output has no module descriptor, including in a
            // JAR to which ModuleFinder assigns an automatic Java module name.
            var remaining = view.select(entry -> entry.startsWith("META-INF/")
                    || descriptors.keySet().stream().noneMatch(id -> owns(id.name(), entry, descriptors.keySet())));
            if (remaining.containsCeylon()) {
                // Replace a filename-derived automatic Java identity with the
                // historical anonymous Ceylon module, never invent a module_.
                if (descriptors.isEmpty() && !facts.identities().isEmpty()) registrations.removeLast();
                defaults.add(remaining); defaultLoader = input.getValue();
            }
        }
        if (!defaults.isEmpty()) registrations.add(new Registration(new LocalArtifact("default", null, defaults, List.of()), defaultLoader,
                List.of(new Identity("default", null))));
        return List.copyOf(registrations);
    }

    private static boolean owns(String name, String entry, Collection<Identity> modules) {
        if (entry.startsWith("META-INF/")) return true;
        if (name.equals("ceylon.language") && (entry.startsWith("org/eclipse/ceylon/compiler/java/runtime/")
                || entry.startsWith("org/eclipse/ceylon/compiler/java/language/"))) return true;
        String pkg = packageOf(entry);
        return modules.stream().filter(id -> pkg.equals(id.name()) || pkg.startsWith(id.name() + "."))
                .max(Comparator.comparingInt(id -> id.name().length())).map(id -> id.name().equals(name)).orElse(false);
    }
    private static String packageOf(String entry) {
        int slash = entry.lastIndexOf('/'); return slash < 0 ? "" : entry.substring(0, slash).replace('/', '.').replace("$", "");
    }
    private static Annotation annotation(byte[] bytes, String name) {
        return ClassFile.of().parse(bytes).findAttribute(java.lang.classfile.Attributes.runtimeVisibleAnnotations())
                .flatMap(a -> a.annotations().stream().filter(annotation -> annotation.classSymbol().descriptorString()
                        .equals("Lorg/eclipse/ceylon/compiler/java/metadata/" + name + ";")).findFirst()).orElse(null);
    }
    private static AnnotationValue value(Annotation annotation, String name) {
        return annotation.elements().stream().filter(e -> e.name().equalsString(name)).map(AnnotationElement::value).findFirst().orElse(null);
    }
    private static String string(Annotation annotation, String name) {
        var value = value(annotation, name); return value instanceof AnnotationValue.OfString text ? text.stringValue() : null;
    }
    private static boolean flag(Annotation annotation, String name) {
        return value(annotation, name) instanceof AnnotationValue.OfBoolean flag && flag.booleanValue();
    }
    private static List<Requirement> imports(Annotation module) {
        var imports = new ArrayList<Requirement>();
        if (value(module, "dependencies") instanceof AnnotationValue.OfArray array) for (var element : array.values()) {
            var dependency = ((AnnotationValue.OfAnnotation)element).annotation();
            var backends = value(dependency, "nativeBackends");
            if (backends instanceof AnnotationValue.OfArray nativeBackends && !nativeBackends.values().isEmpty()
                    && nativeBackends.values().stream().noneMatch(v -> v instanceof AnnotationValue.OfString s && s.stringValue().equals("jvm"))) continue;
            imports.add(new Requirement(LocalArtifactMetadata.normalize(string(dependency, "name")), string(dependency, "version"),
                    flag(dependency, "export"), flag(dependency, "optional")));
        }
        return imports;
    }

    private static final class View {
        final Path path; final Set<String> entries;
        View(Path path) throws IOException {
            this.path = path;
            var entries = new TreeSet<String>();
            if (Files.isDirectory(path)) try (var files = Files.walk(path)) {
                files.filter(Files::isRegularFile).forEach(file -> entries.add(path.relativize(file).toString().replace('\\', '/')));
            } else try (var jar = new JarFile(path.toFile())) {
                jar.stream().filter(e -> !e.isDirectory() && !e.getName().startsWith("META-INF/versions/")).forEach(e -> entries.add(e.getName()));
            }
            this.entries = Collections.unmodifiableSet(entries);
        }
        View(Path path, Set<String> entries) { this.path = path; this.entries = entries; }
        View select(java.util.function.Predicate<String> filter) {
            return new View(path, entries.stream().filter(filter).collect(java.util.stream.Collectors.toUnmodifiableSet()));
        }
        boolean containsCeylon() throws IOException {
            try (var jar = Files.isDirectory(path) ? null
                    : new JarFile(path.toFile(), false, java.util.zip.ZipFile.OPEN_READ, Runtime.version())) {
                for (String entry : entries) if (entry.endsWith(".class") && !entry.startsWith("META-INF/")) {
                    byte[] bytes;
                    if (jar == null) bytes = Files.readAllBytes(path.resolve(entry));
                    else try (var in = jar.getInputStream(jar.getJarEntry(entry))) { bytes = in.readAllBytes(); }
                    if (annotation(bytes, "Ceylon") != null) return true;
                }
                return false;
            }
        }
        byte[] bytes(String entry) throws IOException {
            if (Files.isDirectory(path)) return Files.readAllBytes(path.resolve(entry));
            try (var jar = new JarFile(path.toFile(), false, java.util.zip.ZipFile.OPEN_READ, Runtime.version());
                    var in = jar.getInputStream(jar.getJarEntry(entry))) { return in.readAllBytes(); }
        }
        URI uri(String entry) {
            if (Files.isDirectory(path)) return path.resolve(entry).toUri();
            try { return new URI("classpath", path.toUri().getSchemeSpecificPart() + "!" + entry, null); }
            catch (URISyntaxException invalid) { throw new IllegalArgumentException(invalid); }
        }
    }

    private static class LocalArtifact implements ContentAwareArtifactResult {
        final String name, version; final List<View> views; final List<Requirement> imports;
        LocalArtifact(String name, String version, List<View> views, List<Requirement> imports) {
            this.name = name; this.version = version; this.views = List.copyOf(views); this.imports = List.copyOf(imports);
        }
        public String name() { return name; }
        public String version() { return version; }
        public String namespace() { return null; }
        public boolean optional() { return false; }
        public boolean exported() { return false; }
        public File artifact() { return views.isEmpty() ? null : views.getFirst().path.toFile(); }
        public PathFilter filter() { return null; }
        public ArtifactResultType type() { return ArtifactResultType.OTHER; }
        public VisibilityType visibilityType() { return VisibilityType.STRICT; }
        public ModuleScope moduleScope() { return ModuleScope.COMPILE; }
        public Repository repository() { return null; }
        public String repositoryDisplayString() { return "explicit local runtime input"; }
        public String groupId() { return null; }
        public String artifactId() { return null; }
        public String classifier() { return null; }
        public List<Exclusion> getExclusions() { return List.of(); }
        public List<ArtifactResult> dependencies() {
            return imports.stream().<ArtifactResult>map(dependency -> new LocalArtifact(dependency.name(), dependency.version(), List.of(), List.of()) {
                @Override public boolean optional() { return dependency.optional(); }
                @Override public boolean exported() { return dependency.shared(); }
            }).toList();
        }
        public Collection<String> getEntries() {
            return views.stream().flatMap(view -> view.entries.stream()).distinct().sorted().toList();
        }
        public Collection<String> getPackages() {
            return getEntries().stream().filter(entry -> entry.endsWith(".class") && !entry.equals("module-info.class")
                    && !entry.startsWith("META-INF/")).map(entry -> {
                        int slash = entry.lastIndexOf('/'); return slash < 0 ? "" : entry.substring(0, slash).replace('/', '.');
                    }).distinct().toList();
        }
        public List<String> getFileNames(String path) {
            String prefix = path.isEmpty() ? "" : path + "/";
            return getEntries().stream().filter(entry -> entry.startsWith(prefix) && entry.indexOf('/', prefix.length()) < 0).toList();
        }
        public byte[] getContents(String entry) {
            for (var view : views) if (view.entries.contains(entry)) try { return view.bytes(entry); }
            catch (IOException failure) { throw new UncheckedIOException(failure); }
            return null;
        }
        public URI getContentUri(String entry) {
            for (var view : views) if (view.entries.contains(entry)) return view.uri(entry);
            return null;
        }
    }
}
