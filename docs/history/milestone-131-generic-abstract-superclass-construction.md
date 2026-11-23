# M131 generic and abstract superclass construction

## 2026-11-23 investigation and implementation

The staged checker accepted the bounded [spec 131](../../specs/131-generic-abstract-superclass-construction.md)
witness against baseline `c4257c2`. The extends invocation and checked
ancestry both applied `Parent<T>` as `Parent<Token>`, and the child's
refinements resolved to the parent's formal declarations. The baseline
JVM backend rejected the edge.

Lowering now registers the parent in the source graph before lowering
members and upcasts. It validates all actual type arguments at the extends
clause and consumes each substituted input before adapting it to the parent
constructor's physical carrier. The existing ordered expression regions and
incoming parameter bindings carry superclass argument effects. The class
emitter represents interface shape and abstract class shape independently.
The existing enumeration checks and singleton holder ownership still govern
their own cases.

The staged CLI witness executed with only the generated classes on its
classpath and with modules limited to `java.base`. Its exact output checked
superclass argument, parent initializer and child initializer order, retained
reference identity, and a method whose selection depended on the actual input.
Dispatch succeeded through the child, applied parent and source interface.
The frontend rejection cases retained inherited-state and self-escape
diagnostics and added mismatched same-erasure arguments and direct abstract
construction. Admission rejected an unused `Parent<Integer>()` application
at the extends clause. The rejection tests verified that no output was
published. M130's constructor-order and failure-cutoff case, generic reference
adapters, singleton and enumeration tests passed.

## 2026-11-23 independent review and closure

Independent round 1 **approved** M131. The reviewer verified the original
approved specification at SHA-256
`1b4fb7a17606e142e0a7322ac6c0655fc1518d49fa65c87c8ac6b5c66a325dc7`
and the unchanged 582-input manifest at SHA-256
`198f4d469f3d91cd1a0cc1173630c71cc85ccbb613a1e1127542eb345f76aa99`.
The reviewer reproduced the staged witness. The `javap -p -s -c` and
`javap -p -v` outputs confirmed the parent's Object constructor and erased
abstract method and getter, the child's `invokespecial` constructor call,
the actual method's Token `checkcast`, and two `ACC_BRIDGE` and
`ACC_SYNTHETIC` result bridges.

The review also ran a concrete `Parent<Box<Token>>` edge with two ordered
arguments and a conditional, then exercised an abstract parent's constructed
`Box<T>` constructor and member slots. Both programs preserved the expected
identities and dispatch. The checker accepted an unused second Integer actual
in a separate probe. The backend diagnosed the extends clause at line 3,
column 25 and published no output. Probe sources, generated output and
disassembly are in `build/m131/review/`.

The completion run exited 0 in 369.8659721 seconds. All 581 tests ran freshly
and passed. M131 is closed within the approved source superclass scope.
[Completion command and results](development-feedback.md#2026-11-23-m131-generic-and-abstract-superclass-construction)

## 2026-11-23 R2 reassessment

M130 and M131 complete D for the representative R2 witness. General
inheritance and constructor forms remain open, including open generic
substitutions, re-abstraction, explicit `super.member`, and named and
defaulted constructor forms. R2 remains open. E is the next planning
checkpoint and covers eager top-level value access, remembered failures and
cycles, and defining-loader ownership. F extends first access to effectful
top-level objects. G needs an executable library-mode artifact, a pinned
declaration and classfile comparison, and a separately compiled consumer.
The fixed-pair snapshot proposal stays deferred until after R2.
