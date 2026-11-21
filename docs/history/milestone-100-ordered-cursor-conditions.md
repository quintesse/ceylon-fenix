# M100 ordered cursor conditions

## 2026-11-21 implementation and focused validation

Implemented the [approved M100 scope](../../specs/jvm-paired-streams-proposal.md#milestones-and-acceptance)
from M99 commit `b7d0dc08e6a883a128ed056a8b28b60ac2e41ee5`.

- The JVM admits two explicit negative `Finished` bindings in an
  `if` or `while` when both pulls resolve to the original
  `Iterator.next()` slot on supported receivers. It saves each pull
  once, then compares the result to the original `finished` sentinel
  before evaluating the next clause. The first binding is available
  during the second pull and both bindings are available in the body.
- With listed streams `{1,2,3}` and `{10,20}`, the loop sums the
  two pairs to 33. Instrumented stream owners trace left-open before
  right-open, left exhaustion without a right pull, and the unmatched
  left pull when the right ends first. In both statements, exceptions
  stop evaluation at the first throwing open or pull.
- The checker reports located errors for use in the `else` branch
  and after the loop. A source method named `next` with the same
  result type and no Iterator contract produces a located JVM
  diagnostic with the requested output absent.
- The existing stream and finished-sentinel implementations execute
  in the test. Library source imports and adaptations total zero.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest.orderedCursorCondition*' :jvm:test --tests '*StreamCompilerTest.orderedCursorCondition*' --tests '*LoopCompilerTest' --tests '*ConditionalExpressionCompilerTest' --offline --no-build-cache --console=plain --parallel --max-workers=2
~~~

The focused run passed with a Gradle-reported duration of 1 minute
26 seconds. It included existing loop transfer and conditional
expression coverage.

## 2026-11-21 initial frozen candidate

The fresh offline wrapper exited 0 in **705.7185599 seconds**.
All **519 tests** passed, including 53 CLI, 306 JVM and 160 checker
tests, with zero failures, errors or skips. All 516 preceding test
identifiers remain present. The input manifests before and after the
run match for all 527 paths at SHA-256
`b553bbebf5ffadbd8aac82fe0ffbf32c7992b6798f3c5d5da19d392b59bcb6eb`.

The initial run exceeded the completion limit. Gradle had to
compile and stage the CLI after both workers began JVM tests.
JUnit recorded the first CLI suite at +379.199 seconds, compared
with +1.410 seconds in M99. The two added JVM cases took
3.625 seconds combined. Existing JVM, checker and CLI cases also
took longer in aggregate. The timing comparison, complete wrapper
log and XML reports are in `build/m100/`. An identical-input
retry began with CLI compilation and staging already complete.

## 2026-11-21 warm retry and open checkpoint

The same frozen inputs passed all 519 tests again with exit 0 in
**673.9435539 seconds**, 73.9435539 seconds over the completion
limit. The CLI started at +1.509 seconds and the JVM tests at
+1.571 seconds. Compared with M99, inherited JUnit case times
increased from 291.318 to 330.633 seconds for CLI, from 613.825
to 793.564 seconds for JVM and from 97.804 to 141.264 seconds
for the checker. The three new cases took 5.309 seconds combined.
Case durations can overlap within wrapper wall time.

A late JVM worker stack showed active semantic bootstrap in an
inherited loop-scope rejection test. A host sample found the high
performance power plan, an empty disk queue and roughly 35 GB
of available memory. The measured delay persists with warm staging
and no concrete host stall to clear. M100 remains open at the
timed validation checkpoint.

Both retry manifests match the initial 527-path manifest and hash.
The retry wrapper log, XML, manifest verification, timing comparison
and thread sample are in `build/m100-retry/`.
[Completion command and diagnosis](development-feedback.md#2026-11-21-m100-offline-validation)

## 2026-11-21 independent review round 1 and closure

**APPROVED.** The reviewer rehashed all 527 candidate inputs against M99
and confirmed SHA-256
`b553bbebf5ffadbd8aac82fe0ffbf32c7992b6798f3c5d5da19d392b59bcb6eb`.
Independent CLI probes exercised nested break and continue, a right
receiver chosen with the left binding, and distinct scalar carriers on
refined source Iterator owners. The checker accepted a same-name pull
outside the Iterator protocol in the second clause. The JVM rejected it
at line 6, column 12, without publishing an application. Probe sources,
commands and outputs are in `build/m100/review/`.

The user accepted the diagnostic timing as completion evidence for M100.
It ran all 519 tests freshly, exited 0, and took **552.1561107 seconds**
with the report-only collector's extra `--no-daemon` option. The two
prescribed runs passed 519 tests each in 705.7185599 and 673.9435539
seconds. M100 is closed and M101 uses this reviewed implementation.
[Timing evidence and exception](development-feedback.md#2026-11-21-m100-completion-decision)
