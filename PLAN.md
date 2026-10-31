# Ceylon Fenix: implementation plan

Status: Milestone 1 **closed** after implementation and independent acceptance review on Windows/JDK 25, 2026-10-29. Milestone 2 **closed** after independent acceptance review on Windows/JDK 25, 2026-10-29, including the optional semantic inspection reports. Milestone 3 **closed** after independent acceptance review on Windows/JDK 25, 2026-10-30, including readable Java strings/concatenation; see section 3.7 and [specs/003-jvm-scalar-execution.md](specs/003-jvm-scalar-execution.md). Bounded explicit Java binary loading is implemented under spec 004; general Java/Ceylon binary loading remains outside scope. [specs/002-typechecker.md](specs/002-typechecker.md) records the implemented source-only semantic boundary. See [README.md](README.md) for currently implemented usage and [IMPORTS.md](IMPORTS.md) for the current imported inventory.

Milestone 4 production implementation is complete for the bounded Java utility-call contract in [specs/004-java-interop.md](specs/004-java-interop.md), with initial implementation acceptance recorded in section 4.3, the two original review corrections in section 4.4, generated-Java type-capture isolation in section 4.5, and package-prefix owner lookup in section 4.6. Milestone 4 is closed after independent review of all corrections; see section 4.7. Publication fix `c564a5b` passed independent review after the implementation instructions were generated; its review evidence is recorded in section 3.13. That completed review is separate from the Milestone 4 review.

Milestone 5 is **closed after independent review** for spec 005: String parameters and void results on the existing explicit Java utility boundary. Independent clean offline validation passed 178 tests, 190 copied-distribution acceptance processes and 11 supplementary review processes (section 5.4). Milestones 1–4 remain closed.

Current status: Milestones 1–8 are closed after independent review (M6: §6.3;
M7: §7.5; M8: §8.7). The initial Milestone 8 investigation proposed bounded String
predicates; that proposal remains **parked, not approved**. The comprehensive
language-library reuse investigation is now complete: see §8.5 and the
[evidence-backed report](specs/language-library-reuse-report.md). It recommends
staged complete JVM library reuse and a source-driven mixed Java/Ceylon build.
Legacy ABI reuse is an implementation option for minimizing source adaptations,
not a binary-compatibility goal. M8 implements bounded source classes,
formal interfaces and immutable properties, a compiler prerequisite rather than
a claim of a working library runtime. The user approved bounded spec 008 reference-object implementation on 2026-10-31;
implementation, validation and independent review are complete. M8 is closed within spec 008; see §8.7.
Later runtime architecture decisions remain unapproved; M1–7 evidence and the earlier String probes remain.

## Goal and scope

Preservation priority clarified by the user on 2026-10-31: retain as much original
`ceylon.language` code as possible. Keep its Ceylon-facing public API and observable contract
unchanged; any exception needs an exceptionally strong justification and explicit
user confirmation before implementation. Aim to retain `.ceylon` files byte-for-byte.
Native code may require more adaptation, but should remain as close to upstream as
practical. Prefer compiler capability work over library rewrites, and use successful
execution of original implementations as evidence of compiler progress. Track source
differences and their justification alongside behavioral acceptance. This clarifies
the final goal; it does not approve M8, runtime architecture or production changes.
The user further clarified that this API preservation rule applies only to
`ceylon.language`: compiler APIs, including public compiler interfaces, may change
freely. Binary compatibility is not a goal. Aim for 100% Ceylon language and library
source compatibility; current milestone subsets are temporary and do not establish
that result. Legacy calling conventions may be reused to reduce native-source
changes, but are not mandatory compatibility constraints.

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

Historical handoff: the publication proposal below was implemented in section 3.12; its independent review passed in section 3.13. The subsequent Milestone 4 specification request is completed by section 4 below. The original proposals and evidence are preserved here.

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

**Passed.** The user confirmed that this independent review completed after the Milestone 4 implementation instructions were generated. The recorded evidence below is retained as completed review evidence; Milestone 4 implementation validation neither repeats nor replaces it.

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

## Milestone 4: explicit local Java dependencies and a first static call

### 4.1 Investigation and specification (2026-10-31)

- [x] Trace legacy mirrors, model loader/mapping rules and actual infrastructure closure; trace current semantic and scalar backend integration points.
- [x] Prove adaptation of real public javac symbols into invocation-owned Ceylon declarations accepted by the existing visitors, beyond the 003 symbol-inspection probe.
- [x] Demonstrate the candidate source through an isolated typed-AST translator and separate JVM for both an explicit class directory and an ordinary JAR, with an explicit runtime dependency.
- [x] Probe hidden dependency discovery, duplicate identities, missing signature types, unsupported primitives/reference signatures and loading-time initialization.
- [x] Write implementation-ready [spec 004](specs/004-java-interop.md), including API/CLI contracts, source/dependency policies, real model ownership, frontend use admission, typed backend targets, provenance, small work units and acceptance tests.
- [x] Implement input validation/indexing and public-JDK detached symbol facts.
- [x] Implement real model adaptation, identity bindings and Java-use admission in the checker.
- [x] Integrate external static-call IR/emission and the same explicit roots into generated javac.
- [x] Add CLI options/documentation and execute production regression/acceptance (section 4.3).
- [ ] Obtain separate independent Milestone 4 review.

Chosen proposed boundary: explicitly supplied ordinary JARs/class directories, one unversioned Java classpath group visible through a direct import from the default source module, no user-visible JDK declarations. Initially admit public final top-level nongeneric utility classes extending Object directly, with only admitted public/protected nonconstructor surface: public static exact long/boolean methods, no overloads, reference signatures, bean transformations or throws. Constructors and all other Java class/type/member uses are explicitly rejected. Private implementation details remain outside semantic exposure. This is deliberately narrower than general Java interop; no language redesign, CMR, forked javac, new external library or boxed runtime is required.

Important resolved model facts: legacy `setExtendedType` maps a direct Java Object superclass to the real Ceylon Basic; the existing bootstrap supplies Basic/Object and Integer/Boolean. The probe preserves that relation and Java provenance instead of inventing a Java Object or primitive model. Canonical long/boolean use null `underlyingType` in the legacy mapper; exact JVM owner/name/descriptors are separate identity-bound facts. A fresh standard javac task reads symbols, detached facts survive its closed file manager, and each semantic invocation builds fresh Java and language models.

Input policy is explicit: reject duplicate roots/binary names, source/binary package collisions, invalid classfiles, nonempty manifest Class-Path, multi-release layouts and module descriptors. No ambient launcher-classpath fallback or implicit Java source discovery. Public signature references must resolve within explicit roots or the internal platform boundary; runtime-only body dependencies remain the caller's responsibility. Recognizable legacy Ceylon metadata is rejected, not reinterpreted as plain Java. Named Ceylon/JPMS modules and reusable Ceylon ABI remain separate design work.

### 4.2 Executed experiment evidence and limits

Absolute executable verified Temurin `25.0.4.1+1-LTS` at the previously recorded JDK installation. Existing wrapper configuration remains Gradle 9.2.1. Fenix baseline is `c564a5b`; legacy HEAD was read-only verified as `060c4faecbcf0f334565832354683b4bb1d31e2c`.

Executed from Fenix:

```powershell
pwsh -NoProfile -File specs/experiments/004-java-interop/run.ps1 `
  -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

Final runner **exit 0**. Durable sources and detailed observations: [004 experiment README](specs/experiments/004-java-interop/README.md). Final generated artifacts/native logs: `build/experiments/004-java-interop/run-20261031-102639-89a6e87e/`.

- Four actual semantic/adaptation/emission/runtime cases passed: candidate and extended scalar source × directory and JAR. The existing checker/visitors analyze the actual Ceylon AST; a deliberately small experiment translator emits from its resolved declaration identities. Candidate output is **42** for both roots. Extended output is **42, true, true, 42, 12, 3**, proving aliases, Boolean/mixed/zero-argument signatures and nested left-to-right single evaluation. Javap confirms `invokestatic demo/Numbers.twice:(J)J`; dependencies are not copied into application output.
- Separate launches omitting dependencies fail with `NoClassDefFoundError: demo/Numbers`. The production checker still exits 1 for the same source with the JAR only on its launcher classpath: no production binary loader appeared implicitly.
- Throwing initializer did not execute during Java-symbol reading or checking a call; repeated checks use distinct Java declaration identities. Wrong primitive argument and named arguments receive the real existing semantic diagnostics. Java lang imports remain unavailable to Ceylon source.
- Explicit-empty reader classpath defeats ambient fixture visibility. A raw javac control **does follow manifest Class-Path**; the chosen pre-index rejection prevents expansion. Explicit empty sourcepath prevents source-only dependency discovery. Duplicate canonical roots and duplicate directory/JAR binaries are rejected. Missing referenced return class appears as an ERROR mirror and unavailable element. Java String signature, future major 70, malformed header, MR marker and module-info presence are rejected by the small demonstrator.
- Unguarded model observations expose necessary production work: a Java class in a parameter type and a Java static callable reference currently pass the experiment, while construction gets a misleading no-default-constructor error from an intentionally absent constructor model. Spec 004 therefore requires an identity-aware Java-use admission barrier before later semantic phases; these forms are not claimed as supported.
- A separate inspection at that proposed barrier, after the real declaration/import visitors, resolves an aliased Java owner through actual scope/identity lookup and distinguishes one direct-call qualifier from constructor/type/callable references using AST parents. The basic gate mechanism is demonstrated; exhaustive admission and shadowing coverage remain implementation work.

An initial boundary run failed because the JDK classfile parser rejected major 70 before the probe's expected custom version diagnostic. The probe now validates the header first. Earlier successful runs and the initial failure are recorded in the experiment README; the final complete run includes preserved native logs, bytecode checks and early-gate identity inspection. No failing production test was suppressed.

Only PLAN, spec 004 and isolated experiment sources/instructions changed. Generated files stay under ignored build output. No production or build configuration changes, new legacy imports, commits, other chats or legacy-checkout writes. The experiments use only standard JDK and existing Fenix libraries and do not read the sibling checkout at execution time. The existing 94-test suite and twelve publication probes were **not rerun** for this documentation/experiment task; their section 3.12 results remain historical implementation validation, not independent closure. Full input-policy coverage, early-use gate, CLI/public API/backend integration, failure cleanup, other platforms and OS-enforced isolation remain proposed acceptance work.

### 4.3 Production implementation and acceptance (2026-10-31)

**Implemented and validated; independent Milestone 4 review pending.** The bounded spec 004 contract now works through the production API, CLI, scalar lowering/emitter and separate runtime launches. No semantics, dependency-policy or milestone-scope expansion was needed. No source was copied from the legacy checkout, no new dependency/subproject was added, and IMPORTS remains unchanged. All changes are within Fenix; no commit, other chat, message or delegation was created.

Implementation increments:

