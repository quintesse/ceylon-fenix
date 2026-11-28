package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import static org.eclipse.ceylon.fenix.jvm.CheckedOrderingRuntimeProduct.Slot;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Checked captured object lowering shared by Iterable's predicate comprehension and object-expression producers. */
final class CheckedPredicateBody {
    static final String SOURCE = IterableMapRuntimeProduct.UPSTREAM;
    static final String TYPE = "Lorg/eclipse/ceylon/compiler/java/runtime/model/TypeDescriptor;";
    static final String ITERABLE = "Lceylon/language/Iterable;";
    static final String ITERATOR = "Lceylon/language/Iterator;";
    static final String CALLABLE = "Lceylon/language/Callable;";
    static final String SEQUENTIAL = "Lceylon/language/Sequential;";
    static final String OBJECT = "Ljava/lang/Object;";
    private static final Reference ELEMENT = new Reference("Element");
    private static final Reference INPUT = new Reference(LanguageRuntime.ITERABLE, List.of(ELEMENT, new Reference("java.lang.Object")));
    private static final Reference STREAM = new Reference(LanguageRuntime.ITERABLE, List.of(ELEMENT, new Reference("ceylon.language.Null")));
    private static final Reference CURSOR = new Reference(LanguageRuntime.ITERATOR, List.of(ELEMENT));
    private static final Reference SEQUENCE = new Reference(LanguageRuntime.SEQUENTIAL, List.of(ELEMENT));
    private static final Reference PREDICATE = new Reference(LanguageRuntime.CALLABLE, List.of(new Reference("ceylon.language.Boolean")));
    private static final Reference DESCRIPTOR = new Reference(LanguageRuntime.TYPE_DESCRIPTOR);
    private static final Reference FINISHED = new Reference("ceylon.language.Finished");
    private static final Reference BOXED_BOOLEAN = new Reference(LanguageRuntime.BOOLEAN);
    private static final Parameter RECEIVER = new Parameter(INPUT, "$receiver");
    private static final Parameter REIFIED = new Parameter(DESCRIPTOR, "$elementType");
    private static final Parameter TEST = new Parameter(PREDICATE, "$predicate");

    record Call(Node syntax, Declaration target, Slot caller, Slot callee, java.lang.classfile.Opcode opcode) {}
    record Method(Node syntax, Function body, Slot slot) {}
    record Field(Parameter binding, Expr initial) {}
    record ObjectBody(Node syntax, String name, boolean cursor, List<Parameter> captures, List<Field> fields, List<Method> methods) {}
    record Result(Function body, List<ObjectBody> objects, List<Call> calls) {}
    private static final class Scope {
        final Scope parent;
        final String owner;
        final boolean cursor;
        final Declaration checkedOwner;
        final Map<Parameter, Expr> captures = new LinkedHashMap<>();
        Scope(Scope parent, String owner, boolean cursor, Declaration checkedOwner) {
            this.parent = parent;
            this.owner = owner;
            this.cursor = cursor;
            this.checkedOwner = checkedOwner;
        }
    }

    private final Tree.MethodDeclaration root;
    private final org.eclipse.ceylon.model.typechecker.model.Unit unit;
    private final Declaration callback;
    private final Declaration element;
    private final Map<Declaration, Parameter> bindings = new IdentityHashMap<>();
    private final Map<Parameter, Scope> origins = new IdentityHashMap<>();
    private final List<ObjectBody> objects = new ArrayList<>();
    private final List<Call> calls = new ArrayList<>();
    private Scope scope;
    private Slot method;
    private int names;
    private int next;

    private CheckedPredicateBody(Tree.MethodDeclaration root, Slot method) {
        this.root = root;
        this.method = method;
        unit = root.getUnit();
        element = unit.getIterableDeclaration().getTypeParameters().getFirst();
        var model = root.getDeclarationModel();
        require(model.getContainer() == unit.getIterableDeclaration() && model.isDefault() && !model.isNative()
                && model.getParameterLists().size() == 1 && model.getFirstParameterList().getParameters().size() == 1
                && root.getSpecifierExpression() != null, root, "an original checked Iterable predicate specifier");
        var parameter = model.getFirstParameterList().getParameters().getFirst();
        require(!parameter.isDefaulted() && !parameter.isSequenced()
                && parameter.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function predicate
                && predicate.getFirstParameterList().getParameters().size() == 1
                && predicate.getFirstParameterList().getParameters().getFirst().getType().getDeclaration() == element
                && predicate.getType().isExactly(unit.getBooleanType()), root, "the checked unary Element predicate");
        callback = parameter.getModel();
        bindings.put(callback, TEST);
    }

