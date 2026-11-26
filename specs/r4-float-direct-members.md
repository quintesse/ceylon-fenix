# M205 direct Float constructor and members

Publish the checked unnamed Float value constructor and all 29 direct
shared instance members on the verified successor to the Float pair
runtime. Verify their class and declaration identities, checked parameter
and result types, and public JVM descriptors. Keep the original Ceylon
unit intact. Add the seven missing boxed getters and the original binary64
comparison helper on the same runtime Float owner. Preserve the verified
Number and Exponentiable edges, comparison cases, and compiler-private
scalar helpers.

A direct positional Ceylon call or property read can use the new bindings
in an application or in a separately compiled source library. A direct
Float constructor invocation emits the public native constructor. Float
and Integer scalar parameters and results retain their existing carriers.
Preserve receiver and operand evaluation order, abrupt completion and the
identity of a runtime box that already crosses an admitted protocol
boundary. Continue to select the Ceylon Float declaration through aliases
and keep same-spelled source declarations independent. Numeric equals
admits statically numeric arguments through the existing bounded
transport. Named calls, arbitrary Object arguments, callable references
and legacy helper and metadata inventory are part of the later coverage
audit. The authentic predecessor keeps its behavior and its exact bytes.

Restore the pinned boxed compare throw expression using the existing
runtime Ceylon String. Add the selected native Exception constructor and
message bodies for that carrier. Retain the Java String constructor's
existing Throwable initialization and initCause behavior. Preserve the
checked OverflowException inheritance and its existing unboxed String
message bridge used by Float conversion. Record adaptations separately
from imported bodies. General Throwable reification and exception source
construction remain separate.

Check constructor and boxed method descriptors, scalar and boxed
comparison failures, conversion at both signed 64-bit bounds and their
neighbors, edge powers, signed zeros, NaN, and symmetric Float/Integer
equality and hash at the approved M30 strict +/-2^53 boundary. A Java
observer verifies actual exception classes, original messages and cause
behavior. Maintain the existing Float and replay families and check
causal refusal for a tampered successor. Run focused tests and the clean
offline completion suite on frozen inputs. Compare the wrapper and
affected cases to M204 and the matched batch control.
[Approved scope](r4-complete-float-witness-proposal.md#milestones-and-runnable-exits) |
[M30 decisions](030-practical-numbers.md#jvm-compatibility-choices-included-in-this-proposal)
