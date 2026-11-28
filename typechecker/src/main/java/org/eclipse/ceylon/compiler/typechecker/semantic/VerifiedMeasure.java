package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;

import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSpan.member;
import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSpan.reference;
import static org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSpan.refines;

/** Checked sites for the pinned original Measure specialization. */
public record VerifiedMeasure(CheckedUnit unit, Tree.ClassDefinition owner, Tree.MethodDeclaration factory,
                              Tree.SmallAsOp guard, Tree.Assertion positive, Tree.AttributeDeclaration first,
                              Tree.AttributeDeclaration size, Tree.QualifiedMemberExpression neighbour,
                              Tree.SpecifierStatement open, Tree.ObjectExpression cursor,
                              Tree.AttributeDeclaration count, Tree.AttributeDeclaration current,
                              Tree.MethodDefinition pull, Tree.LargeAsOp exhausted, Tree.EqualOp firstPull,
                              Tree.Return finished, Tree.Return initial, Tree.Return successor) {
    public static final String SOURCE = LanguageBootstrap.ROOT + "ceylon/language/Measure.ceylon";

    public Tree.Statement collectionBody(String name) {
        return member(owner, name);
    }

    public static VerifiedMeasure verifiedExport(VerifiedLanguageSourceSet.Result selection) {
        var units = selection.units().stream().map(VerifiedLanguageSourceSet.UnitResult::unit).toList();
        var unit = selection.graph().unit("language/src/ceylon/language/Measure.ceylon").unit().compilationUnit().getUnit();
        var module = unit.getPackage().getModule();
        return VerifiedSpan.verified(units, VerifiedNativeNumbers.verified(units, module)).measure();
    }

    static VerifiedMeasure verified(List<CheckedUnit> units, VerifiedNativeNumbers numbers,
                                    Declaration rangeFirst, Declaration rangeLast, Declaration iterator) {
        var source = units.stream().filter(u -> VerifiedLanguageSourceSet.matchesSource(u, SOURCE)).findFirst().orElseThrow();
        var declarations = source.compilationUnit().getDeclarations();
        require(declarations.size() == 2);
        var owner = (Tree.ClassDefinition) declarations.getFirst();
        var factory = (Tree.MethodDeclaration) declarations.getLast();
        var unit = owner.getUnit();
        var model = owner.getDeclarationModel();
        var element = model.getTypeParameters().getFirst().getType();
        var function = factory.getDeclarationModel();
        require(model.isFinal() && model.getExtendedType().isExactly(unit.getSpanType(element))
                && function == unit.getLanguageModuleDeclaration("measure")
                && function.getType().isExactly(unit.getMeasureType(function.getTypeParameters().getFirst().getType())));

        var branch = (Tree.DefaultOp) factory.getSpecifierExpression().getExpression().getTerm();
        var empty = (Tree.ThenOp) branch.getLeftTerm();
        var guard = (Tree.SmallAsOp) empty.getLeftTerm();
        var construction = (Tree.InvocationExpression) branch.getRightTerm();
        require(empty.getRightTerm() instanceof Tree.Tuple tuple && tuple.getTypeModel().isExactly(unit.getEmptyType())
                && construction.getPrimary() instanceof Tree.BaseTypeExpression type && type.getDeclaration() == model);
        var arguments = construction.getPositionalArgumentList().getPositionalArguments();
        var parameters = function.getFirstParameterList().getParameters();
        require(arguments.size() == 2 && parameters.size() == 2
                && reads(guard.getLeftTerm(), parameters.getLast().getModel()) && zero(guard.getRightTerm()));
        for (int i = 0; i < arguments.size(); i++)
            require(reads(((Tree.ListedArgument) arguments.get(i)).getExpression().getTerm(), parameters.get(i).getModel()));

        var first = (Tree.AttributeDeclaration) member(owner, "first");
        var size = (Tree.AttributeDeclaration) member(owner, "size");
        var captured = model.getParameterList().getParameters();
        require(captured.size() == 2 && captured.getFirst().getModel() == first.getDeclarationModel()
                && captured.getLast().getModel() == size.getDeclarationModel() && refines(first.getDeclarationModel(), rangeFirst));
        var positive = (Tree.Assertion) owner.getClassBody().getStatements().get(2);
        var comparison = (Tree.LargerOp) ((Tree.BooleanCondition) condition(positive.getConditionList())).getExpression().getTerm();
        require(reads(comparison.getLeftTerm(), size.getDeclarationModel()) && zero(comparison.getRightTerm()));

        var last = (Tree.SpecifierStatement) member(owner, "last");
        var enumerable = unit.getEnumerableDeclaration();
        var neighbourSlot = enumerable.getDirectMember("neighbour", null, false);
        var successorSlot = enumerable.getDirectMember("successor", null, false);
        var demandLast = (Tree.InvocationExpression) last.getSpecifierExpression().getExpression().getTerm();
        var neighbour = (Tree.QualifiedMemberExpression) demandLast.getPrimary();
        var offsets = demandLast.getPositionalArgumentList().getPositionalArguments();
        require(refines(last.getDeclaration(), rangeLast) && neighbour.getDeclaration() == neighbourSlot
                && reads(neighbour.getPrimary(), first.getDeclarationModel()) && offsets.size() == 1
                && ((Tree.ListedArgument) offsets.getFirst()).getExpression().getTerm() instanceof Tree.DifferenceOp offset
                && reads(offset.getLeftTerm(), size.getDeclarationModel())
                && offset.getRightTerm() instanceof Tree.NaturalLiteral one && one.getText().equals("1"));
        for (var slot : List.of(neighbourSlot, successorSlot)) {
            var nativeMember = numbers.integer().getDirectMember(slot.getName(), null, false);
            require(nativeMember.isNative() && refines(nativeMember, slot));
        }

        var open = (Tree.SpecifierStatement) member(owner, "iterator");
        var opening = (Function) open.getDeclaration();
        require(refines(opening, iterator) && opening.getType().isExactly(unit.getIteratorType(element)));
        var cursor = (Tree.ObjectExpression) open.getSpecifierExpression().getExpression().getTerm();
        require(cursor.getAnonymousClass().getType().getSupertype(unit.getIteratorDeclaration()).isExactly(unit.getIteratorType(element)));
        var statements = cursor.getClassBody().getStatements();
        require(statements.size() == 4);
        var count = (Tree.AttributeDeclaration) statements.getFirst();
        var current = (Tree.AttributeDeclaration) statements.get(1);
        var pull = (Tree.MethodDefinition) statements.get(2);
        require(count.getDeclarationModel().isVariable() && current.getDeclarationModel().isVariable()
                && zero(count.getSpecifierOrInitializerExpression().getExpression().getTerm())
                && reference(current, first.getDeclarationModel()) != null
                && refines(pull.getDeclarationModel(), unit.getIteratorDeclaration().getDirectMember("next", null, false)));
        var testCount = (Tree.IfStatement) pull.getBlock().getStatements().getFirst();
        var exhausted = (Tree.LargeAsOp) ((Tree.BooleanCondition) condition(testCount.getIfClause().getConditionList())).getExpression().getTerm();
        var finished = (Tree.Return) testCount.getIfClause().getBlock().getStatements().getFirst();
        var testFirst = (Tree.IfStatement) testCount.getElseClause().getBlock().getStatements().getFirst();
        var firstPull = (Tree.EqualOp) ((Tree.BooleanCondition) condition(testFirst.getIfClause().getConditionList())).getExpression().getTerm();
        var initial = (Tree.Return) testFirst.getIfClause().getBlock().getStatements().getFirst();
        var successor = (Tree.Return) testFirst.getElseClause().getBlock().getStatements().getFirst();
        require(reads(exhausted.getLeftTerm(), count.getDeclarationModel()) && reads(exhausted.getRightTerm(), size.getDeclarationModel())
                && reads(finished.getExpression().getTerm(), unit.getLanguageModuleDeclaration("finished"))
                && firstPull.getLeftTerm() instanceof Tree.PostfixIncrementOp advance
                && reads(advance.getTerm(), count.getDeclarationModel()) && zero(firstPull.getRightTerm())
                && reads(initial.getExpression().getTerm(), current.getDeclarationModel())
                && successor.getExpression().getTerm() instanceof Tree.IncrementOp step
                && reads(step.getTerm(), current.getDeclarationModel()));
        return new VerifiedMeasure(source, owner, factory, guard, positive, first, size, neighbour, open, cursor,
                count, current, pull, exhausted, firstPull, finished, initial, successor);
    }

    private static Tree.Condition condition(Tree.ConditionList list) {
        require(list.getConditions().size() == 1);
        return list.getConditions().getFirst();
    }

    private static boolean reads(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression member && member.getDeclaration() == declaration;
    }

    private static boolean zero(Tree.Term term) {
        return term instanceof Tree.NaturalLiteral literal && literal.getText().equals("0");
    }

    private static void require(boolean condition) {
        if (!condition) throw new IllegalStateException("Unexpected checked Measure declaration or body");
    }
}
