package org.eclipse.ceylon.fenix.jvm;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import org.eclipse.ceylon.compiler.typechecker.semantic.TypecheckResult;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.compiler.typechecker.tree.Visitor;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Checked receiver proofs for the selected ArraySequence virtual slices. */
final class LinkedArraySequenceSlices {
    static final ScalarIr.Reference ARRAY_SEQUENCE = new ScalarIr.Reference(SelectedSequenceRuntimeProduct.ARRAY_SEQUENCE);
    static final ScalarIr.Reference SLICES = new ScalarIr.Reference(SelectedSequenceRuntimeProduct.SLICE_INTERFACE);
    static final ScalarIr.Reference SPAN_VIEWS = new ScalarIr.Reference(SelectedSpanRuntimeProduct.OWNER);
    private static final Set<String> SPAN_CALLS = Set.of("span", "sublist");
    private static final Set<String> NAMES = Set.of("measure", "spanFrom", "spanTo");

    final boolean available;
    final boolean spansAvailable;
    private final Type nominal;
    private final Set<Tree.IsCondition> guards = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.Type> guardTypes = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.InvocationExpression> calls = Collections.newSetFromMap(new IdentityHashMap<>());

    private final Set<Tree.InvocationExpression> spanCalls = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.QualifiedMemberExpression> reversals = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.NonemptyCondition> viewGuards = Collections.newSetFromMap(new IdentityHashMap<>());

    LinkedArraySequenceSlices(TypecheckResult checked, boolean available, boolean spansAvailable) {
        this.available = available;
        this.spansAvailable = spansAvailable;
        var unit = checked.units().getFirst().compilationUnit().getUnit();
        var owner = (TypeDeclaration) unit.getLanguageModuleDeclaration("ArraySequence");
        nominal = available ? owner.appliedType(null, List.of(unit.getAnythingType())) : null;
        if (available) {
            for (var source : checked.units()) source.compilationUnit().visit(new Visitor() {
                private final Set<Declaration> active = Collections.newSetFromMap(new IdentityHashMap<>());
                private final Set<Declaration> views = Collections.newSetFromMap(new IdentityHashMap<>());

                @Override public void visit(Tree.IfStatement statement) {
                    var clause = statement.getIfClause();
                    var conditions = clause.getConditionList().getConditions();
                    var condition = conditions.size() == 1 && conditions.getFirst() instanceof Tree.IsCondition test ? test : null;
                    var receiver = condition == null ? null : testedReceiver(condition);
                    if (receiver != null) {
                        guards.add(condition);
                        guardTypes.add(condition.getType());
                        visitGuarded(statement, active, receiver);
                    } else if (spansAvailable && conditions.size() == 1
                            && conditions.getFirst() instanceof Tree.NonemptyCondition test && !test.getNot()
                            && test.getVariable() instanceof Tree.Variable variable && variable.getSpecifierExpression() != null
                            && !variable.getDeclarationModel().isVariable()
                            && viewResult(variable.getSpecifierExpression().getExpression().getTerm())) {
                        viewGuards.add(test);
                        visitGuarded(statement, views, variable.getDeclarationModel());
                    } else {
                        super.visit(statement);
                    }
                }

                private void visitGuarded(Tree.IfStatement statement, Set<Declaration> proofs, Declaration receiver) {
                    var clause = statement.getIfClause();
                    clause.getConditionList().visit(this);
                    boolean added = proofs.add(receiver);
                    clause.getBlock().visit(this);
                    if (added) proofs.remove(receiver);
                    if (statement.getElseClause() != null) statement.getElseClause().visit(this);
                }

                private boolean proven(Tree.Term receiver) {
                    if (receiver instanceof Tree.BaseMemberExpression read)
                        return active.contains(read.getDeclaration()) || views.contains(read.getDeclaration());
                    return receiver instanceof Tree.QualifiedMemberExpression member && sequenceSlot(member, "reversed")
                            && proven(member.getPrimary());
                }

                private boolean viewResult(Tree.Term result) {
                    if (result instanceof Tree.InvocationExpression invocation)
                        return invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member
                                && sequenceSlot(member, "sublist") && proven(member.getPrimary());
                    return result instanceof Tree.QualifiedMemberExpression member && sequenceSlot(member, "rest")
                            && proven(member.getPrimary());
                }

                @Override public void visit(Tree.QualifiedMemberExpression member) {
                    if (spansAvailable && sequenceSlot(member, "reversed") && proven(member.getPrimary()))
                        reversals.add(member);
                    super.visit(member);
                }

                @Override public void visit(Tree.InvocationExpression call) {
                    if (call.getPrimary() instanceof Tree.QualifiedMemberExpression member && slot(member)
                            && member.getPrimary() instanceof Tree.BaseMemberExpression receiver
                            && active.contains(receiver.getDeclaration()))
                        calls.add(call);
                    if (spansAvailable && call.getPrimary() instanceof Tree.QualifiedMemberExpression member
                            && spanSlot(member) && proven(member.getPrimary()))
                        spanCalls.add(call);
                    super.visit(call);
                }
            });
        }
    }

    private Declaration testedReceiver(Tree.IsCondition condition) {
        if (condition.getNot() || !condition.getType().getTypeModel().isExactly(nominal)
                || !(condition.getVariable() instanceof Tree.Variable variable)
                || variable.getSpecifierExpression() == null
                || !(variable.getSpecifierExpression().getExpression().getTerm() instanceof Tree.BaseMemberExpression read)
                || !(read.getDeclaration() instanceof Value receiver) || receiver.isVariable() || !receiver.isParameter()
                || !LinkedSingleton.OPTIONAL_SEQUENCE.equals(LinkedSingleton.carrier(read.getTypeModel(), true))) return null;
        return receiver;
    }

    static boolean slot(Tree.QualifiedMemberExpression member) {
        var slot = member.getDeclaration();
        var sequence = member.getUnit().getSequenceDeclaration();
        return slot != null && !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                && NAMES.contains(slot.getName()) && slot == sequence.getDirectMember(slot.getName(), null, false)
                && LinkedSingleton.OPTIONAL_SEQUENCE.equals(LinkedSingleton.carrier(member.getPrimary().getTypeModel(), true));
    }

    static boolean spanSlot(Tree.QualifiedMemberExpression member) {
        return member.getDeclaration() != null && SPAN_CALLS.contains(member.getDeclaration().getName())
                && sequenceSlot(member, member.getDeclaration().getName());
    }

    private static boolean sequenceSlot(Tree.QualifiedMemberExpression member, String name) {
        var sequence = member.getUnit().getSequenceDeclaration();
        return member.getDeclaration() != null && member.getDeclaration() == sequence.getDirectMember(name, null, false)
                && !member.getStaticMethodReference() && member.getMemberOperator() instanceof Tree.MemberOp
                && LinkedSingleton.OPTIONAL_SEQUENCE.equals(LinkedSingleton.carrier(member.getPrimary().getTypeModel(), true));
    }

    boolean spanCall(Tree.InvocationExpression call) { return spanCalls.contains(call); }
    boolean reversal(Tree.QualifiedMemberExpression member) { return reversals.contains(member); }
    boolean viewGuard(Tree.NonemptyCondition condition) { return viewGuards.contains(condition); }

    boolean guard(Tree.IsCondition condition) { return guards.contains(condition); }
    boolean guardType(Tree.Type syntax) { return guardTypes.contains(syntax); }
    boolean call(Tree.InvocationExpression call) { return calls.contains(call); }
    boolean nominalView(Type type) { return type.isSubtypeOf(nominal); }
}
