# Status

Updated: 2026-12-05 · Branch: `main`

## Current goal

**Task 10 — grow the corpus pass rate**, starting from the current first-cause
report. Task 11 is complete: seven selected SDK modules compile from copied
sources, their explicit JARs feed the corpus, and all 125 CLI programs pass.
Task 11 review is approved. Task 10 is in progress: forward local capture boxes
now use Object carriers with checked reads. Stock javac SAM descriptors restore
ten more passes. Binary language-package lookup recovers four serialization
cases. Shadow-safe discarded expressions recover three interop cases; all 22
recovered cases are locked. Full sequential validation is pending.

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

First-class generic function/type-constructor values: three corpus cases
(`testBug2198`, `testTypefnTypeConstructorsInDeclarations`, `testTypefnTypeFn1`)
require the JVM language extension already deferred above. Keep the original
JVM restriction, or explicitly authorize that extension; skipped this round.

## Known limitation

Approved 2026-12-05: keep generated code plain Java and omit module-import carrier
fields whose names are illegal Java identifiers, including annotated imports.
Annotations on those imports are not visible through the metamodel. Revisit in
Phase 4, when runtime import lookup can use a Java-legal mangled field name.
Dependency metadata and annotations on legal carriers are preserved. No post-javac
carrier renaming remains in source, compiled implementation classes or the JVM JAR.

## Validation

### `test --offline`

**814 passed, 0 failures/errors/skips**: JVM 494 and CLI 142 freshly run,
typechecker 178 up-to-date. **7m 56.301s**.

### `:jvm:corpus --offline`

**1,815 / 2,050 passed**, **1,795 compiled**, **226 ran**;
**1,815 / 1,815 must-pass**, **zero regressions** in all three measures.
**12m 39.770s** (runner **12m 38.716s**); the full corpus exceeds ten minutes.
Before/after: passes **1,656 → 1,815 (+159)**, compiled **1,638 → 1,795 (+157)**,
ran **200 → 226 (+26)**. All 159 new passes were added to must-pass; the expanded
list was rechecked against this full run with reportOnly (**29.348s**, green,
no compiler rerun).

### `:cli:cliPrograms --offline`

**125 / 125** acceptance programs, up from 118; applications run from class
directories and executable JARs, plus public-library observers.
**5m 08.077s** (runner **5m 06.725s**).

All three full commands ran sequentially, with no overlapping check tasks.
Housekeeping first promoted **896 → 1,656** must-pass (+760, `19365fdb`) and ran
all three baseline commands sequentially: test **5m 57.959s**, corpus
**10m 35.425s** (runner **10m 04.906s**), CLI **4m 36.642s** (118/118).
Expectations and classifications are unchanged.

| Folder | Cases | Compiled | Ran | Passed |
| --- | ---: | ---: | ---: | ---: |
| annotations | 68 | 60 | 3 | 61 |
| expression | 281 | 265 | 22 | 265 |
| interop | 149 | 111 | 15 | 119 |
| issues | 813 | 704 | 90 | 708 |
| metamodel | 25 | 21 | 14 | 17 |
| metamodelDefaultModule | 1 | 1 | 1 | 0 |
| misc | 11 | 11 | 3 | 11 |
| nativecode | 72 | 47 | 40 | 65 |
| quoting | 32 | 29 | 1 | 29 |
| reporting | 6 | 5 | 0 | 5 |
| statement | 196 | 172 | 17 | 172 |
| structure | 392 | 365 | 16 | 359 |
| task4 | 4 | 4 | 4 | 4 |
| **Total** | 2050 | 1795 | 226 | 1815 |

Reports are `jvm/build/corpus/{summary.md,results.tsv}` and
`cli/build/cli-programs/{summary.md,results.tsv}`. Logs, baseline/final results,
input inventories, comparisons and timings are under ignored `build/task11/`.
Exploratory failures exposed numeric/catch, nested-owner, attribute-sentinel and
source-root bugs; all were repaired and focused checks passed. One exploratory
corpus tail was invalidated by changing its live recipe before recompiling its
parser; it was discarded. Final counts above come from a fresh full 2,050-case run.

## Selected SDK modules (Task 11)

