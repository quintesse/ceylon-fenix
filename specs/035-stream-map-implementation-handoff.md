# M35 implementor handoff — original lazy stream map and length bounds

**Approved 2026-11-18.** Planning baseline is closed M34
`db4b0c62a6be31f2e3632c65b0e02a1f1055aa9f`. Read [spec 035](035-stream-map.md),
the [investigation](../docs/history/milestone-35-stream-map.md),
[AGENTS](../AGENTS.md) and [development feedback](../docs/usage/development-feedback.md).
The proposal introduced only Markdown and ignored scratch witnesses. Deliver
through normal typechecker, JVM compiler and CLI entry points.

## 1. Admit the smallest generic stream-result shape

Start in `jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java`.
`memberContract` currently requires the declaration of the result to equal the
method type parameter. Keep the scalar-result branch for M33. Recognize the
new projection shape structurally on eligible owners, including exact type
parameter, callback, element/absent arguments and parameter list. Validate
`memberActuals` at closed call sites independently from admissibility of the
owning generic body. A wider generic class, a stream-valued element, or a
second arbitrary protocol result should still receive a located diagnostic.

`element`, `streamApplication`, `closed` and `comprehension` currently handle
original Iterable's erased owner element. `element` does not admit a method
`Variable`, and `comprehension` rejects open elements for ordinary user owners.
Admit the declaration-bound result variable in this projection's checked scope.
Preserve the distinction between a source's owner Element, its Absent and the
method's Result. The baseline model probe showed the original source has
`Iterable<Element,Absent>` and the enumeration has **exactly**
`Iterable<Result,Absent>`. Validate both arguments before erasure.
`closed` keeps the first protocol argument in IR, omitting fixed Absent;
the private ABI need not grow a runtime Absent value. Ordinary call sites must
still validate Absent=Null. Keep exact application checks on inferred locals,
returns, assignments, arguments and nested callable signatures.

Use M33's root-position `Variable` binding for alpha-renamed refinements.
Inspect `functionStage`, `memberArguments`, `reference`, `boundary`, `adapt`
and refinement agreement. Those paths recover applied types for direct/inferred
calls and recursively adapt callbacks in retained references. A raw Iterable
JVM type is insufficient to distinguish `{String*}` from `{String?*}` in a
callable result. In particular, an already stored callback retains its checked
signature when the generic call supplies contextual result typing to a lambda.
Use the existing typed argument/return channels. Keep open method variables
out of unrelated generics and producers.

**First executable checkpoint.** Run the independently named `project<T>`
program in the spec, first directly and then through its retained reference.
Exercise the value-parameter spelling `T(Integer) convert` through a formal
interface and alpha-renamed source actual with a guarded output comprehension.
Together these isolate the language capability from trusted library selection.
An ordinary requirement-free M34 comprehension and M33 fold should still run.

## 2. Verify and select the original map body

In `typechecker/src/main/java/org/eclipse/ceylon/compiler/typechecker/semantic/VerifiedStreamUnit.java`,
extend the checked member set and owner count. Verify original model identities,
one invariant implicit-bound Result, the exact `Iterable<Result,Absent>` return
and unary required functional parameter returning Result on owner Element.
Verify one expression-bodied, unguarded generator over `this`, with the
yielded invocation bound to that parameter and its argument bound to the
loop variable. The baseline method token begins at its documentation on line
379 and its enumeration/invocation is line 409. Verify within the pinned
whole original resource using fresh checked owners. Update
`typechecker/src/test/java/org/eclipse/ceylon/compiler/typechecker/semantic/StreamProtocolTest.java`
to cover the added owned declarations (13 Iterable owners including the
interface and formal iterator), while keeping the invalid pin/detached result
tests and evidence for all existing models.

