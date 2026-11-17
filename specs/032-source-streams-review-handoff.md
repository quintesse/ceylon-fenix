# M32 source streams — independent review handoff

Baseline: closed M31 `dab472b044b4b545b0b60dcd4b2c98f38eaadce4`. The user approved
[spec 032](032-source-streams.md) as specified and requested implementation,
validation and independent review. **The user explicitly authorized closure and commit on 2026-11-17.** Review
round 1 returned CHANGES REQUIRED; round 2 returned **APPROVED**, with no actionable
findings remaining. Phase: **closed within approved spec 032**. Read [AGENTS](../AGENTS.md), [PLAN](../PLAN.md), the accepted
spec, [implementation handoff](032-source-streams-implementation-handoff.md) and
[dated implementation evidence](../docs/history/milestone-32-source-streams.md).

## First candidate identity and validation (historical round 1)

The candidate is uncommitted. All code/build/tests/fixtures/licenses are frozen
as 482 non-Markdown inputs in `build/m32-validation/inputs-before.json`, SHA-256
`f05b87303e6cc6fd9f27e70b6b05b32983b9714e1e4d4a33a86634c32360c8ee`.
The before/after manifests and added/deleted-path comparison identify completion
inputs. `candidate-files.json` includes the final documentation as well;
`candidate.patch` and git status record tracked changes and new paths.

The final required `clean check :cli:prepareCompiler --offline --no-build-cache
--console=plain` passed in **539.9906995 s**, exit **0**, all **27 actionable tasks
executed**, on Windows 11 10.0.26200 / Temurin 25.0.4.1+1-LTS / Gradle 9.2.1.
UTC interval: 2026-11-17T18:54:03.8905872Z–19:03:03.8837993Z. All test tasks were
fresh: **375 tests (40 CLI / 226 JVM / 109 checker)**, zero failures/errors/skips.
All 365 baseline IDs remain; ten were added (seven JVM, two checker, one CLI).
No code/build/test/fixture input changed after the freeze or completion.

Evidence under `build/m32-validation/`: `completion.json`, `clean-completion.log`,
`counts.json`, `inputs-before.json`, `inputs-after.json`, `test-identifiers.json`,
`test-identifier-delta.json` and copied module `test-results/`. `after.py` verifies
full before/after hashes and added/deleted input paths, fresh task status, XML IDs,
200 packaged original streams and native resources. `source-retention-before.json`,
`native-retention.json` and `packaged-retention.json` provide provenance.

The retained replay (`product.py`, `product-replay.json`, `isolated-product-review/`)
uses copied fresh compiler JARs and an empty home. Both classes and executable JAR
match the exact 22-line oracle with empty stderr under java.base; jdeps reports
java.base. Generated Java/source maps include each of the nine original body
locations and the size lambda; no Category body/map is emitted. The product retains
only generated/compiler-owned runtime classes and the already approved native
number/throwable helpers needed by integer updates, with no compiler/ANTLR/JBoss
runtime classes. It is evidence replay of the shared fixture, not another suite
gate. All copied compiler JAR hashes match fresh staging. The earlier failed diagnostic candidate is preserved separately under
`build/m32-validation/diagnostic-candidate/` and is not completion evidence.

## Implementation seams

- `VerifiedStreamUnit` pins complete Iterator/Iterable/Category resources, verifies
  genuine checked owner/member identities, declaration variance/defaults, formal
  iterator/next signatures, Category<Object> ancestry and the six default/callback
  signatures. The complete source/model remains available. Only the selected
  Iterable executable owners are exposed. `VerifiedLanguageFunction` adds the
  byte-pinned complete any/every/count blocks. Bootstrap/result capabilities remain
  invocation-owned; public detached results carry none.
- `ScalarLowering` selects the demanded stream family by checked identity, including
  imports. Iterator-only inputs demand no Iterable defaults/Category slots/native
  boxes. It lowers only six original Iterable defaults plus the formal iterator,
  while validating every supplied user declaration/member, even unused ones.
  User next/iterator/selected refinements share real checked dispatch roots.
- `NextResult(element)` and `OptionalReference(element)` retain logical shape apart
  from Java erasure. Results use an Object carrier, the existing genuine Finished
  singleton and no per-call end token. Null remains payload. Numeric payloads use
  existing matched native boxes; Boolean uses a private Java Boolean boundary.
  No native Boolean wrapper/API or general generic Boolean execution was added.
- Real for traversal has its own checked protocol path alongside literal spans
  and listed callbacks. It saves source/iterator once, calls next once per attempt,
  compares Finished before any payload conversion, and retains exact loop targets,
  per-iteration snapshots and loop-else exhaustion state. No eager collection,
  prefetch, hidden limit or source-next exhaustion latch was added.
- Positive/negative Finished if/while conditions capture expressions once and
  expose precisely the payload or genuine Finished view. Guarded post-if variables
  get their own correctly typed snapshot view. Optional concrete references use
  existing positive-exists snapshot rules. Protocol/result values support ordinary
  parameters/returns/locals/storage/capture and exact retained methods/callbacks.
