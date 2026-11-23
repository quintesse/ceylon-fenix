# M148 exhaustive singleton switch expressions

## 2026-11-24 investigation and implementation

The Comparison switch expression in
`build/m147-comparison-switch-investigation/switch-expression.ceylon`
isolated a scalar-returning dispatch on the three original singleton
cases. The previous JVM syntax gate admitted only switch statements.

[Spec 148](../../specs/148-exhaustive-singleton-switch-expressions.md)
reuses the statement syntax shape gate and checked singleton proof
for expression arms. The expression region holds one selector
snapshot and an exhaustive branch ladder, with a shared result
temporary assigned inside the selected arm. The generated invariant
failure for an unmatched instance makes that temporary definitely
assigned on every normal path. Branch-local checked narrowing and
ordinary let regions remain inside the arm. The existing region
sequencer controls operand order and short-circuit behavior.

The conditional expression tests exercise Integer, Boolean and String
results, exact source-enum narrowing, let scopes, and the ordering of
prior arguments, selector, selected arm, remaining arguments and
callee. Selector and selected-arm exceptions stop later evaluation.
Missing and aliased duplicate cases preserve the checker's diagnostics.
Grouped cases, else, type cases, selector bindings and unsupported
result carriers fail with source locations before publication. The
existing nullability test also checks an unchecked Java String arm.

The existing packaged Comparison program adds a nine-line switch
expression trace after its 12 previous lines.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*ConditionalExpressionCompilerTest' --tests '*ReferenceObjectCompilerTest.singletonSwitch*' :cli:test --tests '*CompileCommandTest.isolatedComparisonUnitAndRejectedPublication' --offline --no-build-cache --console=plain --max-workers=4
~~~

The focused run passed 15 tests in 44.8500581 seconds with exit 0 and
zero failures, errors or skips. Both packaged launches under
`--limit-modules java.base` matched the exact 21-line trace and had
empty stderr. Focused timing, logs and JUnit XML are in `build/m148/`.

## 2026-11-24 completion validation

The frozen candidate passed 620 fresh tests (66 CLI, 389 JVM and 165
checker) in 449.3500735 seconds with exit 0 and zero failures, errors or
skips. All 618 M147 test identifiers remain, with two additional cases.
The before and after 613-input manifests match SHA-256
`962997d5c268b5305d84a226ef92f9d5a1c2e6e50ee06fcfa3082bccd0d1c70f`.
Run `python build/m148/verify-closure.py` from the repository root to
verify the working inputs and frozen documentation against that run.
The command, environment and report locations are in the
[development feedback history](development-feedback.md#2026-11-24-m148-exhaustive-singleton-switch-expressions).

The candidate is ready for independent review against `de93bf5`.

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M148 against `de93bf5`.
The reviewer matched all 613 frozen inputs before and after probing
and reused the 620-test completion result. Closure matched the
working and staged inputs to the reviewed candidate.

The independent probe used a source-enum switch expression whose
selected arm evaluated a nested Comparison switch. The containing
member call printed its receiver, earlier argument, both selectors,
chosen arm, later argument and callee in that order. A selected
arm that threw an overflow failure skipped the later argument
and callee. Class-directory and executable-JAR launches under
`--limit-modules java.base` matched the exact 14-line trace with
exit 0 and empty stderr. The source, logs and generated output
are in `build/m148/review-round-1/`.
