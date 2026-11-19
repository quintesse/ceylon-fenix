# Approved M47–M49 batch — materializing sequences on the JVM

The proposal starts from M46, closed at
`2c4ce5dac67adc475f09bcfa9b62ade4f68c5f8d` on 2026-11-19.
The user approved M47–M49 on 2026-11-19 with independent review and a
commit after each milestone. Pause at M48 if widened refinement dispatch
requires a scope decision. The end condition is a
Ceylon application that executes the unchanged inherited `Iterable.sequence()`,
consumes its statically nonempty or possibly empty result, and can replay it
without pulling the source again. This advances the goal of running original
`ceylon.language` on JDK 25 using ordinary class directories, JARs and explicit
local inputs. Count selected original bodies actually executed, native adaptations
and remaining unimplemented members separately.

## Dependencies established at M46

- The pinned [Iterable source](../typechecker/src/main/resources/org/eclipse/ceylon/fenix/bootstrap/ceylon/language/Iterable.ceylon)
  constructs `Array(this)`, tests `array.empty`, checks
  `is Iterable<Element,Absent> empty = []` on the empty branch, and constructs
  `ArraySequence(array)` on the other branch. Its result type is
  `[Element+] | []&Iterable<Element,Absent>`. At a closed call the checker
  gives `[E+]` for a nonempty receiver and the possibly empty sequence for
  `Absent=Null`. A widened receiver keeps the producer's actual absence mode.
- `Sequence<E>` satisfies `Sequential<E>` and `Iterable<E,Nothing>`.
  `Sequential<E>` has the cases `Empty` and `Sequence<E>` and reaches
  `Iterable<E,Null>` through `List` and `Collection`. `Empty` satisfies
  `Sequential<Nothing>`. Its sole case is the object `empty`. Its
  `iterator()` returns the separate object `emptyIterator`, whose `next()`
  returns `finished`. `ArraySequence<E>` satisfies `[E+]`, holds an
  `Array<E>`, asserts `!array.empty` at initialization and refines
  `iterator()` and `size` by delegation. The `List.iterator` default is
  overridden on both results. `Sequence.empty` is constant false and
  `Empty.empty` is constant true.
- The upstream Java owner at `language/runtime/ceylon/language/Array.java`,
  revision `060c4faecbcf0f334565832354683b4bb1d31e2c`, calls
  `createArrayFromIterable`. Its stream path opens one iterator, accumulates
  through the first identity-equal `FIN` in an `ArrayList`, then selects
  storage by reified element type. Its List path uses `getSize()` and
  specializes arrays and strings. The owner also links scalar boxes,
  `TypeDescriptor`, mixins, serialization and metamodel owners. The current
  private stream ABI already transports boxed payloads and the chosen
  Finished owner. Use the stream path with private reference-array storage
  for the admitted inputs. Reuse native statements where compatible,
  including the size/empty and cursor logic. Record original paths, ranges,
  retained code, representation changes, attribution and license in
  [IMPORTS.md](../IMPORTS.md). Reassess specialization and List fast paths
  when observable array interop or new List inputs enter scope.
- `Array.sequence()` is a distinct native override. For an empty array it
  reads the canonical empty owner. Otherwise it wraps a **shallow copy** of
  the backing array in a new Array, then constructs ArraySequence. The
  inherited Iterable body creates a fresh Array and can
  pass that Array directly to ArraySequence. The native override gives M48
  a public entry point to the sealed result class. Application code cannot
  construct that class directly outside the language module.

