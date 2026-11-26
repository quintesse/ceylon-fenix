# R4 M216 native Float sum and product

Publish the original JVM implementations of Float.sum and Float.product
on the verified Float owner. Retain their primitive float and double Array
loops, indexed List path and ordinary Iterator path. Link closed Ceylon
Float Array, List and Iterable arguments through their existing verified
carriers and preserve one evaluation of each argument.

Exercise the exact JVM descriptors and primitive operations. Verify
binary32 and binary64 precision, empty identities, signed zero, encounter
order, exception identity, one List size read and ascending indexes,
and one cursor acquisition and canonical exhaustion. Use a typed Java
observer for Ceylon Float storage and a test-only erased MethodHandle for
Java Float storage. Type-check a negative Java carrier call. Check the
reference-backed Array fallthrough in bytecode. The bounded Array
projection admits no reference-backed Float elements.

Preserve the M201 checked-body product and the M206 stream extrema.
Reconcile unchanged runtime entries, check artifact admission and both
loader routes, and run focused, matched and fresh offline verification.
