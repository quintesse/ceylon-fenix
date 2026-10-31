# Ceylon Fenix

Ceylon Fenix is a revival project: make Ceylon practical to use, build, and maintain with modern toolchains. It preserves the language and reuses proven compiler code while removing dependence on obsolete infrastructure: custom archives, automatic module repositories, JBoss Modules, and the forked Java compiler. The direction is ordinary JARs and Java classpath/module-path inputs, with Maven, Gradle, or the caller assembling dependencies.

The project lives in `ceylon-fenix`; JDK 25 is the baseline. Parsing, source-batch typechecking, bounded scalar JVM application generation and explicit local Java utility calls work today. Milestones 1–6 are closed after independent review (M6: PLAN 6.3). Milestone 7 adds bounded integer-literal range loops and break/continue and is closed after independent review (PLAN 7.5). Milestone 8 implements bounded source objects and formal-interface dispatch and is closed after independent review (PLAN 8.7).

The frontend provides syntax parsing and semantic checking of explicit sources and the bounded Java dependencies described below. `parse.java` remains syntax-only: unresolved names/imports are accepted and literals are not normalized. `typecheck.java` builds and checks declaration/type models using its embedded language sources. Neither command generates executable code or discovers/downloads Ceylon dependencies.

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

## Typechecking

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

Without dependency options, only explicitly supplied source packages and the embedded `ceylon.language` module are visible. Putting Java or Ceylon JARs on the launcher's classpath does not make their declarations available. Supported plain Java dependencies require the explicit option below. Ceylon binary metadata and named external module graphs remain separate designs. No `.car`, CMR, JBoss Modules, legacy installation, or user repository is used.

Validation commands and observed results are recorded in [PLAN.md](PLAN.md), sections 2.4–2.5. Tests cover packaged bootstrap corruption, type models, batch ordering/isolation, semantic errors, and copied-distribution source launches, alongside every parser regression. Windows/JDK 25 is the exercised platform; offline execution and source/dependency inspection do not imply OS-enforced network isolation. Independent acceptance review remains a separate closure step.

## Bounded scalar JVM applications

`compile.java` consumes the same explicit source batch and embedded language bootstrap as the checker, then applies the stricter [Milestone 3 admission contract](specs/003-jvm-scalar-execution.md). The separate `jvm` subproject checks original syntax, lowers fresh typed trees using declaration identity into scalar and source-reference operations, emits Java source, and invokes the standard JDK JavaCompiler API. The parser and semantic phases are unchanged. No compiler dependencies or Ceylon runtime are required by the generated application.

Supported execution includes Integer, Boolean, String and bounded nullable text (`String?`); explicitly typed top-level functions (including recursion), required parameters, initialized locals, mutable-local assignment, return, Boolean if/else and while, one positive text `exists` condition, direct bounded integer-literal range loops, nearest-loop break/continue, the specified scalar arithmetic/comparison/logical operators, String templates, and scalar print. Built-in annotations/constants/types/print and import aliases use resolved declaration identity. The entire supplied batch must be admitted, including unused code. Bounded source classes, formal interfaces and instance members are supported as described below. Tuples, collections, other optional types, general member access, closures, generics, other control structures and all other excluded syntax receive diagnostics. `typecheck.java` retains its broader semantic scope.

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
             [--source-root <directory>] [--java-dependency <jar-or-class-directory>]... <file.ceylon>...
