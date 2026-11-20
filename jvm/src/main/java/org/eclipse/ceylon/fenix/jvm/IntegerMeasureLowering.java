package org.eclipse.ceylon.fenix.jvm;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.eclipse.ceylon.compiler.typechecker.semantic.VerifiedMeasure;
import org.eclipse.ceylon.compiler.typechecker.tree.Node;
import static org.eclipse.ceylon.fenix.jvm.IntegerSpanLowering.*;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Specializes original Measure construction and traversal without collecting its elements. */
final class IntegerMeasureLowering {
    static final Reference RANGE_OR_EMPTY = new Reference("$integerRangeOrEmpty");
    private static final Reference MEASURE = new Reference("$integerMeasure");
    private static final Reference CURSOR = new Reference("$measureCursor");
    private static final NextResult NEXT = new NextResult(Kind.INTEGER);
    private static final Parameter FIRST = new Parameter(Kind.INTEGER, "$first");
    private static final Parameter SIZE = new Parameter(Kind.INTEGER, "$size");
    private static final Parameter COUNT = new Parameter(Kind.INTEGER, "$count");
    private static final Parameter CURRENT = new Parameter(Kind.INTEGER, "$current");

    private final VerifiedMeasure source;
    private final Function<Node, Location> location;
    private final Reference iterator;
    private final Reference finished;
    private final Reference empty;
    private final String firstSlot, lastSlot, iteratorSlot, nextSlot, factory;

    IntegerMeasureLowering(VerifiedMeasure source, Function<Node, Location> location, Reference iterator,
                           Reference finished, Reference empty, String firstSlot, String lastSlot,
                           String iteratorSlot, String nextSlot, String factory) {
        this.source = source;
        this.location = location;
        this.iterator = iterator;
        this.finished = finished;
        this.empty = empty;
        this.firstSlot = firstSlot;
        this.lastSlot = lastSlot;
        this.iteratorSlot = iteratorSlot;
        this.nextSlot = nextSlot;
        this.factory = factory;
    }

    ScalarIr.Function factory() {
        var at = location.apply(source.factory());
        var guard = location.apply(source.guard());
        var construction = new ConstructExpr(RANGE_OR_EMPTY, MEASURE.binding(), List.of(read(FIRST, at), read(SIZE, at)), at);
        return new ScalarIr.Function(factory, RANGE_OR_EMPTY, List.of(FIRST, SIZE), List.of(
                branch(test(BinaryOperator.LESS_EQUAL, read(SIZE, guard), guard),
                        List.of(result(new SingletonRead(empty, guard), guard)), List.of(), guard),
                result(construction, at)), at);
    }

    List<ObjectType> owners(IntegerRangeCollections.Slots collections) {
        var at = location.apply(source.owner());
        var opening = location.apply(source.open());
        var optional = new ObjectType(RANGE_OR_EMPTY, true, false, null, List.of(), null, List.of(), List.of(), List.of(),
                List.of(abstractSlot(iteratorSlot, iterator, opening)), StreamAbsence.NONE, at);
        return List.of(optional, measure(at, opening, collections), cursor());
    }

    private ObjectType measure(Location at, Location opening, IntegerRangeCollections.Slots collections) {
        var firstSite = location.apply(source.first());
        var sizeSite = location.apply(source.size());
        var guard = location.apply(source.positive());
        var last = location.apply(source.neighbour());
        var offset = new BinaryExpr(Kind.INTEGER, BinaryOperator.SUBTRACT, field(SIZE, last), new IntegerLiteral(1, last), last);
        var neighbour = nativeInteger("neighbour", last, field(FIRST, last), offset);
        var cursor = new ConstructExpr(iterator, CURSOR.binding(), List.of(field(FIRST, opening), field(SIZE, opening)), opening);
        var open = new ScalarIr.Function(iteratorSlot, iterator, List.of(), List.of(result(cursor, opening)),
                opening, BodyKind.IMPLEMENTED, iteratorSlot);
        var error = new ConstructExpr(Kind.ERASED, "ceylon.language.AssertionError",
                List.of(new StringLiteral("must be nonempty\n\tviolated size > 0", guard)), guard);
        var failure = new Statement("throw", null, null, error, List.of(), List.of(), guard);
        var methods = new ArrayList<>(List.of(getter(firstSlot, field(FIRST, firstSite)), getter(lastSlot, neighbour), open));
        if (collections != null)
            methods.addAll(new IntegerRangeCollections(collections, MEASURE, false,
                    source::collectionBody, location, FIRST, SIZE).methods());
        return new ObjectType(MEASURE, false, false, null, List.of(RANGE), null,
                List.of(state(FIRST, firstSite), state(SIZE, sizeSite)), List.of(FIRST, SIZE),
                List.of(store(FIRST.binding(), read(FIRST, firstSite), firstSite),
                        store(SIZE.binding(), read(SIZE, sizeSite), sizeSite),
                        branch(test(BinaryOperator.LESS_EQUAL, field(SIZE, guard), guard), List.of(failure), List.of(), guard)),
                methods, StreamAbsence.NONE, at);
    }

    private ObjectType cursor() {
        var at = location.apply(source.cursor());
        var count = location.apply(source.count());
        var current = location.apply(source.current());
        var exhausted = location.apply(source.exhausted());
        var finishedReturn = location.apply(source.finished());
        var firstPull = location.apply(source.firstPull());
        var firstReturn = location.apply(source.initial());
        var successor = location.apply(source.successor());
        var pulling = location.apply(source.pull());
        var previous = new Parameter(Kind.INTEGER, "$previousCount");
        var done = new BinaryExpr(Kind.BOOLEAN, BinaryOperator.GREATER_EQUAL, field(COUNT, exhausted), field(SIZE, exhausted), exhausted);
        var increment = new BinaryExpr(Kind.INTEGER, BinaryOperator.ADD, read(previous, firstPull), new IntegerLiteral(1, firstPull), firstPull);
        var pull = new ScalarIr.Function(nextSlot, NEXT, List.of(), List.of(
                branch(done, List.of(result(new SingletonRead(finished, finishedReturn), finishedReturn)), List.of(), exhausted),
                local(previous, field(COUNT, firstPull), firstPull),
                store(COUNT.binding(), increment, firstPull),
                branch(test(BinaryOperator.EQUAL, read(previous, firstPull), firstPull),
                        List.of(result(new NumericCastExpr(NEXT, field(CURRENT, firstReturn), firstReturn), firstReturn)),
                        List.of(), firstPull),
                store(CURRENT.binding(), nativeInteger("getSuccessor", successor, field(CURRENT, successor)), successor),
                result(new NumericCastExpr(NEXT, field(CURRENT, successor), successor), successor)),
                pulling, BodyKind.IMPLEMENTED, nextSlot);
        return new ObjectType(CURSOR, false, false, null, List.of(iterator), null,
                List.of(state(SIZE, at), new State(COUNT.binding(), Kind.INTEGER, true, count, null),
                        new State(CURRENT.binding(), Kind.INTEGER, true, current, null)), List.of(FIRST, SIZE),
                List.of(store(SIZE.binding(), read(SIZE, at), at), store(COUNT.binding(), new IntegerLiteral(0, count), count),
                        store(CURRENT.binding(), read(FIRST, current), current)), List.of(pull), StreamAbsence.NONE, at);
    }
}
