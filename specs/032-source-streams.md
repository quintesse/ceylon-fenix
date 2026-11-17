# M32 — original stream algorithms on source iterators

**Closed 2026-11-17 after independent round-2 APPROVED and explicit user closure/commit authorization.** Baseline: closed M31 `dab472b`. The accepted contract below is unchanged; [closure evidence](../docs/history/milestone-32-source-streams.md#2026-11-17-milestone-closure) records matching inputs and validation.

Run real source-produced streams through the original `Iterator` protocol, original top-level `any`, `every`, `count`, and six selected original `Iterable` defaults. This is the first general protocol traversal boundary, following M27's private listed-callback traversal. It is not complete `Iterable`, collections or language-runtime closure.

## Acceptance program

This exact program typechecks on M31 but does not compile there. Its stdout below was the proposed oracle; M32 now matches it through the maintained API and isolated classes/JAR tests. See the [review handoff](032-source-streams-review-handoff.md) and dated evidence.

~~~ceylon
class BitIterator(Integer length) satisfies Iterator<Boolean> {
    variable Integer index=0;
    shared actual Boolean|Finished next() {
        if (index>=length) { return finished; }
        value result=index%2==0;
        index++;
        return result;
    }
}
class Bits(Integer length) satisfies {Boolean*} {
    shared actual Iterator<Boolean> iterator() => BitIterator(length);
}
class TextIterator() satisfies Iterator<String?> {
    variable Integer index=0;
    shared actual String?|Finished next() {
        index++;
        if (index==1) { return null; }
        if (index==2) { return "tail"; }
        return finished;
    }
}
class Texts() satisfies {String?*} {
    shared actual Iterator<String?> iterator() => TextIterator();
}
shared void run() {
    value bits=Bits(4);
    print(any(bits)); print(every(bits)); print(count(bits));
    print(any(Bits(0))); print(every(Bits(0))); print(count(Bits(0)));
    print(bits.empty); print(Bits(0).empty); print(bits.size);
    print(bits.count((Boolean b)=>b));
    print(bits.any((Boolean b)=>!b)); print(bits.every((Boolean b)=>b));
    bits.each((Boolean b) { print(b); });
    for (text in Texts()) {
        if (exists text) { print(text); } else { print("null item"); }
    }
    print(Texts().size);
    value cursor=BitIterator(2);
    while (!is Finished item=cursor.next()) { print(item); }
    print(cursor.next() is Finished);
}
~~~

The public compiler must produce both isolated class directories and an executable JAR. Each runs on JDK 25 under `--limit-modules java.base`, exit 0, empty stderr and exactly:

~~~text
true
false
2
false
true
0
false
true
4
2
true
false
true
false
true
false
null item
tail
2
true
false
true
~~~

## Executable contract

| Original owner | Required execution |
| --- | --- |
| Complete `Iterator<out Element>` | The unchanged formal `Element\|Finished next()`; normal source actual dispatch through the exact view. This formal adds zero original bodies. |
| Complete `any.ceylon`, `every.ceylon`, `count.ceylon` | Lower each complete original block. Boolean streams use actual `iterator()` and `next()` slots. Empty results are false, true and 0; short-circuiting stops at the decisive element. |
| Selected `Iterable.empty` | Execute `iterator().next() is Finished`: exactly one iterator acquisition and one next call, including on a null first element. |
| Selected `Iterable.size` | Execute its original `count((e)=>true)` callback and virtual count dispatch. A class count override must affect size. |
| Selected `Iterable.each`, `count`, `any`, `every` | Execute the original loops and callback calls, with their exact order, early return and empty behavior. Class refinements win through exact Iterable views, including retained bound methods. |

The selected `Iterable` owner includes the real formal iterator slot, both original covariant parameters/defaults and its checked `Category<Object>` relationship. Keep the complete source and checked public model. Only the listed six defaults and demanded actual implementations are executable. `Category` is a semantic parent dependency, with zero new executable body credit. Do not synthesize implementations for `contains`, any other omitted default or Category member. Calling or retaining an unselected member is a located unsupported-execution diagnostic, even inside an unused user declaration. Private generated interfaces may omit unselected slots/parent identities; they must not claim to be a complete reusable Java representation of Iterable/Category. Library linking and Category-as-value execution remain outside this delivery.

**Element and producer domain.** Admit exact, closed, unprojected `Iterator<E>` and `Iterable<E,Null>` (`{E*}`) applications. E is Boolean, Integer, Float, Byte, String, String?, or an already admitted nongeneric concrete source-class reference, optionally nullable. No arbitrary unions, optional Boolean/numeric elements, `Anything`/`Object` element erasure, Finished-overlapping elements, nonempty `Absent=Nothing`, projected/widened applications or new generic source producer classes. Preserve declaration-site variance in the checked model; this delivery does not implement wider conversions. A named nongeneric source class may implement one of these exact protocols with existing private mutable state, constructor parameters and admitted methods. Iterator factories may return a fresh iterator or a shared one; preserve what the source actually returns. Anonymous object expressions, iterable/sequence literals and comprehensions are not required. Source classes that satisfy both exact protocols are allowed when the checked arguments agree.

Admit protocol/next-result values in parameters, returns, local variables, existing instance storage and immutable capture; exact bound `iterator`/`next` references and callbacks carry their full logical signatures. Invoke `each` through a required void callback. Method parameters of the selected originals use their original inferred syntax; source callbacks may use explicitly typed parameters as in the program. Do not broaden arbitrary generic Boolean operations to implement transport. Boolean's private boxed carrier at a stream/callback boundary is a compiler representation, not an import or reimplementation of the complete native Boolean class. Reuse M30/M31's matched Integer/Float/Byte boxes and existing String/reference transport.

**Results and narrowing.** Preserve three distinguishable outcomes: a non-null element, a null element, and the existing genuine Finished singleton. `null` is never the exhaustion marker. Introduce a checked logical result representation for `E|Finished` and `E?|Finished`, with the actual payload shape retained independently of private Java erasure. No synthetic substitute Finished instance or per-call end token. For this domain support `is Finished`/`!is Finished` tests, single-condition positive/negative `if` and `while` narrowing, including binding form `!is Finished item=cursor.next()` and a previously bound immutable result. A tested expression is evaluated once; a successful non-Finished branch has precisely E, including nullability. Optional reference elements support positive `exists` narrowing and ordinary null/nonnull returns/storage, analogous to existing String? behavior. Other type tests, union shapes and generalized condition lists remain separate.

**Traversal.** For each `for (element in expression)`, evaluate expression once, acquire its iterator once, and then call next once per attempted element, including exactly one terminating call on normal exhaustion. Test Finished before any payload cast/unbox. Preserve original element order, repeated equal values and reference identity. No eager collection, null filtering, prefetch or hardcoded finite limit. Reuse exact loop targets for nested break/continue and return. Loop-else executes on normal exhaustion, including the empty case, and not after that loop's break/return/exception. A callback/iterator failure propagates before any further next call. Existing bounded literal Integer loops and listed comparator callbacks keep their established behavior.

The source producer owns the Iterator contract that exhaustion remains permanent; the compiler does not add a hidden exhaustion latch to user-defined next methods. Tests use conforming producers and call next repeatedly after termination. Iterator itself may be infinite; decisive any/every and explicit break must terminate without reading a forbidden next element.

## Behavioral oracles beyond the combined program

Use compatible cases in the existing behavior families, not a milestone matrix.

| Witness | Observable result |
| --- | --- |
| Traced Boolean stream false, true, then a next implementation that fails | `any` returns true after two next calls; never reaches the failing third call. `every` stops at the first false. Test both original top-level and default methods. |
| Traced iterator factory, source expression and callback | Ordered trace is source, iterator, next, callback, next, callback, next/end. Empty streams have no callback. Return/break/throw stop the trace at the actual transfer. |
| Null then non-null String/source reference then Finished | Loop visits two elements, count/size include null, empty is false, callback receives null intact. Non-null reference identity survives next, narrowing, storage and immutable capture. |
| Integer/Float/Byte/Boolean boundary | Preserve long beyond 2^53, Float negative-zero/NaN behavior, Byte 255, both Boolean values, and exact callback argument/result types. No Java numeric coercion or false-as-end sentinel. |
| Selected defaults vs overrides | Override iterator/empty/count/any/every/each in small source witnesses; exact-view calls use each actual slot. An override count returning 41 makes inherited size return 41, proving its virtual body executes. |
| Retained and nested use | A side-effecting receiver factory is evaluated once when a bound next or method reference is captured. Two iterators from one source remain independent when the factory makes fresh state. Nested loops and closures captured per iteration retain the correct element and loop target. |
| Exhaustion, continue and loop-else | Empty loop runs else once; a continued last element still reaches else; break suppresses only its own loop's else. Return exits the function. A terminating next is not called again by the loop. |
| Failures at source evaluation, iterator, next and callback | Preserve exception type/message/cause and Ceylon owner/call mappings; no subsequent callback/next/else after failure. Use already executable numeric/explicit-Java failure mechanisms; general source throw/try is not part of the milestone. |

Source maps and generated call inspection must establish execution of all nine original bodies and original dispatch, separately from matching output. Check the default size lambda's original location and no duplicate body per concrete application. A small renamed user-defined one-method iterator-shaped interface/result union can validate that union representation is type-driven, but it does not acquire Iterable syntax semantics merely by member spelling.

## Diagnostics, preservation and decisions

Missing/wrong next or iterator refinements, wrong element returns and wrong callback arguments retain located frontend errors. Well-typed unsupported element/view/union/member forms are rejected before javac, including unused user code: e.g. `Iterator<Anything>`, `Iterator<Finished>`, `Iterator<Integer?>`, `{Integer+}`, `stream.sequence()`, `stream.contains(1)` and first-class ranges. Existing source-module and explicit dependency rules are unchanged. Compile failures return 1, empty stdout and no fresh destination. Existing output remains exit 2 with unchanged bytes; missing/corrupt trusted input is internal failure 3 with no publication. Runtime exceptions are runtime failures, not compile diagnostics.

Keep all 200 original `.ceylon` streams byte-for-byte against upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`, including unselected Iterable/Category declarations. Verify new whole-stream pins and actual checked declaration identities. Preserve licenses/provenance; no library API changes, placeholders, legacy runtime wrappers, CMR/JBoss/reified metadata infrastructure or sibling build inputs. Preserve the existing 115 native descriptors and account separately for any necessary compiler-owned carrier code. No new native-source import is anticipated.

Successful execution would add **nine original bodies**, **four complete unchanged files** (Iterator and the three top-level algorithms) and **one selected-body file** (Iterable). Target cumulative accounting: **44 bodies in 27 complete unchanged files plus five additional intact selected-body files**, retaining Binary's separate default-expression credit. Do not claim full Iterable or Category closure. Planning itself leaves the accepted 35/23/four baseline unchanged.

The user approved this single delivery on 2026-11-17, including selective executable Iterable slots, the exact source-producer/element domain, nullable elements distinct from Finished, and a private matched protocol/result/Boolean representation. Full Iterable, lists/arrays/tuples/Entry, ranges, reducers, lazy transformers, nonempty streams, general variance/reification, native String/Character APIs, numeric parsing/formatting and reusable library ABI remain future work. Implementation and clean completion are verified in the linked evidence. Independent round 2 approved the corrected candidate with no remaining findings. The user explicitly authorized closure and commit on 2026-11-17; M32 is closed within this bounded contract.
