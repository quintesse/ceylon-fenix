# Status

Updated: 2026-12-04 · Branch: `transformer-backend` (from `d774f553`)

## Current goal

**Task 6:** grow the corpus pass rate, starting with `structure` (248 failing
cases), then `expression` (163) and `statement` (81). Task 5 review approved.
Task 6 in progress: interface headers fixed; next discarded expressions and flow rules.
Full suite: 765 pass / 73 fail; all seven added tests pass.
The CLI and `CeylonJvmCompiler` stay on the existing backend until Task 7.

## Numbers

| Measure | Value |
| --- | --- |
| Java tree factories covered | 46 / 46 direct factories, plus Import, Continue and four visitor-only factories |
| Named Symtab type expressions | 145 |
| Imported compiler files | 133 Java files: 92 codegen (79 top-level + 13 recovery), 41 supporting helpers |
| Codegen files vs. original | 46 adapted, 44 byte-identical, 2 deleted fork wrappers; unchanged in Task 5 |
| Supporting files vs. original | 9 adapted/extracted, 32 byte-identical; 4 Fenix-owned adapters |
| Deferred entries | D1–D4 in [javac-surface.md](docs/design/javac-surface.md) |
| Task 4 focused tests | 14 pass / 0 fail |
| Full suite after Task 4 | 831 tests: 758 pass / 73 fail |
| Full suite after Task 5 | 838 tests: 765 pass / 73 fail in 8m 11s; baseline failure count unchanged |
| Copied legacy corpus | 2,164 Ceylon inputs, 1,600 Java references, 116 Java fixtures |
| Legacy corpus (excluding Task 4) | 2,046 cases: 613 compiled, 38 ran, 631 passed expectations |
| All corpus task cases | 2,050 cases: 617 compiled, 42 ran, 635 passed / 1,415 failed |
| `ceylon.language` files compiled by Fenix | 0; pinned 1.3.4 runtime JARs remain |

## Legacy corpus by folder

| Folder | Cases | Compiled | Ran | Passed |
| --- | ---: | ---: | ---: | ---: |
| annotations | 68 | 11 | 0 | 11 |
| expression | 281 | 118 | 6 | 118 |
| interop | 149 | 0 | 0 | 0 |
| issues | 813 | 214 | 24 | 226 |
| metamodel | 25 | 2 | 0 | 3 |
| metamodelDefaultModule | 1 | 0 | 0 | 0 |
| misc | 11 | 4 | 0 | 4 |
| nativecode | 72 | 1 | 0 | 5 |
| quoting | 32 | 0 | 0 | 0 |
| reporting | 6 | 5 | 0 | 5 |
| statement | 196 | 115 | 3 | 115 |
| structure | 392 | 143 | 5 | 144 |
| task4 | 4 | 4 | 4 | 4 |
| **Total** | 2050 | 617 | 42 | 635 |

Passes include 573 compile cases, 40 run cases and 22 expected-error-line cases.
The denominator includes 101 explicitly marked input-only compile probes and four
Task 4 programs. `Ran` includes completed failing processes. All 2,050 cases
produced results; every compiled comparison case retained its generated Java.

Corpus measurement: **11m 13.164s** (673,164 ms), four workers; complete Gradle
invocation **11m 22s**. No case timeouts or worker deaths. Initial four-case
profile: 9.120s elapsed, 5.804s language bootstrap (66% of summed case durations).
Fresh models per compilation; parallel JVMs avoid sharing mutated language graphs.

Use `.\gradlew.bat :jvm:corpus --offline`; it is separate from `test`.
The normal suite runs the four `must-pass.txt` compile/run programs and runner
checks. Per-case TSV, raw diagnostics, generated Java and top-20 examples are in
`jvm/build/corpus/`; manifest/exclusions/commands are in the corpus README.

## Top 10 first failure causes

| Cause | Cases |
| --- | ---: |
| `javac error: compiler.err.intf.expected.here` | 207 |
| `javac error: compiler.err.not.stmt` | 173 |
| `typechecker error: package not found in imported modules: <name> (package must be present in supplied sources or explicitly supplied supported Java dependencies)` | 170 |
| `typechecker error: Source/binary package conflict: <name> in <source>` | 128 |
| `javac error: compiler.err.expected` | 95 |
| `typechecker error: Module and package descriptors are not supported in source batches` | 94 |
| `javac error: compiler.err.prob.found.req` | 88 |
| `javac error: compiler.err.var.might.already.be.assigned` | 60 |
| `typechecker error: User native declarations are not supported` | 53 |
| `Fenix: D2` | 50 |

Further deferred groups: D4 48, D3 37; D1 0. No codegen failures were fixed.
The runner catches `Throwable`, kills timed-out workers and descendants, and
continues after abrupt worker death; fault tests also verify the following
valid program still compiles and runs. Legacy reflection/repository harness
expectations remain explicit failures after successful compilation; warning-only
legacy checks currently measure compilation. See the corpus manifest notes.

Full suite (`.\gradlew.bat test --offline`): nonzero for 73 failures, matching
the baseline count: typechecker 174/0 (up-to-date), JVM 470/49, CLI 121/24.
All four manifest must-pass programs and three runner checks pass.

## What works today

`TransformerJvmCompiler` runs checked models, legacy preparation passes,
transformers, LetExpr lowering, printing, stock javac and publication. Ordinary
mains run against the three pinned runtime JARs. Java type headers use the
Task 4 generic java.base projection; Java members, full dependency models and
metamodel initialization remain later work. The old backend and public language
API/sources are unchanged.

## Open decisions

None.

## Recent

- 2026-12-04: Full corpus verified after helper @Ignore/annotation-suppression fix; no original or must-pass regressions; expanded guard list, full suite pending.

- 2026-12-04: Super-as-value printer normalization preserves legacy instance identity and super dispatch; statement corpus and printer tests green; full verification next.

- 2026-12-04: Legacy package keyword quoting applied consistently to Java units/binary names/entry points; quoting corpus and six transformer tests green.

- 2026-12-04: Unchecked exception boundaries preserve throwable identity and constructor delegation; statement rerun and three flow tests green.

- 2026-12-04: Source language boxing metadata prepared with legacy rules; expression rerun and five transformer compile/run tests green.

- 2026-12-04: Initializer recovery fields normalized; structure rerun has no regressions, new passes protected; compile/run flow test green.

- 2026-12-04: Discarded-expression normalization: structure/expression reruns green with recovered cases added to must-pass; printer and flow tests pass.

- 2026-12-04: Task 6 interface printer fix: 156 newly passing corpus cases, no regressions; full corpus 791/2,050; printer tests green.

- 2026-12-04: Task 5 measured 2,050 cases (617 compiled / 42 ran / 635 passed) in 11m 13.164s; isolated opt-in corpus task and four normal must-pass programs; full 765/73 in 8m 11s (baseline failure count); next Task 6.
- 2026-12-04: Task 4/Phase 1 completed and review approved: focused 14/0, full 758/73 in 7m 31s.
