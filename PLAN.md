# Ceylon Fenix: implementation plan

Status: Milestone 1 **closed** after implementation and independent acceptance review on Windows/JDK 25, 2026-10-29. Milestone 2 **closed** after independent acceptance review on Windows/JDK 25, 2026-10-29, including the optional semantic inspection reports. Milestone 3 **closed** after independent acceptance review on Windows/JDK 25, 2026-10-30, including readable Java strings/concatenation; see section 3.7 and [specs/003-jvm-scalar-execution.md](specs/003-jvm-scalar-execution.md). No binary loader has been implemented. [specs/002-typechecker.md](specs/002-typechecker.md) records the implemented source-only semantic boundary. See [README.md](README.md) for currently implemented usage and [IMPORTS.md](IMPORTS.md) for the current imported inventory.

## Goal and scope

Revive Ceylon as Ceylon Fenix: preserve the language and reuse proven compiler logic while removing the obsolete infrastructure that makes Ceylon difficult to adopt and maintain. Make it work with modern toolchains, using JDK 25 as the baseline and ordinary Java classpath/module-path inputs, with Maven/Gradle responsible for assembling dependencies. The eventual compiler must turn Ceylon source into running code.

The first deliverable is a standalone parser for `.ceylon` files, driven by a minimal Gradle build and `cli/parse.java`. Semantic checking and a source-based language-model bootstrap are the next stage. Executable code generation follows separately, with its design driven by frontend and runtime requirements.

Ceylon Fenix will use JARs/class directories rather than `.car` files, perform no automatic remote module resolution, and avoid CMR, JBoss Modules, the legacy distribution/launcher system, and the forked Java compiler. Explicit Gradle build dependencies may be downloaded during build setup; the parser/compiler itself receives local inputs.

Project identity (2026-10-29): the project directory and Gradle root name are `ceylon-fenix`. Project-owned CLI packages, bootstrap resources and build coordinates use `org.eclipse.ceylon.fenix`; imported Ceylon packages retain their original names. This is a revival and modernization effort, preserving language semantics while simplifying its integration with standard tooling.

Rename validation (2026-10-29): a clean offline `clean check :cli:prepareParser --offline --console=plain` build on JDK 25 passed all 60 tests with 0 failures, 0 errors and 0 skipped tests. Both CLI source launchers and the relocated bootstrap resources are covered by the regression suite. The 200 bundled Ceylon sources and manifest retain their original bytes; no old project-name references remain in maintained source/configuration/documentation.

## Initial findings from the legacy source

Legacy source root: `../ceylon-eclipse/`, inspected at commit `060c4faecb`.

| Source | Relevance |
| --- | --- |
| `typechecker/antlr/org/eclipse/ceylon/compiler/typechecker/parser/Ceylon.g` | ANTLR 3 grammar containing lexer/parser behavior and AST construction actions; `compilationUnit` is the source-file parser rule. |
| `typechecker/antlr/Ceylon.nodes` | Definitions used to generate AST classes and traversal support. |
| `typechecker/antlr/org/eclipse/ceylon/compiler/typechecker/treegen/` | Grammars for generating tree, visitor, walker, and validation helpers. |
| `typechecker/src/org/eclipse/ceylon/compiler/typechecker/treegen/` | Java generator driver/helpers. `Generate` currently writes to a relative `gensrc` path; adapt its output handling for Gradle. |
| `typechecker/src/org/eclipse/ceylon/compiler/typechecker/parser/` | Parser/lexer diagnostic support, including `ParseError` and `LexError`. |
| `typechecker/src/org/eclipse/ceylon/compiler/typechecker/tree/` | Handwritten AST infrastructure, including `Node` and `CustomTree`, that works with generated classes. |
| `typechecker/src/org/eclipse/ceylon/compiler/typechecker/TypeChecker.java` | Reference for later semantic phase ordering; not the entry point for the parser-only milestone. |
| `model/`, `common/` | Candidate sources for the small set of shared types required by the AST and, later, semantic analysis. |
| `language/src/`, `language/runtime/`, `language/runtime-js/`, `language/template/` | Candidates for investigating basic-type definitions and later runtime support. Do not import wholesale in the parser milestone. |

The grammar constructs Ceylon AST nodes directly. `Node` imports `Scope`, `Unit`, `Backend`, diagnostic classes, and `PrintVisitor`. Investigation established a working subset of 88 handwritten runtime source files: 72 model/common files and 16 frontend files, plus generation inputs. The chosen design keeps a real, isolated model core in a third `model` subproject and removes loader-specific helpers from `AnnotationTarget`. No language bootstrap is required for parsing. The spec records the exact inventory and a reproduced/fixed nested-interpolation lexer diagnostic bug.

## Milestone 0: establish the project contract

- [x] Write `AGENTS.md` with goals, boundaries, and collaboration/build expectations.
- [x] Write this initial plan with milestones and open design decisions.
- [ ] Record any further user decisions as they arise.

## Milestone 1: extract and run the parser

### 1.1 Inventory the minimum source set

- [x] Trace grammar, handwritten parser support, generated AST, generator helpers, and diagnostics to their required Java types.
- [x] Identify model/common dependencies required at compile time even though semantic analysis will not run.
- [x] Decide which small coherent source subsets to copy and which infrastructure couplings to remove or isolate. Record the rationale; avoid building a parallel collection of fake model classes.
- [x] Copy the required `typechecker` sources and generation inputs into Ceylon Fenix, with source provenance and applicable licenses/notices.
- [x] Keep out unused semantic phases, compiler backends, repository clients, runtime loaders, and distribution tasks. If retained source is staged for later work, explicitly separate it from the parser's compiled source set.

Acceptance: the imported source set and every additional internal/external dependency have an explained role. Ceylon Fenix does not compile against files or artifacts in the legacy checkout.

### 1.2 Establish a minimal Gradle build on JDK 25

- [x] Select and verify a Gradle version that supports running on JDK 25: 9.2.1 was exercised in a scratch build.
- [x] Pin Gradle 9.2.1 with a verified wrapper/checksum in the implementation.
- [x] Create standalone settings/build files with `model`, `typechecker`, and `cli` subprojects and Java compilation targeting the JDK 25 baseline.
- [x] Declare the parser-generator and runtime dependencies explicitly. Initially evaluate the existing ANTLR 3 approach; verify compatibility instead of assuming it.
- [x] Wire generation in dependency order: generate generator parsers, compile generator helpers, generate the Ceylon parser and AST/traversal sources, then compile the parser library.
- [x] Put generated sources under Gradle build directories, with clean rebuilds and task inputs/outputs handled correctly.
- [x] Produce a usable local parser classpath for the CLI. Add a task or documented command to obtain it without manually guessing cache paths.

Acceptance: a clean build regenerates and compiles the necessary sources using JDK 25, with no Ant installation, legacy distribution, old-JDK files, or compiler fork. Build artifacts are ordinary JARs/class directories.

### 1.3 Add a parser entry point and `cli/parse.java`

