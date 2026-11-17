# M28 proposal — complete original Numeric hierarchy

**Revised 2026-11-17 following the user's preference for complete Numeric. Approved by the user; implemented, validated and independently approved in round 2 and closed on 2026-11-17 after explicit user closure/commit authorization.** Execute the four original interface units, including the inherited implementation of subtraction, for concrete source-defined numeric types. Include original top-level `plus` and `times` as two clients that exercise the hierarchy from a bounded generic function. [Investigation](../docs/history/milestone-28-source-addition.md#2026-11-17-expanded-numeric-investigation) · [Implementor handoff](028-numeric-hierarchy-implementation-handoff.md).

## Observable result

~~~ceylon
import ceylon.language { add=plus, multiply=times }
class Whole(shared Integer n) satisfies Numeric<Whole> {
    shared actual Whole plus(Whole other) {
        print("add"); return Whole(n + other.n);
    }
    shared actual Whole negated => taggedWhole("neg", -n);
    shared actual Whole times(Whole other) {
        print("mul"); return Whole(n * other.n);
    }
    shared actual Whole divided(Whole other) {
        print("div"); return Whole(n / other.n);
    }
}
Whole taggedWhole(String label, Integer n) { print(label); return Whole(n); }
Numeric<Whole> numeric(Whole x) => x;
Invertible<Whole> invertible(Whole x) => x;
Summable<Whole> summable(Whole x) => x;
Multiplicable<Whole> multiplicable(Whole x) => x;
shared void run() {
    value x = Whole(12);
    value y = Whole(3);
    print((numeric(taggedWhole("left",12)) - taggedWhole("right",3)).n);
    print(invertible(x).minus(y).n);
    print((summable(x) + y).n);
    print((multiplicable(x) * y).n);
    print((numeric(x) / y).n);
    print((-invertible(y)).n);
    value positive = +invertible(x);
    print(positive === x);
    value product = multiply<Whole>;
    print(product(x,y).n);
    print(add(x,y).n);
}
~~~

Require the following exact stdout including the final newline, exit 0 and empty stderr from both class-directory and executable-JAR launches.

~~~text
left
right
neg
add
9
neg
add
9
add
15
mul
36
div
4
neg
-3
true
mul
36
add
15
~~~

## Interface and operator contract

Each original `P<Other> of Other` declares one invariant parameter with the single recursive bound `Other satisfies P<Other>`. Each parent receives exactly that same parameter. Numeric's two parent branches are disjoint.

| Original unit | Parents | Direct members and observable behavior |
| --- | --- | --- |
| Summable | None | Formal `Other plus(Other)`. Binary `x+y` invokes the receiver's implementation. |
| Invertible | Summable | Formal `Other negated` getter, used by unary `-x`. Default `Other minus(Other other) => this + -other`, used by binary subtraction. Unary `+x` evaluates the operand once and returns the same self instance without calling the getter. |
| Multiplicable | None | Formal `Other times(Other)`. Binary multiplication dispatches to this method. |
| Numeric | Invertible and Multiplicable | Formal `Other divided(Other)`. Binary division dispatches to this method. The concrete implementation determines zero-divisor behavior. |

- Accept nongeneric concrete source classes directly satisfying an exact protocol application to themselves. Numeric satisfaction establishes the substituted capabilities of **all three ancestors**. Keep direct implementations of the individual protocols available. Support concrete receivers and exact, unprojected views of the relevant original protocol or a descendant. Binary operands have exactly the checked self argument on the right. Recover the checked self result for member/operator use, including a concrete getter such as `.n`. Exercise ordinary method/getter syntax for all five declarations as well as the operators. Preserve exact closed bound-method values and once-only receiver capture.
- Use the original Invertible default body when the concrete class inherits it. Its negative operation invokes the **right operand's** getter and its sum invokes the **left receiver's** plus. Preserve left-to-right, once-only operand evaluation and exception propagation. A throwing left operand skips the right and all members. A throwing right operand skips dispatch. A throwing negated getter skips plus. The default operation maps to original Invertible line 43, distinct from the user method and caller. A class with an actual `minus` overriding the default must dispatch to that override via both method and operator on a Numeric/Invertible view. Verify a second class returning the right instance by identity and printing only its override marker.
- Admit analogous renamed user interfaces and the same unprojected, disjoint self-type inheritance shapes, with required self-input/self-result formal methods, an immutable formal self-result getter and a default self-result method with an ordinarily admitted body. Keep the shape bounded to the four roles in the table. A renamed hierarchy can use ordinary named calls in its default. The checked original protocol identities determine operator meaning.
- Keep the previously proposed `plus<T>(T,T) given T satisfies Summable<T>` client and add `times<T>(T,T) given T satisfies Numeric<T>`. The original expression bodies must execute once per call, with one emitted implementation per owner shared across eligible type applications. The same ordinary function shapes, including renamed user functions, use checked self-type bounds to admit their respective operations. Explicit/inferred direct calls and explicit fully closed first-class references require an exact eligible concrete witness. Test a source class implementing only Summable as a valid plus witness. A class implementing only Multiplicable supports its `*` operator; it cannot satisfy the stronger bound of top-level times.
- Select units by checked owner identity, including a genuine unused named import or alias. The executable edges are `plus → Summable`, `times → Numeric`, `Numeric → Invertible, Multiplicable` and `Invertible → Summable`. A demand for an individual parent selects its actual closure. Interface satisfaction or arithmetic alone must not select same-named top-level functions. Pin each complete parser input even when unused. Keep documentation metadata inert and user/original source-map identities distinct, including colliding display names.

## Diagnostics and scope

Keep the located frontend errors for a missing `divided` implementation, mixed self operands, a foreign self case, a same-named method on a class lacking the corresponding protocol, and a multiplication-only class passed to the Numeric-bounded function. Reject checked but unsupported native actuals such as `times<Integer>` and `plus<String>`, open function references, projected protocol views and parameterized source-class witnesses before Java emission, including in unused declarations. Fresh rejection exits 1 with empty stdout and absent destination. Retain existing-destination refusal (2, prior bytes intact) and missing/corrupt bootstrap status (3).

Existing primitive Integer operators and String concatenation retain their own lowering. Native Integer/Float/String protocol integration would require a representation and runtime decision. Additional children such as Number, Integral and Exponentiable, comparison, remainder, power, compound assignments on new types, sums/products over streams, overlapping diamonds, arbitrary F-bounds and general library linking are outside this proposal. Original Numeric itself has no remainder, power, total-order or stream member.

**Approved scope** for the four complete original interface units, two distinct original client functions, six operators (four binary and two unary) on the bounded source domain, and the private dispatch representation described in the handoff. Relative to closed M27, this adds six complete unchanged files and three original implementation bodies: Invertible.minus and the two top-level functions. Cumulative target: **23 bodies in 16 complete unchanged files plus three intact selected-owner files**, with all 200 bundled streams preserved and zero native or library API adaptations. The hierarchy alone would contribute four units and one body.
