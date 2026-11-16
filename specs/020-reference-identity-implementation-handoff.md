# Implement M20 — original reference identity

## Completed assignment — P2 stringification fix verified

Start from the reviewed M20 working tree. The [review reproduction](../docs/history/milestone-20-reference-identity.md#independent-review-2026-11-16) shows that both print and interpolation can expose a generated Java object name through an `Identifiable` parameter.

1. Extend `ReferenceObjectCompilerTest.identitySemanticAndCarrierBoundariesFailBeforeEmission` with two independent source inputs. Use a concrete `Ticket`, a top-level `void show(Identifiable x)` and a call to `show(Ticket())` in each. In one body use `print(x);`. In the other use the Ceylon statement shown below. Compile each separately through the existing rejection helper so the first failure cannot mask the second. Require a located `Diagnostic.Origin.UNSUPPORTED` for stringification and absence of published output.

   ~~~ceylon
   print("value: ``x``");
   ~~~

2. In `ScalarLowering.scalarValue`, admit only `Kind.INTEGER`, `Kind.BOOLEAN` and `Kind.STRING`. Keep the existing nullability checks at both call sites. Use a diagnostic specific to unsupported stringification. Check existing diagnostic assertions before changing its wording. The fix belongs in lowering and applies equally to direct print and template operands.
3. During edits run the focused case with `.\gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest.identitySemanticAndCarrierBoundariesFailBeforeEmission' --offline --console=plain`. Use the existing positive tests for reference comparison, parameter forwarding, the original `identical` and ordinary scalar output.
4. Freeze code, build inputs and fixtures. Execute **one timed completion run** using the clean command and stopwatch below. Count the entire wrapper invocation against the 600-second budget. Compare with the reviewed clean baseline of **308 tests in 481.084 s**. Verify fresh test tasks, totals and packaged launches, append the results to both history records and update `PLAN.md` for independent verification of the fix.

## Original milestone assignment

Work in the current tree at `E:\ProjectsOther\ceylon\ceylon-fenix` on JDK 25. The production baseline is `63b260e`. Preserve the working-tree planning and approval documents. Read `AGENTS.md`, `PLAN.md`, the accepted spec and the planning probes. Deliver a validated implementation ready for independent review. [Spec 020 and exact caller](020-reference-identity.md) · [M20 evidence](../docs/history/milestone-20-reference-identity.md)

1. **Make the user-defined operation run first.** Start with `Boolean same(Identifiable x, Identifiable y) => x === y;`. Passing the same source object twice must print `true`. Passing a fresh instance must print `false`. Admit checked `Tree.IdenticalOp` on existing concrete source-class references and exact Identifiable parameters in the approved direct, non-generic, single-list top-level functions. A proven parameter can be forwarded. Follow `ScalarLowering` from syntax admission through parameter binding, argument consumption and emission. Keep a distinct logical type for the current language module's Identifiable declaration. Its private `java.lang.Object` carrier requires proof of an admitted, non-null value at each crossing. Use the existing expression sequencing and emit JVM reference comparison, preserving left-to-right, once-only evaluation.
2. **Execute the original method through an ordinary call.** Pin the 863 bytes actually fed to the parser for `ceylon/language/identical.ceylon` (SHA-256 `b9404ebd2173c464d2589a8ac13ce097c65c916a13ce0c1888c6affd21757519`). Use `LanguageBootstrap` and `VerifiedLanguageFunction` on both ordinary and prepared checker routes. Bind the sole shared method, the two parameter reads and the metadata to the fresh checked unit. Admit its docs, `shared`, `tagged("Comparisons")` and `see (function identityHash)` only at their verified sites. The last is a checked descriptive reference. Selection follows a resolved use or named import, including an alias. Preserve the original bytes, public API and selective emission. Show that the generated caller invokes one method mapped to `identical.ceylon:20` and that its body performs the reference comparison.
3. **Put acceptance in the existing families.** `ReferenceObjectCompilerTest` owns operator semantics. Check the important distinction: direct `Ticket() === Stamp()` is a semantic error on disjoint types, while `identical(Ticket(), Stamp())` is legal and returns `false`. String operands fail checking. `identical(true, true)` passes the frontend and requires a located backend rejection before emission. Extend the original-function and bootstrap tests for aliases, homonyms, unused originals and pin corruption. Audit the predicate-specific loops in `OriginalAndOrTest`, `OriginalAndOrCompilerTest` and `TextPredicateCompilerTest` for assumptions about the three old descriptors. Preserve what they prove for each predicate. Reuse the real CLI test `CompileCommandTest.isolatedDistributionCompileRunJdepsAndJar`: retain the M19 output and exercise the spec caller's exact five-line trace from both classes and the executable JAR. Require exit 0, empty stderr and a standalone dependency closure of `java.base`.

Run affected cases while editing, one suite at a time. For example:

~~~powershell
.\gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest' --offline --console=plain
.\gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' --offline --console=plain
.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedDistributionCompileRunJdepsAndJar' --offline --console=plain
~~~

Follow the [development workflow](../docs/usage/development-feedback.md), selecting one completion command. M20 changes compiler outputs, so freeze code, build inputs and fixtures and time the clean command through exit:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$suiteExit = $LASTEXITCODE
$timer.Stop()
"Exit $suiteExit in $($timer.Elapsed.TotalSeconds) seconds"
~~~

Verify fresh typechecker, JVM and CLI test execution, including packaged launches. The last reviewed result was 305 tests in 523.332 seconds. Report actual totals and elapsed time against the strict 600-second ceiling. If necessary coverage exceeds it, record the measured cost and leave completion open. Historical gates are retired.

Update implemented usage and `PLAN.md`. Append commands, environment, time, exit, totals and coverage changes to [feedback history](../docs/history/development-feedback.md), and append the original-body attribution, observed output and review status to the [M20 record](../docs/history/milestone-20-reference-identity.md). Report the fourth unchanged file and fourth body only after execution succeeds. Broader Identifiable positions, primitive boxing, native runtime integration and Finished/iteration require separate decisions.
