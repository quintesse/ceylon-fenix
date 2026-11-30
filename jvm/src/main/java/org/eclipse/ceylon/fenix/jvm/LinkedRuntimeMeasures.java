package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSpan;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;

/** Identifies immutable measure results whose only uses are guarded scalar reads. */
final class LinkedRuntimeMeasures extends Visitor {
    static final ScalarIr.Reference RESULT = new ScalarIr.Reference(LanguageRuntime.SEQUENTIAL);
    static final ScalarIr.Reference RANGE = new ScalarIr.Reference(LinkedRuntimeIteration.RANGE_OWNER);

    private final VerifiedSpan types;
    private final List<Tree.AttributeDeclaration> candidates = new ArrayList<>();
    private final Map<Declaration, List<Tree.BaseMemberExpression>> uses = new IdentityHashMap<>();
    private final Map<Tree.BaseMemberExpression, Tree.Variable> guards = new IdentityHashMap<>();
    private final Set<Tree.BaseMemberExpression> indices = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Node> selected = Collections.newSetFromMap(new IdentityHashMap<>());

    LinkedRuntimeMeasures(VerifiedSpan types) {
        this.types = types;
    }

    @Override public void visit(Tree.AttributeDeclaration node) {
        var declaration = node.getDeclarationModel();
        var initializer = node.getSpecifierOrInitializerExpression();
        if (!declaration.isVariable() && !declaration.isLate() && !declaration.isToplevel() && !declaration.isClassOrInterfaceMember()
                && initializer != null && !(initializer instanceof Tree.LazySpecifierExpression)
                && ungroup(initializer.getExpression()) instanceof Tree.SegmentOp measure
                && types.integerRangeOrEmpty(measure.getTypeModel()) && types.integerRangeOrEmpty(declaration.getType())
                && measure.getUnit().getIntegerType().isExactly(measure.getLeftTerm().getTypeModel())
                && measure.getUnit().getIntegerType().isExactly(measure.getRightTerm().getTypeModel()))
            candidates.add(node);
        super.visit(node);
    }

    @Override public void visit(Tree.IfStatement node) {
        var conditions = node.getIfClause().getConditionList().getConditions();
        if (conditions.size() == 1 && conditions.getFirst() instanceof Tree.IsCondition guard && !guard.getNot()
                && types.integerRange(guard.getType().getTypeModel()) && guard.getVariable() instanceof Tree.Variable binding
                && binding.getSpecifierExpression() != null
                && ungroup(binding.getSpecifierExpression().getExpression()) instanceof Tree.BaseMemberExpression receiver)
            guards.put(receiver, binding);
        super.visit(node);
    }

    @Override public void visit(Tree.IndexExpression node) {
        if (!node.getAssigned() && node.getElementOrRange() instanceof Tree.Element key
                && node.getUnit().getIntegerType().isExactly(key.getExpression().getTypeModel())
                && ungroup(node.getPrimary()) instanceof Tree.BaseMemberExpression receiver)
            indices.add(receiver);
        super.visit(node);
    }

    @Override public void visit(Tree.BaseMemberExpression node) {
        uses.computeIfAbsent(node.getDeclaration(), ignored -> new ArrayList<>()).add(node);
        super.visit(node);
    }

    Set<Node> select() {
        for (var candidate : candidates) {
            var reads = uses.getOrDefault(candidate.getDeclarationModel(), List.of());
            if (reads.isEmpty() || !reads.stream().allMatch(this::guardedIndex)) continue;
            selectTerm(candidate.getSpecifierOrInitializerExpression().getExpression());
            selected.add(candidate.getType());
            for (var read : reads) {
                var view = guards.get(read);
                selectTerm(view.getSpecifierExpression().getExpression());
                selected.add(view.getType());
                selected.addAll(uses.get(view.getDeclarationModel()));
            }
        }
        return selected;
    }

    private boolean guardedIndex(Tree.BaseMemberExpression read) {
        var view = guards.get(read);
        if (view == null) return false;
        var usesOfView = uses.getOrDefault(view.getDeclarationModel(), List.of());
        return !usesOfView.isEmpty() && usesOfView.stream().allMatch(indices::contains);
    }

    private void selectTerm(Tree.Term term) {
        selected.add(term);
        while (term instanceof Tree.Expression wrapper) {
            term = wrapper.getTerm();
            selected.add(term);
        }
    }

    private static Tree.Term ungroup(Tree.Term term) {
        while (term instanceof Tree.Expression wrapper) term = wrapper.getTerm();
        return term;
    }
}
