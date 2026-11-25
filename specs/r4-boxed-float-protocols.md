# M199 boxed Float protocol dispatch

The verified successor to the M198 runtime lets separately compiled Ceylon
and Java callers use the same `ceylon.language.Float` box as
`Number<Float>` and `Exponentiable<Float,Float>`. The Float owner supplies
its original JVM instance implementations. The Ceylon-facing declaration
and its source bytes are preserved. [Approved scope](r4-float-witness-next-batch.md#m199--dispatch-boxed-float-through-the-published-protocols) ·
[Measured ABI](../docs/history/milestone-199-boxed-float-protocols.md)

## Native selection

Retain the current scalar helpers, boxed constructor, factory, reification,
numeric adapter, equality and hash. Add the two applied interfaces to this
owner. Select the following instance methods from the pinned native source
with their original annotations, parameter names and bodies.

| Protocol group | Native methods |
| --- | --- |
| Additive and Numeric | `plus(Float)`, `minus(Float)`, `getNegated()`, `times(Float)`, `divided(Float)` |
| Number | `getMagnitude()`, `getSign()`, `getPositive()`, `getNegative()`, `getFractionalPart()`, `getWholePart()`, `timesInteger(long)`, `plusInteger(long)`, `powerOfInteger(long)`, `compare(Float)` |
| Comparable ordering | `largerThan(Float)`, `smallerThan(Float)`, `notLargerThan(Float)`, `notSmallerThan(Float)` |
| Exponentiable | `power(Float)` |

Also retain the three original native companion accessors for Number,
Invertible and Comparable. Their existing Util dependency is available.
The single measured body adaptation passes the Java string literal to
the current Ceylon Exception constructor in the NaN branch of
`compare(Float)`. Preserve the exception class and message.
Javac supplies the 17 erased bridges. Verify the selected owners,
descriptors and native source fingerprints in the product's binding,
entry and provenance records. Update the Float omissions to identify
the remaining groups.

## Ceylon and Java boundary

Use the verified Float projection for the exact Number and Exponentiable
applications. Preserve the two occurrences of the runtime Float class in
Exponentiable's generic signature. An ordinary scalar Float parameter or
result continues to use `double`. On a real interface call, box a primitive
Float exponent with the existing factory, pass the original box when
the receiver is already a protocol reference, and unbox an erased Float
result when returning a scalar. Preserve the existing M198 source-class
implementations and exact type-argument checks.

Use two Ceylon source-library JARs and a separately compiled Java observer.
Create a Float payload in the producer, pass that one reference through
both protocol views to the consumer, and exercise sign, fractionalPart and
power there. The existing producer's `Singleton<Float>` already supplies
a reusable payload. A producer returning `Number<Float>` can also expose
the single boxing boundary directly. Verify selected calls in the Ceylon
consumer bytecode. Java must invoke the same box via the interface and
observe its runtime origin, descriptor, typed implementation and synthetic
erased `power(Object):Object` bridge.

Cover signed-zero bits, NaN and infinity. A nonzero pure fraction returns
the receiver from the native fractionalPart method. The native compare
throws for NaN and each of its four ordering predicates returns false.
The existing singleton identity/exhaustion checks, standalone scalar callers,
and mixed Float/Integer equality and hash remain regression coverage.
An incompatible runtime or modified binding/owner must fail before
replacing accepted output.

## Boundaries and completion

The remaining native Array aggregations, extrema, parsing and formatting,
extra Java overloads and metadata outside the selected projection stay in
the omission ledger. M200 and M201 address traversal and aggregate Ceylon
bodies. Keep compiler execution independent of the legacy checkout and
record the selected source bytes and adaptation against the pinned revision.
Extend the existing Float transport CLI case and reuse its build and
separate artifact preparation where practical.

Run affected checks during edits and the single clean offline validation
on frozen inputs. Compare the wrapper and changed case to M198
(533.3498381 seconds, 688 tests) and the batch's M197 baseline
(524.359 seconds, 688 tests). Record runtime growth analysis, packaged
execution, payload reconciliation and independent review.
[Development feedback](../docs/usage/development-feedback.md)
