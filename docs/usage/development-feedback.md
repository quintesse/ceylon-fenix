# Development validation

Run from the project root with JDK 25 and provisioned Gradle dependencies. Keep
one suite running at a time. Use invocation-local compiler models and fresh case
outputs; do not share mutable bootstrap state to improve timings.

| Tier | Work |
| --- | --- |
| Incremental editing | New/failing case and directly affected tests; incremental build, no clean |
| Runnable checkpoint | Feature tests, mapped neighboring regressions and canonical application smoke; broad lowering changes require the JVM suite |
| Final candidate | Freeze compiler/fixtures/build inputs; fresh full ordinary JUnit gate and one complete mapped acceptance run |
| Independent review | Inspect evidence, freshly run changed-area cases and canonical execution, add independent probes; broaden if findings or evidence gaps warrant it |

Production build or generator changes affecting generated/compiler/distribution
outputs additionally require clean offline regeneration and full distribution/
isolation checks. Test-task-only registration/filtering changes require focused
task discovery/execution and affected acceptance; they do not require clean
parser regeneration. Existing accepted milestone requirements continue
to apply until explicitly replaced by a coverage ledger. Documentation-only
changes can reuse code evidence when compiler, fixtures and build inputs match.
Record commands, JDK/environment, hashes, completion and elapsed time; distinguish
filtered, cached/up-to-date, interrupted and freshly executed results.

Focused examples:

```powershell
./gradlew.bat :jvm:test --tests '*InterfaceChainCompilerTest' --offline --console=plain
./gradlew.bat :cli:m11Acceptance --rerun -PfenixM11Case='^typed-no-implementor/v0/order0$' --offline --console=plain
```

The M11 selector is a Java regular expression against stable IDs
`family/v0/order0`; a selector matching nothing fails. Omit it for all 280 named
matrix cases. Each case has fresh files, compiler invocations and output paths.
JUnit XML records individual results/timings; successful cases also print
monotonic elapsed milliseconds, boundary and zero child-process count.
Filtered runs are focused feedback, never complete acceptance. The aggregate
entry point rejects anything except 280 distinct passing, unskipped matrix cases.

The current complete M11 acceptance command stages incrementally, freshly runs
the complete in-process matrix, then runs the retained external contracts:

```powershell
python specs/experiments/011-interface-chains/acceptance.py --jdk C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang
```

The default remains one process worker. Add `--workers 2` for two isolated
process shards under a single Gradle `--max-workers=2` budget. No other whole
suite runs concurrently. Each shard executes alternating canonical case IDs;
the coordinator requires exact per-shard assignment, the disjoint complete
280-case union and distinct worker PIDs. XML/HTML paths include the worker count,
and aggregate evidence copies each shard's XML to its unique run directory.
Case outputs also use class-specific fresh workspace directories. No same-JVM
test concurrency or shared mutable compiler state is introduced.
The measured full matrix improved 10m34s→7m59s with two workers, at +22.9%
worker CPU and ~1.75x heap-pool metric; these single-host results do not imply a
universal speedup. Default one conserves resources; two is explicit opt-in.

Focused worker experiments use `--matrix-only`, which is explicitly incomplete
acceptance. `--case` is a Java regex passed in a UTF-8 file, so Windows batch
metacharacters are not interpreted by a shell:

```powershell
python specs/experiments/011-interface-chains/acceptance.py --jdk $env:JAVA_HOME --workers 2 --matrix-only --case '^(block-getter/v3|semantic-wrong-type/v0)/order[01]$'
python -B specs/experiments/011-interface-chains/acceptance_test.py
```

Focused evidence checks known unique IDs and correct shard placement; Java owns
regex filtering. It never claims the full matrix ran. A zero-match selection
fails. With two workers the selection must include cases in both shards; use
one worker to select a single case. Direct Gradle `-PfenixM11Case` is suitable
for simple regexes; use `-PfenixM11CaseFile=<UTF-8-file>` for metacharacters on
Windows. File contents are read into the test system property during Gradle
configuration and therefore participate in task input tracking.

Evidence goes to `build/feedback-m11/` and `build/acceptance-interface-chains/`.
The [coverage ledger](../../specs/011-interface-chains-coverage.md) defines this
replacement. `production.py --retained-only` alone is incomplete; its default
legacy full mode remains available for comparison, not an additional required
gate. Historical `run.py` and handwritten probes remain historical evidence.

