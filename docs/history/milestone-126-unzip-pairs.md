# M126 original unzipPairs and the fixed-pair batch program

## 2026-11-22 implementation

The [approved M126 scope](../../specs/jvm-fixed-pair-search-and-projection-proposal.md#milestones-and-acceptance)
starts from M125 at `7f11c57fd7f7db78f22069ae043eb2c7efba4746`.
The checker selects the original `unzipPairs` declaration and verifies
both original `Iterable.map` calls and their indexed lambda bindings.
The JVM backend specializes that body for a `[String,Integer]` stream
with Null or Nothing absence. The shared input parameter is evaluated
once, then each map constructs a lazy view with the checked position
and the input's absence. The existing fixed Tuple carries those views
to the two-name `let` pattern.

The M125 provenance proof also checks the direct unzip input, including
through immutable locals and typed helpers. It admits listed producers
and verified `zipPairs` wrappers. The projected columns preserve exact
types and absence across aliases and helpers and can reach original
`findPair`. The verified unzip body supplies the new projected Tuple
construction. The prior Entry projections retain their owner, signatures
and dispatch paths.

### Original sources

The bundled and staged `unzip.ceylon`, `Iterable.ceylon`, `zip.ceylon`
and `pairs.ceylon` match their upstream Git blobs at
`060c4faecbcf0f334565832354683b4bb1d31e2c41`. The 2,394-byte
`unzip.ceylon` resource matches blob
`0dd8ef3a7080c24309ea2a589d91af361fefc609` and SHA-256
`96313238dc930f22a0db34150f7ab9b80c97d74f551b5b56571db74d92e60a02`.
The resource paths and hashes are in `build/m126/oracle/provenance.json`.
The sibling checkout supplied comparison bytes. Build and execution
use the repository resources.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :cli:prepareCompiler :jvm:test --tests '*StreamCompilerTest.originalUnzipPairs*' --tests '*StreamCompilerTest.projectedStreamPair*' --tests '*StreamCompilerTest.originalMapProjectsEntries*' --tests '*StreamCompilerTest.originalMapProjectsFixedPairs*' --tests '*StreamCompilerTest.originalFixedPairMap*' --tests '*StreamCompilerTest.findPair*' :typechecker:test --tests '*OriginalAndOrTest' :cli:test --tests '*CompileCommandTest.originalEntryProducers*' --offline --console=plain
& build/m126/oracle.ps1
python build/m126/verify-oracle.py
~~~

The 13 focused tests passed. The
[JVM fixture](../../jvm/src/test/resources/programs/streams/unzip-pairs.ceylon)
traces one argument evaluation, replays labels twice before opening
the readings view, and runs both projected columns from a possibly
empty wrapper and from a listed pair source. Grouped rejections cover
unsupported input types, stored `unzipPairs`, canonical Empty through
direct and helper transport, widened projected columns, and an
unverified Tuple constructor. The checker regression verifies map
dispatch and both positional lambda bindings and rejects mutations of
the pinned resource, including an altered `unzipPairs` index.

The standalone [batch program](../../cli/src/test/resources/programs/streams/fixed-pair-projection-batch-exit.ceylon)
matches the approved source and its [six-line oracle](../../cli/src/test/resources/programs/streams/fixed-pair-projection-batch-exit.txt)
matched in embedded classes, embedded executable JAR, linked classes
and linked executable JAR. Each mode ran under `--limit-modules java.base`
with exit 0 and empty stderr. The linked application uses local
`boxed.jar` ownership for Integer. The checker inferred `{String+}`,
`{Integer+}` and `[String,Integer]?` in the composed program.
Source maps cover the verified `unzip.ceylon` owner and projections
at lines 30, 44 and 45, the original `Iterable.ceylon:409` map
producer and the original `pairs.ceylon:88` search return.

The existing packaging case retains the 24-line producer-stage and
12-line Entry batch oracles and appends the six-line fixed-pair oracle
to the same package and launch cycle. Three staged rejections for an
unsupported pair, canonical Empty and a saved function checked
successfully, then exited 1 with located JVM errors and fresh output
absent. Captures are in `build/m126/oracle/`.

## 2026-11-22 frozen candidate and completion

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

On Windows 11 Pro 10.0.26200 amd64 with Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, the PowerShell stopwatch recorded **586.7772678
seconds** through exit 0, 13.2227322 seconds below the limit.
All three test tasks executed freshly. All **573 tests** passed
with zero failures, errors or skips. The CLI, JVM and checker
totals were 57, 351 and 165.

The two new JVM cases extend the previous 571 test identifiers.
The maintained checker ownership and CLI packaging cases also
exercise the new original body and retain their prior assertions.
Both 561-input manifests match SHA-256
`1899687d1de5db235296a2dbe1e9f14548a40d58fb45a1eccb5c471a049e6810`.
The wrapper timing, copied XML, matching manifests, input and test
deltas, staged provenance and launch captures are in `build/m126/`.
`git diff --check` passed.

## 2026-11-22 independent review round 1

**APPROVED.** Review independently matched the live inventory and
all 561 input hashes against both manifests at SHA-256
`1899687d1de5db235296a2dbe1e9f14548a40d58fb45a1eccb5c471a049e6810`.
The wrapper exited 0 in 586.7772678 seconds. The three test tasks
executed freshly. Their XML contained 573 distinct cases with zero
failures, errors or skips, preserving all 571 M125 identifiers and
adding two JVM cases. The existing checker and packaging cases passed
with their extended assertions for Entry and fixed-pair projections.

Review matched the bundled and staged `unzip.ceylon`, `Iterable.ceylon`,
`zip.ceylon` and `pairs.ceylon` resources to the pinned Git blobs. The
approved capstone source matches the packaged fixture. All four
embedded and linked class-directory and executable JAR launches
independently printed the exact six lines with exit 0 and empty stderr
under `--limit-modules java.base`. Review confirmed source mappings
for both original unzip projections, the original map producer and
the original search. The linked JAR uses the boxed runtime JAR for
Integer and declares it in the manifest.

A staged probe passed the two projected views through exact immutable
aliases and helpers to the aliased original `findPair`. Two searches
returned the first matching row, and an empty `zipPairs` wrapper
produced an absent row. Five checked negative probes covered swapped
search positions, a stored search predicate, mixed Tuple absence,
absence widened by a helper return, and possible Empty override
behind a helper branch. Each compile reported a located rejection,
exited 1 and left fresh output absent. The review script, inputs and
captures are in `build/m126/review1/`.

## 2026-11-22 batch closure and reassessment

M126 closed after independent round 1 approval and verification of
all 561 reviewed inputs in the working tree and index. M123–M126
closed with independent review and one local closure commit for each
milestone. The batch distinguishes an absent row from a null reading.
The approved capstone searches exact fixed pairs and replays an
original unzip projection. It matched in all four launch modes. The maintained 573-test
suite finished in 586.7772678 seconds, leaving 13.2227322 seconds
under the completion limit.

Pair materialization remains open. The investigation's concrete
`zipPairs(...).sequence()` probe hit receiver-use and element-admission
guards. Supporting a reusable pair snapshot requires a separate
Array and ArraySequence ownership and dispatch investigation.
A bounded two-compilation experiment also remains open for collection
producers and consumers. It would establish what callable and stream
signatures, member slots, and metadata must cross the artifact boundary
before a shared ABI is selected. The approved batch retains its
application-private carriers.
