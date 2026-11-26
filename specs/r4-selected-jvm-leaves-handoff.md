# M223 implementor handoff

Baseline `13a9d190e7fe60c354202197af7a3ce9db05cb68`. M223 is authorized under the R4.2 batch. The contract specifies the two owner methods, three selection dispositions, failure behavior and separate witness. [M223 contract](r4-selected-jvm-leaves.md)

## Executed investigation

A scratch copy of `VerifiedLanguageSourceSet.analyze` called `VerifiedJvmLeaves.attach(platform, members)` on its existing `TrustedPlatformModel`, immediately before returning the result. For each `Leaf`, it found the checked unit by `leaf.upstream()` and called the existing single-unit `verify(leaf, selected.unit(), diagnostics)`. Both calls succeeded on the full language module. The probe printed implementation/member lines 17/22 and 24/29, resolving exactly `System.identityHashCode(Object):int` and the Double positive-infinity field. All 223 units checked and 257 hashes verified. The staged compiler and local pin from M220 were used. Scratch source, main and output are in `build/m223/investigation/`.

The unmodified staged builder independently published the 34-entry historical leaves JAR at the contract digest. The M222 inventory provided the selection counts and branch locations in the contract. The M219 complete-Float JAR is a different, larger product with SHA-256 `dea7377efb25db3efbe9307dc3f105caf126a4c7695b1d57363a93e31a8dcfb5`. The investigation ran the following commands after creating the ignored probe sources and fresh output parent.

~~~powershell
javac --release 25 -proc:none -classpath 'cli/build/parser/lib/*' -d build/m223/investigation build/m223/investigation/VerifiedLanguageSourceSet.java build/m223/investigation/Probe.java
java -cp 'build/m223/investigation;cli/build/parser/lib/*' Probe build/m220/investigation/pin
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --jvm-leaves build/m223/reference/legacy-leaves.jar
~~~

## Production seams

1. In `typechecker/.../semantic/VerifiedLanguageSourceSet.java`, the real platform model, symbol identity map and checked units coexist in `analyze`. Carry verified `VerifiedJvmLeaves.Body` instances across the checker/builder boundary. Bind each to its returned unit's effective JVM/CEYLON branch, header and observed JDK use. The implementation site, argument, return and member nodes in each body must come from that unit. The historical list verifier locates sources with the bundled resource prefix. The single-unit verifier accepts the full checker's upstream paths. Avoid introducing a second parse or reconstructing a body from text or line records.
2. In `jvm/.../LanguageLibraryBuilder.java`, the existing loop over `checked.jvmLeaves()` generates Java through `JavaEmitter.emitJvmLeaf`, bindings and source maps. A second loop adds provenance. Feed both loops from the same verified bodies. For the explicit-export path the surrounding Finished/Comparison/Comparable/extrema support can come from `VerifiedLanguageSlice.checkWithOrdering`. Keep the historical resource-backed path for historical callers. Offer the explicit build through a normal public builder API and command. Avoid adding a new ordinal to the cumulative product chain for this input mechanism.
3. Complete the existing isolated javac, class linkage checks, index generation and JAR packaging before publishing a staged directory with the report. `OutputPublication` supports the final non-replacing move. An adjacent report preserves the historical JAR fingerprint used by `LanguageRuntime`. Ensure cleanup on verification, compilation, packaging and publication errors. The pinned export may contain arbitrary unrelated files. Read only the manifest paths.
4. Derive report rows from `Result.descriptors()`, `sourceDigests()` and `units()`, including `UnitResult.javaCounterparts()`, `declarations()` and `platformUses()`. Keep source identity with declaration line and syntax so nested and overloaded declarations remain distinguishable. Derive emitted outcomes from actual emission/binding records and finalized JAR bytes. Describe other selected bodies as outside this selection-driven emission scope, since historical support independently supplies some of the same sources. Keep frontend counts distinct from JAR entry counts.
5. Extend `CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava` and/or the existing `LanguageLibraryBuilderTest` refusal family. The former already owns the separately compiled Ceylon/Java witness, explicit runtime, relocated owner checks, descriptor spoof and absent-runtime refusal. Reuse that real launch for the new product. For an isolated test export, follow `VerifiedLanguageSourceSetTest.stageSources`, which composes bundled bootstrap resources and the checker test-only pinned fixture by manifest path. Keep fixture-only source bytes out of the distribution. A focused test that checks tree identity at the compiler seam can distinguish actual selection-driven emission from a successful but unused full preflight.

## Feedback and review

Run affected checker, builder and leaf linkage cases during edits. Build the witness once per routine positive case. Cheap missing or modified input probes exit during the pin scan before the full semantic pipeline. Preserve independent negative causes and the existing runtime verifier. After freezing inputs run the timed clean offline command once from the root.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Record elapsed wrapper time, last task, all fresh test counts, XML, measured case deltas, candidate manifest and coverage changes. The latest comparable clean baseline is M218f at 541.3837298 seconds. Batch-start M222 used the incremental command at 532.674771 seconds. Use its case times and matched focused controls as appropriate. Apply the runtime growth thresholds, document the cost of the new full check in the leaf witness and keep the 630-second limit. [Validation workflow](../docs/usage/development-feedback.md#runtime-growth-review) · [Clean baseline](../docs/history/development-feedback.md#2026-11-26-m218f-clean-validation) · [Batch start](../docs/history/milestone-222-complete-jvm-library-frontend.md#2026-11-26-fresh-incremental-validation)

The independent reviewer should check tree/model identity through emission, report-to-artifact agreement, isolated Java compilation, refusal before publication and the separately compiled code origins. Review may reuse the full run after verifying candidate identity. M224 and M225 have separate contracts and review cycles.