- [x] Provide a narrow API accepting source text or a local file and returning an AST plus syntax/lexer diagnostics.
- [x] Call the lexer/parser directly and parse the complete file. Do not invoke `TypeChecker.process()` or repository/module-loading setup.
- [x] Create the `cli` subproject and a source-launchable `parse.java` script using the parser API and an explicit local classpath.
- [x] Use UTF-8 input; accept an explicit `.ceylon` file path initially. Multi-file convenience can follow if useful.
- [x] Print a concise parse result and readable diagnostics with source path, line, and column. Define and document coordinate conventions and exit codes.
- [x] Return success only when there are no lexer/parser errors; ANTLR recovery or an AST object alone is not proof of success. Return failure for unreadable files or invalid invocation.
- [x] Document the exact build and Java source-launch commands, including Windows classpath quoting/separators.

Acceptance: the script parses a minimal Ceylon program on JDK 25 and reports malformed input clearly, with only staged local artifacts and a fresh temporary user home. OS-enforced network denial was not exercised; dependency inspection and source inspection establish the narrower runtime boundary.

### 1.4 Demonstrate the boundary with focused tests

- [x] Parse a valid minimal program and inspect meaningful AST structure.
- [x] Parse valid syntax containing unresolved identifiers/imports without attempting semantic checking or remote lookup.
- [x] Exercise lexer errors, parser errors, unexpected trailing input, and diagnostic locations.
- [x] Exercise missing/unreadable input and CLI exit behavior.
- [x] Verify Unicode/UTF-8 input and a clean regeneration/build.
- [x] Verify parser execution with only Ceylon Fenix artifacts, without relying on legacy checkout paths or user Ceylon repositories.
- [x] Record the actual commands and results here or in a short developer README.

Milestone completion means a functioning parser, not a functioning typechecker or executable compiler.

### 1.5 Executed acceptance evidence (2026-10-29)

Environment: Windows 11, Temurin `25.0.4.1+1-LTS`, Gradle `9.2.1`, ANTLR `3.5.2`, JUnit Jupiter `5.14.1`. Plain `java` selected JDK 25 during implementation. The wrapper distribution checksum was fetched from the official `https://services.gradle.org/distributions/gradle-9.2.1-bin.zip.sha256`: `72f44c9f8ebcb1af43838f45ee5c4aa9c5444898b3468ab3f4af7b6076c5bc3f`. No global environment configuration changed.

Commands run from the Ceylon Fenix root:

```powershell
.\gradlew.bat clean check :cli:prepareParser --warning-mode all
pwsh -NoProfile -File scripts/verify-build.ps1
java --class-path "cli/build/parser/lib/*" cli/parse.java examples/hello.ceylon
```

The acceptance script runs and records these additional Gradle commands (logs under `build/acceptance/`):

```powershell
.\gradlew.bat check :cli:prepareParser --offline
.\gradlew.bat :typechecker:compileJava --offline
.\gradlew.bat :cli:dependencies --configuration runtimeClasspath --offline
```

Observed results:

- Clean generation/compilation/tests succeeded. The final restored offline build reports **26 tests passed, zero failures/errors/skips**: 21 API cases and 5 CLI tests (the latter launch multiple actual source-file subprocesses). The last added API case also verifies absolute UTF-16 offsets with supplementary Unicode, CRLF, and multiple interpolations.
- A second offline build reported all 15 actionable tasks up to date. Edits to each of the Ceylon grammar, node definitions, and tree-generator grammar reran the expected generator. The script restored original input bytes after every probe.
- Deliberately broken lexical input in each of those three input kinds failed with exit 1. A truncated node definition also failed with exit 1. Restored inputs rebuilt successfully offline; recovered generator errors cannot be reported as success.
- API checks inspected named function/body/invocation nodes, empty input, unresolved imports/calls, module/import nodes, UTF-8 AST contents, recovered AST failure, lexer-only failure, trailing input, unterminated strings, interpolation ASTs, nested-error positions (LF/CRLF, multiline prefixes/expressions, repeated interpolations), child grammar warnings, immutable diagnostics, deterministic order, and fresh invocation state.
- CLI subprocesses executed the copied source script and four copied JARs from separate temporary directories with fresh `user.home`, `HOME`, and `USERPROFILE`, with ambient classpath/Java option overrides removed. Valid/unresolved/module/Unicode/interpolation/warnings cases exited 0; syntax/lexer cases exited 1 without success output; bad usage, missing paths, directories, and malformed UTF-8 exited 2. Direct command tests exercised exit 3 and escaped invalid-path controls. A separate Windows FileShare.None fixture verified a genuinely sharing-denied file exits 2. No `.ceylon` directory appeared in the temporary home.
- Staged inventory is exactly `cli-0.1.0.jar`, `typechecker-0.1.0.jar`, `model-0.1.0.jar`, `antlr-runtime-3.5.2.jar`. Runtime dependency report contains only frontend -> model and ANTLR runtime. Sync removes an injected obsolete JAR. Generator classes and the source-launch script are absent from runtime project JARs.
- Source/build inspection found no sibling-checkout path in executable build/API/CLI code, and no repository/network/client/file-loading machinery in the imported runtime subset. The only runtime file read is the facade's explicitly supplied UTF-8 path. Imports, module syntax and model values do not initiate loading. The legacy checkout was not modified.
- The documented hello source-launch command succeeded and printed a syntax-only success summary.

Deviations and limitations:

- No architectural or scope deviation and no unresolved blocker. Three projects and the real model subset implement the spec's agreed boundary. No semantic analysis, module resolution, literal normalization, or code generation was added.
- Acceptance exposed two routine implementation issues, both fixed and rechecked: ANTLR 3 may exit 0 after grammar lexer errors (generation now checks its diagnostic output), and Gradle can ignore extra destination files when deciding Sync is up to date (staging now checks its inventory).
- No remaining acceptance failures. Three retained legacy missing-`@Deprecated` warnings and deprecation/unchecked compiler notes remain; unrelated modernization was intentionally avoided. Generator/build Gradle deprecation warnings found during development were fixed.
- Network denial was **not enforced**. Offline Gradle, isolated runtime execution, and inspected dependencies/sources are evidence of independence, not a network-isolation test. Linux/macOS and the full legacy source corpus remain untested.
- The Ceylon Fenix directory has no Git metadata. No commits, releases, publishing, or repository setup were performed.

### 1.6 Optional AST debugging output (user-requested addition, 2026-10-29)

- [x] Evaluate `PrintVisitor` before adding a printer: its indented node kinds and syntax text work with null semantic fields, so reuse it. Added only an optional constructor setting to omit attached diagnostic annotations; existing callers retain their behavior. No new printer or semantic phase was introduced.
- [x] Support `cli/parse.java [--ast] <file.ceylon>` and document it in help, the README, and the spec. Plain invocation and standalone `--help` remain supported.
- [x] Print the syntax/recovered tree on stdout when requested and available. Keep diagnostics on stderr, successful summaries on stdout, and existing exit codes 0/1/2/3. Propagate traversal exceptions as internal failures rather than swallowing them.
- [x] Test actual source-launch output for named declarations, bodies, invocations, arithmetic expressions and literals; also verify malformed-input recovery, grammar-warning separation, flag usage, and missing files. Assert useful output fragments rather than snapshotting an unstable serialization format.

Validation: `.\gradlew.bat check :cli:prepareParser --offline --console=plain` succeeded on JDK 25: **28 tests passed, zero failures/errors/skips** (21 API cases, 7 CLI tests). The documented `java --class-path "cli/build/parser/lib/*" cli/parse.java --ast examples/hello.ceylon` command also succeeded and displayed the declaration, block, invocation, identifier and string-literal hierarchy. No remaining failures or architectural deviations from this explicitly requested scope addition. Earlier platform/network/corpus validation limits still apply.

