# M90 ordinary and Empty sequence split

## 2026-11-21 implementation and focused validation

Implemented the [approved M90 scope](../../specs/jvm-sequence-split-proposal.md#m90--ordinary-sequence-and-empty-split)
from M89 commit `b06033dd9b61b3085bbbcd7c0677d4f2d3abbffc`.

- The checker test pins the `List.slice` root and its Sequential,
  Sequence and Empty refinements. The backend executes the original
  Sequence default on ArraySequence and the original Empty override
  on the canonical Empty instance. A private interface limits this
  dispatch to the admitted physical owners. The source map points to
  the original pair expressions.
- The left and right halves of a partial split contain independent
  materialized copies. The same widened helper handles both physical
  owners. The JVM test compares exact and widened calls, preserves
  end identities for negative and past-end cuts, and observes two
  exact receiver references at the signed Integer minimum. Nullable
  elements survive the copy, and the exact Empty return retains both
  checked Empty positions.
- The generated call evaluates its receiver and cut once in source
  order. A JVM proxy executes the real Sequence default and records
  the prefix bound followed by the suffix bound. A throwing prefix
  propagates the same exception and prevents the suffix call.
- Located rejection cases cover a broader List receiver, a retained
  split method, a positional Tuple receiver and a join passed to a
  widened split helper. They require no application publication.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.sequenceSplit*' :jvm:test --tests '*StreamCompilerTest.ordinarySequenceSplit*' --tests '*StreamCompilerTest.joinedSequenceProof*' --tests '*StreamCompilerTest.sequencePairs*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExit*' --offline --console=plain
~~~

The focused wrapper exited 0 in 28 seconds as reported by Gradle.
The existing packaging test runs the extended collection-composition
fixture in embedded and explicitly linked class directories and JARs
under `--limit-modules java.base`. The added output lines are
`1, 2, 3, 4, 0, 0`. [Original bodies and native adaptations](../../IMPORTS.md#m90-ordinary-and-empty-sequence-split)

The seven relevant resources match their pinned Git blobs and the
staged checker JAR byte for byte. The provenance command
`python build/m90/provenance.py` produced the comparison in
`build/m90/provenance.log`. Only that comparison reads the sibling
checkout.

## 2026-11-21 frozen candidate and completion

The 524-input candidate is recorded in `build/m90/inputs-before.json`
with SHA-256
`71d1a07bf03b89d73fcb8a78f43325d96aaa8a594479f7a8db74a228c6a7c928`.
The post-run manifest matches it byte for byte. The full offline
wrapper exited 0 with **487 passing tests** in **533.1850627 seconds**,
with zero failures, errors or skips.
[Command, environment and coverage](development-feedback.md#2026-11-21-m90-offline-completion)

The staged public CLI compiled a program that only splits Empty at
the signed Integer minimum, assigns both positions to exact Empty
locals and prints `0` and `0` in a `java.base`-only process.
Compilation and execution exited 0 with empty stderr. A broader
List receiver, retained method, joined receiver and String cut each
exited 1 with a located diagnostic and published no application.

~~~powershell
pwsh -NoProfile -File build/m90/probes.ps1
~~~

The probe sources, output streams and published Empty-only application
are in `build/m90/`.

## 2026-11-21 independent review round 1 and closure

**APPROVED.** The reviewer verified the frozen 524-input manifest
against M89 base `b06033dd9b61b3085bbbcd7c0677d4f2d3abbffc`. Its
SHA-256 is
`71d1a07bf03b89d73fcb8a78f43325d96aaa8a594479f7a8db74a228c6a7c928`.
The full offline run passed 487 fresh tests in 533.1850627 seconds.

The independent CLI program split the ordinary position of a pair
whose other position was a join and printed `3, 4, 5, 1, 2`, one per
line. A split of the joined position and a split of a Reverse both
received located JVM diagnostics. Splitting after materializing a
Reverse span printed `5` and `2`. Range and Subsequence receivers
also received located diagnostics and published no application.

The closure commit also records the M89 comparison that finished
after M89 closed. That repeat passed 484 tests in 537.945818 seconds.
[M89 measured repeat](milestone-89-sequence-valued-tuple-pairs.md#2026-11-21-measured-repeat)
