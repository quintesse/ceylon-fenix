# M29 investigation — complete original Number on source classes

## 2026-11-17 comparison and recommendation; awaiting approval

Initially clean HEAD `e694acb4ef5cf8a809386a303e07774c26be21ec`. [M28 closed](milestone-28-source-addition.md#2026-11-17-milestone-closure) after round 2 with 23 original bodies in 16 complete unchanged files plus three intact selected-owner files. Its four Numeric interfaces and two top-level clients execute on exact nongeneric source self witnesses. Primitive Integer arithmetic uses a separate carrier. Comparable, its four Boolean defaults and the original Comparison cases already execute on source witnesses. There is no native numeric witness, general collection protocol or general library linking.

| Candidate | Observable result, actual dependencies and cost from M28 | Follow-on value |
| --- | --- | --- |
| **Complete Number** | A Whole supplies arithmetic and sign tests; inherited magnitude preserves identity, sign short-circuits and compare subtracts once then tests the difference. Both Numeric and Comparable are closed, but verifying/dispatching Number's mixed parents, `this of Other`, a single `let`, and two bounded reference choices is real new work. Moderate to substantial, no native witness. | Three executable original defaults in one new complete unit; connects existing arithmetic and ordering clients and removes the Number prerequisite of Integral. |
| Exponentiable | Evaluate `base^exponent` by calling the class's actual power method. Numeric is ready, but Exponentiable has **two** bounded parameters: This is the self case; the exponent may be a distinct Numeric. Admitting only same-type powers would miss that distinction. Needs the new PowerOp and a two-argument slot/substitution proof. | One complete declaration, **zero** original bodies. Valuable mixed-type operation; less progress on original source execution. |
| Enumerable + Ordinal | Two inherited getters dispatch to neighbour(±1); offsetSign returns the sign of offset. Needs covariant Ordinal's self parameter, Enumerable's invariant parent application, exact getter defaults and *native Integer.sign*. The primitive sign member is not executable on M28. | Two complete declarations and three defaults if the native leaf is solved. Good step toward ordinal iteration, but no actual Range or Iterator follows without further work. |
| Integral now | Real remainder/modulo/divides on source types. The original unit inherits both Number and Enumerable; modulo may throw an AssertionError with interpolated modulus, and divides uses remainder and self narrowing. | Would deliver two further original defaults on top of those branches. Too many independent prerequisites to debug and validate as one increment. |
| Native Integer as an M28 generic numeric witness | `times<Integer>(4,5)` through the original open generic body. The body currently dispatches an erased reference slot, while existing Integer arithmetic is primitive; correct transport, witness dispatch, scalar identity/boxing boundaries and native implementation provenance need a decision. | Practical reuse of existing functions with built-ins; no newly executed original Ceylon body merely by adding this witness. Prefer to decide the native representation independently. |
| Boolean-stream algorithms (any/every/count) | Genuine braced streams of Boolean values must be lazy, consumable and short-circuit correctly. M27 handles only a privately captured listed callback pack; M28 adds no stream producer, Iterator union/sentinel or scalar stream carrier. See the [earlier actual baseline probe](milestone-28-source-addition.md#executed-on-closed-m27). | Three potential bodies and broader collection use, with larger representation choices orthogonal to Numeric. Not reprobed here. |

**Recommendation:** [spec 029](../../specs/029-number.md), one complete Number unit with all seven formals and its three unmodified defaults, exercised on source classes. Progress would reach 26 bodies in 17 complete unchanged files, plus the same three selected-owner files. This trades Exponentiable's new operator for reuse of three substantive bodies, and avoids a premature native bridge for either Integer.sign or generic Integer. Architecture choices for general union carriers, native numeric witnessing and Integral/Enumerable remain open. [Implementor checkpoints and validation](../../specs/029-number-implementation-handoff.md).

## Executed on closed M28

From ceylon-fenix, Windows PowerShell, Temurin 25.0.4.1+1-LTS. `.\gradlew.bat :cli:prepareCompiler --offline --console=plain` passed, all 14 actionable tasks up-to-date. Each probe used the staged compiler and a fresh destination. Every rejected compile below exited 1 with empty stdout and no published output.

| Probe | Observed baseline |
| --- | --- |
| Exact spec caller | Typecheck 0. Compile reports unadmitted satisfaction at 8:1, unsupported Number view at 21:1 and qualified access at 24:11. |
| Concrete control | Typecheck and compile 0. Whole directly satisfies Numeric and Comparable. Use ordinary concrete members, implement compare with a saved local and early returns, and implement magnitude as a concrete function with an if/return; keep the caller's operation order. **Classes and executable JAR both printed the exact 34-line spec oracle**, exit 0, empty stderr; jdeps reported only java.base. The three *original* Number bodies did not execute. |
| Equivalent renamed Ordered<T> | The renamed source interface has precisely Number's self/parent applications, seven renamed formals and three defaults. Checks; compile rejects OfOp at 10:58 and LetExpression at 12:54. Standalone `let (v=mark()) v+v` rejects at 2:25; a valid self-bound `this of T` at 1:107; a concrete leaf choice `b then x else y` at 2:39 (carrier restriction). The latter isolates why existing conditional machinery alone does not cover the proposed self-result choice; arbitrary leaf choices are not proposed. |
| Override/clients and unused genuine alias | The checked override returns larger and prints a marker; it is used by a Number method, a Number operator, the inherited Comparable.largerThan method, smallest and times. Compile rejects Number satisfaction and views. `import ceylon.language { Ordered=Number }` alone checks but compile rejects the imported declaration at 1:26. |
| Diagnostics | Missing positive: checker and compiler report missing formal at 8:1; passing Whole to plusInteger: both report Integer required at 29:65. `this of T` without a self case: frontend rejects at 1:49 (T does not cover NotSelf<T>); M28 compile emits its earlier syntax guard at the same site. A valid but unused `Number<out Whole>` view checks but is unsupported at 21:1. `Number<Integer>` checks and fails backend at 1:1. |
| Other candidates | `W(2)^W(3)` on a complete source Exponentiable<W,W> checks, compile rejects PowerOp at 10:26. Enumerable Step checks, compile rejects satisfaction at 1:1. Standalone `(-17).sign` checks and compile rejects qualified member at 1:25. `times<Integer>(4,5)` checks; compile rejects the non-reference type argument at 1:25. Integral's and stream algorithms' additional dependencies above are source inspection, not execution. |

A read-only Java probe loaded a fresh bootstrap and checked Number's exact self case, reciprocal self owner, both parents applied to its own Other, and `Number.compare.getRefinedDeclaration()` identity equal to Comparable.compare. The checked tree shows magnitude's whole DefaultOp has type Other (47:16), while the intermediate ThenOp is Other?, the negated read resolves to Invertible.negated (48:18), and OfOp narrows `this` from Number<Other> to Other (49:18). Sign is nested Integer IfExpression (61:16, 62:16). Compare's initializer is a DifferenceOp on this and its own parameter (110:28); both sign tests resolve to the same local diff and Number's declarations. The outer and inner conditional types are **larger|smaller|equal** and **smaller|equal**, not two identically typed references. Their leaves resolve to the genuine package singletons. Model evidence is not execution evidence.

The repository resource, staged typechecker JAR entry and upstream Git blob at `060c4faecbcf0f334565832354683b4bb1d31e2c:language/src/ceylon/language/Number.ceylon` matched byte-for-byte: **4,108 bytes, SHA-256 `f3a9746b22d3e5118072ca8acbbdf5f71add75081febca3cdda329dd64c8e324`**. Only the explicit provenance comparison read the sibling checkout; stage/check/compile/launch used the Fenix distribution.

### Reproduce

Save the spec's first Ceylon block as `number.ceylon` in a scratch directory. The positive control can be recreated by replacing Number<Whole> in satisfaction with `Numeric<Whole> & Comparable<Whole>`, dropping `actual` on the seven new formals, and returning Whole from view. Add a concrete sign getter with the original if expression and an actual compare method with statements `value diff=this-other; if(diff.positive){return larger;} if(diff.negative){return smaller;} return equal;`. Define `Whole magnitude(Whole x) { if(x.negative){return x.negated;} return x; }` and use that function on view(x) and view(y). These changes are for the baseline control only, never changes to the original library. For both source variants:

~~~powershell
$p='build/m29-investigation-e694acb'
$src=Join-Path $p 'number.ceylon' # or control.ceylon
$out=Join-Path $p ('out-'+[guid]::NewGuid())
java -cp 'cli/build/parser/lib/*' cli/typecheck.java $src
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out $out $src
# Successful control only
java -cp "$out/classes" org.eclipse.ceylon.fenix.generated.Program
jar --create --file "$out/app.jar" --main-class org.eclipse.ceylon.fenix.generated.Program -C "$out/classes" .
java -jar "$out/app.jar"
jdeps --print-module-deps "$out/app.jar"
~~~

Exact probe files, process observations, control outputs, `NumberOwner.java` and its AST dump are retained locally under that ignored scratch directory. No production code, resources, tests or fixtures changed. No completion suite ran for this investigation; the [M28 clean gate](milestone-28-source-addition.md#2026-11-17-milestone-closure) is evidence for M28 only. New coverage must fit the existing <600 s budget (5.6890584 s margin on M28's accepted clean run) with the real packaged runs retained.

## 2026-11-17 M8 planning-note disposition

There **was** a reason to park the four-String-predicate handoff: the user requested a broader library-reuse investigation before selecting an M8 feature ([§8.4](milestone-08-reference-objects.md#84-new-investigation-direction-complete-language-library-reuse)). That inquiry [completed](milestone-08-reference-objects.md#85-complete-jvm-language-library-investigation-2026-10-31); [§8.6](milestone-08-reference-objects.md#86-approved-reference-object-implementation-2026-10-31) records approval of the replacement reference-object milestone. The parked text was an unapproved historical candidate, neither a still-blocking prerequisite nor a commitment to resume it. Removed its three active reminders from PLAN. Preserved the [original proposal](../../specs/008-text-predicates.md), dated history and experiments; future text-library proposals can be assessed on their own merits.

## 2026-11-17 user approval and implementation

The user explicitly approved spec 029 and requested implementation followed by
independent review/fix cycles using the current defaults (Astra Medium review,
three rounds total). Phase: implementation/validation. No closure or commit is
authorized. Baseline remains `e694acb4ef5cf8a809386a303e07774c26be21ec`.

The implementation pins the existing complete Number resource and checks its
fresh owner, exact invariant self and both parents, seven formal signatures,
three original default trees and Comparable.compare refinement identity.
Selection traverses both parent closures, including unused named aliases, before
member inventory. Typed shape proofs also admit an ordinary renamed Number-shaped
interface with original Numeric/Comparable parents. Number's defaults use the
existing dispatch slots and ordinary expression IR. One eager immutable let is
an expression region; exact owning-this self narrowing and bounded self/Comparison
choices preserve identity and lazy branches. No native, runtime, public-library API,
resource, generator or production build change is introduced.

Focused checks cover the exact 34-line spec oracle; renamed source members;
subtraction returning a distinguishable value; virtual compare and getter overrides;
bound-method receiver capture once; existing arithmetic/order clients; eager unused,
nested, scalar/reference/self let values; exact original map sites and abrupt
subtraction/sign/getter completion; projected/native/invalid self applications,
multiple bindings and unadmitted reference choices. The existing isolated CLI
program now includes the exact Number program in both classes and its executable
JAR, and retains jdeps, status/streams and destination preservation checks. Its
internal bootstrap failure now removes Number specifically. No source streams
were adapted: all 200 bundled originals remain unchanged.

### Interrupted candidate and measured feedback correction

The first frozen attempt (`5455cd1d04454edd0dacc15366194ad9f5ce60b2b9a61007ab960137e4a76b7d`,
635 non-Markdown inputs) was deliberately stopped after **49.246214 seconds,
exit -1**. Read-only inspection found that the ordinary Number-shaped admission
accepted a renamed M28 role-3 numeric parent; approved scope requires the original
Numeric and Comparable parent identities. Tightened the identity proof and added
a complete checked wrong-parent rejection. Verified no wrapper/test-worker
process remained before the next suite. Evidence: `build/m29-validation-interrupted/`.

The corrected input inventory (`254c3ddf62ca449f5ae6311f457be3ec35149fa7a86e592cc1130b621a5801a3`)
passed the full clean command, **exit 0, 26/26 tasks executed, 348 fresh tests
(39 CLI + 202 JVM + 107 checker), no failures/errors/skips**, in **608.7830662
seconds**. This exceeds the limit by 8.7830662 seconds and is **not completion**.
Evidence is retained under `build/m29-validation-over-budget/`, including matching
before/after manifests, module XML, counts, test IDs, preservation and worker samples.

Measured diagnosis compared M28's accepted clean result: CLI summed test time
109.371 vs 117.810 seconds; checker 61.351 vs 61.269; JVM 719.646 vs 684.092.
GenericReference grew 6.308 seconds, while unchanged GenericCallable grew 6.666,
ReferenceObject 6.523, conditional 4.561 and loops 4.316. Workers showed CPU
activity; no idle host stall was observed. No identical blind retry was run.

Instead, consolidated compatible Number samples into existing Numeric positive,
abrupt and frontend/backend rejection batches: eliminated five repeated full
bootstrap initializations and their associated redundant javac/launch work.
Moved the Comparable reverse-selection assertion into an existing Comparable
operator positive, eliminating a sixth bootstrap. All nine Number rejection
sources retain independently asserted locations/origins, all six abrupt modes
retain exact stdout, exception and original-site stack checks, and all success
oracles/one-owner/default/map assertions remain. Real CLI/class/JAR coverage,
source fixtures, production/build code and deadlines are unchanged. Three
preliminary standalone Number test methods become coverage inside the existing
families; no baseline test ID or behavior is removed.

Focused combined families passed: four existing tests in **8.819 seconds test
time / 10 seconds wrapper**. The three combined Numeric/Number families summed
7.280 seconds versus 16.334 seconds for six split counterparts in the full
attempt (9.054-second observed reduction; differing run context). This measures
removed repeated work, not a guarantee against host variability.

Final consolidated freeze: 635 inputs, SHA-256
`b8b014391fbe31b7bb9969ae968497be0ba056ca7be43eaf89f570507237878f`.
The next clean completion is pending; no acceptance is claimed yet.


### Accepted consolidated completion; ready for independent round 1

From ceylon-fenix, Windows NT 10.0.26200.0 PowerShell, Temurin
25.0.4.1+1-LTS (`C:\Users\tako\.jbang\currentjdk`), pinned Gradle 9.2.1,
provisioned offline dependencies, two bounded JVM test workers:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Timed wrapper invocation through exit: **485.9156525 seconds, exit 0**, all
**26 actionable tasks executed**. **345 tests ran freshly: 39 CLI + 199 JVM +
107 checker**, zero failures/errors/skips. All baseline test IDs are retained,
none added/removed; Number behavior extends existing families as described above.
The clean run includes regeneration, real source-launching CLI, exact Number
classes/JAR stdout, empty successful stderr, JDK-only linkage, publication and
bootstrap failure checks. It meets the <600-second budget by **114.0843475s**.
GenericReference's full fresh family measured 71.406s (25 tests), with combined
positive 1.592s, abrupt 1.394s and rejection 2.361s. Overall run timing also reflects
variation in unchanged families; do not attribute the whole difference to batching.

Before/after 635-input manifests match exactly, SHA-256
`b8b014391fbe31b7bb9969ae968497be0ba056ca7be43eaf89f570507237878f`.
All 200 original streams match baseline Git blobs and the freshly built JAR;
zero Ceylon/native/public-API adaptations. Executable preservation now totals
26 original bodies in 17 complete unchanged files plus three intact
selected-owner files. Offline build/execution uses this checkout's existing
classpath resources and isolated copied CLI distribution; no new sibling,
repository lookup or runtime dependency was introduced.

Evidence: `build/m29-validation/completion.json`, `clean-completion.log`, copied
module XML, `counts.json`, `test-identifiers.json`, `test-identifier-delta.json`,
`resource-pins.json`, `monitor.jsonl`, `consolidated-focused.xml`, matching input
manifests and final `candidate-files.json`/`candidate.patch`. Helpers:
`build/m29-manifest.py`, `build/m29-report.py`, `build/m29-resources.py`.
See [review handoff](../../specs/029-number-review-handoff.md).

Phase: **ready for independent review round 1 of 3**. Implementation is not
self-approved or closed. No commit or closure is authorized. Native Number
witnesses, general let/unions/casts/F-bounds and downstream arithmetic protocols
remain outside the approved scope.

## 2026-11-17 independent review round 1

**CHANGES REQUIRED (round 1 of 3).** Reviewed against closed M28
`e694acb4ef5cf8a809386a303e07774c26be21ec`. Independently re-enumerated all
787 candidate paths (eight additions, no deletions): SHA-256
`13d234116765a6cb3a54d4439b2dd80177261b22620f0bbee848079b657751e3`.
Both 635-input manifests match the working files:
`b8b014391fbe31b7bb9969ae968497be0ba056ca7be43eaf89f570507237878f`.
Recounted XML: 39 CLI + 199 JVM + 107 checker, zero failures/errors/skips.
Reused the identical 485.9156525-second clean completion, exit 0, 26 tasks
executed. Rechecked all 200 original resources against baseline and fresh JAR.

Inspected fresh/detached verification, self/parent/refinement checks and both
selection paths, original default bodies and bound slots, six abrupt/map modes,
checked rejection and isolated publication/packaging coverage. A scratch
positive separately exercised nested Boolean Comparison choices, existing
scalar exists, nested let reading its outer binding, eager initialization
and another binding of the same name: stdout `true,true,4,tick,35,3`, exit 0.
Sources and products below are under `build/m29-validation/review1/`; from
the project root use the staged classpath `cli/build/parser/lib/*` with
`cli/typecheck.java SRC` or `cli/compile.java --entry run --out FRESH SRC`.

1. **P2 — Comparison conditional accepts exists.** In
   `ScalarLowering.select` (line 1571), the new Comparison path checks result
   types but skips the required single Boolean condition test. In
   `exists.ceylon`, `Comparison choose(String? s) => if (exists s) then larger else smaller;`
   compiles, publishes, and prints `true` for `choose(null) === smaller`.
   An unused declaration is likewise subject to this boundary. Restrict only
   the Comparison path to exactly one checked BooleanCondition; add a located
   backend rejection in unused code with absent destination. Retain nested
   Boolean Comparison choices and existing M12 scalar/text exists expressions.
2. **P2 — original order client loses the admitted equality override.**
   In `ScalarLowering.equalityRefinement` (line 199), the direct-parent test
   rejects an exact Comparable application inherited through Number. In
   `equals.ceylon` add `shared actual Boolean equals(Object other) { print("called equals"); return false; }`
   to the spec's Whole and call `smallest(x,y)`. Typecheck exits 0; compile
   exits 1 at 9:5, “Refinement of inherited runtime members is unsupported”.
   The direct Comparable control in `comparable-equals.ceylon` compiles and
   prints `called equals`, `true`. Reuse the proven exact Comparable witness
   for this guard, retaining the Object.equals signature/refinement checks.
   Extend the client fixture to assert one virtual call on x, selection of y
   by identity and no call to comparison for this non-reflexive result.

Phase: implementor fixes both findings, validates the changed candidate, then
returns it for independent round 2. Reviewed production/build/fixture inputs
were not edited. The documentation-only post-verdict inventory is
`build/m29-validation/review1/post-verdict-files.json`; no closure or commit.


## 2026-11-17 round-1 fixes; round-2 validation in progress

Addressed both P2 findings without changing the accepted scope. The Comparison
choice path now requires exactly one checked BooleanCondition. Added the unused
exists-to-Comparison sample to the existing backend rejection batch, which checks
its own located unsupported diagnostic and absent destination. Existing positive
compilation now also exercises all nested Boolean outcomes and scalar/text
exists controls. No new compiler/bootstrap invocation was added.

Equality refinement now requires the existing exact original Comparable witness
proof, including inherited application through Number, while retaining the
actual/shared, nongeneric, Boolean result, single required Object parameter and
Object.equals root-identity restrictions. A Number witness with nonreflexive
equals prints `equals 1` once for x; original smallest returns y by identity and
skips its comparison (which would print an unexpected marker). This extends the
existing positive fixture and exact stdout oracle.

Focused positive/negative families passed after each sequential fix (8 seconds
wrapper each). Prior sources/assertions and all baseline test IDs remain intact.
New frozen clean completion and round-2 candidate identity are pending. Round-1
review/evidence remain preserved; no closure or commit is authorized.


### Round-2 candidate completion

Both fixes were checked sequentially using the existing families:

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest.completeOriginalNumericBodiesAndExactReferencesExecute' --tests '*GenericReferenceCompilerTest.arithmeticRejectionsRemainLocatedAndPrecedeEmission' --offline --console=plain
~~~

Each focused run passed (8s Gradle-reported wrapper duration). Then froze all
635 implementation/build/test/fixture inputs and ran:

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
~~~

Same Windows/PowerShell, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1 and offline environment.
Timed invocation through exit: **479.8253209s, exit 0**, all **26 actionable tasks
executed**. **345 tests fresh: 39 CLI + 199 JVM + 107 checker**, zero failures/errors/
skips; no baseline test IDs added or removed. Real CLI, classes and executable
JAR checks remain. Margin below 600s: **120.1746791s**.

Round-2 before/after manifests match: 635 inputs, SHA-256
`9c61ed55aae9cf88b4779e30b7b793ffbf562a2840d118e4b5cbc27bf310290e`.
Only four implementation inputs differ from round 1:ScalarLowering,
GenericReferenceCompilerTest, extra.ceylon and extra-expected.txt. No input
additions/deletions, extra bootstrap invocations or build/dependency changes.
All 200 original streams still match baseline and fresh JAR; zero source/native/
public-API adaptations. Preservation counts remain 26 bodies/17 complete unchanged
files plus three intact selected-owner files.

Evidence is isolated under `build/m29-validation/round2/`:completion/log, copied
module XML, counts, IDs/delta, original resource verification, worker observations,
input delta, matching before/after inventories and final candidate manifest/patch.
Helpers use `build/m29-round2-{manifest,report,resources}.py`. Earlier accepted
round-1 evidence and its independent verdict are preserved. The documentation-only
post-verdict manifest remains `build/m29-validation/review1/post-verdict-files.json`
(SHA-256 `23327d7ae5bf77603b42795405502506110029c17416c10f7a5601a6bad1845e`).

Phase: **awaiting independent review round 2 of 3**. Both P2 fixes are implemented
and validated; independent verification is pending. No closure or commit.

## 2026-11-17 independent review round 2

**APPROVED in round 2 of 3.** Verified both round-1 P2 fixes against closed M28
`e694acb4ef5cf8a809386a303e07774c26be21ec`. The reviewed 787-path inventory
has eight additions and zero deletions, SHA-256
`c14937c000b2df2226750273c0b71c3b37269760d7309781eb77cf29f1d048b5`.
Both 635-input inventories match the working files, SHA-256
`9c61ed55aae9cf88b4779e30b7b793ffbf562a2840d118e4b5cbc27bf310290e`.
Only the four listed compiler/test/fixture inputs changed since round 1.

Ran both original reproductions against the freshly staged CLI using the
round-1 sources and new destinations. The exists-to-Comparison choice now
exits 1 with a located diagnostic at 1:33, empty stdout and absent destination.
The Number witness with an explicit non-reflexive equals now compiles. Its
original smallest call prints the equality marker once and selects the second
object by identity, followed by the exact 34-line Number oracle. The direct
Comparable equality control still prints the marker once and selects the second
object. Nested Boolean Comparison choices, scalar exists and eager nested let
passed their control. All three class launches exited 0 with empty stderr.
Source inspection confirmed the checked BooleanCondition guard and the exact
inherited Comparable witness proof with the original Object.equals checks.
Exact commands and streams are captured by `round2/review2/repro.py` and
`reproductions.json` under `build/m29-validation/`.

Reused the matching clean offline completion of 479.8253209 seconds, exit 0,
26 tasks executed. Independently recounted XML for 39 CLI, 199 JVM and 107
checker tests, all passing with zero skips. Verified all 200 original streams
against baseline Git blobs and the rebuilt JAR. Cumulative execution covers
26 original bodies in 17 complete unchanged files and three intact selected-owner
files. No actionable findings remain within spec 029.

Phase: **awaiting user closure**. The all-path post-verdict inventory is
`build/m29-validation/round2/review2/post-verdict-files.json`. The reviewer
changed only milestone status and evidence documentation.


## 2026-11-17 milestone closure

After independent **APPROVED in round 2**, with no remaining findings, the user
explicitly authorized **close M29 and commit using milestone-workflow with the
current defaults**. Closure is limited to approved spec 029. Native Number
witnesses, general unions/casts/let/F-bounds and downstream protocols remain
separate decisions. The previously authorized stale M8 PLAN reminder cleanup
is included; its original proposal and historical disposition are preserved.

Before any closure edits, enumerated every tracked/nonignored untracked path,
including additions/deletions, and matched the approved post-verdict inventory
`build/m29-validation/round2/review2/post-verdict-files.json`: **787 paths,
eight additions, zero deletions**, SHA-256
`5d59a99149a4a3c57ef1dc96c5580d344fa6b6445b3bb47a2f2366afe7ac8136`.
HEAD remained closed M28 `e694acb4ef5cf8a809386a303e07774c26be21ec`, and the
initial index was empty. All **635 frozen implementation inputs** matched both
accepted before/after inventories, SHA-256
`9c61ed55aae9cf88b4779e30b7b793ffbf562a2840d118e4b5cbc27bf310290e`.
Closure changes only authorized status/evidence Markdown. No compiler, build,
test, fixture or original resource changes, and no suite rerun, were needed.

The matching accepted clean offline result remains **479.8253209s, exit 0,
all 26 actionable tasks executed**, with **345 fresh tests (39 CLI, 199 JVM,
107 checker), zero failures/errors/skips** and 120.1746791s timing margin.
Independently recounted the copied XML and checked completion/log evidence.
The independent round-2 reviewer reproduced both P2 fixes and reverified all 200
original resource streams against baseline and fresh JAR. Preservation totals
remain 26 original bodies in 17 complete unchanged files plus three intact
selected-owner files, zero original/native/public-API adaptations. Earlier
interrupted/over-budget attempts remain preserved as historical evidence.

`build/m29-validation/closure/verification-before.json` records the exact
approved/frozen identity and accepted validation checks. The staged files are
inspected for unrelated changes and their implementation bytes compared to the
approved frozen inputs before committing; staged verification is recorded in
`verification-staged.json`. The resulting local Git commit records closure;
its hash and final working-tree status are reported by the closure task.
