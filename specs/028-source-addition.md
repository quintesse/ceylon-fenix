# M28 proposal — source-defined addition and original plus

**Superseded proposal from 2026-11-17.** The [expanded Numeric proposal](028-numeric-hierarchy.md) is the user-approved implementation scope. The original addition-only proposal follows. Closed [M27](027-comparing.md) is the baseline. Execute the complete pinned `plus.ceylon` body and its original `Summable.ceylon` interface on source-defined values. The two files are already bundled. [Investigation and alternatives](../docs/history/milestone-28-source-addition.md) · [Original implementor handoff](028-source-addition-implementation-handoff.md).

## Executable example

~~~ceylon
import ceylon.language { add=plus }
class Piece(shared String text) satisfies Summable<Piece> {
    shared actual Piece plus(Piece other) {
        print("join " + text + " " + other.text);
        return Piece(text + other.text);
    }
}
class Choice() satisfies Summable<Choice> {
    shared actual Choice plus(Choice other) => other;
}
Piece marked(String label) { print(label); return Piece(label); }
Summable<Piece> viewed(Piece p) => p;
shared void run() {
    value both = add<Piece>;
    print(both(marked("a"), marked("b")).text);
    print((viewed(marked("c")) + marked("d")).text);
    print(viewed(marked("e")).plus(marked("f")).text);
    value picked = Choice();
    print(add(Choice(), picked) === picked);
    print((marked("g") + marked("h")).text);
}
~~~

Require exit 0, empty stderr and the following exact stdout, including the final newline, from both the generated classes and an executable JAR. Source checking this caller and running an equivalent concrete control succeeded on M27. The original generic operation has yet to execute.

~~~text
a
b
join a b
ab
c
d
join c d
cd
e
f
join e f
ef
true
g
h
join g h
gh
~~~

## Execution contract

- Admit a top-level ordinary interface `P<T> of T given T satisfies P<T>` with one invariant, nondefaulted type parameter, no parents and exactly one shared formal method `T merge(T other)` with a required positional parameter. Names are free. Verify the single self case, its reverse owner link and the exact bound on the same model parameter. A concrete nongeneric source class `K` directly satisfying `P<K>` implements the slot with the exact substituted parameter and result `K`. Exercise a renamed protocol with `view(x).merge(y) === y`.
- For genuine original `Summable`, lower source `left + right` to that formal's virtual slot. Accept concrete `K` and exact unprojected `Summable<K>` receivers with a right operand of exactly `K`. Return the checked `K` result. Support explicit named calls through both views and an exact closed bound member value, e.g. `Piece(Piece) f = viewed(marked("x")).plus;`. Evaluating the bound receiver once, then invoking it twice, must produce one `x` marker and two distinct joins. Existing scalar Integer arithmetic and String concatenation keep their outcomes.
- Admit the ordinary top-level function shape `T add<T>(T x,T y) given T satisfies Summable<T>` with one required two-value list. Permit `x+y` in its own body under this checked original bound. Lower the actual AST with the existing expression/body rules. Require an ordinary renamed implementation to work. Direct explicit/inferred calls and explicit, fully closed first-class references use an exact eligible concrete `K`. Inference relies on the checker's result. Respect exact input/output signatures across the private erased boundary. Emit one reusable original function for Piece and Choice.
- Evaluate operands once, receiver first. A failure constructing the left operand skips the right and the virtual call. A failure in the add implementation preserves its effects and reaches the caller with the original operation at `ceylon/language/plus.ceylon` line 17, distinct from the user method and caller origins. Source-map checks must also distinguish a colliding user display name.
- Select original units by fresh checked declaration identity, including imports with aliases and unused named imports. Original top-level `plus` demands its original `Summable` slot. Selecting `Summable` alone, a concrete operator alone or a documentation reference must not pull in the top-level function, `times`, `sum`, `Numeric`, `String`'s implementation, or the comparison family. Verify the full parser bytes of both new trusted units even when unused. Plain user code with the same names receives only ordinary source admission.

## Failures and limits

A wrong operand such as `plus<Piece>(Piece("q"), Choice())`, a foreign self case `Foreign satisfies Summable<Piece>`, and a homonymous `Fake.plus` used as `Fake()+Fake()` have located frontend errors. Preserve those errors. Checked but unsupported cases include `plus<String>("a","b")`, `plus<Integer>`, an open `plus<T>` function value, applied generic class witnesses, and projected protocol views. Reject at the declaration or consuming site before publication, including unsupported declarations in unused code. A fresh CLI compilation failure exits 1 with empty stdout and absent destination. Retain existing-destination refusal (2, original bytes intact) and missing/corrupt bootstrap handling (3).

This scope excludes boxing/native generic arithmetic, `+=` on the new domain, other numeric operators or protocols, arbitrary F-bounded algorithms, abstract/indirect witnesses, general library linking and first-class iterable/sequence work. Keep metadata, public library declarations, native code and all original resource bytes intact. The proposed private JVM slot erases the formal argument and result while retaining checked recovery for a concrete view. No public ABI or extra runtime input is needed.

**Approval requested** for the two complete original units, the bounded ordinary self-type declarations/functions and private virtual dispatch above. Acceptance would add **one executable original body and two complete unchanged files** to M27's totals, reaching **21 bodies in 12 complete unchanged files plus three intact selected-owner files**. Summable contributes one formal method and zero implementation bodies.
