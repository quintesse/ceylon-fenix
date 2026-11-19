# M60 — immutable sequence boundaries and one-ended windows

## 2026-11-19 implementation

M60 starts at closed M59 `8240bda639366e1c083455daea01364eedbf0be1`
under the [approved batch](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m60--immutable-sequence-boundaries-and-one-ended-windows).

The checked List.lastIndex slot is virtual on the admitted materialized
sequence carrier. The original Sequence getter returns `size-1`
and the original Empty getter returns null. The slot carries an
optional Integer. Reads narrow to primitive Integer or exact Null
when the checker proves the refinement. The existing slicing bodies
read the same slot.

Sequential.initial and Sequential.terminal lower from their verified
original range expressions. The bounds retain their signed Integer
arithmetic and call the existing virtual spanTo and spanFrom slots.
Partial ranges use the existing copy path and retain element
nullability and references. Full ranges reuse the receiver. Empty
refinements return their receiver after argument evaluation.

For size 3, `initial(Integer.minValue)` wraps `length-1` to
Integer.maxValue. `terminal(Integer.minValue)` wraps `3-length` to
`-9223372036854775805`. Both bounds cover the entire input. The
maximum signed length also covers the entire input for both methods.
Zero and ordinary negative lengths produce Empty.

Five additional original bodies execute with zero new native
adaptations. The nonempty lastIndex body already ran inside slicing.
[Source provenance](../../IMPORTS.md#m60-original-sequence-boundaries-and-windows)

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 in 1 minute 6 seconds with
19 checker, 24 JVM and one CLI test passing. The checker verifies
the exact getter and window refinements, including retained
methods and their applied results. A maybe-empty lastIndex cannot
be assigned to Integer without narrowing.

The shared fixture checks nonempty, singleton, exact Empty,
maybe-empty and inferred materialized List receivers. Its window
oracle covers null elements, argument effects, direct and retained
calls and all approved length classes. JVM reflection checks full
range and Empty identity, exact null, and storage and element
preservation on partial ranges. The source map contains the
Sequence, Sequential and Empty bodies. Arbitrary List receivers
and incompatible length arguments fail with located diagnostics
before publication.

The staged CLI compiled and ran lastIndex, direct initial and
retained terminal in three separate programs. The runs printed
`0`, `4` and `7`, with the original expression locations present
in their source maps. Each probe uses this command pair with its
member name in place of `initial`.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m60/only-initial --entry run build/m60/initial.ceylon
java --limit-modules java.base -cp build/m60/only-initial/classes org.eclipse.ceylon.fenix.generated.Program
~~~

Both explicit boxed-runtime launches matched all 1,460 shared stdout
lines, exited 0 and had empty stderr.

~~~powershell
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-integer build/m60/boxed.jar
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m60/linked-shared --entry run --language-runtime build/m60/boxed.jar jvm/src/test/resources/programs/streams/success.ceylon
jar --create --file build/m60/linked-shared.jar -C build/m60/linked-shared/classes .
java --limit-modules java.base -cp 'build/m60/linked-shared/classes;build/m60/boxed.jar' org.eclipse.ceylon.fenix.generated.Program
java --limit-modules java.base -cp 'build/m60/linked-shared.jar;build/m60/boxed.jar' org.eclipse.ceylon.fenix.generated.Program
~~~

Eight Ceylon inputs match the pinned upstream revision. The sibling
checkout supplied the comparison hashes. All commands used bundled
sources and explicit local dependencies. Focused XML, launch streams,
source maps and upstream comparisons are under `build/m60/`.

## 2026-11-20 frozen candidate and completion

The fresh offline wrapper exited 0 in **492.6127724 seconds** with
**419 tests** and zero failures, errors or skips. The 501 frozen inputs
matched before and after. Manifest SHA-256
`6fa7da9b027e8da69bfea1aa19b0cdcecc9eab8d243d5ce67c00376e7b473c5c`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m60-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED** with no findings. The independent Sol reviewer matched
the 501 candidate inputs and reconciled the 419 fresh passing tests.
The review verified the eight pinned Ceylon blobs and both explicitly
linked 1,460-line output oracles.

An independent class-directory and JAR probe matched all 14 expected
lines with empty stderr. It checked that the exact Empty getter
evaluates its receiver once, optional narrowing works through a
materialized List, and chained retained windows preserve the
checked carrier. It also exercised the signed overflow boundary and
unrelated source members named lastIndex, initial and terminal.
The script, source and launch streams are under `build/m60-review/`.

## 2026-11-20 milestone closure

The user approved one local commit per independently verified
milestone in the batch. M60 is closed within the approved boundary
and window scope. The closure check matched all 501 live and staged
code, build, test and fixture inputs to the reviewed manifest,
including the input inventory. The staged paths and verification are
under `build/m60/closure/`.

[Independent review](#2026-11-20-independent-review-round-1) ·
[Offline completion](development-feedback.md#2026-11-20-m60-offline-completion)
