# M38 — heterogeneous unions and original Iterable.reduce

[Approved contract](../../specs/038-heterogeneous-reduce.md) ·
[Closed M37 baseline](milestone-37-stream-coalesced.md)

## 2026-11-18 implementation and focused validation

The user approved implementation, validation and independent review of M38
on closed M37, commit `77986f1171daff4e9e07b374fa19280e46ac0af5`. The planning
probe established that the public example passed the baseline typechecker and
failed JVM compilation before output publication.

The JVM backend gives each admitted closed union its normalized case set and
nullability. Numeric payloads reuse the private Integer, Float and Byte boxes.
Reference payloads retain source identity. Type guards snapshot the operand
once and recover the checked case or complement inside the selected branch.
Finished continues to use singleton identity, so a null payload can seed or
participate in a reduction.

The pinned checked `reduce` body uses the existing statement, loop and callable
lowering. The verifier checks the original owner and method type parameters,
iterator acquisition, both `next` calls and Finished guards, the accumulation
assignment and callback inputs, and the Absent check and its narrowed null
return. A closed invocation substitutes Element and Result at the boundary.
An exact alpha-renamed source actual shares the virtual slot and adapts the
callback at that boundary. The checked declaration identity selects the body
for emission.

The focused command passed from the project root on Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' --tests '*ReferenceObjectCompilerTest.unsupportedSingletonShapesAndObjectOperationsFailBeforeEmission' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain
~~~

The shared fixture exercises empty, singleton and multiple elements, homogeneous
collapse, a null seed and a null callback result, concrete and interface
dispatch, a retained reduce method and exact callback, reference identity,
different boxed numeric cases, signed zero, mutable and let locals, and an
effectful negated guard. The failure tests check the iterator trace through
the second pull and propagation from the callback before a third pull. They
exercise frontend callback errors, wider stored callables, three non-null cases,
heterogeneous stream elements, nonempty streams and unsupported exact-case
tests in unused bodies. The CLI runs the shared fixture as classes and as an
executable JAR under `java.base`. Its unsupported guard case checks exit 1, a
located diagnostic, empty stdout and absent publication.

The 200 bundled Ceylon streams compare byte for byte with the M37 baseline and
pinned upstream. The native ledger verifies 115 descriptors, 110 unchanged
bodies and five previously recorded adaptations. The unchanged reduction adds
one body, giving 56 original bodies including 18 Iterable defaults across 27
complete unchanged files and five intact selected-body files.


## 2026-11-18 obsolete numeric rejection inputs

The first timed wrapper ran the 40 CLI and 233 JVM tests and exited 1 at
530.3141319 seconds before the checker task. One JVM test failed because the
M30 numeric rejection batch still expected `Float|Integer|Null` and
`Byte|String|Null` declarations to fail. The batch now grants each declaration
a third non-null case to check the approved ceiling and retains its per-source
location and publication assertions. The existing affected Gradle test passed.
Only `GenericReferenceCompilerTest.java` changed between the frozen inputs.
The first run and input delta are saved under `build/m38-validation/attempt-1/`
and `build/m38-validation/input-delta-from-attempt-1.json`.


## 2026-11-18 frozen validation and independent review handoff

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, the following command ran from the project root.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
~~~

The wrapper exited 0 in **600.281172 seconds**. All 384 tests executed
freshly: 40 CLI, 233 JVM and 111 checker, with zero failures, errors or
skips. The test IDs match M37. Existing test families gained the M38
success and failure cases described above. The run exceeded the strict
under-600-second requirement by 0.281172 seconds. Timing validation stays
open while independent review examines the candidate.

The XML test-class wall envelopes were 139.426 seconds for CLI, 396.448
for JVM and 60.998 for checker, compared with 131.692, 390.923 and 58.617
for the accepted M37 sample. Module startup and reporting accounted for
about 3.4 seconds. The difference was spread across executing test
classes. The timing comparison is in
`build/m38-validation/timing-comparison.json`.

