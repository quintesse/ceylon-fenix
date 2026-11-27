# M236.4 checked annotation protocols

## 2026-11-27 implementation

The verified source model supplies the five original Ceylon interface
declarations. The shared checked emitter allocates every selected owner
and preallocates the owner and method type-variable identities in source
order. Bounds, defaults, and applied parents then refer to those existing
variables. The new protocol ledger records source position, logical type,
JVM owner and descriptor. Exactly 22 existing CEYLON occurrences are selected
for emission. The method's type parameter, aliased constraint and hidden
runtime parameter fit within the formal's source occurrence.

The baseline model probe verified the expanded applied case on Annotation,
the actual Annotation bound through the method's AnnotationType alias,
and the identity of each child's Value as its own self case. The two
recursive bounds apply their own child interface to its existing type
variables. The model distinguishes the OptionalAnnotation and
SequencedAnnotation parent arguments. Java uses Value as the nullable
carrier and Sequential<Value> as the sequenced carrier. The checked
Null union and Sequential application remain in SatisfiedTypes.
An applied case and a self case use distinct CaseTypes fields.
Existing interface classfiles retain their bytes.

Annotated.annotated uses the Boolean JVM carrier and a leading hidden
TypeDescriptor. Its method parameter retains the Ceylon Annotation bound
in TypeParameters. Java uses the bound of the original native overrides
in ImportImpl and AliasDeclarationImpl. This permits the same generic
override without changing the Ceylon declaration. The checked Annotation
owner remains its own interface for model relationships.

