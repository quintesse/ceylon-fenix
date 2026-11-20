# M79 nonempty tuple conversion

## 2026-11-20 implementation and focused validation

Implemented the [approved M79 scope](../../specs/jvm-sequence-views-range-tuple-proposal.md#milestones-for-review)
from M78 commit `2a7d2007d40bac61d7e38b145e3e605d3f247c18`.
The checked zero-argument slot selects three physical owner paths.

- ArraySequence executes its original body against its existing
  immutable boxed backing. The conversion creates a closed Tuple over
  that backing, retaining reference identity and nulls.
- Sequence executes `arrayToTuple(Array(this))`. The native Array
  adaptation checks the signed length conversion before opening a
  cursor, copies exactly size entries, and passes the copy to the
  native nonempty assertion and closed Tuple construction.
- Native Tuple returns the same object when the terminal is physical
  Empty. An open terminal's size narrows as a raw JVM int. Conversion
  copies the prefix and reads exactly that many indexed terminal
  entries to construct a new closed Tuple.

The checked result is `[Element+]`. Lowering follows its physical
Tuple provenance through immutable locals, guards, and direct typed
helpers. The shared `rest` slot reaches Tuple suffix logic on widened
converted values and canonical Empty on exhaustion. The use proof
admits bounded reads, replay, and repacking, and reports located
diagnostics for retained conversion references and unsupported
operations on converted results or their recovered tails. A positive
probe uses ordinary Sequence slicing alongside conversion.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.tupleConversion*' :cli:test --tests '*CompileCommandTest.rangeTupleBatchExit*' --offline --console=plain
python build/m79/provenance.py
pwsh -NoProfile -File build/m79/package.ps1
~~~

The final focused invocation passed all three tests in 20 seconds
as reported by Gradle. The JVM probe distinguished owner and backing
identity, nullable reference order, repeated traversal, repacking,
canonical Empty, exact cursor open and pull counts, and the Array
assertion after constructing an empty backing. It also exercised
conversion-only compiler demand without Tuple literals.

A guarded Range-derived tail of size 2 beginning at Integer maximum
yielded Integer maximum and minimum via the Sequence cursor. An open
Tuple over the same terminal failed at the native indexed neighbour
read. A terminal size of 4,294,967,296 failed Sequence's checked Array
length conversion. The same size narrowed to zero entries on native
Tuple conversion, preserving the prefix. The JVM probe also observed
the native array-copy failure when size narrowed to -1 and prefix
copy no longer fit.

The final batch exit saves `keep((3..1).reversed[0..1])`, builds
`["range", *saved]`, and outputs `range`, `1`, and `2` on separate
lines. Embedded and explicitly linked class directories and JARs all
exited 0 under `--limit-modules java.base` with exact stdout and empty
stderr. The linked runs supplied the separate local boxed runtime.
The fixture and four-way launch check are part of the maintained CLI
suite. Classes, JARs, launch outputs, and disassembly are in `build/m79/`.

The provenance comparison verified 12 original Ceylon files byte for
byte against the pinned Git blobs, bootstrap resources, and staged
typechecker JAR. It checked the pinned native Array, arrayToTuple,
Tuple, and Util source paths separately. Only the provenance probe
read the sibling checkout. Compiler, execution and packaging checks
used the project's local staged JARs and checked-in bootstrap sources.
[Original bodies and native adaptations](../../IMPORTS.md#m79-nonempty-tuple-conversion)

## 2026-11-20 frozen candidate and completion

The offline wrapper exited 0 in **511.2060321 seconds** with **457
tests** passing across all three freshly executed test tasks. There
were zero failures, errors, or skips. The 516 frozen inputs matched
before and after, with manifest SHA-256
`23a37462783a161aedc5931fe06d60c1c592fbf21c822d65375d38636757ab0a`.
The retained batch streams also matched the exact Windows bytes
`range\r\n1\r\n2\r\n`. The candidate is ready for independent review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m79-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED.** The reviewer matched all 516 frozen inputs, reconciled
457 passing tests with the 511.2060321-second offline run, and repeated
the exact batch oracle in all four launch forms. Independent JVM
probes checked the ArraySequence backing and fresh Tuple, Reverse
cursor order and reference identity, open Tuple indexed copy, closed
Tuple identity, canonical Empty and nullable suffixes. Source probes
checked old Sequence operations alongside conversion, checked guards
and direct helpers, and located rejections for unsupported escapes.
The reviewer matched the 12 original Ceylon files and four native
references against their pinned identities. Review probes are in
`build/m79-review/`.

A helper declared with the wider `Iterable` type still receives a
located sequence-view diagnostic when passed a converted tail.
The review probe called `replay(xs.rest)` with
`void replay({Integer*} items)`. Compilation exited 1 at
`iterable-tail.ceylon:2:65` and `2:82` for two such calls. The
direct `[E+]` and `E[]` helper paths passed within the approved
scope. The replayed diagnostic is in
`build/m79/closure/iterable-tail.log`.

## 2026-11-20 milestone and batch closure

Closed M79 after independent round-one approval, completing all
fourteen milestones in the approved M66–M79 batch. The Range and
Tuple checkpoints and both batch exit programs are complete.
The final fixture saves `keep((3..1).reversed[0..1])` and traverses
`["range", *saved]`. The embedded class directory, embedded
executable JAR, explicitly linked class directory, and explicitly
linked JAR all printed exactly `range`, `1`, and `2` on separate
lines under `--limit-modules java.base`. Each launch exited 0 with
empty stderr.

The working tree, staged index, and committed tree matched the
inventory and bytes of all 516 reviewed code, build, test, and
fixture inputs. Verification is in `build/m79/closure/`.