All 482 frozen inputs match before and after the wrapper. The inventory's
SHA-256 is `1aa5e1d574fb75a2538fc563fb6c623ff08b6829a228160363c43a9d6dbd45fe`.
Use `build/m38-validation/candidate-summary.json` for the complete worktree
inventory identity and `candidate-files.json` for per-file hashes.
The same directory contains the wrapper timing, module XML, test ID delta,
source pins and staged-resource comparison.

The staged source launcher compiled the five-line public example and the
535-line shared fixture in an isolated workspace without a legacy sibling.
Each matched its oracle under `java.base` from both the class directory and
the executable JAR, with exit 0 and empty stderr. `jdeps` reported
`java.base` for both. The isolated launcher also reported three non-null
cases at line 1, column 13, a non-case test at 1:43 and a frontend callback
mismatch at 1:54. Each exited 1 with empty stdout and absent output.
Commands, exact JAR hashes and traces are in
`build/m38-validation/product/results.json`. All staged library and native
entries compared equal to the corresponding frozen source resources.

[Independent review handoff](../../specs/038-heterogeneous-reduce-review-handoff.md)


## 2026-11-18 independent review round 1

**Changes required.** The reviewer reproduced two backend failures on checked
programs and found stale usage text. Flow narrowing could represent the
remaining Boolean case as the model's genuine `true|false` pair. The backend
treated the pair as separate union cases, which rejected complements such as
`true|false|Null` and `true|false|Integer`. An inferred conditional expression
with a literal `false` branch also failed inside an explicitly declared
`Boolean|Integer` result. A separate finding showed that direct and retained
reduce invocations rejected an inline null-only lambda with exact parameters
and an explicit nullable Result. The usage guide still described heterogeneous
numeric unions as unsupported and counted seventeen Iterable defaults.

The repair normalizes the complete Boolean pair and the genuine null case
before carrier selection and exact guard matching. Conditional expressions
may carry a literal Boolean branch in an admitted heterogeneous carrier.
A stored callable still uses its checked signature. At a nullable reduction,
an inline callback can use the exact contextual result even when its inferred
return is the null case. Direct calls identify the verified reduce family.
Retained calls identify the closed reduction signature by the exact relation
between callback inputs, callback output and method result. Both paths still
verify exact callback arguments. The usage guide now describes the admitted
numeric cases and counts eighteen defaults.

The shared stream fixture adds nested positive and negative guards, a
Boolean-literal conditional, and direct and retained null-only reducers.
The rejection batch checks wider callback inputs at both sites and prevents
the transient literal branch from changing a stored callable signature.
Round-1 artifacts, including its complete suite and staged probes, remain
under `build/m38-validation/` and `build/m38-review-round1/`.


## 2026-11-18 round-2 validation and handoff

The focused checker, JVM stream and real CLI cases passed this command.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain
~~~

The frozen run from the project root on Windows 11 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1 used:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
~~~

The wrapper exited 0 in **608.7832379 seconds**. All 384 tests ran freshly,
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or
skips. Test IDs match M37 and M38 round 1. The run exceeded the strict under-600-second requirement by 8.7832379 seconds. Timing remains open.

Test-class wall envelopes were 136.868 seconds for CLI, 408.463 for JVM
and 60.006 for checker. Over round 1 the JVM envelope increased about 12
seconds, while CLI and checker envelopes decreased. The slower JVM class
times included unrelated compiler and nullable-text cases. Startup and
reporting were stable. See `build/m38-validation-round2/timing-comparison.json`.

All 482 frozen inputs matched before and after. The SHA-256 of the manifest
is `ac32fc93173aa3e8c60ebcf207c8ff87ccf8a08978c8aa5a3e02c26e6630e816`. The four changed frozen inputs from round 1 are
`ScalarLowering.java`, `StreamCompilerTest.java` and the shared stream
fixture and oracle. All 200 bundled source streams matched M37 and the
pinned upstream, including the staged resources. The native ledger still
verifies 115 descriptors, 110 unchanged bodies and five recorded adaptations.
Compiled source credit remains 56 bodies, including 18 Iterable defaults,
across 27 complete unchanged files and five intact selected-body files.