Native AnnotationBearing is admitted from its full unchanged pinned
source. Its own catalog disposition changes to WHOLE_OWNER and receives
a separate class ledger. The original interface initializes its canonical
empty annotation array and declares both Java reflection slots. The
isolated fixture supplies the concrete reflection operations and a
runtime-retained Java annotation. The 14 existing native helpers and
64 metadata definitions keep their separate inventories. New and previous
exact selected-index pins preserve independent artifact admission.
[Contract](../../specs/r4-checked-annotation-protocols.md)
[Provenance](../../IMPORTS.md#m2364-checked-annotation-interfaces)
[Inventory](r4-inventory.md#2026-11-27-m2364-checked-annotation-protocols)

## 2026-11-27 focused validation

~~~powershell
java -cp 'cli/build/parser/lib/*' build/m236-4/InspectAnnotations.java build/m237-4/repro/first-export
.\gradlew.bat :cli:test --tests '*CompileCommandTest.linksNativeStringToSelectedCategoryAndRelocatedCallers' :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsUnavailableLibraryShapesAndJavaSignatureCollisions' --tests '*LanguageLibraryBuilderTest.rejectsMissingAndModifiedNativeInputsBeforeStaging' --offline --no-build-cache --console=plain --max-workers=4
~~~

The focused cases passed in 20.091, 9.396 and 0.114 JUnit seconds.
The relocated observer compiles against the selected JAR alone and checks
the annotation proxy identity, type and value, negative queries, original
AnnotationBearing.NONE identity and the exact descriptor received through the
Annotated formal. It checks recursive Java generics and the Ceylon metadata.
Bytecode inspection identifies the native array initializer and each
erased interface-call owner. The reused JVM tests reject a changed formal
bound and missing or altered native source before staging. The maintained
generic collision and stream identity regressions still run. See
`build/m236-4/checked-model.log` and `build/m236-4/focused-frozen.log`.

## 2026-11-27 fresh clean validation

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

Windows 11 Pro 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1
executed all 28 actionable tasks. The wrapper exited 0 in **584.6336514
seconds**. All 694 tests passed with no failures, errors or skips. The
99 CLI, 421 JVM and 174 checker test identities match M238.4. CLI finished
last. The batch's 630-second reference was met.

The 1,053 inputs on `8c61c8e6bdaafa0ba359673fdbf43180fdcca8e8` have matching
before and after manifests at SHA-256
`81aee5e5c5236529c59cc13301fe46dd7dadf53c800c4cd5fec2c4087422aa75`.
The wrapper, timeline, full XML and comparisons are under
`build/m236-4/completion/`.

## 2026-11-27 reproduction and relocated consumers

Run `python build/m236-4/repro.py` from the repository root with a staged
compiler. Two separate explicit exports verified all 257 source streams
from repository resources and built without the sibling checkout. The
artifacts match byte for byte.

| Artifact | SHA-256 |
| --- | --- |
| Selected String JAR | `eefa207e24ed8484e1a6024601c146aaaa6fd245864b27538973a31ac9db370b` |
| Selection report | `00ccb20e0283feed475d7de685b6f26ce3930fdede54369cbe8667ca238c813d` |
| 30,259-byte entry index | `e8df76a0dd9c505279a8f0f503c4407ae9440987a59dce326b3e57e2f7e29aa5` |

Each archive has 211 classes and 47 resources including its index.
All 257 indexed payloads verified. The prior 205 classfiles retain their
bytes. The inventory has exactly one changed row, marking AnnotationBearing
as a whole metamodel owner with its unchanged digest. The 14 admitted
runtime helpers and 64 original metadata classes remain separately
attributed. The two new ledgers account for the native source/class and the
22 changed Ceylon branch occurrences. The existing source, platform and
ABI ledgers retain their prior bytes or report rows as applicable.
Independent empty-path javac reproduces AnnotationBearing's class bytes
from the pinned source. Its retained whitespace matches the original
digest.

The relocated Java fixture verifies the original initializer, all three
actual interface-call slots, positive and negative annotation queries, and
generic reflection. The prior M236.2 and native metadata observers pass
on the new JAR. Both previous and current exact pins admit a fresh ordinary
Ceylon consumer and replay the earlier native numeric and collection
observer. Removing either the annotation index discriminator or the
linked native class causes JAR admission to fail before publication.
The current descriptor profile reproduces M238.4 byte for byte and a
fresh registered application emits the unchanged 46-line oracle.

The strict numeric replay verifies a fresh selected scalar application,
the previous complete Float runtime's 41 scalar and 377 combined lines,
and the current complete Float JAR. That JAR retains the bytes from the
M237.4 build and replays all 377 combined lines. Reproduction and replay
logs are in `build/m236-4/repro.log` and
`build/m236-4/numeric-replay.log`. The original initializer, call sites,
annotations and JVM signatures are recorded by javap in
`build/m236-4/repro/javap-protocols.txt`.

## 2026-11-27 runtime growth review

| Measure | M236.4 | M238.4 | M237.4 | M229 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper, seconds | 584.634 | 589.231 | 582.435 | 569.192 |
| Selected linkage, JUnit seconds | 19.745 | 19.856 | 19.774 | 13.821 |
| Combined registration, JUnit seconds | 43.331 | 43.546 | 41.691 | 33.093 |

The wrapper decreased 4.597 seconds (−0.78%) from M238.4. Selected
linkage took 0.111 seconds less and registration took 0.215 seconds
less. The four unchanged linkage peers moved between −0.300 and +0.016
seconds. The unchanged CLI, JVM and checker median case deltas were
−0.028, +0.003 and 0.000 seconds. CLI remains the last task.

The batch-start wrapper movement of +15.442 seconds (+2.71%) is below
the combined wrapper growth screen. The inherited case signals remain
at +5.924 seconds (+42.86%) for selected linkage and +10.238 seconds
(+30.94%) for registration. The 74 serial CLI command tests grew
14.985 seconds from M229. These two expanded cases contributed
16.162 seconds while the other command cases decreased in aggregate by
1.176 seconds. Wrapper time before the class grew 0.797 seconds and its
tail decreased 0.340 seconds. This preserves the localization in the
M238.4 review. The unchanged descriptor artifact and the same registered
case retain that established coverage. The selected runtime continues
to share its added annotation observer with the earlier native, generic
and serialization observer run.
[M238.4 cumulative investigation](milestone-238-4-binary-runtime-descriptors.md#2026-11-27-runtime-growth-review)

Five alternating samples rebuilt both exact selected JARs and reports.
A separate pair of five-sample sets compiled, packaged and ran the same
observer group with the new annotation fixture added to the candidate.

| Phase median, seconds | M238.4 | M236.4 | Change |
| --- | ---: | ---: | ---: |
| Selected runtime builder | 6.482 | 6.520 | +0.038 |
| Shared observer javac | 0.756 | 0.785 | +0.029 |
| Observer packaging | 0.036 | 0.053 | +0.016 |
| Strict shared observer replay | 0.302 | 0.320 | +0.018 |

The extra staged interface work measures about 0.101 seconds across these
phases. Existing compilation and launch setup is reused. The full-run
selected linkage case is faster than the prior case, and no new marginal
flag requires a coverage change. The scripts and their samples are in
`build/m236-4/builder-timing/` and `build/m236-4/observer-timing/`.
A separate application probe using Annotated as a formal receiver was
rejected as an unsupported JVM scalar type, with no output published.
This leaves ordinary application admission at its earlier scope.

## 2026-11-27 independent review handoff

The complete candidate is staged at `8c61c8e6bdaafa0ba359673fdbf43180fdcca8e8`.
Run `python build/m236-4/verify-staged.py` to confirm that the 1,053 frozen
inputs match the staged blobs. Review both exact artifact builds, the prior
runtime replays, and the checked-model and javap evidence under
`build/m236-4/`. Only the pinned raw AnnotationBearing source retains
upstream trailing whitespace. Implementation and validation are ready for
independent review.

## 2026-11-27 independent review round 1

**APPROVED.** The independent review verified all 1,053 frozen inputs
and the 694 passing cases in 584.6336514 seconds. Both reproduced
archives verified all 257 indexed payloads. The review reconciled
22 checked source occurrences, six new JVM owners and byte equality
for the 205 previous classfiles. A separate compile reproduced the
original native AnnotationBearing class. The strict current and prior
consumer replays passed, including the generic protocols, explicit
descriptor and complete Float profiles. The review accepted the
paired phase measurements and inherited cumulative case disposition.

## 2026-11-27 closure

The working tree and staged index match the 1,053 reviewed inputs
on `8c61c8e6bdaafa0ba359673fdbf43180fdcca8e8` at SHA-256
`81aee5e5c5236529c59cc13301fe46dd7dadf53c800c4cd5fec2c4087422aa75`.
M236.4 closes the five checked annotation protocols and their bounded
native interface linkage. M237.5 is next and M236.5 is pending.
The M236–M238 capability envelopes and full integration and replay
obligations remain open.
