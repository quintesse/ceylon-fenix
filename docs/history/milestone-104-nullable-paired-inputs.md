# M104 nullable paired inputs

## 2026-11-21 implementation and focused validation

Implemented the [approved M104 scope](../../specs/jvm-paired-streams-proposal.md#milestones-and-acceptance)
from M103 commit `a48c7612511074a20f5a4b3cdd37d3812ffd23f8`.

- Original eager pair operations accept exact Integer and nullable
  Integer elements on either side. Predicates and effects also admit
  the String-left and Integer-right case. `foldPairs` retains an
  exact Integer accumulator and callback result.
- The verified declaration and ordered pair of element carriers key
  each emitted body. The body has its own checked type substitution,
  lexical bindings and captures. Repeated calls with the same key
  share one generated method. The IR regression observes five
  distinct `anyPair` methods in one program, including a repeated
  nullable-left application with canonical Empty.
- The original iterator result test distinguishes `finished` from
  a null element. The callbacks see null with 10, 10 with null, and a
  pair of two null elements. The trace records two successful pairs
  before left exhaustion and skips the final right pull.
- `everyPair`, `eachPair` and `foldPairs` exercise the same
  carrier path. The nullable fold returns 21. The existing rejection
  suite covers wider elements and callbacks, reversed heterogeneous
  order, and non-Integer accumulators within the checked call boundary.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.nullablePairedInputs*' --tests '*StreamCompilerTest.pairedPredicates*' --tests '*StreamCompilerTest.eachPair*' --tests '*StreamCompilerTest.foldPairs*' --tests '*StreamCompilerTest.orderedCursorCondition*' :cli:test --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused wrapper passed in 22 seconds as reported by Gradle.
The new mixed application fixture matched the same stdout in
embedded and explicitly linked boxed-runtime class directories
under `--limit-modules java.base`. A separate staged CLI program
using that fixture mapped all four original eager pair bodies.
Its bundled and staged `pairs.ceylon` bytes match the existing
8034-byte resource at SHA-256
`731d5406f9aa8f17502c13dd89f9bcf254dde2c7a6387a9ce90a0f414449dce3`.
The four original declarations execute across new type applications.
Library source imports and adaptations total zero. Evidence is in
`build/m104/`.

## 2026-11-21 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **539.9623149
seconds**. All **526 tests** passed, including 53 CLI, 313 JVM
and 160 checker cases, with zero failures, errors or skips. The
new test identifier extends the prior 525.

Both 531-input manifests match SHA-256
`84cf106ec3e5695eba2d850cb765ac42f4e0893245e9bc52cfa664905d3c1e74`.
The wrapper log, timing, copied XML, input and test deltas, and
staged provenance are in `build/m104/`.
[Completion command and environment](development-feedback.md#2026-11-21-m104-offline-completion)

## 2026-11-21 independent review round 1 and closure

**APPROVED.** Independent review matched all 531 frozen inputs and
confirmed the 526-test completion result. A two-source staged program
mixed three `foldPairs` applications and a String/Integer
`eachPair`. Its output preserved null values and repeated a matching
fold application across source units. Disassembly showed three
fold methods with exact callback signatures and one effect method.
The source map covered the two selected original bodies.

A String-left `foldPairs` checked successfully, received a JVM
diagnostic at line 2, column 11, and exited 1 with the requested output
absent. Probe sources, disassembly and logs are in `build/m104/review/`.

## 2026-11-21 eager stage checkpoint

M100–M104 are closed. Four unchanged original eager operations execute
over checked inputs using the same cursor protocol. The completion
evidence covers both cursor openings, short-circuiting, effect failures,
accumulator threading, and null elements distinct from exhaustion.
The ordered element carriers let distinct applications coexist in a
single program.

M105 proceeds with the original `mapPairs` body for two possibly empty
Integer streams. It adds demand-driven cursors and independent replay.
M106 handles the separate checked nonempty result boundary.
[Approved lazy stage](../../specs/jvm-paired-streams-proposal.md#milestones-and-acceptance)
