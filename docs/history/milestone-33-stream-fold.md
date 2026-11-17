# M33 — stream fold investigation and proposal

## 2026-11-17 investigation at closed M32

**Phase: proposed, awaiting scope approval.** User requested investigation only
using milestone-workflow current role defaults. Astra High investigated without
further delegation. Baseline is clean `c1a2031` (M32 closure). No production,
build or test inputs were changed, no suite was run, and no commit was made.
Only proposal/status Markdown and ignored scratch probe artifacts were written.

Recommend [spec 033](../../specs/033-stream-fold.md), **original Iterable.fold
with exact generic member substitution and retained values**. The
[implementation handoff](../../specs/033-stream-fold-implementation-handoff.md)
is conditional on approval. It is one bounded capability delivery: a result
type independent of the element, opaque generic accumulation, binary callbacks,
real virtual refinement and explicit fully closed method references. It adds
one original body, not a complete Iterable implementation.

### Candidates and dependency trace

| Candidate | Actual source dependencies and observable result | Relative cost and next value |
| --- | --- | --- |
| **Recommended: original fold** | Iterable lines 520–532: method Result parameter, required initial value and `Result accumulating(Result,Element)`, mutable Result local, existing for traversal and callback call. Numeric/text/reference accumulation over M32 producers, including empty and nullable data, is directly useful. | Medium compiler work: generic method variables and alpha-matched refinement, binary functional parameter and exact closed bound adapters. Reuses source iteration/boxes/Finished; no new collection, reification or runtime subsystem. Opens later generic map/scan/reduction member work. |
| Original longerThan/shorterThan, alone or bundled with fold | Lines 203–231 use existing Integer counters, ++, comparisons, early return and for. Bounded length tests can stop on infinite streams. Both current calls typecheck but are unselected backend members. | Low implementation risk, two bodies, but no missing generic prerequisite. Bundling does not strengthen fold's closure. Excluded from the smallest coherent recommendation; useful independent follow-up. |
| Original first/last/getFromFirst/find/findLast/max and reduce | first/max/reduce use `assert (is Absent null)`; most return optional Element. find/findLast additionally use Element&Object and combined exists/predicate conditions. reduce introduces a second method parameter plus `Result|Element|Absent`, not just fold's opaque Result. last calls first and traverses again, so a rewrite risks changing observable iteration. | Wider optional scalar/result-union and condition/assertion work. Some reference-only slices could be small, but preserving every M32 scalar element plus original behavior is less bounded than fold. Useful after optional-result/type-test policy. |
| Lazy map/filter | map has generic Result and a comprehension; filter has a conditional comprehension. Their original bodies must produce lazy independent iterators and capture receiver/callback lifetimes. | Higher: generic members plus comprehension state-machine/anonymous producer construction and lazy evaluation. Strong follow-on to fold, but would combine two major new mechanisms now. |
| Native sum/product/min/max and first-class ranges | JVM sum/product specialize with Integer/Float switch tests, reified Value assertions, nonempty input; sum also needs StringBuilder. JVM min/max additionally test NaN and chained conditions. Range reaches nonempty Sequence/List, Span/Measure and broader protocol/type tests. | M32 removed traversal as one blocker, not these others. Substituting JDK reducers or selecting only convenient branches would not execute original bodies. Larger than next bounded member capability. |
| Entry, numeric parse/format and native text | Entry reaches tuples, general equals/hash/stringify and generic classes; numeric helpers require String/Character access, runtime limits, ParseException and builder/default behavior. | Valuable independent directions with less benefit from M32's new boundary. Original source dependencies remain broader than a small getter/JDK wrapper might suggest. |

Read current AGENTS/PLAN/development guide; M32 spec/handoff/history and final
closure summary; the original Iterable/sum/product/min/max resource bodies;
VerifiedStreamUnit, ScalarLowering type/member/refinement/callable paths and
StreamCompilerTest; M16 generic-callable contract; earlier numerical/library
reuse analysis and reference-only sibling PROJECT_OVERVIEW. Older investigation
failures describe their historical baseline, not current compiler behavior.

