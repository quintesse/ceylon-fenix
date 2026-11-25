# M184 original lazy Iterable.map

## 2026-11-25 Checked binding and implementation

The planning javac probe tested one generic erased map slot on a
separate Iterable owner. The corresponding Singleton retained the
existing Sequence interface while adding Iterable
with a Java Void parameter to carry the logical Nothing absence.
Javac generated a covariant bridge for the eager override. The
negative probe tried inheriting the public Iterable through both
Sequence and List with different absence parameters. Javac rejected
that alternative. The planning Java sources are under
`build/r4-m184-planning/`.

The runtime builder explicitly selects the original Iterable source
through the resource provider. The bootstrap pins its bytes and
verifies the original comprehension, including the bound element,
callback, `this` and result `Iterable<Result,Absent>`. The generated
default retains the receiver, result descriptor and callback. Each
cursor acquires its own upstream iterator and invokes the callback
only on a data pull, including null. Each exhausted cursor returns
canonical Finished. The separate runtime product pins its full
inventory and preserves the previous eager-only product.

Two separately compiled Ceylon libraries supply the nullable stream
and its consumer. The projected Java Iterable is installed on the
witnessed source producers and on Singleton. The source-library
boundary preserves logical nullable element and Null absence
arguments despite Java using the same Integer box for both element
types. The existing sequence owners keep their individual
dispatch contracts. Empty's `map => this` is outside the new
boundary, so the library compiler rejects widening an Empty value
to that Java Iterable representation.

The combined Java observer checks both the original eager body and
the default across independent artifacts. It records zero projection
calls at map construction and iterator acquisition, observes 42 and
99 from 41 and null, interleaves independent cursors, and checks
repeated exhaustion. A failure on the null pull retains the exact
thrown instance and the cursor resumes at the next upstream item.
The observer also checks descriptors and defining artifact identity.
The CLI test inspects the interface invocation and covariant bridge,
the fixed-unary call on cursor advance, the missing predecessor
capability, and the existing eager execution and refusal cases.
[Approved scope](../../specs/r4-singleton-map-nightly-proposal.md#m184--link-and-execute-the-original-lazy-iterablemap-default) ·
[Source provenance](../../IMPORTS.md#m184-original-lazy-iterablemap) ·
[Reproduction commands](../usage/jvm-language-library.md#execute-the-lazy-iterablemap-default)

## 2026-11-25 Focused and clean validation

The focused maps and M182 Callable CLI cases passed in 45.5310528
seconds. The canonical clean check passed **681** fresh tests in
**600.0769469 seconds**. The edited map test retains eager coverage
and adds the lazy default. All other test identifiers remain.

~~~powershell
.\gradlew.bat :cli:test --tests '*invokesOriginalMapsAcrossIndependentLibraries' --tests '*invokesCapturedFixedUnaryCallablesAcrossIndependentLibraries' --offline --console=plain --max-workers=4
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The 720 frozen inputs match SHA-256
`9a42fd3ae97237ce92df91ba93ccc6e264bd5faa3984026ba175ad602bf68aae`.
[Full validation](development-feedback.md#2026-11-25-m184-lazy-iterablemap-clean-validation)

## 2026-11-25 Round-1 isolated replay

The isolated checkout reconstructed the 720 frozen files with no
sibling legacy checkout or seed artifacts. Offline compiler staging
executed all 15 tasks in 17 seconds. The working and isolated builds
produced the same 98-entry runtime at SHA-256
`321e7f8f0d4df2f75b55f0b0cdb5c3bc6b96ee34e646c82fdf45a81aa6f791d6`.
All 97 indexed entries match, including a byte-identical rebuild of
the 94-entry predecessor as a separate runtime. The three lazy
projection classes are new. Singleton is the only changed class
and 73 classes retain their predecessor bytes. The remaining
changes are the binding, provenance, omission and inventory records.

The two checkouts produced matching class inventories and digests
for the producer, consumer and packaged eager control. Both fresh JVMs
used `-Xverify:all --limit-modules java.base` and returned the same
observer and control output. Disassembly identifies the Ceylon
interface call, result-only default, covariant bridge and separate
cursor pull. `jdeps --list-deps` reported only `java.base`. The older
runtime refused the named-package lazy-map probe.

The replay command was
`python build/m184/reproduce.py build/m184/completion/inputs-before.json --output build/m184/replay`.
The summary, inventories, disassembly and logs are in
`build/m184/replay/products/`.

## 2026-11-25 Independent round 1 and corrections

Review confirmed the runtime, default timing, descriptors, replay and
existing M183 artifact execution against the new runtime. Two checked
source-library forms required changes. A chained call from map to a
single cursor pull worked, while saving the same Iterable or Iterator
in an immutable local failed. A producer could call `this.map` but
could not call the same inherited method with an implicit receiver.
The independent probes are in `build/m184/review-round1/`.

The source-library validator now admits immutable, eagerly initialized
locals of the projected Iterable and Integer Iterator types using the
existing checked transport rules. The lowering recognizes the
unqualified declaration only inside an admitted source producer and
uses the existing public interface slot on its implicit receiver.
The combined CLI fixture checks the local chain's interface calls and
single acquisition and pull, and checks lazy timing and exhaustion
through the implicit dispatch. The runtime artifact is the same as
round 1.

A related checked covariance probe found that the private stream
transport guard also rejected an Integer-to-optional Integer view.
The projected path now accepts that checked view and retains the
same object and descriptor. The witness checks it through a return
and an immutable alias, and rejects the reverse assignment.

## 2026-11-25 Corrected validation

The same focused command passed in 46.8435287 seconds. The canonical
clean check passed all **681** fresh tests in **603.3814052 seconds**,
with every round-1 test identifier retained. The 720 corrected
frozen inputs match SHA-256
`ef20c7597b807cfdc231122ddf06b985285f350d9ddb1a5ad2cd1255825d6a98`.
[Full corrected validation](development-feedback.md#2026-11-25-m184-corrected-lazy-iterablemap-clean-validation)

The isolated checkout staged all 15 tasks offline in 17 seconds from
the corrected 720-input manifest. The runtime, its 97 indexed
entries and the previous eager-only product reproduce byte-for-byte.
The independent producer, consumer and packaged control class
inventories match the working build. The disassembly also shows
`invokeinterface` through the saved values and in the implicit
producer call. Both fresh JVMs ran the corrected observer and the
eager control with full verification and only `java.base`. The
isolated compiler rejected the lazy probe with the predecessor
runtime and left no output.

The replay command was
`python build/m184/reproduce.py build/m184/round-2/inputs-before.json --output build/m184/replay-round2`.
The summary, disassembly and logs are in
`build/m184/replay-round2/products/`.

## 2026-11-25 Independent round 2 and closure

The reviewer approved frozen manifest
`ef20c7597b807cfdc231122ddf06b985285f350d9ddb1a5ad2cd1255825d6a98`.
The reviewer rebuilt the original local and implicit-call reproducers
with an empty source producer. Their cursors returned canonical
Finished without invoking the projection, and disassembly identified
the public interface slot. Review also confirmed the bounded
covariance and its reverse rejection, the clean suite, and the
isolated replay. Probe artifacts are in `build/m184/review-round2/`.

M184 is closed within the approved lazy Iterable.map scope.
The next milestone is M185's packaged common dispatch site.
