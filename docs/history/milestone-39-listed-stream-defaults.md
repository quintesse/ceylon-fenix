# M39 — listed stream literals and original Iterable.defaultNullElements

[Approved contract](../../specs/039-listed-stream-defaults.md) ·
[Closed M38 baseline](milestone-38-heterogeneous-reduce.md)

## 2026-11-19 investigation and scope approval

Closed M38 passed 384 fresh tests in 521.3959648 seconds. Its two-case union
transport covered values and reduction accumulators. Stream element admission
still required one admitted non-null type with optional Null.

The staged M38 compiler typechecked the retained mixed replacement example and
rejected stream element admission at line 25, column 5. It also typechecked the
combined listed-literal and replacement example in the M39 contract. Its JVM
backend rejected the literal at line 2, column 25. Neither compile published
output. The stream control compiled and ran under `java.base`. The focused
probes used the staged local CLI on Temurin 25.0.4.1.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/typecheck.java build/m39-investigation-3240c44f/listed-replace.ceylon
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m39-investigation-3240c44f/listed-replace-out --entry run build/m39-investigation-3240c44f/listed-replace.ceylon
~~~

`Iterable.max` offered a smaller aggregation increment using the existing
seeded iteration and Comparison work. `flatMap` and `expand` would require
stream-valued projections and nested cursor state. The original replacement
body already needs a virtual symbolic `map` call for same-type fallback. The
two-case extension makes its mixed results usable in existing stream pipelines.
The user approved adding positional listed literals to the replacement and
two-case stream scope on 2026-11-19.

## 2026-11-19 implementation and focused results

The verifier selects the unchanged `Iterable.defaultNullElements` and checks
its constrained parameter, virtual `map` call and callback binding identities.
The compiler lowers the verified call and defers the callback's null selection
until map requests an element. An exact source refinement uses the same slot
with a closed receiver and fallback. The unchanged `map` body is selected as a
dependency when the replacement is selected.

Listed literals preserve the checker's nonempty application. An exact
same-element `{E*}` boundary provides the permitted context, including
normalization of the checker's singleton null spelling. Each cursor tracks its
own position and evaluates the corresponding expression region only on that
pull. The fixture interleaves cursors and observes immutable local capture and
owning-instance state. Mutable local capture is outside the executable capture
model.

The focused command passed the existing checker, JVM stream and isolated CLI
tests. The expanded shared fixture verifies virtual map and replacement actuals,
receiver/fallback order, two-case primitive and reference transport, null
payloads, repeated Finished and short-circuit failure. The rejection cases
include discarded or retained wide replacement, wide reduction, a null
fallback and unsupported literal forms.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain
~~~

## 2026-11-19 listed projection follow-up

The initial frozen suite passed 384 tests in 521.6829445 seconds. Two subsequent
checked probes exposed an omitted producer case. An exact source `map` actual
returning `{collecting(null), collecting(2)}` and an exact Null-only replacement
actual returning `{fallback}` both reached the backend, which rejected the
owner's opaque result parameter at the literal. Listed producers now share the
same exact projection-result admission as comprehensions.

The first probe now prints `missing` and `2`. The second prints `42`. The
existing shared fixture covers a retained replacement dispatching through the
listed source `map` actual. The focused shared execution passed after the fix.
The earlier 482-input manifest, timed run and XML reports are archived under
`build/m39-validation/initial/`. The final candidate requires fresh timing.

## 2026-11-19 frozen validation and review handoff

The final candidate ran from the project root on Windows 11 10.0.26200 amd64,
Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **507.2171305 seconds**. All 384 tests ran freshly,
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or skips.
The test IDs match closed M38. The expanded stream cases run through the
existing test families. The 482 build and fixture inputs matched before and
after. Manifest SHA-256
`5688a46d8694a15ba01b412bc16b4382299896447bbca0bc46b9ea9a6b664088`
covers ten changed inputs from closed M38, with the source, native, build and
dependency inventories unchanged.

The isolated wrapper workspace had no legacy checkout or populated user home.
The public listed example, retained example and shared stream fixture matched
their 3-, 8- and 609-line oracles from class directories and executable JARs
under `java.base`. All six runs exited 0 with empty stderr. `jdeps` reported
`java.base` for each program. Discarded wide replacement, wide reduction,
explicit Null fallback and mutable lexical capture exited 1 with located
diagnostics, empty stdout and no publication. The isolated commands, oracles,
output streams and JAR hashes are in `build/m39-validation/product/` and match
the final staged distribution.

