# Status

Updated: 2026-12-05 · Branch: `main`

## Current goal

**Task 13 — build the language JAR** is active, at a model-equivalent JAR checkpoint.
The JAR builds in **24.427s**. Pinned vs pinned and pinned vs candidate both have
**zero Ceylon-model differences** across **5,549 declarations / 59,324 properties**;
28 explicit existing unknown properties remain on each side. Every edited native
class is model-identical. No loader fallback or Ceylon source changes.

First building candidate → current: raw **JarAbi 892 → 861** property differences;
model **10 → 0**. Current ABI: **37 justified generic-adaptation properties**,
**676 proven javac artifacts**, **148 unexplained properties**. Next: reduce the
unexplained categories listed under Language bootstrap. Ordinary consumers retain
the three pinned JARs; Task 15 is untouched. Corpus baseline **1,837 / 2,050**, all
1,837 locked; 213 failures remain.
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

No new implementation decision is pending at this checkpoint. The earlier
metadata-only prerequisite is superseded by the user's model-first decision:
missing annotations may be derived from the pinned Ceylon model before minimal
native erasure; fallback logic and `.ceylon` sources stay unchanged. No post-javac
signature repair, and no requirement to preserve old binary artifacts. Keep the
most useful generic instantiation and adapt generated user-library code minimally.

The self-comparison reports **28 explicit unknown model properties per side**,
with their diagnostics, rather than treating them as resolved types. They are
existing pinned-model results (e.g. Java Callable argument placeholders and
unresolvable private/support members). A metadata value cannot be synthesized from
an unknown type; an affected site that cannot be made model-identical must stop.

The following earlier corpus extension remains deferred and does not block Task 13.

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

Current step: model/Java-generic/debug focused checks pass; sequential full checks are running. Earlier comparator: **5 ModelAbi tests passed**, including a valid raw-superinterface/
return erasure whose added metadata preserves the loaded model, a missing-metadata
change, variance/bounds/default changes, and Java non-erased-bound changes.
The sequential full-suite checks below are from the preceding implementation session.

### `test --offline`

**824 passed, 0 failures/errors/skips**: JVM **504** and CLI **142** freshly run;
typechecker **178** up-to-date. Final run **7m 59.797s**. An earlier full run
also passed all 824 tests in **8m 31.693s** before the final consumer-lookup guard.

### `:jvm:corpus --offline`

**1,837 / 2,050 passed**, **1,819 compiled**, **233 ran**;
**1,837 / 1,837 must-pass**, zero pass/compile/run regressions against the saved
Task 12 baseline; no individual outcome changes. **213** failures remain
outside must-pass. **13m 51.072s** including SDK rebuilding; corpus runner
**12m 44.157s**. The full corpus exceeds ten minutes.

### `:cli:cliPrograms --offline`

**125 / 125** acceptance programs; class directories, executable JARs and
public-library observers. **5m 17.255s** (runner **5m 15.986s**); zero outcome changes
against the saved Task 12 CLI baseline.

All three full commands ran sequentially before the final commit. Expectations,
manifest entries, runner classification and imported corpus sources are unchanged.
The post-javac ClassFile step remains optional and debug-only.

| Folder | Cases | Compiled | Ran | Passed |
| --- | ---: | ---: | ---: | ---: |
| annotations | 68 | 60 | 3 | 61 |
| expression | 281 | 265 | 22 | 265 |
| interop | 149 | 116 | 17 | 123 |
| issues | 813 | 715 | 93 | 718 |
| metamodel | 25 | 23 | 15 | 19 |
| metamodelDefaultModule | 1 | 1 | 1 | 0 |
| misc | 11 | 11 | 3 | 11 |
| nativecode | 72 | 47 | 40 | 65 |
| quoting | 32 | 29 | 1 | 29 |
| reporting | 6 | 5 | 0 | 5 |
| statement | 196 | 172 | 17 | 172 |
| structure | 392 | 371 | 17 | 365 |
| task4 | 4 | 4 | 4 | 4 |
| **Total** | 2050 | 1819 | 233 | 1837 |

