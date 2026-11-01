# M11 implementation handoff

Implement Ceylon Fenix Milestone 11 according to the accepted
[spec 011](011-interface-chains.md). The user accepted its complete bounded scope
on 2026-11-01; [history §11.2](../docs/history/milestone-11-interface-chains.md#112-user-acceptance-and-implementor-handoff-2026-11-01)
records authorization. Proceed with implementation and validation without asking
again about the accepted decisions. **Do not close the milestone or commit.**
Deliver a tested implementation ready for independent review.

## Start here

Work from `E:\ProjectsOther\ceylon\ceylon-fenix`, following AGENTS.md. First read:

1. `PLAN.md`, spec 011 in full and its linked investigation report.
2. `specs/language-library-reuse-report.md`, especially R2 and preservation rules.
3. Spec 010 and `docs/history/milestone-10-interface-properties.md` for the closed
   M10 boundary; M1–M10 remain closed at baseline commit `8b7315b`.
4. `docs/history/milestone-11-interface-chains.md` and the M11 experiment README,
   candidate files and exact expected-output file.
5. Relevant frontend/model/backend implementation and existing JVM/CLI tests.

Inspect `git status` and current diffs before editing. The planning documents and
experiment directory may still be untracked or modified; they are intentional
work to preserve, not disposable clutter. Preserve unrelated user edits. Update
PLAN to implementation in progress when work begins. Keep evidence under ignored
build output and append dated results to the M11 history without rewriting prior
results. Do not treat historical rejection/prototype evidence as new execution.

## Approved scope and constraints

Admit top-level non-generic interfaces with zero or one admitted source-interface
parent; exact implemented interface actual methods and scalar expression getters;
and transitive reference transport through admitted edges. Classes may satisfy
multiple interfaces only when their source-interface ancestor sets are disjoint.
Retain all M1–M10 behavior. Spec 011 is authoritative for every admitted/excluded
form, signature, semantic rule and acceptance requirement.

Use ordinary Java interface `extends`, class `implements`, and the existing
private default-method representation. Keep root dispatch slot, source
implementation identity and nearest inherited implementation distinct. Preserve
the original receiver, virtual dispatch, evaluation order and abrupt completion.
Frontend legality remains authoritative: Java defaults do not permit overriding
a Ceylon non-default member. No permanent library ABI is selected.

Keep multiple interface parents, repeated ancestors/diamonds (including passive
and explicitly resolved ones), re-abstraction, covariant/nullable adaptation,
bridges, generics/reification, new property carriers/forms, new state or
initialization, superclass inheritance and runtime/library imports excluded.
Do not broaden dependency policy, import obsolete infrastructure, rewrite original
library sources or add placeholder runtime behavior. This milestone provides
compiler prerequisites; it does not promise an unchanged library closure.

Resolve routine implementation details autonomously. If a necessary change would
alter language semantics, architecture beyond the accepted representation,
dependency policy or milestone scope, stop that expansion and present concrete
options/tradeoffs. Continue independent in-scope work where possible. An
unexpected test failure alone is not a reason to request renewed approval.

## Implementation sequence

Follow spec 011 §6 with runnable checkpoints and its full §5 coverage matrix.
Inspect these concrete seams before editing:

- `ScalarLowering.lower/root/memberBinding`: register all source types/members
  before uses; retain invocation-owned frontend identities and order independence.
- `objectType`: validate single-parent/disjoint ancestry explicitly. Simply
  removing the current `formalOwner` satisfaction rejection is insufficient.
- `consume`: replace direct-only reference upcasts with transitive reachability
  through admitted edges. Do not use unrestricted model subtyping to admit
  Object, generic, nullable or intersection carriers accidentally.
- Interface annotation gates: admit implemented actual methods/getters using
  resolved language identities; explicitly exclude actual-formal re-abstraction.
- `signatureCompatible/stateScalar`: retain exact signature and scalar getter
  checks through intermediate refinements; no implicit bridge support.
- `ScalarIr.ObjectType/Function` and `JavaEmitter`: reuse parent references and
  body/implementation metadata where coherent; interfaces emit extends.
- `CeylonJvmCompiler`: preserve the complete-batch diagnostic barrier, binary
  collision checks, isolated javac inputs, dependency rechecks and publication.

First establish focused graph/admission/identity tests; then make passive chains
and transitive transport execute; then exact interface refinements and the full
candidate. Finish the effects, failure, negative, diagnostic/map and infrastructure
matrix. Keep tests honest at each checkpoint: do not leave disabled tests or
permanently failing placeholders as the final deliverable.

## Production acceptance and regressions

Add `specs/experiments/011-interface-chains/production.py` as a **separate**
production runner. Preserve `run.py`, `ChainProbe.java`, `ChainPrototype.java` and
the baseline expectations as historical investigation artifacts. The baseline
runner expects M10 rejection and is not a post-implementation success gate.
If replaying it, use preserved M10 inputs in isolation, never silently convert
its assertions into M11 acceptance.

Compile the exact four candidate files using the real compiler; class-directory
and executable-JAR execution must match `candidate.expected.txt` byte-for-byte
after documented platform-newline normalization. The oracle has 25 lines and a
final newline. Do not change the program or oracle to fit a faulty implementation.
The handwritten Java prototype is not production acceptance.

Implement every coverage group in spec 011 §5. In particular:

- Test root/child/concrete dispatch, formal implementations and class actuals,
  constructor-property overrides, aliases, disjoint branches and self identity.
- Test real source/declaration/member permutations and renamed files, not only
  reversed operands: source validation sorts by source name.
- Test changing getter values, snapshots, receiver/argument/body order, short
  circuiting and throwing paths using explicit local Java utilities.
- Exercise exclusions unused, always overridden, before/after uses and in mixed
  batches with a valid entry. API fail-fast emission/publication hooks must remain
  unreached; CLI failures must be located, exit 1 and leave no output/staging.
- Distinguish parser acceptance, original syntax gate, semantic checks and typed
  backend admission. Never turn a supported-syntax semantic error into javac failure.
- Inspect exact source-map coordinates, descriptors/defaults, inheritance,
  binary inventory/collisions, receiver identity and application dependencies.

M9/M10 production runners contain simple-chain negatives that now become positive
execution cases. Replace only superseded assertions, explicitly recording their
positive replacements; preserve diamonds, re-abstraction and other exclusions.
Do not claim old command/batch totals after changing a runner; record actual counts.

Run targeted tests during development, then the complete final gates below from
the project root. Commands are implementation instructions, not results already
obtained for M11. Confirm the local JDK path and available runner flags first.
The new production.py command applies once that runner exists.

```powershell
$m11Jdk = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -SkipBuild -JdkHome $m11Jdk
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $m11Jdk
python specs/experiments/006-nullable-text/run.py --jdk $m11Jdk
python specs/experiments/007-bounded-loops/run.py --jdk $m11Jdk
python specs/experiments/008-reference-objects/run.py --jdk $m11Jdk
python specs/experiments/009-interface-implementations/production.py --jdk $m11Jdk
python specs/experiments/010-interface-properties/production.py --jdk $m11Jdk
python specs/experiments/011-interface-chains/production.py --jdk $m11Jdk
git -c core.whitespace=cr-at-eol diff --check
```

Ensure Gradle itself runs on JDK 25, as well as the explicitly supplied runners.
Use copied compiler distribution/source inputs and fresh output directories;
applications must not need compiler JARs or the sibling legacy checkout. Preserve
the canonical application's java.base-only dependency boundary. Record the
strength of isolation evidence accurately: source/argv/hash checks are not
OS-enforced filesystem/network denial.

## Finish and hand off for independent review

Append dated implementation evidence with exact commands, outcomes, failures and
corrections, test/command counts, diagnostic/map checks and evidence paths. Update
README/docs/usage only for behavior actually implemented and verified. Keep PLAN
aligned with reality: M1–M10 closed; M11 implemented and awaiting independent
review if all acceptance obligations pass, otherwise state remaining work.

Provide a concise final report of changes, why they were needed, what ran,
remaining limitations and any unresolved findings. Explicitly distinguish new
Fenix execution from baseline/prototype/source-inspection evidence and retain the
zero-new-library-closure statement. Do not perform or claim independent review
of your own implementation; prepare it for the next reviewer. **Do not mark M11
closed or commit changes.** Approval of this implementation scope is not closure
or commit authorization.
