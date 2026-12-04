package org.eclipse.ceylon.compiler.typechecker.analyzer;

import java.util.*;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.ModuleImport;

/** Fenix: descriptor links only. Resolution is against the invocation's explicit inputs. */
public final class ModuleSourceMapper {
    private final Map<Module, Tree.ModuleDescriptor> modules = new IdentityHashMap<>();
    private final Map<ModuleImport, List<Tree.ImportModule>> dependencies = new IdentityHashMap<>();
    public void addLinkBetweenModuleAndNode(Module module, Tree.ModuleDescriptor node) { modules.put(module, node); }
    public void addModuleDependencyDefinition(ModuleImport moduleImport, Tree.ImportModule node) {
        dependencies.computeIfAbsent(moduleImport, key -> new ArrayList<>()).add(node);
    }
    public Map<ModuleImport, List<Tree.ImportModule>> dependencies() { return Collections.unmodifiableMap(dependencies); }
}
