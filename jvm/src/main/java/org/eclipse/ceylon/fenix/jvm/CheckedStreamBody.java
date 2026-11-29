package org.eclipse.ceylon.fenix.jvm;

import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypedDeclaration;
import org.eclipse.ceylon.model.typechecker.model.Value;
import org.eclipse.ceylon.model.typechecker.util.TypePrinter;

/** Lowers a bounded checked library body to the existing application control-flow IR. */
final class CheckedStreamBody {
    private static final Reference BOOLEAN_BOX = new Reference(LanguageRuntime.BOOLEAN);
    private static final Reference STREAM = new Reference(LanguageRuntime.ITERABLE,
            List.of(BOOLEAN_BOX, new Reference(LanguageRuntime.NULL)));
    private static final Reference CURSOR = new Reference(LanguageRuntime.ITERATOR);
    private static final TypePrinter LOGICAL = new TypePrinter(false, true, false, true, false, true, false, false);
    private static final Reference CALLABLE = new Reference(LanguageRuntime.CALLABLE);
    static final Reference ELEMENT = new Reference("Element");
    private static final Reference FINISHED = new Reference(LanguageRuntime.SINGLETON);
    private static final String CALL1 = "(Ljava/lang/Object;)Ljava/lang/Object;";
    private static final String CALL2 = "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";
    private static final String NEXT = "()Ljava/lang/Object;";
    private static final String UNBOX = "booleanValue";
    private static final String SUCCESSOR = "getSuccessor";

    record Site(String kind, Location at, String declaration, String jvmOwner, String member, String descriptor,
                Node syntax, Declaration target) {}
    record Lowered(Function function, String descriptor, String logical, List<Site> sites, List<Closure> closures) {
        Lowered(Function function, String descriptor, String logical, List<Site> sites) {
            this(function, descriptor, logical, sites, List.of());
        }
    }

    private final String source;
    private final Tree.Declaration syntax;
    private final Map<Declaration, Parameter> locals = new IdentityHashMap<>();
    private final List<Site> sites = new ArrayList<>();
    private final List<Closure> closures = new ArrayList<>();
    private final java.util.Set<Declaration> assertedNulls = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
    private final Kind result;
    private final Declaration receiver;
    private final Declaration callback;
    private boolean explicitAccumulator;
    private int nextSlot;
    private int nextLoop;

    private CheckedStreamBody(String source, Tree.Declaration syntax, Declaration receiver, Kind result,
            Declaration callback) {
        this.source = source;
        this.syntax = syntax;
        this.receiver = receiver;
        this.result = result;
        this.callback = callback;
    }

    static Lowered lowerCardinality(String source, Tree.Declaration syntax, String name, String descriptor) {
        var declaration = (TypedDeclaration) syntax.getDeclarationModel();
        var unit = syntax.getUnit();
        require(declaration.getContainer() == unit.getIterableDeclaration() && declaration.isDefault()
                && !declaration.isNative(), syntax, "a checked Iterable cardinality default");
        var kind = scalar(declaration.getType(), syntax);
        var lowerer = new CheckedStreamBody(source, syntax, unit.getIterableDeclaration(), kind, null);
        List<Parameter> parameters = List.of();
        List<Statement> body;
        if (syntax instanceof Tree.AttributeDeclaration attribute) {
            require(attribute.getSpecifierOrInitializerExpression() != null, syntax, "the original cardinality specifier");
            var term = attribute.getSpecifierOrInitializerExpression().getExpression().getTerm();
            var value = lowerer.expression(term);
            require(value.type() == kind, term, "the checked cardinality result");
            body = List.of(lowerer.statement("return", null, null, value, term));
        } else if (syntax instanceof Tree.MethodDefinition method) {
            var parameter = method.getDeclarationModel().getFirstParameterList().getParameters().getFirst();
            require(parameter.getDeclaration() == declaration && !parameter.isDefaulted() && !parameter.isSequenced()
                    && parameter.getType().isExactly(unit.getIntegerType())
                    && method.getDeclarationModel().getFirstParameterList().getParameters().size() == 1,
                    syntax, "the original required Integer length parameter");
            parameters = List.of(lowerer.bind(parameter.getModel(), Kind.INTEGER, syntax));
            lowerer.site("length-parameter", method.getParameterLists().getFirst().getParameters().getFirst(), parameter.getModel());
            body = lowerer.lowerBlock(method.getBlock());
        } else {
            throw failure(syntax, "the original cardinality method or attribute");
        }
        var function = new Function(name, kind, parameters, body, lowerer.at(syntax));
        return new Lowered(new ExpressionRegions().function(function), descriptor, LOGICAL.print(declaration.getType(), null),
                List.copyOf(lowerer.sites), List.copyOf(lowerer.closures));
    }

