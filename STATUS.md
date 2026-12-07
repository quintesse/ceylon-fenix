# Status

Updated: 2026-12-07 · Branch: `main`

## Current goal

Task 19 implemented: tool framework, compile/run/describe commands, embedding API,
zip/tar distribution and four unchanged legacy sample source trees. Focused
framework/API/distribution tests pass; sequential acceptance validation follows.
Runtime reduction is approved, with no second review round; model reuse remains
the next option if corpus exceeds ~12 minutes again.

## Numbers

| Check | Task 18 reference | Runtime reduction |
| --- | --- | --- |
| `test` | 864; 9m20.488s | **864**, zero failures/errors/skips; **8m33.681s** |
| Full corpus | 1,865/2,050; 15m36.298s | **1,865/2,050**, all **1,865 locked**; **8m26.089s** |
| CLI programs | 125/125; 6m12.633s | **125/125**; **5m01.640s** |
| Language assertions | 4,593/0; 2m10.285s | **4,593/0**; **1m16.035s** |
| Language Java suite | 19/19 | **19/19**, javaa/serialization passed |
| SDK modules | 7/7; forced rebuild 1m15.015s | **7/7**; forced rebuild **1m02.051s** |
| SDK collection tests | 364/364 each path; 27.919s | **364/364 each path**; **21.786s** |

- Wall times include prerequisites; the reference is the preceding Task 18 run.
  Only full-corpus worker settings changed. Other-suite time differences are not
  attributed to these optimizations. All six tasks ran sequentially, offline.
- Tests: **181 frontend / 541 JVM / 142 CLI**, zero failures/errors/skips. After
  extending source capture, `test` passed again in **7m55.471s**, rerunning all
  541 JVM tests and reusing green frontend/CLI results.
- Corpus: **1,835 compiled / 236 ran / 185 remaining failures**, **0 changed
  outcomes**. Final shuffled runner **8m25.048s**, seed **20261207**. Each of the
  two optimizations and the shuffle has a full equality proof: **2,050 outcomes /
  first causes and 7,706 Java files (6,470 owners + 1,236 JPMS descriptors)**,
  **zero differences**. Failed javac stages retain their descriptors too.
- Profile: complete stock baseline runner **10m28.358s**; language checking
  **53.2%**, preparation **8.3%**, javac **6.4%**, classfile postprocessing **0.06%**
  of summed case work. Earlier ~74% language share was not reproduced. Samples:
  **37 / 240 cases**. Same-profile full runners: **10m28.358s → 9m11.539s →
  7m50.159s** (JVM parallelism, then 64→512 worker lifetime; **25.18%** total).
  Fresh language checking remains largest (**54.8%** after tuning). ASTs, checked
  graphs, javac tasks and file managers remain fresh. No model reuse was adopted.
- All eight language groups pass: default **4,323**, annotations **250**, resmod
  **15**, JVM **4** assertions; metamodel **118/118** tests and its aggregate
  assertion. No fresh pinned suite rerun.

