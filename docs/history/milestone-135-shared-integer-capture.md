# M135 shared mutable Integer capture

## 2026-11-23 investigation and implementor handoff

The user authorized the M135–M137 batch. The investigation used clean
M134 revision `7ffe2fc5de9935a0f6ba5cdb54695b4fc90d429e`, the staged
compiler on Windows and Temurin 25.0.4.1. The [spec](../../specs/135-shared-integer-capture.md)
contains the complete runnable positive witness and expected result.

The probes ran from the project root. With the witness saved as
`build/m135-investigation-7ffe2fc/counter.ceylon`, the commands were:

~~~powershell
$probe = 'build/m135-investigation-7ffe2fc'
java --class-path 'cli/build/parser/lib/*' cli/typecheck.java "$probe/counter.ceylon"
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out "$probe/counter-out" --entry run "$probe/counter.ceylon"
~~~

- Source checking accepted the witness (exit 0). Application compilation
  exited 1 at `counter.ceylon:3:24` with `Mutable lexical capture is unsupported`.
- A control factory computed `value snapshot = seed + 1` and returned
  `(Integer delta) => snapshot + delta`. The staged compiler exited 0.
  Running its normal generated Program with two factory invocations
  (10 and 100) and arguments 5, 7 and 1 in the witness's order exited 0,
  printing 16, 108 and 12. Generated Java placed the snapshot in a
  `private final long` field.
- A mutable String read from a zero-argument lambda in an unused function
  reached the same diagnostic at line 3, column 24. A mutable Integer
  captured directly by `value delayed = { count };` reached it at line 3,
  column 23. These two compilation commands exited 1. The three failed
  probes published no output directories.

### Implementation checkpoints

1. Trace by checked declaration. In `ScalarLowering.localRead` the shared
   frame walk currently refuses any mutable Value. `lambda`,
   `producerFrame` and curried `functionStage` all install a Frame.
   Keep the eligibility check on every intervening capturing frame. Both
   simple assignment and numeric `updateExpr` already consult `localRead`
   for a local target, then separately emit its store. Cover write-only
   capture as well as reads. The production frontend has no observed caller
   setting the model's ordinary `setCaptured` flag.
2. A private one-element `long[]` is sufficient and adds no classfile,
   runtime library, or synchronization dependency. One option is to collect
   captured binding identities during lowering, carry that information
   through `ScalarIr.Application` and `ExpressionRegions`, and resolve
   storage for declarations, reads and writes after discovering all captures.
   Keep the physical cell reference distinguishable from its logical Integer
   value when assembling closure constructor fields and arguments. The
   constructor slot check should count the cell as one reference slot.
   Allocate at the local declaration even when the first closure appears
   later, so earlier accesses and repeated execution of the block have
   normal Ceylon semantics. Reuse existing source locations and expression
   sequencing. A cell per closure would give the two siblings different
   state. A static cell would mix the two factory calls.
3. Extend `CallableCompilerTest`. Convert
   `mutableCaptureCannotSilentlySnapshot` into an execution regression and
   retain the String and producer boundaries. Reuse its existing helper for
   compilation and JVM execution. A focused additional case can exercise
   nested required closures and a read followed by a side-effecting update
   in the same expression. Existing immutable/transitive, owner and bound
   receiver tests provide controls. Update the current behavior statements
   in `docs/usage/jvm-execution.md`.
4. During edits run the affected cases. One suitable command is
   `.\gradlew.bat :jvm:test --tests '*CallableCompilerTest' --offline --console=plain --max-workers=4`.
   After freezing inputs, choose the completion command in the
   [development guide](../usage/development-feedback.md), time the wrapper
   through exit, and record the fresh suite result, input identity and
   coverage change for independent review.

## 2026-11-23 implementation and focused validation

Capture admission follows checked declaration identity across each enclosing
frame. A frame for a required callable can capture an eagerly initialized
local of the exact checked Integer type. Producer frames still reject mutable
capture, including when an enclosed callable would need the outer binding.
The application lowering pass resolves captured locals after finding all
captures, so initializers and accesses before closure construction use the
same storage as accesses within each closure. Java emission allocates one
private `long[]` cell at each execution of the declaration. Each capturing
closure constructor receives that reference in one JVM parameter slot.

~~~powershell
.\gradlew.bat :jvm:test --tests '*CallableCompilerTest' --offline --console=plain --max-workers=4
~~~

The final focused run passed all 30 tests in 43.7221075 seconds, with exit 0.
The new execution cases cover sibling and escaped sharing, an inferred
Integer, an initializer effect, write-only and transitive capture, ordered
prefix, postfix and compound updates, and separate cells when the same loop
body executes twice. The rejection case checks located diagnostics and absent
output for String capture, direct listed and comprehension capture, and
capture through a listed producer into a nested lambda. The comprehension
fixture uses an empty-capable stream input so it reaches capture admission.

## 2026-11-23 completion validation

The frozen candidate passed 594 fresh tests (61 CLI, 368 JVM, 165 checker)
in 476.1413498 seconds with exit 0 and zero failures, errors or skips. The
command, report locations and input manifest are recorded in the
[development feedback history](development-feedback.md#2026-11-23-m135-shared-mutable-integer-capture).

With the application witness from the spec in `build/m135/counter.ceylon`,
the staged compiler built it and the generated application ran from its local
class directory:

~~~powershell
$probe = 'build/m135'
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out "$probe/counter-out" --entry run "$probe/counter.ceylon"
java --class-path "$probe/counter-out/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

Both commands exited 0. The application wrote `11, 13, 13, 101, 103, 103,
18, 110, 19` on separate stdout lines with empty stderr. The generated Java
allocated the cell in the factory and passed the reference to both closure
constructors. The candidate modifies the JVM compiler, callable tests and
usage guide. Language source and runtime selection files match the baseline.

## 2026-11-23 independent review and closure

Independent review round 1 approved M135. The reviewer recomputed all 605
input hashes, matched the specification and usage guide hashes, and reused
the matching 594-test completion run. The production CLI reproduced the
specification witness.

The probes under `build/m135-review-269izej3/` used the staged compiler and
ran successful outputs through `org.eclipse.ceylon.fenix.generated.Program`
as shown above. A nested closure combining owner state, a shared local and
an immutable scalar snapshot emitted `17, 20, 34`. The expression-order
and short-circuit probe emitted `1, 1222, 3, 3, 3`. A producer retaining
an immutable callable that owns a cell emitted `1, 1, 2, 3, 4, 5`. A closure
capturing 254 cells compiled and printed `254`. Capturing 255 reported the
JVM constructor parameter-slot limit at `257:15` and left the output absent.

The M135–M137 batch authorization covers one local closure commit per
milestone. Closure verified the candidate against the approved manifest and
recorded M135 complete. M136 typed throw and catch is next.
