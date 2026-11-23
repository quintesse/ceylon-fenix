# M144 listed nonempty Integer variadic calls

## 2026-11-23 investigation and implementation

The staged checker accepted the direct `Integer+` calls, typed
`Integer head = values.first` and repeated traversal in
`build/m144-m146-investigation/listed.ceylon`. The JVM baseline rejected
the sequenced declaration. The existing JVM sequence carrier already
supported the typed first element and repeated traversal of a supplied
nonempty sequence.

[Spec 144](../../specs/144-listed-nonempty-integer-variadic-calls.md)
extends the listed `Integer*` declaration registry to the checked
nonempty form. Calls use the existing tuple packing for supplied tail
expressions. The parameter model retains its nonempty cardinality, and
lowering guards against an empty tail using that model. The ordinary
missing-tail diagnostic comes from the checker before lowering.

## 2026-11-23 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*CallableCompilerTest' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat :jvm:test --tests '*CallableCompilerTest.listedVariadicUsesEmptyTailWithoutANonemptyCall' --offline --no-build-cache --console=plain --max-workers=4
~~~

All 25 callable tests passed. The added execution trace covered a function
with only the tail parameter, one-element and multi-element calls with a
fixed parameter, a typed first element, repeated traversal, written-order
evaluation and exception cutoff. The missing-tail case produced a located
semantic diagnostic. Named, spread and retained nonempty forms remained
unsupported. The focused follow-up passed in 4.6316344 seconds with exit 0
after adding an unused `Integer+` declaration that reads `values.first`.
The same program's zero-tail `Integer*` call ran with no fixed tuple carrier
generated. Logs and XML are under `build/m144/`.

## 2026-11-23 completion validation

The frozen candidate passed 612 fresh tests (66 CLI, 381 JVM and 165
checker) in 535.562701 seconds with exit 0 and zero failures, errors or
skips. All 610 M143 test identifiers remain, with two additional cases.
The before and after 613-input manifests match SHA-256
`e761b518a029aa0f4950070f1ada2eaf2aa6c9b9de4a51a8406f10c0c4859ad6`.
Run `python build/m144/verify-closure.py` from the repository root to
verify the working inputs and frozen documentation against that run.
The command, environment and report locations are in the
[development feedback history](development-feedback.md#2026-11-23-m144-listed-nonempty-integer-variadic-calls).

## 2026-11-23 independent review and closure

Independent review round 1 **approved** M144 against `cf2f47a`.
The reviewer matched all 613 frozen inputs and reused the fresh
612-test run. The verifier matched the reviewed candidate again before
closure. The user approved a local closure commit for each milestone
in the M144–M146 batch.

The review compiled a two-package program through the staged CLI using
aliases for both helpers. The inner call takes only an `Integer+` tail
and supplies a listed argument to an outer call with two fixed arguments.
The 17-line trace matched its oracle after newline normalization under
`--limit-modules java.base`. It confirmed fixed and tail expression
order, typed first access, two traversals and failure cutoff in a fixed
argument before any tail expression or function entry. Compile and run
both exited 0 with empty stderr. Sources, output and classes are in
`build/m144-review-round1/`.

The staged closure was checked against the reviewed compiler, build,
test and fixture inputs. The batch continues with final spread calls.
