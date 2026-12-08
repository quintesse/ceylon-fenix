# Status

Updated: 2026-12-08 · Branch: main

## Current goal

Original specification sources restored with modern Gradle HTML publishing.
Maintain the compiler compatibility baseline; future work comes from [ROADMAP.md](ROADMAP.md).

## Current state

Ceylon compiles through the ported legacy transformers, readable Java and stock
in-process javac on JDK 25. Language/common/model are source-built.
The language Gradle subproject owns the original Ceylon/native inputs; bootstrap
and test resources are packaged from it. All 394 canonical inputs and 209 shipped
bootstrap resources retain their previous bytes. JDK declarations use the full model loader.
The command ships compile/run/describe, doc, fat-jar, new, bash-completion and version.
Mixed Java/Ceylon cycles, explicit local dependencies, Maven/JPMS metadata and
local metamodel graphs work. Comparison tools and fixture adapters remain test-only.
Ten unchanged specification XML sources live in docs/specification; Gradle
specification/checkSpecification publish and check local HTML, examples and notices.

## Numbers

Compiler baseline below predates the specification work: Windows/Temurin 25.0.4.1;
POSIX used Ubuntu 26.04/OpenJDK 25 on WSL ext4. Command walls are rounded.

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
Specification checks: nine chapters, 311 anchors, 691 examples and 12 tables;
malformed XML/broken references rejected, offline rebuild and source hashes checked.
Compiler test tasks were up to date; an unnecessary corpus run was canceled,
and remaining compiler/runtime suites were not run for this documentation change.
Visual preview was blocked by the browser local-file policy.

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

Compiler baseline logs: build/cleanup-followups; publishing: build/specification-investigation.
- 2026-12-08: Imported the unchanged Apache-2.0 specification and added Gradle HTML publishing, focused validation and CI artifacts; compiler baseline retained.
