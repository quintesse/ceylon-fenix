package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;

/** The checked declaration and complete expression of the original emptyOrSingleton. */
public record VerifiedEmptyOrSingleton(Tree.MethodDeclaration method, Tree.ExistsCondition exists,
                                       Tree.Tuple present, Tree.Tuple absent) {
    public static final String NAME = "emptyOrSingleton";
    public static final String SOURCE = LanguageBootstrap.ROOT + "ceylon/language/" + NAME + ".ceylon";
    public static final String SHA256 = "a36b660cb4e3406950be7bdd300fbdb5426d56618a541337ba1530a162f65cb0";

    static VerifiedEmptyOrSingleton verify(List<Tree.Declaration> declarations) {
        require(declarations.size() == 1 && declarations.getFirst() instanceof Tree.MethodDeclaration, "declaration");
        var method = (Tree.MethodDeclaration) declarations.getFirst();
        var function = method.getDeclarationModel();
        var unit = method.getUnit();
        require(function == unit.getLanguageModuleDeclaration(NAME) && function.isShared()
                && function.getTypeParameters().size() == 1 && function.getParameterLists().size() == 1
                && function.getFirstParameterList().getParameters().size() == 1, "signature");
        var generic = function.getTypeParameters().getFirst();
        var element = generic.getType();
        var input = function.getFirstParameterList().getParameters().getFirst();
        var definite = ModelUtil.intersectionType(element, unit.getObjectType(), unit);
        var tuple = unit.getTupleType(List.of(definite), null, -1);
        var empty = unit.getEmptyType();
        var result = ModelUtil.unionType(empty, tuple, unit);
        require(generic.getName().equals("Element") && generic.getSatisfiedTypes().isEmpty()
                && input.getName().equals("element") && input.getType().isExactly(element)
                && function.getType().isExactly(result), "Element, parameter and union result");

        var body = method.getSpecifierExpression().getExpression().getTerm();
        require(body instanceof Tree.IfExpression && body.getTypeModel().isExactly(result), "complete conditional body");
        var conditional = (Tree.IfExpression) body;
        var conditions = conditional.getIfClause().getConditionList().getConditions();
        require(conditions.size() == 1 && conditions.getFirst() instanceof Tree.ExistsCondition, "existence guard");
        var exists = (Tree.ExistsCondition) conditions.getFirst();
        require(!exists.getNot() && exists.getVariable() instanceof Tree.Variable, "positive narrowing binding");
        var binding = (Tree.Variable) exists.getVariable();
        var checked = binding.getSpecifierExpression().getExpression().getTerm();
        require(checked instanceof Tree.BaseMemberExpression read && read.getDeclaration() == input.getModel()
                && binding.getDeclarationModel().getType().isExactly(definite), "guard tests the original parameter");

        var yes = conditional.getIfClause().getExpression().getTerm();
        var no = conditional.getElseClause().getExpression().getTerm();
        require(yes instanceof Tree.Tuple && yes.getTypeModel().isExactly(tuple)
                && no instanceof Tree.Tuple && no.getTypeModel().isExactly(empty), "original tuple branches");
        var present = (Tree.Tuple) yes;
        var absent = (Tree.Tuple) no;
        var items = present.getSequencedArgument().getPositionalArguments();
        require(items.size() == 1 && items.getFirst() instanceof Tree.ListedArgument item
                && item.getExpression().getTerm() instanceof Tree.BaseMemberExpression read
                && read.getDeclaration() == binding.getDeclarationModel()
                && (absent.getSequencedArgument() == null || absent.getSequencedArgument().getPositionalArguments().isEmpty()),
                "one narrowed payload and empty alternative");
        return new VerifiedEmptyOrSingleton(method, exists, present, absent);
    }

    private static void require(boolean condition, String location) {
        if (!condition) throw new IllegalStateException("Unexpected checked emptyOrSingleton " + location);
    }
}
