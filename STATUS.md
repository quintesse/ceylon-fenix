# Status

Updated: 2026-12-08 · Branch: main

## Current goal

Cleanup complete. Maintain this compatibility baseline; future work comes from
prompts or [ROADMAP.md](ROADMAP.md). Rollback tag: pre-cleanup.

## Current state

Ceylon compiles through the ported legacy transformers, readable Java and stock
in-process javac on JDK 25. Language/common/model are source-built.
The ceylon command ships compile/run/describe, doc, fat-jar, new, bash-completion
and version, with one maintained sample tree. Mixed Java/Ceylon source cycles,
explicit local dependencies, Maven/JPMS metadata and local metamodel graphs work.
JAR/model comparison and compiler fixture adapters are test-only, not shipped.

## Numbers

All final checks ran sequentially, offline, on Windows/Temurin 25.0.4.1;
POSIX verification used Ubuntu 26.04/OpenJDK 25 on WSL ext4.

| Check | Result | Command wall |
| --- | --- | --- |
| `test` | 911; zero failures/errors/skips | 5m54s |
| `corpus` | 1,864/2,046; all 1,864 locked | 11m48s |
| `cliPrograms` | 125/125 | 5m36s |
| `distributionTests` | 22/22 | 2m13s |
| `languageSuite` | 4,593 assertions / 0 failures; 19 Java tests | 1m29s |
| `sdkModules` | 7/7 forced source builds | 1m09s |
| `sdkCollectionSuite` | 364/364 independently on each JVM path | 0m25s |
| `posixDistributionTests` | 47 Linux/WSL ext4 commands | 1m02s |

Normal tests: 181 frontend / 548 JVM / 182 CLI. Four duplicate corpus smoke cases
moved to existing JVM fixture tests; one obsolete source-launch test was removed.
Corpus: 1,834 compiled / 232 ran / 182 remaining failures, zero lock regressions.
The first full test run found one observer rename typo; fixed. The successful
rerun executed CLI tests and reused the green frontend/JVM results.
Corpus wall exceeded ten minutes (runner 10m38.586s), including SDK rebuilds in
the command wall. No model reuse or compiler/runtime behavior change was added.
Comparison task smoke checks: zero JAR/model differences between built and staged
copies; model inventory 5,905 declarations / 61,302 properties, 81 explicit unknowns.

## Known limitations

- 182 corpus cases remain unsupported; original expectations stay unchanged.
- First-class generic function/type-constructor extension remains deferred.
- SDK scope is the seven selected modules plus ceylon.test for collection tests;
  other modules/prerequisites and compiler.wrapping-dependent WrappingTest are unverified.
- Runtime discovery supports the boot layer and one version per module.
- Avoid installation path components ending in ! (JDK JAR URL handling).
- Approved Float.min correction, import carriers and metadata-first erasure remain.

## Open decisions

Binary namespace, versioning, Fenix coordinates, Gradle module mapping and resolved
version mismatch policy remain in ROADMAP.md. Retain the header-only
JdkModelProjection pending a retirement decision: CeylonModelLoader still references
that fallback and it has behavior tests. Existing diagnostic codes are preserved.

## Recent

Current command logs/timings and cleanup report: build/cleanup. Suite reports remain
under the normal jvm/build and cli/build report directories.

- 2026-12-08: Cleanup complete; all final checks green, unchanged original corpus outcomes; four synthetic cases moved, retired launchers/audits/history removed.
