# M152 ordered scalar Boolean assertions

An application assertion accepts one or more executable scalar Boolean
conditions and an optional anonymous String literal description. Tests
run once in written order. A false condition throws the genuine
`ceylon.language.AssertionError` before later conditions or statements.
[Investigation and validation](../docs/history/milestone-152-ordered-scalar-boolean-assertions.md)

~~~ceylon
Boolean check(Integer n) { print(n); return n > 0; }
shared void run() {
    "need positive"
    assert (check(1), check(-2), check(3));
    print("after");
}
~~~

This prints `1` and `-2` before the failure. The message starts with
`Assertion failed: need positive`. Each condition has a tab-prefixed
row in source order with the status `unviolated`, `violated` or
`untested`. The text is the source span of that condition, including
internal comments and indentation. Status rows use the execution
platform's line separator. Line breaks within a condition span use LF.

A direct scalar comparison or equality, including one leading negation,
captures its operands once before testing and reports the captured values
on failure. A direct admitted Integer chained comparison captures the
lower, middle and upper expressions in written order for its diagnostic.
The comparison details preserve the original scalar names when operand
types differ. Ordinary Boolean subexpressions retain their usual semantics.

The embedded app stages the existing assertion class when it needs one.
An explicit runtime carrying that class supplies it at execution. Assertion
bindings, direct type tests, interpolated descriptions and catching assertion
failures remain outside this milestone.
