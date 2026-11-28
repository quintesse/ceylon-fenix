# M236.13 — Checked Iterable cardinality, native enumerations and String tokens

## Outcome and baseline

A checked Ceylon caller measures a stream through the public `Iterable` interface, enumerates constant and lazy listed expressions through the original JVM helpers, and tokenizes a String with a captured Character predicate. An independently compiled consumer uses the same registered artifact and checks callback order, short-circuiting, nullable elements and the actual token contents.

The independently reviewed baseline is M239.1 commit `07b300e2e34da96423133facb39245493356d322`. Its round-two 1,167-input manifest SHA-256 is `9638057d6f0dae68d5bbd7ee488a68b02fd7867a6110a68d865748800b2f9580`. Both source builds reproduced the approved 861,855-byte registered archive, SHA-256 `16fcbcf20a0922efcd137dc40cbbe06c608d4c0595e34428c6d06d838ca56563`, with 572 indexed payloads and 486 classes. The 69,825-byte index SHA-256 is `e1e1770a24bb76b2660d3832e424bfffa61ec4852a63af01e9c127c837234238`. The clean suite passed 694 tests in 642.3639008 seconds under the batch override. Its registered and selected CLI cases took 84.373 and 26.371 seconds. Matched source and execution phases changed −0.0981708 seconds. [M239.1 closure](../docs/history/milestone-239-1-registered-mixed-source-allocation.md#2026-11-28-closure) · [M236.12 checked loops](r4-checked-iterable-loops-and-reference-wrappers.md)

## Four public defaults

Use pinned revision `060c4faecbcf0f334565832354683b4bb1d31e2c`. The verified inputs include `Iterable.ceylon` (`444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`) and `impl/bases.ceylon` (`48b7c07da3e9c706d9973374fcd4c29174de15b806d5c1f6e27c1402f86f360d`). Extend the checked graph/allocator and the existing loop/body lowering with the actual declaration, refinement, callback, arithmetic and return sites. Publish four default JVM slots on the existing Iterable owner while preserving its single abstract iterator method.

| Checked body in Iterable.ceylon | JVM method | Required observation through the public interface |
| --- | --- | --- |
| empty, line 191 | `getEmpty()Z` | Obtain one cursor and pull once. A null first element is a present element. |
| size, line 197 | `getSize()J` | Call virtual `count(Callable)` with the checked always-true predicate. Test an independent receiver overriding count to observe the call, its predicate on null and its result. |
| longerThan, line 203 | `longerThan(J)Z` | Negative lengths return true before requesting a cursor. A nonnegative threshold uses post-increment and stops at the first excess element. |
| shorterThan, line 220 | `shorterThan(J)Z` | Nonpositive lengths return false before requesting a cursor. For positive lengths, pre-increment stops at the threshold or returns true on exhaustion. |

The reviewed public Iterable has the M236.12 count slot and lacks these four methods. The selected BaseIterable already publishes all four through `PrimitiveIterableRuntimeProduct`, including a hand-written counting loop for size. Make the BaseIterable path execute the genuine inherited bodies or forward to their checked implementations, preserving overrides and the existing class slots. Verify virtual count through a BaseIterable subclass as well as a plain Iterable. The current List has a shorterThan default and an abstract size, Collection refines empty and size, and Sequential redeclares size. Some concrete producers, including Singleton, implement List-derived and Iterable interfaces through separate Java parents. Resolve any competing slots using the real checked refinement and current owner, preserving optimized Array/String/List/Collection paths and previous public/protected signatures. Avoid duplicate copies of the default bodies.

`CheckedStreamBody.lowerDefault` currently expects a checked `Tree.MethodDefinition` with a block and one required functional parameter. Factor a declaration context carrying the original receiver, parameters bound by model identity, result kind and source positions. Retain the existing callable-parameter entry and accept a checked attribute specifier or method block in that context. The threshold methods bind the checked Integer parameter and reuse the existing local, loop, conditional and return lowering. Use the existing scalar IR comparison operators and the local-update pattern in `ScalarLowering.updateExpr` to preserve the separately observable old and new values of the count. The current stream increment is statement-only. Normalize expression effects with `ExpressionRegions.function` before the standalone `JavaEmitter.emitCheckedDefault` writes the function body.

For `empty`, lower the positive expression `iterator().next() is Finished` from its checked operand and target, evaluating the call chain once. The existing stream binding handles a negated `Tree.IsCondition`; the existing `FinishedTest` emits singleton identity. Preserve the positive type test on the public receiver. For `size`, lower the checked noncapturing unary `Tree.FunctionArgument` to a public Ceylon Callable with a boxed Boolean result and dispatch to the receiver's resolved `count` member. The application closure path currently stores closure bodies in a separate binding table. Reuse its callable ABI and emit the bounded callback alongside its standalone checked body, retaining the inferred parameter and result evidence. Independently observe the supplied predicate accepting null, returning true, and the override's own count result reaching the caller.

## Native source closure and Java carriers

Retain the following complete native algorithms from `language/runtime/org/eclipse/ceylon/compiler/java/language/`. Allocate each owner and its nested classes once in the combined source build. Record raw hashes, any transformed header and its digest, and the emitted class hashes separately.

| Native input | Pinned raw SHA-256 | Role |
| --- | --- | --- |
| ConstantIterable.java | `571ec7bddfa2047463f63e982fbb1916e63c7834a61c40bbf56ce56944a8612b` | Literal elements plus an optional tail, real cursor and cardinality refinements. Tail cardinality calls the four public Iterable slots. |
| LazyIterable.java | `81436464d818c0e5f3ca7771209ace1b310d6d3d36a346b0a2b9be309ffb01d6` | Listed expressions evaluated per pull, optional final spread, nested lazy-cursor flattening and its original cardinality fast paths. |
| StringTokens.java | `d007c184fd97a2a5c9fff1f90317098be2ba9dc8d3e10cf92983287d44f777cf` | Native token iterator used by the pinned Java String.split implementation. |

The source `BaseIterable<Element,Absent>` constrains Absent to Null. The selected Java BaseIterable enforces `Absent extends ceylon.language.Null`, and `SerializationHelpersRuntimeProduct.verify` checks that exact reflective generic bound. The upstream ConstantIterable and LazyIterable leave Absent unbounded. Native StringTokens extends `BaseIterable<String,java.lang.Object>` and actually passes `Null.$TypeDescriptor$` to its constructor. Preserve the existing BaseIterable bound and original constructor ABI. Use narrowly attributed Java signature adaptations on the imported helpers: constrain their Absent parameter to the existing Java upper bound and use the actual Null carrier on StringTokens. Keep the checked Ceylon types and the original reified arguments, including Nothing for a provably nonempty literal. Classify these files as adapted while the raw headers differ.

An existing external Java signature can encode nonempty absence as `java.lang.Void`, which cannot satisfy the BaseIterable Java bound. Use the existing exact checked/private-to-published conversion where suitable. If the new producer needs a Java generic view conversion, perform it once via the erased public Iterable boundary only after checking the receiver, element and exact Null/Nothing evidence. Require a separate consumer with an exact nonempty signature and another with nullable absence, check actual elements and descriptor identity, and preserve the empty-reducer assertions from M236.12. A wildcard-only observer cannot prove this crossing. Verify the native adaptations in an independent source-only javac run, compare public slots and generated bytecode, and retain ordinary calls against prior admitted products.

Use the same erased public boundary for checked `Iterable<E,Nothing>` to
`Iterable<E,Null>` transport of an established registered carrier. Require
exact element identity on both sides and retain the callee's checked
signature and the value's original reified descriptor.

## Emitting genuine enumerations

Use the normal `Tree.SequenceEnumeration` and checked sequenced arguments. The current `ScalarLowering.enumeration/listed` and producer-frame machinery already retain checked expression bindings and captures. Reuse them. For the registered source-backed path produce an actual ConstantIterable for admitted pure literal arguments and an actual LazyIterable subclass overriding `$evaluate$(int)` for the admitted deferred expressions. Include one final spread and preserve its evaluation point. Record source positions, reified Element/Absent and the private generated owner against the stable checked site. Ordinary private producers, unrelated comprehensions and existing retained profiles continue to work through their existing paths.

Propagate checked public carrier demand from a bound operation or a
genuine selected result through immutable locals, checked actual-to-formal
bindings and the result's checked return arms. Preserve each initializer's
original placement and read the bound value even through an alias chain.
An explicit local type can also describe an existing private producer and
is insufficient by itself to choose the native path. Pure ordinary helper
results likewise follow their checked consumers. The published separate
library result and intrinsically native spread or split retain the public
carrier. The spread producer retains the literal prefix and the tail's
element and absence evidence. A public receiver used with a private-only
operation requires a checked public binding for that operation. Diagnose
the unsupported call at its source when that binding is absent.

Use the source decisions in upstream `Strategy.useConstantIterable` and `AbstractTransformer.makeConstantIterable/makeLazyIterable`, implemented with the project's backend. Establish safety for the tail expression as well as the listed elements before choosing eager construction. The bounded forms include constant Integer/Character elements, a captured scalar call with observable side effects and a final spread of an already bound, correctly typed iterable. Match the original capture, argument order and boxing. For the small lazy case a switch on the expression index is sufficient. Both upstream code-generation branches shown in makeLazyIterable construct LazyIterable subclasses. `LazyInvokingIterable`, its MethodHandle-based extension contract, and the separate `AbstractIterable` helper can be admitted later with a real caller. They are independent of these executions.

Observe ordering without exhausting the receiver accidentally. A lazy non-spread literal with known count can answer size without evaluating its listed expressions. Pulling one element evaluates exactly its expression. A second iterator evaluates the expressions afresh, and exception timing follows the pull. Test a lazy spread that forces base cardinality and nested flattening, as well as an empty tail and repeated canonical Finished. Use a real Java-side constant helper with a nonempty listed prefix and a tail whose public cardinality methods count calls. Check that the native delegation passes the adjusted threshold. Preserve finite/infinite short-circuit behavior using a bounded-pull test receiver.

Ordinary `for` on an established registered scalar producer uses the
public cursor, canonical Finished and the existing native box read.
Verify this on a bound spread, an already demanded Integer producer
and actual String split tokens. Preserve private-carrier traversal.

## Native String.split

Add the checked fully supplied `String.split(splitting,discardSeparators,groupSeparators,limit)` slot and the original boxed and static Java paths from `language/runtime/ceylon/language/String.java` (SHA-256 `95764f1365d389cacf47850f8c0866e4fe52789ba238d64dd32d893792e14740`, lines 1872–1912). Verify against `String.ceylon` (`4c695cf6a306b228a6bbebe6d29e2bf7eade61f80278aad6ecb2fa7eafa44208`). An empty input or nonpositive non-null limit returns a real Singleton of the original string. Otherwise the native body passes the negated discard flag and actual Boolean callable to the native StringTokens constructor. Retain `String.instance`, Character boxing, Boolean.booleanValue, Integer.getPositive/longValue, code-point-aware stepping and the original iterator state. Validate the nonempty public result from the checked call separately from the native helper's own constructor descriptor.

The distinct source `language/src/ceylon/language/StringTokens.ceylon` (`13b3d3661a13a963aff2f00b4431dee2446843edb7b42103b885ed3652506643`) contains a native JVM Ceylon body with Java interop and a different implementation owner. Account for its own deferred body. Executing the Java helper at the native String call site earns native-source credit only. Default/omitted String.split arguments add the pinned overloads and the WHITESPACE AbstractCallable/Character.whitespace path. Fully supplied ordinary and separate Ceylon calls form this checkpoint's required surface. Keep later default-argument obligations visible.

Fully supplied calls support positional and specified named arguments.
Evaluate the receiver once, then the arguments in written order, and
invoke the native slot with its verified formal parameter order.
An exact Boolean(Character) separator can be inline or a local immutable
binding to a captured callback. Lower its initialized value to the same
public callable ABI and read the bound reference at the call.

Use a captured Character separator predicate over supplementary Unicode input. Exercise keep/discard, grouped and consecutive separators, boundary empty tokens, null/positive/nonpositive limits, and early termination. Compare token strings and the exact callback/pull behavior with the pinned native code. Obtain independent iterators. Exercise the boxed instance path and static String carrier path. Verify the genuine Singleton and StringTokens results and their reification, including the strict relocated consumer reading public Iterable cardinality.

## Production integration, validation and parallel work

Drive the four new method allocations, shared refinements, native-source admissions, generated producer owners and call-site selection with the verified 223-unit checked graph and the existing native inventory. Let that plan select sources for javac and supply the published bindings used by a separate compiler invocation. Verify classfile targets for virtual count, ConstantIterable tail calls, LazyIterable.$evaluate$ and String.split constructing StringTokens. Require competing owners, unresolved slots and wrong reified absence to fail at the appropriate production boundary. Preserve all unaffected caller slots and distinguish raw source ownership from executed defaults. This extends the existing graph-driven production path beyond the original 17 numeric/ordering units.

Use focused cases during edits in this order: four public slots and refinement dispatch, native constant tail calls and lazy evaluation, then fully supplied String.split. Keep them in one tranche with one frozen completion run. Build the standard combined source product twice, verify every indexed payload and run strict isolated JAR and directory consumers. Use the development guide's timing and runtime-growth review with the corresponding accepted peers.

Split only on concrete evidence that the verified Null/Nothing crossing fails for an independently compiled exact nonempty consumer, or the admitted producer ABI cannot preserve lazy capture, evaluation order and restart behavior. Record the failing call, signature or observable evaluation trace. The independently reviewable first result then requires all four checked public defaults executing on a genuine separate receiver and the BaseIterable subclass. Credit native ConstantIterable only if its real caller links across the proven carrier. Keep remaining enumeration and tokenization obligations open until the actual callers execute.

The declaration work may prepare authenticated OpenType/ValueDeclaration facts, original wrapper spans and independent fixtures concurrently with this source/ABI investigation. Coordinate shared Iterable, Metamodel, TypeDescriptor, String and allocator changes during integration. M239 still requires full source selection, mixed linkage and removal of temporary omissions. Full metamodel and graph serialization *behavior* remain R5 obligations. [R4 exit contract](language-library-reuse-report.md#r4--native-jvm-semantic-inputs-and-first-complete-mixed-library-build)