    static Lowered lower(String source, Tree.MethodDefinition syntax) {
        return new CheckedStreamBody(source, syntax, null, scalar(syntax.getDeclarationModel().getType(), syntax), null).lower();
    }

    static Lowered lowerDefault(String source, Tree.MethodDefinition syntax, Kind result, String descriptor) {
        var method = syntax.getDeclarationModel();
        var unit = syntax.getUnit();
        require(method.getContainer() == unit.getIterableDeclaration() && method.isDefault() && !method.isNative()
                && method.getParameterLists().size() == 1 && method.getFirstParameterList().getParameters().size() == 1
                && syntax.getBlock() != null, syntax, "an original checked Iterable default with one callback");
        var parameter = method.getFirstParameterList().getParameters().getFirst();
        require(parameter.getDeclaration() == method && !parameter.isDefaulted() && !parameter.isSequenced()
                && parameter.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function,
                syntax, "the original required functional parameter");
        var lowerer = new CheckedStreamBody(source, syntax, unit.getIterableDeclaration(), result, parameter.getModel());
        var binding = lowerer.bind(parameter.getModel(), CALLABLE, syntax);
        lowerer.site("callback-parameter", syntax.getParameterLists().getFirst().getParameters().getFirst(), parameter.getModel());
        var body = new ArrayList<>(lowerer.lowerBlock(syntax.getBlock()));
        if (method.isDeclaredVoid()) body.add(lowerer.statement("return", null, null, new NullLiteral(lowerer.at(syntax)), syntax));
        var function = new Function(method.getName(), result, List.of(binding), body, lowerer.at(syntax.getIdentifier()));
        return new Lowered(function, descriptor, LOGICAL.print(parameter.getType(), null) + " -> "
                + LOGICAL.print(method.getType(), null), List.copyOf(lowerer.sites));
    }

    static Lowered lowerAccumulator(String source, Tree.MethodDefinition syntax, String name, String descriptor) {
        var signature = CheckedAccumulatorSignature.from(syntax);
        var body = new CheckedStreamBody(source, syntax, syntax.getUnit().getIterableDeclaration(), Kind.ERASED, signature.callback());
        body.explicitAccumulator = true;
        var parameters = new ArrayList<Parameter>();
        if (signature.initial() != null) {
            parameters.add(body.bind(signature.initial().getModel(), Kind.ERASED, syntax));
            body.site("initial-parameter", syntax.getParameterLists().getFirst().getParameters().getFirst(), signature.initial().getModel());
        }
        parameters.add(body.bind(signature.callback(), CALLABLE, syntax));
        body.site("callback-parameter", syntax.getParameterLists().getFirst().getParameters().getLast(), signature.callback());
        var function = new Function(name, Kind.ERASED, parameters, body.lowerBlock(syntax.getBlock()), body.at(syntax));
        return new Lowered(new ExpressionRegions().function(function), descriptor, syntax.getDeclarationModel().getType().asString(),
                List.copyOf(body.sites));
    }

    private Lowered lower() {
        var syntax = (Tree.MethodDefinition) this.syntax;
        var model = syntax.getDeclarationModel();
        require(model.isToplevel() && !model.isNative() && !model.isDeclaredVoid() && model.getTypeParameters().isEmpty()
                && model.getParameterLists().size() == 1 && syntax.getBlock() != null, syntax, "a monomorphic stream function definition");
        var parameters = model.getFirstParameterList().getParameters();
        require(parameters.size() == 1, syntax, "one required Boolean stream argument");
        var parameter = parameters.getFirst();
        var input = parameter.getType();
        require(!parameter.isDefaulted() && !parameter.isSequenced() && parameter.getDeclaration() == model
                && booleanStream(input, syntax), syntax, "the checked Iterable<Boolean,Null> argument");
        var binding = bind(parameter.getModel(), STREAM, syntax);
        var location = at(syntax.getIdentifier());
        var body = lowerBlock(syntax.getBlock());
        require(!body.isEmpty() && body.getLast().operation().equals("return"), syntax, "a terminal return");
        var function = new Function(model.getName(), result, List.of(binding), body, location);
        var descriptor = "(Lceylon/language/Iterable;)" + (result == Kind.BOOLEAN ? "Z" : "J");
        var parameterSite = syntax.getParameterLists().getFirst().getParameters().getFirst();
        sites.addFirst(new Site("parameter", at(parameterSite), parameter.getModel().getQualifiedNameString(),
                LanguageRuntime.ITERABLE, "", "Lceylon/language/Iterable;", parameterSite, parameter.getModel()));
        var logical = LOGICAL.print(input, null) + " -> " + LOGICAL.print(model.getType(), null);
        return new Lowered(function, descriptor, logical, List.copyOf(sites));
    }

