# M175: Character across the mixed runtime and iterator boundary

Approved on 2026-11-24 against M174 (`07a9ce0`). Build the whole pinned native
`ceylon.language.Character` and its real ordering/enumeration dependencies,
then pass supplementary Unicode code points through independently compiled
Ceylon and Java callers. This closes a required operand of the R4
String/Character/List witness and exercises generic refinement and bridges
where original Java consumes compiler-generated declarations.

## Why this boundary

M174's isolated product has 50 classes and 12 resources and executes original
Boolean cases and native iterator helpers. Its nominal descriptor supports
Character's closed self descriptor. M174 validated 669 fresh tests in
556.427 seconds. [Closure evidence](../docs/history/milestone-174-nominal-descriptors.md)

Fresh isolated JDK 25 javac trials used the verified M174 JAR, 64 upstream
metadata sources, and empty source and module search paths. Character.java
produced 21 diagnostics, identifying the nongeneric Comparable projection,
ordinal/enumerable interfaces and companion types, a final annotation and
two Util operations. Callable.java alone still needed Sequential in four
signatures. Compiling Callable, AbstractCallable, Tuple and arrayToTuple
together produced 355 diagnostics including descriptor union/tuple and
serialization/metamodel dependencies. String alone produced 598. Counts
belong to the stated input sets, and do not estimate implementation cost.
The current nominal descriptor cannot answer arbitrary subtype queries.

A second scratch trial compiled the byte-identical full Character.java
against the M174 JAR, hand-prepared executable protocol/default projections,
the final annotation projection and the two original Util methods. A separate
Java consumer under java.base observed code point 128512, offset -1, correct
supplementary text, shared smaller identity, equal independent boxes, the
Character descriptor and lower-bound overflow. This verifies Java linkage
and native execution. Generating those projections from checked Ceylon
sources and executing the Ceylon caller are M175 deliverables.
The scratch inputs and observer are under `build/post174-86d3121c/`.

## Implementation handoff and exit

1. Trace the upstream Character source, Comparable, Ordinal, Enumerable and
   refinements into typed JVM signatures. Use the actual Ceylon default bodies
   wherever the shared protocol supplies them. Generate real companions for
   required calls, or document a minimal native infrastructure adaptation if
   the Fenix representation avoids a companion. An empty helper or fabricated
   semantic body cannot discharge a dependency. Preserve the public Ceylon
   declarations and native implementation. Include the real annotation and
   two native utility operations with provenance for extracted source.
2. Build a compatible new mixed product using the trusted selector, ordinary
   javac, verified local runtime input and nominal descriptor from M174.
   Compare generic signatures, erased bridges and ordering calls against
   actual native consumers. Legacy binary layout is optional; the existing
   ordering, environment, Boolean and iterator witnesses must still pass.
3. Lower Character literals as code points, and box/unbox at the actual ABI.
   Compile a Ceylon producer/consumer across the published iterator boundary.
   Send U+1F600 followed by null and the canonical Finished sentinel through
   it. Have a separately compiled Java observer verify integer value 128512,
   a two-code-unit Java string, equals/hash across distinct boxes, class
   identity in the descriptor and stable exhaustion. Exercise comparison
   through the generic Comparable interface and neighbour/offset through
   Enumerable. Exercise at least one original generic default on a source
   refinement without Character's native override masking the call. Inspect
   the runtime origins, bridges, and the 32-bit scalar versus boxed transport.
4. Check the original OverflowException on stepping beyond U+10FFFF and
   below zero. Reject an incompatible element/refinement, missing helper or
   tampered runtime while preserving existing outputs. Retain previous
   product checks, reconcile added/changed classes/resources and source
   digests, and keep explicit omissions including String and full collections.
   Run the clean offline suite under 630 seconds on frozen inputs and replay
   from an isolated source copy with no sibling checkout. Independent review
   and local milestone commit follow the existing workflow.

Effort high, confidence moderate. The first checkpoint is an isolated ABI
trial with the real Character source and a separate consumer. Resolve the
self-type/erasure and compatibility implications before extending emission.
If the shared ABI requires broader redesign, record the first incompatible
call and return for a scope decision.

## Following batch decision

Probe the actual List/Sequential/Empty/Callable/Tuple closure after this
milestone. Compare checked declaration edges, native javac edges, descriptor
construction and runtime class loading. Use emptyOrSingleton(null) and a
nonempty Tuple as the next candidate execution, then add captured Callable
and text/List interaction as their complete dependencies allow. Decide the
next batch from the measured cycle. Reification, explicit local model
registration, serialization dependencies and the full inventory remain R4
obligations wherever the complete build or witness requires them.

## Implemented binding

The `--character` runtime keeps the full pinned native implementation and
generates the Comparable, Ordinal and Enumerable signatures from checked
declarations. The Comparable erasure stays compatible with earlier callers.
Generated companions execute the checked defaults and satisfy the unchanged
native mixin accessor signatures. The final annotation comes from the pinned
annotation declaration. The two used Util methods retain their original
bodies in a small extraction.

Fenix lowers admitted Character literal and scalar transfers to JVM `int`.
The nullable and iterator crossings use the runtime Character wrapper. The
separate Ceylon application and Java observer exercise generic dispatch and
defaults, with original OverflowException at both code-point bounds.
[Implementation and validation](../docs/history/milestone-175-character.md)
