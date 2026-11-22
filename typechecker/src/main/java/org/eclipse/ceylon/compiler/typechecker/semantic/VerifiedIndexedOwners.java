package org.eclipse.ceylon.compiler.typechecker.semantic;

import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.TypeParameter;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** The retained indexed refinements of the pinned Empty and Singleton owners. */
public record VerifiedIndexedOwners(Tree.AttributeDeclaration empty, VerifiedSequences.Owner singleton,
        TypeParameter element, Tree.ParameterDeclaration parameter, Value captured, Tree.SpecifierStatement indexed,
        Tree.SequenceEnumeration result, Cursor cursor) {
    public record Cursor(Tree.MethodDeclaration iterator, Tree.ObjectExpression object, Tree.AttributeDeclaration done,
            Tree.MethodDefinition next, Tree.IfStatement test, Tree.BooleanCondition condition,
            Tree.Return exhausted, Tree.SpecifierStatement advance, Tree.Return item) {}

    static VerifiedIndexedOwners verify(VerifiedSequences.Owner empty, VerifiedSequences.Owner singleton,
            Interface iterable) {
        var emptyIndexed = (Tree.AttributeDeclaration) body(empty, "indexed");
        var emptyModel = emptyIndexed.getDeclarationModel();
        var unit = emptyModel.getUnit();
        var root = iterable.getDirectMember("indexed", null, false);
        require(refinement(emptyModel, root) && emptyModel.getType().isExactly(unit.getEmptyType())
                && emptyIndexed.getSpecifierOrInitializerExpression().getExpression().getTerm() instanceof Tree.This);
        var klass = (Tree.ClassDefinition) singleton.syntax();
        var model = klass.getDeclarationModel();
        require(model.isFinal() && model.getTypeParameters().size() == 1 && model.getParameterList().getParameters().size() == 1);
        var element = model.getTypeParameters().getFirst();
        var parameter = (Tree.ParameterDeclaration) klass.getParameterList().getParameters().getFirst();
        var captured = (Value) model.getParameterList().getParameters().getFirst().getModel();
        require(element.isCovariant() && captured.isParameter() && !captured.isVariable()
                && captured.getType().isExactly(element.getType())
                && captured.getInitializerParameter() == parameter.getParameterModel());

        var indexed = (Tree.SpecifierStatement) body(singleton, "indexed");
        var indexedModel = (Value) indexed.getDeclaration();
        var entry = unit.getEntryType(unit.getIntegerType(), element.getType());
        var result = (Tree.SequenceEnumeration) indexed.getSpecifierExpression().getExpression().getTerm();
        require(refinement(indexedModel, root) && indexedModel.getType().isExactly(unit.getNonemptyIterableType(entry))
                && result.getTypeModel().isExactly(indexedModel.getType())
                && result.getSequencedArgument().getPositionalArguments().size() == 1);
        var listed = (Tree.ListedArgument) result.getSequencedArgument().getPositionalArguments().getFirst();
        var record = (Tree.EntryOp) listed.getExpression().getTerm();
        require(record.getLeftTerm() instanceof Tree.NaturalLiteral zero && zero.getText().equals("0")
                && read(record.getRightTerm(), captured) && record.getTypeModel().isExactly(entry));

        var iterator = (Tree.MethodDeclaration) body(singleton, "iterator");
        var iteratorModel = iterator.getDeclarationModel();
        var object = (Tree.ObjectExpression) iterator.getSpecifierExpression().getExpression().getTerm();
        var statements = object.getClassBody().getStatements();
        require(refinement(iteratorModel, iterable.getDirectMember("iterator", null, false))
                && iteratorModel.getType().isExactly(unit.getIteratorType(element.getType())) && statements.size() == 3);
        var done = (Tree.AttributeDeclaration) statements.getFirst();
        var state = done.getDeclarationModel();
        var next = (Tree.MethodDefinition) statements.get(1);
        var nextModel = next.getDeclarationModel();
        require(state.isVariable() && state.getType().isExactly(unit.getBooleanType())
                && read(done.getSpecifierOrInitializerExpression().getExpression().getTerm(), unit.getFalseValueDeclaration())
                && refinement(nextModel, unit.getIteratorDeclaration().getDirectMember("next", null, false))
                && next.getBlock().getStatements().size() == 1);
        var test = (Tree.IfStatement) next.getBlock().getStatements().getFirst();
        require(test.getIfClause().getConditionList().getConditions().size() == 1
                && test.getIfClause().getBlock().getStatements().size() == 1
                && test.getElseClause().getBlock().getStatements().size() == 2);
        var condition = (Tree.BooleanCondition) test.getIfClause().getConditionList().getConditions().getFirst();
        var exhausted = (Tree.Return) test.getIfClause().getBlock().getStatements().getFirst();
        var alternative = test.getElseClause().getBlock().getStatements();
        var advance = (Tree.SpecifierStatement) alternative.getFirst();
        var item = (Tree.Return) alternative.getLast();
        require(read(condition.getExpression().getTerm(), state)
                && read(exhausted.getExpression().getTerm(), unit.getLanguageModuleDeclaration("finished"))
                && read(advance.getBaseMemberExpression(), state)
                && read(advance.getSpecifierExpression().getExpression().getTerm(), unit.getTrueValueDeclaration())
                && read(item.getExpression().getTerm(), captured));
        return new VerifiedIndexedOwners(emptyIndexed, singleton, element, parameter, captured, indexed, result,
                new Cursor(iterator, object, done, next, test, condition, exhausted, advance, item));
    }

    private static Tree.Statement body(VerifiedSequences.Owner owner, String name) {
        var member = owner.declaration().getDirectMember(name, null, false);
        return owner.bodies().stream().filter(node -> VerifiedSequences.declaration(node) == member).findFirst().orElseThrow();
    }

    private static boolean refinement(Declaration member, Declaration root) {
        return member.isShared() && member.isActual() && !member.isFormal() && member.getRefinedDeclaration() == root;
    }

    private static boolean read(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression member && member.getDeclaration() == declaration;
    }

    private static void require(boolean condition) {
        if (!condition) throw new IllegalStateException("Pinned indexed owner declaration mismatch");
    }
}