The seven bootstrap Ceylon files compared in the planning investigation
match upstream. At M46 the checker accepts typed and inferred sequence
results. JVM compilation rejects those fixtures. The [planning probes and provenance check](../docs/history/jvm-sequence-investigation.md)
and the [M46 follow-on investigation](jvm-nonempty-streams-next-batch.md#follow-on-stage--original-iterablesequence)
record the baseline.

## M47 — eagerly materialize an Array from a finite stream

~~~ceylon
shared void run() {
    {Integer+} input = {3, 4};
    value data = Array<Integer>(input);
    print(data.empty);
    print(data.size);
    for (item in data) { print(item); }
    for (item in data) { print(item); }
}
~~~

Expected output is `false\n2\n3\n4\n3\n4\n`. Admit the checked positional
constructor with one stream argument and exact `Array<E>` results, its
native `empty`, `size` and `iterator()`, and direct traversal. Cover inferred
`Array(this)` at the constructor boundary so M49 can consume the same path.
Keep Array invariant. Reuse the existing closed stream-element domain,
including nullable payloads and concrete references. Accept existing
possibly empty and nonempty producers with matching element types.

Instrument a source producer. Constructor argument evaluation occurs once,
iterator acquisition occurs once, and N values require N+1 pulls. Both
subsequent traversals use fresh cursors and read the stored values in order.
Check empty input, repeated reads after exhaustion, a null between two
payloads, shallow reference identity and propagation of a source exception
at materialization time. Array construction on a falsely nonempty stream
can produce an empty array. The source assertion belongs to M49. Support
ordinary compilation without requiring the separate language-runtime JAR.

## M48 — execute the original nonempty and empty sequence owners

~~~ceylon
void show(Integer[] values) {
    print(values.size);
    for (item in values) { print(item); }
}
shared void run() {
    {Integer*} items = {3, 4};
    show(Array<Integer>(items).sequence());
    show([]);
}
~~~

Expected output is `2\n3\n4\n0\n`. Also run `Array<Integer>(items).sequence()`
with an empty source. Admit the bounded `Sequential<E>`, `Sequence<E>` and
`Empty` result shapes, including the checker-equivalent union, `E[]`,
`[E+]` and the empty literal/value. Admit positional empty tuple syntax
only for the checked canonical empty value. Use the checker’s declaration
identities and type normalization to keep an ordinary fixed-length tuple
outside the subset.

Select the pinned ArraySequence constructor, its assertion, stored backing
array, and the original iterator and size delegates. Select the concrete
empty singleton and its size, empty and iterator bodies, including
`emptyIterator.next()`. Its precise `Iterator<Nothing>` needs a bounded
bottom-element case. It terminates immediately on every pull, including
through a typed sequence view. Exercise the empty and nonempty `sequence() => this`
refinements on the results. Verify reference identity for repeated reads
of the canonical empty across two application functions, `[]`, `empty`, and
the native empty result. Use a JVM reference-identity probe for the objects
that lack a checked Ceylon `Identifiable` view. Verify
independent nonempty cursors, the same exhausted empty iterator and Finished
owner, and backing storage separation with shared element references for the
native copy. A narrow storage test can exercise the copy without exposing
mutable Array operations in the compiler. An internal owner probe may
exercise the ArraySequence assertion with an empty backing array.

Keep result objects private to the compiled application/class loader in
both executable modes. Where a linked language slice provides Finished,
use its existing singleton. A shared, published collection ABI would require
a separate ownership decision. If selected concrete code needs a new
external runtime input, reassess before implementation.

## M49 — run the unchanged Iterable.sequence() body

~~~ceylon
[Integer+] freeze({Integer+} source) => source.sequence();
Integer[] freezeMaybe({Integer*} source) => source.sequence();
void replay({Integer*} source) {
    for (item in source) { print(item); }
}
shared void run() {
    {Integer+} source = {3, 4};
    [Integer+] saved = freeze(source);
    replay(saved);
    replay(saved);
}
~~~

Expected output is `3\n4\n3\n4\n`. Assert one eager source traversal,
including the final Finished pull, with the full source trace preceding
either replay. Exercise `freezeMaybe` on genuinely empty and nonempty
inputs, a nullable singleton (distinct from empty) and a finite source
that throws after a payload. On malformed `Iterable<E,Nothing>` whose first
pull returns Finished, require the Ceylon AssertionError and original message
`nonempty stream has no elements`, including through a widened alias.
The empty binding on success is the canonical empty object. Verify a
valid exact source refinement called through an Iterable parameter. Include
a bound nullary method on an admitted closed receiver to check the receiver
is captured once and the result and virtual target agree with a direct call.

Use the verified checked method body and its own assertion node. Retain the
constructor, branch and calls in their source order. Apply the existing
producer absence operation to this specific empty-intersection test. On its
success bind the object from `[]`. The M45 first/reduce assertions bind null.
Resolve receiver substitution at call sites. Preserve a `[E+]` across
typed bindings, parameters and results, and pass it to same-element
`{E+}` or `{E*}` without opening an iterator or converting the value. Pass a
possibly empty sequence to `{E*}`. Keep checker rejection when it is
required as `[E+]`.

## Handoff and scope

Start in `LanguageBootstrap`, `VerifiedStreamUnit` and `TypecheckResult`
for pins, declaration identity and exact selected AST owners. Inspect
`TypeVisitor`, `ExpressionVisitor` and model `Unit` for canonical sequence
types and the empty literal. In `ScalarLowering`, extend stream demand and
selected-body dependencies, constructor admission, tuple-type syntax,
`exactStreams`, closed callable results and source assertion lowering.
Propagate the private storage, owner references and locations through
`ScalarIr`, `ExpressionRegions` and `JavaEmitter`. The new object needs
original refinement dispatch on every admitted view. In particular
`ArraySequence.first` and `last` each have a nullable branch with
`assert (is Element null)`, and `ArraySequence.reduce` delegates to the
native Array. Defer those methods. Before admitting a receiver/slot
combination (including a widened receiver passed to another function),
either implement its selected original refinement or give a located
diagnostic before publishing output. Check a widened call to an unsupported
refinement alongside a supported traversal. Make this an early M48
feasibility probe. A function taking `{E*}` can receive both an ArraySequence
and an existing M44–M46 producer. Verify that the function still runs for
the existing producer in a program that independently traverses a sequence.
Then pass a sequence through a forwarding parameter to that function.
Repeat the check when M49 adds another producer of sequences. If the backend cannot diagnose the
unsupported sequence call while preserving that behavior, bring the
required refinement closure or a narrower transport boundary back for a
scope decision.

Limit native Array work to the constructor and operations needed here.
Keep mutable operations, `ofSize`, indexing/slicing, collection equality,
new comprehension/map forms, general type tests, arbitrary tuple/spread
literals and the distinct top-level `sequence(elements)` for later stages.
Record the fully reusable Ceylon members and the partial ArraySequence,
Empty and native Array surfaces explicitly. Wider sequence access and
additional original collection algorithms are candidates after the batch.

Extend the existing checker, JVM stream and CLI packaging/linkage families.
Exercise class-directory and executable-JAR results and a linked Finished/
assertion probe. Use independently located rejection cases and check for
unpublished output. Test altered trusted-resource bytes and identity-sensitive
member selection when expanding execution pins. Combine compatible cases.
M46's 396 fresh passes took 512.0778033 seconds, leaving 87.9221967 seconds
under the 600-second limit. Freeze inputs and run the prescribed single
timed offline completion command per milestone. Use the clean variant for
build/generator changes affecting compiler or distribution output. Record
environment, timings, counts, coverage and source/native provenance, then
obtain independent review before closure and commit. Stop at M49 and reassess
the materialization evidence, cost and next collection API.
[Development validation](../docs/usage/development-feedback.md)
