# M53 — inclusive two-ended immutable sequence spans

## 2026-11-19 implementation

M53 starts at closed M52 `b38b790350fa22d4f0967677f473f01163f40cd9`
within the [approved slicing batch](../../specs/jvm-sequence-slicing-batch.md#m53--inclusive-two-ended-spans).

`xs[from..to]`, direct `span` and retained `span` share the checked
`Ranged` slot. The unchanged `ArraySequence.span` body chooses the
ascending or descending branch, reads the original `Sequence.lastIndex`
getter and returns the canonical empty sequence for disjoint spans.
The original `Empty.span` returns its receiver. The verifier identifies
both original `ArraySequence` backing ranges and construction calls.
Sequence-valued conditional lowering is admitted inside the pinned
body for its two returning branches.

Each overlapping span constructs a fresh owner with a shallow backing
copy, including either direction of a full span. The private native
operation compares signed endpoints to determine direction. Each
endpoint is clipped at full width before narrowing, and the upper
endpoint is converted to an exclusive offset after clipping. The
descending path reverses the copied references. The underlying
payloads, nulls and Element nullability flag are preserved.

Bracket and direct calls evaluate the receiver and both endpoints once
in source order. A retained method captures its receiver once and
evaluates both endpoints at invocation. Explicit `Sequence|Empty`
methods keep their checked List result and use the M52 private sequence
representation for inferred values, indexing, replay and capture.
One-ended slice behavior, general List rejection and checker inference
remain as in M52. Public Array ranges, length-based `measure` and fixed
tuple execution stay outside this milestone.
[Provenance](../../IMPORTS.md#m53-original-inclusive-sequence-spans)

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 in 1 minute 12 seconds. It ran 18
JVM and two real CLI tests and reused 12 passing checker results. The
first pass found a negative test grouped at the wrong admission stage.
The fixed-tuple case now has its own syntax rejection probe so the
remaining unsupported cases reach JVM lowering. The initial and final
logs are under `build/m53/`.

The oracle checks ascending, descending, clipped and singleton spans,
disjoint intervals and both orders of the signed extremes. Reflection
verifies fresh full-span owners and backing arrays, canonical Empty,
original element identities and the preserved nullability flag. The
checker test verifies bracket result types and the Ranged, Sequence,
Empty and List method identities. JVM tests verify the original body
and native source locations and require located rejection with no
application for bad endpoints, overflowing literals, fixed-tuple JVM
execution, general List, String and public Array usage, and measure.
The CLI exercises embedded and boxed-runtime class-directory and JAR
launches.

The staged CLI compiled the approved example, which printed `7`, `9`,
`4`, `7`, `9`, `7`, `4` on separate lines.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m53/basic --entry run build/m53/basic.ceylon
java --limit-modules java.base -cp build/m53/basic/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The bundled Array, ArraySequence, Sequence, Empty, Ranged and List
blobs match the pinned upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The sibling checkout
supplied the comparison. The build and compiler use the bundled
resources and Gradle-provisioned dependencies.

## 2026-11-19 frozen candidate and completion

The fresh offline suite exited 0 in **458.4409774 seconds** with
406 tests and zero failures, errors or skips. All 500 frozen inputs
matched before and after. Manifest SHA-256
`b05d25d996bc5dd0de371734d2f01cd57673c8635c2193537d6dec62195accb8`.
[Command, environment and coverage](development-feedback.md#2026-11-19-m53-offline-completion)

The staged CLI linked the approved program and expanded shared fixture
to the separately built boxed Integer runtime. All four class-directory
and JAR processes under `java --limit-modules java.base` exited 0,
produced empty stderr and matched their 7-line or 1,124-line stdout
oracle. The commands and output are archived in `build/m53/linked.ps1`
and `build/m53/linked.log`.

## 2026-11-19 independent review round 1

**APPROVED.** The reviewer matched the current inputs to both frozen
manifests and the passing 406-test record. An independent 300-case
matrix matched bracket, direct and retained results for extreme
clipping, descending and disjoint spans, nullable payloads, singleton
sequences and Empty. Additional probes checked evaluation order,
retained aliasing, exact and union dispatch, and preceding slice and
index behavior. Public Array ranges and `measure` received located
diagnostics and published no application. Both oracles matched in all
four linked processes. Review artifacts are under `build/m53/review/`.

## 2026-11-19 milestone and batch closure

The approved batch authorizes one local commit per independently
verified milestone. Closure matched all 500 working-tree inputs and
staged blobs to the reviewed M53 manifest. The verification record is
under `build/m53/closure/`.

M52 and M53 complete materialized sequence slicing with the original
one- and two-ended refinements. Length-based `measure` is a candidate
pending a probe of the original overflow guard and native endpoint
arithmetic. Eager `collect` requires independent investigation of
ArraySequence dispatch, native Array projection, the anonymous
capturing List owner and Result nullability. Neither candidate has an
approved milestone contract.
