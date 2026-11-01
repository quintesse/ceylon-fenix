# Milestone 02 Typechecker

Historical record moved from PLAN.md on 2026-11-01. Section numbers and
evidence are preserved; only relative Markdown link destinations were adjusted.
Statements about pending work describe their recorded time and may be superseded
by later entries. Use [current PLAN](../../PLAN.md) for current status and next work.
Commands and inline file/evidence paths remain relative to the project root.
Old references such as “PLAN §8.7” refer to these original numbered sections;
use the [history index](README.md) to locate another milestone.

## Milestone 2: bring up semantic analysis

Design: [specs/002-typechecker.md](../../specs/002-typechecker.md). Reproducible evidence: [semantic bootstrap probe](../../specs/experiments/002-semantic-bootstrap/README.md).

### 2.1 Investigation completed (2026-10-29)

- [x] Trace the semantic visitors and phase ordering to a repository-independent boundary: 25 additional legacy Java files and one small extracted naming helper compile against the existing model/frontend/ANTLR runtime.
- [x] Exercise source-based bootstrapping and inventory basic-type assumptions. The original model already represents `Nothing`, union/intersection types, and the language-module cache; no primitive stubs are needed.
- [x] Compare coherent language source subsets. The chosen 200 unchanged files cover `ceylon.language` and its three metamodel packages. Removing serialization and internal implementations together succeeds; removing metamodel declarations breaks annotation typing.
- [x] Run the entire bootstrap semantic pipeline, including flow, before user source analysis. The selected sources produce zero errors in the JDK 25 probe.
- [x] Demonstrate valid functions, calls, arithmetic, interpolation, optional narrowing, tuples, generics and cross-file package imports; diagnose unknown names, type mismatches, missing returns and unassigned locals. Reversing user-file order preserves results.
- [x] Settle the first input boundary: explicitly supplied source units with explicit package identities, in the existing default-module model. No discovery or artifact resolution. Binary loading and named-module mapping require a separate design before implementation.
- [x] Compare a hand-built bootstrap model with source bootstrap by inspecting the required model and language declarations. Use the validated original sources: manually rebuilding generic signatures, variance, supertypes, numeric protocols and annotation constraints adds avoidable semantic risk without a demonstrated need. A hand-built alternative was not implemented.

### 2.2 Implementation completed (2026-10-29)

- [x] Import the specified real analyzer/helper sources, retaining provenance and keeping repository/backend infrastructure out.
- [x] Embed the exact 200-file bootstrap as frontend JAR resources with a deterministic manifest, initialize a fresh model per invocation and fail clearly on bootstrap corruption.
- [x] Add the source-batch semantic API, full phase ordering, structured diagnostics, explicit unsupported-input checks and invocation isolation.
- [x] Add `cli/typecheck.java` and document single-file and explicit multi-file/package usage; keep the existing parser syntax-only.
- [x] Implement semantic, bootstrap-failure, source-boundary and isolated CLI acceptance tests; retain all parser regressions.
- [x] Verify clean/offline builds on JDK 25.
- [x] Perform independent acceptance review and close Milestone 2 within its source-only semantic scope (section 2.6).

Acceptance: the source-only semantic boundary defined by spec 002 checks a documented subset using its packaged, validated language model, without `.car` artifacts, CMR, JBoss Modules, remote discovery or the legacy checkout. This proves typechecking, not runtime execution or Java interoperation. The probe is not the implementation.

### 2.3 Dependency loading remains a separate investigation

Before accepting external JAR/class-directory/module-path inputs, design how Java declarations and Ceylon type metadata become model declarations, how caller-provided artifacts are indexed, and how module identities/conflicts are represented. Maven/Gradle/the caller acquire artifacts; the compiler does not discover/download them. A launcher classpath is not itself a semantic symbol loader. Spec 002 does not freeze Ceylon module identities into JPMS identities or introduce a new repository format.

### 2.4 Executed implementation acceptance (2026-10-29)

Environment: Windows, Temurin JDK `25.0.4.1+1-LTS`, pinned Gradle `9.2.1`, ANTLR `3.5.2`, JUnit `5.14.1`. Implementation followed spec 002's four stages: imported/compiled analyzers with the dependency report first; then validated the bundled bootstrap; then tested the source-batch API before adding the CLI; finally ran clean/full acceptance and updated documentation. Runtime dependencies remain frontend -> model + ANTLR runtime. No backend, binary loader, or new project was added.

