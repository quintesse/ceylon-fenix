# M143 listed Integer variadic calls

Direct positional calls to an ordinary non-generic top-level application
function can supply zero or more listed arguments to a trailing
`Integer*` parameter. The function has one parameter list. Any preceding
parameters are required. The trailing parameter receives an ordinary
immutable sequence that the body can traverse repeatedly.
[Investigation and validation](../docs/history/milestone-143-listed-integer-variadic-calls.md)

~~~ceylon
Integer tally(Integer seed, Integer* values) {
    variable Integer total = seed;
    for (n in values) { total = total + n; }
    for (n in values) { total = total + n; }
    return total;
}
shared void run() {
    print(tally(10));
    print(tally(10, 1));
    print(tally(10, 2, 3));
}
~~~

The calls print `10`, `12` and `20`. Fixed positional expressions and
tail expressions evaluate exactly once in written order before the
body starts. A failure in a tail expression prevents evaluation of
later expressions and entry into the function. The zero-argument tail
uses the canonical empty sequence. Other tails are eagerly packed in
the existing tuple carrier and passed as a sequence.

The [batch program](../cli/src/test/resources/programs/streams/direct-call-arguments-batch-exit.ceylon)
combines M141 positional defaults, M142 named specified calls and M143
listed variadic calls. Its
[oracle](../cli/src/test/resources/programs/streams/direct-call-arguments-batch-exit.txt)
checks zero, one and many tail elements, two traversals, exception cutoff
and the existing default rules. The CLI executes it in five packaged
forms using `--limit-modules java.base`.

Nonempty `Integer+` and other element types, defaults in the same list,
named or spread variadic calls, retained function values, constructors,
members, generics, curried functions and the source-library ABI remain
outside this scope.
