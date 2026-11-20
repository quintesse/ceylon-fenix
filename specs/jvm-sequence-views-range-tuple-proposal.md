# Post-M65 JVM proposal: sequence views, integer ranges and tuples

2026-11-20. The user approved M66–M79 with independent review and one local
commit per milestone. Baseline `39110460019a220ba5c8b9cdc979d4829fbf2c9d`
closes M65. Reassess Range after M72 and Tuple after M75.

## Recommendation

Start with sequence views. They let existing collection operations consume
new physical owners and establish the dispatch rules that saved ranges and
tuples will also need. After M72, add bounded first-class integer ranges.
After M75, add fixed listed tuples, then their tail and conversion paths.
Treat M73–M79 as provisional scope until the representation and dispatch
checkpoints below have been resolved.

| Route | First gain | Dependencies and tradeoffs |
| --- | --- | --- |
| Sequence views | Execute the original `rest`, `exceptLast` and `reversed` bodies over materialized input, then use the resulting values in existing operations | Subsequence captures its owner and inclusive bounds. Its original iterator calls virtual `take(to+1).skip(from).iterator()`. Reverse needs its own descending cursor, virtual span and double-reverse identity. Both inherit Sequence algorithms whose bodies differ from the ArraySequence overrides. This route has the smallest initial type-domain expansion and directly tests virtual dispatch. |
| Range first | Store, return and reuse an integer span or measure, including dynamic bounds | The direct literal span loop and the finite sequence index loop prove only local traversal. First-class Range adds the sealed Span/Measure owners, checked Enumerable operations, per-iterator state, and the `Range\|[]` result of measure. Integer `offsetSign` compares without subtraction, while `offset` and `neighbour` can throw on overflow. Range-first gives earlier loop ergonomics and brings numeric semantics into the first owner change. |
| Tuple first | Execute positional heterogeneous literals and read precisely typed heads and tails | The checker knows the shape already. Runtime transport must preserve position and tail types beyond the current sequence element carrier. Tuple uses native declarations, and the pinned JVM implementation has array-prefix and tail storage plus legacy reification. A private Fenix layout can preserve the contract with a smaller surface. Tuple-first gives earlier user syntax and requires structural shape handling before the shared owner dispatch is settled. |

## Milestones for review

Examples use existing admitted element types. Each result below needs both a
successful executable case and a focused regression in the existing behavior
family. Direct and retained calls use the same checked slot wherever both forms
are admitted.

