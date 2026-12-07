# Status

Updated: 2026-12-07 · Branch: `main`

## Current goal

Reduce corpus runtime below about ten minutes, with unchanged outcomes, first
causes and generated Java, including a shuffled full run. Profile before tuning;
retain fresh models unless reuse has an isolation proof. Consolidation and Task
18 are approved. Task 19 is deferred; no implementation is included.

## Numbers

Runtime reduction baseline: fresh profiled corpus **1,865/2,050**, unchanged;
runner **10m46.274s**, command **12m09s** including rebuild prerequisites. Language
checking **53.3%**, backend preparation **8.5%**, javac **6.5%**, postprocessing
**0.06%** of summed case work. Earlier ~74% language share was not reproduced.
37-case sample: **35.110s** runner. Detail and reproduction:
[transformer-backend.md](docs/design/transformer-backend.md#corpus-runtime-profiling-2026-12-07);
reports `build/corpus-runtime`. JVM thread/GC tuning: **9m14.972s** runner /
**9m49.545s** command, same counts and **zero differences** across all 2,050
outcomes/first causes and 6,470 generated Java files. Longer worker lifetime and
the final sequential suite checks are next.

| Check | Shared-model consolidation | Task 18 |
| --- | --- | --- |
| `test` | 859, 0 failures/skips; 7m28.438s | **864**, 0 failures/skips; **9m20.488s** |
| Full corpus | 1,852/2,050; 1,852 locked; 14m35.788s | **1,865/2,050**, all **1,865 locked**; **15m36.298s** |
| CLI programs | 125/125; 6m12.074s | **125/125**; **6m12.633s** |
| Language assertions | 4,588/0; 1m34.781s | **4,593/0**; **2m10.285s** |
| Language Java suite | 19/19; javaa/serialization passed | **19/19**; javaa/serialization passed |
| SDK modules | 7/7; forced rebuild 1m14.094s | **7/7**; forced rebuild **1m15.015s** |
| SDK collection tests | Not attempted | **364/364 on each path**; **27.919s** |

- Test totals: **181 frontend / 541 JVM / 142 CLI**, zero failures/errors/skips.
  The final test command reran JVM/CLI and reused the preceding green frontend
  results. An earlier full run took 10m7.898s; final timings above are wall times.
- Corpus: **1,835 compiled / 236 ran**, **185 remaining failures**, **13 new passes /
  0 regressions**. Runner **14m21.371s**; wall includes the SDK prerequisite.
  The full corpus exceeds ten minutes. Saved-result enforcement of all 1,865
  locks passed separately (**1.417s**), without rerunning cases.
- All eight language groups now pass. Default **4,323**, annotations **250**,
  resmod **15**, formerly blocked JVM **4** assertions; metamodel **118/118**
  tests and its aggregate assertion. All have zero failures. Serialization,
  Java interop and **19 Java tests** pass. No fresh pinned suite rerun.
- Consolidation comparison against a fresh pre-consolidation build: **0
  differences**, **5,900 declarations / 61,276 properties**, 81 existing unknowns
  each. Pinned 1.3.4 has **24 pre-existing** differences: JPMS descriptor (8
  properties), Task 15 runtime-loader override (16).
- Task 18 comparison: **5,900 → 5,905 declarations**, **61,276 → 61,302 properties**;
  all existing properties unchanged, 81 unknowns each. The raw comparison exits
  1 for **26 additive Java implementation properties** (the embedding method and
  private discovery state in `Metamodel`); an explicit compatibility check verified
  those are the only additions. No Ceylon language API change. Reports:
  `build/task18/model/{summary.txt,differences.tsv,compatibility.txt}` (**4.195s**).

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

None raised by consolidation or Task 18. Future plugin/publishing decisions
remain in [dependencies.md](docs/design/dependencies.md).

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

Final checks ran sequentially, with `--offline`: `test`, `:jvm:corpus`,
`:cli:cliPrograms`, `:jvm:languageSuite`, `:jvm:sdkModules --rerun`, then
`:jvm:sdkCollectionSuite`. All six passed. Corpus-lock validation and the model
comparison followed sequentially; its intentional additive result is explained above.
Logs/timings and corpus delta: `build/task18`; consolidation evidence and original
corpus snapshot: `build/consolidation`. Reports: `jvm/build/{corpus,language-suite,sdk,
sdk-collection-suite}` and `cli/build/cli-programs`. Dependencies/discovery design:
[dependencies.md](docs/design/dependencies.md); usage/API:
[jvm-execution.md](docs/usage/jvm-execution.md). Consumers use `jvm/build/runtime/lib`;
default builds read neither pinned binaries nor sibling checkouts.

## Recent

- 2026-12-07: Profiled corpus and bounded full-corpus worker JVM parallelism; 9m15s runner, 2,050 outcomes/causes and 6,470 Java files identical; longer-lifetime trial/final checks pending, Task 19 deferred.
- 2026-12-07: Task 18 complete: lazy local discovery and explicit graph embedding; metamodel/JVM language groups green, corpus +13/zero regressions, collection 364/364 on both paths; current goal Task 19.
- 2026-12-07: Consolidated model/common sources in a separate commit; all 11 reconciliations recorded above, model comparison unchanged, all five checks green.
- 2026-12-07: Task 17 self-describing modular output approved; Task 15/16 follow-ups complete.
