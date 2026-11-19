# Approved M50–M51 batch — index and filter immutable sequences

Planning baseline is M49 at `e1d67a9183ddc5760a211cd385eb5f88ac7078ba`.
The user approved the batch on 2026-11-19. Its exit example takes a finite Ceylon stream,
calls the original eager predicate algorithm, and reads the resulting snapshot
both by index and by iteration in an ordinary JVM application.

## Goal and roadmap

The project aims to run original Ceylon programs and the original
`ceylon.language` implementation on JDK 25 with ordinary JARs, class
directories and explicit local inputs. Track original bodies executed,
justified native adaptations, public contracts exercised and remaining
dependencies separately. The [M49 record](../docs/history/milestone-49-iterable-sequence.md)
already demonstrates finite materialization, canonical empty ownership and
replay. The next stage makes those results useful for lookup and selection.
After this batch, reassess sequence slicing and transformations that change
element type. Their exit evidence would be original refinements operating
through widened views with the correct result shape, element identity and
callback order. Broader collection interfaces and independent library
packaging remain separate roadmap decisions.

| Candidate at M49 | Dependencies and cost | Decision |
| --- | --- | --- |
| Immutable sequence indexing | The checker understands Correspondence reads and refines constant tuple indices. Its 32-bit literal parser fails on valid Integer keys. Both runtime owners already implement `getFromFirst`. Small lowering change plus a checker correctness fix. | M50 delivers `xs[i]` and the original `List.get` through the same checked sequence surface. |
| Eager predicate selection | Original `Iterable.select` calls virtual `filter`, then virtual `sequence`. ArraySequence inherits it and Empty overrides it. Existing lazy, materialization and replay machinery covers the main path. Symbolic element nullability and retained dispatch need targeted work. | M51 delivers a useful stream algorithm whose result M50 can inspect. |
| Sequence slicing | Empty has four trivial refinements. ArraySequence checks bounds and delegates to backing Array range syntax. `spanFrom` and `spanTo` can return the receiver itself. `span` handles reversed ranges and depends on original `Sequence.lastIndex => size-1`. The upstream native Array span clamps, copies and may reverse. Its one-ended delegates pass through that algorithm. `measure` uses signed addition in both the Ceylon guard and native end calculation. | Defer. Start a future investigation with one-ended sequence slices, receiver/empty identity and extreme bounds. Public Array slices need separate evidence. |
| Eager projection or sort | `Iterable.collect` calls `map(...).sequence()` with a new Result; ArraySequence calls `array.collect` and asserts a nonempty result. The Array receiver and its applied Result need tracing. `sort` also depends on Array's native comparator-driven sort and nonempty refinements. | Defer until tests establish the concrete targets, nullability, assertions and native requirements. |

For slicing, `Array.spanTo(-1)` reaches native `span(0,-1)`, swaps endpoints
then clips, potentially returning element zero. Original
`ArraySequence.spanTo(-1)` returns canonical empty. Also
`from + length` can overflow even with a small sequence and a valid
positive length. A future slice spec must distinguish the public sequence
guards and reachable private native calls before selecting a bounds policy.
[Source checks and executable controls](../docs/history/jvm-indexed-selection-investigation.md)

## M50 — read an immutable sequence by Integer index

~~~ceylon
Integer read([Integer+] xs) => xs[0];
Integer? at(Integer[] xs, Integer i) => xs[i];
shared void run() {
    [Integer+] saved = {4,7}.sequence();
    print(read(saved));
    print(at(saved,1) else -1);
    print(at(saved,-1) else -1);
    print(at([],0) else -1);
    value lookup = saved.get;
    print(lookup(1) else -1);
}
~~~

Expected stdout is `4\n7\n-1\n-1\n7\n`. Admit a read-only
`Tree.IndexExpression` with one `Tree.Element` on the existing checked
`Sequential<E>`, `Sequence<E>` and `Empty` shapes (including M49's equivalent
aliases/union). Accept the M49 closed element domain. The key has checked
type Integer. An ordinary dynamic read yields `Element?`; `xs[0]` on
`[E+]` has the checker's more precise element type. A known empty receiver
and negative literal indices may have static result Null.

Select the original non-default `List.get(Integer) => getFromFirst(index)`.
Expose direct and retained `get` on these sequence shapes, preserving its
declared optional result. Evaluate receiver and key once, in source order,
including when the checked result is always null. Dispatch lookup to the
selected ArraySequence or Empty `getFromFirst`. Both already execute in M48.
Retain the native check on the full-width Integer before narrowing to a
Java array offset. Preserve null payloads, source-object reference identity,
and the null result for an absent index. A bracket read can reuse the same
delegate and adapt the result to the checker's proven type. A read opens
no iterator.

Repair element-literal refinement in `ExpressionVisitor.refineTypeForTupleElement`.
Use the normalized spelling from `LiteralVisitor` and handle signed decimal
and the supported hexadecimal/binary Integer literals consistently with
existing scalar rules. Compare positions without truncation. Preserve fixed
tuple and nonempty first-element precision and the possibly missing element
for an unbounded tail. Keep normal diagnostics for invalid literal forms
and existing backend range failures. A formerly valid 64-bit key must not
raise an internal checker error. Fixed-tuple precision can be tested using
the checker alone.

