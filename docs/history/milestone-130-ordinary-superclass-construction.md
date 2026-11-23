# M130 ordinary superclass construction and dispatch

## 2026-11-23 investigation and implementation

The user authorized the first [R2-D checkpoint](../../specs/130-ordinary-superclass-construction.md)
against M129 at `d0d420b`. The staged checker accepted the intended concrete
parent and child and rejected an escaping `this` in a superclass argument
at line 3, column 33.

Lowering registers the ordinary superclass edge in the source owner graph
and uses incoming parameter bindings during superclass argument evaluation.
The argument list uses the same ordered expression regions as other calls.
Java 25 constructor bodies run the argument preludes before `super(...)`.
The parent and child then execute their existing initializer bodies in order.
Checked method and getter refinements retain their virtual slots. Singleton
ownership governs holder emission and collision reservation independently of
the superclass reference.

## 2026-11-23 focused and staged validation

The focused JVM run passed 84 cases in the existing generic reference,
instance state and reference object families. The new case observes the three
failure stages using one compiled application. An existing collision case
also exercises an ordinary empty-argument superclass edge with a dependency
named like the child's hypothetical holder. The staged CLI and isolated JVM
matched the 38-line stdout oracle with both superclass argument branches,
distinct identities, retained state, and method and getter dispatch through
both static views. The staged checker rejected an inherited-state read in a
superclass argument at line 2, column 30, before publication. See
`build/m130/focused-final.log` and `build/m130/cli-exact-check.log`.

## 2026-11-23 initial completion run

All 580 fresh tests passed, with all prior identifiers retained. The wrapper
took 732.0211771 seconds, above the 630-second completion limit. The matching
575-input manifests and test results are archived under
`build/m130/attempt-1-over-budget/`.
[Command and timing diagnosis](development-feedback.md#2026-11-23-m130-ordinary-superclass-construction-and-dispatch)

## 2026-11-23 unchanged completion retry

The retry preserved the same input hashes and freshly passed the same
580 tests in 742.9069179 seconds. Both attempts exceeded the new limit.
The matched compiler probe found only a few milliseconds of difference
in its backend phases. Passive sampling during the retry did not identify
an external stall. The timing requirement remains open.
[Retry evidence](development-feedback.md#2026-11-23-m130-ordinary-superclass-construction-and-dispatch)

## 2026-11-23 independent review round 1

Independent round 1 returned **CHANGES REQUIRED** for completion timing
alone. The reviewer reconciled all 575 frozen paths and hashes, both sets
of fresh results, and the single new test identifier. A separate staged
program matched all 21 expected lines with a parent declared after its
child, a conditional reference upcast, a third superclass argument,
inherited state and `Object.string`, and direct class method and getter
refinement. Classfile inspection confirmed method and getter result bridges.
Defaulted superclass parameters, explicit `super.member`, and shorthand
getter refinement received located backend refusals and published no output.
The accepted explicit expression-bodied getter executed successfully.
Probe artifacts are under `build/m130/round1-review/`. The candidate stays
uncommitted at baseline `d0d420b` pending a qualifying fresh run and review.

## 2026-11-23 R2 reassessment

The bounded concrete edge executes with ordered constructor effects,
inherited state and virtual dispatch. The two suite attempts added one test
identifier and retained all prior coverage. Resolve the completion timing
gap before closing M130 or starting another checkpoint.

D still needs a generic and abstract superclass witness with applied
constructor inputs and formal refinement. E and F still need first-access
initialization, remembered failures and cycles, and defining-loader
ownership. G still needs an executable library-mode artifact, a pinned
declaration and classfile comparison, and a separately compiled consumer.

## 2026-11-23 third completion run

The third run freshly passed all 580 tests on the reviewed 575-input
candidate in 727.3629889 seconds. M130 remains open on timing.
[Command and validation evidence](development-feedback.md#2026-11-23-m130-ordinary-superclass-construction-and-dispatch)

## 2026-11-23 independent review round 2 and closure

Independent round 2 **approved** the frozen candidate. The reviewer verified
the unchanged 575-input manifest with SHA-256
`22a0ac611ac57d790d33df5999b38e3d258a1239a13be24c185ab3cd2507f7dd`.
The qualifying fourth offline run exited 0 in 610.7852431 seconds. All 580
tests ran freshly and passed, including 57 CLI, 358 JVM and 165 checker
tests. This resolved the only round 1 finding. The focused review evidence
applies to the same implementation inputs.
[Qualifying completion run](development-feedback.md#2026-11-23-m130-qualifying-completion-run)

The user authorized local closure. M130 is closed within the concrete
source-superclass scope of spec 130.

## 2026-11-23 R2 reassessment after closure

D now has a concrete nongeneric superclass construction and dispatch proof.
The next D checkpoint should identify the smallest generic and abstract
superclass witness with applied constructor inputs and formal refinement.
E and F still need first-access values and objects, remembered failures,
cycles and defining-loader ownership. G still needs an executable
library-mode artifact, a pinned declaration and classfile comparison, and a
separately compiled consumer.
