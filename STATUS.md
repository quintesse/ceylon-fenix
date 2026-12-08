# Status

Updated: 2026-12-08 · Branch: `main`

## Current goal

Task 22 complete: tar distribution verified on Linux; all seven final sequential
checks green. Part 1 and Task 21 review approved. Runtime reduction remains
approved; investigate model reuse if corpus runs exceed roughly 12 minutes.

## Numbers

| Check | Task 22 final result | Command wall |
| --- | --- | --- |
| `:cli:posixDistributionTests` | **47 commands**, Linux ext4 | **0m54.989s** |
| `test --rerun` | **916**, zero failures/errors/skips | **8m13.149s** |
| `:jvm:corpus` | **1,868/2,050**, all **1,868 locked** | **7m47.220s** |
| `:cli:cliPrograms` | **125/125** | **5m12.889s** |
| `:cli:distributionTests --rerun` | **22/22** | **2m11.220s** |
| `:jvm:languageSuite` | **4,593 assertions / 0 failures**, eight groups; **19/19 Java tests** | **1m16.091s** |
| `:jvm:sdkModules --rerun` | **7/7**, forced rebuild | **0m57.373s** |
| `:jvm:sdkCollectionSuite` | **364/364 independently on each JVM path** | **0m21.139s** |

- After POSIX verification, all seven commands ran sequentially, offline, on
  Windows/Temurin **25.0.4.1**. Total **25m59.081s** (above ten minutes);
  no individual command exceeded ten minutes.
  Regular tests: **181 frontend / 552 JVM / 183 CLI**. The full distribution
  matrix is separate; `test` retains one installed hello compile/run smoke.
- Part 1: fresh `test --rerun` **11m46.271s → 8m22.344s** (**905 tests**),
  slightly above the ~8-minute target. The Task 21 run adds eleven API tests.
  A four-fork experiment was stopped because it queued the CLI worker; the
  original worker settings remain.
- Corpus: **1,838 compiled / 236 ran / 182 remaining failures**, unchanged since
  Task 21, zero must-pass regressions. The full corpus stayed below ten minutes.
  No pinned-language comparison or model reuse was introduced.

