# 001: standalone Ceylon parser on JDK 25

Status: **closed** after independent acceptance review on Windows/JDK 25, 2026-10-29. All 35 tests pass; the AST output and follow-up recovery/position fixes are included. See `../PLAN.md` sections 1.5–1.8 for executed commands, results, and validation limits. Investigation notes below describe the original pre-implementation probe.

Read `../AGENTS.md` and `../PLAN.md` first. This specification settles the technical choices for Milestone 1. Implement the milestone in `ceylon-fenix`; do not modify the sibling legacy checkout.

## Outcome

From a clean checkout, a developer with JDK 25 can build the parser with the Gradle wrapper and run:

```text
java --class-path "cli/build/parser/lib/*" cli/parse.java path/to/input.ceylon
```

This command is now implemented. It must parse a complete UTF-8 source file, report lexer/parser errors and grammar-generated warnings, and return an appropriate exit code. It must not resolve names, typecheck, load Ceylon modules, or contact repositories.

Success means syntactic acceptance by this grammar. It does not mean the program is well typed, executable, or valid according to all later language checks. Literal normalization/validation performed by legacy semantic visitors is outside this milestone.

## Decisions and rationale

1. **Keep ANTLR 3.5.2 and the existing AST generation.** Both generation and Java compilation were exercised on JDK 25. An ANTLR migration would add unrelated risk.
2. **Retain a real, isolated type-model core.** The generated AST has strongly typed semantic fields, and `Node` references `Scope` and `Unit`. Removing these fields would modify the generator, node definitions, handwritten tree infrastructure, and future analyzer integration. Fake model stubs would leave a misleading intermediate architecture. A bounded model subset compiles independently with one narrow loader-related adaptation.
3. **Use three Gradle subprojects: `model`, `typechecker`, and `cli`.** The model is a justified addition to the initial two-project outline. It makes the reusable semantic model boundary explicit without running semantic analysis. Three small common utility types reside in `model` initially; a separate `common` project adds no useful boundary yet.
4. **Preserve imported Java packages.** Their historical names are provenance, not a requirement to retain legacy infrastructure. New parser API classes go in `org.eclipse.ceylon.compiler.typechecker.parser`; new CLI classes go in `org.eclipse.ceylon.fenix.cli`.
5. **Use Gradle 9.2.1, Groovy DSL, and JDK 25 toolchains with `--release 25`.** Gradle 9.2.1 was available locally and verified running/compiling on JDK 25. This is a tested baseline, not a claim that it is the latest release. No preview features or legacy Gradle build plugins are needed.
6. **Use the ordinary classpath for Milestone 1.** No `module-info.java`, Ceylon module resolver, custom classloader, JBoss Modules, compiler fork, or `.car` artifacts. JPMS integration and Ceylon module identity remain later decisions.

The imported model is approximately 0.75 MB for its 63 core source files. This is a deliberate tradeoff: the smallest coherent extraction with little semantic surgery, rather than a claim of a mathematically minimal class set. Do not import the whole legacy model module.

## Verified dependency boundary

```text
cli -> typechecker -> model
                  -> org.antlr:antlr-runtime:3.5.2

build-time generator tooling only:
org.antlr:antlr:3.5.2 -> antlr-runtime:3.5.2 + ST4:4.0.8
```

`model` has no external runtime dependencies. Its three copied common utility types only use JDK classes. Use the `java-library` plugin for `model` and `typechecker`. In `typechecker`, expose `model` and `antlr-runtime` with `api`, since public AST methods expose their types. The generator dependency belongs to a separate resolvable configuration and must not leak onto the runtime classpath.

### Exact initial source inventory

All paths below are relative to legacy `ceylon-eclipse` at revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. Copy sources, not binaries or the old build scripts. Preserve headers. Record imported paths, source revision, and adaptations in `IMPORTS.md`; include the applicable Apache license/notice material from the source components.

Copy into `model/src/main/java/`, preserving paths after the original `src/`:

| Legacy sources | Count | Reason |
| --- | ---: | --- |
| `model/src/org/eclipse/ceylon/model/typechecker/model/*.java` | 63 | The real type/declaration/scope/module model used by AST semantic fields. Copy the direct package contents, not the entire `model/src` tree. |
| `model/src/org/eclipse/ceylon/model/typechecker/context/TypeCache.java` | 1 | Used by the model implementation. |
| `model/src/org/eclipse/ceylon/model/typechecker/util/TypePrinter.java` | 1 | Model type formatting. Do not import `ModuleManager.java`. |
| `model/src/org/eclipse/ceylon/model/loader/model/{AnnotationTarget,OutputElement,FunctionOrValueInterface,LazyElement}.java` | 4 | Enum/mapping, a model wrapper, and an interface required by the core. These do not themselves load classes after the adaptation below. |
| `common/src/org/eclipse/ceylon/common/{Backend,Backends,NonNull}.java` | 3 | Small shared value/annotation types required by the model and diagnostics. |

Copy into `typechecker/src/main/java/`, preserving paths after `typechecker/src/`:

| Package below `org/eclipse/ceylon/compiler/typechecker/` | Files |
| --- | --- |
| `parser/` | `CeylonInterpolatingLexer`, `LexError`, `ParseError`, `RecognitionError` |
| `tree/` | `AnalysisMessage`, `CustomTree`, `ErrorCode`, `Message`, `MissingToken`, `Node`, `UnexpectedError` |
| `analyzer/` | `AnalysisError`, `UnsupportedError`, `UsageWarning`, `Warning` |
| `util/` | `PrintVisitor` |

These 16 frontend classes plus 72 model/common classes form the tested 88-file handwritten runtime subset. The four classes under `analyzer/` are diagnostic data/support, not semantic visitors. `PrintVisitor` is required by `Node.toString()` and is reused for the optional `--ast` debugging output described below. AST output is never mandatory.

Copy generation inputs separately:

- `typechecker/antlr/org/eclipse/ceylon/compiler/typechecker/parser/Ceylon.g` into `typechecker/src/main/antlr/Ceylon.g`.
- `typechecker/antlr/Ceylon.nodes` into `typechecker/src/main/tree/Ceylon.nodes`.
- The five grammars `Treegen.g`, `Walkergen.g`, `Visitorgen.g`, `VisitorAdaptorgen.g`, `Validatorgen.g` from `typechecker/antlr/org/eclipse/ceylon/compiler/typechecker/treegen/` into `typechecker/src/treegen/antlr/`.
- `Generate.java` and `Util.java` from `typechecker/src/org/eclipse/ceylon/compiler/typechecker/treegen/` into the matching package under `typechecker/src/treegen/java/`.

Do not import `TreeUtil`, `ParseUtil`, `TypeChecker`, `TypeCheckerBuilder`, `PhasedUnit(s)`, frontend context/VFS/module infrastructure, semantic visitors, model loaders/mirrors, `model/cmr`, compiler backends, or `language`. Their absence was tested for the parser subset. `PhasedUnits.parseFile()` is a useful reference for the lexer pipeline, not a class to reuse wholesale.

### Required adaptations

**AnnotationTarget:** keep the real enum constants, their `outputs()` implementations, and `OutputElement`. Remove `getAnnotationTarget(LazyInterface)`, `annotationTargets(Class)`, `possibleCeylonTargets(...)`, and `outputTargets(Class)`, plus their now-unused imports. These helpers pull in `LazyInterface`, `AnnotationProxyClass`, mirrors, and the Java loader. No retained source calls them. Do not replace them with null-returning stubs. Record that Java annotation extraction must later belong to a dedicated interop adapter.

**Generate:** replace the hardcoded relative `gensrc` destination with two explicit arguments: the node-definition file and output root. Create package directories under that root, use UTF-8, close streams, and fail the process on lexer/parser errors in the node definitions. Keep the five outputs: `Tree`, `Walker`, `Visitor`, `VisitorAdaptor`, `Validator`. Do not silently accept recovered generator errors. This hardened driver behavior is required implementation work; the probe used the original driver with its expected working directory.