Commands executed from the Ceylon Fenix root:

```powershell
.\gradlew.bat :typechecker:compileJava :cli:dependencies --configuration runtimeClasspath --offline --console=plain
.\gradlew.bat :typechecker:test --tests '*BootstrapTest' --offline --console=plain
.\gradlew.bat :typechecker:test --offline --console=plain
.\gradlew.bat check :cli:prepareParser --offline --console=plain
pwsh -NoProfile -File scripts/verify-build.ps1
java --class-path "cli/build/parser/lib/*" cli/typecheck.java examples/hello.ceylon
java --class-path "cli/build/parser/lib/*" cli/typecheck.java --source-root examples/packages examples/packages/run.ceylon examples/packages/helper/answer.ceylon
java --class-path "cli/build/parser/lib/*" cli/parse.java examples/hello.ceylon
```

Observed final results:

- **51 tests passed, zero failures/errors/skips**: all previous 27 parser API and 8 parser CLI cases, plus 2 bootstrap cases, 8 semantic API cases, 1 naming-helper case, and 5 semantic CLI cases. Individual cases exercise multiple fixtures and real source-launch subprocesses. HTML/XML reports are under `typechecker/build/reports/tests/test`, `cli/build/reports/tests/test`, and their `build/test-results/test` directories.
- The acceptance script's clean build regenerated all sources and executed all 19 actionable tasks successfully. The following offline build had all 16 tasks up to date. Modified generator inputs regenerated the expected outputs; deliberately broken parser, node, and tree-generator inputs failed (exit 1), including truncated node syntax. Restored inputs built/staged offline successfully; injected obsolete JAR was removed. Full logs are under `build/acceptance/`.
- Bootstrap passed validation, literals/declarations, types, refinement, expressions, and flow with no errors. Tests assert the 200-unit package inventory (126/7/32/35), actual fundamental declarations, Integer/Object subtyping, String/Integer distinctness, and Nothing's bottom-type behavior. Inspection verified all 200 resource files are byte-identical to the original selected sources and the manifest exactly matches the investigation inventory. Manifest SHA-256: `f41cfba2e5fa00e409acbbe604330fce484180b7b34a48108e06f04c137b9632`.
- API tests inspect typed arithmetic, string-template and tuple AST nodes; accept calls, optionals/narrowing, generic classes and explicit cross-package references; reverse source order and compare deterministic results. Negative cases cover assignment/return/argument types, argument arity, duplicate declarations, unknown names, missing packages (including Java), missing return paths and unassigned locals, with representative diagnostic codes and Unicode/multiline positions. A parser-valid bad escape fails semantic literal validation while the caller's parser tree stays untouched.
- Syntax/unsupported preflight rejects the entire batch before bootstrap or semantic cascades, including recovered/null-child syntax, module/package descriptors, native/backend annotations and dynamic constructs. Ordinary `native` function names and strings/comments remain accepted. Invalid/duplicate/reserved API identities fail; keyword validation uses the actual lexer with a delimiter to avoid its bare-EOF keyword classification edge case. Grammar warnings retain their origin and are not duplicated.
- Repeated checks own separate ASTs and models; earlier declarations are unavailable to later checks. Input/result lists are snapshots. TypeCache thread-local state is restored after success, semantic errors, damaged bootstrap and an injected Java visitor exception. All orchestrated visitors/collectors and nested imported visitors propagate unexpected exceptions. No global model cache/default-cache mutation was added.
- Isolated actual source launches use copied scripts and exactly four copied JARs with fresh user homes and ambient Java classpath/options removed. The frontend JAR has all 200 bootstrap sources and the manifest. Valid/cross-package inputs exit 0; semantic/syntax/unsupported errors exit 1; usage/missing/directory/JAR/invalid UTF-8/duplicate/invalid-package/root-containment inputs exit 2; a JAR missing `Integer.ceylon` exits 3. Error cases omit stdout success summaries. Warning success preserves stderr/stdout separation. Both parser and typechecker commands returned 2 for a Windows `FileShare.None` sharing-denied file. No user `.ceylon` repository appeared.
- Both documented typechecker example commands exited 0, as did the syntax-only hello command. Runtime dependency reports still contain only model and ANTLR runtime. Production-source/build inspection found no legacy checkout path, CMR/JBoss client, module-loader orchestration or network API reference. Legacy source checkout was not modified; its pre-existing untracked `PROJECT_OVERVIEW.md` remains.

