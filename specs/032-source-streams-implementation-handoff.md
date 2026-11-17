# M32 implementation handoff — source streams

**Historical implementation handoff. [M32](032-source-streams.md) closed 2026-11-17 after independent round-2 approval and explicit user closure/commit authorization.** Start from closed M31 `dab472b` plus the planning Markdown. No code/build/test change or full suite was made during investigation. See [baseline probes and provenance](../docs/history/milestone-32-source-streams.md). Deliver one milestone with these internal runnable checkpoints, without predecessor gates or new modules unless a separately explained responsibility requires them.

## 1. Checked source selection and result representation

Read `VerifiedLanguageFunction`, `VerifiedNumericUnit`, `VerifiedFinishedUnit`, `LanguageBootstrap` and `TypecheckResult` in `typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/`. Existing function verification only has a special block owner for comparing; add genuine verification of all three original stream blocks. Pin whole resources, then verify checked owner/member identities, generic arguments, variance/defaults, original formal signatures and executable dependency edges. Expose invocation-owned checked capabilities with detached-result behavior consistent with existing ones. Never forge a shortened Iterable/Category source or mutate checked signatures.

Choose a small explicit capability for complete Iterator and selected Iterable members. The latter is not a complete unit like VerifiedNumericUnit. Retain its real semantic Category<Object> edge, but do not demand/lower unselected executable defaults merely because they appear in the original file or documentation. Emit only required private protocol slots and actual implementations; preserve logical checked ancestry separately. Unselected member use must fail at the user use site. A source class's explicit unsupported member/body still undergoes ordinary validation even if unused. No fake `contains` body or throwing default stub.

In `jvm/.../ScalarLowering.java`, inspect `syntax`, `selectedOwners`/declaration selection, `selectFinished`, `selectNumeric`, top-level selection near `executableLanguageFunctions`, `closed`/kind admission, argument agreement, reference declaration lowering and actual refinement dispatch. Current syntax rejects UnionType/IterableType/IsCondition/IsOp; current kinds have only a special nullable String. Introduce semantic admission of the exact approved shapes, not blanket removal of syntax checks.

Extend `ScalarIr.Kind` and logical types to retain nullable payload and Finished alternatives; private reference carriers can be erased, but logical union agreement cannot be. Extend `ExpressionRegions` and `JavaEmitter` exhaustively for conversion/test/unbox sequencing and source locations. Use the actual existing Finished identity. Distinguish a nullable reference element from exhaustion before payload casts. A Java object carrier with checked payload conversions is simpler than allocating a result wrapper per next; a tagged result wrapper is allowed only as an internal representation that still exposes the genuine Finished result under source tests. Prefer no new public ABI. Neither design may use null as end.

Runnable checkpoint: a standalone named source Iterator<Boolean> plus Iterator<String?> produces and narrows elements/end, and an iterator over a source reference preserves identity. Prove multiple invocations/models do not share accidental mutable compiler/iterator state. Verify exact bound next references and one-evaluation captures. No claim of complete Iterable yet.

## 2. Real traversal and source-produced streams

Replace the current ForStatement choice between callback pack and literal range with a checked third protocol path. Inspect the existing Loop target, Statement/Region structures, capture scopes and loop emission before altering them. Current `capture` recognizes only positive text exists; add the bounded Finished positive/negative test and typed payload view, with scope restoration and per-iteration snapshot semantics. Keep the old range and pack paths working.

Evaluate stream once, iterator once, next once per step. Preserve factory effects, break/continue/else/return and abrupt completion. The selected Iterable iterator slot uses its checked application, not a method name match. Admit named nongeneric classes with exact views and existing mutable owner state. Implement the spec's ordinary transport positions, including optional source-reference payloads and exact callbacks. Reuse native boxes for Integer/Float/Byte; a private Boolean carrier supplies only stream/callback transport, not generalized native Boolean APIs or arbitrary Object operations.

