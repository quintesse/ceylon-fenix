# M141 positional default arguments

## 2026-11-23 investigation and implementation

At `162b1d4`, the probe in `build/next-batch-probe/defaults.ceylon` passed
the source checker. The JVM backend rejected the defaulted parameters and
the shortened positional call. The declaration already had checked
parameter models and specifier expressions, so this change uses the
existing checked trees, direct-call IR and expression regions.

[Spec 141](../../specs/141-positional-default-arguments.md) records the
approved scope. An application default gets one private static helper
with its earlier formal values as inputs. The body retains its full-arity
entry. When arguments are omitted, the call region first records the
supplied positional values, then calls each needed default helper and
records its result, then calls the body. A thrown exception leaves the
region immediately. Default helpers use declaration-site source locations.

The existing callable family checks none, one and two omissions, all five
default carriers, earlier supplied and defaulted inputs, and cutoff in
an argument or a default. A second test checks unsupported declaration
and reference forms. The production changes are confined to application
lowering. The pinned library sources, Binary.set lowering, library
emission and generated source inputs are unchanged.

## 2026-11-23 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*CallableCompilerTest' --tests '*GenericReferenceCompilerTest' --offline --no-build-cache --console=plain --max-workers=4
~~~

The focused run passed 77 tests in 94.3599012 seconds with exit 0 and
zero failures, errors or skips. It ran 17 callable, 15 generic callable and
45 generic reference tests, including direct and retained `Binary.set`
calls. Logs, timing and XML are under `build/m141/`.

## 2026-11-23 completion validation

The frozen offline suite passed 603 fresh tests (65 CLI, 373 JVM, 165
checker) in 529.1360963 seconds with exit 0 and zero failures, errors or
skips. The two new JVM cases supplement all 601 preceding test identifiers.
The 611-input manifests before and after the run match SHA-256
`d32d16f13c0547e8ea2fe3d2ba483ac3ad96c1258a55786a5160bb374cfb8553`.
The command, environment and reports are in the
[development feedback history](development-feedback.md#2026-11-23-m141-positional-default-arguments).

The candidate is ready for independent review.

## 2026-11-23 independent review and closure

Independent review round 1 **approved** M141 against `162b1d4`. The reviewer
matched the 611 frozen inputs and reused the 603-test, 529.1360963-second run.
The separate CLI witness compiled and ran with exit 0 and empty stderr.
Its exact 19-line stdout covers nested defaults, short circuit, declaration
scope despite a shadowing name, top-level first access, sequencing in a
superclass argument, and `Binary.set`.

~~~text
start
left of nested
explicit inner
inner body
inner default
inner body
outer body
9
eager argument
inner default
inner body
outer body
value 14
shadow 99
inner default
inner body
outer body
11
3
~~~

Generated Java contained four private default helpers with declaration-site
source mappings. Library mode returned the located
`Unsupported source-library declaration` diagnostic at `probe/default.ceylon:1:1`.
A separate 255-parameter probe reached the same checker decidability limit
on the baseline and the candidate, before JVM lowering. Review inputs and
artifacts are in `build/m141-review-round1/`.

Closure matched the staged compiler, build and test inputs to the approved
run. The batch approval authorized one local closure commit for M141.
