# M13 independent-review handoff

Review the implementation of accepted [spec 013](013-generic-references.md) at
uncommitted HEAD `61902695fc2a8675bdd9b5d4a32cca0a99a896ba`. M1–M12 remain
closed. M13 is implemented and validated but is neither independently reviewed
nor closed. Do not treat this implementor handoff or its evidence as independent
review, and do not commit or close M13 without later user authorization.

## Worktree and authority

Start with `git status --short --branch`, `git rev-parse HEAD` and the complete
diff. The M13 plan/spec/investigation/handoff/history/experiment files were already
uncommitted inputs at implementation start; preserve them and unrelated work.
Read AGENTS.md, PLAN.md, spec 013, the [implementation record §13.3](../docs/history/milestone-13-generic-references.md#133-implementation-and-validation-2026-11-12)
and this file. Consult the investigation and historical `run.py` only to distinguish
pre-implementation rejection/frontend/handwritten evidence from actual execution.

Review against the exact accepted boundary. Do not request scalar/String generic
actuals, reification, generic members, parameter bridges, reference conditionals,
new initialization/state, callables, diamonds or runtime/library imports as M13
fixes. Conversely, do not accept an implementation that silently widens to them.
No library source/API/body change, new dependency, public ABI or complete original
library closure is authorized or claimed.

## Implementation map

| Contract area | Primary implementation / tests |
| --- | --- |
| Erased physical carrier | `ScalarIr.Kind.ERASED`, `JavaEmitter.type` |
| Checked cast at recovery boundary | `ScalarLowering.adapt`, `JavaEmitter.expression("cast")` |
| Syntax and generic declaration admission | `ScalarLowering.SYNTAX`, `validateTypeParameters` |
| Concrete applied-argument boundary | `validateApplication`, `validateGenericArgument`; frontend applied references remain invocation-owned |
| Reference properties and constructor state | `stateScalar`, `objectType`, `property` |
| Generic top-level functions/calls | `function`, top-level branch of `call`; explicit and inferred target arguments |
| Generic classes/interfaces and nested storage | `objectType`, construction branch of `call`, erased state fields |
| Parent substitutions and refinements | `signatureCompatible`, frontend `getTypedReference`; existing root/member implementation maps |
| Covariant producer recovery/results | raw root-slot result plus `adapt`; javac result bridge on concrete implementation |
| Order/laziness | existing `ExpressionRegions`; conversions stay as effect-free operands and do not duplicate receiver/calls |
| Whole-batch/publication barrier | unchanged `CeylonJvmCompiler`; API negative probe asserts emitter/publication hooks stay untouched |
| Focused tests | `GenericReferenceCompilerTest`, updated adjacent negatives in JVM suites |
| Production matrix | `specs/experiments/013-generic-references/production.py` and `ProductionAdmission.java` |

The representation deliberately emits one generated nested type per source type
and one static method body per source function. Transported T slots are Object;
concrete non-generic reference slots retain their generated type. The emitter does
not retain frontend objects. Logical generic correctness is enforced during typed
admission using frontend application/substitution models; emitted erasure alone
must never decide assignment, variance or refinement compatibility.

## High-value review seams

1. Audit every use of `scalar(...)` around generic calls, construction, locals,
   assignments, returns and member reads. Ensure Object is admitted only for an
   in-scope type parameter and never becomes a semantic catch-all for Java/runtime,
   null, String or boxed scalar values.
2. Challenge application validation with nested actuals, aliases, unrelated
   same-spelled declarations, unused declarations and mixed batches. Confirm every
   concrete application is checked and invariant assignments remain frontend errors.
3. Inspect root-slot versus implementation behavior. A generic Source<T> slot must
   remain Object-returning; Fixed's concrete Label implementation must receive only
   a covariant result bridge. Look for copied default bodies, parameter bridges,
   or a concrete caller carrier accidentally replacing the virtual slot carrier.
4. Exercise parent substitution at more than one depth, generic child forwarding,
   fixed children and calls through concrete/child/root views. Exact signatures
   after substitution are allowed; further covariance and parameter adaptation must
   reject before emission.
5. Inspect `ExpressionRegions` composition. Casts must not duplicate or reorder
   receivers/arguments/getters, move work into untaken branches or reintroduce M12's
   repeated/exponential logical-chain traversal. Retain the ignored generic-call
   statement regression: Java must receive a legal invocation statement, not a cast.
6. Review fail-fast and publication guarantees: syntax rejection before checking,
   semantic/typed rejection before emission, empty result artifacts/destination,
   dependency recheck, generated-binary collision checks and nonreplacement races.
7. Check source maps at inserted casts/bridges. Casts use the originating use-site;
   javac bridges have no invented Ceylon line. Confirm diagnostics remain located
   user errors, not internal javac/exit 3 failures.
8. Inspect runner changes for M8–M12. Each replaced negative must correspond exactly
   to an M13-positive form and use an adjacent still-excluded control; no test was
   disabled or count silently reduced.

## Reproducible review gates

Use Temurin JDK 25 and run from the repository root:

```powershell
$reviewJdk = 'C:/Users/tako/.jbang/cache/jdks/25.0.4.1+1-temurin-jbang'
$env:JAVA_HOME = $reviewJdk
.\gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
pwsh -NoProfile -File scripts/verify-jvm.ps1 -SkipBuild -JdkHome $reviewJdk
pwsh -NoProfile -File scripts/verify-java-interop.ps1 -JdkHome $reviewJdk
python specs/experiments/006-nullable-text/run.py --jdk $reviewJdk
python specs/experiments/007-bounded-loops/run.py --jdk $reviewJdk
python specs/experiments/008-reference-objects/run.py --jdk $reviewJdk
python specs/experiments/009-interface-implementations/production.py --jdk $reviewJdk
python specs/experiments/010-interface-properties/production.py --jdk $reviewJdk
python specs/experiments/011-interface-chains/production.py --jdk $reviewJdk
python specs/experiments/012-conditional-expressions/production.py --jdk $reviewJdk
python specs/experiments/013-generic-references/production.py --jdk $reviewJdk
git -c core.whitespace=cr-at-eol diff --check
```

Inspect fresh reports rather than relying on implementor counts. The implementation
run observed 259 clean tests, zero failures/errors/skips; M11 341 commands/280 API
rejections; M12 308/238; and M13 78 commands/36 API rejection batches. M13's
canonical class and JAR runs must match the unchanged 12-line oracle with empty
stderr. Inventory must be exactly seven binaries, runtime dependency `java.base`,
one Object-result bridge on Fixed, no specializations or boxed scalar carriers,
and reference identity preserved.

The M13 runner records commands, hashes and summaries under a fresh ignored
`build/acceptance-generic-references/` directory. It uses copied inputs, empty home
and isolated application classpaths, but does not impose OS-level sibling-filesystem
or network denial. `run.py`, `BoundaryProbe.java` and `ErasedPrototype.java` are
historical baseline/prototype evidence and should not be counted as Fenix M13
execution. Report review findings by severity with exact source lines and distinguish
inspection from executed evidence. If there are no actionable defects, state that
explicitly, but leave closure and commit to subsequent user authorization.