Reports are `jvm/build/corpus/{summary.md,results.tsv}` and
`cli/build/cli-programs/{summary.md,results.tsv}`. Task 13 validation logs,
source-byte audit, outcome comparison and timings are under `build/task13/`.
The Task 12 ABI oracle reports remain under `build/task12/`.
Task 10 root-fix audits and remaining-case triage remain under `build/task10/`.

## Language bootstrap (Task 13)

Inputs: **230 original Ceylon files**, byte-identical to revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`; the original **25 native swaps**
select **205 files** for emission, plus **163 runtime Java files**. Build with
`:jvm:languageJar --offline`; all inputs are copied under `jvm/src/language`.
The dedicated bootstrap path uses source declarations/native Java mirrors,
source companions and simple annotation models, without pinned language owners.
One fresh stock-javac invocation receives generated and native Java together.

| Root fix / checkpoint | JarAbi differences by category | Result |
| --- | --- | --- |
| Task 12 oracle self-check | 0 in all categories; 936 classes / 37,107 properties | Pinned versus pinned only, **not** a bootstrap result. |
| Task 13 start | **Unavailable**: no Fenix-built JAR | No candidate inventory. |
| Full source/native bootstrap models | **Unavailable**: no Fenix-built JAR | All 230 files typecheck; generation reaches mixed javac. First attempt **20.914s**, fails on parameterized enclosing `this` syntax. |
| Nested generic enclosing-instance syntax | **Unavailable**: no Fenix-built JAR | Printer compile/run regression test passes; mixed javac reaches type attribution (**20.903s**), then reports generic inheritance/override failures (first 100 diagnostics). |
| Bootstrap annotation mode shared by every transformer | **Unavailable**: no Fenix-built JAR | Compact `@Annotations` metadata restored; **753 mixed-javac errors**, attempt **22.801s**. All **824 tests** pass (**7m 59.797s**). |
| Private enum switch proof | Raw **861**, model **0**; **676** proven javac artifacts, **148** unexplained | Array$7 has a single synthetic switch-map field; all former users become direct ordinal switches, private enum fields/constructors unchanged. Java erasures now rendered as readable signatures. |
| Evidence-based ABI classification / Java inventory | Raw **861**, model **0**; **37** justified adaptation, **671** proven javac artifacts, **153** unexplained | Regenerable 16-site erasure inventory plus one variance projection; 932 matched class-version changes separate. Audit pinned self-check **0**. |
| Retain legal projected recursive bounds | **861**: class-changed **158**, class-removed **65**, method-added **520**, method-changed **95**, method-removed **23**. Model **0** | Avoid a second captured-bound erasure after graph attribution; useful F-bounds stay generic. Java observer chains through a captured self-bound under -Werror; JAR **24.427s**. |
| Bootstrap exception ancestry metadata | **882**: class-changed **164**, class-removed **65**, method-added **520**, method-changed **110**, method-removed **23**. Model **10 → 0** | Preserve the swapped native header as the actual superclass in @Class. JAR builds **25.350s**; both complete inventories remain 5,549 declarations / 59,324 properties and 28 existing unknowns. |
| Native getter metadata before erasure; first JAR | **892**: class-changed **174**, class-removed **65**, method-added **520**, method-changed **110**, method-removed **23**. Model **10** (extended type), edited native classes **0** | JAR builds **24.193s**. Native getType raw return plus pinned-model TypeInfo, no body change. 28 existing unknown model properties on both sides. |
| Mixed-output native debug publication | Candidate JarAbi / model counts **unavailable** | With the pending native getter adaptation, mixed javac has **0 errors** (**23.906s**); publication exposed a missing source-map assumption for native Array.java. Preserve explicitly registered native Java debug tables; focused native/anonymous debug test green (**6s**). |
| Bottom-type Java refinement returns | Candidate JarAbi / model counts **unavailable** | **26 → 2 javac errors**, both native; attempt **23.264s**. Only incompatible generated override returns are erased; existing Ceylon metadata retained. Source-library and model tests green (**25s**). |
| Inherited generic delegate parameter capture | Candidate JarAbi / model counts **unavailable** | **57 → 26 javac errors** (24 generated / 2 native); attempt **21.524s**. Scoped aliases preserve enclosing and inherited method parameter identities; compile/run regression green. |
| Minimal generated ancestry / variant F-bounds | Candidate JarAbi / model counts **unavailable** | **753 → 57 javac errors** (55 generated / 2 native); mixed javac attempt **20.656s**. Generic Java observer compiles with unchecked warnings fatal and runs; source-library + model comparator focused tests green. |
| Binary-only Ceylon model comparator | Candidate JarAbi / model counts **unavailable**; pinned model self-check **0** | **5,549 declarations, 59,324 properties** per side; 28 explicit unknown properties each, no traversal errors. Five focused tests pass. |

Reports: first `build/task13/{abi-first,model-first}`, current
`build/task13/{abi-bounds-minimal,model-bounds-minimal,abi-audit}`. Counts are
property differences, not counts of classes or methods. Current raw categories:
class-changed **158**, class-removed **65**, method-added **520**,
method-changed **95**, method-removed **23** (total **861**).

**Java-inexpressible generic inheritance, erased: 37 justified properties**:
18 Signature, 3 interface-list, 6 method flag and 10 metadata properties (including
relocated properties when return descriptors change and the two native TypeInfo
properties on the method/bridge). **16 erased sites + 1 self-bound variance
projection** are generated in `docs/design/java-visible-erasures.md` by
`:jvm:auditLanguageAbi --offline`. Existing generated metadata stays unchanged.

**676 javac-version artifact properties**, separately evidenced in `evidence.tsv`:
510 forwarding covariance-bridge properties in interfaces (old version 51 cannot
contain their code bodies; each target existed before), 73 implicit anonymous
final flags, 73 anonymous InnerClasses static flags with identical field/constructor
capture shapes, and 15 properties of three empty synthetic constructor-access
tokens replaced by private constructors/NestHost, plus 5 properties of Array$7, whose mapping-table users become direct ordinal switches on the unchanged private enum. No other artifact waiver.
**932 matched class-file version changes (51.0 → 69.0)** are listed separately in
`class-versions.tsv`; outside the original ABI inventory, they do not reduce 861.

**Remaining 148 unexplained properties / next fixes**:

| Category | Count | Next step |
| --- | ---: | --- |
| Method Signature changes | 91 | Narrow inherited type-parameter aliases to actual capture collisions; compare recursive delegate signatures. |
| Missing local-declaration metadata | 45 | Restore model annotations on Java-source lowered local callable classes. |
| interleave local-class Signature swaps | 4 | Reconcile source traversal/local numbering with the legacy generator. |
| Module dependency metadata | 1 | Preserve explicit common/model descriptor imports, omit synthetic checker imports in bootstrap metadata. |
| Added method flags / metadata | 2 | Inspect remaining unmatched generated method. |
| Removed method flags / parameter metadata / Signature | 5 | Inspect Array.set bridge and recursive companion erasure. |
| **Total** | **148** | Keep all counted until fixed or proven artifacts. |

Applied native adaptations: eight `javax.annotation.Generated` imports changed to
`javax.annotation.processing.Generated`; one raw `ClassInitializerConstructor.getType`
return with its exact missing TypeInfo exported from the pinned loaded model.
Every edit is marked `// Fenix:` and recorded in `IMPORTS.md`; the other **154**
Java files and all **230 Ceylon files** remain byte-identical. No body edits,
reflective-access changes, signature repair, or consumer-runtime switch.
Focused checks: **24 bootstrap/transformer tests**, **42s**; printer suite **48
tests**, **5s** (including a compile/run regression for nested enclosing `this`).
Logs and timing files: `build/task13/`, `jvm/build/language/`.

