# M200 source Iterable of Float

## 2026-11-25 Linked traversal investigation and handoff

The probes used M199 at `b25634b`, Temurin 25.0.4.1+1 on Windows and
the staged compiler. SHA-256 of the verified 129-entry input runtime was
`a7d72937cbf66560d2740338b86799ad9bc0e82a6ef8c893d10e860062268fca`.
All inputs came from this checkout and the local JDK.
[M199 closure](milestone-199-boxed-float-protocols.md#2026-11-25-closure) ·
[M200 contract](../../specs/r4-source-float-iterable.md)

### Existing ABI and source boundary

`javap -s -p` found the public
`Iterable<Element,Absent>.iterator():ceylon.language.Iterator` and
`Iterator<Element>.next():java.lang.Object`. A separately compiled Java
class successfully implemented `Iterable<ceylon.language.Float,ceylon.language.Null>`
and returned an `Iterator<ceylon.language.Float>` with independent cursor
state. Neither public interface extends ReifiedType. The projected Float
already exposes its nominal TypeDescriptor. The runtime BaseIterator has
its own descriptor convention for implementations that use that class.
This source stream needs no new public method or runtime class.

The scratch Ceylon producer constructs one cursor per iterator call.
Starting at offset 0 it returns −0.0, then 2.75, then finished. A zero count
exhausts immediately. A failure option forces a nonconstant Integer division
by zero at the second pull. A scratch Ceylon reader accepts the exact
Iterable, returns the public iterator, forwards next or narrows the payload
to Float for a scalar read.

| Probe | Observed result on M199 |
| --- | --- |
| Standalone Ceylon producer, reader and normal entry | Compile and verified JVM exit 0. The two interleaved cursors returned `-0.0, 2.75, -0.0, true, 2.75, true, true` (the Boolean observations tested the Finished type, including an initially empty cursor). |
| Same sources with the throwing entry | Compile exit 0. Verified JVM printed `-0.0` then exited 1 with `ArithmeticException: / by zero` in the source cursor's second pull. |
| Producer compiled as a public Ceylon library | Exit 1 with separate diagnostics at lines 1 and 4. The accepted source Iterable element is Integer or Integer?. A source class satisfying Iterator<Float> is restricted to the runtime Singleton cursor. |
| Reader compiled as an independent Ceylon library | Exit 1 at the exact Float Iterable argument on line 2. |
| Optional Float Iterable/Iterator library | Exit 1 at the optional Float Iterable parameter. |
| Integer Iterable returned as Iterator<Float> | Exit 1 with a semantic diagnostic locating the incompatible Iterator<Integer> result. |

The refused invocations published no corresponding library JAR. The direct
standalone results exercise the private source representation. They do not
claim that M199 supports an exported Float Iterable.

### Java control with separately compiled Ceylon consumer

The existing Float Singleton Ceylon consumer compiled successfully as a
fresh JAR against M199. Its `pull(Iterator<Float>)` exposes exactly the
public next slot. A Java source implementing the proposed parameterized
Iterable/Iterator types compiled using the JDK 25 javac, empty source
and module paths and the explicit runtime JAR. Another javac invocation
compiled a Java observer against this class, the Ceylon JAR and the runtime.
The disassembly showed `invokeinterface Iterable.iterator:()Lceylon/language/Iterator;`
in the driver and `invokeinterface Iterator.next:()Ljava/lang/Object;` in
the Ceylon consumer.

The verified JVM launch with `--limit-modules java.base` exited 0. It
checked two independently advancing cursors, the exact raw Float reference
for each encountered payload, the raw bits of −0.0, 2.75 and the canonical
`finished_.get_()` reference on repeated exhaustion and empty input.
Both payloads' `$getType$()` returned the same
`Float.$TypeDescriptor$` for the runtime Float class. Float, Iterable,
Iterator, TypeDescriptor and the returned Finished object's class were
loaded from the explicit M199 runtime JAR. On a third cursor the first
value arrived before the original injected exception escaped the Ceylon
reader on the second pull. A subsequent pull returned Finished, following
that control cursor's own state transition.

### Implementation handoff

The checked `LinkedIterator` model already includes Float and its applied
`Float|Finished` return. `LinkedIterable.carrier` and the fixed Integer
source-library application, the source numeric cursor restriction and the
Integer-only source cursor conversion must be extended. Audit next result
boxing and raw forwarding through `ScalarLowering` and `JavaEmitter`.
Preserve the existing Java-nullable Integer map and the standalone-private
selection logic. The existing M199 omission row for remaining Float
collection transport describes only Singleton. Reconcile the row with the
implemented source traversal and retain the other Float omissions.

Scratch source and logs are in `build/m200/investigation/`. Representative
commands from the repository root follow.

~~~powershell
$p = 'build/m200/investigation'
$runtime = 'build/m199/implementation-round2/runtime.jar'
$compiler = 'cli/build/parser/lib/*'
$consumer = 'cli/src/test/resources/programs/language-slice/float-singleton'
javap -p -s -classpath $runtime ceylon.language.Iterable ceylon.language.Iterator ceylon.language.impl.BaseIterator
java -cp $compiler cli/compile.java --entry run --out "$p/standalone" "$p/ceylon/producer/Values.ceylon" "$p/ceylon/consumer/Reader.ceylon" "$p/ceylon/run.ceylon"
java --limit-modules java.base -Xverify:all -cp "$p/standalone/classes" org.eclipse.ceylon.fenix.generated.Program
java -cp $compiler cli/compile.java --entry run --out "$p/throwing" "$p/ceylon/producer/Values.ceylon" "$p/ceylon/consumer/Reader.ceylon" "$p/ceylon/throwing/run.ceylon"
java --limit-modules java.base -Xverify:all -cp "$p/throwing/classes" org.eclipse.ceylon.fenix.generated.Program
java -cp $compiler cli/compile.java --library --source-root "$p/ceylon" --out "$p/values.jar" --language-runtime $runtime "$p/ceylon/producer/Values.ceylon"
java -cp $compiler cli/compile.java --library --source-root "$p/ceylon" --out "$p/reader.jar" --language-runtime $runtime "$p/ceylon/consumer/Reader.ceylon"
java -cp $compiler cli/compile.java --library --source-root $consumer --out "$p/current-consumer.jar" --language-runtime $runtime "$consumer/consumer/Consumer.ceylon"
javac --release 25 -proc:none -implicit:none --source-path "$p/empty" --module-path "$p/empty" -cp $runtime -d "$p/classes" "$p/java/Values.java"
javac --release 25 -proc:none -implicit:none --source-path "$p/empty" --module-path "$p/empty" -cp "$p/classes;$p/current-consumer.jar;$runtime" -d "$p/classes" "$p/java/Observe.java"
java --limit-modules java.base -Xverify:all -cp "$p/classes;$p/current-consumer.jar;$runtime" Observe $runtime
~~~

M199 completed its clean run in 528.5389336 seconds. Its Float CLI
case took 12.556 JUnit seconds. At batch start M197 the figures were
524.359 and 12.475 seconds. Full product validation and independent review
of the Ceylon-to-Ceylon stream remain pending. [Timing evidence](development-feedback.md#2026-11-25-m199-boxed-float-result-identity-clean-validation)

## 2026-11-25 Implementation and focused verification

Source-library emission now admits the exact checked
`Iterable<Float,Null>` and `Iterator<Float>` applications with the
M199 runtime. The Iterable's JVM signature uses the runtime Float and
Null owners. The checked iterator refinement returns the applied
Iterator, and the checked next refinement returns `Float|Finished`
as the runtime Object slot. The source cursor can cross that same
boundary from its concrete class. The existing boxed numeric union
handles each path. Scalar payloads enter next through `Float.instance`,
forwarded results retain the raw object, and the consumer can read
`doubleValue` after checking canonical Finished.

The Float source transport selection is separate from the admitted
Integer and nullable Integer map receivers. Both existing artifacts
still compile independently. The producer JAR adds a source Iterable
and private cursor, and the consumer JAR adds interface calls and a
local cursor that reads both values. The Java observer verifies distinct
cursors, interleaved pulls, raw payload identity and runtime descriptor,
signed-zero bits, a nonzero second value, repeated canonical Finished,
an initially empty stream and an exception from the producer's second
pull. The same observer runs in ordinary and registered loading modes.
The classfile checks cover both exported generic signatures,
`Iterable.iterator():Iterator`, `Iterator.next():Object`, the Float
factory and scalar recovery. Optional Float Iterable and Iterator
types and an incompatible Integer element produce located diagnostics.
Refusals leave the accepted artifacts in place. The existing Float
Singleton and protocol checks run in the same case.

The source and consumer fixtures compiled directly against the prior
M199 runtime. The runtime classes, pins, bindings and omission ledger
are unchanged. The ledger's Float collection row describes transport
supplied by the runtime. M200 emits the new Iterable and Iterator
implementations into the source JAR. [Usage](../usage/jvm-language-library.md#traverse-float-values-through-a-source-iterable)

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.retainsOptionalSingletonDescriptorsAndCursorNullAcrossArtifacts' --tests '*CompileCommandTest.invokesOriginalMapsAcrossIndependentLibraries' :jvm:test --tests '*StreamCompilerTest' --offline --console=plain --max-workers=4
~~~

The focused command exited 0 in 1m15s with 71 passing tests, including
three CLI cases and 68 JVM cases across the stream, entry and paired
families. The expanded Float case took 22.504 JUnit seconds in this
run while the JVM stream tests were active. XML copies are in
`build/m200/focused/`. The batch-start M197 clean XML gives 12.268
JUnit seconds for the Float case. The 12.475 stated in the investigation
came from M199 round 1.

### Frozen clean validation and timing finding

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The frozen wrapper exited 0 in **548.993741 seconds**, 81.006259
seconds below the limit. The host was Windows 11 Pro build 26200,
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 with four workers.
All 27 tasks executed. All 688 tests ran freshly with zero failures,
errors or skips (96 CLI, 421 JVM and 171 typechecker). Test identities
match the baseline. The existing Float case adds the source traversal,
typed and raw payload checks, failure and optional transport refusals.

The 784-path before and after manifests match at SHA-256
`81680f29b425268a98c92a53aeb4d9b437671ebb3881ff4723ea94ad850fffda`.
The logs, XML and manifest comparisons are under `build/m200/completion/`.

| Seconds | M197 batch start | M199 | M200 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 524.359 | 528.539 | 548.994 |
| Expanded Float CLI case | 12.268 | 12.556 | 13.682 |
| Other 95 CLI cases, summed | 497.472 | 500.218 | 516.094 |
| All 421 JVM cases, summed | 766.865 | 761.357 | 789.349 |
| All 171 typechecker cases, summed | 108.046 | 107.258 | 118.520 |

CLI check finished last in all three runs. The wrapper grew
20.455 seconds (3.870%) from M199 and 24.635 seconds (4.698%) from
M197, crossing both growth thresholds. The expanded case increased
1.126 and 1.414 seconds against those respective baselines. No
individual case crossed the threshold. The unchanged cases
in all three modules used more JUnit seconds than either baseline.
Typechecker sources and tests are byte-identical to M199.
JUnit sums measure overlapping work. A matched timing comparison
investigates the wrapper increase.
[Development feedback](development-feedback.md#2026-11-25-m200-source-float-iterable-clean-validation)

### Matched runtime growth investigation

The two focused passes used the same five explicit CLI filters, JDK
and worker configuration. They ran serially, first in an isolated
checkout of M199 at `b25634b`, then on the frozen M200 inputs. The
command used `:cli:test --rerun --offline --no-build-cache
--console=plain --max-workers=4`. Both exited 0. The matched command,
logs and JUnit XML are under `build/m200/matched-timing/`.

| JUnit seconds | M199 | M200 | Change |
| --- | ---: | ---: | ---: |
| Expanded Float transport | 12.065 | 12.362 | +0.297 |
| Boxed Float owner | 8.373 | 8.365 | -0.008 |
| Optional Singleton and cursor null | 9.934 | 9.795 | -0.139 |
| Captured maps | 30.198 | 29.990 | -0.208 |
| Character cursor linkage | 13.332 | 13.160 | -0.172 |
| Four unchanged controls, summed | 61.837 | 61.310 | -0.527 |

The matched cases isolate the expanded separate-artifact test from
the full-suite overlap. The initial staging work differed between the
checkouts, so the comparison uses JUnit case times. The additional
checks reuse the existing runtime build, producer and consumer compiler
invocations, javac and both launch modes. The optional element refusal
adds one source-library check on a new input. It has to reach the
transport admission check after semantic validation, while the earlier
wrong-type cases stop in semantic analysis.

The measured change specific to the expanded case is small. The
full wrapper's increase coincided with higher times across unchanged
CLI, JVM and typechecker groups. The matched controls did not reproduce
that spread, and the typechecker code and fixtures have no input delta.
The timing evidence supports treating the broad increase as run-to-run
variation. These measurements reuse the frozen full validation and
are ready for independent review.

### Packaged replay and runtime reconciliation

The clean staged distribution rebuilt the runtime at SHA-256
`a7d72937cbf66560d2740338b86799ad9bc0e82a6ef8c893d10e860062268fca`,
byte-identical to M199. All 129 archive entries match, including the
73 omission rows and every binding, index and provenance record.
The separate source JARs, Java observer, verified launches and complete
javap output are under `build/m200/implementation/`. The 50-line
combined witness matched in ordinary and registered mode. The observer
passed its source cursor, Float identity, descriptor and exception
checks in both defining loaders. The reproduction command is
`python build/m200/reproduce.py`. The full runtime entry comparison is
in `build/m200/completion/runtime-delta.json`.

## 2026-11-25 Independent review round 1

**APPROVED** against `b25634b` and manifest
`81680f29b425268a98c92a53aeb4d9b437671ebb3881ff4723ea94ad850fffda`.
All 784 actual input paths, sizes and digests and five frozen specification
and documentation hashes matched. The M199 timing checkout also matched
all 783 previously validated inputs. The independent XML count found 688
matching cases and zero failures, errors or skips. The clean task log and
matching byte-identical runtime JAR established the full verification
evidence for the candidate. All 129 runtime entries and 73 omission rows
are identical to M199.

Inspection of the producer and consumer disassembly confirmed the public
`Iterable<Float,Null>` and `Iterator<Float>` applications, the runtime
`Iterable.iterator():Iterator` and `Iterator.next():Object` slots and the
runtime box and scalar recovery calls. The matching suite exercises the
producer's fresh cursor allocation and its empty, signed-zero, second
payload, repeated exhaustion and throwing cases in both loading modes.

An independent source library with an Iterable and an Iterator that
forwards an upstream Float cursor compiled against the authentic M199
runtime. A separately compiled Java observer using explicit JARs and
`java --limit-modules java.base -Xverify:all` observed the identical
pre-existing Float box and its nominal descriptor, propagation of an
injected exception by identity, and repeated canonical Finished. The
forwarding methods each issued one erased `Iterator.next` invocation and
returned its raw result. An `Iterable<Float,Null>.map` call producing
Integer, an `Iterable<Float,Nothing>` argument, and a source class
satisfying `Iterator<Float?>` each exited 1 with a located diagnostic and
published no JAR. Probe commands and disassembly are under
`build/m200/review/`.

The clean wrapper growth of 20.455 seconds from M199 and 24.635 seconds
from M197 crossed the investigation threshold. CLI check finished last in
all three runs. The clean run increased the expanded case by 1.126 seconds
against M199, while 63 of 95 other CLI cases, 277 of 421 JVM cases and
133 of 171 byte-identical typechecker cases also took longer. The
implementor's matched case XML showed +0.297 seconds for the expanded
case and −0.527 seconds across four unchanged controls. A reverse-order
review repeat used warmed M200 and M199 worktrees, the same five explicit
test filters and the same staged prerequisites. In both invocations
`:cli:test` executed freshly and all 17 other tasks were up to date.

| Seconds | M199 | M200 | Change |
| --- | ---: | ---: | ---: |
| Warmed focused wrapper | 73.862 | 75.094 | +1.232 |
| Expanded Float transport | 11.332 | 12.542 | +1.210 |
| Four unchanged controls, summed | 60.712 | 60.883 | +0.171 |

The controls were the boxed Float owner, optional Singleton and cursor
null, captured maps and linked Character cursor cases. The focused range
of +0.297 to +1.210 seconds is consistent with the extra traversal and
backend optional-element refusal while the matched controls show no
comparable broad increase. The large full-run difference coincided with
slower unchanged cases across all three modules. The repeated matched
measurements resolve that timing finding as run-to-run variation.
The 548.993741-second completion run remains the full-suite evidence.
[Clean and matched timing evidence](development-feedback.md#2026-11-25-m200-matched-runtime-growth-investigation)

## 2026-11-25 Closure

[Independent round 1](#2026-11-25-independent-review-round-1) approved
the source Float traversal and resolved the wrapper timing finding
with repeated matched measurements. The working and staged production
and test inputs matched the 784-path reviewed manifest at SHA-256
`81680f29b425268a98c92a53aeb4d9b437671ebb3881ff4723ea94ad850fffda`.
The matching clean offline command passed 688 fresh tests in
548.993741 seconds. The verified runtime is byte-identical to M199.

M200 is closed within the approved source Float Iterable boundary.
The next action is to investigate the original Float sum and product
loops through the published traversal slots.
[Approved M201 scope](../../specs/r4-float-witness-next-batch.md#m201--link-original-float-sum-and-product-bodies)
