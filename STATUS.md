# Status

Updated: 2026-12-04 · Branch: `transformer-backend` (from `d774f553`)

## Current goal

**Task 6 round 2:** frontend/dependency refusals fixed; final verification running.
Round 1 approved. Next rounds include frontend/dependency refusals and D2–D4;
residual Java variance/bridges remain. The CLI and `CeylonJvmCompiler` stay on the
existing backend until Task 7. No manifest expectations or classifications changed.

## Numbers

| Measure | Value |
| --- | --- |
| Java tree factories covered | 46 / 46 direct factories, plus Import, Continue and four visitor-only factories |
| Named Symtab type expressions | 145 |
| Imported compiler files | 133 Java files: 92 codegen (79 top-level + 13 recovery), 41 supporting helpers |
| Codegen files vs. original | 48 adapted, 42 byte-identical, 2 deleted fork wrappers |
| Supporting files vs. original | 9 adapted/extracted, 32 byte-identical; 4 Fenix-owned adapters |
| Deferred entries | D1–D4 in [javac-surface.md](docs/design/javac-surface.md); no D2/D3/D4 implementation changes this round |
| Full suite baseline (Task 5) | 838 tests: 765 pass / 73 fail in 8m 11s |
| Full suite after Task 6 | 1,336 tests: 1,263 pass / 73 fail in 36m 51s; failure count unchanged |
| Round 2 fast suite | 7m 44s; 24/24 smoke cases pass. Worker-cleanup failure corrected and focused rerun green; final full run pending |
| Round 2 latest complete corpus | 1,339 / 2,050 pass (+216), 1,319 compiled / 152 ran; 7m 44.009s, eight workers; no round-1 pass lost |
| Focused compiler tests | 58 pass / 0 fail (47 printer, 5 source-flow/metadata, 6 transformer acceptance) |
| Copied legacy corpus | 2,164 Ceylon inputs, 1,600 Java references, 116 Java fixtures |
| Legacy corpus (excluding Task 4) | 2,046 cases: 1,111 compiled, 91 ran, 1,119 passed |
| All corpus task cases | 2,050 cases: 1,115 compiled, 95 ran, 1,123 passed / 927 failed |
| Corpus change from Task 5 | 635 → 1,123 passes (+488); no original passes lost |
| Must-pass corpus | 492 / 492 in the full corpus; normal test runs 20 smoke cases plus Task 4 |
| `ceylon.language` files compiled by Fenix | 0; pinned 1.3.4 runtime JARs remain |

## Legacy corpus by folder

| Folder | Cases | Compiled | Ran | Passed |
| --- | ---: | ---: | ---: | ---: |
| annotations | 68 | 17 | 0 | 17 |
| expression | 281 | 206 | 13 | 206 |
| interop | 149 | 1 | 0 | 1 |
| issues | 813 | 433 | 51 | 439 |
| metamodel | 25 | 11 | 8 | 9 |
| metamodelDefaultModule | 1 | 1 | 1 | 0 |
| misc | 11 | 8 | 2 | 8 |
| nativecode | 72 | 1 | 0 | 5 |
| quoting | 32 | 18 | 1 | 18 |
| reporting | 6 | 5 | 0 | 5 |
| statement | 196 | 140 | 7 | 140 |
| structure | 392 | 270 | 8 | 271 |
| task4 | 4 | 4 | 4 | 4 |
| **Total** | 2050 | 1115 | 95 | 1123 |

Passes comprise 1,019 compile, 82 run and 22 expected-error-line cases. All 2,050
cases produced results; no timeouts or worker deaths. Generated Java remains in
`jvm/build/corpus/`. The denominator and every case expectation are unchanged.
Round 1 full measurement: **11m 45.207s** (705,207 ms), four workers.
Round 2 unchanged compiler: **7m 18.347s** (438,347 ms), eight workers;
Gradle **7m 47s** including changed test compilation. Every result and first
cause matches round 1, including all 492 must-pass cases. Eight workers are now
the default (bounded by available processors).
Use `.\gradlew.bat :jvm:corpus --offline`; it remains separate from `test`.

