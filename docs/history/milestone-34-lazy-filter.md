# M34 — lazy filter investigation and proposal

## 2026-11-17 investigation at closed M33

**Phase: proposed, awaiting user scope approval.** The user requested planning
only under milestone-workflow defaults. The sole Astra High investigator made
no further delegation. Baseline is initially clean
`7ef47797cfa20b89f60b2d9995aea4224d8ff438` (`feat(jvm): execute original fold with
exact generic members`). No production/build/test/fixture input changed, no
Gradle/full-suite command ran, no implementation or review is claimed, and no
commit was made. Changes are proposal/status Markdown and ignored scratch probes.

Recommend [spec 034](../../specs/034-lazy-filter.md): **unchanged original filter
plus one-generator lazy iterable comprehensions**, with optional single Boolean
guard, exact M32 domains and existing immutable/owner capture. The conditional
[implementor handoff](../../specs/034-lazy-filter-implementation-handoff.md) locates
the work and validation. Approval is still required.

### Comparison against the closed baseline

| Candidate | Actual dependencies and observable result | Cost, reuse and follow-on |
| --- | --- | --- |
| **Original filter + bounded lazy comprehensions (recommended)** | Iterable lines 471–477 return a comprehension over this, with Boolean(Element) callback and unchanged Element yield. Requires compiler-generated lazy Iterable/Iterator objects, deferred regions and capture lifetime; M32 already supplies exact protocols, Finished/null transport and scalar boxes. Filtered streams compose with existing fold/any/every and direct loops. | Medium-to-high compiler work, bounded to one generator and Boolean guard. One intact original body plus reusable source-language lazy producers; advances R3 and supplies the main lazy mechanism needed by later map. No method-generic expansion, optional numeric carrier, collection or native runtime import. |
| Original map | Lines 405–410 use the same lazy producer but return Iterable<Result,Absent>. M33's memberContract explicitly requires the result declaration to equal its method T; map also captures its callback into a producer with open Result. | Higher than filter: adds protocol-valued generic results and open generic producer/capture substitution to the same new mechanism. Useful follow-on, excluded to avoid two independent capability expansions. |
| Original first/getFromFirst/last | Lines 240–279 require optional Element results; first also contains `assert (is Absent null)`, and last calls first then traverses a second iterator. Numeric/Boolean source elements need new optional carriers/narrowing. | Medium, alternative R3 optional/assertion direction. A reference-only shortcut would leave the current scalar stream domain behind. Three useful bodies, but does not build a reusable lazy transformation capability; no body rewrite to hide first/last effects. |
| Original reduce | Lines 561–585 use Result\|Element\|Absent result, Result\|Element callback/local, Finished narrowing and Absent assertion. Even E=R=Integer still returns Integer?. | Higher: M33 opaque independent R does not cover a union of method/owner parameters. A single closed-type specialization would conceal the missing general union capability. No claim that M33 already solved reduce. |
| Original longerThan/shorterThan | Lines 203–231 use existing counters, comparisons, increments, early return and traversal. Can answer length predicates on large/infinite streams. | Low risk, two bodies, little new compiler capability. Viable if the user prefers a smaller milestone; not bundled merely for source-credit count. |
| any/every/count | Complete originals and Iterable defaults already execute since M32; M33 control reruns any/every successfully. | Regression consumers for new lazy producers, not a successor capability or additional source credit. |
| Native reducers, ranges/collections, text/numeric parse/format | Existing library investigation traces nonempty streams, reified/specialized branches and builder/text/Character/list/exception dependencies. M33 adds no nonempty view, native text surface or reusable library-mode ABI. | Larger independent directions with broad unclosed dependencies. Not rerun as new experiments; prior source analysis plus current capability inspection, not a new execution result. |

Read AGENTS/PLAN/development-feedback, M32/M33 specs/handoffs and closed evidence,
library-reuse report R2–R4, bundled Iterable/Iterator, VerifiedStreamUnit,
ScalarLowering type/member/capture/selection paths, ScalarIr, ExpressionRegions,
JavaEmitter, StreamCompilerTest, checker and CLI stream-family entry points.
The sibling PROJECT_OVERVIEW, language specification and legacy transformation
were reference-only reads. Production probes used only staged local Fenix JARs.

### Evaluation timing: source evidence, not a legacy execution claim

Pinned upstream revision `060c4faecbcf0f334565832354683b4bb1d31e2c` provides:

- `typechecker/en/modules/execution.xml`, `comprehensionevaluation` (around 1364):
  a comprehension packages containing frames/instances and produces expression
  values on demand; iterable enumeration treatment around 1235 is lazy.
- `compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/ExpressionTransformer.java`:
  `makeInitial` around 7143 assigns `source.iterator()` to `initIterator`;
  `makeGetIterator` around 7294 puts that initialization in the newly created
  iterator, not the enclosing iterable. `makeNextMethod` around 7273 evaluates
  the yield after a successful clause context. `transformIfClause` around 7451
  repeatedly advances the source context before testing the predicate.
- The first CEYLON_ITERABLE context around 6970 calls underlying next before
  testing Finished. Thus repeated explicit next after exhaustion still calls
  the conforming underlying iterator, without predicate/yield. M34 preserves
  this existing pull shape rather than adding an effect-suppressing cache.

These sources support source/iterator evaluation per iterator acquisition and
guard/yield evaluation per pull. They were inspected, **not executed**. Their
working bytes were compared with pinned Git blobs and matched: execution.xml
82,054 bytes, SHA-256 `bcfd5e6a280f55dd52777cba21ecf9c07c793e223152147fac3bfcd4212a1676`;
ExpressionTransformer.java 441,606 bytes, SHA-256
`617f251a09d61cd48ec1570b17bdb27c89ada202bae4cb0cb9b2009f9d34f45b`.
No compiler fork code is proposed for import. Maintained Fenix trace tests must
establish the contract after approval. Mutable lexical capture remains rejected;
an immutable callback value/owner is retained, not a snapshot of mutable fields.

### Executed bounded probes

Windows checkout; `java -version`: Temurin `25.0.4.1+1-LTS`. Existing staged
compiler `cli/build/parser/lib` matches local built JVM/typechecker JARs. Exact
source, command arrays, streams/timings and provenance are in ignored
`build/m34-investigation-7ef4779/` (`probe.py`, `results.json`, `provenance.json`,
`reference-evidence.json`). The driver ran **15 sequential invocations**: seven
typechecks, seven compiles and one java.base-only control execution. No suite or
handwritten representation prototype was run.

| Source | Typecheck exit / seconds | Compile exit / seconds / first located result |
| --- | --- | --- |
| control.ceylon: fold sum plus any/every on Numbers(5) | 0 / 2.939100 | 0 / 3.329389; java.base run 0 / 0.191681, exact `15\ntrue\ntrue\n`, empty stderr |
| filter.ceylon: spec filter/retained program | 0 / 2.939320 | 1 / 2.907229; 12:20 unsupported QualifiedMemberExpression |
| comprehension.ceylon: spec deferred source/guard/yield program | 0 / 2.882171 | 1 / 0.548820; 13:18 unsupported SequenceEnumeration |
| map.ceylon: Integer -> String map | 0 / 2.900256 | 1 / 2.914728; 12:18 unsupported QualifiedMemberExpression |
| optional.ceylon: first and getFromFirst Integer results | 0 / 2.917933 | 1 / 2.931024; 12:17 unsupported Integer? |
| reduce.ceylon: Integer accumulation with exists | 0 / 2.917588 | 1 / 2.933711; 12:17 unsupported Integer? |
| length.ceylon: longerThan/shorterThan | 0 / 2.901654 | 1 / 2.959610; 12:11 unsupported QualifiedMemberExpression |

All six failed compiles had empty stdout and no output directory. All seven
typechecks had empty stderr. Frontend success establishes source/model acceptance,
not backend execution; later blockers in a source may be hidden by its first
backend diagnostic. Proposed filter/comprehension stdout remains unexecuted.

Reproduce selected probes from ceylon-fenix with a fresh output destination:

~~~powershell
$m34Probe = 'build/m34-investigation-7ef4779'
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$m34Probe/filter.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$m34Probe/fresh-filter-out" "$m34Probe/filter.ceylon"
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$m34Probe/comprehension.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$m34Probe/fresh-comprehension-out" "$m34Probe/comprehension.ceylon"
java --limit-modules java.base -cp "$m34Probe/control-out/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

Exact full driver command was `python build/m34-investigation-7ef4779/probe.py`.
For clean re-execution use a new scratch directory/output names; the existing
control output deliberately remains protected by the compiler. The executable
sources for the recommendation are also preserved in spec 034. Scratch is not
an acceptance gate or committed fixture.

Compared Iterable resource bytes, staged JAR entry and pinned upstream Git blob:
all identical, 71,556 bytes, SHA-256
`444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`.
This is a one-stream planning audit, not a new all-200 validation. Git show was
an explicit provenance read from the sibling, never a compiler/build input.

### Scope choice and validation boundary

Recommend approving filter plus the bounded general comprehension construct and
private matched producer representation as one delivery. Retained/actual dispatch,
null-preserving lazy evaluation and exact capture are acceptance requirements,
not optional extras. No library-facing API change, ABI publication, native-source
adaptation or dependency-policy choice is needed. The smaller length-predicate
alternative trades less implementation risk for less reusable compiler progress.
map and optional/reduce work remain separate decisions.

Closed source credit remains **45 bodies / 27 complete unchanged files / five
intact selected-body files**. Proposed successful delivery is **46/27/five**,
one additional original filter body, zero file credit; Binary's separate default
expression and zero Category executable credit are unchanged. Retain all 200
streams and 115 native descriptors (110 unchanged/five documented adaptations).
No full Iterable/collection/runtime closure is claimed.

M33's closed fresh clean result is historical: 381 tests (40 CLI / 232 JVM / 109
checker), 542.0012243 s, exit 0, all 27 actionable tasks executed. Planning did not
rerun it. The 600-second budget has **57.9987757 s** historical headroom; M34's
cost is unknown. Extend combined stream/capture/CLI/provenance families, then
freeze final inputs and run one timed clean offline completion under the guide.
No new gates, coverage removal, milestone exclusions or higher deadlines. Record
actual environment/command/elapsed/exit/totals/coverage in development-feedback
history; necessary over-budget behavior leaves the milestone open. Independent
review and closure/commit follow implementation and separate authorization.

## 2026-11-18 approval and implementation

The user approved spec 034 and requested implementation plus independent review using milestone-workflow defaults. Phase: implementation in progress. Baseline remains `7ef47797cfa20b89f60b2d9995aea4224d8ff438`. No closure or commit is authorized.

### Focused implementation checkpoints

Dedicated typed Producer IR retains exact logical source/result applications,
immutable/owner captures and separate deferred iterator-initialization,
guard and yield expressions. ExpressionRegions lowers each deferred region in
place. JavaEmitter emits private matched iterable/iterator classes, checking the
genuine Finished singleton before recovering payload, without exhaustion caching.
VerifiedStreamUnit verifies filter's exact result, callback and comprehension
identities under the unchanged whole-file pin; separate fold/filter demand keeps
old programs' generated capability unchanged.

The shared stream fixture extends existing outputs with the spec oracles,
construction/acquisition/pull traces, repeated/independent/shared traversal,
owner reads both before and after iterator acquisition, exact immutable captures,
nested lambda guard/yield capture, composed producers, actual and retained
filter dispatch, all admitted carriers, null/reference identity and empty/all-
rejected streams. Existing failure family adds deferred source/iterator/next/
guard/yield/predicate failures and decisive infinite-source consumers. A new
batched rejection test covers unsupported unused clauses/domains and mutable
captures before emission. Prior test IDs and behavior families remain.

Editing checks found and corrected a test using unsupported postfix Exists,
an over-broad iterable-result fence that inadvertently excluded String's
language-level Iterable supertype, and a proposed callable-property witness
outside existing state admission (removed without widening state support).
Source-map expectation initially used signature/shared lines472/471; the AST
method token begins its original documentation at445, consistent with fold's
existing documentation-token convention. Actual filter guard/yield remain477.
These failed focused attempts are editing evidence, not completion evidence.
StreamProtocolTest passed 2 tests after exact AST/model assertions. Final
focused and clean completion results follow below.


### Frozen completion — 2026-11-18

**Phase: ready for independent review round 1.** Required frozen clean command:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Exit 0 in **550.80038 s**, UTC 2026-11-18T00:54:54.4927279Z–01:04:05.3187381Z;
all 27 actionable tasks executed. Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS,
Gradle 9.2.1; existing worker/deadline bounds unchanged. All**382** tests passed:
40 CLI / 233 JVM / 109 checker, zero failures/errors/skips, all 381 baseline IDs
retained. One added ID is comprehensionAdmissionRejectsUnusedUnsupportedFormsBeforeEmission;
existing families were extended. Final focused runs: streams 14/14 (36 s), checker
stream protocol 2/2 (5 s), real CLI shared stream family 1/1 (16 s). Earlier broad
119-test affected-family run had only the corrected source-map assertion failing.

Before/after frozen 482-path input inventories/hashes match, including detection
of added/deleted inputs; manifest SHA-256
`950a93519a5c1ee033c7649271d1f7b269b3c2e65c44ba35ff9a23cefc70de9d`.
No implementation/build/test/fixture input changed during or after completion.
`build/m34-validation/` retains completion/log, copied module XML, counts/full
IDs/delta, source/native/packaged retention and product/body inspection.
[Feedback history](development-feedback.md) records the command/environment/cost.

All 200 original streams equal HEAD, pinned upstream and fresh staged JAR bytes.
All 115 native descriptors retain 110 unchanged bodies/five documented previous
adaptations and packaged resource equality. These were explicit provenance Git
reads, not production inputs. No library source/API/native adaptation, sibling
build/runtime input, remote lookup, new dependency/module or collection runtime.

Supplemental replay retains the expanded shared fixture, generated Java/maps,
classes and runnable JAR under `build/m34-validation/isolated-product-review/`.
Classes/JAR have exact **132-line** stdout, empty stderr, exit 0 under java.base;
jdeps reports java.base only. Copied compiler JAR hashes equal fresh staging.
Original filter is emitted once at generated Java line 1659, returning one private
filter producer `$producer16` at Java line 1362. Inspection checks Finished before
payload recovery before guard. Original declaration token/map 445 is the beginning
of its documentation; comprehension/guard/yield map 477. Maintained IR checks
assert one original filter producer over opaque Element, eight selected defaults
for fold+filter, and no filter producer for M32-only/M33-only/Iterator-only inputs.
No Category maps/stubs or duplicated original bodies per E/R application.

Successful execution establishes one additional original body, zero complete
files and zero selected-body files: **46/27/five**. Iterator/Category body credit
and Binary's separate default-expression credit are unchanged. Full Iterable,
collections/runtime ABI, map/reduce, broader generic/optional/mutable capture
capabilities remain outside scope.

### Post-completion admission probes for independent review

`python build/m34-validation/admission.py` ran five sequential compile probes
and one baseline execution without changing implementation inputs. Baseline
compiler JAR hashes match retained closed-M33 evidence. A nongeneric class C
satisfying Iterable<Integer> is already accepted as an element of Iterable<C>
and as fold's closed C result; java.base execution prints true/true (exit 0).
Current comprehension `{for(n in C()) C()}` rejects at 11:32 as iterable-valued
result. Current `{for(n in C()) {for(m in C()) m}.size}` rejects at 11:47 as nested
yielded comprehension although the final result is scalar. These are explicit
review questions about exact approved exclusions, not additional approved scope
restrictions. The handoff asks the reviewer to resolve them before approval.

The same driver confirms a non-Boolean guard returns a located frontend type
error at 11:50 and malformed missing yield returns parser error at 11:46; both
status 1, empty stdout and no fresh output. Exact commands, sources, streams and
timings are in admission-probes.json. Broader necessary fixes must return to the
implementor with updated validation/candidate identity. No independent verdict,
closure or commit is claimed. See [review handoff](../../specs/034-lazy-filter-review-handoff.md).


