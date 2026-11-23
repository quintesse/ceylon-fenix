# M142 named specified arguments

## 2026-11-23 investigation and implementation

The source checker accepted the baseline witness in
`build/next-batch-probe/named.ceylon`. The JVM syntax gate excluded its
named argument list. The checker already assigns the resolved formal to
each argument via `NamedArgument.getParameter()`. The legacy JVM
implementation binds supplied arguments in written order before walking
the declared parameters for defaults.

[Spec 142](../../specs/142-named-specified-arguments.md) uses the checked
parameter identity and the private helpers from M141. The application
lowerer admits explicit named specifiers for ordinary, non-generic,
single-list top-level functions. It snapshots supplied values in their
written order and completes absent values in declaration order before
the full-arity call. Named and positional arguments reuse the same
carrier checks. The application guard leaves pinned library named
bounds on their existing specialized path.

The callable family checks exact written order on required-only and
fully supplied calls, a skipped earlier default with a later supplied
argument, and cutoff on failure during either supplied evaluation or
default completion. Separate tests cover located checker diagnostics
and rejection of excluded targets and argument syntax.

## 2026-11-23 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*CallableCompilerTest' --tests '*GenericReferenceCompilerTest.binaryRetainedDefaultsAndNativeViewsExecute' --tests '*SequenceCompilerTest.joinedSequenceViewsRetainOwnersAndCopyWithBoundedPulls' --offline --no-build-cache --console=plain --max-workers=4
~~~

The focused run passed 37 tests in 50.1575955 seconds with exit 0 and
zero failures, errors or skips. It covered 20 callable, 15 generic callable,
one numeric protocol and one sequence view case. The last two verify
the existing `Binary.set` defaults and the original named-bounds route.
Logs, timing and XML are under `build/m142/`.

## 2026-11-23 initial completion and independent review

The initial 611-input candidate passed 606 fresh tests in 535.1742047
seconds with exit 0 and zero failures, errors or skips. The before and
after manifests match SHA-256
`0dfb4f4994482cf06271fcaa9301184d5f8ddf2dacf012141d8de4b6207593dd`.
The full command and reports are recorded in the
[development feedback history](development-feedback.md#2026-11-23-m142-named-specified-arguments).

Round 1's cross-package CLI program matched its 15-line trace, including
nested sequencing, skipping an earlier default, fully defaulted and
positional calls, and `Binary.set`. The reviewer also found a missing
admission case. A named call to `consume(Integer label, {Integer*} inputs)`
that specified only `label` passed the source checker. The source language
supplies an implicit empty Iterable, so there was no checked argument
node for `inputs`. Lowering threw a missing-argument internal exception
and the CLI returned 3. Review outputs are under `build/m142-review-round1/`.

## 2026-11-23 implicit Iterable fix

Call completion now reports a located unsupported diagnostic when a
checked call lacks a value for a non-defaulted parameter. Tests cover
the omitted Iterable in a partly supplied call and an empty named list,
and verify the checker still reports ordinary missing required parameters.
The excluded named shorthand also has a focused rejection test.

~~~powershell
.\gradlew.bat :jvm:test --tests '*CallableCompilerTest.namedArguments*' --tests '*CallableCompilerTest.positionalDefaults*' --tests '*GenericReferenceCompilerTest.binaryRetainedDefaultsAndNativeViewsExecute' --tests '*SequenceCompilerTest.joinedSequenceViewsRetainOwnersAndCopyWithBoundedPulls' --offline --no-build-cache --console=plain --max-workers=4
~~~

All eight focused tests passed in 24.1188876 seconds. The repaired
candidate and reports are under `build/m142-round2/`.

## 2026-11-23 repaired candidate completion validation

The repaired candidate passed 607 fresh tests (65 CLI, 377 JVM and 165
checker) in 524.3044654 seconds with exit 0 and zero failures, errors or
skips. The final four cases supplement all 603 M141 test identifiers.
The two 611-input manifests match SHA-256
`44a7cc11d0ddc62e7fe15c0ff0024c5dc6054db81796fefa178a28bd5abacf3f`.
The [development feedback history](development-feedback.md#2026-11-23-m142-named-specified-arguments)
records the environment, command and both sets of reports.

## 2026-11-23 independent review round 2 and closure

Round 2 **approved** M142 against `d9c400e` after matching all 611 frozen
inputs and reusing the 607-test, 524.3044654-second run.

- The CLI returned exit 1 with empty stdout and no publication for an
  implicit empty Iterable. It reported `Call requires an explicit
  argument for parameter 'inputs'` at `implicit-empty.ceylon:5:5`.
- The missing scalar input retained the source checker diagnostic at
  `required-scalar.ceylon:5:13`.
- Supplying the Iterable explicitly compiled and ran with exit 0,
  empty stderr and stdout `1` followed by a newline.

The independent artifacts are in `build/m142-review-round2/`. Closure
matched the staged compiler, build and test inputs to the approved run.
The batch approval authorized one local closure commit for M142.
