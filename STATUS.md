# Status

Updated: 2026-12-04 · Branch: `transformer-backend` (from `d774f553`)

## Current goal

Task 6 round 3 stopped at the native-reference runner-context question below.
Housekeeping is committed: Phase 3's ClassFile model-loader infrastructure was
completed in round 2; D2 has no remaining corpus first failure (its diagnostic
label and header-only prototype remain). Compiler code, corpus batches,
expectations and classification are unchanged. Resume with Java conversion/bridge
failures, D3 receivers and D4 LetExpr after resolving the input scope.
The CLI and `CeylonJvmCompiler` retain the old backend until Task 7.

## Numbers

| Measure | Value |
| --- | --- |
| Full corpus | 1,339 / 2,050 pass; 1,319 compiled / 152 ran |
| Round 2 gain | 1,123 → 1,339 (+216); no earlier pass lost |
| Must-pass | 708 / 708; normal test runs 20 smoke cases across 11 folders plus Task 4's four programs |
| Normal suite | 876 tests: 803 pass / 73 existing old-backend failures; 8m 21s |
| Corpus runtime | 7m 51.438s, eight workers; Gradle 7m 52s |
| Java tree / symbols | 46 / 46 direct factories plus Import, Continue and four visitor factories; 145 named Symtab types |
| Imported compiler files | 147: 92 codegen (48 adapted, 42 unchanged, 2 deleted fork wrappers), 55 supporting (11 adapted/extracted, 44 unchanged); 7 Fenix-owned adapters |
| Copied legacy corpus | 2,164 Ceylon inputs, 1,600 Java references, 116 Java fixtures |
| `ceylon.language` compiled by Fenix | 0; three pinned 1.3.4 runtime JARs remain |
| CLI program comparison | Not measured for either backend; stopped at the first round-3 blocker |

## Fast feedback and verification

`test` now runs a stable 24-case smoke sample in one worker process; the full
`:jvm:corpus` task enforces every must-pass case. AGENTS.md requires both before
merging. Normal suite: **36m 51s → 8m 21s**, within the ten-minute target.

Full corpus before tuning: **11m 45.207s**, four workers. With unchanged compiler
and eight workers: **7m 18.347s**; all 2,050 pass/fail results and first causes
were identical. After round 2 fixes: **7m 51.438s**. Eight workers are now the
default, bounded by available processors. Fresh checked language models and ASTs
remain mandatory per compilation; only worker processes are reused/recycled.

48 expression cases profiled: four workers took 27.882s wall / 105.147s aggregate,
including 77.998s bootstrap (74%); eight took 26.886s wall / 204.832s aggregate,
including 153.407s bootstrap. `prepareLanguageBoxing` mutates language declarations
and types. No model-sharing isolation proof was established, so no graph is reused.

- `test --offline --continue`: **8m 21s**, exits nonzero only for the identical
  baseline 73 failure identities. Typechecker 178/0, JVM 553/49, CLI 145/24
  (tests/failures); no skipped tests or errors. All 24 smoke cases pass.
- `:jvm:corpus --offline`: **BUILD SUCCESSFUL**, Gradle **7m 52s**;
  all 708 must-pass cases pass. The other 711 failures remain measurements.
- Focused source-module visibility/version, JVM native selection, binary metadata,
  Java members/nested classes, automatic modules and source-over-binary execution
  checks pass. Dependencies are not initialized while compiling.

## Round 2 root fixes

Recovered counts group cases by their round-1 first blocker; some need several
fixes. The denominator, corpus source batches and expectations are unchanged.
Every newly passing case is added to must-pass.txt.