A fresh full ordinary JUnit gate (ordinary `test`/`check` excludes only the new
`m11-acceptance` tag; all previously existing tests remain included):

```powershell
./gradlew.bat :model:test --rerun :typechecker:test --rerun :jvm:test --rerun :cli:test --rerun --offline --console=plain
```

`--rerun` refreshes the selected test task while leaving dependency compilation
incremental. Avoid nested runner parallelism, retries or increased deadlines as
performance fixes. If file creation or a process stalls, stop broad validation,
capture a process/thread/I/O diagnostic and one small read/write/launch probe
before deciding how to resume. A rerun is fresh evidence only after completion.

M9/M10/M12–M15 external matrices and shared infrastructure consolidation remain
future work. This pilot does not change compiler/library behavior or replace
the existing launcher, corrupt/missing-input, dependency, processor, runtime,
publication or distribution-isolation regression tests.

This guide is adopted policy for the pilot and supersedes the investigation's
recommendation-only status. Earlier evidence remains historical. The final gates
for this harness-only increment are the fresh ordinary JUnit command above and
the complete M11 aggregate. Other production gates remain active: when an
accepted milestone/handoff requires predecessor regression acceptance, run its
applicable gates from this inventory (sequentially), rather than infer retirement
from the M11 migration:

```powershell
$gates = @(
  '006-nullable-text/run.py', '007-bounded-loops/run.py',
  '008-reference-objects/run.py', '009-interface-implementations/production.py',
  '010-interface-properties/production.py', '011-interface-chains/acceptance.py',
  '012-conditional-expressions/production.py', '013-generic-references/production.py',
  '014-instance-state/production.py', '014-instance-state/untaken.py',
  '015-callable-capture/production.py'
)
foreach ($gate in $gates) {
  $migrationFlags = if ($gate -in @('008-reference-objects/run.py', '009-interface-implementations/production.py', '013-generic-references/production.py')) { @('--m19-contract') } else { @() }
  python "specs/experiments/$gate" --jdk $env:JAVA_HOME @migrationFlags
  if ($LASTEXITCODE -ne 0) { throw "Failed: $gate" }
}
./scripts/verify-jvm.ps1 -SkipBuild -JdkHome $env:JAVA_HOME
./scripts/verify-java-interop.ps1 -JdkHome $env:JAVA_HOME
```

The infrastructure commands retain the earlier JVM/Java-interop boundary checks;
`-SkipBuild` requires a completed appropriate build/test gate first. No other
production runner or historical assertion is superseded by this pilot. Clean
regeneration requirements for accepted production build/generator work affecting
generated/compiler/distribution outputs also remain active.

For the M19 candidate, the M8/M9/M13 flags above run approved former String negatives
as separate successes with adjacent optional-actual rejections. Historical default
modes remain unchanged. M16 and M18 use `--m19-contract`; M17 requires both
`--m18-contract --m19-contract`. Each run records its own migration ledger.

The complete frozen M19 candidate entry point preserves the source/fixture hash
manifest, fresh clean ordinary JUnit XML, staged JAR hashes, and eighteen sequential
gate logs, stopping on the first failure or changed input:

```powershell
python specs/experiments/019-string-transport/final_candidate.py --jdk $env:JAVA_HOME
```

This includes the full M19, mapped M18/M17/M16, complete M6-M15 inventory (including
M11 acceptance and M14 untaken), and both infrastructure gates. Its `inputs.json`
excludes mutable documentation except AGENTS and the accepted M19 spec/handoff.
Final documentation may therefore be completed against the identical code freeze.
See the [M19 coverage ledger](../../specs/019-string-transport-coverage.md) and
[review handoff](../../specs/019-string-transport-review-handoff.md). Independent
review, milestone closure and commit remain separate steps.

M9 also has an M19-only `generic-interface` mapping: all four original layouts in
both source orders become dormant successes, with `I<String?>` replacements. Its
generic member-call negatives stay unchanged. This additional String-only case
was discovered by the complete predecessor gate; spec 019 planning files remain
preserved. See the production history and coverage ledger for the addendum.
