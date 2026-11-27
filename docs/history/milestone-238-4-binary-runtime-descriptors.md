# M238.4 binary runtime descriptors

## 2026-11-27 implementation

The checked module and six package descriptors emit seven distinct
package-private final JVM holders. Their byte-bound ledger records each
checked source path and digest, generated Java digest, JVM name, class
entry and digest, and the Fenix emission source. The original UTF-8
properties and checked descriptor sources remain unchanged. The module
contains its declared `java.base "7"` import with the JVM backend.
The three additional metadata definitions come from the existing native
catalog. The original Ceylon annotation keeps its earlier owner.

After compiler and launcher admission by exact index, the registered
bootstrap passes defining-loader class keys and snapshot bytes to the
reader. JDK ClassFile decodes actual holder annotations and the definitions'
`AnnotationDefault` attributes. The two original model mirror interfaces
represent annotation names, ordered lists, typed scalar values and nested
annotations. Agreement with the verified source record gates graph
publication. The graph uses binary values for module and package identity,
version, group, visibility and the JVM import. The authenticated record
still supplies the coordinate namespace and installed provider location.
The graph retains the seven descriptor units, two nominal units,
String ownership and canonical Character and Singleton types. Identity
maps connect the source model objects and actual holder classes in both
directions within one registration.

