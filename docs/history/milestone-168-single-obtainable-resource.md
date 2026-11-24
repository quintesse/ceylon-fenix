# M168 single Obtainable resource

## 2026-11-24 implementation

[Spec 168](../../specs/168-single-obtainable-resource.md) adds one
resource expression of an admitted concrete source Obtainable class
or the exact original Obtainable interface. Its reference is saved
before the verified `obtain()` slot runs. Only a successful obtain
enters the protected lifetime, which uses the existing M167 cleanup
sequence with the verified `release(Throwable?)` slot. Receiver
identity, null completion, primary failure and suppression use the
same private carrier and original checked declarations.

The structure follows the pinned `StatementTransformer.java`
reference in the [M167 record](milestone-167-single-destroyable-resource.md).
The acquisition call precedes the internal failure tracking and
cleanup, while user catch and finally still wrap the whole statement.
No bootstrap bytes, runtime owners or build wiring change.

The syntax gate now leaves the checked type to distinguish Destroyable
construction from an Obtainable expression. The checker can therefore
issue its original diagnostic on saved or factory-produced Destroyable
values. Resource lists and wider resource carriers still receive a
located unsupported diagnostic before publication.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest.*Resource*' --tests '*JvmCompilerTest.unsupportedExceptionShapesStopBeforeEmissionAndPublication' :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All four focused tests passed after correcting the source-line
expectation for the checker diagnostic. The resource witness runs a
saved receiver first through an effectful helper and then through the
checked interface. The helper reads once, both acquisitions act on the
same object, and the release sees null on normal completion and a
failure on unwind. The outer handler receives the original failure
after release. Failed obtain and failed expression paths skip the body
and release. A direct source construction also succeeds.

The established Destroyable observer still verifies suppression and
failure identity. The rejection suite checks resource lists, union
resource types, and saved or factory-produced Destroyable values.

The staged CLI typechecked and compiled the same positive source and
ran its classes under `java.base`. The 17-line trace matched, with
exit 0 and empty program stderr.

~~~powershell
java --class-path "cli/build/parser/lib/*" cli/typecheck.java build/m168/obtainable.ceylon
java --class-path "cli/build/parser/lib/*" cli/compile.java --out build/m168/class-directory --entry run build/m168/obtainable.ceylon
java --limit-modules java.base --class-path build/m168/class-directory/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The source, expected trace, command results and focused reports are
in `build/m168/`.

## 2026-11-24 suite timing checkpoint

The first full offline invocation passed 657 fresh tests and exited 0
in 741.2795881 seconds. The JVM and checker tests started after about
1.6 seconds and filled the four worker slots. The CLI's first test
started at 170.302 seconds and the CLI tests took 570.816 seconds.
Build and staging tasks were current. The XML, stopwatch and test
start offsets are archived under `build/m168/first/`.

## 2026-11-24 completion validation

The same offline command on the same frozen inputs passed all 657
tests in 597.9840541 seconds, with exit 0 and zero failures, errors
or skips. The CLI's first test started after 1.523 seconds. All
656 M167 test identifiers remain. The 623-input before and after
manifests match SHA-256
`27913f7b7b5de4d307efc98a02fa1df756be3cd337a2d7f3b224cbf4bc1b1830`.
The existing local projects and staged dependencies supplied the build
and compiler. No sibling checkout input was added.

[Command, environment and coverage](development-feedback.md#2026-11-24-m168-single-obtainable-resource)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M168. The reviewer verified
the 623 frozen inputs and specification and reused the 657-test
completion evidence. A staged CLI probe reassigned a source local
inside the resource body and verified that release still used the
saved original reference. The probe also checked cleanup-only
failure and release before return, with exit 0 and empty program
stderr under `java.base`. A separate source subinterface case
typechecked and received the expected located unsupported diagnostic.
The sources and results are in `build/m168/independent-review/`.

Closed within [spec 168](../../specs/168-single-obtainable-resource.md)
under the approved batch. M169 follows with ordered resource lists.
