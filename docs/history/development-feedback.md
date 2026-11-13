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
