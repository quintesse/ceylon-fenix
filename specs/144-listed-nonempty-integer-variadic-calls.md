# M144 listed nonempty Integer variadic calls

A direct positional call to an ordinary non-generic top-level application
function can supply one or more listed arguments to a trailing `Integer+`
parameter in its single parameter list. Any preceding parameters are
required. The body sees a nonempty sequence, so `values.first` has type
`Integer` and each traversal starts at the first element.
[Investigation and validation](../docs/history/milestone-144-listed-nonempty-integer-variadic-calls.md)

~~~ceylon
Integer total(Integer seed, Integer+ values) {
    Integer head = values.first;
    variable Integer sum = seed + head;
    for (item in values) { sum += item; }
    for (item in values) { sum += item; }
    return sum;
}
shared void run() {
    print(total(10, 2));
    print(total(10, 2, 3));
}
~~~

The calls print `16` and `22`. The compiler evaluates each fixed and tail
expression once, left to right, before entering the body. A failure stops
evaluation before later expressions and function entry. A call such as
`total(10)` produces a located checker error for the missing nonempty tail.

The JVM uses the same tuple packing and sequence carrier as
[listed `Integer*` calls](143-listed-integer-variadic-calls.md). A zero-tail
`Integer*` call still supplies the canonical empty sequence. Spread or
named variadic calls, other tail element types, defaults in the same
parameter list, generics, curried functions, constructors, members,
retained function values and the library calling convention remain outside
this scope.
