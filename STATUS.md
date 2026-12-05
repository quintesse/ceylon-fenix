# Status

Updated: 2026-12-05 · Branch: `main`

## Current goal

**Task 10 — grow the corpus pass rate.** Task 9's input provisioning, ordered
prerequisites and descriptor restoration are complete. Expectations and case
classifications are unchanged. Task 10 implementation has not started.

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

## Known limitation

Approved 2026-12-05: keep generated code plain Java and omit module-import carrier
fields whose names are illegal Java identifiers, including annotated imports.
Annotations on those imports are not visible through the metamodel. Revisit in
Phase 4, when runtime import lookup can use a Java-legal mangled field name.
Dependency metadata and annotations on legal carriers are preserved. No post-javac
carrier renaming remains in source, compiled implementation classes or the JVM JAR.

## Validation

| Check | Final result | Time |
| --- | --- | --- |
| `test --offline` | **806 passed, 0 failures/errors/skips**: JVM 486 freshly run, CLI 142 and typechecker 178 up-to-date | 7m 22.279s |
| `:jvm:corpus --offline` | **1,656 / 2,050**, compiled 1,638, ran 200; **896 / 896** must-pass; **0 pass regressions** against either baseline | 15m 09.534s (runner 15m 08.355s) |
| `:cli:cliPrograms --offline` | **118 / 118** acceptance programs; applications from classes and executable JARs, public library observers | 8m 36.669s (runner 8m 13.199s) |

Task 9 adds four invocations: class-directory/JAR carrier behavior (including
executing direct stock-javac output), descriptor/source restoration, and
incremental input replacement. The final focused runner/smoke checks passed
**32 / 32**; 14 focused import cases compiled 11 and passed 7 with unchanged
harness requirements. An initial concurrent `test` attempt failed only the
healthy worker's 15-second deadline in the existing worker-recovery test
(485/486 JVM tests passed, 13m 47.532s); the unchanged suite passed when rerun alone.
Corpus and CLI acceptance overlapped with that attempt after compilation;
timings are not a serial performance comparison. The full corpus exceeded ten
minutes. Compiler JAR hashes remained unchanged across acceptance runs.

| Folder | Cases | Compiled | Ran | Passed |
| --- | ---: | ---: | ---: | ---: |
| annotations | 68 | 55 | 3 | 56 |
| expression | 281 | 261 | 20 | 261 |
| interop | 149 | 95 | 9 | 106 |
| issues | 813 | 587 | 74 | 585 |
| metamodel | 25 | 21 | 14 | 15 |
| metamodelDefaultModule | 1 | 1 | 1 | 0 |
| misc | 11 | 10 | 3 | 10 |
| nativecode | 72 | 46 | 40 | 64 |
| quoting | 32 | 28 | 1 | 28 |
| reporting | 6 | 5 | 0 | 5 |
| statement | 196 | 171 | 16 | 171 |
| structure | 392 | 354 | 15 | 351 |
| task4 | 4 | 4 | 4 | 4 |
| **Total** | 2050 | 1638 | 200 | 1656 |

The normal suite includes corpus smoke checks. Full corpus failures outside
must-pass remain report-only. Reports: `jvm/build/corpus/{summary.md,results.tsv}`
and `cli/build/cli-programs/{summary.md,results.tsv}`. Task 9 logs, before/after
results, timing and dependency-size evidence are under ignored
`build/task9-finish/`; earlier audits remain in `build/task7/`, `build/task8/`,
`build/task8b/` and `build/task9/`.

## Task 9 inputs and unavailable modules

Whole Task 9: **1,525 → 1,656 passed (+131)**;
**1,506 → 1,638 compiled (+132)**; **186 → 200 ran (+14)**; no pass regressions.
Continuation after Task 8b: **1,538 → 1,656 passed (+118)**,
**1,524 → 1,638 compiled (+114 net)**. No Task 10 compiler fixes are included.

Provisioning: **25 exact direct JAR pins**, **15s**, in `corpusInputs` only;
`:jvm:provisionCorpusInputs` may use Maven Central once. The runner receives a TSV
of explicit local files, module names and versions. No compiler/runner lookup,
artifact substitution, expectation edits or must-pass edits. The two JPA API
versions stay in their respective module scopes, never one combined classpath.
The 18 prerequisite targets cite the original per-folder harness; seven share the
same import helper batch. Java/Ceylon outputs remain separate and subsequent
stages receive them explicitly. Three source-context records preserve package
annotation companions and overridden source roots. Incremental input views omit
only older classfiles replaced by later stages, matching legacy publication;
original outputs remain intact and API JARs are never filtered.