Exercise static nonempty zero, a dynamic key, a stored null between values,
the exact empty singleton, negative and wide keys (direct literal and local),
and an externally visible trace of receiver/key evaluation. Include
`4294967296`, which would alias zero after an early int cast. Test a
retained lookup on a marked receiver and direct `.get(i)` as well as
brackets. Check runtime reference identity for a stored source object.
Preserve source positions and output publication behavior. A stream-only
receiver or incompatible key receives a checker diagnostic. A well-typed
range expression or unsupported receiver remains a located codegen
diagnostic if it reaches the backend. Indexed writes, first-class general
List/Correspondence, raw Array/String/Java indexing and fixed-tuple JVM
execution are outside M50.

## M51 — execute the original eager Iterable.select

~~~ceylon
Boolean keep(Integer n) {
    print(n);
    return n > 1;
}
shared void run() {
    {Integer+} xs = {1,3,2};
    Integer[] saved = xs.select(keep);
    print("saved");
    print(saved[1] else -1);
    for (x in saved) { print(x); }
}
~~~

Expected stdout is `1\n3\n2\nsaved\n2\n3\n2\n`. Admit the checked
`Element[] select(Boolean selecting(Element))` on already executable
source stream producers with either absence mode, listed streams, admitted
lazy results, and the two concrete sequence results. Even a nonempty input
can produce empty. The empty refinement has its own exact `[]` result.
Use the existing exact unary predicate/element contract, including nullable
elements. Raw native Array and widening it into an Iterable argument remain
outside this batch.

Select and execute the pinned `Iterable.select => filter(selecting).sequence()`
and `Empty.select => this`. The ArraySequence target inherits the Iterable
body. Demand the existing filter and sequence slots and their runtime
targets on the receivers at those call sites. An inherited call must honor
a source refinement of filter, and call sequence on the stream that filter
actually returns. An exact source refinement of select must dispatch through
an Iterable parameter, including via a retained method. A same-named user
method keeps its own identity. Retaining the method captures its receiver
once. Each invocation evaluates its callback argument and performs the eager
operation afresh.

The result of filter has absence mode Null regardless of the source's
absence mode. Preserve the applied element-nullability fact when the
selected generic body calls M49's sequence slot. In particular, a nullable
value retained by the predicate is one element. Reading its `first` through
the original ArraySequence body must satisfy the existing assertion.
Select with an all-false predicate must succeed on a nonempty source.
An empty receiver returns the canonical empty object and evaluates the
callback argument without invoking it. Keep the existing constraints on
unrelated nonempty-receiver operations.

Extend the existing pull/exception probes for a finite marked producer.
With the inherited filter and sequence, observe one source iterator
acquisition, N+1 pulls and N predicate calls in source order, all before
the caller sees the result. Two passes and subsequent indexing preserve
order without additional effects. Exercise null, source-object identity,
all-rejected and already-empty inputs; compare canonical empty identity.
A throwing predicate or producer propagates at the offending call and
prevents later effects. Require the checker to reject assigning a general
`select` result to `[E+]`. Keep other eager algorithms, generalized
callback variance, widened element types, new runtime owners and library
packaging outside this batch.

## Implementation, review and completion

1. Start M50 at the closed M49 revision. Extend the analyzer's existing
   index refinement and checker tests before lowering. In
   `VerifiedSequences` select the checked List member. In
   `ScalarLowering` teach demand discovery about index syntax, validate
   the semantic receiver shape and the `Tree.Element` node, register the
   List-only delegate and demand its virtual callee. Current sequence slots
   mainly map refinements to Iterable. Keep List.get's own checked identity.
   Use existing expression regions, member calls and carrier conversions.
   Check the generated call and original source map alongside the oracle.
2. Start M51 at independently closed M50. Extend `VerifiedStreamUnit` and
   `VerifiedSequences` with the two checked select bodies. In `ScalarLowering`
   trace transitive demand, virtual slots, bound methods, the
   `checkStreamSlotReceiver` guard and M49's hidden sequence-nullability
   argument. Exercise the symbolic/internal call before accepting the
   end-to-end run. Probe a program that only calls select on its input,
   so user-written calls to filter or sequence cannot mask missing demand.
   Retain source mapping and byte pins. Record executed original bodies
   and any native changes separately in provenance.
3. Extend `StreamProtocolTest`, `StreamCompilerTest` and the existing
   `programs/streams` shared oracle. Reuse `CompileCommandTest`'s real
   class-directory/JAR and linked-runtime processes. Combine compatible
   successes; keep independent diagnostics and thrown failures observable.
   Run focused tests during edits. Freeze code, build inputs and fixtures
   for each milestone and follow the [development guide](../docs/usage/development-feedback.md).

Time this completion command for source-only compiler changes.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

If production build or generator wiring changes generated/compiler/distribution
outputs, choose the guide's clean offline command instead. Time one full
wrapper per frozen candidate. All participating tests must run freshly and
finish in less than 600 seconds. M49 passed 399 tests in 430.2030595 seconds;
M47 took 552.7051654 seconds. Preserve coverage and record command,
environment, elapsed time, exit, totals and coverage changes in the
[feedback history](../docs/history/development-feedback.md). Keep a frozen
manifest for independent review. If verification misses the budget,
diagnose the measured cost and leave the milestone open.

Batch approval authorizes implementation, independent review, fixes and
one local commit per successful milestone. Before M51, confirm M50's
verified baseline and the selected dependency route. At M51 closure record
observed source retention, dispatch, timing and any open decisions, then
reassess slices or eager projection. Any change to the original public
library API, external runtime policy or batch outcome needs a separate
decision.