## Task 10 root fixes

| Root cause | Generic fix | Newly passing cases |
| --- | --- | --- |
| Missing Java SAM descriptor queries | Restore the legacy loader hooks through public javac Elements/Types; retain inherited/substituted types, Object-method filtering, getter names and varargs in the original coercion paths. | **10**: Bug6635, Bug6706, Bug6725, Bug6747, Bug6963, Bug6982, bug7053, bug7073, bug7105, bug7112. |
| Forward local capture-cell types | Extend Object carriers and checked reads to singleton and variable boxes; preserve declaration/allocation order. | **5**: Bug5958, TypeLiteralRuntime, TypeLiterals, CtorBug2223, CtorSingletonCtors. All six affected cases compile; Bug6362 advances to an external harness assertion. |
| Binary language packages treated as bootstrap sources | Use the original separate binary type/value cache outside the checked source packages, avoiding recursive singleton completion. | **4**: SerializableTests' SerializableClass/SerializableLate and StructureTests' SerializableClass/SerializableCycle. |
| Printer-introduced package shadowing | Select discarded-value evaluation through a type-position null cast, retaining effects and exceptions. | **3**: IopArrays, IopArraysNoOpt, IopFields. |

Each root fix has its own commit; all 22 new passes were promoted to must-pass.
Three new execution tests cover capture identity/mutation/order, inherited/generic
SAMs (including getters, varargs and mutable capture), and serializable ordinary/
late state. The existing discarded-expression behavior test now covers shadowing.
Focused corpus runner timings: capture **14.921s**; the complete 235-case tail after
SAM restoration **100.792s**; serialization **8.630s**; discarded expressions
**12.568s**. Initial unchanged-tail confirmation: **93.322s**, 0/235 passes.

