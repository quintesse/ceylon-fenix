# Source-built Range, Measure and Span for indexes

## Executable scope and baseline

Return genuine language range objects from independently compiled `Iterable.indexes()` calls. An empty stream yields the canonical Empty; an ordinary nonempty Iterable returns a Measure; the Sequence refinement returns a Span. Native String has two distinct implementations for its boxed and unboxed entry points. Preserve their concrete case and code-point indices. A separately compiled caller must be able to distinguish the original Range and Empty cases and operate on the nonempty result.

The reviewed M236.23 round-five commit is `0033a0e8c9bdfd3cfdcf6349f1125ef64f4739de`, archive `a031fdbda58bfadc0105f8d2deee2a7f308aef5339bd9896d5d2431d5e4c88fb` (647 payloads, 548 classes). All 694 cases passed in 706.3169678 seconds under the batch timing override. It publishes the Sequence companion and native Tuple accessor. The two outstanding indexes rows are in the matched first-missing report with SHA-256 `d4cc44d17029e0578ced07220768eeac1ca12019ffd44c7a8e91e7a65b73a920`. [Partition and Sequence sort](r4-checked-partition-sort-materialization.md) · [Measure traversal for search](r4-checked-searchable-list-inclusion-ranges.md)

## Source and public representation

Use revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. The following byte pins are for `language/src/ceylon/language/`.

| Checked file | SHA-256 |
| --- | --- |
| Range.ceylon | `ccb24c4f45cb43bc1203a216d5844a6a7f0ddc835852223c3e51355cc842ff96` |
| Measure.ceylon | `268cfe12995881b941c458e1ab452dec90024e4edf1c4f13f1bda06e705728ac` |
| Span.ceylon | `fdd1e73d14ef18ea8cea3d82ea9147c66121ac8fb4861b6e12e3b400caac9998` |
| Iterable.ceylon | `444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd` |
| Enumerable.ceylon | `8a1a0434750235703fa3f31eaa38cf2de24048880fbce83d3a3dd8595dac57bb` |
| Sequence.ceylon | `fa24314b136af27f6f336f295f95636acef606d32acacb998438b8a6d780e348` |
| Sequential.ceylon | `34c1a9f4aaddd0d12a99b65933bd3962033742b35e9baed436604f8789c443b6` |
| Empty.ceylon | `56e17c397e31331695cac8347a8b844ec56c5194699a1531ce27ea7e7ec420ff` |
| List.ceylon | `05280bc8994f8b6e6b8e5570a574b855c3c8e97a6fcb25080366d343de2be723` |

The native owners beneath `language/runtime/ceylon/language/` are String.java (`95764f1365d389cacf47850f8c0866e4fe52789ba238d64dd32d893792e14740`), Array.java (`bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da`) and Tuple.java (`3da30ffe6f27913c616322765e8adcb29a49631d537b7663b67c62782ae27eb3`).

Reserve the original abstract Range owner, its two checked cases, both top-level factories, their real cursor owners and individual applied types. Preserve the self-bound `Element satisfies Enumerable<Element>`, the checked case relationship, real nonempty Sequence and iteration, and accurate reification. Empty remains a distinct singleton outside Range. Limit ordinary/separate expression admission to verified applications, initially Integer, but implement generic Range operations through the checked Enumerable slots whenever a public generic constructor or factory admits other values. Verify a second real Enumerable value type on that route. An Integer cast at a public generic entry would violate its signature.

Use `VerifiedSpan`, `VerifiedMeasure`, `IntegerSpanLowering`, `IntegerMeasureLowering` and `IntegerRangeCollections` to identify original bodies and reusable scalar IR. `VerifiedMeasure.verifiedExport` already traverses verified Span and native-number evidence; share it within the same verified source invocation. `RegisteredMeasureTraversal` produces an internal cursor for immediately consumed search loops. It cannot satisfy a public declaration, returned object, discriminated Range|Empty, generic constructor or reified nominal identity. Keep its verified paths until a replacement preserves the search and overflow witnesses.

