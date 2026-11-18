# M34 independent review handoff — round 3

**Closed 2026-11-18 after independent round-3 APPROVED and explicit user closure/commit authorization.**
The user authorized the original filter/comprehension scope and continued
performance investigation/correction and explicitly authorized “Close and commit M34.”
Diff base: closed M33 `7ef47797cfa20b89f60b2d9995aea4224d8ff438`.

Read [spec 034](034-lazy-filter.md), [performance handoff](034-flow-analysis-performance-handoff.md),
[history](../docs/history/milestone-34-lazy-filter.md), AGENTS/PLAN and
[validation policy](../docs/usage/development-feedback.md). Round 2 independently
resolved R1-F1/R1-F2; R2-F1 timing evidence remains to be verified for new inputs.

## Candidate identity

New evidence is `build/m34-validation/flow-facts-validation/`. Prior over-budget,
recovery, reviewer and investigator evidence remains unchanged at original paths.
The previous handoff/state is preserved in this directory. Frozen production/
build/test/fixture/license inventory is 482 paths, inputs-before.json SHA-256
`099d0867a50409fe886953ef0d1c85f1aaa29bc212f2fb87facdf28dd171048f`.
Before/after inventories must match including added/deleted input detection.
Complete candidate manifest/hash will be written after final evidence Markdown.

## New measured performance correction

SpecificationVisitor shares only pure structural continue/termination facts
across declaration visitors for one compilation unit's final flow pass. Every
semantic visitor/declaration/check and existing ordering remains. There is no
lexical pruning, TypeCache policy change, model/AST reuse across calls, source
adaptation, dependency change or concurrency/heap/deadline/coverage adjustment.

An immutable ContinueSummary holds the last encountered Continue and an
unmodifiable identity set. The original exclusions for declarations, nested for
and while statements and original nested exception handler remain. Membership of
the current non-null outer Continue replaces the original found flag; all
outer-loop state updates remain. Two identity maps cache return/throw and
return/throw/break Booleans, including false distinctly from absence. Their
original recursive bodies are text-identical after method renaming/newline
normalization; exceptions cannot publish successful entries.

SemanticPipeline creates a FlowFacts owner inside each unit's existing final
flow loop after TypeHierarchyVisitor/ControlFlowVisitor, then runs its unchanged
SpecificationVisitor/SelfReferenceVisitor declaration loop. try-with-resources
closes/clears all fact maps and root on normal/exceptional exit. Root/Unit identity
and closed-state guards reject cross-unit or closed reuse. The original
SpecificationVisitor constructor delegates to its own fresh private facts.
No static fact storage or returned-result reference to the shared owner exists.

IMPORTS records this significant adaptation of the imported Java source against
upstream 060c4faecbcf0f334565832354683b4bb1d31e2c and its original path. All headers
remain. No original Ceylon/native body or source-credit increase.

## Focused evidence and review seams

Actual production checks passed 165 fresh tests: 111 complete checker plus 54 JVM
Callable 13/GenericCallable 15/Loop 12/Stream 14, Gradle-reported 116s. New regressions
pin exact diagnostics across multiple declarations, nested continue/break,
return/throw/constants/switch, adjacent units and repeated checks. A separate
lifecycle regression proves cross-unit/closed reuse rejection and fresh default
constructor operation. All 382 previous test IDs remain; two checker IDs are added.

The provided 15-case public checker differential was rerun against retained
baseline JARs and actual compiled production typechecker classes: all success,
complete diagnostic text, locations and codes match. This is separate targeted
evidence, not a scratch overlay in the maintained suite. structural-body-proof.json
records unchanged recursive bodies. focused/ retains actual family XML; the
comparative output is diagnostic-probe/output.log.

The Astra investigation's interleaved/reversed same-JVM measurements and counts
are prototype evidence, not fresh full acceptance: 16.13%/19.99% mean wall reduction;
all 200 units/5152 declaration visitors retained; 310749 continue queries reduced to
1807 scans, termination queries reduced to 1131 computations. The production
cleanup replaces cached mutable visitors with immutable summaries and adds guards;
final full timing below is required, with no promise from prototype estimates.
Historical cause of M33-to-M34 host timing variation remains unknown.

