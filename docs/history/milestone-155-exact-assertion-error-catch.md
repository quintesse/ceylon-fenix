# M155 exact AssertionError catch and throw

## 2026-11-24 investigation and implementation

[Spec 155](../../specs/155-exact-assertion-error-catch.md) adds the
original Ceylon AssertionError to the bounded application throw and
catch path. The lowerer selects one of two concrete carriers using
checked declaration identity. In a cleanup it records the concrete
types caught by enclosing protected blocks in that cleanup. A
mismatched catch therefore cannot authorize an explicit throw that
would escape the cleanup.

The backend uses the existing pinned AssertionError class and
compiler ownership checks. The Ceylon checker retains the original
catch-type warning. An application-defined class with the same name
still uses the usual source constructor.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest.*Catch*' --tests '*JvmCompilerTest.unsupportedExceptionShapesStopBeforeEmissionAndPublication' :cli:test --tests '*CompileCommandTest.*Catch*' --offline --no-build-cache --console=plain --max-workers=4
~~~

Three JVM cases and two CLI cases passed. The runtime cases check
one message evaluation, assertion failure cutoff, identity and
rethrow, and nested handlers and cleanup using both exact types.
They verify source locations and warning propagation. The CLI cases
exercise class directories and packaged JARs under `java.base`,
check embedded and verified explicit ownership, and observe the
original message of an uncaught boxed-linked AssertionError.

A staged compiler source-launcher probe retained the capstone's
checked Rank and mixed assertions, with one OverflowException handler
on the inner try to stay within the established finalizer shape.
The packaged application used the boxed Comparison runtime and
printed the successful rank output, cleanup once for each invocation,
and an invalid marker after each failing assertion. The null input
skipped the token read. The text token skipped later rank operations.
The run exited 0 with empty stderr and the application had no
AssertionError class. The compile warning, source, package and output
are under `build/m155/`.

## 2026-11-24 completion validation

The fresh offline suite passed 635 tests in 534.6094487 seconds with
exit 0 and zero failures, errors or skips. The matching 615-input
manifests have SHA-256
`47a80ee01ca9c14b4a42302b5f2a7c3df33e8e2c51e3a7491942f0c9542aea71`.
All 633 M154 test identifiers remain. The JVM and CLI each add one
case to the typed catch families.
[Command, environment and coverage](development-feedback.md#2026-11-24-m155-exact-assertion-error-catch-and-throw)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M155 against `af50aeb`. The
reviewer verified the 615 frozen inputs and reused the 635-test
completion result. The independent probe passed both failure types
through member parameters. An OverflowException crossed an inner
AssertionError handler and reached cleanup. Nested local handlers
preserved object identity, as did the rethrow.

The Finished-only and boxed Comparison applications printed the same
eight lines and exited 0 with empty stderr under `java.base`. Both
compilers emitted the expected three catch-type warnings. The
Finished-only application staged the concrete owners and the boxed
Comparison application used its runtime JAR owners. The source and
outputs are in `build/m155/review-round-1/`. Closure matched the staged
inputs to the approved candidate.
