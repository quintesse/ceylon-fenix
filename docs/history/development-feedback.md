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
Gradle9.2.1, same E: checkout. Runs resumed after an idle interruption; OS/JIT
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
