# M16 independent-review handoff

2026-11-14. **M16 is closed within spec 016.** [Closure §16.7](../docs/history/milestone-16-generic-callables.md#167-milestone-closure-2026-11-14). See [review evidence §16.6](../docs/history/milestone-16-generic-callables.md#166-independent-re-review-of-both-fixes-2026-11-14).
All three accepted checkpoints and both P2 fixes are implemented and validated.
Use the completed evidence in
[history §16.5](../docs/history/milestone-16-generic-callables.md#165-p2-fixes-and-validation-2026-11-14)
and `build/m16-fixes/` final gate records to review this candidate. Earlier
§16.3 evidence remains historical.
Independent review has **not** been performed by the implementor. Do not close
M16 or commit without further user instruction.

Read AGENTS.md, PLAN.md, [spec 016](016-generic-callables.md), the
[implementation handoff](016-generic-callables-implementation-handoff.md),
[investigation](016-generic-callables-investigation.md) and
[validation policy](../docs/usage/development-feedback.md). Language baseline is
`975ae32`; actual starting HEAD is `83d07d3`. The preexisting uncommitted planning
documents and probes are accepted inputs, preserved alongside the implementation.

## Changed seams and proof obligations

The production diff is confined to ScalarIr, ScalarLowering and JavaEmitter in
`jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/`. No bootstrap, frontend, dependency,
publication, build policy or runtime source changed.

- `Variable` identifies a top-level function declaration and parameter position.
  It emits Object, while distinct variables and nested source applications remain
  distinct logical signature leaves. Generic class storage retains M13 erasure.
- `signature` interns exact recursive logical callable types. Direct calls use
  semantic applied references and `getTypedParameter(...).getFullType()` to check
  substituted arguments before converting to declared carriers. `adapt` recovers
  the checked result. Audit these proof boundaries carefully, including unused
  bodies and generic-to-generic forwarding across different declarations.
- `boundary` emits named typed adapters as ordinary inventoried Closure records.
  Inputs convert in the reverse direction, results forward recursively on invocation.
  A wrapper captures one evaluated target in a private final field; construction
  performs no invocation. Recursive conversion decreases through the finite type
  structure. There is no specialization or Object-array/boxed dispatch.
- `functionResult`/`functionStage` build n−1 inferred closures. Capture uses the
  existing declaration-identity frames, including transitive retention; the final
  stage alone lowers the original body. Verify list-local effects, unused argument
  evaluation, return/loop contexts, final-field slots and independently reusable stages.
- Closed M15 owner capture remains; `open` rejects new open bound receivers, and
  owner type parameters still fail open callable/capture admission. Scalar guards
  include Variable. No generic member, callable storage or variance conversion
  follows from this extension.
- All helpers reuse the existing signature/closure inventory before collision
  checking and emission. ExpressionRegions and CeylonJvmCompiler are unchanged.
  JavaEmitter emits Variable as Object and maps casts at their real call sites.

## Re-review of §16.4 findings

The implementor’s follow-up evidence is in
[history §16.5](../docs/history/milestone-16-generic-callables.md#165-p2-fixes-and-validation-2026-11-14).
Keep both findings open until independent re-review; the original §16.3 counts
below describe the earlier candidate. The follow-up records its own frozen
inputs, fresh JUnit and complete sequential gates under `build/m16-fixes/`.

- Trace `closed()` into `Logical.projections` and signature interning. Projection
  identity is recursive, separate from the existing JVM carrier. Review both
  callable parameter and result leaves and forwarding across generic declarations.
- `projectedCallableSubstitutionStopsBeforeEmission` requires independent frontend
  success for all five mismatches before asserting a located backend rejection,
  empty artifacts and fail-fast emission/publication hooks. It includes the review
  reproducer, nested source applications, results, generic forwarding and nested
  callable signatures. `exactProjectedControlAndOrdinaryUpcastsExecute` must run
  invariant and matching projected callbacks, forwarding and an ordinary upcast.
- `ProductionAdmission.layout` assigns packages before `entryUnit` selects the
  fixture’s actual `run`. The same persisted `entry.txt` feeds physical CLI runs.
  Verify six valid API layouts and four valid physical CLI layouts, including the
  entry at unit index 1 for orders 1–5 and shared declaration reordering. Every
  negative order must retain the family’s intended located diagnostic; any missing
  entry diagnostic fails the harness. Full acceptance must report zero such
  diagnostics, not merely nonzero exits and absent output.

## Spec §5 coverage map

The JUnit class below is
`jvm/src/test/java/org/eclipse/ceylon/fenix/jvm/GenericCallableCompilerTest.java`.
The separate production runner and package-local barrier probe are in
`specs/experiments/016-generic-callables/production.py` and `ProductionAdmission.java`.

| Contract | Executed test/production assertion |
| --- | --- |
| Canonical classes/JAR | `canonicalClassesAndJar`; production canonical in both argv orders, exact 21 lines/final newline/empty stderr/exit 0; java.base jdeps |
| Closed required currying | `closedRequiredCurrying`; `curried-closed`, `curried-context`: direct/reference, empty/two/three/four lists, expression/block, saved and repeated stages |
| Generic callbacks/capture | `genericTransportAndCapture`, `genericCurriedLifetimesAndExactAssignment`; `generic-lifetime`, canonical: explicit/inferred actuals, Label/Code, T parameters/results, independent factories and stages, nested/transitive capture |
| Recursive adapters/applied references | `nestedInputsResultsAndApplications`; `nested-generic-adapters`: callable inputs/results, Box<T>, Box<Box<Label>>, forwarding T/U across declarations |
| Logical identities/one body | `logicalIdentitiesAdaptersAndFailureSeams` inspects distinct logical variables with identical Object carriers; production one-body assertion and full javap/inventory; exact logical/variance negatives, including erased applied-reference/nested signatures |
| Capture identity/owner state | `GenericRetention` reflection harness checks raw generic capture, concrete-facing adapter, identical source objects and reuse after a throwing invocation; `generic-live-owner` plus inherited M15 owner/retention controls |
| Ordering/laziness/snapshots | `curried-snapshots`, canonical first/between/second/later/third, required unused effects; inherited sequencing and closure logical-chain controls; unchanged M12 deterministic/runtime regressions |
| Abrupt completion | `stage-callee`, list1/list2/list3 first/later arguments, `curried-body`, `generic-callback`: exact prefix, no AFTER; inherited throwing/state-RHS controls and reflection retention |
| Semantic negatives | Wrong arity per list, generic argument/result/variable signatures, invalid variance, control transfer and definite assignment retain located original frontend diagnostics, including later-list defaults/variadics |
| Admission negatives | `exactLogicalBoundariesAndOpaqueGuards`, `explicitJavaActualsAndDependenciesRemainIsolated`; production scalar/String/Boolean/null/optional/union/callable actuals, variance, storage, generic/open/constructor/Java references, generic owners, mutable capture, curried members, multi-list lambdas, void/default/sequenced/functional/named/spread forms, bounds and opaque-T operations |
| Batch barrier/permutations | Every production family alone, mixed and reversed, plus actual filename/package/declaration permutations; six fail-fast API batches each; CLI exit 1/located stderr/no success output/destination/staging. Meaningful untaken variants remain active |
| JVM limits | `stageAndCaptureSlotLimitsBeforeEmission`: oversized static/stage/capture shapes; `slotBoundariesExecuteWithoutSmallArityCaps`: 255-slot static and 254-slot stage/capture execution |
| Layout/maps/isolation | Canonical binary inventory, javap final fields/descriptors/forbidden ABI types; every canonical binary attacked in class-directory and JAR dependencies; mapped body/stage/adapter/cast anchors. Copied distribution, scrubbed Java overrides, fresh home, standalone classes/JAR, explicit throw helper audited separately |
| Dependencies/publication/internal failures | New generic dependency-mutation, output-race/sentinel, internal-failure evidence tests; all predecessor infrastructure/processor/path/collision/publication gates remain active |
| Regressions | Fresh clean ordinary JUnit; complete M16; M6–M15, current M11 aggregate (not duplicate legacy matrix), M14 untaken, verify-jvm and verify-java-interop sequentially |
| Preservation | Frozen source/preservation manifests; 26 bootstrap samples match pinned bytes separately from execution. No library/native imports/edits or trusted body emission; new complete unchanged library closures zero |

The four formerly excluded M15 production forms (generic immutable capture,
generic signature, generic applied-reference signature and top-level currying)
now have behavior positives and adjacent mutable/owner/curried-member negatives.
The old CallableCompilerTest generic-capture negative now exercises mutable T
capture. No tests were disabled. Historical M16 run.py, RepresentationProbe.java,
source-manifest.json, canonical sources/oracle and earlier evidence remain intact.

## Completed candidate evidence

From the E: project root with Temurin 25.0.4.1+1:

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
./gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
./gradlew.bat :model:test --rerun :typechecker:test --rerun :jvm:test --rerun :cli:test --rerun --offline --console=plain
python specs/experiments/016-generic-callables/production.py --jdk $env:JAVA_HOME
```

Clean regeneration/check/staging passed in 12m22s, all 25 tasks executed and 293
tests passed. A production-fixture typo then caused the first acceptance attempt
to reject at the wrong boundary. The single mutable-T block-lambda string was
corrected in M15/M16 production runners without changing compiler/JUnit/build/
canonical inputs. That failed/interrupted acceptance is preserved in history.
After refreezing, the fresh full ordinary JUnit command above passed in 11m51s:
157 JVM, 35 CLI, 101 typechecker, zero failures/errors/skips. Production compilation
was up-to-date; all three test tasks executed freshly.

M16 default production passed **613 commands**, **114 negative families** and
**684 API rejection batches**, with four exact canonical class/JAR oracle matches.
Evidence: `build/acceptance-generic-callables/20261114-032413-7d5976ab/`.
All 14 sequential gates passed, including M6–M15, the current M11 aggregate's
280 fresh named cases, M14 untaken, JVM infrastructure and 190-process Java interop.
The complete commands, exits, times, XML snapshots and freeze manifests are under
`build/m16-final/`: `gates.json`, `complete.json`, `clean.log`,
`refreshed-junit.log`, `final-counts.json`, `final-test-results/`,
`source-inputs.json`, `fixture-correction.json`, `preservation.json` and
`clean-distribution-sha256.json`. `final-audit.json` verifies all expected exits,
four canonical launches, frozen hashes and the empty index. The history table
links each gate's raw evidence.

All 574 frozen non-documentation inputs and five clean distribution JARs still
match their final hashes. The canonical has 44 inventoried binaries (12 signatures,
29 stage/capture/adapter classes, two source types and Program); both forms depend
only on java.base. No known unresolved implementation issue remains from these
checks; independent review is the next step, not a completed claim.

## Reproduce and review limits

Use JDK 25 from the project root. Focused reviewer checks can select
`*GenericCallableCompilerTest`, `*CallableCompilerTest`, `*GenericReferenceCompilerTest`
and `*ConditionalExpressionCompilerTest` through `:jvm:test --tests ...`, then run
the separate production runner with `--jdk`. Its `--smoke` option is explicitly
incomplete execution feedback; only the default run is full M16 acceptance.
The runner serializes its commands; four API fragments execute sequentially with
their existing 600-second per-process bound. No validation deadline override,
copied source tree or overlay is used for this candidate.

Audit exact argument/callee snapshots, same-carrier application distinctions,
transitive captures and helper inventories with independent additional probes.
Runtime maps promise real 1-based anchors, not exact stack/column remapping.
Input/hash/argv/source audits do not establish OS-enforced network or filesystem
denial. The throwing Java helper is an explicit local dependency, separate from
ordinary java.base-only application output.

All new executions are synthetic compiler prerequisites. Synthetic flip/both are
not original not/and/or. Newly demonstrated complete unchanged original-library
execution closures: **zero**. Library API/source/native changes, trusted library
emission, runtime policy, callable variance/storage, scalar/null generic domains,
boxing/reification, mutable cells and String predicates remain outside this work.