Round 2 profiling: 48 expression cases, 41 passes with both 4 and 8 workers.
Four workers: 27.882s wall, 105.147s aggregate, 77.998s bootstrap (74%). Eight:
26.886s wall, 204.832s aggregate, 153.407s bootstrap. Keep fresh models:
`prepareLanguageBoxing` changes language declarations and their types, and the
graph is mutable; no isolation proof justifies sharing it. Smoke tests reuse a worker
process; selected-ID/output options permit focused checks without losing reports.

## Javac fixes and recovered cases

Round 2 frontend fixes (focused checks; full corpus refresh pending):

- Keyword package validation: model/API identities are unescaped; validate their
  escaped Ceylon spelling. All 27 `IllegalArgumentException` cases advance;
  20 pass and join must-pass (now 512). Remaining: five metadata refusals and
  two `javac compiler.err.already.defined` LetExpr cases. Typechecker tests and
  corpus smoke/runner checks pass; the 27-case corpus check took 19.079s.
- Native declarations: remove both wrapper preflight gates; select JVM backends
  on user units and run the original missing-native visitor, accepting bootstrap
  language headers (runtime authentication remains in codegen). 47/53 baseline
  failures now pass, including 36 run cases; must-pass grows to 559. Focused
  checker and transformer compile/run tests pass; the native probe took 25s.
- Source descriptors: port ModuleVisitor and the in-memory ModuleManager; bind
  packages to the longest explicit source module root, respect visibility and
  import versions, and preserve legacy JDK aliases. 35/94 descriptor failures
  pass (including five run cases); must-pass is now 594. Two-module compile/run,
  visibility/version checking, checker and CLI typecheck tests pass. Binary
  module descriptors remain for the compiled-metadata fix. No repository lookup.
- Source/binary packages: remove the package-wide conflict check and attach
  imported binary siblings to the existing source package. Focused Java-input,
  checker and runner tests pass. All 132 former conflict cases advance, with
  five new passes (two run). General Java/model loading is still needed; two
  genuine generated binary collisions remain correctly rejected. Must-pass: 599.
- Binary/JDK models: port AbstractModelLoader, LazyPackage/LazyModule,
  metadata parsers and AnnotationLoader over detached ClassFile mirrors. Resolve
  explicit Ceylon/Java JAR modules and the running JDK; no repository or user
  class loading. Preserve checked language identities and source-over-binary
  precedence from SourceDeclarationVisitor. Latest complete corpus: 1,339 passes
  (+216 total); 109 further guards added, now 708. Twelve transformer/binary
  tests pass. Obsolete valid-program refusal checks were removed, preserving
  invalid arithmetic diagnostics; keyword validation/prototype setup checks fixed.
  Final full suite/corpus rerun follows these integration corrections.

Unavailable explicit module imports found so far (42 cases; full refresh pending):
`ceylon.collection`, `ceylon.file`, `ceylon.interop.java`, `ceylon.math`,
`ceylon.numeric`, `com.ceylon.java8`, `com.ceylon.java9`,
`com.google.android:android`, `com.google.code.findbugs:jsr305`,
`com.google.guava:guava`, `com.google.inject:guice`,
`com.thoughtworks.xstream:xstream`, `com.vaadin:vaadin-cdi`, `com.zaxxer:HikariCP`,
`io.reactivex:rxjava`, `io.vertx.ceylon.core`, `javax:javaee-api`, `javax.inject`,
`javax.javaeeapi`, `javax.servlet`, `javax.xml.bind:jaxb-api`,
`org.eclipse.ceylon.compiler.java.test.interop.bug4389.a`,
`org.eclipse.ceylon.compiler.java.test.issues.bug17xx.bug1755.mod1`,
`org.eclipse.ceylon.compiler.java.test.issues.bug67xx.dyn:a`,
`org.eclipse.ceylon.compiler.java.test.structure.ee.enabledModule`,
`org.eclipse.ceylon.typechecker`,
`org.hibernate.javax.persistence:hibernate-jpa-2.1-api`, `org.jboss.modules`,
`org.jboss.xnio.nio`, `org.netbeans.api:org-netbeans-modules-editor-mimelookup`,
`org.springframework:spring-core`, `org.springframework.boot:spring-boot-starter-web`.

Counts group newly passing cases by their baseline first blocker; some require
several fixes. Interface-header counts include the related `expected` parse errors.

