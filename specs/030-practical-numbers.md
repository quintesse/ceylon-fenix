# M30 — practical JVM Integer and Float

**Closed 2026-11-17 after independent round-2 approval and explicit user authorization to close and commit, including all three pinned JVM compatibility choices.** Base `c78084e4c6a642edb2684c0ca5114ad7b3ce92cc` (closed M29). A program should be able to calculate with both built-ins, pass them through the unchanged original generic `plus` and `times`, and run from ordinary classes or a standalone JAR. [Feasibility assessment](030-numerical-scope-investigation.md) · [Implementation handoff and native inventory](030-practical-numbers-implementation-handoff.md) · [Planning evidence](../docs/history/milestone-30-practical-numbers.md)

## Acceptance program

~~~ceylon
import ceylon.language { add=plus, multiply=times }
Float accumulate(Float x, Integer steps) {
    variable Float total=x;
    variable Integer remaining=steps;
    while (remaining>0) { total+=0.5; remaining--; }
    return total;
}
Float applyTwice(Float(Float,Float) op, Float start) => op(op(start,2.0),2.0);
shared void run() {
    print(accumulate(1.5,3));
    print(add<Integer>(40,2));
    value product=multiply<Float>;
    print(applyTwice(product,1.5));
    print(multiply<Integer>(6,7));
    print(add(1.25,0.75));
    variable Integer i=4;
    print(i++); print(++i); print(i-=2);
    print((-7).modulo(3)); print((-7)%3);
    print(2^10); print(2.0^(-3)); print(4^0.5);
    print(1+0.25); print(2.5*3);
    print(3==3.0 && 3.hash==3.0.hash);
    print(9007199254740992==9007199254740992.0);
    print((3.0<=>4.0)===smaller);
    value nan=0.0/0.0;
    print(nan.undefined && !nan.finite && !(nan==nan) && !(nan<0.0));
    print(infinity.infinite && !infinity.finite);
    print((-0.0).strictlyNegative && (-0.0)==0.0);
    print((-1.5).integer); print(4.float+0.25);
    print((-5.5).string);
}
~~~

Both isolated class-directory and executable-JAR launches must exit 0, with empty stderr and these exact lines on stdout, including the final newline.

~~~text
3.0
42
6.0
42
2.0
4
6
4
2
-1
1024
0.125
2.0
1.25
7.5
true
false
true
true
true
true
-1
4.25
-5.5
~~~

## Type, operator and member matrix

I means an exact non-null language Integer, F an exact non-null language Float. These are declarations from the checked bootstrap, not Java type or member name matches. Existing source-witness behavior remains part of the integrated suite.

