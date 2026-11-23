# M132 first access for immutable top-level values

Closed on 2026-11-23 after independent review. The offline suite passed
584 fresh tests in 372.1229007 seconds.
[Review and closure](../docs/history/milestone-132-first-access-top-level-values.md#2026-11-23-independent-review-and-closure)

The user authorized [R2 E–G](r2-closure-roadmap.md#later-milestones-and-dependencies)
in sequence. E starts from closed M131 at `16c2b1c`. This checkpoint
executes stored and computed top-level source values in application mode.
F will reuse first access for ordinary objects. G will place exported
accessors and their state on addressable owners in a library JAR.

## Source behavior

Inventory immutable source `Tree.AttributeDeclaration` models across all
supplied units before processing imports or lowering bodies. Bind every read
to the checked declaration, including forward, cross-file and aliased reads.
Accept ordinary required initialized declarations of already executable
value kinds, including source references, scalar Integer and nullable
String. Use the checked type and existing expression, result and transport
boundaries. Preserve located refusals for unsupported types and initializer
expressions, including an unsupported declaration that the entry never reads.

A plain `=` specifier evaluates once on the first access in the defining
loader. Further reads see the same published result, including null.
Reading one declaration may initialize a dependency in a different file.
Source order alone never starts these initializers. Each `=>` getter
evaluates its expression anew. Store initializer/getter bodies as typed
operations and apply the ordinary expression regions inside them, so argument
order, untaken branches, exceptions and source locations survive lowering.
Leave mutable, late, setter and block-getter top-level forms outside E.

## First access and failure

Use one private state cell per stored declaration on its defining owner.
The application mapping is one generated application definition per defining
class loader. A future library definition shared by two consumer loaders
will own a single cell for those consumers. No process registry or module
manager participates. A reusable cell/accessor operation must also accept
an object-construction initializer for F. Keep the definition of the
accessor's JVM owner independent of its once-only behavior for G.

Distinguish uninitialized, initializing, initialized and failed independently
of the value. Synchronize ordinary concurrent first access and safely publish
the completed payload or failure. A synchronized per-declaration operation
may hold its reentrant monitor for the initialization attempt. Separate
declarations retain their own state and monitor. JVM class initialization
may allocate inert state cells. Run user code only after the accessor has
entered its initialization protocol.

A recursive read by the initializing thread raises a
`ceylon.language.InitializationError` naming the declaration being read,
using the upstream message
`Cyclic initialization trying to read the value of 'aa' before it was set`
for `aa`. The recursive read raises the error. Each active initializer whose
evaluation exits abruptly records and rethrows the escaping throwable by
identity. Therefore both cells in an uncaught `aa → bb → aa` cycle retain
the same object. An initializer which returns normally publishes its result.
Only the accessor machinery needs to catch and rethrow for E. Preserve the
original throwable, type, message and identity for nonrecursive failure as
well. Cross-thread dependency cycles, general catch/throw syntax and
cross-module lifetime protocols remain open.

## Throwable ownership and provenance

The complete upstream source body is
`class InitializationError(String description) extends AssertionError(description) {}`.
The bundled 953-byte file matches Eclipse Ceylon revision
`060c4faecbcf0f334565832354683b4bb1d31e2c` at
`language/src/ceylon/language/InitializationError.ceylon`, SHA-256
`453405c9407afc2942e9a54286bac086b5e52d66a6b60ff0606dc8f66fbc50c4`.
Use the compiler-owned original, checking its bytes and the constructor's
checked identities and delegation before translating the one-String body.
Document the implementation source and the existing native AssertionError
adaptation in the provenance inventory. Keep license and location evidence.

A standalone JDK 25 translation probe measured two non-JDK classes for
this path, a 261-byte `ceylon.language.InitializationError` and the existing
923-byte `ceylon.language.AssertionError`. Its only constructor descriptor
is `(Ljava/lang/String;)V`. The same 261-byte subclass ran against the
existing boxed Integer runtime, which already provides the superclass.
The Finished-only runtime provides neither class. Spell the superclass with
its canonical package in generated Java. A short `AssertionError` name can
silently bind to the Java platform class if the native superclass is absent.
The probe was a measured Java translation, independent of compiler acceptance.

Stage the extra throwable only for a program that needs the stored-value
protocol. In standalone and Finished-only modes provide the subclass and
the adapted native superclass. With the verified boxed runtime, provide the
subclass and reuse its superclass. Coalesce the native superclass when
numeric lowering also requires it. Stage sources, notices and maps through
the normal isolated compilation and output transaction. Reserve every emitted
holder/helper binary and both language-error names as appropriate against
explicit dependencies. An external class with one of those names cannot
replace the compiler or verified runtime's owner.

## Acceptance

- Run one real multi-file application with the consumer supplied before its
  dependencies. In separate packages a shared source reference is initialized
  by a marking function, a stored value reads that dependency under a
  conditional, and the entry reads the stored value using an import alias.
  Observe entry before either initializer, dependency before dependent, one
  effect each, the same reference on both reads, and no effects from the
  untouched value or unselected branch. Observe the computed getter's effect
  on both reads and one effect for two reads of a successful null.
- Use bounded Java observers against generated classes. Race ordinary first
  access in one defining loader using coordinated threads and a timeout.
  Require one attempt and the same fully initialized reference for every
  reader. A fresh independent defining loader must initialize once again.
- In one loader read a failing stored Integer twice. Its initializer prints
  one attempt marker and divides by a runtime zero. Compare the two actual
  `ArithmeticException` objects by identity and verify `/ by zero`. Read
  both cells after the first value-only cycle, asserting one attempt for
  each cell and the same language error and message on every retry. Load
  the accessor before invoking it and inspect the thrown cause, its actual
  superclass and ownership. An unrelated declaration remains usable after
  failure.
- Check located refusals for well-typed mutable, late and unsupported
  top-level forms without publication. Preserve collision and nonreplacement
  guarantees for the new generated and staged binaries, including runtime
  ownership in linked mode. Retain pre-existing enum and Finished behavior.
- Extend existing behavior families and share compiled fixtures across
  observations where possible. Verify the staged CLI and isolated output,
  run affected tests, freeze inputs, time the documented offline completion
  command and obtain independent review. Record timing, totals, environment
  and coverage. Closure requires less than 630 seconds.
  [Development validation](../docs/usage/development-feedback.md)
