# M111 closed Entry construction and reads

## 2026-11-22 implementation

[Approved M111 scope](../../specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance)
starts from M110 at `d024c538a96061f562b1ed84ea9982922b5d8894`.
The JVM backend accepts the checked `String->Integer` shape through
the operator and the original `Entry` constructor with two listed
positional arguments. Immutable locals and direct typed top-level
helpers carry the shape. Reads select the checked original `key` and
`item` declarations.

The existing private object emitter stores a Java String and primitive
long using the original two initializer parameters, in declaration order.
Construction uses the same IR expression for both source forms. The
ordinary expression emitter evaluates each operand once, key before
item. Entry pair, stream-element use and higher-order transport remain
assigned to subsequent milestones.

The checker exposes the invocation-owned original constructor and
members after verifying the resource digest and the model links from
parameter to stored declaration. The bundled source is byte-for-byte
unchanged at upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c41`, path
`language/src/ceylon/language/Entry.ceylon`. It has 2,728 bytes,
Git blob `a956968d9961cc3cbf4dd978c3038fda010662cd` and SHA-256
`77cd9131e53c2f0920546baca671381e4fda5239dca408985a3c0972d5b06144`.
The sibling checkout supplied the Git blob comparison. Build and
execution read the bundled classpath resource.

## 2026-11-22 focused checks and staged execution

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.closedEntry*' :cli:test --tests '*CompileCommandTest.entryNullKey*' :typechecker:test --tests '*BootstrapTest' --offline --no-build-cache --console=plain
~~~

The focused checks passed. They exercised explicitly parameterized and
inferred constructor calls, independent Entries, exact helper input and
result, ordered operand effects, and member selection on a constructed
receiver. Boundary checks covered non-admitted key and item shapes,
widening, mutable local and object storage, streams, stringification,
and function and constructor values. Bootstrap tests verified that the
stored fields belong to the original declaration and rejected modified
resource bytes.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/typecheck.java --types build/m111/direct.ceylon
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out build/m111/app build/m111/direct.ceylon
java --limit-modules java.base -cp build/m111/app/classes org.eclipse.ceylon.fenix.generated.Program
java -cp 'cli/build/parser/lib/*' cli/compile.java --entry run --out build/m111/negative build/m111/null-key.ceylon
~~~

The staged checker reported both locals and the helper's input and
result as `String->Integer`. The staged positive compile and launch
exited 0. Stdout was `seed`, `7`, `constructor`, `8`, one item per
line, with empty stderr. The negative compile exited 1 with empty
stdout, a checker diagnostic at line 2, column 19, and no output
directory. The generated map identifies the original initializer
parameters at line 20, columns 31 and 36, and the stored member
declarations at lines 25 and 28. Commands, captures and provenance are
in `build/m111/`.

## 2026-11-22 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **561.5557141
seconds**. It passed **546 tests**, including 55 CLI, 326 JVM and
165 checker cases, with zero failures, errors or skips. Three test
identifiers extend the prior 543. The existing bootstrap tests also
verify original declaration identity and pin enforcement.

Both 542-input manifests match SHA-256
`8bcbea862da6b848a5ab08c053b5d8ac1c0bbae7eae60a69ee981fc880502129`.
The wrapper log, timing, copied XML, test and input deltas,
and staged evidence are in `build/m111/`.
[Completion command and environment](development-feedback.md#2026-11-22-m111-offline-completion)

## 2026-11-22 round 1 review and import correction

The independent reviewer returned **CHANGES REQUIRED**. The staged
checker accepted `import ceylon.language { Entry }`, but the JVM
import gate rejected it at line 1, column 26 with exit 1 and no
output directory. The aliased import reached the same gate.
The original probes are in `build/m111/review-round-1/`.

The import gate now accepts the verified original Entry declaration
by identity. The existing executable JVM case uses an explicit plain
import in the entry unit and an aliased type and constructor in a
separate helper unit. The focused JVM and CLI cases passed.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.closedEntry*' :cli:test --tests '*CompileCommandTest.entryNullKey*' --offline --no-build-cache --console=plain
~~~

With the refreshed staged compiler, both reviewer inputs compiled
and ran under `--limit-modules java.base` with exit 0 and empty
stderr. The plain import printed `seed` and `7`. The alias printed
`alias` and `32`. Reproduction commands and captured output are in
`build/m111/round-2/`.

## 2026-11-22 corrected frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **563.6548422
seconds**. It passed **546 tests**, including 55 CLI, 326 JVM
and 165 checker cases, with zero failures, errors or skips.
All identifiers from the first candidate remain.

Both 542-input manifests match SHA-256
`37a2adffefff486cb82ef4fb8870a903f76a3a0e8b2b25aa2d6e8879297400db`.
Only the JVM lowering and its existing positive Entry test changed
from the first validated candidate. The exact delta, frozen manifests,
wrapper log and copied XML are in `build/m111/round-2/`.
[Completion command and environment](development-feedback.md#2026-11-22-m111-import-correction-offline-completion)

## 2026-11-22 independent review round 2 and closure

**APPROVED.** The independent reviewer matched all 542 frozen inputs
and confirmed 546 passing tests within the time limit. The reviewer
compiled and ran both imports, verified once-only key-before-item
evaluation, and checked that a user declaration named `Entry` retains
its own behavior. A null constructor key, an aliased widened Entry
and an aliased `pair` access each produced a located diagnostic,
exited 1 and left a fresh output directory absent. Probe commands and
results are in `build/m111/review-round-2/verified-probes.json` and
`build/m111/review-round-2/verified-boundaries.json`.

M111 is closed under the approved batch. M112 starts from this closure
with the original `Entry.pair` getter and checked positional binding.
