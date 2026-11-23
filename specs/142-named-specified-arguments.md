# M142 named specified arguments

Direct calls to ordinary non-generic top-level application functions with
one parameter list accept named specified arguments of the form
`name = expression;`. A call may name required parameters and any admitted
[M141 defaulted parameters](141-positional-default-arguments.md).
The supplied names need not follow the declaration order.
[Investigation and validation](../docs/history/milestone-142-named-specified-arguments.md)

~~~ceylon
Integer mark(String label, Integer n) {
    print(label);
    return n;
}
Integer bounds(Integer start, Integer middle = mark("middle default", start + 1),
        Integer end = mark("end default", middle + 1))
    => start * 100 + middle * 10 + end;
shared void run() {
    print(bounds { end = mark("end supplied", 9); start = mark("start supplied", 3); });
}
~~~

The witness prints `end supplied`, `start supplied`, `middle default` and
`349` on successive lines. The call evaluates each supplied expression once
in written order, even when the call supplies every parameter. It then
evaluates omitted defaults in formal order and passes completed values to
the body in formal order. A failure prevents all later evaluation and
body entry.

Lowering uses the checked parameter identity from each named argument
and the declaration-site helpers from M141. Duplicate arguments and
omitted required arguments retain the source checker's located diagnostics.
A checked implicit empty Iterable argument is outside this JVM subset
and produces a located unsupported diagnostic.
Anonymous and inline declaration arguments, sequenced arguments, callable
values as call targets, constructors, members, generic or curried targets,
Java methods, and a source-library default ABI remain outside this scope.
