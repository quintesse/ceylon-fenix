# M89 fixed Tuple pairs of sequences

## 2026-11-21 measured repeat

The background comparison completed after closure, with 484 fresh
passing tests and exit 0 at 537.945818 seconds. The M88 control took
532.7789021 seconds. See the [comparison evidence](development-feedback.md#2026-11-21-repeated-m88-and-m89-offline-comparison).

## Current checkpoint

Independent round 2 returned **CHANGES REQUIRED** solely for the
completion timing. The reviewer verified the fixed decimal length
handling, the matching 524-input manifests and all 484 passing tests.
The wrapper took 660.8066612 seconds against the strict 600-second
limit. The candidate remains uncommitted. Resume at M89 with diagnosis
of the measured suite slowdown and fresh validation on the frozen
candidate before returning to independent review. M90–M99 remain pending.

## 2026-11-20 implementation and focused validation

Implemented the [approved M89 scope](../../specs/jvm-sequence-split-proposal.md#m89--two-sequence-valued-tuple-positions)
from M88 commit `7f813764e7c67d80051a3025f769032edfb1f517`.

- The compiler accepts both checked spellings, `Integer[][2]` and
  `[Integer[],Integer[]]`, and keeps each positional type through
  `.first`, `[0]` and `[1]`. The closed pair can contain canonical
  Empty, nonempty positions and matching nullable Integer sequences.
- Lowering stores the two sequence references in the existing private
  Tuple prefix with an Empty terminal. The JVM test checks reference
  identity for Empty, ArraySequence and a nested join through a typed
  result, a typed parameter and projection. Size, lookup and traversal
  exercise projected sequences through those helpers.
- A JVM proxy makes any access on either contained sequence fail.
  Construction, `.first` and `[1]` succeed on those references. A
  separate operand probe records one evaluation per expression in
  left-to-right order. A failure in the left expression propagates
  unchanged and prevents the right expression from running.
- The joined-owner proof follows the specific position across locals
  and direct helper calls. Separate rejection cases cover joined
  values escaping from either position into mutable storage, mutable
  pair storage, incompatible position types, pair traversal, spread
  and dynamic indexing. Each case requires a located diagnostic and
  checks that no application is published.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.sequencePairs*' --tests '*StreamCompilerTest.*Tuple*' --tests '*StreamCompilerTest.joinedSequence*' :typechecker:test --tests '*StreamProtocolTest.sequencePair*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExit*' --offline --console=plain
~~~

The focused wrapper exited 0 in 39 seconds as reported by Gradle.
The unchanged CLI packaging test runs the extended collection-composition
fixture in embedded and explicitly linked class directories and JARs
under `--limit-modules java.base`. The added lines are
`1, 2, 3, 4, 5, 0, 0, 6`, one per line. The run preserves the previous
fixture output and assertions.

No imported source or native runtime adaptation changed. The pair uses
the previously implemented Empty, ArraySequence and JoinedSequence
owners and the emitter's existing fixed Tuple implementation.

## 2026-11-20 frozen candidate and completion

Both 524-input manifests in `build/m89/` match SHA-256
`be41e3f6f351e58e8acb18efd1d4fe05ea7549a66c675e3937fd9a2000920b34`.
The manifests cover the code, build inputs, tests and fixtures, including
the six files changed from M88. The full offline wrapper exited 0 with
**484 passing tests** and zero failures, errors or skips. It took
**664.6134814 seconds**, 64.6134814 seconds above the required limit.
Completion remains open. [Command, environment, totals and timing comparison](development-feedback.md#2026-11-20-m89-offline-validation)

The staged public CLI compiled an ordinary pair program with no join
operations. The program checks exact nonempty and Empty local types,
then uses both checked pair spellings across helpers. It printed
`1`, `2` and `0` on separate lines under `--limit-modules java.base`
with exit 0 and empty stderr. A mutable escape of the projected join
through two helpers exited 1 at line 5, column 32, with empty stdout
and no application. Sources, commands and raw streams are in `build/m89/`.

~~~powershell
pwsh -NoProfile -File build/m89/probes.ps1
~~~

## 2026-11-20 round 1 review fix

Early JVM syntax admission now uses the same decimal length as the
checker. Leading zeroes and legal digit grouping preserve a length of
two. The focused positive JVM fixture uses both `Integer[][02]` and
`Integer[][0_002]` through typed helpers, and the existing rejection
fixture checks that `Integer[02]` still receives a located unsupported
diagnostic. The checked shape continues to restrict this syntax to an
admitted sequence pair.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.sequencePairs*' --offline --console=plain
~~~

The focused check passed in 10 seconds as reported by Gradle. The
revised 524-input candidate is frozen in `build/m89-round2/` with
manifest SHA-256
`cef7fb029d7c9a21801db7d55bf8419fd0cafa278ccb85cae0934ddeb04aaecd`.

The fresh full offline wrapper exited 0 with **484 passing tests** and
zero failures, errors or skips. The pre-run and post-run input manifests
match. The wrapper elapsed time was **660.8066612 seconds**, 60.8066612
seconds above the required limit. Completion remains open.
[Revised candidate timing and test totals](development-feedback.md#2026-11-20-m89-offline-validation-after-round-1-review-fix)

## 2026-11-20 validation performance investigation

The same-host compiler comparison found no M89 slowdown on the sampled
workload. A JVM worker setting sped up focused cases, but the full
suite took **679.3428869 seconds** with all 484 tests passing. CLI
started about 370 seconds into that run. Reverting the worker setting
restored the round 2 candidate byte-for-byte. Completion
remains open because the full suite has exceeded 600 seconds.
[Measurements and completion evidence](development-feedback.md#2026-11-20-m89-test-worker-sizing)

## 2026-11-21 independent review round 3 and closure

**APPROVED.** The user authorized an M89-only timing exception and
directed closure with an under-budget outcome assumed for the
interrupted repeat. The completed offline suite on the approved
candidate measured **660.8066612 seconds**, with **484 passing tests**
and zero failures, errors or skips. The 600-second requirement applies
to subsequent milestones.

Closure verified the approved 524-input manifest against M88 base
`7f813764e7c67d80051a3025f769032edfb1f517`. Its SHA-256 is
`cef7fb029d7c9a21801db7d55bf8419fd0cafa278ccb85cae0934ddeb04aaecd`.
The milestone closed within the approved sequence-pair scope.
[Measured validation](development-feedback.md#2026-11-20-m89-offline-validation-after-round-1-review-fix)