    private List<Statement> lowerBlock(Tree.Block block) {
        var statements = new ArrayList<Statement>();
        var declaredHere = new ArrayList<Declaration>();
        for (var statement : block.getStatements()) {
            statements.add(switch (statement) {
                case Tree.ForStatement loop -> loop(loop);
                case Tree.IfStatement branch -> branch(branch);
                case Tree.Return returned -> returned(returned);
                case Tree.AttributeDeclaration local -> {
                    declaredHere.add(local.getDeclarationModel());
                    yield local(local);
                }
                case Tree.ExpressionStatement effect -> effect(effect);
                case Tree.SpecifierStatement assignment when receiver != null -> assignment(assignment);
                case Tree.WhileStatement loop when receiver != null -> whileLoop(loop);
                case Tree.Assertion assertion when receiver != null -> assertion(assertion);
                default -> throw failure(statement, "a supported checked stream statement");
            });
        }
        declaredHere.forEach(locals::remove);
        return List.copyOf(statements);
    }

    private Statement loop(Tree.ForStatement loop) {
        var clause = loop.getForClause();
        require(loop.getElseClause() == null && clause.getForIterator() instanceof Tree.ValueIterator, loop,
                "a value iterator without for/else");
        var iterator = (Tree.ValueIterator) clause.getForIterator();
        var input = iterator.getSpecifierExpression().getExpression().getTerm();
        var stream = expression(input);
        var variable = iterator.getVariable().getDeclarationModel();
        var unit = loop.getUnit();
        var boxed = receiver == null;
        require(!variable.isVariable() && (boxed ? stream.type().equals(STREAM) && booleanStream(input.getTypeModel(), input)
                && variable.getType().isExactly(unit.getBooleanType())
                : input instanceof Tree.This && input.getTypeModel().getDeclaration() == receiver
                        && variable.getType().getDeclaration() == unit.getIterableDeclaration().getTypeParameters().getFirst()),
                iterator, boxed ? "the checked stream input and immutable Boolean loop variable"
                        : "the exact checked stream and loop element binding");
        var iterable = unit.getIterableDeclaration();
        var cursor = unit.getIteratorDeclaration();
        var open = iterable.getDirectMember("iterator", null, false);
        var pull = cursor.getDirectMember("next", null, false);
        var finished = (TypedDeclaration) unit.getLanguageModuleDeclaration("finished");
        require(open instanceof org.eclipse.ceylon.model.typechecker.model.Function openMethod && open.getContainer() == iterable
                && openMethod.getFirstParameterList().getParameters().isEmpty()
                && openMethod.getType().isExactly(cursor.appliedType(null, List.of(iterable.getTypeParameters().getFirst().getType())))
                && pull instanceof org.eclipse.ceylon.model.typechecker.model.Function nextMethod && pull.getContainer() == cursor
                && nextMethod.getFirstParameterList().getParameters().isEmpty()
                && nextMethod.getType().isUnion() && nextMethod.getType().getCaseTypes().size() == 2
                && nextMethod.getType().getCaseTypes().stream().anyMatch(type -> type.getDeclaration() == cursor.getTypeParameters().getFirst())
                && nextMethod.getType().getCaseTypes().stream().anyMatch(type ->
                        type.isExactly(finished.getType().getDeclaration().getExtendedType())),
                iterator, "the checked native cursor slots and canonical Finished");
        var target = new Loop(nextLoop++);
        target.next = pull.getName();
        target.finished = FINISHED;
        if (boxed) target.unboxing = new RuntimeUnboxing(BOOLEAN_BOX, UNBOX);
        var binding = bind(variable, boxed ? Kind.BOOLEAN : Kind.ERASED, iterator.getVariable());
        site("loop", loop, variable);
        site("loop-binding", iterator.getVariable().getIdentifier(), variable);
        dependency("iterator", input, open, LanguageRuntime.ITERABLE, open.getName(), "()Lceylon/language/Iterator;");
        dependency("next", loop, pull, LanguageRuntime.ITERATOR, pull.getName(), NEXT);
        dependency("finished", loop, finished, LanguageRuntime.SINGLETON, "get_", "()Lceylon/language/Finished;");
        if (boxed) dependency("unbox", iterator.getVariable().getIdentifier(), unit.getBooleanDeclaration(),
                LanguageRuntime.BOOLEAN, UNBOX, "()Z");
        var body = lowerBlock(clause.getBlock());
        locals.remove(variable);
        var acquisition = new RuntimeMemberCall(CURSOR, stream, open.getName(), List.of(), at(input));
        return new Statement("stream", binding.binding(), binding.type(), acquisition, body, List.of(), at(loop), null, target);
    }

