# M165 multiple exact catches

## 2026-11-24 implementation

[Spec 165](../../specs/165-multiple-exact-catches.md) lets a plain JVM
application try use one explicit clause for each of the two admitted
concrete failure types. The lowering validates checked declaration
identity and retains source order. The existing IR and Java emitter
already support an ordered clause list.

When lowering a protected block inside an active cleanup, lowering
adds both local catch kinds to the cleanup's prior coverage. It
restores that coverage before each handler. Each handler then has
its own binding, and explicit throws can rely on enclosing handlers
within the cleanup's control scope. A sibling handler provides no
coverage for another handler. Resources and general Throwable
transport remain outside this milestone.

The staged M162 baseline typechecked two distinct exact catches
and rejected them at the JVM syntax gate. The existing concrete
exception owners and build wiring are used without source changes.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest.*Catch*' --tests '*JvmCompilerTest.unsupportedExceptionShapesStopBeforeEmissionAndPublication' --tests '*JvmCompilerTest.*Finally*' :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All five focused cases passed after renaming a witness binding that
used the reserved word `outer`. The new application exercises both
exact handlers, skipped handlers on normal completion, propagation
through an unmatched inner catch, and identity through a rethrow.
A throw from one handler reaches an enclosing handler and bypasses
its sibling. Inside a finally block, each exact kind can be handled
by one nested try, and an enclosing handler within the cleanup
can still handle a failure raised by the inner handler.

The existing rejection test now checks a union catch, duplicate
catch types including a checked alias, and a handler trying to
rely on a sibling type to throw explicitly out of cleanup. The
last case receives an unsupported diagnostic at the throw before
emission or publication. The duplicate is a semantic diagnostic
at the second binding. The old two-distinct-catch rejection moved
to positive execution coverage.

The staged CLI typechecked and compiled the positive source and
ran the generated classes under `java.base`. The program matched
the 14-line trace with exit 0 and empty stderr. The checker and
compiler retained the existing warnings for AssertionError
catches and control directives within finally.

~~~powershell
java --class-path "cli/build/parser/lib/*" cli/typecheck.java build/m165/catches.ceylon
java --class-path "cli/build/parser/lib/*" cli/compile.java --out build/m165/class-directory --entry run build/m165/catches.ceylon
java --limit-modules java.base --class-path build/m165/class-directory/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The source, expected trace, command results and focused reports
are in `build/m165/`.

## 2026-11-24 suite timing checkpoint

The first full offline invocation passed all 652 tests with exit 0
and zero failures, errors or skips in 651.7190669 seconds. Build
and staging tasks were current. The JVM and typechecker tests
started about 1.6 seconds after launch and filled the four slots.
The CLI's first test started at 128.574 seconds and the CLI tests
took 522.981 seconds. The stopwatch, XML, frozen inputs and start
offsets are in `build/m165/first/`.

## 2026-11-24 completion validation

The same offline command on the same frozen inputs passed all 652
tests with exit 0 and zero failures, errors or skips in 532.7975393
seconds. The CLI's first test started after 1.460 seconds. All 651
M164 test identifiers remain. The 620-input before and after manifests
match SHA-256 `37ab4138d028e14e2338f94f3597c3447547aa36b0c32425f6fea06c997ad80d`.
The build and compiler use the local Gradle projects and provisioned
dependencies. This change adds no path to the sibling checkout.

[Command, environment and coverage](development-feedback.md#2026-11-24-m165-multiple-exact-catches)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M165. The reviewer verified
the 620 frozen inputs and reused the 652-test completion evidence.
The independent staged CLI probe confirmed that cleanup runs before
the return from the protected block and either handler. A failure
raised by a callee during cleanup replaces the pending return and
retains its identity. The program ran under `java.base` with exit 0
and empty stderr. A separate probe typechecked a broad second handler
and received a located unsupported diagnostic at that handler. The
probe sources and command results are in `build/m165/independent-review/`.

Closed within [spec 165](../../specs/165-multiple-exact-catches.md)
under the approved batch. M166 follows with Throwable transport and
resource protocol dispatch.