## 2026-11-18 independent review — round 1 of 3

**CHANGES REQUIRED — two P2 findings.** Sole independent Astra Medium review
against closed M33 `7ef47797cfa20b89f60b2d9995aea4224d8ff438`; no implementation
or test inputs changed and no closure/commit authorized. Phase: implementor fixes,
then fresh completion validation and independent review round 2.

Reviewed full tracked production/test/documentation diff and new M34 spec/handoffs,
plus surrounding stream admission, capture, expression-region, emitter and trusted
resource code. Before review-record edits all 834 candidate paths, sizes and SHA-256
values matched `candidate-files.json` (`40920fab5e26028b79d7ac86034aaca5fa2968c52c980e407bad83a71e23f4dc`).
All 482 frozen inputs and added/deleted-path inventories matched both completion
manifests (`950a93519a5c1ee033c7649271d1f7b269b3c2e65c44ba35ff9a23cefc70de9d`).
Independently summed copied XML: 40 CLI / 233 JVM / 109 checker, 382 total,
zero failures/errors/skips. Reused the matching 550.80038-second successful clean
completion and its 27 executed tasks; no second suite was run.

Verified current 200 streams against HEAD, pinned audit hashes and staged JAR
entries; native resources are unchanged from HEAD and retain the 115-descriptor
110/five audit. Replay compiler JAR hashes match staging. Independently reran both
retained classes and executable JAR under java.base: exact 132-line stdout, empty
stderr, exit 0. Inspected genuine single filter producer and maps, Finished before
payload/guard, deferred source initialization, virtual dispatch, exact transport,
immutable/owner capture and default demand isolation. No additional actionable
finding was established in those paths. Upstream preservation evidence was reused
for matching bytes; this review did not run the legacy compiler.

### R1-F1 — P2: preserve admitted concrete reference results

Location: `ScalarLowering.java:612–614`, with incorrect negative expectations in
`StreamCompilerTest.comprehensionAdmissionRejectsUnusedUnsupportedFormsBeforeEmission`.
The new supertype fence rejects any concrete C or C? whose class satisfies Iterable,
even though `element()` admits that nongeneric concrete source-reference carrier.
The approved domain explicitly includes these existing concrete references; the
exclusion of arbitrary iterable-valued elements must not remove admitted concrete
reference types merely because they implement the protocol. This also makes direct
comprehensions narrower than the unchanged original filter over the same domain.

Independent `concrete-reference.ceylon` and `nullable-reference.ceylon` probes
return status 1 at 11:45 and 11:65, empty stdout/no output, with `Iterable-valued
comprehension elements are unsupported`. Both yield an exact C/C? reference from
one C source. In the same candidate `Boxes(item).filter((C c)=>true)` compiles and
runs, retaining identity (`true`, exit 0). The retained M33 admission control also
executes C stream transport/fold. No new generic/Iterable carrier is needed.

Fix: admit exact nongeneric concrete references and optional references through
the existing element-domain check; remove/narrow the additional Iterable-supertype
fence. Keep rejection of actual protocol-valued/nested stream elements through
logical domain checks. Replace the two concrete-C negative fixtures with positive
maintained shared-family witnesses for C and C?, null and identity, including
filter/comprehension composition. Keep actual `{Integer*}` result and nested yielded
producer negatives. Clarify usage wording to distinguish admitted concrete references
from excluded general protocol-valued elements.

### R1-F2 — P2: allow scalar consumption of a nested producer in yields

Location: `ScalarLowering.java:596` and `639–642` (`yieldingProducer`). The global
flag bans every comprehension encountered recursively while lowering a yield,
including one whose result is consumed by an already supported scalar expression.
The approved exclusion is nested comprehensions *as yielded elements*, while the
construct is admitted wherever an already supported expression can occur. A yield
of `{for(m in C()) m}.size` is Integer, not an iterable-valued yielded element.

Independent `scalar-inner-yield.ceylon` returns status 1 at 11:43, empty stdout/no
output, with `Nested yielded comprehension elements are unsupported`. Its expected
output is `1`. The corresponding nested `.size` expression in an outer guard
compiles/runs (`1`, exit 0), including a version capturing the outer element. Thus
this fence inconsistently rejects an otherwise implemented scalar expression.

Fix: enforce the final yielded logical element domain rather than a recursive
ambient flag. Allow nested producers consumed to admitted scalar/reference results,
including inside immediate lambdas/conditional yield expressions; continue rejecting
an actual nested comprehension yielded as an element. Add maintained positive
coverage with outer-element and owner/immutable captures and lazy trace ordering,
plus retained negative checks for nested yielded streams. Inspect capture scopes
and expression regions after removing the flag; do not hoist nested iteration from
outer next into construction/acquisition.

### Fix validation and retained evidence

Exact review sources, command arrays, outputs and times are under ignored
`build/m34-validation/review-round1/` (`inventory.json`, `probes.json`,
`retention-product.json`); drivers are `review-round1.py` and `review-retention.py`.
Six sequential compiler probes and three successful java.base probe executions
were run; the separate product replay executed classes and JAR. Commands follow
`java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out <fresh-out> <probe>`.
Use fresh output paths for reruns. No suite overlap or test-input mutation occurred.

Sol should fix both findings, run affected stream/capture/CLI families, freeze the
new inputs and run the required timed clean offline completion under 600 seconds.
Preserve baseline IDs and extend existing families; do not bless the rejected
cases by narrowing the approved spec. Produce a new review candidate identity and
handoff. The original round-1 manifests remain unchanged; only review/status
Markdown differs afterwards, recorded in `review-round1/documentation-delta.json`.


## 2026-11-18 implementor fixes for review round 2

Phase: addressing R1-F1 and R1-F2, then fresh frozen completion. Original round-1
manifest/evidence remain unchanged. Removed the extra Iterable-supertype result
fence and ambient yieldingProducer recursion restriction; the existing exact
final element-domain admission still rejects protocol-valued/nested yielded
streams. Concrete C/C? identity/null composition and scalar-consumed nested
producer capture/laziness witnesses extend the shared stream fixture. Two
erroneous concrete-reference negative expectations are replaced by positives.
No approved scope, source/API/native/dependency policy changed.

Focused fix validation: StreamCompilerTest 14/14 passed in 33 seconds;
Callable/GenericCallable/Conditional families 38/38 passed in 78 seconds.
The first two stream attempts failed only on Ceylon-reserved fixture identifiers
(value/outer), corrected to candidate/nestedCounts before the passing run.
No production defect beyond the two reported admission fences was needed.
Round-2 evidence uses build/m34-validation/round2/ and preserves round-1 files.

The real isolated CLI stream classes/JAR/transactional family passed 1/1 in
15 seconds. Code/build/fixtures are now frozen for the new clean completion.


### Round-2 first clean result and timing diagnosis

The new frozen candidate passed all 382 tests, exit 0, with all 27 actionable
tasks fresh, but took **668.4288337 seconds**, exceeding the 600-second budget.
It is retained in build/m34-validation/round2/ with underBudget=false and is
not accepted as completion validation. All 482 frozen hashes/inventories match.

Compared copied XML with round 1: aggregate CLI class time 120.017 to 122.749s;
checker 59.642 to 64.213s; JVM 575.082 to 781.974s. JVM inflation is widespread among
unrelated families (GenericReference+41.872s, JavaInterop+28.699s, JvmCompiler
+22.499s, GenericCallable+21.983s), with no individual stall. Class dispatch order
and the two-worker topology are identical. Concurrent-worker portions inflate
about 40%, while the single-worker tail inflates about 8%; shared stream case
cost changes only +2.564s API/+0.583s CLI. This cannot be explained by the fixture
alone. No test options/environment overrides or coverage changes; high-performance
power plan, 32 logical CPUs, after-run load 7%, active worker CPU was progressing.
No definite thermal/GC cause is asserted.