| Milestone | Executable result and regression evidence | Prerequisite and scope boundary |
| --- | --- | --- |
| **M66 — lazy take and skip** | Traverse `{1,null,3}.sequence().take(3).skip(1)` twice and get null, 3 both times. Verify zero pulls at creation, skip's pulls at iterator creation, take's cutoff, zero/negative counts, and Empty behavior. | Execute original Iterable defaults and needed Empty refinements on existing carriers and the resulting lazy wrappers. Keep arbitrary custom producers outside the initial scope. |
| **M67 — Subsequence tails** | For saved `{1,null,3,4}.sequence()`, `rest.exceptLast` traverses null, 3. Verify size, first/last including null, indexed bounds, nested tails, fresh iterators, singleton-to-Empty and identity of `sequence()` on the view. | M66. Execute the original nested owner and virtual take/skip. Start with these slots and bounded transport through typed Ceylon parameters and results. |
| **M68 — Subsequence slicing and navigation** | For `{9,0,4,0,8}.sequence().rest.exceptLast`, descending span `[2..0]` traverses 0, 4, 0 and trim with an is-zero predicate yields 4. Check sublist bounds, all slice forms, index search order, and clamping against the captured bounds as specified by the original bodies. | M67. Bind original Subsequence overrides and inherited slots by declaration, including virtual span for trim and boundary operations. Cover spans that return another existing owner. |
| **M69 — Reverse traversal** | Reverse saved `{1,null,3}.sequence()` and a Subsequence. Get 3, null, 1 for the first, fresh cursors, checked first/last and indexing, and the exact captured owner on double reverse. Verify the original Empty refinement. | M67. Add the original Reverse owner, cursor and checked virtual reads. Defer slice and trim admission on Reverse to M70. |
| **M70 — Reverse slicing and navigation** | Slice a reversed `{1,2,3,4}.sequence()` with `[1..2]` and get 3, 2. Test descending and out-of-range slices, a Reverse over Subsequence, `rest` over Reverse, and trim whose span must dispatch to the reversed receiver. | M68–M69. Use Reverse span and the applicable inherited slots. Test mixed compositions through widened parameters. |
| **M71 — original Sequence.collect on views** | Collect over a reversed tail using an effectful projection. Effects occur once in view order and the saved projection replays without effects. Check a nullable result, a throwing projection, retained calls and widened Iterable dispatch. | M69. The original Sequence body uses a local List adapter, indexed `outer.getElement` and Array materialization. Preserve the distinct ArraySequence and Empty bodies. Keep arbitrary List producers outside scope. |
| **M72 — original Sequence.sort on views** | Stable-sort a view of distinguishable objects with tied keys. Ties keep view order, reference identities survive, and both the view and its owner replay unchanged after success or comparator failure. | M69. The original Sequence default builds a fresh Array and calls its internal `sortInPlace`. Reuse the M65 stable comparator bridge where compatible. Public Array mutation and sort stay outside scope. |
| **M73 — saved integer Span** | Evaluate effectful endpoints once in order, return a saved `3..1` through `Range<Integer>`, and traverse it twice as 3, 2, 1. Check ascending, singleton, first/last, early break, terminal values at Integer limits, and exact neighbour/offset overflow behavior where those operations execute. | Owner-closure checkpoint after M72. Start with Integer and audited Span construction/iteration. Keep the existing direct literal-loop contract. No generic Enumerable or Character range admission. |
| **M74 — saved integer Measure** | Save `3:2` and read 3, 4, with replay. Zero and negative counts yield canonical Empty after evaluating both operands. Test singleton at Integer maximum and an overflowing demanded neighbour against the pinned Integer runtime behavior and the original iterator's timing. | M73. Use the original measure branch, Measure owner and checked `Range<Integer>\|[]` result. |
| **M75 — bounded Range collection operations** | On a descending Span and an ascending Measure, check size, indexing, reversed and span/measure slices through `Range<Integer>`. Show a bounded slice can flow into the view and stable-sort pipeline. Check inherited versus overridden dispatch, empty slices, extreme indexes and overflow at the original operation. | M73–M74. Add the required methods by body and physical owner. Defer arbitrary Enumerable, general Range containment and stepping. |
| **M76 — fixed listed Tuple and positional reads** | Evaluate `[1, "one"]` once in source order and read the first and second entries as Integer and String. Include an effectful nullable position, size, last and the canonical empty tuple. Verify that invalid typed positions still receive checker diagnostics. | Owner-closure checkpoint after M75. Support the checked fixed shape with audited pinned JVM native behavior and private Fenix storage. Defer variadic tuple types, general destructuring and reification. |
| **M77 — Tuple tails, transport and iteration** | Return `[Integer, String?]` through a typed helper, obtain `[String?]` from `rest`, and traverse a widened sequence twice while preserving null and position order. Check empty tail, first/last and in-range and out-of-range dynamic indexing. | M76. Prove positional recovery through locals, parameters and results and correct dispatch through widened Sequence and Iterable. |
| **M78 — leading element and one final spread** | Execute `[0, *pair]` for a fixed tuple tail and `[0, *xs]` for an admitted materialized sequence or view tail. Check one evaluation of the head and tail, precise heads, exact tail semantics where applicable and order on replay. | M67–M77. Admit this listed-prefix/final-spread shape and the corresponding original Sequence.withLeading path. Defer arbitrary argument spread, variadic call ABI and open-tail shape algebra. |
| **M79 — tuple conversion** | Convert a supported nonempty sequence or view via `tuple()`, then read its head and traverse its tail in saved order. Include nullable and reference elements and a Tuple receiver, checking the pinned conversion/identity rule selected by each owner. | M76–M78. Trace the exact Sequence, Tuple and native array conversion paths first. The milestone is limited to admitted nonempty receivers and conversion dependencies. Tuple slicing, append, serialization and a standalone Tuple runtime ABI remain open. |

## Dispatch and completion checkpoints

Before M67, establish how lowering tracks possible physical owners through
arguments, results, unions, widened receivers and retained methods. Use the
checked slot and actual owner to select the original body. A well-typed call
that can reach an unsupported owner must fail with a located JVM diagnostic
before publishing an application. An unrelated use of a supported M65 slot
must still work in the same program. If that distinction cannot be established
conservatively for a transport path, limit the newly admitted transport and
reassess before opening it. Audit logical `nonempty` and `is [E+]` tests
that currently discriminate only ArraySequence. Preserve exact physical
checks wherever a body requires ArraySequence storage. Current implementation seams are
`VerifiedSequences`, `ScalarLowering` (including sequence slot selection and
`addSequenceObjects`), `ScalarIr` and `JavaEmitter`.

