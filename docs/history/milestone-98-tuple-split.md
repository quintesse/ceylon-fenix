# M98 split a physical Tuple

## 2026-11-21 implementation and focused validation

Implemented the [approved M98 scope](../../specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance)
from M97 commit `3b2d043eb6f498472e2cfb0d4ac24d1e23c0cb60`.

- The checked Tuple inherits `Sequence.slice`. The generated
  Tuple uses that original pair body and implements its directional
  slots via the native Tuple prefix and suffix guards.
- The same typed split helper accepts physical closed and open
  Tuples as well as ArraySequence, Empty and JoinedSequence.
  Splitting `[0,1,*left.append(right)]` at 2 produces a fresh
  prefix Tuple containing `0,1` and the same joined terminal as
  suffix. At 0 a closed Tuple gives Empty and a fresh Tuple copy.
  The ordinary ArraySequence suffix retains its receiver.
  Focused execution includes nullable and widened Empty terminals.
- A terminal proxy records the prefix's size, emptiness and span
  calls before the suffix's size check and signed-minimum overflow.
  A prefix terminal failure prevents the suffix's size check.
- A closed tagged Tuple has checked result
  `<String|Integer>[][2]`. Its projections retain the same union
  element type. Reading each half through the typed pair helper
  prints `tag` and `1`. The proof follows each projected half
  across helpers and rejects carrying a possible Tuple half into
  a second generic split or mutable storage.
- The former closed Integer Tuple split rejection is now a
  positive execution case. Rejections keep unsupported receivers,
  method values, unsupported mixed terminals and unproved view
  terminals.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.*Slice*' :jvm:test --tests '*StreamCompilerTest.tupleSplit*' --tests '*StreamCompilerTest.*SequenceSplit*' --tests '*StreamCompilerTest.*SequencePair*' --tests '*StreamCompilerTest.*TupleSpan*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 in 16 seconds as reported by
Gradle. The composed program adds the split of the open Tuple and
the tagged reads in classes and JARs, with both standalone and
split language runtimes.

Seven Ceylon resources in the staged checker JAR match the pinned
Git blobs. The native reference check verifies the Tuple forwarder
and the original Sequence pair expression.
[Original sources and native adaptation](../../IMPORTS.md#m98-native-tuple-split-forwarder)

## 2026-11-21 frozen candidate and completion

The fresh offline wrapper exited 0 in **532.845247 seconds**.
All **511 tests** passed, including 52 CLI, 301 JVM and 158 checker
tests, with zero failures, errors or skips. Three test identifiers
were added and all existing identifiers remain present.
[Completion command, environment and coverage](development-feedback.md#2026-11-21-m98-offline-completion)

Both 524-input manifests match SHA-256
`f674c62a8616de2a11caab4eaa5ccbebda7e5a446d3c6a60a2ead28369790fa1`.
The wrapper log, timing, copied XML, input and test deltas and
provenance evidence are in `build/m98/`. The leading commit was
`3b2d043eb6f498472e2cfb0d4ac24d1e23c0cb60`.

~~~powershell
.\build\m98\probes.ps1
~~~

The staged split-only CLI and program exited 0 with empty stderr
and printed `0, 1, 2, 3, 4, 5, 7, 8, tag, 1` on separate lines.
The signed-minimum cut compiled and failed at runtime with the
native OverflowException. A subsequent generic split on a projected
Tuple half and a split of an open tagged Tuple each exited 1 with
a source location and no application directory.

Disassembly shows that the Tuple inherits the Sequence split
default. The default evaluates the prefix slot before the suffix,
and the Tuple slot implementations dispatch to the native
directional methods.

## 2026-11-21 independent review round 1 and closure

**APPROVED.** Independent review matched all 524 inputs against M97
base `3b2d043eb6f498472e2cfb0d4ac24d1e23c0cb60`. The manifest SHA-256 is
`f674c62a8616de2a11caab4eaa5ccbebda7e5a446d3c6a60a2ead28369790fa1`.
The offline suite passed 511 fresh tests in 532.845247 seconds.

Independent bytecode inspection confirmed the native directional
bridges and their virtual call order. A staged program used the
same typed helpers on an open nested-join Tuple narrowed through
its rest and on an ArraySequence, and tested both tagged pair
spellings. Its output was `1, 2, 3, 4, 5, tag, 8, 9` on separate
lines. An ordinary half passed through mutable storage. A possible
Tuple or joined half through the same path received a located JVM
diagnostic and published no application.
