package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Module;

/** Checked delegation from the byte-pinned language InitializationError constructor. */
public final class VerifiedInitializationError {
    public static final String SOURCE = LanguageBootstrap.ROOT + "ceylon/language/InitializationError.ceylon";
    static final int BYTES = 953;
    public static final String SHA256 = "453405c9407afc2942e9a54286bac086b5e52d66a6b60ff0606dc8f66fbc50c4";

    private final int delegationLine;
    private final int delegationColumn;

    private VerifiedInitializationError(Tree.InvocationExpression delegation) {
        var token = delegation.getToken();
        delegationLine = token.getLine();
        delegationColumn = token.getCharPositionInLine() + 1;
    }

    public int delegationLine() { return delegationLine; }
    public int delegationColumn() { return delegationColumn; }

    static VerifiedInitializationError verified(List<CheckedUnit> units, Module module) {
        var source = units.stream().filter(u -> u.sourceName().equals(SOURCE)).findFirst().orElseThrow();
        var declarations = source.compilationUnit().getDeclarations();
        var pkg = module.getPackage("ceylon.language");
        if (declarations.size() != 1 || !(declarations.getFirst() instanceof Tree.ClassDefinition syntax)
                || syntax.getDeclarationModel() != pkg.getDirectMember("InitializationError", null, false)
                || !syntax.getDeclarationModel().isShared() || !syntax.getClassBody().getStatements().isEmpty())
            throw new IllegalStateException("Unexpected pinned InitializationError declaration");
        var model = syntax.getDeclarationModel();
        var parent = pkg.getDirectMember("AssertionError", null, false);
        var parameters = model.getParameterList().getParameters();
        var invocation = syntax.getExtendedType().getInvocationExpression();
        if (parameters.size() != 1 || parameters.getFirst().isDefaulted() || parameters.getFirst().isSequenced()
                || !parameters.getFirst().getType().isExactly(syntax.getUnit().getStringType())
                || model.getExtendedType().getDeclaration() != parent
                || !(invocation.getPrimary() instanceof Tree.ExtendedTypeExpression primary)
                || primary.getDeclaration() != parent || primary.getTarget().getDeclaration() != parent
                || invocation.getNamedArgumentList() != null || invocation.getPositionalArgumentList() == null)
            throw new IllegalStateException("Unexpected pinned InitializationError constructor");
        var arguments = invocation.getPositionalArgumentList().getPositionalArguments();
        if (arguments.size() != 1 || !(arguments.getFirst() instanceof Tree.ListedArgument argument)
                || !(argument.getExpression().getTerm() instanceof Tree.BaseMemberExpression read)
                || read.getDeclaration() != parameters.getFirst().getModel())
            throw new IllegalStateException("Unexpected pinned InitializationError delegation");
        return new VerifiedInitializationError(invocation);
    }
}