Initial input step (`590991cd`): **1,525 → 1,538 passed (+13)**;
**1,506 → 1,524 compiled (+18)**; **186 → 186 ran**. Newly compiled cases still
gated by their original external/runtime harness requirements remain failures,
with no waivers. The following counts are measured case transitions, with joint
inputs grouped rather than credited twice.

| Input / runner fix | Newly compiled | Newly passing |
| --- | ---: | ---: |
| `javax.inject:javax.inject:1` | 2 | 1 |
| `javax.validation:validation-api:1.1.0.Final` | 1 | 1 |
| `javax.ws.rs:javax.ws.rs-api:2.0.1` | 1 | 1 |
| `javax.enterprise:cdi-api:2.0.Alpha4a` + `javax.persistence:persistence-api:1.0.2` (jointly needed) | 3 | 3 |
| `org.hibernate.javax.persistence:hibernate-jpa-2.1-api:1.0.0.Final` | 3 | 2 |
| `javax.xml.bind:jaxb-api:2.2.12` | 1 | 0 |
| `com.thoughtworks.xstream:xstream:1.4.8` + `org.codehaus.jettison:jettison:1.2` | 1 | 0 |
| Separate `bug4389.a/1` Java fixture | 2 | 1 |
| Separate `com.ceylon.java8/1` Java fixture | 1 | 1 |
| Separate `bug1755.mod1/1.0` Ceylon prerequisite | 1 | 1 |
| Separate `bug2024a/1` Ceylon prerequisite | 1 | 1 |
| One running-JDK model for historical JDK imports (`testBug1469`) | 1 | 1 |
| Other 16 API pins and seven prerequisite recipes | 0 | 0 |
| **Total** | **18** | **13** |

Descriptor-restoration continuation against Task 8b's **1,538** baseline:

| Input / runner fix (joint where needed) | Newly compiled | Newly passing |
| --- | ---: | ---: |
| Restored `interop/module.ceylon`, scoped API pins and plain-Java carriers | 77 | 85 |
| Restored `expression/operator/module.ceylon` | 2 | 2 |
| Restored `bug1339`, `bug1360`, `bug2011`, `bug6624` descriptors | 4 (one each) | 4 (one each) |
| Restored `issues/bug67xx/dyn/b/module.ceylon` | 1 | 0 |
| Restored `metamodel/module.ceylon` and its JPA pin | 3 | 3 |
| Restored `statement/trycatch/module.ceylon` | 5 | 5 |
| Restored `structure/importIt/module.ceylon` | 2 | 2 |
| Already explicit module probes: plain-Java carrier omission | 11 | 11 |
| Package-annotation companion source and carrier omission | 1 | 1 |
| `bug2024c` overridden source root | 1 | 1 |
| `importIt/src` overridden root and mutually dependent source batch | 2 | 2 |
| Legacy `compileImportedPackage` prerequisite batch (seven targets) | 4 | 0 |
| Incremental duplicate-class input views (`testBug330`, `testBug1495`) | 2 | 2 |
| **Total newly successful outcomes** | **115** | **118** |

Restoring `interop` also exposes one previously compiled, already failing case's
real type error (`testIopJavaIterableWithoutJavaBase`), so the compiled net gain is
114. The four newly compiled import-helper cases retain their existing harness
failure; the other three expose compiler null-pointer failures for Task 10.
Expectations, classification, must-pass and smoke manifests are unchanged.