Runnable checkpoint: direct for traversal over source Boolean/numeric/reference/nullable-text streams with trace and null tests, nested transfer targets, manual next narrowing, retained iterator/next and failed next. An optional risk probe may use an already admitted ordinary nongeneric source interface with the same approved payload/result union to check type-driven result support. It neither becomes the language's Iterable protocol nor authorizes broader user-interface generics or union shapes.

## 3. Original algorithms/defaults and publication

Select and lower the nine original bodies from the spec. The original size callback has an inferred parameter; support that checked original node without broad source syntax generalization. `each` requires actual void callable execution. Ensure inherited default calls use virtual slots, especially size -> count and each/count/any/every -> iterator. Test actual overrides and default body source maps. Select only the needed family, e.g. an Iterator-only input must not drag in all Iterable defaults or unrelated native descriptors.

Promote the exact acceptance source/oracle into ordinary JVM resources and reuse it from CLI packaging coverage. Add behavior cases in `GenericReferenceCompilerTest`/existing callable, control-flow and instance-state families as appropriate; one focused stream test class is reasonable if it clarifies ownership. Extend the existing trusted-source tests in `typechecker` (including missing/corrupt pins, expected owners, fresh invocation identity and packaged stream bytes). Extend existing CLI compile/package tests for classes/JAR launch, status/streams, errors and old-output protection. Do not multiply one fixture into separate expensive full compiler calls for every assertion.

Review risks: source/library owner selection; Category stubs accidentally emitted; nullable payload mistaken for end; Boolean false mishandled; casts before sentinel checks; losing E nullability during narrowing; callable variance/domain drift; stale narrowing after capture; receiver/source/factory/next evaluation counts; loop-else on break; inherited size bypassing a count override; source maps attributed to generated helpers; unsupported member use hidden by reachability selection.

## Validation and review evidence

Use [development feedback](../docs/usage/development-feedback.md). During edits, run affected existing families with offline focused tests and no clean. For example (include the actual stream test class if a new family is justified):

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' --tests '*CallableCompilerTest' --offline --console=plain
~~~

Completion changes generated compiler/program outputs, so freeze all production/build/tests/fixtures and time **one** required command from wrapper start through exit:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$result = $LASTEXITCODE
$timer.Stop()
"exit=$result seconds=$($timer.Elapsed.TotalSeconds)"
~~~

On the normal Windows/JDK 25 machine all test tasks must execute freshly and the invocation must take **less than 600 seconds**. Closed M31's matching baseline was 365 tests, 509.9736397 seconds; this is a historical cost, not an M32 estimate or result. Keep one suite at a time and existing bounded worker settings; diagnose stalls instead of immediately retrying. Do not cut coverage or add exclusion flags to fit the budget. An over-budget necessary suite leaves completion open.

Record command/environment/elapsed/exit/fresh task status/test totals, baseline ID retention and coverage changes in `docs/history/development-feedback.md` and link from the milestone record. Retain a complete candidate path/hash manifest and frozen code/build/test/fixture manifest, before/after comparisons and XML counts. Verify all 200 original streams against pinned upstream and fresh staged JARs, plus unchanged/documented native descriptors. Product compilation and runtime use copied distribution inputs/empty home and no sibling lookup, compiler runtime, Ceylon installation or network. Prove classes/JAR outputs under java.base and with jdeps using existing integrated coverage, not a second historical gate. Explicit upstream Git reads for provenance are distinct from build/compiler inputs.

Report the nine original bodies individually, complete Iterator plus three algorithm files, selected Iterable and zero Category body credit. Update IMPORTS and implemented usage only after delivery evidence. Record deviations or material type/ABI/scope blockers before implementing an expanded contract. Prepare the review handoff with exact candidate identity and genuine limitations; the independent reviewer may reuse the matching fresh suite and probe uncovered risks. Do not mark M32 closed or commit during implementation/review without later explicit user closure authorization.
