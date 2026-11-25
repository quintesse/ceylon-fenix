# M183 original eager Singleton.map

## 2026-11-25 Implementation checkpoint

The runtime builder verifies the original Singleton.map override
against the checked `Iterable.map` declaration. It verifies that the
callback parameter receives the captured Element and returns the
method's Result. The outer Singleton constructor uses that same Result
type parameter. The emitted generic JVM method invokes
`Callable.$call$(Object)` once and constructs the result with the
caller-supplied descriptor.

The compiler links the runtime Singleton slot from separately compiled
source libraries and standalone applications. It admits an Integer
result and preserves the checked optional receiver when appropriate.
The new source-library callback signature `Integer(Integer?)` uses
the native erased slot, transports null unchanged, and describes its
one-element argument list as `Tuple<Integer?,Integer?,Empty>`.
Standalone applications adapt their own callable at the native map
boundary. The previously published runtime products are independently
identified by the pinned artifact inventory.

The Ceylon producer captures an offset and counts calls and observed
nulls. The independent Ceylon consumer uses both an explicit and
inferred Result type argument. Its Java observer checks eager timing,
null, exact box identity, cursor and result descriptor identity and
the original exception instance. The packaged standalone application
also invokes the shared runtime slot. Rejected cases cover a wrong
callback input type, the predecessor runtime and a missing owner.
[Approved scope](../../specs/r4-singleton-map-nightly-proposal.md#m183--link-and-execute-the-original-eager-singletonmap-override) ·
[Source provenance](../../IMPORTS.md#m183-original-eager-singletonmap) ·
[Reproduction commands](../usage/jvm-language-library.md#execute-the-eager-singletonmap-override)

## 2026-11-25 Focused and clean validation

The focused M183 and M182 CLI cases passed in 39.673752 seconds.

~~~powershell
.\gradlew.bat :cli:test --tests '*invokesOriginalSingletonMapEagerlyAcrossIndependentLibraries' --tests '*invokesCapturedFixedUnaryCallablesAcrossIndependentLibraries' --offline --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The clean offline invocation passed **681** fresh tests in
**597.3184236 seconds**, with all 680 predecessor tests present.
The 718-input manifests match SHA-256
`b2c5c28ce4ceb67485004bbbc8ab8b8c9b960f13a15466b0a0e89df55f9ca6d8`.
[Full validation](development-feedback.md#2026-11-25-m183-eager-singletonmap-clean-validation)

## 2026-11-25 Round-1 isolated replay

The isolated checkout used the 718 frozen inputs with no sibling
legacy checkout or seed artifacts. Offline `:cli:prepareCompiler`
executed all 15 tasks in 15 seconds. Both builds produced the
same 94-entry runtime JAR at SHA-256
`40785e0a2aa8f77d2850fa7d1694ffccc2c8f2df74294ce5edfd753653d99931`.
All 93 indexed entries matched. The only changed class from M182
was Singleton. The new binding record identifies the checked map
selection, and the inventory and omission records reflect it. The
other 73 classes matched their M182 bytes. The M182 artifact rebuilt
byte-for-byte and refused the eager map call with a located error
and no published output.

The isolated compiler and working compiler produced matching class
inventories and digests for the producer, consumer and packaged
application. Disassembly shows the consumer and application dispatch
to the runtime Singleton.map, whose callback invocation precedes
the result constructor. The observer and application produced the
same output from fresh JVMs with full verification and only
`java.base`. `jdeps --list-deps` reported only `java.base`.
Artifacts, logs and disassembly are in
`build/m183/replay-r1-verified/products/`.

## 2026-11-25 Independent round 1 and callable variance correction

Review requested changes. The candidate admitted a nullable-input
callable directly at a definite-input map site, but rejected the
same checked callable when assigned to an explicitly typed
`Integer(Integer)` local before the call.

The lowering now admits the one-way checked view from
`Integer(Integer?)` to `Integer(Integer)`. Both types use the same
native Callable interface and the widening retains the original
object and optional argument descriptor. The regression exercises
the local alias at map, checks identity through a returned view and
rejects the reverse assignment with a located diagnostic. The
round-1 clean and replay results above are retained.

## 2026-11-25 Corrected validation

The same focused command passed in 43.9293992 seconds. The fresh
canonical clean check passed all **681** tests in **595.4325293
seconds**, with every predecessor test present. The 718 corrected
frozen inputs match SHA-256
`315d503e040ea89fdf32bdad5155027c3de589b5943b97b2014fca6199ef4910`.
[Full corrected validation](development-feedback.md#2026-11-25-m183-corrected-eager-singletonmap-clean-validation)

The corrected isolated checkout staged from the same 718 inputs with
no sibling legacy checkout or seed artifacts. All 15 offline staging
tasks executed in 17 seconds. Both builds reproduced the 94-entry
runtime at SHA-256
`40785e0a2aa8f77d2850fa7d1694ffccc2c8f2df74294ce5edfd753653d99931`.
All 93 indexed entries matched. The isolated predecessor also
rebuilt byte-for-byte and refused the named-package probe with a
located missing-capability diagnostic and no output.

Both builds produced matching producer, consumer and application
class inventories and digests. Disassembly found the eager map slot
in the corrected alias call and the original consumer and application
calls. Both fresh JVMs ran the observer and packaged application
with full verification and only `java.base`.

The replay command was
`python build/m183/reproduce.py build/m183/round-2/inputs-before.json --output build/m183/replay-round2`.
The summary, disassembly and execution logs are in
`build/m183/replay-round2/products/`.

## 2026-11-25 Independent round 2 and closure

The reviewer approved frozen manifest
`315d503e040ea89fdf32bdad5155027c3de589b5943b97b2014fca6199ef4910`.
The original typed alias now runs through the eager map slot.
The independent probe observed one eager callback, retained
callable and box identity, and the original optional descriptor.
The reverse assignment gave a located error and produced no
artifact. The reviewer confirmed the clean result and isolated
replay. Probe artifacts are in `build/m183/review-round2/`.

M183 is closed within the approved eager Singleton.map scope.
The next milestone is M184's original lazy Iterable.map default.
