# M179 · Recover clean-suite headroom before extending R4

The first nightly checkpoint is a test-runtime investigation on M178, commit
`e7604c5`. Aim for a canonical clean run at or below **560 seconds** with
the existing coverage. The user approved up to three timing rounds on 2026-11-25.
The project-wide completion limit remains under 630 seconds. If the target
proves infeasible, record the measured costs and continue to M180.

## What the existing runs establish

M174 ran 669 tests in 556.43 seconds with the same clean command. Returning
to 560 seconds would recover 65.6 seconds from M178 while retaining its
five additional cases and the coverage added to existing tests.
The final M176 and M178 clean wrappers took 580.78 and 625.60 seconds.
M177 closed at 619.01 seconds. M178's corrected candidate also ran in
643.74 seconds before the successful run. At 630 seconds the CLI task
was the only test task still running in the over-budget run.

On 2026-11-25 we compared the final archived Gradle XML under
`build/m176/coordinator` and `build/m178/coordinator`. To reproduce,
group each module's `TEST-*.xml` by testcase classname and name, sum its
`time` values, and compare matching identifiers. These are elapsed case
seconds. Parallel tasks and workers overlap.

| Module | M176 cases | M178 cases | M176 case seconds | M178 case seconds |
| --- | ---: | ---: | ---: | ---: |
| CLI | 88 | 89 | 566.5 | 609.3 |
| JVM | 416 | 416 | 1257.2 | 1176.2 |
| Typechecker | 169 | 169 | 166.1 | 151.9 |

Over the longer M174–M178 interval, CLI case time grew from 541.42 to
609.3 seconds. Three new CLI cases (Character, Empty, Tuple) account for
64.21 seconds of the 67.9-second increase. The 86 existing CLI identifiers
grew by about 3.7 seconds in aggregate over that interval. The new cases
exercise required behavior, so reclaiming 65.6 seconds will likely also
require reducing a cost shared by older cases.

The serial CLI cases grew by 42.8 seconds against a 44.8-second wrapper
increase. The new Tuple case, subsequently extended for emptyOrSingleton,
accounts for 23.8 seconds. The other 88 CLI cases together account for
19.0 seconds of net growth. Across M178's over-budget run and retry, the
same candidate varied by 18.1 seconds. Measure scheduling and repeatable
work before attributing a saving to a change.

## First experiments and decision

1. Begin with the CLI task and its overlap with the JVM task. Profile the
   existing source-stream case (51.85 seconds), Tuple (23.79), Empty
   (21.73) and Character (18.68) on M178. Time the child invocations for
   source launch, building the particular runtime, independent Ceylon
   compilation, javac, execution and inspection. Count repeated equivalent
   inputs and identify which calls prove distinct contracts. The latter
   three cases deliberately build different products. Preserve their
   individual selection and rejection checks.
2. Probe the largest repeatable costs one at a time. Compare identical
   focused inputs before and after. Candidates include direct compiler
   calls for diagnostic-only checks that already have process coverage,
   reusing identical immutable fixture preparation within a fresh run,
   and correcting a measured compiler or staging slowdown. Examine JVM
   worker contention if the CLI tail grows under concurrent load. Use the
   development guide's process-tree collector if CPU accounting would
   distinguish explanations. Its no-daemon invocation is diagnostic.
3. Apply the measured change that preserves the exercised behavior.
   Retain real CLI launches, separate compilation, child JVM and loader
   isolation, defective-product rejection, output preservation, clean
   regeneration, and all prior cases. Keep the four-worker limit and
   existing fork limits and deadlines. Never add a cross-run fixture cache.
4. Freeze the candidate and time the canonical clean offline wrapper once
   through exit under the same JDK 25 setup. Record focused before/after
   measurements, task timing, wall time, all test identifiers and outcomes,
   and the cause of any residual variation. Retain failed and slow runs.
   A faster retry of unchanged inputs alone cannot demonstrate an
   improvement. Close M179 after independent review of the evidence and
   coverage. Continue to M180 if 560 seconds is missed.

[Validation commands and diagnostic collector](../docs/usage/development-feedback.md) ·
[Historical timings and host-stall investigations](../docs/history/development-feedback.md)