Corrections and validation limits:

- Early test development exposed a test assumption about `shared` (an annotation identifier, not a keyword) and the real ANTLR bare-EOF keyword edge case. Corrected the test to `if` and supplied a lexer delimiter during package validation; the final clean suite passes. Nested legacy visitors were adapted to propagate Java exceptions, preserving TreeUtil's intentional error-search sentinel.
- Gradle's cache lock initially failed under workspace sandboxing; successful builds used approved elevated access to the existing cache. No global environment settings changed.
- Independent acceptance review was pending when these implementation results were recorded; the subsequent review and closure are documented in section 2.6. These results describe implementation acceptance. OS-level network denial, Linux/macOS, full legacy-language conformance, concurrency guarantees, Java/Ceylon binary interoperation, runtime execution and code generation were not tested or implemented. Offline execution and inspected dependencies establish a narrower boundary than network isolation. No Git repository exists in the Ceylon Fenix directory, and no commit was made.

### 2.5 Optional semantic inspection output (user-requested addition, 2026-10-29)

- [x] Inspect `PrintVisitor` and reuse it unchanged for `typecheck.java --ast`, suppressing attached diagnostics and propagating traversal exceptions. Its existing semantic fields display expression/inferred types, declarations/references, generic arguments, parameter bindings and refinements.
- [x] Add `--types` as a small CLI visitor over actual declaration models, using existing model type formatting and original AST declaration syntax for inferred markers. Report values/functions/classes/interfaces/type aliases with source-order nesting, generic variance/defaults, multiple parameter lists and defaulted/variadic markers. Parameters remain inside signatures; synthetic narrowing/anonymous/imported/bootstrap declarations have no standalone rows.
- [x] Keep plain summaries, source-root semantics, diagnostics and exit codes unchanged. Both flags replace the summary, identify each sorted user file, and may precede or follow `--source-root`. Repeated/combined output flags return 2. Completed source-error results show `incomplete: source errors`; preflight rejection yields syntax-only ASTs or explicit semantic-unavailable text. Null ASTs/models/types and unknown types are explicit. Buffer report output and propagate printing failures as internal errors.
- [x] Update help, README and spec 002 with usage, error behavior and deliberate compact-format limits. Changes are confined to CLI output/reporting, tests and documentation; no semantic pipeline, model, parser, bootstrap, generator or dependency changes.

Executed on the same Windows/Temurin JDK 25 environment, from the Ceylon Fenix root:

```powershell
.\gradlew.bat :cli:prepareParser --offline --console=plain
.\gradlew.bat :cli:test --tests '*TypecheckCommandTest' --offline --console=plain
.\gradlew.bat check :cli:prepareParser --offline --console=plain
.\gradlew.bat :typechecker:test --rerun --offline --console=plain
java --class-path "cli/build/parser/lib/*" cli/typecheck.java --ast examples/hello.ceylon
java --class-path "cli/build/parser/lib/*" cli/typecheck.java --source-root examples/packages --types examples/packages/run.ceylon examples/packages/helper/answer.ceylon
```

Final result: **60 tests passed, zero failures/errors/skips**: 27 parser API, 8 parser CLI, 2 bootstrap, 8 semantic API, 1 naming-helper, 11 typechecker CLI, and 3 focused reporting cases. Full `check` recompiled/staged the CLI and executed all CLI/report tests; unchanged frontend tests initially reported up to date, then were explicitly rerun with `:typechecker:test --rerun` (all 38 passed). Both documented inspection examples exited 0 and omitted the plain success summary. Reports remain under the existing CLI/frontend HTML/XML test directories.

