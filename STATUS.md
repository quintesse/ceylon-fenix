# Status

Updated: 2026-12-08 · Branch: main

## Current goal

Complete the product/test/documentation cleanup and sequential acceptance checks.
Compiler/runtime behavior and original language/SDK/corpus inputs are preserved.
Rollback tag: pre-cleanup. Future work comes from prompts or ROADMAP.md.

## Current state

Ceylon sources compile through the ported legacy transformers, readable Java and
stock in-process javac on JDK 25. Language/common/model are source-built.
The installed ceylon command supports compile/run/describe, doc, fat-jar, new,
bash-completion and version; zip/tar distributions share one sample source tree.
Mixed Java/Ceylon source cycles, explicit local dependencies, Maven/JPMS metadata,
lazy local metamodel discovery and explicit graph embedding are supported.

## Verification

Final cleanup verification is pending. Previous acceptance baseline:

| Check | Baseline / expected cleanup result |
| --- | --- |
| test | 916 before; 915 expected after removing one obsolete source-launch test |
| :jvm:corpus | 1,868/2,050 before; 1,864/2,046 expected after moving four synthetic cases |
| :cli:cliPrograms | 125/125 |
| :cli:distributionTests | 22/22 |
| :jvm:languageSuite | 4,593 assertions / 0 failures; eight groups; 19 Java tests |
| :jvm:sdkModules | 7/7 |
| :jvm:sdkCollectionSuite | 364/364 independently on each JVM path |
| :cli:posixDistributionTests | 47 commands on Linux/WSL ext4 |

Focused JVM fixture and comparison tests pass; five renamed CLI programs pass.
Original corpus cases, must-pass outcomes and CLI output oracles remain intact.
The four synthetic cases now execute through JVM fixture tests.
Final reports will be under build/cleanup and each suite's normal build directory.

## Known limitations and retained decisions

- 182 corpus cases remain unsupported/failing; expectations are unchanged.
- First-class generic function/type-constructor extension remains deferred.
- SDK scope: collection, buffer, file, io, math, numeric, interop.java, plus
  ceylon.test for collection acceptance; other modules/prerequisites are unverified.
- Original WrappingTest needs unavailable compiler.wrapping support.
- Runtime discovery supports the boot layer and one version per module.
- Avoid installation path components ending in ! (JDK JAR URL handling).
- Approved Float.min Iterable correction, Java-legal import carriers and
  metadata-first erasure rules remain. The removed auto-export option stays absent.
- Checked language models/ASTs are fresh per compilation; no semantic model cache.

## Open decisions

Binary namespace, product/language versioning, Fenix coordinates, Gradle module
mapping and resolved-version mismatch policy remain in ROADMAP.md.
Retain the header-only JdkModelProjection fallback pending a retirement decision:
it is still referenced by CeylonModelLoader and has behavior tests.

## Recent

- 2026-12-08: Product/test/doc cleanup implemented; final sequential checks pending.
