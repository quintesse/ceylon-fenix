# M95 native Tuple reversal

## 2026-11-21 implementation and focused validation

Implemented the [approved M95 scope](../../specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance)
from M94 commit `f644b570003bcbddcac4d53bd048ab1ed9bc66d2`.

- The checker verifies that Tuple resolves to the original Sequence
  reversal declaration. The fixed Tuple carrier inherits the compiled
  default, equivalent to the pinned native forwarder. The resulting
  Reverse captures the same Tuple and double reversal returns it by
  identity. The exact Tuple input admits Integer or nullable Integer
  values with closed, ArraySequence, joined or widened Empty terminals.
- The Tuple and join proofs follow the reversal and restored Tuple
  through immutable locals and direct typed sequence helpers. Those
  helpers read endpoints, index and size, and replay traversal.
- A JVM terminal proxy reports zero reads when the view is constructed
  and reversed back. A failed size read propagates at cursor opening.
  Successful openings each consult size once and produce independent
  cursors. Their indexed reads happen on pulls and preserve null.
- Rejection cases cover Range and Reverse terminals, mutable storage
  after double reversal, and slicing the restored widened Tuple.
  The previous ordinary and joined reversal cases remain in the suite.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.tupleReversal*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExitRunsInClassesAndJars' :typechecker:test --tests '*StreamProtocolTest.tupleReversedResolvesToTheOriginalSequenceDefault' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 in 14 seconds as reported by Gradle.
The collection-composition fixture appends `3, 2, 1, 0` twice for two
traversals of the same open Tuple view, followed by `0, 1, 2, 3` from
the double reversal. The CLI test runs standalone classes, a standalone
app JAR, split-runtime classes and a split-runtime app JAR with
`--limit-modules java.base`. The checker test ran on identical inputs
before the final JVM use-proof adjustment and was up to date in the
last focused invocation.

Seven original Ceylon resources match the pinned Git blobs and
the staged typechecker JAR. A source check also verified the
native Tuple forwarder and the original Sequence view and cursor.
[Original sources and native adaptation](../../IMPORTS.md#m95-native-tuple-reversal-forwarder)

## 2026-11-21 frozen candidate and completion

The fresh offline wrapper exited 0 in **530.3977558 seconds**.
All **502 tests** passed with 52 CLI, 295 JVM and 155 checker
passes and zero failures, errors or skips. Three test identifiers
were added and all existing identifiers remain present.
[Completion command, environment and coverage](development-feedback.md#2026-11-21-m95-offline-completion)

Both 524-input manifests match SHA-256
`31974522325532b28ea3320354ca7fb457d3a9df8dc67ffafd681920b27f1ef7`.
The wrapper log, copied XML, timing, input and test deltas and
provenance evidence are in `build/m95/`. The leading commit was
`f644b570003bcbddcac4d53bd048ab1ed9bc66d2`.

~~~powershell
.\build\m95\probes.ps1
~~~

The reverse-only staged CLI and program exited 0 with empty stderr.
The direct helper printed first, last, size and index, then
traversed. The two reversed passes each produced
`3, 0, 4, 2, 3, 2, 1, 0`. The double reversal produced
`0, 3, 4, 1, 0, 1, 2, 3`. Independent negative inputs for a Reverse
terminal and a span on the restored widened Tuple each exited 1,
with a source location and no application directory.

Disassembly shows the inherited nonempty Sequence default constructing
Reverse with itself as the owner and the Reverse override returning
the captured field. The source map points to the original Sequence
cursor. Reverse views and restored widened Tuples are scoped to
reads, traversal, and direct typed transport. M96 covers native
span crossing the terminal.

## 2026-11-21 independent review round 1 and closure

**APPROVED.** Independent review matched all 524 inputs against M94
base `f644b570003bcbddcac4d53bd048ab1ed9bc66d2`. The manifest SHA-256 is
`31974522325532b28ea3320354ca7fb457d3a9df8dc67ffafd681920b27f1ef7`.
The offline suite passed 502 fresh tests in 530.3977558 seconds.

The reviewer ran the same widened helper on Empty, ArraySequence,
and open Tuples over widened Empty, ArraySequence and a nested
append/prepend terminal. The staged probe verified endpoints, index,
size, traversal and reversing back and forward. A restored Tuple
relayed to a composition spread received a located JVM diagnostic
and published no application.
