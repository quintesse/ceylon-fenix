# M154 ordered mixed assertion conditions

## 2026-11-24 investigation and implementation

The approved slice combines the Boolean list and genuine failure path
from M152, the checked String narrowing from M153, and the existing
closed union case test and conversion. [Spec 154](../../specs/154-ordered-mixed-assertion-conditions.md)
admits positive String? presence bindings and positive Integer bindings
from Integer|String. Each condition contributes its snapshot and check
to the containing executable block in order. The matching Integer value
is extracted only after its check. Later condition expressions and code
use the checker's narrowed declarations.

The JVM assertion family checks a successful mixed list, a token
initializer that reads the earlier label, closure capture of both
bindings, an implicit Integer binding, and located rejection of
unapproved shapes before emission. The CLI family checks each failure
position in a four-condition list, exact status and condition text,
operand details, evaluation cutoff, and the genuine linked runtime
error under `java.base`.

The legacy `StatementTransformer.appendViolationMessages` calls
`Util.assertIsFailed` for a failed type condition. The admitted union
has only one case that can fail this check, so the same diagnostic type
detail follows from the checked case test. No runtime metamodel or
additional artifact is needed.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest.*Assertion*' --tests '*JvmCompilerTest.assertionRequiresScalarBooleanConditionsAndLiteralDescription' :cli:test --tests '*CompileCommandTest.*Assertion*' --offline --no-build-cache --console=plain --max-workers=4
~~~

Four JVM and three CLI tests passed. The staged compiler accepted
`build/next-batch-investigator-151/mixed.ceylon` and its class-directory
application ran with `--limit-modules java.base`, producing
`read`, `label`, `score`, and `2`. A capstone slice retained
the original probe's marked label and token functions, Integer|String
parameter and return carrier, and checked Rank construction. The
packaged application ran with the same module limit and printed
`label`, `token`, `ok`, `3`, `2`, `3`, and `3`. Both
programs exited 0 with empty stderr. The capstone's exception handler
and finalizer are outside M154.

## 2026-11-24 completion validation

The fresh offline suite passed 633 tests in 531.5319165 seconds
through wrapper exit, with zero failures, errors or skips. The 615
input hashes matched before and after the run. The manifest SHA-256
is `5f459018dae7847ddb7fe40538993612e5ab57d9f2da01b0968b27bd4cad7df1`.
All 631 M153 test identifiers remain. The two new tests extend the
existing JVM and CLI assertion families.
[Command, environment and coverage](development-feedback.md#2026-11-24-m154-ordered-mixed-assertion-conditions)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M154 against `24740a6f`. The
reviewer verified the 615 frozen inputs and reused the 633-test
completion result. The independent linked class-directory probe put
the implicit Integer binding first, fed it into a Boolean check and
the later text binding, and captured both narrowed names in a closure
inside a nested block. The outer code retained the union type.

The failed Integer check produced the exact legacy type detail,
marked the other three conditions untested and skipped them. The
application printed the expected eight lines and exited 1 under
`--limit-modules java.base` using the linked original AssertionError
owner. The program and outputs are in `build/m154/review-round-1/`.
Closure verified the staged inputs against the approved candidate.
