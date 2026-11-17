# M27 implementor handoff — original comparing

**User approved 2026-11-17. Implementation and validation completed; independently APPROVED in round 1 (review count 1), then closed with explicit user authorization to close and commit. See [candidate handoff](027-comparing-review-handoff.md).** Use [spec 027](027-comparing.md), the [baseline investigation](../docs/history/milestone-27-comparing.md) and closed M26 at `32053934145bdbe880ed6c932e36d41861d68263`.

## 1. Run the renamed factory

Use the original signature and loop block under a user name. In [ScalarLowering.java](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java), trace the initial syntax visitor, validateTypeParameters, parameterKind, functionStage, call, closed, reference and boundary. Syntax currently stops at SequencedType or at a for with an else or non-range input. Statement lowering casts every admitted for input to RangeOp. Preserve the range guard and its endpoint checks. Add structural syntax and checked-model proofs for the new declaration, list and iterator. Check unused functions too.

The model exposes a sequence type on the formal. Obtain its element via the checked unit's getSequentialElementType. Prove a genuine fixed-arity original Comparison(V,V) callable and the same declaration's V in both later-list positions. Admit the invariant and declared-in forms. Require a fully closed admitted actual and exact agreement of each supplied expression's logical signature with the substituted element before conversion to the open callable carrier. A nested open type remains open. Keep M26's recursive type/variance identity and non-null text evidence.

Add a direct-first-application path at the existing required-formal match. This list has one formal and zero or more listed actual expressions. Avoid passing its variadic tuple through the finite-callable interner. A reference to the instantiation remains unsupported. Its second list has an ordinary callable signature and may be stored, passed and invoked. A per-application private array or equivalent holds the evaluated callback values after ordinary open/closed adapters. Extend [ScalarIr](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarIr.java), [ExpressionRegions](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ExpressionRegions.java) and [JavaEmitter](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/JavaEmitter.java) as necessary for ordered operand evaluation, binding, capture and loop output. Evaluate callback factories once at first application and use a fresh traversal cursor on every invocation of the retained stage.

## 2. Lower the checked loop and comparison

Use declaration identity to relate the ForStatement input to the captured sequenced formal. Bind the immutable value iterator with its checked open callable signature. Lower ordinary indirect calls, conditions and returns with their individual source locations. Reject unapproved pack reads/escape and unapproved collection types. Distinguish normal exhaustion (including zero iterations and a final continue) from a targeted break, return or exception. Reuse loop-target identities so breaking an inner range/while preserves the outer else. These controls keep existing break and continue statements meaningful in the new loop. Test a source variant with a targeted break and an identifiable fallback, and an inner break that still reaches outer exhaustion. Admit value inequality only for genuine sealed original Comparison values/cases, whose unchanged definitions inherit identity-based equality. Verify smaller, larger and equal and the mapped throwing callback invocation.

## 3. Select the byte-pinned original block

Extend [VerifiedLanguageFunction](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedLanguageFunction.java), [LanguageBootstrap](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/LanguageBootstrap.java), TypecheckResult's executable handles and ScalarLowering's owner selection. Trusted functions currently store Tree.MethodDeclaration, including the selection map's owner type. Comparing is Tree.MethodDefinition. Widen the common handle around the actual Tree.AnyMethod, or an equivalent typed representation that retains the block. Preserve expression-body verifiers on their proper declaration kind. Bind the handle to the fresh package declaration, both lists, iterator and parameter identities, indirect call, result local, genuine case reads and returns. Scope metadata to its verified declaration. Preserve fresh/prepared and detached result behavior. Pin the actual parser bytes even when unused, and record executable ownership in IMPORTS.md.

Import-only comparing needs original Comparison (contains equal). Comparable and the two projections enter through independent uses. Keep documentation metadata inert and verify omission when nothing selects the owner. Prove one body for multiple instantiations using the original line 38 call, branch/returns at lines 39, 40 and 44, and different origins for the user comparator and caller. Include a colliding user display path.

## 4. Integrate coverage and measure completion

- Extend OriginalAndOrTest for verified identities, checker modes, full parser-byte integrity and the block shape. Reuse the existing corruption and publication coverage.
- Extend GenericReferenceCompilerTest/GenericCallableCompilerTest for explicit and inferred V, applied-reference and non-null String controls, the renamed factory, three-or-more/empty/reused/interleaved chains and abrupt completion. Include independently attributable frontend-invalid callback and checked-unsupported variance, open actual, variadic-reference/shape, loop source and escape cases. Use LoopCompilerTest where existing loop-target coverage fits. Combine compatible positive programs or batches of independent checked failures.
- Append the spec's contiguous 25-line trace to the comparable CLI fixture and expected.txt. Extend CompileCommandTest.isolatedComparableUnitAndRejectedPublication's real class/JAR, java.base, status, stderr and publication checks. Keep longer multi-callback and throwing cases in JVM API coverage. Verify physical independence on Fenix inputs separately from the explicit provenance comparison.

Run affected cases during edits, one suite at a time. Useful family commands from the repository root:

~~~powershell
.\gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' --tests '*GenericCallableCompilerTest' --tests '*LoopCompilerTest' --offline --console=plain
.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedComparableUnitAndRejectedPublication' --offline --console=plain
~~~

Freeze compiler/build/test/fixture inputs. Time the single clean completion command for the changed compiler output:

~~~powershell
$timer=[Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$exitCode=$LASTEXITCODE
$timer.Stop()
$timer.Elapsed.TotalSeconds
$exitCode
~~~

Require exit 0 and fresh CLI/JVM/typechecker execution including real packaged programs, zero unexpected failures/errors/skips and less than 600 seconds on the provisioned JDK 25 machine. Record environment, test counts/ID changes, elapsed time, exit, reports, preservation totals and frozen candidate identity in the [development feedback history](../docs/history/development-feedback.md) and M27 history. M26's 575.3310278 seconds are baseline evidence only. Diagnose an over-budget run and report any necessary coverage that keeps completion open. Update implemented usage and PLAN when demonstrated. Follow the [development guide](../docs/usage/development-feedback.md) and hand the frozen candidate to independent review.
