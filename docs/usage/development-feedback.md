# Development validation

Freeze code, build inputs and fixtures. From ceylon-fenix with JDK 25 and
provisioned dependencies, choose exactly one timed completion command. When
clean regeneration is required, use the clean command below. Otherwise run:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

This is the single maintained suite for parser/checker behavior, JVM execution,
original library bodies, defect regressions, real CLI processes, dependencies
and packaging. Gradle 9.2.1 applies --rerun to all selected test tasks; compilation,
generation and staging may remain incremental. There are no milestone filters,
tags or shards. Ordinary check uses the same coverage. Model currently has no
test sources; cli, jvm and typechecker tests must all execute freshly.

Reports are in each module's build/test-results/test/ and build/reports/tests/test/.
Failed assertions fail Gradle. Filtered runs provide focused feedback, never
full completion evidence.

| Stage | Work |
| --- | --- |
| Editing | Changed case and affected tests, without clean |
| Checkpoint | Affected behavior families; broaden for shared lowering changes |
| Completion | Freeze code/build/fixtures; run the unfiltered command once |
| Independent review | Reuse the full result for identical inputs; probe a concrete uncovered risk and rerun affected cases after fixes |

For focused feedback:

~~~powershell
.\gradlew.bat :jvm:test --tests '*TextPredicateCompilerTest' --offline --console=plain --max-workers=4
.\gradlew.bat :cli:test --tests '*ParseCommandTest' --offline --console=plain --max-workers=4
~~~

Run one suite invocation at a time and keep JUnit thread concurrency disabled.
Project-level parallel scheduling lets independent project test tasks overlap
in both completion commands within a global limit of four Gradle workers. The
JVM test task can use up to three isolated worker JVMs, and the other test
tasks each use one. These per-task fork limits stay in effect when the tasks
overlap. Test workers share
no compiler models. Each compiler invocation owns fresh models and isolated
outputs. Immutable fixtures may be shared. Diagnose expensive cases, processes
and host I/O before retrying a stall. Keep existing test deadlines while
measuring performance.

Time the entire wrapper invocation with a PowerShell stopwatch, including staging,
child programs and reports. Record environment, command, seconds, exit, totals and
report paths in [the feedback history](../history/development-feedback.md).
The full maintained suite must finish in **less than 630 seconds** on the normal
JDK 25 development machine. Diagnose/revise an over-budget run; if necessary
behavior blocks the budget, report its measured cost and leave completion open.

### Report-only CPU accounting on Windows

Use the collector for a diagnostic run in a PowerShell child process. Leave
other Gradle suite invocations idle while it runs.

~~~powershell
powershell.exe -NoProfile -File scripts/measure-gradle.ps1 -ReportPath build/gradle-process-time.json
~~~

The default `Incremental` mode runs the fresh offline suite above. `-Mode Clean`
selects the clean command below. Both add `--no-daemon` so Gradle runs within
the measured Windows Job Object, including any single-use daemon, test workers
and short-lived child processes. The JSON records the exit code, wrapper elapsed
time, elapsed time through process-tree exit, and user and kernel CPU time.
Total CPU is measured in core-seconds and can exceed wall time. The script
returns Gradle's exit code. This diagnostic invocation supplies CPU data alongside
the existing completion procedure. The documented commands, time limit and
per-test deadlines still apply.

Production build/generator changes affecting generated or distribution outputs
require this single completion command:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

After `clean`, `check` executes every participating test task freshly. Count this
entire invocation against the same 630-second limit. A successful run completes
suite validation for these inputs. Changes to
grammar/tree generation also demonstrate regeneration and rejection of invalid
generator inputs. Check Sync cleanup when changing distribution wiring.

Future milestones start with an executable example or observable diagnostic.
Investigate a concrete uncertainty, then promote the example into its existing
behavior family. Keep fixtures in ordinary test resources. Combine compatible
successes; keep rejection causes independently observable. Use direct APIs for
ordinary checking/lowering and real subprocesses for launch, status/streams,
runtime linkage and packaging contracts. Add permutations only for a concrete
interaction or defect.

All historical M1–M19 gates, the M11 matrix/coordinator, M19 candidate driver,
migration flags and standalone infrastructure scripts are retired from required
validation. Their files and dated evidence remain archival. The consolidation
coverage/retirement table in the feedback history replaces their old inventories
as active validation policy. New milestones extend this suite, without adding
predecessor gates.
