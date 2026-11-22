# M117 original Iterable.indexed default

## 2026-11-22 implementation

[Approved M117 scope](../../specs/jvm-entry-indexed-streams-proposal.md#milestones-and-acceptance)
starts from M116 at `db68cb23b1120c97f49d74a2ffedfd92ab447bac`.
The compiler selects the pinned default `Iterable.indexed` for
exact checked Integer, String and nullable String inputs. It preserves
the Iterable's checked absence in the resulting Entry stream.

The checked capability verifies the original wrapper, upstream
opening, zero initializer, switch pull, Finished case and Entry
operands. A generated cursor saves one pull result and uses the
original Finished singleton to select the branch. The yielded
branch lowers the original `i++ -> next` operands through the
existing postfix update and Entry construction. Opening creates
one upstream cursor and one counter. The getter defers opening.
An exception during a pull or a Finished result leaves the counter
unchanged.

A direct listed literal containing null can carry the checker's
`String|null` spelling, while a local or typed helper can carry
`String?`. The two forms share the nullable item carrier. The
admission and transport checks still compare the Entry key and reject
widening a non-null String item. Direct Empty and Singleton overrides
remain the M118 scope.

## 2026-11-22 focused and staged validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.iterableIndexed*' --tests '*StreamCompilerTest.iterablePaired*' --tests '*StreamCompilerTest.forEntry*' --tests '*StreamCompilerTest.zipEntries*' :typechecker:test --tests '*StreamProtocolTest.checkedProtocolOwners*' :cli:test --tests '*CompileCommandTest.entryRecordStageExit*' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused cases passed. The [JVM fixture](../../jvm/src/test/resources/programs/streams/indexed-entries.ceylon)
checks literal traversal, checked nonempty and possibly empty helpers,
deferred opening, and independent cursors with null items. The JVM
test examines the generated counter across an upstream arithmetic
exception, one successful pull and repeated exhaustion. The
counter reads zero after the failed pull and one after the yielded
Entry and both Finished results.

~~~powershell
& build/m117/staged.ps1
~~~

The standalone staged program traversed
`{"left",null,"right"}.indexed` and printed `0`, `left`,
`1`, `missing`, `2`, `right`. The expanded oracle matched all 44
lines. Both launches used `--limit-modules java.base`, exited 0
and had empty stderr. The staged checker accepted the direct Empty
override probe, and JVM compilation reached the default-owner
boundary at line 1, column 27 with exit 1 and absent output.

The maps identify original `Iterable.ceylon` lines 1259 and
1261–1264 for opening, the counter and the switch branches.
The bundled `Iterable.ceylon`, `Entry.ceylon` and `Finished.ceylon`
match the upstream Git blobs at
`060c4faecbcf0f334565832354683b4bb1d31e2c41`. The original source bytes
required no adaptations. The sibling checkout supplied the Git blob
comparison. Build and execution use bundled classpath resources.
Captured commands, output, maps and provenance are in `build/m117/`.

## 2026-11-22 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **573.8593382
seconds**. It passed **557 tests**, including 56 CLI, 336 JVM and
165 checker cases, with zero failures, errors or skips. Two new JVM
cases extend the prior 555 test identifiers.

Both 547-input manifests match SHA-256
`bae0be116b2801f2a81415c117efe6a078226c0c8cc43b1415287b15924d4502`.
Wrapper timing, log, copied XML, staged evidence and input and
test deltas are in `build/m117/`.
[Completion command and environment](development-feedback.md#2026-11-22-m117-offline-completion)

## 2026-11-22 round 1 review and override correction

The independent reviewer returned **CHANGES REQUIRED**. A user class
refined original `Iterable.indexed` to return Empty. Traversal through an
exact Iterable parameter selected the default, producing `0`, `17`
and `complete` instead of only `complete`. The same dispatch error
occurred with an eager refinement. The source inputs and captures
are in `build/m117/review-round-1/`.

Member signature validation now rejects source-defined refinements
of the original indexed declaration by identity. The existing JVM
boundary test covers both exact reviewer forms and checks error
origin, location and absent output. The positive fixture also calls
an unrelated interface's actual property named `indexed`, which
returns `homonym`.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.iterableIndexed*' --tests '*StreamCompilerTest.iterablePaired*' --tests '*StreamCompilerTest.forEntry*' --tests '*StreamCompilerTest.zipEntries*' :typechecker:test --tests '*StreamProtocolTest.checkedProtocolOwners*' :cli:test --tests '*CompileCommandTest.entryRecordStageExit*' --offline --no-build-cache --console=plain --parallel --max-workers=2
& build/m117/revised/staged.ps1
~~~

The focused checks and the revised 45-line staged oracle passed.
Both original override inputs still passed the checker. JVM
compilation of each exited 1 at line 4, column 5, with a located
unsupported diagnostic and the fresh output directory absent.
Command records and captures are in `build/m117/revised/`.

## 2026-11-22 corrected frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **569.2024
seconds**. It passed **557 tests**, including 56 CLI, 336 JVM and
165 checker cases, with zero failures, errors or skips. Both
existing indexed tests gained the correction coverage, and the
test identifiers match the first frozen candidate.

Both 547-input manifests match SHA-256
`19dcfa88cc75c6363f6ad01431502648da0b4e9a16f998d416881b42750678d6`.
The wrapper log, copied XML, manifests, round delta and staged
probes are in `build/m117/revised/`.
[Completion command and environment](development-feedback.md#2026-11-22-m117-override-correction-offline-completion)

## 2026-11-22 independent review round 2 and closure

**APPROVED.** The independent reviewer matched all 547 frozen inputs
and confirmed 557 fresh tests within the time limit. The reviewer
reran both override probes and the default getter with unrelated
source owners. A same-named property and an unrelated actual
refinement retained their own behavior. Commands and results are in
`build/m117/review-round-2/probes.json`.

M117 is closed within the approved default-owner scope. The batch
proceeds to the original Empty and Singleton overrides in M118.
