# M123–M126 fixed-pair search and projection batch

Proposed 2026-11-22 against M122 at `acef1277dc4cdfd76bea1e234ceac7083252412d`.
The user approved the batch on 2026-11-22, including in-scope implementation,
independent review and one local closure commit per successful milestone.
The four milestones closed on 2026-11-22. The standalone capstone
matched the six-line oracle in all four launch modes. The final
offline suite passed 573 fresh tests in 586.7772678 seconds.
[Batch closure and reassessment](../docs/history/milestone-126-unzip-pairs.md#2026-11-22-batch-closure-and-reassessment)

## Goal and route

Extend executable Ceylon source compatibility on JDK 25 by letting an
application search two streams for a matching row, distinguish an absent row
from a present row containing null, and split a stream of rows into independently
replayable columns. Batch exit runs the original `zipPairs`, `findPair`,
`Iterable.map` and `unzipPairs` in one application. Preserve the pinned library
source and public API. Keep the representation application-private.

| Stage | Exit evidence |
| --- | --- |
| M123–M124, optional row and search | A typed helper and the original search return the same checked row shapes, including a present row containing a null value and an absent row. |
| M125–M126, projection and composition | Original map projects exact columns. Original unzip preserves both columns' checked absence and cursor independence. The complete pipeline runs through the packaged CLI. |

Pair materialization would add reusable snapshots. A staged probe of
`zipPairs({"a","b"},{1,2,3}).sequence()` hit both receiver-use and
element-admission guards. Its route requires Array and ArraySequence
ownership and dispatch work in addition to fixed-pair transport. Keep it
for a later batch. Separate compilation is the higher-leverage architecture
checkpoint for standalone library reuse. The M122 reassessment records private
carriers and the earlier dependency-intake rejection. Revisit it with a bounded
two-compilation experiment for exported callable and stream signatures, member
slots and metadata before selecting a shared ABI. The longer-term roadmap
remains the original mixed-source library and complete language semantics,
with independent build, linking and source-compatibility evidence.

## Milestones and acceptance

| Milestone | Executable acceptance and regressions | Prerequisite |
| --- | --- | --- |
| M123 — optional fixed-pair transport | A direct typed identity helper passes `["chosen",2]`, `[2,null]` and outer `null` in the corresponding exact signatures. An immutable local narrows with positive `exists`, then flat `let` prints the two positions. The nullable numeric case prints `2`, `missing reading`, and `no pair` across present and absent cases. Check one evaluation, exact checked positions, and a located rejection for an unsupported optional shape. | M99/M110 fixed-pair lowering and existing positive exists |
| M124 — original `findPair` | Search `{1,2,3}` and `{10,null,30}` for the first left value equal to 2. Print `2` and `missing reading`. Search String and Integer columns for `"chosen"` and print the matching row. Check no match, empty and unequal inputs in both orders, left-before-right pulls, no predicate call on exhaustion, no pulls after a match, and one argument evaluation. Retain a located rejection for an unsupported call shape. | M123 and M100–M104 paired iteration and predicates |
| M125 — original map from fixed pairs | Save `zipPairs({"first","chosen"},{1,2,3})`, map it with `([String,Integer] row) => row[0]` and its position-1 counterpart. Print `first`, `chosen` and `1`, `2` from the two views. Check exact String/Integer results, Null/Nothing absence, no pulls during construction, and interleaved cursor replay. Preserve M120 Entry dispatch and reject unsupported pair map signatures. | M108/M110 fixed-pair streams and M120 original map specialization |
| M126 — original `unzipPairs` and packaged capstone | Replace the two direct maps with the original `unzipPairs` call, bind both views with `let`, and execute the capstone below. Verify exact position types, nonempty and possibly empty results, independence of cursors, replay of one column before touching the other, and one evaluation of the upstream argument. Check source identity and source maps for the original owner and map calls and reject unsupported shapes or escaping function values. | M124–M125 and M121–M122 projected-view pair transport |

Limit search and optional transport to `[String,Integer]` and
`[Integer,Integer?]`, and projection to `[String,Integer]` streams on
owners using the original lazy map default. Keep existing Entry projection,
fixed-pair traversal and scalar-pair semantics covered. Exclude negated
`exists`, arbitrary tuple unions and shapes, nested/rest patterns, stored
callable values for the new paths, new eager owners, widening `zipPairs`
inputs, general `zip`/`unzip`, pair materialization and cross-artifact ABI.
Unsupported checked shapes must fail with a located JVM diagnostic, exit 1
and leave a fresh output path absent.

## Batch exit program

~~~ceylon
shared void run() {
    value records = zipPairs({"first","chosen","last"},{1,2,3,4});
    let ([labels, readings] = unzipPairs(records));
    value match = findPair(labels, readings,
        (String label, Integer reading) => label == "chosen");
    if (exists match) {
        let ([label, reading] = match);
        print(label);
        print(reading);
    }
    value miss = findPair(labels, readings,
        (String label, Integer reading) => label == "absent");
    if (exists miss) { print("unexpected match"); }
    else { print("no pair"); }
    for (label in labels) { print(label); }
}
~~~

Expected stdout is `chosen, 2, no pair, first, chosen, last`, one item
per line, with empty stderr and exit 0 under `--limit-modules java.base`
in embedded and explicitly linked class directories and executable JARs.
The nullable case remains independently covered in M123–M124.

## Investigation and handoff

On Temurin 25.0.4.1, use
`java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types $src`
and `java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out $out $src`.
The staged checker accepted the capstone and inferred `{[String,Integer]+}`,
`{String+}`, `{Integer+}` and `[String,Integer]?` at the relevant boundaries.
The backend rejected the pair-of-stream positions and passing the fixed-pair
stream to `unzipPairs`. Direct positional maps checked with String and
Integer results and failed at the pair-stream consumer and fixed-Tuple callback
guards. The optional numeric helper and original numeric search probes checked
and failed at optional fixed-Tuple lowering. Each negative compilation exited 1
and left fresh output absent. As a control, traversal of
`zipPairs({"north","south","west"},{10,20})` compiled and ran with
`--limit-modules java.base`, printing `north, 10, south, 20` on separate lines.
The capstone oracle is derived from the source.

The bundled sources matched the upstream Git blobs at
`060c4faecbcf0f334565832354683b4bb1d31e2c41`. The checked files were
`pairs.ceylon`, `unzip.ceylon`, `Iterable.ceylon` and `zip.ceylon`.

Start M123 in `ScalarLowering` where checked fixed shapes and argument/result
admission meet `existsCapture` and flat-let lowering. Evaluate reuse of
`ScalarIr.OptionalReference` over `FIXED_TUPLE` and the existing null test in
the emitter. The erased JVM carrier cannot establish positional compatibility
on its own. Validate the exact logical pair at each admitted boundary, and
retain distinct outer-null and nullable-element semantics. Use a typed
`Integer?` parameter to construct the numeric test row with the exact
checked nullable second position.

For M124, trace `VerifiedLanguageFunction` and paired specialization in
`ScalarLowering`. Pin the original `findPair` declaration in `pairs.ceylon`
and lower its checked loop, conditional Tuple construction and null return.
Its short-circuit loop can consume an unmatched left element when the right
side ends first. Check the actual pull order, including that case.

For M125–M126, trace fixed-pair stream-use admission, original map owner
selection, typed positional reads, and projected stream and Tuple shape
checks in `ScalarLowering` and `SequenceViewUses`. Reuse exact, owner-checked
adapter paths where they fit. The M122 projection tuple gate currently
specializes Integer and nullable String for Entry projections. Extend
its exact positional checks alongside the direct pair-map path. The original
`unzipPairs` body in `unzip.ceylon` invokes original map twice using index
0 and index 1. Check that the bounded use analysis admits the verified map
receiver and allows the destructured views to reach the original `findPair`
without allowing unsupported escapes through widened locals or helpers.
Verify declaration identities and pinned source bytes and
cover missing, changed or swapped selected declarations in the existing
checker capability tests.

Extend `StreamCompilerTest`, existing checker capability tests and the
relevant packaged CLI test in `CompileCommandTest`. Reuse focused fixtures and
test runs where previous assertions remain independently observable. Follow the
[development guide](../docs/usage/development-feedback.md) for one timed
completion run per frozen milestone. M122 passed 565 fresh tests in
584.0591633 seconds, leaving 15.9408367 seconds. At that baseline four
completion runs take about 39 minutes before any review or retries. Keep required
coverage, diagnose stalls before rescheduling, and leave an over-budget milestone
open if its necessary coverage still exceeds the limit.

On approval, finalize M123 against the current baseline and carry its evidence
into M124. Reassess at the search checkpoint before starting M125. Each
milestone closes after independent review and one local closure commit.
Have new evidence on scope, ownership or validation cost drive any material
change to the route, and obtain approval for the change before implementation.
