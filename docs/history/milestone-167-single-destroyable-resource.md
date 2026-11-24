# M167 single Destroyable resource

## 2026-11-24 implementation

[Spec 167](../../specs/167-single-destroyable-resource.md) admits one direct
positional construction of a concrete nongeneric source Destroyable,
with an optional immutable resource binding. The verified original
`destroy` declaration selects the same virtual slot as an ordinary
interface call.

The existing statement IR represents acquisition as a local before
its cleanup lifetime. Constructor expression regions stay in that
lexical scope. A synthetic `try` catches the JVM Throwable, stores
and precisely rethrows the caught object, and cleans up in a lexical
`finally`. It calls `destroy` with null on normal or control-transfer
completion and with the pending failure on unwind. While a failure is
pending, a distinct cleanup failure is appended through the platform
suppression API. A cleanup rethrow of the primary skips that call.

User catch and finally clauses wrap acquisition and the entire
resource lifetime. The initializer's failure therefore reaches user
handlers without running the resource body or its own cleanup.
Existing emitter and expression sequencing code handle the resulting IR.

The reference is the pinned upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`, including
`compiler-java/src/org/eclipse/ceylon/compiler/java/codegen/StatementTransformer.java`
blob `8b489049642fba51a9bc442c744a4b5ea3f64442`. The upstream
`TryWithResource.ceylon` and `TrySelfSuppression.ceylon` tests
in `compiler-java/test/src/org/eclipse/ceylon/compiler/java/test/statement/trycatch/`
are blobs `69e20ae19793e52230ff2b331f71590c285c15c9` and
`bd916a1883d5ceb1dc6f035139c8c8170640be90`, respectively.
The sibling checkout was read for that comparison. Neither its code
nor its artifacts enter the build.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*JvmCompilerTest.*estroyableResource*' --tests '*JvmCompilerTest.unsupportedExceptionShapesStopBeforeEmissionAndPublication' --tests '*JvmCompilerTest.*Catch*' :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Six focused JVM tests passed. The resource application produced the
expected 36-line trace under `java.base`. It exercises fallthrough,
return, continue, break, a body failure and both failure points in
acquisition. Cleanup precedes the user handler and user finally.
The Java observer confirms cleanup-only propagation, the original
primary and suppressed references, and self-suppression prevention.
Its Java dependency exposes only two admitted no-argument methods
that raise the prepared failures. The observer was built separately
from that dependency after the first test run identified its main
method as outside the supported interop signatures.

The rejection case verifies located diagnostics before publication
for resource lists, Obtainable resources and factory calls. The
existing exact catch and explicit cleanup restrictions also pass.
The focused log and XML are in `build/m167/`.

A separate staged CLI smoke used exact and protocol-typed resource
bindings, a return and a user catch. Typechecking and compilation
exited 0. The generated classes under `java.base` printed the
expected nine lines and exited 0.

~~~powershell
java --class-path "cli/build/parser/lib/*" cli/typecheck.java build/m167/direct.ceylon
java --class-path "cli/build/parser/lib/*" cli/compile.java --out build/m167/direct-app --entry run build/m167/direct.ceylon
java --limit-modules java.base --class-path build/m167/direct-app/classes org.eclipse.ceylon.fenix.generated.Program
~~~

## 2026-11-24 completion validation

The fresh offline suite passed all 656 tests in 601.5914375 seconds
with exit 0 and zero failures, errors or skips. All 654 M166 test
identifiers remain. The 623-input before and after manifests match
SHA-256 `69e022f492abde4deb2cd4df2b60a4f2aa059832e79a2729b9d3528d3d80dd92`.
The CLI's first test started after 2.388 seconds. The build and
compiler used local inputs. The sibling checkout was used separately
for the provenance comparison.

[Command, environment and coverage](development-feedback.md#2026-11-24-m167-single-destroyable-resource)

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M167. The reviewer verified
the 623 frozen inputs and specification and reused the 656-test
completion evidence. An independent staged CLI probe composed separate
single-resource statements. The observer verified suppression order
from the inner cleanup to the outer cleanup and confirmed that a failed
inner acquisition triggered only the outer resource's cleanup. The
probe matched its trace under `java.base` with exit 0 and empty
stderr. The sources and results are in `build/m167/independent-review/`.

Closed within [spec 167](../../specs/167-single-destroyable-resource.md)
under the approved batch. M168 follows with single Obtainable resources.
