# R3 conversion and executable-closure audit

This audit reconciles the representative R3 capability boundary with
executed application and runtime evidence through M170. The [packaged
witness](../../specs/170-packaged-r3-witness.md) joins four of these
boundaries in one maintained application.

## Checked conversions

The table follows the executable boundaries. Identity means the observer receives the original instance. A type proof refers to the fresh checker model for that compilation.

| Boundary | Carrier and proof | Executed example and limit |
| --- | --- | --- |
| Java text and null | Non-null Ceylon String and its optional form use Java String. A Java return marked unchecked-null needs nullable storage or a positive presence guard before it supplies a non-null value. After a successful guard, reads reuse the saved reference. | Empty, present and null Java results, plus rejection of unchecked use at a non-null boundary. [M6 history](../../docs/history/milestone-06-nullable-text.md) |
| Source class, interface, superclass and Identifiable | Checked ancestry and the applied member signature permit a widened view of the same object. The private Identifiable formal is an Object reference. Refinement dispatch uses the selected root slot and adapts input or result at the checked concrete type. | Source-object identity accepts distinct source classes, subject to Identifiable admission. M127–M131 exercise cross-package and inherited dispatch, covariance, contravariance and separate owner/method variables. Reverse variance and unrelated same-spelled types receive diagnostics. M134 compares actual bridges and their targets in a separately consumed JAR. [M20](../../docs/history/milestone-20-reference-identity.md) · [Variance](../../specs/128-reference-variance.md) · [Classfile and consumer evidence](../../docs/history/milestone-134-source-libraries-and-reference-bridges.md) |
| Erased slots and generic strings | Open variables use Object. Checked substitution permits concrete input/result casts at the adapter. An admitted String actual keeps its Java String through storage and recovery. Logical declaration, owner, parameter position and variance survive erasure. | Nested applications, callbacks and returned references preserve identity. Reverse assignments and unadmitted optional type arguments fail. [M13](../../docs/history/milestone-13-generic-references.md) · [M19](../../docs/history/milestone-19-string-transport.md) · [Owner and method variables](../../specs/129-generic-owner-methods.md) |
| Scalar, optional and numeric protocol views | Integer, Float, Byte and Boolean have JVM long, double, byte and boolean scalar carriers. At admitted reference boundaries numeric values use the selected native box or protocol view. Optional Boolean uses Java Boolean. Checked recovery selects the matching unbox. Byte uses its own eight-bit semantics. | Original numerical operations and identity-sensitive differences between numeric kinds have dedicated cases. Linked Integer boxing calls the runtime's Integer.instance. Native numeric boxes and scalar carriers have separate owners and signatures. The nullable element regressions prove that null remains unboxed and is distinct from exhaustion. [M37](../../docs/history/milestone-37-stream-coalesced.md) · [M30](../../docs/history/milestone-30-practical-numbers.md) · [M31](../../docs/history/milestone-31-numerical-protocols.md) · [M43](../../docs/history/milestone-43-linked-boxed-integer.md) |
| Nullable source reference and default | An exact concrete nongeneric class and its optional form share the JVM reference type. A null test on a saved left operand permits the same reference in the present branch. The absent branch alone evaluates the fallback. | M163 checks both orders of nullable conditional arms, lazy fallback, identity and abrupt completion. Wider reference joins and optional fallback results retain located admission. [M163](../../docs/history/milestone-163-optional-reference-expressions.md) |
| Heterogeneous union, case and assertion | A closed heterogeneous union uses Object. The checked case set determines runtime tests. Numeric cases unbox only in the matching arm, and a concrete source-class case casts the saved reference. Singleton cases use canonical object identity. | M38 handles two distinct runtime cases plus optional null for its admitted domain. M154 checks assertion bindings. M164 handles an exhaustive two-case switch, including Integer and source classes. Missing, duplicated, inexact, or out-of-domain alternatives retain their checked or backend diagnostic. [M38](../../docs/history/milestone-38-heterogeneous-reduce.md) · [M154](../../docs/history/milestone-154-ordered-mixed-assertion-conditions.md) · [M164](../../docs/history/milestone-164-exhaustive-type-case-switches.md) |
| Capture and invocation | Private callable interfaces and typed adapters preserve closed argument/result kinds. A bound receiver or immutable value is captured at evaluation. A mutable Integer captures a shared one-slot long array per binding. Direct top-level defaults and packed Integer tails preserve argument order, identity and cardinality. | M16 covers curried closed calls, M135/M140 demonstrate shared capture across closures and lazy production, and M146 verifies replay and nonempty spreads. A possibly empty spread alone cannot supply Integer+. Other mutable capture types and general retained default/variadic calls remain open. [M16](../../docs/history/milestone-16-generic-callables.md) · [M135](../../docs/history/milestone-135-shared-integer-capture.md) · [M140](../../docs/history/milestone-140-lazy-entry-map-capture-and-cleanup.md) · [M146](../../docs/history/milestone-146-nonempty-spread-and-variadic-batch-exit.md) |
| Stream, reducer and sequence | Iterator.next transports an element or the canonical Finished reference. Null can be data. The proven element/absence types determine recovery. Reduction partials and replacement results can share Object carriers and retain independent logical types. The admitted sequence and tuple representations preserve ordered elements and the distinction between an absent row and a present row containing null. | M32, M38 and M39 distinguish exhaustion, payload and replacement. M99 checks both sequence halves in a fixed tuple binding. M123/M126 show typed nullable rows and projections, M140 exercises original Entry, indexed and map. Wider row signatures, open-element casts and general sequence/Iterable interchange need additional evidence. [M32](../../docs/history/milestone-32-source-streams.md) · [M39](../../docs/history/milestone-39-listed-stream-defaults.md) · [M99](../../docs/history/milestone-99-tuple-let.md) · [M123](../../docs/history/milestone-123-optional-fixed-pair.md) · [M126](../../docs/history/milestone-126-unzip-pairs.md) |
| Runtime-owned reference | For approved products, original Finished and Comparison have runtime-owned base/case references. Linked className widens its eligible non-null reference to Object, boxes Integer through the approved runtime, and can pass null. In linked ordering, the checked self type selects the Comparable slots and the returned extremum casts back to the caller's concrete class. | M151 documents each admitted mode and located rejection for unrelated or nullable inputs. M160 checks physical comparisons, linked result casts, ties, throwing arguments and shadow-owner exclusion. [M151 conversion table](../../specs/151-linked-comparison-classname-and-batch-exit.md) · [M160 conversion table](../../specs/160-linked-extrema-and-asserted-ranking.md) |
| Throwable and resources | Exact OverflowException and AssertionError remain separate JVM types. The original Throwable and Throwable? both use java.lang.Throwable. Positive exists and cause access preserve identity. Checked satisfaction connects source classes to the original, application-owned private protocol slots. A saved receiver and its original primary failure reach cleanup. Suppressed exceptions are attached to the primary by identity. | M166 checks classfile slots, embedded/linked owners and both null and present causes via an observer. A source homonym does not select these declarations. Broad catches/throws, arbitrary native members and stored Throwable state stay outside admission. M167/M168 exercise constructor/obtain failure, success cutoff, cleanup identity and reuse. M169 verifies that a later constructor or obtain failure preserves earlier cleanup. Its observer compares primary and suppressed references and release-before-destroy suppression order. A nonfinal or second Obtainable receives a located diagnostic. [M166](../../docs/history/milestone-166-throwable-transport-and-resource-protocols.md) · [M167](../../docs/history/milestone-167-single-destroyable-resource.md) · [M168](../../docs/history/milestone-168-single-obtainable-resource.md) · [M169](../../docs/history/milestone-169-ordered-resource-lists.md) |
| Nothing and discarded paths | NonReturning ends a typed region with a throw. No runtime bottom value is produced. Earlier operands evaluate once and later operands are skipped. The older Bottom marker remains scoped to uninhabited collection/callback positions. | M161 and M162 execute an abrupt arm, argument, and the complete original nothing getter. The getter is emitted in application output even when AssertionError is runtime-owned. Unsupported bottom storage and unrelated getter shapes are diagnosed. [M161](../../docs/history/milestone-161-nothing-results.md) · [M162](../../docs/history/milestone-162-original-nothing-getter.md) |

