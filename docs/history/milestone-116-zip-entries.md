# M116 original zipEntries

## 2026-11-22 implementation

[Approved M116 scope](../../specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance)
starts from M115 at `ca4d11b7e1fb3457f7a2a91abb6b877b8497497e`.
The compiler retains the original checked `zipEntries` declaration,
its call to original `mapPairs`, and its original Entry constructor
reference. Specialization applies String keys and Integer items to
that constructor reference and uses the M115 adapter.

The existing paired mapper specializes on its checked result kind
and on both input element types and absences. Entry-producing and
Tuple-producing applications can coexist in one program. Both
nonempty inputs produce a checked nonempty result. Other admitted
combinations preserve checked possible emptiness.

Opening the zip result opens both upstream cursors in source order.
The original paired conditions pull the key first and pull the
item only when a key is available. When the item stream ends first,
the key for that attempt is consumed before the Finished check
suppresses construction. A matched pair constructs a new Entry.
Each traversal opens fresh upstream cursors. The program exercises
typed Empty in each position and in both positions together.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.zipEntries*' --tests '*StreamCompilerTest.zipPairs*' --tests '*StreamCompilerTest.mapPairs*' --tests '*StreamCompilerTest.originalEntryConstructorCallback*' :typechecker:test --tests '*OriginalAndOrTest*' --tests '*StreamProtocolTest.zipPairsKeeps*' :cli:test --tests '*CompileCommandTest.entryRecordStageExit*' --tests '*CompileCommandTest.pairedStreamBatchExit*' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused checks passed. The [JVM fixture](../../jvm/src/test/resources/programs/streams/zip-entries.ceylon)
checks deferred opening, ordered pulls and exhaustion in both
asymmetric lengths, and a replay over the same saved stream.
The JVM test also opens two cursors and verifies distinct Entry
instances and a common Finished sentinel. The checker regression
covers all four input-absence combinations. The earlier negative
`zipEntries` fixture now checks the unsupported Integer-key domain,
and the same rejection family covers a direct Entry-producing
`mapPairs` callback.

~~~powershell
& build/m116/staged.ps1
~~~

The staged checker and compiler accepted the fixture. The launch under
`--limit-modules java.base` matched all 51 stdout lines and exited 0
with empty stderr. A source that names only `zipEntries` printed
`a`, `1`, `b`, `2`. The unsupported Integer-key input passed the
checker and then received a JVM diagnostic at line 1, column 21.
Compilation exited 1 and left the fresh output directory absent.

The staged source map identifies `zip.ceylon` line 32 for the
constructor callback, `pairs.ceylon` lines 45–50 for the original
cursor openings, pulls and callback call, and the original Entry
constructor and stored members. The bundled `zip.ceylon`,
`pairs.ceylon` and `Entry.ceylon` match the upstream Git blobs at
`060c4faecbcf0f334565832354683b4bb1d31e2c41`. The original source
bytes required no adaptations. The sibling checkout supplied the
Git blob comparison. Build and execution use bundled classpath
resources. Captured commands, output, maps and provenance are in
`build/m116/`.

## 2026-11-22 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **573.7757824
seconds**. It passed **555 tests**, including 56 CLI, 334 JVM and
165 checker cases, with zero failures, errors or skips. One JVM
test extends the prior 554 identifiers. Existing checker and JVM
tests also exercise the verified capability, exact absence and
the revised rejection boundary.

Both 545-input manifests match SHA-256
`2084ad664434ff1d09bb1c89125173101323e77eda82af4b26b0719c274044dd`.
The manifests include the generalized zip verifier and the
new Entry fixture. Wrapper timing, log, copied XML, input and
test deltas and staged evidence are in `build/m116/`.
[Completion command and environment](development-feedback.md#2026-11-22-m116-offline-completion)

## 2026-11-22 independent review round 1 and closure

**APPROVED.** The independent reviewer matched all 545 frozen inputs
and confirmed 555 fresh tests within the time limit. Independent
staged probes checked coexistence with Tuple zip and scalar
`mapPairs`, interleaved cursors, and the located rejection of nullable
zip items, a direct user mapper and a saved zip function. Commands
and results are in `build/m116/review-round-1/probes.json`.

M116 is closed. The batch proceeds to M117 and the original
`Iterable.indexed` default.
