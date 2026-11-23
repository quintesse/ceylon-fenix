# M133 first access for ordinary top-level objects

Closed on 2026-11-23 after independent review. The offline suite passed
587 fresh tests in 383.1483189 seconds.
[Review and closure](../docs/history/milestone-133-first-access-top-level-objects.md#2026-11-23-independent-review-and-closure)

The user authorized [R2 E–G](r2-closure-roadmap.md#later-milestones-and-dependencies)
in sequence. F starts from closed [M132](132-first-access-top-level-values.md)
at `927eb4f3367b9c1d5d331591e48f361c119bdf32`. This checkpoint executes
ordinary top-level objects with an implicit Basic superclass in application
mode. G will use this behavior on exported library owners.

## Source behavior

The first read of a top-level `object name { ... }` constructs one instance
in its defining loader. Its eager fields and lexical initializer statements
execute in source order. A shared field may retain a source reference, and
methods and getters may read private state. An alias for the object, a read
of one of its members and an eager top-level value that reads that member
all reach the same instance. Unread declarations have no initialization
effects. A failed construction never publishes a partial object.

Admit source objects with no explicit extends or satisfies clause and with
the checked anonymous class's direct superclass equal to the bootstrap
Basic declaration. Preserve the checked identities of both the object value
and its anonymous class. Reuse existing class state and expression support,
including the frontend's definite-initialization and self-escape rules.
Nested and local objects, object expressions, new inherited object shapes,
effectful enumerated cases and library-mode export are outside F.

## Lowering and ownership

The prepass currently refuses a top-level ObjectDefinition with no explicit
extends clause. Pass that form to typed validation. The existing batch
inventory already associates the checked value with the object definition,
the anonymous class with its reference, and imported aliases with the original
declaration. Keep this inventory independent of source order. Share ordinary
class field pre-registration, initializer lowering, stored getters and member
bodies for these objects. Existing checked enumerated cases continue through
their own superclass invocation and initializer restrictions.

Use M132's `$FirstAccess` cell with the new object's constructor as the
initializer. The generated class initializer may allocate an inert cell. The
actual read invokes the constructor through the cell, which safely publishes
the instance or remembers the escaping throwable. Carry the checked source
name to the cell for cycle diagnostics. Ordinary objects use this protocol
even in an application with no stored top-level values.

M132's `Application.usesFirstAccess()` currently tests stored values, and
`ObjectType.singleton()` governs both emission and collision reservation
for trivial singleton holders. Represent the ordinary object's ownership
explicitly, carry it through expression-region normalization and make actual
cell demand govern helper emission and verified language error staging.
Reserve only emitted helper and holder binaries. Preserve constructor/holder
behavior for existing enumeration cases, synthetic sequence singletons, and
the separate pinned owner for linked Finished. An anonymous class or a null
superclass reference alone cannot distinguish those cases.

On same-thread reentry, raise M132's language InitializationError naming the
declaration being read. Each initializer from which it propagates records that
same object. Subsequent reads through either failed declaration preserve its
identity, type and message. Ordinary constructor exceptions follow the same
rule. Cross-thread dependency cycles remain outside the R2 contract.

## Acceptance

- Run a three-package witness through the staged CLI and isolated JVM. A
  stored `Label cached = load();` prints `value` during initialization, then
  reads a shared field on an imported object. The object prints `store` and
  initializes a private and a shared Label field. A method reads its private
  state. The caller reads the cached value and the same object through a
  second package alias. Expect exactly `start`, `value`, `store`, `data`,
  `true` on separate stdout lines and empty stderr. An untouched object
  contributes no effects. Preserve source locations for initialization and
  access.
- Use bounded Java observers on loaded generated owners. Concurrent first
  reads must return the same fully constructed object after one attempt. A
  fresh independent defining loader gets a distinct object and initializes
  once again. Extend the first-access CLI/loader family from M132.
- Read a value `cyclic` whose initializer reads `recursive.number`. During
  construction `recursive` calls a helper that reads `cyclic`. Require one
  attempt marker per declaration, the M132 cycle message naming `cyclic`,
  and the same InitializationError from subsequent value and object reads.
  Starting at the object in a fresh loader names `recursive`. No later
  initializer statement executes.
- Read a stored value that depends on an object whose initializer prints
  once and divides by a runtime zero. Check the actual ArithmeticException,
  its `/ by zero` message and identical throwable on retries through both
  accessors. Verify effect cutoff and continued access to an unrelated
  successfully initialized object.
- Cover first-access demand in an object-only program and the existing embedded
  and linked error ownership paths. Preserve binary collision protection and
  nonreplacement. Confirm located refusal of unsupported object shapes and
  invalid initialization before publication. Keep the existing enum and linked
  Finished regressions. Combine compatible observations in existing fixture
  families and reuse E's race, loader and cause checks.
- Run affected tests, freeze inputs, time the single documented offline
  completion command, and obtain independent review. Record totals, timing,
  environment and coverage. Closure requires less than 630 seconds.
  [Development validation](../docs/usage/development-feedback.md)

The staged checker accepted the proposed success, mixed cycle and nonrecursive
failure in one three-package batch. Its AST resolved both imported aliases
to the same object declaration. The pre-implementation compiler reported
located ObjectDefinition refusals and published no output.
