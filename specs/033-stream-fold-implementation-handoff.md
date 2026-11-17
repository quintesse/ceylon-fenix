# M33 implementor handoff — original stream fold

**Closed 2026-11-17** after independent round-1 APPROVED and explicit user “close and commit” authorization. See [closure](../docs/history/milestone-33-stream-fold.md#2026-11-17-milestone-closure).

**Approved 2026-11-17** by the user: “Approve proposed M33”. Implementation, validation and independent review are complete; closure/commit is explicitly authorized.
Baseline `c1a2031` (closed M32), plus the planning Markdown. Read
[spec 033](033-stream-fold.md), [investigation evidence](../docs/history/milestone-33-stream-fold.md)
and [development feedback](../docs/usage/development-feedback.md).
The scratch probes are not maintained tests or an implementation.

## 1. Checked owner selection and generic method identity

Start in `typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedStreamUnit.java`.
Its current DEFAULTS set and verifier assume six nongeneric defaults, unary
functional parameters and Boolean/Integer/void results. Add checked fold
capability verification without weakening those existing contracts. Verify the
real method-owned Result parameter, initial argument, binary functional parameter,
Result return and original body under the existing whole Iterable resource pin.
Retain invocation-owned identity, detached-result semantics and full unselected
public declarations through `TypecheckResult`/`LanguageBootstrap`.

In `jvm/.../ScalarLowering.java`, inspect `selectStreams`, `streamBodies`,
`streamDispatch`, `variables`, `closed`, `validateGenericArgument`,
`validateTypeParameters`, `function`, `functionStage`, member invocation,
`reference`, `boundary` and refinement agreement. At this baseline:

- Only top-level generic declarations receive the established Variable bindings;
  owner Element's stream erasure is separately special-cased.
- `function` explicitly bans generic members; `functionStage` restricts inline
  functional parameters to unary signatures.
- `reference` rejects generic receivers and only accepts BaseMemberExpression
  for explicitly closed generic function values.
- `validateGenericArgument` accepts non-null references/String, so globally
  relaxing it would spill the new scalar/nullable result domain into other APIs.
- Refinement equality assumes existing parent substitution is sufficient; method
  type parameters of an actual and its formal/default have different identities.

Build a bounded member capability based on semantic structure, shared by the
trusted fold and ordinary generic members. Bind method T independently of owner E.
Alpha-match refinement type parameters by checked position and substitute both
environments before exact logical signature comparison. Do not compare only
erased carriers, names or printed types. Keep unsupported unused bodies visible.
Use demand for fold separately from the existing six-member stream selection.

Runnable checkpoint: the ordinary generic default/actual witness in the history
compiles/runs with Integer/String, including an alpha-renamed actual and exact
callback argument/result types. A function containing unsupported generic forms
still fails before javac. This checkpoint does not yet earn original-body credit.

## 2. One original fold implementation and closed member adapters

Lower opaque T through mutable local accumulator assignment and the binary
callback; use existing protocol traversal to execute the original for loop.
Extend `ScalarIr`/`ExpressionRegions`/`JavaEmitter` only where explicit logical
method binding or conversions require it; keep exhaustive lowering intact.
Reuse private transport boxes. Scalar T is erased inside the one body and
recovered through checked adapters, not via concretizing/rechecking the body for
each call. Preserve exact optional String/source-reference types at the boundary.
No null-as-end, numeric promotion, unchecked callable variance or mutable capture.

Direct invocation may use frontend inference. Retained QualifiedMemberExpression
must have explicit complete closed arguments, exact substituted full signature,
and a single saved receiver. Dispatch through the same checked root slot as a
direct call; map alpha-renamed overrides to that slot. Verify identical behavior
for original Iterable and ordinary source interface defaults. A fold override
returning initial must not execute the original loop as a hidden preamble.

Runnable checkpoint: the spec's exact five-line oracle, plus mixed E/R domains,
nullable result transitions/identity, left-to-right effects, empty identity,
numeric precision/negative-zero/NaN/Byte/Boolean, and retained direct/override
calls. Inspect original source locations and one body across distinct E/R uses.
No eager collector or Java reduce implementation is acceptable evidence.

## 3. Integrated coverage and publication

Extend `jvm/src/test/java/org/eclipse/ceylon/fenix/jvm/StreamCompilerTest.java`
and its ordinary `src/test/resources/programs/streams` fixture, the existing
callable/generic-reference families where shared behavior changes, and the
checker `StreamProtocolTest` trusted-model assertions. Current original-map
checks expect six Iterable bodies; keep an M32-only assertion and add a fold
demand witness with seven. This proves selection remains bounded.

Reuse the existing CLI stream compile/package family with the expanded shared
fixture for real classes/JAR execution under java.base, isolated relocated
compiler inputs/empty home, statuses/streams, jdeps, output protection and trusted
input failures. Combine compatible positive witnesses and API rejection vectors;
keep distinct causes independently located. Existing missing/corrupt Iterable
coverage may be reused when it demonstrably checks the same selected capability.
Do not add a new CLI subprocess per result type or historical predecessor gate.

Review risks: owner vs method type-variable collision; alpha-renamed actual
parameters; substituted nested callable equality; Boolean singleton widening;
cross-E/R invocation state leakage; erased numeric/nullable recovery; ordinary
member bypass of scope checks; reference receiver evaluated again on call;
callback/iterator called after failure; fold accidentally selected for all
Iterator-only/M32-only programs; original body cloned per application; unselected
defaults/stubs emitted; generic Result mistakenly receives concrete operations.

## Validation and review handoff

During edits use focused existing families without clean, for example:

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' --tests '*GenericReferenceCompilerTest' --offline --console=plain
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' --offline --console=plain
~~~

Run these sequentially, adjusting affected family names to actual tests. After
production/build/tests/fixtures freeze, use the one completion command:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$result = $LASTEXITCODE
$timer.Stop()
"exit=$result seconds=$($timer.Elapsed.TotalSeconds)"
~~~

All cli/jvm/typechecker test tasks execute freshly, one suite at a time, with the
existing bounded worker settings. Required result: exit 0, no failures/errors/
skips, retained baseline test IDs and under 600 s wrapper-to-exit on Windows/JDK25.
Baseline: 377 tests (40 CLI/228 JVM/109 checker), 543.3663655 s. Only 56.6336345 s
remained; new cost is not predicted. Diagnose stalls before retrying. Do not
increase deadlines or remove required behavior; report a necessary over-budget
suite and leave completion open.

Record environment/command/elapsed/exit/totals, fresh-task status, ID retention
and coverage changes in `docs/history/development-feedback.md`, link from the
milestone history. Capture complete candidate paths/hashes, frozen implementation
inputs, before/after comparisons and XML counts. Verify all 200 streams against
upstream and staged JARs and retain all 115 native descriptors/adaptation records.
Explicit upstream Git reads are provenance checks, never build/runtime inputs.

Update IMPORTS/implemented usage and source credit only after evidence exists:
one new original fold body; zero complete or selected-file additions; target
45/27/five. Keep Iterator/Category and Binary accounting explicit. Prepare a
review handoff with the exact candidate identity, scope, focused/full evidence
and genuine limits; matching completion evidence may be reused by independent
review. A material architecture/domain expansion returns for user decision.
No review approval, closure or commit is implied by implementation completion.
