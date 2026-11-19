# Approved M54–M55 batch — measure and query immutable sequences

The planning baseline is closed M53 at `3889b902a773a1d8a9b854c15f4be5f991d6aa1d`.
The user approved the batch on 2026-11-19, including independent review and
one local commit per verified milestone. M55 starts at the verified M54
commit.

## Goal and route

Run Ceylon programs against the original language library on JDK 25 using
ordinary classes or JARs and explicitly supplied local dependencies.
M49–M53 made immutable results materializable, replayable, indexable
and sliceable by endpoints. The next stage is to request a window by length,
read it from either end and tell whether an index exists even when its
stored value is null. The existing private array-backed nonempty owner
and canonical empty owner are sufficient. The proposed changes require
zero library source edits and zero new dependencies. [M53 closure](../docs/history/milestone-53-inclusive-spans.md)

| Candidate | Dependency and decision |
| --- | --- |
| Length-based slices | The original nonempty guard uses wrapping signed addition. A bounded native backing copy and one more checked range shape complete all four sequence bracket ranges. Start here. |
| Position queries | The nonempty targets inherit two short original List methods. One introduces chained Integer comparisons, also useful for ordinary user expressions. Empty has a refinement of each. Pair this with measured windows. |
| Eager projection with `collect` | The original Iterable default calls `map(collecting).sequence()`. Empty returns itself. The concrete ArraySequence override asserts that `array.collect(collecting)` is nonempty. The original native Array delegates that call to List.collect, which constructs a local List object capturing its outer Array and callback. Its indexed getter uses `outer.getElement(index)`, and its result is materialized as `ArraySequence(Array(list))`. Sequence also has a distinct default with its own local List. Supporting actual dynamic targets, indexed traversal of the captured owner and the *applied Result* nullability merits a dedicated batch. A shortcut through the Iterable default would bypass the concrete override. |
| Sequence views and public last index | Sequence.rest and exceptLast construct a nested Subsequence view, and reversed constructs Reverse. Public lastIndex would join Sequence's Integer result and Empty's Null result through List's optional Integer slot. The existing internal getter suffices for measure. Reassess these routes after the batch. |

## M54 — length-based sequence slices

Accept `xs[from:length]` and direct and retained `measure(from,length)`
on M53's materialized Sequential, Sequence and Empty shapes, including
the already proven immutable result viewed as List. Keep the checker's
existing result precision. For an explicit Sequence/Empty union method,
retain the checked List result and its proven private sequence carrier.
Execute the unchanged `ArraySequence.measure` and `Empty.measure` bodies,
with the original Sequence.lastIndex getter and private native Array call
needed by the nonempty body.

~~~ceylon
shared void run() {
    Integer[] xs = {4,7,9}.sequence();
    for (n in xs[-1:3]) { print(n); }
    value take = xs.measure;
    for (n in take(1,2)) { print(n); }
    print(xs.measure(1,9223372036854775807).size);
}
~~~

The oracle is `4, 7, 7, 9, 0`, one value per line. The proposal preserves
the original JVM's observable signed-Integer behavior. With three elements,
`(0,max)` covers all three, while `(1,max)` overflows the exclusive end to
the minimum Integer and the original guard returns canonical Empty.
`(min,max)` is disjoint. A negative start consumes the part of the
requested length before zero. Compute the exclusive end from the original
start before clipping it. Check the full-width bounds before narrowing.
For the accepted source guard every range reaching the private copy
has positive overlap. A full nonempty measure constructs a fresh owner
and backing copy with the same element references and applied nullability.

Exercise both clipped edges, nonpositive and maximum lengths, singleton,
disjoint, Empty, wide values such as 4294967296 and the overflow cases.
Check nullable data, object identity, replay, indexing and one evaluation
of receiver, start and length in order. A retained method captures its
receiver once and evaluates the two arguments anew at each invocation.
Preserve transactional failure and located diagnostics for wrong operand
types, assigned ranges, fixed-tuple JVM execution, String, public Array
and general List receivers. Keep fixed-tuple checker inference as it is.

### Implementation handoff for M54

1. In `ExpressionVisitor`, the range branch already checks `getLength()`
   against Integer and excludes it from open suffix tuple refinement.
   Cover this path with checker tests for bracket, method and retained
   calls before changing lowering.
2. Extend `VerifiedSequences` to bind the checked Ranged, List, Sequence,
   ArraySequence, Empty and native Array method identities. The measure has
   two parameters, **one** constructor/copy site, a lower-bound expression
   and a length expression. Verify both parameter identities, the backing
   receiver and the absence of an upper bound. The M53 verifier's copy
   count equals arity for its old cases only.
3. In `ScalarLowering` extend slot registration, demand discovery including
   bracket-only callers, `rangeSlice`, `sequenceRange`, and the transitive
   demand for lastIndex and size. Pass length as the second expression.
   Extend the private `ScalarIr.ArrayOperation` and `JavaEmitter` path for
   the original backing call. The signed guard is ordinary Ceylon arithmetic.
   Record original Ceylon source locations and the native adaptation separately.

## M55 — query positions in immutable sequences

Support direct and retained `defines(Integer)` and `getFromLast(Integer)`
on the same immutable shapes, including M54 windows. Execute the
original `List.defines` and `List.getFromLast` on nonempty materialized
sequences and the distinct Empty refinements on an empty receiver.
The first method checks index bounds independently of the stored value.
The second delegates to virtual `getFromFirst(size-1-index)`. Preserve
the checked optional result and the exact Empty result, null.

