# M26 independent review handoff

M26 is closed after round-2 approval and explicit user closure/commit authorization. The implementation was reviewed against closed
M25 `65019e0805fe00bcb0f432c102af912891f93d02`. The user approved the combined
[spec 026](026-projected-comparators.md): projected comparators, original identity
and explicit fully closed generic top-level function values. Follow AGENTS.md
and the milestone-workflow skill. Do not close or commit during review.

## Candidate identity and evidence

The frozen 628 implementation inputs are in
`build/m26-validation/round2/inputs-before.json`, SHA-256
`99edf30fbcc24abd6ba85a7254d45b10bb14e532911f379eb288e5bc925151a6`.
`inputs-after.json` must match it. The final `candidate-files.json` inventories
all tracked/nonignored untracked paths and their hashes, with additions and
deletions against the baseline. `build/m26-round2-manifest.py` regenerates inventories.
Documentation additions include the investigation, approved spec and implementation
handoff supplied before implementation, plus this review handoff.

The [milestone history](../docs/history/milestone-26-projected-comparators.md)
and [development feedback](../docs/history/development-feedback.md) record
actual validation. Raw completion log/stopwatch/environment, copied XML,
counts/test identifiers and resource pin comparison live in
`build/m26-validation/round2/`. Matching full-suite evidence may be reused; probe
specific uncovered risks and avoid running suites concurrently.

## Implementation paths

- `ScalarLowering`: full functional parameter signature recovery; projected
  signature/bound recognition; final-stage frame capability; closed actuals;
  private recursive generic-reference wrappers; selected-owner sets and
  deterministic per-unit declaration filtering; precise expression-body return
  location. Existing ExpressionRegions, ScalarIr and emitter are reused.
- `VerifiedLanguageFunction`: resource pins separated from method descriptors;
  two fresh verified methods per intact comparator unit; pinned identity unit
  with exact parameter read. `LanguageBootstrap` verifies each resource once.
- `OriginalAndOrTest`: fresh/direct/prepared checked identity and AST bindings,
  detached boundary and complete-resource mutations, including unselected
  key/item/noop algorithm corruption.
- `GenericReferenceCompilerTest`: ordinary functional/value spellings,
  original bodies/closed values, exact callback consumers, retained multi-list
  targets, String and closed applied/projected elements, first projection throw,
  owner/line/origin isolation, and unused typed rejection batch.
- Existing integrated Comparable CLI fixture: prior behavior plus both exact
  approved traces, classes/JAR, java.base, semantic/native-key/exact-callback
  rejection and publication contracts.

## Review focus and limits

Check full logical signatures before callable boundary adaptation, especially
same JVM carriers with distinct applied/projection identities. Ensure native or
transitively open actuals reject at reference creation even when unread. Compare
the compiler-created final-list frame with nested source lambdas so M25's
equality/conditional rules stay narrow. Check original owner identity and
single-unit lowering for combined same-file selection and inert metadata.

All original resource bytes, APIs and native code remain unchanged. The
preservation count is 19 bodies: nine complete executable files and three
intact partial files. Generic/inferred polymorphic references, scalar keys,
Entry/key/item algorithms, noop, callable variance and broader bounds remain
outside scope. No new dependencies, CMR, module discovery, legacy ABI requirement
or sibling checkout dependency was introduced.

## Round 1 handoff to the implementor

**CHANGES REQUIRED, one P2.** Preserve singleton Boolean distinctions when checking exact callable types of closed generic function values. The [review record](../docs/history/milestone-26-projected-comparators.md#2026-11-17-independent-review-round-1) gives the two minimal reproductions, root cause, controls and validation required for round 2.

## Round 2 candidate and fix verification

The round-1 P2 is addressed by retaining GENERAL/TRUE/FALSE in `ScalarIr.Logical`
and deriving that marker from checked Boolean leaf types in `ScalarLowering.closed`.
Callable interning/equality retains those distinctions recursively; primitive
Boolean representation and exact scalar behavior remain unchanged. No variance
adapter or new runtime ABI was introduced. These are the only production changes
from round 1; `GenericReferenceCompilerTest` adds the exact controls and seven
attributed direct/stored/nested input/result rejection cases.

Fresh clean offline completion passed **336 tests in 575.3310278 seconds**, exit
0, all 26 actionable tasks executed, zero failures/errors/skips. The round-2
before/after implementation manifests match the hash above. Full raw evidence
and the final 766-file candidate manifest are under `build/m26-validation/round2/`;
[dated evidence](../docs/history/milestone-26-projected-comparators.md#2026-11-17-round-2-completion-and-review-candidate)
and [feedback](../docs/history/development-feedback.md#2026-11-17-m26-round-1-p2-fix-clean-completion)
record actual validation. The original reviewed and post-verdict manifests remain
under round1; `round2/fix-input-delta.json` records exactly three changed
implementation inputs and no added/deleted inputs. All 200 original resource
streams match Git and the fresh staged JAR again. Reuse matching full-suite
evidence and probe the original P2 reproductions plus exact controls. Independent
round-2 verdict remains pending; no commit or closure is authorized here.

## Round 2 verdict

**APPROVED; closed on 2026-11-17 after explicit user closure/commit authorization.** The [independent review](../docs/history/milestone-26-projected-comparators.md#2026-11-17-independent-review-round-2) verified the sole round-1 finding and found no outstanding defects. Compare the checkout with `build/m26-validation/round2/post-verdict-files.json` before recording any authorized closure.

## Closure

M26 is closed after explicit user authorization. All approved post-verdict paths
and reviewed implementation hashes matched before closure; the
[closure record](../docs/history/milestone-26-projected-comparators.md#2026-11-17-milestone-closure)
links the verification and unchanged 336-test completion evidence.
