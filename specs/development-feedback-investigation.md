# Faster development feedback

2026-11-13. Investigation and recommendations against `975ae32` (closed M15).
This is a tooling/process proposal, not an M16 language proposal. No acceptance
requirement, compiler behavior or test has been removed or disabled.

## Findings

The main opportunities are tiered validation, fewer fresh compiler processes,
and reliable execution infrastructure. Replacing Python syntax with JUnit syntax
would not itself fix the problem.

1. **JUnit already exists.** `build.gradle` uses JUnit Jupiter 5.14.1 and Gradle's
   JUnit Platform. The 280 tests comprise 35 CLI, 144 JVM and 101 typechecker tests.
   Most backend tests call `CeylonJvmCompiler.compile` directly, although execution
   and bytecode-tool checks still fork processes. Java dependency fixtures already
   use `ToolProvider.getSystemJavaCompiler()` in several helpers.
2. **External acceptance is a second large suite.** Seven completed M9–M15
   `commands.json` files contain 1,698 commands, including 1,406 source-file Java
   launches. M15 alone has 279 such launches among 339 commands. These counts do
   not include all earlier gates, PowerShell infrastructure or JUnit children.
   They are process counts, not unique behavioral assertions.
3. **Some batching already works.** M15's 474 API rejection batches run in four
   precompiled `ProductionAdmission` workers. Moving these into JUnit improves
   discovery/reporting, but does not eliminate 474 JVM starts: those starts do
   not exist. The much larger opportunity is the CLI matrix around them.
4. **Semantic setup persists inside a JVM.** `CeylonTypechecker.run` calls
   `LanguageBootstrap.load`; every invocation reads/parses 200 bundled sources
   and runs their semantic pipeline. Invocation-owned AST/model state is
   intentional. Warm-up helps, but JUnit cannot remove this work automatically.
5. **M15 had a host incident.** The session records native file-creation stalls
   on E:, a hash-verified copy to C:, overlapping validation, timeout failures,
   stopped runs and repeated clean builds. Later CLI timings were dramatically
   better. Neither normal JVM startup nor a particular physical drive alone
   explains this incident; its OS/storage/security-scanner cause is unproven.
6. **Validation expands with milestone history.** The M15 handoff explicitly
   requires clean regeneration plus applicable M1–M14 gates plus M15 acceptance.
   It does not require full validation after every edit. The session initially
   used focused tests, but launched broad validation before source/test fixtures
   stabilized, then restarted it. Future handoffs should make the tiers explicit.

## Observed cost

These are saved results, not full suites re-executed for this investigation.
See [dated evidence](../docs/history/development-feedback.md) for provenance.

| Successful implementation-time gate | Elapsed |
| --- | ---: |
| Clean regeneration, build and 280 JUnit tests | 42m 12s |
| M15 acceptance | 9m 57s |
| Existing M6–M14 Python gates, including untaken-path probe | 51m 36s |
| JVM and Java-interop infrastructure children | 4m 08s |

These successful gates alone account for about 108 minutes of work, before failed
attempts, edits and investigation. Do not sum all session tool durations: some
commands and coordinators overlapped or waited for prerequisites. The retrieved
chat metadata spans 4h 10m; it is not a CPU-time or detailed attribution measure.

M9–M12 account for 40m 24s of the 51m 36s older Python gates:

| Gate | Commands | Elapsed |
| --- | ---: | ---: |
| M9 implementations | 335 | 9m 43s |
| M10 properties | 164 | 7m 15s |
| M11 chains | 345 | 12m 22s |
| M12 conditionals | 310 | 11m 04s |

The successful implementation XML totals 28m 08s for CLI tests, 8m 58s for JVM
tests and 1m 12s for typechecker tests. The later review XML totals 1m 49s,
10m 39s and 1m 07s respectively; its whole Gradle run was 13m 39s. These runs
used different roots and host conditions, so this is evidence of variability,
not a controlled E:-versus-C: performance comparison.

Current review results identify useful optimization targets:

| Test/class | Time | Action |
| --- | ---: | --- |
| `JvmCompilerTest.allExcludedFamiliesFailEvenUnused` | 28.8s | Expose individual cases; retain exclusions and locations |
| `ReferenceObjectCompilerTest.excludedNeighborsFailWithoutEmissionEvenUnused` | 24.7s | Parameterize cases; map overlap with external negatives |
| `InterfaceChainCompilerTest.everyNewNestedBinaryIsCollisionChecked` | 21.6s | Reuse immutable compiled fixture inputs; preserve each collision |
| `InterfaceImplementationCompilerTest.defaultBodiesResistHostileNamesAndEveryBinaryIsInventoried` | 19.1s | Consolidate fixture construction, preserve hostile-name coverage |
| `CallableCompilerTest.admissionNegatives` | 16.8s | Individually selectable negative cases |
| Entire `OutputPublicationTest` (8 tests) | 0.04s | Keep; removing it saves essentially nothing |
| Entire `ParserTest` (27 tests) | 0.24s | Keep; removing it saves essentially nothing |

