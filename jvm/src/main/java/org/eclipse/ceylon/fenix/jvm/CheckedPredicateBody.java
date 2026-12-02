package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.lang.model.SourceVersion;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import org.eclipse.ceylon.model.typechecker.model.Declaration;
import org.eclipse.ceylon.model.typechecker.model.Type;
import org.eclipse.ceylon.model.typechecker.model.TypeDeclaration;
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
    private static final Reference CHECKED_VIEW = new Reference(LanguageRuntime.ITERABLE);
    private static final Reference VIEW_CURSOR = new Reference(LanguageRuntime.ITERATOR, List.of(new Reference("java.lang.Object")));
    private static final Reference BOXED_BOOLEAN = new Reference(LanguageRuntime.BOOLEAN);
    private static final Parameter RECEIVER = new Parameter(INPUT, "$receiver");
    private static final Parameter REIFIED = new Parameter(DESCRIPTOR, "$elementType");
    static final Parameter ABSENT = new Parameter(DESCRIPTOR, "$absence");
    private static final Parameter TEST = new Parameter(PREDICATE, "$predicate");
    private static final Parameter INITIAL = new Parameter(Kind.ERASED, "$initial");
    private static final Parameter ACCUMULATE = new Parameter(new Reference(LanguageRuntime.CALLABLE), "$accumulating");

    record Call(Node syntax, Declaration target, Slot caller, Slot callee, java.lang.classfile.Opcode opcode) {}
    record Method(Node syntax, Function body, Slot slot) {}
    record Field(Parameter binding, Expr initial) {}
    record ObjectBody(Node syntax, String name, boolean cursor, List<Parameter> captures, List<Field> fields, List<Method> methods,
                      boolean generalView) {
        Slot constructor() {
            var arguments = new StringBuilder(TYPE);
            if (generalView && !cursor) arguments.append(TYPE);
            for (var capture : captures) arguments.append(jvmCapture(capture.type()));
            return new Slot(name, "<init>", "(" + arguments + ")V");
        }
    }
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

    private final Tree.Declaration root;
    private final org.eclipse.ceylon.model.typechecker.model.Unit unit;
    private final Declaration callback;
    private final TypeDeclaration element;
    private final Map<Declaration, Parameter> bindings = new IdentityHashMap<>();
    private final Map<Parameter, Scope> origins = new IdentityHashMap<>();
    private final List<ObjectBody> objects = new ArrayList<>();
    private final List<Call> calls = new ArrayList<>();
    private Scope scope;
    private Slot method;
    private int names;
    private int next;
    private final IterableViewProduct.Operation view;
    private final CheckedAccumulatorSignature scan;
    private final boolean partition;

    private boolean projection;
    private Parameter receiver = RECEIVER;
    private final Parameter resultDescriptor = new Parameter(DESCRIPTOR, "resultType");

    record Projection(String element, String absent, String result, List<Parameter> callbacks,
                      Expr open, Expr pull, Expr finished, Expr yielded) {}

    private CheckedPredicateBody(Tree.MethodDeclaration root, Slot method, Parameter receiver, Declaration captured) {
        this.root = root;
        this.method = method;
        this.receiver = receiver;
        unit = root.getUnit();
        view = null;
        scan = null;
        partition = false;
        projection = true;
        callback = null;
        var model = root.getDeclarationModel();
        var owner = (TypeDeclaration) model.getContainer();
        var applied = owner.getType().getSupertype(unit.getIterableDeclaration());
        require(applied != null && !applied.isUnknown() && model.isShared() && !model.isFormal()
                && !model.isNative() && !model.isDeclaredVoid() && model.getTypeParameters().size() == 1
                && model.getParameterLists().size() == 1 && root.getSpecifierExpression() != null,
                root, "one checked reified Iterable specifier");
        element = applied.getTypeArgumentList().getFirst().getDeclaration();
        var result = model.getTypeParameters().getFirst().getType();
        int ordinal = 0;
        for (var formal : model.getFirstParameterList().getParameters()) {
            require(!formal.isDefaulted() && !formal.isSequenced()
                    && formal.getModel() instanceof org.eclipse.ceylon.model.typechecker.model.Function
                    && unaryProjectionFormal((org.eclipse.ceylon.model.typechecker.model.Function) formal.getModel(),
                            applied.getTypeArgumentList().getFirst(), result), root, "one required unary callback shape");
            var name = formal.getModel().getType().getDeclaration().getName();
            bindings.put(formal.getModel(), new Parameter(new Reference(LanguageRuntime.CALLABLE,
                    List.of(new Reference(name))), projectionBinding(formal.getName(), ordinal++)));
        }
        if (captured != null)
            bindings.put(captured, new Parameter(Kind.ERASED, captured.getName()));
    }

    static String projectionBinding(String name, int ordinal) {
        return SourceVersion.isIdentifier(name) && !SourceVersion.isKeyword(name)
                && !Set.of("receiver", "resultType", "source", "element", "exhausted").contains(name)
                ? name : "$callback" + ordinal;
    }

    private static boolean unaryProjectionFormal(org.eclipse.ceylon.model.typechecker.model.Function callback, Type element, Type result) {
        if (callback.isDeclaredVoid() || !callback.getTypeParameters().isEmpty() || callback.getParameterLists().size() != 1
                || callback.getFirstParameterList().getParameters().size() != 1) return false;
        var input = callback.getFirstParameterList().getParameters().getFirst();
        return !input.isDefaulted() && !input.isSequenced() && input.getType().isExactly(element)
                && (callback.getType().isExactly(element) || callback.getType().isExactly(result));
    }

    static Projection lowerProjection(Tree.MethodDeclaration syntax) {
        var model = syntax.getDeclarationModel();
        var owner = (TypeDeclaration) model.getContainer();
        var lowerer = new CheckedPredicateBody(syntax, new Slot(LanguageRuntime.ITERABLE, model.getName(), ""),
                new Parameter(INPUT, "source"), null);
        var iterable = owner.getType().getSupertype(lowerer.unit.getIterableDeclaration());
        var element = iterable.getTypeArgumentList().getFirst();
        var absent = iterable.getTypeArgumentList().getLast();
        var result = model.getTypeParameters().getFirst().getType();
        require(syntax.getSpecifierExpression().getExpression().getTerm() instanceof Tree.SequenceEnumeration listing
                && listing.getTypeModel().isExactly(model.getType())
                && model.getType().isExactly(lowerer.unit.getIterableDeclaration().appliedType(null, List.of(result, absent))),
                syntax, "a checked Iterable result comprehension");
        var listing = (Tree.SequenceEnumeration) syntax.getSpecifierExpression().getExpression().getTerm();
        var generator = CheckedProducerSyntax.from(listing);
        require(generator != null && generator.guard() == null, listing, "one unguarded checked generator");
        var source = generator.iterator().getSpecifierExpression().getExpression();
        require(source.getTerm() instanceof Tree.This && source.getTypeModel().isExactly(owner.getType()),
                source, "the checked Iterable receiver");
        var open = lowerer.open(source, lowerer.expression(source));
        var cursor = new LocalRead(CURSOR, "source", at(generator.iterator()));
        var pull = lowerer.pull(generator.generator(), cursor);
        var item = generatorElement(generator, element, result);
        lowerer.bindings.put(item, new Parameter(Kind.ERASED, "element"));
        var yielded = lowerer.expression(generator.yield().getExpression());
        var callbacks = model.getFirstParameterList().getParameters().stream()
                .map(formal -> lowerer.bindings.get(formal.getModel())).toList();
        return new Projection(element.getDeclaration().getName(), absent.getDeclaration().getName(),
                result.getDeclaration().getName(), callbacks, open, pull, lowerer.finished(listing), yielded);
    }

    static Expr lowerProjectionSpecifier(Tree.MethodDeclaration syntax, Declaration captured) {
        var model = syntax.getDeclarationModel();
        var owner = (TypeDeclaration) model.getContainer();
        var lowerer = new CheckedPredicateBody(syntax, new Slot("ceylon.language." + owner.getName(), model.getName(), ""),
                new Parameter(new Reference("ceylon.language." + owner.getName()), "this"), captured);
        require(model.isActual() && model.getRefinedDeclaration() == lowerer.unit.getIterableDeclaration()
                .getDirectMember(model.getName(), null, false), syntax, "the checked Iterable refinement");
        var term = syntax.getSpecifierExpression().getExpression();
        require(term.getTypeModel().isExactly(model.getType()), term, "the checked refinement result");
        return lowerer.expression(term);
    }

    private CheckedPredicateBody(Tree.MethodDeclaration root, Slot method) {
        this.root = root;
        this.method = method;
        unit = root.getUnit();
        element = unit.getIterableDeclaration().getTypeParameters().getFirst();
        view = null;
        scan = null;
        partition = false;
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

    private CheckedPredicateBody(Tree.Declaration root, Slot method, IterableViewProduct.Operation view,
            List<Parameter> parameters) {
        this(root, method, view, parameters, false);
    }

    private CheckedPredicateBody(Tree.Declaration root, Slot method, IterableViewProduct.Operation view,
            List<Parameter> parameters, boolean partition) {
        this.root = root;
        this.method = method;
        this.view = view;
        this.partition = partition;
        scan = null;
        callback = null;
        unit = root.getUnit();
        element = unit.getIterableDeclaration().getTypeParameters().getFirst();
        require(root.getDeclarationModel().getContainer() == unit.getIterableDeclaration()
                && root.getDeclarationModel().isDefault() && !root.getDeclarationModel().isNative(),
                root, "one original checked Iterable view");
        if (root instanceof Tree.AnyMethod definition) {
            var formals = definition.getDeclarationModel().getFirstParameterList().getParameters();
            require(formals.size() == parameters.size(), root, "the checked view parameters");
            for (int index = 0; index < formals.size(); index++) bindings.put(formals.get(index).getModel(), parameters.get(index));
        } else require(parameters.isEmpty(), root, "an unparameterized checked property");
    }

    private CheckedPredicateBody(Tree.MethodDeclaration root, Slot method, CheckedAccumulatorSignature scan) {
        this.root = root;
        this.method = method;
        this.scan = scan;
        partition = false;
        view = null;
        unit = root.getUnit();
        element = unit.getIterableDeclaration().getTypeParameters().getFirst();
        callback = scan.callback();
        bindings.put(scan.initial().getModel(), INITIAL);
        bindings.put(callback, ACCUMULATE);
    }

    static Result lowerScan(Tree.MethodDeclaration syntax, Slot entry) {
        var lowerer = new CheckedPredicateBody(syntax, entry, CheckedAccumulatorSignature.from(syntax));
        var body = lowerer.expression(syntax.getSpecifierExpression().getExpression());
        require(body.type().equals(CHECKED_VIEW), syntax, "the checked nonempty accumulator view");
        var function = new Function(entry.member(), CHECKED_VIEW, List.of(RECEIVER, ABSENT, REIFIED, INITIAL, ACCUMULATE),
                List.of(stmt("return", null, body, syntax)), at(syntax));
        return new Result(new ExpressionRegions().function(function), List.copyOf(lowerer.objects), List.copyOf(lowerer.calls));
    }

    private boolean generalView() { return view != null || scan != null || partition; }

    static Result lowerPartition(Tree.MethodDefinition syntax, Slot entry) {
        var length = new Parameter(Kind.INTEGER, "$length");
        var lowerer = new CheckedPredicateBody(syntax, entry, null, List.of(length), true);
        var function = new Function(entry.member(), CHECKED_VIEW, List.of(RECEIVER, REIFIED, ABSENT, length),
                lowerer.block(syntax.getBlock()), at(syntax));
        return new Result(new ExpressionRegions().function(function), List.copyOf(lowerer.objects), List.copyOf(lowerer.calls));
    }

    static Result lower(Tree.MethodDeclaration syntax, Slot entry) {
        var lowerer = new CheckedPredicateBody(syntax, entry);
        var body = lowerer.expression(syntax.getSpecifierExpression().getExpression());
        require(body.type().equals(STREAM) || body.type().equals(SEQUENCE), syntax, "the checked stream or sequence result");
        var function = new Function(entry.member(), body.type(), List.of(RECEIVER, REIFIED, TEST),
                List.of(stmt("return", null, body, syntax)), at(syntax));
        return new Result(new ExpressionRegions().function(function), List.copyOf(lowerer.objects), List.copyOf(lowerer.calls));
    }

    static Result lowerView(Tree.Declaration syntax, Slot entry, IterableViewProduct.Operation operation) {
        var arguments = operation.parameters();
        var lowerer = new CheckedPredicateBody(syntax, entry, operation, arguments);
        var body = switch (syntax) {
            case Tree.MethodDefinition method -> lowerer.block(method.getBlock());
            case Tree.AttributeGetterDefinition getter -> lowerer.block(getter.getBlock());
            case Tree.AttributeDeclaration shortcut -> List.of(stmt("return", null,
                    lowerer.expression(shortcut.getSpecifierOrInitializerExpression().getExpression()), syntax));
            default -> throw failure(syntax, "the original checked view body");
        };
        var all = new ArrayList<>(List.of(RECEIVER, REIFIED, ABSENT));
        if (operation == IterableViewProduct.Operation.INTERPOSE)
            all.add(IterableViewProduct.OTHER_TYPE);
        all.addAll(arguments);
        var method = new Function(entry.member(), operation.resultKind(), all, body, at(syntax));
        return new Result(new ExpressionRegions().function(method), List.copyOf(lowerer.objects), List.copyOf(lowerer.calls));
    }

    private Expr expression(Tree.Term term) {
        return switch (term) {
            case Tree.Expression wrapper -> expression(wrapper.getTerm());
            case Tree.This ignored -> read(receiver, term);
            case Tree.Outer ignored -> outer(term);
            case Tree.BaseMemberExpression read -> read(read);
            case Tree.QualifiedMemberExpression read -> property(read);
            case Tree.InvocationExpression invocation -> invocation(invocation);
            case Tree.IndexExpression index -> arrayPrefix(index);
            case Tree.NotOp negated -> not(expression(negated.getTerm()), term);
            case Tree.AndOp conjunction -> new BinaryExpr(Kind.BOOLEAN, BinaryOperator.AND, expression(conjunction.getLeftTerm()),
                    expression(conjunction.getRightTerm()), at(conjunction));
            case Tree.IsOp test -> {
                require(view != null && test.getType().getTypeModel().getDeclaration() == unit.getLanguageModuleDeclaration("Finished"),
                        test, "the original Finished test");
                yield new IdentityExpr(expression(test.getTerm()), finished(test), at(test));
            }
            case Tree.SumOp sum -> {
                if (sum.getTypeModel().isExactly(unit.getStringType()))
                    yield new BinaryExpr(Kind.STRING, BinaryOperator.ADD, expression(sum.getLeftTerm()), expression(sum.getRightTerm()), at(sum));
                yield integerBinary(sum, BinaryOperator.ADD, Kind.INTEGER);
            }
            case Tree.DifferenceOp difference -> integerBinary(difference, BinaryOperator.SUBTRACT, Kind.INTEGER);
            case Tree.QuotientOp quotient -> integerBinary(quotient, BinaryOperator.DIVIDE, Kind.INTEGER);
            case Tree.SmallerOp smaller -> integerBinary(smaller, BinaryOperator.LESS, Kind.BOOLEAN);
            case Tree.LargerOp larger -> integerBinary(larger, BinaryOperator.GREATER, Kind.BOOLEAN);
            case Tree.LargeAsOp large -> integerBinary(large, BinaryOperator.GREATER_EQUAL, Kind.BOOLEAN);
            case Tree.EqualOp equality -> integerBinary(equality, BinaryOperator.EQUAL, Kind.BOOLEAN);
            case Tree.NaturalLiteral number -> new IntegerLiteral(Long.parseLong(number.getText()), at(number));
            case Tree.IncrementOp update -> increment(update, false);
            case Tree.PostfixIncrementOp update -> increment(update, true);
            case Tree.StringLiteral text -> new StringLiteral(text.getText(), at(text));
            case Tree.StringTemplate template -> stringTemplate(template);
            case Tree.IfExpression branch -> conditional(branch);
            case Tree.SwitchExpression choice -> finishedSwitch(choice);
            case Tree.EntryOp entry -> entry(entry);
            case Tree.Tuple tuple -> pair(tuple);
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
        if (declaration == unit.getNullValueDeclaration() || view == IterableViewProduct.Operation.FIRST
                && declaration != null && declaration.getName().equals("null")) return new NullLiteral(at(read));
        if (declaration == unit.getLanguageModuleDeclaration("emptyIterator"))
            return linkedStatic(CURSOR, read, declaration,
                    new Slot("ceylon.language.emptyIterator_", "get_", "()" + ITERATOR));
        if (view != null && refines(declaration, unit.getIterableDeclaration().getDirectMember("first", null, false)))
            return iterableProperty(read, read(RECEIVER, read), "first");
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
        var outer = expression(property.getPrimary());
        if (generalView() && !refines(property.getDeclaration(), original))
            return iterableProperty(property, outer, property.getDeclaration().getName());
        require(property.getPrimary() instanceof Tree.Outer && outer.type() instanceof Reference, property, "the concrete enclosing view");
        require(refines(property.getDeclaration(), original), property, "the checked Object.string refinement");
        if (view != null && ((Reference) outer.type()).binding().equals(LanguageRuntime.ITERABLE))
            return linkedStatic(Kind.STRING, property, original, new Slot(LanguageRuntime.ITERABLE, "$sourceViewString$",
                    "(" + TYPE + ITERABLE + ")Ljava/lang/String;"), read(REIFIED, property), outer);
        return linkedVirtual(Kind.STRING, property, property.getDeclaration(), outer,
                new Slot(((Reference) outer.type()).binding(), "toString", "()Ljava/lang/String;"));
    }

    private Expr iterableProperty(Tree.StaticMemberOrTypeExpression property, Expr receiver, String name) {
        var declaration = unit.getIterableDeclaration().getDirectMember(name, null, false);
        require(declaration != null && refines(property.getDeclaration(), declaration), property, "one checked Iterable attribute");
        var kind = switch (name) {
            case "size" -> Kind.INTEGER;
            case "empty" -> Kind.BOOLEAN;
            case "first", "last" -> Kind.ERASED;
            default -> throw failure(property, "an indexed view's inherited attribute");
        };
        String member = "get" + java.lang.Character.toUpperCase(name.charAt(0)) + name.substring(1);
        String type = kind == Kind.INTEGER ? "J" : kind == Kind.BOOLEAN ? "Z" : OBJECT;
        if (view == IterableViewProduct.Operation.INTERPOSE && kind == Kind.ERASED) {
            var endpoint = name.equals("first") ? IterableViewProduct.Operation.FIRST : IterableViewProduct.Operation.LAST;
            return linkedStatic(kind, property, declaration, endpoint.checked(), receiver, read(REIFIED, property), read(ABSENT, property));
        }
        return linkedVirtual(kind, property, declaration, receiver, new Slot(LanguageRuntime.ITERABLE, member, "()" + type));
    }

    private Expr invocation(Tree.InvocationExpression call) {
        require(call.getPrimary() instanceof Tree.StaticMemberOrTypeExpression, call, "one resolved checked call");
        var primary = (Tree.StaticMemberOrTypeExpression) call.getPrimary();
        var target = primary.getDeclaration();
        if (partition && !(target instanceof org.eclipse.ceylon.model.typechecker.model.Function function &&
                function.getContainer() != unit.getArrayDeclaration())) return partitionConstructor(call, target);
        if (projection && target instanceof org.eclipse.ceylon.model.typechecker.model.Class constructor)
            return projectionConstructor(call, primary, constructor);
        var arguments = CheckedArguments.written(call, (org.eclipse.ceylon.model.typechecker.model.Function) target);
        require(arguments != null, call, "exact checked positional arguments");
        var inputs = arguments.values().stream().map(this::expression).toList();
        if (projection && bindings.containsKey(target)) {
            var function = (org.eclipse.ceylon.model.typechecker.model.Function) target;
            require(inputs.size() == 1 && call.getTypeModel().isExactly(function.getType())
                    && arguments.values().iterator().next().getTypeModel().isSubtypeOf(function.getFirstParameterList()
                            .getParameters().getFirst().getType()), call, "the checked unary callback application");
            return linkedVirtual(Kind.ERASED, call, target, read(bindings.get(target), call),
                    new Slot(LanguageRuntime.CALLABLE, "$call$", "(" + OBJECT + ")" + OBJECT), inputs.getFirst());
        }
        if (target == callback) {
            if (scan != null) {
                var formals = scan.callback().getFirstParameterList().getParameters();
                require(inputs.size() == 2 && call.getTypeModel().isExactly(scan.result()) && formals.stream()
                        .allMatch(parameter -> arguments.get(parameter).getTypeModel().isExactly(parameter.getType())),
                        call, "the checked binary Result and Element accumulator");
                return linkedVirtual(Kind.ERASED, call, target, read(ACCUMULATE, call),
                        new Slot(LanguageRuntime.CALLABLE, "$call$", "(" + OBJECT + OBJECT + ")" + OBJECT),
                        inputs.getFirst(), inputs.getLast());
            }
            require(inputs.size() == 1 && call.getTypeModel().isExactly(unit.getBooleanType()), call, "one checked predicate argument");
            var invoked = linkedVirtual(Kind.ERASED, call, target, read(TEST, call),
                    new Slot(LanguageRuntime.CALLABLE, "$call$", "(" + OBJECT + ")" + OBJECT), inputs.getFirst());
            return linkedVirtual(Kind.BOOLEAN, call, unit.getBooleanDeclaration(), new CastExpr(BOXED_BOOLEAN, invoked, at(call)),
                    new Slot(LanguageRuntime.BOOLEAN, "booleanValue", "()Z"));
        }
        var receiver = primary instanceof Tree.QualifiedMemberExpression member
                ? expression(member.getPrimary()) : read(RECEIVER, call);
        var iterable = unit.getIterableDeclaration();
        if ((view != null || partition) && target == unit.getIntegerDeclaration().getDirectMember("divides", null, false)) {
            require(inputs.size() == 1 && receiver.type() == Kind.INTEGER && inputs.getFirst().type() == Kind.INTEGER,
                    call, "the exact checked Integer divides call");
            return linkedStatic(Kind.BOOLEAN, call, target, new Slot(LanguageRuntime.INTEGER, "divides", "(JJ)Z"),
                    receiver, inputs.getFirst());
        }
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

    private Expr projectionConstructor(Tree.InvocationExpression call, Tree.StaticMemberOrTypeExpression primary,
            org.eclipse.ceylon.model.typechecker.model.Class constructor) {
        var model = ((Tree.MethodDeclaration) root).getDeclarationModel();
        var result = model.getTypeParameters().getFirst().getType();
        var applied = primary.getTarget().getTypeArgumentList();
        var arguments = CheckedArguments.written(call, constructor.getParameterList().getParameters());
        require(constructor == model.getType().getDeclaration() && applied.size() == 1
                && applied.getFirst().isExactly(result) && arguments != null && arguments.size() == 1
                && call.getTypeModel().isExactly(model.getType()), call, "the checked covariant result constructor");
        var owner = "ceylon.language." + constructor.getName();
        return new ConstructExpr(new Reference(owner), owner + "<>",
                List.of(read(resultDescriptor, call), expression(arguments.values().iterator().next())), at(call));
    }

    private static final String ARRAY = "ceylon.language.Array";
    private static final String ARRAY_TYPE = "Lceylon/language/Array;";
    private static final String ARRAY_SEQUENCE = "ceylon.language.ArraySequence";
    private static final Reference ELEMENT_ARRAY = new Reference(ARRAY, List.of(ELEMENT));
    private static final Reference ELEMENT_ARRAY_SEQUENCE = new Reference(ARRAY_SEQUENCE, List.of(ELEMENT));

    private Expr partitionConstructor(Tree.InvocationExpression call, Declaration target) {
        var array = unit.getArrayDeclaration();
        var allocated = array.getDirectMember("ofSize", null, false);
        var sequence = unit.getLanguageModuleDeclaration("ArraySequence");
        boolean sized = target == allocated || target != null && target.getContainer() == array
                && target.getName().equals("ofSize");
        require((sized || target == sequence) && call.getPositionalArgumentList() != null,
                call, "the checked Array.ofSize or ArraySequence constructor");
        var inputs = new ArrayList<Expr>();
        inputs.add(read(REIFIED, call));
        if (sized) inputs.add(new NullLiteral(at(call)));
        var arguments = call.getPositionalArgumentList().getPositionalArguments();
        require(arguments.size() == (sized ? 2 : 1), call, "the checked constructor operands");
        for (var argument : arguments) {
            require(argument instanceof Tree.ListedArgument, argument, "an unspread checked constructor operand");
            var value = expression(((Tree.ListedArgument) argument).getExpression());
            inputs.add(sized && inputs.size() == 3 ? new CastExpr(ELEMENT, value, at(argument)) : value);
        }
        var owner = sized ? ARRAY : ARRAY_SEQUENCE;
        var slot = new Slot(owner, "<init>", "(" + TYPE + (sized ? "Lceylon/language/Array$ofSize_;J" + OBJECT : ARRAY_TYPE) + ")V");
        calls.add(new Call(call, target, method, slot, java.lang.classfile.Opcode.INVOKESPECIAL));
        return new ConstructExpr(sized ? ELEMENT_ARRAY : ELEMENT_ARRAY_SEQUENCE, owner + "<>", inputs, at(call));
    }

    private Expr arrayPrefix(Tree.IndexExpression syntax) {
        require(partition && syntax.getElementOrRange() instanceof Tree.ElementRange range
                && range.getLowerBound() == null && range.getLength() == null && range.getUpperBound() != null
                && syntax.getPrimary().getTypeModel().getDeclaration() == unit.getArrayDeclaration(),
                syntax, "the checked native Array prefix span");
        var upper = ((Tree.ElementRange) syntax.getElementOrRange()).getUpperBound();
        var bound = linkedStatic(new Reference(LanguageRuntime.INTEGER), upper, unit.getIntegerDeclaration(),
                new Slot(LanguageRuntime.INTEGER, "instance", "(J)Lceylon/language/Integer;"), expression(upper));
        return linkedVirtual(ELEMENT_ARRAY, syntax, unit.getArrayDeclaration().getDirectMember("spanTo", null, false),
                expression(syntax.getPrimary()), new Slot(ARRAY, "spanTo", "(Lceylon/language/Integer;)" + ARRAY_TYPE), bound);
    }

    private Statement arrayAssign(Tree.ExpressionStatement syntax) {
        require(partition && syntax.getExpression().getTerm() instanceof Tree.AssignOp assign
                && assign.getLeftTerm() instanceof Tree.IndexExpression index
                && index.getPrimary().getTypeModel().getDeclaration() == unit.getArrayDeclaration()
                && index.getElementOrRange() instanceof Tree.Element, syntax, "the checked native Array element assignment");
        var assign = (Tree.AssignOp) syntax.getExpression().getTerm();
        var index = (Tree.IndexExpression) assign.getLeftTerm();
        var item = ((Tree.Element) index.getElementOrRange()).getExpression();
        var set = unit.getArrayDeclaration().getDirectMember("set", null, false);
        var call = linkedVirtual(Kind.ERASED, assign, set, expression(index.getPrimary()),
                new Slot(ARRAY, "set", "(J" + OBJECT + ")" + OBJECT), expression(item),
                new CastExpr(ELEMENT, expression(assign.getRightTerm()), at(assign)));
        return stmt("eval", null, call, syntax);
    }

    private Expr open(Node site, Expr receiver) {
        return open(site, receiver, CURSOR);
    }

    private Expr open(Node site, Expr receiver, Kind result) {
        return linkedVirtual(result, site, unit.getIterableDeclaration().getDirectMember("iterator", null, false), receiver,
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
        require(partition ? !clause.getVariables().isEmpty() : clause.getVariables().size() == 1,
                let, "checked immutable lexical values");
        var locals = new ArrayList<Statement>();
        var declarations = new ArrayList<Declaration>();
        for (var candidate : clause.getVariables()) {
            require(candidate instanceof Tree.Variable, candidate, "an immutable lexical value");
            var variable = (Tree.Variable) candidate;
            var declaration = variable.getDeclarationModel();
            var value = expression(variable.getSpecifierExpression().getExpression());
            require(!declaration.isVariable() && (value.type().equals(CURSOR) || (view != null || partition) && value.type() == Kind.INTEGER),
                    variable, "a checked cursor or Integer initializer");
            declarations.add(declaration);
            locals.add(stmt("local", bind(declaration, value.type(), variable), value, variable));
        }
        var result = expression(clause.getExpression());
        declarations.forEach(bindings::remove);
        return new RegionExpr(new Region(locals, result), at(let));
    }

    private Expr integerBinary(Tree.BinaryOperatorExpression binary, BinaryOperator operator, Kind result) {
        var left = expression(binary.getLeftTerm());
        var right = expression(binary.getRightTerm());
        require(generalView() && left.type() == Kind.INTEGER && right.type() == Kind.INTEGER, binary, "the checked Integer operation");
        return new BinaryExpr(result, operator, left, right, at(binary));
    }

    private Expr increment(Tree.UnaryOperatorExpression syntax, boolean postfix) {
        require((view != null || partition) && syntax.getTerm() instanceof Tree.BaseMemberExpression, syntax, "the checked local increment");
        var declaration = ((Tree.BaseMemberExpression) syntax.getTerm()).getDeclaration();
        var state = bindings.get(declaration);
        require(state != null && state.type() == Kind.INTEGER && origins.get(state) == scope
                && declaration instanceof org.eclipse.ceylon.model.typechecker.model.Value local && local.isVariable(),
                syntax, "the lexically owned Integer state");
        var old = new Parameter(Kind.INTEGER, "$old" + next++);
        var saved = new LocalRead(old.type(), old.binding(), at(syntax));
        var value = new BinaryExpr(Kind.INTEGER, BinaryOperator.ADD, saved, new IntegerLiteral(1, at(syntax)), at(syntax));
        return new RegionExpr(new Region(List.of(stmt("local", old, read(state, syntax), syntax), stmt("assign", state, value, syntax)),
                postfix ? saved : read(state, syntax)), at(syntax));
    }

    private Expr stringTemplate(Tree.StringTemplate template) {
        require(view != null && template.getStringLiterals().size() == template.getExpressions().size() + 1,
                template, "the checked view string template");
        Expr result = new StringLiteral(template.getStringLiterals().getFirst().getText(), at(template));
        for (int index = 0; index < template.getExpressions().size(); index++) {
            var part = expression(template.getExpressions().get(index));
            result = new BinaryExpr(Kind.STRING, BinaryOperator.ADD, result, part, at(template));
            result = new BinaryExpr(Kind.STRING, BinaryOperator.ADD, result,
                    new StringLiteral(template.getStringLiterals().get(index + 1).getText(), at(template)), at(template));
        }
        return result;
    }

    private Expr conditional(Tree.IfExpression syntax) {
        var list = syntax.getIfClause().getConditionList().getConditions();
        require((view != null || partition) && list.size() == 1 && list.getFirst() instanceof Tree.BooleanCondition,
                syntax, "one checked Boolean view condition");
        var test = expression(((Tree.BooleanCondition) list.getFirst()).getExpression());
        var yes = expression(syntax.getIfClause().getExpression());
        var no = expression(syntax.getElseClause().getExpression());
        require(yes.type().equals(no.type()), syntax, "one physical carrier for both checked branches");
        return new SelectExpr(yes.type(), test, yes, no, at(syntax));
    }

    private Expr finishedSwitch(Tree.SwitchExpression syntax) {
        var switched = syntax.getSwitchClause().getSwitched();
        var cases = syntax.getSwitchCaseList();
        require(view == IterableViewProduct.Operation.INDEXED && switched.getVariable() != null
                && cases.getCaseClauses().size() == 1 && cases.getElseClause() != null, syntax, "a checked indexed cursor switch");
        var variable = switched.getVariable();
        var branch = cases.getCaseClauses().getFirst();
        require(branch.getCaseItem() instanceof Tree.MatchCase match && match.getExpressionList().getExpressions().size() == 1,
                branch, "the canonical Finished match");
        var marker = ((Tree.MatchCase) branch.getCaseItem()).getExpressionList().getExpressions().getFirst();
        require(marker.getTerm() instanceof Tree.BaseMemberExpression read
                && read.getDeclaration() == unit.getLanguageModuleDeclaration("finished"), marker, "the actual Finished declaration");
        var pull = expression(variable.getSpecifierExpression().getExpression());
        var saved = bind(variable.getDeclarationModel(), Kind.ERASED, variable);
        var yes = expression(branch.getExpression());
        var narrowed = cases.getElseClause().getVariable();
        if (narrowed != null) bindings.put(narrowed.getDeclarationModel(), saved);
        var no = expression(cases.getElseClause().getExpression());
        if (narrowed != null) bindings.remove(narrowed.getDeclarationModel());
        bindings.remove(variable.getDeclarationModel());
        var choice = new SelectExpr(Kind.ERASED, new IdentityExpr(read(saved, syntax), expression(marker), at(syntax)), yes, no, at(syntax));
        return new RegionExpr(new Region(List.of(stmt("local", saved, pull, variable)), choice), at(syntax));
    }

    private Expr entry(Tree.EntryOp syntax) {
        require(view == IterableViewProduct.Operation.INDEXED && syntax.getTypeModel().getDeclaration() == unit.getEntryDeclaration(),
                syntax, "the original checked indexed Entry");
        var left = expression(syntax.getLeftTerm());
        var key = linkedStatic(new Reference(LanguageRuntime.INTEGER), syntax, unit.getIntegerDeclaration(),
                new Slot(LanguageRuntime.INTEGER, "instance", "(J)Lceylon/language/Integer;"), left);
        var constructor = new Slot("ceylon.language.Entry", "<init>", "(" + TYPE + TYPE + OBJECT + OBJECT + ")V");
        calls.add(new Call(syntax, unit.getEntryDeclaration(), method, constructor, java.lang.classfile.Opcode.INVOKESPECIAL));
        return new ConstructExpr(Kind.ERASED, "ceylon.language.Entry<>", List.of(new NominalDescriptor(LanguageRuntime.INTEGER, at(syntax)),
                read(REIFIED, syntax), key, expression(syntax.getRightTerm())), at(syntax));
    }

    private Expr pair(Tree.Tuple syntax) {
        var args = syntax.getSequencedArgument().getPositionalArguments();
        require(view == IterableViewProduct.Operation.PAIRED && args.size() == 2
                && args.stream().allMatch(Tree.ListedArgument.class::isInstance), syntax, "the two checked pair positions");
        return linkedStatic(new Reference(LanguageRuntime.TUPLE), syntax, unit.getTupleDeclaration(),
                new Slot(LanguageRuntime.TUPLE, "pair", "(" + TYPE + TYPE + OBJECT + OBJECT + ")Lceylon/language/Tuple;"),
                read(REIFIED, syntax), read(REIFIED, syntax), expression(((Tree.ListedArgument) args.getFirst()).getExpression()),
                expression(((Tree.ListedArgument) args.getLast()).getExpression()));
    }

    private Expr object(Tree.ObjectExpression object) {
        var type = object.getAnonymousClass().getType();
        var cursor = type.getSupertype(unit.getIteratorDeclaration());
        boolean iterator = cursor != null;
        require(generalView() ? validView(type, iterator) :
                iterator ? cursor.getTypeArgumentList().getFirst().getDeclaration() == element : nullableIterable(type),
                object, "an original Iterator<Element> or Iterable<Element,Null> object");
        var previous = scope;
        var name = className(iterator);
        scope = new Scope(previous, name, iterator, object.getAnonymousClass());
        var fields = new ArrayList<Field>();
        var members = new ArrayList<Method>();
        for (var item : object.getClassBody().getStatements()) {
            if (item instanceof Tree.AttributeDeclaration state) {
                var declaration = state.getDeclarationModel();
                var caller = method;
                if (generalView()) method = new Slot(name, "<init>", "");
                var initial = expression(state.getSpecifierOrInitializerExpression().getExpression());
                method = caller;
                require(iterator && declaration.isVariable() && (declaration.getType().isExactly(unit.getBooleanType())
                        || view != null && (initial.type() == Kind.INTEGER || initial.type() == Kind.ERASED)
                        || scan != null && initial.type() == Kind.ERASED && declaration.getType().isExactly(scan.result())),
                        state, "the original mutable checked cursor field");
                fields.add(new Field(bind(declaration, initial.type(), state), initial));
            } else if (generalView() && item instanceof Tree.AttributeGetterDefinition getter) {
                members.add(viewGetter(getter, getter.getDeclarationModel(), () -> block(getter.getBlock())));
            } else if (item instanceof Tree.AnyMethod implementation) {
                members.add(method(implementation));
            } else if (item instanceof Tree.SpecifierStatement refinement) {
                members.add(shortcut(refinement));
            } else throw failure(item, "a cursor field, method or string refinement");
        }
        fields.forEach(field -> bindings.values().removeIf(binding -> binding == field.binding()));
        var result = generalView() ? iterator ? VIEW_CURSOR : CHECKED_VIEW : iterator ? CURSOR : STREAM;
        return closeObject(object, previous, name, iterator, fields, members, result);
    }

    private boolean validView(Type type, boolean iterator) {
        var candidate = type.getSupertype(iterator ? unit.getIteratorDeclaration() : unit.getIterableDeclaration());
        if (candidate == null || candidate.getTypeArgumentList().isEmpty()) return false;
        var shape = candidate.getTypeArgumentList().getFirst();
        if (partition) {
            var chunk = shape.getSupertype(unit.getSequenceDeclaration());
            return chunk != null && chunk.getTypeArgumentList().getFirst().getDeclaration() == element
                    && (iterator || candidate.getTypeArgumentList().getLast().getDeclaration()
                            == unit.getIterableDeclaration().getTypeParameters().getLast());
        }
        if (scan != null) return shape.isExactly(scan.result())
                && (iterator || candidate.getTypeArgumentList().getLast().isNothing());
        return switch (view) {
            case BY -> shape.getDeclaration() == element;
            case INDEXED -> shape.getDeclaration() == unit.getEntryDeclaration();
            case PAIRED -> shape.getDeclaration() == unit.getTupleDeclaration();
            case INTERPOSE -> shape.isUnion();
            default -> false;
        };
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
        var result = new Method(syntax, new Function(member, scope.cursor ? Kind.ERASED : generalView() ? VIEW_CURSOR : CURSOR,
                List.of(), body, at(syntax)), method);
        method = previous;
        return result;
    }

    private Method shortcut(Tree.SpecifierStatement refinement) {
        var original = unit.getObjectDeclaration().getDirectMember("string", null, false);
        boolean opens = refines(refinement.getDeclaration(), unit.getIterableDeclaration().getDirectMember("iterator", null, false));
        boolean pulls = view != null && scope.cursor
                && refines(refinement.getDeclaration(), unit.getIteratorDeclaration().getDirectMember("next", null, false));
        if (generalView() && !opens && !pulls && !refines(refinement.getDeclaration(), original))
            return viewGetter(refinement, refinement.getDeclaration(), () -> List.of(stmt("return", null,
                    expression(refinement.getSpecifierExpression().getExpression()), refinement)));
        require(opens && !scope.cursor || pulls || (scope.cursor || view != null) && refines(refinement.getDeclaration(), original), refinement,
                "the actual iterator or string shortcut");
        var previous = method;
        method = opens ? new Slot(scope.owner, "iterator", "()" + ITERATOR) : pulls ? new Slot(scope.owner, "next", "()" + OBJECT)
                : new Slot(scope.owner, "toString", "()Ljava/lang/String;");
        var value = expression(refinement.getSpecifierExpression().getExpression());
        var body = new Function(method.member(), opens ? generalView() ? VIEW_CURSOR : CURSOR : pulls ? Kind.ERASED : Kind.STRING, List.of(),
                List.of(stmt("return", null, value, refinement)), at(refinement));
        var result = new Method(refinement, body, method);
        method = previous;
        return result;
    }

    private Method viewGetter(Node syntax, Declaration declaration, java.util.function.Supplier<List<Statement>> body) {
        var name = declaration.getName();
        require(!scope.cursor && refines(declaration, unit.getIterableDeclaration().getDirectMember(name, null, false)),
                syntax, "an actual checked view getter");
        var kind = switch (name) {
            case "size" -> Kind.INTEGER;
            case "empty" -> Kind.BOOLEAN;
            case "first", "last" -> Kind.ERASED;
            default -> throw failure(syntax, "one checked view getter");
        };
        var last = method;
        var member = "get" + java.lang.Character.toUpperCase(name.charAt(0)) + name.substring(1);
        method = new Slot(scope.owner, member, "()" + (kind == Kind.INTEGER ? "J" : kind == Kind.BOOLEAN ? "Z" : OBJECT));
        var result = new Method(syntax, new Function(member, kind, List.of(), body.get(), at(syntax)), method);
        method = last;
        return result;
    }

    private Expr closeObject(Node syntax, Scope previous, String name, boolean cursor, List<Field> fields, List<Method> methods, Kind result) {
        var finishedScope = scope;
        scope = previous;
        var arguments = new ArrayList<Expr>();
        if (scan != null) {
            arguments.add(read(REIFIED, syntax));
            if (!cursor) arguments.add(new RuntimeField(DESCRIPTOR, LanguageRuntime.TYPE_DESCRIPTOR, "NothingType", at(syntax)));
        } else if (partition) {
            arguments.add(new NominalDescriptor(LanguageRuntime.SEQUENCE, List.of(read(REIFIED, syntax)), at(syntax)));
            if (!cursor) arguments.add(read(ABSENT, syntax));
        } else if (view == null) arguments.add(new LocalRead(REIFIED.type(), REIFIED.binding(), at(syntax)));
        else {
            var argument = read(REIFIED, syntax);
            arguments.add(switch (view) {
                case INDEXED -> new NominalDescriptor("ceylon.language.Entry",
                        List.of(new NominalDescriptor(LanguageRuntime.INTEGER, at(syntax)), argument), at(syntax));
                case PAIRED -> new NominalDescriptor(LanguageRuntime.TUPLE, List.of(argument, argument,
                        new NominalDescriptor(LanguageRuntime.TUPLE, List.of(argument, argument,
                                new NominalDescriptor("ceylon.language.Empty", at(syntax))), at(syntax))), at(syntax));
                case INTERPOSE -> new RuntimeCall(DESCRIPTOR, LanguageRuntime.TYPE_DESCRIPTOR, "tupleUnion",
                        List.of(argument, read(IterableViewProduct.OTHER_TYPE, syntax)), at(syntax));
                default -> argument;
            });
            if (!cursor) arguments.add(view == IterableViewProduct.Operation.PAIRED
                    ? new NominalDescriptor("ceylon.language.Null", at(syntax)) : read(ABSENT, syntax));
        }
        arguments.addAll(finishedScope.captures.values());
        var body = new ObjectBody(syntax, name, cursor, List.copyOf(finishedScope.captures.keySet()), fields, methods, generalView());
        objects.add(body);
        if (generalView()) calls.replaceAll(call -> call.caller().owner().equals(name) && call.caller().member().equals("<init>")
                ? new Call(call.syntax(), call.target(), body.constructor(), call.callee(), call.opcode()) : call);
        return new ConstructExpr(result, name + "<>", arguments, at(syntax));
    }

    private static String jvmCapture(Kind kind) {
        if (kind instanceof Reference reference)
            return reference.binding().equals("Element") ? OBJECT : "L" + reference.binding().replace('.', '/') + ";";
        if (kind == Kind.ERASED) return OBJECT;
        if (kind == Kind.INTEGER) return "J";
        if (kind == Kind.BOOLEAN) return "Z";
        if (kind == Kind.STRING) return "Ljava/lang/String;";
        throw new IllegalStateException("Unsupported checked view capture " + kind);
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
                    require(view != null || partition || !declaration.isVariable() && value.type().equals(CURSOR), local, "a checked producer local");
                    lexical.add(declaration);
                    var kind = view == IterableViewProduct.Operation.LAST && declaration.isVariable() ? Kind.ERASED : value.type();
                    statements.add(stmt("local", bind(declaration, kind, local), value, local));
                }
                case Tree.SpecifierStatement assignment -> {
                    var declaration = ((Tree.BaseMemberExpression) assignment.getBaseMemberExpression()).getDeclaration();
                    var target = bindings.get(declaration);
                    require(target != null && declaration instanceof org.eclipse.ceylon.model.typechecker.model.Value state
                            && state.isVariable() && origins.get(target) == scope && (generalView() || target.type() == Kind.BOOLEAN),
                            assignment, "assignment to checked local state");
                    statements.add(stmt("assign", target, expression(assignment.getSpecifierExpression().getExpression()), assignment));
                }
                case Tree.WhileStatement loop -> statements.add(loop(loop));
                case Tree.ExpressionStatement assignment -> statements.add(arrayAssign(assignment));
                case Tree.IfStatement branch -> statements.add(branch(branch));
                case Tree.Assertion assertion -> statements.add(assertion(assertion));
                case Tree.ForStatement forStatement -> statements.addAll(forLoop(forStatement));
                default -> throw failure(item, "a checked producer statement");
            }
        }
        lexical.forEach(bindings::remove);
        return statements;
    }

    private Statement loop(Tree.WhileStatement loop) {
        var tests = loop.getWhileClause().getConditionList().getConditions();
        if (view != null || partition) {
            var stop = new Loop(next++);
            var body = new ArrayList<Statement>();
            for (var test : tests) {
                require(test instanceof Tree.BooleanCondition, test, "the checked Boolean stride condition");
                var guard = expression(((Tree.BooleanCondition) test).getExpression());
                body.add(ifElse(test, not(guard, test), List.of(new Statement("break", null, null, null, List.of(), List.of(),
                        at(test), null, stop)), List.of()));
            }
            body.addAll(block(loop.getWhileClause().getBlock()));
            return new Statement("while", null, null, new BooleanLiteral(true, at(loop)), body, List.of(), at(loop), null, stop);
        }
        require(tests.size() == 1 && tests.getFirst() instanceof Tree.IsCondition, loop, "a checked Finished loop condition");
        var condition = (Tree.IsCondition) tests.getFirst();
        var variable = condition.getVariable();
        var start = bind(variable.getDeclarationModel(), Kind.ERASED, variable);
        var init = finishedInput(condition);
        var body = block(loop.getWhileClause().getBlock());
        bindings.remove(variable.getDeclarationModel());
        return pullLoop(loop, start, init, body);
    }

    private List<Statement> forLoop(Tree.ForStatement syntax) {
        require(view == IterableViewProduct.Operation.LAST && syntax.getForClause().getForIterator() instanceof Tree.ValueIterator
                && syntax.getElseClause() == null, syntax, "the original last traversal");
        var iterator = (Tree.ValueIterator) syntax.getForClause().getForIterator();
        var source = iterator.getSpecifierExpression().getExpression();
        var cursor = new Parameter(CURSOR, "$lastCursor");
        origins.put(cursor, scope);
        var declaration = iterator.getVariable().getDeclarationModel();
        var binding = bind(declaration, Kind.ERASED, iterator);
        var loop = pullLoop(syntax, binding, pull(syntax, read(cursor, syntax)), block(syntax.getForClause().getBlock()));
        bindings.remove(declaration);
        return List.of(stmt("local", cursor, open(source, expression(source), cursor.type()), source), loop);
    }

    private Statement assertion(Tree.Assertion syntax) {
        var tests = syntax.getConditionList().getConditions();
        require((view != null || partition) && tests.size() == 1 && syntax.getAnnotationList().getAnonymousAnnotation() != null,
                syntax, "the original documented checked assertion");
        var test = tests.getFirst();
        Expr holds;
        if (test instanceof Tree.BooleanCondition booleanCondition) holds = expression(booleanCondition.getExpression());
        else {
            require(view == IterableViewProduct.Operation.FIRST && test instanceof Tree.IsCondition absence
                    && absence.getType().getTypeModel().getDeclaration() == unit.getIterableDeclaration().getTypeParameters().getLast(),
                    test, "the checked first-element Absent assertion");
            var descriptor = linkedVirtual(DESCRIPTOR, syntax, unit.getIterableDeclaration(), read(RECEIVER, syntax),
                    new Slot(LanguageRuntime.ITERABLE, "$viewAbsentType$", "()" + TYPE));
            holds = new RuntimeMemberCall(Kind.BOOLEAN, descriptor, "containsNull", List.of(), at(test));
        }
        var description = syntax.getAnnotationList().getAnonymousAnnotation().getStringLiteral();
        var error = new ConstructExpr(new Reference("ceylon.language.AssertionError"), "ceylon.language.AssertionError",
                List.of(new StringLiteral(description.getText(), at(description))), at(description));
        return ifElse(syntax, not(holds, syntax), List.of(stmt("throw", null, error, syntax)), List.of());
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
        var declaration = generatorElement(checked, element.getType(), element.getType());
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

    private static Declaration generatorElement(CheckedProducerSyntax checked, Type input, Type output) {
        var declaration = checked.iterator().getVariable().getDeclarationModel();
        require(!declaration.isVariable() && declaration.getType().isExactly(input)
                && checked.yield().getExpression().getTypeModel().isExactly(output), checked.iterator(),
                "the checked generator and yielded element types");
        return declaration;
    }

    private Expr linkedVirtual(Kind type, Node syntax, Declaration target, Expr receiver, Slot callee, Expr... arguments) {
        var opcode = callee.owner().equals(LanguageRuntime.BOOLEAN) || callee.owner().equals(ARRAY) || callee.member().equals("toString")
                ? java.lang.classfile.Opcode.INVOKEVIRTUAL : java.lang.classfile.Opcode.INVOKEINTERFACE;
        calls.add(new Call(syntax, target, method, callee, opcode));
        return new RuntimeMemberCall(type, receiver, callee.member(), List.of(arguments), at(syntax));
    }

    private Expr linkedStatic(Kind type, Node syntax, Declaration target, Slot callee, Expr... arguments) {
        calls.add(new Call(syntax, target, method, callee, java.lang.classfile.Opcode.INVOKESTATIC));
        return new RuntimeCall(type, callee.owner(), callee.member(), List.of(arguments), at(syntax));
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