### 1.7 Parser recovery and interpolation-position corrections (2026-10-29)

Two follow-up regressions were reproduced within Milestone 1 and fixed in Ceylon Fenix:

- `shared void run() { value [a,` leaves a null child in a recovered list. `Walkergen.g` now emits null guards for both named and unnamed child lists. The API retains a traversable recovered tree, and actual source-launch subprocesses with and without `--ast` report syntax errors with exit 1; `--ast` prints the recovered declaration.
- A skipped U+0001 inside an interpolated expression previously shifted later token positions. Replacement segments now derive positions from the original string token, and nested lexer tokens translate their own relative coordinates from the interpolation origin. This preserves exact UTF-16 start/stop offsets and original line/column values even after skipped characters, including trailing skipped characters, LF/CRLF, supplementary Unicode, repeated interpolations, and a skipped root-lexer character before a string. Tests inspect every emitted non-EOF token against its original source position, AST token offsets, and the following parser diagnostic.

Executed with Temurin JDK `25.0.4.1+1-LTS` from the Ceylon Fenix root:

```powershell
.\gradlew.bat check :cli:prepareParser --offline --console=plain
```

Result: **35 tests passed, zero failures/errors/skips** (27 API and 8 CLI tests). The new CLI test runs both ordinary and `--ast` source-file launches in the existing isolated copied distribution. An initial regression-test assertion incorrectly included a whitespace token's starting LF when calculating its column; that assertion was corrected and the full suite rerun successfully. The sandbox initially denied the Gradle wrapper cache lock; the successful command used approved elevated access to the existing cache. No grammar syntax, runtime dependency, semantic behavior, spec contract, or legacy sibling source changed. No remaining failures or architectural blocker were observed.

Independent review also source-launched both exact reported probes with and without `--ast`: all four invocations exited 1, plain mode kept stdout empty, and AST mode printed recovered trees. In the interpolation probe, the illegal character is reported at `1:37` and the following parser error at the correct closing-brace position `1:41` (1-based); AST string-end and operator offsets match the original source.

### 1.8 Closure after independent review (2026-10-29)

Milestone 1 is closed, including the optional AST output and the two follow-up corrections. Independent review reran `check :cli:prepareParser --offline --rerun-tasks --console=plain` on Temurin JDK 25: all 15 actionable tasks executed and all **35 tests passed** (27 API, 8 CLI). A separate probe parsed 186 truncated sources with zero crashes. The original malformed-pattern input exited 1 with and without `--ast`; AST mode retained the recovered tree. The skipped-character interpolation probe reported the parser error at column 41 and retained correct source offsets. No remaining blocker was found within the tested parser scope. Earlier platform, corpus and network-isolation limits still apply.

## Milestone 2: bring up semantic analysis

Design: [specs/002-typechecker.md](specs/002-typechecker.md). Reproducible evidence: [semantic bootstrap probe](specs/experiments/002-semantic-bootstrap/README.md).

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

## Milestone 3: compile and run a scalar JVM application

Specification: [003-jvm-scalar-execution.md](specs/003-jvm-scalar-execution.md). Investigation/source trace: [003 JVM boundary experiments](specs/experiments/003-jvm-boundary/README.md). The bounded scalar application backend is implemented and closed after the independent review in section 3.7.

### 3.1 Investigation and ordering recommendation (2026-10-29)

- [x] Trace Java/Ceylon binary reading, model construction, module visibility and metadata separately from artifact acquisition. Legacy `AbstractModelLoader` contains useful conversion logic but also artifact/module-manager coupling; its javac adapter depends on the compiler fork. A classpath alone still does not populate the Fenix semantic graph.
- [x] Trace scalar lowering and runtime requirements. Legacy Integer operations use Java long arithmetic; scalar interpolation uses Java StringBuilder. Full boxed language classes bring generated language interfaces, reified descriptors and metamodel dependencies. The proposed scalar boundary needs no new runtime source imports.
- [x] Evaluate standard Java source compilation and direct JDK Class-File API emission with small reproducible probes. Both work on the selected JDK. Recommend source emission for this bounded milestone because it provides inspectable output and delegates JVM class construction to javac. The permanent backend remains open.
- [x] Define the positive subset, exclusions, API/CLI, output lifecycle, implementation sequence, edge-case acceptance tests and exact source/dependency boundaries in spec 003.

Recommended order: first execute a closed source-batch application; then specify bounded explicit Java/JDK binary loading and calls; decide reusable Ceylon library ABI/metadata/runtime together before adding separately compiled Ceylon libraries. Binary loading is not a prerequisite for the scalar application: all user declarations already resolve in the source batch and javac resolves the backend's JDK implementation calls. This recommendation neither changes language semantics nor commits Ceylon module identities to JPMS names.

The proposed implementation adds a `jvm` subproject, emits one application class through public `JavaCompiler`, and uses only `java.base` at application runtime. It supports Integer/Boolean/String, top-level scalar functions, initialized locals, assignment, if/while, scalar operators/interpolation and print. Unsupported constructs fail explicitly, including unused code. No external dependencies, object runtime, legacy metadata/ABI claim, automatic execution or stable generated API is included. The implemented CLI staging inventory is now five JARs, including the new project-owned JVM backend; generated applications need none of them.

### 3.2 Executed investigation evidence

Legacy HEAD confirmed as `060c4faecbcf0f334565832354683b4bb1d31e2c`. Selected JDK verified as Temurin `25.0.4.1+1-LTS`; no global environment changes. Fenix still has no `.git` directory.

Executed from Fenix:

```powershell
pwsh -NoProfile -File specs/experiments/003-jvm-boundary/run.ps1 `
  -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

Final script exit 0; all investigation assertions passed:

- The proposed Ceylon calculation/loop/print example passes the existing semantic checker. A **hand-written Java lowering** compiled using public JavaCompiler with empty application classpath/sourcepath, then ran in a separate JDK-only process. Output: `sum of squares: 55`, `true`, `-2`, `-1`. This does not constitute a Ceylon emitter.
- The public JDK Class-File API emitted and parsed a version-69 class; invoking its small arithmetic method returned `42L`. No preview flag or third-party bytecode library. General control flow/debugging was not exercised through this API.
- Public JavacTask/Elements read a fixture generic class, its bound and two overloads from both a class directory and JAR; JDK String resolved in `java.base`. The fixture's throwing static initializer did not execute. No mapping into Ceylon declarations was implemented.
- A synthetic fixture compiled with two **original** legacy annotation definitions retained Ceylon union type text in TypeInfo despite an erased Object return descriptor. Raw classfile reading recovered it without annotation classes on the probe's runtime classpath. This is metadata inspection, not a legacy binary-library compatibility test.
- Actual `typecheck.java` with the fixture JAR on its launcher classpath still rejected the Java package, exit 1 as expected. No semantic dependency loading appeared implicitly.

Only documentation and isolated experiment sources were added/changed; generated files are under ignored `build/experiments/003-jvm-boundary`. The metadata probe reads two legacy sources explicitly as experiment inputs; production has no new sibling dependency. An initial probe compile had an ambiguous Attributes import, corrected before the successful full run. No legacy checkout files were written, no production implementation or build configuration changed, and no chat was created/messaged. The existing 60-test production baseline was not rerun for this documentation/probe-only change. Other platforms, OS network denial, full runtime extraction, JPMS input handling and binary-model adaptation remain unverified.

