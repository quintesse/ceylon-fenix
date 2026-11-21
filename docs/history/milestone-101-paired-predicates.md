# M101 original paired predicates

## 2026-11-21 implementation and focused validation

Implemented the [approved M101 scope](../../specs/jvm-paired-streams-proposal.md#milestones-and-acceptance)
from M100 commit `e4b873c49238315b98b40ce9d4edcb24ce0eba9d`.

- `anyPair` and `everyPair` are separately selected checked
  declarations from one pinned resource. Each takes two admitted
  Integer streams and an exact `Boolean(Integer,Integer)` callback.
  Type substitution is invocation-owned and limited to the two
  original method bodies. Those bodies use M100's ordered cursor
  lowering.
- A listed-stream example finds a match on the second pair. Traced
  source owners show that both cursors open before any pull, left then
  right. A decisive predicate stops both cursors. Empty left gives
  `false` for `anyPair` without a right pull. Empty right gives
  `true` for `everyPair` after its unmatched left pull. The fixture
  also uses canonical Empty on either side.
- The focused JVM test rejects other element applications, a widened
  callback and a first-class reference to the generic function with
  located diagnostics and no published output. Source functions with
  the same names retain their own behavior.
- Bundled and staged `pairs.ceylon` match the pinned 8034 bytes at
  SHA-256 `731d5406f9aa8f17502c13dd89f9bcf254dde2c7a6387a9ce90a0f414449dce3`.
  Two original declarations execute. Library source imports and
  adaptations total zero.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' :jvm:test --tests '*StreamCompilerTest.pairedPredicates*' --tests '*StreamCompilerTest.orderedCursorCondition*' :cli:test --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused wrapper passed in 15 seconds as reported by Gradle. The
checker verification exercised pinned bytes and per-invocation checked
identity for both declarations. A staged CLI probe selecting only
`anyPair` printed `true` under `--limit-modules java.base`. Its
source map contains locations from the original `anyPair` and excludes
its sibling declarations. The staged resource fingerprint and probe
evidence are in `build/m101/`.

## 2026-11-21 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **556.1514982
seconds**. All **521 tests** passed, including 53 CLI, 308 JVM and
160 checker cases, with zero failures, errors or skips. Two test
identifiers were added and all 519 predecessor identifiers remain.

Both 528-input manifests match SHA-256
`e0daa008962cdca90adf61217b797ee4c9782452446c021573aa84550128064b`.
The wrapper log, timing, copied XML, input and test deltas, and
staged provenance are in `build/m101/`.
[Completion command and environment](development-feedback.md#2026-11-21-m101-offline-completion)

## 2026-11-21 independent review round 1 and closure

**APPROVED.** Independent review rehashed all 528 inputs and confirmed
the 521-test completion result. The reviewer also matched the staged
resource to the unchanged pinned `pairs.ceylon`.

The isolated `everyPair` CLI program mapped only the original
`everyPair` body. It evaluated both stream arguments and the callback
factory in source order before opening the cursors. A throwing callback
stopped execution at its first pair. A second program visited two pairs
from saved sequences. The checker accepted a call to `eachPair`, and
the JVM returned a located diagnostic with exit 1 and fresh output
absent.

The review sources and logs are under `build/m101/review/`. M101 is
closed and M102 starts from this reviewed implementation.
