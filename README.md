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

With a JDK 25 selected through `JAVA_HOME` or `PATH`, build and install the
command:

```bash
./gradlew :cli:distribution :cli:installDist
export PATH="$PWD/cli/build/install/ceylon-fenix/bin:$PATH"

ceylon compile --source examples/samples/helloworld/source --out build/hello com.example.helloworld
ceylon run -p build/hello com.example.helloworld
ceylon describe examples/samples/helloworld/source
ceylon help compile
```

`run` prints `Hello, World!`. `describe` prints
`module com.example.helloworld/1.0 (com.example:helloworld:1.0)`.
Dependencies are passed with `--classpath`/`-cp` or `--module-path`/`-p`; the
language runtime is included automatically.

Prebuilt archives are attached to the
[GitHub releases](https://github.com/quintesse/ceylon-fenix/releases). Locally
built zip and tar archives are in `cli/build/distributions`. Unpack either, keep
`bin` and `lib` together, and add `bin` to your `PATH`. The distribution
includes sample projects; see the [user guide](docs/usage/ceylon-command.md).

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
