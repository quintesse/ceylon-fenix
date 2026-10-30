# Ceylon Fenix

Ceylon Fenix is a revival project: make Ceylon practical to use, build, and maintain with modern toolchains. It preserves the language and reuses proven compiler code while removing dependence on obsolete infrastructure: custom archives, automatic module repositories, JBoss Modules, and the forked Java compiler. The direction is ordinary JARs and Java classpath/module-path inputs, with Maven, Gradle, or the caller assembling dependencies.

The project lives in `ceylon-fenix`; JDK 25 is the baseline. Parsing, source-only typechecking and bounded scalar JVM application generation work today. Binary dependency loading remains future work. Milestone 3 passed independent acceptance review and closed on 2026-10-30; see PLAN section 3.7.

The frontend provides syntax parsing and source-only semantic checking. `parse.java` remains syntax-only: unresolved names/imports are accepted and literals are not normalized. `typecheck.java` builds and checks declaration/type models using its embedded language sources. Neither command generates executable code or discovers/downloads Ceylon dependencies.

Install a local JDK 25 and set `JAVA_HOME` to its installation directory (and put its `bin` on `PATH`). Confirm `java -version` reports 25. No automatic JDK download is configured. The tested Windows installation is Temurin 25.0.4.1+1; no global environment changes are needed.

From this directory, in PowerShell:

```powershell
.\gradlew.bat clean check :cli:prepareParser
java --class-path "cli/build/parser/lib/*" cli/parse.java examples/hello.ceylon
```

On Unix use `./gradlew` for Gradle; the Java command is identical. Unix execution has not been tested here. Gradle 9.2.1 is pinned with the official distribution SHA-256. Maven Central provisions pinned ANTLR 3.5.2 and JUnit 5.14.1 dependencies during build setup. After provisioning, `--offline` works for Gradle. Parser execution needs only local staged JARs, the script, JDK 25, and a UTF-8 file.

`prepareParser` synchronizes exactly five JARs into `cli/build/parser/lib`: CLI, JVM backend, frontend, model, and `antlr-runtime`. It removes obsolete staged artifacts. Generator tooling and ST4 remain build dependencies. To relocate the CLI, copy that `lib` directory and the desired source launchers (`cli/parse.java`, `cli/typecheck.java`, `cli/compile.java`); use the copied `lib/*` as the classpath. No Ceylon distribution or user repository is needed.

The parser CLI accepts one file (any suffix), optionally preceded by `--ast`, or standalone `--help`. Exit codes: **0** accepted syntax/help, **1** syntax or lexer errors, **2** usage/input errors (including invalid UTF-8), **3** internal failure with exception details. Warnings go to stderr and permit success. Diagnostics are `path:line:column: error|warning: message`; positions are 1-based UTF-16 code units, with `?` for unknown positions. Terminal control characters are escaped.

To inspect the syntax tree:

```powershell
java --class-path "cli/build/parser/lib/*" cli/parse.java --ast examples/hello.ceylon
```

`--ast` reuses the existing `PrintVisitor` to print an indented tree with node kinds, identifiers, literals, and operators to stdout, without typechecking. It also prints a recovered tree for malformed input when available, while returning exit 1 and omitting the success summary. Diagnostics and warnings stay on stderr. Successful input still prints the usual success summary. Tree output is for human debugging; its layout and legacy tree locations are not a stable serialization format.

The Java API is `CeylonParserFacade.parse(String sourceName, String source)` or `parse(Path)` (throws `IOException`). `ParseResult.compilationUnit()` preserves the recovered, mutable AST. `diagnostics()` is immutable; `successful()` requires a root and no errors. Grammar child-node messages are collected without semantic visitors. Calls have independent parser state.

Generation inputs live in `typechecker/src/main/antlr`, `src/main/tree`, and `src/treegen`. Generated Java and generator classes stay under `build/`. `model` contains the real isolated type-model core required by AST signatures; it does not load dependencies. See [IMPORTS.md](IMPORTS.md) for provenance and adaptations.

Additional build acceptance (PowerShell, from this directory):

```powershell
pwsh -NoProfile -File scripts/verify-build.ps1
```

This runs clean tests, checks an offline up-to-date build, temporarily edits and restores all three generation-input kinds, requires broken lexical/syntactic inputs to fail, verifies Sync cleanup, and rebuilds restored inputs offline. Logs are in `build/acceptance/`; test reports are in `cli/build/reports/tests/test/` and `typechecker/build/reports/tests/test/`. The script restores input bytes in `finally` blocks; do not edit those inputs concurrently.

