# M143 listed Integer variadic calls

## 2026-11-23 investigation and implementation

The checker accepted the direct `Integer*` witness in
`build/next-batch-probe/variadic.ceylon`. The baseline JVM lowerer
rejected the sequenced parameter. The checked model supplies the
sequenced type and its element type.

[Spec 143](../../specs/143-listed-integer-variadic-calls.md) uses the
existing sequence and tuple carriers. The declaration requests the
sequence owners for an empty or unused tail. A direct listed call with
an actual tail element requests the tuple owner. Fixed arguments use the
existing direct argument conversions, and each tail expression is boxed
by the tuple element path. Existing expression regions and JVM argument
evaluation establish written-order execution and exception cutoff.

The separate variadic target registry leaves named admission unchanged.
The callable family checks an unused declaration and a zero-only exercised
declaration, along with unsupported declaration, reference and invocation
forms. The combined batch program and exact oracle join the packaged CLI
stream family.

## 2026-11-23 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*CallableCompilerTest' --tests '*GenericReferenceCompilerTest.binaryRetainedDefaultsAndNativeViewsExecute' --tests '*SequenceCompilerTest.joinedSequenceViewsRetainOwnersAndCopyWithBoundedPulls' :cli:test --tests '*CompileCommandTest.directCallArgumentsBatchExitRunsInClassesAndExecutableJars' --offline --no-build-cache --console=plain --max-workers=4
~~~

All 41 focused tests passed in 71.6184563 seconds with exit 0 and
zero failures, errors or skips. The zero-only witness ran without a
generated fixed tuple owner. The batch witness matched its exact
32-line stdout with empty stderr and exit 0 in five launches under
`--limit-modules java.base`. These cover embedded classes and executable
JAR, boxed-linked classes and plain JAR with an explicit runtime
classpath, and a boxed-linked executable JAR with a manifest classpath.
Logs, timing and XML are under `build/m143/`.

## 2026-11-23 completion validation

The frozen candidate passed 610 fresh tests (66 CLI, 379 JVM and 165
checker) in 436.262913 seconds with exit 0 and zero failures, errors or
skips. All 607 M142 test identifiers remain, with three additional cases.
The 613-input before and after manifests match SHA-256
`92663222e0afa3d3d98c31b5337345c475a511201082a46b38e18768d3edd099`.
Command, environment and report locations are in the
[development feedback history](development-feedback.md#2026-11-23-m143-listed-integer-variadic-calls).

## 2026-11-23 batch reassessment

The [R3 roadmap](../../specs/language-library-reuse-report.md#r3--expression-sequencing-closures-and-full-control-prerequisites)
calls for defaulted and variadic invocation alongside other expression and
control prerequisites. This application batch establishes three related
call forms. Positional defaults and supplied named expressions preserve
their evaluation order, and listed variadic calls produce replayable
Integer sequences. The five-launch batch trace combines all three forms
with typed failure cutoff.

Defaults on constructors, members and retained callables, nonempty and
spread variadics, more element domains, and a general library calling
convention remain open. The wider R3 control, capture and reference
conversion requirements retain their separate evidence.

## 2026-11-23 independent review and batch closure

Independent review round 1 **approved** M143 against `7ba3d5a` after
matching all 613 frozen inputs and reusing the 610-test,
436.262913-second run.

A separate two-package CLI program called the variadic helper through
an imported alias. It evaluated three `version++` arguments after a
left operand and before entering the helper. The exact 20-line trace
showed that both traversals used the saved inputs, the counter reached
3, a declaration-site M141 default invoked the same variadic helper, and
an empty-tail call completed with no traversal effects. An unused-only
declaration compiled and ran, with the sequence carrier available and
no generated fixed tuple owner. The witnesses exited 0 with empty
stderr. Sources, output and class products are in
`build/m143-review-round1/`.

Closure matched the staged compiler, build, test and fixture contents to
the approved run. Batch approval authorized one local closure commit per
milestone. The batch closes with the five-launch combined oracle and
the bounded R3 reassessment above. The original library inputs remain
at their existing pins.
