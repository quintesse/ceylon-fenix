# M113 listed Entry streams

## 2026-11-22 implementation

[Approved M113 scope](../../specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance)
starts from M112 at `3a4594d6801334aae035d57caafe10316cf43a0e`.
Listed streams preserve the checked Entry element type and absence
through direct helpers and immutable locals. Ordinary loop variables
can read the original stored members and use the original pair getter.
The shared stream use proof follows the same traversal and direct
iteration paths as fixed-pair streams.

Each listed cursor uses the existing producer lowering. Opening a
cursor defers the listed expressions until pulls, and each cursor
has an independent position. Entry kinds cross the checked next-result
slot as their own payload, so an entry with a null item remains an
element and the original Finished singleton signals exhaustion.
The listed producer can also capture a preconstructed immutable
Entry of the exact element shape.

The regression covers nonempty inputs, a checked may-empty view,
canonical Empty, early exit and replay, independently interleaved
cursors, ordered construction and nullable items. The rejection cases
cover materialization and unsupported queries, covariant and mixed
element types, comprehensions and source cursor implementations.
Keyed pattern lowering is scheduled for M114.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.*Entry*' --tests '*StreamCompilerTest.fixedPairStreams*' --tests '*StreamCompilerTest.forPair*' :cli:test --tests '*CompileCommandTest.entryNullKey*' --tests '*CompileCommandTest.pairedStreamBatchExitRunsInClassesAndExecutableJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused JVM and CLI cases passed. The staged commands were:

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types build/m113/listed.ceylon
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out build/m113/app build/m113/listed.ceylon
java --limit-modules java.base -cp build/m113/app/classes org.eclipse.ceylon.fenix.generated.Program
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out build/m113/negative build/m113/widened.ceylon
~~~

The checker reported `{<String->Integer>+}` for the nonempty helper
and `{<String->Integer>*}` for the may-empty helper. Nullable items
remained in `{<Integer->String?>*}` and `Iterator<Integer->String?>`.
Both guarded null-item pulls bound `Integer->String?`, and the
exhaustion branch bound `Finished`. Compile and launch exited 0
with empty stderr and matched all 36 lines of the replay oracle.
Checked covariance produced a JVM diagnostic at line 2, column 5,
exited 1 and left a fresh output directory absent.

The source map traces the original Entry constructor, stored members
and pair getter as well as the original Finished declarations.
The bundled `Entry.ceylon` and `Finished.ceylon` Git blobs match
`a956968d9961cc3cbf4dd978c3038fda010662cd` and
`f81960dc8927302a29be0987ab135297221b4aa9` at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c41`. No original source
adaptations were needed. The sibling checkout supplied the Git
blob comparison. Build and execution use bundled classpath resources.
Commands, source mappings and captured results are in `build/m113/`.

## 2026-11-22 initial completion and diagnostic correction

The first frozen offline wrapper exited 1 in **560.1408324 seconds**.
It executed 549 fresh tests. One JVM assertion failed, and the other
548 tests passed with zero errors or skips. The 542 before and after
inputs matched SHA-256
`775c2f8ebd59528841ea66ca4af1123fb0b666acb7ca559e9be9aa92cd778b3a`.

The existing `zipPairsAdmitsOnlyTheVerifiedTupleCallbackAndOrderedDomains`
case expected `zipEntries` to fail through the unsupported Entry type.
M113 admits that stream element type. The call still fails at the
direct callable boundary, with a located unsupported diagnostic at
line 1, column 14 in the batched source. The assertion now expects
that diagnostic and retains the original source case, severity,
location and absent-output checks. The original wrapper log and
copied failure XML are under `build/m113/`.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.*Entry*' --tests '*StreamCompilerTest.fixedPairStreams*' --tests '*StreamCompilerTest.forPair*' --tests '*StreamCompilerTest.zipPairs*' :cli:test --tests '*CompileCommandTest.pairedStreamBatchExitRunsInClassesAndExecutableJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out build/m113/revised/negative build/m113/revised/zip-entries.ceylon
~~~

The affected JVM and CLI families passed. The staged source launcher
reported the callable boundary at line 1, column 21, exited 1 and
left the fresh output directory absent.

## 2026-11-22 revised frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **561.5062366
seconds**. It passed **549 tests**, including 55 CLI, 329 JVM and
165 checker cases, with zero failures, errors or skips. Two new JVM
cases extend the 547 predecessor identifiers.

Both 542-input manifests match SHA-256
`af1ae69189b4398dd0c91ebd6eb470d9428e60ca1e9b038ccd5eafd59bf0629b`.
The wrapper log, timing, copied XML, input and test deltas and
corrected negative probe are in `build/m113/revised/`.
[Completion command and environment](development-feedback.md#2026-11-22-m113-revised-offline-completion)

## 2026-11-22 independent review round 1 and closure

**APPROVED.** The independent reviewer matched all 542 frozen inputs
and confirmed 549 fresh tests within the time limit. Staged probes
exercised typed cursor helpers, captured immutable Entries and nested
replay with canonical Empty. Negative probes confirmed located
rejections for covariant helper and cursor arguments, unsupported
Entry stream queries and custom producers, keyed traversal and
`zipEntries` at this scope. The bare empty enumeration retains its
existing syntax-admission diagnostic. Probe records are in
`build/m113/review-round-1/probes.json` and
`build/m113/review-round-1/nested-and-empty.json`.

M113 is closed under the approved batch. M114 starts from this closure
with keyed traversal of the admitted Entry stream shapes.
