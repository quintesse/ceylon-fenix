# M218e checked formatter callable arities

Baseline M218d is `c4350a348654a194e161048faec9c40d305d8826`.
A standalone application can store the original `Float.format` or deprecated
`formatFloat` as a callable value with checked arities one through five.
Static import aliases preserve the declaration identity. Inferred immutable
locals retain the range, including copies stored through another immutable
local. A checked fixed-prefix view selects one supported arity. The full
view can accept only Character or only Null for its optional last input.

The local callable interfaces contain separate JVM invocation methods for the
checked arities. Each body reuses the original formatter entry and calls its
verified default helpers in formal order for the omitted suffix. Explicit
caller arguments evaluate once in order, before any defaults. A supplied
fifth `null` or Character reaches the original formatter as written. Fixed
views forward to the selected overload. An ordinary source function with
existing executable trailing scalar defaults uses the same closure mechanism
and its own definition's helpers.

The fixture preserves the 299-line predecessor prefix under both verified
launchers. It validates the original native signatures, arity and default
ownership, the formatter text, supplied argument order and abrupt cutoff,
and separate ordinary targets with the same callable range.

The prior fixed and Binary.set-specific callable behavior stays in force.
Out-of-range arities and named indirect invocation remain language-checker
errors. Exported ranged callable ABI, arbitrary callable variance and
polymorphic or sequenced callable transport remain outside this checkpoint.
