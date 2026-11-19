# M50 — immutable sequence indexing

## 2026-11-19 implementation

M50 starts at closed M49 `e1d67a9183ddc5760a211cd385eb5f88ac7078ba`
within the [approved indexed-selection batch](../../specs/jvm-indexed-selection-batch.md#m50--read-an-immutable-sequence-by-integer-index).

The checker now uses a full-width signed Integer position for tuple
element refinement. The decimal form uses the normalized spelling and
sign. Hexadecimal and binary use the same full-width bit interpretation
as scalar JVM literals. A position is narrowed only after proving it
falls in the tuple's known prefix. Fixed tuple precision, the precise
first element of a nonempty sequence and optional variadic-tail results
are preserved. Literal format and JVM range diagnostics remain on their
existing paths.

The backend recognizes single-element read syntax on the checked sequence
shapes. Both brackets and direct or retained `get` select the pinned
original List method and dispatch its delegate through the existing
ArraySequence and Empty targets. Brackets adapt the result to the
checker's proven type. The receiver and key run once in that order, even
when the type is Null. A retained lookup captures the receiver once. The
native backing check still bounds the full-width key before narrowing to
an array offset. There are no library source or native runtime changes.
[Provenance](../../IMPORTS.md#m50-original-listget)

The exact approved example also needs `Integer? else Integer`.
The backend snapshots the left operand and unboxes only the present
branch. A known Null left operand still runs before the fallback.
The shared oracle checks that only missing and stored-null results
evaluate the fallback.

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --tests '*CompileCommandTest.linksBoxedIntegerWithMixedNumbersAndStreamsInSeparateProcesses' --offline --console=plain --parallel --max-workers=2
~~~

The final focused run exited 0 in 1 minute 14 seconds. It executed
16 JVM and two real CLI tests and reused the nine passing checker
results. The shared oracle exercises stored nulls, object identity,
first-element precision, signed and wide keys, exact Empty and the
Sequence/Empty union, receiver/key order and one retained receiver.
The JVM tests verify both virtual targets and source locations, and
require located rejection before publication for unsupported receiver,
range, store, malformed key and overflowing literal cases.

The approved example compiled through the Java-source CLI and ran
under `java --limit-modules java.base` with output `4\n7\n-1\n-1\n7\n`.
A bracket-only control, without a source call to `get` or
`getFromFirst`, printed `12\n-1\n` for index zero and
`4294967296`. Its source map locates the delegate at original
`List.ceylon` line 82. Probe sources, outputs and generated applications
are under `build/m50/`.

A separate known-Null defaulting case compiled with the original
always-null warning at line 10, column 11. It printed
`receiver\nfallback\n-1\n`. The shared warning-free CLI fixture
keeps static-Null lookup and optional Integer fallback as separate
expressions.

The bundled and upstream `List.ceylon` have the same Git blob
`4aca2da73ac902f20afcd843cdde9e33f9686015` at the pinned revision.
Gradle and the compiler use the in-tree pinned resources and declared
dependencies. The sibling checkout was consulted for that provenance
comparison.

## 2026-11-19 frozen candidate and completion

The offline wrapper exited 0 in 525.8789254 seconds. All three test
tasks executed freshly and passed 401 tests with zero failures, errors
or skips. The 500 frozen code, build and fixture inputs matched before
and after. Manifest SHA-256
`8825d2a2679d77b4833cd458044a0e4fc49b1d7e3b5e0b1b9de5ed2551160d49`.
The candidate awaits independent review.
[Command, environment and coverage](development-feedback.md#2026-11-19-m50-offline-completion)

After the suite, the approved example also printed the same five
lines when compiled with the separately built boxed Integer language
slice and launched from both its class directory and a JAR with that
slice on the classpath. These outputs are reproducible from the same
staged CLI and the probe source in `build/m50/basic.ceylon`.

## 2026-11-19 independent review round 1

**APPROVED.** The reviewer recomputed all 500 candidate input hashes and
matched both archived manifests and the passing 401-test completion
record. The bundled List, ArraySequence and Empty blobs matched upstream
at `060c4faecbcf0f334565832354683b4bb1d31e2c`. Independent CLI probes
exercised retained lookup on `Sequential<Boolean?>` with one receiver
capture, a stored null and a wide miss. A bracket-only union case
exercised negative radix keys, the 64-bit sign boundary, a binary key
equal to 2³² and key evaluation after the receiver. The reviewer verified
the original source locations and a located range rejection that
published no application. Probe artifacts are under
`build/m50/review-round-1/`.

## 2026-11-19 milestone closure

The approved M50–M51 batch authorizes a local commit after independent
approval. Closure matched all 500 working-tree inputs and staged blobs
to the reviewed manifest. The verification record is
`build/m50/closure/verification.json`.

M50 establishes read-only indexing on the existing immutable sequence
surface. M51 can use it to observe the result of original eager
selection and retains its own review and completion requirements.
