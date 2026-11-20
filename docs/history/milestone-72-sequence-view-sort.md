# M72 original Sequence sort on views

M72 starts at closed M71 `c71757f50b83b51765bf804692123376693b90c4`
under the [approved batch](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review).

Subsequence and Reverse inherit the checked original Sequence.sort body.
Its `Array(this)` uses the receiver's actual element nullability and the
pinned native List path. It reads size once, creates one iterator and
pulls exactly that many elements in view order. The original call to native
`sortInPlace` runs after the copy is populated, then the original
return wraps the same Array in ArraySequence. The JVM uses boxed reference
storage and shares the M65 stable comparator bridge. ArraySequence copies
its backing array through its distinct original refinement, and Empty
continues to return itself.

The sort slot is available on the common sequential carrier. The existing
view-use proof accepts it as a consumer, follows `sequence()` through
direct typed helpers and still rejects unsupported uses of the physical
view. Public Array sort and mutation and sort on general Iterable or List
remain outside the supported domain.

Twelve original Ceylon inputs match the pinned upstream Git blobs,
bootstrap resources and staged typechecker JAR. The original native Array
reference and its hash are archived separately. Validation and launches
used bundled sources and explicit local runtime inputs. The sibling
checkout supplied Git blobs for the provenance comparison.
[Source provenance](../../IMPORTS.md#m72-original-sequence-sort-on-views)

## 2026-11-20 focused evidence

The focused StreamProtocolTest passed. The StreamCompilerTest and CLI
family run identified an existing source-map assertion that had required
the Sequence default to be absent. The updated assertion distinguishes
the default, ArraySequence and Empty bodies and their common slot.
The follow-up command exited 0 in 19.3074321 seconds.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.originalViewSortPreservesStableTiesAndOwnerAfterFailure' --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --offline --console=plain --parallel --max-workers=2
~~~

The sorting witness verifies stable order for distinguishable tied
references, identity of the sorted elements and unchanged view and owner
after an eager comparator failure. Direct invocation evaluates the receiver
and callback factory before comparison. Retaining the member evaluates the
receiver once and defers comparison until invocation. A nullable view sorts
through a direct Iterable helper that calls `sequence().sort`. A reflective
probe checks that copying a nonnullable physical view preserves the owner's
nullability even when the helper's static element type is nullable.
The source map includes the original Sequence method, constructor call,
native mutation call and return, and the two native Array declaration
sites. Generated Java confirms the sized constructor, private in-place
bridge, reuse of the fresh Array and distinct physical refinements.

## 2026-11-20 sequence view stage exit

The [stage exit fixture](../../jvm/src/test/resources/programs/streams/view-stage-exit.ceylon)
launches under `--limit-modules java.base` from an embedded runtime class
directory, an embedded executable JAR, a class directory linked to an
explicit local boxed-runtime JAR, and an application JAR linked to the same
runtime. Each invocation exited 0, produced empty stderr and matched the
[27-line oracle](../../jvm/src/test/resources/programs/streams/view-stage-exit.txt).

The output shows the trimmed view, eager projection callbacks, the
ascending sort of the reversed projection, the unchanged view and owner,
and the out-of-window `tail[6..7]` probe. The Subsequence span chooses its
branch before translating and clamping the endpoints. The translated span
is descending and returns 8, 0.

~~~powershell
pwsh -NoProfile -File build/m72/stage-exit.ps1
~~~

The standalone launches, their stdout and stderr, generated Java and maps,
provenance comparison and focused logs are under `build/m72/`. The
maintained CLI test exercises all four launch modes as well.
`build/m72/audit-stage.py` checks the generated copy and sort paths and
their source locations in both applications.

## 2026-11-20 frozen candidate and completion

The fresh offline wrapper exited 0 in **458.3055174 seconds**.
All **437 tests** passed with zero failures, errors or skips. The
507 frozen inputs matched before and after, with manifest SHA-256
`517d75328bed3f3aa058ca9ae448aae7c04d6931544aacd20e9a6ac5c4ecde26`.
The candidate awaits independent review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m72-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED** with no findings. The independent Sol reviewer matched all
507 frozen inputs and reconciled the 437 fresh passing tests. All twelve
original Ceylon blobs matched the pinned upstream revision, and the
native Array reference matched its recorded hash.

The reviewer independently built and ran the stage exit in all four launch
modes. Each launch matched the 27-line oracle with empty stderr.
A probe verified that the private List path reads size once and takes one
iterator, then pulls exactly that many elements before the first comparison.
The probe checked stable reference ordering and replay after success and
comparator failure. A separate retained call through Iterable.sequence()
covered a nullable Subsequence and Empty. Seven negative cases checked
located diagnostics and no application publication for unsupported sort
receivers and a view escaping through a typed helper.
Review scripts, sources and applications are under `build/m72-review/`.

## 2026-11-20 milestone closure

M72 is closed within the approved scope. The user authorized one local
commit per independently reviewed milestone. Closure matched the live and
staged inventory and bytes of all 507 reviewed code, build, test and fixture
inputs. Verification is under `build/m72/closure/`.

## 2026-11-20 Range checkpoint

Reassessed M73–M75 on closed M72 at
`a83d04dd2bc04992c4d6fc400ae151389f9a4511`. The staged CLI typechecked saved
Span and Measure, exact Range narrowing and Range indexing and slicing.
Compilation rejected `RangeOp` and `SegmentOp` before publication.
The direct literal `3..1` loop compiled and printed 3, 2, 1.
The oversized direct literal-loop control still rejected a distance above
Long.MAX_VALUE. Probe commands and outputs are in
`build/m72-range-checkpoint/`. No completion suite was run for this checkpoint.

The local boxed runtime confirmed that successor and predecessor wrap,
offset and neighbour throw on overflow, offsetSign compares across signed
extremes, and magnitude at Integer minimum stays Integer minimum. Keep
those operation-specific rules in the original Span and Measure bodies.
For example, the first pull from `min..max` calls offset before returning,
while `max:2` can wrap during Measure traversal and
throw separately when computing last. These range outcomes are source-derived
oracles for M73–M74.

Proceed within the approved scope. M73 admits the exact integer Range
carrier through bounded typed helpers, reads and traversal. M74 adds the
exact Range-or-Empty result and uses the existing canonical Empty. Preserve
the direct literal-loop path. M75 must distinguish possible Range-backed
results from existing array-backed views. Original Span and Measure can
return another range or a reversed range through a sequence-typed slice.
Track those results through admitted uses and keep unsupported escapes
located before publication. Before sort or collect can materialize a
Range-backed view, its native sized Array bridge must check the original
32-bit length conversion before allocation or traversal. The staged
checkpoint found a bounded route with no library API change. Recheck
Tuple after M75 as approved.
