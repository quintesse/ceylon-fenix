# Checked Iterable distinct, group and tabulate

## Outcome and baseline

An ordinary and a separately compiled Ceylon client can traverse distinct values, classify values into ordered nonempty sequences, and tabulate nullable results. The actual receivers are String, Array, Tuple and an independently implemented Iterable. Group's result uses the original mapped Map view and its missing-key semantics. The same checked ElementEntry declaration supports distinct's per-cursor collision chains and group's per-key collections.

The reviewed M236.21 commit is `1ba0b6d1d4d6e1dd9410ce4c07f49c93abfcf481`. Its independently approved round-two source-built archive has SHA-256 `6168f6fabd2137aa58977616187cdaf4f5108a2caf93d0bc5d07d6de8a337815`, 630 authenticated payloads and 533 classes. The 1,215-input freeze SHA-256 is `0c55ced6c5ea9ca703d0b2a238698213149b5bca06d25d507d1f5c2449556251`. The clean wrapper took 703.6969816 seconds with 694 passing tests. The registered linkage case took 102.691 seconds; the 23 matched phase medians sum to 56.1448111 seconds. The signed callback, native forwarder, and ordinary private fold paths are preserved, including the documented Tuple.max and mixed-callable limits. [Checked Summary](r4-checked-summary-map.md) | [Existing Map.items](r4-checked-map-items-and-generic-lists.md) | [Accumulators](r4-checked-iterable-accumulators.md)

## Source and call sites

