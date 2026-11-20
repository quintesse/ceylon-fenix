# M83 lazy chain cardinality

## 2026-11-20 implementation and focused validation

Implemented the [approved M83 scope](../../specs/jvm-chain-queries-proposal.md#proposed-milestones)
from M82 commit `fb1f29c5ce8da2a61717d88de5f5cce704f08c2d`.

- A saved Integer or nullable Integer chain can be queried through the
  existing widened Iterable helpers. The checked `empty` and `size`
  overrides dispatch through the original getter slots on the captured
  operands. The first nonempty result stops `empty`. `size` reads both
  operands left to right. A second read dispatches again.
- The verifier checks the two shortcut refinement identities, the
  `outer`/`other` operands and their expressions. It also checks the
  inherited `size` call to `count` with the always-true predicate and the
  default count loop. The existing selector brings that default into a
  program when it selects `size`. Empty forwarding still returns the
  exact right operand and keeps its getter behavior.
- The chain use proof admits direct getter navigation separately from
  direct method invocation. The existing checks for operand transport,
  unavailable queries, method values and mutable storage still reject with
  located JVM diagnostics before publication. The widened helper accepts
  an ordinary producer in the same compilation. The existing nonempty
  default guard still applies to a statically `{Integer+}` read.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.chainRetains*' :jvm:test --tests '*StreamCompilerTest.chain*' :cli:test --tests '*CompileCommandTest.collectionCompositionBatchExit*' --offline --console=plain
python build/m83/provenance.py
~~~

The final focused wrapper passed in 21 seconds as reported by Gradle.
The checked fixture verifies Boolean and Integer results and their
Iterable slots. The executable fixture compares an ordinary producer
with a chain through the same query helpers. It covers nested chains,
an exhausted left producer, nullable elements, canonical Empty and
default count execution. The dispatch probe forbids iterator calls and
varies the left getter's results across repeated reads. The source map
identifies the two original overrides, original `size` and the count
loop. A rejected JoinedSequence operand still reports a located
diagnostic through a widening helper. The rejection harness verifies
there is no output or publication.

The existing collection composition CLI test now prints `false` and
`4`, traverses the saved chain, materializes it through a comprehension,
joins the saved sequence and appends to the tagged Tuple. The four
embedded and explicitly linked class-directory and JAR launches verified
exact stdout, empty stderr and exit 0 under `--limit-modules java.base`.

The provenance comparison matched the pinned upstream Iterable,
Iterator, Sequential, Sequence, ArraySequence, Empty, ChainedIterator
and Tuple Git blobs against bootstrap resources and the staged checker
JAR. The comparison alone read the sibling checkout.
[Original bodies](../../IMPORTS.md#m83-lazy-chain-cardinality)

## 2026-11-20 frozen candidate and completion

The offline wrapper exited 0 in **574.0028779 seconds**. All **471
tests** passed across the three freshly executed test tasks, with zero
failures, errors or skips. Both 524-input manifests match SHA-256
`3ac345d262d34b9ef524a386cf2c81ed6d40ae8b4e166616b806f6d1701f7255`.
The candidate is ready for independent review. [Command, environment and coverage](development-feedback.md#2026-11-20-m83-offline-completion)

## 2026-11-20 independent review, round 1 and correction

The reviewer found that a direct or inferred nonempty chain still
received the general nonempty-default diagnostic on `empty` and `size`.
The existing chain proof now records the checked getter expressions
it reaches through direct navigation, immutable locals and typed
helpers. Only those expressions qualify for the nonempty getter
exception. An unrelated ordinary nonempty getter still receives its
located diagnostic, including in a unit with a supported chain read.

The same focused wrapper passed in 28 seconds as reported by Gradle.
The JVM fixture now exercises a direct nullable chain, an inferred
nonempty local and a nonempty typed helper that receives both a chain
and an ordinary listed producer. Both getter reads run on both paths
through the helper. Separate rejection cases check the unaffected
nonempty guard for `empty` and `size`. The real CLI composition
fixture exercises the nonempty cases with Integer elements in all
four launch forms. Exact Empty forwarding remains covered through
the original widened interface.

## 2026-11-20 review-corrected frozen candidate and completion

The offline wrapper exited 0 in **572.5795152 seconds**. All **471
tests** passed across the three freshly executed test tasks, with zero
failures, errors or skips. Both 524-input manifests match SHA-256
`654ac895993ebd7cd17eb253ea53b3950a83024cb1a476d94d81c2e01cd0c416`.
The four packaging launches exercised the original and added cases with
exact stdout and empty stderr under `--limit-modules java.base`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m83-review-corrected-offline-completion)

## 2026-11-20 independent review, round 2

**APPROVED.** The retained reviewer approved the corrected candidate with
all 524 frozen inputs matching the recorded SHA-256. Independent probes
exercised direct and saved nonempty chains and checked the diagnostic
boundary for unrelated nonempty reads and the still-pending `any` slot.
Probe sources are preserved in `build/m83/round2/reviewer/`.

## 2026-11-20 milestone closure

Closed M83 under the user's M83–M85 batch authorization after independent
round-two approval. The 524 reviewed code, build, test and fixture inputs
are checked against the working tree, staged index and committed tree.
Verification records are in `build/m83/closure/`. M84 is next and covers
the original `any`, `every` and `count` predicate queries.
