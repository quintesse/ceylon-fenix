# Status

Updated: 2026-12-07 · Branch: `main`

## Current goal

Task 18: runtime module registration, per [agent-tasks.md](docs/design/agent-tasks.md).
Task 17 is complete: declared modules carry Maven metadata and JPMS descriptors;
stock javac compiles named modules in dependency order. Runtime and selected SDK
JARs, a Java/Ceylon sample and metamodel probes run on both paths. Task 15's two
approved follow-ups and Task 16 review feedback are complete.

## Numbers

| Suite | Task 16 | Task 17 final |
| --- | --- | --- |
| `test` | 851, 0 failures/skips | **859**, 0 failures/skips; **8m47.409s** |
| Full corpus | 1,850/2,050; 1,837 locked | **1,852/2,050**, all **1,852 locked**; **12m59.745s** wall |
| CLI programs | 125/125 | **125/125**; **5m22.425s** wall |
| Language assertions | 4,588/0 | **4,588/0**; **1m23.179s** wall |
| Language Java suite | 19/19; javaa/serialization passed | **19/19**; javaa/serialization passed |
| SDK modules | 7/7 | **7/7**, forced rebuild; **1m08.893s** wall |

- Final `test` reran **536 JVM / 142 CLI** tests; **181 frontend** were up-to-date
  after their earlier passing full run. Added carrier collision coverage, three
  Float.min storage-path checks and four modular-output/metamodel/batch checks.
- Corpus: **1,833 compiled / 236 ran**, **198 remaining failures**, **2 new passes /
  0 regressions** against Task 16. The 13 formerly unlocked passes and both new
  passes are locked. New: `input/issues/bug65xx/bug6592/bug6592.ceylon` and
  `reporting/ReportingTests/testOptionSuppressionUnusedImport`. Expectations stayed
  unchanged. Runner **12m58.564s**; the full corpus still exceeds ten minutes.
- Language: all eight groups attempted; default **4,323**, annotations **250**,
  resmod **15**, all zero failures; worker total **80.293s**. Metamodel still fails
  on bug711's incompatible InterfaceA ancestry; JVM still fails bug200's reified
  ArrayList assertion. Neither group is counted as a pass. No fresh pinned rerun.
- All seven SDK acceptance programs passed class-directory, executable-JAR and
  module-path launches. A separately compiled Java/Ceylon sample and explicit
  metamodel probes passed on classpath and module path, including a non-shared
  value and annotated Ceylon-coordinate, Java-alias and JDK-alias imports.
- Retained Task 14 Ceylon-model baseline (not rerun): **0 differences**,
  **5,898 declarations / 61,252 properties**, 81 existing unknowns each.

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
Logs, timings, descriptor/package inventories and corpus comparison: `build/task17`;
reports: `jvm/build/{corpus,language-suite,sdk}` and `cli/build/cli-programs`.
Module/coordinate mappings: [dependencies.md](docs/design/dependencies.md).
Usage: [jvm-execution.md](docs/usage/jvm-execution.md).
Consumers use `jvm/build/runtime/lib`; default builds read neither pinned binaries
nor sibling checkouts. Task 17 adds no launcher or automatic discovery.

## Recent

- 2026-12-07: Task 17 complete: pom/JPMS output, named runtime modules, split-package removal, Java-helper publication and case-preserving module batches; all five checks green; corpus +2 with zero regressions; current goal Task 18.
- 2026-12-07: Completed approved import-carrier and Float.min follow-ups in separate commits; accepted Task 16 auto-export deviation and locked its 13 existing unlocked passes.
- 2026-12-06: Task 16 complete: artifact aliases and direct-import/re-export visibility; Task 15 defaults switched to source-built language/common/model.
