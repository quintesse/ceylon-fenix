# M120 original Iterable map projections from Entry

## 2026-11-22 implementation

[Approved M120 scope](../../specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance)
starts from M119 at `1fa14c62e20af0b9a7cfa4285e58fa44d081192e`.
A direct call to the original Iterable map accepts a closed original
Entry key or item subject to the exact checked receiver, callback
and result types. The result keeps the receiver's checked absence.
The existing erased callback ABI adapts the closed member getter
to the original generic map slot.

The unchanged comprehension in `Iterable.ceylon:409` captures the
upstream owner and adapter. It opens the source at iterator creation
and reads the original stored member after each successful pull.
Listed Entry streams, the original zipEntries result and the
original indexed result exercise that default. The exact receiver and
producer checks retain the existing source-owner and eager Singleton
boundaries. Tuple transport and unzipEntries remain M121 and M122.

The map source and checked comprehension verifier were already
retained in M35. No original library source changed for M120.
The bundled `Iterable.ceylon` matches upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c41` Git blob
`c7384fb54533d990e18bf797639e3d51556f03b2`.
The hash and size are in `build/m120/original-iterable.json`.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.originalMapProjectsEntries*' --tests '*StreamCompilerTest.originalEntryMap*' --tests '*StreamCompilerTest.originalEntryMemberReferences*' --tests '*StreamCompilerTest.originalAlgorithmsAndDefaultsExecuteWithOriginalMaps*' --tests '*StreamCompilerTest.indexedDispatch*' --tests '*StreamCompilerTest.zipEntries*' :cli:test --tests '*CompileCommandTest.originalEntryProducers*' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused checks passed. The JVM fixture logs zero opens or pulls
at projection construction, two independent zip cursor opens and
stepwise pulls, and repeat traversal of nullable indexed items.
The runtime absence marker follows the nonempty and possibly empty
upstream projections. Source maps cover the original map comprehension,
zipEntries and mapPairs, indexed cursor and Entry getters. The
rejected cases report a located diagnostic with no fresh output
for variance, alternate callbacks, saved map references, the eager
Singleton owner and source-defined Entry producers and overrides.
The first run with the marker assertions caught a mismatch between
the test's source name and the existing reflection helper's expected
name. The corrected focus passed.

~~~powershell
$fixture = 'jvm/src/test/resources/programs/streams/entry-map.ceylon'
java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types $fixture
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out build/m120/staged $fixture
java --limit-modules java.base -cp build/m120/staged/classes org.eclipse.ceylon.fenix.generated.Program
~~~

All staged commands exited 0. The application produced the
34-line oracle with empty stderr. Its captures and source map
are in `build/m120/`. A separate probe passed a canonical Empty
through a checked Entry stream. It retained its original Empty map
dispatch and exhausted immediately. The default-body and lazy
cursor evidence above uses listed, zipEntries and indexed owners.

## 2026-11-22 frozen candidate and completion

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

On Windows 11 Pro 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, the PowerShell stopwatch recorded **578.179413
seconds** through wrapper exit 0. This leaves 21.820587 seconds
under the 600-second limit. The freshly executed CLI, JVM and
typechecker tasks passed **563 tests** with zero failures, errors
or skips. The tasks ran 57, 341 and 165 tests respectively.

Both 551-input manifests match SHA-256
`f62e13198d64b8c8398426103112b2848405321fc4506836071e61233a1e0ebb`.
The two added JVM cases cover the original map projection and its
admission boundaries. All prior test identifiers remain. Wrapper
timing, manifests, copied XML and deltas are in `build/m120/`.
The working inputs match the frozen manifest and
`git -c core.whitespace=cr-at-eol diff --check` passed.
The candidate is ready for independent review.

## 2026-11-22 independent review round 1 and correction

**CHANGES REQUIRED.** The reviewer found that the compiler rejected
the direct nullable literal chain
`{"left",null,"right"}.indexed.map(Entry<Integer,String?>.item)`
while accepting the same projection through a saved indexed value.
Both forms typechecked, and the rejected compilation left the fresh
output absent. The round 1 probes are preserved in
`build/m120/review-round-1/`.

The callable comparison now validates both required unary signatures
and compares the exact Entry input and scalar result separately.
It recognizes the equivalent singleton-null spelling and preserves the
original member and qualifier identity checks. The tests exercise
both direct and saved forms. The focused Entry construction,
references, projections and packaged producer cases passed again.
The unchanged review probes each typechecked, compiled and ran
under `--limit-modules java.base`, printing `left`, `none`,
and `right` with empty stderr. Results are in
`build/m120/revised/probes.json`.

## 2026-11-22 corrected frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **584.1131104
seconds**. It passed **563 tests**, including 57 CLI, 341 JVM and
165 checker cases, with zero failures, errors or skips. Both direct
and saved nullable projections are covered by the existing projection
test identifier.

Both 551-input manifests match SHA-256
`2b74ea7fd16a666399559878d82fc10c19527fd1679d9f332131a72a29d2ce35`.
The wrapper log, copied XML, input and test deltas, and staged review
reproductions are in `build/m120/revised/`. The first candidate
evidence remains in `build/m120/`.
[Completion command and environment](development-feedback.md#2026-11-22-m120-nullable-chain-correction-offline-completion)

## 2026-11-22 independent review round 2 and closure

**APPROVED.** The reviewer matched all 551 corrected inputs and
confirmed 563 fresh tests in 584.1131104 seconds. The independent
probes reran both nullable forms and checked the exact callback and
receiver boundaries. Results are in
`build/m120/review-round-2/probes.json`.

M120 is closed within the approved original projection scope. The
batch proceeds to typed Tuple transport of both views in M121.