1. `org.eclipse.ceylon.fenix.interop` adds immutable dependency inputs/targets, structured DEPENDENCY input errors, canonical indexing and content fingerprints, whole-root format/metadata checks and a closeable public-JDK symbol reader. Directory and JAR handles/streams close before detached facts leave the reader. Raw field/method/nested-type facts prevent javac's hidden synthetic members from escaping whole-owner policy. Version checks are capped at release 25. Manifest expansion, MR layouts, module descriptors, reserved packages, duplicates/overlaps/conflicts and recognizable Ceylon metadata are rejected before a symbol task.
2. Explicit import requests select complete owners before bootstrap or model installation. Fresh eager Java Class/Function/Value models register with real modules/packages/ExternalUnits, preserving Java provenance, exact primitive types, the verified Object-to-Basic mapping and declaration-identity bindings. Imports run once after declarations, followed by the identity/parent-aware use gate before later semantic phases. A successful analysis validates resolved call/owner identity again. Source-only APIs and broader ordinary Ceylon checking remain available; bootstrap and semantic graphs are never cached/shared.
3. Scalar lowering admits only bound direct qualified static calls, carrying immutable typed physical targets in a dedicated IR operation. Emission uses the real binary owner/name and preserves argument order/single evaluation, scalar arithmetic and Boolean short circuiting. Generated javac receives the same canonical roots after fingerprint recheck; source/module/processor paths are empty and processors disabled. OutputPublication and its existing tests/assertions are unchanged. Application output contains no dependency classes.
4. Checker/compiler CLIs share repeatable one-path `--java-dependency` validation and structured input diagnostics; existing 0/1/2/3 classifications remain. Parser behavior is unchanged. README contains verified source-launch commands; staging still contains exactly five JARs.

Environment: absolute executable verified Temurin **25.0.4.1+1-LTS**, session-local JAVA_HOME `C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang`; Gradle **9.2.1**, dependency pins unchanged. No global configuration was changed.

Executed acceptance commands from Fenix:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME/bin/java.exe" -version
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome $env:JAVA_HOME
.\gradlew.bat :typechecker:test --tests '*JavaMetadataTest' :jvm:test --tests '*publicationRetryPublishesCompleteArtifactsWithoutRecompiling' --tests '*JavaInteropCompilerTest' :cli:test --tests '*JavaDependencyCommandTest' --parallel --max-workers=3 --offline --console=plain
.\gradlew.bat clean check :cli:prepareCompiler --parallel --max-workers=3 --offline --console=plain
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

The existing verify-jvm runner passed clean offline generation, all then-current **154 tests**, scalar class-directory/JAR execution (`sum of squares: 55`, `true`, `-2`, `-1`), Hello, java.base inspection and sharing-denied source input. It reported **4m 43s**, 24 executed Gradle tasks. Evidence: `build/acceptance-jvm/20261031-102626-f90d466d/`.

A supplementary malformed generic Signature probe then exposed a real input-classification defect: raw indexing accepted `?`, and javac lookup led to a missing-symbol exit 1. Indexing now explicitly decodes class/method/field/record signatures and the other declaration attributes used by reading/admission; the new regression covers all three signature positions. The actual production CLI now reports `Invalid classfile ... Unexpected character ?` at the root/entry and exits **2**. Evidence: `build/interop-invalid-signature/` and `build/interop-implementation/invalid-signature-cli.log`. This is format validation, not a JVM bytecode-verifier claim.

An intermediate clean parallel run with a broad new java.io.tmpdir setting failed **one unchanged publication integration assertion**: expected two move attempts, observed three after an additional native workspace access denial. Publication itself succeeded. The broad setting was removed; existing test locations/assertions and publication logic were preserved. Only new interop tests use invocation-local JUnit factories under each subproject's `build/tmp/java-interop-tests`. Evidence of the failed run is retained in `build/interop-implementation/workspace-temp-failed.log`; it is not reported as successful acceptance. The focused rerun passed **10 tests**, zero failures/skips, in **31s**, before the final clean run. This Milestone 4 validation does not reopen or replace the passed independent publication-fix review in section 3.13.

**Final clean offline result: 155 tests passed, zero failures/errors/skips**: **93 frontend, 33 JVM, 29 CLI** (all historical 94 tests plus 61 new cases, including dynamic whole-surface exclusions). Gradle reported **2m 19s**, with **24 tasks executed**. Evidence: `build/interop-implementation/final-clean.log`, `test-totals.csv`, `final-focused.log`, and the three subproject test reports. No tests/fixtures were disabled, assertions weakened, or production compilation retried to mask errors. Additional full runs were justified by the signature correction and the failed environmental test change.

**Final production interop runner: exit 0, 37 processes passed.** Evidence: `build/acceptance-java-interop/20261031-103539-08311779/` and `build/interop-implementation/final-production-acceptance.log`. It runs copied five-JAR distributions/scripts from a directory with spaces and fresh homes, compiles ordinary Java fixtures with javac, then checks/compiles the actual Ceylon candidate and alias/Boolean/order program through production APIs. Both directory and ordinary JAR candidates print **42**; extended output is **42, true, true, 42, 12, 3**. Separate launches omit the runtime dependency and fail with `NoClassDefFoundError: demo/Numbers`; application JAR launches with explicit classpaths print 42. Javap confirms `invokestatic demo/Numbers.twice:(J)J`, with no bundled dependency classes. Launcher-only/absent roots fail, parser remains syntax-only, source-only dependencies remain undiscovered, processors on both launcher/dependency paths never execute, manifest expansion is rejected even with linked roots explicit, and locked-JAR/reparse inputs exit 2. Post-run JAR moves succeed.

The exact README Numbers-only commands were also executed with `build/java-example`: directory and JAR typecheck/compile succeed, each separate application prints **42**, exit 0. Evidence: `build/interop-implementation/readme-example.log`.

Focused API coverage additionally includes mixed/zero-argument Boolean signatures, nested calls, discarded results, min/max and long overflow, mutable counter/short-circuit evaluation, class aliases, same-named source/Java targets, split packages and reversed root/source order; real target/type/container identities and invocation isolation; the excluded owner/member/signature/name/use families, including unsupported unused imports, missing references through the accessible signature closure, metadata without annotation classes (visible/invisible/member/parameter/type-use/package), corruption/versions/module/MR/duplicates/conflicts/reserved packages; changed roots before javac and no publication on failure; runtime-only missing helpers and throwing initialization. Existing scalar/ordinary source semantics, entry/output races, bounded publication recovery/cleanup and retained-internal-javac staging regressions remain green.

Limits: only the exact utility-owner/long/boolean/direct-call surface is admitted. No general Java/JDK types, constructors, instance/field/property use, overloads/generics/reference conversions, JPMS/named Ceylon modules or reusable Ceylon binaries. Private bytecode/resource dependencies are not a statically closed runtime graph. Metadata rejection recognizes the specified raw namespaces and cannot identify stripped/obfuscated provenance. Inputs must remain unchanged; fingerprints do not promise atomic external-writer isolation. Windows/JDK 25 is validated; other platforms/newer hosts, concurrency and OS-enforced network denial remain unestablished. Copied-distribution runs and source inspection require no sibling checkout or Ceylon installation/repository. Independent Milestone 4 review remains pending; publication fix c564a5b has separately passed independent review (section 3.13).

### 4.4 Milestone 4 review corrections: generated names and binary collision (2026-10-31)

**Both findings fixed and implementation-validated; independent review of the fixes remains pending.** The independent review's reported baseline was 155 passing tests, without these cases. Historical implementation and publication-review evidence above is preserved. Publication behavior and its existing assertions were not changed or re-reviewed here.

1. Generated Java bindings used `bN`, so an Integer local/parameter could shadow the first package segment in a physical external call such as `b1.Numbers.twice(b1)`. ScalarLowering now assigns `$bN` to source-function, local and parameter bindings. Java permits `$` in these internal identifiers; the admitted dependency package policy requires lowercase-starting ordinary identifiers, so the generated names cannot shadow an admitted package segment. Physical external owner/member names and Java admission remain unchanged.
2. Compilation now calls `PreparedJavaDependencies.rejectBinaryCollision(MAIN_CLASS)` immediately after complete dependency preparation, before original-syntax admission, semantic analysis, emission, staging or publication. This checks every indexed class, including unimported helpers, for exactly `org.eclipse.ceylon.fenix.generated.Program`. It throws DependencyInputException with an ERROR/DEPENDENCY diagnostic whose message names the binary and whose source label identifies the canonical artifact and class entry. CompileCommand's existing handler returns exit 2 with empty stdout. No package prefix is reserved: a utility Numbers in the same generated package still compiles/runs, and standalone typechecking still admits otherwise supported Java owners, including Program.

Durable regressions extend the existing JavaInteropCompilerTest (four cases) and JavaDependencyCommandTest (one case). Local and parameter calls through `b1`/`b2` dependencies compile and execute as 42 using both class directories and ordinary JARs. Direct Program imports and demo.Numbers calls whose Java body uses Program reject for both formats, with structured diagnostics, no output/staging, and guards proving that emission/publication are not reached. A same-package Numbers control remains executable in both formats. Tests generate fixtures under the existing build-local temporary directories and do not depend on disposable build/review-m4 files.

Executed from the Fenix root, with the absolute Java executable verified as Temurin **25.0.4.1+1-LTS**, Gradle **9.2.1**, unchanged dependencies:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME/bin/java.exe" -version
.\gradlew.bat :jvm:test --tests '*generatedLocalBindingsDoNotShadowJavaPackages' --tests '*generatedParameterBindingsDoNotShadowJavaPackages' --tests '*generatedApplicationBinaryCollisionRejectsDirectAndHiddenDependencies' --tests '*otherBinaryNamesInGeneratedPackageRemainSupported' :cli:test --tests '*generatedBinaryCollisionIsInputErrorForDirectAndHiddenDirectoryAndJarInputs' --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

Before the production fix, the four selected JVM regressions reproduced **three failures** (local shadowing, parameter shadowing, missing binary-collision preflight); the same-package control passed. Evidence: `build/m4-review-fixes/before.log`. After the fix, the five focused JVM/CLI tests passed, zero failures/skips, Gradle **25s**; `build/m4-review-fixes/focused.log`.

The unmodified verify-jvm runner executed `.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain` once after focused success: **160 tests passed, zero failures/errors/skips** (**93 frontend, 37 JVM, 30 CLI**), **4m 55s**, **24 Gradle tasks executed**. It also passed real scalar source-launch compilation and class-directory/JAR execution (`sum of squares: 55`, `true`, `-2`, `-1`), Hello, java.base dependency inspection and locked-source exit 2. Evidence: `build/m4-review-fixes/full-offline-jvm.log`, `test-totals.csv`, and `build/acceptance-jvm/20261031-110117-29047072/`. All original 155 tests remain; five new durable cases account for the increase.

