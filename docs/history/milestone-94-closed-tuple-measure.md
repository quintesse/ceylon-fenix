# M94 native measure on a closed Tuple

## 2026-11-21 implementation and focused validation

Implemented the [approved M94 scope](../../specs/jvm-sequence-and-tuple-overnight-proposal.md#milestones-and-acceptance)
from M93 commit `49b55bd7c2a494d986cd02069733ec7d584b28ec`.

- Measured brackets and direct `Tuple.measure` lower to the checked
  native slot for a closed scalar prefix and retain the checker's
  Sequential result. The owner proof continues through typed reads,
  traversal and immutable transport.
- For `[7,8,9]`, measured brackets with `-1:3` and `1:99` produce
  `7, 8` and `8, 9`. The direct cut with `-1` and the signed
  Integer minimum wraps the length to the signed maximum and
  copies all three values into a fresh Tuple. Disjoint starts and
  zero length return canonical Empty. A nullable partial retains its
  null payload and copied metadata. A tagged partial traverses with
  its original String and Integer elements.
- A JVM proxy confirms size is read before the empty guards.
  An interior result performs no terminal measure. At the exact
  prefix boundary the native branch invokes the terminal with
  `0, 0` and stores the resulting Empty. A terminal failure
  escapes unchanged. The disassembly and source map anchor the
  emitted measure to the pinned Tuple source.
- The existing rejection coverage keeps unsupported receiver types.
  New cases independently reject open terminals, retained measure,
  mutable result storage and splitting a widened measure result.
  The former closed-measure rejection is a positive execution case.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.*Tuple*' :jvm:test --tests '*StreamCompilerTest.closedTuple*' --tests '*StreamCompilerTest.directionalTuple*' --tests '*StreamCompilerTest.sliceRejections*' --tests '*StreamCompilerTest.nativeTupleAppendRejects*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExit*' --offline --console=plain
~~~

The focused wrapper exited 0 in 37 seconds as reported by Gradle.
The collection-composition fixture adds measured brackets, a disjoint
direct measure and the wraparound case in all four packaging forms.
[Original sources and native adaptation](../../IMPORTS.md#m94-native-measure-on-a-closed-tuple)

A staged program using only native measure printed
`7, 8, 8, 9, 0, 3, 0`, one value per line, with empty stderr and
exit 0 under `--limit-modules java.base`. The corresponding inclusive
span with start `2147483648` exited 1 with native OverflowException.
An open terminal and a String length gave located diagnostics and
exit 1 without publishing applications.

~~~powershell
pwsh -NoProfile -File build/m94/probes.ps1
python build/m94/provenance.py
~~~

The seven relevant Ceylon resources match the pinned Git blobs and
the staged checker JAR. The native Tuple and Util references match
separately. The probe verifies the anchored measure branch order,
including the crossing branch's terminal call. Only provenance
comparison reads the sibling checkout.

## 2026-11-21 frozen candidate and completion

The 524-input candidate is recorded in `build/m94/inputs-before.json`
with SHA-256
`5a904b210f1d97b4694b8dc6ef2a0d1eb9c9f7d9275859b9d95db20f5712e772`.
The pre-run and post-run manifests match byte for byte. The timed
offline wrapper exited 0 with **499 passing tests** in
**527.2148273 seconds**, with zero failures, errors or skips.
[Command, environment and coverage](development-feedback.md#2026-11-21-m94-offline-completion)

## 2026-11-21 independent review round 1 and closure

**APPROVED.** Independent review matched all 524 inputs against M93
base `49b55bd7c2a494d986cd02069733ec7d584b28ec`. The manifest SHA-256 is
`5a904b210f1d97b4694b8dc6ef2a0d1eb9c9f7d9275859b9d95db20f5712e772`.
The offline suite passed 499 fresh tests in 527.2148273 seconds.

Independent bytecode inspection confirmed signed addition before
size and the boundary terminal call before construction of the
result. Staged CLI probes checked that adding the signed minimum
start to either the maximum or minimum length returns Empty, and
that the maximum length clips to the available suffix. They verified
argument effect order and that a throwing start prevents evaluation
of length. A widened measure result relayed to a second measure
received a located JVM diagnostic and published no application.

M94 closed the M92–M94 stage for native slicing of closed scalar Tuples.
