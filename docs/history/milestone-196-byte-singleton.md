# M196 independently compiled Byte Singleton transport

## 2026-11-25 Implementation

Starting from `80b81cb`, the `--byte-singleton` product adds
an exact checked Byte transport to the existing Float Singleton
runtime. The public constructor admits the Byte nominal descriptor
only with the runtime Byte box. Original Singleton storage, first
element, cursor and exhaustion bodies supply the transported value.
The native Byte class and its JVM protocol inventory remain as in M195.

The separate source-library ABI accepts an exact `Singleton<Byte>`
and its original `Iterator<Byte>` cursor. Lowering marks the
runtime numeric result at verified cursor pulls, retains it in
immutable locals and unboxes with `Byte.byteValue()` after checking
Finished. A conversion to a private result snapshots the value,
preserves canonical Finished and converts the payload to the
existing application-private Byte carrier. Private cursors and
erased Byte streams keep their previous representation.

The maintained witness compiles a producer and consumer separately.
A Java observer checks ordinary and registered artifact ownership,
object identity between first and pull, the exact nominal descriptors,
independently boxed wrapped and negative values, equality and hash,
and repeated canonical Finished. It rejects mismatched constructor
descriptors or payloads. Ceylon rejects incompatible generic inputs
and a source-library implementation of the runtime cursor.

The combined Ceylon witness retains its 50-line Float and collection
prefix and adds five Byte results. Its assertions exercise a private
Byte loop, first read and any callback with the new runtime. They
also cross linked pulls into a private return and mutable local and
verify resumption and canonical exhaustion.
[Approved scope](../../specs/r4-linked-numeric-witness-proposal.md#m196-transport-byte-through-the-original-singleton) ·
[Usage](../usage/jvm-language-library.md#link-byte-through-the-original-singleton) ·
[Provenance](../../IMPORTS.md#m196-original-singleton-with-a-runtime-byte-element)

## 2026-11-25 Focused validation

The Byte Singleton, Float Singleton and native Byte cases passed
in a 37.185-second wrapper invocation. The new case checks the
primitive Byte producer descriptor and the consumer's calls to
the runtime box, Singleton and Iterator.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.linksOriginalByteOwnerAndPreservesPrivateScalarCarriers' --offline --console=plain --max-workers=4
~~~

## 2026-11-25 Clean validation

The clean offline wrapper passed all 688 tests and executed all
27 tasks in 523.0258487 seconds. The 776 frozen inputs matched
before and after at SHA-256
`7f90b9a257187179b5b84da2f07f0775a8253acac0413e9b8960bedd3a2e9923`.
The clean wrapper took 9.160 seconds more than M195 and 37.019
seconds more than the M192 batch baseline. The new case took
12.864 JUnit seconds against the 11.470-second M195 peer median.
Only the cumulative growth crossed an investigation threshold.
[Command, reports and timing comparison](development-feedback.md#2026-11-25-m196-byte-singleton-clean-validation)

## 2026-11-25 Isolated replay

The exact 776 inputs staged offline in a checkout with no sibling
legacy tree. Both builds produced the same 122-entry runtime JAR
at SHA-256 `00c1be1c397711f388d1158a627a5458063396a4b077970f1b15f67e12390259`.
Relative to M195, only Singleton, its cursor, the Byte binding record,
the entry index and the omissions record changed. The entry index
matched the packaged bytes in both directions.

The independently compiled producer, consumer and Java observer
reproduced byte-for-byte. In the relocated runtime, the complete
55-line combined witness matched in ordinary and registered launch
from both class directories and JARs. The unchanged 41-line scalar
and 48-line Byte edge outputs also matched in both modes. The
Byte and Float Java observers passed with independent artifact
ownership, and Jdeps reported `java.base`.

The prior M195 runtime reproduced at its recorded hash. Its Byte
owner remained available and its Singleton constructor rejected a
Byte descriptor and payload. The Ceylon producer failed before
publication with that runtime, and registered launch refused it
as a substituted input.

~~~powershell
python build/m196/reproduce.py build/m196/completion/inputs-before.json --output build/m196/replay
~~~

Classes, runtime payload hashes and subprocess timings are under
`build/m196/replay/products/`.

## 2026-11-25 Runtime growth investigation and review handoff

The four batch cases account for 41.337 JUnit seconds against
37.019 seconds of cumulative wrapper growth. The 92 M192
CLI cases took 2.938 fewer seconds in aggregate. Four cases
rerun with the same command on both isolated candidates took
41.346 and 40.929 JUnit seconds. Phase measurements identify
the separate bytecode build, independent compilation, packaging,
verified launches and artifact observer work exercised by the
new case.

~~~powershell
python build/m196/matched-timing.py
~~~

The candidate is ready for independent review. The changed
inputs are listed in `build/m196/completion/input-delta.json`.
[Comparison and subprocess evidence](development-feedback.md#2026-11-25-m196-cumulative-runtime-growth-investigation)

## 2026-11-25 Independent round 1 and closure

Independent round 1 approved the 776 frozen inputs at manifest
SHA-256 `7f90b9a257187179b5b84da2f07f0775a8253acac0413e9b8960bedd3a2e9923`.
Review confirmed the isolated 122-entry runtime, the exact M195
inventory delta, both Java observers and the 41-line, 48-line and
55-line oracles in ordinary and registered launch.

Independent probes covered private Byte lazy comprehension,
filtering, captures and reassignment in M195 and M196. They also
exercised linked returns crossing to private storage and closures,
and mixed Byte and Float boxing and fallback identity. The M195
runtime and a runtime with the Byte Singleton marker removed
were refused.

Review accepted the clean run of 688 fresh tests in 523.026 seconds
with no removed coverage. The observed batch test cost, preserved
CLI timings and matched controls resolved the cumulative growth
finding. The working and staged inputs match the reviewed manifest.
M196 is closed within the approved Byte Singleton transport scope.
[Timing investigation](development-feedback.md#2026-11-25-m196-cumulative-runtime-growth-investigation)
