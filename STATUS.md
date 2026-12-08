# Status

Updated: 2026-12-08 · Branch: main

## Current goal

CI checkout, fixture-case and compilation-timeout fixes are validated.
Documentation-only changes use focused checks locally and in CI.
Maintain the compiler compatibility baseline; future work comes from [ROADMAP.md](ROADMAP.md).

## Current state

Ceylon uses the ported legacy transformers, readable Java and stock javac on JDK 25.
Language/common/model are source-built.
The language subproject owns the original Ceylon/native inputs and exported resources.
All 394 canonical inputs and 209 bootstrap resources retain their bytes. JDK declarations
use the full model loader. Git checkouts now preserve original LF, CRLF and mixed endings.
The command ships compile/run/describe, doc, fat-jar, new, bash-completion and version.
Mixed Java/Ceylon cycles, explicit local dependencies, Maven/JPMS metadata and
local metamodel graphs work. Comparison tools and fixture adapters remain test-only.
Ten unchanged specification XML inputs use Gradle HTML publishing and focused checks.

## Numbers

Sequential offline checks: Windows/Temurin 25.0.4.1; POSIX on Ubuntu 26.04/
OpenJDK 25 in WSL ext4. Command walls are rounded.

| Check | Result | Command wall |
| --- | --- | --- |
| `test` | 908; zero failures/errors/skips | 11m04s |
| `corpus` | 1,864/2,046; all 1,864 locked | 11m30s |
| `cliPrograms` | 125/125 | 6m45s |
| `distributionTests` | 22/22 | 2m33s |
| `languageSuite` | 4,593 assertions / 0 failures; 19 Java tests | 1m15s |
| `sdkModules` | 7/7 forced source builds | 1m00s |
| `sdkCollectionSuite` | 364/364 independently on each JVM path | 0m22s |
| `posixDistributionTests` | 47 Linux/WSL ext4 commands | 0m56s |

Normal tests: 181 frontend / 545 JVM / 182 CLI. Corpus: 1,834 compiled / 232 ran;
182 unsupported cases remain, with all 1,864 locked expectations passing.
Specification checks: nine chapters, 311 anchors, 691 examples and 12 tables;
malformed XML/broken references rejected, offline rebuild and source hashes checked.
CI filtering: workflow lint and 30 change-detection scenarios passed locally;
CI-filter review used no compiler/runtime suites; no hosted workflow triggered.

Fresh autocrlf=true checkout: 6,076 files matched Git bytes; Linux fixture/streams checks passed.
Initial language suite hit Windows AccessDenied publishing test output; full rerun passed.
Test and corpus exceeded ten minutes. Logs: build/ci-fix.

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

Current checks: build/ci-fix; specification: build/specification-investigation.
- 2026-12-08: Reviewed and aligned documentation-only validation and CI filtering; clarified local Markdown checks, conditional specification jobs and full release validation.
- 2026-12-08: Fixed CI source-byte preservation, fixture filename case and CLI compilation timeouts; full matrix and focused Linux checks passed.