The staged launcher replayed the public and expanded shared fixture in an
isolated workspace without a legacy sibling. Their five- and 543-line
oracles matched under `java.base` in both the class directory and executable
JAR with exit 0 and empty stderr. The individual Boolean guard, Boolean
conditional and inline reducer review reproducers also ran successfully.
Located unsupported and ill-typed probes exited 1 with empty stdout and
absent output. Use `build/m38-validation-round2/product/results.json` for
commands, JAR hashes and outputs and `candidate-summary.json` for the exact
worktree identity. [Round-2 review handoff](../../specs/038-heterogeneous-reduce-review-handoff.md#round-2)


## 2026-11-18 independent review round 2

**Changes required.** The reviewer verified the round-1 fixes and reproduced
one remaining conditional-expression case. In a declared `Boolean|Integer`
result, a nested conditional whose two branches both return `false` still
failed. Its checked result was the genuine Boolean singleton, and its lowered
value already used the Boolean carrier. The outer conditional had required
a Boolean literal at that position and rejected the nested expression.

The fix admits a branch by its exact checked singleton type and its lowered
Boolean carrier. The substitution applies to the conditional expression's
physical carrier. The checked types used by declared and stored callable
signatures stay exact. The shared fixture now expects `false` and `5` from
the two outer branches, alongside the existing singleton-signature rejection.
The original review input is
`build/m38-review-round2/boolean-nested.ceylon`.


## 2026-11-18 round-3 validation and handoff

The focused checker, JVM stream and real CLI cases passed this command.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain
~~~

The frozen run from the project root on Windows 11 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1 used:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
~~~

The wrapper exited 0 in **614.018896 seconds**. All 384 tests ran freshly,
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or
skips. The test IDs match previous rounds. The run exceeded the strict under-600-second requirement by 14.018896 seconds. Timing remains open.

Test-class wall envelopes were 155.687 seconds for CLI, 393.260 for JVM
and 61.582 for checker. The changes from round 2 were cli +18.819 s, jvm -15.203 s, typechecker +1.576 s.
The CLI test for the expanded stream fixture grew 1.286 seconds. Most
of the CLI difference was spread across other cases, while the JVM envelope
fell by 15.203 seconds. The XML timestamps and task envelopes are in
`build/m38-validation-round3/timing-comparison.json`.

All 482 frozen inputs matched before and after. Manifest SHA-256
`9a37c1c7300c8a546086d258e41c94b08d33adfefef14a6034ba556e892fc24e` covers the three frozen path changes since round 2:
`ScalarLowering.java` and the shared stream fixture and oracle.
All 200 original resources still match M37 and the pinned upstream,
including the staged JAR entries. The 115 native descriptors still account
for 110 unchanged bodies and five historical adaptations. Compiled source
credit remains 56 bodies including 18 Iterable defaults, across 27 complete
unchanged files and five intact selected-body files.

The isolated launcher used a workspace without a legacy sibling. Both the
five-line public and 545-line shared outputs matched with exit 0 and empty
stderr under `java.base` from class directories and executable JARs.
The standalone round-2 reproducer emitted `false` and `5`. The earlier
review probes passed, and the three staged rejections exited 1 with
located diagnostics, empty stdout and absent output.
See `build/m38-validation-round3/product/results.json` for the commands,
outputs and JAR hashes and `candidate-summary.json` for the frozen delivery.
[Round-3 review handoff](../../specs/038-heterogeneous-reduce-review-handoff.md#round-3)

## 2026-11-18 independent review round 3

**CHANGES REQUIRED.** The independent Sol high reviewer verified the round-3
candidate and frozen-input manifests, 384 passing test results, and the
5-line public and 545-line shared class-directory and JAR oracles under
`java.base`. The round-2 reproducer, Boolean guards and inline-null reducers
passed. A widened callback still produced its located diagnostic.

A checked `Boolean|Integer` conditional still fails when its inner branch
already carries the union. The reproducer in
`build/m38-review-round3/nested-union-branch.ceylon` combines
`if (ret) then false else 5` with an outer `else 6`. Lowering rejects the outer
expression without publishing output. The fix must retain exact declared
and callable signatures and verify all three outputs, `false`, `5` and `6`.

The wrapper elapsed time of 614.018896 seconds remains above the current
under-600 limit. The default three review rounds are exhausted. M38 remains
open pending user direction. Production and test inputs remain the reviewed
round-3 inputs.


## 2026-11-18 round-4 fix

The user authorized a fourth review round. The conditional join now recognizes
each genuine checked Boolean singleton contributed by a branch that already
lowers to Boolean, an admitted union containing Boolean, or the existing
nullable Boolean carrier. When a nested branch has a checked union, the
singleton must be one of its normalized cases. The existing two-case
limit and checked declared and callable identities still apply.

The shared fixture covers the original `false`, `5`, and `6` reproducer,
a deep nullable branch, and branches that independently carry a Boolean and
Integer union. The rejection batch covers a composed third non-null case.
Existing guard, callback, sentinel, and reduction checks still run.


## 2026-11-18 round-4 validation and handoff

The focused checker, JVM stream and real CLI cases passed this command.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain
~~~

The frozen run from the project root on Windows 11 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1 used:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
~~~

The wrapper exited 0 in **608.2303175 seconds**. All 384 tests ran freshly,
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or
skips. The test IDs match previous rounds. The run exceeded the strict under-600-second requirement by 8.2303175 seconds. Timing remains open.

Test-class wall envelopes were 150.671 seconds for CLI, 385.704 for JVM
and 68.288 for checker. The changes from round 3 were cli -5.016 s, jvm -7.556 s, typechecker +6.706 s.
Both execution modules were faster than in round 3, while the checker
envelope grew despite identical checker inputs. The complete timing
comparison is in
`build/m38-validation-round4/timing-comparison.json`.

All 482 frozen inputs matched before and after. Manifest SHA-256
`6cb3c5918f24f51ff351eb882c1c50dc371b1a91c58a0e22ff77f0d9fd4aba51` covers the four frozen path changes since round 3:
`ScalarLowering.java`, `StreamCompilerTest.java`, and the shared stream
fixture and oracle. All 200 bundled sources still match M37 and pinned
upstream, including their staged JAR entries. The 115 native descriptors
still account for 110 unchanged bodies and five historical adaptations.
Compiled source credit remains 56 bodies including 18 Iterable defaults,
across 27 complete unchanged and five intact selected-body files.

The isolated launcher used a workspace without a legacy sibling.
Both class-directory and executable JAR runs matched the five-line public
and 554-line shared outputs under `java.base` with exit 0 and empty stderr.
The round-3 composition reproducer emitted `false`, `5`, and `6`. The
symmetric effectful case evaluated the nested call once on the selected
path. Earlier review probes passed. All three staged rejection runs
exited 1 with located diagnostics, empty stdout and absent output.
See `build/m38-validation-round4/product/results.json` for commands,
outputs and JAR hashes and `candidate-summary.json` for the exact delivery.
[Round-4 review handoff](../../specs/038-heterogeneous-reduce-review-handoff.md#round-4)

## 2026-11-18 independent review round 4

**CHANGES REQUIRED.** Completion timing was the only finding. The independent
Sol high reviewer verified the candidate and frozen input manifests, all
384 passing tests, and the 5-line public and 554-line shared class-directory
and executable JAR oracles under `java.base`.

The round-3 reproducer printed `false`, `5` and `6`. Additional probes passed
for nested nullable unions, branch evaluation, exact narrowing and direct and
retained null-only reducers. Widened callbacks and three-case unions still
produced located diagnostics. The reviewer found no remaining behavioral
defects in the approved scope.

The wrapper took 608.2303175 seconds, exceeding the current limit by 8.2303175
seconds. M38 remains open pending user direction on the timing requirement.
Production and test inputs remain the reviewed round-4 inputs.


## 2026-11-19 M38 canonical parallel validation

The user kept the strict under-600-second limit and authorized a global
limit of two Gradle workers for the maintained incremental suite. The
existing per-task test fork settings, JUnit threading policy and clean
completion command stay in effect. The earlier instrumented comparison
ran in 468.7717671 seconds and used isolated report output and information
logging. This canonical run uses the normal module reports.

From the project root on Windows 11 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **521.3959648 seconds**. All 384 tests executed
freshly, including 40 CLI, 233 JVM and 111 checker tests. The test IDs match
round 4, with zero failures, errors or skips. The real CLI suite exercised
class-directory and executable JAR runs. The result meets the strict under-600-second requirement by 78.6040352 seconds.

The XML intervals show concurrent test classes across these projects:
cli with jvm for 156.125 seconds, jvm with typechecker for 77.490 seconds. The round-4 sequential invocation
took 608.2303175 seconds on the same inputs. The canonical command reduced
measured wrapper time by 86.8343527 seconds. The exact start
and end timestamps are `2026-11-18T23:55:21.7035500+01:00` and `2026-11-19T00:04:03.1047465+01:00`.

All 482 reviewed compiler, build, test and fixture inputs match the
round-4 manifest byte for byte before and after the invocation.
The manifest SHA-256 is `6cb3c5918f24f51ff351eb882c1c50dc371b1a91c58a0e22ff77f0d9fd4aba51`. The staged distribution hashes
also match round 4, so the earlier isolated public and 554-line shared
class-directory and JAR evidence applies to these binaries.

The command and wrapper log, copied standard XML reports, timing analysis,
test inventory and candidate manifests are in
`build/m38-validation-parallel/`. The timing result awaits independent
verification. [Timing handoff](../../specs/038-heterogeneous-reduce-review-handoff.md#canonical-timing)

## 2026-11-19 independent verification of canonical timing

**APPROVED.** The round-4 reviewer verified that the maintained parallel
offline command ran all 384 reviewed test IDs freshly in 521.3959648 seconds,
78.6040352 seconds under the limit. Reports showed at most two concurrent
test classes and included real CLI, JAR and transactional failure coverage.

All 482 frozen inputs and staged compiler JARs matched round 4. Independent
class-directory and executable JAR replays of the 5-line public and 554-line
shared fixtures under `java.base` matched their output and exited with empty
stderr. The clean validation command was unchanged. This resolves the sole
round-4 finding. M38 awaits user authorization for closure and commit.


## 2026-11-19 milestone closure

The user accepted the independent approval and authorized closure and commit.
**M38 is closed.** [Approved contract](../../specs/038-heterogeneous-reduce.md)

Closure matched all 846 reviewed paths and all 482 frozen code, build, test
and fixture inputs. The two approval documentation changes were reconciled
by reconstructing their reviewed bytes and matching their SHA-256 hashes.
The staged implementation matched the same frozen manifest. The closure
inventories are in `build/m38-validation-parallel/closure/`.

Closure reuses the independently verified canonical run on the same inputs.
All 384 tests ran freshly in 521.3959648 seconds with exit 0 and zero
failures, errors or skips. The wrapper finished 78.6040352 seconds under
the 600-second limit. The independent public five-line and shared 554-line
replays matched in class-directory and executable JAR launches under
`java.base`, with empty stderr. Source credit is 56 original bodies,
including 18 Iterable defaults, across 27 complete files and five intact
selected-body files.

[Canonical validation](#2026-11-19-m38-canonical-parallel-validation) ·
[Independent approval](#2026-11-19-independent-verification-of-canonical-timing)
