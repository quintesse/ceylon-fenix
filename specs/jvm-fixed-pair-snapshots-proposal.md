# Fixed-pair snapshots draft

Proposed 2026-11-22 against closed M126 at `b1e3d2e2e68f43e2d0196b60dff62b8299a11ba5`.
Status: deferred while [R2 closure](r2-closure-roadmap.md) is the priority.
The draft describes eleven runnable checkpoints. Recheck their scope and
prerequisites before seeking approval after R2.

## Goal and roadmap

Revive and modernize Ceylon on JDK 25. Measure progress through executable
source compatibility, original library bodies exercised through supported
entry points, and reproducible offline applications with explicit local
dependencies. The long-term exit is language and `ceylon.language` source
compatibility, including building the mixed-source library and consuming it
from independently compiled applications. Preserve the pinned library sources
and Ceylon-facing API.

| Stage | Exit evidence |
| --- | --- |
| Reusable snapshots | Freeze a lazy zipped stream into the checked Sequence type. An application can reread rows, distinguish an empty snapshot or absent lookup from a present row, and pass a snapshot through a typed helper. |
| Window and ordering | Traverse a forward window, a reversed view and an inclusive descending slice through the original owners. Reuse the source snapshot afterward. |
| Query and project | Run the original lazy filter, eager select and collect, and unzip a saved snapshot in a packaged application. Preserve the checked absence and cursor behavior of both scalar columns. |
| Later, separately compiled collections and broader source compatibility | A two-compilation experiment should establish binary intake and the minimum metadata and callable/stream/member contracts before selecting a shared ABI. Standalone library build and compatibility evidence follow that decision. |

## Checkpoints and acceptance

The examples below use exact `[String,Integer]` rows, with input made from
`zipPairs({"north","south","west"},{10,20,30,40})` unless an empty variant is
specified. Exercise exact checked types as well as actual runtime values.

| Checkpoint | Executable acceptance and regressions | Prerequisites |
| --- | --- | --- |
| construct and traverse a row Array | `Array(records)` saves three rows in order, and two traversals recover the same positions without rereading the input. Empty or unequal inputs keep ordinary pair exhaustion behavior. Check one constructor argument evaluation, one source drain and independent Array cursors. Reject a widened or unsupported element shape. | M108/M110 paired traversal and M47 Array construction |
| freeze a row Array | `Array(records).sequence()` returns an ArraySequence for data and canonical Empty for an empty Array. Read the result through a typed `[String,Integer][]` helper. Verify the existing native snapshot copy path, the original ArraySequence nonempty assertion and the Empty/Sequence identity paths for a repeated `.sequence()`. | Row Array construction and M48 native Array snapshot |
| original Iterable.sequence for rows | `records.sequence()` executes the original body and gives `[[String,Integer]+]` for nonempty input and `[String,Integer][]` for maybe-empty input. Verify the original absence assertion, canonical Empty, one eager drain, and two reads without source pulls. Prove owner identity before dispatch. | Row Array construction and snapshots, plus M49 original Iterable.sequence |
| saved row navigation | Read `snapshot.first`, `snapshot.last`, and `snapshot.getFromFirst(index)` through exact checked helpers. Consume successful reads through existing optional-row narrowing. Verify indices `-1`, `0`, last and past-end, and absence on Empty. Preserve row position types and established scalar lookup semantics. | Original row materialization and M123 optional fixed-pair transport |
| measured windows | `snapshot.measure(1,2)` prints south/20 and west/30. Exercise left and right clipping, zero length, and a window wholly outside the source. Verify original ArraySequence and Empty dispatch and preservation of the input snapshot. | Original row materialization, row navigation and existing ArraySequence measure |
| inclusive directional slices | `snapshot.span(2,0)` prints west/30, south/20 and north/10. Test ascending and descending endpoints, clipping, out-of-range Empty, and a saved result passed to a helper. Retain ArraySequence owner and backing-copy proof. | Measured windows and existing ArraySequence span |
| reversed row view | `window.reversed` prints west/30 then south/20, while `window` still prints in forward order. Reverse twice and check endpoint lookup, empty view and cursor replay. Exercise original Sequence.Reverse and Empty behavior. | Row navigation, measured windows and the existing reversal view |
| original lazy row filter | Filter zipped input and a saved nonempty snapshot with `([String,Integer] row) => row[1] >= 20`. No predicate runs during view construction. Interleave two cursors, verify ordered matches and exhaustion, and test a rejecting predicate and typed Empty with no callback calls. | M125 row callback shape, Row materialization owner proof and existing Iterable.filter |
| original eager row select | `snapshot.select(([String,Integer] row) => row[1] >= 20)` saves south/20 and west/30 via the original filter and sequence calls. Verify one eager predicate pass, replay without predicate calls, an all-rejected input and canonical Empty dispatch. | Original row materialization and lazy row filter |
| original eager projection from lazy rows | `records.collect(([String,Integer] row) => row[1])` saves `[Integer+]`; a maybe-empty stream also collects String labels. Verify original default map/sequence composition, one ordered callback per row and replay without callbacks. Include empty and nonempty checked results. Keep ArraySequence/List's separate collect override outside this milestone. | M125, original row materialization and the existing scalar sequence materialization |
| unzip saved rows and package the application | `unzipPairs(snapshot)` recovers both columns with original unzip and map calls. Check independent cursors, replay and exact absence. Explicitly test the canonical Empty override path and reject unsupported owners. Package and run the program below. | M126, original row materialization, and the window, ordering, query and projection checkpoints |

