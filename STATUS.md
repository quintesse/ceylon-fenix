# Status

Updated: 2026-12-04 · Branch: `transformer-backend`

## Current goal

**Phase 2 complete. Next: Phase 3 — breadth**, per
[transformer-backend.md](docs/design/transformer-backend.md): broaden Java interop,
separate compilation and remaining corpus folders, including serialization and
runtime metamodel integration. Phase 4 builds `ceylon.language` from source.

The transformer is the sole JVM backend. Applications, `compileLibrary` and the
CLI use the single public `CeylonJvmCompiler` API. Scalar lowering/IR/emission,
its syntax admission gate and exclusive helpers/resources are deleted. Shared
javac isolation, publication, runtime authentication and Java inputs remain.
`pre-switch` tags `1d2eb5c1180e381f892e260c152cd8ea3103c2b8` as the rollback point.
7a committed the switch and complete failure inventory in `d9cbcd92`; 7b repaired
root causes without reverting to the old baseline. No tests are disabled.

## Decisions

- The five approved optional-String Java observers use historical boxed
  `ceylon.language.String`, retaining their identity/absence/value checks.
- 2026-12-04: explicitly applied monomorphic references in the Fenix-owned
  float-replay fixture (`least<Null>`, `least<Nothing>`, applied `Float.max`).
  Float, absence and numeric output oracles remain. The original JVM frontend
  rejects generic function values via `checkNotJvm`; first-class generic values
  may be revisited as a language extension. Original language sources/API and
  the three runtime pins are unchanged.

## Open decisions

None.

## Validation

| Check | Final result | Time |
| --- | --- | --- |
| `test --offline` | **792 passed, 0 failures/errors/skips**: JVM 472, CLI 142, typechecker 178 | 10m 08s |
| `:jvm:corpus --offline` | **1,525 / 2,050**, compiled 1,506, ran 186; **896 / 896** must-pass | 10m 35s (runner 10m 34.102s) |
| `:cli:cliPrograms --offline` | **118 / 118** acceptance programs; applications from classes and executable JARs, public library observers | 5m 43s (runner 5m 35.899s) |

Typechecker tests also ran fresh in the preceding full **792 / 792**, **8m 38s**
run; the final run follows codegen-warning publication and overlapped CLI
acceptance. The normal and full corpus runs exceed ten minutes. No prior corpus passes were lost: **+16** from the pre-switch 1,509,
including **+5** after the 1,520 pre-7b run. Guards grew **879 → 896 (+17)**.

| Folder | Cases | Compiled | Ran | Passed |
| --- | ---: | ---: | ---: | ---: |
| annotations | 68 | 54 | 3 | 55 |
| expression | 281 | 259 | 20 | 259 |
| interop | 149 | 7 | 0 | 11 |
| issues | 813 | 565 | 74 | 565 |
| metamodel | 25 | 15 | 11 | 11 |
| metamodelDefaultModule | 1 | 1 | 1 | 0 |
| misc | 11 | 10 | 3 | 10 |
| nativecode | 72 | 46 | 40 | 64 |
| quoting | 32 | 28 | 1 | 28 |
| reporting | 6 | 5 | 0 | 5 |
| statement | 196 | 166 | 14 | 166 |
| structure | 392 | 346 | 15 | 347 |
| task4 | 4 | 4 | 4 | 4 |
| **Total** | 2050 | 1506 | 186 | 1525 |

The normal suite includes corpus smoke checks. Full corpus failures outside
must-pass remain report-only. Reports: `jvm/build/corpus/{summary.md,results.tsv}`
and `cli/build/cli-programs/{summary.md,results.tsv}`. Logs and audits are under
ignored `build/task7/`. README/usage commands were executed: squares prints its
four documented lines from classes/JAR; a separately compiled helper/client
prints `42`.

## Test changes against pre-switch

Counts are JUnit methods; renames count as updates. Resource observers and corpus
cases are counted separately.

| Category | Deleted | Updated | Added |
| --- | ---: | ---: | ---: |
| Valid-program admission/rejection checks | 73 | — | — |
| Scalar IR, private layouts and exclusive seams | 43 | — | — |
| JVM behavior/diagnostics: retain execution, remove private observations and migrate historical oracles | — | 165 | — |
| Existing transformer tests moved to the single API | — | 17 | — |
| CLI programs delegated to the maintained acceptance manifest | — | 100 | — |
| CLI input, runtime and observer checks | — | 10 | — |
| JVM backend regressions | — | — | 14 |
| CLI required runtime and named source modules | — | — | 2 |
| **Total** | **116** | **292** | **16** |

The original **73** failures are all resolved: **49** retained tests now pass
(25 JVM, 24 CLI), **24** obsolete JVM admission/layout tests were deleted.
At the switch/follow-up, **14** tests classified as backend bugs were repaired:
Java-JAR default-module ownership **8**, Java owner captures **2**, comprehension
helpers **2**, Byte formatting **1**, method-local generic bounds **1**.
Four later existing-test failures were also repaired: String constant limits **2**,
applied static callable results **1**, codegen warning publication **1**. Thus
**18 existing tests** needed real backend fixes (a subset of updated tests).
Seven further root fixes cover comparison width, boxed membership, applied static
callable results, String constant limits, codegen warnings, CLI runtime inputs and
module descriptor forwarding: **12** root-fix commits in 7b. Other later failures
needed historical runtime/diagnostic oracle migrations or obsolete-test deletion.

Five approved ABI observer files migrated. **22** obsolete private-layout Java
observers and the scalar-only checked-pipeline fixture were deleted. All **118**
CLI manifest programs remain; their old backend comparison and selection are gone.
Runtime effect checks now follow historical first-pull/RHS-first assignment and
native assertion behavior. Float numeric/absence oracles are preserved using an
explicit advertised-Nothing check and the authentic native minimum's List path.

## Size and remaining work

Git diff against `pre-switch` (rename-aware): **20,225 production Java lines
deleted**, **19,573 net removed**. Across all tracked files: **41,933 lines deleted**,
**39,701 net removed**. Counts include removed tests/resources/documentation.

**525 / 2,050** corpus expectations remain unmet outside must-pass; these are
Phase 3 work, not normal-test failures. Language implementation source compilation
remains **0**; pinned binaries supply it. The historical runtime's general-Iterable
`Float.min` uses `Math.max`; its List path implements minimum. The fixture retains
its numeric oracle through that path; runtime/API changes remain out of scope.

## Recent

- 2026-12-04: Completed the sole-backend switch, generic root fixes, behavior-test migration, ordinary CLI acceptance and verified usage docs; Phase 2 complete, Phase 3 next.
