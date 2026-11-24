# M174 · Boolean cases and reified iterator helpers

Approved on 2026-11-24 against M173 at `86c0e2a`. Adopt a bounded JVM descriptor representation for closed nominal types. Exercise it through original Boolean cases, parse failures and the native iterator helpers. Generic subtype queries stay open for a later local model catalog.

## What the dependency probe established

On 2026-11-24 a scratch compilation used Temurin 25.0.4.1, `--release 25 -proc:none -implicit:none`, empty source and module search paths, the 64 upstream metadata sources and the M172 runtime at SHA-256 `9a8001ee51dfe11572386c25c0a91d0e8269c5ca090402b99d2376f7f3c1d6af`. The reference sources came from the [R4 inventory pin](../docs/history/r4-inventory.md).

| Additional javac inputs | Observed result |
| --- | --- |
| Boolean, true_, false_, AbstractIterator, AbstractArrayIterator, TypeDescriptor and ReifiedType | 205 errors, zero classes |
| Same set with a bounded nominal descriptor substituted | Eight errors, zero classes |
| Same bounded set with scratch ParseException, BaseIterator and the Abstract and Static annotation types | 75 classes emitted |

A separately compiled Java observer ran with `java.base` and the scratch mixed runtime. It observed canonical Boolean cases through parsing and Java serialization, distinct invalid-input and null-input behavior, reverse array iteration at indices 1 and 0, and repeated shared Finished. Both iterator helpers passed their descriptor argument through the base constructor. Independently constructed descriptors with the same owner and arguments compared equal and hashed equally. The observer distinguished same-name classes loaded by different class loaders. Four scratch projections supplied linkage for this experiment. Production still needs to generate and verify those outputs from pinned inputs.

A second compilation reduced the additional metadata inputs to CaseTypes, Class, SatisfiedTypes, ValueType, Object and Transient. It emitted 17 additional classes, and the same observer passed with the M172 JAR. The parse witness executed the native JVM Boolean.parse body. The separate Ceylon parseBooleanInternal body still needs its own execution evidence.

## Implementation and acceptance

1. Produce ParseException(String), the BaseIterator constructor taking the element descriptor, and the two real annotation types from their pinned declarations. Preserve the selected native sources for Boolean, true_, false_, AbstractIterator, AbstractArrayIterator and ReifiedType. Record each source, adaptation, emitted owner, signature, resource and omission.
2. Carry a JVM Class identity and an immutable ordered list of closed arguments. Support construction, arity checking, inspection, structural equality and hashing for admitted applications. Check wrong arity, sibling Boolean case arguments, argument-array mutation and distinct defining class loaders. Reject unsupported descriptor shapes at checking or linkage before publishing output.
3. Link a Ceylon consumer and independently compile a Java observer against the mixed runtime. Exercise Boolean case identity, strings, hashes, both successful parses, invalid text returning ParseException and null raising the original assertion. Verify case identity after Java serialization. Exercise both native iterator helpers, argument forwarding, index order and stable Finished on exhaustion. Inspect class origins, generic and erased ABI, and source records. Keep the M173 and earlier scalar and iterator consumers passing.
4. Reproduce the product with explicit local inputs from an isolated checkout. Verify tamper and missing-input rejection and retain the clean offline validation budget of less than 630 seconds.

## Decision and remaining R4 gates

The selected ABI uses `TypeDescriptor.klass(Class<?>, TypeDescriptor...)` at the native binary name. `getKlass()` exposes defining-class identity and `arguments()` exposes an immutable ordered snapshot. Arity comes from the class's declared Java type parameters. The factory rejects primitive, array, hidden, anonymous, local and nonstatic member owners. The selected native consumers retain their original leading descriptor arguments and `$getType$()` ABI. The descriptor surface covers structural equality and hashing.

JVM class assignability alone gives the same answer for Iterator applied to true and false. A Ceylon subtype query must also account for declaration variance and substituted supertypes. The original TypeDescriptor factory reaches Tuple, and its generic subtype path can reach the metamodel loader. Extension to subtype queries needs a local catalog, null and union semantics, tuple specialization, and an owner/loader mapping.

The collection cycle still needs real Sequential, List, Ranged, Empty, Tuple and Callable owners, default and variadic helpers, and their descriptor and serialization dependencies. R4 also requires complete trusted source selection, descriptor processing, a reconciled target and resource ledger, a clean reproducible mixed product and the separately linked collection and scalar witnesses. The [R4 gate audit](../docs/history/r4-gate-audit.md) defines the exit evidence.
