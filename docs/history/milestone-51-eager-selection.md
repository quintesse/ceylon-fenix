# M51 — original eager Iterable.select

## 2026-11-19 implementation

M51 starts at closed M50 `813cabed82e788deeb92e9876463bf75dd1c0581`
within the [approved indexed-selection batch](../../specs/jvm-indexed-selection-batch.md#m51--execute-the-original-eager-iterableselect).

The checker verifies the original `Iterable.select` and `Empty.select`
declarations, including their predicate and result types. The inherited
body calls virtual `filter` with its own predicate parameter, then calls
virtual `sequence` on the resulting `{Element*}` stream. The backend
demands those slots and their runtime implementations when it selects
the original body. ArraySequence inherits the Iterable implementation.

The applied Element nullability follows the private select call into
sequence. The latter materializes the filter result with its own possibly
empty producer mode. This lets a predicate retain a null as one element
and lets a nonempty source produce the canonical empty sequence. The
exact Empty refinement evaluates the callback argument and returns its
receiver. A retained method evaluates the receiver at capture and evaluates
a fresh callback argument at each invocation.

Both original bodies execute from the pinned source files. Existing
ArraySequence, filter, sequence and Empty implementations supply their
dependencies. [Provenance](../../IMPORTS.md#m51-original-eager-selection)

The bundled and upstream blobs agree at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Iterable is
`c7384fb54533d990e18bf797639e3d51556f03b2`, Empty is
`98cfe862ecc3d7dd084c5abc61e033c28dd821e0`, and ArraySequence is
`18ea38cc3f6a033f1386a101d73c01330804d4d1`. The sibling checkout
supplied the comparison blobs. Compilation used the bundled resources
and the in-tree source fixtures with the Gradle-provisioned classpath.

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.unsupportedViewsAndUnusedMembersFailBeforeEmission' --offline --console=plain
~~~

The first command passed 10 checker, 17 JVM and two CLI tests in 1 minute
33 seconds. The second passed in six seconds after adding raw Array,
nonempty filter and inexact predicate rejections. The CLI cases execute
the shared stream oracle in real class-directory and JAR launches and
exercise the existing boxed Integer linkage fixture. The stream oracle checks acquisition,
ordered pulls and predicates, eager return, two replays and indexing
without fresh effects, argument evaluation on the exact empty receiver,
nullable first and index, source-object identity, and direct and retained
refinements. The additional JVM probes compare actual empty references
and verify the last observable effect when the producer or predicate
throws.

The stand-alone approved example at `build/m51/basic.ceylon` uses no
explicit calls to filter or sequence. It compiled and ran through the
staged Java-source CLI with this output.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m51/basic --entry run build/m51/basic.ceylon
java --limit-modules java.base -cp build/m51/basic/classes org.eclipse.ceylon.fenix.generated.Program
~~~

~~~text
1
3
2
saved
2
3
2
~~~

The JVM test checks both nested virtual calls and forwarding of the
Element nullability flag in the lowered body. Its source map locates the
delegating expression at Iterable.ceylon line 952 and the Empty return
at line 185. The checker covers nullable substitution, the exact Empty
result and rejection of an unconditionally nonempty result.

## 2026-11-19 frozen candidate and completion

The offline wrapper exited 0 in 560.8523097 seconds. The three fresh
test tasks passed 403 tests with zero failures, errors or skips. The 500
frozen code, build and fixture inputs matched before and after. Manifest
SHA-256 `4be289a22d6cf66b6fc1f100945f321f11197a01178547f0f979840d50b5e78b`.
[Command, environment and coverage](development-feedback.md#2026-11-19-m51-offline-completion)

After completion, the staged CLI compiled both the approved seven-line
example and the 984-line shared stream oracle against a locally built
boxed Integer language slice. Each executed under `java --limit-modules
java.base` from a class directory and an ordinary JAR, with the slice on
the classpath. All four launches exited 0, matched their expected
stdout, and produced empty stderr. Commands, products and output are
under `build/m51/`. Reproduce with
`powershell -NoProfile -ExecutionPolicy Bypass -File build/m51/linked.ps1`
using fresh output paths.

[Independent review handoff](../../specs/jvm-indexed-selection-m51-review-handoff.md)

## 2026-11-19 round 1 finding and correction

Independent review found that direct and retained `Empty.select`
rejected the explicitly typed predicate `(Nothing item) => true`.
The checked callable signature already provided the bottom carrier
for its unary input. Lambda parameter binding repeated ordinary
scalar type lowering and rejected Nothing before emitting that
signature. The reviewer reproductions are under `build/m51-review/`.

Lambda lowering now uses the signature's bottom carrier for a
parameter checked as Nothing. The shared stream oracle exercises
both direct and retained exact Empty calls with explicitly typed
predicates whose bodies would print if invoked. It also retains
the effects from evaluating wider compatible predicate arguments.
The unsupported batch checks an ordinary Nothing parameter and a
Nothing-input lambda returning Integer.

The focused wrapper passed in 1 minute 1 second.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --tests '*StreamCompilerTest.unsupportedViewsAndUnusedMembersFailBeforeEmission' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

Both reviewer reproductions then compiled with the staged source CLI
and ran with `java --limit-modules java.base`, each printing `true`.
Their commands and outputs are under `build/m51/round-2/`.

## 2026-11-19 round 2 completion

The wrapper exited 0 in 536.2408126 seconds, with 403 fresh passes and
zero failures, errors or skips. Before and after manifests agree on all
500 code, build and fixture inputs, with SHA-256
`847d324d1541d5f5014c056d6af7c24d8d9088cef7c5fcd4abb3293145565eda`.
[Command, environment and coverage](development-feedback.md#2026-11-19-m51-round-2-offline-completion)

After the timed run, the linked CLI probe reproduced the seven-line
approved example and the updated 986-line shared oracle from both class
directories and JARs. Each used the explicit boxed Integer slice and
produced empty stderr. The focused log, probe logs and frozen records
are in `build/m51/round-2/`.
[Round 2 review handoff](../../specs/jvm-indexed-selection-m51-review-handoff.md#round-2-candidate)

## 2026-11-19 independent review round 2

**APPROVED.** The reviewer matched all 500 current inputs to both
round 2 manifests and verified the 403-test completion and the four
linked oracle runs. The linked direct and retained reproductions
each printed `true`. An independent callback factory probe showed
one receiver evaluation at capture and fresh argument evaluation on
each call. The exact Empty refinement returned without entering the
predicate body. Located diagnostics for ordinary Nothing parameters,
Nothing-input non-Boolean callbacks and widened nullable predicates
prevented application publication. Independent probe artifacts are
under `build/m51-review/round-2/`.

## 2026-11-19 milestone and batch closure

The approved M50–M51 batch authorized each local commit after
independent approval. Closure matched all 500 working-tree inputs and
staged blobs to the reviewed manifest. The record is
`build/m51/round-2/closure/verification.json`.

The batch met its exit example. An ordinary JVM application uses
the unchanged eager selection algorithm, then indexes and traverses
its snapshot. M50 selected the original List lookup delegate. M51
added the original Iterable and Empty select bodies and reused the
existing filter and materialization paths. The suite grew from
399 to 403 cases across the batch. M50 closed after one review at
525.8789254 seconds, and M51 closed after two rounds at
536.2408126 seconds.

One-ended sequence slicing is the strongest next investigation. Its
original Sequence and Empty targets offer observable receiver and
empty identity, while the reachable native Array bounds require
separate probes, especially at negative or extreme indices. Eager
projection remains a candidate after tracing the ArraySequence
override, its applied Result nullability and its nonempty assertion.
General spans, public Array slicing and the next implementation
scope remain open.
[Batch scope and candidate dependencies](../../specs/jvm-indexed-selection-batch.md#goal-and-roadmap)
