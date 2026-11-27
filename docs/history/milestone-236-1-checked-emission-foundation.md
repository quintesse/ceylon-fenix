# M236.1 checked JVM emission foundation

## 2026-11-27 implementation

The trusted frontend retains checked shorthand refinements with their
actual declaration, inherited slot, owning type, RHS and backend context.
It captures refinements from selected statements using the existing
native-header merge and backend decisions. The selected emitter first
allocates checked top-level owners and registers each object value and
anonymous class as aliases. It reuses the ordinary source-library naming
and alias rules, and leaves ordinary package admission intact. The
selected path claims real staged source owners before generating the
new sources and rejects owner and method-signature collisions.

The two selected source units supply a monomorphic void throw, an
enumerated interface and three checked case objects. The backend resolves
the throw operand by parameter identity, preserves the same Throwable
and uses a private generic helper for the Java checked-exception boundary.
The original pinned Util delegate calls that holder. The case model
determines annotation order and the nominal descriptor. Each case getter
uses its own checked String literal and exposes the same body through
the Java rendering method. The three case objects use first-access
nested holders.

The existing declaration report registers five newly emitted sites.
A separate checked-emission ledger also records the three shorthand
bodies, checked throw operand, compiler helpers, case order, descriptors
and the original Java delegate. Remaining descriptive metadata and
mixed metamodel linkage stay open.
[Contract](../../specs/r4-checked-emission-foundation.md) ·
[Provenance](../../IMPORTS.md#m2361-checked-jvm-emission-foundation) ·
[Inventory](r4-inventory.md#2026-11-27-m2361-checked-emission-checkpoint)

## 2026-11-27 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsUnavailableLibraryShapesAndJavaSignatureCollisions' :typechecker:test --tests '*VerifiedLanguageSourceSetTest' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

Both CLI cases passed in 17.191 and 8.914 JUnit seconds. The three
trusted-source cases and the existing JVM collision case passed. The
collision check supplies a staged Java owner and rejects a second
claim through the same allocator used before selected publication.
The independent observer uses only the runtime on the javac classpath.
It shares the serialization test JAR and relocated launch, preserving
an independently runnable main. It checks original throwable identity
for both routes, typed virtual renders, case order, nominal descriptor,
canonical holder access and owner origins. The bytecode test checks
the native delegate, actual athrow, descriptor and holder paths, and
source attribution. The log and reports are in
`build/m236/focused-final.log`, `build/m236/focused-cli.xml`,
`build/m236/focused-checker.xml` and `build/m236/focused-jvm.xml`.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **579.1646986 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests ran freshly with zero failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker identifiers match M235 and
M229. CLI finished last, followed by CLI check and compiler staging.

All 969 frozen code, build and fixture inputs match before and after
at SHA-256 `fb4dca52e4b6d634b516e3ebdad3dd42045f000fc2877219ab732704a2eeb30f`
on base `cee3d99b899f1229ea6f7f95113ba87ec97c0b5a`. The manifests, XML,
wrapper log and task timeline are in `build/m236/completion/`. The
checked emission extends the existing CLI linkage case and the JVM collision case.
[Feedback history](development-feedback.md#2026-11-27-m2361-fresh-clean-validation)

## 2026-11-27 runtime growth review

The wrapper took 6.142 seconds longer than M235
(+1.07%) and 9.973 seconds longer than batch-start M229
(+1.75%). CLI finished last in all three runs. The expanded linkage
case took 17.743 JUnit seconds, compared with 17.345 for M235 and
13.821 for M229. The extended owner and signature rejection case
took 4.648 JUnit seconds, compared with 4.603 for M235
and 4.551 for M229. No growth threshold triggered an investigation.

| Group | Cases | M229 JUnit seconds | M235 JUnit seconds | M236.1 JUnit seconds | Median case delta to M235 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 13.821 | 17.345 | 17.743 | +0.398 |
| Unchanged CLI | 98 | 538.289 | 539.553 | 544.034 | +0.01 |
| Unchanged JVM | 420 | 753.720 | 758.648 | 768.609 | +0.0155 |
| Unchanged checker | 174 | 111.308 | 111.936 | 112.328 | +0 |

The five unchanged linkage peers cover historical String, boxed Float,
selected JVM leaves, Contextual and independent Float consumers. Their
maximum absolute deltas were 0.093 seconds to M235 and 0.741
seconds to M229. Group totals add timings across overlapping forks.
See `build/m236/completion/timing.json` for case and task details.
[M235 baseline](milestone-235-selected-serialization-helpers.md#2026-11-27-fresh-clean-validation) ·
[M229 baseline](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

## 2026-11-27 reproducible selected product

~~~powershell
python build/m236/repro.py
~~~

The two source-only builds independently staged and verified all 257
pinned streams from bundled resources. They ran against explicit exports
in an isolated working directory in 6.834 and 6.298 seconds. The
JAR, selection report and eight full primitive-wrapper source outputs
match byte for byte. The two original source inputs and Util excerpt
retain their recorded digests.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `8143f7b44ce02629332ff0c458d541429c860431766c593c022de7d70dababc9` |
| `selection.tsv` | `da43e0776c79f10b46f16eee38f0d68d15e96ce813f03133c24026866c38d497` |

The selected product contains 126 classes and 34 resources. All 159
indexed sizes and hashes match the archive. Eight new class entries
cover five top-level owners and three private holder classes. Util
gains its original delegate. The wrapper ledger's Util entry carries
the new class digest. Earlier capability ledgers, generated wrapper
source files and all other existing class payloads match M235.

The report retains all 104 earlier positive branch bindings and
attributes five new ones within the same 2,198 branch sites. All 116
platform-use rows remain unchanged, including the 29 emitted uses.
The separate checked-emission ledger adds three shorthand bodies
and distinguishes the original throw, generated helper and native
delegate. Entry and source hashes are in `build/m236/repro.log`.

## 2026-11-27 relocated replay and compatibility

~~~powershell
pwsh -NoProfile -File build/m236/replay.ps1
~~~

The Java observer compiled with the selected runtime as its sole
classpath entry. It shared the separately packaged serialization
observer JAR. The relocated launch with
`-Xverify:all --limit-modules java.base` passed both throw routes,
all three typed renders, holder identity and case metadata. The checked-emission observer also
passed its independent launch in a JAR compiled from that one source
using `build/m236/only-observer.ps1`. The older collection, platform and primitive-array witnesses also passed.
The ordinary Array program printed `3`, `1`, `-1` and `3` against
both selected profiles. The earlier M235 observer JAR and the
guarded producer replay also ran strictly against M235.

The commands and output are in `build/m236/replay.ps1` and
`build/m236/replay.log`. `build/m236/bytecode.txt` disassembles the
checked owners, native delegate, holder classes and separate observer.

## 2026-11-27 implementation handoff

The frozen M236.1 candidate is ready for independent review. Use base
`cee3d99b899f1229ea6f7f95113ba87ec97c0b5a` and the 969-path manifest
`build/m236/completion/inputs-before.json`, SHA-256
`fb4dca52e4b6d634b516e3ebdad3dd42045f000fc2877219ab732704a2eeb30f`.
Review checked owner and alias identity, case ordering, inherited
shortcut identity and literal origin, physical collision guards,
unchecked Throwable identity and the unchanged older binding rows.
The inventory records the remaining checked and mixed-build edges.

## 2026-11-27 independent review round 1

**CHANGES REQUIRED.** The reviewer confirmed the positive linkage and
artifact evidence and found a collision gap in the source owner
inventory. A file named `Carrier.java` declared the secondary owner
`Rethrow_` in the same package as the checked `rethrow_` holder. The
filename-derived reservation admitted both on Windows. The independent
probe reproduced javac's resulting path alias.

## 2026-11-27 owner inventory correction

The selected builder asks the standard JDK parser for syntax trees of
all staged Java inputs. It inventories every named top-level declaration
and recursively inventories member types using their JVM binary names.
The same case-insensitive key validates both existing source claims and
the newly allocated checked and generated holders. Syntax errors abort
the inventory before publication.

The existing focused collision case retains the filename-matching
example and adds a secondary class in a differently named file,
a nested holder with a casing difference, a nested interface and a
top-level name colliding with a nested binary name. It also verifies
that the unused source filename is available. The reviewer’s original
checked-export probe now fails at allocation and produces no emitted
source. The scoped CLI, JVM and checker tests passed again. The selected
linkage test took 18.992 JUnit seconds in the focused invocation.
Logs and reports are in `build/m236/round-2/`.

## 2026-11-27 round 2 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **570.8494264 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests ran freshly with zero failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker identifiers match M235 and
M229. CLI finished last, followed by CLI check and compiler staging.

All 969 frozen code, build and fixture inputs match before and after
at SHA-256 `424996756b5a6bb1a5686a8f89004b9a4ba914c077b05828ce73aecdae492512`
on base `cee3d99b899f1229ea6f7f95113ba87ec97c0b5a`. The manifests, XML,
wrapper log and task timeline are in `build/m236/round-2/completion/`. The
checked emission extends the existing CLI linkage case and the JVM collision case.
[Feedback history](development-feedback.md#2026-11-27-m2361-round-2-fresh-clean-validation)

## 2026-11-27 round 2 runtime growth review

The wrapper took 2.173 seconds faster than M235
(-0.38%) and 1.658 seconds longer than batch-start M229
(+0.29%). CLI finished last in all three runs. The expanded linkage
case took 17.426 JUnit seconds, compared with 17.345 for M235 and
13.821 for M229. The extended owner and signature rejection case
took 4.762 JUnit seconds, compared with 4.603 for M235
and 4.551 for M229. The round 1 wrapper took
579.1646986 seconds and its selected case
took 17.743 seconds. No growth threshold triggered an investigation.

| Group | Cases | M229 JUnit seconds | M235 JUnit seconds | M236.1 JUnit seconds | Median case delta to M235 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 13.821 | 17.345 | 17.426 | +0.081 |
| Unchanged CLI | 98 | 538.289 | 539.553 | 536.315 | -0.0235 |
| Unchanged JVM | 420 | 753.720 | 758.648 | 756.473 | -0.001 |
| Unchanged checker | 174 | 111.308 | 111.936 | 110.292 | -0.001 |

The five unchanged linkage peers cover historical String, boxed Float,
selected JVM leaves, Contextual and independent Float consumers. Their
maximum absolute deltas were 0.294 seconds to M235 and 0.540
seconds to M229. Group totals add timings across overlapping forks.
See `build/m236/round-2/completion/timing.json` for case and task details.
[M235 baseline](milestone-235-selected-serialization-helpers.md#2026-11-27-fresh-clean-validation) ·
[M229 baseline](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

## 2026-11-27 round 2 reproducible selected product

~~~powershell
python build/m236/round-2/repro.py
~~~

The two source-only builds independently staged and verified all 257
pinned streams from bundled resources. They ran against explicit exports
in an isolated working directory in 7.169 and 6.434 seconds. The
JAR, selection report and eight full primitive-wrapper source outputs
match byte for byte. The two original source inputs and Util excerpt
retain their recorded digests. The runtime JAR and report also match
the round 1 bytes. The correction affects prepublication admission.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `8143f7b44ce02629332ff0c458d541429c860431766c593c022de7d70dababc9` |
| `selection.tsv` | `da43e0776c79f10b46f16eee38f0d68d15e96ce813f03133c24026866c38d497` |

The selected product contains 126 classes and 34 resources. All 159
indexed sizes and hashes match the archive. Eight new class entries
cover five top-level owners and three private holder classes. Util
gains its original delegate. The wrapper ledger's Util entry carries
the new class digest. Earlier capability ledgers, generated wrapper
source files and all other existing class payloads match M235.

The report retains all 104 earlier positive branch bindings and
attributes five new ones within the same 2,198 branch sites. All 116
platform-use rows remain unchanged, including the 29 emitted uses.
The separate checked-emission ledger adds three shorthand bodies
and distinguishes the original throw, generated helper and native
delegate. Entry and source hashes are in `build/m236/round-2/repro.log`.

## 2026-11-27 round 2 relocated replay and compatibility

~~~powershell
pwsh -NoProfile -File build/m236/round-2/replay.ps1
~~~

The Java observer compiled with the selected runtime as its sole
classpath entry. It shared the separately packaged serialization
observer JAR. The relocated launch with
`-Xverify:all --limit-modules java.base` passed both throw routes,
all three typed renders, holder identity and case metadata. The checked-emission observer also
passed its independent launch in a JAR compiled from that one source
using `build/m236/round-2/only-observer.ps1`. The older collection, platform and primitive-array witnesses also passed.
The ordinary Array program printed `3`, `1`, `-1` and `3` against
both selected profiles. The earlier M235 observer JAR and the
guarded producer replay also ran strictly against M235.

The commands and output are in `build/m236/round-2/replay.ps1` and
`build/m236/round-2/replay.log`. `build/m236/round-2/bytecode.txt` disassembles the
checked owners, native delegate, holder classes and separate observer.

## 2026-11-27 round 2 implementation handoff

The corrected frozen M236.1 candidate is ready for independent review round 2. Use base
`cee3d99b899f1229ea6f7f95113ba87ec97c0b5a` and the 969-path manifest
`build/m236/round-2/completion/inputs-before.json`, SHA-256
`424996756b5a6bb1a5686a8f89004b9a4ba914c077b05828ce73aecdae492512`.
Review checked owner and alias identity, case ordering, inherited
shortcut identity and literal origin, physical collision guards,
unchecked Throwable identity and the unchanged older binding rows.
The inventory records the remaining checked and mixed-build edges.

## 2026-11-27 independent review round 2

**APPROVED.** The reviewer matched all 969 corrected frozen inputs,
recounted 694 fresh tests with identical identifiers and zero failures,
errors or skips, and confirmed CLI finished last. The clean wrapper took
570.8494264 seconds. The expanded linkage case took 17.426 seconds.
No growth threshold was met.

Both independently rebuilt artifact pairs match the round 1 outputs.
All 159 indexed payloads verified and the strict relocated replay passed.
The reviewer independently confirmed that a secondary top-level owner
colliding with `rethrow_`, and a secondary owner claiming a generated
holder binary, each abort allocation before any source write.
[Clean evidence](#2026-11-27-round-2-fresh-clean-validation) ·
[Product evidence](#2026-11-27-round-2-reproducible-selected-product)

## 2026-11-27 closure

The working-tree and staged inputs match the independently approved
969-path manifest
`424996756b5a6bb1a5686a8f89004b9a4ba914c077b05828ce73aecdae492512`.
M236.1 closes the checked emission foundation for the original throw
and Variance bodies and their selected native bridge. The product
contains 126 classes and 34 resources. The M236 envelope stays open,
with M236.2 pending. M237.1 is next.
