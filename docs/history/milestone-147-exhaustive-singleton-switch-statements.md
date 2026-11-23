# M147 exhaustive singleton switch statements

## 2026-11-23 investigation and implementation

The investigation in `build/m147-comparison-switch-investigation/`
isolated an effectful Comparison selector using an imported alias.
The checker accepted the complete statement. Existing JVM lowering
stopped at switch syntax, while the control program using identity
comparisons already ran with original Comparison instances.

[Spec 147](../../specs/147-exhaustive-singleton-switch-statements.md)
admits one named singleton per arm, using declaration identity and the
base's checked case types. The lowerer evaluates the selector into a
scoped local and compares that local to each singleton in source order.
Each arm uses existing statement blocks and loop targets. Where the
checker narrows a bare selector name, the branch binds a typed view of
the saved instance after the identity comparison. A mutable selector
retains ordinary reads and assignments through its original declaration.

The packaged Comparison fixture preserves its first six lines and adds
the six-line selector and arm trace. The reference object tests exercise
a source enumeration with a package-qualified case, case-local values,
narrowed member access, return from every case, a mutable selector,
continue, break and ordinary completion. The rejection checks exercise
missing and duplicate cases through semantic diagnostics and unsupported
case and selector forms through located diagnostics before publication.

## 2026-11-23 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*ReferenceObjectCompilerTest.singletonSwitch*' :cli:test --tests '*CompileCommandTest.isolatedComparisonUnitAndRejectedPublication' --offline --no-build-cache --console=plain --max-workers=4
~~~

The final focused run passed both JVM cases and the CLI comparison case
in 16.9457077 seconds with exit 0 and zero failures, errors or skips.
The CLI matched the 12-line oracle with empty stderr in a class directory
and an executable JAR under `--limit-modules java.base`. Before the final
mutable-selector check, the entire reference object test family and the
same packaged CLI case passed in 84.5388192 seconds. Focused logs, timing
and final JUnit XML are in `build/m147/`.

## 2026-11-24 completion validation

The frozen candidate passed 618 fresh tests (66 CLI, 387 JVM and 165
checker) in 452.3430082 seconds with exit 0 and zero failures, errors or
skips. All 616 M146 test identifiers remain, with two additional cases.
The before and after 613-input manifests match SHA-256
`978d5db94a4a67e9993e9eebfb4e751793a54c92c58f625cad748269e16f9750`.
Run `python build/m147/verify-closure.py` from the repository root to
verify the working inputs and frozen documentation against that run.
The command, environment and report locations are in the
[development feedback history](development-feedback.md#2026-11-24-m147-exhaustive-singleton-switch-statements).

The candidate is ready for independent review against `27a4f9e`.

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M147 against `27a4f9e`.
The reviewer matched the candidate to the 613-input manifest and reused
the 618-test completion result. Closure matched the working and staged
compiler, build, test and fixture inputs to the reviewed candidate.

The independent CLI probe compiled a source enumeration and its caller
in two named packages. The caller used imported case aliases and read
a narrowed selector in each arm. An effectful selector ran once for
each successful switch and propagated a failure to the surrounding
catch before entering an arm. The class-directory and executable-JAR
launches under `--limit-modules java.base` matched this trace and
exited 0. JAR stderr was empty.

~~~text
stop
go
select
halt
after
select
proceed
after
select
caught
~~~

The review sources, outputs and JAR are in `build/m147/review-round-1/`.
