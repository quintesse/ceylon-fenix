# M133 first access for ordinary top-level objects

## 2026-11-23 investigation and implementation

The staged checker accepted the three-package witness on `927eb4f` and
resolved both imported aliases to one checked object declaration. The
baseline backend refused ordinary object declarations before publication.

[Spec 133](../../specs/133-first-access-top-level-objects.md) admits top-level
source objects with the checked implicit Basic superclass. Their anonymous
classes use the ordinary class path for fields, lexical statements, methods
and getters. Each object owns an inert first-access cell with its constructor
as the initializer. The first read calls the constructor and publishes the
complete instance or retains the escaping throwable. Enumerated cases and
synthetic sequence singletons use the existing holder path. Linked Finished
keeps its separately defined owner.

The staged command received the consumer before its dependencies. Its isolated JVM
printed `start`, `value`, `store`, `data` and `true`, with one line per
value and empty stderr. The trace and reference comparison show that both
object accesses return the same instance and that the dependent stored
value retains its field's reference. Source maps cover initializer effects and access sites.
An unread object produced no effects.

Java observers verified one constructed object for concurrent readers and a
distinct instance on first access in a second defining loader. Both entry
directions of a mixed value/object cycle retained the same throwable across
the two declarations within each loader. The diagnostic named the initiating
declaration when it was read recursively. A constructor division failure
retained the same `ArithmeticException` through both accessors, cut off later
effects and left an unrelated object usable. An object-only program exercised
subclass staging and the verified native superclass in all three runtime
modes. The existing output, binary collision and frontend state checks passed.

## 2026-11-23 independent review and closure

Independent round 1 **approved** the unchanged 589-input candidate. The
reviewer reproduced the exact five-line output and ran a separate program
with two same-named imports, private state mutation and a legacy enumerated
case. The disassembly verified separate first-access cells for ordinary objects
and no trivial holder binary for them. Imported aliases retain the checked
object identity. The existing widening of an inferred local holding an
anonymous object to unsupported Basic remains outside this checkpoint.
Independent artifacts are in `build/m133/review/`.

The qualifying offline run exited 0 in 383.1483189 seconds with 587 fresh
passes. Three test identifiers were added. All 584 identifiers from M132 were
retained. M133 is closed for ordinary application objects within spec 133.
[Completion command, hashes and test results](development-feedback.md#2026-11-23-m133-first-access-for-ordinary-top-level-objects)

## 2026-11-23 R2 reassessment

F is complete for ordinary top-level objects with implicit Basic ancestry in
application mode. G remains the final open R2 checkpoint. Independent review
confirmed source-batch parity for the pre-pinned G witness. G still needs the
executable library artifact, pinned declaration and classfile comparison,
and separate consumer proof. Other object inheritance forms and cross-thread
dependency cycles remain open. The fixed-pair snapshot proposal stays deferred
until after R2.
