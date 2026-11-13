# M15 independent implementation review handoff

**Historical handoff:** M15 is now closed after independent review and user
authorization; see [closure §15.5](../docs/history/milestone-15-callable-capture.md#155-milestone-closure-2026-11-13).
The instructions and pending statements below describe the earlier handoff stage.

2026-11-13. Review the working tree against closed M1–M14 baseline `7a42961`.
Implementation is authorized by history §15.2; closure and commits are not.
Read AGENTS.md, PLAN.md, [spec 015](015-callable-capture.md), the
[implementor handoff](015-callable-capture-implementation-handoff.md) and
[implementation evidence §15.3](../docs/history/milestone-15-callable-capture.md#153-production-implementation-and-validation-2026-11-13).
The implementor does not claim independent review. Preserve uncommitted planning
documents, fixtures and historical evidence. The String-predicate proposal is parked.

## Implementation seams

* `ScalarLowering`: genuine frontend Callable identity and finite required-tuple
  decoding; recursively closed logical types; structural signature interning;
  top-level/bound reference wrappers; indirect calls; anonymous expression/block
  bodies; identity-based capture frames with deterministic field ordering.
  Nested frames retain transitive captures. Owner/result/loop/initializer contexts
  are preserved across lambda lowering. Capture rejects mutable locals and opaque
  type parameters, including inside owner/bound receiver type applications.
* `ScalarIr`: logical applications remain distinct from their physical carriers.
  Callable signatures, closure bodies/final capture parameters, creation and
  indirect invocation belong to the compilation invocation. No frontend trees or
  models reach the emitter. The preexisting `Capture` is an exists-condition
  snapshot, distinct from a lexical capture frame.
* `ExpressionRegions`: closure bodies join the existing single traversal, once
  per body. Indirect operands are callee then arguments. Keep earlier operand
  snapshots, branch-local effects and M12's logical-chain fix.
* `JavaEmitter`: private invocation interfaces, private static final named site
  classes and private final captures; primitive long/boolean and existing reference
  carriers. Owner access uses the captured source instance. Bound wrappers invoke
  existing virtual slots and retain M13 result recovery. Multiple source anchors
  may share one generated Java line; this is not precise runtime stack remapping.
* `CeylonJvmCompiler`: inventory every signature/site binary before the emitter
  runs, alongside Program/source types. Existing dependency recheck, file-manager
  reference isolation, javac paths and staged nonreplacing publication stay intact.

No library source/API/native adaptation, subproject, runtime dependency/input,
compiler-time repository discovery or sibling build/runtime dependency is added.
The generated convention is private to one application, with no library ABI claim.

## Coverage to reproduce and scrutinize

Run from the project root with a provisioned JDK 25:

```powershell
./gradlew.bat clean check :cli:prepareCompiler --offline --console=plain
python specs/experiments/015-callable-capture/production.py --jdk $env:JAVA_HOME
```

History §15.3 identifies final run directories, commands, counts and limitations.
Reproduce the applicable M1–M14 gates listed there. Historical M15 `run.py` and
`RepresentationProbe.java` retain preimplementation expectations; they are not
postimplementation acceptance tests. The unchanged canonical sources and 31-line
oracle must pass through the copied production compiler as classes and a JAR,
exit 0, empty stderr and exact final newline. Expect ten binaries: Program, two
source types, two signature interfaces and five reference/lambda sites.

`CallableCompilerTest` covers references/transport, nested/transitive lifetime,
live owner/private-state access, same-spelled parameter/member identity, logical
signatures with equal erased carriers, every new binary collision, external
references in closure bodies, dependency mutation, publication races, maps,
initializer/loop scopes, opaque owners, JVM signature-slot admission and retained
internal-failure evidence. Existing M12 deterministic/runtime chain tests, M13 P2
guards and M14 initialization/state tests remain active.

The separate production runner adds scalar/reference/nested callable carriers,
zero/five-argument calls, callable methods and result bridges, loop-binding lifetime,
import aliases/packages, lazy ordering/snapshots, throwing receiver/callee/arguments/
body/nested body/write, post-failure state/closure usability and reference identity.
It checks copied hashes, primitive/final layout, java.base-only class/JAR execution,
every canonical helper collision in directory/JAR dependencies and existing-output
nonreplacement. Fail-fast API hooks exercise mixed valid/invalid batches with
actual source filename, declaration and package permutations, beyond argv reversal.
Original frontend diagnostics are compared for syntax-admitted semantic failures.

Review all exclusions even in unused bodies and untaken paths: mutable capture,
T-dependent signatures/captures/receivers, callable/scalar generic actuals, variance,
default/variadic/multiple lists, named/spread calls, function-style parameters,
generic/unbound/Java/constructor/void references, optional/Anything/union signatures,
callable state/getters/constructor parameters/conditional results, callable scalar
operations and unsupported nested syntax. Pay particular attention to M13's
Object escape hatch: it must never transport a callable or stringify opaque T.

Only old negatives deliberately admitted by M15 were replaced: bound method
references and closed lambdas now have execution controls, with callable-print,
void-reference or mutable-capture adjacent negatives. The M9/M11/M13 production
runners carry corresponding updates. Do not reinterpret older planning outcomes.

## Review boundaries

All new executions are synthetic Fenix programs. The synthetic `negate` is not
original `not`. New complete unchanged original-library implementation closures,
library imports and native adaptations are each zero. No Ceylon try/catch,
callable variance adapter, mutable cell, generic boxing, storage ABI or native
Callable integration is established. Windows/JDK 25 execution and source/argv/
hash audits do not establish OS-enforced network or sibling-filesystem denial.

Report actionable findings with reproducers and spec references. Independent
review, user-authorized milestone closure and a user-authorized commit remain
subsequent steps; do not close or commit as part of this handoff.


## Recorded validation environment

The final clean/acceptance evidence uses the byte-identical copied compiler source
tree at C:/Users/tako/.codex/tmp/m15-20261113/ceylon-fenix after native E: writes
stalled. source-copy-sha256.json records the original inputs and explicit harness
overlays; implementation remains in E:/ProjectsOther/ceylon/ceylon-fenix. The clean
wrapper run passed all 280 fresh tests (24 tasks executed). The M15 production
runner passed 339 commands, 79 families and 474 API batches; see history §15.3
for the complete regression gate results.

Optional test-only source-launch waits retain their default 30/45-second values;
this host used -PfenixSourceLauncherTimeoutSeconds=180, the source_launch_allowance.py
wrapper for Python gates, and -SourceLaunchTimeoutSeconds 180 for Java-interop
acceptance. Application/API/javac/JAR/jdeps deadlines and M12 deterministic/runtime
limits were not widened. No expected results, assertions or tests were removed.
Review these small harness changes separately from the five backend source files.
The interrupted E: and default-deadline attempts are not passing validation gates.

All required M1–M14 production/infrastructure gates also completed with exit 0;
final commands/counts/evidence are appended in history §15.3. Review the corrected
optional Java-interop launcher timeout edit separately; it passed parsing and the
actual Java-interop gate. M15 remains open and uncommitted.
