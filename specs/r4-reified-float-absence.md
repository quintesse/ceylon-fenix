# M218f constrained reified Float absence

Baseline M218e is `72a4a557032bea833afb6c9f6c7b94a160f90ce9`.
This application slice admits a checked top-level function with one type
parameter `A` satisfying `Null`, one required `Iterable<Float,A>` or
`Float|A` input, and result `Float|A`. The JVM function receives the actual
checked `Absent` descriptor before its input. It forwards the same descriptor
when a checked call applies the same enclosing type parameter. Closed calls
supply the canonical Null or Nothing descriptor. Type arguments can be
inferred or explicit. The actual runtime Float box carries the generic
result. The calling boundary exposes Float or Float? as checked.

An inferred immutable application local initialized by the checked
polymorphic `Float.min` or `Float.max` member can be directly applied at each
checked Null, Nothing or enclosing Absent use. Explicit monomorphic callable
values retain their earlier path. The local polymorphic reference is scoped
to direct use and has no exported or escaping callable ABI.

The checked `Nothing` assertion occurs at the native extrema call even if
its value is discarded. A valid `Null` application of the same stream can
return null. The native traversal retains original carrier identity, pulls
and exception behavior. The application must satisfy the existing public
Float stream projection rules. The separately compiled source-library
function ABI and arbitrary reification stay outside this slice.

The reconciled complete-owner runtime drops the obsolete Float-specific
source-linkage omission. Only the omissions ledger and its entry inventory
change. Exact earlier runtime artifacts remain admitted by their historical
pins. The final M218 audit reconciles the 38 checked declarations and all
Float-specific executable forms, plus the outstanding independent language
controls. The packaged case preserves the 333-line prefix.