Approved profiling/equality evidence remains in
[transformer-backend.md](docs/design/transformer-backend.md#corpus-runtime-profiling-2026-12-07).

## Task 22: POSIX distribution verification

- Environment: WSL 2, Ubuntu **26.04.1 LTS**, x86_64, kernel
  **6.18.58.1-microsoft-standard-WSL2**, OpenJDK/javac **25.0.5.1**
  (`25.0.5.1+2-1-26.04.1-Ubuntu`). Installed `openjdk-25-jdk-headless`;
  stale apt URLs returned 404 until `apt-get update` refreshed the index.
- Copied the tar and source-built collection/interop.java JARs to **ext4** under
  `/home/tako/build/ceylon-fenix-posix`, then unpacked there. **47 commands pass**:
  help, four samples compile/run/describe (both JVM paths), four templates,
  doc/source pages, fat JAR plus plain `java -jar`/metamodel, version/import edits
  preserving CRLF, Bash adapter, symlink launch, spaces and empty/Unicode arguments.
  No distribution script/path/line-ending/permission defects found; no unpacked
  scripts or permissions were modified. Harness setup errors (directory used as
  a classpath JAR input; omitted doc dependency path) were corrected in the test.
- Repeat with `:cli:posixDistributionTests --offline`; select WSL with
  `'-Pposix.distro=Ubuntu-26.04'`. Linux runs directly; unavailable prerequisites
  skip with a reason (missing-distribution skip checked). The task installs
  nothing. Usage: [ceylon-command.md](docs/usage/ceylon-command.md#posix-distribution-verification).
  Latest run: **49.407s** harness / **54.989s** Gradle command. Per-command output
  and timings: `cli/build/distribution-posix-tests/results.json`.

## Task 21: mixed Ceylon/Java source projects (approved)

- Public javac `Elements`/`Types` source mirrors feed the legacy model loader,
  including generics, overloads, nested types, annotations and functional interfaces.
  Signatures naming Ceylon sources resolve to the checked source declarations;
  the model session emits no classes and performs no annotation processing.
- Generated and handwritten Java go through one producing javac invocation per
  module, in dependency order. Java-only packages, default batches, encoding,
  original Java error locations and Java debug tables are preserved. Mixed
  named/default batches publish independent JARs; unnamed inputs stay off a named
  launch's module path. No new runtime/metadata namespace or correctness-dependent
  ClassFile step was added.
- Eleven API behavior tests cover both directions, body/typed mutual cycles,
  generic/overloaded/nested/varargs APIs, lambdas, default-package/class-directory
  output, named/default module batches and Java diagnostics. The installed mixed-
  project test covers a typed cycle, Java-only subpackage, UTF-16 and both JVM paths.
- Original same-stage mixed corpus batches use this path; separate legacy stages
  remain separate. Recovered cases, all now locked:

| Recovered interop case | Result |
| --- | --- |
| `testIopInterdep` | compile pass |
| `testMixedCompilationInterdependent` | compile pass |
| `testMixedCompilationJavaNeedsCeylon` | compile pass |

## Task 20: more tools (approved)

`doc`, `fat-jar`, `new`, `bash-completion` and `version` are shipped and tested
through the distribution. Language API docs: **202 pages**; eight SDK modules:
**256 pages**; **41,683 local references / zero missing file targets**. All four
scaffolded projects compile/run. Runnable fat JARs retain module/metamodel and
Java identities, service providers and arguments. Provenance and usage are kept
with the implementation. Detailed Task 20 evidence remains in `build/task20`.

## Task 19: command, embedding and distribution (approved)

Ported 73/86 legacy CLI Java files, parser/binder/help tests, compile/run/describe
and public compiler/descriptor APIs. Local inputs only; no CMR/JBoss/.car lookup.
The zip/tar/install distribution supplies the runtime automatically. All four
original sample projects compile/run; all 12 sample sources are byte-identical.
Repository/plugin/publishing tools remain outside this scope. Usage and API:
[ceylon-command.md](docs/usage/ceylon-command.md).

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

No open decision arose in Task 22. The binary namespace decision remains pending
under [Later phases](docs/design/agent-tasks.md#later-phases); Task 22 adds no new
binary-visible runtime/metadata names. Future plugin/publishing decisions remain
in [dependencies.md](docs/design/dependencies.md).

## Known limitations

- **182** corpus cases remain failing/unsupported; their original diagnostic/
  runtime expectations remain in the manifest. First-class generic function/type-
  constructor extension in the three original checkNotJvm tests remains deferred.
- SDK build scope is collection, buffer, file, io, math, numeric, interop.java,
  plus ceylon.test for the separate collection test acceptance task. Other SDK
  modules/suites and obsolete unavailable prerequisites remain outside this scope.
- Runtime discovery supports the boot layer and one version per module; additional
  module layers and multi-version isolation remain deferred.
- Avoid installation directory components ending in `!` (JDK JAR URLs).

## Reports and next checks

Final sequential logs/timings: `build/task22/final-timings.jsonl` and the seven
`final-*.log` files. POSIX logs: `build/task22/posix-final.log`, `posix-skip.log`;
per-command results: `cli/build/distribution-posix-tests/results.json`.
Earlier harness setup failures remain in `build/task22/posix-{first,second}.log`.
Full reports remain under `jvm/build/{corpus,language-suite,sdk,sdk-collection-suite}` and
`cli/build/{cli-programs,test-results/distributionTests}`. Builds read neither
pinned binaries nor siblings. Task 22 is complete; no later task was started.

## Recent

- 2026-12-08: Task 22 complete: WSL 2/Ubuntu 26.04/OpenJDK 25 tar verification on ext4, 47 commands green; repeatable Linux/WSL task and usage added; no distribution defects; all seven final sequential checks green, unchanged corpus.
- 2026-12-08: Task 21 complete (review approved): public javac source models and joint Java/Ceylon compilation; eleven API tests plus installed UTF-16 typed-cycle coverage; corpus +3/all locked/zero regressions; seven final sequential checks green.
- 2026-12-08: Split the full installed distribution/tool matrix into `:cli:distributionTests`; `test` retains one installed hello smoke. Fresh `test --rerun`: 905 tests green, 8m22s versus Task 20's 11m46s (near the ~8-minute target). Required pre-merge commands updated; full distribution rerun completed with Task 21.
- 2026-12-08: Task 20 complete: five tools committed separately, docs/default/file links and Java fat-JAR metamodel/SPI follow-ups fixed; all six final sequential checks green; language + eight SDK API docs generated with zero missing local file targets.
- 2026-12-07: Runtime reduction approved, no second round; retain model reuse as next option if corpus exceeds roughly 12 minutes. Task 19 corpus took 10m50.740s with unchanged outcomes/settings.
- 2026-12-07: Task 18 complete: local runtime discovery/embedding, metamodel/JVM language groups, corpus +13/zero regressions, collection 364/364 on both paths.
