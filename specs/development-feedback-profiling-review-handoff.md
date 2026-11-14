# Compiler profiling and isolated worker review handoff

Baseline: `a3c3101`, the reviewed first feedback pilot. This second approved
round measures before selecting an optimization. No compiler/library semantics,
dependency policy, bootstrap AST/model sharing or resource cache changes.

Changed production paths: `CompilerPhase.java` in the project-owned profile
package and small scopes in `LanguageBootstrap`, `CeylonTypechecker` and
`CeylonJvmCompiler`. The JDK's standard `jdk.jfr` module is used by the compiler
tool. Events are disabled by default (`@Enabled(false)`), have no stack traces,
contain only a phase label and timing, and hold no compiler models or timing
sink. The generated application's java.base-only contract is unchanged. Event
close records elapsed work even when the enclosing operation throws; a duration
event is not a success assertion. Nested `frontend.total`/`bootstrap.total`
events are inclusive and must not be summed with child phases.

Measured baseline: two fresh JVM samples per syntax/semantic/success case, four
calls each (first cold compiler state, three warm), short built-in profile JFR
recordings and explicit compiler phase events. Bootstrap analysis dominates
semantic cases; resource reads/UTF-8 are only approximately 1.4%, so resource
caching was rejected. JFR samples show tree/model traversal; no single safe
analysis optimization was proven. Removing visitors or sharing mutable frontend
models would require separate design/correctness work. This round optimizes
test execution, not the semantic pipeline.

The M11 base test now has single/shard0/shard1 concrete subclasses. One Gradle
test task chooses the classes and a one/two-worker global budget; shards never
run in unsafe same-JVM threads. All original 280 named cases/assertions remain
unchanged. Reports/temporary outputs have distinct shard paths; the coordinator
requires exact disjoint full coverage, correct assignment and distinct PIDs.
Optional subsets are explicitly incomplete experiments, with Java-owned regex
selection and known unique case-ID/shard validation. Two-worker focused runs
must select both shards; use one for a single case. Regexes travel in UTF-8
files, avoiding the Windows batch `|` parsing defect identified during review.
File contents become a Gradle test system property input during configuration.

`acceptance_test.py` checks union/assignment, unknown/partial/duplicate/zero IDs,
failed/errored/skipped results, repeated process/shard identities, nonzero child
fail-fast, forbidden partial acceptance and metacharacter-safe transport.
`CompilerPhaseTest` checks default-disabled recording, no frontend/bootstrap on
syntax rejection, repeated fresh reads/parses/analysis and successful backend
events. Existing corrupt/missing resource and invocation-isolation tests remain
active without stubs/caches. No M12/M13/M14/M15 regression was removed.

Reproducible phase/JFR and worker experiments live under
`specs/experiments/development-feedback/`: `phases.py`, `PhaseProbe.java`, and
`workers.py`. Results, input hashes, cold/warm samples, CPU and heap-pool metrics
are saved under ignored `build/`. Peak heap-pool sums are not RSS or simultaneous
process peaks; process CPU includes JIT/GC threads. No total OS-process census
or bootstrap immutable-state optimization is claimed.

Default remains one worker: representative two-worker wall improvement trades
against materially higher CPU/memory. Full one/two comparisons and final gates
are appended to [dated evidence](../docs/history/development-feedback.md).
Use the [validation guide](../docs/usage/development-feedback.md) for commands.
No repeated old M1–M15 runner sweep is required for this harness/profiling delta.
No clean is needed: no production build/generator inputs changed; ordinary
incremental source compilation is exercised. Compiler source scopes and new
tests require a fresh ordinary JUnit gate, followed by complete M11 acceptance.

Final code remains uncommitted for independent review. Static review may run
while final gates execute, but no competing compiler/test processes should run.

Recovery on 2026-11-14 verified all 26 frozen input hashes unchanged. The
ordinary final gate had already completed successfully during the usage-limit
interruption: 283 fresh tests (101/147/35), zero failures/errors/skips, 710.711s.
Its timestamped XML is archived in `build/feedback-round2-final-junit-results/`;
it was inspected/recovered, not repeated. Full one-worker matrix-only and full
two-worker complete acceptance run sequentially next, with matrix timing and
external timing explicitly separated in history.

Observed limitation: modulo-two inventory assignment puts all order0 direct
frontend probes in shard0, so the 140-case shards have unequal cost. The full
run visibly finished shard1 earlier. No late mapping change/restart was made;
pair-rotated/weighted deterministic assignment remains a separately validated
future option. Default remains one process and final claims use actual current
mapping, not an assumed evenly balanced speedup.

Final full results (2026-11-14): one-worker matrix-only passed all280 IDs in
634.426s; two-worker matrix passed the exact same IDs in479.512s (24.4% less
wall), then66 retained external checks in73.268s. Complete two-worker aggregate
552.794s. Worker class-interval CPU rises745.172→915.875s (+22.9%); heap-pool
peak sum592.1→1036.2MB (~1.75x, not RSS). Default remains one, two opt-in.
No claim compares matrix-only one against complete two totals.

Evidence: `build/feedback-m11/20261114-011753-fdbc9f8a/`,
`build/feedback-m11/20261114-012836-f7175c21/`, external
`build/acceptance-interface-chains/20261114-013635-d437b3b7/`, consolidated
`build/feedback-round2-comparison.json`. Compiler/fixture/harness input manifests
match exactly across modes; all26 frozen hashes remain unchanged. Cases were
fresh, dependencies incremental; no broad repeat or old runner sweep occurred.
CPU-heavy gates are complete, so independent focused review probes can now run.

Independent Astra Medium review completed on 2026-11-14. The Windows selector
P2 is fixed and freshly verified; no actionable findings remain. Eight guards,
three phase tests, focused one/two-worker selectors (including Java-only regex),
and four isolated canonical executions/java.base checks passed. Full gate and
benchmark evidence was inspected rather than repeated. See the independent
review section in the dated history for exact evidence and remaining limits.
