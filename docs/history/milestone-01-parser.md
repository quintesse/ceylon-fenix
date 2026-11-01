# Milestone 01 Parser

Historical record moved from PLAN.md on 2026-11-01. Section numbers and
evidence are preserved; only relative Markdown link destinations were adjusted.
Statements about pending work describe their recorded time and may be superseded
by later entries. Use [current PLAN](../../PLAN.md) for current status and next work.
Commands and inline file/evidence paths remain relative to the project root.
Old references such as “PLAN §8.7” refer to these original numbered sections;
use the [history index](README.md) to locate another milestone.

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
