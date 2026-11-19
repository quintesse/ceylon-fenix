# Approved M52–M53 batch — slice immutable sequences

The planning baseline is M51 at `3285e8c821b57a16482c322f308fff415ea10749`.
The user approved both milestones, independent review and one local commit per
verified milestone on 2026-11-19. Close M52 before implementing M53.

## Goal and batch exit

Revive original Ceylon programs and the original `ceylon.language` on JDK 25
with explicit local dependencies and standard JVM artifacts. The preceding
[M50–M51 batch](jvm-indexed-selection-batch.md) made eager selection, lookup and
sequence replay executable. This batch adds contiguous slicing through original
library refinements. The resulting slices remain indexable and replayable.

~~~ceylon
Boolean keep(Integer n) => n > 0;
shared void run() {
    Integer[] xs = {4,7,9}.select(keep);
    for (n in xs[1...]) { print(n); }
    for (n in xs[...1]) { print(n); }
    for (n in xs[2..0]) { print(n); }
}
~~~

The first two loops print `7, 9, 4, 7` on separate lines. M53 adds the final
loop with `9, 7, 4` on separate lines.

## M52 — one-ended slices

Support `xs[from...]` and `xs[...to]`, plus direct and retained `spanFrom` and
`spanTo`, over existing materialized `Sequential`, `Sequence`, and `Empty`
shapes, their supported equivalent views and the existing element domain.
Invoke the unchanged `ArraySequence` and `Empty` refinements, including the
original `Sequence.lastIndex` getter reached by `ArraySequence.spanTo`.
The checker can resolve the public method to `Ranged` or a sequence refinement.
Use the checked identities for dispatch and keep the admitted receiver domain
bounded to existing sequence shapes.

For a nonempty sequence, a suffix from zero or lower and a prefix through the
last index or higher return the receiver. A suffix starting beyond the final
index and a prefix ending below zero return canonical `[]`. Empty returns itself
for every endpoint. Interior slices copy the selected references in order into
an independent backing array and preserve null payloads, element identity and
the applied element nullability. Evaluate receiver and endpoint once in source
order. Retained calls capture the receiver once and evaluate each incoming bound
at invocation. Preserve M50 index behavior and M51 eager selection behavior.

Pin selected bodies through `VerifiedSequences` and use `ScalarLowering` to
discover and register demand for both call forms and the getter. Restrict backing
Array operations to the required calls inside the pinned bodies. Check endpoints
at full Integer width before narrowing for native operations. In the checker,
repair `ExpressionVisitor.refineTypeForTupleOpenRange`, reusing the ordinary index
literal normalization and retaining fixed-tuple inference. Cover decimal, radix,
negative and extreme bounds. `4294967296` must neither crash the checker nor alias
zero in the backend. A wrong bound type is a checker error. Well-typed unsupported
range forms that reach JVM lowering get a located diagnostic and no publication.

## M53 — inclusive two-ended spans

Support `xs[from..to]` and direct and retained `span` on the same sequence
shapes. Select the unchanged `ArraySequence.span` and `Empty.span` bodies and
extend the private native Array operation as required by those bodies. Preserve
endpoint order and inclusive clipping. Compare endpoints to determine direction,
clip at full width, then narrow and copy. Descending spans reverse the copy.
The original nonempty span constructs a fresh sequence owner even for a full
span. Empty and disjoint spans return canonical `[]`.

Cover ascending, descending, clipped, singleton and disjoint spans, both orders
of signed Integer extremes, and a full span with distinct owner identity and
unchanged element references. Preserve nullable elements, receiver/bounds
evaluation order, retained capture and previously supported one-ended slices.
Verify wrong endpoint types and located rejection for unsupported range shapes.

## Validation and follow-on decisions

Extend `StreamProtocolTest`, `StreamCompilerTest`, and the existing `programs/streams`
oracle. Use the existing CLI class-directory, JAR and linked-runtime processes and
reuse the sequence owner identity checks. Record original bodies executed and any
native adaptations separately. Freeze each candidate and run the timed fresh
offline suite from the [development guide](../docs/usage/development-feedback.md).
Each milestone must complete in under 600 seconds and pass independent review
before committing. M51 passed 403 fresh tests in 536.2408126 seconds.

Fixed-tuple execution, public Array slices and length-based `measure` are outside
the batch. The original `measure` guard and native endpoint arithmetic need
separate overflow evidence. Eager projection needs its own investigation of the
ArraySequence override, native Array delegation and the anonymous capturing List
in `List.collect`. Full language-library construction remains a later capability
stage. No changes to the Ceylon-facing library API or dependency policy are needed.
