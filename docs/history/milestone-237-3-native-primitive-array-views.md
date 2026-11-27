# M237.3 Java-boxed primitive-array views

## 2026-11-27 implementation

All eight wrapper compilation copies select both original
`getArray` declarations. The executable static declaration sends its
primitive carrier directly to the corresponding original
`Array.instance` overload. The zero-argument declaration retains
its throwing body and type metadata. The full generated wrapper
sources keep their existing pins and bytes.

The selected native Array now retains the primitive carrier and
uses the original Java-class boxing and unboxing paths, along
with the original reference fast path. Its private storage
classification uses the existing nullable-first check and the
selected descriptor's nominal `getKlass` operation. The enum
contains the eight Java primitive routes and the admitted
reference route. JDK 25 emits that enum owner as the sole new
class. The public iterable constructor still checks its nullable
Ceylon Integer descriptor before selecting or reading the input.

The original primitive and reference branches now perform sequence
copies, reversed spans and measures. Empty native slices keep their
element descriptor through the upstream empty reference sentinel.
Wrapping a supplied empty primitive instead preserves that carrier
by identity. Canonical Empty, List tails, Index mutator dispatch and
the separate complete Float runtime keep their prior entry points.
The distinct view ledger records each pair's physical descriptor,
original lines and compiled owners. The earlier wrapper ledger
retains the 24 deferred constructor/iterable helpers.
[Contract](../../specs/r4-native-primitive-array-views.md) ·
[Provenance](../../IMPORTS.md#m2373-java-boxed-primitive-array-views) ·
[Inventory](r4-inventory.md#2026-11-27-m2373-java-boxed-primitive-array-views)

Named constructors, Ceylon-boxed views, general wrapper lowering
and other Array operations remain open.

## 2026-11-27 focused checkpoint

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsMissingAndModifiedNativeInputsBeforeStaging' :cli:prepareCompiler --offline --console=plain --max-workers=4
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

The historical Float, registration and pin rejection cases passed.
The first selected linkage run found the prior reference-only
bytecode expectations for the native copy helpers. The assertions
now require the original reference call and the restored eight
primitive calls in source order. The final selected linkage run
passed. It includes eight exact typed wrapper calls, the direct
native delegation and signatures, unchanged throwing witnesses, and
the relocated live and copied storage behavior. A smaller separate
Java preflight compiled the same observer against the seed runtime
alone and passed under strict verification.
See `build/m237-3/focused.log`, `focused-final.log` and focused XML.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle
9.2.1 ran all 28 actionable tasks. The wrapper exited 0 in
**578.0372186 seconds**, below the 630-second batch reference. The
99 CLI, 421 JVM and 174 checker cases match the baseline identifiers.
All 694 passed with no failures, errors or skips. CLI finished last.

The 1,038 frozen inputs have matching before and after manifests at
SHA-256 `7c1ee9836706fb84c28740a66cfc298f7db6f87c91eda957406a83ac9470d901`
on `da7fa30cc6dddad9340c6462862ecbffb074ae9d`. Only the five
implementation files and two existing test inputs differ from the
baseline manifest. The wrapper log, timeline, environment, XML,
case identities and manifests are in `build/m237-3/completion/`.

## 2026-11-27 runtime growth review

| Measurement | M237.3 | M238.1 | M236.3 | M229 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper, seconds | 578.037 | 582.983 | 574.645 | 569.192 |
| Selected linkage, JUnit seconds | 19.889 | 19.535 | 19.294 | 13.821 |
| Combined registration peer, JUnit seconds | 37.191 | 37.006 | 33.753 | 33.093 |

The wrapper moved −4.946 seconds from M238.1 and +8.845 seconds
(+1.55%) from M229. The combined registration peer moved by
+0.185 seconds from M238.1 and +4.098 seconds (+12.38%) from M229.
Neither crosses the screen. The selected case adds +0.354 seconds
(+1.81%) to M238.1 and retains the cumulative flag at +6.068 seconds
(+43.90%) against M229. The 97 remaining CLI control cases had a
−0.010-second median delta against M238.1. The 419 JVM controls had
the same median change, and the 174 checker controls had zero
median change. The four unchanged linkage peers moved between
−0.047 and +0.023 seconds.

The cumulative signal includes the M237.2 independent investigation,
which attributed approximately 4.423 seconds to the existing
producer, refusal, fingerprint, separate Java compile/launch and
builder phases. M236.3 and M238.1 recorded the following small
marginal differences. M237.3 reuses the same isolated runtime build,
category observer compilation and strict consumer launch. Its new
view assertions use the already compiled primitive observer in
that launch. The added all-carrier checks exercise the native alias
and copy branches without adding a maintained test process.
[M237.2 phase investigation](milestone-237-2-native-metadata-foundation.md#2026-11-27-independent-review-round-1) ·
[M236.3 growth evidence](milestone-236-3-checked-boolean-stream-holders.md#2026-11-27-runtime-growth-review) ·
[M238.1 growth evidence](milestone-238-1-explicit-runtime-registration.md#2026-11-27-runtime-growth-review)

Five alternating matched runs of the eight Java fixtures took median
0.845 seconds to compile at M238.1 and 0.885 at M237.3. The strict
combined observer launch took 0.325 and 0.322 seconds, respectively.
Both comparisons used separate producer, generated application,
observer and runtime artifacts, cleared Java environment overrides
and kept `java.base` as the strict launch module limit. Samples are
in `build/m237-3/phase-timing/comparisons.json`.

Five alternating builder runs using one verified source export had
median times of 6.239 seconds at M238.1 and 6.314 at M237.3. The
M238.1 comparison restores all five prior compiler source files
and their nested classes in an isolated JVM library. Every run
reproduced its reviewed or candidate JAR and report bytes. The
0.074-second builder delta and 0.040-second observer compilation
delta are small beside the inherited cumulative increase. These
measurements support retaining the verified storage branches and
all-carrier replay in the existing test. See
`build/m237-3/builder-timing/comparisons.json`.

## 2026-11-27 reproducible selected product

Each isolated source export copied 257 inputs from the project
resources and matched each to the authoritative source manifest.
The builder ran from an ignored evidence directory with the
prepared CLI distribution and an explicit export path.

~~~powershell
java -cp <prepared-cli-lib-wildcard> org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --selected-string-contains-every <verified-source-export> <output>
~~~

The JARs, reports and eight full generated wrapper sources matched
byte-for-byte in both builds. The wrapper texts also matched the
reviewed prior output. Both copies contained 197 classes and 40
resources. All 236 indexed payload lengths and SHA-256 values
matched their contents. The new entries are the view ledger and
the native ArrayType enum. Only the eight wrapper classes, native
Array and its existing nested iterator, and the three affected
prior records differ from the previous product. The iterator has
identical executable disassembly. The native source digest, all 24
deferred wrapper helper omissions, 257 source rows, 2,198 checked
declaration rows with 128 emitted branches, 116 platform rows and
prior binding sections were verified. The selector returned exit 2
for substituted view-ledger bytes and published no application.

| Artifact | SHA-256 |
| --- | --- |
| `string.jar` | `aaca60ffd6e9074b3141252a6a08e8ba505cd318a1dc7b3bfa0065433238dbdb` |
| `selection.tsv` | `60f1460c6079a68ca92400be2b4629a9d06fc5bae06af0960f0988ac4617f0af` |

The two exports and outputs are under `build/m237-3/repro/`.
The comparison and negative selector result are in
`build/m237-3/repro.log`.

## 2026-11-27 strict relocated replay

The primitive observer compiled alone against the rebuilt selected
runtime and checked distinct runtime and observer code sources after
both JARs moved. Every primitive carrier ran through its static
getter, shared writes, copied slices and sequence, canonical empty,
checked mutator, native bounds and terminal cursor. Verified
generic returns, original metadata, direct native bytecode calls,
and the throwing instance getter remained visible in the product.

~~~powershell
java --limit-modules java.base -Xverify:all -cp 'runtime.jar;view-observer.jar' SeedViews runtime.jar view-observer.jar
~~~

The combined relocated observer also passed with the separately
generated category application and producer. Replays covered the
nullable Array, selected sequences, checked Boolean streams,
serialization and native metadata, OS and previous ordinary
application. The already-compiled category, observer and producer
from the M236.3 selected product ran against the rebuilt JAR. The
separate Float and combined registration cases passed in the fresh
suite. See `build/m237-3/replay.log`, `direct.log`, `bytecode.txt`,
`replay/relocated product/` and `direct-relocated/`.

## 2026-11-27 independent review handoff

Review the staged candidate against
`da7fa30cc6dddad9340c6462862ecbffb074ae9d`. The implementation
and fixture delta paths are listed in
`build/m237-3/completion/input-delta.json`. The freeze, completion,
staged verification, focused XML, timing samples, two archive
pairs, negative selector and replay are under `build/m237-3/`.
The most relevant edges are all eight typed carriers and their
generic results, real storage identity and failure precedence,
copied sequence/slices around mutation, the closed input descriptor
boundary and prior profile selection. Independent review is pending.

## 2026-11-27 independent review round 1

**APPROVED.** The independent review verified the frozen inputs and
recounted 694 passing cases, with CLI last in the 578.0372186-second
clean run. It accepted the investigation of the cumulative selected
linkage signal and the matched builder, Java compilation and strict
launch measurements. The selected case increased 0.354 seconds from
M238.1.

Both reproduced products reconciled all 236 indexed payloads, the
eight unchanged full generated wrapper sources and all 24 deferred
helper entries. The reviewer confirmed all eight original static and
native alias paths, copied views and bytecode signatures. Strict
relocation passed for the current observers and for the previously
compiled category, observer and producer against the new runtime.

## 2026-11-27 closure

The working tree and staged index match the reviewed 1,038 build
and fixture inputs at SHA-256
`7c1ee9836706fb84c28740a66cfc298f7db6f87c91eda957406a83ac9470d901`
on `da7fa30cc6dddad9340c6462862ecbffb074ae9d`. M237.3 closes the
eight Java-boxed primitive views. The broader M237 native envelope
remains open, including the five Ceylon-boxed views and the omitted
wrapper helpers. M238.2 is next.
