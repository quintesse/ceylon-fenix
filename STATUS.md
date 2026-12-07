# Status

Updated: 2026-12-07 · Branch: `main`

## Current goal

Task 18: runtime module registration, per [agent-tasks.md](docs/design/agent-tasks.md).
Task 17 is complete: declared modules carry Maven metadata and JPMS descriptors;
stock javac compiles named modules in dependency order. Runtime and selected SDK
JARs, a Java/Ceylon sample and metamodel probes run on both paths. Task 15's two
approved follow-ups and Task 16 review feedback are complete.

## Numbers

| Suite | Task 17 | Shared model |
| --- | --- | --- |
| `test` | 859, 0 failures/skips | **859**, 0 failures/skips; **7m28.438s** |
| Full corpus | 1,852/2,050; 1,852 locked | **1,852/2,050**, all **1,852 locked**; **14m35.788s** wall |
| CLI programs | 125/125 | **125/125**; **6m12.074s** wall |
| Language assertions | 4,588/0 | **4,588/0**; **1m34.781s** wall |
| Language Java suite | 19/19; javaa/serialization passed | **19/19**; javaa/serialization passed |
| SDK modules | 7/7 | **7/7**, forced rebuild; **1m14.094s** wall |

- All **181 frontend / 536 JVM / 142 CLI** tests passed. Initial failures were
  fixture assumptions exposed by sharing metadata/common (unqualified `Class`
  and compiler JAR count); corrected and the full suite rerun.
- Corpus: **1,833 compiled / 236 ran**, **198 remaining failures**, **0 new passes /
  0 regressions** against Task 17. Runner **13m33.228s**; wall includes the SDK
  rebuild prerequisite. The full corpus still exceeds ten minutes.
- Language: all eight groups attempted; default **4,323**, annotations **250**,
  resmod **15**, all zero failures; javaa/serialization and **19 Java tests** pass.
  Metamodel still fails bug711's incompatible InterfaceA ancestry; JVM still
  fails bug200's reified ArrayList assertion. No regression; neither counts as
  a pass. No fresh pinned suite rerun.
- Model comparison against a fresh build of the pre-consolidation revision:
  **0 differences**, **5,900 declarations / 61,276 properties**, 81 existing
  unknowns each. Pinned 1.3.4 comparison has **24 pre-existing** differences:
  JPMS descriptor (8 properties) and Task 15's runtime-loader override (16).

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

Validation and timings: `build/consolidation`. Compiler/runtime model JARs have
**352 byte-identical classfiles**; source inventory has no duplicated classes.
Current goal remains Task 18.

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

None raised by Task 17. Future plugin/publishing decisions remain in
[dependencies.md](docs/design/dependencies.md).

## Known limitations

- Full metamodel suite remains compilation-blocked on bug711 generic projection.
  JVM group fails the original bug200 reified ArrayList assertion. These are not
  claimed upstream bugs and contribute no passed assertion counts.
- Automatic runtime registration is Task 18. Task 17 reflection probes and the
  language-suite adapter register explicitly; ordinary registration-dependent
  programs and SDK tests remain follow-up work.
- SDK scope remains collection, buffer, file, io, math, numeric, interop.java;
  the SDK's own tests, remaining modules and old unavailable prerequisites are
  outside these seven builds. Generic type-constructor extension stays deferred.

## Reports and next checks

All final checks ran sequentially, with `--offline`: `test`, `:jvm:corpus`,
`:cli:cliPrograms`, `:jvm:languageSuite`, `:jvm:sdkModules --rerun`.
Consolidation logs, timings, fresh prior-revision model comparison and corpus snapshot:
`build/consolidation`; Task 17 descriptor inventories: `build/task17`;
reports: `jvm/build/{corpus,language-suite,sdk}` and `cli/build/cli-programs`.
Module/coordinate mappings: [dependencies.md](docs/design/dependencies.md).
Usage: [jvm-execution.md](docs/usage/jvm-execution.md).
Consumers use `jvm/build/runtime/lib`; default builds read neither pinned binaries
nor sibling checkouts. Task 17 adds no launcher or automatic discovery.

## Recent

- 2026-12-07: Consolidated model/common sources for shared compiler/runtime classes; deliberate reconciliation of all 11 differing files recorded above.

- 2026-12-07: Task 17 complete: pom/JPMS output, named runtime modules, split-package removal, Java-helper publication and case-preserving module batches; all five checks green; corpus +2 with zero regressions; current goal Task 18.
- 2026-12-07: Completed approved import-carrier and Float.min follow-ups in separate commits; accepted Task 16 auto-export deviation and locked its 13 existing unlocked passes.
- 2026-12-06: Task 16 complete: artifact aliases and direct-import/re-export visibility; Task 15 defaults switched to source-built language/common/model.
