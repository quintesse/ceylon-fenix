# M91 split at and around a saved sequence join

## 2026-11-21 implementation and focused validation

Implemented the [approved M91 scope](../../specs/jvm-sequence-split-proposal.md#m91--split-at-and-around-a-saved-join)
from M90 commit `416a122d3395cd7875fb35ff2715487a59fb9398`.

- The verifier pins the checked seam predicate, the two capture reads
  and the lexical `super.slice` target. The backend lowers the original
  checked branch and preserves its source map. A split alone demands
  the joined prefix, suffix and inclusive span support needed for the
  fallback.
- JVM assertions check a fresh pair with both captured references at
  the seam, one left-size read and no other operand access. A left-size
  failure propagates the same exception without touching the right.
  The lexical fallback returns independently materialized halves for a
  cut at 1, preserves the receiver at the endpoints and returns it
  twice at the signed minimum. The same widened helper works on
  ArraySequence, canonical Empty and a join.
- A captured nested join retains its identity through projection and
  a typed helper. The projection proof carries possible joined owners
  from either position, including a receiver returned by the fallback.
  Tests reject mutable escapes from both positions and retain the
  unsupported direct split on a positional Tuple. A positive case
  splits a projected join again, and a nullable case copies real null
  values through the fallback.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.*Split*' :jvm:test --tests '*StreamCompilerTest.*Split*' --tests '*StreamCompilerTest.joinedSequenceProof*' --tests '*StreamCompilerTest.joinedDirectionalSlices*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExit*' --offline --console=plain
~~~

The focused wrapper exited 0 in 11 seconds as reported by Gradle.
The collection-composition fixture keeps its earlier assertions and
includes the twelve lines of the M89–M91 stage oracle. The packaging
test exercises embedded and explicitly linked class directories and
JARs under `--limit-modules java.base`.
[Original bodies and native adaptations](../../IMPORTS.md#m91-split-at-and-around-a-saved-sequence-join)

The standalone [stage program](../../specs/jvm-sequence-split-proposal.md#stage-exit)
also matched exactly in all four package forms. Each process printed
`1, 2, 3, 4, 1, 2, 3, 4, 4, 4, 0, 0`, one per line, with exit 0 and
empty stderr. The disassembly shows the joined override entering the
Sequence default with `invokespecial` and that default calling both
directional slots with `invokeinterface`. The public CLI returned exit 1
and published no application for mutable escape, a retained split
method, a positional Tuple receiver and a String cut. The String cut
received a located checker diagnostic.

~~~powershell
pwsh -NoProfile -File build/m91/exact-stage.ps1 *> build/m91/exact-stage/package.log
python build/m91/exact-stage-results.py
pwsh -NoProfile -File build/m91/rejection.ps1
python build/m91/provenance.py
~~~

Seven relevant sources match their pinned Git blobs, bootstrap resources
and the staged checker JAR. Only the explicit provenance comparison
read the sibling checkout. Probe sources, raw streams and disassembly
are in `build/m91/`.

## 2026-11-21 frozen candidate and completion

The candidate's 524-input manifest is recorded in `build/m91/`
with SHA-256
`2c1acdfb75a5abde7e10b528bf9c59c580b3b6eb26029ecdc6aa8265ec090ffb`.
The pre-run and post-run manifests match byte for byte. The timed
offline wrapper exited 0 with **490 passing tests** in
**535.5787765 seconds**, with zero failures, errors or skips.
[Command, environment and coverage](development-feedback.md#2026-11-21-m91-offline-completion)

## 2026-11-21 independent review round 1 and closure

**APPROVED.** Independent review verified the 524-input candidate
against M90 base `416a122d3395cd7875fb35ff2715487a59fb9398`.
The manifest SHA-256 is
`2c1acdfb75a5abde7e10b528bf9c59c580b3b6eb26029ecdc6aa8265ec090ffb`.
The offline suite passed 490 fresh tests in 535.5787765 seconds.
The reviewer independently confirmed all four exact stage outputs
and the lexical `invokespecial` fallback to the Sequence split
default followed by virtual directional calls.

The independent CLI probe took the join returned by a zero cut,
placed it opposite an ordinary sequence, and used mutable storage
for the ordinary projection. The ordinary read and the resplit of
the join printed `9` and `3`. The mirrored mutable join projection
exited 1 with a located diagnostic and no application. The previous
restriction on splitting a possible joined directional result was
also confirmed.

M91 closed the M89–M91 stage after all four packaging forms
produced the saved-sequence split oracle. The next approved stage
starts with inclusive native spans on closed scalar Tuples.
