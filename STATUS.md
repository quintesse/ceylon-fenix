# Status

Updated: 2026-12-06 · Branch: `main`

## Current goal

Task 17: self-describing output, per [agent-tasks.md](docs/design/agent-tasks.md).
Task 16 is complete: imports match any available Ceylon, Maven/build-tool or
Java identity of an explicit artifact; aliases share one model, selected by
metadata. Legacy `maven:` is ignored. Visibility follows direct imports and
re-exports: pom edges are private; Java `requires transitive` is honored.

## Numbers

| Suite | Task 15 | Task 16 final |
| --- | --- | --- |
| `test` | 843, 0 failures/skips | **851**, 0 failures/skips; **8m21.535s** |
| Full corpus | 1,850/2,050 | **1,850/2,050**, all **1,837 locked**; **13m17.263s** wall |
| CLI programs | 125/125 | **125/125**; **5m48.971s** wall / **5m47.726s** runner |
| Language assertions | 4,588/0 | **4,588/0**; **1m29.727s** wall |
| Language Java suite | 19/19; javaa/serialization passed | **19/19**; javaa/serialization passed |
| SDK modules | 7/7 selected modules | **7/7**, forced rebuild; **1m08.326s** wall |

- Final `test` reran **528 JVM / 142 CLI** tests; **181 frontend** were up-to-date
  after passing in the initial full run (**9m48.204s**). Final focused dependency,
  binary-model and corpus-input checks also passed (**1m59s**, including rebuilds).
  Added six artifact/visibility tests and two metadata-input checks.
- Corpus: **1,831 compiled / 236 ran**, **200 remaining failures**, **0 new passes /
  0 regressions**. Expectations were not relaxed. Runner **12m08.657s**, exceeding
  ten minutes; wall time includes SDK prerequisites.
- Language: all eight groups attempted; default **4,323**, annotations **250**,
  resmod **15**, all zero failures; worker total **86.673s**. Metamodel still fails
  on bug711's incompatible InterfaceA ancestry; JVM still fails bug200's reified
  ArrayList assertion. Neither group is counted as a pass. No fresh pinned rerun.
- Retained Task 14 Ceylon-model baseline (not rerun here): **0 differences**,
  **5,898 declarations / 61,252 properties**, 81 existing unknowns each.

## Open decisions

**Legacy auto-export corpus context.** The manifest's sole explicit use of
`--auto-export-maven-dependencies` is
`issues/IssuesTests_6500_6999/testBug6846` (Spring, JBoss Modules harness).
It was already failing and still fails with the same typechecker NPE; its Spring
artifacts are not provisioned. No previously passing corpus case regressed.
This legacy harness context remains follow-up work; the direct-import/re-export
default is retained.

Runtime metamodel registration is follow-up work; see
[dependencies.md](docs/design/dependencies.md) for self-describing modules,
registration of modules present on the module path/classpath and the embedding API.
Tests needing registration remain blocked. No registration implementation in Task 15.

**Proposed module-import annotation carriers (approval required).**
`CeylonTransformer.transformModuleDescriptor` currently omits fields whose names
contain `:`/`-`; native `ImportImpl.getField()` only replaces `.` with `$`.
Propose a shared, injective Java-legal encoding for those identities (reserved
`$fenix$import$` prefix plus fixed-width hexadecimal UTF-16, escaping existing
prefix-shaped names too), with runtime lookup trying the legacy field first and
then the encoded field. Keep import identity/version/dependency metadata unchanged.
This would make previously missing annotations observable. Not implemented;
confirm before changing runtime behavior. Test names with punctuation, literal
`$`, encoding-prefix collisions and separately compiled modules when approved.

**Proposed Float.min correction (approval required).** Native `Float.min` uses
`Math.min` for arrays/lists but `Math.max` for the general-Iterable accumulation.
For a non-List stream of `3.0, 1.0, 2.0`, it returns `3.0`; propose changing that
one accumulation call to `Math.min` so it returns `1.0`. Keep the `.ceylon` API
and sources byte-identical; retain empty/NaN propagation and match the array/List
minimum handling of signed zero (mixed zeros select `-0.0`, rather than the
current general-Iterable `+0.0`), with checks across all three paths. This changes historical
observable behavior and is not implemented. No broader floating-point cleanup.

Approved metadata-first erasure remains in force; never synthesize a payload
from UnknownType. First-class generic function/type-constructor extension in
three original checkNotJvm tests remains deferred and does not block this work.

## Known limitations

- Full metamodel suite remains compilation-blocked on bug711 generic projection.
  JVM group fails the original bug200 reified ArrayList assertion. Neither group
  contributes passed assertion counts; these are not claimed upstream bugs.
- Automatic runtime module registration remains follow-up work. Reflection-heavy
  ordinary programs and SDK tests requiring registration remain blocked; the
  language-suite registration adapter is test-only.
- Illegal Java module-import annotation carriers remain omitted; Float.min's
  general-Iterable branch retains historical Math.max behavior pending approval.
- SDK scope remains collection, buffer, file, io, math, numeric, interop.java;
  the SDK's own tests, remaining modules and old unavailable prerequisites are
  outside these seven builds. Generic type-constructor extension remains deferred.

## Reports and next checks

Sequential commands: `test`, `:jvm:corpus`, `:cli:cliPrograms`,
`:jvm:languageSuite`, `:jvm:sdkModules --rerun`, all with `--offline`.
Final logs/timings and corpus comparison: `build/task16`; reports:
`jvm/build/{corpus,language-suite,sdk}` and `cli/build/cli-programs`.
Identities/visibility: [dependencies.md](docs/design/dependencies.md).
Bootstrap provenance/baselines: [language-bootstrap.md](docs/design/language-bootstrap.md).
Consumers use `jvm/build/runtime/lib`; default builds read neither pinned binaries
nor the sibling checkout.

## Recent

- 2026-12-06: Task 16 complete: metadata-derived artifact aliases and direct-import/re-export visibility; all five checks ran sequentially, corpus unchanged with no regressions; current goal Task 17.
- 2026-12-06: Task 15 complete: language/common/model defaults source-built; actual JDK inventories; local getter/setter discovery works without classfile repair. Corpus 1,850/2,050, all 1,837 locked; runtime behavior proposals remain above.
