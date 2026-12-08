# Status

Updated: 2026-12-08 · Branch: main

## Current goal

Approved cleanup follow-ups complete. Maintain this compatibility baseline;
future work comes from prompts or [ROADMAP.md](ROADMAP.md). Rollback tag: pre-cleanup.

## Current state

Ceylon compiles through the ported legacy transformers, readable Java and stock
in-process javac on JDK 25. Language/common/model are source-built.
The language Gradle subproject owns the original Ceylon/native inputs; bootstrap
and test resources are packaged from it. All 394 canonical inputs and 209 shipped
bootstrap resources retain their previous bytes. Shared CLI Bootstrap/jQuery
assets also have one input copy; remaining identical fixtures/templates are distinct cases.
The unused JdkModelProjection and its three tests are removed; JDK declarations
use the full model loader. Original upstream milestone comments are restored.
The command ships compile/run/describe, doc, fat-jar, new, bash-completion and version.
Mixed Java/Ceylon cycles, explicit local dependencies, Maven/JPMS metadata and
local metamodel graphs work. Comparison tools and fixture adapters remain test-only.

## Numbers

Final checks ran sequentially, offline, on Windows/Temurin 25.0.4.1;
POSIX verification used Ubuntu 26.04/OpenJDK 25 on WSL ext4. Command walls are rounded.

| Check | Result | Command wall |
| --- | --- | --- |
| `test` | 908; zero failures/errors/skips | 10m24s |
| `corpus` | 1,864/2,046; all 1,864 locked | 11m51s |
| `cliPrograms` | 125/125 | 5m37s |
| `distributionTests` | 22/22 | 2m18s |
| `languageSuite` | 4,593 assertions / 0 failures; 19 Java tests | 1m29s |
| `sdkModules` | 7/7 forced source builds | 1m10s |
| `sdkCollectionSuite` | 364/364 independently on each JVM path | 0m25s |
| `posixDistributionTests` | 47 Linux/WSL ext4 commands | 0m56s |

Normal tests: 181 frontend / 545 JVM / 182 CLI; the only count change is the three
retired projection tests. All 2,046 corpus compile/run/pass/first-cause outcomes
match the saved baseline: 1,834 compiled / 232 ran / 182 remaining failures.
The first test run found eight supplemental bootstrap resources missing from the
new export (200 versus 208 sources); packaging was corrected, expectations retained,
and all three test tasks reran successfully. Test and corpus exceeded ten minutes;
corpus runner time was 10m40.363s. Staging removed an obsolete JAR as required.

## Known limitations

- 182 corpus cases remain unsupported; original expectations stay unchanged.
- First-class generic function/type-constructor extension remains deferred.
- SDK scope is seven selected modules plus ceylon.test for collection tests;
  other modules/prerequisites and compiler.wrapping-dependent WrappingTest are unverified.
- Runtime discovery supports the boot layer and one version per module.
- Avoid installation path components ending in ! (JDK JAR URL handling).
- Approved Float.min correction, import carriers and metadata-first erasure remain.

## Open decisions

Binary namespace, versioning, Fenix coordinates, Gradle module mapping and resolved
version mismatch policy remain in ROADMAP.md. Existing diagnostic codes are preserved.

## Recent

Logs, timings, source audit and per-case comparison: build/cleanup-followups.
- 2026-12-08: Refreshed user/developer guides, documented Fenix design differences and planned the JS backend; local links and whitespace checked, existing suite results retained.
