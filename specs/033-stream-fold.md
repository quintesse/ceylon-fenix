# M33 proposal — original stream fold and exact generic members

**Closed 2026-11-17** after independent round-1 APPROVED and explicit user “close and commit” authorization. See [closure](../docs/history/milestone-33-stream-fold.md#2026-11-17-milestone-closure).

**Approved 2026-11-17** by the user: “Approve proposed M33”. Baseline: closed M32
`c1a2031`. Final validation passed 381 fresh tests in 542.0012243 s; independent round 1 approved and user-authorized closure is complete.
See the [investigation](../docs/history/milestone-33-stream-fold.md) and
[implementor handoff](033-stream-fold-implementation-handoff.md).

Execute the unchanged original `Iterable.fold` on M32's source-produced streams.
Supply its missing compiler capability: one opaque method type parameter with
exact substitution through a binary callback, virtual refinements and fully
closed retained member references. This allows numeric, text and source-object
accumulation with a result type independent of the stream element type.

## Acceptance example

The following source **typechecks on M32 but is rejected by its backend**.
The investigation proposed this oracle; M33 now executes it as recorded in the history.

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
    value numbers=Numbers(3);
    print(numbers.fold<Integer>(0,(Integer total,Integer n)=>total+n));
    print(numbers.fold<String>("seed",(String total,Integer n)=>total+n.string));
    value retained=numbers.fold<Integer>;
    print(retained(10,(Integer total,Integer n)=>total+n));
    print(Numbers(0).fold<Integer>(17,(Integer total,Integer n)=>total+n));
    value nullable=numbers.fold<String?>(null,(String? previous,Integer n)=>n.string);
    if (exists nullable) { print(nullable); }
}
~~~

~~~text
6
seed123
16
17
3
~~~

## Bounded execution contract

**Original body.** Add only `fold` to the selected executable Iterable defaults.
Its original `Result fold<Result>(Result initial, Result accumulating(Result
partial, Element element))` declaration, variable accumulator, ordered for loop,
callback call and return must execute. Preserve the checked whole Iterable file
and public API. Do not replace its body with a Java reduction or a compiler
intrinsic. Keep the six M32 defaults and three top-level algorithms working.
Unselected members, including `reduce`, remain unsupported at executable uses.

**Exact domain.** Retain M32's `Iterable<E,Null>` source producer and element
domain unchanged: Boolean, Integer, Float, Byte, String, String?, and admitted
nongeneric concrete source-class references, optionally nullable. The closed
method result argument R may independently be any type in that same domain.
For example Integer elements may accumulate String, nullable reference elements
may accumulate Integer, and a Byte accumulator remains Byte. No Nothing, null-only,
Boolean singleton, optional numeric/Boolean, arbitrary union, Object/Anything,
Finished, callable, protocol-view or generic-class application is added as an R
actual. Existing supported uses outside this new method domain remain intact.
This does not broaden generic class arguments or every existing generic function.

**Generic members.** Support the required construct by checked type structure,
not by a `fold` spelling test. In addition to the verified original owner, admit
shared methods on already admitted nongeneric source classes/interfaces with one
invariant, nondefaulted method type parameter T and its implicit Anything bound;
one required parameter list; an explicit T result; and required value/callback
parameters. Value positions contain T or a fixed closed type from the domain
above. Required non-generic callbacks have one or two required value parameters
and a T or fixed-domain result; their positions contain T or those fixed types.
The binary `T(T,E)` callback is mandatory. No new generic owner hierarchy is
introduced; the original exact Iterable owner is the existing M32 exception.

Within such a member, T is opaque. Admit transport, return, mutable local
accumulation and invocation of the checked callbacks using existing control
flow; do not infer arithmetic, equality, rendering or type tests from a concrete
call site's T. Existing constructor/member/value capabilities outside these
methods keep their existing contracts. Open generic-member closure escape,
generic-to-generic member forwarding, additional type parameters, explicit
bounds/variance, generic callbacks, curried/defaulted/sequenced member lists,
generic local methods and new generic-owner capture are not required.

Direct calls accept explicit or frontend-inferred closed R. A retained member
reference requires explicit complete closed arguments, such as
`producer.fold<Integer>` or `accumulator.combine<String>`. It is an ordinary
closed callable thereafter, including parameter/return/local transport and
immutable capture supported by existing callable rules. Its receiver evaluates
once at reference creation; invocation uses the same virtual slot as a direct
call. Do not introduce open/polymorphic values or callable variance conversions.
Retain exact recursive logical signatures independently of erased Java carriers.

**Refinement and dispatch.** Support a source actual refinement of fold, and an
ordinary renamed generic interface default/actual pair. Distinct method type
parameter declaration identities must be matched by checked position under
refinement, not source name or Java erasure. A default declaring Result and an
actual declaring Answer are compatible when their substituted contracts agree.
Calling through an exact Iterable/interface view or a retained closed member
uses the actual implementation. An override returning its initial argument must
not acquire an iterator or invoke the callback. Omitted selected members continue
to use real inherited originals; Category and other defaults get no fake slots.

**Evaluation.** Preserve source receiver, initial argument and callback-expression
order and single evaluation under ordinary Ceylon invocation rules. On entry to
the original fold, acquire one iterator, call next once per attempted element,
and call accumulating once per non-Finished element in order. Normal termination
has exactly one final next; empty streams return the identical initial value
and never invoke accumulating. Null elements and null accumulators are data,
distinct from Finished. The accumulator may change between null and non-null.
No eager buffering, parallel reduction, reassociation, prefetch or finite cap.
An iterator or callback exception propagates unchanged before any further next.
An infinite stream's full fold need not terminate.

