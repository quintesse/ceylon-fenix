# M75 bounded integer Range collections

M75 starts at closed M74 `72086fd0a0954b91e7df8d8848c3f7f07bf32fbc`
under the [approved batch](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review)
and the [Range checkpoint](milestone-72-sequence-view-sort.md#2026-11-20-range-checkpoint).

A checked nonempty Range can dispatch size, indexed reads, reversal,
span, spanFrom, spanTo and measure to the original integer owner.
Span reverses by swapping endpoints or using Sequence's Reverse for
the recursive case. Measure inherits that Reverse. Its two-sided
slice preserves the original negative lower bound and creates a
Measure before reversing descending results. Empty slices use the
existing singleton. The Measure prefix slice retains the original
assertion at zero length and returns the original singleton Measure
when it has size one.

Range owners participate in the shared Sequence slots for these
operations. Primitive endpoints keep the checked Range binding and
erased bridges support the Sequence protocol. A separate proof follows
range-backed slice, reversed and sequence results through immutable
locals and typed helper calls. It admits bounded reads, traversal and
direct sort on the derived sequence. Raw Range widening and consumers
outside these operations still receive located diagnostics. For an
array-backed call to the same helper, the existing view rules still
apply to the result. The direct literal span loop retains its separate
lowering path.

[Original sources and native provenance](../../IMPORTS.md#m75-original-integer-range-collection-bodies)

## 2026-11-20 provenance

~~~powershell
python build/m75/provenance.py
~~~

Fourteen bundled Ceylon files matched the pinned upstream Git blobs
and the staged typechecker JAR byte for byte. The curated Integer
native helper bodies matched the pinned upstream bodies. The probe
also records the pinned Array and Util source digests and checks the
ordering of the native conversion and iterator calls. The provenance
script reads the sibling checkout for comparison. The compiler and
packaged application use bundled and explicitly provided local inputs.

## 2026-11-20 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*LoopCompilerTest.integerRange*' --tests '*StreamCompilerTest' :cli:prepareCompiler --offline --console=plain
.\gradlew.bat :jvm:test --tests '*LoopCompilerTest.integerRange*' :cli:prepareCompiler --offline --console=plain
~~~

The broader focused run passed in 1 minute 25 seconds. The four M75
cases passed against the final inputs in 16 seconds including CLI
staging. They cover virtual owner dispatch, checked guards, direct
argument and helper transport, stable parity sort, immutable replay
and the array-backed call to the same helper. Class inspection checks
that the slice retains its original Span or Measure owner, that simple
Span reversal remains a Span, and that Measure and recursive Span
reversal use Reverse.

The boundary cases cover Empty, signed clipping, negative Measure
starts, wide indexes and the pinned minimum-magnitude result. Failure
tests verify Span size overflow, a Span index that demands a neighbour
before rejecting the upper bound, checked offset overflow under recursive
Reverse, the Measure prefix constructor assertion, and the sized
Array check before any comparator call. The new rejection cases cover
raw consumers outside the bounded scope, unguarded collection reads,
retained views, callable escapes and unsupported derived consumers.

## 2026-11-20 packaged validation

~~~powershell
pwsh -NoProfile -File build/m75/package.ps1
python build/m75/package-sites.py
~~~

The 52-line success fixture matched its oracle in embedded classes and
JARs and explicitly linked classes and JARs. All four launches exited 0
with empty stderr under `--limit-modules java.base`. The separate
oversized sort and Measure prefix fixtures exited 1 in the same four
modes, with empty stdout. The sort reported
`4294967296 cannot be safely converted into a 32-bit integer` before
calling the comparator. The prefix raised the original Measure
assertion. The first generated stack frame mapped to the native Array
constructor declaration at `Array.ceylon:64:5` for sort and to the
original assertion at `Measure.ceylon:27:5` for the prefix.
The sources, oracles, launch output and source maps are in `build/m75/`.

## 2026-11-20 frozen candidate and completion

The offline wrapper exited 0 in **483.9591788 seconds** with **448 fresh
tests** and zero failures, errors or skips. All 512 frozen inputs
matched before and after. The manifest SHA-256 is
`fc5541341600412dee6c25651a051a4d932316fdb65a96add504cfb8633b9a63`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m75-offline-completion)

## 2026-11-20 independent review, round 1

**CHANGES REQUIRED.** A sequence-typed slice could be sliced again with
bracket syntax, while the equivalent direct calls to `span`,
`spanFrom`, `spanTo` and `measure` were rejected. The reviewer reproduced
the mismatch after a guarded Measure slice and reversal. The array-backed
direct-call control passed. Reproduction fixtures are in
`build/m75-independent-review/`.

## 2026-11-20 corrected derived slice dispatch

The bounded-use proof now follows the result of all four verified
slice invocations on a derived receiver. A result remains range-backed
for proof purposes across immutable locals, calls and returns. Retaining
a bound slice method or calling an unsupported member on a derived
slice still produces a located diagnostic. Both spellings use the
same verified virtual slots and owner arithmetic.

~~~powershell
.\gradlew.bat :jvm:test --tests '*LoopCompilerTest.integerRange*' :cli:prepareCompiler --offline --console=plain
~~~

All five focused M75 tests passed in 17 seconds including CLI staging.
The new case runs all four method and bracket pairs over a reversed
Measure slice and an array-backed control through the same helper.
The expanded rejection batch checks a retained slice method and an
unsupported consumer reached after a direct slice and helper return.

~~~powershell
pwsh -NoProfile -File build/m75-r2/package.ps1
~~~

The corrected 32-line fixture matched its oracle in embedded classes
and JARs and explicitly linked boxed classes and JARs. All four
launches exited 0 with empty stderr under `--limit-modules java.base`.
The fixture, oracle and launch outputs are in `build/m75-r2/`.

## 2026-11-20 corrected frozen candidate and completion

The offline wrapper exited 0 in **482.0477703 seconds** with **449 fresh
tests** and zero failures, errors or skips. All 512 frozen inputs
matched before and after. The manifest SHA-256 is
`a3ce74f219d82f9fc3aea6d0fbec61ab7b131aad67bb3c9429346b542e973a3e`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m75-corrected-offline-completion)

