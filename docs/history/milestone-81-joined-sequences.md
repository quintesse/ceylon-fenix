# M81 saved sequence append and prepend

## 2026-11-20 implementation and focused validation

Implemented the [approved M81 scope](../../specs/jvm-collection-composition-proposal.md#proposed-milestones)
from M80 commit `14a25cd7714689385d9e7bccc211ce1862889252`.

- The checker binds append and prepend to the original Sequential slot,
  the default Sequence implementation or the canonical Empty refinement.
  Exact nonempty receivers retain the checked nonempty result. The JVM
  handles matching Integer or nullable Integer elements through exact
  `[E+]` and `E[]` helpers.
- Sequence returns its receiver for an empty argument. Empty returns
  the exact argument. Two nonempty operands create a JoinedSequence
  from the original ordered captures. Construction reads neither
  capture's size nor cursor and copies no elements.
- JoinedSequence obtains size by summing the two sizes, reads first
  from the left and last from the right, and uses one saved left size
  for indexed cutover. Its iterator reuses M80's original ChainedIterator.
- The bounded use proof follows joined results through immutable locals,
  guards and direct typed helpers. It admits the selected reads,
  traversal and nested joins. It rejects reachable unimplemented uses
  before publication. The existing Tuple and view proofs block those
  owners from reaching append or prepend through widened helpers.
  Ordinary spans continue to use their existing private span slot in
  an application that also joins sequences.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.sequenceJoins*' :jvm:test --tests '*StreamCompilerTest.joinedSequence*' --tests '*StreamCompilerTest.chain*' :cli:test --tests '*CompileCommandTest.joinedSequences*' --offline --console=plain
python build/m81/provenance.py
~~~

The final focused wrapper passed in 12 seconds as reported by Gradle.
The JVM and CLI fixtures cover receiver and argument order, exact
captures, both Empty identity branches, size, first, last, negative
and out-of-range indexes and both sides of the nullable cutover.
They cover nested joins, two independent cursors and a sibling
ordinary span. A reflection probe demonstrates that a deferred
right operand remains untouched during construction and the left
cursor open, and that size reaches the right only when requested.
The source map identifies both Sequence branches, the selected
JoinedSequence bodies, the Empty refinements and the reused
ChainedIterator.

The CLI fixture materializes an M80 chain through a comprehension and
joins the saved sequence in both directions with a leading zero.
Both class directories and both JAR forms exit 0 under
`--limit-modules java.base` with exact stdout and empty stderr.
Two forms use an explicitly linked boxed Integer slice.

The byte comparison matches the original Sequential, Sequence,
ArraySequence, Empty and ChainedIterator against pinned Git blobs,
bootstrap resources and the staged typechecker JAR. Only the
provenance comparison reads the sibling checkout.
[Original bodies](../../IMPORTS.md#m81-saved-sequence-append-and-prepend)

## 2026-11-20 frozen candidate and completion

The offline wrapper exited 0 in **526.0049223 seconds**. All **465
tests** passed across the three freshly executed test tasks, with
zero failures, errors or skips. The 522 frozen inputs matched before
and after. Both manifests have SHA-256
`835112789801ebc92b46434b44e0c7686fd07927a05c3a48c9c185b3fa6be260`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m81-offline-completion)

The original JoinedSequence now supplies a virtual append slot that
M82 can call on the open Tuple terminal. That next increment still
needs to admit joined terminal provenance and bind the native Tuple
append override. The Tuple owner has separate representation and
dispatch behavior, including its Empty-terminal copy.

The separate package reproduction retained exact stdout and empty stderr
for all four launches under `build/m81/`, alongside the mapped source and
cursor/owner disassembly.

## 2026-11-20 independent review, round 1

**APPROVED.** The reviewer matched all 522 live inputs against both
manifests and reconciled 465 fresh passes with the 526.0049223-second
wrapper result. All four class-directory and JAR launches reproduced
the exact oracle under `--limit-modules java.base`. Five bundled Ceylon
sources matched their pinned Git blobs.
Independent probes checked widened effects and indexes and received
located diagnostics for guarded hidden Tuple, view and Range values.
Ordinary sibling calls to span, measure, reversed, rest, sort,
withLeading and tuple executed alongside joining. The probes and
their outputs are in `build/m81-review/`.

## 2026-11-20 milestone closure

Closed M81 after independent round-one approval under the user's
M80–M82 batch authorization. M82 is next and reuses the saved
JoinedSequence's virtual append slot for a Tuple's open terminal.

The working tree, staged index and committed tree matched the
inventory and bytes of all 522 reviewed code, build, test and fixture
inputs. Verification is in `build/m81/closure/`.
