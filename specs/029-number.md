# M29 — complete original Number on source classes

**Closed 2026-11-17 after independent round-2 approval and explicit user authorization to close and commit.** Base: closed [M28](028-numeric-hierarchy.md), `e694acb4ef5cf8a809386a303e07774c26be21ec`. [Candidate comparison and baseline probes](../docs/history/milestone-29-number.md) · [Implementor handoff](029-number-implementation-handoff.md).

A source class supplies arithmetic and sign tests. Through `Number<Whole>` it then inherits the original `magnitude`, `sign`, and `compare` from unchanged `Number.ceylon`. The class need not implement comparison itself. This adds one complete original unit and three executed bodies: **26 bodies in 17 complete unchanged files, plus three additional intact files with selected owners**. All 200 bundled streams remain unchanged. Native Integer as an *ordinary parameter* already has a scalar carrier; this proposal does not make native Integer a *Number witness*.

## Concrete acceptance program

~~~ceylon
Boolean mark(String label, Boolean answer) { print(label); return answer; }
Whole tagged(String label, Integer n) { print(label); return Whole(n); }
Integer ipow(Integer n, Integer exponent) {
    variable Integer p=1; variable Integer i=0;
    while (i<exponent) { p=p*n; i=i+1; }
    return p;
}
class Whole(shared Integer n) satisfies Number<Whole> {
    shared actual Whole plus(Whole other) => tagged("plus", n+other.n);
    shared actual Whole negated => tagged("negated",-n);
    shared actual Whole times(Whole other) => Whole(n*other.n);
    shared actual Whole divided(Whole other) => Whole(n/other.n);
    shared actual Boolean positive => mark("positive",n>0);
    shared actual Boolean negative => mark("negative",n<0);
    shared actual Whole fractionalPart => Whole(0);
    shared actual Whole wholePart => this;
    shared actual Whole timesInteger(Integer k) => Whole(n*k);
    shared actual Whole plusInteger(Integer k) => Whole(n+k);
    shared actual Whole powerOfInteger(Integer k) => Whole(ipow(n,k));
}
Number<Whole> view(Whole x) => x;
shared void run() {
    value x=Whole(2); value y=Whole(-3);
    print(view(x).magnitude === x); print(view(y).magnitude.n);
    print(view(x).sign); print(view(y).sign); print(view(Whole(0)).sign);
    print(view(tagged("left",2)).compare(tagged("right",3))===smaller);
    print((x<=>Whole(2))===equal); print(x>y);
    print(view(x).fractionalPart.n); print(view(x).wholePart===x);
    print(view(x).timesInteger(3).n); print(view(x).plusInteger(3).n);
    print(view(x).powerOfInteger(3).n);
}
~~~

Both the generated classes and the executable JAR must exit 0 with empty stderr and this exact stdout (one line per item, including a final newline):

~~~text
negative
true
negative
negated
3
positive
1
positive
negative
-1
positive
negative
0
left
right
negated
plus
positive
negative
true
negated
plus
positive
negative
true
negated
plus
positive
true
0
true
6
5
8
~~~

## Contract for approval

- Select the whole original Number by checked declaration identity, including a genuine unused named import/alias. Its executable closure adds both direct parents, Numeric and Comparable, their already admitted ancestors, and original Comparison and its cases. Selecting only Numeric or Comparable must not select Number. Annotations (including `aliased`, `throws`, and references to native types) do not select runtime code; `plus` and `times` functions remain independent demands.
- Admit nongeneric concrete source classes that satisfy the exact self application, plus a renamed ordinary Number-shaped interface with the same two applied original parents, the same member/signature roles and its own one-case invariant self bound. Require real checked parent substitution, member refinement and bound proofs; permit ordinary renamed bodies using the admitted expressions. Recursively constrained types with additional case restrictions, open/projected applications and overlapping arbitrary inheritance gain no general permission. A valid unused declaration with an out-of-scope application still blocks publication.
- Use every original formal: Boolean `positive` / `negative`; self-result `fractionalPart` / `wholePart`; and self-result `timesInteger` / `plusInteger` / `powerOfInteger` with one Integer input. Support concrete and exact unprojected Number/ancestor views for their checked members and previously admitted arithmetic/order operations; retain exact receiver binding for existing bound-method values. Demonstrate a Number witness for an existing numeric client (e.g. `times`) and an order client (e.g. `smallest`). These obligations must work through inherited capabilities, without redundantly listing Numeric or Comparable on the class.
- Lower all three **original default bodies**, once per owner, with ordinary virtual dispatch. `magnitude` tests negative once and invokes negated only on that branch. Otherwise `this of Other` yields the identical receiver. `sign` tests positive first and negative only if needed. `compare` evaluates the supplied arguments left to right, binds the actual result of virtual subtraction **once**, and reads positive/negative *on that result*, returning the genuine larger/smaller/equal singleton. If subtraction or the selected getter throws, later tests/branches do not execute; preserve user, original and caller source identities. Exercise a subtraction override returning a distinguishable result and a compare override (e.g. return larger with a marker): `num.compare(y)`, `num<=>y` and `ord.largerThan(y)` must all see that override without running the inherited subtraction. Inherited defaults and overrides of the two getters retain the same virtual slots.
- The expression extension is bounded: a single immutable, eagerly evaluated local `let` value with a simple binding and previously admitted non-null scalar/reference or proven self value (including a scalar control); `this of T` for a receiver proven by that owner's exact single self case; fused `test then selfValue else selfValue` choosing non-null values of the same proven self type; and one-Boolean-test `if` expressions returning the genuine Comparison cases, including nested subunions of those cases. Test both laziness and identity. This does not authorize arbitrary casts, optional reference defaulting, heterogeneous reference unions, destructuring or multiple let bindings, reified type tests, or general interface variance. Retain M12/M25 conditional domains.
- Keep located frontend errors (e.g. a missing positive or passing Whole to plusInteger); reject invalid self covering and checked but unsupported native/projected witnesses before javac, including in unused code. For fresh rejection, exit 1, empty stdout and absent destination. Existing-destination refusal remains 2 with original bytes intact; missing/tampered pinned bootstrap remains 3. Retain isolated JDK-only packaging, no sibling/compiler-time discovery and no new runtime, native adaptation, library rewrite or public API change.

Integral, Enumerable, Exponentiable, remainder/power operators, native Number integration, arbitrary F-bounds, general let/union support and broader library linking remain separate decisions. A call to the source-defined method `powerOfInteger(3)` in the example does not imply support for `^`. The requested decision is whether to approve this complete source-witness Number scope and bounded expression support. Delivery, independent review and closure are later phases.