    static Result lower(Tree.MethodDeclaration syntax, Slot entry) {
        var lowerer = new CheckedPredicateBody(syntax, entry);
        var body = lowerer.expression(syntax.getSpecifierExpression().getExpression());
        require(body.type().equals(STREAM) || body.type().equals(SEQUENCE), syntax, "the checked stream or sequence result");
        var function = new Function(entry.member(), body.type(), List.of(RECEIVER, REIFIED, TEST),
                List.of(stmt("return", null, body, syntax)), at(syntax));
        return new Result(new ExpressionRegions().function(function), List.copyOf(lowerer.objects), List.copyOf(lowerer.calls));
    }

    private Expr expression(Tree.Term term) {
        return switch (term) {
            case Tree.Expression wrapper -> expression(wrapper.getTerm());
            case Tree.This ignored -> read(RECEIVER, term);
            case Tree.Outer ignored -> outer(term);
            case Tree.BaseMemberExpression read -> read(read);
            case Tree.QualifiedMemberExpression read -> property(read);
            case Tree.InvocationExpression invocation -> invocation(invocation);
            case Tree.NotOp negated -> not(expression(negated.getTerm()), term);
            case Tree.SumOp sum -> {
                require(sum.getTypeModel().isExactly(unit.getStringType()), sum, "the checked iterator string refinement");
                yield new BinaryExpr(Kind.STRING, BinaryOperator.ADD, expression(sum.getLeftTerm()), expression(sum.getRightTerm()), at(sum));
            }
            case Tree.StringLiteral text -> new StringLiteral(text.getText(), at(text));
            case Tree.LetExpression let -> let(let);
            case Tree.ObjectExpression object -> object(object);
            case Tree.SequenceEnumeration listing -> comprehension(listing);
            default -> throw failure(term, "a checked predicate-stream expression");
        };
    }

    private Expr read(Tree.BaseMemberExpression read) {
        var declaration = read.getDeclaration();
        var binding = bindings.get(declaration);
        if (binding != null) return read(binding, read);
        if (declaration == unit.getTrueValueDeclaration() || declaration == unit.getFalseValueDeclaration())
            return new BooleanLiteral(declaration == unit.getTrueValueDeclaration(), at(read));
        if (declaration == unit.getLanguageModuleDeclaration("finished")) return finished(read);
        if (declaration == unit.getLanguageModuleDeclaration("emptyIterator"))
            return linkedStatic(CURSOR, read, declaration,
                    new Slot("ceylon.language.emptyIterator_", "get_", "()" + ITERATOR));
        throw failure(read, "the checked local, predicate or canonical object");
    }

    private Expr outer(Tree.Term term) {
        require(scope != null, term, "a lexical outer receiver");
        if (!scope.cursor || scope.parent == null) {
            require(term.getTypeModel().getDeclaration() == unit.getIterableDeclaration(), term, "the original Iterable outer receiver");
            return read(RECEIVER, term);
        }
        require(term.getTypeModel().getDeclaration() == scope.parent.checkedOwner, term, "the actual enclosing checked stream object");
        var view = new Parameter(new Reference(scope.parent.owner, List.of(ELEMENT)), "$outer");
        scope.captures.computeIfAbsent(view, ignored -> new LocalRead(view.type(), "this", at(term)));
        return new LocalRead(view.type(), view.binding(), at(term));
    }

    private Expr read(Parameter parameter, Node site) { return read(parameter, scope, site); }

    private Expr read(Parameter parameter, Scope target, Node site) {
        if (target != null && origins.get(parameter) != target)
            target.captures.computeIfAbsent(parameter, ignored -> read(parameter, target.parent, site));
        return new LocalRead(parameter.type(), parameter.binding(), at(site));
    }

    private Parameter bind(Declaration declaration, Kind kind, Node site) {
        var parameter = new Parameter(kind, "$v" + next++);
        require(bindings.putIfAbsent(declaration, parameter) == null, site, "one checked local binding");
        origins.put(parameter, scope);
        return parameter;
    }

    private Expr property(Tree.QualifiedMemberExpression property) {
        var original = unit.getObjectDeclaration().getDirectMember("string", null, false);
        require(refines(property.getDeclaration(), original), property, "the checked Object.string refinement");
        var outer = expression(property.getPrimary());
        require(property.getPrimary() instanceof Tree.Outer && outer.type() instanceof Reference, property, "the concrete enclosing view");
        return linkedVirtual(Kind.STRING, property, property.getDeclaration(), outer,
                new Slot(((Reference) outer.type()).binding(), "toString", "()Ljava/lang/String;"));
    }

