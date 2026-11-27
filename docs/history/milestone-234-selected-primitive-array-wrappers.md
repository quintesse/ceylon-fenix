# M234 selected primitive-array wrappers

## 2026-11-27 implementation

The selected builder verifies the original UTF-8 template and eight
pinned filter maps. It checks each complete expansion against the
corresponding upstream Java source digest before choosing the outer
wrapper members for compilation. It publishes the original full texts
under `generated/` in the same atomic publication as the JAR and
selection report. The JDK 25 annotation import adaptation is confined
to the explicit javac inputs. A development seed checked all eight
published files against the original Git blobs.

The selected sources retain the real constructors, access witnesses,
copy and default-argument overloads, Object methods, reified descriptor,
and clone methods. The original Util exception factory is a verified
verbatim excerpt appended to the selected Util source. The unchanged
Defaulted input enters alongside the existing metadata. The runtime
recognizes a new exact archive profile and retains the earlier profiles.

The member ledger distinguishes source and class digests, original
throwing witnesses, operations that act on a JVM array, supporting
classes, and 24 deferred helper classes. The omitted Array views require
actual alias-backed primitive storage and the iterable needs its
original BaseIterable and boxing/protocol dependencies. Ceylon source
recognition and lowering remain open. The separate Java witness exercises
the original IntArray statics through real JVM array operations.
[Contract](../../specs/r4-selected-primitive-array-wrappers.md) ·
[Provenance](../../IMPORTS.md#m234-selected-primitive-array-wrappers) ·
[Usage](../usage/jvm-language-library.md#call-the-selected-primitive-array-wrappers-from-java)

## 2026-11-27 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsMissingAndModifiedNativeInputsBeforeStaging' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

The shared case passed in 16.036 JUnit seconds and JVM leaves passed in
9.000. The native-input rejection case passed in 0.054 seconds. It
rejects corrupt template and filter resources before creating an output
directory. The shared case checks all carriers, metadata, descriptors,
copy and clone calls, class and source hashes and absent companions.
The relocated observer exercises overlapping copy, all copy defaults,
JVM range failure, clone independence and the original throwing guards.
Logs and XML are in `build/m234/focused-final.log`,
`build/m234/focused-cli.xml` and `build/m234/focused-jvm.xml`.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **578.0286513 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests ran freshly with zero failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker identifiers match M233 and
M229. CLI finished last, followed by CLI check and compiler staging.

All 963 frozen code, build and fixture inputs match before and after
at SHA-256 `7f032c80546c95bd461acbee95c9392b5cc287562a6df66c348c90427974c30a`
on base `5cb62dd918acd6e09a65a0a90ec418170ce0af38`. The manifests, XML,
wrapper log and task timeline are in `build/m234/completion/`. The
primitive-array checks extend the existing CLI linkage and native-input
refusal cases.
[Feedback history](development-feedback.md#2026-11-27-m234-fresh-clean-validation)

## 2026-11-27 runtime growth review

The wrapper took 4.825 seconds longer than M233
(+0.84%) and 8.837 seconds longer than batch-start M229
(+1.55%). CLI finished last in all three runs. The expanded linkage
case took 16.109 JUnit seconds, compared with 15.894 for M233 and
13.821 for M229. The expanded native-input refusal case took
0.011 seconds versus 0.003
for M233 and 0.004 for M229. No threshold triggered an investigation.

| Group | Cases | M229 JUnit seconds | M233 JUnit seconds | M234 JUnit seconds | Median case delta to M233 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 13.821 | 15.894 | 16.109 | +0.215 |
| Unchanged CLI | 98 | 538.289 | 540.171 | 544.256 | +0.0195 |
| Unchanged JVM | 420 | 758.267 | 757.152 | 763.479 | +0.01 |
| Unchanged checker | 174 | 111.308 | 111.543 | 111.855 | +0 |

The five unchanged linkage peers cover historical String, boxed Float,
selected JVM leaves, Contextual and independent Float consumers. Their
maximum absolute deltas were 0.597 seconds to M233 and 0.526
seconds to M229. Group totals add timings across overlapping forks.
See `build/m234/completion/timing.json` for case and task details.
[M233 baseline](milestone-233-selected-operating-system.md#2026-11-27-fresh-clean-validation) ·
[M229 baseline](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

## 2026-11-27 reproducible selected product

~~~powershell
python build/m234/repro.py
~~~

The two source-only builds independently staged and verified all 257
pinned streams from bundled resources. They ran against explicit exports
in an isolated working directory in 6.879 and 6.312 seconds. The
JAR, report and all eight complete generated files match byte for byte.
Each full generated file matches its original pinned digest.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `2307a876be4d496ae622c63fc007b4cee17b86b2a7a15d54ec5d40c3ba3e07b9` |
| `selection.tsv` | `ac503ecb38c112d9e2456df4e8a461f1ca6e52d60d0d7559caf5da908107938c` |

The selected product contains 111 classes and 32 resources. All 142
indexed sizes and hashes match the archive. The class delta is the
eight primitive wrapper owners and Defaulted, plus the updated Util.
The entry, provenance and omissions indexes and new member ledger
record the class changes and all 24 omitted helper entries. The 82
M233 Ceylon declaration emission rows are retained. The full generated
inputs, class entry hashes and omission checks are in `build/m234/repro.log`.
The compiler and build used the bundled inputs and explicit exports.

## 2026-11-27 relocated replay and compatibility

~~~powershell
pwsh -NoProfile -File build/m234/replay.ps1
~~~

The replay separately compiled the Ceylon producer, the Category
application and the primitive-array observer. The observer used the
selected runtime as its sole classpath entry. The replay relocated
the programs and the selected
runtime before launching with `-Xverify:all --limit-modules java.base`.
The original IntArray copy/clone and wrapper-guard checks passed along
with earlier collection and platform checks. The Category application
printed the seven expected Boolean lines. The ordinary Array program
printed `3`, `1`, `-1` and `3` against both M233 and M234. The current
compiler also rebuilt the previous producer and its guarded readers
against M233 and replayed them with its published JAR and observer.

The commands and output are in `build/m234/replay.ps1` and
`build/m234/replay.log`. `build/m234/bytecode.txt` disassembles all eight
owners, Util and the Java primitive-array consumer.

## 2026-11-27 implementation handoff

The frozen M234 candidate is ready for independent review. Use base
`5cb62dd918acd6e09a65a0a90ec418170ce0af38` and the 963-path manifest
`build/m234/completion/inputs-before.json`, SHA-256
`7f032c80546c95bd461acbee95c9392b5cc287562a6df66c348c90427974c30a`.
Review local input and generated-source pins, exact selected source
ranges, all eight primitive carriers and nominal descriptors, original
arraycopy and clone behavior, deferred alias/iterable dependencies, and
archive compatibility. The imported original template retains its
pinned end-of-line whitespace.

The frozen Java projection builder and observer each end with one empty
CRLF line after the closing brace. The staged whitespace check treats
that final line and the byte-exact template whitespace separately so
the checked inputs retain their recorded hashes.

## 2026-11-27 independent review round 1

**APPROVED.** The reviewer matched all 963 frozen inputs, recounted the
694 fresh tests and confirmed identical identifiers and zero failures,
errors or skips. CLI finished last. The clean wrapper took 578.0286513
seconds, and the expanded linkage case took 16.109 seconds versus
15.894 for M233 and 13.821 for M229. No growth threshold was met.

The review checked both identical artifact pairs, all 142 indexed
payloads, all 24 omitted helper entries and all eight full generated
files against their original Git blobs. A separate strict relocated
probe exercised the primitive ABIs, copy and overlap, independent clone
storage, array identity operations, NaN values and the original throws
across all eight carriers. The probe source is in
`build/m234/review-round-1/AllCarriersProbe.java`.
[Clean evidence](#2026-11-27-fresh-clean-validation) ·
[Product evidence](#2026-11-27-reproducible-selected-product)

## 2026-11-27 closure

The working-tree and staged inputs match the independently approved
963-path manifest
`7f032c80546c95bd461acbee95c9392b5cc287562a6df66c348c90427974c30a`.
M234 closes deterministic regeneration and the bounded executable
projection of all eight primitive-array owners. The selected product
accounts for 111 classes and 32 resources. M235 is next and targets
the selected JVM NativeMap and NativeDeque bodies.
