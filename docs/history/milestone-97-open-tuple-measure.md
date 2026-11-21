# M97 native measure across a Tuple terminal

## 2026-11-21 implementation and focused validation

Implemented the [approved M97 scope](../../specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance)
from M96 commit `9f3949e6501b7679d09e54bf4d6f7b4b620063a4`.

- For `[0,1,*left.append(right)]` with left `2,3` and right
  `4,5`, `[2:2]` returns the same left capture and `[4:99]`
  returns the same right capture. The crossing cut `[1:3]`
  copies a prefix containing `1` and retains the left capture
  as terminal. A partial measure inside an ArraySequence returns
  a fresh backing and fresh element storage.
- A terminal proxy saw size before the nonpositive-length guard.
  An interior prefix cut skipped terminal measure. At the exact
  prefix boundary `[0:2]`, the proxy saw size and
  `measure(0, 0)`. The result was a fresh Tuple with a copied
  prefix and the returned Empty terminal. Size and terminal
  measure failures propagated at their respective calls.
- Both syntax forms preserve the checked Sequential result,
  including a nullable crossing. Dynamic length does not add
  a nonempty or positional guarantee. Execution covers widened
  Empty and the join created by native Tuple append. The
  signed length wraparound retained its original behavior.
- The bounded-use proof permits reads, traversal, immutable
  locals and direct typed helpers. Existing rejection tests retain
  unsupported terminals, methods, mutable results, and reusing a
  widened result as a terminal or split receiver.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.variadicTupleMeasure*' :jvm:test --tests '*StreamCompilerTest.openTupleMeasure*' --tests '*StreamCompilerTest.closedTupleMeasure*' --tests '*StreamCompilerTest.openTupleSpan*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused JVM and checker run exited 0 in 14 seconds. The
follow-up with the four packaged forms also exited 0 in 14 seconds
and reused the checker result on identical inputs. The composed stage
program now traverses the descending crossing span and both
terminal-only measure results, the crossing measure and the exact
prefix boundary in standalone and split-runtime classes and JARs.

Seven original Ceylon resources in the staged checker JAR match
the pinned Git blobs. The native reference checks confirm the
direct and crossing terminal measure calls and branch order.
[Original sources and native adaptation](../../IMPORTS.md#m97-native-tuple-measure-across-a-terminal)

## 2026-11-21 frozen candidate and completion

The fresh offline wrapper exited 0 in **541.0312933 seconds**.
All **508 tests** passed, including 52 CLI, 299 JVM and 157 checker
tests, with zero failures, errors or skips. Three test identifiers
were added and all existing identifiers remain present.
[Completion command, environment and coverage](development-feedback.md#2026-11-21-m97-offline-completion)

Both 524-input manifests match SHA-256
`d25a02dd5c016f499bf5be53364907a751ff6c5818623f05790a9d79451f92eb`.
The wrapper log, timing, copied XML, input and test deltas and
provenance evidence are in `build/m97/`. The leading commit was
`9f3949e6501b7679d09e54bf4d6f7b4b620063a4`.

~~~powershell
.\build\m97\probes.ps1
~~~

The staged CLI and program exited 0 with empty stderr. The program
printed `3, 2, 1, 2, 3, 1, 2, 3, 4, 5, 0, 1, 0, 0` on separate
lines. The first three values are from the descending crossing span.
The measured cuts cover both terminal captures, the reconstructed
Tuple, the prefix boundary and signed bounds that return Empty.
The staged nonempty-result annotation and relayed-result spread
each exited 1 with a source location and no application directory.

The generated Tuple's measure disassembly retains signed length
adjustment before the size read. The terminal-only branch returns
the terminal call, and the crossing call runs after copying and
before constructing the result.

## 2026-11-21 independent review round 1 and closure

**APPROVED.** Independent review matched all 524 inputs against M96
base `9f3949e6501b7679d09e54bf4d6f7b4b620063a4`. The manifest SHA-256 is
`d25a02dd5c016f499bf5be53364907a751ff6c5818623f05790a9d79451f92eb`.
The offline suite passed 508 fresh tests in 541.0312933 seconds.

The reviewer's staged program passed a nullable nested prepend and
append terminal through direct typed helpers and exercised the
joined fallback. It verified signed extrema, length wraparound and
widened Empty. Reversing a widened measured result received a
located JVM diagnostic and published no application.

M97 closed the M95–M97 stage for native slicing across terminals.
