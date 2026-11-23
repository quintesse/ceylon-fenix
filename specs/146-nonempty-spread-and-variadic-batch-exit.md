# M146 nonempty spreads and variadic batch exit

A direct positional call to an ordinary non-generic top-level application
function with a trailing `Integer+` parameter can end with one spread of an
expression of checked type `[Integer+]`. An expression of checked type
`Integer[]` may be spread after one or more listed tail arguments. Supply
each fixed parameter as a listed argument. The function has one parameter
list and the body sees a nonempty sequence, with an `Integer` first
element and independent traversals.
[Investigation and validation](../docs/history/milestone-146-nonempty-spread-and-variadic-batch-exit.md)

~~~ceylon
Integer first(Integer seed, Integer+ values) {
    Integer head = values.first;
    return seed + head;
}
shared void run() {
    [Integer+] sure = [2, 3];
    Integer[] maybe = [];
    print(first(10, *sure));
    print(first(10, 4, *sure));
    print(first(10, 4, *maybe));
}
~~~

The calls print `12`, `14` and `14`. Fixed arguments and listed tail
elements evaluate once in order, followed by the spread expression.
A failure propagates before later expressions or function entry.
A spread without listed tail elements forwards the checked nonempty
sequence. Other accepted spreads use the existing tuple terminal
carrier. `first(10, *maybe)` produces the checker error for a spread
that cannot satisfy the required nonempty tail.

[M145](145-final-spread-integer-variadic-calls.md) defines the exact
`Integer[]` spread form for `Integer*`. The existing producer and
transport checks still apply. A raw Tuple, Range or general Iterable
operand is outside the admitted spread types. Other element types,
named variadic arguments, retained function values, constructor and
member calls, generics and a library calling convention remain outside
the scope.

The [batch program](../cli/src/test/resources/programs/streams/direct-call-arguments-batch-exit.ceylon)
extends the M143 witness for positional defaults, named specified
arguments and listed `Integer*` tails. Its
[oracle](../cli/src/test/resources/programs/streams/direct-call-arguments-batch-exit.txt)
also covers listed `Integer+`, empty and mixed `Integer*` spreads, and
nonempty spreads. The CLI runs the program in five embedded and
explicitly boxed-linked forms under `--limit-modules java.base`.
