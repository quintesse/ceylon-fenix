# M54 — length-based immutable sequence slices

## 2026-11-19 implementation

M54 starts at closed M53 `3889b902a773a1d8a9b854c15f4be5f991d6aa1d`
under the [approved batch](../../specs/jvm-sequence-measure-lookup-batch.md#m54--length-based-sequence-slices).

Bracket `xs[from:length]`, direct `measure` and retained `measure`
dispatch through the checked Ranged slot to the original
`ArraySequence.measure` or `Empty.measure`. Bracket-only programs
demand the original `Sequence.lastIndex` getter and its `size`
dependency. The verifier identifies the sole backing copy site, the
constructor and both formal parameter references. The explicit
`Sequence|Empty` method keeps the checker’s List result and the private
sequence carrier, including further measures, indexing and replay.

The original `ArraySequence` guard uses wrapping signed addition.
`measure(0,max)` over a nonempty sequence returns a fresh full copy,
while `measure(1,max)` returns canonical Empty. For a positive overlap,
the private native operation forms the exclusive end from the original
start and clips the endpoints at signed Integer width before converting
to array offsets. The copy retains the element references and the
backing Element nullability flag. Evaluation order is receiver, start,
length. A retained method captures the receiver once and evaluates the
two arguments anew per call.

The checker still infers the original fixed-tuple measure result.
The JVM boundary excludes fixed tuple execution, String, public Array
and general List receivers. Rejected operands and assignments leave no
published application. No bundled Ceylon sources changed.
[Original locations and native adaptation](../../IMPORTS.md#m54-original-length-based-sequence-slices)

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 in 45.5448066 seconds. It ran 19
JVM tests and reused 13 checker and two CLI passes on the same inputs.
The focused logs, stopwatch results and XML reports are under `build/m54/`.

The checker asserts bracket, direct and retained results and the
original target identities for Sequential, Sequence, Empty and the
explicit union. The JVM coverage includes a bracket-only program,
full-width start and length, both clipped edges, overflow, disjoint and
nonpositive lengths, singleton and Empty, copy identity, nullable and
nonnullable backings, replay, argument effects, and original source map
locations. Independent rejections check assigned ranges, bad operand
types, overflowing literals, fixed tuples and unsupported receivers
before publication. Focused iterations corrected a test argument that
violated the existing exact element type transport and adjusted source
map expectations to the anchors observed in the emitted program.

The staged CLI compiled the approved example, which printed `4`, `7`,
`7`, `9`, `0` on separate lines.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m54/basic --entry run build/m54/basic.ceylon
java --limit-modules java.base -cp build/m54/basic/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The separately built boxed Integer runtime linked to both the example
and the shared 1,188-line stream fixture. All four class-directory and
JAR launches under `java --limit-modules java.base` exited 0, produced
empty stderr and matched their expected stdout. Commands and outputs are
under `build/m54/linked.ps1` and `build/m54/linked.log`.

The in-tree Array, ArraySequence, Empty, Sequence, Sequential, Ranged
and List blobs match the pinned upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The sibling checkout supplied
the comparison in `build/m54/upstream-blobs.txt`. The active build and
compiler sources use the bundled resources and Gradle-provisioned inputs.

## 2026-11-19 frozen candidate and completion

The fresh offline suite exited 0 in **471.1292904 seconds** with
408 tests and zero failures, errors or skips. All 500 frozen inputs
matched before and after. Manifest SHA-256
`f92fb58b98c16170b5b472619e349ad87ea707e9da07216eefde996892d5c588`.
[Command, environment and coverage](development-feedback.md#2026-11-19-m54-offline-completion)

## 2026-11-19 independent review, round 1

**APPROVED** against M53 `3889b902a773a1d8a9b854c15f4be5f991d6aa1d`.
The reviewer independently enumerated and rehashed all 500 current inputs.
They matched both frozen manifests with SHA-256
`f92fb58b98c16170b5b472619e349ad87ea707e9da07216eefde996892d5c588`.
The wrapper log shows fresh CLI, JVM and typechecker test tasks. The archived
XML reports yielded 45, 240 and 123 tests respectively, with zero failures,
errors or skips. The suite exited 0 in 471.1292904 seconds. All four linked
class-directory and JAR outputs matched their oracles with empty stderr.

The seven original library blobs matched the pinned upstream revision.
The reviewer traced the checked Ranged slot through the original ArraySequence
and Empty implementations, the bracket demand for lastIndex and size, and
the already established private carrier for checked List results. The
original guard establishes `from < size`, `length > 0` and a positive
signed exclusive end. These conditions establish positive overlap and
valid array offsets after clipping at full width. The native copy and
original constructor preserve element identity and nullability. The
review covered the checker result, original source locations, wide and
overflowing bounds, receiver and argument effects, and transactional
failures in the existing rejection families.

An independent staged CLI probe exercised direct and bracket measures on
an effectful exact Empty receiver without using size. Both evaluated
receiver, start and length in order and returned Empty. A retained
user-defined `Other.measure` invoked its own body and printed 42. Both the
compile and launch exited 0, launch stderr was empty, and the source map
included the original `Empty.ceylon` line 106. The probe source and
outputs are under `build/m54/review/`.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m54/review/dispatch --entry run build/m54/review/dispatch.ceylon
java --limit-modules java.base -cp build/m54/review/dispatch/classes org.eclipse.ceylon.fenix.generated.Program
~~~

## 2026-11-19 milestone closure

The approved batch authorizes one local commit per independently
verified milestone. The closure check matches all 500 live inputs and
staged blobs to the reviewed M54 manifests. The verification record is
under `build/m54/closure/`.

M54 closes length-based slicing for materialized immutable sequences.
M55 starts from this commit and adds the original position queries.
[Approved M55 scope](../../specs/jvm-sequence-measure-lookup-batch.md#m55--query-positions-in-immutable-sequences)
