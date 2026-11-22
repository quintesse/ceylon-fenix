# M122 original unzipEntries and the Entry batch capstone

## 2026-11-22 implementation

[Approved M122 scope](../../specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance)
starts from M121 at `0676f3c0808dac86925d628ff7bb5a236a9c96b7`.
The compiler verifies the original `unzipEntries` declaration, its
one Entry stream parameter, and both map calls and member references
in its tuple expression. It executes that expression for the checked
Integer key and nullable String item application, with either
Nothing or Null absence.

The direct call evaluates its source once. Both original map calls
receive the function's same saved parameter and produce lazy views.
The existing fixed Tuple stores the two views, and the two-name
let binds them. Each projection opens its own cursor on each
traversal. The source-defined owner, eager Singleton, unsupported
payload and callable escape boundaries remain in force.

### Provenance

The bundled `unzip.ceylon` matches
`language/src/ceylon/language/unzip.ceylon` at upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c41`, Git blob
`0dd8ef3a7080c24309ea2a589d91af361fefc609`. The resource contains
2,394 bytes with SHA-256
`96313238dc930f22a0db34150f7ab9b80c97d74f551b5b56571db74d92e60a02`.
No original Ceylon source changed. The checker verifies both
`Iterable.map` declaration identities and the original Entry key
and item declarations. The product source maps retain the original
call sites at `unzip.ceylon:62` and `:63`.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.projectedStreamPair*' --tests '*StreamCompilerTest.originalMapProjectsEntries*' --tests '*StreamCompilerTest.zipEntries*' :typechecker:test --tests '*OriginalAndOrTest' :cli:test --tests '*CompileCommandTest.originalEntryProducers*' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused checks passed. The [JVM fixture](../../jvm/src/test/resources/programs/streams/projected-stream-pair.ceylon)
retains the source-helper checks and exercises the original function
with a nonempty source, a default-owner empty source and a direct
nullable indexed literal. An effectful source argument prints once.
The key stream opens and consumes separate cursors twice before the
untouched item stream opens its first cursor. Both empty projections
open and exhaust independently. The grouped negative cases report
located diagnostics with fresh output absent for unsupported key and
item types, a saved function value and an eager Singleton owner.

The checker capability test checks the original map and Entry getter
identities and includes missing, changed and swapped unzip resource
probes. The CLI test retains the 24-line producer-stage oracle and
adds the 12-line batch oracle to the same packaging cycle, using
separate helper entry points in the test program.

~~~powershell
& build/m122/oracle.ps1
~~~

The standalone [batch program](../../cli/src/test/resources/programs/streams/entry-indexed-batch-exit.ceylon)
matches the source in the approved spec. Its [12-line oracle](../../cli/src/test/resources/programs/streams/entry-indexed-batch-exit.txt)
matched in embedded classes, embedded executable JAR, linked classes
and linked executable JAR. Each launch used
`--limit-modules java.base`, exited 0 and had empty stderr.
The linked executable uses `boxed.jar` and its app excludes
`ceylon/language/Integer.class`. The checker reports nonempty
Integer and nullable String streams for the two destructured
positions. Captures are in `build/m122/oracle/` and the source
comparison is recorded in `build/m122/original-unzip.json`.

## 2026-11-22 frozen candidate and completion

~~~powershell
.\gradlew.bat test --rerun --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

On Windows 11 Pro 10.0.26200 amd64, Temurin 25.0.4.1+1-LTS
and Gradle 9.2.1, the PowerShell stopwatch recorded
**584.0591633 seconds** through exit 0. This leaves 15.9408367
seconds under the 600-second limit. The freshly executed CLI,
JVM and typechecker tasks passed **565 tests** with zero
failures, errors or skips. The tasks ran 57, 343 and 165 tests
respectively.

The existing test identifiers remain. The checker pin and identity
cases, JVM projected-pair cases and CLI producer-stage packaging
case retain their previous assertions and exercise the original
unzip owner and final batch program.

Both 555-input manifests match SHA-256
`8197272e8b83fc37ce08aa025dfc4e62e821c254c89de136c393f7fe1988642f`.
Wrapper timing, manifests, copied XML, input and test deltas,
source identity and launch captures are in `build/m122/`.
The working inputs match the frozen manifest,
`git -c core.whitespace=cr-at-eol diff --check` passed, and the
candidate is ready for independent review.

## 2026-11-22 independent review round 1 and batch closure

**APPROVED.** The independent reviewer matched all 555 frozen inputs
and confirmed 565 fresh tests in 584.0591633 seconds. The reviewer
reran the standalone embedding and linking oracles in classes and
executable JARs. Additional probes exercised an unzip-only consumer,
shared-owner replay, canonical Empty, checked possibly empty typing
over a nonempty producer, unsupported input and escape through a
helper. Evidence is in `build/m122/review-round-1/packaging.json`
and `build/m122/review-round-1/probes.json`.

M122 closes the approved M111–M122 batch of twelve independently
reviewed milestones and twelve local closure commits. The final
program constructs and reads Entry records, traverses zipEntries,
indexes nullable items, and recovers two lazy streams through the
original unzipEntries body. The final frozen suite ran 565 tests
with 15.9408367 seconds under the 600-second limit.

## 2026-11-22 batch reassessment

The capstone confirms that the checked, application-private Entry,
Iterable, Iterator and fixed Tuple carriers can share the original
zip, indexing and projection bodies within one compiled application.
The retained projection pair has Integer keys and nullable String
items. It preserves checked absence and per-cursor replay. Broader
Entry operations and Singleton's eager map remain outside the batch
scope.

Optional pair search through original findPair still needs an
optional fixed-Tuple carrier and proof for the absent result. A
separate producer-consumer prototype still needs binary intake plus
agreement on exported stream carriers, member slots, and metadata
across independently built artifacts. The earlier probe in the
[batch specification](../../specs/jvm-entry-indexed-streams-proposal.md#investigation-and-first-handoff)
identified the current private layout and dependency intake boundary.
A decision on subsequent scope remains open.
