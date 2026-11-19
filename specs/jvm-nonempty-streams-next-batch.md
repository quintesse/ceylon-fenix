# Approved M44–M46 batch — nonempty streams on the JVM

Proposed and approved 2026-11-19 from closed M43 at
`d19b223c1a56c6074d1925dc9b285b226d020f22`. The approval covers implementation,
validation, independent review and a separate commit for each milestone,
in order. The batch ends when checked nonempty streams can pass
through ordinary JVM application code and execute the unchanged
`Iterable.first` and `Iterable.reduce` bodies. Preserve source and public
library APIs, use private JVM representations, and keep runtime dependencies
explicit and local.

Closed 2026-11-19 after M46 independent review. The original
`Iterable.sequence()` is deferred to the next batch.
[Batch closure](../docs/history/milestone-46-nonempty-stream-reduce.md#2026-11-19-milestone-and-batch-closure)

## M44 — producers, transport and traversal

Closed 2026-11-19 after independent review round 2.
[Implementation and closure](../docs/history/milestone-44-nonempty-stream-transport.md#2026-11-19-milestone-closure)

~~~ceylon
{Integer+} numbers() => {1, 2, 3};
{Integer+} pass({Integer+} input) => input;
{Integer*} widen({Integer+} input) => input;

shared void run() {
    {Integer+} exact = pass(numbers());
    for (item in exact) { print(item); }
    for (item in widen(exact)) { print(item); }
}
~~~

Expect `1\n2\n3\n1\n2\n3\n`. Start with nonempty positional brace
literals, with the existing iterator and element domains.
Preserve the checked `Absent` through parameters, results, bindings,
`for` traversal and the existing callable transport where applicable.
Permit same-element widening to `Iterable<E,Null>` without recreating the
producer or opening an iterator.
Retain the existing contextual element normalization for listed literals.
Keep general element covariance and projections outside this increment.

Cover nullable payloads, lazy listed expressions, fresh iterators, and
observable producer identity across widening.
Keep checker rejection of a maybe-empty value returned as nonempty, with a
located diagnostic for checked applications outside the supported JVM subset.
Keep user-defined nonempty producer classes, spread, tuple literals, new
comprehension forms and new nonempty default-member combinations outside
this increment. Listed producers guarantee a first payload or propagate an
evaluation failure. Establish transport here before admitting producers
that can return `finished` on the first pull.

## M45 — source producers and original first on nonempty receivers

Closed 2026-11-19 after independent review round 1.
[Implementation and closure](../docs/history/milestone-45-nonempty-stream-first.md#2026-11-19-milestone-closure)

Admit source producers satisfying exact `Iterable<E,Nothing>`. For example,
a `One(Integer item)` class can return a fresh `Iterator<Integer>` that
yields `item` once, then `finished`. Assign `One(7).first` to `Integer`
and print `7`. Likewise, `Integer head = numbers().first;` prints `1`.
An inherited read starts one iterator and makes one pull. A first payload of
`null` is a successful pull
on an admitted nullable-element stream. An exhausted maybe-empty receiver
still returns `null`. A source producer declared nonempty whose first pull
is `finished` must fail with the Ceylon assertion and its original message,
including through a same-element widened alias. An exact source refinement
must still dispatch virtually.

Reuse the verified assertion in `VerifiedStreamUnit`. The existing lowering
substitutes a null binding because it admits only `Absent=Null`. Carry the
producer's actual absence mode to the inherited body, and adapt the erased
result using the member type of the checked receiver. A private receiver
operation or split implementation with shared lowering can support this
without adopting general reification. Verify that the existing Ceylon
`AssertionError` owner is available in each exercised runtime mode,
including when the program otherwise needs no numeric helper.

Make both pinned assertions absence-aware before admitting source
producers. Existing `{E*}` calls to `reduce` can reach them through widened
aliases as soon as M45 lands. Preserve the receiver's absence mode through
existing widened calls to absence-preserving producers such as `map` and
`defaultNullElements`, including their virtual dispatch. Check an indirect
assertion through a widened derived producer, and keep the possibly-empty
contract of `filter` and `coalesced`.

## M46 — original reduce on nonempty receivers

Closed 2026-11-19 after independent review round 1.
[Implementation and closure](../docs/history/milestone-46-nonempty-stream-reduce.md#2026-11-19-milestone-and-batch-closure)

~~~ceylon
Integer appendDigit(Integer partial, Integer item) => partial * 10 + item;
Integer digits({Integer+} values) => values.reduce<Integer>(appendDigit);
~~~

`digits(numbers())` returns `123`. The result of a singleton reduction is
the element, with zero callback invocations. Check a distinct admitted
`Result|Element` pair as well as the collapsed same-type result. The callback
receives the previous result and next item in source order. A nullable
payload is distinct from an empty stream. An exhausted maybe-empty stream
returns null, and a malformed nonempty stream fails the original reduction
assertion even after widening. Cover a retained closed method and exact
generic refinement with the same concrete result contract.

Reuse the M45 assertion mechanism and the existing private reduction slot.
Track `Result|Element` for the callback and `Result|Element|Absent` for the
result, using the checker-substituted types at direct and retained call sites.
Preserve virtual dispatch and the established closed union bounds.

## Implementation and evidence

Start with `ExpressionVisitor` and `Unit` for the checked literal and exact
stream applications. In `ScalarLowering`, audit `exactStreams`,
`streamApplication`, the closed callable signature that currently retains
only the element argument, listed literal admission, member and callable adapters,
and the two pinned assertions. Trace changes through `ScalarIr`,
`ExpressionRegions` and `JavaEmitter` where producer identity, instance
dispatch or exception emission is involved. Preserve the existing Finished
owner under self-contained and linked execution. Review the cross-cutting
default-member cases before admitting new ones, especially `map` and
`defaultNullElements`, which preserve `Absent`, and `filter` and
`coalesced`, whose declared result is possibly empty.

Extend `StreamProtocolTest`, `StreamCompilerTest`, and the existing CLI
stream and linkage families. In
`StreamCompilerTest.unsupportedViewsAndUnusedMembersFailBeforeEmission`,
move newly admitted cases into the success coverage at their milestone
and retain independent unsupported cases. Combine compatible cases in
existing fixtures.
Exercise the normal compile entry point and verify class-directory and JAR
execution, plus a linked-runtime probe where the assertion owner or Finished
identity crosses that boundary. Require a located diagnostic and no published
output for each independently rejected case. After focused checks, freeze
inputs and use the [development validation workflow](../docs/usage/development-feedback.md)
for one fresh timed completion run per milestone and independent review.
M43 ran 392 tests in 501.8494347 seconds against the 600-second limit.
Record expanded execution coverage for `first` and `reduce`, which already
count as reused original bodies.

## Follow-on stage — original Iterable.sequence()

Direct nonempty `map` and unguarded comprehension producers are follow-on
candidates. They need a checked `Absent=Nothing` result, lazy callback
evaluation and a reliable absence mode on the new producer. A guard may
drop every item. Sequence materialization can first use M44 and M45
producers, so broader comprehension support can be scheduled separately.

The member eagerly constructs `Array(this)`. If the array is empty it
returns the original `[]` singleton after checking
`Iterable<Element,Absent>`. Otherwise it constructs the original
`ArraySequence(array)`. The result is
`[Element+] | []&Iterable<Element,Absent>`. For a nonempty receiver the
checker already reduces that result to `[Element+]`. The separate top-level
`sequence()` function has a different body and needs its own investigation.

Before scheduling a sequence milestone, trace a bounded native
`Array(Iterable)` constructor and `Array.empty`/storage surface, the
`ArraySequence` constructor and assertion, the required
`Sequence`/`Sequential`/List slots, and the canonical `empty` owner.
Decide how to lower the result union/intersection, tuple-type syntax and
the absence-sensitive assertion while preserving sequence-to-stream
transport. The upstream native Array constructor uses a List fast path,
an iterator path and reified element types to select specialized storage.
Its dependency closure includes collection mixins, type descriptors and
scalar boxes. Evaluate what can be retained before choosing native reuse
or a justified adapter. Keep general tuple literals,
spreads, mutable array operations and broader collection APIs separate.

The first useful exit probe materializes finite nonempty and empty streams,
consumes the nonempty result as a checked `[Integer+]`, iterates it twice,
and observes the original empty value for empty input. It should show
one eager source traversal, stable ordered replay, null retention,
and the assertion for a falsely nonempty stream. Track unchanged original
bodies separately from any justified native adaptations.

## 2026-11-19 baseline evidence

From the project root, using the existing staged M43 CLI and Temurin
25.0.4.1, the following commands were run against temporary sources under
`build/m44-planning-probe`.

~~~powershell
java --class-path "cli/build/parser/lib/*" cli/typecheck.java build/m44-planning-probe/probe.ceylon
java --class-path "cli/build/parser/lib/*" cli/compile.java --out build/m44-planning-probe/out --entry run build/m44-planning-probe/probe.ceylon
~~~

- The first fixture returned `{1, 2}` as `{Integer+}`, widened it via a
  function, assigned `first` and `reduce<Integer>` to `Integer`, and
  assigned `sequence()` to `[Integer+]`. The checker exited 0. The compiler
  exited 1 with a located `Unsupported JVM scalar syntax: TupleType`.
- The same compile command against `stream.ceylon`, with the sequence
  declaration and print removed and `--out` set to a fresh `stream-out`,
  exited 1 with located `Executable Iterable requires Absent=Null`
  diagnostics and produced no output directory.
- A second fixture, `broken.ceylon`, declared
  `Broken() satisfies Iterable<Integer,Nothing>` with an iterator that
  unconditionally returns `finished`. Its entry assigns `Broken()` to
  `{Integer*}` and prints `input.first else -1`. The checker exited 0.
  The compiler exited 1 with located absence and exact-transport
  diagnostics and produced no `broken-out` directory.

Independent in-memory checker probes also confirmed that `map` and an
unguarded comprehension preserve the nonempty type for the tested input,
while `filter` and the tested guarded comprehension produce `{Integer*}`.
Reverse widening was rejected by the checker. A possibly-empty receiver's
`sequence()` checked as `[Integer+]|[]`; the JVM compiler rejected its
`[Integer+]` case as an unsupported scalar type.

These are focused baseline probes. Future milestone acceptance evidence
will be recorded with its implementation and review.
