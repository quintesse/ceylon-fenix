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
    private static final String NEXT = "()Ljava/lang/Object;";
    private static final String UNBOX = "booleanValue";
    private static final String SUCCESSOR = "getSuccessor";

    record Site(String kind, Location at, String declaration, String jvmOwner, String member, String descriptor) {}
    record Lowered(Function function, String descriptor, String logical, List<Site> sites) {}

    private final String source;
    private final Tree.MethodDefinition syntax;
    private final Map<Declaration, Parameter> locals = new IdentityHashMap<>();
    private final List<Site> sites = new ArrayList<>();
    private final Kind result;
    private int nextSlot;
    private int nextLoop;

    private CheckedStreamBody(String source, Tree.MethodDefinition syntax) {
        this.source = source;
        this.syntax = syntax;
        result = scalar(syntax.getDeclarationModel().getType(), syntax);
    }

    static Lowered lower(String source, Tree.MethodDefinition syntax) {
        return new CheckedStreamBody(source, syntax).lower();
    }

    private Lowered lower() {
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
                LanguageRuntime.ITERABLE, "", "Lceylon/language/Iterable;"));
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
                case Tree.ExpressionStatement update -> increment(update);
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
        require(stream.type().equals(STREAM) && booleanStream(input.getTypeModel(), input)
                && !variable.isVariable() && variable.getType().isExactly(unit.getBooleanType()),
                iterator, "the checked stream input and immutable Boolean loop variable");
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
        target.finished = new Reference(LanguageRuntime.SINGLETON);
        target.unboxing = new RuntimeUnboxing(BOOLEAN_BOX, UNBOX);
        var binding = bind(variable, Kind.BOOLEAN, iterator.getVariable());
        site("loop", loop, variable);
        site("loop-binding", iterator.getVariable().getIdentifier(), variable);
        dependency("iterator", input, open, LanguageRuntime.ITERABLE, open.getName(), "()Lceylon/language/Iterator;");
        dependency("next", loop, pull, LanguageRuntime.ITERATOR, pull.getName(), NEXT);
        dependency("finished", loop, finished, LanguageRuntime.SINGLETON, "get_", "()Lceylon/language/Finished;");
        dependency("unbox", iterator.getVariable().getIdentifier(), unit.getBooleanDeclaration(), LanguageRuntime.BOOLEAN, UNBOX, "()Z");
        var body = lowerBlock(clause.getBlock());
        locals.remove(variable);
        var acquisition = new RuntimeMemberCall(CURSOR, stream, open.getName(), List.of(), at(input));
        return new Statement("stream", binding.binding(), binding.type(), acquisition, body, List.of(), at(loop), null, target);
    }

    private Statement branch(Tree.IfStatement branch) {
        var clause = branch.getIfClause();
        var tests = clause.getConditionList().getConditions();
        require(branch.getElseClause() == null && tests.size() == 1 && tests.getFirst() instanceof Tree.BooleanCondition,
                branch, "one checked Boolean condition without an else clause");
        var condition = ((Tree.BooleanCondition) tests.getFirst()).getExpression().getTerm();
        var test = expression(condition);
        require(test.type() == Kind.BOOLEAN, condition, "a primitive Boolean condition");
        site("condition", condition, null);
        return new Statement("if", null, null, test, lowerBlock(clause.getBlock()), List.of(), at(branch));
    }

    private Statement returned(Tree.Return returned) {
        var value = expression(returned.getExpression().getTerm());
        require(value.type() == result, returned, "the checked function result carrier");
        site("return", returned, syntax.getDeclarationModel());
        return statement("return", null, null, value, returned);
    }

    private Statement local(Tree.AttributeDeclaration local) {
        var model = local.getDeclarationModel();
        var initializer = local.getSpecifierOrInitializerExpression();
        require(model.isVariable() && model.getType().isExactly(local.getUnit().getIntegerType())
                && initializer != null && !(initializer instanceof Tree.LazySpecifierExpression),
                local, "a mutable Integer local with eager initialization");
        var value = expression(initializer.getExpression().getTerm());
        require(value.type() == Kind.INTEGER, local, "an Integer initializer");
        var binding = bind(model, Kind.INTEGER, local);
        site("local", local.getIdentifier(), model);
        return statement("local", binding.binding(), binding.type(), value, local);
    }

    private Statement increment(Tree.ExpressionStatement statement) {
        var term = statement.getExpression().getTerm();
        require(term instanceof Tree.PostfixIncrementOp && ((Tree.PostfixIncrementOp) term).getTerm() instanceof Tree.BaseMemberExpression,
                term, "a postfix increment on a checked Integer local");
        var operand = (Tree.BaseMemberExpression) ((Tree.PostfixIncrementOp) term).getTerm();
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
        site("postfix-increment", term, model);
        dependency("successor", term, successor, LanguageRuntime.INTEGER, SUCCESSOR, "(J)J");
        return new Statement("scope", null, null, null,
                updateStatements(old, before, update, after, "assign", locals.get(model).binding()), List.of(), at(statement));
    }

    private Expr expression(Tree.Term term) {
        return switch (term) {
            case Tree.BaseMemberExpression read -> read(read);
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

    private Expr read(Tree.BaseMemberExpression read) {
        var model = read.getDeclaration();
        var local = locals.get(model);
        var unit = read.getUnit();
        if (local != null) {
            require(model instanceof TypedDeclaration typed && read.getTypeModel().isExactly(typed.getType()), read,
                    "the exact bound local type");
            site("read", read, model);
            return new LocalRead(local.type(), local.binding(), at(read));
        }
        require(model == unit.getTrueValueDeclaration() || model == unit.getFalseValueDeclaration(), read,
                "the original Boolean case declaration");
        site("boolean-literal", read, model);
        return new BooleanLiteral(model == unit.getTrueValueDeclaration(), at(read));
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
        sites.add(new Site(kind, at(site), declaration == null ? "" : declaration.getQualifiedNameString(), owner, member, descriptor));
    }

    private static IllegalStateException failure(Node site, String expected) {
        return new IllegalStateException("Unsupported checked stream body at " + site.getUnit().getFilename()
                + ":" + site.getToken().getLine() + ": expected " + expected);
    }

    private static void require(boolean condition, Node site, String expected) {
        if (!condition) throw failure(site, expected);
    }
}
