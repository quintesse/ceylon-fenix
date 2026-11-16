package org.eclipse.ceylon.fenix.jvm;

import java.util.*;
import static org.eclipse.ceylon.fenix.jvm.ScalarIr.*;

/** Ordered, invocation-owned expression sequencing, independent of frontend models. */
final class ExpressionRegions {
    private int next;
    private String temporary() { return "$e" + next++; }
    private Expr read(Kind kind, String name, Location location) {
        return new Expr(kind, "read", name, List.of(), location);
    }
    private Statement local(String name, Expr value) {
        return new Statement("local", name, value.type(), value, List.of(), List.of(), value.location());
    }
    private Expr wrap(Region region) {
        var value = region.value();
        return region.statements().isEmpty() ? value : new Expr(value.type(), "region", null,
                List.of(), value.location(), null, region);
    }
    Application lower(Application app) {
        return new Application(app.functions().stream().map(this::function).toList(), app.entry(),
                app.objects().stream().map(o -> new ObjectType(o.type(), o.formal(), o.enumerated(), o.superclass(), o.interfaces(),
                        o.state().stream().map(s -> new State(s.field(), s.type(), s.mutable(), s.location(), s.getter() == null ? null : function(s.getter()))).toList(),
                        o.parameters(), statements(o.initializer()), o.members().stream().map(this::function).toList(), o.location())).toList(),
                app.signatures(), app.closures().stream().map(c -> new Closure(c.binding(), c.signature(), c.captures(),
                        function(c.body()), c.ownerCapture(), c.location())).toList());
    }
    private Function function(Function f) {
        return new Function(f.binding(), f.result(), f.parameters(), statements(f.body()), f.location(), f.bodyKind(), f.implementation());
    }
    private List<Statement> statements(List<Statement> input) {
        return input.stream().map(s -> new Statement(s.operation(), s.binding(), s.type(),
                s.expression() == null ? null : wrap(region(s.expression())), statements(s.body()), statements(s.alternative()),
                s.location(), s.capture() == null ? null : new Capture(s.capture().binding(), wrap(region(s.capture().value()))),
                s.loop(), s.span())).toList();
    }
    private Region region(Expr e) {
        if (e.operation().equals("region")) {
            var value = region(e.region().value());
            var prelude = new ArrayList<>(statements(e.region().statements()));
            prelude.addAll(value.statements());
            return new Region(prelude, value.value());
        }
        if (e.operation().equals("select"))
            return select(e, region(e.operands().get(0)), region(e.operands().get(1)), region(e.operands().get(2)));
        var operands = e.operands().stream().map(this::region).toList();
        if (e.operation().equals("binary") && (e.value().equals("&&") || e.value().equals("||"))) {
            var left = operands.get(0);
            var right = operands.get(1);
            if (!right.statements().isEmpty()) {
                var literal = new Region(List.of(), new Expr(Kind.BOOLEAN, "literal",
                        e.value().equals("&&") ? "false" : "true", List.of(), e.location()));
                return e.value().equals("&&") ? select(e, left, right, literal) : select(e, left, literal, right);
            }
        }
        var prelude = new ArrayList<Statement>();
        var values = new ArrayList<Expr>();
        for (int i = 0; i < operands.size(); i++) {
            var operand = operands.get(i);
            prelude.addAll(operand.statements());
            var value = operand.value();
            // A later region may change a local or throw. Complete this operand first,
            // including receivers and simple reads, before running that region.
            if (operands.subList(i + 1, operands.size()).stream().anyMatch(r -> !r.statements().isEmpty())) {
                var name = temporary(); prelude.add(local(name, value)); value = read(value.type(), name, value.location());
            }
            values.add(value);
        }
        return new Region(prelude, new Expr(e.type(), e.operation(), e.value(), values, e.location(), e.externalTarget()));
    }
    private Region select(Expr e, Region condition, Region yes, Region no) {
        var name = temporary();
        var prelude = new ArrayList<>(condition.statements());
        prelude.add(new Statement("declare", name, e.type(), null, List.of(), List.of(), e.location()));
        prelude.add(new Statement("if", null, null, condition.value(), assign(name, yes), assign(name, no), e.location()));
        return new Region(prelude, read(e.type(), name, e.location()));
    }
    private List<Statement> assign(String name, Region region) {
        var statements = new ArrayList<>(region.statements());
        statements.add(new Statement("assign", name, null, region.value(), List.of(), List.of(), region.value().location()));
        return statements;
    }
}
