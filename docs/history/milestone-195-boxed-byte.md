# M195 complete native JVM Byte

## 2026-11-25 Original source and implementation

The first javac probe compiled the byte-identical upstream Byte against
the 117-entry M194 runtime with empty module and source paths. It
emitted no classes and reported four diagnostics for absent
`Defaulted` and `AliasesAnnotation$annotation$`.

~~~powershell
javac --release 25 -proc:none -implicit:none -XDrawDiagnostics -sourcepath build/m195/unchanged-empty --module-path build/m195/unchanged-empty -cp build/m194/replay/products/working.jar -d build/m195/unchanged-classes ../ceylon-eclipse/language/runtime/ceylon/language/Byte.java
~~~

The `--boxed-byte` runtime stages unchanged upstream Byte and
Defaulted resources alongside an Aliases annotation projected from
the checked original source. The complete Byte class then builds
without source adaptations. The builder checks the complete declared
Java method inventory and the Ceylon constructor and member
descriptors. It verifies the shift aliases and the defaulted Boolean
parameter. Javac supplies the erased Binary, Invertible and Enumerable
bridges.

The compiler preserves application-private protocol adapters and
stream carriers. A linked Byte adapter creates genuine runtime Byte
boxes from its existing primitive receiver and operands, invokes the
verified interface slot, and recovers the primitive result. That
boundary preserves private generic and bound member calls. Concrete
Byte calls use the original JVM helpers, including the one-argument
version of omitted `set`. Equality supplies a genuine Byte at the
runtime boundary when the compared argument is a Byte. Standalone
scalar compilation retains the private helper's `ByteValue` contract.

