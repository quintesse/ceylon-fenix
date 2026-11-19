# M43 link the boxed Integer owner from Ceylon

## 2026-11-19 approval and implementation

The approved M42–M43 batch authorizes explicit Ceylon linkage to the boxed
Integer owner. The baseline is closed M42 at
`e34ec2412fbbf937324b365b4a1ba06f2c68bc5a`. The user authorized a local
commit after independent review and verified closure.
[Approved batch](../../specs/jvm-language-library-next-batch.md#m43--link-and-use-the-boxed-owner-from-ceylon)

`--language-runtime` verifies the complete 13-entry original or 18-entry
boxed slice. The provenance entry size selects a candidate inventory.
The verifier then checks sizes and SHA-256 digests for every entry and
requires the exact matching set. It rejects archive entries and ordinary
Java inputs that conflict with the verified artifact and gives javac a
temporary snapshot of the verified bytes. Archive ordering and compression
remain independent of entry fingerprints.

The backend admits the pinned `className` binding on an exact checked
Integer when the verified runtime owns `ceylon.language.Integer`. It lowers
that argument once as a JVM `long`, calls the linked `Integer.instance(long)`
and passes the box to the unchanged native `className_.className(Object)`.
The original Null and Finished bindings still work with either slice. An
Integer call with the original slice or a call on an unsupported argument
type produces a located source diagnostic.

Native source staging subtracts the verified runtime's binary owners from
the existing numeric helper closure. A linked Integer-only program can use
the runtime's primitive helper without staging native sources. Mixed programs
still stage Float, Byte and ByteValue when the application needs remaining
helpers. Integer arithmetic stays primitive and the existing private
stream and numeric carriers retain their roles. `native-origins.tsv` lists
the native method sources staged into the app. The external artifact carries
its own source record. No original Ceylon or native Java source changed.
[Build and run the linked example](../usage/jvm-language-library.md#link-the-slice-to-a-ceylon-application)

## 2026-11-19 focused validation and relocated execution

The first focused run found that the acceptance fixture used a compound
Finished condition outside the existing lowering surface. Nested Finished
checks exercised the intended behavior within the admitted syntax. The
following command passed 24 tests in 84 seconds.

~~~powershell
.\gradlew.bat :jvm:test --tests '*StreamCompilerTest' --tests '*JvmCompilerTest.requiredNativeSourcesArePinnedBeforePublication' --tests '*GenericReferenceCompilerTest.native*' --tests '*GenericReferenceCompilerTest.byteBitsEqualityAndTransportEdgesExecute' :cli:test --tests '*CompileCommandTest.*LanguageSlice*' --tests '*CompileCommandTest.*Boxed*' --offline --console=plain
~~~

The CLI tests exercise a repacked boxed slice, a separate class-directory run
and a JAR run, one evaluation of a computed Integer, primitive exponentiation,
mixed Integer and Float operations in both comparison orders, Float hashing,
Byte string rendering, null stream data and repeated exhaustion with the
linked Finished sentinel. A minimal Integer-only link stages no numeric
helpers. A regular unlinked app executes embedded Integer exponentiation.
Rejection cases cover a changed Integer class with the original size, missing
Integer, an archive with mixed inventories, an ordinary dependency with a
duplicate `NumericValue` owner, unsupported argument types and an Integer call
with the original slice. The failed cases publish no application output.
The first and final focused XML and wrapper logs are under `build/m43/`.

Running `python build/m43/relocated.py` from the project root copied the
staged compiler and the reviewed M42 JARs into a separate temporary home.
Both application processes, limited to `java.base`, printed the expected
12 lines. Another process ran the packaged app in a child class loader and
confirmed that the parent runtime loader owns Integer. The application JAR
has no binary owners in common with the expanded runtime. `javap` confirms
the Integer factory and the original `className` descriptors, static
exponentiation and Float hash and Byte text dispatch to Integer. The
relocated compiler rejected the old slice for the Integer call without
producing output. Commands, streams, product fingerprints and bytecode are
under `build/m43/relocated/`. The replay used only the staged compiler JARs
and verified runtime inputs.

## 2026-11-19 frozen candidate and completion

The incremental offline suite applies to the linkage, lowering and test
changes with the existing build and generator configuration. The wrapper
exited 0 in **501.8494347 seconds**. All **392** tests ran freshly with zero
failures, errors or skips. The 498 code, build and fixture inputs matched
before and after. Manifest SHA-256
`316f2ff020f6e1f6d43a6eb3a689adcb3443a28f9eb5146ecba91df20524ace5`.
This candidate awaits independent review.
[Canonical command, timing and XML counts](development-feedback.md#2026-11-19-m43-offline-completion)

## 2026-11-19 independent review round 1

**APPROVED.** The reviewer matched all 498 inputs to the candidate
manifest and confirmed 392 fresh passes in 501.8494347 seconds. Independent
probes in a fresh temporary home executed an aliased `className` call on a
narrowed nullable Integer with single evaluation and verified mixed
arithmetic with the boxed slice, the original slice and embedded helpers.
Review also exercised a hybrid archive with the boxed provenance and
original inventory, and rejected a native call without a runtime. Review
found no actionable issues.

## 2026-11-19 milestone and batch closure

**M43 and the M42–M43 batch are closed** under the user's authorization.
Closure matched all 498 working-tree inputs and staged blobs against the
reviewed SHA-256 manifest. Verification is in
`build/m43/closure/verification.json`. The next candidate is an investigation
of the prerequisites for nonempty streams.

[Independent approval](#2026-11-19-independent-review-round-1) ·
[Canonical validation](#2026-11-19-frozen-candidate-and-completion) ·
[Batch checkpoint](../../specs/jvm-language-library-next-batch.md#closure-and-next-investigation)
