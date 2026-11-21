# M107 traverse listed streams of fixed pairs

## 2026-11-22 implementation and focused validation

Implemented the [approved M107 scope](../../specs/jvm-paired-streams-proposal.md#milestones-and-acceptance)
from M106 commit `d14f086612c76b2c659530508993542fda6ed76d`.

- Listed streams transport exact closed two-position Tuple elements.
  The checked element keeps its ordered position types through
  direct helpers, immutable widening and cursor traversal. The
  supported cases include `[String,Integer]`, `Integer[2]` and
  nullable Integer positions. Each listed expression must match
  the stream's checked pair type.
- A nonempty helper returns the listed pair stream, an immutable
  local widens it, and M99 `let` extracts each pair. Construction
  and opening produce no positional effects. The first traversal
  breaks after one pair. Replay evaluates each positional expression
  from left to right and a direct cursor pull produces one pair.
- Transport uses the existing fixed Tuple carrier and the original
  Finished singleton. The use proof follows the stream separately
  from sequence-valued Tuple pairs. Located JVM rejections cover
  materialization, queries, arbitrary source producers, covariance,
  and nested, open or wider element shapes.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.fixedPairStreamTraversal*' :jvm:test --tests '*StreamCompilerTest.fixedPairStreams*' --tests '*StreamCompilerTest.tupleLet*' --tests '*StreamCompilerTest.mapPairs*' :cli:test --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused wrapper passed in 16 seconds as reported by Gradle.
The checker confirmed `String` and `Integer` before and after
destructuring. Staged embedded and linked class directories ran
the fixture under `--limit-modules java.base` and matched the
same 24-line stdout. The linked run used the separately built
boxed Integer runtime. Library source imports and adaptations
total zero. Evidence is in `build/m107/`.

## 2026-11-22 initial frozen candidate

The fresh offline wrapper exited 1 in **549.9102478 seconds**.
Of 533 tests, 532 passed and one failed. The existing
`sequencePairsRejectUnprovedUsesAndJoinedPositionEscapes` test
caught standalone `Integer[02]` admitted by the new pair-stream
length rule. Both initial 535-input manifests match SHA-256
`8a532bb4f2ccc88f5a215610e8bc980fe1414e3f8c90c36fc19eaf31a6b370eb`.
The wrapper log, timings and copied XML are in `build/m107/`.

## 2026-11-22 fixed-length syntax correction

The scalar fixed-length shorthand is admitted only when its
syntax node writes the element of a checked Iterable or Iterator
pair stream. The existing standalone sequence-valued pair
admission still applies. The focused run reran the predecessor
case and both pair-stream tests. The positive fixture exercises
`{Integer[2]*}` and `Iterable<Integer[2],Null>`.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.fixedPairStreamTraversal*' :jvm:test --tests '*StreamCompilerTest.fixedPairStreams*' --tests '*StreamCompilerTest.sequencePairsRejectUnprovedUsesAndJoinedPositionEscapes' --tests '*StreamCompilerTest.tupleLet*' --tests '*StreamCompilerTest.mapPairs*' :cli:test --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The corrected focused wrapper passed in 19 seconds as reported
by Gradle. A standalone `Integer[2]` declaration checked and
then received the located JVM diagnostic at line 2, column 14.
The compile exited 1 with fresh output absent. The corrected
staged embedded and linked runs match the original 24-line stdout.
Evidence is in `build/m107-final/`.

## 2026-11-22 corrected frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **547.2774386
seconds**. All **533 tests** passed, including 53 CLI, 318 JVM and
162 checker cases, with zero failures, errors or skips. Three new
identifiers extend the prior 530.

Both 535-input manifests match SHA-256
`de63a0a63f7ac7b90f799a5a5f7a82c8d56938a8d80938317e2745ac5dd019b4`.
The wrapper log, timing, copied XML, test and input deltas,
and staged evidence are in `build/m107-final/`.
[Completion command and environment](development-feedback.md#2026-11-22-m107-offline-completion)

## 2026-11-22 independent review round 2 and closure

**APPROVED.** Round 1 identified the standalone shorthand
regression. Round 2 matched all 535 corrected inputs and confirmed
533 passing tests. A staged executable JAR carried pairs through
helpers and widening, interleaved independent cursors, and
preserved nullable positions, construction effects and ordered
reads.

Aliased materialization and a pair comprehension checked and
then received located JVM diagnostics. Standalone scalar shorthand
received a located error on both M106 and corrected M107. The
rejected compilations exited 1 with fresh application output absent.
Review commands and output are in `build/m107/review/probes.log`.

The reviewed staged `Tuple.ceylon` and `pairs.ceylon` match the
M106 source bytes. The former is 6689 bytes at SHA-256
`e5a4d7eb5f893c0626e243531c6770edfb4c5532084f1765c124a1d3315f0735`.
The latter is 8034 bytes at SHA-256
`731d5406f9aa8f17502c13dd89f9bcf254dde2c7a6387a9ce90a0f414449dce3`.

M107 is closed. M108 uses this reviewed pair-stream transport.
