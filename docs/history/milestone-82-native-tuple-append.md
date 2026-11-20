# M82 native Tuple append

## 2026-11-20 implementation and focused validation

Implemented the [approved M82 scope](../../specs/jvm-collection-composition-proposal.md#proposed-milestones)
from M81 commit `5d8ce7ccf6aa0fa9a29540e98a598f3c5ffb6093`.

- The private append capability dispatches to the original Empty or
  Sequence implementation or the adapted native Tuple override.
  Tuple prepend and Tuple arguments to sequence composition remain
  outside the bounded dispatch.
- With an empty terminal, native append checks the argument's size
  conversion, allocates with JVM int addition, copies the prefix and
  consumes one iterator through Finished. Null remains a payload.
  This path creates a fresh Tuple even when the argument is Empty.
- With a nonempty terminal, native append reuses the prefix and
  delegates virtually to the terminal. ArraySequence and
  JoinedSequence terminals use the M81 slot. The resulting Tuple
  constructor reads the new terminal's size.
- The source use proof carries the actual Tuple origin through direct
  helpers and immutable bindings. It follows JoinedSequence values
  through a checked Tuple spread to recovered tails. Range or view
  terminals remain ineligible when packed or transported through a
  helper. The checker retains the precise head and widened tail
  element type.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest.nativeTupleAppend*' --tests '*StreamCompilerTest.joinedSequence*' --tests '*StreamCompilerTest.tupleConversion*' :cli:test --tests '*CompileCommandTest.*CompositionBatch*' --tests '*CompileCommandTest.rangeTupleBatchExit*' --offline --console=plain
python build/m82/provenance.py
~~~

The focused wrapper passed in 67 seconds as reported by Gradle. The
JVM probe exercised exact cursor size/open/pull order, the copied
null reference and checked nullability, and immutable replay. A
simulated size one above the signed int maximum raised the original
OverflowException before opening the cursor. The maximum itself
made the nonempty prefix's int sum negative and raised
NegativeArraySizeException before opening the cursor. A virtual
terminal probe observed the empty test, delegated append and the
new terminal size in that order. The ordinary Sequence stayed
identical on Empty append while a converted closed Tuple became
a fresh copy through the same widened helper.

The batch exit materializes an Iterable chain, joins the saved
sequence with a leading zero, then appends to the tagged Tuple.
The exact oracle is `tag` followed by `0` through `5`, one item per
line. The CLI package test passed using embedded and explicitly
linked class directories and JARs under `--limit-modules java.base`
with empty stderr. The preceding Range/Tuple package test passed
in the same focused run.

The byte comparison matched eight original Ceylon units against
the pinned Git blobs, bootstrap resources and staged checker JAR.
Native Tuple and Util references matched their pinned Git blobs
with the runtime branch and narrowing anchors recorded separately.
Only provenance inspection used the sibling checkout.
[Original bodies and native adaptations](../../IMPORTS.md#m82-native-tuple-append)

## 2026-11-20 frozen candidate and completion

The offline wrapper exited 0 in **539.6957809 seconds**. All **469
tests** passed across the three freshly executed test tasks, with zero
failures, errors or skips. Both manifests match all 524 frozen inputs
and their SHA-256 is
`66057d1904d701f60c5eb39b55e81aa4b90573a029745d8f1d86359ca081bea6`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m82-offline-completion)

The separate package reproduction retained exact output under
`build/m82/`. Each of the four launches exited 0 with empty stderr
and printed `tag`, `0`, `1`, `2`, `3`, `4` and `5` on separate
lines, including the final line ending. The directory contains raw
streams, package results, source maps, disassembly and pinned native
source references.

## 2026-11-20 independent review, round 1 and corrections

The reviewer found two admission defects. A reversed operand in
one call to a packing helper also blocked native append on an
ordinary Tuple from another call to that helper. The proof now
retains the originating call and its caller when a view or Range
becomes a Tuple terminal. Each call keeps its own terminal origin.
The regression covers both Tuple spread and `withLeading`, and a
separate rejection verifies that append still rejects the reversed
terminal itself.

The reviewer also found that `[1].append({null,4}.sequence())` checked
with an optional Integer element and failed JVM admission because
the literal kept the singleton null type in its inferred union. The
bounded Integer element check now accepts either representation of
the same two cases. The regression runs the direct expression and
verifies the complete `1`, null, `4` traversal.

The original shared-helper and direct nullable probes now compile
and run under `--limit-modules java.base`. Their results and the
corrected focused and completion evidence are in `build/m82/round2/`.

## 2026-11-20 review-corrected frozen candidate and completion

The corrected focused wrapper passed in 66 seconds as reported by
Gradle. The fresh offline wrapper exited 0 in **530.7909168 seconds**.
All **469 tests** passed across the three freshly executed test tasks
with zero failures, errors or skips. Both 524-input manifests match
SHA-256
`7f8c2c5f74997b05769a4b581dd431fc3ab266ac3a897f70026164f04a42a04e`.

All four separate package launches repeated the exact batch oracle
with empty stderr and exit 0. The nested blocked-terminal probe
still exited 1 at `blockedAtRuntime.ceylon:3:84` and published no
application. Exact package streams, reviewer probes, copied reports,
provenance and the manifest are in `build/m82/round2/`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m82-review-corrected-offline-completion)

## 2026-11-20 independent review, round 2

**APPROVED.** The retained reviewer matched all 524 live inputs
against both corrected manifests and reconciled 469 fresh passes with
the 530.7909168-second wrapper result. The four independent package
launches matched the exact output under `--limit-modules java.base`.
Source probes checked the ordinary call to a shared packing helper,
inline nullable elements with closed and open terminals, nested
joined terminals, and ordinary paths alongside Range behavior.
Actual Range and reversed terminals received located diagnostics
and published no application.

## 2026-11-20 milestone and batch closure

Closed M82 after independent round-two approval, completing all
three milestones in the approved M80–M82 batch. The final program
materializes an original lazy chain, joins that saved sequence, and
appends to a Tuple whose head retains its String type. The embedded
class directory, embedded executable JAR, explicitly linked class
directory and explicitly linked JAR each print `tag` followed by
`0` through `5` on separate lines. The launches exit 0 with empty
stderr under `--limit-modules java.base`.
[Final program](../../jvm/src/test/resources/programs/streams/collection-composition-batch-exit.ceylon) ·
[Output oracle](../../jvm/src/test/resources/programs/streams/collection-composition-batch-exit.txt) ·
[Timed completion](development-feedback.md#2026-11-20-m82-review-corrected-offline-completion)

The working tree, staged index and committed tree matched the
inventory and bytes of all 524 reviewed code, build, test and fixture
inputs. Verification is in `build/m82/closure/`.
