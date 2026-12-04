# Ceylon Fenix

Ceylon Fenix is a revival and modernization of Ceylon: preserve its language
semantics and reuse proven compiler code with modern toolchains. Applications
use ordinary class directories and JARs, with explicit local dependencies.
There is no automatic Ceylon repository lookup, `.car` requirement, JBoss Modules
or forked Java compiler.

Run the test suite offline (after dependencies are provisioned):

~~~powershell
.\gradlew.bat test --offline --console=plain
~~~

See the [development validation guide](docs/usage/development-feedback.md) for
focused runs and [STATUS.md](STATUS.md) for measured compatibility.

## Current capabilities

Ceylon Fenix parses and typechecks explicit source batches, then compiles them
through the ported historical JVM code generator, readable Java and stock
`javac`. One compiler API serves applications, source libraries and the CLI.

- Arithmetic, text, control flow, source classes/interfaces and inheritance,
  objects, generics, curried callables and applied method references execute.
- Tuples, sequences, comprehensions, iteration, assertions, exceptions and
  resource cleanup link against the authentic historical language runtime.
- Explicit local Java directories/JARs and separately compiled Ceylon libraries
  supply classfile models. Libraries retain historical JVM metadata and can be
  consumed by Ceylon and Java programs.

Compatibility is measured against the legacy compiler corpus and a CLI execution
manifest. Some legacy programs still need backend work. The three pinned runtime
JARs supply `ceylon.language`; compiling the language implementation from source
remains future work. See the [JVM execution guide](docs/usage/jvm-execution.md).

## Quick start

Select a full **JDK 25** with `JAVA_HOME` and `PATH`, provision the three
[pinned runtime JARs](docs/usage/jvm-execution.md#runtime-inputs), and run these
PowerShell commands from the project root. `FENIX_BOOTSTRAP_LIB` can override the
Windows runtime cache directory.

```powershell
.\gradlew.bat :cli:prepareCompiler --offline
$lib = $env:FENIX_BOOTSTRAP_LIB
if (!$lib) { $lib = Join-Path $env:LOCALAPPDATA 'ceylon-fenix/bootstrap/060c4faecb/lib' }
$language = Join-Path $lib 'ceylon.language-1.3.4-SNAPSHOT.jar'
$common = Join-Path $lib 'org.eclipse.ceylon.common-1.3.4-SNAPSHOT.jar'
$model = Join-Path $lib 'org.eclipse.ceylon.model-1.3.4-SNAPSHOT.jar'
$runtime = "$language;$common;$model"
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/squares-app --entry run --language-runtime $language --java-dependency $common --java-dependency $model examples/jvm/squares.ceylon
java -cp "build/squares-app/classes;$runtime" run_
jar --create --file build/squares-app.jar --main-class run_ -C build/squares-app/classes .
java -cp "build/squares-app.jar;$runtime" run_
```

Both launches print `sum of squares: 55`, `true`, `-2` and `-1`, one per line.
Choose a fresh `--out` destination for subsequent compilations. The runtime and
other dependencies stay on the explicit application classpath.

Gradle **9.2.1** is pinned. Offline builds require provisioned build dependencies.
Keep the staged CLI JARs together when relocating the source-launch scripts.
Windows with JDK 25 is verified; Unix invocation uses `./gradlew` and `:` in
classpaths and has not been verified here.

## Detailed documentation

| Need | Read |
| --- | --- |
| Build, stage or relocate the CLI; parse files; inspect syntax | [Building and parsing](docs/usage/build-and-parser.md) |
| Check explicit source batches; packages, diagnostics, AST/type reports and API | [Typechecking](docs/usage/typechecking.md) |
| Compile/run/package applications; source objects, loops, output and API | [JVM execution](docs/usage/jvm-execution.md) |
| Compile a source library JAR and call it from separately compiled Java | [Source libraries](docs/usage/jvm-execution.md#compile-and-use-a-source-library) |
| Link the pinned historical runtime and call Ceylon source libraries from Java | [Historical JVM runtime](docs/usage/jvm-execution.md#runtime-inputs) |
| Supply Java dependencies; text effects and nullable reads | [Java interop](docs/usage/java-interop.md) |
| Current status, goal and open decisions | [STATUS.md](STATUS.md) |
| JVM backend design (port of the legacy transformers) | [Transformer backend](docs/design/transformer-backend.md) |
| Project rules and source preservation | [AGENTS.md](AGENTS.md) |
| Imported source inventory, provenance and adaptations | [IMPORTS.md](IMPORTS.md) |

Generated files, applications, caches and validation logs belong under ignored
build directories. Read the relevant usage guide for command options and limits.
