# M26 — original projected comparators, identity and closed generic function values

**Approved by the user on 2026-11-17. Closed on 2026-11-17 after independent round-2 approval and explicit user closure/commit authorization. Review rounds completed: 2. See the [round-2 review](../docs/history/milestone-26-projected-comparators.md#2026-11-17-independent-review-round-2).** Execute original `byIncreasing`, `byDecreasing` and `identity`, and allow explicitly instantiated closed generic top-level functions to be stored, passed and called. The projected comparators occupy line 27 of M25's two pinned files. The plain `increasing` and `decreasing` occupy line 44. The identity body occupies line 13 of already bundled `functions.ceylon`. [Investigation and expanded approval](../docs/history/milestone-26-projected-comparators.md#2026-11-17-expanded-approval-and-handoff) · [Implementor handoff](026-projected-comparators-implementation-handoff.md).

## Acceptance caller

~~~ceylon
import ceylon.language { asc=byIncreasing, desc=byDecreasing }
class Rank(shared Integer n) satisfies Comparable<Rank> {
    shared actual Comparison compare(Rank other) {
        print("cmp ``n`` ``other.n``");
        if (n < other.n) { return smaller; }
        if (n > other.n) { return larger; }
        return equal;
    }
}
class Row(shared String label, shared Rank rank) {}
Rank(Row) choose(String tag) {
    print("make " + tag);
    return (Row row) { print(tag + " " + row.label); return row.rank; };
}
Row mark(String label, Integer n) { print("arg " + label); return Row(label, Rank(n)); }
shared void run() {
    value up = asc(choose("up"));
    value down = desc<Row,Rank>(choose("down"));
    print("ready");
    print(up(mark("L", 1), mark("R", 2)) === smaller);
    print(down(mark("L", 1), mark("R", 2)) === larger);
    print(up(mark("A", 3), mark("B", 3)) === equal);
}
~~~

Require this stdout, including its final newline, exit 0 and empty stderr from classes and an executable JAR. A concrete user-function control produced these exact lines on M25. Actual execution of the two original bodies is the M26 acceptance condition.

~~~text
make up
make down
ready
arg L
arg R
up L
up R
cmp 1 2
true
arg L
arg R
down R
down L
cmp 2 1
true
arg A
arg B
up A
up B
cmp 3 3
true
~~~

The first application evaluates and captures the supplied callback once. Calling its retained stage evaluates both supplied elements once, left to right, before entering the body. The ascending body then calls the projection on x followed by y. The descending body calls it on y followed by x. Both invoke the first projected key's real virtual `compare` exactly once with the second key and return that actual Comparison. Each stage keeps its own callback across interleaved uses. Abrupt completion of the first projection prevents the second projection and comparison. Exercise this with a throwing first projection and observable markers. Also exercise a second key class that always returns `larger`, including in descending order, to distinguish actual dispatch from reversing a comparison result.

## Bounded language feature

- Recognize ordinary top-level, optionally shared declarations with two distinct invariant, required, nondefaulted type parameters in order E,K. E has no explicit constraint. K has exactly the genuine direct bound `Comparable<K>`. Require a final result of the original Comparison and exactly two required positional lists. The first holds one unary projection of logical type `K(E)`, spelled either `K project(E element)` or `K(E) project`. The second holds two inline values of exactly E. The functional spelling requires a single required inline value parameter, an explicit result and no modifiers, defaults, sequenced parameters, additional lists or parameter-local generics. Arbitrary declaration and parameter names work. The body may be an expression or ordinary block.
- At the first direct application, infer or explicitly supply closed E and K. E uses the existing non-null generic transport domain for supplied source references, including admitted closed applications, and non-null String. K must be an inventoried nongeneric concrete source class directly satisfying the original `Comparable<K>` exactly as in M25. E and K may instantiate to the same class. Require the callback's complete substituted logical signature to equal `K(E)`, including any nested application and use-site projection. A saved, passed or immediately invoked second stage has ordinary exact signature `Comparison(E,E)`. M19's physical presence rules still apply to String arguments. Neither stage admits an open type argument to the new constrained call.
- In the top-level declaration's final parameter-list body, allow `<=>` on operands of exactly its own K. This includes the results of calling the captured projection. Use the real original Comparable slot and one erased implementation per declaration across all concrete applications. Existing admitted expressions, block statements, calls, exact substitution and capture rules still apply. Execute a renamed user implementation with functional syntax and a callable-value spelling through ordinary lowering. Verify retained stages with distinct concrete key classes and include String and an applied source container as element controls. Explicit nested lambdas acquire no new open ordering capability. M25's one-list declaration rules continue to govern its own operators.
- A resolved use or explicit named import, including an alias or unused import, independently selects each of the two projected owners. Either may coexist with the plain owner in the same unit. Register the unit once and lower each selected declaration once in deterministic order. Each selected function requires original Comparable and Comparison. Keep the complete checked AST, exact source identity and byte pins for both units. Metadata links, doc examples and unselected declarations create no executable dependencies. Demonstrate projected-only, plain-only, combined same-file owners and no use. In combined output distinguish the projected calls/compare at original line 27, the plain compare at original line 44, the caller and its concrete projection/compare method. A user source with the same display path retains its own origin.

## Original identity and closed generic function values

Select the genuine `shared Value identity<Value>(Value argument) => argument` by resolved direct use, named import/alias or closed reference. Verify the entire intact two-declaration resource, check both declarations, and lower only the selected identity AST through ordinary generic transport. One identity body serves all admitted actuals. Require the exact argument reference back for source objects and the unchanged non-null text for String. Include direct inferred/explicit calls, a closed applied source type and two distinct instantiations. Existing reference/String transport, substitution and physical non-null checks apply. Identity-only selection needs no ordering units. Its sibling `noop(Anything* arguments)` remains unsupported, including on a named import. A mutation confined to noop must fail the whole-resource pin even when identity is unused. Check original `functions.ceylon:13` mapping separately from a user origin with that display path.

Admit a base reference such as `echo<Rank>` to an admitted non-void generic top-level user function or selected original function. Require an explicit, complete type-argument list with transitively closed admitted types and exactly the declaration's existing bounds. Ordinary direct-call inference remains available. Require the checked, fully substituted callable signature at every use, including nested callable leaves, retained later lists and applied-source variance/projection identities. This extends M15/M16's required-parameter reference model. Preserve the declaration's one emitted implementation and use private callable adapters for any required argument/result conversion. Taking a reference has no target-body or projection-factory effects. Each invocation evaluates arguments in caller order once, calls the original target once and returns its exact adapted result. A curried factory evaluates only the supplied first list and returns the retained later stage. Support local storage, forwarding and passing these ordinary closed callables to existing exact callback sites. Apply type/bound checks at reference creation even if the reference is unused. Cover a generic user function, original identity, M25 ordering, and the projected comparator factory with its callable argument and returned stage.

Using the Rank, Row and choose declarations above, substitute this additional caller. Require these exact lines (including the final newline) in the class and JAR fixture. An M25 concrete-wrapper control ran this trace.

~~~ceylon
T echo<T>(T x) { print("echo"); return x; }
shared void run() {
    value x = Rank(1);
    value y = Rank(2);
    value keep = identity<Rank>;
    value back = decreasing<Rank>;
    value factory = byIncreasing<Row,Rank>;
    value note = echo<Rank>;
    print("references ready");
    print(identity(x) === x);
    print(keep(y) === y);
    print(identity<String>("text"));
    print(note(x) === x);
    print(back(x,y) === larger);
    value order = factory(choose("ref"));
    print(order(Row("x",x),Row("y",y)) === smaller);
}
~~~

~~~text
references ready
true
true
text
echo
true
cmp 2 1
true
make ref
ref x
ref y
cmp 1 2
true
~~~

## Failure behavior and execution boundary

Source-invalid callback result types retain their located frontend errors. Frontend-valid native key types, open constrained applications, wider callback types, different constraints and unsupported functional-parameter shapes receive a located unsupported diagnostic before Java emission or output publication, including inside unused declarations. Uninstantiated/contextually inferred generic function **values**, references with open arguments (including inside a closed-looking container), native scalar actuals such as `identity<Integer>`, invalid bound witnesses such as `decreasing<String>`, generic member/constructor references, and defaulted/sequenced/void target references receive located diagnostics under the existing syntax, semantic or backend category as applicable. Keep rejected scalar/optional/callable generic actuals and physically unproven text out of generic slots. Existing supported direct calls and non-generic function/member references retain their behavior.

Exercise fresh destination rejection with CLI exit 1, empty stdout and absent output. Existing-destination refusal retains exit 2 and the prior bytes. Missing or corrupt pinned resources retain bootstrap failure exit 3, even when unused. Include alteration in a key/item sibling. The two key/item pairs, Entry, Iterable/sort, noop, native scalar **keys**, general function constraints or functional-parameter grammar, polymorphic references, callable variance, source API changes and a separately packaged library are outside this milestone.

Completion brings the counts to **19 executed original bodies, nine fully executable unchanged files and three further intact files with selected declarations**. The two comparator resources each contribute two executable declarations of four, and functions.ceylon contributes identity of its two. The approved work uses the existing bundled sources, native code and dependency policy.
