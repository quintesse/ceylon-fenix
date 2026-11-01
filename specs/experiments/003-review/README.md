# Independent Milestone 3 review and test-time investigation

Review date: 2026-10-30. Environment: Windows, explicit Temurin `25.0.4.1+1-LTS`, Gradle 9.2.1, provisioned offline dependencies. All commands run from Fenix. Production sources, test sources and build configuration were left unchanged during this review. New probes live here and compile only into ignored build output.

The measurements/proposals below are the preserved pre-follow-up record. The subsequent bounded compiler/test performance implementation and revised acceptance strategy are recorded in PLAN section 3.9. **The follow-up independent review is now in [PLAN section 3.10](../../../docs/history/milestone-03-jvm-execution.md#310-independent-performance-review-2026-10-30): all 84 tests pass in 90.51 s, but workspace execution probes expose intermittent final-directory publication failures.** The historical milestone closure below must not be read as an unconditional clean review of the current follow-up. Section 3.11 proposes the bounded reliability fix before Java interoperation.

`PublicationProbe.java` is a new JDK-only reproducer for that finding. Run it with JDK 25 source launch and an explicit output parent (for example `java specs/experiments/003-review/PublicationProbe.java build/performance-review`). It creates fresh directories and reports 30 plain versus 30 javac-then-move trials, including initial access-denied failures and delayed recovery. It does not use Fenix classes or change production behavior. Exit 0 means the experiment completed, not zero initial failures; inspect the counters. The observed failures and their recovery do not identify the lock owner.

## Acceptance conclusion

Publication follow-up (2026-10-31): [PLAN section 3.12](../../../docs/history/milestone-03-jvm-execution.md#312-bounded-output-publication-reliability-implementation-2026-10-31) records the bounded final-move retry implementation. Its validation passed 94 tests and all twelve independent fixtures in the runner's normal workspace location (`build/review-003/run-20261031-084633-2b5580b6/`, runner exit 0, 56.793 s). Implementation is complete with independent review pending. The preceding publication failures and measurements below remain historical evidence; the raw JDK `PublicationProbe.java` is unchanged and was not rerun as an acceptance test. The lock owner remains unknown, and persistent denial still produces an I/O failure.

No blocking finding within the specified scalar application boundary. Milestone 3 is closed after this review, including the subsequent user-requested readable literals and Java `+` concatenation changes. This is not a claim of complete Ceylon support, a stable binary ABI, binary loading, other-platform behavior, compiler-thread safety or OS-enforced network isolation.

Executed checks:

- Clean offline regeneration, compilation and full suite: **81 tests, zero failures/errors/skips**, all 24 actionable Gradle tasks executed. The additional test since the historical 80-test baseline is the readable literal round trip.
- Reviewed original-syntax admission, typed/model-identity admission, numeric range/sign rules, operator lowering, String value semantics, concatenation/escaping/size fallback, evaluation order, flow barriers, compiler classpath/sourcepath/processor isolation, output publication and source-map/failure behavior against spec 003.
- The full suite exercised actual copied-distribution source launchers, corrupt bootstrap, an unrelated annotation processor, output races, standard JAR packaging, JDK-only execution and jdeps. These were executed in the review's clean run, not inferred from historical reports.
- **12 additional review fixtures passed**, including nine independently compiled/run programs: argument evaluation order, while-condition reevaluation, else-if returns, discarded scalar call results in a void function, Boolean singleton types, signed hexadecimal/binary arithmetic, empty/adjacent interpolation, short circuiting, and aliased/shadowed print. Three rejection fixtures verified unsupported unused syntax, an unsupported import and unknown names with no published output.
- All 200 embedded bootstrap resources compared byte-for-byte with the legacy sources: zero mismatches. Production backend/CLI inspection found no sibling path, CMR repository manager, JBoss, forked javac or network API dependency. The legacy checkout was not written.
- A second run executed all three test tasks in parallel **in separate Gradle worker JVMs**: all 81 tests again passed with zero failures/errors/skips. This tests process isolation, not concurrent API calls sharing one process.

Review probes are not additions to the 81-test production suite. No production fix was necessary for acceptance.

## Why the suite takes over four minutes

The fresh clean run took **258.6 seconds (4m18s)**, reproducing the reported scale. Its Gradle task profile was:

| Task/category | Elapsed |
| --- | ---: |
| `:cli:test` | 131.08 s |
| `:jvm:test` | 97.12 s |
| `:typechecker:test` | 15.21 s |
| All remaining build work/overhead | approximately 15.2 s |

The three test tasks ran sequentially by default. ANTLR parser generation took **1.18 s**. Dependency resolution, regeneration and Gradle startup are not the principal explanation.

The XML suite timings give more detail (they exclude some task setup/teardown):

| Suite | Tests | Seconds |
| --- | ---: | ---: |
| Compiler CLI | 6 | 41.308 |
| Parser CLI | 8 | 12.967 |
| Typechecker CLI | 11 | 75.901 |
| Report helpers | 3 | 0.018 |
| JVM API/execution | 15 | 96.498 |
| Parser API | 27 | 0.219 |
| Bootstrap | 2 | 2.320 |
| Naming helpers | 1 | 0.001 |
| Typechecker API | 8 | 11.998 |

The test count hides repeated invocations inside each test. `allExcludedFamiliesFailEvenUnused` contains **47 different compiler invocations** and alone took **50.85 s**. Compiler CLI source/entry failures took **28.62 s** for nine fresh source-launch processes. Typechecker report/error matrices similarly launch and check many separate fixtures.

### Bootstrap dominates a trivial semantic check

`TimingProbe` uses the existing package-private invocation-local checker seam to time the real `LanguageBootstrap.load()` call inside a normal successful check. It does not replace the bootstrap or share any model. Initial observed measurements:

| Operation | Observed time |
| --- | ---: |
| First hello semantic check in a fresh probe JVM | 2371 ms total; 2226 ms bootstrap |
| Later warmed hello checks | 1145–1233 ms total; all but approximately 0.3–0.4 ms in bootstrap |
| Parse-only hello, mean of 100 warmed calls | 0.006 ms |
| Compile a source already rejected by original syntax (`class Box`) | 1193–1260 ms |
| Successful hello compile in the warmed process | 1302–1565 ms |
| Standalone javac over equivalent tiny Java, warmed | 57–81 ms |

For this trivial warmed input, **over 99.9% of semantic-check wall time is bootstrap work**. This includes parsing, model construction and all semantic/flow phases for 200 library files. It is a deliberate correctness/isolation choice in spec 002, not 200 user input files or a slow parser for the tiny program.

A separate read/decode-only probe over the same manifest and 200 resource streams measured approximately **21–29 ms once warm across two runs** (about 61–62 ms on the first iteration). It reads roughly 758,000 UTF-16 code units. Caching immutable resource text alone would address only a small fraction of the approximately 1.2 s bootstrap. This probe measures reads/UTF-8 decoding without parsing/analysis and is not a complete alternative bootstrap implementation.

`CeylonJvmCompiler.compile()` currently calculates original-syntax errors and **still calls `CeylonTypechecker.check()` before returning them**. The latter rebuilds the bootstrap unless its own narrower semantic preflight rejects the input. The original-syntax gate already rejects **36 of the 47** exclusion fixtures; running that gate over all 47 took about 126 ms in a fresh probe JVM. Several of these also fail the checker's preflight, so multiplying 36 by the full bootstrap cost would overstate savings. An early-return implementation has not been made or benchmarked.

### Source launching adds a smaller, repeated cost

Three fresh-process trials per path, with identical compiler JARs and the same TypecheckCommand implementation:

| Path | Observed range |
| --- | ---: |
| Source-launch `typecheck.java --help` | 413–433 ms |
| Precompiled adapter calling TypecheckCommand, `--help` | 92–96 ms |
| Source-launch semantic hello check | 2785–2819 ms |
| Precompiled adapter semantic hello check | 2481–2564 ms |

Source-file compilation adds about 0.3 s per launch here. Fresh JVM/bootstrap work is substantially larger. Replacing source launch with another fresh JVM alone would not solve the four-minute suite. Repeating checks within one process reduces cold costs, but still reconstructs the mutable bootstrap every time.

These are local wall-clock observations, not a universal benchmark or guaranteed speedup. Reruns vary with JIT, GC, OS caches and scheduling. No claim about antivirus or network latency is made; neither was established as a cause.

## Immediate measured improvement

Run independent project test tasks in parallel, with one default fork per project:

```powershell
$env:JAVA_HOME='C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
.\gradlew.bat :cli:test --rerun :jvm:test --rerun :typechecker:test --rerun `
  --parallel --max-workers=3 --offline --console=plain --profile
```

Observed **130.6 seconds (2m10s)**, all 81 tests passed. The three test tasks executed; 17 compilation/staging prerequisites were up to date. Thus compare it with approximately **243 seconds of serial test tasks**, not as a clean-build-to-clean-build benchmark. This is roughly a **46% reduction in test wall time**, with the same tests and no source/build change. CPU/memory constraints on another machine may change the benefit. Do not enable JUnit thread-level concurrency or share a bootstrap model based on this result.

For ordinary development, omit `clean` unless verifying regeneration. An unchanged Gradle check may skip up-to-date tests; that is incremental correctness behavior, not evidence that rerunning them became fast. The command above explicitly reruns all three test tasks and therefore does measure execution.

## Recommended follow-up work, in order

1. **Return early on original-syntax rejection.** Factor/reuse source-batch identity validation so null/invalid/duplicate input still raises the specified API errors before returning diagnostics. Preserve ordinary lexer/parser diagnostics in multi-file invalid batches and decide the documented precedence of syntax-admission errors versus later semantic errors. Avoid creating the language bootstrap for a request already known to be outside the executable subset. Preserve corruption/internal-failure tests on otherwise admitted input. This is a narrow compiler optimization; do not invent a second semantic analyzer.
2. **Match test depth to the behavior under test.** Keep every fixture/assertion, but exercise pure syntax-admission cases directly at that boundary. Test literal/escaping/emitter cases at their pure helpers where appropriate, retaining meaningful full compilation regressions. In CLI option/report matrices, use compiled `Command.run`/report APIs in-process for combinations whose behavior is already isolated there. Keep actual source-launch coverage for all three scripts, copied distributions, stdout/stderr and exit categories, source-root mapping, damaged resources and processor isolation. Update acceptance descriptions transparently if the test strategy changes; do not remove coverage, disable tests or quietly replace all integration tests with mocks.
3. **Keep separate-process project parallelism as an available runner option.** It already helps and does not alter compiler ownership guarantees. There is no evidence yet for safe in-process parallel semantic calls.
4. **Design a faster bootstrap as separate work if needed.** Retain fresh per-invocation models and prove equivalent declarations/diagnostics. Options such as an immutable validated bootstrap representation with fresh graph instantiation need an explicit design and benchmarks. A cached mutable `LanguageBootstrap.Model`/AST would violate spec 002 and risk cross-compilation state leakage; do not introduce it as a quick test optimization. Merely caching source strings is unlikely to be the large win given the read-only measurement above.

Only the parallel runner change was measured as a speedup. Early rejection/test restructuring/bootstrap redesign remain proposals; no optimized timings or revised coverage claims are implied.

## Reproduce review probes

With the current five-JAR compiler distribution staged, run:

```powershell
pwsh -NoProfile -File specs/experiments/003-review/run.ps1 `
  -JdkHome 'C:\Users\tako\.jbang\cache\jdks\25.0.4.1+1-temurin-jbang'
```

The runner compiles the three Java probes with public JDK tools, creates a fresh directory under `build/review-003/`, and records timings, the 12 assertions, original-syntax fixture counts and launcher measurements. `TimingProbe`/`GateProbe` use package-private integration seams solely from the review classpath. They do not modify production code. `GateProbe` uses javac's public parse tree to extract the actual exclusion list rather than maintaining another manually copied list.

The clean baseline command was:

```powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain --profile
```

Baseline/parallel logs, elapsed time files and a saved copy of baseline XML reports are in `build/review-003/`. Gradle HTML profiles are in `build/reports/profile/` (baseline `profile-2026-10-30-17-27-56.html`, parallel `profile-2026-10-30-17-36-10.html`). Generated evidence is disposable; the commands/probes and this report are the maintained record.

The final all-in-one runner exited 0, retaining evidence in `build/review-003/run-20261030-164028-2ce89772/`. It confirmed all twelve assertions, the 47/36 fixture counts and the bootstrap/launcher timing pattern. Its launcher check trials were 2.81–2.84 s for source launch and 2.47–2.52 s for the precompiled adapter, consistent with the initial table.

The first build attempt was denied access to Gradle's existing wrapper lock under sandboxing; the successful builds used approved access to that cache. The first all-in-one probe runner exposed a PowerShell scalar/array splatting bug in its launcher timing loop; explicit string arrays corrected the runner. Neither was a production compiler/test failure. No Git initialization, publication or other-chat messaging occurred.