compile.java --help
```

The entry must be a shared, top-level, declared-void function with one empty parameter list. `run` selects the default package; `demo::run` selects package `demo`. Entry names use logical, normalized declaration names. Input/source-root rules and strict UTF-8 reading are shared with `typecheck.java`; the compiler never searches for files or dependencies. `--out`, `--entry` and `--source-root` are accepted once; `--java-dependency` is repeatable. Exit codes are 0 for success/help, 1 for source/admission/entry/codegen errors, 2 for invalid invocation/input/output or I/O failure, and 3 for bootstrap/internal/backend failures. Diagnostics go to stderr; a successful compile prints the output path and exact main class on stdout. Applications are never executed during compilation.

The public API is `CeylonJvmCompiler.compile(List<SourceUnit>, JvmCompileOptions)` under `org.eclipse.ceylon.fenix.jvm`, using `EntryPoint` and returning `JvmCompileResult`. Inputs and result lists are snapshotted; each invocation owns its frontend models. There is no concurrency guarantee. Invalid inputs throw IllegalArgumentException, I/O failures throw IOException, and unexpected compiler failures propagate as internal exceptions. Failed source results have no main class, artifacts or published output.

Compilation validates the complete input batch and options before admission. Original-syntax admission collects lexer/parser/grammar diagnostics across every file, including mixed malformed/unsupported batches. An error at that boundary returns those diagnostics plus original-syntax admission errors without semantic analysis or language bootstrap; later semantic/typed-admission/entry diagnostics are unavailable in that case. Otherwise the checker parses fresh trees and supplies diagnostics once. The ordinary typechecker behavior is unchanged; no bootstrap ASTs or models are cached.

Publication occurs only after successful javac compilation in a private sibling staging directory. Output contains `src/org/eclipse/ceylon/fenix/generated/Program.java`, `classes/`, and `source-map.tsv` (generated line, Ceylon source, line, column). javac uses release 25, the validated explicit Java dependency classpath (empty by default), empty sourcepath/module path/processor path, `-proc:none` and `-implicit:none`. Internal javac rejection retains diagnostics, source and mapping in a marked staging directory outside the requested output. Ordinary source failures publish nothing, and destination races cannot replace an existing output.

Integer literals are checked exactly with BigInteger, including the immediate decimal negative minimum special case. Operations use Java long wraparound, truncating division and signed remainder. String equality uses value equality; ordinary concatenation and templates use readable Java `+` expressions with scalar operands in source order and preserved numeric grouping. Large constant text uses a StringBuilder fallback to avoid javac constant-pool/concat-recipe limits. Generated string literals keep printable text readable, including Unicode. Quotes, backslashes, controls, format/line-separator characters and unpaired surrogates are escaped while preserving their values, including literal backslash-u text. A single literal segment over **60000 modified-UTF-8 bytes** is explicitly rejected as a backend size limit; the large-concatenation fallback prevents oversized folded constants. Nonconstant Boolean barriers preserve Ceylon flow behavior across Java reachability checks; nonvoid functions have a defensive unreachable epilogue after frontend flow validation.

Reproduce clean implementation acceptance (including class-directory execution, ordinary executable JAR packaging, java.base inspection and Windows sharing-denied input):

```powershell
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

Evidence stays under `build/acceptance-jvm`; generated applications stay under `build/`. Tests additionally use copied distributions, fresh homes, removed ambient Java option overrides, timeout-bounded execution, a hostile annotation processor, source and entry failures, output races and injected internal failures. See PLAN and spec 003 for observed counts/results. Windows/JDK 25 is the tested platform; OS-enforced network denial, other platforms, Ceylon runtime stack traces/debugger mappings, a permanent backend and reusable binary ABI remain unestablished. This produces closed applications and makes no legacy binary-compatibility claim.

The acceptance suite combines source-launch integration with compiled command/helper tests. Repetitive option, report ordering, partial-report and input-error matrices call the real `Command.run` APIs in-process with captured stdout/stderr and explicit fixture paths. Actual source launches remain for all three scripts, copied distributions, source-root mapping, success/error exit categories, reports, corrupt resources and processor isolation; compile/run/JAR execution remains isolated. All 47 exclusion fixtures retain full compilation/no-artifact assertions and now also compare early rejection with direct syntax-admission diagnostics. Literal escaping retains its direct emitter-to-javac round trip, alongside source-level execution regressions. No fixtures were removed or tests disabled. The follow-up adds three JVM tests (81 → 84 total); independent review of that follow-up is pending.

## Bounded source objects

