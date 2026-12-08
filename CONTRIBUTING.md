# Contributing to Ceylon Fenix

The goal is Ceylon source to typechecker to Java source to stock javac and ordinary
class directories/JARs on modern JVMs. Prioritize a broad subset of real programs,
then widen compatibility. [STATUS.md](STATUS.md) records current results;
[ROADMAP.md](ROADMAP.md) records future direction and pending decisions.

## Guiding principle

Ceylon is maintained by a small group contributing when they can. Prefer
solutions that keep working without regular upkeep and can be advanced with
occasional effort: build on standard, widely maintained tools and ecosystems
(the JDK and `javac`, Maven/Gradle, npm) instead of Ceylon-specific
infrastructure, and make Ceylon artifacts fit the tooling people already use.
When weighing options, favor the one that will not need ongoing maintenance.
[Legacy to Fenix](docs/legacy-to-fenix.md) explains the decisions this has led to.

## Project decisions

Changes to these decisions require user agreement:

- JDK 25 minimum; standalone Gradle with pinned wrapper 9.2.1; subprojects model,
  typechecker, language, jvm and cli. The language project owns original language
  source/native inputs and exports bootstrap/test resources; the JVM project
  compiles the runtime. Add a subproject only for a clear responsibility.
- No forked javac, CMR, JBoss Modules, .car output or remote module lookup.
  Dependencies are explicit local classpath/module-path inputs.
- Emit Java source and compile it in-process with stock javac.
- Port the legacy compiler-java generator, retaining its original packages,
  class/method names and proven transformer rules. When the legacy transformer
  handles a construct, port that logic instead of inventing a per-case lowering.
  See [backend design](docs/design/transformer-backend.md).
- Preserve the historical 1.3.4 JVM calling convention, linking source-built
  language/common/model JARs. Historical binaries are not build inputs.
- Preserve the Ceylon-facing API and original .ceylon language sources.
  Behavioral/API changes require explicit agreement.
- Follow [dependency/packaging design](docs/design/dependencies.md), including
  artifact identity, JPMS and local runtime registration decisions.
- Keep generated Java usable with stock javac alone. A correctness-dependent
  post-javac transform requires an explicit decision and a plain-Java alternative.

The sibling ceylon-eclipse checkout is reference material only; builds must not
read it. Copy necessary inputs with provenance instead.

## Sources and licenses

Retain original packages, copyright/license headers and keep imported files close
to their upstream form. Remove unsupported infrastructure instead of stubbing it.
Mark adaptations with concise Fenix comments. Record each imported file group in
[IMPORTS.md](IMPORTS.md): original path, legacy revision, license and adaptation.
Individually adapted native files are listed there. Keep all license files in
licenses and package applicable notices. Compiler-java is GPLv2 with Classpath
Exception; frontend/model/common/language sources retain Apache-2.0 licensing.

## Tests and changes

For documentation-only changes, including specification sources and publishing
tasks, run only relevant documentation checks: links, formatting, source/license
provenance and affected rendering/publishing tasks. Do not run compiler/runtime
test suites or the full pre-merge matrix for these changes.

Tests check behavior: successful programs compile/run with expected output;
invalid code yields expected diagnostics. Do not assert rejection of valid code
or generated names/layouts without a specific regression to protect. Keep all
ordinary tests green; remove obsolete tests rather than keeping them red.
Do not change imported corpus, language or SDK test expectations to claim progress.

The legacy corpus is the compatibility measure. Its runner reports pass/fail
counts and fails on must-pass regressions, while unsupported cases remain
measurements. Record counts in STATUS. CLI acceptance programs are a separate
required behavior suite. Language and SDK suites retain original inputs.

Build/focused feedback and sequential pre-merge commands are in
[docs/development.md](docs/development.md), including POSIX distribution validation.
There is no timing budget; note suites exceeding about ten minutes in STATUS.
Report accurately what ran, passed, failed or was skipped. Keep user documentation
aligned with behavior. Generated files/logs/scratch output belong in ignored
build directories. Commit coherent working steps with conventional messages.