Detail, methodology and reproduction:
[transformer-backend.md](docs/design/transformer-backend.md#corpus-runtime-profiling-2026-12-07).
Reports: `build/corpus-runtime`, especially `proof-{jvm,warm}-isolation.txt`,
`proof-shuffle-isolation.txt`, `complete-proof-timings.tsv` and `final-timings.tsv`.

## Model source consolidation

One `main` model compilation feeds compiler and runtime JARs; common helpers
live only in `src/common`. Removed 116 duplicate model files (11 differed)
and eight duplicate common files. Common's full `ModuleUtil` retains the shared
import-carrier encoding and coordinate rule; the other seven were identical.
Reconciliations (paths relative to `org/eclipse/ceylon/model`):

| File | Difference and retained behavior |
| --- | --- |
| `loader/AbstractModelLoader.java` | Runtime standard-module/local artifact setup restored beside compiler checked-language identity, ABI flag visibility, bootstrap package completion and source-unit fallback fixes. Repository/alternate-JDK setup stays absent. |
| `loader/JdkProvider.java` | Legacy/alternate JDK inventory replaced by shared provider: javac target facts for compilation, running JVM descriptors for runtime; runtime does not initialize javac. |
| `loader/JvmBackendUtil.java` | Restore runtime local package enumeration, artifact adapters and static metamodel helpers; compiler annotation-name literals equal the retained constants. No repository implementation or lookup. |
| `loader/LanguageAnnotation.java` | Keep compiler qualified annotation strings; they equal the runtime constants and decode identically. |
| `loader/model/AnnotationProxyMethod.java` | Keep compiler delegation to `AnnotationTargets`; behavior matches runtime enum helpers. |
| `loader/model/AnnotationTarget.java` | Keep compiler enum/helper separation with all target computation in `AnnotationTargets`. |
| `loader/model/LazyClass.java` | Keep compiler qualified Ceylon/ValueType names; same annotation identities as runtime constants. |
| `loader/model/LazyInterface.java` | Keep compiler qualified Ceylon name; same identity as runtime constant. |
| `loader/model/LazyModule.java` | Restore runtime local-artifact package enumeration beside compiler explicit package paths. |
| `typechecker/model/ModelUtil.java` | Keep compiler name-first member filtering, avoiding completion of unrelated lazy declarations; matching semantics unchanged. |
| `typechecker/util/ModuleManager.java` | Keep compiler explicit artifact alias map and normalized identity lookup; runtime uses it too. Repository overrides remain removed. |

Validation and timings: `build/consolidation`. The separate consolidation commit
is `e28ec379`; its compiler/runtime model JARs had 352 byte-identical classfiles.
After Task 18 both contain the same **360 byte-identical classfiles**. No duplicate
model/common source classes remain.

## Task 18: runtime discovery and embedding

The first metamodel model query lazily discovers local inputs, under the model
loader lock. On the module path, resolved boot-layer descriptors provide paths
and classloaders; Ceylon metadata provides module identities/imports. On the
classpath, `module_` annotations in JARs/directories provide the Ceylon graph;
Java descriptor/Maven facts use the compiler's shared local artifact reader.
Local manifest paths and URL-classloader inputs are supported without fetching.
Unclaimed Ceylon classes form the historical default module; language runtime
helpers retain their language-module ownership.

Discovery calls the embedding API: `RuntimeModuleGraph.read(paths, loader)` builds
an explicit graph; `Metamodel.registerModuleGraph(graph)` installs identities,
aliases, inventories and loaders before language-first metadata completion.
Hosts may construct registration records themselves. Explicit setup suppresses
automatic discovery; `loadModule` and deliberate `resetModuleManager` remain.
One version per module, boot layer only. JDK dependency build versions link to
the existing running-JDK feature-version models.

Plain `java -cp` and `java -p -m` tests contain no registration calls or launch
properties, and cover Ceylon and Java dependencies, services, metadata-only
classpath directories and default-module JAR/directory output. Embedding tests
cover reset, idempotent explicit graphs and avoiding unrelated classpath scans.
Services publish legacy resources and JPMS uses/provides; local nominal ancestry
now participates in the existing javac generic projection, unblocking bug711.
Correct module inventories unblock JVM bug200. The post-javac step stays optional.

New corpus passes (all now locked; IDs below are under the indicated suite):

| Suite prefix | Cases and result |
| --- | --- |
| `issues/IssuesTests_1500_1999/` | `testBug1509`, `testBug1638`, `testBug1723`, `testBug1955`: compile/run pass |
| `issues/IssuesTests_2000_2499/` | `testBug2388`: compile/run pass |
| `issues/IssuesTests_6000_6499/` | `testBug6207`: compile/run pass |
| `issues/IssuesTests_6500_6999/` | `testBug6769`: compile/run pass |
| `metamodel/MetamodelTests/` | `testBug6255`, `testBug6871`, `testBugCL629`: compile/run pass |
| `metamodelDefaultModule/MetamodelDefaultModuleTests/` | `testBugCL257`: compile/run pass |
| `issues/IssuesTests_1000_1499/` | `testBug1152`: compile pass (keyword local function fix) |
| `quoting/QuotingTests/` | `testKeywordInCallable`: compile pass (same keyword fix) |

The 11 runtime cases previously executed and failed; they now pass. No new
execution expectations were substituted for the original corpus manifest.

## Stretch goal

Source-built **ceylon.test** and ran collection's **18 unchanged original test
files**: **364 success / 0 failure / 0 error / 0 skipped / 0 aborted**, independently
on classpath and module path. Of 55 copied ceylon.test files, only module.ceylon
and Runner.ceylon adapt obsolete JBoss/runtime loading to the registered graph;
the other 53 are unchanged. Provenance is in `IMPORTS.md`. Supporting compiler
fixes generalize erased-result binding casts and existing Java keyword escaping.
Run `:jvm:sdkCollectionSuite --offline`; logs: `jvm/build/sdk-collection-suite`.

## Decisions

- Intentional deviation from the historical runtime (approved): `Float.min` uses
  `Math.min` in its general-Iterable path, correcting upstream `Math.max`. Mixed
  zeros select `-0.0` in either order; Array/List/Iterable regressions pass.
- Approved import annotation carriers use canonical import identities and a shared
  Java-legal encoding (`$fenix$import$` plus fixed-width UTF-16 hex when needed).
  Literal dollars/prefix-shaped identities are escaped; lookup prefers the new
  spelling and falls back to historical fields. The metamodel checks pass.
- `testBug6846` is an accepted deviation: **expects removed legacy option
  (auto-export)**. The agreed design omits `--auto-export-maven-dependencies`;
  its original expectation is unchanged.
- Maven group-only declarations retain the legacy **full module name** artifactId
  (e.g. `org.ceylon-lang:ceylon.collection`), preserving published coordinates.
  With no declared group, use the last-segment default; an explicit artifact wins.
  Pom paths, properties and dependency coordinates use the same rule.
- Approved metadata-first erasure remains in force; never synthesize a payload
  from UnknownType. First-class generic function/type-constructor extension in
  the three original checkNotJvm tests remains deferred.

## Open decisions

None. Future plugin/publishing decisions remain in
[dependencies.md](docs/design/dependencies.md).

## Known limitations

- **185** corpus cases remain failing/unsupported; the report retains their
  original diagnostic/runtime outcomes. First-class generic function/type-
  constructor extension in the three original checkNotJvm tests remains deferred.
- SDK build scope is collection, buffer, file, io, math, numeric, interop.java,
  plus ceylon.test for the separate collection test acceptance task. Other SDK
  modules/suites and obsolete unavailable prerequisites remain outside this scope.
- Runtime discovery supports the boot layer and one version per module; additional
  module layers and multi-version isolation remain deferred.

## Reports and next checks

The sequential acceptance block passed `test`, `:jvm:corpus`, `:cli:cliPrograms`,
`:jvm:languageSuite`, forced `:jvm:sdkModules`, then `:jvm:sdkCollectionSuite`, all
with `--offline`. Descriptor-aware equality repeats then passed for stock,
JVM-tuned and longer-lived workers; affected tests and the shuffled corpus passed
again. Comparison includes every emitted owner and JPMS source, even on failure.

Current evidence: `build/corpus-runtime`; suite reports:
`jvm/build/{corpus,language-suite,sdk,sdk-collection-suite}` and
`cli/build/cli-programs`. Earlier approved consolidation/Task 18 evidence remains
in `build/{consolidation,task18}`. Consumers use `jvm/build/runtime/lib`; default
builds read neither pinned binaries nor sibling checkouts. Usage/API:
[jvm-execution.md](docs/usage/jvm-execution.md).

## Recent

- 2026-12-07: Task 19 implementation committed in coherent steps; focused framework/API/distribution tests and all four original samples green; full sequential acceptance checks pending.

- 2026-12-07: Corpus reduced to 8m26s; bounded GC/JIT pools and longer worker lifetime, complete/shuffled 7,706-source equality, all acceptance checks green; Task 19 deferred.
- 2026-12-07: Task 18 complete: lazy local discovery and explicit graph embedding; metamodel/JVM language groups green, corpus +13/zero regressions, collection 364/364 on both paths; Task 19 subsequently deferred for runtime reduction.
- 2026-12-07: Consolidated model/common sources in a separate commit; all 11 reconciliations recorded above, model comparison unchanged, all five checks green.
- 2026-12-07: Task 17 self-describing modular output approved; Task 15/16 follow-ups complete.
