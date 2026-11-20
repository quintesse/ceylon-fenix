# M85 lazy chain directional search

## 2026-11-20 implementation and focused validation

Implemented the [approved M85 scope](../../specs/jvm-chain-queries-proposal.md#proposed-milestones)
from M84 commit `d63029440fbf1d3a1e92b199bf5b9020f5a61f08`.

- `find` searches the left operand first. `findLast` searches the right
  operand first. The JVM stores the first result and calls the fallback
  slot only when that result is null. It forwards the same checked
  predicate and propagates a failure from the first call.
- The verifier checks the original shortcut identities, the present
  element callback type, capture direction, null defaulting and
  predicate forwarding. The original Iterable search loops distinguish
  early return from saving the most recent match. ArraySequence forwards
  to the pre-existing native Array operations. The Empty paths use the
  original null refinement and inherited List reverse search.
- Direct and typed helper calls participate in the existing chain proof.
  Its nonempty exception applies at the proven query expressions. The
  checked search expects a present Integer. A callback with a nullable
  Integer parameter receives a located carrier diagnostic. Unrelated nonempty
  search sites, method values, mutable storage, unsupported operands and
  pending chain slots retain located diagnostics before publication.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.chainRetains*' :jvm:test --tests '*StreamCompilerTest.chain*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExit*' --offline --console=plain
python build/m85/provenance.py
~~~

The final focused wrapper passed in 32 seconds as reported by Gradle.
The checker verifies the slot, callback parameter, optional result and
direction. The executable trace covers an ordinary producer and a saved
chain through the same typed helpers, first-side hits in both directions,
both fallback paths, complete misses, nested chains and exact Empty
forwarding. Nullable payloads are omitted from callback calls. The
ordinary default `findLast` observes forward iteration while the native
ArraySequence operand searches in reverse. The dispatch probe verifies
reference identity of the callback on each fallback and that both
first-side exceptions suppress the second call. The source map identifies
all four original wrapper dispatch sites.

The final composition fixture starts with the batch oracle `false`,
`4`, `true`, `true`, `2`, `2`, `4`, `1`, `2`, `3`, `4`, one item per
line. It then materializes the chain, joins a sequence and appends to
the tagged Tuple. The last group checks direct and inferred nonempty
results and the typed helper shared with an ordinary producer. Embedded
and explicitly linked class-directory and JAR launches all passed with
exact stdout, empty stderr and exit 0 under `--limit-modules java.base`.

Ten original Ceylon Git blobs matched the bootstrap resources and the
staged checker JAR. The provenance comparison also retained the pinned
Array native reference with its directional search anchors. Only the
comparison read the sibling checkout.
[Original bodies](../../IMPORTS.md#m85-lazy-chain-directional-search)

## 2026-11-20 frozen candidate and completion

The offline wrapper exited 0 in **541.3688434 seconds**. All **475
tests** passed across the three freshly executed test tasks, with zero
failures, errors or skips. Both 524-input manifests match SHA-256
`b827a8631f02f7cc6d3b91a45b024fddfe04d5863ecbd6a48184fd7d8f8f9f66`.
The candidate is ready for independent review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m85-offline-completion)

The separate public CLI reproduction repeated the four launches from
the fixture above. All exits were 0, and the complete stdout bytes
matched including the final line ending. Stderr was empty. The raw
streams, package results, source maps and disassembly are in `build/m85/`.

~~~powershell
pwsh -NoProfile -File build/m85/package.ps1 *> build/m85/package.log
python build/m85/package-results.py
~~~

## 2026-11-20 independent review, round 1

**APPROVED.** The reviewer matched all 524 live inputs against the
frozen manifests and checked the 475 fresh results against the recorded
wrapper timing. The independent probe with two nullable ArraySequence
operands exercised zero as a match, both dispatch orders, both fallback
directions, a nested miss and exact Empty forwarding. A separate
`findLast`-only program also exercised a nonempty helper shared by
ordinary and chain callers. Sources and compiled probes are in
`build/m85/reviewer/`.

## 2026-11-20 milestone and batch closure

Closed M85 after independent round-one approval under the user's
M83–M85 batch authorization. The final batch program prints `false`,
`4`, `true`, `true`, `2`, `2`, `4`, `1`, `2`, `3`, and `4`, one result
per line. The remaining output verifies materialization, sequence join,
Tuple append and shared typed-helper dispatch. All four package forms
match the complete 36-line oracle, with empty stderr and exit 0 under
`--limit-modules java.base`.
[Final program](../../jvm/src/test/resources/programs/streams/collection-composition-batch-exit.ceylon) ·
[Output oracle](../../jvm/src/test/resources/programs/streams/collection-composition-batch-exit.txt) ·
[Timed completion](development-feedback.md#2026-11-20-m85-offline-completion)

The working tree, staged index and committed tree are checked against
the inventory and bytes of all 524 reviewed code, build, test and fixture
inputs. Verification records are in `build/m85/closure/`.