Copied **175 Ceylon files and 11 Java helpers**, byte-identical to SDK revision
`e19b70e4d747426d7c657440f657937fc362dc73`; provenance is in `IMPORTS.md`.
The descriptors declare **1.3.4-SNAPSHOT** and use the pinned 1.3.4 language
graph/runtime. The checkout's old build.properties version is not a build input.
`:jvm:sdkModules` compiles ordinary JARs from repository fixtures, stock javac
and explicit local inputs. No sibling-checkout reads, SDK test suites or
third-party SDK Java dependencies. Outputs and per-module timings:
`jvm/build/sdk/{inputs.tsv,results.tsv}`. The last fresh module compilations
total **65.857s** (before the full checks; their SDK build inputs then
remained up-to-date).

| SDK module | Compiles | Time | First failure causes and fixes |
| --- | --- | ---: | --- |
| `ceylon.collection` | Yes | 13.353s | Local getter wrapper helper types; incompatible Java projections of covariant ancestry; annotation constructors. Retain transformer result types, normalize source/binary generic signatures and bridges together, decode pinned annotation metadata onto checked declarations. |
| `ceylon.buffer` | Yes | 11.367s | Initially blocked by collection; then Sequential/Sequence helper results and dependent generic bounds. Preserve the Java sequence result inside helpers, the nonempty cast outside, and scoped bounds in the generic projection. |
| `ceylon.file` | Yes | 8.209s | Array-conversion helper result type, checked Java catch reachability and Windows case-distinct parseUri/parseURI owners. Preserve array result syntax and ordered Throwable catch dispatch; capture stock javac library output directly into distinct JAR entries. |
| `ceylon.io` | Yes | 7.745s | Initially blocked by collection/buffer/file; compiles unchanged once their explicit JARs are supplied. |
| `ceylon.math` | Yes | 8.124s | Parameterized static ObjectArray helper owners. Emit raw static Java owners and preserve checked array results. |
| `ceylon.numeric` | Yes | 5.690s | Dynamic constructs inside JavaScript-only native bodies. Apply the legacy JVM native-backend gate before unsupported-construct checks. |
| `ceylon.interop.java` | Yes | 11.369s | Initially blocked by collection; false Object inheritance on interfaces, duplicate checked/binary language identities, lost actual flags and package visibility, Java comprehension bindings, variance/mutation bridge signatures. Match legacy mirror contracts and source-module ownership, preserve source bindings/projections, and emit Java subsignatures/bridges while retaining Ceylon metadata. |

Eight added backend behavior tests cover these roots. Separate-library coverage
also reads a top-level attribute: void.class metadata defaults retain the legacy
primitive-sentinel contract. Generic source projection retains nested enclosing
types, and javac's input view retains their enclosing class owners. Existing
numeric operand-order and recovery-catch tests exposed and verified two repairs.
The optional ClassFile transform still changes only debug information.

Seven Fenix-owned CLI manifest programs: **sdk-collection, sdk-buffer, sdk-file,
sdk-io, sdk-math, sdk-numeric, sdk-interop-java**. They exercise map mutation,
clone/removal and sorting; Unicode buffers/codecs; normalized paths; in-memory
I/O; Whole/Decimal arithmetic; numeric functions; and Java/Ceylon list mutation
through both concrete and interface views. Each runs from class directories and
executable JARs.

The corpus receives SDK JARs and their transitive dependencies as explicit inputs.
Five JVM descriptors were restored in 719 cases: issues/module.ceylon,
interop/sdk/module.ceylon and the bug1712, bug5774 and bug7105 descriptors.
The audit counts 782 restored inputs in pre-existing stages (newly reached
stages add eight more). Case-scoped
source-root recipes retain PackageIssuesTests' original deeper roots, excluding
its out-of-scope ancestor descriptor. Versions are exact, without substitution.

## Remaining unavailable inputs

- SDK: collection **1.3.0** and interop.java **1.2.0** are not the copied 1.3.4
  sources. Other SDK modules and SDK tests remain outside this task.
