/********************************************************************************
 * Copyright (c) 2011-2017 Red Hat Inc. and/or its affiliates and others
 *
 * This program and the accompanying materials are made available under the 
 * terms of the Apache License, Version 2.0 which is available at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * SPDX-License-Identifier: Apache-2.0 
 ********************************************************************************/
package org.eclipse.ceylon.tools.fatjar;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.eclipse.ceylon.common.JVMModuleUtil;
import org.eclipse.ceylon.common.tool.*;
import org.eclipse.ceylon.compiler.java.runtime.tools.RuntimeLayout;
import org.eclipse.ceylon.fenix.cli.LocalInputsTool;
import org.eclipse.ceylon.model.loader.LocalArtifactMetadata;
import org.eclipse.ceylon.model.loader.RuntimeModuleGraph;

@Summary("Generates a self-contained executable JAR from local modules")
@Description("Merges the supplied module, explicit local dependencies and the installed runtime. "
        + "Run the result with java -jar. With no paths, uses the local modules directory. "
        + "The first module supplies the main function. Nothing is downloaded.")
public class CeylonFatJarTool extends LocalInputsTool {
    private List<String> modules;
    private String run;
    private File out;
    @Argument(argumentName="module", multiplicity="+")
    public void setModules(List<String> value) { modules = value; }
    @OptionArgument(argumentName="toplevel")
    @Description("Entry function, as a simple name or package::function; default: run.")
    public void setRun(String value) { run = value; }
    @OptionArgument(shortName='o', argumentName="file")
    @Description("Output JAR; default: name-version.jar.")
    public void setOut(File value) { out = value; }

