# M44 — Nonempty stream transport

## 2026-11-19 implementation

The [approved M44 scope](../../specs/jvm-nonempty-streams-next-batch.md#m44--producers-transport-and-traversal)
uses the checker's existing `Iterable<E,Nothing>` type for positional brace
literals. The compiler keeps the absence argument in private logical
signatures, including callable parameters, results and captures, while
using the same JVM producer reference for both absence arguments.
Same-element widening to `Iterable<E,Null>` uses that reference directly.
The contextual listed-element normalization still applies at literal
boundaries.

The existing listed producer evaluates the expressions when pulled and
allocates a fresh iterator on each request. Traversal admits the checked
nonempty stream, with the existing payload and Finished representations.
Direct nonempty receiver operations are limited to `iterator()` and
traversal. Located diagnostics cover element covariance, callable signature
variance, source-defined nonempty producers, nonempty comprehensions,
and direct nonempty default-member calls. The checker still diagnoses a
possibly-empty stream used where a nonempty stream is required.

M44 required no imported sources or edits to original language declarations
or native sources. Its generated producer shares the preexisting
Iterator/Iterable slots. The existing original defaults still execute on
the supported possibly-empty receivers. Runtime absence assertions and
their expanded `first` and `reduce` cases belong to M45 and M46.

## 2026-11-19 focused validation

The StreamCompilerTest family passed all 14 cases, including the shared
positive fixture, widened producer reference identity, the ordered pulling
and failure cases, and independent located rejections before emission or
publication. A checker fixture typo used the reserved token `nonempty` as
a variable name in the first combined run. Renaming it to `exact` let all
three StreamProtocolTest cases pass in the second focused run.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' --offline --console=plain --parallel --max-workers=2
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
~~~

Both CLI cases passed in the second run. The shared fixture executed from
an isolated class directory and a JAR. The linked fixture obtained an
iterator from the exact nonempty producer, traversed its widened alias,
and observed the external Finished sentinel after null and Integer
payloads. The source-launched compiler reported a located error and
published no output for nonempty element covariance. Focused logs are
under `build/m44/`.

## 2026-11-19 first frozen candidate

The first completion run exposed a regression in the existing
`Object.string` diagnostic. The new stream guard attempted to resolve a
slot for an unregistered special runtime member. The wrapper was stopped
after 117.8584511 seconds once the focused failure was identified.
The failed log, timing and input manifest are in
`build/m44/first-candidate/`.

The corrected guard checks membership before resolving a slot.
All 14 stream compiler tests and the existing CLI source-failure test
passed against the correction.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.sourceFailuresAndEntryFailures' --offline --console=plain --parallel --max-workers=2
~~~

## 2026-11-19 frozen candidate and completion

The corrected candidate passed the fresh incremental offline suite with
**393 tests in 411.9697503 seconds**. All 498 build, code and fixture inputs
matched before and after. Manifest SHA-256
`3240aa2578a87e8ab02ff8bed1eb79003c56655b26b8988ab369ed39f30e7186`.
The candidate awaits independent review.
[Command, environment and XML counts](development-feedback.md#2026-11-19-m44-offline-completion)

## 2026-11-19 independent review round 1 and fix

Round 1 requested a fix for a variance bypass. Use-site projection on a
generic class and covariance on an inherited interface could change the
element type of a nested nonempty stream while reusing its erased
reference carrier.

The fix compares nested stream applications where either checked view
is nonempty, following the applied generic supertype
and the reverse view for contravariant projections. Constructor and
ordinary method inputs also check their substituted stream type.
Exact nested transport and direct same-element widening still execute.

The source-launched compiler rejected the review's class projection and
inherited interface repros at lines 5 and 6 respectively. Both exited 1
and published no output. The analogous prior M43 repro, involving two
possibly-empty views, still compiled and printed `1` and `2`.
The new JVM rejection case also covers a second level of nesting,
an `in` projection and substituted constructor and method arguments.
Focused runs passed against the fix.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.nestedStreamCovarianceFailsBeforeEmission' --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps' :cli:prepareParser --offline --console=plain --parallel --max-workers=2
~~~

The fixed candidate passed **394 fresh tests in 535.4886641 seconds**.
All 498 inputs matched before and after, manifest SHA-256
`fdcff85310c5d3385fe85abb5a30ef81c8a3459bf519e7c33b229a745821d224`.
Inputs, output logs and wrapper evidence are under
`build/m44/round1-fix/`. The candidate awaits independent round 2.
[Command, environment and XML counts](development-feedback.md#2026-11-19-m44-round-1-fix-offline-completion)

## 2026-11-19 independent review round 2

**APPROVED.** Review matched all 498 frozen inputs and the passing
394-test completion run. The class projection, interface covariance,
and additional contravariant CLI probes each produced a located
diagnostic and published no output. The independent success probes
exercised exact nested transport, direct widening, nullable payloads and
the preexisting possibly-empty nested transport. Evidence is under
`build/m44/review-round2/`.

## 2026-11-19 milestone closure

M44 is closed under the user's batch authorization. Closure matched all
498 working-tree inputs and staged blobs against the approved SHA-256
manifest. The verification record is
`build/m44/round1-fix/closure/verification.json`.
[M45 scope](../../specs/jvm-nonempty-streams-next-batch.md#m45--source-producers-and-original-first-on-nonempty-receivers)