### 3.3 Implemented boundary and closure

- [x] Implement the bounded spec's original-syntax/typed admission, lowering and source emission.
- [x] Integrate public javac, isolated compiler inputs, output publication and source diagnostic mapping.
- [x] Add the compile API/CLI, staging alias and documented end-to-end example.
- [x] Execute full regressions, isolated compile/run/JAR acceptance and semantic edge cases (observed results below).
- [x] Record implementation mechanics, validation evidence and remaining limitations in README/spec 003.
- [x] Complete independent acceptance review and close Milestone 3 (section 3.7).


### 3.4 Executed implementation acceptance (2026-10-29)

Environment verified by absolute executable: Temurin `25.0.4.1+1-LTS` at `C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang`. Gradle/dependency pins are unchanged: Gradle 9.2.1, ANTLR 3.5.2, JUnit Jupiter 5.14.1. All work was in Fenix; the legacy checkout was read-only reference material. No Git initialization, publication or chat creation/messaging occurred.

Executed from the Fenix root:

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME\bin\java.exe" -version
.\gradlew.bat check :cli:prepareCompiler --offline --console=plain
.\gradlew.bat :jvm:test --tests '*crossPackageAliasesAndEscapedNames' --tests '*divisionByZeroRemainsRuntimeFailure' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*bootstrapAliasesAndSameNamesInDifferentPackages' --tests '*allExcludedFamiliesFailEvenUnused' --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

The full acceptance script executes `.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain`, then the actual source-launch compiler, separate JDK-only class-directory applications, jdeps, standard jar packaging and java -jar. Its latest version chooses a fresh run directory under `build/acceptance-jvm/`; compiled source/maps/classes/JAR and logs stay there. The manual README commands using `build/squares-app` were also executed successfully by the first script run.

Final corrected-source acceptance completed successfully in **4m 16s**, with 24 Gradle tasks executed. The final script evidence is `build/acceptance-jvm/20261029-180937-d77e313e/`.

Observed: **80 tests passed, zero failures/errors/skips**: all previous 60 regressions, 14 JVM API/execution cases and 6 compiler CLI cases. Clean generation/compilation succeeds offline; only the existing imported-source deprecation/unchecked warnings remain. The first full incremental run passed 77 tests before the final three additional acceptance cases were added.

Acceptance evidence includes:

- The exact investigation Ceylon source is now compiled by the real Ceylon emitter. Class-directory and executable JAR launches both exit 0 with `sum of squares: 55`, `true`, `-2`, `-1`. Hello compiles and runs with output `Hello`. jdeps reports only `java.base`.
- Cross-file/package calls, reverse input order, direct/mutual recursion, distinct same-named declarations/scopes, escaped/Unicode/Java-keyword names, scalar type/annotation/constant/print aliases and scalar-only wildcard imports pass.
- Typed locals/parameters/results, mutable assignment, branches, zero/multiple loop iterations, early returns, constant false/true loops and defensive nonvoid epilogues execute correctly.
- Integer max/min, wraparound, minimum negation/division overflow (including nested literal negation), signed division/remainder, high-bit hex/binary, grouping/magnitudes and direct-vs-parenthesized negative minimum are covered. Excess decimal/hex/binary magnitude is CODEGEN before javac. Division by zero compiles and fails only when the separate application runs.
- Dynamic String value equality/inequality, concatenation/grouping, templates, scalar text, left-to-right single evaluation, short circuiting, quotes, multiline verbatim strings, backslashes, controls/NUL, supplementary Unicode and literal backslash-u text pass. Literal size-limit rejection is explicit; two 35000-byte segments concatenate successfully without javac constant folding.
- Unsupported families are checked in unused code, including original destructuring syntax rewritten by LiteralVisitor. Entry and semantic/syntax/lexer failures publish no output. The checker and parser retain their broader existing behavior.
- The actual source-launch CLI runs from copied five-JAR distributions with fresh homes and ambient Java option overrides removed. A deliberately throwing annotation processor on the launcher classpath does not execute. Generated applications run with only their classes.
- Existing outputs and concurrent destinations are preserved; source failures have no artifacts/main class. Injected javac rejection retains source/map/diagnostics in marked staging; emitter and unexpected failures propagate and the CLI returns 3. Corrupt packaged bootstrap also returns 3; I/O and malformed invocation/input return 2. Windows sharing-denied compiler input returns 2.
- Result-list snapshots, repeated invocation isolation, complete staged inventory, diagnostic coordinates/origins, stream separation and timeouts are tested. Public javac/classpath/processor isolation and production source/dependency inspection establish the local boundary; OS network denial was not enforced.

Initial test-only failures exposed invalid fixtures: Ceylon rejects shadowing an enclosing local and requires multiline-string alignment with its opening delimiter. Fixtures were corrected without changing frontend behavior or suppressing tests. The parser's ordinary assignment is a SpecifierStatement; it is admitted only with eager assignment to a resolved mutable local. Final review also made invalid non-function entries report the declaration location and made the acceptance script use fresh paths on reruns.


Additional source-launch package-entry acceptance used copies of the existing package example under build output:

```powershell
New-Item -ItemType Directory -Force build/package-entry-src/demo, build/package-entry-src/helper | Out-Null
Copy-Item examples/packages/run.ceylon build/package-entry-src/demo/run.ceylon
Copy-Item examples/packages/helper/answer.ceylon build/package-entry-src/helper/answer.ceylon
& "$env:JAVA_HOME\bin\java.exe" --class-path "cli/build/parser/lib/*" cli/compile.java --out build/package-entry-app --entry demo::run --source-root build/package-entry-src build/package-entry-src/helper/answer.ceylon build/package-entry-src/demo/run.ceylon
& "$env:JAVA_HOME\bin\java.exe" --class-path build/package-entry-app/classes org.eclipse.ceylon.fenix.generated.Program
```

It compiled successfully with reversed source operands and ran with only application classes, printing 42. A final source inspection identified that unparenthesized nested literal negation could form Java's decrement token. The earlier staged compiler reproduced the generated-Java failure on `print(-(-1)); print(-(-9223372036854775808));` and retained the diagnostic source/map as designed. Unary emission now parenthesizes operands, and the integer execution regression includes both cases. The actual updated source-launch compiler compiled the same probe successfully; an application-only launch printed 1 and -9223372036854775808. The final clean acceptance run passed with that correction.

No approved language semantics, backend, runtime or milestone-scope changes were required. The documented 60000-byte literal-segment limit is the specification's permitted explicit backend-size policy. No other intentional deviations or unresolved implementation failures are recorded. Independent review and closure are still pending; no next milestone work has begun.


### 3.5 Readable generated string literals (2026-10-30)

At the user's request, Java emission now retains printable text as readable source instead of escaping all ASCII as octal and all non-ASCII as Unicode. Standard Java escapes handle quotes, backslashes, newline, carriage return, tab, backspace and form feed. Remaining controls, format/line-separator characters and unpaired surrogates stay escaped. Supplementary Unicode pairs remain readable UTF-8. Every literal backslash is escaped, preserving Java Unicode-preprocessing safety.