    @Override public void run() throws Exception {
        var inputs = new LinkedHashSet<Path>();
        inputs.addAll(paths(classPaths)); inputs.addAll(RuntimeLayout.moduleInputs(paths(modulePaths)));
        if (classPaths.isEmpty() && modulePaths.isEmpty())
            inputs.addAll(RuntimeLayout.moduleInputs(List.of(applyCwd(new File("modules")).toPath())));
        inputs.addAll(RuntimeLayout.read(null).jars());
        var artifacts = new LinkedHashMap<Path, LocalArtifactMetadata>();
        var aliases = new HashMap<String, Path>();
        for (Path input : inputs) {
            Path path = input.toRealPath();
            if (artifacts.containsKey(path)) continue;
            var facts = LocalArtifactMetadata.read(path, null); artifacts.put(path, facts);
            for (var identity : facts.identities()) {
                Path previous = aliases.putIfAbsent(identity.name(), path);
                if (previous != null && !previous.equals(path))
                    throw new ToolUsageError("Multiple artifacts provide " + identity.name());
            }
        }
        String first = modules.getFirst(); String[] parts = first.split("/", -1);
        if (parts.length > 2 || parts[0].isBlank() || parts.length == 2 && parts[1].isBlank())
            throw new ToolUsageError("Expected module[/version]");
        String name = parts[0]; String version = null;
        for (String spec : modules) {
            String[] requested = spec.split("/", -1);
            if (requested.length > 2 || requested[0].isBlank()) throw new ToolUsageError("Expected module[/version]: " + spec);
            Path target = aliases.get(requested[0]);
            if (requested[0].equals("default")) {
                String entry = JVMModuleUtil.javaClassNameFromCeylon("default", run).replace('.', '/') + ".class";
                for (var artifact : artifacts.entrySet()) if (artifact.getValue().ceylonModules().isEmpty() && contains(artifact.getKey(), entry)) {
                    if (target != null) throw new ToolUsageError("Multiple artifacts provide default entry");
                    target = artifact.getKey();
                }
            }
            if (target == null) throw new ToolUsageError("Module not present on the explicit paths: " + spec);
            String found = artifacts.get(target).ceylonModules().stream().filter(i -> i.name().equals(requested[0]))
                    .map(LocalArtifactMetadata.Identity::version).findFirst().orElse(null);
            if (requested.length == 2 && !requested[1].equals(found)) throw new ToolUsageError("Module version not present: " + spec);
            if (spec.equals(first)) version = found;
        }
        var system = java.lang.module.ModuleFinder.ofSystem().findAll().stream().map(r -> r.descriptor().name()).collect(java.util.stream.Collectors.toSet());
        for (var facts : artifacts.values()) for (var dependency : facts.requirements())
            if (!dependency.optional() && !system.contains(dependency.name()) && !aliases.containsKey(dependency.name()))
                throw new ToolUsageError("Dependency not present on the explicit paths: " + dependency.name());
        String entry = run;
        if (entry != null && !entry.contains(".") && !entry.contains("::") && !name.equals("default")) entry = name + "::" + entry;
        String main = JVMModuleUtil.javaClassNameFromCeylon(name, entry);
        Path output = applyCwd(out == null ? new File(name + (version == null ? "" : "-" + version) + ".jar") : out).toPath().toAbsolutePath().normalize();
        if (artifacts.keySet().stream().anyMatch(p -> output.equals(p) || Files.isDirectory(p) && output.startsWith(p)))
            throw new ToolUsageError("Output overlaps an input: " + output);

        // Fenix: retain the legacy manifest/entry merge, remove JPMS descriptors,
        // merge service providers and preserve the original runtime discovery graph.
        var content = new TreeMap<String, byte[]>();
        var services = new TreeMap<String, LinkedHashSet<String>>();
        boolean multiRelease = false;
        for (Path input : artifacts.keySet()) {
            var descriptor = artifacts.get(input).descriptor();
            if (descriptor != null) descriptor.provides().forEach(provided ->
                    services.computeIfAbsent("META-INF/services/" + provided.service(), key -> new LinkedHashSet<>()).addAll(provided.providers()));
            if (Files.isDirectory(input)) {
                try (var files = Files.walk(input)) {
                    for (Path file : files.filter(Files::isRegularFile).sorted().toList())
                        merge(content, services, input.relativize(file).toString().replace('\\', '/'), Files.readAllBytes(file));
                }
            } else try (var jar = new JarFile(input.toFile(), false)) {
                if (jar.getManifest() != null && "true".equalsIgnoreCase(jar.getManifest().getMainAttributes().getValue("Multi-Release"))) multiRelease = true;
                for (var item : jar.stream().filter(e -> !e.isDirectory()).sorted(Comparator.comparing(JarEntry::getName)).toList())
                    try (var stream = jar.getInputStream(item)) { merge(content, services, item.getName(), stream.readAllBytes()); }
            }
        }
        if (!content.containsKey(main.replace('.', '/') + ".class")) throw new ToolUsageError("Missing run class: " + main);
        for (var service : services.entrySet()) content.put(service.getKey(), (String.join("\n", service.getValue()) + "\n").getBytes(StandardCharsets.UTF_8));
        content.put(RuntimeModuleGraph.ARCHIVE_INDEX, RuntimeModuleGraph.archiveIndex(artifacts.keySet(), content.keySet()));
        Manifest manifest = new Manifest();
        var attributes = manifest.getMainAttributes();
        attributes.putValue("Manifest-Version", "1.0"); attributes.putValue("Main-Class", main);
        attributes.putValue("Created-By", "Ceylon fat-jar for module " + first);
        if (multiRelease) attributes.putValue("Multi-Release", "true");
        Files.createDirectories(output.getParent());
        Path temporary = Files.createTempFile(output.getParent(), ".ceylon-fat-jar-", ".jar");
        try {
            try (var jar = new JarOutputStream(Files.newOutputStream(temporary), manifest)) {
                for (var item : content.entrySet()) {
                    var itemEntry = new JarEntry(item.getKey()); itemEntry.setTime(0);
                    jar.putNextEntry(itemEntry); jar.write(item.getValue()); jar.closeEntry();
                }
            }
            Files.move(temporary, output, StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temporary); }
        System.out.println("Created " + output + " (main: " + main + ")");
    }
    private static boolean contains(Path input, String name) throws IOException {
        if (Files.isDirectory(input)) return Files.isRegularFile(input.resolve(name));
        try (var jar = new JarFile(input.toFile())) { return jar.getEntry(name) != null; }
    }
    private static void merge(Map<String, byte[]> content, Map<String, LinkedHashSet<String>> services, String name, byte[] bytes) {
        if (skipEntry(name)) return;
        if (name.startsWith("META-INF/services/")) {
            var providers = services.computeIfAbsent(name, n -> new LinkedHashSet<>());
            new String(bytes, StandardCharsets.UTF_8).lines().map(s -> s.split("#", 2)[0].trim()).filter(s -> !s.isEmpty()).forEach(providers::add);
            return;
        }
        byte[] previous = content.putIfAbsent(name, bytes);
        if (previous != null && !Arrays.equals(previous, bytes)) {
            if (name.endsWith(".class")) throw new ToolUsageError("Conflicting class entry: " + name);
            System.err.println("Warning: skipping duplicate entry " + name);
        }
    }
    private static boolean skipEntry(String name) {
        String upper = name.toUpperCase(Locale.ROOT);
        return upper.equals("META-INF/MANIFEST.MF") || upper.equals("META-INF/INDEX.LIST") || upper.equals("META-INF/MAPPING.TXT")
                || name.equals(RuntimeModuleGraph.ARCHIVE_INDEX) || name.equals("META-INF/ceylon/metamodel")
                || name.equals("module-info.class") || name.startsWith("META-INF/versions/") && name.endsWith("/module-info.class")
                || upper.startsWith("META-INF/") && (upper.endsWith(".DSA") || upper.endsWith(".RSA") || upper.endsWith(".SF") || upper.endsWith(".EC"));
    }
}
