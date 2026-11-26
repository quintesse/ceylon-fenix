# Approved R4 Float closure batch

2026-11-26. Baseline M203 at `b627fd419b43260025f3d9adc964cb72c3579af3`.
The user approved M204–M219 on 2026-11-26 for implementation, independent review and local closure commits. M204 has a measured implementation route.
Later milestones depend on the probes and decisions below. The batch goal is
to close the complete original JVM-facing Ceylon Float contract and prove it
through both R4 witnesses on a reproducible successor runtime.

## Baseline and dependency evidence

M203 reproduced the 130-entry runtime, 57 scalar classes, 59 combined
classes, and the 41-line scalar and 70-line combined oracles. Its incremental
suite passed 688 fresh tests in 527.947 seconds. It covers runtime-owned Float
boxes and protocol operations and the checked sum/product loops over the
admitted streams. It leaves native branches and other Float bindings open.
[M203 evidence](../docs/history/milestone-203-successor-witness-replay.md)

On Temurin 25.0.4.1+1, a fresh isolated-sourcepath javac probe of pinned
`Float.java` against the archived M203 runtime (SHA-256
`d742daee4a744b7699900ed203efa71b09d0f85bca8cc6ef204c55309f477de0`)
exited 1 with 18 diagnostics. Eight identify Array,
two identify `Iterable.getFromFirst`, one identifies `parseFloatInternal_`,
five identify `formatFloat_`, and two identify the exception message carrier.
The reference checkout matched `060c4faecbcf0f334565832354683b4bb1d31e2c`
and the two original Float sources had no working-tree changes. M203 measured
317 diagnostics, including cascades, for the full Array source. The probe
confirms immediate compiler dependencies. Transitive linkage and execution
still require the milestone checks below.

~~~powershell
$runtime = 'build/m203/implementation-final/working output %/language.jar'
$probe = 'build/r4-post203-plan'
New-Item -ItemType Directory -Force "$probe/empty","$probe/classes" | Out-Null
javac --release 25 -proc:none -implicit:none -XDrawDiagnostics -Xmaxerrs 1000 -sourcepath "$probe/empty" --module-path "$probe/empty" -cp $runtime -d "$probe/classes" ../ceylon-eclipse/language/runtime/ceylon/language/Float.java
~~~

## Milestones and runnable exits

