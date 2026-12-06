# Status

Updated: 2026-12-06 · Branch: `main`

## Current goal

Task 14 is complete: both language JARs produced identical suite outcomes,
4,588 assertions / 0 failures plus 19/19 JUnit tests; blocked groups were not passes.
Task 15 is complete: all default consumers build/use Fenix language/common/model;
local getter/setter discovery works without post-javac repair. The requested
checks ran sequentially. Follow-up: runtime registration/packaging per
[dependencies.md](docs/design/dependencies.md), plus the known compiler gaps below.

## Numbers

Before: Task 14's pinned defaults. After: all three runtime JARs built from source.

| Suite | Before | Task 15 final |
| --- | --- | --- |
| `test` | 841 tests, 0 failures/skips; 6m10.797s | **843**, 0 failures/skips; **8m04.127s** |
| Full corpus | 1,845/2,050 passed, 1,827 compiled, 236 ran; all 1,837 locked; 11m58.223s | **1,850/2,050**, **1,831 compiled / 236 ran**, all **1,837 locked**; **14m22.186s** |
| CLI programs | 125/125; 4m59.376s | **125/125**, **5m14.578s** wall / **5m13.477s** runner |
| Language assertions | 4,588/0 (default 4,323, annotations 250, resmod 15) | **4,588/0**, same groups; **1m22.191s** wall |
| Language Java suite | 19/19; javaa/serialization entries passed | **19/19**, javaa/serialization passed |
| SDK modules | 7/7 selected modules | **7/7**, forced rebuild; **1m09.678s** wall |

- Final test run reran all **522 JVM** tests; **179 frontend / 142 CLI** were
  unchanged/up-to-date after passing against the built runtime in the first run.
  Initial run: one obsolete hard-coded 936-class inventory assertion failed
  (**8m45.358s**); it now checks coverage against the selected JAR’s actual entries.
- Corpus runner **13m12.413s** (wall above includes SDK prerequisites); exceeds ten
  minutes. **200** remaining failures; **5 new passes / 0 regressions**: LocalClass,
  UnionTypeInfo, ErasureCasting, Bug1154 and Bug7090. Expectations were not relaxed.
- Full language worker total **78.755s** (Task 14: pinned **64.001s**, candidate
  **61.097s**); all eight groups attempted on the built runtime. Metamodel and JVM
  outcomes below remain excluded from passed counts. No fresh pinned rerun claimed.
- Source support: **39 common Java files / 2 resources**, **211 model Java files**.
  First support build **7s**; latest fresh language build **27.494s** (230 original
  Ceylon inputs / 205 emitted / 163 native Java inputs). Every `.ceylon` input
  and all original suite inputs remain unchanged.
- Original `metamodel/locals.ceylon` compile/run regression: **passed**, **7.542s**.
  Full metamodel now has only bug711's incompatible specialized InterfaceA ancestry;
  its earlier three annotation forward-reference errors are fixed.
- Runtime JDK package resolution now succeeds for `java.util.function.UnaryOperator`.
  The JVM language group exposes the original bug200 JavaList/ArrayList reification
  assertion instead of failing while formatting it. It is not a pass.
- Retained Task 14 ABI/model baseline (not rerun in Task 15): name-matched **983**,
  raw **1,925**, class-version **881**; Ceylon model **0 differences**, **5,898
  declarations / 61,252 properties**, 81 explicit existing unknowns each.

## Open decisions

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

Commands, provenance and historical evidence: docs/design/language-bootstrap.md.
Sequential commands: `test`, `:jvm:corpus`, `:cli:cliPrograms`,
`:jvm:languageSuite`, `:jvm:sdkModules --rerun`, all with `--offline`.
Final logs/timings: `build/task15`; reports: `jvm/build/{corpus,language-suite,sdk}`
and `cli/build/cli-programs`. Consumer tasks use `jvm/build/runtime/lib`; no default
build reads pinned binaries or the sibling checkout.

## Recent

- 2026-12-06: Task 15 complete: all runtime defaults source-built; actual JDK inventories; local getter/setter checks pass without classfile repair. Sequential test 843/0, corpus 1,850/2,050 (+5, 0 regressions, all 1,837 locked), CLI 125/125, language 4,588/0 + 19/19, SDK 7/7; remaining groups/behavior proposals recorded above.
- 2026-12-06: Task 14 complete: both JARs 4,588/0 and 19/19, identical outcomes; corpus 1,845/2,050, test 841, CLI 125/125, SDK 7/7; blocked groups excluded.