## Remaining failure triage

These are report-only groups; all **213** still count as failures in the corpus.

| Group | Cases | Root areas |
| --- | ---: | --- |
| (a) Compiler/runner work | **95** | 34 frontend/model/source-context/diagnostic parity; 23 generic signatures/bridges/erased results; 20 local scope/helper placement/naming/mixed Java inputs; 4 constructor definite assignment; 7 other stock-javac boundaries; 3 generated runtime behavior; 4 transformer exceptions. |
| (b) Missing inputs | **35** | Exact unavailable modules/APIs and their dependent contexts; see the single inventory below. No version/artifact substitutions. |
| (c) Needs a decision | **3** | First-class generic values/type constructors; see Open decisions. |
| (d) Outside this round | **80** | 22 external harness assertions/launchers; 36 invalid/recovery fixtures (including all six satisfies-condition cases); 6 obsolete syntax/API fixtures; 16 runtime metamodel/module-resource/local-registration cases. |

Per-case evidence and unchanged first causes: `build/task10/remaining-triage.tsv`.

## Selected SDK modules (Task 11)

Task 11 is complete and approved. **175 Ceylon files and 11 Java helpers** remain
byte-identical to SDK revision `e19b70e4d747426d7c657440f657937fc362dc73`;
provenance is in `IMPORTS.md`. Descriptors declare **1.3.4-SNAPSHOT** and use the
pinned 1.3.4 language graph/runtime.

The final corpus command freshly rebuilt all seven ordinary JARs: collection,
buffer, file, io, math, numeric and interop.java, **65.595s** total. Their explicit
JARs and dependency closures feed the corpus. Per-module timings and inputs are
`jvm/build/sdk/{inputs.tsv,results.tsv}`. No sibling-checkout reads, SDK test suites
or third-party SDK Java dependencies. Seven existing SDK CLI consumers remain in
the unchanged 125-program acceptance manifest.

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

