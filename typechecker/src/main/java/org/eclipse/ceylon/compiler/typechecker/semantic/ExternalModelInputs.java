package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.model.typechecker.model.Modules;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Package;
import org.eclipse.ceylon.model.typechecker.util.ModuleManager;

/** Compiler bridge for invocation-owned binary models, installed before declaration analysis. */
public interface ExternalModelInputs {
    void initialize(Modules modules, ModuleManager registry);
    Module createModule(List<String> name, String version);
    Package sourcePackage(Module module, String name);
    void sourcesBound(List<CheckedUnit> units);
}