After this host/task diagnosis, a single identical-input repeat is running in
build/m34-validation/round2-final/. Input inventory/hash was explicitly rechecked
before launch; no code/build/fixture/config/deadline/concurrency changed. A local
background sampler records CPU/performance/free-memory and process CPU deltas
every 10 seconds to investigate transient host contention. The wrapper timing
still runs invocation through exit. Prior over-budget evidence is preserved.


### Round-2 diagnosed repeat — validation timing OPEN

The identical-input repeat exited 0 in **680.0568117 seconds**, UTC
2026-11-18T01:39:47.8339227Z–2026-11-18T01:51:07.9032104Z. All 27 actionable tasks
executed and all **382** tests passed (40 CLI/233 JVM/109 checker), zero failures,
errors or skips. All 381 baseline IDs and the one M34 ID remain. Both required
clean attempts passed behavior but exceeded 600 seconds:668.4288337 and680.0568117.
**Timing validation remains OPEN.** The earlier 550.80038-second run belongs to
the obsolete round-1 inputs and cannot validate the four changed inputs.

Before/after inventory and hashes match all 482 frozen inputs, including added/
deleted input detection. SHA-256
`31bc2642f72792a1b1dafe0ce196cd22aa4c2b96e63a3aea906bbeb9da5dfd56`.
Only ScalarLowering, StreamCompilerTest, shared success.ceylon and expected.txt
changed relative to round1. No implementation input changed during either run.
Evidence remains in round2/ and round2-final/ respectively; both counts records
explicitly mark underBudget=false. No third retry, deadline/concurrency/coverage
change or milestone-architecture expansion was made.

No definite host cause or safe routine fix was established. Retry JVM aggregate
class time 781.521s reproduces781.974s; CLI 132.668s and checker 64.768s. Host 64 samples:
CPU mean 13.28125%(range2–50), processor performance 124–138%, free physical memory
 >=34.04GiB. Background Code activity was observed but causation is unproven.
Pointed jstat showed 1.68/1.64s GC totals and no full GC; observed E:disk queue 0 and
MsMpEng CPU/IO0 at the sampled moment. No sustained saturation, memory pressure,
thermal throttling or individual test hang was demonstrated. Timing comparison,
host samples/summary and GC observation remain with the evidence.

All 200 original streams and 115 native descriptors retain HEAD/pinned/staged
bytes and the110 unchanged/five previous adaptations accounting. Supplemental
retained classes and runnable JAR have exact **156-line** stdout, empty stderr,
exit 0 under java.base; jdeps reports java.base only. Original filter is one
signature at generated Java line 1948 and one producer $producer26 at Java line 1638;
Finished-before-payload-before-guard and original maps 445/477 are inspected.
Source/body credit remains 46/27/five, with no source/API/native adaptation.

All six exact round-1 reviewer probes now compile and execute with expected
stdout/empty stderr under java.base: concrete C, nullable C?, filter concrete
control, scalar inner yield, scalar inner guard and guard outer-element capture.
The maintained shared fixture separately covers null/identity/composition and
conditional/immediate-lambda/owner/immutable capture with lazy trace ordering.
Exact commands/results are fix-probes.json. R1-F1/R1-F2 are submitted as addressed,
subject to independent round 2 verification; missing sub-600 completion is an
explicit mandatory-validation gap. No approval, closure or commit is claimed.


## 2026-11-18 independent review — round 2 of 3

**CHANGES REQUIRED — R1-F1 and R1-F2 resolved; one mandatory validation finding
R2-F1 remains.** No additional actionable functional defect established. Phase:
timing investigation/validation open, then independent review round 3. No closure
or commit authorized. The successful older 550.80038-second run does not validate
the four changed inputs.

Before review-status edits, independently matched all 834 candidate paths,
sizes and SHA-256 values against round2-final/candidate-files.json
(`3516018f8c04340bf7596acda688350b9598e82e0192dd40918d2ef535a1d26f`).
Both before/after 482-path inventories match current inputs and the first round-2
attempt, including added/deleted checks; frozen manifest SHA-256
`31bc2642f72792a1b1dafe0ce196cd22aa4c2b96e63a3aea906bbeb9da5dfd56`.
Independently confirmed only ScalarLowering.java, StreamCompilerTest.java,
shared success.ceylon and expected.txt differ from round-1 frozen inputs.

### Verified functional fixes

R1-F1: the redundant Iterable-supertype fence is gone. Existing element admission
retains exact C/C? reference identity even where C implements Iterable. R1-F2:
the ambient yieldingProducer flag is gone; final logical output admission permits
nested scalar consumption without admitting a stream as the actual yielded element.
The two erroneous C/C? negative fixtures were replaced by positive shared-family
coverage, while true protocol-valued/nested yielded stream negatives remain.

Independently recompiled all six exact reviewer probe sources to fresh outputs and
ran each under java.base: concrete C, nullable C?, filter C control each print true;
scalar inner yield, scalar inner guard and guard capture each print 1. Every compile
and execution exited 0 with empty stderr. Inspected maintained C/C? null/identity/
composition and nested conditional/immediate-lambda/outer-element/immutable/owner
capture witnesses. The deferred trace has no inner effects at construction or outer
acquisition, reads the changed owner on next, and reports the correct 4/5 counts.
Scoped frames and deferred region emission remain intact; no representation/type
coercion workaround was introduced.

Independently verified all 200 current streams against HEAD, the matching pinned
provenance audit and staged JAR entries; native resources remain unchanged from
HEAD, retaining 115 descriptors / 110 unchanged bodies / five earlier adaptations.
Verified replay compiler JAR hashes against staging and reran retained classes and
JAR: exact 156-line stdout, empty stderr, exit 0 under java.base. Original filter
and maps remain one body; fixes add no original-source/body credit.

### R2-F1 — P2: current candidate lacks mandatory sub-600 completion

Requirement: docs/usage/development-feedback.md:46–58 and approved spec 034's
completion contract. Evidence: round2/completion.json and round2-final/completion.json,
with matching logs and fresh copied XML. The required clean offline command exited
0 twice, all 27 actionable tasks executed, but measured **668.4288337 seconds** and
**680.0568117 seconds**, respectively 68.4288337 and 80.0568117 seconds over budget.
Independently summed both XML sets: 40 CLI / 233 JVM / 109 checker, 382 passing tests,
zero failures/errors/skips. Existing 381 baseline IDs and the new M34 ID remain.
These establish functional suite success, not completion under the agreed budget.

Reviewed the retained diagnostic comparison and host/GC evidence. Widespread
unrelated-family slowdown and low sampled GC pause totals do not establish a
specific host cause; background process activity is not proof of causation. The
records correctly leave timing open. No further full run was started by review.

Fix/verification instructions: investigate a concrete measured bottleneck or
repeatable host factor before another completion attempt. Preserve required
coverage, ordinary entry points, unchanged deadline and bounded worker policy;
do not substitute the obsolete round-1 run or remove cases. Make any justified
in-scope performance correction reviewable and run its affected tests. Freeze the
resulting inputs, then obtain one wrapper-invocation-through-exit clean offline
`clean check :cli:prepareCompiler --offline --no-build-cache --console=plain` result
with all tests fresh and elapsed below 600 seconds on the normal JDK 25 machine.
Retain logs, XML/IDs, environment, before/after inventories and candidate identity.
If necessary coverage remains over budget, retain measured cost and leave this
finding and plan open; an unsubstantiated blind retry is not a fix. Return the
identified candidate/evidence for round 3 when the gap has been addressed.

### Review evidence and state

Ignored round2-final/review-round2/ contains inventory.json, probes.json,
retention-product.json and timing-verification.json; review-round2.py and
review-retention.py reproduce the independent commands (use fresh output paths).
Six sequential compiles, six probe executions and two product replays were run;
no full suite rerun, production/test edit, coverage/configuration change or commit.
Original candidate and frozen manifests remain unchanged. Review/status Markdown
delta is recorded in review-round2/documentation-delta.json. Both R1 findings are
resolved; R2-F1 is the sole outstanding finding, and overall verdict remains
CHANGES REQUIRED rather than APPROVED.


## 2026-11-18 bounded follow-up after round-2 timing finding

