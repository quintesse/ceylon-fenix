# M128 declaration-site reference variance

The user approved [milestone B](r2-closure-roadmap.md#b-reference-variance-in-user-declared-types)
on 2026-11-22 as the second increment of the R2 batch. The baseline is
closed M127 at `82fcc1f07f7e9a54b041cba29e74f138f8390ef0`.

Admit ordinary source interfaces and classes with covariant or contravariant
type parameters in the JVM backend's existing generic argument domain. The
typechecker determines variance from the declaration and applies it to the
corresponding type arguments. `Sink<Named>` can be used as `Sink<Label>`
when Label satisfies Named. Existing covariant source interfaces support
`Parcel<Label>` as `Parcel<Named>`. An ordinary source `Box<out T>` uses
the same covariance for `Box<Label>` to `Box<Named>`, and
`Receiver<in T>` supports the contravariant class view. These checked views
preserve the receiver and use the same virtual root slots across qualified
calls, helpers, locals and one-edge interface inheritance.

Checked substitutions compose in both nesting orders. A
`Parcel<Sink<Named>>` supplies a `Parcel<Sink<Label>>`, and a
`Sink<Parcel<Named>>` accepts a `Sink<Parcel<Label>>` view. Declaration
identity, including the package, determines subtype relations. Exact
logical inputs after parent substitution remain required for actual
refinements. JVM carrier erasure follows the checked relation and the
existing application validation.

The existing domain still requires admitted non-null generic arguments,
including baseline String transport. Unadmitted optional and primitive
actuals and generic constraints and defaults remain outside this increment.

## Acceptance

- Run a cross-package program that reads a covariant parcel and box and writes to
  narrowed interface and class views. Execute an inherited default, both
  nesting orders and two distinct receivers, including a same-spelled type
  in another package. Check that widened parcel and box views return the identical
  source object.
- Inspect erased writer and getter slots in the emitted classfiles. Concrete
  reference input recovery uses M127's checked cast. An owner parameter that
  remains generic uses the same erased input throughout.
- Verify located semantic errors for the reverse assignments, illegal
  variance positions, incompatible same-spelled types and invariant
  assignments. An unused optional or Integer generic argument receives a
  located backend diagnostic. No output is published on rejection.
- Complete the fresh offline suite within 600 seconds and obtain independent
  review.
