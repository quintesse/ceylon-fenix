package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedSpan;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import org.eclipse.ceylon.compiler.typechecker.tree.Tree;
import static org.eclipse.ceylon.fenix.jvm.IntegerSpanLowering.*;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Integer specializations of the pinned Span and Measure collection bodies. */
final class IntegerRangeCollections {
    static final String FIRST = "$rangeFirst";
    static final String LAST = "$rangeLast";
    private static final String FROM_FIRST = "$fromFirst";
    private static final String LONGER = "$rangeLongerThan";
    private static final Parameter INDEX = new Parameter(Kind.INTEGER, "$index");
    private static final Parameter FROM = new Parameter(Kind.INTEGER, "$from");
    private static final Parameter TO = new Parameter(Kind.INTEGER, "$to");
    private static final Parameter LENGTH = new Parameter(Kind.INTEGER, "$length");
    private static final Parameter ELEMENT = new Parameter(new OptionalValue(Kind.ERASED), "$element");
    private static final Parameter VALUE = new Parameter(Kind.INTEGER, "$value");
    private static final Parameter LEN = new Parameter(Kind.INTEGER, "$len");

    record Slots(Reference sequential, Reference nonempty, Reference empty, Reference reverse, String first, String last,
                 String size, String index, String reversed, String span, String spanFrom, String spanTo, String measure,
                 String lastIndex, String rest, String admitsNull, String spanFactory) {}

    private final Slots slots;
    private final Reference owner;
    private final boolean span;
    private final Function<String, Tree.Statement> body;
    private final Function<Node, Location> location;
    private final Parameter first;
    private final Parameter end;

    IntegerRangeCollections(Slots slots, Reference owner, boolean span, Function<String, Tree.Statement> body,
                            Function<Node, Location> location,
                            Parameter first, Parameter end) {
        this.slots = slots;
        this.owner = owner;
        this.span = span;
        this.body = body;
        this.location = location;
        this.first = first;
        this.end = end;
    }

    List<ScalarIr.Function> methods() {
        var methods = new ArrayList<ScalarIr.Function>();
        var at = at("first");
        methods.add(getter(slots.first(), new NumericCastExpr(Kind.ERASED, field(first, at), at)));
        at = at("last");
        methods.add(getter(slots.last(), new NumericCastExpr(Kind.ERASED, call(Kind.INTEGER, LAST, at), at)));
        methods.add(getter(slots.admitsNull(), new BooleanLiteral(false, at)));
        methods.add(span ? spanSize() : getter(slots.size(), field(end, at("size"))));
        at = at("lastIndex");
        methods.add(getter(slots.lastIndex(), new NumericCastExpr(new OptionalValue(Kind.INTEGER),
                minus(size(at), number(1, at), at), at)));
        if (slots.rest() != null) methods.add(rest());
        if (span) {
            methods.add(spanFromFirst());
            methods.add(spanLongerThan());
        }
        methods.add(span ? spanIndex() : measureIndex());
        if (span) methods.add(spanReversed());
        methods.add(span ? spanBounds() : measureBounds());
        methods.add(span ? spanPrefix() : measurePrefix());
        methods.add(span ? spanSuffix() : measureSuffix());
        methods.add(span ? spanLength() : measureLength());
        return methods;
    }

    private ScalarIr.Function spanSize() {
        var at = at("size");
        var offset = site("size", "offset");
        var magnitude = site("size", "magnitude");
        var lastIndex = nativeInteger("getMagnitude", magnitude,
                nativeInteger("offset", offset, field(end, offset), field(first, offset)));
        return method(slots.size(), Kind.INTEGER, at, List.of(), local(VALUE, lastIndex, at),
                branch(compare(BinaryOperator.LESS, read(VALUE, at), number(Long.MAX_VALUE, at), at),
                        List.of(result(plus(read(VALUE, at), number(1, at), at), at)),
                        List.of(failure("ceylon.language.OverflowException", "size of range", site("size", "throw"))), at));
    }

    private ScalarIr.Function spanFromFirst() {
        var at = at("fromFirst");
        var offset = read(INDEX, at);
        var increasingSite = site("fromFirst", "neighbour");
        var decreasingSite = site("fromFirst", "neighbour", 1);
        var indexed = new SelectExpr(Kind.INTEGER, increasing(at), neighbour(offset, increasingSite),
                neighbour(new UnaryExpr(Kind.INTEGER, UnaryOperator.NEGATIVE, offset, decreasingSite), decreasingSite), at);
        return method(FROM_FIRST, Kind.INTEGER, at, List.of(INDEX), result(indexed, at));
    }

