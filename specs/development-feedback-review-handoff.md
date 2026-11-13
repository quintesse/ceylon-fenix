# Development feedback pilot review handoff

Scope: validation guidance and the repetitive M11 negative harness only. No
compiler/library semantics, bootstrap sharing, dependency policy or M16 change.
Implementation is in the existing checkout; no commit or new worktree was made.

Changed implementation paths:

- `cli/src/test/java/org/eclipse/ceylon/fenix/jvm/M11AcceptanceTest.java` and
  `cli/src/test/resources/m11-negative-cases.txt`: 280 named cases, exact old
  declaration/use/file/order variants; independent files/models/output for every
  invocation. The direct frontend probe runs once per physical fixture (order0),
  as before; no mutable results are shared across cases.
- `cli/build.gradle`: explicit sequential `m11Acceptance` Test task and regex
  selector. Ordinary `test`/`check` excludes only this new tag, preserving every
  previously existing JUnit test. The JVM package inside CLI test sources gives
  access to the existing package-private fail-fast seams without production APIs.
- `specs/experiments/011-interface-chains/acceptance.py`: complete two-phase
  current gate; requires 280 distinct passing/unskipped XML cases before the
  external phase. A partial or zero-match selection cannot become a passing
  complete gate. Monotonic phase timings and input hashes are saved.
- `production.py`: retained external mode, three true subprocess negative
  boundaries, per-process elapsed time and mode-specific summary. Its full
  default remains the legacy comparison mode. Canonical/physical/exception/
  isolation assertions are retained. Preimplementation `run.py`/probes unchanged.
- `AGENTS.md`, `PLAN.md`, `README.md`, the experiment README and
  `docs/usage/development-feedback.md`: adopted incremental/checkpoint/final/review
  tiers and exact commands. Investigation findings remain historical; later
  migration and bootstrap profiling remain proposals.

Audit [the complete assertion ledger](011-interface-chains-coverage.md), including
the existing nine-binary directory/JAR collision inventory, dependency mutation
and racing publication in `InterfaceChainCompilerTest`. All unique launcher,
corrupt/missing-input and processor/runtime/distribution checks remain in their
existing suites. The new matrix uses actual compiler and `CompileCommand.run`
invocations; it does not stub diagnostics or merge unrelated rejection inputs.

Reproduce the complete pilot with the command in the
[validation guide](../docs/usage/development-feedback.md). Filtered runs are
focused feedback only. Review should freshly exercise changed-area cases,
canonical external execution and independent probes; broaden for findings.
Do not run every historical M1–M15 runner solely for this harness change.
The validation guide explicitly lists the still-active M6–M15 production and
earlier JVM/Java-interop infrastructure commands. Only M11 changes entry point;
M9/M10/M12 and other non-migrated gates remain required whenever the accepted
milestone/handoff calls for them. Adopted tiers supersede recommendation-only
language without changing the historical investigation/evidence.

Validation and the controlled old/new comparison are appended to
[the dated evidence](../docs/history/development-feedback.md). The baseline
process loaded the HEAD `975ae32` production script before harness edits; its
saved git blob and provenance are in the baseline evidence directory. Compare
identical staged compiler JAR and canonical fixture hashes; the new negative
resource was also checked against all 172 old declaration/use source units.

Limits: old and new suites run sequentially on the same host/workspace volume,
with fresh outputs/homes/processes as applicable and uncontrolled warm OS/JIT
caches. No OS-level filesystem/network denial or universal timing guarantee is
claimed. Broader external-matrix migration and infrastructure consolidation are
not implemented. Independent review is the next step, not an implementor claim.

Ordinary final validation passed: 280 fresh tests, zero failures/errors/skips,
11m31s; XML preserved under `build/feedback-final-junit-results/`. After that
snapshot, only the excluded new matrix's file-writing setup changed to use
platform newlines, matching old Python bytes. It passed another fresh focused
case and byte parity for all 312 physical source files (172 declaration/use and
140 valid entries). This did not invalidate the unchanged ordinary gate.
The first complete aggregate uses the final matrix source/setup; see the dated
record for its final results and the honest old/new timing comparison.

Review clarified the clean-build trigger: production build/generator changes
affecting generated/compiler/distribution outputs still require clean offline
regeneration. This pilot's `cli/build.gradle` delta changes test task registration/
filtering only, verified by focused task execution and the affected acceptance;
it does not invalidate parser generation or compiler/distribution outputs.
This wording clarification is documentation-only and does not require code-gate
repetition.

Complete final aggregate passed: **280 fresh passing/unskipped cases + 66 retained
external tools**, **682.891s** total (610.363s matrix, 72.519s external). Old
baseline: 345 tools/280 API batches, 724.795s. Observed gain is only 5.8%, while
external tool starts fell 80.9% (Gradle coordination/worker excluded from that
count). The single sample and differing interval instrumentation are explicitly
qualified in history. Final evidence:
`build/feedback-m11/20261113-204522-484c8d48/` and
`build/acceptance-interface-chains/20261113-205532-fc783bfb/`.
All final manifest inputs remain unchanged; five compiler JAR/four canonical
source hashes match baseline and all generated fixture bytes match as above.
No broad rerun is needed absent a finding or code/input change. Timings show the
pilot achieves discovery/selectability/process reduction, with only a modest
elapsed improvement; broader sharding/profiling remains future work.

Independent Astra Medium review is complete with no actionable defects. Six
fresh selected matrix cases, XML/phase-failure guards and four isolated canonical
classes/JAR executions passed. Full ordinary/aggregate evidence was inspected,
not repeated. See the appended independent-review record in
`docs/history/development-feedback.md` for commands, evidence and limitations.
