# M194 linked Binary and its default argument

## 2026-11-25 Implementation

Starting from `686b7b9`, the `--binary-protocol` variant adds the
original Binary protocol to the additive runtime. The pinned
source check now verifies all formal slots, the self bound,
`clear`'s resolved call to `set(index, false)`, and the original
`true` default value of `set`'s second parameter. The runtime
projects Object-erased self slots, `long` indices and shifts,
`boolean` inputs and results, a checked default companion and an
omitted-argument overload that dispatches the provider.

The separately compiled source class inherits `clear` and
implements the full formal declaration. Qualified and implicit
calls use the verified runtime interface. The Ceylon witness
and independently compiled Java observer check that `clear`
forwards false, omitted `set` calls the default provider once
and forwards true, and an explicit Boolean reaches the formal
slot directly. Observable receiver, index and Boolean expressions
check evaluation count and order. The maintained case inspects
JVM slot calls and rejects competing input artifacts with an
independently changed slot descriptor or provider descriptor.

The linked witness uses an exact source-library self type.
Private Binary lowering and the private default argument path
remain available for ordinary applications. Native Byte linkage
follows in M195.
[Approved scope](../../specs/r4-linked-numeric-witness-proposal.md#m194-publish-binary-and-its-default-argument) ·
[Usage](../usage/jvm-language-library.md#link-a-source-library-implementation-of-binary) ·
[Provenance](../../IMPORTS.md#m194-original-binary-projection)

## 2026-11-25 Focused validation

The linked Binary witness, the linked additive witness and the
private Binary and Enumerable case passed in a 21.257-second
wrapper invocation.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksOriginalBinaryDefaultsAcrossIndependentArtifacts' --tests '*CompileCommandTest.linksOriginalAdditiveDefaultsAcrossIndependentArtifacts' :jvm:test --tests '*GenericReferenceCompilerTest.sourceBinaryDefaultSlotsAndEnumerableOverridesExecute' --offline --console=plain --max-workers=4
~~~

## 2026-11-25 Clean validation and isolated replay

The clean offline command executed all 27 tasks and passed all
686 cases in 507.8844774 seconds. All 765 inputs matched before
and after at manifest SHA-256
`b30c95f975f3399afee9ee13324b5b1c7414d1130edb9325693759ec5b75a825`.
The wrapper crossed the runtime growth threshold against both
M193 and the M192 batch start. The new case was below its
peer median and no previously covered case crossed its threshold.
[Command, reports and timing finding](development-feedback.md#2026-11-25-m194-binary-protocol-clean-validation)

The isolated checkout staged the exact 765 inputs without a
sibling legacy tree. Both checkout builds produced the same
117-entry runtime JAR at SHA-256
`b5549a8bb29d8224f72248a371a1bbf6e251824d9e0792c764b36a42918cdc54`.
The two Binary classes and binding record are the only new
entries. Provenance, omissions and the entry index were updated.
The entry index and payload agreed in both directions. The
114-entry additive product rebuilt at its recorded hash and
refused the Binary source-library input before publishing.

The separate Ceylon and Java builds reproduced the Bit, observer
and provider probe class bytes. The relocated runtime passed the
new observer, the previous 16-line additive observer and the
unchanged 41-line scalar and 50-line combined oracles. Both
oracles ran in ordinary and registered modes. The private
Numeric and protocol fixtures produced the same 59 and 23 lines
with both runtime variants. Jdeps reported `java.base` for the
independent Binary witness and runtime.

~~~powershell
python build/m194/reproduce.py build/m194/completion/inputs-before.json --output build/m194/replay
~~~

Artifacts, class digests and subprocess timing are under
`build/m194/replay/products/`.

## 2026-11-25 Runtime growth investigation and review handoff

The new witness took 7.704 JUnit seconds. Measured subprocess
costs account for that time with the runtime build taking about
four seconds and the separate Ceylon compile, Java compile and
verified Java run taking about 3.6 seconds together. The descriptor
refusal probes use the already built artifact.

The same six unchanged CLI cases on the exact isolated M193
and M194 candidates took 82.540 and 81.330 JUnit seconds.
The apparent carried-forward slowdown in the clean run did
not recur in the matched comparison. The new behavior keeps
its real process, linkage and payload checks.

~~~powershell
python build/m194/matched-timing.py
~~~

The candidate is ready for independent review. Its changed
inputs are listed in `build/m194/completion/input-delta.json`.
[Comparison and subprocess evidence](development-feedback.md#2026-11-25-m194-runtime-growth-investigation)

## 2026-11-25 Independent round 1 and closure

Independent round 1 approved the 765 frozen inputs at manifest
SHA-256 `b30c95f975f3399afee9ee13324b5b1c7414d1130edb9325693759ec5b75a825`.
Review reproduced the 117-entry runtime and the 22-line Binary
and 16-line additive observer traces. The 41-line and 50-line
oracles matched in ordinary and registered launch. The private
Numeric and protocol comparisons matched all 59 and 23 lines.

Independent probes exercised an overridden `clear` and long
index extrema. Named calls and a redeclared default received
diagnostics. Independently corrupted `set` slot and provider
descriptors were refused without publishing output.

Review accepted the clean result of 686 tests in 507.884 seconds
and resolved the growth finding. The measured runtime build,
separate compilation and Java run account for the new test's time.
The six paired controls did not reproduce the carried-forward
slowdown. The working and staged inputs match the reviewed
manifest. M194 is closed within the approved linked Binary scope.
[Timing investigation](development-feedback.md#2026-11-25-m194-runtime-growth-investigation)
