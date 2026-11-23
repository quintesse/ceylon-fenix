# M132 first access for immutable top-level values

## 2026-11-23 investigation and implementation

The staged checker accepted the multi-file fixture on baseline `16c2b1c`.
It resolved ordinary and aliased imports to their checked declarations.
The baseline backend refused those top-level values and reads. A handwritten
JDK 25 translation of the original `InitializationError` constructor produced
a 261-byte class. It ran with the 923-byte native `AssertionError` in either
an isolated directory or the verified boxed Integer runtime.

The [implementation](../../specs/132-first-access-top-level-values.md)
registers source value declarations before lowering imports or bodies.
Typed initializer and getter bodies use the existing expression regions.
Each stored declaration gets a private cell on the generated application
definition. The cell synchronizes its first attempt and records an explicit
success or failure independently of the result payload. Computed getter bodies
run on each call. JVM class initialization creates the stored cells, and user
initializer bodies run from the corresponding accessors.

The actual staged CLI emitted a 265-byte `InitializationError.class` and a
923-byte `AssertionError.class` for the standalone fixture. The compiler pinned
and checked the original subclass constructor and mapped the emitted delegation
to its original source location. Standalone and Finished-only applications
stage both language error classes. Linked boxed Integer applications stage
the subclass and use the verified runtime's native superclass. Numeric
lowering and first access coalesce the embedded superclass. The conditional
staging includes the language license and source and provenance maps.
[Source provenance](../../IMPORTS.md)

The staged application received the consumer before its dependencies. It
printed the entry marker before running either initializer, initialized the
dependency first, retained reference identity on both reads and evaluated the
computed getter twice. The untouched value and unselected branch produced no
effects. A successful null was evaluated once. Bounded Java observers verified
that concurrent readers saw one initialized instance and that a new defining
loader initialized independently. The nonrecursive failure and the
`aa → bb → aa` cycle each retained their original throwable objects.
Located admission failures, generated binary collisions, runtime ownership
and existing output protection were exercised.

## 2026-11-23 independent review and closure

Independent round 1 **approved** M132 on the unchanged 586-input manifest.
The reviewer reproduced the real CLI witness and verified two same-named
exports resolve independently through import aliases. Classfile inspection
confirmed the cell's `ACC_SYNCHRONIZED` accessor, the `Throwable` exception
handler and inert class initialization. A Java observer blocked a failing
initializer while an unrelated declaration completed. All contending and
subsequent reads received the same original failure. A separate recursive
read caught in a Java callback let the active initializer return normally
and publish once. Package-qualified reads and fixed-Tuple forms retain their
existing admission boundaries. Independent artifacts are in
`build/m132/review/`.

The qualifying run exited 0 in 372.1229007 seconds with 584 fresh passes.
The suite retained all 581 M131 test identifiers and added three. M132 is
closed within the approved immutable application-value scope.
[Completion command, hashes and test results](development-feedback.md#2026-11-23-m132-first-access-for-immutable-top-level-values)

## 2026-11-23 R2 reassessment

E is complete for immutable values in application mode. F extends the
same state and failure protocol to ordinary effectful top-level objects,
including an object/value cycle and retained failure identity. G still
requires an executable library-mode artifact, a pinned declaration and
classfile comparison, and a separately compiled consumer. Cross-thread
dependency cycles and cross-module lifetime rules remain open. The
fixed-pair snapshot proposal stays deferred until after R2.