Verified on the explicit Temurin JDK 25 with:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat :jvm:test --tests '*squaresAndHello' --tests '*readableStringLiteralsRoundTripThroughJavac' --tests '*stringValuesEscapesTemplatesAndOrder' --tests '*verbatimStrings' --tests '*largeStringExplicitLimitAndNoConcatFolding' :cli:prepareCompiler --offline --console=plain
& "$env:JAVA_HOME\bin\java.exe" --class-path "cli/build/parser/lib/*" cli/compile.java --out build/readable-strings-app-20261030 --entry run examples/jvm/squares.ceylon
& "$env:JAVA_HOME\bin\java.exe" --class-path build/readable-strings-app-20261030/classes org.eclipse.ceylon.fenix.generated.Program
```

All five focused tests passed with no failures/errors/skips. The new round-trip test compiles emitted literals with javac and checks every resulting UTF-16 code unit in a separate process: readable ASCII/Unicode, quotes, controls, one through four backslashes before literal u text, line separators, a format character, unpaired surrogates and a trailing backslash. The existing source-level string/template/verbatim/size-limit regressions also pass. Squares compiled and ran with unchanged output (sum of squares: 55, true, -2, -1); generated Program.java visibly contains readable strings such as "sum of squares: ". The full milestone suite was not rerun for this emission-presentation change; the earlier 80-test acceptance remains historical evidence. Independent review and milestone closure remain pending.


### 3.6 Readable Java concatenation (2026-10-30)

At the user's request, the Java emitter now uses `+` for ordinary String addition and interpolation. Integer expressions retain parentheses; templates retain their initial String operand (including an empty string when needed) so consecutive Integer expressions stringify rather than add. Other empty template literal segments are omitted. Source evaluation order and single evaluation remain unchanged.

A conservative 60000-byte bound on constant text selects the existing StringBuilder form for large concatenations. The bound uses modified UTF-8 bytes and scalar formatting bounds, protecting javac's folded constants and invokedynamic recipe constants even when a template includes a dynamic value. Nested builder fallbacks break folding; their parent may use ordinary `+`. Per-literal admission limits remain unchanged.

Executed with the explicit Temurin 25.0.4.1+1 JDK:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat :jvm:test --tests '*squaresAndHello' --tests '*readableStringLiteralsRoundTripThroughJavac' --tests '*stringValuesEscapesTemplatesAndOrder' --tests '*verbatimStrings' --tests '*largeStringExplicitLimitAndNoConcatFolding' :cli:prepareCompiler --offline --console=plain
& "$env:JAVA_HOME\bin\java.exe" --class-path "cli/build/parser/lib/*" cli/compile.java --out build/plus-strings-app-20261030 --entry run examples/jvm/squares.ceylon
& "$env:JAVA_HOME\bin\java.exe" --class-path build/plus-strings-app-20261030/classes org.eclipse.ceylon.fenix.generated.Program
& "$env:JAVA_HOME\bin\javap.exe" -c -p -classpath build/plus-strings-app-20261030/classes org.eclipse.ceylon.fenix.generated.Program
```

All five focused tests passed with zero failures/errors/skips. They verify readable `+` with no StringBuilder in the ordinary example, numeric grouping and consecutive numeric/Boolean interpolation, side-effect order and short circuiting, escaping/UTF-16 round trips, and size-limit behavior. Large ASCII literal concatenation, a dynamic template with 66000 modified-UTF-8 bytes of Unicode literal text, and a parent concat around a nested fallback all compile and execute correctly. The ordinary Squares source-launch compile/run preserved its four expected output lines; generated Java now contains `"sum of squares: " + b4`, and javap confirms `invokedynamic makeConcatWithConstants`. No new external dependencies or runtime boundary changes. The full milestone suite was not rerun for this focused emitter change; independent review and closure remain pending.

### 3.7 Independent acceptance review and closure (2026-10-30)

No blocking finding within spec 003's scalar application boundary. Milestone 3 is closed, including the readable Java literal and concatenation changes. Production/test/build source was not changed during this review. Maintained review probes and the detailed timing report are in [specs/experiments/003-review/README.md](specs/experiments/003-review/README.md).

Executed with the explicit Temurin JDK 25 installation, from Fenix:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --profile
.\gradlew.bat :cli:test --rerun :jvm:test --rerun :typechecker:test --rerun --parallel --max-workers=3 --offline --console=plain --profile
pwsh -NoProfile -File specs/experiments/003-review/run.ps1 -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

- Clean build: **81 tests passed, zero failures/errors/skips**, all 24 actionable tasks executed, **258.6 seconds**. This includes all previous regressions and the new readable-literal round-trip test. The executed compiler CLI suite verifies isolated source launches, JDK-only application execution, jdeps, ordinary executable JAR packaging, corrupt resources and annotation-processor isolation.
- Reviewed source admission, typed/declaration-identity lowering, integer range/sign/overflow behavior, String value semantics and safe readable concatenation, ordering/short circuiting, flow barriers, source maps, public javac configuration and output publication/failures against the specification.
- Twelve additional independent probes passed: argument ordering, condition reevaluation, else-if returns, discarded scalar calls in void bodies, Boolean singleton types, negative radix literals, empty/adjacent templates, short circuiting, print binding, unsupported unused syntax/imports and unresolved names. Nine programs ran in separate processes with only generated classes. All 200 bootstrap resources still match the legacy originals byte-for-byte.
- Parallel test run: **81 tests passed again**, **130.6 seconds**. All three test tasks executed; 17 compilation/staging prerequisites were up to date. This is separate-worker-JVM parallelism, not evidence of thread-safe shared semantic models.

Validation limits remain: Windows/JDK 25 and the stated scalar subset, no full language/legacy ABI compatibility, no binary dependency loader or complete language runtime, no OS-enforced network denial, and no in-process compiler concurrency guarantee. The legacy checkout remained read-only. Logs and baseline XML/profile evidence are under `build/review-003/` and `build/reports/profile/`; no production fixes were required. Earlier pending-review statements in sections 3.4–3.6 describe their historical state and are superseded by this closure.

### 3.8 Test performance findings and follow-up (2026-10-30)

The four-minute timing is reproduced and explained. Serial Gradle test tasks used **131.08 s CLI**, **97.12 s JVM**, and **15.21 s frontend**; only about 15 s remained for other clean-build work. The 81-test count hides loops: one exclusion test invokes the compiler **47 times** and takes **50.85 s**.

The normal hello check took about **1.2 s when warm**, over **99.9% in constructing/checking the fresh 200-source bootstrap**, versus approximately 0.3–0.4 ms for the rest of the check. A fresh semantic CLI launch takes about **2.5–2.8 s**; source launching itself contributes roughly **0.3 s**. Reading/decoding the 200 resources alone takes about **21–29 ms warm across two runs**, so caching only source text would not remove most of the bootstrap cost. These are local measurements, not guaranteed timings elsewhere.

Measured immediate improvement: project test parallelism reduced test execution from about 243 serial seconds to about 130 seconds (roughly 46%) without changing tests or sharing compiler models. Compilation was up to date in that comparison; this is not a claim of a 2m10s clean build.

Proposed follow-ups, not implemented:

- Return before semantic bootstrap when original-syntax admission already rejects the batch, retaining input validation and ordinary syntax diagnostics. The gate already rejects 36 of the 47 exclusion fixtures, yet `CeylonJvmCompiler` currently still calls the checker before returning.
- Keep all behavioral assertions while moving repetitive pure admission/emission and CLI option/report matrices to their corresponding APIs. Retain meaningful real source-launch/isolation/end-to-end coverage and document any acceptance-strategy change.
- Treat a faster bootstrap representation as separate design work. Do not memoize/share mutable bootstrap ASTs or models; that would violate the existing per-invocation ownership contract. No bootstrap cache or test disabling was introduced here.

