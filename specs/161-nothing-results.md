# M161 Nothing results in JVM applications

A direct application call whose checked result is `Nothing` can exit
an expression without producing a value. The compiler admits an
ordinary top-level function with no type parameters, one required
positional parameter list, and a checked block ending in an explicit
throw of an already supported Ceylon failure. Earlier statements use
the existing application lowering.

Admitted use sites are a return specification or statement, a listed
argument in a complete ordinary top-level positional call, and one arm
of a single-Boolean-condition expression with a normally completing
arm. The result context is non-null `String`, `Integer`, `Boolean` or an
executable concrete nongeneric source class. The checker supplies the
types and control-flow facts. The JVM lowerer selects the admitted
function by checked declaration identity and preserves existing
parameter and throwable restrictions.

| Operation | JVM lowering |
| --- | --- |
| Checked non-returning declaration | Private application method with a throwable Java result signature and an unconditional terminal source throw |
| Non-returning expression | Ordered region evaluating the function's written arguments and then throwing through its call site |
| Conditional with one non-returning arm | Lazy branch selection, with a result assignment only on a completing branch |
| Ordinary positional call with a non-returning argument | Evaluate each earlier argument once, evaluate the failing operand, and exit before evaluating later arguments or entering the callee |

The original throwable and ordinary `try`, `catch` and `finally`
semantics apply. The Java signature gives the caller a well-typed
throw expression. The callee always throws and supplies no JVM value.
The existing bottom carriers for streams and uninhabited callbacks
keep their meaning.

Source-library exports, methods with bottom results, callable values
with bottom results, generic instantiations, direct bottom storage and
parameters, computed getters and additional throwable types remain
outside this milestone. A context that requires a completing expression
region, such as an abrupt superclass operand, reports a located backend
diagnostic before publication. An incompatible return of an ordinary
value from a `Nothing` function fails source checking.

The packaged application must run from both an embedded class directory
and an executable JAR with `--limit-modules java.base`, exit 0 and send
no output to program stderr. The executable fixture checks a lazy
conditional, earlier and own argument order, later-argument and callee
cutoff, cleanup, caught identity, primitive and text returns, a winning
concrete reference and cutoff of a containing local initializer.
The milestone supplies a compiler prerequisite for the original
`nothing` getter and executes zero new original library units.

[Approved proposal](jvm-nothing-results-and-original-getter-proposal.md) ·
[Implementation and validation](../docs/history/milestone-161-nothing-results.md)
