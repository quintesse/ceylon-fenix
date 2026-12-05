# Legacy compiler corpus

Run the complete measurement independently of the normal suite:

```powershell
.\gradlew.bat :jvm:provisionCorpusInputs # once, with network access
.\gradlew.bat :jvm:corpus --offline
.\gradlew.bat :jvm:corpus --offline '-Pcorpus.folder=expression'
.\gradlew.bat :jvm:corpus --offline '-Pcorpus.reportOnly=true'
```

The task compiles through `CeylonJvmCompiler` and stock JDK 25 javac.
It never reads the reference checkout. The usual `test` task runs `smoke.txt`
(20 cases across folders and the four Task 4 programs) and the runner's own
checks. `:jvm:corpus` runs everything and fails on any `must-pass.txt` regression.
Other corpus failures are measurements, not build failures.

Options (quote dotted Gradle properties in PowerShell):

| Property | Default | Meaning |
| --- | --- | --- |
| `corpus.workers` | 8, bounded by available processors | Concurrent compiler worker JVMs |
| `corpus.timeoutSeconds` | 30 | Hard limit for a complete case, including startup and all stages/runs |
| `corpus.folder` | all | Select comma-separated top-level folders, including `task4` |
| `corpus.limit` | all | First N selected cases, for cost probes |
| `corpus.selection` | all | Path to a newline-separated list of case IDs for focused checks |
| `corpus.output` | `build/corpus` | Report/artifact directory, relative to `jvm` |
| `corpus.profile` | false | Record per-case compiler phase JFR and bootstrap milliseconds |
| `corpus.reportOnly` | false | Regenerate reports for the last selection from saved results, preserving measured runtime |

Before the full measurement, four Task 4 cases in one worker took 9.120 s;
case durations summed to 8.820 s, including 5.804 s (66%) in language
bootstrap. The runner therefore uses parallel JVMs. Each compilation owns a
fresh checked language graph and ASTs; transformer passes mutate models, so no
checked graph is shared between cases. In a 48-case expression profile, bootstrap
took 77.998 of 105.147 aggregate seconds (74%). Boxing preparation mutates
language declarations, so graph reuse would need a separate isolation solution.
A worker is recycled after 64 cases; smoke tests also reuse a worker process.
The parent enforces the deadline by killing the worker and its descendants.
Workers catch `Throwable` (including stack overflows and javac exceptions);
process death or timeout produces a result and the next case starts a new worker.

`jvm/build/corpus/results.tsv` contains one row per selected case, including
compiled/ran/passed flags, normalized first cause, elapsed milliseconds and
artifact location. `summary.md` contains the per-folder table and the top 20
first causes, each with up to two examples. The total measured runtime includes
worker startup, compilation, execution and shutdown. Gradle also prints its
complete task/build elapsed time. Each case directory contains a properties
result, raw diagnostics, exception details, run logs, and the generated Java
under `stage-N/generated-java/`. The matching `.src` paths are in `cases.tsv`;
compare by hand, since the references include fork-only syntax such as LetExpr.
Partial folder/limit runs replace the two aggregate reports. Case directories
are refreshed when that case is selected; directories from earlier selections
may remain and are not included in the aggregate counts.

## Manifest and expectations

`cases.tsv` is a static UTF-8 TSV derived from legacy `CompilerTests` and all
`*Tests*.java` compilation tests in the included folders. It has eight columns:

| Column | Meaning |
| --- | --- |
| `id` | Stable legacy class/method identity, or an `input/` compile probe |
| `folder` | Summary grouping |
| `stages` | Ordered compilation batches (`|` separates stages; commas separate files compiled together) |
| `references` | Legacy `.src` paths for each stage; some ignored legacy cases have no reference file |
| `error_lines` | Expected error-line multiset for each stage; an empty stage expects compilation success |
| `runs` | Semicolon-separated `zero-based-stage:qualified-entry` invocations |
| `notes` | Expected stdout file, expected JVM exception, legacy ignore information or unavailable harness expectations |
| `origin` | Legacy test class and source line used during extraction |

