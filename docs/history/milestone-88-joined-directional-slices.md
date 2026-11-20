# M88 directional spans and measures over saved sequence joins

## 2026-11-20 implementation and focused validation

Implemented the [approved M88 scope](../../specs/jvm-joined-sequence-slicing-proposal.md#m88--prefixes-suffixes-and-measured-slices)
from M87 commit `df8b5abe9a04948aeaa41ee6e0dc6a8393ad9885`.

- Prefix, suffix and measured index expressions and their direct calls
  evaluate the receiver and each bound once in source order. The
  checked original overrides take the exact left or right capture at
  the cutover.
- A lexical fallback uses the corresponding original Sequence default,
  which dispatches inclusive `span` on the physical receiver. The
  probe observes exact left-capture identity for `xs[-1:3]`. Both
  indexed and direct measured partials allocate fresh array backings.
- The JVM exercises the distinct size reads. Prefix and suffix seams
  consult only the left size. The left measure seam also reads only
  the left size, and the right measure seam reads left then right.
  The `-1:3` redispatch consults the left size again. Negative prefixes,
  past-end suffixes and zero lengths retain their checked guard effects.
  A failure from the consulted right size propagates unchanged.
- A nested capture, cross-seam nullable payloads and reading
  a saved result through a direct typed helper exercise the carrier
  proof. For `xs[3:9223372036854775807]` the joined fallback wraps and
  yields the full Reverse. The same helper yields canonical Empty
  for an ordinary ArraySequence. Both owners exercise the same
  typed entry point.
- Separate JVM rejection cases cover pair-valued split, retained method
  values, mutable result storage and an attempted Array copy after a
  reversal can restore the join. The compiler publishes no application
  for these cases.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.joinedDirectionalSlices*' :jvm:test --tests '*StreamCompilerTest.joinedDirectionalSlices*' --tests '*StreamCompilerTest.joinedSequence*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExit*' --offline --console=plain
python build/m88/provenance.py
~~~

The focused wrapper exited 0 in 24 seconds as reported by Gradle.
The source map locates the three lexical fallback calls and the virtual
span dispatch in the original defaults. A separate measure-only CLI
probe demonstrated redispatch and wraparound with no public inclusive
span expression. The packaging fixture begins with the 11-line stage
oracle and retains earlier view, span, Tuple append and lazy chain
coverage in all four launch forms.

Ten original Ceylon sources matched the pinned Git blobs, bootstrap
resources and staged checker JAR. The existing native copy conversion,
iterator and loop anchors matched the pinned Array reference.
Only the provenance comparison read the sibling checkout.
[Original bodies and native adaptation](../../IMPORTS.md#m88-directional-spans-and-measures-over-saved-sequence-joins)


## 2026-11-20 frozen candidate and completion

The timed offline wrapper exited 0 in **551.9353768 seconds**. All
**481 tests** passed across the three freshly executed test tasks, with
zero failures, errors or skips. Both 524-input manifests match SHA-256
`914dd965d955d5a10f55d38dcc83cf10fc475c4482b84908fdcf8570fb62a45e`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m88-offline-completion)


The exact stage source separately produced `3`, `2`, `3`, `2`, `1`,
`2`, `3`, `4`, `2`, `3` and `0`, one item per line, in all four
launch forms under `--limit-modules java.base`. The full stdout bytes
matched including the final line ending. Each launch exited 0 with
empty stderr. Public CLI probes for method capture, pair-valued split,
Array of a possible restored join, a String bound, mutable storage and
positional Tuple slicing each exited 1 with a located diagnostic and
produced no application. The raw streams and stage disassembly are
under `build/m88/`.

~~~powershell
pwsh -NoProfile -File build/m88/exact-stage.ps1 *> build/m88/exact-stage/package.log
python build/m88/exact-stage-results.py
pwsh -NoProfile -File build/m88/rejection.ps1
~~~


## 2026-11-20 independent review, round 1

**APPROVED.** The reviewer matched all 524 live inputs against the frozen
manifest, checked the archived and live reports, and compared all ten
pinned Ceylon files. The stage program matched the exact 11 lines across
all four package forms. Bytecode inspection confirmed lexical
`invokespecial` calls and virtual inclusive `invokeinterface` calls.
Independent probes exercised prefix-only and suffix-only demand,
nullable and guarded results, shared helpers, cutover priority and
overflow alongside an ordinary control. The helper escape and
directional call on a derived view both received located diagnostics.
Sources and compiled probes are in `build/m88/review-round1/`.

## 2026-11-20 milestone and batch closure

Closed M88 and the M86–M88 batch under the user's authorization after
independent round-one approval. The working tree, staged index and
committed tree match the inventory and bytes of all 524 reviewed code,
build, test and fixture inputs. Verification records are in
`build/m88/closure/`. The four package forms of the stage program matched
the 11-line oracle with empty stderr and exit 0 under
`--limit-modules java.base`.
[Integrated stage program](../../jvm/src/test/resources/programs/streams/collection-composition-batch-exit.ceylon) ·
[Output oracle](../../jvm/src/test/resources/programs/streams/collection-composition-batch-exit.txt) ·
[Timed completion](development-feedback.md#2026-11-20-m88-offline-completion)

## 2026-11-20 batch reassessment

Reassess pair-valued split and native positional Tuple slicing before
choosing the next batch. The joined split probe reaches the checked
`Integer[][2]` result and the independent `[left,right]` control isolates
the missing sequence-valued Tuple positions. A split milestone needs
to carry each typed half while preserving the exact captures at the
seam. The positional Tuple suffix probe retains the checked Integer
head after the cut. A separate native Tuple milestone needs to
preserve that position type while treating stored prefix elements and
the terminal according to the checked native dispatch. Both candidates
need fresh scope approval.
[Planning probes](../../specs/jvm-joined-sequence-slicing-proposal.md#planning-evidence)
