# M27 proposal — execute original comparing

**Approved by the user on 2026-11-17; implemented, validated, independently approved in round 1 and closed with explicit user authorization to close and commit.** Baseline is closed M26 at `32053934145bdbe880ed6c932e36d41861d68263`. Execute the complete unchanged `comparing.ceylon` so callers can retain an ordered list of comparator functions and use later comparators to break ties. The scope includes the ordinary source-language features exercised by that body and a private representation for its listed arguments. [Investigation and candidate comparison](../docs/history/milestone-27-comparing.md) · [Implementation handoff](027-comparing-implementation-handoff.md).

## Acceptance caller

~~~ceylon
import ceylon.language { chain=comparing }
class Rank(shared Integer n) satisfies Comparable<Rank> {
    shared actual Comparison compare(Rank other) {
        if (n < other.n) { return smaller; }
        if (n > other.n) { return larger; }
        return equal;
    }
}
class Row(shared Rank primary, shared Rank secondary) {}
Rank first(Row r) { print("first ``r.primary.n``"); return r.primary; }
Rank second(Row r) { print("second ``r.secondary.n``"); return r.secondary; }
Comparison(Row,Row) install(String label, Comparison(Row,Row) fn) {
    print("make " + label);
    return fn;
}
Row row(String label, Integer a, Integer b) { print(label); return Row(Rank(a),Rank(b)); }
shared void run() {
    value firstThenSecond = chain<Row>(install("one", byIncreasing(first)),
                                      install("two", byDecreasing(second)));
    value emptyOrder = chain<Row>();
    print("ready");
    print(firstThenSecond(row("L",1,4),row("R",2,8)).string);
    print(firstThenSecond(row("L",2,3),row("R",2,8)).string);
    print(firstThenSecond(row("L",2,8),row("R",2,8)).string);
    print(emptyOrder(row("L",1,4),row("R",2,8)).string);
}
~~~

Require the following exact stdout, including the final newline, exit 0 and empty stderr from class-directory and executable-JAR runs. The M26 control produced this output with a fixed pair and a separate empty function. Executing the original body is the proposed M27 criterion.

~~~text
make one
make two
ready
L
R
first 1
first 2
smaller
L
R
first 2
first 2
second 8
second 3
larger
L
R
first 2
first 2
second 8
second 8
equal
L
R
equal
~~~

The factory evaluates each listed comparator expression exactly once, left to right, and captures the values. At each invocation of the returned stage, both row arguments are evaluated once, left to right, even when there are zero comparators. The body calls comparators in list order on those same rows and returns the first non-equal result unchanged, or the original equal singleton at exhaustion. Reusing a stage restarts traversal at its first comparator. Distinct returned stages retain their own lists.

In the same behavior family, supply **three or more** distinguishable comparators. With results `equal, equal, smaller, larger`, record calls 1, 2, 3 and the returned `smaller` by identity. Require no fourth call. Interleave with an empty or differently populated stage and invoke the first again. With a throwing second callback after an equal first, require markers for the first two only, the original mapped call site and the propagated exception. When argument construction throws, later argument construction and all callback invocations are skipped.

## Language and representation

- Admit a top-level optionally shared generic factory with one unconstrained, nondefaulted type parameter V (invariant or declared `in`), two parameter lists and result original Comparison. The first list consists of one inline value parameter of type `Comparison(V,V)*`. The second holds two ordinary required inline values of exactly V. Arbitrary names and ordinary block bodies work. Prove these declarations even when unused. A renamed factory with the original spelling compiles through the same lowering as the original.
- At a **direct** first application accept zero or more individually listed positional callback expressions. Explicit type arguments work for empty and populated lists. Inference works whenever the checker supplies an admitted closed V. Use M26's existing closed non-null source-reference/applied-reference or String transport domain. Prove each supplied callback's complete logical signature equals the substituted `Comparison(V,V)` before adapting it for erased invocation. An `in` modifier on V does not change that consumer check. Native Integer/Boolean, nullable, open or otherwise unadmitted V remain outside this boundary. Stored results of the first application are ordinary exact two-argument callables. Taking a reference to the *variadic factory* is separate.
- Allocate a per-application immutable ordered collection of the evaluated, checked callbacks, e.g. a compiler-private typed JVM array hidden from source. Pass it as one internal value into the ordinary curried capture. One emitted implementation handles different admitted V and argument counts. This temporary scope fixes the element signature to the one this library body consumes. It permits ordinary user factories without choosing a representation for mixed scalar and reference elements. The pack is observable only by `for (fn in pack)` directly over the same sequenced parameter binding in the second-list body. Accept one immutable iterator variable of the exact element type. Lower the loop body from its actual AST. The loop iterates in order, supports early return and an optional exhaustion `else`. Ordinary loop bodies can already contain break and continue, so preserve their target semantics here. A `break` targeting this loop skips its exhaustion clause. A break from a nested loop retains its own target and leaves the outer exhaustion decision intact. A `continue` of the pack loop advances to its next element and preserves normal exhaustion. Exclude sequence member access, alias/escape, arbitrary Iterable inputs, new nested-lambda pack capture, spread/comprehension/named arguments, and other sequenced declarations. No compiler-emitted application should need a Ceylon runtime collection.
- Support `!=` between two checked non-null values of genuine sealed original Comparison (including its cases). Its three original final singleton objects inherit identity-based value equality. Prove this domain before emitting the corresponding test. Other reference value equality retains its existing boundaries. Keep the original branch and both returns, independently visible at original lines 39, 40 and 44. The loop and indirect call originate at lines 37 and 38.
- Resolve use or explicit import (including an unused named alias) to the genuine original method in this checker's invocation. Verify the complete parser-input resource and bind its real checked block and metadata. Select Comparison for this owner including import-only. Comparable and projected comparators are selected only by independent uses; the documentation mentions both without executing either. Omit unused owners. Preserve distinct user and original source-map origins even for a user-chosen colliding display path.

## Failure behavior and boundaries

A Boolean-returning callback where Comparison is required keeps its located semantic error. A source-valid callback accepting a wider type, such as `Comparison(Label,Label)` for `Row satisfies Label`, fails the exact backend check at the consuming site. Also check a disagreement inside applied source types having the same erased carrier. Unsupported pack escape, spread, plus-sequenced parameters, variadic function values or unsupported loops must receive located diagnostics before Java emission or publication, including in unused declarations. A fresh compile rejection exits 1 with empty stdout and no destination. Existing destination refusal keeps exit 2 and prior bytes. Missing or corrupt pinned input keeps bootstrap exit 3, even when unused. Keep established diagnostics for prior admitted ranges, callables and singleton behavior.

The proposal adds one unchanged executable algorithm in one complete file: cumulative **20 original bodies, ten complete unchanged files and three additional intact selected-owner files** on acceptance. It leaves the public library API, native implementation and dependency policy intact. Iterator/Iterable, general Ceylon variadic calling conventions, runtime sequences, sorting collections, noop, Entry algorithms and native key ordering remain future decisions. The only requested approval is this bounded original-comparing milestone and its private listed-argument representation.