| Dependency not provisioned | Reason |
| --- | --- |
| `org.netbeans.api:{org-netbeans-modules-editor-mimelookup,org-netbeans-modules-csl-api,org-openide-util,org-openide-util-lookup,org-netbeans-modules-lexer,org-openide-awt}:RELEASE81`; `org.netbeans.modules:org-netbeans-modules-editor-errorstripe:RELEASE81` | All seven exact JAR URLs return Maven Central 404; no replacement versions. |
| `com.jakewharton:butterknife:8.1.0` | Exact JAR returns Central 404 (published as AAR); no artifact-type substitution. |
| `javax:javaee-api:7.0`; legacy `javax.javaeeapi/7.0` | Full EE aggregate for one harness case; skipped as permitted. Legacy spelling has no explicit Maven coordinate in its descriptor. |
| `com.google.android:android:4.1.1.4` | 12,947,757-byte Android aggregate used by one case, also blocked by the Butter Knife JAR. |
| `com.vaadin:vaadin-themes:8.0.0` | 6,578,680-byte resource bundle used by one case. The three smaller Vaadin JARs are pinned. |
| `org.springframework.boot:{spring-boot-starter-web,spring-boot-starter-undertow,spring-boot-starter-data-jpa}:1.3.5.RELEASE`; `org.springframework.cloud:spring-cloud-starter-eureka:1.1.2.RELEASE` | Large single-case framework graph: metadata resolution found 148 JARs totaling 51,212,740 bytes by Central HEAD requests; skipped as permitted. PostgreSQL's descriptor pin is provisioned. |

Remaining non-Maven inputs (original versions, no substitutions):

- SDK: `ceylon.math`, `ceylon.io`, `ceylon.file`, `ceylon.numeric` at
  `1.3.4-SNAPSHOT`; `ceylon.collection` at `1.3.0` and `1.3.4-SNAPSHOT`;
  `ceylon.interop.java` at `1.2.0` and `1.3.4-SNAPSHOT` (Task 11/later).
- Legacy infrastructure: `ceylon.runtime` at `1.1.1`/`1.3.4-SNAPSHOT`,
  `org.eclipse.ceylon.typechecker` at `1.1.1`/`1.3.4-SNAPSHOT`,
  `org.eclipse.ceylon.module-resolver` at `1.2.0`/`1.3.4-SNAPSHOT`,
  `org.eclipse.ceylon.common`/`org.eclipse.ceylon.model` at `1.2.0`,
  `org.jboss.modules/1.4.4.Final`, `org.jboss.xnio.nio/3.1.0.CR7`, and
  `javax.servlet/3.1.0`. Repository/launcher inputs and old runtime pins are not
  replaced with differently named Maven artifacts or the current runtime pins.
- `io.vertx.ceylon.core/3.2.2`, `io.vertx.ceylon.web/3.2.2`: external Ceylon modules.
- Local `org.eclipse.ceylon.compiler.java.test.structure.ee.enabledModule/1`:
  its output is unavailable because its EE API input was skipped.
- `com.ceylon.java9/123`: legacy JPMS fixture; the current explicit-input reader
  rejects `module-info.class`, and its harness checks qualified package exports.
  The separate Java-8 fixture and locally built dynamic-Maven `a/1` fixture are
  supplied from copied corpus sources, not looked up in Central.

The initial Task 9 input step was committed in `590991cd`; descriptor restoration
follows the approved plain-Java policy. Saved `build/task9/before.{md,tsv}` supplies
the **1,525** baseline; `build/task9-finish/before.{md,tsv}` records **1,538** after
Task 8b. Final logs, timings and input audits are in `build/task9-finish/`.
Exploratory runs that stopped at integration failures are not final validation.

## Task 7 test changes against pre-switch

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

Committed-tree diff against `pre-switch` (rename-aware): **20,297 production Java
lines deleted**, **19,435 net removed**. Across all tracked files: **42,022 lines
deleted**, **38,271 net removed**. Counts include removed tests/resources/documentation.

**394 / 2,050** corpus expectations remain unmet outside must-pass; these are
Phase 3 work, not normal-test failures. Language implementation source compilation
remains **0**; pinned binaries supply it. The historical runtime's general-Iterable
`Float.min` uses `Math.max`; its List path implements minimum. The fixture retains
its numeric oracle through that path; runtime/API changes remain out of scope.

## Recent

- 2026-12-05: Completed Task 9: explicit pinned inputs, legacy prerequisites/source roots, available JVM descriptors and plain-Java import carriers; annotated illegal-name import carriers remain a Phase 4 limitation. Task 10 next.
- 2026-12-05: Completed only Task 8b: local debug tables, synthetic LetExpr/rethrow helpers and a passing JDI breakpoint/local test; all three checks green, corpus outcomes unchanged.
- 2026-12-05: Completed Task 8 Ceylon stack trace mapping for top-level functions, methods, callables and LetExpr helpers in classes/JARs; removed D1; Task 9 next.
- 2026-12-04: Completed the sole-backend switch, generic root fixes, behavior-test migration, ordinary CLI acceptance and verified usage docs; Phase 2 complete, Phase 3 next.