Read-only diagnosis of retained results and test architecture found **no safe,
evidenced routine performance correction**. No production/test/config input was
edited and no additional test or completion command was run. All 482 frozen input
paths/hashes remain unchanged; the functional fixes remain independently resolved.

The two measured JVM class spans are 461.408/461.574s, with aggregate class costs
781.974/781.521s and outside-JVM wrapper costs 207.0208337/218.4828117s. Even an
idealized perfect two-worker schedule with unchanged measured class costs and zero
overhead gives 598.0078337s for the first run (only 1.9921663s theoretical margin)
and609.2433117s for the repeat. This is diagnostic arithmetic, not execution or
proof that scheduling can satisfy the budget. It does not justify a scheduling
change or blind retry. Existing architecture already amortizes independent
negative cases in RejectionBatch and shares compatible positive fixtures, while
fresh compiler-model isolation and real CLI/product runs preserve required coverage.
No removable predecessor gate or measured causal host/algorithmic bottleneck was
identified. Existing CPU/GC/I/O evidence supplies no definite cause.

R2-F1 remains OPEN: the required sub-600 clean completion is absent; necessary
coverage measured 668.4288337 and680.0568117s, respectively 68.4288337/80.0568117s
over 600. Prior 550.80038s validates obsolete inputs. Preserve current candidate
manifest 3516018f8c04340bf7596acda688350b9598e82e0192dd40918d2ef535a1d26f and
frozen input manifest 31bc2642f72792a1b1dafe0ce196cd22aa4c2b96e63a3aea906bbeb9da5dfd56;
only authorized status/evidence Markdown differs after review. Evidence arithmetic
is in round2-final/bounded-followup-diagnosis.json. Keep the plan open under the
project policy; return for final round 3 only when concrete diagnosed correction
and matching required validation address the gap. No completion/approval/closure
or commit is claimed.


## 2026-11-18 explicit user-requested host-recovery rerun

The user requested one further suite run to check whether host performance had
recovered. No code/build/fixture/config/deadline/coverage changed. On Windows 11
10.0.26200, Temurin 25.0.4.1+1-LTS and Gradle 9.2.1, from ceylon-fenix:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Wrapper-to-exit **681.1850656 seconds**, exit **0**, UTC
2026-11-18T08:41:06.4855534Z–2026-11-18T08:52:27.7011222Z. New Gradle daemon startup
was included. All **27 actionable tasks executed** and all **382 tests passed**:
40 CLI / 233 JVM / 109 checker, zero failures/errors/skips. All 381 closed-M33 IDs plus
the existing M34 ID remain. Every participating test task ran freshly, including
real CLI and packaged-program executions.

**Timing validation remains OPEN**, 81.1850656s above 600. This is 12.7562319s slower
than the prior same-input 668.4288337s run and 1.1282539s slower than the same-input
680.0568117s repeat. Host recovery to the required timing was not demonstrated.
The older 550.80038s run used obsolete round-1 inputs: comparison only, not valid
completion for these fixes. No causal host explanation or approval is inferred.

All **482 frozen input** paths/hashes match before/after, including added/deleted
checks, SHA-256 31bc2642f72792a1b1dafe0ce196cd22aa4c2b96e63a3aea906bbeb9da5dfd56.
Production inputs remain unchanged from the independently verified round-2
candidate. Fresh staged resources match all 200 original streams and retained
native resource bytes. Evidence is build/m34-validation/host-recovery-rerun/:
environment/java version, command/log/completion, copied XML/counts/IDs/delta,
input inventories, packaged-retention and comparison.json. JVM aggregate 782.070s
is close to prior 781.974/781.521s. One requested run only; no automatic second
run or independent review, closure or commit. R2-F1 and plan remain OPEN.

## 2026-11-18 Astra High performance investigation

The user explicitly requested Astra High to investigate the increase from M33's
542 seconds to M34's approximately 680 seconds. This was investigation only:
no performance fix, production/build/test edit, coverage reduction, deadline
change, full completion retry, approval or closure. **R2-F1 remains OPEN.**

**Finding:** most of the increase is slower execution of existing JVM tests,
not the new stream workload. A compiler-code regression was not reproduced in
controlled comparisons: reconstructed M33 and current M34 performed alike on
the same ordinary inputs, including through real Gradle test workers. The
historical host/runtime change itself is still unproven; this result does not
exclude an interaction unique to the full suite.

### Historical wall time, with concurrency accounted for

Recomputed from retained completion JSON and XML timestamps/durations:

| Measurement (seconds) | Closed M33 | First M34 | Current recovery run |
| --- | ---: | ---: | ---: |
| Wrapper invocation through exit | 542.0012243 | 550.80038 | 681.1850656 |
| JVM first-class-start to last-class-end | 350.876 | 350.681 | 458.550 |
| JVM aggregate class time, overlapping workers | 568.143 | 575.082 | 782.070 |
| CLI class span | 118.347 | 120.022 | 125.451 |
| Checker class span | 57.027 | 59.650 | 68.737 |
| Residual outside those class spans | 15.7512243 | 20.44738 | 28.4470656 |

Thus M33 to latest adds **139.1838413s**: **107.674s** JVM span,
7.104s CLI, 11.710s checker and 12.6958413s residual. The residual includes
build/startup/reporting and intervals not represented by class XML; it is not
all compiler time. XML aggregate class seconds must not be added to wrapper
elapsed because two JVM workers overlap. Timestamps are UTC with millisecond
precision; wrapper stopwatch totals are the completion measure.

First M34's JVM span is actually 0.195s shorter than M33, despite one more test
and the filter/comprehension implementation. The latest stream class is only
2.235s above first M34 (26.040 versus 23.805s), while old unrelated families
account for most inflation. Only ScalarLowering, StreamCompilerTest and the
shared stream success/oracle changed between first M34 and current. The removed
admission fences execute on comprehension-specific paths. Source inspection
does not supply a mechanism for making unrelated bootstrap analysis 40% slower.

### Controlled code comparisons

Ignored evidence: `build/m34-validation/performance-investigation/`.
`setup.py` reconstructs all eleven JVM production Java files plus
VerifiedStreamUnit for three versions: closed HEAD M33, exact retained first-M34
candidate.patch, and current. It compiles isolated class directories without
editing the checkout or relying on the sibling. First/current source hashes
match their retained frozen manifests byte-for-byte (`snapshot-audit.json`).
All other compiler resources/dependencies are identical; their JAR hashes,
probe scripts and source audit are in `summary.json`.

Each compiler call still owns fresh models and outputs. All worker processes
use the same Temurin 25.0.4.1+1 JDK and 512 MiB heap ceiling. JDK, Windows 11,
Gradle 9.2.1 and 32-logical-processor Ryzen 9 5950X match retained environment
evidence. These are filtered diagnostic probes, never completion substitutes.

| Controlled probe | M33 | First M34 | Current M34 |
| --- | ---: | ---: | ---: |
| Two processes, eight ordinary generic/numeric compiles each, JFR profile enabled | 17.025680s | 17.161095s | 17.917417s |
| Same 28 Callable/GenericCallable tests, standalone JUnit, JFR profile enabled | 64.190437s | not run | 64.256936s |
| Same 31 Callable/CompilerPhase/GenericCallable tests, normal Gradle workers with isolated compiler overlay | 88.039600s | not run | 85.143684s |

All successful probes above passed. The first scratch source used an unsupported
generic constraint and was rejected in both workers; that failed setup probe is
retained as `current-pair-a` and excluded from timing comparisons. It was then
corrected to an already admitted ordinary generic source.

The real Gradle comparison uses the same ignored `snapshot.init.gradle` and
selectors, changing only `-PprobeSnapshot=m33` to `current`. All 31 tests passed
in each run. Class costs M33/current: Callable **35.345/33.759s**, phase tests
**7.458/7.428s**, GenericCallable **50.511/49.739s**. Current is slightly faster,
not 40% slower. The first scratch init-script compilation adds setup to M33's
wrapper total, so the class times are the stronger comparison. Class dispatch
was the same in this pair. Filtering changes assignment versus the full suite:
GenericCallable followed Callable in one worker, while the phase-test worker
finished early. Do not extrapolate these focused wall totals to full completion.

