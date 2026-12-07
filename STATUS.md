# Status

Updated: 2026-12-07 · Branch: `main`

## Current goal

Task 20 tools are implemented and individually tested/committed. Repeat the final
sequential validation after the fat-JAR Java metamodel fix; record the final
installed-command examples/results. Task 19 review approved. Runtime reduction is
approved with no second review round; model reuse remains the next option if
full corpus runs exceed roughly 12 minutes again.

## Numbers

| Check | Task 19 result | Command wall |
| --- | --- | --- |
| `test` | **913**, zero failures/errors/skips | **6m46.440s** |
| `:jvm:corpus` | **1,865/2,050**, all **1,865 locked** | **10m50.740s** |
| `:cli:cliPrograms` | **125/125** | **5m39.621s** |
| `:jvm:languageSuite` | **4,593 assertions / 0 failures**, all eight groups; **19/19 Java tests** | **1m32.485s** |
| `:jvm:sdkModules --rerun` | **7/7**, forced rebuild | **1m10.226s** |
| `:jvm:sdkCollectionSuite` | **364/364 independently on each JVM path** | **26.123s** |

- All six commands ran sequentially, offline. `test` executed **191 CLI tests**
  and reused green **181 frontend / 541 JVM** results. The 49 additions are
  **36 historical framework / 4 embedding API / 9 distribution** tests.
- Corpus: **1,835 compiled / 236 ran / 185 remaining failures**, unchanged.
  This command exceeded ten minutes (previous reduction acceptance: 8m26.089s),
  but stayed below the roughly 12-minute model-reuse trigger. No model reuse
  or JVM/corpus setting change was made for Task 19.
- Initial full `test` failed on 20 stale six-JAR setup assertions; removed those
  inventory assertions and reran all affected behavior checks, then full `test`
  green. A final packaging fix excludes ignored IDE output from `bin`; all nine
  unpacked-distribution tests passed again with the cleaned archives (**59s**
  Gradle command including zip/tar/install tasks).
- No fresh pinned language run. Metamodel and JVM groups pass; the existing
  118-test metamodel group and all other language groups remain unchanged.

