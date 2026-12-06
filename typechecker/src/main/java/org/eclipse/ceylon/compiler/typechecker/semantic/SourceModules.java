package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.*;
import org.eclipse.ceylon.common.Backend;
import org.eclipse.ceylon.compiler.typechecker.analyzer.*;
import org.eclipse.ceylon.model.typechecker.model.*;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Package;
import org.eclipse.ceylon.model.typechecker.util.ModuleManager;
import org.eclipse.ceylon.model.typechecker.util.JdkModules;

/** Invocation-owned source module graph, using the original descriptor visitor. */
final class SourceModules {
    final Modules modules = new Modules();
    private final ModuleManager manager;
    private final ModuleSourceMapper links = new ModuleSourceMapper();

    SourceModules(LanguageBootstrap.Model language, List<CheckedUnit> units, ExternalModelInputs models) {
        this(language.module(), units, models, false);
    }

    SourceModules(Module language, List<CheckedUnit> units, ExternalModelInputs models, boolean bootstrap) {
        modules.setLanguageModule(language);
        modules.getListOfModules().add(language);
        manager = new ModuleManager() {
            { setModules(SourceModules.this.modules); }
            @Override public Module getOrCreateModule(List<String> name, String version) {
                Module artifact = findArtifactModule(ModelUtil.formatPath(name), version);
                if (artifact != null) return artifact;
                String canonical = JdkModules.canonicalName(ModelUtil.formatPath(name), version);
                // One running-JDK model backs every supported historical JDK import.
                // The descriptor AST retains its original version for emitted metadata.
                if (JdkModules.supportedVersion(version) && JdkModules.platform().containsKey(canonical))
                    version = "25";
                return super.getOrCreateModule(List.of(canonical.split("\\.")), version);
            }
            @Override protected Module createModule(List<String> name, String version) {
                return models == null ? super.createModule(name, version) : models.createModule(name, version);
            }
        };
        if (models != null) models.initialize(modules, manager);
        Module fallback = manager.getOrCreateModule(List.of("default"), "unversioned");
        fallback.setAvailable(true);
        modules.setDefaultModule(fallback);
        var packages = new TreeMap<String, Package>();
        for (var unit : units) {
            LanguageBootstrap.bind(unit, packages.computeIfAbsent(unit.packageName(),
                    name -> models == null ? LanguageBootstrap.newPackage(fallback, name)
                            : models.sourcePackage(bootstrap ? language : fallback, name)));
            unit.compilationUnit().getUnit().setSupportedBackends(Backend.Java.asSet());
        }
        var visitors = new ArrayList<ModuleVisitor>();
        var descriptors = new ArrayList<CheckedUnit>();
        var roots = new TreeMap<String, Module>();
        for (var unit : units) {
            String filename = unit.compilationUnit().getUnit().getFilename();
            if (!isDescriptor(filename)) continue;
            SemanticPipeline.visit(unit.compilationUnit(), new LiteralVisitor());
            var visitor = new ModuleVisitor(manager, links, packages.get(unit.packageName()), filename.equals("module.ceylon"));
            SemanticPipeline.visit(unit.compilationUnit(), visitor);
            if (visitor.getMainModule() != null) roots.put(unit.packageName(), visitor.getMainModule());
            visitors.add(visitor); descriptors.add(unit);
        }
        // A nested descriptor owns its subtree, independent of source operand order.
        for (var entry : packages.entrySet()) {
            Module owner = bootstrap ? language : fallback;
            int longest = -1;
            for (var root : roots.entrySet())
                if ((entry.getKey().equals(root.getKey()) || entry.getKey().startsWith(root.getKey() + "."))
                        && root.getKey().length() > longest) { owner = root.getValue(); longest = root.getKey().length(); }
            manager.bindPackageToModule(entry.getValue(), owner);
            entry.getValue().setShared(owner.isDefaultModule());
        }
        for (var module : modules.getListOfModules())
            if (module != language) module.addImport(new ModuleImport(null, language, false, false));
        for (int i = 0; i < visitors.size(); i++) {
            var visitor = visitors.get(i); visitor.setPhase(ModuleVisitor.Phase.REMAINING);
            SemanticPipeline.visit(descriptors.get(i).compilationUnit(), visitor);
        }
        if (models != null) models.sourcesBound(units);
    }

    static boolean isDescriptor(String filename) { return filename.equals("module.ceylon") || filename.equals("package.ceylon"); }

    void validateImports() {
        // The running JDK is an explicit platform input, never a repository artifact.
        var platform = JdkModules.platform();
        for (var entry : links.dependencies().entrySet()) {
            var dependency = entry.getKey();
            Module target = dependency.getModule();
            if (JdkModules.supportedVersion(target.getVersion()) && platform.containsKey(target.getNameAsString())) {
                target.setAvailable(true); target.setNativeBackends(Backend.Java.asSet());
            }
            if (!target.isAvailable() && ModelUtil.isForBackend(dependency.getNativeBackends(), Backend.Java))
                for (var node : entry.getValue()) {
                    // Fenix: a removed platform alias is not silently resolved remotely.
                    String requested = node.getImportPath() == null ? target.getNameAsString()
                            : ModelUtil.formatPath(node.getImportPath().getIdentifiers().stream().map(id -> id.getText()).toList());
                    boolean removedAlias = !JdkModules.canonicalName(requested, target.getVersion()).equals(requested);
                    node.addError((removedAlias ? "module not available in this JDK: " : "unavailable module: ")
                            + target.getNameAsString(), 7000);
                }
        }
    }
}