    private Statement branch(Tree.IfStatement branch) {
        var clause = branch.getIfClause();
        var tests = clause.getConditionList().getConditions();
        if (receiver != null && tests.getFirst() instanceof Tree.IsCondition condition) {
            require(tests.size() == 1 && branch.getElseClause() != null, branch, "the initial Finished test and empty branch");
            var initial = finishedBinding(condition);
            var body = lowerBlock(clause.getBlock());
            locals.remove(condition.getVariable().getDeclarationModel());
            var alternative = lowerBlock(branch.getElseClause().getBlock());
            return new Statement("scope", null, null, null, List.of(initial,
                    new Statement("if", null, null, notFinished(initial, condition), body, alternative, at(branch))),
                    List.of(), at(branch));
        }
        if (receiver != null && tests.getFirst() instanceof Tree.ExistsCondition exists) {
            require(tests.size() == 2 && tests.getLast() instanceof Tree.BooleanCondition && branch.getElseClause() == null
                    && !exists.getNot(), branch, "a positive element guard and checked predicate");
            require(exists.getVariable() instanceof Tree.Variable, exists, "a checked exists variable");
            var variable = (Tree.Variable) exists.getVariable();
            var value = expression(variable.getSpecifierExpression().getExpression().getTerm());
            require(value instanceof LocalRead, exists, "a guarded existing element");
            var read = (LocalRead) value;
            locals.put(variable.getDeclarationModel(), new Parameter(read.type(), read.binding()));
            var test = expression(((Tree.BooleanCondition) tests.getLast()).getExpression().getTerm());
            var body = lowerBlock(clause.getBlock());
            locals.remove(variable.getDeclarationModel());
            site("exists", exists, variable.getDeclarationModel());
            var present = new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT,
                    new IdentityExpr(value, new NullLiteral(at(exists)), at(exists)), at(exists));
            var both = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.AND, present, test, at(exists));
            return new Statement("if", null, null, both, body, List.of(), at(branch));
        }
        require(branch.getElseClause() == null && tests.size() == 1 && tests.getFirst() instanceof Tree.BooleanCondition,
                branch, "one checked Boolean condition without an else clause");
        var condition = ((Tree.BooleanCondition) tests.getFirst()).getExpression().getTerm();
        var test = expression(condition);
        require(test.type() == Kind.BOOLEAN, condition, "a primitive Boolean condition");
        site("condition", condition, null);
        return new Statement("if", null, null, test, lowerBlock(clause.getBlock()), List.of(), at(branch));
    }

    private Statement finishedBinding(Tree.IsCondition condition) {
        var variable = condition.getVariable();
        var unit = condition.getUnit();
        require(condition.getNot() && condition.getType().getTypeModel().getDeclaration() == unit.getLanguageModuleDeclaration("Finished")
                && variable.getSpecifierExpression() != null, condition, "a checked negative Finished binding");
        var read = expression(variable.getSpecifierExpression().getExpression().getTerm());
        require(read.type() == Kind.ERASED, condition, "an erased iterator pull");
        var binding = bind(variable.getDeclarationModel(), Kind.ERASED, variable);
        site("finished-binding", condition, variable.getDeclarationModel());
        return statement("local", binding.binding(), binding.type(), read, variable);
    }

    private Expr notFinished(Statement bound, Node site) {
        var finished = site.getUnit().getLanguageModuleDeclaration("finished");
        dependency("finished", site, finished, LanguageRuntime.SINGLETON, "get_", "()Lceylon/language/Finished;");
        return new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, new IdentityExpr(
                new LocalRead(bound.type(), bound.binding(), at(site)),
                new RuntimeCall(FINISHED, LanguageRuntime.SINGLETON, "get_", List.of(), at(site)), at(site)), at(site));
    }

    private Statement whileLoop(Tree.WhileStatement loop) {
        var tests = loop.getWhileClause().getConditionList().getConditions();
        require(tests.size() == 1 && tests.getFirst() instanceof Tree.IsCondition, loop, "a checked pull and Finished guard");
        var condition = (Tree.IsCondition) tests.getFirst();
        var next = finishedBinding(condition);
        var test = notFinished(next, condition);
        var body = lowerBlock(loop.getWhileClause().getBlock());
        locals.remove(condition.getVariable().getDeclarationModel());
        var target = new Loop(nextLoop++);
        var stop = new Statement("break", null, null, null, List.of(), List.of(), at(loop), null, target);
        var block = new ArrayList<Statement>();
        block.add(next);
        block.add(new Statement("if", null, null, new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, test, at(loop)),
                List.of(stop), List.of(), at(loop)));
        block.addAll(body);
        return new Statement("while", null, null, new BooleanLiteral(true, at(loop)), block, List.of(), at(loop), null, target);
    }

    private Statement assertion(Tree.Assertion assertion) {
        var tests = assertion.getConditionList().getConditions();
        require(tests.size() == 1 && tests.getFirst() instanceof Tree.IsCondition, assertion, "the checked empty receiver assertion");
        var condition = (Tree.IsCondition) tests.getFirst();
        var variable = condition.getVariable();
        var unit = assertion.getUnit();
        require(!condition.getNot() && condition.getType().getTypeModel().getDeclaration() == unit.getIterableDeclaration().getTypeParameters().getLast()
                && variable.getSpecifierExpression() != null
                && variable.getSpecifierExpression().getExpression().getTerm() instanceof Tree.BaseMemberExpression read
                && read.getDeclaration() == unit.getNullValueDeclaration(), condition, "the real Absent test against null");
        assertedNulls.add(variable.getDeclarationModel());
        site("absence-assertion", assertion, condition.getType().getTypeModel().getDeclaration());
        Expr check;
        if (explicitAccumulator) {
            var absent = new LocalRead(new Reference(LanguageRuntime.TYPE_DESCRIPTOR), "$absent", at(condition));
            var slot = IterableAccumulatorProduct.MAX_ABSENCE;
            dependency("checked-absence", condition, condition.getType().getTypeModel().getDeclaration(),
                    slot.owner(), slot.member(), slot.descriptor());
            check = new RuntimeCall(Kind.BOOLEAN, slot.owner(), slot.member(), List.of(thisRead(condition), absent), at(condition));
        } else {
            dependency("absence-evidence", condition, condition.getType().getTypeModel().getDeclaration(),
                    LanguageRuntime.ITERABLE, "$allowsEmptyReduction$", "()Z");
            check = new RuntimeMemberCall(Kind.BOOLEAN, thisRead(condition), "$allowsEmptyReduction$", List.of(), at(condition));
        }
        var failure = new ConstructExpr(new Reference("ceylon.language.AssertionError"), "ceylon.language.AssertionError",
                List.of(new StringLiteral("iterable must be empty", at(assertion))), at(assertion));
        return new Statement("if", null, null, new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, check, at(assertion)),
                List.of(statement("throw", null, null, failure, assertion)), List.of(), at(assertion));
    }

    private Statement returned(Tree.Return returned) {
        var value = expression(returned.getExpression().getTerm());
        require(value.type() == result || result == ELEMENT && (value.type() == Kind.ERASED || value.type() == Kind.NULL)
                || result == Kind.ERASED && value.type() == Kind.NULL, returned, "the checked function result carrier");
        if (result == ELEMENT && value.type() != Kind.NULL) value = new CastExpr(ELEMENT, value, at(returned));
        site("return", returned, syntax.getDeclarationModel());
        return statement("return", null, null, value, returned);
    }

    private Statement local(Tree.AttributeDeclaration local) {
        var model = local.getDeclarationModel();
        var initializer = local.getSpecifierOrInitializerExpression();
        require(initializer != null && !(initializer instanceof Tree.LazySpecifierExpression),
                local, "an eager checked stream initializer");
        var value = expression(initializer.getExpression().getTerm());
        var kind = receiver == null || model.getType().isExactly(local.getUnit().getIntegerType()) ? Kind.INTEGER
                : value.type().equals(CURSOR) ? CURSOR : Kind.ERASED;
        require(kind == Kind.ERASED ? value.type() == Kind.ERASED || value.type() == Kind.NULL
                : kind.equals(value.type()), local, "the checked stream local carrier");
        require(kind == Kind.INTEGER || kind == Kind.ERASED ? model.isVariable() : !model.isVariable(),
                local, "the original stream local mutability");
        var binding = bind(model, kind, local);
        site("local", local.getIdentifier(), model);
        return statement("local", binding.binding(), binding.type(), value, local);
    }

    private Statement effect(Tree.ExpressionStatement statement) {
        if (receiver != null && statement.getExpression().getTerm() instanceof Tree.InvocationExpression call) {
            var value = invoke(call);
            require(value.type() == Kind.ERASED && syntax instanceof Tree.MethodDefinition method
                    && method.getDeclarationModel().isDeclaredVoid(),
                    statement, "the checked void action call");
            return this.statement("eval", null, null, value, statement);
        }
        return increment(statement);
    }

    private Statement assignment(Tree.SpecifierStatement statement) {
        require(statement.getBaseMemberExpression() instanceof Tree.BaseMemberExpression, statement, "an assignment to a checked local");
        var declaration = ((Tree.BaseMemberExpression) statement.getBaseMemberExpression()).getDeclaration();
        var binding = locals.get(declaration);
        require(declaration instanceof Value local && local.isVariable() && binding != null && binding.type() == Kind.ERASED,
                statement, "the original mutable accumulator or search binding");
        var value = expression(statement.getSpecifierExpression().getExpression().getTerm());
        require(value.type() == Kind.ERASED, statement, "the erased checked assignment");
        site("assignment", statement, declaration);
        return this.statement("assign", binding.binding(), binding.type(), value, statement);
    }

    private Statement increment(Tree.ExpressionStatement statement) {
        var term = statement.getExpression().getTerm();
        require(term instanceof Tree.PostfixIncrementOp, term, "a postfix increment on a checked Integer local");
        var region = increment((Tree.UnaryOperatorExpression) term, true);
        return new Statement("scope", null, null, null, region.region().statements(), List.of(), at(statement));
    }

    private RegionExpr increment(Tree.UnaryOperatorExpression term, boolean postfix) {
        require(term.getTerm() instanceof Tree.BaseMemberExpression, term, "an increment on a checked Integer local");
        var operand = (Tree.BaseMemberExpression) term.getTerm();
        var model = operand.getDeclaration();
        var old = expression(operand);
        require(model instanceof Value value && value.isVariable() && old.type() == Kind.INTEGER
                && term.getTypeModel().isExactly(term.getUnit().getIntegerType()), term, "the mutable Integer binding");
        var integer = term.getUnit().getIntegerDeclaration();
        var successor = integer.getDirectMember("successor", null, false);
        require(successor instanceof TypedDeclaration operation && successor.getContainer() == integer && successor.isNative()
                && operation.getType().isExactly(term.getUnit().getIntegerType()), term, "the checked native Integer successor");
        var before = new LocalRead(Kind.INTEGER, "$s" + nextSlot++, at(term));
        var after = new LocalRead(Kind.INTEGER, "$s" + nextSlot++, at(term));
        var update = new RuntimeCall(Kind.INTEGER, LanguageRuntime.INTEGER, SUCCESSOR, List.of(before), at(term));
        site(postfix ? "postfix-increment" : "prefix-increment", term, model);
        dependency("successor", term, successor, LanguageRuntime.INTEGER, SUCCESSOR, "(J)J");
        return new RegionExpr(new Region(updateStatements(old, before, update, after, "assign", locals.get(model).binding()),
                postfix ? before : after), at(term));
    }

    private Expr expression(Tree.Term term) {
        return switch (term) {
            case Tree.BaseMemberExpression read -> read(read);
            case Tree.This self when receiver != null -> thisRead(self);
            case Tree.InvocationExpression call when receiver != null -> invoke(call);
            case Tree.IsOp test when receiver != null -> finished(test);
            case Tree.PostfixIncrementOp increment when receiver != null -> increment(increment, true);
            case Tree.IncrementOp increment when receiver != null -> increment(increment, false);
            case Tree.SmallerOp test when receiver != null -> compare(test, BinaryOperator.LESS);
            case Tree.SmallAsOp test when receiver != null -> compare(test, BinaryOperator.LESS_EQUAL);
            case Tree.EqualOp test when receiver != null -> compare(test, BinaryOperator.EQUAL);
            case Tree.NotOp negation -> {
                var operand = expression(negation.getTerm());
                require(operand.type() == Kind.BOOLEAN && negation.getTypeModel().isExactly(term.getUnit().getBooleanType()),
                        negation, "checked Boolean negation");
                site("negation", negation, null);
                yield new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, operand, at(negation));
            }
            case Tree.NaturalLiteral literal -> {
                require(literal.getTypeModel().isExactly(term.getUnit().getIntegerType()) && literal.getText().matches("[0-9]+"),
                        literal, "a decimal Integer literal");
                site("integer-literal", literal, null);
                yield new IntegerLiteral(Long.parseLong(literal.getText()), at(literal));
            }
            default -> throw failure(term, "a supported checked stream expression");
        };
    }

    private Expr compare(Tree.BinaryOperatorExpression test, BinaryOperator operator) {
        var left = expression(test.getLeftTerm());
        var right = expression(test.getRightTerm());
        if (explicitAccumulator && operator == BinaryOperator.EQUAL && test.getLeftTerm() instanceof Tree.InvocationExpression
                && test.getRightTerm() instanceof Tree.BaseMemberExpression larger
                && larger.getDeclaration() == test.getUnit().getLanguageModuleDeclaration("larger")
                && test.getLeftTerm().getTypeModel().getDeclaration() == test.getUnit().getLanguageModuleDeclaration("Comparison")) {
            site("comparison-identity", test, larger.getDeclaration());
            return new IdentityExpr(left, right, at(test));
        }
        require(left.type() == Kind.INTEGER && right.type() == Kind.INTEGER
                && test.getTypeModel().isExactly(test.getUnit().getBooleanType()), test, "a checked Integer comparison");
        site("integer-comparison", test, null);
        return new BinaryExpr(Kind.BOOLEAN, operator, left, right, at(test));
    }

    private Expr finished(Tree.IsOp test) {
        var unit = test.getUnit();
        require(test.getType().getTypeModel().getDeclaration() == unit.getLanguageModuleDeclaration("Finished"),
                test, "the checked Finished case");
        var operand = expression(test.getTerm());
        require(operand.type() == Kind.ERASED, test, "the erased result of one iterator pull");
        dependency("finished", test, unit.getLanguageModuleDeclaration("finished"), LanguageRuntime.SINGLETON,
                "get_", "()Lceylon/language/Finished;");
        return new FinishedTest(operand, FINISHED, false, at(test));
    }

    private Expr read(Tree.BaseMemberExpression read) {
        var model = read.getDeclaration();
        var local = locals.get(model);
        var unit = read.getUnit();
        if (local != null) {
            require(model instanceof TypedDeclaration typed && (read.getTypeModel().isExactly(typed.getType())
                    || receiver != null && read.getTypeModel().isSubtypeOf(typed.getType())), read,
                    "the exact bound local type");
            site("read", read, model);
            return new LocalRead(local.type(), local.binding(), at(read));
        }
        if (receiver != null && (model == unit.getNullValueDeclaration() || assertedNulls.contains(model))) return new NullLiteral(at(read));
        if (explicitAccumulator && model == unit.getLanguageModuleDeclaration("larger")) {
            dependency("larger", read, model, "ceylon.language.larger_", "get_", "()Lceylon/language/larger_;");
            return new RuntimeCall(new Reference("ceylon.language.larger_"), "ceylon.language.larger_", "get_", List.of(), at(read));
        }
        require(model == unit.getTrueValueDeclaration() || model == unit.getFalseValueDeclaration(), read,
                "the original Boolean case declaration");
        site("boolean-literal", read, model);
        return new BooleanLiteral(model == unit.getTrueValueDeclaration(), at(read));
    }

    private Expr thisRead(Node site) {
        return new LocalRead(new Reference(LanguageRuntime.ITERABLE), explicitAccumulator ? "$receiver" : "this", at(site));
    }

    private Expr invoke(Tree.InvocationExpression call) {
        var primary = call.getPrimary();
        var unit = call.getUnit();
        require(call.getNamedArgumentList() == null && call.getPositionalArgumentList() != null,
                call, "an original checked positional stream call");
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        var count = unit.getIterableDeclaration().getDirectMember("count", null, false);
        if (primary instanceof Tree.BaseMemberExpression member && member.getDeclaration() == count
                && arguments.size() == 1 && arguments.getFirst() instanceof Tree.ListedArgument argument
                && argument.getExpression().getTerm() instanceof Tree.FunctionArgument function)
            return count(call, function, count);
        if (primary instanceof Tree.BaseMemberExpression member && member.getDeclaration() == callback) {
            require((arguments.size() == 1 || arguments.size() == 2)
                    && arguments.stream().allMatch(Tree.ListedArgument.class::isInstance), call, "an exact checked unary or binary callback");
            var formal = (org.eclipse.ceylon.model.typechecker.model.Function) callback;
            require(formal.getFirstParameterList().getParameters().size() == arguments.size(), call, "the declared callback arity");
            if (explicitAccumulator) for (int index = 0; index < arguments.size(); index++) {
                var operand = ((Tree.ListedArgument) arguments.get(index)).getExpression();
                require(operand.getTypeModel().isExactly(formal.getFirstParameterList().getParameters().get(index).getType()),
                        operand, "the exact accumulator callback operand");
            }
            var shape = arguments.size() == 1 ? CALL1 : CALL2;
            var target = new LocalRead(CALLABLE, locals.get(callback).binding(), at(member));
            var operands = arguments.stream().map(arg -> expression(((Tree.ListedArgument) arg).getExpression().getTerm())).toList();
            var raw = new RuntimeMemberCall(Kind.ERASED, target, "$call$", operands, at(call));
            dependency("callback", call, callback, LanguageRuntime.CALLABLE, "$call$", shape);
            if (!call.getTypeModel().isExactly(unit.getBooleanType())) return raw;
            dependency("unbox", call, unit.getBooleanDeclaration(), LanguageRuntime.BOOLEAN, UNBOX, "()Z");
            return new RuntimeMemberCall(Kind.BOOLEAN, new CastExpr(BOOLEAN_BOX, raw, at(call)), UNBOX, List.of(), at(call));
        }
        var open = unit.getIterableDeclaration().getDirectMember("iterator", null, false);
        if (primary instanceof Tree.BaseMemberExpression member && member.getDeclaration() == open && arguments.isEmpty()) {
            dependency("iterator", call, open, LanguageRuntime.ITERABLE, open.getName(), "()Lceylon/language/Iterator;");
            return new RuntimeMemberCall(CURSOR, thisRead(call), open.getName(), List.of(), at(call));
        }
        var pull = unit.getIteratorDeclaration().getDirectMember("next", null, false);
        require(primary instanceof Tree.QualifiedMemberExpression member && member.getDeclaration() == pull
                && arguments.isEmpty(), call, "the original checked Iterator.next slot");
        var cursor = expression(((Tree.QualifiedMemberExpression) primary).getPrimary());
        require(cursor.type().equals(CURSOR), call, "the original acquired iterator");
        dependency("next", call, pull, LanguageRuntime.ITERATOR, pull.getName(), NEXT);
        return new RuntimeMemberCall(Kind.ERASED, cursor, pull.getName(), List.of(), at(call));
    }

    private Expr count(Tree.InvocationExpression call, Tree.FunctionArgument argument, Declaration count) {
        var unit = call.getUnit();
        var model = argument.getDeclarationModel();
        var parameters = model.getFirstParameterList().getParameters();
        require(parameters.size() == 1 && parameters.getFirst().getType().getDeclaration()
                == unit.getIterableDeclaration().getTypeParameters().getFirst()
                && model.getType().isExactly(unit.getBooleanType()) && argument.getExpression() != null
                && call.getTypeModel().isExactly(unit.getIntegerType()), argument, "the checked unary size predicate");
        var parameter = bind(parameters.getFirst().getModel(), Kind.ERASED, argument);
        var value = expression(argument.getExpression().getTerm());
        locals.remove(parameters.getFirst().getModel());
        require(value instanceof BooleanLiteral literal && literal.value(), argument, "the noncapturing always-true predicate");
        var name = "Iterable$SizePredicate";
        var body = new Function("$invoke", Kind.BOOLEAN, List.of(parameter),
                List.of(statement("return", null, null, value, argument)), at(argument));
        var signature = new Callable(name, new Logical(Kind.BOOLEAN, List.of()), List.of(new Logical(Kind.ERASED, List.of())));
        closures.add(new Closure(name, signature, List.of(), body, false, at(argument)));
        site("predicate", argument, model);
        dependency("count", call, count, LanguageRuntime.ITERABLE, count.getName(), "(Lceylon/language/Callable;)J");
        return new RuntimeMemberCall(Kind.INTEGER, thisRead(call), count.getName(),
                List.of(new ConstructExpr(CALLABLE, "ceylon.language." + name, List.of(), at(argument))), at(call));
    }

    private static boolean booleanStream(Type type, Node site) {
        var unit = site.getUnit();
        return type.getDeclaration() == unit.getIterableDeclaration() && type.isExactly(unit.getIterableType(unit.getBooleanType()));
    }

    private static Kind scalar(Type type, Node site) {
        if (type.isExactly(site.getUnit().getBooleanType())) return Kind.BOOLEAN;
        if (type.isExactly(site.getUnit().getIntegerType())) return Kind.INTEGER;
        throw failure(site, "a primitive Boolean or Integer result");
    }

    private Parameter bind(Declaration model, Kind type, Node site) {
        var parameter = new Parameter(type, "$v" + nextSlot++);
        require(locals.putIfAbsent(model, parameter) == null, site, "a unique declaration identity");
        return parameter;
    }

    private Statement statement(String operation, String binding, Kind type, Expr expression, Node node) {
        return new Statement(operation, binding, type, expression, List.of(), List.of(), at(node));
    }

    private Location at(Node site) {
        var token = site.getToken();
        return new Location(source, token.getLine(), token.getCharPositionInLine() + 1);
    }

    private void site(String kind, Node site, Declaration declaration) {
        dependency(kind, site, declaration, "", "", "");
    }

    private void dependency(String kind, Node site, Declaration declaration, String owner, String member, String descriptor) {
        sites.add(new Site(kind, at(site), declaration == null ? "" : declaration.getQualifiedNameString(), owner, member,
                descriptor, site, declaration));
    }

    private static IllegalStateException failure(Node site, String expected) {
        return new IllegalStateException("Unsupported checked stream body at " + site.getUnit().getFilename()
                + ":" + site.getToken().getLine() + ": expected " + expected);
    }

    private static void require(boolean condition, Node site, String expected) {
        if (!condition) throw failure(site, expected);
    }
}