**CeylonInterpolatingLexer:** preserve the wrapper and correct its lost nested-lexer diagnostics. The grammar's lexer alone does not implement the wrapper's `\{expression}` interpolation behavior. See the diagnostic regression below. Keep the lexical rules and AST shape unchanged.

Unrelated cleanup, source modernization, package renaming, and type-system changes are outside this extraction.

## Gradle structure and generation

Create a standalone root with wrapper scripts/JAR/properties, `.gitignore`, `settings.gradle`, `build.gradle`, and small component build files. Pin the distribution and its SHA-256 using the official Gradle checksum. No dependency on the parent project or sibling checkout may remain after import.

Use Maven Central for explicitly declared build dependencies. Do not reuse `lib/antlr-complete-3.5.2.jar` in the implementation. Resolve:

- Generator configuration: `org.antlr:antlr:3.5.2` and its normal transitive dependencies.
- Parser runtime/API: `org.antlr:antlr-runtime:3.5.2` only.
- A pinned JUnit Jupiter test dependency and matching launcher for Gradle test execution; Sol may select and verify the exact test version as a routine build detail.

Every Java compilation and JavaExec/test process must use the JDK 25 toolchain. Require a local JDK 25 installation; do not add automatic toolchain download infrastructure. Document `JAVA_HOME` setup: on the inspected machine, plain `java` currently selects JDK 25. Do not change global environment settings.

Use a separate `treegen` source set whose compile/runtime classpath contains generator dependencies, not main output. Suggested task graph:

```text
generateTreegenParsers -> compileTreegenJava -> generateAst -----+
generateCeylonParser ------------------------------------------+-> compileJava
model:compileJava --------------------------------------------+
```

Suggested outputs, all under `typechecker/build/`:

- `generated/sources/treegen/`: the ten generated lexer/parser Java files for the five generator grammars.
- `generated/sources/parser/`: generated `CeylonLexer.java` and `CeylonParser.java`.
- `generated/sources/ast/`: the five tree/traversal Java files.

Use `org.antlr.Tool` through Gradle `JavaExec` tasks or an equally small task implementation. Give separate generation tasks non-overlapping output directories. Declare grammar/node inputs and generated outputs, connect task outputs to source sets, and ensure grammar changes trigger regeneration. Generator classes must not be packaged in the frontend JAR. Use a modest explicit heap such as 1 GB for parser generation.

Verify clean builds, a second up-to-date build, and regeneration after modifying a copied grammar/node input. No checked-in generated Java is required. A broken grammar or node definition must make the build fail, not leave stale output reported as success.

## Parser API contract

Add `CeylonParserFacade` in `org.eclipse.ceylon.compiler.typechecker.parser`, with:

```java
public static ParseResult parse(String sourceName, String source);
public static ParseResult parse(Path path) throws IOException;
```

`parse(Path)` reads UTF-8 and delegates to the text entry point. The parser is fresh per call; no repository configuration or shared mutable compilation context is involved.

`ParseResult` contains a `Tree.CompilationUnit`, an immutable list of `Diagnostic` values, and a `successful()` query. Preserve a recovered AST when available. `successful()` requires a non-null root and no error-severity diagnostics. Do not imply that the AST itself is immutable.

`Diagnostic` contains source name, severity (`ERROR` or `WARNING`), origin (`LEXER`, `PARSER`, or `GRAMMAR`), line, column, message, and legacy diagnostic code where available. Lines/columns are 1-based; columns count UTF-16 code units, matching the ANTLR 3 character stream. Use `0` for unknown coordinates and render unknown positions explicitly rather than fabricating a valid location. Preserve the diagnostic wording where practical.

Required pipeline:

