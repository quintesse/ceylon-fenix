# Post-M14 callable/capture investigation

2026-11-13. **Historical planning fixtures/probes; M15 is implemented and remains open.**
See [authorization §15.2](../../../docs/history/milestone-15-callable-capture.md#152-user-acceptance-and-implementor-handoff-2026-11-13).
Retain run.py as the preimplementation rejection experiment; add a separate
production runner rather than changing its historical expectations.
All new sources here are synthetic. No original library implementation is imported.
Run from `E:\ProjectsOther\ceylon\ceylon-fenix` with a provisioned JDK 25.

## Reproduce the investigation

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
./gradlew.bat :cli:prepareCompiler --offline --console=plain
# Separate read-only reference inspection; never a compiler input:
python specs/experiments/014-instance-state/inspect_sources.py --legacy ../ceylon-eclipse
python specs/experiments/015-callable-capture/run.py --jdk $env:JAVA_HOME
```

The reused source inspector verifies 26 git blobs at pinned upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` and compares working bytes, reporting
exact equality separately from newline-normalized equality. It traverses the
existing historical semantic graph; it does not regenerate that graph, compile
library code or establish a minimal execution closure. Supplemental native flatten
and Fenix source anchors are recorded in the investigation; sibling tracked files
were unchanged during inspection.

`run.py` creates a unique ignored `build/investigation-015/` directory, copies the
five compiler JARs, CLI, fixtures and existing M14 BaselineProbe.java, and records
commands, exits, stdout/stderr and input hashes. It runs:

1. Independent parser/semantic checks on 21 cases; two intended semantic failures.
2. 42 mixed API rejection batches in two argv orders, with fail-fast emitter and
   publication hooks; candidate CLI rejection with no output/staging.
3. Actual Fenix execution of the **closed M14** canonical program, class-directory
   and JAR, comparing its unchanged 26-line expected file and java.base jdeps.
4. A separate handwritten JDK 25 representation probe with no compiler classpath,
   comparing the proposed 31-line oracle, javap capture fields and java.base jdeps.

Every child process has a finite timeout; Java environment overrides are scrubbed,
user home is fresh, and subprocess arguments forbid sibling paths. This is an input
audit/copied-distribution check, not OS-enforced access denial. The runner does not
perform a clean build or full regression suite. Reversing argv is not a true
declaration/file/package traversal permutation; production acceptance must add those.

## Canonical Ceylon fixture (historical planning baseline)

The [candidate](candidate/) parses and independently typechecks today. At planning time, production
compilation **exited 1** on FunctionType/FunctionArgument admission.
These commands specify the future runnable acceptance; stop after a failed compile:

```powershell
$s15 = 'specs/experiments/015-callable-capture/candidate'
$o15 = Join-Path 'build' ('m15-acceptance-' + [guid]::NewGuid().ToString('N'))
& "$env:JAVA_HOME/bin/java.exe" -cp 'cli/build/parser/lib/*' cli/compile.java --source-root $s15 --out $o15 --entry app::run "$s15/api/Step.ceylon" "$s15/impl/Counter.ceylon" "$s15/app/run.ceylon"
# Run the following only after an approved implementation compiles successfully:
& "$env:JAVA_HOME/bin/java.exe" -cp "$o15/classes" org.eclipse.ceylon.fenix.generated.Program
& "$env:JAVA_HOME/bin/jar.exe" --create --file "$o15.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$o15/classes" .
& "$env:JAVA_HOME/bin/java.exe" -jar "$o15.jar"
```

Both executions must exactly match [candidate.expected.txt](candidate.expected.txt),
including final newline after platform normalization, exit 0 and empty stderr.
The independent frontend result comes from BaselineProbe invoking CeylonTypechecker
directly, **not** from the rejected compile pipeline reaching its checker.

## Runnable representation control now

```powershell
$p15 = Join-Path 'build' ('m15-prototype-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path "$p15/empty" | Out-Null
& "$env:JAVA_HOME/bin/javac.exe" --release 25 -proc:none -cp "$p15/empty" -sourcepath "$p15/empty" --module-path "$p15/empty" -d "$p15/classes" specs/experiments/015-callable-capture/RepresentationProbe.java
& "$env:JAVA_HOME/bin/java.exe" -cp "$p15/classes" RepresentationProbe
```

This is handwritten Java, never generated Fenix output. It demonstrates the
canonical trace and final-field/primitive invocation representation only; it
does not prove compiler capture analysis, admission, maps or library compatibility.
See [proposal](../../015-callable-capture.md) for the complete validation contract
and [history](../../../docs/history/milestone-15-callable-capture.md) for actual results.


## Production implementation acceptance

The sections above retain the planning baseline. Their rejection expectations and
handwritten representation results are historical; `run.py` and the prototype
remain unchanged. Use the separate `production.py` for the implemented M15 subset:

```powershell
./gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
python specs/experiments/015-callable-capture/production.py --jdk $env:JAVA_HOME
```

It copies and hashes the staged compiler, CLI, canonical inputs and probe sources
under a fresh ignored `build/acceptance-callable-capture/<timestamp-id>/`. It
executes the unchanged canonical application through Fenix as class directories
and executable JARs, requiring the exact 31-line oracle, exit 0 and empty stderr.
It also exercises carriers, required arities, nested/owner/loop capture, dispatch,
source aliases/packages, ordering, laziness, explicit local throwing helpers,
post-failure state and reference identity, primitive/final layout and java.base
closure. Helper-name collisions cover all ten canonical binaries in both directory
and JAR dependency forms. No handwritten representation substitutes for Fenix.

Admission fixtures are independently checked by `ProductionAdmission.java`, then
compiled with fail-fast emitter/publication hooks in six arrangements per family.
The probe writes actual source-file/package/declaration permutations; the CLI
also compiles those physical layouts. Syntax rejections are distinguished from
frontend errors and typed admission, including the retained frontend's rejection
of named indirect arguments. Both unused and meaningful untaken forms are covered.
All child processes have finite timeouts. Input hashes, command stdout/stderr,
binary inventories, source maps and summaries are retained. Fresh home, scrubbed
Java overrides and explicit local paths are audits, not OS-enforced denial.

See [implemented usage](../../../docs/usage/jvm-execution.md#required-callables-and-immutable-capture),
[implementation evidence](../../../docs/history/milestone-15-callable-capture.md#153-production-implementation-and-validation-2026-11-13)
and the [independent review handoff](../../015-callable-capture-review-handoff.md).
M15 remains open; independent review, closure and commits are subsequent steps.
No library files/APIs/native implementations changed. Newly demonstrated complete
unchanged original-library implementation closures: zero.


The actual host validation used an optional bounded source-launch I/O allowance:

~~~powershell
./gradlew.bat clean check :cli:prepareCompiler --offline --console=plain -PfenixSourceLauncherTimeoutSeconds=180
python specs/experiments/015-callable-capture/source_launch_allowance.py specs/experiments/015-callable-capture/production.py --jdk $env:JAVA_HOME
~~~

This preserves normal 30/45-second defaults and changes only Java source-launch
waits to at least 180 seconds. Generated application, javac/JAR/jdeps/API and M12
algorithm/runtime deadlines are unchanged. It overlays orchestration deadlines
only, never compiler classes or fixture expectations. The completed M15 run passed
339 commands, 79 negative families and 474 API batches; history §15.3 records the
exact copied-source environment and all passing regression gates.
