# M48 — sequence owners

## 2026-11-19 widened dispatch feasibility probe

M47 baseline `9ae56f527075e15be110842c499fb69e729d1df9` was clean.
The [approved batch](../../specs/jvm-sequence-next-batch.md#handoff-and-scope)
calls for a diagnostic when an unsupported sequence refinement can be reached
through an Iterable parameter. It also requires ordinary producer calls to
work in a program that independently traverses a sequence.

### Executed

On Windows with Temurin 25.0.4.1+1 and Gradle 9.2.1,
`.\gradlew.bat :cli:prepareCompiler --offline --console=plain` exited 0.
All 15 tasks were up to date. The experiment used the staged local JARs.
Temporary sources and control applications are in the ignored
`build/m48-dispatch-probe/` directory. The production compiler and the
bootstrap resources were unchanged. No full suite was run.

```ceylon
void observe({Integer*} input) { if (exists first = input.first) { print(first); } }
void forward({Integer*} input) { observe(input); }
void replay({Integer*} input) { for (item in input) { print(item); } }
shared void run() {
    {Integer+} previous = {7, 8};
    value snapshot = Array<Integer>(previous).sequence();
    replay(snapshot);
    forward(previous);
}
```

The second variant changes the final call to `forward(snapshot)`. Both
passed the production semantic checker called by the scratch Java probe.
The qualified expression resolves to the same checked declaration
`ceylon.language::Iterable.first` on the same static type `{Integer*}` in
both files, with the qualification operator at 1:53. Both M47 JVM
compilations exited 1 with `Unsupported JVM scalar type: [Integer+]` at
6:5, and neither published an output directory. Neither actual sequence
variant reached execution.

The executable M47 control replaced the snapshot expression with
`ProxySequence()`, a source class satisfying `{Integer*}`. Its cursor yields
17 exactly once, and its exact `shared actual Integer? first => 99`
distinguishes virtual dispatch from reading the first element. The same
program traversed the proxy, called `forward(previous)`, and then called
`forward(snapshot)`. Compilation and execution succeeded, printing 17, 7
and 99 on separate lines.

A second executable control used these three additional routes in place of
the final `forward(snapshot)`:

```ceylon
{Integer*} relay({Integer*} input) => input;
class Holder(shared {Integer*} stream) {}
{Integer*}() retain({Integer*} stream) => () => stream;
// In run():
forward(relay(snapshot));
forward(Holder(snapshot).stream);
value thaw = retain(snapshot);
forward(thaw());
```

It printed 17, 7, 99, 99, 99. Function results, constructor state/getters
and an indirectly invoked captured callable therefore already transport
real stream owners on M47.

The scratch `DispatchProbe.java` ran on the actual checked trees. It seeded
a worklist at the checked Array declaration's `sequence` member calls and
followed expression wrappers, local bindings/reads and positional
arguments to top-level source parameters by declaration identity. The
receiver of the checked `Iterable.first` was its sink.

| Actual Array.sequence fixture | Direct parameter worklist | Treat opaque Iterable call/getter results as possible sequences |
| --- | --- | --- |
| Independent traversal, forward the listed producer | No sequence reaches first | No sequence reaches first |
| Independent traversal, forward the sequence | Sequence reaches first | Sequence reaches first |
| Forward the sequence through the three existing routes above | Missed all three routes | Possible sequence reaches first |
| Traverse the sequence, forward the listed producer through the same three routes | — | Also reports a possible sequence |

The final two fixtures both passed the production source checker. The last
column is a second scratch experiment, `ConservativeProbe.java`. It shows
a concrete false positive for an independent old producer. Both experiments
were classifiers external to the compiler. Neither enforces production
admission or demonstrates execution of an original sequence owner.

From the repository root the commands used the following forms (choose
fresh output directories when repeating a successful compile):

```powershell
$p = 'build/m48-dispatch-probe'
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out "$p/mixed-out" --entry run "$p/mixed.ceylon"
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out "$p/forwarded-out" --entry run "$p/forwarded.ceylon"
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out "$p/control-out" --entry run "$p/control.ceylon"
java --class-path "$p/control-out/classes" org.eclipse.ceylon.fenix.generated.Program
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out "$p/aliases-out" --entry run "$p/aliases.ceylon"
java --class-path "$p/aliases-out/classes" org.eclipse.ceylon.fenix.generated.Program
java --class-path 'cli/build/parser/lib/*' "$p/DispatchProbe.java" "$p/mixed.ceylon" "$p/forwarded.ceylon" "$p/escape.ceylon"
java --class-path 'cli/build/parser/lib/*' "$p/ConservativeProbe.java" "$p/mixed.ceylon" "$p/forwarded.ceylon" "$p/escape.ceylon" "$p/independent-escape.ceylon"
```

### Inspected implementation and decision

`ScalarLowering.selectStreams` selects members across the entire source
batch. `exactStreams` checks logical applications at transport boundaries.
`checkStreamSlotReceiver` reads the static receiver's Iterable supertype.
`property`, `call` and bound references emit virtual calls to the root
slot. The private `$permitsEmpty` operation preserves the actual producer's
absence mode at run time. Neither the mode nor the common Iterable carrier
identifies a concrete sequence owner at compile time. The generated control
uses the same Java parameter interface and virtual slot in both calls.

**Probe verdict: pause for the M48 scope decision.** The current backend
has no sound receiver-origin check. The direct forwarding example can
be distinguished statically, but accepting the result of that small proof
as the full check would allow an incorrect inherited body through existing
transports. Rejecting all untracked receivers also rejects a valid old
producer in the demonstrated mixed program.

There are three concrete implementation choices:

- Preserve wide transport and defer the original refinements by introducing
  a compiler analysis before emission. The existing IR has declaration-bound
  calls, parameters, results, closure constructions/captures, state reads and
  source locations. Track possible concrete sequence owners per value;
  propagate through assignments and branches, call arguments and returns,
  constructor state and getters, indirect calls and captures. Include
  implicit receivers, virtual targets and calls made by selected library
  bodies. Use call summaries that preserve argument-to-result relationships
  so that independent invocations of an identity forwarder do not contaminate
  one another. Analyze recursive calls to a fixed point. Consult the checked
  concrete member for each owner and slot; report the originating call site
  when an unimplemented actual is possible. Seed both Empty and ArraySequence,
  and add M49's inherited producer and user refinements according to their
  actual return behavior. The compiler can return diagnostics before it starts
  staging output. This would be a new interprocedural analysis. The scratch
  worklist establishes direct-path feasibility only.
- Widen the milestone's executable refinement closure. Determine the concrete
  targets on both result owners for every previously admitted Iterable slot.
  ArraySequence's `first` and `last` require native Array access and the
  original nullable-element assertion. Its `reduce` requires the native
  reduction and a result/element assertion. Other existing slots also have
  refinements, including ArraySequence's `each`, `count`, `any`, `every`,
  `find` and `findLast`, and Empty's `map`, `coalesced` and `reduce`.
  Selecting only the three named members would leave dispatch holes.
- Narrow the transport boundary explicitly. Keep sequence values on bounded
  sequence views for M48 and permit traversal on those views; reject conversion
  to an ordinary Iterable before it can escape. Ordinary producers can still
  call `first` through the forwarder. This changes the approved widened
  mixed-program probe and affects M49's `replay({E*})` contract.

No option was selected or implemented by this probe.

## 2026-11-19 approved refinement closure

The user selected the second option. Ordinary Iterable consumers must
dispatch to the original refinements on both sequence results, including
when those values pass through the three alias routes above.

A scratch Java source launcher ran against the M47 staged compiler on
Temurin 25.0.4.1+1. It checked `shared void run() {}`, obtained the verified
Iterable declaration from `executableStreamUnits()`, and looked up
ArraySequence and Empty with the declaration's unit. For each name in
`VerifiedStreamUnit.DEFAULTS` plus `iterator` and `sequence`, it printed
the qualified name of each owner's `getMember(name,null,false)`. Both
lookups succeeded on every row. The [approved target table and transitive
dependencies](../../specs/jvm-sequence-next-batch.md#m48-refinement-closure-approved-after-the-dispatch-probe)
record the results. In particular the Empty receiver resolves findLast
to List, and the nonempty receiver resolves both length comparisons to
Sequence. Inspection of the pinned bodies identified their List dependencies
and the shallow native Array adaptation needed for the nonempty owner.

```powershell
java --class-path 'cli/build/parser/lib/*' build/m48-dispatch-probe/OwnerProbe.java
```

The command exited 0. It exercised declaration resolution only.
Sequence body execution and full-suite timing were pending at this probe.

## 2026-11-19 implementation

Checked exact `Sequence<E>`, `Sequential<E>`, `Empty` and the canonical
sequence union share one private JVM sequence interface. It extends the existing
Iterable carrier. The two concrete result classes fill the same virtual slots
with the selected original refinements. The empty iterator uses the original
`next()` and the existing Finished owner. Each result's `sequence()` uses its
original self-returning body. Exact element types remain part of callable and
stream transport checking. Fixed-length tuple syntax receives a located
diagnostic.

The backend lowers the original List length and reverse-search bodies on the
shared sequence interface. Sequence's checked `super of List` calls use that
interface's specific implementation with virtual size reads. The slot selection
includes the reverse-search dependencies on size and getFromFirst. Other
selected members use the original ArraySequence and Empty checked bodies.
ArraySequence construction runs the checked nonempty assertion. Its nullable
checks use the backing Array's Element nullability and the closed reduce call's
Result nullability separately from the producer's absence contract.

The native Array sequence override returns the empty singleton or constructs
ArraySequence over a shallow copy of the materialized storage. The original
callback delegates keep traversal order, short circuit, null skipping and
failure propagation. The generated sequence classes are private in embedded and
linked runs. No new runtime input was needed. [Source and native provenance](../../IMPORTS.md#m48-sequence-owners-and-array-delegates)

The stream oracle sends both result owners and an existing listed producer
through the same widened calls, with returned, stored and captured transports.
The JVM probe checks canonical empty, its iterator and projection identity,
independent nonempty cursors and shallow copy storage using the emitted owners.
It also exercises the original constructor and membership assertion sites with
malformed backing storage. Reverse search tests record null skipping,
short-circuit predicate order and failure on the second present payload.
The linked CLI fixture confirms Finished identity and private result ownership.
The checker verifies the actual member identities, the exact snapshot element
type and rejection of altered resource bytes.

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 in 1 minute 24 seconds. Seven checker,
15 JVM and two CLI tests passed. The focused iteration exposed a missing
selection edge from reverse search and the length refinements to size.
Selection now includes that edge, including when no application expression
itself selects size. The staged product also compiled and ran the simple
Array-to-sequence example and widened dispatch fixtures in
`build/m48-dispatch-probe/`. The build continues to use bundled pins and
local staged inputs. No production dependency points to the upstream
checkout.

## 2026-11-19 diagnostic regression

The first fresh offline completion wrapper exited 1 in 527.3218735 seconds.
All three test tasks ran, with 397 passes and one JVM test failure. Admitting
`[]` removed the only syntax diagnostic for a comparator-factory call whose
positional argument was a parsed assignment. Because syntax diagnostics stop
the batched check before semantic analysis, the remaining malformed calls
prevented that source file from receiving a located error. The syntax pass now
checks the existing statement-only assignment rule in positional arguments.
The independent-location test is unchanged. The failed wrapper log, manifest
and XML are in `build/m48/pre-diagnostic-fix/`.

## 2026-11-19 frozen candidate and completion

The focused rerun of the comparator syntax batch and sequence oracle exited 0
in 15 seconds. The corrected offline wrapper then exited 0 in 441.2529978
seconds. All three test tasks ran freshly with 398 passes and zero failures,
errors or skips. The 500 frozen code, build and fixture inputs matched before
and after. Manifest SHA-256
`cd5f9b24f62a6261b953e8f397cc3f8e7e03a2ee8188abbd799cc2e08ce28847`.
The candidate awaits independent review.
[Command, environment and coverage](development-feedback.md#2026-11-19-m48-offline-completion)

## 2026-11-19 independent review round 1

**APPROVED.** The reviewer matched all 500 frozen inputs, verified the
upstream source blobs and checked all 398 fresh test passes. Additional
staged CLI probes covered the explicit sequence union and `[Integer*]`,
direct Empty length calls and traversal, bound reverse search and callback
order, nullable distinct `String?|Integer` retained reduction, existing
virtual reduction and Empty callback suppression. Out-of-scope indexing
received a located diagnostic and published no output. An exact Empty
`map` or `filter` callback with a `Nothing` parameter remains outside
the existing callable domain. The same operations work through a widened
`{E*}` view. Review artifacts are in `build/m48/review-*/`.

## 2026-11-19 milestone closure

The approved M47–M49 batch authorizes a local commit after independent
approval of each milestone. Closure verified the working tree and staged
blobs against all 500 reviewed inputs. The verification record is
`build/m48/closure/verification.json`. M49 now has both original result
owners available for the [inherited sequence body](../../specs/jvm-sequence-next-batch.md#m49--run-the-unchanged-iterablesequence-body).