The 200 bundled original streams and 115 native descriptors retain their
verified bytes, including 110 unchanged native bodies and five documented
adaptations. The original replacement body executes at `Iterable.ceylon:1226`,
bringing the total to 57 original bodies, including 19 Iterable defaults,
across 27 complete files and five intact selected-body files. The manifest,
wrapper log, module XML, exact test inventory and package checks are recorded
under `build/m39-validation/`.
[Development feedback](development-feedback.md#2026-11-19-m39-listed-stream-defaults)

## 2026-11-19 fixes after independent review

The exact Null-only callback adapter now recovers the checked Null payload
from the erased slot. Iterator exhaustion remains the genuine Finished
singleton. The shared fixture exercises direct and retained null callbacks,
predicate counting, filtering, map, fold and reduce. A checked Null expression
widened to a boxed optional is evaluated before conversion. The fixture
observes that evaluation for both primitive and reference optionals.

Exact expression-bodied and shortcut `first` actuals use the existing erased
element-access getter slot. Both dispatch through a statically typed
`{Integer|String*}` receiver. On an empty cursor, inherited `last` returns
the value from the overridden `first`. An unrelated union-valued getter
continues to receive a located backend diagnostic.

All 16 staged slot probes passed. The existing JVM stream family and isolated
CLI test passed this focused command.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' :cli:prepareCompiler --offline --console=plain
~~~

The corrected candidate passed the canonical fresh offline command on Windows
11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **507.8885135 seconds**. All 384 tests ran freshly
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or
skips. The 482 frozen inputs matched before and after. Four inputs differ
from the previous candidate. Manifest SHA-256
`6051c325989ecbdcbcae6ec6af8e785439180be1bbe946ecf4cb167577ba5d51`.

The isolated class-directory and executable JAR runs under `java.base`
matched the 3-, 8- and 632-line oracles, all with exit 0 and empty stderr.
All five staged distribution JAR hashes match the final frozen validation.
The source and native retention checks passed with the same executable
credit and resource inventories. The wrapper log, XML, manifests and
isolated packaging evidence are under `build/m39-review-fixes/`.
[Development feedback](development-feedback.md#2026-11-19-m39-independent-review-fixes)

## 2026-11-19 second review fixes

Both directions of the exact stream callback bridge now carry Null. When
adapting a checked source refinement, the nested callback may pass an exact
Null argument into the original erased element slot. Ordinary erasure keeps
the existing presence check. Direct and retained replacement calls exercise
the virtual Null-only `map` actual, with separate coverage for the virtual
`any` and `fold` actuals.

Exact element-access properties use the checked result kind for supported
eager and constructor-backed storage. The declaration identity and signature
checks keep the same erased virtual getter slot. The fixture verifies one
initializer evaluation and both `first` and inherited `last` dispatch.
Unrelated union fields and constructor parameters still receive a located
backend diagnostic.

All 19 staged probes passed their expected outcomes. The neighboring cases
cover optional and union storage, exact Null `first` and `last`, Null-valued
effects and virtual exact Null `each`, `count`, `every`, `filter` and `reduce`.
The probe sources and results are under `build/m39-round3/`.

The focused run passed 14 stream tests, 28 reference-object tests and the
isolated CLI stream test.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' --tests '*ReferenceObjectCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' :cli:prepareCompiler --offline --console=plain
~~~

The frozen candidate ran from the project root on Windows 11 10.0.26200
amd64, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **508.1377682 seconds**. All 384 tests ran freshly,
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or
skips. All 482 frozen inputs matched before and after. Four inputs differ
from the previous candidate. Manifest SHA-256
`89c06513f8f7b528e3de8764d8a1bb9c54baebdaff3233c716540114a94ac11f`.

The public listed, retained and expanded shared programs matched their 3-,
8- and 652-line oracles under `java.base` from both class directories and
executable JARs, with exit 0 and empty stderr. All five staged distribution
JAR hashes matched the frozen run. Source credit and resource inventories
match the previous candidate. The timing, tests, manifests and isolated
product results are under `build/m39-round3/`.
[Development feedback](development-feedback.md#2026-11-19-m39-second-review-fixes)

## 2026-11-19 independent review round 3

Verdict **CHANGES REQUIRED** from the retained independent Sol 6.2 High
reviewer. The reviewer verified the 482 frozen inputs, five distribution JAR
hashes, all 384 test results and the three class-directory and JAR oracles.
Independent probes verified both round-2 fixes and stored reference identity
for `A|B|Null`.

1. An inherited replacement on `{String?*}` fails to invoke an exact source
   `map<T>(T collecting(String? n))` override. The reverse checked callback
   adapter still fences `NULLABLE_STRING -> ERASED`. Allow this adaptation at
   the exact stream refinement boundary and verify direct and retained calls.
2. An exact replacement override returning `{for (n in this) n else replacement}`
   fails for `String?` elements. The replacement branch proves presence and
   then converts through the ordinary boundary, which rejects nullable to
   present String. Apply the presence proof and verify direct and retained
   calls with both null and present payloads.

Both reproducible sources in `build/m39-round3-review/` typecheck, report a
located backend error and publish no output. The three default review rounds
are exhausted. M39 remains open pending user direction, and the reviewed
candidate is uncommitted.

## 2026-11-19 fourth candidate and nullable-text fixes

The checked reverse callback adapter now carries the exact nullable String
argument through the erased stream slot. Ordinary scalar erasure still applies
its presence fence. The exact replacement body reads its saved nullable String
as a present String inside the branch guarded by its null test. The saved
expression is evaluated once.

Both review repros passed through the staged compiler and ran under
`java.base`. The shared fixture exercises virtual map and replacement actuals
with both null and present text. Direct calls use a text fallback. Retained
calls use an integer fallback and transport the resulting two-case union.
The adjacent 48-line probe covers direct and retained calls on both virtual
map and replacement actuals for nullable Integer, Byte, Float, Boolean,
source references and two-case unions. The sources and results are under
`build/m39-round4/`.

The focused run passed 14 stream tests, seven nullable-text tests and the
isolated CLI stream test. The nullable-text family checks ordinary non-null
consumption of unchecked values.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' --tests '*NullableTextCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' :cli:prepareCompiler --offline --console=plain
~~~

The frozen candidate ran from the project root on Windows 11 10.0.26200
amd64, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **520.8596117 seconds**. All 384 tests ran freshly
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or
skips. All 482 inputs matched before and after. Three inputs differ from
round three. Manifest SHA-256
`0d36a427460ad9cc2f7651a7c3015fc7c69a768ec9f77b3562540975ec416f5d`.

The public listed, retained and shared programs matched their 3-, 8- and
664-line oracles from class directories and executable JARs under
`java.base`. All six runs exited 0 with empty stderr. The five staged
JAR hashes match the frozen run. Source credit and resource inventories
match the previous candidate. Test XML, timing, manifests and isolated
product results are under `build/m39-round4/`.
[Development feedback](development-feedback.md#2026-11-19-m39-fourth-candidate)

## 2026-11-19 independent review round 4

Verdict **APPROVED** from the retained independent Sol 6.2 High reviewer.
All 482 current inputs match the before and after manifest at SHA-256
`0d36a427460ad9cc2f7651a7c3015fc7c69a768ec9f77b3562540975ec416f5d`.
The reviewer verified all five staged and isolated JAR hashes, all 384 fresh
test results and the paired 3-, 8- and 664-line `java.base` product oracles.

Both nullable String reproductions passed independent direct and retained
CLI calls. An effectful owning-instance replacement ran twice, with one
receiver and fallback evaluation, one nullable expression evaluation per
payload on each traversal, and preservation of both empty and present String.
Unrelated same-named numeric defaulting and unchecked Java String consumption
still produced located diagnostics and no publication. The probes are under
`build/m39-round4-review/`.

Phase **awaiting user closure**. The approved candidate is uncommitted.

## 2026-11-19 milestone closure

The user accepted the independent approval and authorized closure and commit.
**M39 is closed.** [Approved contract](../../specs/039-listed-stream-defaults.md)

Closure verified the current and staged code, build, test and fixture inputs
against the reviewed inventory. All 482 paths match manifest SHA-256
`0d36a427460ad9cc2f7651a7c3015fc7c69a768ec9f77b3562540975ec416f5d`.
The closure verification is under `build/m39-round4/closure/`.

The matching reviewed offline run passed 384 fresh tests in 520.8596117
seconds, with zero failures, errors or skips. The public listed, retained and
shared programs matched their 3-, 8- and 664-line output oracles from class
directories and executable JARs under `java.base`, with exit 0 and empty
stderr. Source credit is 57 original bodies, including 19 Iterable defaults,
across 27 complete files and five intact selected-body files.

[Canonical validation](#2026-11-19-fourth-candidate-and-nullable-text-fixes) ·
[Independent approval](#2026-11-19-independent-review-round-4)