~~~ceylon
shared void run() {
    Integer?[] xs = {4,null,9}.sequence();
    value window = xs[0:3];
    value defined = window.defines;
    value back = window.getFromLast;
    print(defined(1));
    print(back(1) else -1);
    print(defined(3));
    print(back(3) else -1);
    print(back(0) else -1);
}
~~~

The oracle is `true, -1, false, -1, 9`, one value per line. Also check
first/last/singleton, both signed extremes, wide out-of-range keys, exact
Empty, source reference identity and previously supported forward lookup.
The wrapped reverse index of an invalid extreme remains outside the backing
array. Keep it at signed Integer width through the existing bounds check.
Use observable effects for direct receiver/key order and retained receiver
capture, including calls whose result is statically Null. Demand-only
programs should work without an explicit call to size or getFromFirst.

The original `List.defines` expression is `0 <= index < size`.
Admit the checker's `Tree.WithinOp` with three exact Integer operands for
ordinary expressions and selected original bodies. Support open and closed
endpoints. The original JVM expression transform evaluates the
middle once, then the lower bound. It evaluates the upper bound only if
the lower comparison succeeds. Verify equality at both endpoints and
observable operand order on successful and short-circuited paths. Keep
broader Comparable domains outside this increment.

### Implementation handoff for M55

1. Bind the exact List and Empty declarations in `VerifiedSequences`.
   `defines` refines Correspondence's formal slot, while `getFromLast`
   originates in List. Neither has a more specific ArraySequence, Sequence
   or Sequential override. Restrict dispatch to the supported materialized
   receiver shapes and preserve the M52 proof for inferred List values.
   General List and Correspondence parameters remain outside the boundary.
   Same-named user members keep their own dispatch identities.
2. In `ScalarLowering` register the checked slots, result carriers and
   retained signatures. Use the existing virtual size/getFromFirst slots
   and nullable element adaptation. Empty uses its own false/null bodies.
   Implement signed Integer comparisons via the existing expression
   regions, capturing the middle value and deferring the upper side.
   Extend syntax preflight for WithinOp and its open/closed bounds together
   with semantic operand checks. No new native method is required.
3. Cover rejection of wrong index types and a well-typed unsupported
   receiver and chained comparison domain at their own stages. Require a
   located diagnostic and no output publication. Public lastIndex, general
   List/Correspondence execution and new sequence owner types stay provisional.

## Planning evidence and validation

The following small probes ran against the staged M53 CLI on Windows with
Temurin 25.0.4.1. Both exact milestone examples above passed
`cli/typecheck.java --types` with exit 0. It inferred
`Integer[](Integer, Integer)` for `take` and `Integer?[]` for `window`.
Their printed outputs are proposed JVM completion oracles.

- The M53 compiler rejected `xs[-1:3]` at line 3, column 15 and
  `xs.collect(label)` at line 4, column 19. Both exited 1 without publishing
  an application. Independent direct `defines` and `getFromLast` programs
  also exited 1 at the member expression. See the local
  `build/m53-next-baseline/` probes.
- The checker inferred `Boolean(Integer)` and `Integer?(Integer)` for
  retained queries on `Integer?[]`. JVM compilation stopped at the first
  member expression. An isolated `0<=index<size` compiled through the
  checker and failed JVM syntax admission at line 1, column 48 (WithinOp).
  A source-only nullable materialization control ran and printed `4,-1,9`.
- A top-level Ceylon function using ordinary `from+length` printed
  `9223372036854775807, -9223372036854775808, -1, 2` for `(0,max)`,
  `(1,max)`, `(min,max)` and `(-1,3)`. On those inputs the equivalent
  overlap guard for lastIndex 2 printed `true,false,false,true`.
  These programs exercise current Fenix arithmetic. The measure, projection
  and position bodies were traced in source. At upstream
  `060c4faecbcf0f334565832354683b4bb1d31e2c`, inspect
  `language/runtime/ceylon/language/Integer.java` (`plus`) and
  `Array.java` (`measure`, `collect`), and the JVM
  `ExpressionTransformer.transform(Tree.WithinOp)`. The sibling supplied
  reference evidence only. The compiler consumes in-tree pinned resources.

The probes used these command forms from the project root.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/typecheck.java --types build/measure-lookup-planning/lookup.ceylon
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/measure-lookup-planning/guard-app --entry run build/measure-lookup-planning/guard.ceylon
java --limit-modules java.base -cp build/measure-lookup-planning/guard-app/classes org.eclipse.ceylon.fenix.generated.Program
~~~

Extend `StreamProtocolTest`, `StreamCompilerTest` and the shared
`programs/streams` oracle. Run the existing real CLI class-directory,
JAR and linked-runtime processes. Combine successes within these fixtures,
retain independently observable rejections and check generated original
source locations. Preserve byte pins and report any native adaptation in
`IMPORTS.md`. No completion suite was run for planning.

M53's 406-test suite finished in 458.4409774 seconds, leaving approximately
142 seconds to the 600-second limit. M51 took 536.2408126 seconds, so
this margin varies. Budget one existing shared oracle extension and focused
checker/JVM coverage per milestone. Freeze code, fixtures and build inputs,
then time the full wrapper through exit using the source-change command.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

Use the clean offline completion command in the development guide if
production build or generator wiring changes outputs. Record command,
environment, elapsed time, exit, fresh test totals and coverage changes in
the feedback history. Closure requires all participating tests fresh, an
elapsed time below 600 seconds, and independent approval of matching frozen
inputs. Batch approval authorizes implementation, review, fixes and a
local commit for each verified milestone. Reassess eager projection and
sequence views at M55 closure. A public library API or dependency-policy
change requires a separate decision. [Development guide](../docs/usage/development-feedback.md)
