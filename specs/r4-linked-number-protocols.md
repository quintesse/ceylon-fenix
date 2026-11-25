# M198 linked Number and Exponentiable

The successor to the M197 Byte Singleton runtime publishes the original
`Multiplicable`, `Numeric`, `Number` and `Exponentiable` protocols. A Ceylon
class compiled separately from the runtime can inherit the Number defaults
and implement power with a different numeric exponent type. A Java caller
can use the same instances and inherited methods through their published
interfaces. [Approved batch](r4-float-witness-next-batch.md#m198--link-the-original-numeric-protocol-hierarchy) ·
[ABI investigation](../docs/history/milestone-198-linked-number-protocols.md)

## Runtime contract

Select the four byte-pinned declarations from the checked language module.
Use their original self parameters, bounds, applied parent edges, member
types and refinement identities. Keep all four Ceylon sources byte-for-byte.
Use the existing runtime Summable, Invertible, Comparable, Comparison and
Comparison singleton owners. The following table describes the JVM
projection. `S` denotes the self argument and `E` the exponent argument.

| Published interface | Applied parents | Direct slots |
| --- | --- | --- |
| `Multiplicable<S>` | — | `times(S): S` |
| `Numeric<S>` | `Invertible<S>`, `Multiplicable<S>` | `divided(S): S` |
| `Number<S>` | `Numeric<S>`, `Comparable<S>` | Seven formals and the three defaults below |
| `Exponentiable<S,E>` | `Numeric<S>` | `power(E): S` |

Each self parameter has its original recursive bound, including both
arguments in `S satisfies Exponentiable<S,E>`. The distinct bound on
`E` is `Numeric<E>`. Java type variables use the established first bound
`java.lang.Object` followed by the applied interface bound, giving the
generic argument and result slots Object erasure. Boolean and Integer
in Number's concrete member types map to JVM `Z` and `J`.

| Number member | Erased JVM descriptor | Implementation |
| --- | --- | --- |
| `getPositive`, `getNegative` | `()Z` | Formal |
| `getFractionalPart`, `getWholePart` | `()Ljava/lang/Object;` | Formal |
| `timesInteger`, `plusInteger`, `powerOfInteger` | `(J)Ljava/lang/Object;` | Formal |
| `getMagnitude` | `()Ljava/lang/Object;` | Checked default |
| `getSign` | `()J` | Checked default |
| `compare` | `(Ljava/lang/Object;)Lceylon/language/Comparison;` | Checked default refining Comparable.compare |

Use the existing lowerer for the original Number bodies and bind the
resulting branches, self reference, single `diff` initializer and dispatch
to the published owners. The interface default forwards to the generated
`Number$impl<S>` companion through `$ceylon$language$Number$impl()`,
following Comparable and Invertible. Number.compare occupies the existing
Comparable slot. Both its direct callers and the inherited ordering methods
must reach the same virtual implementation and canonical Comparison cases.
The four protocols, companion, bindings, source provenance, entry fingerprints
and updated omissions belong to the verified runtime.

## Separate compilation and execution

- Compile an exact source-library self implementation satisfying both
  `Number<Step>` and `Exponentiable<Step,Count>`. A second source class
  implements `Numeric<Count>`. Reuse one implementation of each shared
  ancestor slot. Preserve the two applied parents and their full type
  arguments in the source-library artifact and signatures. Restrict any
  new multiple-parent admission to the verified protocol combination.
- Exercise the real Number magnitude, sign and compare defaults through
  Ceylon methods taking an applied protocol and through a separately
  compiled Java observer. Cover negative, positive and zero sign, identity
  on the magnitude self branch, and subtraction/ordering dispatch. Show
  by trace or disassembly that compare obtains the difference once. Call
  power through `Exponentiable<Step,Count>`. Inspect the erased interface
  invocation and the generated bridge that casts its argument to Count and
  forwards to the typed implementation. A nontrivial distinct exponent
  distinguishes the two type parameters.
- Reject an incorrect self, an invalid exponent type or argument, and a
  substituted published descriptor before publishing output. Retain the
  exact generic and erased signatures in bytecode checks. Reuse the
  existing verified-runtime substitution and output-preservation checks.
- Retain Byte and Character dispatch and independently executable standalone
  source Numeric/Number defaults. Extend existing behavior families and reuse
  the runtime build and observer setup. Confirm the runtime and witnesses
  operate with explicit inputs and `java.base`.

## Handoff and validation

`VerifiedNumericUnit` already checks the parents, self bounds and
Number.compare refinement. Its Exponentiable branch currently checks the
member identity and bounds. Validate the checked power argument, result and
formal status when selecting that slot. `ScalarLowering.lowerComparable`
and `JavaEmitter.emitGenericComparable` provide the checked-body and
companion precedent. The private Number path already lowers all three
bodies. Give it the linked names and carriers, including the published
Comparison cases and the owner receiver in the companion.

`SourceLibrarySymbols` currently admits one satisfied interface and emits a
single argument for linked numeric types. `JavaEmitter.libraryObject`
currently prints the first parent. Carry all admitted arguments and both
parents through the checked source-library path and through signature
collision checks. Use the existing checker and parent-identity proof for
the shared Numeric ancestor. Keep standalone applications on their current
lowering path.

M199 supplies Float's new parents and native instance implementations.
Integral, Scalable, primitive exponent boxing, generic source-library
hierarchies, Array, Float parsing/formatting and aggregate bodies remain
outside this milestone. Record any necessary departure from the measured
ABI before changing the approved scope.

Run affected CLI and JVM cases during implementation. On frozen production
inputs run the development guide's single clean offline completion command.
Compare wrapper and affected test times to M197's 524.359 seconds and 688
fresh tests, reconcile the runtime payload and provenance, and hand the
frozen evidence to independent review. [Development feedback](../docs/usage/development-feedback.md)