    private Expr invocation(Tree.InvocationExpression call) {
        require(call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression, call, "one resolved checked call");
        var primary = (Tree.StaticMemberOrTypeExpression) call.getPrimary();
        var target = primary.getDeclaration();
        var arguments = CheckedArguments.written(call, (org.eclipse.ceylon.model.typechecker.model.Function) target);
        require(arguments != null, call, "exact checked positional arguments");
        var inputs = arguments.values().stream().map(this::expression).toList();
        if (target == callback) {
            require(inputs.size() == 1 && call.getTypeModel().isExactly(unit.getBooleanType()), call, "one checked predicate argument");
            var invoked = linkedVirtual(Kind.ERASED, call, target, read(TEST, call),
                    new Slot(LanguageRuntime.CALLABLE, "$call$", "(" + OBJECT + ")" + OBJECT), inputs.getFirst());
            return linkedVirtual(Kind.BOOLEAN, call, unit.getBooleanDeclaration(), new CastExpr(BOXED_BOOLEAN, invoked, at(call)),
                    new Slot(LanguageRuntime.BOOLEAN, "booleanValue", "()Z"));
        }
        var receiver = primary instanceof Tree.QualifiedMemberExpression member
                ? expression(member.getPrimary()) : read(RECEIVER, call);
        var iterable = unit.getIterableDeclaration();
        if (target == iterable.getDirectMember("iterator", null, false) && inputs.isEmpty())
            return open(call, receiver);
        if (target == unit.getIteratorDeclaration().getDirectMember("next", null, false) && inputs.isEmpty())
            return pull(call, receiver);
        if (target == iterable.getDirectMember("filter", null, false) && inputs.size() == 1)
            return linkedVirtual(STREAM, call, target, receiver, new Slot(LanguageRuntime.ITERABLE, "filter", "(" + CALLABLE + ")" + ITERABLE), inputs.getFirst());
        if (target == iterable.getDirectMember("sequence", null, false) && inputs.isEmpty())
            return linkedVirtual(SEQUENCE, call, target, receiver, new Slot(LanguageRuntime.ITERABLE, "sequence", "()" + SEQUENTIAL));
        throw failure(call, "an original resolved Iterable, Iterator or predicate call");
    }

    private Expr open(Node site, Expr receiver) {
        return linkedVirtual(CURSOR, site, unit.getIterableDeclaration().getDirectMember("iterator", null, false), receiver,
                new Slot(LanguageRuntime.ITERABLE, "iterator", "()" + ITERATOR));
    }

    private Expr pull(Node site, Expr receiver) {
        return linkedVirtual(Kind.ERASED, site, unit.getIteratorDeclaration().getDirectMember("next", null, false), receiver,
                new Slot(LanguageRuntime.ITERATOR, "next", "()" + OBJECT));
    }

    private Expr finished(Node site) {
        return linkedStatic(FINISHED, site, unit.getLanguageModuleDeclaration("finished"),
                new Slot(LanguageRuntime.SINGLETON, "get_", "()Lceylon/language/Finished;"));
    }

    private Expr notFinished(Expr operand, Node site) {
        return not(new IdentityExpr(operand, finished(site), at(site)), site);
    }

    private Expr let(Tree.LetExpression let) {
        var clause = let.getLetClause();
        require(clause.getVariables().size() == 1 && clause.getVariables().getFirst() instanceof Tree.Variable,
                let, "one immutable lexical cursor");
        var variable = (Tree.Variable) clause.getVariables().getFirst();
        var declaration = variable.getDeclarationModel();
        var value = expression(variable.getSpecifierExpression().getExpression());
        require(!declaration.isVariable() && value.type().equals(CURSOR), variable, "a checked cursor initializer");
        var binding = bind(declaration, CURSOR, variable);
        var result = expression(clause.getExpression());
        bindings.remove(declaration);
        return new RegionExpr(new Region(List.of(stmt("local", binding, value, variable)), result), at(let));
    }