Compilation stages retain local class directories on the next stage's explicit
classpath. Java fixtures are compiled with stock javac; later stages use the
ported metadata loader over these explicitly supplied classfiles. Missing
modules and unresolved mixed Java/Ceylon cycles are measured as failures.
Ordinary packages follow the source path;
`PackageIssuesTests` retains its overridden source root.

Gradle's dedicated `corpusInputs` configuration pins the Maven versions found in
the corpus descriptors. `provisionCorpusInputs` writes an explicit local-file
manifest; only `:jvm:corpus` receives it, and neither compiler nor runner performs
resolution. Libraries are scoped to each stage's enclosing module imports and
retained for dependent stages and runtime execution. The ordinary `test` task
does not resolve or use this configuration.

`prerequisites.tsv` records dependent source roots, prerequisite batches in the
legacy order, optional Java module identities, and the original harness location.
Each prerequisite gets a separate output directory. Original manifest stage
numbers still select diagnostics and runtime invocations; prerequisites do not
change case expectations. Omitted JVM-native module descriptors and package
descriptors are restored only when their imports are available from the explicit
libraries, earlier compilation outputs or running JDK. An unavailable nested
module prevents falling back to an ancestor module descriptor.
When incremental stages replace a classfile, dependency/runtime input views use
the newest definition and retain earlier, unreplaced declarations. Original stage
outputs stay separate and unchanged; supplied API JARs are not filtered.
`source-context.tsv` records package-annotation companion sources and overridden
source roots from the legacy harness; their original test locations are recorded
alongside the inputs. An optional fifth column scopes a context to a case-ID
prefix, preserving PackageIssuesTests' deeper source roots without changing
the same files' source context in other harnesses.

For source comparisons, passing means the emitted Java compiles, without an
exact textual comparison or an invented entry function. Run cases follow
`CompilerTests.run`: invoke a top-level function or construct a class in a fresh
JVM with assertions enabled. Success means all legacy Ceylon assertions return
normally, or the native helper's expected JVM exception is observed. Task 4
also checks exact stdout. Error cases pass only when compilation fails and the
frontend error lines match the expected multiset; a codegen exception cannot
satisfy that expectation. Counts of compiled cases exclude expected-error passes.
`Ran` includes completed runtime processes that exit unsuccessfully.

There are 2,050 measured cases, including 101 supplemental `input/` compile
probes for copied sources without a literal legacy compilation invocation.
Those probes measure compilation only. Disabled legacy comparisons are included
and marked. Warning-only legacy checks currently measure compilation. Legacy
repository launchers, custom reflection assertions, or unresolved harness setup
are recorded in notes; successful compilation alone never passes such a case.
Their first compile failure is still reported if compilation fails first.
No external repositories, SDK test suites or old compiler test classes are executed.
`:jvm:sdkModules` compiles the seven copied SDK modules listed in
`../sdk-modules.tsv`, without reading a sibling checkout. Corpus receives
`build/sdk/inputs.tsv` as a second explicit input manifest. Its fourth column
lists the SDK dependencies that must accompany a selected JAR; the runner
passes that closure explicitly and restores JVM descriptors when those inputs
are available. SDK versions are exact, with no substitution for older imports.

Imported inputs are byte-identical to legacy revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`: 2,164 Ceylon inputs, 1,600
reference sources and 116 Java fixtures. Task 9 also copies four unchanged Java-8
support sources from the same revision for the separate `com.ceylon.java8/1`
prerequisite. Exclusions are the repository,
packaging, compatibility and debugger/fork folders `cmr`, `cargeneration`,
`bc`, `compat`, `fordebug`; `model` (classfile model-loader and type-parser tests);
and `recovery` (fork-specific recovery-stub generation and execution of invalid
programs). Language/runtime suite classes that delegate to external test trees
are not inputs. Original license headers remain intact; see `IMPORTS.md`.
