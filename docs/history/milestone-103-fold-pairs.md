# M103 original foldPairs

## 2026-11-21 implementation and focused validation

Implemented the [approved M103 scope](../../specs/jvm-paired-streams-proposal.md#milestones-and-acceptance)
from M102 commit `77037f8a9bf32c31a4af0f99608bcd583e8e8ba8`.

- The verified `foldPairs<Result,First,Second>` declaration
  specializes both stream elements and its accumulator to
  Integer. It requires an exact `Integer(Integer,Integer,Integer)`
  callback. The compiler lowers the checked original assignment
  and return through the existing paired cursor path.
- Folding `{1,2,3}` and `{10,20}` with addition returns 33.
  A noncommutative callback sees `(7,1,10)` then `(720,2,20)`
  and returns 72040. The two source arguments, seed and callback
  factory evaluate once in order before opening the cursors.
- Empty on either side returns the original seed and skips the
  callback. The canonical Empty probe preserves 1703. A throwing
  callback prevents the next pulls and the following statement.
- Exact stream, accumulator and callback boundaries produce
  located diagnostics and publish no application for rejected
  uses. Existing `Iterable.fold` coverage ran with the paired
  traversal tests.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' :jvm:test --tests '*StreamCompilerTest.fold*' --tests '*StreamCompilerTest.eachPair*' --tests '*StreamCompilerTest.pairedPredicates*' :cli:test --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused wrapper passed in 28 seconds as reported by Gradle.
The standalone staged CLI probe printed `33` under
`--limit-modules java.base`. Its source map covers the original
`foldPairs` body, including the loop at line 182 and accumulator
assignment at line 184. The staged and bundled `pairs.ceylon`
match the existing 8034-byte resource at SHA-256
`731d5406f9aa8f17502c13dd89f9bcf254dde2c7a6387a9ce90a0f414449dce3`.
One original declaration was newly executed. Library imports and
adaptations total zero. Evidence is in `build/m103/`.

## 2026-11-21 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **554.8286725
seconds**. All **525 tests** passed, including 53 CLI, 312 JVM and
160 checker cases, with zero failures, errors or skips. The two
new test identifiers extend the prior 523.

Both 530-input manifests match SHA-256
`f595f9c2c2b78bf33f03be6683dc3819205a5ca8fe3616909f21570b1b946dc8`.
The wrapper log, timing, copied XML, input and test deltas, and
staged provenance are in `build/m103/`.
[Completion command and environment](development-feedback.md#2026-11-21-m103-offline-completion)

## 2026-11-21 independent review round 1 and closure

**APPROVED.** Independent review matched all 530 frozen inputs and
confirmed the 525-test completion result and pinned source bytes.
The staged program evaluated a conditional bound callback receiver
after the seed and before either cursor opened. Its noncommutative
fold used a negative seed and returned `-808`. A throwing seed with
an empty left input failed before callback preparation or cursor
opening. The source map covered only the original `foldPairs` body.

The checker accepted a defaulted callback. The JVM reported the
unsupported declaration at line 1, column 39, and the exact callback
boundary at line 4, column 59. It exited 1 with the output directory
absent. Probe sources, logs and staged artifacts are in
`build/m103/review/`.

M103 is closed. M104 uses this reviewed implementation.