Long methods contain many cases. A slow method is not evidence that its behavior
is dispensable, nor does its elapsed time isolate bootstrap from other work.

## Small controlled launch experiment

Executed sequentially from this project on JDK 25.0.4.1, using the already staged
five-JAR distribution. Three alternating fresh-process samples per mode; eight
calls in a separate shared JVM, with first call reported separately. No Gradle
build or full acceptance run was needed. These are small warm-host samples, not
a throughput benchmark or a prediction of the whole-suite speedup.

| Operation | Source launcher, median | Precompiled wrapper, median | Shared JVM, first / median subsequent |
| --- | ---: | ---: | ---: |
| `--help` | 364 ms | 66 ms | 18 ms / 0.017 ms |
| Syntax-gated rejection | 445 ms | 178 ms | 132 ms / 1.9 ms |
| Semantic rejection (`absent()`) | 2,659 ms | 2,398 ms | 2,328 ms / 1,197 ms |

Five `java -version` launches had a median of 40.5 ms. Thus bare startup is a
small part of the semantic example. Source compilation and cold compiler setup
are material too. Java source-file mode compiles source before execution, as
documented in the [JDK 25 launcher manual](https://docs.oracle.com/en/java/javase/25/docs/specs/man/java.html#using-source-file-mode-to-launch-source-code-programs).

Reproduce after provisioning/staging the existing distribution:

```powershell
python specs/experiments/development-feedback/profile.py --jdk C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang
```

The script writes only under a unique `build/feedback-profile/run-*` directory.
It checks expected exit categories; it is a timing probe, not replacement
acceptance. Historical command inventory is optional via `--historical-root`.

## Recommended sequence

### 1. Establish explicit validation tiers immediately

Adopt this in future handoffs and project guidance; do not silently reinterpret
old milestone acceptance requirements during their execution.

| When | Required work |
| --- | --- |
| Editing a feature | Failing/new test and directly affected classes; incremental build; no `clean` |
| Runnable checkpoint | Feature tests, mapped neighboring regressions and canonical application smoke |
| Final implementation candidate | Fresh full JUnit run and one consolidated acceptance run on frozen inputs |
| Release/build-generator change | Clean offline regeneration and full distribution/isolation gates |
| Independent review | Inspect full evidence; fresh changed-area tests, canonical execution and independent probes; expand for findings or invalid evidence |
| Documentation-only correction | Relevant document/link checks; reuse code evidence if code, fixtures and build inputs are unchanged |

During migration retain a final clean gate if the accepted milestone still
requires it. Never label a filtered, cached, interrupted or up-to-date test as
fresh full validation. Evidence reuse must bind source/fixtures, compiler and
dependency hashes, JDK, command, environment and completed result. Compiler
changes invalidate prior final acceptance; documentation changes need not.

Existing focused command (recommended; not rerun in this investigation):

```powershell
./gradlew.bat :jvm:test --tests '*CallableCompilerTest' --offline --console=plain
```

For sequencing changes add `ConditionalExpressionCompilerTest`; for generic
admission add `GenericReferenceCompilerTest`; for capture/state interaction add
`InstanceStateCompilerTest`. Broad lowering changes warrant the full JVM suite
at the checkpoint. Parser/bootstrap/build changes require their own wider impact
mapping. Use test selection by dependency/behavior, not just changed filenames.

### 2. Move behavioral matrices into the existing JUnit system

Pilot M11 (the slowest historical gate), then M9/M10/M12 and M15. Turn cases
into named parameterized tests with stable IDs. Invoke `CompileCommand.run`
with explicit streams for CLI behavior, or compiler APIs for semantic/lowering
behavior. Both seams already exist. Keep fresh per-case model state and outputs.
Keep API fail-fast emitter/publication hooks and physical traversal permutations.

Use a small number of reused Gradle worker JVMs. Initially run cases sequentially
inside each worker. Gradle supports filtering and worker reuse; low `forkEvery`
values can harm performance. See [Gradle testing documentation](https://docs.gradle.org/current/userguide/java_testing.html#sec:test_execution).
Audit isolation before adding a second worker; do not enable arbitrary same-JVM
thread parallelism or combine unrelated negatives into one compiler invocation,
where one early failure could mask another.

A low-effort intermediate step is precompiling a test-only launcher once. The
semantic sample saves only about 10% per fresh launch that way; the larger gain
comes from reusing the JVM. Keeping Python as a thin coordinator is also viable.
JUnit is preferable here for existing integration, case selection, timing and
failure reports, not because Python process management itself is expensive.

Retain true external tests for all three source launchers; real exit codes and
streams; copied distributions/fresh homes; missing/corrupt bootstrap; process
environment isolation; OS file locks; class-directory/JAR execution; missing
dependencies; processor/source-path isolation; and deliberate process failures.
Do not load hostile fixtures into the ordinary test worker. Generated programs
can continue running externally initially; optimize their classloading only
after measuring and preserving static-state, failure and stream isolation.

### 3. Consolidate coverage rather than delete slow tests

Build a coverage ledger from spec assertions to permanent tests. Retain all unique
behavior. Move exhaustive negative families/permutations into API tests and keep
representative process cases for each CLI failure category. A duplication is
removable only when the replacement verifies the same invariant, boundary,
diagnostic and relevant physical ordering.

Run one shared publication/isolation infrastructure suite, with representative
binary shapes from interfaces, generics, state and closures. Do not repeat all
infrastructure permutations merely because a new milestone was added; retain
feature-specific collision inventories where the generated shape differs.

Leave historical preimplementation `run.py`/prototype probes as historical
evidence, outside current acceptance. After replacement coverage is demonstrated,
archive superseded production orchestration instead of requiring every past
milestone runner forever. Compare old/new results once on identical inputs before
retiring a runner. Do not remove M12 chain-performance tests, M13 opaque-generic
guards, capture/state/order regressions, or publication/isolation checks to save time.

### 4. Make validation resilient and measurable

Add monotonic per-case and per-process timings, phase labels, process counts,
timeouts and completed IDs to one runner. Existing Python `commands.json` records
mostly omit elapsed time. Use append-only JSONL events rather than rewriting the
entire JSON history under a lock after every subprocess; the current pattern is
visible in M15, but its performance contribution has not been measured.

One coordinator should stage once, await successful staging, then run suites with
a global process budget. Current runners already create 3–4 workers internally;
parallelizing whole runners on top caused contention in M15. Start with one suite
at a time and at most two measured workers, then tune from throughput/tail latency.
Keep timings and results separate from scheduler prerequisite-wait time.

On abnormal file latency, stop broad validation, capture one thread/process/I/O
diagnostic, and compare a tiny read/write/launch probe before retrying. Do not use
repeated clean builds or increased timeouts as a performance fix. A validated
local checkout/worktree is simpler than recurring ad-hoc copies and overlays;
do not assume moving to C: alone solves the issue. A resumable runner may reuse
completed IDs only with unchanged validated inputs and independent case setup.

### 5. Profile bootstrap before changing compiler architecture

Measure parsing, bootstrap, analysis, lowering, javac and publication separately
in repeated checks. Bootstrap is a credible substantial cost from source tracing,
but its precise share was not profiled here. First consider safe immutable resource
byte/text caching and batched immutable fixture compilation. Sharing a mutable
bootstrap AST/model across tests would violate the current isolation design and
could hide compiler bugs; any snapshot/clone design needs dedicated correctness
work. Do not optimize it by weakening semantic analysis.

Configuration caching, extra Gradle parallelism, CDS/AOT and native compilation
are later options. They do not address the largest demonstrated workflow and
process-count costs. No JDK, Gradle or JUnit upgrade is needed to start.

## Investigation and handoff process

Use one canonical fixture, one coverage ledger and shared test helpers. Planning
should define required behaviors and reference existing regression IDs rather
than demand another monolithic production runner. Prototype only unresolved
representation questions; prototype evidence remains distinct from Fenix execution.
Validate synthetic fixture syntax/types early so invalid examples do not repeatedly
restart a late acceptance matrix. Give runners case selectors from their first use.

Keep the accepted contract, concise delta handoff and one dated results manifest;
avoid duplicating validation instructions across plan, spec and both handoffs.
Freeze implementation/test inputs before the final gate and stop repeating broad
checks once they pass, unless a change or finding invalidates them.

Proposed performance budgets, not promises: under one minute for focused feedback,
under five minutes for a checkpoint, and 10–20 minutes for consolidated acceptance
on a healthy host. First implementation should measure a pilot against today's
baseline, preserve the coverage ledger, and publish achieved times before claiming
these budgets. Process tiers and the M11 harness pilot are the recommended first
increment; bootstrap caching should be a separate measured decision.

## Implementation follow-up

The 2026-11-13 first increment adopts the validation tiers and pilots the M11
negative matrix in JUnit. The findings and proposals above are the original
investigation, not a claim that all recommendations are implemented. Current
commands and policy live in [the validation guide](../docs/usage/development-feedback.md),
with [M11 assertion mapping](011-interface-chains-coverage.md) and appended
[measurement/review evidence](../docs/history/development-feedback.md).
