# M237.4 Ceylon-boxed primitive-array views

## 2026-11-27 implementation

Each of the five original named wrapper getters delegates to its
pinned Array factory. The zero-argument guards keep their original
metadata and throwing bodies. The eight full generated wrapper
texts retain the reviewed template and filter hashes. The selected
native Array keeps the common primitive backing, populates the
corresponding typed field for a Ceylon view and uses the original
box and unbox operations. Both alias families and inherited List
tails see writes to the same carrier. Sequences, reverse spans and
measures copy it. The native empty slice sentinel selects an empty
array of the right primitive type, while wrapping an empty supplied
carrier preserves that carrier by identity.

The selected scalar build compiles one whole native Byte, one
bounded Float and one reified Integer. The selected checked export
supplies the Binary, Summable, Invertible and aliases dependencies.
The M191 staged numeric inputs supply the bounded Float and mixed
Integer equality code. Integer also retains its actual descriptor
members selected from native source. The builder keeps the nullable
Ceylon Integer reference constructor and original Java view routes.
The separately verified complete Float profile has its own binding
and source set.

The existing numeric protocol and Byte ledgers carry their original
signatures into the mixed artifact. Provenance records whole Byte
and partial Float and Integer, six scalar and protocol root branches,
and the two sets of primitive factory bindings. A new Ceylon view
marker selects the mixed artifact's exact authenticated index ahead
of the historical standalone numeric profiles.
[Contract](../../specs/r4-native-ceylon-boxed-array-views.md) ·
[Provenance](../../IMPORTS.md#m2374-ceylon-boxed-primitive-array-views-and-scalar-owners) ·
[Inventory](r4-inventory.md#2026-11-27-m2374-ceylon-boxed-primitive-array-views)

## 2026-11-27 focused checkpoints

The scalar checkpoint passed a separate typed Java consumer under
strict relocation. It observed actual Byte through typed and erased
Binary, Summable and Invertible, real Float scalar operations,
Integer reification and symmetric precision-bounded equality. One
selected artifact supplied all three owners, so the five aliases
proceeded in the same checkpoint.

The runtime-only Java observer then passed for all eight Java
getters and five named Ceylon getters. A separate Ceylon application
printed nine expected scalar lines, and the compiler output had no
copies of the three runtime-owned scalars. The broad focused run
passed the complete Float profile, registered model witness and JVM
native-input check. The selected case identified a report expectation
that still counted the three newly emitted checked protocols as
omitted. The updated selected case passed with exact counts, real
factory signatures and actual descriptor-field load assertions.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsMissingAndModifiedNativeInputsBeforeStaging' :cli:prepareCompiler --offline --console=plain --max-workers=4
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

See scalar and typed probe sources and the focused XML and build logs
in `build/m237-4/`.

The final selected linkage case took 19.096 JUnit seconds.
The focused complete Float and registration peers took 23.815
and 36.751 JUnit seconds.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 ran all 28 actionable tasks. The wrapper exited 0 in
**582.4353276 seconds**. The 99 CLI, 421 JVM and 174 checker cases
match M238.3. All 694 passed with zero failures, errors or skips.
CLI finished last.

The 1,047 inputs have matching before and after manifests at SHA-256
`0cc6eb7a7913e972a25b02d028453f570d725b928b2f6af0600d0c1c54de8c59`
on `c06b1f57c901ed44b4de53ad31073519a2e91ee3`. The wrapper,
full XML, timeline and comparisons are in `build/m237-4/completion/`.

## 2026-11-27 runtime growth review

| Measure | M237.4 | M238.3 | M237.3 | M229 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper, seconds | 582.435 | 582.635 | 578.037 | 569.192 |
| Selected linkage, JUnit seconds | 19.774 | 19.845 | 19.889 | 13.821 |
| Combined registration, JUnit seconds | 41.691 | 42.170 | 37.191 | 33.093 |

The wrapper moved by −0.200 seconds from M238.3 and +13.244
seconds (+2.33%) from M229. Both are below the wrapper growth
screen and the batch timing reference was met. The selected and
registration cases retain their cumulative signals at +5.953
seconds (+43.07%) and +8.598 seconds (+25.98%). Their marginal
changes were −0.071 and −0.479 seconds. The unchanged CLI linkage
peers moved between +0.008 and +0.050 seconds. The remaining
CLI, JVM and checker median case deltas were +0.008, +0.006 and
0.000 seconds. The five new native paths share the existing
selected builder, observer compilation and relocated launch.
Earlier investigations account for the retained cumulative work.
[M238.3 growth evidence](milestone-238-3-registered-nominal-type-model.md#2026-11-27-runtime-growth-review) ·
[M237.3 growth evidence](milestone-237-3-native-primitive-array-views.md#2026-11-27-runtime-growth-review)

Three alternating selected builder pairs had medians of 6.306
seconds at M238.3 and 6.490 at M237.4. The baseline restored all
changed compiler source owners and the previous native catalog
in an isolated distribution. Each build reproduced its exact
artifact and report. Five alternating runs of the eight Java
fixtures took median 0.881 and 0.926 seconds to compile. Strict
observer launch took 0.324 and 0.341 seconds, respectively. These
phase differences total about 0.246 seconds for the extra owners
and shared typed observer checks. The suite retains its prior
processes and scenarios. Samples are in `build/m237-4/builder-timing/`
and `phase-timing/`.

## 2026-11-27 reproducible product and strict relocation

Two independent explicit exports verified all 257 source streams
and produced byte-identical runtimes and selection reports. Both
products contain 205 classes and 45 resources. All 249 indexed
payloads matched their sizes and hashes. The eight complete wrapper
files match the earlier texts, the 24 deferred helper entries are
still absent, and the native Array source digest is unchanged.

| Artifact | SHA-256 |
| --- | --- |
| `string.jar` | `9f726531616f03d8eb59bbece6d1af3446c47abd6c54370b4fe251eada0a111d` |
| `selection.tsv` | `44d7f39411120903a996a2e8399a2e67fc8e4aa5ce48179b586c5983a49a68ca` |
| Entry index, 29,322 bytes | `01b728a18a4ce9652010e4b9435a7627081d4e196898f8114a6513de493b2b82` |

The Byte class, five protocol classes and aliases projection match
the classes in the independent M219 product. The selected Float
matches the earlier M191 bounded box. The prior Array iterator
class has different source line information and identical executable
disassembly. The remaining changed prior classfiles are Array,
ArrayType, Integer and the five named wrappers. The selector
refused modified Java and Ceylon view ledgers, modified scalar
bindings and a forged index before publication.

A standalone Java observer compiled with the selected runtime
alone and passed from separately relocated runtime and observer
JARs under strict verification. Combined replay covered the
earlier selected Ceylon producers and Java observers and verified
the earlier mixed artifact and its compiled callers. An earlier
observer and producer also ran against the rebuilt runtime. The
current compiled Ceylon scalar witness printed the exact nine
expected lines without embedded Byte, Float, Integer or NumericValue
classfiles. The separately relocated M219 artifact passed both its
41-line scalar and 377-line combined oracles. A fresh build of the
complete Float profile retained its actual native owner and marker
bytes and also passed the 377-line replay.

See `build/m237-4/repro/`, `repro.log`, `replay.log`,
`direct.log`, `bytecode.txt` and `numeric-replay-final.log`.
The archived Float observer uses explicit application and runtime
properties to verify defining code sources.

## 2026-11-27 independent review handoff

Review the staged selection against
`c06b1f57c901ed44b4de53ad31073519a2e91ee3`. The before, after and
staged manifests in `build/m237-4/completion/` cover 1,047 inputs.
Review the five pairs of wrapper and native instructions, exact
scalar ownership, shared primitive writes, copied results, typed
empty slices and preserved nullable admission. The two rebuilt
artifacts, negative selector checks, scoped compiler and runtime
replay and timing samples are under `build/m237-4/`.

Named constructors, original wrapper iterable companions and the
complete mixed Float dependency surface remain open.

## 2026-11-27 independent review round 1

**APPROVED.** The reviewer verified all 1,047 frozen inputs and
recounted 694 passing cases in 582.4353276 seconds. Both reproduced
archives reconciled all 249 indexed payloads. The 13 strict
accessors preserve actual primitive identity and boxing. Independent
precision, failed null write and copy constructor probes passed.
The prior mixed callers, scalar program and complete Float runtime
passed strict replay, including the 377-line Float oracle. The review
accepted the existing cumulative growth disposition and the measured
0.246-second marginal phase cost.

## 2026-11-27 closure

The working tree and staged index match the 1,047 reviewed build
and fixture inputs at SHA-256
`0cc6eb7a7913e972a25b02d028453f570d725b928b2f6af0600d0c1c54de8c59`
on `c06b1f57c901ed44b4de53ad31073519a2e91ee3`. M237.4 closes the
five Ceylon-boxed primitive views and their bounded scalar owners.
The broader native M237 work remains open. M238.4 is next and
M236.4 remains pending.
