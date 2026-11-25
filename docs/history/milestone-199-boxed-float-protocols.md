# M199 boxed Float protocol dispatch

## 2026-11-25 Native and separate-compilation investigation

The baseline was M198 at `f8f2573684d1db40be23236f7dcf9cfbfb8e0f05`
with Temurin 25.0.4.1+1 on Windows. The 128-entry M198 JAR had SHA-256
`9911fb85f013ba6748315fa1a07f22582ca42ed65b115450e9ed070bbd69a6bd`.
The pinned revision `060c4faecbcf0f334565832354683b4bb1d31e2c` supplied
the reference `language/runtime/ceylon/language/Float.java` at SHA-256
`794a3575e4a277b7540829122a27a04b97b1fb246e602b9c12737cce397a755e`.
The checked original Float.ceylon has SHA-256
`827328c6d9e1a4c240e1537587e1527b6ea3989ed333a44dbbcdbbfb2c01b4bc`.
[Scoped contract](../../specs/r4-boxed-float-protocols.md) ·
[M198 closure](milestone-198-linked-number-protocols.md#2026-11-25-closure)

### Native signatures and dependencies

The M198 Float box implements NumericValue and ReifiedType and provides
primitive static helpers. Its checked Ceylon declaration already satisfies
Number<Float> and Exponentiable<Float,Float>. A scratch source appended to
the current projection all 20 native language overrides selected in the
contract and the three original Number, Invertible and Comparable mixin
accessors. Adding the two applied parents and the existing Transient and
Util imports supplied the signatures, metadata and companion hooks. All
other annotations required by these methods were available in the slice.
The compile probes used only the explicit M198 dependencies and empty Java
source and module paths.

| Compile input | javac result |
| --- | --- |
| Complete pinned Float.java | Exit 1, 18 diagnostics. Eight Array references, two missing Iterable.getFromFirst calls, one parse holder, five format holder references and two incompatible string carriers in compare overloads. |
| Existing projection and 23 unedited selected methods, including annotations | Exit 1, one diagnostic. The instance compare attempts to pass a Ceylon String to Exception(java.lang.String). |
| Same selection with the Java literal passed directly to the Exception constructor | Exit 0, one Float.class. Twenty-two of 23 selected method declarations and bodies are unchanged. |

The selected instance methods retained Float argument/result types and
the three Integer-argument methods retained primitive long parameters.
The JVM class contained 17 javac-generated synthetic bridges. In particular
`power(Object):Object` casts its input to `ceylon.language.Float` and invokes
`power(Float):Float`. The guarded native companion accessors refer to
the existing Util.makeUnimplementedMixinAccessException. All selected
language slots have concrete native methods, including the four
Comparable predicates, so none requires forwarding through the guards.
The native predicates use direct floating-point comparisons. A NaN
ordering call through an inherited Comparable default would instead
reach the throwing native compare method.

### Executed boundary and edge probes

Two independent M198 Ceylon compiler invocations produced the existing
Float Singleton producer and consumer JARs. Their bytecode showed that
the producer calls Float.instance(double), the consumer's scalar first
unboxes with Float.doubleValue(), and its iterator pull returns the raw
object. A scratch copy of the M198 JAR replaced just Float.class for a
JVM ABI control. Its published fingerprint index still belongs to M198.
The separately compiled Java observer ran in ordinary verified mode
against this control, with the Ceylon JARs and only `java.base`.

The observer obtained the original `-0.25` box from the producer's
Singleton and recovered the identical reference through the consumer's
iterator. It confirmed canonical Finished on the next pull. Through
Number and Exponentiable the same box returned sign `-1`, fractional
part `-0.25` (the same instance), and power `0.0625` with exponent
`2.0`. Its Java bytecode used the published `()J`, `()Object` and
`(Object)Object` interface descriptors respectively. Reflected erased
power reported bridge and synthetic status and invoked the typed method.
Float, Number, Exponentiable and Comparable came from the same control JAR.

| Additional input | Executed observation |
| --- | --- |
| Negative zero | Sign 0. Fractional part, whole part and cube retained the negative zero bit. Magnitude had positive zero bits. |
| NaN | Sign 0, fractional part NaN, square NaN, zeroth power 1. Compare threw ceylon.language.Exception with message `NaN is not comparable`. All four ordering predicates returned false. |
| Negative infinity | Sign −1, fractional part negative zero, whole part identical to the input, square positive infinity. |
| Float 42 and Integer 42 | Equality held in both directions and the hash codes matched. |

The observer exited 0. An initial scratch assertion expected NaN for
NaN to the zeroth power. The retained native helper falls through to
Math.pow for that input and the result is 1. The corrected control checks
both that observation and the NaN result for exponent 2.

M198's CLI refused the proposed exported `Number<Float>` result on the
producer and the `Number<Float>` parameter on the consumer. Both processes
exited 1 with a located diagnostic requiring an exact source-library self
type. The existing TypeUse for an ordinary source-library Float is
`double`. A protocol application must instead use the boxed nominal
argument. The proposed consumer accesses `item.sign`, `item.fractionalPart`
and `item.power(factor)` from the protocol types. Ceylon-emitted calls to
these interfaces, registered launch and rejection through the successor
product's own fingerprint validation remain implementation work.

### Reproduction

Scratch sources, standalone input selections, disassembly, oracle and
diagnostic logs are under `build/m199/investigation/`. The historical
control sequence is reproducible against the M198 JAR and staged compiler.

~~~powershell
$p = 'build/m199/investigation'
$runtime = 'build/m198/implementation/runtime.jar'
$f = 'cli/src/test/resources/programs/language-slice/float-singleton'
python "$p/probe.py"
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $f --out "$p/producer.jar" --language-runtime $runtime "$f/producer/Producer.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root $f --out "$p/consumer.jar" --language-runtime $runtime "$f/consumer/Consumer.ceylon"
Copy-Item -LiteralPath $runtime -Destination "$p/abi-control.jar" -Force
jar --update --file "$p/abi-control.jar" -C "$p/fixed-classes" ceylon/language/Float.class
javac --release 25 -proc:none -implicit:none --source-path "$p/empty" --module-path "$p/empty" -cp "$p/abi-control.jar;$p/producer.jar;$p/consumer.jar" -d "$p/observer" "$p/Observe.java"
java --limit-modules java.base -Xverify:all -cp "$p/observer;$p/abi-control.jar;$p/producer.jar;$p/consumer.jar" Observe "$p/abi-control.jar"
javap -p -c -s -v -cp "$p/abi-control.jar" ceylon.language.Float
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root "$p/fixture" --out "$p/fixture-producer.jar" --language-runtime $runtime "$p/fixture/producer/Producer.ceylon"
java -cp 'cli/build/parser/lib/*' cli/compile.java --library --source-root "$p/fixture" --out "$p/fixture-consumer.jar" --language-runtime $runtime "$p/fixture/consumer/Consumer.ceylon"
~~~

The 23 selected native methods and one string conversion fit the approved
M199 boundary. M198's predecessor baseline is 533.3498381 seconds and
the batch-start M197 run is 524.359 seconds. Record the existing Float
CLI case's growth, the unchanged controls and critical path with the
candidate's clean run. [Timing procedure](../usage/development-feedback.md#runtime-growth-review)

## 2026-11-25 Implementation and focused verification

The successor's `--float-protocols` builder verifies the checked
Float parent applications and selected refinements. It stages
23 pinned native methods with the existing Float scalar helpers and box,
then checks the typed runtime methods and 17 synthetic erased bridges.
The NaN compare path passes a Java literal directly to the available
Ceylon Exception constructor. All other selected native bodies match
the upstream bytes. The runtime and provenance records include the
original native file fingerprint and the selected excerpt fingerprint.
The checked Ceylon source keeps its original bytes. Production staging
reads classpath resources from this project.

Source library emission selects the real runtime counterpart for the
checked `Number<Float>` and `Exponentiable<Float,Float>` applications.
Both Float type parameters in the latter use the nominal boxed class
in signatures. A scalar Float retains the `double` Java descriptor.
The producer's `asNumber` emits one Float factory call. For the consumer's
power call, the erased interface invocation receives the original
receiver reference and a boxed scalar exponent. The returned Float
is unboxed for the scalar result. The fractionalPart call unboxes
its erased result and sign retains its primitive long return.

The existing Float CLI case builds one successor and compiles the
producer and consumer as separate Ceylon libraries. Its Java observer
runs with full verification and `java.base` in ordinary and registered
loaders. It obtains a single Float box from the producer and passes it
through both protocol views to the consumer. The test checks Ceylon
and Java sign, fraction and power at the selected boundaries, signed-zero
bits through the native magnitude and whole part, NaN comparison and four
ordering predicates, infinity,
and mixed Float/Integer equality and hash. It verifies exact generic
signatures, erased calls and the synthetic bridge's cast and typed call.
The existing combined and Float oracle portions and Singleton identity,
descriptors and exhaustion remain covered. A missing binding marker, altered binding and
substituted Float owner each leave the accepted consumer JAR unchanged.
Wrong collection and exponent arguments are diagnosed before publication.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.transportsByteThroughIndependentlyCompiledSingletonConsumers' --tests '*CompileCommandTest.linksBoxedFloatWithoutDuplicatingItsRuntimeOwner' :jvm:test --tests '*GenericReferenceCompilerTest.practicalScalarNumbersAndBoundaryVectorsExecute' --tests '*GenericReferenceCompilerTest.numericalProtocolsAcceptanceExecutes' --offline --console=plain --max-workers=4
~~~

The focused wrapper exited 0 in 43 seconds. The five selected cases
passed, including the expanded Float case in 14.016 JUnit seconds.
The first focused run had already passed the launches and bytecode
checks when it exposed a wrong expected diagnostic record for the
stripped runtime. The corrected check asserts the provenance mismatch
reported during the predecessor fingerprint check.
XML copies are in `build/m199/focused/`.

### Runtime reconciliation

The local builds produced the same 129-entry runtime at SHA-256
`a7d72937cbf66560d2740338b86799ad9bc0e82a6ef8c893d10e860062268fca`.
Relative to M198, 124 entries are byte-identical. The Float protocol
bindings record is the single addition. Float.class, the provenance,
the entry index and the omissions record changed. The 73 omission rows
identify the remaining Float collection, aggregate and text groups.
The archive delta, both runtime hashes and per-member selected source
comparison are in `build/m199/completion/runtime-delta.json`.
[Runtime and source-library commands](../usage/jvm-language-library.md#link-float-through-the-original-singleton)

### Frozen clean validation and review handoff

The clean offline wrapper exited 0 in 524.2976714 seconds,
105.7023286 seconds below the limit. The host was Windows 11 Pro
build 26200, Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1
with four workers.

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

All 27 tasks executed. All 688 tests ran freshly with zero failures,
errors or skips (96 CLI, 421 JVM and 171 typechecker). Test identities
match M198 and M197. The expanded Float transport case adds boxed
protocol linkage, ABI and bridge checks, numeric edge behavior and
runtime refusal coverage to its existing separate compilation and
packaged launches.

The 783-path before and after manifests match at SHA-256
`7a44389a6dd5b4617259665a6fc0b5c13311bd7ac23ea7374029d0f4c0d642f7`.
The wrapper log, task timeline, manifests, runtime delta, input and test
deltas, XML and timing comparison are under `build/m199/completion/`.

| Seconds | M197 batch start | M198 | M199 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 524.359 | 533.350 | 524.298 |
| Expanded Float CLI case | 12.268 | 13.568 | 12.475 |
| Other 95 CLI cases, summed | 497.472 | 506.277 | 497.392 |
| All 421 JVM cases, summed | 766.865 | 779.923 | 769.861 |
| All 171 typechecker cases, summed | 108.046 | 109.746 | 107.548 |

The CLI check completed last in all three runs, followed by staging.
The wrapper took 9.052 seconds less than M198 and 0.061 seconds less than
M197. The expanded case took 1.093 seconds less than M198 and 0.207
seconds more than M197. The peer group is nine CLI tests that exercise
separate compilation and packaged launch. Its medians were 11.466
seconds at M198 and 11.392 seconds at M197. Neither the wrapper nor
any individual case crossed a growth threshold. JUnit sums measure
work across overlapping forks.
[Development feedback](development-feedback.md#2026-11-25-m199-boxed-float-protocols-clean-validation)

The clean staged distribution independently rebuilt the same runtime
and separately compiled the two Ceylon libraries and Java observer.
The 50-line combined witness matched in both ordinary and registered
packaged launches. The observer printed
`independent Float Singleton transport preserves payload, descriptors and Finished`
after running its numeric checks through both defining loaders.
Commands, logs, JARs and complete javap output are in
`build/m199/reproduce.py` and `build/m199/implementation/`.

## 2026-11-25 Independent review round 1

**CHANGES REQUIRED** for the boxed-result boundary against `f8f2573` and
manifest `7a44389a6dd5b4617259665a6fc0b5c13311bd7ac23ea7374029d0f4c0d642f7`.

The 783 actual input paths, sizes and digests and five frozen documentation
hashes matched the handoff. Independent XML counts confirmed 688 matching
test identifiers across M197–M199 and zero failures, errors or skips. Both
baseline comparisons used the same clean command, JDK and worker count. The
wrapper ran in 524.2976714 seconds, down 9.0521667 from M198 and 0.0609108
from M197. The expanded Float case ran in 12.475 seconds compared with
13.568 and 12.268 respectively. The nine separate-compilation and packaged
launch peers had medians of 11.466 and 11.392 seconds in those baselines.
CLI check finished last each time. No wrapper, individual case or broad
unchanged-case regression triggered timing investigation.

The staged builder independently reproduced the 129-entry runtime at
`a7d72937cbf66560d2740338b86799ad9bc0e82a6ef8c893d10e860062268fca`.
The archive delta matched one new binding record, four changed entries,
124 byte-identical entries and 73 omission rows. All 23 selected native
method excerpts matched the pinned Git revision, with a single staging
adaptation in the NaN compare exception. The checked Float.ceylon digest
was unchanged. The runtime binding inventory identified 17 bridges and
disassembly confirmed the typed Float implementation and erased power
cast. The authentic M198 runtime refused exact `Number<Float>` and
`Exponentiable<Float,Float>` source-library signatures with located
diagnostics and emitted no JAR. With the successor, a separate producer
returning `Exponentiable<Float,Float>` emitted one factory call, and a
Java observer under `java.base` and full verification saw correct power,
primitive Number scaling and scalar-to-protocol argument binding.

The same verified launch exposed an extra unbox and box when an erased
protocol result is returned through another protocol view:

~~~ceylon
shared Number<Float> fractionAsNumber(Number<Float> input) => input.fractionalPart;
~~~

For `input` holding `Float.instance(-0.25)`, the native call
`input.getFractionalPart() == input` was true. The source-library method
returned a different box, so `use.fractionAsNumber(input) == input` was
false. The method calls `Number.getFractionalPart()Object`, casts to Float,
calls `Float.doubleValue()`, then calls `Float.instance(double)` before
returning `Number<Float>`. `powerAsProtocol` shows the same redundant
conversion after its native call. `ScalarLowering` currently unboxes the
physical result in the member call or property path and then performs a
new allocation in `boundary`. Converting to a scalar is required at a
scalar boundary. A direct boxed return can retain the native result and
preserve the pure-fraction identity observable from Java.

Preserve the known Float box through the direct protocol-result boundary.
Extend the existing Float consumer and observer with the boxed fractional
result and assert both receiver identity and absence of scalar conversion
in the generated method. Retain the scalar consumer and exact exponent
boxing checks. Revalidate the changed inputs with the required clean
command. The independent scripts, source, observer, output and disassembly
are in `build/m199/review/`.

## 2026-11-25 Boxed result identity fix

The Float boundary now recognizes the compiler's direct `doubleValue()`
read on a known runtime Float box. When that value crosses immediately
back to a protocol, lowering reuses the box expression. The native
interface invocation remains a single evaluation. A true scalar
result retains its `doubleValue()` call. A scalar exponent still enters
the erased power slot through the Float factory.

The existing Float consumer and Java observer now verify that
`fractionAsNumber` returns the input reference for `-0.25` in both
loader modes. Its generated method contains a single call to
`Number.getFractionalPart()Object` and no Float factory or scalar
recovery. `powerAsProtocol` boxes its exponent and returns the native
result box. `powerOf` boxes its exponent and unboxes its result.

The same five focused checks listed above passed in 43 seconds,
including the expanded case in 14.165 JUnit seconds. The previous
matched focused run took 14.016 seconds in that case.
XML copies are in `build/m199/focused-round2/`. The revised candidate
changes four production and fixture paths relative to round 1.
[Focused command](#2026-11-25-implementation-and-focused-verification)

### Revised frozen validation and review handoff

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **528.5389336 seconds**, 101.4610664 seconds
below the limit. The host remained Windows 11 Pro build 26200 with a
Ryzen 9 5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 with four workers.
All 27 tasks executed, and the same 688 tests ran freshly with zero
failures, errors or skips (96 CLI, 421 JVM and 171 typechecker).

| Seconds | M197 batch start | M198 | M199 round 1 | M199 round 2 |
| --- | ---: | ---: | ---: | ---: |
| Clean wrapper | 524.359 | 533.350 | 524.298 | 528.539 |
| Expanded Float CLI case | 12.268 | 13.568 | 12.475 | 12.556 |
| Other 95 CLI cases, summed | 497.472 | 506.277 | 497.392 | 500.218 |
| All 421 JVM cases, summed | 766.865 | 779.923 | 769.861 | 761.357 |
| All 171 typechecker cases, summed | 108.046 | 109.746 | 107.548 | 107.258 |

CLI check remained the last check task and compiler staging followed.
The wrapper increased 4.241 seconds (0.809%) from round 1,
decreased 4.811 seconds (0.902%) from M198 and increased 4.180 seconds
(0.797%) from M197. The expanded Float case changed by +0.081, -1.012
and +0.288 seconds against those same baselines. No wrapper or individual
case crossed a growth threshold. JUnit sums include overlapping work.

The 783-path before and after input manifests match at
SHA-256 `8615b395d287b8e5fabf6580c4188382e77a37d8cf8c9621b319a14e15a0c57e`.
The logs, XML, timing and the four changed input hashes from round 1
are under `build/m199/completion-round2/`.
[Development feedback](development-feedback.md#2026-11-25-m199-boxed-float-result-identity-clean-validation)

The revised clean distribution rebuilt the same runtime SHA-256
`a7d72937cbf66560d2740338b86799ad9bc0e82a6ef8c893d10e860062268fca`.
It recompiled both separate Ceylon JARs and the Java observer. The
50-line oracle matched in ordinary and registered launches. The
observer passed its identity and scalar checks in both loading modes.
Complete artifacts and disassembly are under
`build/m199/implementation-round2/`.

## 2026-11-25 Independent review round 2

**APPROVED** against `f8f2573` and revised manifest
`8615b395d287b8e5fabf6580c4188382e77a37d8cf8c9621b319a14e15a0c57e`.
All 783 actual input paths, sizes and hashes and five frozen documentation
hashes matched. Only the lowerer, CLI test and two fixture files changed
since round 1. The 27 executed tasks and independent JUnit XML count verify
688 fresh tests with zero failures, errors or skips. The production staged
builder independently rebuilt the same 129-entry runtime at
`a7d72937cbf66560d2740338b86799ad9bc0e82a6ef8c893d10e860062268fca`.

The original independent reproduction now preserves the `-0.25` receiver
identity through `fractionAsNumber`. Disassembly shows one erased
`Number.getFractionalPart` invocation, a cast to runtime Float and a
reference return. `powerAsProtocol` makes one factory call for its scalar
exponent, then returns the native result box; the scalar-returning power
path continues to unbox its result. The separate `Exponentiable<Float,Float>`
producer still uses one factory invocation. The authentic M198 runtime
still refuses both Float protocol signatures with located diagnostics.

A separate Ceylon library composed `power(exponent.fractionalPart)` and
passed `fractionalPart` through an ordinary `Number<Float>` argument. An
independently compiled Java observer supplied interface receivers that
recorded call order and the exact boxed argument. Launch with
`java --limit-modules java.base -Xverify:all` confirmed one fractional read,
the same exponent box, one power invocation and a scalar result with the
negative-zero bit. The ordinary argument path also preserved identity.
A throwing fractional getter propagated the original exception and stopped
evaluation before power. Disassembly showed only the final scalar read in
the composed path and no Float allocation or scalar read in the ordinary
protocol argument path. Commands, disassembly and outputs are under
`build/m199/review-round2/`.

The clean wrapper ran in 528.5389336 seconds. This was 4.811 seconds
faster than M198, 4.180 seconds slower than batch-start M197 and 4.241
seconds slower than M199 round 1. The expanded Float case ran in 12.556
seconds, compared with 13.568, 12.268 and 12.475 seconds respectively.
The comparator group of nine separate-compilation and packaged-launch
CLI cases had medians of 11.466, 11.392 and 11.402 seconds. CLI check
finished last in each run. Independent XML comparison found no individual
timing threshold crossing. The boxed-result finding is resolved.
[Revised clean evidence](development-feedback.md#2026-11-25-m199-boxed-float-result-identity-clean-validation)

## 2026-11-25 Closure

[Independent round 2](#2026-11-25-independent-review-round-2) approved
the boxed Float runtime and the direct boxed-result fix. The working
and staged production and test inputs matched the 783-path reviewed
manifest at SHA-256
`8615b395d287b8e5fabf6580c4188382e77a37d8cf8c9621b319a14e15a0c57e`.
The matching clean offline command passed 688 fresh tests in
528.5389336 seconds.

M199 is closed within the approved boxed Float protocol scope. The next
action is to investigate traversal of exact runtime Float values through
a separately compiled source Iterable.
[Approved M200 scope](../../specs/r4-float-witness-next-batch.md#m200--traverse-runtime-float-values-through-a-source-iterable)
