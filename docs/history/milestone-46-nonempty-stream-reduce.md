# M46 — original reduce on nonempty streams

## 2026-11-19 implementation

M46 starts from closed M45 at `8b6fc62fff845951022465a6896b814e522dfd5e`
under the [approved batch](../../specs/jvm-nonempty-streams-next-batch.md#m46--original-reduce-on-nonempty-receivers).

The receiver admission check now accepts the original reduction slot on
an exact `Iterable<E,Nothing>`. Direct calls and retained closed method
values use the existing adapters from the checked substituted signatures.
The callback partial is `Result|Element` and the result is
`Result|Element|Absent`. On a nonempty receiver the latter simplifies to
`Result|Element`, including the collapse to one type if Result and Element
coincide. Exact source refinements implement the same virtual slot and
the existing closed-union checks apply. The pinned `Iterable.ceylon` and
its assertion lowering are unchanged. The M45 receiver operation preserves
both assertion messages when a malformed nonempty producer is widened.

The existing stream fixtures exercise accumulation order, once-only
receiver and callback evaluation, zero callback calls on a singleton,
nullable seeds and results, retained dispatch and the same contract on an
exact generic refinement. Direct, retained and widened malformed producers
reach the Ceylon reduction assertion after one iterator acquisition and
one pull. The CLI fixture verifies successful linked execution from both a
class directory and a JAR. With the boxed runtime it verifies that the
assertion class comes from the linked library's class loader. Independent
rejections cover a third non-null union case, an inexact retained callback,
and out-of-scope direct nonempty defaults. The checker fixture inspects
the result and callback types separately on exact, widened and nullable
receivers.

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' :typechecker:test --tests '*StreamProtocolTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
~~~

The final focused invocation exited 0. The checker cases had passed in
the preceding invocation and were up to date. The preceding CLI run
found that the expected first assertion message retained source indentation
that the checker strips, while omitting the space before the line break.
The final CLI checks use the checked message and preserve the reduction
message exactly. Focused logs are under `build/m46/`.

## 2026-11-19 frozen candidate and completion

The candidate passed **396 fresh tests in 512.0778033 seconds**. All 498
build, code and fixture inputs matched before and after. Manifest
SHA-256 `12e7d562d016f226e3cc1170ecbb40825a6c1b9019be93d20954c97d52a11e88`.
The candidate awaits independent review.
[Command, environment and XML counts](development-feedback.md#2026-11-19-m46-offline-completion)

## 2026-11-19 independent review round 1

**APPROVED.** The reviewer matched all 498 frozen inputs and the 396-test
completion evidence. Independent class-directory and JAR runs covered
nullable numeric results, null-only direct and retained calls, reference
unions, and exact refinements through retained and widened views. An empty
possibly-empty receiver returned null. Fifteen injected failures checked
execution order and exception propagation. With the original linked slice,
direct, retained and widened calls reached the Ceylon reduction assertion
after one iterator acquisition and pull. A three-case union, an inexact
retained callback and a direct nonempty map each produced a located
diagnostic and published no output. Evidence is under
`build/m46/independent-review/`.

## 2026-11-19 milestone and batch closure

M46 closes the user-approved M44–M46 batch. Closure matched all 498
working-tree inputs and staged blobs against the approved SHA-256 manifest.
The verification record is `build/m46/closure/verification.json`.
The original `Iterable.sequence()` is deferred to the next batch.
[Next batch investigation](../../specs/jvm-nonempty-streams-next-batch.md#follow-on-stage--original-iterablesequence)
