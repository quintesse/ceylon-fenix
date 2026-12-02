# Development feedback investigation

## 2026-11-13: M15 turnaround investigation

User requested investigation and improvement suggestions after the slow
"Implement M15 callable capture" session. Read PLAN, project instructions,
M15 implementation history/handoff, test build configuration, CLI/JVM helpers,
production runners and semantic/bootstrap implementation. Baseline: `975ae32`.

Read the actual implementation chat (`01a1d41a-7d60-72a1-993a-3d4d3358eab3`),
including commands and progress messages. Its metadata records 14,998,049 ms
(4h 10m rounded). Concurrent commands and prerequisite waits prevent a simple
sum of tool durations from attributing the whole session.

Saved implementation evidence inspected under
`C:/Users/tako/.codex/tmp/m15-20261113/ceylon-fenix/`:

- `m15-clean-180.log`: successful clean build, 42m 12s, 24 executed tasks.
- `build/m15-final-regressions.json`: ten successful gates, 3,095.71 seconds.
- `build/m15-final-infrastructure.json`: successful children, 248.42 seconds.
- M15 successful production command duration: 597.362 seconds in chat record.
- CLI/JVM/typechecker `build/test-results/test/TEST-*.xml`: 280 tests,
  zero failures/errors; summed suite times 1,687.649 / 537.534 / 71.639 seconds.
- Completed M9–M15 `commands.json`: 1,698 commands, 1,406 Java source launches.
  Excluded interrupted evidence directories from these totals.

Later independent-review XML in the authoritative E: checkout: same test counts,
zero failures/errors, summed suite times 109.233 / 638.628 / 67.029 seconds.
History §15.4 supplies the 13m 39s review build result. This is observational
cross-run comparison, not a controlled drive benchmark.

Executed a small sequential probe from the project root with staged compiler
JARs and JDK `25.0.4.1+1-temurin-jbang`; prototype command was
`python build/feedback-profile/profile.py`. Exit 0. Bare Java startup median
40.5 ms; source/precompiled semantic-rejection medians 2.659/2.398 seconds;
subsequent in-process semantic-call median 1.197 seconds. Source/precompiled
syntax-rejection medians 445/178 ms; subsequent in-process median 1.9 ms.
Full sample values remain locally in `build/feedback-profile/results.json`.
The preserved portable probe is
`specs/experiments/development-feedback/profile.py`; its README documents reruns.

The [recommendations](../../specs/development-feedback-investigation.md) distinguish
observed measurements, source-traced costs, unmeasured hypotheses and proposed
budgets. They propose tiered validation, an M11 in-process JUnit pilot, a coverage
ledger, retained subprocess contracts, consolidated infrastructure checks and
later bootstrap profiling. Official Gradle/JDK documentation was consulted for
worker reuse/filtering and source-file launch behavior.

No compiler/build/test policy changed, no existing test was disabled, and no full
suite was rerun for this investigation. The probe uses explicit local staged
JARs; inspection of its command paths shows no sibling checkout dependency.
No OS-level filesystem/network denial is claimed. Implementation of the proposed
test consolidation and adoption of new final-gate requirements remain future work.

The preserved portable probe was then executed with the documented command and
exited 0. Evidence: `build/feedback-profile/run-c7779c5c/`. Semantic-rejection
medians were 2.778 seconds via source launch, 2.482 seconds via precompiled launch
and 1.210 seconds for subsequent in-process calls, consistent with the initial
sample. Python syntax, new local document links and the CRLF-aware tracked diff
check passed. Only investigation documents, plan/index links and the standalone
timing probe were added; no commit was created.

## 2026-11-13: adopted tiers and M11 harness pilot

User approved the first tooling increment after investigation: explicit validation
tiers and a measured M11 in-process JUnit pilot, followed by independent review.
Baseline HEAD: `975ae329f97946624c33d1e5bb6b8198284edd6e`. Existing investigation
documents/probe were preserved. No compiler, library, bootstrap-sharing, runtime
input or language policy changed. No worktree or commit was created.

Adopted [validation guidance](../usage/development-feedback.md) supersedes the
earlier recommendation-only status; the investigation findings above remain
historical. The [coverage ledger](../../specs/011-interface-chains-coverage.md)
maps every old M11 assertion group. The current full M11 gate combines 280 named
in-process cases with retained external canonical/physical/isolation checks and
three actual source-launch negative boundaries. Other milestone/infra gates
remain active as explicitly listed in the guide. Ordinary `test`/`check` excludes
only the new acceptance tag and preserves all previously existing tests.

The negative resource was compared with the old runner's generated physical
fixtures: all 172 declaration/use source units match after platform-newline
normalization (`build/m11-fixture-parity.json`). Each new case preserves its
family, declaration/use/file placement and argv order, with fresh files, models
and outputs. The direct frontend probe remains once per physical fixture,
on order0; no mutable model/result cache is shared between cases.

### Baseline and focused development checks

Executed the old production runner before editing its script, alone against the
existing staged distribution:

```powershell
python specs/experiments/011-interface-chains/production.py --jdk C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang
```

Passed: **345 commands, 280 API rejection batches**, 32 excluded and twelve
semantic families, exact 25-line classes/JAR oracle. Evidence:
`build/acceptance-interface-chains/20261113-201749-46d31625/`; log:
`build/m11-feedback-baseline.log`. Saved `baseline-production.py` is the HEAD git
blob loaded by the process before harness edits; `baseline-provenance.json`
records its hash. Canonical sources and copied compiler JAR hashes are in
`input-sha256.json`.

Measured interval: **724.795 seconds**, evidence-directory creation through
completed summary write. This wall-clock harness interval excludes Python
startup/imports and final print/exit. An attempted OS-process ExitTime watcher
did not retain ExitTime; no exact process-duration claim is made. Measurement:
`build/m11-feedback-baseline-timing.json`. The historical 742-second M15-era run
was not substituted for this baseline.

Focused development caught a CRLF fixture-delimiter initialization error, fixed
by normalizing resource newlines before splitting; this changed only the new
harness. First failed attempt: `build/feedback-m11/20261113-202954-00c55690/`.
An environment-variable selector attempt did not reach Gradle's test JVM and
started the unfiltered matrix; it was stopped after approximately one minute
(`build/feedback-m11/20261113-203017-90c30a6c/`). It is interrupted development
evidence, not acceptance or timing-comparison evidence. No host stall was observed.

Explicit selection then passed:

```powershell
./gradlew.bat :cli:m11Acceptance --rerun '-PfenixM11Case=^typed-no-implementor/v0/order0$' --offline --console=plain
./gradlew.bat :cli:m11Acceptance --rerun '-PfenixM11Case=^does-not-exist$' --offline --console=plain
```

The first passed one fresh case (6-second Gradle run; 4.715-second JUnit case).
The second intentionally failed with “case selector matched no cases”. Saved
logs/XML: `build/m11-focused.log`, `build/m11-focused.xml`,
`build/m11-zero-selector.log`, `build/m11-zero-selector.xml`. Invoking the
aggregate's `require_complete_matrix` helper on the one-pass and failed XML
rejected both: complete acceptance requires 280 distinct passing, unskipped
cases. These expected failures are not passing gates.

Full ordinary JUnit and aggregate M11 final validation follow below after
completion; source/test/build inputs are frozen for those gates.

### Final ordinary JUnit gate and matrix byte parity

```powershell
./gradlew.bat :model:test --rerun :typechecker:test --rerun :jvm:test --rerun :cli:test --rerun --offline --console=plain
```

Passed in **11m 31s**: 280 fresh tests, zero failures/errors/skips (101
typechecker, 144 JVM, 35 CLI). Three test tasks executed; eighteen dependency
tasks were up-to-date. No clean/regeneration or old milestone runners were
repeated. Log/timing: `build/feedback-final-junit.log` and
`build/feedback-final-junit-timing.json`. XML and module totals were copied to
`build/feedback-final-junit-results/`. Summed XML times: 66.592 seconds
typechecker, 515.136 JVM and 106.690 CLI. No stall, retry or timeout increase
was needed.

After this gate, review of fixture identity found the new tagged matrix wrote
LF while old Python wrote platform newlines. Before its first complete run,
the matrix-only file-writing setup was adapted to convert normalized resource
text once using `System.lineSeparator()`, then read the actual files for both
API and CLI as before. The ordinary gate excludes that new tag: all compiler,
ordinary test and their fixture/build inputs stayed unchanged, so its result
was retained without a redundant broad rerun. The excluded matrix source's
before/after hashes are in the archived ordinary-gate `summary.json`.

One fresh focused final matrix case passed again (6-second Gradle run), with
log/XML `build/m11-final-focused.log` and `build/m11-final-focused.xml`.
`build/m11-fixture-parity.json` now verifies **all 312 physical source files
byte-for-byte** against the baseline: 172 declaration/use units plus 140 valid
entries, with the same platform-newline rule. The complete new matrix runs
once on this final setup; only documentation/evidence changes follow it.

During read-only review, clarified an ambiguity in the clean-build trigger:
production build/generator changes affecting generated/compiler/distribution
outputs still require clean offline regeneration. The pilot's Gradle delta is
test registration/filtering only, so focused task execution and affected
acceptance are the appropriate checks; clean parser regeneration would not
verify that delta. AGENTS/usage/handoff now state this explicitly. This was a
documentation-only clarification during final acceptance; no code gate was
repeated or production regeneration requirement relaxed.

### Complete pilot acceptance and measured comparison

```powershell
python specs/experiments/011-interface-chains/acceptance.py --jdk C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang
```

Passed on the first complete final-setup run: **280 fresh named cases**, zero
failures/errors/skips, followed by **66 retained external tool processes**.
Exact canonical 25-line class-directory/JAR oracles, physical/source-map/default/
identity inspections, exception/evaluation-order assertions, fresh-home/input
hash/staging checks and the three real negative source-launch boundaries passed.

Aggregate evidence: `build/feedback-m11/20261113-204522-484c8d48/`, with copied
JUnit XML, `events.jsonl`, `input-sha256.json`, `summary.json` and
`comparison.json`; top-level log: `build/feedback-m11-final.log`. Retained tool
commands, individual monotonic durations and copied-input hashes:
`build/acceptance-interface-chains/20261113-205532-fc783bfb/`.

| Same-host run | Observed elapsed | Processes/cases |
| --- | ---: | --- |
| Old M11 full runner | 724.795 s (12m05s) | 345 external tools, including one API worker and 280 negative CLI source launches |
| New complete aggregate | 682.891 s (11m23s) | 280 cases in one reused Gradle worker; 66 external tools |
| New JUnit phase | 610.363 s | All 280 cases freshly executed; XML sum 608.783 s; zero per-case child processes |
| New retained external phase | 72.519 s | 66 tools, sequential; runner's own interval 72.371 s |

Observed elapsed reduction is **41.904 seconds (5.8%)**, modest rather than the
investigation's proposed acceptance budget. External tool launches fell by
**279 (80.9%)**; that count excludes Gradle batch/client/daemon coordination and
the one test worker. It is not a total OS process census. The old CLI pool used
three workers; the new JUnit matrix intentionally runs sequentially, without
mutable-state sharing or new parallelism. It preserves every compiler/CLI
invocation and direct physical-fixture frontend probe.

All five staged compiler JAR and four canonical source hashes match old/new.
All 312 generated source files match baseline bytes under the same newline
rule; the unchanged canonical oracle matches HEAD. Final aggregate manifest
hashes were checked again after completion: unchanged. Environment: Windows 11
Pro build 26200, host ESPERANZA, same E: checkout, JDK 25.0.4.1 Temurin, Gradle
9.2.1. Compiler/generator/build dependencies stayed incremental; cases, output
directories, external homes and test execution were fresh. OS/JIT warm-up and
host caches were uncontrolled. Baseline uses the documented filesystem-timestamp
interval, new run uses `perf_counter`; one sample each is not a stable benchmark.

The matrix's active CPU/tree traversal and continuing completed IDs were
inspected during execution; no stall, extra retry or deadline increase occurred.
The ~10-minute in-process phase shows process removal alone is insufficient.
Repeated semantic bootstrap remains a source-traced candidate bottleneck, not a
measured phase attribution here. A later isolation-audited experiment with at
most two process shards or explicit bootstrap phase profiling is a separate
proposal; no cache/model-sharing redesign or concurrency tuning was added.

Python syntax, 109 local documentation link targets and the CRLF-aware tracked
diff check passed. Source/tool argument inspection finds no sibling-checkout
dependency; no OS-enforced filesystem/network denial is claimed. No other
historical milestone suite was rerun for this harness-only pilot. All ordinary
M1–M15 JUnit regressions remain active. Implementation validation is complete;
independent review is separate and is not claimed by the implementor.

## 2026-11-13: independent Astra Medium review

Reviewed the pilot against HEAD `975ae329f97946624c33d1e5bb6b8198284edd6e`.
No actionable defects found. Inspected the old/new assertion mapping, Gradle
separation, selector/completion checks, fresh invocation-owned state, retained
canonical/physical/isolation assertions and unchanged ordinary collision,
dependency mutation and publication tests. Independent Python AST extraction
confirmed all 44 resource declaration/use pairs exactly equal the HEAD runner;
physical filename/variant/argv construction matches the original implementation.
No compiler, library or dependency-policy change was introduced.

Fresh independent execution, after the complete aggregate finished:

```powershell
$env:JAVA_HOME='C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
./gradlew.bat :cli:m11Acceptance --rerun '-PfenixM11Case=(?x) ^(block-getter/v3|typed-no-implementor/v3|semantic-wrong-type/v0)/order[01]$' --offline --console=plain
```

Passed all six named cases in 15 seconds, covering syntax, typed admission and
semantic rejection, split files, reversed argv and stable diagnostic code 9000.
The regex's insignificant whitespace makes PowerShell quote the argument for
the Windows batch launcher. Two preliminary reviewer command mistakes (batch
pipe parsing, then a trailing-space no-match selector) were not passing gates.

Independent XML mutations confirmed rejection of partial, duplicate, failed,
errored and skipped matrices. A simulated nonzero first child exit stopped the
coordinator before reading stale passing XML or launching the external phase.
Four fresh JVM executions of the final retained artifacts (both source orders,
each as classes and JAR) matched the exact 25-line oracle, with explicit isolated
classpaths, working directory and fresh home. Evidence:
`build/feedback-independent-review/results.json`, `focused.xml`, and
`build/feedback-independent-focused.log`. The intentionally mocked failure
created `build/feedback-m11/20261113-205822-6a397d05/`; it is guard-test evidence,
not acceptance.

Inspected rather than repeated the full ordinary 280-test gate and complete
280-case/66-process aggregate. Their archived results and timing claims agree:
682.891 seconds versus the 724.795-second baseline, a modest observed 5.8% gain.
The different interval instrumentation, single samples and uncontrolled host
caches prevent a universal speedup claim. The revised production-build versus
test-task-only clean trigger is explicit and consistent; non-migrated milestone
gates remain active. No broad rerun, production/test edit or commit was made.
No OS-enforced filesystem/network denial or bootstrap-cost attribution is claimed.

## 2026-11-13: profiling-led feedback round

User approved a second bounded performance round on committed `a3c3101`, with
Sol Medium implementation followed by Astra Medium review. Initial tree was
clean. Scope: phase/JFR measurements before choosing an optimization, isolated
one/two-process M11 comparisons, meaningful guards and one appropriate final
ordinary/acceptance gate. No compiler/library semantics, legacy infrastructure,
source-body/API adaptation or bootstrap model-sharing/cache change was approved
or implemented. The final changes remain uncommitted for review.

### Causal measurements and choice

Added opt-in `org.eclipse.ceylon.fenix.CompilerPhase` JFR events. Scopes measure
resource read/UTF-8, bootstrap parsing/analysis/total, user parsing/analysis,
syntax admission, frontend total, lowering, emission, stage-file writes, javac
and publication. Disabled by default, no event stack traces, no models/timing
sink/global mutable compiler state. JFR is a standard JDK25 compiler-tool module;
generated application dependency checks remain java.base-only. Events close on
failures too, so an event duration alone does not assert success.

Reproducible initial measurement:

```powershell
./gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/development-feedback/phases.py --jdk $env:JAVA_HOME
```

Evidence: `build/feedback-phases/run-6a123416/`. Two fresh JVMs per syntax,
semantic and success fixture, four calls each, first cold compiler state and
three warm. These initial events preceded the final user-parse/stage-file scopes;
the later final-code profiles below supersede their phase detail. Semantic
bootstrap analysis took 6.04–6.48 seconds over four calls, while resource reads
took only 94–101 ms and parsing 318–334 ms. A short built-in profile JFR had
554 execution samples; tree/model traversal dominated top frames, with
SpecificationVisitor somewhere in 30 sampled stacks. This does not establish
a single hot visitor worth changing. JFR and exported samples are retained in
that evidence directory.

Decision: **do not add immutable resource caching for approximately 1% share**,
and do not skip semantic phases or share mutable bootstrap AST/models. Those
changes would not be a proven bounded improvement. Keep the reproducible
disabled-by-default phase instrumentation and improve harness concurrency only.

Final-code repeated profile/overhead comparison:

```powershell
python specs/experiments/development-feedback/phases.py --jdk $env:JAVA_HOME --events compare
python specs/experiments/development-feedback/phases.py --jdk $env:JAVA_HOME --events none --lib build/acceptance-interface-chains/20261113-201749-46d31625/distribution/lib
```

Evidence: `build/feedback-phases/run-ae8bbdd8/` (alternating no-recording,
enabled, enabled, no-recording) and `run-e8fe8cc6/` (saved uninstrumented
compiler, no recording). Each setting has two fresh JVMs per mode, one cold
plus three warm calls per JVM: cold n=2, warm n=6. `analysis.json` files record
means/medians/counts; JFR recordings and raw commands/results/hashes are retained.
All fixtures/results are identical. There is no compiler state cache between
calls; OS/JIT caches are uncontrolled.

| Final-code warm median (n=6) | Syntax rejection | Semantic rejection | Successful compile |
| --- | ---: | ---: | ---: |
| No recording | 0.431 ms | 1486.785 ms | 1667.678 ms |
| Enabled phase/profile recording | 0.428 ms | 1503.146 ms | 1546.502 ms |
| Saved uninstrumented compiler, no recording | 0.464 ms | 1463.033 ms | 1636.384 ms |

Final instrumented cold means/medians without recording (n=2) were 122.676 ms,
2348.786 ms and 2659.846 ms respectively; enabled recording gave 113.107 ms,
2378.641 ms and 2714.588 ms. Warm no-recording means were 0.488/1523.195/1635.494
ms; enabled means 0.471/1475.803/1582.576 ms. Variation is visible: these small
samples do not prove zero overhead or a stable profiler-induced slowdown.
Disabled instrumented versus uninstrumented warm medians differ approximately
+1.6% semantic/+1.9% success, within this sample's noise; do not claim an
execution-speed optimization from adding instrumentation.

Measured warm semantic phase medians: bootstrap analysis 1414.751 ms, parsing
52.460 ms, resources 17.868 ms, user analysis 0.883 ms and user parse 0.038 ms.
The corresponding phase means put bootstrap analysis at approximately 94% of
mean total call time and resources at 1.2%. Warm successful phase medians:
bootstrap analysis 1422.746 ms, parse 48.937 ms, resources 16.126 ms, user
analysis 0.957 ms, lowering 0.430 ms, emission 0.247 ms, javac 48.668 ms,
stage writes 2.739 ms and publication 0.892 ms. **Totals are inclusive**:
frontend contains bootstrap, and bootstrap total contains resource/parse/analysis.
Never sum these nested measurements or interpret a sum of medians as a total.
Syntax rejection emitted no bootstrap/frontend event, preserving the early gate.

### Deterministic workers, selection transport and focused checks

All 280 original case IDs/assertions remain in the shared abstract test. A
single concrete class runs the full inventory, or two concrete classes run
even/odd inventory positions in separate JVMs. One Gradle task/budget controls
execution; no nested suite pools or same-JVM threading. Reports distinguish
worker count/class; outputs and copied evidence are fresh per case/shard/run.
Full acceptance requires the exact canonical ID union, uniqueness, per-shard
assignment and distinct PIDs. Default remains one; two is explicit opt-in.

Repeated representative comparison:

```powershell
python specs/experiments/development-feedback/workers.py --jdk $env:JAVA_HOME
```

`build/feedback-workers/run-862f780c/` contains the initial alternating
1/2/2/1 experiment over 26 identical IDs. The first 58.933-second sample used
an earlier instrumentation JAR and is **excluded** from paired claims. Final
stage-filesystem/user-parse scopes were added before the following stage; no
further compiler change followed. The first two-worker sample includes its
incremental recompile overhead. One extra frozen-compiler single-worker sample
was run via `acceptance.py --workers 1 --matrix-only --case ...`;
`build/feedback-workers-final-one.log` and
`build/feedback-m11/20261113-211448-665f29a4/` preserve it.

`build/feedback-workers/paired-summary.json` verifies identical five-JAR hashes
and exact identical 26-ID coverage for the four accepted samples:

| Workers | Wall samples | Mean/median wall (n=2) | Mean worker CPU | Sum of heap-pool peak metrics |
| --- | --- | ---: | ---: | ---: |
| 1 | 62.324 s, 62.231 s | 62.277 s | 87.039 s | 407,069,140 bytes |
| 2 | 51.508 s, 50.089 s | 50.799 s | 135.070 s | 771,280,008 bytes |

Wall values use coordinator monotonic intervals, excluding the tiny outer
Python process overhead. Thus they differ slightly from `workers.py`'s outer
58.933/51.635/50.210/62.446-second reports. Two workers reduce this small
representative wall interval ~18.4%, at ~55% more CPU and ~1.9x heap-pool metric.
CPU is measured per worker and includes JIT/GC threads, not Gradle coordination;
heap-pool peaks are neither RSS nor simultaneous aggregate memory peaks. These
resource costs support retaining default one pending full comparison/review.

Static review identified a real Windows regex transport defect: an unspaced
`|` in a coordinator selector could be parsed as a batch pipeline. Fixed with
an evidence-local UTF-8 selector file; only its path reaches Gradle, which reads
contents into its tracked test system property. Java owns regex filtering;
focused results validate a known unique correctly assigned subset rather than
using a second Python regex engine. Focused runs are never acceptance. Two
workers require a nonempty selection in each shard; use one for a single case.
The correction changes harness plumbing only; paired fixture/compiler inputs
remain identical. Final unspaced-pipe integration passed four fresh cases in
two distinct JVMs (9.618 s), evidence
`build/feedback-m11/20261113-211630-122d2e00/` and
`build/m11-safe-selector-focused.log`.

Eight pure coordinator tests pass (`build/m11-shard-guards.log`): exact union/
assignment, known focused subset, partial/duplicate/unknown/zero IDs, failed/
errored/skipped cases, duplicate worker PID/shard, nonzero phase fail-fast,
partial-acceptance prohibition and file transport for `|`, `&`, `<`/`>`.
Three focused `CompilerPhaseTest` cases pass on final code (7-second Gradle
run; `build/compiler-phase-tests-final.log`): opt-in/default-disabled events,
no frontend/bootstrap on syntax rejection, repeated fresh 402 resource reads/
400 parses/two analyses, successful backend phases with real compile results.
Existing corrupt/missing resource, model-isolation and M12–M15 guards stay active.

Final compiler/test/build/coordinator inputs are frozen after these fixes;
fresh ordinary JUnit and complete one/two full-coverage measurements follow.

### 2026-11-14: recovery and final validation

The usage-limit interruption did not interrupt the ordinary final gate. On
resuming, inspected actual processes/logs and verified all **26 frozen input
hashes** in `build/feedback-round2-inputs.json` still match. No test workers were
running. Reused the completed result rather than repeat profiles, representative
worker samples, pure guards or the ordinary gate.

The final ordinary gate completed on 2026-11-13:

```powershell
./gradlew.bat :model:test --rerun :typechecker:test --rerun :jvm:test --rerun :cli:test --rerun --offline --console=plain
```

Passed in **710.711 seconds (11m50s)**, 283 fresh tests: 101 typechecker,
147 JVM (including the three new phase tests), 35 CLI; zero failures/errors/
skips. Four tasks executed, seventeen up-to-date. XML timestamps span the
recorded gate, not the later recovery. Log/timing:
`build/feedback-round2-final-junit.log`,
`build/feedback-round2-final-junit-timing.json`; recovered XML/module totals:
`build/feedback-round2-final-junit-results/`. No clean/regeneration was needed
or claimed, and no old external milestone runner sweep was repeated.

The remaining full one-worker matrix-only comparison and full two-worker
aggregate run sequentially on 2026-11-14; their outcomes follow after completion.
Matrix phase times are compared directly; only the two-worker complete
aggregate includes the retained external phase.

The present modulo-two mapping assigns all order0 cases to shard0, including
their extra direct frontend probes, while shard1 owns order1. The full run
confirmed unequal work despite 140 IDs each: shard1 finished while shard0
continued normally. No mapping was changed or gate restarted. Pair-rotated or
weighted deterministic assignment is a remaining opportunity requiring separate
coverage/isolation validation; current claims use the measured present mapping.

Final sequential commands:

```powershell
python specs/experiments/011-interface-chains/acceptance.py --jdk $env:JAVA_HOME --workers 1 --matrix-only
python specs/experiments/011-interface-chains/acceptance.py --jdk $env:JAVA_HOME --workers 2
```

Both passed the exact same **280 unique canonical IDs**, with correct shard
assignment and process isolation. One-worker evidence is explicitly matrix-only,
not complete acceptance. The two-worker aggregate additionally passed all
**66 retained external tool checks**, including exact canonical class/JAR
oracles, physical/source-map/identity/exception inspections and fresh-home/
dependency/input-isolation assertions.

| Final full measurement | One worker | Two workers |
| --- | ---: | ---: |
| Fresh matrix phase wall | 634.426 s (10m34s) | 479.512 s (7m59s) |
| Cases | 280 | 140 + 140 |
| Worker class-interval CPU sum | 745.172 s | 915.875 s |
| Sum of heap-pool peak metrics | 592,115,936 bytes | 1,036,163,288 bytes |
| Retained external phase | Not run in comparison | 73.268 s, 66 tools |
| Complete aggregate wall | Not measured in comparison | 552.794 s (9m13s) |

Observed **matrix wall reduction: 24.4%**, with **22.9% more worker CPU** and
**1.75x heap-pool peak metric**. The wall comparison uses matrix phases only;
it does not compare a one-worker subset gate to a two-worker aggregate total.
CPU covers each test class interval (including JIT/GC work), not JVM startup or
Gradle coordination. Heap-pool peaks are not RSS or simultaneous total memory.
Shard XML wall times were 477.850 s and 306.491 s, quantifying the observed
order0/order1 imbalance. Both PIDs were distinct and no other suite ran alongside.

Default stays **one worker**, with two explicitly available for a host/resource
budget favoring lower wall time. Representative repeated samples and this one
full pair demonstrate a useful opt-in improvement, not a universal throughput
guarantee. No semantic pipeline/cache optimization or late mapping change was
made. A balanced deterministic mapping remains a separately validated follow-up.

Evidence:

- One matrix: `build/feedback-m11/20261114-011753-fdbc9f8a/`,
  `build/feedback-round2-full-one.log`.
- Two-worker complete aggregate:
  `build/feedback-m11/20261114-012836-f7175c21/`,
  `build/feedback-round2-full-two.log`.
- Retained external tools:
  `build/acceptance-interface-chains/20261114-013635-d437b3b7/`.
- Comparison/coverage/input audit: `build/feedback-round2-comparison.json`.

Final one/two compiler/fixture/harness manifests are identical; all current
manifest hashes and all 26 frozen inputs still match after completion. All
matrix cases executed freshly; compiler/generator/staging dependencies were
up-to-date (each matrix build executed one task with sixteen up-to-date).
Environment remains Windows 11 Pro build 26200/ESPERANZA, JDK25.0.4.1,
Gradle 9.2.1, same E: checkout. Runs resumed after an idle interruption; OS/JIT
caches and host activity were uncontrolled, and full modes have one sample each.
No failed/interrupted gate was counted, no timeout increase/retry/clean was used,
and no compiler/library behavior or prior regression was weakened.
Implementation validation is complete; independent review remains separate.

### 2026-11-14: independent Astra Medium profiling/sharding review

Reviewed against committed pilot `a3c31012154efec7fb49258acd6c0d7293baea7e`.
One P2 finding was fixed before final gates: an unspaced regex alternation could
be interpreted by the Windows batch shell. Independently reproduced with a
harmless batch-only probe, then verified the UTF-8 selector-file correction.
No actionable findings remain. Source review confirmed unchanged compiler
control flow, diagnostics, exception/finally state restoration and invocation-owned
models; JFR events are opt-in and hold no compiler state. All 280 original
matrix assertions/fixtures remain, with exact disjoint assignment, process
identity checks and separate report/output paths. No semantic optimization or
bootstrap cache was introduced.

Fresh independent checks after implementation gates completed:

- Eight pure coordinator guard tests passed with `python -B
  specs/experiments/011-interface-chains/acceptance_test.py`.
- `:jvm:test --rerun --tests '*CompilerPhaseTest' --offline --console=plain`
  passed all three phase tests.
- The coordinator with `--workers 2 --matrix-only --case
  '^(block-getter/v3|typed-no-implementor/v3|semantic-wrong-type/v0)/order[01]$'`
  passed six cases in 11.683 seconds, three per distinct process. This freshly
  exercises the original unspaced-pipe failure shape and all rejection boundaries.
- One-worker single-case selection passed; the Java-only regex
  `^\Qtyped-no-implementor/v3/order1\E$` also passed, confirming Python does not
  reinterpret Java regex syntax. These are focused checks, not full acceptance.
- Four isolated JVM executions of final canonical artifacts (both source orders,
  classes and JAR) matched the exact 25-line oracle. All four `jdeps` checks
  reported only `java.base`.

Review logs, archived phase XML, batch reproduction and canonical results:
`build/feedback-independent-round2/`. Focused coordinator evidence:
`build/feedback-m11/20261114-013823-59fdb74e/`,
`build/feedback-m11/20261114-013842-9ec2a357/` and
`build/feedback-m11/20261114-013913-f1233fff/`.

Inspected rather than repeated the 283-test ordinary gate and complete one/two
matrix evidence. Independently rechecked current final manifests and exact
280-unique-ID counts. Final documented wall/resource comparisons are accurately
bounded: one full pair, uncontrolled host caches, inclusive phase totals,
heap-pool metrics rather than RSS, and imbalanced order0/order1 work. Keeping
one worker by default and two opt-in is justified. Further analysis profiling
or balanced deterministic partitioning remains future work, not an implemented
semantic speedup. No production/test edits, broad rerun or commit were made
by this review; only review/status documentation was appended or updated.

## 2026-11-15 Pre-M20 consolidation plan

The [implementation plan](../../specs/test-suite-consolidation.md) records the
decision to replace cumulative milestone acceptance with a single maintained
suite before M20. Summing the 18 accepted M19 gate durations gives 9,760.985 s.
The M6–M18 runners account for 7,497.318 s. These totals combine recorded
completed gates, including resumed work. The plan uses them as the baseline
and sets a target of less than 600 s for a fresh integrated run on the development
machine with dependencies provisioned and incremental compilation. [M19 timings](milestone-19-string-transport.md#complete-sequential-gate-results)

This entry records planning. Execution, gate retirement and measurement of the
replacement belong in the implementation follow-up.

## 2026-11-15 Integrated compiler suite before M20

Implements [the consolidation plan](../../specs/test-suite-consolidation.md)
against the recorded M19 baseline at eb7e39d. No production compiler, original
library body/API, dependency policy or runtime artifact changed. The maintained
suite uses the existing module JUnit source sets and ordinary test resources.

### Coverage and retirement decisions

Names below refer to ordinary module test classes. Each retained family is
selected by the unfiltered test/check graph; there is no additional acceptance
phase.

| Behavior family | Current contract / maintained owner | Consolidation or retirement decision |
| --- | --- | --- |
| Parser, model and source identity | ParserTest, SourceNamesTest, BootstrapTest, TypecheckerTest | Keep valid/unresolved syntax, lexer/parser recovery, located errors, source/package/name identity and fresh bootstrap/models. Model has no independent tests; its real declarations are exercised through these consumers. |
| Checking/reporting and input failures | TypecheckCommandTest, TypecheckReportsTest, ParseCommandTest | Keep semantic diagnostics, AST/types/warnings, UTF-8, missing/directory/invalid inputs and status/stream contracts. Routine options/recovery run in process; actual relocated parse/typecheck launchers remain. |
| Scalars, text, loops and lazy effects | JvmCompilerTest, LoopCompilerTest, NullableTextCompilerTest, ConditionalExpressionCompilerTest | Execute arithmetic/literal boundaries, Unicode/large text, control flow, both span directions, narrowing, snapshots, lazy branches, ordering and throwing effects. Scope-only neighboring-syntax exclusions are retired. |
| Objects, inheritance, generics and state | ReferenceObjectCompilerTest, InterfaceImplementationCompilerTest, InterfacePropertyCompilerTest, InterfaceChainCompilerTest, GenericReferenceCompilerTest, InstanceStateCompilerTest | Keep construction, exact dispatch/refinement, transitive transport, lexical receivers, result bridges, initialization order, private mutation and instance isolation. Superseded String/generic/eager-state exclusions become current execution controls. |
| Callbacks, capture and currying | CallableCompilerTest, GenericCallableCompilerTest, TextPredicateCompilerTest | Keep required calls, bound/indirect references, transitive immutable capture, live owners, nested generic callbacks, curried lifetimes, slot limits and exact logical signatures. Retire the broad callable “not yet implemented” inventory; keep mutable capture's soundness barrier. |
| Original not/and/or implementations | OriginalNotTest, OriginalAndOrTest, OriginalNotCompilerTest, OriginalAndOrCompilerTest, TextPredicateCompilerTest; CLI CompileCommandTest | Execute real reference/text bodies, complete 20-line text oracle, aliases/composition, observable skipped/throwing callbacks, original declaration/binding/annotation identity, pins/corruption and provenance maps. No handwritten predicate implementation substitutes for the originals. Keep no-use/all-selected import controls; retire the redundant eight-subset product and repeated M17 canonical packaging. |
| Known miscompilations/admission defects | ConditionalExpressionCompilerTest logical chains; GenericCallableCompilerTest projections; TextPredicateCompilerTest both callback slots; NullableTextCompilerTest erased crossings; GenericReferenceCompilerTest opaque print; InstanceStateCompilerTest untaken initializer/member print; default-call and naming tests | Preserve deterministic linear-lowering and runtime-effect detectors, independently mismatched callbacks, physical Java-null fences and opaque generic operations even in dormant bodies. The two M14 untaken contexts have separate source/error obligations. String transport additionally checks reference identity for empty, equal-but-distinct and supplementary strings without pinning generated names. |
| Independent semantic and nullable errors | RejectionBatch with object/interface/state/nullable test owners | Compatible cases use independent packages and one bootstrap. Every named source must produce its own located ERROR of the expected origin/fence; warnings or an unrelated entry error cannot satisfy a case. Throwing emission/publication seams and empty artifacts/output are required. This replaces repeated work without allowing one rejected source to mask another. |
| Explicit Java inputs and hostile environments | JavaInputsTest, JavaPolicyTest, JavaMetadataTest, JavaCheckingTest, JavaInteropCompilerTest, JavaDependencyCommandTest | Keep directory/JAR resolution, malformed/annotated/metadata inputs, manifests, signature closure, bytecode-only runtime dependencies, no initialization during compilation, alias/root identity, changed-root rejection and namespace capture. Keep actual Windows sharing-denied source/archive and junction rejection. Do not cross directory/JAR layout with every ordinary binding spelling. |
| CLI/distribution and packaging | CompileCommandTest, ParseCommandTest, TypecheckCommandTest | Relocate five staged JARs and real source launchers into fresh homes/directories; sanitize ambient Java options. Compile/execute the original text caller from classes and an executable JAR, inspect java.base, exercise explicit directory/JAR dependencies and absent runtime roots, corrupt bootstrap and poison processors/hidden sources. JVM tests also retain reference/currying artifact execution. Replaces both standalone infrastructure gates. |
| Publication and generated artifacts | OutputPublicationTest and compiler/CLI integration tests | Keep bounded sharing-denial retries, interruption, unrelated I/O, existing/racing destination preservation, cleanup and retained internal-failure evidence. Collision tests cover application, nested class/interface and callable signature/closure kinds. Repeating every ancestor index is retired; bridge/carrier/map/inventory assertions retain a concrete emission, provenance or collision reason, not a permanent ABI commitment. |
| Historical matrices and workflow machinery | Ordinary behavior families above | Retire all M1–M19 acceptance runners, M19 final-candidate driver, migration modes, standalone required infrastructure commands and M11 task/tag/regex/shard wrappers together. Delete obsolete M11 test classes/resource. Declaration/file/package/order products and tests solely freezing an unimplemented valid-language boundary are not ported. Coordinator regex/shard and freeze-helper accented-path defects retire with their harnesses; they are not compiler regressions. Archived experiments/evidence remain, with no maintained build/test/instruction dependency. |

Sixteen maintained program/oracle files were copied byte-for-byte from the
M14/M15/M16/M18/M19 candidates into jvm/src/test/resources/programs/. CLI resource
processing shares the maintained text caller/oracle. The source-to-fixture SHA-256
ledger is build/consolidation-fixtures.json; all sixteen equality checks passed.
No maintained test reads specs/experiments or the sibling legacy checkout.
Static build/test path inspection found no sibling reference; actual relocated
distribution tests use only copied compiler JARs and explicit local inputs.
This is not an OS-level filesystem/network-denial claim.

### Implementation feedback and verification

The recorded M19 eighteen-gate baseline is 9,760.985 seconds; predecessor
acceptance accounts for 7,497.318 seconds and clean ordinary JUnit/staging for
800.019 seconds. Old gates were inspected/mapped, not rerun for this change.

The first integrated, incremental-prerequisite candidate passed 303 tests but
took **785.046 seconds**, exit 0, and therefore failed the budget. Evidence:
build/consolidation-timed-1.json and .log, with reports preserved in
build/consolidation-first-reports/. JVM cases alone totaled 588.767 seconds;
chain collision permutations cost 24.344 seconds, the callable exclusion inventory
18.667, nullable consumption 18.512, generic nullable crossings 13.772 and projected
callable checks 13.103. A thread sample showed active semantic analysis rather
than a host I/O stall.

Revision batches compatible independent errors, removes the scope-only callable
inventory and duplicated ancestor/archive/order dimensions, and uses Gradle's
ordinary two isolated JVM test workers. Each worker runs JUnit/compiler calls
sequentially with its own process-global checker state and default 512 MiB heap.
Other modules use one worker. A process snapshot confirms distinct worker PIDs
(build/consolidation-workers.json); this is not shared-model/thread concurrency
or a claim about RSS/universal speedup. No deadlines, production optimizations,
bootstrap caches, retries or special caller properties were introduced.

Focused batch verification passed in 67 seconds. A temporary deliberate assertion
in TextPredicateCompilerTest made Gradle exit 1: nine selected tests, exactly one
intentional failure, with all original bytes restored in finally. The other eight
checks included original-source documentation admission, String identity and the
M14 untaken regressions. Evidence: build/consolidation-assertion-probe.log/.json.
The Windows input probe initially expected the parser's wording; observed compiler
wording is “Cannot compile input”. Corrected the test to the real compiler contract;
the directory/JAR/locked-source/archive and junction checks then passed in 11
seconds (build/consolidation-input-boundaries-fixed.log).

A subsequent timing attempt was deliberately cancelled during review, before
completion, to require ERROR severity per independent source and remove a dead
helper. It supplies no completion evidence. The final candidate is frozen in
build/consolidation-final-inputs.json (438 code/build/fixture/example/license
inputs); documentation may be completed against those same inputs.

The pinned wrapper's test and check dry-run graphs select cli:test, jvm:test,
model:test and typechecker:test, with CLI staging/resource prerequisites.
Model is NO-SOURCE. The CLI task inventory contains no retired acceptance task.
No tags, selectors, assumptions or exclusions remove maintained cases. Evidence:
build/consolidation-test-graph.log, build/consolidation-check-graph.log and
build/consolidation-cli-tasks.log. Production build/generator outputs were not
changed, so the separate conditional clean-regeneration check was not required.

### Final unfiltered measurement — PASS

Environment: Windows, Temurin OpenJDK 25.0.4.1+1, pinned Gradle 9.2.1,
normal development machine with 32 logical processors and approximately 64 GiB RAM.
Provisioned dependencies, normal developer settings, incremental prerequisites,
one suite at a time; no command-line worker/deadline/filter override.

Measured from wrapper invocation through exit, including staging prerequisites,
real CLI launches, packaged-program execution and reports:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
$result = $LASTEXITCODE
$timer.Stop()
$timer.Elapsed.TotalSeconds
$result
~~~

**458.411 seconds (7m38s), exit 0, 305 tests, zero failures/errors/skips.**
The result is below 600 seconds by 141.589 seconds. Gradle reports 22 actionable
tasks: four executed (three fresh test tasks plus test compilation), eighteen
incremental/up-to-date prerequisites. No participating test task was filtered,
cached or up-to-date. Model has no test sources and is explicitly NO-SOURCE.

| Module | Tests | Failures / errors / skips |
| --- | ---: | --- |
| model | 0 (NO-SOURCE) | 0 / 0 / 0 |
| typechecker | 106 | 0 / 0 / 0 |
| jvm | 162 | 0 / 0 / 0 |
| cli | 37 | 0 / 0 / 0 |

Measurement/log: build/consolidation-timed-3.json and .log. Machine-readable
totals and the unchanged 438-input comparison: build/consolidation-final-results.json.
The five staged compiler JAR hashes are in build/consolidation-final-staged.json.
Fresh XML/HTML reports live in each participating module's
build/test-results/test/ and build/reports/tests/test/; preserved XML copies are
under build/consolidation-final-reports/{typechecker,jvm,cli}/.
JVM XML durations sum across concurrent workers and are not end-to-end wall time.

Fixture provenance at eb7e39d, with unchanged relative candidate paths/oracles:
specs/experiments/014-instance-state → programs/instance-state;
015-callable-capture → programs/callable-capture;
016-generic-callables → programs/generic-callables;
018-original-and-or → programs/reference-predicates;
019-string-transport → programs/text-predicates.
All destinations are under jvm/src/test/resources/. There are no source
adaptations in these copies.

Final source/build/test inspection confirms no required historical gate, milestone
task/tag/selector, historical experiment fixture dependency, disabled test or
sibling checkout input. AGENTS, README, PLAN and the build/parser, JVM, interop
and feedback guides adopt the integrated workflow. Dated milestone evidence is
preserved. Future milestones extend these behavior families and run this single
suite; no predecessor acceptance is required.

The consolidation completion criteria are met. No necessary behavior remains a
measured budget blocker. This records implementation/verification, not an
independent review or a new language/library milestone.

## 2026-11-16 Independent consolidation review

Reviewed the working tree against the pre-M20 plan and the M19 baseline. All
438 recorded input hashes and all five staged JAR hashes match. The 33 saved
JUnit XML files total 305 tests with zero skips, errors or failures. The
wrapper log records fresh CLI, JVM and typechecker tasks and NO-SOURCE for
model. Reused the 458.411 s unfiltered run on those inputs. Three coverage
findings remain for follow-up.

| Maintained test | Gap and focused correction |
| --- | --- |
| `CompileCommandTest.explicitDirectoryAndJarInputsStayExternalAtRuntime` | Its explicit inputs contain just Numbers. The only processor test supplies its JAR on the launcher classpath. The retired interop gate also exercised a processor on the explicit dependency path, which feeds the backend javac classpath. Include a marker processor in the explicit JAR case and check that its application still executes with the marker absent. |
| `OriginalAndOrCompilerTest.allSelectionSubsetsAndDuplicateNamedImports` | Its masks are 0 and 7. Both pass when any named import selects every predicate. Use one partial selection and assert the selected and absent source-map entries. |
| `TextPredicateCompilerTest.bothPredicateSlotsRequireExactProjectedSubstitution` | Each case accepts any located UNSUPPORTED diagnostic anywhere in the source. An implementation that rejects the supported exact `Box<String>` call too would pass. Exercise an exact callback with the same declarations and require the mismatch diagnostic at the call. |

Fresh probes used the staged compiler and new outputs under
`build/integrated-review-qgjxf4cr/`. Compile each probe with
`java -cp "cli/build/parser/lib/*" cli/compile.java --entry run --out <fresh-output> <source>`.
For `partial_import.ceylon`, an unused aliased `and` import compiled with exit
0 and only `and.ceylon` among the three predicate map entries.
`projected_ok.ceylon` compiled with exit 0. Changing only the second callback
from `yes` to `wide` in `projected_bad.ceylon` returned 1 and reported
“Unsupported value carrier for scalar consumption” at the call on line 1,
column 107.

For the explicit-input probe, JDK 25 javac with `-proc:only --processor-path`
invoked the marker processor in a JAR containing a callable Java utility.
After clearing the marker, compiling `explicit.ceylon` through the staged CLI
with `--java-dependency` pointing to that JAR returned 0 and left the marker
absent. Launching the application with the dependency printed 42. The exact
commands and results are in `processor-probe.json` in the probe directory.
All three probes observed correct production behavior. The fixes belong in
the maintained tests.

## 2026-11-16 Consolidation coverage findings resolved

Resolved the three findings above in the existing integrated tests. No production
compiler, library source/API, fixture or build input changed. All historical
milestone gates remain retired; no new gate, exclusion or migration mode was added.

- `CompileCommandTest.explicitDirectoryAndJarInputsStayExternalAtRuntime` now
  packages Numbers and a service-registered marker processor in the same explicit
  dependency JAR. A real javac `-proc:only --processor-path <jar> -processor
  processors.MarkerProcessor <Numbers.java>` invocation proves the processor
  creates the marker, then the test deletes it. The real source-launch compiler
  receives this JAR only through `--java-dependency`, compiles successfully with
  the marker absent, and its application prints 42 with the external dependency.
  Missing-runtime-dependency checks remain. The separate launcher-classpath poison
  processor test remains unchanged and passed in the full run.
- Renamed the selection test to
  `OriginalAndOrCompilerTest.unusedAliasedImportsSelectNoneOneOrAllOriginalPredicates`.
  Its masks are now 0, 2 and 7: the new unused aliased `and` import must put
  `and.ceylon` in the source map while omitting `not.ceylon` and `or.ceylon`.
- `TextPredicateCompilerTest.bothPredicateSlotsRequireExactProjectedSubstitution`
  shares the same Box<T>, yes and wide declarations and call layout between the
  successful `and<Box<String>>(yes,yes)` control and five rejection cases (not's
  slot and both slots of and/or). Each mismatch changes only the selected callback
  and requires an ERROR of origin UNSUPPORTED for the carrier mismatch at
  `bad.ceylon:5:5`, the call's own line. Throwing emission/publication seams and
  absent output/empty artifacts remain checked by the rejection helper.

Focused command from the repository root:

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.explicitDirectoryAndJarInputsStayExternalAtRuntime' :jvm:test --tests '*OriginalAndOrCompilerTest.unusedAliasedImportsSelectNoneOneOrAllOriginalPredicates' --tests '*TextPredicateCompilerTest.bothPredicateSlotsRequireExactProjectedSubstitution' --rerun --offline --no-build-cache --console=plain
~~~

Final focused result: **25.621 seconds, exit 0, three tests, zero failures/errors/skips**.
During editing, corrected a test-source package-name shadowing compilation error
and moved the marker processor out of the default package to avoid a source/binary
package conflict. Neither required production changes. Final focused log/timing:
`build/coverage-gaps-focused.log` and `.json`; preserved XML:
`build/coverage-gaps-focused-reports/{cli,jvm}/`.

After freezing code, fixtures and build inputs, ran exactly one unfiltered suite:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
$result = $LASTEXITCODE
$timer.Stop()
$timer.Elapsed.TotalSeconds
$result
~~~

Environment: Windows development machine ESPERANZA, Temurin OpenJDK
25.0.4.1+1-LTS, pinned Gradle 9.2.1, 32 logical processors and 68,624,924,672
bytes physical RAM (approximately 64 GiB). Provisioned offline dependencies,
incremental prerequisites and normal developer settings; one suite at a time,
without worker/deadline/filter overrides. JVM uses its ordinary two isolated workers.

**523.332 seconds from wrapper invocation through exit, exit 0, 305 tests,
zero failures/errors/skips**, including real CLI and packaged-program runs.
This is 76.668 seconds below the 600-second limit. Gradle reports 22 actionable
tasks: three executed (`cli:test`, `jvm:test`, `typechecker:test`), nineteen
up-to-date prerequisites; model:test is NO-SOURCE. No participating test task
was cached, up-to-date or filtered. Test count is unchanged because coverage was
added within three existing tests.

| Module | Tests | Failures / errors / skips |
| --- | ---: | --- |
| model | 0 (NO-SOURCE) | 0 / 0 / 0 |
| typechecker | 106 | 0 / 0 / 0 |
| jvm | 162 | 0 / 0 / 0 |
| cli | 37 | 0 / 0 / 0 |

Full log/timing: `build/coverage-gaps-full.log` and `.json`. Machine-readable
totals and zero changed frozen inputs: `build/coverage-gaps-full-results.json`;
input hashes: `build/coverage-gaps-final-inputs.json`. Preserved XML reports:
`build/coverage-gaps-full-reports/{cli,jvm,typechecker}/`. Current XML and HTML
reports are in each module's `build/test-results/test/` and
`build/reports/tests/test/`. The final changed test files pass whitespace checking
with the repository's CRLF line endings recognized.

Only tests and project records were edited for this follow-up. No sibling legacy
checkout or historical experiment input was added; the existing relocated
distribution checks still exercise staged JARs and explicit local inputs.
Production/generator outputs are unchanged, so clean regeneration was not required.
All three review findings are resolved within the maintained suite.

## 2026-11-16 Independent review of the three fixes

The explicit dependency test exercises the real CLI with the combined utility
and processor JAR. The selective import test verifies both missing predicates
and the selected body. The callback test accepts an exact control and requires
the carrier error at the call site for each of five mismatches. The original
three findings are resolved. All 1,312 hashes in the follow-up manifest match
the working tree. Independently counted 305 tests and zero failures, errors or
skips in the archived full XML. Reused the full run on these inputs.

One low-priority improvement remains in the processor positive control. Its
explicit `-processor processors.MarkerProcessor` bypasses service discovery.
A JDK 25 probe using the maintained processor source created the marker with a
registered JAR and automatic discovery, and also with an unregistered JAR when
the class was named explicitly. Without registration or the explicit name, it
left the marker absent. Dropping the explicit name from the control would let
the same invocation detect a missing service entry. The current fixture is
registered correctly. Probe data: `build/consolidation-rereview-d06zl4nd/results.json`.

Compared `build/consolidation-final-reports/` with
`build/coverage-gaps-full-reports/` and their wrapper timing records. The full
elapsed time increased from 458.411 s to 523.332 s (+64.921 s), leaving 76.668 s
of budget. From the earliest suite start to the latest suite end within each
module, CLI went from 101.349 s to 99.529 s, JVM from 263.568 s to 325.776 s,
and typechecker from 88.333 s to 93.777 s. Of 162 JVM tests, 155 were slower.
Individual JUnit durations for the processor, selection and callback tests
changed by −0.298 s, +3.092 s and +4.676 s, respectively. The two JVM workers
overlap, so the +7.470 s sum is not a wall-time attribution. This pair of runs
locates the slowdown mainly in JVM testing but cannot establish its cause or
the recurring cost of the new assertions.

## 2026-11-16 Performance round closure

The user authorized closure and commit. Rechecked all 1,312 manifest hashes
and the archived XML before committing. The [final full run](#2026-11-16-consolidation-coverage-findings-resolved)
passed 305 tests in 523.332 seconds with zero failures, errors or skips.
The [independent follow-up](#2026-11-16-independent-review-of-the-three-fixes)
confirmed the three requested fixes. Its optional refinement to the processor
positive control remains documented there. M20 planning is the next action.

## 2026-11-16 M20 reference identity candidate

Production baseline `63b260e1b6aef30418d36ddd1d458cfa255bf00d`; same working tree
and normal JDK 25 development machine, no alternate checkout. Windows 11 Pro
10.0.26200 (ESPERANZA), AMD Ryzen 9 5950X (16 cores / 32 logical processors),
Temurin **25.0.4.1+1-LTS**, Gradle **9.2.1**, PowerShell **7.6.9**. Existing worker
configuration is unchanged (two isolated JVM workers, one per other module;
sequential JUnit). No timeout override, test exclusion, tag, shard, cache or
historical milestone gate was introduced. Commands ran from the Fenix root.

Production/compiler outputs changed, so clean offline regeneration was required:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Exit **0**, wrapper-through-exit **481.0844402 s**, 26 actionable tasks all executed.
Parser/tree generators, Java compilation, staged distribution and all 308 tests
passed, with zero failures/errors/skips. Log/timing/counts and archived reports:
`build/m20-validation/clean.log`, `clean.json`, `clean-counts.json`, `clean-reports/`.
Existing imported-source/deprecation/internal-API warnings remain warnings.

Code/build/fixtures were frozen before this command. After the standalone exact
spec-caller capture, the required fresh unfiltered suite ran once on that freeze:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
$suiteExit = $LASTEXITCODE
$timer.Stop()
"Exit $suiteExit in $($timer.Elapsed.TotalSeconds) seconds"
~~~

**Exit 0 in 445.4337808 seconds** (7m 25s reported by Gradle), including wrapper,
staging checks, real CLI processes, class/JAR launches and reports. This is
**154.5662192 seconds below** the strict 600-second ceiling. All three participating
test tasks executed freshly; 22 actionable tasks: three executed, nineteen
up-to-date prerequisites. No test task was up-to-date or cached. Model remains
NO-SOURCE. The commands' output was captured with Tee-Object inside the measured
wrapper-to-exit interval. No second full rerun was needed.

| Module | Fresh tests | Failures / errors / skips |
| --- | ---: | --- |
| typechecker | 106 | 0 / 0 / 0 |
| jvm | 165 | 0 / 0 / 0 |
| cli | 37 | 0 / 0 / 0 |
| **Total** | **308** | **0 / 0 / 0** |

Coverage grows from 305 to 308 through three reference-object tests: user identity
and forwarding/ordered operands; original alias/homonym execution plus IR/map/
bytecode attribution; and located semantic/backend admission failures before
emission. Existing bootstrap/original-selection tests now verify four invocation-
owned handles, both checker routes, the fourth corrupted pin and selective emission.
Their predicate-specific binding/callback assertions remain intact. The existing
text-predicate fixture retains all 20 M19 lines and appends the exact five M20
lines. Its JVM test and existing real packaged CLI test share the 25-line oracle;
both class/JAR launches require success and empty stderr, with java.base only.
No old coverage family was removed. The lower observed time than the preceding
523.332-second run is not attributed to a performance change.

Evidence is under ignored `build/m20-validation/`: `full.log`, `full.json`,
`full-results.json`, `full-reports/{typechecker,jvm,cli}/`, `inputs.json` and
`jars.json`. The post-run comparison found **zero changed inputs among 617
non-document files and zero changed staged JARs among five**. XML timestamps
confirm fresh runs (UTC): CLI 00:51:29.579–00:52:55.011, JVM
00:52:55.721–00:57:21.124, typechecker 00:57:35.707–00:58:42.863 (suite start
stamps, not exact module elapsed intervals). Current XML/HTML reports also remain
in each module's ordinary build directories. Only documentation changed after
the freeze. `git -c core.whitespace=cr-at-eol diff --check` passed.

The standalone exact spec caller, observed output, generated call, original
line-20 attribution and source-byte/provenance comparison are in the
[M20 record](milestone-20-reference-identity.md#2026-11-16--implementation-candidate-for-independent-review).
See the [review handoff](../../specs/020-reference-identity-review-handoff.md).
The candidate meets the implementation validation budget; independent review,
milestone closure and commit remain pending.

## 2026-11-16 M20 review and single-run validation

For the frozen M20 candidate, the clean offline check above already executed
all three participating test tasks and staged the compiler. Its **481.084 s**
wrapper time satisfies the 600-second limit. The subsequent **445.434 s** test
invocation repeated that coverage, bringing the two invocations to **926.518 s**.
The development workflow now chooses exactly one timed completion command.

Independent review rehashed all 617 manifest inputs and all five staged JARs.
All hashes matched, and the working tree contained no additional tracked or
unignored non-document inputs. Recounting the archived clean JUnit XML gave
106 typechecker, 165 JVM and 37 CLI tests, zero failures, errors or skips.
The clean log shows all three test tasks executed. Review reused this run
and exercised two focused CLI probes on Temurin 25.0.4.1+1-LTS. The
[review finding and reproduction](milestone-20-reference-identity.md#independent-review-2026-11-16)
record the uncovered stringification case. Maintained coverage remains 308 tests.

## 2026-11-16 M20 P2 stringification fix

Run from the `ceylon-fenix` root on ESPERANZA, Windows 11 Pro build 26200,
with 32 logical processors, 68,624,924,672 bytes of physical memory, Temurin
OpenJDK 25.0.4.1+1-LTS and pinned Gradle 9.2.1. The focused editing run exited
**0** with one passing JUnit test (Gradle reported 22 s).

~~~powershell
.\gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest.identitySemanticAndCarrierBoundariesFailBeforeEmission' --offline --console=plain
~~~

After freezing code, build inputs and fixtures, the single completion run was:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$suiteExit = $LASTEXITCODE
$timer.Stop()
"Exit $suiteExit in $($timer.Elapsed.TotalSeconds) seconds"
~~~

The clean run exited **0** in **483.2065379 s** from wrapper invocation through
exit, including log capture. This was **116.7934621 s** below the strict
600-second limit and 2.1220977 s above the reviewed clean baseline
(481.0844402 s). All 26 actionable tasks executed, including parser/tree
regeneration and compiler staging. The clean log confirms fresh execution of
`:cli:test`, `:jvm:test` and `:typechecker:test`. Model reported `NO-SOURCE`.

| Module | Fresh tests | Failures / errors / skips |
| --- | ---: | --- |
| typechecker | 106 | 0 / 0 / 0 |
| jvm | 165 | 0 / 0 / 0 |
| cli | 37 | 0 / 0 / 0 |
| **Total** | **308** | **0 / 0 / 0** |

Coverage adds two separately compiled rejection inputs to the existing JVM
boundary test. Each requires a located unsupported-stringification diagnostic
and checks that compilation never reaches emission and publishes no output.
The suite retains positive scalar output, reference comparison, parameter
forwarding and execution of the original `identical`. The fresh
`CompileCommandTest.isolatedDistributionCompileRunJdepsAndJar` executed the real
CLI compiler and launched the generated program from classes and an executable
JAR, checking the exact output, exit status, empty stderr and `java.base`
dependency closure. The test count matches the reviewed baseline.

All 617 non-document inputs matched by SHA-256 before and after the run. The
Gradle build and Java sources contain no reference to the sibling
`ceylon-eclipse` checkout. The log, timing, counts, focused XML and input
manifests are in ignored `build/m20-p2-validation/`. Fresh JUnit XML reports
are in each participating module's `build/test-results/test/`. The
[milestone record](milestone-20-reference-identity.md#2026-11-16-m20-p2-stringification-fix)
describes the fix and pending independent verification.

## 2026-11-16 Independent verification of the M20 P2 fix

Reused the 483.2065379-second clean run after rechecking all 617 input hashes
and recounting the XML reports at 308 tests, zero failures/errors/skips.
The staged compiler modules match their build JARs and class files. Two focused
CLI probes independently confirmed print and interpolation reject Identifiable
values with located diagnostics, exit 1 and absent output directories.
Coverage totals remain unchanged. The
[independent verification record](milestone-20-reference-identity.md#2026-11-16-independent-verification-of-the-p2-fix)
contains the commands and result paths. The finding is resolved.

## 2026-11-16 M20 closure

The user authorized milestone closure and commit following independent fix
verification. The final completion evidence remains the single clean offline run
of 308 tests in 483.2065379 seconds. Closure changes documentation only and
reuses the verified frozen inputs and focused CLI probes. M21 planning follows.

## 2026-11-16 M21 planning probes

Investigation only at `7571332`, Windows/PowerShell, Temurin 25.0.4.1+1, from the
Fenix root. Commands:

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/021-finished/investigate.py --inspect-sources
~~~

Staging exited 0 with all 14 tasks up-to-date (Gradle reported 866 ms).
The planning runner recorded 30 sequential diagnostic/model-reader commands,
67.112 seconds summed child time, not a suite/wrapper-through-exit measurement.
Twelve of thirteen cases typechecked; one supplied carry control compiled and ran
with exact `A\ntrue\n`, exit 0 and empty stderr. Eleven compilations rejected
with located diagnostics, empty stdout and no output directory. Direct abstract
Finished construction failed checking. Sources, raw command streams and hashes
are in ignored `build/m21-plan-0268f67517/`; the checked-in runner reproduces them.
Optional source inspection verified 12 original Git/checkout/bootstrap/staged
resource byte comparisons, separately from the diagnostic command count.

A targeted model-reader extension (javac 0.780 s, Java 3.921 s, both exit 0)
confirmed Object.string resolution on inferred/base-typed Finished receivers.
Two additional typecheck-only commands passed for the proposed Signal caller and
generic Finished storage/predicate caller (2.775 s and 2.754 s); neither executed.
See the [M21 evidence](milestone-21-finished-singleton.md) for reproducible commands
and the distinction between observations and proposed support.

No production/test/build/library input changed, no maintained test was added or
disabled, and no full suite or retired acceptance runner was invoked. Planning
scripts are investigation artifacts, not new required gates. The verified
completion baseline stays **308 tests / 483.207 seconds**, zero failures/errors/
skips. M21 implementation is pending scope approval. Its future completion must
freeze inputs and use one timed clean offline `check :cli:prepareCompiler` run,
including the full fresh suite and real packaged launches, under 600 seconds.

## 2026-11-16 M21 clean completion validation

Windows 11 Pro 26200, AMD Ryzen 9 5950X (32 logical processors),
PowerShell 7.6.9, Temurin JDK 25.0.4.1+1 LTS and Gradle 9.2.1. The timed
command ran once from the Fenix root after focused checks, with code, build
inputs and fixtures frozen:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$suiteExit = $LASTEXITCODE
$timer.Stop()
"Exit $suiteExit in $($timer.Elapsed.TotalSeconds) seconds"
~~~

Wrapper exit **0** in **437.2614607 seconds**. Gradle reported 7m 17s and
26 executed tasks. Tree/parser generation, compilation, each participating test
task, staging and the isolated CLI packaging test ran fresh. Model has no test
sources.

| XML reports | Tests | Failures | Errors | Skipped |
| --- | ---: | ---: | ---: | ---: |
| `cli/build/test-results/test/` | 37 | 0 | 0 | 0 |
| `jvm/build/test-results/test/` | 171 | 0 | 0 | 0 |
| `typechecker/build/test-results/test/` | 107 | 0 | 0 | 0 |
| **Total** | **315** | **0** | **0** | **0** |

The previously verified M20 baseline was 308 tests in 483.2065379 seconds.
M21 adds six JVM tests and one typechecker test. It extends the existing
collision, bootstrap route coverage and combined real CLI class/JAR oracle.
New cases cover stateless enumeration, concurrent lazy first access, local
and erased transport, original byte/dispatch attribution, explicit String
refinements and independent early/publication guards. No test was removed or
disabled. The elapsed result is below 600 seconds.

The log, timing, counts, before/after manifests and artifact proof are retained
in ignored `build/m21-validation/`. All 618 non-document inputs match by
SHA-256. The manifest itself hashes to
`5A4FC95673595640C1FB9647A758AFA3464C844299608424BB27A186C7699F0D`.
The post-suite exact oracle, source map, class/JAR streams and javap output
are in its `oracle/` directory. See the
[M21 milestone evidence](milestone-21-finished-singleton.md#2026-11-16-implementation-candidate).


## 2026-11-16 M21 independent review round 1

Approved with no actionable findings within spec 021. Review verified all 618
frozen input hashes, matching manifest SHA-256, fresh-task log, 315 current XML
tests with zero failures/errors/skips, and staged/build/class artifact identity.
Reused the one clean completion command: exit 0 in 437.2614607 seconds; no full
suite rerun and no maintained coverage changes. Eight sequential focused CLI
compilations added five successful execution controls and three located unused
unsupported-declaration rejections with no output publication. Exact commands
and streams are in `build/m21-review-r1/results.json`; scope, provenance and
probe details are in [M21 review](milestone-21-finished-singleton.md#2026-11-16-independent-review-round-1).
Review modified documentation only. Closure and commit remain pending.

## 2026-11-16 README capabilities summary

Replaced the README's milestone chronology with a summary of implemented
features and linked the history index for implementation/validation/review
records. Kept the executable-subset limits and quick-start commands. Local
link/fence checks, command-block comparison against HEAD and
`git -c core.whitespace=cr-at-eol diff --check` passed. This documentation-only
edit changes no compiler, library, build or test input; no suite was rerun.
The independently verified 315-test completion evidence remains applicable.

## 2026-11-16 Typechecker quick-start documentation

Removed the parser and typechecker invocations from the README quick start.
Expanded docs/usage/typechecking.md with staging, a standalone source-launch
example, expected output/status and the distinction from execution/code generation;
retained the package-batch example and linked the guide from building-and-parser.

From the Fenix root on the existing JDK 25, `:cli:prepareCompiler --offline
--console=plain` exited 0 with all 14 tasks up-to-date. The two documented Java
typecheck invocations for examples/hello.ceylon and the examples/packages batch
produced their expected one-file/two-file success summaries. Local Markdown links,
fences and whitespace were checked. Only documentation changed; no full suite
was rerun and the existing 315-test completion evidence remains applicable.

## 2026-11-16 M21 closure

The user authorized closure and commit after independent approval in review
round 1. Rechecked all 618 frozen hashes against the reviewed manifest before
commit. The single 315-test clean completion result (437.2614607 seconds) and
eight reviewer probes remain the validation evidence. Subsequent changes are
documentation only, including the requested README cleanup and typechecker
examples. No full suite was rerun. See the
[M21 closure record](milestone-21-finished-singleton.md#2026-11-16-milestone-closure).

## 2026-11-16 Structured expression IR refactor

User-authorized backend maintenance replaces the generic ScalarIr.Expr record
with a sealed Expr interface and 22 expression records. UnaryOperator and
BinaryOperator remain enums with fixed emission symbols. Literal records carry
long/boolean/String values; calls expose their receiver, callable, arguments or
physical Java target explicitly. Fixed-result expressions derive their Kind.
List-bearing records preserve defensive copies. Lowering creates records
directly, without a compatibility factory or string operation tags.

ExpressionRegions and JavaEmitter dispatch exhaustively over the sealed types.
Sequencing retains one traversal per operand, snapshots before later statement
regions, and lazy conditional/logical branches. Existing IR assertions now check
the concrete expression records and retain their binding/location checks.
The new callReceiversAndCallablesPrecedeArgumentRegions execution regression
checks receiver/callable effects before conditional argument effects and ensures
unselected branches do not execute. No original library sources, language scope,
public library APIs, dependencies, build wiring or generators changed.

Focused feedback passed 38 tests across ConditionalExpressionCompilerTest,
InterfacePropertyCompilerTest and ReferenceObjectCompilerTest (Gradle reported
2m 6s). A subsequent three-case run passed the new evaluation-order regression,
JvmCompilerTest.exactIntegerOperationsAndLiterals and
JvmCompilerTest.largeStringExplicitLimitAndNoConcatFolding (20s). Commands:

~~~powershell
.\gradlew.bat :jvm:test --tests '*ConditionalExpressionCompilerTest' --tests '*InterfacePropertyCompilerTest' --tests '*ReferenceObjectCompilerTest' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*ConditionalExpressionCompilerTest.callReceiversAndCallablesPrecedeArgumentRegions' --tests '*JvmCompilerTest.exactIntegerOperationsAndLiterals' --tests '*JvmCompilerTest.largeStringExplicitLimitAndNoConcatFolding' --offline --console=plain
~~~

Completion: froze all 621 tracked non-Markdown inputs, then timed the entire
wrapper invocation through exit with a PowerShell Stopwatch:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

On Windows 11 (NT 10.0.26200.0), Eclipse Temurin JDK 25.0.4.1+1-LTS and
Gradle 9.2.1, the command exited 0 in **544.8060339 seconds**, below 600 seconds.
All 26 actionable tasks executed, including clean parser/AST regeneration,
compilation, all three participating test tasks and compiler staging. The model
module has no test sources. Fresh totals: **316 tests, zero failures, errors or
skips** (cli 37, jvm 172, typechecker 107). Real CLI subprocess and packaged-program
runs are included in the maintained suite. Coverage increases by one execution
regression; no existing cases were disabled or excluded. This is maintenance of
the existing supported domains, with no new original-library closure claim.

Reports: cli/build/test-results/test/, jvm/build/test-results/test/ and
typechecker/build/test-results/test/ (HTML under each build/reports/tests/test/).
Local timing/log and frozen hashes are under .gradle/expression-records-*.
All 621 frozen hashes still matched after completion. The diff changes only the
project-owned backend, its tests and documentation; it introduces no sibling
checkout references or runtime/dependency lookup. Original .ceylon and native
library implementation sources are unchanged. Whitespace validation passed with
`git -c core.whitespace=cr-at-eol diff --check`.

## 2026-11-16 Original/refactored IR timing comparison

At the user's explicit request, stashed all nine refactor/documentation changes,
ran the original suite, restored the exact stashed contents, then ran the
refactored suite. No production code, build or fixture inputs were edited during
this comparison. Both runs used the same JDK 25.0.4.1+1-LTS, Gradle 9.2.1,
Windows NT 10.0.26200.0 development machine and command, sequentially:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

A PowerShell Stopwatch measured wrapper invocation through exit, including log
capture. Both runs exited 0, executed all 26 actionable tasks freshly, completed
compiler staging and stayed below 600 seconds. All failures/errors/skips are zero.

| Run | Wrapper seconds | CLI tests | JVM tests | Typechecker tests | Total |
| --- | ---: | ---: | ---: | ---: | ---: |
| Recorded M21 completion | 437.2614607 | 37 | 171 | 107 | 315 |
| Initial refactor completion | 544.8060339 | 37 | 172 | 107 | 316 |
| Fresh original baseline, changes stashed | 550.5627358 | 37 | 171 | 107 | 315 |
| Fresh refactor, changes restored | 523.6904847 | 37 | 172 | 107 | 316 |

The fresh refactor finished **26.8722511 seconds (4.8809%) faster** than the
adjacent fresh original baseline. All 315 original testcase identifiers remain
present; the additional evaluation-order regression took 1.296 seconds.
The fresh unchanged baseline itself took 113.3012751 seconds longer than the
recorded M21 result. This comparison therefore does not reproduce the historical
107.5445732-second increase as a refactor-specific slowdown. One sequential pair
does not establish a repeatable speedup or identify the underlying timing
variation; no causal claim about host load, JIT, scheduling or allocation is made.

| Summed testcase seconds | Original | Refactor |
| --- | ---: | ---: |
| CLI | 93.900 | 96.320 |
| JVM | 653.595 | 595.032 |
| Typechecker | 77.140 | 77.559 |

JVM testcase durations sum across two workers and are not suite wall time.
Real CLI and packaged-program runs remain included; no filters, exclusions,
coverage reductions, deadline changes or test/build wiring changes were used.

The baseline was commit 32d82b5773fb6a180cae24c09041a51b6f818aad.
All 618 inputs from the M21 frozen manifest matched byte-for-byte. The current
621-file tracked non-Markdown inventory additionally includes three M21
experiment files. All 621 baseline hashes matched after its run. After restoring
the stash, all nine changed files matched their pre-stash hashes, and all 621
refactor hashes matched the initial refactor completion inputs before and after
the second run. The temporary stash was removed only after verifying restoration.
The working tree retains the refactor; subsequent edits append this evidence and
update the plan only.

Preserved evidence is in ignored .gradle/ir-ab-20261116-01/: run.ps1,
baseline/ and refactor/ contain logs, wrapper timing/environment JSON, timestamped
log events, counts, individual testcase timings, XML reports and HTML reports.
comparison.json records the computed differences. previous-refactor/ preserves
the original 544.806-second run's reports and timing. Frozen hashes, pre-stash
patch and restoration hashes are retained alongside them. Normal reports and
staged compiler artifacts now represent the final refactored run. Whitespace
validation passed with `git -c core.whitespace=cr-at-eol diff --check`.

## 2026-11-16 Expression IR refactor acceptance

The user reviewed and accepted the changes and authorized their commit. All
621 frozen non-document inputs still match the final 523.6904847-second,
316-test refactored run. Acceptance adds documentation only; no suite was rerun.

## 2026-11-16 M22 Comparison clean completion

Baseline `e0122ba310ddde796bbc2e74b37d835a4c3cb23e`; approved scope is
[spec 022](../../specs/022-comparison.md). Windows/ESPERANZA, PowerShell,
Temurin **25.0.4.1+1-LTS**, Gradle wrapper **9.2.1**; ordinary configured
512 MiB test workers, two isolated JVM workers, JUnit sequential, default source
launcher deadlines. From ceylon-fenix, frozen code/build/fixtures:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

| Frozen candidate | Wrapper-through-exit seconds | Exit | CLI | JVM | Typechecker | Total | Result |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| First | 607.5361818 | 0 | 38 | 177 | 107 | 322 | Over 600 s; not accepted completion |
| Final, test feedback fix | **565.35895** | **0** | **38** | **177** | **107** | **322** | Passed; **34.64105 s** below 600 |

Both runs freshly executed all three participating test tasks, including real
CLI and packaged launches, with zero failures/errors/skips; model has no tests.
Each clean invocation reported 26 actionable tasks executed. The successful
run completes suite validation for its inputs. No additional predecessor gate,
filter, exclusion, migration flag, deadline or concurrency change was used.

The first candidate's ten frontend-valid unsupported shape checks separately
bootstrapped the language and cost 22.962 testcase seconds. They now enter one
checked batch in ten distinct packages. Every source independently requires its
specific unsupported cause, source filename, line 1 and positive column; an
accepted or masked input fails its own assertion. Frontend-invalid and
scalar-print cases remain separate, and no generation/publication may occur.
Existing negative families are unchanged. Focused feedback passed in 7.431
seconds; the final full run measured **6.843 seconds** for the same case.
Only ReferenceObjectCompilerTest changed between the two frozen candidates.
No production code, fixture, build or coverage changed after the first run.

The measured first/second summed testcase seconds were CLI 108.288/104.468,
JVM 698.291/655.751 across two workers, and typechecker 79.566/73.378. These
are not wall times. Relative to the previous refactor run, first-run new JVM
cases cost 38.533 summed seconds while existing cases drifted +64.688; a late
worker stack was RUNNABLE in ordinary bootstrap analysis, not blocked on host
I/O. The batch removes nine repeated analyses. Other timings also varied; the
full 42.1772318-second wrapper improvement is not attributed solely to batching,
and one successful measured margin does not promise identical future timings.

Coverage increased from 316 to 322 methods: five new ReferenceObjectCompilerTest
cases and one relocated CompileCommandTest case. Existing generic transport and
semantic identity/pin cases were extended. Added behavior covers exact Comparison
and Direction oracles, both independent optional enum features, checked actual
refinements, receiver/getter effects and short circuits, fresh concurrent lazy
case access, original IR/source maps/bytecode, all-declaration selection/trust,
per-source located exclusions and transactional output. Existing tests remain.

Final **624-file non-Markdown input manifest** SHA-256:
`3bcdd84e1d71e99f644294eb816ad95ddff43dc1f899751d0a3111db71c68aeb`.
Before/after manifests are byte-identical, including exact file inventory.
Additions are VerifiedComparisonUnit.java and the two Comparison CLI fixtures;
there are no deletions. The first candidate's different test input and manifest
are preserved separately. Documentation updates after completion change no
validated inputs.

Evidence is retained under ignored `build/m22-validation/`: `attempt-1/` and
`attempt-2/` contain wrapper logs/timing, environment, manifests, XML results and
counts; root files represent the final candidate. `jvm-cost-comparison.json`
preserves first-run per-test costs. `oracle/` holds supplemental staged-CLI
commands/streams, exact class-directory and executable-JAR output, java.base-only
jdeps, Java/source-map/mapped-line evidence and javap listings. The same real
class/JAR behavior was already part of the timed integrated suite. The supplemental
preservation probe is not a replacement suite or additional required gate.

All six executable original resources match pinned upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c` and the final staged typechecker JAR.
Comparison is 1,287 bytes, SHA-256
`45b9f3b7875263e5cfef0ecf7c6f540c00a98d82e80dc1557a6cb1aaa9b4ea12`.
Unchanged originals: six; justified source/native adaptations: zero. Source/API,
headers, metadata and real bodies remain intact. Production build/compiler inputs
use Fenix sources and staged JARs; only the explicit provenance comparison reads
upstream Git blobs in the sibling checkout. No OS-enforced filesystem/network
trace was used. Independent review is pending; closure/commit are unauthorized.

## 2026-11-16 M22 P2 concurrency harness validation

The round-1 finding is addressed in the test harness; independent verification
is pending in round 2. No production, build or Ceylon fixture changed relative
to the reviewed candidate 2. The delta is exactly ReferenceObjectCompilerTest.java
modified and test-only BoundedConcurrency.java added, with no deletions.

BoundedConcurrency.within places the entire fresh-loader first-read, reciprocal
getter, label/identity assertions and loader-close exercise on a daemon coordinator.
Its caller waits at most ten seconds. The two participant workers are also daemon.
Cleanup cancels the coordinator and calls shutdownNow without close or any await
termination. Thus a VM class-initialization wait that ignores interruption cannot
hold the JUnit caller or keep its process alive. All prior success assertions remain
inside the bounded exercise; AssertionError/Exception causes are propagated.

A permanent regression launches a standalone Java child using this same helper.
Two class initializers synchronize at a barrier while holding their own initialization
locks and then initialize each other. The one-second exercise deadline reports
TimeoutException; the main thread throws it uncaught, with no System.exit. The child
exited naturally with status 1 in **1.0643599 seconds**, empty stdout and the marker
`Both initializers started; bounded exercise timed out` plus TimeoutException on
stderr, under an external four-second watchdog. The permanent test enforces that
watchdog and bounds forced-termination cleanup to two more seconds if a future
regression prevents exit. Deliberately deadlocked classes never run in a Gradle
worker. In the full suite this regression took 1.066 seconds and the preserved
original Comparison case took 1.478 seconds.

Focused command passed both affected tests (4.462 summed testcase seconds,
Gradle reported 6 seconds):

~~~powershell
.\gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest.originalComparisonExecutesIntactUnit' --tests '*ReferenceObjectCompilerTest.reciprocalInitializationFailureCannotHangTheRunner' --offline --console=plain
~~~

Task discovery with the same selectors and --test-dry-run succeeded. Discovery is
not execution evidence. The standalone reproducer command was
`java -cp jvm/build/classes/java/test org.eclipse.ceylon.fenix.jvm.BoundedConcurrency`;
its expected failure and external deadline are captured in cycle-probe.json.

This is a substantive test-only correction. The default non-production completion
command from the development guide was therefore run after freezing the inputs:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
~~~

It passed **323 fresh tests in 557.8027053 seconds**, exit 0, zero failures/errors/
skips: CLI 38, JVM 178, typechecker 107. All three participating test tasks freshly
executed; other tasks could remain incremental (3 executed, 19 up-to-date).
The budget margin is **42.1972947 seconds**. Environment remains Windows/ESPERANZA,
Temurin 25.0.4.1+1-LTS, wrapper 9.2.1, normal worker configuration and default
launcher deadlines. All 322 prior testcase identifiers are retained, with exactly
one new bounded-cycle case. No coverage, filter, exclusion or timeout was weakened.

The **625-input** non-Markdown before/after manifests and inventories match
exactly, SHA-256
`ee0f934c69698c4217b4c29e066d14d3f622414e3db7cbd7c1889f5daa2a3ec1`.
Relative to baseline e0122ba the additions are the Comparison capability, two CLI
fixtures and the test-only concurrency helper; no input was deleted. Relative to
the reviewed 565.35895-second candidate, only the two test sources above differ.
Production/generator/distribution evidence from that prior clean run remains
applicable to its unchanged inputs; the new unfiltered run validates the current
test inputs. The old 607.5361818-second over-budget attempt remains historical,
not accepted completion. No code/build/test/fixture changes followed this run.

Evidence: ignored `build/m22-validation/review-fix-1/` contains focused.xml,
discovery.log, cycle-probe.json, completion.log/JSON, counts.json, archived XML,
before/after manifests, delta-from-reviewed.json and test-identifier-delta.json.
The current all-file manifest including documentation is candidate-files.json in
that directory. Round 2 is pending. No milestone closure or commit is authorized.

## 2026-11-16 M23 Comparable implementation and feedback budget

Approved [spec 023](../../specs/023-comparable.md) is implemented and awaiting
independent review. Closure and commit remain unauthorized. Baseline is
ed3915c78c3915e9ea33304869bd4a2b5d6219df. Four original defaults in one complete
unchanged Comparable unit now execute through ordinary virtual protocol calls;
its actual result/case dependencies select the existing complete Comparison unit.
No Ceylon source/API/native adaptation or production dependency was added.

After freezing the original candidate, a clean offline run regenerated/compiled
all production, generator and distribution outputs and passed all 328 tests:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Exit 0, **646.5844733 s**, zero failures/errors/skips, all 26 actionable tasks
executed. This exceeded the 600 s budget and was not accepted as timing
completion. The 628-input before/after manifest matched exactly, SHA-256
ad3e1e9976ed0eec8205ffdcbedbba625e3fd86213458734c6cb21d61567da7d.
Preserved evidence is build/m23-validation/attempt-1/. An earlier invocation was
canceled for an exact test-oracle correction at 166.4367085 s, exit -1; it is
preserved under interrupted-attempt/ and is not completion evidence.

The measured overrun was addressed by sharing bootstrap setup among compatible
negative inputs in two existing test families. ReferenceObjectCompilerTest keeps
all 17 singleton cases (13 typed, four separately gated syntax cases), its two
semantic singleton cases, and every identity boundary input. Only the 13 typed
singleton and eight identity-declaration cases share a bootstrap. Every source
has a distinct package/path and independently requires its located unsupported
error and original message fragment; emission/publication remain forbidden.
JavaCheckingTest groups five early-owner, three ordinary argument, eight type-
position and four String/void argument cases by analysis phase. Every source
requires a located ERROR, analysis-completed expectations remain, and original
unsupported-owner/origin assertions remain. Syntax/semantic phase causes,
named arguments, import/JDK policy and fresh invocation identity cases stay
separate. No input, behavior assertion, timeout, worker or coverage was removed.

Task discovery and affected executions passed. Focused costs were 6.390 s for
singleton rejections (clean run 22.333), 12.321 s for identity boundaries (17.075),
and 23.349 s for JavaChecking (51.303); the stronger ERROR-severity assertions
then passed a final 24 s focused run. Discovery uses --test-dry-run and supplies
no execution evidence. The [M23 record](milestone-23-comparable.md) records
commands, phase boundaries and the cost diagnosis. Stage costs varied broadly
across retained cases; these numbers do not establish exclusive causation.
A warmed 5,000-call microprobe measured 0.046448 ms/model verification and
0.005063 ms/SHA-256 operation (initial full check 2432.6333 ms), without a
claim of cold bootstrap repeatability.

The production/build/fixture inputs are byte-identical to the successful clean
run; only ReferenceObjectCompilerTest.java and JavaCheckingTest.java differ.
The exact inventory/hash comparison is delta-from-clean.json; no additions or
deletions occurred between these candidates. The guide's test-only completion
command was therefore used once on the final frozen inputs:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
$exit = $LASTEXITCODE
$timer.Stop()
$timer.Elapsed.TotalSeconds
$exit
~~~

**328 fresh tests passed in 521.8754392 seconds**, exit 0, zero failures/errors/
skips: CLI 39, JVM 182, typechecker 107. All three test tasks executed freshly;
other tasks were incremental (3 executed, 19 up-to-date). Margin below 600 s:
**78.1245608 seconds**. The matching clean evidence above covers unchanged
production regeneration/distribution outputs. Environment: Windows/ESPERANZA,
Temurin 25.0.4.1+1-LTS, Gradle wrapper 9.2.1, normal two isolated JVM workers,
sequential JUnit and default launcher deadlines. No deadline was increased.

The final **628-input** non-Markdown before/after manifests match byte-for-byte,
including inventory, SHA-256
776f545624da6f0311b561e99e2ee72407dbed3572539d3dcc4171d70f0452ad.
Relative to M22, the additions are VerifiedComparableUnit.java and two CLI
fixtures; no input is deleted. All 323 prior testcase identifiers remain, with
four new JVM cases and one new relocated CLI case. The new coverage includes
the exact caller, truth table/counts/evaluation/override/bound-reference/second-
class behavior, finite renamed protocol, direct and nested native-application
rejection, original selection/trust/directional metadata behavior, source maps,
virtual bytecode and real packaged launches.

Evidence under ignored build/m23-validation/: final completion.log/JSON,
environment.txt, inputs-before/after.json, delta-from-clean.json, counts.json,
test-identifier-delta.json, costs.json, discovery.log, archived module XML, and
candidate-files.json (all-file/documentation inventory). attempt-1/ preserves
the complete over-budget run; interrupted-attempt/ preserves the canceled run.
oracle/ additionally retains staged-CLI commands/streams, exact class/JAR output,
java.base-only jdeps, generated Java/source-map/mapped-line evidence and javap.
That supplemental archive repeats behavior already executed inside the timed
suite and is not a replacement suite. The original interface has four virtual
comparator invocations and lazy case reads, one Object input per method family;
the concrete comparator has one recovery checkcast. Original lines 98,104,110,
116 are mapped. All seven executed original resources match pinned upstream
060c4faecbcf0f334565832354683b4bb1d31e2c and the final staged typechecker JAR.
Unchanged originals: seven; justified source/native adaptations: zero.

The complete Comparable unit remains 3,917 bytes, SHA-256
15d74d3dd293132164bee6de52cb6655f8bb4e8a4ea9d6c98148b988cb2d6a57.
Twelve bodies in seven complete unchanged files execute within admitted domains.
Build/compiler source inspection and isolated staged-JAR runs show no sibling
checkout, CMR/JBoss/bootclasspath or runtime repository dependency. Only explicit
provenance comparison reads sibling upstream Git blobs. No OS-enforced filesystem
or network trace is claimed. No code/build/test/fixture changed after completion.
[Review handoff](../../specs/023-comparable-review-handoff.md); independent review
is pending, and no staging, closure or commit occurred.

## 2026-11-16 M23 round-1 fixes and round-2 candidate

Round 1 returned CHANGES REQUIRED. Both findings are addressed; independent
verification is pending in round 2 of three. Closure and commit remain unauthorized.

P2: ScalarLowering.selfProtocol now compares the checked default result with
the invocation's Boolean type using isExactly. The general scalar Boolean
carrier predicate is unchanged. Two separate, well-typed source/package cases
for singleton \Itrue and \Ifalse results join the existing outside-domain batch;
each must produce its own located unsupported diagnostic before emission or
publication. The original Comparable and renamed exact Boolean protocol
positives remain. Three focused recursive tests passed in 12 seconds.

P3: untouched documentation lines are restored byte-for-byte against HEAD in
PLAN.md, development-feedback.md and jvm-execution.md. Final raw and whitespace-
ignored diff statistics agree, recorded in the fix evidence; no unrelated old-
line CRLF churn remains. Documentation writes were normalized after this record.

The only non-Markdown changes relative to the round-1 candidate are
ScalarLowering.java and GenericReferenceCompilerTest.java, with no additions or
deletions. delta-from-round-1.json records that exact inventory. Frozen before/
after manifests match **628 inputs**, SHA-256 626dc4f082c4b80bca7441bc27c9ce8a86712080d910e7a6be72eb23f12d3b0b.

A production admission change requires fresh clean completion, so this run
regenerated and compiled production/generator/distribution outputs and freshly
executed every participating test task:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

**328 fresh tests passed in 581.3234559 seconds**, exit 0, zero failures/errors/skips:
CLI 39, JVM 182, typechecker 107. Margin below 600 seconds: 18.6765441.
All 328 round-1 testcase identifiers remain; two independent singleton-result
source cases were added within the existing negative batch. No test, prior case,
timeout, worker or coverage was removed or weakened. Environment remains
Windows/ESPERANZA, Temurin 25.0.4.1+1-LTS, wrapper 9.2.1 and normal workers.

Evidence: build/m23-validation/review-fix-1/ contains completion.log/JSON,
focused.xml, counts/XML, exact manifests, delta-from-round-1.json, documentation
diff/restoration checks and the final all-file candidate-files.json. Previous
round-1 and over-budget evidence remains intact. The original seven pinned
resources and API/native code are unchanged. No staging, closure or commit occurred.

## 2026-11-17 M24 focused operator feedback

Approved scope: five binary comparison operators on exact original Comparable<K>
source-class applications, preserving named virtual relational dispatch.
Production edits are confined to ScalarLowering; existing generic-reference and
CLI comparable families carry the new coverage. The combined API case adds all
twelve inherited truth cells, canonical Comparison identity, aliases, exact
interface receivers, all four predicate overrides, left/right sequencing and
skipped &&/|| effects. Two superseded rank-operator negatives became positive
coverage; independent unused String-relation, Integer-three-way and WithinOp
failures and wrong-type/lookalike frontend controls replace them. Existing named
calls, original-body mapping, scalar-only selection and CLI packaging coverage
remain in place.

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' --offline --console=plain
~~~

Windows, JDK 25, Gradle 9.2.1: exit 0, wrapper-reported 47s; 12 tests,
zero failures/errors/skips, XML test time 36.076s. Log:
build/m24-focused-jvm.log; XML:
jvm/build/test-results/test/TEST-org.eclipse.ceylon.fenix.jvm.GenericReferenceCompilerTest.xml.
This is filtered feedback, not suite completion. Initial sandbox execution was
denied on the Gradle wrapper lock; escalated execution passed. Pending CLI
escalations were interrupted before a command result; coordinator owns focused
CLI and the single clean timed completion. Frozen 628-input manifest:
build/m24-validation/inputs-before.json, SHA-256
`eb983d6766f1f0bd8c13e66a1a30befab6624cdede74b643141bdf4078228c89`.

## 2026-11-17 M24 clean completion

The final frozen M24 candidate passed the single clean offline completion:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Coordinator timed wrapper invocation through exit: **516.5960156 seconds**,
exit 0, all 26 actionable tasks executed. Windows ESPERANZA, Temurin
25.0.4.1+1-LTS, JAVA_HOME `C:\Users\tako\.jbang\currentjdk`, Gradle wrapper 9.2.1.
This regenerated and compiled outputs, freshly executed all participating tests,
ran the real CLI and packaged applications, and staged the compiler. Totals:
**329 tests** (CLI39/JVM183/typechecker107), zero failures, errors or skips;
83.4039844 seconds below the strict 600-second budget.

The preceding focused CLI command
`.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedComparableUnitAndRejectedPublication' --offline --console=plain`
passed exit 0, wrapper 8s, command wall 8.7836s, one case, test time 6.565s,
zero failures/errors/skips. Class-directory and executable-JAR outputs include
the unchanged named-call block followed by the exact 13-line operator oracle;
java.base and publication checks pass through the maintained test.

Both completion manifests match all 628 non-Markdown inputs, SHA-256
`eb983d6766f1f0bd8c13e66a1a30befab6624cdede74b643141bdf4078228c89`.
There are no non-Markdown additions or deletions. Compared with final M23 XML,
all 328 testcase identities remain, with exactly one new combined operator case.
The prior operator rejection expectations were intentionally promoted to
positive coverage and independent unsupported controls retained; no unrelated
coverage was removed. Evidence under build/m24-validation/: completion.log,
completion.json, inputs-before.json, inputs-after.json, counts.json,
test-identifiers.json, test-identifier-delta.json and per-module copied XML.
The read-only manifest script is build/m24-manifest.py; final all-file inventory
is candidate-files.json, generated after documentation. No original library/API,
native code or production dependency changed; compiler/build inputs contain no
new sibling-checkout access. Current phase: ready for independent review round 1,
without closure, staging or commit.

## 2026-11-17 M25 clean completion

From ceylon-fenix on Windows ESPERANZA, Temurin 25.0.4.1+1-LTS,
JAVA_HOME `C:\Users\tako\.jbang\currentjdk`, Gradle wrapper 9.2.1:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

The corrected frozen candidate passed in **540.5067201 seconds**, exit 0,
**26 actionable tasks executed**, 59.4932799 seconds below the strict
600-second limit. All participating test tasks executed freshly after clean:
**331 tests** (CLI39/JVM185/typechecker107), zero failures, errors or skips.
This includes real CLI processes, class-directory and executable-JAR applications,
java.base dependency inspection, failed publication and the prepared compiler.
The two original spec oracles are contiguous blocks in the comparable CLI fixture.

A preceding completion attempt exited 1 in **486.9139729 seconds**. Its CLI39
passed; JVM185 had one failed assertion and no other failure/error/skip. The
checker task had not run. `TextPredicateCompilerTest` assumed every pinned
function was selected by its text fixture. M25 extends the descriptor catalog;
the fixture intentionally selects the same original four functions. Its map
assertion now explicitly requires not/and/or/identical, preserving all four
checks. The affected test passed freshly with
`.\gradlew.bat :jvm:test --tests '*TextPredicateCompilerTest.originalTextBodiesAndShortCircuitEffects' --offline --console=plain`
(wrapper reported 4s). The failed run, XML and old manifest are preserved under
`build/m25-validation/failed-run/`; they are not completion evidence.

Final before/after manifests match all **628 non-Markdown inputs**, SHA-256
`80a05d9b3413e855e16c6ad4c5b17013cefc63f92c6ca060b5d962863baa1aa8`.
There are no non-Markdown additions/deletions. All 329 M24 testcase identities
remain, with exactly two new combined cases in GenericReferenceCompilerTest:
original natural-order/user bodies and owner-bound directional imports.
Existing generic rejection, pin-corruption and CLI families were extended.
No coverage was removed. The text assertion correction narrows its expected
selection to the actual unchanged fixture; it does not disable execution.

Evidence: `build/m25-validation/completion.log`, `completion.json`,
`counts.json`, `inputs-before.json`, `inputs-after.json`,
`test-identifiers.json`, `test-identifier-delta.json`, per-module XML,
`resource-pins.json` and the final `candidate-files.json` after documentation.
The read-only inventory helper is `build/m25-manifest.py`.
All four bundled resources retain their pinned bytes and match their staged
JAR entries. No original Ceylon source/API, native implementation, build input
or dependency changed; no sibling-checkout access was added. M25 contributes
four bodies, for sixteen total in nine complete unchanged files plus two intact
partial-file owners. Independent review may reuse this result for identical
inputs. Current phase: ready for independent review round 1; no closure/commit.

## 2026-11-17 M25 independent review round 1

Reused the clean 540.5067201s, exit-0, 331-test result after checking every
candidate path and digest. Six staged compiler probes checked source conditional
forms, wrong-class arguments, native Integer and open member access. Two
out-of-scope reference-result forms unexpectedly published; the approved
control executed and the three argument/member negatives rejected without
publication. [Round 1 finding and reproduction](milestone-25-natural-order-functions.md#2026-11-17-independent-review-round-1).
Verdict: **CHANGES REQUIRED**. No production or test inputs were edited by review.

## 2026-11-17 M25 round-1 P2 fix clean completion

Independent round 1 required one bounded correction: T-result admission in the
shared select helper also admitted defaulting and exists-conditioned forms.
ScalarLowering now requires an actual Tree.IfExpression with exactly one
Tree.BooleanCondition before granting the new lexical T result. Preexisting
primitive/text select branches remain unchanged. Both reported forms are
independent unused-source negatives in the existing rejection batch, requiring
located unsupported diagnostics and forbidding emission/publication. Original
extrema, renamed Boolean-if selectors and lazy branch effects remain positive.

Focused command:

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest.originalNaturalOrderFunctionsAndOrdinaryBoundBodiesExecute' --tests '*GenericReferenceCompilerTest.recursiveProtocolsRejectOutsideDomainBeforeEmission' --tests '*ConditionalExpressionCompilerTest' --offline --console=plain
~~~

Passed 12 tests (generic 2/conditional 10), zero failures/errors/skips, wrapper
37s. This includes prior primitive/text defaulting and exists behavior.
Code/build/tests/fixtures were then frozen and the single required completion
on the corrected inputs ran:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

**Passed in 555.4494228 seconds**, exit 0, all **26 actionable tasks executed**;
**331 tests** (CLI39/JVM185/typechecker107), zero failures/errors/skips. All test
tasks were fresh after clean, including real CLI/class-directory/JAR programs.
The wrapper-through-exit result is 44.5505772s below the strict 600s budget.
Environment remains Windows ESPERANZA, Temurin 25.0.4.1+1-LTS,
JAVA_HOME `C:\Users\tako\.jbang\currentjdk`, Gradle wrapper 9.2.1.

Before/after manifests match all 628 non-Markdown inputs, SHA-256
`7cdcd8d4954ee5ace90d0e7f57aa3c312241f6de8dbbcb8fcae8cc7d859e7905`.
No inputs were added/deleted. Relative to the round-1 tested candidate, exactly
two inputs changed: ScalarLowering.java and GenericReferenceCompilerTest.java.
Testcase identities are unchanged: zero added/removed; two independently located
negative sources extend existing coverage without removing any prior case.
All four staged original resources again match their unchanged bundled bytes.

Evidence is under `build/m25-validation/round2/`: completion.log/json, copied
per-module XML, counts.json, test-identifiers.json, test-identifier-delta.json,
inputs-before/after.json, focused XML, resource-pins.json and the final all-file
candidate-files.json. Inventory helper: `build/m25-round2-manifest.py`.
Previous failed-run and successful round-1 evidence remain intact under their
original paths; the 540.5067201s result describes the prior candidate, while this
555.4494228s result covers the P2 fix. No library/native/API/dependency changes,
extra sibling reads, staging, commit or closure. Ready for independent round 2.

## 2026-11-17 M25 independent review round 2

The reviewer matched every candidate file and both validation inventories,
then repeated the two round-1 failures and the valid Boolean-if control with
the staged compiler. Both invalid forms now reject before publication. The
control compiled and executed with its expected output. The corrected clean
run passed all 331 tests in 555.4494228 seconds. Independent round 2 approved
the candidate, which is awaiting user closure.
[Review evidence](milestone-25-natural-order-functions.md#2026-11-17-independent-review-round-2).

## 2026-11-17 M25 closure verification

After independent round-2 APPROVED and explicit user "Close and commit",
all 762 approved post-verdict paths/bytes and 628 non-Markdown implementation
inputs matched the retained inventories before closure documentation changed.
The reviewed clean 331-test result in 555.4494228 seconds remains valid; no
implementation/build/test/fixture input changed and no suite rerun was needed.
The [closure record](milestone-25-natural-order-functions.md#2026-11-17-milestone-closure)
links the exact inventory digests and validation/review evidence. Ignored
`build/m25-validation/round2/closure-verification.json` records the pre-closure
and staged implementation comparison. Closure leaves the approved scope and
all original-source/API/native/dependency boundaries unchanged.

## 2026-11-17 M26 clean completion

Approved combined scope: original projected comparators, original identity and
explicit closed generic top-level function values. Code/build/tests/fixtures
were frozen before the single completion command, invoked from ceylon-fenix:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$completionExit = $LASTEXITCODE
$timer.Stop()
$timer.Elapsed.TotalSeconds
$completionExit
~~~

The actual invocation piped merged output to the retained completion log; timing
spans wrapper invocation through exit, including output capture. **Exit 0,
566.0138197 seconds**, below 600 seconds by 33.9861803 seconds. All 26 actionable
tasks executed. Clean regenerated grammar/AST and compiler/distribution output;
cli:test, jvm:test and typechecker:test executed freshly. Environment: ESPERANZA,
Windows NT 10.0.26200.0, Temurin OpenJDK 25.0.4.1+1-LTS (64-bit), Gradle wrapper
9.2.1, JAVA_HOME `C:\Users\tako\.jbang\currentjdk`, provisioned offline dependencies.

| Module | Tests | Failures | Errors | Skipped |
| --- | ---: | ---: | ---: | ---: |
| cli | 39 | 0 | 0 | 0 |
| jvm | 189 | 0 | 0 | 0 |
| typechecker | 107 | 0 | 0 | 0 |
| Total | 335 | 0 | 0 | 0 |

Four JVM cases were added; no test identifiers were removed. Existing families
also extend owner/line/origin selection, checked bootstrap identities and
whole-resource corruption. The integrated Comparable CLI case reuses its real
classes/JAR launches and java.base inspection for both exact approved traces,
with semantic/native-key/exact-callback rejection and unchanged publication
contracts. New cases exercise ordinary and original projected declarations,
closed generic values and recursive adapters, String/applied/projected element
transports, exact callback consumers, retained stages, first-projection abrupt
completion and unused located rejection. No predecessor gates, exclusions,
shards or disabled tests were added.

Evidence: `build/m26-validation/clean-completion.log`, `completion.json`,
per-module copied XML, `counts.json`, `test-identifiers.json`,
`test-identifier-delta.json`, focused XML, `resource-pins.json`, and frozen
`inputs-before.json`/`inputs-after.json`. Both 628-file implementation inventories
have SHA-256 `6b842e35d4252c34c25b48e6a6a51df0c888151287d81a072be38ed65a3a249d`;
all paths and bytes match after completion. The final all-file
`candidate-files.json` also records documentation additions/deletions and hashes;
helper `build/m26-manifest.py` reproduces inventories. Reports also remain in
each module's standard build/test-results/test and build/reports/tests/test.

All 200 bundled resource files match baseline Git blobs and freshly staged JAR
entries. Zero original Ceylon/API/native/dependency adaptations; 19 executable
original bodies in nine complete unchanged files and three further intact
selected-owner files. No sibling checkout or legacy installation was read by
implementation/build/validation commands. No commit or closure. Ready for
independent round 1; [milestone evidence](milestone-26-projected-comparators.md#2026-11-17-clean-completion-and-review-candidate).

## 2026-11-17 M26 independent review round 1

The [round-1 review](milestone-26-projected-comparators.md#2026-11-17-independent-review-round-1) returned **CHANGES REQUIRED**. The staged CLI reproduced a P2 rejection bypass for closed generic references with different checked Boolean singleton and Boolean callable leaves, including a retained stage. The exact local control and separate nested adapter/capture program executed. Review reused the matching frozen full run (335 tests, 566.0138197 seconds, exit 0), independently recounted the three modules' XML and compared all 200 resources to Git and the staged JAR. The fix requires updated compiler, regression and completion evidence before round 2.

## 2026-11-17 M26 round-1 P2 fix clean completion

The Boolean singleton callable-identity fix was frozen and validated with one
fresh timed completion from ceylon-fenix:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

PowerShell stopwatch spans wrapper invocation through exit, including merged
output capture: **575.3310278 seconds, exit 0**, below 600 by 24.6689722 seconds.
All 26 actionable tasks executed; cli:test, jvm:test and typechecker:test were
fresh. Environment remained ESPERANZA, Windows NT 10.0.26200.0, Temurin OpenJDK
25.0.4.1+1-LTS (64-bit), Gradle wrapper 9.2.1, JAVA_HOME
`C:\Users\tako\.jbang\currentjdk`, provisioned offline dependencies.

| Module | Tests | Failures | Errors | Skipped |
| --- | ---: | ---: | ---: | ---: |
| cli | 39 | 0 | 0 | 0 |
| jvm | 190 | 0 | 0 | 0 |
| typechecker | 107 | 0 | 0 | 0 |
| Total | 336 | 0 | 0 | 0 |

One test ID was added relative to round 1, none removed. The exact singleton
control executes true/false/Boolean results, local storage, true inputs,
Boolean/true retained stages and generic forwarding. Seven independently
attributed frontend-valid variance rejections extend the existing backend
batch, requiring located UNSUPPORTED diagnostics before emission/publication.
Affected ordinary/generic callable families and final negatives passed before
freeze. No coverage was disabled or predecessor gate introduced.

Evidence: `build/m26-validation/round2/clean-completion.log`, `completion.json`,
per-module XML, `counts.json`, `test-identifiers.json`,
`test-identifier-delta.json`, focused XML, `resource-pins.json` and
`fix-input-delta.json`. Both 628-file before/after implementation inventories
match SHA-256 `99edf30fbcc24abd6ba85a7254d45b10bb14e532911f379eb288e5bc925151a6`.
The round-2 `candidate-files.json` records the complete reviewable working tree,
including additions/deletions and hashes. Helpers:
`build/m26-round2-manifest.py`, `build/m26-round2-report.py` and
`build/m26-round2-resources.py`. Reports also remain in the standard module
build/test-results/test and build/reports/tests/test directories.

Exactly three implementation inputs changed from the reviewer's post-verdict
inventory: ScalarIr.java, ScalarLowering.java and GenericReferenceCompilerTest.java.
No implementation paths were added/deleted. All 200 original resource byte
streams again match baseline Git blobs and the freshly staged JAR. No original
source/API/native/dependency change, new sibling read, commit or closure. Earlier
round-1 evidence remains intact. [M26 fix and candidate](milestone-26-projected-comparators.md#2026-11-17-round-2-completion-and-review-candidate).

## 2026-11-17 M26 independent review round 2

[Independent review round 2](milestone-26-projected-comparators.md#2026-11-17-independent-review-round-2) approved the candidate. Four unchanged round-1 CLI reproductions and a nested callback-parameter probe rejected before publication. The exact singleton/general Boolean and retained-stage controls ran with the expected output. The reviewer matched candidate hashes and reused the 575.3310278-second clean run with 336 passing tests. M26 awaits user closure.

## 2026-11-17 M26 closure verification

After independent round-2 APPROVED and explicit user "close and commit",
all 766 approved post-verdict paths/bytes and 628 implementation input hashes
matched the retained inventories before closure documentation changed. The
matching clean offline result remains 336 tests in 575.3310278 seconds, exit 0,
all 26 actionable tasks executed. No code/build/test/fixture input changed;
no suite rerun was needed. The [closure record](milestone-26-projected-comparators.md#2026-11-17-milestone-closure)
links reviewed/post-verdict/implementation digests and preserved validation.
Ignored `build/m26-validation/round2/closure-verification.json` records the
pre-closure inventory and staged implementation comparison. No original
source/API/native/dependency policy changed during closure.

## 2026-11-17 M27 original comparing clean completion

User-approved [M27](../../specs/027-comparing.md) implementation candidate,
awaiting independent review (review count 0). Frozen compiler/build/test/fixture
inputs ran once through:

~~~powershell
$timer=[Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$exitCode=$LASTEXITCODE
$timer.Stop()
$timer.Elapsed.TotalSeconds
$exitCode
~~~

**560.7036033 seconds, exit 0**, all 26 actionable tasks executed. ESPERANZA,
Windows NT 10.0.26200.0, PowerShell, Temurin 25.0.4.1+1-LTS (64-bit), pinned
Gradle 9.2.1, JAVA_HOME `C:\Users\tako\.jbang\currentjdk`, provisioned offline
inputs. This is 39.2963967 seconds below the 600-second completion limit.

| Module | Tests | Failures | Errors | Skipped |
| --- | ---: | ---: | ---: | ---: |
| cli | 39 | 0 | 0 | 0 |
| jvm | 194 | 0 | 0 | 0 |
| typechecker | 107 | 0 | 0 | 0 |
| Total | 340 | 0 | 0 | 0 |

Four test IDs added, none removed relative to M26's 336-test inventory. New
integrated cases cover retained 4-callback traversal/empty/reuse/interleaving,
String/applied types and renamed factories, targeted transfers/exhaustion,
independently attributed unsupported signatures/open actuals/escape/shapes,
spread/named/loop-source rejection, three abrupt completions and colliding
source-map origins with the original line-38 throwing call. Existing direct/
prepared/pin/detached, owner-selection, full Comparable CLI classes/JAR/java.base,
status/streams and publication tests gained coverage. No predecessor gates,
filters or disabled tests were introduced.

Before freeze, affected-family checkpoint: 47 JVM and 3 typechecker tests passed
in 1m35s; focused real CLI case passed in 16s. Final copied focused XML/counts,
raw completion log, stopwatch/environment metadata, full copied XML/counts/IDs
and ID delta are under `build/m27-validation/`. Standard reports are each
module's build/test-results/test and build/reports/tests/test.

Both 628-input inventories (`inputs-before.json`, `inputs-after.json`) match
SHA-256 `f2eb68cadee7d6fa7e81dbd50f572e8c3cb6bb52643e0e996a10b660fceedcc8`.
The final all-path candidate inventory includes added/deleted paths and SHA-256
hashes of documentation too. Reproduction helpers are
`build/m27-manifest.py`, `build/m27-report.py`, `build/m27-resources.py`.
All 200 original resource streams match baseline Git blobs and fresh JAR;
comparing separately matches pinned upstream. No .ceylon/API/native/dependency
adaptation: cumulative 20 original bodies, ten complete unchanged files and
three additional intact selected-owner files. The isolated copied-Fenix probe
with no legacy sibling also compiled and ran classes/JAR with exact stdout,
empty stderr and java.base only (`standalone.json`). See the
[M27 record](milestone-27-comparing.md#2026-11-17-implementation-completion-and-review-candidate)
and [review handoff](../../specs/027-comparing-review-handoff.md). No commit,
closure or independent verdict is claimed.

## 2026-11-17 M27 closure verification

Following independent round-1 APPROVED with no findings, the user explicitly
authorized **close and commit**. Before closure documentation changed, all 770
approved post-verdict paths/bytes, their four additions and zero deletions,
and both 628-input implementation inventories matched. Baseline HEAD and empty
initial index were verified. The matching clean offline completion remains
340 fresh tests, zero failures/errors/skips, 560.7036033 seconds, exit 0,
26 actionable tasks executed. No compiler/build/test/fixture input changed;
no suite rerun was needed. The [closure record](milestone-27-comparing.md#2026-11-17-milestone-closure)
links the exact reviewed/post-verdict/frozen identities and preserved evidence.
`build/m27-validation/review-1/closure-verification.json` records independent
pre-closure enumeration/hashing and staged implementation verification.

## 2026-11-17 M28 complete Numeric hierarchy

User-approved scope: four complete original Numeric/Invertible/Multiplicable/
Summable units, original inherited minus, all six operators on concrete source
witnesses, and original plus/times clients. No native/library API adaptations.
Implementation is ready for independent review; no closure or commit is claimed.

Frozen code/build/tests/fixtures, normal ESPERANZA Windows 10.0.26200.0 host,
PowerShell, Temurin 25.0.4.1+1-LTS at
`C:\Users\tako\.jbang\currentjdk`, Gradle wrapper 9.2.1, offline provisioned
build dependencies. Timed wrapper invocation through exit:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

**518.994299 seconds, exit 0; 26 actionable tasks executed.** Fresh tests:
CLI 39 + JVM 199 + typechecker 107 = **345**, zero failures/errors/skips. Model has
no test sources. Clean parser/tree regeneration, compilation, real CLI processes,
class-directory execution and executable-JAR runs all participated. The complete
required suite is 81.005701 seconds under 600; no extra predecessor gates, filters,
exclusions, disabled tests or larger deadlines. Five added Numeric JVM test IDs,
zero removed IDs; existing checker/CLI ownership, pin, status and packaging
coverage was extended. See the [M28 coverage/evidence record](milestone-28-source-addition.md#2026-11-17-completion-and-review-candidate).

The five new behavior tests cover the exact original spec trace; named and
operator ancestor dispatch, inherited default and override identity, exact
bound-method receiver capture, unary-positive identity, ordinary renamed
hierarchy in both orders, closed/inferred/reference clients and scalar controls;
six actual owner/parent closures; independently attributed unused native/open/
projected/parameterized/shape failures and frontend operand/formal/self/bound
errors; five abrupt runtime cases with original Invertible43/plus17/times17
stack mappings and colliding original/user source paths. The existing isolated
CLI case adds the contiguous 21-line trace to both classes and JAR runs and
verifies empty stderr, java.base-only dependencies and publication preservation.

Affected-family checkpoint passed 25 JVM + 3 typechecker tests in 1m24s; the final
typed ancestor-bound-reference fixture plus real CLI case passed in 21s. During
edits only focused cases/families ran. After freeze exactly one timed unfiltered
clean completion ran, with matching before/after 631-input manifests SHA-256
`4de0a173acc8c65d83c196bd855a8168466caba52210c6128d4697b660509cab`.

All 200 original resource streams match baseline and fresh JAR; original Ceylon,
native and public-library API adaptations are separately zero. Actual original
body execution reaches 23 bodies in 16 complete unchanged files plus three intact
selected-owner files. A copied launcher/JAR distribution with no legacy sibling
also compiled and ran the full fixture as classes and JAR with exact stdout,
empty stderr and only java.base. Build/compiler inputs do not read sibling files.

Raw completion log/metadata, copied full module XML/counts/IDs/delta, focused XML,
resource preservation, isolated distribution results, before/after freeze and
all-path candidate inventory are in `build/m28-validation/`; standard reports
remain each module's `build/test-results/test/` and `build/reports/tests/test/`.
The [review handoff](../../specs/028-numeric-hierarchy-review-handoff.md) identifies
this candidate. Reproduce with `build/m28-manifest.py`, `build/m28-report.py`,
`build/m28-resources.py` and `build/m28-standalone.py`.

## 2026-11-17 M28 round-1 correction and revalidation

The sole round-1 P2 is corrected: the bounded invariant self-protocol classifier
rejects an additional enumerated case constraint on its TypeParameter, while
retaining the interface's required `of T`. An independently attributable unused
Restricted/C/D negative extends the existing arithmetic pre-emission/publication
family. Ordinary renamed hierarchy in both input orders and complete original
Numeric success passed alongside the rejection family (three focused tests,
15 seconds). Only ScalarLowering.java and GenericReferenceCompilerTest.java
changed among frozen inputs; no build/fixture/library/native/API changes.

Same normal host/environment and required command as the M28 result above:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

First corrected attempt: 345 fresh tests passed, all 26 tasks executed, exit 0,
**609.3614005 seconds**; over budget by 9.3614005 seconds, therefore not accepted
completion. Preserved all evidence in `build/m28-validation/round2/`. Before
retrying, compared actual class XML: CLI sum +8.912 seconds; JVM sum +156.798
(two workers); checker sum -0.014 relative to the prior 518.994299-second result.
Unrelated JVM families also slowed. A bounded host snapshot found ample free
memory/no disk queue, without proving a historical cause. A subsequent unchanged
InterfaceImplementation control passed eight tests in 40.397 class seconds
(42.5467369 wrapper), versus 50.365 in the slow full run and 34.068 previously.
It had one active worker and does not establish full-phase causality. The
coordinator authorized one monitored identical retry on this improvement; no
process/configuration, input, deadline or coverage changed. Full comparisons,
host snapshot, control XML/log and caveats are in the
[M28 diagnosis record](milestone-28-source-addition.md#2026-11-17-round-1-fix-and-round-2-validation).

The identical retry passed: **594.3109416 seconds, exit 0, 26 tasks executed**.
**345 fresh tests**: CLI 39, JVM 199, checker 107; zero failures/errors/skips,
with real CLI and packaged-program runs and clean regeneration. This satisfies
the unchanged 600-second limit with **5.6890584 seconds** headroom. No test IDs
added or removed; one additional negative case in the existing behavior family.
The small timing margin is recorded, not hidden by a coverage change.

Retry before/after 631-input inventories match SHA-256
`b451e6126be8a3631656846027dfba5a5e3e217879c4cce3298496f62143c714`.
Fresh all-200-resource preservation matched baseline and JAR, zero adaptations.
The same corrected inputs also have exact real source-launcher failure evidence
(exit 1, empty stdout, line 1:1 unsupported, no destination) and successful
copied-distribution class/JAR isolation with exact output/empty stderr/java.base;
those results in round2 are reused without further probes.

Accepted current completion evidence, copied full XML/counts/IDs/delta, resource
hashes, lightweight monitor, freeze inventories and final all-path manifest are
in `build/m28-validation/round2/retry1/`; first corrected attempt/diagnosis and
prior round-1 evidence remain intact. Standard reports are each module's
`build/test-results/test/` and `build/reports/tests/test/`. The
[round-2 handoff](../../specs/028-numeric-hierarchy-review-handoff.md) identifies
the candidate awaiting independent verification; no approval/closure/commit.

## 2026-11-17 M28 closure verification

Following independent round-2 APPROVED with no outstanding findings, the user
explicitly authorized **close and commit**. Before closure documentation changed,
all 779 post-verdict paths/hashes, nine additions and zero deletions matched
approved manifest SHA-256
`107fd80d781e915cc25c449932eb0c526c674ee47482c366902ed65974463249`.
All 631 frozen implementation inputs matched
`b451e6126be8a3631656846027dfba5a5e3e217879c4cce3298496f62143c714`.
The initial index was empty and HEAD remained closed M27. No code/build/test/
fixture/resource input changed; no additional suite run was necessary.

The accepted clean result is unchanged: 345 fresh tests, zero failures/errors/
skips, 594.3109416 seconds, exit 0, all 26 tasks executed. Prior over-budget
attempt and host diagnosis remain preserved. The
[closure record](milestone-28-source-addition.md#2026-11-17-milestone-closure)
links the independent verdict and verified candidate; detailed pre-closure and
staged checks are in `build/m28-validation/round2/review2/closure-verification.json`.


## 2026-11-17 M29 Number: measured feedback and consolidation

User approved complete original Number source-witness scope (spec 029).
Environment: Windows NT 10.0.26200.0, PowerShell, Temurin 25.0.4.1+1-LTS,
JAVA_HOME `C:\Users\tako\.jbang\currentjdk`, pinned Gradle 9.2.1,
provisioned offline dependencies, two bounded JVM test workers.

Command, timed wrapper invocation through exit:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

An initial input candidate was deliberately interrupted at 49.246214s (exit -1)
to tighten ordinary Number-shaped admission to exact original parents; process
inspection confirmed no test/wrapper remained before the next suite.
The corrected frozen candidate passed all 26 actionable tasks and 348 fresh tests
(39 CLI/202 JVM/107 checker), zero failures/errors/skips, **exit 0 in
608.7830662s**, exceeding the limit by 8.7830662s. This is not completion.
Matching 635-input inventories SHA-256:
`254c3ddf62ca449f5ae6311f457be3ec35149fa7a86e592cc1130b621a5801a3`.
Evidence: `build/m29-validation-over-budget/` (full XML, counts, IDs, timings,
worker observations, preservation, manifests and log); interrupted attempt:
`build/m29-validation-interrupted/`.

Measured per-family diagnosis against accepted M28: CLI summed 109.371 vs117.810s,
checker 61.351 vs61.269s, JVM 719.646 vs684.092s. New GenericReference work grew
6.308s, while untouched GenericCallable grew 6.666s, ReferenceObject 6.523s,
conditionals 4.561s and loops 4.316s. Active worker CPU was observed; no idle stall
was established. No blind identical retry was performed.

Consolidated compatible Number positives/abrupt samples and independently
attributable frontend/backend rejections into existing Numeric compilations;
reused an existing Comparable positive for reverse omission. This eliminates six
repeated 200-source bootstrap initializations and redundant javac/launch work.
All nine Number negatives, six abrupt modes, exact output/identity/override/let
controls, all original/default/map assertions and real CLI/classes/JAR coverage
remain. Existing baseline test IDs remain; the three preliminary standalone
Number methods become coverage in those existing families. Focused four-family
check passed (8.819s test time, 10s wrapper); combined three Numeric/Number
families summed 7.280s vs 16.334s for split counterparts in the full run. This
9.054s observed reduction measures removed work in differing run contexts, not
elimination of host variability. Final completion evidence follows when measured.


### M29 accepted consolidated clean completion

Same command/environment, final frozen inputs: **485.9156525s, exit 0**, all 26
participating actionable tasks executed. **345 fresh tests: 39 CLI/199 JVM/107
checker**, zero failures/errors/skips. Existing baseline test IDs are unchanged;
new Number source/default/let/dispatch/negative/abrupt coverage extends those
families. Classes and executable JAR run freshly in the retained real CLI case.
Margin below 600s: **114.0843475s**. Full GenericReference family: 25 tests/71.406s;
combined positive 1.592s, abrupt 1.394s, rejection 2.361s. Unchanged families also
ran faster; overall improvement is not attributed solely to consolidation.

635-input before/after inventories match SHA-256
`b8b014391fbe31b7bb9969ae968497be0ba056ca7be43eaf89f570507237878f`.
All 200 original resource streams match baseline and fresh JAR; zero Ceylon/native
adaptations. Original execution increases from 23 to 26 bodies and 16 to 17 complete
unchanged files, plus the same three intact selected-owner files.
Evidence: `build/m29-validation/` contains log, completion JSON, copied cli/jvm/
typechecker XML, counts, IDs/delta, resource pins, worker samples, focused XML,
input manifests and complete candidate inventory/patch. Earlier interrupted and
over-budget runs remain separate. Review can reuse this matching full result;
M29 is ready for independent round 1, with closure/commit unauthorized.


## 2026-11-17 M29 round-1 P2 fixes: fresh round-2 completion

Restricted original Comparison choices to exactly one Boolean condition; added
unused exists-choice rejection while preserving nested Boolean and scalar/text
exists positives. Admitted Object.equals override on Number witnesses by the
existing exact inherited Comparable proof; original smallest now exercises the
nonreflexive equality once on x, returns y by identity and skips comparison.
All regressions extend existing positive/rejection batches with no extra bootstrap
invocations or test IDs.

Focused existing positive+negative families passed after each sequential fix.
Frozen mandatory command:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Same Windows NT 10.0.26200.0, PowerShell, Temurin 25.0.4.1+1-LTS at
`C:\Users\tako\.jbang\currentjdk`, pinned Gradle 9.2.1, provisioned offline
inputs and two bounded JVM workers. **479.8253209s through exit, exit 0**, all 26
participating actionable tasks executed; **345 fresh tests: 39 CLI/199 JVM/107
checker**, zero failures/errors/skips, no baseline test IDs added/removed.
Margin 120.1746791s. Real classes/JAR and CLI packaging/status checks retained.

635-input before/after manifests match SHA-256
`9c61ed55aae9cf88b4779e30b7b793ffbf562a2840d118e4b5cbc27bf310290e`.
Four implementation files changed from round 1, none added/deleted. All 200 original
resources match baseline and new JAR, zero source/native/API adaptations.
Evidence:`build/m29-validation/round2/` includes completion/log, copied XML,
counts, IDs/delta, resources, worker samples, input delta and candidate inventories.
Prior review/validation evidence is preserved; ready for independent round 2 of 3.
No closure/commit authorized.


### 2026-11-17 M29 closure verification

Following independent round-2 approval, user explicitly authorized closure and
local commit. Before status edits, all 787 reviewed tracked/nonignored paths
matched post-verdict SHA-256
`5d59a99149a4a3c57ef1dc96c5580d344fa6b6445b3bb47a2f2366afe7ac8136`;
all 635 implementation inputs matched accepted SHA-256
`9c61ed55aae9cf88b4779e30b7b793ffbf562a2840d118e4b5cbc27bf310290e`.
Reused the matching 479.8253209s clean result (345 fresh tests, all 26 tasks,
exit 0, no failures/errors/skips); no suite rerun or implementation changes.
Closure verification and staged comparison are under
`build/m29-validation/closure/`. Earlier evidence remains preserved.

## 2026-11-17 M30 practical Integer/Float candidate

Frozen production command: `.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`.
Environment: Windows NT 10.0.26200.0, PowerShell, Temurin 25.0.4.1+1-LTS at
`C:\Users\tako\.jbang\currentjdk`, Gradle 9.2.1, provisioned offline dependencies;
existing two bounded JVM test workers, no concurrency or deadline changes.
**499.4791255s through wrapper exit, exit 0**, all 27 participating actionable
tasks executed; **352 fresh tests (39 CLI / 206 JVM / 107 checker)**,
zero failures/errors/skips. 100.5208745s below the limit. Seven JVM IDs added; no baseline ID removed.

649 inputs match before/after SHA-256 `24d45f5809ed35552c5ecf80f8ac030089cffb8d3df87873ddc780e26c5a9645`. Native scalar/member/update,
boxed original-client/slot/callback, error/abrupt/diagnostic/pin/unused rejection
coverage extends existing families. The real CLI case retains existing source
witness checks and adds the exact numeric oracle in both classes/JAR modes.
Supplemental isolated exact 24-line products and jdeps are retained. All 200
original streams match closed M29, upstream and fresh JAR. Native accounting is
67 unchanged bodies and four adapted equality/comparison bodies across 71 exact
method descriptors, plus documented shells/error/seam adapters; zero Ceylon/API
changes. Original-body preservation is 29/17 plus four partial intact files.

Prior attempts: 555.5861011s failed production II artifact/IR checks; 587.8497132s
failed the generic corruption probe after new early Integer pinning; an interrupted
namespace-correction run has a 373.564s daemon interval but no complete wrapper
measurement; 615.2871579s was green on prior inputs but exceeded budget. These are
separate from this final candidate result. Profiles show existing bootstrap semantic
analysis dominates warm ordinary compilation; no native lowering/staging hotspot or
memory stall was found. No speculative cache/concurrency change was made. See the
[M30 record](milestone-30-practical-numbers.md#2026-11-17-implementation-candidate-and-validation)
and `build/m30-validation/` for all logs, inputs, focused/full XML, IDs, profiling,
source/native proofs, isolated products and candidate manifest. Phase: ready for independent review round 1.

## 2026-11-17 M30 review-round-1 fixes: revised completion

Fixed checked native argument widening at indirect calls and enforced the JVM
254-explicit-slot source-constructor bound. Existing native callback/abrupt
families and real CLI rejection coverage were extended; one constructor boundary
test was added, with no baseline or round-1 test ID removed.

Exact command: `.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`.
Same Windows/JDK25/Gradle9.2.1 offline environment and two bounded JVM workers.
**502.9410019s through wrapper exit, exit 0**, all 27 tasks executed;
**353 fresh tests: 39 CLI / 207 JVM / 107 checker**, zero failed/errored/skipped;
97.0589981s below 600s. Focused four-case run passed in 23s, with exact reviewer public-CLI
replays also passing corrected statuses/streams. All class/JAR CLI runs are fresh.

649 input manifests match SHA-256 `da6dbdad855ced1927ea32b272982fc2a54f7bf81dcefe6a86175884b74762f2`; four modified inputs relative to
round 1, no additions/deletions. All 200 original Ceylon streams and fresh JAR
match baseline/upstream; unchanged native retention/body accounting. Evidence and
candidate identity are in `build/m30-validation/round2/`. Phase: ready for independent review round 2.
[Milestone record](milestone-30-practical-numbers.md#2026-11-17-round-1-fixes-and-revised-round-2-candidate).

### 2026-11-17 M30 closure verification

After independent round-2 approval and explicit user close-and-commit authorization,
all 809 reviewed paths matched post-verdict SHA-256
`11c74f5c30a9d6d6fad29c1ed3142f3ab5c04be927dee25338f799580bc49bdd`;
all 649 frozen inputs matched SHA-256
`da6dbdad855ced1927ea32b272982fc2a54f7bf81dcefe6a86175884b74762f2`.
Reused the identical-input 502.9410019s clean result: 353 fresh tests, 27 executed
tasks, exit 0, zero failures/errors/skips. XML and fresh-JAR resource evidence
were reverified; no suite rerun or implementation changes. Closure/status Markdown
is the only post-review change. Staged identity checks are retained under
`build/m30-validation/round2/closure/`; see the
[closure record](milestone-30-practical-numbers.md#2026-11-17-milestone-closure).


## 2026-11-17 M31 numerical protocols: frozen completion candidate

Exact command from ceylon-fenix:
`.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`.
Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1, provisioned
offline inputs and existing bounded workers. Stopwatch covered wrapper invocation
through exit: **509.9736397 s**, exit **0**, **27 tasks executed**. Headroom below
600 s is 90.0263603 s. No unchanged-input retry was needed.

**365 fresh tests: 39 CLI / 219 JVM / 107 checker**, zero failures/errors/skips.
All 353 M30 IDs remain; twelve JVM tests were added. Existing rejection families
now exercise remaining negatives alongside new positive numerical/view/update
witnesses. The new behavior families cover six original protocols/defaults,
independent exponent/factor substitution, inherited/retained Binary default,
Byte scalar/box transport and equality, native bit/ordinal edges, bounded Integral
rendering/assertions, virtual overrides, operand failures and private owner fields.
The existing CLI family combines the accepted oracle with prior compatible
programs and executes classes/JARs freshly with java.base isolation and jdeps.
Two complement rejection cases compile independently because a syntax rejection
stops lowering of the entire multi-source batch; this is a test-wiring correction,
not disabled behavior.

All **477 frozen non-Markdown build/source/test/fixture/license inputs** match
before/after SHA-256 manifest
`570dceb4e3c5479cbe25cea2f75f26c5996a07725a6aa72ca18466102bdc0b40`.
`build/m31-validation/` retains the timed log/JSON, per-module XML copies,
counts and exact ID delta, candidate patch/manifests, environment and source/native
proofs. Fresh staged JARs contain all 200 original streams equal to frozen sources,
baseline and pinned upstream. Native ledger: 115 descriptors, 110 unchanged bodies,
five documented adaptations. Source preservation adds six bodies, six complete
unchanged files and one separately counted default expression: cumulative
35 bodies / 23 complete files / four intact selected-body files. Byte native
headers, helpers, boxes and the assertion adapter add zero to that source count.

A retained post-suite artifact replay uses copied fresh compiler JARs, an empty
home and the exact accepted source. Isolated classes and executable JAR both
produce the exact 23-line oracle with empty stderr under `--limit-modules java.base`;
jdeps reports java.base only. Six located semantic/backend rejection programs
leave fresh output absent, and existing-output refusal returns 2 without byte
changes. A small retained origin probe executes original plus on Byte and a source
Whole in one application and checks generated native Byte minus/ordinal slots
separately from the original source defaults. These are artifact/evidence replays,
not additional maintained suite gates. See `product-replay.json` and
`isolated-product-candidate/` under the evidence directory.

Phase: ready for independent review round 1; no commit/closure.
[M31 history](milestone-31-numerical-protocols.md#2026-11-17-clean-completion-and-review-candidate).


### 2026-11-17 M31 independent review round 1

APPROVED; awaiting user closure. The reviewer independently matched the 817-path
candidate and all 477 frozen completion inputs, recounted 365 passing XML tests,
and reused the 509.9736397 s clean completion above. No production/test/build
input changed, no full suite was rerun, and no maintained coverage was removed.
Additional CLI transport/stored-string probes and exact java.base class/JAR
replays passed their stated oracles. All 200 original streams and 115 native
descriptors were independently compared again. Commands and results are retained
in `build/m31-validation/review-round1/`; see the
[M31 review record](milestone-31-numerical-protocols.md#2026-11-17-independent-review-round-1).


### 2026-11-17 M31 closure verification

After independent round-1 approval and explicit user close-and-commit authorization,
all 817 candidate paths were checked exhaustively. All 477 frozen completion inputs
matched manifest SHA-256
`570dceb4e3c5479cbe25cea2f75f26c5996a07725a6aa72ca18466102bdc0b40`.
The three documented review/status Markdown changes were reconstructed exactly;
no unexplained change, addition or deletion remained. Verified post-review manifest
SHA-256: `0fd183fa771ef5b878b2e3465ad410ab528d6c98ce6976d10106cb3098f93dcd`.
The matching 509.9736397 s clean result is reused: 365 fresh tests, all 27 tasks
executed, exit 0 and zero failures/errors/skips. No implementation/build/test/fixture
changed and no suite was rerun. Closure evidence and staged identity checks are
retained in `build/m31-validation/closure/`;
[M31 is closed](milestone-31-numerical-protocols.md#2026-11-17-milestone-closure).

## 2026-11-17 M32 source streams

Final frozen completion from ceylon-fenix:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1, unchanged bounded
workers/deadlines (JVM two isolated workers, other modules one). Timed wrapper
invocation through exit: **539.9906995 seconds**, exit **0**, from
2026-11-17T18:54:03.8905872Z through 19:03:03.8837993Z. All 27 actionable tasks
executed, including clean regeneration, distribution preparation and each fresh
test task. The result is **60.0093005 seconds below 600**.

| Module | Fresh tests | Failures / errors / skips |
| --- | ---: | --- |
| CLI | 40 | 0 / 0 / 0 |
| JVM | 226 | 0 / 0 / 0 |
| Typechecker | 109 | 0 / 0 / 0 |
| Total | **375** | **0 / 0 / 0** |

All **365** M31 baseline IDs are retained. Ten IDs were added: seven stream JVM
behavior cases, two checked identity/pin cases and one shared-fixture isolated CLI
classes/JAR/publication case. Existing GenericCallable syntax/typed grouping was
updated for newly admitted qualified stream expressions; its callback-pack
rejection vector remains tested. ReferenceObject keeps its test IDs and replaces
two now-admitted Iterator/result negatives with broader unsupported element/union
vectors plus explicit positives. Already-Finished tests retain their bounded
unsupported diagnostic. No test family was disabled, no baseline ID was removed,
and no predecessor gates, exclusion matrix or migration flags were added.

The coverage includes all nine new original bodies/maps, actual/default virtual
slots, nullable/reference/scalar payload boundaries, exact closed producer/result
storage/capture/callbacks, positive/negative binding/post-if snapshots, source and
receiver evaluation counts, nested transfers/loop-else, repeated exhaustion,
short-circuit infinite streams and failure type/message/cause/order at each
boundary. Public copied-distribution execution uses an empty home and java.base
classes/JARs; missing/corrupt new pins, unsupported unused code and existing-output
protection retain required statuses/streams/bytes. All 200 original streams and
115 native descriptors are independently verified and fresh staged bytes match.

Evidence is under `build/m32-validation/`: `completion.json`,
`clean-completion.log`, `counts.json`, copied module `test-results/`,
`test-identifiers.json`, `test-identifier-delta.json`, `inputs-before.json`,
`inputs-after.json`, `source-retention-before.json`, `native-retention.json`,
`packaged-retention.json` and retained `product-replay.json`/`isolated-product-review/`.
All **482** code/build/test/fixture/license inputs are unchanged across completion,
including additions/deletions, manifest SHA-256
`f05b87303e6cc6fd9f27e70b6b05b32983b9714e1e4d4a33a86634c32360c8ee`.
The replay preserves inspectable artifacts for the same maintained fixture and
is not a second suite gate. See [M32 history](milestone-32-source-streams.md) and
[review handoff](../../specs/032-source-streams-review-handoff.md).

An earlier diagnostic clean exited 1 in **467.84175 s**, after 40 CLI and 226 JVM
tests (four JVM failures); checker tests were not reached. Its unchanged original
482-input candidate/logs/XML are preserved under `diagnostic-candidate/`. The
regressions were void invocation discard, two unnecessary IR casts and one
superseded syntax assertion. Exact eager-state/dual-producer checks and numeric
callback/import-only witnesses were added after audit. All affected nullable text,
reference and stream cases passed focused feedback before the corrected final
freeze. The fresh final command above validates the changed inputs; the failed
attempt is not acceptance evidence. No unchanged-suite retry was counted.

## 2026-11-17 M32 round-1 corrections and fresh round-2 candidate

The independently reported optional-reference post-guard kind, retained stream
argument exactness and conditional capture/view defects are fixed. New witnesses
cover captured non-null post-guards, null/non-null calls, exact retained functions/
lambdas, unused Iterator/Iterable widening rejection, positive/negative Finished
and optional-reference scalar/text conditionals, null/end distinction and once-only
source evaluation. Excluded reference/general union conditional/defaulting results
reject before javac. Empty Integer/Float/Byte results and empty Float traversal
also verify matched box demand at actual payload extraction, preserving minimal
Iterator-only demand. Existing nullable-text/conditional/callable cases stay active.

Fresh focused feedback passed Stream9 + NullableText7 in 35 s, then affected
GenericCallable/ConditionalExpression families and the updated isolated CLI case
in 65 s. All four exact reviewer public repros now have their required compile/
runtime statuses and output. Completion uses the newly frozen changed inputs;
prior evidence was not reused for changed production code.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Final wrapper-to-exit time **543.3663655 s**, exit **0**, all **27 actionable tasks
executed**. UTC interval: 2026-11-17T19:24:27.2377653Z–19:33:30.6070324Z. Environment:
Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1, unchanged bounded
workers and deadlines. Clean generation/staging and every test task ran freshly;
**56.6336345 s below the 600-second limit**.

| Module | Fresh tests | Failures / errors / skips |
| --- | ---: | --- |
| CLI | 40 | 0 / 0 / 0 |
| JVM | 228 | 0 / 0 / 0 |
| Typechecker | 109 | 0 / 0 / 0 |
| Total | **377** | **0 / 0 / 0** |

All **375** first-candidate IDs (including all **365** closed-M31 IDs) are retained;
two JVM behavior IDs were added. Existing unsupported vectors were expanded and
the existing public CLI case now verifies retained widening's status 1, empty
stdout, located error and no fresh destination. No baseline ID/coverage family was
removed; no extra predecessor gate, exclusion matrix or migration flag was added.

Evidence lives under `build/m32-validation/round2/`: completion/log/counts, copied
XML, test IDs/delta, exact reviewer repros, before/after input manifests and staged/
source/native preservation reports. All **482** code/build/test/fixture/license
inputs match before/after, including additions/deletions; manifest SHA-256
`2fb6b1b2d3aff7ba64792e2a04f4625b00bd615f073740e1ce506ee92e273f8b`.
All 200 original streams and 115 native descriptors remain verified. The retained
classes/JAR replay matches the same 22-line oracle under java.base and preserves
all nine original body maps, with copied compiler JAR hashes matching staging.
No completion inputs changed after freeze. Root-level 375-test evidence remains
historical for the first candidate. Independent round 2 is next; no approval,
closure or commit is claimed. See [M32 history](milestone-32-source-streams.md) and
[the current handoff](../../specs/032-source-streams-review-handoff.md).


## 2026-11-17 M32 authorized closure

Independent round 2 APPROVED and the user explicitly authorized closure/commit.
Closure verified all 826 candidate paths with no additions/deletions and all 482
approved implementation/build/test/fixture/license hashes unchanged. The only
pre-closure differences were the three known review/status documents; their
approved bytes were reconstructed from the retained patch and their exact deltas
inspected. No unexplained drift remains.

The matching clean offline completion is reused: **543.3663655 s**, exit **0**,
all 27 actionable tasks executed; **377 fresh tests (40 CLI / 228 JVM / 109 checker)**,
zero failures/errors/skips. All previous IDs remain; no suite rerun or implementation
change was necessary. Read-only XML/input/packaged-retention auditing passed again.
The 200 original streams and 115 native descriptors remain preserved. Status/evidence
Markdown is the only closure change; staged inputs must match the approved manifest
`2fb6b1b2d3aff7ba64792e2a04f4625b00bd615f073740e1ce506ee92e273f8b` before commit.
See [closure evidence](milestone-32-source-streams.md#2026-11-17-milestone-closure)
and `build/m32-validation/round2/closure/` for manifests, exact review/status deltas
and staged verification.


## 2026-11-17 M33 first candidate (superseded)

Command from ceylon-fenix, Windows 11 10.0.26200 / Temurin 25.0.4.1+1-LTS /
Gradle 9.2.1, unchanged worker bounds/deadlines:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Wrapper-to-exit **554.8566323 s**, exit **0**, all **27 actionable tasks executed**,
UTC 20:08:52.6039798Z–20:18:07.4664735Z. Fresh CLI40/JVM232/checker109 = **381**,
zero failures/errors/skips. All **377** baseline IDs retained; four new JVM IDs
cover fold oracle, ordinary generic members, effects/retained transport and M32
selection. Existing shared stream fixture/CLI packaging/failure/rejection coverage
was extended; no family, ID or required execution was removed. No deadline,
predecessor gate, flag or exclusion matrix changed.

The 482 frozen inputs matched before/after, manifest SHA-256
`aa84607557074c4916be7e33e7e5ae807e307cc2f666c3f4083de6b38cf289de`.
All 200 original streams and 115 descriptors retain source/packaged provenance.
Complete logs/XML/IDs/counts/manifests live in
`build/m33-validation/initial-candidate/`. This successful result belongs to its
own inputs. Subsequent review of equivalent explicit Callable-value spelling
required a bounded correction to the existing callback structure; that probe and
changed candidate are described in [M33 history](milestone-33-stream-fold.md).
Final inputs require a new freeze and clean completion; this result is not reused.


## 2026-11-17 M33 final candidate

Same clean offline command and environment as the superseded candidate:
Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1, bounded workers and
unchanged deadlines. After the callback-spelling correction, focused Stream13
and three affected GenericReference cases passed sequentially; inputs were then
frozen again. One timed completion was run on the final inputs:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Wrapper-to-exit **542.0012243 s**, exit **0**, all **27 actionable tasks
executed**, UTC 2026-11-17T20:21:49.7209546Z–2026-11-17T20:30:51.7421731Z. Clean regeneration/staging and every
participating test task ran freshly, **57.9987757 s below 600 s**.

| Module | Fresh tests | Failures / errors / skips |
| --- | ---: | --- |
| CLI | 40 | 0 / 0 / 0 |
| JVM | 232 | 0 / 0 / 0 |
| Typechecker | 109 | 0 / 0 / 0 |
| Total | **381** | **0 / 0 / 0** |

All **377** closed-M32 IDs retained, with four JVM fold/generic/effect/selection
IDs added. Existing shared CLI packaging, stream failure/rejection/provenance and
source-map families are extended. This includes functional and explicit Callable
parameter equivalence and alpha-renamed mixed-spelling actuals; stored callable
variance remains rejected. No coverage removed or test task skipped; no exclusion,
predecessor gate, migration flag or deadline increase.

All **482** before/after input hashes and path inventories match, SHA-256
`dd9b797e928fe78bd36abe0a298b000779a25a434a3ec572d20c60bf75103ae8`. All 200 source streams and 115 native descriptors retain source/packaged
provenance. Evidence: `build/m33-validation/` final completion/log/XML/IDs/counts,
input manifests and retention records; the earlier candidate is isolated under
`initial-candidate/`. Supplemental retained classes/JAR/source-map replay uses
the already covered 44-line shared fixture under java.base, without adding a
suite requirement. See [M33 history](milestone-33-stream-fold.md) and
[review handoff](../../specs/033-stream-fold-review-handoff.md).
Independent review round 1 is next; no closure or commit is authorized.


## 2026-11-17 M33 authorized closure

Independent round 1 APPROVED with no findings; the user explicitly authorized
“close and commit.” Closure verified the complete **830-path** approved inventory
including additions/deletions, and all **482** approved implementation hashes.
Only PLAN, M33 history and review handoff had post-candidate review/status changes;
released bytes were reconstructed from the retained patch and matched their
approved hashes before the exact review amendments were inspected. No unexplained
drift or implementation change was present.

Matching clean offline evidence is reused: **542.0012243 s**, exit **0**, all **27
active tasks executed**, **381 fresh tests (40 CLI / 232 JVM / 109 checker)**,
zero failures/errors/skips, all 377 baseline IDs retained. Read-only XML/input/
packaged-resource checks confirm the same evidence; no suite rerun is required.
All 200 original streams and 115 native descriptors remain preserved. The approved
implementation manifest SHA-256 remains
`dd9b797e928fe78bd36abe0a298b000779a25a434a3ec572d20c60bf75103ae8`.
Closure adds only authorized status/evidence Markdown. See
[closure](milestone-33-stream-fold.md#2026-11-17-milestone-closure) and
`build/m33-validation/closure/` for reconstruction, manifests and staged checks.


## 2026-11-18 — M34 frozen implementation candidate

Approved spec 034 adds original filter and bounded lazy comprehensions through
normal compiler paths. Final code/build/fixtures were frozen before this one
completion command from ceylon-fenix:

~~~powershell
$m34Timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$m34Exit = $LASTEXITCODE
$m34Timer.Stop()
~~~

Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1;
JAVA_HOME `C:\Users\tako\.jbang\currentjdk`. Same worker bounds/deadlines,
no parallel suite, raised timeout, coverage exclusion or removed test ID.
Wrapper-to-exit **550.80038 seconds**, exit **0**, UTC
2026-11-18T00:54:54.4927279Z–2026-11-18T01:04:05.3187381Z,
**49.19962 seconds below 600**. All 27 actionable tasks executed; clean regenerated
and compiled parser/tree/compiler output and freshly ran every participating test
task, including real CLI and packaged-program executions.

| Module | Tests | Failures/errors/skips |
| --- | ---: | --- |
| CLI |40|0/0/0|
| JVM |233|0/0/0|
| Typechecker |109|0/0/0|
| Total |**382**|**0/0/0**|

All 381 closed-M33 IDs retained; one added JVM ID:
`StreamCompilerTest.comprehensionAdmissionRejectsUnusedUnsupportedFormsBeforeEmission()`.
Existing shared stream/source-map, dispatch/carrier/capture, exception/infinite,
checker-trust and isolated CLI classes/JAR/transactional families were extended.
No previous behavior family or required real execution was removed. Before/after
inventories and hashes match all 482 production/build/test/fixture/license inputs,
manifest SHA-256 `950a93519a5c1ee033c7649271d1f7b269b3c2e65c44ba35ff9a23cefc70de9d`.

Final focused editing runs passed StreamCompilerTest 14 (36 s),
StreamProtocolTest 2 (5 s), isolated CLI stream family 1 (16 s). An earlier broad
capture/reference/conditional/stream run covered 119 tests with one subsequently
fixed source-map expectation failure; repeated focused attempts and their
corrections are recorded in the M34 history, not claimed as completion.

Evidence in `build/m34-validation/`: timed command/log/completion, module XML
copies/counts, full IDs and delta, before/after input manifests, 200-stream and
115-native audits, packaged-resource equality, retained isolated classes/JAR
replay with exact 132-line output and java.base-only linkage, and original-body
inspection. Supplemental post-completion probes verify malformed/wrongly typed
comprehensions retain frontend errors and expose two admission interpretation
questions for independent review. These probes do not change frozen inputs or
replace the maintained suite. See [M34 history](milestone-34-lazy-filter.md) and
[review handoff](../../specs/034-lazy-filter-review-handoff.md). Completion suite
validation passed; milestone review/closure remain open.


## 2026-11-18 — M34 independent review round 1

Reused matching 550.80038-second clean completion; independently matched all
482 frozen inputs including added/deleted inventories and counted copied XML:
382 tests (40 CLI / 233 JVM / 109 checker), zero failures/errors/skips. No suite
rerun. Six focused compiler probes exposed two P2 admission defects; three
successful control programs and both retained classes/JAR products ran under
java.base, with expected stdout/empty stderr/exit 0. No production/test/fixture
changes during review. Verdict CHANGES REQUIRED; fixes require updated candidate
identity and required fresh clean completion. See the
[M34 round-1 record](milestone-34-lazy-filter.md#2026-11-18-independent-review--round-1-of-3)
and ignored `build/m34-validation/review-round1/` for commands/results.


## 2026-11-18 — M34 round-2 fixes; timing validation OPEN

Required command, frozen inputs, Windows 11/Temurin 25.0.4.1+1-LTS/Gradle 9.2.1 and
worker/deadline/coverage configuration unchanged:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

| Attempt | Wrapper seconds | Exit | Fresh tests | Executed tasks | Timing acceptance |
| --- | ---: | ---: | ---: | ---: | --- |
| Round 2 first |668.4288337|0|382|27|OPEN: exceeds 600|
| Diagnosed identical-input repeat |680.0568117|0|382|27|OPEN: exceeds 600|

Both have40 CLI/233 JVM/109 checker, zero failures/errors/skips, all 381 baseline IDs
plus the same one M34 ID. Focused fixes passed streams14/14(33s),
Callable/GenericCallable/Conditional38/38(78s), isolated CLI1/1(15s). Two erroneous
concrete-reference negatives were replaced with identity/null/composition positives;
protocol-valued and nested yielded stream negatives remain. No coverage removed,
new milestone gates, increased limits or concurrent suites.

The four changed inputs relative to round1 are ScalarLowering, StreamCompilerTest,
shared success.ceylon and expected.txt. All482 before/after paths/hashes match:
`31bc2642f72792a1b1dafe0ce196cd22aa4c2b96e63a3aea906bbeb9da5dfd56`.
No code/build/fixtures changed between attempts. The prior 550.80038-second result
validates the obsolete round-1 inputs only, not the fixes.

Diagnosis before the repeat found widespread unrelated JVM-family slowdown,
identical class dispatch/two-worker topology, about 40% concurrent-worker inflation
and about 8% single-worker tail inflation. Shared stream case cost explained only
~3s. Retry JVM aggregate 781.521s reproduces first 781.974s (round1 was575.082s).
64 host samples show CPU mean 13.28%(max50), normal processor boost 124–138%, and
 >=34GiB free physical memory. Pointed GC totals~1.6s/worker/no full GC and observed
zero E:disk queue/antivirus activity do not identify a stall. Background activity
was observed, but **no definite host cause or safe routine fix was established**.
No third blind retry or compiler-architecture/test-limit change was attempted.

Both measured costs are retained under build/m34-validation/round2/ and
round2-final/, with logs, completion/counts/XML/IDs, identical input inventories,
comparison and host evidence. Retained product replay has156 exact stdout lines
in classes/JAR under java.base, jdeps java.base, and all 200/native115 staged
resource retention checks pass. All six reviewer probes now execute expected
results. Functional fixes are ready for independent round2, with the mandatory
sub-600 completion gap explicit. See [M34 history](milestone-34-lazy-filter.md) and
[handoff](../../specs/034-lazy-filter-review-handoff.md). Milestone remains open.


## 2026-11-18 — M34 independent review round 2

Matched current 834-path candidate and all 482 frozen inputs, including identical
before/after inventories across both round-2 attempts. Independently counted both
copied XML sets: 382 tests (40 CLI / 233 JVM / 109 checker), zero failures/errors/
skips; logs confirm all 27 actionable tasks executed. Measured 668.4288337 and
680.0568117 seconds exceed the mandatory 600-second budget. No review suite rerun.

Both R1 functional findings independently resolved through source inspection,
six exact reproducers and classes/JAR replay (156 exact lines, java.base).
Verdict CHANGES REQUIRED solely for R2-F1 timing validation. Diagnose a concrete
bottleneck/host factor before any further completion; retain coverage/budget and
record fresh matching evidence. See [round-2 review](milestone-34-lazy-filter.md#2026-11-18-independent-review--round-2-of-3).
No production/test/configuration inputs changed during review.


### 2026-11-18 bounded timing follow-up

No additional run or production/test/config edit. Read-only retained-cost analysis
found no safe evidenced routine fix: idealized zero-overhead two-worker scheduling
would imply 598.0078337s / 609.2433117s for the two observed runs, not a demonstrated
sub-600 result. Existing independent-case batching/shared fixtures and required
fresh model/real-process coverage remain. Measured necessary coverage cost stays
668.4288337s / 680.0568117s; R2-F1 and plan remain OPEN. See the M34 history and
build/m34-validation/round2-final/bounded-followup-diagnosis.json. No blind retry,
limit/coverage weakening, approval, closure or commit.


## 2026-11-18 explicit user-requested host-recovery rerun

The user requested one further suite run to check whether host performance had
recovered. No code/build/fixture/config/deadline/coverage changed. On Windows 11
10.0.26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1, from ceylon-fenix:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Wrapper-to-exit **681.1850656 seconds**, exit **0**, UTC
2026-11-18T08:41:06.4855534Z–2026-11-18T08:52:27.7011222Z. New Gradle daemon startup
was included. All **27 actionable tasks executed** and all **382 tests passed**:
40 CLI / 233 JVM / 109 checker, zero failures/errors/skips. All 381 closed-M33 IDs plus
the existing M34 ID remain. Every participating test task ran freshly, including
real CLI and packaged-program executions.

**Timing validation remains OPEN**, 81.1850656s above 600. This is 12.7562319s slower
than the prior same-input 668.4288337s run and 1.1282539s slower than the same-input
680.0568117s repeat. Host recovery to the required timing was not demonstrated.
The older 550.80038s run used obsolete round-1 inputs: comparison only, not valid
completion for these fixes. No causal host explanation or approval is inferred.

All **482 frozen input** paths/hashes match before/after, including added/deleted
checks, SHA-256 31bc2642f72792a1b1dafe0ce196cd22aa4c2b96e63a3aea906bbeb9da5dfd56.
Production inputs remain unchanged from the independently verified round-2
candidate. Fresh staged resources match all 200 original streams and retained
native resource bytes. Evidence is build/m34-validation/host-recovery-rerun/:
environment/java version, command/log/completion, copied XML/counts/IDs/delta,
input inventories, packaged-retention and comparison.json. JVM aggregate 782.070s
is close to prior 781.974/781.521s. One requested run only; no automatic second
run or independent review, closure or commit. R2-F1 and plan remain OPEN.

## 2026-11-18 M34 Astra High bounded performance investigation

User-requested diagnosis, not completion validation. See the [full report](milestone-34-lazy-filter.md#2026-11-18-astra-high-performance-investigation)
for isolation, profiling limitations, historical accounting and the bounded next
experiment. Windows 11, Temurin 25.0.4.1+1, Gradle 9.2.1, Ryzen 5950X; unchanged
512 MiB heaps and two separate JVM test workers. No full suite rerun.

All focused Gradle invocations selected only `:jvm:test`, with `--offline
--no-build-cache --console=plain --info`. The production pair selected
CallableCompilerTest and GenericCallableCompilerTest. The two snapshot runs
also selected CompilerPhaseTest and used ignored `snapshot.init.gradle` with
`-PprobeSnapshot=m33` or `current`. Exact commands/logs/copied XML and scripts
are in `build/m34-validation/performance-investigation/`.

| Focused invocation | Wrapper through exit | Fresh tests | Exit/failures/skips |
| --- | ---: | ---: | --- |
| Normal production pair | 60.4981377s | 28 JVM | 0 / 0 / 0 |
| Reconstructed M33, three families | 88.0395999s | 31 JVM | 0 / 0 / 0 |
| Current M34, same three families | 85.1436837s | 31 JVM | 0 / 0 / 0 |
| Production pair, temporary separate-L3 worker placement | 55.3397564s | 28 JVM | 0 / 0 / 0 |

Each test task executed freshly; staging/compilation were incremental. This is
affected-family diagnostic evidence, with zero maintained coverage change.
The placement control changed only the two transient workers' OS affinity,
retaining their JVM ergonomic counts and all tests. It is not a permanent fix.
Standalone compiler/JUnit JFR probes also passed, after one retained unsupported
scratch-source setup failure; their instrumentation materially increases runtime
and their absolute times must not be compared directly with normal Gradle runs.

Current/M33 code comparisons do not reproduce the historical slowdown. Of the
139.184s increase from M33 to the latest full run, 107.674s is the JVM class span.
The measured dominant cost is unchanged fresh bootstrap analysis; a precise
historical host/runtime cause and stable sub-600 remedy remain unproven. Final
audit matches every frozen 482-path hash and added/deleted inventory. Production,
fixtures, build configuration, deadlines and required full coverage are unchanged.
R2-F1 remains OPEN; no full-completion claim, independent review, closure or commit.

## 2026-11-18 M34 exact-change controls and structural-flow prototype

User-authorized continued Astra High investigation. The [follow-up report](milestone-34-lazy-filter.md#2026-11-18-follow-up-exact-round-1-controls-and-flow-summary-proposal)
records exact first/current stream-test/fixture controls, real CLI execution,
same-JVM alternating performance controls and a bounded implementor handoff.
No production input or maintained coverage/configuration/deadline changed.

On the same Windows/JDK 25/Gradle 9.2.1 machine, the ignored structural-summary
prototype was tested via a classpath overlay:

~~~powershell
.\gradlew.bat :typechecker:test :jvm:test --tests org.eclipse.ceylon.fenix.jvm.CallableCompilerTest --tests org.eclipse.ceylon.fenix.jvm.GenericCallableCompilerTest --tests org.eclipse.ceylon.fenix.jvm.StreamCompilerTest --offline --no-build-cache --console=plain -I build/m34-validation/performance-investigation/followup/all-test-snapshot.init.gradle -PprobeSnapshot=flow-facts
~~~

Wrapper through exit **99.6833987s**, exit **0**, **151 fresh tests**: 109 checker,
42 JVM; zero failures/errors/skips. Both test tasks executed, 14 other tasks
up-to-date. No CLI test was selected by that command; separate exact old/current
real CLI stream cases passed in 14.081255/14.101511s, including classes/JAR and
transactional checks. Four isolated stream-family controls each passed all 14
tests. Fifteen additional baseline/prototype diagnostic comparisons matched.

Evidence in `build/m34-validation/performance-investigation/followup/` includes
commands/logs, copied XML/counts, source hashes, exact patch, counters and timed
controls. AB/BA same-JVM comparison establishes 16.13–19.99% warm wall reduction,
15.25–19.03% CPU reduction, without JFR or affinity changes. Separate-process
timing varied materially and was not used to claim the improvement. Summary
lifetime is one unit's existing flow pass; every declaration is still analyzed
with fresh invocation-owned models. The [handoff](../../specs/034-flow-analysis-performance-handoff.md)
requires actual production implementation, affected validation and a new frozen
clean completion result. Current 482 inputs still match; R2-F1 remains OPEN.


### 2026-11-18 optimized frozen completion — ready for final review

The required clean offline command on the final frozen flow-facts candidate:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

**477.57949 seconds**, exit **0**, UTC 2026-11-18T10:04:16.0926664Z–
2026-11-18T10:12:13.7020143Z; **122.42051 seconds below 600**. All 27 actionable tasks
executed. Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1; unchanged
worker/heap/deadline/coverage policy, no scratch overlay in completion.

| Module | Fresh tests | Failures/errors/skips |
| --- | ---: | --- |
| CLI |40|0/0/0|
| JVM |233|0/0/0|
| Typechecker |111|0/0/0|
| Total |**384**|**0/0/0**|

All 382 previous IDs and coverage remain, including all 381 closed-M33 IDs. Only
`TypecheckerTest.nestedFlowFactsPreserveDeclarationDiagnosticsAcrossUnitsAndChecks()`
and `TypecheckerTest.structuralFlowFactsRejectCrossUnitAndClosedReuse()` are added.
Real CLI/classes/JAR runs execute freshly. All 482 input paths/hashes match before/
after, including added/deleted checks; SHA-256
`099d0867a50409fe886953ef0d1c85f1aaa29bc212f2fb87facdf28dd171048f`.
No code/build/test/fixture input changed during or after completion.

Current elapsed is 203.6055756s below the prior same-M34 681.1850656s recovery run
and 64.4217343s below historical closed-M33 542.0012243s, with three more tests than
M33. Full-run differences include host variation; historical cause remains
unknown. The controlled investigator same-JVM measurements separately establish
the structural-query benefit. No claim that all historical slowdown was caused
by M34 or all observed saving is attributable to this patch.

Evidence in build/m34-validation/flow-facts-validation/: full command/log/completion,
XML/counts/full IDs/delta, before/after inventory, focused 165-test XML, 15-case
exact diagnostic comparison, unchanged recursive-body proof, source/native/
packaged audits and timing comparison. All 200 original streams match HEAD/pinned
upstream and staged bytes; 115 native descriptors retain 110 unchanged/five earlier
adaptations. The imported Java adaptation is documented, not source-body credit.
Source credit remains 46/27/five; no Ceylon/API/native source change.

Supplemental retained product replay has 156 exact stdout lines, empty stderr,
exit 0 as classes and runnable JAR under java.base, jdeps java.base. Its generated
Program.java and source-map.tsv are byte-identical to pre-optimization round2
product. One original filter signature Java line 1948 and producer $producer26 Java line 1638,
original maps 445/477 and Finished-before-payload-before-guard remain verified.
No extra original bodies, Category stub, public runtime ABI or new dependency.

This supplies current-input timing evidence for R2-F1, **pending independent
round 3 verification** of the new optimization and entire accepted M34 scope.
No independent approval, milestone closure or commit is claimed. All earlier
failed-budget runs/investigation/review evidence remain preserved. See the
[final review handoff](../../specs/034-lazy-filter-review-handoff.md).


## 2026-11-18 — M34 independent final review round 3 APPROVED

Independently matched 835 candidate paths and all 482 frozen input hashes and
added/deleted inventories. Reused matching current clean offline completion:
477.57949 seconds, exit 0, 27 tasks executed, 122.42051 seconds below 600.
Independently summed copied XML: 384 passing tests (40 CLI / 233 JVM / 111 checker),
zero failures/errors/skips; all 382 previous IDs retained, two checker tests added.
No full suite rerun. R2-F1 timing gap is resolved; both R1 functional fixes remain
resolved. Structural-flow semantics/lifetime inspection and current-JAR targeted
failure/cache-release probe passed; classes/JAR each replayed 156 exact lines
under java.base. Generated Java/maps match reviewed round 2 byte-for-byte.

Verdict APPROVED, round 3 of 3, no actionable findings. Phase awaiting user closure;
no production/test changes, closure or commit during review. See the
[final review record](milestone-34-lazy-filter.md#2026-11-18-independent-review--round-3-of-3)
and flow-facts-validation/review-round3/ for independent evidence and documented
review-status amendments. All earlier timings remain preserved.


## 2026-11-18 — M34 authorized closure

User authorization “Close and commit M34.” followed independent round-3 APPROVED.
Closure reverified the reviewed 835-path inventory, reconciled only four recorded
review/status Markdown amendments and matched all 482 implementation inputs to
099d0867a50409fe886953ef0d1c85f1aaa29bc212f2fb87facdf28dd171048f, including
added/deleted paths. No code/build/tests/fixtures/license changes. Reused matching
477.57949-second clean offline completion: 384 fresh tests (40 CLI / 233 JVM / 111 checker),
27 executed tasks, exit 0, zero failures/errors/skips; all 382 earlier IDs retained.
No redundant suite rerun. Final reviewed source/native/body and product evidence
remain unchanged. See [closure](milestone-34-lazy-filter.md#2026-11-18-milestone-closure).


## 2026-11-18 — M35 map and length bounds

One timed completion ran from `ceylon-fenix` on Windows 11 10.0.26200,
Temurin 25.0.4.1+1-LTS (`JAVA_HOME=C:\Users\tako\.jbang\currentjdk`) and
Gradle 9.2.1. The worker settings and deadlines were unchanged.

~~~powershell
$mapSuiteTime = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$mapSuiteExit = $LASTEXITCODE
$mapSuiteTime.Stop()
$mapSuiteTime.Elapsed.TotalSeconds
$mapSuiteExit
~~~

Wrapper-to-exit elapsed **577.339236 seconds**, exit 0, all 27 actionable
tasks executed. Headroom to the 600-second limit was 22.660764 seconds.
This invocation took 99.759746 seconds longer than the M34 completion.
That comparison measures the two complete runs and includes host variation.

XML reports showed **384 fresh passing tests**, 40 CLI, 233 JVM and 111
checker, with zero failures/errors/skips. The full test ID sets are identical
to the M34 completion. Existing families now exercise original map and length
bodies, generic projection/dispatch, byte retention, package demand selection,
exact callable results, no-publication failures, effects and exhaustion.
The separately retained staged class/JAR replay each matched 259 lines and
required only `java.base`.

Evidence is in `build/m35-validation/`. `clean-completion.log`,
`completion.json`, `counts.json`, `test-identifiers.json` and
`test-identifier-delta.json` retain the command and results. Fresh reports were
copied from `cli`, `jvm` and `typechecker` build/test-results/test directories
under each module's `test-results/` subdirectory. All 482 frozen inputs matched
before and after, SHA-256
`7c12f350c5e88c67528024c56ba960f4d0606de26e6867a654ce95f12df1d610`.
[Milestone validation](milestone-35-stream-map.md#2026-11-18-frozen-completion-and-review-candidate)


## 2026-11-18 — M35 round 1 fixes and round 2 completion

One fresh timed `.\gradlew.bat clean check :cli:prepareCompiler --offline
--no-build-cache --console=plain` ran from `ceylon-fenix` on the same Windows
11 and Temurin 25.0.4.1+1-LTS host with Gradle 9.2.1. The wrapper stopwatch
recorded **576.2206576 seconds** through exit 0. All 27 actionable tasks
executed, and the run remained 23.7793424 seconds below the limit.

The CLI, JVM and checker reports show 40, 233 and 111 tests respectively,
**384 fresh passes**, zero failures/errors/skips, and all round-1 test IDs
retained. This run adds exact versus widened `let`, required inline
String?/Item? projection callbacks in direct and retained calls, and exact
stored-callback and input checks to existing test families. Both staged
class-directory and executable-JAR runs matched 272 stdout lines under
`java.base`, with empty stderr. `jdeps` reported `java.base`.

The command, wrapper log, before/after input manifests, XML, counts and test
ID delta are in `build/m35-validation-round2/`, with focused and staged
replay evidence alongside them. The same 482 paths matched before and after
the clean command, with input manifest SHA-256
`5bd7d998fd765bfeea68645e6de0ce967a17afce227080db1d33efdfee5abb0b`.
[Round 2 milestone validation](milestone-35-stream-map.md#2026-11-18-round-2-candidate-validation)

## 2026-11-18 — M35 authorized closure

After independent round-2 APPROVED and user authorization, closure verified
the reviewed 839-path inventory, reconciled four review-status Markdown edits
and matched all 482 frozen inputs. Reused the clean offline completion of
384 fresh tests in 576.2206576 seconds, exit 0, with 27 tasks executed and zero
failures, errors or skips. Both 272-line class and JAR results remain valid for
these inputs. [Milestone closure](milestone-35-stream-map.md#2026-11-18-milestone-closure)

## 2026-11-18 — M36 element access and search

The initial frozen run took 417.8461649 seconds and exited 1 with three
JVM regressions. A shared return conversion reached ordinary expression
bodies. The corrected conversion applies physical-slot adaptation only
when the checked and physical result carriers differ. [First run and correction](milestone-36-stream-element-access.md#first-frozen-run-and-return-conversion-correction)

The corrected candidate passed `.\gradlew.bat test --rerun --offline
--no-build-cache --console=plain` from `ceylon-fenix` on Windows 11
10.0.26200 and Temurin 25.0.4.1+1-LTS with Gradle 9.2.1. The wrapper
stopwatch recorded **466.5485706 seconds** through exit 0, with
133.4514294 seconds of headroom. The CLI, JVM and checker tasks executed
40, 233 and 111 tests respectively, totaling **384 fresh passes** with
zero failures, errors or skips. The test ID sets match the closed M35 run.

Existing stream tests add the five original operations, optional scalar
results, exact direct and retained dispatch, null eligibility in search,
traversal effects, demand selection and independent rejection cases. Numerical
rejection coverage now uses two checked heterogeneous unions where optional
Float and Byte have become executable. Both staged class-directory and JAR
runs matched the 409-line oracle under `java.base` with empty stderr.

`build/m36-validation-round1/` retains the timed log and XML for each module,
the staged product reports, 482-path input manifests and test ID delta.
The before and after manifests match, SHA-256
`ecc1987808b334320b7c1c646b654f844df29158a9b056bb94cdefe740885243`.
[Frozen validation](milestone-36-stream-element-access.md#2026-11-18-frozen-completion-and-review-handoff)

## 2026-11-18 — M36 authorized closure

The user authorized closure and commit after independent round-2 approval.
Closure verified the 841 reviewed paths and all 482 frozen inputs, reconciled
the two approval-status amendments and reused the matching offline run of
384 fresh tests in 466.5485706 seconds. The class-directory and executable JAR
each matched the 409-line oracle under `java.base`.
[Milestone closure](milestone-36-stream-element-access.md#2026-11-18-milestone-closure)

## 2026-11-18 — M37 stream coalescing

The first frozen `.\gradlew.bat test --rerun --offline --no-build-cache
--console=plain` run from `ceylon-fenix` on Windows 11 10.0.26200,
Temurin 25.0.4.1+1-LTS and Gradle 9.2.1 exited 0 in **604.8605217
seconds**. CLI, JVM and checker reported 40, 233 and 111 passes
respectively, with zero failures, errors or skips and all 384 M36 test IDs
retained. This run exceeded the 600-second limit by 4.8605217 seconds.
The 482 frozen inputs match before and after, manifest SHA-256
`6764b8a77d3fd81bc6821e1be0ada678a172a5f5eec2677262b0be50c461219c`.

The existing stream tests add original getter selection and dispatch,
nullable scalar streams, retained exact map/fold/search/access, guard
and pull effects, and separate frontend and backend rejections. The
relocated distribution runs both the six-line spec program and the
498-line shared fixture as classes and executable JARs under `java.base`.
All outputs matched, all launches exited 0 and stderr was empty.

`build/m37-validation/` retains the wrapper log, XML, provenance, product
replay, manifest and timing investigation. The largest time increases
occurred in unchanged JVM classes. A twenty-check A/B probe found no new
checker overhead and varied by seven seconds between identical baseline
samples. A repeat began with matching frozen inputs and no other Gradle
test workers running. [Milestone evidence](milestone-37-stream-coalesced.md#2026-11-18-first-frozen-timing-and-staged-execution)

The repeat of the same command on identical inputs passed in
**586.0007341 seconds**, exit 0, with 13.9992659 seconds of headroom.
All three test tasks executed freshly and reported the same 384 passes
and test ID set. The frozen path and hash comparison matched before and
after the repeat. Reports and completion evidence are in
`build/m37-validation-repeat/`. The matching staged distribution's product
replay and 200-source and 115-native-descriptor provenance proof remain
in `build/m37-validation/`.
[Review handoff](milestone-37-stream-coalesced.md#2026-11-18-repeat-validation-and-independent-review-handoff)

## 2026-11-18 — M37 round-1 fix

The same offline wrapper command on the revised frozen candidate exited 0
in **584.5860923 seconds** on Windows 11 10.0.26200 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1. CLI, JVM and checker reported 40, 233
and 111 fresh passes, with zero failures, errors or skips. All 384 test IDs
are retained. Coverage adds an isolated, located `Object.string` rejection
with exit 1 and absent output in the existing CLI source-failure test.
Both public and shared programs matched their complete class-directory and
JAR output under `java.base`.

All 482 frozen inputs match before and after, manifest SHA-256
`3fe58fe8b3bdc281ae42de2045efb3cb5d89dd221ea68042bcfb22d8f56b6109`.
`build/m37-validation-round2/` contains the completion log, timing, XML,
input delta, staging and launcher reports. [Round-2 handoff](milestone-37-stream-coalesced.md#2026-11-18-round-2-candidate-validation)

## 2026-11-18 — M37 authorized closure

After independent round-2 approval and user authorization, closure verified
the 843-path reviewed inventory and all 482 frozen inputs. It reconciled the
three approval-status edits and reused the matching 384 fresh passes in
584.5860923 seconds. The public and shared class-directory and executable JAR
results remain valid for the committed inputs.
[Milestone closure](milestone-37-stream-coalesced.md#2026-11-18-milestone-closure)


## 2026-11-18 M38 heterogeneous unions and original reduction

From the project root on Windows 11 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
~~~

The corrected candidate's wrapper exited 0 in **600.281172 seconds**.
All 384 tests ran freshly: 40 CLI, 233 JVM and 111 checker, with zero
failures, errors or skips. Test IDs match M37. The existing stream tests
now cover checked union admission and narrowing, exact retained and
virtual reduction, real null payloads, abrupt callback completion, and
class-directory and JAR launches. This run exceeds the strict 600-second
budget by 0.281172 seconds. Timing remains open.

The first attempt exited 1 in 530.3141319 seconds on one stale rejection
batch. Its two declarations now check unsupported three-case unions while
preserving the previous per-source diagnostic and no-publication assertions.
The focused test passed before the corrected freeze.

The corrected manifest contains 482 inputs and matches before and after,
SHA-256 `1aa5e1d574fb75a2538fc563fb6c623ff08b6829a228160363c43a9d6dbd45fe`.
The wrapper log, fresh XML, class timing comparison, and isolated staged
class-directory and JAR results are in `build/m38-validation/`.
[M38 validation](milestone-38-heterogeneous-reduce.md#2026-11-18-frozen-validation-and-independent-review-handoff)


## 2026-11-18 M38 round-2 Boolean and nullable callback fixes

The existing stream cases cover the round-1 findings. The shared fixture adds
positive and negated Boolean and null guards, the mixed Boolean-literal
conditional and both nullable inline reducer forms. Rejection cases preserve
exact callback input checking and the declared Boolean singleton restriction.

From the project root on Windows 11 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
~~~

The wrapper exited 0 in **608.7832379 seconds**. All 384 tests ran freshly,
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or skips.
The test inventory matches round 1. The run exceeded the strict under-600-second requirement by 8.7832379 seconds. Timing remains open.

All 482 input hashes match before and after, SHA-256 of the manifest
`ac32fc93173aa3e8c60ebcf207c8ff87ccf8a08978c8aa5a3e02c26e6630e816`. The XML, log and class-directory and JAR results are in
`build/m38-validation-round2/`.
[M38 round-2 evidence](milestone-38-heterogeneous-reduce.md#2026-11-18-round-2-validation-and-handoff)


## 2026-11-18 M38 round-3 nested Boolean conditional fix

From the project root on Windows 11 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
~~~

The wrapper exited 0 in **614.018896 seconds**. All 384 tests ran freshly,
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or skips.
The integrated stream fixture now exercises a nested singleton Boolean
branch in a heterogeneous conditional. Test IDs match round 2. The run exceeded the strict under-600-second requirement by 14.018896 seconds. Timing remains open.

All 482 frozen hashes match before and after, manifest SHA-256
`9a37c1c7300c8a546086d258e41c94b08d33adfefef14a6034ba556e892fc24e`. The wrapper log, module XML, timing comparison and isolated
staged executable results are under `build/m38-validation-round3/`.
[M38 round-3 evidence](milestone-38-heterogeneous-reduce.md#2026-11-18-round-3-validation-and-handoff)


## 2026-11-18 M38 round-4 conditional composition

From the project root on Windows 11 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
~~~

The wrapper exited 0 in **608.2303175 seconds**. All 384 tests ran freshly,
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or skips.
The existing stream tests cover already-lowered unions, a nullable Boolean
intermediate, nested branches on both paths, and a composed third non-null
case rejection. Test IDs match round 3. The run exceeded the strict under-600-second requirement by 8.2303175 seconds. Timing remains open.

The 482 frozen hashes match before and after. Manifest SHA-256
`6cb3c5918f24f51ff351eb882c1c50dc371b1a91c58a0e22ff77f0d9fd4aba51`. The wrapper log, module XML, timing comparison and isolated
staged executable results are under `build/m38-validation-round4/`.
[M38 round-4 evidence](milestone-38-heterogeneous-reduce.md#2026-11-18-round-4-validation-and-handoff)


## 2026-11-19 M38 canonical parallel validation

The maintained incremental command now allows independent project test
tasks to overlap within two global Gradle workers. The existing per-task
fork settings, JUnit threading policy, clean command and strict
under-600-second limit stay in effect.

From the project root on Windows 11 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **521.3959648 seconds**. All 384 tests ran freshly,
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or skips.
The test inventory and coverage are identical to round 4, including the
real CLI and packaged-program cases. The result meets the strict under-600-second requirement by 78.6040352 seconds.

The 482 reviewed code, build and fixture inputs match before and after,
manifest SHA-256 `6cb3c5918f24f51ff351eb882c1c50dc371b1a91c58a0e22ff77f0d9fd4aba51`. The staged distribution hashes also
match round 4. The log, module XML copies, exact inventories and overlap
analysis are under `build/m38-validation-parallel/`.
[M38 timing evidence](milestone-38-heterogeneous-reduce.md#2026-11-19-m38-canonical-parallel-validation)

## 2026-11-19 M39 listed stream defaults

From the project root on Windows 11 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The initial candidate passed 384 fresh tests in 521.6829445 seconds. The
follow-up probes exposed an omission for positional literals returning an
exact map or replacement actual's opaque result. The final candidate includes
that case in the shared fixture and passed the same command in
**507.2171305 seconds** with exit 0. All 384 tests ran freshly, with 40 CLI,
233 JVM and 111 checker passes and zero failures, errors or skips. The test
IDs match M38. Existing cases now cover listed evaluation and cursor
independence, replacement and projection dispatch, normalized two-case
transport, null and Finished, abrupt completion and unsupported wide results.
The final run was 92.7828695 seconds under the 600-second limit.

All 482 frozen code, build and fixture inputs matched before and after.
Manifest SHA-256
`5688a46d8694a15ba01b412bc16b4382299896447bbca0bc46b9ea9a6b664088`.
The wrapper log, module XML, exact test inventory and isolated class-directory
and JAR results are under `build/m39-validation/`.
[M39 validation evidence](milestone-39-listed-stream-defaults.md#2026-11-19-frozen-validation-and-review-handoff)

## 2026-11-19 M39 independent review fixes

From the project root on Windows 11 10.0.26200 amd64, Temurin
25.0.4.1+1-LTS and Gradle 9.2.1:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **507.8885135 seconds**. All 384 tests ran freshly
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or
skips. The test IDs match the previous candidate. The existing stream
tests now cover exact Null callbacks, effectful Null widening, expression
and shortcut union getter refinements, and inherited `last` dispatch.
The final run was 92.1114865 seconds under the 600-second limit.

All 482 code, build and fixture inputs matched before and after. Manifest
SHA-256 `6051c325989ecbdcbcae6ec6af8e785439180be1bbe946ecf4cb167577ba5d51`.
The wrapper log, XML, test IDs, manifests and isolated class-directory and
JAR results are under `build/m39-review-fixes/`.
[M39 review-fix evidence](milestone-39-listed-stream-defaults.md#2026-11-19-fixes-after-independent-review)

## 2026-11-19 M39 second review fixes

From the project root on Windows 11 10.0.26200 amd64, Temurin
25.0.4.1+1-LTS and Gradle 9.2.1:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **508.1377682 seconds**. All 384 tests ran freshly,
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or
skips. The test IDs match the previous candidate. Stream coverage now
includes virtual Null-only map, any and fold through direct and retained
calls and one-time eager and constructor-backed initialization of an
exact heterogeneous `first` property. The final run was 91.8622318 seconds
under the 600-second limit.

All 482 code, build and fixture inputs matched before and after. Manifest
SHA-256 `89c06513f8f7b528e3de8764d8a1bb9c54baebdaff3233c716540114a94ac11f`.
The wrapper log, XML, test IDs, manifests and isolated packaging results
are under `build/m39-round3/`.
[M39 second review-fix evidence](milestone-39-listed-stream-defaults.md#2026-11-19-second-review-fixes)

## 2026-11-19 M39 fourth candidate

From the project root on Windows 11 10.0.26200 amd64, Temurin
25.0.4.1+1-LTS and Gradle 9.2.1:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **520.8596117 seconds**. All 384 tests ran freshly
with 40 CLI, 233 JVM and 111 checker passes and zero failures, errors or
skips. The test IDs match the previous candidate. Stream coverage now
includes direct and retained calls through exact nullable-text map and
replacement actuals, covering null and present payloads and heterogeneous
fallback transport. The run was 79.1403883 seconds under the 600-second limit.

All 482 code, build and fixture inputs matched before and after. Manifest
SHA-256 `0d36a427460ad9cc2f7651a7c3015fc7c69a768ec9f77b3562540975ec416f5d`.
The wrapper log, XML, test inventory, manifests and isolated class-directory
and JAR results are under `build/m39-round4/`.
[M39 fourth-candidate evidence](milestone-39-listed-stream-defaults.md#2026-11-19-fourth-candidate-and-nullable-text-fixes)

## 2026-11-19 M40 first clean offline run

From the project root on Windows 11 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, the PowerShell stopwatch timed this
wrapper invocation through exit.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

The wrapper exited 0 in **600.8929938 seconds**, 0.8929938 seconds over the
limit. All 27 actionable tasks executed. Fresh XML reported **387 passing
tests**, with 41 CLI, 234 JVM, 112 checker and zero failures, errors or
skips. The three added tests cover relocated mixed-source JAR construction
and isolated Java execution, rejection of missing or mismatched Java inputs,
and verification of the library-only Ceylon source pins. All previous test
identifiers remain.

Timing diagnosis found 3.652 seconds for the new CLI test, 0.006 for the
Java-input rejection and 0.319 for the checker pin rejection. Existing tests
made up the bulk of elapsed time. The JVM case-time sum was 718.94 seconds
across two workers, compared with 641.34 in M35's prior clean run and 617.25
in M39's overlapping test command. CLI and checker sums were 152.46 and
62.78 seconds, below their M39 totals of 158.17 and 78.05 seconds. No tests
timed out, and the project drive reported healthy. A retry uses the same
command and candidate with the existing worker and deadline settings.

The 494 build, code and fixture inputs matched before and after, manifest
SHA-256 `349d12ea463479838586387ef0f314b4a21ae0b3fbc60d9fcf6f24f5e1a54c3f`.
The command, wrapper log, reports, test delta, timing comparisons and
isolated product evidence are under `build/m40/`.
[Milestone evidence](milestone-40-mixed-language-library.md)

## 2026-11-19 M40 clean offline retry

From the project root on Windows 11 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, the PowerShell stopwatch timed the same
command through exit.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

The wrapper exited 0 in **599.411425 seconds**. All 27 actionable tasks
executed. The run was 0.588575 seconds below the limit. CLI, JVM and checker
reports contain 41, 234 and 112 passing tests respectively, **387 fresh
passes** with zero failures, errors or skips. The test inventory and coverage
match the first attempt. Both runs' before and after manifests match, with
494 inputs and SHA-256
`349d12ea463479838586387ef0f314b4a21ae0b3fbc60d9fcf6f24f5e1a54c3f`.
The retry command, duration, wrapper log, test IDs and XML reports are in
`build/m40/retry/`. [M40 candidate](milestone-40-mixed-language-library.md#2026-11-19-in-budget-clean-retry)

## 2026-11-19 M41 offline completion

From the project root on Windows 11 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, the PowerShell stopwatch timed this command
through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **496.6562928 seconds**, 103.3437072 seconds below
the limit. The three test tasks executed freshly. The 42 CLI, 234 JVM and
112 checker tests give **388 passes**, with zero failures, errors or skips.
One 14.961-second CLI test adds coverage for relocated runtime construction,
external class-directory and JAR consumers, two application class loaders
with a shared library parent, embedded fallback, preserved numeric staging,
and source and dependency input rejection. No M40 test identifiers were
removed.

The 496 build, code and fixture inputs matched before and after, manifest
SHA-256 `f129f3bd5438f054f2738ad6323a87ca8d7b2d78030c0cc4ba79578057f35597`.
The wrapper log, timing, test XML, test identifiers, before/after manifests
and relocated replay are under `build/m41/`.
[M41 candidate](milestone-41-linked-language-library.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M42 offline completion

From the project root on Windows 11 Pro 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, the PowerShell stopwatch timed this command
through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **501.6692615 seconds**, 98.3307385 seconds below
the limit. All three test tasks executed freshly with 43 CLI, 235 JVM and
112 checker passes, for **390 tests** with zero failures, errors or skips.
The 3.723-second CLI test adds coverage for expanded slice construction and
isolated Java execution. The 0.018-second JVM test adds rejection of missing
or changed boxed-owner sources and verifies that the builder preserves an
existing destination. No M41 test IDs were removed.

All 497 build, code and fixture inputs matched before and after, manifest
SHA-256 `421e29da0d273452eddc3abcce7ad31f121ff486882ea9c86cc3aa994dc83512`.
The wrapper log, timing, before and after manifests, copied XML, test IDs and
relocated build and execution are under `build/m42/`.
[M42 candidate](milestone-42-boxed-integer.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M43 offline completion

From the project root on Windows 11 Pro 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, the PowerShell stopwatch timed this command
through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **501.8494347 seconds**, 98.1505653 seconds below
the limit. All three test tasks executed freshly with 45 CLI, 235 JVM and
112 checker passes, for **392 tests** with zero failures, errors or skips.
The 8.030-second CLI test covers class-directory and JAR execution with
the boxed slice, mixed numeric helpers, once-only evaluation and stream
behavior. The 12.027-second CLI test covers tampered or incomplete inputs,
mixed inventories, binary collisions and unsupported argument types.
Existing CLI coverage adds embedded Integer exponentiation and retains the
old runtime's source-error coverage. No M42 test IDs were removed.

All 498 build, code and fixture inputs matched before and after, manifest
SHA-256 `316f2ff020f6e1f6d43a6eb3a689adcb3443a28f9eb5146ecba91df20524ace5`.
The wrapper log, timing, before and after manifests, copied XML, test IDs
and relocated product evidence are under `build/m43/`.
[M43 candidate](milestone-43-linked-boxed-integer.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M44 offline completion

From the project root on Windows 11 Pro 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, the PowerShell stopwatch timed this
command through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The corrected candidate exited 0 in **411.9697503 seconds**, 188.0302497
seconds below the limit. All three test tasks executed freshly with 45
CLI, 235 JVM and 113 checker passes, for **393 tests** with zero failures,
errors or skips. The new checker test took 0.955 seconds and inspects
`Absent` in listed producer results and exact callable signatures. No
M43 test IDs were removed.

Existing JVM and CLI cases now exercise nonempty producer identity,
lazy traversal and failure order, null payloads, callable transport,
same-element widening, independent unsupported uses and linked
Finished identity from class directories and JARs. The original
`Iterable.first` and `Iterable.reduce` cases remain active. The
nonempty receiver execution cases for those bodies follow in M45 and M46.

All 498 build, code and fixture inputs matched before and after, manifest
SHA-256 `3240aa2578a87e8ab02ff8bed1eb79003c56655b26b8988ab369ed39f30e7186`.
The wrapper log, timing, before and after manifests, copied XML, counts
and test IDs are under `build/m44/`. Reports are also in each module's
`build/test-results/test/` and `build/reports/tests/test/`.
[M44 candidate](milestone-44-nonempty-stream-transport.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M44 round-1 fix offline completion

From the project root on Windows 11 Pro 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, the PowerShell stopwatch timed this
command through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **535.4886641 seconds**, 64.5113359 seconds below
the limit. All three test tasks executed freshly with 45 CLI, 236 JVM
and 113 checker passes, for **394 tests** with zero failures, errors or
skips. The new 2.973-second JVM test exercises nonempty stream variance
through nested and substituted argument views. Existing JVM and CLI
execution tests now also cover exact nested transport. No test identifiers
were removed. The first two worker slots went to the JVM suite, and the
CLI worker started about 339 seconds after the wrapper.

All 498 build, code and fixture inputs matched before and after, manifest
SHA-256 `fdcff85310c5d3385fe85abb5a30ef81c8a3459bf519e7c33b229a745821d224`.
The wrapper log, timing, before and after manifests, copied XML, counts
and test IDs are under `build/m44/round1-fix/`. Module reports are in
`build/test-results/test/` and `build/reports/tests/test/`.
[M44 fix](milestone-44-nonempty-stream-transport.md#2026-11-19-independent-review-round-1-and-fix)

## 2026-11-19 M45 offline completion

From the project root on Windows 11 Pro 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, the PowerShell stopwatch timed this
command through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **508.2673104 seconds**, 91.7326896 seconds below the
limit. All three test tasks executed freshly with 45 CLI, 236 JVM and
114 checker passes, for **395 tests** with zero failures, errors or skips.
The sole new test identifier inspects the checked original first result
on source, inherited, widened and nullable views. No identifiers were
removed. The expanded JVM and CLI fixtures check exact and virtual first,
source-producer absence assertions after widening, derived map and null
replacement, nullable payloads and linked versus embedded assertion
ownership. The original first and reduce bodies already counted as reused.

All 498 build, code and fixture inputs matched before and after. Manifest
SHA-256 `4f04a7b21077988f819777a31efec531129d9ecab65e0a088312087ee52a5936`.
The wrapper log, timing, before and after manifests, copied XML, counts
and test identifiers are under `build/m45/`. Gradle's module reports are
under each module's `build/test-results/test/` and `build/reports/tests/test/`.
[M45 candidate](milestone-45-nonempty-stream-first.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M46 offline completion

From the project root on Windows 11 Pro 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, the PowerShell stopwatch timed this
command through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **512.0778033 seconds**, 87.9221967 seconds below
the limit. All three test tasks executed freshly with 45 CLI, 236 JVM and
115 checker passes, for **396 tests** with zero failures, errors or skips.
The new 1.655-second checker test verifies the substituted result and
callback on nonempty, widened and nullable receivers. No test identifiers
were removed. Existing JVM and CLI fixtures now exercise exact direct and
retained `reduce`, virtual dispatch, reduction order, singleton and null
payloads, malformed producer assertions and linked runtime ownership.
The original reduction body already counted as reused.

All 498 build, code and fixture inputs matched before and after. Manifest
SHA-256 `12e7d562d016f226e3cc1170ecbb40825a6c1b9019be93d20954c97d52a11e88`.
The wrapper log, timing, manifests, copied XML, counts and test identifiers
are under `build/m46/`. Module reports are under each module's
`build/test-results/test/` and `build/reports/tests/test/`.
[M46 candidate](milestone-46-nonempty-stream-reduce.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M47 offline completion

From the project root on Windows 11 Pro 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, the PowerShell stopwatch timed this
command through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **552.7051654 seconds**, 47.2948346 seconds below
the limit. The three test tasks executed freshly with 45 CLI, 236 JVM
and 116 checker passes for **397 tests** with zero failures, errors or
skips. One new test checks the applied constructor parameter and exact
Array result. Existing tests now cover Array header integrity, exact
and inferred construction, eager traversal and failure trace, nullable
payloads, reference identity, repeat traversal, class-directory and JAR
execution, linked Finished identity and unpublished rejection. The test
identifier comparison found no removals.

All 499 code, build and fixture inputs matched before and after. Manifest
SHA-256 `70838e8ac24a27cf4523579e6cde944fd8a30650e64c5e5a28b851702c23196e`.
The wrapper log, duration, input manifests, saved XML and coverage
comparison are under `build/m47/`. Module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
[M47 candidate](milestone-47-array-materialization.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M48 offline completion

From the project root on Windows 11 Pro 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, the PowerShell stopwatch timed this
command through exit for both attempts.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The first wrapper exited 1 in 527.3218735 seconds. It ran 45 CLI, 236 JVM
and 117 checker tests. One JVM test exposed a missing source location in
the unsupported comparator syntax batch. The manifest, wrapper output
and XML are under `build/m48/pre-diagnostic-fix/`.
[Diagnostic and fix](milestone-48-sequence-owners.md#2026-11-19-diagnostic-regression)

The corrected wrapper exited 0 in **441.2529978 seconds**, 158.7470022
seconds below the limit. All three test tasks ran freshly with 45 CLI,
236 JVM and 117 checker passes for **398 tests**. No test failed, errored
or was skipped. Coverage adds one checker test for the verified concrete
owners and checked sequence result. Existing tests cover eager native copy,
empty and nonempty identity, nullable and reverse iteration behavior,
original widened dispatch through existing transports, linked Finished
identity and pinned-resource rejection. No test identifiers were removed.

All 500 frozen code, build and fixture inputs matched before and after.
Manifest SHA-256 `cd5f9b24f62a6261b953e8f397cc3f8e7e03a2ee8188abbd799cc2e08ce28847`.
The wrapper log, duration, input manifests, saved XML and coverage comparison
are under `build/m48/`. Module reports are under `build/test-results/test/`
and `build/reports/tests/test/` in each module.
[M48 candidate](milestone-48-sequence-owners.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M49 offline completion

From the project root on Windows 11 Pro 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, the PowerShell stopwatch timed this
command through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **430.2030595 seconds**, 169.7969405 seconds below
the limit. All three test tasks executed freshly with 45 CLI, 236 JVM
and 118 checker passes for **399 tests**. No test failed, errored or was
skipped. The new checker case exercises the applied result shape and
selected declaration on exact, widened and nullable receivers. Existing
JVM and CLI cases cover eager replay, malformed absence, callback capture,
virtual and forwarded dispatch, class directories and JARs, linked
assertion ownership and sequence type rejection. No test identifiers
were removed.

All 500 frozen code, build and fixture inputs matched before and after.
Manifest SHA-256 `341c343bb402ce73a85e5316de25748f21d5f5fb315fd7f158ba1387732ad617`.
The wrapper log, duration, input manifests, saved XML and coverage comparison
are under `build/m49/`. Module reports are under `build/test-results/test/`
and `build/reports/tests/test/` in each module.
[M49 candidate](milestone-49-iterable-sequence.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M50 offline completion

From the project root on Windows 11 Pro 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, the PowerShell stopwatch timed this
command through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **525.8789254 seconds**, 74.1210746 seconds below
the limit. All three test tasks ran freshly and passed **401 tests**,
with 45 CLI, 237 JVM and 119 checker passes. No test failed, errored
or was skipped. The new checker case covers full-width integer literal
refinement, fixed tuple and nonempty first-element precision and trusted
List method identity. The new JVM case covers decimal and hexadecimal
literal overflow. Existing JVM and CLI cases now cover both lookup
targets, source locations, evaluation order, lazy Integer fallback,
nullable and reference elements, and located diagnostic and publication
behavior. No test identifiers were removed.

All 500 frozen code, build and fixture inputs matched before and after.
Manifest SHA-256 `8825d2a2679d77b4833cd458044a0e4fc49b1d7e3b5e0b1b9de5ed2551160d49`.
The wrapper log, duration, input manifests, saved XML and coverage comparison
are under `build/m50/`. Module reports are under `build/test-results/test/`
and `build/reports/tests/test/` in each module.
[M50 candidate](milestone-50-indexed-sequences.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M51 offline completion

From the project root on Windows 11 Pro 10.0.26200 amd64 with Temurin
25.0.4.1+1-LTS and Gradle 9.2.1, a PowerShell stopwatch timed the wrapper
through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **560.8523097 seconds**, 39.1476903 seconds below
the limit. All three test tasks ran freshly and passed **403 tests**,
with 45 CLI, 238 JVM and 120 checker passes. No tests failed, errored or
were skipped. The added checker case verifies applied nullable and exact
Empty results. The added JVM case verifies the approved select-only
example, transitive virtual calls, nullability forwarding and original
source locations. Existing cases now cover eager effects, replay,
nullable and reference results, canonical Empty ownership, source
refinements, exception propagation and rejection boundaries. No test
identifiers were removed.

All 500 frozen code, build and fixture inputs matched before and after.
Manifest SHA-256 `4be289a22d6cf66b6fc1f100945f321f11197a01178547f0f979840d50b5e78b`.
The wrapper log, timing, input manifests, copied XML and test identifier
delta are under `build/m51/`. Module results are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
[M51 candidate](milestone-51-eager-selection.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M51 round 2 offline completion

On Windows 11 Pro 10.0.26200 amd64, with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through
exit after the round 1 correction.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **536.2408126 seconds**, 63.7591874 seconds below
the limit. The three test tasks ran freshly and passed **403 tests**,
with 45 CLI, 238 JVM and 120 checker passes and zero failures, errors or
skips. Existing test identifiers now cover exact Empty calls with
explicit Nothing predicates in direct and retained form and two
unsupported Nothing parameter cases. No identifiers changed from
round 1.

Both 500-input manifests match SHA-256
`847d324d1541d5f5014c056d6af7c24d8d9088cef7c5fcd4abb3293145565eda`.
The wrapper log, stopwatch record, before and after manifests, four-path
input delta, test XML and coverage comparison are in `build/m51/round-2/`.
Module results are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[Round 2 candidate](milestone-51-eager-selection.md#2026-11-19-round-2-completion)

## 2026-11-19 M52 offline completion

On Windows 11 Pro 10.0.26200 amd64, with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **462.6483766 seconds**, 137.3516234 seconds
below the limit. The three test tasks ran freshly and passed **405
tests** with 45 CLI, 239 JVM and 121 checker passes and zero failures,
errors or skips. The new checker case covers tuple suffix refinement
and checked slot identities. The new JVM case covers located
checker and lowering diagnostics and publication boundaries. Existing
tests now cover original slice and getter source locations, receiver
identity, canonical Empty, backing storage, nullability, evaluation
order, retained calls and class-directory and JAR launches with embedded
and separately linked ownership. No test identifiers were removed.

Both 500-input manifests match SHA-256
`243046a9a7e3290b05150f5b10b8c6084caf9900d99af3f825a25c7caa3b9626`.
The wrapper log, stopwatch record, before and after manifests, copied
XML and test identifier delta are under `build/m52/`. Module reports
are under `build/test-results/test/` and `build/reports/tests/test/`
in each module.
[M52 candidate](milestone-52-one-ended-slices.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M52 round 2 offline completion

On Windows 11 Pro 10.0.26200 amd64, with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **464.2203472 seconds**, 135.7796528 seconds
below the limit. All three test tasks executed freshly and passed **405
tests** with 45 CLI, 239 JVM and 121 checker passes and zero failures,
errors or skips. Existing tests now cover direct and retained method
calls on an explicit `Sequence|Empty` receiver, transport of inferred
slice results through replay, indexing and immutable capture, and
diagnostics for unrelated List arguments. Test identifiers are unchanged
from round 1.

Both 500-input manifests match SHA-256
`0f8602d14f1bb44afcc4aaa9c8362725a43908c722df4cd2d748412ca685ad2f`.
The wrapper log, stopwatch record, before and after manifests, six-path
input delta from round 1, copied XML and test identifier comparison are
under `build/m52/round-2/`. Module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
[M52 round 2 candidate](milestone-52-one-ended-slices.md#2026-11-19-round-2-completion)

## 2026-11-19 M53 offline completion

On Windows 11 Pro 10.0.26200 amd64, with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **458.4409774 seconds**, 141.5590226 seconds
below the limit. The three tasks ran freshly and passed **406 tests**
with 45 CLI, 239 JVM and 122 checker passes and zero failures, errors
or skips. The new checker test verifies the checked span result types,
two backing ranges and original virtual member identities. Existing
JVM and CLI cases now cover clipping and reversal at signed extremes,
full-span copy identity, canonical Empty, nullable payload and
reference identity, retained argument order, explicit union method
transport, and diagnostics before publication. The test identifier
comparison found one addition and no removals.

Both 500-input manifests match SHA-256
`b05d25d996bc5dd0de371734d2f01cd57673c8635c2193537d6dec62195accb8`.
The wrapper log, stopwatch record, before and after manifests, ten-path
input delta, copied XML and test identifier comparison are under
`build/m53/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M53 candidate](milestone-53-inclusive-spans.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M54 offline completion

On Windows 11 Pro 10.0.26200 amd64, with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **471.1292904 seconds**, 128.8707096 seconds
below the limit. The three tasks ran freshly and passed **408 tests**
with 45 CLI, 240 JVM and 123 checker passes and zero failures, errors
or skips. The two added tests cover checked result and refinement
identities, fixed-tuple type inference, and bracket-only transitive
body selection. Existing JVM and CLI cases now cover signed clipping,
overflow, canonical Empty, backing copy and element identity, nullable
payloads, proven List reuse, evaluation order, and independently
located rejections before publication. No test identifiers were removed.

Both 500-input manifests match SHA-256
`f92fb58b98c16170b5b472619e349ad87ea707e9da07216eefde996892d5c588`.
The wrapper log, stopwatch record, before and after manifests, ten-path
input delta, copied XML and test identifier comparison are under
`build/m54/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M54 candidate](milestone-54-measured-slices.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M55 offline completion

On Windows 11 Pro 10.0.26200 amd64, with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **471.0904777 seconds**, 128.9095223 seconds
below the limit. The three tasks ran freshly and passed **411 tests**
with 45 CLI, 242 JVM and 124 checker passes and zero failures, errors
or skips. The three new tests verify checked types and identities,
the original List body dependencies in demand-only callers, and located
diagnostics before publication. The shared JVM and CLI cases now cover
nullable and missing positions, reverse indexing at signed extremes,
original Empty dispatch and retained receiver effects, measure results
viewed as List, and chained Integer endpoints and evaluation order.
No test identifiers were removed.

Both 500-input manifests match SHA-256
`62197140e54fd8027583ea35ac8509f6312aef33dc2b180a8bc937f676b9314c`.
The wrapper log, stopwatch record, before and after manifests, eight-path
input delta, copied XML and test identifier comparison are under
`build/m55/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M55 candidate](milestone-55-sequence-positions.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M56 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **476.5774336 seconds**, 123.4225664 seconds
below the limit. The three tasks ran freshly and passed **414 tests**
with 45 CLI, 244 JVM and 125 checker passes and zero failures, errors
or skips. Three added tests cover the checked direct and retained
collect signatures, demand for the original List and cursor bodies,
and located frontend and JVM rejections before publication. The shared
oracle, private owner checks, callback failure harness and linked CLI
fixture cover eager order, canonical Empty, fresh storage, nullable
input and Result, reference identity and replay. All M55 test identifiers
remain present.

Both 501-input manifests match SHA-256
`d57d08c17ea2e973f025bddb178f89434112d485c983bd96a5436b3931456dc1`.
The wrapper log, stopwatch record, both manifests, twelve-path input
delta, copied XML and test identifier comparison are under
`build/m56/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M56 candidate](milestone-56-array-collect.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M57 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **474.9384505 seconds**, 125.0615495 seconds
below the limit. All three tasks ran freshly and passed **416 tests**
with 45 CLI, 245 JVM and 126 checker passes and zero failures, errors
or skips. Two added tests cover the checked refined signatures, the
ArraySequence and Empty dispatch, the original List delegate and its
nonempty assertion. The shared and linked launches exercise the measured
window and replay, exact Empty and maybe-empty views, callback effects
and all-null nonempty results. The private-owner, failure and rejection
cases extend coverage of result storage, exceptions and receiver bounds.
All M56 test identifiers remain present.

Both 501-input manifests match SHA-256
`3e5a28b2ed88dd035c6f9c4941430c64c3b5378a3f0d8218c5c7be8aa4ffb4d8`.
The wrapper log, stopwatch record, both manifests, eight-path input
delta, copied XML and test identifier comparison are under
`build/m57/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M57 candidate](milestone-57-sequence-collect.md#2026-11-19-frozen-candidate-and-completion)

Independent round 1 found a crash when a retained callable was
parenthesized. The first candidate's evidence is archived under
`build/m57/round-1/`.
[Round 1 finding](milestone-57-sequence-collect.md#2026-11-19-independent-review-round-1)

## 2026-11-19 M57 revised offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **477.1485078 seconds**, 122.8514922 seconds
below the limit. All three tasks ran freshly and passed **416 tests**
with 45 CLI, 245 JVM and 126 checker passes and zero failures, errors
or skips. The shared stream case now covers grouped Array, sequence
and Empty invocations, including a grouped method reference with an
inline null-only callback. All round 1 test identifiers remain present.
The four staged grouped regression programs and four fresh linked
class-directory and JAR launches passed their output checks.

Both 501-input manifests match SHA-256
`b56ed950bc5b636e87db48c799fca5469d2a331bc8f09214c140402aec9ee3cd`.
The wrapper log, stopwatch record, both manifests, two-path revision
delta, copied XML and test identifier comparison are under `build/m57/`.
Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[Revised M57 candidate](milestone-57-sequence-collect.md#2026-11-19-revised-frozen-candidate-and-completion)

## 2026-11-19 M58 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **499.4839868 seconds**, 100.5160132 seconds
below the limit. All three tasks ran freshly and passed **417 tests**
with 45 CLI, 245 JVM and 127 checker passes and zero failures, errors
or skips. The new checker test verifies the checked map identity and
the separate absence and nullable callback arguments. The shared JVM,
CLI class-directory and CLI JAR oracle exercises lazy replay and
nonempty materialization. The extended JVM failure harness verifies
the original materialization assertion on exact and widened mapped
receivers. All M57 test identifiers remain present.

Both 501-input manifests match SHA-256
`791e921a468a87951dff8ef064205dd435bbfb6cc8b3fc9a8e15eb4239a29e61`.
The wrapper log, stopwatch record, both manifests, five-path input
delta, copied XML and test identifier comparison are under
`build/m58/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M58 candidate](milestone-58-nonempty-stream-map.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-19 M59 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **490.2515023 seconds**, 109.7484977 seconds
below the limit. All three tasks ran freshly and passed **418 tests**
with 45 CLI, 245 JVM and 128 checker passes and zero failures, errors
or skips. The new checker test verifies the original collect root,
the composed map and sequence calls, and exact and maybe-empty
applications. The JVM checks the default and override descriptors,
the forwarded nullability argument, eager callback failures and
unsupported refinements. The shared JVM, CLI class-directory and CLI
JAR oracle checks eager effects, saved replay, reference identity,
and widened ArraySequence and Empty arguments. All M58 test
identifiers remain present.

Both 501-input manifests match SHA-256
`4e40a00cf9926970a6cff02152b4addc30a61f60fe3a3c002cc972bbd54102d0`.
The wrapper log, stopwatch record, both manifests, six-path input
delta, copied XML and test identifier comparison are under
`build/m59/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M59 candidate](milestone-59-iterable-collect.md#2026-11-19-frozen-candidate-and-completion)

## 2026-11-20 M60 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **492.6127724 seconds**, 107.3872276 seconds
below the limit. All three tasks ran freshly and passed **419 tests**
with 45 CLI, 245 JVM and 129 checker passes and zero failures, errors
or skips. The new checker test verifies original getter refinements,
direct and retained windows and their applied results. The shared JVM,
CLI class-directory and CLI JAR oracle covers public lastIndex and the
window effects and results, including both signed Integer extremes.
The JVM verifies receiver identity, storage, nullable elements and
original source locations. Rejection cases retain the static null and
carrier bounds. All M59 test identifiers remain present.

Both 501-input manifests match SHA-256
`6fa7da9b027e8da69bfea1aa19b0cdcecc9eab8d243d5ce67c00376e7b473c5c`.
The wrapper log, stopwatch record, both manifests, six-path input
delta, copied XML and test identifier comparison are under
`build/m60/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M60 candidate](milestone-60-sequence-boundaries.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M61 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **493.5325592 seconds**, 106.4674408 seconds
below the limit. All three tasks ran freshly and passed **420 tests**
with 45 CLI, 245 JVM and 130 checker passes and zero failures, errors
or skips. The new checker test verifies the applied present-value
and Nothing predicate contracts. The shared JVM and CLI classes/JAR
oracle covers directional progress, first-match stopping, misses,
Empty effects and retained methods. The JVM covers original source
locations, throwing predicates and rejection before publication.
All M60 test identifiers remain present.

Both 501-input manifests match SHA-256
`b22c9a3c1afcb8b74e3804f52062c6f178726488fe1ce5f61201f57ab2e6b1dc`.
The wrapper log, stopwatch record, both manifests, six-path input
delta, copied XML and test identifier comparison are under
`build/m61/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M61 candidate](milestone-61-matching-indexes.md#2026-11-20-frozen-candidate-and-completion)

Independent round 1 found a mismatch between the retained Empty
index search and the canonical checked callable signature. The first
candidate's evidence now resides under `build/m61/round-1/`.
[Round 1 finding](milestone-61-matching-indexes.md#2026-11-20-independent-review-round-1)

## 2026-11-20 M61 revised offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **485.3738583 seconds**, 114.6261417 seconds
below the limit. All three tasks ran freshly and passed **420 tests**
with 45 CLI, 245 JVM and 130 checker passes and zero failures, errors
or skips. The shared JVM and CLI classes/JAR fixture now exercises a
returned Empty index query and its grouped invocation with a compatible
predicate factory. Both standalone reviewer probes passed, and both
explicitly linked launches matched the revised 1,495-line output.
All round 1 test identifiers remain present.

Both 501-input manifests match SHA-256
`b1994b03a4c13aa0fb76cf65ce7cbca072b491f0ee30e785bfe9cceb4226eb56`.
The wrapper log, stopwatch record, both manifests, three-path
revision delta and copied XML are under `build/m61/`.
[Revised M61 candidate](milestone-61-matching-indexes.md#2026-11-20-revised-frozen-candidate-and-completion)

## 2026-11-20 M62 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **477.2456680 seconds**, 122.7543320 seconds
below the limit. All three tasks ran freshly and passed **421 tests**
with 45 CLI, 245 JVM and 131 checker passes and zero failures, errors
or skips. The new checker test verifies the original indexesWhere
range, result and Empty refinement. The shared JVM and CLI classes/JAR
oracle covers lazy prefix demand, ascending order, null skipping,
predicate effects on replay, saved materialization and exact Empty
transport. The JVM checks the finite producer and original source map,
failure during demand and separate rejections for unowned receivers,
incompatible predicates and unowned ranges. All M61 test identifiers
remain present.

Both 501-input manifests match SHA-256
`eb0224253ff3c789d2c7ec2e5a4bae80526ec81bfd5e172cc249ae7d69caa013`.
The wrapper log, stopwatch record, both manifests, nine-path input
delta, copied XML and test identifier comparison are under
`build/m62/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M62 candidate](milestone-62-lazy-indexes.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M63 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **438.2594552 seconds**, 161.7405448 seconds
below the limit. All three tasks ran freshly and passed **422 tests**
with 45 CLI, 245 JVM and 132 checker passes and zero failures, errors
or skips. The new checker test verifies the original List super
calls, directional ranges, exact Empty refinement and applied
predicates. The shared JVM and CLI classes/JAR oracle covers eager
edge effects, null preservation, saved replay, retained calls,
singleton and all-trimmed results and exact Empty transport.
JVM checks verified both virtual dispatch paths, original source
locations and failure and rejection behavior. All M62 test
identifiers remain present.

Both 501-input manifests match SHA-256
`4b54b2c26bae21071987f353eb6b2b7b679794270694043cd99b406f1835c573`.
The wrapper log, stopwatch record, both manifests, nine-path input
delta, copied XML and test identifier comparison are under
`build/m63/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M63 candidate](milestone-63-one-sided-trim.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M64 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **454.9340809 seconds**, 145.0659191 seconds
below the limit. All three tasks ran freshly and passed **423 tests**
with 45 CLI, 245 JVM and 133 checker passes and zero failures, errors
or skips. The new checker test verifies the original List super
call, both directional ranges and the exact Empty refinement. The
shared JVM and CLI classes/JAR oracle covers eager staged calls,
independent loop exhaustion, a repeated singleton visit, nullable
results and a stateful predicate producing a descending span. JVM
checks cover both distinct loop targets and their exhaustion returns,
original source locations, canonical Empty and failure during the
second scan. All M63 test identifiers remain present.

Both 501-input manifests match SHA-256
`5a87a356f9eaf43bf6ca6ea237257c5c07d479dc765b04481f2102687b05ffbf`.
The wrapper log, stopwatch record, both manifests, 8-path input
delta, copied XML and test identifier comparison are under
`build/m64/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M64 candidate](milestone-64-two-ended-trim.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M65 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **472.2278888 seconds**, 127.7721112 seconds
below the limit. All three tasks ran freshly and passed **425 tests**
with 46 CLI, 245 JVM and 134 checker passes and zero failures, errors
or skips. The new checker case verifies the applied binary callback,
original declaration identities and precise result types. The new
CLI case runs the exact combined batch exit program in class and
JAR forms with embedded and explicit local runtime linkage. The
shared JVM and CLI stream fixture covers stable ties, nullable items,
reference identities, staging and transported Empty sort. JVM checks
also cover fresh backing storage and failure propagation with source
preservation. All M64 test identifiers remain present.

Both 503-input manifests match SHA-256
`de52500f9940a0b9721447907f9bff41c648a93e4455f12e77ca7e347f4e3b75`.
The wrapper log, stopwatch record, both manifests, 12-path input
delta, copied XML and test identifier comparison are under
`build/m65/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M65 candidate](milestone-65-sequence-sort.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M66 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **448.7259155 seconds**, 151.2740845 seconds
below the limit. All three tasks ran freshly and passed **426 tests**
with 46 CLI, 245 JVM and
135 checker passes and zero failures, errors
or skips. The new checker test resolves the original slots and Empty
refinements with precise applied returns. The existing shared JVM and
CLI stream fixture now checks lazy cursor timing, immutable nullable
sequence replay, and direct and retained calls. The JVM test also
checks canonical identities and original source mappings. The existing
rejection family covers the unadmitted Array and source-producer slots.
All M65 test identifiers remain present.

Both 504-input manifests match SHA-256
`b03fd86456c84cdf145f399c42ba2f348d208c331baab4a5350305238a914ce6`.
The wrapper log, stopwatch record, both manifests, 8-path input
delta, copied XML and test identifier comparison are under
`build/m66/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M66 candidate](milestone-66-lazy-stream-slices.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M67 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **447.8563189 seconds**, 152.1436811 seconds
below the limit. All three tasks ran freshly and passed **428 tests**
with 46 CLI, 246 JVM and
136 checker passes and zero failures, errors
or skips. The new checker test verifies the applied tail slots and nullable
result types and the original iterator's virtual dispatch. The new JVM
rejection test covers 12 unsupported view uses. The shared JVM and CLI
fixture covers nested tails, replay, nullable indexed access and endpoint
reads, logical nonempty guards, and materialized sort alongside view
transport. JVM reflection verifies view and canonical Empty identities,
fresh cursors and the original null assertions. All M66 test identifiers
remain present.

Both 505-input manifests match SHA-256
`296de79bcbf1ea2048332b12a040931dbceba4009d303338a792990a04bf9f98`.
The wrapper log, stopwatch record, both manifests, 7-path input
delta, copied XML and test identifier comparison are under
`build/m67/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M67 candidate](milestone-67-subsequence-tails.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M67 offline completion after round 1 review

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, the same PowerShell stopwatch procedure timed the wrapper
through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **454.6533843 seconds**, 145.3466157 seconds
below the limit. All three tasks ran freshly and passed **428 tests**
with 46 CLI, 246 JVM and
136 checker passes and zero failures, errors
or skips. The shared executable fixture now covers implicit nonempty
guards with an else branch in statements and conditional expressions
and a read through a complementary exact-type branch. The JVM
rejection fixture verifies a located sort diagnostic for a view
recovered through the complementary binding. All previous test
identifiers remain present.

Both 505-input manifests match SHA-256
`8c3bb82b62c104c1548bfd715e045c33f5f880e62065de7b93f9ee12f05d2c53`. The wrapper log, stopwatch record, both manifests, 4-path
review delta, XML and test identifiers are under `build/m67/round-2/`.
[M67 review fix](milestone-67-subsequence-tails.md#2026-11-20-verification-of-the-round-1-fix)

## 2026-11-20 M68 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **446.9158473 seconds**, 153.0841527 seconds
below the limit. All three test tasks ran freshly and passed **429 tests**
with 46 CLI, 246 JVM and 137 checker passes and zero failures, errors or
skips. The new checker test verifies the checked named bounds and virtual
targets. The existing JVM and CLI fixture now covers clamped, descending,
one-ended and measured view spans, sublist bounds, windows, trims, retained
calls, nullable search effects and lazy replay. The JVM rejection batch
replaces the unsupported span and trim cases with view-producing sublist
escapes and checks the existing sort boundary. All previous test identifiers
remain present.

Both 505-input manifests match SHA-256
`f1c9983047899e259e5fbed6e1f1e457723199bd09a2d2ec22a8e6458801d4c1`.
The wrapper log, stopwatch record, both manifests, seven-path input delta,
copied XML and test identifier comparison are under `build/m68/`.
Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M68 candidate](milestone-68-subsequence-navigation.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M69 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **452.871249 seconds**, 147.128751 seconds below
the limit. All three test tasks ran freshly and passed **431 tests**
with 46 CLI, 247 JVM and 138 checker passes and zero failures, errors or
skips. The new checker test verifies the checked reversal declarations
and private indexed read. The new JVM rejection test covers read-only
Reverse admission through aliases, guards and typed helpers. The shared
JVM and CLI execution fixture verifies virtual endpoints and indexed
reads, nested nullable traversal, fresh views and cursors, and double
reversal. JVM reflection also checks the nullable-element assertion,
exact owner identity and Finished identity. All previous test identifiers
remain present.

Both 505-input manifests match SHA-256
`50a8396c227a194cd17a2286df5df9299fd8aa2b5db0e2949f8c2373eb55d6ef`.
The wrapper log, stopwatch record, both manifests, seven-path input delta,
copied XML and test identifier comparison are under `build/m69/`.
Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M69 candidate](milestone-69-reverse-traversal.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M70 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **449.2007792 seconds**, 150.7992208 seconds below
the limit. All three test tasks ran freshly and passed **433 tests** with
46 CLI, 248 JVM and 139 checker passes and zero failures, errors or skips.
The new checker test verifies the original Reverse span and its checked
virtual target. The new JVM test exercises inherited slices and trim
in a program that creates only the Reverse view. The shared JVM and CLI
fixture adds mixed-owner spans and navigation, retained spans, signed
endpoint extremes, sort of materialized results, and nullable cursor
replay and owner identity. The revised rejection batch tests uses that
still escape the physical view boundary. All previous test identifiers
remain present.

Both 505-input manifests match SHA-256
`68914633481d73abfbc7e60d8e52b2d3a16563ee847113d3e88ab6b0003be5dd`.
The wrapper log, stopwatch record, manifests, seven-path input delta,
copied XML and test identifier comparison are under `build/m70/`.
Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M70 candidate](milestone-70-reverse-navigation.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M71 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **453.0570689 seconds**, 146.9429311 seconds below
the limit. All three test tasks ran freshly and passed **435 tests** with
46 CLI, 250 JVM and 139 checker passes and zero failures, errors or skips.
The two new JVM cases verify eager reversed-tail collect through widened
helpers and tail-only demand for the original indexed read. The existing
checker case now verifies the Sequence body, and the existing JVM failure
and rejection cases cover eager callback failure and a raw view reaching
`sequence().sort` through a widened helper. All previous test identifiers
remain present.

Both 505-input manifests match SHA-256
`a61d226d598e00ec6db775192b21e104a97ddaa98d69064e4020902beac8fbc5`.
The wrapper log, stopwatch record, manifests, six-path input delta,
copied XML and test identifier comparison are under `build/m71/`.
Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M71 candidate](milestone-71-sequence-view-collect.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M72 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **458.3055174 seconds**, 141.6944826 seconds below
the limit. All three test tasks ran freshly and passed **437 tests** with
47 CLI, 251 JVM and 139 checker passes and zero failures, errors or skips.
The new CLI case checks the 27-line view stage exit in all four launch modes.
The new JVM case verifies stable reference ties in view order, receiver and
callback staging, nullable dispatch through a typed helper, eager
comparator failure and source mapping. Existing cases verify the exact
checker body, common slot and three owners, and bounded view-use diagnostics.
All previous test identifiers remain present.

Both 507-input manifests match SHA-256
`517d75328bed3f3aa058ca9ae448aae7c04d6931544aacd20e9a6ac5c4ecde26`.
The wrapper log, stopwatch record, manifests, ten-path input delta,
copied XML and test identifier comparison are under `build/m72/`.
Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M72 candidate](milestone-72-sequence-view-sort.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M73 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **464.0085217 seconds**, 135.9914783 seconds below
the limit. All three participating test tasks ran freshly and passed
**440 tests** with 47 CLI, 254 JVM and 139 checker passes and zero failures,
errors or skips. Three new JVM cases cover saved-span transport and
iteration, exact native first-pull overflow and bounded-use rejections.
The existing stream rejection case now tests widening a saved range to a
sequence. All previous test identifiers remain present.

Both 509-input manifests match SHA-256
`56eb5c631797d990bc3f8d0d648b4116a2d985fedcab6534ea9a5c5d2d093401`.
The wrapper log, stopwatch record, manifests, nine-path input delta,
copied XML and test identifier comparison are in `build/m73/`. Module
reports are under `build/test-results/test/` and `build/reports/tests/test/`
in each module.
[M73 candidate](milestone-73-integer-span.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M74 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **466.3562877 seconds**, 133.6437123 seconds below
the limit. The three participating test tasks ran freshly and passed
**443 tests** with 47 CLI, 257 JVM and 139 checker passes and zero
failures, errors or skips. Three new JVM cases cover saved Measure
transport and replay, canonical Empty and operand effects, exact
successor and neighbour timing, and bounded-use rejections. The existing
position-query case checks that an unowned measure comprehension still
receives a located JVM diagnostic. All previous test identifiers remain
present.

Both 511-input manifests match SHA-256
`3aeb6c67e39fa1bd6c93262ab7313906873e1ed587356896970957712f01aa17`.
The wrapper log, stopwatch record, manifests, input delta, copied XML
and test identifier comparison are in `build/m74/`. Module reports are
under `build/test-results/test/` and `build/reports/tests/test/` in each
module.
[M74 candidate](milestone-74-integer-measure.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M74 corrected offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **471.4439258 seconds**, 128.5560742 seconds below
the limit. The three participating test tasks ran freshly and passed
**444 tests** with 47 CLI, 258 JVM and 139 checker passes and zero
failures, errors or skips. The correction adds one JVM case for the
checked Empty complement, implicit else and post-guard carrier flow.
The Measure rejection batch also checks that a narrowed range cannot
widen to a sequence or call size and that an unguarded union cannot read
an endpoint. All previous test identifiers remain present.

Both 511-input manifests match SHA-256
`e864990d64974ad8efd6ec33e7ef8b043e5c4f5c1be566900a9696b2764bcbdc`.
The wrapper log, stopwatch record, manifests, input delta, copied XML
and test identifier comparison are in `build/m74-r2/`. Module reports
are under `build/test-results/test/` and `build/reports/tests/test/` in
each module.
[Corrected M74 candidate](milestone-74-integer-measure.md#2026-11-20-corrected-frozen-candidate-and-completion)

## 2026-11-20 M75 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **483.9591788 seconds**, 116.0408212 seconds below
the limit. All three participating test tasks ran freshly and passed
**448 tests** with 47 CLI, 262 JVM and 139 checker passes and zero
failures, errors or skips. Four new JVM cases cover original collection
owner dispatch, immutable local and call-specific view transport, native signed
arithmetic and failure timing, and bounded-use rejections. The former
size and indexing rejection cases still cover unsupported Range
containment and stepping. All previous test identifiers remain present.

Both 512-input manifests match SHA-256
`fc5541341600412dee6c25651a051a4d932316fdb65a96add504cfb8633b9a63`.
The wrapper log, timing, matching manifests, input delta, copied XML
and test identifier comparison are in `build/m75/`. Module reports are
under `build/test-results/test/` and `build/reports/tests/test/` in each
module.
[M75 candidate](milestone-75-integer-range-collections.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M75 corrected offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **482.0477703 seconds**, 117.9522297 seconds below
the limit. The three participating test tasks ran freshly and passed
**449 tests** with 47 CLI, 263 JVM and 139 checker passes and zero failures,
errors or skips. The correction adds one JVM case for direct-call and
bracket parity for the four verified slice slots on range-backed and
array-backed receivers. The existing rejection case now checks retained
slice methods and unsupported uses of direct slice results after a
typed helper return. All previous test identifiers remain present.

Both 512-input manifests match SHA-256
`a3ce74f219d82f9fc3aea6d0fbec61ab7b131aad67bb3c9429346b542e973a3e`.
The wrapper log, stopwatch record, manifests, input delta, copied XML
and test identifier comparison are in `build/m75-r2/`. Module reports
are under `build/test-results/test/` and `build/reports/tests/test/` in
each module.
[Corrected M75 candidate](milestone-75-integer-range-collections.md#2026-11-20-corrected-frozen-candidate-and-completion)

## 2026-11-20 M76 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **490.6889934 seconds**, 109.3110066 seconds below
the limit. The three participating test tasks ran freshly and passed
**451 tests** with 48 CLI, 264 JVM and 139 checker passes and zero failures,
errors or skips. The new CLI case covers the mixed and nullable Tuple
oracle in embedded and linked class directories and JARs. The new JVM
case covers precise checker diagnostics and owner boundaries. Existing
cases cover early syntax admission, fixed Tuple slice rejections and
binary collisions for the private Tuple owner. Every preceding test
identifier remains present.

Both 514-input manifests match SHA-256
`84a27bf7aafdc9fc0f59ad8714b1ac16ec959130c49ca6f81df5bf337aba7fd9`.
The log, timing, manifests, input delta, copied XML, test identifier
comparison, package results and original-source provenance are in
`build/m76/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M76 candidate](milestone-76-fixed-tuples.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M77 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **505.6254261 seconds**, 94.3745739 seconds below
the limit. The participating test tasks executed freshly and passed
**452 tests** with 48 CLI, 265 JVM and 139 checker passes and zero
failures, errors or skips. One new JVM case exercises tuple-only
traversal, widened typed helper transport, canonical Empty and Finished
identity, and independent cursors. The existing CLI tuple fixture adds
checked tails, dynamic lookup, widened reads and traversal, and old
sequence and Range dispatch. The retained rejection coverage checks
the checker position types and the bounded tuple use proof. Every
preceding test identifier remains present.

Both 514-input manifests match SHA-256
`26875df7b9375a4ae6ebf414925396cb7cd42328198bccf272b56949fc88c60f`.
The log, timing, manifests, input delta, copied XML, test identifier
comparison, package results and original-source provenance are in
`build/m77/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M77 candidate](milestone-77-tuple-transport.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M78 initial offline attempt

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 1 in 499.8069371 seconds. All three test tasks
executed freshly. There were 48 CLI, 267 JVM and 139 checker tests,
with one JVM failure and zero errors or skips. The profiling test used
the newly admitted final-spread form to test a pre-bootstrap syntax
rejection. Changing the fixture to a spread-only literal preserved that
check, and its focused rerun passed. The first candidate's 514 inputs
matched manifest SHA-256
`4fd406d441d19dcfa5a02e431f815bdb6a69f61e0446a634685f9c2ed21d61ec`.
The timing, log, input manifests and failed XML are in `build/m78/attempt-1/`.
[Fixture correction](milestone-78-tuple-spread.md#2026-11-20-initial-completion-attempt)

## 2026-11-20 M78 offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **494.8328676 seconds**, 105.1671324 seconds
below the limit. The three test tasks executed freshly and passed
**454 tests** with 48 CLI, 267 JVM and 139 checker passes and zero
failures, errors or skips. Two new JVM tests cover accepted prefix and
terminal layout, source locations, read identity, constructor and
cursor timing, and rejected uses of recovered tails. The existing CLI
fixture exercises one final spread and `withLeading` in embedded and
linked class directories and JARs. Every preceding test identifier
remains present.

Both 514-input manifests match SHA-256
`e8b745483ec2feab2bac205deda9ba9446d8cacbd43a6a77d94410987aca2416`.
The log, timing, manifests, input delta, copied XML, test identifier
comparison, package results and original-source provenance are in
`build/m78/`. Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M78 candidate](milestone-78-tuple-spread.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M78 review-corrected offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **505.9060447 seconds**, 94.0939553 seconds
below the limit. The three test tasks executed freshly and passed
**454 tests** with 48 CLI, 267 JVM and 139 checker passes and zero
failures, errors or skips. The existing CLI fixture adds effect-order
checks for Tuple and Reverse spreads and a wrapped `withLeading`
receiver. The JVM rejection test adds provenance through scalar
`let` results and a helper. Every preceding test identifier remains
present.

Both 514-input manifests match SHA-256
`bdae4c1443aa945a39fee5de6a0c9097c378c755f35fb611ad9c21b4f8b042fa`.
The log, timing, manifests, input delta, copied XML, test identifier
comparison, package results and repeated provenance are in
`build/m78/round2/`. Module reports are under `build/test-results/test/`
and `build/reports/tests/test/` in each module.
[Review-corrected candidate](milestone-78-tuple-spread.md#2026-11-20-review-corrected-frozen-candidate-and-completion)

## 2026-11-20 M79 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **511.2060321 seconds**, 88.7939679 seconds
below the limit. The three freshly executed test tasks passed **457
tests** with 49 CLI, 269 JVM, and 139 checker passes and zero
failures, errors, or skips. Two JVM tests add owner identity, nullable
reference order, typed tail reads and replay, conversion-only compiler
demand, exact cursor pulls, signed length and indexed-copy exception
boundaries, and located rejection of unsupported uses. One CLI test
adds the Range and Tuple batch exit in four class-directory and JAR
launch forms with embedded or explicitly linked runtime. Every
preceding test identifier remains present.

Both 516-input manifests match SHA-256
`23a37462783a161aedc5931fe06d60c1c592fbf21c822d65375d38636757ab0a`.
The wrapper log, timing, manifests, copied XML, test identifier delta,
raw package streams, and provenance are in `build/m79/`. Module
reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M79 candidate](milestone-79-tuple-conversion.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M80 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **536.6150009 seconds**, 63.3849991 seconds
below the limit. The three freshly executed test tasks passed **461
tests** with 50 CLI, 271 JVM and 140 checker passes. There were zero
failures, errors or skips. The checker test adds exact absence and
canonical Empty refinement coverage. Two JVM tests add ordered
evaluation, lazy iterator opening and transition, null payloads,
independent replay, exact Empty identity, a deferred right-open
failure and located escapes. The CLI test adds four launch forms
under `--limit-modules java.base` with embedded or explicitly linked
runtime. Every preceding test identifier remains present.

Both 519-input manifests match SHA-256
`8f282791378e41d31ef0e72fc13c4997f59d3c752873d2b35ae1cdbcc2ddd10a`.
The wrapper log, timing, manifests, copied XML, test identifier delta
and provenance are in `build/m80/`. Module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each
module. [M80 candidate](milestone-80-lazy-iterable-chain.md#2026-11-20-frozen-candidate-and-completion)

## 2026-11-20 M80 review-corrected offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **522.2074871 seconds**, 77.7925129 seconds
below the limit. The freshly executed test tasks passed **461 tests**
with 50 CLI, 271 JVM and 140 checker passes and zero failures, errors
or skips. Coverage adds the inferred bottom result for two canonical
Empty operands, source evaluation order, verified right identity,
and cursor recovery. There are no new or removed identifiers compared
with the first M80 completion.

Both 519-input manifests match SHA-256
`6dae5bb914b70836c195b892e6784d2ebc28b6d1131a0aa60b30d9dd1e6fbd1a`.
The wrapper log, timing, manifests, copied XML, raw package streams
and provenance are in `build/m80/round2/`. Module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each
module. [Review-corrected M80 candidate](milestone-80-lazy-iterable-chain.md#2026-11-20-review-corrected-frozen-candidate-and-completion)


## 2026-11-20 M81 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **526.0049223 seconds**, 73.9950777 seconds
below the limit. The three freshly executed test tasks passed **465
tests** with 51 CLI, 273 JVM and 141 checker passes. There were zero
failures, errors or skips. The checker test adds declaration and
result identity. Two JVM tests add sequence capture and branch
identity, deferred reads, nullable and nested traversal and failures
for unsupported operations and physical Tuples in widened helpers.
The CLI test adds four launch forms for chaining, materialization
and saved sequence composition under `--limit-modules java.base`.
Every preceding test identifier remains present.

Both 522-input manifests match SHA-256
`835112789801ebc92b46434b44e0c7686fd07927a05c3a48c9c185b3fa6be260`.
The wrapper log, timing, manifests, copied XML, test identifier delta
and provenance are in `build/m81/`. Module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each
module. [M81 candidate](milestone-81-joined-sequences.md#2026-11-20-frozen-candidate-and-completion)


## 2026-11-20 M82 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **539.6957809 seconds**, 60.3042191 seconds
below the limit. The three freshly executed test tasks passed **469
tests** with 52 CLI, 275 JVM and 142 checker passes. There were zero
failures, errors or skips. The checker test adds native slot selection
and exact head and widened tail types. Two JVM tests add native copy
and terminal delegation order, nullable storage, exact size limits,
widened owner dispatch and located rejections. The CLI test adds
the approved batch exit in all four class-directory and JAR launch
forms under java.base. Every preceding test identifier remains present.

The two 524-input manifests match SHA-256
`66057d1904d701f60c5eb39b55e81aa4b90573a029745d8f1d86359ca081bea6`.
The wrapper log, timing, manifests, copied XML, test identifier delta,
provenance and raw package streams are in `build/m82/`. Module reports
are under `build/test-results/test/` and `build/reports/tests/test/` in
each module. [M82 candidate](milestone-82-native-tuple-append.md#2026-11-20-frozen-candidate-and-completion)


## 2026-11-20 M82 review-corrected offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **530.7909168 seconds**, 69.2090832 seconds
below the limit. The freshly executed test tasks passed **469 tests**
with 52 CLI, 275 JVM and 142 checker passes and zero failures, errors
or skips. JVM coverage adds per-call terminal provenance through
both Tuple spread and withLeading, the still-blocked reversed
terminal, and native append with a directly inferred nullable
Integer sequence. The test inventory matches the first M82 completion.

Both 524-input manifests match SHA-256
`7f8c2c5f74997b05769a4b581dd431fc3ab266ac3a897f70026164f04a42a04e`.
The wrapper log, timing, manifests, copied XML, original source
provenance and raw package streams are in `build/m82/round2/`.
Module reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[Review-corrected M82 candidate](milestone-82-native-tuple-append.md#2026-11-20-review-corrected-frozen-candidate-and-completion)


## 2026-11-20 M83 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **574.0028779 seconds**, 25.9971221 seconds
below the limit. The freshly executed test tasks passed **471 tests**
with 52 CLI, 276 JVM and 143 checker passes and zero failures, errors
or skips. The two new tests check chain getter identity and result types,
then exercise traced physical dispatch, short-circuiting and repeat reads.
The existing CLI composition fixture now queries the saved chain and
still traverses and materializes it before sequence join and Tuple append.
The four packaging launches use `--limit-modules java.base`. All prior
test identifiers remain present.

Both 524-input manifests match SHA-256
`3ac345d262d34b9ef524a386cf2c81ed6d40ae8b4e166616b806f6d1701f7255`.
The wrapper log, timing, manifests, copied XML, test delta and original
source provenance are in `build/m83/`. Module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
[M83 candidate](milestone-83-lazy-chain-cardinality.md#2026-11-20-frozen-candidate-and-completion)


## 2026-11-20 M83 review-corrected offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **572.5795152 seconds**, 27.4204848 seconds
below the limit. The freshly executed tasks passed **471 tests** with
52 CLI, 276 JVM and 143 checker passes and zero failures, errors or
skips. The focused fixtures now cover direct and inferred nonempty
chains, mixed chain and ordinary calls to a nonempty typed helper,
and located rejections for unrelated nonempty getter reads. The CLI
fixture verifies all four packaging forms. The test identifiers match
the initial M83 run.

Both 524-input manifests match SHA-256
`654ac895993ebd7cd17eb253ea53b3950a83024cb1a476d94d81c2e01cd0c416`.
The wrapper log, timing, manifests, copied XML, test delta and original
source provenance are in `build/m83/round2/`. Module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
[Review-corrected M83 candidate](milestone-83-lazy-chain-cardinality.md#2026-11-20-review-corrected-frozen-candidate-and-completion)


## 2026-11-20 M84 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **544.4158606 seconds**, 55.5841394 seconds
below the limit. The freshly executed tasks passed **473 tests** with
52 CLI, 277 JVM and 144 checker passes and zero failures, errors or
skips. The two new tests cover checked predicate slots, callback input
and result types, nullable payload and callback effects, short circuits,
and the physical callable forwarded to both operands. The existing CLI
composition fixture adds the predicate queries to all four launch forms.
All existing test identifiers remain present.

Both 524-input manifests match SHA-256
`aee5230c2a65afde17ad4e735e5a3435fc4b5742b385a3fd825083e1f39641dd`.
The wrapper log, timing, manifests, copied XML, test delta and original
source provenance are in `build/m84/`. Module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
[M84 candidate](milestone-84-lazy-chain-predicates.md#2026-11-20-frozen-candidate-and-completion)


## 2026-11-20 M85 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **541.3688434 seconds**, 58.6311566 seconds
below the limit. The freshly executed tasks passed **475 tests** with
52 CLI, 278 JVM and 145 checker passes and zero failures, errors or
skips. Two new tests cover checked directional search slots and the
present-element callback type, then verify operand order, null filtering,
short circuits, misses and first-side exceptions. The existing CLI
composition fixture verifies the full batch oracle and prior traversal,
sequence join and Tuple append with four launch forms.
All existing test identifiers remain present.

Both 524-input manifests match SHA-256
`b827a8631f02f7cc6d3b91a45b024fddfe04d5863ecbd6a48184fd7d8f8f9f66`.
The wrapper log, timing, manifests, copied XML, test delta and original
source provenance are in `build/m85/`. Module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
[M85 candidate](milestone-85-lazy-chain-searches.md#2026-11-20-frozen-candidate-and-completion)


## 2026-11-20 M86 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **554.4371859 seconds**, 45.5628141 seconds
below the limit. The freshly executed tasks passed **477 tests** with
52 CLI, 279 JVM and 146 checker passes and zero failures, errors or
skips. Two added tests cover the checked view and Empty slots, owner
identity, traversal, effect order, exact native List-copy pull counts
and overflow before cursor opening. The existing joined-use and
Reverse rejection cases include the new scope boundaries. The CLI
composition fixture adds joined view copying in all four launch
forms. All existing test identifiers remain present.

Both 524-input manifests match SHA-256
`8e524905a24e525fc1fadfa5e4377da2cbf9f5476b60845af0461136a3f84aa6`.
The wrapper log, timing, manifests, copied XML, test delta and original
source provenance are in `build/m86/`. Module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
[M86 candidate](milestone-86-joined-sequence-views.md#2026-11-20-frozen-candidate-and-completion)


## 2026-11-20 M86 review-corrected offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **547.0903954 seconds**, 52.9096046 seconds
below the limit. The freshly executed tasks passed **477 tests** with
52 CLI, 279 JVM and 146 checker passes and zero failures, errors or
skips. The existing JVM test family now verifies that direct and
helper-mediated double reversal restore the joined use restrictions.
It also verifies double-reversal traversal and bounded copying of a
sublist used through the same reversal helper. The test identifiers
match the first M86 candidate.

Both 524-input manifests match SHA-256
`1556290070851a6434130ed265dd0627eac69e2f9e312608fbdf230d8a86cd78`.
The wrapper log, timing, manifests, copied XML and test delta are in
`build/m86/round2/`. Module reports are under `build/test-results/test/`
and `build/reports/tests/test/` in each module.
[M86 corrected candidate](milestone-86-joined-sequence-views.md#2026-11-20-review-corrected-frozen-candidate-and-completion)


## 2026-11-20 M87 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **553.8965671 seconds**, 46.1034329 seconds
below the limit. The freshly executed tasks passed **479 tests** with
52 CLI, 280 JVM and 147 checker passes and zero failures, errors or
skips. Two added tests cover the checked lexical fallback and the
joined span branches, owner identity, copy behavior and effects.
The existing JVM rejections distinguish retained joined calls, a
possible joined owner restored by reversal and one-ended spans.
The four CLI packaging runs include both indexed and direct spans.
All existing test identifiers remain present.

Both 524-input manifests match SHA-256
`83ae22aa1250b1d59ca730089588f489e8cd866aae7d923e9dbc3118549d5021`.
The wrapper log, timing, manifests, copied XML, test delta and original
source provenance are in `build/m87/`. Module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
[M87 candidate](milestone-87-joined-sequence-spans.md#2026-11-20-frozen-candidate-and-completion)


## 2026-11-20 M88 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **551.9353768 seconds**, 48.0646232 seconds
below the limit. The freshly executed tasks passed **481 tests** with
52 CLI, 281 JVM and 148 checker passes, with zero failures, errors or
skips. Two added tests cover the checked directional slots and the
joined cutover, virtual redispatch, exception propagation and overflow.
The existing rejection family distinguishes retained methods, mutable
storage, a restored join escape and pair-valued split. The four CLI
packaging runs include the 11-line batch oracle. All existing test
identifiers remain present.

Both 524-input manifests match SHA-256
`914dd965d955d5a10f55d38dcc83cf10fc475c4482b84908fdcf8570fb62a45e`.
The wrapper log, timing, manifests, copied XML, test delta and original
source provenance are in `build/m88/`. Module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
[M88 candidate](milestone-88-joined-directional-slices.md#2026-11-20-frozen-candidate-and-completion)


## 2026-11-20 M89 offline validation

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **664.6134814 seconds**, 64.6134814 seconds
above the limit. The freshly executed tasks passed **484 tests** with
52 CLI, 283 JVM and 149 checker passes, with zero failures, errors or
skips. The three new tests cover checked sequence-pair spellings and
position types, runtime identity and evaluation order, and located
rejections for unproved pair uses and escapes. The existing CLI
fixture covers pair transport in all four package forms. All 481
existing test identifiers remain present.

The three new tests account for 6.248 seconds of summed case durations.
The extended packaging case took 12.364 seconds versus 12.189 seconds
in M88. Across unchanged checker cases the summed durations increased
by 37.453 seconds, with no production checker changes. The common JVM
cases increased by 176.186 seconds across multiple classes, and common
CLI cases by 32.405 seconds. These sums include overlapping tests and
measure a widespread slowdown across this run. A thread snapshot of
the last active worker showed CPU work in an unchanged JVM test's
language bootstrap. The machine had approximately 29 GiB free memory
and a three-second process sample exposed no high-CPU competitor to
that worker. The cause of the increased timings remains unconfirmed.

Both 524-input manifests match SHA-256
`be41e3f6f351e58e8acb18efd1d4fe05ea7549a66c675e3937fd9a2000920b34`.
The wrapper log, timing, manifests, copied XML, test delta and timing
comparison are in `build/m89/`. Live module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
Completion remains open.
[M89 candidate](milestone-89-sequence-valued-tuple-pairs.md#2026-11-20-frozen-candidate-and-completion)


## 2026-11-20 M89 offline validation after round 1 review fix

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.
The wrapper ran without concurrent probes.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **660.8066612 seconds**, 60.8066612 seconds
above the limit. The three freshly executed tasks passed **484 tests**
with 52 CLI, 283 JVM and 149 checker passes and zero failures, errors
or skips. The test identifiers match the first M89 candidate.
The existing JVM coverage now accepts leading-zero and grouped
spellings of the length on a sequence pair and rejects the
leading-zero length on a scalar Tuple.

The three M89 tests account for 5.890 seconds of summed case durations.
Compared with M88, the common-case sums increased by 36.168 seconds
for CLI, 179.327 for JVM and 50.897 for the checker. The second run
shows the increased timing across the same three modules.

Both 524-input manifests match SHA-256
`cef7fb029d7c9a21801db7d55bf8419fd0cafa278ccb85cae0934ddeb04aaecd`.
The wrapper log, timing, manifests, copied XML, test delta and timing
comparison are in `build/m89-round2/`. Live module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
Completion remains open.
[M89 review fix](milestone-89-sequence-valued-tuple-pairs.md#2026-11-20-round-1-review-fix)


## 2026-11-20 M89 test worker sizing

The two over-budget runs had different task start orders. The first JVM
test class started about 1.4 seconds into M88 and about 1.6 seconds
into the first M89 run. The final JVM test class started about 112
seconds later in M89. In the second M89 run, the checker started first
and the first JVM test class started about 145 seconds into the wrapper.
The first M89 run demonstrates the slowdown with an early JVM start.
Windows reported the High performance power scheme.

A sequential M88/M89/M89/M88 compiler probe compared a common successful
compile using the same JDK and staged dependencies. The M88 process
loaded an overlay built from its two changed production sources.
Each fresh JVM ran one cold and 15 warm invocations. M88 warm sums
were 24.152 and 24.207 seconds, and M89 warm sums were 21.535 and
24.108 seconds. The probe found no M89 slowdown on that workload.
A follow-up same-candidate probe saw the uncapped warm sum vary from
27.879 to 21.106 seconds, so it could not isolate the processor setting
from run-to-run variation. The host-level cause of the earlier slowdown
remains unconfirmed.

Four unchanged, bootstrap-heavy tests from `GenericCallableCompilerTest`
and `GenericReferenceCompilerTest` ran with two Gradle workers and
the normal JVM test fork policy. The default/capped/capped/default
wrapper times were 31.878, 25.854, 25.587 and 30.595 seconds. The
corresponding sums of reported case durations were 55.646, 44.559,
44.405 and 54.571 seconds. All four runs passed every selected test.
The capped repeats were about 17.7% faster on the mean wrapper time.

The trial passed `-XX:ActiveProcessorCount=4` only to the `:jvm:test`
worker JVMs on the 32-logical-processor host. HotSpot reported that
its compiler thread count fell from 15 to 3 and its parallel GC
thread count from 23 to 4. Gradle task discovery and both focused
sequence-pair tests passed. The focused `--info` log shows the argument
on both test worker processes. The two isolated JVM test worker limit,
sequential JUnit execution, child application commands, deadlines
and test coverage retain their prior settings.

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, the following isolated test-wiring trial measured
**679.3428869 seconds** through wrapper exit. All three test tasks
executed freshly, with 52 CLI, 283 JVM and 149 checker passes. The
wrapper exited 0 with no failures, errors or skips.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

| Run | JVM class activity, seconds | CLI class activity, seconds | Checker class activity, seconds |
| --- | ---: | ---: | ---: |
| M88 | 1.435–551.570 | 1.391–290.984 | 345.593–435.174 |
| M89 initial | 1.557–664.224 | 1.509–323.503 | 446.614–575.188 |
| M89 review fix | 144.956–660.414 | 1.982–327.738 | 1.791–143.937 |
| M89 with worker cap | 1.570–472.181 | 369.909–679.176 | 473.849–589.894 |

Ranges come from the first class start and last class end in each
module's XML, relative to wrapper start. They show 367.578 seconds
of overlap between JVM test classes starting before the CLI classes
in the cap run. The JVM case-duration sum rose from 786.782 seconds
in the uncapped review-fix run to 838.104 seconds in the cap run.
CLI ran for about 309 seconds after its delayed start and finished
last. The measured cap trial left the suite 79.3428869 seconds over
budget. The test-only Gradle edit was reverted byte-for-byte.

A targeted batching probe used the five source cases in the existing
`projectedCallableSubstitutionStopsBeforeEmission` test. It ran each
case through direct check and compile, then ran the same five cases
in distinct packages of one batch. Each case retained the checked
frontend success, located carrier diagnostic and emission/publication
assertions. The probe reduced ten checker/compiler invocations to
two and took 1.892 seconds after 11.224 seconds for the standalone
cases in the same process. This is a bounded improvement and falls
short of the suite budget gap. The maintained test remains as it was.

Commands, case reports, probe input hashes and dispatch reconstruction
are in `build/m89-performance/`. The cap trial's logs, copied XML
and matching 524-input manifests are in `build/m89-optimized/`.
The cap trial manifest SHA-256 is
`cfe2cc9f1a2a1607a5551812e28199934ccdfe355b256a03c350f36cacc44ebb`.
The restored review-fix candidate uses its separately recorded
manifest and completion results. M89 remains open.

## 2026-11-21 M88 and M89 sequential offline comparison

On the same Windows host with Temurin 25.0.4.1 and the Gradle 9.2.1
wrapper, the M88 detached worktree at `7f81376` and the M89 candidate
checkout were prepared with `testClasses :cli:prepareParser` offline.
The timed runs then used the same command, first M88 and then M89
without overlap. Preparation was outside both timers.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

| Inputs | Wrapper seconds | Exit | Fresh CLI / JVM / checker | Total |
| --- | ---: | ---: | --- | ---: |
| M88 commit `7f81376` | 690.1902334 | 0 | 52 / 281 / 148 | 481 |
| M89 candidate against `7f81376` | 662.9795508 | 0 | 52 / 283 / 149 | 484 |

Both runs had zero failures, errors and skips. M88 was 138.255 seconds
slower than its archived completion and 27.211 seconds slower than M89
in this comparison. The slowdown therefore reproduces on M88. One
baseline-first comparison does not identify the cause or isolate smaller
candidate effects. M89 remains over the 600-second completion limit.
Logs, timings and XML reports are in
`build/m88-m89-comparison-20261120-235854/`. The M88 worktree was removed
and its absence verified.

## 2026-11-21 repeated M88 and M89 offline comparison

The same offline preparation and wrapper command were repeated, M88
first, with Temurin 25.0.4.1 and Gradle 9.2.1 on the same Windows host.
M88 passed 481 fresh tests in 532.7789021 seconds. M89 passed 484 fresh
tests in 537.945818 seconds. Both wrappers exited 0 with zero failures,
errors and skips. This pair returned below 600 seconds without changing
the compiler or test inputs. The cause of the earlier slowdown remains
unconfirmed. The M89 process began before the closure commit and logged
the new HEAD after exit. Closure preserved the tested inputs. The
temporary M88 worktree was removed. Logs, timing and XML are in
`build/m88-m89-comparison-20261121-003118/`.

## 2026-11-21 M90 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **533.1850627 seconds**, 66.8149373 seconds
below the limit. All three tasks executed freshly with **487 passing
tests**. CLI passed 52, JVM passed 285, and the checker passed 150,
with zero failures, errors or skips.

Three new test methods cover the checked split slots, the physical
ArraySequence and Empty implementations, virtual call order, owner
identity, copies, nullable payloads and unsupported receivers and
method values. The extended collection-composition fixture exercises
the ordinary and Empty split through the same helper in all four CLI
package forms. All existing test identifiers remain present.

Both 524-input manifests match SHA-256
`71d1a07bf03b89d73fcb8a78f43325d96aaa8a594479f7a8db74a228c6a7c928`.
The wrapper log, timing, manifests, copied XML, test delta and public
CLI probes are in `build/m90/`. Live reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
[M90 candidate](milestone-90-ordinary-sequence-split.md#2026-11-21-frozen-candidate-and-completion)

## 2026-11-21 M91 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **535.5787765 seconds**, 64.4212235 seconds
below the limit. All three tasks executed freshly with **490 passing
tests**. CLI passed 52, JVM passed 287, and the checker passed 151,
with zero failures, errors or skips.

Three new test methods cover the joined split's checked branch and
lexical target, single left-size read, identity, virtual fallback,
fresh copies, nullable elements and the mutable escape boundaries for
both positions. The collection-composition fixture includes the
M89–M91 stage oracle in all four package forms. The former direct
joined-split rejection is a positive JVM execution case. The retained
split method still has its own rejection case. All existing test
identifiers remain present.

Both 524-input manifests match SHA-256
`2c1acdfb75a5abde7e10b528bf9c59c580b3b6eb26029ecdc6aa8265ec090ffb`.
The wrapper log, timing, manifests, copied XML, test delta, staged
CLI probes and standalone package results are in `build/m91/`.
Live reports are under `build/test-results/test/` and
`build/reports/tests/test/` in each module.
[M91 candidate](milestone-91-joined-sequence-split.md#2026-11-21-frozen-candidate-and-completion)

## 2026-11-21 M92 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **527.8028134 seconds**, 72.1971866 seconds
below the limit. All three tasks executed freshly with **493 passing
tests**. CLI passed 52, JVM passed 289, and the checker passed 152,
with zero failures, errors or skips.

Three new test methods cover the checked Sequential result, native
first-bound narrowing before the size read, clipped bounds, copy and
nullability order, canonical Empty and unsupported terminal and
escape cases. The existing staged packaging case adds a tagged
descending span and a direct disjoint span in all four forms. The
former closed inclusive rejection is a positive execution case.
All preceding test identifiers remain present.

Both 524-input manifests match SHA-256
`de63e0ed9768ec35b40f180adb28d53e53f731f4fa3a6c4d5bdbe6692c6f2606`.
The wrapper log, timing, manifests, copied XML, test delta, provenance
and staged process probes are in `build/m92/`. Live reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.
[M92 candidate](milestone-92-closed-tuple-inclusive-span.md#2026-11-21-frozen-candidate-and-completion)

## 2026-11-21 M93 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed each wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The first frozen candidate ran all 496 tests in 540.7338887 seconds
with exit 1 and one failed JVM assertion. The appended open Tuple
still failed before emission. The expectation now includes the new
specific diagnostic requiring a closed scalar prefix and an Empty
terminal. The sources, independent rejected case assertions and
production code retain their behavior between candidates.

The corrected wrapper exited 0 in **521.8362189 seconds**,
78.1637811 seconds below the limit. The three freshly executed tasks
passed **496 tests** with 52 CLI, 291 JVM and 153 checker passes and
zero failures, errors or skips. Three added methods verify the
checked literal suffix, exact and widened transport, native guard
order, copying and relevant rejections. The existing packaging test
adds the tagged prefix and typed suffix in all four forms. All
preceding test identifiers remain present.

The corrected 524-input manifests match SHA-256
`719ba726bb6adf5811123b3005ece015af5c9babb5fbdea01888091b587b8dc9`.
Frozen logs, copied XML and test deltas are in `build/m93/` for the
first candidate and `build/m93-final/` for the corrected candidate.
The staged CLI probes and original-source checks are in `build/m93/`.
Live module reports are under `build/test-results/test/` and
`build/reports/tests/test/`.
[M93 candidate](milestone-93-closed-tuple-directional-spans.md#2026-11-21-corrected-candidate-and-completion)

## 2026-11-21 M94 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **527.2148273 seconds**, 72.7851727 seconds
below the limit. The three freshly executed tasks passed **499 tests**.
CLI passed 52, JVM passed 293, and the checker passed 154, with zero
failures, errors or skips.

Three new test methods cover the native Tuple measure slot, the
checked Sequential result, order of length adjustment and size
access, fresh copies, nullable elements, the terminal call and
rejection boundaries. The staged package fixture adds measured
Tuple output in all four forms. The former closed measured-bracket
rejection is a positive execution case. All preceding test
identifiers remain present.

Both 524-input manifests match SHA-256
`5a904b210f1d97b4694b8dc6ef2a0d1eb9c9f7d9275859b9d95db20f5712e772`.
The wrapper log, timing, manifests, copied XML, test delta, staged
CLI, disassembly and provenance are in `build/m94/`. Live module reports
are under `build/test-results/test/` and `build/reports/tests/test/`.
[M94 candidate](milestone-94-closed-tuple-measure.md#2026-11-21-frozen-candidate-and-completion)

## 2026-11-21 M95 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **530.3977558 seconds**, 69.6022442 seconds
below the limit. The three freshly executed tasks passed **502 tests**.
CLI passed 52, JVM passed 295, and the checker passed 155, with zero
failures, errors or skips.

Three new checks cover the original Sequence declaration on Tuple,
closed and open reversal, joined nullable tails, replay and owner
identity, deferral at cursor opening and pulls, and rejection of
unproved terminals and owner escapes. The existing package fixture
adds an open Tuple reversal in all four forms. All preceding test
identifiers remain present.

Both 524-input manifests match SHA-256
`31974522325532b28ea3320354ca7fb457d3a9df8dc67ffafd681920b27f1ef7`.
The wrapper log, timing, manifests, copied XML, test delta, staged CLI,
disassembly and provenance are in `build/m95/`. Live module reports
are under `build/test-results/test/` and `build/reports/tests/test/`.
[M95 candidate](milestone-95-tuple-reversal.md#2026-11-21-frozen-candidate-and-completion)

## 2026-11-21 M96 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **533.5184475 seconds**, 66.4815525 seconds
below the limit. The three freshly executed tasks passed **505 tests**.
CLI passed 52, JVM passed 297, and the checker passed 156, with zero
failures, errors or skips.

Three new tests cover open Tuple span dispatch, retained join captures,
copy and failure order, native append-created joins and the checker's
nonempty suffix. Existing rejection tests cover unproved or unsupported
terminals where admitted-domain open cuts are now positive execution
cases. The existing package fixture adds terminal-only and crossing
spans in all four forms. All preceding test identifiers remain present.

Both 524-input manifests match SHA-256
`9db1040f6241448b0694f86dc6ddc16653479af76f47d23db21ae3d7dc9edd15`.
The wrapper log, timing, manifests, copied XML, test delta, staged CLI,
disassembly and provenance are in `build/m96/`. Live module reports
are under `build/test-results/test/` and `build/reports/tests/test/`.
[M96 candidate](milestone-96-open-tuple-span.md#2026-11-21-frozen-candidate-and-completion)

## 2026-11-21 M97 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **541.0312933 seconds**, 58.9687067 seconds
below the limit. The three freshly executed tasks passed **508 tests**.
CLI passed 52, JVM passed 299, and the checker passed 157, with zero
failures, errors or skips.

Three new tests cover the checked Sequential result, join capture
identity, crossing copy, zero-length boundary dispatch, nullable
terminal values, fresh backing and element storage, and failure
order. The stage package fixture includes the descending crossing
span and measured terminal cuts in all four forms. All preceding
test identifiers remain present.

Both 524-input manifests match SHA-256
`d25a02dd5c016f499bf5be53364907a751ff6c5818623f05790a9d79451f92eb`.
The wrapper log, timing, manifests, copied XML, test delta, staged CLI,
disassembly and provenance are in `build/m97/`. Live module reports
are under `build/test-results/test/` and `build/reports/tests/test/`.
[M97 candidate](milestone-97-open-tuple-measure.md#2026-11-21-frozen-candidate-and-completion)

## 2026-11-21 M98 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **532.845247 seconds**, 67.154753 seconds
below the limit. The three freshly executed tasks passed **511 tests**.
CLI passed 52, JVM passed 301, and the checker passed 158, with zero
failures, errors or skips.

Three new tests cover the inherited split slot, the tagged pair's
checked type, physical half identity, prefix-before-suffix order,
and owner restrictions through typed helpers. The stage fixture
adds the Tuple split and both tagged reads in all four package
forms. The former closed Integer Tuple split rejection is now a
positive execution case. All preceding test identifiers remain present.

Both 524-input manifests match SHA-256
`f674c62a8616de2a11caab4eaa5ccbebda7e5a446d3c6a60a2ead28369790fa1`.
The wrapper log, timing, manifests, copied XML, test delta, staged CLI,
disassembly and provenance are in `build/m98/`. Live module reports
are under `build/test-results/test/` and `build/reports/tests/test/`.
[M98 candidate](milestone-98-tuple-split.md#2026-11-21-frozen-candidate-and-completion)

## 2026-11-21 M99 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The first wrapper exited 1 in **543.4920889 seconds**. Of 516
tests, 515 passed and one failed because deprecated destructuring
syntax reached the checker. The correction restores the syntax
boundary while admitting explicit Tuple `let` statements.
Both first-candidate manifests match SHA-256
`24d29590f6ec5df7efe3268f36e86b7813f8d34de2a115615fd842889d7cd142`.

The corrected wrapper exited 0 in **546.4485202 seconds**,
53.5514798 seconds below the limit. The three freshly executed
tasks passed **516 tests**. CLI passed 53, JVM passed 304, and
the checker passed 159, with zero failures, errors or skips.

Five new tests cover checked positional bindings, one RHS
evaluation, throwing RHS order, no consultation of bound halves,
owner restrictions, excluded patterns and the exact overnight
stage. All preceding test identifiers remain present.

Both corrected 526-input manifests match SHA-256
`2df6c7b2ddb3572a315b162881d0cdce4841d06a974edc8877fdac1391467c97`.
The two extra inputs hold the exact approved stage program and its
line-by-line oracle. Archived evidence for both candidates is in
`build/m99/` and `build/m99-final/`. Live module reports are under
`build/test-results/test/` and `build/reports/tests/test/`.
[M99 candidate](milestone-99-tuple-let.md#2026-11-21-corrected-frozen-candidate-and-completion) ·
[Stage runs](milestone-99-tuple-let.md#2026-11-21-overnight-stage-oracle)

## 2026-11-21 M100 offline validation

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed this wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The initial wrapper exited 0 in **705.7185599 seconds**, above the
600-second completion limit. All **519 tests** passed in fresh
tasks, with 53 CLI, 306 JVM and 160 checker cases and zero
failures, errors or skips. Three additions exercise ordered cursor
pulls and failure order, rejection of a same-name non-protocol
method, and condition binding scope. All predecessor cases ran.

The first CLI suite started at +379.199 seconds compared with
+1.410 seconds in M99. CLI compilation and staging still had to run
after both workers took JVM tests. Existing case durations also rose
in aggregate across all three modules. The new cases account for
3.625 seconds in JVM and 1.042 seconds in the checker. These are
JUnit case times, which can overlap within the wrapper wall time.
Detailed timings and task logs are in `build/m100/`.

The two 527-input manifests match SHA-256
`b553bbebf5ffadbd8aac82fe0ffbf32c7992b6798f3c5d5da19d392b59bcb6eb`.
Live module reports are under `build/test-results/test/` and
`build/reports/tests/test/`.
[M100 candidate](milestone-100-ordered-cursor-conditions.md#2026-11-21-initial-frozen-candidate)

### Warm retry on identical inputs

The retry ran the same wrapper and passed all **519 tests** again
with exit 0 in **673.9435539 seconds**. The CLI and JVM suites
started within 1.6 seconds of launch. The run remained 73.9435539
seconds over the limit. Compared with M99, inherited JUnit case
time rose by 39.315 seconds for CLI, 179.739 seconds for JVM and
43.460 seconds for the checker. The three new cases took 5.309
seconds combined. The final JVM worker was active in the existing
loop test's semantic bootstrap. A host sample found an empty disk
queue and roughly 35 GB of available memory.

All four manifests match the same 527 paths and SHA-256. See
`build/m100-retry/` for the warm wrapper log, copied XML, timings
and manifest evidence.
[Open validation checkpoint](milestone-100-ordered-cursor-conditions.md#2026-11-21-warm-retry-and-open-checkpoint)

### M100 report-only process accounting

On 2026-11-21, Windows 11 with Temurin 25.0.4.1+1-LTS and Gradle 9.2.1
ran the full fresh incremental suite using `scripts/measure-gradle.ps1
-ReportPath build/m100-cpu/process-time.json`. The collector added
`--no-daemon` to the standard arguments and captured the single-use daemon
and descendants in a Windows Job Object. A child-process probe independently
confirmed cumulative CPU accounting and preservation of a nonzero exit code.

The wrapper exited 0 at **752.052 wall seconds**. The tree drained at
752.115 seconds. It accumulated **2555.391 CPU core-seconds** across 1052
processes, including 2194.672 user and 360.719 kernel core-seconds. All 519
tests passed freshly (53 CLI, 306 JVM, 160 checker), with zero failures,
errors or skips. All 527 previously frozen inputs still matched their hashes.
The JSON, Gradle log and copied test reports are in `build/m100-cpu/`.
This single diagnostic measurement does not establish normal CPU variation
or isolate the effect of the single-use daemon. The existing completion
limit remains in effect and M100 remains open.

### 2026-11-21 quiet-host M99 and M100 CPU comparison

After the user closed other applications and restarted ChatGPT, both checkouts
were staged with `testClasses :cli:prepareParser` offline. The same report-only
incremental collector ran M100 first, then M99 at `b7d0dc0`, with no suite
overlap. The two runs used Temurin 25.0.4.1+1-LTS, Gradle 9.2.1, two global
workers and a single-use daemon. Staging time is outside the reported timings.

| Inputs | Wrapper wall s | User CPU s | Kernel CPU s | Total CPU core-s | Processes | Fresh tests |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| M99 | 613.678 | 1878.391 | 316.344 | 2194.734 | 1032 | 516 |
| M100 | 627.535 | 1897.906 | 339.313 | 2237.219 | 1052 | 519 |

Both wrappers exited 0 with zero test failures, errors or skips. All 527
frozen M100 inputs matched their hashes before and after. M100 took 13.857
seconds more wall time and 42.484 more CPU core-seconds than M99 in this pair.
Compared with the earlier M100 collector run, quiet-host M100 used 124.517
fewer wall seconds and 318.172 fewer CPU core-seconds. A single sequential
pair does not isolate the cause of the gap or establish a CPU threshold.
Reports, staging logs and test XML are in `build/quiet-comparison-20261121-125604/`.
The temporary M99 checkout was removed. The 600-second completion requirement
still applies and M100 remains open.

### 2026-11-21 quiet-host comparison in reverse order

The same staging and collector configuration ran M99 first and M100 second,
sequentially. Both wrappers exited 0. All 527 frozen M100 inputs matched their
hashes before and after. Tests ran freshly in all three modules.

| Inputs | Wrapper wall s | User CPU s | Kernel CPU s | Total CPU core-s | Processes | Fresh tests |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| M99 | 673.520 | 2136.078 | 394.188 | 2530.266 | 1032 | 516 |
| M100 | 695.977 | 2205.141 | 385.500 | 2590.641 | 1052 | 519 |

There were zero failures, errors or skips. Relative to the first pair, CPU
rose 335.531 core-seconds (15.3%) for M99 and 353.422 core-seconds (15.8%)
for M100. M100's CPU total exceeded M99's by 60.375 core-seconds (2.4%)
in the reverse pair, compared with 42.484 (1.9%) in the first pair. These
two comparisons cannot isolate order, host state or candidate cost.
Raw reports, staging logs and test XML are in
`build/quiet-reverse-20261121-210359/`. The temporary M99 checkout was removed.

### 2026-11-21 quiet-host M98–M100 comparison

The same staging and report-only collector configuration ran M98 at
`7ec5b19`, M99 at `b7d0dc0`, and the frozen M100 candidate in that order,
without overlap. All 527 frozen M100 inputs matched before and after.

| Inputs | Wrapper wall s | User CPU s | Kernel CPU s | Total CPU core-s | Processes | Fresh tests |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| M98 | 534.585 | 1797.016 | 329.000 | 2126.016 | 1006 | 511 |
| M99 | 546.565 | 1865.203 | 323.297 | 2188.500 | 1032 | 516 |
| M100 | 552.156 | 1903.641 | 323.781 | 2227.422 | 1052 | 519 |

All wrappers exited 0 with zero failures, errors or skips. M99 used 62.484
more CPU core-seconds than M98 (2.9%), and M100 used 38.922 more than M99
(1.8%). The same-revision CPU totals were within 0.5% of the first quiet
pair, with shorter elapsed times. The diagnostic runs were all under 600
seconds. The collector adds `--no-daemon`, so this comparison is distinct
from the prescribed completion invocation. Raw reports, staging logs and
test XML are in `build/quiet-three-20261121-215724/`. Both temporary
checkouts were removed.

### 2026-11-21 M100 completion decision

The user accepted the under-budget diagnostic result for this milestone.
With JDK 25.0.4.1+1-LTS and Gradle 9.2.1 on Windows 11, the diagnostic
wrapper exited 0 in **552.1561107 seconds** using this invocation.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2 --no-daemon
~~~

All 519 fresh tests passed, including 53 CLI, 306 JVM and 160 checker
tests, with zero failures, errors or skips. The prescribed runs remain
recorded at 705.7185599 and 673.9435539 seconds. The M100 timing exception
applies to this milestone only. Independent round 1 approved the
unchanged 527-input manifest. The report and copied XML are in
`build/quiet-three-20261121-215724/`.
[M100 review and closure](milestone-100-ordered-cursor-conditions.md#2026-11-21-independent-review-round-1-and-closure)

## 2026-11-21 M101 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **556.1514982 seconds**, 43.8485018 seconds
below the limit. The three freshly executed tasks passed **521 tests**,
including 53 CLI, 308 JVM and 160 checker cases, with zero failures,
errors or skips. CLI compilation and staging were current before the
timer started.

Two test identifiers were added for original `anyPair` and
`everyPair` execution, trace ordering, empty defaults, exact callback
and stream boundaries, and same-name source controls. Original checked
identity and pinned-resource tamper coverage now include both functions.
All predecessor test identifiers remain present.

Both 528-input manifests match SHA-256
`e0daa008962cdca90adf61217b797ee4c9782452446c021573aa84550128064b`.
The wrapper log, copied XML, input and test deltas, and staged
provenance are in `build/m101/`. Live reports remain under each
module's `build/test-results/test/` and `build/reports/tests/test/`.
[M101 frozen candidate](milestone-101-paired-predicates.md#2026-11-21-frozen-candidate-and-completion)

## 2026-11-21 M102 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **550.5064133 seconds**, 49.4935867 seconds
below the limit. The three freshly executed tasks passed **523 tests**,
including 53 CLI, 310 JVM and 160 checker cases, with zero failures,
errors or skips. CLI compilation and staging were current before the
timer started.

Two test identifiers were added for original `eachPair` execution,
early failure, asymmetric and empty inputs, callback effects, and
the exact checked call boundary. The pin and declaration-identity
test now covers the selected `eachPair` owner. All predecessor
test identifiers remain present.

Both 529-input manifests match SHA-256
`68a1febece1ac1a9296a2244e9b439a04b918c7137e8da90b7fc94a97d562179`.
The wrapper log, copied XML, input and test deltas, and staged
provenance are in `build/m102/`. Live reports remain under each
module's `build/test-results/test/` and `build/reports/tests/test/`.
[M102 frozen candidate](milestone-102-each-pair.md#2026-11-21-frozen-candidate-and-completion)

## 2026-11-21 M103 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **554.8286725 seconds**, 45.1713275 seconds
below the limit. The three freshly executed tasks passed **525 tests**,
including 53 CLI, 312 JVM and 160 checker cases, with zero failures,
errors or skips. CLI compilation and staging were current before the
timer started.

Two test identifiers were added for the original `foldPairs` body,
accumulator threading, argument and cursor order, preservation of
the empty seed, callback failure, and the exact checked boundary.
The pin and declaration-identity test now covers `foldPairs`.
All predecessor test identifiers remain present.

Both 530-input manifests match SHA-256
`f595f9c2c2b78bf33f03be6683dc3819205a5ca8fe3616909f21570b1b946dc8`.
The wrapper log, copied XML, input and test deltas, and staged
provenance are in `build/m103/`. Live reports remain under each
module's `build/test-results/test/` and `build/reports/tests/test/`.
[M103 frozen candidate](milestone-103-fold-pairs.md#2026-11-21-frozen-candidate-and-completion)

## 2026-11-21 M104 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **539.9623149 seconds**, 60.0376851 seconds
below the limit. The three freshly executed tasks passed **526 tests**,
including 53 CLI, 313 JVM and 160 checker cases, with zero failures,
errors or skips. CLI compilation and staging were current before the
timer started.

One new mixed-application test tracks exact ordered callback
signatures, same-signature body reuse, null data, exhaustion and
heterogeneous elements in embedded and linked runs. Existing pairing
rejection cases now cover unsupported element combinations in the
expanded domain. All predecessor test identifiers remain present.

Both 531-input manifests match SHA-256
`84cf106ec3e5695eba2d850cb765ac42f4e0893245e9bc52cfa664905d3c1e74`.
The wrapper log, copied XML, input and test deltas, and staged
provenance are in `build/m104/`. Live reports remain under each
module's `build/test-results/test/` and `build/reports/tests/test/`.
[M104 frozen candidate](milestone-104-nullable-paired-inputs.md#2026-11-21-frozen-candidate-and-completion)

## 2026-11-22 M105 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **542.6845972 seconds**, 57.3154028 seconds
below the limit. The three freshly executed tasks passed **528 tests**,
including 53 CLI, 315 JVM and 160 checker cases, with zero failures,
errors or skips. CLI compiler staging was current and the wrapper
copied the updated CLI test resources.

Two new tests cover lazy original `mapPairs` execution, argument
and cursor order, independent replay, exhaustion and failure effects,
and the checked call boundary. The pin and declaration-identity
test covers the original wrapper, openings and Iterator refinement.
All 526 predecessor test identifiers remain.

Both 533-input manifests match SHA-256
`c99c1c5b6f512d5ab94466f8168eb88cf9057fd8a8a41fd1e6bd87138f06f256`.
The wrapper log, copied XML, input and test deltas, and staged
provenance are in `build/m105/`. Live reports remain under each
module's `build/test-results/test/` and `build/reports/tests/test/`.
[M105 frozen candidate](milestone-105-lazy-map-pairs.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M106 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **543.3880494 seconds**, 56.6119506 seconds
below the limit. The three freshly executed tasks passed **530 tests**,
including 53 CLI, 316 JVM and 161 checker cases, with zero failures,
errors or skips. CLI staging and copied test resources were current.

Two new tests cover all four checked `mapPairs` absence applications,
false nonempty result annotations, a direct nonempty helper, widening,
the physical wrapper marker, and creation without cursor effects.
All 528 predecessor test identifiers remain.

Both 534-input manifests match SHA-256
`6e0fcaec1400781cc67f891807f45ba83146ff1491e9820d80f09e3cdb99e8eb`.
The wrapper log, copied XML, input and test deltas, and staged
provenance are in `build/m106/`. Live reports remain under each
module's `build/test-results/test/` and `build/reports/tests/test/`.
[M106 frozen candidate](milestone-106-map-pairs-absence.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M107 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The initial run exited 1 in **549.9102478 seconds**, with 532 of
533 tests passing. One predecessor test caught a standalone
fixed-length Tuple shorthand accepted outside the new stream
boundary. The correction limits the shorthand to the element
syntax of a checked pair-stream application.

The corrected wrapper exited 0 in **547.2774386 seconds**,
52.7225614 seconds below the limit. The three freshly executed
tasks passed **533 tests**, including 53 CLI, 318 JVM and 162
checker cases, with zero failures, errors or skips. CLI staging
and copied test resources were current.

Three new tests cover checked position types, lazy listed pair
streams, exact helper transport and widening, ordered replay,
and rejection of unsupported shapes and consumers. All 530
predecessor identifiers remain.

Both corrected 535-input manifests match SHA-256
`de63a0a63f7ac7b90f799a5a5f7a82c8d56938a8d80938317e2745ac5dd019b4`.
The initial and corrected wrapper logs, copied XML, manifests
and test deltas are in `build/m107/` and `build/m107-final/`.
Live reports remain under each module's `build/test-results/test/`
and `build/reports/tests/test/`.
[M107 corrected candidate](milestone-107-fixed-pair-streams.md#2026-11-22-corrected-frozen-candidate-and-completion)

## 2026-11-22 M108 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **550.3641983 seconds**, 49.6358017 seconds
below the limit. The three freshly executed tasks passed **536 tests**,
including 53 CLI, 320 JVM and 163 checker cases, with zero failures,
errors or skips. CLI staging and copied test resources were current.

Three new tests cover the checked pair and absence types, execution
through the original callback and map, fresh tuple identity,
independent replay, asymmetry and empty inputs, and located diagnostics
at unsupported call boundaries. All 533 predecessor identifiers remain.

Both 537-input manifests match SHA-256
`124fb7cd460274fa2b42c87bbf890f3b8d87144f2352aeadd194f2082aa6f912`.
The wrapper log, copied XML, input and test deltas, and staged
provenance are in `build/m108/`. Live reports remain under each
module's `build/test-results/test/` and `build/reports/tests/test/`.
[M108 frozen candidate](milestone-108-zip-pairs.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M109 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **546.3620343 seconds**, 53.6379657 seconds
below the limit. The three freshly executed tasks passed **539 tests**,
including 53 CLI, 322 JVM and 164 checker cases, with zero failures,
errors or skips. CLI staging and copied test resources were current.

Three new tests cover the checked pair and absence types, the original
cursor initializer and transition, integer and nullable data, independent
replay, the canonical Empty override, and located rejection of
unsupported owners and uses. All 536 predecessor identifiers remain.

Both 539-input manifests match SHA-256
`807e3fef8511989e374f9daa7ff5e4cf92d321a3783f467304bcf36c09d17802`.
The wrapper log, copied XML, input and test deltas, and staged
provenance are in `build/m109/`. Live reports remain under each
module's `build/test-results/test/` and `build/reports/tests/test/`.
[M109 frozen candidate](milestone-109-iterable-paired.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M110 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **560.0748526 seconds**, 39.9251474 seconds
below the limit. The three freshly executed tasks passed **543 tests**,
including 54 CLI, 324 JVM and 165 checker cases, with zero failures,
errors or skips. CLI staging and copied test resources were current.

Four new tests cover exact checked pair bindings, ordered projection
and loop control, located arity and pattern rejections, and the approved
ten-line batch oracle in staged embedded and linked class directories
and executable JARs. All 539 predecessor identifiers remain.

Both 541-input manifests match SHA-256
`0ddc115a19d63184d49eca52451842fe5a3089f2c94194db04d3c4fb626b61bb`.
The wrapper log, copied XML, input and test deltas, and staged
provenance are in `build/m110/`. Live reports remain under each
module's `build/test-results/test/` and `build/reports/tests/test/`.
[M110 frozen candidate](milestone-110-fixed-pair-traversal.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M111 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **561.5557141 seconds**, 38.4442859 seconds
below the limit. The three freshly executed tasks passed **546 tests**,
including 55 CLI, 326 JVM and 165 checker cases, with zero failures,
errors or skips. CLI staging and copied test resources were current.

Three new tests cover Entry construction, exact helper transport,
direct reads, operand effects, supported-shape boundaries and the
staged CLI null-key diagnostic. The existing bootstrap tests cover the
verified original Entry declaration and resource corruption. All 543
predecessor identifiers remain.

Both 542-input manifests match SHA-256
`8bcbea862da6b848a5ab08c053b5d8ac1c0bbae7eae60a69ee981fc880502129`.
The wrapper log, copied XML, input and test deltas and staged provenance
are in `build/m111/`. Live reports remain under each module's
`build/test-results/test/` and `build/reports/tests/test/`.
[M111 frozen candidate](milestone-111-closed-entry.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M111 import correction offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **563.6548422 seconds**, 36.3451578 seconds
below the limit. The three freshly executed tasks passed **546 tests**,
including 55 CLI, 326 JVM and 165 checker cases, with zero failures,
errors or skips. CLI staging and copied test resources were current.

The existing positive Entry case gained plain and aliased import
coverage in one compiled application. The revised suite retains the
same test identifiers as the first validated M111 candidate.

Both 542-input manifests match SHA-256
`37a2adffefff486cb82ef4fb8870a903f76a3a0e8b2b25aa2d6e8879297400db`.
Wrapper timing, copied XML, test identifiers, input deltas and staged
CLI captures are in `build/m111/round-2/`. The earlier validation is
preserved in `build/m111/`.
[M111 corrected frozen candidate](milestone-111-closed-entry.md#2026-11-22-corrected-frozen-candidate-and-completion)

## 2026-11-22 M112 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **562.9216584 seconds**, 37.0783416 seconds
below the limit. The three freshly executed tasks passed **547 tests**,
including 55 CLI, 327 JVM and 165 checker cases, with zero failures,
errors or skips. CLI staging and copied test resources were current.

One JVM test covers the original Entry pair getter, single receiver
evaluation, fixed-pair bindings and Integer-key entries with present
and nullable items. The existing Entry boundary test covers checked
widening and whole-pair stringification. All 546 predecessor tests
remain.

Both 542-input manifests match SHA-256
`ed87a795b6ea1d9104c9fc978e2ee715ad41ddf0d8d92f38793ec1a237233e12`.
Wrapper timing, copied XML, test identifiers, input deltas and staged
CLI captures are in `build/m112/`. Live reports remain under each
module's `build/test-results/test/` and `build/reports/tests/test/`.
[M112 frozen candidate](milestone-112-entry-pair.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M113 initial offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 1 in **560.1408324 seconds**. The three freshly
executed tasks covered **549 tests**, including 55 CLI, 329 JVM and
165 checker cases. One JVM assertion failed, with zero errors or
skips. Two new JVM cases extend the previous 547 test identifiers.

The prior `zipEntries` negative input still produced a located JVM
diagnostic and no output. The diagnostic moved from entry-element
admission to the callable boundary once listed Entry streams were
admitted. The expected diagnostic was updated while retaining the
original case and checking location and absent output.

Both initial 542-input manifests match SHA-256
`775c2f8ebd59528841ea66ca4af1123fb0b666acb7ca559e9be9aa92cd778b3a`.
The wrapper log, copied failure XML, input delta and staged results
are in `build/m113/`.
[M113 correction](milestone-113-listed-entry-streams.md#2026-11-22-initial-completion-and-diagnostic-correction)

## 2026-11-22 M113 revised offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **561.5062366 seconds**, 38.4937634 seconds
below the limit. The three freshly executed tasks passed **549 tests**,
including 55 CLI, 329 JVM and 165 checker cases, with zero failures,
errors or skips. CLI staging and copied test resources were current.

Two new JVM cases cover listed Entry streams, checked absence and
element types, independent cursor replay, effects, nullable items,
and scoped stream producers and uses. The extended suite retains
all 547 predecessor identifiers.

Both 542-input manifests match SHA-256
`af1ae69189b4398dd0c91ebd6eb470d9428e60ca1e9b038ccd5eafd59bf0629b`.
The wrapper log, copied XML, input and test deltas and negative
probe are in `build/m113/revised/`. The initial wrapper captures
remain under `build/m113/`.
[M113 revised frozen candidate](milestone-113-listed-entry-streams.md#2026-11-22-revised-frozen-candidate-and-completion)

## 2026-11-22 M114 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **567.8693159 seconds**, 32.1306841 seconds
below the limit. The three freshly executed tasks passed **552 tests**,
including 56 CLI, 331 JVM and 165 checker cases, with zero failures,
errors or skips.

Three tests cover the stage output, ordered Entry projection, scope,
loop control, nullable items and located checker and JVM boundaries.
The CLI coverage compiles and launches the stage program in class
directories and JARs with embedded and linked runtime configurations.
All 549 predecessor identifiers remain.

Both 544-input manifests match SHA-256
`84be70ae2ec3bd4cec25ec5ca74ef012ffc4d179b24b1546cb326e996e5ce932`.
The wrapper log, copied XML, input and test deltas and staged
evidence are in `build/m114/`. Live reports remain under each
module's `build/test-results/test/` and `build/reports/tests/test/`.
[M114 frozen candidate](milestone-114-keyed-traversal.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M115 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **578.8888542 seconds**, 21.1111458 seconds
below the limit. The three freshly executed tasks passed **554 tests**,
including 56 CLI, 333 JVM and 165 checker cases, with zero failures,
errors or skips.

Two JVM cases cover the original closed Entry constructor callback,
its exact carrier and effect order, and the scope restrictions on
other callbacks, saving and forwarding. All 552 predecessor test
identifiers remain.

Both 544-input manifests match SHA-256
`4c87601dbb1f112d3672b8725c21791a32afe48cc8f901246f73055c4c6e4e8e`.
Wrapper timing, copied XML, input and test deltas, stage commands and
adapter disassembly are in `build/m115/`. Live reports remain under
each module's `build/test-results/test/` and `build/reports/tests/test/`.
[M115 frozen candidate](milestone-115-entry-constructor-callback.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M116 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **573.7757824 seconds**, 26.2242176 seconds
below the limit. The three freshly executed tasks passed **555 tests**,
including 56 CLI, 334 JVM and 165 checker cases, with zero failures,
errors or skips.

One new JVM case covers original `zipEntries` through `mapPairs`,
ordered cursor effects, both asymmetric lengths, typed empty inputs,
checked Entry replay and coexistence with Tuple zip. Existing tests
cover all four checked absence combinations and preserve unsupported
callback and domain diagnostics. All 554 predecessor identifiers remain.

Both 545-input manifests match SHA-256
`2084ad664434ff1d09bb1c89125173101323e77eda82af4b26b0719c274044dd`.
Wrapper timing, copied XML, input and test deltas and staged CLI and
source-map captures are in `build/m116/`. Live reports remain under
each module's `build/test-results/test/` and `build/reports/tests/test/`.
[M116 frozen candidate](milestone-116-zip-entries.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M117 offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **573.8593382 seconds**, 26.1406618 seconds
below the limit. The three freshly executed tasks passed **557 tests**,
including 56 CLI, 336 JVM and 165 checker cases, with zero failures,
errors or skips.

Two new JVM tests cover the original indexed default, deferred and
independent opening, null items, counter order after failed pulls and
exhaustion, checked absence and unsupported use boundaries.
All 555 predecessor test identifiers remain.

Both 547-input manifests match SHA-256
`bae0be116b2801f2a81415c117efe6a078226c0c8cc43b1415287b15924d4502`.
Wrapper timing, copied XML, input and test deltas and staged CLI and
source-map captures are in `build/m117/`. Live reports remain under
each module's `build/test-results/test/` and `build/reports/tests/test/`.
[M117 frozen candidate](milestone-117-iterable-indexed.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M117 override correction offline completion

On Windows 11 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **569.2024 seconds**, 30.7976 seconds below
the limit. The three freshly executed tasks passed **557 tests**,
including 56 CLI, 336 JVM and 165 checker cases, with zero failures,
errors or skips.

The existing indexed tests now check source override rejection
through an Iterable alias and execution of an unrelated actual
property named indexed. All first-candidate identifiers remain.

Both 547-input manifests match SHA-256
`19dcfa88cc75c6363f6ad01431502648da0b4e9a16f998d416881b42750678d6`.
Wrapper timing, copied XML, input and test deltas and staged captures
are in `build/m117/revised/`. The original completion evidence is
preserved under `build/m117/`.
[M117 corrected candidate](milestone-117-iterable-indexed.md#2026-11-22-corrected-frozen-candidate-and-completion)

## 2026-11-22 M118 Empty and Singleton indexed completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, a PowerShell stopwatch measured the wrapper through
exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **581.2216282 seconds**, 18.7783718 seconds
below the limit. All participating test tasks executed freshly and
passed **559 tests** including 57 CLI, 337 JVM and 165 checker cases.
There were zero failures, errors or skips.

The two added identifiers cover the original Empty and Singleton
indexed dispatch, including receiver identity and nullable replay,
and the M115–M118 stage oracle with embedded and linked classes and
executable JARs. The existing unsupported boundaries now exercise
element domains outside the new Singleton scope.

Both 550-input manifests match SHA-256
`293b4b00331ee64c5abe9024fdcc7e0334668eaae9dfdc9e1e46a89b633797ea`.
Wrapper timing, copied XML, input and test deltas and staged
launch evidence are in `build/m118/`.
[M118 frozen candidate](milestone-118-indexed-owners.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M119 original Entry member reference completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch measured the wrapper through
exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **583.5930979 seconds**, 16.4069021 seconds
below the limit. All participating test tasks executed freshly and
passed **561 tests** including 57 CLI, 339 JVM and 165 checker cases.
There were zero failures, errors or skips.

The two added JVM cases check original Entry member references
through exact helpers, multiple receivers, nullable results, and
the higher-order and variance boundaries. All earlier test
identifiers remain.

Both 550-input manifests match SHA-256
`919af270cab669269d5e72b2dd69832324f61a7cd3d7cf21e8a5ab0329a3fde7`.
Wrapper timing, copied XML, input and test deltas, staged
CLI launch evidence and adapter disassembly are in `build/m119/`.
[M119 frozen candidate](milestone-119-entry-member-reference.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M120 original Entry map projection completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch measured the wrapper through
exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **578.179413 seconds**, 21.820587 seconds
below the limit. All participating test tasks executed freshly
and passed **563 tests** including 57 CLI, 341 JVM and 165 checker
cases. There were zero failures, errors or skips.

The two added JVM cases check the original map on listed, zip and
indexed Entry streams, with independent cursors and checked
nullable results and absence. The negative case covers callable
and receiver boundaries. All earlier test identifiers remain.

Both 551-input manifests match SHA-256
`f62e13198d64b8c8398426103112b2848405321fc4506836071e61233a1e0ebb`.
Wrapper timing, copied XML, input and test deltas and checked
fixture launch evidence are in `build/m120/`.
[M120 frozen candidate](milestone-120-entry-map.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M120 nullable chain correction offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch measured the wrapper through
exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **584.1131104 seconds**, 15.8868896 seconds
below the limit. All participating test tasks executed freshly
and passed **563 tests** including 57 CLI, 341 JVM and 165 checker
cases. There were zero failures, errors or skips.

The existing projection test now covers the direct and saved nullable
indexed forms flagged in review. All first-candidate test identifiers
remain. The two original review fixtures also passed the staged
compiler and application run.

Both 551-input manifests match SHA-256
`2b74ea7fd16a666399559878d82fc10c19527fd1679d9f332131a72a29d2ce35`.
Wrapper timing, copied XML, input and test deltas and staged probes
are in `build/m120/revised/`. The first candidate evidence remains
under `build/m120/`.
[M120 corrected candidate](milestone-120-entry-map.md#2026-11-22-corrected-frozen-candidate-and-completion)

## 2026-11-22 M121 projected-stream Tuple completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch measured the wrapper through
exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **587.7186552 seconds**, 12.2813448 seconds
below the limit. All participating test tasks executed freshly
and passed **565 tests** including 57 CLI, 343 JVM and 165 checker
cases. There were zero failures, errors or skips.

The two added JVM cases cover exact pair transport, lazy two-name
binding, independent cursors and checked mixed absence and nullable
spelling. They also validate rejection of forged operands and
unsupported escapes. All earlier test identifiers remain.

Both 552-input manifests match SHA-256
`7d776b82400709235575dea49de7569563ef54e228fa2a684dddb431b6046ad1`.
Wrapper timing, copied XML, the input and test deltas and staged
launch evidence are in `build/m121/`.
[M121 frozen candidate](milestone-121-projected-stream-pair.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M122 original unzipEntries and batch capstone completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, a PowerShell stopwatch measured the wrapper
through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **584.0591633 seconds**, 15.9408367
seconds below the limit. All participating test tasks executed
freshly and passed **565 tests** including 57 CLI, 343 JVM and
165 checker cases. There were zero failures, errors or skips.

The previous test identifiers remain. The checker capability,
JVM projected-pair tests and CLI packaging oracle add original
unzip declaration and pin checks, lazy replay and exact absence,
and the batch program in all four launch modes.

Both 555-input manifests match SHA-256
`8197272e8b83fc37ce08aa025dfc4e62e821c254c89de136c393f7fe1988642f`.
Wrapper timing, copied XML, the input and test deltas and the
standalone capstone launches are in `build/m122/`.
[M122 frozen candidate](milestone-122-unzip-entries.md#2026-11-22-frozen-candidate-and-completion)


## 2026-11-22 M123 optional fixed-pair first offline run

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **626.3307130 seconds**, 26.3307130 seconds
above the limit. All three tasks executed freshly and passed **567
tests** (57 CLI, 345 JVM and 165 checker), with zero failures, errors
or skips. The two added JVM tests cover exact optional Tuple transport,
one evaluation, positive exists, flat let and located scope rejections.
All previous test identifiers remain.

The CLI test worker started at 295.965 seconds while changed compile
and staging inputs delayed CLI readiness and the two JVM forks
occupied the worker cap. M122 started CLI at 1.400 seconds. CLI case
totals were 330.204 seconds for M123 and 331.058 seconds for M122.
JVM ended at 451.901 seconds and the checker ended at 566.476 seconds.
The CLI task finished last. The two new cases ran in 2.202 seconds.

The 556 before and after input manifests match SHA-256
`976ec25ddae20c303361704d0f092fad03a584167d2bbfc86f9c6c7f9fcf68d4`.
The wrapper log, XML copies, test delta and timing comparison are
in `build/m123/`. Live reports are under each module's
`build/test-results/test/` and `build/reports/tests/test/`.
[M123 first frozen run](milestone-123-optional-fixed-pair.md#2026-11-22-first-frozen-suite-run)

## 2026-11-22 M123 optional fixed-pair offline completion

On the same Windows 11 Pro 10.0.26200 amd64 host with
Temurin 25.0.4.1+1-LTS and Gradle 9.2.1, a PowerShell stopwatch
timed the same command through exit after CLI staging was current.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **586.0201267 seconds**, 13.9798733 seconds
below the limit. All participating test tasks executed freshly and
passed **567 tests** with zero failures, errors or skips. The tasks
ran 57 CLI, 345 JVM and 165 checker tests. The coverage delta remains
two added JVM cases with no removals.

CLI began at 1.362 seconds, ended at 334.345 seconds and used
332.971 summed case seconds. JVM finished last at 585.684 seconds.
The retry confirms the effect of the first run's late CLI start.
All four before and after manifests match across both runs.
The 556-input manifest SHA-256 is
`976ec25ddae20c303361704d0f092fad03a584167d2bbfc86f9c6c7f9fcf68d4`.
Wrapper timing, XML, coverage deltas and timing comparison are in
`build/m123/retry/`.
[M123 completion](milestone-123-optional-fixed-pair.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M123 corrected optional fixed-pair offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, a PowerShell stopwatch recorded the wrapper through
exit after the focused cases and CLI staging passed.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **582.4149462 seconds**, 17.5850538 seconds
under the limit. All three test tasks executed freshly. All **567
tests** passed with zero failures, errors or skips (57 CLI, 345 JVM
and 165 checker). Test identifiers match the first candidate. The
positive fixture now exercises the typed Null view in the absence
branch and reuses it through the exact helper.

CLI worker acquisition followed both JVM forks even though staging
was current. CLI began at 252.547 seconds and ended last at 582.241
seconds. The earlier over-budget run also started both JVM forks first,
but CLI did not start until 295.965 seconds.

Both 556-input manifests match SHA-256
`78b5763c63addd93806b0b44f6822e47316dbd1c4b9c2e6226ea03e5fcbf1f48`.
The wrapper timing, copied XML, input and test deltas, timing
comparison and staged probes are in `build/m123/revised/`.
[M123 corrected candidate](milestone-123-optional-fixed-pair.md#2026-11-22-corrected-frozen-candidate-and-completion)

## 2026-11-22 M124 original findPair offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, the PowerShell stopwatch timed the wrapper
through exit. Focused feedback prepared the CLI staging before
the frozen candidate ran.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **589.7017522 seconds**, 10.2982478 seconds
under the limit. All three tasks executed freshly and passed **569
tests** with zero failures, errors or skips. CLI, JVM and checker
totals were 57, 347 and 165. The two new JVM cases cover match,
exhaustion, checked optional pair types and located rejections.
The existing checker capability tests also cover the original
declaration and ordered Tuple positions. No test identifiers were
removed.

Both JVM forks acquired workers first. CLI began at 259.283 seconds
and ended last at 589.542 seconds. The 557-input before and after
manifests match SHA-256
`cb9cff795ecce85ff01b28547fd9e72039df484572c891c87157a6373a864893`.
The wrapper timing, copied XML, coverage and input deltas, staged
launch evidence and timing comparison are in `build/m124/`.
[M124 frozen candidate](milestone-124-find-pair.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M125 original fixed-pair map offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through
exit after focused checks prepared staging.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **588.0455463 seconds**, 11.9544537 seconds
below the limit. All three tasks executed freshly and passed **571
tests** with zero failures, errors or skips. CLI, JVM and checker
totals were 57, 349 and 165. Two JVM cases add exact positional
projection, interleaved cursor replay, absence and scope rejections.
All prior identifiers remain.

The CLI worker began at 258.234 seconds and ended last at 587.886
seconds. Both 558-input manifests match SHA-256
`1d0dcbfe58e739ef6d0ab07350506274a579079a19838117cb71bf606a340093`.
Wrapper timing, XML copies, input and test deltas, staged provenance
and timing comparison are in `build/m125/`.
[M125 completion](milestone-125-fixed-pair-map.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M125 corrected fixed-pair map offline completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through
exit after the focused tests and CLI staging passed.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **585.9933992 seconds**, 14.0066008 seconds
under the limit. All three test tasks executed freshly and passed
**571 tests** (57 CLI, 349 JVM and 165 checker), with zero failures,
errors or skips. The positive test now retains canonical Empty
traversal and nested default-owner transport. Its negative counterpart
covers a possible Empty override reaching a projection through typed
helper results and parameters. Test identifiers match the first run.

CLI began at 256.697 seconds and ended last at 585.835 seconds.
Both 558-input manifests match SHA-256
`6e6ec4ca9eec40ae48aeaeb38aa257d974be6c890424d2172e8badb9fdbf2bb3`.
The wrapper timing, copied XML, input and test deltas, comparison
and staged probes are in `build/m125/revised/`.
[M125 corrected candidate](milestone-125-fixed-pair-map.md#2026-11-22-corrected-frozen-candidate-and-completion)

## 2026-11-22 M126 original unzipPairs and packaged capstone completion

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through
exit after the focused checks and CLI staging passed.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The wrapper exited 0 in **586.7772678 seconds**, 13.2227322 seconds
under the limit. All three tasks executed freshly and passed **573
tests** (57 CLI, 351 JVM and 165 checker), with zero failures, errors
or skips. Two added JVM cases cover original unzip projection,
cursor replay, exact absence and located rejections. The existing
checker identity and CLI package cases also exercise the new original
body. All previous test identifiers and package oracles remain.

Both 561-input manifests match SHA-256
`1899687d1de5db235296a2dbe1e9f14548a40d58fb45a1eccb5c471a049e6810`.
The wrapper timing, copied XML, matching manifests, input and test
deltas, staged provenance and all four standalone capstone launches
are in `build/m126/`.
[M126 frozen candidate](milestone-126-unzip-pairs.md#2026-11-22-frozen-candidate-and-completion)

## 2026-11-22 M127 ordinary reference refinement bridges

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The first frozen run exited 1 in 537.8123856 seconds. It ran 57 CLI and
353 JVM tests with one existing projection failure in each module. The
checker task was not scheduled after the failures. The [correction record](milestone-127-reference-refinement-bridges.md#2026-11-22-initial-frozen-suite-and-corrected-result-selection)
describes the carrier precedence fix and focused replay. The first run's
log, timings, XML and matching manifests are in `build/m127/`.

The corrected frozen run exited 0 in **586.3579665 seconds**, 13.6420335
seconds under the limit. All three test tasks executed freshly and passed
**575 tests** (57 CLI, 353 JVM and 165 checker), with zero failures, errors
or skips. The two new JVM cases verify ordinary input and result bridges,
evaluation order and failure, retained calls, classfile forwarding,
source mapping and located rejections. All former test identifiers remain.
The former `Sink<Text>` rejection vector now tests `Sink<Text?>`.

Both corrected 565-input manifests match SHA-256
`4dc5ac3140536635a4a2a0f4ad02c29b59837db13ecf14b16545edb0a5b67034`.
The wrapper timing, copied XML, test and input deltas and both manifests
are in `build/m127/revised/`.
[M127 corrected candidate](milestone-127-reference-refinement-bridges.md#2026-11-22-corrected-frozen-candidate)

## 2026-11-22 M128 declaration-site reference variance

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The first invocation was interrupted after the scope was reconciled with the
approved covariant class acceptance. It produced partial output and no wrapper
completion record. Its input manifest and interruption record are in
`build/m128/`.

The revised frozen run exited 0 in **585.0646904 seconds**, 14.9353096 seconds
under the limit. All three test tasks executed freshly and passed **577 tests**
(57 CLI, 355 JVM and 165 checker), with zero failures, errors or skips. Two new
JVM cases cover both variance directions on classes and interfaces, nested
applications, virtual dispatch and identity, physical input/getter slots and
individually located rejections. No test identifiers were removed.

Both revised 569-input manifests match SHA-256
`a82055eaf224945dfd21c046803701f686f096086d48e0830d0ac29dcdd40594`.
The wrapper timing, copied XML, test and input deltas and both manifests
are in `build/m128/revised/`.
[M128 frozen candidate](milestone-128-reference-variance.md#2026-11-22-frozen-candidate)

## 2026-11-22 M129 method type parameters on generic source owners

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The frozen run exited 0 in **591.6140573 seconds**, 8.3859427 seconds under
the limit. All three test tasks executed freshly and passed **579 tests**
(57 CLI, 357 JVM and 165 checker), with zero failures, errors or skips.
Two new JVM cases cover closed generic-owner method calls and identity,
alpha-renamed refinement, separate owner and method substitutions, inherited
default and retained dispatch, physical forwarding and located rejections.
No test identifiers were removed.

Both 573-input manifests match SHA-256
`0c26bcc28a63ffea919bca577595c42a6f5fb6a3a42434fee790e59f70e5bc29`.
The wrapper timing, copied XML and both manifests and deltas are in
`build/m129/`.
[M129 frozen candidate](milestone-129-generic-owner-methods.md#2026-11-22-frozen-candidate)

## 2026-11-23 M130 ordinary superclass construction and dispatch

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, a PowerShell stopwatch timed the wrapper through exit.
On 2026-11-23 the user raised the completion limit to 630 seconds.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The first frozen run exited 0 in **732.0211771 seconds**. All three test
tasks executed freshly and passed **580 tests** (57 CLI, 358 JVM and 165
checker) with zero failures, errors or skips. It exceeded the completion
limit by 102.0211771 seconds. The additional JVM case covers ordinary
superclass argument order, state, dispatch and failure cutoff. The existing
object family also checks that an ordinary child reserves no holder name.
All previous test identifiers remain.

Both 575-input manifests match SHA-256
`22a0ac611ac57d790d33df5999b38e3d258a1239a13be24c185ab3cd2507f7dd`.
The timing, copied XML and both manifests and deltas are under
`build/m130/attempt-1-over-budget/`. The new case took 1.559 seconds.
Compared with M129, total XML suite durations rose from 684.20 to 944.43
seconds for JVM, 325.52 to 347.86 seconds for CLI, and 110.42 to 126.75
seconds for the unchanged checker tests. These sums include time spent
concurrently. The timing increase also affected tests that stop before
JVM lowering. An idle CPU sample showed no competing CPU-intensive process.

A matched JFR probe compiled a 113 KiB stream workload with a source
String refinement, alternating baseline and candidate JVMs. Median lowering
took 193.877 and 196.166 ms in the first pair and 186.604 and 189.290 ms
in the reverse-order pair, respectively. Median emission stayed between
7.587 and 8.777 ms. The unchanged frontend varied from 4302.596 to
4503.495 ms. The probe did not reproduce the full-suite slowdown or isolate
its cause. Sources, logs and recordings are under `build/m130/diagnostic/`.
The retry uses the same frozen candidate and completion command.

The unchanged retry exited 0 in **742.9069179 seconds**, with the same
580 fresh passes and matching 575-input manifests. It exceeded the limit
by 112.9069179 seconds. The first CLI suite started 393.61 seconds into
the wrapper, versus 384.01 seconds on the first attempt and 265.93 seconds
on M129. The new witness took 1.596 seconds and the strengthened collision
case took 10.313 seconds, versus 5.595 seconds for that case in M129.
The summed JVM, CLI and checker suite durations were 955.58, 349.15 and
127.42 seconds. In 30 passive samples the largest non-Java process
increment was 6.203 core-seconds over 25 seconds. No external stall was
identified. The retry evidence is under `build/m130/attempt-2-over-budget/`.

A third run of the same command on the same 575 frozen inputs exited 0
in **727.3629889 seconds**, exceeding the limit by 97.3629889 seconds.
The three tasks freshly passed **580 tests** (57 CLI, 358 JVM and 165
checker) with zero failures, errors or skips. The test identifier delta
still contains just the M130 constructor case and no removals. The
matching manifests, stopwatch output and copied XML are under
`build/m130/attempt-3/`.

### 2026-11-23 M129 baseline timing control

The investigator staged `d0d420b` offline in a detached worktree and ran
the same timed command with up-to-date build outputs. The control freshly
passed all **579 tests in 731.9125121 seconds**, with exit 0, the original
test identifiers and the exact accepted 573-input manifest. This is
140.2984548 seconds slower than M129's accepted run and 0.108665 seconds
faster than M130's first attempt. The control's CLI task began running tests
383.313 seconds into the wrapper, compared with 265.93 seconds in the
accepted M129 run. The JVM tests finished at 564.587 seconds, compared
with 421.87 seconds historically and 564.04 seconds on M130's first
attempt. Of 357 existing JVM cases, 351 took longer than in the accepted
M129 run. The median duration ratio was 1.395.

A separate four-case two-worker M129/M130/M130/M129 comparison passed all
16 executions. Mean wrapper time was 30.439 seconds for M129 and 29.778
seconds for M130. The unchanged baseline reproduces the full slowdown
under current conditions. The underlying OS, CPU or I/O mechanism remains
unidentified. Redistributing the measured test durations across two workers
would still exceed 630 seconds. Control logs and XML are in
`build/m129-control/build/m129/`. The focused comparison is under
`build/m130/diagnostic/gradle-abba/`.

### 2026-11-23 M130 qualifying completion run

The fourth run used the same offline command, Windows and JDK environment,
and exact 575-input manifest as the previous M130 attempts. The wrapper
exited 0 in **610.7852431 seconds**, 19.2147569 seconds under the limit.
All **580 tests** ran freshly (57 CLI, 358 JVM and 165 checker) and passed
with no errors or skips. The M130 constructor case remains the only test
identifier added since M129. The logs, copied XML, stopwatch results and
matching manifests are in `build/m130/attempt-4/`.

### 2026-11-23 M130 post-closure timing rerun

The same offline command on commit `52966a7` and the same 575 frozen inputs
exited 0 in **596.8321490 seconds**, 33.1678510 seconds under the limit and
13.9530941 seconds faster than the qualifying run. All **580 tests** ran
freshly (57 CLI, 358 JVM and 165 checker) and passed with no failures,
errors or skips. The test identifiers match the qualifying run. The logs,
stopwatch results, copied XML and matching manifests are in
`build/m130/attempt-5/`.

## 2026-11-23 Stream compiler test class split

Moved the 118 test methods from the original `StreamCompilerTest` into
five top-level behavior classes using the same test setup, fixtures and
assertions. Gradle discovery found 15 Entry, 32 paired-stream, 24 sequence,
21 stream-algorithm and 26 tuple cases. The JVM task still uses at most
two worker JVMs, with sequential JUnit execution in each worker.

On Windows 11 amd64 with Temurin 25.0.4.1+1-LTS and Gradle 9.2.1, a
PowerShell stopwatch timed this four-worker comparison through wrapper exit:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper exited 0 in **385.5481223 seconds**. All **580 tests** ran
freshly (57 CLI, 358 JVM and 165 checker), with no failures, errors or skips.
After mapping moved methods to their original class, test identifiers
match exactly. The earlier four-worker reports spanned 462.197 seconds
from first test-class start to last finish, including a 94.537-second
tail with only `StreamCompilerTest` running. After the split, the same
XML span was 383.595 seconds and the longest stream class took 53.402
seconds. The final class was `TextPredicateCompilerTest`, with only
9.375 seconds after the last stream class finished. The earlier wrapper
time was unavailable for an exact wrapper-to-wrapper comparison.
Before/after XML, the comparison and the new wrapper timing are in
`build/stream-test-split/`.

The user adopted four global Gradle workers for future validation. The
timing wrapper and both process-accounting modes use the new limit.
Stub wrapper probes verified the arguments passed by both scripts. The
clean command's task discovery succeeded with all maintained test
tasks present.

## 2026-11-23 JVM test fork comparison

On Windows 11 with Temurin 25.0.4.1+1-LTS and Gradle 9.2.1, two
back-to-back fresh runs used the same offline suite and four global
Gradle workers. The first used the configured two-fork JVM cap. The
second passed `--init-script build/jvm-fork-comparison/four-forks.init.gradle`,
which set only `:jvm:test`'s `maxParallelForks` to four after project
evaluation. Both wrappers exited 0 and freshly passed the same 580
cases (57 CLI, 358 JVM and 165 checker) with no failures or skips.

The wrapper took **378.6117193 seconds** at the two-fork cap and
**446.2550200 seconds** at the four-fork cap. The JVM reports show two
and three simultaneous test classes, respectively. In the four-fork
run the checker started about 58 seconds later, the CLI ended within
one second of its earlier finish, and the JVM tests ended about 68
seconds later. Summed JVM class time was 743.002 versus 751.409
seconds. The four-fork run ended with one JVM worker executing paired
streams, sequences and stream algorithms in succession. The observed
scheduling outweighed the small difference in summed JVM class time.
This is one pair of observations. The configured two-fork cap was
retained. Logs, commands, XML and timing comparisons are in
`build/jvm-fork-comparison/`.

A third run used `--init-script build/jvm-fork-comparison/three-forks.init.gradle`
to set the JVM cap to three while retaining four global workers. It exited 0
in **355.1762684 seconds**, 23.4354509 seconds faster than the two-fork run
and 91.0787516 seconds faster than the four-fork run. All 580 tests passed
freshly with identical identifiers and no failures, errors or skips. Three
JVM test classes overlapped, and JVM testing finished at 332.946 seconds
into the wrapper. The CLI started during the first two seconds and finished
at 355.015 seconds, setting the end of the suite. The three-fork cap was a
temporary override. Its timing and XML are in `build/jvm-fork-comparison/forks-3/`.

The project subsequently adopted three JVM forks with four global
Gradle workers. Task discovery verified the configured fork limits of
three for JVM and one each for CLI and checker. The focused run passed
`CompilerPhaseTest`, `OutputPublicationTest` and `OriginalAndOrCompilerTest`
using the new project default.

## 2026-11-23 M131 generic and abstract superclass construction

On Windows 11 amd64 build 26200 with Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, PowerShell timed this command from the repository root through wrapper
exit. The JVM, CLI and checker tasks used their configured fork limits of
three, one and one. The global worker limit was four.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper exited 0 in **369.8659721 seconds**, 260.1340279 seconds under
the completion limit. All **581 tests** ran freshly, including 58 CLI, 358
JVM and 165 checker tests. There were zero failures, errors or skips.
The coverage comparison against the post-split three-fork baseline retained
all 580 identifiers and added
`CompileCommandTest.isolatedGenericAbstractSuperclassConstruction()`.
The existing JVM families also gained checked refusals for an open generic
edge, a nested unsupported actual, a mismatched constructor argument,
self-escape in the extends clause and direct abstract construction.

The implementation baseline was
`c4257c2d13108055fb7150748a5f29bf514ad356`. The before and after
manifests contain the same 582 inputs and share SHA-256
`198f4d469f3d91cd1a0cc1173630c71cc85ccbb613a1e1127542eb345f76aa99`.
The approved specification had SHA-256
`1b4fb7a17606e142e0a7322ac6c0655fc1518d49fa65c87c8ac6b5c66a325dc7`
before the closure note. The logs, stopwatch results, copied JUnit XML,
input and test deltas and manifests are in `build/m131/`. The live reports
are under each module's `build/reports/tests/test/`.
[Independent review and closure](milestone-131-generic-abstract-superclass-construction.md#2026-11-23-independent-review-and-closure)

## 2026-11-23 M132 first access for immutable top-level values

On Windows 11 amd64 build 26200 with Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, PowerShell timed the wrapper from the repository root through exit.
The JVM task used its configured three-fork cap. CLI and checker used one
fork each. The global worker limit was four.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper exited 0 in **372.1229007 seconds**, 257.8770993 seconds under
the 630-second limit. All **584 tests** ran freshly, including 59 CLI,
360 JVM and 165 checker tests, with zero failures, errors or skips. All
581 test identifiers from M131 were retained. The newly added cases are

- `CompileCommandTest.topLevelFirstAccessAcrossFilesAndDefiningLoaders()`
- `InstanceStateCompilerTest.topLevelValueRefusalsPrecedeEmission()`
- `JavaInteropCompilerTest.firstAccessReservesItsBinariesAndSharesTheNativeAssertionOwner()`

The existing bootstrap tests also verify the pinned source location and
rejection of changed `InitializationError.ceylon` bytes.

The implementation baseline was `16c2b1c999cd4a2c43fb19c53ae3c95707ce1400`.
The before and after manifests contain the same 586 inputs and share SHA-256
`12954319730e5580031c61a38e436f23a9e45f16991e758689741a2d30135d91`.
The approved specification before adding its closure note had SHA-256
`b9ab6cec474c08170984382a667593f47d02b8d349d8953abd020c0d3e57adc6`.
The reviewed provenance inventory had SHA-256
`f57b9b8423058b7050641c506d8cca7c89848dd24b992a2925a6883507cd3468`.
The staged fixtures retain their reviewed bytes, including one CRLF
terminator at the end of each of the three Ceylon files. The staged whitespace
check treated CRLF as a line ending.
The command, timing, logs, XML reports, manifests and coverage deltas are
in `build/m132/`. The live HTML reports are under each module's
`build/reports/tests/test/`.
[Independent review and closure](milestone-132-first-access-top-level-values.md#2026-11-23-independent-review-and-closure)

## 2026-11-23 M133 first access for ordinary top-level objects

On Windows 11 amd64 build 26200 with Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, PowerShell timed the wrapper from the repository root through exit.
The configured fork caps were three for JVM and one each for CLI and
checker, within four global Gradle workers.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper exited 0 in **383.1483189 seconds**, 246.8516811 seconds under
the 630-second limit. All **587 tests** ran freshly, including 60 CLI,
362 JVM and 165 checker tests, with zero failures, errors or skips. All
584 M132 test identifiers were retained. The newly added cases are

- `CompileCommandTest.ordinaryObjectFirstAccessSharesValueFailureAndLoaderOwnership()`
- `InstanceStateCompilerTest.ordinaryObjectInheritanceRefusalsPrecedeEmission()`
- `InstanceStateCompilerTest.ordinaryObjectInitializationUsesFrontendStateChecks()`

The existing collision case also verifies that an ordinary object reserves
the first-access helper binary and can coexist with a dependency named for
its unused trivial holder.

The implementation baseline was `927eb4f3367b9c1d5d331591e48f361c119bdf32`.
The before and after manifests contain the same 589 inputs and share SHA-256
`2c92cf0407844cf4755daf58d97de8c06918a1f72e79cfc807e2da7faccfd08e`.
The approved specification before adding its closure note had SHA-256
`1a3eaef7fb5dff9b7e0164c3fcd5bad4d81bacf43b291858a74f66baf036598a`.
The provenance inventory remained at SHA-256
`f57b9b8423058b7050641c506d8cca7c89848dd24b992a2925a6883507cd3468`.
The command, timing, logs, XML reports, manifests and coverage deltas are
in `build/m133/`. The live HTML reports are under each module's
`build/reports/tests/test/`.
[Independent review and closure](milestone-133-first-access-top-level-objects.md#2026-11-23-independent-review-and-closure)

## 2026-11-23 M134 entryless source libraries and reference bridges

On Windows 11 amd64 build 26200 with Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, PowerShell timed each frozen wrapper run from the repository root
through exit. The configured fork caps were three for JVM and one each for
CLI and checker, within four global Gradle workers.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

Round 1 exited 0 in **383.528625 seconds** with 591 fresh passes (61 CLI,
365 JVM, 165 checker) and zero failures, errors or skips. Independent review
required a fix after a checked variance refinement reached javac. The first
605-input manifest had SHA-256
`657bcc50a39d617ab330883b5dfe59c6f02b48a7422f4f26e472c17c3c1b3de1`.
The first run's results are under `build/m134/round-1/`.

Round 2 exited 0 in **383.3113049 seconds**, 246.6886951 seconds under the
630-second limit. All **592 tests** ran freshly, including 61 CLI, 366 JVM
and 165 checker tests, with zero failures, errors or skips. All 587 M133
identifiers were retained. The newly added cases are

- `CompileCommandTest.sourceLibraryMatchesPinnedDeclarationAndSeparateConsumer()`
- `LanguageLibraryBuilderTest.compilesDifferentSourceLibraryWithPrivateStateAndSharedFirstAccess(Path)`
- `LanguageLibraryBuilderTest.rejectsDependencyPackageCaptureAcrossGeneratedJavaUnits(Path)`
- `LanguageLibraryBuilderTest.rejectsUnavailableLibraryShapesAndJavaSignatureCollisions(Path)`
- `LanguageLibraryBuilderTest.rejectsVarianceConversionsWithoutJavaApplications(Path)`

The baseline was `5222ea3f137bb7b2a6c619c78dab0727abcddb95`. The second
before and after manifests agree on all 605 source, build and test inputs
with SHA-256 `213557558436e4455e12f019457508e4655be76d079b104617049b18ab58441e`.
The approved specification before closure had SHA-256
`df2f2cbba0a4689d6b2a2ebb85ac1166206b396d079b3b7fc71da200144d121d`.
The reviewed README, usage guide and unchanged provenance inventory
had SHA-256
`9dcd3884c8697ef3ddd7df12fe248103703b9c2b13ab2933d25701cf37091b30`,
`783b8d54909d4c727caa47e2b81f9eb0b056ffcd74825e1deaf40197bad15be7` and
`f57b9b8423058b7050641c506d8cca7c89848dd24b992a2925a6883507cd3468`
respectively. All eleven pinned comparison inputs matched. The final
production JAR has SHA-256
`082930b719ea78401e4774ca82119d88d37ce1f11b8388ee94dd87b598366ce3`.

The command, timing, logs, XML reports, manifests and deltas are in
`build/m134/`. The live HTML reports are under each module's
`build/reports/tests/test/`.
[Independent review and closure](milestone-134-source-libraries-and-reference-bridges.md#2026-11-23-independent-review-round-2-and-closure)

## 2026-11-23 M135 shared mutable Integer capture

On Windows 11 Pro amd64 build 26200, with Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, PowerShell timed the wrapper from the repository root through
exit. The four global Gradle workers retained the configured fork caps of
three for JVM and one each for CLI and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen run exited 0 in **476.1413498 seconds**, 153.8586502 seconds
under the 630-second limit. **594 tests** ran freshly (61 CLI, 368 JVM,
165 checker), with zero failures, errors or skips. The callable family
replaced `mutableCaptureCannotSilentlySnapshot()` with the sibling and
escaped execution witness `mutableIntegerCaptureSharesStateAndSurvivesReturn()`
and added `mutableIntegerCapturePreservesNestedWritesAndUpdateOrder()` and
`unsupportedMutableCapturesStayUnpublished()`. The other 591 baseline test
identifiers were retained.

Baseline `7ffe2fc5de9935a0f6ba5cdb54695b4fc90d429e` and the candidate
differ in five frozen inputs. The before and after manifests agree on all
605 inputs with SHA-256
`5cd4fdc03309e11e44d7610deb54df3ae11d114dea8659fba6bbd18e7043357a`.
The specification and usage guide reviewed with this candidate have SHA-256
`b9b159f358ff517336f6837502661da89fd102ada7983e9502382bd2c3b26010` and
`230400ca198da6e01b53e381fe7ca7ad4aa0ae7e161d6a82e687768c99ace471`.

The timing, logs, XML copies, input manifests and test deltas are under
`build/m135/`. The live HTML and XML reports are under each module's
`build/reports/tests/test/` and `build/test-results/test/`, respectively.
[Independent review and closure](milestone-135-shared-integer-capture.md#2026-11-23-independent-review-and-closure)

## 2026-11-23 M136 typed catch and explicit throw

On Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, PowerShell measured the wrapper from the repository root through
exit. The four global Gradle workers retained the configured fork caps of
three for JVM and one each for CLI and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen run exited 0 in **393.3071584 seconds**, 236.6928416 seconds
under the 630-second limit. All **598 tests** ran freshly (62 CLI, 371 JVM,
165 checker), with zero failures, errors or skips. The suite retained all
594 M135 test identifiers and added four:

- `CompileCommandTest.typedOverflowCatchRunsWithEmbeddedAndLinkedOwners()`
- `JavaInteropCompilerTest.typedCatchPropagatesTheOriginalUnmatchedJavaFailure()`
- `JvmCompilerTest.typedCatchSupportsFallthroughAndRethrowsTheOriginalInstance()`
- `JvmCompilerTest.unsupportedExceptionShapesStopBeforeEmissionAndPublication()`

Baseline `b2d9ebf24d0f830cd28861281edccd1e03fbbf0f` and the candidate
differ in nine frozen inputs. The before and after manifests agree on all
605 inputs with SHA-256
`49a6f9f46ee7063c52392ddfee4280143edadbc8dea87b04e1d505c9031116e2`.
The candidate's specification and usage guide have SHA-256
`65e2a9ee8a6bbd1139e5bdd42883b0c0a5aa273e38d8034c1311e23ed67fbe59` and
`dc82e24be0551c3036ad3b7869ee55190b389b1e2ce471835d78cf6ac5766a70`.

The logs, timing, archived XML, manifests and test deltas are under
`build/m136/`. Live HTML and XML reports are under each module's
`build/reports/tests/test/` and `build/test-results/test/`, respectively.
[Independent review and closure](milestone-136-typed-catch-and-throw.md#2026-11-23-independent-review-and-closure)

## 2026-11-23 M137 shared capture and typed failure in original lazy map

On Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, PowerShell measured the wrapper from the repository root through
exit. The four global Gradle workers retained the configured fork caps of
three for JVM and one each for CLI and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen run exited 0 in **499.1767099 seconds**, 130.8232901 seconds
under the 630-second limit. All **599 tests** ran freshly (63 CLI, 371 JVM,
165 checker), with zero failures, errors or skips. The suite retained all
598 M136 test identifiers and added
`CompileCommandTest.lazyMapRetainsCallbackEffectsBeforeTypedFailureInClassesAndJars()`.

Baseline `16ab12bce85b46defe0507fee7590005786f5cc6` and the candidate
differ in three frozen inputs: the CLI test family and the two new stream
fixtures. The before and after manifests agree on all 607 inputs with
SHA-256 `a55834068725cf0a49641f87c95f014596ba7a178ba9ebdb670ccb8d77c14f5f`.
The candidate's specification and usage guide have SHA-256
`b4d4cbfe78ee7f04156c58e7765b4df40578485b5bc8c9cf0c8d6c1747f91109` and
`cbdd960dea4771d712590a1f00c8fc357840a3ebee12888ec2966c0d43c0b33b`.

The logs, timing, archived XML, manifests and test deltas are under
`build/m137/`. Live HTML and XML reports are under each module's
`build/reports/tests/test/` and `build/test-results/test/`, respectively.
[Independent review and batch closure](milestone-137-lazy-map-capture-and-throw.md#2026-11-23-independent-review-and-batch-closure)

## 2026-11-23 M138 inline callback for original nullable Entry map

On Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, PowerShell measured the wrapper from the repository root through
exit. The four global Gradle workers retained the configured fork caps of
three for JVM and one each for CLI and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen run exited 0 in **423.6164251 seconds**, 206.3835749 seconds
under the 630-second limit. All **600 tests** ran freshly (64 CLI, 371 JVM,
165 checker), with zero failures, errors or skips. The suite retained all
599 M137 test identifiers and added
`CompileCommandTest.lazyEntryMapRetainsNullableItemsAndSharedCallbackStateInClassesAndJars()`.
The existing JVM Entry map admission test adds five negative cases.

Baseline `42f30bfa049fdab9a8f992b0fc5d9a65a77d5f4e` and the candidate
differ in five frozen inputs: the lowering, two test families and two stream
fixtures. Both 609-input manifests have SHA-256
`d0e1d5a43b416593da9555f3ac223a20f422effb8458785ec88dc8aab1fa50f6`.
The specification has SHA-256
`857b59ec66860d725f62e184f4dce0367c4dce35f59f379fe78253a727a2fce8`.

The logs, timing, archived XML, manifests and deltas are under `build/m138/`.
Live HTML and XML reports are under each module's `build/reports/tests/test/`
and `build/test-results/test/`, respectively.
[Independent review and closure](milestone-138-inline-nullable-entry-map.md#2026-11-23-independent-review-and-closure)

## 2026-11-23 M139 finalizers on typed catches

On Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, PowerShell measured the wrapper from the repository root through
exit. The four global Gradle workers retained the configured fork caps of
three for JVM and one each for CLI and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen run exited 0 in **425.8180039 seconds**, 204.1819961 seconds
under the 630-second limit. All **600 tests** ran freshly (64 CLI, 371 JVM,
165 checker), with zero failures, errors or skips. All M138 test identifiers
remain. The following cases cover the new cleanup behavior and boundaries:

- `JvmCompilerTest.typedCatchSupportsFallthroughAndRethrowsTheOriginalInstance()`
- `JavaInteropCompilerTest.typedCatchPropagatesTheOriginalUnmatchedJavaFailure()`
- `JvmCompilerTest.unsupportedExceptionShapesStopBeforeEmissionAndPublication()`

Baseline `502d9310ef100ea82bd26cd5fae2826ce3d87d3b` and the candidate
differ in four frozen inputs: the lowering, emitter and two test families.
Both 609-input manifests have SHA-256
`ffe8090a9b5ee0ff23324bd9c03c17e61b4ba8b1a2b35b88ee2f6e73a1602373`.
The specification and usage guide have SHA-256
`d47385dc93682b9385df967cb9c77e1f458ed65875d8424fc5059120460336bc` and
`e8399999d3fb697697acc267c0cd221a52d7b9b5e62bccf24215078a6efe0e15`.

The logs, timing, archived XML, manifests and deltas are under `build/m139/`.
Live HTML and XML reports are under each module's `build/reports/tests/test/`
and `build/test-results/test/`, respectively.
[Independent review and closure](milestone-139-typed-catch-finally.md#2026-11-23-independent-review-and-closure)

## 2026-11-23 M140 lazy Entry mapping with shared capture and cleanup

On Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, PowerShell measured the wrapper from the repository root through
exit. The four global Gradle workers retained the configured fork caps of
three for JVM and one each for CLI and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen run exited 0 in **434.2957049 seconds**, 195.7042951 seconds
under the 630-second limit. All **601 tests** ran freshly (65 CLI, 371 JVM,
165 checker), with zero failures, errors or skips. The suite retained all
600 M139 test identifiers and added
`CompileCommandTest.lazyEntryMapStopsAtTypedFailureAndRunsCleanupInClassesAndJars()`.

Baseline `12924cd95e36b5d6e03be8391396c4bae22be14a` and the candidate
differ in three frozen inputs: the CLI test family and two stream fixtures.
Both 611-input manifests have SHA-256
`5ebf8342f10ca29b61cc9696c06f9f717c4fc47e4498871c3c05efa69ee5196c`.
The specification has SHA-256
`0267ae3fd826d0fe6e63fc61ce0bc8dfab64c1fc5b4a4eac93881b3e3e31775f`.

The logs, timing, archived XML, manifests and deltas are under `build/m140/`.
Live HTML and XML reports are under each module's `build/reports/tests/test/`
and `build/test-results/test/`, respectively.
[Independent review and batch closure](milestone-140-lazy-entry-map-capture-and-cleanup.md#2026-11-23-independent-review-and-batch-closure)

## 2026-11-23 M141 positional default arguments

On Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle
9.2.1, PowerShell measured the wrapper from the repository root through
exit. The four global Gradle workers retained the fork caps of three for
JVM and one each for CLI and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen run exited 0 in **529.1360963 seconds**, 100.8639037 seconds
under the 630-second limit. All **603 tests** ran freshly (65 CLI, 373 JVM,
165 checker), with zero failures, errors or skips. The suite retained all
601 M140 test identifiers and added two cases in `CallableCompilerTest`.

- `positionalDefaultsUseEarlierValuesAndStopAtFirstFailure()` verifies
  supplied and omitted argument order, bypass, propagation and admitted carriers.
- `positionalDefaultsRejectOtherDeclarationAndReferenceForms()` verifies
  rejection of references, nullable defaults, members, constructors,
  generics and currying.

The candidate changes two frozen inputs from baseline
`162b1d44652e91258b0014f1d02af44607f514a7`, the scalar lowerer and the JVM
callable test family. Both 611-input manifests have SHA-256
`d32d16f13c0547e8ea2fe3d2ba483ac3ad96c1258a55786a5160bb374cfb8553`.
The specification has SHA-256
`05c9e4c54e0ba75641d2b5e5d0e2b1b420db29a566df3b0b024936080e4e0536`.

The logs, timing, archived XML, manifests and deltas are under `build/m141/`.
Live HTML and XML reports are under each module's `build/reports/tests/test/`
and `build/test-results/test/`, respectively.

## 2026-11-23 M142 named specified arguments

Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
PowerShell timed the wrapper from the repository root through exit. Four
global workers retained the fork caps of three for JVM and one each for CLI
and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The initial candidate ran 606 fresh tests (65 CLI, 376 JVM, 165 checker)
in 535.1742047 seconds. Exit was 0 with zero failures, errors or skips.
The 611-input manifests match SHA-256
`0dfb4f4994482cf06271fcaa9301184d5f8ddf2dacf012141d8de4b6207593dd`.
Independent review found a checked implicit empty Iterable case that
needed a located admission diagnostic.

The repaired candidate ran **607 fresh tests** (65 CLI, 377 JVM, 165
checker) in **524.3044654 seconds**, 105.6955346 seconds under the limit.
Exit was 0 with zero failures, errors or skips. The suite retained all
603 M141 test identifiers and added four cases in `CallableCompilerTest`.

- `namedArgumentsEvaluateInWrittenOrderBeforeOmittedDefaults()` verifies
  effect order, formal binding, earlier omission and exception cutoff.
- `namedArgumentsKeepCheckerDiagnosticsForDuplicatesAndMissingInputs()`
  verifies located checker errors.
- `namedArgumentsRejectOtherTargetsAndArgumentForms()` checks the subset
  boundaries, including a named shorthand without a specifier.
- `namedArgumentsRejectImplicitEmptyIterableInputs()` checks located
  backend rejection for the two implicitly empty argument-list shapes.

Both final 611-input manifests match SHA-256
`44a7cc11d0ddc62e7fe15c0ff0024c5dc6054db81796fefa178a28bd5abacf3f`.
The final specification has SHA-256
`4b8d124011a22e883ef0a9c921a663d260c8faa37a41d1a601b076b415e9a1e0`.
Only the scalar lowerer and JVM callable test family differ from the
frozen inputs of baseline `d9c400e7b314e4861a2661f655ecfcd160e02b08`.

The logs, timing, archived XML, manifests and deltas are in `build/m142/`
and `build/m142-round2/`. Live reports are under each module's
`build/reports/tests/test/` and `build/test-results/test/`.

## 2026-11-23 M143 listed Integer variadic calls

Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
PowerShell timed the wrapper from the repository root through exit. Four
global workers retained the fork caps of three for JVM and one each for CLI
and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen candidate ran **610 fresh tests** (66 CLI, 379 JVM and 165
checker) in **436.262913 seconds**, 193.737087 seconds under the limit, with
exit 0 and zero failures, errors or skips. All 607 M142 test identifiers
remain. The coverage delta was three tests.

- `CallableCompilerTest.listedVariadicUsesEmptyTailWithoutANonemptyCall()`
  checks empty-tail traversal and absence of a generated fixed tuple owner.
- `CallableCompilerTest.listedVariadicRejectsOtherTargetsAndArgumentForms()`
  checks the excluded variadic declarations, references and call forms.
- `CompileCommandTest.directCallArgumentsBatchExitRunsInClassesAndExecutableJars()`
  checks the 32-line combined call trace in five real Java launches.

Both 613-input manifests match SHA-256
`92663222e0afa3d3d98c31b5337345c475a511201082a46b38e18768d3edd099`.
The specification has SHA-256
`176635ab580e3721009efa3a8164780c11ef4a95f80b75beca69307a8b8b088f`.
Five inputs differ from baseline `7ba3d5afa47d11dd339c828da057facd0117f3e0`:
the scalar lowerer, JVM and CLI test families, and two program fixtures.

Logs, timing, archived XML, manifests and deltas are under `build/m143/`.
Live reports are under each module's `build/reports/tests/test/` and
`build/test-results/test/`.

## 2026-11-23 M144 listed nonempty Integer variadic calls

Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
PowerShell timed the wrapper from the repository root through exit. Four
global workers retained the fork caps of three for JVM and one each for CLI
and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen candidate ran **612 fresh tests** (66 CLI, 381 JVM and 165
checker) in **535.562701 seconds**, 94.437299 seconds under the limit, with
exit 0 and zero failures, errors or skips. All 610 M143 test identifiers
remain. The coverage delta was two tests.

- `CallableCompilerTest.listedNonemptyVariadicKeepsTypedFirstAndReplaysSavedValues()`
  checks typed first access, repeated traversal, one and many listed
  arguments, written-order evaluation and exception cutoff.
- `CallableCompilerTest.listedNonemptyVariadicKeepsLocatedMissingTailDiagnostic()`
  checks the checker error for a missing required tail.

The existing empty-tail case includes an unused nonempty declaration.
The existing boundary case covers unsupported named and spread nonempty
calls, retained nonempty references and a non-Integer nonempty tail.

Both 613-input manifests match SHA-256
`e761b518a029aa0f4950070f1ada2eaf2aa6c9b9de4a51a8406f10c0c4859ad6`.
The specification has SHA-256
`6e612ce1f4854ff05c62b2eb895b9b42f047026bae5ab852c1cd96ed2166535f`.
The scalar lowerer and JVM callable test family are the two changed
inputs from baseline `cf2f47a1e7d6693bb62bf4b4f1f688e574ed1354`.

Logs, timing, archived XML, manifests and deltas are under `build/m144/`.
Live reports are under each module's `build/reports/tests/test/` and
`build/test-results/test/`.

## 2026-11-23 M145 final spreads in Integer variadic calls

Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
PowerShell timed the wrapper from the repository root through exit. Four
global workers retained the fork caps of three for JVM and one each for CLI
and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen candidate ran **614 fresh tests** (66 CLI, 383 JVM and 165
checker) in **536.4170897 seconds**, 93.5829103 seconds under the limit,
with exit 0 and zero failures, errors or skips. All 612 M144 test
identifiers remain. The coverage delta was two tests.

- `CallableCompilerTest.variadicSpreadForwardsSavedTailsAndKeepsArgumentOrder()`
  checks empty, saved and mixed tails, forwarding, repeated traversal,
  evaluation order, and exception cutoff on a listed or spread expression.
- `CallableCompilerTest.variadicSpreadRejectsOtherOperandAndTargetShapes()`
  checks located admission errors for unsupported operands, spreads into
  nonempty tails, retained callables and attempts to spread fixed arguments.

The existing no-tuple empty-tail case now also checks an empty spread.
The existing tuple and generic-callable boundary cases continue to pass.

Both 613-input manifests match SHA-256
`a0fa5237e5510f497f49ba81de58059d5a46fd6d1943ec2cb680121e2c662810`.
The specification has SHA-256
`979cbdce7fbf7e2a3375f9185d9cd94ea5e9561672963fa45f3bb4d1c5968dd1`.
The scalar lowerer and JVM callable test family are the two changed
inputs from baseline `ba7e9c479eeb8bd906f5ef2e97f2243afcfe7301`.

Logs, timing, archived XML, manifests and deltas are under `build/m145/`.
Live reports are under each module's `build/reports/tests/test/` and
`build/test-results/test/`.

## 2026-11-23 M146 nonempty spreads and variadic batch exit

Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
PowerShell timed the wrapper from the repository root through exit. Four
global workers retained the fork caps of three for JVM and one each for CLI
and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen candidate ran **616 fresh tests** (66 CLI, 385 JVM and 165
checker) in **537.5309298 seconds**, 92.4690702 seconds under the limit,
with exit 0 and zero failures, errors or skips. All 614 M145 test
identifiers remain. The coverage delta was two tests.

- `CallableCompilerTest.nonemptyVariadicSpreadKeepsLocatedPossiblyEmptyTailDiagnostic()`
  checks the semantic diagnostic for an `Integer[]` spread as the only
  nonempty tail argument.
- `CallableCompilerTest.nonemptyVariadicSpreadPreservesTupleUseChecks()`
  checks that the Tuple-use proof reaches the callee and rejects an
  unsupported member read after mixed packing.

The existing direct-call argument family now verifies a 93-line trace
in five real Java launches. Its original 32 lines are still present.
The JVM spread boundary test retains the exact `Integer[]` admission
for `Integer*`.

Both 613-input manifests match SHA-256
`f1dc072bd0b999b647c8be529dd9bdd4d644b575b035573604c9a47ea754096d`.
The specification has SHA-256
`06fc62975b9e8b1c61e38bd82fdf783638ca05dca30fe157ba33e3b7171143de`.
The scalar lowerer, sequence use proof, callable test family and two
packaged program fixtures differ from baseline
`de89a695763191f21446c084990c4724f82b2759`.

Logs, timing, archived XML, manifests and deltas are under `build/m146/`.
Live reports are under each module's `build/reports/tests/test/` and
`build/test-results/test/`.

## 2026-11-24 M147 exhaustive singleton switch statements

Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
PowerShell timed the wrapper from the repository root through exit. Four
global workers retained the fork caps of three for JVM and one each for CLI
and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen candidate ran **618 fresh tests** (66 CLI, 387 JVM and 165
checker) in **452.3430082 seconds**, 177.6569918 seconds under the limit,
with exit 0 and zero failures, errors or skips. All 616 M146 test
identifiers remain. The coverage delta was two tests.

- `ReferenceObjectCompilerTest.singletonSwitchPreservesNarrowingAndLoopTransfers()`
  checks source-enum dispatch, branch-local narrowing and declarations,
  mutable selection and preservation of return, continue and break.
- `ReferenceObjectCompilerTest.singletonSwitchRequiresDistinctExhaustiveCasesOnExactBase()`
  checks missing and duplicate case diagnostics, excluded case forms and
  union selectors before emission or publication.

The existing Comparison CLI family now matches a 12-line oracle in both
class-directory and executable-JAR launches, including six lines for
selector evaluation and identity dispatch with a case alias.

Both 613-input manifests match SHA-256
`978d5db94a4a67e9993e9eebfb4e751793a54c92c58f625cad748269e16f9750`.
The specification has SHA-256
`e95fc2bb4ff990c04550b4dc07b31489a749879c639e20016573bec58feb5603`.
The scalar lowerer, Java emitter, reference object test family and two
packaged fixtures differ from baseline `27a4f9ebe120c6b94035e219ee5731918f76c3e0`.

Logs, timing, archived XML, manifests and deltas are under `build/m147/`.
Live reports are under each module's `build/reports/tests/test/` and
`build/test-results/test/`.

## 2026-11-24 M148 exhaustive singleton switch expressions

Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
PowerShell timed the wrapper from the repository root through exit. Four
global workers retained the fork caps of three for JVM and one each for CLI
and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen candidate ran **620 fresh tests** (66 CLI, 389 JVM and 165
checker) in **449.3500735 seconds**, 180.6499265 seconds under the limit,
with exit 0 and zero failures, errors or skips. All 618 M147 test
identifiers remain. The coverage delta was two tests.

- `ConditionalExpressionCompilerTest.singletonSwitchExpressionsPreserveNarrowingAndEvaluationOrder()`
  checks the three result carriers, source-enum narrowing and let scopes,
  argument order, short-circuiting and exception cutoff.
- `ConditionalExpressionCompilerTest.singletonSwitchExpressionsRejectUnsupportedCasesAndResultsBeforePublication()`
  checks the missing and duplicate case diagnostics, excluded case forms,
  explicit selector bindings and excluded result carriers.

The existing text-nullability test now checks an unchecked Java String
result in a switch arm. The Comparison CLI witness matches 21 lines in
class-directory and executable-JAR launches, including nine lines for
selector, chosen expression and result.

Both 613-input manifests match SHA-256
`962997d5c268b5305d84a226ef92f9d5a1c2e6e50ee06fcfa3082bccd0d1c70f`.
The specification has SHA-256
`c369dfe5268ca7dab9143e63d858d8e8563ae531f832b136d134d0177753a98e`.
The scalar lowerer, Java emitter, conditional expression test family and two
packaged fixtures differ from baseline `de93bf5264a345826d25e6b499bc968343f31dcb`.

Logs, timing, archived XML, manifests and deltas are under `build/m148/`.
Live reports are under each module's `build/reports/tests/test/` and
`build/test-results/test/`.

## 2026-11-24 M149 standalone Comparison runtime

Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
PowerShell timed the wrapper from the repository root through exit. Four
global workers retained the fork caps of three for JVM and one each for CLI
and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen candidate ran **622 fresh tests** (67 CLI, 390 JVM and 165
checker) in **549.3782257 seconds**, 80.6217743 seconds under the limit,
with exit 0 and zero failures, errors or skips. All 620 M148 identifiers
remain. The coverage delta was two tests.

- `CompileCommandTest.buildsBoxedComparisonSliceAndRunsSeparateJavaConsumer()`
  compares the staged command and public API artifact, checks the exact
  inventory, and runs a separately compiled Java consumer under
  `--limit-modules java.base` with two isolated defining loaders.
- `LanguageLibraryBuilderTest.rejectsMissingOrModifiedComparisonSourceAndPreservesDestination(Path)`
  checks missing and same-length altered Comparison inputs and preservation
  of an existing destination.

The initial precautionary clean command also passed all 622 tests
and staged the compiler, in 904.2923088 seconds. The XML windows show
that the CLI, JVM and checker project tests ran sequentially and
accounted for 880.239 seconds. The builder code is invoked directly
by callers, and M149 changes no Gradle generator or distribution
staging configuration. The incremental completion follows the
[M42 builder precedent](milestone-42-boxed-integer.md). Clean diagnostic
logs and reports are in `build/m149/clean/`.

Both 613-input manifests match SHA-256
`80bb0d72350c0a71c0cf68f2472ae0de041ec3a041df1283ebc7da811a31731c`.
The specification has SHA-256
`9dc41477c500dafcc6adf0a9ba42b087eb9a9f9448d19344591af6d50a3574ea`.
The builder, typed lowered representation and emitter, checked slice
verifier and two test families differ from baseline
`33a01b04e74d0c1b269d12079fe729a9ed20500a`.

Logs, timing, archived XML, manifests and product fingerprints are
under `build/m149/`. Live reports are under each module's
`build/reports/tests/test/` and `build/test-results/test/`.

## 2026-11-24 M150 linked Comparison runtime

Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
PowerShell timed the wrapper from the repository root through exit. Four
global workers retained the fork caps of three for JVM and one each for CLI
and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen candidate ran **625 fresh tests** (68 CLI, 392 JVM and 165
checker) in **458.9685826 seconds**, 171.0314174 seconds under the limit,
with exit 0 and zero failures, errors or skips. All 622 M149 test
identifiers remain. The coverage delta was three tests.

- `CompileCommandTest.linksBoxedComparisonAcrossProcessesAndApplicationLoaders()`
  checks the 30-line Comparison trace in linked classes and a plain JAR
  under `java.base`, shared identity across independent callers and
  isolation in a fresh runtime loader.
- `LanguageLibraryBuilderTest.rejectsUnverifiedComparisonRuntimeBeforeEmission(Path)`
  checks altered class and record bytes, missing, extra and duplicate
  entries, and a binary collision before emission or publication.
- `LanguageLibraryBuilderTest.comparisonStaysEmbeddedWithHistoricalRuntimeProducts(Path)`
  checks private Comparison lowering for the minimal and boxed Integer
  products.

Both 613-input manifests match SHA-256
`c394185aeb667aa0ec8206988e3160caa76d5406d958ce8a43d771bf774c585e`.
The specification has SHA-256
`3a7ea11a61eb17e79f0460f2582158ce82353f3d1766159f2d590a4f2e01ddd2`.
The runtime verifier, scalar lowerer, Java emitter and two test
families differ from baseline `569ccd9c969c35d83309137967be9b55124861db`.

Logs, timing, archived XML, manifests and archive hashes are under
`build/m150/`. Live reports are under each module's
`build/reports/tests/test/` and `build/test-results/test/`.

## 2026-11-24 M151 linked Comparison className and batch exit

Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
PowerShell timed the wrapper from the repository root through exit. Four
global workers retained the fork caps of three for JVM and one each for CLI
and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen candidate ran **626 fresh tests** (69 CLI, 392 JVM and 165
checker) in **479.4634082 seconds**, 150.5365918 seconds under the limit,
with exit 0 and zero failures, errors or skips. All 625 M150 test
identifiers remain. The coverage delta was one test.

- `CompileCommandTest.linkedComparisonBatchExitRunsInClassesAndJars()`
  verifies the 36-line linked oracle in classes, a plain JAR and an
  executable JAR with a manifest runtime classpath. It verifies portable
  execution with both older runtime products, source locations, external
  runtime ownership and the unsupported `className` boundaries.

The existing embedded and shared-runtime Comparison cases keep their
previous oracle and now exercise the seven additional portable lines
for numeric selector effects and failing-arm cutoff.

Both 615-input manifests match SHA-256
`25d1832f7126e5d1177035336f4aeac6b21a20bc1d96c1f33d370ff617f678fb`.
The specification has SHA-256
`7fe0e83b69e5e1e35894fc26cac2ee5ca84cf0198638f29a3618e5beaff72b60`.
The scalar lowerer and existing CLI family differ from baseline
`6644e3c6a300b9cdd957725084664468ce5f5cba`, together with two updates
and two additions to the Comparison fixtures.

Logs, timing, archived XML, manifests and archive hashes are under
`build/m151/`. Live reports are under each module's
`build/reports/tests/test/` and `build/test-results/test/`.

## 2026-11-24 M152 ordered scalar Boolean assertions

Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
PowerShell timed the wrapper from the repository root through exit. Four
global workers retained the fork caps of three for JVM and one each for CLI
and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The frozen candidate ran **629 fresh tests** (70 CLI, 394 JVM and 165
checker) in **465.4178053 seconds**, 164.5821947 seconds under the limit,
with exit 0 and zero failures, errors or skips. All 626 M151 test
identifiers remain. The coverage delta was three tests.

- `CompileCommandTest.orderedBooleanAssertionsCutOffEffectsAndKeepTheOriginalError()`
  checks the exact legacy message and ordered cutoff in embedded and
  boxed-linked application processes under `java.base`.
- `JvmCompilerTest.assertionRequiresScalarBooleanConditionsAndLiteralDescription()`
  checks located rejection and absence of published output.
- `JvmCompilerTest.scalarAssertionFailureIncludesLegacyOperandDetails()`
  checks exact status and operand details on instances of the original
  failure class.

Both 615-input manifests match SHA-256
`c2840f67e6957a9a0bfe22820803d79dc5ecb9a203c40ef642ff27669ca46cdb`.
The specification has SHA-256
`87d73b2acd75e730c15605145b5f4f566cb257ba48e923dc2505eaaee2eeafd1`.
The compiler, scalar lowering and emitter, expression sequencing
and two test families differ from baseline
`ef678faa06bf38625d8edd39736e9eb9010dd5fe`.

Logs, timing, archived XML and manifests are under `build/m152/`.
Live reports are under each module's `build/reports/tests/test/` and
`build/test-results/test/`.

## 2026-11-24 M153 exists assertion text bindings

Windows 11 Pro amd64 build 26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
PowerShell timed the wrapper from the repository root through exit. Four
global workers retained the fork caps of three for JVM and one each for CLI
and checker.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The final frozen candidate ran **631 fresh tests** (71 CLI, 395 JVM and
165 checker) in **536.6683286 seconds**, 93.3316714 seconds under the
limit, with exit 0 and zero failures, errors or skips. All 629 M152
identifiers remain. The coverage delta was two tests.

- `CompileCommandTest.existsAssertionReportsSourceAndStopsBeforeUsingTheBinding()`
  checks the source map, original failure and evaluation cutoff under
  `java.base`.
- `JvmCompilerTest.existsAssertionBindsExactTextForFollowingCodeAndClosures()`
  checks explicit and implicit bindings, snapshot identity after
  reassignment and ordinary closure capture.

The existing assertion boundary test now covers unsupported negative,
mixed, other-domain and class-body binding forms. The superseded full
run was stopped after 144.9641819 seconds when a preceding Boolean
assertion exposed a class-body scope error. The final run completed on
the corrected inputs.

Both 615-input manifests match SHA-256
`e28c7a6f0b39c906141c2515d331576ef42566831af80b7a0edf20f050fbb74a`.
The specification has SHA-256
`bdfdca68e72b511815f57892e115e4314098b819cc1c844acef9bddc6c025d14`.
The scalar lowerer and the CLI and JVM assertion families differ from
baseline `1855e3a32ab99e0fd91d85f94a45b1c323019b05`.

Logs, timing, archived XML and manifests are under `build/m153/`.
Live reports are under each module's `build/reports/tests/test/` and
`build/test-results/test/`.

## 2026-11-24 M154 ordered mixed assertion conditions

Run from the project root on Windows 11 Pro amd64 build 26200,
Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper completed in 531.5319165 seconds with exit 0,
98.4680835 seconds below the 630-second limit. The CLI, JVM and
typechecker ran 72, 396 and 165 tests freshly, for 633 total.
There were zero failures, errors or skips. The previous candidate's
run was canceled after 56.0660335 seconds to restore the legacy
failure detail for the failed Integer test.

All 631 M153 test identifiers remain. The JVM addition checks
interleaved checked bindings, an implicit Integer binding and closure
capture. The CLI addition checks the first failure at each position,
exact source and type or operand details, ordered effects and the
linked original error in class-directory and JAR execution under
`java.base`. The existing boundary test covers located rejection
before emission and publication for out-of-scope shapes.

The 615-input before and after manifests are identical with SHA-256
`5f459018dae7847ddb7fe40538993612e5ab57d9f2da01b0968b27bd4cad7df1`.
The specification SHA-256 is
`20440758f26588726308d2a50ce8b32239b096337886cc891130bb72a657041c`.
The scalar lowerer and existing CLI and JVM assertion test files
differ from baseline `24740a6f28f978d1a569c175a265f847141f688e`.
Logs, timing, archived XML, manifests and probe outputs are under
`build/m154/`.

## 2026-11-24 M155 exact AssertionError catch and throw

Run from the project root on Windows 11 Pro amd64 build 26200,
Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper completed in 534.6094487 seconds with exit 0,
95.3905513 seconds below the 630-second limit. The CLI, JVM and
typechecker ran 73, 397 and 165 tests freshly, for 635 total.
There were zero failures, errors or skips.

All 633 M154 test identifiers remain. The JVM addition checks
source declaration identity, explicit and assertion-originated
failures, rethrow and nested cleanup with disjoint types. The
existing boundary case adds exact type, argument and cleanup
containment checks. The CLI addition checks the checker warning,
source mappings, original uncaught message and actual class and
JAR ownership under `java.base`.

The 615-input before and after manifests match SHA-256
`47a80ee01ca9c14b4a42302b5f2a7c3df33e8e2c51e3a7491942f0c9542aea71`.
The specification SHA-256 is
`fa68db881771d5bec65abdcf5278542e383461c1377186657de119953f7e54c4`.
The JVM IR, lowerer, emitter and the existing typed catch test files
differ from baseline `af50aeb459946a94434798be8abd1ec35ce790e1`.
Logs, timing, archived XML, manifests and probe outputs are under
`build/m155/`.

## 2026-11-24 M156 catchless try/finally

Run from the project root on Windows 11 Pro amd64 build 26200,
Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper completed in 535.3179092 seconds with exit 0,
94.6820908 seconds below the 630-second limit. The CLI, JVM and
typechecker ran 74, 398 and 165 tests freshly, for 637 total.
There were zero failures, errors or skips.

All 635 M155 test identifiers remain. The JVM addition checks
catchless lexical scopes, nested return and both loop transfers,
body failure propagation and cleanup failure replacement. The CLI
addition checks embedded class and JAR execution of the mixed Rank
assertion and cleanup capstone under `java.base`, with source mapping
and the independent catch-type warning. The existing boundary case
covers resource lists and direct control exits from catchless cleanup.

The 615-input before and after manifests match SHA-256
`0c8f73ea5833dedb583a0e1d086301ff372844b458f97c3b8b89b6d318d37b37`.
The specification SHA-256 is
`574f99b0623b1e170effc393acdff89c3be3a93cf9f164efa05ce353fb0758e8`.
The JVM lowerer, emitter and existing try/cleanup test files differ
from baseline `8957d5ce44030dcfe8cd684e9902bcdc97c8f170`.
Logs, timing, archived XML, manifests and probe outputs are under
`build/m156/`.

## 2026-11-24 M157 standalone Comparable runtime

Run from the project root on Windows 11 Pro amd64 build 26200,
Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper completed in 538.4104397 seconds with exit 0,
91.5895603 seconds below the 630-second limit. The CLI, JVM and
typechecker ran 75, 399 and 165 tests freshly, for 639 total.
There were zero failures, errors or skips. The builder runs inside
the application and the Gradle generation and distribution tasks
retain their wiring.

All 637 M156 test identifiers remain. The JVM addition checks pins of
both ordering sources and preserves output on builder rejection.
The CLI addition checks the byte-identical CLI and API products,
the added owner and full entry record, and a separately compiled
Java consumer exercising all four defaults under `java.base`.

The 615-input before and after manifests match SHA-256
`de8f96a4f1dcd5fea6562f178a7d3cdf7ea9a90868a9f1b76482495f762e7113`.
The specification SHA-256 is
`252ed7206478a486c9b862629748ed54e6e6f7cce4c84711b5589e6bbb4cf38a`.
The runtime builder, JVM lowering and emitter, checked projection
accessors and two existing builder test files differ from baseline
`00cf932dd08843f1e9c6ddb669727d443cfba5a2`. Logs, timing, archived
XML, manifests and probe outputs are under `build/m157/`.

## 2026-11-24 M158 standalone ordering extrema

Run from the project root on Windows 11 Pro amd64 build 26200,
Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper completed in 541.1400383 seconds with exit 0,
88.8599617 seconds below the 630-second limit. The CLI, JVM and
typechecker ran 76, 399 and 165 tests freshly, for 640 total.
There were zero failures, errors or skips. The builder remains an
application-invoked task with the same Gradle build wiring.

All 639 M157 test identifiers remain. The CLI addition checks both
extrema in a separately compiled Java consumer under `java.base`,
including virtual equality, the nonreflexive shortcut, virtual
ordering, ties and exact failures. The existing builder families check
the two additional classes, pinned original sources and records.

The 615-input before and after manifests match SHA-256
`00f53d1674bbf7f9900ca58f361671e0933db2b30e502a61e51f9e32aa2230ad`.
The specification SHA-256 is
`74ad2ca987a247a7392bdf43a51b82f0068e43251281d540713b0fb46a86e7ef`.
The builder, checked source access, JVM lowering and emission, and
existing builder test files differ from baseline
`13395574365c406cb4fde8006569d53ecfb4c966`. Logs, timing, archived
XML, manifests and probe outputs are under `build/m158/`.

## 2026-11-24 M159 linked Comparable runtime

Run from the project root on Windows 11 Pro amd64 build 26200,
Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper completed in 546.2168162 seconds with exit 0,
83.7831838 seconds below the 630-second limit. The CLI, JVM and
typechecker ran 77, 400 and 165 tests freshly, for 642 total.
There were zero failures, errors or skips.

All 640 M158 test identifiers remain. The CLI addition checks
linked Comparable dispatch, the erased adapter and runtime ownership
under shared and isolated defining loaders, including class and JAR
execution under `java.base`. The JVM addition checks ordering
inventory and dependency rejection before emission or publication.

The 615-input before and after manifests match SHA-256
`4a5e20fd6f4c71b831d63886a8f60ebd11d994d07e4e9859667d342afca6f365`.
The specification SHA-256 is
`582ff46f16885b8961c8fc17ab10e6179bebed0b5def8c23247c36dd6c7ffed0`.
The runtime verification, JVM lowerer and the existing linkage test
files differ from baseline `bd39b490db01b22f5678e7aacb3bf9188344e5d5`.
Logs, timing, archived XML, manifests and probe outputs are under
`build/m159/`.

## 2026-11-24 M160 linked extrema and asserted ranking

Run from the project root on Windows 11 Pro amd64 build 26200,
Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper completed in 554.0447512 seconds with exit 0,
75.9552488 seconds below the 630-second limit. The CLI, JVM and
typechecker ran 78, 400 and 165 tests freshly, for 643 total.
There were zero failures, errors or skips.

All 642 M159 test identifiers remain. The CLI addition runs the
asserted-ranking fixture with linked directory, plain JAR and
manifest-linked JAR execution under `java.base`, checks source
locations and runtime ownership, and tests a tampered runtime and
the embedded fallback. The existing linkage case adds a closed
extrema function value and homonymous local function.

The 617-input before and after manifests match SHA-256
`95a5f332cc23fd6e1c040ef5728c4cd3fd9c9dcf5d3c2706f1599df5cee858cf`.
The specification SHA-256 is
`72541bed20c06e1fc19decd704a50b9da59b11f104d6486139002a901a657d2f`.
The JVM call lowering, IR and emitter, existing CLI linkage test and
the capstone source and expected output differ from baseline
`30ebd5407e686923632ac25877518070691a8bcf`.
Logs, timing, archived XML, manifests and probe outputs are under
`build/m160/`.

## 2026-11-24 M161 Nothing results

Run from the project root on Windows 11 Pro amd64 build 26200
with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1. The host
has an AMD Ryzen 9 5950X and 64 GiB of RAM.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper completed in 559.5254649 seconds with exit 0,
70.4745351 seconds below the limit. The CLI, JVM and typechecker
ran 79, 401 and 165 tests freshly, for 645 total. There were zero
failures, errors or skips.

All 643 M160 test identifiers remain. The CLI addition compiles
the `nothing-results.ceylon` fixture and launches the class directory
and executable JAR under `java.base`, checking source locations,
effects, cleanup, failure identity, exit and streams. The JVM
addition checks semantic rejection of a value returned from
`Nothing` and located backend diagnostics before emission or
publication for unsupported uses.

The 618-input before and after manifests match SHA-256
`4a49a95859637997f97042af71e2d8a791acd97178b68b70db36f1978143a9bc`.
The specification SHA-256 is
`a83ec6ce608d0a4ceec4e8349ad24d50a54d0b01b945cc3e76cfd358ae43343c`.
Four JVM compiler source files, two Java test files and one Ceylon
fixture differ from baseline `90515419df68aa2b8eb47817ecda2f36dfad0dab`.
The log, wrapper timing, archived XML, input manifests and test
identifier delta are under `build/m161/`.

## 2026-11-24 M161 round 1 correction

Run from the project root on Windows 11 Pro amd64 build 26200
with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1. The host
has an AMD Ryzen 9 5950X and 64 GiB of RAM.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper completed in 557.1535537 seconds with exit 0,
72.8464463 seconds below the limit. The CLI, JVM and typechecker
ran 79, 401 and 165 tests freshly, for 645 total. There were zero
failures, errors or skips. Test identifiers match the first M161
candidate. The JVM regression now also proves rejection of two
abrupt conditional arms behind ordinary argument expressions and
execution of a conditional with one nested abrupt arm.

The revised 618-input before and after manifests both match SHA-256
`fc68d15da3cbd9821ccfb50f66c3b5f51ca645aa7f35e7f5d2b02ea2e226fbdd`.
`ExpressionRegions.java`, `ScalarLowering.java` and
`ConditionalExpressionCompilerTest.java` changed from the first candidate.
The specification SHA-256 remains
`a83ec6ce608d0a4ceec4e8349ad24d50a54d0b01b945cc3e76cfd358ae43343c`.
The log, wrapper timing, archived XML, input manifests and test
identifier delta are under `build/m161/revision-1/`.

## 2026-11-24 M162 original nothing getter

Run from the project root on Windows 11 Pro amd64 build 26200
with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1. The host
has an AMD Ryzen 9 5950X and 64 GiB of RAM.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper completed in 571.9499044 seconds with exit 0,
58.0500956 seconds below the limit. The CLI, JVM and typechecker
ran 80, 402 and 165 tests freshly, for 647 total. There were zero
failures, errors or skips.

All 645 M161 test identifiers remain. The CLI addition compiles
and launches the capstone from a class directory and an ordering-linked
JAR under `java.base`. It checks assertion owner inventory, exact program
streams, separate source map origins and the unaliased failure contract.
The JVM addition checks an unused alias import, an application display
name matching the pinned source, ordinary getters, and rejection before
publication. Existing bootstrap coverage checks the original checked
assertion, and the CLI corruption case verifies pin failure before
publication.

The 620-input before and after manifests match SHA-256
`33c38e4207a563efd9502a3eda73e2fe57765130dff0f70733f33eb719a674de`.
The specification SHA-256 is
`9ab167f6b1aeaa2a837462fd35a65493138493438dc0cc61cb766963a06fb5ab`.
The provenance record SHA-256 is
`2193ea3133931bab392113f3ed241c13dcd753a941aa83ce414b6ddce7590ef6`.
The compiler, tests and one new fixture differ from baseline
`a944bbdeda5e4bf897fc5df24a612ebc3999d86d`. The log, wrapper timing,
archived XML, input manifests, test identifier delta and runtime
digests are under `build/m162/`.

## 2026-11-24 M163 optional reference expressions

Run from the project root on Windows 11 Pro amd64 build 26200
with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1. The host
has an AMD Ryzen 9 5950X and 64 GiB of RAM.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper completed in 587.3065083 seconds with exit 0,
42.6934917 seconds below the limit. The CLI, JVM and typechecker
ran 80, 404 and 165 tests freshly, for 649 total. There were zero
failures, errors or skips.

All 647 M162 test identifiers remain. Two JVM cases cover optional
source-reference joins, exact defaults, evaluation order and identity,
skipped and taken abrupt fallbacks, and located rejection of wider
uses before emission or publication. Two rejection expectations in the
existing stream batch moved to positive execution coverage. The
staged CLI witness also ran under `java.base` with the expected stdout,
empty stderr and exit 0.

The 620-input before and after manifests match SHA-256
`cb7b86897a36930b7648e7353dc0a82789de69f31d35fdc67c85ffc39fc4d55d`.
The specification SHA-256 is
`bb206b5c8729733323da9939d16f505ee01f6f458c8b0cb417852fe65fc572fe`.
One JVM source file and two JVM test files differ from baseline
`ba8d4be8468e390bfa02938e450eaaeaa133acb3`. The log, wrapper timing,
archived XML, input manifests, test identifier delta and CLI witness
are under `build/m163/`.

The first attempt ran 649 tests with one failure from the two obsolete
rejection expectations. Its CLI tests started 167 seconds after launch
while the JVM and checker workers held the four worker slots. The
staged compiler JAR had needed a refresh. The second focused check
confirmed staging was current before the revised timed invocation.
The first attempt's reports and start timestamp are under
`build/m163/first/`.

## 2026-11-24 M164 exhaustive type-case switches

Run from the project root on Windows 11 Pro amd64 build 26200
with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1. The host
has an AMD Ryzen 9 5950X and 64 GiB of RAM.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The first invocation passed all 651 tests with exit 0 in 719.5575244
seconds. Build and staging tasks were current. The JVM and checker
tests started about 1.5 seconds after launch and occupied the four
slots. The CLI's first test started at 168.437 seconds and the CLI
tests took 550.946 seconds. The delayed start accounts for the
89.5575244-second overrun.

The same command on the same frozen inputs passed in 583.1063903
seconds with exit 0, 46.8936097 seconds below the limit. This time
the CLI's first test started at 1.505 seconds. The CLI, JVM and
typechecker ran 80, 406 and 165 tests freshly. Both runs had zero
failures, errors or skips.

All 649 M163 test identifiers remain. Two JVM cases cover exact
type switches, case-local narrowing, lazy arms, argument ordering,
failure cutoff, semantic exhaustiveness and overlap, and located
rejection before publication. Existing singleton cases remain in
the suite. The staged CLI witness ran under `java.base` with the
expected stdout, empty stderr and exit 0.

The 620-input before and after manifests match SHA-256
`a7764053258ec4c46a3f25a38644a8700ceba8fd66f21d54041c1a9850cbb2e7`.
The specification SHA-256 is
`9060ee9e2150521f91d13bce4cb1bd30957a1506c45a31411a6b7dd72212a4de`.
One JVM lowering file and one JVM test file differ from baseline
`77f1c77fc9a8b4af25b78579ba88f31bbf593576`. The log, wrapper timing,
archived XML, input manifests, test identifier delta, test start
offsets and CLI witness are under `build/m164/`. The first run's
evidence is under `build/m164/first/`.

## 2026-11-24 M165 multiple exact catches

Run from the project root on Windows 11 Pro amd64 build 26200
with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1. The host
has an AMD Ryzen 9 5950X and 64 GiB of RAM.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The first invocation passed all 652 tests with exit 0 in 651.7190669
seconds. The CLI's first test started after 128.574 seconds while
the other test workers occupied all four slots. CLI test execution
took 522.981 seconds. The delayed start caused the overrun.

The same command on the same inputs passed in 532.7975393 seconds
with exit 0, 97.2024607 seconds below the limit. The CLI's first
test started after 1.460 seconds. The CLI, JVM and typechecker ran
80, 407 and 165 tests freshly. Both runs had zero failures, errors
or skips.

All 651 M164 test identifiers remain. The new JVM case covers both
exact handlers, identity, unmatched propagation, sibling isolation
and cleanup. The rejection case now checks union and duplicate
catches and an explicit throw relying solely on a sibling handler
within cleanup. The positive source ran from the staged CLI classes
under `java.base` with the expected stdout, empty program stderr
and exit 0.

The 620-input before and after manifests match SHA-256
`37ab4138d028e14e2338f94f3597c3447547aa36b0c32425f6fea06c997ad80d`.
The specification SHA-256 is
`0a3666a0f1c1093997cca0b3b0b24c43610766487a761faf48b0642fab7c45e0`.
One JVM lowering file and one JVM test file differ from baseline
`8471736fbf6be31a85806233158d550e13634a0d`. The log, wrapper timing,
archived XML, input manifests, test identifier delta, test start
offsets and CLI witness are under `build/m165/`. The first run's
evidence is under `build/m165/first/`.

## 2026-11-24 M166 Throwable transport and resource protocols

Run from the project root on Windows 11 Pro amd64 build 26200
with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1. The host
has an AMD Ryzen 9 5950X and 64 GiB of RAM.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper completed in 591.3822399 seconds with exit 0,
38.6177601 seconds below the limit. The CLI, JVM and typechecker
ran 81, 408 and 165 tests freshly, for 654 total. There were zero
failures, errors or skips.

All 652 M165 test identifiers remain. A JVM case verifies checked
identity selection and located rejection of broader Throwable uses.
A staged CLI case compiles and launches the resource protocol fixture
in embedded and explicit runtime modes under `java.base`. It verifies
both native owner placements, private interface slots, a nullable
round trip and non-null cause identity. The existing bootstrap cases
now verify the four declarations and reject modified pins.

The 622-input before and after manifests match SHA-256
`a289c13a3035f7864a64557d7a698a30a9a3a7637532fa4363e14266f0da83a6`.
The specification SHA-256 is
`5500e3ebfef11f0a4c59f17e0284b465dcd462aee5f5ca21fa0687f7821f5cad`.
The provenance SHA-256 is
`37b92353a8c7d403f3472f03ac522433dccc817a1e5576a8531d98678be8d47e`.
The compiler sources, three test files and one new Ceylon fixture
differ from baseline `16188cf5008e1179074468cdd104815151423782`.
The log, wrapper timing, archived XML, focused reports, input
manifests, test identifier delta and start offsets are under
`build/m166/`.

## 2026-11-24 M167 single Destroyable resource

Run from the project root on Windows 11 Pro amd64 build 26200
with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1. The host
has an AMD Ryzen 9 5950X and 64 GiB of RAM.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper completed in 601.5914375 seconds with exit 0,
28.4085625 seconds below the limit. The CLI, JVM and typechecker
ran 81, 410 and 165 tests freshly, for 656 total. There were zero
failures, errors or skips.

All 654 M166 test identifiers remain. Two JVM cases verify acquisition
and cleanup on fallthrough, return, loop transfer and failure. An
observer under `java.base` verifies cleanup-only failure, suppression
identity and self-suppression prevention. Located diagnostics preserve
deferred resource-form boundaries. The staged CLI also typechecked,
compiled and ran a direct resource application under `java.base`.

The 623-input before and after manifests match SHA-256
`69e022f492abde4deb2cd4df2b60a4f2aa059832e79a2729b9d3528d3d80dd92`.
The specification SHA-256 is
`738e0a9feb996a4850ba5af3cf0ae585e51e48e281f327b69ed5916fce31836e`.
One checker source, one JVM lowering source, one JVM test and one
new fixture differ from baseline `23d69815492922049a6fcf0ce7ba335f48b4c8ba`.
The log, wrapper timing, archived XML, focused reports, input
manifests, test identifier delta and start offsets are under
`build/m167/`.

## 2026-11-24 M168 single Obtainable resource

Run from the project root on Windows 11 Pro amd64 build 26200
with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1. The host
has an AMD Ryzen 9 5950X and 64 GiB of RAM.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The first invocation passed all 657 tests with exit 0 in
741.2795881 seconds. The other test workers filled the four slots.
CLI's first test started at 170.302 seconds and CLI execution
took 570.816 seconds. The delayed start caused the overrun.

The same command on the same frozen inputs passed in 597.9840541
seconds with exit 0, 32.0159459 seconds below the limit. The CLI's
first test started after 1.523 seconds. The CLI, JVM and typechecker
ran 81, 411 and 165 tests freshly. Both runs had zero failures,
errors or skips.

All 656 M167 test identifiers remain. One JVM case verifies receiver
reuse, one evaluation, normal and failed obtain, release on body
failure, and skipped release after failed expression or obtain.
The resource rejection case now checks union carriers, lists and
saved or factory-produced Destroyable values. The staged CLI witness
matched its output under `java.base` with exit 0 and empty stderr.

The 623-input before and after manifests match SHA-256
`27913f7b7b5de4d307efc98a02fa1df756be3cd337a2d7f3b224cbf4bc1b1830`.
The specification SHA-256 is
`d2e5f8ea9511a5706e20e862810c9a513e77bc00dcc87d3ab8c52818b4faa167`.
One checker source, one JVM lowering source and one JVM test file
differ from baseline `fb6c17d53df7720b425dcb7cac4b96da63c1112e`.
The log, wrapper timing, archived XML, input manifests, test identifier
delta and start offsets are under `build/m168/`. The first
run is archived under `build/m168/first/`.

## 2026-11-24 M169 ordered resource lists

Run from the project root on Windows 11 Pro amd64 build 26200
with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1. The host
has an AMD Ryzen 9 5950X and 64 GiB of RAM.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The first invocation passed all 658 tests with exit 0 in
740.7845675 seconds. The other test workers filled the four slots.
The CLI's first test started after 169.430 seconds and CLI execution
took 571.187 seconds. The delayed start caused the overrun.

The same command on the same frozen inputs passed in 597.6811102
seconds with exit 0, 32.3188898 seconds below the limit. The CLI's
first test started after 1.507 seconds. The CLI, JVM and typechecker
ran 81, 412 and 165 tests freshly. Both runs had zero failures,
errors or skips.

All 657 M168 test identifiers remain. One JVM case exercises lexical
resource bindings, early return, failing argument, constructor and
obtain, and ordered suppression by reference. The existing rejection
case now checks nonfinal and multiple Obtainables. The staged CLI
compiled and ran an ordered list under `java.base`.

The 624-input before and after manifests match SHA-256
`d45036211699578043f3040adf5aa53845c91d83ad5a0bc72331fdcd31fc964a`.
The specification SHA-256 is
`fd2dd8508f573ebc10991fc3c82fa555b9d65694cef60d019cc40e445ab5e3dd`.
One JVM lowering source, one JVM test file and one new Ceylon fixture
differ from baseline `6ad88f7b8fa83b105a24a072501d21c4881e39a8`.
The log, wrapper timing, archived XML, input manifests, test identifier
delta and start offsets are under `build/m169/`. The first
run is archived under `build/m169/first/`.

## M170 packaged R3 witness

Run on 2026-11-24 from the project root on Windows 11 Pro amd64
build 26200 with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
The host has an AMD Ryzen 9 5950X and 64 GiB of RAM.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The first invocation exited 0 in 601.0565489 seconds, 28.9434511
seconds below the limit. It ran 82 CLI, 412 JVM and 165 typechecker
tests freshly, with zero failures, errors or skips. The CLI's first
test started 1.492617 seconds after wrapper start.

All 658 M169 test identifiers remain. The added CLI test compiles
one embedded and one verified-runtime-linked artifact, runs a common
trace in five launch forms under `java.base`, and checks class-entry
digests, native ownership and source maps. The class inventory,
symbolic closure and R3 representative scope are recorded in the
[milestone record](milestone-170-packaged-r3-witness.md).

The 626-input before and after manifests match SHA-256
`513ed502658bd196608f90ca4eb8c00adfb8c3090ac623b65e6be92d595efaa0`.
The specification SHA-256 is
`41061ce6da00e2ce287462f498677a08ea12eb42faad3eacce118551bb468647`.
One CLI test file and two new fixtures differ from baseline
`c8c977385ce1167a93e88806ebf96f3cdd361dca`. The wrapper log, timing,
archived XML, input manifests and test identifier delta are under
`build/m170/`.

## M171 trusted JVM leaves

Run on 2026-11-24 from the project root on Windows 11 Pro amd64
build 26200 with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
The host has an AMD Ryzen 9 5950X and 64 GiB of RAM. A PowerShell
stopwatch timed the wrapper through exit.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The first invocation exited 0 in **991.570407 seconds**, 361.570407
seconds over budget. Regeneration and staging completed. CLI, JVM and
checker test tasks each executed freshly and passed 83, 413 and 167 tests,
for 663 passes with zero failures, errors or skips. The three projects
first ran tests +15.996425, +534.879425 and +885.472425 seconds after
wrapper start, with serial project scheduling. Both 630-input manifests
match SHA-256 `b9f1b1d1e3d99f8104fd2d4c01735d810ed1d7eba066e4b45e80881537d858b8`.
The wrapper log, XML, freeze, input and test deltas, and start offsets
are in `build/m171/serial/`.

All 659 M170 test identifiers remain. The four additions verify a real
linked CLI and independent Java launch, missing or altered trusted library
inputs, JVM-body pairing in the presence of same-named JS implementations,
and source diagnostics for incompatible bodies and platform member shapes.
The [milestone record](milestone-171-trusted-jvm-leaves.md) describes the
JAR contents, bytecode and linkage evidence.

Project-level parallel scheduling is enabled in the revised candidate.
The global four-worker limit, per-task test-fork limits, JUnit configuration,
commands and test selection are retained.

The same clean wrapper command exited 0 in **567.4480257 seconds**,
62.5519743 seconds under budget. All 27 actionable tasks executed. The
83 CLI, 413 JVM and 167 checker tests passed freshly with zero failures,
errors or skips. The three projects started at +13.533190, +14.000190
and +12.475190 seconds, respectively. The four additions and all 659
baseline test identifiers match the serial candidate's evidence.

The revised 631-input before and after manifests match SHA-256
`c82c9c3d7eb3f669c39328dc60f144a2a68ca4f66f63a2534c4f3979788a3a86`.
They include `gradle.properties` SHA-256
`4d88f1149763506903e5befe822de183fc0e3b9168e0c7a01654707e87a891a0`.
The milestone specification SHA-256 is
`2bfd73714ea5ad51490f476929119678f8c24407333d8dc72c1e037df12f03bd`.
The wrapper log, XML reports, input and test deltas, and start offsets
are under `build/m171/`.

## M172 linked nullable Iterator

Run on 2026-11-24 from the project root on Windows 11 Pro amd64
build 26200 with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
The host has an AMD Ryzen 9 5950X and 64 GiB of RAM.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The first clean wrapper invocation exited 0 in **578.5651481 seconds**,
51.4348519 seconds under budget. All 27 actionable tasks executed. CLI,
JVM and checker ran 84, 413 and 167 tests freshly for 664 passes, with
zero failures, errors or skips. Their first tests started at +11.609078,
+12.011078 and +10.666078 seconds respectively.

All 663 M171 test identifiers remain. The added CLI test builds and links
the independent producer and consumer JARs, compiles a separate Java
observer and producer, launches with `java.base`, checks ABI and defining
owners, and tests missing, incompatible and duplicate runtime inputs.

The 637-input before and after manifests match SHA-256
`de96cf998c45eaa3daecf0ab752237999271e6c41c4d8c9d550925133bfe9e6b`.
The specification SHA-256 is
`0504a685cc1f198e66511c5ff9883e43c5bca4d838181dc3b09bc08893abb99e`.
The wrapper log, XML reports, input and test deltas and task start
offsets are under `build/m172/`.
[M172 milestone record](milestone-172-linked-iterator.md)


## M173 runtime and system JVM objects

Run on 2026-11-24 from the project root on Windows 11 Pro amd64
build 26200 with Eclipse Temurin 25.0.4.1+1-LTS and Gradle 9.2.1.
The host has an AMD Ryzen 9 5950X and 64 GiB of RAM. The stopwatch
measured the wrapper through exit.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The initial clean wrapper exited 0 in **713.2372377 seconds**, 83.2372377
seconds over budget. All 27 actionable tasks executed. CLI, JVM and
checker ran 85, 413 and 169 tests freshly with zero failures, errors or
skips. Their first tests started at +17.731328, +18.478328 and +16.501328
seconds respectively. All 664 M172 test identifiers remain. The CLI
addition took 9.585 seconds and the two checker additions took 3.877 and
5.452 seconds. They cover the independently linked runtime, the checked
native merge, and the invalid or missing JDK binding diagnostics.

Compared with M172, the summed times of existing CLI, JVM and checker
cases rose by 21.0%, 45.8% and 44.8%. The late CLI worker sample showed
active bootstrap analysis. The first attempt and its timing comparison
are archived under `build/m173/over-budget/`, including XML reports,
task start times and the worker stack.

The 642-input manifests match SHA-256
`6350f3148478da3c3347c87edb9c41d75196cda42ad0161a71e95a499509b15b`.
The approved specification SHA-256 is
`7511d617433b1e57c8e27295a6f422222659264ab37d278c1c6ffdf91cfcb47c`.
[M173 milestone record](milestone-173-runtime-system.md)


A nearby paired check ran the same three existing cases in the frozen
M172 source-only checkout and M173. Both wrappers exited 0. The
M172 and M173 case durations were 26.943 and 23.786 seconds for CLI
Comparison linkage, 18.639 and 16.618 seconds for JVM frontend
failures, and 6.661 and 6.278 seconds for the checker batch. The M172
clean report recorded 14.588, 9.792 and 1.928 seconds for those cases.
The paired check did not reproduce a candidate-specific slowdown on its
three cases. Its command, timings and XML are in
`build/m173/timing-control/` and `build/m173/timing-control.ps1`.
The next clean run uses the same frozen candidate.


The unchanged retry exited 0 in **694.4905499 seconds**, 64.4905499
seconds over budget. All 27 actionable tasks executed. The same 667 test
identifiers passed freshly with zero failures, errors or skips. The last
test cases in CLI, JVM and checker finished at +694.265131, +568.127131
and +178.988131 seconds. Both input manifests match the initial
642-file manifest. The retry is archived in `build/m173/over-budget-retry/`.

A separate profiling control alternated default HotSpot, C1-only
(`-XX:TieredStopAtLevel=1`), and C1 with Serial GC on the staged
source-launch compiler. All 18 launches passed with matching compiled
class hashes by case. The mean wall times in seconds follow.

| Real CLI source launch | Default | C1 | C1 and Serial GC |
| --- | ---: | ---: | ---: |
| Embedded stream | 3.801 | 4.162 | 4.061 |
| Linked Comparison | 3.549 | 4.007 | 3.946 |
| Linked runtime and system | 3.685 | 4.096 | 3.976 |

Both trial settings increased the sampled durations. Commands,
per-process timings and outputs are under
`build/m173/source-launch-profile.ps1` and
`build/m173/source-launch-profile-v2/`. The clean-suite timing gate is
open. The host-level cause remains unresolved.


### 2026-11-24 M173 round 1 fixes

The revised candidate uses the same clean offline command and host and
exited 0 in **608.7177126 seconds**, 21.2822874 seconds under budget.
All 27 actionable tasks executed. CLI, JVM and checker ran 85, 413 and
169 tests freshly with zero failures, errors or skips. All 667 identifiers
match the previous attempts, including all 664 M172 identifiers. The
new runtime case now tests rejection of altered ordinary bootstrap
headers for both objects against a genuine runtime artifact.

Each used older runtime fixture product is prepared once per CLI test
class and copied to a private file for each consumer. The dedicated
builder checks and packaged Java runs still execute freshly. Ten
stream failure permutations use the public command helper with the
same diagnostics and publication assertions. The stream regression
still launches a compiler subprocess for successful builds, representative
ordinary errors and all corrupted-bootstrap checks.

Compared with the unchanged retry, wrapper elapsed time fell by
85.7728373 seconds. The CLI class-duration sum fell from 681.370 to
590.276 seconds and the stream regression fell from 77.209 to 60.681.
The last test cases in CLI, JVM and checker finished at +608.521514,
+591.590514 and +197.455514 seconds. These are comparisons of two
complete runs.

The matching 642-input manifests have SHA-256
`2fd5548f49d1ccf95f25a6487de3723ff5e4e1efa3650f69e332f15829761803`.
Build inputs that differ from the previous candidate are the bootstrap
loader, runtime-object source lookup and CLI test class. The wrapper,
XML reports, test identifiers and duration comparison are under
`build/m173/round2/`.

## M174 Boolean cases and reified iterator helpers

On 2026-11-24 the clean validation used Windows 11 Pro amd64 build 26200,
Temurin 25.0.4.1+1-LTS, Gradle 9.2.1, an AMD Ryzen 9 5950X and 64 GiB RAM.
The PowerShell stopwatch timed the entire wrapper through exit.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The first run exited 1 in **646.4009973 seconds**. All 27 actionable tasks
executed. CLI, JVM and checker ran 86, 414 and 169 cases. The CLI inventory
test failed with a 200-versus-201 source count. All other cases passed.
The 667 M173 test identifiers remain, with two additions for nominal
runtime linkage and pinned input rejection. The new CLI case took
10.829 seconds. Relative to the M173 run of 608.7177126 seconds, existing
CLI case times increased by about 28.2 summed seconds. JVM and checker
case times increased by about 25.7 and 3.9 summed seconds. These are
complete-run comparisons and include host variation. The failed
660-input manifest is
`73e852c53d4652a9edb33b2850180a9c3129f4c97e094627d8585ff0346a2509`.
Wrapper logs and XML are under `build/m174/initial/`.

### 2026-11-24 M174 revised validation

The focused bootstrap, nominal and packaged distribution checks passed
in 23 seconds after the inventory assertion fix. The same clean wrapper
exited 0 in **556.4269148 seconds**, 73.5730852 seconds under budget.
All 27 actionable tasks executed. CLI, JVM and checker ran 86, 414 and
169 tests freshly with zero failures, errors or skips. All 667 preceding
identifiers remain. The new CLI linkage case took 9.980 seconds, and the
new JVM builder input rejection test took 0.075 seconds.

The matching 660-input manifests have SHA-256
`dac011581190f84ad7c9bbf9decf320558fb1e17fb7a24e17f051951991445d1`.
The wrapper, XML reports, input and test identifier deltas are in
`build/m174/coordinator/`. The module reports are under each module's
`build/test-results/test/` and `build/reports/tests/test/`.

## M175 Character across the mixed runtime and iterator boundary

The first frozen build ran on Windows 11 Pro amd64 build 26200, Temurin
25.0.4.1+1-LTS, Gradle 9.2.1, an AMD Ryzen 9 5950X and 64 GiB RAM. Its
PowerShell stopwatch timed the entire canonical wrapper through exit.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

On 2026-11-24 the first run exited 0 in **642.3381666 seconds**, exceeding
the 630-second budget by 12.3381666 seconds. It executed all 27 tasks.
CLI, JVM and checker ran 87, 415 and 169 tests respectively. All 671
passed, including every preceding test identifier. The Character CLI
case cost 19.712 seconds and the builder rejection case cost 0.030
seconds. Compared with M174's successful run, the same existing tests
cost 64.352 additional summed seconds in CLI, 316.467 in JVM and 48.206
in the checker. Active Java workers accumulated CPU through the tests.
The timing comparison shows a broad slowdown across modules. Its
underlying host mechanism remains undetermined.

The first 669-input manifest SHA-256 is
`47b7ffd6e380bda85dd9210c060a0dc3edb0e6b311b55d84bc9d8cc0acf68f11`.
The wrapper, XML and identifier deltas are in `build/m175/initial/`.
An isolated collection probe then exposed an exception in the new
protocol lookup for a union receiver. The fix and the new assertion in
the existing Character test require fresh validation.

### 2026-11-24 M175 lookup regression validation

The corrected lookup also passed the canonical clean wrapper. It exited
0 in **582.5201366 seconds** with 87 CLI, 415 JVM and 169 checker tests.
All 671 cases passed and every M174 identifier remained. The 669-input
manifest SHA-256 was
`28b27cd21769daff052331bf6f1a4da306af4f2bf6a40d4fe58e1535841e819f`.
Input, timing and XML evidence are in `build/m175/lookup-fix-only/`.
The deployed runtime payload is unchanged. The revised compiler
subsequently needed the hash-width fix found in independent review.

### 2026-11-24 M175 hash-width validation

The focused Character and builder tests passed in 24 seconds. The final
canonical clean wrapper exited 0 in **586.1903982 seconds**, 43.8096018
seconds under budget. All 27 actionable tasks executed. CLI, JVM and
checker ran 87, 415 and 169 tests respectively. All 671 passed without
failure, error or skip, and every M174 test identifier remained. The
Character linkage test including the union and hash regressions took
18.513 seconds. The builder rejection test took 0.019 seconds.

The matching 669-input manifests have SHA-256
`20f35670ef5a419443c3c238d0e233afc7a9e22c80151ea962ec4593f078d58c`.
The wrapper, input and test identifier deltas, and XML archive are under
`build/m175/coordinator/`. The module reports are under
`build/test-results/test/` and `build/reports/tests/test/` in each module.

## M176 shared Empty and native Callable

On 2026-11-24 the initial frozen run used Windows 11 Pro amd64 build 26200,
Temurin 25.0.4.1+1-LTS, Gradle 9.2.1, an AMD Ryzen 9 5950X and 64 GiB RAM.
A PowerShell stopwatch timed the whole wrapper through exit.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in 576.1589724 seconds with all 27 actionable tasks
executed. CLI, JVM and checker ran 88, 416 and 169 cases. All 673 passed
and retained all 671 M175 case identifiers. The initial Empty CLI check
took 13.477 seconds, and the new JVM input rejection took 0.045 seconds.
The matching 678-input manifests have SHA-256
`2bf78941a8f4b84adc058f8d71de5c2eedb3fbf14ec5753f584d7a69fc539dfa`.
Its wrapper log and reports are under `build/m176/coordinator/initial-completion/`.
The isolated application and a direct cursor probe subsequently exposed an
anonymous cursor carrier mismatch and a dependency on spelling Finished to
select its owner. Both cases were corrected before final validation.
[Implementation and focused evidence](milestone-176-empty-sequence.md#2026-11-24-initial-clean-validation-and-iterator-transport-fix)

### 2026-11-24 M176 final completion validation

The same clean wrapper and JDK 25 environment exited 0 in **576.5488392
seconds**, 53.4511608 seconds below the limit. All 27 actionable tasks
executed. CLI, JVM and checker ran 88, 416 and 169 tests. All 673 passed
without failures, errors or skips, retaining every M175 test identifier.
The revised Empty CLI test including the standalone application took
14.864 seconds. The builder input rejection test took 0.045 seconds.

The matching 679-input manifests have SHA-256
`325b624e3b4014f7564cb852c0e0184ea4be1183962c7fd8d94361bbc9b13662`.
The wrapper log, input and test identifier deltas and archived XML are under
`build/m176/coordinator/round-1-completion/`.

### 2026-11-24 M176 private sequence fix validation

The canonical clean wrapper and JDK 25 environment above exited 0 in
**577.3562772 seconds**, 52.6437228 seconds below the limit. It executed all
27 actionable tasks. CLI, JVM and checker ran 88, 416 and 169 tests. All
673 passed without failure, error or skip. Every M175 test identifier
remains. The expanded Empty CLI case including the mixed application took
18.431 seconds. The builder input rejection case took 0.060 seconds.

The matching 680-input manifests have SHA-256
`20478c1e7def94bf41e6531fd90b070d59d3c85a879dd001501aa9648c6878db`.
The log, test identifier comparison and XML archive are under
`build/m176/coordinator/round-2-completion/`.
[Private sequence fix](milestone-176-empty-sequence.md#2026-11-24-independent-round-1-and-private-sequence-fix)

### 2026-11-24 M176 Empty guard fix validation

The same canonical clean wrapper and JDK 25 environment exited 0 in
**575.964425 seconds**, 54.035575 seconds below the limit. It executed all
27 tasks. CLI, JVM and checker ran 88, 416 and 169 tests. All 673 passed
without failures, errors or skips, retaining every M175 identifier. The
Empty CLI case including the guard regressions took 18.479 seconds. The
builder input rejection case took 0.051 seconds.

The matching 680-input manifests have SHA-256
`278bde13a60a30ba68ff746e18eac39703f344a51528dbe752b102ff39c9ccff`.
The log, test identifier comparison and archived XML are under
`build/m176/coordinator/round-3-completion/`.
[Empty guard fix](milestone-176-empty-sequence.md#2026-11-24-independent-round-2-and-empty-guard-fix)

### 2026-11-24 M176 public List transport fix validation

The same canonical clean wrapper and JDK 25 environment exited 0 in
**580.7835131 seconds**, 49.2164869 seconds below the limit. It executed all
27 tasks. CLI, JVM and checker ran 88, 416 and 169 tests. All 673 passed with
no failures, errors or skips, retaining every M175 test identifier. The
expanded Empty CLI case took 20.207 seconds and the builder input rejection
case took 0.061 seconds.

The matching 680-input manifests have SHA-256
`b30bda18883c28bc52f1427c620f260b89ca1b13de13cea329bf564e34ba91c7`.
The log, test identifier comparison and archived XML are under
`build/m176/coordinator/`.
[Public List transport fix](milestone-176-empty-sequence.md#2026-11-24-independent-round-3-and-public-list-transport-fix)

### 2026-11-24 M177 completion validation

From the project root on Windows 11 `10.0.26200` with Gradle 9.2.1 and
Temurin `25.0.4.1+1`, the timed wrapper ran the complete clean offline check.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **613.8715272 seconds**, 16.1284728 seconds below
the limit, and executed all 27 actionable tasks. CLI, JVM and checker ran
89, 416 and 169 tests. All 674 passed with zero failures, errors and skips.
The new CLI case took 18.586 seconds. It covers linked native Tuple
construction, Integer and Character descriptors, ordinary private Tuple
reads in the same application, and product rejection. All 673 M176 test
identifiers remain.

The matching frozen 687-input manifests have SHA-256
`c5c7e53f01b93597c456ab513ac11bab4bb7312fbf9b2d650ad612b4e3a05624`.
The wrapper log, timing, test identifier delta and XML archives are under
`build/m177/coordinator/round-1-completion/`.
[Implementation and product replay](milestone-177-one-element-tuple.md)

### 2026-11-24 M177 private representation fix validation

The same clean offline wrapper and JDK 25 environment exited 0 in
**619.0117047 seconds**, 10.9882953 seconds below the limit. It executed
all 27 actionable tasks. CLI, JVM and checker ran 89, 416 and 169 tests.
All 674 passed without failures, errors or skips. The expanded Tuple CLI
case took 20.054 seconds. It adds typed private sequence and cursor
controls, line-located rejection of unsupported public operations, and
private one-item slicing and traversal within the mixed public application.
All M176 and round-1 test identifiers remain.

The matching 687-input manifests have SHA-256
`c39d45191429e88d4c4006ea5b7a6becf433c83a5bec32b197fc6791ed0d0b64`.
The wrapper log, timing, test identifier delta and XML archive are under
`build/m177/coordinator/`.
[Review and representation fix](milestone-177-one-element-tuple.md#2026-11-24-independent-round-1-and-representation-fix)

### 2026-11-24 M178 completion validation

The same clean offline wrapper on Windows 11 `10.0.26200` with Gradle 9.2.1
and Temurin `25.0.4.1+1` exited 0 in **619.2856475 seconds**, 10.7143525
seconds below the limit. It executed all 27 actionable tasks. CLI, JVM and
checker ran 89, 416 and 169 tests. All 674 passed with no failures, errors or
skips, retaining every M177 case identifier.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The extended CLI case took 19.865 seconds. It reuses one runtime build,
producer and consumer compilation, observer process, and standalone
application run for the Tuple and emptyOrSingleton witnesses. It adds both
optional branches, one evaluation per branch, identity and common public
sequence checks, bytecode calls to the original owner, wrong element and
missing owner rejections. The existing Empty/Callable, Character and mixed
private regression checks remain.

The matching 694-input manifests have SHA-256
`b5330693531003b91702d71a5d8f20737e141ff58fc58e220d084dab0ab0dc2b`.
The wrapper log, timing, test identifier delta and XML archives are under
`build/m178/coordinator/round-1-completion/`.
[Implementation and replay](milestone-178-empty-or-singleton.md)

### 2026-11-24 M178 corrected candidate over-budget run

The canonical clean offline wrapper exited 0 in **643.7432608 seconds**
and ran all 27 tasks. All 674 tests passed with the same identifiers.
The corrected 694-input manifests match SHA-256
`833a32d9721f919baaba38c8a630cc6f6a83ef7952d654f332de60ddb55a2a73`.
At 630 seconds only the CLI test task was still running. Compared with the
previous run, summed CLI XML durations rose by 24.944 seconds. The expanded
case accounted for 2.076 seconds of that increase. Unchanged CLI cases
showed increases of up to 4.161 seconds, and summed JVM XML durations across
its parallel workers rose by 207.939 seconds. The timing differences were
distributed across unchanged behavior families. The run was over budget.

The wrapper output, reports and per-case timing comparison are archived at
`build/m178/coordinator/round-2-over-budget/`.

### 2026-11-24 M178 public Empty widening validation

The retry of the same frozen clean offline command and JDK 25 environment
exited 0 in **625.5973674 seconds**, 4.4026326 seconds below the limit. All
27 tasks executed. CLI, JVM and checker ran 89, 416 and 169 tests, all
passing without errors, failures or skips. The expanded CLI case took
23.793 seconds. It checks forwarding the guarded Empty to a common reader,
direct Empty parameters and literals, and an application-local widened
binding alongside private sequence use. All 674 prior identifiers remain.

The before and after manifests match the corrected 694-input candidate
at SHA-256 `833a32d9721f919baaba38c8a630cc6f6a83ef7952d654f332de60ddb55a2a73`.
The wrapper log, timing, XML reports and case comparison are under
`build/m178/coordinator/`.
[Review and representation fix](milestone-178-empty-or-singleton.md#2026-11-24-independent-round-1-and-public-empty-widening-fix)

### 2026-11-25 M179 suite runtime

On ESPERANZA, Windows 11 Pro 10.0.26200 with a Ryzen 9 5950X,
Temurin 25.0.4.1+1-LTS and Gradle 9.2.1, the canonical clean
wrapper exited 0 in **562.5892125 seconds**. All 27 actionable
tasks and all 674 prior test identifiers executed freshly.
CLI ran 89 tests, JVM 416 and typechecker 169. There were no
failures, errors or skips.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

M179 recovered 63.008 seconds against the accepted M178 run and
left 67.411 seconds against the project limit. This round missed
the batch target by 2.589 seconds. The 16 stream packaging cases
kept every generated program and JAR run and exercised both
compiler modes through the same CLI command in process. Their
summed case durations fell by 65.084 seconds. The linked runtime
builders, independent source-launched library compiles, jar and
javac tooling, isolated execution, corrupted distribution inputs,
located diagnostics and output-preservation assertions all remain.

The matching 694-input manifests have SHA-256
`0d8a883ad9a9f4f4d7c86e8f345cdb2597d4859457ec240ec086d1b1d7cab542`.
The timestamped wrapper log, test counts and identifiers, module
XML reports and affected-case comparison are under
`build/m179/round-1/`. The focused measurements, retained
coverage and scheduler observations are recorded separately.
[M179 measurements and validation](milestone-179-suite-runtime.md)

### 2026-11-25 M179 final clean validation

The second run used the canonical clean offline command and host
above. It exited 0 in **557.4902437 seconds**. All 27 actionable
tasks executed. The 89 CLI, 416 JVM and 169 typechecker tests all
passed without failures, errors or skips. The **674** identifiers
match M178 and the first M179 round.

The final run saved 68.107 seconds against M178 and 5.099 seconds
against M179 round 1. It met the 560-second target by 2.510 seconds
and left 72.510 seconds against the project limit. The CLI finished
9.743 seconds earlier than round 1. The JVM then finished last,
4.351 seconds after the CLI. The second change moved eight
ordinary application builds in the Nothing and resource cases to
the direct CLI command. The R3 source launch, 14 child program
launches and six JAR tools in those five cases all remained. Their
canonical duration sum dropped from 35.921 to 21.854 seconds.

The matching 694-input manifests have SHA-256
`6e2fa40d1fe29e55a1a2bdbd68b562061819d4b3bbc4d6db8c768e99dc558adb`
and the only changed test input is `CompileCommandTest.java`.
Commands, counts, XML reports, input and test identifier manifests
and timing comparisons are archived at `build/m179/round-2/`.
[M179 final validation](milestone-179-suite-runtime.md#2026-11-25-final-frozen-clean-validation)

### 2026-11-25 M180 Singleton clean validation

On Windows 11 build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle
9.2.1, the wrapper exited 0 in **551.579505 seconds** with all 27
actionable tasks executed.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **676** fresh tests passed (90 CLI, 417 JVM and 169 typechecker)
with no failures, errors or skips. The CLI Singleton case took 18.014
seconds and the builder input rejection case took 0.112 seconds.
All 674 predecessor identifiers remain. The final run finished 78.420
seconds below the 630-second limit. The canonical outputs and timing
logs are under `build/m180/completion/`, with XML also in each module's
`build/test-results/test/`. The 700-input before and after manifests
match SHA-256 `a768eeae27953d145d2cabb84779a8e2594ccff4bcd23955a34582ac88587722`.

The first candidate was stopped at 93.626 seconds when review identified
the missing private helper bindings. Its log and manifest remain under
`build/m180/interrupted/`. The final run covers the unused result, the
unread parameter and the located diagnostic when one helper would mix
the two representations.
[M180 implementation and validation](milestone-180-singleton.md)

### 2026-11-25 M181 optional Singleton clean validation

On Windows 11 build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1, the wrapper exited 0 in **562.9731517 seconds**.
All 27 actionable tasks executed.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **678** fresh tests passed (91 CLI, 418 JVM and 169 typechecker)
with no failures, errors or skips. All 676 predecessor identifiers
remain. The optional cross-artifact case took 15.225 seconds and
the builder source and descriptor rejection case took 0.040 seconds.
The run finished 67.027 seconds under the 630-second limit. Wrapper
logs, XML, suite counts and test inventories are in `build/m181/completion/`.
The 706-input before and after manifests match SHA-256
`0492b0f1d125c76c674d47c3019bb14e4315179519edfbbf57cf32136854ef40`.
[M181 implementation and validation](milestone-181-optional-singleton.md)

### 2026-11-25 M182 fixed-unary Callable clean validation

On Windows 11 build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1, the wrapper exited 0 in **583.8350774 seconds**.
All 27 actionable tasks executed.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **680** fresh tests passed (92 CLI, 419 JVM and 169 typechecker)
with no failures, errors or skips. All 678 predecessor identifiers
remain. The independent callable artifact case took 19.877 seconds
and the builder pin rejection case took 0.011 seconds. Total time
was 46.165 seconds under the limit. Wrapper logs, XML, suite counts
and test inventories are in `build/m182/completion/`. The 713-input
before and after manifests match SHA-256
`d820beae9234a0e3ad42ea0585fd9a02ae3bdee49cc494a1d1e20fc87098935e`.
[M182 implementation and validation](milestone-182-fixed-unary-callable.md)

### 2026-11-25 M182 corrected fixed-unary Callable clean validation

After independent review identified the property invocation gap, the
corrected candidate ran on Windows 11 build 26200, Ryzen 9 5950X,
Temurin 25.0.4.1+1 and Gradle 9.2.1. The wrapper exited 0 in
**581.6924375 seconds**. All 27 actionable tasks executed.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **680** fresh tests passed (92 CLI, 419 JVM and 169 typechecker)
with zero failures, errors or skips. The callable CLI case now covers
both direct property spellings and aliased invocation with a receiver
evaluation count. It took 20.175 seconds, and the builder rejection
case took 0.018 seconds. All 678 predecessor identifiers remain.
The wrapper finished 48.308 seconds below the limit. Reports,
logs and test inventories are in `build/m182/round-2/`. The 713-input
before and after manifests match SHA-256
`2a104f925abd03d713068a158fe950e993f74dcdd32fb917f54c3bce6e1070ac`.
[M182 corrected validation](milestone-182-fixed-unary-callable.md#2026-11-25-corrected-validation)

### 2026-11-25 M183 eager Singleton.map clean validation

On Windows 11 build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1, the wrapper exited 0 in **597.3184236 seconds**.
All 27 actionable tasks executed.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **681** fresh tests passed (93 CLI, 419 JVM and 169 typechecker)
with no failures, errors or skips. All 680 predecessor identifiers
remain. The new eager Singleton.map CLI case took 21.320 seconds.
The clean run finished 32.682 seconds below the limit. Logs, reports
and test inventories are in `build/m183/completion/`. The 718-input
before and after manifests match SHA-256
`b2c5c28ce4ceb67485004bbbc8ab8b8c9b960f13a15466b0a0e89df55f9ca6d8`.
[M183 implementation and validation](milestone-183-singleton-map.md)

### 2026-11-25 M183 corrected eager Singleton.map clean validation

After independent review identified the callable variance gap, the
corrected candidate ran on Windows 11 build 26200, Ryzen 9 5950X,
Temurin 25.0.4.1+1 and Gradle 9.2.1. The wrapper exited 0 in
**595.4325293 seconds**. All 27 actionable tasks executed.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **681** fresh tests passed (93 CLI, 419 JVM and 169 typechecker)
with zero failures, errors or skips. The eager Singleton.map CLI case
now covers widening through an alias and a return, object and
descriptor identity, and rejection of the reverse assignment. It took
23.136 seconds. All 680 predecessor identifiers remain. The wrapper
finished 34.567 seconds below the limit. Reports, logs and test
inventories are in `build/m183/round-2/`. The 718-input before and
after manifests match SHA-256
`315d503e040ea89fdf32bdad5155027c3de589b5943b97b2014fca6199ef4910`.
[M183 corrected validation](milestone-183-singleton-map.md#2026-11-25-corrected-validation)

### 2026-11-25 M184 lazy Iterable.map clean validation

Temurin 25.0.4.1+1 and Gradle 9.2.1 on Windows 11 build 26200,
Ryzen 9 5950X. The wrapper exited 0 in **600.0769469 seconds**.
All 27 actionable tasks executed.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **681** fresh tests passed (93 CLI, 419 JVM and 169 typechecker)
with zero failures, errors or skips. The eager map CLI case was
renamed and extended to cover the independent lazy producer and
consumer, cursor effects, descriptors and runtime capability
diagnostics. The combined case took 28.136 seconds. All other test
identifiers remain. The wrapper finished 29.923 seconds below the
limit. Reports, logs and inventories are in `build/m184/completion/`.
The 720-input before and after manifests match SHA-256
`9a42fd3ae97237ce92df91ba93ccc6e264bd5faa3984026ba175ad602bf68aae`.
[M184 implementation and validation](milestone-184-iterable-map.md)

### 2026-11-25 M184 corrected lazy Iterable.map clean validation

After the independent review corrections, the same canonical command
on Windows 11 build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 exited 0 in **603.3814052 seconds**. All 27 actionable
tasks executed.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **681** fresh tests passed (93 CLI, 419 JVM and 169 typechecker)
with no failures, errors or skips. The combined case retained its
existing checks and added local Iterable and Iterator transport,
implicit inherited map, and the checked optional view. It took
27.933 seconds. All round-1 identifiers remain. The wrapper finished
26.619 seconds below the limit. The 720-input manifests match
SHA-256 `ef20c7597b807cfdc231122ddf06b985285f350d9ddb1a5ad2cd1255825d6a98`.
Reports, logs and inventories are in `build/m184/round-2/`.
[M184 corrected validation](milestone-184-iterable-map.md#2026-11-25-corrected-validation)

### 2026-11-25 M185 packaged map clean validation

Temurin 25.0.4.1+1 and Gradle 9.2.1 on Windows 11 build 26200,
Ryzen 9 5950X. The wrapper exited 0 in **600.3127498 seconds**.
All 27 actionable tasks executed.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **681** fresh tests passed (93 CLI, 419 JVM and 169 typechecker)
with zero failures, errors or skips. All M184 test identifiers remain.
The combined map case took 30.084 seconds. It added the packaged
shared call site and callback identity check, runtime and app
descriptor and class-origin checks, and application refusals for
missing and substituted runtime inputs. The wrapper finished
29.687 seconds below the limit. Reports are in
`build/m185/completion/`. The 721-input manifests match SHA-256
`cbdc763e7266529ff9a4d112ebc786643791bfc0e40aa6903556252499918818`.
[M185 implementation and validation](milestone-185-packaged-map.md)

### 2026-11-25 M185 corrected packaged map clean validation

The corrected candidate used Temurin 25.0.4.1+1 and Gradle 9.2.1 on
Windows 11 build 26200, Ryzen 9 5950X. The canonical wrapper exited
0 in **602.8751445 seconds** and all 27 actionable tasks executed.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **681** fresh tests passed (93 CLI, 419 JVM and 169 typechecker),
with no errors, failures or skips and all existing identifiers present.
The combined map case took 31.597 seconds. It added a single-return
helper block, forwarding of a present Integer or null into the native
callback, direct calls on the linked producer cursor, and rejection of
a private cursor at that same boundary. The wrapper finished 27.125
seconds below the limit. Reports are in `build/m185/round-2/`.
The 721-input manifests match SHA-256
`f39ece5129107fb1db62ea87707e0b3feb0f06fc7c555c4c68ee026784c834ed`.
[M185 corrected validation](milestone-185-packaged-map.md#2026-11-25-corrected-validation)

### 2026-11-25 M185 round-3 packaged map clean validation

Temurin 25.0.4.1+1 and Gradle 9.2.1 on Windows 11 build 26200,
Ryzen 9 5950X. The wrapper exited 0 in **601.9389039 seconds**.
All 27 actionable tasks executed.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **681** fresh tests passed (93 CLI, 419 JVM and 169 typechecker),
with zero failures, errors or skips. The combined map case took
36.008 seconds. It retains predecessor coverage and checks implicit
iterator calls and the located refusals of bound member references
and extra standalone map calls. The wrapper finished 28.061 seconds
below the limit. Reports and manifests are in `build/m185/round-3/`.
The 721-input before and after manifests match SHA-256
`700d60d1007bd56a45665523b8e41af0e57c5ba3dd2bb1d462aba8080740b6cd`.
[M185 round-3 validation](milestone-185-packaged-map.md#2026-11-25-round-3-validation)

### 2026-11-25 M186 initial linked String clean validation

Temurin 25.0.4.1+1 and Gradle 9.2.1 on Windows 11 Pro build 26200,
Ryzen 9 5950X. The canonical wrapper exited 0 in **631.7768574
seconds** and all 27 actionable tasks executed.

~~~powershell
.gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **682** fresh tests passed (94 CLI, 419 JVM and 169 typechecker),
with zero failures, errors or skips. The additional real CLI case
verifies linked String construction, code-point access and traversal,
padding dispatch and ordering, and no publication on rejected inputs.
It took 13.326 seconds. All 681 M185 test identifiers remain. The
unchanged CLI tests collectively took 15.330 seconds more than in
M185 round 3, and the unchanged JVM tests took 47.209 aggregate seconds
more across three forks. The wrapper exceeded the 630-second limit
by 1.7768574 seconds, so this run leaves completion open.
The reports and matching 726-input manifests are in `build/m186/completion/`.
The manifest SHA-256 is
`1de2e3c2a2d00be419bb0f577d7a75be22c930b792d8f321794215ab7d4482cf`.
[Implementation and replay](milestone-186-linked-string.md#2026-11-25-initial-clean-validation-and-isolated-replay)

### 2026-11-25 M186 revised linked String clean validation

Temurin 25.0.4.1+1 and Gradle 9.2.1 on Windows 11 Pro build 26200,
Ryzen 9 5950X. The canonical wrapper exited 0 in **641.3483724
seconds** and all 27 actionable tasks executed.

~~~powershell
.gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **682** fresh tests passed (94 CLI, 419 JVM and 169 typechecker),
with zero failures, errors or skips and the same test identifiers.
The String case combined the two located refusals in one checked
input and shared the CLI test worker for artifact preparation. Its
actual CLI, javac and verified Java runs remained. It took 10.083
seconds, 3.243 seconds less than in the initial run. The other CLI
cases took another 14.406 seconds in aggregate. The wrapper
exceeded the 630-second limit by 11.3483724 seconds.
The matching 726 inputs have SHA-256
`588dc13d4cb878948cb17ab196962e0e96b9fad4914c066b0eb12a3b19771566`.
Reports are in `build/m186/round-2/`.
[Second replay](milestone-186-linked-string.md#2026-11-25-revised-string-test-timing-and-replay)

### 2026-11-25 M186 CLI fixture recovery clean validation

Temurin 25.0.4.1+1 and Gradle 9.2.1 on Windows 11 Pro build 26200,
Ryzen 9 5950X. The canonical wrapper exited 0 in **647.800387
seconds** and all 27 actionable tasks executed.

~~~powershell
.gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **682** fresh tests passed (94 CLI, 419 JVM, 169 typechecker),
with zero failures, errors or skips. All 681 M185 identifiers and the
new String case remain. The focused nine-case wrapper passed in
157.1675045 seconds before and 128.4427857 seconds after the fixture
change. In the complete suite those nine cases went from 171.524
to 163.866 summed seconds. The remaining CLI cases took 12.641 seconds
more in aggregate. The CLI ended at 647.774 seconds, after the JVM
check at 578.405 and the typechecker check at 432.804. The wrapper
remains 17.800387 seconds over budget and completion stays open.
Reports are in `build/m186/round-3/`. The matching 726-input manifests
have SHA-256
`f8ac1115705c3dc60d944f99b1449651abd0a5cacccafae78c71d0fd068323ce`.
[Timing recovery and checkpoint](milestone-186-linked-string.md#2026-11-25-third-clean-timing-and-checkpoint)

### 2026-11-25 M186 suite timing investigation

The third M186 clean run supplied the baseline. Its CLI test classes ran
serially for 631 summed case seconds. The compiler command class alone took
591.42 seconds. The JVM classes used two forks while the typechecker ran,
then three. Typechecker case activity ended at about 201 seconds, JVM case
activity at 578 seconds and CLI activity at 648 seconds. Gradle reported the typechecker lifecycle task later, at 433 seconds.

A staged-compiler JFR probe checked `shared void run(){ print(1); }` ten
times to warm a 512 MiB JVM, then recorded twenty fresh checks. It enabled
the JDK profile configuration and the Fenix compiler phase event. The table gives mean
seconds per check.

| Phase | Baseline | Optimized |
| --- | ---: | ---: |
| Bootstrap resource reads and validation | 0.010 | 0.011 |
| Bundled language parsing | 0.033 | 0.034 |
| Bundled language semantic analysis | 1.096 | 0.820 |
| Entire bootstrap | 1.153 | 0.877 |

Samples included repeated loop nonemptiness queries per declaration and
resolvability checks on unrelated names during member lookup. The final flow
pass now asks the subtype question once per loop per compilation unit. Member
lookup tests the name first, retaining overload selection order and backend
filtering. Both runs created fresh language models. The existing reversed-unit
flow test now distinguishes guaranteed from possibly empty iteration at the
same assignment and read sites.

The largest JVM case compiles 29 one-line exception shapes together and
requires an unsupported error on every corresponding line. The sibling catch
and semantic duplicate-catch probes still compile separately. The CLI stream
case checks its thirteen source refusals in three batches. Each source line
must produce its expected error and each batch must leave its output absent.
Syntax, semantic checking and lowering stop at different phases, so mixing
all thirteen in one compilation would hide refusals. All four tampered
compiler-JAR probes still run in fresh launcher processes with independent
copies of the original archive.

The paired three-case wrapper exited 0 in 83.049 seconds before the changes
and 62.084 seconds after the lookup, flow and refusal changes. The before
run had incremental compilation, and the after run rebuilt affected modules.
The exception case took 44.280 and 5.308 seconds, the isolated stream case
43.239 and 24.153 seconds, and the map linkage case 37.475 and 30.630
seconds. These focused runs preceded the packaging consolidation.

Eight successful CLI cases now run as three. Each original fixture body runs
in order and its expected output contributes to the full comparison. The
first group covers stream projection, fixed tuples and chaining. The second
covers sequence views, ranges and joins. The third covers sequence/tuple
operations and direct-call arguments, including the linked executable JAR.
Each group builds both embedded and linked products and exercises its
previous class directory and JAR launch forms. Cases with distinct
source-map requirements retain their own products. This removes five JUnit
identifiers and five repetitions of packaging setup. The four-worker cap,
per-project forks, JUnit threading and process deadlines are unchanged.

The canonical clean wrapper ran on Windows 11 Pro build 26200, Ryzen 9
5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. A PowerShell stopwatch timed
the wrapper through exit. All 27 actionable tasks executed.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

| Full clean run | M186 round 3 | Timing recovery |
| --- | ---: | ---: |
| Wrapper wall time | 647.800387 s | 520.5473445 s |
| CLI case seconds, summed | 630.937 | 503.027 |
| JVM case seconds, summed | 1331.150 | 972.752 |
| Typechecker case seconds, summed | 186.842 | 151.506 |
| CLI isolated stream case | 52.051 | 28.636 |
| JVM unsupported exception case | 44.442 | 3.844 |
| CLI map linkage case | 39.866 | 31.323 |
| Eight CLI packaging fixtures | 38.274 | 17.298 |

The wrapper exited 0. All **677** tests passed (89 CLI, 419 JVM, 169
typechecker), with zero failures, errors or skips. The identifier delta is
exactly the eight packaging methods replaced by three. End-to-end savings
were 127.253 seconds (19.6%), leaving 29.453 seconds below 550. CLI still
determined the tail. JVM check finished at 441.758 seconds. The two longest
remaining cases were CLI map linkage and the isolated stream case. The
single CLI fork runs its classes sequentially, so splitting those cases
alone would provide no extra worker. The JVM task distributed its existing
classes across the available forks and finished 78.8 seconds before CLI.

The frozen 726-input manifest has SHA-256
`36333baa57a1327e7a3276d93a5e5c06fdd99daee1db34bd615062a7d7eed529`.
Compared with M186 round 3 it differs only in the two compiler Java sources
and three test sources. Logs, task timeline, XML and identifier/timing
comparisons are in `build/m186/timing-recovery/`. Focused wrapper logs,
the bootstrap probe and its recordings are in `build/perf186/`. To rerun
the focused comparison on either revision:

~~~powershell
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest.unsupportedExceptionShapesStopBeforeEmissionAndPublication' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --offline --rerun --no-build-cache --console=plain --max-workers=4
~~~


### 2026-11-25 M187 everyPair clean validation

On Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1, the PowerShell stopwatch measured **477.0801786 seconds**
through wrapper exit 0. All 27 actionable tasks executed freshly.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **678** tests passed (90 CLI, 419 JVM and 169 typechecker) with
zero failures, errors or skips. The new CLI case took 15.655 seconds.
It checks independently built artifacts, exact mixed Character and
Anything predicate descriptors, the original paired pull order, both
exhaustion paths, data null, the false cutoff, propagated exceptions
and located source refusals. All 677 prior test identifiers remain.
The 733-input manifests match SHA-256
`5981e31f3e48bc2885d07a1de8484d19b60b5af9e7a0ab14088942290d2bce5f`.
Reports, task timing and the coverage delta are in `build/m187/completion/`.
[M187 implementation and evidence](milestone-187-linked-every-pair.md)


### 2026-11-25 M188 packaged List prefix clean validation

The canonical wrapper on Windows 11 Pro build 26200, Ryzen 9 5950X,
Temurin 25.0.4.1+1 and Gradle 9.2.1 exited 0 in **574.5317948
seconds**. All 27 actionable tasks executed. The stopwatch covered
clean generation, compilation, tests, staging and wrapper exit.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All **678** fresh tests passed (90 CLI, 419 JVM and 169 typechecker),
with zero failures, errors or skips. All M187 test identifiers remain.
The existing map packaging case expanded to cover native String fast and
List prefix paths, boxed membership and equality, omitted/explicit pad,
effectful positional defaults, the original null-sensitive binary
predicate, runtime owner checks and publication refusals. It retained
the prior map runs and used the same independently compiled producer
and consumer for the combined observer. The full case took 45.214 seconds.
The wrapper finished 55.4682052 seconds below the project limit.

The 737 matching frozen inputs have SHA-256
`e409a90c3878fa7516e7663d698838de3742d5e6ffc0eee4fac583614a59af45`.
Logs, reports and before/after manifests are in `build/m188/completion/`.
[M188 implementation and evidence](milestone-188-packaged-text-list.md)


### 2026-11-25 M186–M188 elapsed-time comparison

The archived canonical clean wrappers took 520.5473445 s at M186,
477.0801786 s at M187 and 574.5317948 s at M188. Each run used the same
offline clean command and worker limits. The M186-to-M188 delta is
53.9844503 s. The CLI task remained the critical path in each run.

| JUnit case or group | M186 seconds | M187 seconds | M188 seconds |
| --- | ---: | ---: | ---: |
| New everyPair CLI case | — | 15.655 | 21.190 |
| Existing map CLI case, expanded at M188 | 31.323 | 25.541 | 45.214 |
| Other 88 CLI cases, summed | 471.704 | 421.604 | 490.734 |
| CLI cases, summed | 503.027 | 462.800 | 557.138 |
| JVM cases, summed across forks | 972.752 | 780.538 | 1075.534 |
| Typechecker cases, summed | 151.506 | 111.826 | 149.059 |

JUnit totals for the single CLI fork account for 54.111 s of the
53.984 s wrapper increase, within reporting and task-overhead differences.
In M188 versus M186, the new case accounted for 21.190 s, the expanded
case added 13.891 s, and other CLI case times increased 19.030 s net.
Against M187, 414 of 419 JVM cases were slower at M188, even though JVM
test sources and Gradle scheduling settings were unchanged. These
overlapping JVM durations are not additive to the wrapper. The archived
runs establish broad timing variation without establishing its host or
compiler cause.

A focused M188 run in a detached worktree at 25dab60 measured the new
prefix helper with a monotonic timer around its existing call. The
helper took 10.668 s of the 39.746 s map case. The everyPair case took
16.688 s in that run. Both passed. The probe was diagnostic and did
not modify the main checkout's test sources. Its JUnit XML is in
`build/timing-investigation/m188/cli/build/test-results/test/`. The
wrapper was:

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --tests '*CompileCommandTest.invokesOriginalEveryPairAcrossIndependentLibraries' --offline --no-build-cache --rerun --console=plain --max-workers=4
~~~

### 2026-11-25 M188 CLI fixture setup recovery

The clean offline wrapper exited 0 in **524.182291 seconds** on Windows 11
Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1.
All 27 tasks executed. The JUnit XML matched all 678 M188 test identifiers
(90 CLI, 419 JVM, 169 typechecker), with zero errors, failures or skips.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

| Elapsed seconds | M188 clean | Revised clean |
| --- | ---: | ---: |
| Wrapper | 574.532 | 524.182 |
| everyPair CLI case | 21.190 | 12.679 |
| Map and packaged prefix CLI case | 45.214 | 33.765 |
| Other 88 CLI cases, summed | 490.734 | 463.685 |

Both producers and the combined application still compile through the
relocated source launcher. The everyPair consumer and the two standalone
applications now invoke the same command in the test worker. All three
compile independently with fresh models and outputs. The prefix observer
uses the map observer classes already compiled against the predecessor
runtime. Both observers still execute against their respective products.
Three standalone map call refusals share one compilation, with a located,
specific diagnostic for each. Two library variance refusal files share a
separate compilation and retain all three required error locations.
The tests still check publication failure and run the real runtime builder,
packaging tools, applications and Java observers.

Before the clean run, the two focused cases passed in 12.340 and 32.678
JUnit seconds, respectively, using the two selectors documented above.
In the clean runs the edited cases account for 19.960 seconds of the
50.350-second wrapper improvement. Other CLI cases ran 27.049 seconds
faster in aggregate. The CLI finished last in each run. The resulting
wrapper time is 3.635 seconds above M186. Run logs, task timeline, XML,
and the identifier and timing comparison are in `build/m188/setup-timing/`.

### 2026-11-25 Milestone runtime review rule

Checked the new review triggers against the archived M187 and M188 clean
completion logs and CLI XML. M188 passed the absolute budget at 574.532 s.
The wrapper rose by 97.452 s (20.4%) and the expanded map test rose from
25.541 to 45.214 s (77.0%). Either signal would have opened an investigation
before approval. The later setup recovery documents the affected cases,
coverage and residual run-to-run differences. This was a retrospective check
of the review procedure using existing reports.
[Runtime growth review](../usage/development-feedback.md#runtime-growth-review)

### 2026-11-25 Independent review of the M188 runtime increases

Round 1 approved both timing findings against the setup-recovery candidate.
The M188 inventory has 737 build, code and fixture inputs. Only
`CompileCommandTest.java` differs from the original frozen M188 inputs.
Its reviewed SHA-256 is `2f39fc4095d8a63fd171b6519fc7287c351ecc125d47d4cbf217120f9a3b1841`.
The review reused the matching 524.182 s clean run (678 tests) and ran a
focused comparison. All 733 M187 inputs matched its archived manifest.

Four sequential runs used the M187 replay checkout, current checkout,
current checkout and M187 replay checkout, respectively. Each used
`:cli:test --offline --rerun --no-build-cache --console=plain --max-workers=4`
with one `--tests '*CompileCommandTest.<method>'` selector per row below.
The figures are JUnit seconds. All 16 case executions passed. Logs and XML
are in `build/m188/retro-timing/`.

| Method | M187 | Current | Current | M187 |
| --- | ---: | ---: | ---: | ---: |
| invokesOriginalMapsAcrossIndependentLibraries | 25.437 | 32.405 | 29.981 | 24.155 |
| invokesOriginalEveryPairAcrossIndependentLibraries | 16.524 | 11.776 | 11.986 | 15.891 |
| sourceFailuresAndEntryFailures | 14.901 | 16.377 | 14.224 | 14.216 |
| isolatedSourceStreamsClassesJarAndTransactionalFailures | 25.425 | 20.700 | 21.011 | 20.927 |

**Map test — APPROVED.** Its clean time fell from 45.214 to 33.765 s.
The remaining matched increase over M187 averaged 6.397 s. The expanded
case constructs the list-prefix runtime, compiles and launches the combined
application from a relocated JAR, runs the Java observer against the new
owners, and checks incompatible runtime inputs. Using only the predecessor
product would omit the new dispatch checks. The separately measured prefix
helper took 10.668 s before fixture sharing.

**Wrapper — APPROVED.** Recovery removed 50.350 s from the original
574.532 s clean run. It remained 47.102 s slower than M187, of which
42.081 s was in the other 88 CLI cases. Those same cases were 50.100 s
slower at M186 than at M187, and 27.049 s faster between the two M188
runs with identical production code. The four-case focused totals differed
by about half a second on average. The comparisons support substantial
run-to-run variation; they do not isolate its host cause. Recovery was
3.635 s above M186 and 77.757 s below the accepted M185 batch baseline.

### 2026-11-25 M189 language descriptors clean validation

The clean offline wrapper exited 0 in **468.1182339 seconds** on Windows 11
Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All
27 tasks executed with four workers. The XML contains 681 fresh tests
(90 CLI, 420 JVM, 171 typechecker) with zero failures, errors or skips.
All 678 accepted M188 test identifiers remain. New tests cover trusted
builder input rejection, parsed descriptor consistency and ordinary
batch refusal. The expanded CLI cases verify descriptor metadata and
tampering during the packaged witness and reconcile the staged source
inventory with the seven newly included descriptors.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The 747 inputs match before and after at manifest SHA-256
`b90644776cc2e4760d80393c3b70698b384db19f7b2b3cbf99b23e9c7c07bf60`
from baseline `6db252f261d0c810b228a27115cb5ae9ec466db3`. Reports, XML,
wrapper log, task timeline, input manifests and identifier deltas are in
`build/m189/completion/`. The first clean run took 505.255 seconds and
failed only the CLI inventory assertion at 201 versus 208. Its evidence
is in `build/m189/first-clean/`. The focused inventory test passed after
the assertion was extended to verify the seven descriptor paths.

The preceding accepted clean baseline is also the batch baseline
at 524.182291 seconds. The CLI finished last on both candidates.
The candidate wrapper ran 56.064 seconds faster (10.7%). The comparison
below uses JUnit seconds for cases and sums of cases.

| Cases | M188 | M189 |
| --- | ---: | ---: |
| `invokesOriginalMapsAcrossIndependentLibraries` | 33.765 | 31.490 |
| `copiedDistributionChecksSourcesAndPackagedInventory` | 8.593 | 8.145 |
| Other 88 CLI cases, summed | 467.771 | 412.296 |
| Unchanged 419 JVM cases, summed | 872.783 | 754.828 |
| Unchanged 169 typechecker cases, summed | 118.676 | 109.034 |

The three new cases took 0.009, 0.001 and 0.003 seconds for input
rejection, ordinary batch refusal and parsed identity checks respectively.
Their peer medians were 0.0325 seconds for builder missing-input cases,
0.003 seconds for ordinary preflight refusals and 0.008 seconds for
parser AST and diagnostic probes. No individual comparable case reached
the growth threshold. The case times and peer names are in
`build/m189/completion/timing.json`. The baseline XML and log are in
`build/m188/setup-timing/`.
[M188 accepted baseline](#2026-11-25-m188-cli-fixture-setup-recovery) ·
[M189 scope and evidence](milestone-189-language-descriptors.md)

### 2026-11-25 M190 registered runtime clean validation

The clean offline wrapper exited 0 in **461.8085026 seconds** on Windows
11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1.
All 27 tasks executed with four workers. The suite ran all 681 preceding
cases freshly (90 CLI, 420 JVM and 171 typechecker), with zero failures,
errors or skips. The combined CLI case retains the earlier checks and
adds a real registered launch, a Java loader and resource observer,
and launch refusals before application output.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The 749 frozen inputs match before and after at manifest SHA-256
`2dc40baf9acf1e20a730fb3d8cc2b9269e6b684ade911ac438d644c2ad74130f`
from baseline `59c2f0717469b3d59e41de87b822929e4ffd1a8d`. Logs, task
timeline, manifests, JUnit XML and identifier comparison are in
`build/m190/completion/`.

The wrapper took 6.310 seconds less than M189 and 62.374 seconds less
than the batch baseline. The CLI finished last in all three runs.
The expanded combined case took 33.108 JUnit seconds, up 1.618 seconds
(5.1%) from M189 and down 0.657 seconds from the batch baseline.
Its focused duration was 31.924 JUnit seconds. No test or wrapper
comparison reached a growth review threshold.

| Seconds | Batch start M188 | M189 | M190 |
| --- | ---: | ---: | ---: |
| Wrapper | 524.182 | 468.118 | 461.809 |
| `invokesOriginalMapsAcrossIndependentLibraries` | 33.765 | 31.490 | 33.108 |
| Unchanged 89 CLI cases, summed | 476.364 | 420.441 | 415.352 |
| JVM cases shared with M188, summed | 872.783 | — | 760.367 |
| JVM cases shared with M189, summed | — | 754.837 | 760.377 |
| Typechecker cases shared with M188, summed | 118.676 | — | 107.294 |
| Typechecker cases shared with M189, summed | — | 109.038 | 107.297 |

The per-case comparison and task order are in
`build/m190/completion/timing.json`.
[Batch baseline](#2026-11-25-m188-cli-fixture-setup-recovery) ·
[M189 preceding clean run](#2026-11-25-m189-language-descriptors-clean-validation) ·
[M190 scope and evidence](milestone-190-runtime-registration.md)

### 2026-11-25 M191 runtime-owned Float clean validation

The clean offline wrapper exited 0 in **498.7587156 seconds** on
Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1. All 27 tasks executed with four workers. All 683 tests
ran freshly (91 CLI, 421 JVM and 171 typechecker), with zero failures,
errors or skips. The 681 previous test identifiers remain. The two
new cases cover the packaged Float runtime and independent Java
observer, plus prepublication refusal of missing or changed inputs.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The 753 frozen inputs match before and after at manifest SHA-256
`beff2011c082149d430dc13de1dc472b2bb0c24ad621c09b068fd16e473990c1`
from baseline `920295d12376d682b271d957722ae91d4c6defb0`. Logs,
timelines, input digests and JUnit XML are in `build/m191/completion/`.

The wrapper grew by 36.950 seconds (8.00%) from M190, the preceding
and batch-start clean baseline. Both finished in the order typechecker,
JVM, CLI. Neither new case nor any existing case reached its individual
threshold. The new CLI case took 10.130 JUnit seconds against a 6.657
median for six existing isolated boxed/natively linked launch cases.
The new builder refusal case took 0.043 seconds against a 0.009 median
for three existing prepublication input refusal cases.

| Seconds | M190 | M191 |
| --- | ---: | ---: |
| Wrapper | 461.809 | 498.759 |
| 90 carried-forward CLI cases, summed | 448.460 | 473.899 |
| 420 carried-forward JVM cases, summed | 760.377 | 788.033 |
| 171 carried-forward typechecker cases, summed | 107.297 | 112.947 |
| Existing boxed Integer CLI witness | 7.887 | 8.287 |
| Existing combined registered CLI witness | 33.108 | 33.747 |

`build/m191/completion/timing.json` lists the peer cases and per-case
comparison. The wrapper increase triggers a timing investigation
before independent approval.
[M190 baseline](#2026-11-25-m190-registered-runtime-clean-validation) ·
[M191 scope and evidence](milestone-191-boxed-float.md)

### 2026-11-25 M191 matched runtime growth investigation

The archived isolated M190 checkout matched its accepted
manifest `2dc40baf9acf1e20a730fb3d8cc2b9269e6b684ade911ac438d644c2ad74130f`.
The working checkout matched M191's frozen manifest. Both staged
test classes and the compiler before the four serial runs.
The focused command was identical at both versions.

~~~powershell
.\gradlew.bat :cli:test --rerun --tests '*linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --tests '*isolatedComparableUnitAndRejectedPublication' --tests '*ordinaryObjectFirstAccessSharesValueFailureAndLoaderOwnership' --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M190 run 1 | M191 run 2 | M191 run 3 | M190 run 4 |
| --- | ---: | ---: | ---: | ---: |
| Wrapper | 32.218 | 31.837 | 31.103 | 32.704 |
| Boxed Integer scalar and stream witness | 8.487 | 8.255 | 8.334 | 9.215 |
| Comparison compilation and refusal | 13.371 | 13.266 | 12.743 | 12.854 |
| First access, failure and loader ownership | 8.599 | 8.645 | 8.428 | 9.017 |

All four wrappers passed. The M191 mean was 0.991 seconds lower.
The three case means were 8.295, 13.005 and 8.537 seconds on M191
and 8.851, 13.113 and 8.808 seconds on M190. The accepted M190
clean times for these controls were 7.887, 12.303 and 7.180
seconds. M190 exceeded those times in both matched control runs.
The clean-run increase was spread across unchanged behavior
families while the matched comparison found no consistent increase
in related or unrelated controls on the M191 code.

The new Float case took 10.130 JUnit seconds in the clean run.
The staged diagnostic ran the same success and observer steps
and measured the tampered JAR refusal through a fresh source
launcher. The maintained test calls the CLI directly for that
last step.

| Float witness step | Seconds |
| --- | ---: |
| Build and verify runtime JAR | 4.071 |
| Compile scalar witness through source launcher | 3.348 |
| Package app | 0.253 |
| Ordinary verified launch | 0.178 |
| Registered verified launch | 0.224 |
| Compile Java observer | 0.523 |
| Launch Java observer | 0.181 |
| Refuse altered runtime JAR through source launcher | 0.440 |

The roughly ten seconds cover building pinned sources, JVM
linkage for the existing scalar program, both launch boundaries,
Java ABI and semantic checks, and tampered artifact refusal.
The unchanged CLI identifiers in the full run accounted for
25.439 additional JUnit seconds, whereas the matched M191
controls ran within or below the M190 timing ranges. Unchanged
JVM and typechecker work also took longer during the full run.
The measured new coverage and the cross-version control results
support run-to-run variation for the remaining growth. The
implementation inputs and the original full result are unchanged.
Logs, XML and command timing are in `build/m191/matched-timing/`.
[M191 implementation and evidence](milestone-191-boxed-float.md)

Independent round 1 closed the timing finding for the exact frozen
M191 inputs. The matched controls accounted for the broader run-to-run
variation, and the added timing cost is the measured new coverage.
[Independent review and closure](milestone-191-boxed-float.md#2026-11-25-independent-round-1-and-closure)

### 2026-11-25 M192 Float Singleton clean validation

The clean offline wrapper exited 0 in **495.1704882 seconds** on
Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1. All 27 tasks executed with four workers. All 684 tests
ran freshly (92 CLI, 421 JVM and 171 typechecker), with zero failures,
errors or skips. The 683 preceding identifiers remain. The new test
builds two source libraries and a combined application, runs both
launch modes and an independent Java observer, and checks rejected
checked types and Java descriptor/payload pairs.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The 758 frozen inputs match before and after at manifest SHA-256
`057ad385a615eaa73dffa57c2e0e73350d05c8143defe704f6c06d1c191da4f7`
from baseline `3532366c23436d8766837bcc11f036be07045e9c`. Logs,
input and test deltas, and JUnit XML are in `build/m192/completion/`.

All three clean runs finished in the order typechecker, JVM, CLI.
The wrapper was 3.588 seconds faster than M191 and grew by 33.362
seconds (7.22%) against the M190 batch start. The new CLI case took
12.176 seconds versus medians of 12.939 and 11.674 seconds for five
comparable cases at M191 and M190. The peer group builds and exercises
independent Character cursor, optional Singleton, Integer Singleton,
everyPair and fixed-unary Callable libraries. No new or existing
case reached its individual growth threshold.

| Seconds | M190 | M191 | M192 |
| --- | ---: | ---: | ---: |
| Wrapper | 461.809 | 498.759 | 495.170 |
| 90 M190 CLI cases, summed | 448.460 | 473.899 | 460.215 |
| Boxed Float CLI witness | — | 10.130 | 9.559 |
| Float Singleton CLI witness | — | — | 12.176 |
| 420 M190 JVM cases, summed | 760.377 | 788.033 | 785.640 |
| 171 carried-forward typechecker cases, summed | 107.297 | 112.947 | 109.899 |
| Combined registered CLI witness | 33.108 | 33.747 | 34.497 |
| Boxed Integer scalar CLI witness | 7.887 | 8.287 | 7.996 |

The cumulative batch threshold still applies. The two new CLI witnesses
accounted for 21.735 seconds of added work in the last-finishing task.
The aggregate difference for the other 90 CLI cases was 11.755
seconds, down from the 25.439-second difference investigated at
M191. The other two participating tasks finished before CLI, and
no case crossed its threshold. The matched M190/M191 runs previously
observed the variation in carried-forward work on both versions.
The new measurements and the prior matched evidence account for the
batch-start timing signal.

The M192 standalone timing probe built the runtime in 3.628 seconds
and separately compiled producer, consumer and the combined app in
2.785, 2.723 and 3.127 seconds. Observer compilation, packaging, both
verified launches and the observer launch took 1.622 seconds
together. The checked refusal took 2.484 seconds through a fresh
source launcher. This diagnostic includes a source launcher for both
libraries, the combined app and the refusal. The maintained case runs
only the producer through that fresh launcher and calls the CLI
directly for the other three steps. The measured work exercises
separate compilation against the verified runtime, actual loader
boundaries and checked refusal. Keeping the application and observer
processes preserves those distinct checks.

The per-case comparison is in `build/m192/completion/timing.json`,
and the focused step logs are in `build/m192/timing-witness/`.
[M190 baseline](#2026-11-25-m190-registered-runtime-clean-validation) ·
[M191 matched comparison](#2026-11-25-m191-matched-runtime-growth-investigation) ·
[M192 scope and evidence](milestone-192-float-singleton.md)

### 2026-11-25 M192 round 2 private Float regression fix

The clean offline wrapper exited 0 in **486.0067559 seconds** on
Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1. All 27 tasks executed with four workers and all 684
tests ran freshly (92 CLI, 421 JVM and 171 typechecker) with zero
failures, errors or skips. The test identifiers are unchanged from
M192 round 1. The expanded Float transport case also verifies the
existing private direct pull, loop, first and any paths, plus a
linked pull passed through an existing private result shape.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All 758 input paths and hashes match before and after at manifest
SHA-256 `0ce6f0a4a294f519f80f7f778c1d3052c6b7b0f2a20e579277bfc68104e1a501`.
The exact records are in `build/m192/completion-round2/`.

| Seconds | M190 | M191 | M192 round 1 | M192 round 2 |
| --- | ---: | ---: | ---: | ---: |
| Wrapper | 461.809 | 498.759 | 495.170 | 486.007 |
| 90 M190 CLI cases, summed | 448.460 | 473.899 | 460.215 | 449.856 |
| Boxed Float CLI witness | — | 10.130 | 9.559 | 9.377 |
| Float Singleton CLI witness | — | — | 12.176 | 12.036 |
| 420 M190 JVM cases, summed | 760.377 | 788.033 | 785.640 | 761.981 |
| 171 carried-forward typechecker cases, summed | 107.297 | 112.947 | 109.899 | 109.185 |

The CLI finished last in all four runs. The expanded case took 12.036
seconds against medians of 12.939 and 11.674 seconds for the previous
independent Character cursor, optional Singleton, Integer Singleton,
everyPair and fixed-unary Callable cases at M191 and M190. The case
took 12.871 seconds in focused validation, down 0.356 seconds from
the first round's focused case. No comparable case crossed the
individual threshold. The 24.198-second cumulative wrapper growth
against M190 includes 21.413 JUnit seconds in the two added CLI
cases. The 90 existing CLI cases added 1.396 seconds overall.
The preceding process breakdowns identify the work required on each
added path. The matched M190/M191 controls observed larger variation
among unchanged cases than the residual in this round.
[M192 implementation and regression fix](milestone-192-float-singleton.md)

Independent round 2 approved the frozen candidate and resolved the
cumulative timing finding. The measured additional CLI coverage and
the matched evidence for carried-forward variation account for the
batch-start difference.
[Review and closure](milestone-192-float-singleton.md#2026-11-25-independent-round-2-and-closure)

### 2026-11-25 M193 additive protocols clean validation

The clean offline wrapper exited 0 in **495.2140529 seconds** on
Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1. All 27 tasks executed with four workers. All 685 tests
ran freshly with zero failures, errors or skips (93 CLI, 421 JVM
and 171 typechecker). M193 adds the independent runtime, Ceylon
library and Java observer case and removes no test identifiers.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All 761 frozen input paths and hashes match before and after at
manifest SHA-256 `57c4c4b80c030145e8c2809e7d940f3c860f0018713d1c6cf20ee42e84f8f665`.
The command, timeline and XML copies are under
`build/m193/completion/`. Module reports are under
`cli/build/reports/tests/test/`, `jvm/build/reports/tests/test/` and
`typechecker/build/reports/tests/test/`.

| Seconds | M192 and batch start | M193 |
| --- | ---: | ---: |
| Clean wrapper | 486.007 | 495.214 |
| 92 carried-forward CLI cases, summed | 471.269 | 469.424 |
| New additive protocol CLI case | — | 10.300 |
| 421 carried-forward JVM cases, summed | 762.016 | 772.509 |
| 171 carried-forward typechecker cases, summed | 109.185 | 108.116 |

The CLI check finished last in both clean runs. The wrapper grew by
9.207 seconds (1.894%). The new case took 10.300 seconds against
the 12.313-second median of the independent Character cursor,
optional Singleton, Integer Singleton, everyPair and fixed-unary
Callable cases from M192. The new case builds a verified runtime
and a Ceylon library, compiles and runs Java against both, checks JVM
instructions, and separately exercises invalid compiler inputs.
No comparable individual or wrapper result crossed the timing
thresholds. JUnit sums measure work in overlapping forks.
[M193 implementation and evidence](milestone-193-additive-protocols.md)

### 2026-11-25 M193 round 2 implicit receiver validation

The same clean offline command, JDK, host and four-worker setup
passed all 685 cases in **491.6371831 seconds**. All 27 tasks
executed. The CLI ran 93 tests, the JVM 421 and the typechecker
171, with zero failures, errors or skips. The additive witness
now checks an unqualified inherited subtraction call without
changing the test identifiers. The CLI check finished last.

All 761 inputs matched before and after at SHA-256
`a67760e1f81743666bf11fad945e75f3676a772fcd10f605f764e6f32edd589b`.
The before and after manifests, comparison with round 1, timed
command, timeline and reports are in `build/m193/completion-round2/`.

| Seconds | M192 and batch start | M193 round 1 | M193 round 2 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 486.007 | 495.214 | 491.637 |
| 92 carried-forward CLI cases, summed | 471.269 | 469.424 | 466.976 |
| Additive protocol CLI case | — | 10.300 | 10.160 |
| 421 carried-forward JVM cases, summed | 762.016 | 772.509 | 766.072 |
| 171 carried-forward typechecker cases, summed | 109.185 | 108.116 | 107.482 |

The wrapper took 5.630 seconds more than M192 (1.159%) and
3.577 seconds less than round 1. The expanded case took 0.140
seconds less than round 1 and remained below the 12.313-second
M192 peer median. No comparable case or wrapper timing crossed
the investigation thresholds.
[M193 finding and fix](milestone-193-additive-protocols.md#2026-11-25-independent-round-1-finding-and-fix)

### 2026-11-25 M194 Binary protocol clean validation

The clean offline wrapper exited 0 in **507.8844774 seconds**
on Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1
and Gradle 9.2.1 with four workers. All 27 tasks executed and all
686 tests ran freshly with zero failures, errors or skips
(94 CLI, 421 JVM and 171 typechecker). The independently compiled
Binary default dispatch test is the one added case.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All 765 frozen input paths and hashes match before and after at
manifest SHA-256 `b30c95f975f3399afee9ee13324b5b1c7414d1130edb9325693759ec5b75a825`.
Command, timeline and XML copies are under `build/m194/completion/`.
Module reports are under `cli/build/reports/tests/test/`,
`jvm/build/reports/tests/test/` and `typechecker/build/reports/tests/test/`.

| Seconds | M192 batch start | M193 | M194 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 486.007 | 491.637 | 507.884 |
| 92 carried-forward CLI cases, summed | 471.269 | 466.976 | 475.621 |
| Additive protocol CLI case | — | 10.160 | 10.409 |
| Binary protocol CLI case | — | — | 7.704 |
| 421 carried-forward JVM cases, summed | 762.016 | 766.072 | 771.412 |
| 171 carried-forward typechecker cases, summed | 109.185 | 107.482 | 108.526 |

The CLI check finished last in all three runs. The wrapper grew
16.247 seconds (3.305%) against M193 and 21.878 seconds (4.502%)
against the M192 batch baseline. Both changes meet the wrapper
investigation threshold. The new case took 7.704 seconds compared
with the M193 peer median of 11.828 seconds for independent
Character cursor, optional Singleton, Integer Singleton, everyPair,
fixed-unary Callable and additive protocol tests. No carried-forward
case crossed its individual threshold.
[M194 implementation and replay](milestone-194-binary-protocol.md)

### 2026-11-25 M194 runtime growth investigation

The clean runs reached the CLI test task within 0.371 seconds
of one another and the CLI check finished last. Against M193,
the new Binary case added 7.704 JUnit seconds and the 93 existing
CLI cases added 8.894 seconds in aggregate. Against M192, the two
new protocol cases accounted for 18.113 JUnit seconds while the
92 existing CLI cases added 4.352 seconds. The largest individual
carried-forward increase against M193 was 0.698 seconds. Seventy-eight
of the 93 timings rose, with a median change of 0.083 seconds.

The independent replay measured 3.930–4.128 seconds to build
and verify the Binary runtime, 2.912–2.959 seconds to compile
its Ceylon witness, 0.497 seconds for separate Java compilation
and 0.172–0.184 seconds for verified Java execution. The totals
of 7.511 and 7.768 seconds bracket the integrated case's 7.704
seconds. Building the runtime with the staged entry point tests
trusted payload publication. Separate Ceylon and Java processes
exercise default dispatch across actual artifact boundaries.
The two descriptor rejection checks reuse that runtime and
witness setup and check refusal in process.

To investigate the carried-forward increase, the same six real
CLI tests ran in order on the isolated 761-input M193 and
765-input M194 candidates. They cover the original Maps, additive,
Character cursor, everyPair, boxed Float and boxed Integer paths.
Both focused wrappers used the same JDK, four workers and
`:cli:test --rerun --offline --no-build-cache`, with filters for
those cases. The exact command, XML and wrapper logs are in
`build/m194/matched-timing/`.

| Focused seconds | M193 | M194 |
| --- | ---: | ---: |
| Wrapper | 86.317 | 84.311 |
| Six carried-forward cases, summed | 82.540 | 81.330 |
| Original Maps | 30.840 | 30.274 |
| Additive protocols | 9.198 | 8.823 |
| Character cursors | 13.526 | 13.267 |
| everyPair | 11.472 | 11.565 |
| Boxed Float | 8.476 | 8.387 |
| Boxed Integer and streams | 9.028 | 9.014 |

Five of the six controls ran faster with the M194 inputs. Their
aggregate fell 1.210 seconds and the median paired change was
−0.174 seconds. The extra Binary runtime, witness and observer
account for the new case's work, and the widespread control
increase in the clean run did not reproduce in the matched
focused runs. The reviewed inputs and test coverage stayed frozen.
[M194 clean candidate handoff](milestone-194-binary-protocol.md#2026-11-25-runtime-growth-investigation-and-review-handoff)

### 2026-11-25 M195 native Byte clean validation

The first clean run exposed a nondeterministic inherited invocation
owner for one Byte adapter test. The corrected candidate passed
the same clean offline command in **513.8654083 seconds** on
Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1. With four workers, all 27 tasks executed and all 687
tests ran freshly with zero failures, errors or skips (95 CLI,
421 JVM and 171 typechecker). The Byte owner and private-carrier
witness is the one added case.
[Initial failure and fix](milestone-195-boxed-byte.md#2026-11-25-first-clean-run-and-dispatch-owner-correction)

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All 771 input paths and hashes match before and after at
manifest SHA-256 `a8e037be9ca7ed8b08637bb5644803583a51060fc838c4da8440d4094493a3d4`.
Command, timeline and XML copies are under
`build/m195/completion-owner-fix/`. Module reports are under
`cli/build/reports/tests/test/`, `jvm/build/reports/tests/test/`
and `typechecker/build/reports/tests/test/`.

| Seconds | M192 batch start | M194 | M195 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 486.007 | 507.884 | 513.865 |
| 92 carried-forward CLI cases, summed | 471.269 | 475.621 | 469.290 |
| Additive protocol CLI case | — | 10.409 | 10.301 |
| Binary protocol CLI case | — | 7.704 | 7.362 |
| Byte owner CLI case | — | — | 10.788 |
| 421 carried-forward JVM cases, summed | 762.016 | 771.412 | 767.056 |
| 171 carried-forward typechecker cases, summed | 109.185 | 108.526 | 107.833 |

The CLI finished last. The wrapper grew 5.981 seconds (1.178%)
against M194 and 27.859 seconds (5.732%) against the M192 batch
baseline. Only the cumulative change crossed the wrapper threshold.
The 10.788-second case was below the 11.698-second M194 median
for comparable independent Character, Singleton, everyPair, Callable,
additive and Binary tests. No individual case crossed its threshold.

### 2026-11-25 M195 cumulative runtime growth investigation

The three cases added in this batch took 28.451 JUnit seconds in
M195. The 92 cases carried forward from M192 took 1.979 seconds
less in aggregate. The 94 cases carried forward from M194 also
took 6.781 seconds less. The CLI finished last, and the new cases
account for the observed cumulative increase.

The isolated replay measured 3.898–4.066 seconds for building
and verifying the runtime, 3.215–3.216 seconds for the real
source-launchable scalar compiler, 0.518–0.545 seconds to compile
the independent Java observer and 0.178–0.182 seconds to execute
it. Ordinary and registered application runs took 0.157–0.251
seconds each. The direct CLI API probe timed the linked and
embedded edge compilation together in one JVM at 2.534 and
1.711 seconds. The maintained test shares one runtime build.
It uses the API for the two edge compilations and the source
launcher for the unchanged scalar witness. Both execution
modes and the separate exhaustive Java observer carry distinct
linkage and ownership checks. The phase measurements are in
`build/m195/replay-owner-fix/products/summary.json` and
`build/m195/timing-edges.log`.

Four controls on the exact isolated M192 and M195 candidates
used identical `:cli:test --rerun --offline --no-build-cache`
invocations with four workers, one invocation at a time. The
reports and commands are in `build/m195/matched-timing/`.

| Focused seconds | M192 | M195 |
| --- | ---: | ---: |
| Wrapper | 45.042 | 43.906 |
| Four carried-forward cases, summed | 41.387 | 40.968 |
| Character cursors | 13.144 | 13.041 |
| Float Singleton | 10.848 | 10.750 |
| Boxed Float | 8.306 | 8.222 |
| Boxed Integer and streams | 9.089 | 8.955 |

All four controls ran within 0.134 seconds of their old timings
and finished 0.419 seconds faster in aggregate. The batch's
additional measured coverage accounts for the timing increase.
The code, fixtures and separate-process coverage stayed frozen.
[M195 isolated replay and handoff](milestone-195-boxed-byte.md#2026-11-25-runtime-growth-investigation-and-review-handoff)

### 2026-11-25 M196 Byte Singleton clean validation

The clean offline wrapper exited 0 in **523.0258487 seconds**
on Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1
and Gradle 9.2.1 with four workers. All 27 tasks executed. All
688 tests ran freshly with zero failures, errors or skips
(96 CLI, 421 JVM and 171 typechecker). M196 adds one case for
the independent Byte Singleton transport and its private boundaries.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All 776 input paths and hashes match before and after at manifest
SHA-256 `7f90b9a257187179b5b84da2f07f0775a8253acac0413e9b8960bedd3a2e9923`.
Command, timeline and XML copies are under `build/m196/completion/`.
Module reports are under `cli/build/reports/tests/test/`,
`jvm/build/reports/tests/test/` and `typechecker/build/reports/tests/test/`.

| Seconds | M192 batch start | M195 | M196 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 486.007 | 513.865 | 523.026 |
| 92 carried-forward CLI cases, summed | 471.269 | 469.290 | 468.331 |
| Additive protocol CLI case | — | 10.301 | 10.354 |
| Binary protocol CLI case | — | 7.362 | 7.380 |
| Byte owner CLI case | — | 10.788 | 10.739 |
| Byte Singleton CLI case | — | — | 12.864 |
| 421 carried-forward JVM cases, summed | 762.016 | 767.056 | 762.467 |
| 171 carried-forward typechecker cases, summed | 109.185 | 107.833 | 107.581 |

The CLI finished last in all three runs. The wrapper increased by
9.160 seconds (1.783%) against M195 and 37.019 seconds (7.617%)
against the M192 batch baseline. Only the cumulative increase
crossed the wrapper threshold. The 12.864-second new case compared
with the M195 peer median of 11.470 seconds for independent Character
cursors, Singleton, everyPair, Callable and numeric artifact tests.
No individual case crossed its threshold.

### 2026-11-25 M196 cumulative runtime growth investigation

The four batch CLI additions accounted for 41.337 JUnit seconds
in M196 against 37.019 seconds of wrapper growth. The 92
M192 cases took 2.938 fewer JUnit seconds and the 95
M195 cases took 0.937 fewer. The CLI finished last.

The isolated replay measured 3.859–4.148 seconds for building
and verifying the runtime, 2.691–2.770 seconds for the
source-launched producer and 0.558–0.559 seconds for independent
Java compilation. Packaging took 0.200–0.342 seconds and the
observer took 0.228–0.264 seconds. The in-process CLI API probe
compiled the consumer and the combined witness at 2.288 and
1.900 seconds. The maintained case reuses the staged runtime,
compiles the two libraries independently, and packages their
original class bytes once for both launch modes. The receiver
identity and loader checks run in the independent observer.
Detailed phase measurements are under `build/m196/replay/products/`
and in `build/m196/timing-byte.log`.

Four carried-forward cases ran under identical focused commands
on the exact isolated M192 and M196 inputs, one invocation at
a time. Their logs, command and XML are in
`build/m196/matched-timing/`.

| Focused seconds | M192 | M196 |
| --- | ---: | ---: |
| Wrapper | 43.454 | 44.452 |
| Four carried-forward cases, summed | 41.346 | 40.929 |
| Character cursors | 13.099 | 12.984 |
| Float Singleton | 10.893 | 10.742 |
| Boxed Float | 8.287 | 8.264 |
| Boxed Integer and streams | 9.067 | 8.939 |

The focused M196 invocation includes test source compilation.
The four matched cases all took less time in M196, by 0.417
seconds in aggregate. Their stable work and the scope-specific
runtime build, compilation and packaged execution account for
the cumulative increase. The frozen code and coverage were
used in full for the matching validation.
[M196 review handoff](milestone-196-byte-singleton.md#2026-11-25-runtime-growth-investigation-and-review-handoff)

## 2026-11-25 M197 expanded numeric replay clean validation

The timed wrapper completed in 524.3585822 seconds, exit 0.
The host was Windows 11 Pro build 26200, Ryzen 9 5950X,
Temurin 25.0.4.1+1 and Gradle 9.2.1 with four workers. All 27
tasks executed. All 688 tests ran freshly, with zero failures,
errors or skips (96 CLI, 421 JVM and 171 typechecker). Test
identifiers match M196. The expanded CLI case adds the joint
numeric and unchanged scalar launch, entry-level bytecode and
same-runtime rejection checks.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The 778-path before and after manifests match at
`f8ba76396d6bedc490774197fd4435f5167d8793bdcc72f9c5cc961650bd4943`.
The timing, command, task order and XML copies are under
`build/m197/completion/`. Module reports are in
`cli/build/reports/tests/test/`, `jvm/build/reports/tests/test/`
and `typechecker/build/reports/tests/test/`.

| Seconds | M192 batch start | M196 | M197 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 486.007 | 523.026 | 524.359 |
| 92 carried-forward CLI cases, summed | 471.269 | 468.331 | 466.407 |
| Additive protocol CLI case | — | 10.354 | 10.395 |
| Binary protocol CLI case | — | 7.380 | 7.332 |
| Byte owner CLI case | — | 10.739 | 10.673 |
| Byte Singleton CLI case | — | 12.864 | 14.933 |
| 421 carried-forward JVM cases, summed | 762.016 | 762.467 | 766.865 |
| 171 carried-forward typechecker cases, summed | 109.185 | 107.581 | 108.046 |

The CLI `check` task completed last in all three clean runs.
The wrapper changed by +1.333 seconds (+0.255%) from M196 and
+38.352 seconds (+7.891%) from M192. The expanded case changed by
+2.069 seconds against M196. All individual cases stayed below
the investigation threshold.

### 2026-11-25 M197 cumulative runtime growth investigation

The four batch additions measured 43.333 JUnit seconds
against the cumulative 38.352-second clean wrapper
increase. The carried-forward CLI cases used 4.862 fewer summed
JUnit seconds, leaving 38.471 additional JUnit seconds on the critical
CLI task. Replay phase measurements separate runtime build, both
witness compiles, packaging and app execution. The maintained case
builds the expanded runtime once. The expanded case additionally
compiles and runs the scalar witness against that same file and checks
local-artifact rejection, while preserving separate compilation and
the observer.

The matched focused command used `:cli:test`, explicit filters for
the four controls below and the Byte Singleton case on M196 and
M197, `--rerun --offline --no-build-cache --console=plain --max-workers=4`.
Each ran in its isolated checkout with its own frozen inputs.
The four control times compare work independently of the extra
Byte case in the two later commands. Logs, command and XML are in
`build/m197/matched-timing/`.

| Focused JUnit seconds | M192 | M196 | M197 |
| --- | ---: | ---: | ---: |
| Character cursors | 13.054 | 13.023 | 13.222 |
| Float Singleton | 11.024 | 10.769 | 10.856 |
| Boxed Float | 8.443 | 8.558 | 8.381 |
| Boxed Integer and streams | 9.128 | 9.238 | 8.958 |
| Four controls, summed | 41.649 | 41.588 | 41.417 |
| Byte Singleton case | — | 12.330 | 13.868 |

The expanded case took 1.538 seconds longer in the matched
comparison. The four controls used 0.232 fewer summed seconds than
M192. The CLI remained on the critical path
and the extra measured work follows the witness coverage.
[M197 review handoff](milestone-197-numeric-replay.md#2026-11-25-runtime-growth-investigation-and-review-handoff)

## 2026-11-25 M198 linked Number protocols clean validation

The wrapper exited 0 in **533.3498381 seconds**, 96.6501619 seconds
below the limit. Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin
25.0.4.1+1 and Gradle 9.2.1 used four workers. All 27 tasks executed.
All 688 cases ran freshly with zero failures, errors or skips (96 CLI,
421 JVM and 171 typechecker). Test identifiers match M197.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The expanded CLI case reuses the Byte replay's runtime build and
javac invocation. It adds the Number and Exponentiable source-library
witness, separate Java observation, signature and bridge inspection,
and refusal cases. The scalar and combined oracle launches and Byte
Singleton checks ran on the same expanded runtime.

| Seconds | M197 | M198 | Change |
| --- | ---: | ---: | ---: |
| Clean wrapper | 524.359 | 533.350 | +8.991 |
| Byte Singleton and Number protocol CLI case | 14.933 | 18.199 | +3.266 |
| Other 95 CLI cases, summed | 494.807 | 501.646 | +6.839 |
| All 421 JVM cases, summed | 766.865 | 779.923 | +13.058 |
| All 171 typechecker cases, summed | 108.046 | 109.746 | +1.700 |

The CLI check completed last, followed by compiler staging. M197
is both the preceding and batch-start baseline. The wrapper grew
1.715% and the expanded case grew 21.9%. The wrapper and expanded
case stayed below their respective investigation thresholds, and
no existing case triggered the individual threshold. JUnit sums
measure overlapping case work.

The 781-path before and after input manifests match at
`df5fb1c3ab49955004e038bcd0056215b4073b10a9f20224751ce24c69fc87dc`.
Logs, task order, JUnit XML copies and the timing comparison are
under `build/m198/completion/`. Module reports are under
`cli/build/reports/tests/test/`, `jvm/build/reports/tests/test/` and
`typechecker/build/reports/tests/test/`.
[M198 review handoff](milestone-198-linked-number-protocols.md#frozen-clean-validation-and-review-handoff)

## 2026-11-25 M199 boxed Float protocols clean validation

The timed wrapper exited 0 in **524.2976714 seconds** with 105.7023286
seconds remaining to the limit. The host was Windows 11 Pro build
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 with four
workers. All 27 tasks executed. All 688 cases ran freshly with zero
failures, errors or skips (96 CLI, 421 JVM and 171 typechecker).
Test identities match M198 and M197.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The expanded Float CLI case reuses the runtime build and separate
Ceylon and Java compilation. It adds boxed Number and Exponentiable
dispatch, exact generic signatures and bridge instructions,
signed-zero bits, NaN and infinity, and incompatible runtime
refusals. The ordinary and registered launches retain the existing
combined output, Singleton identity and cursor exhaustion checks.

| Seconds | M197 batch start | M198 | M199 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 524.359 | 533.350 | 524.298 |
| Expanded Float CLI case | 12.268 | 13.568 | 12.475 |
| Other 95 CLI cases, summed | 497.472 | 506.277 | 497.392 |
| All 421 JVM cases, summed | 766.865 | 779.923 | 769.861 |
| All 171 typechecker cases, summed | 108.046 | 109.746 | 107.548 |

The CLI check finished last before staging in all three runs.
The wrapper took 9.052 seconds less than M198 and 0.061 seconds
less than M197. The expanded case took 1.093 seconds less than
M198 and 0.207 seconds more than M197. The comparable CLI peer
group of nine separate-compilation and packaged-launch tests
had medians of 11.466 seconds at M198 and 11.392 seconds at M197.
Neither the wrapper nor any individual case crossed a growth
threshold. Test sums measure overlapping work.

The 783-path before and after manifests match at SHA-256
`7a44389a6dd5b4617259665a6fc0b5c13311bd7ac23ea7374029d0f4c0d642f7`.
Logs, test and input deltas, XML reports and comparisons are under
`build/m199/completion/`. Module reports are in the respective
`build/reports/tests/test/` directories.
[M199 review handoff](milestone-199-boxed-float-protocols.md#frozen-clean-validation-and-review-handoff)

## 2026-11-25 M199 boxed Float result identity clean validation

The expanded Float CLI case verifies direct protocol returns as well
as scalar returns. The pure fraction retains the same native receiver
in ordinary and registered loads. Bytecode coverage checks a single
getter with no scalar conversion and distinguishes reuse of the boxed power
result from scalar recovery.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **528.5389336 seconds**, 101.4610664 seconds
below the limit. The host remained Windows 11 Pro build 26200 with a
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 with four workers.
All 27 tasks executed, and the same 688 tests ran freshly with zero
failures, errors or skips (96 CLI, 421 JVM and 171 typechecker).

| Seconds | M197 batch start | M198 | M199 round 1 | M199 round 2 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper | 524.359 | 533.350 | 524.298 | 528.539 |
| Expanded Float CLI case | 12.268 | 13.568 | 12.475 | 12.556 |
| Other 95 CLI cases, summed | 497.472 | 506.277 | 497.392 | 500.218 |
| All 421 JVM cases, summed | 766.865 | 779.923 | 769.861 | 761.357 |
| All 171 typechecker cases, summed | 108.046 | 109.746 | 107.548 | 107.258 |

CLI check remained the last check task and compiler staging followed.
The wrapper increased 4.241 seconds (0.809%) from round 1,
decreased 4.811 seconds (0.902%) from M198 and increased 4.180 seconds
(0.797%) from M197. The expanded Float case changed by +0.081, -1.012
and +0.288 seconds against those same baselines. No wrapper or individual
case crossed a growth threshold. JUnit sums include overlapping work.

The 783-path before and after input manifests match at
SHA-256 `8615b395d287b8e5fabf6580c4188382e77a37d8cf8c9621b319a14e15a0c57e`.
The logs, XML, timing and the four changed input hashes from round 1
are under `build/m199/completion-round2/`.
[Revision and review handoff](milestone-199-boxed-float-protocols.md#revised-frozen-validation-and-review-handoff)

## 2026-11-25 M200 source Float Iterable clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The frozen wrapper exited 0 in **548.993741 seconds**, 81.006259
seconds below the limit. The host was Windows 11 Pro build 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 with four workers.
All 27 tasks executed. All 688 tests ran freshly with zero failures,
errors or skips (96 CLI, 421 JVM and 171 typechecker). Test identities
match the baseline. The existing Float case adds the source traversal,
typed and raw payload checks, failure and optional transport refusals.

The 784-path before and after manifests match at SHA-256
`81680f29b425268a98c92a53aeb4d9b437671ebb3881ff4723ea94ad850fffda`.
The logs, XML and manifest comparisons are under `build/m200/completion/`.

| Seconds | M197 batch start | M199 | M200 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 524.359 | 528.539 | 548.994 |
| Expanded Float CLI case | 12.268 | 12.556 | 13.682 |
| Other 95 CLI cases, summed | 497.472 | 500.218 | 516.094 |
| All 421 JVM cases, summed | 766.865 | 761.357 | 789.349 |
| All 171 typechecker cases, summed | 108.046 | 107.258 | 118.520 |

CLI check finished last in all three runs. The wrapper grew
20.455 seconds (3.870%) from M199 and 24.635 seconds (4.698%) from
M197, crossing both growth thresholds. The expanded case increased
1.126 and 1.414 seconds against those respective baselines. No
individual case crossed the threshold. The unchanged cases
in all three modules used more JUnit seconds than either baseline.
Typechecker sources and tests are byte-identical to M199.
JUnit sums measure overlapping work. A matched timing comparison
investigates the wrapper increase.
[M200 milestone record](milestone-200-source-float-iterable.md#frozen-clean-validation-and-timing-finding)

### 2026-11-25 M200 matched runtime growth investigation

The two focused passes used the same five explicit CLI filters, JDK
and worker configuration. They ran serially, first in an isolated
checkout of M199 at `b25634b`, then on the frozen M200 inputs. The
command used `:cli:test --rerun --offline --no-build-cache
--console=plain --max-workers=4`. Both exited 0. The matched command,
logs and JUnit XML are under `build/m200/matched-timing/`.

| JUnit seconds | M199 | M200 | Change |
| --- | ---: | ---: | ---: |
| Expanded Float transport | 12.065 | 12.362 | +0.297 |
| Boxed Float owner | 8.373 | 8.365 | -0.008 |
| Optional Singleton and cursor null | 9.934 | 9.795 | -0.139 |
| Captured maps | 30.198 | 29.990 | -0.208 |
| Character cursor linkage | 13.332 | 13.160 | -0.172 |
| Four unchanged controls, summed | 61.837 | 61.310 | -0.527 |

The matched cases isolate the expanded separate-artifact test from
the full-suite overlap. The initial staging work differed between the
checkouts, so the comparison uses JUnit case times. The additional
checks reuse the existing runtime build, producer and consumer compiler
invocations, javac and both launch modes. The optional element refusal
adds one source-library check on a new input. It has to reach the
transport admission check after semantic validation, while the earlier
wrong-type cases stop in semantic analysis.

The measured change specific to the expanded case is small. The
full wrapper's increase coincided with higher times across unchanged
CLI, JVM and typechecker groups. The matched controls did not reproduce
that spread, and the typechecker code and fixtures have no input delta.
The timing evidence supports treating the broad increase as run-to-run
variation. These measurements reuse the frozen full validation and
are ready for independent review.
[Investigation and review handoff](milestone-200-source-float-iterable.md#matched-runtime-growth-investigation)

### 2026-11-25 M200 independent timing review

The same five-case command ran first on warmed M200 inputs and then on
the warmed M199 checkout. Both runs executed just the fresh CLI test task.
The wrappers took 75.094 and 73.862 seconds respectively. The expanded
Float case took 12.542 and 11.332 seconds. Four unchanged controls summed
to 60.883 and 60.712 seconds. Together with the first matched pair, this
measures +0.297 to +1.210 seconds for the expanded case and −0.527 to
+0.171 seconds across the controls. The broad clean-run slowdown did not
recur under matched conditions. The reviewer resolved the runtime-growth
finding and approved the frozen candidate in round 1. Review logs and XML
are under `build/m200/review/`.
[Independent review](milestone-200-source-float-iterable.md#2026-11-25-independent-review-round-1)

## 2026-11-25 M201 linked Float aggregates clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **532.834938 seconds**, 97.165062 seconds
below the limit. The host was Windows 11 Pro build 26200, Ryzen 9
5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 with four workers.
All 27 tasks executed. All 688 tests ran freshly with zero failures,
errors or skips (96 CLI, 421 JVM and 171 typechecker). Test identities
match M200 and M197.

The Float transport case adds the two checked aggregate methods,
all three public input shapes, order and cutoff checks, bytecode
checks, artifact refusals and two new packaged output lines.
It reuses the runtime build, separate producer and consumer compilation,
javac and ordinary and registered launches.

The 788-path before and after manifests match at SHA-256
`4dc8a194e8b6ab5795a268505bb16a5a78e0eabfd584b966076e71e6b9c84a44`.
Logs, timeline, XML, timing and the candidate input and runtime
comparisons are under `build/m201/completion/`.

| Seconds | M197 batch start | M200 | M201 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 524.359 | 548.994 | 532.835 |
| Expanded Float CLI case | 12.268 | 13.682 | 13.757 |
| Other 95 CLI cases, summed | 497.472 | 516.094 | 504.374 |
| All 421 JVM cases, summed | 766.865 | 789.349 | 772.335 |
| All 171 typechecker cases, summed | 108.046 | 118.520 | 108.909 |

CLI check finished last in each run, followed by compiler staging.
The wrapper took 16.159 seconds less than M200 and 8.476 seconds more
than M197. The Float case increased 0.075 and 1.489 seconds against
the two respective baselines. Neither the wrapper nor an individual
case crossed a growth threshold. JUnit sums measure work across
overlapping forks.
[M201 review handoff](milestone-201-linked-float-aggregates.md#frozen-clean-validation-and-review-handoff)

## 2026-11-25 M202 deterministic scalar helper clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **533.7399824 seconds**, 96.2600176 seconds
below the limit. The host was Windows 11 Pro build 26200, Ryzen 9
5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 with four workers.
All 27 tasks executed. All 688 tests ran freshly with zero failures,
errors or skips (96 CLI, 421 JVM and 171 typechecker). Test identities
match M201 and M197. The 788-path before and after manifests match
at `be89da55f6d182ac86f4a8f1936fd2dd8b5b38b361be668c3d77ce786b126e47`.
Logs, XML, counts, task timeline and input inventory are under
`build/m202/completion/`.

The existing Byte and numeric replay case now launches two fresh
compiler processes with the same source and runtime, relocates one
output, and compares the complete class inventory and digests,
generated Java and source map. It retains the 41-line oracle in both
launch modes. The isolated offline reproduction separately compares
full disassembly and the oracle across independently staged compilers.

| Seconds | M197 batch start | M201 | M202 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 524.359 | 532.835 | 533.740 |
| Expanded Byte and numeric replay | 14.933 | 18.307 | 24.226 |
| Other 95 CLI cases, summed | 494.807 | 499.824 | 495.696 |
| All 421 JVM cases, summed | 766.865 | 772.335 | 759.744 |
| All 171 typechecker cases, summed | 108.046 | 108.909 | 106.692 |

CLI check finished last, followed by compiler staging, in the three
runs. Wrapper deltas were +0.905 seconds (0.17%) from M201 and
+9.381 seconds (1.79%) from M197. The affected case triggered the
per-case threshold (+5.919 seconds and 32.33% from M201). No other
case crossed the threshold. The JUnit sums measure work across
overlapping forks. [Frozen evidence](milestone-202-deterministic-scalar-helpers.md#2026-11-25-frozen-clean-validation)

### 2026-11-25 M202 runtime growth investigation

The matched warmed CLI wrapper ran the expanded Byte and numeric
replay plus unchanged Float transport and boxed Float owner cases
on M197, M201 and M202. The Byte case took 13.939, 16.829 and
21.978 seconds, respectively. The two unchanged controls summed to
21.241, 23.010 and 22.466 seconds. The focused measurements reproduce
5.149 seconds of growth from M201 in the affected case while the
controls ran 0.544 seconds faster. [Matched command and logs](milestone-202-deterministic-scalar-helpers.md#matched-runtime-growth-investigation)

In the phase probe, the M201 in-process scalar compile took 1.194
seconds. M202's two fresh source launches took 6.318 and 6.401 seconds
through class emission. Precompiling the same launcher once and using
it in two new JVMs took 6.321 and 6.272 seconds with the precompile
included. The pair allows at most a 0.129-second measured saving and
would remove direct source-launcher coverage from the replay. The
implementation keeps both source-launcher processes because the
regression depends on independent compiler startup states. The
matched finding is ready for independent review on the frozen
candidate. [Phase comparison](milestone-202-deterministic-scalar-helpers.md#matched-runtime-growth-investigation)

The independent reviewer verified the matched and phase results from raw
JUnit XML. The 5.149-second case increase tracks the 5.123 to 5.206 seconds
of measured extra work from the two fresh compiler processes. The tested
precompiled-launcher control changed the phase by +0.003 and −0.129
seconds. The retained cost covers independent startup states and the
source-launcher path. The timing finding was resolved and the frozen
candidate approved in round 1. [Independent review](milestone-202-deterministic-scalar-helpers.md#2026-11-25-independent-review-round-1)

## 2026-11-25 M203 successor witness replay incremental validation

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The wrapper exited 0 in **527.9467171 seconds**, 102.0532829 seconds
below the limit. The host was Windows 11 Pro build 26200, Ryzen 9
5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 with four workers. All 688
tests ran freshly with zero failures, errors or skips (96 CLI, 421 JVM
and 171 typechecker). Test identities match M197 and M202. The only
execution input changes are the existing CLI test and three fixtures.
The two 791-path manifests match at
`426e797b6ed49e520675067cb299358bff00582ae3b35a05ee8e46b7c7d935bc`.
Logs, XML, task timeline, test identifiers and input inventory are under
`build/m203/completion/`.

The expanded replay retains the full 65-line combined prefix and the
41-line scalar oracle, appends five Float observations through separately
compiled Ceylon libraries, and exercises both witnesses in four verified
launch forms. It reuses one runtime build and one javac invocation and
checks fixture class collisions, the actual embedded runtime index and
loader ownership.

| Seconds | M197 clean | M202 clean | M203 incremental |
| --- | ---: | ---: | ---: |
| Wrapper | 524.359 | 533.740 | 527.947 |
| Expanded Byte, scalar and combined replay | 14.933 | 24.226 | 27.553 |
| Other 95 CLI cases, summed | 494.807 | 495.696 | 498.568 |
| All 421 JVM cases, summed | 766.865 | 759.744 | 773.621 |
| All 171 typechecker cases, summed | 108.046 | 106.692 | 100.540 |

The wrapper paths differ in preparation and the CLI finished last in
all three runs. M170 provides the last accepted same-command wrapper
reference at 601.0565489 seconds with 659 tests. The affected case rose
3.327 seconds (13.73%) from M202 and 12.620 seconds (84.51%) from M197.
No other case crossed the threshold. JUnit sums measure overlapping
fork work. [Frozen candidate, controls and critical path](milestone-203-successor-witness-replay.md#2026-11-25-frozen-incremental-validation)

### 2026-11-25 M203 matched timing comparison

The same warmed three-case CLI command ran on all three input sets.
The replay case took 14.349 seconds on M197, 22.293 on M202 and
25.624 on M203. The two unchanged controls summed to 21.223, 22.863
and 22.516 seconds. The affected case grew by 3.331 seconds (14.94%)
from M202. The expansion covers separately built Float libraries,
both application packaging forms and runtime refusal from the actual
combined entry. It reuses the prior runtime build and Java observer
invocation. Previous M202 timing evidence accounts for the independent
scalar compile cost in the cumulative M197 comparison. The M203
incremental run remains the frozen completion evidence.
[Matched evidence and artifacts](milestone-203-successor-witness-replay.md#matched-runtime-growth-comparison)

Independent review confirmed the matched case and control timings from
their XML and the exact inputs in both baseline worktrees. Of the
11.275-second matched growth from M197, 7.944 seconds were present at M202
and 3.331 seconds cover the additional M203 replay. The incremental
completion remained within budget. [Independent review](milestone-203-successor-witness-replay.md#2026-11-25-independent-review-round-1)

## 2026-11-26 M204 Float pair extrema clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1,
Gradle 9.2.1 and four workers. The wrapper exited 0 in **548.4062856
seconds**, 81.5937144 seconds under the limit. All 27 tasks executed.
All 688 tests ran freshly (96 CLI, 421 JVM, 171 typechecker), with
zero failures, errors or skips. Test identities match M203. Reports,
before and after manifests, and the task timeline are under
`build/m204/completion/`. The matching 794-path input manifest is
`895cb6e2c3897feb3a73c3da9febdc720ef219a61fd25b75a5667ee4d0db67e8`.

The Float CLI case adds a separately compiled caller, native and
Ceylon descriptor checks and a Java observer for the selected Float
methods. The case reuses the runtime build, library compilation,
observer compilation and ordinary and registered launches. It adds
two rejection permutations for the new binding record. The existing
Byte and successor replay case adds a refusal against its already
built, genuine predecessor runtime.

| Seconds | M202 clean | M203 incremental | M204 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 533.740 | 527.947 | 548.406 |
| Float transport and pair extrema | 13.712 | 13.935 | 14.748 |
| Byte transport and witness replay | 24.226 | 27.553 | 29.125 |
| Other 94 CLI cases, summed | 481.984 | 484.633 | 490.818 |
| All 421 JVM cases, summed | 759.744 | 773.621 | 788.377 |
| All 171 typechecker cases, summed | 106.692 | 100.540 | 108.457 |

CLI check finished last in both clean runs, followed by compiler
staging. The wrapper increased 14.666 seconds (2.748 percent) from
the latest comparable clean run. Neither the wrapper nor any case
crossed the growth threshold against M202. The current batch baseline
M203 used the incremental command. Its wrapper is recorded separately.
The two changed cases increased 0.813 and 1.572 JUnit seconds
against M203. The case sums measure work across overlapping forks.
Unchanged cases were broadly slower than M202, with median per-case
increases of 0.033 seconds in CLI, 0.041 seconds in JVM and zero in
typechecker.

M197 was the start of the previous batch. Relative to it, this clean
wrapper took 24.048 seconds longer and the expanded Byte/replay case
took 14.192 seconds longer. The M202 and M203 investigations trace
the inherited growth to the additional separately compiled and
verified replays. Compared with M203, M204's two extended cases
remain below the case growth threshold.
[M204 evidence](milestone-204-float-pair-extrema.md#2026-11-26-frozen-completion) |
[Matched M203 evidence](#2026-11-25-m203-matched-timing-comparison)

## 2026-11-26 M204 matched timing comparison

After checking the frozen input hashes, the existing M203 focused
command, staging sequence and four-worker configuration were applied
to M204. Each run executed all three filtered CLI cases freshly.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M203 | M204 | Delta |
| --- | ---: | ---: | ---: |
| Focused wrapper | 49.706 | 50.870 | +1.165 |
| Float transport | 14.252 | 14.458 | +0.206 |
| Byte transport and witness replay | 25.624 | 26.507 | +0.883 |
| Boxed Float ownership control | 8.264 | 8.307 | +0.043 |

The added source-library refusal against the genuine predecessor is
the only change in the Byte/replay case. The Float case reuses the
runtime generation, independent library and observer builds, and the
verified launches. The archived M203 baseline and current M204
comparison are in `build/m203/matched-timing/` and
`build/m204/matched-timing/`.

## 2026-11-26 M205 direct Float clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 with four workers. The wrapper exited 0 in **538.0917452
seconds**, 91.9082548 seconds under budget. All 27 tasks executed.
All 688 tests ran freshly (96 CLI, 421 JVM, 171 typechecker), with
zero failures, errors or skips. Test identities match M204. XML,
test IDs, input manifests and task timeline are in
`build/m205/completion/` for the 800-path candidate manifest
`71affc2cc5e12da70ea94599e8b1f88d0d7ac507b5aef5a6c3f9720a3b53e8e1`.

The existing Float case now covers direct construction, member binding,
checked scalar comparison, numerical edge behavior, exception messages
and causes, and tampered-runtime refusal. It reuses the verified runtime
build, Ceylon library compilation, Java observer build and both loading
modes. The 56-line packaged oracle preserves the first 52 lines.

| Seconds | M203 incremental | M204 clean | M205 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 548.406 | 538.092 |
| Expanded Float case | 13.935 | 14.748 | 14.041 |
| Byte transport and replay case | 27.553 | 29.125 | 28.656 |
| Other 94 CLI cases, summed | 484.633 | 490.818 | 481.341 |
| All 421 JVM cases, summed | 773.621 | 788.377 | 774.573 |
| All 171 typechecker cases, summed | 100.540 | 108.457 | 105.419 |

CLI check finished last in both clean runs, followed by compiler
staging. The M205 clean wrapper improved 10.315 seconds against M204.
The expanded Float case improved 0.707 seconds. No case crossed the
growth thresholds against M204. The M203 batch baseline used the
incremental command. Its wrapper is recorded separately. The Float and
Byte/replay cases grew 0.106 and 1.103 JUnit seconds against M203. The
JUnit sums measure work across overlapping forks.
[M205 evidence](milestone-205-float-direct-members.md#2026-11-26-frozen-completion)

## 2026-11-26 M205 matched timing comparison

The three focused CLI cases ran freshly on the frozen candidate,
using the staging command and matched configuration used at M203.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M203 | M204 | M205 |
| --- | ---: | ---: | ---: |
| Focused wrapper | 49.706 | 50.870 | 51.520 |
| Expanded Float case | 14.252 | 14.458 | 15.238 |
| Byte transport and replay | 25.624 | 26.507 | 26.444 |
| Boxed Float ownership control | 8.264 | 8.307 | 8.253 |

The wrapper grew 0.650 seconds against M204 and 1.815 seconds against
M203. The Float case grew 0.780 and 0.986 seconds. Both control cases
were faster than M204. The Float case adds direct member and error
coverage while sharing its build and launch setup. No threshold was
crossed. Logs and XML are in `build/m205/matched-timing/`.

## 2026-11-26 M206 Float stream extrema clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 with four workers. The wrapper exited 0 in **540.6727212
seconds**, 89.3272788 seconds under budget. All 27 tasks executed.
All 688 tests ran freshly (96 CLI, 421 JVM, 171 typechecker), with
zero failures, errors or skips. Test identifiers match M205.
XML, timeline and the 806-path matching input manifests are under
`build/m206/completion/`. Their SHA-256 is
`26aab19fa74c61ab8d81e365feb2e0fc6dbd12d8fc804fa983609107c606b0dc`.

The existing Float case now covers both checked extrema, separate
nullable and nonempty source producers and callers, the result carrier
and runtime descriptor, traversal cutoffs and runtime refusals. It reuses
the same Ceylon producer and consumer compilation, observer build and
verified launches. The packaged oracle preserves the first 56
observations and appends three extrema results.

| Seconds | M203 incremental | M205 clean | M206 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 538.092 | 540.673 |
| Expanded Float case | 13.935 | 14.041 | 14.571 |
| Byte transport and replay case | 27.553 | 28.656 | 28.877 |
| Other 94 CLI cases, summed | 484.633 | 481.341 | 481.632 |
| All 421 JVM cases, summed | 773.621 | 774.573 | 764.340 |
| All 171 typechecker cases, summed | 100.540 | 105.419 | 106.918 |

CLI check finished last in both clean runs, followed by compiler staging.
The M206 clean wrapper took 2.581 seconds longer (0.48 percent).
The expanded Float case took 0.530 seconds longer. Neither the wrapper
nor any case crossed a growth threshold against M205. The M203
incremental wall time is separate. The Float and Byte/replay cases
increased 0.636 and 1.324 JUnit seconds against M203. JUnit sums measure
work across overlapping forks.
[M206 evidence](milestone-206-float-stream-extrema.md#2026-11-26-frozen-completion)

## 2026-11-26 M206 matched timing comparison

All three focused CLI cases ran freshly on the frozen candidate, using
the staged compiler and matched configuration from M203 and M205.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M203 | M205 | M206 |
| --- | ---: | ---: | ---: |
| Focused wrapper | 49.706 | 51.520 | 51.798 |
| Expanded Float case | 14.252 | 15.238 | 15.142 |
| Byte transport and replay | 25.624 | 26.444 | 26.735 |
| Boxed Float ownership control | 8.264 | 8.253 | 8.259 |

The wrapper grew 2.092 seconds from M203 and 0.278 from M205. The
expanded Float case grew 0.890 seconds from M203 and took 0.096
seconds less than M205. The Byte replay increased 1.111 and 0.291
seconds from those baselines. The boxed Float ownership control
held within 0.006 seconds of both. Evidence is in
`build/m206/matched-timing/`.

## 2026-11-26 M207 Float parse result clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 with four workers. The wrapper exited 0 in **544.4349275
seconds**, 85.5650725 seconds under budget. All 27 tasks executed.
All 688 tests ran freshly (96 CLI, 421 JVM and 171 typechecker), with
zero failures, errors or skips. Test IDs match M206. Reports, timeline
and 811-path matching input manifests are in `build/m207/completion/`.
Their SHA-256 is
`536fa469f1aaeeab837b19fde1a9bc9d182a1e9807c86d3f6c65fd55426e05dd`.

The existing Float case adds exact union provisioning and narrowing
through separate source libraries, actual runtime owner and subtype
checks, nominal descriptor identity, and admission refusals. It reuses
the existing runtime build, separate Ceylon producer and consumer,
Java observer compilation and verified launches. The 61-line application
oracle preserves the first 59 lines.

| Seconds | M203 incremental | M206 clean | M207 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 540.673 | 544.435 |
| Expanded Float case | 13.935 | 14.571 | 15.143 |
| Byte transport and replay case | 27.553 | 28.877 | 28.626 |
| Other 94 CLI cases, summed | 484.633 | 481.632 | 484.633 |
| All 421 JVM cases, summed | 773.621 | 764.340 | 764.947 |
| All 171 typechecker cases, summed | 100.540 | 106.918 | 105.097 |

CLI check finished last, followed by compiler staging. The M207 clean
wrapper increased 3.762 seconds (0.70 percent) from the comparable
M206 clean run. The expanded Float case took 0.572 seconds longer.
No wrapper or case threshold was crossed. The M203 incremental wall
time is separate. The Float and Byte/replay cases increased 1.208 and
1.073 JUnit seconds from M203. JUnit sums represent work across
overlapping forks.
[M207 evidence](milestone-207-float-parse-result.md#2026-11-26-frozen-completion)

## 2026-11-26 M207 matched timing comparison

All three focused CLI cases ran freshly on the frozen candidate with
the same staging and worker configuration used for M203 and M206.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M203 | M206 | M207 |
| --- | ---: | ---: | ---: |
| Focused wrapper | 49.706 | 51.798 | 52.127 |
| Expanded Float case | 14.252 | 15.142 | 15.796 |
| Byte transport and replay | 25.624 | 26.735 | 26.370 |
| Boxed Float ownership control | 8.264 | 8.259 | 8.269 |

The wrapper increased 2.421 seconds against M203 and 0.329 against
M206. The expanded Float case increased 1.544 and 0.654 seconds.
The Byte replay grew 0.746 seconds from M203 and took 0.365 seconds
less than M206. The ownership control stayed within 0.010 seconds of
both. Evidence is in `build/m207/matched-timing/`.

## 2026-11-26 M208 Float parser inputs clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 with four workers. The corrected wrapper exited 0 in
**549.148869 seconds**, 80.851131 seconds under budget. All 27 tasks
executed and 688 tests ran freshly (96 CLI, 421 JVM and 171 typechecker)
with zero failures, errors and skips. Test IDs match M207. Reports,
timeline and matching 818-path manifests are in `build/m208/completion/`.
The manifest SHA-256 is
`595cd9782f0878b494e5f7029b1d97ef8f549fab5a75ef7316286fc9382a8625`.

The maintained Float case adds the pinned suffix and JDK leaf checks
to the existing observer and app. The app has a 79-line oracle under
both loaders, preserving its 61-line prefix. The round-1 correction
adds one small compiled Ceylon application with an explicit Java
dependency to check absent, cause-only and explicit exception messages
and Error escaping. The existing bootstrap case adds trusted leaf
signature and declared exception controls. The initial 545.1209879-second
run is archived in `build/m208/completion-initial/`. The review probe
reproduced a missing message-path regression there, and the corrected
candidate ran the full suite again.

| Seconds | M203 incremental | M207 clean | M208 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 544.435 | 549.149 |
| Expanded Float case | 13.935 | 15.143 | 16.761 |
| Byte transport and replay case | 27.553 | 28.626 | 29.478 |
| Other 94 CLI cases, summed | 484.633 | 484.633 | 486.768 |
| All 421 JVM cases, summed | 773.621 | 764.947 | 769.719 |
| All 171 typechecker cases, summed | 100.540 | 105.097 | 106.862 |

CLI check finished last, followed by compiler staging. The M208 clean
wrapper increased 4.714 seconds (0.87 percent) from the comparable M207
clean run. The expanded Float case took 1.618 seconds longer. Compared
with the initial M208 clean run, the wrapper and the Float case
increased 4.028 and 0.933 seconds. No wrapper or case threshold was
crossed against a comparable clean run. M203 used the incremental
command. JUnit sums represent work across overlapping forks.
[M208 evidence](milestone-208-float-parser-inputs.md#2026-11-26-frozen-completion)

## 2026-11-26 M208 matched timing comparison

All three focused CLI cases ran freshly on the frozen corrected
candidate with the same staging and worker configuration as M203
and M207.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M203 | M207 | M208 |
| --- | ---: | ---: | ---: |
| Focused wrapper | 49.706 | 52.127 | 53.906 |
| Expanded Float case | 14.252 | 15.796 | 17.456 |
| Byte transport and replay | 25.624 | 26.370 | 26.391 |
| Boxed Float ownership control | 8.264 | 8.269 | 8.290 |

The wrapper increased 4.200 seconds against M203 and 1.779 against
M207. The expanded Float case increased 3.204 and 1.660 seconds with
the pinned checks and a separate compile and launch for the Java
catch fixture. The unchanged Byte replay increased 0.767 and 0.021
seconds and the ownership control increased 0.026 and 0.021 seconds.
No timing threshold was crossed. The comparison, XML and logs are
in `build/m208/matched-timing/`.

## 2026-11-26 M209 Float parser clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 with four workers. The wrapper exited 0 in
**549.1730724 seconds**, 80.8269276 seconds under budget. All 27 tasks
executed and 688 tests ran freshly (96 CLI, 421 JVM and 171
typechecker), with zero failures, errors and skips. Test identities
match M208. Reports and matching 822-path input manifests are in
`build/m209/completion/`. The manifest SHA-256 is
`9e5271313514b4618ca9c2ac528347a79ddc785adde53c2aa507a6d62467bb84`.

The maintained Float family reuses the existing publisher, independent
Ceylon source-library and runtime observer launches. It adds the
original parser's public cases and checked call owners, plus compiler
and registration refusal of a substituted parser. The two packaged
87-line oracles preserve the 79-line prefix. An untimed replay compares
both public forms against the checked source tree on 22,643 strings.

| Seconds | M203 incremental | M208 clean | M209 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 549.149 | 549.173 |
| Expanded Float case | 13.935 | 16.761 | 17.065 |
| Byte transport and replay case | 27.553 | 29.478 | 29.817 |
| Other 94 CLI cases, summed | 484.633 | 486.768 | 486.458 |
| All 421 JVM cases, summed | 773.621 | 769.719 | 778.959 |
| All 171 typechecker cases, summed | 100.540 | 106.862 | 105.364 |

CLI check finished last, followed by compiler staging. The M209 clean
wrapper increased 0.024 seconds from M208. The expanded Float case
increased 0.304 seconds, and Byte replay increased 0.339. No wrapper
or case threshold was crossed against the comparable clean runs.
M203 used the incremental command. JUnit sums represent work across
overlapping forks.
[M209 evidence](milestone-209-float-parser.md#2026-11-26-frozen-completion)

## 2026-11-26 M209 matched timing comparison

All three focused CLI cases ran freshly on the frozen M209 inputs
with the same staging and worker configuration as M203 and M208.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M203 | M208 | M209 |
| --- | ---: | ---: | ---: |
| Focused wrapper | 49.706 | 53.906 | 54.620 |
| Expanded Float case | 14.252 | 17.456 | 18.191 |
| Byte transport and replay | 25.624 | 26.391 | 26.369 |
| Boxed Float ownership control | 8.264 | 8.290 | 8.304 |

The wrapper increased 4.914 seconds against M203 and 0.714 against
M208. The expanded Float case increased 3.939 and 0.735 seconds with
the new parser cases and owner-refusal checks on the existing runtime
and launch setup. The other two cases stayed within 0.745 seconds of
M203 and 0.022 seconds of M208. No timing threshold was crossed. The
comparison, XML and logs are in `build/m209/matched-timing/`.

## 2026-11-26 M210 StringBuilder clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 with four workers. The wrapper exited 0 in
**550.319678 seconds**, 79.680322 seconds under budget. All 27 tasks
executed and 688 tests ran freshly (96 CLI, 421 JVM and 171
typechecker), with zero failures, errors and skips. Test identities
match M209. Reports and matching 829-path input manifests are in
`build/m210/completion/`. The manifest SHA-256 is
`ce276a3f0e0cd96ac5b88e2fdcf9992ffa3e5eb80bf4aac109b47f11d0e7f6cc`.

The maintained Float family reuses the publisher, separate Ceylon
library compilation and both runtime observer launches. It adds
builder and cursor operations, effect and abrupt-flow observations,
unsupported-call refusal and a substituted builder refusal. The
combined 100-line oracle preserves its first 87 lines. The existing
bootstrap case now checks all twenty trusted builder facts and
negative resolution controls.

| Seconds | M203 incremental | M209 clean | M210 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 549.173 | 550.320 |
| Expanded Float case | 13.935 | 17.065 | 18.770 |
| Byte transport and replay case | 27.553 | 29.817 | 29.087 |
| Other 94 CLI cases, summed | 484.633 | 486.458 | 486.806 |
| All 421 JVM cases, summed | 773.621 | 778.959 | 758.516 |
| All 171 typechecker cases, summed | 100.540 | 105.364 | 109.713 |

CLI check finished last, followed by compiler staging. The M210 clean
wrapper increased 1.147 seconds (0.21 percent) from M209. The expanded
Float case increased 1.705 seconds and Byte replay decreased 0.730.
No case or wrapper threshold was crossed against the comparable clean
runs. M203 used the incremental command. JUnit sums represent work
across overlapping forks.
[M210 evidence](milestone-210-float-string-builder.md#2026-11-26-frozen-completion)

## 2026-11-26 M210 matched timing comparison

All three focused CLI cases ran freshly on the frozen M210 inputs
with the same staging and worker configuration as M203 and M209.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M203 | M209 | M210 |
| --- | ---: | ---: | ---: |
| Focused wrapper | 49.706 | 54.620 | 55.652 |
| Expanded Float case | 14.252 | 18.191 | 19.190 |
| Byte transport and replay | 25.624 | 26.369 | 26.519 |
| Boxed Float ownership control | 8.264 | 8.304 | 8.294 |

The wrapper increased 5.947 seconds against M203 and 1.032 against
M209. The expanded Float case increased 4.938 and 0.999 seconds with
the checked builder publication, unsupported-call compile and
substituted-owner compilation and registration controls. Its
cumulative increase is 34.6 percent and 0.062 seconds below the
absolute case threshold. The other cases changed by no more than
0.895 seconds against M203 or 0.150 seconds against M209. The
comparison, XML and logs are in `build/m210/matched-timing/`.

## 2026-11-26 M211 matched timing comparison

The same three focused CLI cases ran freshly on M211's frozen inputs
with the established staging and worker configuration. M203 and M210
are the matched batch and preceding milestone comparisons.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M203 | M210 | M211 before archive change | M211 frozen |
| --- | ---: | ---: | ---: | ---: |
| Focused wrapper | 49.706 | 55.652 | 55.469 | 54.241 |
| Expanded Float case | 14.252 | 19.190 | 19.163 | 18.355 |
| Byte transport and replay | 25.624 | 26.519 | 26.511 | 26.058 |
| Boxed Float ownership control | 8.264 | 8.294 | 8.234 | 8.242 |

The frozen Float case increased 4.103 seconds (28.8 percent) against M203
and decreased 0.835 seconds against M210. The wrapper increased 4.535
seconds from M203 and decreased 1.411 seconds from M210. Both remained
below their absolute growth thresholds. A scratch comparison of 19
malformed archive recipes checked names in original order and exact
entry bytes, measuring 0.614–0.655 seconds less setup per batch over
six trials with a buffered writer and an ordered snapshot. The frozen
case retains each separate malformed runtime, including the new helper
substitution, and all compiler and registered-launch proofs. Reports
and comparisons are in `build/m211/matched-timing/` and
`build/m211/matched-unoptimized/`.
[Archive setup evidence](milestone-211-float-format-helpers.md#measured-refusal-archive-setup)

## 2026-11-26 M211 Float format helpers clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 with four workers. The wrapper exited 0 in
**542.7249885 seconds**, 87.2750115 seconds under budget. All 27 tasks
executed and 688 tests ran freshly (96 CLI, 421 JVM and 171 typechecker),
with zero failures, errors or skips. Test identities match M210. Reports
and matching 837-path manifests are in `build/m211/completion/` at
SHA-256 `8db4d2e437e284b870ab0e9ba91e2fdde891843cc6dad7512554dafa37ba0c0b`.

The maintained Float family reuses the publisher, separate Ceylon
compilation and packaged launches. It checks the private Float helpers,
String repetition and reversal, and the checked Character range through
the ordinary and registered runtime boundaries. The combined 113-line
oracle preserves its first 100 lines. The existing bootstrap case now
checks the exact `Math.log10` binding and its negative controls. The
Float family reuses one runtime entry snapshot to construct its distinct
refusal artifacts and retains individual assertions for each failure.

| Seconds | M203 incremental | M210 clean | M211 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 550.320 | 542.725 |
| Expanded Float case | 13.935 | 18.770 | 18.161 |
| Byte transport and replay case | 27.553 | 29.087 | 28.746 |
| Other 94 CLI cases, summed | 484.633 | 486.806 | 481.020 |
| All 421 JVM cases, summed | 773.621 | 758.516 | 770.946 |
| All 171 typechecker cases, summed | 100.540 | 109.713 | 107.098 |

The CLI check finished last, followed by compiler staging. The clean
wrapper decreased 7.595 seconds (1.38 percent) from M210. The expanded
Float case decreased 0.609 seconds and Byte replay decreased 0.341.
No clean-comparison case or wrapper threshold was crossed. M203 used the
incremental command, and the matched section above compares identical
commands. Aggregated JUnit durations measure work across overlapping
forks.
[M211 evidence](milestone-211-float-format-helpers.md#2026-11-26-frozen-completion)

## 2026-11-26 M212 matched timing comparison

The same three CLI cases ran freshly on M212's frozen inputs with the
established staging and worker configuration. M203 and M211 are the
matched batch and preceding milestone comparisons.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M203 | M211 | M212 |
| --- | ---: | ---: | ---: |
| Focused wrapper | 49.706 | 54.241 | 54.847 |
| Expanded Float case | 14.252 | 18.355 | 18.664 |
| Byte transport and replay | 25.624 | 26.058 | 26.270 |
| Boxed Float ownership control | 8.264 | 8.242 | 8.357 |

The wrapper grew 0.606 seconds against M211 and 5.141 against M203.
The expanded Float case grew 0.309 and 4.412 seconds with the complete
public formatter witness and changed formatter binding refusal. The
cumulative case increase of 31.0 percent stays 0.588 seconds below
the absolute threshold. The controls moved by no more than 0.212
seconds against M211 and 0.646 against M203. Reports and comparisons
are in `build/m212/matched-timing/`.
[M212 evidence](milestone-212-float-formatter.md#matched-batch-baseline-comparison)

## 2026-11-26 M212 Float formatter clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle
9.2.1 with four workers. The wrapper exited 0 in **541.8159002 seconds**,
88.1840998 seconds under budget. All 27 tasks executed and all 688 tests
ran freshly (96 CLI, 421 JVM and 171 typechecker) with zero failures,
errors or skips. Test identities match M211. Reports and the matching
840-path manifests are in `build/m212/completion/` at SHA-256
`b160958d482be9786d6a618b604e147f1da5c3a3450c163a251d27b430df914e`.

The existing Float case adds the public formatter and its caller,
the fixture oracle, Unicode and assertion controls, call evaluation
traces, and a changed binding refusal. It reuses the runtime publisher,
independent Ceylon caller and ordinary and registered packaged launches.
The 133-line oracle preserves the first 113 lines.

| Seconds | M203 incremental | M211 clean | M212 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 542.725 | 541.816 |
| Expanded Float case | 13.935 | 18.161 | 18.657 |
| Byte transport and replay case | 27.553 | 28.746 | 28.536 |
| Other 94 CLI cases, summed | 484.633 | 481.020 | 479.895 |
| All 421 JVM cases, summed | 773.621 | 770.946 | 760.546 |
| All 171 typechecker cases, summed | 100.540 | 107.098 | 108.213 |

The CLI check finished last, followed by compiler staging. The
comparable clean wrapper decreased 0.909 seconds (0.17 percent) from
M211. The expanded Float case grew 0.496 seconds and Byte replay
decreased 0.210. No comparable clean threshold was crossed. The M203
incremental wrapper is a separate measurement, with equivalent cases
and commands compared in the matched section above. JUnit sums
represent work across overlapping forks.
[M212 evidence](milestone-212-float-formatter.md#2026-11-26-frozen-completion)

## 2026-11-26 M213 round 1 indexed Float clean validation

The standard clean offline check and compiler staging ran all 27 tasks
and 688 fresh tests in **542.3524442 seconds**, with no failure, error
or skip. The changed Float case took 19.561 seconds and Byte replay took
28.762. The comparable M212 wrapper took 541.8159002 seconds, with Float
and Byte cases at 18.657 and 28.536 seconds. The Float case is 5.626
seconds longer than the M203 case from the incremental suite. The
matched command measured 4.923 seconds of growth on the same candidate,
below the 5-second absolute threshold. The independent review found a
missing assertion detail and stale omission rows, so round 1 required
changes. Reports and the 844-path input manifest are in
`build/m213/round-1-completion/`.
[Round 1 findings](milestone-213-float-indexed-collections.md#2026-11-26-independent-review-round-1)

## 2026-11-26 M213 matched timing comparison

The same three CLI cases ran freshly on both frozen M213 candidates with
the established staging and worker configuration.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M203 | M212 | M213 round 1 | M213 round 2 |
| --- | ---: | ---: | ---: | ---: |
| Focused wrapper | 49.706 | 54.847 | 55.689 | 55.553 |
| Expanded Float case | 14.252 | 18.664 | 19.175 | 19.098 |
| Byte transport and replay | 25.624 | 26.270 | 26.684 | 26.563 |
| Boxed Float ownership control | 8.264 | 8.357 | 8.290 | 8.315 |

The round 2 Float case increased 4.846 seconds against M203 and
0.434 against M212. The wrapper increased 5.847 and 0.706 seconds.
Both stayed below their absolute growth thresholds. Byte and boxed
ownership controls moved by no more than 0.939 seconds from either
baseline. Round 2 adds the checked live-tail assertion proof and
omission ledger verification to the maintained indexed List and
Iterable coverage. Reports and comparisons are in
`build/m213/round-1-matched-timing/` and `build/m213/matched-timing/`.
[Round 2 fixes](milestone-213-float-indexed-collections.md#2026-11-26-round-1-fixes-and-focused-verification)

## 2026-11-26 M213 round 2 indexed Float clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle
9.2.1 with four workers. The wrapper exited 0 in **544.8901443 seconds**,
85.1098557 seconds under budget. All 27 tasks executed and all 688
tests ran freshly (96 CLI, 421 JVM and 171 typechecker), with zero
failures, errors or skips. Test identities match M212. Reports and
matching 844-path manifests are in `build/m213/completion/` at SHA-256
`309c6404ba7cbf43f037d55dbfde1f078bcdb62d2f46754349b4cdb0406839ab`.

The maintained Float family adds separate Ceylon indexed List and
Iterable calls, live tails, size and iterator effects, the complete
assertion after shrinkage, and refused runtime substitution. It
reuses both packaged launch routes and preserves all 133 output lines.

| Seconds | M203 incremental | M212 clean | M213 round 2 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 541.816 | 544.890 |
| Expanded Float case | 13.935 | 18.657 | 19.218 |
| Byte transport and replay case | 27.553 | 28.536 | 28.846 |
| Other 94 CLI cases, summed | 484.633 | 479.895 | 480.205 |
| All 421 JVM cases, summed | 773.621 | 760.546 | 756.339 |
| All 171 typechecker cases, summed | 100.540 | 108.213 | 107.561 |

CLI check finished last, followed by compiler staging. The comparable
clean wrapper increased 3.074 seconds (0.57 percent) from M212. The
Float case grew 0.561 seconds and Byte replay grew 0.310. No comparable
clean threshold was crossed. The M203 incremental signal uses a
different command. The matched measurements above compare the same
command and resolve that signal. Aggregated JUnit times measure work
across overlapping forks.
[M213 evidence](milestone-213-float-indexed-collections.md#2026-11-26-frozen-completion-round-2)

## 2026-11-26 M214 matched timing comparison

The same three fresh CLI cases ran with the established staging and
worker configuration. The initial and final M214 candidates differ
only in the Java observer compilation mechanism.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --rerun --offline --no-build-cache --console=plain --max-workers=4
~~~

| Seconds | M203 | M213 | M214 initial | M214 final |
| --- | ---: | ---: | ---: | ---: |
| Focused wrapper | 49.706 | 55.553 | 55.868 | 55.033 |
| Expanded Float case | 14.252 | 19.098 | 19.802 | 19.015 |
| Byte transport and replay | 25.624 | 26.563 | 26.151 | 26.144 |
| Boxed Float ownership control | 8.264 | 8.315 | 8.321 | 8.264 |

The initial Float case grew 5.550 seconds (38.9 percent) from M203 and
triggered a growth investigation. The new Array publication and genuine
refusal have measurable costs. Profiling the Java observer isolated an
avoidable subprocess cost. Reusing the loaded JDK compiler saved
0.615–0.690 seconds in six isolated comparisons with identical output
class bytes. The explicit classpath still rejects an omitted producer.
All independent Ceylon compilations, genuine packaged launches and
individual refusal controls are retained.

The final matched Float case was 0.787 seconds faster than the initial
M214 candidate, 0.083 seconds faster than M213 and 4.763 seconds above
M203. The final wrapper increased 5.327 seconds from M203 and
decreased 0.520 seconds from M213. The unchanged control cases moved
by at most 0.520 seconds against either baseline. All cases stayed
below the absolute thresholds. Logs, reports and phase evidence are
in `build/m214/matched-timing/`, `build/m214/unoptimized-matched-timing/`
and `build/m214/phase/`.
[Investigation evidence](milestone-214-float-array-storage.md#growth-finding-and-same-candidate-comparison)

## 2026-11-26 M214 native Float Array clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 with four workers. The wrapper exited 0 in
**542.0759629 seconds**, 87.9240371 seconds under budget. All 27 tasks
executed and all 688 tests ran freshly (96 CLI, 421 JVM and 171
typechecker), with zero failures, errors or skips. JUnit identities
match M213. Reports and matching 847-path manifests are in
`build/m214/completion/` at SHA-256
`81b96261b956a3545847a19e55652c7dac99ad2c2c801ee8c6ae85752fbb7279`.

The maintained Float family publishes the pinned native Array storage
owner and adds ABI, distinct primitive backing, descriptor, copying,
iterator, rest and runtime ownership checks and a causal Array refusal.
The existing independently compiled Java observer runs under both
runtime loaders. Both packaged application launches retain all 133
lines. The Java observer compiles with the same isolated inputs
through the loaded JDK compiler.

| Seconds | M203 incremental | M213 clean | M214 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 544.890 | 542.076 |
| Expanded Float case | 13.935 | 19.218 | 18.878 |
| Byte transport and replay case | 27.553 | 28.846 | 28.454 |
| Other 94 CLI cases, summed | 484.633 | 480.205 | 478.931 |
| All 421 JVM cases, summed | 773.621 | 756.339 | 765.200 |
| All 171 typechecker cases, summed | 100.540 | 107.561 | 105.630 |

CLI check finished last, followed by compiler staging. The comparable
clean wrapper decreased 2.814 seconds (0.52 percent) from M213.
The Float case decreased 0.340 seconds and Byte replay decreased
0.392. No clean threshold was crossed. Equivalent comparisons
against the M203 incremental baseline use the matched case command
above. Aggregated JUnit durations measure work across overlapping
forks.
[M214 evidence](milestone-214-float-array-storage.md#2026-11-26-frozen-completion)

## 2026-11-26 M215 matched timing comparison

The same fresh three-case CLI command isolates the expanded Float case
and preserves two nearby controls. M215 matched its frozen 852 inputs
before testing.

| Seconds | M203 | M214 | M215 |
| --- | ---: | ---: | ---: |
| Matched wrapper | 49.706 | 55.033 | 55.950 |
| Expanded Float case | 14.252 | 19.015 | 19.453 |
| Byte transport and replay | 25.624 | 26.144 | 26.409 |
| Boxed Float owner | 8.264 | 8.264 | 8.483 |

The Float case crossed the M203 threshold at +5.201 seconds and
+36.5 percent. Its increase from M214 was 0.438 seconds. The two
other cases moved 0.219–0.265 seconds from M214. Packaging through
the JDK jar ToolProvider saved a median 0.149 seconds in six paired
runs and retained ordered entry payloads. Fresh JVM validation of
the added operation ledger refusal takes 0.200–0.245 seconds and is
needed to prove that the runtime artifact is independently rejected.
The compiler refusal takes 0.005–0.007 seconds. Alternating publisher,
positive-launch and warmed compiler measurements bound the local
increase and its variation. The expanded producer, consumer, Array
mutation and assignment witnesses, independent loader and negative
paths all remain exercised.
[M215 growth evidence](milestone-215-float-array-operations.md#growth-reconciliation)

## 2026-11-26 M215 public Float Array clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The final clean wrapper exited 0 in 546.0465754 seconds on Windows 11 Pro
build 26200 with a Ryzen 9 5950X, Temurin 25.0.4.1+1, Gradle 9.2.1 and
four workers. All 27 tasks executed. The 688 fresh tests passed
(96 CLI, 421 JVM and 171 typechecker), with no skips and unchanged
test identities. The expanded Float case retains the prior 133
lines and adds 28 Array lines. It includes separately compiled Array
calls and fixed Tuple materialization, checked original mutation and
primitive backing aliases, and paired operation-ledger refusals.

| Seconds | M203 incremental | M214 clean | M215 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 542.076 | 546.047 |
| Expanded Float case | 13.935 | 18.878 | 19.221 |
| Byte transport and replay | 27.553 | 28.454 | 29.063 |
| Other 94 CLI cases, summed | 484.633 | 478.931 | 480.834 |
| All 421 JVM cases, summed | 773.621 | 765.200 | 761.067 |
| All 171 typechecker cases, summed | 100.540 | 105.630 | 107.591 |

CLI check finished last. The compatible clean wrapper changed +3.971
seconds from M214. The M203 incremental wrapper remains context.
The matched comparison above covers the batch thresholds. Aggregated
case times measure work across overlapping forks.
[M215 evidence](milestone-215-float-array-operations.md#2026-11-26-round-2-frozen-completion)

## 2026-11-26 M216 matched timing comparison

The fresh three-case CLI comparison uses the frozen 857-path M216
candidate and the same M203 and M215 command.

| Seconds | M203 | M215 | M216 |
| --- | ---: | ---: | ---: |
| Matched wrapper | 49.706 | 55.950 | 56.783 |
| Expanded Float case | 14.252 | 19.453 | 20.020 |
| Byte transport and replay | 25.624 | 26.409 | 26.718 |
| Boxed Float owner | 8.264 | 8.483 | 8.461 |

The Float case crossed the batch investigation threshold by growing
5.768 seconds over M203. The 0.567-second increase from M215 includes
the new real registered artifact refusal at median 0.205 seconds, the
typed Java carrier refusal at median 0.033 seconds and a 0.021-second
median publication difference. The rest varies within the range of the
unchanged Byte control and the two M216 matches. The earlier Float
witnesses still run, along with the native Array and indexed List
branches, checked Iterator control, and separate artifact and type
checks.
[M216 growth evidence](milestone-216-native-float-aggregates.md#matched-timing-and-growth-reconciliation)

## 2026-11-26 M216 native Float aggregates clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The final clean wrapper exited 0 in 547.5441457 seconds on Windows 11 Pro
build 26200 with a Ryzen 9 5950X, Temurin 25.0.4.1+1, Gradle 9.2.1 and
four workers. All 27 tasks executed. The 688 fresh tests passed
(96 CLI, 421 JVM and 171 typechecker), with no skips and unchanged
test identities. The expanded Float case retains the prior 161
lines and adds six native aggregate lines. It includes separate Array
and List callers, primitive Float and Double accumulation, and
typed Java carrier and registered native-ledger refusals.

| Seconds | M203 incremental | M215 clean | M216 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 546.047 | 547.544 |
| Expanded Float case | 13.935 | 19.221 | 19.652 |
| Byte transport and replay | 27.553 | 29.063 | 29.069 |
| Other 94 CLI cases, summed | 484.633 | 480.834 | 482.133 |
| All 421 JVM cases, summed | 773.621 | 761.067 | 768.508 |
| All 171 typechecker cases, summed | 100.540 | 107.591 | 106.233 |

CLI check finished last. The compatible clean wrapper changed +1.498
seconds from M215. The M203 incremental wrapper remains context.
The matched comparison above covers the batch thresholds. Aggregated
case times measure work across overlapping forks.
[M216 evidence](milestone-216-native-float-aggregates.md#2026-11-26-frozen-completion)

## 2026-11-26 M217 matched timing comparison

The same three-case CLI command compares the frozen M217 candidate with
the matched batch start and the preceding milestone.

| Seconds | M203 | M216 | M217 |
| --- | ---: | ---: | ---: |
| Matched wrapper | 49.706 | 56.783 | 56.604 |
| Expanded Float case | 14.252 | 20.020 | 20.550 |
| Byte transport and replay | 25.624 | 26.718 | 26.131 |
| Boxed Float owner | 8.264 | 8.461 | 8.272 |

The Float case crossed the batch threshold at +6.298 seconds and
+44.2 percent. Its increase from M216 was 0.530 seconds. The required
fresh registered check for a damaged native extrema ledger takes median
0.201 seconds and verifies refusal independently of compilation and
the positive registered launch. The 0.329-second remainder is smaller
than the 0.699-second same-input Float spread and the 0.587-second
absolute Byte movement. The earlier measured work and all admission and
launcher checks remain exercised.
[M217 timing evidence](milestone-217-native-float-extrema.md#growth-reconciliation)

## 2026-11-26 M217 native Float extrema clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The final clean wrapper exited 0 in 545.1977317 seconds on Windows 11 Pro
build 26200 with a Ryzen 9 5950X, Temurin 25.0.4.1+1, Gradle 9.2.1 and
four workers. All 27 tasks executed. The 688 fresh tests passed
(96 CLI, 421 JVM and 171 typechecker), with no skips and unchanged
test identities. The expanded Float case retains the prior 167
lines and adds six native extrema lines. It includes separate Array
and List callers, both primitive representations, full traversal,
linked absence checks and registered native-ledger refusal.

| Seconds | M203 incremental | M216 clean | M217 clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 547.544 | 545.198 |
| Expanded Float case | 13.935 | 19.652 | 19.899 |
| Byte transport and replay | 27.553 | 29.069 | 29.338 |
| Other 94 CLI cases, summed | 484.633 | 482.133 | 479.383 |
| All 421 JVM cases, summed | 773.621 | 768.508 | 762.965 |
| All 171 typechecker cases, summed | 100.540 | 106.233 | 107.968 |

CLI check finished last. The compatible clean wrapper changed -2.346
seconds from M216. The M203 incremental wrapper remains context.
The matched comparison above covers the batch thresholds. Aggregated
case times measure work across overlapping forks.
[M217 evidence](milestone-217-native-float-extrema.md#2026-11-26-frozen-completion)

## 2026-11-26 M218a matched timing comparison

The same fresh three-case CLI command compares the frozen native
Float owner checkpoint with M203 and M217.

| Seconds | M203 | M217 | M218a |
| --- | ---: | ---: | ---: |
| Matched wrapper | 49.706 | 56.604 | 59.534 |
| Expanded Float case | 14.252 | 20.550 | 21.000 |
| Byte transport and replay | 25.624 | 26.131 | 28.088 |
| Boxed Float owner | 8.264 | 8.272 | 8.847 |

The Float case crosses the M203 threshold at +6.748 seconds and
+47.3 percent. The M217 increment is 0.450 seconds. The new fresh
complete-owner registration refusal costs median 0.205 seconds and
the independent strict original-source ABI oracle compilation costs
median 0.069 seconds. Those checks retain the separate positive and
negative launcher and compiler routes. The remaining 0.176-second
local difference is below both unchanged controls. The already
reviewed M217 cumulative work and separate checks remain exercised.
[M218a timing evidence](milestone-218a-complete-native-float-owner.md#matched-timing-and-growth-reconciliation)

## 2026-11-26 M218a complete native Float owner clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The final clean wrapper exited 0 in 558.0359583 seconds on Windows 11 Pro
build 26200 with a Ryzen 9 5950X, Temurin 25.0.4.1+1, Gradle 9.2.1 and
four workers. All 27 tasks executed. The 688 fresh tests passed
(96 CLI, 421 JVM and 171 typechecker), with no skips and unchanged
test identities. The expanded Float case retains the existing 173
lines and checks the original native owner metadata and methods,
its Fenix service additions, genuine holder forwarding and a
separate complete-owner ledger refusal.

| Seconds | M203 incremental | M217 clean | M218a clean |
| --- | ---: | ---: | ---: |
| Wrapper | 527.947 | 545.198 | 558.036 |
| Expanded Float case | 13.935 | 19.899 | 20.436 |
| Byte transport and replay | 27.553 | 29.338 | 29.574 |
| Other 94 CLI cases, summed | 484.633 | 479.383 | 490.850 |
| All 421 JVM cases, summed | 773.621 | 762.965 | 772.340 |
| All 171 typechecker cases, summed | 100.540 | 107.968 | 110.458 |

CLI check finished last. The compatible clean wrapper changed +12.838
seconds from M217. The M203 incremental wrapper remains context.
The matched comparison above covers the batch thresholds. Aggregated
case times measure work across overlapping forks.
[M218a evidence](milestone-218a-complete-native-float-owner.md#2026-11-26-frozen-completion)
## 2026-11-26 M218b first frozen clean worker overlap

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

On Windows 11 Pro 26200 with Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1, the frozen wrapper exited 0 in **678.5644219 seconds**.
All 688 tests passed (96 CLI, 421 JVM, 171 typechecker) without failures,
errors or skips. Test identities match M218a. The Float behavior case now
checks 197 application lines, exact Object boxes and named source and
library calls with exception identity. The freeze retained 868 paths
under SHA-256 `d206937e7c76e4b7c910631d4169c306f3aa2776765b8b7abaed8e0176b36fac`.
This invocation exceeded the 630-second completion limit. Its reports
are retained in `build/m218b/completion/`.

Against M218a (558.0359583 seconds), CLI JUnit started +113.334 seconds
later and execution time increased +7.165 seconds across the same 96
cases. The four worker slots initially ran typechecker and three JVM
forks. The CLI began after the typechecker finished. The prior invocation
overlapped the CLI, typechecker and two JVM forks from the start. The
CLI check finished last, followed by compiler staging.
[Milestone timing investigation](milestone-218b-checked-float-calls.md#2026-11-26-first-frozen-clean-and-worker-scheduling-investigation)


## 2026-11-26 M218b round-2 clean timing

The same clean offline command under JDK 25, Gradle 9.2.1 and four workers
executed all 27 tasks and all 688 tests in **648.7389483 seconds**.
The 96 CLI, 421 JVM and 171 typechecker tests passed with zero failures,
errors or skips. The maintained independent Float source library now
forwards Object through an initialized immutable local. Reports and
the 868-path SHA-256 manifest
`d7d1836f4e47805c619ffe0201242e0570683f9b737bf728066d916a441bf0f5`
are in `build/m218b/round-2/`.

CLI overlap was restored, but elapsed time exceeded the limit by
18.739 seconds. The 88.915-second increase in summed CLI test duration
covered 92 of 96 cases, with large companion movements in the JVM and
unchanged typechecker suites. CLI check and compiler staging finished
last. The exact warmed baseline control and affected-case comparisons
are retained in the milestone record.
[Milestone timing investigation](milestone-218b-checked-float-calls.md#2026-11-26-round-2-clean-and-broader-host-slowdown)


## 2026-11-26 M218b quiet canonical worker admission

The canonical clean command ran the same 27 tasks and 688 tests with
zero failures, errors or skips in **661.9231773 seconds**. It was the
same 868-path source, build and fixture candidate as round 2, with
SHA-256 `d7d1836f4e47805c619ffe0201242e0570683f9b737bf728066d916a441bf0f5`.
The quiet host removed the competing process workload. The CLI started
109.289 seconds later than M218a when the typechecker and three JVM
forks acquired the initial workers, while actual CLI test duration
decreased 5.399 seconds. The command exceeded the 630-second budget.
The quiet matched comparison and starting worker allocations are
retained in `build/m218b/matched-repeat/` and
`build/m218b/quiet-completion/`.
[Milestone investigation](milestone-218b-checked-float-calls.md#2026-11-26-quiet-host-canonical-run-and-worker-admission)


## 2026-11-26 M218b round 4 clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

On the quiet Windows 11 Pro build 26200, Ryzen 9 5950X and Temurin
25.0.4.1+1 host with Gradle 9.2.1 and four workers, the wrapper exited 0
in **552.6576025 seconds**. All 27 tasks executed and all 688 tests
passed (96 CLI, 421 JVM and 171 typechecker), without failures, errors
or skips. Identities match M218a, and all 868 source, build and fixture
paths retain SHA-256
`1a1ee46cc7d03198bab7f05b907e210d6d713684214f172b6a61f49ba06d8a25`.
The integrated Float case preserves its 173-line prefix and executes
24 new observations, including named calls, nested static aliases and
an Object value transported through a separately compiled source library.

A test compile ordering rule moved CLI JUnit from +126.239 seconds in the
preceding quiet clean to +16.802. Actual CLI test duration stayed near
535.5 seconds on both runs. The initial execution accommodated CLI, two
JVM forks and the typechecker, with the third JVM fork joining after the
checker. The per-task and global worker limits are the same. The CLI
check and staging finished last. Full reports, worker samples and
staged archive digests are in `build/m218b/round-4/`.

The quiet matched Float case measured 21.184 compared with 21.000
seconds in M218a and 14.252 in M203. Earlier accepted work through M218a
accounts for 6.748 seconds of the 6.932-second cumulative increase.
The isolated expanded application and consumer compilation account for
about 0.076 seconds locally. The same frozen candidate had measured
22.161 seconds in the first paired case, with similar movement in Byte
and boxed Float after the unrelated load cleared. Launch and same-input
compile controls stayed near flat. Both matched runs preserve the CLI-only
task graph and artifacts.
[Milestone timing and coverage](milestone-218b-checked-float-calls.md#2026-11-26-round-4-canonical-completion)


## 2026-11-26 M218c initial frozen clean

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Under Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1,
Gradle 9.2.1 and four workers, the wrapper exited 0 in
**542.5722066 seconds**. All 27 tasks and all 688 fresh tests executed.
The 96 CLI, 421 JVM and 171 typechecker tests passed without failures,
errors or skips, and identities match M218b. Reports and the
871-path freeze with SHA-256
`51a9131e3bcf2ab53b0e29856cca0cb2b663287c259a720f933dcf31229b4f91`
are in `build/m218c/completion/`.

The integrated Float case retains the 197-line prefix and expands to
246 lines, adding standalone producer and cursor ownership, lazy listed
streams, signed zero, native abrupt traversal, closed absence widening
and older private producer controls. The CLI check and compiler staging
finished last. The comparable clean wrapper is 10.085 seconds faster
than M218b.
[Milestone evidence](milestone-218c-standalone-float-streams.md#2026-11-26-initial-frozen-clean)


## 2026-11-26 M218c round 2 clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The full wrapper used Windows 11 Pro 26200, Ryzen 9 5950X, Temurin
25.0.4.1+1 and Gradle 9.2.1 with four workers. It exited 0 in
**545.2237097 seconds**. All 27 tasks executed and all 688 fresh tests
passed (96 CLI, 421 JVM and 171 typechecker) without errors, failures
or skips. Identities match M218b. All 871 inputs retained SHA-256
`8ca138b606e22f60bf06dce942fcb3b1480905b2e905f0246ef5e57a99366a61`.

The maintained Float case now includes a prior private cursor helper
and two legacy producers sharing that cursor alongside separate public
producers. The 197 prior output lines remain the prefix of 248
observations under ordinary and registered launches. The clean wrapper
improved 7.434 seconds over M218b, Float improved 0.049 and Byte
improved 0.839. The CLI check and staging finished last.
[Milestone evidence](milestone-218c-standalone-float-streams.md#2026-11-26-round-2-canonical-completion)


## 2026-11-26 M218c round 3 clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The timed wrapper exited 0 in **545.2334521 seconds** with all 27
steps freshly executed on Windows 11 Pro 26200, Ryzen 9 5950X and
Temurin 25.0.4.1+1, using Gradle 9.2.1 with four workers. All 688
tests passed (96 CLI, 421 JVM and 171 typechecker) without failures,
errors or skips. Suite identities match M218b. All 871 frozen source,
build and fixture paths retained SHA-256
`91f73e4a532e1cbe8ced65ff8cfc7a104f5aec3fdfedfca35ed1a7c32ff8b420`.

The maintained Float observations retain the 197-line prefix and total
251 in both launchers. The case includes a legacy captured cursor and
standalone iterator parameter alongside a separate public native
aggregate, with identity-preserving Array and List widening. The clean
wrapper took 7.424 seconds less than M218b. The CLI worker opened at
+16.040 seconds alongside the checker and two JVM workers. The CLI
check and compiler staging finished last. There were no comparable
clean growth flags. Full reports and the comparison are in
`build/m218c/round-3/`.
[Milestone evidence](milestone-218c-standalone-float-streams.md#2026-11-26-round-3-canonical-completion)


## 2026-11-26 M218c round 4 clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The timed wrapper exited 0 in **544.2722838 seconds** with all 27
steps freshly executed on Windows 11 Pro 26200, Ryzen 9 5950X and
Temurin 25.0.4.1+1, using Gradle 9.2.1 with four workers. All 688
tests passed (96 CLI, 421 JVM and 171 typechecker) without failures,
errors or skips. Suite identities match M218b. All 871 frozen source,
build and fixture paths retained SHA-256
`29070c0fd9c2b3e84771b45e46041b28885c10dc5ff1ddf2ad1e544cb8fc7e13`.

The maintained Float observations retain the 197-line prefix and total
256 in both launchers. Existing named listings and absence widening retain
their private carriers when used through private arguments and returns.
The separately measured native helper and Array/List paths retain public
stream linkage. The clean wrapper improved 8.385 seconds over M218b.
The CLI worker started at +14.957 seconds alongside the checker and two
JVM workers. The CLI check and compiler staging finished last. No
comparable clean timing crossed the growth criteria. Reports and the
comparison are in `build/m218c/round-4/`.
[Milestone evidence](milestone-218c-standalone-float-streams.md#2026-11-26-round-4-canonical-completion)


The matched Float case took 21.060 seconds versus 21.184 at M218b and
14.252 at M203. The cumulative comparison still crosses the review
threshold. Earlier accepted coverage accounts for 6.932 seconds, while
the current cumulative delta is 6.808 seconds. Same-input staged compile
medians moved by about 0.02 seconds, and the new fixture and three
existing launches added hundredths of a second. The staged replay
preserves the prior Program and separate source-library classes, both
runtime archives and both launchers' prior output. The three-test wrapper
improved 0.442 seconds. The matched and phase logs are linked in the
[milestone reconciliation](milestone-218c-standalone-float-streams.md#2026-11-26-round-4-matched-growth-reconciliation).


## 2026-11-26 M218d clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The timed wrapper exited 0 in **542.264635 seconds** with all 27 tasks
freshly executed on Windows 11 Pro 26200, Ryzen 9 5950X and Temurin
25.0.4.1+1, using Gradle 9.2.1 with four workers. All 688 tests passed
(96 CLI, 421 JVM and 171 typechecker) without failures, errors or skips.
Suite identities match M218c. All 874 frozen source, build and fixture
paths retained SHA-256
`7d207be4a8c1d678a6eb006b6448f5dcb84be9fb32515e1dc5bae85a68c29a9f`.

The maintained Float observations retain the 256-line prefix and total
295 in both launchers. The case now inspects the actual JVM owners and
descriptors used by required constructor, static and instance callable
values. The clean wrapper improved 2.008 seconds over M218c. The CLI
worker started at +16.413 seconds alongside the checker and two JVM
workers. The CLI check and staging finished last. The comparable clean
wrapper and individual cases stayed within the growth criteria. Reports
and the comparison are in `build/m218d/completion/`.
[Milestone evidence](milestone-218d-checked-float-callable-references.md#2026-11-26-canonical-completion)


## 2026-11-26 M218d round 2 clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The timed wrapper exited 0 in **541.7784689 seconds** with all 27 tasks
freshly executed on Windows 11 Pro 26200, Ryzen 9 5950X and Temurin
25.0.4.1+1, using Gradle 9.2.1 with four workers. All 688 tests passed
(96 CLI, 421 JVM and 171 typechecker) without failures, errors or skips.
Suite identities match M218c. All 874 frozen source, build and fixture
paths retained SHA-256
`596d95562857ebe92ea0ae4a90cb52e8d4915967b9510706a0d27599477f23e3`.

The maintained fixture now includes unbound methods and properties on a
checked transparent Float class alias. Both verified launchers preserve
the 256-line prefix and match all 299 observations. The clean wrapper
improved 2.494 seconds over M218c. The CLI worker began at +15.913 seconds
alongside the checker and two JVM workers. The CLI check and compiler
staging finished last. No comparable clean timing crossed the growth
criteria. Full reports and case comparison are in `build/m218d/round-2/`.
[Milestone evidence](milestone-218d-checked-float-callable-references.md#2026-11-26-round-2-canonical-completion)


The exact matched Float timings were 21.441 and 21.024 seconds versus
21.060 in M218c and 14.252 in M203. Both comparisons cross the cumulative
growth criterion. Earlier accepted coverage accounts for +6.808 seconds.
The new callable witness adds about 0.13 seconds of measured expanded
compile, package, class verification and launch work, close to the clean
case increase of 0.123 seconds. A matched rerun of the same candidate
varied by 0.417 seconds. Warmed old-input compiles emitted identical classes
and became slightly faster. The full reports and phase controls are linked
in the [milestone reconciliation](milestone-218d-checked-float-callable-references.md#2026-11-26-round-2-matched-growth-reconciliation).


## 2026-11-26 M218e round 2 clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The timed wrapper exited 0 in **536.4417862 seconds** with all 27 tasks
freshly executed on Windows 11 Pro 26200, Ryzen 9 5950X and Temurin
25.0.4.1+1, using Gradle 9.2.1 with four workers. All 688 tests passed
(96 CLI, 421 JVM and 171 typechecker) without failures, errors or skips.
Suite identities match M218d. All 876 frozen source, build and fixture
paths retained SHA-256
`1d6412b70e410d01b6eaddd1844bf98ae123fb4cd9ebd97d1aa995ebfdf35534`.

The maintained CLI fixture now includes both formatters and their checked
callable arities. Both launchers preserve the 299-line prefix and match all
333 observations. The JVM case keeps its identity and checks the newly
admitted ordinary range and both of its fixed views. The clean wrapper
improved 5.337 seconds over M218d. The CLI worker began at +14.187 seconds
alongside the checker and two JVM workers. The CLI check and compiler
staging finished last. No comparable clean timing crossed the growth
criteria. Full reports and case comparison are in `build/m218e/round-2/`.
[Milestone evidence](milestone-218e-formatter-callable-arities.md#2026-11-26-round-2-canonical-completion)


The exact matched Float case took 21.149 seconds versus 21.024 in the
M218d repeat and 14.252 in M203. The cumulative +6.897 seconds remain
within the prior accepted +6.772 to +7.189 range. The staged expanded
compile and closure verification account for the local +0.125 seconds
along with the unchanged launch and publishing topology. In the clean
suite the updated JVM case moved from 5.406 to 5.739 seconds as it gained
one successful ordinary defaulted compiler invocation and launch while
retaining five refusals. [Growth reconciliation](milestone-218e-formatter-callable-arities.md#2026-11-26-matched-growth-reconciliation)

## 2026-11-26 M218f clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The timed wrapper exited 0 in **541.3837298 seconds** with all 27 tasks
freshly executed on Windows 11 Pro 26200, Ryzen 9 5950X and Temurin
25.0.4.1+1, using Gradle 9.2.1 with four workers. All 688 tests passed
(96 CLI, 421 JVM and 171 typechecker) without failures, errors or skips.
Suite identities match M218e. All 879 frozen source, build and fixture
paths retained SHA-256
`54a1961ce14602a3b67e3b7bae255b4831b9dae39622fa81cd1802ab1e1ccf39`.

The maintained Float case now includes checked constrained absence
forwarding and polymorphic local extrema. Both launchers preserve the
333-line prefix and match all 357 observations. The clean wrapper
was 4.942 seconds slower than M218e. The CLI worker began at +15.249 seconds
alongside the checker and two JVM workers. The CLI check and compiler
staging finished last. No comparable clean timing crossed the growth
criteria. Full reports and case comparison are in `build/m218f/completion/`.
[Milestone evidence](milestone-218f-reified-float-absence.md#2026-11-26-canonical-completion)

The matched Float case took 21.527 and 21.182 seconds on identical
M218f inputs, against 21.149 in M218e and 14.252 in M203. The existing
batch growth and the small local increase were checked with staged compiler,
cold and warmed compile, classfile inspection, packaging and launch
comparisons. The clean local increase was 0.080 seconds.
[Timing reconciliation](milestone-218f-reified-float-absence.md#2026-11-26-matched-runtime-growth)


## 2026-11-26 M219 fresh incremental validation

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The exact wrapper exited 0 in **527.1085555 seconds**. All 688 tests ran
freshly and passed with no failures, errors or skips. Test identities
are unchanged. This includes 96 CLI, 421 JVM and 171 typechecker tests.
The host was Windows 11 Pro 26200 with Ryzen 9 5950X, Temurin 25.0.4.1+1,
Gradle 9.2.1 and four workers. All 881 frozen inputs retained SHA-256
`a99dabff33ea58be6ffc6ea67137841f83c0442c3c8e6aebf5d0c1f75924b5d5`.
The five reviewed document hashes also match.

The first CLI case began at +1.626 seconds, with the checker
starting at +1.655 and the first JVM suite at
+1.640. The CLI suite finished last. The equivalent M203
incremental wrapper used 527.9467171 seconds (-0.838
seconds change). The wrapper did not cross the growth threshold. M218f used the clean completion command,
so its wrapper is not a direct incremental baseline.

The maintained Float case verifies the complete 377-line witness in both JAR modes. The separate source-only replay verifies all 16 relocated launches.
[Milestone evidence](milestone-219-complete-float-witness-replay.md#2026-11-26-fresh-incremental-validation)

The matched Float case took 23.250 and 22.455 seconds, against 21.182
in M218f and 14.252 in M203. The local measured cost is 1.068 seconds
for the complete-runtime scalar compile, expanded combined compile,
Javac adapter, packaging and positive launches. That accounts for the
1.082-second full-suite local difference. The repeated matched residual
tracks unchanged peer and same-candidate variation. The previous batch
attribution remains applicable.
[Timing reconciliation](milestone-219-complete-float-witness-replay.md#2026-11-26-matched-runtime-growth)

## 2026-11-26 M220 fresh incremental validation

The prescribed fresh offline incremental wrapper exited 0 in
**558.7978574 seconds** on Windows 11 Pro 26200 with Ryzen 9 5950X,
Temurin 25.0.4.1+1, Gradle 9.2.1, and four workers. All 691 tests
passed, including 96 CLI, 421 JVM and 174 typechecker tests, with no
failures, errors or skips. Coverage adds the descriptor-aware JVM
source set, source/counterpart pin rejection, and ordinary application
isolation. The 934 frozen inputs matched SHA-256
`4f98e3a5929b4a7f0ac4be8a26a0e2a74aecc892354278cf036c22a6fddf7fe5`.
The exact command and XML report paths are in the
[M220 validation record](milestone-220-descriptor-aware-jvm-frontend.md#2026-11-26-fresh-incremental-validation).

CLI finished last. The wrapper grew by 31.6893019 seconds against
M219, the batch-start and preceding comparable baseline. All 96
existing CLI case identities match and their summed wall times grew
29.005 seconds. Existing cases and the three added checker cases
stayed below their individual timing thresholds. The wrapper
threshold triggered the staged compiler timing investigation.
[M220 comparison](milestone-220-descriptor-aware-jvm-frontend.md#2026-11-26-runtime-growth-review)

With fixed CLI/JVM/model/ANTLR artifacts, the isolated matched CLI suite
substituted only the staged typechecker JAR. All runs passed. M219 took
61.213 and 59.754 seconds compared with 60.078 and 59.878 for M220.
The Float producer/consumer case took 24.081 and 22.898 seconds on
M219 versus 23.044 and 22.907 on M220. The Byte and boxed Float controls
stayed within 0.038 and 0.110 seconds across all runs. The reversal and
unchanged controls account for the runtime signal as run-to-run variation
and incremental setup. [Matched evidence](milestone-220-descriptor-aware-jvm-frontend.md#matched-staged-compiler-measurements)

## 2026-11-26 M220 round-2 fresh incremental validation

All 691 tests ran freshly and passed in **548.241359 seconds** with
the prescribed incremental wrapper, on the same Windows/JDK/Gradle
configuration as the M220 first round. There were 96 CLI, 421 JVM and
174 checker tests without failures, errors or skips. Coverage adds
paired native header signature and replaced initializer regressions
to the whole-source test. All 934 inputs retained manifest SHA-256
`a5ae502b49cb6624d0ecffa6cb35bf6a751758493ba7add93145fdec35a66a9e`.
The command, XML report paths and input delta are in the
[round-2 validation record](milestone-220-descriptor-aware-jvm-frontend.md#2026-11-26-round-2-fresh-incremental-validation).

CLI finished last. Round 2 was 10.556 seconds faster than round 1
and 21.133 seconds slower than M219. No individual test breached the
growth thresholds. The expanded whole-source test took 2.196 seconds
versus 2.221 in round 1. The batch baseline difference prompted
a confirmation against the exact round-2 staged compiler.

The exact round-2 staged compiler took 59.690 seconds versus 60.798
for M219 with fixed companion artifacts and the same three CLI cases.
All six executions passed. The complete Float case took 23.075 versus
24.109 seconds, while the Byte and boxed controls differed by 0.026
and −0.048 seconds. The full run reproduced the prior broad spread
across unchanged cases, including cases that began after the checker
had completed. The staged substitution again did not reproduce the
full-suite slowdown. [Round-2 timing confirmation](milestone-220-descriptor-aware-jvm-frontend.md#round-2-timing-confirmation)

## 2026-11-26 M221 fresh incremental validation

The prescribed fresh offline wrapper exited 0 in **544.6511516
seconds** on Windows 11 Pro 26200 with Ryzen 9 5950X, Temurin
25.0.4.1+1, Gradle 9.2.1 and four workers. All 691 tests ran freshly
and passed without failures, errors or skips. Test identities match
M220, including 96 CLI, 421 JVM and 174 checker cases. The expanded
acceptance covers three whole original units, JDK generic constructors
and members, inherited owner identity, type argument substitution and
located type and constructor rejections. All 935 frozen inputs matched
SHA-256 `ae80aef812ae7b460e55fea1125bbc0fd75c4fe0032a36078a6a264fcbb57132`.
[Command, coverage and reports](milestone-221-generic-java-platform-types.md#2026-11-26-fresh-incremental-validation)

CLI finished last. The wrapper was 3.590 seconds faster than M220 and
17.543 seconds slower than M219. The whole-source case took 2.061
seconds against 2.196 in M220, and no individual case crossed the
growth thresholds. The batch baseline comparison prompted matched
staged compiler measurements.

The matched compiler runs took 60.341 seconds for M219, 58.718
for M221 and 58.636 for M220. Only the staged typechecker JAR
varied. All nine CLI case executions passed, with the same real
subprocess and packaged program checks. Complete Float replay was
22.558 seconds in M221 versus 22.486 in M220 and 23.693 in M219.
Most unchanged full-suite CLI cases were slower than in M219,
including 42 of 58 cases after the checker completed. The matched
results and downstream recompile and staging account for the
batch timing signal. [Matched measurements](milestone-221-generic-java-platform-types.md#matched-staged-compiler-measurements)

## 2026-11-26 M222 fresh incremental validation

The prescribed fresh offline wrapper exited 0 in **532.674771 seconds**
on Windows 11 Pro 26200 with Temurin 25.0.4.1+1, Gradle 9.2.1 and
four workers. All 691 tests ran freshly (96 CLI, 421 JVM, 174 checker)
and passed without failures, errors or skips. M221 test identities
were retained. Coverage expanded to the complete original source set,
Java overloads, conversions, exception types and application isolation.
All 935 frozen inputs matched
`e6a598f58c7e253e7288f2d6fb21a8cc348a76d4f63f323730ae8e6aa819d1fc`.

The wrapper was 11.976 seconds faster than M221 and 5.566 seconds
slower than the M219 batch baseline. No wrapper or case triggered the
growth thresholds against M219, M220 or M221. The expanded whole-source
case took 3.862 seconds versus 2.061 at M221. The historical M203
cumulative Float case measured 22.399 seconds versus 22.041 at M219
after the previously reviewed witness expansion.
[Command and reports](milestone-222-complete-jvm-library-frontend.md#2026-11-26-fresh-incremental-validation)

## 2026-11-26 M223 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **568.3972248 seconds** on Windows 11 Pro 26200
with a Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 tasks
ran freshly. All 692 tests passed (97 CLI, 421 JVM and 174 checker)
with zero failures, errors or skips. The CLI suite and compiler
staging finished last. One new case covers early pin rejection and
destination preservation. Existing acceptance now follows the selected
trees into the staged leaves JAR, checks the report and exercises the
separately compiled Ceylon and Java callers. All 936 frozen inputs match
SHA-256 `5f78995f6ac1aa22ef168c6af965e5495772487aeb9e50eab2c1f1911400beff`.
The before and after manifests, complete XML and timed logs are in
`build/m223/completion/`. [Command and coverage](milestone-223-selected-jvm-leaves.md#2026-11-26-fresh-clean-validation)

The clean wrapper was 27.013 seconds (4.99%) slower than M218f,
triggering the growth investigation. The 94 unchanged CLI tests added
18.092 seconds, startup added 1.182, and the expanded M219 Float replay
added 3.771 across the intervening work. The M223 leaf witness added
2.745 seconds and the new refusal took 1.238. No individual case
crossed the threshold. The batch-start M222 comparison uses individual
case timings because its wrapper was incremental. Matched artifact
builds measure 1.234–1.719 seconds for the required selection and
reporting work. The focused controls isolate the remaining clean-run
increase to variation in unchanged work. [Runtime growth investigation](milestone-223-selected-jvm-leaves.md#2026-11-26-runtime-growth-investigation)

## 2026-11-26 M224 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **560.9331601 seconds** with 28 freshly
executed tasks on Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1
and Gradle 9.2.1. All 693 tests passed (98 CLI, 421 JVM and 174 checker)
with zero failures, errors or skips. CLI tests, check and compiler
staging finished last. The new test covers the selected Contextual
runtime, relocated Java consumer, report-to-artifact reconciliation
and changed-pin refusal. All 939 frozen inputs matched SHA-256
`12f25a8a534277d0ecde1686d968fa477f6cee619233accfc86fcf8ac6e13fe0`.
[Command and evidence](milestone-224-selected-contextual.md#2026-11-26-fresh-clean-validation)

The clean wrapper used 7.464 fewer seconds than M223. The new
Contextual case took 6.522 seconds against a 10.189-second median for
separate runtime build and linkage cases. No individual case or
matched wrapper comparison crossed a growth threshold. M222 used
an incremental command, so the batch comparison used case timings.
[Runtime growth review](milestone-224-selected-contextual.md#2026-11-26-runtime-growth-review)

## 2026-11-26 M225 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **589.1847235 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 tasks
executed freshly. All 694 tests passed (99 CLI, 421 JVM and 174 checker)
with zero failures, errors or skips. CLI tests, check and compiler
staging finished last. The new test covers native String dispatch to
the checked Category companion and back through its formal slot,
separate relocated consumers, entry fingerprint and pin refusal.
All 942 frozen inputs matched SHA-256
`4682aa3d9d1078793b8621edd388e40e396338ebd5ae616f9d95753a11bcdea0`.
[Command and evidence](milestone-225-selected-string-contains-every.md#2026-11-26-fresh-clean-validation)

The wrapper increased 28.252 seconds from M224 and 20.787 from M223,
triggering investigation. The new case used 12.068 seconds against a
peer median of 8.384. Shared CLI cases added 14.692 seconds against
M224 and 1.923 against M223. The Contextual and String/Category cases
added 18.718 seconds of new execution coverage since M223. Neither
individual case growth nor the matched forward and reverse controls
showed a consistent regression. A phase probe measured 5.992 seconds
for verified export and publication and 3.626 seconds for separate
compilation and relocated execution of both callers.
[Runtime growth investigation](milestone-225-selected-string-contains-every.md#2026-11-26-runtime-growth-investigation)

## 2026-11-26 M226 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **578.4476243 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28
tasks executed freshly. All 694 tests passed (99 CLI, 421 JVM and 174
checker) with zero failures, errors or skips. CLI tests, check and
compiler staging finished last. The existing String and Category
linkage case now covers both checked defaults, independent early
success and early failure, and each native bridge and callback. All
942 frozen inputs match SHA-256
`a62535fdff8d54ef42e52dc8f982d494d1f5fd2d2f7ca4e4128461bf2fc4048b`.
[Command and evidence](milestone-226-selected-string-contains-any.md#2026-11-26-fresh-clean-validation)

The wrapper took 10.737 fewer seconds than M225, the preceding and
batch-start baseline. The expanded case took 12.672 seconds compared
with 12.068 seconds. The 98 unchanged CLI cases took 10.303 fewer
JUnit seconds. No growth threshold was reached.
[Runtime growth review](milestone-226-selected-string-contains-any.md#2026-11-26-runtime-growth-review)

## 2026-11-26 M227 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **567.1192077 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28
tasks executed freshly. All 694 tests passed (99 CLI, 421 JVM and 174
checker) with zero failures, errors or skips. CLI tests, check and
compiler staging finished last. The existing selected linkage case
adds native nullable Array storage and live List tail coverage through
a separate JVM observer compiled against the published runtime and
relocated alongside the JAR. All 944 frozen inputs match SHA-256
`da8096ac1a6e0faad6d4ed458cc1227a4b1eba9a08c8d06732dffadf6f860151`.
JUnit XML, logs and manifests are under `build/m227/completion/`.
[Command and evidence](milestone-227-selected-nullable-array.md#2026-11-26-fresh-clean-validation)

The wrapper took 11.328 fewer seconds than M226 and 22.066 fewer
seconds than batch-start M225. The expanded case took 12.661 seconds
versus 12.672 and 12.068, respectively. The 98 unchanged CLI cases
took 12.025 fewer JUnit seconds than M226 and 22.328 fewer than M225.
No growth threshold was reached.
[Runtime growth review](milestone-227-selected-nullable-array.md#2026-11-26-runtime-growth-review)

## 2026-11-26 M228 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **568.4961962 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28
actionable tasks executed. All 694 tests passed freshly (99 CLI,
421 JVM and 174 checker) with zero failures, errors or skips. CLI
tests, check and compiler staging finished last. The expanded
selected linkage case covers native snapshot isolation, checked
ArraySequence and its nested views, and bounded take/skip traversal
through a separately compiled and relocated observer.

All 946 frozen inputs match SHA-256
`afa459ebfbe76a089cc988cbd0b2a875f838b6f52577976f0d99194930cb569a`.
JUnit XML, manifests and logs are in `build/m228/completion/`. The
earlier draft passed in 565.4758366 seconds. The final run includes a
source selection report attribution correction and its added
assertions.
[Command and evidence](milestone-228-selected-array-sequence.md#2026-11-26-fresh-clean-validation)

The wrapper took 1.377 seconds longer than M227 and 20.689 seconds
less than batch-start M225. The expanded case took 12.781 seconds
versus 12.661 and 12.068, respectively. The 98 unchanged CLI cases
took 0.781 more JUnit seconds than M227 and 21.547 fewer than M225.
No wrapper or case reached an investigation threshold.
[Runtime growth review](milestone-228-selected-array-sequence.md#2026-11-26-runtime-growth-review)

## 2026-11-26 M228 round 2 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **568.860014 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests passed freshly (99 CLI, 421 JVM and
174 checker) with zero failures, errors or skips. CLI tests, check and
compiler staging finished last. The expanded selected linkage case
now verifies that published Iterable and Sequence bindings and the
reviewed omission ledger agree with the built JAR.

All 946 frozen inputs match SHA-256
`a4eb17f9ecfd74eead6bcb3d252eebe90fa9fd8ae573b5f831474b33677a6f91`.
JUnit XML, manifests and logs are in `build/m228/round-2-completion/`.
[Command and evidence](milestone-228-selected-array-sequence.md#round-2-fresh-clean-validation)

The wrapper took 0.364 seconds longer than round 1, 1.741 seconds
longer than M227 and 20.325 fewer seconds than batch-start M225.
The expanded case took 12.885 seconds versus 12.781, 12.661 and
12.068, respectively. The 98 unchanged CLI cases used 0.569 more
JUnit seconds than round 1. No wrapper or case reached an
investigation threshold.
[Runtime growth review](milestone-228-selected-array-sequence.md#round-2-runtime-growth-review)

## 2026-11-26 M229 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **569.1917819 seconds** on Windows 11 Pro
26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All
28 actionable tasks executed. All 694 tests passed freshly
(99 CLI, 421 JVM and 174 checker) with zero failures, errors or
skips. CLI tests, CLI check and compiler staging finished last.
The expanded selected linkage test compiles the separate Ceylon
producer, verifies its call through the published JVM binding, and
uses the existing relocated JVM launch.

All 947 frozen inputs match SHA-256
`b063a22453c3227231bbf12238cdb33022569582769a88585f6c0365ce33d35e`.
JUnit XML, manifests and logs are under `build/m229/completion/`.
[Command and evidence](milestone-229-selected-iterable-sequence.md#2026-11-26-fresh-clean-validation)

The wrapper took 0.332 seconds longer than M228 round 2 and 19.993
seconds less than M225 at batch start. The expanded case took
13.821 seconds versus 12.885 and 12.068, respectively. The 98
unchanged CLI cases took 0.209 fewer JUnit seconds than M228
round 2. Neither the wrapper nor any case reached an investigation
threshold.
[Runtime growth review](milestone-229-selected-iterable-sequence.md#2026-11-26-runtime-growth-review)

## 2026-11-27 M230 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **575.6487828 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed and all 694 tests ran freshly with zero failures, errors
or skips. CLI ran 99, JVM ran 421 and the checker ran 174.
`build/m230/completion/` contains the wrapper log, task timeline, frozen
input manifests and preserved JUnit XML. SHA-256
`4ba0aee7f756a7852badc4ef7f70611372934fd75cdb80415de5d93c1e1faa23`
identifies the 948 matching inputs against base `8194e74`.

The existing selected linkage test now compiles and runs an inherited
`Iterable.collect<Integer?>` caller and verifies the runtime composition,
descriptor transport, eager traversal, canonical Empty, backing storage,
exception prefix and admission diagnostics. All case identifiers match
M229. CLI remained the last test task. The wrapper grew 6.457 seconds
(+1.13%) against M229, which is also the batch baseline. The expanded case
grew 1.786 JUnit seconds, from 13.821 to 15.607, and no threshold triggered.
[Validation and timing](milestone-230-selected-iterable-collect.md#2026-11-27-fresh-clean-validation) ·
[M229 baseline](#2026-11-26-m229-fresh-clean-validation)

## 2026-11-27 M231 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **567.3882984 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. The 694 fresh tests comprised 99 CLI, 421 JVM and 174
checker tests with zero failures, errors or skips and unchanged case IDs.
Manifests, XML, wrapper log and task timeline are in
`build/m231/completion/`. SHA-256
`a9cda223a90e41fc431e8fda8cfb310638254b7474a1a37274c1dad7de85f082`
identifies the 951 matching inputs on base `1b578f5`.

The existing selected linkage case now verifies virtual slice calls on the
checked ArraySequence, the native copy branches, backing storage and
descriptor identity, and rejection without a receiver proof. CLI remained
the last test task. The wrapper ran 8.260 seconds faster than M230 and
1.803 faster than batch-start M229. The expanded case took 15.025 JUnit
seconds versus M230's 15.607 and M229's 13.821. No growth threshold was met.
[Validation and timing](milestone-231-selected-array-sequence-slices.md#2026-11-27-fresh-clean-validation) ·
[M230 baseline](#2026-11-27-m230-fresh-clean-validation) ·
[M229 baseline](#2026-11-26-m229-fresh-clean-validation)

## 2026-11-27 M232 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **569.4792707 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests ran freshly with zero failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker identifiers match M231 and
M229. Manifests, reports, wrapper log and task timeline are in
`build/m232/completion/`. SHA-256
`820e8c5f97b5313254d6480fa9ecbd62dc74a28b9853f43e6a39301a08a30b39`
identifies the 955 matching inputs on base `b8a15e0`.

The selected linkage case now exercises the guarded Ceylon span path,
the actual root and view implementations, an independent witness for
the inherited Sequence span default, and archive/admission rejections.
CLI finished last. The wrapper grew 2.091 seconds over M231 and 0.287
over batch-start M229. The expanded case took 15.381 JUnit seconds versus
15.025 and 13.821. No growth threshold was met.
[Validation and timing](milestone-232-selected-sequence-view-spans.md#2026-11-27-fresh-clean-validation) ·
[M231 baseline](#2026-11-27-m231-fresh-clean-validation) ·
[M229 baseline](#2026-11-26-m229-fresh-clean-validation)

## 2026-11-27 M233 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **573.2033036 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable tasks
executed. All 694 tests ran freshly with zero failures, errors or skips.
The 99 CLI, 421 JVM and 174 checker identifiers match M232 and M229.
Manifests, reports, wrapper log and task timeline are in
`build/m233/completion/`. SHA-256
`0040af8cd0083efc65711c127e6d908f4dfc549ac24bd7b460422d0b866036fc`
identifies the 958 matching inputs on base `5411958`.

The selected linkage case now exercises the six operatingSystem getters,
canonical initialization, real and changed properties, source assertions
and the process property bridge. CLI finished last. The wrapper took
3.724 seconds longer than M232 and 4.012 longer than batch-start M229.
The expanded case took 15.894 JUnit seconds versus 15.381 and 13.821.
No growth threshold was met.
[Validation and timing](milestone-233-selected-operating-system.md#2026-11-27-fresh-clean-validation) ·
[M232 baseline](#2026-11-27-m232-fresh-clean-validation) ·
[M229 baseline](#2026-11-26-m229-fresh-clean-validation)

## 2026-11-27 M234 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **578.0286513 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests ran freshly with zero failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker identifiers match M233 and
M229. Manifests, reports, wrapper log and task timeline are in
`build/m234/completion/`. SHA-256
`7f032c80546c95bd461acbee95c9392b5cc287562a6df66c348c90427974c30a`
identifies the 963 matching inputs on base `5cb62dd`.

The selected linkage case now checks the eight regenerated wrapper
owners, verifies their primitive ABI and exercises original copy and
clone in a relocated consumer. The native-input case checks corrupt
template and filter rejection before publication. CLI finished last.
The wrapper took 4.825 seconds longer than M233 and 8.837 seconds longer
than batch-start M229. The expanded case took 16.109 JUnit seconds
versus 15.894 and 13.821. No growth threshold was met.
[Validation and timing](milestone-234-selected-primitive-array-wrappers.md#2026-11-27-fresh-clean-validation) ·
[M233 baseline](#2026-11-27-m233-fresh-clean-validation) ·
[M229 baseline](#2026-11-26-m229-fresh-clean-validation)

## 2026-11-27 M235 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **573.0222885 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests ran freshly with zero failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker identifiers match M234 and
M229. Manifests, reports, wrapper log and task timeline are in
`build/m235/completion/`. SHA-256
`243361dc72346923be5117589a7e6a85490e9ad8e7de0050f7c9b2e8ff485670`
identifies the 966 matching inputs on base `4a87df1`.

The selected linkage case exercises the package-local Java-backed
serialization helpers through a separately packaged, strictly relocated
observer. CLI finished last. The wrapper took
5.006 seconds faster than M234 and 3.831 seconds longer
than batch-start M229. The expanded case took 17.345 JUnit seconds
versus 16.109 and 13.821. No growth threshold was met.
[Validation and timing](milestone-235-selected-serialization-helpers.md#2026-11-27-fresh-clean-validation) ·
[M234 baseline](#2026-11-27-m234-fresh-clean-validation) ·
[M229 baseline](#2026-11-26-m229-fresh-clean-validation)

## 2026-11-27 M236.1 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **579.1646986 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests ran freshly with zero failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker identifiers match M235 and
M229. Manifests, reports, wrapper log and task timeline are in
`build/m236/completion/`. SHA-256
`fb4dca52e4b6d634b516e3ebdad3dd42045f000fc2877219ab732704a2eeb30f`
identifies the 969 matching inputs on base `cee3d99`.

The selected linkage case exercises the checked throw, native delegate
and three Variance cases in the existing relocated observer JVM. The
JVM rejection case checks owner path collision. CLI finished last.
The wrapper took 6.142 seconds longer than M235 and
9.973 seconds longer than batch-start M229.
The expanded linkage took 17.743 JUnit seconds versus 17.345
and 13.821. No growth threshold was met.
[Validation and timing](milestone-236-1-checked-emission-foundation.md#2026-11-27-fresh-clean-validation) ·
[M235 baseline](#2026-11-27-m235-fresh-clean-validation) ·
[M229 baseline](#2026-11-26-m229-fresh-clean-validation)

## 2026-11-27 M236.1 round 2 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **570.8494264 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests ran freshly with zero failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker identifiers match M235 and
M229. Manifests, reports, wrapper log and task timeline are in
`build/m236/round-2/completion/`. SHA-256
`424996756b5a6bb1a5686a8f89004b9a4ba914c077b05828ce73aecdae492512`
identifies the 969 matching inputs on base `cee3d99`.

The selected linkage case exercises the checked throw, native delegate
and three Variance cases in the existing relocated observer JVM. The
JVM rejection case checks owner path collision. CLI finished last.
The wrapper took 2.173 seconds faster than M235 and
1.658 seconds longer than batch-start M229.
The expanded linkage took 17.426 JUnit seconds versus 17.345
and 13.821. No growth threshold was met.
[Validation and timing](milestone-236-1-checked-emission-foundation.md#2026-11-27-round-2-fresh-clean-validation) ·
[M235 baseline](#2026-11-27-m235-fresh-clean-validation) ·
[M229 baseline](#2026-11-26-m229-fresh-clean-validation)

## 2026-11-27 M237.1 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **582.3520424 seconds** on Windows 11 Pro 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 actionable
tasks executed. All 694 tests ran freshly with zero failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker identifiers match M236.1 and
M229. Manifests, reports, wrapper log and task timeline are in
`build/m237/completion/`. SHA-256
`c7d530b41027874dfc7dda243f46bc2c3e1615ead046270524a34f76fe9ea7a8`
identifies the 986 matching inputs on base `9ac7e35`.

The selected linkage case exercises all fourteen original Java owners
through a separate relocated observer. The JVM cases cover damaged or
missing inputs and a conflicting helper owner. CLI finished last.
The wrapper took 11.503 seconds longer than M236.1 and
13.160 seconds longer than batch-start M229.
The expanded linkage took 18.253 JUnit seconds versus 17.426
and 13.821. No growth threshold was met.
[Validation and timing](milestone-237-1-native-source-foundation.md#2026-11-27-fresh-clean-validation) ·
[M236.1 baseline](#2026-11-27-m2361-round-2-fresh-clean-validation) ·
[M229 baseline](#2026-11-26-m229-fresh-clean-validation)

## 2026-11-27 M236.2 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The Windows 11 Pro 26200 development machine with Ryzen 9 5950X,
Temurin 25.0.4.1+1 and Gradle 9.2.1 completed the wrapper in
**578.50318 seconds** with exit 0 and all 28 actionable tasks freshly
executed. All 694 cases passed with no failures, errors or skips.
The 99 CLI, 421 JVM and 174 checker identities match the earlier
comparisons. CLI finished last.

The expanded linkage case covers four generic contracts, native
interface and direct Array mutation, reflection and caller bytecode.
The existing JVM rejection case adds an actual collision between a
generic parameter and Anything after erasure. The changed cases took
18.484 and 7.572 JUnit seconds, respectively. Their times were
18.253 and 4.891 at M237.1, 17.426 and 4.762 at M236.1, and 13.821
and 4.551 at M229. The fresh wrapper delta was −3.849, +7.654 and
+9.311 seconds, respectively. No growth threshold triggered and
the run finished below the 630-second advisory reference.

The 987 input paths match before and after the suite with manifest
SHA-256 `d7e7cabc8a45e63efddf740a57e4c9b3967378ec2f0d3ba3562dd69633af2314`
on base `b6fb1b875b26360b563b160e0d8176f058ffb31f`. The wrapper and
timeline logs, XML, environment, counts and comparisons are under
`build/m236-2/completion/`.
[M236.2 validation and growth review](milestone-236-2-checked-generic-interfaces.md#2026-11-27-fresh-clean-validation)

## 2026-11-27 M237.2 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 ran all 28 actionable tasks. The wrapper exited 0
in **575.0720229 seconds**. All 694 cases passed with no failures,
errors or skips. The 99 CLI, 421 JVM and 174 checker identities
match the earlier comparisons. CLI finished last.

The selected linkage case now inspects all 64 metadata definitions,
classfile retention and relocated Java consumers. It took 19.206
JUnit seconds versus 18.484 at M236.2 and 13.821 at M229. The batch
comparison flagged the case at +5.385 seconds (+38.96%). Paired
phase measurements and unchanged controls support retaining the
shared build and expanded observer. The whole run was 3.431 seconds
faster than M236.2 and 5.880 seconds slower than M229. No wrapper
timing threshold was met.

The 1,036 input paths have identical before and after manifests at
SHA-256 `edec5607f2d1e4b70126ae7d43275652ea6a53d87d3f88e3f6969b9300ff15fe`
on `cc64b8797aaaaeb6de5698931fb00b1a13341899`. The wrapper, timeline,
XML, environment and comparisons are in `build/m237-2/completion/`.
[M237.2 growth disposition](milestone-237-2-native-metadata-foundation.md#2026-11-27-runtime-growth-review)

## 2026-11-27 M236.3 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 ran all 28 actionable tasks. The wrapper exited 0
in **574.6448741 seconds**. All 694 cases passed with no failures,
errors or skips. The 99 CLI, 421 JVM and 174 checker identities
match the earlier comparisons. CLI finished last.

The expanded selected linkage case adds three original checked
Boolean stream bodies, guarded cursor and mapped producer witnesses,
and primitive ABI checks. It took 19.294 JUnit seconds versus
19.206 at M237.2, 18.484 at M236.2 and 13.821 at M229. The batch
comparison flags this case at +5.473 seconds (+39.60%). Paired
compile and strict launch measurements show a small marginal cost.
The whole run was 0.427 seconds faster than M237.2, 3.858 faster
than M236.2 and 5.453 slower than M229.

All 1,038 input paths have the same before and after manifest
SHA-256 `d708746fc8ca82adc12ffb0a6213e3f1e5837ce8bb00620e86a10e7e17faa388`
on `033fae9ac4373ac5cd2606712ceb9d67b1a2e7d0`. The wrapper, timeline,
XML and comparisons are in `build/m236-3/completion/`.
[M236.3 growth disposition](milestone-236-3-checked-boolean-stream-holders.md#2026-11-27-runtime-growth-review)

## 2026-11-27 M238.1 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 ran all 28 actionable tasks. The wrapper exited 0
in **582.9829674 seconds**. All 694 cases passed with zero failures,
errors or skips. The 99 CLI, 421 JVM and 174 checker identities
match the earlier comparisons. CLI finished last.

The combined registered witness covers exact JAR and expanded
directory launches, refused inputs and loader-owned snapshots. It
took 37.006 JUnit seconds versus 33.753 at M236.3 and 33.093
at M229. Neither comparison met a case threshold. The descriptor-free
selected linkage case retains the earlier cumulative growth flag at
19.535 seconds versus 13.821 at M229. It moved by 0.241 seconds from
M236.3. The full wrapper increased 8.338 seconds from M236.3 and
13.791 from M229, below the wrapper thresholds.

The 1,038 input paths have matching before and after manifests at
SHA-256 `b330ca136eafcb1f35dff62720d6a12c0e5d2e8eac30f9e1b4bc1e3db0499302`
on `8fb3d5b05dc593b5e0ffb7d9fc58c5c06213a4a5`. The wrapper, timeline,
XML and comparisons are in `build/m238-1/completion/`.
[M238.1 growth disposition](milestone-238-1-explicit-runtime-registration.md#2026-11-27-runtime-growth-review)

## 2026-11-27 M237.3 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 ran all 28 actionable tasks. The wrapper exited 0
in **578.0372186 seconds**, below the 630-second batch reference.
All 694 cases passed with no failures, errors or skips. The 99 CLI,
421 JVM and 174 checker identities match M238.1. CLI finished last.

The existing selected linkage case now exercises all eight original
wrapper-to-Array factories and live and copied storage semantics.
It took 19.889 JUnit seconds versus 19.535 at M238.1 and 13.821 at
M229. The marginal difference is +0.354 seconds. The inherited
+6.068-second cumulative signal remains tracked with phase
measurements. The unchanged registration peer took 37.191 seconds
versus 37.006 at M238.1 and 33.093 at M229. The wrapper improved
by 4.946 seconds from M238.1 and increased 8.845 from M229.
The wrapper and registration peer stayed below their growth thresholds.

The 1,038 paths have matching before and after manifests at
SHA-256 `7c1ee9836706fb84c28740a66cfc298f7db6f87c91eda957406a83ac9470d901`
on `da7fa30cc6dddad9340c6462862ecbffb074ae9d`. The wrapper, timeline,
XML and case comparisons are in `build/m237-3/completion/`.
[M237.3 growth disposition](milestone-237-3-native-primitive-array-views.md#2026-11-27-runtime-growth-review)

## 2026-11-27 M238.2 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 ran all 28 actionable tasks. The wrapper exited 0
in **586.1121028 seconds**. All 694 cases passed with zero
failures, errors or skips. The 99 CLI, 421 JVM and 174 checker
identities match M237.3. CLI finished last.

The combined registration witness adds a source-built runtime
model, typed loader-local graph and retained identity checks.
Its 42.058 JUnit seconds compare with 37.191 at M237.3 and 33.093
at M229. The cumulative +8.965 seconds (+27.09%) flags the case.
The matched focused increase was 3.534 seconds, which the builder,
isolated launch, javac, test application copy and shared observer
phases explain to within 0.060 seconds. The descriptor-free selected
case took 20.044 seconds, up 0.155 from M237.3 and 6.223 from M229.
It retains the earlier cumulative signal and reproduces its previous
artifact and report. The wrapper increased 8.075 seconds from
M237.3 and 16.920 (+2.973%) from M229. It stayed below the growth
screen and the batch 630-second reference.

The 1,043 inputs have matching before and after manifests at
SHA-256 `ddf9155736e56e322b9fb3ae89441efca53d110469a005d18bbf1262739b9858`
on `5c16547dcf2f4a7bb849ad07573465c4758a4d98`. The wrapper,
timeline, XML and comparisons are under `build/m238-2/completion/`.
[M238.2 growth evidence](milestone-238-2-explicit-runtime-model-graph.md#2026-11-27-runtime-growth-review)

## 2026-11-27 M238.2 round 2 clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 ran all 28 actionable tasks. The wrapper exited 0 in
**579.976346 seconds**. The 99 CLI, 421 JVM and 174 checker
identities match round 1. All 694 passed with zero failures,
errors or skips. CLI finished last.

Round 2 makes the authenticated ledger independent of host path
ordering. The JVM descriptor case exercises this on a ZIP filesystem
and took 0.023 JUnit seconds versus 0.011 in round 1. The combined
registration and selected linkage cases took 41.606 and 19.632
seconds. They retain the cumulative M229 signals at +8.513
and +5.811 seconds. The phase measurements and behavior
comparisons in the milestone record explain their retained costs.
The wrapper took 6.136 seconds less than round 1 and 10.785 more
than M229, under the growth screens and the batch timing reference.

The 1,043 inputs have matching before and after manifests at
SHA-256 `97bf137fd066763f4dd5975d9200ebbee55299f403e3829b787e0b6c00c27a14`
on `5c16547dcf2f4a7bb849ad07573465c4758a4d98`. The wrapper, timeline,
XML and timing comparisons are in `build/m238-2/round-2/completion/`.
[M238.2 round 2 evidence](milestone-238-2-explicit-runtime-model-graph.md#2026-11-27-round-2-clean-validation-and-growth)

## 2026-11-27 M238.3 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 ran all 28 actionable tasks. The wrapper exited 0
in **582.6350914 seconds**. The 99 CLI, 421 JVM and 174 checker
identities match M238.2. All 694 passed with zero failures,
errors or skips. CLI finished last.

The combined registration case now checks applied types for actual
Character and Singleton<Character> runtime descriptors. It took
42.170 JUnit seconds, up 0.564 from M238.2 and 9.077 from M229.
The selected linkage peer took 19.845 seconds, up 0.213 from M238.2
and 6.024 from M229. Both retain earlier cumulative signals and
prior coverage. The wrapper increased 2.659 seconds from M238.2
and 13.443 from M229, below the timing growth screens and the
630-second batch reference.

The 1,046 inputs have matching before and after manifests at
SHA-256 `6bb486d288dede4c656a276c266ab7a1d8dd6d0fe13b12683ede340efd9f86e9`
on `71c3fe79e61d0ae195a8ef449386b6927c621fb6`. The wrapper, timeline,
XML and comparisons are under `build/m238-3/completion/`.
[M238.3 growth evidence](milestone-238-3-registered-nominal-type-model.md#2026-11-27-runtime-growth-review)

## 2026-11-27 M237.4 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 ran all 28 actionable tasks. The wrapper exited 0 in
**582.4353276 seconds**. The 99 CLI, 421 JVM and 174 checker
identities match M238.3. All 694 passed with zero failures,
errors or skips. CLI finished last.

The expanded selected linkage case covers five live Ceylon-boxed
aliases alongside the earlier Java views and actual scalar owners.
It took 19.774 JUnit seconds compared with 19.845 in M238.3 and
13.821 in M229. Combined registration took 41.691 compared with
42.170 and 33.093. Both retain earlier cumulative growth signals
and improved against the immediate predecessor. The wrapper took
0.200 seconds less than M238.3 and 13.244 more than M229, below
the growth screen and the 630-second batch reference.

The 1,047 inputs have matching before and after manifests at
SHA-256 `0cc6eb7a7913e972a25b02d028453f570d725b928b2f6af0600d0c1c54de8c59`
on `c06b1f57c901ed44b4de53ad31073519a2e91ee3`. The wrapper, timeline,
XML and comparisons are under `build/m237-4/completion/`.
[M237.4 growth evidence](milestone-237-4-native-ceylon-boxed-array-views.md#2026-11-27-runtime-growth-review)

## 2026-11-27 M238.4 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 executed all 28 actionable tasks. The wrapper exited 0 in
**589.230667 seconds**. All 694 tests passed with no failures, errors or
skips. The 99 CLI, 421 JVM and 174 checker identities match M237.4.
CLI finished last.

The existing registration test now covers seven emitted holders, the
registered classfile reader and its defaults, reverse model and class
identity, rejected malformed bytes, and preservation after recheck.
Registration took 43.546 JUnit seconds compared with 41.691 for M237.4 and
33.093 for M229. Selected linkage took 19.856 compared with 19.774 and
13.821. The wrapper grew by 6.795 seconds (+1.17%) from M237.4 and
20.039 seconds (+3.52%) from M229. The latter triggered a cumulative
review. The two expanded cases account for 16.488 of the serial CLI
command class's 20.170-second cumulative increase. Five paired samples
attribute about 1.337 seconds of the current registration increase to
descriptor building, observation, strict launches and refusal checks.
The 630-second batch reference was met.

The 1,051 inputs have matching before and after manifests at SHA-256
`345bdaaa76e5c582ea1925ab62008f4030bc6a8b5fba5739893bbbf1f18c3bc9`
on `9678c7a846c320ff4625e9d7cb4b1b0129ab8d0a`. The wrapper, timeline,
XML and comparisons are under `build/m238-4/completion/`.
[M238.4 growth evidence](milestone-238-4-binary-runtime-descriptors.md#2026-11-27-runtime-growth-review)

Independent round 1 approved the frozen candidate and the cumulative
timing disposition. [M238.4 closure](milestone-238-4-binary-runtime-descriptors.md#2026-11-27-closure)

## 2026-11-27 M236.4 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1
executed 28 tasks. The wrapper exited 0 in **584.6336514 seconds**.
All 694 passed with no failures, errors or skips. The 99 CLI, 421 JVM and
174 checker identities match M238.4. CLI finished last.

The selected linkage case adds the original AnnotationBearing initializer,
actual reified dispatch and formal interface metadata to the existing
relocated observer. It took 19.745 JUnit seconds compared with 19.856 in
M238.4 and 13.821 in M229. Combined registration took 43.331 compared
with 43.546 and 33.093. The wrapper decreased 4.597 seconds from M238.4.
The +15.442 seconds (+2.71%) against M229 is below the wrapper screen.
The two previously localized case signals remain. A five-pair check
measured about 0.101 seconds across the expanded builder and observer
phases. The 630-second batch reference was met.

The 1,053 inputs have matching before and after manifests at SHA-256
`81aee5e5c5236529c59cc13301fe46dd7dadf53c800c4cd5fec2c4087422aa75`
on `8c61c8e6bdaafa0ba359673fdbf43180fdcca8e8`. The wrapper, timeline,
XML and comparisons are under `build/m236-4/completion/`.
[M236.4 growth evidence](milestone-236-4-checked-annotation-protocols.md#2026-11-27-runtime-growth-review)

Independent round 1 approved the frozen candidate and its timing
disposition. [M236.4 closure](milestone-236-4-checked-annotation-protocols.md#2026-11-27-closure)

## 2026-11-27 M237.5 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1
executed all 28 tasks. The wrapper exited 0 in **596.1041465 seconds**.
All 694 tests passed with no failures, errors or skips. The 99 CLI,
421 JVM and 174 checker test identities match M236.4. CLI finished last.

The existing selection witness now compiles and dispatches every
primitive wrapper family and verifies bounded inherited BaseIterable
operations on native map views. Selected linkage took 21.104 JUnit
seconds compared with 19.745 in M236.4 and 13.821 in M229. Combined
registration took 44.124 compared with 43.331 and 33.093. The wrapper
grew 11.470 seconds (+1.96%) against M236.4 and 26.912 seconds (+4.73%)
against M229. The latter crosses the cumulative wrapper screen.
The two established expanded cases contribute 18.314 of the serial
CLI command class's 24.865-second cumulative increase. The paired
builder and observer phases measure about 0.355 seconds of marginal
cost. The batch's 630-second reference was met.

All 1,056 frozen inputs match SHA-256
`0b7efd33a2828f6e0a7055136cc259322155a221d8eba87f6386d6d13510e303`
on `3b1686f2824a7162fccd83bcdc86b1194eebb97d`. The wrapper, timeline, XML
and comparisons are under `build/m237-5/completion/`.
[M237.5 growth evidence](milestone-237-5-full-primitive-wrapper-iterables.md#2026-11-27-runtime-growth-review)

Independent round 1 approved the candidate and reviewed the cumulative
timing. A matched replay of the unchanged canonical Empty and native
Callable case had medians of 13.338 and 13.311 seconds. The full-suite
increase of 1.204 seconds did not recur.
[M237.5 closure](milestone-237-5-full-primitive-wrapper-iterables.md#2026-11-27-closure)

## 2026-11-27 M236.5a fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 executed all 28 tasks. The wrapper exited 0 in **591.6085138 seconds**. The 99 CLI, 421 JVM and 174 checker cases all passed without failures, errors or skips. All 694 identities match M237.5. CLI finished last. The batch's 630-second reference was met.

The expanded selected case verifies six original ordering units, source-library generic forwarding, ordinary Ceylon dispatch, native Byte and Character, and independent Java implementations inheriting defaults. It took 21.293 JUnit seconds, compared with 21.104 in M237.5 and 13.821 in M229. Combined registration took 44.118 seconds, compared with 44.124 and 33.093. The wrapper decreased 4.496 seconds compared with M237.5. The 22.417-second increase over M229 keeps the cumulative screen open for review. Selected linkage and registration account for 18.497 of the serial CLI command class's 22.389-second increase over M229. Three matched pairs measured about 0.245 seconds of marginal builder, producer, application and observer cost. No marginal screen opened.

All 1,062 input hashes match the frozen manifest SHA-256 `126217322438627d02bf7139a91ded754a04a3d9378563d30806b244b50e32fc` on `b89d61b5a806aa881c1860c41a9b14e590f2dcaa`. The wrapper, timeline, XML and comparisons are in `build/m236-5a/completion/`. [M236.5a growth evidence](milestone-236-5a-checked-ordering.md#2026-11-27-runtime-growth-review)

Independent round 1 approved the candidate and the cumulative timing disposition. The selected linkage and registration signals remain accounted for by the established expanded cases and the paired phase measurements. [M236.5a closure](milestone-236-5a-checked-ordering.md#2026-11-27-closure)

## 2026-11-27 M236.5b fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 executed all 28 tasks. The corrected wrapper exited 0 in **590.7022878 seconds**. The 99 CLI, 421 JVM and 174 checker cases passed without failures, errors or skips. All 694 identities match M236.5a. CLI finished last. The batch's 630-second reference was met. The earlier attempt was interrupted for a packaged provenance correction and contributes no completion evidence.

The expanded selected case verifies eleven original numeric units, nine bodies, separately compiled generic Ceylon forwarding, the original native Byte paths and independent defaults and operator witnesses. It took 22.249 JUnit seconds compared with 21.293 in M236.5a and 13.821 in M229. Combined registration took 44.300 seconds compared with 44.118 and 33.093. The wrapper decreased 0.906 seconds against M236.5a. The cumulative 21.511-second increase over M229 remains localized to the established linkage and registration cases, which account for 19.635 of the serial CLI command class's 22.596-second increase. The matched phases measured approximately 0.308 seconds of marginal work.

All 1,066 input hashes match the frozen manifest SHA-256 `20dcfd1014d6e7fc92c12c46d72ef5bd4563c5376166a7efcf777e13b2414244` on `171365ef4aa3ad9b65816ec6af1b0b497d888944`. The wrapper, exact test reports and comparisons are in `build/m236-5b/completion/`. [M236.5b growth evidence](milestone-236-5b-checked-numeric-protocols.md#2026-11-27-runtime-growth-review)

Independent round 1 approved the frozen candidate and the cumulative timing disposition. [M236.5b closure](milestone-236-5b-checked-numeric-protocols.md#2026-11-27-closure)

## 2026-11-27 M237.6 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 executed all 28 tasks. The wrapper exited 0 in **585.5000678 seconds**. The 99 CLI, 421 JVM and 174 checker cases passed with zero failures, errors or skips. All 694 identities match M236.5b. CLI finished last. The batch's 630-second reference was met.

The selected linkage case now exercises the complete native Float in the same source-built runtime as the live primitive array views and checked numeric protocols. It verifies separately compiled erased virtual calls, parser, formatting defaults, source attribution and all six shared ABI links. Selected linkage took 21.962 JUnit seconds, compared with 22.249 in M236.5b and 13.821 in M229. Combined registration took 43.882 seconds, compared with 44.300 and 33.093. The wrapper decreased 5.202 seconds against M236.5b. The increase of 16.308 seconds over M229 is 2.87%, below the cumulative wrapper screen. Both established individual flags remain. They account for 18.930 seconds of growth while the other 72 CLI command cases together took 1.807 fewer seconds. Three alternating matched build, compile and observer pairs added a total of 0.183 seconds across phase medians.

All 1,070 frozen inputs match SHA-256 `24ae86a8dcdade9df1831af7615ab962782a2ec6011597a09e37a39acaae00fa` on `2c524530c0ec6a9c2f9707e55b24e757fe4dce9b`. The wrapper, timeline, XML reports and comparisons are under `build/m237-6/completion/`. [M237.6 growth evidence](milestone-237-6-mixed-complete-float.md#2026-11-27-runtime-growth-review)

Independent round 1 approved M237.6 and accepted the marginal and cumulative timing disposition. [M237.6 closure](milestone-237-6-mixed-complete-float.md#2026-11-27-closure)

## 2026-11-27 M236.6 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 executed all 28 tasks. The wrapper exited 0 in **592.5636819 seconds**. The 99 CLI, 421 JVM and 174 checker cases passed with zero failures, errors or skips. All 694 identities match M237.6. CLI finished last. The batch's 630-second reference was met.

The combined registration case now builds the checked type protocols and original native typeLiteral from the verified export. It separately compiles the Ceylon and Java witnesses, runs both registered forms and checks missing registration. It took 51.272 seconds, compared with 43.882 in M237.6 and 33.093 in M229. Selected mixed linkage took 21.805 seconds, compared with 21.962 and 13.821. The wrapper grew 7.064 seconds (1.21%) against M237.6 and 23.372 seconds (4.11%) against M229. The cumulative screen remains localized to the two expanded cases, which account for 26.163 seconds while the other 72 command cases took 2.564 fewer seconds. Three matched pairs account for 7.167 seconds in enhanced builder, separate caller and strict witness phases.

All 1,075 frozen inputs match SHA-256 `8fa9475d30ee62d4d27224799b4791a0ba87d935fbd95495c5653a8ea83f12ba` on `489ad4a73ce8da48c0d20bf0f2a27aaa8c05e94b`. The wrapper, timeline, exact test reports and comparisons are in `build/m236-6/completion/`. [M236.6 growth evidence](milestone-236-6-checked-type-metamodel-protocols.md#2026-11-27-runtime-growth-review)

Independent round 1 approved M236.6 and accepted the marginal and cumulative timing disposition. The matched phases account for 7.16713 seconds of the registration case increase. [M236.6 closure](milestone-236-6-checked-type-metamodel-protocols.md#2026-11-27-closure)

## 2026-11-27 M237.7 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 executed all 28 tasks. The wrapper exited 0 in **595.3174482 seconds**. The 99 CLI, 421 JVM and 174 checker cases passed with zero failures, errors or skips. All 694 identities match M236.6. CLI finished last. The batch's 630-second reference was met.

The selected case now links the original checked Integer parser and native forwarders, compiles an ordinary Ceylon caller, and exercises the real runtime box through a separately compiled arithmetic class. Selected linkage took 23.272 JUnit seconds compared with 21.805 in M236.6 and 13.821 in M229. Combined registration took 51.467 seconds compared with 51.272 and 33.093. The wrapper grew 2.754 seconds against M236.6 and 26.126 seconds against M229. The cumulative screen remains localized to the two expanded cases, which account for 27.825 seconds of growth, while the other 72 command cases decreased 1.777 seconds. Three matched phase pairs measured 3.130 seconds in total, including 3.061 seconds for the independent Ceylon compile and launch.

All 1,079 frozen inputs match SHA-256 `e18d0d7bd914f3116d9de43e8b94c2fe068fbb54049c4aa59b919cdfc14031b9` on `150b4e45c6e0ecf7ce5900497e50b7b18cf000d4`. The wrapper, timeline, exact test reports and comparisons are under `build/m237-7/completion/`. [M237.7 growth evidence](milestone-237-7-checked-parse-integer.md#2026-11-27-runtime-growth-review)

Independent round 1 approved M237.7 and accepted the marginal and cumulative timing disposition. Three matched phase pairs measured 3.1302 seconds of marginal work. [M237.7 closure](milestone-237-7-checked-parse-integer.md#2026-11-27-closure)

## 2026-11-27 M237.8 fresh clean validation

From the repository root on Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, the frozen wrapper command below exited 0 in 595.4576733 seconds.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All 694 existing test IDs ran freshly and passed, with 99 CLI, 421 JVM and 174 typechecker cases and zero skips, failures or errors. The selected CLI case now verifies the complete native Integer with the checked formatter, generic follow, separate Ceylon virtual dispatch, real primitive aliases and formatted error precedence. Coverage grows in the existing case. The CLI test task finished last.

The wrapper grew 0.1402251 seconds over M237.7. The selected case grew by 0.331 seconds and registration decreased by 0.013. Neither marginal screen fired. Against M229 the two expanded cases account for 28.143 seconds of the 26.2658914-second wrapper increase. The 72 other command cases decreased by 1.848 seconds. Three matched phase pairs estimated an additional 0.171159 seconds across the expanded source build, producer and observer phases.

All 1,084 code, build and fixture inputs match SHA-256 `33d5983c8a0e0395c9ff27930721dcb7d70505d658d0a5b5dba585ccd99c0137` on `4cb316ddec9c601d4a5c066a96b98e6f05911ffc`. The wrapper, timeline, XML, inventory and timing comparisons are in `build/m237-8/completion/`. [M237.8 evidence](milestone-237-8-mixed-complete-integer.md#2026-11-27-runtime-growth-review)

Independent round 1 approved M237.8. The clean and strict replay results, the 0.171159-second increase in matched phases and the cumulative linkage disposition were accepted. [M237.8 closure](milestone-237-8-mixed-complete-integer.md#2026-11-27-closure)

## 2026-11-27 M236.7 fresh clean validation

The corrected wrapper command below exited 0 in 595.4764876 seconds on Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1. The first successful run was superseded after the source audit found that the declared closed Type runtime helper needed the Ceylon Anything owner.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All 694 existing test IDs executed freshly and passed. That includes 99 CLI, 421 JVM and 174 typechecker tests with zero failures, errors or skips. CLI finished last. The combined registration case now exercises checked Entry, Applicable and Variance, a separately compiled TypeArgument producer, native Tuple and original variance and named-argument collection in both authenticated loader forms.

The wrapper grew 0.0188143 seconds from M237.8. Combined registration grew 1.350 seconds, selected linkage moved 0.084 and the 72 other command cases decreased 1.788. Against M229 the two expanded cases account for 29.577 of the 26.2847057 seconds of wrapper growth. Paired phases measured an additional 3.755089 seconds, including 2.819803 seconds for the separate producer and 0.326488 for its package staging.

All 1,087 frozen inputs match SHA-256 `b9608a33f3ee1ea328a1f9e9484c4c5011689aacd73b21330604530ff0d3fd04` on `46f778672dc3bbed23aad2be78ee5faf75274590`. The wrapper, timeline, XML, input manifest and timing comparisons are in `build/m236-7/completion/`. [M236.7 evidence](milestone-236-7-checked-entry-tuple-metamodel-inputs.md#2026-11-27-runtime-growth-review)

## 2026-11-27 M236.7 round 2 fresh clean validation

On Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, the frozen round 2 check below exited 0 in 596.1313244 seconds. The CLI finished last. All 694 earlier test IDs executed freshly and passed, including 99 CLI, 421 JVM and 174 typechecker cases. There were zero failures, errors or skips.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The combined registration case now checks nullable Integer reads and original Integer rendering for Entry keys and items, with real Ceylon values, defaulting and narrowing. The wrapper moved +0.6736511 seconds from M237.8. Combined registration moved +1.477 and the selected linkage control moved +0.419. The matched phases added 3.726525 seconds, largely from the independent producer compile and staging.

All 1,087 frozen inputs match SHA-256 `fd441f849114bf5623f995f5f511bc1f0e850113b25361602ccba4a60d9e6836` on `46f778672dc3bbed23aad2be78ee5faf75274590`. The wrapper, timeline, XML, input manifest and growth comparisons are under `build/m236-7/completion/`. [M236.7 round 2 evidence](milestone-236-7-checked-entry-tuple-metamodel-inputs.md#2026-11-27-round-2-verification)

## 2026-11-27 M238.5 fresh clean validation

On Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, the frozen command below exited 0 in 603.8132342 seconds. All 694 preceding test cases passed freshly, including 99 CLI, 421 JVM and 174 typechecker cases. There were zero failures, errors or skips. The CLI finished last.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The combined registration case now proves its separately compiled Integer producer and the native LongArray, Entry, Tuple, prefix and registered graph with the same verified output. It refuses missing or altered bindings. The wrapper moved +7.6819098 seconds against M236.7. Combined registration moved +10.022 and the selected linkage control moved -0.499. The matched phases moved +6.345526 seconds across the larger source build, separate Ceylon producer, typed Java compilation and strict execution. No marginal screen fired.

The working and staged inputs match SHA-256 `38174317112b55ab08157546323abd128f104e38fabd272083082db0f5434bf5` across 1,088 files at `93bf219ab8271da474c72ac593e1df32d6f56d37`. The wrapper output, timeline, XML and test identities, manifests and growth comparisons are under `build/m238-5/completion/`. [M238.5 validation and growth](milestone-238-5-registered-mixed-source-integration.md#2026-11-27-clean-and-growth-evidence)

## 2026-11-27 M237.9 fresh clean validation

On Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, the frozen command below exited 0 in 645.9328843 seconds. The CLI finished last. All 694 predecessor cases passed freshly, including 99 CLI, 421 JVM and 174 typechecker cases. There were zero failures, errors or skips.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The combined registration case now exercises separately compiled ordinary and typed checked Map lookup, presence/defaults, lazy traversal and native clone through the two authenticated forms. It also checks the two deferred keys surfaces and rejects altered source or binding inputs before publication. The wrapper moved +42.1196501 seconds against M238.5. Combined registration moved +14.314 seconds and the selected linkage control moved +2.369. The matched phases moved +3.428713 seconds. The flagged standalone stream case measured 22.373 versus 22.433 seconds in the matched probe. The marginal review flagged wrapper, isolatedSourceStreamsClassesJarAndTransactionalFailures(). The paired measurements give the observed phase costs. The clean overage is recorded under the batch timing override.

All 1,094 frozen inputs match SHA-256 `ba5adb808205ef45e5aaa72e92c6caf644c38367c855d374a3fdecf672d3ab3f` on `07d21a76f8e1c326a43921bd99db398444ef53f0`. Wrapper output, timeline, XML, identities, source manifests and growth are under `build/m237-9/review-round-1-candidate/completion/`. [M237.9 validation and growth](milestone-237-9-checked-internal-map.md#2026-11-27-clean-validation-and-growth)

## 2026-11-27 M237.9 round 2 clean validation

On Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, the frozen command below exited 0 in 623.4676678 seconds. CLI finished last. All 694 predecessor IDs ran freshly and passed, including 99 CLI, 421 JVM and 174 typechecker cases. There were zero failures, errors or skips.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The combined registration case now checks native String traversal, Integer, String and Character narrowing, present null and one original lookup across ordinary and independently compiled Ceylon paths. Earlier controls still execute. The wrapper moved +19.6544336 seconds against M238.5 and -22.4652165 against round 1. Combined registration moved +4.515 seconds and selected linkage moved +0.920. The same-host registration phases moved +3.556767 seconds. The marginal screen flagged wrapper. The CLI CompileCommandTest class started 2.696 seconds later than on M238.5. Its 16.304-second increase includes 4.515 seconds for registration, 0.920 for selected linkage and 10.872 summed across the other unchanged command cases, within JUnit rounding. The closing wrapper tail moved 0.655 seconds. The round 1 standalone stream flag did not recur.

All 1,094 frozen inputs match SHA-256 `9f9d6ce868f55a070cb56534ea778ded097b2cf997f1578df50006a9e22bb0fa` at `07d21a76f8e1c326a43921bd99db398444ef53f0`. The wrapper output, timeline, XML, identities, manifests and growth comparisons are under `build/m237-9/completion/`. [Round 2 evidence](milestone-237-9-checked-internal-map.md#2026-11-27-round-2-verification)

## 2026-11-27 M236.8 fresh clean validation

On Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, the frozen command below exited 0 in 608.5205104 seconds. CLI finished last. All 694 earlier cases ran freshly and passed, including 99 CLI, 421 JVM and 174 typechecker cases with zero failures, errors or skips.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The existing JVM collision case now verifies the whole-export graph and tests competing owners and erased slots plus a missing holder dependency. The existing selected compiler case refuses a same-named static target and inspects both multiply and modulo interface hops. The wrapper moved -14.9471574 seconds against M237.9, combined registration -0.874, and selected linkage +0.295. The matched phase sum changed +0.634438 seconds, including +0.344786 for the registered source build and +0.224351 for the earlier selected source build. No marginal screen fired. The expanded JVM collision check took 7.779 seconds against 7.807 on M237.9. The CLI command case group started 1.220 seconds earlier and its unchanged cases accounted for 12.451 fewer summed seconds. This explains most of the wrapper reduction alongside the case deltas and the 0.699-second shorter closing tail. The cumulative flags remain the two previously expanded CLI families.

All 1,097 frozen inputs match SHA-256 `160ce4b2baaa6cb3ce5536e819557f92f2f9a8f5458c612e4f365d6cf4844051` at `d0ec65c766c15fb175d823a2423af08d8e70a57b`. The wrapper timing, timeline, test identities, manifests and growth comparisons are under `build/m236-8/completion/`. [M236.8 evidence](milestone-236-8-checked-owner-dependency-graph.md#2026-11-27-clean-validation-and-growth)

## 2026-11-27 M236.8 round 2 clean validation

On Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, the frozen command below exited 0 in 615.9947503 seconds. CLI finished last. All 694 prior tests ran freshly and passed, including 99 CLI, 421 JVM and 174 typechecker tests with zero failures, errors or skips.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The selected and registered paths now verify equality's platform provider, the genuine native sign call and allocated companion and setter slots. The JVM allocation case rejects extra named binaries in otherwise complete writer files. The wrapper changed -7.4729175 seconds against M237.9 and +7.4742399 against round 1. Combined registration changed +0.301, selected linkage +0.364 and the JVM allocation check +0.024. Matched phases changed +0.861505 seconds. No marginal screen fired. Against M237.9 the CLI command class started 1.376 seconds earlier and its other command cases accounted for 7.248 fewer summed seconds. Its final wrapper tail took 0.484 seconds longer. Against round 1, the same class's other command cases accounted for 5.203 more summed seconds and the final wrapper tail took 1.183 seconds longer. The cumulative flags remain the two previously expanded CLI families.

All 1,097 frozen inputs match SHA-256 `13489caa64065f741c5b37daf1081efc6ba562a91aeb0c1ae3e256a2c6723902` at `d0ec65c766c15fb175d823a2423af08d8e70a57b`. The wrapper, timelines, XML, identifiers and growth comparisons are under `build/m236-8/completion/`. [M236.8 round 2 evidence](milestone-236-8-checked-owner-dependency-graph.md#2026-11-27-round-2-verification)

## 2026-11-27 M236.9 clean validation

On Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, this frozen command exited 0 in 610.5807229 seconds. CLI finished last. All 694 prior test IDs ran freshly with 99 CLI, 421 JVM and 174 typechecker cases and zero failures, errors or skips.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The registered Map test now exercises authentic eager Summary grouping and accumulation, both factory arities, inherited clone, native reference buckets and two rehashes through ordinary and separately compiled Ceylon and relocated Java. Its clean time moved from 67.769 to 67.296 seconds. The selected linkage control moved from 24.807 to 24.896 seconds. The wrapper took 5.4140274 fewer seconds than M236.8 and no marginal screen fired. Its cumulative increase from M229 was 41.3889410 seconds, while the two previously expanded CLI cases accounted for 45.278 summed case seconds. The unchanged native String, boxed Float, JVM leaf linkage and contextual registration peers moved by at most 0.106 seconds against M236.8.

The 1,102 frozen inputs match SHA-256 `5575ec71e500b0152a29fffaa2f40f3a66da02c93c23a1b00ab07f6575be467f` at `84213f7b8d52fae4e3ead3ed11c91c109f621a48`. The wrapper timing, exact inputs, fresh XML, test identifiers and comparisons are under `build/m236-9/completion/`. [M236.9 validation and product evidence](milestone-236-9-checked-summary-map.md#2026-11-27-clean-validation-and-runtime-growth)

Three alternating matched pairs against M236.8 rebuilt the exact registered products and selected control. The phase median sum changed +0.728080 seconds, including +0.128474 for the separate Map consumer with SummaryCalls, +0.125990 for the typed observer javac, +0.078984 for ordinary typed Ceylon and +0.079175 for the whole registered source build. The existing integrated suite retains the same case count and registration process layout.

## 2026-11-27 M236.9 round 2 clean validation

The frozen clean offline command above ran 694 fresh cases in 612.8709766 seconds and exited 0. All 99 CLI, 421 JVM and 174 typechecker cases passed without failures, errors or skips. CLI finished last. The final 1,102 inputs match SHA-256 `47fb1c21c40dec179251c1322da6bdfe73c972a47b374f20a23b726062c431b6` at `84213f7b8d52fae4e3ead3ed11c91c109f621a48`.

The registered case exercises nullable Character, a positive-exists accumulator, two native Integer Array paths in ordinary and separate Ceylon, and checked graph bindings tied to actual JVM instructions. Wrapper time changed -3.123774 seconds from M236.8 and +2.290254 seconds from round 1. Registered Map changed -0.391 and +0.082 respectively, while selected linkage changed -0.253 and -0.342. No marginal screen fired. The M229 wrapper increase was 43.679195 seconds and the two expanded CLI cases account for 45.018 summed seconds. [M236.9 round 2 evidence](milestone-236-9-checked-summary-map.md#2026-11-27-round-2-verification)

Three alternating matched pairs against M236.8 measured +0.641914 seconds in the phase median sum. The largest increases were the separate Map caller (+0.250841), typed observer javac (+0.156850) and ordinary typed Ceylon (+0.132556). Whole registered source build took 0.123359 fewer seconds and the selected source-build control changed +0.016513. Clean reports and matched phases are under `build/m236-9/round-2/`.

## 2026-11-27 M236.10 clean validation

On Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, the frozen clean offline command above exited 0 in 712.6070365 seconds. CLI finished last. All 694 previous IDs ran freshly with 99 CLI, 421 JVM and 174 typechecker cases and zero failures, errors or skips. The authorized overnight batch override applies to the cap excess of 82.6070365 seconds.

The existing registered Map case adds typed live key views, snapshots, real Set factory chooser paths and nullable identity. The wrapper grew 99.7360599 seconds against M236.9. The case took 85.017 seconds versus 67.378. The byte-identical selected linkage control took 31.197 versus 24.554. Other CLI command cases grew by 70.124 summed seconds, and unchanged control sums moved +70.436 CLI, +324.167 JVM and +50.724 typechecker. The wrapper rose 143.4152546 seconds from the M229 baseline. Both expanded CLI families and additional unchanged controls tripped the timing screens. The case sums measure overlapping work, while the critical path and matched phases distinguish the added registration work from broader run-to-run timing.

The 1,107 frozen inputs match SHA-256 `91913afc1a5dde648dbe6b5e9ba665066c13c254b7ad88162cb7f4cbbf72f18d` at `231fe7ab646f80656f90646615001d168e4b3e68`. Evidence is under `build/m236-10/completion/`. [M236.10 validation and growth](milestone-236-10-checked-key-views-and-set.md#2026-11-27-clean-validation-and-growth)

The three alternating exact-artifact phase pairs measured +0.223981 seconds against M236.9. The separate Map library changed +0.144573 and typed observer javac +0.062051, while both replay observers changed +0.002098. The registered and selected source builds moved -0.024428 and -0.010886. The identical predecessor's source builds were slower than in its own milestone phase run by 1.456516 and 0.963676 seconds in the current environment. The matched result and unchanged clean controls localize the new cost. See `build/m236-10/matched phases/comparisons.json`.

## 2026-11-27 M236.10 round 2 clean validation

The timed clean offline command above exited 0 in 709.5464008 seconds with all 694 prior IDs, 99 CLI, 421 JVM and 174 typechecker cases, and zero failures, errors or skips. CLI finished last. The authorized batch override covers the 79.5464008-second cap excess. The 1,108 frozen inputs match SHA-256 `50ad4c865c8e2f2d1be8b469d103f1c66e521f6dd7e5669c427bd10a1c8b1cb2` at `231fe7ab646f80656f90646615001d168e4b3e68`.

The registered case now checks local private Token identity, real public Set identity, nullable boxed Integer transport and virtual Set inequality. The wrapper took 3.0606357 fewer seconds than round one. Registered Map changed +0.558 seconds and selected linkage +0.121. No marginal screen fired. Against M236.9, the wrapper grew 96.6754242 seconds, including 66.789 summed seconds in otherwise unchanged CLI command cases. The untouched typechecker and predominantly unchanged JVM controls were also slower in both M236.10 clean rounds. The cumulative wrapper increase from M229 was 140.3546189 seconds. [M236.10 round 2 evidence](milestone-236-10-checked-key-views-and-set.md#2026-11-27-round-2-verification)

After the clean run, the first matched replay exposed a test-only reflection ambiguity between the old Summary and new Token witnesses. The revised fixture matches the full return and parameter signature. Task discovery and the fresh affected registration case passed. The single fixture digest change is recorded against the clean manifest, and the final 1,108 working and staged inputs match SHA-256 `7ece56f1c08efeba7458790f5eef85bff1bf6136f56b1cecb2620ca815af50c1`. The clean timings remain attributed to the original manifest. The final strict replay reproduced the same JAR bytes as round one in both exports.

Three alternating matched pairs with the corrected fixture measured a phase median sum change of -0.004705 seconds against M236.9. Separate Map consumer compilation added 0.145580 seconds and typed observer javac added 0.058366. The strict observer launch took 0.020810 fewer seconds. Whole registered source build and the selected source control took 0.080220 and 0.085141 fewer seconds. See `build/m236-10/round-2/matched phases revised/comparisons.json`.

## 2026-11-27 M238.6 clean validation

On Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, the timed
clean offline wrapper exited 0 after 724.8287802 seconds. CLI
finished last. All 694 predecessor IDs ran freshly, with 99 CLI,
421 JVM and 174 typechecker cases and zero failures, errors or
skips. The batch timing exception covers the 94.8287802 seconds
above 630. The 1,118 frozen inputs match SHA-256
`ea16630bf643917dc2d88c7e8340c7c6af5a1c5dc800f247348a667ad79d90b9`
at `e561a12673349c2242ff93fa6be2f3b256fa5f20`.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The registered case now covers the original modules singleton and
declaration wrappers, actual provider package facts, native snapshots
and inherited annotations through ordinary and separate Ceylon and
strict relocated Java. Against M236.10 the wrapper grew 15.2823794
seconds. The registered case grew 1.703 seconds, the byte-identical
selected linkage case fell 0.553, and the remaining CLI command cases
grew 13.804 summed seconds. No immediate runtime-growth screen fired.
The wrapper remains 155.6369983 seconds above M229, with earlier
expanded cases and a broader shift in unchanged controls.

Three alternating matched pairs reproduced the exact outputs and
measured +0.354329 seconds for the sum of phase medians. The verified
registered build added 0.260861 seconds, the separate Ceylon caller
added 0.100177, and the typed observer javac and launch added 0.047487
and 0.036829. The selected build fell 0.112205 seconds. Coverage
retains the existing process layout. The exact logs, XML, manifests,
source exports, strict replays and paired measurements are under
`build/m238-6/`.
[M238.6 validation](milestone-238-6-registered-declaration-containers.md#2026-11-27-clean-validation-and-growth)

## 2026-11-27 M238.6 round 2 clean validation

The same offline clean wrapper ran 694 fresh predecessor IDs and
exited 0 in 723.7733123 seconds, with CLI last. The 99 CLI, 421 JVM
and 174 typechecker cases passed with zero failures, errors or skips.
The user batch override covers 93.7733123 seconds. The 1,118 frozen
and staged inputs match SHA-256
`46d7e632a6467df285e29629228f8a6bc23af5fac79c0b9f6d646fe04ea3915a`
at `e561a12673349c2242ff93fa6be2f3b256fa5f20`.

The existing registration case now asserts the exact 163-row M236.10
key-view ledger. Both strict source builds match across all 506
indexed entries. The key-view ledger and its index are the only
changes from round one; all 430 runtime classfiles match. The
wrapper changed -1.0554679 seconds, registered integration +0.036,
and selected linkage -0.287 versus round one. Against M236.10
the wrapper grew 14.2269115 seconds, the registered case grew 1.739,
and selected linkage fell 0.840 seconds. No immediate growth screen
fired. The remaining CLI command cases grew 14.902 summed seconds
against M236.10. The cumulative wrapper delta from M229 is
154.5815304 seconds, with substantial earlier control growth.

Three alternating exact-artifact matched pairs measured -0.250336
seconds in the phase median sum versus round one. The registered
source build fell 0.106339 seconds and the selected build fell
0.017443. The strict two-loader observer changed +0.001047. All
coverage and registration layouts remain present. Reports and
replays are under `build/m238-6/round-2/`.
[Ledger repair evidence](milestone-238-6-registered-declaration-containers.md#2026-11-27-round-2-ledger-repair)

Independent round 2 accepted the frozen 694-test validation and the
paired timing disposition. The separate ordinary verification and
nine independent strict replays passed. The 93.7733123 seconds above
the normal cap remain recorded under the overnight batch override.

## 2026-11-27 M238.7 clean validation

On Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, the frozen
clean offline wrapper exited 0 in 671.4690447 seconds, with CLI
last. All 694 previous IDs ran freshly and passed. The 99 CLI,
421 JVM and 174 typechecker cases reported zero failure, error
or skip. The batch timing override covers 41.4690447 seconds.
The 1,127 frozen inputs match SHA-256
`e48bb4bece42385eee90998ee5a2455d489c8369e4cb0c19a03a78cb19977e5e`
at `5c03b4b9e12978037ee66e6ec27c1da8f97a032d`.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The existing registered case covers the native class declaration
cache, the actual Character and Singleton constructors and type
parameter metadata, and both original Metamodel maps consumed by
a separately compiled Ceylon library. The registered case fell
8.077 seconds and the unchanged selected linkage case fell 4.063
against M238.6. The other CLI command cases fell 44.482 summed
seconds. Unchanged CLI, JVM and typechecker control groups fell
42.840, 251.712 and 31.399 summed seconds, while the wrapper fell
52.3042676 seconds. The tasks overlap. No immediate growth screen
fired. Against M229 the wrapper is 102.2772628 seconds slower.
The expanded CLI families and the legacy Comparable peer remain
in the cumulative review.

Three alternating source-build and launch pairs measured +0.646057
seconds in the sum of matched phase medians. The whole registered
build added 0.331772 seconds, the separate Ceylon caller 0.143242
and the ordinary typed app compile 0.105660. The selected control
took 0.138031 fewer seconds. The verified artifact layouts and
witness pipeline retain the earlier checks. Reports and strict
artifact replays are under `build/m238-7/`.
[M238.7 implementation and validation](milestone-238-7-registered-type-parameter-maps.md#2026-11-27-clean-validation-and-growth)

## 2026-11-27 M238.7 round 2 clean validation

On Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, the
refrozen wrapper exited 0 in 733.348132 seconds, with CLI last.
All 28 tasks executed. All 694 previous test IDs ran freshly,
with zero failures, errors or skips across 99 CLI, 421 JVM and
174 typechecker tests. The timing override covers 103.348132
seconds beyond the normal cap. The 1,127 inputs at
`5c03b4b9e12978037ee66e6ec27c1da8f97a032d` match SHA-256
`791edc05da3aaf2296c75ead2b0f4615e1382754def0dabf33f15456f461a8d3`.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The enlarged registration case verifies the lower-bounded native
TypeParameter key, covariant values and virtual get, indexed lookup
and defines through both Correspondence branches. Separate Ceylon
and typed Java consumers exercise real present and absent keys,
Map-to-Correspondence widening and retained Map calls. The targeted
registration and selected linkage control passed in 1m49s. Two
clean source exports recreated the same archive and all 521
authenticated payloads. Strict JAR and expanded-directory launches
passed for repaired and prior witnesses.

The immediate M238.6 comparison grew 9.5748197 seconds at the
wrapper, 2.849 in registration and 0.837 in selected linkage.
The round-one comparison grew 61.8790873 seconds at the wrapper,
with +10.926 in registration, +4.900 in the byte-identical
selected control and +45.680 summed in the other CLI command cases.
Unchanged CLI, JVM and checker case groups grew 44.664, 255.727
and 29.925 summed seconds, across overlapping tasks. The batch-wide
wrapper grew 164.1563501 seconds from M229. The two expanded CLI
cases account for 74.564 summed seconds. Peer controls and
cumulative detail are in
`build/m238-7/round-2/completion/timing.json`.

Three alternating matched pairs rebuilt and verified both exact
runtime archives and the unchanged selected artifact. The sum of
phase medians fell from 47.827518 to 47.170070 seconds, a change
of -0.657449 seconds. The separate Ceylon caller compile changed
-0.005838 and the typed Java compile changed -0.003586 seconds.
Strict typed JAR and directory timings changed +0.003808 and
+0.002291 seconds. The explicit source build and selected control
changed -0.167029 and -0.147866 seconds. The larger clean-run swing
did not reproduce in the matched pipeline. The repair adds its
verification to the existing compile and launch processes.
See `build/m238-7/round-2/matched phases/comparisons.json`.
[M238.7 round 2 evidence](milestone-238-7-registered-type-parameter-maps.md#2026-11-27-round-2-correspondence-repair)

Independent round 2 approved the verified input set and the
matched timing disposition. Fourteen strict replay cases passed.
The 103.348132 seconds above the normal cap remain recorded under
the authorized batch override.

## 2026-11-27 M236.11 clean validation

On Windows 11, Temurin 25.0.4.1+1 and Gradle 9.2.1, the frozen
clean offline wrapper exited 0 in 639.4516259 seconds, with CLI
last. All 28 tasks executed. All 694 previous IDs ran freshly and
passed, covering 99 CLI, 421 JVM and 174 typechecker cases. There
were zero failures, errors and skips. The batch override covers
9.4516259 seconds beyond the normal cap.

~~~powershell
.gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The existing registered case also verifies the live Items bag and
its canonical Empty and ArraySequence clones, original frequency
equality and long hash, and both native Generic list helpers with
real registered maps and a separate Ceylon library. The affected
registration and selected linkage control passed in 1m36s. Two
verified source exports produced identical 531-payload artifacts and
the strict current and predecessor replays passed.

The 1,132 frozen inputs match SHA-256
`d3eb65978d986111ef5f5a7f067684f832edaed90fa903b73872e27e4e4d6293`
at base `7fb6d3063db83bcc80ad3dbc98bb79f2e6a1b039`. Against approved
M238.7 the wrapper fell 93.8965061 seconds, registration 14.249 and
selected linkage 4.518. Unchanged CLI, JVM and typechecker case
groups fell 71.091, 300.661 and 45.734 summed seconds. The tasks
overlap. The cumulative M229 wrapper is 70.259844 seconds slower.
The two expanded CLI cases account for 55.797 summed seconds.
Peer and cumulative details are in
`build/m236-11/completion/timing.json`.

Three alternating matched pairs rebuilt both exact registered profiles
and the unchanged selected artifact. The sum of phase medians grew
0.129816 seconds, from 44.481828 to 44.611644. The registered source
build added 0.147323 seconds, the separate Ceylon caller added
0.026618 and typed javac added 0.051308. The strict two-loader launch
added 0.006657. The selected build took 0.057327 fewer seconds.
The added Items and list checks use the existing compiler, javac and
registration processes. The isolated measurements account for the
increment while the full suite's other case groups ran faster.
See `build/m236-11/matched phases/comparisons.json`.
[M236.11 implementation and validation](milestone-236-11-checked-map-items-and-generic-lists.md#2026-11-27-clean-validation-and-runtime-growth)

## 2026-11-28 M236.11 round 2 clean validation

On Windows 11, Temurin 25.0.4.1+1 and Gradle 9.2.1, the refrozen
clean wrapper exited 0 in 632.2412533 seconds, with CLI last.
All 28 tasks and all 694 previous IDs ran freshly. The 99 CLI,
421 JVM and 174 typechecker tests passed with no failures, errors
or skips. The batch override covers 2.2412533 seconds beyond cap.

~~~powershell
.gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The registration case now exercises both actual Generic list loops,
tuple Collection membership and traversal, and reference-preserving
shallow snapshots for definite native Integer and Character. The
established nullable Integer test retains null values and the original
references. The focused registration and selected control passed in
1m32s. The 1,132 frozen inputs match SHA-256
`acda5994b4cc6fc6f5b9b94047b866b0e623d9a45fb3f79aabb50735d985467b`
at base `7fb6d3063db83bcc80ad3dbc98bb79f2e6a1b039`.

The wrapper fell 7.2103726 seconds from round one, with registration
down 0.141 and selected linkage down 0.686. Compared with approved
M238.7, the wrapper changed -101.1068787 seconds, registration
-14.390 and selected linkage -5.204. Neither immediate comparison
triggered a screen. The cumulative M229 wrapper change remains
+63.0494714 seconds, including +54.970 summed seconds in the two
expanded CLI cases. The unaffected peer comparison and cumulative
detail are in `build/m236-11/round-2/completion/timing.json`.

Three alternating matched pairs reproduced both exact registered
products and the byte-identical selected control. The sum of phase
medians fell from 45.083029 to 44.801640 seconds, a change of
-0.281389 seconds. The registered source build changed -0.106039,
the separate Ceylon caller -0.081817 and typed javac -0.019559.
The typed JAR and directory runs changed -0.000835 and +0.011528.
The added witnesses share the existing verified compiler, javac and
registration runs. See
`build/m236-11/round-2/matched phases/comparisons.json`.
[M236.11 round 2 evidence](milestone-236-11-checked-map-items-and-generic-lists.md#2026-11-28-round-2-traversal-and-shallow-snapshots)

Independent round 2 approved the same frozen inputs, fourteen
replay cases and the matched timing disposition. The 2.2412533
seconds above the cap remain recorded under the batch override.

## 2026-11-28 M238.8 clean validation

On Windows 11, Temurin 25.0.4.1+1 and Gradle 9.2.1, the timed
clean offline wrapper exited 0 in 632.6773133 seconds and CLI
finished last. All 28 tasks ran freshly. The 694 unchanged test
IDs include 99 CLI, 421 JVM and 174 typechecker cases with zero
failures, errors or skips. The authorized batch override covers
2.6773133 seconds above the normal completion cap.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The existing registration case adds the original applied Interface,
four Generic getters, actual Type relations and same-loader native
instance membership in ordinary Ceylon, via a separate Ceylon library
and through a typed Java observer. It preserves both runtime forms and
the existing selected control. Four final focused cases passed in
1m33s. At base `111c142e643477cbc86822b708e8ca314834237b`, the
1,141 frozen inputs match SHA-256
`083ffc326686aba8f117e68a9c07f6b151fc3cac5698a8b6e73bc3200f255663`.

Since approved M236.11, the wrapper rose 0.436060 seconds and the
registered and selected cases fell 0.028 and 0.163 seconds. No immediate
threshold fired. The cumulative M229 wrapper change is +63.4855314
seconds. The two established expanded CLI cases account for +54.779
summed seconds. Unchanged CLI and JVM case groups had cumulative
median deltas of +0.056 and +0.0265 seconds. The projects and forks
overlap. See `build/m238-8/completion/timing.json`.

Two source-only builds reproduced the same 542-payload runtime. Three
alternating matched pairs reproduced that artifact, the predecessor
artifact and the unchanged selected control. The sum of phase medians
changed +0.082052 seconds, from 44.879382 to 44.961435. The registered
build, separate Ceylon, typed javac and two-loader launch added
0.079484, 0.092597, 0.025883 and 0.013981 seconds respectively.
Selected source building fell 0.048294 seconds. The timing isolates
the new witnesses without removing predecessor coverage. See
`build/m238-8/matched phases/comparisons.json`.
[M238.8 evidence](milestone-238-8-registered-applied-interface.md#2026-11-28-clean-validation-and-runtime-growth)

## 2026-11-28 M238.8 round 2 clean validation

On Windows 11, Temurin 25.0.4.1+1 and Gradle 9.2.1, the refrozen
wrapper exited 0 in 642.7891725 seconds. CLI finished last. All 28
tasks and 694 prior IDs ran freshly, covering 99 CLI, 421 JVM and
174 typechecker cases with no failures, errors or skips. The batch
override covers 12.7891725 seconds above the normal cap.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The registered case adds reciprocal List equality and hashes on seven
published owners, null membership through three caller routes, direct
and upcast Generic calls, inferred union, and inherited declaration
queries. Four focused cases passed in 1m32s. Eleven inputs changed
from round one. The 1,141 refrozen inputs at the same base match
SHA-256 `f10ac8bf671e460efc25f2cb99c95af79f59a0b882247d7fd1bd1869ebdcd74a`.

The wrapper increased 10.1118592 seconds from round one and 10.5479192
seconds from approved M236.11. Registration increased 2.348 and
2.320 seconds, while the selected control changed +0.201 and +0.038.
Other CompileCommand cases accounted for +6.613 summed seconds from
round one. No immediate threshold fired. The M229 cumulative wrapper
growth is 73.5973906 seconds, with +57.328 summed seconds in the
two established expanded CLI cases. See
`build/m238-8/round-2/completion/timing.json`.

Three alternating matched pairs used the exact approved and current
registered artifacts plus the unchanged selected control. Sum of phase
medians rose 0.196473 seconds, from 44.558786 to 44.755259. Explicit
source building changed +0.225029 seconds, separate Ceylon +0.002744,
typed javac -0.069965 and the strict two-loader witness +0.025457.
Two source builds reproduced all 542 indexed payloads and the current
and predecessor strict replays passed. See
`build/m238-8/round-2/matched phases/comparisons.json`.
[M238.8 round 2 evidence](milestone-238-8-registered-applied-interface.md#2026-11-28-round-2-repairs)

Independent round two approved the same frozen inputs, eleven strict
replays and the matched timing disposition. The 12.7891725 seconds
above the cap remain recorded under the batch override.

## 2026-11-28 M238.9 clean validation

On Windows 11, Temurin 25.0.4.1+1 and Gradle 9.2.1, the frozen
wrapper exited 0 in 718.3005001 seconds. All 28 tasks executed,
CLI finished last, and 694 existing test IDs passed freshly. The
totals were 99 CLI, 421 JVM and 174 typechecker with zero failures,
errors and skips. The overnight batch timing override covers
88.3005001 seconds above the normal cap.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The existing registration case adds real checked Class model
construction, actual native Character and Singleton invocation
through the registered model, named/count/type error handling,
Nothing incompatibility, two independent compiler routes and same
loader checks in both verified runtime forms. The final focused gate
passed in 1m48s. All 1,151 inputs at base
`0fb0c10569dfce9da3c53b4c2f34702ba6693cf6` match SHA-256
`a2b736dbb8c9bf429b548ab000b8505ad61478470183b507fb4be757973566c0`.

The wrapper rose 75.5113276 seconds since approved M238.8 and
149.1087182 seconds cumulatively since M229. The unchanged CLI
command cases outside the expanded registered and selected witnesses
rose 56.574 summed seconds. Unchanged CLI, JVM and typechecker
median case times grew 0.119, 0.4595 and 0.045 seconds. The registered
and selected cases grew 11.323 and 3.765 seconds. See
`build/m238-9/completion/timing.json` and
`build/m238-9/critical-path.log` for suites, task overlap and the
flagged unchanged cases.

Source-only builds and strict replays reproduced all 556 indexed
payloads, including 473 classfiles. Existing 456 predecessor
classfiles stayed byte identical and five changed owners preserved
prior public and protected descriptors. Both registered runtime
forms passed current and predecessor witnesses. Refer to the
[milestone evidence](milestone-238-9-registered-applied-class.md#2026-11-28-source-reproduction-and-strict-registration).

Three alternating matched pairs reproduced each exact registered
artifact and the byte-identical selected control. The sum of the
21 phase medians changed +0.068438 seconds (48.039211 to 48.107649).
The registered build changed +0.028950 seconds, separate Ceylon
+0.053430, typed javac +0.006395, the strict two-loader witness
+0.047253 and selected source building -0.069731. The matched
runs retain the original coverage. See the
[milestone timing record](milestone-238-9-registered-applied-class.md#2026-11-28-matched-timing-investigation).

Three further alternating pairs ran only the two unchanged cases
flagged by the immediate individual threshold. The exact Gradle test
methods ran freshly on current and predecessor compiler distributions.
Median Byte separate transport changed from 35.690 to 35.244 seconds
(-0.446) and common default bodies from 21.814 to 21.658 seconds
(-0.156). Each profile passed all three repetitions. The paired
wrapper median fell from 37.455978 to 37.089954 seconds. The control
logs, test XML and medians live in `build/m238-9/unchanged comparisons/`.
Both case-level clean increases disappear in the controlled comparison.

## 2026-11-28 M238.9 round 2 clean validation

The refrozen wrapper exited 0 in 776.2136795 seconds on Windows 11,
Temurin 25.0.4.1+1 and Gradle 9.2.1. The final focused gate passed
in 1m30s. All 28 clean tasks executed. CLI was last and all 694
existing IDs passed, including 99 CLI, 421 JVM and 174 typechecker,
with zero failures, errors and skips. The batch timing override
covers 146.2136795 seconds above the normal cap.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The existing registered case now distinguishes listed and explicitly
spread arguments, executes the actual Class variance guards, and checks
the exact unary native descriptor. The stricter statement and value
witnesses preserved both runtime forms and prior cases. Eleven inputs
changed from round one. At base `0fb0c10569dfce9da3c53b4c2f34702ba6693cf6`,
the 1,151 final inputs match SHA-256
`5c060b34425ef527db5e44e4ed840ed5255987337398f5dae7a16a6822247eca`.

The wrapper rose 57.9131794 seconds since round one and 133.4245070
since approved M238.8. The registered and selected cases increased
4.123 and 2.221 seconds from round one. Other unchanged CLI command
cases added 42.128 summed seconds, while the tail after that test
class grew 7.258 seconds. Unchanged CLI, JVM and typechecker cases
grew 49.361, 43.056 and 6.955 summed seconds. No individual threshold
fired versus round one. The cumulative wrapper increase since M229 is
207.0218976 seconds. The archived controls and final comparisons are in
`build/m238-9/round-2/completion/timing.json`.

Three alternating controlled pairs reproduced each round's exact
registered JAR and the same selected control. The 21 phase medians
totaled 48.397392 seconds in round one and 48.447089 in round two
(+0.049698). The registered source build changed -0.005025 seconds,
separate Ceylon +0.118513, typed javac +0.013265, strict two-loader
execution -0.010451 and selected source building -0.078660. All
published source/launch and authentication checks ran. The matched
phase delta is consistent with the broader clean variance. The
round-one comparison with accepted M238.8 independently measured
+0.068438 seconds. See
`build/m238-9/round-2/matched phases/comparisons.json`.

The preceding accepted comparison flagged the unchanged plain listed
variadic rejection, default-body and separate Byte cases. Three
alternating pairs against the accepted compiler measured +0.016 seconds
for listed variadic rejection (16.607 to 16.623) and +0.087 for default
bodies (20.719 to 20.806). The paired wrapper median fell 0.044809
seconds. All repetitions passed. The separate Byte case uses the
unchanged Float-aggregates profile and showed +0.396 seconds versus
round one. Its round-one matched control against the accepted profile
measured -0.446 seconds. The focused inputs, logs and XML are under
`build/m238-9/round-2/unchanged comparisons/`. Together with the
unchanged project groups and the registered phase comparison, the
controls account for the clean timing flags as run variation.

## 2026-11-28 M238.9 round 3 clean validation

The refrozen wrapper exited 0 in 733.3502989 seconds on Windows 11,
Temurin 25.0.4.1+1 and Gradle 9.2.1. The final focused gate passed
in 1m29s. All 28 clean tasks executed. CLI finished last and all
694 prior IDs passed freshly, including 99 CLI, 421 JVM and 174
typechecker, with zero failures, errors and skips. The batch
override covers 103.3502989 seconds above the normal cap.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The existing case checks stored native Character tuples, concrete
Singleton<Character>, ordinary widening to Character[], explicit
spread and unspread rejection through both caller families. Six
inputs changed from round two. The 1,151 final inputs at base
`0fb0c10569dfce9da3c53b4c2f34702ba6693cf6` match SHA-256
`c4f14fcd0fc0b5dfa27452d3fdc6499969085067e52edbb422c8db09a592772c`.

Against round two, the wrapper fell 42.8633806 seconds and the
registered and selected cases fell 2.501 and 1.126 seconds. Other
unchanged CLI command cases fell 32.642 summed seconds. No immediate
threshold fired. The wrapper increased 90.5611264 seconds from
approved M238.8 and 164.1585170 seconds from M229. The complete
comparisons are in `build/m238-9/round-3/completion/timing.json`.
[Round three evidence](milestone-238-9-registered-applied-class.md#2026-11-28-round-3-clean-validation)

Both 274-file source builds reproduce the exact round-two archive
and index. All 556 indexed payloads, including 473 classfiles,
verify. The strict stored-carrier matrix, prior JAR and directory
replays, and authentication refusals passed. See the
[round-three milestone record](milestone-238-9-registered-applied-class.md#2026-11-28-round-3-clean-validation).

Three alternating round-two and round-three pairs reproduced the
exact registered artifact and the unchanged selected control.
The sum of 21 phase medians fell from 48.805462 to 48.473646
seconds (-0.331816). Registered source building changed -0.163948
seconds, separate Ceylon -0.047654, typed javac -0.030008, strict
two-loader execution -0.024131 and selected source building
-0.102816. The ordinary typed Ceylon compile changed +0.045785.
No coverage was removed. The preceding Byte and default-body
growth signals are backed by the matched round-one and round-two
unchanged controls. See
`build/m238-9/round-3/matched phases/comparisons.json`.

Independent round three approved the frozen inputs, exact round-two
artifact reproduction, stored and typed caller probes, private argument
refusal, strict replays, predecessor ABI and the matched timing
disposition. The 103.3502989-second excess remains recorded under the
batch override.
[Review and closure](milestone-238-9-registered-applied-class.md#2026-11-28-closure)

## 2026-11-28 M236.12 clean validation

The frozen wrapper exited 0 in 719.3221604 seconds on Windows 11,
Temurin 25.0.4.1+1 and Gradle 9.2.1. The final focused gate passed in
1m19s. All 28 clean tasks executed. CLI finished last and all 694
prior IDs passed freshly, including 99 CLI, 421 JVM and 174
typechecker, with zero failures, errors or skips. The batch override
covers the 89.3221604-second excess above the normal cap.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The existing registered case now executes the original checked loops,
whole reference-array wrappers and restored module and dependency
reads through the ordinary and separate callers. The 1,157 final
inputs at base `9777232d69d399b56caa53312507c12dfba879f7` match
SHA-256 `0fee13e27add856a949e6a0cc28fe15bfeffc73f44354b7b7d438a2bebd001f2`.

Against closed M238.9 the wrapper fell 14.0281385 seconds. The
registered case fell 1.026 seconds and the unchanged selected case
fell 0.908 seconds. No immediate threshold fired. The wrapper is
150.1303785 seconds above M229. The inherited broad growth remains
visible in `build/m236-12/completion/timing.json`.
[M236.12 validation](milestone-236-12-checked-iterable-loops-and-reference-wrappers.md#2026-11-28-frozen-validation-and-runtime-growth)

Two source-only exports reproduce the same 560-payload runtime.
The strict JAR and directory witnesses and prior replay passed.
[Source reproduction](milestone-236-12-checked-iterable-loops-and-reference-wrappers.md#2026-11-28-source-reproduction-and-strict-replay)

Three alternating controlled pairs measured the 21 matched phases
at 48.206358 seconds for M238.9 and 48.699722 for M236.12
(+0.493365). The registered builder, ordinary Ceylon compile,
separate Ceylon compile, typed javac, packaging and strict typed
execution account for the largest new costs. The unchanged
selected artifact rebuilt byte-for-byte at +0.014823 seconds.
See `build/m236-12/matched phases/comparisons.json`.

## 2026-11-28 M236.12 round 2 clean validation

The refrozen wrapper exited 0 in 714.0621667 seconds on Windows 11,
Temurin 25.0.4.1+1 and Gradle 9.2.1. The final targeted CLI and JVM
gates passed in 1m21s. All 28 clean tasks executed. CLI finished
last and the same 694 IDs passed freshly, including 99 CLI, 421
JVM and 174 typechecker, with zero failures, errors or skips. The
batch override covers the 84.0621667 seconds above the normal cap.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The existing registered case now covers empty optional views and the
original Nothing assertion through mapped receivers and both caller
families. The 1,157-input manifest at base `9777232d69d399b56caa53312507c12dfba879f7`
matches SHA-256 `7cdd984363417f4aecbe8977689eb4fd6f619af59f5a633a686ef0a06486a134`.
Four compiler sources and one existing observer changed from round one.

The wrapper fell 5.2599937 seconds from round one and 19.2881322
seconds from closed M238.9. The registered case fell 0.679 and
1.705 seconds, and the unchanged selected case fell 0.135 and
1.043. No immediate or preceding-closed growth screen fired. The
wrapper remains 144.8703848 seconds above M229. See
`build/m236-12/round-2/completion/timing.json`.
[Round 2 evidence](milestone-236-12-checked-iterable-loops-and-reference-wrappers.md#2026-11-28-round-2-receiver-absence-repair)

The dual source builds authenticated 560 payloads and reproduced
the same runtime. Strict JAR and directory replays passed with the
actual receiver absence repair and prior profiles. Three matched
pairs moved the sum of 21 medians from 49.250712 to 48.875689
seconds (-0.375023). The selected archive rebuilt byte-for-byte.
See `build/m236-12/round-2/matched phases/comparisons.json`.

## 2026-11-28 M236.12 round 3 clean validation

The refrozen wrapper exited 0 in 716.4936865 seconds on Windows 11,
Temurin 25.0.4.1+1 and Gradle 9.2.1. The focused CLI and JVM gates
passed in 1m30s. All 28 tasks ran, CLI finished last, and all 694
prior IDs passed freshly (99 CLI, 421 JVM and 174 typechecker) with
zero failures, errors or skips. The batch override covers the
86.4936865 seconds above the normal cap.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The existing registered case checks actual Map.Items, the Java Map
and keys, StringBuilder and explicit Nothing precedence through the
shared checked absence path. The 1,157-input manifest SHA-256 at
`9777232d69d399b56caa53312507c12dfba879f7` is
`12d517beac92d06ea701600ba69bf7a31f387f28e6141ae7b4c2abf8e161bab6`.

Against round two and the closed M238.9 predecessor, wrapper
changes were +2.4315198 and -16.8566124 seconds. The registered
case changed +0.544 and -1.161 seconds. The unchanged selected
case changed +0.777 and -0.266. No immediate growth flag fired.
The cumulative wrapper remains +147.3019046 seconds against M229.
[Round 3 evidence](milestone-236-12-checked-iterable-loops-and-reference-wrappers.md#2026-11-28-round-3-collection-absence-repair)

Both fresh source builds reproduced all 560 authenticated payloads.
The strict registered and predecessor JAR and directory suites passed.
Across three alternating matched pairs the sum of 21 medians fell
from 50.757893 to 49.582367 seconds (-1.175526). The selected
control reproduced the same bytes. See
`build/m236-12/round-3/matched phases/comparisons.json`.

Independent round three approved the frozen candidate, strict live
and mapped Map.Items probes, native wrapper provenance, prior ABI and
growth disposition. The measured cap excess remains recorded under
the batch override.
[M236.12 closure](milestone-236-12-checked-iterable-loops-and-reference-wrappers.md#2026-11-28-closure)

## 2026-11-28 M238.10 clean validation

The frozen wrapper exited 0 in 635.8635426 seconds on Windows 11,
Temurin 25.0.4.1+1 and Gradle 9.2.1. The final integrated focused
gate passed in 1m12s. All 28 tasks executed and CLI finished last.
The same 694 IDs passed freshly (99 CLI, 421 JVM, 174 typechecker)
with zero failures, errors or skips. The batch override covers the
5.8635426 seconds above the normal cap.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The existing registered case checks both open Ceylon faces and the
native argument maps, lists and substituted hierarchy. The frozen
1,167-input manifest SHA-256 is
`509379b2e7f21539ea9c02838f4b273aa0c57e8c79d90954f338b5afeae535e8`
at base `f661efa660becdce0fdea3333ff1c83b25036803`.

The wrapper fell 80.6301439 seconds from M236.12, the registered
case fell 11.750 and the unchanged selected case fell 4.495. The
cumulative wrapper remains 66.6717607 seconds above M229. See
`build/m238-10/completion/timing.json`.

Three alternating matched pairs reproduced both profile archives
and the unchanged selected artifact. The sum of 21 phase medians
rose 0.443251 seconds. Registered source building accounted for
0.234392, two authenticated typed launches 0.066284, combined
expanded launch 0.064140 and typed javac 0.061065. The unchanged
selected control fell 0.092006. The new Ceylon and Java witnesses
add open nominal and hierarchy observations to the existing
profiles and preserve the prior checks. The broader cumulative
clean increase remains centered in the two expanded CLI cases.
[Milestone evidence](milestone-238-10-registered-open-nominal-types.md#2026-11-28-frozen-validation-and-runtime-growth)

## 2026-11-28 M238.10 round two clean validation

The same clean offline wrapper exited 0 in 656.9986704 seconds
on the same JDK and worker configuration. All 28 tasks ran and
CLI finished last. All 694 prior IDs passed freshly (99 CLI,
421 JVM, 174 typechecker), with zero failures, errors or skips.
The batch override covers the 26.9986704 seconds over the cap.
The 1,167-input manifest SHA-256 is
`5ae932f732872324298d02d40f19bb66663fef11d5ede66d14ad143f952d2f53`.
The existing registered case adds ordinary and separate Ceylon
nullable guards and the direct native variable identity check.

The round-one wrapper comparison increased 21.1351278 seconds
and triggered the growth review. Other unchanged cases in the
CLI compile-command class explain 14.441 summed seconds, and the
registered and selected cases rose 3.719 and 0.963 seconds. The
wrapper fell 59.4950161 seconds from closed M236.12. The inherited
cumulative wrapper difference from M229 is +87.8068885 seconds.

The three alternating matched pairs reproduced both round artifacts
and the unchanged selected archive. The sum of 21 phase medians
fell 0.034272 seconds. The registered source builder changed
−0.078377, selected build −0.084632, separate Ceylon compile
−0.003317, typed javac −0.009037 and paired typed launches
+0.014118. The clean increase did not recur in those matched
phases. The medians were reconstructed from all completed samples
after correcting stale round labels in the summary script.

Independent round two approved the exact frozen candidate. The
reviewer recomputed −0.0342725 seconds from the completed timing
samples and confirmed 25 successful strict executions and 26
expected refusals across the repaired and predecessor cases.
[Milestone closure](milestone-238-10-registered-open-nominal-types.md#2026-11-28-closure)

## 2026-11-28 M239.1 round one clean validation

The offline clean wrapper exited 0 in 644.7342855 seconds on
Windows 11, Temurin 25.0.4.1+1 and Gradle 9.2.1. All 28 tasks
executed and CLI finished last. The same 694 IDs passed freshly
(99 CLI, 421 JVM, 174 typechecker), with no failures, errors or
skips. The batch override covers the 14.7342855 seconds over the
cap. The 1,167-input manifest SHA-256 is
`082fe199f8a781dd5bc502cf571ee4ab2dc8d3cae5b29b4f349fd29384cc24d1`.

The wrapper fell 12.2643849 seconds from M238.10. The expanded
registered case rose 4.315 after adding two verified-source
refusals. The unchanged selected case fell 0.730 and the other
CompileCommandTest cases fell 14.040 summed seconds. The cumulative
wrapper difference from M229 remains +75.5425036 seconds.
[Milestone evidence](milestone-239-1-registered-mixed-source-allocation.md#2026-11-28-round-one-frozen-validation)

## 2026-11-28 M239.1 round two clean validation

The same offline clean command and environment executed all 28
tasks and exited 0 in 642.3639008 seconds. CLI finished last and
all 694 prior IDs passed freshly (99 CLI, 421 JVM, 174 typechecker),
with zero failures, errors or skips. The batch override covers the
12.3639008-second excess. The 1,167-input manifest SHA-256 is
`9638057d6f0dae68d5bbd7ee488a68b02fd7867a6110a68d865748800b2f9580`.

The wrapper fell 14.6347696 seconds from M238.10 and 2.3703847
seconds from round one. The expanded registered case ran in
84.373 seconds and the unchanged selected case ran in 26.371.
The wrapper remains 73.1721189 seconds above M229. The reused
JVM case now exercises the native source plan and selected staged
provider refusals. Three alternating matched pairs preserved both
archive profiles and showed a −0.098171-second sum of 21 phase
medians, including −0.067687 on the registered build, +0.011340
on the selected build and −0.041522 on the pair of authenticated
typed launches.

The new missing and changed native input refusals took 3.277501 and
2.595037 seconds in the standalone replay. Independent round two
approved this exact candidate, its selected-plan provider checks
and the matched timing disposition.
[Milestone closure](milestone-239-1-registered-mixed-source-allocation.md#2026-11-28-closure)

## 2026-11-28 M236.13 clean validation

The offline clean wrapper passed 694 fresh checks (99 CLI, 421 JVM,
174 typechecker) in 661.807657 seconds with no failures, errors or
skips. CLI finished last and all 28 tasks executed. The authorized
batch override covers 31.807657 seconds above the cap. The exact
1,175-input SHA-256 is
`6be8f073604aaf9dae7fecc23d587c53d3321537d48f8418d7c85342a8acb683`.
The existing registered case adds the original cardinality, native
enumerations and fully supplied String.split witnesses.

The wrapper increased 19.4437562 seconds from M239.1, opening a
growth investigation. The registered case increased 7.932 seconds
and the unchanged selected case increased 1.695. The other
CompileCommandTest cases increased 10.848 summed seconds. The
cumulative wrapper difference from M229 remains +92.6158751 seconds.
[Milestone evidence](milestone-236-13-checked-iterable-cardinality.md#2026-11-28-frozen-validation)

## 2026-11-28 M236.13 round 2 clean validation

The refrozen clean offline run passed the same 694 fresh test IDs
(99 CLI, 421 JVM, 174 typechecker) in 634.9003772 seconds with
zero failures, errors or skips. All 28 tasks executed and CLI
finished last. The authorized batch override covers 4.9003772 seconds.
The identical before and after 1,175-input manifest SHA-256 is
`c9a9e35c04737b54098042dd3a875f0f55900acb88f6bff6de79235f8b582d3c`.
The registered test adds named String.split evaluation order, a native
inferred bound enumeration tail and exact Nothing-to-Null public
transport. Compared with M239.1, the wrapper fell 7.4635236 seconds,
registered increased 0.391 and selected increased 0.060. The other
CLI group fell 6.935 summed seconds. The cumulative M229 screens
still show +65.7085953 for the wrapper, +51.671 for registered and
+12.610 for selected.
[Round 2 evidence](milestone-236-13-checked-iterable-cardinality.md#2026-11-28-round-2-repair)

## 2026-11-28 M236.13 round 3 clean validation

The same offline command passed all 694 fresh test IDs (99 CLI,
421 JVM, 174 typechecker) with no failures, errors or skips in
657.048942 seconds. All 28 tasks executed and CLI finished last.
The batch override covers 27.048942 seconds. Before and after
1,175-input manifest SHA-256 is
`393c9c0751cf002dab46ea617011baa65769533cf63956cde0d2ad54f3c185b2`.

The existing registered case now covers checked immutable alias
chains, actual-to-formal carrier propagation, mixed return arms,
retention of the typed private producer, and a stored exact split
predicate. Against closed M239.1 the wrapper increased 14.6850412
seconds, registered 4.574 and selected 1.017. Other unchanged CLI
cases increased 8.392 summed seconds. Historical M229 comparisons
show +87.8571601, +55.854 and +13.567 respectively.
[Round 3 evidence](milestone-236-13-checked-iterable-cardinality.md#2026-11-28-round-3-repair)

## 2026-11-28 M236.13 round 4 clean validation

The same offline command passed the same 694 fresh test IDs
(99 CLI, 421 JVM, 174 typechecker) with no failures, errors or
skips in 658.927699 seconds. All 28 tasks executed and CLI was last.
The authorized batch override covers 28.927699 seconds. The exact
before and after 1,175-input manifest SHA-256 is
`18e43a9c92422b18b4708a2101ae6537af944df299715104e69af1145e719a3c`.

The existing registered test now retains the private ordinary helper
and local map routes and checks the located public/private mixed
diagnostic. Against M239.1 the wrapper increased 16.5637982 seconds
(2.58%), registered 2.798 and selected 0.269. Other unchanged CLI
cases increased 12.063 summed seconds. Compared with round 3, the
wrapper increased 1.878757 seconds and registered decreased 1.776.
Historical M229 comparisons show +89.7359171, +54.078 and +12.819
respectively.
[Round 4 evidence](milestone-236-13-checked-iterable-cardinality.md#2026-11-28-round-4-repair)

## 2026-11-28 M236.13 round 5 clean validation

The same clean offline command passed the same 694 fresh test IDs
(99 CLI, 421 JVM, 174 typechecker) with no failures, errors or skips
in 646.253011 seconds. All 28 tasks executed and CLI finished last.
The authorized batch override covers 16.253011 seconds. The exact
before and after 1,175-input manifest SHA-256 is
`bf23b63261a1dc38c47df0e4fb21e47f4e735382642a1ed0b33b3c72671496a5`.

The existing registered case adds ordinary traversal of split, bound
spread and already native Integer producers through the actual public
cursor. It also covers break, exhaustion and a live null element.
Compared with M239.1, the wrapper increased 3.8891102 seconds,
registered 2.729 and selected decreased 0.108. The other unchanged
CLI group rose 2.077 summed seconds. Historical M229 differences
are +77.0612291, +54.009 and +12.442 respectively.

Three interleaved pairs compared 21 matched phases. Their summed
medians rose 0.470345 seconds (47.025224 to 47.495568). The separate
2.705333-second median for the new required located refusal explains
most of the expanded registered case difference. The matched
selected source build rose 0.034234 seconds and generated the same
archive. Coverage stayed active.
[Round 5 evidence](milestone-236-13-checked-iterable-cardinality.md#2026-11-28-round-5-repair)

Independent round five approved the exact frozen candidate, the
strict runtime and predecessor checks, and the measured growth
disposition.
[Milestone closure](milestone-236-13-checked-iterable-cardinality.md#2026-11-28-closure)

## 2026-11-28 M239.2 clean validation

Round one passed the same 694 fresh checks in 661.0627533 seconds.
Independent review requested direct occurrence fixes before further
replay. The refrozen round-two command passed the same 694 IDs
(99 CLI, 421 JVM, 174 typechecker) with no failures, errors or
skips in 643.52561 seconds. All 28 tasks executed and CLI
finished last. The batch override covers 13.52561 seconds.
The exact before and after 1,177-input manifest SHA-256 is
`0f58b5388eace7628ab82b40aa1a9a29de9d6414f3cc1f6d63626e92e9f4aceb`.

The existing registered case now checks complete graph accounting,
the exact checked-call and operator occurrences, and normal
allocation receipts without changing the selected archive. Against
M236.13, wrapper time fell 2.727401 seconds, registered rose
0.367 and selected fell 0.162. Other unchanged CLI cases fell
3.080 summed seconds. Cumulative differences from M229 are
+74.3338281 wrapper, +54.376 registered and +12.280 selected.

Three interleaved pairs found a +0.3692572-second increase in the
sum of medians across 22 shared phases. The registered source build
including inspection rose 0.486808 seconds. The unchanged selected
source build fell 0.034848. Compiling the new inspection witness
took a separate median of 0.5803645 seconds. The expanded case
keeps all earlier behavior checks.
[Milestone evidence](milestone-239-2-complete-target-allocation-accounting.md#2026-11-28-round-2-repair)

Independent round two approved the frozen receipts, the exact prior
registered runtime, the strict replays and the measured growth.
[Milestone closure](milestone-239-2-complete-target-allocation-accounting.md#2026-11-28-closure)

## 2026-11-28 M236.14 clean validation

The clean offline wrapper on Windows 11 with Temurin 25.0.4.1+1
and Gradle 9.2.1 passed 694 fresh test IDs (99 CLI, 421 JVM,
174 typechecker) with no failures, errors or skips in 706.0386753
seconds. All 28 tasks executed and CLI finished last. The authorized
batch override covers 76.0386753 seconds. The 1,179 executable
input records match the working tree and staged blobs at SHA-256
fca376a9229f3c7b0e977ad49a0ab1e31232d6f8b986f83db27ce7009a31e306.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The existing registered CLI case adds the checked Iterable companion,
19 native forwarding slots, live native witnesses, verified nullable
Character traversal and the real Tuple Iterable parent. The existing
JVM case adds receiver-aware dispatch proof and allocation controls.
No test IDs changed. Rounds one through three passed the full suite,
and independent proof review required a repair in each round.

Against M239.2, the wrapper rose 62.5130653 seconds, registered
rose 11.205, selected rose 3.446 and other compile-command tests
rose 44.828 summed seconds. The unchanged JVM and typechecker
groups also rose. Cumulative M229 deltas are +136.8468934 seconds
wrapper, +65.581 registered and +15.726 selected. Three pairs of
23 isolated phases measured +0.3019771 seconds in summed phase
medians, including +0.2312748 for the verified registered source
build, +0.0444583 separate Ceylon compilation and -0.0403368
for the unchanged selected build. The paired conditions did not
reproduce the broad clean increase.
[Milestone evidence](milestone-236-14-checked-iterable-companion-dispatch.md#2026-11-28-round-4-validation)

Independent round four approved the exact frozen candidate, strict
current and prior replays, and matched timing disposition.
[Milestone closure](milestone-236-14-checked-iterable-companion-dispatch.md#2026-11-28-closure)

## 2026-11-28 M236.15 clean validation

On Windows 11 with Temurin 25.0.4.1+1 and Gradle 9.2.1, the
offline clean wrapper ran all 28 tasks and passed 694 fresh
test IDs (99 CLI, 421 JVM, 174 typechecker) with no failures,
errors or skips in 694.1336004 seconds. CLI finished last.
The authorized batch override covers 64.1336004 seconds.
The 1,181 executable input records match working and staged
SHA-256 a88e99273ec416e0f6a70f74683bb919f47cd09991fe6c13c5d360ae036c491f.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The existing registered CLI case now checks three real native
Correspondence operations on each of Array and String, their
two reified accessors, live optional lookups and ordinary and
separate caller boundaries. Existing Map, Iterable, private
Array and registered metamodel cases stay active. There are
no test ID changes. Independent review requested Array carrier
repairs following the first two clean runs.

Against M236.14, the wrapper fell 11.9050749 seconds, registered
fell 2.040, the unchanged selected case fell 0.941 and other
compile-command cases fell 7.536 summed seconds. Cumulative M229
deltas are +124.9418185 wrapper, +63.541 registered and +14.785
selected. Three interleaved pairs across 23 isolated matched phases
measured -0.0786376 seconds in the summed phase medians.
[Milestone evidence](milestone-236-15-checked-correspondence-companion-dispatch.md#round-3-validation)

Independent round three approved the exact candidate and verified
the maintained native and prior calls in strict relocated forms.
[Milestone closure](milestone-236-15-checked-correspondence-companion-dispatch.md#2026-11-28-closure)

## 2026-11-28 M236.16 checked SearchableList fixed-index search

The final frozen clean offline check used Windows 11 and Temurin JDK
25.0.4.1+1, this exact command from the standalone root and four workers.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Exit 0 in 702.2619326 seconds with 28 freshly executed tasks and CLI finishing
last. CLI 99, JVM 421 and typechecker 174 made 694 identical passing IDs with
zero failures, errors and skips. The batch timing authorization applies.
Coverage adds the checked fixed-index defaults and receiver proof, genuine
native Array and String fast and fallback dispatch, stored and forwarded
canonical Empty, nullable and boxed storage, and strict ordinary and
separately compiled callers inside the existing test IDs.

Against M236.15 the wrapper moved +8.1283322 seconds, expanded registration
+1.394, selected +1.016 and other command cases together +5.702. Against M229,
the respective cumulative increases are +133.0701507, +64.935, +15.801 and
+47.345. The three 23-phase interleaved pairs moved -0.0308328 in summed
medians. The source rebuild moved -0.062883, separately compiled callers
+0.041353 and typed observer javac +0.007770. The unchanged selected build
moved +0.010137 with byte-identical output. Raw timing attribution remains
in build/m236-16/completion and build/m236-16/matched phases.

Round one had passed 694 at 719.4462506 seconds under the same override.
Independent review required stored/forwarded Empty and actual staged
receiver verification. The resulting round two repeats the full clean
suite and both relocated source exports, preserving archive bytes.
[Milestone evidence](milestone-236-16-checked-searchable-list-includes-at.md)

Independent round two approved the exact frozen manifest and both retained
receiver and canonical Empty paths.
[Closure](milestone-236-16-checked-searchable-list-includes-at.md#2026-11-28-closure)


## 2026-11-28 M236.17 checked SearchableList inclusion ranges

Windows 11 and Temurin JDK 25.0.4.1+1 executed this wrapper command from the
standalone root.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Exit 0 in 627.5940168 seconds with all 28 tasks fresh and CLI last. CLI 99,
JVM 421 and typechecker 174 made 694 identical passing IDs with zero
failures, errors and skips. The run finished within the 630-second gate.
Existing tests now exercise checked range arithmetic and early exit, native
Array and String overloads, canonical Empty, null and boxed results, both
cursor directions with different overflow behavior, and real ordinary and
separate callers in both strict layouts.

Against M236.16 the wrapper moved -74.6679158 seconds, expanded registration
-14.452, selected linkage -4.759 and other command cases together -51.964.
Against M229 the corresponding cumulative values are +58.4022349, +50.483,
+11.042 and -4.619. Three interleaved 23-phase pairs moved +0.0607473 seconds
in summed medians. The explicit source build moved +0.004229, separate caller
compilation +0.051840 and the unchanged selected peer +0.001848 with exact
previous bytes. The clean wrapper improvement did not recur in matched
phases. Raw timing is in build/m236-17/completion and build/m236-17/matched
phases. Independent round one approved the exact frozen manifest.
[Milestone closure](milestone-236-17-checked-searchable-list-inclusion-ranges.md#2026-11-28-closure)

## 2026-11-28 M237.10 native exceptions and stack traces

Windows 11 and Temurin JDK 25.0.4.1+1 executed the wrapper from the standalone
root.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Exit 0 in 639.4230264 seconds under the approved batch timing override.
All 28 tasks executed with CLI last. CLI 99, JVM 421 and typechecker 174
made 694 passing IDs with zero failures, errors and skips. Existing
coverage adds genuine checked throws and catches, the original callback and
default stack writers, both registered layouts and a typed Java witness.

Against M236.17 the wrapper moved +11.8290096 seconds, registered linkage
+1.530, selected linkage +0.481 and the remaining CompileCommand cases
+8.706 together. Against M229 the corresponding cumulative values are
+70.2312445, +52.013, +11.523 and +4.087. Three interleaved 23-phase pairs
moved +0.0898919 seconds in summed medians, including +0.024359 for source
build, +0.075657 for ordinary Ceylon compilation and +0.037920 for separate
caller compilation. Selected source build moved -0.046355 with exact
previous output. Raw comparisons are in `build/m237-10/completion` and
`build/m237-10/matched phases`.
[Milestone evidence](milestone-237-10-complete-native-exceptions-and-stack-traces.md)

Independent round 1 approved the exact 1,190-input manifest and the
bounded ordinary and separate writer, cause and suppression paths.
[Milestone closure](milestone-237-10-complete-native-exceptions-and-stack-traces.md#2026-11-28-closure)

## 2026-11-28 M236.18 checked Iterable predicate streams

Windows 11 and Temurin JDK 25.0.4.1+1 executed the standalone wrapper.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Round two exited successfully in 632.2051459 seconds under the batch
timing override. All 28 tasks ran, with CLI last. CLI 99, JVM 421 and
typechecker 174 passed all 694 existing test IDs. Coverage adds the
four checked predicate streams and the native refinements, typed
private aliases and helpers, and the separate plain and wider-reified
callback paths in both verified layouts.

The clean wrapper moved -7.2178805 seconds from M237.10. Registered
linkage moved -0.718 seconds to 84.388 and selected linkage +0.902 to
26.246. Remaining command cases took 470.779 seconds together, down
6.472. Against M229 the wrapper moved +63.0133640, registered
linkage +51.295, selected linkage +12.425 and the other command cases
-2.385. The cumulative threshold remains concentrated in the two
linkage tests. Raw suite and timing evidence is in
`build/m236-18/round-2/completion`.
[Milestone evidence](milestone-236-18-checked-iterable-predicate-streams.md)

Round three used the same command and completed on 29 November in
631.3652144 seconds under the batch timing override. CLI finished
last. All 28 tasks ran and the same 694 IDs passed. The integrated
ordinary fixture now executes private filter and map results,
comprehensions, inherited null-handling views and a closed helper's
exact private formal, along with the earlier alias and result paths.
The clean wrapper, registered linkage, selected linkage and remaining
command cases moved -8.0578120, +0.310, -0.677 and -8.340 seconds
against M237.10. Their cumulative changes against M229 were
+62.1734325, +52.323, +10.846 and -4.253 seconds.
Raw suite and timing evidence is in `build/m236-18/completion`.

Round four ran the same clean command on 29 November in 721.714109
seconds with the batch timing override. CLI finished last and all
694 IDs passed. The integrated case now exercises finite private
filter with fold, finite private comprehension with filter, checked
local assignments, and public finite predicate demand. The wrapper
grew by 82.2910826 seconds against M237.10. Registered linkage grew
16.498 seconds, selected linkage 4.285 and other command cases
55.962 together. The unchanged typechecker and JVM checks also
completed later than in round three. Fresh raw evidence is in
`build/m236-18/completion`. Round three is archived under
`build/m236-18/round-3/completion`.

Three interleaved pairs across 23 matched phases moved +0.5982865
seconds in summed medians. The exact selected artifact build moved
+0.006257 seconds, the registered source build -0.049564, ordinary
caller compilation +0.316875 and separate caller compilation
+0.230712. Strict typed launch medians changed by +0.002484
seconds for the JAR and +0.000427 for the expanded directory.
The ordinary compile includes the restored private forms and the
public finite cases, and the separate compile includes all four
checked predicate entries. The clean-run 16.498-second linkage
increase did not recur in these paired phases. The clean wrapper's
cumulative +152.5223271 seconds against M229 includes +68.511 in
registered linkage, +15.808 in selected linkage and +60.049 in the
remaining command cases. The unchanged CLI, JVM and typechecker
cohorts all ran longer in the round-four clean run. Raw matched
measurements are in `build/m236-18/matched phases`.

The cumulative JVM flags include binary inventory and collision
coverage. Their respective clean times were 11.516 and 4.551 seconds
at M229, 12.279 and 8.878 at M237.10, and 16.675 and 12.054 in round
four. Round three measured 12.091 and 8.542 against the same
reproduced runtime bytes. The current round retained both tests
and the same scoped publication checks.

Independent round four approved the exact 1,197-input candidate and
its current and predecessor controls.
[Milestone closure](milestone-236-18-checked-iterable-predicate-streams.md#2026-11-29-closure)

## 2026-11-29 M236.19 checked Iterable views

Windows 11 and Temurin JDK 25.0.4.1+1 ran the same clean wrapper in both
rounds.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Round one passed in 703.2076404 seconds. Independent review found faults in
immutable saved view transport, an explicit null separator and late scoped
outer endpoints. The repaired round passed in 704.4896053 seconds under the
batch timing override. CLI finished last. All 28 tasks and the same 694 test
IDs ran, with 99 CLI, 421 JVM and 174 typechecker passes. The integrated case
adds real checked views, original native dispatch and Unicode Array/String
paths. The repaired fixtures cover saved aliases, nullable endpoints, null
separators and scoped JVM outer receivers.

Against M236.18, the repaired clean wrapper moved -17.2245037 seconds.
Registered linkage moved from 101.604 to 101.418 seconds and selected
linkage from 29.629 to 29.284. The other command cases moved from 533.213
to 518.983 seconds. There were no marginal case flags. Relative to M229,
the wrapper moved +135.2978234 seconds. Registered linkage, selected linkage
and the remaining command cases moved +68.325, +15.463 and +45.819 seconds.
The cumulative binary inventory and collision cases remain flagged. Their
times moved from 16.675 and 12.054 seconds at M236.18 to 16.962 and 11.468
in the repaired run. Raw runs and comparison data are in
`build/m236-19/completion` and `build/m236-19/round-2/completion`.
[Milestone evidence](milestone-236-19-checked-iterable-indexed-paired-interpose-by.md)

Three interleaved pairs across 23 matching phases moved +0.3448911 seconds
in summed medians. The registered and selected source builds moved -0.3192008
and -0.0978359 seconds. Ordinary and separate Ceylon caller compilation moved
+0.1556779 and +0.2463625, and the typed Java observer compile moved
+0.0352282. The strict typed JAR and expanded directory moved -0.0029502 and
+0.0029526 seconds. The dual-loader observer moved +0.0243610. The newly
compiled views and assertions add work at the measured caller and witness
phases. Raw samples and phase medians are in
`build/m236-19/round-2/matched phases`.

Independent round two approved the exact 1,203-input candidate after
replaying the repaired carriers, nullable views and scoped endpoints in both
layouts and checking the same private behavior on the predecessor.
[Milestone closure](milestone-236-19-checked-iterable-indexed-paired-interpose-by.md#2026-11-29-closure)

## 2026-11-29 M236.20 checked nested Iterable producers

Windows 11 and Temurin JDK 25.0.4.1+1 ran the same clean wrapper in both
rounds.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Round one passed in 701.271278 seconds. Independent review found compiler
transport failures in named, conditional and empty collectors and a mixed
private/native chain. The repaired candidate passed in 697.8893226 seconds
under the batch timing override. All 28 tasks ran and CLI finished last.
The same 694 tests passed, with 99 CLI, 421 JVM and 174 typechecker cases.
The expanded registration case exercises the checked nested operations,
genuine native forwarding and the repaired ordinary and separate callers.

The clean wrapper moved -6.6002827 seconds against M236.19. Registered
linkage moved from 101.418 to 101.937 seconds, selected linkage from 29.284
to 28.819, and the other 97 CLI cases from 552.193 to 545.611 summed JUnit
seconds. The 418 unchanged JVM controls moved from 1,024.621 to 1,025.993
seconds with median delta zero, and the 174 checker cases from 151.513 to
151.202. The immediate comparison has no growth flags.

Against M229 the wrapper is +128.6975407 seconds. Registered and selected
linkage moved by +68.844 and +14.998 seconds after adding the registered
source builds, linked callers and strict launch coverage across the batch.
The cumulative JVM binary inventory and collision controls are +6.109 and
+7.655 seconds. They still exercise genuine compiler output and failed
publication. The raw data are in `build/m236-20/completion` and
`build/m236-20/round-2/completion`.
[Milestone evidence](milestone-236-20-checked-iterable-nested-producers.md)

The three interleaved pairs across 23 phases moved +0.5749532 seconds in
summed medians. Registered source production moved +0.1014488 seconds and
selected source production -0.0414400. Ordinary and separate Ceylon caller
compilation moved +0.2154338 and +0.2574371. Typed Java compilation moved
+0.0091458, and the two-loader witness moved +0.0551287. Strict typed JAR
and directory launches moved -0.0009951 and -0.0616082. The effort to compile
the added nested paths and caller regressions accounts for the observed
increase. Both exact layouts and predecessor checks remain in the test.
Raw phase samples are in `build/m236-20/round-2/matched phases`.

Independent round two approved the exact 1,209-input candidate after
verifying the repaired collector ABI and predecessor private behavior.
[Milestone closure](milestone-236-20-checked-iterable-nested-producers.md#2026-11-29-closure)


## 2026-11-29 M236.21 checked Iterable accumulators

Windows 11 and Temurin JDK 25.0.4.1+1 ran the same completion command in
both rounds.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Round one passed in 699.0742896 seconds. Independent review found that the
new max lost a widened receiver's actual absence, a Comparison singleton
could not cross the inline callback slot, and an ordinary forwarding helper
sent its actual lambda through the wrong callable carrier.

The round-two wrapper exited zero in 703.6969816 seconds under the batch
timing override. All 28 tasks ran and CLI finished last. The same 694 tests
passed, with 99 CLI, 421 JVM and 174 typechecker cases. The registered case
covers actual receiver absence, inline Comparison, forwarded callbacks and
standalone compiled callers alongside checked fold, scan and max, native
forwarders, and prior private fold.

The clean wrapper moved +5.8076590 seconds against M236.20 and +4.6226920
against round one. Registered linkage moved from 101.937 to 102.691 seconds
against M236.20 and from 102.643 in round one. Selected linkage moved from
28.819 to 29.086 seconds. The other 97 CLI cases moved from 545.611 to
550.785 summed JUnit seconds. The unchanged JVM group moved from 1,025.993
to 1,019.430 seconds. The immediate comparison has no growth flags.

The cumulative M229 wrapper delta is +134.5051997 seconds. Registered and
selected linkage are +69.598 and +15.265 seconds. These cases now include
authenticated source production, separate compilation and strict registered
launches. The cumulative JVM binary inventory and collision screens are
+5.792 and +6.408 seconds. They continue to exercise genuine compiler
output and failed publication. Exact inputs, XML and raw comparisons are in
`build/m236-21/completion` and `build/m236-21/round-2/completion`.
[Milestone evidence](milestone-236-21-checked-iterable-accumulators.md)


Three interleaved pairs across 23 matched phases moved from 55.7498401 to
56.1448111 seconds in summed medians, a +0.3949710-second difference.
Registered and selected source production moved +0.1221629 and +0.0526833.
The ordinary checked caller and separate Ceylon caller compilation moved
+0.1851380 and +0.3480572, where the accumulator paths and regressions add
work. Typed Java compilation moved +0.0107189. Strict typed JAR and directory
launches moved -0.0059965 and -0.0015542, and the two-loader witness moved
-0.0005964. The matched increases concentrate in source production and
caller compilation. The clean wrapper also shows +5.174 summed JUnit
seconds across the 97 other CLI cases. All raw phase samples and the
comparison are under `build/m236-21/round-2/matched phases`.


Independent round two approved the exact 1,215 frozen inputs, with the repaired
ordinary and separate callback paths, genuine receiver absence, existing
private fold, and both registered layouts. Native Tuple.max remains open.
[Milestone closure](milestone-236-21-checked-iterable-accumulators.md#2026-11-29-closure)


## 2026-11-29 M236.22 checked Iterable tables

Windows 11 and Temurin JDK 25.0.4.1+1 ran the offline completion command.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited zero in 699.6742418 seconds under the batch timing
override. All 28 tasks ran and CLI finished last. The same 694 IDs passed,
with 99 CLI, 421 JVM and 174 typechecker tests. The registered case adds
checked distinct, tabulate and group, their genuine native forwarders,
mapped lookups with present null and different applied keys, typed
sequence access, and ordinary and independent Ceylon callers.

The wrapper moved -4.0227398 seconds from M236.21, with registered
linkage at 103.190 seconds (+0.499), selected linkage at 28.688 (-0.398)
and the other 97 CLI cases at 545.213 summed JUnit seconds (-5.572).
The unchanged JVM group moved from 1,019.430 to 1,026.879 summed seconds,
with median delta +0.002. No immediate growth flag opened.

Against M229 the wrapper is +130.4824599 seconds. Registered and selected
linkage move by +70.097 and +14.867 seconds after the batch's source builds,
separate call sites and strict launch coverage. The cumulative JVM inventory
and collision screens are +5.917 and +6.927 seconds. Both continue to
exercise genuine compiler outputs and publication refusal. Exact inputs,
XML and raw comparisons are in `build/m236-22/completion`.
[Milestone evidence](milestone-236-22-checked-iterable-distinct-group-tabulate.md)


The second round fixed genuine applied key checks, separate nullable group
access, and stored heterogeneous Tuple distinct. It passed the same wrapper
and all 694 tests in 693.5903291 seconds under the batch timing override.
All 28 tasks ran and CLI finished last. The suite moved -10.1066525
seconds from M236.21 and -6.0839127 from round one. Registered linkage
moved from 102.691 to 102.367 seconds from M236.21. Selected linkage
moved from 29.086 to 28.689. The other 97 CLI cases moved from 550.785
to 541.212 summed JUnit seconds. The immediate comparison found no growth
flags.

The cumulative M229 wrapper difference is +124.3985472 seconds. Registered
and selected linkage are +69.274 and +14.868 seconds. The unchanged JVM
inventory and collision controls are +5.676 and +7.116 seconds. The
updated manifest, XML and comparisons are in
`build/m236-22/round-2/completion`.


Round three passed all 694 tests in 697.7556465 seconds under the override.
It resolved the nullable applied key and stored optional group witnesses.
Independent review found that direct Type keys still needed to project
their physical implementation onto the checked interface.

Round four passed all 694 of the same test IDs in 696.6741368 seconds
under the batch timing override. All 28 tasks ran and CLI finished last.
The registered case includes the actual Type-read projection and the
unrecognized implementation refusal along with nested applied keys and
the separate group and Tuple checks. The wrapper moved -7.0228448 seconds
from M236.21 and -1.0815097 from round three. Registered linkage moved
102.691 to 102.529 seconds against M236.21, selected linkage moved
29.086 to 28.550, and the other 97 CLI cases moved 550.785 to 543.233
summed JUnit seconds. The immediate screen has no growth flags.

The cumulative M229 wrapper difference is +127.4823549 seconds.
Registered and selected linkage move by +69.436 and +14.729 seconds
after the batch's checked source, separate caller and strict launch
coverage. The unchanged inventory and collision cases are +6.123 and
+6.600 seconds. The exact round-four run and comparisons are in
`build/m236-22/round-4/completion`.

Three interleaved pairs across 23 phases against archived M236.21 moved
the sum of medians from 56.4796921 to 56.6243034 seconds (+0.1446113).
With the new checked table witnesses, the source-only registered build
moved -0.1185743 seconds, the selected build +0.1002192, the separate
Ceylon compiler -0.0622557, and typed observer javac +0.0443589. The
combined expanded-directory launch moved +0.0960108 and the two typed
loader witnesses +0.0246905. The matched comparison and raw samples are in
`build/m236-22/round-4/matched phases`.

Independent round four approved the exact 1,222 inputs. It confirmed the
checked direct Type projection in both runtime forms alongside the mapped
key, checked table and predecessor controls. The matching working and staged
inputs, clean result and reproducibility record support M236.22 closure.
[Milestone closure](milestone-236-22-checked-iterable-distinct-group-tabulate.md#2026-11-29-closure)


## 2026-11-29 M236.23 checked partition and sort

Windows 11 and Temurin JDK 25.0.4.1+1 ran the clean offline completion.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All 28 tasks executed and the wrapper exited zero in 704.5587643 seconds
under the batch timing override. The same 694 test IDs passed with 99 CLI,
421 JVM and 174 typechecker tests. CLI finished last. The registered case
now covers lazy checked partition, genuine Array/Sequence sorting,
native mutation, distinct stable tie references, callback failure and both
explicit registration layouts. The checked report verifies the 22 previously
unsupported partition rows and reports the still-missing public index range.

The wrapper moved +7.8846275 seconds against M236.22, registered linkage
+1.296 seconds and selected linkage +0.723. The other 97 CLI cases moved
+6.829 summed JUnit seconds with a +0.059 median. The unchanged JVM group
moved -2.507 seconds and the checker moved +2.644. No immediate growth flag
opened. The cumulative M229 wrapper difference is +135.3669824 seconds.
The registered and selected linkage cases remain +70.732 and +15.452 with
the batch's added source and caller coverage. The unchanged inventory and
collision cases moved +5.286 and +7.020 seconds. Raw timing, XML and exact
inputs are in `build/m236-23/completion`.
[Milestone evidence](milestone-236-23-checked-partition-sort-materialization.md#2026-11-29-round-one-validation)

The independently directed round-two repair exercises virtual metadata reads
on stored partition views and sorted sequences, nullable head and indexed
values, and the actual nonempty case without a second materialization. The
same clean wrapper passed 694 tests in 702.7648537 seconds under the batch
timing override. All 28 tasks executed and CLI finished last. Against
M236.22, the wrapper moved +6.0907169 seconds, registered linkage +0.881,
selected linkage +0.125 and the other 97 CLI cases +4.076 summed JUnit
seconds. Against round one the wrapper moved -1.7939106 and the registered
case -0.415. Neither immediate comparison opened a growth flag.

The cumulative M229 wrapper difference is +133.5730718 seconds, with
registered and selected linkage +70.317 and +14.854. The JVM inventory and
collision controls move +5.383 and +7.276 seconds. Exact results and frozen
inputs are in `build/m236-23/round-2/completion`.

Round three passed the clean wrapper with the same 694 test IDs in
711.6393453 seconds under the batch timing override. All 28 tasks ran and
CLI finished last. The registered case covers ordinary helper input and
return preservation for the materialized carriers and a separate genuine
Nothing sort that returns Sequence or raises the original empty assertion.
Against M236.22, wrapper time moved +14.9652085 seconds, registered linkage
+2.211, selected linkage +0.783, and the 97 other CLI cases +10.572 summed
JUnit seconds. The round-two wrapper difference was +8.8744916 seconds.
Neither immediate comparison opened a growth flag.

Against M229 the wrapper is +142.4475634 seconds, registered and selected
linkage +71.647 and +15.512, and JVM inventory and collision +5.629 and
+6.914 seconds. The exact frozen inputs, XML and comparisons are in
`build/m236-23/round-3/completion`.

Round four includes canonical Empty and genuine selected Sequence in the
ordinary checked helper result and formal tests. The wrapper passed the
unchanged 694 test IDs in 708.4698185 seconds under the batch timing override.
All 28 tasks ran and CLI finished last. Against M236.22 the wrapper moved
+11.7956817 seconds, registered linkage +1.653, selected linkage +0.572,
and the other 97 CLI cases +8.230 summed JUnit seconds. Against round
three the wrapper moved -3.1695268 seconds. There were no immediate flags.

The accumulated M229 wrapper difference is +139.2780366 seconds. Registered
and selected linkage remain +71.089 and +15.301 seconds after the batch's
expanded source and caller coverage. JVM inventory and collision checks are
+5.171 and +6.908 seconds. The input manifest and raw comparisons are in
`build/m236-23/round-4/completion`.

Round five verifies canonical Empty behind an explicit immutable
Sequential annotation in ordinary and separate checked callers. The clean
offline wrapper passed the same 694 test IDs in 706.3169678 seconds
under the batch timing override. All 28 tasks ran and CLI finished last.
The before and after 1,228-input manifests both hash to
`fc61d8fa5985abee740f2dfc55ca3cea7f7eb605bcbc3702185860c8fc73b58f`.
The run used Windows 11 and Temurin 25.0.4.1. The full command and raw results are in
`build/m236-23/round-5/completion`.

Relative to M236.22 the wrapper moved +9.6428310 seconds, registered
linkage +1.035, selected linkage +0.317 and the 97 other CLI cases +8.124
summed JUnit seconds. The wrapper moved -2.1528507 seconds from round four.
Neither immediate comparison triggered a growth flag. The accumulated
M229 wrapper difference is +137.1251859 seconds. Expanded registered and
selected linkage are +70.471 and +15.046 seconds, and JVM inventory and
collision controls +5.767 and +6.494. The raw peer, group and cumulative
timings accompany the completion record.

The three interleaved M236.22 and M236.23 pairs each covered 23
matched phases. Their summed medians moved 57.0206116 to 57.3014303 seconds
(+0.2808187). The explicit source build moved +0.125636 seconds, separate
Ceylon compilation +0.097251 and checked ordinary compilation +0.094714.
The paired check did not reproduce the clean suite's +8.124-second
increase across the 97 unchanged CLI cases. Raw observations are in
`build/m236-23/round-5/matched phases`. The matched run retains prior
selected sources, strict launches and refusal controls.

### 2026-11-29 M236.24 public index ranges

Round one's clean offline suite passed 694 unchanged IDs in
708.7522047 seconds under the batch timing override on Windows 11 and
Temurin 25.0.4.1. All 28 tasks ran and CLI finished last. The 1,234
inputs match SHA-256
`4b3d236f840da27b23b0cdbede18d3b1cb32fd0f75c09e8015fe48f7d786d15a`.
The run and raw comparisons are in `build/m236-24/round-1/completion`.
Relative to M236.23, the wrapper moved +2.4352369 seconds, registered
linkage +3.256, selected linkage +0.468 and the other 97 CLI cases
-0.555 summed JUnit seconds. No immediate growth screen fired. Compared
with M229, the wrapper is +139.5604228 seconds, registered linkage +73.727
and selected linkage +15.514.

Round two passed all 694 unchanged IDs in 705.337823 seconds, under
the same timing override and environment. All 28 tasks ran with CLI last.
The exact 1,234 inputs matched on both sides of the wrapper at SHA-256
`7414d094cd7fe6eadacfc3830f284bca3b6206b266156052c5bcda768e9ec2a2`.
Compared with M236.23, the wrapper moved -0.9791448 seconds,
the registered case +2.427, the selected case +0.401, and the other
97 CLI cases -3.306 summed JUnit seconds. The wrapper moved -3.4143817
seconds from round one. Both immediate comparisons had no timing flags.
The accumulated M229 wrapper difference is +136.1460411 seconds. The
raw timings and peer details are in `build/m236-24/round-2/completion`.

The three M236.23/M236.24 pairs completed all 23 matched phases per
side. Their summed medians moved 57.6557405 to 58.0005120 seconds
(+0.3447715). The explicit source build contributed +0.2112480,
the combined expanded-directory launch +0.1056515, and ordinary and
separate Ceylon compilation +0.0956859 and +0.0811089 seconds.
Matched coverage includes both native layouts and the prior selected
profile. No benchmark phase was added. The raw series and comparisons
are in `build/m236-24/round-2/matched phases`.

### 2026-11-29 M236.25 fixed callable argument sequences

The final round ran on Windows 11 build 26200 with Temurin JDK
25.0.4.1+1 LTS. The focused invocation
passed all 18 selected cases. The complete gate ran
`.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4`.
It exited 0 in 663.1305766 seconds. All 28 tasks executed. The CLI
finished last and passed 99 tests. The JVM and typechecker passed 421
and 174. The 694 identifiers matched the accepted M236.24 run, with
zero failures, errors or skips. The authorized batch timing override
applied above 630 seconds. Frozen working inputs matched on both sides
of the wrapper at SHA-256
`2fa17bfd4acb158e0d2fb8b649b7c437acb80893aada11b65934e6c2702aba99`.

Compared with M236.24, the wrapper moved -42.2072464 seconds and the
registered case moved -12.869. The selected String linkage peer moved
-2.158. The other 97 CLI cases used 27.115 fewer summed JUnit seconds,
and the other JVM cases and typechecker were also faster. These
concurrent controls preclude attributing the wrapper reduction to the
callable change. No immediate growth screen fired. The cumulative
M229 difference was +93.9387947 seconds for the wrapper, +60.029
for the registered case and +13.289 for the selected case.

Round one failed 13 cases with one null-site stack, and the subsequent
three candidates passed their fresh cleans before independent review
identified transport gaps. The exact dispositions and repairs are
recorded with the milestone. [M236.25 record](milestone-236-25-checked-callable-argument-sequences.md)

Three alternating matched pairs covered 23 phases. Summed medians
moved from 55.1769498 to 55.4756318 seconds (+0.2986820). The typed
Ceylon compile added 0.2598877 seconds, its independent caller added
0.0944564, and explicit source build used 0.2255110 fewer seconds.
The strict current typed JAR and directory launches added 0.0055587
and 0.0173637. Both predecessor and current phases retain the prior
selected profile and diagnostic controls. Raw samples and comparisons
are in `build/m236-25/round-5/matched phases`.


### 2026-11-29 M236.26 variadic callable argument sequences

Temurin JDK 25.0.4.1+1 LTS on Windows 11 build 26200. The exact
round-two command was
`.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4`.
It exited 0 in 715.7649995 seconds, with all 28 tasks executed.
CLI finished last. The 99 CLI, 421 JVM and 174 typechecker tests
retained the same 694 identities. All passed with zero failures,
errors or skips. The authorized batch timing override applied.
The 1,247 inputs matched before and after at
`5b8e42c9e2b4dbbaa7c1f7393d26ec7c912b3977689d26bb6ca3a4c118546432`.

Compared with M236.25, the wrapper increased by 52.6344229 seconds,
or 7.937%. The registered case added 13.855 seconds and selected
String added 2.033. Other CLI cases added 33.478 summed JUnit seconds,
JVM controls added 256.393, and typechecker controls added 35.162.
Compared with the rejected first round, the wrapper added
28.9121247 seconds while the registered case added 1.854 and the
unchanged String peer added 3.957. The other CLI, JVM and checker
groups slowed by 18.201, 160.175 and 39.121 summed seconds. These
controls support a mixed host and feature investigation rather than
attributing the whole wrapper increase to the feature.

The marginal case screen also flagged the JVM hostile-name and
inventory test (+5.526 seconds). It runs private Ceylon and local
Java dependency/collision fixtures with no registered runtime, so
the new variadic route does not execute in that case. Compared with
M229, the wrapper is +146.5732176, registered case +73.884 and
selected String +15.322. The cumulative screen also flagged the
hostile-name case and the existing library-shape/Java-signature
refusals (+6.228 and +7.071). The latter likewise uses local
preflight/collision checks outside the new runtime path. No selected
case was removed. Raw screen and timing data are in
`build/m236-26/completion/timing.json`.
[M236.26 record](milestone-236-26-checked-variadic-arguments.md)

The runtime-free hostile-name test moved from 17.420 seconds in
round one to 17.744 in round two (+0.324), while the full wrapper
moved +28.9121247. Three alternating pairs matched all 23 phases.
Summed medians were 58.8680405 seconds for M236.25 and 59.4617245
for M236.26 (+0.5936840). The typed Ceylon compile added 0.2059722,
the producer added 0.1360111, the separate caller added 0.0353343,
and the explicit source build added 0.0636114. The selected builder
added 0.0135781. The old combined, both relocated forms, typed
observer and registration refusal phases were included on both sides.
The matched phases isolate the small measured marginal from the
broad unchanged-control increase. Raw data and comparison are
under `build/m236-26/matched phases`.

### 2026-11-29 upstream 1.3.4 range application

Candidate 1 ran on Windows 11 build 26200 with Temurin JDK 25.0.4.1+1 LTS,
four global Gradle workers, and the provisioned bootstrap from
`060c4faecb`. The timed command was
`.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4`.
It exited 0 in 655.7588311 seconds with 28 fresh tasks. All 101 CLI,
421 JVM and 174 typechecker tests passed without skips. CLI finished last
at 655.716 seconds. The two added CLI cases exercise descriptor admission and
the unchanged application compiled by the real CLI, compiled again with stock
javac, packaged and launched with the three external JARs. The existing
linked Character case now checks the loop and explicit cursor's interface
invocations. The input manifest matched before and after at
`5e964c8fa9683fc6e66aca37ebc51bf395d9394a5001f651cbc4767cf066d0ae`.

The first run was 60.0061684 seconds faster than the matched M236.26 clean
baseline of 715.7649995 seconds and 25.7588311 seconds over the 630-second
completion limit. The expanded linked Character case moved from 27.139 to
24.012 seconds. The new packaged example took 4.416 seconds against a
6.408-second median for the separate dependency, isolated distribution,
packaged comparison, and sequence-view packaging witnesses. Descriptor
admission took 0.817 seconds. The 98 unchanged CLI cases used 606.691 summed
JUnit seconds against 663.395, the 421 JVM cases used 780.757 against
1047.308, and the 174 typechecker cases used 112.545 against 152.448. No
existing case hit the per-case growth threshold. CLI held the critical path
in both runs. These were broad reductions across unchanged work.

Three alternating staging trials with the same relocated compiler files
measured median 0.442 seconds for 75 copies and 0.029 seconds for five.
The roughly 0.413-second difference did not justify changing the isolated
test setup. Replaying the two existing registered-builder native-input
refusals in fresh JVMs took median 2.535 seconds for the missing helper and
2.525 seconds for the modified helper, with exit 1 and the expected
diagnostics and artifact checks in every sample. Their combined measured
cost was 5.060 seconds. The proposed preflight could change which error
appears for a simultaneously malformed source export, and the measured
cost was smaller than the budget deficit. The builder retains its existing
diagnostic precedence. No cases or assertions were removed.

The first run's manifests, wrapper log, timing comparison and XML are in
`%TEMP%/fenix-upstream-range-candidate-1`. Focused reports, the staging samples
and the native refusal samples are under `%TEMP%/fenix-upstream-range-candidate-2`.
[Bootstrap commands and pruning evidence](r4-gate-audit.md#fenix-application-and-pruning)

Candidate 2 corrected the descriptor diagnostic columns and made the
bootstrap execution case mandatory. The three focused cases passed using the
Windows cache default with `FENIX_BOOTSTRAP_LIB` unset. The final clean used
the same command, host, JDK and workers as candidate 1, with
`FENIX_BOOTSTRAP_LIB` set to the verified local cache. It exited 0 in
662.6442681 seconds with 28 tasks executed, again passing all 101 CLI,
421 JVM and 174 typechecker tests with zero failures or skips. CLI finished
last at 662.591 seconds. Both manifests matched at
`77daf6ca3fdeb0b2aac9e742ee22b1915ab580e4c471329e8ebc304e6692588e`.

The final run was 53.1207314 seconds faster than M236.26, 6.8854370 seconds
slower than candidate 1, and 32.6442681 seconds over the budget. Against
M236.26, the linked Character case moved from 27.139 to 23.717 seconds.
The bootstrap case took 4.329 seconds against the same packaging peer
group's 6.3785-second median. Descriptor validation took 0.905 seconds.
Unchanged CLI, JVM and checker cases used 613.247, 762.819 and 112.632 summed
JUnit seconds against the baseline's 663.395, 1047.308 and 152.448. Against
candidate 1, the linked Character case fell by 0.295 seconds and the bootstrap
case fell by 0.087 seconds. Neither comparison triggered a runtime growth
threshold. The absolute timing limit remains unmet and the milestone stays
open.

The final logs, manifests, XML and both comparisons are saved under
`%TEMP%/fenix-upstream-range-candidate-2`. The same directory contains the
standalone CLI output, stock javac application JAR, bytecode listing,
class-load origins, and exact launch streams.

#### Round 1 fixes and candidate 3

Independent review required corrections to descriptor admission, scalar
boxing, and the description of archive provenance. Candidate 3 changes
`CompileCommand`, `ScalarLowering`, and the CLI test. The reference source
and all three exact archive hashes match candidate 2. The existing
bootstrap case adds a separate scalar application covering the six scalar
boxes with high-bit Byte, nullable values, and a Byte/String union. It
uses the in-process CLI entry point and a fresh JVM for the additional
regression. The primary reference still runs through the source launcher,
separate stock javac, packaging and a fresh JVM. Focused results were
7.741 seconds for the expanded bootstrap case, 1.013 for descriptor
admission, and 24.079 for the linked Character case. Their candidate 2
focused times were 3.947, 0.890, and 24.005 seconds.

The clean command, JDK, Windows host and worker limits matched candidate 2.
It exited 0 in 731.8162632 seconds, executed 28 tasks, and passed all 101 CLI,
421 JVM and 174 checker cases with no failures or skips. CLI finished last
at 731.771 seconds. The manifests before and after matched at
`0e58fafa484b68a64f9e725a1f89f3246945a3b1e5266a460c1025f7b0a2877f`.

The wrapper was 101.816 seconds over budget, 69.172 seconds slower than
candidate 2, and 16.051 seconds slower than the accepted M236.26 baseline
(2.243%). The comparison with candidate 2 triggered the wrapper screen.
Compared with candidate 2, the changed bootstrap and descriptor cases added
1.995 and 0.014 seconds, and the linked Character case added 3.704. The
expanded bootstrap case took 6.324 seconds against 7.1095 seconds for
the median of the same packaging peers. No individual case hit the growth
threshold. Unchanged CLI, JVM and checker cases used 673.044, 1056.814 and
153.571 summed JUnit seconds, versus candidate 2's 613.247, 762.819 and
112.632 and M236.26's 663.395, 1047.308 and 152.448. The slowdown against
candidate 2 accompanies a similar return to M236.26 timings across work
outside the upstream route. The absolute timing limit remains open.

The candidate 3 manifests, logs, XML, timing comparisons, and separate
stock JDK replay are under `%TEMP%/fenix-upstream-range-candidate-3`.

#### CLI fixture timing investigation

Candidate 4 changes only the CLI test harness. Seventeen fixture-only
language builds still invoke the original builder main and publish their
own test artifacts. A lazy external JVM handles up to four such requests
at a time. The timeout and stdout/stderr checks apply to each request.
Fresh builder tests still cover process isolation, valid and invalid
source exports, and reproducibility.

Two alternating replays with the implemented worker used 13.412 and
13.388 seconds for four cold builder processes, and 7.601 and 7.613 for
four requests through one worker, including its launch and shutdown.
All four JARs' complete SHA-256 digests matched across the four runs.
This saves 5.793 seconds per four requests in the replay. An earlier
three-pair probe saved 5.969 seconds for the same four builder modes.

Fifteen incidental observer compilations and sixteen simple fixture
archive call sites use the stock JDK tool providers in a separate
external worker with absolute input paths and the original request
deadline. Independent observer compilation, archive content assertions,
and fresh application JVMs still run. The reference application still
uses standalone javac and jar. In three paired probes, four cold
observer/archive tool pairs took median 3.050 seconds and four pairs
through an external worker took median 1.003 seconds. Observer class
bytes and archive-entry payloads matched.

Ordering and constructor-limit negatives share three compilations
instead of nine. Each source stays in its own package and each expected
positioned diagnostic is asserted. The test checks exit 1 and the absence
of published output for each group. Three alternating samples took
median 6.587 seconds individually and 2.205 seconds grouped.

Six builder-worker focused cases passed in a 77.058-second wrapper run.
Nine focused cases covering the stock tools, grouped rejections, and
linked runtimes passed in 166.522 seconds. Raw samples and focused XML
are stored under `%TEMP%/fenix-upstream-range-candidate-4`. The candidate
uses the ordinary suite invocation without AOT startup flags.

Candidate 4 ran `.\gradlew.bat clean check :cli:prepareCompiler --offline
--no-build-cache --console=plain --max-workers=4` on Windows 11 build
26200 with Temurin JDK 25.0.4.1+1 LTS and the same provisioned JARs.
The wrapper exited 0 in 608.526656 seconds, 21.473344 seconds below the
limit. All 28 tasks executed and all 101 CLI, 421 JVM, and 174 checker
tests passed without failures or skips. CLI finished last at 608.487
seconds. The frozen manifest matched before and after at
`ab639590f0c977e4cba023103953dd0e2acc3e0eaa34ca0bac88e0fd54f8964e`.

The wrapper used 123.290 fewer seconds than candidate 3 and 107.238 fewer
than the accepted M236.26 baseline. Compared with candidate 3, the 33
changed CLI cases used 389.678 summed JUnit seconds versus 489.026.
The unchanged CLI, JVM, and checker groups used 198.324, 756.975,
and 111.371 seconds versus 218.682, 1056.814, and 153.571. Compared
with M236.26, unchanged CLI, JVM, and checker groups used 191.986
seconds for the 66 comparable CLI cases, 756.975, and 111.371,
versus 209.745, 1047.308, and 152.448. These controls show substantial
run-to-run movement outside the revised fixtures.

Candidate 2 provides a comparison with similar unchanged JVM and checker
timings. The wrapper used 54.118 fewer seconds. The changed CLI cases
used 389.678 seconds versus 436.021. The unchanged CLI, JVM, and checker
groups used 198.324, 756.975, and 111.371 versus 206.177, 762.819,
and 112.632. The grouped comparable case moved from 12.581 to 8.221
seconds, the constructor-limit case from 14.428 to 12.860, and the
largest registered fixture case from 91.025 to 91.448. The new
upstream packaging case used 5.479 seconds against a 6.2625-second
median for the same peers. No wrapper or individual case growth
threshold fired in these comparisons.

The clean log, timeline, manifests, XML, and all three comparisons are
under `%TEMP%/fenix-upstream-range-candidate-4`. The suite completed within
budget using the measured fixture and grouping changes.

Independent round 3 **approved** candidate 4 on 2026-11-29. It matched the
approved input manifest, verified the refusal grouping and workers, and
accepted the 608.526656-second run as completion evidence. The staged
computation inputs matched the approved manifest at closure.
[Review and closure record](r4-gate-audit.md#round-3-approval-and-closure)

### 2026-11-29 upstream empty and source-defined Iterable application

The expanded CLI case keeps the original range application and the prior
scalar-boxing checks. Its second compile and launch also exercise the named
empty value, empty tuple literal, and one stateful source producer traversed
twice through the same range application's compiled `show` function.

Focused validation ran with Temurin JDK 25.0.4.1+1 LTS and the same three
verified bootstrap archives used by the preceding milestone.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.upstreamRangesShareOneCheckedLoopInThePackagedApplication' --tests '*CompileCommandTest.linksIndependentIteratorLibrariesAndJavaProducer' --offline --console=plain --max-workers=4
~~~

Both cases passed. JUnit recorded 7.432 seconds for the upstream case and
13.753 seconds for the existing linked iterator case. A separate replay
used the public CLI, stock `javac` and `jar`, and a fresh JVM for the
upstream executable. Its exact output and class origins are documented
in the [milestone record](r4-gate-audit.md#upstream-empty-and-source-defined-iteration).

The frozen clean run used Windows 11 build 26200, Temurin JDK 25.0.4.1+1
LTS, the four-worker limit and the same pinned bootstrap inputs as the
preceding accepted run.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in 692.1617804 seconds, 62.1617804 seconds over
the 630-second limit. All 28 tasks executed. The same 101 CLI, 421 JVM
and 174 checker tests passed with zero failures and skips. CLI finished
last at 692.114 seconds. The before and after input manifests matched at
`e4291404ae7b2ebdc155e48543d320d285e427a112982e3344127f496028522b`.

Compared with the accepted range candidate 4, also the batch baseline,
the wrapper grew by 83.6351244 seconds (13.744%) and triggered the runtime
growth screen. The expanded upstream case took 8.102 seconds versus
5.479, an increase of 2.623 seconds below the case threshold. It covers
the new behavior in an existing compile and launch. The median for the
same four packaging peers was 7.0085 seconds.

The other 100 CLI cases used 662.469 summed JUnit seconds versus 582.523.
The unchanged JVM and checker case groups used 1056.685 and 155.017
versus 756.975 and 111.371. The earlier range candidate 3 recorded
1056.814 and 153.571 in the same groups. Four unchanged cases hit the
growth screen. The native String/Category CLI case moved from 23.940 to
30.413 seconds, compared with 30.083 in range candidate 3. The Byte
singleton CLI case moved from 24.289 to 31.149, compared with 29.394.
The listed variadic rejection and hostile interface names JVM cases
moved from 9.649 to 14.798 and 12.033 to 17.161, compared with 14.403
and 16.794. The cases exercise paths outside the upstream runtime route.
Typechecker computation inputs were unchanged. These controls show
broad timing movement. Removing the entire 8.102-second expanded case
would still leave the wrapper over budget. The completion gate remains
open.

The clean log, timeline, XML, before/after manifests, comparison and
separate stock JDK replay are under `%TEMP%/fenix-upstream-iterable-candidate-1`.
The accepted baseline is under `%TEMP%/fenix-upstream-range-candidate-4`.

#### Iterable round 1 diagnosis and correction

The investigator replayed the four unchanged flagged cases in baseline,
candidate 1, candidate 1, baseline order using saved distributions and
the same test classes. The rebuilt baseline lowering matched all 46
recorded class digests. All 16 case executions passed. The cohort wall
times were 80.302 and 77.085 seconds for the baseline and 79.277 and
77.342 for candidate 1. The matched median case deltas were -0.599
seconds for native String, +0.020 for Byte singleton, +0.043 for
the variadic rejection, and +0.248 for hostile interface names. The
focused controls did not reproduce the full-run growth. Raw samples
and replay code are in `%TEMP%/fenix-upstream-iterable-matched-timing`.

Round 1 required preserving existing empty-sequence operations and
admitting the checked `Object` return for `Iterator<Object>`. The
revised fixture tests the four reported sequence regressions and checks
that passing an evaluated exact `Empty` preserves effects. The focused
two-case command above passed in 25.305 seconds. JUnit recorded 7.743
seconds for the upstream case and 13.137 for the linked iterator case.
The separate published-artifact and isolated sequence replays also passed.
[Review and correction](r4-gate-audit.md#upstream-iteration-review-round-1)

Candidate 2 reran the same clean wrapper command and environment as
candidate 1. The wrapper exited 0 in 690.0745202 seconds, 60.0745202
seconds over the limit. All 28 tasks executed. The same 696 case identities
passed with zero failures and skips. CLI finished last at 690.003 seconds.
The input manifests matched before and after at
`711b9775e43839d61b586414a4628cadde319eccc9b0b5805af9d60ed28d9f32`.

The wrapper took 2.087 seconds less than candidate 1. The expanded case
used 8.344 seconds, up 0.242 seconds. No growth screen fired against
candidate 1. Against the accepted baseline, the wrapper grew by 81.548
seconds (13.401%). The expanded case used 2.865 additional seconds
against its 5.479-second baseline. The same four packaging peers had a
median of 6.8055 seconds. The 100 other CLI cases and the unchanged JVM
and checker groups used 658.127, 1044.878, and 153.708 summed JUnit seconds
versus the baseline's 582.523, 756.975, and 111.371. The Byte singleton
case alone still hit the per-case screen against the baseline, at 30.583
versus 24.289 seconds. Its matched replay delta above was +0.020 seconds.
The corrected case adds less than one second against the preceding
run. The absolute timing gate remains open.

The clean log, timeline, XML, matched before/after manifests and both
comparisons are under `%TEMP%/fenix-upstream-iterable-candidate-2`.

#### Iterable round 2 reification correction

Round 2 required passing the Ceylon `Object` descriptor to the upstream
iteration bases while keeping the Java carrier in their generic signatures.
The same two focused tests passed, at 8.148 seconds for the expanded case
and 12.964 for the linked iterator case. The new packaged observer verified
the producer's, cursor's and inherited `sequence()` element descriptors.
The standalone stock JDK replay also verified the original 14-line
witness, all four restored sequence operations, and the canonical reified
`Object` output including `ceylon.language.ArraySequence<ceylon.language.Object>`.
[Review and correction](r4-gate-audit.md#upstream-iteration-review-round-2)

The timing probe compared ordinary cold CLI launches with HotSpot's
`ActiveProcessorCount` set to 2 or 4, using three repeats per setting and
source. In that order, median compile times were 2.637, 3.002, and 2.723
seconds for squares and 2.987, 3.539, and 3.033 for the iterable witness.
The 18 compiles and fresh packaged launches produced identical artifact
contents and stdout within each source. The probe did not find a speedup.
The clean suite kept normal JVM and Gradle settings. Probe commands and
measurements are under `%TEMP%/fenix-iterable-cpu-count-trial`.

Candidate 3 ran the same clean command on the same JDK and worker settings.
It exited 0 in 701.4786767 seconds, 71.4786767 beyond the limit. All 28 tasks
executed and all 696 identities passed with zero failures or skips. CLI
finished last at 701.390 seconds. The before and after manifest matched at
`b40d1c3f5727efdecac316d23fc871b327404b29170b6a653da105cabcd3a1a6`.

The wrapper took 11.404 seconds more than candidate 2 (1.653%). The
expanded case took 8.626 versus 8.344 seconds, adding 0.282 seconds.
Unchanged CLI, JVM and checker cases used 669.349, 973.656 and 130.111
summed seconds versus 658.127, 1044.878 and 153.708. No growth screen
fired against candidate 2.

Against the accepted range baseline, the wrapper took 92.952 seconds
more (15.275%). The expanded case added 3.147 seconds and stayed below
the case screen. The same packaging peers had a median of 7.5225 seconds.
The unchanged CLI, JVM and checker sums rose from 582.523, 756.975 and
111.371 seconds. The existing hostile interface names case still hit
the individual growth screen, at 17.207 seconds versus 12.033. Its
matched candidate 1 replay delta above was +0.248 seconds, and its
earlier range candidate 3 time was 16.794. The absolute gate remains open.

The clean log, timeline, XML, matched manifests, both comparisons and
stock JDK proof are under `%TEMP%/fenix-upstream-iterable-candidate-3`.
All non-directory entries in its standalone witness JAR had the same
hashes as candidate 2.

#### Iterable timing iteration

The four-case cold source-launch cohort took 11.846 and 11.886 seconds.
The same real compile command requests through a relocated external worker
took 7.095 and 7.168 seconds, including process startup and shutdown. The
cohort compared producer and consumer libraries, the linked maps app and
the embedded squares app. Emitted artifact contents and diagnostic streams
matched. Producer and setup paths can share this worker for up to eight
requests. The consumer compiles, separate artifact inspections and fresh
program JVMs still run. The records are in `%TEMP%/fenix-cli-c3-profile`.

An optional startup cache retains the source launcher and a fresh JVM
for each selected intact distribution run. The suite trains its own cache
with matching, relocated compiler JARs and probes VM support before using
it. The bootstrap application, dependency isolation and deliberately
modified compiler distributions keep their normal launches. The earlier
matched trial saved 0.874 seconds on a cold source launch after a 4.972-second
training run. The updated focused tests verified a real cached launch.
The two predecessor runtime fixtures are built once each and copied into
private test paths when used by more than one case.

Buffering the same-format test JAR rewrite took 0.108 versus 0.644 seconds
per 25 writes of the real iterable-map payload. The private normalized javac
classpath copy also omits compression. On that linked input the private
archive grew from 86,648 to 191,312 bytes. The stage benchmark preserved
entry order and bytes, and took about 0.025 versus 0.64 seconds per 25
writes after warmup. The cold end-to-end linked pair did not improve.
Across two matched warmed series, eight linked compiles averaged 10.072
seconds versus 10.422, with identical emitted files. Published and supplied
archive bytes keep their existing handling. Replays are in
`%TEMP%/fenix-upstream-iterable-candidate-4`.

The limited semantic trial enabled the existing cache for the bundled
bootstrap's post-refinement expression and flow phases. Six-compile
cohorts averaged 0.247 seconds faster across three matched runs. Three
warm compiles averaged 0.180 seconds faster (6.37%), while the first
cold compile averaged 0.047 seconds slower. The trial compared all 36
invocations' output and diagnostics, including the three-JAR iterable
application and a positioned semantic rejection. It also verified
restoration on injected exceptions. The production entry restricts the
cache to the compiler's own classloader resources and restores the prior
thread setting immediately. Export verification and user analysis keep
their existing cache policy. Details are in
`%TEMP%/fenix-cli-c3-profile/post-refinement-cache`.

The focused wrapper passed in 153.650 seconds with five CLI cases and the
two checker classes. The Maps case took 85.784 seconds. The test report
recorded two fresh source launches with the cache and two fixture compiles.
The stock JDK replay passed the original witness, restored sequence
operations and `Object` descriptor checks with the new compiler.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*BootstrapTest' --tests '*TypecheckerTest' :cli:test --tests '*CompileCommandTest.upstreamRangesShareOneCheckedLoopInThePackagedApplication' --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksIndependentIteratorLibrariesAndJavaProducer' --tests '*CompileCommandTest.linksBoxedComparisonAcrossProcessesAndApplicationLoaders' --offline --console=plain --max-workers=4
~~~

Candidate 4 used the same clean command, JDK, and worker settings. It
exited 0 in 635.6786233 seconds, 5.6786233 seconds over budget. All 28
tasks executed and all 696 case identities passed with zero failures or
skips. CLI finished last at 635.593 seconds. The before and after manifests
matched at `381753252245894a73c64452b357bbb03e41345dee27b94ef06b5dc1d3a63e64`.
The report counted 21 cached source launches and 16 fixture worker compiles.

Compared with candidate 3, the wrapper took 65.800 seconds less. The
34 CLI cases with direct timing-harness changes used 393.319 summed JUnit
seconds versus 453.386, and the remaining 67 used 217.712 versus 224.589.
The expanded upstream case used 8.955 versus 8.626 seconds. The JVM and
checker groups used 969.680 and 141.981 seconds versus 973.656 and 130.111.
The boxed Comparison case was the sole individual growth finding. It
included the fresh synthetic cache training and took 16.957 seconds
versus 11.397 in candidate 3 and 10.766 in the range baseline. Against
that baseline the wrapper grew 27.152 seconds (4.462%), triggering the
wrapper screen. The record is under `%TEMP%/fenix-upstream-iterable-candidate-4`.

#### Remove the synthetic startup compile

In two paired cohorts, four real source compiles with a separate synthetic
training compile took 12.923 and 12.866 seconds. Recording during the first
real compile and building the archive in a separate VM took 11.394 and
11.193 seconds. The compiler statuses, streams and emitted files matched
once the harness removed the exact HotSpot configuration receipt from
stdout. A failed archive write left no cache and the following stock
launch produced the same files. The semantic failure probe retained the
same error, exit 1 and absence of published files. The candidate keeps the
five stock `typecheck.java` distribution checks. It groups the two
typechecked error examples, two native String invalid operands, and two
tuple invalid operands by compiler phase. Each case still asserts its
own located error, with publish absence checked for both compiler groups.
The archive benchmark and logs are under
`%TEMP%/fenix-upstream-iterable-candidate-5`.

The boxed Integer `className` cases and the boxed Comparison `className`
cases use two additional groups. In matched replays, the seven separate
compiles took 7.811 and 7.762 seconds. The two grouped compiles took
3.199 and 3.299 seconds. Every error matched at its own file, line and
column with exit 1, empty stdout and no published files in either form.
The distinct missing-runtime and tampered-runtime cases still run
separately. Other incidental observers and executable packaging use the
existing external stock JDK worker, with the bootstrap's stock `javac`
and `jar` processes unchanged.

The final affected five-case run passed in 57.789 seconds. The boxed
Comparison case that recorded the startup cache took 10.838 seconds. A
separate focused run exercised the registered Maps observer, the unchanged
bootstrap launches and the five independent checker distribution commands.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*CompileCommandTest.linksNativeOneElementTupleAcrossIndependentLibraries' --tests '*CompileCommandTest.rejectsBoxedSliceChangesCollisionsAndUnsupportedArguments' --tests '*CompileCommandTest.linkedComparisonBatchExitRunsInClassesAndJars' --tests '*CompileCommandTest.linksBoxedComparisonAcrossProcessesAndApplicationLoaders' --offline --console=plain --max-workers=4
~~~

Candidate 5 ran the same normal clean wrapper against the verified JARs.
It exited 0 in 619.7555205 seconds, 10.2444795 seconds below the limit.
All 28 tasks executed and all 696 identities passed with zero failures
and skips. CLI finished last at 619.657 seconds, with 25 cached source
launches after the genuine recording compile and 16 external fixture
compiles. Its before and after manifests matched at
`b19bb3a0c5df8e9940704a184c597000e85a143181ad2778a098d2d92b40c3f6`.

The wrapper used 15.923 fewer seconds than candidate 4. The bootstrap
case used 8.896 seconds versus 8.955, while the other 100 CLI cases
used 585.757 versus 602.076 summed seconds. The JVM and checker control
groups used 976.909 and 142.045 seconds versus 969.680 and 141.981.
The boxed Comparison case that records the cache took 15.590 seconds
versus 16.957 in candidate 4. The boxed Integer refusal case took 1.000
versus 4.022, and the Comparison refusal and packaging case took 7.491
versus 8.304. No wrapper or individual case growth screen fired.

Compared with the accepted range baseline, the wrapper used 11.229 more
seconds (1.845%). The expanded case used 8.896 seconds versus its own
5.479 and a 7.0515-second packaging peer median. The first recording case
used 4.824 more seconds than its 10.766-second baseline. Both individual
deltas stayed below the case threshold. The remaining CLI, JVM and checker
groups used 585.757, 976.909 and 142.045 versus 582.523, 756.975 and
111.371 summed seconds. No wrapper or individual growth screen fired
against the accepted baseline either.

The clean log, timeline, XML, both comparisons, manifests and matched
replays are under `%TEMP%/fenix-upstream-iterable-candidate-5`.

Independent round 5 **approved** candidate 5 and accepted its 619.7555205-second
clean run for closure. The reviewer matched all 13 positioned refusals in
their separate and grouped forms and verified the source-launch cache and
fallback. The staged computation inputs matched the approved manifest, and
the milestone was committed locally.
[Independent review and closure](r4-gate-audit.md#iterable-round-5-approval-and-closure)

## 2026-11-30 formatter Character span ownership

Temurin 25.0.4.1+1 on ESPERANZA. The three verified bootstrap JARs were
provisioned in `%LOCALAPPDATA%/ceylon-fenix/bootstrap/060c4faecb/lib`.
Set `FENIX_BOOTSTRAP_LIB` to that directory for the test JVMs. No worker
or deadline setting changed.

~~~powershell
$env:FENIX_BOOTSTRAP_LIB = Join-Path $env:LOCALAPPDATA 'ceylon-fenix/bootstrap/060c4faecb/lib'
.\gradlew.bat :cli:test --tests '*upstreamRangesShareOneCheckedLoopInThePackagedApplication' --tests '*transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*linksNativeStringToSelectedCategoryAndRelocatedCallers' --tests '*invokesOriginalMapsAcrossIndependentLibraries' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat :cli:test --tests '*linksNativeStringToSelectedCategoryAndRelocatedCallers' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The first focused run passed the upstream, formatter and registered Maps
cases. The selected String test needed its emitted/omitted branch totals
updated because the formatter no longer publishes a local `Span.iterator`.
Its final focused replay passed in a 28-second Gradle run (26.005 seconds
in JUnit). The test's grouped negative float and rounded-to-zero value
exercise the formatter's actual digit scan, which positive inputs skip.
The observer checks that the upstream factory, range and cursor execute
from the pinned language JAR. The existing standalone formatter case
checks the same owners. The upstream case retains the original stock-JDK
application and adds the independently compiled, typed formatter consumer.

The normal clean candidate exited 0 in 606.4409188 seconds, 23.5590812
seconds below the limit. All 28 tasks executed and all 696 case identities
passed with zero failures or skips: 101 CLI, 421 JVM and 174 typechecker.
CLI finished last at 606.364 seconds. It recorded 25 cached source launches
and 16 external fixture compiles. The before and after computation manifests
matched at `da8107f71bb3d614709bed61bf8c25e91563e1181b7ef9abeaea7bb3bfdac9d5`.

The previous accepted clean run and batch-start baseline, Iterable
candidate 5 at `4367231`, took 619.7555205 seconds on the same host,
JDK and worker settings. The wrapper used 13.315 fewer seconds (2.148%).
The expanded upstream case used 13.040 seconds versus 8.896. The
standalone formatter case used 23.044 versus 23.598, and the selected
mixed Float case used 23.945 versus 24.221. The 98 unchanged CLI cases
used 523.909 summed JUnit seconds versus 537.938. The unchanged JVM and
typechecker cases used 941.443 and 139.651 versus 976.909 and 142.045.
No wrapper or case growth threshold fired. No test identity was added or
removed.

The accepted baseline is in `%TEMP%/fenix-upstream-iterable-candidate-5`.
The new clean log, timeline, manifests, XML, timing comparison, focused
results and artifact entry deltas are in
`%TEMP%/fenix-upstream-character-span-candidate-1`.
[Milestone evidence](r4-gate-audit.md#2026-11-30-formatter-character-span-ownership)

### Correct the formatter compilation boundaries

The same four-case focused command passed after restoring both established
refusals (JUnit 143.642 seconds, Gradle reported 2m28s). The exact
positioned refusal for an unrelated registered `{Object*}` loop and
the established upstream application StringBuilder diagnostic run inside
existing cases. Each verifies exit 1, empty stdout and absence of output.
The original range application and typed consumer still compile and run.

The normal clean command passed in 568.1217755 seconds with the same JDK,
inputs and worker settings. It was 61.8782245 seconds below the
limit. All 696 identities passed with zero skips and failures. CLI finished
last at 568.045 seconds. Its computation manifests matched at
`9180bd8d5db799b3dc29ae3f85011b0b48dbba713c90049a4a81672db5e51eef`. Candidate 2 changed only the scalar lowering and two tests within
the existing CLI test class relative to candidate 1.

The wrapper was 51.634 seconds faster than the
accepted Iterable baseline and 38.319 seconds faster
than candidate 1 (606.4409188 seconds). The full-suite case times were:

- The upstream application and typed consumer took 14.647 seconds, versus 8.896 in the accepted baseline and 13.040 in candidate 1.
- The standalone formatter took 24.038 seconds, versus 23.598 in the accepted baseline and 23.044 in candidate 1.
- The selected mixed Float case took 20.669 seconds, versus 24.221 in the accepted baseline and 23.945 in candidate 1.
- The registered Maps case took 86.693 seconds, versus 99.804 in the accepted baseline and 99.012 in candidate 1.

The 97 unchanged CLI cases used 398.632
summed seconds versus 438.134 in the accepted baseline.
The unchanged JVM and checker groups used 780.335 and
141.102, versus 976.909 and
142.045. Neither baseline comparison triggered a
wrapper growth threshold. The direct case triggered the individual threshold
against the accepted Iterable baseline. Its increase was 5.751 seconds
(64.6%). It grew 1.607 seconds versus candidate 1, below that threshold.

#### Diagnose the expanded direct case

Run `python "$env:TEMP/fenix-upstream-character-span-candidate-2/measure-phases.py"`
from the checkout. This diagnostic compiles scratch copies of the accepted
and current CLI test class with clocks around the existing phases. It
runs both the expanded case and `isolatedDistributionCompileRunJdepsAndJar`
against their corresponding compiler distributions in four separate JUnit
JVMs, ordered accepted, candidate, candidate, accepted. The same JDK,
pinned archives, test inputs and JVM options apply to each replay.
All eight test invocations passed.

The expanded case used 8.145 and 8.046 seconds with the accepted compiler
and tests, versus 13.659 and 13.641 with candidate 2. The original range
and Iterable tranche used 8.053 and 7.958 versus 7.955 and 8.019. The
unchanged packaged-application peer used 4.074 and 4.042 versus 4.083
and 4.036. The time increase is in the added work:

- Direct typed library and observer took 3.485 and 3.438 seconds. The
  fresh public `--library` source launches took 3.093 and 3.049. Compiling
  the independent observer with the already-running stock JDK tool worker
  took 0.127 and 0.124. Running it in a fresh JVM against the library and
  bootstrap JARs took 0.221 and 0.227.
- The upstream application refusal took 2.126 and 2.090 seconds. This is
  one in-process compile verifying the original diagnostic and no
  publication. It launches no additional JVM.

The independent source-library compile verifies typed public descriptors
and explicit pinned linking. Putting that consumer into the existing
application's build or launch would remove its separate JAR and owner
check. The refused application must independently compile under application
options and leave no artifact, while the library must publish a usable JAR.
The added probes already share the staged distribution. The independent
observer uses the existing stock JDK worker for its compilation. The
measured residual is attributable to the requested positive and negative
coverage.

The log, manifests, comparisons, phase measurements and XML are under
`%TEMP%/fenix-upstream-character-span-candidate-2`.

Independent round 2 approved candidate 2 and closed the individual
growth finding. The matched replays accounted for the measured cost
of the independent library, observer and exact ordinary application
refusal. The staged computation inputs matched the approved clean
manifest. The milestone was committed locally.
[Approval and closure](r4-gate-audit.md#character-span-round-2-approval-and-closure)

## 2026-11-30 upstream Integer span subscripts

Temurin 25.0.4.1+1 and Gradle 9.2.1 on ESPERANZA, Windows 11 Pro
build 26200 and AMD Ryzen 9 5950X. The three pinned bootstrap JARs were provisioned
outside the build tree. The focused run passed the two affected
CLI cases with no failures, errors or skips. The upstream packaged
application took 15.157 JUnit seconds and the retained registered Maps
case took 93.749. The upstream case added the three offset results,
bytecode and per-class owner checks to its existing public compile and
packaged launch. There are no added processes or test identities.

~~~powershell
$env:FENIX_BOOTSTRAP_LIB = Join-Path $env:LOCALAPPDATA 'ceylon-fenix/bootstrap/060c4faecb/lib'
.\gradlew.bat :cli:test --tests '*upstreamRangesShareOneCheckedLoopInThePackagedApplication' --tests '*invokesOriginalMapsAcrossIndependentLibraries' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The separately compiled stock JDK witness produced the expected output
from the pinned runtime classes. Its commands, bytecode and class load
evidence are in the milestone record.
[Stock reproduction](r4-gate-audit.md#2026-11-30-upstream-integer-span-subscripts)

The frozen clean run exited 0 in 629.2317887 seconds. All 696 cases
executed freshly and passed, with 101 CLI, 421 JVM and 174 typechecker
cases, zero failures, errors or skips, and identical test IDs. The CLI
finished last in both clean runs. The exact 1,257 computation paths and
bootstrap hashes are in matching pre-run and post-run manifests with
SHA-256 `6035881ef054017b3099f3de9751a03657c447612c787ba3a91af6c82245459b`
at base `6a12d17a2bdcb1a6204c97c9f24edc140ea781a6`. Two paths changed,
the upstream witness was added, and no computation path was deleted.

| Measure, seconds | Accepted Character span candidate 2 | Integer span subscript candidate 1 | Change |
| --- | ---: | ---: | ---: |
| Clean wrapper | 568.122 | 629.232 | +61.110 |
| CLI check finished | 568.045 | 629.157 | +61.112 |
| JVM check finished | 359.214 | 436.316 | +77.102 |
| Typechecker check finished | 272.612 | 312.414 | +39.802 |
| Expanded upstream CLI case | 14.647 | 14.520 | -0.127 |
| Registered Maps CLI case | 86.693 | 101.712 | +15.019 |
| Other CLI cases, summed | 443.339 | 487.849 | +44.510 |
| JVM cases, summed | 780.335 | 968.857 | +188.522 |
| Typechecker cases, summed | 141.102 | 141.295 | +0.193 |

The wrapper increase of 10.756% against the preceding accepted gate
opened a timing investigation. No matched individual case reached both
growth thresholds. The packaging peers are isolated distribution,
explicit external directory and JAR, packaged sequence views, and
packaged Comparison. Their current median is 7.111 seconds. The
expanded case took 0.127 seconds less than its own accepted run.
Compared with the earlier accepted Iterable gate, the wrapper increased
9.476 seconds (1.529%). Against the initial range application checkpoint
the cumulative increase was 20.705 seconds (3.403%), also over the
wrapper investigation threshold. The earlier expanded case's formatter
and refusal coverage was already measured in the Character span review.

The serial `CompileCommandTest` times account for 59.445 seconds of
the overall increase. Using each suite's timestamp and the order
and elapsed times in its XML, 34 cases that completed before the JVM
check in both runs took 39.943 seconds more. The registered Maps case
accounted for 15.019 of those seconds. Five cases that changed overlap
or straddled the JVM check accounted for 7.285 additional seconds. The
37 cases after the JVM check in both runs took 12.217 seconds more.
These estimates describe process overlap. Summed test times from
different Gradle workers cannot be added to predict wrapper time.

With time aligned to the first CLI case, the typechecker worker
finished at 133.52 seconds in the accepted run and 133.19 in the
candidate. The third JVM test worker began at 134.2 and 133.9
seconds respectively. For the 106 JVM and 13 CLI cases that finished
before 130 seconds in both runs, summed times increased 1.5% and 1.9%.
For the 308 JVM and 86 CLI cases starting after 134 seconds in both
runs, sums increased from 507.421 to 691.652 seconds and from 410.085
to 466.641 seconds. The later CLI and JVM slowdowns are widespread
across cases unrelated to index lowering. The XML establishes when
the change appears and leaves the host cause unresolved.

### Matched timing replay

Replayed four existing cases in accepted, candidate, candidate,
accepted order without overlap from Gradle test workers. Each replay
used one JUnit worker with thread concurrency disabled and retained
the real CLI and packaged processes. The accepted distribution uses
the exact base `ScalarLowering.java`. All 40 class paths match the
candidate distribution and the remaining archive payloads are
identical. The same standalone compilation reproduced all 40
candidate lowering classfiles byte-for-byte. Each replay used its own
revision's CLI test source and fixture set.

| JUnit seconds | Accepted A1 | Candidate B1 | Candidate B2 | Accepted A2 | Median change |
| --- | ---: | ---: | ---: | ---: | ---: |
| Upstream packaged application | 15.159 | 14.918 | 14.996 | 13.781 | +0.487 |
| Native String CLI control | 26.818 | 26.636 | 25.972 | 22.562 | +1.614 |
| Registered Maps | 87.137 | 85.130 | 79.754 | 77.238 | +0.254 |
| Hostile default bodies JVM control | 11.965 | 11.690 | 10.622 | 10.663 | -0.158 |

All 16 replayed cases passed. The 15.019-second Maps increase
in the clean suite did not recur in matched replay. The candidate
median was 0.254 seconds higher and
the accepted measurements differed by 9.898 seconds. The expanded
upstream case grew by 0.487 seconds in matched median and was
0.127 seconds faster in the clean suite. Both source launch
and the packaged JDK run with the additional index assertions still
execute. The unchanged native String and default-body controls also
varied between accepted runs. Together with the clean timing cohorts,
the matched runs associate the wrapper signal with variation across
overlapping JVM and CLI work. No host-level cause was identified.

The wrapper log, timeline, XML, frozen manifests, exact replay
commands, staged distributions and comparison reports are preserved
under `%TEMP%/fenix-upstream-range-subscript-candidate-1`.

Independent round 1 approved the frozen candidate and closed the timing
finding. The clean increase was widespread during the shared parallel
phase. Matched replays and identical registered class bytes accounted
for the signal as run-to-run variation. The host-level cause remains
unidentified. All 696 clean results remain the completion evidence
for the staged inputs.
[Independent approval and closure](r4-gate-audit.md#integer-span-subscript-round-1-approval-and-closure)

## 2026-11-30 upstream measured Integer range subscripts

Temurin 25.0.4.1+1 and Gradle 9.2.1 on ESPERANZA, Windows 11 Pro
build 26200 and AMD Ryzen 9 5950X. The bootstrap JARs were provisioned
outside the build tree. The focused run passed two CLI and 24 JVM
tests. The upstream packaged application took 16.345 JUnit seconds
and the retained registered Maps case took 93.823 seconds. The
upstream case added four results, classfile and owner assertions
to its existing processes and test identity.

~~~powershell
$env:FENIX_BOOTSTRAP_LIB = Join-Path $env:LOCALAPPDATA 'ceylon-fenix/bootstrap/060c4faecb/lib'
.\gradlew.bat :cli:test --tests '*upstreamRangesShareOneCheckedLoopInThePackagedApplication' --tests '*invokesOriginalMapsAcrossIndependentLibraries' :jvm:test --tests '*LoopCompilerTest' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The standalone, mixed and negative witnesses preserve the measured
read, retained private routes and unguarded refusal respectively.
[Ownership and stock reproduction](r4-gate-audit.md#2026-11-30-upstream-measured-integer-range-subscripts)

The frozen clean wrapper exited 0 in 607.0735339 seconds. All 696
test identities executed freshly and passed, including 101 CLI,
421 JVM and 174 typechecker tests with zero failures, errors or
skips. The CLI finished last in both runs. No worker or deadline
setting changed.

| Measure, seconds | Accepted subscript batch start | Measured subscript candidate | Change |
| --- | ---: | ---: | ---: |
| Clean wrapper | 629.232 | 607.074 | -22.158 |
| CLI check finished | 629.157 | 607.001 | -22.156 |
| JVM check finished | 436.316 | 426.211 | -10.105 |
| Typechecker check finished | 312.414 | 304.611 | -7.803 |
| Expanded upstream CLI case | 14.520 | 13.875 | -0.645 |
| Registered Maps CLI control | 101.712 | 99.841 | -1.871 |
| All other CLI cases, summed | 487.849 | 470.042 | -17.807 |
| JVM cases, summed | 968.857 | 940.645 | -28.212 |
| Typechecker cases, summed | 141.295 | 137.624 | -3.671 |

The preceding accepted run is the start of this single-milestone
batch. The wrapper decreased by 3.521% and no individual case met
both growth thresholds. The packaged Comparison, sequence views,
explicit external inputs, and isolated distribution peers had a
6.515-second median in the candidate. The earlier initial range
checkpoint took 608.527 seconds. Its upstream case cost 5.479
seconds before the later approved iteration and formatter coverage.
The earlier Character span checkpoint took 568.122 seconds. The
607.074-second run narrows the cumulative difference from that
checkpoint to 38.952 seconds, compared with the independently
reviewed 61.110-second difference at the batch start.

All 1,258 computation inputs and the pinned bootstrap hashes matched
the pre-run, post-run and handoff manifests with SHA-256
`5ddbbb7f2a3720dcacc2352631a582b7de1f0d6ee59d768288fcb0b92cbd5347`
at base `fe9a706cce0c7c762a34b3764b84f5667381f83c`. The manifest
adds the checked measure-use selector and records no deletions.
The wrapper log, timeline, XML, manifests and comparisons are
under `%TEMP%/fenix-upstream-measured-index-candidate-1`.

Independent round 1 approved the same frozen computation inputs and
accepted the clean timings against the single-milestone batch start.
The four extra measure outputs and their runtime ownership checks
ran inside the existing CLI processes. All 696 clean results were
accepted for closure. No timing investigation was required.
[Independent approval and closure](r4-gate-audit.md#measured-integer-range-subscript-round-1-approval-and-closure)

## 2026-11-30 upstream inclusive Integer span slices

Temurin 25.0.4.1+1 and Gradle 9.2.1 on ESPERANZA, Windows 11 Pro
build 26200 and AMD Ryzen 9 5950X. The bootstrap JARs were provisioned
outside the build tree. The first focused run passed the registered
Maps case in 95.505 JUnit seconds and all 24 loop cases. The upstream
fixture used the reserved parameter name `value`. After correction
to `operand`, its focused replay passed in 13.878 JUnit seconds.
The upstream case extends the existing compiled and packaged
application and exercises the two bound directions through its
existing `show` body. No test identity or child process was added.

~~~powershell
$env:FENIX_BOOTSTRAP_LIB = Join-Path $env:LOCALAPPDATA 'ceylon-fenix/bootstrap/060c4faecb/lib'
.\gradlew.bat :cli:test --tests '*upstreamRangesShareOneCheckedLoopInThePackagedApplication' --tests '*invokesOriginalMapsAcrossIndependentLibraries' :jvm:test --tests '*LoopCompilerTest' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat :cli:test --tests '*upstreamRangesShareOneCheckedLoopInThePackagedApplication' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The stock JDK runs exercised direct Ceylon loops, both bound orders,
observable operand order, clipping and the pinned empty case.
Registered class bytes and the seven adjacent positioned refusals
matched the base.
[Ownership and stock reproduction](r4-gate-audit.md#2026-11-30-upstream-inclusive-integer-span-slices)

The frozen clean wrapper exited 0 in 552.9820971 seconds. All
696 test identities ran freshly and passed, with 101 CLI, 421 JVM
and 174 typechecker cases, zero failures, errors or skips. The CLI
finished last in both runs. The worker and deadline settings were
the same.

| Measure, seconds | Accepted measured-subscript batch start | Inclusive slice candidate | Change |
| --- | ---: | ---: | ---: |
| Clean wrapper | 607.074 | 552.982 | -54.091 |
| CLI check finished | 607.001 | 552.909 | -54.092 |
| JVM check finished | 426.211 | 329.306 | -96.905 |
| Typechecker check finished | 304.611 | 234.508 | -70.103 |
| Expanded upstream CLI case | 13.875 | 14.714 | +0.839 |
| Registered Maps CLI control | 99.841 | 86.489 | -13.352 |
| Other CLI cases, summed | 470.042 | 429.316 | -40.726 |
| JVM cases, summed | 940.645 | 717.881 | -222.764 |
| Typechecker cases, summed | 137.624 | 107.192 | -30.432 |

The preceding accepted measured-subscript run is the start of this
single-milestone batch. The wrapper decreased 8.910%. The expanded
case took 6.047% longer and no individual case met both growth
thresholds. The packaging peer group consists of packaged Comparison,
sequence views, explicit external inputs, and isolated distribution.
Its median was 6.141 seconds. Timing decreased broadly across unrelated
cases. The suite retains both public compile launches and both packaged
runs in the expanded CLI test.

All 1,258 computation paths and the pinned bootstrap hashes matched
the pre-run, post-run and handoff manifests with SHA-256
`bfb38af9e739fbf49ea83dbb0e852e8142e78a36fcca699f6f9eb34780ed623b`
at base `18b9b71ba57a7ecf9424b626cccbbaaef3186e5e`. Three computation
paths changed and no path was added or deleted. The wrapper log,
timeline, full JUnit XML, manifests, runtime transcripts, and
timing comparisons are under
`%TEMP%/fenix-upstream-inclusive-span-candidate-1`.

### Inclusive slice round 1 review and candidate 2

Independent round 1 found six member and bracket contexts that sent
the linked Iterable result to private sequence dispatch. A follow-up
type guard reproduced the carrier mismatch, and inspection showed
that the nonempty guard also assumed the private carrier. The
preliminary clean run stopped after the type guard reproduced it.
Candidate 2 adds all eight refusals to the existing grouped compiler
check and retains the real CLI and packaged positive runs. The preceding
552.982-second clean result remains evidence for candidate 1.
The final upstream-only focused replay passed in 14.177 JUnit seconds.
It used the focused CLI command above. The staged public compiler
matched all eight base refusal streams and existing exit statuses.
[Review and repair](r4-gate-audit.md#inclusive-integer-span-slice-review-round-1-and-repair)

The same clean command and environment completed on the final
candidate in 547.5154983 seconds, exit 0. The 101 CLI, 421 JVM
and 174 typechecker cases executed freshly with no failures,
errors or skips. The identity set is unchanged. The CLI
finished last in both candidate runs and the accepted baseline.

| Measure, seconds | Accepted measured subscript | Inclusive slice round 1 | Inclusive slice round 2 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 607.074 | 552.982 | 547.515 |
| CLI check finished | 607.001 | 552.909 | 547.441 |
| JVM check finished | 426.211 | 329.306 | 319.108 |
| Typechecker check finished | 304.611 | 234.508 | 230.208 |
| Expanded upstream CLI case | 13.875 | 14.714 | 14.075 |
| Registered Maps CLI control | 99.841 | 86.489 | 86.635 |
| Other CLI cases, summed | 470.042 | 429.316 | 427.399 |
| JVM cases, summed | 940.645 | 717.881 | 706.990 |
| Typechecker cases, summed | 137.624 | 107.192 | 103.507 |

The wrapper was 59.558 seconds faster than the accepted batch start
and 5.467 seconds faster than round 1. The expanded case took
0.200 seconds more than the accepted case and 0.639 fewer than
round 1. The same packaging peer group had a 6.129-second median.
No wrapper or individual growth threshold triggered in either
comparison.

All 1,258 computation paths and the pinned bootstrap hashes match
manifest SHA-256
`d7d6fe9a13d9629b33cbf5bf4697559bd9aebdd8dc2378a1093b807f6080ada0`
at base `18b9b71ba57a7ecf9424b626cccbbaaef3186e5e`. Three computation
paths changed and none was added or deleted. Pre-run, post-run and
handoff manifests, test XML, wrapper log, timing comparisons, and
all retained and upstream probes are under
`%TEMP%/fenix-upstream-inclusive-span-candidate-2-final`.

Independent round 2 approved the frozen candidate. It accepted
all 696 clean results and the timing comparison to the 607.0735339-second
batch start and 552.9820971-second first candidate. No growth
threshold triggered. The reviewed inputs were verified against
the staged files and committed locally.
[Independent approval and closure](r4-gate-audit.md#inclusive-integer-span-slice-round-2-approval-and-closure)

## 2026-11-30 upstream Integer range transport

Validation used Gradle 9.2.1 and Temurin 25.0.4.1+1 on ESPERANZA,
Windows 11 Pro build 26200, AMD Ryzen 9 5950X. The three pinned JARs
were provisioned outside the build tree. The focused run selected the
new floor-stop case and the existing upstream Iterable, subscript and
formatter case. The independent stock JDK 25 runs used the emitted Java
and the three bootstrap JARs. Both original private Measure helper
probes and the mixed carrier regression passed after the round 1 repair.
[Runtime and pruning evidence](r4-gate-audit.md#2026-11-30-upstream-integer-range-transport)

~~~powershell
$env:FENIX_BOOTSTRAP_LIB = Join-Path $env:LOCALAPPDATA 'ceylon-fenix/bootstrap/060c4faecb/lib'
.\gradlew.bat :cli:prepareCompiler :cli:test --tests '*CompileCommandTest.upstreamIntegerRangeSurvivesReturnLocalAndParameter' --tests '*CompileCommandTest.upstreamRangesShareOneCheckedLoopInThePackagedApplication' --offline --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Preliminary candidate 1 passed all 697 cases in 586.1615746 seconds,
with 102 CLI, 421 JVM and 174 typechecker cases and no failures, errors,
or skips. Round 1 found a private Measure regression outside that
coverage. The pre-run and post-run manifest SHA-256 is
`c78c4287d018666332df59184c81700f6fdd8a88983d1384c4e355a7ce37af3d`
at base `68c1e988bc7991e707935858de291b075d94a7fb`.
Its reports are under `%TEMP%/fenix-upstream-range-transport-candidate-1`.

Candidate 1 triggered the runtime growth screen. The preceding accepted
inclusive-slice candidate is also the start of this single-milestone
batch. Its clean wrapper took 547.5154983 seconds. The millisecond
timeline records a 38.646-second, 7.058% increase to candidate 1.
The timing investigation found that 34.612 seconds of the increase had
accumulated by `:jvm:check`, including 4.305 seconds before the JVM test
task started. The CLI-only tail increased 4.038 seconds. The new test took
3.589 JUnit seconds against a packaging-peer median of 6.326. The peers
exercise packaged Comparison, sequence views, explicit external inputs
and isolated distribution. The unchanged CLI cases increased by 30.355
JUnit seconds, JVM cases by 82.643 and typechecker cases by 5.397.
`StreamCompilerTest.failuresPropagateAtEachBoundaryAndInfiniteAlgorithmsStop`
increased from 10.540 to 18.914 seconds. It compiles one fixture without the
upstream runtime and exercises independent child JVM failures and bounded
stream consumption. The repair retains those process contracts.

The candidate 1 adjacent CLI probes overlapped its running test forks
from 15:33:23 to 15:34:22. Candidate 2 ran without overlapping probes.
Its clean check exited 0 after 574.2612904 seconds and all 697 cases
passed again. The CLI finished last, with JVM check complete at 342.130
seconds and CLI check at 574.175 seconds. The frozen manifest SHA-256 is
`f4b9b78c2e2fde4b116233179441715da5a8ba73c0cfa91a9d26367f1113f679`.
The wrapper grew 26.746 seconds (4.885%) from the accepted base.
No individual growth threshold triggered. The new case, expanded to
exercise the private helper repair, took 7.676 seconds against the
same packaging peer group's 6.182-second median. Its focused replay
took 6.597 seconds. Candidate 2 evidence is under
`%TEMP%/fenix-upstream-range-transport-candidate-2`. Round 2 found the
separate uncalled-helper regression described in the transport audit.

### Candidate 3 completion

The frozen clean wrapper exited 0 in 565.3861772 seconds. All 697 tests
ran freshly. There were 102 CLI tests, 421 JVM tests and 174 typechecker
tests, with no failures, errors or skips. The floor-stop and mixed
carrier regression adds one CLI identity and preserves every baseline
identity. Gradle staged the public compiler as part of the clean command.

| Measure, seconds | Accepted inclusive slice | Transport candidate 1 | Transport candidate 2 | Transport candidate 3 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper | 547.515 | 586.162 | 574.261 | 565.386 |
| CLI check finished | 547.441 | 586.091 | 574.175 | 565.311 |
| JVM check finished | 319.108 | 353.720 | 342.130 | 334.010 |
| Typechecker check finished | 230.208 | 262.014 | 243.423 | 242.010 |
| New upstream transport case | | 3.589 | 7.676 | 7.593 |
| Existing upstream CLI case | 14.075 | 14.652 | 14.190 | 14.289 |
| Other CLI cases, summed | 514.034 | 544.389 | 529.377 | 520.921 |
| JVM cases, summed | 706.990 | 789.633 | 750.796 | 736.439 |
| Typechecker cases, summed | 103.507 | 108.904 | 106.860 | 107.600 |

The pre-run, post-run and handoff manifests match SHA-256
`40d0265b0959dc52c4e73638dac881a01f7d0e5dc05cc151e33381868f8d4699`
at base `68c1e988bc7991e707935858de291b075d94a7fb`. The manifests,
three module XML inventories, wrapper log, task timeline, recorded
commands and stock JDK 25 transcripts are under
`%TEMP%/fenix-upstream-range-transport-candidate-3`.

### Candidate 3 runtime growth review

The wrapper exceeded the base by 17.871 seconds (3.264%), which triggers
the wrapper growth screen. It improved by 8.875 seconds from candidate 2.
The CLI finished last in all four runs. By JVM check completion the base
difference was 14.902 seconds, and the CLI-only tail differed by 2.968.
The new case takes 7.593 seconds, including two public CLI compilations,
separate JVM launches and the floor-stop JAR creation. The four packaging
peers have a median of 6.183 seconds. The existing upstream case increased
by 0.214 seconds. No individual growth threshold triggered.

The unchanged cases account for 6.887 additional summed JUnit seconds
in CLI, 29.449 in JVM and 4.093 in typechecker. The respective per-case
median differences are 0.002, 0.047 and 0.003 seconds. Those suites
overlap in wall time. The unchanged stream failure check was the one
individual threshold signal in candidate 1. Candidate 2 took 10.379
seconds for it, compared with the accepted base's 10.540 seconds.
Candidate 3 took 11.430 seconds.

The isolated replays used the same test, JDK and Gradle task and changed
only the staged JVM artifact with a temporary Gradle init script. The
base/candidate/candidate/base sequence measured 10.696, 10.046, 11.743
and 10.043 JUnit seconds. Independent review JVMs ran during that sequence
and after the clean timing had finished. The earlier uncontended replay
with the preliminary carrier-selection artifact measured 10.734, 9.934,
10.014 and 10.097 seconds. The 18.914-second spike from candidate 1 did
not reproduce in the unchanged case. The measurements and selected JAR
digests are under `%TEMP%/fenix-upstream-range-transport-candidate-3`.

Round 3 found a compatibility issue with a recursive helper group.
[Review and repair](r4-gate-audit.md#transport-review-round-3-and-repair)

### Candidate 4 completion

The focused cases passed in 13.895 and 6.662 JUnit seconds. The exact
recursive witness and a recursive Range-return variant both compiled
and ran on JDK 25, printing `4 8 7 6`. The clean completion wrapper
exited 0 at 588.5064885 seconds. All 697 cases executed freshly with
102 CLI, 421 JVM and 174 typechecker cases and zero failures, errors
or skips. The test identity set matches candidate 3 and adds one CLI
case to the accepted base.

The pre-run, post-run and handoff computation manifests and three pinned
archive digests match SHA-256
`d4c9fe613ab7ba8921aaf6c7cc8b105095ce92833096dfef8d53b84e703e8fa2`
at base `68c1e988bc7991e707935858de291b075d94a7fb`. The wrapper, timeline,
XML, manifests, comparisons and public CLI transcripts are under
`%TEMP%/fenix-upstream-range-transport-candidate-4`.
The manifest contains 1,260 computation paths, with five edited tracked
inputs and two added fixtures.

### Candidate 4 runtime growth review

| Measure, seconds | Accepted inclusive slice | Transport candidate 3 | Transport candidate 4 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 547.515 | 565.386 | 588.506 |
| CLI check finished | 547.441 | 565.311 | 588.415 |
| JVM check finished | 319.108 | 334.010 | 330.321 |
| Typechecker check finished | 230.208 | 242.010 | 239.614 |
| New upstream transport case | | 7.593 | 7.575 |
| Existing upstream CLI case | 14.075 | 14.289 | 14.260 |
| Other CLI cases, summed | 514.034 | 520.921 | 544.469 |
| JVM cases, summed | 706.990 | 736.439 | 729.154 |
| Typechecker cases, summed | 103.507 | 107.600 | 106.298 |

The wrapper increase from the preceding accepted clean run, which is
also the milestone batch start, was 40.991 seconds (7.487%). The CLI
finished last. The JVM check completion difference was 11.213 seconds,
and the CLI-only tail increased 29.761 seconds. The packaging peers
have a median of 6.228 seconds. The 7.575-second new case and all existing
cases are below their individual growth screens. Changes in the two
upstream CLI cases between candidates 3 and 4 were -0.018 and -0.029
seconds. The CLI's unchanged cases increased by 30.435 summed JUnit
seconds from the accepted base, and the JVM and typechecker cases
increased by 22.164 and 2.791 respectively.

The exact candidate 4 JVM artifact replayed
`StreamCompilerTest.failuresPropagateAtEachBoundaryAndInfiniteAlgorithmsStop`
under identical JDK and Gradle settings. Base/candidate/candidate/base
JUnit times were 12.263, 10.949, 11.294 and 11.035 seconds. Its clean
candidate 4 result was 11.754 seconds. Those measurements are in
`matched-timing.json` and the replay XML. The elapsed increase observed
in candidate 1 did not reproduce.

The CLI-only increase in candidate 4 occurred in largely unchanged
cases. For example, the captured Callable library case took 4.733
seconds in the accepted clean run and 7.530 in candidate 4, and the
partial grammar and typecheck diagnostic case took 4.009 and 6.404
seconds. The latter exits in the frontend, before JVM lowering. Matching
the two cases back-to-back with only the staged compiler distribution
changed gave these results:

| CLI test, JUnit seconds | Base | Candidate 4 | Candidate 4 | Base |
| --- | ---: | ---: | ---: | ---: |
| Captured Callable libraries | 14.862 | 14.699 | 14.803 | 14.911 |
| Partial errors and grammar warnings | 4.297 | 4.311 | 4.369 | 4.457 |
| Complete focused wrapper | 21.081 | 20.754 | 20.850 | 21.063 |

The isolated Callable case includes setup shared by the larger CLI suite,
so the isolated columns compare with one another. Both controls retain
their original subprocesses and assertions. Their full-run increases
did not recur when the accepted and candidate binaries ran under the
same conditions. The diagnostic command, distributions, hashes and XML
are recorded in `matched-cli-timing.ps1`, `matched-cli-timing.json` and
`cli-timing-dist-files.json` in the candidate evidence directory. The
candidate 4 JVM and CLI matched timing windows had no independent review
processes running.

Round 4 found a compatibility issue in the propagated derived Sequential
case. Candidate 5 limits the new signature agreement checks to exact Range.
[Review and repair](r4-gate-audit.md#transport-review-round-4-and-repair)

### Candidate 5 completion

The focused cases passed in 14.138 and 6.714 JUnit seconds. The exact
Sequential-return review witness compiled and ran on JDK 25, printing
`4 5 6 8 7 6`, and the prior recursive and reordered relay probes also
passed. The clean completion wrapper exited 0 at 570.0314177 seconds.
All 697 tests executed freshly, with 102 CLI, 421 JVM and 174
typechecker cases and zero failures, errors or skips. The preceding
candidate's full coverage remains and the same CLI identity now
includes the derived Sequential control.

The pre-run, post-run and handoff manifests of 1,260 computation paths
and the three pinned bootstrap JARs match SHA-256
`a98c721a83f9211b9b969962e9a9248e78346d991bc0f158f061a827b09fdb0f`
at base `68c1e988bc7991e707935858de291b075d94a7fb`. The timed wrapper,
task timeline, full test XML, matched JVM timing artifacts and
stock validation transcripts are under
`%TEMP%/fenix-upstream-range-transport-candidate-5`. The matched CLI
controls from candidate 4 are archived with that candidate.

### Candidate 5 runtime growth review

| Measure, seconds | Accepted inclusive slice | Transport candidate 4 | Transport candidate 5 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 547.515 | 588.506 | 570.031 |
| CLI check finished | 547.441 | 588.415 | 569.959 |
| JVM check finished | 319.108 | 330.321 | 335.625 |
| Typechecker check finished | 230.208 | 239.614 | 243.324 |
| New upstream transport case | | 7.575 | 7.526 |
| Existing upstream CLI case | 14.075 | 14.260 | 14.242 |
| Other CLI cases, summed | 514.034 | 544.469 | 524.887 |
| JVM cases, summed | 706.990 | 729.154 | 736.519 |
| Typechecker cases, summed | 103.507 | 106.298 | 106.035 |

The wrapper grew 22.516 seconds (4.112%) from the accepted base and
finished 18.475 seconds sooner than candidate 4. The CLI finished last.
The 16.517 seconds accumulated at JVM check completion triggered a
matched replay of the unchanged stream control against the exact frozen
JVM artifact. The CLI-only tail gained 6.001 seconds, below the 7.526
seconds of the added case. The same four packaging peers had a median
of 6.223 seconds. The existing upstream case increased by 0.167 seconds.
No individual growth threshold triggered. The unchanged CLI, JVM and
typechecker cases respectively increased by 10.853, 29.529 and 2.528
summed JUnit seconds.

Candidate 4's matched CLI packaging and frontend controls bound the
prior CLI tail finding. Candidate 5's CLI tail grew 6.001 seconds
versus the prior increase of 29.761 seconds. Its implementation change
filters proof records in the upstream exact Range compatibility path.
The two unchanged controls execute outside that path.

The final stream case ran in 11.457 JUnit seconds during the clean
suite. The exact artifact was measured against the accepted base in an
uncontended base/candidate/candidate/base replay. The JUnit times were
10.677, 10.016, 9.994 and 10.376 seconds. The original 18.914-second
candidate 1 increase did not recur. The unchanged tests' broader
variation, modest CLI-only tail increase and matched controls account
for the runtime growth signal without altering launch, packaging or
failure coverage.

Independent round 5 approved this clean result and the runtime growth
investigation. Closure reconciled the staged and committed inputs
with the approved manifest.
[Approval and closure](r4-gate-audit.md#range-transport-round-5-approval-and-closure)

## 2026-11-30 upstream String traversal

Four focused CLI cases passed, including the new packaged String traversal
case and the existing upstream range, source-defined Iterable, and mixed
Float and StringBuilder witnesses. The compiler and fixtures were frozen at
base `b63c985e0316f7aa3b8ab262a2ec21c5c1c96b89` for the full run.
[Implementation and application evidence](r4-gate-audit.md#2026-11-30-upstream-string-traversal)

### Initial clean run

On Windows 11 Pro build 26200 and a Ryzen 9 5950X with Temurin 25.0.4.1+1
and Gradle 9.2.1, the timed wrapper command was:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 at **674.906 seconds**, above the 630-second limit.
All 698 tests ran freshly, with 103 CLI, 421 JVM and 174 typechecker cases
and zero failures, errors or skips. The coverage change is one packaged
CLI case that covers both String paths. The pre-run and post-run manifests
match at SHA-256 `07bc6d0a20667ef14c6465d8fb4d907f6ca01891d378834bae67200eadc703b3`.
They include both added fixture paths and account for deletions (none).
The pinned JARs came from `%LOCALAPPDATA%/ceylon-fenix/bootstrap/060c4faecb/lib`.
The build and compiler inputs came from this checkout, cached Gradle inputs
and those explicit JARs. The production build and compiler contain no
reference to the sibling checkout.

| Measure, seconds | Accepted range transport | Initial String run | Change |
| --- | ---: | ---: | ---: |
| Clean wrapper | 570.031 | 674.906 | +104.875 |
| CLI check finished | 569.959 | 674.824 | +104.865 |
| JVM check finished | 335.625 | 402.722 | +67.097 |
| Typechecker check finished | 243.324 | 315.224 | +71.900 |
| New packaged String case | | 3.844 | |
| Existing mixed Float and StringBuilder case | 19.811 | 25.328 | +5.517 |
| Other CLI cases, summed | 526.844 | 617.390 | +90.546 |
| JVM cases, summed | 736.519 | 886.756 | +150.237 |
| Typechecker cases, summed | 106.035 | 151.352 | +45.317 |

The CLI check finished last. The wrapper was 18.398% slower than the
preceding milestone and 66.379 seconds (10.908%) slower than the first
accepted bootstrap range application's 608.527-second clean run.
The new String case was below the 7.479-second median of the four
existing separate-compile and packaged-launch peers (`sequenceViewsRangesAndJoinsRunInClassesAndJars`,
`explicitDirectoryAndJarInputsStayExternalAtRuntime`,
`linkedComparisonBatchExitRunsInClassesAndJars`, and
`isolatedDistributionCompileRunJdepsAndJar`). The retained Float case
crossed both individual growth thresholds. Overall growth also reached
code outside the patch, including 148 of the 174 typechecker cases.
The in-run host sample showed background Code processes and Defender
consuming CPU, with no sustained disk queue demonstrated by that sample.

The timed wrapper log, timeline, JUnit XML, host sample and both
baseline comparisons are under `%TEMP%/fenix-upstream-string-candidate-1`.
The preceding and first bootstrap reports are under
`%TEMP%/fenix-upstream-range-transport-candidate-5` and
`%TEMP%/fenix-upstream-range-candidate-4`, respectively.

### Matched runtime growth investigation

The affected mixed Float and StringBuilder case and the unchanged range
transport case ran on alternating exact staged compiler distributions.
The focused test override selected each distribution for the public CLI
and the fixtures' worker processes, and put that same JVM compiler JAR on
the direct test classpath. Every replay passed.

| Distribution | Float and StringBuilder, JUnit seconds | Range transport, JUnit seconds |
| --- | ---: | ---: |
| Accepted range transport | 27.213 | 6.961 |
| String candidate | 26.685 | 6.895 |
| String candidate | 25.880 | 7.161 |
| Accepted range transport | 26.640 | 6.922 |

The case that crossed the growth screen averaged 26.283 seconds on the
String candidate and 26.927 seconds on the accepted distribution. The
unchanged control differed between distributions by at most 0.239 seconds.
The measurements support ordinary variation for the initial Float
timing increase. The slowed, unchanged JVM and typechecker suites and
the host sample support a host-wide timing effect. The samples do not
identify the contribution of any particular process. Total reported CPU
usage fell from 35% in the initial sample to 7% near the end of the
matched replays, with the previously active Code and Defender processes
each below the sample's 10% per-process reporting threshold. The frozen
inputs were retried with the same clean command under these quieter
conditions. The matched JARs, override, individual logs and JUnit XML
are archived under `%TEMP%/fenix-upstream-string-candidate-1`.

### Frozen clean retry

The identical command and Windows/JDK environment produced a successful
fresh run in **665.692 seconds**, still 35.692 seconds over budget. All
698 cases passed, with the same 103 CLI, 421 JVM and 174 typechecker cases
and zero failures, errors or skips. The pre-run, post-run and handoff
manifests cover 1,262 computation paths and the three pinned archives.
All match the initial run's `07bc6d0a20667ef14c6465d8fb4d907f6ca01891d378834bae67200eadc703b3`.

| Measure, seconds | Accepted range transport | Retry | Change |
| --- | ---: | ---: | ---: |
| Clean wrapper | 570.031 | 665.692 | +95.660 |
| CLI check finished | 569.959 | 665.616 | +95.657 |
| JVM check finished | 335.625 | 460.832 | +125.207 |
| Typechecker check finished | 243.324 | 327.230 | +83.906 |
| New packaged String case | | 3.714 | |
| Existing mixed Float and StringBuilder case | 19.811 | 24.580 | +4.769 |
| Other CLI cases, summed | 526.844 | 608.480 | +81.636 |
| JVM cases, summed | 736.519 | 1011.763 | +275.244 |
| Typechecker cases, summed | 106.035 | 150.166 | +44.131 |

The CLI finished last. Wrapper growth remained 16.782% against the
preceding milestone and 57.165 seconds (9.394%) against the first
bootstrap range application's clean run. The new case stayed below
the same peers' 7.142-second median. Compared with the preceding
milestone, no individual case crossed both case growth thresholds.
The replayed Float and range controls stayed stable across compiler
distributions. Sustained broad-workload growth remains the blocker,
including the unchanged typechecker. The milestone remains open at the
timing gate.

The retry wrapper log, task timeline, all test XML, host sample,
comparisons and handoff manifest are under
`%TEMP%/fenix-upstream-string-candidate-2`.

### Instrumented clean attempt after round 1

The review kept the timing finding open and requested a longer idle
preflight. Thirteen 10-second samples over 120.592 seconds measured
3.171–5.324% total processor utility, with a median of 4.035%. Frequency
held at 3401 MHz and 100% of the processor information counter's maximum.
Total disk queue peaked at 0.013. Code peaked at 0.933% of one logical
processor's capacity, and Defender used 2.644% at the median and peaked
at 10.208%. The Windows page input rate had a median of 8.465 pages per
second and at least 29,774 MiB of RAM was available. This sustained
preflight was materially quieter than the two earlier in-run samples.

The same clean wrapper command ran without product, build or fixture
changes. A separate read-only PowerShell collector sampled frequency,
CPU utility, per-process CPU, physical disk queues and paging every ten
seconds. Transient invalid process counter entries are omitted. The
collector did not change any background processes or host settings.
Because the Windows wildcard counter retained the process instances from
the start of its sampled session, a second collector began tracking
process CPU deltas by PID during the run. It discovered Java workers
and other processes that started after the initial sample.
[Independent review](r4-gate-audit.md#string-traversal-independent-review-round-1)

The wrapper exited 0 at **667.997 seconds**, 37.997 seconds above budget.
All 698 tests executed freshly and passed, with 103 CLI, 421 JVM and 174
typechecker cases and zero failures, errors or skips. The pre-run,
post-run and handoff manifests match the previous runs at SHA-256
`07bc6d0a20667ef14c6465d8fb4d907f6ca01891d378834bae67200eadc703b3`.
The CLI finished last at 667.924 seconds. The JVM check finished at
462.430 seconds and the typechecker at 329.527 seconds. The wrapper was
97.966 seconds (17.186%) slower than accepted range transport and 59.470
seconds (9.773%) slower than the first accepted bootstrap application.

The new String case took 3.867 seconds against a 7.280-second median for
the same packaging peers. The existing mixed Float case triggered the
individual screen at 24.818 seconds versus 19.811 seconds. It previously
ran at 25.328 and 24.580 seconds, and matched compiler replays showed no
speed loss. The unchanged mixed Byte case triggered at 26.340 seconds
versus 20.006 seconds. Other CLI cases used 610.474 summed JUnit seconds
versus 526.844. JVM cases used 1017.296 versus 736.519, and typechecker
cases used 149.446 versus 106.035. The broad-workload finding remains
open, including the new Byte timing signal.

The main host log has 67 samples across 663.747 seconds. Compared with
the quiet preflight, processor utility rose to a 40.122% median and a
78.001% peak. Frequency stayed at 3401 MHz and maximum frequency remained
at 100%. Total disk queue had a 0.004 median and 0.193 peak. Page input
had a median of 41.892 pages per second and a peak of 2170.985. Available
memory stayed at or above 26,199 MiB. Defender used a median 39.926% and a
peak 152.161% of one logical processor. Across the 55 dynamic process
intervals, Code used a median 106.566% and a peak 254.146% of one logical
processor. Code accumulated approximately 512.375 core-seconds over
those intervals. Java accumulated 1946.422 core-seconds. These samples
document substantial concurrent activity and broad timing drift. They
measure coexistence, so per-process attribution of the wall-time gap
remains uncertain. The timing gate remains open.

The complete wrapper and timeline, JUnit XML, host and dynamic process
telemetry, scripts, comparisons and handoff manifest are under
`%TEMP%/fenix-upstream-string-candidate-3`.

### Isolated checkout clean completion

The experiment changed the checkout location to
`E:/fenix-validation/upstream-string-round2-20261130/ceylon-fenix`, on
the same NTFS volume and outside the active product editor workspace.
The directory contained a fresh copy of the 1,262 frozen computation
paths. It had no inherited VCS metadata, project-local Gradle data or
build outputs. The normal Temurin 25.0.4.1+1 and Gradle 9.2.1 daemon and
global caches were reused on the same Windows host. The three pinned
JARs, worker limits, deadlines, task selection and wrapper arguments
were identical. Editor and system settings were untouched.

Before the wrapper ran, 13 samples over 120.578 seconds measured a median
3.474% processor utility and 0% Code CPU. The preceding instrumented
preflight measured 4.035% and 0%, respectively. The timed command, run
from the replica, was:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 at **625.168 seconds**. All 698 tests freshly ran,
with 103 CLI, 421 JVM and 174 typechecker cases and zero failures,
errors or skips. The pre- and post-run replica manifests and the original
checkout manifest at handoff all matched the frozen computation manifest
at SHA-256 `07bc6d0a20667ef14c6465d8fb4d907f6ca01891d378834bae67200eadc703b3`.

| Measure, seconds | Accepted range transport | Instrumented open checkout | Isolated checkout |
| --- | ---: | ---: | ---: |
| Clean wrapper | 570.031 | 667.997 | 625.168 |
| CLI check finished | 569.959 | 667.924 | 625.066 |
| JVM check finished | 335.625 | 462.430 | 428.566 |
| Typechecker check finished | 243.324 | 329.527 | 305.666 |
| New packaged String case | | 3.867 | 3.733 |
| Mixed Float and StringBuilder case | 19.811 | 24.818 | 23.658 |
| Mixed Byte case | 20.006 | 26.340 | 21.972 |
| Other unchanged CLI cases excluding mixed Float, summed | 526.844 | 610.474 | 571.548 |
| JVM cases, summed | 736.519 | 1017.296 | 946.449 |
| Typechecker cases, summed | 106.035 | 149.446 | 140.735 |

The CLI finished last. The isolated run is 42.829 seconds faster than
the identical-source open-checkout run. Its CLI tail after JVM check
was 196.500 seconds versus 205.494. In the comparable window from 120
to 620 seconds after each wrapper started, Code used 8.188 core-seconds
on the replica versus 496.312 with the editor checkout, each measured
from 49 intervals. Median utility for the complete host in that window
was 26.637% on the replica versus 39.427%. Defender used a median
25.558% of one logical processor versus 41.196%. Frequency stayed at
3401 MHz and the median total disk queue across each complete run was
0.004. The location change reduced concurrent CPU activity and recovered
the suite timing budget without changing any validation coverage. The
process measurements leave the exact contribution of each background
process uncertain.

The wrapper is 55.136 seconds (9.672%) slower than the preceding
accepted run, and the same-host unchanged checker and JVM controls
were slower as well. The increment versus the first accepted bootstrap
application was 16.641 seconds (2.735%), below its combined growth
screen. The existing upstream range case crossed the individual
screen against the first bootstrap version, whose 5.479-second case
covered only the original application. The later accepted 14.242-second
case includes additional witnesses and refusal cases. It took 14.672
seconds in the replica, up 0.430 seconds from the preceding accepted
run. The new String case ran below the 6.745-second median of the
previously named packaging peers. No individual case crossed the
growth thresholds compared with the preceding accepted run. The
previous Float/range matched replays and the matching replica hashes
support the case and wrapper timing investigation.

The clean log, all test XML, task timeline, command, environment,
process samples and PID roles, comparisons, and original and replica
manifests are under
`E:/fenix-validation/upstream-string-round2-20261130/evidence`.
Independent round 3 accepted the frozen run and closed the timing
finding. The staged and committed inputs were reconciled with the same
reviewed manifest.
[Approval and closure](r4-gate-audit.md#string-traversal-round-3-approval-and-closure)
## 2026-11-30 upstream command-line word counter

The milestone began at `0a19c7d5`. Candidate 1 used Temurin JDK
25.0.4.1+1, Gradle 9.2.1, four global Gradle workers, and the same
three pinned upstream JARs as the accepted String traversal case.
The clean command ran from a fresh replica outside the editor workspace
on the same Windows 11 host and E: volume.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **631.912 seconds**, above the 630-second cap.
All 700 tests freshly ran with zero failures, errors or skips. Totals
were 105 CLI, 421 JVM and 174 typechecker. The 1,266 computation
paths and three bootstrap archives matched before and after the
replica run and in the original working tree. Candidate 1 is manifest
`0cd36106f88f489935524b2aea33eee8fed2ce1e67f0be8347e50c170a8d26b8`.

| Measure, seconds | Bootstrap range candidate 4 | Accepted String traversal | Word counter candidate 1 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 625.168 | 631.912 |
| CLI check finished last | 608.487 | 625.066 | 631.834 |
| JVM check finished | 345.498 | 428.566 | 423.541 |
| Typechecker check finished | 242.998 | 305.666 | 301.634 |
| Packaged word counter | | | 4.176 |
| Packaged argument boundary probe | | | 4.189 |
| Packaged String traversal | | 3.733 | 3.718 |

The wrapper grew 6.745 seconds (1.079%) over String traversal and
23.386 seconds (3.843%) from the batch start. The latter triggers
investigation. The two new cases took 8.365 seconds together on the
last task. Their peer median was 6.247 seconds across the packaged
String traversal, isolated distribution, explicit inputs, sequence views
and linked comparison cases. The other 102 CLI cases took 594.959
summed seconds versus 595.206 before, with median change −0.001 seconds.
The unchanged JVM and typechecker totals fell 10.723 and 2.951 summed
seconds respectively compared with String traversal. The only case
flagged against batch start was the expanded range case (5.479 to
14.247 seconds). It took 14.672 seconds in the accepted String traversal
run after adding the source-defined Iterable and formatter consumers, and
did not grow in this milestone. The JVM and typechecker work remained
more expensive than at batch start, even with no test changes in those
projects. Their unchanged work explains part of the wider host difference
without changing which task finished last.

The new CLI work explains the observed increase on the critical path
since String traversal. The word counter requires a public compiler
subprocess, stock Java compilation, packaging and three launches.
The argument boundary case also made a compiler subprocess, second
Java compilation and JAR, though its distinct observable contract is
value transport through a helper and correct arguments in a real Java
launch. The timing fix keeps the word counter's packaging contract and
uses the ordinary in-process CLI command for the helper's checked
compilation. The helper launches the generated classes directly with
the same three runtime JARs. It still checks the exact carrier, output
inventory and argument contents. The independent stock-tool helper
package remains reproducible with `manual.ps1`.

Candidate 1 evidence is in
`E:/fenix-validation/word-counter-candidate-1-20261130/evidence`.
See `completion.json`, `timeline.tsv`, the JUnit XML under `cli`,
`jvm` and `typechecker`, `comparison-vs-predecessor.json`,
`comparison-vs-bootstrap-start.json` and the manifest copies. System
sampling during completion measured 27.914% median processor utility,
0.004 median disk queue and 0% median Code CPU on one core. Neither
the completion log nor the sampled host shows a stall to correct.

### Word counter candidate 2

The second frozen candidate is
`d197e8697bc9844ff39433aaf1f91cc998dff94e3016e585edbaf8492523fe73`.
Its only computation change from candidate 1 is the CLI test wiring
described above. The same six focused cases passed. In these runs the
helper case fell from 3.728 to 1.964 seconds (−1.764), while the stock
word counter moved from 3.965 to 3.910 and the stock label printer
from 3.755 to 3.688 seconds. This is a focused comparison, before the
clean wrapper measurement.

The same clean command in the second fresh replica exited 0 in
**628.074 seconds**, 1.926 seconds under the cap. All 700 tests ran
freshly with zero failures, errors or skips. Totals were 105 CLI,
421 JVM and 174 typechecker. The 1,266 computation paths and all
three archive hashes matched in the replica before and after the
run and in the original working tree.

| Measure, seconds | Candidate 1 | Candidate 2 |
| --- | ---: | ---: |
| Clean wrapper | 631.912 | 628.074 |
| CLI check finished last | 631.834 | 628.001 |
| JVM check finished | 423.541 | 427.259 |
| Typechecker check finished | 301.634 | 300.544 |
| Word counter with stock Java compilation and packaging | 4.176 | 4.145 |
| Argument boundaries through helpers | 4.189 | 1.775 |
| Packaged String traversal | 3.718 | 3.658 |

The helper case saved 2.414 seconds in the matched clean comparison.
The wrapper saved 3.839 seconds. Both candidates kept the same four
argument examples and exact outputs through the helper, one fresh JVM
launch for that behavior, and identical parser and backend code.
The permanent word-counter case still uses the real CLI and launches
the same stock-compiled JAR in three fresh JVMs. Independently repeating
the stock-tool helper packaging on candidate 2 confirmed all four
argument boundaries and their order. The packaged peer median was
6.635 seconds.

The clean wrapper grew 2.906 seconds (0.465%) over accepted String
traversal. The 102 other CLI cases took 593.122 summed seconds, down
from 595.206. The unchanged JVM and typechecker cases also took less
summed time. No case triggered the growth screen against that candidate.
Compared with the bootstrap start, wrapper growth remained 19.547
seconds (3.212%). The expanded range case measured 14.076 seconds
against 5.479 at the batch start and 14.672 at String traversal. The
four cases added since the bootstrap start total 16.633 seconds
across range transport, String traversal, word counting and argument
transport. Those cases and the earlier expanded range cover distinct
behaviors. Other shared CLI cases show no broad increase against
either baseline. The helper's duplicated tooling was the removable
critical-path cost found in this milestone. The named package and
launch contracts account for its remaining measured work.

Candidate 2 evidence is in
`E:/fenix-validation/word-counter-candidate-2-20261130/evidence`.
See `completion.json`, `timeline.tsv`, the JUnit XML under `cli`,
`jvm` and `typechecker`, `comparison-vs-predecessor.json`,
`comparison-vs-bootstrap-start.json`, `comparison-vs-candidate-1.json`,
and `manual-stock.log`. Median processor utility was 27.750% and
median Code CPU was 0% of one core, close to the first replica run.

### Word counter candidate 3

The first review found three `String[]` compatibility regressions in
candidate 2. The revised sequence boundary shares the private carrier
with existing sequence values. The test reuses the saved-argument
probe to exercise ordinary empty, listed and indexed sequences as
well as a single helper called with both sources. CLI coverage remains
105 cases, with the mixed case now also launching once without arguments.

The same six focused cases passed. The helper increased from 1.964
seconds in candidate 2 to 2.566 seconds, reflecting its extra sequence
operations and empty launch. The reference word counter's emitted
Java was byte-identical to candidate 2. The reviewer’s exact three
separate sources and both stock-packaged applications were also
verified outside the timed suite.

Candidate 3 used the same clean command, Temurin JDK 25.0.4.1+1,
Gradle 9.2.1, four workers, and pinned jars in a fresh replica on the
same Windows host. It exited 0 in **629.139 seconds**, 0.861 seconds
under the cap. The 1,266 computation paths and three bootstrap archives
matched in the replica before and after the run and in the original
workspace. The frozen manifest SHA-256 is
`4062abcc9ff0dfcc74e269f78c3c33b7bf86e9f7021b80ac0d4d5643c90bfa00`.
All 700 tests ran freshly without failures, errors or skips.
Totals were 105 CLI, 421 JVM and 174 typechecker.

| Measure, seconds | Candidate 2 | Candidate 3 |
| --- | ---: | ---: |
| Clean wrapper | 628.074 | 629.139 |
| CLI check finished last | 628.001 | 629.049 |
| JVM check finished | 427.259 | 406.253 |
| Typechecker check finished | 300.544 | 310.252 |
| Word counter with stock Java compilation and packaging | 4.145 | 4.295 |
| Argument boundaries through helpers | 1.775 | 1.813 |
| Packaged String traversal | 3.658 | 3.744 |

The expanded helper grew 0.038 seconds in the paired clean runs.
It now verifies the three original sequence behaviors and two
actual JVM launches. Its case still avoids duplicate stock packaging.
The packaged peer median for the reference word counter was 6.608 seconds.
The wrapper grew 1.065 seconds (0.170%) over candidate 2 and 3.971 seconds
(0.635%) over accepted String traversal. The 102 other CLI cases took
593.657 summed seconds against 595.206 in String traversal. No existing
case crossed the growth threshold against either recent candidate.

Against the bootstrap start, the wrapper grew 20.612 seconds (3.387%).
The expanded range case measured 14.524 seconds against 5.479 at the
start and 14.672 at String traversal. The four cases added since the
bootstrap start total 17.556 seconds. The accumulated CLI case work
is comparable to candidate 2, where the duplicated helper packaging
was removed. The other batch-only case flag is discussed below.

The batch comparison also flagged boxed Comparison linkage at 15.951
seconds versus 10.766 at the start. Since the Iterable milestone this
case performs the first genuine compiler startup-cache recording for
later source launches. The same case took 15.590 seconds in the
[accepted Iterable run](#2026-11-29-upstream-empty-and-source-defined-iterable-application),
14.936 at String traversal, 14.943 in word-counter candidate 1, and
14.691 in candidate 2. It builds and exercises a source-built runtime,
so both upstream argument branches stay inactive. A matched focused
run in the candidate 2 and 3 replicas ran the same case in 13.630
and 13.509 seconds. Both kept the subprocess, JAR and loader checks.
The clean and focused results attribute the 1.260-second case increase
in the latest clean run to timing variation rather than the sequence
fix. The `focused-comparison-linkage.xml` reports preserve the pair.

Evidence is in
`E:/fenix-validation/word-counter-candidate-3-20261130/evidence`.
It includes `completion.json`, `timeline.tsv`, the JUnit XML under
`cli`, `jvm` and `typechecker`, comparison reports against the accepted
predecessor, bootstrap start and candidate 2, plus `reviewer-witnesses.log`
and `manual-stock.log`. Median processor utility during the run was
31.528%, median disk queue was 0.004 and median Code CPU was 0% of one core.

## 2026-11-30 compiler-focused test pruning

The word-counter baseline at `b96259db` had 700 passing cases. Removed 15
cases for historical product selection and slice-specific build-input pins.
In retained tests, removed checks for exact private carrier names, allocation
reports, source-provider bookkeeping and generated inventory rows. The
separate-library map test now builds its runtime via the builder CLI before
compiling and running the Ceylon consumers. It still exercises real Java and
Ceylon linkage, registration, runtime ownership and generated method dispatch.

During edits, the focused `LanguageLibraryBuilderTest`, `LoopCompilerTest`
and `invokesOriginalMapsAcrossIndependentLibraries` run passed. The first
incremental completion on Windows 11 Pro, Temurin 25.0.4.1+1 and Gradle
9.2.1 passed all 685 cases in 632.390 seconds (exit 0). CLI finished last.
The run exceeded the 630-second budget by 2.390 seconds. Its four standalone
Java-consumer tests for the minimal, boxed Integer, boxed Comparison and
boxed ordering slices used 19.001 summed JUnit seconds. Removed these
historical artifact checks. Retained Fenix-compiled application and library
tests cover the corresponding compiler paths, including separate compilation,
and the original extrema still have an independent Java consumer.

Completion command for both candidates:

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The final incremental wrapper exited 0 in **549.706 seconds** with 681
passes (407 JVM, 174 frontend and 100 CLI), zero failures, errors or skips.
All three test tasks ran freshly. The JUnit IDs differ from the accepted
700-case suite by exactly the 19 retired cases. The map integration case
still compiled and ran its consumers and took 92.577 seconds. The four
removed Java slice probes accounted for 19.001 seconds on the first run;
other cases also ran faster, so the 82.683-second wrapper difference
cannot all be attributed to their removal. Gradle reports are in each
module's `build/test-results/test`; the two wrapper logs and stopwatch
results are under `%TEMP%/fenix-test-prune-49c29507`.

## 2026-12-01 upstream ballot tally

The frozen candidate at baseline `4cca4a32` passed the clean offline suite
on Windows 11 Pro 10.0.26200, AMD Ryzen 9 5950X, Temurin 25.0.4.1+1 and
Gradle 9.2.1 using four maximum workers. The checkout was a byte-identical
replica with no sibling legacy checkout. The original, staged, before-run
and after-run manifests match all 1,268 computation paths and all three
pinned upstream JAR hashes.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **558.134 seconds** with **683 passes** across
102 CLI, 407 JVM and 174 frontend cases and zero failures, errors or skips.
Each test task ran freshly. The CLI check finished last at 558.063 seconds.
The [19 earlier retirements](#2026-11-30-compiler-focused-test-pruning)
account for the drop from the 700-case word-counter suite before the two
new ballot cases. Both new cases run the generated program. The packaged
case checks the upstream calls and the three acceptance launches. The
saved-result case exercises a different String iterable producer and the
direct argument receiver. The helper-boundary regression retains its
real JVM launches after removing private code and layout assertions.

### Ballot tally runtime growth review

| Measure, seconds | Accepted word counter | Ballot tally |
| --- | ---: | ---: |
| Clean wrapper | 629.139 | 558.134 |
| CLI check finished | 629.049 | 558.063 |
| JVM check finished | 406.253 | 328.364 |
| Typechecker check finished | 310.252 | 239.963 |
| Packaged word counter | 4.295 | 4.115 |
| Packaged String traversal | 3.744 | 3.735 |
| Argument boundaries through helpers | 1.813 | 1.368 |

The wrapper was 71.005 seconds (11.286%) faster than
[word-counter candidate 3](#word-counter-candidate-3) and 50.393 seconds
(8.281%) faster than the [608.527-second bootstrap start](#2026-11-29-upstream-134-range-application).
The comparison uses clean runs with the same command, JDK and worker limit.
The 549.706-second test-pruning run above was incremental.

The packaged tally took 4.306 seconds. The median for the existing
packaged word counter and String traversal cases was 3.925 seconds.
Those cases use the same staged compiler, stock Java compilation and
packaging helper. The saved-result case took 1.262 seconds, compared with
1.368 seconds for the argument-boundary case, which also compiles in process
and launches a JVM against the pinned runtime. The changed and new cases
remain below the growth thresholds. Median change for the same cases
outside the edited CLI cases was −0.102 seconds for 97 CLI cases, −0.344 for
407 JVM cases and −0.041 for 174 frontend cases against the accepted word
counter. JUnit seconds measure work under overlapping forks.

Two case screens remain visible against the older bootstrap start. The
expanded range case took 5.479 seconds at the start, 14.524 in the accepted
word counter and 15.633 in this run. The accepted case includes additional
range and refusal witnesses. The boxed Comparison linkage case took 10.766,
15.951 and 15.766 seconds. It includes the first compiler startup-cache
recording, as measured in the [preceding clean and matched focused runs](#word-counter-candidate-3).
Both cases retain their accepted workloads. The range case's latest change
was 1.109 seconds and the Comparison case was 0.185 seconds faster than its
accepted result.

Evidence is in `E:/fenix-validation/ballot-tally-candidate-1-20261201/evidence`.
It includes `completion.json`, `completion.log`, `timeline.tsv`, JUnit XML
under `cli`, `jvm` and `typechecker`, and the numerical comparisons in
`comparison-vs-word-counter.json` and `comparison-vs-bootstrap-start.json`.
[Stock-tool reproduction](r4-gate-audit.md#2026-12-01-upstream-ballot-tally)

## 2026-12-01 upstream character histogram

The frozen candidate at base `1c6c715d` ran on Windows 11 Pro
10.0.26200, AMD Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1.
The manifest for the original inputs and the staged, pre-run and post-run
replica matches on 1,270 paths and three pinned JARs. The replica has no
sibling legacy checkout.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **648.109 seconds**, with **686 passes** across
105 CLI, 407 JVM and 174 frontend cases and zero failures, errors or
skips. All test tasks ran freshly. Coverage adds the packaged histogram,
the Integer frequency witness and the located rejection of Map lookup.
The coverage count grows by three from the ballot tally.

### Character histogram runtime growth review

| Measure, seconds | Bootstrap range start | Accepted ballot tally | Histogram candidate 1 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 558.134 | 648.109 |
| CLI check finished last | 608.487 | 558.063 | 648.031 |
| JVM check finished | 345.498 | 328.364 | 430.936 |
| Typechecker check finished | 242.998 | 239.963 | 310.236 |

The wrapper grew by 89.975 seconds (16.121%) against the preceding
[ballot tally](#2026-12-01-upstream-ballot-tally) and 39.582 seconds
(6.505%) against the [bootstrap range start](#2026-11-29-upstream-134-range-application).
Both growth screens apply. The wrapper also exceeds the 630-second
completion limit. The timing finding is open.

| New case, JUnit seconds | Case | Peer median |
| --- | ---: | ---: |
| Stock-packaged histogram | 4.003 | 4.437 |
| Integer frequencies with checked helpers | 1.099 | 1.796 |
| Located Map lookup rejection | 1.341 | 2.678 |

The first peer group consists of the stock-packaged ballot, word counter
and String traversal. The second consists of the saved-literal and
argument-boundary cases, which compile in process and launch against the
pinned runtime. The third uses the located null-key rejection. None of the
new or existing cases crosses its individual screen against the ballot.
The accepted batch-start signals still appear for range packaging and
boxed Comparison linkage. Their candidate times are 14.908 and 15.875
seconds, compared with 15.633 and 15.766 in the ballot tally. The same
case workloads remain in force.

Median change for unchanged cases against the ballot was +0.246 seconds
across 97 CLI cases, +0.394 across 407 JVM cases, and +0.041 across 174
frontend cases. JVM and frontend test-case work increased from 711.128
to 948.889 summed seconds and from 110.651 to 139.929, respectively.
136 of 174 unchanged frontend cases slowed, even though no frontend
computation inputs changed. The accepted word counter had a similar
139.772 seconds of frontend work. These overlapping test times measure
work and cannot explain the wrapper delta by addition.

Evidence is in
`E:/fenix-validation/character-histogram-candidate-1-20261201/evidence`,
including `completion.json`, `completion.log`, `timeline.tsv`, JUnit XML
under `cli`, `jvm` and `typechecker`, and the numerical comparisons
`comparison-vs-ballot.json` and `comparison-vs-bootstrap-start.json`.
[Stock-tool reproduction](r4-gate-audit.md#2026-12-01-upstream-character-histogram)

### Matched CLI timing and immutable staging

The CLI task finished last in both clean runs. Three controls ran serially
from each frozen replica in ballot, histogram, histogram, ballot order.
The same JDK and Gradle wrapper selected the same cases with an isolated
test worker. All 12 cases passed with the following command.

~~~powershell
.\gradlew.bat :cli:test --rerun --offline --no-build-cache --console=plain --max-workers=4 --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.upstreamBallotTallyPassesFrequencyMapBetweenCheckedHelpers'
~~~

| Seconds | Ballot A1 | Histogram B1 | Histogram B2 | Ballot A2 | Median delta |
| --- | ---: | ---: | ---: | ---: | ---: |
| CLI wrapper | 126.904 | 124.116 | 121.779 | 119.023 | −0.016 |
| Original Maps across libraries | 94.036 | 94.692 | 92.880 | 90.524 | +1.506 |
| Source streams and transactional failures | 25.273 | 22.612 | 22.774 | 22.357 | −1.122 |
| Packaged ballot tally | 4.460 | 4.370 | 4.366 | 4.412 | −0.068 |

The Original Maps case added 15.863 seconds in the clean run. Its
matched median difference was 1.506 seconds, within the accepted pair's
3.512-second spread. The focused wrapper difference was 0.016 seconds
in the opposite direction. Along with the unchanged frontend and JVM
controls, the paired replay supports run-to-run variation in the
clean run. The separate 630-second gate still applies.

The CLI fixture harness now shares the existing immutable compiler JAR
copy among ordinary compile tests. The archive mutation and standalone
relocation cases still receive their own copies. Tests retain separate
working directories, homes, launch scripts, emitted classes and packaged
outputs. The staged compiler-path change neither removes a test nor
substitutes in-process calls for fresh subprocesses. Using the same
JDK Files.copy operation, an alternating probe measured a median of
0.675 seconds for staging and removing 80 private distributions versus
0.083 seconds for six copies, a direct saving of 0.593 seconds.
This saving alone cannot recover the candidate 1 timing overage. The
matched controls and staging probe are in the candidate 1 evidence.

### Character histogram candidate 2 completion

The same clean offline command and sibling-free setup passed all 686
tests in **632.102 seconds**, with 105 CLI, 407 JVM and 174 frontend
cases freshly executed. The wrapper exited 0 with zero failures, errors
or skips. The current CLI, JVM and frontend checks finished at 632.016,
417.216 and 298.117 seconds. The candidate kept the same production
compiler and fixture inputs. Only the CLI harness differs from candidate
1.

The wrapper was 16.007 seconds faster than candidate 1, 73.968 seconds
(13.253%) slower than the accepted ballot tally and 23.575 seconds
(3.874%) slower than the bootstrap start. The measured staging savings
account for about 0.593 seconds in isolation. Unchanged frontend and
JVM checks also finished 12.119 and 13.720 seconds faster than candidate
1. Both wrapper growth screens still apply and the wrapper remained
2.102 seconds over budget.

The histogram, Integer witness and lookup diagnostic took 3.994,
1.427 and 1.142 JUnit seconds, against their peer medians of 4.032,
1.728 and 2.592. No individual case crosses a screen against the ballot.
The previously reviewed batch-start Comparison and range cases took
16.293 and 13.890 seconds respectively, compared with 15.766 and
15.633 in the ballot tally.

The pre-run and post-run manifest SHA-256 is
`bdf7267b845c4f328d7e38d436e90272709b6c60204a0cf9489ee199a0b8355c`.
The comparison reports, focused and full XML, wrapper log and task
timeline are under
`E:/fenix-validation/character-histogram-candidate-2-20261201/evidence`.

### Fixture worker and archive timing probe

The next candidate keeps the existing external fixture workers and
per-command deadlines. A builder worker now accepts up to eight commands
before recycling, and a stock JDK tool worker accepts up to 24.
Each request still has its own output files, original arguments, exit
and stream checks. The production compiler, standalone public CLI runs,
packaged application launches and Gradle worker counts have the same
inputs and behavior. Test archive mutations retain the original entry
order, absence and replacement recipes and use zero compression for the
short-lived rewritten archive.

| Setup seconds | Earlier A1 | Revised B1 | Revised B2 | Earlier A2 | Median saving |
| --- | ---: | ---: | ---: | ---: | ---: |
| Eight runtime fixture builds | 17.360 | 14.191 | 14.354 | 17.405 | 3.110 |
| Sixteen stock javac and jar pairs | 2.322 | 1.503 | 1.417 | 2.396 | 0.899 |
| Sixty archive rewrites | 0.596 | 0.204 | 0.178 | 0.514 | 0.364 |

The worker probe used the existing fixture worker and compared each
runtime JAR's complete SHA-256 across the four runs. The stock pairs
checked that each JAR contains the expected emitted class bytes and the
rewrite probe compared entry order, names and SHA-256 payloads for all
240 archives. Probe sources and transcripts are in the candidate 2
evidence. The timings measure representative fixture setup with other
Gradle work idle.

### Character histogram candidate 3 completion

The same clean offline command and sibling-free replica passed all
**686 tests in 604.423 seconds**, with 105 CLI, 407 JVM and 174 frontend
tests freshly executed. The wrapper exited 0 with zero failures, errors
or skips. The margin under the 630-second limit is 25.577 seconds.
The staging and test-worker changes kept the three new behaviors and
every prior test.

| Measure, seconds | Ballot tally | Histogram candidate 2 | Histogram candidate 3 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 558.134 | 632.102 | 604.423 |
| CLI check finished last | 558.063 | 632.016 | 604.321 |
| JVM check finished | 328.364 | 417.216 | 421.821 |
| Typechecker check finished | 239.963 | 298.117 | 301.020 |

The wrapper was 27.679 seconds faster than candidate 2 and 4.104
seconds faster than the 608.527-second bootstrap start. The
46.289-second increase (8.293%) against the ballot still triggers
the wrapper screen. The matched clean and focused evidence is
available for independent review.

The histogram took 3.813 JUnit seconds against a 4.040-second median
for stock-packaged peers. The Integer witness took 1.101 against
1.675 for peers that compile in process and launch against the
pinned runtime. The lookup diagnostic took 1.159 against 2.435
for the located null-key rejection. None crosses a growth screen.
The packaged ballot, saved-literal regression, word counter, String
iteration and argument-boundary cases took 4.265, 1.502, 4.040,
3.585 and 1.848 seconds. No existing case crossed the individual
screen against the ballot. The expanded range case remains flagged
against the bootstrap start with 13.632 seconds versus 5.479 at the
start and 15.633 in the ballot tally. Its previously reviewed coverage
remains in force.

The median change for cases outside the changed CLI behavior group
was +0.018 seconds for 97 CLI cases, +0.345 for 407 JVM cases, and
+0.019 for 174 frontend cases against the ballot. The CLI controls
took 557.656 summed seconds versus 519.222. The JVM and frontend
controls took 924.463 and 136.214 versus 711.128 and 110.651.
Against candidate 2, the 100 remaining CLI cases took 563.729
versus 592.827 summed seconds while unchanged JVM and frontend
work remained near the candidate 2 measurements. The individually
measured fixture savings account for some of the improvement.
The focused paired replay and the broad variation in unchanged
tasks provide context for the residual ballot difference.

The frozen manifest SHA-256
`60308048110318a21d403aa17e38916cb28a0054275bd41063ca1071fa0aa6a4`
matches the replica before and after the command. The wrapper log,
timeline, test XML and comparison JSON are under
`E:/fenix-validation/character-histogram-candidate-3-20261201/evidence`.

### Character histogram round 1 timing approval

The independent reviewer closed the growth finding on 2026-12-01. The
604.423-second wrapper passed the 630-second limit. Against the ballot,
394 of 407 unchanged JVM cases and 136 of 174 unchanged frontend cases
were slower. In the matched CLI replay the candidate and ballot wrapper
medians differed by 0.016 seconds, and the Original Maps median
difference of 1.506 seconds was within the accepted pair's
3.512-second spread. The reviewer accounted for the residual wrapper
signal as run-to-run variation and the measured cost of the new coverage.
The historical range case retained its reviewed coverage and took
13.632 seconds, down from 15.633 in the ballot run.
[Review and closure](r4-gate-audit.md#histogram-round-1-approval-and-closure)

## 2026-12-01 frequency-map lookup candidate 1

The sibling-free replica at base `ed4803d9` ran on Windows 11 Pro
10.0.26200, AMD Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1.
The frozen manifest covers 1,272 computation paths and three pinned JARs
with SHA-256 `e6eb64c742152c4146ea847b70cf828c49540ba1324057be1d679f169d423a9a`.
The staged, pre-run and post-run manifests match.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 with **687 freshly executed passes** in **649.215
seconds**. The totals are 106 CLI, 407 JVM and 174 frontend tests, with
zero failures, errors or skips. The wrapper exceeds the 630-second budget
by 19.215 seconds. Coverage adds the stock-packaged ballot lookup, replaces
the Character lookup rejection with executable hit, miss and lazy fallback
checks, and expands the Integer and literal String frequency witnesses.
[Stock-tool and mixed sequence evidence](r4-gate-audit.md#2026-12-01-upstream-frequency-map-lookup)

| Measure, seconds | Accepted histogram | Batch-start range | Lookup candidate 1 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 604.423 | 608.527 | 649.215 |
| CLI check finished last | 604.321 | 608.487 | 649.110 |
| JVM check finished | 421.821 | 345.498 | 418.215 |
| Typechecker check finished | 301.020 | 242.998 | 286.617 |

The wrapper grew by 44.793 seconds (7.411%) against the preceding
[histogram](#character-histogram-candidate-3-completion) and by 40.689
seconds (6.686%) against the [batch-start range](#2026-11-29-upstream-134-range-application).
Both growth screens apply. The CLI task accounts for the longer critical
path against the preceding run. Its unchanged cohort grew from 575.207
to 617.318 summed JUnit seconds, with a median increase of 0.197 seconds
across 102 cases. Of those, 89 increased. JVM and frontend unchanged
cohorts decreased from 924.463 to 900.428 and from 136.214 to 134.433
summed seconds. No individual case crosses a screen against the histogram.
The previously reviewed range packaging case takes 13.643 seconds,
compared with 13.632 for the histogram and 5.479 at the batch start.

| Lookup coverage, JUnit seconds | Histogram | Lookup candidate 1 | Candidate peer median |
| --- | ---: | ---: | ---: |
| Stock-packaged ballot lookup | | 3.931 | 4.285 |
| Character lookup and lazy fallback | 1.159 (rejection) | 1.088 | 1.865 |
| Integer entry and lookup witness | 1.101 | 1.047 | |
| Literal ballot entry and lookup witness | 1.502 | 1.865 | |

The stock-packaged peers are the ballot tally, histogram, word counter
and String traversal. The Character peers compile in process and launch
the argument-boundary, Integer frequency and literal-ballot witnesses
against the pinned runtime. The new and expanded cases remain below the
individual growth screens. The wrapper finding remains open.

The wrapper log, timeline, fresh JUnit XML and comparison JSON are in
`E:/fenix-validation/frequency-map-lookup-candidate-1-20261201/evidence`.
Both retained baseline report sets are in the adjacent `baselines` directory.

### Frequency-map lookup matched CLI replay

The three unchanged CLI cases with the largest clean-run increases and the
stock-packaged ballot control ran from the frozen histogram and lookup
replicas in histogram, lookup, lookup, histogram order. All 16 cases passed.
The worker configuration, JDK and pinned JARs match the clean run. Each
invocation used `:cli:test --rerun --offline --no-build-cache --console=plain
--max-workers=4` and selected those four cases.

| Seconds | Histogram A1 | Lookup B1 | Lookup B2 | Histogram A2 | Lookup median delta |
| --- | ---: | ---: | ---: | ---: | ---: |
| Focused wrapper | 50.294 | 40.994 | 42.122 | 41.077 | −4.128 |
| Character cursor and protocol libraries | 19.080 | 14.124 | 15.037 | 14.264 | −2.092 |
| Source singleton and private sequences | 9.571 | 7.232 | 7.362 | 7.254 | −1.116 |
| Comparison in class directories and JARs | 15.032 | 13.596 | 13.699 | 13.707 | −0.722 |
| Packaged ballot tally | 4.222 | 4.248 | 4.312 | 4.151 | +0.094 |

The clean runs report the same 25 cached source launches and 16 compiler
fixture requests. The focused replay supports run-to-run variation for the
largest unchanged control increases. The 649.215-second run remains above
the completion limit. The replay script, JUnit XML and wrapper receipts are
under `evidence/matched-cli` in the candidate directory.

### Frequency-map lookup same-input clean confirmation

The same clean offline command on the same host, JDK and worker
configuration passed all **687 tests in 539.488 seconds**, with 106 CLI,
407 JVM and 174 frontend tests freshly executed. The wrapper exited 0
with zero failures, errors or skips and 90.512 seconds of budget headroom.
The fresh sibling-free replica retained the candidate 1 manifest before
and after execution. No code, build, fixture or pinned archive changed
between the two runs.

| Measure, seconds | Accepted histogram | Batch-start range | Lookup first clean | Lookup confirmation |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper | 604.423 | 608.527 | 649.215 | 539.488 |
| CLI check finished last | 604.321 | 608.487 | 649.110 | 539.418 |
| JVM check finished | 421.821 | 345.498 | 418.215 | 316.732 |
| Typechecker check finished | 301.020 | 242.998 | 286.617 | 231.533 |

The wrapper was 64.934 seconds faster than the preceding histogram,
69.039 seconds faster than the batch-start range and 109.727 seconds
faster than the first run on identical inputs. The stock-packaged ballot
lookup took 3.887 JUnit seconds against a 3.990-second peer median. The
Character fallback case took 0.983 against a 1.202-second peer median and
1.159 seconds for the previous rejection. The expanded Integer and
literal-ballot cases took 0.962 and 1.202 seconds, down from 1.101 and
1.502 in the accepted histogram. The previously reviewed range packaging
case took 13.251 seconds, compared with 13.632 for the histogram and
5.479 at the batch start. No new or expanded case crosses a screen.

In the matched-input comparison, 101 of 104 unchanged CLI controls held
or improved their timing. Their summed durations fell from 622.337 to
514.523 seconds. The unchanged JVM and frontend cohorts fell from
900.428 to 691.662 and from 134.433 to 105.193 summed seconds. These changes
in unchanged work and the alternating CLI replay support run-to-run
variation for the first wrapper increase. Both clean runs used the same
25 cached source launches and 16 compiler fixture requests. The timing
finding and the retained historical range cost are ready for independent
review.

The wrapper log, timeline, fresh JUnit XML, manifest copies and comparisons
against both baselines and the first run are in
`E:/fenix-validation/frequency-map-lookup-clean-retry-20261201/evidence`.

### Frequency-map lookup round 1 timing approval

The independent reviewer closed the growth finding on 2026-12-01. The
539.488-second wrapper meets the 630-second limit and is faster than both
accepted baselines. The reviewer independently recalculated the case times,
compared the unchanged cohorts and verified the alternating CLI replay.
The largest unchanged CLI increases did not recur in the matched replay.
The confirmation's 3.887-second packaged lookup, 0.983-second Character
fallback and expanded cases each stayed below their growth screens. The
review accepted the previously accounted-for range packaging cost, which
fell from 13.632 to 13.251 seconds against the preceding run. The first
649.215-second run remains in the retained validation record.
[Review and closure](r4-gate-audit.md#frequency-map-lookup-round-1-approval-and-closure)

## 2026-12-01 upstream Iterable excerpt candidate 1

The sibling-free replica at base `31decd1b` ran on Windows 11 Pro
10.0.26200, AMD Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1.
The 1,274 computation paths and three pinned JARs have manifest SHA-256
`0755b89dd2573abc134f9e888dfbe33a6153f6e4b38800593418b1d274a9505a`.
The staged, pre-run and post-run manifests match.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 with **688 freshly executed passes** in **643.592
seconds**, 13.592 seconds above the 630-second budget. The totals are 107
CLI, 407 JVM and 174 frontend tests, with zero failures, errors or skips.
The suite adds the stock-packaged Character excerpt and expands the
packaged range case with the lazy, repeatable Integer page witness.
[Execution evidence](r4-gate-audit.md#2026-12-01-upstream-iterable-excerpts)

| Measure, seconds | Accepted lookup | Batch-start range | Excerpt candidate 1 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 539.488 | 608.527 | 643.592 |
| CLI check finished last | 539.418 | 608.487 | 643.510 |
| JVM check finished | 316.732 | 345.498 | 442.262 |
| Typechecker check finished | 231.533 | 242.998 | 316.263 |

The wrapper grew by 104.104 seconds (19.297%) against the preceding
[lookup](#frequency-map-lookup-same-input-clean-confirmation) and 35.065
seconds (5.762%) against the [batch-start range](#2026-11-29-upstream-134-range-application).
Both wrapper growth screens apply. Compared with the lookup run, 104 of
105 unchanged CLI cases, 403 of 407 JVM cases, and 140 of 174 frontend
cases took longer. Their summed durations rose from 503.436 to 597.075,
691.662 to 967.851, and 105.193 to 142.580 seconds, respectively.

The new excerpt took 5.688 seconds against a 4.059-second median for the
packaged String traversal, word counter, ballot tally, histogram and
ballot lookup. The expanded range case took 14.219 seconds, 0.968 seconds
above the lookup run. Its 5.479-second batch-start reference predates the
range packaging work accounted for at lookup approval. The unchanged
Float transport case crossed the individual screen at 24.331 seconds,
up from 18.735. The unchanged Original Maps case had the largest absolute
increase, 18.292 seconds (22.824%). Both clean runs report 25 cached source
launches and 16 compiler fixture requests.

The first lookup clean run recorded 23.939 seconds for the same unchanged
Float transport case, 0.392 seconds below the excerpt run. The excerpt
wrapper was 5.623 seconds faster than that lookup run, which had identical
inputs to the accepted lookup confirmation. Those two lookup measurements
give context for the spread seen in unchanged cases.

The wrapper log, timeline, fresh JUnit XML and baseline comparisons are in
`E:/fenix-validation/character-excerpt-candidate-1-20261201/evidence`.

### Iterable excerpt matched CLI replay

The expanded range case, flagged Float case, isolated-stream control and
stock-packaged lookup control ran in lookup, excerpt, excerpt, lookup
order. All 16 cases passed. The frozen replicas used the same host, JDK,
four-worker limit and runtime archives. The driver selected the four cases
with `:cli:test --rerun --offline --no-build-cache --console=plain
--max-workers=4` and left the CLI test fork limit in effect.

| Seconds | Lookup A1 | Excerpt B1 | Excerpt B2 | Lookup A2 | Excerpt median delta |
| --- | ---: | ---: | ---: | ---: | ---: |
| Focused wrapper | 75.086 | 71.507 | 70.864 | 67.837 | −0.277 |
| Packaged range and Integer page | 15.373 | 15.825 | 16.177 | 14.867 | +0.881 |
| Float transport across singleton consumers | 25.882 | 26.753 | 25.713 | 24.436 | +1.074 |
| Isolated source streams | 26.715 | 22.754 | 23.015 | 22.821 | −1.883 |
| Packaged ballot lookup | 4.295 | 4.085 | 4.152 | 3.935 | +0.003 |

The targeted comparison preserves all four executable cases. The Float
median increase is smaller than the spread of the accepted input pair.
The expanded range witness adds 0.881 seconds in the matched replay,
close to its 0.968-second increase in the clean comparison. The focused
wrappers and unchanged controls support run-to-run variation for the
larger clean increase. A clean run within budget is still required.
The four logs, XML files, receipt times and comparison JSON are under
`evidence/matched-cli` in the candidate directory.

### Iterable excerpt same-input clean confirmation

The same clean offline command on the same host, JDK and worker
configuration passed all **688 tests in 627.850 seconds**, with 2.150
seconds of budget headroom. There were 107 CLI, 407 JVM and 174 frontend
passes and no failures, errors or skips. The fresh sibling-free replica
and the working checkout matched the candidate 1 manifest. Both clean
runs reported 25 cached source launches and 16 compiler fixture requests.

| Measure, seconds | Accepted lookup | Batch-start range | Excerpt first clean | Excerpt confirmation |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper | 539.488 | 608.527 | 643.592 | 627.850 |
| CLI check finished last | 539.418 | 608.487 | 643.510 | 627.746 |
| JVM check finished | 316.732 | 345.498 | 442.262 | 430.545 |
| Typechecker check finished | 231.533 | 242.998 | 316.263 | 313.546 |

The confirmation grew by 88.362 seconds (16.379%) against accepted lookup
and 19.324 seconds (3.175%) against the batch start. Both wrapper screens
apply. It was 15.742 seconds faster than the first run on identical inputs.
Against accepted lookup, 94 of 105 unchanged CLI cases, 396 of 407 JVM
cases, and 142 of 174 frontend cases grew. Summed durations for those
cohorts were 503.436 to 580.266, 691.662 to 938.090, and 105.193 to
140.491 seconds, respectively. Relative to the batch start, unchanged
CLI work fell from 563.939 to 547.190 summed seconds, while JVM and
frontend work grew from 752.479 to 938.090 and 111.371 to 140.491 seconds.

The Character excerpt took 5.660 seconds against a 3.984-second median
across the same five packaged peers. The expanded case took 14.580
seconds, 1.329 seconds above accepted lookup. Its increase against the
5.479-second batch-start reference includes the previously reviewed
range packaging cost. Float transport took 23.534 seconds, 4.799 seconds
above accepted lookup and 0.405 seconds below the first lookup clean run.
No individual case crosses a screen against accepted lookup in this run.

The same-input differences across unchanged work, the first lookup run,
and the matched CLI replay support run-to-run variation for the observed
wrapper growth. The short excerpt application and the measured 0.881-second
increase for the Integer witness in the matched replay account for the
added coverage. The timing finding is ready for independent review.

The wrapper log, timeline, fresh JUnit XML, manifest copies and comparisons
against both baselines and the first run are in
`E:/fenix-validation/character-excerpt-clean-retry-20261201/evidence`.

### Iterable excerpt round 1 timing approval

The independent reviewer closed the finding on 2026-12-01. The
627.850-second confirmation met the 630-second budget by 2.150 seconds.
The 643.592-second first run remains in the record. The reviewer
recalculated both clean comparisons and verified the matched CLI replay.
The replay's 0.881-second increase for the expanded range case measured
the added Integer witness, with the wrapper median 0.277 seconds faster.
The unchanged Float case's 1.074-second median increase was within the
accepted pair's 1.446-second spread. The Character excerpt and expanded
range case both stayed below their individual screens against accepted
lookup. The timing variation across unchanged tasks and cases accounts
for the remaining wrapper growth.
[Review and closure](r4-gate-audit.md#iterable-excerpt-round-1-approval-and-closure)

## 2026-12-01 upstream Iterable predicate count candidate 1

The sibling-free replica at base `2fb0225f` ran on Windows 11 Pro
10.0.26200, AMD Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1.
The 1,276 computation inputs and three pinned JARs have manifest SHA-256
`6f9d48d812129bdc3f2f849b91862cdb534b0b7c77033d1b4c5bfc803002f54f`.
The staging, pre-run, post-run and working-tree manifests match.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 with **689 freshly executed passes** in **601.160
seconds**, 28.840 seconds below the 630-second budget. The totals are
108 CLI, 407 JVM and 174 frontend tests, with zero failures, errors or
skips. Coverage adds a stock-packaged Character count application and
extends the packaged range case with a stored bound Integer predicate.
[Implementation and stock-tool checks](r4-gate-audit.md#2026-12-01-upstream-iterable-predicate-counts)

| Measure, seconds | Accepted excerpt | Batch-start range | Count candidate |
| --- | ---: | ---: | ---: |
| Clean wrapper | 627.850 | 608.527 | 601.160 |
| CLI check finished last | 627.746 | 608.487 | 601.088 |
| JVM check finished | 430.545 | 345.498 | 394.339 |
| Typechecker check finished | 313.546 | 242.998 | 296.140 |

The wrapper improved by 26.690 seconds (4.251%) from the preceding
[excerpt](#iterable-excerpt-same-input-clean-confirmation) and by 7.366
seconds (1.211%) from the [batch-start range](#2026-11-29-upstream-134-range-application).
The new case used 4.371 JUnit seconds against a 4.163-second median
for packaged String traversal, word count, ballot tally, histogram,
ballot lookup and Character excerpt. The expanded range case moved
from 14.580 to 14.381 seconds. No case crossed a screen against the
accepted excerpt. The summed durations of unchanged cases fell from
585.926 to 558.218 seconds in CLI and from 938.090 to 864.113 in JVM,
and rose from 140.491 to 142.756 in the frontend.

Two case screens remain visible against the batch start. The earlier
range packaging cost was accounted for at preceding approvals and is
within that accepted workload at 14.381 seconds against 5.479 at the
batch start. The unchanged boxed Comparison across processes and
application loaders rose to 16.234 seconds from 10.766 at the batch
start and 15.102 in the excerpt. The earlier
[ballot tally review](#2026-12-01-upstream-ballot-tally)
recorded that this case includes the first compiler startup-cache
recording, a cost introduced before M14. The wrapper log, timeline,
baseline comparisons and fresh JUnit XML are in
`E:/fenix-validation/iterable-count-candidate-1-20261201/evidence`.

### Predicate count matched CLI replay

The boxed Comparison case, expanded range case and packaged Character
excerpt control ran in excerpt, count, count, excerpt order. The
replicas used the same host, JDK, pinned JARs and four-worker limit.
Each invocation selected those three cases with
`:cli:test --rerun --offline --no-build-cache --console=plain --max-workers=4`.
All 12 executions passed.

| Seconds | Excerpt A1 | Count B1 | Count B2 | Excerpt A2 | Count median delta |
| --- | ---: | ---: | ---: | ---: | ---: |
| Focused wrapper | 30.531 | 29.898 | 29.279 | 28.648 | −0.001 |
| Boxed Comparison across processes and loaders | 10.619 | 10.724 | 10.670 | 10.068 | +0.354 |
| Packaged range and bound Integer predicate | 13.240 | 13.110 | 12.621 | 12.591 | −0.050 |
| Packaged Character excerpt | 4.468 | 4.205 | 4.264 | 4.320 | −0.159 |

The Comparison increase from the batch start did not recur at the same
scale in the matched replay. The 0.354-second median increase is within
the 0.551-second spread of the accepted input pair. The expanded range
retains the earlier packaging and range checks. Its matched median
improved by 0.050 seconds with the bound-predicate witness. These
measurements, the prior analysis of compiler startup-cache recording
and the 601.160-second clean run are ready for independent review.
The four logs, XML files, receipts and comparison are in
`evidence/matched-cli` in the candidate directory.

## 2026-12-01 upstream Iterable predicate count candidate 2

The round 1 correction adds direct and typed dispatch coverage for
source `actual count` and exercises the callable supplied to the
override. The test count is unchanged. The sibling-free replica at
`2fb0225f` used the same Windows 11 Pro 10.0.26200 host, AMD Ryzen 9
5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. The 1,276 computation inputs
and three pinned JARs have manifest SHA-256
`7df55db562f3a26d93bdbd4b55666e27defe9c5070d8d62a3e1608d35617ee2c`.
The staging, pre-run and post-run manifests match.
[Round 1 dispatch correction](r4-gate-audit.md#iterable-predicate-count-round-1-dispatch-correction)

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The first wrapper exited 0 with **689 freshly executed passes** in
**634.850 seconds**, 4.850 seconds over budget. No test failed, errored
or skipped. The totals are 108 CLI, 407 JVM and 174 frontend tests.

| Measure, seconds | Accepted excerpt | Batch-start range | Count candidate 1 | Count candidate 2 first clean |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper | 627.850 | 608.527 | 601.160 | 634.850 |
| CLI check finished last | 627.746 | 608.487 | 601.088 | 634.746 |
| JVM check finished | 430.545 | 345.498 | 394.339 | 433.646 |
| Typechecker check finished | 313.546 | 242.998 | 296.140 | 307.139 |

The wrapper grew by 7.000 seconds (1.115%) from the accepted excerpt,
26.324 seconds (4.326%) from the batch start and 33.690 seconds
(5.604%) from count candidate 1. The latter two comparisons cross
the wrapper screen. The changed packaged range case used 14.430
seconds versus 14.381 for candidate 1 and 14.580 in the accepted
excerpt. The Character count took 4.365 seconds, 0.006 below candidate
1 and 0.252 above its 4.114-second packaged peer median. No case
crossed a screen against the accepted excerpt or candidate 1.
The batch-start Comparison and packaged range case screens remain
visible at 15.889 versus 10.766 and 14.430 versus 5.479 seconds.

Against candidate 1, unchanged CLI and JVM cohort durations rose
562.589 to 596.476 and 864.113 to 953.100 summed seconds. The frontend
cohort went from 142.756 to 140.806. The largest increases for unchanged
CLI cases were 3.697 seconds in the isolated source streams test and
3.612 seconds in Byte transport through independent singleton consumers.
Both remained below the case threshold. The frozen replica's logs,
timeline, JUnit XML and comparisons are in
`E:/fenix-validation/iterable-count-candidate-2-20261201/evidence`.

### Predicate count override matched CLI replay

The expanded range case, boxed Comparison and isolated source stream
controls ran from the frozen count candidate 1, candidate 2, candidate 2
and candidate 1 replicas. Each invocation selected the same three cases
with `:cli:test --rerun --offline --no-build-cache --console=plain --max-workers=4`.
All 12 executions passed.

| Seconds | Count 1 A1 | Count 2 B1 | Count 2 B2 | Count 1 A2 | Count 2 median delta |
| --- | ---: | ---: | ---: | ---: | ---: |
| Focused wrapper | 53.860 | 50.490 | 49.556 | 51.147 | −2.480 |
| Boxed Comparison across processes and loaders | 12.040 | 11.833 | 11.198 | 12.936 | −0.973 |
| Packaged range and bound Integer predicate | 13.678 | 13.632 | 13.310 | 13.419 | −0.078 |
| Isolated source streams | 25.943 | 23.176 | 23.295 | 23.027 | −1.249 |

The bounded dispatch correction retained the prior range checks and
added both source override entry paths and a predicate invocation
from the override. The changed case held its prior cost in the clean
and matched runs. The largest unchanged CLI increase from the first
clean comparison did not recur. Both results support variation in
unchanged work as the source of the wrapper growth. A clean result
within budget is still required. The matched logs, receipts, JUnit XML
and comparison are in `evidence/matched-cli` in candidate 2.

### Predicate count override same-input clean confirmation

The same clean offline command on the same host, JDK and worker
configuration passed all **689 tests in 629.849 seconds**, leaving
**0.151 seconds** below the 630-second budget. The wrapper exited 0.
There were 108 CLI, 407 JVM and 174 frontend passes, with zero failures,
errors or skips. The fresh sibling-free replica and the working checkout
matched the candidate 2 input manifest.

| Measure, seconds | Accepted excerpt | Batch-start range | Count candidate 1 | Candidate 2 first | Candidate 2 confirmation |
| --- | ---: | ---: | ---: | ---: | ---: |
| Clean wrapper | 627.850 | 608.527 | 601.160 | 634.850 | 629.849 |
| CLI check finished last | 627.746 | 608.487 | 601.088 | 634.746 | 629.768 |
| JVM check finished | 430.545 | 345.498 | 394.339 | 433.646 | 437.468 |
| Typechecker check finished | 313.546 | 242.998 | 296.140 | 307.139 | 308.762 |

The confirmation grew by 1.999 seconds (0.318%) from accepted excerpt,
21.323 seconds (3.504%) from the batch start and 28.689 seconds (4.772%)
from count candidate 1. It improved by 5.001 seconds on the same inputs.
No case crossed the threshold against accepted excerpt, candidate 1 or
the first run. The Character count took 4.345 seconds against a
4.094-second median for the same six packaged peers. The expanded
range took 14.401 seconds versus 14.381 for candidate 1 and 14.580 in
accepted excerpt. The prior batch-start range cost remains visible.
Boxed Comparison took 15.154 seconds, below its batch-start screen.

Against candidate 1, the unchanged CLI cohort rose from 562.589 to
589.892 summed seconds and the JVM cohort rose from 864.113 to 956.254.
Relative to accepted excerpt, those same cohorts went from 585.926
to 585.547 and from 938.090 to 956.254 seconds. Isolated source streams
took 27.768 seconds, 3.813 above candidate 1. In the matched replay,
it was 1.249 seconds faster and the changed packaged range case was
0.078 seconds faster. These measurements and earlier accounting for
the shared packaging costs support timing variation across unchanged
work. Independent review can check the first run, confirmation and replay
together.

The wrapper log, timeline, fresh JUnit XML and comparisons against
the accepted excerpt, batch start, count candidate 1 and the first
candidate 2 run are in
`E:/fenix-validation/iterable-count-dispatch-clean-retry-20261201/evidence`.

### Predicate count override round 2 timing approval

The independent reviewer closed the timing finding on 2026-12-01.
The clean confirmation passed all 689 fresh tests in 629.8494947 seconds
with 0.1505053 seconds of budget headroom. The first 634.850-second run
remains in the record. The expanded range case took 14.401 seconds,
down from 14.580 in accepted M13. The unchanged boxed Comparison case
stayed below its batch-start screen in the confirmation. The reviewer
accepted the earlier accounting for range packaging and cumulative
batch growth. The alternating replay confirmed that the expanded
range case held its prior cost and that the unchanged controls did
not reproduce the clean-run increases.
[Independent verdict](<E:/fenix-validation/iterable-count-candidate-2-20261201/review-round-2/verdict.md>)
[Approval and closure](r4-gate-audit.md#iterable-predicate-count-round-2-approval-and-closure)

## 2026-12-01 upstream Iterable filter candidate 1

The sibling-free replica at `f13f547f` used Windows 11 Pro 10.0.26200,
AMD Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1. The 1,278
computation inputs and three pinned JARs have manifest SHA-256
`dc44c06d4abee0cb76f8c468e18b426ab34e1024a04d3748c9ffa7c014cb9577`.
The staging, pre-run, post-run and working-tree manifests match.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The clean wrapper exited 0 with **690 freshly executed passes** in
**644.7066154 seconds**, 14.707 seconds over budget. The totals are
109 CLI, 407 JVM and 174 frontend tests, with zero failures, errors
or skips. The Character filter adds one CLI test. The existing packaged
range test adds the lazy Integer filter and source override paths.
[Implementation and stock-tool checks](r4-gate-audit.md#2026-12-01-upstream-iterable-filter)

| Measure, seconds | Batch-start range | Accepted M14 | Filter candidate 1 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 629.849 | 644.707 |
| CLI check finished last | 608.487 | 629.768 | 644.627 |
| JVM check finished | 345.498 | 437.468 | 431.334 |
| Frontend check finished | 242.998 | 308.762 | 308.936 |

The wrapper grew by 14.857 seconds (2.359%) from M14 and 36.180
seconds (5.946%) from batch start. The latter crosses the wrapper
screen. The packaged range case used 14.616 seconds versus 14.401
for M14. Its 5.479-second batch-start reference predates the previously
reviewed packaging expansion. The Character case took 4.513 seconds,
0.177 above the 4.336-second median for the existing packaged String,
word count, ballot tally, histogram, ballot lookup, excerpt and count
applications. No case crossed a screen against M14.

Against M14, 70 of 107 unchanged CLI cases were slower. Their duration rose
from 589.892 to 600.365 summed seconds, alongside a 4.513-second new case
and a 0.215-second increase in the expanded range case. The largest
unchanged CLI increase was Original Maps across independent libraries,
from 94.441 to 97.549 seconds. The common CLI cohort remained 7.221
summed seconds below batch start. Unchanged JVM and frontend case
durations decreased by 6.036 and 2.083 summed seconds from M14.
The changed range case shares its existing compile, package and launch.
The Character case adds an isolated Fenix compile, stock Java compile and
package, and three Java launches. The repeated stock Java tool startup
across the existing upstream application family is the measured fix
candidate for the CLI critical path.

The wrapper log, timeline, fresh JUnit XML and comparisons are under
`E:/fenix-validation/iterable-filter-candidate-1-20261201/evidence`.

### Filter candidate 2 matched stock tool replay

The upstream packaging family now uses the suite's existing temporary
stock JDK tool worker to recompile each emitted application. Stock
`javac` still receives each application's independent source file,
runtime classpath and classes directory. The worker applies release 25
and UTF-8 with annotation processing disabled. Each test still runs
the public compiler CLI in a fresh Java process, prepares its own JAR
and starts a new JVM for every checked argument list.

The focused command selected the eight independently packaged upstream
applications and the upstream range test as an unchanged control.
It ran in candidate 1, candidate 2, candidate 2, candidate 1 order.
All 36 executions passed. The CLI wrapper used `:cli:test --rerun
--offline --no-build-cache --console=plain --max-workers=4` and the
same nine `--tests` selectors each time.

| Seconds | Candidate 1 A1 | Candidate 2 B1 | Candidate 2 B2 | Candidate 1 A2 |
| --- | ---: | ---: | ---: | ---: |
| Eight packaged cases | 32.665 | 28.739 | 28.591 | 32.183 |
| Expanded range control | 15.853 | 15.737 | 15.825 | 15.848 |
| Character filter | 4.175 | 3.733 | 3.714 | 4.198 |
| Focused wrapper | 50.753 | 69.136 | 46.638 | 50.050 |

Each package case used 0.379 to 0.547 fewer median seconds. Their
summed case duration fell 3.759 seconds, while the control moved
−0.070 seconds. The first candidate 2 wrapper also built the fresh
checkout, so only its case times are comparable. The second candidate 2
wrapper finished 3.413 seconds faster than the immediately following
warm candidate 1 wrapper. The stage removes repeated Java tool startups
for this family with the same coverage. Candidate 2 has manifest SHA-256
`6803ad51571cbe9a2fac7e7f87240f22030ef481266743c2857f2937c1bb49c6`.
[Matched replay](<E:/fenix-validation/iterable-filter-candidate-2-20261201/evidence/matched-cli/comparison.json>)

### Filter candidate 2 clean confirmation

The same clean offline command on the same host, JDK and worker
configuration exited 0 with **690 freshly executed passes** in
**627.0202496 seconds**, **2.9797504 seconds below budget**. The totals
are 109 CLI, 407 JVM and 174 frontend tests, with zero failures, errors
or skips. The working checkout and the sibling-free replica matched
the candidate 2 manifest before and after the run.

| Measure, seconds | Batch-start range | Accepted M14 | Filter candidate 1 | Filter candidate 2 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 629.849 | 644.707 | 627.020 |
| CLI check finished last | 608.487 | 629.768 | 644.627 | 626.938 |
| JVM check finished | 345.498 | 437.468 | 431.334 | 433.338 |
| Frontend check finished | 242.998 | 308.762 | 308.936 | 302.938 |

Candidate 2 finished 2.829 seconds (0.449%) faster than M14 and
17.686 seconds (2.743%) faster than candidate 1. The eight packaged
cases took 30.460 summed seconds, down from 35.075 in candidate 1.
The unchanged CLI cases fell from 569.803 to 557.951 summed seconds.
The paired replay measures 3.759 seconds of the packaging reduction
with an unchanged range control. The wider clean-run reduction also
accompanied faster unchanged CLI work.

The Character filter took 3.862 seconds, 0.053 above the 3.809-second
median of its seven packaged peers. The expanded range case took
14.044 seconds versus M14's 14.401. No test crosses a growth screen
against M14 or candidate 1. The batch-start delta of 18.494 seconds
(3.039%) crosses the wrapper screen and is below the 21.323 seconds
previously accepted at M14. The sole batch-start case screen is
the previously reviewed range expansion from 5.479 to 14.044 seconds.
The 95 unchanged CLI cases common to batch start fell from 563.939 to
545.238 summed seconds, with 403 of 407 unchanged JVM cases and
147 of 174 unchanged frontend cases slower.

In the final replica, the wrapper log, timeline, fresh JUnit XML,
source and JAR manifest, and comparisons are under
`E:/fenix-validation/iterable-filter-candidate-2-clean-20261201/evidence`.
[Candidate handoff](r4-gate-audit.md#iterable-filter-candidate-2-handoff)

### Filter candidate 2 round 1 timing approval

The independent reviewer closed the timing finding on 2026-12-01.
The 627.0202496-second clean run passed all 690 tests with 2.9797504
seconds of budget headroom. The matched replay verified the packaging
savings and preserved every isolated compile and packaged launch.
The remaining growth against batch start was smaller than the growth
already reviewed at M14.
[Independent verdict](<E:/fenix-validation/iterable-filter-candidate-2-clean-20261201/review-round-1/verdict.md>)
[Approval and closure](r4-gate-audit.md#iterable-filter-round-1-approval-and-closure)

## 2026-12-01 upstream Iterable map candidate 1

The sibling-free replica completed this command with Gradle 9.2.1,
Temurin 25.0.4.1+1, Windows 11 Pro build 26200 and an AMD Ryzen 9 5950X:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **644.2905203 seconds**, **14.2905203 seconds
over budget**. All **691 tests** executed freshly, with 110 CLI, 407 JVM
and 174 frontend passes and zero failures, errors or skips. Coverage adds
one packaged Character map case. The packaged range case adds a bound
Integer mapper, repeat traversal, and a source map override through
both entry paths. The original checkout, staged replica and pre/post
validation replica match the 1,281-path manifest and three pinned JARs
with SHA-256 `1188699981f36d78be7ba4c43967b31d373eb5c66f5ebb467edf2f0f5d8da377`.
The pinned JARs came from
`%LOCALAPPDATA%/ceylon-fenix/bootstrap/060c4faecb/lib`.

| Measure, seconds | Batch-start range | Accepted M15 | Map candidate 1 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 627.020 | 644.291 |
| CLI check finished last | 608.487 | 626.938 | 644.217 |
| JVM check finished | 345.498 | 433.338 | 430.341 |
| Frontend check finished | 242.998 | 302.938 | 307.534 |
| Packaged range case | 5.479 | 14.044 | 14.403 |
| Packaged Character map case | | | 3.753 |

The new case was 0.139 seconds faster than the 3.892-second median
for the eight other packaged upstream examples. The expanded range
case grew by 0.359 seconds (2.556%) against M15. No case crossed the
growth screen against that baseline. The wrapper grew by 17.270 seconds
(2.754%), with 75 of 108 unchanged CLI cases slower and unchanged CLI
work accumulating 13.514 more summed seconds. The aggregate unchanged
JVM and frontend case durations fell by 1.554 and 3.358 seconds.

Against the batch-start range run, the clean wrapper grew 35.764
seconds (5.877%) and crossed the growth screen. The expanded range
case contains the previously reviewed additional range work. The
unchanged boxed Comparison case also reached the screen at 16.597 seconds
versus 10.766. Among unchanged cases, 395 of 407 JVM cases, 144 of 174
frontend cases, and 56 of 95 CLI cases were slower. The shared CLI cases
used 5.774 fewer summed seconds than at batch start. A matched CLI
replay checks the expanded range case, boxed Comparison and other
upstream packaging controls.

The wrapper log, task timeline, fresh JUnit XML and manifest are under
`E:/fenix-validation/iterable-map-candidate-1-20261201/evidence`.
[Comparison with M15](<E:/fenix-validation/iterable-map-candidate-1-20261201/evidence/comparison-vs-m15.json>)
[Comparison with batch start](<E:/fenix-validation/iterable-map-candidate-1-20261201/evidence/comparison-vs-range.json>)
[Candidate handoff](r4-gate-audit.md#iterable-map-candidate-1-handoff)

### Map candidate 1 matched CLI replay

The matched replay used accepted M15 and map candidate 1 in A1, B1,
B2, A2 order. The wrappers ran the same six `CompileCommandTest`
cases with `:cli:test --rerun --offline --no-build-cache --console=plain
--max-workers=4`. All 24 case executions passed.

| Seconds | M15 A1 | Map B1 | Map B2 | M15 A2 | Map median delta |
| --- | ---: | ---: | ---: | ---: | ---: |
| Focused wrapper | 42.966 | 41.767 | 41.892 | 43.703 | −1.505 |
| Boxed Comparison across processes and loaders | 11.469 | 11.091 | 11.057 | 11.672 | −0.497 |
| Packaged range, expanded by the Integer map witnesses | 13.684 | 13.774 | 13.658 | 14.744 | −0.498 |
| Count, Filter, Excerpt and Ballot Lookup packaging, summed | 14.816 | 14.930 | 15.321 | 15.454 | −0.010 |

The batch-start Comparison case used 10.766 seconds. Both map
replay measurements were within 0.325 seconds of it. The expanded
range case retained its additional execution coverage and held
its cost across comparable focused runs. The four unchanged
packaging controls also held their median aggregate time. This
points to variation in the unchanged CLI cases and the small
measured cost of the new coverage.
[Matched replay](<E:/fenix-validation/iterable-map-candidate-1-20261201/evidence/matched-cli/comparison.json>)

### Map candidate 1 same-input clean confirmation

The same clean command in a fresh sibling-free replica exited 0 in
**640.5267317 seconds**, **10.5267317 seconds over budget**. The report
again contains 691 fresh passes, 110 CLI, 407 JVM and 174 frontend,
and zero failures, errors or skips. The frozen manifest matches the
staged, pre-run and post-run inputs.

| Measure, seconds | Map first | Map confirmation |
| --- | ---: | ---: |
| Clean wrapper | 644.291 | 640.527 |
| CLI check finished last | 644.217 | 640.452 |
| JVM check finished | 430.341 | 434.867 |
| Frontend check finished | 307.534 | 309.167 |
| Packaged range case | 14.403 | 14.466 |
| Packaged Character map case | 3.753 | 3.702 |
| Boxed Comparison across processes and loaders | 16.597 | 15.247 |

The repeat was 3.764 seconds faster than the first run, 13.506
seconds (2.154%) slower than M15 and 32.000 seconds (5.259%) slower
than batch start. The new Character case was below the 3.906-second
packaging-peer median. No case crossed a growth screen against M15.
The source-backed range case was the only batch-start case to screen.
The unchanged CLI cases used 6.143 more summed seconds than M15 and
12.812 fewer seconds than batch start. The result remains over budget.
[Comparison with M15](<E:/fenix-validation/iterable-map-candidate-1-clean-20261201/evidence/comparison-vs-m15.json>)
[Comparison with batch start](<E:/fenix-validation/iterable-map-candidate-1-clean-20261201/evidence/comparison-vs-range.json>)
[Comparison with the first map run](<E:/fenix-validation/iterable-map-candidate-1-clean-20261201/evidence/comparison-vs-first.json>)

### Map packaged CLI startup investigation

The CLI task finished last in both clean invocations. The two
Map witnesses held their timings, and the 3.7-second Character
case was below the median of the existing packaged applications.
The stock launches start fresh JVMs for the public compiler source
script before running JDK tools and the packaged application.
Eight isolated invocations of the Character compiler script gave
a 3.050-second ordinary median and 2.894 seconds with C1-only
compilation. The 0.155-second gain did not justify adding a new
VM option to the tests.
[Isolated source-launch diagnostic](<E:/fenix-validation/iterable-map-candidate-2-20261201/evidence/source-launch-diagnostic.json>)

The alternate test wiring reuses the suite's existing HotSpot AOT
startup cache for each of the nine intact-distribution upstream
packaging fixtures and two compiles in the packaged range case.
Each invocation still starts a fresh stock Java source launcher
with explicit inputs and isolated outputs. Javac and jar still run
in the existing stock-tool worker, and the packages still launch in
fresh JVMs. The cache's existing fallback keeps these tests runnable
on JDK 25 builds without the optional HotSpot feature.

The four warm wrappers selected the same 11 `CompileCommandTest`
cases. They ran the original and modified wiring in A1, B1, B2, A2
order. All 44 executions passed.

| Seconds | A1 | B1 | B2 | A2 | Modified median delta |
| --- | ---: | ---: | ---: | ---: | ---: |
| Focused wrapper | 58.658 | 47.727 | 50.523 | 63.077 | −11.742 |
| Nine packaged upstream examples, summed | 31.980 | 23.342 | 26.540 | 33.165 | −7.631 |
| Packaged range | 13.140 | 11.103 | 11.223 | 15.370 | −3.092 |
| Character map | 3.652 | 2.631 | 2.817 | 3.608 | −0.906 |
| Boxed Comparison control | 11.225 | 11.326 | 10.842 | 12.556 | −0.806 |

Against the first control alone, the first modified run reduced
the packaged examples by 8.638 summed seconds and the range
case by 2.037 seconds, while the Comparison control increased
0.101 seconds. Sharing startup work retained the application and
packaging boundaries and reduced their measured cost.
[Matched startup-cache replay](<E:/fenix-validation/iterable-map-candidate-2-20261201/evidence/matched-startup/comparison.json>)

The final wiring applies the same cache to three additional intact
compiler launches in the upstream range and formatter cases. A second
warm replay used the previous wiring as A and the final wiring as B,
in A1, B1, B2, A2 order. The three selected cases passed all 12
executions.

| Seconds | A1 | B1 | B2 | A2 | Final median delta |
| --- | ---: | ---: | ---: | ---: | ---: |
| Focused wrapper | 31.344 | 29.895 | 27.577 | 31.132 | −2.502 |
| Packaged range and formatter | 11.526 | 10.978 | 10.152 | 11.102 | −0.749 |
| Range transport across helper boundaries | 6.662 | 4.698 | 4.629 | 6.683 | −2.009 |
| Boxed Comparison control | 11.440 | 11.096 | 11.042 | 11.648 | −0.475 |

The first final wrapper rebuilt the updated Java tests. The individual
case durations retain the comparison. The compiler source, expected
output, package and classfile checks, and pinned files are identical
to candidate 1. The final candidate has manifest SHA-256
`f72bf98667d69abd97e752a8aac562b7175c758b81668d7f1ba50cca9d91868d`.
[Matched range replay](<E:/fenix-validation/iterable-map-candidate-3-20261201/evidence/range-comparison.json>)

### Map candidate 3 clean confirmation

The same clean offline command on the same host, JDK and worker
configuration exited 0 with **691 freshly executed passes** in
**612.4956033 seconds**, **17.5043967 seconds below budget**. The totals
are 110 CLI, 407 JVM and 174 frontend tests, with zero failures, errors
or skips. The working checkout and sibling-free replica matched the
candidate 3 manifest before and after the run. The report recorded 39
fresh compiler source launches using the existing startup cache.

| Measure, seconds | Batch-start range | Accepted M15 | Map candidate 1 confirmation | Map candidate 3 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 627.020 | 640.527 | 612.496 |
| CLI check finished last | 608.487 | 626.938 | 640.452 | 612.425 |
| JVM check finished | 345.498 | 433.338 | 434.867 | 431.035 |
| Frontend check finished | 242.998 | 302.938 | 309.167 | 306.836 |
| Eight unchanged-coverage packaged upstream examples, summed | | 30.460 | 30.926 | 22.249 |
| Packaged range case | 5.479 | 14.044 | 14.466 | 10.856 |
| Range transport across helper boundaries | | 7.085 | 7.049 | 4.904 |
| Packaged Character map case | | | 3.702 | 2.693 |

Candidate 3 finished 14.525 seconds (2.316%) faster than M15 and
28.031 seconds (4.376%) faster than the candidate 1 confirmation.
The eight existing packaged cases used 8.677 fewer summed seconds
than the candidate 1 confirmation. The expanded range and range
transport cases improved by 3.610 and 2.145 seconds, respectively.
The 2.693-second Character map case was 0.162 seconds below the
median of its eight packaged peers. The matched replays confirm
that sharing startup work contributes to these gains.

The wrapper was 3.969 seconds (0.652%) above batch start, below the
growth screen. No case crossed a screen against M15 or the candidate 1
confirmation. The only batch-start case screen was the expanded range
case, which carries the previously reviewed additional coverage and
now takes 3.188 fewer seconds than at M15. The 95 unchanged CLI cases
common to batch start used 20.488 fewer summed seconds, with 37 taking
longer. The unchanged JVM and frontend work remained slower than at
batch start in 396 and 145 cases respectively. Against M15, 39 of
99 unchanged CLI cases were slower and the group used 1.839 fewer
summed seconds. Independent timing review is pending.

The wrapper log, task timeline, fresh JUnit XML, source and JAR manifest,
and comparisons are under `E:/fenix-validation/iterable-map-candidate-3-20261201/evidence`.
[Comparison with M15](<E:/fenix-validation/iterable-map-candidate-3-20261201/evidence/comparison-vs-m15.json>)
[Comparison with batch start](<E:/fenix-validation/iterable-map-candidate-3-20261201/evidence/comparison-vs-range.json>)
[Comparison with the candidate 1 confirmation](<E:/fenix-validation/iterable-map-candidate-3-20261201/evidence/comparison-vs-map1.json>)
[Candidate handoff](r4-gate-audit.md#iterable-map-candidate-3-handoff)

### Map candidate 4 clean confirmation

The same clean offline command on the same host, JDK and worker
configuration exited 0 with **691 freshly executed passes** in
**612.505808 seconds**, **17.494192 seconds below budget**. The totals
are 110 CLI, 407 JVM and 174 frontend, with zero failures, errors
or skips. The existing packaged range test adds direct subclass
override, direct inherited actual and typed helper transport witnesses.
It preserves the previously tested base calls and laziness checks.
The 1,281-path manifest and three pinned JARs match before and after
the clean run, at SHA-256
`f946fa6c70f3bbbf3c4a0edfba518f3aa7b494524685510f3da8b18c7c4e12b1`.

| Measure, seconds | Batch-start range | Accepted M15 | Map candidate 3 | Map candidate 4 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 627.020 | 612.496 | 612.506 |
| CLI check finished last | 608.487 | 626.938 | 612.425 | 612.430 |
| JVM check finished | 345.498 | 433.338 | 431.035 | 422.429 |
| Frontend check finished | 242.998 | 302.938 | 306.836 | 305.330 |
| Packaged range case | 5.479 | 14.044 | 10.856 | 11.007 |
| Packaged Character map case | | | 2.693 | 2.750 |

The wrapper grew by 0.010 seconds (0.002%) against candidate 3,
improved by 14.514 seconds (2.315%) against M15, and was 3.979
seconds (0.654%) above batch start. The expanded case used 0.151
seconds more than candidate 3. The Character map test used 2.750
seconds, below the 2.853-second median of its eight packaged peers.
No case crossed the growth screen against M15 or candidate 3.
The expanded range was the only batch-start case screen and still
took 3.037 seconds less than at M15. The 109 unchanged CLI cases
common to candidate 3 used 3.248 fewer summed seconds, although
63 took longer. The unchanged JVM and frontend work used 18.379
and 5.708 fewer summed seconds than candidate 3, respectively.

The wrapper log, task timeline, fresh JUnit XML and manifests are
under `E:/fenix-validation/iterable-map-candidate-4-20261201/evidence`.
[Comparison with candidate 3](<E:/fenix-validation/iterable-map-candidate-4-20261201/evidence/comparison-vs-map3.json>)
[Comparison with M15](<E:/fenix-validation/iterable-map-candidate-4-20261201/evidence/comparison-vs-m15.json>)
[Comparison with batch start](<E:/fenix-validation/iterable-map-candidate-4-20261201/evidence/comparison-vs-range.json>)
[Candidate handoff](r4-gate-audit.md#iterable-map-candidate-4-handoff)

### Map candidate 4 round 2 timing approval

The independent reviewer approved candidate 4 on 2026-12-01. The
612.505808-second clean run passed all 691 tests, 17.494192 seconds
below budget, and was 0.010205 seconds slower than candidate 3.
The packaged range case retained the previously reviewed traversal
coverage and the three subclass dispatch paths. It took 11.007
seconds, 0.151 seconds more than candidate 3 and 3.037 seconds less
than M15. The reviewer closed the timing finding using the matched
startup-cache replay and the passing fresh suite. The 1,281 input
paths and three pinned JARs were verified against the approved
candidate before staging and at the Git index.
[Independent verdict](<E:/fenix-validation/iterable-map-candidate-4-20261201/review-round-2/verdict.md>)
[Approval and closure](r4-gate-audit.md#iterable-map-round-2-approval-and-closure)

## 2026-12-01 upstream Iterable fold candidate 1

The frozen source-only replica ran the following command on Windows 11 Pro
build 26200 with Temurin JDK 25.0.4.1+1 LTS and the three pinned upstream
JARs. The replica has no sibling legacy checkout.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **619.2499356 seconds**, **10.7500644 seconds below
budget**. All **692** tests ran freshly and passed, with 111 CLI, 407 JVM
and 174 frontend tests, and zero failures, errors or skips. All 691 M16
test identifiers remain. The new packaged Character checksum case runs
three stock Java launches on one JAR. The existing packaged range case
adds the bound callback, empty view, inherited actual, named evaluation
order and unsupported-pair checks. The 1,284 computation paths and three
pinned JARs matched in the replica before and after the command and in the
working tree after it. The manifest SHA-256 is
`745d17f56597610258cff021ae50a260f754b323edd329b7841cbacdddf6df83`.

| Measure, seconds | Batch-start range | Accepted M16 map candidate 4 | M17 fold candidate 1 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 612.506 | 619.250 |
| CLI check finished last | 608.487 | 612.430 | 619.132 |
| JVM check finished | 345.498 | 422.429 | 429.133 |
| Frontend check finished | 242.998 | 305.330 | 305.033 |
| Packaged range case | 5.479 | 11.007 | 11.305 |
| Packaged Character fold case | | | 2.698 |

The wrapper grew by 6.744 seconds (1.101%) over M16 and by 10.723 seconds
(1.762%) over batch start, below both wrapper growth thresholds. The expanded
range case added 0.298 seconds over M16. It remains the only test case that
crosses a threshold against batch start, where it had fewer witnesses. The
case retains the previously reviewed additional coverage and still takes
2.739 fewer seconds than the accepted M15 run. The new fold case took 0.138
seconds less than the 2.836-second median of nine similarly packaged cases
covering String traversal, word count, ballot tally and lookup, Character
histogram, excerpt, count, filter and map.

Among unchanged cases common to M16, 71 of 109 CLI, 215 of 407 JVM and 93
of 174 frontend cases took longer. Their summed durations increased by
4.540, 12.292 and 0.558 seconds, with median increases of 0.016, 0.009 and
0.001 seconds. Compared with batch start, 47 of 95 unchanged CLI cases were
slower and the group used 19.318 fewer summed seconds. The common JVM and
frontend groups used 187.977 and 29.141 more summed seconds, respectively.
The CLI task determines the clean run's wall time. Neither the expanded nor
the new case reached a growth threshold against M16.
[Wrapper log](<E:/fenix-validation/iterable-fold-candidate-1-20261201/evidence/completion.log>)
[Task timeline](<E:/fenix-validation/iterable-fold-candidate-1-20261201/evidence/timeline.tsv>)
[Fresh JUnit XML and manifest](<E:/fenix-validation/iterable-fold-candidate-1-20261201/evidence>)
[Comparison with M16](<E:/fenix-validation/iterable-fold-candidate-1-20261201/evidence/comparison-vs-map4.json>)
[Comparison with batch start](<E:/fenix-validation/iterable-fold-candidate-1-20261201/evidence/comparison-vs-range.json>)
[Review handoff](r4-gate-audit.md#iterable-fold-candidate-1-handoff)

### Fold candidate 1 round 1 timing approval

The independent reviewer approved candidate 1 on 2026-12-01 and confirmed
692 fresh passes in 619.2499356 seconds, 10.7500644 seconds below budget.
The 2.698-second fold case was below the 2.836-second peer median. The
11.305-second range case added 0.298 seconds over M16 and remained 2.739
seconds faster than accepted M15. The reviewer confirmed the previously
reviewed batch-start increase in range coverage and raised no new timing
finding.
[Independent verdict](<E:/fenix-validation/iterable-fold-candidate-1-20261201/review-round-1/verdict.md>)
[Approval and closure](r4-gate-audit.md#iterable-fold-round-1-approval-and-closure)

## 2026-12-01 upstream Iterable map and fold composition candidate 1

The source-only replica, with no sibling legacy checkout, ran the
following command on Windows 11 Pro build 26200 with Temurin JDK
25.0.4.1+1 LTS and the three pinned upstream JARs.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **618.1318268 seconds**, **11.8681732 seconds**
below the limit. All **693** tests ran freshly and passed, with 112 CLI,
407 JVM and 174 frontend tests, and zero failures, errors or skips.
All 692 M17 test identifiers remain. The new UTF-8 application case
compiles through the public CLI, packages once with the shared stock
tool worker and starts two stock Java processes. The existing packaged
range test adds the same-type Character composition and two ordered
Integer folds. Its direct nonempty range refusal now checks the
receiver-specific diagnostic. The 1,286 computation inputs and three
JARs match the source-only replica and working tree at manifest SHA-256
`083cd0423edc985e96bd69c1c036c14e7fed9409c5b35e6fadf3a50f3168ba21`.

| Measure, seconds | Batch-start range | Accepted M17 fold candidate 1 | M18 candidate 1 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 619.250 | 618.132 |
| CLI check finished last | 608.487 | 619.132 | 618.045 |
| JVM check finished | 345.498 | 429.133 | 414.445 |
| Frontend check finished | 242.998 | 305.033 | 288.849 |
| Packaged range case | 5.479 | 11.305 | 10.948 |
| Packaged UTF-8 case | | | 3.802 |

The wrapper ran 1.118 seconds faster than M17 and 9.605 seconds
(1.578%) slower than batch start. Neither wrapper comparison crosses
the growth threshold. The 3.802-second UTF-8 case is 1.069 seconds
above the 2.7335-second median of ten public CLI packages covering
String traversal, word count, ballot tally and lookup, Character
histogram, excerpt, count, filter, map and fold. The case is below the
new-test investigation threshold.

The expanded range case is 0.357 seconds faster than M17 and 5.469
seconds slower than batch start. It is the only case crossing the
batch-start threshold. The range case retains the previously reviewed
expanded coverage at a lower cost than M17, which had already
accounted for a 5.826-second cumulative increase. Neither the added
nor the expanded case crosses a threshold against the preceding
accepted run.

Compared with M17, the unchanged CLI, JVM and frontend controls used
3.157, 24.268 and 22.682 fewer summed JUnit seconds. The common
unchanged cases against batch start used 22.792 fewer CLI seconds and
163.709 and 6.459 more JVM and frontend seconds, respectively. Test
forks overlap and the CLI task still determines wrapper time.
[Wrapper log](<E:/fenix-validation/iterable-map-fold-candidate-1-20261201/evidence/completion.log>)
[Task timeline](<E:/fenix-validation/iterable-map-fold-candidate-1-20261201/evidence/timeline.tsv>)
[JUnit XML and manifest](<E:/fenix-validation/iterable-map-fold-candidate-1-20261201/evidence>)
[Comparison with M17](<E:/fenix-validation/iterable-map-fold-candidate-1-20261201/evidence/comparison-vs-m17.json>)
[Comparison with batch start](<E:/fenix-validation/iterable-map-fold-candidate-1-20261201/evidence/comparison-vs-range.json>)
[Review handoff](r4-gate-audit.md#iterable-map-and-fold-composition-candidate-1-handoff)

### Map and fold composition candidate 1 round 1 timing approval

The independent reviewer approved the verified clean run of 693 tests
in 618.1318268 seconds, 11.8681732 seconds below budget. The UTF-8
package case took 3.802 seconds against a 2.7335-second peer median.
The expanded range case took 10.948 seconds, 0.357 seconds less than
M17. Its cumulative increase over batch start falls within the range
coverage cost previously accepted at M17.
[Independent verdict](<E:/fenix-validation/iterable-map-fold-candidate-1-20261201/review-round-1/verdict.md>)
[Approval and closure](r4-gate-audit.md#iterable-map-and-fold-composition-round-1-approval-and-closure)

## 2026-12-01 nonempty upstream Iterable candidate 1

The source-only replica ran the standard clean command without a
sibling legacy checkout on Windows 11 Pro build 26200 with Temurin
JDK 25.0.4.1+1 LTS and the three pinned upstream JARs.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **546.9081553 seconds**, **83.0918447 seconds**
below the limit. All **694** tests ran freshly and passed, with 113 CLI,
407 JVM and 174 frontend tests, and zero failures, errors or skips.
All 693 M18 test identifiers remain. The added squares test compiles
through the public CLI, packages using the shared stock tool worker,
launches once against the pinned upstream runtime and checks a
located frontend refusal separately. The existing packaged range case
adds the type-changing nonempty map through typed helpers and the
direct range fold in place of its previous refusal. The frozen replica
and working tree matched manifest SHA-256
`b356d2cf22430cab1009989a324c171429500ebaca5236725c99c1dd7020f8ef`
for 1,288 computation inputs and three pinned JARs.

| Measure, seconds | Batch-start range | Accepted M18 candidate 1 | M19 candidate 1 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 618.132 | 546.908 |
| CLI check finished last among project checks | 608.487 | 618.045 | 546.834 |
| JVM check finished | 345.498 | 414.445 | 315.133 |
| Frontend check finished | 242.998 | 288.849 | 225.634 |
| Packaged range case | 5.479 | 10.948 | 10.482 |
| Packaged squares case | | | 3.270 |

`:cli:prepareCompiler` was the final task at 546.840 seconds. The
wrapper took 71.224 seconds (11.522%) less than M18 and 61.619
seconds (10.126%) less than batch start. The new package took 0.599
seconds above the 2.671-second median of eleven upstream CLI
packages covering String traversal, word count, ballot tally and
lookup, Character histogram, excerpt, count, filter, map and fold,
and UTF-8 byte count. The new case falls below the growth threshold.

The expanded range case took 0.466 seconds less than M18 and 5.003
seconds more than batch start. The batch comparison flags only
that case. Its cumulative cost fell from M18's reviewed
5.469-second increase while retaining its covered launches and
adding the nonempty behavior to the same package and launch.
No case crossed the threshold against the preceding milestone.

Against M18, the common unchanged cases used 72.113 fewer summed
JUnit seconds in CLI, 235.108 fewer in JVM and 16.352 fewer in
frontend. Against batch start, those groups used 93.110, 71.399
and 9.893 fewer seconds, respectively. Test forks overlap, and
the CLI still determines wrapper time.
[Wrapper log](<E:/fenix-validation/nonempty-map-fold-candidate-1-20261201/evidence/completion.log>)
[Task timeline](<E:/fenix-validation/nonempty-map-fold-candidate-1-20261201/evidence/timeline.tsv>)
[JUnit XML and manifest](<E:/fenix-validation/nonempty-map-fold-candidate-1-20261201/evidence>)
[Comparison with M18](<E:/fenix-validation/nonempty-map-fold-candidate-1-20261201/evidence/comparison-vs-m18.json>)
[Comparison with batch start](<E:/fenix-validation/nonempty-map-fold-candidate-1-20261201/evidence/comparison-vs-range.json>)
[Review handoff](r4-gate-audit.md#nonempty-iterable-candidate-1-handoff)

### Nonempty Iterable candidate 1 round 1 timing approval

The independent reviewer approved the verified clean run of 694 tests
in 546.9081553 seconds, 83.0918447 seconds below budget. The squares
package took 3.270 seconds against a 2.671-second peer median. The
expanded range case took 10.482 seconds, 0.466 seconds less than
M18. Its cumulative increase over batch start falls within the
previously reviewed range coverage cost.
[Independent verdict](<E:/fenix-validation/nonempty-map-fold-candidate-1-20261201/review-round-1/verdict.md>)
[Approval and closure](r4-gate-audit.md#nonempty-iterable-round-1-approval-and-closure)

## 2026-12-01 generic first candidate 1

The source-only replica ran the standard clean command on Windows 11 Pro
build 26200 with Temurin JDK 25.0.4.1+1 LTS and the three pinned upstream
JARs. The replica had no sibling legacy checkout.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **547.4071727 seconds**, **82.5928273 seconds**
below the limit. The run freshly passed **695** tests, with 114 CLI,
407 JVM and 174 frontend tests, and zero failures, errors or skips.
All 694 accepted M19 test identifiers remain. The added CLI case
compiles and packages the canonical module and checks the public
getter and both calls to its single erased helper. It exercises the
frontend and backend refusal paths with separate compile invocations.
The existing range case adds a choice between two nonempty inputs and
passes concrete scalars through an erased element parameter in the same
package and launch.

| Measure, seconds | Batch-start range | Accepted M19 candidate 1 | M20 candidate 1 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 546.908 | 547.407 |
| CLI check finished last among project checks | 608.487 | 546.834 | 547.330 |
| JVM check finished | 345.498 | 315.133 | 314.436 |
| Frontend check finished | 242.998 | 225.634 | 228.134 |
| Packaged range case | 5.479 | 10.482 | 10.647 |
| Packaged generic first case | | | 4.442 |

`:cli:prepareCompiler` was the final task at 547.336 seconds.
The wrapper took 0.499 seconds (0.091%) longer than M19 and
61.119 seconds (10.044%) less than batch start. The new package took
1.716 seconds above the 2.726-second median of twelve upstream CLI
packages covering String traversal, word count, ballot tally and
lookup, Character histogram, excerpt, count, filter, map and fold,
UTF-8 byte count and range squares. The new case falls below the
growth threshold.

The expanded range case took 0.165 seconds longer than M19 and
5.168 seconds longer than batch start. The batch comparison flags
only that case. Its cumulative cost remains below the 5.469-second
increase reviewed in M18 and the 5.826-second increase reviewed in
M17. The choice and scalar parameter witnesses reuse the existing
compile, package and launch. The comparison with M19 flags no case.

Against M19, common unchanged cases used 5.161 fewer summed JUnit
seconds in CLI, 0.474 more in JVM and 1.698 more in frontend.
Against batch start, the common unchanged cases used 97.821, 70.925
and 8.195 fewer seconds, respectively. Test forks overlap, and the
CLI still determines wrapper time.
[Wrapper log](<E:/fenix-validation/generic-first-candidate-1-20261201/evidence/completion.log>)
[Task timeline](<E:/fenix-validation/generic-first-candidate-1-20261201/evidence/timeline.tsv>)
[JUnit XML and manifest](<E:/fenix-validation/generic-first-candidate-1-20261201/evidence>)
[Comparison with M19](<E:/fenix-validation/generic-first-candidate-1-20261201/evidence/comparison-vs-m19.json>)
[Comparison with batch start](<E:/fenix-validation/generic-first-candidate-1-20261201/evidence/comparison-vs-range.json>)
[Review handoff](r4-gate-audit.md#generic-first-candidate-1-handoff)

### Generic first candidate 1 round 1 timing approval

The independent reviewer approved the verified clean run of 695 tests
in 547.4071727 seconds, 82.5928273 seconds below budget. The new
package took 4.442 seconds against a 2.726-second peer median. The
expanded range case took 10.647 seconds, 0.165 seconds more than M19.
The 5.168-second increase over batch start remains within the
cumulative cost reviewed in earlier milestones. The reviewer reported
no new timing findings.
[Independent verdict](<E:/fenix-validation/generic-first-candidate-1-20261201/review-round-1/verdict.md>)
[Approval and closure](r4-gate-audit.md#generic-first-round-1-approval-and-closure)

## 2026-12-01 Bootstrap M21 reified Iterable candidate 1

The source-only replica ran the standard clean command on Windows 11 Pro
build 26200 with Temurin JDK 25.0.4.1+1 LTS, Gradle 9.2.1 and the three
pinned upstream JARs. The replica has no sibling legacy checkout.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **568.6983791 seconds**, **61.3016209 seconds**
below the budget. It freshly passed **695** tests with 114 CLI, 407 JVM,
174 frontend and zero failures, errors or skips. All M20 test cases
remain. The squares case adds named `scan` on empty and nonempty input
and checks its reified interface invocation within the existing package
and launch.

| Measure, seconds | Batch-start range | Accepted M20 | M21 candidate 1 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 547.407 | 568.698 |
| CLI check finished last among project checks | 608.487 | 547.330 | 568.628 |
| JVM check finished | 345.498 | 314.436 | 329.649 |
| Frontend check finished | 242.998 | 228.134 | 235.849 |
| Packaged range case | 5.479 | 10.647 | 11.212 |
| Expanded squares package | | 3.229 | 3.440 |

`:cli:prepareCompiler` was the final task at 568.634 seconds. The
wrapper took 21.291 seconds (3.889%) longer than M20 and
39.828 seconds (6.545%) less than batch start. The M20 wrapper
comparison opens a timing investigation. No case crosses the M20
case threshold. The expanded squares package added 0.211 seconds
and the range case added 0.565 seconds. The batch comparison flags
the previously reviewed range coverage. Its 5.733-second increase
from batch start remains within the 5.826-second cumulative
increase reviewed in M17.

The unchanged CLI cases used 22.094 more summed seconds than M20
with 98 of 113 running slower. JVM used 34.016 more seconds with
341 of 407 slower. Frontend used 3.710 more seconds with 99 of
174 slower. JVM cases were outside the upstream application change,
and frontend compiler sources were identical. Against batch start,
common unchanged cases used 77.297 fewer seconds in CLI, 36.909
fewer in JVM and 4.485 fewer in frontend. The overlapping test forks
make these sums measures of work. The CLI project still determines
wrapper time.

[Wrapper log](<E:/fenix-validation/reified-iterable-candidate-1-20261201/evidence/completion.log>)
[Task timeline](<E:/fenix-validation/reified-iterable-candidate-1-20261201/evidence/timeline.tsv>)
[JUnit XML and manifest](<E:/fenix-validation/reified-iterable-candidate-1-20261201/evidence>)
[Comparison with M20](<E:/fenix-validation/reified-iterable-candidate-1-20261201/evidence/comparison-vs-m20.json>)
[Comparison with batch start](<E:/fenix-validation/reified-iterable-candidate-1-20261201/evidence/comparison-vs-range.json>)
[Implementation and CLI evidence](r4-gate-audit.md#2026-12-01-bootstrap-m21-reified-iterable-calls)

### Reified Iterable candidate 1 matched timing investigation

The timing replay ran the same eight CLI tests from the accepted M20
and frozen M21 replicas in A1, B1, B2, A2 order. The selected tests
reran through the real compiler launcher, stock-tool packaging and
process execution. String traversal and word count were controls
with the same upstream archive preparation and no calls to the new
reified boundary. The affected group included the range, squares,
generic first, map, fold and UTF-8 packages. Each invocation passed
all eight tests.

| Measure, seconds | M20 A1 | M21 B1 | M21 B2 | M20 A2 | Median delta |
| --- | ---: | ---: | ---: | ---: | ---: |
| Focused wrapper | 38.050 | 38.755 | 36.236 | 36.683 | +0.129 |
| Six affected cases, summed | 30.535 | 32.185 | 29.853 | 30.271 | +0.616 |
| String traversal and word-count controls, summed | 4.711 | 4.569 | 4.576 | 4.647 | −0.107 |
| Expanded squares package | 3.247 | 3.255 | 3.282 | 3.417 | −0.063 |
| Range package | 11.116 | 10.749 | 10.528 | 10.827 | −0.333 |
| UTF-8 package | 6.574 | 8.792 | 6.741 | 6.632 | +1.163 |

The paired wrapper deltas were +0.705 and −0.447 seconds. The
first UTF-8 case includes compiler startup-cache recording and
assembly. It varied by 2.051 seconds between the identical M21
runs. The other five affected cases each had a nonpositive median
delta. Range timing in both M21 replays was below both M20 replays.
The common upstream controls also showed no persistent increase.

The CLI replay localizes the larger focused difference to one run
of the first case. Later cases using the same binding had similar
or lower timings than M20. The wider clean-run increase includes
frontend and JVM tests outside this upstream link and was absent
from the matched CLI envelopes. The measured result supports
run-to-run variation as the explanation for the wrapper finding.
Candidate 1 is ready for independent review of the timing evidence.
[Timing replay procedure](<E:/fenix-validation/reified-iterable-candidate-1-20261201/evidence/timing-replay.ps1>)
[Timing comparison](<E:/fenix-validation/reified-iterable-candidate-1-20261201/evidence/timing-replay.json>)

## 2026-12-01 Bootstrap M21 reified Iterable candidate 2

The source-only replica ran the same clean offline command on Windows
11 Pro build 26200, Temurin JDK 25.0.4.1+1 LTS and Gradle 9.2.1, with
the three pinned upstream JARs and no sibling legacy checkout.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **552.094676 seconds**, **77.905324 seconds**
below budget. All **696** tests ran freshly and passed, with 115 CLI,
407 JVM and 174 frontend tests, and zero failures, errors or skips.
Coverage adds the packaged listed Entry regression and extends the
squares package with a source override returning upstream Empty.

| Measure, seconds | Batch-start range | Accepted M20 | M21 candidate 1 | M21 candidate 2 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 547.407 | 568.698 | 552.095 |
| CLI check finished last among project checks | 608.487 | 547.330 | 568.628 | 552.024 |
| JVM check finished | 345.498 | 314.436 | 329.649 | 316.828 |
| Frontend check finished | 242.998 | 228.134 | 235.849 | 227.921 |
| Packaged range case | 5.479 | 10.647 | 11.212 | 10.577 |
| Expanded squares package | | 3.229 | 3.440 | 3.388 |
| Listed Entry regression | | | | 2.576 |

`:cli:prepareCompiler` was the final task at 552.031 seconds. The
wrapper took 4.688 seconds (0.856%) longer than accepted M20,
16.604 seconds (2.920%) less than candidate 1, and 56.432 seconds
(9.274%) less than batch start. No case crosses a growth threshold
against M20 or candidate 1. The squares expansion added 0.159
seconds against M20. The new Entry package took 2.576 seconds
against the 2.631-second median of six upstream packages covering
String traversal, word count, ballot tally, Character map, fold and
filter. All of these cases perform separate compilation and a
verified packaged launch.

The batch-start comparison again flags the expanded range case.
Its 5.098-second cumulative growth is 0.070 seconds below M20's
growth and below the 5.826-second cumulative cost reviewed in M17.
Against M20, common unchanged cases used 2.993 more summed JUnit
seconds in CLI, 8.987 more in JVM and 1.435 fewer in frontend.
Against candidate 1 they used 19.101, 25.029 and 5.145 fewer
seconds, respectively. Against batch start they used 94.746, 61.938
and 9.630 fewer seconds. Overlapping forks make these sums measures
of work. The CLI project still determines wrapper time.

[Wrapper log](<E:/fenix-validation/reified-iterable-candidate-2-20261201/evidence/completion.log>)
[Task timeline](<E:/fenix-validation/reified-iterable-candidate-2-20261201/evidence/timeline.tsv>)
[JUnit XML and manifest](<E:/fenix-validation/reified-iterable-candidate-2-20261201/evidence>)
[Comparison with M20](<E:/fenix-validation/reified-iterable-candidate-2-20261201/evidence/comparison-vs-m20.json>)
[Comparison with candidate 1](<E:/fenix-validation/reified-iterable-candidate-2-20261201/evidence/comparison-vs-candidate-1.json>)
[Comparison with batch start](<E:/fenix-validation/reified-iterable-candidate-2-20261201/evidence/comparison-vs-range.json>)
[Candidate 2 review handoff](r4-gate-audit.md#reified-iterable-candidate-2-handoff)

### Reified Iterable candidate 2 round 2 timing approval

The independent reviewer approved candidate 2 on 2026-12-01 and
accepted the verified clean run of 696 tests in 552.094676 seconds,
77.905324 seconds below budget. The new Entry package took 2.576
seconds against a 2.631-second peer median. The packaged range case
took 10.577 seconds, within the cumulative cost reviewed in earlier
milestones. The reviewer raised no new timing findings.
[Independent stock JDK results](<E:/fenix-validation/reified-iterable-candidate-2-20261201/review-round-2/stock-replay/commands.json>)
[Round 2 approval](r4-gate-audit.md#reified-iterable-candidate-2-round-2-approval)

## 2026-12-02 Bootstrap M22 packaged nullable Iterable calls

Candidate 1 ran the incremental offline suite on Windows 11 Pro
build 26200, Temurin JDK 25.0.4.1+1 and Gradle 9.2.1 using four
maximum workers. All 696 tests executed. Four CLI tests failed
while compiling the shared `boxed.ceylon` witness for Float or
Byte. The JVM and typechecker suites passed. The wrapper exited 1
at 592.939 seconds with CLI finishing last. The 1,291 computation
paths and three pinned JARs matched before and after the run.

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=4
~~~

The mixed map case took 99.407 seconds versus 79.497 in accepted
M21. The 19.910-second difference crosses the individual case
screen. The runs used different commands and the candidate failed,
so this flags a comparison to repeat on the corrected candidate.
Common CLI, JVM, and typechecker cases also took longer in the
incremental candidate under the different project scheduling.
[Candidate 1 wrapper, XML and frozen inputs](<E:/fenix-validation/bootstrap-m22-candidate-1-20261202/evidence>)
[Candidate 1 comparison with M21](<E:/fenix-validation/bootstrap-m22-candidate-1-20261202/evidence/comparison-vs-m21.json>)

Candidate 2's clean preview was stopped to isolate the single
source-defined caller in its own application. Candidate 3 passed
the focused mixed map integration and stock launch probes after
that split. Round 2 then identified the privately listed producer
regression before an unfiltered candidate 3 run started.
Candidate 4 repaired that return and traversal boundary and
retained the reproducer in the existing mixed integration case.
[Round 2 reproduction](<E:/fenix-validation/bootstrap-m22-candidate-3-20261202/review-round-2>)
[Candidate 4 independent stock replay](<E:/fenix-validation/bootstrap-m22-candidate-4-20261202/review-round-3>)

### Candidate 6 clean run and growth review

The final source-only replica has no sibling legacy checkout.
Its 1,292 computation paths and three pinned JARs matched before
and after the clean suite at manifest SHA-256
`ffadff71986fd7b16141258e0e38f8f9619575a0e0b3dc2d9d8266bfe67d6c60`.
Windows 11 Pro build 26200, AMD Ryzen 9 5950X, Temurin
25.0.4.1+1 LTS and Gradle 9.2.1 match the comparison environment
and four-worker limit.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **624.374977 seconds**, **5.625023 seconds**
below budget. All 696 tests ran freshly and passed, with 115 CLI,
407 JVM and 174 checker cases, and zero failures, errors or skips.
The existing mixed map case added a real public CLI launch for
the source-only caller and a separate compiled private/public
iteration witness. Its runtime checks cover delayed mapping,
null and Finished, and reopening through a private helper. Both
upstream packaged cases retain their map, fold, scan and listed
Entry coverage.

| Measure, seconds | Batch-start range | Accepted M21 | Candidate 6 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 552.095 | 624.375 |
| CLI check, last project check | 608.487 | 552.024 | 624.303 |
| JVM check | 345.498 | 316.828 | 424.320 |
| Checker check | 242.998 | 227.921 | 301.521 |
| Mixed map integration | 91.448 | 79.497 | 98.892 |
| Expanded upstream range | 5.479 | 10.577 | 11.527 |
| Packaged squares, including scan | | 3.388 | 3.493 |
| Private listed Entry projection | | 2.576 | 2.582 |

`:cli:prepareCompiler` finished last at 624.310 seconds. The
wrapper increase of 72.280 seconds (13.092%) versus M21 opens a
timing investigation. The 15.848-second increase (2.604%) versus
batch start is below the relative wrapper threshold. The mixed
case increased by 19.395 seconds (24.398%) versus M21. The only
case screening against batch start is the expanded range case,
which increased 6.048 seconds over the shorter starting case.
Its cost increased 0.950 seconds versus M21, which carried the
previously reviewed expanded coverage.

Compared with M21, the 114 common remaining CLI cases used 52.136
more summed seconds. The 407 JVM cases used 243.659 more seconds
and the 174 checker cases used 36.419 more. In both of the latter
groups, the summed work increased by about 35% with no individual
case threshold. The checker executes independently of the changed
JVM lowering. The matched focused CLI replays investigate the
wrapper signal and isolate the changed case's cost from this broad
timing movement.
[Wrapper log and task timeline](<E:/fenix-validation/bootstrap-m22-candidate-6-20261202/evidence>)
[Final candidate manifest](<E:/fenix-validation/bootstrap-m22-candidate-6-20261202/evidence/expected-inputs.json>)
[Comparison with M21](<E:/fenix-validation/bootstrap-m22-candidate-6-20261202/evidence/comparison-vs-m21.json>)
[Comparison with batch start](<E:/fenix-validation/bootstrap-m22-candidate-6-20261202/evidence/comparison-vs-batch-start.json>)

#### Matched focused timing

The M21 and candidate 6 replicas ran the same three cases with
identical JDK, offline settings and worker limit. The wrapper
used 104.697 seconds on M21 and 102.882 seconds on candidate 6.
Both exited 0 with three passing cases.

~~~powershell
.\gradlew.bat :cli:test --rerun --offline --no-build-cache --console=plain --max-workers=4 --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.upstreamNonemptyMapKeepsFirstAndFoldAcrossTypedHelpers'
~~~

| Matched case, seconds | M21 | Candidate 6 | Change |
| --- | ---: | ---: | ---: |
| Mixed map integration | 93.005 | 92.857 | -0.148 |
| Boxed Float runtime control | 5.113 | 4.594 | -0.519 |
| Packaged squares control | 3.690 | 3.628 | -0.062 |

The M21 replay itself spent 13.508 seconds more on the mixed case
than its earlier clean run. Candidate 6 retained both added
compilations and launches in the matched replay. The matched case
times and the broad movement across unchanged full-suite controls
support run-to-run variation as the explanation for the wrapper
signal. The full passing evidence remains 624.374977 seconds for
the frozen candidate.
[Matched stopwatch results](<E:/fenix-validation/bootstrap-m22-candidate-6-20261202/evidence/focused-comparison.json>)
[M21 focused XML](<E:/fenix-validation/bootstrap-m22-candidate-6-20261202/evidence/focused-m21.xml>)
[Candidate 6 focused XML](<E:/fenix-validation/bootstrap-m22-candidate-6-20261202/evidence/focused-m22.xml>)

### Candidate 8 clean run and growth review

Candidate 8 extends the existing private boundary fixture with
the inherited and bound member cases from round 5. The sibling-free
replica matched its 1,292 computation paths and three pinned JARs
before and after the same clean command. Its manifest SHA-256 is
`6578bdf81827254253068e1f0e6817805843b0e18532d3afa0a19953157c49f4`.
The working tree also matched after the run.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

On Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin
25.0.4.1+1 LTS and Gradle 9.2.1, the wrapper exited 0 in
**617.486611 seconds**, **12.513389 seconds** below the limit.
All 696 tests executed freshly and passed, with 115 CLI, 407 JVM,
174 checker, and zero failures, errors or skips.

| Measure, seconds | Batch start | Accepted M21 | Candidate 6 | Candidate 8 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 552.095 | 624.375 | 617.487 |
| CLI check, last project check | 608.487 | 552.024 | 624.303 | 617.411 |
| JVM check | 345.498 | 316.828 | 424.320 | 419.711 |
| Checker check | 242.998 | 227.921 | 301.521 | 298.510 |
| Mixed map integration | 91.448 | 79.497 | 98.892 | 97.539 |
| Expanded upstream range | 5.479 | 10.577 | 11.527 | 10.641 |
| Packaged squares, including scan | | 3.388 | 3.493 | 3.577 |
| Private listed Entry projection | | 2.576 | 2.582 | 2.616 |

`:cli:prepareCompiler` finished last at 617.417 seconds. The
wrapper was 65.392 seconds (11.844%) slower than M21, 6.888
seconds faster than candidate 6, and 8.960 seconds (1.472%)
slower than batch start. No case crossed its growth threshold
against M21 or candidate 6. The expanded range case continues
to screen against the shorter batch-start case. Its 5.162-second
increase remains within the reviewed cumulative cost and it
took 0.064 seconds longer than in M21.

The 114 common remaining CLI cases, 407 JVM cases, and 174 checker
cases used 46.104, 233.955 and 37.002 more summed seconds than M21.
Compared with candidate 6 those same groups used 6.032 fewer,
9.704 fewer, and 0.583 more seconds. The repeated broader changes
in unchanged groups align with the host variation shown in the
matched M21 and candidate 6 replays. The candidate 8 mixed case
ran in 94.335 seconds in the same single-case focused run that
took 94.666 seconds for candidate 6. The inherited and bound member
coverage remains in both the fresh test suite and the stock replay.
[Wrapper log and task timeline](<E:/fenix-validation/bootstrap-m22-candidate-8-20261202/evidence>)
[Final candidate manifest](<E:/fenix-validation/bootstrap-m22-candidate-8-20261202/evidence/expected-inputs.json>)
[Comparison with M21](<E:/fenix-validation/bootstrap-m22-candidate-8-20261202/evidence/comparison-vs-m21.json>)
[Comparison with candidate 6](<E:/fenix-validation/bootstrap-m22-candidate-8-20261202/evidence/comparison-vs-candidate-6.json>)
[Comparison with batch start](<E:/fenix-validation/bootstrap-m22-candidate-8-20261202/evidence/comparison-vs-batch-start.json>)

## 2026-12-02 Bootstrap M23 checked map bodies

Candidate 1 ran the clean offline suite in a replica with no
sibling legacy checkout. Windows 11 Pro build 26200, Ryzen 9
5950X, Temurin JDK 25.0.4.1+1 LTS, Gradle 9.2.1 and the four
worker limit match the approved M22 environment.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **572.971200 seconds**, **57.028800 seconds**
below budget. All 696 tests executed freshly and passed, with
115 CLI, 407 JVM and 174 checker cases, and zero failures, errors
or skips. The existing packaged map case now compiles two independent
checked Pipeline terminals through the runtime body lowerer and
runs the resulting observer on stock JDK 25. The 1,295 computation
paths and three pinned JARs matched in the replica before and after
the run and in the workspace afterwards. Manifest SHA-256
`0e3e5ed4d9e3beb8ee23e91d86de1d4c4abf4afece719566ddb4f6fcc95fa032`.

| Measure, seconds | Batch start | Accepted M22 | M23 candidate 1 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 617.487 | 572.971 |
| CLI check, last project check | 608.487 | 617.411 | 572.899 |
| JVM check | 345.498 | 419.711 | 321.735 |
| Checker check | 242.998 | 298.510 | 234.635 |
| Mixed map integration | 91.448 | 97.539 | 86.317 |
| Expanded upstream range | 5.479 | 10.641 | 11.483 |
| Packaged squares, including scan | | 3.577 | 3.447 |
| Private listed Entry projection | | 2.616 | 2.729 |

`:cli:prepareCompiler` finished last at 572.905 seconds. The
wrapper used 44.515 fewer seconds (7.209%) than M22 and 35.555
fewer seconds (5.843%) than batch start. The expanded mixed map
case used 11.222 fewer seconds than M22. None of the candidate
cases crosses its growth threshold against M22. The 114 remaining
common CLI cases used 33.787 fewer summed seconds than M22. The
407 JVM and 174 checker cases used 223.352 and 32.164 fewer
summed seconds.

Only the previously expanded range case screens against the
shorter batch-start witness. It used 6.004 more seconds than that
witness and 0.842 more than M22. Its fixture and upstream runtime
are identical to M22. The changed runtime build code applies to
the Fenix-built archive. The matched focused replay below measures
the inherited range signal alongside the packaged squares control.
[Wrapper log, test reports and timing](<E:/fenix-validation/bootstrap-m23-candidate-1-20261202/evidence>)
[Final candidate manifest](<E:/fenix-validation/bootstrap-m23-candidate-1-20261202/evidence/expected-inputs.json>)
[Comparison with M22](<E:/fenix-validation/bootstrap-m23-candidate-1-20261202/evidence/comparison-vs-m22.json>)
[Comparison with batch start](<E:/fenix-validation/bootstrap-m23-candidate-1-20261202/evidence/comparison-vs-batch-start.json>)

### Matched range timing

The focused replay ran in the accepted M22 and M23 candidate
sibling-free replicas, in that order, on the same host and JDK.

~~~powershell
.\gradlew.bat :cli:test --rerun --offline --no-build-cache --console=plain --max-workers=4 --tests '*CompileCommandTest.upstreamRangesShareOneCheckedLoopInThePackagedApplication' --tests '*CompileCommandTest.upstreamNonemptyMapKeepsFirstAndFoldAcrossTypedHelpers'
~~~

Both runs exited 0 with two tests passed. The wrapper took 21.403
seconds for M22 and 20.551 seconds for M23. The range case took
15.409 and 15.076 seconds, and the packaged squares control took
3.805 and 3.713 seconds. The paired replay found no incremental cost
in the expanded range case. Its longer batch-start comparison
includes the range coverage added and reviewed in M22.
[Replay command and environment](<E:/fenix-validation/bootstrap-m23-candidate-1-20261202/evidence/replay-timing.ps1>)
[Replay wrapper timings](<E:/fenix-validation/bootstrap-m23-candidate-1-20261202/evidence/focused-comparison.json>)
[M22 test report](<E:/fenix-validation/bootstrap-m23-candidate-1-20261202/evidence/focused-m22.xml>)
[M23 test report](<E:/fenix-validation/bootstrap-m23-candidate-1-20261202/evidence/focused-m23.xml>)

## 2026-12-02 Bootstrap M24 bulk retirement

Both frozen candidates ran from sibling-free Git archives on Windows 11 Pro
build 26200, Ryzen 9 5950X, Temurin JDK 25.0.4.1+1 LTS, and Gradle 9.2.1
using four workers and the provisioned dependency cache.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Candidate 1 (`5f68b58c`) exited 1 in **329.527259 seconds**. All three
project suites ran freshly. CLI ran 120 cases with 47 failures, JVM ran
408 with 108 failures, and the typechecker passed all 174 cases. There
were no errors or skips. The last failing task was `:cli:test`. The two
failing test tasks prevented `:cli:prepareCompiler` from running in that
invocation. SHA-256 checks matched all 1,960 archived tracked files before
and after execution. The wrapper took 243.444 fewer seconds than
accepted M23 and 278.999 fewer than batch start. The earlier assertions
in failed tests and the absent final staging task make those deltas
unsuitable for claiming a performance improvement.

The review of candidate 1 found the private `Array.sequence()`
materialization, selection of an inherited sequence body by declaration,
and per-operation collection view checks. Candidate 2 removes those
paths while retaining tuple storage/indexing and iterator protocols.
A 43.634-second targeted run during that edit passed the seven CLI
witnesses, including M21 map/fold/scan, both M23 map witnesses, native
`className`, Character count and filter, and the no-carrier and artifact
rejection cases. JVM ran 25 focused cases with 12 failures in historical
stored range and measure scenarios. A direct JDK 25 replay preserved
private tuple indexing and the literal span loop and confirmed an
authenticated upstream bracket range slice. With no upstream carrier,
`{1,2}.sequence()` produced a located lowering diagnostic and exit 1
with no output directory.
[Candidate 1 wrapper, manifests and XML](<E:/fenix-validation/bootstrap-m24-candidate-1-20261202/evidence>)
[Candidate 2 focused records](<E:/fenix-validation/bootstrap-m24-candidate-2-20261202/evidence/focused.log>)
[Direct JDK 25 replay](<E:/fenix-validation/bootstrap-m24-candidate-2-20261202/evidence/direct-sequence>)

### Candidate 2 clean run

Candidate 2 (`f7b3eafc`) exited 1 in **321.038471 seconds**. CLI
passed 74 of 120, JVM passed 305 of 408, and the typechecker
passed all 174 cases. There were 149 failures, no errors and no
skips. All seven focused CLI witnesses also passed in the full run.
The two tests of checked source receiver maps at the public/private
carrier boundary failed. The maintained mixed-map integration test
still reaches a retired artifact and fails before its later assertions.
The failures keep this candidate open and block merge readiness.

The last task was `:cli:test` at 320.767 seconds. The checker finished
at 203.966 seconds and JVM tests at 310.366 seconds. The failing check
ended before the requested staging task. A separate
`.gradlew.bat :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4`
succeeded in 1.073 seconds with already staged files. All 1,960 archived
tracked files and three pinned JARs matched before and after the
completion invocation. The SHA-256 of the tracked-file manifest was
`cdbb36667c3263db906c4bfb3525d717577adcd1d5807220fc27ad45bdc50f75`.

| Measure, seconds | Batch start | Accepted M23 | M24 candidate 1 | M24 candidate 2 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper | 608.527 | 572.971 | 329.527 | 321.038 |
| Checker check | 242.998 | 234.635 | 205.489 | 203.966 |
| M21 packaged map/fold/scan | | 3.447 | 4.812 | 4.499 |
| Checked original map body | | | 1.398 | 1.459 |
| Checked Pipeline callbacks | | | 1.126 | 1.130 |
| Native `className` archive and application | | | 6.149 | 5.892 |

The candidate 2 wrapper ran 251.933 seconds (43.97%) shorter than
M23, 287.488 seconds (47.24%) shorter than batch start and 8.489
seconds (2.58%) shorter than candidate 1. These runs differ in the
work done before assertions fail. The same 70 passing CLI controls
used 197.422 summed seconds against 161.279 on M23. The 302 JVM
controls used 549.406 against 519.531, and the 174 checker cases
used 113.293 against 106.579. Against batch start, the matching
controls used 5.000 more CLI seconds, 13.536 fewer JVM seconds
and 1.922 more checker seconds. Summed case durations describe
work across overlapping forks.

No common passing case crossed the five-second and 25% growth
thresholds against M23, batch start or candidate 1. New passing
CLI cases ranged from 1.130 to 5.892 seconds against a 5.324-second
median for six cases doing compilation and separate JVM launches.
The six controls cover explicit external dependencies, packaged M21
map/fold, Character count and filter, object first access and caught
assertions. New builder cases ranged from 1.039 to 2.522 seconds.
The four common builder compilation and rejection cases had a
2.298-second median. Neither group crossed the new-case threshold.
[Candidate 2 wrapper, manifests and XML](<E:/fenix-validation/bootstrap-m24-candidate-2-20261202/evidence>)
[Comparison with M23](<E:/fenix-validation/bootstrap-m24-candidate-2-20261202/evidence/comparison-vs-m23.json>)
[Comparison with batch start](<E:/fenix-validation/bootstrap-m24-candidate-2-20261202/evidence/comparison-vs-batch-start.json>)
[Comparison with candidate 1](<E:/fenix-validation/bootstrap-m24-candidate-2-20261202/evidence/comparison-vs-candidate-1.json>)

### Candidate 3 clean run

Candidate 3 (`1c37cdae`) uses the checked public Iterable and
Sequential carriers for String arguments. `process.arguments` can
flow through a typed Iterable helper without copying through the
former private Array representation. The same bridge still accepts
private listed String streams. The targeted 29.318-second run
passed ballot tally, literal ballot frequencies, String traversal,
M21 map/fold/scan and both M23 witnesses. Three tests still fail
at concrete Sequential or private map boundaries. The compiler
cannot yet transport private literals into an exact public
Sequential or bridge all checked private stream bodies.

The prescribed clean wrapper exited 1 in **316.172534 seconds**.
CLI passed 75 of 120, JVM passed 305 of 408, and the typechecker
passed all 174 cases. There were 148 failures, zero errors and zero
skips. Ballot tally was the only test whose status changed since
candidate 2. It passed in 3.711 seconds, compared with 3.197 in M23.
The 148 failing witnesses remain executable. Their failures block a
merge. The checker finished at 198.548 seconds, JVM tests at 301.848
seconds and the last task, `:cli:test`, at 315.848 seconds.
The separately invoked `:cli:prepareCompiler` succeeded in 1.231
seconds using the files staged during CLI testing. The 1,960 tracked
paths and three pinned JARs matched before and after the clean run.
The tracked-file manifest SHA-256 was
`4d0a6c31d21f568c9c4c2470f730143575eb33cef6d434d70228aebfafa0fd71`.

The failed wrapper took 256.799 seconds less than M23, 292.354
less than batch start and 4.866 less than candidate 2. Against
M23, 71 common passing CLI cases used 198.688 summed seconds
against 164.476, 302 JVM cases used 538.242 against 519.531, and
174 checker cases used 111.646 against 106.579. Against batch
start these project deltas were 3.218, -24.700 and 0.275 seconds
across the matching passing cases. No common case crossed the
runtime-growth threshold. The package-and-launch CLI control
median was 4.782 seconds. The checked map and Pipeline witnesses
ran in 1.390 and 1.130 seconds and the native className archive
witness took 6.083. None of the new cases crossed the review screen.
[Candidate 3 wrapper, manifests and XML](<E:/fenix-validation/bootstrap-m24-candidate-3-20261202/evidence>)
[Comparison with M23](<E:/fenix-validation/bootstrap-m24-candidate-3-20261202/evidence/comparison-vs-m23.json>)
[Comparison with batch start](<E:/fenix-validation/bootstrap-m24-candidate-3-20261202/evidence/comparison-vs-batch-start.json>)
[Comparison with candidate 2](<E:/fenix-validation/bootstrap-m24-candidate-3-20261202/evidence/comparison-vs-candidate-2.json>)