These families follow the [IR carrier definitions](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarIr.java)
and executable conversion points in [lowering](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/ScalarLowering.java)
and [emission](../../jvm/src/main/java/org/eclipse/ceylon/fenix/jvm/JavaEmitter.java).
The packaged fixture exercises nullable source-reference selection,
heterogeneous transport, checked Integer and reference recovery, and
Throwable transport to ordered resource cleanup. Its numeric payload
uses a private application box in both modes. The linked runtime
supplies the scalar Integer string conversion.

## Class-level closure

The first executable original application function was M17's source-linked `not`. M40 built the first independent standalone mixed slice. It generated the original Finished base and sentinel, compiled the complete original native Java className implementation, and shipped two projected annotation interfaces with the required compiler metadata owners. A separately compiled Java consumer exercised it. M41 introduced explicit Ceylon application linkage. M42 added the boxed variant, M149 the Comparison product, M157–158 the standalone Comparable and original extrema. Their separate-consumer executions establish progressively larger closed slices. [M40 implementation and consumer](../../docs/history/milestone-40-mixed-language-library.md) · [M41 linkage](../../docs/history/milestone-41-linked-language-library.md) · [M158 product](../../specs/158-standalone-ordering-extrema.md)

The [M17 source-linked application](milestone-17-original-not.md)
executes the original predicate body. [M140](milestone-140-lazy-entry-map-capture-and-cleanup.md)
executes the original Entry, indexed and lazy map path in the application.
[M162](milestone-162-original-nothing-getter.md) executes the full original
`nothing` getter in the application even when the runtime supplies its
AssertionError class. The three original resource interfaces supply
declarations and formal slots. The M170 source classes implement the
executable cleanup methods.

