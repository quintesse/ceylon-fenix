# M23 proposal — execute the original Comparable defaults

**Closed on 2026-11-16 after independent review round 2 and explicit user closure/commit authorization.** Baseline `ed3915c78c3915e9ea33304869bd4a2b5d6219df` closed M22. M22 already runs the original three-valued `Comparison` cases. M23 would let a Ceylon class implement one comparison method and inherit the four original predicates. The target adds **four executable bodies in one complete unchanged file**, bringing the total to **12 bodies in seven complete files** within the admitted domains. The formal `compare` has no body.

[Candidate comparison and baseline evidence](../docs/history/milestone-23-comparable.md) · [Implementation handoff](023-comparable-implementation-handoff.md).

## Caller and observable contract

This caller passed the M22 source checker. Its JVM execution is a proposed acceptance result.

~~~ceylon
class Rank(shared Integer n) satisfies Comparable<Rank> {
    shared actual Comparison compare(Rank other) {
        print("compare");
        if (n < other.n) { return smaller; }
        if (n > other.n) { return larger; }
        return equal;
    }
}
Comparable<Rank> viewed(Rank rank) => rank;
shared void run() {
    value low = Rank(1);
    value high = Rank(2);
    print(viewed(low).compare(high).string);
    print(viewed(high).largerThan(low));
    print(low.smallerThan(high));
    print(viewed(low).notSmallerThan(low));
    print(high.notLargerThan(low));
}
~~~

From class directories and an executable JAR, require exit 0, empty stderr and exactly these lines, including the final newline.

~~~text
compare
smaller
compare
true
compare
true
compare
true
compare
false
~~~

Require the full truth table through a protocol-typed receiver. Each named predicate calls the actual comparator once. The fixture may exercise all rows in one invocation.

| Actual result | largerThan | smallerThan | notSmallerThan | notLargerThan |
| --- | --- | --- | --- | --- |
| smaller | false | true | false | true |
| equal | false | false | true | true |
| larger | true | false | true | false |

Preserve receiver then argument evaluation once. With `mark(text)` printing its label and returning a rank whose comparator returns `equal`, `print(mark("recv").smallerThan(mark("arg")));` prints `recv / arg / false`. A subsequent `print(false && mark("skip1").largerThan(mark("skip2")));` prints only `false`. An explicit class refinement of a default reached through a `Comparable<Rank>` view or an existing exact closed bound-method reference must run that override. A printing override returning true yields `override / true` for one call. Exercise an independent second concrete class through the same protocol slot with distinct behavior, to detect accidental per-class specialization or a wrong cast.

## Bounded language surface

- Recognize a top-level interface `P<in T> given T satisfies P<T>` by checked declaration identities. Require exactly that single bound, one declaration-site contravariant parameter, no default/projection/case constraint and no interface parent. The admitted member family is one shared formal method taking one ordinary required positional `T` and returning a concrete non-null admitted nongeneric source reference, plus zero or more shared default Boolean methods taking one such `T`. Use the normal admitted method bodies/expressions and virtual dispatch. Names of the interface, parameter and members are free. A renamed user protocol is an acceptance checkpoint.
- A nongeneric concrete source class `K` with the ordinary supported class shape may directly satisfy `P<K>`. Explicit typed actual methods must have exactly the signature after substitution. A `K` value may flow to an exact `P<K>` view in existing supported positions. Preserve direct, interface, and inherited default calls, including calls from defaults to the formal method on their original receiver. Keep the distinction between different exact applications under erasure. The interface's own `T` can be forwarded in default bodies. The application domain otherwise requires the concrete source class with its proven direct self-application. No new use-site projections, open applications or variance conversions are needed.
- The recursive bound constrains **T**. Ceylon allows a different class to satisfy `Comparable<Rank>`. Direct self-application is the bounded execution domain proposed here. Frontend checking retains the full language semantics. Multiple unrelated classes may each satisfy their own exact application.
- Keep the private erased JVM interface and one virtual method per source family. Use an Object parameter for the slot. A concrete refinement recovers its checked class type once on method entry, then runs its ordinary typed body. This also permits an override of a Boolean default. Compare the inherited parameter after substitution before creating any cast. No primitive boxing or public ABI is needed.
- Select the **complete**, byte-pinned `Comparable.ceylon` on a genuine resolved use or explicit named import, including aliases. It brings in the existing whole `Comparison` unit through real result/value dependencies. Selection is directional. A program using only `Comparison` must continue to omit `Comparable` despite the documentation reference. Other documentation targets stay metadata. No language source changes, library API changes, native code or new production dependencies are proposed.

## Failure behavior and deferred work

A wrong argument (for example `rank.largerThan(Other())`) receives the frontend's located type error. Well-typed declarations outside the executable subset receive located backend diagnostics before Java emission, including in unused declarations. Examples include a cross-class `Foreign satisfies Comparable<Rank>`, `Comparable<String>`, constrained generic functions, other bounds, and parameter-carrier adaptations outside the admitted member family. Preserve existing scalar operator behavior and independently reject `rank <=> other`, comparisons on user ranks via relational operators and implicit scalar/native implementations of the protocol. A new output destination must remain absent on failure. An existing published destination retains its bytes and current CLI status behavior.

General F-bounded generics, arbitrary contravariant views, constrained algorithms, value equality on generic operands, operator desugaring, partial-file selection, iterator unions, effectful singleton initialization, superclass expansion and shared library ownership remain open. In particular, this step makes `Rank.smallerThan` available through a named call and leaves `smallest` for a later milestone.

**Approved scope (2026-11-16):** the complete original Comparable unit, the renamed user protocol within the direct self-application domain, exact input adaptation via one private erased slot, and the original-to-original Comparison dependency. Implementation and validation are recorded in the M23 history; independent review follows under this approval. M23 closure is recorded in the milestone history.