The prior exact registration paths keep their existing generated bootstrap
calls. The binary descriptor product uses a new index distinct from the
selected String profile and the earlier descriptor, model and nominal
profiles. Derived Float continues through its existing selector.
[Contract](../../specs/r4-binary-runtime-descriptors.md)
[Provenance](../../IMPORTS.md#m2384-binary-runtime-descriptors)
[Inventory](r4-inventory.md#2026-11-27-m2384-module-and-package-descriptor-classfiles)

## 2026-11-27 focused validation

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsMissingModifiedAndMisplacedLanguageDescriptorsBeforeStaging' --offline --no-build-cache --console=plain --max-workers=4
~~~

Both existing cases passed in 40.660 and 0.204 JUnit seconds respectively.
The extended observer compares independent reflection and binary mirrors
in the JAR and expanded-directory registrations and checks graph ownership,
ordered metadata, omitted defaults, holder identity and nominal applications.
The direct reader receives six independently transformed sets of raw classfiles
covering conflicting and missing metadata defaults, a cross-package classfile,
a nested value of incorrect JVM type, a duplicate element and an omitted
required name. Admission rejects a substituted indexed holder. A failed
directory refresh leaves the original nominal graph, holder and bytes active.
The combined strict application oracle retains all 46 lines. Focused logs
and XML are under `build/m238-4/`.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 executed all 28 actionable tasks. The wrapper exited 0 in
**589.230667 seconds**. All 694 tests passed with no failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker test identities match M237.4.
CLI finished last. The batch's 630-second reference was met.

The 1,051 inputs on `9678c7a846c320ff4625e9d7cb4b1b0129ab8d0a` had
matching before and after manifests with SHA-256
`345bdaaa76e5c582ea1925ab62008f4030bc6a8b5fba5739893bbbf1f18c3bc9`.
The wrapper log, timeline, full XML, counts, deltas and comparison
data are in `build/m238-4/completion/`.

## 2026-11-27 binary and relocation evidence

Run `python build/m238-4/repro.py` from the repository root after staging
the compiler. The two isolated source exports rebuilt the same JAR at
SHA-256 `2ccdbf4e96b17e44f28237e00edcd1e16f0457e52d6e7131c4ff4c66e5aaceac`.
Every one of 231 indexed payloads matched its size and digest. Each
archive has 200 classes and 32 resources including the 28,286-byte index
at `9e5d8a15ea044357655e210db773ca1d2a6206ffcd1382de222ed8f8ae063862`.

| Output added to the descriptor product | Classes |
| --- | ---: |
| Checked module and package holders | 7 |
| Existing Module, Package and Import metadata owners | 3 |
| Original annotated and annotation mirror interfaces | 2 |
| Fenix binary reader and its records | 4 |

The previous adapter and its graph are two changed classes. The other
previous classes keep their bytes. Independent empty-path javac reproduced
the 95 existing imported-model classes and both mirrors. Each of the seven
generated Java files matched its ledger digest. The separate holder compile
reproduced their classfiles and all four metadata definitions, which match
the existing selected product. The independent classfile reference checked
Ceylon 8.1, UTF-8 text, author order, element shapes and annotation defaults.
The four original metadata classes and both mirror sources match the pinned
owner provenance. The two mirror imports retain their original trailing
whitespace with their exact source SHA-256. The 103 model ledger rows retain
platform-independent entry order.

The actual application issued its unchanged 46-line oracle with the JAR on
the ordinary classpath, the JAR registered, and the exact expanded image
registered. M190, M238.2 and M238.3 produced the same 46 lines using fresh
and archived launchers. The two older model profiles passed their typed
graph and nominal observers with fresh launchers. The current typed
observer passed through isolated JAR and directory loaders, including
snapshot recheck and foreign-object refusal. A substituted holder, stripped
ledger or definition, independently reindexed holder and a partly upgraded
old artifact were refused before application publication or execution.
Missing or altered raw mirror and metadata inputs were refused before
runtime publication.

The selected String artifact and report rebuild byte for byte and emit no
registration launcher for their consumer. All builds use staged local inputs
without the sibling checkout. The main evidence log is
`build/m238-4/repro.log`. Its continuation after correcting the isolated
output directory setup is `build/m238-4/repro-tail.log`.

The strict numeric replay built a fresh selected application and emitted all
nine scalar lines from the separate boxed owners. The existing complete Float
runtime replayed its 41 scalar and 377 combined lines. A fresh complete Float
JAR matches M237.4's local build byte for byte and replays the 377-line
combined application. See `python build/m238-4/numeric-replay.py` and its log.

## 2026-11-27 runtime growth review

| Measure | M238.4 | M237.4 | M238.3 | M229 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper, seconds | 589.231 | 582.435 | 582.635 | 569.192 |
| Combined registration, JUnit seconds | 43.546 | 41.691 | 42.170 | 33.093 |
| Selected linkage, JUnit seconds | 19.856 | 19.774 | 19.845 | 13.821 |

The wrapper rose 6.795 seconds (+1.17%) from M237.4. Registration rose
1.855 seconds (+4.45%) and selected linkage rose 0.082 seconds (+0.42%).
The latest JUnit suite was CLI in every comparison. No individual or
wrapper marginal comparison triggered the growth screen. The four
unchanged linkage peers moved between −0.054 and +0.380 seconds.
The unchanged CLI, JVM and checker median case deltas were +0.014,
+0.006 and +0.001 seconds. The largest unchanged CLI movement was
+1.349 seconds for the explicit JAR/directory Java input case.

The batch-start wrapper movement of +20.039 seconds (+3.52%) now crosses
the cumulative growth screen. The two established case flags remain at
+10.453 seconds (+31.59%) for registration and +6.035 seconds (+43.67%)
for selected linkage. Comparing actual CLI suite timestamps localized the
wrapper movement. The serial 74-case command-test class grew from 520.085
to 540.255 seconds. It started 0.412 seconds earlier in the wrapper, and
the later CLI classes and wrapper exit added about 0.281 seconds. The two
expanded cases account for 16.488 seconds of the class's 20.170-second
increase. Across its other 72 cases the total movement was +3.683
seconds. The largest remaining case moved +1.554 seconds and no other
case met its screen. JVM and checker checks both finished well before CLI.

The earlier investigation accounts for cumulative registration growth from
verified paths, independent graph construction and actual pinned nominal
model observers. The selected String profile already carried the accumulated
checked bodies, exact metadata, Java wrappers and native view witnesses. Its
JAR and report are unchanged from M237.4 and this milestone expands only
the descriptor build and registration case.
[Earlier registration analysis](milestone-238-3-registered-nominal-type-model.md#2026-11-27-runtime-growth-review)
[Earlier selected linkage analysis](milestone-237-4-native-ceylon-boxed-array-views.md#2026-11-27-runtime-growth-review)

Five alternating samples used the working descriptor archives and rebuilt
the M237.4 distribution from the exact earlier sources. Each sampled
builder produced byte-identical output and each launch replayed the
application oracle. A separate five-sample comparison ran both typed observers
using the same producer and consumer inputs. The measured refusal phases
cover the candidate's additional compiler and launcher holder checks.

| Phase median, seconds | M237.4 | M238.4 | Change |
| --- | ---: | ---: | ---: |
| Descriptor runtime builder | 5.305 | 5.587 | +0.283 |
| Strict registered JAR replay | 0.258 | 0.278 | +0.020 |
| Strict registered directory replay | 0.500 | 0.529 | +0.028 |
| Typed observer javac | 0.889 | 0.896 | +0.007 |
| Typed observer application packaging | 0.165 | 0.183 | +0.019 |
| Strict Java observer including directory mutation | 3.620 | 3.959 | +0.340 |
| Compiler rejection of substituted holder | | 0.441 | +0.441 |
| Launcher rejection of substituted holder | | 0.199 | +0.199 |

The sampled phases account for about 1.337 seconds of the 1.855-second
registration increase. The existing builder, archive verification and
observer run each absorb their new work. The two additional rejection
processes cover distinct publication and execution boundaries, and the
same typed observer handles binary reflection, the six raw reader failures
and retained snapshot identity without an extra success launch. No broad
test expansion or coverage change was needed to explain the threshold
crossing. Keep the existing packaging, isolation and failure checks.
Samples are recorded in `build/m238-4/phase-timing/comparisons.json` and
`build/m238-4/observer-timing/comparisons.json`.

## 2026-11-27 independent review handoff

The complete candidate is staged on `9678c7a846c320ff4625e9d7cb4b1b0129ab8d0a`.
Run `python build/m238-4/verify-staged.py` to confirm the 1,051 tracked and
new frozen inputs agree byte for byte with the staged blobs. Review the
exact descriptor artifact and the alternate profile paths from
`build/m238-4/repro/`. The raw mirror whitespace is the only exception to
`git -c core.whitespace=cr-at-eol diff --cached --check`. Implementation
and validation are ready for independent review.

## 2026-11-27 independent review round 1

**APPROVED.** The independent review verified the 1,051 frozen inputs
and the 694 passing cases in 589.230667 seconds. Both builds matched
all 231 indexed payloads, including 200 classfiles, the seven descriptor
holders and the portable 103-row runtime model class ledger. Strict
replays passed for the current JAR and directory registrations, the
plain application, prior descriptor profiles with fresh and archived
launchers, and typed registration and Float consumers. The review
accepted the cumulative growth analysis locating the wrapper increase
in the serial CLI command class and the matched measurements of the
added registration work.

## 2026-11-27 closure

The working tree and staged index match the 1,051 approved inputs on
`9678c7a846c320ff4625e9d7cb4b1b0129ab8d0a` at SHA-256
`345bdaaa76e5c582ea1925ab62008f4030bc6a8b5fba5739893bbbf1f18c3bc9`.
M238.4 closes the binary module and package descriptor reader and
loader-local holder lookup. M236.4 is next and M237.5 is pending.
The M236–M238 capability envelopes and the complete integration and
replay obligations remain open.
