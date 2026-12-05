# Status

Updated: 2026-12-05 · Branch: `main`

## Current goal

**Task 13 — build the language JAR** is stopped at the failed metadata-only
prerequisite below. Task 12 is approved. All 230 original language files
still typecheck; the last mixed compilation failed with 753 javac errors and
produced no JAR. No native generic adaptation was made in this audit.
Ordinary consumers still use the three pinned runtime JARs (Task 15 is untouched).
Corpus baseline: **1,837 / 2,050**, all 1,837 locked; 213 failures remain.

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

**Task 13 metadata prerequisite failed (2026-12-05).** The user's chosen native
Java erasure option is conditional on both loaders getting Ceylon type information
from metadata rather than Java `Signature`. That is not universally true.

Confirmed in both ClassFile and pinned runtime reflection mirrors:

- `ClassOrInterfaceImpl<Type>` has `@Ceylon` but no `@SatisfiedTypes`; its
  `ClassOrInterface<Type>` superinterface comes from Java `Signature`.
- `ClassImpl<Type,Arguments>` also lacks `@SatisfiedTypes`, and its `@Class`
  has an empty `extendsType`; generic superclass/interfaces come from `Signature`.
- `CallableConstructorImpl.getType()` is on a Ceylon-annotated class but has no
  `@TypeInfo`; its `ClassModel<Type,?>` return is read from the Java method signature.

Evidence and exact code paths: [Language bootstrap](docs/design/language-bootstrap.md).
`AbstractModelLoader` fallback sites: `setSatisfiedTypes:5397`,
`setExtendedType:4394`, `obtainType:5713`, `applyTypeArguments:5916`;
`setTypeParametersFromAnnotations:5516` also reads Java non-erased bounds.
The pinned runtime loader inherits the same fallbacks through ReflectionModelLoader;
its metamodel exposes the resulting declaration types. A successful pinned-binary
probe checked three classes through both mirror implementations; `javap` confirms
runtime fallback bytecode. Evidence: `build/task13/metadata-audit/`.

Decision needed before resuming: retain Java generic shapes for fallback-dependent
sites and prove each proposed erasure safe, or authorize filling missing metadata
and/or changing the loader fallback before erasure. Current instructions require
metadata unchanged and explicitly say to stop if this prerequisite fails; stopped.
No native/Ceylon source or loader change, post-javac signature repair, new build,
ABI comparison or justified-difference classification was made. Last build remains
**753 errors (301 generated / 452 native)**; all candidate ABI counts remain
**unavailable**. The previously reported native-only control still has 75 errors.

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

Current session: documentation-only metadata audit; the pinned-binary probe
completed successfully (three classes, both mirror paths). No full suites were
rerun: the explicit prerequisite failed and required a stop before adaptation.
The sequential green checks below are from the preceding implementation session.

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

No differences have been excluded or justified. Class-version differences are
outside JarAbi's inventory; no javac-version artifact waiver has been claimed.
Counts against the pinned JAR become available only after successful compilation.

Last measured compiler failures (preceding build; **not ABI differences**):

| javac category | Generated | Native |
| --- | ---: | ---: |
| Method does not override | 127 | 212 |
| Same-erasure name clash | 111 | 212 |
| Missing abstract implementation | 9 | 13 |
| Incompatible return | 10 | 1 |
| Inaccessible declaration | 28 | 0 |
| Incompatible types | 16 | 2 |
| Type argument outside bounds | 0 | 2 |
| Ambiguous overload | 0 | 9 |
| Unresolved symbol | 0 | 1 |
| **Total** | **301** | **452** |

Applied adaptations: eight `javax.annotation.Generated` imports changed to
`javax.annotation.processing.Generated`, each marked `// Fenix:` and recorded
in `IMPORTS.md`. No reflective-access failure or adaptation so far. The other
155 Java files are byte-identical; no Ceylon API/source change.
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

Resume **Task 13** only after resolving the metadata/signature prerequisite in
Open decisions; then resolve mixed-source javac failures and measure the JAR ABI.
The **213 / 2,050** unmet corpus expectations remain triaged above. Keep the
original language API/sources, JDK 25 minimum and three runtime pins until the
planned source-runtime switch. The historical runtime's general-Iterable
Float.min uses Math.max; the maintained acceptance fixture retains its numeric
oracle via the List path. Runtime behavior/carrier changes remain Task 15 decisions.

## Recent

- 2026-12-05: Task 13 native-erasure prerequisite failed: both loaders have Java-signature fallbacks on Ceylon-annotated native declarations; three pinned-binary counterexamples confirmed. Recorded code paths and stopped without implementation changes.

- 2026-12-05: Task 13 checkpoint: 230 source files typecheck; source/native bootstrap, nested enclosing `this` and bootstrap annotation fixes committed. JAR blocked on 753 mixed-javac errors; ABI categories unmeasured. Sequential checks green: 824 tests, 1,837 corpus must-pass, 125 CLI programs.

- 2026-12-05: Task 12 complete: same-revision bootstrap/swap/API audit and ClassFile ABI tool (936 classes, zero self-differences); 822 tests, 1,837 corpus must-pass and 125 CLI programs green sequentially. Task 13 is next; no language build started.
- 2026-12-05: Task 10 round complete: four generic root fixes, corpus 1,815 → 1,837 (+22), all locked; 817 tests, full corpus and 125 CLI programs green sequentially. Remaining 213 triaged; three generic-value cases deferred for a decision.
- 2026-12-05: Task 11 approved: seven copied SDK modules and seven CLI consumers; original corpus 1,656 → 1,815 (+159), all locked.
- 2026-12-05: Task 9 explicit inputs/descriptors complete; illegal-name annotated import carriers remain a Phase 4 limitation.
