# M25 — four original natural-order functions

**Approved by the user on 2026-11-17. Closed on 2026-11-17 after independent round-2 approval and explicit user closure/commit authorization.** Execute the original `increasing`, `decreasing`, `smallest` and `largest` on two instances of an admitted self-comparable source class. The first pair returns the canonical comparison chosen by the appropriate receiver. The extrema pair returns one of the actual inputs. [Candidate comparison and M24 probes](../docs/history/milestone-25-natural-order-functions.md) · [Implementor handoff](025-natural-order-functions-implementation-handoff.md).

## Executable example

~~~ceylon
import ceylon.language { asc=increasing, desc=decreasing }
class Rank(shared Integer n) satisfies Comparable<Rank> {
    shared actual Comparison compare(Rank other) {
        print(n);
        if (n < other.n) { return smaller; }
        if (n > other.n) { return larger; }
        return equal;
    }
}
Rank mark(String label, Integer n) { print(label); return Rank(n); }
shared void run() {
    print(asc(mark("left", 1), mark("right", 2)) === smaller);
    print(desc<Rank>(mark("left", 1), mark("right", 2)) === larger);
    print(asc(Rank(2), Rank(2)) === equal);
}
~~~

Require exit 0 and empty runtime stderr for the class directory and executable JAR, with this stdout and its final newline.

~~~text
left
right
1
true
left
right
2
true
2
true
~~~

Both calls evaluate their supplied arguments once, left to right. The `decreasing` body reverses the receiver and argument of `compare`. A comparator with effects can distinguish this from calling `x.compare(y).reversed`. Require that the result supplied by the comparator survives by identity, including for a second concrete class whose comparator always returns `larger` in either direction.

## Extrema example

This second caller passed source checking at closed M24. Its explicit equality refinement deliberately makes the original self-inequality test observable. Separate allocated objects with equal ranks make a tie observable by identity.

~~~ceylon
class Score(shared String label, shared Integer n, shared Boolean reflexive)
        satisfies Comparable<Score> {
    shared actual Boolean equals(Object that) {
        print("eq " + label);
        return reflexive;
    }
    shared actual Comparison compare(Score other) {
        print("cmp " + label);
        if (n < other.n) { return smaller; }
        if (n > other.n) { return larger; }
        return equal;
    }
}
Score mark(String tag, Score score) { print(tag); return score; }
shared void run() {
    value lo = Score("lo", 1, true);
    value hi = Score("hi", 2, true);
    value tie = Score("tie", 1, true);
    value odd = Score("odd", 3, false);
    print(smallest(mark("left", hi), mark("right", lo)) === lo);
    print(largest(lo, hi) === hi);
    print(smallest(lo, tie) === lo);
    print(largest(lo, tie) === lo);
    print(smallest(odd, hi) === hi);
    print(largest(odd, hi) === hi);
}
~~~

Require exit 0, empty runtime stderr and exactly this stdout, including the final newline, for both class-directory and JAR runs.

~~~text
left
right
eq hi
cmp lo
true
eq lo
cmp hi
true
eq lo
cmp tie
true
eq lo
cmp tie
true
eq odd
true
eq odd
true
~~~

The whole original bodies are `if (x!=x || y<x) then y else x` and `if (x!=x || y>x) then y else x`. Arguments evaluate once in caller order. Compute `x!=x` by one virtual value-equality call on the first input with that same input as the argument, then negate its returned Boolean. For an implicit Basic subclass inheriting Identifiable's equality, the bounded result agrees with reference identity. For an admitted source class with a genuine explicit `shared actual Boolean equals(Object that)` refinement, execute that implementation even when both references are identical. An identity fast path would bypass both the result and the side effect. The ordinary object contract recommends reflexivity; the algorithms explicitly test what an implementation actually returns.

If the self-test succeeds, select the second argument immediately. Otherwise call `y.smallerThan(x)` or `y.largerThan(x)` through M24's virtual predicate slot. A strict predicate that returns false selects the first argument, including ordinary ties. An override can make a different decision and its actual return value governs selection. No call to `y.equals` occurs. Also cover a printing override of each strict predicate that returns a value different from the default, and a reflexive class inheriting default equality. Source-reference conditionals preserve the exact selected instance and evaluate only the selected branch.

## Language and execution scope

