package org.eclipse.ceylon.compiler.java.runtime.tools;

import java.io.File;
import java.io.IOException;
import java.lang.module.ModuleFinder;
import java.nio.file.*;
import java.util.*;

/** The installed runtime is a local input, independent of the host's compiler classpath. */
public record RuntimeLayout(Path language, List<Path> support) {
    public RuntimeLayout { support = List.copyOf(support); }
    public List<Path> jars() {
        var all = new ArrayList<>(support); all.add(language); return List.copyOf(all);
    }
    public static RuntimeLayout read(File supplied) throws IOException {
        String configured = System.getProperty("ceylon.runtime.lib");
        if (supplied == null && configured == null) {
            String home = System.getProperty("ceylon.home");
            if (home != null) configured = Path.of(home, "lib", "runtime").toString();
        }
        if (supplied == null && configured == null)
            throw new IOException("Supply CompilerOptions.runtimeDirectory or install the ceylon distribution");
        Path directory = supplied == null ? Path.of(configured) : supplied.toPath();
        var modules = new TreeMap<String, Path>();
        try (var stream = Files.list(directory)) {
            for (Path jar : stream.filter(p -> p.toString().endsWith(".jar")).sorted().toList()) {
                var references = ModuleFinder.of(jar).findAll();
                for (var reference : references) {
                    String name = reference.descriptor().name();
                    if (modules.putIfAbsent(name, jar.toRealPath()) != null)
                        throw new IOException("Duplicate runtime module: " + name);
                }
            }
        }
        for (String required : List.of("ceylon.language", "org.eclipse.ceylon.common", "org.eclipse.ceylon.model"))
            if (!modules.containsKey(required)) throw new IOException("Missing runtime module " + required + " in " + directory);
        return new RuntimeLayout(modules.get("ceylon.language"),
                List.of(modules.get("org.eclipse.ceylon.common"), modules.get("org.eclipse.ceylon.model")));
    }
    /** Expand explicit module-path directories to their immediate JARs; never recurse or fetch. */
    public static List<Path> moduleInputs(List<Path> paths) throws IOException {
        var result = new ArrayList<Path>();
        for (Path path : paths) {
            if (Files.isDirectory(path) && !Files.exists(path.resolve("module-info.class"))) {
                try (var files = Files.list(path)) {
                    result.addAll(files.filter(p -> p.toString().endsWith(".jar")).sorted().toList());
                }
            } else result.add(path);
        }
        return result;
    }
}