The detailed review report records reproducible probes, timing ranges, runner corrections and remaining uncertainties. Only parallel execution has a measured optimized-suite result; the other changes need implementation and before/after validation.

### 3.9 Bounded compiler/test performance follow-up (2026-10-30)

Implementation acceptance completed successfully; independent review is recorded in section 3.10, including a newly reproduced output-publication reliability issue. Milestones 1–3 retain their historical closure. Section 3.8 records the historical pre-change findings; its first two proposed follow-ups are implemented here. Bootstrap representation remains separate design work.

Implementation:

- Expose the checker's existing full batch validation as `CeylonTypechecker.validateSources`, returning the same sorted immutable snapshot without parsing/bootstrap. Ordinary checking calls the same validation and retains its behavior. Compilation preserves its prior null-field → options/output → full source-identity validation precedence before admission; malformed names/packages, reserved bootstrap packages and duplicate labels/package-filenames cannot hide behind unsupported syntax.
- Original-syntax admission now gathers lexer/parser/grammar diagnostics from every source, skips traversal of broken trees and returns early on errors. Diagnostics retain origins, coordinates and deterministic source/line/column order. Early rejection includes syntax/admission diagnostics; later semantic, typed-admission and entry diagnostics are unavailable. Admitted batches still call the real checker once with fresh trees; parser warnings are taken from the checker once. No models/ASTs cross between passes or invocations, and no bootstrap cache was added.
- Add an invocation-local semantic-call seam, alongside the existing emitter/publication seams. Three new JVM tests prove zero checker/emitter/publication calls on unsupported/malformed/mixed batches, complete input/options validation precedence, exact parser diagnostic retention/order, no output/staging, and one real semantic call for admitted input. The copied-distribution corrupt-bootstrap compiler test now also proves unsupported syntax returns exit 1 despite broken resources; admitted input still returns internal exit 3.
- Keep every existing fixture and substantive assertion. All 47 exclusion cases still call the compiler and assert unsupported locations/no artifacts; early cases additionally compare direct syntax admission. Existing direct emitter literal-to-javac round trips and source-level numeric/string/control-flow execution remain. Move repetitive compiler option/input and some entry/codegen cases, plus typechecker option/report ordering/partial-output/error matrices, to real compiled `Command.run` calls in-process. Helpers capture separate streams, pass explicit local fixture paths, and do not mutate cwd/home; typechecker captures strip only the temporary fixture prefix to retain label assertions. Semantic state is rebuilt on each call.
- Keep actual source launches for parse/typecheck/compile, copied JAR distributions/fresh homes, source-root mapping and containment, plain and report modes, success/warnings/source/usage/internal exits, damaged resources, hostile processors, and compile/run/jdeps/JAR execution. No mocks, removed cases, disabled tests or JUnit thread parallelism. Counts rise **81 → 84** solely from the three new JVM tests: 28 CLI, 18 JVM, 38 frontend.
- Document the measured project-parallel test command in README. Build versions/dependencies/global Gradle settings and language/runtime/dependency policy are unchanged. Maintained runtime/build source inspection found no sibling-checkout references; all writes are within Fenix. Copied-distribution execution and offline regeneration verify independence from legacy generated artifacts; OS-enforced read/network denial is not claimed.

Environment: explicit Temurin `25.0.4.1+1-LTS` at `C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang`; Gradle 9.2.1, ANTLR 3.5.2, JUnit 5.14.1 unchanged. Commands run from Fenix with that `JAVA_HOME`:

```powershell
# Identical before/after command; --rerun applies to each test task, not prerequisites.
.\gradlew.bat :cli:test --rerun :jvm:test --rerun :typechecker:test --rerun --parallel --max-workers=3 --offline --console=plain --profile
# Full clean/offline acceptance plus source-launch compile/run/JAR/jdeps/sharing-denied input.
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
# Independent review probes, rerun as implementation regressions; not independent closure.
pwsh -NoProfile -File specs/experiments/003-review/run.ps1 -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

Executed clean acceptance: `scripts/verify-jvm.ps1` exited 0. Its inner `.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain` regenerated/compiled offline and passed **84 tests, zero failures/errors/skips**, all **24 actionable tasks executed**, Gradle-reported **2m59s**. The complete script took **188.96 s**, including subsequent actual source-launch squares/hello, JDK-only execution, executable JAR, `jdeps` = `java.base`, Windows sharing-denied input (exit 2), and runtime dependency inspection. Evidence: `build/acceptance-jvm/20261030-170936-2009a2af/`. This script total includes work beyond Gradle; do not compare it directly with the historical 258.6 s profiled clean-build figure. Historical clean/parallel measurements in sections 3.7–3.8 remain unchanged.

XML test-name comparison against the saved pre-change run found **zero removed tests** and precisely the three new JVM tests. The final helper-path focused rerun passed; the earlier 4 JVM + 17 CLI focused run had passed all cases except that subsequently corrected path assertion. The full clean suite supersedes those intermediate failures.

Comparable forced parallel rerun (the identical profiled command above):

| Measurement | Before | After |
| --- | ---: | ---: |
| Wall time measured around Gradle | 142.16 s | 89.47 s |
| Tests / failures / errors / skips | 81 / 0 / 0 / 0 | 84 / 0 / 0 / 0 |
| Test tasks executed / prerequisites up to date | 3 / 17 | 3 / 17 |
| `:cli:test` profile time | 141.19 s | 88.55 s |
| `:jvm:test` profile time | 127.98 s | 76.72 s |
| `:typechecker:test` profile time | 25.007 s | 24.156 s |
| 47-case exclusion test XML time | 65.193 s | 15.664 s |

Observed total wall-time reduction: **52.69 s (37.1%)**, with three additional tests and no removed tests. Project task times overlap and must not be summed into parallel wall time. The historical 130.6 s parallel result is preserved as an earlier measurement, not substituted for this run's baseline. These are one before/after pair on the same machine/command with local scheduling/JIT/GC variability, not a guaranteed speedup or an isolated attribution to each edit. Compilation/staging was prepared before the after measurement; no compilation or test skipping accounts for the reported test speedup. Profiles: `profile-2026-10-30-18-01-23.html` and `profile-2026-10-30-18-09-58.html` under `build/reports/profile/`.

The review runner exited 0 with **all 12 probes passing**, including nine JDK-only application runs and three failure/no-output probes. It still counted **47 fixtures, 36 rejected by original syntax, 11 remaining**, with 105.0 ms total gate time in its fresh process. Evidence: `build/review-003/run-20261030-171200-efb2a6c8/`. The unchanged timing probe measured rejected compilation at **9.4 ms first, then 0.2/0.1 ms** in an already warmed semantic process, versus the historical 1193–1260 ms. Admitted hello semantic checks still took 1241.7–1491.2 ms warm, almost entirely bootstrap; admitted compiles took 1321.1–1734.4 ms. Fresh source-launch checks took 2806.4–2860.6 ms and precompiled fresh-process checks 2434.2–2449.7 ms. No faster admitted bootstrap or cold semantic-launch claim is made. Reusing these review probes is implementation validation, not independent review of this follow-up.

Evidence is under `build/performance-followup/`, `build/acceptance-jvm/`, `build/review-003/` and Gradle profile output. Initial development runs found two test-only issues (invalid EntryPoint construction outside assertThrows; platform separator changes in the new fixture helper); both were corrected without relaxing assertions or changing compiler behavior.

Remaining limits: Windows/JDK 25 evidence only; separate Gradle worker JVMs establish process isolation, not concurrent compiler API safety. Fresh semantic/bootstrap work still dominates admitted trivial programs. A faster bootstrap representation, binary loading, broader runtime/executable syntax and backend/ABI design are deferred. Early rejection deliberately cannot report later semantic diagnostics.

### 3.10 Independent performance review (2026-10-30)

The bounded performance changes are sound on inspection and regression testing: full batch/option validation precedes early rejection; lexer/parser/grammar diagnostics are collected across the batch; rejected syntax never reaches semantic analysis or publication; admitted input retains fresh bootstrap/model ownership. In-process CLI matrices still call the real commands. Actual isolated source launchers, stream/exit contracts, report modes, corrupt resources, processor isolation, JAR execution and output-race tests remain. No production or test-suite code was changed by this review.

Independently executed the exact forced parallel test command from section 3.9 with explicit Temurin JDK 25: **84 tests, zero failures/errors/skips**, **90.51 s** wall time, three test tasks executed and 17 prerequisites up to date. Profile: `build/reports/profile/profile-2026-10-30-19-03-32.html`; log/time: `build/performance-review/`. CLI/JVM/frontend task times were 89.61/78.45/24.631 s (overlapping). The 47-case exclusion test took 16.028 s. Comparing saved pre-change XML with this run found no removed test names and exactly the three documented additions. Inspection also confirmed retained fixtures/assertions and integration boundaries; name counts alone would not establish that. The new run corroborates the implementation's 89.47 s measurement. The saved 142.16 s before measurement and clean 84-test acceptance logs were inspected, not independently re-executed as pre-change or clean builds during this review.

Two independent probe attempts measured warm syntax rejection at 0.1–0.3 ms after an 8.4–9.7 ms first compile, while admitted warm semantic checks remained about 1.15–1.40 s, almost entirely bootstrap. The gate probe still counted 47 fixtures / 36 syntax rejections / 11 remaining. The performance improvement does not make admitted bootstrap fast.

**Open reliability finding:** the full independent runner did not pass in the workspace. Four of its nine valid compile/run cases failed at `Files.move(stage, output)` with `AccessDeniedException`; a second run outside the sandbox failed three different valid cases at the same operation. The sandbox is therefore not a sufficient explanation. Evidence: `build/review-003/run-20261030-180545-e2848c9b/` and `run-20261030-180633-6bcf998d/`. These failures must not be hidden by the passing Gradle suite or attributed to changed language behavior.

Added a standalone JDK-only reproducer, [PublicationProbe.java](specs/experiments/003-review/PublicationProbe.java), without Fenix classes. In an unsandboxed run, 4/30 directory moves immediately after standard javac failed with access denied; each recovered on the first 50 ms delayed retry (measured 52–56 ms). All 30 plain file-write/move controls succeeded. Evidence: `build/performance-review/publication.log`. This establishes transient publication failures in this environment, not their lock owner, antivirus involvement, platform generality or introduction by this performance change. The final move code predates the performance follow-up.

A controlled rerun of the same twelve independent fixtures, changing only their output parent to a fresh Windows temporary directory on C:, passed all twelve (nine actual application executions and three rejections). Evidence: `build/performance-review/temp-independent.log`, with the output path in `temp-root.txt`. That supports the semantic/execution review but does not clear the workspace publication failure or prove the difference is caused by the drive rather than timing or another environmental factor.

Reproduce from Fenix with the explicit JDK:

```powershell
& 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang\bin\java.exe' specs/experiments/003-review/PublicationProbe.java build/performance-review
```

The probe creates a fresh evidence directory, attempts 30 plain and 30 javac moves, and reports initial failures separately from recovery. Its exit 0 means the experiment completed, not that every initial move succeeded. No broad compiler acceptance or unconditional clean review is claimed from this follow-up.

### 3.11 Proposed next steps

**First, bound and harden output publication.** Keep the existing complete staging directory and no-replacement move. Retry only a transient `AccessDeniedException` from the final move, with a small fixed backoff and a total bounded delay (at most about one second). Do not recompile/recheck sources or retry unrelated I/O. Preserve immediate rejection of existing/concurrently created destinations, never use replacement or assume an atomic move protects against overwrites, preserve interruption, and propagate persistent access denial as an I/O failure/CLI exit 2. Keep staging cleanup and the separate retained-internal-javac-failure contract intact. Do not add global mutable test switches, dependencies or configuration knobs for this narrow fix.

Use an invocation-local publication seam for deterministic tests: transient denial then success; persistent denial bounded by the retry budget; destination appearing between attempts with its bytes preserved; unrelated I/O without retry; interrupted delay; no published partial output or leaked ordinary-failure staging. Retain the existing real output race test. Re-run the full forced suite and all twelve independent workspace probes, and report any remaining intermittent failures rather than retrying the whole suite until green. The JDK-only reproducer is diagnostic evidence, not a deterministic pass/fail test to add to every build. This is a proposed handoff, not an implemented fix.

**Then specify Milestone 4: explicit local Java dependencies and a first static call.** Prepare `specs/004-java-interop.md` after tracing the Java-to-Ceylon model adaptation boundary from the 003 investigation. Candidate acceptance: a caller-built Java `demo.Numbers` with `public static long twice(long n)` supplied as either a JAR or class directory; Ceylon `import demo { Numbers } shared void run() { print(Numbers.twice(21)); }` typechecks, compiles and prints `42` with that dependency explicitly supplied at runtime. This is proposed behavior, not working support.

Start with public static methods with an exact primitive signature subset; resolve real Java declaration/container/supertype requirements rather than inventing fake classes or silently dropping unsupported signatures. Specify separate explicit dependency inputs for semantic analysis and generated javac, with no ambient launcher-classpath visibility, implicit manifest dependency expansion or remote lookup. Define missing/conflicting binary-name diagnostics and the minimum JDK symbol closure. Investigate whether a public JavacTask/Elements reader can supply the required model facts; the earlier reader experiment did not establish Ceylon adaptation. Keep loader, semantic graph and lowering responsibilities separate.

Defer broad Java overload/generic/null/instance-member interoperation, named Ceylon module/version graphs, JPMS mappings, compiled Ceylon metadata/ABI and boxed runtime expansion until their own traced boundary is specified. Unsupported features must fail explicitly. A faster bootstrap remains separate work; the current approximately 90-second forced development suite is sufficient to move toward useful interoperation after publication is reliable.

### 3.12 Bounded output-publication reliability implementation (2026-10-31)

The section 3.11 publication follow-up is **implementation complete and validated; independent review passed in section 3.13**. Sections 3.9–3.11 and the review experiments remain historical evidence. No Java interoperability, bootstrap redesign or next-milestone work is included.

`OutputPublication` isolates only the final complete-staging move. Production uses `Files.move(stage, output)` with no options. After access denial, the fixed delays are **25, 75, 200 and 500 ms**: at most **five move attempts** and **800 ms cumulative requested delay**. No semantic analysis, emission, javac or unrelated I/O is retried. Before each attempt and after each denial, destination checks use `NOFOLLOW_LINKS` so files, directories and symbolic-link entries stop publication. These checks supplement the move's no-overwrite behavior; neither replacement nor atomic-move options are used. Persistent denial propagates as I/O; unrelated I/O propagates immediately. Interrupted delay restores the flag and throws `InterruptedIOException`; an already interrupted thread stops before moving/delaying. The public API, dependencies and configuration remain unchanged. Move/delay seams are package-private and invocation-local, with no global mutable switches.

Eight deterministic helper tests use no real sleeping and cover transient success, exact bounded exhaustion, destination files/directories appearing during delay, destination appearing at the denied move, a race after the existence check, unrelated I/O, interrupted delay and preexisting interruption. Two compiler integration tests verify complete source/map/class artifacts and execution after recovery, one semantic/emitter pass, ordinary-failure cleanup for persistent/unrelated/interrupted/destination failures, and no newly published output. Existing destination-race and retained internal-javac-failure tests remain. The CLI exception-classification test now explicitly checks access denial and interrupted I/O as exit 2 with separate streams/no success message. Helper tests establish retry policy, compiler tests establish cleanup/artifacts, and the real CLI command boundary establishes exit mapping.

Environment: absolute `java.exe -version` verified Temurin **25.0.4.1+1-LTS** at the installation below; Gradle 9.2.1 and dependencies are unchanged. Executed from Fenix:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME\bin\java.exe" -version
.\gradlew.bat :jvm:test --tests '*OutputPublicationTest' --tests '*publication*' --tests '*internalJavacFailure*' :cli:test --tests '*internalExceptionsAreExitThreeAndIoIsExitTwo' --offline --console=plain
.\gradlew.bat :cli:test --rerun :jvm:test --rerun :typechecker:test --rerun --parallel --max-workers=3 --offline --console=plain --profile
pwsh -NoProfile -File specs/experiments/003-review/run.ps1 -JdkHome $env:JAVA_HOME
```

