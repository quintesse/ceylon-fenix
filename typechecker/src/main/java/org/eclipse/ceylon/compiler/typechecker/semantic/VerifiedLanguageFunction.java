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
        public String source() { return "org/eclipse/ceylon/fenix/bootstrap/ceylon/language/" + (name.equals("increasing") ? "byIncreasing" : name.equals("decreasing") ? "byDecreasing" : name) + ".ceylon"; }
    }
    public static final List<Descriptor> DESCRIPTORS = List.of(
            new Descriptor("not", 716, SHA256),
            new Descriptor("and", 784, "75a9c1ffeba9627377ac9be196f2046b9c8b21af9c0a5f5993f761bb4fc42fee"),
            new Descriptor("or", 782, "42ecb0c301b9fea546d0647e514a4041e542a83631b9028820b7bc326e868ff6"),
            new Descriptor("identical", 863, "b9404ebd2173c464d2589a8ac13ce097c65c916a13ce0c1888c6affd21757519"),
            new Descriptor("increasing",2478,"ef28d5c6c9b8cd553be10ef3114cb55fa41c1a276962d435ada56b4e786a675b"),
            new Descriptor("decreasing",2476,"08c194e38d1e6d902db393f02a36d658e1869b076f7b8c8fe56fdd588724dbd8"),
            new Descriptor("smallest",1249,"5a0472a43ae14a5e1b57bf20b9bbf1fb9a6746ef089a2a5dfd26afa73ea4d9cf"),
            new Descriptor("largest",1244,"9d9eddf090f87ffd58720ca1b828238b71f56e51f867e6a1a705ac0ab2d3fdde"));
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
        var matches = declarations.stream().filter(d -> d.getDeclarationModel() == module.getPackage("ceylon.language").getDirectMember(descriptor.name(), null, false)).toList();
        boolean partial = descriptor.name().equals("increasing") || descriptor.name().equals("decreasing");
        if (declarations.size() != (partial ? 4 : 1) || matches.size() != 1
                || !(matches.getFirst() instanceof Tree.MethodDeclaration method) || !method.getDeclarationModel().isShared())
            throw new IllegalStateException("Unexpected pinned " + descriptor.name() + " declaration");
        if (naturalOrderName(descriptor.name())) verifyNaturalOrder(method, module);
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
    public static boolean naturalOrderName(String name) {
        return List.of("increasing", "decreasing", "smallest", "largest").contains(name);
    }
    private static void verifyNaturalOrder(Tree.MethodDeclaration method, Module module) {
        var f = method.getDeclarationModel();
        var pkg = module.getPackage("ceylon.language");
        if (f.getTypeParameters().size()!=1 || f.getParameterLists().size()!=1) throw new IllegalStateException("Unexpected ordering signature");
        var t=f.getTypeParameters().getFirst(); var ps=f.getFirstParameterList().getParameters();
        if (t.getSatisfiedTypes().size()!=1 || t.getSatisfiedTypes().getFirst().getDeclaration()!=pkg.getDirectMember("Comparable",null,false)
                || t.getSatisfiedTypes().getFirst().getTypeArgumentList().size()!=1
                || t.getSatisfiedTypes().getFirst().getTypeArgumentList().getFirst().getDeclaration()!=t
                || ps.size()!=2 || ps.stream().anyMatch(p -> p.getType().getDeclaration()!=t || p.isDefaulted() || p.isSequenced())
                || f.getType().getDeclaration() != (List.of("smallest","largest").contains(f.getName()) ? t : pkg.getDirectMember("Comparison",null,false)))
            throw new IllegalStateException("Unexpected ordering binding");
        var expression=method.getSpecifierExpression().getExpression().getTerm();
        if (f.getName().equals("increasing") || f.getName().equals("decreasing")) {
            if (!(expression instanceof Tree.CompareOp op)) throw new IllegalStateException("Unexpected comparator expression");
            int first=f.getName().equals("increasing")?0:1;
            operand(op.getLeftTerm(),ps.get(first).getModel());
            operand(op.getRightTerm(),ps.get(1-first).getModel());
        } else {
            if (!(expression instanceof Tree.IfExpression conditional)
                    || conditional.getIfClause().getConditionList().getConditions().size()!=1
                    || !(conditional.getIfClause().getConditionList().getConditions().getFirst() instanceof Tree.BooleanCondition condition)
                    || !(condition.getExpression().getTerm() instanceof Tree.OrOp or)
                    || !(or.getLeftTerm() instanceof Tree.NotEqualOp self)
                    || !(or.getRightTerm() instanceof Tree.BinaryOperatorExpression order)
                    || (f.getName().equals("smallest") ? !(order instanceof Tree.SmallerOp) : !(order instanceof Tree.LargerOp)))
                throw new IllegalStateException("Unexpected extremum expression");
            operand(self.getLeftTerm(),ps.get(0).getModel()); operand(self.getRightTerm(),ps.get(0).getModel());
            operand(order.getLeftTerm(),ps.get(1).getModel()); operand(order.getRightTerm(),ps.get(0).getModel());
            operand(conditional.getIfClause().getExpression().getTerm(),ps.get(1).getModel());
            operand(conditional.getElseClause().getExpression().getTerm(),ps.get(0).getModel());
        }
    }
    private static void operand(Tree.Term term, org.eclipse.ceylon.model.typechecker.model.Declaration expected) {
        if (!(term instanceof Tree.BaseMemberExpression read) || read.getDeclaration()!=expected)
            throw new IllegalStateException("Unexpected ordering operand binding");
    }
    public CheckedUnit unit() { return unit; }
    public Tree.MethodDeclaration method() { return method; }
    public Function declaration() { return method.getDeclarationModel(); }
}
