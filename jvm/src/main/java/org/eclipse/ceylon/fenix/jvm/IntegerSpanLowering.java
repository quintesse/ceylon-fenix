package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSpan;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Specializes the pinned original span factory, constructor, and iterator to native Integer. */
final class IntegerSpanLowering {
    static final Reference RANGE = new Reference("$integerRange");
    private static final Reference SPAN = new Reference("$integerSpan");
    private static final Reference CURSOR = new Reference("$spanCursor");
    private static final NextResult NEXT = new NextResult(Kind.INTEGER);
    private static final Parameter FIRST = new Parameter(Kind.INTEGER, "$first");
    private static final Parameter LAST = new Parameter(Kind.INTEGER, "$last");
    private static final Parameter OWNER = new Parameter(SPAN, "$owner");

    private final VerifiedSpan source;
    private final Function<Node, Location> location;
    private final Reference iterator;
    private final Reference finished;
    private final String firstSlot, lastSlot, iteratorSlot, nextSlot, factory, step;

    IntegerSpanLowering(VerifiedSpan source, Function<Node, Location> location, Reference iterator, Reference finished,
                        String firstSlot, String lastSlot, String iteratorSlot, String nextSlot, String factory, String step) {
        this.source = source;
        this.location = location;
        this.iterator = iterator;
        this.finished = finished;
        this.firstSlot = firstSlot;
        this.lastSlot = lastSlot;
        this.iteratorSlot = iteratorSlot;
        this.nextSlot = nextSlot;
        this.factory = factory;
        this.step = step;
    }

    ScalarIr.Function factory() {
        var at = location.apply(source.factory());
        var construction = new ConstructExpr(RANGE, SPAN.binding(), List.of(read(FIRST, at), read(LAST, at)), at);
        return new ScalarIr.Function(factory, RANGE, List.of(FIRST, LAST), List.of(result(construction, at)), at);
    }

    List<ObjectType> owners(boolean rangeOrEmpty, IntegerRangeCollections.Slots collections, Reference spanning) {
        var at = location.apply(source.span());
        var interfaces = new ArrayList<Reference>();
        if (rangeOrEmpty) interfaces.add(IntegerMeasureLowering.RANGE_OR_EMPTY);
        if (collections != null) interfaces.add(collections.nonempty());
        if (spanning != null) interfaces.add(spanning);
        var range = new ObjectType(RANGE, true, false, null, interfaces, null, List.of(), List.of(), List.of(),
                List.of(abstractSlot(firstSlot, Kind.INTEGER, at), abstractSlot(lastSlot, Kind.INTEGER, at),
                        abstractSlot(iteratorSlot, iterator, location.apply(source.open()))), StreamAbsence.NONE, at);
        return List.of(range, span(at, collections), cursor());
    }

    private ObjectType span(Location at, IntegerRangeCollections.Slots collections) {
        var direction = location.apply(source.increasing());
        var recursion = location.apply(source.recursive());
        var first = field(FIRST, at);
        var last = field(LAST, at);
        var increasing = test(BinaryOperator.GREATER_EQUAL, nativeInteger("offsetSign", direction, last, first), direction);
        var firstWrap = test(BinaryOperator.GREATER, nativeInteger("offsetSign", recursion, first,
                nativeInteger("getSuccessor", recursion, first)), recursion);
        var lastWrap = test(BinaryOperator.GREATER, nativeInteger("offsetSign", recursion,
                nativeInteger("getPredecessor", recursion, last), last), recursion);
        var recursive = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.AND, firstWrap, lastWrap, recursion);

        var opening = location.apply(source.open());
        var initial = new NumericCastExpr(NEXT, first, opening);
        var opened = new ConstructExpr(iterator, CURSOR.binding(), List.of(new ThisExpr(SPAN, opening), initial), opening);
        var open = new ScalarIr.Function(iteratorSlot, iterator, List.of(), List.of(result(opened, opening)), opening,
                BodyKind.IMPLEMENTED, iteratorSlot);

        var stepping = location.apply(source.step());
        var value = new Parameter(Kind.INTEGER, "$value");
        var input = read(value, stepping);
        var stepped = new SelectExpr(Kind.INTEGER, new FieldRead(Kind.BOOLEAN, "$increasing", stepping),
                nativeInteger("getSuccessor", stepping, input), nativeInteger("getPredecessor", stepping, input), stepping);
        var advance = new ScalarIr.Function(step, Kind.INTEGER, List.of(value), List.of(result(stepped, stepping)), stepping);