Focused validation passed **12 tests**, zero failures/errors/skips, Gradle-reported **23 s**. The initial sandboxed Gradle launch could not open the existing wrapper-cache lock; the executed tests used approved cache access. This cache-access issue is distinct from the historical final-publication failure and does not identify its cause.

The forced parallel suite passed **94 tests**, zero failures/errors/skips: **28 CLI, 28 JVM, 38 frontend**, **93.923 s** measured wall time (Gradle: **1m33s**). All three test tasks executed and 17 prerequisites were up to date. The count increases from 84 solely through eight helper and two compiler tests; no fixtures, tests or assertions were removed or disabled. No whole-suite retry was used. Evidence: `build/publication-followup/parallel.log`, `parallel-seconds.txt`, `test-totals.csv`; profile `build/reports/profile/profile-2026-10-31-09-44-47.html`.

The independent runner exited **0**, with **all twelve fixtures passing** in its normal workspace output location, including nine compiled/JDK-only application executions and three source rejections. Total runner time: **56.793 s**. Evidence: `build/review-003/run-20261031-084633-2b5580b6/` and `build/publication-followup/independent-runner.log`, `independent-seconds.txt`. No temporary-directory substitution or runner retry was used. Its unchanged gate probe still counted 47 fixtures / 36 original-syntax rejections / 11 remaining. Reusing the independent runner here is implementation validation, not independent review of this fix.

No compiler publication failures remained in these executed validations. This is bounded recovery, not proof that access denial cannot recur: persistent denial still fails with I/O/CLI exit 2. The lock owner remains unknown. Requested backoff totals 800 ms, but OS scheduling and I/O can increase actual elapsed time. Evidence is Windows/JDK 25 only; native symbolic-link creation was not separately exercised by these tests (entry checks use `NOFOLLOW_LINKS`). Ordinary cleanup and retained internal-javac diagnostic staging remain distinct. `PublicationProbe.java` was neither modified nor rerun for acceptance; it intentionally exercises raw JDK moves and may continue to show initial denials. Legacy sources remained read-only. No commits, other chats or next-milestone implementation were created.

### 3.13 Independent publication-fix review (2026-10-31)

Reviewed commit `c564a5b`, its compiler/CLI integration, deterministic tests and specification against the section 3.11 requirements. **No actionable findings.** Retry scope and bounds, destination preservation, interruption, I/O classification, ordinary staging cleanup and retained internal-javac diagnostics are consistent with the intended fix. No production/test/build changes were needed. Existing Milestone 4 working-tree changes were left intact.

Independently executed from Fenix with explicit Temurin `25.0.4.1+1-LTS`:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat :cli:test --rerun :jvm:test --rerun :typechecker:test --rerun :cli:prepareCompiler --parallel --max-workers=3 --offline --console=plain --profile
pwsh -NoProfile -File specs/experiments/003-review/run.ps1 -JdkHome $env:JAVA_HOME
```

The forced suite passed **94 tests, zero failures/errors/skips** (28 CLI, 28 JVM, 38 frontend); Gradle reported **1m 34s**, with all three test tasks executed and 17 prerequisites up to date. Evidence: `build/publication-review/suite.log`, `test-totals.csv`, and `build/reports/profile/profile-2026-10-31-10-52-06.html`.

The independent runner exited **0** with **all twelve fixtures passing** in its normal workspace output location: nine compiled applications executed with only generated classes, and three source rejections produced no output. The gate probe retained 47 fixtures / 36 syntax rejections / 11 remaining. Evidence: `build/publication-review/probes.log` and `build/review-003/run-20261031-095348-71c51a57/`. Neither suite nor runner was retried or redirected to a different drive to obtain success.

No publication failures occurred in this review. This closes the pending review of the bounded recovery fix, not a guarantee against future persistent denial. The lock owner remains unknown. Validation is Windows/JDK 25 only; native symbolic-link creation and other platforms were not exercised. This was an incremental build with forced tests, not clean regeneration. No sibling-checkout access was needed by the review commands; no runtime dependency or source-import boundary changed.

## Decisions intentionally left open

| Question | When to resolve |
| --- | --- |
| How should external Java/Ceylon binary type metadata be loaded from explicitly supplied local artifacts? | Before binary support. Public Java symbol and raw classfile reading are demonstrated; Ceylon adaptation/extraction is not. See the 003 investigation follow-on proposal. |
| How do Ceylon module names/versions map to caller-supplied classpath or JPMS inputs? | Before named/binary modules. Keep semantic identities separate from paths/JPMS; explicit caller graph and conflict rejection are proposed, not implemented. |
| What is the permanent JVM backend and stable binary-library ABI? | After the bounded source-emission milestone, before separately compiled libraries. Spec 003 recommends source emission only for its scalar application boundary. |
| Which boxed language/runtime components should be reused for richer execution? | Before admitting classes, collections, callables, optionals or reification. No full runtime extraction is claimed by the scalar probe. |

Milestones 1 and 2 retain their verified behavior. The open questions above do not block the explicitly bounded spec 003 application backend; they must be resolved before expanding into binary interoperation, a stable ABI or richer runtime support.

## Next action

Independent review of the bounded publication fix is complete in section 3.13: 94 tests and all twelve workspace fixtures passed. The historical publication finding and raw JDK evidence remain in section 3.10. Java interoperability remains deferred in this commit. Use the documented project-parallel test command for development. No other chat was created or contacted.
