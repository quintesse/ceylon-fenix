# M160 linked extrema and asserted ranking

An application using the verified ordering JAR calls its original
`smallest_.smallest` and `largest_.largest` methods for admitted
original extrema calls on an exact concrete source Comparable self
type. Genuine aliases and already admitted closed function values
use the same binding. The checked source witness implements the
runtime's Comparable interface. The compiler preserves the ordinary
argument evaluation order, converts the operands to the verified
erased JVM signature and recovers the checked concrete result.
[Investigation and validation](../docs/history/milestone-160-linked-extrema-and-asserted-ranking.md)

The runtime call preserves the original equality, virtual default and
override semantics and returns the selected operand itself. A
nonreflexive left operand skips comparison. A loss or tie preserves
the original left operand. A failure cuts off later operations and
preserves the thrown instance. Other existing runtime modes and any
previously admitted use without a matching runtime carrier keep their
application lowering. Source homonyms use their checked declarations.

| Checked value or operation | JVM carrier and conversion | Owner |
|---|---|---|
| Positive text presence binding | One saved Java String reference, exposed after the null check | Application |
| Integer case of Integer\|String | One saved union carrier, checked then unboxed to long | Application |
| Exact Rank operands | The source reference implements Comparable and is viewed through the same interface for the call | Application Rank and runtime Comparable |
| Extremum result of checked type Rank | The returned Comparable reference is cast to the original concrete class | Runtime method and application result cast |
| Comparison result | Original sealed base and canonical cases | Ordering runtime |
| Assertion failure | Original Ceylon AssertionError | Ordering runtime or the existing embedded owner |

The asserted ranking program prints the named winners and the
left-hand winners on ties. Invalid presence, type and positivity
conditions stop later conditions or rank operations. Catchless
cleanup runs before the outer AssertionError handler. The program
also checks a nonreflexive left operand and a failing first argument.

The linked class directory, plain JAR with explicit runtime
classpath and manifest-linked JAR produce the same output with only
`java.base`. Source mappings identify the checked call sites and
cleanup. The linked application carries its own source declarations
and no copies of the runtime owners. The verified runtime inventory
and the four builder products retain their bytes.
