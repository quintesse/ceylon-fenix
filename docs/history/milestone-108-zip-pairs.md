# M108 execute original `zipPairs`

## 2026-11-22 implementation and focused validation

Implemented the [approved M108 scope](../../specs/jvm-paired-streams-proposal.md#milestones-and-acceptance)
from M107 commit `69c3b3097032231a30b1b26f284505e2505c7438`.

- The pinned `zipPairs` declaration calls the original checked
  `mapPairs` and uses its own two-parameter Tuple callback. The
  compiler follows that declaration dependency when only `zipPairs`
  is named. The specialized mapper keeps the ordered Tuple result
  shape in its application key alongside the checked input absences.
- Exact `[String,Integer]` and `[Integer,Integer]` results traverse
  in source order. The result from two nonempty inputs passes through
  a direct nonempty helper and widens on immutable assignment. The
  mixed-absence case retains its checked possibly empty result.
- The fixture covers deferred element effects, independent replay,
  a shorter left input, empty inputs in either position, and a fresh
  Tuple for each yield across independent cursors. An ordinary scalar
  `mapPairs` call also executes in the same program. Wider input types,
  direct Tuple-producing `mapPairs` callbacks, `zipEntries`, and `zip`
  receive located JVM diagnostics with fresh output absent.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' --tests '*StreamProtocolTest.zipPairsKeeps*' :jvm:test --tests '*StreamCompilerTest.zipPairs*' --tests '*StreamCompilerTest.mapPairs*' --tests '*StreamCompilerTest.fixedPairStreams*' :cli:test --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The corrected focused run passed. A staged compile naming only
`zipPairs` ran through a typed nonempty helper under
`--limit-modules java.base` and printed `a`, `1`, `b`, `2`. Its
source map traces the callback to `zip.ceylon` line 56 and the
mapping cursor to `pairs.ceylon` line 50. Evidence is in `build/m108/`.

No original library source imports or adaptations were needed.
The existing `zip.ceylon` is 3201 bytes at SHA-256
`c663c4316301463392a4766d2d992e63ef4a09404efceea35fce4e20f69310fb`
and Git blob `76a74f7b79118eeb95a9c8855424efa19d0ac846`.
The existing `pairs.ceylon` is 8034 bytes at SHA-256
`731d5406f9aa8f17502c13dd89f9bcf254dde2c7a6387a9ce90a0f414449dce3`.
Both original resources in the staged typechecker JAR match these
bytes. The staged comparison is in `build/m108/staged-provenance.log`.

## 2026-11-22 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **550.3641983
seconds**. All **536 tests** passed, including 53 CLI, 320 JVM
and 163 checker cases, with zero failures, errors or skips.
Three identifiers extend the prior 533.

Both 537-input manifests match SHA-256
`124fb7cd460274fa2b42c87bbf890f3b8d87144f2352aeadd194f2082aa6f912`.
The wrapper log, timing, copied XML, test and input deltas,
and staged evidence are in `build/m108/`.
[Completion command and environment](development-feedback.md#2026-11-22-m108-offline-completion)

## 2026-11-22 independent review round 1 and closure

**APPROVED.** The independent reviewer matched all 537 frozen input
paths and confirmed all 536 tests passed within the time limit.

A staged executable JAR with the linked runtime preserved lazy
construction, ordered replay, the unmatched left pull when the right
input was empty, and exception timing on the right input. Repeated
applications shared a specialization. The probe emitted seven bodies
across both functions, including the ordinary scalar mapper and the
two distinct ordered tuple shapes. Source maps identify both pinned
owners and the reviewer confirmed that the copied compiler JAR
contains their original bytes.

Covariant position widening checked successfully and then received
a located JVM diagnostic at line 1, column 36. The compile exited 1
with fresh application output absent. Review commands and results
are in `build/m108/review/probes.log`.

## 2026-11-22 lazy stage checkpoint

M105–M108 are closed. Original `mapPairs` produces replayable scalar
streams, and original `zipPairs` reuses it for exact ordered pair
results. The staged linked run confirms both implementations and
checked absence across the existing direct helper boundary.

M109 can use this pair transport for the single-source traversal
in `Iterable.paired`. Its separate acceptance checks cover the initial
pull at cursor creation, one further pull per pair, and the original
Empty and Singleton overrides. M110 adds direct pair binding in the
loop and runs the combined CLI exit program.
