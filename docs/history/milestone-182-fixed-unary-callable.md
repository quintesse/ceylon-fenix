# M182 captured fixed-unary native Callable

## 2026-11-25 Implementation checkpoint

The fixed-unary runtime product stages the pinned AbstractCallable
projection with its original constructor, dispatch and variadic
forwarders. The two static spread helpers and their Util import are
omitted. The new TypeDescriptor variant takes both logical arguments
for exactly the native AbstractCallable class. Its other owners retain
their Java arity rules, and the earlier optional Singleton product
retains its original payload.

The compiler uses the checked `Integer(Integer)` shape in source-library
signatures. It reuses checked lambda bodies, lexical capture cells and
expression evaluation order. Each generated closure is a private nested
class owned by its defining library class or object. The unary override
unboxes its argument, executes the checked body and boxes the result.
The caller invokes the erased Callable slot and unboxes the result.
Library inventory and collision checks include the closure classes.

Independent Ceylon producer and consumer artifacts supply and apply the
closures. The Java observer checks native dispatch, capture-cell sharing
and independence, ordering of the return and argument descriptors,
defining loader identity, wrong arity and argument box, same-instance
failure propagation through a Ceylon wrapper, and all four fixed-prefix
variadic forwarding methods using the canonical empty tail.
[Approved scope](../../specs/r4-singleton-map-nightly-proposal.md#m182--export-a-captured-fixed-unary-native-callable) ·
[Source provenance](../../IMPORTS.md#m182-native-abstractcallable-and-logical-argument-descriptor) ·
[Reproduction commands](../usage/jvm-language-library.md#export-and-invoke-a-captured-fixed-unary-callable)

## 2026-11-25 Focused and clean validation

The focused run passed the new CLI and builder cases and the M181
optional Singleton regression in 37.2018436 seconds through wrapper
exit.

~~~powershell
.\gradlew.bat :cli:test --tests '*invokesCapturedFixedUnaryCallablesAcrossIndependentLibraries' --tests '*retainsOptionalSingletonDescriptorsAndCursorNullAcrossArtifacts' :jvm:test --tests '*rejectsMissingCallableSourceAndChangedCallableDescriptorBeforePublication' --offline --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The clean offline invocation passed **680** fresh tests in
**583.8350774 seconds**. The 713-input manifests match SHA-256
`d820beae9234a0e3ad42ea0585fd9a02ae3bdee49cc494a1d1e20fc87098935e`.
The rejection cases cover wrong source argument and result types, an
unsupported callable signature, the predecessor runtime, a runtime
missing AbstractCallable, and an explicit dependency owning the
producer package. Existing and unpublished outputs were verified.
[Full validation](development-feedback.md#2026-11-25-m182-fixed-unary-callable-clean-validation)

## 2026-11-25 Isolated source replay

The isolated checkout contained exactly the 713 frozen inputs with
no sibling legacy checkout or seed artifacts. Offline staging ran all
15 tasks in 17 seconds.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The isolated and working builds produced byte-identical 93-entry
runtime JARs at SHA-256
`64883ae4156aa93f8e9fd64f4314456b6d5be9266f84e6bef5a008cee26b95d8`.
The 92 indexed entries matched their lengths and hashes. Compared
with the independently rebuilt M181 runtime, the new product adds
AbstractCallable and its binding record, replaces TypeDescriptor and
updates the provenance, inventory and omission records. The remaining
72 predecessor classes are identical. The M181 rebuild reproduced
`744a93b361a9c21871bbe810a0e4c71f3019da147e9699e9c81237c29fbff3ee`.
It refused the M182 producer at its exported callable signature with
exit 1 and no output JAR.

Both compiler builds generated identical class inventories and class
digests for the independent producer and consumer. Disassembly shows
the producer's three nested subclasses, the consumer's own wrapper,
and the erased `invokeinterface` dispatch in both the consumer and its
wrapper. `jdeps --list-deps` reported only `java.base`. The working and
relocated isolated artifacts both passed the same Java observer in a
new JVM with `-Xverify:all --limit-modules java.base`.

The replay command was
`python build/m182/reproduce.py build/m182/completion/inputs-before.json --output build/m182/replay`.
Logs, class inventory, disassembly and artifacts are in
`build/m182/replay/products/`.

## 2026-11-25 Independent round 1 and property invocation correction

Review requested changes. The original candidate rejected direct
invocation of a checked callable-valued property such as
`bundle.step(item)`, even though reading the same property into a
local value and invoking that local succeeded. Both qualified and
unqualified property calls belong to the admitted unary scope.

Source-library validation now distinguishes a checked method from a
property whose value is callable. Lowering sends the property through
the ordinary read and indirect-call paths. The regression exercises
qualified and unqualified property calls and a local alias. Its Ceylon
receiver increments a counter when evaluated. The observer checks
one evaluation per call, and the bytecode checks one direct receiver
method invocation and one erased Callable invocation at each site.
The first frozen suite and replay above are retained as round-1 evidence.

## 2026-11-25 Corrected validation

The same focused command passed in 38.1949904 seconds. The fresh
canonical clean check passed all **680** tests in **581.6924375
seconds**, with every predecessor test present. The 713 corrected
frozen inputs match SHA-256
`2a104f925abd03d713068a158fe950e993f74dcdd32fb917f54c3bce6e1070ac`.
[Full corrected validation](development-feedback.md#2026-11-25-m182-corrected-fixed-unary-callable-clean-validation)

The isolated replay staged all 15 tasks in 17 seconds from the
corrected manifest. It reproduced the same 93-entry runtime digest
`64883ae4156aa93f8e9fd64f4314456b6d5be9266f84e6bef5a008cee26b95d8`
and matched all 92 indexed entries. The isolated and working compilers
generated identical class inventories and digests for both libraries.
Disassembly confirmed that the direct property call and aliased call
each evaluate the receiver method once, then invoke the erased Callable
slot once. Both Java observers passed in fresh, fully verified JVMs
limited to `java.base`.

The command was
`python build/m182/reproduce.py build/m182/round-2/inputs-before.json --output build/m182/replay-round2`.
The replay summary, artifacts, disassembly and logs are in
`build/m182/replay-round2/products/`.

## 2026-11-25 Independent round 2 and closure

The reviewer approved frozen manifest
`2a104f925abd03d713068a158fe950e993f74dcdd32fb917f54c3bce6e1070ac`.
The independent probe reran the original property invocation
reproduction. The getter ran once, the call returned 42, and a
throwing callback propagated the original exception instance. The
review also verified private and packaged callable behavior and
confirmed the clean test result and reproduced artifact hashes.
Independent probe artifacts are in `build/m182/review-round2/`.

M182 is closed within the fixed-unary Integer callable scope.
The next milestone is M183's original eager Singleton.map override.
