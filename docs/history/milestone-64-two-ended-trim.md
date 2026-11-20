# M64 — two-ended eager trim

## 2026-11-20 implementation

M64 starts at closed M63 `6144b8ccbc747cbf00ec0bb6f9f627f53eea1606`
under the [approved batch](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m64--two-ended-eager-trim).

The original Sequential wrapper reuses M63's distinct List super
binding and virtual sequence dispatch. The verified List body
computes the upper index from the positive owned size and runs the
original ranges in both directions. Each loop has its own exhaustion
flag. A checked break records its index before suppressing that
loop's else return. The original bounded range still verifies the
present-value predicate and skips nulls before the callback.

Exhausting either loop returns canonical Empty. A successful pair
of scans calls the original virtual span with the saved endpoints in
their original order. The following sequence call dispatches on the
materialized ArraySequence or Empty. Exact Empty uses its original
refinement and the existing Nothing predicate adapter. M64 adds
three executed original bodies and zero native adaptations.
[Source provenance](../../IMPORTS.md#m64-original-two-ended-sequence-trim)

## 2026-11-20 M65 sort reassessment

The checked ArraySequence.sort body contains a sole nonempty
assertion over `array.sort(comparing)` and returns the asserted
sequence. The Empty refinement returns itself. The separate
Sequence default constructs and mutates an Array, while either
existing physical owner can supply its own refinement through the
shared slot. The existing materialized-receiver proof remains
sufficient for this dispatch.

The pinned JVM Array.sort returns canonical Empty for an empty
array. Otherwise it clones the Array, sorts the clone in place, and
wraps it in ArraySequence. Its adapter maps the original larger and
smaller singleton identities to positive and negative comparator
signs, with equal mapped to zero. The Fenix Object[] backing
can use a stable JDK reference-array sort on the clone, with the
existing nullability flag copied along with the elements. Failure
can propagate before wrapping, with the original backing array
still isolated from the sort.

M65 needs to verify the native Array descriptor, checked binary
Comparison callback and original ArraySequence and Empty bodies.
The existing native Array method bridge and binary callable transport
can carry the comparator. Type selection must include the demanded
original Comparison singletons. Exact Empty needs the checked binary
Nothing-input comparator form at direct and retained call sites.
Public Array mutation and general Iterable sorting stay outside the
approved scope. This reassessment comes from the pinned source and
current carrier layout. Sort execution remains M65 evidence.

## 2026-11-20 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 in 1 minute 28 seconds with
23 checker, 24 JVM and one real CLI test passing. The checker verifies
the original List super call, both ranges, the applied present
predicate and exact Empty. The JVM checks two distinct loop targets,
the assignments before each break, the original exhaustion returns
and the wrapper's virtual sequence call.

The shared fixture retains `4, null, 7` and replays the saved result
without another scan. It exercises direct and retained calls,
predicate order, a single survivor visited twice, singleton, no
matching trims, and exhaustion in each direction. The crossing
predicate selects the original descending span `9, 7, null, 4`.
Reflection checks canonical Empty after each exhausted scan and on
the Empty refinement. The failure harness throws in the second
scan after the first survivor was found. Incompatible predicates,
arbitrary Lists and a source literal range with loop else get
located diagnostics before publication.

The isolated staged native-Array program printed `4, -1, 7, true`
on separate lines. Its source map shows the Sequential wrapper with
the physical identity sequence refinements supplying materialization.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m64/trim-app --entry run build/m64/trim.ceylon
java --limit-modules java.base -cp build/m64/trim-app/classes org.eclipse.ceylon.fenix.generated.Program
~~~

Both boxed-runtime launches matched all 1,659 shared stdout lines,
exited 0 and had empty stderr. Their script and streams are under
`build/m64/linked*`. Nine Ceylon inputs match the pinned upstream
blobs. The sibling checkout supplied the comparison hashes and
the M65 native reference source. Validation and launches used
bundled sources and explicit local dependencies.

## 2026-11-20 frozen candidate and completion

The fresh offline wrapper exited 0 in **454.9340809 seconds** with
**423 tests** and zero failures, errors or skips. The 501 frozen inputs
matched before and after. Manifest SHA-256
`5a87a356f9eaf43bf6ca6ea237257c5c07d479dc765b04481f2102687b05ffbf`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m64-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED** with no findings. The independent Sol reviewer matched
all 501 frozen inputs and reconciled the 423 fresh passing tests.
The review also verified all nine pinned Ceylon blobs and both
1,659-line explicitly linked launch oracles.

A separate class-directory and JAR probe matched all 23 output lines
with empty stderr. It verified the exact order of six predicate
calls, crossed endpoints producing `9, 7, null, 4` with preserved
endpoint identities, typed Empty transport with receiver and
predicate-factory staging, and nested loop break, continue and
exhaustion. The sources, scripts and launch streams are under
`build/m64-review/`.

## 2026-11-20 milestone closure

The user approved one local commit per independently verified
milestone in the batch. M64 is closed within the approved two-ended
trim scope. The closure check matched all 501 live and staged code,
build, test and fixture inputs to the reviewed manifest, including
the input inventory. The staged paths and verification are under
`build/m64/closure/`.

[Independent review](#2026-11-20-independent-review-round-1) ·
[Offline completion](development-feedback.md#2026-11-20-m64-offline-completion)
