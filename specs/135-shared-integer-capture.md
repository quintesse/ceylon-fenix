# M135 shared mutable Integer capture

The approved M135–M137 batch starts at M134 commit `7ffe2fc`. M135 lets a
required callable retain an eagerly initialized local `variable Integer`.
The enclosing code and each closure that captures the same declaration
read and write one variable. Each dynamic execution of that declaration
starts with fresh storage. An escaped callable keeps its storage alive.
[Investigation and implementor handoff](../docs/history/milestone-135-shared-integer-capture.md)

## Application witness

~~~ceylon
Integer(Integer) counter(Integer seed) {
    variable Integer count = seed;
    value read = () => count;
    value add = (Integer delta) {
        count = count + delta;
        return count;
    };
    count = count + 1;
    print(read());
    print(add(2));
    print(read());
    return add;
}
shared void run() {
    value left = counter(10);
    value right = counter(100);
    print(left(5));
    print(right(7));
    print(left(1));
}
~~~

The compiled application must exit 0 with empty stderr and stdout lines
`11, 13, 13, 101, 103, 103, 18, 110, 19` in that order. The first read
sees the enclosing assignment. The next read sees the sibling's write.
The final three calls exercise two live counters after both factories have
returned. Source declaration identity governs sharing, including through
an intervening required lambda.

## Execution boundary

Use the existing application entry point, required-callable signatures,
argument order and return transport. An exact non-null local of the checked
language Integer type qualifies, including when inferred. Initializers
execute once at the declaration. Reads and existing assignments and
Integer updates must address that invocation's storage, preserving the
existing old/new value rules and evaluation order. Immutable captures,
bound receivers, ordinary uncaptured locals and owning-instance state keep
their established behavior.

Direct capture by a listed iterable or comprehension, mutable locals of
other types, deferred initialization, named local functions, new callable
signatures and callable exports are outside this increment. Unsupported
captures must still produce a located unsupported diagnostic through
ordinary whole-batch admission, including in unused functions. A failed
compile must leave the requested destination unpublished.

This milestone adds a compiler capability. Language sources, library API,
runtime selection and published dependency inputs need no changes. M136
owns explicit throw and typed catch. M137 will exercise the callable
through original lazy `Iterable.map`.
