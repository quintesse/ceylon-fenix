# M16 implementor handoff

2026-11-14. **ACCEPTED FOR IMPLEMENTATION.** The user accepted
[spec 016](016-generic-callables.md), including its exact scope, private
representation and all three checkpoints; [authorization §16.2](../docs/history/milestone-16-generic-callables.md#162-user-acceptance-and-implementor-handoff-2026-11-14)
records the decision. Implement the complete milestone without requesting that
approval again or stopping after one checkpoint. Independent review, closure and
commits are later steps; do not close M16 or commit without further instruction.

## Read first and preserve the baseline

Work in `E:\ProjectsOther\ceylon\ceylon-fenix`. Read AGENTS.md and PLAN.md first,
then spec 016, its [investigation](016-generic-callables-investigation.md),
[history](../docs/history/milestone-16-generic-callables.md),
[experiment README](experiments/016-generic-callables/README.md) and
[development-feedback guide](../docs/usage/development-feedback.md).
Read spec 015 and M15 history §§15.3–15.5; follow relevant M12–M14 specifications
and review/fix records for changed paths. Inspect actual current sources before
editing; the investigation's seam table is a starting map, not an implementation.

M1–M15 are closed. Language baseline is `975ae32`; planning/probe tooling baseline
is `83d07d3`, after selectable M11 acceptance and profiling/sharding. Inspect git
status and HEAD first. Preserve uncommitted planning documents, handoff, probes,
manifest, canonical sources and oracle. They are accepted inputs, not disposable
working changes. Run commands from this project directory. The sibling checkout
is reference-only at `060c4faecbcf0f334565832354683b4bb1d31e2c`; no build/runtime
input or generated artifact may come from it.

## Authoritative scope and representation

Spec 016 is authoritative; this handoff adds no language feature. Implement:

- Reference-only generic callable parameters/results, local transport, forwarding
  and indirect invocation, including nested callable signatures and source
  applications containing eligible function type parameters.
- Immutable generic value/callback capture, including transitive nested capture.
- Required curried non-void top-level functions with explicit admitted final
  results, expression/block bodies, empty/multiple lists and separately reusable
  stages; non-generic top-level curried function references.
- Top-level `in` type parameters where frontend-valid, without admitting callable
  variance conversions. Preserve all existing M1–M15 behavior.

Keep M13's actual-type boundary: admitted non-null source references/applied
references and eligible forwarded variables. Fixed scalar signature leaves are
allowed, but Integer/Boolean/String are not generic actuals. Logical callable
agreement is exact after semantic substitution. T and U, or Box<A> and Box<B>,
must not become interchangeable merely because their JVM carriers coincide.

Retain one erased implementation per source generic declaration. Represent logical
variable identity explicitly, separate from Object/reference/primitive carriers.
Use private typed adapters only at proven substitution boundaries, with final
captured targets and effect-free construction. Adapt nested callable results at
invocation without eagerly executing them. Generic-to-generic forwarding must
preserve caller/callee substitutions. No specialization or generic-body checking
only at observed instantiations; unused generic bodies must pass admission too.

Lower n lists into n−1 inferred closure stages using checked models and typed IR.
Only the final stage executes the declared body. Evaluate each list's callee then
arguments once left-to-right, including arguments unused by the body. Repeated
stage invocation must not repeat earlier-list effects. Preserve source-object
identity, independent factories, transitive capture and invocation-local loop/
return contexts. Check JVM method/stage/capture slot limits before emission.

Do not add callable generic actuals/storage/properties/constructor inputs,
generic/curried members, generic function references, open-bound references,
generic owner capture, mutable lexical cells, callable variance, multi-list
lambda syntax, defaults/variadics/named/spread/functional parameters, void curried
results, scalar/null/union/Java generic actuals, bounds/reification, tuple values,
union/Finished/iteration, or new control forms. Keep opaque-T scalar-operation
guards. These are temporary compiler boundaries, not library API changes.

No library edits/imports/native adaptations, trusted bootstrap-body emission,
runtime bundle/flag/policy, native Callable ABI, descriptors, boxing, Object-array
dispatch, compiler fork, CMR/JBoss, Ant, seeds or remote discovery. Preserve JDK 25,
standalone Gradle and ordinary classes/JARs. String predicates remain parked.

## Complete all three runnable checkpoints

1. **Closed required currying.** Add non-generic top-level stages/references and
   demonstrate two/three/empty lists, deferred expression/block bodies, repeated
   partial application and correct ordering. Keep remaining unsupported forms
   rejected. Preserve M15 callable/dispatch behavior.
2. **Single-list generic callbacks and immutable T capture.** Add logical variable
   identities, exact substitutions, typed input/result adapters and transitive
   capture. Exercise generic apply/keep/forward, two distinct actual types, nested
   callback inputs/results, identity, one-body layout and opaque-T negatives.
3. **Generic required currying and full acceptance.** Compose the mechanisms
   without recognizing predicate names. Execute the complete canonical application,
   cover generic `in` forms and every spec §5 row, then prepare independent review.

Primary seams are ScalarLowering's function/call/reference/callable/closed/capture/
consume/adapt paths, ScalarIr logical types and callable/closure records,
ExpressionRegions, JavaEmitter and CeylonJvmCompiler's binary inventory/barriers.
Do not change bootstrap source selection or reserved-package validation.

Preserve M12's one traversal per expression region and snapshots before later
effects, M13's P2 opaque-generic guards and logical application checks, M14's
initialization/state/failure semantics, and M15's closure/owner/virtual dispatch.
Inventory every stage/adapter/helper before collision checks and emission; keep
maps, external type tracking, dependency rechecks, empty javac paths, -proc:none,
nonreplacement/atomic publication and retained internal-failure evidence.

Routine IR/helper/test organization decisions are autonomous. If an accepted form
cannot be lowered soundly within this convention, present a concrete reproducer
and alternatives; do not silently narrow admission, weaken assertions, or import
an excluded runtime feature.

## Acceptance, evidence and delivery

Preserve the [canonical three-file application](experiments/016-generic-callables/candidate/)
and [21-line oracle](experiments/016-generic-callables/candidate.expected.txt).
Require actual Fenix compilation and exact class-directory/JAR execution, exit 0,
empty stderr and final newline. At planning time the candidate only typechecked;
the oracle ran in handwritten Java, and actual Fenix execution was the M15 control.
Do not treat either as passing M16 or original-library execution.

Cover every spec §5 row: logical substitutions/nested adapters, capture/lifetime,
stage deferral/reuse, sequencing/laziness, abrupt completion, semantic/admission
negatives, JVM limits, maps/layout, isolation/dependencies/publication and
regressions. Test unused and untaken bodies and mixed batches with fail-fast
emitter/publication hooks. Reverse argv and physically permute file/declaration/
package order; argv reversal alone does not change sorted traversal. Retain
original semantic errors and located unsupported diagnostics before emission.

Preserve planning run.py/prototype/source-manifest and historical results. Add a
separate production acceptance runner and coverage evidence. Replace prior
negative expectations only for forms expressly admitted here; add behavior
positives plus adjacent exclusions. Never disable tests to obtain a pass.

Follow development-feedback tiers: focused affected tests without clean while
editing, mapped neighboring regressions/canonical smoke at checkpoints, and the
JVM suite for broad lowering changes. Freeze compiler/fixture/build inputs before
one fresh final clean offline gate:

```powershell
$env:JAVA_HOME = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
./gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
```

Then run the new complete M16 acceptance and the guide's applicable predecessor/
infrastructure inventory sequentially. Use M11's current acceptance.py aggregate
and assertion ledger, not both old and new full matrices. M12–M15 production and
M14 untaken gates remain active. Run one suite at a time; diagnose host stalls
before retrying. Do not silently extend deadlines or count cached/interrupted
attempts as fresh passes. Any copied-source validation must record exact hashes,
overlays, paths and limits; normal application/performance bounds remain intact.

Append dated implementation evidence to history §16.3: commands, exits/timings,
fresh versus cached test counts, canonical stdout, hashes, binary inventories,
diagnostics/maps, rejection/permutation coverage and isolation limitations.
Update implemented usage and PLAN only to the observed status. Produce
`specs/016-generic-callables-review-handoff.md` mapping spec requirements to tests,
changed seams and evidence, with any unresolved concerns explicit.

Deliver a validated implementation ready for independent review. Do not claim
independent review yourself, close M16 or commit. Report **zero newly demonstrated
complete unchanged original-library execution closures**: synthetic flip/both
are not original not/and/or. Library preservation and execution accounting remain
separate from compiler prerequisite success.
