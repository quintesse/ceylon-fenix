package org.eclipse.ceylon.fenix.jvm;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.tools.*;
import org.eclipse.ceylon.compiler.java.tools.Java9Util;
import org.eclipse.ceylon.compiler.java.tools.MavenPomUtil;
import org.eclipse.ceylon.compiler.java.tools.MetaInfServices;
import org.eclipse.ceylon.fenix.interop.PreparedJavaDependencies;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Compile each logical module with its own javac symbol graph and descriptor. */
final class NamedModuleCompilation {
    record Output(Map<String, byte[]> flat, Map<String, Map<String, byte[]>> modules, Set<String> suppliedClasses) {}

    static Output compile(Path stage, Map<Path, Module> sources, Map<Path, String> sourcePackages, List<Path> inputs,
            PreparedJavaDependencies dependencies, Path runtime, Set<String> references, Set<String> packages,
            DiagnosticCollector<JavaFileObject> diagnostics, Writer writer) throws IOException {
        var pending = new LinkedHashSet<>(sources.values());
        boolean hasNamedModule = pending.stream().anyMatch(m -> !m.isDefaultModule());
        var completed = new LinkedHashMap<String, Map<String, byte[]>>();
        var staged = new LinkedHashMap<Path, String>();
        var flat = new TreeMap<String, byte[]>();
        var suppliedClasses = new HashSet<String>();
        int batch = 0;
        while (!pending.isEmpty()) {
            Module module = pending.stream().filter(m -> m.getImports().stream()
                    .noneMatch(i -> i.getModule() != m && pending.contains(i.getModule())))
                    .findFirst().orElseThrow(() -> new IllegalStateException("Cyclic source module graph"));
            pending.remove(module);
            String name = module.getNameAsString();
            var javaSources = new ArrayList<>(sources.entrySet().stream().filter(e -> e.getValue() == module).map(Map.Entry::getKey).toList());
            var classes = Files.createDirectory(stage.resolve("javac-" + batch));
            var entries = new TreeMap<String, byte[]>();
            var emittedPackages = new TreeSet<String>();
            for (Path source : javaSources) {
                String pkg = sourcePackages.get(source);
                if (pkg != null && !pkg.isEmpty()) emittedPackages.add(pkg);
            }
            var cp = new ArrayList<Path>(); var mp = new ArrayList<Path>(); var options = new ArrayList<String>();
            var resolved = new HashMap<String, String>(); resolved.put("ceylon.language", "ceylon.language");
            var patches = new ArrayList<Path>();
            for (Path input : inputs) {
                var facts = dependencies.artifacts().get(input);
                if (!module.isDefaultModule() && facts != null && (facts.identities().stream().anyMatch(i -> i.name().equals(name))
                        || Files.isDirectory(input) && facts.descriptor() == null && dependencies.binaryNames().stream()
                            .anyMatch(binary -> input.equals(dependencies.classPathRoot(binary))
                                    && emittedPackages.contains(binary.substring(0, Math.max(0, binary.lastIndexOf('.'))))))) {
                    patches.add(input);
                } else if (facts != null && facts.descriptor() != null || input.equals(runtime)) {
                    mp.add(input);
                    if (facts != null) for (var identity : facts.identities()) resolved.put(identity.name(), facts.descriptor().name());
                } else cp.add(input);
            }
            for (var prior : staged.entrySet()) {
                mp.add(prior.getKey()); resolved.put(prior.getValue(), prior.getValue());
            }
            for (String binary : dependencies.binaryNames()) if (patches.contains(dependencies.classPathRoot(binary))) {
                int dot = binary.lastIndexOf('.');
                if (dot > 0) emittedPackages.add(binary.substring(0, dot));
            }
            if (!module.isDefaultModule()) {
                Path descriptor = stage.resolve("module-" + batch + "/module-info.java");
                Files.createDirectories(descriptor.getParent());
                Files.writeString(descriptor, Java9Util.moduleInfo(module, emittedPackages, resolved)); javaSources.add(descriptor);
                options.addAll(List.of("--module-version", module.getVersion()));
                if (!cp.isEmpty()) options.addAll(List.of("--add-reads", name + "=ALL-UNNAMED"));
                if (!patches.isEmpty()) options.addAll(List.of("--patch-module", name + "="
                        + String.join(File.pathSeparator, patches.stream().map(Path::toString).toList())));
            } else { cp.addAll(mp); mp.clear(); }
            if (!IsolatedJavac.compile(javaSources, classes, cp, mp, options, diagnostics, writer,
                    manager -> new JavaDependencyView(manager, references, packages), entries, 10000)) return null;
            // Patched Java helpers are part of this module, including when a
            // later source module consumes it through its JPMS descriptor.
            for (Path patch : patches) {
                if (Files.isDirectory(patch)) try (var files = Files.walk(patch)) {
                    for (Path file : files.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".class")).toList()) {
                        String entry = patch.relativize(file).toString().replace('\\', '/');
                        if (!entry.equals("module-info.class") && !entries.containsKey(entry)) {
                            entries.put(entry, Files.readAllBytes(file)); suppliedClasses.add(entry);
                        }
                    }
                } else try (var jar = new java.util.jar.JarFile(patch.toFile())) {
                    for (var entry : jar.stream().filter(e -> e.getName().endsWith(".class") && !e.getName().equals("module-info.class")).toList()) {
                        if (!entries.containsKey(entry.getName())) try (var bytes = jar.getInputStream(entry)) {
                            entries.put(entry.getName(), bytes.readAllBytes()); suppliedClasses.add(entry.getName());
                        }
                    }
                }
            }
            entries.putAll(MetaInfServices.entries(module));
            if (!module.isDefaultModule()) entries.putAll(MavenPomUtil.entries(module));
            if (!module.isDefaultModule()) {
                Path jar = stage.resolve("compiled-" + batch + ".jar");
                OutputPublication.packageClasses(entries, jar);
                staged.put(jar, name);
            }
            // A mixed named/default batch must publish a separate default JAR too;
            // the flat aggregate is only its classpath view, not that artifact.
            if (!module.isDefaultModule() || hasNamedModule) completed.put(name, entries);
            for (var entry : entries.entrySet()) if (!entry.getKey().equals("module-info.class")) {
                if (entry.getKey().startsWith("META-INF/services/")) flat.merge(entry.getKey(), entry.getValue(), MetaInfServices::merge);
                else flat.put(entry.getKey(), entry.getValue());
            }
            batch++;
        }
        if (completed.size() == 1 && sources.values().stream().noneMatch(Module::isDefaultModule))
            flat.put("module-info.class", completed.values().iterator().next().get("module-info.class"));
        // JAR inputs preserve case-distinct owners on Windows. Release the
        // temporary archives before moving the stage directory for publication.
        for (Path jar : staged.keySet()) Files.delete(jar);
        return new Output(flat, completed, suppliedClasses);
    }
}
