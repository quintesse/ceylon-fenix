# M149 standalone Comparison runtime

The staged `LanguageLibraryBuilder --boxed-comparison <new-output.jar>`
and `LanguageLibraryBuilder.buildWithBoxedComparison(Path)` extend the
boxed Integer slice with the unchanged checked original
`ceylon.language::Comparison` unit. The existing minimal and boxed
Integer commands retain their outputs.
[Investigation and validation](../docs/history/milestone-149-standalone-comparison-runtime.md)

The product exports a sealed abstract `ceylon.language.Comparison`
with `getString()` returning Java String and `getReversed()`
returning Comparison. Its only permitted subclasses are the final
`ceylon.language.equal_`, `ceylon.language.smaller_` and
`ceylon.language.larger_`. Each exposes `get_()` returning its
concrete singleton type. There are no public constructors. Each
case's private holder initializes that instance once per defining
class loader.

The constructor arguments, label state, getters and reversal
bodies come from the verified Ceylon declarations and the
ordinary typed enum lowering. The standalone emitter assigns
Java owner and member names to that lowered code. A separate
Java consumer can use the product with only `java.base`.

The existing source record includes the original
`Comparison.ceylon` path and SHA-256. The additional entry record
lists every other JAR entry in path order with its size and SHA-256.
It includes the private `equal_$$holder`, `smaller_$$holder` and
`larger_$$holder` classes and the omission record.
The omission record explains the absent metamodel, documentation
dependencies and Java carriers. Missing or altered pinned build
inputs are rejected before publication. An existing destination
is preserved.

Ceylon application consumption of this new product is deferred to
M150. The Java projection provides this bounded ABI for the original
Comparison cases.
