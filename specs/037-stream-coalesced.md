# M37 — original Iterable.coalesced and nullable primitive stream elements

**Approved for implementation, validation and independent review on 2026-11-18.** Baseline is closed M36
`c684783261771da3ac84d5b7072c9dd535003d3d`.
[Investigation and candidate comparison](../docs/history/milestone-37-stream-coalesced.md)

**Closed 2026-11-18 after independent round-2 approval and user authorization.**
[Review evidence](../docs/history/milestone-37-stream-coalesced.md#2026-11-18-independent-review-round-2) ·
[Milestone closure](../docs/history/milestone-37-stream-coalesced.md#2026-11-18-milestone-closure)

Execute the unchanged original `Iterable.coalesced` on exact source and
projected streams. It returns a lazy stream of the present elements in order.
Also admit its positive `exists` comprehension guard in user code and extend
the established exact element and generic-member domains with `Boolean?`,
`Integer?`, `Float?` and `Byte?`. This makes a nullable mapping result usable
end to end with the existing stream operations.

## Public acceptance example

~~~ceylon
class Numbers() satisfies {Integer*} {
    shared actual Iterator<Integer> iterator() => Cursor();
}
class Cursor() satisfies Iterator<Integer> {
    variable Integer i=0;
    shared actual Integer|Finished next() {
        i++;
        if (i<=3) { return i; }
        return finished;
    }
}
Integer? odd(Integer n) {
    if (n==2) { return null; }
    return n;
}
Integer? keep(Integer? previous, Integer? current) {
    if (exists current) { return current; }
    return previous;
}
void printPresent(Integer? n) {
    if (exists n) { print(n); } else { print("absent"); }
}
shared void run() {
    value optional=Numbers().map<Integer?>(odd);
    print(optional.size);
    printPresent(optional.getFromFirst(1));
    value present=optional.coalesced;
    for (n in present) { print(n); }
    print(present.fold<Integer>(0,(Integer a,Integer b)=>a+b));
    value fold=optional.fold<Integer?>;
    printPresent(fold(null,keep));
}
~~~

Both the class-directory and executable JAR entry points must produce
`3\nabsent\n1\n3\n4\n3\n` under `java.base`, exit 0 and empty stderr.
The output distinguishes a null element counted by the source from a null
removed by the getter. The staged M36 checker accepted this example.

## Execution contract

- Read the checked, pinned getter `{Element&Object*} coalesced => { for (e
  in this) if (exists e) e }` and lower its body through the same producer as
  a source comprehension. Select by declaration identity when requested or
  refined. A user member with the same name has no bearing on selection.
  Exact source read-only refinements must dispatch from concrete and exact
  Iterable receivers. A getter read evaluates its receiver once and invokes
  its override immediately. The inherited getter constructs a lazy view.
- For `E=T?` the result is `{T*}`. For non-null `E=T` it stays `{T*}`.
  Exercise empty, all-null, interleaved-null and already-present streams,
  including nullable text and a concrete nullable source reference whose
  surviving element retains identity. Cover all four primitive families with
  present false, zero, signed floating zero and high-bit Byte values. Distinguish
  genuine Finished from both null and each present value. Successive and
  interleaved traversals acquire independent cursors when the source does.
- Allow one generator over an exact admitted stream, one positive
  `if (exists x)` or `if (exists x=expression)` with an ordinary value binding,
  and one yield using the checker's narrowed binding. The guard expression may
  have effects and the yield may transform the value. Constructing the view
  performs no source acquisition, pull, guard or yield. Each `iterator()`
  evaluates the deferred source expression once and calls its iterator once.
  On `next()`, pull until the guard succeeds or genuine Finished arrives.
  Evaluate the guard expression once per payload, including null, and the
  yield once per accepted element. A subsequent explicit `next()` following
  exhaustion makes the same underlying pull as an M34 producer. A guard or
  yield failure propagates at that pull, before subsequent effects.
- Add the four nullable primitive types wherever the closed M36 element
  domain is already admitted. This covers exact named source Iterator/Iterable
  applications, next-result transport, traversal and comprehensions, the
  existing Iterable defaults, and bounded M33/M35 generic members using the
  same closed domain. Map results, fold accumulators and their exact closed
  direct and retained adapters must carry null and the correct box. Preserve
  the existing contextual rules for inline mappers, including an all-null
  mapper with explicit nullable result. Stored callables retain exact logical
  signatures. Top-level library functions keep their original parameter types.
- On a `{T?*}` stream, `first`, `last` and `getFromFirst` expose a single
  `T?`. Search skips nulls and passes `T` to its predicate. In contrast,
  ordinary callbacks such as `filter` and `fold` receive the nullable element.
  Exercise each distinct boundary in the shared fixture, including a retained
  call, a map producing an actual null, search over a null followed by a present
  value, and a fold changing between null and present. Exercise the independent
  source `exists` guard with an effectful expression, a narrowed arithmetic yield
  and a throwing branch. Existing unmodified operations retain their M36 timing.

## Representation and failure boundary

Use the private M36 numeric/Boolean optional carriers. Keep the checked
element, present element, optional result and next result distinct in admission
and IR. For a pull of `T?|Finished`, compare against the genuine Finished
singleton before recovering the possibly null payload. Snapshot the guard
expression once. Bind or unbox its present value only after the null test;
keep that binding scoped to the selected yield. Retain the typed locations of
the deferred source, payload, guard and yield for source mapping. Physical
erasure supplies no proof of logical equivalence between stream applications.

Keep Absent fixed to Null at closed applications. A source-checked
`{Integer*}` to `{Integer?*}` widening, a stored callable with an inexact
signature, or an unsupported narrowing guard must produce a located backend
diagnostic, exit 1 and no published output, including errors in unused bodies.
Assigning `{Integer?*}` to `{Integer*}` remains a frontend error. Additional
generators/guards, negated presence, arbitrary `is` tests, nonempty streams,
heterogeneous union payloads, general intersection types and general boxed
generic arguments lie outside this milestone. `defaultNullElements`, `reduce`,
flatMap/expand and prefix views have separate dependencies. Library sources,
public API, native implementations, build dependencies and runtime packaging
require no changes.

## Implementor handoff after approval

1. Extend `VerifiedStreamUnit` and `StreamProtocolTest` for the checked
   getter identity, its owner Element intersected with the original Object,
   its exact Null-absent result, comprehension over `this`, positive guard
   reading the generator binding and yield reading the narrowed declaration.
   Extend `ScalarLowering.selectStreams` and check exact getter refinements,
   including exact result applications even when their Java representation
   is shared. Prove selective original-body emission and same-name isolation.
2. Trace `ScalarLowering.element`, `scalar`, `closed`, `boundary`, comprehension,
   generic-member arguments/retained methods, and nullable projection context.
   In particular, a raw null returned as `Integer?|Finished` and a present
   unboxed Integer returned to that same slot must round-trip correctly.
   Use `ScalarIr.Producer`, `ExpressionRegions` and `JavaEmitter.producer` to
   express the guard snapshot and successful branch in the correct evaluation
   region, without retaining a frontend AST in emitted IR. Do not grant open
   intersections based on names or authorize ordinary generic classes by erasure.
3. Extend `StreamCompilerTest` and the shared `programs/streams/success.ceylon`
   and `expected.txt` consumed by `CompileCommandTest`. Promote existing
   rejection probes for optional map/fold, optional iterators and nullable
   element access into successes. Keep independent semantic and backend
   rejection coverage for the remaining boundaries. Reuse the packaged fixture
   launch per output form. Update the JVM usage guide, source-accounting
   assertions and dated history. The expected credit is 55 original bodies
   including 17 Iterable defaults, with the same 27 complete files and five
   intact selected-body files. Verify bundled source identity and native ledger.
4. Run focused checker, JVM stream and affected CLI cases during edits. Freeze
   the candidate and time one full wrapper invocation on JDK 25 from the
   project root. For ordinary Java/fixture changes use
   `.\gradlew.bat test --rerun --offline --no-build-cache --console=plain`.
   If production build or generator inputs affecting outputs change, use
   `.\gradlew.bat clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`.
   Follow the [development guide](../docs/usage/development-feedback.md).
   Record environment, fresh task totals, coverage, exit, elapsed time
   below 600 seconds, class/JAR observations and frozen input identity for
   independent review. M36's 384 tests took 466.5485706 seconds.
