# Ceylon Fenix

[![CI](https://github.com/quintesse/ceylon-fenix/actions/workflows/ci.yml/badge.svg)](https://github.com/quintesse/ceylon-fenix/actions/workflows/ci.yml)

Ceylon Fenix is a revival and modernization of the Ceylon programming language.
It preserves Ceylon's language semantics and reuses its proven compiler code on
a modern toolchain: Ceylon source is translated to readable Java and compiled
with a standard JDK into ordinary JARs that run with plain `java`.

## Current capabilities

Ceylon Fenix parses and typechecks Ceylon modules, then compiles them through
the ported historical JVM code generator and stock `javac`. One compiler API
serves applications, libraries and the `ceylon` command.

- The language runs: arithmetic, text, control flow, classes and interfaces,
  inheritance, objects, generics, callables and method references, tuples,
  sequences, comprehensions, assertions, exceptions and resource cleanup.
- `ceylon.language` and its runtime are built from the original sources.
  Selected SDK modules (collection, buffer, file, io, math, numeric,
  interop.java and test) compile, and `ceylon.collection` passes its own test
  suite.
- Ceylon and Java sources can be mixed in one module, with references in both
  directions. Java libraries and separately compiled Ceylon modules are used as
  ordinary JARs, on the classpath or the Java module path.
- Compiled modules carry Maven metadata and a Java module descriptor, support
  the metamodel with plain `java` launches, and report Ceylon file names and
  line numbers in stack traces.

Compatibility is measured against the legacy compiler test corpus, the
language test suite and a set of example programs; see [STATUS.md](STATUS.md).

## Quick start

You need a JDK 25 or newer, selected through `JAVA_HOME` or `PATH`.

Download a release from the
[releases page](https://github.com/quintesse/ceylon-fenix/releases), unpack it
and put its `bin` directory on your `PATH`:

```bash
VERSION=0.1.0
curl -LO https://github.com/quintesse/ceylon-fenix/releases/download/v$VERSION/ceylon-fenix-$VERSION.tar
tar xf ceylon-fenix-$VERSION.tar
export PATH="$PWD/ceylon-fenix-$VERSION/bin:$PATH"
ceylon --version
```

On Windows, download the `.zip` instead and add its `bin` directory to `PATH`;
the command is `ceylon.bat`.

The distribution contains sample projects. Compile and run the hello-world
sample:

```bash
cd ceylon-fenix-$VERSION/samples/helloworld
ceylon compile --source source --out modules com.example.helloworld
ceylon run -p modules com.example.helloworld
```

`run` prints `Hello, World!`; with arguments
(`ceylon run -p modules com.example.helloworld Ceylon`) it greets each of them
(`Hello, Ceylon!`). Compiled modules are ordinary JARs, so the same
program also runs with plain `java`:

```bash
java -p "modules:../../lib" -m com.example.helloworld/com.example.helloworld.run_
```

Other useful commands:

```bash
ceylon describe source          # show module names, versions and imports
ceylon new hello-world --module-name com.example.myapp --module-version 1.0 myapp
                                # start a new project from a template
ceylon help                     # list all commands
ceylon help compile             # options of one command
```

Dependencies are passed with `--classpath`/`-cp` or `--module-path`/`-p`; the
language runtime is included automatically. The [user guide](docs/usage/ceylon-command.md)
covers Java interop, libraries, API documentation, fat JARs and the embedding API.

## Building from source

With a JDK 25 selected, clone the repository and build the distribution:

```bash
git clone https://github.com/quintesse/ceylon-fenix.git
cd ceylon-fenix
./gradlew :cli:installDist
export PATH="$PWD/cli/build/install/ceylon-fenix/bin:$PATH"
```

`./gradlew :cli:distribution` produces the zip and tar archives in
`cli/build/distributions`. The [development guide](docs/development.md) describes
the test suites, the checks to run before merging, continuous integration and
how to make a release.

## Documentation

| Need | Read |
| --- | --- |
| Install, compile, run, Java interop and embedding APIs | [User guide](docs/usage/ceylon-command.md) |
| Build, tests and checks | [Development](docs/development.md) |
| Original language specification and HTML build | [Specification](docs/specification/README.md) |
| Project decisions, source preservation, licensing and test rules | [Contributing](CONTRIBUTING.md) |
| Current capabilities, measured results and limitations | [Status](STATUS.md) |
| Future direction and pending decisions | [Roadmap](ROADMAP.md) |
| Deliberate differences from legacy Ceylon, and why | [Legacy to Fenix](docs/legacy-to-fenix.md) |
| Backend architecture | [Transformer design](docs/design/transformer-backend.md) |
| Language bootstrap and model equivalence | [Bootstrap design](docs/design/language-bootstrap.md) |
| Dependencies, identities and packaging | [Dependency design](docs/design/dependencies.md) |
| JavaScript backend (planned) | [JavaScript backend design](docs/design/js-backend.md) |
| Imported source groups, licenses and native adaptations | [Provenance](IMPORTS.md) |
| Agent working instructions | [AGENTS.md](AGENTS.md) |