In `ScalarLowering.selectStreams`, demand map separately from filter and
fold via checked declarations and refinement roots, including retained
references and user actual declarations. A lookalike source method does not
select original map. Preserve the existing selections for iterator-only,
stream-only and filter-only applications. Lower the verified original
through the same producer path as the user example. Inspect
`ScalarIr.Producer`, `ExpressionRegions` and `JavaEmitter.producer` for open
result transport, independent region timing, correct callback adapter direction
and Finished-before-recovery behavior. Add IR/emitter changes only if needed.
Use existing capture lifetime and source locations. No reason to change
frontend flow passes, Gradle wiring, public models or runtime dependencies is
known from this investigation.

**Second executable checkpoint.** Run the public specimen, then the probed
alpha-renamed `Actual.map<T>` through concrete and exact Iterable views,
including `view.map<String>`. The actual over `Numbers(1)` on an empty
receiver should print `override\n1\n`. Inspect emitted IR and source maps
for one original method/unguarded producer across two different applications
and separate original filter/guarded producer. Assert absence of map in a
stream-using control that selects filter or fold. Verify map and filter remain
independently demand-selected.

In the same verified unit, admit each original Integer-to-Boolean length method
by checked identity and its block shape. Demand `longerThan` and `shorterThan`
separately through references and actual declarations, using ordinary traversal,
prefix/postfix increment and return lowering. Verify the original source maps,
effect order, exact pull counts and polymorphic behavior in the length-bound
acceptance. The M34-only control also verifies both new length defaults stay
out of that layout. A same-named user projection or length method grants no
trust.

## 3. Extend behavior families and validate

Use `jvm/src/test/java/org/eclipse/ceylon/fenix/jvm/StreamCompilerTest.java`
and `jvm/src/test/resources/programs/streams/{success.ceylon,expected.txt}`.
Update the assertions to identify eleven selected defaults and two trusted
producers by owner and location. In
`comprehensionAdmissionRejectsUnusedUnsupportedFormsBeforeEmission`, the
existing negative `xs.map((Integer x)=>x)` becomes a success. Replace that
obsolete assertion with a concrete out-of-scope projection use and keep the
other rejection causes. Existing fold/protocol exactness tests exercise
related paths. Extend their cases with the spec's timing, mapped null/identity,
scalar transport, virtual dispatch, exactness failures and source maps. Use
existing throwing helper/short-circuit cases for stage-specific failures.
Group compatible success traces and check each independent rejection. No
permutation per source/result type pair or new historical gate is needed.

`cli/src/test/java/org/eclipse/ceylon/fenix/cli/CompileCommandTest.java`,
`isolatedSourceStreamsClassesJarAndTransactionalFailures`, already stages
and runs the shared stream fixture both ways. Extend its expected output.
Preserve user and bootstrap errors and status 1/2/3 publication behavior.
Run focused feedback while editing, one wrapper invocation at a time:

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' --offline --console=plain
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' --offline --console=plain
.\gradlew.bat :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain
~~~

For this proposed milestone **choose the clean completion command** to exercise
regeneration, full tests and staged compiler together. It is also mandatory if
production build/generator/distribution inputs change as described in the
development guide. Freeze inputs and run the single timed completion:

~~~powershell
$mapSuiteTime = [Diagnostics.Stopwatch]::StartNew()
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain
$mapSuiteExit = $LASTEXITCODE
$mapSuiteTime.Stop()
$mapSuiteTime.Elapsed.TotalSeconds
$mapSuiteExit
~~~

Require fresh CLI, JVM and checker tests, real public CLI/class/JAR runs, exit
0 and elapsed <600 s. Reuse M34's measured baseline, 384 tests in 477.57949 s
with 122.42051 s of historical headroom. M35's cost is unmeasured. Preserve
coverage, diagnose any over-budget run and leave it open if required coverage
remains over budget. Record actual commands, environment, time, exit, totals
and coverage delta in `docs/history/development-feedback.md`. Record candidate
identity, preserved input inventory, reviewed-path/frozen-input manifest and
focused/full results for independent review. Update usage/provenance accounting
and milestone state only as demonstrated. Review and closure follow their own
workflow stages.
