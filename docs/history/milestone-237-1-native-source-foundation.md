# M237.1 native source staging foundation

## 2026-11-27 implementation

The production catalog records original paths, source digests,
roles and dispositions for 163 runtime Java candidates and the 64
separate metadata paths. Immutable catalog rows distinguish whole,
partial, generated, pending and excluded owners. Catalog admission
loads only the 14 new getter and box sources. Their bytes are verified
before trusted export analysis or publication. The existing isolated
javac path compiles them alongside the selected mixed sources and the
existing syntax-based guard rejects conflicting owners. The builder
reconciles expected top-level owners with the compiled classes.

The checked export still provides all 27 existing counterpart pins.
The production catalog also verifies the matching generated-wrapper
digests and any recognized original Java pins in selected provenance.
Existing whole and projected native owners retain their build paths.
Catalog rows for the remaining 49 metadata owners and other pending
runtime sources provide accounting. No common support is added to
the selected JAR.
[Contract](../../specs/r4-native-source-foundation.md) ·
[Provenance](../../IMPORTS.md#m2371-selected-native-getter-and-capture-helpers) ·
[Inventory](r4-inventory.md#2026-11-27-m2371-native-source-checkpoint)

The separate observer checks all eight original interface calls and
all six box constructor, field, mutation and serialization contracts,
including null and reference identity. Javap and the integrated
classfile checks preserve the actual primitive and reference descriptors.
This verifies the original Java families through a Java consumer.

## 2026-11-27 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsUnavailableLibraryShapesAndJavaSignatureCollisions' --tests '*LanguageLibraryBuilderTest.rejectsMissingAndModifiedNativeInputsBeforeStaging' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

Both CLI cases passed in 18.604 and 9.034 JUnit seconds. The existing
owner-collision and input-pin rejection cases passed. The native
observer uses only the selected JAR at compilation and shares the
existing packaged relocated JVM launch. The integrated test inspects
all getter and box descriptors, consumer invocation and field bytecodes,
license payloads, counterpart pins, admitted owner hashes and pending
or excluded entries. Logs and XML are in `build/m237/focused-final.log`,
`build/m237/focused-cli.xml` and `build/m237/focused-jvm.xml`.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **582.3520424 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests ran freshly with zero failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker identifiers match M236.1 and
M229. CLI finished last, followed by CLI check and compiler staging.

All 986 frozen code, build and fixture inputs match before and after
at SHA-256 `c7d530b41027874dfc7dda243f46bc2c3e1615ead046270524a34f76fe9ea7a8`
on base `9ac7e3543771e6b563f179846c11734dc22d51f5`. The manifests, XML,
wrapper log and task timeline are in `build/m237/completion/`. The
native helper coverage extends the existing CLI linkage and JVM rejection cases.
[Feedback history](development-feedback.md#2026-11-27-m2371-fresh-clean-validation)

## 2026-11-27 runtime growth review

The wrapper took 11.503 seconds longer than M236.1
(+2.02%) and 13.160 seconds longer than batch-start M229
(+2.31%). CLI finished last in all three runs. The expanded linkage
case took 18.253 JUnit seconds, compared with 17.426 for M236.1 and
13.821 for M229. The expanded owner-collision case took
4.891 seconds, compared with 4.762
for M236.1 and 4.551 for M229. The input-pin rejection took
0.018 seconds versus 0.004
and 0.004. No growth threshold triggered an investigation.

| Group | Cases | M229 JUnit seconds | M236.1 JUnit seconds | M237.1 JUnit seconds | Median case delta to M236.1 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 13.821 | 17.426 | 18.253 | +0.827 |
| Unchanged CLI | 98 | 538.289 | 536.315 | 546.287 | +0.048 |
| Unchanged JVM | 419 | 753.716 | 756.469 | 761.694 | +0.005 |
| Unchanged checker | 174 | 111.308 | 110.292 | 113.759 | +0.0015 |

The five unchanged linkage peers cover historical String, boxed Float,
selected JVM leaves, Contextual and independent Float consumers. Their
maximum absolute deltas were 0.750 seconds to M236.1 and 1.290
seconds to M229. Group totals add timings across overlapping forks.
See `build/m237/completion/timing.json` for case and task details.
[M236.1 baseline](milestone-236-1-checked-emission-foundation.md#2026-11-27-round-2-fresh-clean-validation) ·
[M229 baseline](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

## 2026-11-27 reproducible selected product

~~~powershell
python build/m237/repro.py
~~~

The two source-only builds independently staged and verified all 257
pinned streams from bundled resources. They ran against explicit exports
in an isolated working directory in 7.085 and 6.622 seconds. The
JAR, selection report and eight full primitive-wrapper source outputs
match byte for byte. The packaged source catalog matches the production
input. The path-and-digest comparison locks for all 163 runtime inputs,
14 admitted helpers and 64 metadata inputs also match.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `4f52a35b19ddc4bdd743ca66903564637194946a53ea4833d86bcf12aab29f1c` |
| `selection.tsv` | `9e6ec961bd2d71ab7b0ddef76902ebdfaaf6c9379930e2448214e0254c19c5b9` |

The selected product contains 140 classes and 36 resources. All 175
indexed sizes and hashes match the archive. Fourteen class entries come
from the unchanged admitted sources. The two new records account for
the complete catalog and compiled native helpers. Earlier class bytes,
per-family ledgers, full wrapper sources, component license streams,
109 bound declarations, three separate shortcut sites and 116 platform
rows with 29 emitted uses match M236.1. The source, entry and omission
records account for this increment. See `build/m237/repro.log`.

## 2026-11-27 relocated replay and compatibility

~~~powershell
pwsh -NoProfile -File build/m237/replay.ps1
~~~

The Java observer compiled using the selected runtime as its sole
classpath input and ran in the relocated JAR with the other witnesses
using `-Xverify:all --limit-modules java.base`. The getter and box
capture checks, older observer replay and ordinary Array programs
passed against the appropriate profiles.

An independent javac invocation staged the 14 raw pinned sources with
explicit empty class, source, module and processor paths. It produced
exactly the 14 expected class entries, each byte-identical to its
selected JAR payload. The resulting helper-only JAR's jdeps module
dependency is `java.base`. The observer compiled against that JAR
alone, and both artifacts ran independently after relocation under
strict verification. The command was `python build/m237/standalone.py`.

The commands and output are in `build/m237/replay.ps1`,
`build/m237/replay.log` and `build/m237/standalone.log`.
`build/m237/bytecode.txt` includes the fourteen owners and the observer.

## 2026-11-27 implementation handoff

The frozen M237.1 candidate is ready for independent review. Use base
`9ac7e3543771e6b563f179846c11734dc22d51f5` and the 986-path manifest
`build/m237/completion/inputs-before.json`, SHA-256
`c7d530b41027874dfc7dda243f46bc2c3e1615ead046270524a34f76fe9ea7a8`.
Review the catalog locks and exact source bytes, scoped admission and
owner collision path, preserved prior rows and license payloads, and the
separate getter and box execution. Original source end-of-line whitespace
is retained in the fourteen byte-exact imports.

## 2026-11-27 independent review round 1

**APPROVED.** The reviewer verified all 986 frozen input hashes,
recounted the 694 fresh tests with identical identifiers and zero
failures, errors or skips, and confirmed CLI finished last. The clean
wrapper took 582.3520424 seconds. No growth threshold was met.

The review checked both selected builds, all 175 indexed payloads,
all 227 catalog rows against the pinned upstream objects, and all three
comparison locks. The independent standalone build reproduced the
14 selected helper classfiles byte for byte. The other existing class
payloads remained intact. Independent probes rejected unusable helper
source inputs and a conflicting Java owner expressed with a Unicode
escape. The strict relocated consumer also passed a serialization
round trip for all six original mutable boxes.
[Clean evidence](#2026-11-27-fresh-clean-validation) ·
[Product evidence](#2026-11-27-reproducible-selected-product)

## 2026-11-27 closure

The working-tree and staged inputs match the independently approved
986-path manifest
`c7d530b41027874dfc7dda243f46bc2c3e1615ead046270524a34f76fe9ea7a8`.
M237.1 closes native input catalog staging and the fourteen original
getter and capture owners. The selected product accounts for 140 classes
and 36 resources. The original source whitespace is preserved. The M237
envelope remains open and M236.2 is the next checkpoint.