1. Create a `CeylonLexer` over the source text.
2. Wrap it in `CeylonInterpolatingLexer`.
3. Feed the wrapper to `CommonTokenStream`, then `CeylonParser`.
4. Call `compilationUnit()`; the grammar already includes EOF. Ensure the token stream is drained so lexical errors cannot remain undiscovered.
5. Collect root and nested lexer errors, parser errors, and grammar-attached AST messages. Traverse the AST for the latter; the grammar emits deprecation warnings on child nodes.
6. Produce a deterministic diagnostic order by source position with a stable tie order. Avoid double-reporting messages attached to both a node and an error collection.

Do not run `TypeChecker.process()`, `LiteralVisitor`, semantic validation, or the generated `Validator` as part of parsing. Semantic fields such as scope, unit, type, and declaration models remain unpopulated. Distinguish unexpected implementation failures from ordinary syntax errors; the CLI must not turn an internal exception into a successful parse or a generic syntax error. Configure traversal exception handling so failures collecting diagnostics are propagated rather than swallowed by the legacy visitor mechanism.

### Nested-lexer regression

The original wrapper creates a second `CeylonLexer` for an interpolation substring and discards it when EOF is reached. Its errors never reach the root lexer's error list. The probe reproduced silent success for a source containing U+0001 after `name` inside `"Hello \{name ...}"`.

A tested repair intercepts `displayRecognitionError` in the nested lexer, translates its exception coordinates to the original source, and forwards a `LexError` to the root collection. Calculate the substring origin from the original string token's line, column, start index, and the prefix through `\{`; count newlines in the prefix. Translate line and absolute index for every error and add the origin column only to errors on the substring's first line. Preserve the nested lexer when constructing `LexError`, since it formats the error. An equivalent explicit wrapper error collection is acceptable.

Test an invalid character after an otherwise valid expression: parser recovery alone must not hide it. Verify LF and CRLF source coordinates, a multiline interpolation/prefix, and more than one interpolation. The initial patch passed single-line and CRLF-before-string probes; broader location cases remain acceptance work. Do not blindly copy the wrapper's suspicious `\r`/`\f` handling when defining new coordinate calculations.

## CLI contract

Keep `cli/parse.java` as a thin source-launchable entry point calling a compiled `ParseCommand` in the CLI project. The script itself must not be compiled into the CLI JAR, avoiding a source-launch/classpath name collision. Use a conventional `main(String[])` and no preview language features.

`ParseCommand` should expose a testable `run(args, out, err)` returning an exit code. Accept exactly one file argument, optionally preceded by `--ast`, plus a standalone `--help`. Usage is `cli/parse.java [--ast] <file.ceylon>`. Do not add repository flags, recursive discovery, module resolution, or compilation options. Explicit file input is sufficient; do not require a particular suffix to read it.

| Condition | Exit | Output |
| --- | ---: | --- |
| Valid parse, including warnings-only | 0 | Concise success summary on stdout; warnings on stderr. |
| Lexer/parser/grammar error | 1 | Diagnostics on stderr; no success summary. With `--ast`, print the recovered AST on stdout when available. |
| Invalid invocation, missing/unreadable file, invalid UTF-8 | 2 | Actionable usage or input message on stderr. |
| Unexpected implementation failure | 3 | An internal-failure message and useful exception details on stderr. |
| `--help` | 0 | Usage on stdout. |

The optional `--ast` flag prints an indented, human-readable syntax tree to stdout, including node kinds and identifying text such as identifiers, literals, and operators. It requires no typechecking and must also print a recovered AST for malformed input when available, without changing the failure status. Preserve the normal success summary for successful input. Diagnostics, including grammar warnings attached to AST nodes, stay on stderr; do not duplicate them in the tree output. This is debugging output, not a stable serialization format.

Evaluate and reuse the existing `PrintVisitor` rather than introducing another printer when it meets these needs. It already prints syntax structure with null semantic fields. Its optional diagnostic suppression keeps CLI diagnostics on stderr while preserving the default behavior for existing callers. Printing exceptions must propagate to the CLI's internal-failure handler.

