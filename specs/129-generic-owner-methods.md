# M129 method type parameters on generic source owners

The user approved [milestone C](r2-closure-roadmap.md#c-method-type-parameters-on-ordinary-generic-owners)
on 2026-11-22 as the third increment of the first R2 batch. The baseline
is closed M128 at `14a2c36d2a3bb5c3b56f85c25bd7ba2eb5c6a792`.

An ordinary generic source owner may declare a shared method with one invariant,
implicitly bounded method type parameter and one required parameter list. The
method returns its declared method parameter. Its inputs may use that parameter,
the owner's parameters and admitted source references. Method applications
require a closed source reference actual. Both explicit and inferred method
actuals use the checked applied signature.

Owner and method variables retain independent declaration identity through
inheritance, substitution and calls. An alpha-renamed actual must match the
applied inherited signature. An actual on a nongeneric class that fixes the
generic owner arguments belongs to the same dispatch family. The JVM uses one
erased slot and body per declaration. M127 input recovery handles a fixed owner
reference in the actual. Explicit, closed method application in an inherited
default and already admitted retained member values use the same virtual slot.
Creating a retained value evaluates and captures the receiver once.

Existing generic methods on nongeneric owners and verified library projections
keep their established signatures and actuals. Open method type forwarding,
polymorphic values, constraints and new callable-input forms remain outside
this increment.

## Acceptance

- Across packages, invoke `Pick<T>.use<U>(T item,U next)` on an alpha-renamed
  `Chooser` and a fixed implementation of `Pick<Named>`. Exercise direct,
  interface and inherited-default calls, explicit and inferred actuals and a
  retained method with a marked receiver. Check that the result preserves the
  second argument's identity.
- Compare the shared erased descriptor, independent owner and method kinds,
  fixed input cast, actual bodies and default forwarding in emitted output.
  Confirm source-map locations for the actual and default bodies.
- Report located semantic rejection for a wrong alpha-renamed signature.
  Report located backend rejection for unused scalar method applications,
  symbolic forwarding and a constrained method. Rejection publishes no output.
- Complete the fresh offline suite within 600 seconds and obtain independent
  review. After this batch, reassess the remaining R2 gates.