Current backend inspection identifies specific seams: generic member methods
are prohibited in `function`; inline functional parameters are unary; generic
retained references only accept top-level BaseMemberExpression; generic argument
admission excludes scalar/nullable actuals outside selected protocols; and actual
method type parameters require alpha-substitution rather than plain identity.
These support a shared bounded source-member capability instead of an intrinsic
that recognizes the spelling fold. No whole-runtime import is needed.

### Executed bounded probes

Environment: Windows development checkout, Temurin `25.0.4.1+1-LTS`; existing
closed-M32 compiler staged in `cli/build/parser/lib`. No Gradle or full-suite
invocation. All command arrays, exact source/streams and elapsed times are in
ignored `build/m33-investigation-c1a2031/`, via `probe.py`, `results.json`,
`override-probe.py`, `override-results.json` and `provenance.json`.

| Probe | Observed frontend | Observed backend/run |
| --- | --- | --- |
| `fold.ceylon`: spec program with Integer/String/String? result, explicit retained fold<Integer>, empty identity | exit 0, 3.115599 s, empty stderr | compile exit 1, 2.907431 s, empty stdout; located `QualifiedMemberExpression` rejection at 10:8; no output directory |
| `member.ceylon`: ordinary generic interface default, actual override, retained `marked().combine<Integer>`, Integer/String uses | exit 0, 2.918858 s | compile exit 1, 2.931823 s; located generic-member ban at 2:2, refinement-substitution rejection at 6:2 and navigation rejection at 10:17; no output |
| `override.ceylon`: actual `fold<Answer>`, original parent Result name differs; inferred direct call and explicit retained fold<Integer> through `{Integer*}` view | exit 0, 3.032433 s | compile exit 1, 2.983319 s; located inherited-runtime-member refinement rejection at 4:2 and member-use rejection at 8:8; empty stdout/no output |
| `length.ceylon`: longerThan/shorterThan on same producer | exit 0, 2.955431 s | compile exit 1, 2.890858 s; located unselected member rejection at 8:25; empty stdout/no output |
| `control.ceylon`: existing size and direct for over same Numbers(3) | exit 0, 2.960470 s | compile exit 0, 3.312427 s; java.base-only run exit 0, 0.168468 s, exact stdout `3\n1\n2\n3\n`, empty stderr |

The control confirms a working staged compiler and producer independently of the
new failure. The fold oracle and ordinary generic-member runtime behavior remain
**unexecuted proposals**. No handwritten Java prototype is presented as Fenix
execution. The ordinary generic-member probe uses an explicit method-owned Result
result (not an inferred result or a generic owner), with the following source:

~~~ceylon
interface Accumulator {
    shared default Result combine<Result>(Result initial,Integer next,
        Result accumulating(Result partial,Integer element))=>accumulating(initial,next);
}
class DefaultAccumulator() satisfies Accumulator {}
class IdentityAccumulator() satisfies Accumulator {
    shared actual Result combine<Result>(Result initial,Integer next,
        Result accumulating(Result partial,Integer element))=>initial;
}
Accumulator marked() { print("receiver"); return DefaultAccumulator(); }
shared void run() {
    value retained=marked().combine<Integer>;
    print(retained(2,3,(Integer a,Integer b)=>a+b));
    Accumulator special=IdentityAccumulator();
    print(special.combine<Integer>(2,3,(Integer a,Integer b)=>a+b));
    print(DefaultAccumulator().combine<String>("v",3,(String a,Integer b)=>a+b.string));
}
~~~

Its proposed stdout is `receiver\n5\n2\nv3\n`. Source line breaks above are
formatted for readability; the probe table's locations refer to the exact scratch
file. The alpha-renamed original-fold override source is:

~~~ceylon
class Empty() satisfies Iterator<Integer> {
    shared actual Integer|Finished next()=>finished;
}
class Override() satisfies {Integer*} {
    shared actual Iterator<Integer> iterator()=>Empty();
    shared actual Answer fold<Answer>(Answer seed,
        Answer accumulating(Answer previous,Integer element))=>seed;
}
shared void run() {
    {Integer*} values=Override();
    print(values.fold(42,(Integer a,Integer b)=>a+b));
    value retained=values.fold<Integer>;
    print(retained(43,(Integer a,Integer b)=>a+b));
}
~~~

Proposed stdout is `42\n43\n` with no iterator/callback execution. Reproduce the
observed checks from ceylon-fenix using a fresh scratch output:

