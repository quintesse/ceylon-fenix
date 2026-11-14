package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Invocation-owned capability created only after parsing pinned bytes and checking the full bootstrap. */
public final class VerifiedLanguageFunction {
    public static final String SOURCE = "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/not.ceylon";
    public static final String SHA256 = "b6330e80fa5f72f9921baa7f14e00b6ba5cf65456e1a40b28d50e53801efd584";
    private final CheckedUnit unit;
    private final Tree.MethodDeclaration method;
    private VerifiedLanguageFunction(CheckedUnit unit, Tree.MethodDeclaration method) {
        this.unit = unit; this.method = method;
    }
    static VerifiedLanguageFunction not(List<CheckedUnit> units, Module module) {
        var selected = units.stream().filter(u -> u.sourceName().equals(SOURCE)).toList();
        if (selected.size() != 1) throw new IllegalStateException("Expected sole pinned not unit");
        var unit = selected.getFirst();
        var declarations = unit.compilationUnit().getDeclarations();
        if (declarations.size() != 1 || !(declarations.getFirst() instanceof Tree.MethodDeclaration method)
                || !method.getDeclarationModel().isShared()
                || method.getDeclarationModel() != module.getPackage("ceylon.language").getDirectMember("not", null, false))
            throw new IllegalStateException("Unexpected pinned not declaration");
        return new VerifiedLanguageFunction(unit, method);
    }
    public CheckedUnit unit() { return unit; }
    public Tree.MethodDeclaration method() { return method; }
    public Function declaration() { return method.getDeclarationModel(); }
}