The expanded copied-five-JAR production interop runner passed **59 processes**, exit 0. Both local and parameter regressions print **42** for directories and JARs. Four direct/hidden generated-binary collision commands return **2**, print canonical artifact/entry diagnostics identifying `org.eclipse.ceylon.fenix.generated.Program`, produce no success summary/output/staging, and release JAR handles. All earlier candidate, Boolean/alias/order, explicit runtime linkage, processor/source/manifest/locked/reparse controls remain passing. Evidence: `build/acceptance-java-interop/20261031-110429-034718b7/` and `build/m4-review-fixes/production-interop-final.log`.

The first expanded acceptance runner stopped on its own JAR path assertion: it compared a mixed-slash supplied path against the correctly canonicalized path in an exit-2 diagnostic. Its expectation now uses Resolve-Path, preserving the exact artifact assertion. Failed harness evidence remains in `build/m4-review-fixes/production-interop.log` and `build/acceptance-java-interop/20261031-110226-a1e4ae60/`. Production code did not change between the two runner executions; no compiler retries, test disabling or assertion weakening concealed a compilation failure. The full suite was not rerun after this harness-only correction.

Remaining limits are unchanged: the generated-name isolation proof relies on the admitted package naming subset; the binary reservation checks only explicit compile-time dependency roots and the one currently emitted application binary. This is not bytecode-body/transitive runtime link analysis, validation of additional runtime-only roots, or a reusable ABI guarantee. Other platforms/newer JDK hosts, concurrency and OS-enforced network denial remain unestablished. No new library, legacy import, commit, delegation or publication-policy change was introduced. Independent Milestone 4 review stays pending; the separately passed publication-fix review remains recorded in section 3.13.

### 4.5 Milestone 4 follow-up: dependency type capture in generated Java (2026-10-31)

**Implemented; validation recorded below; independent review pending.** The independent baseline passed 160 tests and 59 acceptance processes but missed same-package `String`, `AssertionError`, `java`, and external-package-prefix helper types. Four durable regressions first reproduced four failures: the `String` case compiled but failed Java launch, and the other three failed generated javac. Evidence: `build/review-m4-followup-before-durable.log`. Tests generate their own directory/JAR fixtures and do not use `build/review-m4-followup`.

Chosen solution: keep canonical physical type references and the single generated `Program`, qualify the main parameter and non-void epilogue with `java.lang`, and give generated javac a narrowly filtered classpath symbol view. JavaEmitter records every platform/external type reference, including String locals/results, System printing and the large-concatenation StringBuilder fallback. GeneratedJavaFileManager hides (only from CLASS_PATH listing and direct class lookup) a type in the generated package matching a reference's first package component, and types whose binary names equal any canonical package prefix. Thus `generated.java` cannot capture `java.lang.System`, and `generated.demo` cannot capture `demo.Numbers`. The standard manager still owns the unchanged canonical roots and closes all resources.

The alternatives were presented before implementation: per-owner Java bridge units with explicit imports would add emitted binaries, mapping and collision reservations; explicit imports alone cannot distinguish multiple external owners with the same simple name. The filtered view keeps one application binary without changing dependency admission or publication. Package segments start lowercase and admitted owners uppercase, so no admitted owner can be hidden by this rule. Arbitrary unimported helpers remain permitted, fully indexed, validated and fingerprinted, and available to runtime bytecode; a regression calls a hidden-from-javac helper from a dependency method body. No generated-package ban, dependency rejection, new dependency/subproject, runtime adapter or publication change was introduced. The `$bN` binding fix and exact `Program` preflight remain in place with their existing regressions.

Five new durable JavaInteropCompilerTest cases compile/run directory and ordinary-JAR dependencies. Four cover the reported platform/external-prefix cases with output 42. The fifth combines `java`/`org`/external-prefix and platform simple-name helpers, three distinct physical `Numbers` owners (including one in the generated package), String results and the StringBuilder fallback. Its output is three lines of 42. The production acceptance runner also covers all four reported cases in both formats, while retaining every prior case.

Commands run from Fenix with verified Temurin **25.0.4.1+1-LTS**, Gradle **9.2.1**, unchanged dependency pins:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME/bin/java.exe" -version
.\gradlew.bat :jvm:test --tests '*dependencyStringCannotChangeMainSignature' --tests '*dependencyAssertionErrorCannotChangeEpilogue' --tests '*dependencyJavaCannotCapturePlatformPackage' --tests '*dependencyTypeCannotCaptureExternalPackage' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*JavaInteropCompilerTest' :cli:test --tests '*JavaDependencyCommandTest' --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

The four-test command was run before the fix and failed all four cases as described above. The focused JVM/CLI selection passed after implementation (`build/review-m4-followup-focused-initial.log`, **1m 6s**). After adding the combined owner/string/fallback regression and the dependency-bytecode helper control, the final focused selection passed (**14 JVM + 2 CLI tests**, CLI task up to date from the initial run), **1m 1s**; evidence: `build/review-m4-followup-focused.log`.

The unchanged verify-jvm runner then performed one clean offline `clean check :cli:prepareCompiler --offline --console=plain`: **165 tests passed, zero failures/errors/skips**, **93 frontend / 42 JVM / 30 CLI**, **5m 23s**, **24 tasks executed**. All original 160 cases remain. Scalar directory/JAR execution (`sum of squares: 55`, `true`, `-2`, `-1`), Hello, java.base inspection and locked-source input checks passed. Evidence: `build/review-m4-followup-full-offline.log`, `build/review-m4-followup-test-totals.csv`, and `build/acceptance-jvm/20261031-112549-602c45dc/`.

The production copied-five-JAR interop runner passed **83 processes**, exit **0**, including all previous 59 processes and 24 new fixture/compile/runtime processes. Each of String, AssertionError, java and external-prefix demo compiles and prints **42** for both directory and JAR inputs. Existing local/parameter bindings, direct/hidden exact-Program rejection, explicit runtime linkage, processors, source isolation, manifest, locked/reparse and handle-release checks remain green. New fixture JAR moves also succeed. Evidence: `build/review-m4-followup-production-interop.log` and `build/acceptance-java-interop/20261031-112625-f62d4e95/`. No tests or assertions were weakened/disabled, no compilation was retried to conceal a failure, and publication implementation/behavior was not modified. The pre-fix failures remain recorded separately; after the final focused success, the full suite and production runner each ran once successfully. Source/build inputs contain no sibling-checkout dependency; copied-distribution execution requires no Ceylon installation or repository. OS-enforced file/network isolation was not exercised.

Limits: this isolation proof depends on the existing admitted naming subset and the closed emitter recording every type reference. Broader owner/package naming, general Java signature closure and additional generated binaries require revisiting it. Existing runtime graph, ABI, platform/concurrency and isolation limits remain unchanged. Independent Milestone 4 review remains pending; publication fix c564a5b retains its separately passed review.

### 4.6 Milestone 4 final review finding: package-prefix helpers in symbol reading (2026-10-31)

**Implemented; independent review remains pending.** The independent baseline of 165 tests and 83 production acceptance processes missed a default-package `demo` class beside `demo.Numbers`, and `alpha.demo` beside `alpha.demo.Numbers`. Both are permitted unimported helpers. Two new durable JVM regressions first failed at typechecking with the reported missing-owner diagnostic (`build/review-m4-prefix-before.log`). The separate signature-closure control passed before the correction (`build/review-m4-prefix-signature-before.log`); no pre-fix closure failure is claimed.

JavaSymbolReader now obtains the exact package with public Elements.getPackageElement, enumerates its real TypeElement members and matches Elements.getBinaryName against the explicitly indexed owner. This avoids interpreting the indexed binary spelling as a Java source qualified name through Elements.getTypeElement. The signature closure uses its already resolved DECLARED mirror and binary name, without re-resolving the qualified spelling; ERROR mirrors and explicit index membership for unnamed-module references still reject genuinely missing classes. Platform Object validation, explicit-root paths, detached facts and try-with-resources remain in place. No helper is hidden from this reader, rejected or modeled artificially. The previous generated-javac filtering is retained for its separate emission responsibility, along with `$bN` bindings and the exact Program collision preflight. Publication implementation and assertions are unchanged.

The new JVM tests separately compile each Java class, assemble the binary root, and place the Ceylon source in `app`. Both prefix depths are checked and compiled against directories and ordinary JARs, then executed in separate JVMs printing 42. Numbers.answer() invokes the helper reflectively from dependency bytecode, proving runtime availability despite Java source's class/package naming restriction. A new reader test distinguishes an existing unsupported reference signature from an actually removed signature class in both root formats and checks released JAR handles. Fixtures are generated by the tests, with no input from `build/review-m4-final`.

