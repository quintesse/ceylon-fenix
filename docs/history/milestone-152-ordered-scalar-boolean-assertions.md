# M152 ordered scalar Boolean assertions

## 2026-11-24 investigation and implementation

The checker accepted the Boolean assertion probes in
`build/next-batch-investigator-151/` and
`build/r3-r4-batch-152-investigation/`. The previous application JVM
syntax gate excluded the statement. The sibling checkout's original
`AssertionBuilder`, assertion condition lowering and scalar diagnostic
utilities at `060c4faecbcf0f334565832354683b4bb1d31e2c` provided the
reference for status rows, literal descriptions, source spans, operand
details and ordering. The compiler builds and runs the new path from
the supplied program text and its existing packaged resources.

[Spec 152](../../specs/152-ordered-scalar-boolean-assertions.md)
lowers each condition to an ordered guard. The failure message is
created inside that guard from the original application source span
and checked description. A direct scalar comparison captures operands
for both the test and its possible failure details. An admitted
chained Integer comparison captures all three operands in written
order for the assertion diagnostic. The application uses the existing
AssertionError owner and its runtime slice or embedded staging.

The JVM cases exercise exact comparison details, condition status,
source locations and unsupported forms. The CLI case uses CRLF source
input and observes comment retention, literal escape interpretation,
single evaluation with cutoff, genuine failure and runtime ownership
under `--limit-modules java.base`.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest' :cli:test --tests '*CompileCommandTest.orderedBooleanAssertionsCutOffEffectsAndKeepTheOriginalError' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat :cli:test --tests '*CompileCommandTest.orderedBooleanAssertionsCutOffEffectsAndKeepTheOriginalError' --offline --no-build-cache --console=plain --max-workers=4
~~~

All 26 JVM cases passed in the first command. The CLI expectation
initially used LF for status rows on the Windows host. The follow-up
passed in 7.0896296 seconds with runtime line separators between
rows and LF inside the multiline condition. Both class-directory
launches printed only the six expected effect lines and exited 1
with the original assertion error and exact message prefix.

The staged `booleans.ceylon` probe printed `1` and `-2` and
failed before the final condition. Its source, output, focused
logs, and XML are in `build/m152/`.

## 2026-11-24 completion validation

The frozen candidate passed 629 fresh tests (70 CLI, 394 JVM and 165
checker) in 465.4178053 seconds with exit 0 and zero failures, errors
or skips. It retains all 626 M151 test identifiers. The before and
after 615-input manifests match SHA-256
`c2840f67e6957a9a0bfe22820803d79dc5ecb9a203c40ef642ff27669ca46cdb`.
Run `python build/m152/verify-closure.py` from the repository root to
verify the working inputs and frozen documentation. The command,
environment and report locations are in the
[development feedback history](development-feedback.md#2026-11-24-m152-ordered-scalar-boolean-assertions).

The candidate is ready for independent review against `ef678fa`.

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M152 against `ef678fa`.
The reviewer matched the 615 frozen inputs and reused the 629-test
completion result. Closure matched the working and staged inputs
to the reviewed candidate.

The independent probe exercised direct and negated Integer chained
comparisons with marked lower, middle and upper operands. Each
operand ran once in written order. A condition that threw
OverflowException reached its surrounding catch and skipped the
remaining condition. The final false lower comparison still
captured all three operand values and reported the exact condition
text with values `3`, `2` and `1`. It skipped the later condition
and statement. Class-directory and JAR runs matched the eight-line
effect trace under `--limit-modules java.base` and exited 1 with the
genuine assertion error. The probe and outputs are in
`build/m152/review-round-1/`.