Diagnostic format: `path:line:column: error|warning: message` (with an explicit unknown-position representation if needed). Escape control characters in diagnostics so an illegal input character cannot corrupt terminal output. Do not promise AST serialization or a stable tree-dump format.

Add `:cli:prepareParser` as a `Sync` task that builds the required JARs and stages the CLI, frontend, model, and runtime dependency JARs under `cli/build/parser/lib/`. This produces a portable wildcard classpath rather than paths into a developer's Gradle cache. Re-running it must remove obsolete staged artifacts. The ANTLR tool and ST4 must not appear there.

Document these intended root-directory commands once they work:

```text
./gradlew clean check :cli:prepareParser
java --class-path "cli/build/parser/lib/*" cli/parse.java examples/hello.ceylon
```

On Windows, use `.\gradlew.bat` for the first command. The quoted wildcard classpath works without manually constructing platform-specific separator lists. Provide a minimal example and a short README with JDK setup and verified commands.

## Acceptance tests and completion evidence

Use focused automated API tests plus subprocess tests of the actual Java source-launch command. They must verify behavior, not only that an AST is non-null. Run with the JDK 25 toolchain.

| Case | Required observation |
| --- | --- |
| `shared void run() { print("Hello"); }` | Successful parse; one named function declaration with a body and invocation AST. No name resolution is required for `print`. |
| Empty file | Accepted; no declarations. |
| Unresolved import and call | `import missing.pkg { Thing }` and a call to `nonexistent()` parse with no semantic errors or artifact lookup. |
| Module descriptor | `module demo "1.0" { import absent "2.0"; }` yields module/import AST nodes without resolution. |
| UTF-8 | Unicode identifier/string contents survive parsing and CLI file loading. |
| Syntax recovery | Missing delimiter or malformed parameter list produces diagnostics and exit 1 even if an AST is returned. |
| Lexer-only failure | U+0001 outside a string produces a lexer diagnostic and exit 1 even when parser errors are empty. Construct it in a test fixture; do not mistake `@` for an illegal lexer character. |
| Trailing input | An extra `}` after a valid program fails. |
| Unterminated string | Fails; do not require it to be classified specifically as a lexer error because this grammar may recover differently. |
| Interpolation | `print("Hello \{name}");` produces a `StringTemplate` node. |
| Interpolation lexer failure | U+0001 after `name` inside interpolation fails with original-file coordinates, including multiline cases. |
| Grammar warning | `shared void run() { value [a,b] = [1,2]; }` reports the grammar's syntax-deprecation warning but succeeds. |
| Input and usage | Missing path, directory/unreadable input, malformed UTF-8, wrong argument count, and `--help` follow the exit contract. Use reliable fixtures for unreadability across OSes. |
| Optional AST output | `--ast` shows declaration/body/invocation/expression structure and identifying text for a small program; recovered malformed input still exits 1; warnings remain on stderr. Help documents the flag and missing input still exits 2. |
| Repeated invocations | No error state leaks between parse calls. |

Build/integration evidence must also include:

- A clean generation/compilation/test run and incremental regeneration checks; no disabled test suites.
- Running the staged CLI from a separate temporary directory containing copied Ceylon Fenix artifacts, the script, and fixtures, with a fresh temporary user home. Do not rename or modify the real legacy checkout or user repositories.
- Runtime dependency inspection: exactly the three project artifacts plus `antlr-runtime` for the current design, with no ANTLR generator/ST4, CMR, JBoss, language runtime, or forked compiler.
- Source/build inspection showing no runtime reads of the legacy checkout or `.ceylon` repositories. Offline Gradle execution after dependency provisioning is useful evidence, but is not by itself a network-isolation test of the parser.
- Any available network-denied parser run reported as such only if network denial was actually enforced. Otherwise report the narrower evidence honestly.

Update `PLAN.md` with completed items, exact commands, results, and remaining limitations. An implementation report must identify deviations from this spec and any failed checks. No release, publishing, commits, or external repository setup is part of this milestone.

## Investigation evidence and limits