- Stream arguments must be closed, exact and unprojected, Absent=Null, within the
  accepted element set. Transport checks cover constructor/direct-member/top-level
  arguments, eager state, local init/assign, expression/block returns and getters;
  typed callback signatures and immutable captures retain validated logical types.
  A dual Iterator/Iterable source producer must use the same E. Unselected members,
  Object/Anything or Finished-overlapping elements, optional scalar numerics,
  widened/nonempty/projected streams and generic producers reject before javac.

## Round-1 coverage and corrections to inspect

`StreamCompilerTest` has seven maintained behavior cases: exact accepted program
and original IR/maps (three whole blocks plus six defaults, one size lambda, no
Category body/duplicate specialization); nullable reference identity/storage/capture;
positive/negative/binding/post-if result narrowing; trace/short-circuit/nested
break/continue/return/else; matched numeric and Boolean callbacks; all selected
class overrides including size -> count=41; retained iterator/next/predicate/void
methods and receiver-once behavior; independent iterators/per-iteration closures;
failures at source/iterator/next/callback preserving exception/message/cause; infinite
producers stopping before forbidden next; independent frontend and unsupported
unused-code/domain diagnostics. The import-only Iterator proof uses a forged
original display path, retaining user attribution and no unrelated default demand.

The shared CLI fixture proves copied distribution/empty-home compilation, exact
22-line classes/JAR stdout with java.base, jdeps, no fresh output on status 1/3,
status 2 with unchanged existing bytes, missing Iterator and corrupt Iterable pins.
`StreamProtocolTest` and extended OriginalAndOrTest cover fresh/detached identity,
full checked public models and missing/changed/swapped pins. All 200 Ceylon streams
and 115 native descriptors have independent provenance evidence.

The diagnostic clean exposed four assertions before final correction. Review the
limited fixes: preserve discarded nonvoid invocations in expression-bodied void
functions; apply new result boxing only where next-result carriers need it, keeping
existing SingletonRead/This IR proofs; replace predecessor rejection vectors now
admitted by approved M32 with arbitrary-union/Anything negatives plus corresponding
positives; and report already-Finished is tests as unsupported next-result tests
rather than blanket syntax failures. NullableText's seven and ReferenceObject's
28 existing cases passed freshly after those corrections. GenericCallable's
callbacks.reversed vector moved from syntax grouping to a separately rejected typed
witness because protocol traversal now admits qualified source expressions. Its
test ID/vector remain, as do all baseline test IDs.

The final audit added matching-E checks for dual producers and exact eager-field
initializers. It also preserves located rejection for unsupported functional
signatures and supports bounded required unary void forwarding and genuinely
void invocation lambdas. Arbitrary Anything-returning callbacks remain outside
admission. These are new ordinary behavior witnesses, not migration flags or
predecessor gates.

## Preservation and review limits

