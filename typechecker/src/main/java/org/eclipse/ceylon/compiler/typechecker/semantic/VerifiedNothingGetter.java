package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Invocation-owned capability for the complete, byte-pinned nothing getter. */
public final class VerifiedNothingGetter {
    public static final String SOURCE = LanguageBootstrap.ROOT + "ceylon/language/nothing.ceylon";
    static final int BYTES = 858;
    static final String SHA256 = "4a3eb129d7c7ae28d59485a1705cb31b23f3188ee1073bc89c93e7841969282b";

    private final CheckedUnit unit;
    private final Tree.AttributeGetterDefinition getter;
    private final Tree.Assertion assertion;
    private final String sourceText;

    private VerifiedNothingGetter(CheckedUnit unit, Tree.AttributeGetterDefinition getter,
                                  Tree.Assertion assertion, String sourceText) {
        this.unit = unit;
        this.getter = getter;
        this.assertion = assertion;
        this.sourceText = sourceText;
    }

    static VerifiedNothingGetter verified(List<CheckedUnit> units, Module module, String sourceText) {
        var unit = units.stream().filter(u -> u.sourceName().equals(SOURCE)).findFirst().orElseThrow();
        var declarations = unit.compilationUnit().getDeclarations();
        var pkg = module.getPackage("ceylon.language");
        if (declarations.size() != 1 || !(declarations.getFirst() instanceof Tree.AttributeGetterDefinition getter)
                || getter.getDeclarationModel() != pkg.getDirectMember("nothing", null, false))
            throw new IllegalStateException("Unexpected pinned nothing declaration");
        var model = getter.getDeclarationModel();
        var body = getter.getBlock();
        var statements = body.getStatements();
        if (!model.isShared() || !model.isToplevel() || !model.isTransient() || model.isVariable()
                || model.isLate() || model.getSetter() != null || !model.getType().isNothing()
                || !body.getDefinitelyReturns() || body.getImportList() != null
                || statements.size() != 1 || !(statements.getFirst() instanceof Tree.Assertion assertion))
            throw new IllegalStateException("Unexpected pinned nothing getter");
        var metadata = assertion.getAnnotationList();
        var description = metadata.getAnonymousAnnotation();
        var conditions = assertion.getConditionList().getConditions();
        if (!metadata.getAnnotations().isEmpty()
                || description == null || description.getStringLiteral() == null
                || !description.getStringLiteral().getText().equals("nothing may not be evaluated")
                || conditions.size() != 1 || !(conditions.getFirst() instanceof Tree.BooleanCondition condition)
                || !(condition.getExpression().getTerm() instanceof Tree.BaseMemberExpression read)
                || read.getDeclaration() != unit.compilationUnit().getUnit().getFalseValueDeclaration())
            throw new IllegalStateException("Unexpected pinned nothing assertion");
        return new VerifiedNothingGetter(unit, getter, assertion, sourceText);
    }

    public CheckedUnit unit() { return unit; }
    public Tree.AttributeGetterDefinition getter() { return getter; }
    public Tree.Assertion assertion() { return assertion; }
    public Value declaration() { return getter.getDeclarationModel(); }
    public String sourceText() { return sourceText; }
}