Experiments ran in a disposable directory outside both source trees:
`C:\Users\tako\AppData\Local\Temp\ceylon-parser-probe-c2978833`.
This path is local supporting evidence, not a build dependency or required implementation input. The inventory and reproduction sequence here are authoritative if the temporary directory is later removed.

Environment observed: Windows 11; Temurin `25.0.4.1+1-LTS`; Gradle `9.2.1`. The default PATH-selected Java was `22.0.2`, so probes invoked JDK 25 explicitly or set process-local `JAVA_HOME`.

Experiments completed:

1. Generated five tree-generator lexer/parser pairs with ANTLR 3.5.2, compiled the generator driver/helpers with `javac --release 25`, and generated the five AST/traversal classes.
2. Generated the Ceylon lexer/parser from the original grammar. Initial generation used the legacy complete ANTLR JAR only as an experiment shortcut. Both the Ceylon grammar and all five generator grammars were also successfully generated using Maven-resolved ANTLR tool/runtime/ST4 artifacts.
3. Compiled the isolated model/common subset without any external classpath, and the frontend subset against only that model output and `antlr-runtime-3.5.2.jar`. The final compile omitted both `TreeUtil` and `ParseUtil`. No language library was needed.
4. Ran a small Gradle build with JDK 25 and Maven-declared dependencies. Resolution yielded `antlr-3.5.2`, `antlr-runtime-3.5.2`, and `ST4-4.0.8` for generators, and only `antlr-runtime-3.5.2` for runtime. Recompiled offline after provisioning dependencies.
5. Source-launched a Java probe against the isolated outputs and runtime-only JAR. Valid, unresolved, module, empty, Unicode, malformed, trailing-input, unterminated-string, interpolation, and grammar-warning examples behaved as described above.
6. Reproduced lost nested-lexer errors, applied the localized coordinate-forwarding patch in scratch source, and observed the missing error at `1:41` in a single-line fixture and `2:25` in a CRLF fixture.

Compilation produced three legacy missing-`@Deprecated` warnings plus deprecation/unchecked notes, not compilation errors. These do not justify broad modernization during extraction.

Useful reproduction commands, after importing the inventory into a scratch directory:

```text
java -cp <generator-classpath> org.antlr.Tool -o <output> <grammar.g>
javac --release 25 -cp <generator-classpath> -d <generator-classes> @generator-sources.args
java -cp <generator-classes-and-runtime> org.eclipse.ceylon.compiler.typechecker.treegen.Generate <Ceylon.nodes>
javac --release 25 -d <model-classes> @model-sources.args
javac --release 25 -cp <model-classes-and-antlr-runtime> -d <parser-classes> @parser-sources.args
java --class-path <parser-model-runtime-classpath> parse.java
```

The third command describes the original driver used in the probe and requires its expected scratch working directory. The implementation must use the explicit output argument specified above. The scratch `parse.java` is a smoke harness, not the proposed production CLI.

Not yet verified: the final three-project Gradle task graph, wrapper generation, hardened generator error handling, public API/CLI contracts, staged JAR distribution, automated acceptance suite, full legacy corpus, Linux/macOS, or enforced network isolation. These remain implementation obligations rather than claims of success.

References: [Gradle Java compatibility](https://docs.gradle.org/current/userguide/compatibility.html) documents Java 25 support from Gradle 9.1.0 onward; the selected 9.2.1 baseline was tested locally. [JDK 25 Java launcher documentation](https://docs.oracle.com/en/java/javase/25/docs/specs/man/java.html) describes source-file launching with classpath inputs. Runtime/generator dependency contents above were verified by actual Gradle resolution.

## Handoff instruction

Implement this specification in `ceylon-fenix`, following `AGENTS.md`. Make routine implementation decisions yourself and keep the work within Milestone 1. If new evidence invalidates the source boundary, requires a different parser generator, or introduces a runtime/repository dependency, report the evidence and proposed design change rather than expanding the architecture silently. Finish with the acceptance results and an updated plan; do not proceed into semantic analysis or code generation.
