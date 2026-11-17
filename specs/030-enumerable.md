# M30 proposal — original Ordinal and Enumerable on source classes

**Superseded historical proposal, never approved.** The user chose [practical Integer/Float](030-practical-numbers.md) first. Its follow-on can reuse these ordinal examples. Baseline is closed M29, `c78084e4c6a642edb2684c0ca5114ad7b3ce92cc`. [Investigation and candidate comparison](../docs/history/milestone-30-enumerable.md) · [Implementor handoff](030-enumerable-implementation-handoff.md).

A source class provides `neighbour(Integer)` and `offset(Self)`. An ordinal view can then step forward or backward, and an enumerable view can determine the sign of its offset from another value. Execute the three defaults in the complete unchanged `Enumerable.ceylon`, using both formal getters from the complete unchanged `Ordinal.ceylon`. Execute one additional original body, the native header getter `Integer.sign`, directly on the existing JVM signed 64-bit carrier. The proposed decision covers this one scalar member as well as the two protocols.

## Acceptance example

~~~ceylon
Step tagged(String label, Integer n) { print(label); return Step(n); }
Integer observed(Integer n) { print("scalar"); return n; }
class Step(shared Integer n) satisfies Enumerable<Step> {
    shared actual Step neighbour(Integer by) {
        print("neighbour"); print(by); return Step(n+by);
    }
    shared actual Integer offset(Step other) {
        print("offset"); return n-other.n;
    }
}
Ordinal<Step> ordinal(Step x) => x;
Enumerable<Step> enumerable(Step x) => x;
shared void run() {
    value x=Step(3);
    print(ordinal(x).successor.n);
    print(enumerable(x).predecessor.n);
    print(enumerable(tagged("left",3)).offsetSign(tagged("right",8)));
    print(x.offsetSign(x));
    print(x.offsetSign(Step(1)));
    print(observed(-9223372036854775808).sign);
    print(observed(9223372036854775807).sign);
}
~~~

Both the generated classes and an executable JAR must exit 0 with empty stderr and these lines on stdout, including the final newline.

~~~text
neighbour
1
4
neighbour
-1
2
left
right
offset
-1
offset
0
offset
1
scalar
-1
scalar
1
~~~

## Required behavior

1. **Exact source witnesses.** Admit direct `Ordinal<K>` and `Enumerable<K>` satisfaction by nongeneric concrete source class `K`, exact unprojected views of either implemented protocol, and their inherited/refined slots. An Ordinal-only class supplies both getters. The covariant root has exactly two formal self getters. The invariant child has exactly that root applied to its own self, refines both getters with defaults, and declares `neighbour`, `offset` and default `offsetSign` with the original required parameter and result types. Each has one self case and one reciprocal self bound, without additional case restrictions. Exercise an ordinary renamed pair with the same checked relationships and different bodies, e.g. have its getter call `move(2)`. Declaration-site variance is part of the original contract. Wider or use-site projected applications and general F-bounds remain future work.
2. **Dispatch and evaluation.** The original getters call the actual `neighbour` once with exactly +1 or −1. `offsetSign(other)` calls the receiver's actual `offset(other)` exactly once, then reads the returned Integer's sign. It must honor the witness's value, including either signed extreme, even if it differs from a subtraction a caller could infer. Source witnesses define their own distance, overflow and exception behavior. A failing `neighbour` or `offset` propagates at its execution site with caller and original library source identities intact. A failing receiver skips the argument; a failing argument skips dispatch. A class override of a default getter (expression body) or `offsetSign` is visible through the parent/child views that expose it. Retain an exact bound method, e.g. `Integer(Step) f=enumerable(tagged("bind",3)).offsetSign;` and call twice: one receiver evaluation, two virtual calls. Verify selected reference identity for a getter override returning the receiver.
3. **One scalar getter, from its real body.** A checked qualified read on a non-null exact built-in Integer (literal, expression, local or returned offset) evaluates its receiver once. Lower the byte-pinned getter's original nested `if` expression with scalar `this` bound to that saved value. Require −1, 0, or 1 for negative, zero and positive input, including signed extrema. Its checked refined root is `Number.sign`; access on a source Number or a class with a same-named getter must still take its own existing virtual path. Emission and maps must demonstrate one real implementation per demanded original body. In particular, do not count a handwritten sign formula, `Long.signum` or an imported JVM helper as execution of this Ceylon body.
4. **Selection.** Genuine type mentions and named imports/aliases select their verified protocol. Enumerable selects Ordinal and the scalar sign body. Ordinal alone selects neither. A scalar sign read alone selects only that member in the unchanged `Integer.ceylon` file. An ordinary Integer use (including a type annotation) has no such executable dependency. Declaration annotations, Integer's other members and satisfied protocols remain outside each selection. Preserve selection of original `Number.sign` through a Number witness independently, including in a program that also uses scalar `Integer.sign`.
5. **Diagnostics and delivery.** Missing `offset` and an incompatible `offsetSign(8)` on a Step retain located frontend errors. Well-typed excluded cases, including in unused code, fail before javac with a located admission diagnostic, exit 1, empty stdout and no fresh destination. Cover an explicit projection, native `Enumerable<Integer>` or `times<Integer>`, a different unsupported Integer member, and a near-matching self interface with extra constraints. Preserve existing output refusal (exit 2, identical bytes) and missing/tampered pinned resource handling (exit 3). Launch with the staged compiler and the isolated classes/JAR using JDK 25, and verify java.base-only runtime dependencies.

## Boundaries and preservation target

`++`/`--`, native ordinal witnesses, generic scalar boxing/specialization, executable Range/span/measure, protocol iteration, Integral/remainder on source types, Exponentiable/power, general native-header selection and wider variance are separate decisions. M7's bounded literal Integer loops and existing primitive arithmetic retain their established behavior.

Expected gain upon successful implementation and review is **four original Ceylon bodies, two complete unchanged files and one additional intact selected-owner file**. Ordinal contributes two formal getters and zero bodies. Enumerable contributes three bodies. Integer contributes only the selected sign body and remains a partial file for execution accounting. The cumulative target is **30 original bodies, 19 complete unchanged files plus four additional intact selected-owner files**, with all 200 bootstrap resources unchanged. The proposed implementation uses no native Java import/adaptation, public library API change, sibling checkout input, runtime repository lookup or new dependency. General mixed Ceylon/JVM library compilation stays open.