Tests launch the actual Java source script from separate temporary directories containing copied artifacts and a fresh user home. They do not enforce OS-level network denial. No Linux/macOS or full legacy-corpus compatibility claim is made.

To rerun all three project test tasks in separate Gradle worker JVMs:

```powershell
.\gradlew.bat :cli:test --rerun :jvm:test --rerun :typechecker:test --rerun --parallel --max-workers=3 --offline --console=plain --profile
```

This forces test execution while allowing compilation/staging prerequisites to stay up to date. It does not measure a clean build. Keep JUnit thread-level parallelism disabled; separate worker processes do not establish concurrent compiler API safety. No global Gradle settings are required. Historical and follow-up measurements are in PLAN sections 3.7–3.9.

The bounded performance follow-up measured this exact command at **142.2 s before (81 tests)** and **89.5 s after (84 tests)** on Windows/JDK 25, with all three test tasks executed and 17 prerequisites up to date in both runs. These are local observations; timings vary with scheduling, JIT and machine load.

## Source-only typechecking

Use the same `:cli:prepareParser` staging task and five-JAR classpath for both commands. The frontend JAR contains the exact 200-source language bootstrap and manifest. Each check validates that bundle through all semantic phases and constructs fresh invocation-owned models.

```powershell
java --class-path "cli/build/parser/lib/*" cli/typecheck.java examples/hello.ceylon
java --class-path "cli/build/parser/lib/*" cli/typecheck.java --source-root examples/packages examples/packages/run.ceylon examples/packages/helper/answer.ceylon
```

Supply every `.ceylon` file explicitly; directories are never searched. Without `--source-root`, all inputs belong to the default package. With it, relative parent directories define package identities. File operands remain relative to the process working directory. Inputs must resolve beneath the root; invalid package directories, duplicates, unreadable files, and malformed UTF-8 fail before analysis. `--help` describes usage.

Exit codes are **0** semantic success/help (warnings allowed), **1** source errors or unsupported constructs, **2** usage/input errors, and **3** internal/bootstrap failures. Diagnostics use the parser's escaped `path:line:column` format on stderr, with 1-based UTF-16 positions. Success summaries appear only on stdout. `--ast` and `--types` optionally replace the typechecker success summary with inspection output; they do not change analysis or exit codes.

To inspect only the supplied user sources:

```powershell
java --class-path "cli/build/parser/lib/*" cli/typecheck.java --ast examples/hello.ceylon
java --class-path "cli/build/parser/lib/*" cli/typecheck.java --source-root examples/packages --types examples/packages/run.ceylon examples/packages/helper/answer.ceylon
```

Use **one** output flag, once, before or after `--source-root`. Repeated/combined flags are usage errors (exit 2). Plain invocation retains its concise success summary. Inspection output has a source-name heading for each file, sorted by source name, with no extra success summary or bootstrap trees/declarations.

`--ast` reuses `PrintVisitor` with semantic annotations: expression/inferred types, resolved declarations/references, generic arguments, argument/parameter bindings and refinements. Attached diagnostic annotations are suppressed, so diagnostics still appear once on stderr. This is human-readable debugging output, not a stable serialization format.

`--types` walks user declarations in source order and uses their semantic models and existing type formatting. It reports values, functions, classes, interfaces and type aliases, nesting members/locals under their containing declarations. Function/constructor parameters stay in signatures; generic names, variance/default type arguments and multiple parameter lists are retained. `= ...` marks a defaulted parameter without reproducing its expression. `*`/`+` appended to a parameter name mark variadic zero-or-more/one-or-more parameters; their model sequence type is also shown (for example `String[] words*`). Functional parameter signatures retain their own parameter lists. Inferred value/function declarations use the original AST `value`/`function` syntax to add `[inferred]`, rather than guessing from the resulting type.

The compact report deliberately omits annotations/modifiers, generic constraint clauses, full inheritance clauses, setter/constructor entries and default-expression bodies; it is not a full Ceylon signature serializer. Synthetic narrowing declarations, anonymous declarations, imports and bootstrap declarations have no standalone rows. Null and unknown types are shown as `<unavailable>` and `<unknown>`; partly unknown compound types are labeled. Failed inference is marked `[inference unavailable]`, and missing declaration models are explicit. It never substitutes `Anything` for missing information.

