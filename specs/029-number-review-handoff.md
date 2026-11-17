# M29 independent review round 2 handoff

User approved [spec 029](029-number.md) on 2026-11-17 and authorized implementation
and three review/fix rounds. [Round 1 required two P2 fixes](../docs/history/milestone-29-number.md#2026-11-17-independent-review-round-1).
Independent [round 2 approved both fixes](../docs/history/milestone-29-number.md#2026-11-17-independent-review-round-2).
Phase: **closed 2026-11-17**, after explicit user authorization to close and commit.
[Closure and exact candidate verification](../docs/history/milestone-29-number.md#2026-11-17-milestone-closure).

## Exact candidate

Uncommitted against closed M28 `e694acb4ef5cf8a809386a303e07774c26be21ec`.
`build/m29-validation/round2/inputs-before.json` and `inputs-after.json` match:
635 implementation/build/test/fixture inputs, SHA-256
`9c61ed55aae9cf88b4779e30b7b793ffbf562a2840d118e4b5cbc27bf310290e`.
`candidate-files.json` inventories all tracked/nonignored paths and documentation;
`candidate.patch` is the tracked diff. Check every hash/path and additions/deletions.
Regenerate with `build/m29-round2-manifest.py freeze|after|all`.

Mandatory clean command passed **479.8253209s, exit 0**, all 26 actionable tasks
executed; **345 tests fresh: 39 CLI/199 JVM/107 checker**, zero failures/errors/
skips, no baseline test IDs added/removed. Margin 120.1746791s. All 200 original
resource streams match baseline and fresh JAR, with zero source/native/API
adaptations. Evidence under the same round2 directory includes completion/log,
module XML, counts, IDs/delta, resource pins, input delta and worker observations.
No code/build/fixture edits followed this freeze. Reuse this full matching evidence
and probe concrete uncovered risks.

## Fixes to verify

1. `ScalarLowering.select` now requires exactly one checked BooleanCondition for
   the Comparison-result path. The existing rejection batch has an unused valid
   exists-to-Comparison declaration, independently checks its located unsupported
   diagnostic and absent destination. The existing positive fixture now checks
   all three nested Boolean results plus retained scalar/text exists controls.
2. `equalityRefinement` now uses the existing exact original Comparable witness
   proof through Number while preserving Object.equals identity and its actual/
   shared, nongeneric, Boolean result, one required Object parameter restrictions.
   NonReflexive in `programs/number/extra.ceylon` prints `equals 1` exactly once
   when original smallest is applied to x/y, returns y by identity and skips its
   comparison marker. It is compiled and executed in the existing Numeric batch.

Only four implementation inputs changed since round1: ScalarLowering,
GenericReferenceCompilerTest, extra.ceylon and its expected output. No additions/
deletions, extra bootstrap calls, build changes or removed prior assertions.
Both focused families passed after each sequential fix, then the full clean gate.

## Preserved context

Round1's accepted 485.9156525s/345-test evidence remains at `build/m29-validation/`.
The reviewer matched all 787 paths and 635 inputs and reverified all 200 originals.
Its documentation-only post-verdict inventory remains
`review1/post-verdict-files.json`, SHA-256
`23327d7ae5bf77603b42795405502506110029c17416c10f7a5601a6bad1845e`.
Review1 scratch repros remain in `review1/`. Earlier interrupted/over-budget
attempts and the measured coverage-preserving consolidation are recorded in the
[history](../docs/history/milestone-29-number.md), unchanged as historical evidence.

The original Number body/selection/self/parent/dispatch/let/exception/source-map,
renamed-source, real CLI/classes/JAR and preservation coverage remains intact.
Native Number witnesses, general unions/casts/let/F-bounds, downstream protocols,
new runtime/dependency discovery and public library API changes remain excluded.
