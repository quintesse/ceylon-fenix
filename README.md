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
  resource cleanup link against the Fenix-built language runtime.
- Explicit local Java directories/JARs and separately compiled Ceylon libraries
  supply classfile models. Libraries retain historical JVM metadata and can be
  consumed by Ceylon and Java programs.

Compatibility is measured against the legacy compiler corpus and a CLI execution
manifest. Some legacy programs still need backend work. The build produces
`ceylon.language`, common and model from the copied sources, preserving the
historical 1.3.4 calling convention. See the [JVM execution guide](docs/usage/jvm-execution.md).

## Quick start

Select a full **JDK 25** with `JAVA_HOME` or `PATH`. Build and install the command:

```powershell
.\gradlew.bat :cli:distribution :cli:installDist --offline
$ceylon = (Resolve-Path 'cli/build/install/ceylon-fenix/bin/ceylon.bat').Path
& $ceylon compile --source examples/samples/helloworld/source --out build/hello com.example.helloworld
& $ceylon run -p build/hello com.example.helloworld
& $ceylon describe examples/samples/helloworld/source
& $ceylon help compile
```

Run prints `Hello, World!`. Describe prints
`module com.example.helloworld/1.0 (com.example:helloworld:1.0)`.
The command automatically uses the shipped, source-built runtime. Dependencies
are explicit local `--classpath`/`-cp` or `--module-path`/`-p` inputs.

The zip and tar archives are in `cli/build/distributions`. Unpack either,
keep `bin` and `lib` together, and add `bin` to `PATH`. The installed command
is named `ceylon`. It includes unchanged hello-world, Java interop, external
module and default-module samples. See the [command and embedding API guide](docs/usage/ceylon-command.md).

Gradle **9.2.1** is pinned. Offline builds require provisioned build dependencies.
Windows with JDK 25 is verified; the POSIX launcher and executable tar entry are
provided, but a full Unix run has not been verified here. The `cli/*.java`
source-launch scripts remain developer tools.

## Detailed documentation

| Need | Read |
| --- | --- |
| Install the command, compile/run/describe and embed the compiler | [ceylon command](docs/usage/ceylon-command.md) |
| Build, stage or relocate the developer CLI; parse files; inspect syntax | [Building and parsing](docs/usage/build-and-parser.md) |
| Check explicit source batches; packages, diagnostics, AST/type reports and API | [Typechecking](docs/usage/typechecking.md) |
| Compile/run/package applications; source objects, loops, output and API | [JVM execution](docs/usage/jvm-execution.md) |
| Compile a source library JAR and call it from separately compiled Java | [Source libraries](docs/usage/jvm-execution.md#compile-and-use-a-source-library) |
| Link the source-built runtime and call Ceylon source libraries from Java | [Built JVM runtime](docs/usage/jvm-execution.md#runtime-inputs) |
| Supply Java dependencies; text effects and nullable reads | [Java interop](docs/usage/java-interop.md) |
| Current status, goal and open decisions | [STATUS.md](STATUS.md) |
| JVM backend design (port of the legacy transformers) | [Transformer backend](docs/design/transformer-backend.md) |
| Project rules and source preservation | [AGENTS.md](AGENTS.md) |
| Imported source inventory, provenance and adaptations | [IMPORTS.md](IMPORTS.md) |

Generated files, applications, caches and validation logs belong under ignored
build directories. Read the relevant usage guide for command options and limits.
