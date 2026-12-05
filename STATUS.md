# Status

Updated: 2026-12-05 · Branch: `main`

## Current goal

**Task 9 — corpus inputs and runner gaps, partial; stopped for the decision below.**
Task 8 is approved. Task 10 has not started. The independent work provisions 25
original Maven pins in a corpus-only Gradle configuration, passes scoped local
files/identities to Java fixtures and Ceylon, and records 11 legacy prerequisite
recipes with separate outputs. Quoted/split Maven spellings and historical JDK
imports now share their respective local models. No case expectations or
classifications were changed.

Restoring omitted descriptors is deferred. Their legacy module-import annotation
carrier fields contain `:` or `-`, which stock Java source cannot express. The
prototype ClassFile field/access renaming was withdrawn after the updated
post-javac rule was read; no correctness-dependent rewrite is retained.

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

**Task 9: module-import annotation carriers.** Updated AGENTS.md requires asking
before "a change that would make the post-javac ClassFile step necessary for
correctness"; see [the design rule](docs/design/transformer-backend.md#keep-the-post-javac-step-optional-nice-to-have).
`CeylonTransformer.transformModuleDescriptor` preserves historical names such as
`javax$validation:validation-api`; stock javac rejects these as field identifiers.

- **Plain Java alternative:** omit unannotated carriers whose names are illegal
  Java identifiers. Legacy runtime `metamodel/decl/ImportImpl.java:48–75` already
  returns no annotations when its field is absent. This changes those carrier
  members; annotated imports with illegal names still need an agreed design.
- **Preserve every historical member:** use temporary Java identifiers and restore
  field declarations/accesses after javac. The targeted prototype compiled and ran,
  but makes ClassFile processing necessary for the historical reflection ABI.

Choose the carrier policy before descriptor restoration resumes. Per the task's
stop instruction, commit the independent work and stop; do not advance to Task 10.

## Validation

| Check | Final result | Time |
| --- | --- | --- |
| `test --offline` | **798 passed, 0 failures/errors/skips**: JVM 478, CLI 142, typechecker 178 | 8m 34s |
| `:jvm:corpus --offline` | **1,538 / 2,050**, compiled 1,524, ran 186; **896 / 896** must-pass; no regressions | 13m 44s (runner 13m 18.135s) |
| `:cli:cliPrograms --offline` | **118 / 118** acceptance programs; applications from classes and executable JARs, public library observers | 7m 16s (runner 7m 05.400s) |

Task 9 adds four normal regression methods for explicit input identities, scoped
libraries and prerequisite ordering. All three projects' tests ran fresh.
Corpus and CLI acceptance ran concurrently; their wall times are not a serial
performance comparison with Task 8. The full corpus exceeded ten minutes.

| Folder | Cases | Compiled | Ran | Passed |
| --- | ---: | ---: | ---: | ---: |
| annotations | 68 | 54 | 3 | 55 |
| expression | 281 | 259 | 20 | 259 |
| interop | 149 | 16 | 0 | 18 |
| issues | 813 | 572 | 74 | 571 |
| metamodel | 25 | 17 | 11 | 11 |
| metamodelDefaultModule | 1 | 1 | 1 | 0 |
| misc | 11 | 10 | 3 | 10 |
| nativecode | 72 | 46 | 40 | 64 |
| quoting | 32 | 28 | 1 | 28 |
| reporting | 6 | 5 | 0 | 5 |
| statement | 196 | 166 | 14 | 166 |
| structure | 392 | 346 | 15 | 347 |
| task4 | 4 | 4 | 4 | 4 |
| **Total** | 2050 | 1524 | 186 | 1538 |

The normal suite includes corpus smoke checks. Full corpus failures outside
must-pass remain report-only. Reports: `jvm/build/corpus/{summary.md,results.tsv}`
and `cli/build/cli-programs/{summary.md,results.tsv}`. Task 9 logs, before/after
evidence and timings are under ignored `build/task9/`; earlier audits remain in
`build/task7/` and `build/task8/`.

