# Approved M47–M49 batch — materializing sequences on the JVM

The proposal starts from M46, closed at
`2c4ce5dac67adc475f09bcfa9b62ade4f68c5f8d` on 2026-11-19.
The user approved M47–M49 on 2026-11-19 with independent review and a
commit after each milestone. After the M48 feasibility probe the user
selected original refinement dispatch for all previously executable Iterable
slots on both sequence results. The end condition is a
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

### M48 refinement closure approved after the dispatch probe

The production checker resolved the following targets at M47. The first
20 slots comprise `Iterable.iterator` and all 19 members in
`VerifiedStreamUnit.DEFAULTS`. The final row adds the M48 result operation.
Each table cell names the checked declaring owner of every member on that row.

| Slot | ArraySequence receiver | Empty receiver |
| --- | --- | --- |
| iterator, size, each, count, any, every, getFromFirst, first, last, find, reduce | ArraySequence | Empty |
| findLast | ArraySequence | List |
| empty | Sequence | Empty |
| shorterThan, longerThan | Sequence | List |
| fold, filter, map, coalesced, defaultNullElements | Iterable | Empty |
| sequence | Sequence | Empty |

Select exact AST owners from the pinned ArraySequence, Empty, Sequence,
List and Iterable units. The specifier refinements in ArraySequence and
emptyIterator have checked member identities despite their abbreviated syntax.
Attach implementations to the existing virtual slots, including bound method
calls. Demand a target and its internal callees together. Keep existing
restrictions on direct calls to nonempty Iterable views. Every previously
admitted consumer on a possibly empty view must accept either result owner.

- ArraySequence delegates `iterator`, `size`, `getFromFirst`, `each`,
  `count`, `any`, `every`, `find` and `findLast` to the stored Array.
  Select the corresponding native Array declarations and adapt the
  matching upstream Java bodies to the existing private reference storage
  and callback ABI. Preserve long index bounds before narrowing,
  callback order, short circuit and exception timing. `find` and
  `findLast` skip nulls. The latter starts at the last position and stops
  at the first match in reverse order. Ordinary `each` and predicates
  for count/any/every receive null payloads.
- ArraySequence.first and last call the native Array getters. On a null
  payload their original assertions test whether the actual Element admits
  null. ArraySequence.reduce delegates to native Array.reduce (start at the
  first stored value, then accumulate left to right). If its result is null,
  the original assertion tests membership in the applied Result|Element.
  Retain the producer's Element nullability across widening and the method
  application's Result nullability across direct and retained calls. Existing
  producer absence information answers a different question. Keep these
  tests tied to the verified assertion nodes.
- Both Sequence length refinements call the statically qualified List
  implementation via `(super of List<Element>)`. Its size read is virtual
  on the same object. Empty inherits both List implementations directly.
  Empty.findLast inherits the List body with a reverse index, virtual size
  and getFromFirst, a post-decrement and a two-condition exists/predicate
  guard. Select that body even though the empty receiver skips its loop.
- The remaining Empty refinements are the pinned trivial bodies. In
  particular, map/filter/coalesced/defaultNullElements return the same
  empty singleton, fold returns its initial argument, and reduce returns
  null. Call arguments are evaluated normally. No callback body is invoked
  for an empty input. For ArraySequence the five inherited Iterable
  implementations continue to use its real iterator, including lazy
  comprehensions and the defaultNullElements call to map.

Exercise the reachable slots through a common `{E*}` consumer alongside an
older producer, both directly and after a forwarding call. Repeat selected
dispatch probes through a returned value, a field/getter and an indirectly
invoked captured callable. Observe reverse short-circuit predicate order
on a nonempty array with nulls, exact empty identity after projection,
callback effects and exceptions, long out-of-bounds indexing, and null
reduction results for nullable Element or nullable Result. Probe both length
comparisons around size. Combine cases in the existing stream/packaging
families. Record which original bodies actually ran and which native
statements were adapted. Full List, Sequence, Array and Empty surfaces
remain partial. The table is the reachable closure for this batch.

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
`ScalarIr`, `ExpressionRegions` and `JavaEmitter`. Use the approved
M48 closure above for widened dispatch. Repeat the mixed-producer and
forwarded receiver checks when M49 adds the inherited producer.

Limit native Array work to the constructor and operations needed here.
Keep mutable operations, `ofSize`, general indexing/slicing, collection equality,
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