Commands run from Fenix (Temurin 25.0.4.1+1-LTS, Gradle 9.2.1, unchanged dependency pins):

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat :jvm:test --tests '*defaultPackageHelperCannotObstructOwnerPackage' --tests '*nestedPackageHelperCannotObstructOwnerPackage' :typechecker:test --tests '*signatureReferencesWithObstructedPackagesRemainRealTypes' --offline --console=plain
.\gradlew.bat :typechecker:test --tests '*signatureReferencesWithObstructedPackagesRemainRealTypes' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*JavaInteropCompilerTest' :typechecker:test --tests '*JavaInputsTest' :cli:test --tests '*JavaDependencyCommandTest' --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1
pwsh -NoProfile -File scripts/verify-java-interop.ps1
```

The first command was run before the fix and stopped after the two failing JVM tests; the separate second command passed its one signature control. After the correction, the focused selection passed **25 tests, zero failures/errors/skips** (**16 JVM / 7 reader-input / 2 CLI**), **1m 26s**, including all earlier shadowing and exact-Program cases. Evidence: `build/review-m4-prefix-focused.log`.

The unchanged verify-jvm runner passed one clean offline `clean check :cli:prepareCompiler --offline --console=plain`: **168 tests, zero failures/errors/skips** (**94 frontend / 44 JVM / 30 CLI**), **5m 28s**, all **24 tasks executed**. The original 165 tests remain, plus the three new durable tests. Scalar directory/JAR execution (`sum of squares: 55`, `true`, `-2`, `-1`), Hello, java.base dependency inspection and locked-source input checks passed. Evidence: `build/review-m4-prefix-full-offline.log`, `build/review-m4-prefix-test-totals.csv`, and `build/acceptance-jvm/20261031-114801-3542e618/`.

The expanded production interop runner passed **115 processes**, exit **0**, using the copied five-JAR distribution and fresh homes. This retains all previous 83 processes and adds 32 fixture/check/compile/runtime/missing-signature processes. For each prefix depth and dependency format, checking and compilation succeed and a separate JVM prints **42** by invoking the unimported helper. Actually absent signature types still produce `missing referenced class demo.Value` / `alpha.demo.Value` in `api.Missing.answer`, with checker/compiler exit **1** and no application output. Both successful and missing-reference JARs are movable afterward. Earlier generated binding/type-capture cases, direct/hidden exact-Program collision, runtime linkage, processors/source/manifest isolation and locked/reparse controls remain passing. Evidence: `build/review-m4-prefix-production-interop.log` and `build/acceptance-java-interop/20261031-114816-cae1f6ff/`.

After the focused success, the full offline runner and production interop runner each passed on one execution. No tests/assertions were weakened or disabled, no production compilation was retried to conceal a failure, and publication behavior was not modified. No new dependency, legacy import, agent delegation or commit was introduced. Test inputs and copied-distribution execution require neither the sibling legacy checkout nor a Ceylon installation/repository; no OS-enforced filesystem/network denial was exercised.

Limits: package-member lookup addresses indexed top-level owners under the existing bounded admission contract; it does not add general Java name resolution, Java source coexistence, richer signatures, nested owner support or a static runtime dependency closure. The reflection used by test dependency bodies is ordinary runtime fixture behavior, not compiler classloading. Existing platform, concurrency, ABI and OS-enforced isolation limits remain. Independent Milestone 4 review stays pending; the separately passed publication review is preserved.

### 4.7 Independent Milestone 4 review closure (2026-10-31)

**Passed; Milestone 4 closed for the bounded spec 004 contract.** Independent review confirmed all reported generated-name, generated-binary, type-capture and package-prefix lookup issues resolved, with no further findings. Historical implementation and correction records above retain their status at the time of each handoff.

Executed on Windows/JDK 25 from the project root:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat check :cli:prepareCompiler --rerun-tasks --parallel --max-workers=3 --offline --console=plain
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

Forced offline regeneration/build passed **168 tests**, zero failures/errors/skips, with all **20 actionable tasks executed** in **3m 35s**. The copied-distribution production acceptance runner passed **115 processes**. Logs: `build/review-m4-prefix-review-tests.log`, `build/review-m4-prefix-review-interop.log`; acceptance evidence: `build/acceptance-java-interop/20261031-122035-20a62ba7/`.

A supplementary owner-lookup/helper-isolation probe compiled and printed 42 with an unused helper whose superclass was absent and a constructor parameter type hidden from generated javac. No production changes were made during review. Broader Java interop, other platforms/newer hosts, concurrency, reusable ABI and OS-enforced network isolation remain outside the verified scope. Publication review remains separately recorded in section 3.13.

## Milestone 5: Java text arguments and effects

### 5.1 Investigation completed; production scope not yet authorized (2026-10-31)

Milestones 1–4 remain closed, including all Milestone 4 corrections under section 4.7 and the separately reviewed publication fix under 3.13. The investigation started from clean Fenix HEAD `c406172f2633b87bdf45f38402817e551c06889a`; legacy HEAD was read-only verified as `060c4faecbcf0f334565832354683b4bb1d31e2c` (its existing untracked PROJECT_OVERVIEW.md was reference material).

- [x] Trace current semantic/bootstrap, input indexing/symbol/model/admission, scalar IR/emission, generated-javac isolation, publication, CLI and regression paths.
- [x] Compare bounded Java extensions, richer Ceylon execution and separately compiled Ceylon libraries; inspect actual legacy String/null/void, range-loop and metadata/runtime dependencies.
- [x] Run isolated baseline/overlay experiments, separate directory/JAR application launches, a null-result counterexample, range feasibility and application-as-library boundary probes.
- [x] Write [spec 005](specs/005-java-text-effects.md), [comparison and reproducible evidence](specs/experiments/005-java-text-effects/README.md), and a [self-contained implementation brief](specs/005-implementation-brief.md).
- [x] Scope approved by the subsequent explicit user implementation request: spec 005, including unannotated-only String surfaces and the checker/compiler null boundary. The earlier investigation itself provided no authorization.

**Recommendation:** extend the existing explicit Java utility surface with exact Java String parameters and void results; retain long/boolean results, whole-owner admission and all existing input/isolation policies. This enables text predicates/counting and report output/storage through caller-supplied unannotated Java façades. Use real String? parameter semantics while retaining non-null scalar actual arguments in executable code. Map void to Anything plus declaredVoid, admitting execution only in statement/declared-void expression-body contexts. Spec 005 explicitly proposes an unannotated-only boundary for new String-bearing surfaces; its raw annotation gate is production work, not demonstrated support.

Do not add returned Strings, nullable execution, constructors, instance methods, user-visible JDK APIs, overloads, a boxed runtime, module downloading or Ceylon binary libraries in this scope. String-result null policy is materially more than a descriptor change. Direct Integer range loops are a viable independent language increment but add less external capability beyond existing while loops. Separately compiled scalar libraries require stable public physical names, authoritative versioned export metadata, fresh Ceylon import models and an independently verified runtime contract; ordinary application JARs provide none of these promises.

### 5.2 Executed evidence and limits

From the Fenix root, Windows, Temurin `25.0.4.1+1-LTS`, Python 3.14.6:

```powershell
python specs/experiments/005-java-text-effects/run.py `
  --jdk 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

Final runner **exit 0; 26 process expectations passed**, including expected nonzero runtime failures. Evidence: `build/experiments/005-java-text-effects/20261031-134802-0b1e0b61/`. The earlier narrower run passed 20 expectations at `20261031-134555-9ed3387b/`. Staging used incremental `:cli:prepareCompiler --offline --console=plain`, not clean regeneration.

The unchanged production compiler rejects String/void fixtures. Five generated, experiment-only source overlays then exercise the real frontend/model/backend/publication paths without changing production or staged JARs. Directory and JAR launches print `total: 42`, `true`, `2`, `order:12`, `done` and write exact UTF-8 `total: 2` to report.txt. Javap confirms the String/void descriptor; only Program.class is published. Null arguments typecheck as String? but fail scalar compilation; wrong types, void values, returned Strings, constructors, callable references, JDK imports and lookalike String retain expected rejection boundaries. Missing runtime roots and a throwing void body fail in separate JVMs. Default-package demo and generated java/demo/String helpers coexist successfully in both formats.

The deliberately unsafe returned-String overlay sets the real unchecked-null model flag, but its unchanged emitter lets null through a non-null String assignment and prints `null`: evidence against treating representation alone as correct interop. The real frontend also accepts forwarding/narrowing contexts with different null needs. Baseline range and optional sources typecheck but fail executable admission; the separate hand-written range probe passes five bounded endpoint cases, without claiming emitted Ceylon support. The baseline library probe shows lib::twice is private `$b1`, becomes `$b2` after an unrelated declaration is added, and cannot be imported from application classes.

The full historical 168-test/115-process M4 acceptance was not rerun. No annotation-policy implementation, full returned-String semantics, Ceylon-library round trip, other-platform/concurrency or OS-enforced isolation is claimed. No production/build changes, README claims, legacy imports, commits, publication or delegation occurred. Durable experiment sources are under specs/experiments/005-java-text-effects; generated artifacts are ignored under build.

### 5.3 Approved production implementation (2026-10-31)

The user authorized the exact spec 005 implementation through its brief. Initial Git verification: `main`, HEAD `c406172f2633b87bdf45f38402817e551c06889a`; existing changes were PLAN plus untracked spec 005, its brief and experiment directory. Those handoff inputs were preserved. No commits, delegation, publication, new legacy imports or milestone expansion occurred.

Implemented exact parameter/result enums and descriptor invariants, platform String identity, raw classfile annotation facts and whole-owner annotation admission. String parameters use fresh genuine String? unions with the underlying Java carrier, while void uses genuine Anything and declared-void. Lowering checks actual scalar carriers and rejects void value contexts before javac. High-level APIs/CLI options are unchanged; local clients of JavaStaticTarget must rebuild. Parser, embedded bootstrap, imported analyzers, generated-name isolation, dependency input policy and OutputPublication are unchanged.

Regression additions cover model freshness/identity, nullable checker/compiler separation, mixed signatures, zero-argument void, declared-void expression bodies, discarded results, text fidelity, wrong types/arity, raw visible/invisible owner/package/method/parameter/type-use annotations with absent annotation classes, primitive/private annotation controls, lookalike/missing String, evaluation/exception order, runtime absence, reversed roots/batches and hostile generated names. Only the superseded void-return exclusion was removed; String-return exclusions remain, with additional Object/CharSequence/array neighbors. Every historical regression remains enabled. The copied-distribution runner retains its original cases and adds real report output, descriptors, null/void/type/use failures, runtime effects and annotation/result exclusions in both formats.

Reproducible production commands from the project root:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

The first runner executes `clean check :cli:prepareCompiler --offline --console=plain`, then class-directory/JAR execution, java.base inspection and locked-input checks. The second stages incrementally, copies five JARs/scripts and exercises only production launchers, with fresh homes, removed ambient Java options and hostile processors. README's new `examples/java-text` commands were separately executed successfully: no report after compilation; application execution writes exact bytes `746F74616C3A203432` (`total: 42`).

Focused validation initially passed the existing interop suite and new frontend tests. New backend fixtures then needed Java escaping, six-digit Ceylon Unicode escapes and an explicit source package for a default-package dependency helper; these were corrected without weakening the collision/semantic rules. The corrected focused policy/text tests passed.

Executed final production validation on Windows, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1:

- **178 tests passed** (99 frontend, 49 JVM, 30 CLI), zero failures/errors/skips. Clean offline regeneration/build executed all **24 actionable tasks** in **6m 31s**. The full `verify-jvm.ps1` runner then passed scalar class-directory execution, executable JAR packaging/run, java.base inspection, hello and sharing-denied input checks. Log: `build/m5-clean-acceptance.log`; evidence: `build/acceptance-jvm/20261031-131523-642fb503/`.
- **190 copied-distribution production interop processes passed**: the original 115 cases plus 75 text/effect/annotation probes. Both directory/JAR text applications wrote exact UTF-8 reports; null/void/annotation/result exclusions stayed at source exit 1 with no application/staging output. Runtime absence and exceptions produced the expected separate-JVM failures. Log: `build/m5-interop-acceptance.log`; evidence: `build/acceptance-java-interop/20261031-131020-b0c59156/`.
- README's separately executed report example passed as recorded above. Focused-run logs: `build/m5-focused.log`, `build/m5-new-focused.log` (fixture compilation failure), `build/m5-backend-focused.log` (two fixture failures), `build/m5-corrected-focused.log` (passed).
- Final whitespace validation: `git -c core.whitespace=cr-at-eol diff --check` passed. Build/production source inspection found no new legacy sibling references. HEAD remains the initial `c406172`; all changes are uncommitted.

Implementation validation does not close Milestone 5: separate independent review remains pending. Windows/JDK 25 is the tested platform; OS-enforced network isolation, other platforms, nullable execution, String results, broader Java APIs, permanent backend and reusable binary ABI remain unestablished. No new source/build/runtime dependency on the sibling checkout was introduced (source/build inspection and copied-distribution execution; no OS-level filesystem audit).

### 5.4 Independent acceptance review (2026-10-31)

Milestone 5 is **closed** within the approved spec 005 boundary. Review found no correctness blocker and required no production or test changes. Reviewed the uncommitted implementation against HEAD `c406172f2633b87bdf45f38402817e551c06889a`, preserving all existing work. Inspected physical signature validation, platform identity, raw annotation association, fresh optional String/declared-void models, scalar lowering, retained exclusions and acceptance assertions.

Executed from the project root on Windows with Temurin `25.0.4.1+1-LTS`:

```powershell
pwsh -NoProfile -File scripts/verify-jvm.ps1
pwsh -NoProfile -File scripts/verify-java-interop.ps1
python build/review-m5-extra.py
git -c core.whitespace=cr-at-eol diff --check
```

- Clean offline regeneration/build passed **178 tests** (99 frontend, 49 JVM, 30 CLI), zero failures/errors/skips; all **24 tasks executed**, in **6m 20s**. The remaining JVM acceptance checks passed, including class-directory/JAR execution, java.base inspection and sharing-denied input. Log: `build/review-m5-clean.log`; evidence: `build/acceptance-jvm/20261031-133631-aadb4c17/`.
- Production interop acceptance passed **190 processes** using a copied five-JAR distribution, both dependency formats and separate runtime launches. Log: `build/review-m5-interop.log`; evidence: `build/acceptance-java-interop/20261031-133644-79cd553c/`.
- An independent temporary probe passed **11 processes**: package annotations in a separate dependency root reject in either root order; a return type-use annotation on a String-bearing method rejects with the annotation class absent; String/void checking and compilation do not execute a static initializer, while the separate application prints exactly `INITIALIZED` then `done`. Rejected compiles publish no application or staging output. Probe and logs are local build artifacts: `build/review-m5-extra.py`, `build/review-m5-extra-1793453481/`.
- Source/build inspection found no added sibling-checkout dependency. No runtime artifacts, imported sources, commits or delegation were added. Only review status/evidence documentation changed during review.

These results establish the bounded Windows/JDK 25 contract, not OS-enforced network/filesystem isolation, other-platform support, String results, nullable execution, general Java interop or a reusable binary ABI. Earlier implementation and investigation evidence remains historical; this section supersedes their review-pending status.

## Decisions intentionally left open

| Question | When to resolve |
| --- | --- |
| How should broader Java and compiled Ceylon binary metadata be loaded? | Spec 004 is closed after independent review (4.7). Spec 006 settles bounded unannotated String results and nullable text without implicit fences; inheritance/overload/JDK semantics and Ceylon metadata/ABI remain separate decisions. |
| What follows the façade-oriented text/effects milestone? | The user approved spec 006's bidirectional nullable-text scope. Richer Ceylon execution or Java access needs a separate scope decision. |
| How do Ceylon module names/versions map to caller-supplied classpath or JPMS inputs? | Before named modules. Spec 004 uses one internal unversioned Java classpath group, not a module per JAR or JPMS mapping. Named graphs/version mediation remain deferred. |
| What JVM backend, compiler/runtime calling convention and library metadata should be used? | Decide as reusable libraries become executable. Binary compatibility is not a goal; source compatibility aims for 100%. A matched compiler/runtime contract is still necessary. Spec 003 establishes source emission only for its scalar application boundary. |
| Which boxed language/runtime components should be reused for richer execution? | Before admitting classes, collections, callables, broader optional types or reification. Bounded String? uses Java references/null without a runtime artifact. No full runtime extraction is claimed by the scalar probe. |
| What follows the closed M8 reference-object milestone? | Specify a bounded first R2 increment, provisionally inherited/default interface method bodies. The library-reuse investigation is complete (§8.5); M9 scope and later runtime architecture still require approval. String predicates remain parked. |
| How can dynamic Integer endpoints preserve M7's symmetric distance bound? | Before admitting them: choose a proven subset or explicitly decide runtime guard/failure semantics. Legacy optimized/generic offset directions differ outside the bound; spec 008 investigation records the evidence without choosing new behavior. |

Milestones 1–4 retain their historical closure. The open questions must be resolved at the corresponding expansion boundary; none invalidates the closed parser, checker, scalar application or Java utility-call milestones. Investigation evidence is not production implementation approval.

## Next action

Prepare an evidence-backed M9 specification for a bounded first R2 increment,
provisionally inherited/default interface method bodies. Trace original library
implementations and frontend refinement models, define runnable acceptance and
exclusions, and obtain scope approval before implementation. This recommendation
is not approval of M9 or the broader runtime architecture. Milestones 1–8 are
closed; M8 review and closure are recorded in §8.7. Earlier implementation and
review evidence remains historical.

Independent review of publication fix `c564a5b` has passed. Its implementation evidence in section 3.12 and independent review evidence in section 3.13 are preserved. No other chat was created or contacted, and no agent delegation or commits were used for Milestone 4.

## Milestone 6: bounded nullable text through explicit Java utilities

Status: **closed after independent review**; see section 6.3. Approved contract:
[spec 006](specs/006-nullable-text-results.md), [implementation brief](specs/006-implementation-brief.md)
and [experiment notes](specs/experiments/006-nullable-text/README.md).
Baseline HEAD verified as `cea40bb93cd433097e1a5db9081890f9e6c1a232`, clean working tree.
The planning conversation produced no durable 006 artifacts; these are recorded
before implementation. Milestones 1–5 and all earlier evidence remain closed.

- [x] Record approved nullable text contract, sequence, exclusions and API impact.
- [x] Record reproducible frontend model/identity probes.
- [x] Recognize unannotated exact platform String results and preserve real models.
- [x] Implement nullable source transport, possible-null admission and exists snapshots.
- [x] Enable Java String results and integration/CLI acceptance.
- [x] Record clean offline validation and implemented README usage.

Deferred: annotation semantics, broader nullable scalars, reusable binary ABI and
module packaging. No new architectural or language-semantic choice is needed.

### 6.1 Implementation and model evidence (2026-10-31)

The approved contract, brief and experiment notes were written first. The real
005 probes guided the mapping, without copying the obsolete loader/runtime or
the deliberately unsafe returned-String overlay. JavaResultKind now includes
STRING with descriptor validation; JavaSymbolReader extends exact java.base
String recognition and the raw annotation gate to results, including result-only
owners. JavaInterop creates fresh genuine String types with underlying Java
carrier and method unchecked-null state. Model recognition was built and probed
while backend result execution still produced an explicit rejection.

Nullable source lowering records runtime null state separately from nominal
frontend types. Local initialization/assignment, source parameters/results,
Java arguments, print, templates and operators all check their consumption
contract. Captured exists conditions connect present/else/post-guard declaration
identities to one snapshot; null views may be Null or Nothing+unchecked only
through that admitted origin. The emitter uses ordinary String temporaries and
null tests. A while condition executes once per test, including its final null
test. Broader explicitly typed exists views are rejected using the real model,
instead of being reinterpreted from their initializer's String carrier.

No high-level API/options/CLI/lifecycle/publication changes, runtime artifact,
dependency changes, legacy source imports, sibling-checkout dependencies, commits,
publishing or delegation. Java enum clients must handle the new STRING result.
The tested usage and example are in README and `examples/nullable-text/`.
Deferred exclusions remain as specified in 006.

The real ModelProbe completed without executing its throwing dependency body;
`build/m6-model-probe.log` records unchecked raw/copy declarations, cleared
present views, distinct Null/Nothing else views and GuardedVariable identity.
Reproduction and invocation-local IDs are in the 006 experiment README.
Focused JVM/model/policy validation passed after correcting fixture errors;
the first full clean attempt found another fixture using reserved `outer` as a
local name. It was corrected to `outside`, not disabled. The failed logs remain
`build/m6-focused.log`, `build/m6-focused-2.log` and
`build/m6-clean-acceptance.log`; the successful focused log is
`build/m6-focused-3.log`.

### 6.2 Executed implementation validation (2026-10-31)

Windows, Temurin 25.0.4.1+1, pinned Gradle 9.2.1. Commands from this directory:

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3
python specs/experiments/006-nullable-text/run.py --jdk $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

The final clean offline build passed **187 tests** (101 frontend, 56 JVM, 30 CLI),
zero failures/errors/skips; all **24 tasks executed**, in **4m 38s**.
Log: `build/m6-final-clean.log`. This includes all earlier isolation,
metadata, generated-name, dependency-recheck and publication regressions.
The new tests cover source-only grouped/aliased String?, nullable source
transport, Java present/absent results, unchecked copies, all non-null consuming
boundaries, synthetic null and reversed post-guard bindings, mutable snapshots,
empty/control/supplementary text, runtime exceptions/initialization/linkage,
whole-batch rejection before emission and excluded neighboring syntax/types.

Final M6 acceptance passed **26 copied-distribution processes** with both
directory/JAR dependency roots and separate runtime launches. Exact UTF-8 file
output, absent results, empty lines, one if-initializer transformation and three
while tests (including null), String descriptors, missing runtime roots and
source-located fence rejection all passed. Log: `build/m6-final-cli.log`;
evidence: `build/experiments/006-nullable-text/20261031-173412-4d2c57c2/`.
The earlier 26-process run and its limits remain in the experiment notes.

The updated production interop runner passed **190 processes** using a copied
five-JAR distribution, both dependency formats and separate runtime roots.
Log: `build/m6-interop-acceptance.log`; evidence:
`build/acceptance-java-interop/20261031-163419-1a786410/` (directory timestamp UTC).
Only superseded String-result and null/optional Java-argument exclusions were
replaced with neighboring CharSequence/general-null-print exclusions; positive
result/nullable-argument tests cover their newly admitted behavior. Existing
primitive, annotation, helper-name, input, metadata and runtime isolation checks
remain passing. Historical M5 counts and its 11 supplementary review processes
are unchanged; an exact text comparison also verified PLAN 5.4 was preserved.

README's actual commands checked, compiled and ran the example: exact file
`read: hello`, stdout `first` plus an empty line; a separate absent-input launch
printed `No text` before those lines. Model/source inspection and clean local
generation found no sibling build/runtime references. No OS-enforced network or
filesystem audit or other-platform validation is claimed. Milestones 1–5 remain
closed with all historical evidence intact. M6 remains **in progress**, with
independent review and closure pending; these are implementation results.

### 6.3 Independent acceptance review (2026-10-31)

Milestone 6 is closed within spec 006's bounded nullable-text contract. Review
found no actionable defect and required no production changes. Inspected the
uncommitted implementation against baseline `cea40bb`, including model identity,
annotation policy, null consumption boundaries, captured exists bindings and
retained exclusions.

Independent validation on Windows/Temurin JDK 25:

- `gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3`
  passed 187 tests, zero failures/errors/skips; all 24 tasks executed in 5m 6s.
  Log: `build/review-m6-clean.log`.
- `python specs/experiments/006-nullable-text/run.py --jdk <JDK-home>` passed
  26 copied-distribution processes. Log: `build/review-m6-cli.log`.
- Supplementary local probes verified parentheses, repeated narrowing, else-if
  branches and synthetic-null transport; invalid new-binding post-guard scope
  and void return expressions were rejected by the frontend as expected.
  Log: `build/review-m6-extra.log`.
- `git -c core.whitespace=cr-at-eol diff --check` passed.

The separate 190-process interop acceptance script was not rerun during review;
its implementation evidence remains in section 6.2. No other-platform or
OS-enforced isolation validation is claimed. This review supersedes M6's
historical in-progress and review-pending statements above. Future scope remains
a separate decision; Milestones 1–5 retain their historical closure.

## Milestone 7: bounded integer-literal loops and transfers

### 7.1 Approval and baseline

The user explicitly approved implementation of literal endpoints first on
2026-10-31. Spec 007 and its implementation brief record the approved contract.
HEAD verified as `0b441cdcab8acabc83a21dd1a8d7800c055e1c3f`; working tree was
clean. No spec/brief existed during planning. Milestones 1–6 remain closed.

### 7.2 Investigation observations (not production implementation)

Inspected the disposable 16d3248d Probe/DetailProbe sources and logs: 17 baseline
cases, 11 additional frontend cases, 980 standalone Java/oracle comparisons.
Genuine Range<Integer>/Integer identities, aliases, grouping, frontend transfer
errors and post-guard identities were observed. Baseline rejects ForStatement;
the hand-written control produced the intended acceptance output. These are
investigation results, not a working generated Ceylon range implementation.
Full production suites were not rerun during planning.

### 7.3 Implementation progress

Approval recorded before production changes. A and B are implemented in the
three scalar backend classes. Explicit invocation-owned Loop identities target
transfers; finally-protected stacks unwind after nested/rejected loops and each
function. Original syntax admits only direct range inputs and excludes loop-else.
Typed admission verifies genuine models and literal shapes, reuses original
literal lowering, then computes the exact endpoint distance with BigInteger.
The IR carries long endpoints and an identity-bound Integer iterator, without a
Range value kind. Emission uses deterministic labels, a private cursor/more flag,
a final per-iteration binding and a Java for-update path for advancement.
Existing nullable capture/view lowering, barriers, maps and canonical type
registration remain. Checker, pipeline, imported flow/guard construction,
compiler, javac file manager and publication were traced and remain unchanged.
No grammar/bootstrap/model/API/dependency changes or legacy imports were needed.

Focused A validation passed 3 tests (`build/m7-a-focused.log`). Initial B validation
passed 37 of 38 selected tests; its one failure was a new fixture referring to
an exists-initializer name in its else branch, where the frontend correctly
reports it out of scope. The fixture now forwards the nullable source instead;
no frontend rule or assertion was weakened. Log: `build/m7-b-focused.log`.
The corrected B suite passed 12 tests, including 196 generated small-span
comparisons against a BigInteger oracle (`build/m7-b-focused-2.log`). An added
mixed range/exists nesting case passed separately (`build/m7-b-focused-3.log`).
Only superseded literal-range and while-transfer exclusions were replaced with
loop-else, stepping and broader-iterator neighbors. Clean validation and new
copied-distribution loop acceptance have passed; README now describes verified
behavior and reproduction commands.

### 7.4 Executed implementation validation (2026-10-31)

Windows, Temurin 25.0.4.1+1, pinned Gradle 9.2.1. From this directory:

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME/bin/java.exe" -version
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3
pwsh -NoProfile -File scripts/verify-loops.ps1 -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
python specs/experiments/006-nullable-text/run.py --jdk $env:JAVA_HOME
```

