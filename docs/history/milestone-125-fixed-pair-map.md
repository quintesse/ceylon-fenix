# M125 original map over fixed pairs

## 2026-11-22 implementation

The [approved M125 scope](../../specs/jvm-fixed-pair-search-and-projection-proposal.md#milestones-and-acceptance)
starts from M124 at `3a0fb50e9cbfb7d52a1d3898c586d05c8e079c3a`.
An exact Iterable of `[String,Integer]` can call the checked original
lazy `Iterable.map` member with a typed unary lambda that reads its
own parameter's first or second position. The callback adapter uses
the existing Tuple index and the existing erased map dispatch.
The declared element result and the receiver's Null or Nothing
absence are checked before the call lowers. M120's Entry projection
uses the same original map dispatch with its established callback
validation.

The fixed-pair use proof permits a direct original map call.
It preserves existing traversal and direct-helper transport and
rejects a saved map member. The adapter rejects a stored callback,
a computed expression, an index outside the two positions, and a
widened signature. The existing producer checks still reject eager
Singleton and source-defined pair stream owners.

The bundled `Iterable.ceylon` and staged checker JAR resource match
upstream `language/src/ceylon/language/Iterable.ceylon` at
`060c4faecbcf0f334565832354683b4bb1d31e2c41`. Git blob
`c7384fb54533d990e18bf797639e3d51556f03b2` has 71,556 bytes and
SHA-256 `444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`.
The sibling checkout supplied comparison bytes. Building and running
use the repository resource.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :cli:prepareCompiler :cli:testClasses :jvm:test --tests '*StreamCompilerTest.originalMapProjectsFixedPairs*' --tests '*StreamCompilerTest.originalFixedPairMap*' --tests '*StreamCompilerTest.originalMapProjectsEntries*' --tests '*StreamCompilerTest.originalEntryMap*' --tests '*StreamCompilerTest.projectedStreamPair*' --tests '*StreamCompilerTest.fixedPairStreams*' --tests '*StreamCompilerTest.zipPairs*' --tests '*StreamCompilerTest.findPair*' --offline --console=plain
python build/m125/oracle.py
~~~

All 12 focused tests passed. The
[execution fixture](../../jvm/src/test/resources/programs/streams/fixed-pair-map.ceylon)
produced a 33-line trace under `--limit-modules java.base`. Neither
constructing the views nor opening their cursors pulled a source
element. Alternating cursor pulls produced `first`, `1`, `chosen`,
and `2`. Each view replayed independently. The possibly empty views
exhausted without pulling values. The JVM test confirms the original
map producer at `Iterable.ceylon:409` and inspects the runtime
absence marker for a nonempty and a possibly empty view.

The staged checker reports `{String+}` and `{Integer+}` for the
projections of the nonempty pair stream, and `{String*}` and
`{Integer*}` for the possibly empty stream. The compiled CLI
program ran with exit 0 and empty stderr. A computed callback
reported a located JVM error at line 1, column 45, exited 1
and left fresh output absent. Captures and provenance are in
`build/m125/oracle/`.

## 2026-11-22 frozen candidate and completion

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, the PowerShell stopwatch recorded **588.0455463
seconds** through exit 0, 11.9544537 seconds under the limit.
All three tasks executed freshly. All **571 tests** passed with
zero failures, errors or skips. The CLI, JVM and checker totals
were 57, 349 and 165. The two new JVM tests extend the 569 previous
test identifiers.

Both 558-input manifests match SHA-256
`1d0dcbfe58e739ef6d0ab07350506274a579079a19838117cb71bf606a340093`.
The wrapper timing, copied XML, matching manifests, input and test
deltas, staged execution and timing comparison are in `build/m125/`.
`git diff --check` passed.

## 2026-11-22 independent review round 1

**CHANGES REQUIRED.** Review independently matched the live inventory
and all 558 hashes against both manifests at SHA-256
`1d0dcbfe58e739ef6d0ab07350506274a579079a19838117cb71bf606a340093`.
The CLI, JVM and checker tests executed freshly. The XML contained 571
distinct cases with zero failures, errors or skips, preserving all
569 M124 cases. The wrapper exited 0 in 588.0455463 seconds.

Review reproduced the entire 33-line staged fixture and source map.
The bundled and staged Iterable source matched the pinned upstream
blob. A listed pair stream also constructed a lazy view and replayed
its values on two traversals under `--limit-modules java.base`. The
staged checker accepted each negative probe. The compiler rejected
a source-defined default owner, a Singleton returned through a typed
helper, widened element and callback types, and a callback reading a
separate row. Each rejection included a location and exited 1 with
fresh output absent.

Canonical Empty crosses a typed helper boundary and reaches the new
fixed-pair projection. In `build/m125/review1/empty-owner.ceylon`,
`{[String,Integer]*} none() => empty;` feeds `rows.map(([String,Integer]
row) => row[0])`. The staged checker and compiler exit 0, and the
program prints `empty`. Generated Java calls the map slot virtually on
`$emptySequence`. That owner overrides the slot and returns itself,
matching the original `Empty.ceylon:140–141`. The positive fixture
with an empty `zipPairs` input still maps on the original lazy wrapper.

The approved scope requires original lazy default dispatch at the
projection receiver. Prove receiver ownership across the existing
immutable-local and direct-helper transport, and reject a possible
Empty override at the map site. Keep Empty traversal and other
established uses covered. Add the helper reproduction to the rejection
coverage and verify the empty `zipPairs` input still works. Probe
sources, command captures and verification are in `build/m125/review1/`.

## 2026-11-22 round 1 correction

The projection now proves which owners can reach each receiver
through immutable initializers and direct helper arguments and returns.
Listed pair producers and the verified `zipPairs` wrapper provide
the original lazy default. That wrapper remains the owner when one of
its source streams is empty. Canonical Empty cannot pass the projection
proof. The existing traversal path still admits it.

The same 12 focused cases passed after current CLI staging. The
positive fixture now traverses an Empty returned by a typed helper
and passes a nonempty wrapper through nested identity helpers. The
negative fixture exercises Empty hidden by a typed local and helper,
forwarded through a parameter, and returned by one branch of a helper.
The reviewer's exact source checks successfully, then reports a JVM
diagnostic at line 4, column 19 and exits 1 with fresh output absent.
The revised 34-line positive trace and staged rejection captures
are in `build/m125/revised/oracle/`.

## 2026-11-22 corrected frozen candidate and completion

The corrected candidate passed the same offline suite in
**585.9933992 seconds** through exit 0, 14.0066008 seconds below
the limit. All three test tasks executed freshly and passed
**571 tests** (57 CLI, 349 JVM and 165 checker) with zero failures,
errors or skips. Test identifiers match the first candidate.

Both 558-input manifests match SHA-256
`6e6ec4ca9eec40ae48aeaeb38aa257d974be6c890424d2172e8badb9fdbf2bb3`.
The wrapper timing, matching manifests, copied XML, coverage
comparison and staged owner probes are in `build/m125/revised/`.
`git diff --check` passed.

## 2026-11-22 independent review round 2

**APPROVED.** Review checked the live inventory and independently
recalculated all 558 input hashes against both revised manifests at
SHA-256 `6e6ec4ca9eec40ae48aeaeb38aa257d974be6c890424d2172e8badb9fdbf2bb3`.
The wrapper exited 0 after 585.9933992 seconds. All three test tasks
executed and their XML contained 571 distinct cases with zero failures,
errors or skips. All 569 M124 cases remain, with two M125 additions.

The original Empty reproduction now exits 1 at the map call with a
located original-default diagnostic and fresh output absent. A helper
invoked with an admitted `zipPairs` wrapper and with an Empty relayed
through a typed local and another helper also rejects at the map site.
The same projection shape ran through a block-bodied forwarding helper
and immutable aliases with a listed pair stream, an imported alias for
`zipPairs`, and an empty `zipPairs` wrapper. Bare Empty traversal still
ran in an application with a supported fixed-pair projection.

The staged fixture produced the revised 34-line trace with exit 0 and
empty stderr under `--limit-modules java.base`. Review confirmed the
original `Iterable.ceylon:409` source mapping and pinned source bytes.
Probe sources, command captures and suite verification are in
`build/m125/review2/`.

## 2026-11-22 closure

M125 closed after independent round 2 approval. The working and staged
implementation inputs match the reviewed 558-input manifest. Both
exact positional projections execute the original lazy default over
verified owners. The 571-test suite passed in 585.9933992 seconds.
M126 proceeds with composition through original `unzipPairs` and the
packaged batch program.