| Surface | Required domain and behavior |
| --- | --- |
| Scalar positions | Signed 64-bit `long` and IEEE binary64 `double`. Use either in ordinary nongeneric parameters/results, locals, existing source-class constructor parameters/fields/getters/methods, `if`/`then…else` choices with identical non-null numeric result type, typed callbacks, captured immutable values, printing and string templates. One evaluation of each executed expression. Use the JVM numeric `string` representation, including `-0.0`, `Infinity`, `-Infinity` and `NaN`. |
| Literals | Preserve all existing I forms. Admit checked decimal F literals, fraction/exponent, grouped digits and valid magnitude suffixes after original literal normalization; round to nearest binary64, then apply unary sign (including negative zero). Overflow of a literal to infinity is a located source diagnostic. A nonzero literal rounding to zero compiles successfully with a located underflow warning on compiler stderr and the usual success status/stdout. Arithmetic overflow to infinity is legal. |
| Operators | Unary `+ -` on I/F. Binary `+ - * / ^` on II, FF, IF and FI; II returns I, all other pairs F. Use the native overload for the operand pair, including mixed power. Mixed arithmetic uses nearest conversion as needed, independent of explicit checked `.float`. `%` on II only. `== !=` on all four pairs. `< <= > >= <=>` on II and FF only, yielding Boolean or the genuine original Comparison singleton. The checker rejects mixed ordering and mixed explicit `plus`/`times` method calls. Existing String concatenation and source-defined operators retain their own paths. |
| Writable targets | Mutable numeric **local variables**. `+= -= *= /=` on I with I or F with I/F; `%=` on I with I. Prefix and postfix `++ --` on I only, wrapping at the extremes like native successor/predecessor. Support statement and value positions. Read the old value before the RHS, evaluate the RHS once, compute then store once. Prefix/compound yield the stored value; postfix yields the old value. Test nested `i+=(i+=2)` starting from 3 (8), and a throwing RHS skipping the outer write. Existing assignment support on other targets is unchanged. Field/property/index updates with these new operators are outside scope. |
| Members on both types | Read `negated, magnitude, sign, positive, negative, wholePart, fractionalPart, hash, string`. Invoke `plus, minus, times, divided, power, compare, largerThan, smallerThan, notLargerThan, notSmallerThan` with the same exact numeric type. Invoke `plusInteger, timesInteger, powerOfInteger` with I. `equals(Object)` is executable for static numeric receiver and argument, II/IF/FI/FF. Keep the original declaration intact; a checked call with unrelated or unspecialized Object argument gets a located backend rejection. Named arithmetic uses its declared signature. |
| I-specific | Read `zero, unit, even, float, nearestFloat, predecessor, successor`. Invoke `remainder, modulo, divides` with I. `x.divides(y)` means `y % x == 0`. `neighbour, offset, offsetSign`, bits/shifts, `character`, `byte`, constructors, static members (including `sum/product/min/max/smallest/largest/parse/format`) are deferred. |
| F-specific | Read `integer, undefined, infinite, finite, strictlyPositive, strictlyNegative` and the genuine top-level value `infinity` (including a named import/alias). Execute the actual three non-native Boolean getter bodies in Float.ceylon. Constructors and all static members, including extrema, reducers, parse and format, are deferred. |
| Runtime views and clients | In exact value positions admit `Summable<N>`, `Invertible<N>`, `Multiplicable<N>`, `Numeric<N>` for N=I or F. Widen from the corresponding scalar or admitted child view; use the checked formal/refined slots and operator/member results of [spec 028](028-numeric-hierarchy.md). Native `minus` must win over inherited `this + -other`; verify the selected slot and its signed-zero behavior. No public casts or downcasts. Permit direct inferred/explicit original `plus`/`times` and ordinary M28-shaped bounded functions for I/F; fully closed retained references, required typed callbacks and bound references to the four protocols' closed methods capture once. Require a single emitted original body per demanded owner across native and source witnesses. A boxed value is private, and exact expected logical N controls unboxing. |
| Outside this transport | General `Box<Integer>`, unconstrained `identity<Float>`, numeric optional/union types, projected/open native witnesses, implicit native `Number/Comparable/Integral/Exponentiable/Binary` views, general Object/Identifiable transport, reification, callable variance, Java numeric interop changes and reusable library ABI. A direct native comparison still produces the genuine Comparison cases. Numerically typed locals can be captured by the existing immutable capture rules; this scope adds no mutable capture. |

## Observable edges

- **Integer.** Test wraparound, `Long.MIN_VALUE / -1` and magnitude of minimum, truncation toward zero, signed remainder, positive-modulus normalization and negative exponents at positive and negative bases. Division/remainder by zero (also `0.divides(1)`) propagate the JVM arithmetic failure. Exact `.float` accepts only the open interval (−2^53, +2^53); `.nearestFloat` rounds without that exception. Test ±2^53 and immediate neighbors. `.hash` folds the two 32-bit halves as a signed JVM int widened to I.
- **Float.** Preserve gradual underflow, infinities, both zeros and NaN, including selected power/parts/sign behavior. `(-0.0).strictlyNegative` and `0.0.strictlyPositive` are true; ordinary sign is zero on both zeros and NaN. `(-0.5).wholePart` is negative zero, `(-1.0).fractionalPart` is negative zero. `nan==nan` and every Boolean ordering predicate involving NaN are false; `nan<=>0.0` and `0.0.compare(nan)` throw a language Exception with message `NaN is not comparable`. Native II/FF compare returns original smaller/equal/larger using direct comparisons, without overflowing subtraction. Test powers for NaN^0.0, negative base with fractional exponent, reciprocal of −0.0 at odd and even exponents and `(-1.0)^infinity`. Test conversions for NaN, infinities, finite fractions, −2^63, +2^63 and the adjacent representable doubles. Respect the JVM boundary choices below.
- **Equality and boxes.** I/F equality is symmetric and requires a matching numeric value and I strictly within ±2^53, including when the out-of-range I happens to be exactly representable. ±0.0 are equal, both hash like I zero; NaN is unequal to itself. Equal numeric pairs have the same language hash. Require equal results for direct methods, operators and their admitted protocol slots. Exercise `Numeric<Float> v=0.0; v.minus(-0.0)` and require positive zero. Inspect selection of the native override separately; the sign test alone does not establish which body ran. Test both a native box and M29's source witness through the same original multiply body in one application.
- **Sequencing and failures.** A marked left operand executes before the right exactly once. A throwing left skips the right and dispatch; a throwing right skips dispatch. An exceptional compound operation never commits its store. Cover direct, generic and retained callback execution in existing behavior families. Keep user call sites and original plus/times and Float getter source identities distinct in the application map, including a colliding user filename. Map native failure to the Ceylon call and record the JVM implementation origin separately; a native Java line must not masquerade as a Ceylon body line.

