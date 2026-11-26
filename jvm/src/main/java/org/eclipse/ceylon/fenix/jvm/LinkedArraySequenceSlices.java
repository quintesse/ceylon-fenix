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
    private static final Set<String> NAMES = Set.of("measure", "spanFrom", "spanTo");

    final boolean available;
    private final Type nominal;
    private final Set<Tree.IsCondition> guards = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.Type> guardTypes = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Tree.InvocationExpression> calls = Collections.newSetFromMap(new IdentityHashMap<>());

    LinkedArraySequenceSlices(TypecheckResult checked, boolean available) {
        this.available = available;
        var unit = checked.units().getFirst().compilationUnit().getUnit();
        var owner = (TypeDeclaration) unit.getLanguageModuleDeclaration("ArraySequence");
        nominal = available ? owner.appliedType(null, List.of(unit.getAnythingType())) : null;
        if (available) {
            for (var source : checked.units()) source.compilationUnit().visit(new Visitor() {
                private final Set<Declaration> active = Collections.newSetFromMap(new IdentityHashMap<>());

                @Override public void visit(Tree.IfStatement statement) {
                    var clause = statement.getIfClause();
                    var conditions = clause.getConditionList().getConditions();
                    var condition = conditions.size() == 1 && conditions.getFirst() instanceof Tree.IsCondition test ? test : null;
                    var receiver = condition == null ? null : testedReceiver(condition);
                    if (receiver == null) {
                        super.visit(statement);
                        return;
                    }
                    guards.add(condition);
                    guardTypes.add(condition.getType());
                    clause.getConditionList().visit(this);
                    boolean added = active.add(receiver);
                    clause.getBlock().visit(this);
                    if (added) active.remove(receiver);
                    if (statement.getElseClause() != null) statement.getElseClause().visit(this);
                }

                @Override public void visit(Tree.InvocationExpression call) {
                    if (call.getPrimary() instanceof Tree.QualifiedMemberExpression member && slot(member)
                            && member.getPrimary() instanceof Tree.BaseMemberExpression receiver
                            && active.contains(receiver.getDeclaration()))
                        calls.add(call);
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

    boolean guard(Tree.IsCondition condition) { return guards.contains(condition); }
    boolean guardType(Tree.Type syntax) { return guardTypes.contains(syntax); }
    boolean call(Tree.InvocationExpression call) { return calls.contains(call); }
    boolean nominalView(Type type) { return type.isSubtypeOf(nominal); }
}
