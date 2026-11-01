# Building and parsing

Run every command from the **ceylon-fenix project root**, not this directory.
[Quick start](../../README.md) · [Current plan](../../PLAN.md) · [History](../history/README.md)

Install a local JDK 25 and set `JAVA_HOME` to its installation directory (and put its `bin` on `PATH`). Confirm `java -version` reports 25. No automatic JDK download is configured. The tested Windows installation is Temurin 25.0.4.1+1; no global environment changes are needed.

From the project root, in PowerShell:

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

Generation inputs live in `typechecker/src/main/antlr`, `src/main/tree`, and `src/treegen`. Generated Java and generator classes stay under `build/`. `model` contains the real isolated type-model core required by AST signatures; it does not load dependencies. See [IMPORTS.md](../../IMPORTS.md) for provenance and adaptations.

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

This forces test execution while allowing compilation/staging prerequisites to stay up to date. It does not measure a clean build. Keep JUnit thread-level parallelism disabled; separate worker processes do not establish concurrent compiler API safety. No global Gradle settings are required. Historical and follow-up measurements are in the [M3 record](../history/milestone-03-jvm-execution.md), sections 3.7–3.9.
