# M238.2 semantic model for an explicitly registered runtime

## 2026-11-27 implementation

The standalone descriptor builder stages 64 sources from the existing
compiler-model tree. The isolated javac source list contains those
files, the Fenix adapter and the existing language sources. Model and
common classfiles retain their original owners. The authenticated
model source and class ledgers map 62 unchanged files, two previously
adapted files and the Fenix adapter to their actual outputs, including
anonymous classes. All three applicable license roles are carried.
The model-enabled product is restricted to `--module-descriptors`.
Its exact index authenticates the complete entry set. The old
descriptor pins remain the base of the independently admitted Float
profiles. The descriptor-free mixed selected product keeps its
prior bytes and selection report.

The generated launcher verifies the artifact first and passes the
validated descriptor coordinates, package visibility, source paths
and the loaded String owner to a private bootstrap in the verified
loader. The adapter builds the actual Module, ModuleImport, Package
and Unit objects. The semantic `java.base "7"` import binds to the
boot-layer provider at `jrt:/java.base`. The adapter keeps the module's
Maven namespace alongside the graph because the original Module
provides group ID without a namespace setter.

The seven units keep original authenticated source paths. Their
full paths are assigned before package insertion. A class-identity
map binds the selected boxed String to its registered language
package. A different registration has different model objects and
class keys even for identical bytes. The existing registration's
same-path recheck verifies only the artifact. The verified resource
snapshot and graph remain available after a failed recheck.

