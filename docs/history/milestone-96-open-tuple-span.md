# M96 native span across a Tuple terminal

## 2026-11-21 implementation and focused validation

Implemented the [approved M96 scope](../../specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance)
from M95 commit `d224a6880658266d491bc657070ea92c3a5856e3`.

- For `[0,1,*left.append(right)]` with left `2,3` and right
  `4,5`, the terminal-only `[2..3]` returns the same left
  capture, and `[5..4]` traverses as `5,4`. A crossing ascending
  cut `[1..3]` has a newly copied prefix containing `1` and the
  same left capture as terminal. The descending cut `[3..1]`
  produces the original Reverse over the reconstructed Tuple and
  traverses as `3,2,1`.
- A JVM terminal proxy saw size only on the prefix-only cut.
  The terminal-only descending cut forwarded relative bounds
  `3..2`. The crossing descending cut forwarded `0..1` before
  constructing the Tuple and its view. A throwing size stopped
  all further terminal access, and an overflowing first bound
  stopped before any terminal access.
- Open spans cover widened Empty, ArraySequence, a nullable
  terminal, and the join created by native Tuple append. A closed
  span still creates a fresh prefix copy in the same executable.
  The checker and compiler retain the nonempty seam suffix and can
  narrow it past a nullable prefix. A suffix starting within the
  prefix carries the exact checked Tuple suffix type.
- Result transport stays limited to reads, traversal, immutable
  locals and direct typed helpers. The focused boundary cases
  retain unsupported domains, Range, Reverse and Subsequence
  terminals, retained methods, mutable result storage and checker
  position mismatches. The former admitted-domain open-slice
  rejections move to positive execution.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.variadicTupleSuffix*' :jvm:test --tests '*StreamCompilerTest.openTupleSpan*' --tests '*StreamCompilerTest.closedTuple*' --tests '*StreamCompilerTest.directionalTuple*' --tests '*StreamCompilerTest.nativeTupleAppendRejects*' --tests '*StreamCompilerTest.tupleReversal*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused wrapper exited 0 in 20 seconds. The follow-up adding
an open suffix type-narrowing case, first-bound overflow and a
Subsequence rejection exited 0 in 17 seconds. The packaged fixture
prints each terminal-only and crossing result and the statically
nonempty suffix's first element in all four package forms.

Seven original Ceylon resources in the staged checker JAR match
the pinned Git blobs. The reference checks verify the pinned native
branch order and oriented terminal dispatch.
[Original sources and native adaptation](../../IMPORTS.md#m96-native-tuple-span-across-a-terminal)

## 2026-11-21 frozen candidate and completion

The fresh offline wrapper exited 0 in **533.5184475 seconds**.
All **505 tests** passed, including 52 CLI, 297 JVM and 156 checker
tests, with zero failures, errors or skips. Three test identifiers
were added and all existing identifiers remain present.
[Completion command, environment and coverage](development-feedback.md#2026-11-21-m96-offline-completion)

Both 524-input manifests match SHA-256
`9db1040f6241448b0694f86dc6ddc16653479af76f47d23db21ae3d7dc9edd15`.
The wrapper log, timing, copied XML, input and test deltas and
provenance evidence are in `build/m96/`. The leading commit was
`d224a6880658266d491bc657070ea92c3a5856e3`.

~~~powershell
.\build\m96\probes.ps1
~~~

The span-only staged CLI and program exited 0 with empty stderr
and printed `2, 3, 5, 4, 1, 2, 3, 3, 2, 1, 2, 0, 0`, one
per line. The last two values verified the directional guards for
a negative prefix and a past-end suffix. The staged open-measure
and crossing-result spread probes each exited 1 with a source
location and no application directory.

Disassembly confirms that the first bound converts before the size
read, and that a crossing cut copies the prefix, dispatches to the
terminal span, constructs the Tuple and conditionally reverses it
in that order. M97 covers native measure across the same terminals.

## 2026-11-21 independent review round 1 and closure

**APPROVED.** Independent review matched all 524 inputs against M95
base `d224a6880658266d491bc657070ea92c3a5856e3`. The manifest SHA-256 is
`9db1040f6241448b0694f86dc6ddc16653479af76f47d23db21ae3d7dc9edd15`.
The offline suite passed 505 fresh tests in 533.5184475 seconds.

The reviewer ran a widened nullable variadic helper on a covariant
closed Tuple and on a joined input. The staged probe verified seam
and beyond-seam reads, descending crossing, widened Empty and
clipping at the signed maximum bound. Routing a descending result
through a helper to a new Tuple terminal received a located JVM
diagnostic and published no application.
