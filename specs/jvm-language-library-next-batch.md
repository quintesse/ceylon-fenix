# M42–M43 JVM language-library batch

Proposed and approved 2026-11-19 against closed M41, `e1ffc4f`. The user
authorized independent review and local commit after verified closure of each
milestone.

## Outcome and recommendation

Give the standalone library one reusable owner for a primitive-backed Ceylon
value. Run unchanged upstream `className_.java` on a real
`ceylon.language.Integer` constructed from a Ceylon expression. Keep ordinary
Integer arithmetic on JVM `long` and retain the existing explicit local
library input. This advances the
[R4 mixed-library build](language-library-reuse-report.md#r4--native-jvm-semantic-inputs-and-first-complete-mixed-library-build)
by exercising native value representation and ownership across compiler,
application and library. A complete build requires all target library classes
and resources from pinned sources, including the remaining native
implementations, and representative execution from a separate JVM with only
explicit inputs.

| Route | First runnable result | Dependencies and follow-on |
| --- | --- | --- |
| Boxed Integer | Original `className(0)` prints `ceylon.language.Integer` and a separate Java client round-trips the payload. | The pinned native field, constructor, `instance(long)` and `longValue()` are a small closure. The existing numeric helper already owns this binary name. Choose one owner for the linked artifact and preserve the primitive operations and their dependencies. Full upstream Integer still needs protocol interfaces and mixins, descriptors and reification, Float and Character, parsing and formatting, and collection/reducer support. |
| Nonempty streams | `{Integer+} xs = {1, 2}; print(xs.first);` prints `1`. A mapped nonempty stream keeps its guarantee. | Admit checked `Absent=Nothing`, preserve its result types and safe widening to `{E*}`, and honor the verified original assertions in `first` and `reduce`. The current lowering folds those checks under `Absent=Null`. Propagate the absence type through `map`; `filter` can return empty. `sequence()` separately needs Array materialization, ArraySequence, the empty tuple and the absence assertion. |

Do the boxed route first. The useful result is shared ownership for boxed and
primitive uses in one application. A private wrapper used only to pass
`className(0)` would leave that ownership problem open. Nonempty streams have
broader payoff for collections and native reducers. Put them next, beginning
with checker-proven listed producers, direct iteration and exact parameter
and return transport. Then enable original `first` and `reduce` with correct
assertions when a producer exhausts early, and verify null remains a valid
element of `{Null+}`. Extend that result to cardinality-preserving `map` and
the possibly empty `filter` result. Define the separate
materialization milestone after tracing Array/ArraySequence and tuple dependencies
against that baseline.

## M42 — Build the boxed Integer owner

Closed after independent review on 2026-11-19.
[Closure](../docs/history/milestone-42-boxed-integer.md#2026-11-19-milestone-closure) ·
[Artifact inventory for M43](../docs/history/milestone-42-boxed-integer.md#2026-11-19-relocated-product-and-m43-handoff)

- Extend the standalone builder with a documented adaptation of the pinned
  upstream box members. Reuse the existing primitive numeric implementation
  and keep each binary owner unique. Inventory the packaged closure, preserve
  headers and record imported and adapted members and omissions. Verify the
  unchanged `className_.java` again.
- With only the slice JAR on its classpath, a separately compiled Java
  consumer calls `Integer.instance(long)`, checks `longValue()` for zero,
  a negative value and a 64-bit boundary, and sees `ceylon.language.Integer`
  from original `className`. Exercise the primitive path and existing null
  and Finished cases in the same run.
- Verify a missing or mismatched pinned input fails before JAR publication,
  and that a pre-existing destination is preserved. Use
  `LanguageLibraryBuilder`, `NativeNumbers`, `IsolatedJavac` and the existing
  builder tests. Freeze the actual artifact contents for the M43 handoff.

## M43 — Link and use the boxed owner from Ceylon

Closed after independent review on 2026-11-19.
[Closure](../docs/history/milestone-43-linked-boxed-integer.md#2026-11-19-milestone-and-batch-closure)

- Through `--language-runtime`, compile and execute a program with
  `print(className(0));` and a computed Integer passed to `className`.
  Verify the argument is evaluated once, the original native method receives
  the linked box, and ordinary arithmetic and existing stream traversal work
  alongside it. Include mixed Integer, Float and Byte operations because
  Float and Byte already call static Integer members. Exercise a class directory and a packaged application in
  separate JVMs. Inspect the output for one owner of Integer and retain linked
  Finished identity and null as stream data.
- Use the supplied artifact's verified ownership when deciding which numeric
  sources to stage. Keep the M41 artifact usable with its original bindings
  and keep embedded arithmetic usable without a slice. Reject unsupported
  argument types, the old slice for the new Integer call, and conflicting or
  altered inputs before publishing. Keep located diagnostics for source
  errors. Verify each supported artifact as a coherent set of entries.
- Start with `LanguageRuntime`, `ScalarLowering.classNameCall`,
  `JavaEmitter`, `CeylonJvmCompiler` numeric staging and the existing CLI
  linkage tests. Limit scope to the Integer crossing required by this native
  call. General `Anything` transport, generic scalar reboxing, full original
  Integer, additional boxed scalar types and general native binding remain
  separate.

## Evidence and completion

With the staged CLI and Temurin 25.0.4.1, the standalone builder produced an
M41 JAR containing Finished and className owners. The linked `className(0)`
probe exited 1 with a located Null-or-Finished diagnostic and no output.
A listed `{Integer+}` with `xs.first` exited 1 at `Absent=Null`; an inferred
`xs.sequence()` from a listed `{Integer*}` exited 1 at unsupported
`[Integer+]`. Both produced no output. A possibly-empty Integer stream
with an `exists` guard on `first` compiled, ran and printed `1`. These are
baseline probes against the staged artifacts.

An isolated Java probe on the same JDK spliced the four upstream box members
into the adapted static Integer helper. It compiled against the existing
slice and selected `NumericValue`, `AssertionError`, `OverflowException`
and `Exception` sources. A separate `java.base` process verified the class
name, payload and static addition at zero and both signed 64-bit boundaries.
The complete upstream Integer failed compilation against the current slice
with missing dependencies. The successful probe establishes the selected
native closure. Compiler lowering and artifact ownership still need the
milestone acceptance evidence.

Extend the existing behavior families and run affected checks while editing.
For each frozen candidate, run the single timed command from the
[development guide](../docs/usage/development-feedback.md), using clean
completion when production build or generator changes affect outputs.
M41 ran 388 fresh tests in 496.6562928 seconds on the incremental command.
M40's clean command took 599.411425 seconds, so any production build change
that requires a clean check has little measured headroom. The proposed costs
remain unmeasured. Record timing and coverage, require under 600 seconds,
and independently review each candidate before closure. The batch ends at
M43 closure or at a checkpoint if a broader ownership decision or validation
budget issue prevents closure.

## Closure and next investigation

M42 and M43 closed after independent round-1 approval. The standalone
boxed slice preserves the original native `className` implementation and
supplies the Integer factory and primitive helper methods from one JVM
owner. A separate Ceylon application linked the reviewed artifact and
ran with mixed numbers, Finished and null stream data. Both maintained
offline suites finished under 600 seconds.
[M42 closure](../docs/history/milestone-42-boxed-integer.md#2026-11-19-milestone-closure) ·
[M43 closure](../docs/history/milestone-43-linked-boxed-integer.md#2026-11-19-milestone-and-batch-closure)

Nonempty streams remain the provisional next investigation. Trace
checker-proven listed producers, direct iteration, exact transport and
safe widening before proposing an implementation. Establish the
`Absent=Nothing` prerequisites for original `first` and `reduce`, including
early exhaustion and null as an element. Defer materialization until its
Array, ArraySequence and tuple dependencies have been traced.
