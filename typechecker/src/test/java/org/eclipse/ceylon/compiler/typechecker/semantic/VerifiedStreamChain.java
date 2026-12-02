package org.eclipse.ceylon.compiler.typechecker.semantic;

import java.util.List;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Function;
import org.eclipse.ceylon.model.typechecker.model.Interface;
import org.eclipse.ceylon.model.typechecker.model.ModelUtil;
import org.eclipse.ceylon.model.typechecker.model.Parameter;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;

/** The original lazy chain wrapper and the reusable two-source cursor. */
public record VerifiedStreamChain(CheckedUnit unit, Tree.MethodDeclaration method, Tree.ObjectExpression wrapper,
                                  Tree.SpecifierStatement empty, Tree.SpecifierStatement size,
                                  List<Tree.SpecifierStatement> predicates, List<Search> searches,
                                  Tree.SpecifierStatement iterator, Tree.InvocationExpression construction,
                                  Cursor cursor) {
    public record Cursor(CheckedUnit unit, Tree.ClassDefinition owner, Tree.AttributeDeclaration iterator,
                         Tree.AttributeDeclaration more, Tree.MethodDefinition next, Tree.AttributeDeclaration element,
                         Tree.IfStatement transition, Tree.SpecifierStatement openSecond, Tree.SpecifierStatement clearMore,
                         Tree.Return pullSecond, Tree.Return currentElement) {}
    public record Search(Tree.SpecifierStatement syntax, boolean rightFirst) {}

    public Function root() { return method.getDeclarationModel(); }

    static VerifiedStreamChain verify(CheckedUnit source, Tree.MethodDeclaration method, Interface iterable, List<CheckedUnit> units) {
        var root = method.getDeclarationModel();
        var unit = root.getUnit();
        var element = iterable.getTypeParameters().getFirst().getType();
        var absent = iterable.getTypeParameters().getLast().getType();
        var other = root.getTypeParameters().getFirst().getType();
        var otherAbsent = root.getTypeParameters().getLast().getType();
        var input = verifyParameter(root, iterable);
        var payload = ModelUtil.unionType(element, other, unit);
        var result = iterable.appliedType(null, List.of(payload, ModelUtil.intersectionType(absent, otherAbsent, unit)));
        require(root.isDefault() && !root.isActual() && root.getType().isExactly(result));
        var wrapper = (Tree.ObjectExpression) method.getSpecifierExpression().getExpression().getTerm();
        var owner = wrapper.getAnonymousClass();
        require(owner.getType().getSupertype(iterable).isExactly(result));
        var statements = wrapper.getClassBody().getStatements();
        var empty = verifyRead(statements.getFirst(), owner, iterable, input, "empty", unit.getBooleanType(), Tree.AndOp.class);
        var size = verifyRead(statements.get(1), owner, iterable, input, "size", unit.getIntegerType(), Tree.SumOp.class);
        var predicates = List.of(
                verifyPredicate(statements.get(2), owner, iterable, input, payload, "any", unit.getBooleanType(), Tree.OrOp.class),
                verifyPredicate(statements.get(4), owner, iterable, input, payload, "count", unit.getIntegerType(), Tree.SumOp.class),
                verifyPredicate(statements.get(6), owner, iterable, input, payload, "every", unit.getBooleanType(), Tree.AndOp.class));
        var present = ModelUtil.intersectionType(payload, unit.getObjectType(), unit);
        var searches = List.of(
                verifySearch(statements.get(7), owner, iterable, input, present, unit.getOptionalType(payload), "find", false),
                verifySearch(statements.get(8), owner, iterable, input, present, unit.getOptionalType(payload), "findLast", true));
        var iterator = (Tree.SpecifierStatement) statements.getLast();
        var open = (Function) iterator.getDeclaration();
        require(open.isShared() && open.isActual() && open.getRefinedDeclaration() == member(iterable, "iterator")
                && open.getType().isExactly(unit.getIteratorType(payload))
                && open.getFirstParameterList().getParameters().isEmpty());
        var construction = (Tree.InvocationExpression) iterator.getSpecifierExpression().getExpression().getTerm();
        var cursorUnit = units.stream().filter(u -> VerifiedLanguageSourceSet.matchesSource(u, VerifiedStreamUnit.CHAINED_ITERATOR.source()))
                .findFirst().orElseThrow();
        var cursor = verifyCursor(cursorUnit, iterable);
        var arguments = arguments(construction);
        require(construction.getPrimary() instanceof Tree.BaseTypeExpression constructor
                && constructor.getDeclaration() == cursor.owner().getDeclarationModel()
                && arguments.size() == 2 && arguments.getFirst() instanceof Tree.Outer outer
                && outer.getTypeModel().isExactly(iterable.getType()) && reads(arguments.getLast(), input));
        return new VerifiedStreamChain(source, method, wrapper, empty, size, predicates, searches, iterator, construction, cursor);
    }

    static void verifyPredicateRefinements(Interface iterable, VerifiedSequences.Owner empty, VerifiedSequences.Owner arraySequence,
                                                        VerifiedArray array) {
        var syntax = (Tree.ClassDefinition) arraySequence.syntax();
        var backing = (Tree.AttributeDeclaration) syntax.getClassBody().getStatements().getFirst();
        var unit = iterable.getUnit();
        var element = arraySequence.declaration().getTypeParameters().getFirst().getType();
        for (var name : List.of("any", "every", "count", "find", "findLast")) {
            var slot = iterable.getDirectMember(name, null, false);
            var onArray = (Tree.SpecifierStatement) body(arraySequence, name);
            var arrayMethod = (Function) onArray.getDeclaration();
            boolean search = name.equals("find") || name.equals("findLast");
            var result = search ? unit.getOptionalType(element) : name.equals("count") ? unit.getIntegerType() : unit.getBooleanType();
            var input = search ? ModelUtil.intersectionType(element, unit.getObjectType(), unit) : element;
            verifyChainQueryRefinement(arrayMethod, slot, result);
            var callback = VerifiedStreamUnit.verifyPredicate(arrayMethod, input);
            var invocation = (Tree.InvocationExpression) onArray.getSpecifierExpression().getExpression().getTerm();
            var member = (Tree.QualifiedMemberExpression) invocation.getPrimary();
            require(member.getMemberOperator() instanceof Tree.MemberOp
                    && member.getDeclaration() == array.declaration().getDirectMember(name, null, false)
                    && reads(member.getPrimary(), backing.getDeclarationModel())
                    && arguments(invocation).size() == 1 && reads(arguments(invocation).getFirst(), callback));
            if (name.equals("findLast")) continue;
            var onEmpty = (Tree.MethodDeclaration) body(empty, name);
            var emptyMethod = onEmpty.getDeclarationModel();
            verifyChainQueryRefinement(emptyMethod, slot, search ? unit.getNullType() : result);
            VerifiedStreamUnit.verifyPredicate(emptyMethod, unit.getNothingType());
            var constant = onEmpty.getSpecifierExpression().getExpression().getTerm();
            require(switch (name) {
                case "find" -> reads(constant, unit.getNullValueDeclaration());
                case "count" -> constant instanceof Tree.NaturalLiteral literal && literal.getText().equals("0");
                case "every" -> reads(constant, unit.getTrueValueDeclaration());
                default -> reads(constant, unit.getFalseValueDeclaration());
            });
        }
    }

    private static void verifyChainQueryRefinement(Function method, Declaration slot, Type result) {
        require(method.isActual() && method.getRefinedDeclaration() == slot
                && method.getType().isExactly(result) && method.getTypeParameters().isEmpty()
                && method.getParameterLists().size() == 1);
    }

    private static Tree.Statement body(VerifiedSequences.Owner owner, String name) {
        var member = owner.declaration().getDirectMember(name, null, false);
        return owner.bodies().stream().filter(candidate -> VerifiedSequences.declaration(candidate) == member)
                .findFirst().orElseThrow();
    }

    private static Tree.SpecifierStatement verifyPredicate(Tree.Statement statement, TypeDeclaration owner,
            Interface iterable, Value other, Type payload, String name, Type result,
            Class<? extends Tree.BinaryOperatorExpression> operator) {
        var specifier = (Tree.SpecifierStatement) statement;
        var slot = (Function) member(iterable, name);
        var predicate = verifyQuery(specifier, owner, slot, payload, result);
        var body = operator.cast(specifier.getSpecifierExpression().getExpression().getTerm());
        var left = verifyPredicateCall(body.getLeftTerm(), slot, predicate);
        var right = verifyPredicateCall(body.getRightTerm(), slot, predicate);
        require(left instanceof Tree.Outer outer && outer.getTypeModel().isExactly(iterable.getType()) && reads(right, other));
        return specifier;
    }

    private static Search verifySearch(Tree.Statement statement, TypeDeclaration owner, Interface iterable, Value other,
                                       Type present, Type result, String name, boolean rightFirst) {
        var specifier = (Tree.SpecifierStatement) statement;
        var slot = (Function) member(iterable, name);
        var predicate = verifyQuery(specifier, owner, slot, present, result);
        var body = (Tree.DefaultOp) specifier.getSpecifierExpression().getExpression().getTerm();
        var first = verifyPredicateCall(body.getLeftTerm(), slot, predicate);
        var fallback = verifyPredicateCall(body.getRightTerm(), slot, predicate);
        var outer = rightFirst ? fallback : first;
        require(outer instanceof Tree.Outer capture && capture.getTypeModel().isExactly(iterable.getType())
                && reads(rightFirst ? first : fallback, other));
        return new Search(specifier, rightFirst);
    }

    private static Function verifyQuery(Tree.SpecifierStatement specifier, TypeDeclaration owner,
                                        Function slot, Type input, Type result) {
        var method = (Function) specifier.getDeclaration();
        require(specifier.getRefinement() && method.getContainer() == owner && method.isShared() && method.isActual()
                && method.getRefinedDeclaration() == slot && method.getType().isExactly(result)
                && method.getTypeParameters().isEmpty() && method.getParameterLists().size() == 1
                && specifier.getSpecifierExpression() instanceof Tree.LazySpecifierExpression);
        return VerifiedStreamUnit.verifyPredicate(method, input);
    }

    private static Tree.Primary verifyPredicateCall(Tree.Term term, Function slot, Function predicate) {
        var call = (Tree.InvocationExpression) term;
        var primary = (Tree.QualifiedMemberExpression) call.getPrimary();
        var arguments = arguments(call);
        require(primary.getMemberOperator() instanceof Tree.MemberOp && primary.getDeclaration() == slot
                && arguments.size() == 1 && reads(arguments.getFirst(), predicate));
        return primary.getPrimary();
    }

    private static Tree.SpecifierStatement verifyRead(Tree.Statement statement, TypeDeclaration owner,
                                                       Interface iterable, Value other, String name,
                                                       Type type, Class<? extends Tree.BinaryOperatorExpression> operator) {
        var specifier = (Tree.SpecifierStatement) statement;
        var getter = (Value) specifier.getDeclaration();
        var slot = member(iterable, name);
        require(specifier.getRefinement() && getter.getContainer() == owner && getter.isShared()
                && getter.isActual() && !getter.isVariable() && getter.getRefinedDeclaration() == slot
                && getter.getType().isExactly(type) && specifier.getSpecifierExpression() instanceof Tree.LazySpecifierExpression);
        var body = operator.cast(specifier.getSpecifierExpression().getExpression().getTerm());
        require(body.getLeftTerm() instanceof Tree.QualifiedMemberExpression left
                && left.getMemberOperator() instanceof Tree.MemberOp && left.getDeclaration() == slot
                && left.getPrimary() instanceof Tree.Outer outer && outer.getTypeModel().isExactly(iterable.getType())
                && body.getRightTerm() instanceof Tree.QualifiedMemberExpression right
                && right.getMemberOperator() instanceof Tree.MemberOp && right.getDeclaration() == slot
                && reads(right.getPrimary(), other));
        return specifier;
    }

    static void verifyEmpty(Tree.MethodDeclaration method, Interface iterable) {
        var model = method.getDeclarationModel();
        var other = verifyParameter(model, iterable);
        require(model.isActual() && !model.isDefault() && model.getRefinedDeclaration() == member(iterable, "chain")
                && model.getType().isExactly(other.getType())
                && reads(method.getSpecifierExpression().getExpression().getTerm(), other));
    }

    private static Value verifyParameter(Function method, Interface iterable) {
        var types = method.getTypeParameters();
        require(method.isShared() && !method.isFormal() && !method.isDeclaredVoid()
                && types.size() == 2 && method.getParameterLists().size() == 1);
        for (var type : types)
            require(type.getContainer() == method && !type.isCovariant() && !type.isContravariant() && !type.isDefaulted());
        require(!types.getFirst().isConstrained() && types.getLast().getSatisfiedTypes().size() == 1
                && types.getLast().getSatisfiedTypes().getFirst().isExactly(method.getUnit().getNullType()));
        var parameters = method.getFirstParameterList().getParameters();
        require(parameters.size() == 1);
        return parameter(parameters.getFirst(), iterable.appliedType(null,
                List.of(types.getFirst().getType(), types.getLast().getType())));
    }

    private static Cursor verifyCursor(CheckedUnit source, Interface iterable) {
        var declarations = source.compilationUnit().getDeclarations();
        require(declarations.size() == 1 && declarations.getFirst() instanceof Tree.ClassDefinition);
        var owner = (Tree.ClassDefinition) declarations.getFirst();
        var model = owner.getDeclarationModel();
        var unit = model.getUnit();
        var types = model.getTypeParameters();
        require(!model.isShared() && types.size() == 2 && types.stream().allMatch(t -> t.isCovariant() && !t.isDefaulted()));
        var payload = ModelUtil.unionType(types.getFirst().getType(), types.getLast().getType(), unit);
        var iteratorType = unit.getIteratorType(payload);
        require(model.getSatisfiedTypes().size() == 1 && model.getSatisfiedTypes().getFirst().isExactly(iteratorType));
        var parameters = model.getParameterList().getParameters();
        require(parameters.size() == 2);
        var first = parameter(parameters.getFirst(), unit.getIterableType(types.getFirst().getType()));
        var second = parameter(parameters.getLast(), unit.getIterableType(types.getLast().getType()));
        var members = owner.getClassBody().getStatements();
        require(members.size() == 4);
        var iterator = (Tree.AttributeDeclaration) members.getFirst();
        var more = (Tree.AttributeDeclaration) members.get(1);
        var next = (Tree.MethodDefinition) members.get(2);
        var cursor = iterator.getDeclarationModel();
        var flag = more.getDeclarationModel();
        var openSlot = member(iterable, "iterator");
        var nextSlot = member(unit.getIteratorDeclaration(), "next");
        var finished = (TypeDeclaration) unit.getLanguageModuleDeclaration("Finished");
        var result = ModelUtil.unionType(payload, finished.getType(), unit);
        require(cursor.isVariable() && cursor.getType().isExactly(iteratorType)
                && call(initializer(iterator), first, openSlot)
                && flag.isVariable() && flag.getType().isExactly(unit.getBooleanType())
                && reads(initializer(more), unit.getTrueValueDeclaration()));
        var nextModel = next.getDeclarationModel();
        require(nextModel.isShared() && nextModel.isActual() && nextModel.getRefinedDeclaration() == nextSlot
                && nextModel.getType().isExactly(result) && nextModel.getFirstParameterList().getParameters().isEmpty());
        var statements = next.getBlock().getStatements();
        require(statements.size() == 2);
        var element = (Tree.AttributeDeclaration) statements.getFirst();
        var saved = element.getDeclarationModel();
        require(!saved.isVariable() && saved.getType().isExactly(result) && call(initializer(element), cursor, nextSlot));
        var transition = (Tree.IfStatement) statements.getLast();
        var branch = transition.getIfClause();
        var conditions = branch.getConditionList().getConditions();
        require(conditions.size() == 1);
        var guard = (Tree.AndOp) ((Tree.BooleanCondition) conditions.getFirst()).getExpression().getTerm();
        var end = (Tree.IsOp) guard.getRightTerm();
        require(reads(guard.getLeftTerm(), flag) && end.getType().getTypeModel().getDeclaration() == finished
                && reads(end.getTerm(), saved));
        var switched = branch.getBlock().getStatements();
        var unchanged = transition.getElseClause().getBlock().getStatements();
        require(switched.size() == 3 && unchanged.size() == 1);
        var openSecond = (Tree.SpecifierStatement) switched.getFirst();
        var clearMore = (Tree.SpecifierStatement) switched.get(1);
        var pullSecond = (Tree.Return) switched.getLast();
        var currentElement = (Tree.Return) unchanged.getFirst();
        require(reads(openSecond.getBaseMemberExpression(), cursor)
                && call(openSecond.getSpecifierExpression().getExpression().getTerm(), second, openSlot)
                && reads(clearMore.getBaseMemberExpression(), flag)
                && reads(clearMore.getSpecifierExpression().getExpression().getTerm(), unit.getFalseValueDeclaration())
                && call(pullSecond.getExpression().getTerm(), cursor, nextSlot)
                && reads(currentElement.getExpression().getTerm(), saved));
        return new Cursor(source, owner, iterator, more, next, element, transition, openSecond, clearMore, pullSecond, currentElement);
    }

    private static Value parameter(Parameter parameter, Type type) {
        require(!parameter.isDefaulted() && !parameter.isSequenced() && parameter.getModel() instanceof Value
                && parameter.getType().isExactly(type));
        return (Value) parameter.getModel();
    }

    private static Declaration member(TypeDeclaration owner, String name) {
        return owner.getDirectMember(name, null, false);
    }

    private static boolean call(Tree.Term term, Declaration receiver, Declaration slot) {
        return term instanceof Tree.InvocationExpression invocation
                && invocation.getPrimary() instanceof Tree.QualifiedMemberExpression member
                && member.getDeclaration() == slot && reads(member.getPrimary(), receiver)
                && arguments(invocation).isEmpty();
    }

    private static List<Tree.Term> arguments(Tree.InvocationExpression invocation) {
        require(invocation.getNamedArgumentList() == null && invocation.getPositionalArgumentList() != null);
        return invocation.getPositionalArgumentList().getPositionalArguments().stream()
                .map(argument -> ((Tree.ListedArgument) argument).getExpression().getTerm()).toList();
    }

    private static boolean reads(Tree.Term term, Declaration declaration) {
        return term instanceof Tree.BaseMemberExpression read && read.getDeclaration() == declaration;
    }

    private static Tree.Term initializer(Tree.AttributeDeclaration attribute) {
        return attribute.getSpecifierOrInitializerExpression().getExpression().getTerm();
    }

    private static void require(boolean condition) {
        if (!condition) throw new IllegalStateException("Unexpected pinned Iterable.chain, Empty.chain or ChainedIterator body");
    }
}
