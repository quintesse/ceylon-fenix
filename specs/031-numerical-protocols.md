# M31 — numerical protocols, source operators and native Byte

**Closed 2026-11-17 after independent round-1 approval and explicit user authorization to close and commit, including both approved execution boundaries.** M30 is closed at `3f4188d15f6c0d7f0e0567cb1ac5aac17403ee2b`. This is delivery B of the [numerical assessment](030-numerical-scope-investigation.md). The [investigation](../docs/history/milestone-31-numerical-protocols.md) distinguishes executed probes from the proposed oracles. The [implementation handoff](031-numerical-protocols-implementation-handoff.md) gives the source inventory and runnable checkpoints.

## Acceptance program

One application combines both kinds of witness. The same source class satisfies two protocols sharing Numeric, the exponent has its own Numeric operations, and the scale operator evaluates a factor before calling a method on the vector. The program typechecks on closed M30. Execution through the public CLI in both product forms is proposed acceptance.

~~~ceylon
class Factor(shared Integer n) satisfies Numeric<Factor> {
    shared actual Factor plus(Factor x) => Factor(n+x.n);
    shared actual Factor negated => Factor(-n);
    shared actual Factor times(Factor x) => Factor(n*x.n);
    shared actual Factor divided(Factor x) => Factor(n/x.n);
}
class Whole(shared Integer n)
        satisfies Integral<Whole> & Exponentiable<Whole,Factor> {
    shared actual String string => "w``n``";
    shared actual Whole plus(Whole x) => Whole(n+x.n);
    shared actual Whole negated => Whole(-n);
    shared actual Whole times(Whole x) => Whole(n*x.n);
    shared actual Whole divided(Whole x) => Whole(n/x.n);
    shared actual Boolean positive => n>0;
    shared actual Boolean negative => n<0;
    shared actual Whole fractionalPart => Whole(0);
    shared actual Whole wholePart => this;
    shared actual Whole timesInteger(Integer k) => Whole(n*k);
    shared actual Whole plusInteger(Integer k) => Whole(n+k);
    shared actual Whole powerOfInteger(Integer k) => Whole(n^k);
    shared actual Whole remainder(Whole x) => Whole(n%x.n);
    shared actual Boolean zero => n==0;
    shared actual Boolean unit => n==1;
    shared actual Whole neighbour(Integer by) => Whole(n+by);
    shared actual Integer offset(Whole x) => n-x.n;
    shared actual Whole power(Factor x) => Whole(n^x.n);
}
class Word(shared Integer n) satisfies Binary<Word> {
    shared actual Word not => Word(n.not);
    shared actual Word leftLogicalShift(Integer k) => Word(n.leftLogicalShift(k));
    shared actual Word rightLogicalShift(Integer k) => Word(n.rightLogicalShift(k));
    shared actual Word rightArithmeticShift(Integer k) => Word(n.rightArithmeticShift(k));
    shared actual Word and(Word x) => Word(n.and(x.n));
    shared actual Word or(Word x) => Word(n.or(x.n));
    shared actual Word xor(Word x) => Word(n.xor(x.n));
    shared actual Boolean get(Integer i) => n.get(i);
    shared actual Word set(Integer i, Boolean bit) {
        print(bit);
        return Word(n.set(i,bit));
    }
    shared actual Word flip(Integer i) => Word(n.flip(i));
}
class Vec(shared Float x) satisfies Scalable<Float,Vec> {
    shared actual Vec scale(Float k) { print("scale"); return Vec(k*x); }
}
Float factor() { print("factor"); return 2.0; }
Scalable<Float,Vec> vector() { print("vector"); return Vec(3.0); }
shared void run() {
    Integral<Whole> i=Whole(-7);
    print(i.modulo(Whole(3)).n); print(Whole(3).divides(Whole(12)));
    Ordinal<Whole> o=Whole(4); print(o.successor.n);
    Enumerable<Whole> e=Whole(4); print(e.predecessor.n); print(e.offsetSign(Whole(9)));
    Exponentiable<Whole,Factor> p=Whole(2); print((p^Factor(4)).n);
    Binary<Word> w=Word(3); print(w.clear(1).n); print(w.set(2).n);
    print((factor() ** vector()).x);
    variable Byte b=255.byte; print((b++).unsigned); print(b.unsigned);
    b|=128.byte; print(b.signed); print(b.rightLogicalShift(1).unsigned);
    print(b.rightArithmeticShift(1).unsigned);
    print((-1).rightLogicalShift(1)); print(Byte(255).hash);
    Integral<Integer> ii=7; print(ii.modulo(3));
    Binary<Byte> bb=b; print(bb.clear(7).unsigned);
}
~~~

