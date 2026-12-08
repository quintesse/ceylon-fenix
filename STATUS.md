# Status

Updated: 2026-12-09 · Branch: codex/fix-windows-ci-followup

## Current goal

Restore Windows CI portability and maintain the compiler compatibility baseline.
Keep the fix on a PR; the user controls merging. Future work comes from ROADMAP.md.

## Current state

Ceylon uses the ported legacy transformers, readable Java and stock javac on JDK 25.
Language/common/model are source-built; 394 canonical inputs and 209 bootstrap
resources retain their bytes. Git preserves original LF, CRLF and mixed endings.
The command ships compile/run/describe, doc, fat-jar, new, bash-completion and version.
Mixed Java/Ceylon cycles, local dependencies, Maven/JPMS metadata and metamodel graphs work.
Ten original specification XML inputs use Gradle HTML publishing and focused checks.
Captured test JVM output uses explicit UTF-8. Run applications inherit the tool's
stream encodings. Documentation roots and expected artifact paths use canonical identity.
JUnit compiler workers allow 120 seconds; fault recovery uses 60 seconds. The
standalone corpus retains its 30-second per-case limit and original expectations.

## Numbers

Last full local baseline (2026-12-08): sequential Windows/Temurin 25.0.4.1;
POSIX on Ubuntu 26.04/OpenJDK 25 in WSL ext4. Walls are rounded.

| Check | Result | Command wall |
| --- | --- | --- |
| `test` | 908; zero failures/errors/skips | 11m04s |
| `corpus` | 1,864/2,046; all 1,864 locked | 11m30s |
| `cliPrograms` | 125/125 | 6m45s |
| `distributionTests` | 22/22 before the two new regressions | 2m33s |
| `languageSuite` | 4,593 assertions / 0 failures; 19 Java tests | 1m15s |
| `sdkModules` | 7/7 forced source builds | 1m00s |
| `sdkCollectionSuite` | 364/364 independently on each JVM path | 0m22s |
| `posixDistributionTests` | 47 Linux/WSL ext4 commands | 0m56s |

2026-12-09 focused checks: all 8 JVM and 21 CLI cases failing in run 48182073463
passed locally (1m17s / 1m10s). Four distribution checks passed (21s), including
new directory-alias and explicit stream-encoding regressions. Both new regressions
also passed on fresh Linux sources (1m47s including build). Test sources compile.
The distribution suite now has 24 tests; ordinary test counts stay 181/545/182.
Corpus baseline: 1,834 compiled / 232 ran / 182 unsupported. Test/corpus exceeded ten minutes.
Full hosted validation is tracked on the fix PR. Logs: build/ci-followup; old baseline: build/ci-fix.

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

- 2026-12-09: Fixed Windows CI Unicode I/O, canonical documentation paths and compiler-worker deadlines; added two distribution regressions and verified all previously failing cases locally.