Continue **Task 13** from the building, model-identical JAR; reduce the 148 unexplained JarAbi properties above, preserving model equality.
The **213 / 2,050** unmet corpus expectations remain triaged above. Keep the
original language API/sources, JDK 25 minimum and three runtime pins until the
planned source-runtime switch. The historical runtime's general-Iterable
Float.min uses Math.max; the maintained acceptance fixture retains its numeric
oracle via the List path. Runtime behavior/carrier changes remain Task 15 decisions.

## Recent

- 2026-12-05: Task 13 Array private-enum switch-map artifact proven at every former use; raw ABI stays 861, unexplained 153 → 148, model zero. Readable Java erasure report regenerated; full test passed 833 cases in 7m53.342s, corpus running.

- 2026-12-05: Task 13 ABI audit preserves raw 861; evidence justifies 37 adaptation properties and 671 javac artifacts, leaving 153 unexplained. Generated 16-site Java erasure inventory plus one projection; pinned audit self-check zero. Full sequential validation is running.

- 2026-12-05: Task 13 legal F-bounds retained after variance projection; Java captured-self-bound observer passes, JAR builds 24.458s, model remains zero differences. JarAbi counts recorded below.

- 2026-12-05: Task 13 swapped-native exception ancestry metadata fixed; complete Ceylon model 10 → 0 differences, JarAbi 892 → 882, JAR builds in 25.350s.

- 2026-12-05: Task 13 first language JAR builds in 24.193s; JarAbi 892 properties (174 class-changed, 65 class-removed, 520 method-added, 110 method-changed, 23 method-removed), model 10 extended-type differences; every edited native class model-identical. Missing native getType metadata derived before its sole return erasure.

- 2026-12-05: Task 13 bottom-type Java override returns normalized without changing Ceylon metadata; 26 → 2 javac errors, both at native ClassInitializerConstructor.getType. Focused source-library/model tests green.

- 2026-12-05: Task 13 inherited-delegate type-parameter capture fixed with scoped Java aliases; mixed-javac errors 57 → 26, focused compile/run regression green; JAR and candidate ABI/model counts still unavailable.

- 2026-12-05: Task 13 minimal generic ancestry/F-bound normalization reduces mixed-javac errors 753 → 57; useful generic Java API observer passes with unchecked warnings fatal. Candidate ABI/model counts unavailable until JAR builds.

- 2026-12-05: Task 13 model-first decision: binary-only ModelAbi comparator, 0 pinned self-differences across 5,549 declarations / 59,324 properties; 28 explicit existing unknown properties, five focused tests green. Candidate JAR still unbuilt.

- 2026-12-05: Task 13 native-erasure prerequisite failed: both loaders have Java-signature fallbacks on Ceylon-annotated native declarations; three pinned-binary counterexamples confirmed. Recorded code paths and stopped without implementation changes.

- 2026-12-05: Task 13 checkpoint: 230 source files typecheck; source/native bootstrap, nested enclosing `this` and bootstrap annotation fixes committed. JAR blocked on 753 mixed-javac errors; ABI categories unmeasured. Sequential checks green: 824 tests, 1,837 corpus must-pass, 125 CLI programs.

- 2026-12-05: Task 12 complete: same-revision bootstrap/swap/API audit and ClassFile ABI tool (936 classes, zero self-differences); 822 tests, 1,837 corpus must-pass and 125 CLI programs green sequentially. Task 13 is next; no language build started.
- 2026-12-05: Task 10 round complete: four generic root fixes, corpus 1,815 → 1,837 (+22), all locked; 817 tests, full corpus and 125 CLI programs green sequentially. Remaining 213 triaged; three generic-value cases deferred for a decision.
- 2026-12-05: Task 11 approved: seven copied SDK modules and seven CLI consumers; original corpus 1,656 → 1,815 (+159), all locked.
- 2026-12-05: Task 9 explicit inputs/descriptors complete; illegal-name annotated import carriers remain a Phase 4 limitation.
