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
    record Descriptor(String path, ModuleIdentity identity, List<ModuleIdentity> imports) {}
    record Recipe(String root, String stages, String javaName, String javaVersion, String origin) {}
    record Stage(String files, int expectation, ModuleIdentity javaModule) {}
    final Map<ModuleIdentity, Path> libraries;
    final List<Recipe> recipes;

    LegacyCorpusInputs(Map<ModuleIdentity, Path> libraries, List<Recipe> recipes) {
        this.libraries = Map.copyOf(libraries); this.recipes = List.copyOf(recipes);
    }
    static LegacyCorpusInputs configured() throws IOException {
        var libraries = new LinkedHashMap<ModuleIdentity, Path>();
        String manifest = System.getProperty("fenix.corpus.inputs");
        if (manifest != null) for (String line : Files.readAllLines(Path.of(manifest))) {
            String[] fields = line.split("\t", -1);
            if (fields.length != 3 || !Files.isRegularFile(Path.of(fields[2]))) throw new IOException("Invalid corpus library: " + line);
            if (libraries.put(new ModuleIdentity(fields[0], fields[1]), Path.of(fields[2])) != null)
                throw new IOException("Duplicate corpus library: " + line);
        }
        var recipes = new ArrayList<Recipe>();
        for (String line : Files.readAllLines(LegacyCorpusRunner.INPUT.resolve("prerequisites.tsv"))) {
            if (line.startsWith("#") || line.isBlank()) continue;
            String[] f = line.split("\t", -1);
            if (f.length != 5) throw new IOException("Invalid corpus prerequisite: " + line);
            recipes.add(new Recipe(f[0], f[1], f[2], f[3], f[4]));
        }
        return new LegacyCorpusInputs(libraries, recipes);
    }
    List<Stage> stages(LegacyCorpusRunner.Case c) {
        var result = new ArrayList<Stage>();
        var supplied = new HashSet<String>();
        for (int i = 0; i < c.batches().length; i++) {
            String batch = c.batches()[i];
            for (var recipe : recipes) {
                if (Arrays.stream(batch.split(",")).noneMatch(f -> f.startsWith(recipe.root + "/"))) continue;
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
                return new Descriptor(name, new ModuleIdentity(TreeUtil.formatPath(module.getImportPath().getIdentifiers()),
                        unquote(module.getVersion().getText())), List.copyOf(imports));
            }
            parent = parent.getParent();
        }
        return null;
    }
    JavaDependencyInputs dependencies(Path root, Collection<String> files, List<Path> previous,
                                      Map<Path, ModuleIdentity> previousModules) throws IOException {
        var paths = new ArrayList<>(previous); var identities = new HashMap<>(previousModules);
        for (String file : files) {
            var descriptor = descriptor(root, file);
            if (descriptor == null) continue;
            for (var imported : descriptor.imports) {
                Path jar = libraries.get(imported);
                if (jar != null && !paths.contains(jar)) { paths.add(jar); identities.put(jar, imported); }
            }
        }
        return new JavaDependencyInputs(paths, identities);
    }
    private static String unquote(String text) { return text.startsWith("\"") ? text.substring(1, text.length() - 1) : text; }
}
