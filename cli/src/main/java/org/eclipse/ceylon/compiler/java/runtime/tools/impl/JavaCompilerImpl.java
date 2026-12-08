package org.eclipse.ceylon.compiler.java.runtime.tools.impl;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import org.eclipse.ceylon.compiler.java.runtime.tools.*;
import org.eclipse.ceylon.compiler.java.runtime.tools.Compiler;
import org.eclipse.ceylon.compiler.typechecker.parser.Diagnostic;
import org.eclipse.ceylon.compiler.typechecker.semantic.SourceUnit;
import org.eclipse.ceylon.fenix.interop.JavaDependencyInputs;
import org.eclipse.ceylon.fenix.jvm.*;

/** Local source selection and publication adapter over the JVM compiler. No mutable shared state. */
public final class JavaCompilerImpl implements Compiler {
    private record Input(Path path, String pkg, String owner) {}

    @Override public boolean compile(CompilerOptions options, CompilationListener listener) {
        Objects.requireNonNull(options); Objects.requireNonNull(listener);
        Path work = null;
        try {
            Charset encoding = Charset.forName(options.getEncoding());
            Path cwd = options.getWorkingDirectory().toPath().toRealPath();
            var roots = new ArrayList<Path>();
            for (File root : options.getSourcePath().isEmpty() ? List.of(new File("source")) : options.getSourcePath()) {
                Path path = resolve(cwd, root).toRealPath();
                if (!Files.isDirectory(path)) throw new IOException("Source root must be a directory: " + path);
                roots.add(path);
            }
            var descriptions = ModuleDescriptors.scan(roots, encoding);
            var byName = new TreeMap<String, ModuleDescriptors.Description>();
            descriptions.forEach(d -> byName.put(d.name(), d));
            var selected = new HashSet<>(options.getModules());
            selected.remove("*");
            for (String module : selected) if (!module.equals("default") && !byName.containsKey(module))
                throw new IOException("No source module: " + module);
            var explicit = new HashSet<Path>();
            for (File file : options.getFiles()) explicit.add(resolve(cwd, file).toRealPath());
            boolean all = options.getModules().contains("*") || selected.isEmpty() && explicit.isEmpty();
            var inputs = new ArrayList<Input>();
            var seen = new HashSet<Path>();
            for (Path root : roots) try (var walk = Files.walk(root)) {
                for (Path file : walk.filter(Files::isRegularFile).sorted().toList()) {
                    String filename = file.getFileName().toString();
                    if (!filename.endsWith(".ceylon") && !filename.endsWith(".java")) continue;
                    Path path = file.toRealPath();
                    if (!path.startsWith(root)) throw new IOException("Source escapes its root: " + file);
                    if (!seen.add(path)) continue;
                    String pkg = root.relativize(path.getParent()).toString().replace(File.separatorChar, '.');
                    String owner = "default"; int longest = -1;
                    for (var descriptor : descriptions) {
                        Path directory = descriptor.descriptor().getParent();
                        if (path.startsWith(directory) && directory.getNameCount() > longest) {
                            owner = descriptor.name(); longest = directory.getNameCount();
                        }
                    }
                    inputs.add(new Input(path, pkg, owner));
                }
            }
            for (Path file : explicit) if (inputs.stream().noneMatch(i -> i.path().equals(file)))
                throw new IOException("Source is outside the source roots or has an unsupported extension: " + file);
            var chosen = new ArrayList<Input>();
            for (Input input : inputs) {
                boolean descriptor = input.path().getFileName().toString().equals("module.ceylon")
                        || input.path().getFileName().toString().equals("package.ceylon");
                boolean sameExplicitModule = explicit.stream().anyMatch(p -> inputs.stream()
                        .anyMatch(i -> i.path().equals(p) && i.owner().equals(input.owner())));
                if (all || selected.contains(input.owner()) || explicit.contains(input.path()) || descriptor && sameExplicitModule)
                    chosen.add(input);
            }
            var sources = new ArrayList<SourceUnit>();
            for (Input input : chosen) if (input.path().toString().endsWith(".ceylon"))
                sources.add(new SourceUnit(input.path().toString(), input.pkg(), Files.readString(input.path(), encoding)));
            if (sources.isEmpty()) throw new IOException("No Ceylon sources selected");
            Path output = resolve(cwd, options.getOutputDirectory()).toAbsolutePath().normalize();
            for (Path root : roots) if (output.startsWith(root) || root.startsWith(output))
                throw new IOException("Output overlaps source root: " + root);
            Files.createDirectories(output);
            work = Files.createTempDirectory(output, ".ceylon-compile-");
            var runtime = RuntimeLayout.read(options.getRuntimeDirectory() == null ? null
                    : resolve(cwd, options.getRuntimeDirectory()).toFile());
            var dependencies = new LinkedHashSet<Path>(runtime.support());
            for (File path : options.getClassPath()) dependencies.add(resolve(cwd, path).toRealPath());
            var modulePath = new ArrayList<Path>();
            for (File path : options.getModulePath()) modulePath.add(resolve(cwd, path).toRealPath());
            dependencies.addAll(RuntimeLayout.moduleInputs(modulePath));
            dependencies.remove(runtime.language());
            var sourceModules = new HashSet<String>();
            chosen.forEach(i -> sourceModules.add(i.owner()));
            // A rebuild may use its output directory as the dependency path. Source modules
            // replace their prior artifacts; other artifacts remain explicit inputs.
            for (Path dependency : List.copyOf(dependencies)) {
                var facts = org.eclipse.ceylon.model.loader.LocalArtifactMetadata.read(dependency, null);
                if (facts.ceylonModules().stream().anyMatch(i -> sourceModules.contains(i.name()))) dependencies.remove(dependency);
            }
            var result = CeylonJvmCompiler.compileLibrary(sources, new JvmLibraryCompileOptions(work.resolve("batch.jar"),
                    new JavaDependencyInputs(List.copyOf(dependencies)), runtime.language()),
                    new JavaSourceInputs(chosen.stream().filter(i -> i.path().toString().endsWith(".java")).map(Input::path).toList(), encoding));
            for (var diagnostic : result.diagnostics()) {
                var file = new File(diagnostic.sourceName());
                if (diagnostic.severity() == Diagnostic.Severity.ERROR)
                    listener.error(file, diagnostic.line(), diagnostic.column(), diagnostic.message());
                else listener.warning(file, diagnostic.line(), diagnostic.column(), diagnostic.message());
            }
            if (!result.successful()) return false;
            var artifacts = result.artifacts().size() == 1 ? result.artifacts() : result.artifacts().subList(1, result.artifacts().size());
            var published = new ArrayList<String>();
            for (Path artifact : artifacts) {
                String name;
                try (var jar = new JarFile(artifact.toFile())) {
                    var entry = jar.getJarEntry("module-info.class");
                    if (entry == null) name = "default";
                    else try (var stream = jar.getInputStream(entry)) { name = java.lang.module.ModuleDescriptor.read(stream).name(); }
                }
                // JPMS keyword quoting is independent of the Ceylon identity.
                String ceylonName = byName.containsKey(name) ? name : byName.keySet().stream()
                        .filter(n -> org.eclipse.ceylon.common.JVMModuleUtil.quoteJavaKeywords(n).equals(name)).findFirst().orElse(name);
                Files.move(artifact, output.resolve(ceylonName + ".jar"), StandardCopyOption.REPLACE_EXISTING);
                published.add(ceylonName);
            }
            for (String name : published) {
                String version = byName.containsKey(name) ? byName.get(name).version() : "unversioned";
                listener.moduleCompiled(name, version);
                if (options.getOutWriter() != null) options.getOutWriter().write("Compiled " + name + "/" + version + "\n");
            }
            if (options.getOutWriter() != null) options.getOutWriter().flush();
            return true;
        } catch (IOException | IllegalArgumentException e) {
            listener.error(null, 0, 0, e.getMessage()); return false;
        } finally {
            if (work != null) try (var walk = Files.walk(work)) {
                for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
            } catch (IOException e) { listener.warning(null, 0, 0, "Could not remove compiler scratch directory: " + e.getMessage()); }
        }
    }

    private static Path resolve(Path cwd, File path) { return cwd.resolve(path.toPath()).normalize(); }

}
