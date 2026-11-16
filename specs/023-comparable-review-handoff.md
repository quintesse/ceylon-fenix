# M23 independent review handoff

Review against the [approved spec 023](023-comparable.md) and
[implementor handoff](023-comparable-implementation-handoff.md). The user approved
implementation and independent review/fixes on 2026-11-16 and explicitly asked
to stop before closure or commit. Baseline is
`ed3915c78c3915e9ea33304869bd4a2b5d6219df`; candidate is the shared uncommitted
working tree. **Current phase: APPROVED in round 2, awaiting user closure.**
No staging, commit or closure has occurred.

## Candidate identity and evidence

The frozen non-Markdown manifest is `build/m23-validation/inputs-before.json`.
It inventories **628 inputs**, SHA-256
`776f545624da6f0311b561e99e2ee72407dbed3572539d3dcc4171d70f0452ad`.
Relative to baseline its only additions are VerifiedComparableUnit.java and the
two Comparable CLI resources; no input is deleted. The matched post-run manifest, all-file inventory (including documentation),
test identifiers/counts, wrapper log/timing/environment and XML reports are
recorded in the same directory.
The all-file manifest is generated last, after evidence documentation is final;
ignored evidence files are excluded from its inventory.

## Implementation and review seams

- `VerifiedComparableUnit`, `LanguageBootstrap`, `CeylonTypechecker` and
  `TypecheckResult`: complete 3,917-byte pin before parsing; invocation-owned
  identities for the recursive parameter/bound, formal, all four real default
  bodies, arguments, case references and metadata owners/targets. Both checker
  routes create distinct identities; public result construction cannot attach
  trusted executable units.
- `ScalarLowering.selfProtocol` and `directSelf`: finite declaration-identity
  inventory of P<in T> given T satisfies P<T>, one reference-result formal and
  Boolean defaults. Concrete applications must be inventoried source classes
  with a proven direct exact self-application. Native String's checked language
  self-satisfaction is insufficient; the nested Box<Comparable<String>>
  regression guards the discovered indirect-admission hole.
- `validateApplication`, `validateTypeParameters`, `objectType` and
  `signatureCompatible`: reject unsupported bounds/projections/cross-class
  satisfaction/other parameter bridges, including unused declarations. Compare
  actual and inherited signatures after typed substitution before adapting input.
- `functionStage` and instance `call`: one Object input per protocol slot, one
  checked local cast at concrete entry, then ordinary typed body lowering.
  Actual default overrides use that same root slot. Call arguments are checked
  against the applied typed parameter before crossing the erased boundary.
  Existing IR casts, local statements, expression sequencing and Java emission
  carry their locations; no new intrinsic, AST node or runtime is introduced.
- Library selection: demand uses checked declarations/types/named imports,
  including aliases. Comparable explicitly selects its verified Comparison
  execution dependency once; Comparison's metadata edge does not select
  Comparable. Protected labels on user units are escaped as user: labels.

## Behavioral coverage

`GenericReferenceCompilerTest` adds four cases:

1. The exact accepted caller and ten-line stdout oracle. Bytecode assertions
   require four invokeinterface calls and lazy case reads in the original
   interface, five Object-input descriptors (formal plus defaults), and exactly
   one concrete recovery checkcast.
2. The renamed Order/Ticket checkpoint; all twelve truth-table cells through
   Comparable<Rank>; one comparator marker per cell; exact recv/arg/false
   evaluation trace and skipped false branch; an explicit override through both
   a protocol view and a closed bound reference; an independent Reverse class
   using the same original defaults and distinct comparison behavior. Source maps
   contain original lines 98/104/110/116; four original defaults plus one renamed
   user default are emitted once across the two original protocol applications.
3. A checked multi-package batch with one independent located unsupported
   diagnostic for every outside-domain declaration: cross-class satisfaction,
   Comparable<String>, nested Box<Comparable<String>>, constrained function,
   other bound, non-protocol input bridge and user-rank relational operator.
   Emission/publication callbacks must not run and output must be absent.
   CompareOp syntax and wrong-class argument semantic failures stay separate.
4. Sole named aliased import, Comparison-only, no use, and a homonymous user
   protocol supplied under the protected Comparable source label. Check original
   selection, its directional dependency and user attribution independently.

`OriginalAndOrTest` extends both ordinary/prepared checker routes and
missing/changed/swapped parser-byte failures to Comparable, while retaining all
previous assertions. `CompileCommandTest` adds the exact tracked caller/oracle
under `cli/src/test/resources/programs/comparable/`, a real relocated source
launcher, class-directory and executable-JAR launches, empty runtime stderr and
java.base-only jdeps. Its mixed valid/unsupported batch preserves fresh-output
absence and previously published bytes/current CLI exit status.

## Preservation and scope