[Milestone 8](specs/008-reference-objects.md) supports top-level non-generic concrete
classes, required positional construction, shared immutable Integer/Boolean/non-null
String constructor properties, expression-bodied computed scalar getters, and required
instance methods. Formal-only source interfaces support direct satisfaction and dispatch.
Non-null source references may pass through immutable locals and source function/method
parameters/results; direct property reads and ordinary `this` use declaration identity.
Computed getters execute once per read, with receiver evaluation before arguments.

```powershell
java --class-path "cli/build/parser/lib/*" cli/compile.java --out build/label-app --entry run specs/experiments/008-reference-objects/candidate.ceylon
java --class-path build/label-app/classes org.eclipse.ceylon.fenix.generated.Program
jar --create --file build/label-app.jar --main-class org.eclipse.ceylon.fenix.generated.Program -C build/label-app/classes .
java -jar build/label-app.jar
```

Both executions print `ready` and a newline. Include every nested classfile when packaging;
the application needs only `java.base`. Generated classes/interfaces are private application
implementation details. No language runtime or separately importable Ceylon binary is produced.
Generics, user inheritance, default interface bodies, mutable/reference constructor state,
nullable objects, Object/Anything reference storage, object equality/stringification,
callable references, metamodels and Java instances remain excluded. Existing nullable-text
narrowing is required before possibly-null Java text enters non-null constructor state.

Reproduce object acceptance after staging with
`python specs/experiments/008-reference-objects/run.py --jdk <JDK-home>`.
For the existing scalar runner, `scripts/verify-jvm.ps1 -SkipBuild` reuses a just-completed
clean offline check/prepareCompiler run; omitting the switch still performs a clean build.
See PLAN §8.6 for implementation evidence and §8.7 for independent review and closure. M8 is closed within spec 008.

## Explicit local Java utility calls

`typecheck.java` and `compile.java` accept repeatable `--java-dependency <jar-or-class-directory>`. Each option supplies one local root. The compiler launch classpath still contains only its five JARs; dependencies must be supplied separately again when running the application. `parse.java` stays syntax-only and has no dependency option.

The supported owners are public final top-level nongeneric Java utility classes directly extending Object, with no interfaces and only public static nonnative methods accepting exact `long`, `boolean` or `java.lang.String`, and returning exact `long`, `boolean`, `java.lang.String` or `void` (specs 005/006). Every public/protected nonconstructor member is checked, even unused methods. Overloads, fields, instance methods, nested types, other signatures, throws clauses and JavaBean/reserved names are rejected. Only explicit class imports (including aliases) and direct calls are admitted; Java types, construction, callable values, wildcard/static imports and metamodel uses are outside this boundary. Private implementation members remain private. See [spec 004](specs/004-java-interop.md) for the exact naming and admission rules.

For the ordinary javac-built `demo.Numbers` fixture, from the project root (choose fresh output directories on reruns):

```powershell
$env:JAVA_HOME = 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
& "$env:JAVA_HOME/bin/java.exe" -version
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
$trial = 'build/java-example'
New-Item -ItemType Directory -Force "$trial/dependency" | Out-Null
& "$env:JAVA_HOME/bin/javac.exe" --release 25 -proc:none -d "$trial/dependency" specs/experiments/004-java-interop/fixtures/demo/Numbers.java
& "$env:JAVA_HOME/bin/jar.exe" --create --file "$trial/numbers.jar" -C "$trial/dependency" .
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/typecheck.java --java-dependency "$trial/dependency" specs/experiments/004-java-interop/program.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/compile.java --java-dependency "$trial/dependency" --out "$trial/dir-app" --entry run specs/experiments/004-java-interop/program.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path "$trial/dir-app/classes;$trial/dependency" org.eclipse.ceylon.fenix.generated.Program
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/typecheck.java --java-dependency "$trial/numbers.jar" specs/experiments/004-java-interop/program.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/compile.java --java-dependency "$trial/numbers.jar" --out "$trial/jar-app" --entry run specs/experiments/004-java-interop/program.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path "$trial/jar-app/classes;$trial/numbers.jar" org.eclipse.ceylon.fenix.generated.Program
```

