# M150 linked Comparison runtime

## 2026-11-24 investigation and implementation

The reviewed M149 product has 27 files, including the four original
Comparison owners, three private holder classes and the source,
inventory and omission records. The existing runtime reader verifies
every entry's size and digest against a selected reviewed inventory.
[Spec 150](../../specs/150-linked-comparison-runtime.md) extends that
reader with the M149 pins and keeps the historical variants.

Lowering registers the original checked enum and case declarations
with the verified standalone owner names. The enum facts remain
available to type admission, switches, operations and sorting.
The application's emitter uses the standalone getters for those
owners and skips their embedded bodies and holders. Original
Comparison declaration identity controls the binding. Application
enum declarations retain their own lowering and class ownership.

The linked CLI case extends the existing Comparison oracle with native
Integer and Float comparison, original increasing, decreasing and
projected comparison, the default Comparable predicate and sorting.
The classes and plain JAR run with the external runtime under
`--limit-modules java.base`. Two independently compiled callers
share the same case instances through a common runtime parent.
A fresh runtime parent supplies distinct case instances.

The runtime input test probes modified case and record bytes,
missing holders, unexpected and duplicate entries and ordinary
dependency collisions before emission or publication. Both earlier
JAR variants still produce private Comparison owners in applications.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :jvm:test --tests '*LanguageLibraryBuilderTest' --tests '*ReferenceObjectCompilerTest.singletonSwitch*' --tests '*ConditionalExpressionCompilerTest.singletonSwitch*' :cli:test --tests '*CompileCommandTest.linksBoxed*' --tests '*CompileCommandTest.isolatedComparisonUnitAndRejectedPublication' --offline --no-build-cache --console=plain --max-workers=4
.\gradlew.bat :jvm:test --tests '*LanguageLibraryBuilderTest.rejectsUnverifiedComparisonRuntimeBeforeEmission' --offline --no-build-cache --console=plain --max-workers=4
~~~

The broad focused run passed in 56.6309292 seconds. The follow-up
verification with an identical duplicate class payload passed in
5.1826885 seconds. The linked class-directory and plain JAR launches
both matched the 30-line oracle with exit 0 and empty stderr. A
repacked runtime JAR worked on the compile path. The application
packages contained none of that runtime's class entries.

A staged rebuild of all three runtime JARs matched their M149
archive bytes. The linked product SHA-256 was
`5a95b2112bc53e84d0be218ec6f1bdb93d9de074efa7dade1be7a84705b6dd41`.
Timing, reports, archive hashes and the standalone linked probe
are in `build/m150/`.

## 2026-11-24 completion validation

The frozen candidate passed 625 fresh tests (68 CLI, 392 JVM and 165
checker) in 458.9685826 seconds with exit 0 and zero failures, errors
or skips. The run retains all 622 M149 test identifiers. The before
and after 613-input manifests match SHA-256
`c394185aeb667aa0ec8206988e3160caa76d5406d958ce8a43d771bf774c585e`.
Run `python build/m150/verify-closure.py` to verify those inputs and
the frozen documentation. The command, environment and report
locations are in the
[development feedback history](development-feedback.md#2026-11-24-m150-linked-comparison-runtime).

The candidate is ready for independent review against `569ccd9`.

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M150 against `569ccd9`.
The reviewer matched the 613 frozen inputs and reused the 625-test
completion result. Closure matched the working and staged inputs
to the reviewed candidate.

The independent linked program exercised a source enumeration named
Comparison beside aliases for the original base and cases. A closure
captured both kinds. Its class-directory and JAR launches matched the
nine-line oracle under `--limit-modules java.base`. The app artifacts
contained none of the runtime's class entries.

The linked and embedded Float NaN controls matched the output preceding
the failure, exited 1 and reported `NaN is not comparable`. Existing
`className` calls on Integer and null preserved their output. A call on
Comparison returned a located error and published no application.
Probe sources, class directories, JAR and logs are in
`build/m150/review-round-1/`.