Final review should inspect fact purity, identity membership, exclusions, false
caching, exception behavior, per-unit creation/release, default/shared constructor
lifetimes, unchanged declaration traversal and diagnostics. Recheck all accepted
M34 filter/comprehension behavior and both resolved admission fixes against spec.

## Retained original-filter implementation

Original filter remains one intact verified AST body and one erased default for
all admitted E, lowered through the same typed lazy producer path as user code.
Exact E/R/callback transport, virtual actual/retained dispatch, deferred source/
iterator/guard/yield timing, Finished-before-payload, null identity, owner and
immutable capture, nested scalar consumption and exclusions remain covered by
shared StreamCompilerTest/real CLI classes/JAR fixtures. No Category stubs,
filter intrinsic, public runtime ABI or original-source rewrite.
Source credit stays 46/27/five; 200 streams and 115 native descriptors retain
110 unchanged/five prior adaptations. Final clean/staged preservation evidence
follows with the identified candidate.

## Frozen completion — current inputs

Required clean offline command passed: **477.57949 seconds**, exit 0, UTC
2026-11-18T10:04:16.0926664Z–2026-11-18T10:12:13.7020143Z. All 27 actionable tasks
executed; **384 fresh tests** (40 CLI/ 233 JVM/ 111 checker), zero failures/errors/skips.
All 382 previous IDs remain; only the two checker regressions above are added.
Before/after all 482 paths/hashes match; no code/build/tests/fixtures changed
after freeze. Windows 11/Temurin 25.0.4.1+1-LTS/Gradle 9.2.1, unchanged worker,
heap/deadline/coverage configuration. 122.42051s below 600. The result validates
these new inputs, not by reusing older 550/668/680/681-second evidence.

All 200 streams and 115 native descriptors retain provenance/packaged equality;
110 bodies unchanged/five prior adaptations. Retained current compiler replay
produces exact 156-line stdout, empty stderr and exit 0 as java.base-only classes
and executable JAR; jdeps java.base. Generated Program.java and source-map.tsv
are byte-identical to prior round2 product. Single original filter at Java line 1948,
producer $producer26 at line 1638, maps 445/477 and Finished/payload/guard ordering remain.
See counts.json, packaged-retention.json, product-replay.json,
original-body-inspection.json and generated-artifact-comparison.json.

Full elapsed is 203.6055756s below last 681.1850656s run, 64.4217343s below closed
M33 542.0012243s with three more tests; comparisons include host variation and do
not establish the historical cause. Controlled investigator interleaving evidence
separately measures query optimization benefit. All earlier evidence is preserved.

R2-F1 has matching under-budget evidence submitted; independent final round 3
must verify optimization semantics/lifetime, all accepted M34 scope and actual
candidate/timing. No approval, closure or commit. Review-state and complete
candidate manifest/hash are supplied after final records, avoiding self-reference.


## Independent final verdict — 2026-11-18

**APPROVED**, round 3 of 3, no actionable findings. R1-F1/R1-F2 remain resolved;
R2-F1 is independently resolved by matching 477.57949-second completion. All 835
candidate paths and 482 frozen input hashes/inventories matched before review-doc
edits; 384 XML tests pass with all 382 prior IDs retained. Structural fact purity,
identity/exclusions, false caching, exception publication and per-unit release were
reviewed; a current-JAR targeted failure/lifecycle probe passed. Both retained
156-line classes/JAR executions passed and generated Java/maps match round 2.
See the [final review record](../docs/history/milestone-34-lazy-filter.md#2026-11-18-independent-review--round-3-of-3)
for full evidence. Original manifests remain preserved; four review-status Markdown
amendments are recorded separately. Phase **awaiting user closure**; no closure or
commit authorization and no production/test changes during review.


## Authorized closure — 2026-11-18

M34 is closed after user “Close and commit M34.” authorization. Approved 835-path
inventory and all 482 frozen input hashes were verified; only the four recorded
review/status Markdown amendments differed, each reconciled by exact hashes and
normalized text. Matching 477.57949-second/384-test evidence is reused without
implementation changes or redundant suite rerun. See [closure](../docs/history/milestone-34-lazy-filter.md#2026-11-18-milestone-closure).
Staging/commit include only reviewed milestone work and authorized documentation;
original manifests remain preserved. No successor scope is approved by closure.