The clean build passed **200 tests** (101 frontend, 69 JVM, 30 CLI), with zero
failures/errors/skips; all 24 tasks executed in 5m 39s. Existing dependency,
annotation, generated-name, source-discovery, source-map, internal-failure and
publication regressions remain passing. Log: `build/m7-clean-check.log`.

The new production loop runner passed **35 processes** with copied five-JAR
compiler distributions, directory/JAR dependency inputs and separate runtime
launches. Both class-directory and application-JAR runs print exact stdout
`written: 2\nreads: 5\n` and write exact UTF-8 bytes `1:alpha\n3:beta\n`.
Checking/compilation perform no facade effects. Only Program.class is packaged;
missing runtime dependencies retain ordinary JVM linkage failure. Located
unsupported/overflow cases in unused code never publish applications. Source
maps include the range and all three transfers. Log:
`build/m7-loops-acceptance-2.log`; evidence:
`build/acceptance-loops/20261031-200427-3337dc3d/`.
The initial runner failed its own line-number assertion (expected closing-brace
line 14 instead of continue line 13); the generated map was correct. Corrected
only that assertion and reran the complete runner. Initial log/evidence:
`build/m7-loops-acceptance.log`, `build/acceptance-loops/20261031-200405-dfa23c83/`.
No production changes followed the successful clean regression.