## Task 9 inputs and unavailable modules

Provisioning: **25 exact direct JAR pins**, **15s**, in `corpusInputs` only;
`:jvm:provisionCorpusInputs` may use Maven Central once. The runner receives a TSV
of explicit local files, module names and versions. No compiler/runner lookup,
artifact substitution, expectation edits or must-pass edits. The two JPA API
versions stay in their respective module scopes, never one combined classpath.
The 11 prerequisite recipes cite the original per-folder harness; Java/Ceylon
outputs remain separate and subsequent stages receive them explicitly.

Before → after: **1,525 → 1,538 passed (+13)**; **1,506 → 1,524 compiled (+18)**;
**186 → 186 ran**; **0 regressions**. Newly compiled cases still gated by their
original external/runtime harness requirements remain failures, with no waivers.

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

| Dependency not provisioned | Reason |
| --- | --- |
| `org.netbeans.api:{org-netbeans-modules-editor-mimelookup,org-netbeans-modules-csl-api,org-openide-util,org-openide-util-lookup,org-netbeans-modules-lexer,org-openide-awt}:RELEASE81`; `org.netbeans.modules:org-netbeans-modules-editor-errorstripe:RELEASE81` | All seven exact JAR URLs return Maven Central 404; no replacement versions. |
| `com.jakewharton:butterknife:8.1.0` | Exact JAR returns Central 404 (published as AAR); no artifact-type substitution. |
| `javax:javaee-api:7.0`; legacy `javax.javaeeapi/7.0` | Full EE aggregate for one harness case; skipped as permitted. Legacy spelling has no explicit Maven coordinate in its descriptor. |
| `com.google.android:android:4.1.1.4` | 12,947,757-byte Android aggregate used by one case, also blocked by the Butter Knife JAR. |
| `com.vaadin:vaadin-themes:8.0.0` | 6,578,680-byte resource bundle used by one case. The three smaller Vaadin JARs are pinned. |
| `org.springframework.boot:{spring-boot-starter-web,spring-boot-starter-undertow,spring-boot-starter-data-jpa}:1.3.5.RELEASE`; `org.springframework.cloud:spring-cloud-starter-eureka:1.1.2.RELEASE` | Single-case framework graph; not provisioned before the carrier-policy stop. PostgreSQL's descriptor pin is provisioned. |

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

Descriptor restoration and any remaining runner context work are unfinished at
this stop. Saved Task 8 `build/task9/before.{md,tsv}` supplies the **1,525** baseline.
An exploratory baseline run was discarded because another build replaced its
shared JARs mid-run; another exploratory restoration run was stopped when the
integration/metadata issue was identified. Only the final runs below count as
validation of the retained change.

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

Git diff against `pre-switch` (rename-aware): **20,294 production Java lines
deleted**, **19,475 net removed**. Across all tracked files: **42,013 lines deleted**,
**38,860 net removed**. Counts include removed tests/resources/documentation.

**512 / 2,050** corpus expectations remain unmet outside must-pass; these are
Phase 3 work, not normal-test failures. Language implementation source compilation
remains **0**; pinned binaries supply it. The historical runtime's general-Iterable
`Float.min` uses `Math.max`; its List path implements minimum. The fixture retains
its numeric oracle through that path; runtime/API changes remain out of scope.

## Recent

- 2026-12-05: Task 9 partial: pinned/scoped corpus APIs and legacy prerequisite recipes; stopped for module-import carrier policy, with descriptor restoration deferred.
- 2026-12-05: Completed Task 8 Ceylon stack trace mapping for top-level functions, methods, callables and LetExpr helpers in classes/JARs; removed D1; Task 9 next.
- 2026-12-04: Completed the sole-backend switch, generic root fixes, behavior-test migration, ordinary CLI acceptance and verified usage docs; Phase 2 complete, Phase 3 next.
