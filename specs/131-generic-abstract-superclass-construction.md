# M131 generic and abstract superclass construction

Closed on 2026-11-23 after independent review. The offline suite passed
581 fresh tests in 369.8659721 seconds.
[Review and closure](../docs/history/milestone-131-generic-abstract-superclass-construction.md#2026-11-23-independent-review-and-closure)

The user authorized one bounded R2-D checkpoint from clean `c4257c2`.
[M130](130-ordinary-superclass-construction.md) established ordered
construction and dispatch for concrete nongeneric superclass edges.

## Executable contract

An ordinary nongeneric concrete source child may directly extend a
non-enumerated source parent with a required positional initializer. The
parent may be abstract. A generic parent edge uses a closed application in
the existing admitted source-reference domain. Validate all checked actuals
on the extends clause even when no call or parent-typed local uses the
applied type. Keep existing frontend rules for construction, variance,
initialization and self-escape.

One staged application combines the two forms. An abstract
`Parent<T>` stores an incoming `T`, implements a source interface method
whose body calls a formal `T choose(T)`, and declares a formal `T current`
getter. A concrete child extending `Parent<Token>` passes an effectful
reference argument derived from its incoming parameter. It implements the
method and getter using `Token`. Check superclass argument, parent and child
effects in order, retained reference identity, and dispatch through the child,
applied parent and interface views. The body of the actual method must make
its selection observable. Keep M130's multi-argument order, conditional
evaluation and failure cutoff coverage.

## Lowering and representation

The staged checker accepts the combined witness. The extends primary's
checked target applies `Parent<T>` as `Parent<Token>`, including its constructor
parameter. The refinement identities point to the parent formal declarations.
Validate the checked application and use the applied parameter reference for
the argument boundary. Use the parent declaration's carrier for the emitted
constructor, and keep M130's ordered expression regions and scoped incoming
bindings. Register the superclass in the source type graph before lowering
member bodies and upcasts.

Reuse the erased application layout. Emit an abstract Java class with real
constructor, state and implemented methods, plus abstract method/getter slots.
Retain the existing source-member slot ownership and applied refinement checks.
An erased input must reach the checked concrete actual and its result must
retain its identity. Use the existing member adapter and result bridge paths.
Keep interface shape, class abstractness, enumeration admission and singleton
ownership distinct.

The checkpoint covers a single new ordinary edge and plain shared formal
methods and read-only getters. Open generic superclass substitutions,
additional hierarchy shapes, re-abstraction, explicit `super.member`, named
or defaulted constructor forms and library ABI work are outside this witness.
E–G remain separate. Original language-library sources require no changes.

## Validation

Use the existing object/state and generic-reference families. Run the
combined witness through the staged CLI and an isolated generated program.
Check a located refusal of a well-typed unsupported superclass application
without output publication, and preserve frontend checks for misuse of
uninitialized state or self, as well as singleton and enumeration coverage.
Inspect representative generated method/getter slots or classfiles during
independent review. Freeze implementation inputs and run the single timed
[offline suite](../docs/usage/development-feedback.md) to wrapper exit.
Record the command, elapsed time, exit, test totals, coverage delta and
frozen input identity. Closure requires independent approval and strictly
less than 630 seconds.