Both the isolated classes and executable JAR must exit 0 on JDK 25 with only `java.base`, empty stderr, and these exact stdout lines including the final newline.

~~~text
2
true
5
3
-1
16
false
1
true
7
factor
vector
scale
6.0
255
0
-128
64
192
9223372036854775807
-1
1
0
~~~

## Original bodies and exact applications

| Original declaration | Required behavior on exact concrete source witnesses |
| --- | --- |
| `Ordinal<out T> of T` | Two formal self getters. An Ordinal-only witness implements both. Read them directly and through the view. Prefix/postfix use the actual successor/predecessor, even if their steps differ from arithmetic ±1. |
| `Enumerable<T> of T satisfies Ordinal<T>` | Execute original `successor => neighbour(1)`, `predecessor => neighbour(-1)`, and `offsetSign(x) => offset(x).sign`. `neighbour(Integer)` returns T and `offset(T)` returns Integer. Drive all three signs, including a deliberately chosen extreme returned offset. Class overrides of a getter and offsetSign must win through appropriate parent/child views. Use M30's native Integer.sign. |
| `Integral<T> of T satisfies Number<T> & Enumerable<T>` | Inherit both branches, including Number's Numeric and Comparable ancestry. Exercise formal `remainder(T)`, `zero`, `unit`, the `%` operator and both original defaults. On source `modulo`, inspect modulus.positive first. For positive modulus call the receiver's remainder once, inspect result.negative and call result.plus(modulus) only on the negative branch. Otherwise return the very remainder object. For source `divides` dispatch **`other.remainder(this of T)`** and read that result's zero. Use distinguishing receivers/identity or traces. Verify class overrides through an Integral view and the native Integer overrides separately. |
| `Exponentiable<T,E> of T satisfies Numeric<T>` | T is recursively Exponentiable<T,E> and E independently satisfies Numeric<E>. `power(E)` returns T. Support exact distinct source types, source base with concrete native numeric exponent, and the genuine native applications listed below. Check both `^` and named power, and an exact retained power reference. Same-type native power alone cannot establish substitution of the second parameter. |
| `Binary<T> of T` | All eleven members run. `not`, three shifts taking Integer, `and/or/xor(T)`, `get(Integer)` returning Boolean, `set(Integer,Boolean=true)`, `clear(Integer)` and `flip(Integer)` otherwise return T. Execute the original clear body (one virtual set with false) separately from an overriding clear. A missing positional bit obtains the original formal's literal true, including when an actual omits the default in its signature. Test concrete and exact-view calls, retained set called with one and two arguments, and a full-arity bound callback. Cover unaries `~x`, infix `x & y`, `x \| y` and named xor; `^` retains its exponentiation meaning. |
| `Scalable<in S,out V> of V` | V is recursively Scalable<S,V>, S independently satisfies Numeric<S>. The receiver/result V need not be numeric. For `s ** v`, save the factor first and the vector second, then call its actual `scale(S)` exactly once. Test a source Numeric factor (which need not satisfy Number), a native Float factor and result V through an exact view. The checker also admits an Integer factor for a Float scale in operator syntax. Use JVM widening, including `9007199254740993 ** Vec(1.0)` yielding x equal to 9007199254740992.0. Named `Vec(1.0).scale(2)` retains its frontend type error. |

