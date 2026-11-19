# Approved M56–M57 batch — eager projection on arrays and immutable sequences

Planning baseline: closed M55 at `65483c481ee83bc8e7bc0b9271f398356ea62e84`,
2026-11-19. The user approved implementation, independent review and one
local commit per verified milestone on 2026-11-19. The exit program eagerly
projects a measured sequence into a new element type, reads a stored null,
and replays the result without rerunning the callback. It advances the goal
of executing the original Ceylon language library on JDK 25 with ordinary
classes and JARs and explicit local dependencies. Count newly executed
original bodies and native adaptations separately. [M55 closure](../docs/history/milestone-55-sequence-positions.md)

## Choice of route

| Candidate | Observable result and dependency |
| --- | --- |
| Exact Array, then materialized sequence `collect` | A checked Array call reaches the original `List.collect` directly. Its captured local List, indexed traversal, and applied result nullability account for most of the work. M56 proves this through a public call. M57 reuses it through the original ArraySequence and Empty refinements. |
| General `Iterable.collect` | The original default calls virtual `map(collecting).sequence()`. A staged maybe-empty control already executes that composition. Widening a materialized sequence to Iterable can still reach its concrete override. Admitting generic stream calls would also require checking source refinements and absence propagation. Reassess after M57. |
| Public `lastIndex` | A smaller independent result. The checker already distinguishes Integer on Sequence, optional Integer on Sequential and Null on Empty. Lowering currently allows the original Sequence getter inside selected slicing bodies. Public exposure needs a shared physical slot and precise caller adaptation. It does not retire the projection dependency. |
| Sequence views | `rest` and `exceptLast` require the nested Subsequence owner. `reversed` returns a Reverse retaining its outer receiver. Their identity, indexing and view composition form a separate stage. |

## M56 — original List.collect on an exact Array

~~~ceylon
String? project(Integer n) {
    print(n);
    if (n == 4) { return null; }
    return n.string;
}
shared void run() {
    value data = Array({4,7});
    value result = data.collect<String?>(project);
    print("saved");
    print(result.first else "null");
    print(result.getFromLast(0) else "missing");
    for (item in result) { print(item else "null"); }
}
~~~

Expected stdout is `4, 7, saved, null, 7, null, 7` on separate lines.
Start at the M55 baseline. Accept direct calls, including an inferred closed
Result, and bound method references with an explicit closed Result on the
existing invariant `Array<E>` domain. The unary callback uses the existing
exact stream-element and callable representations for E and Result. Keep
the checked `[Result+]|[]` result. Empty Arrays return canonical empty and
perform zero callback invocations. A nonempty invocation makes one fresh
ordered snapshot. Preserve the identity of references returned by the
callback and distinguish an addressable null from a missing slot.

**Source and compiler handoff.** In the pinned `Array.ceylon`, Array inherits
`List.collect` from List. Upstream JVM `Array.java:2754` forwards to the List
implementation. Register the resolved List declaration on exact Array in
`VerifiedArray`, `VerifiedSequences` and `ScalarLowering` as appropriate.
The existing public Array gate and the internal native Array operations have
distinct purposes. Binding by method spelling would also accept unrelated
source declarations.

1. Trace the checked `List.ceylon:629–643` tree. The empty check dispatches
   to the backing Array. The nonempty branch creates one local List per call.
   Its size is initialized from the outer Array once. Its lastIndex getter
   delegates to the outer owner if demanded. Its guarded indexed getter
   invokes the captured callback on `outer.getElement(index)`. Bind the
   local object, outer receiver, index and callback by model identity.
   Preserve M55's chained comparison and conditional evaluation. Lower the
   selected checked bodies with private captures and source locations.
2. The original `Array(list)` reaches `Array.java:createArrayFromList`.
   For this local List the upstream constructor reads size, acquires one
   iterator, and calls next exactly size times for every reachable storage
   kind. The List's original iterator snapshots size, keeps its index, and
   evaluates `getElement(index++)` on the projected List. That List getter
   in turn calls the same private `List.getElement` body on the **input**
   Array via its `outer` reference. The first null assertion therefore
   encountered on an input null tests **E**; a subsequent null result from
   the callback tests **Result** on the projected List. Preserve both
   calls, their owners and their original assertions. The iterator's string
   member is outside the reachable constructor path.
3. In `ScalarIr` and `JavaEmitter.array`, extend the present stream-based
   constructor only as needed for this verified local List path. Keep the
   existing private reference storage. The original JVM chooses specialized
   storage from Result and uses generic storage when Result permits null.
   Pass the checked Result nullability through the generic call, bound
   method, local List, `Array<Result>` and `ArraySequence<Result>`. The
   existing backing Array has a separate input nullability bit. A Java
   projection loop would skip the original Ceylon owners. Preserve source
   mapping for executed statements and document the bounded native list
   copy and delegation in `IMPORTS.md`.

Verify both directions of nullability change, including a nullable Result
whose actual values all happen to be non-null. Inspect the backing flag in
the existing private-owner test for that case. Check a null first/last via
the original ArraySequence assertion and map reference values to existing
source objects. Observe receiver then callback factory once per direct
call, receiver once per bound method, and one callback per input in index
order before return. A factory still runs on empty input. A throwing
callback consumes only the expected prefix, propagates at the call and
prevents later effects. Include a collect-only demand probe for transitive
dependencies. Preserve the existing Array stream-constructor and iterator
behavior for all previously admitted inputs.

## M57 — original ArraySequence.collect and Empty.collect

Start from independently verified M56. Using the same `project` as above:

