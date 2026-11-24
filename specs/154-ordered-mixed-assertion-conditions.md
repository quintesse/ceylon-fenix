# M154 ordered mixed assertion conditions

An application assertion in an executable block can mix scalar Boolean
conditions, positive `exists` bindings from exact checked `String?` to
`String`, and positive `is Integer` bindings from exact checked
`Integer|String` to `Integer`. A simple binding can be explicit or narrow
an existing immutable name when the checker supplies its binding.
[Investigation and validation](../docs/history/milestone-154-ordered-mixed-assertion-conditions.md)

~~~ceylon
Integer score(String? name, Integer|String token) {
    "need a named positive score"
    assert (exists label = name, is Integer n = token, n > 0);
    print(label);
    return n;
}
~~~

Evaluate the conditions in source order. Capture each binding input once.
After its successful check the narrowed value is available to later
conditions, following statements in the executable block and admitted
closures. The text binding keeps the checked non-null Java String
reference. The Integer binding tests the admitted union carrier and
extracts its Integer value only after the test succeeds.

The first failed condition raises the genuine
`ceylon.language.AssertionError` with the optional literal description
and original condition text. Earlier rows are unviolated, the failing row
is violated, and later rows are untested. A failed Integer test reports
the actual String type and expected Integer type. Supported scalar
comparisons report the saved operands as in
[M152](152-ordered-scalar-boolean-assertions.md).
Failure prevents evaluation of later conditions and statements.

Other tested types and union domains, nonempty and negated bindings,
generalized condition-list narrowing outside assertions, and direct
class-body assertion fields remain outside this scope.
