# M63 — one-sided eager trim

## 2026-11-20 implementation

M63 starts at closed M62 `197bac3aab0e3920affd65bc70f5aef281da4709`
under the [approved batch](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m63--one-sided-eager-trim).

The original Sequential wrappers call the checked List bodies through
a distinct private binding on the shared materialized carrier. This
implements the explicit source super call. The List bodies derive
`end = size-1` under the original positive-size guard, then lower
their verified ranges as finite inclusive Integer spans. Each loop
reads through virtual getFromFirst and evaluates the negated predicate
after the presence test. It returns the original virtual span at the
first survivor or canonical Empty after traversal.

The wrapper calls virtual sequence on the materialized List result.
An ArraySequence span retains its copied elements and nullability.
The all-trimmed path dispatches to Empty.sequence. Exact Empty uses
its original trim refinement before any scan. The existing Nothing
callback adapter preserves receiver and factory staging.

The finite-range admission is tied to the two checked List ranges and
the unchanged materialized owners. Literal spans retain their checked
distance and endpoint rules. M63 adds six executed Ceylon bodies and
zero native adaptations.
[Source provenance](../../IMPORTS.md#m63-original-one-sided-sequence-trim)

## 2026-11-20 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 in 59 seconds. It ran 24 JVM
tests and reused 22 checker and one real CLI passing results from
the preceding run on matching inputs. The checker verifies the
original List super identities, directional range and applied
callback and result types. The JVM verifies the separate List
binding, virtual sequence call and original source-map locations.

The shared fixture shows forward callbacks `0, 4` and reverse
callbacks `0, 7`, retaining the interior nulls in each result.
Replaying either saved result adds no predicate effects. Direct
and retained cases observe receiver and factory staging. Other
cases cover all-trimmed, singleton, widened and exact Empty
receivers, a carried List and a source-defined method with the
same name. JVM reflection checks Empty identity. The failure
harness verifies that a throwing predicate interrupts each scan
during the call. Incompatible predicates, arbitrary Lists and a
user-written dynamic span give separate located diagnostics.

The isolated staged program starts from native Array.sequence and
prints `4, -1, 7, 0, -1, -1, 0, 4, -1, 7, true, true`, one result
per line. It records both Sequential wrapper calls, with the
ArraySequence and Empty sequence refinements supplying the
materialization.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m63/trim-app --entry run build/m63/trim.ceylon
java --limit-modules java.base -cp build/m63/trim-app/classes org.eclipse.ceylon.fenix.generated.Program
~~~

Both boxed-runtime launches matched all 1,596 shared stdout lines,
exited 0 and had empty stderr. Their script and launch streams are
under `build/m63/linked*`. Nine Ceylon inputs match the pinned
upstream blobs. The sibling checkout supplied the comparison hashes.
Validation and launches used the bundled sources and explicit local
dependencies.

## 2026-11-20 M64 handoff

The M63 wrapper and its distinct List binding handle both physical
return owners. The guarded inclusive span preserves explicit
direction and evaluates both endpoints once. M64 can reuse these
paths with its two verified ranges and add break-sensitive loop
exhaustion. Each scan keeps its own stopping point. The final
virtual span preserves the endpoint order selected by the stateful
predicate.

## 2026-11-20 frozen candidate and completion

The fresh offline wrapper exited 0 in **438.2594552 seconds** with
**422 tests** and zero failures, errors or skips. The 501 frozen inputs
matched before and after. Manifest SHA-256
`4b54b2c26bae21071987f353eb6b2b7b679794270694043cd99b406f1835c573`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m63-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED** with no findings. The independent Sol reviewer matched
all 501 frozen inputs and reconciled the 422 fresh passing tests.
The review also verified all nine pinned Ceylon blobs and both
1,596-line explicitly linked launch oracles.

A separate class-directory and JAR probe matched 21 expected
output lines with empty stderr. It covered reference and interior
null preservation, a typed retained trailing trim, null-only
input with no predicate effect and literal span bounds. Reflection
verified canonical Empty and the original full-range copy with
preserved element identities. A checked dynamic source span gave
a located backend rejection before publication. The scripts,
sources and launch streams are under `build/m63-review/`.

## 2026-11-20 milestone closure

The user approved one local commit per independently verified
milestone in the batch. M63 is closed within the approved one-sided
trim scope. The closure check matched all 501 live and staged code,
build, test and fixture inputs to the reviewed manifest, including
the input inventory. The staged paths and verification are under
`build/m63/closure/`.

[Independent review](#2026-11-20-independent-review-round-1) ·
[Offline completion](development-feedback.md#2026-11-20-m63-offline-completion)
