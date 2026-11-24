# M164 exhaustive type-case switches

A JVM application can switch on a plain selector expression whose checked
type is a non-null union of two disjoint alternatives. Each alternative
is either `Integer` or an already admitted concrete nongeneric source
class. The switch has one type case for each exact alternative. The
selector evaluates once.

~~~ceylon
class Label(shared String text) {}

Integer|Label read(Boolean number) {
    print("select");
    if (number) { return 7; }
    return Label("label");
}

void classify(Boolean number) {
    switch (read(number))
    case (Integer) { print("integer"); }
    case (Label) { print("reference"); }
}

String describe(Integer|Label item) =>
    switch (item)
    case (is Integer) item.string
    case (is Label) item.text;
~~~

An effectful selector expression can use the shorthand case syntax
`case (Integer)` and `case (Label)`. For a named value, a synthetic
binding supplied by the checker is available with its exact case type,
including with explicit `is` syntax. The lowered binding reads the
saved selector only inside the selected arm. The Integer arm unboxes
the existing numeric carrier. A source-class arm casts the saved
reference and retains its identity. Independent arms do not share
their narrowed bindings.

Only the selected arm executes. An expression switch retains the
existing non-null `Integer`, `Boolean` and `String` result carriers
and its place in surrounding evaluation order. A selected arm's
failure propagates before subsequent operands. Existing exhaustive
singleton switches use singleton identity as before.

Explicit selector bindings, `else` arms, nullable or wider selectors,
unions outside the admitted case domain, combined cases, nonexact
case types, literals, patterns and reified type tests remain outside
this boundary. The checker still diagnoses nonexhaustive and
overlapping cases. Unsupported forms receive located diagnostics
before publication.

[Approved batch](jvm-r3-control-and-resources-proposal.md) ·
[Implementation and validation](../docs/history/milestone-164-exhaustive-type-case-switches.md)
