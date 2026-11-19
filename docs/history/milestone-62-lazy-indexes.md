# M62 — lazy matching indexes

## 2026-11-20 implementation

M62 starts at closed M61 `2ff55a92f7507600c4ed549a1ef767bb63c7b79b`
under the [approved batch](../../specs/jvm-stream-projection-and-sequence-navigation-batch.md#m62--lazy-matching-indexes).

The checked List.indexesWhere body retains the original `0:size`
generator, virtual `getFromFirst`, ordered exists and predicate tests,
and yielded Integer index. The lowerer specializes that checked
generator on the proven materialized sequence receiver. Each
iterator evaluates the original virtual size once and walks from
zero up to that exclusive bound. The producer captures the receiver
and predicate at construction and invokes the predicate only during
demand. Both the original stream path and the finite cursor use the
existing Iterator and Finished protocol.

The original Empty refinement returns its receiver. Exact Empty
uses a Nothing-input predicate and preserves the canonical checked
callable across a typed return. A maybe-empty sequence view still
dispatches virtually. The ordinary stream result materializes through
the existing `sequence()` implementation.

M62 adds two executed original bodies and zero native adaptations.
[Source provenance](../../IMPORTS.md#m62-original-lazy-matching-indexes)

## 2026-11-20 finite iteration and carrier reassessment

The ArraySequence size comes from its owned backing array length.
Empty is the only other physical owner and has size zero. The same
proof bounds the pending eager trim loops. M63 and M64 use a
positive-size guard and inclusive `0..end` and `end..0` spans
with `end = size-1`. Their statement loops need inclusive position
updates. M64 additionally distinguishes exhaustion from a break.
The current stream loop emitter already tracks that distinction.

Sequential and List default bodies share the private materialized
owner. The upcoming explicit List super calls need a separate
private binding for the List implementation. A returned virtual
span or canonical Empty still has the proven materialized carrier.
The following virtual sequence call can dispatch to existing
ArraySequence and Empty identity refinements. A stateful predicate
can select different boundaries across the two scans, so the final
span must preserve its checked endpoint order. These conclusions
come from the pinned bodies and current generated carrier layout.
Execution of the eager loops and wrappers remains M63 and M64
acceptance evidence.

## 2026-11-20 focused validation

~~~powershell
.\gradlew.bat :typechecker:test --tests '*StreamProtocolTest' :jvm:test --tests '*StreamCompilerTest' :cli:test --tests '*CompileCommandTest.isolatedSourceStreamsClassesJarAndTransactionalFailures' --offline --console=plain --parallel --max-workers=2
~~~

The final focused wrapper exited 0 in 58 seconds. It ran 24 JVM
tests and reused 21 checker and one real CLI passing results
with identical inputs for those tasks. The original List and Empty
results, predicate types, exclusive range and its owned size are
verified. JVM IR checks the bounded input variant, virtual size,
presence and predicate guard. The source map records the original
range, lookup, predicate and yielded index.

The shared output shows receiver and predicate factory evaluation at
construction, zero predicate calls before iterator demand, the single
callback before the first result, and fresh callbacks on replay. The
saved sequence replays without callback effects. The failure harness
observes the throwing predicate only during demand. Exact Empty and
an empty maybe-empty view evaluate the factory and invoke no predicate.
Empty identity and Nothing-input return transport are also checked.
Arbitrary List, incompatible predicates and a general user segment
fail with separate located diagnostics before publication.

The staged CLI printed `1` and `3` in the isolated direct case and
the retained case on a List carried by a materialized slice.

~~~powershell
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m62/indices-app --entry run build/m62/indices.ceylon
java --limit-modules java.base -cp build/m62/indices-app/classes org.eclipse.ceylon.fenix.generated.Program
java -cp 'cli/build/parser/lib/*' cli/compile.java --out build/m62/carried-app --entry run build/m62/carried.ceylon
java --limit-modules java.base -cp build/m62/carried-app/classes org.eclipse.ceylon.fenix.generated.Program
~~~

Both boxed-runtime launches matched all 1,536 shared stdout lines,
exited 0 and had empty stderr. Their invocations and launch streams
are under `build/m62/linked*`. Nine relevant Ceylon inputs match the
pinned upstream blobs. The sibling checkout supplied the comparison
hashes. The tests and launches used bundled sources and explicit local
dependencies.

## 2026-11-20 frozen candidate and completion

The fresh offline wrapper exited 0 in **477.2456680 seconds** with
**421 tests** and zero failures, errors or skips. The 501 frozen inputs
matched before and after. Manifest SHA-256
`eb0224253ff3c789d2c7ec2e5a4bae80526ec81bfd5e172cc249ae7d69caa013`.
[Command, environment and coverage](development-feedback.md#2026-11-20-m62-offline-completion)

## 2026-11-20 independent review, round 1

**APPROVED** with no findings. The independent Sol reviewer matched
all 501 frozen inputs and reconciled the 421 fresh passing tests.
The review also verified all nine pinned Ceylon blobs and both
1,536-line explicitly linked launch oracles.

An independent class-directory and JAR probe matched 27 expected
output lines with empty stderr. It checked independent interleaved
cursors, first and last indexes, stable exhaustion, reference
identity and replay through map and sequence. Typed retained List
and Empty methods and the null-only callback case also passed.
The script, source and launch streams are under `build/m62-review/`.

## 2026-11-20 milestone closure

The user approved one local commit per independently verified
milestone in the batch. M62 is closed within the approved lazy
matching indexes scope. The closure check matched all 501 live and
staged code, build, test and fixture inputs to the reviewed manifest,
including the input inventory. The staged paths and verification are
under `build/m62/closure/`.

[Independent review](#2026-11-20-independent-review-round-1) ·
[Offline completion](development-feedback.md#2026-11-20-m62-offline-completion)