### JVM compatibility choices included in this proposal

The approval choice is to **preserve the pinned JVM behavior** at these three discrepancies. The declarations and their documentation stay byte-for-byte intact. A change to one of these outcomes would need its own explicit compatibility decision.

| Input | Source contract tension | Proposed M30 oracle |
| --- | --- | --- |
| `7.modulo(0)`; `7.modulo(-3)` | Integral.modulo checks strict positivity and documents AssertionError for a nonpositive modulus. JVM Integer overrides that default and checks only `modulus < 0` before remainder. | Zero throws JVM ArithmeticException; −3 throws language AssertionError with `modulus must be positive: -3`. |
| `(2.0^63).integer` | Float.integer documents overflow for a whole part outside Integer bounds. The native `<= Long.MAX_VALUE` comparison promotes the bound to +2^63. | Exactly +2^63 converts to 9223372036854775807. The next larger representable double overflows. Exactly −2^63 converts to the minimum, and the next smaller double overflows. |
| `1^(-2)` and `(-1)^(-3)` | Integer.power documents nonnegative exponents and annotates negative power as an assertion failure. Its JVM implementation handles bases ±1 first. | Yield 1 and −1 respectively; `2^(-1)` throws language AssertionError with `2^-1 cannot be represented as an Integer`. Apply equally to `powerOfInteger`. |

The language Exception and OverflowException failures must be distinguishable, with OverflowException a subtype of the language Exception counterpart; language AssertionError remains an Error. Keep the native message and original cause/abrupt propagation. Use genuine minimal generated throwable counterparts for these calls with the agreed JVM identities `ceylon.language.Exception` (RuntimeException), `ceylon.language.OverflowException` (its subclass), `ceylon.language.AssertionError` (Error), independent of JVM `java.lang.ArithmeticException`. This does not authorize source-level try/catch, exception construction, reflection or importing the metamodel. Observe exception types/messages through existing JVM harnesses and uncaught program launches; do not turn runtime errors into compiler diagnostics.

## Acceptance and exclusions

- Semantic mistakes retain located frontend errors. Valid but unsupported uses in any source, including unused declarations, fail before javac with exit 1, empty stdout and absent fresh destination. Cover a projected/native Number view, Float?, an unrelated Object argument to numeric equals, an out-of-scope compound target and a genuine unselected native member. Existing destination refusal exits 2 with the prior bytes intact. A missing/tampered trusted pin or required packaged native input is an internal/bootstrap failure (3). Do not widen admission by name or suppress old regressions. Replace obsolete `times<Integer>` rejection expectations with positive evidence, retaining an independently checked unsupported witness.
- Isolated class/JAR product requires only `java.base`, including all demanded compiled numeric helpers, real error counterparts and per-application witness adapters. Preserve the 200 original library resources. Builtins do not resolve modules, discover repositories, download files or read the sibling checkout at build or runtime.
- **Preservation target:** execute original plus/times for two new native witness types (already counted), plus exactly three newly demonstrated Ceylon bodies (`Float.undefined/infinite/finite`). That would bring the count to **29 bodies, 17 complete unchanged files and four additional intact files with selected bodies**. Integer/Float are not whole-file execution claims. The explicit JVM field binding for `infinity` and native Java implementation slices have separate provenance and receive no Ceylon body credit. Report unmodified native method bodies, adaptations and compiler-owned adapters separately.
- Completing the original ordinal/integral, exponentiation, Binary and Scalable protocols on new source witnesses, Byte, bits, ranges, reducers and parse/format remains the follow-on or later collection/text work. Current M29 support continues for previously admitted source witnesses. Approving this contract would authorize one implementation with internal checkpoints, followed by independent review. Closure/commit remain separate.
