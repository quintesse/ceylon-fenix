# M159 link the ordering runtime and Comparable

The application compiler accepts the complete reviewed M158 ordering
JAR through `--language-runtime` or the corresponding
`JvmCompileOptions` path. It verifies the size and digest of each
entry, including the three records and both extrema owners. Repacking
the same entries is accepted. Altered, missing, extra and duplicate
entries and Java dependency collisions fail before publication.
[Investigation and validation](../docs/history/milestone-159-linked-comparable-runtime.md)

A source class satisfying exact original `Comparable<Rank>` for its
own checked type implements the JAR's `ceylon.language.Comparable`.
The compiler maps the original checked formal and default slots to
the external JVM names. Source refinements and bound calls use the
established erasure and concrete argument recovery. The formal
`compare(Object)` returns the same runtime's Comparison. Inherited
default calls, virtual source overrides and the already admitted
operator and generic self-bound forms retain their checked behavior.

Import aliases preserve origin identity. An admitted source interface
with the same spelling keeps its own owner and method slots. The
application carries its source classes and uses the JAR's Comparable
and Comparison owners. Independent generated applications sharing one
runtime-defining loader share that interface and its canonical cases.
An isolated runtime loader has its own interface and singleton
instances.

Applications using the three earlier products or embedded mode keep
their established Comparable behavior. In ordering mode existing
smallest and largest calls in M159 execute their application-lowered
original bodies. [M160](160-linked-extrema-and-asserted-ranking.md)
binds eligible calls to the ordering JAR's extrema owners.
