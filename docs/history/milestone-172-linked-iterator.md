# M172 linked nullable Iterator

## 2026-11-24 ABI checkpoint

Baseline `d858d27b11bb25a31b357ef17d6926d749fb828b`.
The [approved batch](../../specs/r4-closure-program.md#m172-shared-iterator-finished-and-boxed-nullable-elements)
and [spec 172](../../specs/172-linked-iterator.md) define the supported
boundary. The [import record](../../IMPORTS.md#m172-shared-iterator-and-boxed-integer)
identifies the unchanged Iterator unit and the adapted native Integer
excerpt. The Git object for the checked-in Ceylon source matches upstream.

The first javac probe compiled a Java projection of the verified Iterator
shape and two independent Java clients against that interface and the M171
runtime. It confirmed `Iterator<Integer>` source signatures and the erased
`next()Ljava/lang/Object;` JVM descriptor. The consumer calls the interface,
checks the shared Finished sentinel and nullable value, and unboxes with
`Integer.longValue()J`. `build/m172/abi/` contains the scratch Java sources,
classes and `javap` output. This checkpoint was an ABI probe. The production
witness below uses both Ceylon libraries and a separately compiled Java observer.

## 2026-11-24 implementation and focused validation

`LanguageLibraryBuilder --iterator` adds the verified formal to the M171
runtime. It publishes 28 classes and eight resources, SHA-256
`9a8001ee51dfe11572386c25c0a91d0e8269c5ca090402b99d2376f7f3c1d6af`.
There is one new `ceylon/language/Iterator.class`, one revised
`ceylon/language/Integer.class`, and a new `iterator-binding.tsv`.
The source, entry and omissions records include this delta. The other
26 M171 class entries retain their hashes, including Finished, the
singleton and both original JVM leaves. The same explicitly verified
runtime supplies all four runtime owners to the clients.

Application-level Integer and Float helpers keep their existing mixed
comparison precision boundary. The new standalone Integer box implements
the original Integer comparison branch and hash fold. Its published
contract covers boxed Integer values, including the signed `long` range.
The original mixed instance Float branch and Integer hash annotation,
Java signature nullability, Ceylon variance and `Element|Finished` runtime
reification are accounted for in the spec, import and omission records.
Apply this delta and the [M171 delta](milestone-171-trusted-jvm-leaves.md)
to the [R4 path inventory](r4-inventory/sources.tsv) for current target
coverage. Collection protocols beyond this formal remain open.

~~~powershell
.\gradlew.bat :typechecker:test --tests '*BootstrapTest' :jvm:test --tests '*LanguageLibraryBuilderTest' :cli:test --tests '*CompileCommandTest.linksIndependentIteratorLibrariesAndJavaProducer' --tests '*CompileCommandTest.sourceLibraryMatchesPinnedDeclarationAndSeparateConsumer' --tests '*CompileCommandTest.linkedJvmLeavesCallVerifiedRuntimeOwnersFromCeylonAndJava' --offline --console=plain --parallel --max-workers=4
~~~

The wrapper reported success in 33 seconds. The focused reports show five
typechecker, twelve JVM/builder and three CLI passes. The new CLI case
builds the runtime, invokes the public source launcher separately for
the producer and consumer, independently compiles the Java observer with
empty source/module paths and launches it with `java.base`. The four
output lines are `42`, `null`, `finished`, `finished`. The observer checks
pull counts, immediate and repeated exhaustion, reference identity, Java
producer dispatch, signed transport, Ceylon and Java equality of independent
boxes, and Java's equal-value hash consistency. The JAR inventories and
classfile call sites attest to the actual runtime owners. The test also
checks wrong Ceylon actuals, missing runtime capability, a wrong `next`
descriptor, a duplicate runtime input and preservation of an existing
destination. Focused wrapper output and XML are under `build/m172/`.

## 2026-11-24 clean completion validation

The clean offline wrapper exited 0 in 578.5651481 seconds with 664 fresh
passes, zero failures, errors or skips and all 27 actionable tasks executed.
The matching 637-input manifests cover the revised code, build and fixtures.
All 663 M171 test identifiers remain. The independent projects overlapped
within the four-worker budget retained from M171.
[Command, elapsed time, counts and identifiers](development-feedback.md#m172-linked-nullable-iterator)

## 2026-11-24 source-only replay

Copied the 637 frozen inputs into a fresh `ceylon-fenix` directory under
`build/m172/source-only/`, with no sibling reference checkout or seed
distribution. Offline `:cli:prepareCompiler` executed all 15 tasks and
exited 0. From an unrelated working directory, the staged builder
reproduced the `--iterator` JAR SHA-256. Separate source-launch CLI
invocations built the two Ceylon libraries and ordinary javac compiled
the Java observer against the three JARs with empty source and module
paths. The observer printed `42`, `null`, `finished`, `finished` on
separate lines under `java.base` and exited 0. `jdeps --list-deps`
reported `java.base`. The class inventory contains only `Producer` and
`Exhausted` in the producer JAR and `Consumer` in the consumer JAR.
`javap` confirmed interface dispatch and the shared carrier calls.

A separate Java probe exercised the runtime's static Integer mixed-equality
helper with the `NumericValue` float carrier seam. It accepted integral
matches at both signed values just inside ±2^53 and refused the boundaries.
This probe covers the static helper. The shared boxed Float comparison
remains outside the Iterator product. Commands, source, streams, JARs and
descriptors are under `build/m172/replay.ps1` and `build/m172/replay/`.

## 2026-11-24 independent review and closure

Round 1 **approved** the 637-input candidate, manifest SHA-256
`de96cf998c45eaa3daecf0ab752237999271e6c41c4d8c9d550925133bfe9e6b`.
The reviewer verified 664 fresh clean passes in 578.5651481 seconds and
the source-only replay. An independent Ceylon forwarding iterator also
returned a runtime box by reference through the shared boundary. The
milestone closes within [spec 172](../../specs/172-linked-iterator.md).

## 2026-11-24 batch reassessment

The approved M171–M172 batch is complete. M171 established native function
and getter linkage with two unchanged original implementations. M172
added the checked Iterator formal, a shared nullable Integer transport and
existing Finished identity across independent Ceylon and Java artifacts.
The ordering JAR at M170 had 25 classes and five resources. The M172
product has 28 classes and eight resources. One existing boxed Integer
owner changed to add value equality and hashing.

M171 closed on review round 2 after project-level parallel scheduling
brought the clean suite under budget. M172 closed on round 1 and added
one test, retaining every previous identifier. The clean wrapper took
11.1171224 seconds longer than the approved M171 candidate and left
51.4348519 seconds of margin. Both milestones reproduced their runtime
digests in isolated source-only builds.

Boxed Float, runtime reification, Iterable/Singleton/Callable, module
descriptors and the broader JVM source target remain open in the
[R4 inventory](r4-inventory.md). The proposed next milestone pairs the
original `runtime` and `system` objects, exercising trusted instance and
overloaded JDK calls before the collection dependency cycle. Its scope
awaits approval. [M173 proposal](../../specs/r4-runtime-system-proposal.md)
