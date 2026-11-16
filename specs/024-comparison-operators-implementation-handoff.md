# M24 implementor handoff — after approval

**Approved by the user on 2026-11-16, including the dispatch decision.** Start at closed M23, `62192a13e6650146da8441b27e63a5b2fe83ba58`. The [scope and oracle](024-comparison-operators.md) and [baseline probes](../docs/history/milestone-24-comparison-operators.md) define what changes. Approval must settle the observable relational dispatch policy before implementation.

## 1. Prove one real operator call

Read `ExpressionVisitor.checkComparable`, `checkOperandTypes`, `visitCompareOperator` and `visitComparisonOperator` in the typechecker. The checked operands/result supply the necessary types. Operator syntax has no explicit named-call target. Resolve the original language Comparable supertype from the receiver's checked type, validate its applied argument and identify the intended member from that verified declaration. A spelling match on the receiver or membership in the broader M23 family of renamed self protocols is insufficient.

In `jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java`, start with the syntax allowlist, `expr`, the Comparable/Comparison selection in `lower`, `validateApplication`, `directSelf` and `call`. Try the spec's exact interface receiver and concrete right operand with `<=>` first. Its inferred result has a legitimate existing Comparison carrier and must preserve object identity for subsequent `.reversed`, `.string` or `===`. Use the M23 proof of the *specific* direct application `K satisfies Comparable<K>`. Validate the checked right operand against the substituted parameter before adapting it to the erased slot. A shared narrow helper with named-call lowering is reasonable where the semantics match; keep the existing interpretation of explicit method-call targets.

Build the ordinary `ScalarIr.MemberCall` bound to the real root slot with the operator's source location. `ExpressionRegions` already sequences receiver then arguments, and `JavaEmitter` already emits virtual calls. Use existing invocation-owned declaration identities in `VerifiedComparableUnit` and `VerifiedComparisonUnit`. Current accepted receivers always refer to the genuine interface through a satisfaction clause or an exact view. Preserve existing directional selection, including omission in a standalone Integer-relational program. No new original unit or pin is expected. A typed rejection must occur before generation if model proof fails.

## 2. Add the relational forms and cover dispatch

Bind each of the remaining nodes using the spec table. Keep the existing Integer relational path. Do not let the allowlist change admit unrelated three-way operands or chained WithinOp. Share the single evaluated operands with the selected call, and keep short-circuit regions lazy. Cover concrete and interface receiver types, all comparator outcomes, the physical identity of the three-way result, evaluation order and a printing override reached through an exact interface view. Inspect the generated source/map for an operator call attributed to the caller and default-body execution attributable to the original Comparable resource. There is no new original-body count to report.

The existing `GenericReferenceCompilerTest.recursiveProtocolsRejectOutsideDomainBeforeEmission` has **two expectations M24 intentionally supersedes**: `a < b` and `a <=> b` for matching Ranks. Move both to the positive operator coverage. Preserve unrelated negative cases. Keep an independently observable well-typed, unsupported operand in the batch (for example `Boolean bad()=> "A"<"B";`) and assert that its location precedes emission/publication. Wrong right operand and lookalike protocol cases in the investigation are frontend errors. `Comparable<String>`, unsupported general constraints and cross-class satisfaction keep their current boundaries. Integer three-way and WithinOp should have their own observable rejection cause, using the existing batching approach where possible.

## 3. Package and validate

Extend the existing `jvm/.../GenericReferenceCompilerTest.java` family and `cli/.../CompileCommandTest.isolatedComparableUnitAndRejectedPublication` with the ordinary `cli/src/test/resources/programs/comparable/` fixture. Retain its named calls and their established oracle, appending operator coverage or sharing equivalent existing declarations. Test the specified operator output as a contiguous block if the same process also prints the existing named-call output. Reuse the real class and JAR launches, jdeps check, and publication checks already in this relocated family. Keep verification through the API for ordinary model/lowering behavior. No new CLI launch per operator or truth-table row is needed.

During edits use the existing filtered tasks, e.g.:

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' --offline --console=plain
.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedComparableUnitAndRejectedPublication' --offline --console=plain
~~~

For the proposed production lowering change affecting generated programs, freeze the implementation, build inputs and fixtures, then time **one** clean offline wrapper run through exit:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$completionExit = $LASTEXITCODE
$timer.Stop()
$timer.Elapsed.TotalSeconds
$completionExit
~~~

Require exit 0, all participating test tasks freshly executed, real CLI and packaged runs, zero unexpected failures/errors/skips and strictly less than 600 seconds. Closed M23 had only 18.677 seconds of margin. Use existing process/bootstrap setup, preserve prior coverage, and report measured costs if the budget cannot be met. Record the actual command, environment, elapsed time, exit, counts, coverage changes and frozen candidate identity in [development feedback](../docs/history/development-feedback.md) and the [milestone history](../docs/history/milestone-24-comparison-operators.md). Update usage and PLAN to implemented status only after delivery. Independent review may reuse matching evidence under the [development guide](../docs/usage/development-feedback.md).
