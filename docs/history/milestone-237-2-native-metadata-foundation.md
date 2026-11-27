# M237.2 complete native metadata definitions

## 2026-11-27 implementation

The selected builder now compiles all 64 original Java metadata
definitions from the pinned model tree. It verifies their raw bytes
against the existing native catalog before checking the frontend
export. The 15 previous selected inputs and the existing native Float
Array `ConstructorName.java` copy are reused. The other 48 are exact
upstream blobs with original licenses and whitespace. Catalog path and
digest comparison locks carry forward for the 163 runtime sources, 14
admitted runtime helpers and 64 metadata sources.

Earlier metadata pins in the builder must match the selected catalog
by resource, upstream path and digest. Each reuses the verified byte
array and the same Java compilation unit. The existing syntax-backed
owner guard checks the selected sources together, including secondary
and member JVM names. Post-javac reconciliation requires the exact
catalog-derived 64 class paths under the metadata package. A separate
ledger joins each source, source pin, class entry and class hash.
The 14 runtime helper bindings and earlier profile fingerprints carry
forward. The selected runtime retains the original model license.
[Contract](../../specs/r4-native-metadata-foundation.md) ·
[Provenance](../../IMPORTS.md#m2372-original-model-metadata-definitions) ·
[Inventory](r4-inventory.md#2026-11-27-m2372-complete-native-metadata-definitions)

The relocated observer checks all 62 annotation definitions and both
enums, including 38 runtime, 21 explicit class, one implicit class and
two source retentions. Representative actual classfiles distinguish
runtime-visible `Module` and `Final`, classfile-only
`AnnotationInstantiation` and `NamedArgument`, and source-only
`NeedsVoidBridge`. The Java observer reads explicit and defaulted
nested `Import` values, both enums, `ConstructorName` and existing
native/generated annotation consumers. This increment supplies the
definition package. General generated metadata application, model
reading and wider native linkage remain open.

## 2026-11-27 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsMissingAndModifiedNativeInputsBeforeStaging' --tests '*LanguageLibraryBuilderTest.rejectsUnavailableLibraryShapesAndJavaSignatureCollisions' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

Both CLI cases passed in 16.497 and 24.739 JUnit seconds. The JVM
staged collision and missing or modified input cases passed. The
public builder rejected corrupted bytes for `Module.java`, reused
`ConstructorName.java` and previously selected `Ceylon.java` before
checking the export or creating an output directory. The complete Float
profile loaded the genuine Array constructor marker and classfile
inspection confirmed its original name. See `build/m237-2/focused-final.log`
and the focused CLI and JVM XML.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **575.0720229 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1.
All 28 actionable tasks executed. All 99 CLI, 421 JVM and 174 checker
tests passed with zero failures, errors or skips. The 694 identities
match M236.2, M237.1 and M229. CLI finished last in all four runs.

All 1,036 frozen build and fixture inputs match before and after the
clean run on base `cc64b8797aaaaeb6de5698931fb00b1a13341899`. The
manifest SHA-256 is
`edec5607f2d1e4b70126ae7d43275652ea6a53d87d3f88e3f6969b9300ff15fe`.
See the wrapper log, timeline, identities and XML in
`build/m237-2/completion/`.
[Feedback history](development-feedback.md#2026-11-27-m2372-fresh-clean-validation)

## 2026-11-27 runtime growth review

The wrapper finished 3.431 seconds faster than M236.2 (−0.59%),
7.280 seconds faster than M237.1 (−1.25%) and 5.880 seconds slower
than M229 (+1.03%). The comparison to M229 flagged the expanded
selected linkage case at +5.385 JUnit seconds (+38.96%). No other
individual case or wrapper comparison met a growth threshold.

| Group | Cases | M229 JUnit seconds | M237.1 JUnit seconds | M236.2 JUnit seconds | M237.2 JUnit seconds | Median change to M236.2 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Expanded selected linkage | 1 | 13.821 | 18.253 | 18.484 | 19.206 | +0.722 |
| Historical Float marker case | 1 | 22.713 | 24.003 | 23.236 | 23.000 | −0.236 |
| Native input rejection | 1 | 0.004 | 0.018 | 0.017 | 0.046 | +0.029 |
| Unchanged CLI controls | 97 | 515.576 | 522.284 | 518.893 | 515.032 | −0.004 |
| Unchanged JVM controls | 419 | 753.716 | 761.694 | 757.752 | 752.187 | −0.007 |
| Unchanged checker | 174 | 111.308 | 113.759 | 111.881 | 110.952 | 0.000 |

The JVM controls exclude the historical collision case, which took
7.248 seconds versus 7.572 at M236.2, 4.891 at M237.1 and 4.551 at
M229. Maximum absolute changes for the four unchanged linkage peers
were 0.251 seconds versus M236.2, 0.379 versus M237.1 and 0.272
versus M229. JUnit group totals sum over overlapping forks.

M236.2 already accounted for 4.663 seconds of the cumulative
selected case increase. Two source-only candidate builds averaged
7.452 seconds, compared with 6.958 for the two archived M236.2
builds. Five alternating fresh measurements of the separate Java
observer compilation and strict packaged launch put their medians
at 0.737 and 0.285 seconds, compared with 0.686 and 0.226 on M236.2.
Those component measurements cover the extra metadata source,
classfiles and runtime reflection work. The expanded case reuses its
existing builder, javac and child JVM. The admitted coverage accounts
for the observed increase and is retained. See
`build/m237-2/completion/timing.json` and
`build/m237-2/phase-timing/comparisons.json`.
[M236.2 baseline](milestone-236-2-checked-generic-interfaces.md#2026-11-27-runtime-growth-review) ·
[M237.1 baseline](milestone-237-1-native-source-foundation.md#2026-11-27-runtime-growth-review) ·
[M229 baseline](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

## 2026-11-27 reproducible selected product

~~~powershell
python build/m237-2/repro.py
~~~

Two independent exports each verified 257 bundled streams. Builds
from explicit local exports in an isolated working directory took
7.851 and 7.053 seconds. The JAR and report are byte-identical.
Each selected runtime has 193 classes and 38 resources. The archive
comparison verified all 230 indexed payloads in each build.

| Product | SHA-256 |
| --- | --- |
| `string.jar` | `7f78db686818faa4a781cb46086bea38d93d4ba5ca4e1b73a6bf1e34636b932d` |
| `selection.tsv` | `f73bbd9116440e09dc424729f12103ed5b5bb25d7666387c2b336651810b29a1` |

The 49 added classes and separate metadata ledger account for all
new entries. Every earlier class, including the 15 previous
metadata definitions, retains its bytes. Both builds preserve the
eight full generated wrapper sources, model license, 14 native
helper rows and all prior per-family report sections. This preserves
the 2,198 branch rows with 125 emitted, all 257 source rows, 116
platform uses with 29 emitted, the three shorthand refinements and
the native Array.set edge. All 64 metadata ledger rows join the
original verified sources and exact compiled class bytes.
See `build/m237-2/repro.log`.

## 2026-11-27 relocated and isolated replay

~~~powershell
pwsh -NoProfile -File build/m237-2/replay.ps1
python build/m237-2/standalone.py
~~~

The combined and separate Java observers compiled against the
selected runtime alone and ran from distinct relocated JARs under
`-Xverify:all --limit-modules java.base`. The earlier category,
ordinary Array and combined historical witnesses also passed.
The metadata-only build compiled the 64 verified sources with
empty class, source, module and processor paths. JDK class-file
inspection compared every definition's flags, binary name,
annotation values and defaults, method descriptors and enum
constants. All 64 isolated classfiles match the selected classes
byte for byte. `jdeps` reports only `java.base`. The standalone
consumer repeated the annotation retention, nested value and enum
checks from the relocated metadata-only JAR.

A separate staged source listed the case alias `module` as a
secondary declaration beside an unrelated class. The existing
production owner guard rejected the conflict against the real
`Module.java` before javac emission. See `build/m237-2/replay.log`,
`standalone.log`, `standalone/classfile-definitions.tsv` and
`MetadataOwnerCollision.java`.

## 2026-11-27 independent review handoff

Review the candidate on `cc64b8797aaaaeb6de5698931fb00b1a13341899`.
Use the 1,036-path manifest in
`build/m237-2/completion/inputs-before.json` to reuse the clean suite.
Both independently rebuilt products are in `build/m237-2/repro/`.
The 48 imported upstream sources retain their original end-of-line
whitespace, which is verified against the source pins.

## 2026-11-27 independent review round 1

**APPROVED.** The reviewer verified all 1,036 frozen inputs and
recounted 694 fresh tests with identical identifiers and zero
failures, errors or skips. The run finished in 575.0720229 seconds,
with CLI last. The reviewer checked all 230 archive payloads,
independently compiled all 64 pinned metadata definitions with
byte-identical output, and passed the strict relocated observer.
Independent missing and modified input probes and a secondary
metadata owner expressed through a Unicode escape were rejected.

The reviewer attributed about 4.423 seconds of the 5.385-second
M229 case delta to required phases. The finite producer added 0.135
seconds, the refusal path 0.900, fingerprint checks 0.040, separate
Java compilation and launch 1.278, and the selected builder 2.070.
The implementor's closer comparison to M236.2 measured 0.494 seconds
in builder averages and 0.051 and 0.058 seconds in paired observer
compilation and strict-launch medians. Both comparisons support
retaining the expanded coverage in the existing shared case.
Independent evidence is in `build/m237-2/review-round-1-91k6_z4t/`.
[Growth review](#2026-11-27-runtime-growth-review) ·
[Product evidence](#2026-11-27-reproducible-selected-product)

## 2026-11-27 closure

The staged and working inputs match the approved 1,036-path manifest
`edec5607f2d1e4b70126ae7d43275652ea6a53d87d3f88e3f6969b9300ff15fe`
at base `cc64b8797aaaaeb6de5698931fb00b1a13341899`. M237.2 closes
the 64 original Java metadata definitions. The upstream source bytes
including whitespace are preserved. The M237 envelope remains open.
M236.3 is next and M238.1 remains pending.