    private Expr object(Tree.ObjectExpression object) {
        var type = object.getAnonymousClass().getType();
        var cursor = type.getSupertype(unit.getIteratorDeclaration());
        boolean iterator = cursor != null;
        require(iterator ? cursor.getTypeArgumentList().getFirst().getDeclaration() == element : nullableIterable(type),
                object, "an original Iterator<Element> or Iterable<Element,Null> object");
        var previous = scope;
        var name = className(iterator);
        scope = new Scope(previous, name, iterator, object.getAnonymousClass());
        var fields = new ArrayList<Field>();
        var members = new ArrayList<Method>();
        for (var item : object.getClassBody().getStatements()) {
            if (item instanceof Tree.AttributeDeclaration state) {
                var declaration = state.getDeclarationModel();
                require(iterator && declaration.isVariable() && declaration.getType().isExactly(unit.getBooleanType()), state,
                        "the original mutable Boolean cursor field");
                fields.add(new Field(bind(declaration, Kind.BOOLEAN, state), expression(state.getSpecifierOrInitializerExpression().getExpression())));
            } else if (item instanceof Tree.AnyMethod implementation) {
                members.add(method(implementation));
            } else if (item instanceof Tree.SpecifierStatement refinement) {
                members.add(shortcut(refinement));
            } else throw failure(item, "a cursor field, method or string refinement");
        }
        fields.forEach(field -> bindings.values().removeIf(binding -> binding == field.binding()));
        return closeObject(object, previous, name, iterator, fields, members, iterator ? CURSOR : STREAM);
    }

    private Method method(Tree.AnyMethod syntax) {
        var declaration = syntax.getDeclarationModel();
        var previous = method;
        var owner = scope.cursor ? unit.getIteratorDeclaration() : unit.getIterableDeclaration();
        var member = scope.cursor ? "next" : "iterator";
        require(declaration.getRefinedDeclaration() == owner.getDirectMember(member, null, false)
                && declaration.getFirstParameterList().getParameters().isEmpty(), syntax, "the actual checked cursor operation");
        method = new Slot(scope.owner, member, "()" + (scope.cursor ? OBJECT : ITERATOR));
        var body = syntax instanceof Tree.MethodDefinition definition ? block(definition.getBlock())
                : List.of(stmt("return", null, expression(((Tree.MethodDeclaration) syntax).getSpecifierExpression().getExpression()), syntax));
        var result = new Method(syntax, new Function(member, scope.cursor ? Kind.ERASED : CURSOR, List.of(), body, at(syntax)), method);
        method = previous;
        return result;
    }

    private Method shortcut(Tree.SpecifierStatement refinement) {
        var original = unit.getObjectDeclaration().getDirectMember("string", null, false);
        boolean opens = refines(refinement.getDeclaration(), unit.getIterableDeclaration().getDirectMember("iterator", null, false));
        require(opens && !scope.cursor || scope.cursor && refines(refinement.getDeclaration(), original), refinement,
                "the actual iterator or string shortcut");
        var previous = method;
        method = opens ? new Slot(scope.owner, "iterator", "()" + ITERATOR)
                : new Slot(scope.owner, "toString", "()Ljava/lang/String;");
        var value = expression(refinement.getSpecifierExpression().getExpression());
        var body = new Function(method.member(), opens ? CURSOR : Kind.STRING, List.of(),
                List.of(stmt("return", null, value, refinement)), at(refinement));
        var result = new Method(refinement, body, method);
        method = previous;
        return result;
    }

    private Expr closeObject(Node syntax, Scope previous, String name, boolean cursor, List<Field> fields, List<Method> methods, Kind result) {
        var captured = new ArrayList<>(scope.captures.keySet());
        var arguments = new ArrayList<Expr>();
        arguments.add(new LocalRead(REIFIED.type(), REIFIED.binding(), at(syntax)));
        arguments.addAll(scope.captures.values());
        objects.add(new ObjectBody(syntax, name, cursor, captured, fields, methods));
        scope = previous;
        return new ConstructExpr(result, name + "<>", arguments, at(syntax));
    }

    private boolean nullableIterable(Type type) {
        var view = type.getSupertype(unit.getIterableDeclaration());
        return view != null && view.getTypeArgumentList().getFirst().getDeclaration() == element
                && view.getTypeArgumentList().getLast().isNull();
    }

    private String className(boolean cursor) {
        return "ceylon.language.Iterable$" + root.getDeclarationModel().getName() + "$"
                + (cursor ? "Cursor" : "View") + names++;
    }

