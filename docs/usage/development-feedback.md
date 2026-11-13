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
  python "specs/experiments/$gate" --jdk $env:JAVA_HOME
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
