# M28 implementor handoff — source-defined addition

**Superseded planning handoff for the [addition-only proposal](028-source-addition.md).** The [expanded Numeric handoff](028-numeric-hierarchy-implementation-handoff.md) accompanies the current proposal. Base `3ba7cebb3e933a0c07572d1a252ced7bad166fa2`. [Investigation, pins and baseline probes](../docs/history/milestone-28-source-addition.md).

## 1. Execute the renamed protocol

Start with `interface Merger<T> of T given T satisfies Merger<T> { shared formal T merge(T other); }`, a nongeneric `Item satisfies Merger<Item>` and `Merger<Item> view(Item x) => x;`. Invoke through the concrete instance, the protocol view and a retained exact bound reference. Return the second instance by identity. This isolates parameter and result transport from original selection and operator recognition.

Trace `selfProtocol`, `directSelf`, `validateApplication`, `validateTypeParameters`, `objectType`, `signatureCompatible`, `functionStage`, `call`, `reference` and `adapt` in [ScalarLowering.java](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java). The existing Comparable-family classifier admits a contravariant parameter, no cases and one formal with a concrete result. Preserve that family's behavior. Add the finite checked shape for an invariant self-case protocol. Verify `getSelfType()`, the single case, `getSelfTypedDeclaration()`, bound owner/argument and formal input/result identities; stop at that identity edge. Apply the same exact direct-class proof to reached protocol applications, including nested applications and unused declarations.

Use the same virtual root for concrete, protocol-view and bound-member calls. Retain the checked substituted logical types before erasing the input at the slot and recovering the concrete method parameter on entry. Permit a covariant Java return/bridge if it satisfies the private erased result slot. At the use site recover the one proven result; keep expression typing, override checks and source locations intact. The existing member-call IR and sequencing already support virtual dispatch and ordered, single evaluation. A new arithmetic IR kind is unnecessary if the existing member call suffices.

## 2. Bind the original interface and lower the operator

Follow [LanguageBootstrap.java](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/LanguageBootstrap.java), [VerifiedComparableUnit.java](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedComparableUnit.java), [TypecheckResult.java](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/TypecheckResult.java) and the fresh/prepared result construction. Pin the complete parser bytes on read and retain the real invocation-owned Summable declaration, formal and metadata. Select by resolved demand in the existing unit/owner inventory. The formal and top-level function share a spelling but have different owners. Keep doc/see metadata inert.

Route `Tree.SumOp` on admitted source operands to the verified protocol slot after checking the exact receiver application and argument. Reuse the scalar path for genuine Integer/String additions. Verify `Choice()+y` preserves identity and `viewed(marked("c")) + marked("d")` reaches the actual method once. A source protocol with a member named plus has ordinary method semantics; the genuine language declaration alone binds operator syntax.

## 3. Select and execute the original function

Extend [VerifiedLanguageFunction.java](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedLanguageFunction.java). Verify the real declaration, required parameters, original Summable bound, `Tree.SumOp` and its two bound reads in source order. Add the approved annotation handling only on verified nodes. Function selection adds its protocol dependency once. Keep the reverse edge absent and verify no-use omission. Protect original source labels in the source map. Update [IMPORTS.md](../IMPORTS.md) with the checked pins and actual scope.

Permit the matching renamed ordinary function through the same constrained-function admission, using declaration identity at the open addition site. Limit this to its own type parameter and applicable body. Compare exact actuals at direct call sites and explicit generic references. Do not allow classes admitted for ordering alone to satisfy an addition requirement, or vice versa. A class satisfying both exact protocols is a useful interaction to exercise in a combined fixture. Keep open/unsupported witnesses rejected before erasure or javac. Check the original's one emitted body and its mapped line 17 for both concrete instantiations.

## 4. Extend the integrated suite

- Extend `OriginalAndOrTest` for both checker routes, independent invocation identities, same-named method/function ownership, corruption of either unused parser resource, and absence of trusted handles on detached results.
- Extend `GenericReferenceCompilerTest` for the renamed protocol/function, dispatch, bound receivers, identity, trace, mapped failure and independently attributable checker/backend failures. Combine compatible successes; exercise a failure while evaluating the left argument and one inside a real class implementation. Verify the throwing dispatch maps to the original line as well as the user method/caller. Test reverse/no dependency selection, import-only alias and colliding user source label. Preserve existing direct scalar arithmetic, comparison calls and unsupported inputs through their integrated coverage.
- Append the acceptance trace to the existing comparable CLI program and expected stdout. Reuse `CompileCommandTest.isolatedComparableUnitAndRejectedPublication` for real process exits, streams, classes/JAR, `jdeps` and publication. Keep the JDK-only artifact runnable with explicit local inputs independently of any sibling checkout. Report byte-for-byte originals and adaptations separately.

Use affected tests during edits, one suite at a time, for example:

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' --offline --console=plain
.\gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' --offline --console=plain
.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedComparableUnitAndRejectedPublication' --offline --console=plain
~~~

Freeze code, build inputs, tests and fixtures. Time one unfiltered completion on the normal JDK 25 machine:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$exitCode = $LASTEXITCODE
$timer.Stop()
$timer.Elapsed.TotalSeconds
$exitCode
~~~

Require exit 0, fresh CLI/JVM/typechecker tasks, real packaged runs, zero failures/errors/skips and elapsed time under 600 seconds. M27 left 39.2963967 seconds. Share existing checker setup and launches where compatible; preserve coverage and independently attributable failures. Record commands, environment, reports, totals, coverage delta and time in [feedback history](../docs/history/development-feedback.md). Record frozen input identities, upstream preservation and implementation/review handoff in [M28 history](../docs/history/milestone-28-source-addition.md). Diagnose an over-budget run under the [development guide](../docs/usage/development-feedback.md) and leave the milestone open if necessary coverage exceeds the budget.
