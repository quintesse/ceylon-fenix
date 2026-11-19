# M58 — nonempty stream projection

## 2026-11-19 implementation

M58 starts at closed M57 `c5f5fe6ef2ebe40c55bf990b250ca30b610a1a4c`
under the [approved batch](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m58--preserve-nonempty-stream-projection).

The nonempty receiver gate admits the checked original Iterable.map slot.
Both direct and retained applications use the exact stream contract and
the existing generic callback checks. The open original comprehension's
projected producer forwards its captured receiver's absence guarantee.
The Result argument independently determines the materialized Array's
element nullability. An exact nonempty materialization has type
`[String?+]` for a String? mapper. A genuine maybe-empty receiver keeps
its checked maybe-empty result and can materialize as canonical Empty.

The original `Iterable.map` and `Iterable.sequence` bodies remain intact.
The projected iterator acquires a fresh source iterator on each
traversal. Null output travels as an element. A source producer that
declares itself nonempty and ends immediately triggers the original
sequence assertion, including through a maybe-empty parameter.
[Source provenance](../../IMPORTS.md#m58-original-map-on-nonempty-streams)

## 2026-11-19 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The focused wrapper exited 0 in 1 minute 27 seconds with 17 checker,
24 JVM and one CLI test passing. The shared class-directory and JAR
oracle checks a listed literal with inferred map and a source producer
with grouped retained map. Each projection runs no callback before pull,
then exactly two callbacks per traversal in source order. Both routes
materialize nullable text as nonempty and retain a null first element.
Each replay starts at the first element, with a fresh iterator
observable on the source producer. A maybe-empty source produces Empty.

The linked Java failure harness exercised the original
`nonempty stream has no elements` assertion for mapped sources that end
on the first pull. One call uses the exact source producer. The other
passes it through a maybe-empty function parameter and invokes a
retained map. Both fail before any mapper effect. The checker and JVM
rejection cases cover an incompatible callback input, assigning the
maybe-empty result to a definite sequence, and an inexact stored
callback signature. The existing source map records the verified
Iterable.map comprehension. IR assertions check that its input and
output share the open absence contract.

Five in-tree Ceylon blobs match the pinned upstream revision. The
focused XML and hash comparison are under `build/m58/`. The sibling
checkout supplied only the upstream comparison hashes.

The staged CLI also compiled the shared fixture against a separately
built boxed Integer language runtime.

~~~powershell
java -cp 'cli/build/parser/lib/*' org.eclipse.ceylon.fenix.jvm.LanguageLibraryBuilder --boxed-integer build/m58/boxed.jar
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m58/linked-shared --entry run --language-runtime build/m58/boxed.jar jvm/src/test/resources/programs/streams/success.ceylon
jar --create --file build/m58/linked-shared.jar -C build/m58/linked-shared/classes .
java --limit-modules java.base -cp 'build/m58/linked-shared/classes;build/m58/boxed.jar' org.eclipse.ceylon.fenix.generated.Program
java --limit-modules java.base -cp 'build/m58/linked-shared.jar;build/m58/boxed.jar' org.eclipse.ceylon.fenix.generated.Program
~~~

Both launches exited 0 with empty stderr and matched all 1,371 stdout
lines. Their per-launch streams are under `build/m58/`.

## 2026-11-19 frozen candidate and completion

The fresh offline wrapper exited 0 in **499.4839868 seconds** with
**417 tests** and zero failures, errors or skips. The 501 frozen inputs
matched before and after. Manifest SHA-256
`791e921a468a87951dff8ef064205dd435bbfb6cc8b3fc9a8e15eb4239a29e61`.
[Command, environment and coverage](development-feedback.md#2026-11-19-m58-offline-completion)

## 2026-11-19 M59 dispatch reassessment

`VerifiedListCollect` already identifies `Iterable.collect` as the
root used by the generated ArraySequence and Empty collect implementations.
The generated private Sequential interface extends the private Iterable
interface. These provide the shared private dispatch slot for M59.
The default needs to be verified and installed on Iterable with the same
erased callback and applied Result-nullability parameter as the
materialized implementations. Its internal map and sequence calls can
reuse the M58 projection body and M49 materialization. The symbolic
collect Result must supply the sequence call's nullability argument.
The current public collect admission still restricts receiver carriers to
exact Array and materialized sequences. M59 retains the exact Array
route. Widened ArraySequence and Empty dispatch and unsupported
source-defined refinements remain M59 acceptance cases.

## 2026-11-19 independent review, round 1

**APPROVED** with no findings. The independent Sol reviewer verified
all 501 files against the reviewed manifest and reconciled the 417
fresh passing test results. The reviewer independently matched all
1,371 output lines from each explicitly linked launch, checked the
five upstream Ceylon blobs, and confirmed the original materialization
assertion cases.

The independent class-directory and JAR probe exercised an exact source
override through the virtual slot, receiver capture before callback
factory evaluation, chained nullable projections and map on a
materialized nonempty sequence. Both launches matched the 25-line
stdout oracle with empty stderr. Evidence is under `build/m58-review/`.

~~~powershell
java --class-path 'cli/build/parser/lib/*' cli/compile.java --out build/m58-review/dispatch-app --entry run build/m58-review/dispatch.ceylon
java --limit-modules java.base -cp build/m58-review/dispatch-app/classes org.eclipse.ceylon.fenix.generated.Program
java --limit-modules java.base -jar build/m58-review/dispatch.jar
~~~

## 2026-11-19 milestone closure

The user approved individual local commits for verified milestones
in the batch. M58 is closed within the approved nonempty projection
scope. The closure check matched all 501 live and staged inputs to
the reviewed manifest, including the input inventory. The verification
is under `build/m58/closure/`.

[Independent review](#2026-11-19-independent-review-round-1) ·
[Offline completion](development-feedback.md#2026-11-19-m58-offline-completion)