**Integral failure and witness eligibility.** Source witnesses admitted for Integral must provide an executable refinement of Object.string, including the existing supported stored or computed forms. This permits the original nonpositive-modulus branch to interpolate the modulus by virtual dispatch, then throw the real `ceylon.language.AssertionError` with `modulus must be positive: w0` or `modulus must be positive: w-3` for Whole. Require one string read only on failure and no remainder or plus there. A throwing string refinement propagates its own exception before assertion construction. Reject an otherwise valid source Integral using only inherited Object.string with a located explanation at the unsatisfied execution boundary, including in unused code. This approval would bound the compiler's witness domain. The public Integral API and all original bodies remain intact. The inherited rendering path requires className, virtual hash and hexadecimal Integer.format. General source throw/try, Object rendering, formatting and metadata remain separate.

**Representable views.** Admit exact, closed, unprojected applications of the six protocols on nongeneric concrete source witnesses and all their exact inherited views. Co-satisfaction with shared ancestors must agree on substituted arguments and refinement roots. For Integer admit `Integral<Integer>`, `Enumerable<Integer>`, `Ordinal<Integer>`, `Binary<Integer>`, `Exponentiable<Integer,Integer>`, `Number<Integer>`, `Comparable<Integer>` and its four existing Numeric-family views. For Float admit `Exponentiable<Float,Float>`, `Number<Float>`, `Comparable<Float>` and its four Numeric-family views. For Byte admit `Binary<Byte>`, `Invertible<Byte>`, `Summable<Byte>`, `Enumerable<Byte>` and `Ordinal<Byte>`. Native mixed powers remain M30 operator overloads, not extra Exponentiable applications. Retain declaration-site variance and both type parameter positions; projections, widened/nonexact applications, open polymorphic callable values and unconstrained native boxing are separate. Exercise assignments, parameters/results, instance storage, immutable capture, exact callbacks (including indirect protocol-view arguments), and bound methods evaluating the receiver once. Execute original plus on Byte and a source witness in one application. Keep M30's original generic calls/retained values working. Generalized recursive generic functions or arbitrarily shaped source protocols are outside this delivery.

## Native and mutable behavior

- **Byte values.** Support `Byte(Integer)` and `Integer.byte` with the low eight bits, including negative/large inputs. Use Byte in ordinary bounded scalar positions alongside I/F, with unsigned decimal print/templates/string, signed hash, signed and unsigned getters, even/zero/unit, negated, unary plus, plus/minus, the entire Binary and Enumerable surfaces and their native refinements. Equality/inequality and direct equals for statically Byte/I/F operands use the actual type identity: equal Byte residues compare equal, Byte(1) differs from both 1 and 1.0 in both directions. Preserve checker warnings and M30's exclusion of unrelated or Object-typed arguments to numeric equals. Byte has no Numeric, Comparable or Integral witness. Handle `255.byte.successor == 0.byte`, `0.byte.predecessor == 255.byte`, `0.byte.offset(255.byte)==1`, the reverse offset 255, offsetSign of unequal bytes 1 in **both** directions and 0 on equal bytes.
- **Bits and shifts.** Source Binary operations use checked virtual slots. Native Integer has 64 addressable bits, Byte has eight. Out-of-range get is false; set/flip/clear leave bits unchanged. Test bit 63/7, -1 and 64/8, true/false and omission. Shift counts use the low six/three bits, including negative counts and width+1. For `(-1).rightLogicalShift(65)` expect 9223372036854775807, arithmetic shift -1. For 255.byte shifted right by 9 expect unsigned 127 logically and 255 arithmetically. Distinguish shifts from index bounds. Test `127.byte+1.byte` has signed -128, `0.byte-1.byte` has unsigned 255, `(-128).byte.negated.signed==-128`. Verify unary complement, named xor, and both bitwise binary operators have distinct oracles.
- **Integer ordinal edges.** Native successor and predecessor wrap, as in M30. In contrast, native neighbour and offset detect signed overflow and throw the existing `ceylon.language.OverflowException`. At MAX.neighbour(1) require `9223372036854775807 has no neighbour with offset 1`. At MIN.offset(1) require `offset from -9223372036854775808 to 1 cannot be represented as a 64 bit integer.` Also test the opposite boundary and in-range results. Native MAX.offsetSign(MIN) returns 1, MIN.offsetSign(MAX) returns -1 without subtracting or throwing. Prove scalar and widened view use each actual override.
- **State updates.** M30 limited its update operators to mutable locals. M31 explicitly extends them to M14's already writable private owner fields (unqualified or `this.member` in an admitted owner context). Support `++/--` on exact Ordinal witnesses, `+=`, `-=`, `*=`, `/=`, `%=` according to their individual Summable/Invertible/Multiplicable/Numeric/Integral bounds, and `|=`, `&=` on Binary. Compound, prefix and postfix work in statement and value positions where the checker accepts the update/result type. Preserve existing mixed I/F rules. Read and save old value before evaluating RHS, evaluate each executed operand once, dispatch on the saved value, write once after normal return. Postfix yields old, prefix/compound new. For a source Ordinal that steps by 2 from 3, postfix returns the original object at 3 while the slot holds 5, then prefix returns the stored object at 7. For a nested update of a private field from 3 (`slot += (this.slot += 2)`), require 8. Abrupt RHS/operation skips the **outer** write while preserving prior effects, including a successful inner write. Exercise alias observation on fields and a class override through an exact declared view. Public setters, index stores, mutable capture and other-receiver updates remain outside.
- **M30 compatibility.** Preserve all three approved JVM outcomes through relevant views as well as direct calls: Integer.modulo(0) throws JVM ArithmeticException; a negative modulus produces language AssertionError. Float.integer at +2^63 saturates to MAX. Powers at ±1 with negative exponents preserve parity, while 2^(-1) throws the existing language assertion. Source Integral.modulo(0) takes its original AssertionError branch.

