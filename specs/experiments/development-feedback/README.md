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