M6 nullable acceptance passed **26 processes** again with production staged JARs.
Log: `build/m7-nullable-acceptance.log`; evidence:
`build/experiments/006-nullable-text/20261031-200520-2adb4bf6/`.
Production interop acceptance passed **190 processes** again, using its copied
five-JAR distribution, directory/JAR inputs, separate runtime roots and existing
isolation/publication/input policies. Log: `build/m7-interop-acceptance.log`;
evidence: `build/acceptance-java-interop/20261031-190521-e14b0515/` (UTC timestamp).
The nullable and interop runners used separate evidence directories and ran
concurrently after clean validation and compiler staging.

Useful planning probes were preserved under `specs/experiments/007-bounded-loops`
with reproduction notes; acceptance does not require disposable build artifacts
or the sibling checkout. Inspection found no sibling paths in production build,
backend or semantic orchestration; copied distributions execute from isolated
working directories. No OS-enforced filesystem/network audit or other-platform
validation is claimed. Dynamic ranges and extreme-span exception semantics
remain future design questions outside this approved distance bound.

### 7.5 Independent review

Milestone 7 is **closed after independent review** on 2026-10-31 within spec
007's bounded literal-loop contract. Review of the uncommitted implementation
against `0b441cd` found no actionable defects and required no production changes.
Inspected syntax/typed admission, literal normalization and distance limits,
loop/iterator identities, transfer emission, nullable guard interactions,
frontend flow checks and the unchanged compiler/publication boundary.

Independent Windows/Temurin JDK 25 validation from the project root:

- `gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3`
  passed **200 tests**, zero failures/errors/skips; all 24 tasks executed in
  **5m 41s**. Log: `build/review-m7-clean.log`.
- `python specs/experiments/007-bounded-loops/run.py --jdk <JDK-home>` passed
  **35 copied-distribution processes**, including directory/JAR dependencies,
  exact output/report bytes, source maps and no-publication rejection.
  Log: `build/review-m7-loops.log`.
- `python specs/experiments/006-nullable-text/run.py --jdk <JDK-home>` passed
  **26 copied-distribution processes**. Log: `build/review-m7-nullable.log`.
- Supplementary probes passed **5 processes**, covering grouped signed radix
  endpoints, minimum-value negation, singleton zero, exact maximum distance,
  repeated-sign rejection and radix-based excessive-distance rejection.
  Log/script: `build/review-m7-extra.log`, `build/review-m7-extra.py`.
  The initial probe incorrectly expected the CLI to print the diagnostic origin;
  corrected that probe assertion to check the actual message/location and reran.
- `git -c core.whitespace=cr-at-eol diff --check` passed.

The separate 190-process interop runner was not rerun during review; its
implementation evidence remains in §7.4. No other-platform or OS-enforced
filesystem/network isolation validation is claimed. Only review status/evidence
documentation changed; no commits, publication or delegation occurred. This
section supersedes historical M7 review-pending statements in the handoff and
experiment notes. Milestones 1–6 and their closure evidence remain intact.

## Milestone 8: investigations and bounded reference-object execution

### 8.1 Planning status and recommendation (2026-10-31)

**Proposed, not approved. Planning and investigation only; no production changes.**
HEAD and status were verified before work: clean
`eead4df16886933145a3a30ea751d3a5eaef7850`
(`feat(jvm): support bounded integer loops and loop transfers`). M1–7 closure and
earlier acceptance evidence remain intact. No commits, delegation, publication
or other-chat contact occurred. README remains implemented-use documentation.

Read AGENTS, PLAN, README, specs 003–007 and relevant frontend/backend/interop
sources, plus the sibling's architectural map and selected legacy code as
read-only reference at `060c4faecbcf0f334565832354683b4bb1d31e2c`.
Compared three coherent candidates: native text filtering, dynamic Integer
endpoints, and nullable String default expressions. Recommend the text filter:
exact String.empty, startsWith(String), endsWith(String), contains(String) uses
over the existing Java String carrier and genuine language declaration identities.
The frontend signatures remain broader (List<Anything>/Object); executable
actuals would be restricted to non-null String. The proposed application selects
nonretryable disk errors while existing M6/M7 code handles nullable reads/transfers.

The complete contract, costs/risks, exclusions, diagnostics, lowering sequence,
dependency boundary and proposed acceptance matrix are in
[spec 008](specs/008-text-predicates.md). The source trace, reproducible probes and
unresolved dynamic-span decisions are in the
[investigation record](specs/experiments/008-text-predicates/README.md).
No grammar/model/analyzer/runtime/dependency or public API change is expected;
there is no approval to expand those boundaries if implementation finds otherwise.

### 8.2 Observed investigation evidence

Commands executed from this directory on Windows/Temurin 25.0.4.1+1:

```powershell
git status --short
git rev-parse HEAD
java -version
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/008-text-predicates/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
```

Offline staging passed with 14 actionable tasks up to date. The preserved runner
passed four processes; evidence is at
`build/experiments/008-planning/5a5731d9/` with commands and logs. Fourteen actual
frontend/backend cases passed their investigation assertions: 13 successful
checks, one semantic optional-receiver rejection, one successful M7 literal-loop
compilation and 13 expected compilation rejections without publication. The new
candidate checks but does not compile under M7. The generated literal control
printed 3, 2, 1. The preliminary direct model probe passed the same 14 cases;
its log remains at `build/experiments/008-planning/models.log`.

Standalone Java controls passed 144 endpoint-pair arithmetic comparisons against
BigInteger, 62 complete spans of at most seven elements, three endpoint-order/
exception traces, 121 String-pair comparisons and five additional String checks.
The hand-written filter printed selected=1 and reads=7 and wrote exact UTF-8
`ERROR disk full\n`. Checking/compilation created no report. These standalone
results do not establish generated Ceylon execution for any proposed feature.
No enormous span was executed. No failed executable probe occurred.