| Root cause / generic fix | Baseline cases | Recovered |
| --- | ---: | ---: |
| Package-name IllegalArgumentException: validate unescaped API identities using escaped Ceylon lexer spelling | 27 | 24 |
| User-native vetoes: remove syntactic/model gates, select JVM backends and run original MissingNativeVisitor checks | 53 | 49 |
| Descriptor veto: port ModuleVisitor/ModuleManager phases, longest source module root, visibility, import versions and JDK aliases | 94 | 41 |
| Source/binary package veto: combine siblings and port source declaration precedence over older binaries | 132 | 18 |
| Metadata prefix veto: port AbstractModelLoader, lazy models, parsers and AnnotationLoader over JDK 25 ClassFile mirrors | 72 | 50 |
| Restricted imported-package projection: use original loader with supplied binary/JDK packages and members | 170 | 3 |
| Related D2 / utility-owner restrictions removed by full models | — | 27 / 4 |
| **Total new passes** | | **216** |

All 27 former IllegalArgumentException cases advance. The blanket descriptor,
native, package-conflict and metadata refusals are gone. Genuine missing packages
still receive the original analyzer diagnostic. Explicit Ceylon and Java JARs,
source descriptors and running JDK modules supply models; unavailable named imports
receive `unavailable module: <name>`. There is no repository lookup or user class
loading. Source language model identities and the public API are preserved.
Imported files and adaptations are recorded in IMPORTS.md.

Two obsolete tests asserting valid-program refusals were deleted; another retains
only its invalid-arithmetic diagnostics. Old backend implementation, corpus
expectations and pinned language sources are unchanged.

## Legacy corpus by folder

| Folder | Cases | Compiled | Ran | Passed |
| --- | ---: | ---: | ---: | ---: |
| annotations | 68 | 23 | 0 | 23 |
| expression | 281 | 222 | 13 | 222 |
| interop | 149 | 7 | 0 | 11 |
| issues | 813 | 483 | 58 | 484 |
| metamodel | 25 | 13 | 9 | 10 |
| metamodelDefaultModule | 1 | 1 | 1 | 0 |
| misc | 11 | 10 | 3 | 10 |
| nativecode | 72 | 46 | 40 | 64 |
| quoting | 32 | 26 | 1 | 26 |
| reporting | 6 | 5 | 0 | 5 |
| statement | 196 | 157 | 9 | 157 |
| structure | 392 | 322 | 14 | 323 |
| task4 | 4 | 4 | 4 | 4 |
| **Total** | 2050 | 1319 | 152 | 1339 |

All 2,050 cases produced results. Generated Java, diagnostics and per-case outcomes
are under `jvm/build/corpus/`; summary.md records the top causes and examples.

## Unavailable modules

33 names / 43 first failures. Counts reflect the first missing import per
case, not an exhaustive dependency inventory. These inputs were not fabricated:

- `ceylon.collection` (4)
- `ceylon.file` (1)
- `ceylon.interop.java` (2)
- `ceylon.math` (1)
- `ceylon.numeric` (1)
- `com.ceylon.java8` (1)
- `com.ceylon.java9` (1)
- `com.google.android:android` (1)
- `com.google.code.findbugs:jsr305` (1)
- `com.google.guava:guava` (1)
- `com.google.inject:guice` (1)
- `com.thoughtworks.xstream:xstream` (1)
- `com.vaadin:vaadin-cdi` (1)
- `com.zaxxer:HikariCP` (1)
- `io.reactivex:rxjava` (1)
- `io.vertx.ceylon.core` (1)
- `javax.inject` (1)
- `javax.javaeeapi` (2)
- `javax.servlet` (1)
- `javax.xml.bind:jaxb-api` (1)
- `javax:javaee-api` (1)
- `org.eclipse.ceylon.compiler.java.test.interop.bug4389.a` (1)
- `org.eclipse.ceylon.compiler.java.test.issues.bug17xx.bug1755.mod1` (1)
- `org.eclipse.ceylon.compiler.java.test.issues.bug67xx.dyn:a` (1)
- `org.eclipse.ceylon.compiler.java.test.structure.ee.enabledModule` (2)
- `org.eclipse.ceylon.module-resolver` (1)
- `org.eclipse.ceylon.typechecker` (3)
- `org.hibernate.javax.persistence:hibernate-jpa-2.1-api` (3)
- `org.jboss.modules` (1)
- `org.jboss.xnio.nio` (1)
- `org.netbeans.api:org-netbeans-modules-editor-mimelookup` (1)
- `org.springframework.boot:spring-boot-starter-web` (1)
- `org.springframework:spring-core` (1)

