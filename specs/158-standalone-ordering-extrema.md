# M158 standalone ordering extrema

The staged `LanguageLibraryBuilder --boxed-ordering <new-output.jar>`
and Java `buildWithBoxedOrdering(Path)` extend the M157 standalone
ordering product with the complete checked original `smallest.ceylon`
and `largest.ceylon` bodies.
[Investigation and validation](../docs/history/milestone-158-standalone-ordering-extrema.md)

Java callers use `ceylon.language.smallest_.smallest(x, y)` and
`ceylon.language.largest_.largest(x, y)`. Both methods declare
`<Element extends ceylon.language.Comparable> Element` with two
Element parameters. Their JVM descriptor uses that same runtime's
Comparable for both arguments and the result.

Each method calls virtual `x.equals(x)` exactly once. A nonreflexive
`x` returns the identical `y` and skips ordering. Otherwise the method
calls `y.smallerThan(x)` or `y.largerThan(x)` exactly once. The
original defaults each invoke virtual `compare` once and use the
runtime's canonical Comparison cases. A Java override can supply its
own result. A strict winning comparison returns `y`; a loss or tie
returns the identical `x`. Abrupt completion preserves the original
failure and skips the later operations.

The builder verifies the original source bytes and declarations,
checks the exact payload and Java signatures, and records both
source digests and the additional owners. A fresh Java consumer
needs only the ordering product and `java.base`. The three earlier
builder products retain their bytes. [M159](159-linked-comparable-runtime.md)
adds application linkage for this artifact.
