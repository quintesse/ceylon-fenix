# M236.3 checked Boolean stream holders

## 2026-11-27 implementation

The verified export retains the three original top-level method
definitions for the shared owner allocator. The selected-body path
uses their checked declaration and local identities to lower
required parameters, loop inputs, immutable elements and the mutable
counter into the existing scalar function and statement IR. The
body supplies each condition, return literal, counter initializer
and update. The return carriers and Java holder slots come from
the checked result and argument types. The Java method exposes the
selected covariant Iterable signature with native Boolean and Null.

The common stream renderer gains an explicit native unboxing
operation, used by the earlier Float path and the new Boolean path.
Each holder acquires `Iterable.iterator()` once, calls the
checked `Iterator.next()` slot and tests canonical Finished by
reference identity before native Boolean conversion. The original
Integer successor and shared update statements implement the checked
postfix mutation. The scoped counter identity is distinct from
the enclosing function. Java source rendering and the ordinary
application update path share the same IR operations.

The new body ledger records digests, physical and logical slots,
source locations and checked declaration identities. The earlier
emission and native ledgers retain their bytes. The selected product
adds a fixed archive profile alongside earlier profiles. The
predicate-taking Iterable methods, for/else and broader control flow
remain open.
[Contract](../../specs/r4-checked-boolean-stream-holders.md) ·
[Provenance](../../IMPORTS.md#m2363-checked-boolean-stream-bodies) ·
[Inventory](r4-inventory.md#2026-11-27-m2363-checked-boolean-stream-bodies)

## 2026-11-27 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsUnavailableLibraryShapesAndJavaSignatureCollisions' :typechecker:test --tests '*VerifiedLanguageSourceSetTest' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

Both CLI tests passed in 16.697 and 25.015 JUnit seconds. The
verified-source tests and the JVM refusal case passed. The latter
changes the checked input read's declaration identity in an isolated
export model and exercises the production checked emission entry.
The emitter refuses the mismatched stream before returning the
generated Java source map, preserving the existing staged file.
The shared category observer compiles and runs the guarded loops
and real mapped Ceylon producer in its existing javac and strict JVM
processes. See `build/m236-3/focused.log` and focused XML.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **574.6448741 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28
actionable tasks executed. All 99 CLI, 421 JVM and 174 checker
cases completed with zero failures, errors or skips. The 694
identities match M237.2, M236.2 and M229. CLI finished last.

The 1,038 frozen build and fixture inputs match before and after the
clean run at SHA-256
`d708746fc8ca82adc12ffb0a6213e3f1e5837ce8bb00620e86a10e7e17faa388`
on base `033fae9ac4373ac5cd2606712ceb9d67b1a2e7d0`. The wrapper
log, task timeline, test XML, identities and manifests are in
`build/m236-3/completion/`.
[Feedback history](development-feedback.md#2026-11-27-m2363-fresh-clean-validation)

## 2026-11-27 runtime growth review

The wrapper finished 0.427 seconds faster than M237.2 (−0.07%),
3.858 seconds faster than M236.2 (−0.67%) and 5.453 seconds slower
than M229 (+0.96%). The comparison to M229 flagged the expanded
linkage case at +5.473 seconds (+39.60%). No other case or wrapper
comparison met a growth threshold.

| Group | Cases | M229 JUnit seconds | M236.2 JUnit seconds | M237.2 JUnit seconds | M236.3 JUnit seconds | Median change to M237.2 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 13.821 | 18.484 | 19.206 | 19.294 | +0.088 |
| Expanded checked rejection | 1 | 4.551 | 7.572 | 7.248 | 7.323 | +0.075 |
| Historical Float guard | 1 | 22.713 | 23.236 | 23.000 | 22.470 | −0.530 |
| Other unchanged CLI controls | 97 | 515.576 | 518.893 | 515.032 | 515.086 | −0.001 |
| Unchanged JVM controls | 419 | 753.716 | 757.752 | 752.187 | 751.158 | −0.002 |
| Unchanged checker | 174 | 111.308 | 111.881 | 110.952 | 110.448 | 0.000 |

The earlier native-input rejection control is reported separately
and took 0.045 seconds versus 0.046 at M237.2, 0.017 at M236.2 and
0.004 at M229. The four unchanged linkage peers moved by at most
0.245 seconds from M237.2, 0.102 from M236.2 and 0.259 from M229.
JUnit group totals sum over overlapping forks.

M237.2 accounted for 5.385 seconds of the cumulative selected case
increase. Its independent review attributed about 4.423 seconds
to the added producer, refusal, fingerprint, Java observer and
selected builder phases. M236.3 adds 0.088 seconds to that case.
Five alternating fresh observer compilations and strict launches
gave medians of 0.846 and 0.314 seconds versus 0.805 and 0.303
at M237.2. The two source-only candidate builds averaged 7.347
seconds versus 7.452 at M237.2. The new observer shares the existing
producer, javac and JVM launches. Retaining its checked operations
and native failure paths is justified by the small measured increase.
See `build/m236-3/completion/timing.json` and
`build/m236-3/phase-timing/comparisons.json`.
[M237.2 review](milestone-237-2-native-metadata-foundation.md#2026-11-27-independent-review-round-1) ·
[M236.2 baseline](milestone-236-2-checked-generic-interfaces.md#2026-11-27-runtime-growth-review) ·
[M229 baseline](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

## 2026-11-27 reproducible selected product

~~~powershell
python build/m236-3/repro.py
~~~

Two independent exports verified all 257 original source streams
from bundled resources. They built from explicit local inputs in
7.745 and 6.949 seconds. The selected archives and reports match
byte for byte. Each archive contains 196 classes and 39 resources,
with all 234 indexed payloads independently verified.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `0dac0d5b4a19be85c9317e72e63f14d81afcd0c3b217685aa9a76c39525ee997` |
| `selection.tsv` | `9690722d8baf907d19ec342179bdf5a29609b5c4e2936c40276cff57751b3c4d` |

Only the three new holders and the checked body ledger were added.
Every earlier classfile, the native and generic ledgers, the eight
full wrapper source outputs and license payloads retain their bytes.
The branch ledger changes exactly three of 2,198 rows from omitted
to emitted CEYLON entries, giving 128 emitted rows across dispositions
and 1,478 omitted CEYLON rows. The 257 source rows, 116 platform
uses with 29 emitted, three separately attributed shorthand bodies,
64 metadata definitions and 14 native helper bindings match M237.2.
The new ledger records the operation edges and declaration identities
against the three unchanged source pins.
See `build/m236-3/repro.log` and `repro/branch-delta.tsv`.

## 2026-11-27 strict relocated execution

~~~powershell
pwsh -NoProfile -File build/m236-3/replay.ps1
python build/m236-3/replay-binaries.py
~~~

The selected runtime, separately compiled Ceylon Finite producer and
Java caller loaded from distinct relocated artifacts under
`-Xverify:all --limit-modules java.base`. The guarded observer checked
empty, all-true, all-false, mixed and decisive-prefix paths. Pulls
and acquisitions matched for every call, including repeated count.
The real `Mapped` stream preserved the source boxes and null, passed
only native Boolean flags to the holders, terminated before a failing
mapper or pull on decisive paths and propagated reached exceptions
by identity. The shared and separate Boolean observer launches
passed, along with the selected and archived category, scalar and
ordinary Array replay.

The raw compiled category program and six producer classfiles match
M237.2. The ordinary Array witness also has the same seventeen
classfiles. Disassembly confirms the primitive holder calls,
two virtual cursor slots, reference identity against canonical
Finished, the native conversion, both literal return paths and
the original scalar Integer update. See `build/m236-3/replay.log`,
`replay-binaries.log`, `holders-bytecode.txt` and
`observer-bytecode.txt`.

## 2026-11-27 independent review handoff

Review the staged candidate at `033fae9ac4373ac5cd2606712ceb9d67b1a2e7d0`.
Use the 1,038-path manifest in
`build/m236-3/completion/inputs-before.json` to reuse the clean checks.
Both independently built products and branch evidence are in
`build/m236-3/repro/`. The checked-body refusal, strict relocated
producer/observer and phase comparisons are recorded above.

## 2026-11-27 independent review round 1

**APPROVED.** The reviewer verified all 1,038 frozen inputs and
recounted 694 fresh passing identities with zero failures, errors
or skips. CLI finished last in the 574.6448741-second run. The
review confirmed the cumulative M229 flag and the measured 0.088
second marginal case growth against M237.2.

The reviewer verified both products and all 234 indexed payloads
per archive. The three original method-definition bindings and
their cursor and native operation attribution match the reviewed
selection. An independently compiled strict relocated probe checked
native Boolean handling, callback order and reentrant invocation.
A separate mutation of the selected checked input target was refused
before the emitter wrote sources. See `build/m236-3/review-round-1/`
and `build/m236-3/review-admission/`.
[Clean evidence](#2026-11-27-fresh-clean-validation) ·
[Growth review](#2026-11-27-runtime-growth-review)

## 2026-11-27 closure

The index and working tree match the approved 1,038-path manifest
`d708746fc8ca82adc12ffb0a6213e3f1e5837ce8bb00620e86a10e7e17faa388`
on base `033fae9ac4373ac5cd2606712ceb9d67b1a2e7d0`. M236.3 closes
the three checked Boolean stream holders. The broader M236 emission
envelope remains open. M238.1 is next and M237.3 remains pending.
