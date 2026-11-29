# Checked partition and sort through native Array storage

## Outcome and baseline

Execute the complete checked Iterable.partition, Iterable.sort and Sequence.sort bodies. Partition creates a lazy stream of nonempty ArraySequence chunks. Sort materializes a separate Array and delegates ordering to the original native Array.sortInPlace. String, Array and Tuple supply different, observable routes into these operations. Successful partition emission also removes the first checked body known to be missing in the M239 allocation report.

The independently reviewed M236.22 baseline is `814d3486794b93f400d74125841ac5630f68ac02`. Its two source-built archives match SHA-256 `8670d506ec5d6b5af9fc6e931d1d689a2f0c529dede1ae0def2e624a3feba85c` with 641 authenticated payloads and 543 classes. Its first-missing report matches `06423b08c7c202e4281a18563241bfb3464ff57940290a9450aef8b7e98f91a1` and contains the same 22 partition rows. Its full clean run passed 694 tests in 696.6741368 seconds under the batch timing override. Use its registered source-build and ordinary/separate caller phases as immediate timing peers. [M236.22 closure](../docs/history/milestone-236-22-checked-iterable-distinct-group-tabulate.md#2026-11-29-closure) · [Complete-target allocation](r4-complete-target-allocation-accounting.md) · [Checked accumulators](r4-checked-iterable-accumulators.md)

## Pinned sources

Use upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`.

| Source within language | SHA-256 |
| --- | --- |
| src/ceylon/language/Iterable.ceylon | `444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd` |
| src/ceylon/language/Sequence.ceylon | `fa24314b136af27f6f336f295f95636acef606d32acacb998438b8a6d780e348` |
| src/ceylon/language/Array.ceylon | `42cbacc8d032d18bc8bb7477ee180acf5afb2e5bbc97e304773d53ec29debaa6` |
| src/ceylon/language/ArraySequence.ceylon | `bd86995868f7a4b0697dee08a5ef9a142a4209b470299a2094a053ea6a474e93` |
| src/ceylon/language/Comparison.ceylon | `45b9f3b7875263e5cfef0ecf7c6f540c00a98d82e80dc1557a6cb1aaa9b4ea12` |
| runtime/ceylon/language/String.java | `95764f1365d389cacf47850f8c0866e4fe52789ba238d64dd32d893792e14740` |
| runtime/ceylon/language/Array.java | `bf0ced46be7dc6c8cc4e03776bbc7293421bb824640ec9d37cd4ebbdbfafe9da` |
| runtime/ceylon/language/Tuple.java | `3da30ffe6f27913c616322765e8adcb29a49631d537b7663b67c62782ae27eb3` |

## Checked and native dispatch

| Entry | Original operation and provider |
| --- | --- |
| Iterable.partition, Iterable.ceylon:1352 | String.java:3284, Array.java:3017 and Tuple.java:1253 call Iterable's companion. String's static entry at 3013–3014 boxes and delegates. |
| Iterable.sort, Iterable.ceylon:908 | String.java:3321 calls Iterable's companion. Its static entry at 2432–2436 returns the canonical Empty for an empty Java String and otherwise boxes and delegates. |
| Array.sort, Array.java:1930–1938 | Returns Empty on the empty branch. On the nonempty branch it invokes the native clone, sorts that clone and returns an ArraySequence. Original clone at 1625 uses copyArray and the private backing storage constructor. |
| Sequence.sort, Sequence.ceylon:150 | The nonempty refinement constructs an Array, calls sortInPlace and returns an ArraySequence. Tuple.java:1479 calls Sequence's companion via its accessor at 1353. |

Reuse the existing checked producer/cursor, named constructor and binary Callable paths. Share the checked operations for Array<Element> allocation, typed mutation and ArraySequence<Element> construction across method writers. Preserve a single source writer per owner. For each native forwarder retain the original receiver, erased slot, generic signature and any attributed bridge. Verify the body-entry edge is nonvirtual for that operation; preserve the genuine virtual calls inside it.

**Partition.** Validate length>0 immediately. The view retains the receiver and checked length, preserves its Absent, and has a nonempty `[Element+]` chunk type even when Element itself admits null. Its size accesses outer.size and computes the quotient plus one if length does not divide the size. Its empty delegates to outer.empty. Each iterator acquires the outer iterator once. Each next pulls the first element before allocating; accept null as a legitimate first element and use `Array.ofSize(length,next)` as in the source. Fill remaining positions by preincrement and real indexed assignment. Return an ArraySequence over the full Array, or over the original `array[...index-1]` prefix via Array.spanTo for a short final chunk. Preserve the authored path on repeated exhaustion and callback or source failure. Never size or materialize the outer stream merely to yield a chunk.

**Sort.** The generic Iterable body constructs Array(this) before its empty check. Its empty branch asserts the actual receiver absence permits the checked Empty result. The public result type is the original union of a nonempty sequence and the constrained empty type. The Sequence refinement has a distinct nonempty result and no empty branch. Implement the checked refinement and the source-derived Sequence companion slot/accessor with the actual Element descriptor; verify covariant return and any inherited bridge across published Sequence, Tuple and Iterable. Existing Sequence implementations and separate callers retain their established slots.

Compile the pinned Array.sortInPlace at Array.java:2423–2473 with its real JDK AbstractList wrapper and Comparator. Preserve unsafeItem, the native setter, size and the direct-reference-array versus boxed toArray paths. The comparator invokes the original binary Callable, maps the genuine larger and smaller cases, and treats the remaining case as equal. Preserve Collections.sort, stable ties and comparator exceptions. Observe mutation directly for sortInPlace and verify the original Array retains its order under Array.sort. Record any supported-storage-specific adaptation against the raw span. Reuse existing copyArray, spanTo, private constructor and backing selection where the final staged bytecode verifies them.

## Allocation report and acceptance

1. Before changing the omission registry, capture the accepted `AllocationInspection.firstMissing` result. M236.22 reports 22 scoped partition rows: one body, fourteen READ edges and seven CALL edges. Resolve the identical checked sites using the actual checker invocation, retaining the nested size/empty/iterator/next lexical owners. Allocate all origin, helper, erased, provider and dispatch receipts appropriate to those obligations. Validate actual staged bodies, JDK classfile targets, published classes and separate execution. A name match, a generated file or a passing direct ArraySequence call cannot discharge partition.
2. Once these receipts exist, replace `IterableLoopsProduct`'s explicit partition missing-body registration with its verified allocation. Confirm partition and its formerly blocked nested edges individually have source-backed statuses appropriate to their implementation. Require the next first-missing example to be backed by an actual selected obligation and its missing provider or lowering. For example, verify the original `Iterable.indexes` result against the staged public Range/Measure factory and class ownership first. The existing internal measure traversal alone cannot supply a public return value. Choose another demonstrably missing obligation if indexes has since gained a complete provider. Render the new bounded first-missing evidence twice from independent relocated source builds, preserving complete inventory rows for every outstanding or uninstrumented site. Record both report deltas and their explanation.
3. Run ordinary and separately compiled Ceylon callers and a typed independent observer. Partition an empty source, a singleton, an exact multiple and a partially filled last chunk; include nullable elements, length one, invalid length, a bounded prefix from an unbounded source and a source that throws. Verify virtual size/empty observations, acquisition and pull timing, independent cursors, stable previously returned chunk contents after source mutation, and element/absence descriptors. Exercise all three native forwarding slots and the public String static route.
4. Sort nullable Array elements, supplementary-character String and genuine nonempty Tuple/Sequence. Test both directions, stable ties with distinguishable objects, empty/no-comparator and lying nonempty receivers, comparator side effects and thrown-exception identity. Check concrete result type/descriptor, Array clone independence and native in-place mutation. Prove the Tuple route reaches the authentic nonempty Sequence body. Reuse the registered strict directory/JAR launches, ABI comparison, two isolated source builds, one frozen validation and matched timing peers.
5. Split only on a demonstrated Sequence/Iterable covariance or companion ABI conflict. Record the concrete receiver, constructor/method ordinal or descriptor, incompatible source/slot and failing independent call. A first result may then cover complete partition, Iterable.sort, native Array.sort/sortInPlace and String routes; it must satisfy the partition receipt/report requirements independently. Keep Sequence.sort and Tuple's native sort unclaimed until the real nonempty body and covariant call execute. Public indexes and flatten/variadic spread remain separate work.