Source inspection and probes confirm genuine String member/Range<Integer>
identities, broad predicate formals, DefaultOp's optional/unchecked left handling,
nonempty-range flow, and present/else/post-guard nullable models. Outside M7's
bound, legacy optimized loops check offset(last,first), while generic iteration
checks offset(current,last) before yielding. MIN..0 and 0..MIN have opposite
initial overflow outcomes in those paths. Source-derived behavior was checked
with standalone arithmetic, not by building/executing the legacy runtime.

No full clean regression or copied-distribution/JAR acceptance was rerun during
planning; M7's historical results remain §7.4–7.5. No OS-enforced filesystem/network
isolation or other-platform claim is made. Build/probe inputs do not use the
sibling checkout; only deliberate source investigation read it. No legacy code
was imported; production sources, dependencies and IMPORTS remain unchanged.

### 8.3 Approval and handoff

- [x] Compare useful candidates and trace models, AST, flow and backend dependencies.
- [x] Investigate dynamic endpoint evaluation, side effects, exceptions, snapshots,
  direction, extreme values and overflow without changing M7's distance bound.
- [x] Preserve reproducible planning probes and write proposed spec 008.
- [ ] User approves or revises the four-predicate, String-only execution scope,
  including the pinned native-JVM text matching behavior and filter acceptance.
- [ ] After approval, implement focused admission/lowering/emission and production
  acceptance; preserve whole-batch rejection, null snapshots, names/maps and safe
  publication. Run existing regression/acceptance suites and record actual results.
- [ ] Independent review and closure, separate from implementation validation.

Dynamic bounds remain excluded: no new runtime failure, proof analysis or
extreme-span semantics was chosen. Nullable fallback, broader text operations,
collections and general member/Java access remain separate scope decisions.

### 8.4 New investigation direction: complete language-library reuse

After discussing the existing native String implementations, the user requested
instructions for a comprehensive investigation into reusing the legacy language
library wholesale, accepting prerequisite language-feature work first. Prepared
[language-library-reuse-investigation.md](specs/language-library-reuse-investigation.md)
as a reusable task brief. **At preparation time the broad investigation had not
yet been executed; the subsequent investigation is recorded in §8.5.**

The brief requires a complete source/dependency and bootstrap inventory, actual
compiler/runtime ABI tracing, JDK 25 experiments using real implementations,
frontend/model integration analysis, an architecture comparison, and staged
milestones leading to full JVM language-library coverage. It explicitly separates
calling existing runtime code from compiling the library's own Ceylon sources.
Any necessary runtime, ABI, bootstrap or executable-scope changes remain proposals
requiring approval; this direction does not authorize production changes.

The four-predicate proposal and §8.1–8.3 evidence are preserved as the earlier
candidate investigation, but its implementation handoff is parked pending this
broader inquiry. No final M8 feature has been approved. HEAD remains eead4df;
the existing uncommitted planning files were preserved. Only documentation was
changed while preparing these instructions; no experiments or production tests
were run in this preparation step.

### 8.5 Complete JVM language-library investigation (2026-10-31)

**Investigation and planning completed; production scope and architecture remain
proposed, not approved.** Followed
[the investigation brief](specs/language-library-reuse-investigation.md).
Verified Fenix HEAD `eead4df16886933145a3a30ea751d3a5eaef7850` and legacy revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`. Preserved the pre-existing PLAN changes,
spec 008, its six probe files and the brief. No production sources/builds/dependency
policy, README implemented support, IMPORTS, commits or earlier milestone evidence
were changed. No delegation, publication or other-chat contact occurred.

Deliverables:

- [Recommendation, boundary, bootstrap/ABI/frontend analysis and complete staged
  roadmap](specs/language-library-reuse-report.md), including six concrete approval
  decisions and preservation requirements for M1–7.
- [Proposed replacement M8 specification](specs/008-reference-objects.md): required
  source construction, formal-interface dispatch and immutable properties; no
  runtime import or binary-compatibility claim. Original String proposal remains
  parked and unchanged.
- [Experiment sources, reproduction, failure history and evidence](specs/experiments/language-library-reuse/README.md).
  Machine-readable source/provenance inventory, real semantic graph/SCCs, anchored
  mixed-build group graph and per-source AST feature counts are linked there.

Observed on Windows/Temurin 25.0.4.1+1, with Gradle 9.2.1:

- 726 pinned source/resource/reference entries inventoried. Complete language
  boundary: 223 non-descriptor Ceylon sources, seven descriptors, 163 runtime Java
  sources (one IDE launcher outside target); eight wrappers regenerate from one
  template, matching checked-in text after newline normalization.
- 78 unchanged metadata/getter/capture helper sources compile under ordinary javac
  and an independent disposable Gradle build. Actual capture/reference/annotation
  controls pass; jdeps reports java.base. This is a foundation, not a language runtime.
- 312 model/common/old-classfile-reader sources compile with javac; jdeps reports
  java.base,java.logging. Actual JDKUtils execution misidentifies host 25 as JDK7.
  The old reader is diagnostic evidence, proposed for replacement, not imported.
- Full String.java fails with 749 javac errors / 50 distinct missing-symbol labels.
  The 475-source Java closure fails with 5,932 / 168; replacing the template's
  obsolete Generated import removes 16 errors, leaving 5,916 / 167. Missing
  generated Ceylon classes dominate; cascading counts are not independent defects.
  No stub bodies/types or historical binary seed were added.
- Two explicitly extracted unchanged String leaf method bodies pass Unicode,
  empty/control/surrogate/null checks. Full boxed String/Character/List dispatch,
  generic runtime iteration, Callable, Exception and metamodel execution remain
  blocked by the missing generated closure, not reported as passed.
- Actual frontend checks all 223 library sources with zero backend-neutral errors;
  JVM backend selection produces 157 errors across 13 files requiring real JDK
  signatures. Eight representative user cases check but are correctly rejected
  by the unchanged executable backend without publication.
- Actual semantic graph: 223 nodes, 5,281 source/target/symbol edges, 1,600 file
  edges, 67 SCCs (largest 150). The separately curated mixed-build graph has
  18 groups, 29 anchored edges and a nine-group main SCC. These are explicitly
  not a minimal class-level executable closure or complete native-body graph.
- Existing scalar squares compile through copied five-JAR production distribution
  and run alongside the foundation JAR: exact lines `sum of squares: 55`, `true`,
  `-2`, `-1`; application jdeps remains java.base. Full-runtime coexistence is unproved.

Reproduction uses `inventory.py --legacy <explicit-checkout> --snapshot <new-dir>
--inventory <json>` once to read pinned git objects, then `run.py --snapshot
<copied-snapshot> --jdk <JDK-home>` without sibling inputs. Detailed commands,
process exits/stdout bytes, javac argfiles, artifact hashes, diagnostic logs and
development corrections are in the experiment record and fresh directories under
`build/experiments/language-library-reuse/`. No root clean or full production
regression suite was rerun; historical M7 results are preserved, not relabeled.
There is no OS-enforced filesystem/network isolation or cross-platform claim.

Recommendation: retain the complete target including serialization, process,
resources/services and metamodel; reuse legacy boundary conventions where they
reduce implementation-source changes, without a binary-compatibility requirement, and retain the current
unboxed scalar path; prefer source-driven mixed generation with no seed/fork.
Approve bounded M8 object lowering separately. Runtime packaging/input policy,
ABI agreement, trusted JVM-native JDK symbols and explicit local metamodel/resource/
service registration are material later decisions. No language-semantic change
or expansion of M7 extreme-range behavior is approved or proposed implicitly.


### 8.6 Approved reference-object implementation (2026-10-31)

User authorized specs/008-reference-objects.md, superseding its proposal status.
Baseline HEAD is eead4df16886933145a3a30ea751d3a5eaef7850. Pre-existing
AGENTS/PLAN edits and untracked proposals/investigations are preserved. No commits,
delegation, publication or other-chat contact are authorized. Independent review
and milestone closure remain pending. The parked String predicates and later
library/runtime roadmap remain excluded.

Production implementation extends the existing admission/lowering/Java emission
path. The fresh source graph owns exact reference identities, scalar constructor
state, formal members and resolved refinement groups. Reference carriers join the
existing scalar set through a sealed type representation; no Object erasure or
counterfeit language types are used. Classes/interfaces are private static nested
types inside Program, with private final fields and generated getter/method names.
Required constructor arguments and receiver/argument calls retain ordinary Java
left-to-right evaluation and abrupt completion. Computed getters are invoked per
source read. All supplied members/bodies undergo admission before any emission.

Physical refinement signatures must match; covariance needing bridges is rejected.
The frontend remains the semantic authority, including unrelated duplicate formal
members, missing implementations, visibility and immutable assignments. Nullable
objects, reference constructor state, runtime members, object stringification and
equality, generic/default/inherited bodies and all other spec exclusions stay
unsupported. Existing nullable String carriers, captures and loop lowering remain.

Every nested binary is checked against the complete prepared dependency index
before emission, alongside the existing early Program collision. Generated source
reference roots are registered with the existing file-manager isolation; internal
$t/$b names cannot capture admitted package prefixes. All classfiles use the same
source-map/staging/JAR packaging and all-or-nothing publication path. Dependency
fingerprints, empty javac source/module/processor paths, annotation processing
policy and nonreplacing retry behavior are unchanged. No new imported sources,
semantic/bootstrap/model/dependency artifacts, compiler CLI flags or runtime were
added; IMPORTS is unchanged. No production sibling-checkout dependency was found
by source inspection; the copied-distribution executions use only local inputs.
No OS-enforced filesystem/network audit or cross-platform validation is claimed.

Focused development commands/results:

- `gradlew.bat :jvm:compileJava --offline --console=plain` initially failed because
  the common AST MemberOrTypeExpression base has no type-argument accessor. Using
  the actual StaticMemberOrTypeExpression base corrected this compile-time error.
  Log: `build/m8-compile.log`.
- `gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest' --offline --console=plain`
  first passed 3 execution tests (concrete state, exact acceptance, methods/getters).
  The expanded run passed 10/11: the proposed two unrelated interfaces declaring
  identical formals are rejected by the real frontend as ambiguous. Replaced the
  invalid positive with compatible disjoint formals, retained the ambiguous case
  as a semantic negative, and did not change the analyzers or language semantics.
  Logs: `build/m8-focused-1.log`, `build/m8-focused-2.log`.
- `gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest' :cli:prepareCompiler --offline --console=plain`
  passed all 12 then-current object tests in 1m 27s. Added a thirteenth test for
  void interface dispatch, exact class parameters and canonical annotation aliases,
  plus additional multi-argument constructor ordering/failure assertions before
  the clean regression. Log: `build/m8-focused-3.log`. Focused logs/results were
  also preserved outside Gradle clean targets under
  `specs/experiments/008-reference-objects/build/development-evidence/` (ignored).

Only superseded class/interface negatives became generic class/interface negatives;
original-syntax/bootstrap-separation fixtures use still-excluded object declarations.
No tests or unrelated exclusion assertions were disabled. The scalar acceptance
runner has an optional `-SkipBuild` switch to reuse a just-completed clean offline
check/prepareCompiler; its default still runs that clean build.