Reproduction from ceylon-fenix after setup (choose unused labels):

~~~powershell
python build/m34-validation/performance-investigation/setup.py
python build/m34-validation/performance-investigation/run.py current probe-current 2 8
python build/m34-validation/performance-investigation/family.py current family-current
python build/m34-validation/performance-investigation/gradle_probe.py gradle-baseline m33
python build/m34-validation/performance-investigation/gradle_probe.py gradle-candidate current
~~~

The scripts retain exact Java/Gradle argument arrays, outputs, JFR files, exits,
wrapper times and copied XML. This phase ran one suite/probe batch at a time.

### What profiling establishes, and its limits

JFR attributes about **87–89%** of the profiled real-family elapsed time to
`bootstrap.analysis`: analyzing the original 200 bundled sources with fresh
models. Current Callable/GenericCallable have 35.699/55.923s there, compared
with only 0.128/0.190s lowering and 0.940/1.375s javac. Execution samples are
principally original visitor traversal, member lookup, supertype computation
and substitution. The dominant bootstrap pipeline and imported model code are
unchanged between the versions. This locates current cost; it does not prove
which method became slower historically, because no equivalent historical
profile exists.

**Profiling is a material perturbation on this machine.** The same standalone
current family pair took 64.257s with profile settings and 52.157s without them;
the latter passed all 28 tests. These are single sequential observations, not a
statistical benchmark. Profiled durations cannot be treated as normal-worker
durations, and sampling hot spots do not measure historical time deltas.
Standalone JUnit also differs from Gradle's worker/classloader and assertion
setup; only compare like with like. A normal, unmodified Gradle 28-test pair
passed in **60.4981377s**, with class times **36.851/58.771s**. Both workers had
normal priority/full affinity and no active JFR recording when queried. No
JAVA_TOOL_OPTIONS/JDK_JAVA_OPTIONS override or global Gradle init.d script was
found. Current focused results vary from the retained full-suite class costs;
they do not demonstrate whole-suite host recovery.

### Bounded placement control and recommendation

Windows reports homogeneous Ryzen cores in two L3 groups, logical CPUs 0–15
and 16–31. There is no hybrid P/E-core explanation. Inspected Java processes
had no explicit process power-throttling setting. The investigation temporarily
restricted only newly created scratch/test worker processes to separate L3
groups; their exit removes that restriction. No machine power plan, Gradle file,
worker count, heap/deadline or persistent affinity was changed.

The initial profiled standalone placement result improved 64.257 to 53.679s,
but early affinity can also alter JVM processor-count ergonomics and profiling
perturbs the result. It is **not** proof of the historical cause. The final
control used the real production classpath, no external recording, the same 28
tests, two workers and unchanged JVM ergonomic counts (15 JIT compiler threads,
6 concurrent GC threads, 23 parallel GC threads, verified with VM.flags):
**60.498138s default versus 55.339756s split placement**, all 28 passed.
Callable changed 36.851 to 36.164s; GenericCallable 58.771 to 53.806s. This
single pair suggests placement sensitivity (5.158s / 8.5% wrapper improvement),
but does not establish a stable benefit, distinguish locality from other host
variation, or explain/recover the full 81-second budget gap.

**Recommended next bounded experiment, not an implemented fix:** if continuing
host diagnosis, repeat an unprofiled placement A/B/A on identical overlapping
existing families, recording actual class assignments, per-worker CPU/wall time
and JVM flags. Keep two isolated workers, all assertions and fresh models. Use
longer overlapping families only if necessary to reproduce the original
concurrent-worker inflation; run one batch at a time. Reversal is necessary
before calling the placement result causal. No coverage change or permanent
hardware-specific configuration is justified by this single control. Expected
benefit is presently only the observed focused ~5s, not a promised full-suite
recovery; nonportable affinity and JIT/cache effects are the main limitations.

If that does not yield stable recovery, a separate bounded optimization of the
measured bootstrap-analysis work is the appropriate compiler target. It would
need an explicit proposal and semantic validation; skipping analysis, sharing
mutable bootstrap models, enabling caches without lifecycle analysis, removing
tests or increasing the budget are not supported by this investigation.
Only after a concrete correction and affected checks should the candidate be
frozen and the required clean completion command run once, then independent
round 3. No additional full command was run here.

Final audit: **all 482 input hashes and the complete added/deleted inventory
match** the retained `31bc2642f72792a1b1dafe0ce196cd22aa4c2b96e63a3aea906bbeb9da5dfd56`
manifest. All retained full-run evidence is preserved. Only this investigation
record, development-feedback history and PLAN were amended; ignored probes and
normal build/test outputs are outside the candidate. No source/API/native or
coverage change, claimed sub-600 completion, review approval, closure or commit.

## 2026-11-18 follow-up: exact round-1 controls and flow-summary proposal

The user requested continued investigation, prioritizing the changes after round
1 and bringing elapsed time back down. Astra High retained ownership. No
production/build/test input changed during the investigation. The previous
report's limitations remain; this follow-up provides exact stream controls and
an actionable measured correction instead of another blind completion retry.

### Exact test/fixture and resident-worker controls

Reconstructed the first-round StreamCompilerTest, success.ceylon and expected.txt
from HEAD plus the retained candidate patch. All six old/current file hashes
match their respective frozen manifests. The existing first/current production
snapshots also match. Runs used JDK 25, 512 MiB, enabled assertions, no JFR or
affinity override, fresh outputs and ordinary JUnit assertions. Each stream
family was followed by five fresh ordinary compiles in the same JVM to detect
retained state or severe JIT/heap interference.

| Compiler / test class / fixture | 14-test family seconds | Shared success case seconds |
| --- | ---: | ---: |
| Exact first / first / first | 34.234680 | 5.222140 |
| First / current / first | 30.961234 | 4.698523 |
| Current / current / first | 32.130538 | 4.598056 |
| Exact current / current / current | 32.007696 | 4.864388 |

Every run passed all 14 cases. The directly comparable shared success case adds
only 0.266s with the larger fixture; whole-family variance is larger. Post-current
sentinels were 1.21–1.28s versus 1.30–1.48s after exact first, with no retained
slowdown demonstrated. Current code with obsolete first tests is deliberately
not asserted equivalent: that old negative list contains the two invalid
admission fences removed by review. The cross-controls use current test assertions
with the admitted old positive fixture instead.

The shared fixture has exactly two source consumers: this JVM API case and the
CLI stream classes/JAR/transactional case. Reconstructed first/current compiler
JARs and resources ran that complete real CLI case in **14.081255/14.101511s**,
both passing, including classes, JAR, jdeps and publication/failure checks.
The positive fixture is compiled once in each consumer; the CLI's existing-output
retry fails before recompilation. No unrelated JVM family reads the fixture.
There is no static stream-test state, and its CLI compiler/program subprocesses
exit. Retained full-run timestamps put StreamCompilerTest last in the JVM task,
after the earlier unrelated-family slowdown. These facts and controls do not
support expanded stream tests accounting for approximately 130 extra seconds.
They do not identify the historical host/runtime event.

Evidence: `build/m34-validation/performance-investigation/followup/stream-*`,
`cli-first`, `cli-current`, and their setup/runner sources. All tests, assertions,
fixtures and rejection boundaries remain in production unchanged.

### Measured repeated analysis and the selected correction

Low-overhead phase counters (separate from ordinary timing controls) locate
**13.239895 of 27.185423 seconds** of bootstrap analysis in SpecificationVisitor
over 15 ordinary compiles. It walks the unit for every declaration and repeatedly
rescans unchanged statement structure and block endings. The selected scratch
prototype shares only derived structural facts within one unit's final flow pass:
last/identity-set of continues, return-or-throw, and return-or-throw-or-break.
Every original per-declaration semantic visitor still runs, in the same order.

Counted one compile: **201 units** (200 bootstrap plus user), **5,152 declaration
visitors**, **310,749** continue requests but **1,807** scans, **304,749**
return/throw requests and **212,357** return/throw/break requests but only **1,131**
computations of each. Identity-keyed summaries are discarded after the unit's
flow pass. No mutable model/AST/result is reused between compiler calls, no
global cache/TypeCache change, no semantic-pass or test exclusion.