    private ScalarIr.Function spanLongerThan() {
        var at = at("longerThan");
        var length = read(LENGTH, at);
        var delta = nativeInteger("offsetSign", at, call(Kind.INTEGER, FROM_FIRST, at, minus(length, number(1, at), at)), field(end, at));
        var beforeLast = new SelectExpr(Kind.BOOLEAN, increasing(at), test(BinaryOperator.LESS, delta, at),
                test(BinaryOperator.GREATER, delta, at), at);
        return method(LONGER, Kind.BOOLEAN, at, List.of(LENGTH),
                when(compare(BinaryOperator.LESS, length, number(1, at), at), new BooleanLiteral(true, at), at),
                when(recursive(at), compare(BinaryOperator.GREATER, size(at), length, at), at),
                result(beforeLast, at));
    }

    private ScalarIr.Function spanIndex() {
        var at = at("getFromFirst");
        var index = read(INDEX, at);
        var fromFirst = call(Kind.INTEGER, FROM_FIRST, at, index);
        var delta = nativeInteger("offsetSign", at, read(VALUE, at), field(end, at));
        var afterLast = new SelectExpr(Kind.BOOLEAN, increasing(at), test(BinaryOperator.GREATER, delta, at),
                test(BinaryOperator.LESS, delta, at), at);
        return method(slots.index(), ELEMENT.type(), at, List.of(INDEX),
                when(test(BinaryOperator.LESS, index, at), nil(at), at),
                branch(recursive(at), List.of(
                        when(compare(BinaryOperator.LESS, index, size(at), at), boxElement(fromFirst, at), at),
                        result(nil(at), at)), List.of(), at),
                local(VALUE, fromFirst, at),
                when(afterLast, nil(at), at),
                result(boxElement(read(VALUE, at), at), at));
    }

    private ScalarIr.Function measureIndex() {
        var at = at("getFromFirst");
        var index = read(INDEX, at);
        return method(slots.index(), ELEMENT.type(), at, List.of(INDEX),
                when(test(BinaryOperator.LESS, index, at), nil(at), at),
                when(compare(BinaryOperator.GREATER_EQUAL, index, field(end, at), at), nil(at), at),
                result(boxElement(neighbour(index, site("getFromFirst", "neighbour")), at), at));
    }

    private ScalarIr.Function spanReversed() {
        var at = at("reversed");
        return method(slots.reversed(), slots.sequential(), at, List.of(),
                when(recursive(at), new ConstructExpr(slots.sequential(), slots.reverse().binding(), List.of(self(at)), at), at),
                result(newSpan(field(end, at), field(first, at), at), at));
    }

    private ScalarIr.Function spanBounds() {
        var at = at("span");
        var from = read(FROM, at);
        var to = read(TO, at);
        return method(slots.span(), slots.sequential(), at, List.of(FROM, TO),
                branch(compare(BinaryOperator.LESS_EQUAL, from, to, at),
                        spanBounds(from, to, false, at), spanBounds(to, from, true, at), at));
    }

    private List<Statement> spanBounds(Expr low, Expr high, boolean reversed, Location at) {
        var outside = or(test(BinaryOperator.LESS, high, at), not(call(Kind.BOOLEAN, LONGER, at, low), at), at);
        var begin = new Parameter(new OptionalValue(Kind.ERASED), "$begin");
        var endIndex = new Parameter(new OptionalValue(Kind.ERASED), "$end");
        var range = newSpan(elementOr(begin, field(first, at), at), elementOr(endIndex, field(end, at), at), at);
        var slice = reversed ? new MemberCall(slots.sequential(), range, slots.reversed(), List.of(), at) : range;
        return List.of(when(outside, empty(at), at), local(begin, index(low, at), at),
                local(endIndex, index(high, at), at), result(slice, at));
    }

    private ScalarIr.Function spanSuffix() {
        var at = at("spanFrom");
        var from = read(FROM, at);
        return method(slots.spanFrom(), slots.sequential(), at, List.of(FROM),
                when(test(BinaryOperator.LESS_EQUAL, from, at), self(at), at),
                when(not(call(Kind.BOOLEAN, LONGER, at, from), at), empty(at), at),
                local(ELEMENT, index(from, at), at),
                assertElement("first", "from", site("spanFrom", "assert")),
                result(newSpan(unboxElement(ELEMENT, at), field(end, at), at), at));
    }

