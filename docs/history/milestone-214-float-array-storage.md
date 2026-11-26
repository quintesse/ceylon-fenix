# M214 native Float Array storage group

## 2026-11-26 Implementation and focused verification

The `--float-array` successor builds the first runnable group from the
pinned native Array.java. The original fields, classifiers, constructors,
copy loops, factories, index, cursor and List rest forwarding execute
under `ceylon.language.Array`. The checked Ceylon model supplies the
original named constructor and inherited List rest declarations. The
projection keeps real JVM List, Iterable, ReifiedType and Java
Serializable, and uses the supplied metadata and List companion.
The closed descriptor adapter accepts Ceylon Float, Java Float or Java
Double and refuses other descriptors before accessing an input iterator.
Public Ceylon Array linkage follows in M215.
[Contract](../../specs/r4-float-array-storage.md) |
[Provenance](../../IMPORTS.md#m214-native-array-storage-group)

The measured investigation archives the 317 unmodified-source
diagnostics and the narrower native group with one missing annotation,
descriptor queries and the then-missing List rest. M213 supplied
the live List companion and erased wildcard ABI. This product reuses
that implementation, adds the original ConstructorName and maps
the closed descriptor queries through the existing descriptor owner.
The isolated javac build uses an empty classpath, sourcepath and
module path for the complete successor. The runtime has zero missing
class dependencies under `jdeps`.

The maintained Float case preserves all 133 packaged application
lines and uses its existing Java observer under ordinary and registered
loaders. The observer checks actual Array, cursor and constructor
metadata origins, raw negative zero and NaN payloads, the three physical
carrier views, storage aliasing, distinct cursors, List and Iterable
copying, a live rest and independent Array copy. It checks the original
ofSize positive-zero fill from negative zero, canonical Finished,
oversize failure and descriptor refusals. Classfile inspection
checks the selected owners and descriptors. A substituted Array is refused
by compilation and registration before output, with protected digests.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --console=plain --max-workers=4
~~~

The initial focused wrapper passed in 21 seconds, and the final focused
case passed in the matched command. Reports are in `build/m214/focused/`
and `build/m214/matched-timing/`. The supplied investigator archive
`build/r4-post203-plan/array-dependency-probe.zip` has SHA-256
`5ac61c786fcddba16e48e4a2614411d2b5d584e7b2493bdddccf52fbe596cd19`.

### Growth finding and same-candidate comparison

The initial matched Float case took 19.802 seconds, up 0.704 from M213
and 5.550 seconds (38.9 percent) from M203. That crossed both case
thresholds. Three sequential publisher pairs measured 0.021–0.191
seconds of added Array publication. Five trials of the causal
registered Array refusal took 0.184–0.212 seconds and produced the
expected artifact fingerprint diagnostic in every run.

Six paired compilations ran the same observer with the same staged
classpath, empty source and module paths, and no annotation processing.
External javac took 0.784–0.852 seconds. The already-loaded JDK compiler
took 0.137–0.191 seconds, saving 0.615–0.690 seconds. Every pair
produced the same class names and bytes. Deliberately dropping the
producer JAR failed without output even while it remained on the
running JVM's classpath. The maintained Float fixture now invokes the
same JDK compiler with only its absolute runtime, producer, consumer
and application paths. The separate Ceylon compilations, packaged JVM
launches, refusal subprocesses and their output checks still run.

The final matched Float case took 19.015 seconds, down 0.787 from the
initial M214 case and 0.083 from M213. It grew 4.763 seconds from M203,
0.237 seconds below the absolute threshold. The final wrapper took
55.033 seconds and the Byte and boxed controls changed by at most
0.520 seconds from either baseline. All three cases passed. Reports
are in `build/m214/unoptimized-matched-timing/`,
`build/m214/matched-timing/` and `build/m214/phase/`.
[Matched timing](development-feedback.md#2026-11-26-m214-matched-timing-comparison)

## 2026-11-26 Frozen completion

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **542.0759629 seconds**, 87.9240371 seconds under
budget. All 27 tasks executed and 688 tests ran freshly (96 CLI, 421 JVM
and 171 typechecker), with no failures, errors or skips. Test identities
match M213. Windows 11 Pro build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1
and Gradle 9.2.1 used four workers. The 847 before and after inputs and
five documentation hashes match. The input manifest SHA-256 is
`81b96261b956a3545847a19e55652c7dac99ad2c2c801ee8c6ae85752fbb7279`
on base `3082c20bbdc1f93f310f5a933b7555b18313b23c`.
Reports, compiler staging and timing logs are in `build/m214/completion/`.

The clean wrapper decreased 2.814 seconds from M213. The expanded
Float case took 18.878 seconds, down 0.340, and Byte replay took
28.454, down 0.392. CLI check finished last, followed by compiler
staging. The equivalent three-case comparison above resolves the
growth finding. [Timing and coverage](development-feedback.md#2026-11-26-m214-native-float-array-clean-validation)

### Isolated staging and runtime reconciliation

`python build/m214/replay.py` ran the copied staged compiler from an
isolated directory with an empty user home. It recreated the exact
150-entry M213 predecessor at SHA-256
`ae6c82c13bc205a77e01f543cb04f9bc1b2e6e0a002eb33de3b0e8c2b1e76961`
and the 156-entry M214 successor at
`e9ae5e6a6417bb65e095e2ab641f7a7372808a5341229801efbd3734a42ea960`.
The new entries are the binding ledger, Array and its three nested
classes and the original ConstructorName annotation. The entry,
omission and provenance ledgers change. All other 147 entries match
byte-for-byte.

The separate javac command compiled the selected Array projection and
original ConstructorName with an empty sourcepath and module path against
the freshly built M213 dependency group. Its five class files matched
their published bytes. The build's complete successor compilation
also has an empty classpath. No earlier archive or installed Ceylon
provides the Array group. The replay matched six pinned source blobs,
found no unresolved class dependencies and recorded the physical
constructors, descriptors, copy routes and runtime owners.

Both successor launches and the M213 control produced the 133-line
oracle. The independently compiled Array observer passed under both
defining-loader routes, with only `java.base` at runtime. A direct JVM
consumer of Array failed against the otherwise valid predecessor and
published no class. Evidence is in `build/m214/replay/`.

## 2026-11-26 Independent review round 1

**APPROVED**

Reviewed the complete M214 diff on
`3082c20bbdc1f93f310f5a933b7555b18313b23c`. The 847 frozen inputs
match the canonical and matched manifests at SHA-256
`81b96261b956a3545847a19e55652c7dac99ad2c2c801ee8c6ae85752fbb7279`.
All five reviewed document hashes and six upstream source comparisons
match. The complete native Array and ConstructorName resources retain
their upstream bytes. The generated owner selects the original
storage, classification, constructors, factories, indexed reads,
iterator and rest forwarding with the recorded descriptor,
inheritance and annotation adaptations.

The clean compiler staged into an isolated directory reproduced
the 156-entry successor at SHA-256
`e9ae5e6a6417bb65e095e2ab641f7a7372808a5341229801efbd3734a42ea960`
and the exact 150-entry M213 predecessor. All 147 shared payloads,
155 entry index rows and 17 new binding rows match. Disassembly
confirmed the original primitive copies, List iterator route,
rest forwarding and unsafeItem cursor call. Jdeps found no missing
runtime dependencies.

An independently compiled source producer and Java observer tested the
three Float-family descriptors and exact box classes, raw signed zero
and NaN payloads, caller-backed factories and independent copies.
The ordinary and registered observers verified the ownership of
Array, the named constructor metadata, the runtime iterator and
canonical Finished. The observer also verified the pinned original
effect order for empty and nonempty List materialization, an abrupt
plain Iterable pull, a live captured rest and canonical Empty. The
three ofSize zero-fill outcomes, signed primitive reads, size
assertion, null factories and unsupported descriptor refusal pass.

The predecessor retained earlier String prefix and Float formatting
through both launch modes and refused the new JVM Array dependency
at javac. The new runtime rejected a missing Array binding and a
reindexed replacement of the original constructor marker before
compilation output or registered witness execution. All twelve
protected artifact digests match.

The initial Float case growth crossed the matched threshold at
19.802 seconds, up 5.550 from M203. Comparing all six retained
javac A/B profiles confirms identical sets and bytes for the six
observer classes in each pair. The saving ranged from 0.615 to
0.690 seconds with a median of 0.656. Fresh independent external and
in-process compilations also produced identical classes. The
frozen variant comparison shows a single test source change. The
explicit-classpath refusal still failed with the missing producer
while the running JVM could load it, and published no class. The
maintained test retains both JVM launches and all separate rejection
checks.

~~~powershell
python build/m214/review-round-1/provenance.py
python build/m214/review-round-1/probe.py
~~~

The canonical offline wrapper executed all 27 tasks and 688 fresh
tests with no failure, error or skip. JUnit identities match M213.
CLI check finished last, followed by compiler staging. The wrapper
took 542.076 seconds, down 2.814 from M213. Float and Byte replay
took 18.878 and 28.454 seconds, down 0.340 and 0.392. No clean
growth threshold was crossed.

The optimized matched Float case took 19.015 seconds, down 0.787
from the initial candidate, down 0.083 from M213 and up 4.763 from
M203. The wrapper took 55.033 seconds, down 0.520 from M213 and up
5.327 from M203. Both unchanged controls moved by at most 0.520
seconds against the accepted baselines. The measured setup saving
closes the growth finding.
[Matched timing](development-feedback.md#2026-11-26-m214-matched-timing-comparison)

## 2026-11-26 Closure

[Independent round 1](#2026-11-26-independent-review-round-1) approved
M214. All 847 working and staged inputs match the reviewed manifest at
SHA-256 `81b96261b956a3545847a19e55652c7dac99ad2c2c801ee8c6ae85752fbb7279`.
The five reviewed documentation hashes match. The clean offline check
passed 688 fresh tests in 542.0759629 seconds. The corrected matched
Float case took 19.015 seconds, down 0.787 from the initial candidate
and 4.763 above the matched M203 baseline. The isolated publisher and
independent javac reproduced the new Array group and exact predecessor.

Both native source imports retain the original whitespace as part of
their verified upstream bytes. The closure whitespace check excludes
those two pinned files and checks all other staged files.

M215 links the public Ceylon Array calls and primitive conversions.
[Approved batch](../../specs/r4-complete-float-witness-proposal.md#milestones-and-runnable-exits)