The [measured class inventory](r3-executable-closure.md) records names,
origins, SHA-256 and non-JDK symbolic edges for this witness and the
ordering runtime. The embedded product has 16 class entries, of which
13 are reachable from the generated entry owner. The linked product
has eight application entries and zero overlapping owners with the
25-entry runtime. The linked closure reaches eight runtime owners,
including three metadata references. The packaged witness supplies
execution evidence for the original resource interface bindings and the
native numeric and failure operations it calls. The shipped ordering
algorithms have separate earlier execution evidence.

Each application JAR matches the class names and SHA-256 digests of
its own class directory. Recursive JDK dependency inspection resolves
every reported symbolic edge and reports only `java.base` for the embedded
artifact, linked artifact with its runtime and ordering runtime itself.
The compiler source maps associate the generated protocol interfaces
with their three original units and map the optional default, checked
switch and resource recovery back to the witness. The verified
ordering JAR retains its existing source and omission records.

| M170 launch under java.base | Stdout | Stderr | Exit |
| --- | --- | --- | --- |
| Embedded classes | Exact 24-line oracle | Empty | 0 |
| Embedded executable JAR | Exact 24-line oracle | Empty | 0 |
| Linked classes with ordering classpath | Exact 24-line oracle | Empty | 0 |
| Plain linked JAR with ordering classpath | Exact 24-line oracle | Empty | 0 |
| Linked executable JAR with manifest classpath | Exact 24-line oracle | Empty | 0 |

[Source](../../cli/src/test/resources/programs/r3-resource-exit.ceylon) ·
[Oracle](../../cli/src/test/resources/programs/r3-resource-exit.txt) ·
[Commands and validation](milestone-170-packaged-r3-witness.md)

## R3 exit assessment

| Original obligation | Representative assessment | Remaining boundary |
| --- | --- | --- |
| R3(a) Lazy sequencing and narrowing | Established by M12, M153–154 and M161–164. The packaged trace observes both presence paths, shows one fallback only on the absent path and selects both typed cases. | General reference joins, additional condition-list shapes, and wider results. |
| R3(b) Capture and calls | Established by the M140 mapper's null-element and early-failure trace, and the separate M141–146 defaults and variadic/spread applications. | Other mutable capture kinds, general retained defaults and variadic calls. |
| R3(c) Union, optional, exception, assertion, switch and lifetime | Established across M38, M147–156 and M163–169 for the admitted cases. The packaged witness executes typed body recovery and partial acquisition failure in all five forms. M169 checks suppression identity and rejects nonfinal Obtainables. | General or reified unions and case forms, broader catch/throw and Java resources. Ordering of a later resource expression relative to an earlier obtain remains undecided. |
| R3(d) Tuples, iterables, comprehensions and numeric representations | Established where the listed dependencies are available. M30–M31 cover Integer, Float and Byte. M32 onward supplies iterable/tuple/sequence paths. M34 exercises the one-generator comprehension. | Character, broader collection and comprehension forms, and the general runtime ABI. |
| Useful application, negative admission and conversion records | M140 supplies the requested lazy record program. The conversion table links each admitted family and its negative evidence. M170 adds a maintained packaged control-flow and lifetime application. | Wider unsupported forms stay recorded with their applicable frontend or backend diagnostics. |
| First executable library slice and revised closure manifest | M40 yields the independently built mixed library slice and Java consumer. M41 onward proves explicit linkage and larger verified products. The class inventory records the shipped and symbolic closure for M170. | The full original mixed runtime, general metamodel and serialization remain R4/R5 work. |

The [R3 roadmap](../../specs/language-library-reuse-report.md#r3--expression-sequencing-closures-and-full-control-prerequisites)
and [approved batch](../../specs/jvm-r3-control-and-resources-proposal.md)
are satisfied at the representative application boundary documented
above. The M7 extreme-distance discrepancy remains excluded. Full
original JVM library closure, metamodel and serialization proceed
through R4 and R5.
