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

Choose coverage by the compiler defect it could reveal. In mixed integration
tests, keep the executable Ceylon behavior, public boundary or wrong-code
regression. Remove assertions and setup that only reproduce an interim
builder's receipts, historical slice layouts or private names. Add a
classfile or provenance assertion when output alone could hide a specific
compiler bug, such as a call resolving to the wrong runtime.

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

### Runtime growth review

For each milestone, the implementor includes a timing comparison in the
handoff and the independent reviewer checks it before approval. Use the
existing timed completion log and JUnit XML. Compare with the last accepted
run of the same command on a comparable host, JDK and worker configuration.
Identify both candidates and link their reports. Also check the batch-start
baseline for accumulated growth across individually small milestones.
If comparable evidence is missing, record the mismatch and use a matched
focused comparison of the affected cases where possible. Keep clean and
incremental wall times separate.

Record wrapper seconds and delta, which task finished last, and the times of
new, expanded or unexpectedly slower cases. Compare an expanded case with
its own prior time and a new case with the median of tests doing similar
work (for example, separate compilation plus a verified packaged launch).
Name the peer group. Use the remaining, unchanged cases to see whether the
slowdown was widespread. Forks overlap, so their summed JUnit seconds measure
work and cannot be added to predict wrapper time.

Use these starting thresholds to **open an investigation** if any applies:

- The wrapper grows by at least 15 seconds and 3% against the preceding or
  batch-start baseline.
- An existing case takes at least 5 seconds longer and grows by at least 25%.
- A new case takes at least twice the median of its peers and exceeds that
  median by at least 5 seconds.

An expensive new case can trigger review even when the full suite gets faster.
The reviewer can also flag a smaller increase when repeated setup or sustained
growth across a behavior family shows avoidable cost. These thresholds trigger
diagnosis. The existing 630-second completion limit still applies independently.

For a flagged increase, record a timing finding and run an investigation and
implementation round before approval. The investigator compares the changed
cases and unchanged controls, identifies the expensive step, and proposes a
coverage-preserving fix or a focused way to test the suspected cause. The
implementor measures that step, tries the viable change, and reports before
and after timings and which observable behaviors still run. Keep real process,
packaging and isolation checks wherever those behaviors are under test.

The independent reviewer closes the finding when the evidence shows one of
three outcomes: the avoidable work was removed, the residual cost is needed
for a named behavior and a cheaper approach would lose specific coverage, or
matched measurements account for the signal as run-to-run variation. Record
the measured seconds and supporting evidence in the milestone record and
feedback history. A faster retry alone does not establish variation. An
unexplained increase receives **CHANGES REQUIRED** and follows the existing
review/fix cycle. Use the normal completion command after code, build or
fixture changes. An evidence-only round may reuse the matching full run.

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
