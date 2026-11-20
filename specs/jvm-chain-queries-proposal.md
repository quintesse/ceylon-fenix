# Post-M82 proposal for queries on lazy chained streams

Proposed on 2026-11-20 against clean baseline `fb1f29c5ce8da2a61717d88de5f5cce704f08c2d`. M80–M82 established lazy chain traversal, saved joins and native Tuple append. M83–M85 let a Ceylon program query a saved chain while preserving the operand dispatch and evaluation order of the original `Iterable.chain` wrapper. The user approved the batch on 2026-11-20 with independent review and one local closure commit per successful milestone.

## Scope and alternatives

| Candidate | Result and dependencies |
| --- | --- |
| Chain queries | Existing typed helpers can carry a saved chain into cardinality, predicate and search queries. These operations share the wrapper, its two captures and checked member dispatch. The wrapper's short circuits and right-first search make execution distinguishable from generic cursor traversal. |
| JoinedSequence slicing | `joined[2...]` can return the exact right operand at the seam. In the general case the original overrides fall back to Sequence, whose bodies may redispatch through the receiver or construct a view. `slice()` additionally returns a pair of sequences. This is a coherent follow-on with its own owner and result transport work. |
| Tuple slicing | `["tag",1,2][1...].first` has checked type Integer. Native direction, bounds conversion, cross-terminal concatenation and positional result recovery introduce a separate set of dependencies. |

The immediate stage ends when a saved chain supports the queries below and can still be traversed or consumed by the existing materialization path. Later stages can extend composed collection slicing, then recheck the remaining library closure and explicit linkage work. Project progress is measured by executable original bodies, documented native adaptations and source-level behavior on admitted programs. Full Ceylon and original library source compatibility remains the goal, with JDK 25, explicit local linkage and byte-preserved library sources.

## Proposed milestones

**M83 — cardinality on a saved chain.** Execute the wrapper's original `empty` and `size` overrides on M80's Integer and nullable Integer domains. For `{1,2}.chain({3,4})` carried through a direct `{Integer*}` helper, expect `false` and `4`. Check exact Empty forwarding, an exhausted left producer, null as an element, nested chains and two reads that recompute against their operands. Verify that `empty` short-circuits after a nonempty left result and `size` reads left then right. Pin the existing original operand default for size through count where needed. Use a focused instrumented dispatch probe to distinguish operand slot calls from opening the wrapper cursor.

**M84 — predicate queries on a saved chain.** Execute original `any`, `every` and `count` with one checked unary Boolean callback whose parameter agrees with the chain element type. Trace left-to-right callback effects, `any` stopping on true, `every` stopping on false, and `count` querying both operands once. Cover canonical Empty, nested chains, typed helper arguments and results, and nullable elements included in predicate calls. Use original operand defaults or admitted physical refinements through their checked slots.

**M85 — directional search on a saved chain.** Execute original `find` and `findLast` using the existing callback convention over the present element type. `find` searches the left first and uses the right only on a miss. `findLast` searches the right first and uses the left only on a miss. Exercise both successful first-side short circuits and both fallback paths, null filtering, complete miss, nesting and typed helper transport. Trace a failing first-side search to confirm that it prevents evaluation of the fallback side.

For each milestone cover an ordinary producer and a chain through the same widened helper, including an exact Empty chain returning an existing owner. Use traced refinements to distinguish virtual queries on the captures from a scan through their iterators. Evaluate the callback expression once per query and forward the same callable. Existing traversal, sequence join and Tuple append stay usable in the same compilation. Keep unsupported escapes as located JVM diagnostics before application publication. Maintain focused rejections for method values, mutable storage, unsupported operand owners, and still-unimplemented chain slots. Keep `each` for a separate void-callback extension and `contains` for its Category and Object dispatch. New chain operand domains, general polymorphic escape, JoinedSequence and Tuple slicing, and a standalone collection runtime ABI remain outside the proposed scope.

## Stage exit and implementation handoff

```ceylon
{Integer*} together({Integer*} left, {Integer*} right) => left.chain(right);
shared void run() {
    value items = together({1,2}, {3,4});
    print(items.empty);
    print(items.size);
    print(items.any((Integer n) => n == 2));
    print(items.every((Integer n) => n > 0));
    print(items.count((Integer n) => n > 2));
    print(items.find((Integer n) => n % 2 == 0) else -1);
    print(items.findLast((Integer n) => n % 2 == 0) else -1);
    for (n in items) { print(n); }
}
```

The proposed exact stdout is `false`, `4`, `true`, `true`, `2`, `2`, `4`, `1`, `2`, `3`, `4`, one item per line, with empty stderr and exit 0. Run the integrated CLI packaging case in embedded and explicitly linked class directories and JARs under `--limit-modules java.base`. Retain the M80–M82 composition regression.

1. Extend `VerifiedStreamChain` to verify each newly executed wrapper override in pinned `Iterable.ceylon`, including refined declaration identity, captures, callback forwarding and lazy branch structure. Reuse verified operand defaults from `VerifiedStreamUnit` where applicable. Record newly executed original bodies in the provenance record.
2. Trace `ScalarLowering.addChainOwner`, stream slot selection and the `SequenceViewUses.ChainUses` proof together. Admit checked getter reads separately from direct method invocation. Retain operand provenance through immutable locals and direct typed helpers, keeping distinct calls to a shared helper independent. Verify every reachable physical owner. Exercise mixed chain and ordinary uses before admitting a new slot. Reassess the next checkpoint if a reachable owner needs an unplanned runtime boundary.
3. Extend the existing checker, JVM stream and CLI packaging test families. Combine compatible successes and retain independent rejection causes. Run one timed fresh offline completion command per frozen candidate as prescribed by [development validation](../docs/usage/development-feedback.md). M82 passed 469 tests in 530.7909168 seconds, leaving about 69 seconds under the 600-second ceiling. Record observed timing and coverage for each candidate. Batch approval would authorize separate independent review and one local closure commit for each successful milestone.

## Planning evidence

Staged public CLI probes used Temurin 25.0.4.1. The positive control compiled and printed 1 through 4 on separate lines under `--limit-modules java.base` with exit 0. The stage-exit example checked and returned a JVM diagnostic on all seven query lines at column 11. The shorter chain search probe also checked and failed compilation at both qualified calls. JoinedSequence span-from and measure checked and failed on both indexed uses. The Tuple suffix checked with Integer head and failed at its range index. All four rejected compilations exited 1 and published no class directory.

A separate probe through a typed nullable-stream helper checked all seven queries and `each`, then received a located JVM diagnostic for every call on the chain. The ordinary-stream control compiled and ran under `java.base` with exit 0. A widened receiver with traced source refinements also compiled and ran in the ordinary-stream case. These sources are in ignored `build/post-m82-chain-investigation/`.

Probe sources are in ignored `build/post-m82-planning/`. Commands used `java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types <source>`, `java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out <output> <source>` and `java --limit-modules java.base -cp <output>/classes org.eclipse.ceylon.fenix.generated.Program`. Milestone results above are acceptance oracles derived from the original bodies. This planning checkpoint did not run the completion suite.