    private List<Statement> block(Tree.Block block) {
        var statements = new ArrayList<Statement>();
        var lexical = new ArrayList<Declaration>();
        for (var item : block.getStatements()) {
            switch (item) {
                case Tree.Return returned -> statements.add(stmt("return", null, expression(returned.getExpression()), returned));
                case Tree.AttributeDeclaration local -> {
                    var declaration = local.getDeclarationModel();
                    var value = expression(local.getSpecifierOrInitializerExpression().getExpression());
                    require(!declaration.isVariable() && value.type().equals(CURSOR), local, "an immutable acquired cursor");
                    lexical.add(declaration);
                    statements.add(stmt("local", bind(declaration, value.type(), local), value, local));
                }
                case Tree.SpecifierStatement assignment -> {
                    var declaration = ((Tree.BaseMemberExpression) assignment.getBaseMemberExpression()).getDeclaration();
                    var target = bindings.get(declaration);
                    require(target != null && declaration instanceof org.eclipse.ceylon.model.typechecker.model.Value state
                            && state.isVariable() && origins.get(target) == scope && target.type() == Kind.BOOLEAN,
                            assignment, "assignment to the cursor's own Boolean field");
                    statements.add(stmt("assign", target, expression(assignment.getSpecifierExpression().getExpression()), assignment));
                }
                case Tree.WhileStatement loop -> statements.add(loop(loop));
                case Tree.IfStatement branch -> statements.add(branch(branch));
                default -> throw failure(item, "a checked producer statement");
            }
        }
        lexical.forEach(bindings::remove);
        return statements;
    }

    private Statement loop(Tree.WhileStatement loop) {
        var tests = loop.getWhileClause().getConditionList().getConditions();
        require(tests.size() == 1 && tests.getFirst() instanceof Tree.IsCondition, loop, "a checked Finished loop condition");
        var condition = (Tree.IsCondition) tests.getFirst();
        var variable = condition.getVariable();
        var start = bind(variable.getDeclarationModel(), Kind.ERASED, variable);
        var init = finishedInput(condition);
        var body = block(loop.getWhileClause().getBlock());
        bindings.remove(variable.getDeclarationModel());
        return pullLoop(loop, start, init, body);
    }

    private Statement pullLoop(Node site, Parameter binding, Expr pull, List<Statement> body) {
        var target = new Loop(next++);
        var stop = new Statement("break", null, null, null, List.of(), List.of(), at(site), null, target);
        var code = new ArrayList<Statement>();
        code.add(stmt("local", binding, pull, site));
        code.add(ifElse(site, not(notFinished(read(binding, site), site), site), List.of(stop), List.of()));
        code.addAll(body);
        return new Statement("while", null, null, new BooleanLiteral(true, at(site)), code, List.of(), at(site), null, target);
    }

    private Expr finishedInput(Tree.IsCondition test) {
        require(test.getNot() && test.getType().getTypeModel().getDeclaration() == unit.getLanguageModuleDeclaration("Finished")
                && test.getVariable().getSpecifierExpression() != null, test, "the checked negative Finished binding");
        return expression(test.getVariable().getSpecifierExpression().getExpression());
    }

    private Statement branch(Tree.IfStatement branch) {
        var clause = branch.getIfClause();
        var alternative = branch.getElseClause() == null ? List.<Statement>of() : block(branch.getElseClause().getBlock());
        return conditions(clause.getConditionList().getConditions(), 0, clause.getBlock(), alternative, clause);
    }

    private Statement conditions(List<Tree.Condition> tests, int index, Tree.Block block, List<Statement> alternative, Node source) {
        require(index < tests.size(), source, "a nonempty checked condition list");
        var checked = tests.get(index);
        if (checked instanceof Tree.BooleanCondition bool)
            return ifElse(checked, expression(bool.getExpression()),
                    index + 1 == tests.size() ? block(block) : List.of(conditions(tests, index + 1, block, alternative, source)), alternative);
        require(checked instanceof Tree.IsCondition, checked, "a Boolean or Finished condition");
        var test = (Tree.IsCondition) checked;
        var declaration = test.getVariable().getDeclarationModel();
        var value = finishedInput(test);
        var binding = bind(declaration, Kind.ERASED, test);
        var good = index + 1 == tests.size() ? block(block) : List.of(conditions(tests, index + 1, block, alternative, source));
        bindings.remove(declaration);
        return new Statement("scope", null, null, null,
                List.of(stmt("local", binding, value, test), ifElse(test, notFinished(read(binding, test), test), good, alternative)), List.of(), at(test));
    }

