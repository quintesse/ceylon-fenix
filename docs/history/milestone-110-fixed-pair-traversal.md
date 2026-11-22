# M110 bind fixed pairs directly in traversal

## 2026-11-22 implementation and focused validation

Implemented the [approved M110 scope](../../specs/jvm-paired-streams-proposal.md#milestones-and-acceptance)
from M109 commit `da63964aa56466255dd74d9dc8f8f73086f8f00e`.

- A direct `for ([a,b] in source)` over an admitted exact fixed-pair
  stream saves one yielded Tuple in the ordinary stream loop. The
  existing fixed Tuple projection binds positions zero and one in
  order, each with its checked type. Both immutable names are scoped
  to the body. The loop still uses the ordinary Finished test and
  loop targets for `continue`, `break` and `else`.
- The JVM test compares direct iteration over original `Iterable.paired`
  with a raw iterator and a fixed-pair `let`. It traces a pair's effects
  once, checks empty and exhausted loop-else and its suppression by
  break, and exercises nullable positions and repeated binding names
  in separate loops.
- The checker supplies positional types including String, Integer
  and Integer?. It issues located diagnostics for incorrect arity
  and a binding used outside the loop body. Nested and rest patterns,
  wider tuples and unsupported position types receive located JVM
  diagnostics with fresh application output absent.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.forPair*' :jvm:test --tests '*StreamCompilerTest.forPair*' --tests '*StreamCompilerTest.tupleLet*' --tests '*StreamCompilerTest.iterablePaired*' :cli:test --tests '*CompileCommandTest.pairedStreamBatchExit*' --tests '*CompileCommandTest.sequenceAndTupleOvernightBatchExitRunsInClassesAndJars' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused cases passed. The previous overnight CLI program still
matches its oracle. The new CLI regression uses the approved batch
source and its separate ten-line stdout fixture.

## 2026-11-22 staged batch exit

The source fixture matches the approved specification exactly.
The public staged checker accepted it, and the staged compiler
ran it in an embedded class directory, embedded executable JAR,
linked class directory, and linked executable JAR. The linked
executable's manifest names the separately built boxed Integer
runtime. The linked class directory excludes the runtime's Integer
class. Each launch under `--limit-modules java.base` exited 0
with empty stderr and these ten lines of stdout.

~~~text
true
33
11
22
a
1
b
2
1
1
~~~

`build/m110/oracle.ps1` records the staged commands. The per-command
arguments, exit codes, stdout and stderr are archived beside it.
The embedded and linked source maps trace the executed original
`anyPair`, `foldPairs`, `mapPairs`, `zipPairs` and `Iterable.paired`
bodies. The staged `pairs.ceylon`, `zip.ceylon`, `Iterable.ceylon`,
`Empty.ceylon`, `Singleton.ceylon` and `Tuple.ceylon` all match
the existing pinned source bytes. The file sizes and digests are in
`build/m110/staged-provenance.log`. No original source imports
or adaptations were needed.

## 2026-11-22 frozen candidate and completion

The prescribed fresh offline wrapper exited 0 in **560.0748526
seconds**. All **543 tests** passed, including 54 CLI, 324 JVM
and 165 checker cases, with zero failures, errors or skips.
Four identifiers extend the prior 539.

Both 541-input manifests match SHA-256
`0ddc115a19d63184d49eca52451842fe5a3089f2c94194db04d3c4fb626b61bb`.
The wrapper log, timing, copied XML, test and input deltas,
and staged evidence are in `build/m110/`.
[Completion command and environment](development-feedback.md#2026-11-22-m110-offline-completion)

## 2026-11-22 independent review round 1 and batch closure

**APPROVED.** The independent reviewer matched all 541 frozen
input paths and confirmed 543 passing tests within the time limit.
The reviewer reran the exact approved oracle in the embedded and
linked class directories and both executable JARs. Every launch
used `--limit-modules java.base`, exited 0, and matched all ten
stdout lines with empty stderr. Source maps preserve the original
paired-stream body sites.

An independent loop probe exercised nested break, continue and
exhaustion, direct bindings over listed pairs and original producers,
and a failure in the second position before the body or loop-else
ran. Bad arity received a checker diagnostic at line 2, column 10,
and the checked rest form received a JVM boundary diagnostic at line
2, column 9. Both compile failures exited 1 with fresh application
output absent. Review commands and results are in
`build/m110/review/probes.log`.

M100–M110 are closed after independent review and one local commit
per milestone. The M100 timing exception applied only to M100.
The user accepted its 552.1561107-second diagnostic run with
`--no-daemon`. For M107, round one caught standalone fixed-length
shorthand admitted outside stream element syntax. Round two approved
the correction after the prescribed fresh suite passed in
547.2774386 seconds.
[M100 closure](milestone-100-ordered-cursor-conditions.md#2026-11-21-independent-review-round-1-and-closure) ·
[M107 correction and closure](milestone-107-fixed-pair-streams.md#2026-11-22-independent-review-round-2-and-closure)

## 2026-11-22 batch reassessment

The staged oracle demonstrates original eager and lazy bodies and
direct fixed-pair binding within one application. The fixtures also
cover nullable positions, checked absence, and cursor replay. Broader
Tuple support remains open. Longer fixed patterns need ordered
checked projections for more positions. Nested and rest patterns
add recursive shape and remaining-sequence owner proofs. Broader
Tuple operations need explicit cases for their physical owners and
dispatch.

The linked runs share Finished and boxed Integer with the separate
runtime JAR. The generated stream interfaces, fixed Tuple carrier
and dispatch slots are application-private. Linking independently
compiled collection producers and consumers therefore needs a
separate two-compilation probe to establish the owner identities,
slot signatures and checked metadata that have to agree. The next
milestone scope is open.
