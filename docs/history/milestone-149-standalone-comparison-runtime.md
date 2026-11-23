# M149 standalone Comparison runtime

## 2026-11-24 investigation and implementation

The probe in `build/m147-comparison-switch-investigation/projection/`
showed that the four Comparison owners can run from a standalone
JAR using Java String state and a separate lazy holder per case.
[Spec 149](../../specs/149-standalone-comparison-runtime.md) extends the
boxed Integer builder product with those owners. The checked original
unit passes the existing syntax, member registration and enum
lowering. The emitter uses the same typed constructor, field and
getter operations, with a sealed base and public standalone owner
and member names. It emits the original labels and reversals from
that lowered representation.

The existing Comparison source pin applies during the standalone
build, including injected source streams. The builder verifies
the emitted Java binding, records the original source digest,
and writes the sorted inventory with byte sizes and SHA-256 for
each other JAR entry. The omission record names the absent
dependencies and the reasons for their omission.

The CLI test builds the product through the staged command and public
API, compares their bytes, checks the inventory, and compiles and runs
a fresh Java consumer with the product as its only dependency. The
consumer exercises all labels, reciprocal identity and defining-loader
isolation. The builder test checks missing and same-size altered
Comparison inputs and preservation of an existing output.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*LanguageLibraryBuilderTest' --tests '*ReferenceObjectCompilerTest.originalComparisonExecutesIntactUnit' :cli:test --tests '*CompileCommandTest.buildsPinnedLanguageSliceAndRunsSeparateJavaConsumer' --tests '*CompileCommandTest.buildsBoxed*SliceAndRunsSeparateJavaConsumer' --offline --no-build-cache --console=plain --max-workers=4
~~~

The focused run passed 11 tests in 31.8509624 seconds with exit 0 and
zero failures, errors or skips. The fresh Java consumer printed
`smaller`, `equal`, `larger` and `isolated` in order under
`--limit-modules java.base` with empty stderr. The embedded
Comparison IR and execution control also passed.

The staged builder produced both old products byte-for-byte against
`33a01b0`. The minimal JAR was 14,353 bytes with SHA-256
`25339f258b93479f1781ee52bc4e8c6ff3ea10b75770ae44be26f4f0aca4ed55`.
The boxed Integer JAR was 20,180 bytes with SHA-256
`10a9c7c9541aa606213601bed4ccd4e8135daf16ef0f6ab42c4ab1076b11a69f`.
The new 27-entry JAR has 17 exact boxed entries alongside the
extended provenance record and Comparison-specific additions.
Its SHA-256 is
`5a95b2112bc53e84d0be218ec6f1bdb93d9de074efa7dade1be7a84705b6dd41`.
The JARs, timing, logs and focused XML are in `build/m149/`.

## 2026-11-24 clean regeneration diagnostic

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The precautionary clean run regenerated the compiler, passed 622
fresh tests and staged the distribution with exit 0. Its elapsed
time of 904.2923088 seconds exceeded the completion limit. JUnit
timestamps show sequential project test windows of 409.840 seconds
for CLI, 361.789 for JVM and 108.610 for the checker. They account
for 880.239 seconds before clean build and scheduling overhead.

M149 changes the builder invoked by its caller and its tests. The
Gradle configuration, generator inputs and distribution staging
tasks are unchanged. The [M42 builder precedent](milestone-42-boxed-integer.md)
uses the incremental completion command in that case. The clean
run's logs and XML are in `build/m149/clean/`.

## 2026-11-24 completion validation

The incremental offline command passed 622 fresh tests (67 CLI, 390
JVM and 165 checker) in 549.3782257 seconds with exit 0 and zero
failures, errors or skips. It retains all 620 M148 test identifiers.
The before and after 613-input manifests match SHA-256
`80bb0d72350c0a71c0cf68f2472ae0de041ec3a041df1283ebc7da811a31731c`.
Run `python build/m149/verify-closure.py` from the repository root to
verify the working inputs and frozen documentation.

Rebuilding the boxed Comparison JAR using the freshly staged
compiler produced the same archive bytes. Running
`jdeps --print-module-deps build/m149/clean-staged-comparison.jar`
printed only `java.base`. The command, environment and report paths
are in the [development feedback history](development-feedback.md#2026-11-24-m149-standalone-comparison-runtime).

The candidate is ready for independent review against `33a01b0`.

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M149 against `33a01b0`.
The reviewer matched the 613 frozen inputs before and after probing,
confirmed the incremental completion classification and reused the
622-test result. Closure matched the working and staged inputs to
the reviewed candidate.

The reviewer rebuilt the two previous builder products and verified
their exact baseline bytes. The reviewed boxed Comparison JAR
reproduced SHA-256
`5a95b2112bc53e84d0be218ec6f1bdb93d9de074efa7dade1be7a84705b6dd41`
and recursive `jdeps` found only `java.base`.

The independent Java consumer raced reciprocal singleton first access
in 48 fresh defining loaders with bounded waits. It checked all three
labels, same-loader repetition and reversal identity, cross-loader
isolation and the closed Java owner shapes. It ran with the standalone
JAR under `--limit-modules java.base`, exited 0 and produced empty
stderr. The consumer and staged product are in
`build/m149/review-round-1/`.
