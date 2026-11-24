# M170 packaged R3 witness and exit audit

## 2026-11-24 implementation

[Spec 170](../../specs/170-packaged-r3-witness.md) joins the approved
optional reference, switch, resource and catch boundaries in a
[maintained CLI fixture](../../cli/src/test/resources/programs/r3-resource-exit.ceylon).
The present path skips fallback and selects the Label case. It
acquires three resources, propagates the original body failure
through release and both destroys, then catches that instance.
The absent path evaluates its fallback once and selects the Integer
case. Its final obtain fails, the two earlier Destroyables clean up,
and the AssertionError handler runs. Both user finalizers run.

The CLI test compiles once for embedded ownership and once with
the verified explicit ordering runtime. It runs the classes and
JARs in all five forms with one oracle, compares class entry names
and SHA-256 against their directories, and verifies unique linked
owners and source-map provenance. Production lowering, build wiring
and runtime inputs are unchanged.

The [R3 conversion and exit audit](r3-exit-audit.md) classifies the
prior executable boundaries and remaining work. The
[class closure manifest](r3-executable-closure.md) gives each actual
class entry's digest, origin, symbolic edges and reachability and
distinguishes shipped bytes from executed methods.

## 2026-11-24 focused validation

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.r3ResourceWitnessRunsInFiveFormsWithVerifiedOwners' --offline --no-build-cache --console=plain --max-workers=4
~~~

The focused case passed after correcting a source-map expectation
that had pointed to a closing brace. Both compiler invocations
retained the existing AssertionError catch warning. The program
matched the 24-line oracle and produced empty stderr with exit 0
in all five forms. The JAR class entries matched their class
directories and the linked owner intersection was empty. The
focused log and XML are in `build/m170/`.

## 2026-11-24 reproduction and class audit

Run these commands from the project root with the staged JDK 25
compiler and a new audit output directory.

~~~powershell
.\gradlew.bat :cli:prepareCompiler --offline --console=plain --max-workers=4
$audit = 'build/m170/audit'
New-Item -ItemType Directory $audit
$compiler = 'cli/build/parser/lib/*'
$source = 'cli/src/test/resources/programs/r3-resource-exit.ceylon'
$main = 'org.eclipse.ceylon.fenix.generated.Program'

java --class-path $compiler cli/typecheck.java $source
java --class-path $compiler org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-ordering "$audit/ordering.jar"
java --class-path $compiler cli/compile.java --out "$audit/embedded" --entry run $source
java --class-path $compiler cli/compile.java --out "$audit/linked" --entry run --language-runtime "$audit/ordering.jar" $source

jar --create --file "$audit/embedded.jar" --main-class $main -C "$audit/embedded/classes" .
jar --create --file "$audit/linked-plain.jar" -C "$audit/linked/classes" .
@('Manifest-Version: 1.0', "Main-Class: $main", 'Class-Path: ordering.jar', '') |
    Set-Content -LiteralPath "$audit/linked-exit.mf" -Encoding ascii
jar --create --file "$audit/linked-executable.jar" --manifest "$audit/linked-exit.mf" -C "$audit/linked/classes" .

java --limit-modules java.base --class-path "$audit/embedded/classes" $main
java --limit-modules java.base -jar "$audit/embedded.jar"
java --limit-modules java.base --class-path ("$audit/linked/classes" + [IO.Path]::PathSeparator + "$audit/ordering.jar") $main
java --limit-modules java.base --class-path ("$audit/linked-plain.jar" + [IO.Path]::PathSeparator + "$audit/ordering.jar") $main
java --limit-modules java.base -jar "$audit/linked-executable.jar"

jdeps -R -verbose:class -filter:none "$audit/embedded.jar"
jdeps -R -verbose:class -filter:none --class-path "$audit/ordering.jar" "$audit/linked-plain.jar"
jdeps -R -verbose:class -filter:none "$audit/ordering.jar"
jdeps --missing-deps "$audit/embedded.jar"
jdeps --missing-deps --class-path "$audit/ordering.jar" "$audit/linked-plain.jar"
jdeps --missing-deps "$audit/ordering.jar"
jdeps --print-module-deps "$audit/embedded.jar"
jdeps --print-module-deps --class-path "$audit/ordering.jar" "$audit/linked-plain.jar"
jdeps --print-module-deps "$audit/ordering.jar"

$linkedClasspath = "$audit/linked/classes" + [IO.Path]::PathSeparator + "$audit/ordering.jar"
javap -p -s -c -classpath $linkedClasspath $main 'org.eclipse.ceylon.fenix.generated.Program$$integerBox' 'org.eclipse.ceylon.fenix.generated.Program$$t3' 'org.eclipse.ceylon.fenix.generated.Program$$t4' 'org.eclipse.ceylon.fenix.generated.Program$$t5'
~~~

The staged manual invocation reproduced all five exact launches.
The audit saved actual commands and process streams, generated source
maps, class-entry digests, native origins, disassembly and runtime
metadata in `build/m170/audit/`. The three recursive dependency
inspections reported 123 embedded, 120 linked and 129 ordering-runtime
distinct class edges. All JDK edges resolve to `java.base`, all
missing-dependency outputs are empty and each module-dependency
query prints only `java.base`.

The [durable class manifest](r3-executable-closure.md) records the
41 class rows across the three tables, combining the eight identical
application owners present in both application modes. The ordering
JAR matched its previously verified digest. Embedded Float, Byte
and ByteValue ship without a symbolic path from the witness entry
owner. The linked application reaches eight of the ordering runtime's
25 classes symbolically. The three metadata-only owner references
receive no execution claim, and the linked Integer string conversion
uses neither an extrema body nor the runtime's Integer instance factory.

## 2026-11-24 completion validation

The [development feedback record](development-feedback.md#m170-packaged-r3-witness)
records the exact timed wrapper, environment and frozen-input digest.
The first fresh run exited 0 after 601.0565489 seconds. All 659 tests
passed, including the five launches in the added CLI case. All 658
M169 test identifiers remain. The before and after manifests cover
the same 626 inputs. Raw wrapper output, archived JUnit XML, test
identifier and input deltas, and the timing record are in `build/m170/`.

## 2026-11-24 independent review and closure

Independent review round 1 **approved** M170. The reviewer verified
the 626-input freeze, specification, completion archive and measured
audit. The independent probe relocated the linked executable JAR and
its manifest-relative ordering runtime into a directory with spaces.
Launching with `java --limit-modules java.base -jar` from outside that
directory reproduced the 24-line oracle with exit 0 and empty stderr.
The control launch without the runtime exited 1 with empty stdout and
reported `NoClassDefFoundError: ceylon/language/OverflowException`.
Exact commands and streams are in `build/m170/independent-review/results.json`.

Closed within [spec 170](../../specs/170-packaged-r3-witness.md) under
the approved batch.

## 2026-11-24 batch reassessment

M163–M170 are closed after independent review with one local commit
per milestone. The [exit audit](r3-exit-audit.md#r3-exit-assessment)
establishes the representative R3 boundary, with prior application
and standalone library witnesses and the measured M170 input and
artifact closure. Broader language forms, the outstanding resource
evaluation ordering decision, and full original JVM library execution
remain open. General JVM library, metamodel and serialization scope
belongs to the R4 and R5 roadmap.
