# M121 checked Tuple transport for Entry projections

## 2026-11-22 implementation

[Approved M121 scope](../../specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance)
starts from M120 at `8ffc9988005a80d79fd24699d4a665a9a11ca2c4`.
The existing fixed Tuple carrier holds two original map projections in
the checked order. The first position is an Integer stream from the
Entry key and the second is a nullable String stream from the Entry
item. Each position retains its own checked absence. The recognized
nullable spelling is the same one used by the M120 projection.

A direct typed helper can return or forward the pair. The existing
two-name Tuple let saves the RHS once and binds the two stream
references without opening either view. The use proof tracks each
bound view independently through immutable locals, exact direct helpers
and traversal. A Tuple containing unrelated stream expressions, wider
position types or different member roles is outside the admitted
shape. Original unzipEntries remains the M122 scope.

The implementation retains the existing original Entry and
Iterable source and source-map paths. No original Ceylon library
source changed.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.projectedStreamPair*' --tests '*StreamCompilerTest.tupleLet*' --tests '*StreamCompilerTest.tupleSplit*' --tests '*StreamCompilerTest.originalMapProjectsEntries*' --tests '*StreamCompilerTest.originalEntryPair*' :typechecker:test --tests '*StreamProtocolTest.immutableTupleLet*' :cli:test --tests '*CompileCommandTest.originalEntryProducers*' --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused checks passed. The [fixture](../../jvm/src/test/resources/programs/streams/projected-stream-pair.ceylon)
prints once from the pair helper and then records both view bindings
before the first cursor opens. Interleaved pulls advance separate
indices, retain the null item and let one view replay the upstream
without touching the other cursor. An independently empty key stream
coexists with a nonempty nullable item stream in the same pair. A
second constructor exercises the direct chained nullable spelling.

The negative batch reports located unsupported diagnostics and no
fresh output for unrelated tuple operands, the wrong member position,
widened pair absence, direct Tuple property reads and materialization
or queries through the extracted views. Existing scalar and
sequence-valued Tuple let cases also passed.

~~~powershell
$fixture = 'jvm/src/test/resources/programs/streams/projected-stream-pair.ceylon'
java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types $fixture
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out build/m121/staged $fixture
java --limit-modules java.base -cp build/m121/staged/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The staged checker reported `{Integer+}` and `{String?+}` for the
two nonempty positions, and `{Integer*}` and `{String?+}` for the
mixed-absence pair. The staged compiler and generated program
exited 0, and the 39-line oracle matched with empty stderr. The
staged captures and source map are in `build/m121/`.

## 2026-11-22 frozen candidate and completion

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

On Windows 11 Pro 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS and
Gradle 9.2.1, the PowerShell stopwatch recorded **587.7186552
seconds** through wrapper exit 0. This leaves 12.2813448 seconds
under the 600-second limit. The freshly executed CLI, JVM and
typechecker tasks passed **565 tests** with zero failures, errors
or skips. The tasks ran 57, 343 and 165 tests respectively.

Both 552-input manifests match SHA-256
`7d776b82400709235575dea49de7569563ef54e228fa2a684dddb431b6046ad1`.
Two added JVM cases cover the fixed-pair transport and its bounds.
All prior test identifiers remain. Wrapper timing, manifests,
copied XML and deltas are in `build/m121/`. The working inputs
match the frozen manifest and
`git -c core.whitespace=cr-at-eol diff --check` passed.
The candidate is ready for independent review.

## 2026-11-22 independent review round 1 and closure

**APPROVED.** The reviewer matched all 552 inputs and verified the
565 fresh test results in 587.7186552 seconds. Independent probes
checked position types and absence, lazy replay and the exact
transport and use boundaries. Results are in
`build/m121/review-round-1/probes.json`.

M121 is closed within the approved fixed-pair transport scope. The
batch proceeds to the original unzipEntries body and capstone in M122.
