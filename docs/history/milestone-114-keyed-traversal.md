# M114 keyed Entry traversal

## 2026-11-22 implementation

[Approved M114 scope](../../specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance)
starts from M113 at `a2e9864334f539d3b564c8f76ec0060c33d68eca`.
A keyed traversal saves each yielded exact Entry once in the ordinary
stream loop. It uses the checked original member declarations to
read key and item in order into the inferred, immutable bindings.
The loop keeps the existing targets for break, continue and loop-else.

The syntax admission pass allows simple annotated keyed names to reach
the checker so it can diagnose an incompatible type. Executable
patterns use plain inferred names. Tests exercise scope, rejected
assignment, type mismatch, compatible annotated names outside the JVM
subset, nested patterns and general keyed destructuring. The existing
fixed-pair traversal and `let` cases still run through their own checks.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.forEntry*' --tests '*StreamCompilerTest.forPair*' --tests '*StreamCompilerTest.*Entry*' :typechecker:test --tests '*StreamProtocolTest.forPair*' :cli:test --tests '*CompileCommandTest.entryRecordStageExit*' --tests '*CompileCommandTest.pairedStreamBatchExit*' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused checks passed. The keyed loop regression showed that
each pulled Entry causes one key effect followed by one item effect.
Continue advances to the next Entry. Break suppresses loop-else.
Exhaustion and canonical Empty reach loop-else. Later loops reuse the
same spelling for their own bindings, and a checker case rejects use of
a loop binding in its else clause. Direct keyed loops also read a
nullable String item alongside its Integer key.

The [stage-exit program](../../cli/src/test/resources/programs/streams/entry-record-stage-exit.ceylon)
constructs a direct Entry, binds original `Entry.pair` through `let`,
and traverses a nonempty listed result through an exact helper. It
also binds Integer keys with a null and a present String item.
The staged checker confirmed String and Integer for the first keyed
loop and Integer and String? for the second.

~~~powershell
& build/m114/oracle.ps1
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out build/m114/rejected build/m114/bad-binding.ceylon
~~~

The staged oracle matched its ten stdout lines in embedded and
explicitly linked class directories and executable JARs. Each launch
used `--limit-modules java.base`, exited 0 and had empty stderr.
The incompatible key annotation produced a checker diagnostic at
line 2, column 10, exited 1 and left the fresh output directory absent.

Both stage maps trace the original Entry declarations and `pair`
body. The bundled `Entry.ceylon` and `Finished.ceylon` Git blobs
match `a956968d9961cc3cbf4dd978c3038fda010662cd` and
`f81960dc8927302a29be0987ab135297221b4aa9` at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c41`. No original source
adaptations were needed. The sibling checkout was used for the Git blob
comparison. Build and execution use bundled classpath resources.
Commands, source mappings and captured results are in `build/m114/`.

## 2026-11-22 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **567.8693159
seconds**. It passed **552 tests**, including 56 CLI, 331 JVM and
165 checker cases, with zero failures, errors or skips. Three test
identifiers extend the prior 549.

Both 544-input manifests match SHA-256
`84be70ae2ec3bd4cec25ec5ca74ef012ffc4d179b24b1546cb326e996e5ce932`.
The wrapper log, timing, copied XML, test and input deltas and
staged evidence are in `build/m114/`.
[Completion command and environment](development-feedback.md#2026-11-22-m114-offline-completion)

## 2026-11-22 independent review round 1 and closure

**APPROVED.** The independent reviewer matched all 544 frozen inputs
and confirmed 552 fresh tests within the time limit. The reviewer
replayed all four packaged configurations and checked nested loop
control and scope, aliased nullable elements, the existing Tuple path,
incompatible annotations and traversal boundaries. Commands and
results are in `build/m114/review-round-1/packaging.json`,
`build/m114/review-round-1/probes.json` and
`build/m114/review-round-1/nested-scope-distinct.json`.

M114 is closed under the approved batch.

## 2026-11-22 record stage checkpoint

The stage program constructs an Entry, binds the original `Entry.pair`
result and traverses a listed Entry stream through an exact helper.
Its ten-line oracle also covers null and present items. All four
packaging modes passed with the application-private Entry carriers
and the existing stream and Tuple owners. The full suite has
32.1306841 seconds of measured headroom.

The approved producer stage proceeds with M115. It will first use
the original closed Entry constructor as an exact binary callback.
Independent application linking remains a separate ABI checkpoint.
