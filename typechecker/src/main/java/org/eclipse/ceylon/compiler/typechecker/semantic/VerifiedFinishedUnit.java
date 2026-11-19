package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.ArrayList;
import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.Module;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** Invocation-owned capability for the complete, byte-pinned Finished unit. */
public final class VerifiedFinishedUnit {
    public static final String SOURCE = LanguageBootstrap.ROOT + "ceylon/language/Finished.ceylon";
    static final int BYTES = 885;
    static final String SHA256 = "23aeb048eb7e58296ef9a49cd8f81966a363ef0d7aa0946ea6824440e1acc68e";

    private final CheckedUnit unit;
    private final Tree.ClassDefinition base;
    private final Tree.ObjectDefinition singleton;
    private final List<Tree.InterfaceLiteral> iteratorTargets;

    private VerifiedFinishedUnit(CheckedUnit unit, Tree.ClassDefinition base, Tree.ObjectDefinition singleton,
                                 List<Tree.InterfaceLiteral> iteratorTargets) {
        this.unit = unit;
        this.base = base;
        this.singleton = singleton;
        this.iteratorTargets = List.copyOf(iteratorTargets);
    }

    static VerifiedFinishedUnit verified(List<CheckedUnit> units, Module module) {
        var selected = units.stream().filter(u -> u.sourceName().equals(SOURCE)).toList();
        if (selected.size() != 1) throw new IllegalStateException("Expected a sole pinned Finished unit");
        var unit = selected.getFirst();
        var declarations = unit.compilationUnit().getDeclarations();
        var pkg = module.getPackage("ceylon.language");
        if (declarations.size() != 2 || !(declarations.get(0) instanceof Tree.ClassDefinition base)
                || !(declarations.get(1) instanceof Tree.ObjectDefinition singleton)
                || base.getDeclarationModel() != pkg.getDirectMember("Finished", null, false)
                || singleton.getDeclarationModel() != pkg.getDirectMember("finished", null, false))
            throw new IllegalStateException("Unexpected pinned Finished declarations");
        var baseModel = base.getDeclarationModel();
        var objectModel = singleton.getAnonymousClass();
        var value = singleton.getDeclarationModel();
        var modelUnit = unit.compilationUnit().getUnit();
        if (!baseModel.isShared() || !baseModel.isAbstract() || !value.isShared()
                || !objectModel.isAnonymous() || value.getType().getDeclaration() != objectModel
                || objectModel.getExtendedType().getDeclaration() != baseModel
                || baseModel.getExtendedType().getDeclaration() != modelUnit.getBasicDeclaration()
                || baseModel.getCaseTypes().size() != 1
                || baseModel.getCaseTypes().getFirst().getDeclaration() != objectModel
                || base.getCaseTypes().getBaseMemberExpressions().size() != 1
                || base.getCaseTypes().getBaseMemberExpressions().getFirst().getDeclaration() != value)
            throw new IllegalStateException("Unexpected pinned Finished case and ancestry");
        var body = singleton.getClassBody().getStatements();
        var root = modelUnit.getObjectDeclaration().getDirectMember("string", null, false);
        if (body.size() != 1 || !(body.getFirst() instanceof Tree.SpecifierStatement getter)
                || !getter.getRefinement() || getter.getRefined() != root
                || !(getter.getDeclaration() instanceof Value string) || string.getRefinedDeclaration() != root
                || string.getContainer() != objectModel || !string.isActual() || !string.isShared()
                || !string.getType().isExactly(modelUnit.getStringType())
                || !(getter.getSpecifierExpression() instanceof Tree.LazySpecifierExpression expression)
                || !(expression.getExpression().getTerm() instanceof Tree.StringLiteral)
                || !(getter.getBaseMemberExpression() instanceof Tree.BaseMemberExpression member)
                || member.getDeclaration() != string)
            throw new IllegalStateException("Unexpected pinned Finished getter refinement");
        var targets = new ArrayList<Tree.InterfaceLiteral>(2);
        for (var owner : declarations) {
            var metadata = owner.getAnnotationList();
            var doc = metadata.getAnonymousAnnotation();
            if (doc == null || doc.getStringLiteral() == null || doc.getStringTemplate() != null
                    || metadata.getAnnotations().size() != (owner == base ? 4 : 3))
                throw new IllegalStateException("Unexpected pinned Finished metadata");
            var iterator = annotationArgument(metadata.getAnnotations().getFirst(), "see");
            var tag = annotationArgument(metadata.getAnnotations().get(1), "tagged");
            if (!(iterator instanceof Tree.InterfaceLiteral target)
                    || target.getDeclaration() != pkg.getDirectMember("Iterator", null, false)
                    || !(tag instanceof Tree.StringLiteral literal) || !literal.getToken().getText().equals("\"Streams\""))
                throw new IllegalStateException("Unexpected pinned Finished annotation targets");
            targets.add(target);
        }
        return new VerifiedFinishedUnit(unit, base, singleton, targets);
    }

    private static Tree.Term annotationArgument(Tree.Annotation annotation, String name) {
        if (annotation.getPrimary() instanceof Tree.BaseMemberExpression member
                && member.getDeclaration() == annotation.getUnit().getLanguageModuleDeclaration(name)
                && annotation.getNamedArgumentList() == null && annotation.getPositionalArgumentList() != null
                && annotation.getPositionalArgumentList().getPositionalArguments().size() == 1
                && annotation.getPositionalArgumentList().getPositionalArguments().getFirst() instanceof Tree.ListedArgument argument)
            return argument.getExpression().getTerm();
        return null;
    }

    public CheckedUnit unit() { return unit; }
    public Tree.ClassDefinition base() { return base; }
    public Tree.ObjectDefinition singleton() { return singleton; }
    public Tree.StringLiteral getterLiteral() {
        var getter = (Tree.SpecifierStatement) singleton.getClassBody().getStatements().getFirst();
        return (Tree.StringLiteral) getter.getSpecifierExpression().getExpression().getTerm();
    }
    public Class baseDeclaration() { return base.getDeclarationModel(); }
    public Value valueDeclaration() { return singleton.getDeclarationModel(); }
    public List<Tree.InterfaceLiteral> iteratorTargets() { return iteratorTargets; }
}