- Legacy infrastructure: ceylon.runtime **1.1.1 / 1.3.4-SNAPSHOT**, typechecker
  **1.1.1 / 1.3.4-SNAPSHOT**, module-resolver **1.2.0 / 1.3.4-SNAPSHOT**,
  common/model **1.2.0**, JBoss Modules **1.4.4.Final**, XNIO **3.1.0.CR7**,
  javax.servlet **3.1.0**, and external Vert.x Ceylon modules **3.2.2**.
- The local EE enabledModule fixture remains blocked by its skipped EE input.
  com.ceylon.java9/123 is a JPMS fixture requiring module-info/qualified exports.

| Dependency not provisioned | Reason |
| --- | --- |
| `org.netbeans.api:{org-netbeans-modules-editor-mimelookup,org-netbeans-modules-csl-api,org-openide-util,org-openide-util-lookup,org-netbeans-modules-lexer,org-openide-awt}:RELEASE81`; `org.netbeans.modules:org-netbeans-modules-editor-errorstripe:RELEASE81` | All seven exact JAR URLs return Maven Central 404; no replacement versions. |
| `com.jakewharton:butterknife:8.1.0` | Exact JAR returns Central 404 (published as AAR); no artifact-type substitution. |
| `javax:javaee-api:7.0`; legacy `javax.javaeeapi/7.0` | Full EE aggregate for one harness case; skipped as permitted. Legacy spelling has no explicit Maven coordinate in its descriptor. |
| `com.google.android:android:4.1.1.4` | 12,947,757-byte Android aggregate used by one case, also blocked by the Butter Knife JAR. |
| `com.vaadin:vaadin-themes:8.0.0` | 6,578,680-byte resource bundle used by one case. The three smaller Vaadin JARs are pinned. |
| `org.springframework.boot:{spring-boot-starter-web,spring-boot-starter-undertow,spring-boot-starter-data-jpa}:1.3.5.RELEASE`; `org.springframework.cloud:spring-cloud-starter-eureka:1.1.2.RELEASE` | Large single-case framework graph: metadata resolution found 148 JARs totaling 51,212,740 bytes by Central HEAD requests; skipped as permitted. PostgreSQL's descriptor pin is provisioned. |

The 25 direct Java API pins and legacy prerequisite/source-context recipes from
Task 9 remain explicit and isolated. Task 9's input investigation is preserved in
git and ignored `build/task9*` audits; no artifact/version substitutions were made.

## Remaining work

**235 / 2,050** corpus expectations remain unmet outside must-pass.
Task 10 resumes growth of the legacy corpus pass rate, prioritizing generic root
causes in interop, structure, expression and statement. Compiling ceylon.language
from source remains Phase 4; the original API/sources and three runtime pins are
unchanged. The historical runtime's general-Iterable Float.min uses Math.max;
the maintained acceptance fixture retains its numeric oracle via the List path.

## Recent

- 2026-12-05: Task 10 root fix: type-qualified discarded-value evaluation avoids local package-name shadowing; 3/3 interop cases and effect/exception test pass. All 22 new passes locked; final sequential checks next.

- 2026-12-05: Task 10 root fix: use binary type/value caches outside checked language packages; four serialization cases pass, ordinary mutable/late state execution green. Full checks pending.

- 2026-12-05: Task 10 root fix: restore Java functional descriptors and existing coercion paths; +10 passes in the 235-case tail (15 cumulative), 100.792s; inherited/generic/getter/varargs/mutable-capture execution and 13 interop tests green. Full checks pending.

- 2026-12-05: Task 10 root fix: forward local capture boxes; 5/6 affected cases pass (six compile; Bug6362 advances to an external harness assertion). Two execution regressions green; focused corpus 14.921s. Full validation pending.

- 2026-12-05: Completed Task 11: seven copied SDK modules, seven CLI consumers, five restored descriptors; corpus 1,656 → 1,815 (+159), all 1,815 locked; test/corpus/125 CLI programs green sequentially. Task 10 next.
- 2026-12-05: Locked all 1,656 approved Task 9 passes in must-pass (+760); baseline test, corpus and 118 CLI programs green sequentially (`19365fdb`).
- 2026-12-05: Completed Task 9 explicit inputs and available JVM descriptors; annotated illegal-name import carriers remain a Phase 4 limitation.
- 2026-12-05: Completed Tasks 8/8b Ceylon stack traces, debugger locals and synthetic debug helpers; all checks green.