Host/runtime variation remained substantial: unchanged separate-process batches
measured 30.216 and 20.941s. A member-lookup predicate reorder initially appeared
32% faster but failed reversal attribution; it is not selected. A narrow lexical
scope-pruning prototype measured only about 7% and would require more semantic
proof; it is not selected. No production code contains either experiment.

The selected structural-summary result is based on **alternating baseline and
prototype in one JVM**, separate compiler classloaders, fresh models and outputs,
both AB/BA orders, three warm-up calls per compiler followed by seven measured
calls. No recording or affinity override. Exact means:

| Order | Baseline wall / CPU seconds | Prototype wall / CPU seconds | Wall / CPU reduction |
| --- | --- | --- | --- |
| Candidate first | 1.192981 / 1.127232 | 1.000502 / 0.955357 | 16.13% / 15.25% |
| Baseline first | 1.464159 / 1.383929 | 1.171480 / 1.120536 | 19.99% / 19.03% |

The latter run records GC: baseline 282ms versus prototype 258ms over all seven
measured calls, far smaller than the approximately 2.05s wall saving. This supports
an algorithmic improvement despite host variation. This is not a prediction that
the full clean suite is already below 600 seconds. Continue-only summaries gave
12.02%; adding unchanged block-ending computations produced the selected result.

### Correctness evidence and handoff

The prototype passed **151 fresh Gradle tests** (109 complete checker tests plus
42 JVM Callable/GenericCallable/Stream tests), zero failures/errors/skips, exit 0,
**99.6833987s** wrapper through exit. Both test tasks executed, with 14 other tasks
up-to-date; this was focused incremental evidence, not clean completion.
Real stream execution, original bodies, bootstrap freshness and state restoration
remain checked. Fifteen additional public-checker comparisons give identical
success and complete diagnostics, including codes/locations, for defaults and
capture, conditional assignment, multiple declarations, nested continue/break,
return/throw, constructors/shared initialization, refinement, switch and loops.

SpecificationVisitor and the interleaved SelfReferenceVisitor do not rewrite
AST structure/type models; they add diagnostics and update their own visitor
state. The memoized queries read unchanged shape and already-resolved constant/
nonempty types. Every semantic check still runs. Exceptions propagate and do not
produce cache entries. See the full lifetime and identity argument and exact
implementation boundaries in the [implementor handoff](../../specs/034-flow-analysis-performance-handoff.md).

Exact tested two-file patch: `followup/proposed-flow-facts.patch`; before/prototype
hashes: `prototype-files.json`; sources: `performance-investigation/flow-facts/`.
Raw timing/CPU/GC: `facts-alternating-a/`, `facts-alternating-b/`,
`alternating-summary.json`. Counters: `counted-once/`. Correctness evidence:
`facts-families.log/json`, `facts-families-xml/`, `facts-family-counts.json`,
`DiagnosticProbe.java` and `diagnostic-equivalence.log`.

Retained failed scratch setup attempts are excluded from results: the initial
empty-family benchmark had no JUnit summary; an initial lexical-guard Java compile
failed, so its `lexical-a` label actually ran baseline classes. Both were corrected
only in ignored scratch. No failed production test was disabled or removed.

Next is Sol implementation of the selected bounded correction, provenance and a
compact behavior regression, then actual-production affected checks and one
frozen clean completion command. Independent Astra Medium round 3 follows matching
evidence. All 482 input hashes and added/deleted inventory remain unchanged at
investigator handoff. R2-F1 remains OPEN; no completion, approval, closure or commit.


## 2026-11-18 production flow-facts correction

The user authorized continued investigation and reducing validation cost. The
selected two-file structural optimization is implemented in SpecificationVisitor
and SemanticPipeline. All declaration visitors and semantic checks remain. The
per-unit owner is created after hierarchy/control-flow prerequisites, shared only
inside that unit's declaration loop, and cleared/closed on normal or exceptional
exit. Default SpecificationVisitor still creates private fresh facts. Cross-unit
and closed reuse are rejected. Continue summaries hold the last Continue plus
an unmodifiable identity set, preserving original declaration/nested-loop scan
exclusions and exception handling. Both recursive termination bodies compare
text-identically to original after method renaming/newline normalization; false
is memoized distinctly from absence and exceptions never publish cache entries.

Added two checker regressions: exact nested continue/break/return/throw/constant/
switch definite-assignment diagnostics across multiple declarations, units and
repeated checks; and actual unit/closed lifetime rejection with the default API
remaining usable. IMPORTS records the significant imported Java adaptation; all
Ceylon/native sources and original-source/body credit remain unchanged.

Production-focused validation passed 165 tests (111 entire checker plus 54 JVM
Callable/GenericCallable/Loop/Stream), Gradle-reported 1m56s, no failures/skips.
The initial TypecheckerTest-only run also passed. Fifteen provided differential
cases now match complete success/diagnostic text/location/code between retained
baseline and actual production compiled classes, not the prototype overlay.
Evidence is flow-facts-validation/focused/, structural-body-proof.json and
diagnostic-probe/output.log. No declaration pruning, shared model reuse, test
coverage reduction, deadline or concurrency change. Final inputs are freezing
for one required timed clean completion; timing acceptance is still unproven.


### 2026-11-18 optimized frozen completion — ready for final review

The required clean offline command on the final frozen flow-facts candidate:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

**477.57949 seconds**, exit **0**, UTC 2026-11-18T10:04:16.0926664Z–
2026-11-18T10:12:13.7020143Z; **122.42051 seconds below 600**. All 27 actionable tasks
executed. Windows 11 10.0.26200, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1; unchanged
worker/heap/deadline/coverage policy, no scratch overlay in completion.

| Module | Fresh tests | Failures/errors/skips |
| --- | ---: | --- |
| CLI |40|0/0/0|
| JVM |233|0/0/0|
| Typechecker |111|0/0/0|
| Total |**384**|**0/0/0**|

All 382 previous IDs and coverage remain, including all 381 closed-M33 IDs. Only
`TypecheckerTest.nestedFlowFactsPreserveDeclarationDiagnosticsAcrossUnitsAndChecks()`
and `TypecheckerTest.structuralFlowFactsRejectCrossUnitAndClosedReuse()` are added.
Real CLI/classes/JAR runs execute freshly. All 482 input paths/hashes match before/
after, including added/deleted checks; SHA-256
`099d0867a50409fe886953ef0d1c85f1aaa29bc212f2fb87facdf28dd171048f`.
No code/build/test/fixture input changed during or after completion.

Current elapsed is 203.6055756s below the prior same-M34 681.1850656s recovery run
and 64.4217343s below historical closed-M33 542.0012243s, with three more tests than
M33. Full-run differences include host variation; historical cause remains
unknown. The controlled investigator same-JVM measurements separately establish
the structural-query benefit. No claim that all historical slowdown was caused
by M34 or all observed saving is attributable to this patch.

Evidence in build/m34-validation/flow-facts-validation/: full command/log/completion,
XML/counts/full IDs/delta, before/after inventory, focused 165-test XML, 15-case
exact diagnostic comparison, unchanged recursive-body proof, source/native/
packaged audits and timing comparison. All 200 original streams match HEAD/pinned
upstream and staged bytes; 115 native descriptors retain 110 unchanged/five earlier
adaptations. The imported Java adaptation is documented, not source-body credit.
Source credit remains 46/27/five; no Ceylon/API/native source change.

Supplemental retained product replay has 156 exact stdout lines, empty stderr,
exit 0 as classes and runnable JAR under java.base, jdeps java.base. Its generated
Program.java and source-map.tsv are byte-identical to pre-optimization round2
product. One original filter signature Java line 1948 and producer $producer26 Java line 1638,
original maps 445/477 and Finished-before-payload-before-guard remain verified.
No extra original bodies, Category stub, public runtime ABI or new dependency.

