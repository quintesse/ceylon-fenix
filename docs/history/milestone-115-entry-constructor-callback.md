# M115 original Entry constructor callback

## 2026-11-22 implementation

[Approved M115 scope](../../specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance)
starts from M114 at `6d3975fdce567a145f88528fffb69a3f414df40d`.
A required parameter of a direct, nongeneric, single-list source
helper can receive the exact constructor callback
`<String->Integer>(String,Integer)`. Both inline function parameters
and parameters written with the equivalent Callable type use the
same signature. The helper invokes the parameter directly.

The call site verifies the checked constructor declaration by identity
and compares the applied signature with the helper parameter. The
zero-capture adapter uses the original constructor parameters in
order and constructs the existing private closed Entry carrier.
Direct construction and adapter construction use the same fields
and member declarations.

The focused rejection cases cover unrelated source functions and
lambdas in the constructor slot, a saved or forwarded parameter,
a saved helper and a different Entry signature. Ordinary Entry
constructor values remain covered by the existing boundary test.
Original `zipEntries` remains scheduled for M116.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.originalEntryConstructorCallback*' --tests '*StreamCompilerTest.closedEntry*' --tests '*StreamCompilerTest.zipPairs*' --tests '*GenericCallableCompilerTest*' :cli:test --tests '*CompileCommandTest.entryRecordStageExit*' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused JVM and CLI checks passed. The positive regression checks
the adapter's empty capture list, String and Integer parameters, and
construction of the same carrier used for the direct constructor.
It compares printed effects and fields from both callback spellings
and direct construction.

~~~powershell
& build/m115/staged.ps1
~~~

The staged checker reported the exact callable signatures and
`String->Integer` for both callback results and the direct result.
The compiled application ran under `--limit-modules java.base` and
matched these eleven lines with empty stderr and exit 0.

~~~text
key seed
7
helper
key seed
7
seed
7
other
8
direct
9
~~~

`javap -p -c` showed two private adapters, each with no captured
state and an `$invoke(String,long)` method that calls the existing
Entry constructor descriptor `(Ljava/lang/String;J)V`. The staged
checker accepted a callback used within a nested lambda, while JVM
compilation rejected the capture at line 2, column 27 and exited 1
with the fresh output directory absent.

The source map traces the original constructor parameters and stored
members. The bundled `Entry.ceylon` matches upstream Git blob
`a956968d9961cc3cbf4dd978c3038fda010662cd` at revision
`060c4faecbcf0f334565832354683b4bb1d31e2c41`.
The original source bytes required no adaptations. Build and execution
use the bundled resource. Commands, captures, disassembly and
source maps are under `build/m115/`.

## 2026-11-22 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **578.8888542
seconds**. It passed **554 tests**, including 56 CLI, 333 JVM and
165 checker cases, with zero failures, errors or skips. Two test
identifiers extend the prior 552.

Both 544-input manifests match SHA-256
`4c87601dbb1f112d3672b8725c21791a32afe48cc8f901246f73055c4c6e4e8e`.
Wrapper timing, log, copied XML, input and test deltas and staged
evidence are in `build/m115/`.
[Completion command and environment](development-feedback.md#2026-11-22-m115-offline-completion)

## 2026-11-22 independent review round 1 and closure

**APPROVED.** The independent reviewer matched all 544 frozen inputs
and confirmed 554 fresh tests within the time limit. Independent probes
checked cross-file argument order, an explicit Callable parameter,
the existing carrier constructor, and located failures for broader
callable, capture, forwarding, nonoriginal constructor and unchecked
Java key cases. Probe output and disassembly are in
`build/m115/review-round-1/probes.json`,
`build/m115/review-round-1/callable-types.json` and
`build/m115/review-round-1/binary-adapter.txt`.

M115 is closed. M116 starts from this candidate with original
`zipEntries` and the existing `mapPairs` path.