## Failure, publication and preservation

Wrong exponent, missing formal member, incompatible scale, multiplication/order on Byte and invalid writes retain located frontend diagnostics on semantically checked inputs. Independently reject well-typed unsupported constructs, including in unused declarations: a projected view, Byte?, arbitrary Object equals input, inherited-only string on a source Integral, an out-of-domain update target, unrelated default arguments, and an unselected native member (e.g. Integer.character). The pinned language specification's bitwise table lists unary complement, AND, OR and their two compound assignments. It places infix `~` and `~=` in the Set section. The checker also accepts these two forms on Byte. Keep their located backend rejection and use the declared `.xor` method for XOR. Set overloads are outside this scope. Existing bounded literal Integer loops remain supported. First-class ranges/measure/span, collections/iteration/reducers, parsing/formatting and general native/runtime imports remain later work.

Check exit 1, empty stdout, located diagnostics before javac and absent fresh destination for invalid programs. Preserve exit 2 for existing output with unchanged bytes; missing/corrupt trusted pins or required packaged native input fail internally (3) with no publication. Runtime exceptions keep type/message/cause and Ceylon call/owner mappings. They are not compile errors. Keep real assertions for source evaluation order (including scale operand failures), dynamic dispatch, source maps and the actual chosen native slots; matching scalar results alone cannot prove origin.

Upon successful implementation and review, the target is **six new original method/getter bodies** (Enumerable 3, Integral 2, Binary 1) and **six additional complete unchanged protocol files**. Count Binary.set's original default-argument expression separately, once; Ordinal, Exponentiable and Scalable consist entirely of formals. Cumulative target **35 bodies, 23 complete unchanged files and four additional intact selected-body files**. Byte's native headers/private fallback helpers, native Integer.sign, throwable adapters and boxed dispatch add zero to this Ceylon body count. Compare all 200 original streams; inventory native method retention and every justified adaptation separately. Use one private per-application convention, ordinary self-contained classes/JARs and existing offline inputs. Approval requested for this single delivery, including exact views, bounded Integral stringification, pinned JVM ordinal behavior and the state/default boundaries above. Implementation, completion validation and independent round-1 review passed; M31 is closed within this approved contract.
