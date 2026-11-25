# M193 linked Summable and Invertible

## 2026-11-25 Implementation

Starting from `d647ab0`, the `--additive-protocols` product adds the
original Summable and Invertible declarations to the preceding Float
Singleton runtime. The builder projects the shared checked self
bounds, the Invertible parent edge and its original `this + -other`
body. The Java default forwards to `Invertible$impl`; its companion
dispatches negation and addition through the checked interface slots
with Object-erased descriptors. The artifact fingerprints the three
new class files, the binding record and the updated provenance,
omission and entry records.

An independently compiled, exact source-library class implements
addition and negation and inherits subtraction. Its explicit
subtraction call and subtraction operator issue the same interface
invocation. Java drives the same implementation across separate
artifact boundaries and checks left-to-right operand evaluation and
the negation-before-addition order, as well as result values.
The maintained case also exercises direct addition and property
dispatch and rejects a foreign self type, a projected self type and
a verified-runtime substitution with a different return descriptor.

The linked scope covers source-library witnesses with a concrete source
self type. Linking primitive numeric witnesses into these runtime
interfaces follows in later milestones.
[Approved scope](../../specs/r4-linked-numeric-witness-proposal.md#m193-publish-summable-and-invertible) ·
[Usage](../usage/jvm-language-library.md#link-a-source-library-implementation-of-invertible) ·
[Provenance](../../IMPORTS.md#m193-original-summable-and-invertible-projections)

## 2026-11-25 Focused validation

The linked CLI case and existing original Numeric bodies case passed
in a 14.013-second wrapper invocation.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksOriginalAdditiveDefaultsAcrossIndependentArtifacts' :jvm:test --tests '*GenericReferenceCompilerTest.completeOriginalNumericBodiesAndExactReferencesExecute' --offline --console=plain --max-workers=4
~~~

## 2026-11-25 Clean validation and runtime growth review

The clean offline wrapper passed all 685 tests in 495.2140529
seconds with all 27 tasks executed. The 761 frozen inputs match
before and after at manifest SHA-256
`57c4c4b80c030145e8c2809e7d940f3c860f0018713d1c6cf20ee42e84f8f665`.
The wrapper grew 9.207 seconds against M192, the batch baseline.
The new CLI test took 10.300 JUnit seconds against a 12.313-second
peer median. No timing threshold was crossed.
[Full command, environment and timing comparison](development-feedback.md#2026-11-25-m193-additive-protocols-clean-validation)

## 2026-11-25 Isolated replay and review handoff

The 761 frozen inputs staged all 15 compiler tasks offline in a
checkout with no sibling legacy tree. Its runtime JAR reproduced
byte-for-byte against the working build at SHA-256
`f9a3d4c8601e9fabe2839a30fbd87d7176a4c5d1ce7529c4a3f44775904579b6`.
The 114-entry JAR adds Summable, Invertible, the Invertible companion
and the binding record to M192, and updates the sources, entries and
omissions records. The entry index matched the packaged bytes in both
directions. The previous 110-entry Float Singleton runtime rebuilt at
its recorded hash and refused the additive source-library fixture
without publishing an output.

The separate Ceylon and Java builds reproduced the same `Step.class`
and `AdditiveObserver.class` bytes. The observer passed with verified
class loading and Jdeps reported `java.base`. The 41-line scalar and
50-line combined oracles matched with the rebuilt additive runtime
through ordinary and registered launch. The private Numeric fixture
emitted the same 59 lines using the preceding and new runtimes.
Outputs and comparison logs are in `build/m193/replay/products/`.

~~~powershell
python build/m193/reproduce.py build/m193/completion/inputs-before.json --output build/m193/replay
~~~

The candidate is ready for independent review. Its tracked and
untracked inputs are listed in `build/m193/completion/inputs-before.json`
and the changed inputs in `build/m193/completion/input-delta.json`.

## 2026-11-25 Independent round 1 finding and fix

Review covered exact linked overrides, typed source signatures and
the runtime descriptor checks. It reproduced a refusal when a source
implementation invoked inherited `minus(other)` with an implicit
receiver. The source-library check now admits an unqualified call
resolved by the checker to an original additive protocol member.
The existing lowerer casts the implicit receiver to the declaring
runtime interface before dispatch.

The source fixture now calls `minus(take(right))` from the implementing
class. The Java observer checks the returned value and exact trace,
and the bytecode check verifies the call's runtime owner and descriptor.
The focused command above passed in 15.215 seconds.

## 2026-11-25 Round 2 clean validation and isolated replay

The clean offline command passed all 685 tests and ran all 27
tasks in 491.6371831 seconds. Before and after manifests list the
same 761 inputs at SHA-256
`a67760e1f81743666bf11fad945e75f3676a772fcd10f605f764e6f32edd589b`.
The four changed inputs from round 1 are listed in
`build/m193/completion-round2/round1-delta.json`. The expanded
case took 10.160 JUnit seconds, compared with 10.300 in round 1.
The wrapper took 5.630 seconds longer than the M192 batch baseline
and 3.577 seconds less than round 1.
[Round 2 command and timing evidence](development-feedback.md#2026-11-25-m193-round-2-implicit-receiver-validation)

Both builds reproduced the same 114-entry runtime JAR at the
round 1 hash and matched the revised Ceylon and Java witness bytes.
The observer passed with the expanded trace and Jdeps reported
`java.base`. The relocated runtime passed the unchanged 41-line
scalar and 50-line combined oracles through ordinary and registered
launch, plus the 59-line private Numeric comparison with M192.
The previous runtime again refused the linked source-library input.

~~~powershell
python build/m193/reproduce-round2.py build/m193/completion-round2/inputs-before.json --output build/m193/replay-round2
~~~

The revised candidate is ready for review. The replay logs and
runtime and witness hashes are under `build/m193/replay-round2/products/`.

## 2026-11-25 Independent round 2 and closure

Independent round 2 approved all 761 frozen inputs at manifest
SHA-256 `a67760e1f81743666bf11fad945e75f3676a772fcd10f605f764e6f32edd589b`.
The reviewer reran the original implicit-receiver failure and
verified the result of 23 and the JVM interface invocation. The
packaged Java observer produced the expected 16-line trace. Both
M192 oracles matched in ordinary and registered launch, and the
private Numeric comparison matched all 59 lines.

Review reproduced the 114-entry runtime index and witness class
bytes and accepted the clean result of 685 tests in 491.637 seconds.
The runtime growth comparison crossed no investigation threshold.
The working tree and staged compiler, build, test and fixture
inputs match the reviewed manifest. M193 is closed within its
approved source-library protocol scope.
[Round 2 validation](development-feedback.md#2026-11-25-m193-round-2-implicit-receiver-validation)
