# Post-M13 planning experiments

**UNAPPROVED M14 proposal; no compiler implementation here.** Run from
`E:\ProjectsOther\ceylon\ceylon-fenix` with a full JDK 25 and provisioned Gradle
dependencies. Source fixtures are synthetic, not extracted library implementations.

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
./gradlew.bat :cli:prepareCompiler --offline --console=plain
python specs/experiments/014-instance-state/inspect_sources.py --legacy ../ceylon-eclipse
python specs/experiments/014-instance-state/run.py --jdk $env:JAVA_HOME
```

`inspect_sources.py` is a separate read-only investigation tool. It requires the
pinned legacy git revision `060c4faecbcf0f334565832354683b4bb1d31e2c`, reads git
blobs plus working source bytes and writes their hashes/status/commands to ignored
`build/investigation-014-sources/<unique>/source-evidence.json`. It also computes
reachability over the existing historical semantic-graph.json. It does not run
the compiler, import code, regenerate that graph or prove a minimal runtime closure.
Checkout byte equality and newline-normalized equality are reported separately.

`run.py` uses only Fenix inputs, copies the five-JAR staged compiler distribution,
CLI, probe and synthetic fixtures into `build/investigation-014/<unique>/`, and
records commands, exits, stdout/stderr, hashes and summary. No sibling path is
allowed in its subprocess argv. It executes independent parsing/semantic checks
for 16 cases and current production rejection for 32 mixed API batches in both
input orders with fail-fast emission/publication hooks, plus a CLI candidate
rejection. It executes the unchanged M13 canonical control in class and JAR forms
with its original 12-line oracle and checks java.base dependencies. Each child
process has a finite timeout; the empty user home and scrubbed Java environment
reduce accidental input. Runs are not OS-level filesystem or network denial.

Evidence categories must stay distinct:

| Artifact | Meaning |
| --- | --- |
| source-evidence.json | Pinned static source/hash trace; traversal of historical semantic graph |
| BaselineProbe.java / boundaries.stdout.txt | New independent frontend checks and actual M13 backend rejection barriers |
| candidate and checkpoints | Proposed future runnable M14 programs, currently rejected; oracle follows source semantics |
| fenix-control-* | Actual Fenix execution of closed M13 behavior only |
| Handwritten representation prototypes | None created or executed in this investigation; older milestones' prototypes remain historical |

The candidate expected file contains 26 lines with a final newline. The experiment
does **not** pretend those lines were emitted by Fenix. Retain this runner as the
historical baseline after implementation; add a separate production runner then.
Results and limits are in [history](../../../docs/history/milestone-14-instance-state.md).
