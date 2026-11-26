# M225 native String and selected Category linkage

Implemented from closed M224 at
`ffc220abf1581f61da856bc1572f44be682fb82d`.
[Approved batch](../../PLAN.md#approved-r42-batch--m223m225) ·
[Contract](../../specs/r4-selected-string-contains-every.md) ·
[Usage](../usage/jvm-language-library.md#build-the-selected-stringcontainsevery-runtime)

## M224 baseline re-probe

~~~powershell
python build/m225/baseline.py
~~~

The M224 selected Contextual artifact supplied Character, Iterator and
Finished. Its separate historical String artifact supplied String,
Iterable and List. Against the historical String support, isolated
javac rejected the retained native call edge until the scratch Category
interface and companion were present. With the receiver-only companion
adaptations, isolated javac and the independently compiled Java
observer passed on JDK 25. The unmodified staged Ceylon compiler
continued to reject the ordinary caller at line 2, column 11 with
`Unsupported JVM scalar type: {Object*}`. Compiler and bytecode logs
are in `build/m225/baseline/`. [Preliminary investigation](../../specs/r4-selected-string-contains-every-handoff.md#preliminary-evidence)

## Selection, projection and downstream linkage

The explicit-export build checks all 223 declaration units and all 257
pinned inputs. It retains the selected Category interface and its
contravariant Element parameter, formal contains and containsEvery
default. Lowering uses the original parameters and loop declarations,
verifies the predicate's formal receiver slot and argument model, and
derives the two generated returns from the original Boolean
declarations. The checked String inherits the exact Category<Object>
slot and its native contains refines the formal. The builder rechecks
the digest of the native String.java bytes it actually consumes.
[Native source adaptations](../../IMPORTS.md#m225-selected-category-default-and-native-string-linkage)

The separately compiled Ceylon program calls
`String.containsEvery(String, Iterable)` with its String operand boxed as
the original Character iterable. The scalar bridge boxes the receiver.
Native String dispatches to `Category$impl.containsEvery(Iterable)`,
which opens one iterator, reaches the canonical Finished owner and
calls `Category.contains(Object)` virtually. The receiver for that call
is native String. The loop returns false at the first failing visit and
true on exhaustion.

The JAR and report publish together. The report retains all 15 M224
emission rows and adds five Category and String contributions. Its
Category binding table matches the JAR's record and ties source lines,
native method ranges, adaptation, and the inherited edge to their JVM
owners and descriptors. All native and Ceylon resource inputs, including
the tokenizers, match the M224 tree. The tokenizer discrepancy remains
tracked after R6. [Original tokenizer evidence](../../specs/r4-selected-string-contains-every.md#stringsplit-after-r6)

## Focused and artifact validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*VerifiedLanguageSourceSetTest' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsMissingCallableSourceAndChangedCallableDescriptorBeforePublication' :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.invokesLinkedNativeStringThroughCheckedCalls' --tests '*CompileCommandTest.linksSelectedContextualAndRunsRelocatedJavaObserver' --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' --offline --no-build-cache --console=plain --max-workers=4
~~~

All eight cases passed. The new linkage case took 10.313 seconds. The
staged compiler compiled the four-observation Ceylon application from
source with the new runtime supplied explicitly. Isolated javac then
compiled the Java observer against that runtime. The application classes,
observer and runtime relocated and launched with `-Xverify:all`, an
explicit classpath and only `java.base`. The observer verified the
application's and nine runtime classes' defining origins. The Ceylon
output was `true`, `false`, `true`, `false` in order. The Java observer
tested boxed substring and supplementary Character membership, counted
iterator opening and reads, made a read after the first failing item
throw, and verified canonical Empty and Finished. Bytecode checks
matched the two native bridges and the generated virtual callback.
Other checks rejected a semantically valid operand outside the bounded
lowering, a changed companion class payload, and a changed native pin
while preserving the existing published JAR and report. Focused log and
XML are in `build/m225/focused.log` and `build/m225/focused/`.

~~~powershell
python build/m225/repro.py
~~~

Two differently named exports and output directories produced identical
JAR and report bytes. The JAR has 85 classes and 24 resources,
SHA-256 `e4437329ccd50f736ba6a1b8f689b53dcb9eec0a73e683c42c7d4eb0652d3f24`.
The report SHA-256 is
`f564c23ad29f512d553e48c0c09f7a2e03ac3a3efd0bb336f51bee363319eb70`.
Every indexed payload verified. Only native String and the three
regenerated aggregate records differed among payloads shared with the
historical String support. The carried Contextual and resource classes,
source map and selected report rows matched M224. Separate rebuilds
also matched the historical String and complete Float fingerprints
and the accepted M223 and M224 JAR and report fingerprints. Files and
timings are in `build/m225/repro/` and `build/m225/repro.log`.

## 2026-11-26 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **589.1847235 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28
tasks executed freshly. All 694 tests passed, including 99 CLI,
421 JVM and 174 checker cases with zero failures, errors or skips.
The CLI suite finished last, followed by CLI check and compiler
staging. The linked String and Category case is the only change
to the M224 test identities.

The before and after manifests match for all 942 frozen code, build
and fixture inputs, SHA-256
`4682aa3d9d1078793b8621edd388e40e396338ebd5ae616f9d95753a11bcdea0`.
The exact manifests, log, timeline, documentation hashes, deltas,
XML and timing summaries are in `build/m225/completion/`.

## 2026-11-26 runtime growth investigation

The wrapper grew by 28.252 seconds (5.04%) from M224 and by 20.787
seconds (3.66%) from M223. Both comparisons triggered the wrapper
growth review. The new case took 12.068 seconds. Its comparable
separate build and linkage cases measured 6.650 seconds for
Contextual, 8.085 for historical String, 8.682 for boxed Float and
9.855 for the selected JVM leaves. Their median was 8.384 seconds
and no individual comparison crossed a threshold.

Against M224, the 97 unaffected CLI cases added 14.692 seconds,
with a 0.078-second median increase. CLI startup added 1.280
seconds and the selected leaves case added 0.183. The 420 JVM
and 173 checker control cases retained from M224 added 25.381
and 4.549 JUnit seconds respectively. These tasks overlapped
with the CLI. Against M223, the two new real linkage cases
account for 18.718 seconds, the 96 shared CLI controls added
1.923 seconds and CLI startup added 0.118. The M224 whole-source
checker case went from 3.753 to 4.034 seconds. Against the M222
incremental batch baseline, the prior leaves extension remained
within the reviewed M223 increase and individual timings did
not cross a threshold. [M224 clean baseline](milestone-224-selected-contextual.md#2026-11-26-fresh-clean-validation) ·
[M223 clean baseline](milestone-223-selected-jvm-leaves.md#2026-11-26-fresh-clean-validation) ·
[M222 incremental baseline](milestone-222-complete-jvm-library-frontend.md#2026-11-26-fresh-incremental-validation)

Fresh matched controls ran M224 and M225 in forward and reverse order
using the detached M224 baseline and frozen candidate. Both test tasks
executed on all four runs.

~~~powershell
.\gradlew.bat :cli:test --rerun --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' --tests '*CompileCommandTest.invokesLinkedNativeStringThroughCheckedCalls' --tests '*CompileCommandTest.linksSelectedContextualAndRunsRelocatedJavaObserver' :jvm:test --tests '*.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Case | M224 seconds | M225 seconds |
| --- | --- | --- |
| Historical String runtime | 10.976, 10.483 | 10.483, 11.437 |
| Selected JVM leaves | 10.125, 10.025 | 10.055, 10.077 |
| Selected Contextual | 6.987, 6.753 | 6.793, 6.752 |
| Original map algorithms | 17.655, 14.571 | 14.727, 15.666 |

None of the controls showed a consistent slowdown. A separate timed
probe spent 5.992 seconds verifying and publishing one full selected
runtime, 2.892 compiling the Ceylon application, 0.525 compiling the
Java observer and 0.209 running the relocated pair. The direct tamper
and changed-pin refusal probes took 0.453 and 0.160 seconds. The
standalone unsupported operand probe used a source launcher and took
2.711 seconds. The suite uses the ordinary CLI entry point in-process
for the unsupported operand and tamper checks. It builds the selected
product once and shares the relocated launch for both positive witnesses.
The matched runs and phase split account for the wrapper signal as
the required new execution coverage and variation in unchanged work.
The code, build and fixtures remained frozen. Logs, XML and phase
measurements are under `build/m225/runtime-growth/` and
`build/m225/timing-phases/`.

## 2026-11-26 independent review round 1

**APPROVED.** The independent reviewer matched all 942 code, build and
fixture inputs and reused the fresh clean suite. A separately compiled
and relocated Ceylon probe verified once-only receiver and operand
evaluation in that order. The prior String runtime preserved the
located unsupported call diagnostic. The reviewer verified all 108
indexed payloads, inspected the generated companion and original native
dispatch, and confirmed the source selection and report fingerprints.
The timing finding was closed using the matched pairs and individual
phase measurements. Review artifacts are under
`build/m225/review-round1-algbsvmt/`.

## 2026-11-26 closure and batch reassessment

The working and staged code, build and fixture inputs matched all 942
paths in the independently approved manifest
`4682aa3d9d1078793b8621edd388e40e396338ebd5ae616f9d95753a11bcdea0`.
All 694 tests passed freshly offline in 589.1847235 seconds with zero
failures, errors or skips. The M225 linkage scope and the approved
M223–M225 batch are closed. [Independent review](#2026-11-26-independent-review-round-1) ·
[Completion evidence](development-feedback.md#2026-11-26-m225-fresh-clean-validation)

R4.2 now has three source-driven mixed-build increments. M223 feeds
the checked JVM leaves into emission. M224 adds the original Contextual
JVM body and its resource protocols. M225 uses checked Category nodes
to complete the native String membership call and retains both earlier
selection contributions. The independently reproduced M225 product
accounts for 85 classes and 24 resources in its own published index and
passes the separately relocated witnesses.

Whole-library R4.2 still requires the remaining collection, native and
generated owners to compile and link together with their resources.
The next batch needs an inventory comparison to identify the next
dependency family. Whole-inventory R4.3 and full-artifact R4.4 replay
remain open. The preserved tokenizer sources and their post-R6
compatibility follow-up remain recorded in the plan.
[Target inventory](r4-inventory.md) ·
[Tokenizer evidence](../../specs/r4-selected-string-contains-every.md#stringsplit-after-r6)
