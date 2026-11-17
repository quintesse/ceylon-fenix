# M28 implementor handoff — complete Numeric hierarchy

**User approved the [revised scope](028-numeric-hierarchy.md); implementation, clean validation and independent round-2 approval completed. Closed on 2026-11-17 after explicit user authorization; see the [closure record](../docs/history/milestone-28-source-addition.md#2026-11-17-milestone-closure).** Base `3ba7cebb3e933a0c07572d1a252ced7bad166fa2`. [Numeric probes and source pins](../docs/history/milestone-28-source-addition.md#2026-11-17-expanded-numeric-investigation).

## 1. Execute a renamed source hierarchy

Use the four shapes from the spec under user names. A root Join declares `T combine(T other)`; Opp extends it with `T inverse` and `T difference(T other) => this.combine(other.inverse)`; an independent Product declares `T product(T other)`. Operations satisfies Opp and Product and declares `T quotient(T other)`. Every interface has one self case and exact recursive bound. A concrete Item satisfying Operations<Item> and returning the supplied item from combine must preserve identity through the inherited default. This source checks on M27; the backend rejects constraints and parameter bridges.

In [ScalarLowering.java](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java), trace the reference/parent/slot inventory, `selfProtocol`, `directSelf`, `validateApplication`, `validateTypeParameters`, `objectType`, `ancestry` and `signatureCompatible`. Current self protocols require no parents/cases, a contravariant parameter and a concrete formal result. Application validation and satisfaction expect a direct concrete witness and interface definitions reject more than one parent. Add checked admission for the four invariant self-type shapes. Classify/inventory independent of declaration order, verify each exact parent substitution in the child's own T, and prove concrete witnesses through transitive typed supertypes. The original Numeric branches have disjoint ancestor sets. Preserve duplicate-ancestor/conflict guards and Comparable's existing admissibility. An erased ancestry set suffices for Java assignability only after checking substitutions.

Reuse member roots, erased input slots, checked local recovery on overriding method entry, getter bindings and covariant result handling. Every call through an ancestor must recover the applied K result from its checked member target, including the formal getter and closed bound methods. [JavaEmitter.java](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/JavaEmitter.java) already accepts multiple interface names and ordinary Java defaults. Exercise a concrete class inheriting the default and a second overriding it through Numeric/Invertible views. Keep one default body on its owner.

## 2. Execute all four original interface units

Extend [LanguageBootstrap.java](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/LanguageBootstrap.java), the [existing trusted-interface pattern](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedComparableUnit.java), [TypecheckResult.java](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/TypecheckResult.java) and result construction. Verify full parser bytes and invocation-local package/member identities, case/self links, exact parent edges, formals, metadata owners and Invertible's actual default AST. Keep verified handles out of detached results. Do not clone four independent name-based operator implementations. Select exactly the source owners and actual parent closure in the spec. Add provenance to [IMPORTS.md](../IMPORTS.md).

Use checked virtual method/getter lowering for binary Plus/Minus/Times/Divided and unary negation. The checked original `this` at Invertible line 43 has type `Invertible<Other>`. Resolve its applied Summable ancestor and invoke its plus slot. The right-hand `other` has the declaration's own type parameter; the negative expression calls the verified Invertible getter. The result and sum type are Other. Admit this open owner-relative operation under the proven self edge, without forcing an open value to look like a concrete class. Binary subtraction always invokes the receiver's minus slot, preserving overrides. Unary positive recovers the checked self value, evaluating the operand once. Preserve scalar Integer literals and arithmetic, String concatenation, evaluation order, abrupt completion and source locations. The existing member-call IR, checked cast and [expression sequencing](../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ExpressionRegions.java) should suffice.

## 3. Exercise the hierarchy with original plus and times

Extend [VerifiedLanguageFunction.java](../typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedLanguageFunction.java) with two whole-resource pins and distinct fresh top-level declaration identities. Bind exact two-argument, self-result signatures, genuine bounds and `Tree.SumOp`/`Tree.ProductOp` on the actual formal reads. The member and top-level names coincide. Only a genuine use/import of a top-level owner selects that owner. Top-level times has a Numeric bound even though its body uses Multiplicable's slot. The existing closed-reference and generic-call paths should consume the same checked concrete witness proof as direct/inferred calls. Verify one emitted body per owner across multiple instantiations and renamed ordinary positive controls. Keep the earlier Summable-only acceptance cases for dispatch, exact references and preserving returned identity in this broader family.

## 4. Validate and hand off

- Extend `OriginalAndOrTest` for fresh/prepared ownership, all six parser pins, default AST and the two functions. Exercise reverse/no-use omission, unused imports and corrupt input through existing test helpers.
- Extend `GenericReferenceCompilerTest` for renamed parents, the spec program, direct and ancestor calls/getters, inherited default versus override, unary-positive identity, exact bound receiver capture and runtime failures. Assert source maps at original Invertible line 43 and plus/times line 17 with distinct original/user origins. Keep wrong operand, missing formal, invalid stronger bound, native/open/parameterized witnesses and lookalikes independently attributable. Batch compatible cases against shared prepared inputs.
- Extend the existing comparable CLI program and expected output with the 21-line trace; reuse `CompileCommandTest.isolatedComparableUnitAndRejectedPublication` for class/JAR, dependencies, status/streams and publication. Verify isolated JDK-only execution, resource preservation and native adaptation counts.

During edits run affected families, one suite at a time:

~~~powershell
.\gradlew.bat :jvm:test --tests '*GenericReferenceCompilerTest' --offline --console=plain
.\gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' --offline --console=plain
.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedComparableUnitAndRejectedPublication' --offline --console=plain
~~~

After freezing code, test, fixture and build inputs, time the complete invocation:

~~~powershell
$timer = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$exitCode = $LASTEXITCODE
$timer.Stop()
$timer.Elapsed.TotalSeconds
$exitCode
~~~

Require clean regeneration, fresh CLI/JVM/typechecker suites including real packaged execution, exit 0, zero failures/errors/skips and elapsed time under 600 seconds. M27 left 39.2963967 seconds of headroom. Reuse launches and fixtures rather than adding independent CLI startups per operator. Preserve all necessary coverage. Record frozen inputs, original-resource counts, environment, elapsed time, test totals, coverage delta and reports in [feedback history](../docs/history/development-feedback.md) and the [M28 record](../docs/history/milestone-28-source-addition.md). Follow the [development guide](../docs/usage/development-feedback.md) if full coverage exceeds the budget.
