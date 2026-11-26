# R4.1 generic Java types in the trusted JVM frontend

M221 extends the pinned `ceylon.language` JVM source-set frontend
to check the whole original `Contextual.ceylon`,
`serialization/NativeMap.ceylon` and `serialization/NativeDeque.ceylon`
units. The originals remain byte-identical at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`.

The frontend reads the selected public members of
`ThreadLocal<T>`, `HashMap<K,V>`, `ArrayDeque<E>`, `Deque<E>`,
`Collection<E>`, `Set<E>` and `Iterator<E>` from JDK 25 `java.base`.
The three concrete constructors bind to the public zero-argument
signatures. Method selection uses the exact erased JVM signature
of the real declaration. The generic types for arguments, return
values and direct parent types retain owner type-parameter identity.
The semantic model applies those types to the actual receiver,
including the `ArrayDeque<E>` to `Deque<E>` relationship.

`HashMap<K,V>.values().iterator()` returns `Iterator<V>` and
`keySet().iterator()` returns `Iterator<K>`. Their `next()`
calls resolve to the corresponding source type parameters.
`ThreadLocal<T>` returns and accepts `T`. The original deque
reads `Deque.empty` through the public inherited
`Collection.isEmpty()Z` method. The result records both the
receiver owner and actual declaring owner.

Projected type parameters are invariant and use the Ceylon
`Anything` domain for the Java `Object` bound. Java reference
results retain the checker's unchecked-null information so
the original Ceylon null tests remain meaningful. The bounded
platform projection preserves the existing ordinary application
admission and source pin verification. Full generic Java
interop for applications, mixed-library emission, and the
remaining five original units stay open.