| Milestone | Capability and prerequisites | Runnable acceptance and boundary |
| --- | --- | --- |
| **M204** | Publish pinned two-operand `Float.smallest` and `largest` on the existing verified owner. | Compile a Ceylon caller with explicit runtime input and run a separate observer. Check both signed-zero orders, finite values, infinities and NaN, and inspect the static call sites. Stream extrema remain separate. |
| **M205** | Close direct Float constructor, properties and methods against the checked declaration. Verify the pinned exception bodies and reconcile their message carrier with the runtime's Exception. Depends on M204's owner inventory. | Exercise boxed and scalar call sites where applicable, including `compare` on NaN, `integer` overflow, boundary powers, signed zero and symmetric Float/Integer equality and hash. Preserve the M30 decisions on conversion at +2^63 and equality at ±2^53. Check actual exception owner and message. Record each native adaptation and retained legacy-JVM helper. |
| **M206** | Publish the checked Float extrema on exact source iterables. Use original generic `Absent` bounds and checked branch behavior. Depends on M204–M205. | Independently compile `{Float*}` and `{Float+}` producers and consumers. Check empty versus nonempty result types, signed zero, NaN and infinity, ordered pulls and throwing tails. Reject incompatible element and absence types. Record these checked bodies as an independently verified control for the later JVM-native decision. |
| **M207** | Reuse the checked `ParseException` constructor and publish the linked `Float|ParseException` result path. | A compiled Ceylon consumer narrows both arms across a library boundary and observes the original message and type. An observer checks owner and descriptor and rejects a substituted owner. Main parser comes in M209. |
| **M208** | Admit the pinned parser's Character and control-flow prerequisites and select the JVM `Double.parseDouble` leaf through its actual JDK signature, including the declared unchecked `NumberFormatException`. | Run the pinned suffix mapping through all ten suffixes, range and invalid-state cases. Exercise supplementary-character traversal and slicing by code point, and confirm selected leaf bits for negative zero, overflow and underflow. Verify checked exception flow and reject an unsupported leaf signature at trusted selection. |
| **M209** | Compile the original `parseFloatInternal` state machine and publish `Float.parse` and the original nullable `parseFloat(String?)` wrapper. Depends on M207–M208. | An independent compiled consumer checks valid decimal, exponents and SI suffixes, plus malformed and incomplete inputs, whitespace, supplementary characters and the original error text. Verify that the wrapper returns null for bad and null inputs. Inspect owner linkage through both result arms. |
| **M210** | Check and lower the real JVM StringBuilder behavior reached by `formatFloat`. Resolve actual JDK overloads and return carriers. | Build the original selected source behavior and run append, `appendCharacter`, membership and result extraction over supplementary characters. Check fluent return identity and visible evaluation order. Record any other StringBuilder members as separate R4 obligations. |
| **M211** | Link the original format helpers and the selected `Math.log10` leaf. Exercise integer/Character operations, numeric conversions, local functions, `let`, mutation and post-increment used by the body. | Run the pinned helpers with limits including tiny subnormal and maximum finite values, scale steps beyond 308, and ties-to-even at informative boundaries. Confirm String repeat, reversal and digit-range use against the linked owners. |
| **M212** | Compile the original deprecated `formatFloat` body and its `Float.format` caller. Depends on M210–M211. | Run omitted, named, positional and explicit-null argument forms with once-only argument effects. Verify signed zero, NaN and infinities, grouping, Unicode separators, invalid separator assertions, precision normalization and rounding without scientific notation. Use the pinned `language/test/numbers.ceylon` cases and additional boundary fixtures. |
| **M213** | Close the real Float-indexed Iterable/List paths required by the native owner, including the checked `Iterable.getFromFirst` default. Resolve relationship and slot types before freezing the spec. | Run a source List with separately observable `size`, indexed reads and a throwing iterator, plus a plain Iterable with ordered pulls. Check cross-artifact signatures and miss behavior. Verify prior text/List prefix execution. |
| **M214** | Find and deliver the first runnable real Array dependency group identified by isolated javac and classfile linkage. Resolve the mutually dependent collection, metadata, descriptor and support owners as a group. | Build it from pinned/adapted inputs with empty sourcepath and no Ceylon seed. Instantiate and traverse a real Float Array using its descriptor and canonical Finished. Reconcile required symbols by binary name and descriptor. If the group cannot be bounded and run, resize the remaining Array work before advancing. |
| **M215** | Finish Array paths used by Float, preserving the original primitive storage and explicit Java interop. Depends on M214. | Run real Array constructors and primitive array conversions through linked calls and a Java observer. The pin exposes `float[]` via the Java Float carrier and `double[]` via the Ceylon Float carrier. Verify the binary32 branch in an explicitly scoped JVM observer if the static types require an erased call. Check empty and nonempty arrays, storage, aliasing where promised and wrong carrier rejection. Record remaining Array API obligations explicitly. |
| **M216** | Bind original JVM `sum` and `product` including Array, List and Iterator dispatch. Depends on M213–M215. | Distinguish float-precision accumulation from double using `[16777216f, 1f, -16777216f]` for sum and `(1 + 2^-23) * (1 - 2^-23)` for product. The float product is `1.0` and the double product is `1 - 2^-46`. Check identities, NaN, signed zero, encounter order, branch choice and failure propagation. Preserve M201 coverage as a control. |
| **M217** | Bind JVM stream `min` and `max` across all three native paths, after the compatibility decision below. Depends on M206 and M213–M215. | Test ascending, descending, empty and singleton inputs, mixed signed zero, infinity followed by NaN and errors in a later pull. Check boxed runtime result, distinct `Absent` result types, branch selection and exact consumption expectations against the decided contract. |
| **M218** | Consolidate the complete Float owner and retire its projection omissions. Depends on M204–M217. | Compare every shared declaration and inherited slot to actual owner/signature, bridges, defaults, type information, metadata and callable behavior. Compile a generic `minOf<A>(Iterable<Float,A> xs)` with `A satisfies Null`, pass nonnumeric objects to `equals`, and exercise references to supported declarations including the constructor. Compile the pinned native source with recorded minimal adaptations and unchanged Ceylon sources. Reconcile emitted classes/resources, metadata aliases, Java interfaces, retained helpers such as `valueOf` and `$power$`, and intentional ABI differences in both directions. Reject incomplete indexed payloads. |
| **M219** | Replay the R4 witnesses and audit Float closure. Depends on M218. | Rebuild from isolated source-only inputs and compare runtime and application class/resource bytes. Preserve the 41-line scalar and first 70 combined observations, then run the new Float observations in class-directory and JAR forms, ordinary and registered, with full JVM verification. Check owner origins, no compiler or legacy checkout at runtime, and causal failures for missing, conflicting and tampered inputs. |

