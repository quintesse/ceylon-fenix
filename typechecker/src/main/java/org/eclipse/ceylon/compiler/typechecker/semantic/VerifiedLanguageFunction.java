package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Invocation-owned capability created only after parsing pinned bytes and checking the full bootstrap. */
public final class VerifiedLanguageFunction {
    public static final String SOURCE = "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/not.ceylon";
    public static final String SHA256 = "b6330e80fa5f72f9921baa7f14e00b6ba5cf65456e1a40b28d50e53801efd584";
    public record Descriptor(String name, int bytes, String sha256) {
        public String source() { return "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/" + name + ".ceylon"; }
    }
    public static final List<Descriptor> DESCRIPTORS = List.of(
            new Descriptor("not", 716, SHA256),
            new Descriptor("and", 784, "75a9c1ffeba9627377ac9be196f2046b9c8b21af9c0a5f5993f761bb4fc42fee"),
            new Descriptor("or", 782, "42ecb0c301b9fea546d0647e514a4041e542a83631b9028820b7bc326e868ff6"),
            new Descriptor("identical", 863, "b9404ebd2173c464d2589a8ac13ce097c65c916a13ce0c1888c6affd21757519"));
    private final CheckedUnit unit;
    private final Tree.MethodDeclaration method;
    private VerifiedLanguageFunction(CheckedUnit unit, Tree.MethodDeclaration method) {
        this.unit = unit; this.method = method;
    }
    static VerifiedLanguageFunction verified(Descriptor descriptor, List<CheckedUnit> units, Module module) {
        var selected = units.stream().filter(u -> u.sourceName().equals(descriptor.source())).toList();
        if (selected.size() != 1) throw new IllegalStateException("Expected sole pinned " + descriptor.name() + " unit");
        var unit = selected.getFirst();
        var declarations = unit.compilationUnit().getDeclarations();
        if (declarations.size() != 1 || !(declarations.getFirst() instanceof Tree.MethodDeclaration method)
                || !method.getDeclarationModel().isShared()
                || method.getDeclarationModel() != module.getPackage("ceylon.language").getDirectMember(descriptor.name(), null, false))
            throw new IllegalStateException("Unexpected pinned " + descriptor.name() + " declaration");
        if (descriptor.name().equals("identical")) {
            var model = unit.compilationUnit().getUnit();
            var parameters = method.getParameterLists().getFirst().getParameters();
            if (method.getParameterLists().size() != 1 || parameters.size() != 2
                    || !(method.getSpecifierExpression().getExpression().getTerm() instanceof Tree.IdenticalOp op)
                    || !(op.getLeftTerm() instanceof Tree.BaseMemberExpression left)
                    || !(op.getRightTerm() instanceof Tree.BaseMemberExpression right)
                    || left.getDeclaration() != parameters.get(0).getParameterModel().getModel()
                    || right.getDeclaration() != parameters.get(1).getParameterModel().getModel()
                    || parameters.stream().anyMatch(p -> !p.getParameterModel().getType().isExactly(model.getIdentifiableType())))
                throw new IllegalStateException("Unexpected pinned identical parameter binding");
        }
        return new VerifiedLanguageFunction(unit, method);
    }
    public CheckedUnit unit() { return unit; }
    public Tree.MethodDeclaration method() { return method; }
    public Function declaration() { return method.getDeclarationModel(); }
}
