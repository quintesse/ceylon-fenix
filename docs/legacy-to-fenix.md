# Legacy Ceylon and Fenix: deliberate differences

This document records the lasting design decisions that make Ceylon Fenix
differ from the legacy Ceylon implementation (`ceylon-eclipse`). It is not a
progress report: current results are in [STATUS](../STATUS.md), open questions
and future work in [ROADMAP](../ROADMAP.md). Add to it when a new decision
creates a difference that is meant to stay.

## Guiding principle: sustainable with occasional effort

Ceylon is kept alive today by a small number of people contributing when they
can, not by a full-time team. Fenix is designed for that reality. Wherever there
is a choice, it prefers the option that keeps working without regular
maintenance and that can be moved forward in occasional bursts of effort:

- **Build on standard, widely maintained tools** (the JDK, `javac`, Maven
  repositories, Gradle, npm) rather than maintaining Ceylon-specific
  equivalents. Others keep those tools current; Ceylon benefits for free.
- **Fit into the ecosystems Ceylon runs on.** A Ceylon library or application
  should look like any other JVM (or JavaScript) artifact, so existing build
  tools, repositories, IDEs and deployment practices simply work with it.
- **Preserve what already works.** The language, its semantics and the proven
  compiler code are kept as close to the original as possible; only the
  infrastructure around them changes.

The decisions below follow from this principle.

## Compilation: Ceylon to Java source, compiled by standard `javac`

The legacy JVM compiler was a fork of `javac`: Ceylon code was translated into
`javac`'s internal syntax trees and compiled inside a modified copy of the Java
compiler. Every new JDK release meant rebasing that fork onto new compiler
internals, or staying on an ageing JDK.

Fenix keeps the legacy code generator (the transformers that decide how Ceylon
maps to the JVM) but has it produce ordinary, readable Java source, which the
JDK's own `javac` compiles. Supporting a new JDK is therefore usually just a
matter of using it.

- Generated Java is valid Java; Fenix compiles it in-process with stock `javac`.
- An optional post-processing step on the class files only restores debugging
  information (Ceylon file names and line numbers in stack traces, synthetic
  markers on generated helpers). Generated code does not depend on it for
  correctness, so the generated Java could also be compiled by an ordinary Java
  build.
- Ceylon constructs Java source cannot express directly (expression blocks,
  certain generic inheritance) are lowered to equivalent Java. Where Java's
  generics are stricter than Ceylon's, the Java-visible generic signatures are
  erased at those sites; the Ceylon metadata, and therefore what Ceylon code
  sees, is unchanged. See the [backend design](design/transformer-backend.md).

## Dependencies: standard artifacts, no Ceylon module repository

Legacy Ceylon had its own module repository system (CMR) with its own artifact
formats (`.car`), resolution and module runtime (JBoss Modules). Keeping a
separate repository ecosystem alive takes continuous curation and
infrastructure, and it set Ceylon apart from the tooling Java developers already
use, which made integration harder.

Fenix uses the dependency ecosystems that already exist:

- **Build tools resolve, Fenix validates.** Gradle, Maven (and on JavaScript,
  npm) fetch dependencies; the compiler and `ceylon` command receive them as
  ordinary local files and never download anything.
- **`module.ceylon` remains the source of truth.** Ceylon's module declarations
  and imports keep their full meaning; future build-tool plugins read them and
  feed them to the build tool.
- **One kind of dependency.** Every dependency is an ordinary artifact. If it
  carries Ceylon metadata, Ceylon uses it; otherwise it is used through Java
  interop. An import matches an artifact by Ceylon module name, Maven
  coordinates or Java module name. The legacy `maven:` prefix is accepted but
  no longer needed.
- **Strict visibility.** Ceylon code sees only what it imports, plus what those
  modules explicitly re-export. The legacy option to export all transitive Maven
  dependencies is not carried over.

See the [dependency design](design/dependencies.md).

## Packaging and runtime: ordinary JARs and Java modules

- Each compiled Ceylon module is a normal JAR that also carries a Maven
  `pom.xml` and a Java module descriptor (`module-info`). Ceylon modules map to
  Java (JPMS) modules: imports become `requires`, shared imports
  `requires transitive`, shared packages `exports`.
- Programs run with plain `java`, on the classpath or the module path. The
  runtime discovers the Ceylon modules present by itself when reflection (the
  metamodel) is first used; no special launcher is needed.
- One version of each module per process, as in ordinary Java applications.
- Information about the JDK (its modules and packages) is read from the JDK in
  use rather than from built-in lists, so new JDK releases need no updates.
  Only the fixed mapping of legacy Ceylon names for JDK modules (for example
  `javax.xml` for `java.xml`) is kept, for source compatibility.

## The language module

- `ceylon.language`, together with the model and common runtime libraries, is
  built from the original sources. The original `.ceylon` files are unchanged;
  the native Java implementation has minimal, documented adaptations
  (see [IMPORTS](../IMPORTS.md)).
- One deliberate behavior change: `min` over a general `Iterable` of `Float`
  values computed the maximum in the legacy runtime. Fenix fixes this upstream
  bug, including the handling of negative zero.
- First-class generic function values remain unsupported on the JVM, as in the
  original typechecker.

## Compatibility stance

- **Source compatibility** with Ceylon and `ceylon.language` is the goal.
- **Ceylon-level equivalence** of compiled code is required: the Ceylon model
  seen by other Ceylon code must match the legacy one. Fenix verifies this for
  the language module.
- **Binary compatibility** with artifacts produced by the legacy toolchain is
  not a goal in itself. Java-level details (class file version, generic
  signatures, names of generated helpers) may differ.

## Tools

- One `ceylon` command, built on the legacy tool framework, with `compile`,
  `run`, `describe`, `doc`, `fat-jar`, `new`, `bash-completion`, `version` and
  `help`. It works with local paths only; repository options are gone.
- Distributions are plain zip/tar archives containing the command, the runtime
  libraries, samples and documentation.

## Language specification publishing

The original DocBook specification sources are preserved unchanged under
`docs/specification/en`, with their Apache-2.0 license and attribution. A Gradle
`specification` task uses pinned, Maven-resolved DocBook xslTNG to generate HTML5.
The old Ant publishing targets, bundled publishing JARs, DocBook DTD/XSL trees
and presentation assets are omitted. See [Specification](specification/README.md).

## Legacy components not carried over

| Legacy component | Fenix |
| --- | --- |
| `compiler-java` (forked `javac`), `langtools-classfile` | Code generator kept; compilation by standard `javac`; JDK class-file APIs instead of the forked library. |
| `cmr`, `cmr-aether`, `cmr-webdav`, `cmr-js`, `aether` | Not needed: build tools resolve dependencies. |
| `runtime`, `module-loader` (JBoss Modules) | Not needed: plain `java` launches with runtime module discovery. |
| `runtime-externals`, `bootstrap` | Not needed: no repository assembly or distribution download. |
| `common`, `java-main`, `tool-provider`, `tools`, `dist` | Relevant parts merged into Fenix's `model`, runtime and `cli`; repository and deployment commands not carried over. |
| `dist/osgi`, p2 | Not carried over. |
| `ant-plugin` | Not carried over; Gradle and Maven plugins are planned instead. |
| `buildSrc`, legacy build scripts, release scripts | Replaced by a standalone Gradle build. |
| `compiler-js`, `language/runtime-js` | Planned; see the [JavaScript backend design](design/js-backend.md). |
