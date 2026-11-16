# Consolidate the compiler test suite before M20

Closed 2026-11-16 after independent review. The final unfiltered run passed
305 tests in 523.332 seconds. The
[closure record](../docs/history/development-feedback.md#2026-11-16-performance-round-closure)
links the final evidence and review. The original plan was recorded against
`eb7e39d` after M19 closure.

Deliver one maintained Gradle suite for the current compiler and retire every historical milestone gate in the same change. A developer on the normal JDK 25 machine must be able to freshly run the whole suite offline in **less than 600 seconds**. The change covers test code, fixtures, Gradle verification and developer instructions. Language semantics, the public Ceylon library and the compiler's dependency policy remain the reference for coverage.

## 1. Identify what deserves a permanent test

Use the recorded baseline. Its 18 accepted gates took 2h 42m 41s in aggregate, including 2h 04m 57s for predecessor acceptance. The clean build, ordinary JUnit and staging alone took 13m 20s. Inspect the ordinary tests as well as the scripts. The M11 runner expands 32 exclusions over eight permutations each, and M19 exercises 74 logical rejection families across six layouts. Porting those loops to JUnit would preserve the main cost. [Gate timings](../docs/history/milestone-19-string-transport.md#complete-sequential-gate-results) · [M11 matrix](011-interface-chains-coverage.md) · [M19 coverage](019-string-transport-coverage.md)

Build a short table by **behavior family** as you work. For each family record the current contract and the test that owns it, or the reason it can be retired. Review the four modules, the [M19 gate inventory](experiments/019-string-transport/final_candidate.py), earlier standalone verification scripts and the regressions identified in milestone reviews. Group whole runners or matrices when the same reason applies. A list of every historical assertion or a fresh run of the old gates is unnecessary.

| Area | Cases to account for in the maintained suite |
| --- | --- |
| Parsing and checking | Valid syntax including unresolved imports at parse time, lexer/parser failures, located semantic errors, missing input, source identity and name resolution. Keep fast direct cases. |
| Executable language behavior | Scalars, loops, nullable text and narrowing, lazy evaluation and effects, objects, inheritance and dispatch, ordered initialization and private state, generic transport, callbacks, capture and currying. Reuse small programs with observable results and clear failure messages. |
| Original library | Exercise the real `not`, `and` and `or` bodies with text and source references. Preserve a focused proof that the selected declarations come from the original sources and a short-circuit case where running the wrong callback is observable. The [M19 caller](experiments/019-string-transport/candidate/app/run.ceylon) and its [expected output](experiments/019-string-transport/candidate.expected.txt) are a starting point. |
| Defect regressions | Preserve a minimal detector for each still-relevant compiler defect. Examples include repeated lowering of logical chains, projected callable mismatch and unchecked nullable Java values crossing an erased generic boundary. Give each rejection an independently observable cause. |
| Tool and artifact boundaries | Exercise real source launchers, status/streams/locations, explicit directory/JAR dependency inputs, a staged compiler in isolation, class-directory and executable-JAR output, and preservation of existing output after failure. Keep distinct bootstrap, processor, dependency and publication checks where those contracts live. |

Retire tests whose sole assertion is that valid Ceylon remains unimplemented. Keep a representative rejection if it protects soundness, a real diagnostic contract or a known miscompilation. Replace superseded exclusions with executed feature behavior where needed. Exercise file order, package layout, CLI and packaging once per relevant mechanism. Cross these dimensions where the interaction changes behavior or reproduces a defect. Private generated names, bytecode shapes and old calling conventions need a current reason to stay pinned.

## 2. Build the integrated suite

Use the existing module JUnit source sets and helpers. Keep individual cases selectable. Combine compatible successes into a few compilations, with expected values or ordered effects for each feature. Use the cheapest layer that observes each contract. Share immutable fixture inputs where useful and preserve invocation-local compiler state and isolated outputs. Run the real CLI and JVM for the small set of process and packaging contracts. Put maintained fixtures in ordinary test resources so the suite can run from a checkout with provisioned dependencies, regardless of earlier runs or the sibling legacy checkout.

Target this single command from the repository root. Verify task selection on the pinned Gradle wrapper. If the wiring calls for a different command, document and measure the actual one.

```powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain
```

Wire ordinary `check` to the same maintained coverage. The fresh invocation must execute all participating test tasks, including process and packaging tests. Compilation, generation and staging may be incremental. During edits use focused tests and inspect per-test timings or compiler invocation counts when a group is expensive. Keep production optimization outside this change unless a measured blocker warrants a separate design decision.

## 3. Retire the old workflow in the same change

Remove milestone-specific tasks, selectors, exclusions and shard wrappers from active verification, including `:cli:m11Acceptance`. Retire M19's final-candidate driver, the predecessor runners and migration flags, and the standalone infrastructure gates as required commands. Incorporate their distinct current contracts into the suite. Remove obsolete test-only machinery where practical. Historical experiments may remain in place for provenance with no dependency from maintained tests, build tasks or active instructions.

Update `AGENTS.md`, `PLAN.md`, `README.md` and the affected pages in `docs/usage/`, including the development-feedback, build/parser, JVM and interop guides. Search the active build and instructions for references to the retired commands. Preserve dated milestone evidence. For production build or generator changes affecting generated or distribution output, use the clean offline check as the single timed completion run.

For subsequent milestones, begin with an executable example or an observable diagnostic. Investigate a concrete uncertainty, then promote the example into its existing coverage family. During implementation run the changed cases. At completion run the integrated suite once. Independent review can probe a specific uncovered risk and reuse the full result for identical inputs. New milestones update this workflow without adding predecessor gates.

## 4. Demonstrate completion

1. Inspect Gradle's task graph and fresh test reports to confirm the suite includes each maintained family, including the real launch and packaging cases. Check that a failed assertion reaches the command's exit status and that retired cases have been removed deliberately. Filtered, skipped or cached tests give no fresh coverage.
2. With dependencies provisioned on the normal development machine, time the complete unfiltered command from wrapper invocation to exit. Use JDK 25, the normal developer settings, one suite at a time, fresh case outputs and incremental build prerequisites. Include staging work the command needs, child processes and reporting. A PowerShell stopwatch around the command suffices. Capture the exit code. A passing result must finish in **less than 600 seconds**.
3. If the run is slow, inspect the expensive cases, consolidate repeated work and measure the revised candidate. If the budget proves infeasible with necessary coverage, identify the smallest measured blocker and leave the plan open. A filtered fast run or a second required off-budget suite cannot close it.
4. Append the command, environment, wall time, exit status, test totals, report locations and concise coverage/retirement table to the [development feedback record](../docs/history/development-feedback.md). Link the result from `PLAN.md`. Completion requires both a green timed run and removal of all historical gates from the required workflow.
