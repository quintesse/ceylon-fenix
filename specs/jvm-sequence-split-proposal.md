# Proposed M89–M91 batch — split a saved sequence into two usable halves

**Status on 2026-11-20.** Approved as the first stage of the
[M89–M99 overnight batch](jvm-sequence-and-tuple-overnight-proposal.md)
from M88 commit `7f813764e7c67d80051a3025f769032edfb1f517`.
[Investigation and executed probes](../docs/history/milestone-88-joined-directional-slices.md#2026-11-20-next-batch-investigation)

## Goal and choice

A Ceylon program should be able to save the result of concatenation,
call `slice(index)`, and independently use both returned sequences.
The original library specifies their identities, when they are computed,
and how nullable elements and out-of-bounds cuts behave. Progress is
measured by execution of those checked bodies, preserved upstream
sources, and an ordinary JVM application running on JDK 25.

| Candidate | Runnable outcome | Dependencies and cost |
| --- | --- | --- |
| Sequence-valued Tuple pairs, then ordinary and joined split | Pass a saved pair to a typed helper and traverse either half. At the join, both halves are the original operands. | The M88 directional operations already execute. The missing shared piece is a fixed Tuple whose two positions hold sequence owners. The pair, the default and the joined override each have a distinct runnable result. |
| Positional native Tuple slices | `Integer n = ["tag",1,2][1...].first;` | The checker retains the positional result. Native Tuple has separate branches for a copied prefix, terminal dispatch and crossing reconstruction. Its suffix guard and first-bound narrowing have observable timing. This work has little overlap with storing two sequence references as elements. Reassess at batch exit with a prefix-only and a terminal-backed probe. |
| Broader native append or separately compiled collections | Append with further terminal types, or pass an owner between independently compiled applications. | Broader append requires evidence for each terminal's append and nullability behavior. Independent producer/consumer linkage requires a shared representation and ownership of runtime slots. Neither dependency occurs in the split program. Keep these as later stage outcomes. |

The next capability stage after split is positional access to a slice
of a native Tuple. Before choosing its first milestone, demonstrate the
source-checked position after a cut and identify the least native dispatch
needed to preserve it. Shared library linkage remains a separate design
decision pending an independently compiled producer/consumer example.

## M89 — two sequence-valued Tuple positions

Use the existing private fixed Tuple for `[left,right]`. Each position
may be `[]`, `[E+]` or `E[]` for the same element domain, Integer or
nullable Integer. Allow exact Empty in both positions. Store both as
elements of a closed pair. A position retains its checked type, reference
and physical owner across an immutable local, a direct typed helper
parameter or result, and projection. Support `.first`, `[0]` and `[1]`.
The two equivalent checked spellings `Integer[][2]` and
`[Integer[],Integer[]]` must work in these signatures. This includes
the length-bearing source type used by the original split declarations.

~~~ceylon
Integer[][2] boxes(Integer[] left, Integer[] right) => [left,right];
Integer[] head(Integer[][2] p) => p.first;
Integer[] tail(Integer[][2] p) => p[1];
~~~

With `p = boxes({1,2}.sequence().append({3,4}.sequence()), [])`,
traversing `head(p)` prints 1, 2, 3, 4 and `tail(p).size` prints 0.
Also check `value p = [left,[]]; [Integer+] a = p.first; [] b = p[1];`
on a nonempty Integer input. Use the JVM fixture to compare each
reference with its input and check nullable payloads. Both expressions
must evaluate once, left to right. A throwing first expression prevents
evaluation of the second. Building or projecting the pair must not read
the size or open an iterator of either contained sequence.

Admit canonical Empty, materialized ArraySequence and the existing
bounded join producers, including nested joins. Carry the supported
reads of the projected sequence (size, element lookup and traversal)
through direct helpers. A helper receiving an ordinary pair and a pair
with a joined position must stay sound for both. Preserve existing
scalar Tuple behavior. Dynamic outer-pair indexing, pair traversal,
pattern destructuring, pair mutation, spread of the pair and general
nested collections are outside the new contract. Reject unsupported
escapes of the new owners, including a projected join passed through a
helper into mutable storage.

## M90 — ordinary Sequence and Empty split

Use M89 to run the original `Sequence.slice` for an ArraySequence and
`Empty.slice` for canonical Empty. Admit a direct `xs.slice(k)` on the
proven owners, including inside a helper declared
`Integer[][2] split(Integer[] xs, Integer k) => xs.slice(k);`.
Include `Integer?[]` and a direct exact Empty call with the narrower
`[][2]` result. The default constructs the two positions eagerly, from
left to right. Its `spanTo(index-1)` and `spanFrom(index)` operations
dispatch on the physical receiver.

| Receiver and cut | Required halves |
| --- | --- |
| `{1,2,3,4}.sequence()`, 2 | Fresh materialized copies containing 1, 2 and 3, 4. Repeating a partial split gives independent array backings. |
| The same receiver, 0 or 4 | At 0, canonical Empty and the exact input. At 4, the exact input and canonical Empty. Ordinary negative or past-end cuts give the corresponding endpoint pair. |
| The same receiver, `-9223372036854775808` | The prefix bound wraps to the maximum signed Integer. Both halves are the exact input. |
| `[]`, any checked Integer cut | Two references to canonical Empty from its own override. |

Pin the checker slots for `Sequence`, `Sequential` and `Empty`, which all
refine `List.slice`. Attribute execution to the physical implementation.
Exercise one nullable partial and compare exact and widened calls. Test
receiver and index evaluation once in source order and a failure during
the first half that prevents the second from running. The process must
propagate the original failure. Keep broader List inputs and retained
split method values outside scope.

## M91 — split at and around a saved join

Execute `JoinedSequence.slice` on the M81 matching Integer or nullable
Integer domain. At `index == firstSeq.size`, return a fresh pair
holding both exact captures. A focused probe must establish one read
of the left size, with no right-size, element or cursor reads during
this operation. Checking identities alone cannot distinguish this
branch from two separate directional seam calls.

At every other index, execute the lexical `super.slice(index)`; its
two directional operations redispatch on the physical owner. For a
join of 1, 2 and 3, 4, a cut at 1 returns fresh materialized halves
containing 1 and 2, 3, 4. At 0 the right half is the original join,
and at 4 the left half is the original join. At the minimum Integer
both halves are the original join. A nested join captured at the
cutover retains its identity after projection through a helper. Include
a nullable case and an operand whose consulted size throws, checking
that later accesses do not occur. Compare ordinary, Empty and joined
receivers through the same typed helper.

The flow proof must cover each projected position, also when a
directional fallback returns the receiver. A widened helper may support
a split only when all reachable physical owners have their required
implementation. Require a located JVM diagnostic, exit 1 and no
published application for a material unsupported use such as a retained
split method, a possible joined half escaping into mutable storage, or
splitting a positional Tuple. A non-Integer cut remains a located
checker failure. Promote the existing direct joined-split rejection to
positive coverage when its behavior becomes supported.

## Stage exit

~~~ceylon
Integer[][2] split(Integer[] xs, Integer cut) => xs.slice(cut);
void show(Integer[] xs) { for (x in xs) { print(x); } }
shared void run() {
    value left = {1,2}.sequence();
    value right = {3,4}.sequence();
    value xs = left.append(right);
    value seam = split(xs,2);
    show(seam.first);
    show(seam[1]);
    value off = split(xs,1);
    print(off.first.size);
    show(off[1]);
    value low = split(xs,-9223372036854775808);
    print(low.first.size);
    print(low[1].size);
    value emptyPair = split([],0);
    print(emptyPair.first.size);
    print(emptyPair[1].size);
}
~~~

Expected stdout, one item per line, is **1, 2, 3, 4, 1, 2, 3, 4,
4, 4, 0, 0**, with empty stderr and exit 0 in embedded and explicitly
linked class directories and JARs under `--limit-modules java.base`.
The checker already accepts this exact program. The JVM behavior above
is the proposed acceptance oracle.

## Implementor handoff and validation

1. For M89 trace `ScalarLowering.syntax` (`Tree.SequenceType`),
   `tupleShape`, `tuplePositionKind`, `tupleValue`, `tupleIndex`,
   `tupleProperty`, and the typed boundaries. Recover the checked shape
   for the length-two spelling. `JavaEmitter.fixedTuple` already has an
   object-array prefix and a separate terminal. Both sequence references
   belong in the prefix with an Empty terminal. Extend
   `SequenceViewUses` through pair creation and projection while
   preserving restrictions on each reachable owner. There is no
   general runtime ABI decision in this step.
2. For M90 bind the checked declarations and original pair expressions
   in `VerifiedSequences`. For M91 extend `VerifiedSequenceJoins`
   with its comparison, captured values and lexical fallback. Trace
   `ScalarLowering.addJoinedSequence`, demand for the directional slots
   when only `slice` occurs, and the proof for the split result. Key
   dispatch to the checked member and proven implementations. A common
   spelling on Tuple, Range or an unproved view does not establish that
   its body can run. Preserve source maps for the pair construction,
   original branch and fallback.
3. Keep the Ceylon-facing API and pinned original sources byte-for-byte.
   Record executed bodies and existing or changed native adaptations
   separately in [IMPORTS.md](../IMPORTS.md). Use the sibling checkout
   only for pinned provenance comparisons. No build or execution step
   may use it. Continue using JDK 25 and explicitly provided local
   dependencies.
4. Extend `StreamProtocolTest`, `StreamCompilerTest`, and the
   collection-composition fixture and its packaging test in
   `CompileCommandTest`. Combine compatible successful cases, and keep
   rejection causes observable separately. For each frozen milestone
   run the one applicable timed fresh offline completion command and
   record environment, elapsed time, totals and coverage. M88's 481
   tests took 551.9353768 seconds, leaving about 48 seconds in the
   600-second budget. An over-budget milestone stays open. After
   independent approval, check the reviewed inputs and close each
   separately if authorized. [Validation workflow](../docs/usage/development-feedback.md)
