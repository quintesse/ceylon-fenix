# M109 execute original `Iterable.paired`

## 2026-11-22 implementation and focused validation

Implemented the [approved M109 scope](../../specs/jvm-paired-streams-proposal.md#milestones-and-acceptance)
from M108 commit `3f2f5de3caf224ba7029424a55cf2165a9ac50c8`.

- The original getter captures its source lazily. Opening each
  cursor runs the checked `outer.iterator()` and the original
  initializer pull. The checked state read and pull guards run in
  order. Each successful advance stores the new previous element
  before constructing the pair from the two captured values.
- Exact Integer or Integer? element types produce fixed pairs
  whose two positions retain the checked type. Even a statically
  nonempty input returns a possibly empty pair stream. A one-element
  listed input yields no pair, and the canonical Empty receiver
  returns itself through both its own slot and the widened Iterable
  dispatch.
- Interleaved cursors advance independently. A raw pull after
  tip exhaustion consults the upstream cursor again, while a
  Finished seed short-circuits subsequent pulls. Null remains data
  in either position. The pair-stream proof admits traversal and
  direct typed transport, and rejects size and empty queries, wider
  inputs, custom refinements, and the unadmitted Singleton owner.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.iterablePaired*' --tests '*StreamProtocolTest.checkedProtocolOwners*' :jvm:test --tests '*StreamCompilerTest.iterablePaired*' --tests '*StreamCompilerTest.chainExecutesOriginal*' --tests '*StreamCompilerTest.fixedPairStreams*' --tests '*StreamCompilerTest.zipPairs*' :cli:test --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused wrapper passed in 21 seconds as reported by Gradle.
The staged embedded class directory and linked executable JAR ran
under `--limit-modules java.base` and matched the same 41-line
trace. Two separate entry points exited 1 after the construction
marker and the expected failure marker, one in the upstream open
and the other in the seed pull. The staged command outputs and
source maps are in `build/m109/`.

No original library sources were imported or adapted. The staged
typechecker JAR contains the matching checked resources.
`Iterable.ceylon` is 71556 bytes at SHA-256
`444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`.
`Empty.ceylon` is 7676 bytes at SHA-256
`56e17c397e31331695cac8347a8b844ec56c5194699a1531ce27ea7e7ec420ff`.

## 2026-11-22 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **546.3620343
seconds**. All **539 tests** passed, including 53 CLI, 322 JVM
and 164 checker cases, with zero failures, errors or skips.
Three identifiers extend the prior 536.

Both 539-input manifests match SHA-256
`807e3fef8511989e374f9daa7ff5e4cf92d321a3783f467304bcf36c09d17802`.
The wrapper log, timing, copied XML, test and input deltas,
and staged evidence are in `build/m109/`.
[Completion command and environment](development-feedback.md#2026-11-22-m109-offline-completion)

## 2026-11-22 independent review round 1 and closure

**APPROVED.** The independent reviewer matched all 539 frozen
input paths and confirmed 539 passing tests within the time limit.

A staged executable JAR with the linked runtime interleaved two
cursors. The reviewer provoked a throw during a tip pull and verified
that retry retains the nullable head, preserves the order of effects,
and advances each cursor independently. Inspection confirmed the
checked identities and source attribution of the original getter,
opening, seed, state read, tip pull, assignment and Tuple. The staged
source bytes match both original owners.

Materialization through an immutable alias checked successfully,
received a located JVM diagnostic at line 4, column 11, and exited 1
with fresh output absent. Review commands and results are in
`build/m109/review/probes.log`.
