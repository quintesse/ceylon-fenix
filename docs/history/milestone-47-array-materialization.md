# M47 — eager Array materialization

## 2026-11-19 implementation

The user approved the [M47–M49 batch](../../specs/jvm-sequence-next-batch.md)
starting from M46 at `2c4ce5dac67adc475f09bcfa9b62ade4f68c5f8d`.
The M47 path uses the checked default Array constructor's substituted
Iterable parameter. Type applications retain invariant element identity
even though the generated Array owner stores the stream's boxed carriers
in one private reference array. Lowering selects the native constructor
and members from the byte-pinned original header by declaration identity.

Construction evaluates its argument once and drains one iterator through
the first identity-equal Finished object. Direct loops and `iterator()`
open fresh cursors over the stored payloads. Array `empty` and `size` read
the stored length. This bounded Array carrier has no Iterable dispatch
surface. Existing exact matching Iterable producers are admitted as
constructor inputs. The backing array can be empty when a malformed
source producer claims to be nonempty. The original source assertion on
that producer belongs to M49.

No Ceylon bodies are newly executable or edited here. The native
constructor, `empty`, `size` and `iterator()` use the documented
adaptation. [Source and native provenance](../../IMPORTS.md#m47-native-array-materialization)

The shared JVM and CLI oracle exercises argument, iterator and terminal
pull order, two stored traversals, independent cursors, repeated
exhaustion, empty materialization, null in the middle of the payload,
shallow reference identity, inferred and explicit construction, exact
Array callable transport, and a user-defined Array lookalike. The JVM
failure case checks propagation on a pull after a payload. Checker coverage
verifies the constructor substitution and rejects missing, changed or
swapped header bytes. CLI coverage uses both class directories and JARs,
checks that the linked Finished remains the terminal singleton, and
checks located rejection and unpublished output for an unsupported Array
member and tampered bootstrap.

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --tests '*StreamCompilerTest.failuresPropagateAtEachBoundaryAndInfiniteAlgorithmsStop' --tests '*StreamCompilerTest.unsupportedViewsAndUnusedMembersFailBeforeEmission' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --offline --console=plain
~~~

The final combined focused run exited 0 in 1 minute 7 seconds. It reused
the passing checker test results from the preceding run. The follow-up JVM
run exited 0 in 13 seconds after adding a genuine empty source alongside the
falsely nonempty producer and testing the inferred `Array(this)` call on a
concrete source class. The build and JVM sources contain no references to
the sibling checkout. The CLI runs compile from relocated, staged local
JARs and exercise generated programs with only `java.base` and the declared
runtime classpath.

## 2026-11-19 frozen candidate and completion

The offline wrapper exited 0. All 397 tests ran freshly in 552.7051654
seconds with zero failures, errors or skips. All 499 frozen code, build
and fixture inputs matched after the run. Manifest SHA-256
`70838e8ac24a27cf4523579e6cde944fd8a30650e64c5e5a28b851702c23196e`.
The candidate awaits independent review.
[Command, environment and coverage](development-feedback.md#2026-11-19-m47-offline-completion)

## 2026-11-19 independent review round 1

**APPROVED.** The reviewer matched all 499 frozen inputs and the 397-test
completion evidence. Additional staged CLI runs using only `java.base`
verified Null-only and Integer/String payloads, nullable concrete
reference identity, and one iterator acquisition with three pulls on a
custom nullable cursor. Replay, repeated exhaustion, loop-else, and
explicit and inferred listed constructors worked. Widening Array to an
Iterable, using a named constructor argument, and selecting `sequence()`
each gave a located diagnostic and published no output. Review artifacts
are under `build/m47/review-*/`.

## 2026-11-19 milestone closure

The M47–M49 batch approval authorizes closure and a local commit after
independent approval of each milestone. Closure matched all 499 files in
the working tree and staged index with the approved SHA-256 manifest.
The verification record is `build/m47/closure/verification.json`.
M48 opens with the [widened refinement dispatch feasibility probe](../../specs/jvm-sequence-next-batch.md#handoff-and-scope).
