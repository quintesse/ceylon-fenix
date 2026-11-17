# M28 independent review handoff

The user explicitly approved the complete [Numeric scope](028-numeric-hierarchy.md)
on 2026-11-17, including original plus/times clients, and requested implementation,
validation and independent review using milestone-workflow defaults. Baseline:
closed M27 `3ba7cebb3e933a0c07572d1a252ced7bad166fa2`. Implementation is complete;
completion validation passed 345 fresh tests in 594.3109416 seconds, exit 0. Independent round 2 APPROVED with no outstanding findings. The user explicitly authorized close and commit on 2026-11-17; M28 is closed. See the [closure verification](../docs/history/milestone-28-source-addition.md#2026-11-17-milestone-closure).

## Candidate identity

Frozen code/build/test/fixtures: `build/m28-validation/round2/retry1/inputs-before.json`,
631 inputs, SHA-256 `b451e6126be8a3631656846027dfba5a5e3e217879c4cce3298496f62143c714`.
The after inventory must match. `build/m28-round2-retry1-manifest.py` inventories every tracked
and nonignored untracked file with additions/deletions against M27. The final
`candidate-files.json` includes Markdown evidence/status edits after freeze.

## Implementation and review focus

- `VerifiedNumericUnit` verifies four whole byte-pinned resources, fresh package,
  interface, invariant reciprocal self-case/bound and exact parent identities,
  genuine member signatures, default AST and metadata owner identities.
  `VerifiedLanguageFunction` adds independent whole-resource plus/times pins,
  signature/bound/parameter identities and original SumOp/ProductOp bodies.
- Bootstrap/result wiring creates invocation-owned capabilities on fresh and
  prepared routes; public detached constructors retain no trusted Numeric units.
- `ScalarLowering` structurally admits bounded renamed invariant self protocols:
  a root self-input/result method, one inverse parent with a formal self getter
  and one self-input/result default, and two disjoint parents with a quotient
  formal. Inventory is independent of declaration order. Parent substitutions
  remain exact and duplicate-ancestor/conflict guards remain active.
- Concrete nongeneric witnesses are proven through typed transitive supertypes.
  Existing erased parameter slots, checked local/result recovery and Java
  covariant bridges handle ordinary calls, getters and closed bound references.
  Comparable's established contravariant protocol path remains separate.
- Operators bind only to verified original protocol identities. Binary minus
  invokes the actual receiver slot; inherited minus lowers its original body,
  with the right negated getter before the left plus call. Unary positive
  evaluates once and returns the same checked self value. Existing sequencing
  preserves evaluation order and abrupt completion; scalar arithmetic is retained.
- Selected original owners follow actual parent closure. Method/satisfaction
  uses do not select homonymous top-level functions, and metadata remains inert.
  One original generic body serves multiple closed source types. Open owner
  operations are admitted only under the verified self edge; unsupported native,
  open, projected and parameterized witnesses reject before Java emission.

Inspect transitive exact substitutions before erased adaptation, the bounded
role classifier and ancestor conflict checks, owner selection versus metadata,
and source-map identity when user/original display paths collide.

## Acceptance evidence map

- `OriginalAndOrTest`: direct/prepared fresh declaration identities, distinct
  top-level plus/times and member ownership, original AST/line checks, detached
  capabilities, every resource pin including unused/missing/changed/swapped bytes.
- `GenericReferenceCompilerTest.completeOriginalNumericBodiesAndExactReferencesExecute`:
  the complete 21-line spec trace, all five named slots through ancestor views,
  an exact typed ancestor-bound minus with once-only receiver capture, unary-plus
  identity, inherited/default override dispatch, Summable-only and multiplication-
  only controls, original explicit/inferred/reference clients across source types,
  renamed generic functions, one body per owner and scalar regressions.
- `renamedSelfHierarchyIsIndependentOfSourceOrder`: two input orders, inherited
  ordinary named-call default and identity result/getter; zero original owner
  selection for renamed user interfaces.
- `numericOwnersSelectOnlyActualParentClosure`: unused named/aliased imports of
  each of six owners select exactly its actual original parents; no top-level
  function is selected by a protocol alone.
- `arithmeticRejectionsRemainLocatedAndPrecedeEmission`: independently attributed
  checked-native/open/parameterized/projected/unsupported-hierarchy failures in
  unused declarations, plus independently attributed frontend missing formal,
  mixed operand, foreign self, lookalike and stronger Numeric-bound errors.
- `numericAbruptCompletionPreservesOriginalAndCollidingUserOrigins`: five independent
  runtime failures share one checked/compiled batch and JDK-only classloader;
  exact output prefixes prove skipped right/member work. Original Invertible43,
  plus17 and times17 have throwing stack-map frames, distinct from user/caller
  origins even with a colliding Invertible source path.
- Existing real isolated CLI Comparable case appends the complete 21-line Numeric
  trace and launches classes and executable JAR with exact stdout/empty stderr,
  java.base-only dependencies, original source maps, native client rejections,
  no fresh failed publication and unchanged existing destination bytes.
  Established bootstrap exit3 and other status/stream checks remain active.

## Preservation and boundaries

No original `.ceylon`, library public API, native implementation, dependency,
build or runtime library adaptation. The six units were already bundled; their
whole exact resources now execute. Target: all 200 source streams unchanged,
23 original bodies in 16 complete unchanged files and three intact selected-owner
files. Native Integer/Float/String witnesses, Number/Integral/Exponentiable,
arbitrary F-bounds, overlapping diamonds and runtime module discovery remain
outside scope. The private erased convention is a compiler representation only.

Before freeze, the complete affected family passed 25 JVM + 3 typechecker tests
in 1m24s; final typed ancestor-bound reference and real CLI case passed in 21s.
The single clean offline completion passed in 594.3109416 seconds (all 26 tasks
executed): CLI 39 + JVM 199 + typechecker 107, zero failures/errors/skips.
Before/after frozen inventories match. All 200 original streams match baseline
and the fresh JAR, zero adaptations; copied Fenix with no legacy sibling also
compiled and ran exact class/JAR output with empty stderr and only java.base.
The final full inventory has 779 paths, nine additions and zero deletions.
Completion command, environment, counts/delta and preservation/isolation results
are recorded in [the M28 record](../docs/history/milestone-28-source-addition.md#2026-11-17-completion-and-review-candidate) and [feedback](../docs/history/development-feedback.md#2026-11-17-m28-complete-numeric-hierarchy). Reuse
matching full completion evidence, probe specific uncovered risks and run one
suite at a time. Do not change production/build/test/fixture inputs during review.


## Current review round 2 of 3

Round 1 returned CHANGES REQUIRED for an additional enumerated case bound on a
renamed interface's self TypeParameter. The fix adds the missing nonempty
parameter-case-list rejection in numericRole, preserving interface `of T`.
The reviewer source is now an independently attributed unused negative in
arithmeticRejectionsRemainLocatedAndPrecedeEmission. Its real source launcher
also returns exit 1, empty stdout, error at line 1:1 and absent destination
(`build/m28-validation/round2/extra-case-probe.json`). Existing projected/bound
negatives and ordinary renamed/original positive controls remain.

Only two frozen files differ from round 1; see
`build/m28-validation/round2/round1-input-delta.json`. Focused correction checks
passed three tests in 15 seconds. The first corrected clean attempt passed
345 tests but took 609.3614005 seconds and was not accepted as completion.
Bounded XML/host diagnosis and an unaffected-family control preceded one
coordinator-authorized identical retry; no inputs, coverage or limits changed.
The retry passed all 345 tests freshly in 594.3109416 seconds, all 26 tasks,
exit 0, leaving 5.6890584 seconds below the limit. Both attempts are retained;
the historical cause of broad JVM slowdown is not claimed as proven.

The matching under-budget completion, full XML/counts/IDs, freeze, fresh resource
preservation, monitor and final all-path candidate inventory are under
`build/m28-validation/round2/retry1/`. Prior corrected CLI/isolation probes in
`round2/` cover identical frozen inputs and are reused. Original round-1
completion/review evidence remains intact. The [fix and validation record](../docs/history/milestone-28-source-addition.md#2026-11-17-round-1-fix-and-round-2-validation)
and [feedback](../docs/history/development-feedback.md#2026-11-17-m28-round-1-correction-and-revalidation)
record exact commands, environment, outcomes and timing caveats.

Ready for independent verification of the sole finding; no self-approval,
closure or commit. Reuse the matching full evidence and probe specific uncovered
risks without changing compiler/build/test/fixture inputs during review.


## Closure verification

The user explicitly authorized **close and commit** after independent round-2
APPROVED on 2026-11-17. Before closure documentation changed, all 779 approved
post-verdict paths, nine additions and zero deletions matched
`build/m28-validation/round2/review2/post-verdict-files.json`, SHA-256
`107fd80d781e915cc25c449932eb0c526c674ee47482c366902ed65974463249`.
The 631 frozen implementation inputs also matched
`b451e6126be8a3631656846027dfba5a5e3e217879c4cce3298496f62143c714`.
No compiler/build/test/fixture changed; the matching accepted 345-test clean
completion remains 594.3109416 seconds, exit 0. The historical 609.3614005-second
attempt remains preserved as over budget, with its bounded diagnosis.

The [closure record](../docs/history/milestone-28-source-addition.md#2026-11-17-milestone-closure)
and `build/m28-validation/round2/review2/closure-verification.json` capture
pre-closure enumeration/hashing and staged implementation verification.
M28 is closed within its approved source-witness scope; no findings remain.