With either flag, completed analysis containing source errors still exits 1 and labels output **incomplete: source errors**. If analysis did not complete, `--ast` labels available recovered trees **syntax-only; semantic information unavailable** (and handles absent trees); `--types` states that semantic information is unavailable instead of presenting untyped declarations. Usage/input failures stay at exit 2; bootstrap or report-traversal failures stay at exit 3. Output is buffered so a traversal failure does not publish an apparently completed report. Diagnostics remain on stderr in every mode.

The checker accepts functions, calls, arithmetic, strings/interpolation, booleans, optionals/narrowing, tuples, generic classes, and cross-package references among supplied sources. It diagnoses name/type/refinement/flow errors using the original analyzers. This is focused semantic support, not a complete language-conformance claim. Module/package descriptors, user native/backend-specific declarations, and dynamic constructs receive unsupported diagnostics. Packages under `ceylon.language` are reserved. Unused/deprecation analysis and warning suppression are not implemented.

The API is `CeylonTypechecker.check(List<SourceUnit>)` in `org.eclipse.ceylon.compiler.typechecker.semantic`. `SourceUnit(sourceName, packageName, source)` supplies an explicit label, package, and text, without filesystem lookup. A nonempty batch is required. Inputs and result lists are snapshotted; returned ASTs and models remain mutable and invocation-owned. The API parses fresh trees, so it never normalizes a caller's parser tree. `TypecheckResult.analysisCompleted()` distinguishes preflight rejection from completed analysis; `successful()` additionally requires no errors. Malformed source can retain null/recovered ASTs. Invalid API inputs throw `IllegalArgumentException`; damaged bootstrap resources throw `BootstrapException`, retaining source diagnostics. Unexpected Java visitor exceptions propagate as internal failures, and cache state is restored on exit.

Only explicitly supplied source packages and the embedded `ceylon.language` module are visible. Putting Java or Ceylon JARs on the launcher's classpath does not make their declarations available. Binary metadata loading, external module graphs, runtime packaging, and code generation require separate designs. No `.car`, CMR, JBoss Modules, legacy installation, or user repository is used.

Validation commands and observed results are recorded in [PLAN.md](PLAN.md), sections 2.4–2.5. Tests cover packaged bootstrap corruption, type models, batch ordering/isolation, semantic errors, and copied-distribution source launches, alongside every parser regression. Windows/JDK 25 is the exercised platform; offline execution and source/dependency inspection do not imply OS-enforced network isolation. Independent acceptance review remains a separate closure step.

## Bounded scalar JVM applications

`compile.java` consumes the same explicit source batch and embedded language bootstrap as the checker, then applies the stricter [Milestone 3 admission contract](specs/003-jvm-scalar-execution.md). The separate `jvm` subproject checks original syntax, lowers fresh typed trees using declaration identity into scalar operations, emits Java source, and invokes the standard JDK JavaCompiler API. The parser and semantic phases are unchanged. No compiler dependencies or Ceylon runtime are required by the generated application.

Supported execution is limited to Integer, Boolean and String; explicitly typed top-level functions (including recursion), required scalar parameters, initialized scalar locals, mutable-local assignment, return, Boolean if/else and while, the specified scalar arithmetic/comparison/logical operators, String templates, and scalar print. Built-in annotations/constants/types/print and import aliases use resolved declaration identity. The entire supplied batch must be admitted, including unused code. Classes, tuples, collections, optional values, member access, closures, generics, other control structures and all other excluded syntax receive diagnostics. `typecheck.java` retains its broader semantic scope.

Use the verified JDK explicitly. These commands run from the project root on PowerShell:

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
& "$env:JAVA_HOME\bin\java.exe" -version
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
java --class-path "cli/build/parser/lib/*" cli/compile.java --out build/squares-app --entry run examples/jvm/squares.ceylon
java --class-path build/squares-app/classes org.eclipse.ceylon.fenix.generated.Program
jdeps --print-module-deps build/squares-app/classes
jar --create --file build/squares-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/squares-app/classes .
java -jar build/squares-app.jar
```

Both executions print `sum of squares: 55`, `true`, `-2`, `-1` on separate lines. `jdeps` reports `java.base`. `examples/hello.ceylon` also compiles with `--entry run` and prints `Hello`. Choose a new output directory on subsequent compiles: the compiler refuses an existing file or directory and does not merge or replace its contents. `:cli:prepareCompiler` aliases the existing shared five-JAR staging task; `:cli:prepareParser` remains available.

CLI syntax:

```text
compile.java --out <new-directory> --entry <function-or-package::function>
             [--source-root <directory>] <file.ceylon>...