~~~powershell
$probe = 'build/m33-investigation-c1a2031'
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$probe/fold.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$probe/fresh-fold-out" "$probe/fold.ceylon"
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$probe/override.ceylon"
java -cp 'cli/build/parser/lib/*' cli/typecheck.java "$probe/member.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out "$probe/fresh-member-out" "$probe/member.ceylon"
java --limit-modules java.base -cp "$probe/control-out/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

One focused whole-stream comparison verified Iterable.ceylon equal in Fenix
resources, staged typechecker JAR and upstream Git revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`: 71,556 bytes, SHA-256
`444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`.
Upstream was read explicitly with git show for provenance, never as a compiler
or build input. This is one-stream planning evidence, not a fresh all-200 audit.

### Approval and validation boundary

Approval is requested for fold only, with bounded ordinary generic member
transport/refinement, exact closed result applications over the M32 element
domain and retained closed references, using one erased implementation plus
private matched adapters. No original API/source/native adaptation, additional
dependency or reusable public ABI is requested. Broader member generics and
other candidates remain separate. Current phase is investigation; no independent
implementation review or closure is claimed.

Current source credit remains **44 bodies / 27 complete unchanged files / five
intact selected-body files**, plus Binary's separately counted default expression.
Successful M33 would add **one body, zero complete files and zero selected-file
additions**, targeting **45/27/five**. Iterable is still partial; Category has zero
executable credit. Existing 115 native descriptors/accounting remain unchanged.

M32's accepted clean suite was 377 fresh tests (40 CLI/228 JVM/109 checker),
543.3663655 s, exit 0; this is historical evidence and was not rerun. Headroom to
600 s is **56.6336345 s**. New suite cost is unmeasured. The future implementor
must extend combined stream/callable/CLI fixtures, freeze final inputs and run one
timed clean offline completion per development policy, under 600 s, retaining
all prior IDs/coverage. No predecessor gate, exclusion flag or deadline increase.
Record actual costs in feedback history; necessary over-budget coverage leaves
completion open. Independent review can reuse evidence for identical inputs.

Documentation verification: all 292 local link targets in the five changed
planning/status files exist. The spec acceptance source matches the successfully
typechecked scratch source apart from whitespace; all four rejected output
directories remain absent. `git -c core.whitespace=cr-at-eol diff --check` passed.
Working-tree inventory contains only PLAN, history index, this history, spec and
handoff Markdown; scratch scripts/results are ignored. No implementation or
suite validation claim is made for this planning phase.

## 2026-11-17 approval and implementation

The user approved spec 033 with **“Approve proposed M33”**. Phase: implementation
validation; independent round 1 is pending. Baseline is
`c1a2031dba1b73c5a9c31c5d570ca6761b50ddf0`. Accepted scope is unchanged; approval
does not include closure or commit.

The bounded structural member capability binds method T separately from owner
Element, alpha-substitutes actual refinement parameters, and reuses virtual erased
slots and recursive matched callable adapters. Fold is demand-selected separately
from M32 defaults. Its real mutable accumulator/for/callback/return body is emitted
once across E/R applications. No library/native implementation was changed.

Direct calls contextually construct inline lambdas with exact checked input
positions and expected result, admitting the approved String-returning lambda at
a String? result. Stored callable variance conversions remain rejected. Retained
methods require explicit closed arguments and save the receiver once.

Focused editing: exact five-line oracle and ordinary/Iterable alpha-renamed actual
witnesses passed first. The first Stream/GenericReference family run finished
50 tests, one new IR-location assertion failure, in 113 s; declaration locations
start at documentation line 496, rather than signature line 521. An accidental
concurrent retry failed to delete the active binary report, providing no evidence.
The active worker was inspected with jcmd and was progressing in javac. Later
suites ran sequentially. Malformed singleton probe syntax was removed from the
backend batch; opaque T equality moved to the frontend-error batch. These were
fixture categorization corrections, not disabled compiler failures.

Final focused Stream family: **13 tests, exit 0, 27 s**. Checker StreamProtocol:
**2 tests, exit 0, 5 s**. Coverage includes precision/wrapping, Float -0/NaN,
Byte/Boolean, nullable text/object transitions, distinct E/R, empty identity,
0/1/3-element evaluation traces, retained transport/capture, actual bypass,
exception propagation and unsupported unused declarations. Full completion is
pending at this checkpoint.

Reproducible final focused commands (Gradle-reported durations above, not timed
completion evidence):

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' --offline --console=plain
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' --offline --console=plain
.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain
~~~

Before the one completion run, `build/m33-validation/freeze.py` verified all 200
original streams against HEAD and upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`, and all 115 native descriptors with
110 unchanged/five adapted bodies. Explicit sibling Git reads only establish
provenance; no build/runtime source is read from that checkout. The **482-input**
frozen implementation/build/test/fixture/license manifest is
`build/m33-validation/inputs-before.json`, SHA-256
`aa84607557074c4916be7e33e7e5ae807e307cc2f666c3f4083de6b38cf289de`.
No code/build/test/fixture input changes are permitted after this freeze.