## 2026-11-20 independent review, round 2

**APPROVED** with no findings. The independent Sol High reviewer matched
all 512 frozen inputs and reconciled 449 fresh passes with the
482.0477703-second wrapper result.

All eight direct-call and bracket probes matched their oracles.
Chaining two direct slices through typed helpers and a checked guard
preserved the bounded-use diagnostic for an unsupported `exceptLast`
consumer. Retaining a bound `measure` method also produced a located
diagnostic. Neither rejection published an application. The array-backed
call to the shared helper retained its original `exceptLast` behavior.
The reviewer also verified the 32-line oracle across all four packaged
launch modes. Review evidence is in `build/m75-independent-review-r2/`.

## 2026-11-20 milestone closure

M75 is closed within the approved scope. The user authorized one local
commit per independently reviewed milestone. Closure matched the live
and staged inventory and bytes of all 512 reviewed code, build, test
and fixture inputs. Verification is in `build/m75-r2/closure/`. The
Tuple owner-closure checkpoint remains the next action.

## 2026-11-20 Tuple checkpoint

Reassessed M76–M79 on closed M75 at
`64f305f5a0a58a55f2b4214633fec46bd20af78f`. The staged checker accepted
fixed heterogeneous and nullable positions, exact head and tail shapes,
dynamic indexes, and one final spread. A literal index outside a fixed
shape has type Null. Assigning that result to a required Integer or
String gives a located checker error. The final Range/spread program
typechecked; M75 rejected its Tuple expression before publishing output.
Evidence is in `build/m75-tuple-checkpoint/`.

Proceed within the approved scope. Use a private Tuple owner with immutable
boxed prefix storage and canonical Empty as the initial tail. Recover
positional types from the checked model. M77 opens exact typed transport,
tail reads and bounded traversal. M78 can retain a physical sequential
tail or flatten an existing Tuple prefix as the pinned JVM implementation
does. Carry any Range-backed provenance through the recovered tail and
preserve operand evaluation order and the original constructor size check.

M79 needs three dispatch paths. ArraySequence converts its existing
backing, Sequence materializes a sized copy, and Tuple returns itself
for a physically Empty tail or copies an open tail by indexed reads.
Preserve the operation-specific native length and identity behavior.
Verify identity in a JVM probe because the source checker disallows
`===` on Tuple/Sequence values. The original sources and library API
remain unchanged. The checkpoint did not run a completion suite.