This supplies current-input timing evidence for R2-F1, **pending independent
round 3 verification** of the new optimization and entire accepted M34 scope.
No independent approval, milestone closure or commit is claimed. All earlier
failed-budget runs/investigation/review evidence remain preserved. See the
[final review handoff](../../specs/034-lazy-filter-review-handoff.md).


## 2026-11-18 independent review — round 3 of 3

**APPROVED — no actionable findings.** R1-F1/R1-F2 remain resolved and R2-F1
is independently resolved by matching current-input completion below 600 seconds.
Phase: **awaiting user closure**. Review approval does not authorize closure or
commit; neither was performed. This is the final round of the default three.

### Candidate and completion verified

Before review-status edits all **835** tracked/unignored candidate paths, sizes
and hashes matched flow-facts-validation/candidate-files.json, SHA-256
`08a5653df10aa11fd988b3d748bae6901d78e7bdeeddcdf42d25cbe448afe189`.
All **482** frozen production/build/test/fixture/license paths and hashes match
before/after and current inventory, including added/deleted detection, manifest
`099d0867a50409fe886953ef0d1c85f1aaa29bc212f2fb87facdf28dd171048f`.
Independent comparison against reviewed round 2 found exactly the three expected
new inputs: SpecificationVisitor.java, SemanticPipeline.java and TypecheckerTest.java.
The prior filter implementation, admission fixes, build configuration and shared
fixture inputs remain unchanged. The added performance handoff is Markdown.

Reused the matching required clean offline completion: **477.57949 seconds**, exit
0, all **27 actionable tasks executed**, **122.42051 seconds below 600**. Verified
completion/log and independently counted copied XML: **384 passing tests** (40 CLI /
233 JVM / 111 checker), zero failures/errors/skips. Independently compared complete
ID sets: all 382 previous tests retained, exactly two checker regressions added.
Windows 11 / Temurin 25.0.4.1+1-LTS / Gradle 9.2.1 and worker/deadline policy match
the recorded environment. No full suite rerun was required or performed in review.
Earlier over-budget runs remain historical; acceptance uses these current inputs.

### Structural-flow semantics and lifetime review

Inspected the new diff and surrounding flow code, AnalyzerUtil condition/nonempty
queries, SpecificationVisitor/SelfReferenceVisitor and orchestration. The two
recursive termination bodies were independently compared with HEAD and are
text-identical after extracting the renamed methods and normalizing newlines.
Only memoizing wrappers changed. Cached false is distinct from absence; null
continues to return false; thrown computations do not publish a successful entry.
The original blockEndsInBreak conjunction remains intact.

The continue scan preserves declaration/while/for boundaries, traversal order and
nested exception handler. Its last node and identity set are independent of the
checked declaration. Testing the current non-null olc for identity membership is
equivalent to the old found flag, including multiple continues and a null olc;
all lastContinue/lastStatement and outer-loop updates remain unchanged. Completed
summaries expose an unmodifiable identity set with no retained mutable visitor.

Fact creation occurs after hierarchy/control-flow prerequisites, inside each
unit's final-flow loop. Every declaration's SpecificationVisitor and applicable
SelfReferenceVisitor still executes in its original order. These passes do not
rewrite the AST/type properties queried by the summaries; declaration-specific
flow state is not cached. try-with-resources clears all maps/root on success or
exception; no static, cross-unit or cross-invocation fact owner exists. Root/Unit
identity and closed-state guards reject misuse; the existing constructor owns
fresh facts. Header and significant imported-Java adaptation provenance are retained.
No semantic pass pruning, source/API/native change or source-credit increase.

A focused review-only harness against the **current staged JARs** exercised an
uncovered failure/lifetime seam: identity membership and last-node order across
two continues; one scan for repeated identity; immutable exposed set; false cached
for both termination helpers; sentinel failures leave no continue or termination
cache entry; close clears every map and root; subsequent access rejects. All passed,
exit 0, empty stderr. Command and source are in review-round3/FlowFactsReview.java
and structural-verification.json. This uses private reflection for inspection,
not a new production API, maintained test gate or implementation change.

Reviewed the two new maintained diagnostic/lifecycle regressions, 165-test focused
evidence and 15-case full diagnostic comparison. Coverage includes multiple
tracked declarations, nested loops/continue/break, return/throw/switch, adjacent
units/repeated checks and misuse guards; existing suites cover constructors,
refinement, defaults, captures and real execution. Prototype interleaved timing
supports the optimization rationale separately from final acceptance. No claim is
made that this identifies the historical host variation or explains all elapsed
savings.

### M34 preservation and execution

Reused earlier independent functional review for identical filter inputs and
rechecked the accepted scope against the final delta. Independently verified 200
current Ceylon streams against HEAD, matching pinned audit hashes and staged JAR
entries; native resources remain unchanged from HEAD with 115 descriptors and
110 unchanged/five prior adaptations. Current replay compiler JAR hashes match
staging. Re-executed both retained classes and runnable JAR under java.base:
exact **156-line stdout**, empty stderr, exit 0. Generated Program.java and
source-map.tsv are independently byte-identical to reviewed round 2. The genuine
single original filter body, source maps 445/477, deferred regions, Finished/null
ordering and both fixed admission seams remain covered without new source changes.
Source credit remains **46 bodies / 27 complete unchanged files / five intact
selected-body files**. No Category executable credit/public runtime ABI expansion.

### Review state and closure boundary

Independent evidence is under ignored flow-facts-validation/review-round3/:
inventory.json, retention-product.json, structural-verification.json, verify.py
and FlowFactsReview.java; driver scripts are review-round3.py/review-retention.py.
Only review/status Markdown changed after verified candidate matching; the four
amendments are recorded in review-round3/documentation-delta.json. Original complete
and frozen manifests remain unchanged and all frozen inputs still match.

All findings are resolved. Await explicit user closure/commit authorization.
Before any authorized closure, verify this approved candidate and the recorded
review-document amendments again; no further implementation work is required by
this review.


## 2026-11-18 milestone closure

The user explicitly authorized **“Close and commit M34.”** after independent
round-3 **APPROVED — no actionable findings**. M34 is closed within
[spec 034](../../specs/034-lazy-filter.md), including the measured structural-flow
performance correction. No production/build/test/fixture/license input changes
were made for closure.

Before recording closure, verified all **835 reviewed candidate paths**, sizes
and hashes against manifest SHA-256
`08a5653df10aa11fd988b3d748bae6901d78e7bdeeddcdf42d25cbe448afe189`.
All **482 frozen inputs** match before/after/current inventories, including
added/deleted detection, SHA-256
`099d0867a50409fe886953ef0d1c85f1aaa29bc212f2fb87facdf28dd171048f`.
Only the four authorized review/status Markdown amendments differed; all match
the review-recorded current hashes. Reconstructed approved document bytes from
the retained candidate patch and matched their approved hashes, then inspected
normalized deltas: final review evidence/APPROVED and awaiting-closure status only.
No unexplained drift or unrelated work. Exact proofs, reconstructed bytes, review
amendments and closure/staged manifests are retained in
`build/m34-validation/flow-facts-validation/closure/`.

Reused the matching clean offline completion, **477.57949 seconds**, exit **0**,
all **27 actionable tasks executed**, **384 fresh tests** (40 CLI / 233 JVM / 111
checker), zero failures/errors/skips, all 382 earlier IDs retained. No suite rerun
is needed for identical reviewed inputs. Final independent review verified that
result, fact purity/lifetime/exception/cache behavior, the two admission fixes,
all original-source preservation and both exact 156-line classes/JAR products
under java.base. All findings are resolved.

Source credit remains **46 bodies / 27 complete unchanged files / five intact
selected-body files**. All 200 Ceylon streams and 115 native descriptors retain
110 unchanged/ five prior adaptations; original filter remains one unchanged body.
No full Iterable/runtime closure, broader domains, new library API, native
adaptation or successor milestone is implied. The imported Java flow-summary
adaptation remains documented in IMPORTS. Closure changes only authorized
status/evidence Markdown. Staging verifies the complete path inventory and every
implementation input against the reviewed candidate before commit; no ignored
scratch or unrelated file is included.