The separate Java observer checks all 256 carriers and all 65,536
carrier pairs, constructor congruence at long extrema, boxed and
primitive calls, nominal descriptors, invalid-index receiver
identity and the native companion accessor failures. The Ceylon
fixture checks equality in both directions, effectful receivers and
operands, actual runtime interface calls, standalone behavior and
private transport. The unchanged scalar fixture uses the runtime
Byte helper without embedding a duplicate Byte, adapter or ByteValue.
[Approved scope](../../specs/r4-linked-numeric-witness-proposal.md#m195-close-the-original-native-byte-implementation) ·
[Usage](../usage/jvm-language-library.md#link-the-native-byte-runtime) ·
[Provenance](../../IMPORTS.md#m195-complete-native-jvm-byte)

## 2026-11-25 Focused validation

The linked native Byte case, linked Binary case, and runtime-owned
Float case passed in a 30.662-second wrapper invocation. The private
Byte JVM case was up to date after passing in the preceding focused
invocation. The maintained case refuses an altered Byte factory
descriptor and confirms previously published class bytes are intact.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksOriginalByteOwnerAndPreservesPrivateScalarCarriers' --tests '*CompileCommandTest.linksOriginalBinaryDefaultsAcrossIndependentArtifacts' --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' :jvm:test --tests '*GenericReferenceCompilerTest.byteBitsEqualityAndTransportEdgesExecute' --offline --console=plain --max-workers=4
~~~

## 2026-11-25 First clean run and dispatch owner correction

The clean command ran 687 cases and exited 1 in 505.559 seconds.
The new CLI case found that the private Byte adapter emitted
Enumerable as the invocation owner for the successor property
in that JVM. The focused JVM had emitted Ordinal. The per-kind
identity set visited both the Enumerable refinement and its
Ordinal root, so traversal order could change the bytecode.
The before and after manifests for that failed candidate matched
at `169fb756cdea8397db0a693c76285850ec7dc825a2e57b1025e13e368960c9db`.
The logs and XML are under `build/m195/completion/`.

The linked Byte adapter now orders its selected interfaces and
invokes through the checked dispatch root. Three fresh JVM compiler
processes emitted identical adapter bytes at SHA-256
`2563f2cacdcaf291124e49832d1eee0092ba7f06a65a7fe394e27cd1d5068237`.
Both successor and predecessor use the Ordinal interface. The
maintained test checks both instructions.

## 2026-11-25 Corrected clean validation

The corrected Byte witness passed in a 15.299-second focused
wrapper invocation and took 12.924 JUnit seconds. The clean
offline wrapper then passed all 687 tests in 513.8654083 seconds.
All 27 tasks ran. The 771 inputs matched before and after at
SHA-256 `a8e037be9ca7ed8b08637bb5644803583a51060fc838c4da8440d4094493a3d4`.

The clean run took 5.981 seconds more than M194 and 27.859
seconds more than the M192 batch start. The 10.788-second Byte
case fell below the 11.698-second peer median. The cumulative
growth comparison triggered investigation.
[Clean command and timing comparison](development-feedback.md#2026-11-25-m195-native-byte-clean-validation)

## 2026-11-25 Isolated runtime and oracles

An isolated checkout staged the 771 frozen inputs offline without
a sibling legacy tree. Both checkout builds produced the same
121-entry JAR at SHA-256
`8ca616dcc0ce0f25179754257365959567f61d0aee89c2269e0fedabe1128013`.
Only Byte, its two metadata classes and the binding record are
new. Provenance, omissions and the entry index were updated.
The index agreed with the runtime payload in both directions.
The prior M194 runtime reproduced at its recorded hash.

An independent javac invocation against M194 plus the two new
metadata class files emitted precisely the packaged Byte.class.
The binding record maps 27 checked declarations, including the
constructor, and verifies 34 instance, 30 static and 19 bridge
methods. The observer, scalar Program and private Byte adapter
also reproduced byte-for-byte across the two compiler builds.
Jdeps reported `java.base`. The 41-line scalar, 48-line Byte
edge and 50-line combined oracles matched with ordinary and
registered launch. The standalone edge run matched. The previous
16-line additive and 22-line Binary observers and 59-line Numeric
and 23-line private protocol fixtures matched.

~~~powershell
python build/m195/reproduce.py build/m195/completion-owner-fix/inputs-before.json --output build/m195/replay-owner-fix
~~~

The command logs, runtime and class digests, and subprocess
timing measurements are in `build/m195/replay-owner-fix/products/`.

## 2026-11-25 Runtime growth investigation and review handoff

The three batch additions contributed 28.451 JUnit seconds
against 27.859 seconds of cumulative wrapper growth. The
92 M192 CLI cases took 1.979 fewer seconds. Four matched
CLI controls against the exact isolated batch baseline took
41.387 versus 40.968 JUnit seconds. The runtime, source
launcher, edge compilation and independent observer timings
identify the work on the new path. The maintained test
reuses one verified runtime build and keeps separate runtime
launch and ABI refusal observations.

~~~powershell
python build/m195/matched-timing.py
~~~

The corrected candidate is ready for independent review.
The input changes against M194 are listed in
`build/m195/completion-owner-fix/input-delta.json`.
[Comparison and subprocess evidence](development-feedback.md#2026-11-25-m195-cumulative-runtime-growth-investigation)

## 2026-11-25 Independent round 1 and closure

Independent round 1 approved the 771 corrected inputs at manifest
SHA-256 `a8e037be9ca7ed8b08637bb5644803583a51060fc838c4da8440d4094493a3d4`.
Review confirmed both upstream Java inputs byte-for-byte and
reproduced the standalone Byte.class and the full 121-entry runtime.
Its index and M194 inventory delta matched the implementation
record. The observers and the 41-line scalar, 48-line Byte edge
and 50-line combined oracles matched. A 16-line stress probe
matched on the linked and private paths.

Three fresh compiler processes reproduced identical adapter bytes.
The reviewer independently changed the `Byte.instance` descriptor
and verified refusal with previously published outputs preserved.
The clean run passed all 687 tests in 513.865 seconds. The three
batch additions and matched controls accounted for the cumulative
timing increase, and review resolved the growth finding.

The working and staged inputs match the approved manifest. M195
is closed within the native Byte implementation scope.
[Timing investigation](development-feedback.md#2026-11-25-m195-cumulative-runtime-growth-investigation)
