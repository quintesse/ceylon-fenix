# M191 runtime-owned boxed Float

## 2026-11-25 Implementation

Starting from `920295d12376d682b271d957722ae91d4c6defb0`, the
`--boxed-float` product extends the descriptor-bearing runtime with
Float's native box, nominal descriptor, public equality and hash. The
existing Float scalar helpers share this owner. Integer now accepts
the genuine Float box in public equality in this product. The static
helpers keep accepting the generated numeric carriers, and the
instance methods guard their delegates with the nominal box classes.
The compiler's existing owner-based staging selects the runtime
Float and continues to stage Byte for the scalar witness.

The original Float declaration stays byte-identical. The JVM
implementation selects the bounded native excerpts documented in
[IMPORTS.md](../../IMPORTS.md#m191-runtime-owned-float-box). The
builder checks the declaration and native input pins before staging.
It verifies the assembled Float bindings and full payload before
publishing. The compiler admits the new variant through its pinned
entry fingerprints and still admits the earlier products.

[Approved scope](../../specs/r4-boxed-float-proposal.md#m191--verify-one-runtime-owned-float) ·
[Usage](../usage/jvm-language-library.md#build-the-runtime-owned-float-slice)

## 2026-11-25 Focused validation

The focused wrapper exited 0 in 54.421 seconds. It ran four cases
covering missing or altered native inputs, older boxed Integer,
the existing combined M190 witness and the new boxed Float product.
The Float CLI case compiles the original 41-line scalar witness
through the source launcher and launches the packaged output through
both entry points. It checks the absence of a duplicate Float class,
preserved Byte ownership, and calls to the runtime's static Float
helpers. A separate Java compile and launch verifies boxing and
unboxing, nominal ownership, mixed hashes, signed zero, both strict
precision cutoffs, NaN and infinities. The runtime compiler refuses
a JAR containing an altered Float class before creating output.

~~~powershell
.\gradlew.bat :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsMissingOrModifiedBoxedFloatInputsBeforeStaging' :cli:test --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' --offline --console=plain --max-workers=4
~~~

Logs and focused JUnit XML are in `build/m191/`.

## 2026-11-25 Isolated replay

The 753 frozen inputs were staged in a checkout with no sibling
legacy checkout. All 15 staging tasks executed offline. The boxed
Float artifact reproduced byte for byte at SHA-256
`ff2196f91839a7994d7670abb68dee4b13b6abd0960d1a7437834001d6c48e2e`.
Its 109 entries differ from M190 only in the Float and Integer classes
and the three index, provenance and omissions resources. Rebuilding
the prior variant reproduced the M190 digest
`4a7bce448e41d4c81a30c321c07cd8a294a0c7cefda3917394c1bf6fc2bb1849`.

The 41-line scalar app and 46-line combined M190 app matched their
oracles in both checkouts from classes and relocated JARs, through
ordinary and registered launch. The registered launcher rejected
the M190 runtime for an app compiled with the new runtime. The
independent Java observer matched its oracle. All launches used
`java.base` and `-Xverify:all`, and Jdeps reported only `java.base`.

The scalar app stages Byte and ByteValue. The combined app uses
the runtime Float and drops its previous bundled Float and unused
Byte and ByteValue helpers. Its remaining program class bytes match
M190, and its launcher records the new verified index digest.
The working and isolated observer and combined class inventories
matched. One scalar replay also matched class bytes. A second
differed in six generated classes because the private collect and
reduce bindings exchanged JVM names. The generated Java matched
after normalizing those two names. The artifact digest, class
ownership and execution oracles were identical on both replays.
An M190 replay compiled with the archived M190 compiler and runtime
also differed from the earlier M190 scalar experiment only by names
assigned to two other private helpers, map and reduce.

~~~powershell
python build/m191/reproduce.py build/m191/completion/inputs-before.json --output build/m191/replay-next
~~~

Inventories, source, launch logs and the old-artifact refusal are
in `build/m191/replay-final/products/`.

## 2026-11-25 Clean validation and runtime growth finding

The clean offline wrapper passed all 683 tests and executed all
27 tasks in 498.7587156 seconds. The 753 frozen inputs match before
and after at manifest SHA-256
`beff2011c082149d430dc13de1dc472b2bb0c24ad621c09b068fd16e473990c1`.
The wrapper exceeded the runtime growth trigger against the M190
batch start by 36.950 seconds (8.00%). Timing review remains open.
[Timed validation and coverage](development-feedback.md#2026-11-25-m191-runtime-owned-float-clean-validation)

## 2026-11-25 Timing investigation

The investigation ran the related boxed Integer witness and two
unchanged controls in M190, M191, M191, M190 order.
The M190 inputs matched the archived accepted 749-input manifest.
The M191 inputs matched the frozen 753-input manifest. The four
focused runs passed. The M191 wrapper mean was 31.470 seconds,
0.991 seconds below the matched M190 mean. Each control's average
time on M191 was lower than on M190 in this round. For all three
controls, the M190 measurements in this round were slower than
their accepted M190 clean times.

A separate process breakdown measured 7.420 seconds for building
the language JAR and compiling the scalar witness, 1.359 seconds
for packaging, two verified launches and the separately compiled
and launched observer, and 0.440 seconds for the altered-artifact
refusal through the source launcher. This accounted for the new
case's roughly ten seconds of required work. The controls account
for a broader clean-run shift with both versions. The coverage
and frozen inputs remain as recorded, pending independent review.
[Matched timing evidence](development-feedback.md#2026-11-25-m191-matched-runtime-growth-investigation)

## 2026-11-25 Independent round 1 and closure

Independent review approved all 753 frozen inputs at manifest SHA-256
`beff2011c082149d430dc13de1dc472b2bb0c24ad621c09b068fd16e473990c1`.
The reviewer confirmed the working and isolated inputs, 683 passing
tests in 498.759 seconds, the two launch oracles, and the exact
109-entry runtime and five-entry delta from the preceding product.

Independent probes changed a Float class entry without changing its
size. The compiler and registered launcher each exited 2 with no
standard output. Reindexing the altered artifact also failed against
the compiler-verified digest. Changing the pinned Float box resource
failed before creation of a fresh output parent and preserved an
existing destination. The older module-descriptor and boxed Integer
products reproduced with that unused resource altered.

The reviewer closed the timing finding. The matched wrapper means
were 32.461 seconds for M190 and 31.470 seconds for M191. The new
case's 10.130 seconds cover the runtime build, witness compilation
and launch, observer and tampered-artifact check. The matched
controls accounted for the broader variation in carried-forward work.

M191 is closed within the approved runtime-owned Float scope. The
next approved milestone is separately compiled Singleton<Float>
transport.
[Timing evidence](development-feedback.md#2026-11-25-m191-matched-runtime-growth-investigation) ·
[M192 scope](../../specs/r4-boxed-float-proposal.md#m192--transport-float-through-the-original-singleton)
