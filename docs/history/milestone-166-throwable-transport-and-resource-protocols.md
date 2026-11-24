# M166 Throwable transport and resource protocols

## 2026-11-24 implementation

[Spec 166](../../specs/166-throwable-transport-and-resource-protocols.md)
adds nullable and present Throwable views with a private
`java.lang.Throwable` carrier. Exact OverflowException and
AssertionError operands widen by reference. The exact catch and
explicit throw kinds stay separate. Positive `exists` uses the
saved reference for the present view. The original checked
`Throwable.cause` property dispatches to JVM `getCause()`.

Bootstrap verifies the existing Throwable, Usable, Destroyable
and Obtainable bytes and their checked model. When an application
references an original resource protocol, the existing interface
lowering emits all three original interfaces as application-private
owners. Usable's checked cases are Destroyable and Obtainable.
The generated subinterfaces extend that common parent and expose
the original `destroy`, `obtain` and `release` slots. Source
refinements and dispatch use the normal member identity path.

All four bundled source files match the pinned upstream blobs at
`060c4faecbcf0f334565832354683b4bb1d31e2c`. The pinned
`AbstractTransformer.java` erases the checked Throwable type to
the platform Throwable. The pinned native Exception and AssertionError
owners call the platform `getCause()`. Fenix's existing native
exception classes already have that platform ancestry. The
sibling checkout supplied provenance evidence only.
[Import record](../../IMPORTS.md#m166-throwable-and-resource-protocol-declarations)

The staged M162 frontend accepted the optional input and protocol
refinements. The JVM lacked the Throwable carrier and admitted source
protocol declarations. The implementation introduces no cross-artifact
runtime ABI. Production build wiring and generators are unchanged.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*BootstrapTest' :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat :typechecker:test --tests '*BootstrapTest' :jvm:test --tests '*JvmCompilerTest.resourceProtocolDemandUsesIdentityAndThrowableMembersStayBounded' --tests '*JvmCompilerTest.*Catch*' --tests '*JvmCompilerTest.unsupportedExceptionShapesStopBeforeEmissionAndPublication' :cli:test --tests '*CompileCommandTest.resourceProtocolsKeepThrowableIdentityWithEmbeddedAndExplicitOwners' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest.resourceProtocolDemandUsesIdentityAndThrowableMembersStayBounded' :cli:test --tests '*CompileCommandTest.resourceProtocolsKeepThrowableIdentityWithEmbeddedAndExplicitOwners' --offline --no-build-cache --console=plain --max-workers=4
~~~

Bootstrap verified the model and rejected corrupted versions of each
of the four pins. The existing exact-catch and rejection cases also
passed in the initial focused JVM run. The corrected fixture renamed
a parameter that had used Ceylon's reserved word `value`. It verifies
that source homonyms do not select the original protocols or cause
property. A broad Throwable throw and other Throwable members still
receive located diagnostics before emission or publication.

The real CLI compiled the same typed fixture in embedded mode and
with the verified ordering runtime. A Java observer ran under
`--limit-modules java.base` in both modes. It confirmed the three
private interface owners, their common parent, the
`(java.lang.Throwable)void` slots and the no-argument `obtain` slot.
The source calls produced the same 15-line trace with exit 0 and
empty stderr. Both exact failure types retained identity through
present and nullable helper boundaries. The observer added a cause
to an instance of each exact failure class and verified its identity
after the Ceylon `exists` guard and cause read. The initial nil causes
were also observed.

Embedded output carries the established OverflowException, Exception
and AssertionError owners. Linked output uses the corresponding
owners in the ordering runtime. Neither output introduces a
ceylon.language.Throwable owner, and source maps attribute the
three private interfaces to their original Ceylon units. The focused
reports and logs are in `build/m166/`.

## 2026-11-24 completion validation

The fresh offline suite passed all 654 tests in 591.3822399 seconds
with exit 0 and zero failures, errors or skips. All 652 M165 test
identifiers remain. The 622-input before and after manifests match
SHA-256 `a289c13a3035f7864a64557d7a698a30a9a3a7637532fa4363e14266f0da83a6`.
The CLI's first test started after 1.485 seconds. Compilation and
execution use the existing local build and provisioned dependencies.
The sibling checkout was read separately to compare provenance.

[Command, environment and coverage](development-feedback.md#2026-11-24-m166-throwable-transport-and-resource-protocols)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M166. The reviewer verified the
622 frozen inputs, specification and import record, and reused the
654-test completion evidence. An independent Throwable-only
application verified alias handling, single evaluation, presence and
identity under `java.base`. It selected no resource protocol owners.
Separate probes confirmed located rejection of Throwable-typed stored
state, resource syntax, and a Throwable signature in an entryless source
library. The source and command results are under
`build/m166/independent-review/`.

Closed within [spec 166](../../specs/166-throwable-transport-and-resource-protocols.md)
under the approved batch. M167 follows with single Destroyable resources.
