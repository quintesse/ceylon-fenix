# M235 selected JVM serialization helpers

## 2026-11-27 implementation

The verified source export retains exact declaration and Java-expression
identities for NativeMap, NativeDeque and the bases unit. The projection
checks native links, the private generic initializer receivers, original
key and element operands, both nested view/cursor bodies, Java owner
origins and unchecked nullable results. The binding report accounts
for the two Object.string reads separately. The generator uses the
checked declarations, receiver and Java member names.

NativeMap and NativeDeque stay package-local. Each instance owns a real
HashMap or ArrayDeque. Named private map views acquire Java iterators
on demand and keep Key and Element distinct across their selected
BaseIterable and existing BaseIterator descriptors. The generated
BaseIterable preserves the generic Null bound. View and cursor identity
uses the existing JVM reference convention. The original source and
public Ceylon declarations remain intact.
[Contract](../../specs/r4-selected-serialization-helpers.md) ·
[Provenance](../../IMPORTS.md#m235-selected-jvm-serialization-helpers) ·
[Inventory](r4-inventory.md#2026-11-27-m235-selected-mixed-build-checkpoint)

The package-local Java observer compiles using the selected JAR as its
sole classpath, is packed independently and runs with the relocated
runtime. It checks distinct key and element descriptors, nullable
transport, overwrite and lookup, live views, independent cursors,
canonical exhaustion, deque order, Java rendering and rejected null
pushes. The bytecode checks verify both cursor paths, descriptor carriers,
the erased Java invocations and owner visibility. Full graph behavior
and broad metamodel linkage remain open.

## 2026-11-27 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' :typechecker:test --tests '*VerifiedLanguageSourceSetTest' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

The two CLI cases passed in 17.116 and 9.014 JUnit seconds. The three
trusted-source cases passed and retained ordinary application Java
admission and source-pin checks. The projection probe saw all 18 live
Java sites, and the standalone package-local build ran with only the
observer and selected JARs. The first focused bytecode run caught a
stale BaseIterator-only omission. The final run verified the corrected
record and the existing earlier cases. Evidence is in
`build/m235/focused-final.log`, `build/m235/focused-cli.xml`,
`build/m235/focused-checker.xml` and `build/m235/projection-probe.log`.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **573.0222885 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests ran freshly with zero failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker identifiers match M234 and
M229. CLI finished last, followed by CLI check and compiler staging.

All 966 frozen code, build and fixture inputs match before and after
at SHA-256 `243361dc72346923be5117589a7e6a85490e9ad8e7de0050f7c9b2e8ff485670`
on base `4a87df123a646499b420dccc7873e0ef18b7fac7`. The manifests, XML,
wrapper log and task timeline are in `build/m235/completion/`. The
serialization helper checks extend the existing CLI linkage case.
[Feedback history](development-feedback.md#2026-11-27-m235-fresh-clean-validation)

## 2026-11-27 runtime growth review

The wrapper took 5.006 seconds faster than M234
(-0.87%) and 3.831 seconds longer than batch-start M229
(+0.67%). CLI finished last in all three runs. The expanded linkage
case took 17.345 JUnit seconds, compared with 16.109 for M234 and
13.821 for M229. No growth threshold triggered an investigation.

| Group | Cases | M229 JUnit seconds | M234 JUnit seconds | M235 JUnit seconds | Median case delta to M234 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 13.821 | 16.109 | 17.345 | +1.236 |
| Unchanged CLI | 98 | 538.289 | 544.256 | 539.553 | -0.002 |
| Unchanged JVM | 421 | 758.271 | 763.490 | 763.251 | +0.003 |
| Unchanged checker | 174 | 111.308 | 111.855 | 111.936 | +0 |

The five unchanged linkage peers cover historical String, boxed Float,
selected JVM leaves, Contextual and independent Float consumers. Their
maximum absolute deltas were 0.308 seconds to M234 and 0.834
seconds to M229. Group totals add timings across overlapping forks.
See `build/m235/completion/timing.json` for case and task details.
[M234 baseline](milestone-234-selected-primitive-array-wrappers.md#2026-11-27-fresh-clean-validation) ·
[M229 baseline](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

## 2026-11-27 reproducible selected product

~~~powershell
python build/m235/repro.py
~~~

The two source-only builds independently staged and verified all 257
pinned streams from bundled resources. They ran against explicit exports
in an isolated working directory in 6.754 and 6.339 seconds. The
JAR, selection report and eight full primitive-wrapper source outputs
match byte for byte. The three original serialization/base inputs
retain their recorded digests.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `35714fec3bb28c2274fa548a83ec369ca3c08cb36dd96cd58a324873d4016d57` |
| `selection.tsv` | `d0accd06980908139bbe3790b03bce52e87637f141f1f57447246d04f4da3bce` |

The selected product contains 118 classes and 33 resources. All 150
indexed sizes and hashes match the archive. Seven new class entries
cover the helpers, four associated map views/cursors and BaseIterable.
Existing class payloads and primitive-wrapper source outputs match M234.
The Java/language-use ledger records all 18 platform sites and both
Object.string references. The selection report preserves 82 prior
emission rows and adds 22. Entry hashes and source checks are in
`build/m235/repro.log`.

## 2026-11-27 relocated replay and compatibility

~~~powershell
pwsh -NoProfile -File build/m235/replay.ps1
~~~

The same-package observer compiled with the selected runtime as its sole
classpath entry. The replay packaged the observer in its own JAR and
relocated it with the runtime. The launch from the new directory used
`-Xverify:all --limit-modules java.base` and exited 0. The relocated
collection, platform and primitive-array witnesses also passed. The
ordinary Array program printed `3`, `1`, `-1` and `3` against both
M234 and M235. The current compiler rebuilt the earlier producer and
its guarded readers against M234 and replayed the earlier observer.

The commands and output are in `build/m235/replay.ps1` and
`build/m235/replay.log`. `build/m235/bytecode.txt` disassembles the
two helpers, their base and view/cursor owners, and the separate observer.

## 2026-11-27 implementation handoff

The frozen M235 candidate is ready for independent review. Use base
`4a87df123a646499b420dccc7873e0ef18b7fac7` and the 966-path manifest
`build/m235/completion/inputs-before.json`, SHA-256
`243361dc72346923be5117589a7e6a85490e9ad8e7de0050f7c9b2e8ff485670`.
Review use-to-expression identity, constructor/member receiver types,
package visibility, nullable results and Java exception behavior, ordered
reified parameters on owners/views/cursors, canonical exhaustion and
the retained earlier profiles. The inventory records remaining checked
and mixed-build dependencies.

## 2026-11-27 independent review round 1

**APPROVED.** The independent review matched all 966 frozen inputs,
recounted the 694 fresh tests with identical identifiers and zero
failures, errors or skips, and confirmed CLI finished last. The clean
wrapper took 573.0222885 seconds. The expanded linkage case took
17.345 seconds versus 16.109 for M234 and 13.821 for M229. No growth
threshold was met.

The review checked both corresponding artifact pairs, all 150 indexed
payloads and the complete primitive-wrapper texts, then confirmed the
earlier class payloads were byte-identical. It inspected checked/native
source ownership and the exact Java invocations. Independent probes
verified outside-package access denial, HashMap overwrite and fail-fast
iterator behavior, null union descriptors and 800 deque operations
against the JDK. The strict relocated probes are recorded under
`build/m235/review-round-1/`.
[Clean evidence](#2026-11-27-fresh-clean-validation) ·
[Product evidence](#2026-11-27-reproducible-selected-product)

## 2026-11-27 closure

The working-tree and staged inputs match the independently approved
966-path manifest
`243361dc72346923be5117589a7e6a85490e9ad8e7de0050f7c9b2e8ff485670`.
M235 closes the selected NativeMap and NativeDeque JVM helpers and
their base linkage. The selected product accounts for 118 classes and
33 resources. The next checkpoint is the full-target reassessment
for M236, using the remaining checked, native and generated support
edges in the [M235 inventory](r4-inventory.md#2026-11-27-m235-selected-mixed-build-checkpoint).