        var methods = new ArrayList<>(List.of(getter(firstSlot, first), getter(lastSlot, last), open, advance));
        if (collections != null)
            methods.addAll(new IntegerRangeCollections(collections, SPAN, true,
                    source::spanBody, location, FIRST, LAST).methods());
        return new ObjectType(SPAN, false, false, null, List.of(RANGE), null,
                List.of(state(FIRST, at), state(LAST, at), new State("$increasing", Kind.BOOLEAN, false, direction, null),
                        new State("$recursive", Kind.BOOLEAN, false, recursion, null)), List.of(FIRST, LAST),
                List.of(store(FIRST.binding(), read(FIRST, at), at), store(LAST.binding(), read(LAST, at), at),
                        store("$increasing", increasing, direction), store("$recursive", recursive, recursion)),
                methods, StreamAbsence.NONE, at);
    }

    private ObjectType cursor() {
        var at = location.apply(source.cursor());
        var firstTime = location.apply(source.firstTime());
        var element = location.apply(source.element());
        var pulling = location.apply(source.pull());
        var initial = new Parameter(NEXT, "$element");
        var saved = new Parameter(NEXT, "$saved");
        var value = new Parameter(Kind.INTEGER, "$value");
        var current = read(saved, pulling);
        var unboxed = new NumericCastExpr(Kind.INTEGER, current, pulling);
        var owner = field(OWNER, pulling);
        var terminal = new SingletonRead(finished, pulling);
        var exhausted = new FinishedTest(current, finished, false, pulling);
        var firstPull = new FieldRead(Kind.BOOLEAN, "$firstTime", pulling);
        var stepValue = new MemberCall(Kind.INTEGER, owner, step, List.of(unboxed), pulling);
        var offset = location.apply(source.offsetCheck());
        var last = new MemberCall(Kind.INTEGER, owner, lastSlot, List.of(), offset);
        var done = test(BinaryOperator.EQUAL, nativeInteger("offset", offset, read(value, offset), last), offset);
        var payload = new Parameter(NEXT, "$payload");
        var boxed = new NumericCastExpr(NEXT, read(value, pulling), pulling);

        // The source clears firstTime before calling offset. It updates the element only after offset succeeds.
        var pull = new ScalarIr.Function(nextSlot, NEXT, List.of(), List.of(
                local(saved, field(initial, pulling), pulling),
                branch(exhausted, List.of(result(current, pulling)), List.of(), pulling),
                local(value, unboxed, pulling),
                branch(firstPull, List.of(store("$firstTime", new BooleanLiteral(false, pulling), pulling)),
                        List.of(new Statement("assign", value.binding(), null, stepValue, List.of(), List.of(), pulling)), pulling),
                local(payload, boxed, pulling),
                branch(done, List.of(store(initial.binding(), terminal, pulling)),
                        List.of(store(initial.binding(), read(payload, pulling), pulling)), offset),
                result(read(payload, pulling), pulling)), pulling, BodyKind.IMPLEMENTED, nextSlot);
        return new ObjectType(CURSOR, false, false, null, List.of(iterator), null,
                List.of(state(OWNER, at), new State("$firstTime", Kind.BOOLEAN, true, firstTime, null),
                        new State(initial.binding(), NEXT, true, element, null)), List.of(OWNER, initial),
                List.of(store(OWNER.binding(), read(OWNER, at), at), store("$firstTime", new BooleanLiteral(true, firstTime), firstTime),
                        store(initial.binding(), read(initial, element), element)), List.of(pull), StreamAbsence.NONE, at);
    }

    static ScalarIr.Function abstractSlot(String slot, Kind type, Location at) {
        return new ScalarIr.Function(slot, type, List.of(), List.of(), at, BodyKind.ABSTRACT, slot);
    }

    static ScalarIr.Function getter(String slot, Expr expression) {
        var at = expression.location();
        return new ScalarIr.Function(slot, expression.type(), List.of(), List.of(result(expression, at)), at);
    }

    static State state(Parameter field, Location at) {
        return new State(field.binding(), field.type(), false, at, null);
    }

    static Statement branch(Expr test, List<Statement> yes, List<Statement> no, Location at) {
        return new Statement("if", null, null, test, yes, no, at);
    }

    static Statement local(Parameter binding, Expr expression, Location at) {
        return new Statement("local", binding.binding(), binding.type(), expression, List.of(), List.of(), at);
    }

    static Statement store(String binding, Expr expression, Location at) {
        return new Statement("store", binding, null, expression, List.of(), List.of(), at);
    }

    static Statement result(Expr expression, Location at) {
        return new Statement("return", null, null, expression, List.of(), List.of(), at);
    }

    static FieldRead field(Parameter binding, Location at) {
        return new FieldRead(binding.type(), binding.binding(), at);
    }

    static LocalRead read(Parameter binding, Location at) {
        return new LocalRead(binding.type(), binding.binding(), at);
    }

    static Expr nativeInteger(String method, Location at, Expr... args) {
        return new NativeCall(Kind.INTEGER, Kind.INTEGER, method, List.of(args), at);
    }

    static Expr test(BinaryOperator operator, Expr operand, Location at) {
        return new BinaryExpr(Kind.BOOLEAN, operator, operand, new IntegerLiteral(0, at), at);
    }
}