~~~ceylon
shared void run() {
    [Integer+] data = {4,7}.sequence();
    value saved = data.collect<String?>;
    [String?+] result = saved(project);
    print("saved");
    print(result.first else "null");
    print(result.last else "null");
}
~~~

Expected stdout is `4, 7, saved, null, 7` on separate lines. Support direct
and explicitly closed retained calls on the M55 materialized Sequential,
Sequence, Empty and explicit Sequence|Empty shapes. Admit an inferred
List result of a slice on that union only with M55's proof that the
expression already has the private sequence carrier. The checker
can resolve the same method via List, Sequence or Empty. Select the actual
runtime owner. For an ArraySequence call, execute the original
`ArraySequence.ceylon:95–97`: delegate to its backing Array, evaluate the
nonempty assertion once, then return the narrowed new sequence. The callback
may return null for every item and still satisfy this assertion. For Empty
execute `Empty.ceylon:180–181` and return the receiver itself. The bound
method on exact Empty has a callback taking Nothing; the argument expression
still runs at invocation. M51's `emptyPredicateType` and
`checkCallArgument` handle Boolean predicates only. Extend the bounded
Nothing-input adapter to the checked unary projection and its closed result
at this exact slot, retaining ordinary callable checks elsewhere.

Extend sequence slot registration, transitive body demand and bound-method
lowering in `ScalarLowering`. Carry the applied Result through the symbolic
delegate. Use the checked call-site result on return, preserving nonempty
on Sequence, exact Empty on Empty and the maybe-empty result on Sequential.
The separate `Sequence.collect` default has its own local List. No admitted
nonempty runtime owner inherits that default. A source-map/IR check should
establish execution of the ArraySequence override and M56's List body.
For the batch exit program, set `[Integer+] source = {0,4,7}.sequence();`,
take `value window = source[1:2];`, retain `window.collect<String?>` and
invoke it with `project`. Print `"saved"`, `result.defines(0)`,
`result[0] else "null"` and the elements twice (printing null as `"null"`).
The full oracle is `4, 7, saved, true, null, null, 7, null, 7`.
Check dynamic
dispatch through a maybe-empty static view, exact Empty identity and bound
receiver capture, including factory side effects. Test a plain source member
named collect independently of the language slot.

For both milestones, check the frontend rejects an incompatible callback and
assignment of a maybe-empty result to a nonempty type. Require a located
unsupported-JVM diagnostic and no published application for a well-typed
arbitrary List or Iterable receiver using collect. Maintain existing rejection
and transactional behavior for public Array operations outside the admitted
surface. Broader callable variance, general local objects, general List or
Iterable execution, source-defined sequence owners, specialized storage,
sorting, views and public lastIndex are separate decisions. No Ceylon
library source, public API, dependency or runtime packaging change is needed.

## Planning probes and validation

The staged M55 CLI ran on Windows with Temurin 25.0.4.1. The two examples
above passed the checker. M56's Array call inferred `[String?+]|[]`;
the retained M57 method inferred `[String?+](String?(Integer))`.
Compilation exited 1 at the M56 call (7:20) and M57 bound member (7:19),
and neither application was published. An inferred application on
`Integer?[]` checked as `[String+]|[]`, and `empty.collect<String>(label)`
as `[]` for `String label(Integer? n)`. A bound Array method also
typechecked. The exit program checked its measured window as `Integer[]`
and the projected result as `[String?+]|[]`. JVM lowering stopped at the
retained collect member (9:19) with exit 1. The maybe-empty stream control `input.map<String?>(project).sequence()`
compiled, launched and printed the full M56 oracle. These are baseline
results; neither proposed collect implementation has executed.

The checked-model probe resolved the Array and Sequential uses to
`List.collect`, the nonempty use to `Sequence.collect` and the Empty use to
`Empty.collect`, each rooted in `Iterable.collect`. It observed
`outer: List<Element>`, the local `List<Result>`, the two applied
constructors at List line 643 and the ArraySequence delegate resolving to
`List.collect`. Source inspection traced native delegation and copying at
upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`. The in-tree Array,
ArraySequence, List, Sequence, Sequential, Empty and Iterable files matched
that revision. An independent public-lastIndex probe passed the checker and
failed JVM lowering at 5:11. The sibling checkout supplied reference evidence
only. Probe files and the checked-model inspection are under the ignored
`build/m55-collect-planning/`; the lastIndex probe is under
`build/m55-next-planning/`. Reproduce the main examples from the project root:

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/typecheck.java --types build/m55-collect-planning/array.ceylon
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m55-collect-planning/array-out --entry run build/m55-collect-planning/array.ceylon
java --class-path 'cli/build/parser/lib/*' cli/typecheck.java --types build/m55-collect-planning/window.ceylon
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m55-collect-planning/window-out --entry run build/m55-collect-planning/window.ceylon
~~~

Extend `StreamProtocolTest`, `StreamCompilerTest` and the shared
`programs/streams` oracle. Exercise the existing real CLI class-directory,
JAR and explicitly linked launches. Combine compatible cases and reuse
the callback failure harness. M55 took 471.0904777 seconds for 411 fresh
tests, leaving about 129 seconds of its 600-second budget. Planning used
only focused CLI and model probes. At each milestone freeze code, build and
fixtures, time the single applicable offline completion command through exit,
and record environment, result, totals, elapsed time, provenance and coverage.
Independent review must approve matching inputs and confirm fresh execution
below the budget before closure. Commit each verified
milestone locally, then reassess broader stream projection and sequence views
after M57. [Development validation](../docs/usage/development-feedback.md)