Use upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`.

| Input within language | SHA-256 |
| --- | --- |
| src/ceylon/language/Iterable.ceylon | `444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd` |
| src/ceylon/language/Map.ceylon | `4ffbd2028f735078666a2d84a93a79518b2d565591595aa782bab6fda22596f3` |
| src/ceylon/language/functions.ceylon | `539c100994574a4f54809584ee4ac6e3e0b99a6179c7467c9a2432d227e28c7c` |
| src/ceylon/language/Array.ceylon | `42cbacc8d032d18bc8bb7477ee180acf5afb2e5bbc97e304773d53ec29debaa6` |
| src/ceylon/language/ArraySequence.ceylon | `bd86995868f7a4b0697dee08a5ef9a142a4209b470299a2094a053ea6a474e93` |
| src/ceylon/language/Entry.ceylon | `77cd9131e53c2f0920546baca671381e4fda5239dca408985a3c0972d5b06144` |
| runtime/ceylon/language/String.java | `95764f1365d389cacf47850f8c0866e4fe52789ba238d64dd32d893792e14740` |
| runtime/ceylon/language/Array.java | `bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da` |
| runtime/ceylon/language/Tuple.java | `3da30ffe6f27913c616322765e8adcb29a49631d537b7663b67c62782ae27eb3` |

| Iterable.ceylon operation | String.java boxed / static return | Array.java return | Tuple.java return |
| --- | --- | ---: | ---: |
| distinct, 1615 | 3211 / 3145 | 2930 | 1510 |
| group, 1763 | 3237 / 3132 | 2961 | 1497 |
| tabulate, 1733 | 3555 / 3567 | 3259 | 1516 |

## Checked lowering and providers

- Reuse the registered Summary/GroupEntry, checked identity declaration, coalesced, summarize, public Map.getOrDefault, Entry, Array.ofSize constructor and original ArraySequence. Extend `CheckedSummaryBody`'s typed source-level array construction/index/set, local bindings, nullable branches and checked calls to genuine ElementEntry and the local functions captured by a distinct cursor. Reuse the source-owned cursor and callable producer machinery. Keep `GroupEntry<Group,Result>` and `ElementEntry<Element>` as separate checked declarations. Bind the original constructor reference in group to its declared parameter order and applied descriptor through the real binary Callable ABI.
- **Distinct** returns a lazy stream preserving Element and Absent. Each iterator has its own underlying cursor, count and 16-slot Array of optional ElementEntry. Hash a present element by its checked hash magnitude modulo store size and use zero for null. Compare using `ElementEntry.has` with source operand order and nullable equality. Return the first actual representative. After inserting a new key, double the store and rebuild the chains precisely when count exceeds twice the capacity. Preserve source mutation, index/equality semantics, named arguments, pull order and Finished.
- **ElementEntry**, Iterable.ceylon:1839–1891, retains immutable next and element, first, null-aware has, iterative size and reversedSequence. ReversedSequence uses its real count, allocates Array.ofSize from the initial element, fills from the end through predecrement, and returns the checked nonempty ArraySequence. Authenticate the element descriptor and retain null elements. Distinct needs has; group needs construction and ordered conversion of the same node type.
- **Tabulate** calls virtual coalesced, then virtual summarize on the returned stream with the checked identity function and the original captured binary callback. Null input keys disappear. When a previous result exists the callback retains it; a previous null calls collecting(key) again. The map's key descriptor is `Element&Object` and the result descriptor comes from the original caller. Verify absence, nullable result and present-null observations independently.
- **Group** invokes virtual summarize with the caller's grouping function and the applied ElementEntry constructor. A null group key discards that input. It calls virtual mapItems on the resulting map, mapping each internal chain to reversedSequence. The source is consumed by the eager Summary; converting a group's elements into a sequence occurs on mapped-view access. Preserve key equality, element order within each group and original caller/receiver refinements.

## Real Map.mapItems and lookup

The baseline's `Map.getItems()` produces a Collection view. It supplies no mapping callback or mapped Map. Add the original `Map.mapItems<Result>` at Map.ceylon:241–288 to the existing physical Map owner. Bind its private lookup helper at line 100 to virtual `getOrDefault(key,Missing.instance)` and its scoped canonical singleton constructor to the real Missing declaration at 516. Keep the sentinel inaccessible through the public Ceylon API.

Emit each checked mapped-object refinement. Defines delegates to outer.defines. Get and getOrDefault first apply the actual reified Key test, then distinguish Missing.instance from a present null, invoking mapping only for present items. Iterator delegates to `outer.map(mapEntry).iterator()` and yields a new Entry with the original key and mapped item. Size and keys delegate to the outer receiver; clone defers to `outer.clone().mapItems(mapping)`. Preserve the view's applied key/result descriptors and its observable laziness. Establish a genuine reified Key check for each published supported shape; prove accepted and rejected applied-key instances with the same erased owner where admitted. A Java cast or dictionary snapshot would lose checked behavior.

## Acceptance and split

1. Use ordinary and independent Ceylon compilation plus an independently typed Java receiver. Verify all nine native forwards, three static String delegates and the actual companion/body-entry and Map refinement routes. Cover Unicode String, nullable Array, heterogeneous supported Tuple and an independent receiver with observable overrides. Record exact descriptors for Element, Absent, Group, optional Item, ElementEntry and the nonempty group sequence.
2. Drive distinct past the first rebuild with at least 33 distinct keys; force collisions, equal-but-distinct instances and repeated null, and reinsert values observed before resize. Verify original first identities and order, no duplicate after rehash, independent iterators, bounded pulls and mutation between iterations. For tabulate count per-key calls across absent, present-null and present-nonnull accumulator states. Check null-key exclusion and throwing callback propagation at the original evaluation point.
3. For group use repeated groups, a discarded group and a retained null element. Read specific groups by key and verify their encounter order. Independently exercise mapItems with an observable mapper, present null values, absent and wrong-type keys, nullable mapped results and caller-selected defaults. Cover defines, iterator, delegated keys/size and cloning with real receiver overrides. Observe both delayed callback execution and repeated view access. Confirm a supported nonempty group's typed sequence is read through the public result path.
4. Attribute checked sites, constructor references, closures, local functions, helpers and native source spans through the common allocator, then verify actual staged source/classfile providers and strict relocated JAR/directory launches. Retain previous Summary, Map.items, keys and accumulator witnesses. Use the standard two-source-build reproducibility proof and one frozen validation with matched timing peers.
5. If Map.mapItems cannot provide the real applied Key test, missing-versus-null dispatch, nonempty group result or an inherited Map refinement, record the concrete source/ABI obligation and failing independent caller. **Distinct and tabulate may close independently** only after both execute their complete bodies, six native forwarders and two static String delegates with the corresponding witnesses. Attribute only the ElementEntry members actually supplied on that path. Group, its three native forwards, the static String route and outstanding mapped Map/sequence operations remain open until their real consumers execute.