`IMPORTS.md` records the unchanged upstream Comparable path/revision/digest and
its new executable role. All seven executed original units match upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c` and the staged JAR. Source/API/native
adaptations: zero. Four additional bodies in one complete unchanged file bring
the demonstrated total to twelve bodies in seven files within admitted domains.
No production dependency, build wiring or runtime input changed. Build/compiler
paths do not refer to the sibling checkout; the explicit provenance comparison
alone reads upstream Git blobs. No OS-enforced filesystem/network trace is claimed.

General F-bounds/variance conversions, parameter bridges outside this protocol,
operator desugaring, scalar/native Comparable applications, partial-file linking,
new singleton ownership and broader runtime/library ABI remain outside the scope.
Review should probe a concrete uncovered risk and reuse completion evidence only
for identical frozen inputs. Independent approval has not been claimed.

## Feedback budget and test wiring

The first completed clean command passed all 328 tests and regenerated all outputs,
but took 646.5844733 s. Its matched manifests and reports are in
build/m23-validation/attempt-1/. It is valid clean production evidence, not an
accepted timing result. Final production/build/fixtures are byte-identical to it;
only ReferenceObjectCompilerTest.java and JavaCheckingTest.java change afterward.
The exact delta is delta-from-clean.json.

Inspect those two test-only diffs: compatible rejection inputs now share bootstrap
work while each original source/package must independently produce its located
error/message. Syntax/semantic/analysis-phase causes and fresh invocation identity
checks remain separate. The full coverage ledger and measured focused costs are
in the M23 history. No cases, assertions about behavior, deadlines or workers were
removed. Final completion uses test --rerun --offline --no-build-cache --console=plain;
its passing outcome is recorded below. Retain the over-budget and canceled
attempts as historical evidence.

## Final validation result

Final test-only completion passed **328 fresh tests in 521.8754392 s**, exit 0,
zero failures/errors/skips: CLI 39/JVM 182/typechecker 107, all three tasks freshly
executed. The final before/after 628-input manifests and inventories match
776f545624da6f0311b561e99e2ee72407dbed3572539d3dcc4171d70f0452ad.
No production/build/fixture input differs from the successful clean run; exactly
two test Java files differ. Reuse its clean generation/distribution evidence and
this final under-budget full-suite evidence for these exact inputs. All 323 prior
test identifiers remain plus five, no removal/skip/deadline increase. Environment
is normal Windows/ESPERANZA, Temurin 25.0.4.1+1-LTS, Gradle 9.2.1 and default workers.

The oracle/ supplemental archive retains exact class/JAR stdout and empty stderr,
java.base-only dependencies, all four original mapped lines and complete javap
listings. The same execution and bytecode assertions ran inside the timed suite.
preservation.json verifies all seven unchanged original units against upstream and
staged JAR. See [development feedback](../docs/history/development-feedback.md#2026-11-16-m23-comparable-implementation-and-feedback-budget)
and [M23 history](../docs/history/milestone-23-comparable.md#final-validation-result--2026-11-16).

Round 1 returned **CHANGES REQUIRED** for the default result type boundary and unrelated line-ending churn. See the [review record](../docs/history/milestone-23-comparable.md#2026-11-16-independent-review-round-1) for the staged CLI reproduction, affected files and fix verification. Next review is round 2 of three.

## Round 2 candidate · review findings fixed

P2 uses checked exact Boolean result equality at selfProtocol; broad scalar
Boolean transport remains unchanged. Independent true and false singleton-result
rejections were added to the existing checked per-source outside-domain batch,
with unchanged exact Boolean original/renamed positives. P3 restores untouched
line bytes in the three reported docs, with raw/ignored diff agreement.

Review this candidate using **build/m23-validation/review-fix-1/**. The frozen
628-input before/after manifests match SHA-256 626dc4f082c4b80bca7441bc27c9ce8a86712080d910e7a6be72eb23f12d3b0b.
Compared with round 1, only ScalarLowering.java and GenericReferenceCompilerTest.java
change among non-Markdown inputs; no input was added/deleted. The final all-file
inventory is candidate-files.json in that directory. Raw documentation restoration
evidence is retained beside it.

Required clean offline completion passed 328 fresh tests in 581.3234559 s,
exit 0, zero failures/errors/skips, all three test tasks freshly executed.
The clean run also regenerates/compiler/distribution outputs; no earlier
production evidence needs to substitute for this result. All round-1 testcase
identities and previous sources/assertions remain, plus two source cases.
The full command/environment/evidence are appended to development feedback and
M23 history. Phase: **awaiting independent verification, round 2 of three**.
No implementation, build, test or fixture input changed after this clean run.
No staging, closure or commit is authorized or performed.

## Round 2 verdict

**APPROVED on 2026-11-16, awaiting user closure.** Both findings passed independent verification.
The reviewed 754-file inventory is review-fix-1/candidate-files.json, SHA-256
c69451466153279e227d3f91526034c1abe8135e657f7210ed89cc4640b6df8c. The 628 implementation inputs match
the fresh clean completion above. The inventory after recording this verdict is
build/m23-validation/review-fix-1/post-verdict-files.json. Future closure requires explicit user authorization.
[Independent verification](../docs/history/milestone-23-comparable.md#2026-11-16-independent-review-round-2)

## Milestone closed · 2026-11-16

The user explicitly authorized closure and commit after round-2 approval.
Complete post-verdict and validated-input inventories matched before closure,
including additions/deletions. Only authorized closure documentation changed;
the reviewed implementation is reused with its 328-test clean result in
581.3234559 seconds. See the [closure record](../docs/history/milestone-23-comparable.md#2026-11-16-milestone-closure).
Earlier phase statements are historical snapshots. General F-bounds, wider
variance, scalar/native protocol execution, operators and library ABI remain open.
