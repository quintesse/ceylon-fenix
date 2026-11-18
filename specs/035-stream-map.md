# M35 — original lazy stream map and length bounds

**Approved 2026-11-18, including original `longerThan` and `shorterThan`.**
**Closed 2026-11-18** after independent round-2 approval and user authorization.
[Milestone closure](../docs/history/milestone-35-stream-map.md#2026-11-18-milestone-closure)
Baseline is closed M34 `db4b0c62a6be31f2e3632c65b0e02a1f1055aa9f`.
See the [investigation](../docs/history/milestone-35-stream-map.md) and
[implementation handoff](035-stream-map-implementation-handoff.md).

Execute the original `Iterable.map` on source-produced streams. Preserve its
declaration, including its second result argument, and its actual body:

~~~ceylon
Iterable<Result,Absent> map<Result>(Result collecting(Element element))
        => { for (elem in this) collecting(elem) };
~~~

The body combines two existing capabilities, a generic member and a lazy
producer. Supply their missing connection: an exact stream result whose element
is the member's own opaque type parameter. Apply the same capability to a
bounded user-defined projection method and its exact refinements. This is an
application JVM backend increment in the library-reuse roadmap's R3 stage.
Execute the original `Iterable.longerThan(Integer)` and
`Iterable.shorterThan(Integer)` blocks through ordinary stream traversal,
comparison, integer increments and early return.

## Public acceptance example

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
String label(Integer n){print(n);return n.string;}
shared void run(){
    value odds=Numbers(3).filter((Integer n)=>n%2==1);
    value mapped=odds.map<String>(label);
    print("created");
    for(s in mapped){print("label "+s);}
    print(mapped.size);
}
~~~

M34 typechecks this program. The following stdout was **observed on the M34
control** with `{for(n in odds) label(n)}` substituted for the map call. It is
the M35 acceptance oracle for the actual call, currently rejected by lowering:

~~~text
created
1
label 1
3
label 3
1
3
2
~~~

Run the public compiler, then execute both classes and the executable JAR with
only `java.base`, exit 0 and empty stderr. With the same producers, the following
independent definition and retained call must print `1\n2\n3\n`:

~~~ceylon
class Projector({Integer*} source){
    shared {T*} project<T>(T convert(Integer n))=>{for(n in source) convert(n)};
}
shared void run(){
    value target=Projector(Numbers(3));
    value project=target.project<String>;
    for(s in project((Integer i)=>i.string)){print(s);}
}
~~~

## Execution boundary

- **Original selection.** Demand-select the checked declaration identity of
  `map` through direct/retained uses or actual refinements. Its verified source,
  callback and comprehension use the original owner Element, method Result and
  owner Absent. The body is shared across multiple Element/Result applications.
  Select both length methods independently through the same checked identities.
  A user method with similar spelling/shape cannot grant trust. An M34-only
  application adds none of these three bodies or the map producer.
- **Exact applications.** The exposed input is `Iterable<E,Null>`, including
  admitted concrete source implementations. Its mapped value is exactly
  `Iterable<R,Null>`. E and R are independent. Each ranges over Boolean,
  Integer, Float, Byte, String, String? and admitted nongeneric concrete source
  classes, optionally nullable. Use M32–M34's existing closed domain. Preserve
  both type argument identities in the checked original return even when the
  private representation needs only one runtime element channel. Check source
  and result applications and exact callable signatures before erasure.
- **Source capability.** Extend M33's admitted nongeneric source classes and
  interfaces with shared methods of this additional shape: one invariant,
  nondefaulted method parameter T with its implicit bound, explicit
  `Iterable<T,Null>` result and one required non-void unary `T(E)` callback.
  Accept its functional parameter or equivalent callable value parameter and
  the existing formal/default/actual arrangements. E is a fixed closed domain
  element. The verified original uses its owner Element and Absent instead.
  Admit the method's own T as the output of an M34 one-generator comprehension
  inside this member, including a single already-admitted Boolean guard.
  Support immutable capture of the callback and existing lexical owner. T may
  be transported as an opaque value. Its eventual call-site type grants no
  operations inside the generic body.
- **Invocation and dispatch.** Accept direct explicit and frontend-inferred
  closed R, and retained `receiver.map<R>` with an explicit complete closed
  argument. An exact retained function can be stored, passed, returned and
  immutably captured. Use normal virtual dispatch through the concrete receiver
  and an exact Iterable/interface view, including alpha-renamed actuals. The
  retained reference evaluates its receiver once. A user actual executes its
  own implementation. For example, an actual returning a projection over
  `Numbers(1)` on an otherwise empty source prints its override marker and maps
  that one number, with zero calls to the receiver's own iterator.
  The checked result context applies to inline callbacks on both direct and
  retained calls. For `String?` and nullable source-reference result types, an
  expression or block callback can return null on every call.
- **Laziness.** A direct inherited call evaluates its receiver and callback
  argument once, left to right. It can return before any iterator or callback
  invocation. Each mapped iterator acquires one underlying iterator. Each
  successful pull invokes the callback exactly once, including for null input,
  and returns that result, including null. Check the genuine Finished before
  invoking the callback. Follow M34's pull behavior after exhaustion.
  Traversals retain the source's own independent/shared iterator behavior.
  The mapping callback is re-executed during each traversal. Short-circuiting
  and an infinite source require no prefetch or buffering. A receiver factory,
  callback factory, iterator, next or callback failure propagates at its own
  stage with the original exception and no subsequent effects in that call.
- **Composition.** A closed mapped stream is an ordinary exact stream. Exercise
  map/filter in both orders, a chained type change and consumption through fold
  or decisive any/every. Empty streams call no mapper. Exercise nullable
  String and source references as both inputs and outputs, duplicates and
  identity, and representative scalar boxing (Boolean, Byte, large Integer,
  Float signed zero/NaN). Preserve the distinction between null, Finished,
  logical R and its private JVM carrier.

## Length-bound acceptance

Direct and retained length methods accept one Integer and return Boolean.
Check virtual dispatch on concrete receivers and exact Iterable views. Retained
references evaluate receivers once and respect actual implementations. For an
effectful source, evaluate the receiver and bound once, left to right, before
calling the method. The inherited `longerThan(-1)` returns true and
`shorterThan(0)` returns false with no iterator acquisition. With two elements
including a null, `longerThan(0)` returns true after one next call,
`longerThan(2)` returns false after two data pulls and Finished, and
`shorterThan(2)` returns false after two data pulls. `shorterThan(3)` returns true
after two data pulls and Finished. Empty streams are decisive at Finished.
For an infinite stream, `longerThan(1)` and `shorterThan(2)` each decide after
two pulls. Receiver, bound, iterator and next failures propagate at the stage
where they occur, preserving the exception and skipping subsequent effects.

## Diagnostics and exclusions

Preserve parser/checker errors with user file, line and column, e.g. a
`String(String)` callback for an Integer stream. Semantically valid uses beyond
the admitted exact contract fail with a located unsupported diagnostic before
javac, including in unused declarations. Examples include widening a mapped
`{String*}` to `{String?*}` in a local or `let` binding, a stored callback
requiring variance, retaining an open generic member, unsupported R such as
`Integer?` or `Anything`, and passing
`xs.map<String>` to a consumer expecting a callable returning `{String?*}`.
Preserve original/user
source attribution. Compile rejection has status 1, empty stdout and no fresh
destination. An existing destination has status 2 and remains byte-for-byte
intact. Missing/corrupt pinned inputs remain internal status 3, unpublished.

Defer nonempty/widened/projected stream views, additional absent types,
optional scalars and arbitrary union carriers, reification, general generic
owners, open-source-element user comprehensions, generic-to-generic member
forwarding, arbitrary protocol-valued methods, multiple generators, mutable
lexical capture, flatMap/expand/collect/reduce, collections and native runtime
loading. Existing M33 scalar-result methods and M34 comprehensions retain their
approved scopes. No language, Ceylon library API, original source, dependency
policy or reusable library ABI change is proposed.

## Delivery and decision

Use the real checked map AST, M34's deferred regions and matched producer, and
M33's private generic/callable adapters. One application-local implementation
must serve multiple type combinations. No Java map intrinsic, stream copy,
per-call specialization, separate generator or handwritten library substitute.
Verify selection, original source maps, adapter boundaries and lazy producer IR
alongside program output. Keep the 200 original Ceylon streams and native
inventory (115 descriptors, 110 unchanged and five earlier adaptations).
Successful delivery adds three original bodies in an already selected file,
bringing the totals to **49 bodies, 27 complete unchanged files and five
intact selected-body files**. Iterable has eleven selected defaults under this
contract, and the closed M34 baseline is 46/27/five.

Approval selects the bounded generic stream-result capability, including
source-defined projections and private erased representation, and the two
original length bounds. After focused feedback, use one timed clean offline
completion as specified in the handoff. M34's 384 fresh tests took 477.57949 s.
M35 must complete in under 600 s.