compile.java --help
```

The entry must be a shared, top-level, declared-void function with one empty parameter list. `run` selects the default package; `demo::run` selects package `demo`. Entry names use logical, normalized declaration names. Input/source-root rules and strict UTF-8 reading are shared with `typecheck.java`; the compiler never searches for files or dependencies. Each option is accepted once. Exit codes are 0 for success/help, 1 for source/admission/entry/codegen errors, 2 for invalid invocation/input/output or I/O failure, and 3 for bootstrap/internal/backend failures. Diagnostics go to stderr; a successful compile prints the output path and exact main class on stdout. Applications are never executed during compilation.

The public API is `CeylonJvmCompiler.compile(List<SourceUnit>, JvmCompileOptions)` under `org.eclipse.ceylon.fenix.jvm`, using `EntryPoint` and returning `JvmCompileResult`. Inputs and result lists are snapshotted; each invocation owns its frontend models. There is no concurrency guarantee. Invalid inputs throw IllegalArgumentException, I/O failures throw IOException, and unexpected compiler failures propagate as internal exceptions. Failed source results have no main class, artifacts or published output.

Compilation validates the complete input batch and options before admission. Original-syntax admission collects lexer/parser/grammar diagnostics across every file, including mixed malformed/unsupported batches. An error at that boundary returns those diagnostics plus original-syntax admission errors without semantic analysis or language bootstrap; later semantic/typed-admission/entry diagnostics are unavailable in that case. Otherwise the checker parses fresh trees and supplies diagnostics once. The ordinary typechecker behavior is unchanged; no bootstrap ASTs or models are cached.

Publication occurs only after successful javac compilation in a private sibling staging directory. Output contains `src/org/eclipse/ceylon/fenix/generated/Program.java`, `classes/`, and `source-map.tsv` (generated line, Ceylon source, line, column). javac uses release 25, empty application classpath/sourcepath/processor path, `-proc:none` and `-implicit:none`. Internal javac rejection retains diagnostics, source and mapping in a marked staging directory outside the requested output. Ordinary source failures publish nothing, and destination races cannot replace an existing output.

Integer literals are checked exactly with BigInteger, including the immediate decimal negative minimum special case. Operations use Java long wraparound, truncating division and signed remainder. String equality uses value equality; ordinary concatenation and templates use readable Java `+` expressions with scalar operands in source order and preserved numeric grouping. Large constant text uses a StringBuilder fallback to avoid javac constant-pool/concat-recipe limits. Generated string literals keep printable text readable, including Unicode. Quotes, backslashes, controls, format/line-separator characters and unpaired surrogates are escaped while preserving their values, including literal backslash-u text. A single literal segment over **60000 modified-UTF-8 bytes** is explicitly rejected as a backend size limit; the large-concatenation fallback prevents oversized folded constants. Nonconstant Boolean barriers preserve Ceylon flow behavior across Java reachability checks; nonvoid functions have a defensive unreachable epilogue after frontend flow validation.

Reproduce clean implementation acceptance (including class-directory execution, ordinary executable JAR packaging, java.base inspection and Windows sharing-denied input):

```powershell
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

Evidence stays under `build/acceptance-jvm`; generated applications stay under `build/`. Tests additionally use copied distributions, fresh homes, removed ambient Java option overrides, timeout-bounded execution, a hostile annotation processor, source and entry failures, output races and injected internal failures. See PLAN and spec 003 for observed counts/results. Windows/JDK 25 is the tested platform; OS-enforced network denial, other platforms, Ceylon runtime stack traces/debugger mappings, a permanent backend and reusable binary ABI remain unestablished. This produces closed scalar applications and makes no legacy binary-compatibility claim.

The acceptance suite combines source-launch integration with compiled command/helper tests. Repetitive option, report ordering, partial-report and input-error matrices call the real `Command.run` APIs in-process with captured stdout/stderr and explicit fixture paths. Actual source launches remain for all three scripts, copied distributions, source-root mapping, success/error exit categories, reports, corrupt resources and processor isolation; compile/run/JAR execution remains isolated. All 47 exclusion fixtures retain full compilation/no-artifact assertions and now also compare early rejection with direct syntax-admission diagnostics. Literal escaping retains its direct emitter-to-javac round trip, alongside source-level execution regressions. No fixtures were removed or tests disabled. The follow-up adds three JVM tests (81 → 84 total); independent review of that follow-up is pending.
