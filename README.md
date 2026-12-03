# Ceylon Fenix

Ceylon Fenix is a revival and modernization of Ceylon: preserve its language
semantics and reuse proven compiler code with modern toolchains. Applications
use ordinary class directories and JARs, with explicit local dependencies.
There is no automatic Ceylon repository lookup, `.car` requirement, JBoss Modules
or forked Java compiler.

The maintained compiler suite runs with one offline command (after dependencies
are provisioned):

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

This freshly executes behavior, real CLI and packaging tests. A required clean
offline check already executes the full suite and counts as the timed completion
run. For focused feedback, see the
[development validation guide](docs/usage/development-feedback.md).

## Current capabilities

Ceylon Fenix parses Ceylon syntax, typechecks explicit source batches and compiles
an executable subset to ordinary JVM class directories and JARs. Parsing checks
syntax. Typechecking resolves names and types across the supplied sources. JVM
compilation adds its own execution limits.

- Applications can use scalar arithmetic and text, control flow, source classes
  and interfaces, bounded generics and callables, and explicit local Java utilities.
- Selected original `ceylon.language` implementations execute on supported types,
  including predicates, comparators, numeric defaults and stream operations.
  Finite streams can be materialized and replayed. Integer ranges, sequence
  views and listed tuples support bounded reads and traversal.
- Tuples support one final spread, `withLeading` and direct conversion from an
  admitted nonempty sequence. [Tuple conversion and its limits](docs/usage/jvm-execution.md#nonempty-sequence-to-tuple-conversion)

See the [JVM execution guide](docs/usage/jvm-execution.md#current-behavior) for
examples and the executable subset. First-version JVM execution uses the
three pinned historical runtime JARs supplied as explicit local inputs.
Those JARs supply the JVM language implementations used by generated code.
[Runtime inputs and independent source libraries](docs/usage/jvm-language-library.md)

## Quick start

Install a local **JDK 25** and select it with `JAVA_HOME` and `PATH`.
Provision the three [pinned runtime JARs](docs/usage/jvm-execution.md#run-the-upstream-range-application)
and set `FENIX_BOOTSTRAP_LIB` to their directory. Run these PowerShell commands
from the **ceylon-fenix project root**.

```powershell
java -version
.\gradlew.bat :cli:prepareCompiler --offline --console=plain --max-workers=4
$language = Join-Path $env:FENIX_BOOTSTRAP_LIB 'ceylon.language-1.3.4-SNAPSHOT.jar'
$common = Join-Path $env:FENIX_BOOTSTRAP_LIB 'org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar'
$model = Join-Path $env:FENIX_BOOTSTRAP_LIB 'org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar'
$source = 'cli/src/test/resources/programs/upstream-range/demo'
java -cp 'cli/build/parser/lib/*' cli/compile.java --source-root (Split-Path $source) --entry demo::run --out build/range-app --language-runtime $language --java-dependency $common --java-dependency $model "$source/module.ceylon" "$source/run.ceylon"
jar --create --file build/range-app.jar -C build/range-app/classes .
java -cp "build/range-app.jar;$language;$common;$model" org.eclipse.ceylon.fenix.generated.Program
```

The application prints `1`, `2`, `3`, `a`, `b` and `c` on separate lines.
Choose a fresh `--out` directory for subsequent compilations.

Gradle **9.2.1** is pinned. After build dependencies are provisioned, add
`--offline` to Gradle commands. Compiler execution uses the five staged local
JARs and explicit inputs; it needs no Ceylon installation. `:cli:prepareCompiler`
and `:cli:prepareParser` use the same staging directory. Windows/Temurin 25 is
the tested platform; on Unix use `./gradlew`, but Unix execution is not verified.

## Detailed documentation

| Need | Read |
| --- | --- |
| Build, stage or relocate the CLI; parse files; inspect syntax | [Building and parsing](docs/usage/build-and-parser.md) |
| Check explicit source batches; packages, diagnostics, AST/type reports and API | [Typechecking](docs/usage/typechecking.md) |
| Compile/run/package applications; source objects, loops, output and API | [JVM execution](docs/usage/jvm-execution.md) |
| Compile a source library JAR and call it from separately compiled Java | [Source libraries](docs/usage/jvm-execution.md#compile-and-use-a-source-library) |
| Link the pinned historical runtime and call Ceylon source libraries from Java | [Historical JVM runtime](docs/usage/jvm-language-library.md) |
| Supply Java dependencies; text effects and nullable reads | [Java interop](docs/usage/java-interop.md) |
| Current status, approved next action and unresolved decisions | [Implementation plan](PLAN.md) |
| Historical commands, results, reviews and approvals | [Project history](docs/history/README.md) |
| Project rules and source preservation | [AGENTS.md](AGENTS.md) |
| Imported source inventory, provenance and adaptations | [IMPORTS.md](IMPORTS.md) |

Exact execution contracts and investigations live in [specs/](specs).
Generated files, applications, caches and validation logs belong under ignored
build directories. Read the relevant usage guide for command options and limits.