## 2026-11-17 first frozen completion and callback spelling correction

First candidate completed the exact clean offline command in **554.8566323 s**,
exit **0**, UTC 20:08:52.6039798Z–20:18:07.4664735Z. All 27 actionable tasks ran;
381 fresh tests passed (40 CLI / 232 JVM / 109 checker), zero failures/errors/skips.
All 377 closed-M32 IDs and all 482 frozen input hashes were retained, including
added/deleted path checks. Packaged retention matched all 200 streams and native
resources. Evidence is preserved under `build/m33-validation/initial-candidate/`.
This result is superseded for the final candidate, rather than reused after code
changes.

Read-only review identified an equivalent spelling gap within accepted structural
callback scope: `T(T,Integer) accumulating` typechecked but received a backend
located domain rejection (exit 1, empty stdout, no fresh output). Exact source,
commands/streams/timings are in `callable-spelling-probe.json`; frontend exit 0 in
2.9627819 s, backend exit 1 in 2.8079089 s. The coordinator confirmed that this
spelling belongs to the accepted non-generic required callback contract.

The correction recognizes callback positions through their checked full Callable
type and finite required tuple, retaining one/two inputs and the same fixed/T
domain. Generic/void callbacks, variadic/defaulted tuples and nested unsupported
types remain rejected. Refinement comparison now uses parameter full types after
alpha substitution, covering functional/value spellings in both directions. The
existing ordinary-member family adds unary and binary value-spelled callbacks,
alpha-renamed actuals and retained dispatch. One optional-tuple rejection was
placed separately because its DefaultedType syntax rejection short-circuits the
semantic batch; all other batch causes remain independently observable.
A new frozen completion is required for these changed code/test inputs.

The corrected Stream family passes **13 tests, 25 s, exit 0**. Three affected
GenericReference positives (original Ordinal/Enumerable defaults, numerical
protocol acceptance, Binary retained/native views) pass **3 tests, 8 s, exit 0**:

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest.originalOrdinalAndEnumerableDefaultsExecute' --tests '*GenericReferenceCompilerTest.numericalProtocolsAcceptanceExecutes' --tests '*GenericReferenceCompilerTest.binaryRetainedDefaultsAndNativeViewsExecute' --offline --console=plain
~~~

Final input freeze: 482 paths, SHA-256
`dd9b797e928fe78bd36abe0a298b000779a25a434a3ec572d20c60bf75103ae8`.
All 200 source streams and 115 descriptors were verified again. The final clean
completion started at 2026-11-17T20:21:49.7209546Z; no production/build/test/fixture
input is changed after this freeze.

## 2026-11-17 final candidate ready for independent review

**Phase: ready for independent review round 1.** Final clean completion:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Wrapper-to-exit **542.0012243 s**, exit **0**, UTC
2026-11-17T20:21:49.7209546Z–2026-11-17T20:30:51.7421731Z. All **27 actionable tasks executed**, including
fresh CLI/JVM/checker tests, regeneration and compiler staging. Windows 11
10.0.26200, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1; worker bounds and deadlines
unchanged. **57.9987757 s below 600 s**.

| Module | Fresh tests | Failures / errors / skips |
| --- | ---: | --- |
| CLI | 40 | 0 / 0 / 0 |
| JVM | 232 | 0 / 0 / 0 |
| Typechecker | 109 | 0 / 0 / 0 |
| Total | **381** | **0 / 0 / 0** |

