package org.eclipse.ceylon.fenix.jvm;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.parser.CeylonParserFacade;
import org.eclipse.ceylon.compiler.typechecker.tree.TreeUtil;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs.ModuleIdentity;
import org.eclipse.ceylon.model.typechecker.util.JdkModules;

/** Local input planning only: Gradle supplies files; the legacy harness supplies recipes. */
final class LegacyCorpusInputs {
    record Descriptor(String path, ModuleIdentity identity, List<ModuleIdentity> imports, boolean jvm) {}
    record Recipe(String root, String stages, String javaName, String javaVersion, String origin) {}
    record Stage(String files, int expectation, ModuleIdentity javaModule) {}
    record SourceContext(String path, List<String> companions, String sourceRoot, String origin, String casePrefix) {
        SourceContext(String path, List<String> companions, String sourceRoot, String origin) {
            this(path, companions, sourceRoot, origin, "");
        }
    }
    final Map<ModuleIdentity, Path> libraries;
    final List<Recipe> recipes;
    final List<SourceContext> contexts;
    final Map<ModuleIdentity, List<ModuleIdentity>> libraryImports;

    LegacyCorpusInputs(Map<ModuleIdentity, Path> libraries, List<Recipe> recipes) {
        this(libraries, recipes, List.of());
    }
    LegacyCorpusInputs(Map<ModuleIdentity, Path> libraries, List<Recipe> recipes, List<SourceContext> contexts) {
        this(libraries, recipes, contexts, Map.of());
    }
    LegacyCorpusInputs(Map<ModuleIdentity, Path> libraries, List<Recipe> recipes, List<SourceContext> contexts,
                       Map<ModuleIdentity, List<ModuleIdentity>> libraryImports) {
        this.libraries = Map.copyOf(libraries); this.recipes = List.copyOf(recipes);
        this.contexts = List.copyOf(contexts);
        this.libraryImports = Map.copyOf(libraryImports);
    }
    static LegacyCorpusInputs configured() throws IOException {
        var libraries = new LinkedHashMap<ModuleIdentity, Path>();
        var imports = new HashMap<ModuleIdentity, List<ModuleIdentity>>();
        for (String property : List.of("fenix.corpus.inputs", "fenix.corpus.sdkInputs")) {
            String manifest = System.getProperty(property);
            if (manifest != null) for (String line : Files.readAllLines(Path.of(manifest))) {
                String[] fields = line.split("\t", -1);
                if ((fields.length != 3 && fields.length != 4) || !Files.isRegularFile(Path.of(fields[2]))) throw new IOException("Invalid corpus library: " + line);
                var identity = new ModuleIdentity(fields[0], fields[1]);
                if (libraries.put(identity, Path.of(fields[2])) != null)
                    throw new IOException("Duplicate corpus library: " + line);
                if (fields.length == 4) imports.put(identity, fields[3].isEmpty() ? List.of()
                        : Arrays.stream(fields[3].split(",")).map(name -> new ModuleIdentity(name, fields[1])).toList());
            }
        }
        var recipes = new ArrayList<Recipe>();
        for (String line : Files.readAllLines(LegacyCorpusRunner.INPUT.resolve("prerequisites.tsv"))) {
            if (line.startsWith("#") || line.isBlank()) continue;
            String[] f = line.split("\t", -1);
            if (f.length != 5) throw new IOException("Invalid corpus prerequisite: " + line);
            recipes.add(new Recipe(f[0], f[1], f[2], f[3], f[4]));
        }
        var contexts = new ArrayList<SourceContext>();
        for (String line : Files.readAllLines(LegacyCorpusRunner.INPUT.resolve("source-context.tsv"))) {
            if (line.startsWith("#") || line.isBlank()) continue;
            String[] f = line.split("\t", -1);
            if (f.length != 4 && f.length != 5) throw new IOException("Invalid corpus source context: " + line);
            contexts.add(new SourceContext(f[0], f[1].isEmpty() ? List.of() : List.of(f[1].split(",")), f[2], f[3], f.length == 5 ? f[4] : ""));
        }
        return new LegacyCorpusInputs(libraries, recipes, contexts, imports);
    }
    LegacyCorpusInputs forCase(LegacyCorpusRunner.Case c) {
        return new LegacyCorpusInputs(libraries, recipes, contexts.stream()
                .filter(context -> context.casePrefix.isEmpty() || c.id().startsWith(context.casePrefix)).toList(), libraryImports);
    }
    List<Stage> stages(LegacyCorpusRunner.Case c) {
        var result = new ArrayList<Stage>();
        var supplied = new HashSet<String>();
        for (int i = 0; i < c.batches().length; i++) {
            String batch = c.batches()[i];
            for (var recipe : recipes) {
                if (Arrays.stream(batch.split(",")).noneMatch(f -> f.equals(recipe.root) || f.startsWith(recipe.root + "/"))) continue;
                for (String prerequisite : recipe.stages.split("\\|")) {
                    // A legacy multi-stage case already contains its prerequisites.
                    var inBatch = new HashSet<>(supplied); inBatch.addAll(Arrays.asList(batch.split(",")));
                    if (inBatch.containsAll(Arrays.asList(prerequisite.split(",")))) continue;
                    result.add(new Stage(prerequisite, -1, recipe.javaName.isEmpty() ? null
                            : new ModuleIdentity(recipe.javaName, recipe.javaVersion)));
                    supplied.addAll(Arrays.asList(prerequisite.split(",")));
                }
            }
            result.add(new Stage(batch, i, null)); supplied.addAll(Arrays.asList(batch.split(",")));
        }
        return result;
    }
    static Descriptor descriptor(Path root, String file) throws IOException {
        Path parent = root.resolve(file).getParent();
        while (parent != null && !parent.equals(root)) {
            Path path = parent.resolve("module.ceylon");
            if (Files.isRegularFile(path)) {
                String name = root.relativize(path).toString().replace('\\', '/');
                var parsed = CeylonParserFacade.parse(name, Files.readString(path));
                if (!parsed.successful() || parsed.compilationUnit().getModuleDescriptors().size() != 1) return null;
                var module = parsed.compilationUnit().getModuleDescriptors().getFirst();
                var imports = new ArrayList<ModuleIdentity>();
                if (module.getImportModuleList() != null) for (var dependency : module.getImportModuleList().getImportModules()) {
                    if (!TreeUtil.getNativeBackend(dependency.getAnnotationList(), null).none()
                            && !TreeUtil.getNativeBackend(dependency.getAnnotationList(), null).supports(org.eclipse.ceylon.common.Backend.Java)) continue;
                    String imported = dependency.getImportPath() == null ? unquote(dependency.getQuotedLiteral().getText())
                            : TreeUtil.formatPath(dependency.getImportPath().getIdentifiers());
                    if (dependency.getArtifact() != null) imported += ":" + unquote(dependency.getArtifact().getText());
                    if (dependency.getClassifier() != null) imported += ":" + unquote(dependency.getClassifier().getText());
                    String version = dependency.getVersion() == null ? "<constant>" : unquote(dependency.getVersion().getText());
                    imports.add(new ModuleIdentity(JdkModules.canonicalName(imported, version), version));
                }
                var backends = TreeUtil.getNativeBackend(module.getAnnotationList(), null);
                return new Descriptor(name, new ModuleIdentity(TreeUtil.formatPath(module.getImportPath().getIdentifiers()),
                        unquote(module.getVersion().getText())), List.copyOf(imports),
                        !backends.none() && backends.supports(org.eclipse.ceylon.common.Backend.Java));
            }
            parent = parent.getParent();
        }
        return null;
    }
    private static final Set<ModuleIdentity> RUNTIME_MODULES = runtimeModules();
    private Descriptor sourceDescriptor(Path root, String file) throws IOException {
        var descriptor = descriptor(root, file);
        if (descriptor != null) for (var context : contexts)
            if (!context.sourceRoot.isEmpty() && file.startsWith(context.path)
                    && !descriptor.path.startsWith(context.sourceRoot + "/")) return null;
        return descriptor;
    }
    private static Set<ModuleIdentity> runtimeModules() {
        var result = new HashSet<ModuleIdentity>();
        for (Path jar : RuntimeTestInputs.classPath(List.of()))
            for (var module : java.lang.module.ModuleFinder.of(jar).findAll())
                result.add(new ModuleIdentity(module.descriptor().name(), module.descriptor().rawVersion().orElse("unversioned")));
        return Set.copyOf(result);
    }
    List<String> files(Path root, String batch, Set<ModuleIdentity> previous) throws IOException {
        var files = new LinkedHashSet<>(Arrays.asList(batch.split(",")));
        var available = new HashSet<>(libraries.keySet()); available.addAll(previous); available.addAll(RUNTIME_MODULES);
        int size;
        do {
            size = files.size();
            for (String file : List.copyOf(files)) if (file.endsWith("/module.ceylon")) {
                var descriptor = sourceDescriptor(root, file);
                if (descriptor != null) available.add(descriptor.identity);
            }
            for (String file : List.copyOf(files)) {
                var descriptor = sourceDescriptor(root, file);
                if (descriptor == null || !descriptor.jvm || !descriptor.imports.stream().allMatch(id -> available.contains(id)
                        || JdkModules.supportedVersion(id.version()) && java.lang.module.ModuleFinder.ofSystem().find(id.name()).isPresent())) continue;
                files.add(descriptor.path);
                // CompilerTests' -src made package descriptors visible alongside the module.
                Path moduleRoot = root.resolve(descriptor.path).getParent();
                for (Path parent = root.resolve(file).getParent(); parent != null && parent.startsWith(moduleRoot); parent = parent.getParent()) {
                    Path pkg = parent.resolve("package.ceylon");
                    if (Files.isRegularFile(pkg)) files.add(root.relativize(pkg).toString().replace('\\', '/'));
                }
            }
            for (var context : contexts) if (files.contains(context.path)
                    || context.path.endsWith("/") && files.stream().anyMatch(f -> f.startsWith(context.path))) files.addAll(context.companions);
        } while (files.size() != size);
        return List.copyOf(files);
    }
    String packageName(LegacyCorpusRunner.Case c, String file) {
        for (var context : contexts) if (!context.sourceRoot.isEmpty() && file.startsWith(context.path)) {
            String relative = file.substring(context.sourceRoot.length() + 1);
            return relative.contains("/") ? relative.substring(0, relative.lastIndexOf('/')).replace('/', '.') : "";
        }
        return LegacyCorpusRunner.packageName(c, file);
    }
    JavaDependencyInputs dependencies(Path root, Collection<String> files, List<Path> previous,
                                      Map<Path, ModuleIdentity> previousModules) throws IOException {
        var paths = new ArrayList<>(previous); var identities = new HashMap<>(previousModules);
        var pending = new ArrayDeque<ModuleIdentity>();
        for (String file : files) {
            var descriptor = sourceDescriptor(root, file);
            if (descriptor == null) continue;
            pending.addAll(descriptor.imports);
        }
        var seen = new HashSet<ModuleIdentity>();
        while (!pending.isEmpty()) {
            var imported = pending.remove();
            if (!seen.add(imported)) continue;
            Path jar = libraries.get(imported);
            if (jar != null && !paths.contains(jar)) {
                paths.add(jar);
                // Ceylon JARs advertise their own metadata; the identity override is for Java APIs.
                if (!libraryImports.containsKey(imported)) identities.put(jar, imported);
            }
            pending.addAll(libraryImports.getOrDefault(imported, List.of()));
        }
        return new JavaDependencyInputs(paths, identities);
    }
    /** Legacy incremental module outputs replaced earlier binaries, including descriptors. */
    static JavaDependencyInputs overlay(JavaDependencyInputs inputs, Path directory) throws IOException {
        // The legacy harness incrementally published a module into one location.
        // Merge repeated physical outputs first, including their pom identity,
        // rather than presenting several artifacts with the same coordinates.
        var groups = new LinkedHashMap<ModuleIdentity, List<Path>>();
        for (Path root : inputs.classPath()) if (Files.isRegularFile(root.resolve("module-info.class"))) {
            var descriptor = java.lang.module.ModuleFinder.of(root).findAll().iterator().next().descriptor();
            var identity = new ModuleIdentity(descriptor.name(), descriptor.rawVersion().orElse("unversioned"));
            groups.computeIfAbsent(identity, unused -> new ArrayList<>()).add(root);
        }
        var replacements = new HashMap<Path, Path>(); var omitted = new HashSet<Path>();
        int mergedIndex = 0;
        for (var group : groups.values()) if (group.size() > 1) {
            Path merged = Files.createDirectories(directory.resolve("merged-" + mergedIndex++));
            for (Path root : group) try (var files = Files.walk(root)) {
                for (Path file : files.filter(Files::isRegularFile).toList()) {
                    Path relative = root.relativize(file);
                    // A replay's partial descriptor cannot describe the cumulative
                    // package/export set. This is explicitly a classpath harness view.
                    if (relative.toString().equals("module-info.class")) continue;
                    Path target = merged.resolve(relative); Files.createDirectories(target.getParent());
                    Files.copy(file, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            omitted.addAll(group.subList(0, group.size() - 1));
            replacements.put(group.getLast(), merged);
        }
        if (!replacements.isEmpty()) {
            var mergedRoots = new ArrayList<Path>(); var mergedIdentities = new HashMap<Path, ModuleIdentity>();
            for (Path root : inputs.classPath()) if (!omitted.contains(root)) {
                Path replacement = replacements.getOrDefault(root, root); mergedRoots.add(replacement);
                if (inputs.modules().containsKey(root)) mergedIdentities.put(replacement, inputs.modules().get(root));
            }
            inputs = new JavaDependencyInputs(mergedRoots, mergedIdentities);
        }
        var seen = new HashSet<String>();
        var shadowed = new HashMap<Path, Set<String>>();
        var roots = inputs.classPath();
        for (int i = roots.size() - 1; i >= 0; i--) {
            Path root = roots.get(i);
            if (!Files.isDirectory(root)) continue; // Never mask collisions in supplied API JARs.
            try (var files = Files.walk(root)) {
                for (Path file : files.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".class")).toList()) {
                    String relative = root.relativize(file).toString();
                    if (!seen.add(relative)) shadowed.computeIfAbsent(root, unused -> new HashSet<>()).add(relative);
                }
            }
        }
        var paths = new ArrayList<Path>();
        var identities = new HashMap<Path, ModuleIdentity>();
        for (int i = 0; i < roots.size(); i++) {
            Path root = roots.get(i), view = root;
            if (shadowed.containsKey(root)) {
                view = Files.createDirectories(directory.resolve("input-" + i));
                try (var files = Files.walk(root)) {
                    for (Path file : files.filter(Files::isRegularFile).toList()) {
                        Path relative = root.relativize(file);
                        if (shadowed.get(root).contains(relative.toString())) continue;
                        Path target = view.resolve(relative);
                        Files.createDirectories(target.getParent()); Files.copy(file, target);
                    }
                }
            }
            paths.add(view);
            if (inputs.modules().containsKey(root)) identities.put(view, inputs.modules().get(root));
        }
        return new JavaDependencyInputs(paths, identities);
    }
    private static String unquote(String text) { return text.startsWith("\"") ? text.substring(1, text.length() - 1) : text; }
}