| Root / fix | Recovered |
| --- | ---: |
| Interface superclass slot printed as a source superinterface: follow legacy Pretty | 192 |
| Discarded LetExpr values printed as invalid statements: preserve evaluation and conditional branches | 143 |
| Source language models lack binary boxing/value-type metadata: run legacy boxing rules and recognize scalar value types | 76 |
| Private static blank final fields assigned in success/recovery paths: retain order, relax Java final | 51 |
| Keyword package names left raw in units/binary keys/entries: reuse legacy quoting | 18 |
| Ceylon unchecked throws rejected by Java flow: body handlers rethrow the original throwable | 7 |
| `super` used as a value: print `this` while retaining super dispatch/delegation | 1 |
| **Total new baseline passes** | **488** |

Validation also found missing helper `@Ignore` metadata. Matching legacy metadata
suppression restored one earlier must-pass case and recovered five metamodel cases
(already included above). A plain-Java dependency regression verifies `@noanno` stays
annotation-free. Rules are in [transformer-backend.md](docs/design/transformer-backend.md).

All targeted javac first causes are now zero except `prob.found.req` (**88 → 31**);
`cant.deref` also fell **21 → 0**. Remaining conversions involve generic variance,
sequence narrowing and bridges; other newly exposed Java/model/runtime gaps remain.

## Top 10 first failure causes

| Cause | Cases |
| --- | ---: |
| `typechecker error: package not found in imported modules: <name> (package must be present in supplied sources or explicitly supplied supported Java dependencies)` | 170 |
| `typechecker error: Source/binary package conflict: <name> in <source>` | 132 |
| `typechecker error: Module and package descriptors are not supported in source batches` | 94 |
| `javac error: compiler.err.cant.resolve.location` | 70 |
| `typechecker error: Unsupported compiled Ceylon metadata marker Lorg/eclipse/ceylon/compiler/java/metadata/Ignore; in <source>` | 56 |
| `typechecker error: User native declarations are not supported` | 53 |
| `Fenix: D2` | 50 |
| `Fenix: D4` | 46 |
| `Fenix: D3` | 37 |
| `javac error: compiler.err.prob.found.req` | 31 |

Newly surfaced Java causes: typed `.this`, generic Throwable, escaped anonymous
LetExpr helper result type, and helper receiver before constructor delegation
(one case each; the last two are D4 manifestations). New later-stage refusals:
utility-owner shape (8) and `Transient` metadata (1). Runtime resolution errors (2),
nonzero assertion exits (4), and one unmet expected-diagnostic case are now visible;
existing runtime NPE failures grew from 1 to 6. Existing frontend exception kinds
now include a compile-frame anchor; classification code is unchanged.
D2/D3/D4 first causes: 50 / 37 / 46; D1: 0. No cases were excluded.

Full suite: `.\gradlew.bat test --offline --continue` exits nonzero for the
baseline 73 failures: typechecker **174/0** (up-to-date), JVM **968/49**, CLI **121/24**.
All 492 must-pass cases and all 58 focused compiler tests are green. **36m 51s
exceeds the ten-minute note threshold**; the isolated normal-suite corpus guards
accounted for 29m 19.895s. No tests were removed or reclassified.

## What works today

`TransformerJvmCompiler` runs checked models, legacy preparation, Java trees,
LetExpr/source normalization, stock javac and publication against the three pinned
runtime JARs. Scalar boxing, source headers, discarded values and unchecked throws
now cover substantially more real programs. Runtime metamodel/dependency coverage
remains incomplete. The old backend and public language API/sources are unchanged.

## Open decisions

None.

## Recent

- 2026-12-04: Fast suite measured 7m 44s; smoke cleanup corrected and focused rerun green. Full corpus 11m 45s → 7m 18s with eight workers; all 2,050 case results/causes identical, 492 must-pass green; fresh models retained.
- 2026-12-04: Task 6 javac round committed: corpus 1,123/2,050 (+488), 492/492 guards and 58 focused tests green; full 1,263/73 in 36m 51s (baseline failure count); no exclusions or API changes.
- 2026-12-04: Task 5 measured 635/2,050 corpus passes; full suite 765/73 in 8m 11s; review approved.