Executed copied-distribution acceptance:

- `python specs/experiments/008-reference-objects/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **32 processes**. Exact Label/Named output was `ready` plus newline in
  separate class-directory and executable-JAR JVMs; jdeps reported java.base only.
  Verified nested binary inventory/maps, cross-file/package aliases and two
  implementations, computed getter effects, receiver/argument order, nullable
  state snapshots, directory/JAR Java inputs and whole-batch no-publication
  rejections. Evidence: `build/acceptance-reference-objects/20261031-232318-38177eb9/`;
  log: `build/m8-objects-acceptance.log`.
- The four new README object compile/run/package/run commands were also executed
  directly against `build/label-app` and `build/label-app.jar`; both application
  launches printed `ready` and exited 0.
- `python specs/experiments/006-nullable-text/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **26 processes**. Evidence:
  `build/experiments/006-nullable-text/20261031-232657-0dfc1663/`;
  log: `build/m8-nullable-acceptance.log`.
- `python specs/experiments/007-bounded-loops/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **35 processes**. Evidence:
  `build/acceptance-loops/20261031-232657-1f785030/`;
  log: `build/m8-loops-acceptance.log`.

The first clean offline run executed all 24 tasks in 7m 9s: 212/213 tests passed.
The new thirteenth fixture renamed the shared annotation to expose but still used
shared on its entry; the checker correctly left that entry unshared. Corrected
only the fixture to use expose, then
`gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest.voidDispatchReferenceParametersAndAnnotationAliases' --offline --console=plain`
passed in 6s. Logs: `build/m8-clean.log`, `build/m8-void-alias-focused.log`;
first-clean reports/log are also preserved in the development-evidence directory.
The final clean offline regression passed with that correction (details below).

`pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
passed **190 processes**, retaining copied-distribution, directory/JAR, hostile
names, annotation/processor/source isolation, input/fingerprint, failure and
publication checks. Evidence:
`build/acceptance-java-interop/20261031-222706-55529719/` (UTC timestamp);
log: `build/m8-interop-acceptance.log`. The interop/nullable/loop runners used
separate evidence roots and staged production artifacts; they overlap in time
with regression tests. Only the test fixture changed after that production build.

No specification boundary changes have been needed. Independent review and milestone closure remain
pending; this does not establish a runnable language library or a stable binary ABI.

Final implementation validation on Windows/Temurin 25.0.4.1+1:

- `gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3`
  passed **213 tests**, zero failures/errors/skips, in **7m 49s**; all **24 tasks**
  executed. The 13 new object tests pass alongside all existing regressions.
  Log: `build/m8-clean-final.log`; machine-readable counts/suite names:
  `build/m8-final-test-counts.json`. No production changes followed that build.
- `pwsh -NoProfile -File scripts/verify-jvm.ps1 -SkipBuild -JdkHome 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed scalar class-directory and executable-JAR execution, java.base inspection,
  hello, Windows sharing-denied input and runtime dependency inspection, reusing
  the clean result above. Evidence:
  `build/acceptance-jvm/20261031-223926-4a624f4e/` (UTC timestamp);
  log: `build/m8-scalar-acceptance.log`.
- Expanded the object runner to cover named/value constructors, explicit setters,
  safe navigation, type tests, super access, serialization and dynamic interfaces.
  Inspection of the first expanded run found that `dynamic interface Box {}` was
  malformed syntax; corrected it to the grammar's `dynamic Box {}` and added an
  assertion forbidding parser failures in these supported-looking neighbors.
  The corrected runner passed **40 processes**, with located execution-admission
  diagnostics for all 22 neighboring mixed batches, no publication and no internal
  javac failures. Command is the same object runner/JDK command recorded above.
  Final evidence: `build/acceptance-reference-objects/20261031-233559-2238e779/`;
  log: `build/m8-objects-final-corrected.log`. Earlier expanded evidence/log remain
  at `build/acceptance-reference-objects/20261031-233406-44616c56/` and
  `build/m8-objects-final.log`; they are not relabeled as final admission evidence.
- Every entry in the five staged compiler JARs matches the copied distribution's
  bytes. SHA-256 and entry-equality report:
  `build/m8-distribution-fingerprints.json`. The copied acceptances therefore test
  the final production implementation despite the test-fixture-only correction.
- `git -c core.whitespace=cr-at-eol diff --check` passed. HEAD remains
  `eead4df16886933145a3a30ea751d3a5eaef7850`. No commits, external publication,
  delegation, agents or other-chat contact occurred. Pre-existing planning and
  investigation files and M1–7 evidence remain.

Implementation and validation are complete within spec 008, with **no scope
or specification departures**. The source graph admits exact physical refinement
signatures; covariant/reference bridge execution remains excluded, and unrelated
ambiguous duplicate formals remain frontend errors. The original language library,
generic/reified ABI, inheritance, runtime and broader Java access remain future
work. **Independent review and milestone closure are pending.**

Independent review entry points: `specs/008-reference-objects.md`,
`jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/{ScalarIr,ScalarLowering,JavaEmitter,CeylonJvmCompiler}.java`,
`jvm/src/test/java/org/eclipse/ceylon/fenix/jvm/ReferenceObjectCompilerTest.java`,
`specs/experiments/008-reference-objects/{README.md,run.py,candidate.ceylon}`,
README and the optional scalar runner switch. The new test/runner/spec files are
untracked and must be included when reviewing the working tree; no git staging
or commit was performed.

#### M8 review correction: omitted default arguments (2026-10-31)

Review found that valid source calls omitting defaulted constructor, instance
method or formal-interface method arguments reached `consumeArguments()`'s exact
arity assertion, even after the unsupported declaration had been diagnosed.
This produced an internal failure / CLI exit 3 instead of execution-admission
diagnostics. The shared constructor/member argument consumer now checks the
resolved target parameters for defaulted/sequenced shapes before asserting exact
arity. Those shapes produce source-located UNSUPPORTED diagnostics at the call;
the internal arity failure remains for inconsistent required-parameter models.
There is no new exception catch, default evaluation or expansion of spec 008.

Added three focused API regressions and three copied-distribution CLI regressions,
each checking calls both before and after their declarations. API tests assert
UNSUPPORTED at the exact invocation source/line/column, empty artifacts, no output
directory, and fail-fast emission/publication hooks. CLI tests assert located
diagnostics, exit 1, empty stdout, no output directory and no staging artifacts.
Existing declaration-only defaulted/sequenced negatives and internal-failure
exit-3 tests remain. Existing working-tree implementation/planning changes were
preserved; this correction changes only ScalarLowering, the two test files and PLAN.

Commands executed from the project root on Windows/Temurin 25.0.4.1+1:

- Before the production fix,
  `gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest.omittedDefault*' :cli:test --tests '*CompileCommandTest.omittedDefault*' --continue --offline --console=plain`
  reproduced all three API internal arity failures and all three CLI exit-3
  failures (six failing tests; build failed as expected in 18s).
  Log: `build/m8-review-before.log`; XML snapshots:
  `build/m8-review-evidence/{jvm,cli}-before.xml`.
- After the fix,
  `gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest' :cli:test --tests '*CompileCommandTest' :cli:prepareCompiler --offline --console=plain`
  passed **16 API + 9 CLI tests**, zero failures/errors/skips, in **2m 17s**.
  Compiler JARs were rebuilt/staged. Log: `build/m8-review-focused.log`;
  XML snapshots: `build/m8-review-evidence/{jvm,cli}-focused.xml`.
- `python specs/experiments/008-reference-objects/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **40 processes** using a copy of the rebuilt/staged compiler, including
  separate JVM execution, nested binaries, java.base, executable JAR and
  whole-batch rejection. Evidence:
  `build/acceptance-reference-objects/20261031-234744-dd9492a0/`;
  log: `build/m8-review-acceptance.log`.
  After clean rebuilding/staging, all entries in all five compiler JARs match
  that copied distribution. Report:
  `build/m8-review-evidence/distribution-entries.json`.
- `gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --parallel --max-workers=3`
  passed **219 tests**, zero failures/errors/skips, in **6m 48s**, with all
  **24 tasks executed**, including clean regeneration and compiler staging.
  Log: `build/m8-review-clean.log`; suite counts:
  `build/m8-review-evidence/full-test-counts.json`.
- `git -c core.whitespace=cr-at-eol diff --check` passed. No commits or unrelated
  source changes were made for this correction.

Independent review of this correction and milestone closure remain **pending**.
Defaulted/sequenced execution, the original library runtime and the broader
language/runtime roadmap remain excluded; no specification changes were made.

### 8.7 Independent M8 review and closure (recorded 2026-11-01)

**Milestone 8 is closed after independent review within spec 008.** Review found
one P2 admission defect: omitted defaulted constructor, instance-method and
formal-interface arguments caused an internal arity exception / exit 3. The
correction in §8.6 was independently reviewed and verified; no outstanding or
additional M8 findings remain. Historical M8 review-pending statements above are
superseded by this closure.

Independent follow-up validation ran on Windows/Temurin 25.0.4.1+1 from the
project root on 2026-10-31:

- `gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest' :cli:test --tests '*CompileCommandTest' :cli:prepareCompiler --offline --console=plain`
  passed **16 object API tests + 9 CLI tests**, zero failures/errors/skips, in
  **2m 28s**. The regression cases cover calls before and after declarations,
  located UNSUPPORTED diagnostics, exit 1 and no emission/publication.
- `python specs/experiments/008-reference-objects/run.py --jdk 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'`
  passed **40 copied-distribution processes**. Evidence:
  `build/acceptance-reference-objects/20261031-235747-6a702ce4/`.
- Six supplementary source probes compiled in separate CLI processes. Inherited
  defaults through concrete and unqualified calls, and explicitly supplied
  defaulted constructor/method arguments, all produced located unsupported
  diagnostics and exit 1. Mutual instance-method recursion and nullable-text
  interface dispatch compiled and executed in two separate JVMs with exact
  outputs `8` and `ok`/`empty`, respectively. Evidence:
  `build/m8-review-followup/56e4a5b1/`.
- `git -c core.whitespace=cr-at-eol diff --check` passed.

The implementor's **219-test clean offline build** and distribution-entry
comparison in §8.6 were inspected as implementation evidence; the independent
review did **not** rerun the full clean suite. The earlier 190-process Java
interop, 26-process nullable-text, 35-process loop and scalar acceptances remain
implementation evidence, not newly executed independent results. No production
source was changed during review.

Closure establishes the bounded source-object/interface prerequisite only.
Defaulted/sequenced execution, generics, broader inheritance, the original
language runtime, a stable library ABI, other platforms and OS-enforced
filesystem/network isolation remain outside this acceptance. The documentation
update records the completed review; it does not authorize M9 or later runtime
architecture decisions.
