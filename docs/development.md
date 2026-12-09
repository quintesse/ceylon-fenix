# Development

Use a full JDK 25 with JAVA_HOME/PATH selecting it. Provision build
dependencies once before offline use. Run from the repository root (on Windows,
use `gradlew.bat` in place of `./gradlew`).

## Build and focused feedback

```bash
./gradlew assemble :cli:distribution :cli:installDist --offline
./gradlew :jvm:test --tests '*SomeTest' --offline
./gradlew :cli:test --tests '*CompileCommandTest' --offline
```

Assemble builds the language/common/model runtime from sources. Consumers stage
it under jvm/build/runtime/lib. The installed command is under
cli/build/install/ceylon-fenix/bin; see [the user guide](usage/ceylon-command.md).
Generated code, reports and scratch files belong under ignored build directories.
Test and JavaExec JVMs, plus captured Java subprocesses, use explicit UTF-8 output;
Windows' native code page can otherwise replace Unicode or produce unreadable logs.
Windows CI opts its disposable JDK launcher manifests into the standard UTF-8
process code page with the installed Windows SDK, then verifies Unicode and empty
arguments before Gradle starts. This also covers the native argument conversion
which precedes Java's `main` and cannot be changed by `file.encoding`.
JUnit corpus workers allow 120 seconds for cold compilation; the standalone corpus
retains its 30-second per-case limit. Fault-injection recovery tests use 60 seconds.
CI also sets `-PfenixTestProcessTimeoutSeconds=120` for external tool/application
JVM startup, including `-Xverify:all` checks. The Java interop helper keeps its
20-second local default; the CLI helper keeps its 45-second default. Both wait
for forced termination before releasing logs and include captured timeout output.

After grammar/tree-generator changes, demonstrate regenerated outputs and invalid
input rejection. Inputs live in typechecker/src/main/{antlr,tree} and src/treegen.
For clean regeneration use:

```bash
./gradlew clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
```

Staging uses Sync to remove obsolete artifacts. Verify that property after
changing distribution wiring. Compiler and frontend behavior tests use APIs;
installed-command tests exercise relocated archives and fresh homes.

## Language specification

```bash
./gradlew specification checkSpecification
```

This renders the original language specification to `build/specification/index.html`
with local styling, license and provenance notices. The first run resolves pinned
DocBook xslTNG tools from Maven Central; subsequent runs support `--offline`.
The task does not build the compiler or runtime. Sources, maintenance instructions
and output checks are described in [Specification](specification/README.md).
For changes confined to specification sources or publishing, use these focused
checks; the compiler/runtime suites below are unnecessary.

## Pre-merge checks

For compiler/runtime changes, run these sequentially, recording actual counts and
limitations in [STATUS](../STATUS.md). Documentation-only changes require only
the relevant documentation checks described in [CONTRIBUTING](../CONTRIBUTING.md).

```bash
./gradlew test --offline
./gradlew :jvm:corpus --offline
./gradlew :cli:cliPrograms --offline
./gradlew :cli:distributionTests --offline
./gradlew :jvm:languageSuite --offline
./gradlew :jvm:sdkModules --rerun --offline
./gradlew :jvm:sdkCollectionSuite --offline
```

Use --rerun to force otherwise up-to-date tests. Normal test includes a small
corpus smoke and one installed hello smoke; the full distribution matrix is
separate. Corpus fails only on must-pass regressions, and measures other failures.
The language suite enforces every supported group and runs the original Java
runtime tests. SDK builds cover seven modules; the separate collection task
builds ceylon.test and runs original collection tests independently on both paths.
There is no timing budget; note suites exceeding about ten minutes in STATUS.

Reports: each project's build/reports/tests, jvm/build/{corpus,language-suite,sdk,
sdk-collection-suite}, cli/build/{cli-programs,test-results/distributionTests}.
Provision corpus-only Java dependencies with :jvm:provisionCorpusInputs before
offline runs. Runner options and manifest semantics are in the
[corpus guide](../jvm/src/test/resources/legacy-corpus/README.md).

## Compare two builds

The comparison tools live in the JVM test source set and are not shipped.
Save a before JAR outside the normal output tree, build the after JAR, then:

```bash
./gradlew :jvm:compareAbi -Pabi.before=build/before.jar -Pabi.after=build/after.jar -Pabi.output=build/abi --offline
./gradlew :jvm:compareModel -Pmodel.before=build/before.jar -Pmodel.after=build/after.jar -Pmodel.output=build/model-abi --offline
```