All 377 baseline IDs remain; four added JVM IDs are
foldEffectsEmptyIdentityAndRetainedTransport,
m32OnlyProgramsDoNotSelectFold, ordinaryGenericMembersAndAlphaRenamedOverrides,
and originalFoldExecutes. Existing stream original-map, failure and rejection
cases and real CLI classes/JAR/transactional family were extended. No existing
behavior family, ID or required execution was removed. Frozen before/after
manifests are identical including added/deleted inputs: **482 paths**, SHA-256
`dd9b797e928fe78bd36abe0a298b000779a25a434a3ec572d20c60bf75103ae8`. No implementation inputs changed after freeze.

Evidence lives in `build/m33-validation/`: completion/log/counts, copied XML,
complete test IDs/delta, before/after and all-file candidate manifests,
source/native/packaged retention, exact callback-spelling probe and generated
source/map inspection. `initial-candidate/` preserves the superseded successful
381-test run and its own input hash; final evidence is at root.
All **200 original streams** equal HEAD and pinned upstream and fresh staged
JAR bytes; all **115 native descriptors** retain 110 unchanged/five previously
adapted bodies and packaged resources. Build/runtime inputs are independent of
the sibling legacy checkout; explicit Git provenance reads are separate.

Supplemental retained-artifact replay (same fixture already exercised by the
maintained suite, not another suite gate) produces exact **44-line stdout** in
classes and runnable JAR form under java.base, with jdeps reporting java.base
only and copied compiler JAR hashes matching final staging. The retained generated
Java has one erased `$b4` fold body: original local/loop/callback/return, one
iterator acquisition and ordered next/Finished traversal. Its declaration map is
line 496, local 527, loop 528, callback 529, return 531. The JVM IR test independently
counts seven original defaults with one generic result body across all E/R
applications; M32-only and Iterator-only controls retain bounded selection and
no Category maps/stubs.

This adds **one original body, zero complete files and zero selected-file
additions**, for **45 bodies / 27 complete unchanged files / five intact
selected-body files**. Iterable is still partial (seven defaults); Iterator and
Category add zero executable body credit. Binary's separate default expression
and all native accounting remain unchanged. No source/API adaptation or broader
language/runtime capability is claimed.

See [review handoff](../../specs/033-stream-fold-review-handoff.md). Independent
round 1 is pending; no approval, closure or commit is claimed. The all-file
candidate manifest is generated after final evidence Markdown to avoid hash
self-reference; its exact hash is supplied to the coordinator separately.

## 2026-11-17 independent review — round 1 of 3

**APPROVED — no actionable findings. Phase: awaiting user closure.** Reviewed
against accepted spec 033 and baseline
`c1a2031dba1b73c5a9c31c5d570ca6761b50ddf0`. No closure or commit is authorized.

Before any documentation amendment, independently verified all **830 candidate
paths and hashes**, including added/deleted path inventory, against
`build/m33-validation/candidate-files.json`, SHA-256
`67bdadaf6c66a2c16f8860ce601e625a4684e27f47d4095f5a89eaa6eb8cf24a`.
The 482 production/build/test/fixture/license input inventory also matches the
freeze rule (non-Markdown paths outside archival docs/specs); all hashes match.
Both before/after manifest hashes are
`dd9b797e928fe78bd36abe0a298b000779a25a434a3ec572d20c60bf75103ae8`.
Only review/status Markdown is amended by this review.

Reused the matching final clean offline completion: **542.0012243 seconds,
exit 0, 381 fresh tests (40 CLI / 232 JVM / 109 checker), zero failures/errors/
skips**, all 27 actionable tasks executed. Independently recounted copied XML
and checked all 377 baseline test identities remain. The superseded
554.8566323-second run is not approval evidence. No redundant broad suite ran.

Inspected the actual production/test/fixture diff and surrounding selection,
logical-signature, scalar-domain, method-root binding, refinement, reference,
lambda, adapter and body-lowering paths. Method variables remain distinct from
owner Element; actuals use canonical root variables and exact alpha-substituted
full callback types. Inline callback contextual construction checks exact input
positions; stored callables still require exact recursive signatures. Fold is
demand-selected, with one original body and existing traversal; typed adapters
recover the independently checked R. Existing maintained tests cover effects,
retained receiver evaluation, iterator/callback exceptions, scalar recovery,
null transitions, original maps and M32-only selection.

