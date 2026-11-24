# M157 standalone Comparable runtime

The staged `LanguageLibraryBuilder --boxed-ordering <new-output.jar>`
and Java `LanguageLibraryBuilder.buildWithBoxedOrdering(Path)` add
the checked original Comparable unit to the boxed Comparison product.
The three earlier builder products retain their bytes.
[Investigation and validation](../docs/history/milestone-157-standalone-comparable-runtime.md)

The Java interface `ceylon.language.Comparable` exposes the formal
`Comparison compare(Object)` and four Boolean default methods taking
Object. The original checked Ceylon declaration retains its
contravariant self bound. The Java methods use the existing erased
parameter carrier of this bounded compiler projection.

The source-derived defaults invoke virtual `compare` once with the
original argument and compare its result to the same runtime's
canonical cases by identity. All four methods are Java defaults and
can be overridden. A separately compiled Java caller can use the
product with only `java.base`.

The builder byte-checks the original `Comparable.ceylon` and
`Comparison.ceylon` sources in the same checked bootstrap model.
Before publication it verifies the pinned boxed Comparison payload,
the exact added class inventory and the Comparable method signatures.
The source record names the original Comparable path and digest.
The sorted entry record covers each other JAR entry and the omission
record states which type metadata and documentation references are
outside this projection. An existing output is preserved.

Standalone extrema are added by [M158](158-standalone-ordering-extrema.md). Ceylon application
linkage continues to accept the three earlier reviewed products.
