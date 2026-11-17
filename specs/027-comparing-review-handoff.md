# M27 independent review handoff

The user approved [spec 027](027-comparing.md) on 2026-11-17 and requested
implementation, validation and independent review with milestone-workflow
defaults. Baseline: closed M26 `32053934145bdbe880ed6c932e36d41861d68263`.
Round 1: **APPROVED** (review count 1). The user explicitly authorized closure
and commit on 2026-11-17; M27 is closed. See the
[closure verification](../docs/history/milestone-27-comparing.md#2026-11-17-milestone-closure). See the
[verdict and reviewed inventory](../docs/history/milestone-27-comparing.md#2026-11-17-independent-review-round-1).

## Candidate identity

Frozen implementation inventory: `build/m27-validation/inputs-before.json`,
628 inputs, SHA-256
`f2eb68cadee7d6fa7e81dbd50f572e8c3cb6bb52643e0e996a10b660fceedcc8`.
The after inventory must match. The final `candidate-files.json` inventories all
tracked and nonignored untracked paths and bytes, with additions/deletions
against the baseline. `build/m27-manifest.py` regenerates either inventory.
Code, build, tests, fixtures and all original resources are covered. Markdown
status/evidence edits after freeze are covered by the final full inventory.

The required clean offline completion passed 340 fresh tests in 560.7036033
seconds, exit 0; all 26 actionable tasks executed, zero failures/errors/skips.
Before/after implementation manifests match. The final full inventory contains
770 paths, four additions and zero deletions against M26.

Completion result and evidence are recorded in the
[milestone record](../docs/history/milestone-27-comparing.md) and
[development feedback](../docs/history/development-feedback.md). Raw log,
stopwatch/environment metadata, copied module XML, test identifiers/counts/delta,
focused XML and preservation comparison live in `build/m27-validation/`.
Reuse matching completion evidence and probe uncovered risks; run one suite at
a time. No compiler/build/test/fixture changes are authorized during review.

## Implementation

- `VerifiedLanguageFunction`: AnyMethod handles retain block owners, with a
  dedicated complete comparing signature/AST/model identity proof. Its whole
  1,582-byte parser input is pinned even when unused. Existing expression-body
  verifiers keep their MethodDeclaration checks. Bootstrap creates fresh handles
  on direct/prepared routes; detached results keep no capabilities.
- `ScalarLowering`: structurally recognizes ordinary same-shaped listed
  comparator factories independently of names. The first application requires
  one fully closed admitted V and exact logical callback signatures before
  ordinary open/closed adaptation. Factory references remain rejected.
  Direct traversal captures only the owning sequenced formal in its retained
  stage and lowers the actual loop body; escape and nested-lambda pack capture
  reject. Genuine Comparison non-null inequality uses identity-based value
  equality of its sealed original final cases.
- `ScalarIr`, `ExpressionRegions`, `JavaEmitter`: private typed callback arrays
  preserve ordered once-only factory evaluation and are immutable to source.
  Every invocation starts a fresh cursor. Pack loops retain identity targets;
  targeted break marks abnormal exit, continue preserves exhaustion, and nested
  range/while breaks retain their own targets. Exhaustion else lowers separately.
- Owner selection accepts use or named alias import, selects Comparison for
  comparing, and leaves documentation references inert. One implementation
  handles multiple closed types and list lengths. User/original source origins
  remain distinct even with an identical display path.

## Acceptance evidence map

- `OriginalAndOrTest`: fresh/direct/prepared original bindings, block loop and
  contravariant signature, detached capabilities, every pinned resource including
  unused docs/body corruption, missing and swapped inputs.
- `GenericCallableCompilerTest.listedComparatorsRetainExactStagesAndLoopTargets`:
  four callbacks equal/equal/smaller/larger, no fourth call; reuse/interleaving;
  inferred String and explicit applied-reference types; empty chain; ordinary
  invariant/contravariant renamed factories; break/empty exhaustion; nested
  range/while breaks and final continue; all three Comparison cases; one emitted
  original factory/body across instantiations and a colliding user display path.
- `listedComparatorFailuresAreLocatedBeforeEmission`: independently attributed
  checked-valid wider/applied callback, open/nested-open actual, variadic factory
  reference, plus-sequence, unsupported shapes, escape/member access,
  nested-lambda capture, other sequenced declarations and native actual failures.
  Boolean-returning callback retains a distinct frontend semantic rejection.
- `listedFactorySyntaxFailuresRemainIndependentAndLocated`: spread, named
  arguments, unsupported loop sources and literal collection traversal reject
  before emission/publication, including unused declarations.
- `GenericReferenceCompilerTest.comparingAbruptCompletionKeepsOriginsAndSkipsLaterWork`:
  second-callback throw, first invocation-argument throw and second factory-
  expression throw; exact prefixes and skipped later work; original line-38
  runtime stack frame maps to the checked indirect call, with distinct user
  callback/caller origins despite a colliding display path.
- Existing directional/owner selection cases: no-use omission and import-only
  comparing alias selects Comparison, excludes Comparable/projections/Iterable.
- Existing real Comparable CLI case: appended contiguous exact 25-line spec
  trace from class directory and executable JAR, empty stderr, java.base only,
  original locations 37/38/39/40/44, located callback failures, no fresh rejected
  destination and byte-identical existing publication. Established missing input,
  bootstrap exit-3, diagnostic/status and publication suites remain active.

## Boundaries and review focus

Review exact logical signature checks before erased adapters, especially applied
and projected types sharing a JVM carrier. Confirm only the owning formal may
be read as a pack, no reference to the variadic first stage enters the finite
callable interner, and nested-loop transfer identities preserve else behavior.
Inspect the trusted block proof and metadata ownership, including import-only
selection and distinct source-map origins.

No original .ceylon/API/native/dependency changes: all 200 resource streams
match baseline and fresh JAR; comparing separately matches pinned upstream.
One additional unchanged file/body yields 20 bodies in ten complete unchanged
files and three additional intact selected-owner files. General Iterable,
source-visible sequences, general variadic ABI, sorting, noop, Entry algorithms
and native key ordering remain outside the accepted scope. The private array
adapter has no source-visible collection protocol and must be reconsidered when
real sequence/Iterable support is implemented. No known implementation findings
are recorded before independent review.