    private ScalarIr.Function spanPrefix() {
        var at = at("spanTo");
        var to = read(TO, at);
        return method(slots.spanTo(), slots.sequential(), at, List.of(TO),
                when(test(BinaryOperator.LESS, to, at), empty(at), at),
                when(not(call(Kind.BOOLEAN, LONGER, at, plus(to, number(1, at), at)), at), self(at), at),
                local(ELEMENT, index(to, at), at),
                assertElement("last", "to", site("spanTo", "assert")),
                result(newSpan(field(first, at), unboxElement(ELEMENT, at), at), at));
    }

    private ScalarIr.Function spanLength() {
        var at = at("measure");
        var from = read(FROM, at);
        var length = read(LENGTH, at);
        return method(slots.measure(), slots.sequential(), at, List.of(FROM, LENGTH),
                when(test(BinaryOperator.LESS_EQUAL, length, at), empty(at), at),
                result(call(slots.sequential(), slots.span(), at, from, minus(plus(from, length, at), number(1, at), at)), at));
    }

    private ScalarIr.Function measureBounds() {
        var at = at("span");
        var from = read(FROM, at);
        var to = read(TO, at);
        return method(slots.span(), slots.sequential(), at, List.of(FROM, TO),
                branch(compare(BinaryOperator.LESS_EQUAL, from, to, at),
                        measureBounds(from, to, false, at), measureBounds(to, from, true, at), at));
    }

    private List<Statement> measureBounds(Expr low, Expr high, boolean reversed, Location at) {
        var size = field(end, at);
        var outside = or(test(BinaryOperator.LESS, high, at), compare(BinaryOperator.GREATER_EQUAL, low, size, at), at);
        var length = new SelectExpr(Kind.INTEGER, compare(BinaryOperator.LESS, high, size, at),
                plus(minus(high, low, at), number(1, at), at), minus(size, low, at), at);
        var construction = site("span", "Measure", reversed ? 1 : 0);
        var slice = newMeasure(neighbour(low, site("span", "neighbour", reversed ? 1 : 0)), read(LEN, at), construction);
        return List.of(when(outside, empty(at), at), local(LEN, length, at),
                result(reversed ? new MemberCall(slots.sequential(), slice, slots.reversed(), List.of(), at) : slice, at));
    }

    private ScalarIr.Function measureSuffix() {
        var at = at("spanFrom");
        var from = read(FROM, at);
        var size = field(end, at);
        return method(slots.spanFrom(), slots.sequential(), at, List.of(FROM),
                when(test(BinaryOperator.LESS_EQUAL, from, at), self(at), at),
                when(compare(BinaryOperator.LESS, from, size, at),
                        newMeasure(neighbour(from, site("spanFrom", "neighbour")), minus(size, from, at),
                                site("spanFrom", "Measure")), at),
                result(empty(at), at));
    }

    private ScalarIr.Function measurePrefix() {
        var at = at("spanTo");
        var to = read(TO, at);
        return method(slots.spanTo(), slots.sequential(), at, List.of(TO),
                when(test(BinaryOperator.LESS, to, at), empty(at), at),
                when(compare(BinaryOperator.LESS, to, minus(field(end, at), number(1, at), at), at),
                        newMeasure(field(first, at), to, site("spanTo", "Measure")), at),
                result(self(at), at));
    }

    private ScalarIr.Function measureLength() {
        var at = at("measure");
        var from = read(FROM, at);
        var length = read(LENGTH, at);
        var size = field(end, at);
        var len = new SelectExpr(Kind.INTEGER, compare(BinaryOperator.LESS, plus(from, length, at), size, at),
                length, minus(size, from, at), at);
        return method(slots.measure(), slots.sequential(), at, List.of(FROM, LENGTH),
                when(test(BinaryOperator.LESS_EQUAL, length, at), empty(at), at),
                local(LEN, len, at), result(newMeasure(neighbour(from, site("measure", "neighbour")), read(LEN, at),
                        site("measure", "Measure")), at));
    }