The adapter is in a distinct Fenix runtime-model package, which
keeps its ownership separate from existing Fenix runtime helpers.
It receives only JDK types and uses the imported model in its own
loader. The public launcher API stays at the existing snapshot and
ownership boundary. The runtime package lookup is private.
[Contract](../../specs/r4-explicit-runtime-model-graph.md) ·
[Provenance](../../IMPORTS.md#m2382-registered-compiler-model-sources) ·
[Inventory](r4-inventory.md#2026-11-27-m2382-registered-semantic-graph)

## 2026-11-27 focused checkpoint

The first focused check passed the combined registration, complete
Float and descriptor-free selected linkage cases. The combined
observer uses a test-only application JAR with its typed observer
defined by the application child. The process classpath contains
the harness and application. Previous plain observers use a local
URL loader with the explicit runtime and library inputs. This keeps
all prior behavior checks in one process.

The final focused check adds authenticated ownership and license
assertions and reruns combined registration and the boxed Float
profile. During this edit a local test helper needed to declare the
existing digest helper's checked exception before Gradle could
compile the test. No full suite was run before freeze.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' :cli:prepareCompiler --offline --console=plain --max-workers=4
.\gradlew.bat :cli:test --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

The final combined case and boxed Float check passed in 38.759
and 8.474 JUnit seconds. See `build/m238-2/focused-broad.xml` and
`focused-final.xml`.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 ran all 28 actionable tasks. The wrapper exited 0 in
**586.1121028 seconds**. All 694 cases passed with no failures,
errors or skips. The 99 CLI, 421 JVM and 174 checker identities
match M237.3. CLI finished last.

The 1,043 inputs have matching frozen manifests at SHA-256
`ddf9155736e56e322b9fb3ae89441efca53d110469a005d18bbf1262739b9858`
on `5c16547dcf2f4a7bb849ad07573465c4758a4d98`. The wrapper was below
the 630-second batch reference. The timeline, full test identities,
case XML and freeze are in `build/m238-2/completion/`.

## 2026-11-27 runtime growth review

| Measure | M238.2 | M237.3 | M238.1 | M229 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper, seconds | 586.112 | 578.037 | 582.983 | 569.192 |
| Combined registration, JUnit seconds | 42.058 | 37.191 | 37.006 | 33.093 |
| Descriptor-free selected linkage, JUnit seconds | 20.044 | 19.889 | 19.535 | 13.821 |

The wrapper grew 8.075 seconds (+1.40%) from M237.3 and 16.920
(+2.973%) from M229, under the joint percentage and seconds screen.
The combined registration case grew 4.867 seconds (+13.09%) from
M237.3 and 8.965 (+27.09%) from M229, which flags the batch comparison.
It retains the earlier M238.1 directory and loader checks. Those
checks added 3.913 seconds to the M229 combined case. The
descriptor-free selected case retains its earlier cumulative signal
at +6.223 seconds (+45.03%) and added 0.155 seconds from M237.3.
Its runtime archive and report reproduce exactly. The remaining CLI,
JVM and checker medians against M237.3 moved by +0.009, +0.001
and 0.000 seconds. Four unchanged linkage peers moved between
−0.137 and +0.165 seconds.
[M238.1 growth evidence](milestone-238-1-explicit-runtime-registration.md#2026-11-27-runtime-growth-review) ·
[M237.3 growth evidence](milestone-237-3-native-primitive-array-views.md#2026-11-27-runtime-growth-review)

Five alternating runs measured each changed registration phase
against its prior equivalent using the two trusted local products.

| Phase | M237.3 median, seconds | M238.2 median, seconds | Delta |
| --- | ---: | ---: | ---: |
| Build the exact descriptor runtime | 3.625 | 5.213 | +1.588 |
| Strict registered JAR launch | 0.231 | 0.254 | +0.023 |
| Strict registered directory launch | 0.363 | 0.474 | +0.111 |
| Compile the prior and typed Java observers | 0.792 | 0.834 | +0.042 |
| Package the test-only application copy | 0.000 | 0.202 | +0.202 |
| Run the shared Java observer under strict verification | 2.037 | 3.545 | +1.508 |

The builder samples reproduced the authenticated products on each
iteration. The build increase covers isolated javac of the 64 pinned
model inputs, source and output reconciliation, and verification of the
larger artifact. The observer comparison uses the whole shared witness
in both versions. It includes exact expanded snapshots and their failure
fixtures, and publication and identity checks on the new loader-local
graphs. The additional typed class is compiled with the prior observer
group and copied only into the observer application's code source.
The measured phase differences total about 3.474 seconds. Removing
their new work would lose source-only model verification, an artifact
form or typed loader and snapshot coverage. The samples are under
`build/m238-2/phase-timing/` and `observer-timing/`.

The same Gradle single-case command ran sequentially in a detached
M237.3 checkout and the candidate. The combined case took 35.372 and
38.906 JUnit seconds, respectively. The +3.534-second matched
difference is within 0.060 seconds of the measured phases. Both cases
took longer during the clean runs with overlapping test tasks. All
previous coverage still runs. The two focused logs
and XML reports are `build/m238-2/matched-{baseline,candidate}.*`.

## 2026-11-27 reproducible product and strict relocation

The two independently staged builder resource sets were verified
against the raw local source manifest. Each produced a byte-identical
descriptor runtime with 180 classes, 29 resources and 208 indexed
payloads. All previous payloads except the index match the retained
M190 descriptor artifact. Both archives have the same source and
class ledgers, faithfully retain the three license roles and account
for all 95 compiler-model classes and both Fenix adapter classes.
A separate empty-classpath, empty-sourcepath javac compile of the
64 explicit source files reproduces all 95 original classfiles.

| Artifact or record | SHA-256 |
| --- | --- |
| Descriptor runtime JAR | `6decde0214e61d21c9d3ba9075e881d1bf8a6bbb287b8fe4d35b7d9e013c67ae` |
| Entry index, 25,372 bytes | `6853f8f513acb3a556017308e80eef3408ea9139452006b2387bd0bc70fe2c33` |
| Model sources | `66e5cb8311a015128d5bb23879bbebe2e582d2e7dd6be80ec71038edf511ac37` |
| Model classes | `3a01daa811a93eae21f3749ca8b2235985b3d4643a930dc386629d47da5a245f` |
| String owner binding | `84502b70f6ca69d80e7fc62d438982ceb6c342adc6975a3bced4d892131a946f` |

The current witness reproduces the same 46 lines in strict
registered JAR, registered directory and plain launches. The prior
M190 JAR also produces all 46 lines with both a freshly built and
previously built launcher. The 35 ordinary application classfiles
match the earlier witness. The typed observer separately compiled
against the new runtime alone and ran from a test-only application
copy. Its harness compiled against the application alone. Strict
replay confirmed the distinct graph and class ownership, successful
same-path recheck, and retained graph and resource after failure.

The compiler and the registered launcher refuse missing or modified
model classes. A substituted class accompanied by its own renewed
entry index is refused before application publication or startup.
The builder refuses missing and changed raw model source bytes. A
fresh source build of the selected primitive-view artifact reproduced
its previous JAR and report, and compiling against it emitted no
registered launcher. The separate Float profiles passed their
focused and fresh tests.

The archives, exact expanded image, isolated Java output,
reproducible commands and transcripts are under
`build/m238-2/repro/`, `repro.py` and `repro.log`.

## 2026-11-27 independent review handoff

Review at `5c16547dcf2f4a7bb849ad07573465c4758a4d98`. The before,
after and staged records under `build/m238-2/completion/` cover the
1,043 build, code and fixture inputs. The main risks are explicit
owner binding across loaders, snapshot and same-root behavior,
isolated model source and nested output attribution, private graph
initialization, preservation of the legacy/derived profiles and
the cumulative time disposition.

Declaring String in the package model, reading JVM declaration
metadata and converting reified descriptors to semantic types remain
open, alongside multi-artifact dependency linking and the broader
metamodel and serialization cycles.

## 2026-11-27 independent review round 1 and portability fix

Round 1 required a fix for the authenticated class ledger's ordering.
Sorting the host's `Path` objects let a case-sensitive path provider
reorder rows and change the authenticated index. The model build now
sorts normalized, slash-delimited entry names with case-insensitive
ordering and an exact-name tie-break. Attribution and modeled owners
are unchanged. The existing JVM descriptor case now uses ZIP filesystem
paths, which compare by exact spelling on either host. It checks two
real names with different native and ledger orders, and a pair whose
case-insensitive names tie. The combined CLI case still verifies the
actual ledger in the packaged product.

The targeted descriptor JVM and combined CLI cases passed in 0.170
and 38.720 JUnit seconds. The test identities stayed the same.
See `build/m238-2/round-2/focused.log` and the focused XML.

~~~powershell
.\gradlew.bat :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsMissingModifiedAndMisplacedLanguageDescriptorsBeforeStaging' :cli:test --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' :cli:prepareCompiler --offline --console=plain --max-workers=4
~~~

## 2026-11-27 round 2 clean validation and growth

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All 28 actionable tasks ran on the same Windows 11, Temurin 25 and
Gradle 9.2.1 host. The wrapper exited 0 in **579.976346 seconds**.
All 99 CLI, 421 JVM and 174 checker cases passed with zero failures,
errors or skips. The 694 identities match round 1 and M237.3.
CLI finished last.

The 1,043 inputs have matching before and after manifests at
SHA-256 `97bf137fd066763f4dd5975d9200ebbee55299f403e3829b787e0b6c00c27a14`
on `5c16547dcf2f4a7bb849ad07573465c4758a4d98`.
The wrapper, XML, timeline and comparisons are under
`build/m238-2/round-2/completion/`.

| Measure | Round 2 | Round 1 | M237.3 | M229 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper, seconds | 579.976 | 586.112 | 578.037 | 569.192 |
| Combined registration, JUnit seconds | 41.606 | 42.058 | 37.191 | 33.093 |
| Selected linkage, JUnit seconds | 19.632 | 20.044 | 19.889 | 13.821 |
| Descriptor ordering probe's existing case, JUnit seconds | 0.023 | 0.011 | 0.007 | 0.008 |

The wrapper changed by −6.136 seconds from round 1 and +10.785
(+1.89%) from M229. It met neither wrapper growth threshold and
remained under the batch timing reference. The combined registration
and selected linkage cases retain the cumulative signals at +8.513
seconds (+25.72%) and +5.811 seconds (+42.05%), respectively. Both
fell from round 1. The matched builder, launch and shared observer
measurements above account for the M238.2 registration changes. The
portability regression added 0.012 seconds against round 1. Test
coverage, class count and runtime graph work stay the same.

## 2026-11-27 round 2 reproducibility and review handoff

Both new independent source builds reproduced the initial JAR and
its authenticated index and class ledger byte-for-byte. The JAR is
`6decde0214e61d21c9d3ba9075e881d1bf8a6bbb287b8fe4d35b7d9e013c67ae`
and its 25,372-byte index is
`6853f8f513acb3a556017308e80eef3408ea9139452006b2387bd0bc70fe2c33`.
All 208 payloads and the 95 separately compiled model classes
verified again. The portability probe enumerated the rebuilt JAR's
actual owners through ZIP filesystem paths and produced all 97
ledger entries in order. Native ordinal sorting would shift 15
positions.

Strict replay passed for the registered JAR and expanded
directory, the typed model observer, ordinary classpath launch, and
the original descriptor JAR with both launchers. Negative model
source, model payload and changed-index input checks passed. The
descriptor-free selected product again reproduced its prior JAR
and report without emitting a registered launcher.

The round 2 working and staged freeze, reproduction transcript,
new payloads and portable ordering probe are in
`build/m238-2/round-2/`. The candidate is ready for independent
round 2 review.

## 2026-11-27 independent review round 2

**APPROVED.** The reviewer verified the frozen inputs and the
normalized class ordering. The ZIP filesystem produced all 97
ledger rows and confirmed that ordinal ordering would move 15 of
them. Both rebuilt products matched the reviewed archive, index and
all 208 indexed payloads. Independent javac reproduced the 95
imported model classes. The typed observer and current and earlier
launchers passed strict relocation. The clean run passed all 694
tests in 579.976346 seconds. The review accepted the measured
registration costs and retained cumulative timing findings.

## 2026-11-27 closure

The working tree and staged index match the 1,043 reviewed build
and fixture inputs at SHA-256
`97bf137fd066763f4dd5975d9200ebbee55299f403e3829b787e0b6c00c27a14`
on `5c16547dcf2f4a7bb849ad07573465c4758a4d98`. M238.2 closes the
loader-local semantic registration scope. M238 remains open for
nominal type resolution and the remaining model and runtime work.
M238.3 is next and M237.4 remains pending.
