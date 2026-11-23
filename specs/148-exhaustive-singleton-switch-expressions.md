# M148 exhaustive singleton switch expressions

A switch expression uses the selector and exhaustive case rules of
[M147](147-exhaustive-singleton-switch-statements.md). The selector has
the exact checked base type of an admitted source enumeration or the
original `ceylon.language::Comparison`. Each arm names one distinct
singleton, and the arms cover the declared cases.
[Investigation and validation](../docs/history/milestone-148-exhaustive-singleton-switch-expressions.md)

~~~ceylon
abstract class Signal() of red | green {}
object red extends Signal() {}
object green extends Signal() {}

String label(Signal signal) =>
    switch (signal)
    case (red) "stop"
    case (green) "go";
~~~

The result has a non-null `Integer`, `Boolean` or `String` carrier.
The selector evaluates once, and singleton identity determines which
arm evaluates and supplies the result. The arm can read its implicit
checked selector narrowing and use ordinary supported expression
scopes. The switch occupies its usual place in surrounding evaluation
order. A selector or selected arm that throws propagates the failure
before subsequent operands or function entry.

The checker diagnoses missing or duplicate cases. Grouped or overlapping
cases, else arms, type and pattern cases, explicit selector bindings,
union selectors, nullable or mixed results and other result carriers
remain outside this scope. Unsupported forms receive a source diagnostic
before publishing output.