Limit the new collection support to exact `[String,Integer]` rows and the
owners required by these examples. Preserve previous fixed-pair shapes and
scalar collection behavior. Exclude general nested collections, arbitrary
tuple shapes and unions, general callable storage or variance, new Array
mutators, additional collection combinators, and cross-artifact carrier
contracts. For unsupported checked shapes or unproven dispatch, assert a
located JVM diagnostic, exit 1, and no fresh output publication.

## Batch exit program

~~~ceylon
shared void run() {
    value records = zipPairs({"north","south","west"},{10,20,30,40});
    value snapshot = records.sequence();
    value window = snapshot.measure(1,2);
    for (row in window.reversed) {
        print(row[0]);
        print(row[1]);
    }
    value selected = snapshot.select(([String,Integer] row) => row[1] >= 20);
    for (row in selected) { print(row[0]); }
    value readings = records.collect(([String,Integer] row) => row[1]);
    for (reading in readings) { print(reading); }
    let ([labels, savedReadings] = unzipPairs(snapshot));
    for (label in labels) { print(label); }
    for (reading in savedReadings) { print(reading); }
}
~~~

Expected stdout is `west, 30, south, 20, south, west, 10, 20, 30, north,
south, west, 10, 20, 30`, one item per line. Require exit 0 and empty stderr
under `--limit-modules java.base` in embedded and explicitly linked class
directories and executable JARs. The oracle is derived from the source.

## Investigation and implementor handoff

The staged M126 checker and compiler ran on Temurin 25.0.4.1. From the
repository root the probe commands were:

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types $src
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out $out $src
java --limit-modules java.base -cp "$out/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

Plain traversal of `zipPairs({"a","b"},{1,2,3})` checked, compiled and ran,
printing `a, 1, b, 2` on separate lines. The checker accepted the row Array,
snapshot, select, collect, concatenate and complete capstone probes. The
backend rejected each with exit 1 and no fresh output. Array and sequence
exposed element and receiver-use guards. Select and collect exposed receiver
and fixed-Tuple callable guards in isolation. The capstone also exposed
unzip's original-map owner restriction. The capstone checker inferred
`[[String,Integer]+]`, the possibly empty measured and selected row
sequences, and nonempty String and Integer unzip outputs.

The first implementation checkpoint is the immutable local Array constructor
and iterator round trip. Trace the checked applications and row guards in
`ScalarLowering` and `SequenceViewUses.BoundedStreamUses`, then the existing
Array constructor and iterator emission in `JavaEmitter`. Reuse the private
fixed Tuple carrier for each element and distinguish it from the backing
Array and outer Sequence. Keep exact position typing at the checked boundaries.
Compare an unsupported tuple shape and scalar Array traversal before proceeding.

For snapshot dispatch, trace `VerifiedSequences`, the selected ArraySequence
members and the emitter's native Array sequence clone. The original
`Iterable.sequence()` constructs its own Array, asserts absence on the empty
branch and otherwise passes that Array to the original ArraySequence
constructor. Existing ArraySequence traversal and indexed reads delegate to the
backing Array. Preserve the pinned source and inspect source-map and native-origin
evidence for each new path. Reuse existing reversal and slice bodies with
the exact owner and backing-array proof.
Investigation matched the bundled Iterable, Array, ArraySequence, Sequence,
Sequential, List, Empty, unzip, zip and pairs source blobs to pinned upstream
revision `060c4faecbcf0f334565832354683b4bb1d31e2c41`. The upstream checkout
was used only for this provenance comparison.

For callbacks and unzip, start with the original Iterable member identity and
existing M125 row adapter. Check the actual owner through aliases, helper
parameters and returns. ArraySequence inherits lazy map and filter, while
Empty has distinct overrides. Verify each reachable branch before admitting
it. Keep stored callables and unrelated owners outside the new paths. If owner
proof needs generalizing beyond the approved cases, stop at the affected
milestone for a scope decision.

Concatenation also checked but hit variadic-call and fixed-pair receiver guards.
It would expand the invocation surface without resolving snapshot ownership.
Separate compilation addresses a higher-level reuse goal. The earlier probe
identified binary intake and private carrier/slot boundaries. Defer it to a
dedicated architectural experiment after this batch. See the
[M122 reassessment](../docs/history/milestone-122-unzip-entries.md#2026-11-22-batch-reassessment)
and [M126 reassessment](../docs/history/milestone-126-unzip-pairs.md#2026-11-22-batch-closure-and-reassessment).

## Validation and review

At M126, the accepted fresh suite had 573 passing tests and took 586.7772678 s,
leaving 13.22 s under the 600 s limit. At that pace, eleven completion runs
would take about 108 minutes, before focused probes, review and fixes. The
JVM task finished last at M126, and the CLI task finished last on corrected
M125. Treat wall time as an observed closure condition for each milestone.
Extend existing JVM cases and packaged behavior families
where their isolation and assertions remain intact. Keep the four launch
modes for the final application and use focused in-process coverage for
ordinary lowering and diagnostics. Keep the existing suite and deadlines.

Freeze and time the required offline completion command for each candidate
per the [development guide](../docs/usage/development-feedback.md). Record
test coverage, exit, environment, elapsed time and matching inputs. If a
candidate exceeds the budget, diagnose the critical path before retrying and
leave closure open while the requirement is unmet. Each accepted milestone
gets independent review and one local closure commit under batch authority
once granted. Recheck dependencies and timings at the end of each stage.
