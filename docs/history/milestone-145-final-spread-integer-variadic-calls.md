# M145 final spreads in Integer variadic calls

## 2026-11-23 investigation and implementation

The staged checker accepted a saved `Integer[]` as the only tail
argument and after a listed tail element in
`build/m144-m146-investigation/star.ceylon`. The baseline JVM syntax
admission rejected the spread node in both calls.

[Spec 145](../../specs/145-final-spread-integer-variadic-calls.md)
admits the final-spread syntax shape for a direct name and checks the
resolved target against the existing application Integer variadic
registry. Lowering requires an `Integer*` formal, all fixed arguments
as listed expressions and the exact checked `Integer[]` operand type.
The spread-only path forwards the sequence carrier. The mixed path
uses the existing tuple terminal, including its native tuple
construction checks. Expression regions and JVM argument evaluation
preserve written order and exception cutoff.

## 2026-11-23 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*CallableCompilerTest' --tests '*TupleCompilerTest.fixedTupleSpreadDoesNotOpenOtherSpreadsOrRecoveredTailOperations' --tests '*TupleCompilerTest.fixedTupleSpreadRetainsPhysicalSequenceAndNativeFailureTiming' :cli:prepareParser --offline --no-build-cache --console=plain --max-workers=4
~~~

The initial focused check identified an interaction with the independent
syntax diagnostics in the generic callable rejection batch. Limiting the
parser-side candidate shape to a direct name without explicit type
arguments preserved the generic spread diagnostic. The final focused
run passed 44 tests in 77.1420765 seconds with exit 0 and zero failures,
errors or skips.

The staged CLI compiled the investigation fixture, and the program
printed `1` twice under `--limit-modules java.base`. The saved Tuple and
Range-backed probes still report the located producer-transport
diagnostics when widened to `Integer[]`. The new call form retains those
existing checks. Probes, logs and focused XML are in `build/m145/`.

## 2026-11-23 completion validation

The frozen candidate passed 614 fresh tests (66 CLI, 383 JVM and 165
checker) in 536.4170897 seconds with exit 0 and zero failures, errors or
skips. All 612 M144 test identifiers remain, with two additional cases.
The before and after 613-input manifests match SHA-256
`a0fa5237e5510f497f49ba81de58059d5a46fd6d1943ec2cb680121e2c662810`.
Run `python build/m145/verify-closure.py` from the repository root to
verify the working inputs and frozen documentation against that run.
The command, environment and report locations are in the
[development feedback history](development-feedback.md#2026-11-23-m145-final-spreads-in-integer-variadic-calls).

## 2026-11-23 independent review and closure

Independent review round 1 **approved** M145 against `ba7e9c4`.
The reviewer matched all 613 frozen inputs and reused the fresh
614-test run. Closure verified the working and staged inputs against
that run. The user approved a local closure commit for each milestone
in the M144–M146 batch.

The staged CLI compiled a two-package probe calling an imported alias
with fixed String and Integer arguments, dynamic empty and populated
spreads, and mixed listed and spread tails. Its 37-line trace matched
the oracle after newline normalization under `--limit-modules java.base`.
The trace confirmed evaluation order through a `let` expression and
failure cutoff in a fixed argument. Compile and run both exited 0 with
empty stderr. A separate inferred generic spread exited 1 with a
diagnostic on line 2, column 36 and published no application.
Sources, logs and classes are in `build/m145-review-round1/`.

The batch continues with the packaged M146 witness.
