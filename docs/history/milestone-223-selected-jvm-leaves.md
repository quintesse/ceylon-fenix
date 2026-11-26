# M223 selected JVM leaves

Implemented 2026-11-26 from `13a9d190e7fe60c354202197af7a3ce9db05cb68`.
[Approved R4.2 batch](../../PLAN.md#approved-r42-batch--m223m225) ·
[Contract](../../specs/r4-selected-jvm-leaves.md) ·
[Usage](../usage/jvm-language-library.md#build-the-jvm-leaves-from-a-pinned-source-export)

## Selection and mixed emission

The trusted source checker verifies all 257 pinned streams and analyzes
the 223 declaration units in one model. The body verifier attaches to
that model's existing `java.base` declarations. The declaration
selection associates each verified body with its branch, linked header
and platform use by tree identity. The selected-export builder passes
the same bodies to the existing Java emitter. The ordering bootstrap
supplies supporting Ceylon owners, with existing native Java inputs and
metadata. JDK 25 compiles the generated and native inputs in isolation.
The builder verifies linkage and payloads, then publishes the JAR and
selection report together in a new directory.

| Source | Header / JVM body / member line | Checked Java member | Emitted JVM method |
| --- | --- | --- | --- |
| `identityHash.ceylon` | 14 / 17 / 22 | `java.lang.System.identityHashCode(Ljava/lang/Object;)I` | `ceylon.language.identityHash_.identityHash(Ljava/lang/Object;)J` |
| `infinity.ceylon` | 22 / 24 / 29 | `java.lang.Double.POSITIVE_INFINITY:D` | `ceylon.language.infinity_.get_()D` |

## 2026-11-26 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*VerifiedLanguageSourceSetTest' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsAlteredOrMissingPinnedJvmLeafInputsBeforeStaging' :cli:test --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' --tests '*CompileCommandTest.selectedJvmLeavesRejectInvalidPinsBeforePublication' --offline --no-build-cache --console=plain --max-workers=4
~~~

Six focused cases passed. Three checker cases exercised the complete
selection and source pin or admission failures. The expanded whole-source
case checked identity for leaf headers, bodies, returns, the argument,
the scoped imports, the platform uses and their corresponding branch
records. The historical bundled-leaf refusal case passed. The staged
CLI built the selected-export JAR and kept the historical missing-runtime
and payload-fingerprint refusals. The linked Ceylon caller and separately
compiled Java observer verified a single System call followed by integer
widening, identity on the same Ceylon instance, the positive-infinity
bits and the two owners' relocated defining origins. The resulting
process printed `true` twice. The new refusal case changed the selected
`identityHash.ceylon` and removed the non-emitted `Array.java` in separate
trials. It checked each path diagnostic, absent output and existing
destination preservation. Focused XML and command output are in
`build/m223/focused/` and `build/m223/focused.log`.

The manual probe used the staged compiler and two local exports with
different names. It produced identical reports, SHA-256
`d3f1c3a8ac8920e9d9f15569df33981a8d34495d48786f3803ffd22c7c89d03c`,
and identical leaves JARs, SHA-256
`56e08bfd1866d826403549f9d3c74486c3f65ba84bbe273b898fcca460bcd378`.
Both historical `--jvm-leaves` builds matched those 27 classes and
seven resources byte for byte. The separate `--complete-float-owner`
build matched its M219 SHA-256
`dea7377efb25db3efbe9307dc3f105caf126a4c7695b1d57363a93e31a8dcfb5`.
The probe matched all 257 report hashes against the export, all 2,198
branch rows and 116 platform uses against the M222 inventory, and the
two emitted rows against the actual artifact's binding records and
classes. The remaining dispositions were 1,587 selected Ceylon
implementations outside this emission route, 476 contracts and 133
backend exclusions. Commands, assertions and artifacts are under
`build/m223/probe.py`, `build/m223/probe.log` and `build/m223/probe/`.

~~~powershell
python build/m223/probe.py
~~~

## 2026-11-26 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All 28 tasks executed freshly. The wrapper exited 0 in **568.3972248
seconds** on Windows 11 Pro 26200 with Ryzen 9 5950X, Temurin 25.0.4.1+1
and Gradle 9.2.1. All 692 tests passed, with no failures, errors or skips.
These were 97 CLI, 421 JVM and 174 checker tests. The CLI suite finished
last, followed by its check and compiler staging tasks. The new CLI
refusal case is the only change to the M222 test identities. The linked
leaf case now exercises the selected-export build and report, and the
whole-source checker case adds the tree identity assertions.

The before and after manifests match for all 936 frozen code, build and
fixture inputs, SHA-256
`5f78995f6ac1aa22ef168c6af965e5495772487aeb9e50eab2c1f1911400beff`.
The baseline, both candidate manifests, input and test deltas, separate
documentation hashes, all XML, and the wrapper log and time are in
`build/m223/completion/`.

## 2026-11-26 runtime growth investigation

The matched M218f clean wrapper was 541.3837298 seconds. M223 added
27.013495 seconds (4.99%), which triggered the wrapper growth review.
The CLI suite began 1.182 seconds later. Its linked-leaves case went from
7.112 to 9.857 seconds. The new pin refusal took 1.238 seconds versus a
0.787-second median for the existing CLI early-exit and invalid-input
cases. The Float replay case expanded at M219 took 24.730 seconds versus
20.959 in M218f, a 3.771-second increase across the intervening work.
The other 94 CLI cases added 18.092 seconds in aggregate with a
0.088-second median increase. The 420 unchanged JVM control cases added
50.365 JUnit seconds with a 0.078-second median increase. The 171
unchanged checker controls added 6.865 JUnit seconds with a
0.007-second median increase. Those suites overlapped. No individual
case crossed the growth threshold. [Matched clean baseline](development-feedback.md#2026-11-26-m218f-clean-validation)

M222 used incremental validation. Its affected JUnit cases provide the
batch-start comparison. The linked-leaves case went from 7.052 to 9.857
seconds and the whole-source checker case from 3.862 to 4.342 seconds.
The independent historical refusal went from 0.074 to 0.089 seconds.
The 95 unaffected CLI cases added 18.347 seconds in aggregate with a
0.079-second median increase. [M222 incremental baseline](development-feedback.md#2026-11-26-m222-fresh-incremental-validation)

The matched artifact probe alternated historical and selected builds
using the same distribution, JDK and output filesystem. Historical
builds took 2.927 and 2.892 seconds. The export builds took 4.161 and
4.611 seconds. The incremental 1.234–1.719 seconds includes reading and
checking the original export, linking the selected bodies to emission,
and publishing the report. The test builds the selected runtime once
and reuses it for the independent Ceylon and Java callers. The pin
refusals terminate during the initial scan. Skipping the full source
check would discard the selection-to-artifact behavior under test.

The follow-up ran the same four focused real-process cases against a
detached M222 checkout and the M223 candidate, then repeated in reverse
order. Both test tasks executed in each comparison. Two attempted
repeat CLI runs were up to date and are excluded. The JVM control
continued to execute freshly in those attempts. Logs, XML, arguments
and results are in `build/m223/runtime-growth/` and its
`reverse-repeat/` directory. The second pair used the following command
in both checkouts.

~~~powershell
.\gradlew.bat :cli:test --rerun --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.rejectsBoxedSliceChangesCollisionsAndUnsupportedArguments' :jvm:test --tests '*.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Case | M222, seconds | M223, seconds |
| --- | --- | --- |
| Linked JVM leaves | 7.353, 7.201 | 9.407, 9.483 |
| Linked boxed Float runtime | 10.098, 10.209 | 10.001, 9.802 |
| Boxed-runtime refusal | 8.320, 8.414 | 8.419, 8.382 |
| Original map algorithms | 16.881, 14.646 | 14.009, 13.784 |

The focused comparisons reproduce a 2.054–2.282-second increase for
the expanded leaves witness and no consistent increase in the controls.
Together with the full-suite control distribution, this accounts for
the clean wrapper signal as required new coverage, the earlier Float
expansion and timing variation in unchanged cases. The candidate's
code, build and fixture inputs were unchanged during the investigation.

## 2026-11-26 independent review round 1

**APPROVED.** The independent reviewer matched all 936 inputs to the
approved manifest and reused the 692-test clean offline run. The review
followed the identity of the checked branch, header, return, argument and
platform member through emission. It verified the published report against
the JAR's binding and indexed payload records, the relocated defining
origins from the separate Java and Ceylon callers, and preservation of an
existing destination when the export itself is valid. The reviewer
closed the runtime growth finding using the matched test runs and the
unchanged-suite controls. Review probe artifacts are under
`build/m223/review-round1-76fmb708/`.

## 2026-11-26 closure

The working and staged code, build and fixture inputs matched all 936
paths in the approved manifest
`5f78995f6ac1aa22ef168c6af965e5495772487aeb9e50eab2c1f1911400beff`.
All 692 tests had passed freshly offline in 568.3972248 seconds with
zero failures, errors or skips. The two selected JVM leaf bodies are
closed within M223. M224 advances the selected JVM `Contextual`
implementation. The rest of R4.2, whole-artifact reconciliation and
complete replay remain open. [Independent review](#2026-11-26-independent-review-round-1) ·
[Completion evidence](development-feedback.md#2026-11-26-m223-fresh-clean-validation)
