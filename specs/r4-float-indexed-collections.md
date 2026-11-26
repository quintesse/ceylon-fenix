# R4 M213 Float indexed collections

Link the original checked `Iterable.getFromFirst` default and the actual
formal override on `List`. A plain iterable pulls each element in order
through its own iterator, including on a negative index. It returns a
matching nullable element immediately and propagates an abrupt pull.
A source Float list implements both runtime interfaces and uses its
concrete indexed slot through both. Widening to Iterable retains that
object. Preserve the selected Float and nullable result representations
across independently compiled Ceylon sources.

Link the original List rest through the existing companion, with the
checked size evaluation order, captured bounds, live reads, fresh cursors
and canonical Empty and Finished. Allow the rest's covariant List
return at the JVM boundary while retaining its erased descriptor.
Preserve the existing independent interface contracts for earlier
products and preserve their String, Empty and Singleton controls.
Array publication and native Float aggregate bindings follow separately.

Verify the checked source identities, staged descriptors, actual loader
ownership, distinct dispatch and cursor effects, range and miss behavior,
predecessor and tamper refusals. Apply the fresh clean run and matched
runtime growth review.