## Remaining and newly exposed failures

| First cause | Cases |
| --- | ---: |
| `typechecker error: illegal reference to native declaration <name>: declaration <name> is not native (mark it or the module native)` | 205 |
| `javac error: compiler.err.cant.resolve.location` | 84 |
| `typechecker error: package not found in imported modules: <name> (define a module and add module import to its module descriptor)` | 56 |
| `Fenix: D4` | 49 |
| `Fenix: D3` | 39 |
| `javac error: compiler.err.prob.found.req` | 31 |
| `javac error: compiler.err.cant.inherit.diff.arg` | 29 |
| `javac error: compiler.err.already.defined` | 17 |
| `runtime failure: java.lang.NullPointerException` | 11 |
| `javac error: compiler.err.not.within.bounds` | 9 |

New first causes after removing the gates include native-reference scope (205),
missing native headers (2), and wrong backend/missing implementation/module native
argument/module backend/header order (one each). Many legacy batches omit their
containing native module; batches were preserved rather than silently annotated.
Other exposed semantic checks include re-exported types (8), nonformal refinement
(6), ambiguous generic inheritance (3), JVM type functions (3), non-imported model
parameter types (2), visibility (3), annotation constraints/illegal/duplicate
annotations (one each), and several ordinary missing declaration, overload, type,
descriptor-location and syntax diagnostics (one each). Duplicate binary inputs
remain correctly rejected (3).

New exception causes: checker NullPointerException (3), checker StackOverflowError
(1), Naming.makeLanguageSerializationValue NullPointerException (4), and codegen
IllegalStateException / IllegalArgumentException at compile (one each).
Existing runtime NPE first failures grew from 6 to 11. D2 has no remaining first
failure; D3/D4 remain 39/49. These are exposed gaps, not changed expectations.

## Open decisions

The 205 native-reference first failures are missing containing-module context,
not evidence that source-loaded language headers need a blanket exemption.
All 205 have an existing enclosing `module.ceylon` marked `native("jvm")`;
none of those descriptors is in the manifest batch. Examples: IndexingAlias
references Java `IntArray`; SpreadOptimization references `Arrays.asList`.
The legacy `LanguageCompiler.loadModuleFromSource` discovers descriptors up the
source path; its AbstractModelLoader loads language declarations from binaries
and maps native-header metadata to JVM implementations. Fenix's checked language
module has no native module restriction, and runtime-owner authentication already
exists. Altering that language-header handling would not fix these Java references.

Restoring descriptor discovery also introduces unavailable explicit inputs:
the issues descriptor imports `ceylon.math` and `ceylon.io` 1.3.4-SNAPSHOT;
interop imports javax.inject/validation/ws.rs/persistence/CDI APIs. Blanket
discovery would affect currently passing cases as well. No imports were dropped,
descriptors fabricated, or user-native checks weakened. Per-case audit is under
ignored `build/round3/native-context.tsv`; baseline is `build/round3/before.tsv`.

Choose how to resume: (1) keep the current batches and native checks and proceed
to the requested javac/D3/D4 work; or (2) restore legacy source context together
with suitable explicit local dependency inputs. No compiler fix or recovered
case is claimed for round 3. Javac groups, D3/D4, package-input work and the CLI
comparison remain unattempted because the session stopped at this blocker.

## Recent

- 2026-12-04: Task 6 round 3 housekeeping: D2 infrastructure marked complete; all 205 native-reference cases omit existing JVM-native module descriptors; stopped for runner/input scope, with corpus batches and compiler unchanged.
- 2026-12-04: Task 6 round 2: fast suite 8m 21s with the same 73 old-backend failures; corpus 1,339/2,050 (+216), 708 guards, fresh models, explicit module/model loading; no prior passes lost.
