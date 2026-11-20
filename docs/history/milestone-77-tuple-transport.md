# M77 fixed Tuple tails, transport and iteration

M77 starts at closed M76 `49398239eada25cc652993f67f615fc48d4ccfbe`.
[Approved milestones](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review) · [Tuple checkpoint](milestone-75-integer-range-collections.md#2026-11-20-tuple-checkpoint)

Exact tuple helpers and immutable locals preserve the checked, fixed
shape. A widening between fixed shapes must pass the checked subtype
test at every position. Literal indexes and the first element use
their positional types. A dynamic key is checked against both signed
bounds before the array index is narrowed. The read uses the checked
nullable or union result type.

The native suffix copy preserves the remaining positions. A singleton
returns canonical Empty. Cursors opened from the same tuple read the
immutable prefix independently in order, preserving null items and
returning canonical Finished after exhaustion. Widened Sequential
reads and Iterable traversal see the same physical owner.

The collection use proof follows fixed tuple provenance through
immutable bindings, guards and direct helper calls. A helper can return
its argument to the originating call. Slice and tail operations outside
the fixed tuple read path are rejected before code emission. A private
capability carries the two-ended span slot for owners with that operation
when a program also uses tuples. The existing materialized, Empty, view
and integer Range implementations retain their own span dispatch.

[Usage](../usage/jvm-execution.md#fixed-listed-tuples) · [Native provenance](../../IMPORTS.md#m77-fixed-tuple-tail-and-iterator-adaptation)

## 2026-11-20 focused validation

~~~powershell
.gradlew.bat :jvm:test --tests '*StreamCompilerTest.fixedTuple*' --tests '*StreamCompilerTest.sliceRejections*' --tests '*ConditionalExpressionCompilerTest.everyCanonicalBinaryCollision*' :cli:test --tests '*CompileCommandTest.fixedTuple*' --offline --console=plain
python build/m77/provenance.py
~~~

The focused Gradle invocation passed in 27 seconds. The tuple-only
traversal fixture exercised an exact parameter and result chain, direct
loop traversal, widening through helper results, Iterable iterator
dispatch and canonical Empty tail identity. JVM reflection interleaved
two cursors and matched repeated terminal pulls with canonical Finished
from the Empty cursor. A real process matched the traversal oracle.

The extended CLI fixture ran in four launch configurations with a
37-line oracle. It preserves the original 18 lines and adds covariant
arguments, block and expression helper returns, exact tail reads,
widened size and indexed reads, a sequence guard, repeated nullable
traversal and mixed materialized, Subsequence and Range use. Dynamic
reads exercise present Integer and String elements, a null element,
both signed extremes and an out-of-range index that would wrap if
narrowed first. Separate JVM cases cover checked positional failures,
captures, object state, method references, mutable storage, and
unsupported tuple-backed span and exceptLast through direct helpers.
Test XML is in `build/m77/focused-jvm/` and `build/m77/focused-cli/`.

Seven original Ceylon files matched the pinned Git blobs, bundled
sources and staged typechecker JAR byte for byte. The provenance
probe also recorded and checked the pinned native constructor, read,
rest and iterator implementations. The sibling checkout served as
reference data for this comparison. The runtime and compiler commands
use this checkout, its staged distribution and explicit local JARs.

## 2026-11-20 packaged validation

~~~powershell
pwsh -NoProfile -File build/m77/package.ps1
~~~

Embedded class-directory and executable-JAR launches, plus explicitly
linked class-directory and JAR launches, matched the 37-line oracle
under `--limit-modules java.base`. All four exited 0 with empty stderr.
Generated source, source maps, class directories, runtime and application
JARs, raw process streams, and both owner and cursor disassemblies are
in `build/m77/`.

The same staged compiler compiled `build/m77/coexistence.ceylon`.
The resulting class directory matched its nine-line oracle under
`--limit-modules java.base` with empty stderr and exit 0. The program
adds direct Tuple `getFromFirst`, repeated widened Sequential loops,
native ArraySequence collect and sort, and a Reverse span in one
application.

## 2026-11-20 frozen candidate and completion

The offline wrapper exited 0 in **505.6254261 seconds**. All **452
tests** passed with zero failures, errors or skips. All three test tasks
executed freshly. The 514 inputs match before and after with manifest
SHA-256 `26875df7b9375a4ae6ebf414925396cb7cd42328198bccf272b56949fc88c60f`.
The candidate awaits independent review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m77-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED.** Independent review matched all 514 inputs against the
frozen manifest and reconciled the 452 passing tests with the
505.6254261-second offline run. The reviewer checked covariant helper
transport, typed tails and widened Sequence and possibly empty Iterable
reads. The existing defaults boundary for nonempty Iterable remains in
effect.

Mixed probes exercised the original sequence tails, spans, measure,
sublist, lastIndex, collect and sort alongside Tuple, Empty and Range.
An older helper accepted a materialized input for span while a separate
tuple-backed path used the supported reads. Located diagnostics rejected
tuple-backed skip, slices and exceptLast through typed helpers and guard
aliases before publication. The review probes are in `build/m77-review/`.

## 2026-11-20 milestone closure

Closed M77 after independent round-1 approval under the approved
one-commit-per-milestone batch. The working tree and staged inventory and
bytes matched all 514 reviewed code, build, test and fixture inputs.
Verification is in `build/m77/closure/`. M78 is the next approved
milestone.
