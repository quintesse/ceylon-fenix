# Development

Use a full JDK 25 with JAVA_HOME/PATH selecting it. Gradle 9.2.1 is pinned,
including its distribution checksum. No JDK download is configured. Provision
build dependencies once before offline use. Run from the repository root;
use ./gradlew on POSIX and .\gradlew.bat in PowerShell.

## Build and focused feedback

```powershell
.\gradlew.bat assemble :cli:distribution :cli:installDist --offline
.\gradlew.bat :jvm:test --tests '*SomeTest' --offline
.\gradlew.bat :cli:test --tests '*CompileCommandTest' --offline
```

Assemble builds the language/common/model runtime from sources. Consumers stage
it under jvm/build/runtime/lib. The installed command is under
cli/build/install/ceylon-fenix/bin; see [the user guide](usage/ceylon-command.md).
Generated code, reports and scratch files belong under ignored build directories.

After grammar/tree-generator changes, demonstrate regenerated outputs and invalid
input rejection. Inputs live in typechecker/src/main/{antlr,tree} and src/treegen.
For clean regeneration use:

```powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
```

Staging uses Sync to remove obsolete artifacts. Verify that property after
changing distribution wiring. Compiler and frontend behavior tests use APIs;
installed-command tests exercise relocated archives and fresh homes.

## Pre-merge checks

Run these sequentially, recording actual counts/limitations in [STATUS](../STATUS.md):

```powershell
.\gradlew.bat test --offline
.\gradlew.bat :jvm:corpus --offline
.\gradlew.bat :cli:cliPrograms --offline
.\gradlew.bat :cli:distributionTests --offline
.\gradlew.bat :jvm:languageSuite --offline
.\gradlew.bat :jvm:sdkModules --rerun --offline
.\gradlew.bat :jvm:sdkCollectionSuite --offline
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

```powershell
.\gradlew.bat :jvm:compareAbi '-Pabi.before=build/before.jar' '-Pabi.after=build/after.jar' '-Pabi.output=build/abi' --offline
.\gradlew.bat :jvm:compareModel '-Pmodel.before=build/before.jar' '-Pmodel.after=build/after.jar' '-Pmodel.output=build/model-abi' --offline
```

Both require explicit inputs. Model comparison uses source-built common/model
support and writes properties, coverage, errors and explicit unknowns. Exit codes
are 0 equal, 1 differences, 2 invalid/incomplete traversal. Model equality is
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

```powershell
.\gradlew.bat :cli:posixDistributionTests '-Pposix.distro=Ubuntu-26.04' --offline
```

Omit `-Pposix.distro` to use WSL's default distribution. On Linux, run
`./gradlew :cli:posixDistributionTests --offline` with the same prerequisites.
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

