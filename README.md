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

See the [development guide](docs/development.md) for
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
historical 1.3.4 calling convention. See the [command and API guide](docs/usage/ceylon-command.md).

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
Windows/JDK 25 and the tar distribution on Linux/WSL are verified. The command
uses ordinary local JARs on the classpath or Java module path.

## Documentation

| Need | Read |
| --- | --- |
| Install, compile, run, Java interop and embedding APIs | [User guide](docs/usage/ceylon-command.md) |
| Build, focused tests, pre-merge and POSIX checks, comparison tools | [Development](docs/development.md) |
| Project decisions, source preservation, licensing and test rules | [Contributing](CONTRIBUTING.md) |
| Current capabilities, measured results and limitations | [Status](STATUS.md) |
| Future direction and pending decisions | [Roadmap](ROADMAP.md) |
| Backend architecture | [Transformer design](docs/design/transformer-backend.md) |
| Language bootstrap and model equivalence | [Bootstrap design](docs/design/language-bootstrap.md) |
| Dependencies, identities and packaging | [Dependency design](docs/design/dependencies.md) |
| Imported source groups, licenses and native adaptations | [Provenance](IMPORTS.md) |
| Agent working instructions | [AGENTS.md](AGENTS.md) |

Generated files, applications, caches and validation logs belong under ignored
build directories. See the user guide for command options and limits.