    private ScalarIr.Function rest() {
        var at = at("rest");
        var firstValue = field(first, at);
        var endValue = field(end, at);
        if (!span) return method(slots.rest(), slots.sequential(), at, List.of(),
                when(compare(BinaryOperator.GREATER, endValue, number(1, at), at),
                        newMeasure(nativeInteger("getSuccessor", at, firstValue), minus(endValue, number(1, at), at), at), at),
                result(empty(at), at));
        var next = new SelectExpr(Kind.INTEGER, increasing(at), nativeInteger("getSuccessor", at, firstValue),
                nativeInteger("getPredecessor", at, firstValue), at);
        return method(slots.rest(), slots.sequential(), at, List.of(),
                when(compare(BinaryOperator.EQUAL, firstValue, endValue, at), empty(at), at),
                result(newSpan(next, endValue, at), at));
    }

    private Expr elementOr(Parameter element, Expr fallback, Location at) {
        return new SelectExpr(Kind.INTEGER, new PresentExpr(read(element, at), at), unboxElement(element, at), fallback, at);
    }

    private Location at(String name) {
        return location.apply(body.apply(name));
    }

    private Location site(String name, String operation) {
        return site(name, operation, 0);
    }

    private Location site(String name, String operation, int occurrence) {
        return location.apply(VerifiedSpan.collectionSite(body.apply(name), operation, occurrence));
    }

    private Expr unboxElement(Parameter element, Location at) {
        return new NumericCastExpr(Kind.INTEGER, read(element, at), at);
    }

    private Statement assertElement(String name, String bound, Location at) {
        return branch(not(new PresentExpr(read(ELEMENT, at), at), at),
                List.of(failure("ceylon.language.AssertionError",
                        "Assertion failed\n\tviolated exists " + name + " = this[" + bound + "]", at)), List.of(), at);
    }

    private Expr boxElement(Expr value, Location at) {
        return new NumericCastExpr(ELEMENT.type(), value, at);
    }

    private Expr size(Location at) {
        return call(Kind.INTEGER, slots.size(), at);
    }

    private Expr index(Expr i, Location at) {
        return call(ELEMENT.type(), slots.index(), at, i);
    }

    private Expr empty(Location at) {
        return new SingletonRead(slots.empty(), at);
    }

    private Expr self(Location at) {
        return new ThisExpr(owner, at);
    }

    private Expr recursive(Location at) {
        return new FieldRead(Kind.BOOLEAN, "$recursive", at);
    }

    private Expr increasing(Location at) {
        return new FieldRead(Kind.BOOLEAN, "$increasing", at);
    }

    private Expr neighbour(Expr offset, Location at) {
        return nativeInteger("neighbour", at, field(first, at), offset);
    }

    private Expr call(Kind type, String slot, Location at, Expr... arguments) {
        return new MemberCall(type, self(at), slot, List.of(arguments), at);
    }

    private Expr newSpan(Expr from, Expr to, Location at) {
        return new DirectCall(RANGE, slots.spanFactory(), List.of(from, to), at);
    }

    private Expr newMeasure(Expr from, Expr length, Location at) {
        return new ConstructExpr(slots.sequential(), owner.binding(), List.of(from, length), at);
    }

    private static ScalarIr.Function method(String binding, Kind type, Location at, List<Parameter> args, Statement... body) {
        return new ScalarIr.Function(binding, type, args, List.of(body), at);
    }

    private static Statement when(Expr condition, Expr value, Location at) {
        return branch(condition, List.of(result(value, at)), List.of(), at);
    }

    private static Statement failure(String type, String message, Location at) {
        var error = new ConstructExpr(Kind.ERASED, type, List.of(new StringLiteral(message, at)), at);
        return new Statement("throw", null, null, error, List.of(), List.of(), at);
    }

    private static Expr nil(Location at) {
        return new NullLiteral(at);
    }

    private static Expr number(long n, Location at) {
        return new IntegerLiteral(n, at);
    }

    private static Expr plus(Expr left, Expr right, Location at) {
        return new BinaryExpr(Kind.INTEGER, BinaryOperator.ADD, left, right, at);
    }

    private static Expr minus(Expr left, Expr right, Location at) {
        return new BinaryExpr(Kind.INTEGER, BinaryOperator.SUBTRACT, left, right, at);
    }

    private static Expr compare(BinaryOperator op, Expr left, Expr right, Location at) {
        return new BinaryExpr(Kind.BOOLEAN, op, left, right, at);
    }

    private static Expr or(Expr left, Expr right, Location at) {
        return compare(BinaryOperator.OR, left, right, at);
    }

    private static Expr not(Expr value, Location at) {
        return new UnaryExpr(Kind.BOOLEAN, UnaryOperator.NOT, value, at);
    }
}
