package org.eclipse.ceylon.fenix.jvm;

import java.util.*;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Ordered, invocation-owned expression sequencing, independent of frontend models. */
final class ExpressionRegions {
    private record Operands(List<Statement> prelude, List<Expr> values) {}
    static final class UnsupportedAbruptExpression extends RuntimeException {
        final Location location;
        UnsupportedAbruptExpression(List<Statement> prelude) {
            this(prelude.getLast().location(), "A Nothing expression cannot cut off this JVM value position");
        }
        UnsupportedAbruptExpression(Location location, String message) {
            super(message);
            this.location = location;
        }
    }
    private final Set<String> integerCells;
    private int next;
    ExpressionRegions() { this(Set.of()); }
    ExpressionRegions(Set<String> integerCells) { this.integerCells = Set.copyOf(integerCells); }
    private String temporary() { return "$e" + next++; }
    private Expr read(Kind kind, String name, Location location) {
        return new LocalRead(kind, name, location);
    }
    private Statement local(String name, Expr value) {
        return new Statement("local", name, value.type(), value, List.of(), List.of(), value.location());
    }
    private Expr wrap(Region region) {
        var value = region.value();
        if (region.abrupt()) throw new UnsupportedAbruptExpression(region.statements());
        return region.statements().isEmpty() ? value : new RegionExpr(region, value.location());
    }
    Application lower(Application app) {
        return new Application(app.functions().stream().map(this::function).toList(), app.entry(),
                app.objects().stream().map(o -> new ObjectType(o.type(), o.formal(), o.abstractClass(), o.superclass(), o.interfaces(), superInvocation(o.superInvocation()),
                        o.state().stream().map(s -> new State(s.field(), s.type(), s.mutable(), s.location(), s.getter() == null ? null : function(s.getter()))).toList(),
                        o.parameters(), initializer(o.initializer()), o.members().stream().map(this::function).toList(),
                        o.streamAbsence(), o.location(), o.singleton())).toList(),
                app.values().stream().map(value -> new TopLevelValue(value.name(), function(value.initializer()),
                        value.stored())).toList(),
                app.signatures(), app.closures().stream().map(c -> new Closure(c.binding(), c.signature(), c.captures(),
                        function(c.body()), c.ownerCapture(), c.location(), c.libraryOwner(),
                        c.shorterBodies().stream().map(this::function).toList(), c.nativeResultDescriptor(),
                        c.nativeArgumentsDescriptor(), c.nativeTailElementDescriptor(), c.resultNullability())).toList(),
                app.boxes().stream().map(b -> new NativeBox(b.primitive(), b.interfaces(), b.members().stream().map(this::function).toList())).toList(),
                app.producers().stream().map(p -> new Producer(p.binding(),p.iterable(),p.iterator(),p.iteratorSlot(),p.nextSlot(),p.finished(),
                    p.captures(),p.ownerCapture(),p.source(),wrap(region(p.initialization())),p.element(),wrap(region(p.recovery())),
                    p.guard()==null?null:wrap(region(p.guard())),capture(p.presence()),
                    wrap(region(p.yielded())),p.location(),p.sourceApplication(),p.resultApplication(),p.elementNullability())).toList(),
                app.listedProducers().stream().map(p -> new ListedProducer(p.binding(),p.iterable(),p.iterator(),
                    p.iteratorSlot(),p.nextSlot(),p.finished(),p.captures(),p.ownerCapture(),
                    p.values().stream().map(value -> wrap(region(value))).toList(),p.location(),p.nativeListing(),p.elementNullability())).toList(),
                app.array(), app.fixedTuple(), app.readsProcessArguments(),
                app.iterationBridges(), app.privateIterationDispatch(), app.privateCursorDispatch());
    }
    private SuperInvocation superInvocation(SuperInvocation invocation) {
        if (invocation == null) return null;
        var operands = sequenced(invocation.arguments().stream().map(this::region).toList());
        if (operands.values() == null) throw new UnsupportedAbruptExpression(operands.prelude());
        return new SuperInvocation(operands.values(), operands.prelude(), invocation.location());
    }
    private List<Statement> initializer(List<Statement> input) {
        var lowered = new ArrayList<Statement>();
        if (lowerStatements(input, lowered, true)) throw new UnsupportedAbruptExpression(lowered);
        return lowered;
    }
    Function function(Function f) {
        var body = new ArrayList<Statement>();
        lowerStatements(f.body(), body, f.result() == NonReturning.INSTANCE);
        return new Function(f.binding(), f.result(), f.parameters(), body, f.location(), f.bodyKind(), f.implementation());
    }
    private List<Statement> statements(List<Statement> input) {
        if (input.isEmpty()) return List.of();
        var lowered = new ArrayList<Statement>();
        lowerStatements(input, lowered, false);
        return List.copyOf(lowered);
    }
    private boolean lowerStatements(List<Statement> input, List<Statement> lowered, boolean unconditional) {
        for (var s : input) {
            var expression = s.expression() == null ? null : region(s.expression());
            if (expression != null && expression.abrupt()) {
                if (unconditional) lowered.addAll(expression.statements());
                else lowered.add(abruptStatement(s, expression));
                // Later statements can only run if this expression produces a value.
                return true;
            }
            lowered.add(new Statement(storageOperation(s), s.binding(), s.type(),
                    expression == null ? null : wrap(expression), statements(s.body()), statements(s.alternative()),
                    s.location(), s.captures().stream().map(this::capture).toList(), s.loop(), span(s.span())));
        }
        return false;
    }
    private Statement abruptStatement(Statement s, Region expression) {
        if (s.operation().equals("throw"))
            return new Statement("scope", null, null, null, expression.statements(), List.of(), s.location());
        // Preserve javac reachability in enclosing blocks, as for explicit
        // source throws. The expression itself terminates unconditionally.
        return new Statement("if", null, null, new BooleanLiteral(true, s.location()),
                expression.statements(), List.of(), s.location());
    }
    private String storageOperation(Statement statement) {
        // Full capture discovery precedes this pass, including for accesses before the first closure.
        return switch (statement.operation()) {
            case "local" -> integerCells.contains(statement.binding()) ? "integerCell" : statement.operation();
            case "assign" -> integerCells.contains(statement.binding()) ? "assignIntegerCell" : statement.operation();
            default -> statement.operation();
        };
    }
    private IntegerSpan span(IntegerSpan span) {
        return span == null ? null : new IntegerSpan(wrap(region(span.first())), wrap(region(span.last())),
                span.ascending(), span.binding());
    }
    private Capture capture(Capture capture) {
        return capture==null ? null : new Capture(capture.binding(),wrap(region(capture.value())),
            capture.view(),capture.other(),capture.test());
    }
    private Region region(Expr e) {
        var type = e.type();
        var location = e.location();
        return switch (e) {
            case CaseTest x -> sequence(List.of(x.operand()), v -> new CaseTest(v.getFirst(),x.tested(),x.negative(),location));
            case FinishedTest x -> sequence(List.of(x.operand()), v -> new FinishedTest(v.getFirst(),x.singleton(),x.negative(),location));
            case PackExpr x -> sequence(x.elements(), v -> new PackExpr(x.type(), v, location));
            case ObjectArray x -> sequence(x.elements(), v -> new ObjectArray(v, location));
            case FloatLiteral x -> new Region(List.of(), x);
            case NativeCall x -> sequence(x.arguments(), v -> new NativeCall(type, x.owner(), x.method(), v, location, x.constantInteger()));
            case IntegerLiteral x -> new Region(List.of(), x);
            case CharacterLiteral x -> new Region(List.of(), x);
            case BooleanLiteral x -> new Region(List.of(), x);
            case StringLiteral x -> new Region(List.of(), x);
            case LineSeparator x -> new Region(List.of(), x);
            case NullLiteral x -> new Region(List.of(), x);
            case LocalRead x -> new Region(List.of(), x.type() == Kind.INTEGER && integerCells.contains(x.binding())
                    ? new IntegerCellRead(x.binding(), location) : x);
            case IntegerCellRead x -> new Region(List.of(), x);
            case ThisExpr x -> new Region(List.of(), x);
            case FieldRead x -> x.receiver() == null ? new Region(List.of(), x)
                    : sequence(List.of(x.receiver()), operands -> new FieldRead(type, x.binding(), operands.getFirst(), location));
            case SingletonRead x -> new Region(List.of(), x);
            case NominalDescriptor x -> new Region(List.of(), x);
            case RuntimeField x -> new Region(List.of(), x);
            case DeferredFloat x -> new Region(List.of(), new DeferredFloat(region(wrap(x.body())), location));
            case RegionExpr x -> {
                var prelude = new ArrayList<Statement>();
                if (lowerStatements(x.region().statements(), prelude, true))
                    yield new Region(prelude, null);
                var value = region(x.region().value());
                prelude.addAll(value.statements());
                yield new Region(prelude, value.value());
            }
            case SelectExpr x -> select(x, region(x.condition()), region(x.whenTrue()), region(x.whenFalse()));
            case UnaryExpr x -> sequence(List.of(x.operand()), v -> new UnaryExpr(type, x.operator(), v.getFirst(), location));
            case BinaryExpr x -> {
                var left = region(x.left());
                var right = region(x.right());
                if ((x.operator() == BinaryOperator.AND || x.operator() == BinaryOperator.OR) && !right.statements().isEmpty()) {
                    var literal = new Region(List.of(), new BooleanLiteral(x.operator() == BinaryOperator.OR, location));
                    yield x.operator() == BinaryOperator.AND ? select(x, left, right, literal) : select(x, left, literal, right);
                }
                yield sequenced(List.of(left, right), v -> new BinaryExpr(type, x.operator(), v.get(0), v.get(1), location));
            }
            case IdentityExpr x -> sequence(List.of(x.left(), x.right()), v -> new IdentityExpr(v.get(0), v.get(1), location));
            case StringTemplate x -> sequence(x.parts(), v -> new StringTemplate(v, location));
            case PresentExpr x -> sequence(List.of(x.operand()), v -> new PresentExpr(v.getFirst(), location));
            case ConstructExpr x -> sequence(x.arguments(), v -> new ConstructExpr(type, x.binding(), v, location));
            case TupleExpr x -> {
                if (x.terminal() == null)
                    yield sequence(x.prefix(), v -> new TupleExpr(v, x.nullable(), null, location));
                var operands = new ArrayList<>(x.prefix());
                operands.add(x.terminal());
                yield sequence(operands,
                        v -> new TupleExpr(v.subList(0, v.size() - 1), x.nullable(), v.getLast(), location));
            }
            case DirectCall x -> {
                var call = sequence(x.arguments(), v -> new DirectCall(type, x.binding(), v, location));
                if (type != NonReturning.INSTANCE || call.abrupt()) yield call;
                var prelude = new ArrayList<>(call.statements());
                prelude.add(new Statement("throw", null, null, call.value(), List.of(), List.of(), location));
                yield new Region(prelude, null);
            }
            case RuntimeCall x -> sequence(x.arguments(), v -> new RuntimeCall(x.type(), x.owner(), x.method(), v, location));
            case PlatformAccess x -> x.receiver() == null
                    ? sequence(x.arguments(), v -> new PlatformAccess(type, x.target(), null, v, location))
                    : sequence(prepend(x.receiver(), x.arguments()),
                            v -> new PlatformAccess(type, x.target(), v.getFirst(), v.subList(1, v.size()), location));
            case MemberCall x -> sequence(prepend(x.receiver(), x.arguments()),
                    v -> new MemberCall(type, v.getFirst(), x.binding(), v.subList(1, v.size()), location, x.storedResult()));
            case RuntimeMemberCall x -> sequence(prepend(x.receiver(), x.arguments()),
                    v -> new RuntimeMemberCall(type, v.getFirst(), x.method(), v.subList(1, v.size()), location));
            case SuperCall x -> sequence(x.arguments(), v -> new SuperCall(type, x.owner(), x.binding(), v, location));
            case IndirectCall x -> sequence(prepend(x.callable(), x.arguments()),
                    v -> new IndirectCall(type, v.getFirst(), v.subList(1, v.size()), location));
            case ExternalStaticCall x -> sequence(x.arguments(), v -> new ExternalStaticCall(type, x.target(), v, location));
            case NumericCastExpr x -> sequence(List.of(x.operand()), v -> new NumericCastExpr(type,v.getFirst(),location));
            case CharacterCast x -> sequence(List.of(x.operand()), v -> new CharacterCast(type, v.getFirst(), location));
            case CastExpr x -> sequence(List.of(x.operand()), v -> new CastExpr(type, v.getFirst(), location));
            case PrintExpr x -> sequence(List.of(x.operand()), v -> new PrintExpr(v.getFirst(), location));
        };
    }
    private List<Expr> prepend(Expr first, List<Expr> rest) {
        var values = new ArrayList<Expr>(); values.add(first); values.addAll(rest); return values;
    }
    private Region sequence(List<Expr> inputs, java.util.function.Function<List<Expr>, Expr> rebuild) {
        return sequenced(inputs.stream().map(this::region).toList(), rebuild);
    }
    private Region sequenced(List<Region> operands, java.util.function.Function<List<Expr>, Expr> rebuild) {
        var sequenced = sequenced(operands);
        if (sequenced.values() == null) return new Region(sequenced.prelude(), null);
        return new Region(sequenced.prelude(), rebuild.apply(sequenced.values()));
    }
    private Operands sequenced(List<Region> operands) {
        var prelude = new ArrayList<Statement>();
        var values = new ArrayList<Expr>();
        for (int i = 0; i < operands.size(); i++) {
            var operand = operands.get(i);
            prelude.addAll(operand.statements());
            if (operand.abrupt()) return new Operands(prelude, null);
            var value = operand.value();
            // A later region may change a local or throw. Complete this operand first,
            // including receivers and simple reads, before running that region.
            if (operands.subList(i + 1, operands.size()).stream().anyMatch(r -> !r.statements().isEmpty())) {
                var name = temporary(); prelude.add(local(name, value)); value = read(value.type(), name, value.location());
            }
            values.add(value);
        }
        return new Operands(prelude, values);
    }
    private Region select(Expr e, Region condition, Region yes, Region no) {
        if (yes.abrupt() && no.abrupt())
            throw new UnsupportedAbruptExpression(e.location(),
                    "Conditional with a Nothing expression requires a normally completing arm");
        if (condition.abrupt()) return condition;
        var prelude = new ArrayList<>(condition.statements());
        var name = temporary();
        prelude.add(new Statement("declare", name, e.type(), null, List.of(), List.of(), e.location()));
        prelude.add(new Statement("if", null, null, condition.value(), assign(name, yes), assign(name, no), e.location()));
        return new Region(prelude, read(e.type(), name, e.location()));
    }
    private List<Statement> assign(String name, Region region) {
        var statements = new ArrayList<>(region.statements());
        if (!region.abrupt())
            statements.add(new Statement("assign", name, null, region.value(), List.of(), List.of(), region.value().location()));
        return statements;
    }
}
