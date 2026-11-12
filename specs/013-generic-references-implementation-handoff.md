# M13 implementation handoff

Implement Ceylon Fenix M13 under [accepted spec 013](013-generic-references.md).
The user accepted the entire bounded proposal on 2026-11-12; [history §13.2](../docs/history/milestone-13-generic-references.md#132-user-acceptance-and-implementor-handoff-2026-11-12)
records authorization. Proceed through all four checkpoints and validation without
asking again about accepted decisions. Deliver a tested implementation ready for
independent review. **Do not close M13, stage for commit or commit.**

## Startup and authority

Work in `E:\ProjectsOther\ceylon\ceylon-fenix`; run commands from that root.
Inspect HEAD, status and diffs first. At handoff HEAD is `6190269`, M1–M12 are
closed, and M13 planning/handoff files and synthetic experiments are intentionally
modified/untracked. Preserve those files and unrelated edits; do not reset them.

Read:

1. AGENTS.md, PLAN.md, README.md and spec 013 in full. The spec is authoritative
   for admission, exclusions, representation, oracle and complete validation matrix.
2. The M13 investigation, history §13.1–13.2, experiment README, all three canonical
   candidate sources, expected output, BoundaryProbe.java and ErasedPrototype.java.
3. The library-reuse report's preservation rules and roadmap R2–R4. Treat its older
   backend capability statements as historical, not as the current source inventory.
4. Specs 011/012 and M12 history §§12.5–12.7; follow earlier contracts only where
   affected. Preserve the logical-chain fix and its deterministic regression.
5. Actual ScalarLowering, ScalarIr, ExpressionRegions, JavaEmitter,
   CeylonJvmCompiler, relevant frontend applied-reference/substitution APIs,
   JVM/CLI tests and existing acceptance runners before editing implementation.

Set PLAN to implementation in progress when work starts. Keep generated output,
logs and experiments under ignored build directories. Preserve baseline input hashes
and evidence before clean operations. Append new dated results to M13 history.

## Accepted scope and representation

Implement exactly spec 013 §2, including:

- Immutable required shared constructor properties and formal/expression getters
  with admitted non-null source-reference/type-parameter values.
- Top-level invariant generic classes, invariant/out interfaces and ordinary generic
  top-level functions. Required positional calls with explicit/inferred arguments;
  nested applications and forwarding in-scope type parameters.
- Non-null admitted source references as concrete generic actuals only. Integer,
  Boolean and **String** are excluded, as are runtime/Java types, null, optionals,
  unions/intersections, tuples and callables. Do not infer generic eligibility from
  physical Java reference storage.
- Existing single-parent chains with checked parent substitutions, invariant
  equality and out-interface upcasts. Preserve M11 disjoint-ancestor restrictions.
- Refinement signatures equal after substitution, with result-only bridges where
  needed. Further covariant refinements and parameter-carrier adaptations stay
  excluded even when the frontend accepts them.

Use separate logical applied types and physical carriers. Erase T to Java Object
in generic transport slots; retain generated types for concrete source references
and existing primitive/text carriers elsewhere. Keep one generated type/body per
source declaration, with checked casts at erased boundaries. No monomorphization,
wrappers, descriptors, copying, added null fences or runtime dependencies.

Maintain root slot, implementation declaration and applied signature as distinct
identities. Resolve checked member/call types through substitutions, not the raw
declaration type, spelling or erasure alone. `Box<Label>` and `Box<Named>` remain
logically distinct. Unconstrained T permits opaque transport, not member access
based on an observed instantiation. Check unused generic bodies without requiring
instantiation; every concrete application in the batch must pass admission.

Emit compatible Java signatures and verify javac's covariant result bridges;
do not copy specialized inherited default bodies or introduce parameter bridges.
Keep frontend models invocation-owned and out of Java emission; routine internal
IR/API organization is yours to resolve. Do not implement a permanent library ABI.

Preserve receiver-before-arguments-before-body order, single evaluation, snapshots,
short circuits, abrupt completion, text null-state, existing M7 loop behavior,
virtual dispatch, source locations and generated-name isolation. Casts must not
duplicate receivers or move work across expression regions. Preserve one-time
operand lowering in ExpressionRegions and avoid exponential substitution traversal.

No generic member methods, contravariance, covariant classes, explicit constraints/
defaults, reification, reference conditional/default results, new initialization/
mutable state, callables, diamonds, superclass or runtime/library imports. Consult
the spec for the full exclusion list; this summary does not broaden it.

Keep JDK 25, standalone Gradle, ordinary classes/JARs, explicit local dependency
inputs and the phase/publication boundaries. No CMR, JBoss, compiler fork, sibling
build artifacts, remote discovery, seed or implicit runtime input. Do not rewrite
original library declarations/bodies or change their public API. This milestone
demonstrates compiler prerequisites, not a complete original-library closure.

Resolve routine implementation/test failures autonomously. If correctness requires
expanding an excluded form, representation beyond the accepted erasure/result-bridge
scheme, semantics or dependency policy, present concrete options before that
expansion. Continue independent in-scope work; do not silently widen or narrow M13.

## Four runnable checkpoints

1. Reference properties: exact non-generic storage/getter/refinement, Box(Label)
   execution, identity/order controls and adjacent nullable/state exclusions.
2. Generic top-level transport: explicit/inferred carry/first, distinct source types,
   argument order and scalar/null exclusions; one emitted function body.
3. Invariant containers: generic classes/interfaces, nested storage and exact
   same-carrier signatures; distinct logical instantiations, invariant rejection
   and unused unsupported bodies.
4. Substituted producer dispatch: out interfaces, parent substitutions and result
   bridges; full canonical class/JAR execution, entire matrix, regression/isolation
   gates and independent-review handoff.

Leave each checkpoint runnable, with located rejection for remaining forms. Do
not stop at a smaller checkpoint and describe the accepted milestone as complete.

## Production acceptance and regression

Create `specs/experiments/013-generic-references/production.py` separately. Preserve
run.py, BoundaryProbe.java and ErasedPrototype.java as the M12 rejection/handwritten
representation baseline; they are not future passing production acceptance. Replay
against preserved baseline compiler inputs only if needed. Preserve the canonical
candidate and its exact 12-line expected output; do not edit them to fit faulty
lowering. Actual Fenix class/JAR execution is required, not Java prototype output.

Implement every group in spec 013 §5. In particular:

- Verify seven canonical binaries (Program and six source types), result bridge
  descriptors/dispatch, identity preservation, two distinct generic instantiations
  sharing one physical class, and java.base-only runtime dependencies.
- Test direct/deep and fixed/generic parent substitutions, multiple parameters,
  nested arguments, aliases, same-spelled unrelated declarations and actual file/
  declaration/member permutations. Reversing CLI arguments alone is insufficient.
- Cover effects/throws in receivers, arguments, getters and inherited bodies,
  earlier operand snapshots before later M12 region work, repeated reads versus
  snapshots and skipped throwing paths with exact traces.
- Test every excluded family in unused declarations, untaken code, mixed batches
  and always-overridden defaults where meaningful. API fail-fast emitter/publication
  hooks must remain untouched on rejection; require empty artifacts. CLI failures
  require located diagnostics, empty success stdout and no output/staging residue.
- Separate parsing, syntax admission, semantic checking and typed admission in
  reports. Check exact map coordinates, no internal javac/exit-3 user errors,
  collisions for all generated binaries, hostile names, input mutation/isolation,
  processor/source/module isolation and publication nonreplacement/races.

Use focused tests while developing, then execute the final gates below. Confirm
local JDK and flags first; commands are instructions, not already executed M13
evidence. Check each exit; fix failures before continuing. Adapt an old negative
only when M13 explicitly admits it, replacing it with positive behavior and
adjacent negative coverage, and record each replacement. Never disable tests.

```powershell
$m13Jdk = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
$env:JAVA_HOME = $m13Jdk
& "$m13Jdk/bin/java.exe" -version
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -SkipBuild -JdkHome $m13Jdk
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $m13Jdk
python specs/experiments/006-nullable-text/run.py --jdk $m13Jdk
python specs/experiments/007-bounded-loops/run.py --jdk $m13Jdk
python specs/experiments/008-reference-objects/run.py --jdk $m13Jdk
python specs/experiments/009-interface-implementations/production.py --jdk $m13Jdk
python specs/experiments/010-interface-properties/production.py --jdk $m13Jdk
python specs/experiments/011-interface-chains/production.py --jdk $m13Jdk
python specs/experiments/012-conditional-expressions/production.py --jdk $m13Jdk
python specs/experiments/013-generic-references/production.py --jdk $m13Jdk
git -c core.whitespace=cr-at-eol diff --check
```

Inspect fresh test reports; do not reuse historical counts as current evidence.
M1/M2 and JVM/CLI checks are included in clean check; M5 behavior remains covered
by current interop/JVM/CLI tests, not its historical investigation overlay. Preserve
M12 deterministic long-chain and runtime order/laziness regressions. Verify copied
distribution/source execution with fresh output paths and empty home; no compiler
JARs at application runtime. Verify no sibling dependency, accurately distinguishing
source/argv/hash audits from OS-enforced filesystem or network denial.

## Finish for independent review

Append dated implementation evidence with exact commands, exits, counts, oracle,
bridge/maps/inventory results, failures/corrections, replaced negative assertions,
evidence paths and limitations. Update README and implemented usage only for verified
behavior. Mark M13 implemented/awaiting independent review only after every acceptance
obligation passes; otherwise state what remains. Keep M1–M12 closed.

Create `specs/013-generic-references-review-handoff.md` with coverage mapping, review
seams and reproducible checks. Clearly separate source inspection, frontend checking,
handwritten representation and actual Fenix execution. Report zero newly demonstrated
complete original-library closures unless genuine complete closure evidence exists;
this accepted scope does not promise one. Do not claim independent review of your
own work. Deliver the worktree and review instructions without closure or commit.
