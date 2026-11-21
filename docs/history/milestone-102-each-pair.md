# M102 original eachPair

## 2026-11-21 implementation and focused validation

Implemented the [approved M102 scope](../../specs/jvm-paired-streams-proposal.md#milestones-and-acceptance)
from M101 commit `b75b3a64debafd48b40840dc9b1b89955870ee51`.

- `eachPair` has a separately verified checked owner in
  `pairs.ceylon`. Its declaration and callback are declared
  `void`. The original body lowers through the same checked
  Integer substitution and ordered cursor conditions as M101.
- The listed streams `{1,2,3}` and `{10,20}` print `11` and
  `22` through an expression callback. A named `void` callback
  produces the same values. Traced sources show argument evaluation
  before cursor opening, left-to-right opens and pulls, and the
  different terminal pull sequences for each shorter side.
- An empty left opens both cursors and ends at the first left pull.
  An empty right also takes the first right pull. Neither case
  calls the callback. A throwing callback stops after the first
  pair and prevents the following source statement.
- JVM boundary tests cover exact Integer stream and callback types,
  value-position and generic reference errors, and rejection of an
  unverified generic source callback declaration. They check located
  diagnostics and fresh output absence.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' :jvm:test --tests '*StreamCompilerTest.eachPair*' --tests '*StreamCompilerTest.pairedPredicates*' --tests '*StreamCompilerTest.orderedCursorCondition*' :cli:test --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.eachPairRequiresExactIntegerStreamsAndAnEffectCallback' --offline --no-build-cache --console=plain
~~~

The focused wrappers passed in 25 and 4 seconds as reported by
Gradle. The staged CLI probe printed `11` and `22` under
`--limit-modules java.base`. Its source map contains original
`eachPair` locations and excludes its siblings. The staged and
bundled `pairs.ceylon` bytes match the existing 8034-byte resource at
SHA-256 `731d5406f9aa8f17502c13dd89f9bcf254dde2c7a6387a9ce90a0f414449dce3`.
One original declaration was newly executed. Library source imports
and adaptations total zero. Evidence is in `build/m102/`.

## 2026-11-21 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **550.5064133
seconds**. All **523 tests** passed, including 53 CLI, 310 JVM and
160 checker cases, with zero failures, errors or skips. The two
new test identifiers extend the prior 521.

Both 529-input manifests match SHA-256
`68a1febece1ac1a9296a2244e9b439a04b918c7137e8da90b7fc94a97d562179`.
The wrapper log, timing, copied XML, input and test deltas, and
staged provenance are in `build/m102/`.
[Completion command and environment](development-feedback.md#2026-11-21-m102-offline-completion)

## 2026-11-21 independent review round 1 and closure

**APPROVED.** Independent review matched all 529 frozen inputs and
confirmed the 523-test completion result and pinned source bytes.
The staged CLI ran all three selected pair operations together on
saved sequences. It evaluated an effectful bound callback receiver
once after the stream arguments and preserved the selected original
source locations. Source maps covered only the three selected pair
bodies.

A source-defined generic `eachPair` with a void callback checked
successfully and was rejected by the JVM at line 1, column 28. The
compiler exited 1 and emitted no application. Probe sources, logs
and staged artifacts are in `build/m102/review/`.

M102 is closed. M103 uses this reviewed implementation.
