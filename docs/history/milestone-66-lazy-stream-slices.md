# M66 — original lazy take and skip

## 2026-11-20 implementation

M66 starts at closed M65 `39110460019a220ba5c8b9cdc979d4829fbf2c9d`
under the [approved batch](../../specs/jvm-sequence-views-range-tuple-proposal.md).

The checked Sequence and Sequential contracts and ArraySequence owner
inherit the two original Iterable slots. Empty supplies its two original
self-returning overrides. Slot selection covers exact Empty and immutable
sequence receivers, bound methods and an already admitted exact Iterable
application. The Empty overrides use the common physical Iterable slot
and recover Empty for the caller's precise checked result.

Positive `take` and `skip` capture the source and count. Each wrapper
opens a fresh cursor on request. The original `skip` loop advances the
upstream cursor at opening time, stops on the first Finished and returns
the same cursor. The original `take` cursor checks its incremented count
before pulling. Its `first` delegates directly to the source's virtual
getter. Nonpositive `skip` returns the original receiver. Nonpositive
`take` returns the canonical Empty used for the pinned empty stream
literal. The checker types that literal as `Iterable<Nothing,Null>`.
The legacy JVM lowering confirms the singleton choice.

A nullable sequence literal can retain the checker type `Integer|null`
in a call result while its inferred binding uses `Integer|Null`.
Transport compares the existing normalized stream element types for
unprojected applications with the same Absent argument. The expanded
representations share the same admitted JVM element carrier.

An inherited call through an existing typed Iterable can dispatch on an
existing source producer. The timing fixture uses that path for an
observable cursor and for an existing source `first` refinement. There
is no receiver-origin analysis. Exact calls on custom producers,
custom take/skip refinements and the separately native public Array
operations remain outside this milestone. The original wrapper and
cursor string getters remain outside the executable string surface.

This adds eight executed original bodies and zero native or Ceylon source
adaptations. [Provenance](../../IMPORTS.md#m66-original-lazy-stream-limits-and-skips)

## 2026-11-20 focused evidence

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --tests '*StreamCompilerTest.unsupportedPositionQueriesAndChainedComparisonsPublishNoApplication' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in 80.4309103 seconds. It passed 25 checker tests,
two JVM tests and one real CLI test. The shared fixture's class-directory
and executable JAR launches matched the 1,754-line oracle.

The original approved nullable sequence traverses twice as null, 3.
The shared executable fixture verifies creation without upstream open or
pull, skip's pull during cursor creation, take's cutoff after its
requested elements, fresh independent cursors, early upstream Finished
and continued access to the same exhausted cursor. It covers the
virtual `first` shortcut and result transport across typed parameters,
returns and retained calls. Reflection checks canonical Empty and
original receiver identities across exact and widened slots, including
zero, signed extremes and positive counts. The checker verifies the
selected slots and precise logical results. Rejection probes verify
source-level diagnostics and no publication for unadmitted receivers
and refinements.

`python build/m66/provenance.py` compared the seven relevant upstream
Git blobs with both the bootstrap files and staged typechecker JAR entries.
All matched. The pinned legacy compiler snippets were read only as
provenance for the empty-literal identity. The build and launches used
bundled sources and JDK 25. The comparison, source hashes, focused XML
and wrapper log are under `build/m66/`.

## 2026-11-20 frozen candidate and completion

The fresh offline wrapper exited 0 in **448.7259155 seconds** with
**426 tests** and zero failures, errors or skips. The
504 frozen inputs matched before and after.
Manifest SHA-256 `b03fd86456c84cdf145f399c42ba2f348d208c331baab4a5350305238a914ce6`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m66-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED** with no findings. The independent Sol reviewer matched all
504 frozen inputs and reconciled the 426 passing test records. The reviewer
checked the pinned Iterable and Empty paths and ran an independent
class-directory and JAR probe with matching output and empty stderr.
The short upstream cursor returned Finished on its second and third pulls.
Further take calls returned Finished with no upstream call after the cutoff.
Reflection verified that positive skip returned the exact upstream cursor
and that a count of `Long.MIN_VALUE` returned the source receiver.

The probe exercised retained take on a nonempty input and traversed an
inferred nullable reference result. Separate skip-only and take-only
programs produced the expected outputs. A public Array widening attempt
failed with a located diagnostic before publication.
Probe sources and applications are under `build/m66/review/`.

## 2026-11-20 milestone closure

M66 is closed within the approved scope. The user authorized one local
commit per independently verified milestone. The closure check matched
all 504 live and staged code, build, test and fixture inputs and their
inventory to the reviewed manifest. Staged paths and verification are
under `build/m66/closure/`.
