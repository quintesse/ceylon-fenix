# M24 proposal — comparison operators on source classes

**Approved by the user on 2026-11-16, including original-backend named virtual dispatch. Closed on 2026-11-17 after independent round-1 approval and explicit user closure/commit authorization.** At closed M23, a Ceylon class can implement `Comparable<Rank>`, and callers can invoke its original named defaults. M24 would let them write `low < high` and use `low <=> high` as an ordinary `Comparison` value. This exercises the seven already executable unchanged library files through a new language surface. The count stays at twelve original bodies. [Investigation and alternatives](../docs/history/milestone-24-comparison-operators.md) · [Implementor handoff](024-comparison-operators-implementation-handoff.md).

## Executable example

The exact caller below passed M23 source checking. Its named-call equivalent already produces the required output. M24 must run the operator spelling through the normal compiler, class directory and executable JAR.

~~~ceylon
class Rank(shared Integer n) satisfies Comparable<Rank> {
    shared actual Comparison compare(Rank other) {
        print("compare");
        if (n < other.n) { return smaller; }
        if (n > other.n) { return larger; }
        return equal;
    }
}
class Marked() satisfies Comparable<Marked> {
    shared actual Comparison compare(Marked other) { print("compare marked"); return equal; }
    shared actual Boolean smallerThan(Marked other) { print("override"); return false; }
}
Comparable<Rank> viewed(Rank r) => r;
Rank mark(String label, Integer n) { print(label); return Rank(n); }
shared void run() {
    print((viewed(mark("left",1)) <=> mark("right",2)).reversed.string);
    print(Rank(2) > Rank(1));
    print(viewed(Rank(1)) <= Rank(1));
    print(Rank(1) >= Rank(2));
    print(Marked() < Marked());
    print(false && mark("skip",1) < Rank(2));
}
~~~

Require exit 0, empty runtime stderr and exactly the following stdout, including the final newline.

~~~text
left
right
compare
larger
compare
true
compare
true
compare
false
override
false
false
~~~

## Operand and dispatch contract

Let `K` be an admitted nongeneric concrete source class that directly satisfies the invocation's original `ceylon.language::Comparable<K>` under [spec 023](023-comparable.md). Admit a receiver of checked type `K` or exact `Comparable<K>`, and a right operand of checked type `K`. An existing named import alias for Comparable uses the same rule. The operator is determined by syntax and the language declaration, irrespective of the caller's spelling of a method or import.

| Syntax | Virtual method on left, with right as its sole argument | Result |
| --- | --- | --- |
| `a <=> b` | `compare` | The returned canonical `Comparison` instance |
| `a < b` | `smallerThan` | Boolean |
| `a > b` | `largerThan` | Boolean |
| `a <= b` | `notLargerThan` | Boolean |
| `a >= b` | `notSmallerThan` | Boolean |

Evaluate the left operand, then the right, once each on the executed path. For an inherited predicate, the original default executes and calls the concrete comparator once. For an override, execute that override once, including through the exact interface view. Expressions under a skipped `&&` or `||` operand produce no effects. Existing method dispatch and short-circuit rules apply inside larger expressions.

With inherited defaults, exercise all three comparator outcomes. In column order `<, >, <=, >=`, expect `true false true false` for smaller, `false false true true` for equal, and `false true false true` for larger. Verify `<=>` returns the corresponding singleton by identity, including through an interface receiver. Combine cases in a single compiled application. Exercise an exact view of a second concrete class with a printing override, and verify it prints its marker without invoking its comparator unless its own body calls it.

## Dispatch decision for approval

The pinned language specification describes Boolean results in terms of `compare` and the singleton cases. The pinned JVM and JS compilers implement the non-scalar forms through the named predicates. The two descriptions yield the same truth values for consistent implementations. A printing refinement, as in the example, makes the actual method call observable even when the values agree. We propose the named virtual dispatch used by the original compilers. Always calling `compare` and testing the result would bypass that refinement for relational operators. The three-way operator calls `compare` under either choice. The [investigation](../docs/history/milestone-24-comparison-operators.md#dispatch-evidence-from-pinned-source) identifies the specific upstream evidence.

## Diagnostics and boundaries

Wrong operands, including a different concrete class on the right and a lookalike user protocol without the genuine Comparable supertype, retain the original located frontend error. Well-typed forms beyond this execution domain receive a located unsupported diagnostic before Java generation or publication, including in unused code. Representative cases are Integer three-way comparison, String relational comparison, a chained comparison (`a<=b<c`, a distinct syntax node), and open constrained generic functions. Existing primitive Integer relational execution continues to use its current representation. A comparison-only user class with a method named `compare` earns no implicit conversion.

Use the current CLI failure contract. A fresh destination remains absent on rejection, with exit 1 and empty stdout. An already published destination is refused at argument processing with exit 2 and its original bytes intact.

Approval covers these five binary operators in M23's exact source-reference domain and the dispatch decision above. Original `smallest`/`largest`, generic value equality, constrained algorithms, reference conditional results, wider variance, native scalar protocol support, iterator unions, bounded comparison syntax and library packaging remain future decisions. No library source, API, native implementation, dependency or public ABI change is needed.
