# M74 saved integer Measure

M74 starts at closed M73 `fa1927b8ca4f4e132184c67e8add4a48932cd295`
under the [approved batch](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review)
and the [Range checkpoint](milestone-72-sequence-view-sort.md#2026-11-20-range-checkpoint).

The measure operator evaluates its checked Integer start and length once
in source order. The checked original factory selects the canonical Empty
at zero or negative length. A positive Measure captures first and size
and retains the original positive assertion. Each cursor captures its
own count and current value, checks the count before increment, returns
the original first value on the first pull, and uses the wrapping native
Integer successor on subsequent pulls. It returns the canonical Finished
at exhaustion. The last getter separately demands the checked native
neighbour of first at offset size minus one.

Use proof follows immutable locals, supported traversal, and direct typed
top-level helpers. The case set must be exactly `Range<Integer>|[]`. The
private union carrier admits Span, Measure, and the existing singleton
for empty sequences. `nonempty` and `is Range<Integer>` narrow to the
checked case for endpoint reads. Direct iterator calls and for traversal
work on the union. The M7 direct literal span path and M73 exact span path
retain their separate execution contracts.

[Original source and native provenance](../../IMPORTS.md#m74-original-integer-measure-construction-and-traversal)

## 2026-11-20 provenance

~~~powershell
python build/m74/provenance.py
~~~

Nine original Ceylon files matched the pinned upstream Git blobs, bundled
resources and typechecker JAR byte for byte. The native `getSuccessor` and
`neighbour` bodies matched the pinned upstream Integer.java bodies. The
provenance script reads the sibling checkout for comparison. The compiler
loads the bundled resources from its own classloader and the runtime
uses ordinary local inputs.

## 2026-11-20 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*LoopCompilerTest' --tests '*StreamCompilerTest' :cli:prepareCompiler --offline --console=plain
~~~

All 48 JVM cases passed. Gradle reported 1 minute 46 seconds including
CLI staging. The Measure cases verify saved `3:2`, case order, repeated
traversal and independent cursors, effect order and count for positive
and nonpositive lengths, and canonical Empty object identity. Reflection
checks the exact set of runtime classes that implement the union carrier.
The mixed-span program confirms that Span also fits the union. Traversal
reads the first item of a measure of length `Long.MAX_VALUE` without
allocating an array for its elements.

The overflow case verifies `max:1` returns max then Finished, and
`max:2` returns max, min and Finished on repeated terminal pulls. A
subsequent `.last` demand exits at the pinned native neighbour body with
the exact overflow message. Its source-map site is the original Measure
last getter. The rejection cases exercise widened, retained and mutable
transport, comprehension sources, unsupported size and indexing, and
Character. The existing position-query case now verifies the bounded
Range use diagnostic on an unowned comprehension.

## 2026-11-20 packaged smoke

~~~powershell
pwsh -NoProfile -File build/m74/smoke.ps1
~~~

The smoke program exercises the post-guard Range view, reversed case
order in signatures, a Span transported as the union, positive Measure
replay, the two nonpositive branches, explicit empty literal transport,
and wrapped direct Measure traversal. It matched the same 23-line
oracle under `--limit-modules java.base` in all four launch modes. Embedded
classes, an embedded executable JAR, explicitly linked classes and an
explicitly linked application JAR each exited 0 with empty stderr. The
script, fixture, oracle, generated sources and separate stdout and stderr
files are in `build/m74/`.

## 2026-11-20 frozen candidate and completion

The offline wrapper exited 0 in **466.3562877 seconds** with **443 fresh
tests** and zero failures, errors or skips. All 511 frozen inputs matched
before and after. The manifest SHA-256 is
`3aeb6c67e39fa1bd6c93262ab7313906873e1ed587356896970957712f01aa17`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m74-offline-completion)

## 2026-11-20 independent review, round 1

**CHANGES REQUIRED.** The reviewer found that `is Empty` passed source
checking, then failed JVM lowering. Computing the complement through
the general scalar type path expanded the sealed Range into its private
Span and Measure cases. The proof also rejected the inherited endpoint
slot selected in the checked implicit else branch.
[Reproduction and launch evidence](../../build/m74-review/)

## 2026-11-20 corrected Empty guard

JVM lowering derives both physical views from the originating exact
`Range<Integer>|[]` and its checked case test. The checked implicit
else or post-guard view can retain the public union for visibility.
Its recorded Range carrier establishes that an endpoint read reaches
the verified Range slot. The use proof still fences widening and
unavailable methods. The source checker's existing visibility rule for
`!is Empty` binding conditions remains in effect. The Boolean
`!(input is Empty)` form passes checking and has executable coverage.

~~~powershell
.\gradlew.bat :jvm:test --tests '*LoopCompilerTest.*Measure*' --tests '*LoopCompilerTest.saved*' --tests '*LoopCompilerTest.integerSpans*' --tests '*StreamCompilerTest.unsupportedPositionQueriesAndChainedComparisonsPublishNoApplication' :cli:prepareCompiler --offline --console=plain
pwsh -NoProfile -File build/m74-r2/smoke.ps1
~~~

The focused JVM tests passed in 14 seconds including CLI staging. They
cover exact Empty, tuple-spelled Empty, Boolean negation, implicit
else endpoint reads, an early-return guard, rebinding through an exact
union helper, Span and Measure owners and canonical Empty. The
rejection batch includes widening and size in the guarded branch, plus
an unguarded union endpoint. Each of the four packaged launches
matched the 12-line oracle and exited 0 with empty stderr.

## 2026-11-20 corrected frozen candidate and completion

The offline wrapper exited 0 in **471.4439258 seconds** with **444 fresh
tests** and zero failures, errors or skips. All 511 frozen inputs matched
before and after. The manifest SHA-256 is
`e864990d64974ad8efd6ec33e7ef8b043e5c4f5c1be566900a9696b2764bcbdc`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m74-corrected-offline-completion)

## 2026-11-20 independent review, round 2

**APPROVED** with no findings. The independent Sol High reviewer matched
all 511 frozen inputs and reconciled 444 fresh passes with the
471.4439258-second wrapper result.

Separate class-directory and JAR probes used the explicitly linked
runtime. They verified named and implicit Empty guards, tuple-spelled
Empty, nested guards, both genuine Range owners, endpoint reads,
traversal, and the original native overflow timing. Rejection probes
confirmed located diagnostics before publication for wider unions and
transport, retained uses, guarded indexing and unguarded endpoint
reads. The checker rejected the private owner union at the source
boundary. Review evidence is in `build/m74-review-r2/`.

## 2026-11-20 milestone closure

M74 is closed within the approved scope. The user authorized one local
commit per independently reviewed milestone. Closure matched the live
and staged inventory and bytes of all 511 reviewed code, build, test
and fixture inputs. Verification is in `build/m74-r2/closure/`.