Additional independent probes ran sequentially through the staged real CLI:

- Inherited Child interface view with alpha-renamed actual, mixed functional/value
  callback spellings, fixed String? parameter and retained Item? result: compile
  and java.base execution exit 0, exact `null` / `8` output.
- Formal generic interface member with alpha-renamed implementation and retained
  Boolean method: compile and java.base execution exit 0, exact `false` output.
- Null-only R, nested callback position, and stored String-result callback passed
  to String?-result contract: located backend rejection, exit 1, empty stdout,
  no fresh output. This independently checks that local contextual construction
  did not enable stored-callable result variance.
- Correctly escaped exact Boolean singleton types in R, a fixed member input,
  and callback input: each rejected by the exact admitted-domain check, exit 1,
  empty stdout and no fresh output. Initial unescaped spelling probes were syntax
  errors only and were replaced by these meaningful domain probes.

Reproducible scratch drivers and complete command/output records are under
`build/m33-review1.py`, `build/m33-review1-singletons.py`,
`build/m33-review1-preservation.py` and `build/m33-review1/`. They are review probes,
not maintained suite gates. The first two positive compile invocations took
4.4642394 and 3.3461983 seconds; runtime exit/output was checked independently.

Independently matched all 200 frozen original streams to HEAD and staged JAR
bytes; existing upstream provenance remains unchanged. All native packaged
resources match source, preserving the existing 115-descriptor ledger and
110 unchanged/five adapted accounting. Inspected retained generated Java: one
original `$b4` fold definition, with declaration/local/loop/callback/return maps
at original lines 496/527/528/529/531. No source/native/library API modification
or extra dependency is present. Accepted credit is **45/27/five**, limited to
one additional original body; full Iterable/runtime closure is not claimed.

No fixes or additional mandatory validation are outstanding. User acceptance of
this review and explicit closure/commit instruction are the next checkpoint.


## 2026-11-17 milestone closure

The user accepted independent round-1 **APPROVED — no actionable findings** and
explicitly authorized **“close and commit.”** M33 is closed within accepted
[spec 033](../../specs/033-stream-fold.md). No implementation, test, library
source/API, native resource, dependency or build input changed during closure.

Before recording closure, verified all **830 reviewed candidate paths**, lengths
and SHA-256 hashes against `build/m33-validation/candidate-files.json`, manifest
SHA-256 `67bdadaf6c66a2c16f8860ce601e625a4684e27f47d4095f5a89eaa6eb8cf24a`.
No path was added or deleted. All **482** implementation/build/test/fixture/license
inputs exactly match the approved before/after manifests, SHA-256
`dd9b797e928fe78bd36abe0a298b000779a25a434a3ec572d20c60bf75103ae8`.

Only PLAN.md, this history and the review handoff differed from the released
all-file candidate. Reconstructed their released bytes from the retained patch
over exact baseline blobs and matched each approved hash. Inspected exact
normalized deltas: independent APPROVED verdict/probes and awaiting-closure status
synchronization only. All other content is unchanged; no unexplained drift.
Exact reconstruction, raw hash proofs, review amendments and post-review manifest
are retained in `build/m33-validation/closure/`.

Reused the matching clean offline completion: **542.0012243 s**, exit **0**,
all **27 actionable tasks executed**, **381 fresh tests (40 CLI / 232 JVM / 109
checker)**, zero failures/errors/skips; all **377** baseline IDs retained. XML,
frozen inputs and packaged resources are audited again read-only for closure;
no suite rerun is needed. The independent reviewer confirmed that evidence and
focused domain/refinement/variance probes. All **200 original streams** and
**115 native descriptors** retain the documented 110 unchanged/five adapted native
body accounting. Source credit remains **45/27/five**.

Closure changes only current status/evidence Markdown. The staged complete path
inventory and every implementation input are verified against the reviewed hashes
before commit; the closure directory records post-review/closure/staged manifests,
exact staged paths and diff. No ignored scratch output is staged. No successor
milestone, broader generic/runtime capability or new source/API adaptation is
implied by closure.
