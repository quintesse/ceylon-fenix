# M68: original Subsequence navigation

M68 starts at closed M67 `76071081a3ea2fee14e7d2f99023d9b3b3ac6154`
under the [approved batch and owner checkpoint](../../specs/jvm-sequence-views-range-tuple-proposal.md).

The JVM compiler selects the original Subsequence `span` and `sublist`
refinements by checked declaration. Original Sequence defaults handle
one-ended spans, measures and the sublist wrappers. The existing
Sequential window and trim bodies invoke the slice slots virtually.
List queries and searches use the existing checked reads. Two original
Integer bodies and four checked named calls supply the bounds logic.

A Subsequence produced in this milestone captures an ArraySequence.
Its spans delegate to that ArraySequence and can return an ArraySequence
or canonical Empty. The original arithmetic can select values outside the
visible view when clamping crosses the endpoints. For example, in
`{9,0,4,0,8}.sequence().rest.exceptLast`, `[3..4]` and `[3:2]` both produce
`8, 0`. The original `sublist(3,4)` produces Empty.

Sublist calls on either owner can produce fresh views, so the use proof
checks their results through aliases, type tests and direct typed helper
calls. A retained sublist method can produce a view through an indirect
call, so this scope rejects those references. Retained span, window,
search and trim calls can capture a view directly. Sort is still guarded
by the proof and limited to materialized results.

The provenance comparison used pinned upstream Git blobs solely as reference
data. The build and launches used the bundled resources. Ten compared Ceylon
resources were identical to their staged typechecker JAR entries and upstream
blobs. The comparison is in `build/m68/upstream-provenance.tsv`.
[Source provenance](../../IMPORTS.md#m68-original-subsequence-navigation)

## 2026-11-20 focused evidence

~~~powershell
.\gradlew.bat :typechecker:test --rerun --tests '*StreamProtocolTest' :jvm:test --rerun --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --tests '*StreamCompilerTest.unsupportedSubsequenceUsesPublishNoApplication' :cli:test --rerun --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in 75.9920527 seconds. It ran 27 checker tests, two JVM
tests and one CLI test, all passing. The class-directory and executable JAR
launches matched the 1,919-line shared oracle. Descending spans include an
asymmetric view. The oracle also covers the inherited one-ended and measured
slices, window and trim dispatch, nullable directional searches, replay of
lazy indexes, effect order for bounds and predicates, retained methods,
reference identity and sort on a materialized view span. JVM reflection
confirms original-owner capture for sublists cut from both physical owners,
canonical Empty identity for invalid bounds, and identity through `sequence()`.
The rejection batch covers 16 inputs, including sort after direct sublist,
through a typed relay and through a retained method reference. It verifies
located diagnostics and no published application.

During focused verification, the first fixture used the nullable sequence
printer with exact non-null Integer views and hit the existing exact-element
transport requirement. The fixture now uses helpers with matching element
types. A second run exposed assertions for declaration lines where the
source map records body positions. The passing run checks those body lines.
The focused wrapper log, timing, source map and XML are under `build/m68/`.

## 2026-11-20 frozen candidate and completion

The fresh offline wrapper exited 0 in **446.9158473 seconds**.
All **429 tests** passed with zero failures, errors or skips. The
505 frozen inputs matched before and after, with manifest SHA-256
`f1c9983047899e259e5fbed6e1f1e457723199bd09a2d2ec22a8e6458801d4c1`.
The candidate awaits independent review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m68-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED.** The reviewer matched all 505 frozen inputs and all 429
passing test records and independently confirmed the ten upstream and
staged source blobs. A 202-line oracle covered 58 signed-bound operations,
including wraparound and clamping against the captured owner. A separate
27-line composition exercised retained `spanFrom`, `trimTrailing` and
`defines` alongside existing materialized sort, collect and slices.
Exact and widened Empty calls preserved argument evaluation order.

A typed sublist relay through an implicit else guard reached the sort
boundary at 9:22. Compilation exited 1 with a located unsupported-use
diagnostic and published no application. The independent probes are
under `build/m68-review/round-1/`.

## 2026-11-20 milestone closure

M68 is closed within the approved scope. The user authorized one local
commit per independently reviewed milestone. Closure matched the live
and staged inventory and bytes of all 505 reviewed code, build, test
and fixture inputs. Verification is under `build/m68/closure/`.