Admit top-level functions of shape `Comparison order<T>(T x, T y) given T satisfies Comparable<T>` or `T pick<T>(T x, T y) given T satisfies Comparable<T>`, with an optional ordinary `shared` modifier and arbitrary function and parameter names. The result must be the original Comparison or exactly the function's own T, and the bound must resolve to the original Comparable. Require one invariant, nondefaulted type parameter, exactly its one direct recursive bound, and one list of two required inline value parameters of exactly that type. In an expression body or ordinary block body, admit `<=>`, `<`, `>` and `!=` between operands of that same checked type parameter. Admit Boolean-condition `if ... then ... else ...` when both branch values and the result have exactly that T. Bounded results at closed calls retain K and its identity. Keep its logical identity through erasure. Existing rules still govern the surrounding code. For example, a block may print a String marker and return `y<=>x`. The bound adds no new support for printing `T`, arbitrary member access on it, or using its ordering inside nested callable bodies.

At a direct call, infer or explicitly supply the exact nongeneric concrete source class `K` of [M24](024-comparison-operators.md) which directly satisfies the genuine `Comparable<K>`. Require the checked type of both arguments to be `K`. A same-shaped ordinary user function, for example `Comparison back<T>(T a,T b) given T satisfies Comparable<T> => b<=>a;`, must execute through the same lowering path. Also execute a renamed user selector with the same signature and ordinary body as `smallest`. For the explicit equality refinement on K, verify the genuine Object.equals refinement chain, source Boolean result and one required parameter of exactly the original Object type. That parameter may be unused; accepting the signature does not grant general Object storage, inspection, dispatch or type tests. Existing admitted Boolean-returning code, scalar fields and effects may implement the body. This milestone requires no hash operation, user hash refinement or native equality import. Each selected function has one body reusable across multiple concrete `K`s. No specialization per caller or replacement of the original expression with a builtin.

## Approved source selection

Pin both complete existing bootstrap files, `byIncreasing.ceylon` and `byDecreasing.ceylon`, including the documentation and all four declarations in each. Fully parse and semantically check them as today. Authorize emission of exactly the invocation-owned `increasing` declaration from the first and `decreasing` from the second, selected independently by a resolved use or named import in user code. A named import alone suffices, following M23. Each selected function requires the original Comparable and Comparison units. A `see` or documentation link never selects its target. The other six declarations remain available for source checking. An executable use or import of a sibling follows the existing unsupported diagnostic policy.

Independently pin and select the two complete sole-function files `smallest.ceylon` and `largest.ceylon`. The same named-import and resolved-use rules apply. Each uses Comparable and Comparison. Its metadata references the other extremum, min/max and native methods without selecting them. The authorized partial-file policy applies only to the original two comparator owners. A completed M25 adds **four original executable bodies**. The total would be **sixteen bodies, nine completely executable unchanged files, and two further unchanged files with one executable body each**. Executing all declarations of the two multi-function files would also require projected curried comparators and Entry-based key/item functions. The latter reach `Entry` properties and generic types outside M24.

## Failure boundaries and acceptance

- Wrong class arguments retain the frontend's located semantic error. Well-typed applications to native Integer/String, open actuals passed to another constrained call, a closed generic function reference such as `decreasing<Rank>` used as a value, or a different constraint/signature receive a located unsupported diagnostic before Java emission and publication. Exercise unsupported code in an unused user function.
- A user class, function, file path or annotation with matching spelling acquires no library origin. An ordinary valid user function still executes on its own merits. Corrupt, missing or swapped pinned bytes, including a modification confined to an unselected sibling, fail bootstrap even if the caller ignores the function. Use the existing internal failure path.
- Preserve the CLI publication contract. A rejected source targeting a fresh destination exits 1 with empty stdout and leaves the destination absent. Bootstrap corruption exits 3. An existing destination is refused with exit 2 and retains its bytes.
- Exercise separate increasing-only and single-extremum selection, all four functions in one program, and absence of all four when the program uses only M24 operators. Trace both extrema expressions to line 29 of the respective original resource, including their conditional and ordering behavior. The generated source map must distinguish both original `<=>` expressions at line 44 in their respective resources, any same-named caller input, and the concrete user `compare` implementation.

This contract covers direct calls to the four functions. A caller may wrap a direct call in an ordinary concrete function for existing callback sites. First-class generic function references, `sort`, automatic selection from other multi-declaration files, general constraint/member dispatch, other open-parameter operations, broader value equality, general reference/optional conditional results, native scalar ordering, and library packaging remain separate decisions. No changes to original sources, Ceylon-facing library APIs, native code or dependency policy are needed.
