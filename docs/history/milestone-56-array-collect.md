# M56 — original eager projection on Array

## 2026-11-19 implementation

M56 starts at closed M55 `65483c481ee83bc8e7bc0b9271f398356ea62e84`
under the [approved batch](../../specs/jvm-eager-collect-batch.md#m56--original-listcollect-on-an-exact-array).

Direct and explicitly retained `collect` on exact invariant Array
receivers call the checked original List body. Direct calls can infer a
closed Result. The caller retains the checked `[Result+]|[]` result.
The empty branch returns canonical Empty. The nonempty branch creates a
local List, constructs a fresh backing Array from that List, and executes
the original ArraySequence constructor. Receivers are evaluated before
callback arguments. A retained callable captures its receiver once.

The implementation newly executes five original callable bodies.
These are List.collect, the local getFromFirst, List.getElement,
List.iterator and the cursor's next. The local List and cursor state
initializers are also executed. The cursor snapshots the projected List's
size, increments its index before invoking getElement and returns Finished
when exhausted. Both the input Array and the projected List inherit the
same verified getElement implementation. A null input tests the input
Array's Element bit before the callback. A null callback result tests
the projected List's Result bit after the callback. The Array copy and
the backed ArraySequence use that same Result bit.

There are two bounded native adaptations. The native Array collect
forwarder targets the verified List body, and the private list constructor
allocates from the projected List size and pulls one cursor exactly that
many times. Both use the existing private reference representation.
The streamed Array constructor continues to traverse its source to Finished.
The eight compared Ceylon sources match the pinned upstream blobs.
[Source locations and provenance](../../IMPORTS.md#m56-original-eager-projection-on-array)

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 and reported 1 minute 33 seconds.
It passed 15 checker, 23 JVM and two CLI tests. The first run exposed
an unsupported empty stream literal in the fixture, invalid syntax for
the retained signature in the checker test, and an incorrect source
line in the demand test. The final run verifies the corrected fixtures
and anchors. Logs and focused XML reports are under `build/m56/`.

The demand probe calls collect without reading or iterating its result.
It observes callback effects before return and checks IR and source-map
anchors for the original List and cursor, the native indexed read and
the ArraySequence constructor assertion. The shared oracle checks
callback order, factory effects, repeated traversal, canonical empty,
stored null and reference identity. The private-owner test checks fresh
storage and the applied Result bit on an entirely present nullable
projection. It also injects invalid nulls at the input and callback
boundaries and observes the original assertion on each receiver. The
failure harness checks that a thrown callback propagates at the call
after the expected prefix of receiver, factory and callback effects.
Separate invalid inputs verify located diagnostics and unpublished
outputs for an incompatible callback, premature nonempty assignment,
and unsupported List, Iterable, projected Array and Sequential receivers.

The staged CLI compiled the approved example and printed `4`, `7`,
`saved`, `null`, `7`, `null`, `7` on separate lines. The shared CLI
oracle covers both application class-directory and JAR launches. The
existing explicitly linked CLI test runs its boxed Integer fixture with
a retained collect in both package forms.

From the project root, the staged example was compiled and launched with
these commands.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m56/basic --entry run build/m55-collect-planning/array.ceylon
java --limit-modules java.base -cp build/m56/basic/classes org.eclipse.ceylon.fenix.generated.Program
~~~

The separately built boxed Integer runtime linked to the approved
example and the shared 1,299-line stream fixture. Both class-directory
and JAR launches for each program exited 0 under `java --limit-modules
java.base`, matched their stdout oracles and produced empty stderr.
The script, log and per-launch streams are under `build/m56/linked*`.

The eight in-tree Ceylon blobs match the pinned upstream revision
`060c4faecbcf0f334565832354683b4bb1d31e2c`, recorded in
`build/m56/upstream-blobs.txt`. The sibling checkout supplied those
comparison hashes. The compiler and validation commands use bundled
resources and explicit staged dependencies.

## 2026-11-19 frozen candidate and completion

The fresh offline suite exited 0 in **476.5774336 seconds** with
**414 tests** and zero failures, errors or skips. All 501 frozen inputs
matched before and after. Manifest SHA-256
`d57d08c17ea2e973f025bddb178f89434112d485c983bd96a5436b3931456dc1`.
[Command, environment and coverage](development-feedback.md#2026-11-19-m56-offline-completion)

## 2026-11-19 independent review, round 1

**APPROVED** against M55 `65483c481ee83bc8e7bc0b9271f398356ea62e84`.
The reviewer independently enumerated and rehashed the 501 live inputs.
Both manifests matched SHA-256
`d57d08c17ea2e973f025bddb178f89434112d485c983bd96a5436b3931456dc1`.
The wrapper log shows fresh CLI, JVM and checker tasks. Their archived
XML reports contain 45, 244 and 125 passes respectively, with zero
failures, errors or skips. The wrapper exited 0 in 476.5774336 seconds.

The reviewer verified the eight bundled Ceylon blobs against the pinned
upstream revision and independently relaunched all four explicitly
linked class-directory and JAR outputs. Each launch matched its stdout
oracle and produced empty stderr.

Two independent staged CLI probes covered a retained Null result,
Null-only input, Float to nullable Integer projection, and an unrelated
source class with its own collect member. A direct call with a local
binding in the callback argument printed the receiver effect before
the binding and factory effects. It projected both inputs before
return and replayed the saved values. Both programs compiled and
launched successfully.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m56-review/projection --entry run build/m56-review/projection.ceylon
java --limit-modules java.base -cp build/m56-review/projection/classes org.eclipse.ceylon.fenix.generated.Program
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m56-review/order --entry run build/m56-review/order.ceylon
java --limit-modules java.base -cp build/m56-review/order/classes org.eclipse.ceylon.fenix.generated.Program
~~~

## 2026-11-19 milestone closure

The approved batch authorizes one local commit per independently
verified milestone. Before committing M56, the closure check verified
all 501 live inputs and staged Git blobs against the reviewed manifest.
The exact staged paths and verification record are under
`build/m56/closure/`.

M57 starts from this closed milestone and extends dispatch to the
original ArraySequence and Empty refinements under the same approved
batch. [M57 scope](../../specs/jvm-eager-collect-batch.md#m57--original-arraysequencecollect-and-emptycollect)