Both require explicit inputs. Model comparison uses source-built common/model
support and writes properties, coverage, errors and explicit unknowns. Exit codes
are 0 equal, 1 differences, 2 incomplete model traversal. Model equality is
required for erasure changes; see [bootstrap design](design/language-bootstrap.md).
Java ABI comparison writes before/after inventories and raw differences.

`:jvm:compareCorpus` compares complete saved corpus outcomes,
first causes and generated Java hashes, including module descriptors. Supply
-Pcorpus.before, -Pcorpus.after and -Pcorpus.comparison paths relative to the root.
Profiling is opt-in with -Pcorpus.profile=true and -Pcorpus.cpuProfile=true;
selection/output/worker settings are documented in the corpus guide.

## POSIX distribution verification

On Windows with WSL, select a Linux distribution containing a full JDK 25 or
newer, Python 3, Bash, GNU tar and `findmnt`:

```bash
./gradlew :cli:posixDistributionTests -Pposix.distro=Ubuntu-26.04 --offline
```

Omit `-Pposix.distro` to use WSL's default distribution. On Linux, run
the same task without `-Pposix.distro`, with the same prerequisites.
The task builds the tar and the local SDK dependencies. It skips with a reason
when Linux/WSL or the required tools are unavailable; command failures after
the prerequisite check fail the task. It does not install prerequisites.

The harness copies the tar and SDK JARs into a fresh directory under
`~/build/ceylon-fenix-posix` on the Linux filesystem, rejects Windows mounts,
and unpacks there with tar. It invokes `bin/ceylon` directly without changing
permissions or line endings. Coverage includes help, all four original samples
(compile/run/describe and both JVM paths), all four scaffolding templates,
API docs, a fat JAR launched with `java -jar` and metamodel use, version edits,
the shipped Bash adapter, symlink launching, spaces and empty/Unicode arguments.

Per-command output, exit codes and timings are saved in
`cli/build/distribution-posix-tests/results.json`; the log names the retained
Linux workspace. Delete old run directories there when no longer needed.

## Continuous integration and releases

GitHub Actions run on every push and pull request
(`.github/workflows/ci.yml`). A `changes` job compares the full pull-request diff
against its merge base, or all commits in a push against the previous tip.
Changes limited to `docs/**`, `.md` files, `LICENSE`, `licenses/**` and
`gradle/specification.gradle` skip the compiler/runtime jobs below. Mixed changes,
other build/CI files and unavailable comparison history run the full suites.
The workflow itself still runs, so existing required jobs can report as skipped.
Routine Markdown-only changes run change detection only; check affected links and
formatting locally. CI does not currently provide a general Markdown link checker.

- `documentation` on Linux and Windows runs `checkSpecification` only when
  non-Markdown files under `docs/specification/`, its Gradle publishing script,
  its license, shared Gradle/wrapper setup, checkout attributes or the CI workflow
  change. README-only edits, including the specification README, skip this job.
  Releases and unavailable comparison history still request full validation.
  Generated HTML is retained as a workflow artifact when the job runs;
- `test` on Linux and Windows;
- `corpus` (`:jvm:corpus`; the summary is kept as a workflow artifact);
- `cli`: `:cli:cliPrograms` on Linux and `:cli:distributionTests` on Linux and
  Windows;
- `language-and-sdk`: `:jvm:languageSuite`, `:jvm:sdkModules`,
  `:jvm:sdkCollectionSuite`;
- `posix-distribution`: `:cli:posixDistributionTests` natively on Linux. The job
  fails if the task skipped itself because of missing prerequisites.

Reports of failing jobs are attached to the workflow run as artifacts.

To release (`.github/workflows/release.yml`):

1. Set `version` in the root `build.gradle` (for example `0.1.0`, or
   `0.1.0-rc1` for a trial release), update `VERSION=` in the README quick
   start, and commit.
2. Tag the commit `v<version>` (for example `v0.1.0`) and push the tag.

The release workflow explicitly sets CI's `force-full` input, so documentation
path filtering never skips release validation. It checks that the tag equals
`v<version>`, runs the full CI, builds
`ceylon-fenix-<version>.zip` and `.tar` with SHA-256 checksums, and creates a
GitHub release with them. Versions starting with `0.` or containing `-` are
marked as pre-releases. It can also be started manually from the Actions tab
by selecting the tag in "Use workflow from".
