# M156 catchless try/finally

## 2026-11-24 investigation and implementation

[Spec 156](../../specs/156-catchless-try-finally.md) admits an
application protected block and cleanup without a catch clause.
The lowerer retains the ordered list of checked clauses and the
emitter writes the corresponding JVM `try/finally` structure.
The typed-catch path still lowers its protected block and handler
with the established cleanup containment and source mapping.

The JVM witness checks sibling lexical scopes, fallthrough, nested
cleanup around a marked return, both loop transfers, and preservation
of the original body failure after normal cleanup. It also checks that
a cleanup call's failure replaces a pending return, continue or body
failure and preserves the replacement instance. The existing boundary
case covers catchless resources and explicit transfers that would
leave a cleanup.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest.*Catch*' --tests '*JvmCompilerTest.catchlessFinally*' --tests '*JvmCompilerTest.unsupportedExceptionShapesStopBeforeEmissionAndPublication' :cli:test --tests '*CompileCommandTest.*Catch*' --tests '*CompileCommandTest.catchlessFinally*' --tests '*CompileCommandTest.lazyEntryMapStopsAtTypedFailureAndRunsCleanupInClassesAndJars' --offline --no-build-cache --console=plain --max-workers=4
~~~

Four JVM and four CLI tests passed. The new CLI case runs a Rank
capstone with real mixed assertions, one catchless finalizer and
an outer AssertionError handler. The embedded class directory and
JAR print the same 15 lines and exit 0 with empty stderr under
`java.base`. The emitted Java and source map show the cleanup and
the outer catch.

The staged compiler source launcher also built the original
investigator capstone with the boxed Comparison runtime. Its linked
class directory and JAR produced the same 15-line result under
`java.base` with exit 0 and empty stderr. Null text skipped the
token read, both failed assertions skipped rank effects, and cleanup
preceded the invalid marker on both failures. The compiled application
used the runtime's AssertionError owner. The expected catch-type warning
appeared during compilation.

A separate catchless cleanup with explicit `return;` received the
checker warning and the compiler's located existing cleanup boundary
diagnostic at line 3, column 15. The launcher exited 1 and left the
output absent. Logs and probes are under `build/m156/`.

## 2026-11-24 completion validation

The fresh offline suite passed 637 tests in 535.3179092 seconds with
exit 0 and zero failures, errors or skips. The matching 615-input
manifests have SHA-256
`0c8f73ea5833dedb583a0e1d086301ff372844b458f97c3b8b89b6d318d37b37`.
All 635 M155 test identifiers remain. The JVM and CLI each add one
case to the existing try and cleanup families.
[Command, environment and coverage](development-feedback.md#2026-11-24-m156-catchless-tryfinally)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M156 against `8957d5c`. The
reviewer verified the 615 frozen inputs and reused the 637-test
completion result. The independent probe placed two inner catchless
finalizers inside an outer cleanup. Both ran before the exact handler,
which received the original OverflowException instance. The outer
cleanup also contained a loop with local continue and break transfers.

The class directory and JAR printed the expected nine lines under
`java.base` with exit 0 and empty stderr. The compiler retained three
expected warnings. Changing the handler to the other exact failure
type produced a located rejection at line 6, column 19 and no output.
The sources and outputs are in `build/m156/review-round-1/`. Closure
matched staged inputs to the approved candidate.
