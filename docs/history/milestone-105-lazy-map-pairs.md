# M105 original lazy mapPairs

## 2026-11-22 implementation and focused validation

Implemented the [approved M105 scope](../../specs/jvm-paired-streams-proposal.md#milestones-and-acceptance)
from M104 commit `4ff8fd3897c7341c84c2f3347622e5a1c8335e7f`.

- `mapPairs` uses the verified original wrapper, iterator and cursor.
  The wrapper captures both sources and callback. Each cursor
  evaluates the two checked opening initializers in source order.
  The compiler lowers the checked `next()` body with the existing
  M100 ordered `if` bindings.
- Creating the mapped stream evaluates its arguments and callback
  factory. Iterator creation opens both sources without pulling.
  Interleaved cursors yield independent `11`, `22` results, and a
  later traversal replays them from fresh cursors.
- The trace covers the unmatched left pull when right ends first,
  and skips the right pull when left is empty or exhausted.
  Repeated direct pulls after `Finished` preserve the original
  re-evaluation behavior. A failure while evaluating an argument,
  opening a cursor, pulling or mapping stops the remaining effects.
- The admission boundary requires an exact Integer callback and
  two possibly empty Integer sources. Located JVM rejections cover
  an unadmitted nonempty application, a different input or output
  carrier, and a first-class reference to the generic function.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*OriginalAndOrTest' :jvm:test --tests '*StreamCompilerTest.mapPairs*' --tests '*StreamCompilerTest.nullablePairedInputs*' --tests '*StreamCompilerTest.lazyStream*' --tests '*StreamCompilerTest.orderedCursorCondition*' :cli:test --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest.mapPairs*' --offline --no-build-cache --console=plain
~~~

The focused wrappers passed in 22 and 6 seconds as reported by
Gradle. The staged CLI printed `11`, `22`, `11`, `22` under
`--limit-modules java.base` and mapped only the `mapPairs`
portion of `pairs.ceylon`. The original opening lines 45–46,
ordered guard at line 48, callback at line 50, and Finished return
at line 53 are in the source map. The bundled and staged resource
matches the existing 8034-byte pin at SHA-256
`731d5406f9aa8f17502c13dd89f9bcf254dde2c7a6387a9ce90a0f414449dce3`.
One original declaration was newly executed. Library source imports
and adaptations total zero. Evidence is in `build/m105/`.

## 2026-11-22 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **542.6845972
seconds**. All **528 tests** passed, including 53 CLI, 315 JVM
and 160 checker cases, with zero failures, errors or skips. Two
new identifiers extend the prior 526.

Both 533-input manifests match SHA-256
`c99c1c5b6f512d5ab94466f8168eb88cf9057fd8a8a41fd1e6bd87138f06f256`.
The wrapper log, timing, copied XML, input and test deltas, and
staged provenance are in `build/m105/`.
[Completion command and environment](development-feedback.md#2026-11-22-m105-offline-completion)

## 2026-11-22 independent review round 1 and closure

**APPROVED.** Independent review matched all 533 frozen inputs and
confirmed 528 fresh tests in 542.6845972 seconds. The staged probe
continued to consult the right cursor after a `Finished` result
while left still yielded elements. Once left exhausted, subsequent
pulls consulted only left. A shared stateful mapper saw independent
cursor traversals and produced 11 then 12 across their first pairs.

An explicit Null application over listed streams passed. A checked
nonempty application produced a located JVM diagnostic at line 2,
column 5, and exited 1 with the fresh output absent. The staged
source map covered only the original `mapPairs` wrapper and cursor.
Probe sources, logs and staged artifacts are in `build/m105/review/`.

M105 is closed. M106 uses the checked absence boundary of the
reviewed implementation.