- Select the checked `measure(first,size)` decision and the complete `span(first,last)` factory. Nonpositive measure returns Empty without constructing Measure; direct Measure construction asserts positive size. Bind endpoints, size, independent iterator, lastIndex, rest, indexed access, longerThan/shorterThan, increasing/decreasing, shifted and the checked Range membership operations. Keep Range.coalesced and distinct returning the original nonempty receiver. For methods already published by Sequence/Iterable/List, including equality, hash, rendering and reversal when admitted, resolve the actual override and any bridge before allowing calls; do not expose an inherited default with different observable behavior.
- Measure's iterator uses a counted position and successor only after the first pull; its last and in-range indexed reads call neighbour. Span computes increasing and its recursive flag from checked offsetSign and successor/predecessor operations. Its iterator tests `result.offset(last)==0`; size and indexed reads have separate checked offset/neighbour failures. Descending Span and independently observed rest/results must use those bodies. Preserve Range.contains' reified Element guard, native containsElement semantics (including checked offset), and actual Span/Measure alternatives of includesRange. Distinguish exposed checked slots and outstanding full-unit obligations using the allocator. Do not claim full serialization support from Range's serializable declaration.

## Caller and refinement routes

| Checked/native route | Original behavior to exercise |
| --- | --- |
| Iterable.ceylon:310; Array.java:2972–2974; String.java:3247–3248 | Virtual size then `0:size` through the real measure factory. Preserve the public union and native Object-erased bridge. |
| Sequence.ceylon:69–77; Tuple.java:1445–1451 | Sequence.lastIndex defaults to size−1; indexes is `0..lastIndex` and returns a real Range; keys calls virtual indexes. Tuple's two forwards call the genuine Sequence companion and return covariant Range. |
| Empty.ceylon:41–44; Sequential.ceylon:34 | Empty.keys and indexes both return itself. Other admitted Sequential.keys uses `0:size`, with the actual result subtype and bridges. |
| String.ceylon:229; String.java:398–418 | Boxed getKeys delegates to its static method. It counts code points and returns canonical Empty or `new Span<Integer>(Integer.$TypeDescriptor$,0,size-1)`. The static String.indexes calls this getKeys; boxed String.indexes reaches Iterable's Measure path above. Preserve the annotations, typed Sequential return, nominal case and original constructor's descriptor/boxed endpoint ABI. |

Keep List.keys scope precise. At List.ceylon:141 it returns a live List.Indexes, and Array.java:2770–2771 delegates to the List companion. Neither can be implemented by returning a snapshot Span or the general Correspondence membership Category. Only admit String.keys if normal and separate checked binding selects its own Sequential<Integer> result and the boxed/static bridge, without mispublishing List/Array keys or broadening the existing Correspondence receiver hierarchy. Otherwise record the actual incompatible slot, keep String.keys and static String.indexes open together, and require the independently executable Iterable/Sequence/Empty indexes paths to prove the first result.

## Acceptance

1. Through ordinary Ceylon, a separately compiled consumer and typed Java, check empty/nonempty case, source module/owner, descriptor, canonical Empty, independent iteration, first/last, index reads, rest, membership, equality/hash and preserved identity refinements. Exercise distinct equal-valued Measure and Span from native boxed/static String entry points with supplementary characters. On an independent receiver verify exact virtual size reads and on an independently implemented nonempty Sequence verify virtual lastIndex and keys→indexes. Use real Array and Tuple forwards. Test both positive and rejected range case guards.
2. Include ascending, descending, singleton and recursive/boundary cases, nonpositive size, negative indices and checked overflow. Retain the established private application tests for wrapping successor versus demanded last overflow, index-before-bounds failure and reverse traversal. Independently execute public cases with extreme Integer values and a second Enumerable implementation without exhausting a huge range. Authenticate reified case/argument tests using the actual Range hierarchy and supported applications. Unsupported general type or metamodel operations retain their own obligations.
3. Allocate public checked slots, constructors, case/descriptor recipes, generated cursors, native spans and source/classfile evidence using the shared M239 receipts; verify native dispatch, covariant bridges and predecessor code paths. Retire any explicit indexes first-missing obligation only when both independent checked binding and the scoped native publication actually satisfy its receipt. Require independently verified evidence for its successor. Rebuild the registered product twice, execute strict relocated directory/JAR consumers, and use one frozen completion and matched peers.
