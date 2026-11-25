# M201 linked Float sum and product

## 2026-11-25 Checked-body and same-owner investigation

The M200 baseline was `ece720c`, using Temurin 25.0.4.1+1 on Windows.
The verified runtime at SHA-256
`a7d72937cbf66560d2740338b86799ad9bc0e82a6ef8c893d10e860062268fca`
and the separately compiled M200 producer came from the preceding clean
run. The 19,320-byte pinned Float.ceylon has SHA-256
`827328c6d9e1a4c240e1537587e1527b6ea3989ed333a44dbbcdbbfb2c01b4bc`.
[M200 closure](milestone-200-source-float-iterable.md#2026-11-25-closure) ·
[M201 contract](../../specs/r4-linked-float-aggregates.md)

### Executed selection and projection

A scratch probe obtained `VerifiedLanguageSlice.check().nativeNumbers()`
from the staged compiler. In the checked Float class body it located two
`Tree.MethodDefinition` nodes by identity with the direct sum and product
declaration models. Each method is shared, static and non-native with
Float result and one `{Float*}` argument. Both bodies have three statements.

| Pinned lines | Checked body |
| --- | --- |
| Float.ceylon 68–74 | Initialize mutable sum with FloatLiteral 0.0. Iterate over the parameter and apply AddAssignOp to the accumulator and loop variable. Return the accumulator. |
| Float.ceylon 86–92 | Initialize mutable product with FloatLiteral 1.0. Iterate over the parameter and apply MultiplyAssignOp to the accumulator and loop variable. Return the accumulator. |

A second scratch probe checked the source member and parameter types, the
identities of the parameter read, left and right operands and returned
declaration, and both initial literal types. It took the initializer and
arithmetic operator from the actual checked nodes and projected each loop
onto the public iterator and next slots. It invoked M200's real
`NativeNumbers.stageBoxed`, inserted these two methods in its staged
Float.java, and compiled that source with an empty source and module path,
using just the M200 runtime on the classpath. Javac exited 0 and emitted
a single 11,963-byte Float.class.

Disassembly of both methods gave descriptor
`(Lceylon/language/Iterable;)D`. They acquire one runtime iterator and
use the erased `Iterator.next:()Ljava/lang/Object;` at the loop head.
The Finished identity check precedes casting to the runtime Float.
The data path invokes Float.doubleValue(), executes dadd or dmul and
branches back to next. A separate Ceylon standalone control with the same
two original loop bodies under top-level function names compiled and ran,
yielding `2.75` and `-0.0`. The ordinary stream lowerer already handles
the statements in private source mode.

### Generic arguments and authentic predecessor behavior

The pinned Java signature accepts
`Iterable<? extends Float, ? extends java.lang.Object>`. Inspection of the
real runtime and M200 Ceylon producer showed the following.

| Argument | Published Java application | javac |
| --- | --- | --- |
| M200 producer.Values | `Iterable<Float,ceylon.language.Null>` | Accepted directly |
| Singleton<Float> | `Iterable<Float,java.lang.Void>` | Accepted directly |
| Canonical Empty | `Iterable<java.lang.Void,ceylon.language.Null>` | Direct call rejected. Passing the same Empty object through an unchecked generic cast from `Iterable<?,?>` compiled and ran. |

The Empty conversion models the checked bottom element. It needs no
adapter allocation, new overload or change to Iterable/Iterator. A
scratch Ceylon source-library consumer using all three kinds of argument
reached checking but was refused by M200's source-library call admission
at its first `Float.sum(input)` invocation. The diagnostic at line 2,
column 53 requires a direct call to a supplied member or print. A
standalone M200 invocation of `Float.sum(empty)` also exited 1 with
`Unsupported JVM scalar type: {Float*}`. These are the compiler-side
binding and representation gaps for the verified successor.

### Separate JVM behavior control

A separately compiled Java observer ran on `--limit-modules java.base
-Xverify:all` with the generated Float.class, M200 runtime and M200
Ceylon producer JAR as explicit inputs. This classpath overlay is a
same-owner feasibility probe. Verified product metadata and Ceylon
call-site emission are part of implementation.

| Input | Executed outcome |
| --- | --- |
| Canonical Empty and empty M200 producer | Sum positive zero; product one |
| M200 Ceylon producer's Singleton containing −0.0 | Sum positive zero and product negative zero by raw bits |
| M200 two-value source producer | Sum 2.75 and product negative zero by raw bits |
| 1e16, 1.0, −1e16; then 1e16, −1e16, 1.0 | Sum 0 and 1 respectively. First input observed one iterator acquisition and four pulls including Finished. |
| 1e308, 1e308, 1e−308; then 1e308, 1e−308, 1e308 | First product positive infinity, second product finite |
| NaN, 2.75 | Both operations returned NaN after all three pulls including Finished |
| Failure on second pull after NaN | Both operations propagated the exact injected exception after one acquisition and two pulls |
| M200 throwing Ceylon producer | Its arithmetic exception escaped the sum |

The observer exited 0. The experiment used no sibling artifacts or
runtime Array, indexed List algorithm, extrema, parse or format methods.
The existing M197 native dependency investigation still applies to those
separate implementations, including float-array precision.
[Earlier native probe](milestone-197-numeric-replay.md#2026-11-25-float-dependency-measurement)

### Handoff and reproduction

Scratch source files, checked-node listing, refusal logs and bytecode are
in `build/m201/investigation/`. The following commands exercise the
checked projection, same-owner compilation and observer from the
repository root.

~~~powershell
$p = 'build/m201/investigation'
$r = 'build/m200/implementation'
$staged = 'cli/build/parser/lib/*'
javac --release 25 -cp $staged -d "$p/classes" "$p/Inspect.java" "$p/Project.java"
java -cp "$p/classes;$staged" org.eclipse.ceylon.fenix.jvm.Inspect "$p/src"
java -cp "$p/classes;$staged" org.eclipse.ceylon.fenix.jvm.Project "$p/src"
javac --release 25 -proc:none -implicit:none --source-path "$p/empty" --module-path "$p/empty" -cp "$r/runtime.jar" -d "$p/api" "$p/src/ceylon/language/Float.java"
javap -s -c -p -classpath "$p/api;$r/runtime.jar" ceylon.language.Float
javac --release 25 -proc:none -implicit:none --source-path "$p/empty" --module-path "$p/empty" -cp "$p/api;$r/runtime.jar;$r/producer.jar" -d "$p/observer" "$p/Observe.java"
java --limit-modules java.base -Xverify:all -cp "$p/observer;$p/api;$r/runtime.jar;$r/producer.jar" Observe
java -cp $staged cli/compile.java --library --source-root "$p" --out "$p/predecessor.jar" --language-runtime "$r/runtime.jar" "$p/consumer/Caller.ceylon"
java -cp $staged cli/compile.java --entry run --out "$p/standalone-control" "$p/loops.ceylon"
java --limit-modules java.base -Xverify:all -cp "$p/standalone-control/classes" org.eclipse.ceylon.fenix.generated.Program
~~~

The original methods and admitted runtime shapes fit the approved scope.
Production selection, direct Ceylon binding, verified publication and
independent review remain. M200's latest clean wrapper took 548.993741
seconds, compared with 524.359 seconds at batch-start M197.

## 2026-11-25 Implementation and focused verification

The `--float-aggregates` successor verifies the original static
declaration owners and the pinned Ceylon bodies. It checks each
initializer, loop parameter, immutable item, compound assignment and
return against its checked declaration identity. The builder stages
both projections on the existing Float owner before javac. The binding
record attributes sum to lines 68-74 and product to lines 86-92 of
the unmodified Float.ceylon unit.

Each loop obtains a single public Iterator and compares each raw
`next()` result with canonical Finished. It reads the runtime Float
payload and performs the checked binary64 operation in encounter order.
The two Java methods expose the same erased Iterable input and double
result, with the upstream wildcard parameter in the generic signature.
Direct Ceylon calls bind by checked Float declaration identity and use
one public argument. The generic cast for the shared Empty is confined
to its checked bottom-element boundary. The published Float Singleton
and exact source Float Iterable cross without an adapter.

The existing Float producer and consumer compile separately. The
consumer calls both methods with each of the three public shapes.
The ordinary and registered Java observer checks Empty identities,
Singleton and source signed zero, nonzero source elements, encounter
order for addition and multiplication, draining after NaN, and exact
exception propagation with no later pulls. The CLI case also
inspects the runtime loop and callers and verifies that missing or
altered bindings and a substituted Float owner refuse publication.
The packaged application keeps the existing 50 lines and adds the
static sum of Empty and product of a negative-zero Singleton.
Previous Byte and Number fixtures remain on their verified runtime.

~~~powershell
.\gradlew.bat :cli:test --tests '*CompileCommandTest.transportsFloatThroughIndependentlyCompiledSingletonConsumers' --offline --console=plain --max-workers=4
~~~

The final focused aggregate run exited 0 in 16 seconds and its case
took 14.394 JUnit seconds. The earlier broader command also exercised
`transportsByteThroughIndependentlyCompiledSingletonConsumers`,
`invokesOriginalMapsAcrossIndependentLibraries` and
`StreamCompilerTest.numericPayloadBitsAndVirtualOverrides`. Those
three passed. The aggregate rerun corrected two test expectations
for the exact JVM wildcard spelling and the first fingerprint
reported when selecting the predecessor after a removed marker.
Focused reports are under `build/m201/focused/`.

### Runtime reconciliation

The successor has 130 entries at SHA-256
`d742daee4a744b7699900ed203efa71b09d0f85bca8cc6ef204c55309f477de0`.
Compared with M200, 126 entries match exactly. The aggregate binding
record is the single addition. Float.class, the entry index and the
omission ledger changed. All source provenance entries match, including
the Float.ceylon pin. The 74 omission rows retain the native Array
and List fast paths, Array's separate float-precision accumulation,
extrema, text conversion and other native overloads.
The archive comparison is under
`build/m201/completion/runtime-delta.json`.
[Usage](../usage/jvm-language-library.md#sum-and-multiply-float-streams)

### Frozen clean validation and review handoff

~~~powershell
.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain --max-workers=4
~~~

The wrapper exited 0 in **532.834938 seconds**, 97.165062 seconds
below the limit. The host was Windows 11 Pro build 26200, Ryzen 9
5950X, Temurin 25.0.4.1+1 and Gradle 9.2.1 with four workers.
All 27 tasks executed. All 688 tests ran freshly with zero failures,
errors or skips (96 CLI, 421 JVM and 171 typechecker). Test identities
match M200 and M197.

The Float transport case adds the two checked aggregate methods,
all three public input shapes, order and cutoff checks, bytecode
checks, artifact refusals and two new packaged output lines.
It reuses the runtime build, separate producer and consumer compilation,
javac and ordinary and registered launches.

The 788-path before and after manifests match at SHA-256
`4dc8a194e8b6ab5795a268505bb16a5a78e0eabfd584b966076e71e6b9c84a44`.
Logs, timeline, XML, timing and the candidate input and runtime
comparisons are under `build/m201/completion/`.

| Seconds | M197 batch start | M200 | M201 |
| --- | ---: | ---: | ---: |
| Clean wrapper | 524.359 | 548.994 | 532.835 |
| Expanded Float CLI case | 12.268 | 13.682 | 13.757 |
| Other 95 CLI cases, summed | 497.472 | 516.094 | 504.374 |
| All 421 JVM cases, summed | 766.865 | 789.349 | 772.335 |
| All 171 typechecker cases, summed | 108.046 | 118.520 | 108.909 |

CLI check finished last in each run, followed by compiler staging.
The wrapper took 16.159 seconds less than M200 and 8.476 seconds more
than M197. The Float case increased 0.075 and 1.489 seconds against
the two respective baselines. Neither the wrapper nor an individual
case crossed a growth threshold. JUnit sums measure work across
overlapping forks.
[Development feedback](development-feedback.md#2026-11-25-m201-linked-float-aggregates-clean-validation)

## 2026-11-25 Independent review round 1

**APPROVED** against `ece720c` and manifest
`4dc8a194e8b6ab5795a268505bb16a5a78e0eabfd584b966076e71e6b9c84a44`.
All 788 actual input paths, sizes and hashes and five frozen documentation
hashes matched. The archived M200 manifest matches the baseline. The
clean task log and independent XML count verify all 688 tests ran freshly
with zero failures, errors or skips. The production staged builder
independently reproduced the 130-entry runtime at
`d742daee4a744b7699900ed203efa71b09d0f85bca8cc6ef204c55309f477de0`.
The runtime has 126 byte-identical entries, one added binding record
and three changed entries. The pinned Float.ceylon matches the upstream
Git blob, and the binding record identifies both original bodies and
their exact line ranges.

The builder verifies the checked direct, shared, static declarations and
their binding identities before deriving the initial literals and update
operators. Independent `javap -p -s -c -v` inspection confirmed both public
Float members use `(Lceylon/language/Iterable;)D` and the expected generic
wildcards. Each initializes its double accumulator, acquires the public
iterator once, invokes the erased next slot at the loop head, and checks
canonical Finished before reading the runtime Float and applying the
arithmetic. The matching suite covers the 52-line ordinary and registered
packaged witness, separately compiled Ceylon source traversal, signed-zero
bits, encounter order, continued pulls after NaN and exception cutoff.

A new source-library probe supplied the Iterable from a side-effecting
source interface call. A separately compiled Java observer under
`java --limit-modules java.base -Xverify:all` confirmed one argument
evaluation, one iterator acquisition and one call per pull for both
aggregates. An iterator-acquisition failure propagated the original
exception with zero pulls. A separate effectful method returning canonical
Empty executed once. Its bytecode forwards the same reference through
one erased Iterable cast to Float.product, with no adapter call. The
verified standalone control called a local function `sum` and the
trusted `Float.sum` and printed `3.0` and `0.0`. The authentic M200
runtime refused an aggregate with a located diagnostic and no output
JAR. A nonempty Float tuple hit the bounded transport diagnostic when
using the successor. Probe sources and logs are under `build/m201/review/`.

The clean wrapper ran in 532.834938 seconds, 16.159 seconds faster than
M200 and 8.476 seconds slower than M197. CLI check finished last in all
three runs. The expanded case took 13.757 seconds, up 0.075 seconds from
M200 and 1.489 from M197. The nine separate-compilation and packaged-launch
peers had medians of 11.988 and 11.392 seconds respectively. The control
groups were faster than M200 overall, and no wrapper or individual case
crossed a runtime growth threshold.
[Completion and timing evidence](development-feedback.md#2026-11-25-m201-linked-float-aggregates-clean-validation)

### Packaged replay

The clean staged compiler rebuilt the same successor by SHA-256, compiled
the two Ceylon libraries and separately compiled the Java observer with an
empty source and module path. Ordinary and registered packaged launches
matched the 52-line oracle under `java.base` and full verification.
The observer independently verified the Float class origin and the
aggregate behavior in both loading modes. The reproduction command is
`python build/m201/reproduce.py`. JARs, logs and complete disassembly
are in `build/m201/implementation/`.

## 2026-11-25 Closure

[Independent round 1](#2026-11-25-independent-review-round-1) approved
the linked Float aggregates. The working and staged production and
test inputs matched the 788-path reviewed manifest at SHA-256
`4dc8a194e8b6ab5795a268505bb16a5a78e0eabfd584b966076e71e6b9c84a44`.
The matching clean offline command passed 688 fresh tests in
532.834938 seconds, and the ordinary and registered packaged replays
matched the expanded 52-line oracle.

M201 is closed within the approved Float aggregation boundary. The
next action is the investigation of private scalar helper numbering.
[Approved M202 scope](../../specs/r4-float-witness-next-batch.md#m202--stabilize-scalar-helper-numbering)