    private Expr comprehension(Tree.SequenceEnumeration listing) {
        var checked = CheckedProducerSyntax.from(listing);
        require(nullableIterable(listing.getTypeModel()) && checked != null && checked.guard() != null, listing,
                "the original checked nullable comprehension");
        var comprehension = checked.comprehension();
        var generator = checked.generator();
        var iterable = checked.iterator();
        var filter = checked.guard();
        require(filter.getConditionList().getConditions().size() == 1
                && filter.getConditionList().getConditions().getFirst() instanceof Tree.BooleanCondition, filter, "one checked Boolean predicate");
        var guard = (Tree.BooleanCondition) filter.getConditionList().getConditions().getFirst();
        var yield = checked.yield();
        var outer = scope;
        var entry = method;
        var view = className(false);
        scope = new Scope(outer, view, false, null);
        var viewScope = scope;
        method = new Slot(view, "iterator", "()" + ITERATOR);
        var viewSlot = method;
        var origin = iterable.getSpecifierExpression().getExpression();
        var input = open(origin, expression(origin));
        var cursor = new Parameter(CURSOR, "$sourceCursor");
        origins.put(cursor, scope);
        var cursorName = className(true);
        scope = new Scope(viewScope, cursorName, true, null);
        method = new Slot(cursorName, "next", "()" + OBJECT);
        var declaration = iterable.getVariable().getDeclarationModel();
        require(!declaration.isVariable() && declaration.getType().getDeclaration() == element
                && yield.getExpression().getTypeModel().getDeclaration() == element, iterable, "the checked original Element binding");
        var item = bind(declaration, Kind.ERASED, iterable);
        var test = expression(guard.getExpression());
        var value = expression(yield.getExpression());
        var next = List.of(pullLoop(generator, item, pull(generator, read(cursor, generator)),
                List.of(ifElse(guard, test, List.of(stmt("return", null, value, yield)), List.of()))),
                stmt("return", null, finished(listing), listing));
        bindings.remove(declaration);
        var cursorMethod = new Method(yield, new Function("next", Kind.ERASED, List.of(), next, at(yield)), method);
        var cursorObject = closeObject(comprehension, viewScope, cursorName, true, List.of(), List.of(cursorMethod), CURSOR);
        var iteratorBody = List.of(stmt("local", cursor, input, origin), stmt("return", null, cursorObject, comprehension));
        var viewMethod = new Method(generator, new Function("iterator", CURSOR, List.of(), iteratorBody, at(generator)), viewSlot);
        method = entry;
        return closeObject(listing, outer, view, false, List.of(), List.of(viewMethod), STREAM);
    }

    private Expr linkedVirtual(Kind type, Node syntax, Declaration target, Expr receiver, Slot callee, Expr... arguments) {
        var opcode = callee.owner().equals(LanguageRuntime.BOOLEAN) || callee.member().equals("toString")
                ? java.lang.classfile.Opcode.INVOKEVIRTUAL : java.lang.classfile.Opcode.INVOKEINTERFACE;
        calls.add(new Call(syntax, target, method, callee, opcode));
        return new RuntimeMemberCall(type, receiver, callee.member(), List.of(arguments), at(syntax));
    }

    private Expr linkedStatic(Kind type, Node syntax, Declaration target, Slot callee) {
        calls.add(new Call(syntax, target, method, callee, java.lang.classfile.Opcode.INVOKESTATIC));
        return new RuntimeCall(type, callee.owner(), callee.member(), List.of(), at(syntax));
    }

    private static Statement stmt(String operation, Parameter binding, Expr value, Node site) {
        return new Statement(operation, binding == null ? null : binding.binding(), binding == null ? null : binding.type(),
                value, List.of(), List.of(), at(site));
    }

    private static Statement ifElse(Node source, Expr test, List<Statement> both, List<Statement> other) {
        return new Statement("if", null, null, test, both, other, at(source));
    }

    private static Expr not(Expr value, Node source) {
        return new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, value, at(source));
    }

    private static boolean refines(Declaration declaration, Declaration root) {
        while (declaration != null) {
            if (declaration == root) return true;
            var next = declaration.getRefinedDeclaration();
            if (next == declaration) break;
            declaration = next;
        }
        return false;
    }

    private static Location at(Node node) {
        var token = node.getToken();
        return new Location(SOURCE, token.getLine(), token.getCharPositionInLine() + 1);
    }

    private static void require(boolean condition, Node node, String expected) {
        if (!condition) throw failure(node, expected);
    }

    private static IllegalStateException failure(Node source, String expected) {
        return new IllegalStateException(at(source) + ": expected " + expected + " in verified predicate stream");
    }
}