## Compatibility decision and route checkpoints

M218 is split into runnable checkpoints. M218a builds and verifies the full
pinned JVM owner against the real parser, formatter and collection owners.
The source-side closure still requires callable references and defaults,
checked `equals(Object)` transport, open reified `Absent` forwarding, and
standalone Float producers. M218a leaves those acceptance checks open.
M219 still depends on the complete M218 audit.

The original Java iterator branch of `Float.min` calls `Math.max`. A
scratch package peer compiled that exact iterator body against the M203
runtime and ran it on a non-List, non-Array iterable of `[2.0, 1.0]`
under `java --limit-modules java.base -Xverify:all`. It printed `2.0` and
exited 0. This differs from the indexed and Array paths and from the
documented minimum. The checked Ceylon min/max
bodies may also return on decisive infinity or NaN before a later pull.
The native paths consume the remaining values, which can expose a later NaN
or exception. Both original `Integer` implementations traverse all inputs,
including after reaching the smallest or largest representable Integer.
On 2026-11-26 the user approved full traversal on every M217 JVM path and the
attributed fix from `Math.max` to `Math.min` in the iterator minimum. Test
later NaN and later iterator failures after either decisive infinity or NaN.
Keep the pinned `.ceylon` sources unchanged. Fix their early returns after
R0–R6 is complete and a working compiler is available, as recorded in the
[post-R6 follow-up](../PLAN.md#post-r6-follow-up).

Prefer one verified runtime Float owner. Reuse the current checked-body and
protocol paths during development, then reconcile them with the pinned native
owner. Audit and preserve the compiler's private scalar compare paths and
mixed NumericValue comparisons through that transition. The parser and Array
support groups can be
spec'd independently. An implementation limited to checked iteration can
ship useful behavior earlier but leaves Float-precision accumulation and the
JVM Array and List branches unproven. The full-owner path makes those branches
mandatory for the Float closure claim. The historic Array diagnostic count
includes cascades and does not size the work. M214–M215 may need subdivision
after measuring their actual mutually dependent groups. A temporary Array
stand-in cannot satisfy either exit.

## Handoff and completion

Start M204 at the Float static-call lowering and verified payload seam in
`LanguageLibraryBuilder`, `LanguageRuntime`, and `FloatAggregateRuntimeProduct`.
Bind the checked declaration and runtime methods through the existing runtime
admission path and extend the existing Float test family. Reuse the M203 oracle and the M203
two-method probe when drafting the detailed accepted spec. For later work,
freeze each contract against the last closed baseline, identify generated
and handwritten dependencies, and record the changes to the omission and
provenance ledgers with each candidate.

Use focused checks during edits and one fresh timed completion invocation per
frozen candidate. Reuse fixture preparation across compatible executions.
Preserve real separate compilation and verified launches. Compare elapsed
time, final task and affected case times with the previous comparable run
and batch baseline, applying the existing growth review. The M203
incremental baseline leaves about 102 seconds under the 630-second limit.
The M202 clean baseline was 533.740 seconds. Compare clean and incremental
invocations separately.
[Development feedback](../docs/usage/development-feedback.md)

Mark Float complete only when the original shared API has an executable
binding across valid source forms, the chosen JVM semantics are
verified through every original implementation path, and the audit has zero
Float-specific temporary omissions. Preserve and account for native helpers
needed by the chosen JVM layout and record any legacy ABI differences. The
overall R4 gate still requires complete JVM source selection, the full mixed
runtime inventory and both witnesses on that complete independently rebuilt
artifact. [R4 acceptance](language-library-reuse-report.md#r4--native-jvm-semantic-inputs-and-first-complete-mixed-library-build)
