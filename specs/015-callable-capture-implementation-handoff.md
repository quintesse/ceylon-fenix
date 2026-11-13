# M15 implementor handoff

**Historical handoff:** M15 is now closed after independent review and user
authorization; see [closure §15.5](../docs/history/milestone-15-callable-capture.md#155-milestone-closure-2026-11-13).
The instructions and pending statements below describe the earlier handoff stage.

2026-11-13. **ACCEPTED FOR IMPLEMENTATION.** The user accepted
[spec 015](015-callable-capture.md), including its exact scope, private representation
and all three checkpoints; [authorization §15.2](../docs/history/milestone-15-callable-capture.md#152-user-acceptance-and-implementor-handoff-2026-11-13)
records that decision. Implement the complete accepted milestone. Do not request
approval again or stop after one checkpoint. Closure and commits require subsequent
user authorization; implementation acceptance does not supply it.

## Read first and preserve the baseline

Work in `E:\ProjectsOther\ceylon\ceylon-fenix`. Read AGENTS.md and PLAN.md first,
then spec 015, its [investigation](015-callable-capture-investigation.md),
[history](../docs/history/milestone-15-callable-capture.md) and
[probe/fixture README](experiments/015-callable-capture/README.md).
Read specs 012–014 and their relevant review/fix records as needed for affected
paths, especially M12 §§12.4–12.6, M13 §§13.4–13.6 and M14 §§14.4–14.5.
Inspect actual current source before editing; the investigation identifies seams.

M1–M14 are closed at baseline `7a42961`. Preserve existing uncommitted planning
documents, probes and fixtures; they are part of the accepted work, not disposable
changes. Inspect git status first. Run commands from this project directory.
Treat the sibling checkout as reference material only. Do not import it into
build/runtime paths or depend on its generated artifacts.

## Accepted contract

Spec 015 is authoritative; this handoff summarizes execution priorities without
expanding it. Admit closed required-arity callable signatures, top-level function
references, bound shared source method references, expression/block anonymous
functions, immutable lexical/owner capture and indirect invocation. Support
nested callable results/capture and exact logical signature transport using the
existing primitive and source-reference carriers.

Use one private invocation interface per exact logical signature and one private
static final closure class per syntactic lambda/reference site, with private final
capture fields. Keep logical type applications distinct despite shared erased
carriers. Capture by declaration identity; retain source-object identity. Capture
the owner for member operations, not snapshots of its mutable fields. Bound
receivers evaluate once at reference creation; dispatch remains virtual on invocation.
Decode genuine frontend Callable/tuple type metadata without admitting tuple values,
scalar generic actuals or the native Callable ABI.

Do not add mutable-local capture/cells, callable variance conversions, T-dependent
callable signatures/captures, generic function references, multiple parameter lists,
defaults/variadics/named/spread calls, callable fields/properties/constructor inputs,
void/Anything/nullable callable signatures, unions/Finished/protocol iteration,
library linking or new runtime dependencies. Preserve every exclusion in spec §2.
In particular, capturing an immutable reference to a mutable M14 object is allowed;
capturing a mutable local even for read-only use is excluded. Forming a bound
reference from a mutable receiver local evaluates that local once and is allowed.

Keep JDK 25, standalone Gradle, ordinary classes/JARs and explicit local Java inputs.
No CMR, JBoss, compiler fork, remote discovery, Ant, seeds or sibling dependencies.
No library source/API/native changes are authorized. String predicates remain parked.
The final goal stays full Ceylon/library source compatibility; these are temporary
execution boundaries, not changes to the language/library contract.

## Implementation sequence

1. Trace syntax admission, callable model decoding, declaration/type identity,
   signature substitution, source references and direct-call lowering. Introduce
   closed callable descriptors and IR operations without turning them into opaque
   Object values. Intern signatures structurally, not by physical erasure. Keep
   M13 scalar-generic and P2 scalar-only operation guards intact.
2. Complete checkpoint 1: top-level/bound references, callable transport and
   indirect calls. Preserve virtual slots, default dispatch and existing result
   recovery. Exercise zero/one/multiple arities and exact-signature negatives.
   Anonymous-function forms remain rejected until their complete lowering exists.
3. Complete checkpoint 2: anonymous expression/block bodies, immutable lifetime,
   nested/transitive capture and semantically legal owner capture. Use explicit
   nested lowering contexts for owner, result and loop targets; a lambda's return
   must return from that lambda. `this` must denote the source owner, not its
   generated closure. Retain frontend definite-assignment/self-escape checks.
4. Complete checkpoint 3: integrate all body/creation/invocation paths with
   ExpressionRegions once. Callee precedes arguments; prior values are snapshotted
   before later region effects. Preserve M12's nonexponential logical traversal
   and M14's constructor, private field/write and failure-order semantics.
5. Inventory every signature/site/source binary before emission and collision
   validation. Preserve generated reference isolation, dependency rechecks,
   source/module/processor-path isolation, maps and atomic nonreplacing publication.
   Unsupported unused bodies/untaken paths must fail the whole batch before emission.
6. Complete spec §5, add a separate production acceptance runner and evidence,
   update implemented usage and PLAN, and prepare an independent review handoff.
   Preserve run.py/BaselineProbe and prototype evidence as the historical baseline;
   they intentionally expect preimplementation rejection and are not postimplementation
   acceptance suites. Do not rewrite history to make those old expectations pass.

Routine IR structure/helper names/test organization may be resolved autonomously.
If an accepted form cannot be lowered soundly with the agreed representation,
present a concrete reproducer and alternatives; do not silently narrow the scope
or add a deferred representation/runtime feature.

## Acceptance and reporting

The three-file [canonical Ceylon application](experiments/015-callable-capture/candidate/)
and [31-line oracle](experiments/015-callable-capture/candidate.expected.txt) must
remain unchanged and execute through Fenix in class-directory and executable-JAR
forms, exit 0, empty stderr, exact normalized stdout including final newline.
At planning time only independent frontend checks and a handwritten Java prototype
succeeded for M15. Actual Fenix control execution was M14's 26-line fixture.
Do not count prototype execution as compiler execution.

Cover every spec §5 row: positive carriers/signatures/capture/dispatch, semantic
and admission negatives, callee/receiver/argument ordering and abrupt completion,
nested lazy regions, whole-batch barriers with actual file/declaration/package
permutations, maps/layout, copied-distribution isolation and publication. Reversing
argv alone does not change sorted source traversal. Use fail-fast emitter/publication
hooks. Check all newly generated binaries and references adversarially. Include
opaque-T/callable scalar-operation bypasses in unused and untaken closure paths.

Run a fresh clean offline regeneration/build/test/staging gate on JDK 25:

```powershell
./gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
```

Then run the applicable existing M1–M14 acceptance/production gates using their
documented commands (M14 history §14.3–14.4 and per-milestone experiment READMEs
identify them), plus the new M15 production matrix. Preserve M12 deterministic
and runtime chain tests, M13 invoked/unused/untaken P2 guards and M14 state,
initialization, identity and failed-RHS tests. Replace old exclusions only when
intentionally admitted, with positive replacements and adjacent negatives; never
skip tests to obtain a pass. Distinguish fresh test runs from cached/up-to-date tasks.

Append dated implementation evidence to history §15.3: reproducible commands,
exit/output/oracle results, tests, diagnostic/map samples, hashes/binary inventory,
isolation checks and limitations. Update PLAN to implemented/awaiting independent
review only when supported; do not claim independent review, closure or a commit.
Provide the reviewer with changed paths, spec coverage, rejection families and
remaining concerns. No newly demonstrated complete unchanged original-library
closures are promised: report **zero** unless separately authorized work actually
establishes one. Synthetic `negate` is not original `not`; source inspection and
frontend success do not establish library execution.
