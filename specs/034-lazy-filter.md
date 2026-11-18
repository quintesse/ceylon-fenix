# M34 proposal — original filter and lazy comprehensions

**Closed 2026-11-18** after independent round-3 APPROVED and explicit user
“Close and commit M34.” authorization. See [closure](../docs/history/milestone-34-lazy-filter.md#2026-11-18-milestone-closure).

**Scope approved 2026-11-18; implementation and final review complete.** Baseline: closed M33
`7ef47797cfa20b89f60b2d9995aea4224d8ff438`. Final validation passed 384 fresh tests in 477.57949 seconds; independent round 3 approved and user-authorized closure is complete. See the [investigation](../docs/history/milestone-34-lazy-filter.md)
and [implementor handoff](034-lazy-filter-implementation-handoff.md).

Execute the unchanged original `Iterable.filter` by adding the language construct
its body uses: a lazy iterable comprehension with one source iterator and an
optional Boolean guard. The result is an ordinary exact stream consumed by
existing loops, any/every/count, selected defaults and M33 fold. This advances
roadmap R3's lazy producer capability without adding a collection runtime or
expanding M33's generic-member contract.

## Acceptance examples

The following exact program typechecks at the baseline and is rejected at
`filter` by its backend. The stdout is a **proposed, unexecuted oracle**:

~~~ceylon
class Cursor(Integer length) satisfies Iterator<Integer> {
    variable Integer index=0;
    shared actual Integer|Finished next() {
        if (index>=length) { return finished; }
        return ++index;
    }
}
class Numbers(Integer length) satisfies {Integer*} {
    shared actual Iterator<Integer> iterator()=>Cursor(length);
}
shared void run() {
    value selected=Numbers(5).filter((Integer n)=>n%2==1);
    print("created");
    print(selected.fold<Integer>(0,(Integer sum,Integer n)=>sum+n));
    print(selected.size);
    value retained=Numbers(3).filter;
    print(retained((Integer n)=>n>1).size);
}
~~~

~~~text
created
9
3
2
~~~

With the same producer declarations, this direct language witness also
typechecks and is rejected at `SequenceEnumeration` on the baseline:

~~~ceylon
{Integer*} source() {print("source");return Numbers(4);}
shared void run() {
    value values={for(n in source()) if(n%2==0) n*10};
    print("created");
    for(n in values){print(n);}
    for(n in values){print(n);}
}
~~~

Its proposed oracle is `created\nsource\n20\n40\nsource\n20\n40\n`.
Both must run through the public compiler as classes and an executable JAR on
JDK 25 under `--limit-modules java.base`, exit 0 and empty stderr.

## Bounded execution contract

**One original body.** Demand-select `Iterable.filter` and execute its intact
`=> { for (elem in this) if (selecting(elem)) elem };` expression. Keep the full
original owner and public model. Do not implement a Java filter intrinsic or
rewrite the library body. Preserve all seven previously selected defaults and
their dispatch. The returned synthetic stream implements the existing private
Iterable representation and inherits the selected real defaults; it gains no
fake Category/contains/sequence slots or public reusable ABI.

**Comprehensions.** Admit `{ for (item in source) expression }` and
`{ for (item in source) if (condition) expression }` wherever an already supported
expression can occur. Require exactly one value iterator, zero or one `if`
clause containing a single Boolean condition, and one final expression. Source
must have an exact admitted `Iterable<E,Null>` view; its output is exact
`Iterable<R,Null>`. E and R may independently be Boolean, Integer, Float, Byte,
String, String?, or an admitted nongeneric concrete source-class reference,
optionally nullable. The original filter's checked owner Element uses the same
opaque transport as M32; this is not general open-generic comprehension support.
Ordinary user comprehensions require closed E/R. R must be the expression's exact
admitted logical type; existing contextual lambda rules are unchanged.

The result may be stored, passed, returned and immutably captured through exact
stream types, and used as a source by another admitted comprehension or filter.
Separate single-generator stages may compose. Multiple generator clauses within
one comprehension, nested comprehension expressions as yielded elements, and
arbitrary iterable-valued elements are not added. This is a temporary execution
boundary, not a modification to Ceylon syntax or the original API.

**Lifetime and laziness.** Constructing a comprehension packages its immutable
lexical captures and any lexical owner; it does not evaluate the source
expression, acquire an iterator, test the guard or evaluate the yield. Each call
to its `iterator()` evaluates the source expression once and acquires one source
iterator. Source/iterator exceptions occur there. Each `next()` pulls only until
one element passes the optional guard, then evaluates the yield once and returns
it. Rejected elements do not execute the yield. A consumer that stops reading
causes no later next/guard/yield effects. No prefetch, buffering, memoization,
parallel traversal or finite limit is introduced. A filter of an infinite source
may return the next matching element; an infinite suffix with no match need not
terminate.

The filter call itself evaluates receiver then callback argument under ordinary
invocation rules, once each. The predicate is stored with its exact callable
signature; invocation is deferred to traversal. A retained `receiver.filter`
captures its receiver once, including through an exact Iterable view, then
dispatches virtually when called. An actual override returning a supplied stream
bypasses the inherited comprehension and predicate. Each resulting iterator owns
its traversal state; a source factory returning fresh iterators stays independent,
while a source deliberately sharing one iterator retains that behavior.

Only existing immutable lexical and owner capture is admitted. Mutable lexical
variables remain unsupported; do not snapshot them or add cells. Capturing an
owner retains its identity, so admitted field/getter reads happen when their
expression runs rather than at comprehension creation. Iteration bindings have
per-element value semantics, including an ordinary lambda created inside a
guard/yield expression. Preserve exact logical types across stored callbacks and
stream values; private erasure does not authorize variance conversions.

**Null, exhaustion and exceptions.** Check the genuine Finished singleton before
payload recovery or invoking user expressions. Null is an element/result, not
exhaustion, and may be kept or discarded only by the explicit predicate. Conforming
sources continue returning Finished after exhaustion. Follow the pinned
single-generator lowering's pull behavior: an explicit subsequent `next()` makes
one further underlying next call, returns Finished, and runs no guard/yield. Do
not introduce an exhaustion cache that suppresses that source effect. Ordinary
for traversal still performs only its single terminating next. Guard/yield/next
exceptions propagate with the original type, message and cause, with no later
effects in the failed invocation; no new recovery guarantee is added.

The evaluation timing above is grounded in the pinned language specification and
legacy transformation source, **not an executed legacy-runtime comparison**; the
investigation identifies the precise source anchors. M34 must establish the new
Fenix execution trace in maintained tests.

## Behavioral acceptance

Combine compatible witnesses in existing behavior families rather than starting
a compiler process per cell.

| Witness | Required observation |
| --- | --- |
| No iteration, explicit iterator creation, first and later next | Construction has only capture effects; iterator creation evaluates source/factory once; next evaluates guard/yield in order with no prefetch. Repeat traversal reevaluates source. |
| Empty, all rejected, alternating, all accepted | Correct order/count; one final next on full traversal; no yield for rejected or Finished values; no guard on empty. |
| Infinite source, decisive any/every and explicit break | Stops at the necessary matching element without reaching a deliberately failing later next. Existing any/every are consumers, not new source credit. |
| Nullable String/source references | Null passes through filter when predicate accepts it, and may be a direct-comprehension result; identity and duplicates survive; Finished remains distinct. |
| Closed E and R differ | Integer -> String/source class and reference -> Integer direct comprehensions execute; exact scalar boxing and Boolean/Byte/large-Integer/Float negative-zero and NaN values survive. |
| Lifetimes and composition | Return a comprehension from a function, consume twice, interleave two iterators, compose two stages, and exercise an intentionally shared source iterator. Owner field reads and immutable callback captures occur at their defined times. |
| Default, actual and retained filter | Calls through source/exact Iterable views and retained references share actual dispatch; an override does not evaluate original predicate/iterator code. Stored callable inputs retain exact signatures. |
| Failures | Distinguish source/iterator creation failure from next/guard/yield failure; preserve exception identity and no subsequent effects, plus original/user source maps. |
| Negative admission | Reject unsupported clauses/domains/captures and unselected members before javac, including unused user declarations; malformed/wrongly typed comprehensions retain frontend diagnostics. |

Inspect IR/generated operations and source maps for the original filter and its
guard/yield, not just matching output. One original filter implementation must
serve different E applications. Generated comprehension classes are compiler
artifacts, not additional original-library bodies. An M33-only program must not
select filter or introduce its synthetic producer.

## Architecture, preservation and approval

Use private compiler-generated iterable/iterator objects implementing the same
checked protocol slots and Finished/box conventions as M32. Lower admitted
comprehension structure once into typed IR with separate construction,
iterator-initialization and next regions. Reuse immutable capture machinery and
source mappings; do not pass frontend trees or names to the emitter. This avoids
bringing in legacy AbstractIterable, AbstractIterator, descriptors or helpers.
The internal representation may evolve before reusable library-mode compilation.

Located compile diagnostics return 1, empty stdout and no fresh destination.
Existing destinations remain status 2 and byte-for-byte unchanged. Corrupt/missing
trusted resources remain internal status 3 with no publication. Runtime failures
are runtime failures. Preserve user-versus-trusted path attribution.

Keep all 200 original Ceylon streams unchanged against upstream
`060c4faecbcf0f334565832354683b4bb1d31e2c`, including Iterable (71,556 bytes,
SHA-256 `444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`).
No library API/source/native adaptation, new dependency/module, network discovery
or sibling runtime/build input is proposed. Preserve the 115 native descriptors
and existing 110 unchanged/five adapted accounting, copyright and licenses.
Delivery adds **one body, zero complete files, zero selected-body files**, targeting
**46 bodies in 27 complete unchanged files plus five intact selected-body files**.
Iterable would have eight selected defaults; Binary's separate default-expression
credit and zero executable Category credit stay unchanged. Planning leaves 45/27/five.

Exclude map/flatMap/scan/reduce, first/last/index/find/max, length predicates,
nonempty/widened streams, optional numeric/Boolean or arbitrary union carriers,
reified tests, broader generics, nested-generator/condition-list comprehensions,
tuple/eager/listed/spread enumerations, comprehension call arguments, anonymous
source object expressions, mutable lexical capture and full collection/runtime ABI.
Previously supported behavior is preserved.

Approval selects this single original-filter delivery, the bounded general
comprehension capability, and the private matched producer representation.
There is no separate API/native/dependency policy change to approve. Implementation
starts only after scope approval; review acceptance and closure/commit stay separate.

Completion follows [development feedback](../docs/usage/development-feedback.md):
focused affected tests, frozen inputs, then one timed clean offline
`clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`
invocation with every test fresh and **under 600 seconds**. M33's historical
381-test result took 542.0012243 s, leaving **57.9987757 s** headroom; M34 cost is
unmeasured. Extend combined API/CLI fixtures, retain existing coverage, and record
actual command/environment/time/exit/totals/IDs in feedback history. No deadline
increase, milestone gate or coverage removal; necessary over-budget coverage
leaves completion open.
