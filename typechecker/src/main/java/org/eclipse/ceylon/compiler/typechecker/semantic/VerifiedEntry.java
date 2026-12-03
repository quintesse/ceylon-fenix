package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Class;
import org.eclipse.ceylon.model.typechecker.model.Parameter;

/** Invocation-owned constructor and stored members from the pinned Entry source. */
public final class VerifiedEntry {
    public static final String SOURCE = LanguageBootstrap.ROOT + "ceylon/language/Entry.ceylon";
    static final int BYTES = 2728;
    static final String SHA256 = "77cd9131e53c2f0920546baca671381e4fda5239dca408985a3c0972d5b06144";

    private final CheckedUnit unit;
    private final Tree.ClassDefinition syntax;
    private final List<Tree.AttributeDeclaration> fields;
    private final Tree.AttributeDeclaration pair;
    private final Tree.Tuple pairBody;

    private VerifiedEntry(CheckedUnit unit, Tree.ClassDefinition syntax, List<Tree.AttributeDeclaration> fields,
                          Tree.AttributeDeclaration pair, Tree.Tuple pairBody) {
        this.unit = unit;
        this.syntax = syntax;
        this.fields = List.copyOf(fields);
        this.pair = pair;
        this.pairBody = pairBody;
    }

    static VerifiedEntry verified(List<CheckedUnit> units) {
        var source = units.stream().filter(u -> u.sourceName().equals(SOURCE)).findFirst().orElseThrow();
        var declarations = source.compilationUnit().getDeclarations();
        if (declarations.size() != 1 || !(declarations.getFirst() instanceof Tree.ClassDefinition syntax)
                || syntax.getDeclarationModel() != syntax.getUnit().getEntryDeclaration())
            throw new IllegalStateException("Unexpected pinned Entry declaration");
        var model = syntax.getDeclarationModel();
        var statements = syntax.getClassBody().getStatements();
        var parameters = model.getParameterList().getParameters();
        if (!model.isShared() || !model.isFinal() || model.getTypeParameters().size() != 2
                || parameters.size() != 2 || statements.size() < 2 || !(statements.get(0) instanceof Tree.AttributeDeclaration key)
                || !(statements.get(1) instanceof Tree.AttributeDeclaration item)
                || !storedParameter(model, parameters.get(0), key, "key", 0)
                || !storedParameter(model, parameters.get(1), item, "item", 1))
            throw new IllegalStateException("Unexpected pinned Entry constructor and fields");
        if (statements.size() < 3 || !(statements.get(2) instanceof Tree.AttributeDeclaration pair)
                || pair.getDeclarationModel() != model.getDirectMember("pair", null, false)
                || !pair.getDeclarationModel().isShared() || pair.getDeclarationModel().isVariable()
                || !(pair.getSpecifierOrInitializerExpression() instanceof Tree.LazySpecifierExpression getter)
                || !(getter.getExpression().getTerm() instanceof Tree.Tuple body) || body.getSequencedArgument() == null
                || !pair.getDeclarationModel().getType().isExactly(body.getTypeModel()))
            throw new IllegalStateException("Unexpected pinned Entry.pair getter");
        var elements = body.getSequencedArgument().getPositionalArguments();
        if (elements.size() != 2 || !fieldRead(elements.get(0), key) || !fieldRead(elements.get(1), item))
            throw new IllegalStateException("Unexpected pinned Entry.pair body");
        return new VerifiedEntry(source, syntax, List.of(key, item), pair, body);
    }

    private static boolean fieldRead(Tree.PositionalArgument operand, Tree.AttributeDeclaration field) {
        return operand instanceof Tree.ListedArgument listed
                && listed.getExpression().getTerm() instanceof Tree.BaseMemberExpression read
                && read.getDeclaration() == field.getDeclarationModel();
    }

    private static boolean storedParameter(Class model, Parameter parameter,
                                           Tree.AttributeDeclaration syntax, String name, int position) {
        var field = syntax.getDeclarationModel();
        return parameter.getModel() == field && field == model.getDirectMember(name, null, false)
                && field.getInitializerParameter() == parameter && !parameter.isDefaulted() && !parameter.isSequenced()
                && field.isShared() && !field.isVariable() && syntax.getSpecifierOrInitializerExpression() == null
                && field.getType().getDeclaration() == model.getTypeParameters().get(position);
    }

    public CheckedUnit unit() { return unit; }
    public Class declaration() { return syntax.getDeclarationModel(); }
    public Tree.ClassDefinition syntax() { return syntax; }
    public List<Tree.AttributeDeclaration> fields() { return fields; }
    public Tree.AttributeDeclaration pair() { return pair; }
    public Tree.Tuple pairBody() { return pairBody; }
}
