# M99 bind both halves in an immutable Tuple let

## 2026-11-21 implementation and focused validation

Implemented the [approved M99 scope](../../specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance)
from M98 commit `7ec5b19335a188a33380577ed33a4b94b5b62833`.

- A two-name Tuple let saves its checked fixed-pair RHS once.
  It then performs the existing indexed Tuple reads for positions
  0 and 1 and binds the resulting values in source order. The bound
  halves keep their checked types and possible owners.
- The effectful split prints its RHS marker once, then traverses
  both halves. A throwing RHS prints the preceding and RHS markers
  and stops before the following statement. Proxy halves fail on any
  access, and both bindings return their exact proxy references.
- A scalar pair retains distinct Integer and String locals.
  Execution also covers a nullable scalar position and both tagged
  sequence projections. A joined half still rejects mutable storage
  after destructuring. A possible Tuple half still rejects a second
  generic split.
- A three-name pattern over two elements produces a located
  checker error. Nested and variadic patterns, loop patterns
  and destructuring expressions remain outside the JVM subset.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.immutableTupleLet*' :jvm:test --tests '*StreamCompilerTest.tupleLet*' --tests '*StreamCompilerTest.tupleSplit*' :cli:test --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --tests '*CompileCommandTest.collectionCompositionBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The initial focused wrapper exited 0 in 25 seconds as reported by
Gradle and reused the checker result on identical inputs. The CLI
test runs the exact approved program in standalone and linked class
directories and as standalone and linked executable JARs. The linked
executable's manifest names the separately built runtime JAR. The
explicit linked JAR classpath is also exercised. All runs match the
approved 12-line oracle with empty stderr.

Seven Ceylon resources in the staged checker JAR match the pinned
Git blobs. The legacy compiler source check verifies one RHS
temporary followed by positional indexed reads.
[Legacy evaluation order and source provenance](../../IMPORTS.md#m99-immutable-tuple-pattern-statement)

## 2026-11-21 initial frozen candidate

Both 526-input manifests match SHA-256
`24d29590f6ec5df7efe3268f36e86b7813f8d34de2a115615fd842889d7cd142`.
The fresh offline wrapper exited 1 in **543.4920889 seconds**.
Of 516 tests, 515 passed and one failed. The JVM predecessor test
`admittedBatchChecksOnceAndRejectionDoesNotDuplicateWarnings`
found that the syntax gate let deprecated `value [x,y]`
destructuring reach the checker. The original contract rejects
that syntax before checking while retaining its parser warning.
The frozen inputs, timing, wrapper log and XML are in `build/m99/`.

## 2026-11-21 syntax admission correction

Syntax admission now permits the destructure subtree only within
an explicit `let` Tuple statement. Deprecated `value` syntax
and destructuring expressions retain their pre-semantic rejection.
The syntax gate still passes explicit Tuple statement patterns to
the checker, so three names over two elements receive the checker's
located arity error.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.immutableTupleLet*' :jvm:test --tests '*StreamCompilerTest.tupleLet*' --tests '*StreamCompilerTest.tupleSplit*' --tests '*JvmCompilerTest.admittedBatchChecksOnceAndRejectionDoesNotDuplicateWarnings' --tests '*JvmCompilerTest.originalSyntaxRejectionCollectsWholeBatchWithoutSemantics' :cli:test --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --tests '*CompileCommandTest.collectionCompositionBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The corrected focused wrapper exited 0 in 28 seconds as reported
by Gradle, including both predecessor admission checks.

## 2026-11-21 corrected frozen candidate and completion

The fresh offline wrapper exited 0 in **546.4485202 seconds**.
All **516 tests** passed, including 53 CLI, 304 JVM and 159 checker
tests, with zero failures, errors or skips. Five test identifiers
were added and all existing identifiers remain present.
[Completion command, environment and coverage](development-feedback.md#2026-11-21-m99-offline-completion)

Both 526-input manifests match SHA-256
`2df6c7b2ddb3572a315b162881d0cdce4841d06a974edc8877fdac1391467c97`.
The wrapper log, timing, copied XML, input and test deltas and
provenance are in `build/m99-final/`. The leading commit was
`7ec5b19335a188a33380577ed33a4b94b5b62833`.

## 2026-11-21 overnight stage oracle

~~~powershell
.\build\m99-final\stage.ps1
.\build\m99-final\probes.ps1
~~~

The staged source matches the approved batch-exit program. Each of
the four launches used `--limit-modules java.base`, exited 0, and
printed `0, 1, 2, 3, 4, 5, 3, 2, 1, 2, 3, 1` on separate lines with
empty stderr.

| Packaging | Execution |
| --- | --- |
| Standalone class directory | `java -cp ... Program` |
| Standalone executable JAR | `java -jar .../standalone.jar` |
| Linked class directory | Class directory plus the separately built runtime on the classpath |
| Linked executable JAR | `java -jar .../linked.jar`, with the runtime named in its manifest |

Per-form stdout and stderr files, commands, exit statuses and
archives are in `build/m99-final/`. The generated bytecode calls
the RHS once, stores its pair and reads positions 0 then 1 on the
saved receiver. The throwing RHS probe printed only `before` and
`rhs`, then exited 1 with ArithmeticException. The checker
rejected a three-name pattern at line 2 column 15 as having too
few assigned elements. The JVM owner proof rejected mutable
storage of a projected joined half at line 6 column 32. Both
rejections published no application.

## 2026-11-21 independent review round 1 and batch closure

**APPROVED.** Independent review matched all 526 inputs against M98
base `7ec5b19335a188a33380577ed33a4b94b5b62833`. The manifest SHA-256 is
`2df6c7b2ddb3572a315b162881d0cdce4841d06a974edc8877fdac1391467c97`.
The offline suite passed 516 fresh tests in 546.4485202 seconds.

The reviewer independently ran the exact overnight program in both
class-directory forms and both executable JAR forms. All four runs
matched the 12-line oracle and exited 0 with empty stderr. Bytecode
inspection confirmed one RHS call, a single saved receiver and
indexed reads of positions 0 and 1. A nested explicit `let`
executed successfully. A possible joined half from a mixed pair
relayed through a helper still received a located owner diagnostic
when assigned to mutable storage. Deprecated `value` destructuring,
loop patterns and discard-marker bindings remained rejected.

M99 closed the final stage and the M89–M99 overnight batch.
[Batch overview and open design decisions](../../PLAN.md#batch-status-and-open-scope)
