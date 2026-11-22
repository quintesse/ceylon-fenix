# M112 original Entry pair

## 2026-11-22 implementation

[Approved M112 scope](../../specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance)
starts from M111 at `6cadf6c2413c55a1919331dd07f0be56bbcf659e`.
Both positions of the original `Entry.pair` getter retain their
checked types through fixed-pair `let`. The existing Tuple use proof
starts at the getter read and checks the result's uses. The existing
binding lowering saves that result once before reading both positions.

The checked Entry capability verifies the getter's declaration,
result type and two original field reads. Lowering specializes the
original Tuple AST under the receiver's checked type arguments and
uses the ordinary Tuple literal lowering. The key and item field
reads resolve by declaration identity.

The generated private classes use scalar fields for the four exercised
closed shapes. These are `String->Integer`, `Integer->Integer`,
`Integer->String` and `Integer->String?`. The operator keeps its
checked operand types. An explicit nullable-item constructor also
accepts a String or null argument according to its applied parameter.
Entry storage and helper transport require exact checked types.

The bundled resource remains byte-for-byte identical to
`language/src/ceylon/language/Entry.ceylon` at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c41`. Git blob
`a956968d9961cc3cbf4dd978c3038fda010662cd` and SHA-256
`77cd9131e53c2f0920546baca671381e4fda5239dca408985a3c0972d5b06144`
match the M111 record. The sibling checkout supplied the Git blob
comparison. Build and execution read the bundled classpath resource.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.closedEntry*' --tests '*StreamCompilerTest.originalEntryPair*' --tests '*StreamCompilerTest.tupleLet*' --tests '*StreamCompilerTest.fixedPairStreams*' --tests '*StreamCompilerTest.mapPairs*' --tests '*StreamCompilerTest.forPair*' :cli:test --tests '*CompileCommandTest.entryNullKey*' :typechecker:test --tests '*BootstrapTest' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused cases passed. The positive JVM regression binds results
from two distinct String-key Entries, verifies an effectful receiver
runs once, and projects the three Integer-key shapes. It distinguishes
a null item from a present String and exercises both the operator
with a checked nullable operand and the explicit nullable-item
constructor. The negative cases preserve the surrounding JVM
boundaries, including checked widening and whole-pair stringification.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types build/m112/pair.ceylon
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out build/m112/app build/m112/pair.ceylon
java --limit-modules java.base -cp build/m112/app/classes org.eclipse.ceylon.fenix.generated.Program
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out build/m112/negative build/m112/widened.ceylon
~~~

The staged checker reported String and Integer positional bindings
for both String-key Entries and Integer and String? positional
bindings for both nullable-item Entries. Compile and launch exited 0
with empty stderr. Stdout matched these ten lines.

~~~text
receiver seed
seed
7
receiver other
other
8
0
missing
1
right
~~~

The staged checked widening produced a JVM diagnostic at line 2,
column 5, exited 1 and left the fresh output directory absent.
Source maps identify original `Entry.ceylon` line 34, columns 24
for the getter, 32 for the bracket, 33 for the `key` read and 38
for the `item` read. Commands, captures and provenance are in
`build/m112/`.

## 2026-11-22 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **562.9216584
seconds**. It passed **547 tests**, including 55 CLI, 327 JVM
and 165 checker cases, with zero failures, errors or skips.
The original Entry pair regression adds one test. All 546
predecessor identifiers remain.

Both 542-input manifests match SHA-256
`ed87a795b6ea1d9104c9fc978e2ee715ad41ddf0d8d92f38793ec1a237233e12`.
The input delta includes the checked Entry capability, scalar
lowering and JVM stream tests. The wrapper log, timing, copied XML,
input and test deltas, and staged evidence are in `build/m112/`.
[Completion command and environment](development-feedback.md#2026-11-22-m112-offline-completion)

## 2026-11-22 independent review round 1 and closure

**APPROVED.** The independent reviewer matched all 542 frozen inputs
and confirmed 547 fresh tests within the time limit. Staged probes
checked nullable String values from Java, signed 64-bit key and item
extremes, and receiver and operand effects. The reviewer also verified
located diagnostics and absent fresh output directories for nullable
Integer items, unsupported pair-stream materialization and captured
Entry locals. Commands and results are archived in
`build/m112/review-round-1/probes.json` and
`build/m112/review-round-1/boundary-probes.json`.

M112 is closed under the approved batch. M113 starts from this closure
with listed Entry streams, exact typed helpers and ordinary traversal.
