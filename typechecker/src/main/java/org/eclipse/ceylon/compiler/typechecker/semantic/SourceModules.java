package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.lang.module.ModuleFinder;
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
    private final ModuleManager manager = new ModuleManager() {
        { setModules(SourceModules.this.modules); }
        @Override public Module getOrCreateModule(List<String> name, String version) {
            return super.getOrCreateModule(List.of(JdkModules.canonicalName(String.join(".", name), version).split("\\.")), version);
        }
    };
    private final ModuleSourceMapper links = new ModuleSourceMapper();

    SourceModules(LanguageBootstrap.Model language, List<CheckedUnit> units) {
        modules.setLanguageModule(language.module());
        modules.getListOfModules().add(language.module());
        Module fallback = manager.getOrCreateModule(List.of("default"), "unversioned");
        fallback.setAvailable(true);
        modules.setDefaultModule(fallback);
        var packages = new TreeMap<String, Package>();
        for (var unit : units) {
            LanguageBootstrap.bind(unit, packages.computeIfAbsent(unit.packageName(),
                    name -> LanguageBootstrap.newPackage(fallback, name)));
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
            Module owner = fallback;
            int longest = -1;
            for (var root : roots.entrySet())
                if ((entry.getKey().equals(root.getKey()) || entry.getKey().startsWith(root.getKey() + "."))
                        && root.getKey().length() > longest) { owner = root.getValue(); longest = root.getKey().length(); }
            manager.bindPackageToModule(entry.getValue(), owner);
            entry.getValue().setShared(owner.isDefaultModule());
        }
        for (var module : modules.getListOfModules())
            if (module != language.module()) module.addImport(new ModuleImport(null, language.module(), false, false));
        for (int i = 0; i < visitors.size(); i++) {
            var visitor = visitors.get(i); visitor.setPhase(ModuleVisitor.Phase.REMAINING);
            SemanticPipeline.visit(descriptors.get(i).compilationUnit(), visitor);
        }
    }

    static boolean isDescriptor(String filename) { return filename.equals("module.ceylon") || filename.equals("package.ceylon"); }

    void validateImports() {
        // The running JDK is an explicit platform input, never a repository artifact.
        var platform = ModuleFinder.ofSystem();
        for (var entry : links.dependencies().entrySet()) {
            var dependency = entry.getKey();
            Module target = dependency.getModule();
            if (JdkModules.supportedVersion(target.getVersion()) && platform.find(target.getNameAsString()).isPresent()) {
                target.setAvailable(true); target.setNativeBackends(Backend.Java.asSet());
            }
            if (!target.isAvailable() && ModelUtil.isForBackend(dependency.getNativeBackends(), Backend.Java))
                for (var node : entry.getValue()) node.addError("unavailable module: " + target.getNameAsString(), 7000);
        }
    }
}
