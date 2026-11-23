# M145 final spreads in Integer variadic calls

A direct positional call to an ordinary non-generic top-level application
function can supply one final spread to its trailing `Integer*` parameter.
The function has one parameter list. Supply every fixed argument as a
listed expression, followed by any listed tail elements and then one
expression of checked type `Integer[]` prefixed with `*`.
[Investigation and validation](../docs/history/milestone-145-final-spread-integer-variadic-calls.md)

~~~ceylon
Integer total(Integer seed, Integer* values) {
    variable Integer sum = seed;
    for (item in values) { sum += item; }
    for (item in values) { sum += item; }
    return sum;
}
shared void run() {
    Integer[] none = [];
    Integer[] saved = {3, 4}.sequence();
    print(total(10, *none));
    print(total(10, *saved));
    print(total(10, 2, *saved));
}
~~~

The calls print `10`, `24` and `28`. Fixed expressions and listed tail
expressions evaluate in written order, followed by the spread operand.
Each executes once. A failure propagates before later expressions or the
function body run. A spread without listed tail elements passes the saved
sequence directly. A listed prefix uses the existing tuple packing path
with the saved sequence as its terminal. Each traversal starts at the
first element.

The operand must already pass the applicable JVM sequence producer and
transport checks. The admitted form includes materialized `Sequence` or
`Empty` values through the `Integer[]` boundary. A directly spread
Tuple, bare `Empty`, `Sequence<Integer>`, Range or general Iterable
falls outside the bounded operand type. Spreads into `Integer+`,
fixed-arity calls, retained references, constructor and member calls,
generic functions, named arguments and the library calling convention
remain outside this scope.