`source-retention-before.json` compares all 200 streams with HEAD and upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`; packaged retention verifies fresh JAR bytes.
`native-retention.json` verifies 115 descriptors, 110 unchanged bodies and the same
five previously documented adaptations. No original library source/API or native
resource changed. Explicit upstream Git reads are provenance inspection, separate
from build/compiler/runtime inputs. Build/backend/bootstrap source searches have
no sibling-checkout reference. Licenses/attribution are preserved.

M32 adds nine original bodies: top-level any/every/count, and Iterable
empty/size/each/count/any/every. It adds four complete unchanged files (Iterator
contributes a complete formal protocol and zero bodies) and one selected-body file.
Cumulative credit is 44 bodies in 27 complete unchanged files plus five additional
intact selected-body files, with Binary's default counted separately. Category has
zero executable body credit. The private selective layout is not a complete
reusable Java Iterable/Category representation or public library ABI. Full Iterable,
collections/ranges/reducers/transformers, nonempty/widened streams, general runtime
reification/variance and language-library closure remain open.

No independent approval, closure, staging or commit is claimed by the implementor.

## Independent review status — 2026-11-17

**Round 1 of 3: CHANGES REQUIRED.** See the numbered findings and reproducible
public-CLI probes in [the review record](../docs/history/milestone-32-source-streams.md#2026-11-17-independent-review--round-1-of-3).
R1.1 corrects optional-reference post-if capture kinds; R1.2 enforces exact stream
applications at retained-call arguments; R1.3 prevents new capture kinds from
entering String-only conditional lowering and causing internal javac failures.

The independent reviewer verified all 826 candidate paths and 482 completion
inputs against the supplied manifests before probing, and independently counted
375 passing tests with all 365 baseline IDs retained. Existing clean evidence is
valid for that candidate but does not cover the newly discovered cases. Passing
additional probes cover nullable-reference while narrowing, renamed union
protocol dispatch and mutable numeric next-result transport.

Only this handoff and the milestone history have been amended after the all-file
manifest; no production/build/test/fixture input changed in review. Fixes require
affected feedback and fresh clean completion on a newly frozen candidate before
round 2. Closure, staging and commit remain unauthorized.

## Current round-2 implementation and validation

All three findings are implemented. R1.1 stores the actual exists payload kind;
R1.2 checks indirect arguments against checked callable applications before erasure;
R1.3 uses real capture types/tests and branch-local view regions for the existing
scalar/text conditional result domain. Excluded reference/general union results
reject before javac. The related numeric extraction audit demands matched boxes
for emitted casts, including empty numeric producers, while preserving the
Iterator-only minimal-demand proof. No library/API/native-source change occurred.

Inspect ScalarIr.Capture and ScalarLowering's capture/conditional/conditionalView,
text classification, indirect call loop and numeric extraction demand. Fresh tests
now include nine StreamCompilerTest cases, with two new behavior IDs plus expanded
independent unsupported vectors. Null/non-null post-guard capture, exact positive
retained calls and Iterator/Iterable retained/lambda widening negatives are covered.
Scalar conditionals cover positive/negative Finished, optional-reference exists,
null/end distinctions, once-only markers and empty numeric results. Generic callable,
conditional-expression, nullable-text and public CLI status regressions pass focused
feedback. The exact reviewer public repros also pass required compile/runtime
statuses under `build/m32-validation/round2/review-repros.json`.

The corrected candidate is frozen as **482 inputs**, manifest SHA-256
`2fb6b1b2d3aff7ba64792e2a04f4625b00bd615f073740e1ce506ee92e273f8b`, under
`build/m32-validation/round2/inputs-before.json`. Fresh required clean completion
passed in **543.3663655 s**, exit **0**, all **27 actionable tasks executed**:
**377 tests (40 CLI / 228 JVM / 109 checker)**, zero failures/errors/skips. All 375
first-candidate IDs are retained and two JVM behavior IDs added. UTC interval:
2026-11-17T19:24:27.2377653Z–19:33:30.6070324Z, on the same Windows/JDK/Gradle host
and unchanged worker/deadline settings. All 482 inputs and added/deleted paths
match before/after; no completion input changed.

Use `round2/completion.json`, `clean-completion.log`, `counts.json`, copied module
`test-results/`, `test-identifiers.json`, `test-identifier-delta.json`, input manifests
and `review-repros.json`. `after.py` verifies hashes/fresh tasks/XML and staged
resource bytes. All 200 streams/115 native descriptors were verified again;
preservation reports and the original-body/default counts remain unchanged.
`round2/product-replay.json` and `isolated-product-review/` retain the accepted
22-line classes/JAR replay under java.base, all nine original body map locations,
size lambda, no Category map and fresh copied compiler JAR hashes. This replay
is maintained coverage evidence, not another suite gate.

The **current candidate** is identified by `round2/candidate-files.json`,
`candidate.patch`, `git-status-final.txt` and `review-state.json`; paths are relative
to `build/m32-validation/`. Prior root-level completion/manifests identify the first
candidate only. This is **ready for the same reviewer's round 2 of 3**. R1.1–R1.3
have implementation/test evidence; independent verification and approval remain
pending. Closure, staging and commit remain unauthorized.

## Independent round-2 verdict — 2026-11-17

**APPROVED — round 2 of 3; no actionable findings remain. Awaiting user closure.**
The same independent reviewer verified the corrected candidate's 826 paths and
482 frozen inputs, reused the matching 543.3663655-second clean completion and
independently counted all 377 passing tests with all 375 prior IDs retained.
R1.1–R1.3 are independently verified through all four original public-CLI repros;
an additional empty numeric extraction probe passes under java.base. The bounded
fixes and extraction-based numeric linkage demand introduce no remaining findings.
See [round-2 evidence and candidate identity](../docs/history/milestone-32-source-streams.md#2026-11-17-independent-review--round-2-of-3).

Only this handoff and the milestone history changed during review; code/build/
tests/fixtures remain identical to the approved round-2 input manifest. Closure,
staging and commit still require explicit user authorization. Earlier pending and
round-1 findings above are historical; this is the current review verdict.


## Authorized closure — 2026-11-17

The user explicitly requested "Close M32 and commit using milestone-workflow with
the current defaults." M32 is closed within spec 032 after the APPROVED verdict
in round 2 of 3. All 826 candidate paths and all 482 frozen implementation inputs
were verified before closure, with no additions/deletions or implementation drift.
The exact three review/status documentation differences were reconstructed from
the approved patch, hash-verified and inspected; no unexplained change remains.

The matching 377-test clean completion (543.3663655 s, exit 0, all 27 tasks fresh)
is reused without a suite rerun. Closure changes only status/evidence documentation;
code/build/tests/fixtures remain identical to approved hashes. The
[closure record](../docs/history/milestone-32-source-streams.md#2026-11-17-milestone-closure)
and `build/m32-validation/round2/closure/` retain the candidate, document-delta and
staged-input verification. Earlier pending/unauthorized statements describe their
historical phase and are superseded by this explicit user authorization.