Both application launches print `42`. Dependencies are not copied into application output. An application JAR can be packaged using ordinary `jar --create --file app.jar -C <app>/classes .`, then launched with `java -cp "app.jar;<dependency roots>" org.eclipse.ceylon.fenix.generated.Program`. Use `:` as the classpath separator on Unix. Omitting runtime roots produces the JVM's linkage error; private bytecode/resource dependencies are not a statically checked runtime closure.

Compilation reserves the exact binary name `org.eclipse.ceylon.fenix.generated.Program`. A dependency defining it, even as an unimported helper, fails with a structured dependency-input diagnostic and exit 2 before emission/publication. Other supported classes in that package remain usable. Generated local/parameter/function names use `$bN` to avoid shadowing admitted Java package names.

The API adds `CeylonTypechecker.check(sources, JavaDependencyInputs)` (throws IOException), `TypecheckResult.javaBindings()`, and a three-argument `JvmCompileOptions(entry, output, dependencies)`. Existing overloads/constructors retain empty-dependency behavior. Bindings use declaration identity and immutable physical targets, with fresh Java and language models per invocation. Java Object maps to the genuine Ceylon Basic; exact long/boolean use Integer/Boolean with no boxed conversion. String formals use the real optional bootstrap String type with its Java carrier; void uses Anything plus declared-void.

Inputs are canonicalized and fully indexed before analysis. Duplicate/overlapping roots, duplicate binaries, exact source/binary package collisions, malformed/unsupported classfiles, reserved platform/bootstrap packages, manifest Class-Path, multi-release layouts, module descriptors and recognizable Ceylon metadata fail as input errors (exit 2). Unsupported owners/uses and missing signature references are source-located errors (exit 1). Internal failures remain exit 3; no failed compilation publishes an application. No JDK declarations become visible to user Ceylon code. Both javac tasks use release 25, explicit classpath and empty source/module/processor paths, with processors disabled. No source discovery, repository lookup, download, dependency classloading or loading-time initialization occurs.

Reproduce production acceptance, including copied distributions, separate runtime linkage, Boolean/alias calls, hostile processors, hidden-source controls, manifest rejection and Windows locked/reparse inputs:

```powershell
pwsh -NoProfile -File scripts/verify-jvm.ps1 -JdkHome $env:JAVA_HOME
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

The first script performs the full clean offline regression. The second stages incrementally and records production CLI probes under `build/acceptance-java-interop/`; it never invokes the experimental translator. Windows/JDK 25 is the validated platform. Other platforms, OS-enforced network denial, general Java/JDK interop, JPMS, named Ceylon modules and a reusable Ceylon binary ABI remain unestablished. Independent Milestone 4 review passed; see PLAN section 4.7. The publication fix has separately passed independent review; see PLAN section 3.13.

Initial Milestone 4 implementation validation (2026-10-31): **155 tests passed** (93 frontend, 33 JVM, 29 CLI), zero failures/errors/skips, after clean offline regeneration. The production interop runner passed **37 processes** from copied distributions; both dependency formats and the Numbers-only commands above print `42`. Exact commands, earlier unsuccessful validation attempts, evidence paths and review status are recorded in PLAN section 4.3 and the spec 004 implementation record. No additional legacy source was copied; IMPORTS is unchanged.

The Milestone 4 review corrections now pass **160 tests** (zero failures/errors/skips) and **59 copied-distribution production acceptance processes**. Generated bindings avoid Java package shadowing, and compilation rejects the exact generated Program binary from all explicit dependency entries, including hidden helpers. The original 155-test evidence above remains historical. See PLAN section 4.4 and the spec 004 review-fix record for exact commands and evidence; subsequent corrections and independent review closure are recorded in PLAN sections 4.5–4.7 (168 tests and 115 acceptance processes passed).

## Java text arguments and effects

[Milestone 5](specs/005-java-text-effects.md) added String parameters and void results to the explicit utility boundary. [Milestone 6](specs/006-nullable-text-results.md) extends it with String results and bounded nullable text. Scalar Strings pass directly to Java, including literals, templates, source-function results and locals. Java results may be discarded. Void calls execute in statements and declared-void expression bodies; they cannot supply executable values.

Unannotated Java String parameters are modeled as `String?` and now accept nullable text and null at execution. A String result retains the genuine String model with unchecked-null state. It can flow into `String?` storage/parameters/results or Java String arguments, or through `exists` narrowing. Non-null declarations/assignments, non-null source arguments/results, print, templates and operators reject possibly-null text before javac, explaining that nullable storage or exists narrowing is required. Ordinary typechecking may still accept these fence-requiring uses. No implicit null fence or null-to-text conversion is added.

For owners with any String parameter or result, raw annotations on the owner/package and on String-bearing methods, parameters or type uses are unsupported, even when annotation classes are absent. Primitive-only annotation behavior is unchanged. Constructors, instance methods, fields, callable values, JDK imports and the remaining spec 004 exclusions remain.

A caller-supplied façade can write computed text. From the project root with the JDK selected as above (use a fresh application output directory on reruns):

```powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
$trial = 'build/java-text-example'
New-Item -ItemType Directory -Force "$trial/dependency" | Out-Null
& "$env:JAVA_HOME/bin/javac.exe" --release 25 -proc:none -d "$trial/dependency" examples/java-text/demo/Reports.java
& "$env:JAVA_HOME/bin/jar.exe" --create --file "$trial/reports.jar" -C "$trial/dependency" .
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/typecheck.java --java-dependency "$trial/reports.jar" examples/java-text/report.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/compile.java --java-dependency "$trial/reports.jar" --out "$trial/app" --entry run examples/java-text/report.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path "$trial/app/classes;$trial/reports.jar" org.eclipse.ceylon.fenix.generated.Program
Get-Content "$trial/report.txt"
```

Only the separate application launch writes `build/java-text-example/report.txt`, containing exact UTF-8 `total: 42` without a trailing newline. The façade owns I/O and exceptions. Dependencies remain separate runtime inputs; argument evaluation is once in source order, short circuiting is preserved, and JVM exceptions propagate without compiler wrapping.

The physical `JavaStaticTarget` record uses `JavaParameterKind { LONG, BOOLEAN, STRING }` and `JavaResultKind { LONG, BOOLEAN, STRING, VOID }`, with descriptor agreement checked at construction. M6 adds STRING to the public result enum: rebuild Java clients and update exhaustive switches. The high-level checker/compiler overloads, options and CLI syntax are unchanged.

Production validation passed **178 tests** with zero failures/errors/skips and **190 copied-distribution acceptance processes** on Windows/JDK 25. Independent review passed with the same counts plus 11 supplementary review processes; Milestone 5 is closed (PLAN section 5.4). Reproduce with `scripts/verify-jvm.ps1` followed by `scripts/verify-java-interop.ps1`, using `-JdkHome $env:JAVA_HOME`. The latter uses a copied five-JAR distribution and both dependency formats. No additional legacy sources were copied; IMPORTS is unchanged. Windows/JDK 25 is the exercised platform; broader Java interop, reusable ABI and OS-enforced network isolation remain outside the verified scope.

## Nullable text reads and narrowing

The [nullable-text example](examples/nullable-text/run.ceylon) reads an optional file through an explicitly supplied façade, writes present text, and consumes repeated reads until null. `if (exists text)` and `if (exists captured = expression)` test one snapshot; a while initializer runs once per test, including the final null result. A capture of a mutable variable keeps its snapshot after reassignment. The frontend rejects shorthand narrowing of a mutable variable; use a new binding.

Verified PowerShell commands from the project root, with a fresh application output directory:

```powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
$trial = 'build/nullable-text-example'
New-Item -ItemType Directory -Force "$trial/dependency" | Out-Null
[IO.File]::WriteAllText((Join-Path $PWD "$trial/input.txt"), 'hello')
& "$env:JAVA_HOME/bin/javac.exe" --release 25 -proc:none -d "$trial/dependency" examples/nullable-text/demo/Text.java
& "$env:JAVA_HOME/bin/jar.exe" --create --file "$trial/text.jar" -C "$trial/dependency" .
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/typecheck.java --java-dependency "$trial/text.jar" examples/nullable-text/run.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path 'cli/build/parser/lib/*' cli/compile.java --java-dependency "$trial/text.jar" --out "$trial/app" --entry run examples/nullable-text/run.ceylon
& "$env:JAVA_HOME/bin/java.exe" --class-path "$trial/app/classes;$trial/text.jar" org.eclipse.ceylon.fenix.generated.Program
Get-Content "$trial/output.txt"
```

The application prints `first` and an empty line, and writes exact UTF-8 `read: hello` without a trailing newline. With the input absent, it prints `No text` before the repeated-read output. Checking and compilation perform no façade I/O. Java owns resource lifetime, exceptions and null argument consequences; runtime dependency roots remain separate. Nullable text uses Java String references and null, with no new runtime artifact.

String? supports initialized immutable/mutable locals, inferred optionals and unchecked String copies, required source parameters, explicit source results, forwarding, assignment and returns. Successful exists bindings permit scalar operations. Optional Integer/Boolean, explicit Null/Nothing declarations, standalone inferred null locals, arbitrary unions, negated/multiple conditions, assert/is/nonempty, default/conditional expressions, safe navigation and general iteration remain excluded.

M6 validation passed **187 tests**, **190 interop acceptance processes** and **26 nullable-text acceptance processes** on Windows/JDK 25. Nullable-text acceptance is reproducible with `python specs/experiments/006-nullable-text/run.py --jdk $env:JAVA_HOME` after staging. It uses a copied five-JAR distribution, local inputs and separate application JVMs. Independent M6 review passed 187 tests and 26 nullable-text processes; M6 is closed under PLAN 6.3. The 190-process interop result is implementation evidence; M5 counts above remain historical.

## Bounded integer loops and transfers

`for (i in 1..6)` executes an inclusive Integer span. Descending and singleton
spans work too. Each endpoint must be an integer literal, optionally grouped and
with at most one unary `+` or `-`; the complete range may be grouped. Existing
decimal, hexadecimal, binary and immediate-negative-minimum rules apply.
After literal validation, the exact distance `abs(last-first)` must be at most
`Long.MAX_VALUE`. This limits endpoint distance, not iterations or execution time.

The iterator is immutable and scoped to its body. It may be inferred or explicitly
Integer-typed, including imported aliases of Integer. Broader carriers such as
Object are unsupported. `break;` and `continue;` target the nearest enclosing
range, Boolean while or positive-exists while loop. Continue advances a span once,
or starts the next while test/read; break prevents that advancement/test. The
final range endpoint is processed without advancing beyond it.

Dynamic/arithmetic bounds, stored/passed/returned ranges, general iteration,
Character spans, segments, `.by()`, destructuring, loop-else and labels remain
excluded. Unsupported forms fail before javac/publication, including unused code.

The [Records example](specs/experiments/007-bounded-loops/candidate.ceylon) uses
an [ordinary Java façade](specs/experiments/007-bounded-loops/fixture/demo/Records.java)
to skip absent/empty records and stop on `STOP`. Reproduce from the project root:

```powershell
pwsh -NoProfile -File scripts/verify-loops.ps1 -JdkHome $env:JAVA_HOME
```

The script stages and copies the compiler, builds directory/JAR dependencies,
checks and compiles the example, then runs classes and ordinary application JARs
in isolated working directories. Each prints exactly `written: 2` and `reads: 5`
on separate lines, and writes UTF-8 bytes `1:alpha\n3:beta\n` to `report.txt`.
Checking/compilation perform no façade effects. Runtime roots remain separate;
application output contains only generated application code and its source map.

M7 clean offline validation passed **200 tests** with zero failures/errors/skips,
and loop acceptance passed **35 processes** on Windows/JDK 25. Existing interop
acceptance passed **190 processes** and nullable-text acceptance passed **26**.
Commands and evidence are in PLAN 7 and the
[acceptance notes](specs/experiments/007-bounded-loops/README.md).
Independent M7 review passed 200 tests, 35 loop acceptance processes, 26 nullable-text
acceptance processes and 5 supplementary processes. M7 is closed under PLAN 7.5.