## Behavioral acceptance beyond the example

Combine compatible witnesses in existing stream/callable families. Assert traces
and exact results rather than making each cell a fresh compiler invocation.

| Witness | Required observation |
| --- | --- |
| Empty, one-element and three-element streams | Initial identity preserved on empty; callback counts 0/1/3; left-associated order distinguished with subtraction or a text trace; next counts 1/2/4 |
| Different E and R | Integer -> String, nullable String/source reference -> Integer, source reference -> another concrete source class; exact callback positions survive substitution |
| Nullable result | String? and source-reference? initial/result switch null -> value -> null and remain null on empty; source identity retained; null elements still invoke callback |
| Scalar carriers | Integer beyond 2^53 and wrapping; Float negative zero/NaN under callback arithmetic; Byte 255 and Boolean false survive accumulator/callback boundaries without coercion or sentinel confusion |
| Default and actual override | Original fold body/map exists once; renamed type parameter actual returning initial bypasses iterator/callback through both view and retained method |
| Retained reference | Side-effecting receiver evaluated once; reuse with two closed result types in one application creates correct adapters without duplicating the original implementation; independent calls retain no accumulator state |
| Ordinary generic source member | A renamed default `combine<T>(T initial,Integer next,T accumulating(T partial,Integer element))` and alpha-renamed actual execute with Integer and String; unrelated user names cannot acquire trusted source privileges |
| Effects and failures | Receiver/initial/callback creation trace followed by iterator/next/callback trace; original exception type/message/cause and source mapping maintained, with no extra next after abrupt completion |
| Rejections | Wrong callback types/actual refinements retain frontend diagnostics; well-typed unsupported result shapes, open references, unsupported generic members and unselected Iterable uses reject before javac, including unused user declarations |

Assert source-map coverage for the original fold declaration and its actual loop
and callback, and inspect IR/generated calls to establish original-body execution.
One emitted original implementation per declaration must serve all admitted E/R
applications; private typed adapters may differ. No new collection protocol or
complete runtime claim follows from executing this body.

## Architecture, failures and preservation

Extend the current checked-capability selection, logical type variables and
private erased method/callback machinery. Keep declaration identities for owner E
and method R separate. Perform closed argument agreement before boxing/casts;
reuse M32's Boolean transport and M30/M31's matched numeric boxes. A private
erased method slot with typed callable adapters avoids per-R body specialization.
No public ABI, reified runtime descriptors or legacy helper ecosystem is selected.
Demand-select the new fold capability so a program using only M32 operations
does not gain a needless original fold body or new native dependencies.

Located source/type diagnostics precede Java emission. Compile failure returns
1 with empty stdout and no fresh destination; preexisting output remains status
2 with bytes unchanged; missing/corrupt trusted resources remain internal status
3 with no publication. Runtime exceptions remain runtime failures. Preserve the
existing path attribution distinction between user text and trusted resources.

No library API/source adaptation, native-source import, new module, dependency,
network lookup or sibling runtime input is proposed. Keep all 200 original streams
byte-for-byte against upstream `060c4faecbcf0f334565832354683b4bb1d31e2c`, including
the unchanged Iterable stream (71,556 bytes; SHA-256
`444e7b8709c1beec9d67261e9a1c4f4ecca3d173965e0abb0130384153e0afbd`).
Retain licenses, attribution and the 115 native descriptors with their existing
adaptation accounting. The whole-stream pin already covers fold; verify its exact
checked member, generic parameter and callback identities before selecting it.

Successful delivery adds **one original body and zero complete files**. The target
is **45 bodies in 27 complete unchanged files plus five intact selected-body
files**. Iterable increases from six to seven selected defaults; Iterator still
adds zero bodies and Category has no executable body credit. Planning leaves the
closed M32 baseline **44/27/five** unchanged; Binary's separate default-expression
credit is unchanged. Full Iterable/Category/runtime closure is not claimed.

## Exclusions and approval

Do not add longerThan/shorterThan merely to increase body count: they need no
generic-member capability and can be a separate low-risk follow-up. Also exclude
reduce, first/last/getFromFirst/find/max, sum/product/min, lazy map/filter and
comprehensions, nonempty/widened streams, collections/ranges, general unions,
optional numeric carriers, reification, native text/parse/format, reusable library
ABI and new external inputs. Existing supported behavior is preserved.

Approval selects this single fold delivery, the bounded ordinary generic
member/refinement and retained-value capability, and the private erased matched
representation over the stated R domain. It would not authorize library changes,
full generic methods, later reducers or closure/commit. Implementation is authorized by the recorded user approval above; closure and
commit remain separate.

Completion must follow [development feedback](../docs/usage/development-feedback.md):
focused affected tests during edits, then freeze inputs and run exactly one timed
`clean check :cli:prepareCompiler --offline --no-build-cache --console=plain`
invocation, all tests fresh, **under 600 seconds**. M32's 377-test 543.3663655 s
result leaves only **56.6336345 s** historical headroom; M33's cost is unmeasured.
Extend combined JVM/CLI fixtures and existing provenance cases. Do not drop
coverage, raise deadlines or add milestone gates to meet budget. An over-budget
necessary suite leaves completion open. Record timing, IDs/totals, environment,
coverage changes and candidate manifests in history before independent review.
