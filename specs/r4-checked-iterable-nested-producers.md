# Checked nested and chained Iterable producers

## Outcome and baseline

Execute original `flatMap`, `product`, `chain` and `cycled` on ordinary, independently compiled and native receivers. Implement the checked top-level `expand` function, `ChainedIterator` class and `Iterable.contains` default on the same registered source path. The four public view operations reach twelve pinned native forwarding statements across String, Array and Tuple. The same nested-comprehension lowering must produce both the flattened elements of expand and the typed pairs of product.

The independently approved M236.19 round two baseline is `068cc733e5512d8d7ae2182c521be78b758bfe6d`. Two 283-input source exports reproduced the 928,108-byte archive at SHA-256 `06d61e5cc90e953f756b06255b7d0e5a1956281bdd2a6851dcc1b9ed94476c99`, with 616 indexed payloads and 521 classes. The index SHA-256 is `22aea0acb696ff99d01f02481d57afb147d80bc14df3c83662eda57fa869413d`. Reuse the real Tuple constructor and value-dependent descriptors, the immutable registered caller bindings and the receiver-keyed Null/Nothing evidence. The approved candidate passed 694 tests in 704.4896053 seconds under the batch timing override, with 84 strict launches and +0.3448911 seconds over 23 matched timing phases. [Reviewed M236.19 baseline](../docs/history/milestone-236-19-checked-iterable-indexed-paired-interpose-by.md#2026-11-29-closure) · [Predicate streams](r4-checked-iterable-predicate-streams.md)

## Source and receiver ownership

All inputs come from revision `060c4faecbcf0f334565832354683b4bb1d31e2c`.

| Source within language | SHA-256 |
| --- | --- |
| src/ceylon/language/Iterable.ceylon | `444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd` |
| src/ceylon/language/expand.ceylon | `1b988706f0dbc1f0b8a5e1a94858ced6dffcdfc6679085685175160616481ac9` |
| src/ceylon/language/ChainedIterator.ceylon | `9ec3d30ef65d6a3579306e8a3fb83c453810556d96aee6bc4066dabcca356d59` |
| src/ceylon/language/Tuple.ceylon | `e5a4d7eb5f893c0626e243531c6770edfb4c5532084f1765c124a1d3315f0735` |
| runtime/ceylon/language/String.java | `95764f1365d389cacf47850f8c0866e4fe52789ba238d64dd32d893792e14740` |
| runtime/ceylon/language/Array.java | `bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da` |
| runtime/ceylon/language/Tuple.java | `3da30ffe6f27913c616322765e8adcb29a49631d537b7663b67c62782ae27eb3` |

| Checked declaration in Iterable.ceylon | Actual source call or producer | String.java | Array.java | Tuple.java |
| --- | --- | ---: | ---: | ---: |
| flatMap, 437 | Top-level expand applied to virtual map(collecting) | 3191 | 2908 | 1172 |
| chain, 1428 | Original refined object and ChainedIterator(outer,other) | 3180 | 2897 | 1136 |
| product, 1489 | Two for clauses yield the real tuple [x,y] | 3290 | 3024 | 1261 |
| cycled, 1507 | A captured receiver whose iterator restarts on exhaustion | 3206 | 2924 | 1193 |

## Required checked behavior

- Extend `CheckedProducerSyntax` beyond its current one-for, optional-guard, terminal-yield shape. Retain the declaration, source position, lexical scope, applied iterable type and captures for each of two checked for clauses and the final yield. Lower through the registered producer/companion path introduced by M236.18. Each outer element supplies a fresh inner iterator. An empty inner advances to the next outer element without yielding a value; accepted null elements are distinct from Finished. Preserve acquisition, pulls and exceptions at their original evaluation points. Keep ordinary application-private producers and existing single-clause or guarded comprehensions operational.
- Compile the actual `expand<Element,OuterAbsent,InnerAbsent>` declaration (expand.ceylon:26–31). The result preserves Element and the union of the two absence types. FlatMap dispatches map on the original receiver and passes its actual result to expand. Retain callback identity and descriptors for the mapped **stream** result, its inner elements and absence. An override can return a different iterable. Product recreates an iterator on the same right-hand iterable for each left element, yielding actual two-position Tuples. Authenticate left and right element types separately and the union of the two input absence types. Use the actual checked representations of Null, Nothing and optional elements across the separate-caller ABI.
- Compile all ten chain refinements. Empty, any, contains and every short-circuit in original left-to-right order. Size and count sum both results. Each completes the left call before the right. Find tries left then right; findLast tries right then left, short-circuiting on a present result. Its iterator constructs the checked ChainedIterator whose initial state acquires first.iterator(). After the first Finished, it acquires second.iterator() once, clears the switch flag and returns the next result from that cursor. Preserve its string expression. Bind the result's element union and absence intersection; a nonempty input on either side proves the chain nonempty. These refined operations call the corresponding receiver slots and must preserve observable overrides.
- Supply and bind the original `Iterable.contains(Object)` at line 186. It calls virtual any with a unary predicate that guards null before checked equality. Keep the existing optimized Array/String implementations and existing Category/Collection behavior where their checked refinements select them. Verify source erasure and actual dispatch on all affected inherited callers. The closure captures the sought object and retains its boxed Boolean result and checked parameter evidence.
- Cycled preserves the receiver's Element and Absent. Its view captures the receiver, its size getter raises the authored assertion even for an empty receiver, and its cursor starts with emptyIterator. On each exhausted pull it acquires a new receiver iterator and pulls it exactly once. An empty source therefore produces Finished while permitting a subsequent next to reopen it. Retain the view and iterator string refinements. A nonempty finite source repeatedly traverses the current receiver; never cache its values.

## Acceptance and limits

1. Exercise all four public operations from ordinary and separate Ceylon through String, Array and Tuple, plus a direct checked call to expand. Verify all twelve staged forwarders and nonvirtual companion body entries. Attach the graph receipts for the two checked clauses, yields, secondary class, top-level declaration, generated cursors, refinements, native spans and actual target slots. Check public bindings, type arguments, constructor ownership and classfile calls using the existing registered allocator. The runtime must not depend on private compiler-generated classes belonging to a caller.
2. Use an independent observable receiver to record iterator acquisition, individual pulls and callback calls. Test empty outer, leading and intervening empty inners, nullable values, early bounded pulls from a nonfinite source, a throwing inner and iterator restart. For product prove right-hand reacquisition and typed unequal positions. For flatMap prove override dispatch on map. For chain prove empty/short-circuit/ordering behavior of all nine non-iterator refinements and the one-time cursor switch. For cycled prove fresh receiver state on successive cycles, repeated empty pulls and the authentic size assertion. Check exact reified element and absence for mixed and nonempty cases.
3. Run strict relocated directory and JAR consumers, two isolated source builds, classfile/receipt/ABI checks and one frozen completion against the approved timing peers. Outstanding full-String and whole-library obligations stay visible.

The collecting boundary also exercises checked conditional and block returns with canonical empty enumerations, immutable collector and result aliases, and scoped named collectors. A chain chooses registered transport when a checked operand requires it. When both producers are proven application-private, the existing private chain path remains usable.

**Separate follower.** `narrow<Type>` at Iterable.ceylon:493 uses a reified `is Type` guard and yields `Iterable<Element&Type,Null>`. Its three native forwards are String:3279, Array:3011 and Tuple:1164. Before admitting it, prove descriptor-directed testing for each supported runtime type shape, including null, union, applied class/interface arguments and variance, with the correct result intersection and no raw-class false positives. Verify accepted and rejected elements of the same erased class with distinct applied arguments, plus ordinary/independent type evidence. The four operations above do not rely on a general reified type guard.