Approved profiling/equality evidence remains in
[transformer-backend.md](docs/design/transformer-backend.md#corpus-runtime-profiling-2026-12-07):
2,050 identical outcome/first-cause vectors and 7,706 Java sources, including
JPMS descriptors and a shuffled run. Task 19 changes no backend/runtime code.

## Task 19: command, embedding and distribution

- Ported **73 of 86** legacy CLI Java files: annotation models, parsers,
  binding/subtools, service loading, help visitors and usage diagnostics.
  Omitted repository resolvers/wrappers, CMR/JBoss loading, `.plugin`/implicit
  PATH discovery and unrequested config/tool-doc commands; removed repository
  flags and distribution downloading. Original packages/headers and provenance
  are retained. Historical parser/binding/subtool tests run with JUnit Vintage.
- `ceylon compile` uses the public tool-provider API, with source roots,
  encoding, explicit classpath/module-path inputs and flat module JAR output.
  `run` starts a stock JVM on the module path by default, with classpath mode,
  entry selection, ordinary arguments/streams/exit codes and automatic runtime.
  `describe` parses descriptors without typechecking/resolution, as text/JSON.
- Public `CeylonToolProvider`, `Compiler`, `CompilerOptions` and
  `CompilationListener` retain their historical package; repository options and
  runners are omitted. `ModuleDescriptors.read/scan` exposes immutable descriptor
  data for build tools. All inputs are local and invocation-owned.
- `:cli:distribution` produces zip/tar; `:cli:installDist` stages `bin/`, eight
  JARs in `lib/`, samples, documentation and licenses. Final archives have equal
  file hashes, the current compiler/runtime bytes and a 0755 POSIX launcher.
  The installed compiler is used by ordinary CLI acceptance compilations;
  specialized Java library clients and pinned-comparison paths retain their
  lower-level harnesses and output oracles.
- All **12 source files** in the four original samples are byte-identical:
  helloworld, interop-java, with-module (explicit source-built collection JAR)
  and no-module. All compile/run through the unpacked distribution. The plugin
  sample and obsolete Ant builds are omitted. Sources include no generated files.

Usage, examples, layout and API:
[ceylon-command.md](docs/usage/ceylon-command.md). README quick start uses `ceylon`;
source-launch scripts remain developer tools.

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
- Installed command execution is verified on Windows/JDK 25; POSIX execution is
  unverified (tar executable permissions checked); Task 22 tracks verification.
- Mixed Java/Ceylon projects compile
  Java sources first: Java cannot reference Ceylon source declarations in the
  same compilation; mutual references fail (legacy supported them). Task 21:
  expose Java source models through javac public `javax.lang.model` APIs, as for
  JDK classes, then compile handwritten/generated Java together, as bootstrap does.
- Avoid installation directory components ending in `!` (JDK JAR URLs).

## Reports and next checks

Final sequential logs/timings and full test counts: `build/task19`. Clean archive
proof and the final nine-test report are `distribution-proof.json` and
`distribution-tests.xml` there. Full suite reports remain under
`jvm/build/{corpus,language-suite,sdk,sdk-collection-suite}` and
`cli/build/cli-programs`. Earlier approved runtime/consolidation evidence remains
in `build/{corpus-runtime,consolidation,task18}`. Consumers use source-built
`jvm/build/runtime/lib`; normal builds read neither pinned binaries nor siblings.
Task 20 documentation: `build/task20/doc-language` and `build/task20/doc-sdk`
contain successful HTML API output for the original language sources and all
seven SDK modules. Native language models use explicit `--java-source`; SDK
Java helpers use the compiled module JARs on the explicit module path. Initial
language model setup failures were corrected; final generation had no failures.

## Recent

- 2026-12-07: Task 20 follow-up: default-module/constructor/file-URI docs tests green; Java fat-JAR probe exposed lost dependency identity, fixed with archive-local discovery graph and JPMS service merging; all three fat-JAR distribution tests green. Repeat full sequential validation.
- 2026-12-07: Task 20 `version` distribution tests pass (2 tests, 14s command): show/dependents, project imports by name/coordinates, formatting/UTF-16, malformed-descriptor preflight, and compile/run after updates; final sequential validation next.
- 2026-12-07: Task 20 bash-completion port and shipped Bash adapter; distribution suggestions test green (4s command), including nested paths/spaces, options, tool names and end-of-options handling; POSIX execution still unverified.
- 2026-12-07: Task 20 `new` ports all eight scaffolding classes and four legacy source templates; all four generated projects compile/run via distribution (25s check), preserve user edits on collisions, and cover escaped keyword/underscore module names.
- 2026-12-07: Task 20 `fat-jar` distribution tests pass (2 tests, 17s command): ordinary java -jar, two modules, function/type metamodel, arguments/alternate entry, default module and merged service providers; missing inputs/versions diagnosed.
- 2026-12-07: Task 19 approved; expanded mixed-source/POSIX limitations. Task 20 `doc` ports all legacy renderers/assets; distribution annotation/link/search/source test and language + seven SDK documentation acceptance pass.
- 2026-12-07: Task 19 complete in coherent commits: command framework, three subcommands, embedding API, distribution, four original samples; all six sequential checks green; final archive cleanup and distribution tests green. Next: Task 20.
- 2026-12-07: Runtime reduction approved, no second round; retain model reuse as next option if corpus exceeds roughly 12 minutes. Task 19 corpus took 10m50.740s with unchanged outcomes/settings.
- 2026-12-07: Task 18 complete: local runtime discovery/embedding, metamodel/JVM language groups, corpus +13/zero regressions, collection 364/364 on both paths.
- 2026-12-07: Consolidated model/common sources in a separate commit; all 11 reconciliations recorded above, model comparison unchanged, all five checks green.
- 2026-12-07: Task 17 self-describing modular output approved; Task 15/16 follow-ups complete.