The investigator's production-checker declaration survey resolved both views'
two-ended span to their own overrides, trim to Sequential, predicate index
searches to List, and collect and sort to Sequence. Subsequence owns its
tail getters and sublist. Reverse inherits those from Sequence and owns
reversed. Use these as dispatch assertions alongside behavioral oracles.
Other inherited operations, such as reductions on the new owners, require
their own admission evidence before widening support.

After M72, start with the saved sequence `{9,0,4,null,7,0,8}.sequence()`.
Save `rest.exceptLast.reversed` as a view and check that its `trim(zero)`
yields 7, null, 4. Collect on the saved view with a projection that prints
each input and substitutes -1 for null. Reverse the projected sequence and
sort that view ascending. Check projection output 0, 7, -1, 4, 0 followed
by sorted output -1, 0, 0, 4, 7. Traverse the saved view and original afterwards. Verify
their original orders. Include an out-of-window Subsequence span probe.
The original body chooses direction before translating and clamping its
endpoints, so a generic clipping algorithm can change the result.
Before M73, settle the Span arithmetic and overflow oracle from
original Span and pinned native Integer source. Before M76, settle private
Tuple storage and logical shape recovery against original Tuple declarations
and pinned native methods. Close the batch with a composed program that
saves `3..1`, slices or reverses it, passes the result through a sequence
helper, and builds and consumes a heterogeneous tuple with a final spread.
For example, pass `(3..1).reversed[0..1]` to a helper taking `Integer[]`,
save the result, and traverse `["range", *saved]`. The expected output
is range, 1, 2 on separate lines. Check exact stdout, empty stderr and exit 0
in class-directory and JAR launches, including explicit local runtime linkage.

Keep original Ceylon sources byte-for-byte, record newly executed original
bodies and native adaptations separately, and use the sibling checkout only
as pinned reference material. Preserve the public library API and the
standalone JDK 25 build. There is no dependency on a legacy installation or
automatic module resolution.

Use the existing `StreamProtocolTest`, `StreamCompilerTest` and CLI behavior
families where applicable. Run focused checks during edits and one applicable
fresh offline completion command per frozen milestone. M65 passed 425 tests
in 472.2278888 seconds, about 128 seconds below the per-candidate limit.
Treat that as baseline evidence and record fresh timing and coverage for
each candidate before independent review. See [development validation](../docs/usage/development-feedback.md)
and [M65 closure](../docs/history/milestone-65-sequence-sort.md#2026-11-20-milestone-and-batch-closure).

## Planning evidence

On Temurin 25.0.4.1, the staged CLI checked separate Subsequence, Reverse,
saved Span, saved Measure and fixed Tuple samples. The checker inferred
`Integer[]` for the tail, `[Integer+]` for reversal, `Range<Integer>` for
Span and `[]|Range<Integer>` for Measure. It checked the Tuple's second item
as String. Compile exited 1 with a located error and no application output
for each sample. The two view probes failed at the member expression,
the two range probes at RangeOp and SegmentOp, and the tuple probe at its
fixed type and nonempty literal. The control `for (x in 3..1) { print(x); }`
compiled and printed 3, 2, 1 under `--limit-modules java.base`.

Probe inputs are in ignored `build/m65-batch-planning/`. Commands used
`java --class-path 'cli/build/parser/lib/*' cli/typecheck.java --types <source>`
and `java --class-path 'cli/build/parser/lib/*' cli/compile.java --out <out> --entry run <source>`.
The control used `java --limit-modules java.base -cp build/m65-batch-planning/control-out/classes org.eclipse.ceylon.fenix.generated.Program`.
The dependency and owner analysis comes from source inspection. Proposed new
runtime behavior has no execution evidence yet.

The investigator separately checked and compiled a lazy take/skip example
and confirmed the same frontend-success/backend-rejection boundary. A
materialized nullable slice control compiled and printed -1 and 3 under
`--limit-modules java.base`, using -1 as the null sentinel.
The composed Range/spread example also typechecked, with
`[String, Integer*]` for the combined value and Integer for items of its tail.
