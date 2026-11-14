# Development feedback timing probe

Run from the project root with a provisioned JDK 25 and the existing distribution
in `cli/build/parser/lib` (normally staged by `:cli:prepareCompiler`):

```powershell
python specs/experiments/development-feedback/profile.py --jdk C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang
```

This does not build or modify the compiler. It compiles a small test wrapper,
then compares three alternating source/precompiled launches with eight calls
in a single JVM for help, syntax rejection and semantic rejection. Five
`java -version` timings provide a startup comparison. Expected exit categories
are checked; this is not a replacement for diagnostic/behavior acceptance.

All output goes to a unique `build/feedback-profile/run-*` directory. Records
contain commands, outputs, elapsed seconds, JDK version and distribution hashes.
The first in-process call is cold relative to the subsequent calls. This small
sample does not control filesystem caching, JIT compilation, host contention or
security-scanner behavior. Compare larger samples before setting performance gates.

Optional `--historical-root <path>` inventories saved M15-day command records
under that root. It includes partial attempts: select successful evidence paths
from milestone history before aggregating. The option is unnecessary for timing
and never reads the sibling legacy checkout by default.

See [investigation and recommendations](../../development-feedback-investigation.md)
and [dated evidence](../../../docs/history/development-feedback.md).

## Phase and worker profiling

After `:cli:prepareCompiler`, run the small phase samples:

```powershell
python specs/experiments/development-feedback/phases.py --jdk $env:JAVA_HOME
python specs/experiments/development-feedback/phases.py --jdk $env:JAVA_HOME --events compare
python specs/experiments/development-feedback/workers.py --jdk $env:JAVA_HOME
```

`phases.py` defaults to two fresh JVMs per syntax rejection, semantic rejection
and successful compilation, each with one cold and three warm invocations.
It compiles the small probe once, checks result categories/located diagnostics,
and saves short JFR recordings, phase summaries, CPU/wall times, commands and
compiler hashes under `build/feedback-phases/`. `--events compare` alternates
no-recording/enabled/enabled/no-recording across the same three cases; disabled
events with built-in recording can also be measured via `--events disabled`.
`--lib <local-JAR-directory>` selects a saved compiler for controlled comparisons.
Recordings are opt-in and timings include profiler overhead. Inclusive totals
must not be added to nested child phase durations. JFR can be inspected with
`$env:JAVA_HOME/bin/jfr.exe summary <profile.jfr>` or `print --events ...`.

`workers.py` alternates one/two/two/one workers over the same 26 representative
M11 case IDs, one aggregate at a time, saving separate coordinator evidence and
CPU/heap-pool reports. It does not run complete acceptance. For full comparison,
run `acceptance.py --workers 1 --matrix-only`, then the complete aggregate with
`--workers 2` (or default one); do not layer additional pools over these commands.
See [current policy](../../../docs/usage/development-feedback.md) and the
[profiling review handoff](../../development-feedback-profiling-review-handoff.md).