Actual copied-distribution source launches exercise both flags with fresh user homes: inferred and explicit values/functions, nested members/locals, generic classes/functions, interfaces and aliases, multiple parameter lists, defaulted/variadic markers, AST expression types/resolved references/type arguments/argument bindings/refinement, sorted cross-package inputs, flags on either side of source-root, source errors/unknown types, recovered and unsupported syntax, warning/error stderr separation, conflicts/repeats, and unchanged plain output. Both flags preserve input failure exit 2 and damaged-bootstrap exit 3 without report output. Direct report tests inject absent ASTs, missing models/types and Java traversal exceptions. Existing parser/semantic cases remain passing.

One initial assertion expected the AST binding text `identity.item`; inspection showed that the existing printer correctly retains its generic qualifier as `identity<T>.item`. Corrected that assertion and reran the full suite; no printer adaptation was needed. A probe of top-level inferred declarations retained the checker's existing errors and correctly showed partial inferred types with exit 1; no language behavior was relaxed.

Deliberate report limits: no complete Ceylon declaration serialization, annotation/modifier output, generic constraint clauses, full inheritance clauses, standalone setter/constructor rows or default-expression bodies. Variadic `name*`/`name+` markers accompany the actual sequence type. Class parameter signatures remain visible. Unknown/unavailable information is never replaced with `Anything`; failed inference is explicitly labeled. Independent milestone review is recorded in section 2.6; the platform/network/conformance limitations in section 2.4 remain unchanged. No clean-regeneration/network-isolation claim is added by this output-only change.

### 2.6 Independent acceptance review and closure (2026-10-29)

Milestone 2 is closed for the specified source-only semantic boundary, including `--ast` and `--types`. No blocking finding was identified in this review. No implementation code was changed during the review.

Validation baseline: the immediately preceding Ceylon Fenix rename verification ran `clean check :cli:prepareParser --offline --console=plain` on Temurin JDK 25. All 19 actionable tasks executed; all **60 tests passed**, with zero failures/errors/skips across seven suites. The review inspected those test results and the implementation without rerunning the unchanged full suite.

Independent checks performed beyond that baseline:

- Reviewed orchestration against the legacy phase ordering and spec 002: complete bootstrap before the user graph, batch-wide phase barriers, fresh invocation-owned models/ASTs, cache-state restoration, literal normalization, and propagation of Java visitor failures.
- Reviewed source identity validation, package/source-root mapping, unsupported-feature checks, structured diagnostics and report behavior. Checked the existing isolated-distribution, corrupt-bootstrap, repeated-invocation and injected-failure tests for substantive assertions.
- Compared the manifest with the investigated inventory and all 200 bundled source files byte-for-byte against the legacy language sources. Reviewed the narrow imported analyzer/TreeUtil adaptations and confirmed they match the documented changes.
- Inspected runtime dependency declarations and production sources: the frontend still depends only on the model and ANTLR runtime, and no CMR/JBoss/repository manager, legacy module-loader orchestration or network API reference was found in the maintained runtime source set.
- Executed 12 additional API probes. Native annotation aliases (header and backend implementation) and an escaped native annotation were rejected. Missing types, circular aliases, circular inheritance, duplicate classes, unknown member access, invalid string escapes and malformed dynamic-interface input produced diagnostics without Java exceptions. An aliased ordinary annotation and an empty source unit were accepted. Native forms requiring declaration-phase resolution stopped before subsequent semantic phases.
- Independently source-launched both documented report modes from the rebuilt four-JAR distribution. `--types` correctly listed the explicit cross-package user declarations; `--ast` showed the hello program's resolved `print` reference, argument binding and String expression type. Both invocations exited 0 and omitted the plain success summary.

The review establishes the implemented scope, not full language conformance or executable output. OS-enforced network denial, Linux/macOS, concurrency, Java/Ceylon binary loading and backend/runtime execution remain outside the verified boundary. Additional API probes were temporary review tooling, not production changes or additions to the 60-test suite.


## Historical README validation notes

Relocated from README.md on 2026-11-01; counts and review-pending statements
are historical. The numbered records above contain subsequent reviews.

Validation commands and observed results are recorded in [PLAN.md](../../PLAN.md), sections 2.4–2.5. Tests cover packaged bootstrap corruption, type models, batch ordering/isolation, semantic errors, and copied-distribution source launches, alongside every parser regression. Windows/JDK 25 is the exercised platform; offline execution and source/dependency inspection do not imply OS-enforced network isolation. Independent acceptance review remains a separate closure step.
