# M84 lazy chain predicate queries

## 2026-11-20 implementation and focused validation

Implemented the [approved M84 scope](../../specs/jvm-chain-queries-proposal.md#proposed-milestones)
from M83 commit `326e9726b86d9da52bf08d7d32e9fe87d57f20f0`.

- `any`, `every` and `count` dispatch on the captured operands through
  the original checked Iterable slots. The lambda or callable-producing
  expression is evaluated once per query. The wrapper forwards the
  same callable to both operands it reads. It stops `any` on true,
  stops `every` on false, and sums the two counts left to right.
- The verifier checks the shortcut declarations, operation, capture
  identity and callback forwarding for all three overrides. The
  inherited quantifier loops, Empty constants and ArraySequence
  delegation are also checked. Count uses the M83-verified default
  loop and the existing native Array adapter for an ArraySequence.
- The use proof records direct query expressions reached from a chain
  root. This includes a direct nonempty chain and a nonempty typed
  helper shared with ordinary producers. An unrelated nonempty
  producer still receives the general diagnostic. Query method
  values, mutable storage, unsupported operand owners and pending
  chain slots have located diagnostics before publication.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.chainRetains*' :jvm:test --tests '*StreamCompilerTest.chain*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExit*' --offline --console=plain
python build/m84/provenance.py
~~~

The final focused wrapper passed in 30 seconds as reported by Gradle.
The checker verifies the three slot identities, unary nullable Integer
callback inputs and exact result types. The runtime trace checks
factory evaluation, operand and element order, both short circuits,
nullable payloads, nested chains with ArraySequence, and exact Empty
forwarding and results. The dispatch probe receives only the two
`count` slot calls and verifies reference identity of their callback
arguments. The source map identifies the original wrapper calls.

The collection composition fixture prints `false`, `4`, `true`,
`true` and `2` for a saved Integer chain, then traverses and materializes
the chain before sequence join and Tuple append. The direct and typed
nonempty paths and the ordinary typed-helper call also query their
operands. The four embedded and explicitly linked class-directory and
JAR launches passed with exact stdout, empty stderr and exit 0 under
`--limit-modules java.base`.

The provenance comparison matched nine pinned upstream Ceylon Git
blobs against bootstrap resources and the staged checker JAR. It
also retained the native Array reference with its predicate anchors.
The comparison alone read the sibling checkout.
[Original bodies](../../IMPORTS.md#m84-lazy-chain-predicate-queries)

## 2026-11-20 frozen candidate and completion

The offline wrapper exited 0 in **544.4158606 seconds**. All **473
tests** passed across the three freshly executed test tasks, with zero
failures, errors or skips. Both 524-input manifests match SHA-256
`aee5230c2a65afde17ad4e735e5a3435fc4b5742b385a3fd825083e1f39641dd`.
The candidate is ready for independent review.
[Command, environment and coverage](development-feedback.md#2026-11-20-m84-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED.** The reviewer matched all 524 inputs against the frozen
manifests and reconciled the fresh offline results. An independent
public CLI probe used two nullable ArraySequence operands and traced
callback factory evaluation, operand and element order, and both
quantifier short circuits. Bound predicate method values and `each`
on a saved chain received located JVM diagnostics. The independent
probe sources are in `build/m84/reviewer/`.

## 2026-11-20 milestone closure

Closed M84 under the user's M83–M85 batch authorization after
independent round-one approval. The working tree, staged index and
committed tree are checked against the same 524 reviewed code, build,
test and fixture inputs. Verification records are in `build/m84/closure/`.
M85 is next and covers the original `find` and `findLast` searches.
